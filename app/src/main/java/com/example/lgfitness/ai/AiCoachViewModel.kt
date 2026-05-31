package com.example.lgfitness.ai

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AiCoachUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val inputEnabled: Boolean = true
)

class AiCoachViewModel(
    application: Application,
    apiKey: String
) : AndroidViewModel(application) {

    private val repository = GeminiRepository(apiKey)
    private val historyStore = ChatHistoryStore(application)

    private val _uiState = MutableStateFlow(AiCoachUiState())
    val uiState: StateFlow<AiCoachUiState> = _uiState.asStateFlow()

    private var currentUserId: String? = null

    fun initialize(userId: String) {
        if (currentUserId == userId && _uiState.value.messages.isNotEmpty()) return
        currentUserId = userId
        viewModelScope.launch(Dispatchers.IO) {
            repository.warmUp()
            val saved = historyStore.load(userId)
            val initialState = AiCoachUiState(
                messages = if (saved.isEmpty()) welcomeMessages() else saved,
                inputEnabled = repository.isConfigured()
            )
            withContext(Dispatchers.Main) {
                _uiState.value = initialState
                if (!repository.isConfigured()) {
                    _uiState.update {
                        it.copy(error = GeminiErrorMapper.toUserMessage(
                            IllegalStateException("Gemini API key not configured")
                        ))
                    }
                }
            }
        }
    }

    fun sendMessage(userMessage: String, userContext: AiCoachUserContext) {
        val trimmed = userMessage.trim()
        if (trimmed.isEmpty() || _uiState.value.isLoading) return

        val userId = currentUserId ?: return
        val priorHistory = _uiState.value.messages

        _uiState.update { state ->
            state.copy(
                isLoading = true,
                error = null,
                inputEnabled = false,
                messages = state.messages + ChatMessage(text = trimmed, isUser = true)
            )
        }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.sendMessage(trimmed, priorHistory, userContext)
            }

            result.fold(
                onSuccess = { responseText ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            inputEnabled = true,
                            messages = state.messages + ChatMessage(
                                text = responseText,
                                isUser = false
                            )
                        )
                    }
                    persistAsync(userId)
                },
                onFailure = { error ->
                    Log.e("AiCoachViewModel", "Gemini API error: ${error.message}", error)
                    val friendly = GeminiErrorMapper.toUserMessage(error)
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            inputEnabled = true,
                            error = friendly,
                            messages = state.messages + ChatMessage(
                                text = friendly,
                                isUser = false,
                                isError = true
                            )
                        )
                    }
                    persistAsync(userId)
                }
            )
        }
    }

    fun clearChat() {
        val userId = currentUserId ?: return
        viewModelScope.launch(Dispatchers.IO) {
            historyStore.clear(userId)
            withContext(Dispatchers.Main) {
                _uiState.value = AiCoachUiState(
                    messages = welcomeMessages(),
                    inputEnabled = repository.isConfigured()
                )
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    private fun persistAsync(userId: String) {
        val snapshot = _uiState.value.messages
        viewModelScope.launch(Dispatchers.IO) {
            historyStore.save(userId, snapshot)
        }
    }

    private fun welcomeMessages(): List<ChatMessage> = listOf(
        ChatMessage(
            text = "Hi! I'm RUKD AI Coach. Ask me about workouts, nutrition, hydration, recovery, or your fitness goals.",
            isUser = false
        )
    )
}

class AiCoachViewModelFactory(
    private val application: Application,
    private val apiKey: String
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AiCoachViewModel::class.java)) {
            return AiCoachViewModel(application, apiKey) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
