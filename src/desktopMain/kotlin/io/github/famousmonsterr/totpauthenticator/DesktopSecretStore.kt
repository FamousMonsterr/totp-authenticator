package io.github.famousmonsterr.totpauthenticator

import com.sun.jna.LastErrorException
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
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

/** Layout of the Win32 CREDENTIAL structure from wincred.h. */
@Structure.FieldOrder(
    "Flags", "Type", "TargetName", "Comment", "LastWritten", "CredentialBlobSize", "CredentialBlob",
    "Persist", "AttributeCount", "Attributes", "TargetAlias", "UserName",
)
class Credential : Structure {
    constructor()

    constructor(pointer: Pointer) : super(pointer)

    @JvmField var Flags: Int = 0

    @JvmField var Type: Int = 0

    @JvmField var TargetName: WString? = null

    @JvmField var Comment: WString? = null

    @JvmField var LastWritten: FileTime = FileTime()

    @JvmField var CredentialBlobSize: Int = 0

    @JvmField var CredentialBlob: Pointer? = null

    @JvmField var Persist: Int = 0

    @JvmField var AttributeCount: Int = 0

    @JvmField var Attributes: Pointer? = null

    @JvmField var TargetAlias: WString? = null

    @JvmField var UserName: WString? = null
}

@Structure.FieldOrder("dwLowDateTime", "dwHighDateTime")
class FileTime : Structure() {
    @JvmField var dwLowDateTime: Int = 0

    @JvmField var dwHighDateTime: Int = 0
}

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
    private val api: CredentialsApi = Native.load("Advapi32", CredentialsApi::class.java)

    override fun get(): String? {
        val reference = PointerByReference()
        try {
            api.CredReadW(WString(target), CRED_TYPE_GENERIC, 0, reference)
        } catch (e: LastErrorException) {
            if (e.errorCode == ERROR_NOT_FOUND) return null else throw e
        }
        val pointer = reference.pointer ?: return null
        try {
            val credential = Credential(pointer).apply { read() }
            val blob = credential.CredentialBlob ?: return null
            return String(blob.getByteArray(0, credential.CredentialBlobSize), Charsets.UTF_8)
        } finally {
            api.CredFree(pointer)
        }
    }

    override fun set(value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        val credential = Credential().apply {
            Type = CRED_TYPE_GENERIC
            TargetName = WString(target)
            CredentialBlobSize = bytes.size
            CredentialBlob = Memory(bytes.size.toLong()).apply { write(0, bytes, 0, bytes.size) }
            Persist = CRED_PERSIST_LOCAL_MACHINE
            UserName = WString(LABEL)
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
