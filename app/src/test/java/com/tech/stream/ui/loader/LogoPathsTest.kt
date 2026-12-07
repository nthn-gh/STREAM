package com.tech.stream.ui.loader

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * LogoPaths.kt is generated from tools/stream-logo.svg (a copy of the approved artwork) by
 * tools/gen-logo-paths.mjs. This re-reads the SVG and fails if the two ever disagree, so the Android
 * loader can never silently animate a different logo than the web portal.
 */
class LogoPathsTest {
    private val svg: String = listOf("tools/stream-logo.svg", "../tools/stream-logo.svg")
        .map(::File).first { it.isFile }.readText()

    private fun tag(id: String): String {
        val at = svg.indexOf("id=\"$id\"")
        assertTrue("#$id is in the SVG", at >= 0)
        return svg.substring(svg.lastIndexOf('<', at), svg.indexOf('>', at) + 1)
    }

    private fun attr(tag: String, name: String): String {
        val key = " $name=\""
        val from = tag.indexOf(key) + key.length
        assertTrue("$name in $tag", from >= key.length)
        return tag.substring(from, tag.indexOf('"', from))
    }

    private fun nums(s: String) = Regex("-?\\d*\\.?\\d+").findAll(s).map { it.value.toFloat() }.toList()

    @Test
    fun theViewBoxIsTheOneTheLogoWasDrawnIn() {
        val root = svg.substring(0, svg.indexOf('>') + 1)
        assertEquals("0 0 ${LogoPaths.VIEW_WIDTH.toInt()} ${LogoPaths.VIEW_HEIGHT.toInt()}", attr(root, "viewBox"))
    }

    @Test
    fun theOutlineAndBrainPathsAreExactlyTheSvgPaths() {
        assertEquals(attr(tag("White_Outline"), "d"), LogoPaths.WHITE_OUTLINE)
        assertEquals(attr(tag("Brain_Outline"), "d"), LogoPaths.BRAIN_OUTLINE)
        assertEquals(attr(tag("Brain_Outline"), "stroke-width").toFloat(), LogoPaths.BRAIN_STROKE, 0f)
        assertEquals(attr(tag("Heartbeat_Path"), "stroke-width").toFloat(), LogoPaths.HEARTBEAT_STROKE, 0f)
    }

    @Test
    fun theHeartbeatPolylineIsExactlyTheSvgPath() {
        val d = attr(tag("Heartbeat_Path"), "d")
        var x = 0f
        var y = 0f
        val expected = ArrayList<Float>()
        Regex("([MHL])([^MHL]*)").findAll(d).forEach { m ->
            val v = nums(m.groupValues[2])
            if (m.groupValues[1] == "H") {
                x = v[0]
            } else {
                x = v[0]
                y = v[1]
            }
            expected += x
            expected += y
        }
        assertEquals(expected.size, LogoPaths.HEARTBEAT.size)
        expected.forEachIndexed { i, v -> assertEquals(v, LogoPaths.HEARTBEAT[i], 0f) }
    }

    @Test
    fun theTwelveNodesAndTwentySixConnectionsAreExactlyTheSvgOnes() {
        assertEquals(12, LogoPaths.NODES.size)
        assertEquals(26, LogoPaths.LINES.size)
        for (i in 1..12) {
            val t = tag("Node_%02d".format(i))
            val n = LogoPaths.NODES[i - 1]
            assertEquals(attr(t, "cx").toFloat(), n[0], 0f)
            assertEquals(attr(t, "cy").toFloat(), n[1], 0f)
            assertEquals(attr(t, "r").toFloat(), n[2], 0f)
        }
        for (i in 1..26) {
            val t = tag("Network_Line_%02d".format(i))
            val l = LogoPaths.LINES[i - 1]
            val v = nums(attr(t, "d"))
            assertEquals(4, v.size)
            for (k in 0..3) assertEquals(v[k], l[k], 0f)
            assertEquals(attr(t, "stroke-width").toFloat(), LogoPaths.LINE_STROKE, 0f)
        }
    }
}
