package com.carvolf.carvolfapp.app.design.tokens

import androidx.compose.ui.graphics.Color

/**
 * Every colour in the app, measured from design/customer-app-screens-*.png. Light only: no dark design is approved.
 * Yellow is a fill with [ink] on it, never text, a link or a thin icon on a light background (1.4:1).
 */
object CvColors {
    val primary = Color(0xFFFFD600)
    val primaryPressed = Color(0xFFF2CB00)
    /** Near-black: text, icons, and the fill of a chosen chip, day or time. */
    val ink = Color(0xFF161616)
    val inkPressed = Color(0xFF333330)
    val onInk = Color(0xFFFFFFFF)
    /** Body text on yellow. */
    val inkOnPrimarySoft = Color(0xFF2B2B20)

    val surface = Color(0xFFFFFFFF)
    val muted = Color(0xFFF0F0EC)
    val keypad = Color(0xFFF1F1EE)
    val pressed = Color(0xFFF3F3F0)
    val disabled = Color(0xFFEDEDE9)
    val onDisabled = Color(0xFF777772)
    val unavailable = Color(0xFF9B9B95)

    val textSecondary = Color(0xFF5B5B57)
    val textMuted = Color(0xFF6A6A66)

    val cardBorder = Color(0xFFE0E0DB)
    val fieldBorder = Color(0xFFCFCFCA)
    val divider = Color(0xFFE9E9E5)
    val checkBorder = Color(0xFF9B9B95)
    val stepNext = Color(0xFFBDBDB6)

    val open = Color(0xFF0B7A46)
    val closed = Color(0xFF9A5B00)
    val danger = Color(0xFFB42318)
    val scrim = Color(0x80161616)

    val plateBlue = Color(0xFF1C4FA0)
    val plateEmblem = Color(0xFFC9D6EA)

    /** Status badges: background and text. Requested is blue so it can't be taken for the brand yellow. */
    val success = Tone(Color(0xFFE3F5EB), Color(0xFF0B6B3E))
    val info = Tone(Color(0xFFE6EEF9), Color(0xFF1C4FA0))
    val error = Tone(Color(0xFFFCEBE9), Color(0xFFB42318))
    val warning = Tone(Color(0xFFF6EADB), Color(0xFF8A5000))
    val neutral = Tone(muted, textSecondary)
}

data class Tone(val background: Color, val content: Color)
