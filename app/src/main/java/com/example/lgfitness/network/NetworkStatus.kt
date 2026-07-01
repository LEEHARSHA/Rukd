package com.example.lgfitness.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Live network UX signals (cold-start hint while a request is in flight).
 * Observed from Compose when [com.example.lgfitness.MainViewModel.isLoading] is true.
 */
object NetworkStatus {

    private val _loadingHint = MutableStateFlow<String?>(null)
    val loadingHint: StateFlow<String?> = _loadingHint.asStateFlow()

    @Volatile
    var lastRequestWasSlowWake: Boolean = false
        private set

    internal fun setColdStartHint(message: String) {
        _loadingHint.value = message
    }

    internal fun clearColdStartHint() {
        _loadingHint.value = null
    }

    internal fun recordSlowWake() {
        lastRequestWasSlowWake = true
    }

    fun clearSlowWakeFlag() {
        lastRequestWasSlowWake = false
    }
}
