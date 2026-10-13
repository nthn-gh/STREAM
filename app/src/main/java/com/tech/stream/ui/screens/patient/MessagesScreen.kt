package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.data.model.Message
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.DEFAULT_THERAPIST_LABEL
import com.tech.stream.viewmodel.MESSAGES_LOAD_ERROR
import com.tech.stream.viewmodel.MessagesViewModel
import com.tech.stream.viewmodel.canSendMessage

@Composable
fun MessagesScreen(
    otherUserId: String,
    therapistName: String,
    onNavigateBack: () -> Unit,
    viewModel: MessagesViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var messageText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val sendCurrentMessage = {
        if (canSendMessage(otherUserId, messageText)) {
            viewModel.sendMessage(otherUserId, messageText.trim())
            messageText = ""
        }
    }

    LaunchedEffect(otherUserId) {
        if (otherUserId.isNotBlank()) {
            viewModel.loadMessages(otherUserId)
        }
    }

    var liveRetryCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(otherUserId, liveRetryCount) {
        if (otherUserId.isNotBlank()) {
            viewModel.listenForIncomingMessages(otherUserId)
        }
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
    ) {
        // ── Header ─────────────────────────────────────────────
        MessagesHeader(
            title = therapistName.ifBlank { DEFAULT_THERAPIST_LABEL },
            onNavigateBack = onNavigateBack
        )

        // ── Emergency: messages are not answered instantly, so say so up front ──
        EmergencyNoticeCard(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp),
            compact = true,
            compactMessage = EmergencyCompactMessage.URGENT
        )

        // ── Messages ───────────────────────────────────────────
        LazyColumn(                                  // ✅ fixed — properly closed below
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            item {
                when {
                    state.isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = PrimaryBlueSolid)
                        }
                    }

                    otherUserId.isBlank() -> {
                        Text(
                            text = "Your therapist conversation will appear here once a therapist is linked to your profile.",
                            color = TextSecondary
                        )
                    }

                    state.error != null -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = state.error ?: MESSAGES_LOAD_ERROR,
                                color = ErrorRedText
                            )
                            TextButton(onClick = { viewModel.loadMessages(otherUserId) }) {
                                Text("Retry")
                            }
                        }
                    }

                    state.messages.isEmpty() -> {
                        Text(
                            text = "No messages yet. Start the conversation below.",
                            color = TextSecondary
                        )
                    }
                }
            }

            if (!state.isLoading && state.error == null && state.messages.isNotEmpty()) {
                items(state.messages, key = { it.id }) { message ->
                    MessageBubble(
                        message = message,
                        isFromCurrentUser = message.senderId == viewModel.getCurrentUserId()
                    )
                }
            }
        }                                            // ✅ LazyColumn closes here

        if (state.liveUpdatesPaused) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live updates paused",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                TextButton(
                    onClick = {
                        viewModel.loadMessages(otherUserId)
                        liveRetryCount++
                    }
                ) {
                    Text("Retry", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        state.sendError?.let { sendError ->
            Text(
                text = sendError,
                color = ErrorRedText,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // ── Input Bar ──────────────────────────────────────────
        Card(                                        // ✅ fixed — now outside LazyColumn
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    placeholder = { Text("Type a message...", color = TextSecondary) },
                    modifier = Modifier.weight(1f),
                    enabled = otherUserId.isNotBlank(),
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = { sendCurrentMessage() }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryBlueSolid,
                        unfocusedBorderColor = Slate500
                    )
                )

                IconButton(
                    onClick = { sendCurrentMessage() },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (messageText.isNotBlank()) PrimaryBlueSolid else Slate200
                        )
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = if (messageText.isNotBlank()) White else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// ── Header ─────────────────────────────────────────────────────────────
@Composable
internal fun MessagesHeader(
    title: String,
    onNavigateBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PrimaryBlue, PrimaryBlueDark)
                )
            )
            .padding(24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(White.copy(alpha = 0.2f))
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = White
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    tint = White,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ── Message Bubble ─────────────────────────────────────────────────────
@Composable
fun MessageBubble(                                   // ✅ fixed — uses Message not ChatMessage
    message: Message,
    isFromCurrentUser: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isFromCurrentUser) Alignment.End else Alignment.Start
    ) {
        Row(
            horizontalArrangement = if (isFromCurrentUser)
                Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (!isFromCurrentUser) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Blue50),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
            }

            Column(
                horizontalAlignment = if (isFromCurrentUser)
                    Alignment.End else Alignment.Start
            ) {
                Card(
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isFromCurrentUser) 16.dp else 4.dp,
                        bottomEnd = if (isFromCurrentUser) 4.dp else 16.dp
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isFromCurrentUser) PrimaryBlueSolid else White
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Text(
                        text = message.content,      // ✅ was message.text
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isFromCurrentUser) White else Slate900,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        lineHeight = 20.sp
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = message.createdAt,        // ✅ was message.timestamp
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}
