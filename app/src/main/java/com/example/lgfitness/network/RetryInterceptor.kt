package com.example.lgfitness.network

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Retries transient failures up to [NetworkConfig.MAX_ATTEMPTS] times.
 *
 * Retries: connection errors, timeouts, 408, 429, 502, 503, 504.
 * Does **not** retry: 400, 401, 403, 404, or other client errors.
 */
class RetryInterceptor(
    private val maxAttempts: Int = NetworkConfig.MAX_ATTEMPTS
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        var lastException: IOException? = null

        for (attempt in 1..maxAttempts) {
            if (attempt > 1) {
                Thread.sleep(backoffMs(attempt))
            }

            try {
                val response = chain.proceed(request)
                if (attempt < maxAttempts && shouldRetryHttp(response.code)) {
                    response.close()
                    continue
                }
                return response
            } catch (e: IOException) {
                lastException = e
                if (attempt >= maxAttempts || !isRetryableIOException(e)) {
                    throw e
                }
            }
        }

        throw lastException ?: IOException("Network request failed after $maxAttempts attempts")
    }

    private fun isRetryableIOException(e: IOException): Boolean =
        e is SocketTimeoutException ||
            e is UnknownHostException ||
            e is SSLException ||
            e.message?.contains("timeout", ignoreCase = true) == true ||
            e.message?.contains("connection", ignoreCase = true) == true ||
            e.message?.contains("failed to connect", ignoreCase = true) == true

    private fun shouldRetryHttp(code: Int): Boolean = when (code) {
        408, 429, 502, 503, 504 -> true
        in 400..499 -> false
        in 500..599 -> code !in listOf(500, 501) // retry gateway errors; avoid blind 500 spam
        else -> false
    }

    private fun backoffMs(attempt: Int): Long = 1_000L * attempt
}
