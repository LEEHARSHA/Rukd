package com.example.lgfitness.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Detects Render free-tier cold starts: shows a loading hint if the server has not
 * responded within [NetworkConfig.COLD_START_HINT_THRESHOLD_MS].
 */
class RenderColdStartInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val startMs = System.currentTimeMillis()
        var hintThread: Thread? = null

        try {
            hintThread = Thread {
                try {
                    Thread.sleep(NetworkConfig.COLD_START_HINT_THRESHOLD_MS)
                    NetworkStatus.setColdStartHint(
                        "Server is starting. This may take up to one minute."
                    )
                } catch (_: InterruptedException) {
                    // Request finished or was cancelled
                }
            }.apply {
                isDaemon = true
                name = "render-cold-start-hint"
                start()
            }

            return chain.proceed(chain.request())
        } finally {
            hintThread?.interrupt()
            NetworkStatus.clearColdStartHint()
            val elapsed = System.currentTimeMillis() - startMs
            if (elapsed >= NetworkConfig.COLD_START_DETECTED_MS) {
                NetworkStatus.recordSlowWake()
            } else {
                NetworkStatus.clearSlowWakeFlag()
            }
        }
    }
}
