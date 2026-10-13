package com.tech.stream.ui.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders every [BaselineSamples] entry to a PNG at font scale 1.0, 1.3 and 2.0.
 *
 *   ./gradlew recordRoborazziDebug   - write the PNGs to app/src/test/snapshots/roborazzi
 *   ./gradlew verifyRoborazziDebug   - fail if the UI no longer matches those PNGs
 *
 * A plain `testDebugUnitTest` only checks that each sample composes at each scale;
 * it does not write or compare images.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h2400dp-xxhdpi")
class BaselineRoborazziTest(
    private val sampleName: String,
    private val fontScale: Float
) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} @ {1}x")
        fun parameters(): List<Array<Any>> =
            BaselineSamples.all.flatMap { sample ->
                val scales = if (sample.atNormalFontOnly) listOf(1.0f) else listOf(1.0f, 1.3f, 2.0f)
                scales.map { scale -> arrayOf<Any>(sample.name, scale) }
            }
    }

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun render() {
        val sample = BaselineSamples.all.first { it.name == sampleName }
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                Box(Modifier.width(360.dp).testTag("sample")) {
                    BaselineSamples.Frame(sample)
                }
            }
        }
        composeRule.onNodeWithTag("sample")
            .captureRoboImage("src/test/snapshots/roborazzi/${sampleName}@${fontScale}x.png")
    }
}
