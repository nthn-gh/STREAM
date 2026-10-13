package com.tech.stream.ui.preview

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * A word that is broken across two lines in the middle ("Adhere / nce", "Savin / g...") means its
 * box is too narrow for the font size. This renders every [BaselineSamples] entry at font scale
 * 1.0, 1.3 and 2.0 and compares the breaks it finds with [BASELINE_FILE], the list of breaks that
 * are already known.
 *
 *  - A break that is **not** in the list fails the test, so a change cannot quietly make wrapping
 *    worse.
 *  - A line in the list that no longer happens is **stale** and also fails, so the list only shrinks
 *    as screens are fixed.
 *
 * To rewrite the list after a deliberate change:
 * `MIDWORD_UPDATE=1 ./gradlew testDebugUnitTest --tests "*MidWordBreakSweepTest"`, then review the
 * diff of the file. Every run writes what it found to build/reports/midword-breaks.txt.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h2400dp-xxhdpi")
class MidWordBreakSweepTest {

    companion object {
        const val BASELINE_FILE = "src/testDebug/midword-breaks-baseline.txt"
        private const val REPORT_FILE = "build/reports/midword-breaks.txt"
    }

    /** One `sample@scale | word start|word end` entry per word split in the middle. */
    private fun midWordBreaks(layout: TextLayoutResult): List<String> {
        val text = layout.layoutInput.text.text
        val breaks = mutableListOf<String>()
        for (line in 0 until layout.lineCount - 1) {
            val end = layout.getLineEnd(line, visibleEnd = false)
            if (end in 1 until text.length && text[end - 1].isLetterOrDigit() && text[end].isLetterOrDigit()) {
                val start = text.lastIndexOf(' ', end - 1).let { if (it < 0) 0 else it + 1 }
                val wordEnd = text.indexOf(' ', end).let { if (it < 0) text.length else it }
                breaks += "${text.substring(start, end)}|${text.substring(end, wordEnd)}"
            }
        }
        return breaks
    }

    private fun sweep(): Set<String> {
        val found = sortedSetOf<String>()
        BaselineSamples.all.forEach { sample ->
            val scales = if (sample.atNormalFontOnly) listOf(1.0f) else listOf(1.0f, 1.3f, 2.0f)
            scales.forEach { fontScale ->
                runAndroidComposeUiTest<ComponentActivity> {
                    setContent {
                        val density = LocalDensity.current
                        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                            Box(Modifier.width(360.dp)) { BaselineSamples.Frame(sample) }
                        }
                    }
                    waitForIdle()
                    val nodes = onAllNodes(
                        SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
                        useUnmergedTree = true
                    ).fetchSemanticsNodes()
                    assertTrue("no text found in sample ${sample.name}", nodes.isNotEmpty())
                    nodes.forEach { node ->
                        val layouts = mutableListOf<TextLayoutResult>()
                        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                        layouts.firstOrNull()?.let { layout ->
                            midWordBreaks(layout).forEach { split -> found += "${sample.name}@${fontScale}x | $split" }
                        }
                    }
                }
            }
        }
        return found
    }

    @Test
    fun noNewMidWordBreaks() {
        val found = sweep()
        File(REPORT_FILE).apply {
            parentFile?.mkdirs()
            writeText(found.joinToString("\n") + "\n")
        }

        val baselineFile = File(BASELINE_FILE)
        if (System.getenv("MIDWORD_UPDATE") == "1") {
            baselineFile.writeText(found.joinToString("\n") + "\n")
            println("MIDWORD baseline rewritten: ${found.size} entries")
            return
        }
        val baseline = if (baselineFile.isFile) baselineFile.readLines().filter { it.isNotBlank() }.toSet() else emptySet()
        val added = found - baseline
        val stale = baseline - found
        println("MIDWORD found=${found.size} baseline=${baseline.size} new=${added.size} stale=${stale.size}")
        assertTrue(
            "New words split across lines (not in $BASELINE_FILE):\n" + added.joinToString("\n"),
            added.isEmpty()
        )
        assertTrue(
            "These known breaks no longer happen; remove them from $BASELINE_FILE (run with MIDWORD_UPDATE=1):\n" +
                stale.joinToString("\n"),
            stale.isEmpty()
        )
    }
}
