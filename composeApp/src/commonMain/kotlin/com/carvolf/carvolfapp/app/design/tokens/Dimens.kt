package com.carvolf.carvolfapp.app.design.tokens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** From the Figma design system, where a phone is 432 wide. */
object CvSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    val huge = 48.dp

    /** Left and right of every screen. */
    val page = 16.dp
    /** Inside a bordered card. */
    val card = 16.dp
    /** Between cards in a list. */
    val stack = 12.dp
    /** Above a section's title, and below it. */
    val section = 20.dp
    val sectionTitle = 12.dp
    /** Between form fields. */
    val field = 16.dp
    /** Left and right inside a field. */
    val fieldInset = 16.dp
    val noteInset = 2.dp
}

object CvRadius {
    /** Buttons, chips, time choices and the mobile number on Sign In. */
    val pill = CircleShape
    val card = RoundedCornerShape(16.dp)
    /** Fields, search and the grey summary card. */
    val field = RoundedCornerShape(8.dp)
    val day = RoundedCornerShape(12.dp)
    /** The chosen tab and the shortcuts on Home. */
    val block = RoundedCornerShape(12.dp)
    val tile = RoundedCornerShape(8.dp)
    val tag = RoundedCornerShape(4.dp)
    val check = RoundedCornerShape(4.dp)
    val sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
}

object CvStroke {
    val thin = 1.dp
    val focus = 2.dp
    val step = 3.dp
}

object CvSize {
    val button = 48.dp
    val field = 48.dp
    val fieldLarge = 56.dp
    val chip = 36.dp
    val time = 44.dp
    val day = 60.dp
    val segment = 48.dp
    val codeBox = 58.dp
    val key = 50.dp
    val touch = 48.dp
    val topBar = 64.dp
    val check = 24.dp
    val step = 27.dp
    val tile = 40.dp
    val tileLarge = 60.dp
    val shortcut = 84.dp
    val badge = 24.dp
    val logoWidth = 142.dp
    val loaderWidth = 176.dp
    val textArea = 120.dp
    /** Content never runs wider than this; it is centred on a tablet. */
    val contentMax = 560.dp
}

object CvIcon {
    val sm = 16.dp
    val md = 20.dp
    val lg = 24.dp
    val xl = 40.dp
    val shortcut = 32.dp
}

object CvMotion {
    const val FAST = 120
    /** The launch intro uncovering the app. */
    const val SLOW = 200
    /** One pass of the loading logo: the stripes clear, fill from the left, then hold. */
    const val LOADER = 1600
    /** Things leaving the screen. */
    val exit = CubicBezierEasing(0.4f, 0f, 1f, 1f)
}
