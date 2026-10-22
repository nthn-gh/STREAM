package com.tech.stream.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamIconsTest {

    /** Every property of [StreamIcons], read through its getter. */
    private val icons: Map<String, ImageVector> = StreamIcons::class.java.declaredMethods
        .filter { it.name.startsWith("get") && it.returnType == ImageVector::class.java && it.parameterCount == 0 }
        .associate { it.name.removePrefix("get") to it.invoke(StreamIcons) as ImageVector }

    @Test
    fun everyIconBuilds_onA24Grid() {
        assertTrue("expected the generated set, found ${icons.size}", icons.size >= 60)
        for ((name, icon) in icons) {
            assertEquals("$name width", 24f, icon.viewportWidth, 0f)
            assertEquals("$name height", 24f, icon.viewportHeight, 0f)
            assertTrue("$name has no drawing", icon.root.size > 0)
        }
    }

    @Test
    fun directionalIconsMirror_othersDoNot() {
        val mirrored = setOf("Send", "LogOut", "ArrowBack", "ArrowForward", "ChevronRight")
        for ((name, icon) in icons) {
            assertEquals("$name autoMirror", name in mirrored, icon.autoMirror)
        }
    }
}
