package com.openbeat.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.openbeat.app.ui.theme.Ember
import com.openbeat.app.ui.theme.Lilac
import com.openbeat.app.ui.theme.Palette
import org.junit.Assert.assertTrue
import org.junit.Test

/** Text has to stay readable: at least 4.5 to 1 contrast (WCAG AA). */
class PaletteTest {
    @Test
    fun lilacTextIsReadable() = check("Lilac", Lilac)

    @Test
    fun emberTextIsReadable() = check("Ember", Ember)

    private fun check(name: String, p: Palette) {
        val pairs = listOf(
            "text on background" to (p.text to p.background),
            "text on surface" to (p.text to p.surface),
            "text on bar" to (p.text to p.bar),
            "text on player" to (p.text to p.player),
            "text on playerButton" to (p.text to p.playerButton),
            "text on sheet" to (p.text to p.sheet),
            "muted on background" to (p.muted to p.background),
            "muted on surface" to (p.muted to p.surface),
            "muted on sheet" to (p.muted to p.sheet),
            "barMuted on bar" to (p.barMuted to p.bar),
            "playerMuted on player" to (p.playerMuted to p.player),
            "onAccent on accent" to (p.onAccent to p.accent),
            "accent on bar (playing song)" to (p.accent to p.bar),
            "accent on background (mantras)" to (p.accent to p.background),
            "error on background" to (p.error to p.background),
            "error on bar" to (p.error to p.bar),
            "error on player" to (p.error to p.player),
        )
        for ((label, colors) in pairs) {
            val ratio = contrast(colors.first, colors.second)
            assertTrue("$name: $label is only $ratio", ratio >= 4.5f)
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val high = maxOf(a.luminance(), b.luminance())
        val low = minOf(a.luminance(), b.luminance())
        return (high + 0.05f) / (low + 0.05f)
    }
}
