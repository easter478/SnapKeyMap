package com.heykay.snapkeymap.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.heykay.snapkeymap.ThemeColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePresetsTest {
    private val presets = ThemeColors.entries - ThemeColors.WALLPAPER

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05
        val lb = b.luminance() + 0.05
        return (maxOf(la, lb) / minOf(la, lb)).toDouble()
    }

    @Test
    fun everyPresetKeepsTextReadable() {
        presets.forEach { colors ->
            listOf(false, true).forEach { dark ->
                val s = presetScheme(colors, dark)
                val where = "$colors ${if (dark) "dark" else "light"}"
                listOf(
                    "onPrimary" to contrast(s.primary, s.onPrimary),
                    "onPrimaryContainer" to contrast(s.primaryContainer, s.onPrimaryContainer),
                    "onSecondaryContainer" to contrast(s.secondaryContainer, s.onSecondaryContainer),
                    "onSurface" to contrast(s.surface, s.onSurface),
                    "onSurfaceVariant" to contrast(s.surfaceContainerLow, s.onSurfaceVariant),
                ).forEach { (role, ratio) -> assertTrue("$where $role is $ratio", ratio >= 4.5) }
            }
        }
    }

    @Test
    fun presetsLookDifferent() {
        listOf(false, true).forEach { dark ->
            val primaries = presets.map { presetScheme(it, dark).primary }
            assertEquals(primaries.size, primaries.toSet().size)
        }
    }
}
