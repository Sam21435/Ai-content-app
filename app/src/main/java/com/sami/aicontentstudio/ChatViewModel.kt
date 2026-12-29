package com.sami.aicontentstudio.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sami.aicontentstudio.data.ApiKeyStore
import com.sami.aicontentstudio.data.ChatMessage
import com.sami.aicontentstudio.data.ChatStore
import com.sami.aicontentstudio.data.GeminiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val streamingText: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val hasApiKey: Boolean = false
)

class ChatViewModel(app: Application) : AndroidViewModel(app) {
    private val keyStore = ApiKeyStore(app)
    private val store = ChatStore(app)
    private val gemini = GeminiClient()

    private val _state = MutableStateFlow(
        ChatUiState(messages = store.getAll(), hasApiKey = !keyStore.read().isNullOrBlank())
    )
    val state: StateFlow<ChatUiState> = _state

    fun saveApiKey(key: String) {
        keyStore.save(key)
        _state.value = _state.value.copy(hasApiKey = !keyStore.read().isNullOrBlank())
    }

    fun deleteApiKey() {
        keyStore.delete()
        _state.value = _state.value.copy(hasApiKey = false)
    }

    fun send(text: String, language: String) {
        val clean = text.trim()
        if (clean.isEmpty() || _state.value.isLoading) return
        val key = keyStore.read()
        if (key.isNullOrBlank()) {
            _state.value = _state.value.copy(error = "Add your Gemini API key in Settings first.")
            return
        }

        val userMessage = ChatMessage("user", clean)
        store.add(userMessage)
        val updated = _state.value.messages + userMessage
        _state.value = _state.value.copy(
            messages = updated,
            streamingText = "",
            isLoading = true,
            error = null
        )

        viewModelScope.launch {
            val response = StringBuilder()
            try {
                gemini.streamReply(key, updated, language) { chunk ->
                    response.append(chunk)
                    _state.value = _state.value.copy(streamingText = response.toString())
                }
                val assistant = ChatMessage("assistant", response.toString())
                if (assistant.text.isNotBlank()) store.add(assistant)
                _state.value = _state.value.copy(
                    messages = _state.value.messages + assistant,
                    streamingText = "",
                    isLoading = false
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    streamingText = "",
                    isLoading = false,
                    error = e.message ?: "Something went wrong. Please try again."
                )
            }
        }
    }

    fun clearError() { _state.value = _state.value.copy(error = null) }

    fun clearHistory() {
        store.clear()
        _state.value = _state.value.copy(messages = emptyList(), streamingText = "", error = null)
    }
}
