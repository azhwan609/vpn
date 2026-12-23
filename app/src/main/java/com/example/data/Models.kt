package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val role: MessageRole,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isError: Boolean = false,
    val isSystemPrompt: Boolean = false
)

enum class MessageRole {
    USER, ASSISTANT, SYSTEM
}

@JsonClass(generateAdapter = true)
data class OpenRouterApiRequest(
    @param:Json(name = "model") val model: String,
    @param:Json(name = "messages") val messages: List<ApiMessagePayload>,
    @param:Json(name = "temperature") val temperature: Double = 0.7
)

@JsonClass(generateAdapter = true)
data class ApiMessagePayload(
    @param:Json(name = "role") val role: String,
    @param:Json(name = "content") val content: String
)

@JsonClass(generateAdapter = true)
data class OpenRouterApiResponse(
    @param:Json(name = "id") val id: String? = null,
    @param:Json(name = "choices") val choices: List<ApiChoice>? = null,
    @param:Json(name = "error") val error: ApiErrorPayload? = null
)

@JsonClass(generateAdapter = true)
data class ApiChoice(
    @param:Json(name = "index") val index: Int? = null,
    @param:Json(name = "message") val message: ApiMessagePayload? = null
)

@JsonClass(generateAdapter = true)
data class ApiErrorPayload(
    @param:Json(name = "message") val message: String? = null,
    @param:Json(name = "code") val code: Any? = null
)

enum class NavSection(val label: String, val subtitle: String = "") {
    OMEGA_DASHBOARD("OMEGA TITAN", "Dual VPN & Proxy Control"),
    OMEGA_SERVERS("Servers & Profiles", "Nodes, Static IP & Routing"),
    OMEGA_SECURITY_PANEL("Security & Panel API", "3X-UI, Marzban & Validation"),
    PROXY_CONFIG("VLESS / Trojan Panel", "Config Builder & Settings"),
    CREATOR_DASHBOARD("CREATOR DASHBOARD", "Performance & Reach"),
    AI_CHAT("AI Chat", "Powered by Kimi AI"),
    AI_VIP("AI VIP", "VIP Algorithm Insights"),
    CONVERT_TO_LINK("Convert To Link", "Bio & Tracking Links"),
    COMMAND_CONSOLE("Command Console", "Terminal & GitHub PRs"),
    CONTENT_STUDIO("Content Studio", "Post & Reels Generator"),
    THREADS("@Threads", "In-App Threads Workspace")
}

data class QuickPreset(
    val title: String,
    val prompt: String,
    val iconName: String,
    val tag: String
)
