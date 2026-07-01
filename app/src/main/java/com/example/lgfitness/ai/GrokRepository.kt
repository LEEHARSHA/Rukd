package com.example.lgfitness.ai

import com.example.lgfitness.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class GrokRepository(private val apiKey: String) {

    companion object {
        private const val REQUEST_TIMEOUT_MS = 60_000L
        private const val MAX_HISTORY_MESSAGES = 20
        private const val BASE_URL = "https://api.x.ai/"
        
        const val PRIMARY_MODEL = "grok-2-1212"
        const val FALLBACK_MODEL = "grok-2-latest"

        val SYSTEM_PROMPT = """
You are Anup Fitness AI Coach, an elite fitness coach.
Provide evidence-based fitness, nutrition, workout, supplement, recovery, hydration and lifestyle guidance.
Always consider the user's stored profile and goals.
Keep answers practical and concise.
Never provide dangerous medical advice.
""".trimIndent()
    }

    private val apiService: GrokApiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(REQUEST_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .readTimeout(REQUEST_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .writeTimeout(REQUEST_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .client(client)
            .build()
            .create(GrokApiService::class.java)
    }

    fun isConfigured(): Boolean = apiKey.isNotBlank()

    suspend fun warmUp() {
        // Grok API doesn't need pre-initialization like Gemini SDK might
    }

    suspend fun sendMessage(
        userMessage: String,
        history: List<ChatMessage>,
        userContext: AiCoachUserContext
    ): Result<String> {
        if (!isConfigured()) {
            return Result.failure(
                IllegalStateException(
                    "Grok API key not configured. Add GROK_API_KEY to local.properties and rebuild."
                )
            )
        }

        return withContext(Dispatchers.IO) {
            try {
                withTimeout(REQUEST_TIMEOUT_MS) {
                    val response = executeSend(PRIMARY_MODEL, userMessage, history, userContext)
                    Result.success(response)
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
        val messages = mutableListOf<GrokMessage>()
        
        // System prompt
        messages.add(GrokMessage(role = "system", content = SYSTEM_PROMPT))
        
        // User context as a system-like message or part of first user message
        messages.add(GrokMessage(role = "system", content = userContext.toContextBlock()))

        // History
        val recentHistory = history
            .filter { !it.isLoading && !it.isError }
            .takeLast(MAX_HISTORY_MESSAGES)
            
        messages.addAll(recentHistory.map { msg ->
            GrokMessage(
                role = if (msg.isUser) "user" else "assistant",
                content = msg.text
            )
        })

        // Current message
        messages.add(GrokMessage(role = "user", content = userMessage.trim()))

        val request = GrokChatRequest(
            model = modelName,
            messages = messages
        )

        val response = apiService.getChatCompletion(
            authorization = "Bearer $apiKey",
            request = request
        )

        val text = response.choices.firstOrNull()?.message?.content?.trim()
        if (text.isNullOrBlank()) {
            throw IllegalStateException("Empty response from Grok")
        }
        return text
    }
}
