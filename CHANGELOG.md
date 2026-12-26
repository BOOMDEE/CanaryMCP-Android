# CanaryMCP Android Changelog

## 0.4.0 (versionCode 5) — Unreleased candidate

- Uses a six-character Base32 DeviceID for pairing, with an in-app action to randomly regenerate it.
- Adds an OAuth request inbox that displays the requesting source and six-digit one-time code, and requires explicit approval or rejection on the paired phone.
- Removes GitHub PAT and identity-provider sign-in as prerequisites for the new device authorization flow. Self-hosted Workers can restrict registration with the `WHITELIST` Worker Secret.
- Preserves the existing application ID, signing identity, stored device credentials, SharedPreferences, and Android Keystore data migration behavior.
- This is a locally signed candidate APK for review. It is not published as a GitHub Release.
