# CanaryMCP Android Changelog

## 0.4.5 (versionCode 6) — GitHub Release

- Adds authorized screen captures stored in the private Cloudflare R2 bucket and returns the capture URI to the client.
- Adds bounded tap and gesture-path actions through the phone-side action queue, under the existing local approval mode.
- Improves visibility and completion reporting for pending phone approvals.
- Preserves the existing application ID, release signing identity, stored device credentials, SharedPreferences, and Android Keystore migration behavior.
- Accessibility remains user-controlled; this update does not automatically revoke or disable the service.
- The signed APK was published as the [v0.4.5 GitHub Release](https://github.com/BOOMDEE/CanaryMCP-Android/releases/tag/v0.4.5).
