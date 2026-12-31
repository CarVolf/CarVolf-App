package com.carvolf.carvolfapp.app.design.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import com.carvolf.carvolfapp.app.design.tokens.ArtPath
import com.carvolf.carvolfapp.app.design.tokens.CvMotion
import com.carvolf.carvolfapp.app.design.tokens.CvSize
import com.carvolf.carvolfapp.app.design.tokens.LoaderArt

/**
 * The garage app's loading logo: the colour CarVolf logo, with the stripes under the lettering filling from the left,
 * over and over. It says "still working", not how much is left. Show it through [CvLoading]; a button has its own spinner.
 */
@Composable
fun CvLogoLoader(modifier: Modifier = Modifier) {
    val art = remember { LoaderArt() }
    // Each pass ends on the whole logo, which is what stays on screen when the phone has animations switched off.
    val pass = rememberInfiniteTransition(label = "logoLoader").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(CvMotion.LOADER, easing = LinearEasing)), label = "pass",
    )
    Spacer(
        modifier.width(CvSize.loaderWidth).aspectRatio(LOADER_WIDTH / HEIGHT)
            .semantics {
                contentDescription = "Loading"
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            }
            // The pass is read in the draw phase, so a frame redraws without recomposing.
            .drawBehind { scale(size.width / LOADER_WIDTH, pivot = Offset.Zero) { drawLoader(art, pass.value) } },
    )
}

private fun DrawScope.drawLoader(art: LoaderArt, pass: Float) {
    paths(art.lettering)
    paths(art.stripes, TRACK_ALPHA)
    when {
        pass < CLEAR_UNTIL -> paths(art.stripes, 1f - pass / CLEAR_UNTIL)
        pass >= FULL_FROM -> paths(art.stripes)
        else -> {
            val edge = loaderFillEdge(FastOutSlowInEasing.transform((pass - CLEAR_UNTIL) / (FULL_FROM - CLEAR_UNTIL)))
            // The leading edge leans like the ends of the stripes.
            val filled = Path().apply {
                moveTo(0f, 0f)
                lineTo(edge + LEAN * STRIPE_TOP, 0f)
                lineTo(edge - LEAN * (HEIGHT - STRIPE_TOP), HEIGHT)
                lineTo(0f, HEIGHT)
                close()
            }
            clipPath(filled) { paths(art.stripes) }
        }
    }
}

/** Draws [paths] in their own units and colours. */
internal fun DrawScope.paths(paths: List<ArtPath>, alpha: Float = 1f) {
    if (alpha > 0f) paths.forEach { drawPath(it.path, it.color, alpha) }
}

/**
 * Where the fill has reached along the top of the stripes, in the artwork's units, when [filled] (0 to 1) of them is
 * coloured. It steps over GARAGE, so the bar never seems to stop behind the word.
 */
internal fun loaderFillEdge(filled: Float): Float {
    val reached = filled * (LEFT_STRIPES_END + LOADER_WIDTH - RIGHT_STRIPE_START)
    return if (reached <= LEFT_STRIPES_END) reached else RIGHT_STRIPE_START + reached - LEFT_STRIPES_END
}

// design/loading-logo.svg, in its units.
internal const val LOADER_WIDTH = 360f
private const val HEIGHT = 86.2f
private const val STRIPE_TOP = 68.2f
internal const val LEFT_STRIPES_END = 190.8f
internal const val RIGHT_STRIPE_START = 309.897f
/** How far the ends of the stripes move sideways for each unit up. */
private const val LEAN = 0.6325f

/** The stripes still to fill. */
private const val TRACK_ALPHA = 0.18f
/** Share of a pass spent fading the last fill out, and the point where the stripes are full again. */
private const val CLEAR_UNTIL = 0.15f
private const val FULL_FROM = 0.88f
