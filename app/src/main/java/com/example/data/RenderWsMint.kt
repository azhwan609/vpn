package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object RenderWsMint {
    const val BASE_URL = "https://omega-ws-core.onrender.com"
    private val http = OkHttpClient.Builder().connectTimeout(60, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).writeTimeout(30, TimeUnit.SECONDS).build()
    fun parseMintUri(json: String): String? =
        Regex("\"uri\"\\s*:\\s*\"([^\"]+)\"").find(json)?.groupValues?.getOrNull(1)?.takeIf { it.startsWith("vless://") }
    suspend fun mint(adminToken: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val token = adminToken.trim()
            require(token.isNotBlank()) { "Render admin token is empty" }
            val payload = JSONObject().put("days", 3650).put("label", "Shiwa Render").toString()
            val req = Request.Builder().url("$BASE_URL/api/mint").header("Authorization", "Bearer $token").post(payload.toRequestBody("application/json".toMediaType())).build()
            http.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                check(resp.isSuccessful) {
                    when (resp.code) {
                        401 -> "Render rejected the token (401). Check WS_ADMIN_TOKEN in Render > omega-ws-core > Environment"
                        503 -> "Mint is disabled on the Render service (WS_ADMIN_TOKEN not set)"
                        else -> "Render mint failed (HTTP " + resp.code + ")"
                    }
                }
                parseMintUri(body) ?: error("Render mint response had no VLESS URI")
            }
        }
    }
}
