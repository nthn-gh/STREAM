package com.tech.stream.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// ════════════════════════════════════════════════════════════════════════════════════════════════
// Spacing and shape tokens (B5). The locked spec scale is 4 / 8 / 12 / 16 / 20 / 24 dp; nothing else
// is used for padding, gaps, icon sizes or corner radii (checked by NoOffGridDpInSourceTest).
// Hairlines (1dp, 2dp) and fixed control sizes (36, 40, 48, 52, 56 ...) are not spacing and stay as
// they are.
// ════════════════════════════════════════════════════════════════════════════════════════════════

object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
}

/** Corner radii from the spec: 12 (inputs, small cards), 16 (cards, buttons), 20 (large cards, sheets). */
object StreamShapes {
    /** Tiny tags and indicator bars. */
    val XSmall = RoundedCornerShape(4.dp)
    /** Small chips and tags. */
    val Chip = RoundedCornerShape(8.dp)
    val Small = RoundedCornerShape(12.dp)
    val Medium = RoundedCornerShape(16.dp)
    val Large = RoundedCornerShape(20.dp)
    val Pill = CircleShape
}

/** What Material components (Card, Button, dialogs ...) use unless a screen passes its own shape. */
internal val StreamMaterialShapes = Shapes(
    extraSmall = StreamShapes.XSmall,
    small = StreamShapes.Small,
    medium = StreamShapes.Medium,
    large = StreamShapes.Large,
    extraLarge = StreamShapes.Large
)
