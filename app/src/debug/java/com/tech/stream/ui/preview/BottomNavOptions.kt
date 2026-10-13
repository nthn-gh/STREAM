package com.tech.stream.ui.preview

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.tech.stream.ui.components.BottomBarItem
import com.tech.stream.ui.components.BottomBarItemContent
import com.tech.stream.ui.components.StreamBottomBar
import com.tech.stream.ui.theme.White

/**
 * B5 decision, not shipped: what the bottom bar does when its four labels no longer fit in one
 * row (about 1.4x text and up). Every option is drawn at 2.0x, the worst case, next to the bar as
 * it behaves today. None of this is reachable from a shipped screen; the chosen option moves into
 * `StreamBottomBar` and these mocks are deleted.
 */
object BottomNavOptions {

    private val full = listOf(
        BottomBarItem("Home", Icons.Default.Home),
        BottomBarItem("Exercises", Icons.Default.FitnessCenter),
        BottomBarItem("Progress", Icons.Default.BarChart),
        BottomBarItem("Profile", Icons.Default.Person)
    )

    private val short = listOf(
        BottomBarItem("Home", Icons.Default.Home),
        BottomBarItem("Plan", Icons.Default.FitnessCenter),
        BottomBarItem("Stats", Icons.Default.BarChart),
        BottomBarItem("Me", Icons.Default.Person)
    )

    private val at2x = listOf(2.0f)

    val all: List<BaselineSamples.Sample> = listOf(
        // Today's fallback: equal widths, so single words are cut ("Exerci / ses"). Shown for comparison.
        BaselineSamples.Sample("bottom_nav_option_0_today", onlyAtScales = at2x, excludeFromSweep = true) {
            StreamBottomBar(items = full, selectedIndex = 1, onSelect = {})
        },
        // A: at the sizes where one row is too tight, two rows of two. Full-size labels, nothing hidden.
        BaselineSamples.Sample("bottom_nav_option_a_two_rows", onlyAtScales = at2x) {
            TwoRowBar(full, selectedIndex = 1)
        },
        // B: the bar's labels stop growing at 1.3x (the rest of the screen keeps growing).
        BaselineSamples.Sample("bottom_nav_option_b_cap_labels", onlyAtScales = at2x) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, minOf(density.fontScale, 1.3f))) {
                StreamBottomBar(items = full, selectedIndex = 1, onSelect = {})
            }
        },
        // C: shorter words that fit in one row at 2.0x. Changes the vocabulary (and needs Filipino labels).
        BaselineSamples.Sample("bottom_nav_option_c_short_labels", onlyAtScales = at2x) {
            StreamBottomBar(items = short, selectedIndex = 1, onSelect = {})
        },
        // For reference at the size where the content-width bar now works with no change to the labels.
        BaselineSamples.Sample("bottom_nav_content_widths", onlyAtScales = listOf(1.3f)) {
            StreamBottomBar(items = full, selectedIndex = 2, onSelect = {})
        }
    )

    /** Option A: a 2 x 2 grid of the same cells, full width each, so a 32sp "Exercises" has room. */
    @Composable
    private fun TwoRowBar(items: List<BottomBarItem>, selectedIndex: Int) {
        Surface(modifier = Modifier.fillMaxWidth(), color = White, tonalElevation = 8.dp) {
            Column {
                items.chunked(2).forEachIndexed { row, pair ->
                    Row(Modifier.fillMaxWidth()) {
                        pair.forEachIndexed { column, item ->
                            BottomBarItemContent(
                                item = item,
                                selected = row * 2 + column == selectedIndex,
                                onClick = {},
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
