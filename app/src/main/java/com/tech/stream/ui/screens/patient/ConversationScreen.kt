package com.tech.stream.ui.screens.patient

import androidx.compose.runtime.Composable

@Composable
fun ConversationScreen(
    therapistUserId: String,
    onNavigateBack: () -> Unit
) {
    MessagesScreen(
        otherUserId = therapistUserId,
        onNavigateBack = onNavigateBack
    )
}
