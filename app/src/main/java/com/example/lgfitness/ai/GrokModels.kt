package com.example.lgfitness.ai

import com.google.gson.annotations.SerializedName

data class GrokChatRequest(
    val model: String,
    val messages: List<GrokMessage>,
    val stream: Boolean = false
)

data class GrokMessage(
    val role: String,
    val content: String
)

data class GrokChatResponse(
    val id: String,
    val choices: List<GrokChoice>
)

data class GrokChoice(
    val message: GrokMessage
)

interface GrokApiService {
    @retrofit2.http.POST("v1/chat/completions")
    suspend fun getChatCompletion(
        @retrofit2.http.Header("Authorization") authorization: String,
        @retrofit2.http.Body request: GrokChatRequest
    ): GrokChatResponse
}
