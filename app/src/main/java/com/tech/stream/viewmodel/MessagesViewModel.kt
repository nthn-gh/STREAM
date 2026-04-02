package com.tech.stream.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tech.stream.data.model.Message
import com.tech.stream.data.supabase.AuthRepository
import com.tech.stream.data.supabase.MessageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class MessagesState(
    val isLoading: Boolean = false,
    val messages: List<Message> = emptyList(),
    val error: String? = null,
    val isSending: Boolean = false
)

class MessagesViewModel : ViewModel() {

    private val repository = MessageRepository()
    private val authRepository = AuthRepository()

    private val _state = MutableStateFlow(MessagesState())
    val state: StateFlow<MessagesState> = _state

    fun loadMessages(otherUserId: String) {
        val currentUserId = authRepository.getCurrentUser()?.id ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            repository.getMessages(currentUserId, otherUserId).fold(
                onSuccess = { messages ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        messages = messages
                    )
                },
                onFailure = { e ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = e.message
                    )
                }
            )
        }
    }

    fun sendMessage(receiverId: String, content: String) {
        val senderId = authRepository.getCurrentUser()?.id ?: return
        if (content.isBlank()) return
        viewModelScope.launch {
            _state.value = _state.value.copy(isSending = true)
            repository.sendMessage(senderId, receiverId, content).fold(
                onSuccess = {
                    _state.value = _state.value.copy(isSending = false)
                    loadMessages(receiverId)
                },
                onFailure = { e ->
                    _state.value = _state.value.copy(
                        isSending = false,
                        error = e.message
                    )
                }
            )
        }
    }

    fun getCurrentUserId() = authRepository.getCurrentUser()?.id ?: ""
}