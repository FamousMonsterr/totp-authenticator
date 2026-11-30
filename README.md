# TOTP Authenticator

[![CI](https://github.com/FamousMonsterr/totp-authenticator/actions/workflows/ci.yml/badge.svg)](https://github.com/FamousMonsterr/totp-authenticator/actions/workflows/ci.yml)
[![Release](https://github.com/FamousMonsterr/totp-authenticator/actions/workflows/release.yml/badge.svg)](https://github.com/FamousMonsterr/totp-authenticator/actions/workflows/release.yml)
[![Latest release](https://img.shields.io/github/v/release/FamousMonsterr/totp-authenticator)](https://github.com/FamousMonsterr/totp-authenticator/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

[Читать по-русски](README.ru.md)

A two-factor authentication app that generates TOTP codes on **macOS, Windows, Linux and Android**, from one Kotlin Multiplatform codebase.

![TOTP Authenticator on macOS](docs/screenshot-macos.png)

- **Works with any service** that shows an authenticator QR code or a setup key: GitHub, Google, Microsoft, Dropbox and so on.
- **No network, no accounts, no telemetry.** Codes are computed on the device, and the Android build has no permission to go online.
- **Keys live in the storage the OS protects**: the macOS Keychain, Windows Credential Manager, the Linux Secret Service (or a file only you can read) and the Android Keystore.
- **Any number of accounts**, each with a live countdown. Click a row to copy its code.

## Download

Ready-made builds are on the [Releases](https://github.com/FamousMonsterr/totp-authenticator/releases/latest) page. GitHub Actions builds every one of them from the tagged source, and each release carries a `SHA256SUMS.txt`.

| Platform | File | Notes |
| --- | --- | --- |
| macOS, Apple Silicon | `TOTP-Authenticator-<version>-macos-arm64.dmg` | See "Opening on macOS" |
| macOS, Intel | `TOTP-Authenticator-<version>-macos-x86_64.dmg` | See "Opening on macOS" |
| Windows 10/11 | `TOTP-Authenticator-<version>-windows-x86_64.msi` | Installs per user, no administrator needed |
| Windows, portable | `TOTP-Authenticator-<version>-windows-x86_64-portable.zip` | Unzip and run |
| Linux, x86_64 | `TOTP-Authenticator-<version>-linux-x86_64.deb` | Debian, Ubuntu, Mint and derivatives |
| Linux, portable | `TOTP-Authenticator-<version>-linux-x86_64-portable.zip` | Unzip and run |
| Android 7.0+ | `TOTP-Authenticator-<version>-android.apk` | Signed with the project key |

### Opening on macOS

The app is not notarized by Apple, so macOS warns the first time. Start it once, then open **System Settings → Privacy & Security** and click **Open Anyway**. Or clear the download flag from Terminal:

```sh
xattr -cr "/Applications/TOTP Authenticator.app"
```

### Windows SmartScreen

Click **More info → Run anyway**.

### Android

Allow installs from your browser when the system asks.

## Adding an account

When a service sets up two-factor authentication it shows a QR code and, usually, a text "setup key" or "secret". Copy that key, press **+** in TOTP Authenticator, paste it and save.

Save the recovery codes the service offers. This app does not sync anything: a key exists only on the devices you entered it on.

## Security

- The app contains no networking code. The Android package requests no `INTERNET` and no permission that guards user data; the only entries in its manifest are signature-level helpers that the AndroidX libraries add.
- Keys are handed to the OS-protected storage of each platform and are never written in plain text, with one exception: on Linux without a Secret Service the key goes to `~/.local/share/totp-authenticator/accounts.json`, readable by your user only.
- There is no cloud sync, no import from untrusted sources and no camera access.

Found a problem? Please report it privately, see [SECURITY.md](SECURITY.md).

## Build from source

You need JDK 17. Android builds also need the Android SDK (`ANDROID_HOME`).

```sh
./gradlew run              # run the desktop app
./gradlew desktopTest      # tests
./gradlew packageDmg       # macOS (.dmg)
./gradlew packageMsi       # Windows (.msi)
./gradlew packageDeb       # Linux (.deb)
./gradlew assembleDebug    # Android APK in build/outputs/apk/debug
```

Packages are built on the matching OS: the `.dmg` on macOS, the `.msi` on Windows, the `.deb` on Linux.

### Releasing

1. Set `appVersionName` (and `appVersionCode` for Android) in `gradle.properties`.
2. Push a tag `v<appVersionName>`.

The *Release* workflow then builds all five packages, smoke-tests each desktop app by starting it, and publishes everything as a GitHub Release. The Android APK is signed with a key stored in the repository secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`); without them the APK is signed with the debug key.

## License

[MIT](LICENSE)
