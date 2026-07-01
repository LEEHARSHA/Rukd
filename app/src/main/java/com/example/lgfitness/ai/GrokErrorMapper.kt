package com.example.lgfitness.ai

import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

object GrokErrorMapper {
    fun toUserMessage(error: Throwable): String {
        return when (error) {
            is SocketTimeoutException -> "The AI Coach is taking too long to respond. Please try again."
            is IOException -> "Connection lost. Please check your internet."
            is HttpException -> {
                when (error.code()) {
                    401 -> "Invalid Grok API key. Check GROK_API_KEY in local.properties."
                    429 -> "AI Coach is busy right now (Rate Limit). Please wait a moment."
                    500 -> "Grok servers are having trouble. Try again later."
                    else -> "AI Service Error (${error.code()}). Please try again."
                }
            }
            is IllegalStateException -> error.message ?: "Something went wrong with the AI."
            else -> "An unexpected error occurred. Please try again."
        }
    }
}
