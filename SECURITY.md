# Security Policy

## Supported versions

Only the latest release receives security fixes.

## Reporting a vulnerability

Please use GitHub's private vulnerability reporting on this repository ("Security" → "Report a vulnerability"). You will get a first reply within a few days. Please do not open a public issue for a security problem.

## What this app promises

- Codes are computed on the device. The app contains no networking code, and the Android package requests no `INTERNET` and no permission that guards user data.
- Keys are stored through the protected storage of the operating system: the macOS Keychain, Windows Credential Manager, the Linux Secret Service, and the Android Keystore.
- There is no sync, no analytics and no third-party services.

## Known limits

- On Linux without a Secret Service, the key is stored in a file readable by your user only.
- The desktop builds are not signed with an OS vendor certificate (no Apple notarization, no Authenticode). The `SHA256SUMS.txt` of each release lets you verify a download against the one the CI built.
- Anything running as the same OS user, or a compromised OS, can read the keys. This app does not try to defend against that.
- An imported key can be wrong (a typo produces a valid-looking key). The service rejects the code in that case; remove the account and add it again.
