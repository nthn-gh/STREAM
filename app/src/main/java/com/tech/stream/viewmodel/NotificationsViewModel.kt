package com.tech.stream.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tech.stream.data.model.Notification
import com.tech.stream.data.supabase.AuthRepository
import com.tech.stream.data.supabase.NotificationRepository
import com.tech.stream.util.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class NotificationsState(
    val isLoading: Boolean = false,
    val notifications: List<Notification> = emptyList(),
    val error: String? = null
)

class NotificationsViewModel : ViewModel() {

    private val repository = NotificationRepository()
    private val authRepository = AuthRepository()

    private val _state = MutableStateFlow(NotificationsState())
    val state: StateFlow<NotificationsState> = _state

    init { loadNotifications() }

    fun loadNotifications() {
        val userId = authRepository.getCurrentUser()?.id ?: return
        viewModelScope.launch {
            // a retry starts clean: the old error must not outlive a successful load
            _state.value = _state.value.copy(isLoading = true, error = null)
            repository.getNotifications(userId).fold(
                onSuccess = { notifications ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        notifications = notifications
                    )
                },
                onFailure = { e ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = e.toUserMessage()
                    )
                }
            )
        }
    }

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            repository.markAsRead(notificationId).fold(
                onSuccess = {
                    _state.value = _state.value.copy(
                        notifications = _state.value.notifications.map {
                            if (it.id == notificationId) it.copy(read = true) else it
                        }
                    )
                },
                onFailure = {}
            )
        }
    }

    fun markAllAsRead() {
        val userId = authRepository.getCurrentUser()?.id ?: return
        viewModelScope.launch {
            repository.markAllAsRead(userId).fold(
                onSuccess = {
                    _state.value = _state.value.copy(
                        notifications = _state.value.notifications.map {
                            it.copy(read = true)
                        }
                    )
                },
                onFailure = {}
            )
        }
    }

    fun getUnreadCount() = _state.value.notifications.count { !it.read }
}