package com.tech.stream.viewmodel

import android.util.Log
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
    val sendError: String? = null,
    val liveUpdatesPaused: Boolean = false,
    val isSending: Boolean = false
)

class MessagesViewModel : ViewModel() {

    private val repository = MessageRepository()
    private val authRepository = AuthRepository()

    private val _state = MutableStateFlow(MessagesState())
    val state: StateFlow<MessagesState> = _state

    fun loadMessages(otherUserId: String) {
        if (otherUserId.isBlank()) return
        val currentUserId = authRepository.getCurrentUser()?.id ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            repository.getMessages(currentUserId, otherUserId).fold(
                onSuccess = { messages ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        messages = messages
                    )
                },
                onFailure = { e ->
                    Log.w(TAG, "loadMessages failed: ${e.message}", e)
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = MESSAGES_LOAD_ERROR
                    )
                }
            )
        }
    }

    /**
     * [receiverId] must be the id resolved from `PatientTherapistState.Ready`; a blank
     * id (no therapist / unresolved) is refused here so it can never reach the DB.
     */
    fun sendMessage(receiverId: String, content: String) {
        if (!canSendMessage(receiverId, content)) return
        val senderId = authRepository.getCurrentUser()?.id ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isSending = true, sendError = null)
            repository.sendMessage(senderId, receiverId, content).fold(
                onSuccess = { sent ->
                    _state.value = _state.value.copy(
                        isSending = false,
                        messages = _state.value.messages + sent
                    )
                },
                onFailure = { e ->
                    Log.w(TAG, "sendMessage failed: ${e.message}", e)
                    _state.value = _state.value.copy(
                        isSending = false,
                        sendError = MESSAGES_SEND_ERROR
                    )
                }
            )
        }
    }

    /**
     * Subscribes to a Realtime channel for incoming messages and suspends,
     * appending each one from [otherUserId] to the message list as it arrives.
     * Intended to be launched from a LaunchedEffect keyed on the conversation
     * (otherUserId) so Compose cancels it automatically when the screen leaves
     * composition or the conversation changes; the unsubscribe runs even on
     * cancellation (NonCancellable), so no channel is left open listening after
     * the user navigates away.
     *
     * A failed or dropped subscription must never crash the app: failures are
     * logged (raw text stays in the log), the already-loaded messages are left
     * untouched, and [MessagesState.liveUpdatesPaused] is set so the screen can
     * say so without exposing the exception.
     */
    suspend fun listenForIncomingMessages(otherUserId: String) {
        if (otherUserId.isBlank()) return
        val currentUserId = authRepository.getCurrentUser()?.id ?: return
        val (channel, flow) = try {
            repository.createIncomingMessageChannel(currentUserId)
        } catch (e: Exception) {
            markLiveUpdatesPaused(e)
            return
        }
        runLiveUpdates(
            subscribe = {
                repository.subscribe(channel)
                _state.value = _state.value.copy(liveUpdatesPaused = false)
            },
            collect = {
                flow.collect { message ->
                    if (message.senderId == otherUserId) {
                        _state.value = _state.value.copy(
                            messages = _state.value.messages + message
                        )
                    }
                }
            },
            unsubscribe = { repository.unsubscribe(channel) },
            onFailure = ::markLiveUpdatesPaused
        )
    }

    private fun markLiveUpdatesPaused(e: Throwable) {
        Log.w(TAG, "Live message updates paused: ${e.message}", e)
        _state.value = _state.value.copy(liveUpdatesPaused = true)
    }

    fun getCurrentUserId() = authRepository.getCurrentUser()?.id ?: ""

    private companion object {
        const val TAG = "MessagesViewModel"
    }
}