package com.carvolf.carvolfapp.app.design.tokens

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Measured from the designs: 720 picture pixels are 360dp. */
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
    val page = 20.dp
    /** Inside a bordered card. */
    val card = 14.dp
    /** Between cards in a list. */
    val stack = 10.dp
    /** Above a section's title, and below it. */
    val section = 22.dp
    val sectionTitle = 8.dp
    /** Between form fields. */
    val field = 18.dp
    /** Labels and notes line up with the text inside a pill. */
    val pillInset = 20.dp
    val noteInset = 8.dp
}

object CvRadius {
    /** Buttons, inputs, search, chips and time choices. */
    val pill = CircleShape
    val card = RoundedCornerShape(14.dp)
    /** A many-line field: a full pill would cut its text. */
    val textArea = RoundedCornerShape(24.dp)
    val day = RoundedCornerShape(18.dp)
    val tile = RoundedCornerShape(10.dp)
    val check = RoundedCornerShape(6.dp)
    val sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
}

object CvStroke {
    val thin = 1.dp
    val focus = 2.dp
    val halo = 2.dp
    val step = 3.dp
}

object CvSize {
    val button = 52.dp
    val buttonOutline = 46.dp
    val field = 50.dp
    val fieldLarge = 56.dp
    val chip = 34.dp
    val time = 44.dp
    val day = 58.dp
    val segment = 48.dp
    val codeBox = 58.dp
    val key = 50.dp
    val touch = 48.dp
    val topBar = 56.dp
    val check = 24.dp
    val step = 27.dp
    val tile = 46.dp
    val tileLarge = 60.dp
    val dateTileWidth = 52.dp
    val dateTileHeight = 58.dp
    val navPillWidth = 54.dp
    val navPillHeight = 30.dp
    val badge = 26.dp
    val logoWidth = 142.dp
    val textArea = 120.dp
    /** The example plate on Sign In. */
    val plateMax = 300.dp
    /** Content never runs wider than this; it is centred on a tablet. */
    val contentMax = 560.dp
}

object CvIcon {
    val sm = 16.dp
    val md = 20.dp
    val lg = 24.dp
    val xl = 40.dp
}

object CvMotion {
    const val FAST = 120
    const val PULSE = 900
}
