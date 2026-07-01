package com.example.lgfitness.network

import android.util.Log
import org.json.JSONObject
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Maps exceptions and HTTP errors to user-friendly copy for production UI.
 */
object NetworkErrorMapper {

    private const val TAG = "ANUP_NETWORK"

    fun mapThrowable(throwable: Throwable): String {
        Log.w(TAG, "Network error", throwable)
        return when (throwable) {
            is UnknownHostException -> "No internet connection."
            is ConnectException -> if (NetworkStatus.lastRequestWasSlowWake) {
                "Server is waking up. Please wait a few moments."
            } else {
                "Unable to reach server."
            }
            is SocketTimeoutException -> if (NetworkStatus.lastRequestWasSlowWake) {
                "Server is waking up. Please wait a few moments."
            } else {
                "Request timed out. Please try again."
            }
            is SSLException -> "Secure connection failed. Please try again."
            is IOException -> {
                val msg = throwable.message.orEmpty()
                when {
                    msg.contains("timeout", ignoreCase = true) ->
                        "Request timed out. Please try again."
                    msg.contains("Unable to resolve host", ignoreCase = true) ->
                        "No internet connection."
                    msg.contains("Failed to connect", ignoreCase = true) ->
                        if (NetworkStatus.lastRequestWasSlowWake) {
                            "Server is waking up. Please wait a few moments."
                        } else {
                            "Unable to reach server."
                        }
                    NetworkStatus.lastRequestWasSlowWake ->
                        "Server is waking up. Please wait a few moments."
                    else -> "Unable to reach server."
                }
            }
            else -> throwable.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Something went wrong. Please try again."
        }
    }

    fun mapHttpResponse(response: Response<*>): String {
        val code = response.code()
        return when (code) {
            400 -> parseServerMessage(response) ?: "Invalid request."
            401, 403 -> parseServerMessage(response) ?: "Authentication failed. Please sign in again."
            404 -> parseServerMessage(response) ?: "The requested resource was not found."
            408 -> "Request timed out. Please try again."
            429 -> "Too many requests. Please wait and try again."
            in 500..599 -> if (NetworkStatus.lastRequestWasSlowWake) {
                "Server is waking up. Please wait a few moments."
            } else {
                parseServerMessage(response) ?: "Server error. Please try again later."
            }
            else -> parseServerMessage(response) ?: (response.message().ifBlank { "Request failed ($code)" })
        }
    }

    private fun parseServerMessage(response: Response<*>): String? {
        return try {
            val body = response.errorBody()?.string().orEmpty()
            if (body.isBlank()) return null
            JSONObject(body).optString("message").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }
}
