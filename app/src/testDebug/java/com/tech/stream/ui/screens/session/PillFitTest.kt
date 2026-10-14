package com.tech.stream.ui.screens.session

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.tech.stream.ui.theme.StreamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Locale

/**
 * Pass condition (B6 follow-up): the form pill shows ALL of its text, never cut with "...", at 1.0x,
 * 1.3x and 2.0x, in English and in Filipino, for every correction the counter can give. The pill shows
 * a short version of the sentence; the whole sentence stays in the card and in what a screen reader
 * hears (SessionOverlaysTest). Display only: what is stored is unchanged (SessionNotesRuleTest).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class PillFitTest {

    private val mainRoot: File = listOf("src/main", "app/src/main").map(::File).first { it.isDirectory }

    /** Every sentence the counter gives together with "form is not right", from its source. */
    private val corrections: List<String> by lazy {
        val lines = File(mainRoot, "java/com/tech/stream/ml/RepCounter.kt").readLines()
        val literal = Regex(""""([^"\n]*)"""")
        val found = mutableListOf<String>()
        lines.forEachIndexed { i, line ->
            if (line.contains("isCorrectForm = false")) {
                (maxOf(0, i - 3)..minOf(lines.size - 1, i + 3)).forEach { j ->
                    if (lines[j].contains("feedback") || lines[j].trim().startsWith("?:")) found += literal.findAll(lines[j]).map { it.groupValues[1] }
                }
            }
            if (line.contains("weakPeakFeedback = \"")) found += literal.findAll(line).map { it.groupValues[1] }
        }
        found.filter { it.contains(' ') && it.first().isUpperCase() }.flatMap { expand(it) }.distinct()
    }

    private fun expand(template: String): List<String> {
        val side = Regex("""\$\{(?:it\.label\(\)|armPose\.side\.label\(\)|it\.displayName\(\))}|[$]armLabel""")
        return if (side.containsMatchIn(template)) listOf("left", "right").map { template.replace(side, it) } else listOf(template)
    }

    @Test
    fun theScanFindsTheCorrectionsItShould() {
        assertTrue("found ${corrections.size}: $corrections", corrections.size >= 20)
        listOf("Keep your left elbow close to your side", "Lift your right hand a little higher", "Move your full arm into frame")
            .forEach { assertTrue("scan missed \"$it\"", it in corrections) }
    }

    @Test
    fun everyCorrectionHasAShortVersionOfAboutThreeWords() {
        val missing = corrections.filter { SessionPhrases.pillFor(it) == null }
        assertTrue("no short version for:\n" + missing.joinToString("\n"), missing.isEmpty())
        val ctx = RuntimeEnvironment.getApplication()
        corrections.forEach {
            val short = ctx.getString(SessionPhrases.pillFor(it)!!)
            assertTrue("\"$short\" is more than 4 words", short.split(' ').size <= 4)
        }
    }

    private fun fits(language: String, fontScale: Float, sentence: String): Triple<String, Int, Boolean> {
        var result: Triple<String, Int, Boolean>? = null
        runAndroidComposeUiTest<ComponentActivity> {
            val base = RuntimeEnvironment.getApplication()
            val cfg = Configuration(base.resources.configuration).apply { setLocale(Locale(language)) }
            val localised = base.createConfigurationContext(cfg)
            setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalContext provides localised,
                    LocalConfiguration provides cfg,
                    LocalDensity provides Density(density.density, fontScale)
                ) {
                    StreamTheme {
                        // the pill's real room: the screen width less the 16 dp margin each side
                        Box(Modifier.width(328.dp)) { FormStatusPill(isGoodForm = false, coaching = sentence) }
                    }
                }
            }
            waitForIdle()
            val prefix = if (language == "fil") "Ayusin: " else "Adjust: "
            val node = onNodeWithTag("form_pill").let {
                onAllNodes(SemanticsMatcher("pill text") { n -> n.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text?.startsWith(prefix) == true }, useUnmergedTree = true)
                    .fetchSemanticsNodes().first()
            }
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            val layout = layouts.first()
            // "cut off" = a line ends in an ellipsis or the text runs past its last allowed line
            val cut = layout.didOverflowHeight || (0 until layout.lineCount).any { layout.isLineEllipsized(it) }
            result = Triple(layout.layoutInput.text.text, layout.lineCount, cut)
        }
        return result!!
    }

    @Test
    fun thePillShowsAllItsTextAtEverySizeInBothLanguages() {
        listOf("en", "fil").forEach { language ->
            listOf(1.0f, 1.3f, 2.0f).forEach { scale ->
                corrections.forEach { sentence ->
                    val (text, lines, overflow) = fits(language, scale, sentence)
                    assertTrue("[$language ${scale}x] \"$text\" is cut off ($lines lines)", !overflow && lines <= 2)
                    assertTrue("[$language ${scale}x] \"$text\" shows no ellipsis", !text.endsWith("…") && !text.endsWith("..."))
                }
            }
        }
    }

    @Test
    fun theShortTextIsTheWholeOfWhatThePillSays() {
        val (text, _, _) = fits("en", 1.0f, "Keep your left elbow close to your side")
        assertEquals("Adjust: elbow to your side", text)
        assertNotNull(text)
        val (fil, _, _) = fits("fil", 1.0f, "Keep your right elbow close to your side")
        assertEquals("Ayusin: ilapit ang siko", fil)
    }
}
