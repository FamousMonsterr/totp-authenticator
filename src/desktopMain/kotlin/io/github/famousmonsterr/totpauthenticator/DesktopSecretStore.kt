package io.github.famousmonsterr.totpauthenticator

import com.sun.jna.LastErrorException
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.WString
import com.sun.jna.ptr.PointerByReference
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

private const val CRED_TYPE_GENERIC = 1
private const val CRED_PERSIST_LOCAL_MACHINE = 2
private const val ERROR_NOT_FOUND = 1168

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
    /*
     * Field offsets inside the Win32 CREDENTIAL structure (wincred.h), laid out by hand:
     * DWORD Flags, DWORD Type, LPTSTR TargetName, LPTSTR Comment, FILETIME LastWritten,
     * DWORD CredentialBlobSize, LPBYTE CredentialBlob, DWORD Persist, DWORD AttributeCount,
     * PCREDENTIAL_ATTRIBUTE Attributes, LPTSTR TargetAlias, LPTSTR UserName.
     */
    private val pointerSize = Native.POINTER_SIZE.toLong()
    private val targetNameOffset = 2 * 4L
    private val blobSizeOffset = targetNameOffset + 2 * pointerSize + 8
    private val blobOffset = align(blobSizeOffset + 4, pointerSize)
    private val persistOffset = blobOffset + pointerSize
    private val attributeCountOffset = persistOffset + 4
    private val attributesOffset = align(attributeCountOffset + 4, pointerSize)
    private val targetAliasOffset = attributesOffset + pointerSize
    private val userNameOffset = targetAliasOffset + pointerSize
    private val structSize = align(userNameOffset + pointerSize, pointerSize)

    private val target = "$SERVICE/$ACCOUNT"
    private val api: CredentialsApi = Native.load("Advapi32", CredentialsApi::class.java)

    private fun align(offset: Long, alignment: Long) = (offset + alignment - 1) / alignment * alignment

    /** Native memory holding a zero-terminated UTF-16 string, as the Win32 API expects. */
    private fun wideString(value: String): Pointer =
        Memory(((value.length + 1) * Native.WCHAR_SIZE).toLong()).apply { setWideString(0, value) }

    override fun get(): String? {
        val reference = PointerByReference()
        try {
            api.CredReadW(WString(target), CRED_TYPE_GENERIC, 0, reference)
        } catch (e: LastErrorException) {
            if (e.errorCode == ERROR_NOT_FOUND) return null else throw e
        }
        val credential = reference.pointer ?: return null
        try {
            val size = credential.getInt(blobSizeOffset)
            val blob = credential.getPointer(blobOffset)
            if (size <= 0 || blob == null) return null
            return String(blob.getByteArray(0, size), Charsets.UTF_8)
        } finally {
            api.CredFree(credential)
        }
    }

    override fun set(value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        val blob = Memory(bytes.size.toLong()).apply { write(0, bytes, 0, bytes.size) }
        val targetName = wideString(target)
        val userName = wideString(LABEL)

        val credential = Memory(structSize).apply {
            clear()
            setInt(4L, CRED_TYPE_GENERIC)
            setPointer(targetNameOffset, targetName)
            setInt(blobSizeOffset, bytes.size)
            setPointer(blobOffset, blob)
            setInt(persistOffset, CRED_PERSIST_LOCAL_MACHINE)
            setPointer(userNameOffset, userName)
        }
        check(api.CredWriteW(credential, 0)) { "Windows Credential Manager refused to store the account list" }
    }

    override fun clear() {
        try {
            api.CredDeleteW(WString(target), CRED_TYPE_GENERIC, 0)
        } catch (e: LastErrorException) {
            if (e.errorCode != ERROR_NOT_FOUND) throw e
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
        val fromKeyring =
            if (hasSecretTool) secretTool(listOf("lookup", "service", SERVICE, "account", ACCOUNT)) else null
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
