package com.carvolf.carvolfapp.app.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.shared.validation.Registration

/** Measured from the designs. A plate is an object, not text: it keeps its size when the phone's font is larger. */
enum class PlateSize(
    internal val height: Dp, internal val band: Dp, internal val border: Dp, internal val radius: Dp, internal val text: Dp,
    internal val inset: Dp, internal val emblem: Dp, internal val ring: Dp, internal val country: Dp,
) {
    /** In a card beside other text. */
    Small(29.dp, 16.dp, 1.dp, 4.dp, 16.dp, 8.dp, 7.dp, 1.dp, 5.5.dp),
    /** On the Home card. */
    Medium(45.dp, 27.dp, 2.dp, 7.dp, 25.dp, 11.dp, 10.dp, 1.dp, 9.dp),
    /** Add Vehicle: fills the width it is given. */
    Large(59.dp, 33.dp, 2.5.dp, 8.dp, 33.dp, 15.dp, 13.dp, 2.dp, 11.dp),
}

/** Shown on Add Vehicle until something is typed. */
const val EXAMPLE_PLATE = "RJ14CB7781"

/** The Indian number plate, the app's signature. [example] greys the text out while nothing is typed. */
@Composable
fun CvPlate(registration: String, modifier: Modifier = Modifier, size: PlateSize = PlateSize.Small, example: Boolean = false) {
    val shape = RoundedCornerShape(size.radius)
    val shown = Registration.display(registration)
    Row(
        modifier.height(size.height).clip(shape).background(CvColors.surface).border(size.border, CvColors.ink, shape).padding(size.border)
            .clearAndSetSemantics { contentDescription = if (example) "Number plate" else "Registration number $shown" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.width(size.band).fillMaxHeight().background(CvColors.plateBlue),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(size.emblem / 3, Alignment.Bottom),
        ) {
            Box(Modifier.size(size.emblem).border(size.ring, CvColors.plateEmblem, RoundedCornerShape(50)))
            BasicText(
                "IND", maxLines = 1, softWrap = false,
                style = CvType.nav.copy(color = CvColors.onInk, fontSize = size.country.fixed(), lineHeight = 1.4.em),
                modifier = Modifier.padding(bottom = size.emblem / 3),
            )
        }
        val style = CvType.plate.copy(color = if (example) CvColors.stepNext else CvColors.ink, fontSize = size.text.fixed(), lineHeight = 1.2.em)
        if (size == PlateSize.Large) {
            // Long numbers (DL 1C AB 1234) shrink to stay on one line.
            BasicText(
                shown, style = style, maxLines = 1, softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = (size.text / 2).fixed(), maxFontSize = size.text.fixed()),
                modifier = Modifier.fillMaxWidth().padding(horizontal = size.inset),
            )
        } else {
            BasicText(shown, style = style, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = size.inset))
        }
    }
}

@Composable
private fun Dp.fixed(): TextUnit = with(LocalDensity.current) { this@fixed.toSp() }
