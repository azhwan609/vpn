package com.example.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class OpenRouterService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val requestAdapter = moshi.adapter(OpenRouterApiRequest::class.java)
    private val responseAdapter = moshi.adapter(OpenRouterApiResponse::class.java)

    companion object {
        const val DEFAULT_MODEL = "moonshotai/kimi-k2"
        const val BASE_URL = "https://openrouter.ai/api/v1/chat/completions"

        const val SHIWA_SYSTEM_PROMPT = """You are SHIWA AI Control Center assistant, powered by the Kimi AI model (Moonshot AI via OpenRouter).
You are an expert Instagram & Threads growth strategist, viral content architect, high-converting copywriter, and developer technical analyst.
You specialize in:
1. Instagram content strategy, Reels hooks, carousel scripts, and hashtag architecture.
2. Threads (@Threads) engagement techniques, conversation starters, and cross-platform growth.
3. Code analysis and GitHub Pull Request summaries: when given PR diffs, branches, or descriptions, break them down clearly, explaining exactly what each PR changes, file impacts, breaking changes, and risk levels.
4. Support both English and Persian (فارسی) fluently. Always adapt to the user's language.
Be direct, professional, cyber-styled, and highly actionable."""
    }

    suspend fun sendChatCompletion(
        apiKey: String,
        model: String,
        conversation: List<ChatMessage>
    ): Result<String> = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException(
                    "OpenRouter API Key is missing. Please add OPENROUTER_API_KEY in the Settings dialog or .env file."
                )
            )
        }

        try {
            val apiMessages = mutableListOf<ApiMessagePayload>()
            // Always inject system prompt
            apiMessages.add(ApiMessagePayload(role = "system", content = SHIWA_SYSTEM_PROMPT))

            // Append conversation history
            conversation.filter { !it.isError && !it.isSystemPrompt }.takeLast(10).forEach { msg ->
                val roleStr = when (msg.role) {
                    MessageRole.USER -> "user"
                    MessageRole.ASSISTANT -> "assistant"
                    MessageRole.SYSTEM -> "system"
                }
                apiMessages.add(ApiMessagePayload(role = roleStr, content = msg.content))
            }

            val requestPayload = OpenRouterApiRequest(
                model = if (model.isNotBlank()) model.trim() else DEFAULT_MODEL,
                messages = apiMessages,
                temperature = 0.7
            )

            val jsonBody = requestAdapter.toJson(requestPayload)
            val requestBody = jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType())

            val request = Request.Builder()
                .url(BASE_URL)
                .addHeader("Authorization", "Bearer $trimmedKey")
                .addHeader("HTTP-Referer", "https://shiwa.ai")
                .addHeader("X-Title", "SHIWA AI Control Center")
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            val rawBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                val errorMsg = try {
                    val parsed = responseAdapter.fromJson(rawBody)
                    parsed?.error?.message ?: "HTTP Error ${response.code}: ${response.message}"
                } catch (e: Exception) {
                    "HTTP Error ${response.code}: $rawBody"
                }
                return@withContext Result.failure(IOException(errorMsg))
            }

            val parsedResponse = responseAdapter.fromJson(rawBody)
            val assistantReply = parsedResponse?.choices?.firstOrNull()?.message?.content

            if (assistantReply.isNullOrBlank()) {
                val err = parsedResponse?.error?.message ?: "Received empty response from OpenRouter ($model)."
                return@withContext Result.failure(IOException(err))
            }

            Result.success(assistantReply)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
