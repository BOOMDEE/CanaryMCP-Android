# CanaryMCP Android

[中文](#中文) | [English](#english) | [Worker / MCP 仓库](https://github.com/BOOMDEE/CanaryMCP) | [Releases](https://github.com/BOOMDEE/CanaryMCP-Android/releases)

## 中文

CanaryMCP Android 是连接 CanaryMCP Cloudflare Worker 与 Remote MCP 的 Android 配套应用。此仓库是 Android 源码和 APK Release 的唯一发布位置；服务端 Worker、D1 与 MCP 实现仍在[主仓库](https://github.com/BOOMDEE/CanaryMCP)。

### 功能与边界

- 七类设备上下文分别授权，默认关闭；只有用户手动同步时才采集并上传。
- 屏幕、短信、所选文件、相机预览和受限 JavaScript 是单独授权的手机动作。
- 手机默认逐项审批。可在手机本机选择自动允许，但不能绕过独立开关、Android 权限、系统文件选择器或相机界面。
- 不做后台上下文采集或定时同步；不读取 IMEI、Android ID、序列号或广告 ID。
- 无障碍与短信能力可能触及验证码、私人通信等敏感数据；SMS 角色/权限和应用商店分发资格均有限制，使用前请读[隐私与安全说明](https://github.com/BOOMDEE/CanaryMCP/blob/main/docs/guide/privacy-security.md)及[Android 使用指南](https://github.com/BOOMDEE/CanaryMCP/blob/main/docs/guide/android-app.md)。

### 下载

从 [GitHub Releases](https://github.com/BOOMDEE/CanaryMCP-Android/releases) 下载签名 APK。历史 APK Release 已从主仓库迁移到此处；本仓库的 Release 页面是 Android APK 的正式下载入口。

| 版本 | 原始发布时间（UTC） | APK 附件 |
| --- | --- | --- |
| `v0.2.0` | 2026-11-14 10:06 | 无。原始 Release 未包含 APK。 |
| `v0.2.1` | 2026-11-15 03:20 | `CanaryMCP-v0.2.1.apk` |
| `v0.3.0` | 2026-12-13 10:45 | `CanaryMCP-Android-v0.3.0-candidate.apk` |

迁移保留了对应版本的 Android 源码历史和 APK 文件。各 Release 说明标明原始发布时间；附件按原始二进制迁移。版本校验值：

- `CanaryMCP-v0.2.1.apk` — SHA-256 `03f8e9343a14df4b7a757cfe2fabf9e8548db272fd1f6c15f3e8ccfc8aa53da8`
- `CanaryMCP-Android-v0.3.0-candidate.apk` — SHA-256 `d60ade2bafa486004e7b137d7aa8264c499166777ed4d501d4ba7c72e4354da7`

### 本地构建

需要 JDK 17 与 Android SDK 35；最低支持 Android 8.0（API 26）。

```bash
git clone https://github.com/BOOMDEE/CanaryMCP-Android.git
cd CanaryMCP-Android
./gradlew assembleDebug
```

Release 构建使用 `./gradlew assembleRelease`。签名打包需在本地配置 `CANARYMCP_RELEASE_STORE_FILE`、`CANARYMCP_RELEASE_STORE_PASSWORD`、`CANARYMCP_RELEASE_KEY_ALIAS` 与 `CANARYMCP_RELEASE_KEY_PASSWORD`；不要提交 keystore、签名口令或 APK 构建产物。应用配对需要 Worker 根地址、配对密钥和 GitHub PAT；只向你信任的 HTTPS Worker 提交凭证，详情见[快速开始](https://github.com/BOOMDEE/CanaryMCP/blob/main/docs/guide/quickstart.md)。

## English

CanaryMCP Android is the companion app for the CanaryMCP Cloudflare Worker and Remote MCP service. This is the sole repository for Android source and APK releases. The Worker, D1, and MCP implementation remain in the [main repository](https://github.com/BOOMDEE/CanaryMCP).

### Capabilities and boundaries

- Seven device-context categories are separately opted into and off by default; data is collected and uploaded only after a manual sync.
- Screen, SMS, selected-file, camera-preview, and bounded JavaScript actions have separate controls.
- Per-action phone approval is the default. Auto-allow can be enabled locally, but cannot bypass independent toggles, Android permissions, the system file picker, or camera UI.
- No background context collection or scheduled sync; no IMEI, Android ID, serial number, or advertising ID is read.
- Accessibility and SMS may expose sensitive data such as verification codes or private messages. Android SMS roles/permissions and store-distribution eligibility are restricted; review the [privacy and security guide](https://github.com/BOOMDEE/CanaryMCP/blob/main/docs/en/guide/privacy-security.md) and [Android guide](https://github.com/BOOMDEE/CanaryMCP/blob/main/docs/en/guide/android-app.md) before use.

### Downloads

Download signed APKs from [GitHub Releases](https://github.com/BOOMDEE/CanaryMCP-Android/releases). The historical APK releases were migrated from the main repository; this is the official release page for Android downloads.

| Version | Original publication (UTC) | APK asset |
| --- | --- | --- |
| `v0.2.0` | 2026-11-14 10:06 | None; the original release did not include an APK. |
| `v0.2.1` | 2026-11-15 03:20 | `CanaryMCP-v0.2.1.apk` |
| `v0.3.0` | 2026-12-13 10:45 | `CanaryMCP-Android-v0.3.0-candidate.apk` |

The corresponding Android source history and APK files were migrated. Release notes record the original publication times; APK binaries were transferred unchanged. SHA-256 checksums:

- `CanaryMCP-v0.2.1.apk` — `03f8e9343a14df4b7a757cfe2fabf9e8548db272fd1f6c15f3e8ccfc8aa53da8`
- `CanaryMCP-Android-v0.3.0-candidate.apk` — `d60ade2bafa486004e7b137d7aa8264c499166777ed4d501d4ba7c72e4354da7`

### Build locally

Requires JDK 17 and Android SDK 35; minimum supported version is Android 8.0 (API 26).

```bash
git clone https://github.com/BOOMDEE/CanaryMCP-Android.git
cd CanaryMCP-Android
./gradlew assembleDebug
```

For a signed Release build, run `./gradlew assembleRelease` with `CANARYMCP_RELEASE_STORE_FILE`, `CANARYMCP_RELEASE_STORE_PASSWORD`, `CANARYMCP_RELEASE_KEY_ALIAS`, and `CANARYMCP_RELEASE_KEY_PASSWORD` configured locally. Never commit the keystore, signing credentials, or APK build outputs. Pairing requires a Worker root URL, pairing secret, and GitHub PAT; submit credentials only to a trusted HTTPS Worker. See the [quick start](https://github.com/BOOMDEE/CanaryMCP/blob/main/docs/en/guide/quickstart.md).

## VoidID / VoidNexus 登录（Android）

Android 仅通过配置的同源 Worker `GET /v1/auth/providers` 探测 VoidNexus；只有响应中存在完整且 HTTPS 的 `id=voidnexus` provider 时才显示入口。Android 不直接请求 VoidNexus 域名，也不会用浏览器 CORS 结果判断可用性。登录浏览器跳转使用 Worker 返回的 HTTPS `authorizationUrl`；App 前台时每 2 秒轮询，后台暂停轮询但保留 5 分钟总会话期限。启动和恢复时会重新探测 provider，失败或配置缺失会隐藏入口。

未配对设备仍必须同时提供 pairing secret 和 GitHub PAT。已配对设备的“绑定 VoidID”会先用既有 GitHub PAT 进行短期 reauth，再启动 VoidNexus 登录；确认对话框显示 VoidID subject、邮箱（如有）和 GitHub `@login`。邮箱只供用户核对，绝不用于匹配或合并身份，只有用户明确确认才关联。取消不会改变绑定。PAT 与 reauth token 仅在内存中短暂使用，不写入 preferences；OIDC access/ID token 保留在 Worker 端，不返回给 App。

## VoidID / VoidNexus sign-in (Android)

The app checks VoidNexus only through the configured same-origin Worker `GET /v1/auth/providers`; the entry is shown only when the response contains a complete HTTPS `id=voidnexus` provider. Android does not call the VoidNexus domain directly or infer availability from browser CORS. Sign-in opens the Worker-provided HTTPS `authorizationUrl`; while the app is foregrounded it polls the Worker status endpoint every two seconds. Polling pauses in the background, with a five-minute total session deadline. Provider availability is checked again on app start/resume; a missing configuration or failed probe hides the entry.

An unpaired device still requires both the pairing secret and GitHub PAT. Linking from a paired device first reauthenticates the existing GitHub owner with a short-lived PAT proof, then opens VoidNexus. The confirmation dialog shows the VoidID subject, email (if supplied), and GitHub `@login`. Email is only a review hint and never matches or merges identities; the link is saved only after explicit confirmation. Cancel leaves the existing binding unchanged. PAT and reauth tokens exist only briefly in memory and are not stored in preferences; OIDC access/ID tokens stay on the Worker and are never returned to the app.
