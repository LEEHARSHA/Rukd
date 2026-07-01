package com.example.lgfitness.network

import java.util.concurrent.TimeUnit

/**
 * Central networking constants for the Anup Fitness Coach API.
 *
 * **Why 60-second timeouts?**
 * The production API is hosted on [Render's free tier](https://render.com/docs/free).
 * After ~15 minutes of inactivity the service sleeps; the first request after sleep
 * (cold start) often needs **30–60 seconds** before the JVM and MongoDB connection pool
 * are ready. Shorter client timeouts caused false failures while the server was still
 * waking up.
 */
object NetworkConfig {

    /** Production backend (Render). Emulator local dev: use debug override in [RetrofitClient]. */
    const val PRODUCTION_BASE_URL = "https://rukd.onrender.com/"

    /** Local backend from Android emulator (localhost on host machine). */
    const val EMULATOR_LOCAL_BASE_URL = "http://10.0.2.2:5000/"

    val CONNECT_TIMEOUT = 60L to TimeUnit.SECONDS
    val READ_TIMEOUT = 60L to TimeUnit.SECONDS
    val WRITE_TIMEOUT = 60L to TimeUnit.SECONDS

    /** Max attempts per call (initial try + retries). */
    const val MAX_ATTEMPTS = 3

    /** After this wait, show Render cold-start hint while the request is still in flight. */
    const val COLD_START_HINT_THRESHOLD_MS = 12_000L

    /** Responses slower than this are treated as a cold start for error copy. */
    const val COLD_START_DETECTED_MS = 20_000L
}
