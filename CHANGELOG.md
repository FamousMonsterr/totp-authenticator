# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[semantic versioning](https://semver.org/).

## [1.0.0] - 2026-11-30

### Added

- TOTP codes (RFC 6238, HMAC-SHA-1, 30 s, 6 digits) for any number of accounts.
- Desktop app for macOS (Apple Silicon and Intel), Windows and Linux, and an Android app, from one code base.
- Keys stored in the macOS Keychain, Windows Credential Manager, the Linux Secret Service (with a user-only file as fallback) and the Android Keystore.
- Add, copy and remove accounts; a live countdown ring per account.
- GitHub Actions workflows: CI on every push and a Release workflow that builds, smoke-tests and publishes all five packages.

[1.0.0]: https://github.com/FamousMonsterr/totp-authenticator/releases/tag/v1.0.0
