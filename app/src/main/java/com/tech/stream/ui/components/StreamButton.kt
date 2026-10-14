package com.tech.stream.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tech.stream.ui.theme.DisabledContainer
import com.tech.stream.ui.theme.DisabledContent
import com.tech.stream.ui.theme.ErrorRedSolid
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.White
import com.tech.stream.ui.theme.ErrorRedText

enum class ButtonVariant {
    /** The one main action on a screen: solid blue, white label. */
    Primary,
    /** A second action: outlined, blue label. */
    Secondary,
    /** A quiet action (cancel, retry): text only. */
    Tertiary,
    /** Something that removes or ends: solid red, white label. */
    Destructive,
    /** The same, but quiet: outlined, red label. For a standing action such as Sign out on a page. */
    DestructiveQuiet
}

/** Every button is at least 56dp tall (the old default was 40dp) and at least 48dp wide. */
internal val BUTTON_MIN_HEIGHT = 56.dp

/**
 * The app's one button. Colours come from the role tokens (white on [PrimaryBlueSolid] is 4.83:1,
 * on [ErrorRedSolid] 6.47:1, blue label on white 6.68:1); a disabled button is a flat grey that
 * reads as disabled without losing its label. The label wraps at word boundaries and the button
 * grows with it, so large text never cuts a label.
 */
@Composable
fun StreamButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val buttonModifier = modifier.heightIn(min = BUTTON_MIN_HEIGHT)
    val label: @Composable () -> Unit = {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(Spacing.xl))
            Spacer(Modifier.width(Spacing.sm))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center
        )
    }
    when (variant) {
        ButtonVariant.Primary -> Button(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled,
            shape = StreamShapes.Medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryBlueSolid,
                contentColor = White,
                disabledContainerColor = DisabledContainer,
                disabledContentColor = DisabledContent
            )
        ) { label() }

        ButtonVariant.Destructive -> Button(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled,
            shape = StreamShapes.Medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = ErrorRedSolid,
                contentColor = White,
                disabledContainerColor = DisabledContainer,
                disabledContentColor = DisabledContent
            )
        ) { label() }

        ButtonVariant.DestructiveQuiet -> OutlinedButton(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled,
            shape = StreamShapes.Medium,
            border = BorderStroke(2.dp, if (enabled) ErrorRedSolid else DisabledContainer),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = ErrorRedText,
                disabledContentColor = DisabledContent
            )
        ) { label() }

        ButtonVariant.Secondary -> OutlinedButton(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled,
            shape = StreamShapes.Medium,
            border = BorderStroke(2.dp, if (enabled) PrimaryBlueSolid else DisabledContainer),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = PrimaryBlueText,
                disabledContentColor = DisabledContent
            )
        ) { label() }

        ButtonVariant.Tertiary -> TextButton(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled,
            shape = StreamShapes.Medium,
            colors = ButtonDefaults.textButtonColors(
                contentColor = PrimaryBlueText,
                disabledContentColor = DisabledContent
            )
        ) { label() }
    }
}
