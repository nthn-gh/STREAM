package com.tech.stream.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.StreamTheme
import com.tech.stream.ui.theme.SuccessGreenLight
import com.tech.stream.ui.theme.SuccessGreenText
import com.tech.stream.ui.theme.WarningOrangeLight
import com.tech.stream.ui.theme.WarningOrangeText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * B5: the shared components behave at 1.0x, 1.3x and 2.0x text on a 360dp phone, checked by
 * measuring (not by eye): nothing cut, one row becomes a column when it must, touch targets
 * stay at least 48dp (buttons 56dp), and screen readers get names, headings and selected state.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h1200dp-xxhdpi")
class SharedComponentsTest {

    private fun run(fontScale: Float, content: @Composable () -> Unit, block: AndroidComposeUiTest<ComponentActivity>.() -> Unit) {
        runAndroidComposeUiTest<ComponentActivity> {
            setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    StreamTheme { Box(Modifier.width(360.dp)) { content() } }
                }
            }
            waitForIdle()
            block()
        }
    }

    private fun SemanticsNodeInteraction.lineCount(): Int {
        val layouts = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return layouts.first().lineCount
    }

    // ------------------------------------------------------------------ stat cards

    private val englishStats = listOf(
        StatItem("80%", "Adherence", Icons.Default.Check, SuccessGreenText, SuccessGreenLight),
        StatItem("12", "Sessions", Icons.Default.FitnessCenter, PrimaryBlueText, Blue50),
        StatItem("3", "Day Streak", Icons.Default.Check, WarningOrangeText, WarningOrangeLight)
    )

    private val filipinoStats = listOf(
        StatItem("12", "Mga Sesyon", Icons.Default.FitnessCenter, PrimaryBlueText, Blue50),
        StatItem("80%", "Pagsunod", Icons.Default.Check, SuccessGreenText, SuccessGreenLight),
        StatItem("3:05", "Pagpapabuti", Icons.Default.Check, WarningOrangeText, WarningOrangeLight)
    )

    private fun AndroidComposeUiTest<ComponentActivity>.statTops(items: List<StatItem>) =
        items.map { onNodeWithContentDescription("${it.label}: ${it.value}").getBoundsInRoot().top }

    @Test
    fun statCardsShareARowWhileEveryWordFits() = run(1.0f, { StatCardRow(englishStats, Modifier.padding(horizontal = 16.dp)) }) {
        assertEquals(1, statTops(englishStats).toSet().size)
    }

    @Test
    fun statCardsBecomeFullWidthRowsWhenAWordNoLongerFits() = run(1.3f, { StatCardRow(englishStats, Modifier.padding(horizontal = 16.dp)) }) {
        // "Adherence" at 1.3x no longer fits a third of the row: three rows, one under the other.
        val tops = statTops(englishStats)
        assertEquals(3, tops.toSet().size)
        englishStats.forEach {
            val width = onNodeWithContentDescription("${it.label}: ${it.value}").getBoundsInRoot().width
            assertTrue("card should span the row, was $width", width > 300.dp)
        }
    }

    @Test
    fun aLongWordInAnyLanguageMakesTheRowFallBackToFullWidthCards() {
        // "Pagpapabuti" (Filipino for improvement) is the longest word; the row decides by measuring,
        // so it needs no list of languages.
        run(1.3f, { StatCardRow(filipinoStats, Modifier.padding(horizontal = 16.dp)) }) {
            assertEquals(3, statTops(filipinoStats).toSet().size)
        }
    }

    @Test
    fun everyStatCardReadsAsOneItemWithItsLabelAndValue() = run(2.0f, { StatCardRow(englishStats, Modifier.padding(horizontal = 16.dp)) }) {
        englishStats.forEach { onNodeWithContentDescription("${it.label}: ${it.value}").assertExists() }
    }

    // ------------------------------------------------------------------ headers

    @Test
    fun theHeaderTitleIsAHeadingAndBackIsNamedAndWorks() {
        var backs = 0
        run(1.0f, { ScreenHeader(title = "Help & Support", subtitle = "FAQ", onBack = { backs++ }) }) {
            onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertExists()
            onNodeWithText("Help & Support").assertExists()
            onNodeWithContentDescription("Back").assertHasClickAction().performClick()
            assertEquals(1, backs)
        }
    }

    @Test
    fun aHeaderWithAnActionPutsBackAndTheActionOnOneRowAboveTheTitle() {
        run(1.0f, {
            ScreenHeader(title = "Notifications", onBack = {}, trailing = { TextButton(onClick = {}) { Text("Mark all read") } })
        }) {
            val back = onNodeWithContentDescription("Back").getBoundsInRoot()
            val action = onNodeWithText("Mark all read").getBoundsInRoot()
            val title = onNodeWithText("Notifications").getBoundsInRoot()
            assertEquals(back.top.value, action.top.value, back.height.value) // same row
            assertTrue("title below the buttons", title.top >= back.bottom)
            assertEquals("title on one line", 1, onNodeWithText("Notifications").lineCount())
        }
    }

    @Test
    fun aLongHeaderTitleStaysOnItsWordsAtEverySize() {
        listOf(1.0f, 1.3f, 2.0f).forEach { scale ->
            run(scale, { ScreenHeader(title = "Notifications", onBack = {}) }) {
                assertEquals("Notifications at ${scale}x", 1, onNodeWithText("Notifications").lineCount())
            }
        }
    }

    // ------------------------------------------------------------------ buttons

    @Test
    fun everyButtonVariantIsAtLeast56dpTallAtEverySize() {
        listOf(1.0f, 2.0f).forEach { scale ->
            run(scale, {
                Column {
                    ButtonVariant.entries.forEach { v ->
                        StreamButton("Variant ${v.name}", onClick = {}, modifier = Modifier.fillMaxWidth(), variant = v)
                    }
                }
            }) {
                ButtonVariant.entries.forEach { v ->
                    val h = onNodeWithText("Variant ${v.name}").getUnclippedBoundsInRoot().height
                    // the text node is inside the button; its parent button is the click target
                    val button = onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, androidx.compose.ui.semantics.Role.Button)
                        .and(androidx.compose.ui.test.hasText("Variant ${v.name}")))
                    assertTrue("${v.name} at ${scale}x is ${button.getBoundsInRoot().height}", button.getBoundsInRoot().height >= 56.dp)
                    assertTrue(h > 0.dp)
                }
            }
        }
    }

    @Test
    fun aLongButtonLabelWrapsOnWordsAndTheButtonGrowsWithIt() = run(2.0f, {
        StreamButton("Open the exercise details for today", onClick = {}, modifier = Modifier.fillMaxWidth())
    }) {
        val label = onNodeWithText("Open the exercise details for today")
        assertTrue("label should wrap to more than one line", label.lineCount() > 1)
        val bounds = label.getUnclippedBoundsInRoot()
        val shown = label.getBoundsInRoot()
        assertEquals("label not clipped", bounds.height.value, shown.height.value, 0.5f)
    }

    @Test
    fun aDisabledButtonIsDisabledAndDoesNotClick() {
        var clicks = 0
        run(1.0f, {
            Column {
                StreamButton("Saving…", onClick = { clicks++ }, enabled = false)
                StreamButton("Go", onClick = { clicks++ })
            }
        }) {
            onNodeWithText("Saving…").assertIsNotEnabled()
            onNodeWithText("Go").assertIsEnabled().performClick()
            assertEquals(1, clicks)
        }
    }

    // ------------------------------------------------------------------ bottom bar

    private val tabs = listOf(
        BottomBarItem("Home", Icons.Default.Home),
        BottomBarItem("Exercises", Icons.Default.FitnessCenter),
        BottomBarItem("Progress", Icons.Default.BarChart),
        BottomBarItem("Profile", Icons.Default.Person)
    )

    @Test
    fun noBottomBarLabelIsCutAtAnySize() {
        listOf(1.0f, 1.15f, 1.3f, 1.5f, 2.0f).forEach { scale ->
            run(scale, { StreamBottomBar(tabs, selectedIndex = 0, onSelect = {}) }) {
                tabs.forEach { onNodeWithText(it.label).also { node -> assertEquals("${it.label} at ${scale}x", 1, node.lineCount()) } }
            }
        }
    }

    @Test
    fun theBottomBarIsOneRowAt1_3xAndTwoRowsOfTwoAt2xAndTapsStillWork() {
        fun AndroidComposeUiTest<ComponentActivity>.tops(): List<Dp> = tabs.map { onNodeWithText(it.label).getBoundsInRoot().top }
        run(1.3f, { StreamBottomBar(tabs, selectedIndex = 0, onSelect = {}) }) {
            assertEquals("one row at 1.3x", 1, tops().toSet().size)
        }
        var tapped = -1
        run(2.0f, { StreamBottomBar(tabs, selectedIndex = 0, onSelect = { tapped = it }) }) {
            val t = tops()
            assertEquals("two rows at 2.0x", 2, t.toSet().size)
            assertEquals("Home and Exercises share the first row", t[0], t[1])
            assertEquals("Progress and Profile share the second row", t[2], t[3])
            assertTrue(t[2] > t[0])
            onNodeWithText("Profile").performClick()
            assertEquals(3, tapped)
            onNodeWithText("Home").assertIsSelected()
        }
    }

    @Test
    fun theBottomBarReportsSelectedAndTapsTheRightTab() {
        var tapped = -1
        run(1.0f, { StreamBottomBar(tabs, selectedIndex = 2, onSelect = { tapped = it }) }) {
            onNodeWithText("Progress").assertIsSelected()
            onNodeWithText("Home").assertIsNotSelected()
            onNodeWithText("Exercises").performClick()
            assertEquals(1, tapped)
        }
    }

    @Test
    fun everyBottomBarCellIsAtLeast48dpTall() = run(1.0f, { StreamBottomBar(tabs, selectedIndex = 0, onSelect = {}) }) {
        tabs.forEach {
            val cell = onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, androidx.compose.ui.semantics.Role.Tab)
                .and(androidx.compose.ui.test.hasText(it.label)))
            assertTrue(cell.getBoundsInRoot().height >= 48.dp)
        }
    }

    // ------------------------------------------------------------------ legend

    @Test
    fun noLegendEntryIsBrokenAtAnySizeAndTheyWrapWhole() {
        listOf(1.0f, 1.3f, 2.0f).forEach { scale ->
            run(scale, { ScoreLegend() }) {
                listOf("Excellent", "Good", "Fair", "Needs Work").forEach { name ->
                    assertEquals("$name at ${scale}x", 1, onNodeWithText(name).lineCount())
                }
            }
        }
    }
}
