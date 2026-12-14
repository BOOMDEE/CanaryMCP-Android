# Contributing

Thanks for helping improve CanaryMCP Android. Before proposing changes, read the [main repository README](https://github.com/BOOMDEE/CanaryMCP), the Android [privacy and security guide](https://github.com/BOOMDEE/CanaryMCP/blob/main/docs/guide/privacy-security.md), and the [Android behavior guide](https://github.com/BOOMDEE/CanaryMCP/blob/main/docs/guide/android-app.md).

## Build and verify

Use JDK 17 and Android SDK 35. The minimum Android API level is 26.

```bash
./gradlew --no-daemon assembleDebug
```

If a change affects permissions, data collected, network behavior, retention, approval prompts, or remote phone actions, explain the user impact and update the relevant documentation. Do not claim real-device or production verification unless it was performed.

## Security and releases

- Keep collection opt-in, bounded, and user-triggered; do not add background collection or bypass local approval, Android permissions, or system UI.
- Never commit credentials, PATs, pairing secrets, keystores, APKs, or build outputs.
- Release APKs must be signed and checked before publication. Debug builds are not release artifacts.
- Do not publish a release or change production accounts without explicit maintainer authorization.

Use concise English Conventional Commit messages, for example `fix: clear stale device token after revocation`.
