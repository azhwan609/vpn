package com.example.omega

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Node shape of the Go control-plane API (server/backend/main.go). */
@JsonClass(generateAdapter = true)
data class ControlPlaneNodeDto(
    @param:Json(name = "id") val id: String = "",
    @param:Json(name = "name") val name: String = "",
    @param:Json(name = "country_code") val countryCode: String = "",
    @param:Json(name = "city") val city: String = "",
    @param:Json(name = "host") val host: String = "",
    @param:Json(name = "port") val port: Int = 0,
    @param:Json(name = "protocol") val protocol: String = "",
    @param:Json(name = "share_uri") val shareUri: String = "",
    @param:Json(name = "expected_static_ip") val expectedStaticIp: String = "",
    @param:Json(name = "provider_name") val providerName: String = "",
    @param:Json(name = "static_verified_by_provider") val staticVerifiedByProvider: Boolean = false,
    @param:Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
internal data class EgressDto(@param:Json(name = "egress_ip") val ip: String = "")

@JsonClass(generateAdapter = true)
internal data class NodesResponseDto(
    @param:Json(name = "nodes") val nodes: List<ControlPlaneNodeDto> = emptyList()
)

/**
 * HTTPS-only client for the Omega control-plane API deployed on Render
 * (GET/POST/DELETE /api/v1/nodes, GET /api/v1/egress, GET /health).
 * The base URL and Bearer token live in [SecureCredentialStore] (Android Keystore AES-256-GCM);
 * secrets are never hardcoded and never logged.
 */
class ControlPlaneApiClient(
    private val store: SecureCredentialStore,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        const val KEY_BASE_URL = "control_plane_base_url"
        const val KEY_TOKEN = "control_plane_token"
        private val JSON_MEDIA = "application/json".toMediaType()
    }

    private val moshi: Moshi = Moshi.Builder().build()
    private val nodeAdapter = moshi.adapter(ControlPlaneNodeDto::class.java)
    private val nodeListAdapter = moshi.adapter(NodesResponseDto::class.java)
    private val egressAdapter = moshi.adapter(EgressDto::class.java)

    fun saveCredentials(baseUrl: String, token: String) {
        store.putSecret(KEY_BASE_URL, baseUrl.trim().trimEnd('/'))
        store.putSecret(KEY_TOKEN, token.trim())
    }

    fun saveBaseUrl(baseUrl: String) {
        store.putSecret(KEY_BASE_URL, baseUrl.trim().trimEnd('/'))
    }

    fun savedBaseUrl(): String = store.getSecret(KEY_BASE_URL).orEmpty()
    fun hasToken(): Boolean = !store.getSecret(KEY_TOKEN).isNullOrBlank()
    fun clearCredentials() {
        store.removeSecret(KEY_BASE_URL)
        store.removeSecret(KEY_TOKEN)
    }

    private fun baseUrl(): String {
        val raw = savedBaseUrl()
        require(raw.isNotBlank()) { "Control-plane base URL is not configured" }
        val lower = raw.lowercase()
        val isLocal = lower.startsWith("http://localhost") || lower.startsWith("http://127.0.0.1")
        require(lower.startsWith("https://") || isLocal) {
            "Control-plane base URL must use HTTPS"
        }
        return raw
    }

    private fun authedRequest(path: String): Request.Builder {
        val token = store.getSecret(KEY_TOKEN).orEmpty()
        require(token.isNotBlank()) { "Control-plane API token is not configured" }
        return Request.Builder()
            .url(baseUrl() + path)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
    }

    suspend fun health(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(baseUrl() + "/health").get().build()
            http.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    suspend fun listNodes(): List<ControlPlaneNodeDto> = withContext(Dispatchers.IO) {
        val req = authedRequest("/api/v1/nodes").get().build()
        http.newCall(req).execute().use { resp ->
            check(resp.isSuccessful) { "Control plane list failed (HTTP ${resp.code})" }
            val body = resp.body?.string().orEmpty()
            nodeListAdapter.fromJson(body)?.nodes.orEmpty()
        }
    }

    suspend fun createNode(node: ControlPlaneNodeDto): ControlPlaneNodeDto =
        withContext(Dispatchers.IO) {
            val payload = nodeAdapter.toJson(node)
            val req = authedRequest("/api/v1/nodes")
                .post(payload.toRequestBody(JSON_MEDIA))
                .build()
            http.newCall(req).execute().use { resp ->
                check(resp.isSuccessful) { "Control plane create failed (HTTP ${resp.code})" }
                val body = resp.body?.string().orEmpty()
                nodeAdapter.fromJson(body) ?: node
            }
        }

    suspend fun deleteNode(id: String) = withContext(Dispatchers.IO) {
        val req = authedRequest("/api/v1/nodes/$id").delete().build()
        http.newCall(req).execute().use { resp ->
            check(resp.isSuccessful) { "Control plane delete failed (HTTP ${resp.code})" }
        }
    }

    /** Server-observed egress IP (control-plane view), or null when unreachable. */
    suspend fun egressIp(): String? = withContext(Dispatchers.IO) {
        runCatching {
            val req = authedRequest("/api/v1/egress").get().build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null
                else egressAdapter.fromJson(resp.body?.string().orEmpty())?.ip?.ifBlank { null }
            }
        }.getOrNull()
    }

    fun dtoToOmegaNode(dto: ControlPlaneNodeDto): OmegaServerNode = OmegaServerNode(
        id = dto.id.ifBlank { UUID.randomUUID().toString() },
        name = dto.name.ifBlank { dto.host },
        countryCode = dto.countryCode,
        city = dto.city,
        host = dto.host,
        port = dto.port,
        shareUri = dto.shareUri,
        expectedStaticIp = dto.expectedStaticIp,
        providerName = dto.providerName,
        staticVerifiedByProvider = dto.staticVerifiedByProvider
    )

    fun omegaToDto(node: OmegaServerNode): ControlPlaneNodeDto = ControlPlaneNodeDto(
        id = node.id,
        name = node.name,
        countryCode = node.countryCode,
        city = node.city,
        host = node.host,
        port = node.port,
        protocol = node.vpnProtocol.lowercase(),
        shareUri = node.shareUri,
        expectedStaticIp = node.expectedStaticIp,
        providerName = node.providerName,
        staticVerifiedByProvider = node.staticVerifiedByProvider
    )
}
