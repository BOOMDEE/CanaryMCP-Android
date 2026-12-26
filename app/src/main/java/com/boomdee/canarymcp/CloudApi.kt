package com.boomdee.canarymcp

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URI
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant

private object DeviceMutationLock {
    val mutex = Mutex()
}

data class SyncResult(
    val uploaded: List<String>,
    val failed: List<String>,
    val skipped: List<String>,
)

class CloudApi(private val baseUrl: String, private val token: String? = null) {
    data class PairResult(val deviceId: String, val deviceToken: String)
    data class OAuthDeviceRequest(val requestId: String, val clientHost: String, val code: String, val expiresAt: String)
    enum class OAuthDecision { APPROVE, REJECT }

    suspend fun pair(deviceId: String, label: String): PairResult = withContext(Dispatchers.IO) {
        require(Regex("^[A-Z2-7]{6}$").matches(deviceId)) { "设备 ID 必须是 6 位 Base32 字符。" }
        val response = request(
            method = "POST",
            path = "/v1/pair",
            body = JSONObject().put("deviceId", deviceId).put("label", label),
            requireHttps = true,
        )
        val returnedId = response.optString("deviceId")
        val returnedToken = response.optString("deviceToken")
        require(Regex("^[A-Z2-7]{6}$").matches(returnedId) && returnedToken.isNotBlank()) { "Worker 返回的配对结果无效。" }
        PairResult(returnedId, returnedToken)
    }

    suspend fun updateDeviceId(deviceId: String): String = withContext(Dispatchers.IO) {
        require(Regex("^[A-Z2-7]{6}$").matches(deviceId)) { "设备 ID 必须是 6 位 Base32 字符。" }
        val returnedId = request(
            method = "POST",
            path = "/v1/device/id",
            body = JSONObject().put("deviceId", deviceId),
            authenticated = true,
            requireHttps = true,
        ).optString("deviceId")
        require(Regex("^[A-Z2-7]{6}$").matches(returnedId)) { "Worker 返回的设备 ID 无效。" }
        returnedId
    }

