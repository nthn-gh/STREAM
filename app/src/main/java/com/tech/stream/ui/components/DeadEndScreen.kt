package com.tech.stream.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tech.stream.R
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Slate700
import com.tech.stream.ui.theme.Slate900
import com.tech.stream.ui.theme.White

/**
 * A full-screen state with no content to show (nothing loaded, nothing to do, permission missing).
 * It always has a visible way out: a "Go back" button. [primaryLabel] adds a main action above it;
 * without one, "Go back" becomes the main (filled) button. Text uses Slate900 / Slate700 on Slate50
 * (both well above 4.5:1) and the page scrolls, so large font sizes never push a button off-screen.
 */
@Composable
fun DeadEndScreen(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    loading: Boolean = false,
    primaryLabel: String? = null,
    onPrimary: (() -> Unit)? = null,
    extra: @Composable ColumnScope.() -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Slate50),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(color = PrimaryBlueSolid)
            }
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                color = Slate900,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            if (message != null) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Slate700,
                    textAlign = TextAlign.Center
                )
            }
            extra()

            if (primaryLabel != null && onPrimary != null) {
                FilledAction(label = primaryLabel, onClick = onPrimary)
                OutlinedAction(label = stringResource(R.string.action_go_back), onClick = onBack)
            } else if (!loading) {
                FilledAction(label = stringResource(R.string.action_go_back), onClick = onBack)
            } else {
                OutlinedAction(label = stringResource(R.string.action_go_back), onClick = onBack)
            }
        }
    }
}

@Composable
private fun FilledAction(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlueSolid, contentColor = White)
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun OutlinedAction(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = Slate900
        )
    }
}
