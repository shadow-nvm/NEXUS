package com.agcst.nexus.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcst.nexus.R
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.connectivityFlow
import com.agcst.nexus.data.model.ChatMessage
import com.agcst.nexus.data.model.ChatRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AiViewModel : ViewModel() {

    data class State(
        val messages: List<ChatMessage> = emptyList(),
        val sending: Boolean = false,
        val online: Boolean = true,
        val configured: Boolean = ServiceLocator.aiRepository.isConfigured,
    )

    private val _state = MutableStateFlow(State(messages = listOf(welcome())))
    val state: StateFlow<State> = _state.asStateFlow()

    private var nextId = 1L

    init {
        viewModelScope.launch {
            ServiceLocator.context.connectivityFlow().collect { online ->
                _state.update { it.copy(online = online) }
            }
        }
    }

    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _state.value.sending) return
        val userMessage = ChatMessage(nextId++, ChatRole.USER, trimmed)
        val history = _state.value.messages
        _state.update {
            it.copy(messages = it.messages + userMessage, sending = true)
        }

        viewModelScope.launch {
            val reply = ServiceLocator.aiRepository.reply(trimmed, history)
            val assistantMessage = ChatMessage(
                id = nextId++,
                role = ChatRole.ASSISTANT,
                text = reply.text,
                isError = false,
            )
            _state.update {
                it.copy(messages = it.messages + assistantMessage, sending = false)
            }
        }
    }

    fun clear() {
        _state.update { it.copy(messages = listOf(welcome()), sending = false) }
    }

    private fun welcome(): ChatMessage {
        val user = ServiceLocator.authRepository.currentUser
        val name = user?.displayName?.takeIf { it.isNotBlank()}
            ?: user?.email?.substringBefore("@")
            ?: ""
        return ChatMessage(
            id = 0,
            role = ChatRole.ASSISTANT,
            text = ServiceLocator.context.getString(R.string.ai_welcome, name),
        )
    }
}
