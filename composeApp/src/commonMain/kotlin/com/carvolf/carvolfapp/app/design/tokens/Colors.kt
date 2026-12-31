package com.carvolf.carvolfapp.app.design.tokens

import androidx.compose.ui.graphics.Color

/**
 * Every colour in the app, from the owner's Figma design system (docs/decisions.md). Light only: no dark design is approved.
 * Yellow is a fill with [ink] on it, never text, a link or a thin icon on a light background (1.4:1).
 * Figma's grey-blue text (#8D9EB2), green (#00BC76) and red are darkened here: as drawn they are too faint to read on white.
 */
object CvColors {
    /** Buttons, and whatever is chosen: a chip, a day, a time, a tab. */
    val primary = Color(0xFFFFD600)
    val primaryPressed = Color(0xFFF2CB00)
    val ink = Color(0xFF202020)
    val onInk = Color(0xFFFFFFFF)
    /** Links, registration numbers in text, the back arrow and the field being typed in. */
    val accent = Color(0xFF1C70D4)

    val surface = Color(0xFFFFFFFF)
    val muted = Color(0xFFF6F8F9)
    val keypad = Color(0xFFF1F4F6)
    val pressed = Color(0xFFEAEFF3)
    val disabled = Color(0xFFEDF0F3)
    val onDisabled = Color(0xFF6B7A8C)
    val unavailable = Color(0xFF93A1B1)

    val textSecondary = Color(0xFF5A6B7F)
    val textMuted = Color(0xFF5A6B7F)

    val cardBorder = Color(0xFFE6E6E6)
    val fieldBorder = Color(0xFFD0D8E1)
    val outlineBorder = Color(0xFF88A0BD)
    val divider = Color(0xFFEBEEF1)
    val checkBorder = Color(0xFF88A0BD)
    val stepNext = Color(0xFFB7C3D0)

    val open = Color(0xFF007A4D)
    val closed = Color(0xFF9A5B00)
    val danger = Color(0xFFC4161A)
    val scrim = Color(0x80202020)

    val plateBlue = Color(0xFF1C4FA0)
    val plateEmblem = Color(0xFFC9D6EA)

    /** Home's shortcuts, with white on them. */
    val tileBlue = Color(0xFF1C70D4)
    val tileGreen = Color(0xFF00805A)
    val tileOrange = Color(0xFFC2500F)

    /** Google's, for its sign-in button only. */
    val googleText = Color(0xFF1F1F1F)
    val googleBorder = Color(0xFF747775)
    val googleRed = Color(0xFFEA4335)
    val googleBlue = Color(0xFF4285F4)
    val googleYellow = Color(0xFFFBBC05)
    val googleGreen = Color(0xFF34A853)

    /** Status badges: background and text. Requested is blue so it can't be taken for the brand yellow. */
    val success = Tone(Color(0xFFE5F8F1), Color(0xFF007348))
    val info = Tone(Color(0xFFE8F1FB), Color(0xFF1861B8))
    val error = Tone(Color(0xFFFFE8E8), Color(0xFFB81418))
    val warning = Tone(Color(0xFFFCF6E5), Color(0xFF7D5C00))
    val neutral = Tone(muted, textSecondary)
}

data class Tone(val background: Color, val content: Color)
