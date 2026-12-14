# CanaryMCP Android — development notes

## Project scope
- This repository contains the Android app only. The Worker, D1, Remote MCP service, and bilingual product guides remain in `BOOMDEE/CanaryMCP`.
- Keep app identity and Apache-2.0 licensing consistent with CanaryMCP.

## Privacy and safety
- Device context categories remain off by default and sync only after an explicit owner action.
- Do not add background collection, location history, contacts, notifications, advertising identifiers, or cross-device access.
- Screen, SMS, file, camera, and JavaScript actions require separate app toggles and must respect Android permissions, system pickers/camera UI, and the phone's local approval mode.
- Treat accessibility and SMS data as highly sensitive. Explain purpose, scope, and revocation when changing related behavior; do not claim store eligibility without review.
- Never commit PATs, pairing secrets, webhook credentials, keystores, signing passwords, APKs, or local machine configuration.

## Engineering
- Use JDK 17 and Android SDK 35; minimum supported API is 26.
- Verify changes with `./gradlew --no-daemon assembleDebug` when the Android toolchain is available. State clearly when real-device or external integration tests were not run.
- Keep build/release documentation accurate. Signed Release artifacts require configured signing material and maintainer review.
- Use English Conventional Commit messages.
