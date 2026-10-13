package com.tech.stream.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.tech.stream.R
import com.tech.stream.ui.theme.ErrorRedSolid
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.TextPrimary
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.ui.theme.White

/**
 * Ask before something that cannot be undone with one tap (signing out, ending a session). The safe
 * choice, [dismissLabel], is the outlined button; the action is solid, red when it [destructive]ly
 * removes something. Both buttons are StreamButtons (56dp), and the dialog wraps them onto two lines
 * at large text.
 */
@Composable
fun ConfirmDialog(
    icon: ImageVector,
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = stringResource(R.string.action_cancel),
    destructive: Boolean = true
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        icon = {
            Icon(icon, contentDescription = null, tint = if (destructive) ErrorRedSolid else PrimaryBlueText)
        },
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary) },
        text = { Text(message, style = MaterialTheme.typography.bodyLarge, color = TextSecondary) },
        confirmButton = {
            StreamButton(
                text = confirmLabel,
                onClick = onConfirm,
                variant = if (destructive) ButtonVariant.Destructive else ButtonVariant.Primary
            )
        },
        dismissButton = {
            StreamButton(text = dismissLabel, onClick = onDismiss, variant = ButtonVariant.Secondary)
        },
        containerColor = White,
        shape = StreamShapes.Large
    )
}
