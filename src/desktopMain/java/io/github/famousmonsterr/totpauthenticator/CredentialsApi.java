package io.github.famousmonsterr.totpauthenticator;

import com.sun.jna.LastErrorException;
import com.sun.jna.Pointer;
import com.sun.jna.WString;
import com.sun.jna.ptr.PointerByReference;
import com.sun.jna.win32.StdCallLibrary;

/**
 * The few advapi32.dll calls the Windows store needs. Methods that can fail for a reason declare
 * {@link LastErrorException}, which makes JNA report the Windows error code.
 */
public interface CredentialsApi extends StdCallLibrary {

    boolean CredWriteW(Credential credential, int flags);

    void CredReadW(WString target, int type, int flags, PointerByReference credential) throws LastErrorException;

    void CredFree(Pointer buffer);

    void CredDeleteW(WString target, int type, int flags) throws LastErrorException;
}
