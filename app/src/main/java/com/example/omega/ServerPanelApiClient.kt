package com.example.omega

import com.example.data.ProxyConfigDraft
import com.example.data.ProxyConfigEngine
import com.example.data.ProxyProtocol
import com.example.data.SecurityType
import com.example.data.TransportType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

data class CreatedServerClient(
    val emailOrUsername: String,
    val protocol: String,
    val shareUri: String,
    val inboundPort: Int
)

/**
 * Real REST API client for user-owned 3X-UI / X-UI and Marzban panels.
 * - Enforces HTTPS by default (explicit toggle required for self-signed certs).
 * - Session cookies/tokens live strictly in memory during each operation.
 * - Credentials are never written to logs or returned in error text.
 */
class ServerPanelApiClient {

    private fun normalizeBaseUrl(rawUrl: String): Result<HttpUrl> {
        val trimmed = rawUrl.trim().trimEnd('/')
        val parsed = trimmed.toHttpUrlOrNull()
            ?: return Result.failure(IllegalArgumentException("Enter a valid panel URL (e.g. https://panel.example.com:2053)"))
        if (parsed.scheme != "https" && parsed.scheme != "http") {
            return Result.failure(IllegalArgumentException("Panel URL must use https:// or http://"))
        }
        return Result.success(parsed)
    }

    private fun buildClient(allowInsecureTls: Boolean): OkHttpClient {
        val cookies = mutableListOf<Cookie>()
        val cookieJar = object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookieList: List<Cookie>) {
                cookies.removeAll { old -> cookieList.any { it.name == old.name } }
                cookies.addAll(cookieList)
            }

