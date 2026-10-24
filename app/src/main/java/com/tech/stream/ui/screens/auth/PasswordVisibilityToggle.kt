package com.tech.stream.ui.screens.auth

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.tech.stream.R
import com.tech.stream.ui.icons.StreamIcons
import com.tech.stream.ui.theme.TextSecondary

/**
 * The show / hide button at the end of a password field. TalkBack reads what a tap will do
 * ("Show password" while the text is hidden, "Hide password" while it is shown). The icon is a
 * control, so it uses TextSecondary (a 3:1 graphic on White) rather than the decorative Slate400.
 */
@Composable
internal fun PasswordVisibilityToggle(
    visible: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onToggle,
        modifier = modifier.semantics { role = Role.Button }
    ) {
        Icon(
            imageVector = if (visible) StreamIcons.VisibilityOff else StreamIcons.Visibility,
            contentDescription = stringResource(
                if (visible) R.string.auth_hide_password else R.string.auth_show_password
            ),
            tint = TextSecondary
        )
    }
}
