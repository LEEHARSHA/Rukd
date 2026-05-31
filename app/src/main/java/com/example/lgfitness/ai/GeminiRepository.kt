package com.example.lgfitness.ai

import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class GeminiRepository(private val apiKey: String) {

    companion object {
        private const val REQUEST_TIMEOUT_MS = 60_000L
        private const val MAX_HISTORY_MESSAGES = 20

        const val PRIMARY_MODEL = "gemini-2.0-flash"
        const val FALLBACK_MODEL = "gemini-1.5-flash"

        val SYSTEM_PROMPT = """
You are RUKD AI Coach, an elite fitness coach.
Provide evidence-based fitness, nutrition, workout, supplement, recovery, hydration and lifestyle guidance.
Always consider the user's stored profile and goals.
Keep answers practical and concise.
Never provide dangerous medical advice.
""".trimIndent()
    }

    @Volatile
    private var warmedUp = false

    fun isConfigured(): Boolean = apiKey.isNotBlank()

    /** Pre-initialize the model off the main thread to avoid first-request jank/ANR. */
    suspend fun warmUp() {
        if (!isConfigured() || warmedUp) return
        withContext(Dispatchers.IO) {
            createModel(PRIMARY_MODEL)
            warmedUp = true
        }
    }

    private fun createModel(modelName: String): GenerativeModel {
        return GenerativeModel(
            modelName = modelName,
            apiKey = apiKey,
            systemInstruction = content { text(SYSTEM_PROMPT) }
        )
    }

    suspend fun sendMessage(
        userMessage: String,
        history: List<ChatMessage>,
        userContext: AiCoachUserContext
    ): Result<String> {
        if (!isConfigured()) {
            return Result.failure(
                IllegalStateException(
                    "Gemini API key not configured. Add GEMINI_API_KEY to local.properties and rebuild."
                )
            )
        }

        return withContext(Dispatchers.IO) {
            try {
                withTimeout(REQUEST_TIMEOUT_MS) {
                    val primary = runCatching { executeSend(PRIMARY_MODEL, userMessage, history, userContext) }
                    if (primary.isSuccess) {
                        primary
                    } else {
                        val error = primary.exceptionOrNull()
                        if (error != null && isQuotaOrRateLimit(error)) {
                            runCatching { executeSend(FALLBACK_MODEL, userMessage, history, userContext) }
                        } else {
                            primary
                        }
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private suspend fun executeSend(
        modelName: String,
        userMessage: String,
        history: List<ChatMessage>,
        userContext: AiCoachUserContext
    ): String {
        val recentHistory = history
            .filter { !it.isLoading && !it.isError }
            .takeLast(MAX_HISTORY_MESSAGES)

        val geminiHistory = recentHistory.map { msg ->
            content(role = if (msg.isUser) "user" else "model") {
                text(msg.text)
            }
        }

        val model = createModel(modelName)
        val chat = model.startChat(history = geminiHistory)
        val contextualMessage = buildString {
            appendLine(userContext.toContextBlock())
            appendLine()
            append("User message: ")
            append(userMessage.trim())
        }

        val response = chat.sendMessage(contextualMessage)
        val text = response.text?.trim()
        if (text.isNullOrBlank()) {
            throw IllegalStateException("Empty response from Gemini")
        }
        return text
    }

    private fun isQuotaOrRateLimit(error: Throwable): Boolean {
        val msg = error.message?.lowercase().orEmpty()
        return msg.contains("quota") || msg.contains("rate limit") || msg.contains("429")
    }
}
