package com.carvolf.carvolfapp.app.design.tokens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.carvolf.carvolfapp.app.resources.Res
import com.carvolf.carvolfapp.app.resources.sj_pro_bold
import com.carvolf.carvolfapp.app.resources.sj_pro_medium
import com.carvolf.carvolfapp.app.resources.sj_pro_regular
import com.carvolf.carvolfapp.app.resources.sj_pro_semibold
import org.jetbrains.compose.resources.Font

@Composable
internal fun sjProFamily(): FontFamily = FontFamily(
    Font(Res.font.sj_pro_regular, FontWeight.Normal),
    Font(Res.font.sj_pro_medium, FontWeight.Medium),
    Font(Res.font.sj_pro_semibold, FontWeight.SemiBold),
    Font(Res.font.sj_pro_bold, FontWeight.Bold),
)

@Immutable
class CvTypography(private val family: FontFamily) {
    private fun style(size: Double, line: Int, weight: FontWeight, tracking: Double = 0.0) =
        TextStyle(fontFamily = family, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = tracking.em, lineHeightStyle = FullLine)

    private companion object {
        /** Without it Compose trims a single line to its glyphs, and everything sits tighter than designed. */
        val FullLine = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
    }

    /** The one large line on Home and Sign In. */
    val hero = style(32.0, 38, FontWeight.SemiBold, -0.02)
    val headline = style(20.0, 26, FontWeight.SemiBold, -0.01)
    val title = style(24.0, 30, FontWeight.SemiBold, -0.02)
    val barTitle = style(20.0, 26, FontWeight.Medium, -0.01)
    val cardTitle = style(18.0, 24, FontWeight.SemiBold, -0.01)
    val button = style(18.0, 22, FontWeight.Medium, -0.01)
    val section = style(16.0, 20, FontWeight.SemiBold)
    val item = style(16.0, 21, FontWeight.SemiBold, -0.01)
    val price = style(16.0, 20, FontWeight.SemiBold)
    val field = style(16.0, 22, FontWeight.Normal, -0.01)
    val fieldLarge = style(18.0, 24, FontWeight.Medium, -0.01)
    val body = style(14.0, 20, FontWeight.Normal)
    val bodyStrong = style(14.0, 20, FontWeight.Medium)
    val label = style(14.0, 18, FontWeight.Medium)
    val fieldLabel = style(14.0, 18, FontWeight.Normal)
    val note = style(13.0, 18, FontWeight.Normal)
    val tag = style(12.0, 16, FontWeight.Medium)
    val nav = style(12.0, 16, FontWeight.Medium)
    val digit = style(24.0, 30, FontWeight.Medium)
    val dayNumber = style(20.0, 24, FontWeight.Medium)
    val plate = style(32.0, 40, FontWeight.Bold, 0.02)
}

internal val LocalCvTypography = staticCompositionLocalOf { CvTypography(FontFamily.Default) }

/** The type scale: `style = CvType.body`. */
val CvType: CvTypography
    @Composable @ReadOnlyComposable get() = LocalCvTypography.current