    suspend fun pendingOAuthRequests(): List<OAuthDeviceRequest> = withContext(Dispatchers.IO) {
        val requests = request(method = "GET", path = "/oauth/device-requests", authenticated = true)
            .optJSONArray("requests") ?: return@withContext emptyList()
        buildList {
            for (index in 0 until requests.length()) {
                val item = requests.optJSONObject(index) ?: continue
                val requestId = item.optString("requestId")
                val clientHost = item.optString("clientHost")
                val code = item.optString("code")
                val expiresAt = item.optString("expiresAt")
                if (!Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$", RegexOption.IGNORE_CASE).matches(requestId)) continue
                if (clientHost.isBlank() || !Regex("^[0-9]{6}$").matches(code) || runCatching { Instant.parse(expiresAt) }.isFailure) continue
                add(OAuthDeviceRequest(requestId, clientHost, code, expiresAt))
            }
        }
    }

    suspend fun decideOAuthRequest(pending: OAuthDeviceRequest, decision: OAuthDecision) = withContext(Dispatchers.IO) {
        require(Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$", RegexOption.IGNORE_CASE).matches(pending.requestId)) { "OAuth 请求 ID 无效。" }
        require(Regex("^[0-9]{6}$").matches(pending.code)) { "OAuth 批准码必须是 6 位数字。" }
        request(
            method = "POST",
            path = "/oauth/device-approve",
            body = JSONObject().put("requestId", pending.requestId).put("code", pending.code).put("decision", decision.name.lowercase()),
            authenticated = true,
        )
    }

    suspend fun upload(category: String, capturedAt: String, payload: JSONObject) = withContext(Dispatchers.IO) {
        request(
            method = "POST",
            path = "/v1/context",
            body = JSONObject()
                .put("category", category)
                .put("capturedAt", capturedAt)
                .put("payload", payload),
            authenticated = true,
        )
    }

    suspend fun deleteCategory(category: String, shouldDelete: () -> Boolean = { true }): Boolean = withContext(Dispatchers.IO) {
        DeviceMutationLock.mutex.withLock {
            if (!shouldDelete()) false else {
                request(method = "DELETE", path = "/v1/context/$category", authenticated = true)
                true
            }
        }
    }

    suspend fun deleteAllContext() = withContext(Dispatchers.IO) {
        DeviceMutationLock.mutex.withLock {
            request(method = "DELETE", path = "/v1/context", authenticated = true)
        }
    }

    suspend fun revokeDevice() = withContext(Dispatchers.IO) {
        DeviceMutationLock.mutex.withLock {
            request(method = "DELETE", path = "/v1/device", authenticated = true)
        }
    }

    suspend fun configureWebhook(url: String, signingSecret: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        validateWebhookTarget(url)
        request(
            method = "PUT",
            path = "/v1/webhook",
            body = JSONObject().put("url", url).put("signingSecret", signingSecret).put("enabled", enabled),
            authenticated = true,
        )
    }

    suspend fun webhookStatus() = withContext(Dispatchers.IO) {
        request(method = "GET", path = "/v1/webhook", authenticated = true)
    }

    suspend fun deleteWebhook() = withContext(Dispatchers.IO) {
        request(method = "DELETE", path = "/v1/webhook", authenticated = true)
    }

    internal suspend fun nextDeviceAction(allowedActions: Set<String>? = null): PendingPhoneAction? = withContext(Dispatchers.IO) {
        val response = request(method = "GET", path = deviceActionPath(allowedActions), authenticated = true)
        val pending = response.optJSONObject("request") ?: return@withContext null
        val requestId = pending.optString("requestId")
        val action = pending.optString("action")
        val expiresAt = runCatching { Instant.parse(pending.optString("expiresAt")) }.getOrNull() ?: return@withContext null
        if (requestId.isBlank() || action.isBlank()) return@withContext null
        PendingPhoneAction(requestId, action, pending.optJSONObject("args") ?: org.json.JSONObject(), expiresAt)
    }

    internal suspend fun isDeviceActionPending(requestId: String, allowedActions: Set<String>? = null): Boolean = withContext(Dispatchers.IO) {
        request(method = "GET", path = deviceActionPath(allowedActions), authenticated = true)
            .optJSONObject("request")?.optString("requestId") == requestId
    }

    private fun deviceActionPath(allowedActions: Set<String>?): String {
        if (allowedActions == null) return "/v1/device/actions/next"
        if (allowedActions.isEmpty()) return "/v1/device/actions/next?actions="
        val encoded = allowedActions.sorted().joinToString(",") { URLEncoder.encode(it, Charsets.UTF_8.name()) }
        return "/v1/device/actions/next?actions=$encoded"
    }

    internal suspend fun completeDeviceAction(requestId: String, status: String, result: org.json.JSONObject? = null) = withContext(Dispatchers.IO) {
        val body = org.json.JSONObject().put("status", status)
        if (result != null) body.put("result", result)
        request(
            method = "POST",
            path = "/v1/device/actions/$requestId/result",
            body = body,
            authenticated = true,
        )
    }

    internal suspend fun uploadScreenshot(requestId: String, jpeg: ByteArray): JSONObject = withContext(Dispatchers.IO) {
        require(jpeg.isNotEmpty() && jpeg.size <= 1024 * 1024) { "截图必须是非空 JPEG 且不超过 1 MiB。" }
        val response = requestBinary("POST", "/v1/device/actions/$requestId/screenshot", jpeg, "image/jpeg")
        require(response.optBoolean("ok") && response.optString("status") == "completed") { "Worker 未确认截图已安全保存。" }
        response.optJSONObject("result") ?: throw IllegalStateException("Worker 未返回截图 asset metadata。")
    }

    suspend fun sync(context: Context, preferences: android.content.SharedPreferences): SyncResult = withContext(Dispatchers.IO) {
        DeviceMutationLock.mutex.withLock {
            val uploaded = mutableListOf<String>()
            val failed = mutableListOf<String>()
            val skipped = mutableListOf<String>()

            suspend fun uploadIfEnabled(
                category: String,
                enabled: Boolean,
                afterUpload: () -> Unit = {},
                collect: () -> JSONObject?,
            ) {
                if (!enabled) return
                try {
                    val snapshot = collect()
                    if (snapshot == null) {
                        skipped += category
                        return
                    }
                    val capturedAt = snapshot.optString("capturedAt", java.time.Instant.now().toString())
                    upload(category, capturedAt, snapshot)
                    afterUpload()
                    uploaded += category
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    failed += category
                }
            }

            uploadIfEnabled("battery", preferences.getBoolean("share_battery", false)) {
                DeviceCollectors.battery(context)
            }
            uploadIfEnabled(
                "location",
                preferences.getBoolean("share_location", false),
                collect = { DeviceCollectors.location(context, preferences.getBoolean("precise_location", false)) },
                afterUpload = { preferences.edit().putBoolean("location_redaction_pending", false).apply() },
            )
            uploadIfEnabled("usage", preferences.getBoolean("share_usage", false)) {
                DeviceCollectors.usage(context)
            }
            uploadIfEnabled(
                "accessibility",
                preferences.getBoolean("share_accessibility", false) && DeviceCollectors.isAccessibilityEnabled(context),
            ) {
                DeviceCollectors.savedAccessibilitySnapshot(context)
            }
            uploadIfEnabled("device", preferences.getBoolean("share_device", false)) {
                DeviceCollectors.device(context)
            }
            uploadIfEnabled("network", preferences.getBoolean("share_network", false)) {
                DeviceCollectors.network(context)
            }
            uploadIfEnabled("storage", preferences.getBoolean("share_storage", false)) {
                DeviceCollectors.storage()
            }
            SyncResult(uploaded, failed, skipped)
        }
    }

    private fun request(
        method: String,
        path: String,
        body: JSONObject? = null,
        authenticated: Boolean = false,
        requireHttps: Boolean = false,
    ): JSONObject {
        if (authenticated && token.isNullOrBlank()) throw IllegalStateException("请先配对设备。")
        val root = baseUrl.trim().trimEnd('/')
        val parsed = runCatching { URL(root) }.getOrElse { throw IllegalArgumentException("Worker 地址无效。") }
        val localDebugHost = !requireHttps && BuildConfig.DEBUG && parsed.host.lowercase() in setOf("localhost", "127.0.0.1", "10.0.2.2")
        if (parsed.protocol != "https" && !(localDebugHost && parsed.protocol == "http")) {
            throw IllegalArgumentException("Worker 地址必须使用 HTTPS。")
        }
        if (parsed.userInfo != null || parsed.query != null || parsed.ref != null || parsed.path !in setOf("", "/") || (parsed.port != -1 && parsed.port != 443 && !localDebugHost)) {
            throw IllegalArgumentException("Worker 地址不能包含用户名、查询参数或片段。")
        }
        val connection = (URL(root + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = 12_000
            readTimeout = 15_000
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-store")
            if (authenticated) setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
        }
        return try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val errorCode = runCatching { JSONObject(text).optString("error") }.getOrDefault("")
                val message = when (errorCode) {
                    "invalid_credentials", "unauthorized" -> "设备令牌无效，请检查连接设置或重新配对。"
                    "github_auth_disabled" -> "旧版 GitHub 登录已停用；请使用 DeviceID 与手机一次性码授权。"
                    "pairing_not_configured" -> "Worker 配对服务尚未配置完成。"
                    "invalid_device_id" -> "设备 ID 无效；请生成新的 6 位 Base32 ID 后重试。"
                    "device_id_in_use", "device_id_conflict" -> "该设备 ID 已被占用，请随机生成新的 ID 后重试。"
                    "device_id_not_allowed" -> "此设备 ID 不在自托管 Worker 的 WHITELIST 中。"
                    "whitelist_misconfigured" -> "Worker 的 WHITELIST 设置格式无效，请检查六位 Base32 ID。"
                    "invalid_code", "oauth_code_expired" -> "OAuth 数字批准码无效或已过期，请在浏览器重新开始授权。"
                    "invalid_or_expired_code" -> "OAuth 请求已处理或已过期，请在浏览器重新开始授权。"
                    "access_denied" -> "你已在手机上拒绝此次 OAuth 请求。"
                    "rate_limited" -> "请求过于频繁，请稍后再试。"
                    "body_too_large" -> "快照过大，未上传。"
                    "invalid_webhook_config" -> "Webhook 地址或签名密钥无效；请检查 HTTPS 地址及签名密钥长度。"
                    "webhook_not_configured" -> "Worker 尚未设置 Webhook 加密密钥。"
                    else -> "Worker 请求失败（HTTP $status）。"
                }
                throw ApiException(message)
            }
            if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    private fun requestBinary(method: String, path: String, bytes: ByteArray, contentType: String): JSONObject {
        if (token.isNullOrBlank()) throw IllegalStateException("请先配对设备。")
        val root = baseUrl.trim().trimEnd('/')
        val parsed = runCatching { URL(root) }.getOrElse { throw IllegalArgumentException("Worker 地址无效。") }
        if (parsed.protocol != "https" || parsed.userInfo != null || parsed.query != null || parsed.ref != null || parsed.path !in setOf("", "/") || (parsed.port != -1 && parsed.port != 443)) {
            throw IllegalArgumentException("Worker 地址必须使用 HTTPS 且不能包含路径。")
        }
        val connection = (URL(root + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method; instanceFollowRedirects = false; connectTimeout = 12_000; readTimeout = 20_000; useCaches = false
            setRequestProperty("Accept", "application/json"); setRequestProperty("Cache-Control", "no-store")
            setRequestProperty("Authorization", "Bearer $token"); setRequestProperty("Content-Type", contentType)
            doOutput = true; setFixedLengthStreamingMode(bytes.size); outputStream.use { it.write(bytes) }
        }
        return try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) throw ApiException("Worker 截图上传失败（HTTP $status）。")
            if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally { connection.disconnect() }
    }

    private fun validateWebhookTarget(value: String) {
        val parsed = runCatching { URI(value) }.getOrElse { throw IllegalArgumentException("Webhook 目标必须是 HTTPS 公网域名。") }
        val hostname = parsed.host?.lowercase()?.removeSuffix(".")
        val validDnsName = hostname != null && Regex("^(?=.{1,253}$)(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}$").matches(hostname)
        val blockedSuffixes = listOf(".localhost", ".local", ".internal", ".test", ".invalid", ".example", ".onion")
        if (
            parsed.scheme != "https" || !validDnsName ||
            parsed.rawUserInfo != null || (parsed.port != -1 && parsed.port != 443) || parsed.rawFragment != null ||
            blockedSuffixes.any { hostname!!.endsWith(it) } || hostname == "home.arpa"
        ) throw IllegalArgumentException("Webhook 目标必须是 HTTPS / 443 公网域名，不能包含用户名或片段。")
    }

    class ApiException(message: String) : Exception(message)
}
