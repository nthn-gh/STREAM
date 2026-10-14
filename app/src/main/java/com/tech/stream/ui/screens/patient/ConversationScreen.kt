package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.viewmodel.DEFAULT_THERAPIST_LABEL
import com.tech.stream.viewmodel.PatientTherapistState
import androidx.compose.ui.res.stringResource
import com.tech.stream.R
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.components.ButtonVariant
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.TextPrimary

/**
 * The patient's conversation with their therapist. The message list and input are
 * only reachable from [PatientTherapistState.Ready]; every other state shows a friendly
 * explanation plus the emergency notice and a path back to Help.
 */
@Composable
fun ConversationScreen(
    therapist: PatientTherapistState,
    onNavigateBack: () -> Unit,
    onOpenHelp: () -> Unit,
    onRetry: () -> Unit
) {
    when (therapist) {
        is PatientTherapistState.Ready -> MessagesScreen(
            otherUserId = therapist.userId,
            therapistName = therapist.name,
            onNavigateBack = onNavigateBack
        )

        PatientTherapistState.Loading -> ConversationShell(onNavigateBack = onNavigateBack) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryBlueSolid)
            }
        }

        PatientTherapistState.NotAssigned -> ConversationShell(onNavigateBack = onNavigateBack) {
            UnreachableTherapistBody(
                title = stringResource(R.string.conv_none_title),
                message = stringResource(R.string.conv_none_message),
                onOpenHelp = onOpenHelp
            )
        }

        PatientTherapistState.Unavailable -> ConversationShell(onNavigateBack = onNavigateBack) {
            UnreachableTherapistBody(
                title = stringResource(R.string.conv_unavailable_title),
                message = stringResource(R.string.conv_unavailable_message),
                onOpenHelp = onOpenHelp,
                onRetry = onRetry
            )
        }
    }
}

@Composable
private fun ConversationShell(
    onNavigateBack: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
    ) {
        MessagesHeader(title = DEFAULT_THERAPIST_LABEL, onNavigateBack = onNavigateBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun UnreachableTherapistBody(
    title: String,
    message: String,
    onOpenHelp: () -> Unit,
    onRetry: (() -> Unit)? = null
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary
    )
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary
    )
    EmergencyNoticeCard()
    ConversationActions(onOpenHelp = onOpenHelp, onRetry = onRetry)
}

@Composable
private fun ConversationActions(onOpenHelp: () -> Unit, onRetry: (() -> Unit)?) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        StreamButton(
            text = stringResource(R.string.conv_open_help),
            onClick = onOpenHelp,
            modifier = Modifier.fillMaxWidth(),
            variant = ButtonVariant.Secondary
        )
        if (onRetry != null) {
            StreamButton(
                text = stringResource(R.string.action_try_again),
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth(),
                variant = ButtonVariant.Tertiary
            )
        }
    }
}
