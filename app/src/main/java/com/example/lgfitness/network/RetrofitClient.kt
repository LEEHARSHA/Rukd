package com.example.lgfitness.network

import com.example.lgfitness.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Single production [Retrofit] / [OkHttpClient] for all backend APIs:
 * auth, workouts, nutrition, water, sleep, progress, coach dashboard, etc.
 *
 * Grok AI Coach uses its own Retrofit client in GrokRepository for OpenAI-compatible communication.
 *
 * **60-second timeouts** tolerate [Render free-tier cold starts](https://render.com/docs/free):
 * after inactivity the service sleeps and the first request may need 30–60s to respond.
 */
object RetrofitClient {

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(NetworkConfig.CONNECT_TIMEOUT.first, NetworkConfig.CONNECT_TIMEOUT.second)
            .readTimeout(NetworkConfig.READ_TIMEOUT.first, NetworkConfig.READ_TIMEOUT.second)
            .writeTimeout(NetworkConfig.WRITE_TIMEOUT.first, NetworkConfig.WRITE_TIMEOUT.second)
            // Outermost interceptor runs first on outbound requests
            .addInterceptor(RetryInterceptor())
            .addInterceptor(RenderColdStartInterceptor())
            .addInterceptor(loggingInterceptor)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(resolveBaseUrl())
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    /** All ViewModel / API calls must use this instance (no duplicate clients). */
    val instance: ApiService by lazy {
        retrofit.create(ApiService::class.java)
    }

    /** Debug: switch to [NetworkConfig.EMULATOR_LOCAL_BASE_URL] for local Node testing. */
    private fun resolveBaseUrl(): String = NetworkConfig.PRODUCTION_BASE_URL
}
