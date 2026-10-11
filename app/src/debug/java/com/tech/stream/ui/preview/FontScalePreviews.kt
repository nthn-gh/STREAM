package com.tech.stream.ui.preview

import androidx.compose.ui.tooling.preview.Preview

/**
 * Renders a composable at the three font scales the UI must survive (1.0 default,
 * 1.3 "large", 2.0 "largest") for the Android Studio preview pane. Debug source set
 * only; nothing here ships in release.
 */
@Preview(name = "Font 1.0x", fontScale = 1.0f, widthDp = 360, showBackground = true)
@Preview(name = "Font 1.3x", fontScale = 1.3f, widthDp = 360, showBackground = true)
@Preview(name = "Font 2.0x", fontScale = 2.0f, widthDp = 360, showBackground = true)
annotation class FontScalePreviews
