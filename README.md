# CanaryMCP Android

[中文](#中文) | [English](#english) | [Worker / MCP 仓库](https://github.com/BOOMDEE/CanaryMCP) | [Releases](https://github.com/BOOMDEE/CanaryMCP-Android/releases)

## 中文

CanaryMCP Android 是连接 CanaryMCP Cloudflare Worker 与 Remote MCP 的 Android 配套应用。此仓库是 Android 源码和 APK Release 的唯一发布位置；服务端 Worker、D1 与 MCP 实现仍在[主仓库](https://github.com/BOOMDEE/CanaryMCP)。

### 功能与边界

- 七类设备上下文分别授权，默认关闭；只有用户手动同步时才采集并上传。
- 屏幕、短信、所选文件、相机预览和受限 JavaScript 是单独授权的手机动作。
- 手机默认逐项审批。可在手机本机选择自动允许，但不能绕过独立开关、Android 权限、系统文件选择器或相机界面。
- DeviceID 为六位 RFC4648 Base32 字符，可在 App 中随时随机更换；自托管 Worker 可用 Worker Secret `WHITELIST` 限制允许的 ID。
- 已配对手机在前台轮询待批准 OAuth 请求，显示来源域名、六位一次性数字码和到期时间；用户可分别明确批准或拒绝。Worker 会按设备隔离请求，并在批准/拒绝后清除请求码。
- 升级旧版安装时，App 保留原设备令牌、SharedPreferences 和 Android Keystore 存储；旧格式 DeviceID 会以现有令牌更新为六位 Base32 ID，不清除其他设置。更新需要 Worker 可达；完成前会显示迁移状态。
- 不做后台上下文采集或定时同步；不读取 IMEI、Android ID、序列号或广告 ID。
- 无障碍与短信能力可能触及验证码、私人通信等敏感数据；SMS 角色/权限和应用商店分发资格均有限制，使用前请读[隐私与安全说明](https://github.com/BOOMDEE/CanaryMCP/blob/main/docs/guide/privacy-security.md)及[Android 使用指南](https://github.com/BOOMDEE/CanaryMCP/blob/main/docs/guide/android-app.md)。

### 下载

从 [GitHub Releases](https://github.com/BOOMDEE/CanaryMCP-Android/releases) 下载签名 APK。历史 APK Release 已从主仓库迁移到此处；本仓库的 Release 页面是 Android APK 的正式下载入口。

| 版本 | 原始发布时间（UTC） | APK 附件 |
| --- | --- | --- |
| `v0.2.0` | 2026-11-14 10:06 | 无。原始 Release 未包含 APK。 |
| `v0.2.1` | 2026-11-15 03:20 | `CanaryMCP-v0.2.1.apk` |
| `v0.3.0` | 2026-12-13 10:45 | `CanaryMCP-Android-v0.3.0-candidate.apk` |
| `v0.4.5` | 2026-12-27 14:15 | [`app-release.apk`](https://github.com/BOOMDEE/CanaryMCP-Android/releases/download/v0.4.5/app-release.apk) |

> 当前源码版本为 `v0.4.5`（versionCode `6`）；签名 APK 已作为 [GitHub Release v0.4.5](https://github.com/BOOMDEE/CanaryMCP-Android/releases/tag/v0.4.5) 发布。

迁移保留了对应版本的 Android 源码历史和 APK 文件。各 Release 说明标明原始发布时间；附件按原始二进制迁移。版本校验值：

- `CanaryMCP-v0.2.1.apk` — SHA-256 `03f8e9343a14df4b7a757cfe2fabf9e8548db272fd1f6c15f3e8ccfc8aa53da8`
- `CanaryMCP-Android-v0.3.0-candidate.apk` — SHA-256 `d60ade2bafa486004e7b137d7aa8264c499166777ed4d501d4ba7c72e4354da7`
- `app-release.apk` (v0.4.5) — SHA-256 `976f092e4ddf54936162d12dc370eb00d26402ca30023cce327df6cc19aacfee`

### 本地构建

需要 JDK 17 与 Android SDK 35；最低支持 Android 8.0（API 26）。

```bash
git clone https://github.com/BOOMDEE/CanaryMCP-Android.git
cd CanaryMCP-Android
./gradlew assembleDebug
```

Release 构建使用 `./gradlew assembleRelease`。签名打包需在本地配置 `CANARYMCP_RELEASE_STORE_FILE`、`CANARYMCP_RELEASE_STORE_PASSWORD`、`CANARYMCP_RELEASE_KEY_ALIAS` 与 `CANARYMCP_RELEASE_KEY_PASSWORD`；不要提交 keystore、签名口令或 APK 构建产物。应用配对只需 Worker 根地址和设备标签；Android 只发送六位 Base32 DeviceID 与标签，不需要 GitHub PAT、固定配对密钥或身份提供商登录。Worker 管理者将 `PAIRING_SECRET` 保留在服务端，用于 OAuth 一次性码保护和配对限流；可选身份链接不参与新配对或手机批准。详情见[快速开始](https://github.com/BOOMDEE/CanaryMCP/blob/main/docs/guide/quickstart.md)。

## English

CanaryMCP Android is the companion app for the CanaryMCP Cloudflare Worker and Remote MCP service. This is the sole repository for Android source and APK releases. The Worker, D1, and MCP implementation remain in the [main repository](https://github.com/BOOMDEE/CanaryMCP).

### Capabilities and boundaries

- Seven device-context categories are separately opted into and off by default; data is collected and uploaded only after a manual sync.
- Screen, SMS, selected-file, camera-preview, and bounded JavaScript actions have separate controls.
- Per-action phone approval is the default. Auto-allow can be enabled locally, but cannot bypass independent toggles, Android permissions, the system file picker, or camera UI.
- DeviceIDs are six RFC 4648 Base32 characters and can be randomly rotated at any time; self-hosted Workers can restrict allowed IDs with the `WHITELIST` Worker Secret.
- While the paired app is foregrounded, its inbox polls pending OAuth requests and shows the source host, six-digit one-time code, and expiry. The user can explicitly approve or reject each request; the Worker isolates requests per device and clears the code after either decision.
- Upgrading an older install retains the device token, SharedPreferences, and Android Keystore storage. An old-format DeviceID is updated to a six-character Base32 ID with the existing device token; other settings are not cleared. The Worker must be reachable to finish this migration.
- No background context collection or scheduled sync; no IMEI, Android ID, serial number, or advertising ID is read.
- Accessibility and SMS may expose sensitive data such as verification codes or private messages. Android SMS roles/permissions and store-distribution eligibility are restricted; review the [privacy and security guide](https://github.com/BOOMDEE/CanaryMCP/blob/main/docs/en/guide/privacy-security.md) and [Android guide](https://github.com/BOOMDEE/CanaryMCP/blob/main/docs/en/guide/android-app.md) before use.

### Downloads

Download signed APKs from [GitHub Releases](https://github.com/BOOMDEE/CanaryMCP-Android/releases). The historical APK releases were migrated from the main repository; this is the official release page for Android downloads.

| Version | Original publication (UTC) | APK asset |
| --- | --- | --- |
| `v0.2.0` | 2026-11-14 10:06 | None; the original release did not include an APK. |
| `v0.2.1` | 2026-11-15 03:20 | `CanaryMCP-v0.2.1.apk` |
| `v0.3.0` | 2026-12-13 10:45 | `CanaryMCP-Android-v0.3.0-candidate.apk` |
| `v0.4.5` | 2026-12-27 14:15 | [`app-release.apk`](https://github.com/BOOMDEE/CanaryMCP-Android/releases/download/v0.4.5/app-release.apk) |

> The current source targets `v0.4.5` (versionCode `6`); the signed APK is published as [GitHub Release v0.4.5](https://github.com/BOOMDEE/CanaryMCP-Android/releases/tag/v0.4.5).

The corresponding Android source history and APK files were migrated. Release notes record the original publication times; APK binaries were transferred unchanged. SHA-256 checksums:

- `CanaryMCP-v0.2.1.apk` — `03f8e9343a14df4b7a757cfe2fabf9e8548db272fd1f6c15f3e8ccfc8aa53da8`
- `CanaryMCP-Android-v0.3.0-candidate.apk` — `d60ade2bafa486004e7b137d7aa8264c499166777ed4d501d4ba7c72e4354da7`
- `app-release.apk` (v0.4.5) — `976f092e4ddf54936162d12dc370eb00d26402ca30023cce327df6cc19aacfee`

### Build locally

Requires JDK 17 and Android SDK 35; minimum supported version is Android 8.0 (API 26).

```bash
git clone https://github.com/BOOMDEE/CanaryMCP-Android.git
cd CanaryMCP-Android
./gradlew assembleDebug
```

For a signed Release build, run `./gradlew assembleRelease` with `CANARYMCP_RELEASE_STORE_FILE`, `CANARYMCP_RELEASE_STORE_PASSWORD`, `CANARYMCP_RELEASE_KEY_ALIAS`, and `CANARYMCP_RELEASE_KEY_PASSWORD` configured locally. Never commit the keystore, signing credentials, or APK build outputs. Pairing requires only the Worker root URL and device label; Android sends its six-character Base32 DeviceID and label, with no GitHub PAT, fixed pairing secret, or identity-provider sign-in. The Worker operator keeps `PAIRING_SECRET` server-side for OAuth-code protection and rate-limit hashing; optional identity linking is separate from new pairing and phone approval. See the [quick start](https://github.com/BOOMDEE/CanaryMCP/blob/main/docs/en/guide/quickstart.md).
