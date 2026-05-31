package com.example.lgfitness.ai

object GeminiErrorMapper {

    fun toUserMessage(error: Throwable): String {
        val raw = buildString {
            append(error.message.orEmpty())
            error.cause?.message?.let { append(' ').append(it) }
        }.lowercase()

        return when {
            raw.contains("quota") || raw.contains("rate limit") || raw.contains("429") ->
                "AI Coach is temporarily unavailable.\nPlease try again in a few moments."

            raw.contains("api key not configured") ->
                "AI Coach is not configured. Add GEMINI_API_KEY to local.properties and rebuild the app."

            raw.contains("invalid api key") || raw.contains("api_key_invalid") ->
                "Invalid Gemini API key. Check GEMINI_API_KEY in local.properties."

            raw.contains("unable to resolve host") ||
                raw.contains("network") ||
                raw.contains("connection") ||
                raw.contains("timeout") ||
                raw.contains("timed out") ->
                "Network error. Check your connection and try again."

            raw.contains("empty response") ->
                "No response from AI Coach. Please try again."

            else ->
                "Something went wrong. Please try again in a moment."
        }
    }
}
