package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Slate900
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.viewmodel.DEFAULT_THERAPIST_LABEL
import com.tech.stream.viewmodel.PatientTherapistState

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
                title = "No therapist linked yet",
                message = "You can message your therapist here once one is linked to your profile.",
                onOpenHelp = onOpenHelp
            )
        }

        PatientTherapistState.Unavailable -> ConversationShell(onNavigateBack = onNavigateBack) {
            UnreachableTherapistBody(
                title = "Messaging isn't available right now",
                message = "We couldn't reach your therapist's messaging. Please try again in a moment.",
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
        color = Slate900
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(onClick = onOpenHelp) {
            Text("Open Help")
        }
        if (onRetry != null) {
            TextButton(onClick = onRetry) {
                Text("Try again")
            }
        }
    }
}
