package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.R
import com.tech.stream.data.model.Message
import com.tech.stream.ui.components.ButtonVariant
import com.tech.stream.ui.components.HeaderBackButton
import com.tech.stream.ui.components.HeaderSurface
import com.tech.stream.ui.components.InlineMessage
import com.tech.stream.ui.components.MessageKind
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.DisabledContainer
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.Slate500
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.TextPrimary
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.ui.theme.White
import com.tech.stream.viewmodel.DEFAULT_THERAPIST_LABEL
import com.tech.stream.viewmodel.MESSAGES_LOAD_ERROR
import com.tech.stream.viewmodel.MessagesViewModel
import com.tech.stream.viewmodel.canSendMessage
import java.time.ZoneId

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

    // imePadding: the keyboard pushes the whole column up, so the input bar stays above it (the app
    // draws edge to edge, so the window does not resize by itself).
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .imePadding()
    ) {
        MessagesHeader(
            title = therapistName.ifBlank { DEFAULT_THERAPIST_LABEL },
            onNavigateBack = onNavigateBack
        )

        // Messages are not answered instantly, so say so up front.
        EmergencyNoticeCard(
            modifier = Modifier.padding(start = Spacing.lg, top = Spacing.md, end = Spacing.lg),
            compact = true,
            compactMessage = EmergencyCompactMessage.URGENT
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            contentPadding = PaddingValues(vertical = Spacing.lg)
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
                            text = stringResource(R.string.messages_unlinked),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    state.error != null -> {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            InlineMessage(message = state.error ?: MESSAGES_LOAD_ERROR, horizontalPadding = 0.dp)
                            StreamButton(
                                text = stringResource(R.string.action_try_again),
                                onClick = { viewModel.loadMessages(otherUserId) },
                                variant = ButtonVariant.Tertiary
                            )
                        }
                    }

                    state.messages.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.messages_empty),
                            style = MaterialTheme.typography.bodyMedium,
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
        }

        if (state.liveUpdatesPaused) {
            Column(modifier = Modifier.padding(horizontal = Spacing.lg)) {
                InlineMessage(
                    message = stringResource(R.string.messages_live_paused),
                    kind = MessageKind.Warning,
                    horizontalPadding = 0.dp
                )
                StreamButton(
                    text = stringResource(R.string.action_try_again),
                    onClick = {
                        viewModel.loadMessages(otherUserId)
                        liveRetryCount++
                    },
                    variant = ButtonVariant.Tertiary
                )
            }
        }

        state.sendError?.let { sendError ->
            InlineMessage(message = sendError)
        }

        ChatInputBar(
            text = messageText,
            onTextChange = { messageText = it },
            onSend = { sendCurrentMessage() },
            enabled = otherUserId.isNotBlank()
        )
    }
}

/** The text box and Send button. It clears the gesture bar; with the keyboard open the whole screen is lifted above the keyboard. */
@Composable
internal fun ChatInputBar(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = { Text(stringResource(R.string.messages_hint), color = TextSecondary) },
                modifier = Modifier.weight(1f),
                enabled = enabled,
                shape = StreamShapes.Large,
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryBlueSolid,
                    unfocusedBorderColor = Slate500
                )
            )

            IconButton(
                onClick = onSend,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (text.isNotBlank()) PrimaryBlueSolid else DisabledContainer)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.messages_send),
                    tint = if (text.isNotBlank()) White else TextSecondary,
                    modifier = Modifier.size(Spacing.xl)
                )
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
    HeaderSurface {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            HeaderBackButton(onClick = onNavigateBack)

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
                    modifier = Modifier.size(Spacing.xxl)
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

/**
 * One message. A screen reader hears who wrote it and when ("Your therapist wrote: ... Sent Today,
 * 8:15 AM"), not just the words; the time is in the phone's format, never the raw timestamp.
 */
@Composable
fun MessageBubble(
    message: Message,
    isFromCurrentUser: Boolean,
    zone: ZoneId = ZoneId.systemDefault()
) {
    val time = timestampText(message.createdAt, zone)
    val description = when {
        isFromCurrentUser && time != null -> stringResource(R.string.message_you_desc, message.content, time)
        isFromCurrentUser -> stringResource(R.string.message_you_desc_no_time, message.content)
        time != null -> stringResource(R.string.message_therapist_desc, message.content, time)
        else -> stringResource(R.string.message_therapist_desc_no_time, message.content)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = if (isFromCurrentUser) Alignment.End else Alignment.Start
    ) {
        Row(
            horizontalArrangement = if (isFromCurrentUser) Arrangement.End else Arrangement.Start,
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
                        tint = PrimaryBlueText,
                        modifier = Modifier.size(Spacing.lg)
                    )
                }
                Spacer(Modifier.width(Spacing.sm))
            }

            Column(horizontalAlignment = if (isFromCurrentUser) Alignment.End else Alignment.Start) {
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
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isFromCurrentUser) White else TextPrimary,
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    )
                }
                if (time != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = time,
                        style = MaterialTheme.typography.labelSmall, // caption
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
