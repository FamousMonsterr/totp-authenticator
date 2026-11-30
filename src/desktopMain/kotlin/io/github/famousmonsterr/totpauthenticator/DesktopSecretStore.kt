package io.github.famousmonsterr.totpauthenticator

import com.sun.jna.Memory
import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.Win32Exception
import com.sun.jna.platform.win32.WinCred
import com.sun.jna.platform.win32.WinError
import io.github.famousmonsterr.totpauthenticator.core.SecretStore
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.PosixFilePermissions
import java.util.concurrent.TimeUnit

private const val SERVICE = "totp-authenticator"
private const val ACCOUNT = "accounts"
private const val LABEL = "TOTP Authenticator"

/** Picks the protected storage the current desktop OS offers. */
fun createSecretStore(): SecretStore {
    val os = System.getProperty("os.name").lowercase()
    return when {
        os.contains("mac") -> MacKeychainStore()
        os.contains("win") -> WindowsCredentialStore()
        else -> LinuxSecretStore()
    }
}

/** Runs a command to completion and returns its standard output; a non-zero exit is an error. */
private fun run(vararg command: String): String {
    val process = ProcessBuilder(*command).start()
    val output = process.inputStream.bufferedReader().readText()
    if (process.waitFor() != 0) throw IllegalStateException("${command.first()} exited with code ${process.exitValue()}")
    return output
}

private class MacKeychainStore : SecretStore {
    override fun get(): String? = try {
        run("security", "find-generic-password", "-s", SERVICE, "-a", ACCOUNT, "-w").trim()
    } catch (e: IllegalStateException) {
        null
    }

    override fun set(value: String) {
        run("security", "add-generic-password", "-U", "-s", SERVICE, "-a", ACCOUNT, "-l", LABEL, "-w", value)
    }

    override fun clear() {
        try {
            run("security", "delete-generic-password", "-s", SERVICE, "-a", ACCOUNT)
        } catch (e: IllegalStateException) {
            // Nothing was stored yet.
        }
    }
}

private class WindowsCredentialStore : SecretStore {
    private val target = "$SERVICE/$ACCOUNT"

    override fun get(): String? = try {
        val credential = Advapi32Util.credentialRead(target, WinCred.CRED_TYPE_GENERIC)
        String(credential.CredentialBlob.getByteArray(0, credential.CredentialBlobSize), Charsets.UTF_8)
    } catch (e: Win32Exception) {
        if (e.code == WinError.ERROR_NOT_FOUND) null else throw e
    }

    override fun set(value: String) {
        val blob = value.toByteArray(Charsets.UTF_8)
        val credential = WinCred.CREDENTIAL().apply {
            Type = WinCred.CRED_TYPE_GENERIC.toByte()
            TargetName = target
            CredentialBlobSize = blob.size
            CredentialBlob = Memory(blob.size.toLong()).apply { write(0, blob, 0, blob.size) }
            Persist = WinCred.CRED_PERSIST_LOCAL_MACHINE
            UserName = LABEL
        }
        Advapi32Util.credentialWrite(credential)
    }

    override fun clear() {
        try {
            Advapi32Util.credentialDelete(target, WinCred.CRED_TYPE_GENERIC)
        } catch (e: Win32Exception) {
            if (e.code != WinError.ERROR_NOT_FOUND) throw e
        }
    }
}

/**
 * Uses the freedesktop Secret Service (GNOME Keyring, KWallet via secret-tool) when it is available.
 * Without a keyring the list goes to a file that only the current user may read.
 */
private class LinuxSecretStore : SecretStore {
    private val file: Path = Path.of(
        System.getenv("XDG_DATA_HOME") ?: Path.of(System.getProperty("user.home"), ".local/share").toString(),
        SERVICE,
        "accounts.json",
    )

    private val hasSecretTool: Boolean by lazy {
        try {
            ProcessBuilder("secret-tool", "--version")
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start()
                .waitFor(5, TimeUnit.SECONDS)
        } catch (e: IOException) {
            false
        }
    }

    /** Runs secret-tool with a bounded wait; null means "no such item" or "no keyring usable right now". */
    private fun secretTool(arguments: List<String>, stdin: String? = null): String? {
        val process = ProcessBuilder(listOf("secret-tool") + arguments).start()
        if (stdin != null) {
            process.outputStream.use { it.write(stdin.toByteArray(Charsets.UTF_8)) }
        }
        if (!process.waitFor(5, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            return null
        }
        return if (process.exitValue() == 0) process.inputStream.bufferedReader().readText() else null
    }

    override fun get(): String? {
        val fromKeyring = if (hasSecretTool) secretTool(listOf("lookup", "service", SERVICE, "account", ACCOUNT)) else null
        if (fromKeyring != null) return fromKeyring
        return if (Files.exists(file)) Files.readString(file) else null
    }

    override fun set(value: String) {
        val stored = hasSecretTool &&
            secretTool(listOf("store", "--label=$LABEL", "service", SERVICE, "account", ACCOUNT), stdin = value) != null
        if (!stored) writeFile(value)
    }

    override fun clear() {
        if (hasSecretTool) secretTool(listOf("clear", "service", SERVICE, "account", ACCOUNT))
        Files.deleteIfExists(file)
    }

    private fun writeFile(value: String) {
        Files.createDirectories(file.parent)
        if (!Files.exists(file)) {
            Files.createFile(file, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
        }
        Files.writeString(file, value, StandardCharsets.UTF_8, StandardOpenOption.TRUNCATE_EXISTING)
    }
}