            override fun loadForRequest(url: HttpUrl): List<Cookie> = cookies.toList()
        }

        val builder = OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)

        if (allowInsecureTls) {
            val trustAll = arrayOf<TrustManager>(
                object : X509TrustManager {
                    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
                }
            )
            val sslContext = SSLContext.getInstance("TLS").apply {
                init(null, trustAll, SecureRandom())
            }
            builder.sslSocketFactory(sslContext.socketFactory, trustAll[0] as X509TrustManager)
            builder.hostnameVerifier { _, _ -> true }
        }

        return builder.build()
    }

    suspend fun fetch3xUiInbounds(
        baseUrl: String,
        username: String,
        password: String,
        allowInsecureTls: Boolean
    ): Result<List<PanelInboundSummary>> = withContext(Dispatchers.IO) {
        val url = normalizeBaseUrl(baseUrl).getOrElse { return@withContext Result.failure(it) }
        if (username.isBlank() || password.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Username and password are required."))
        }
        if (url.scheme == "http" && !allowInsecureTls) {
            return@withContext Result.failure(IllegalArgumentException("Insecure HTTP URL blocked. Use HTTPS or explicitly enable self-signed/HTTP override."))
        }

        val client = buildClient(allowInsecureTls)
        val base = url.toString().trimEnd('/')

        try {
            login3xUi(client, base, username.trim(), password).getOrElse { return@withContext Result.failure(it) }

            val request = Request.Builder()
                .url("$base/panel/api/inbounds/list")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Failed to fetch inbounds (HTTP ${response.code})."))
                }
                val json = JSONObject(raw)
                if (!json.optBoolean("success", false)) {
                    return@withContext Result.failure(IllegalStateException(json.optString("msg", "Panel rejected inbound query.")))
                }
                val arr = json.optJSONArray("obj") ?: JSONArray()
                val results = mutableListOf<PanelInboundSummary>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val streamRaw = obj.optString("streamSettings", "{}")
                    val streamJson = runCatching { JSONObject(streamRaw) }.getOrElse { JSONObject() }
                    val network = streamJson.optString("network", "tcp")
                    val security = streamJson.optString("security", "none")
                    val tls = streamJson.optJSONObject("tlsSettings")
                    val reality = streamJson.optJSONObject("realitySettings")
                    val ws = streamJson.optJSONObject("wsSettings")
                    val grpc = streamJson.optJSONObject("grpcSettings")
                    val sni = reality?.optJSONArray("serverNames")?.optString(0)
                        ?: tls?.optString("serverName")
                        ?: ""
                    val pbk = reality?.optJSONObject("settings")?.optString("publicKey")
                        ?: reality?.optString("publicKey")
                        ?: ""
                    val sid = reality?.optJSONArray("shortIds")?.optString(0) ?: ""
                    val path = ws?.optString("path") ?: grpc?.optString("serviceName") ?: ""

                    results.add(
                        PanelInboundSummary(
                            id = obj.optInt("id"),
                            remark = obj.optString("remark", "Inbound-${obj.optInt("id")}"),
                            protocol = obj.optString("protocol", "vless"),
                            port = obj.optInt("port", 443),
                            network = network,
                            security = security,
                            sni = sni,
                            publicKey = pbk,
                            shortId = sid,
                            path = path
                        )
                    )
                }
                Result.success(results)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("3X-UI connection error: ${e.message}"))
        }
    }

    suspend fun create3xUiClient(
        baseUrl: String,
        username: String,
        password: String,
        allowInsecureTls: Boolean,
        inbound: PanelInboundSummary,
        clientLabel: String,
        totalGb: Int,
        expiryDays: Int
    ): Result<CreatedServerClient> = withContext(Dispatchers.IO) {
        val url = normalizeBaseUrl(baseUrl).getOrElse { return@withContext Result.failure(it) }
        if (url.scheme == "http" && !allowInsecureTls) {
            return@withContext Result.failure(IllegalArgumentException("Insecure HTTP URL blocked. Use HTTPS or explicitly enable self-signed/HTTP override."))
        }
        val base = url.toString().trimEnd('/')
        val client = buildClient(allowInsecureTls)
        val cleanLabel = clientLabel.trim().ifBlank { "omega-${UUID.randomUUID().toString().take(6)}" }
        val isTrojan = inbound.protocol.equals("trojan", ignoreCase = true)
        val newUuid = UUID.randomUUID().toString()
        val newPass = ProxyConfigEngine.generatePassword(18)
        val totalBytes = if (totalGb > 0) totalGb.toLong() * 1024L * 1024L * 1024L else 0L
        val expiryMs = if (expiryDays > 0) System.currentTimeMillis() + expiryDays.toLong() * 86_400_000L else 0L

        try {
            login3xUi(client, base, username.trim(), password).getOrElse { return@withContext Result.failure(it) }

            val clientEntry = JSONObject().apply {
                if (isTrojan) {
                    put("password", newPass)
                } else {
                    put("id", newUuid)
                    if (inbound.security.equals("reality", true) && inbound.network.equals("tcp", true)) {
                        put("flow", "xtls-rprx-vision")
                    }
                }
                put("email", cleanLabel)
                put("limitIp", 0)
                put("totalGB", totalBytes)
                put("expiryTime", expiryMs)
                put("enable", true)
                put("tgId", "")
                put("subId", UUID.randomUUID().toString().replace("-", "").take(12))
            }

            val settingsPayload = JSONObject().put("clients", JSONArray().put(clientEntry)).toString()
            val bodyJson = JSONObject()
                .put("id", inbound.id)
                .put("settings", settingsPayload)
                .toString()

            val request = Request.Builder()
                .url("$base/panel/api/inbounds/addClient")
                .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Panel returned HTTP ${response.code} creating client."))
                }
                val res = JSONObject(raw)
                if (!res.optBoolean("success", false)) {
                    return@withContext Result.failure(IllegalStateException(res.optString("msg", "Failed to add client on server.")))
                }
            }

            val draft = ProxyConfigDraft(
                protocol = if (isTrojan) ProxyProtocol.TROJAN else ProxyProtocol.VLESS,
                remark = cleanLabel,
                address = url.host,
                port = inbound.port.toString(),
                uuid = newUuid,
                trojanPassword = newPass,
                flow = if (!isTrojan && inbound.security.equals("reality", true) && inbound.network.equals("tcp", true)) "xtls-rprx-vision" else "none",
                transport = TransportType.fromWire(inbound.network),
                wsPath = inbound.path.ifBlank { "/ws" },
                grpcServiceName = inbound.path.ifBlank { "grpc" },
                security = SecurityType.fromWire(inbound.security),
                sni = inbound.sni.ifBlank { url.host },
                realityPublicKey = inbound.publicKey,
                realityShortId = inbound.shortId
            )

            Result.success(
                CreatedServerClient(
                    emailOrUsername = cleanLabel,
                    protocol = if (isTrojan) "Trojan" else "VLESS",
                    shareUri = ProxyConfigEngine.buildShareUri(draft),
                    inboundPort = inbound.port
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Client creation failed: ${e.message}"))
        }
    }

    suspend fun createMarzbanUser(
        baseUrl: String,
        adminUsername: String,
        adminPassword: String,
        allowInsecureTls: Boolean,
        newUsername: String,
        protocol: ProxyProtocol,
        dataLimitGb: Int,
        expiryDays: Int
    ): Result<CreatedServerClient> = withContext(Dispatchers.IO) {
        val url = normalizeBaseUrl(baseUrl).getOrElse { return@withContext Result.failure(it) }
        val base = url.toString().trimEnd('/')
        if (url.scheme == "http" && !allowInsecureTls) {
            return@withContext Result.failure(IllegalArgumentException("Use HTTPS or explicitly enable self-signed/HTTP override."))
        }

        val client = buildClient(allowInsecureTls)
        val cleanName = newUsername.trim().ifBlank { "omega_${UUID.randomUUID().toString().take(6)}" }

        try {
            val tokenForm = FormBody.Builder()
                .add("username", adminUsername.trim())
                .add("password", adminPassword)
                .build()

            val tokenReq = Request.Builder()
                .url("$base/api/admin/token")
                .post(tokenForm)
                .build()

            val accessToken = client.newCall(tokenReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Marzban auth failed (HTTP ${resp.code})."))
                }
                JSONObject(raw).optString("access_token").takeIf { it.isNotBlank() }
                    ?: return@withContext Result.failure(IllegalStateException("No access token returned by Marzban."))
            }

            val proxiesObj = JSONObject().apply {
                if (protocol == ProxyProtocol.VLESS) {
                    put("vless", JSONObject())
                } else {
                    put("trojan", JSONObject())
                }
            }
            val expireEpochSec = if (expiryDays > 0) (System.currentTimeMillis() / 1000L) + expiryDays.toLong() * 86_400L else JSONObject.NULL
            val dataLimitBytes = if (dataLimitGb > 0) dataLimitGb.toLong() * 1024L * 1024L * 1024L else 0L

            val userBody = JSONObject()
                .put("username", cleanName)
                .put("proxies", proxiesObj)
                .put("data_limit", dataLimitBytes)
                .put("expire", expireEpochSec)
                .put("status", "active")
                .toString()

            val createReq = Request.Builder()
                .url("$base/api/user")
                .header("Authorization", "Bearer $accessToken")
                .post(userBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(createReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Marzban user creation failed (HTTP ${resp.code})."))
                }
                val json = JSONObject(raw)
                val links = json.optJSONArray("links") ?: JSONArray()
                val firstLink = (0 until links.length())
                    .mapNotNull { links.optString(it).takeIf { s -> s.isNotBlank() } }
                    .firstOrNull { it.startsWith(protocol.scheme + "://", ignoreCase = true) }
                    ?: links.optString(0, json.optString("subscription_url", ""))

                Result.success(
                    CreatedServerClient(
                        emailOrUsername = cleanName,
                        protocol = protocol.label,
                        shareUri = firstLink,
                        inboundPort = 443
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Marzban API error: ${e.message}"))
        }
    }

    private fun login3xUi(
        client: OkHttpClient,
        base: String,
        username: String,
        password: String
    ): Result<Unit> {
        val form = FormBody.Builder()
            .add("username", username)
            .add("password", password)
            .build()
        val req = Request.Builder()
            .url("$base/login")
            .post(form)
            .build()
        return client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return@use Result.failure(IllegalStateException("3X-UI login failed (HTTP ${resp.code})."))
            }
            val success = runCatching { JSONObject(raw).optBoolean("success", true) }.getOrDefault(true)
            if (!success) {
                return@use Result.failure(IllegalStateException("Invalid 3X-UI username or password."))
            }
            Result.success(Unit)
        }
    }
}
