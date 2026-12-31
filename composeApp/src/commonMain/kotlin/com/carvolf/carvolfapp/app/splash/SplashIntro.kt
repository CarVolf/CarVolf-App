package com.carvolf.carvolfapp.app.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.carvolf.carvolfapp.app.resources.Res
import com.carvolf.carvolfapp.app.resources.splash_car
import com.carvolf.carvolfapp.app.design.components.paths
import com.carvolf.carvolfapp.app.design.tokens.ArtPath
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvMotion
import com.carvolf.carvolfapp.app.design.tokens.SplashArt
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.painterResource
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/*
 * The launch intro, drawn in Compose so the app needs no animation player. The artwork is design/splash-screen.svg:
 * lengths are its units, and times are frames, 60 a second.
 */
private const val LAST_FRAME = 180f
private const val LAST_FRAME_MS = 3_000
/** Everything has arrived; from here the picture only holds. */
private const val SETTLED_FRAME = 140f
/** The picture starts to fade here, and is gone by the last frame. */
private const val LEAVING_FRAME = 168f

private const val ART_WIDTH = 432f
private const val ART_HEIGHT = 920f
/** The middle of "Welcome to" and the logo together. */
private val LOGO_CENTER = Offset(216f, 268f)
/** How high above its place the V drops from, and how far it bounces when it lands. */
private const val V_DROP = 210f
private const val V_BOUNCE = 7f
/** The frame it lands on. */
private const val LANDED = 58f
/** The stripes shoot out both ways from here, under the V, behind an edge that leans as their ends do. */
private val STRIPES_START = Offset(232f, 323.6f)
private val STRIPES_LEFT = Offset(64f, 323.6f)
private val STRIPES_RIGHT = Offset(372f, 323.6f)
private val STRIPE_SLANT = Offset(6.4f, -10f)
/** Longer than the logo in any direction, so an edge always spans it. */
private const val REACH = 1_000f
private val CREDIT_CENTER = Offset(216f, 787.4f)
private const val CREDIT_HALF_HEIGHT = 26f
/** Where the car's picture starts, from design/tools/brand-art.js, and how far left it rolls in from. */
private const val CAR_TOP = 489f
private const val CAR_ROLL = 60f
/** The grey corners, along the screen's edge to the middle of their yellow stripe, and the stripe's width there. */
private const val TOP_CORNER = 218.7f
private const val BOTTOM_CORNER = 220.4f
private const val STRIPE_WIDTH = 11.3f
/** On tablets the artwork stops growing here, at a logo about 390dp wide. */
private const val MAX_ZOOM = 1.4f

private val EaseOut = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)
/** Speeds up like something falling. */
private val EaseFall = Easing { it * it }
/** Goes a little past its place and comes back. */
private val EaseOvershoot = Easing { val left = it - 1f; 1f + 2.4f * left * left * left + 1.4f * left * left }

/**
 * Plays the CarVolf intro once over the app and holds its last picture until the app is [ready], so a launch never shows
 * a loading screen. Then it fades away: the picture first, then the white behind it, so its logo never shows over the
 * screen it uncovers. [onSettled] comes when the picture stops moving (the app can build its first screen behind it
 * without dropping frames), [onFinished] when the intro is gone. With animations turned off on the phone it goes straight
 * to the app. It blocks touches while it shows.
 */
@Composable
internal fun SplashIntro(ready: Boolean, onSettled: () -> Unit, onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val art = remember { SplashArt() }
    val car = painterResource(Res.drawable.splash_car)
    val frame = remember { Animatable(0f) }
    val picture = remember { Animatable(1f) }
    val background = remember { Animatable(1f) }
    val appReady by rememberUpdatedState(ready)
    val settled by rememberUpdatedState(onSettled)
    val finished by rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        frame.animateTo(SETTLED_FRAME, tween(milliseconds(SETTLED_FRAME), easing = LinearEasing))
        settled()
        frame.animateTo(LEAVING_FRAME, tween(milliseconds(LEAVING_FRAME - SETTLED_FRAME), easing = LinearEasing))
        snapshotFlow { appReady }.first { it }
        picture.animateTo(0f, tween(milliseconds(LAST_FRAME - LEAVING_FRAME), easing = CvMotion.exit))
        background.animateTo(0f, tween(CvMotion.SLOW, easing = CvMotion.exit))
        finished()
    }
    val navigationBars = WindowInsets.navigationBars
    Box(
        modifier.fillMaxSize()
            .graphicsLayer { alpha = background.value }
            .background(CvColors.surface)
            .pointerInput(Unit) {}
            .clearAndSetSemantics { contentDescription = "Welcome to CarVolf Garage. Powered by Tota Mistri." },
    ) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = picture.value }) {
            drawSplash(art, car, frame.value, bottomInset = navigationBars.getBottom(this).toFloat())
        }
    }
}

/**
 * The intro at [frame]; frame 0 is plain white, like the system splash before it. The corners, the car, the logo and the
 * credit are placed separately, so tablets and landscape keep them all; on a phone they land where the artwork has them.
 */
private fun DrawScope.drawSplash(art: SplashArt, car: Painter, frame: Float, bottomInset: Float) {
    val zoom = min(min(size.width, size.height) / ART_WIDTH, MAX_ZOOM * density)
    fun down(y: Float) = size.height * y / ART_HEIGHT

    // The car rolls in from the left edge, which it runs off.
    val rolled = progress(frame, 60f, 128f, EaseOut)
    val carSize = car.intrinsicSize / density
    val carMiddle = CAR_TOP + carSize.height / 2
    artwork(Offset(0f, carMiddle), Offset(0f, down(carMiddle)), zoom) {
        translate(left = -CAR_ROLL * (1f - rolled), top = CAR_TOP) { with(car) { draw(carSize, alpha = rolled) } }
    }

    val corners = progress(frame, 0f, 36f, EaseOut)
    corner(Offset.Zero, TOP_CORNER * zoom * corners, STRIPE_WIDTH * zoom, inward = 1f)
    corner(Offset(size.width, size.height), BOTTOM_CORNER * zoom * corners, STRIPE_WIDTH * zoom, inward = -1f)

    artwork(LOGO_CENTER, Offset(size.width / 2, down(LOGO_CENTER.y)), zoom) { logo(art, frame) }

    val creditY = min(down(CREDIT_CENTER.y), size.height - bottomInset - CREDIT_HALF_HEIGHT * zoom)
    artwork(CREDIT_CENTER, Offset(size.width / 2, creditY), zoom) {
        val left = 1f - progress(frame, 108f, 138f, EaseOut)
        translate(top = 8f * left) { paths(art.credit, alpha = 1f - left) }
    }
}

/** A grey corner of the screen at [at], [reach] along both edges, behind a yellow stripe [stripe] wide there. */
private fun DrawScope.corner(at: Offset, reach: Float, stripe: Float, inward: Float) {
    if (reach <= 0f) return
    fun triangle(leg: Float, color: Color) = drawPath(
        Path().apply {
            moveTo(at.x, at.y)
            lineTo(at.x + leg * inward, at.y)
            lineTo(at.x, at.y + leg * inward)
            close()
        },
        color,
    )
    triangle(reach + stripe / 2, CvColors.primary)
    if (reach > stripe / 2) triangle(reach - stripe / 2, CvColors.muted)
}

private fun DrawScope.logo(art: SplashArt, frame: Float) {
    // The letters slide in from both sides, the ones nearest the V first, and leave a gap for it.
    letter(art.r, frame, start = 6f, from = -190f)
    letter(art.a, frame, start = 11f, from = -230f)
    letter(art.c, frame, start = 16f, from = -270f)
    letter(art.o, frame, start = 6f, from = 190f)
    letter(art.l, frame, start = 11f, from = 230f)
    letter(art.f, frame, start = 16f, from = 270f)

    // The V drops into the gap and bounces once.
    val fallen = progress(frame, 40f, LANDED, EaseFall)
    val bounce = V_BOUNCE * sin(PI.toFloat() * progress(frame, LANDED, 70f, LinearEasing))
    translate(top = -V_DROP * (1f - fallen) - bounce) { paths(art.v, alpha = progress(frame, 40f, 46f, LinearEasing)) }

    // Its landing sends the stripes out both ways, and GARAGE comes up letter by letter.
    val out = progress(frame, LANDED, 84f, EaseOut)
    reveal(out, STRIPES_START, STRIPES_LEFT, STRIPE_SLANT) { paths(art.leftStripes) }
    reveal(out, STRIPES_START, STRIPES_RIGHT, STRIPE_SLANT) { paths(art.rightStripe) }
    art.garage.forEachIndexed { i, letter ->
        val up = progress(frame, 72f + 4 * i, 86f + 4 * i, LinearEasing)
        translate(top = 10f * (1f - EaseOvershoot.transform(up))) { paths(listOf(letter), alpha = (up * 2).coerceAtMost(1f)) }
    }

    val welcome = progress(frame, 84f, 108f, EaseOut)
    translate(top = 18f * (1f - welcome)) { paths(art.welcome, alpha = welcome) }
}

/** One letter of the name, sliding to its place [from] a distance to its right, or left when negative. */
private fun DrawScope.letter(letter: List<ArtPath>, frame: Float, start: Float, from: Float) {
    val slid = progress(frame, start, start + 26f, LinearEasing)
    translate(left = from * (1f - EaseOvershoot.transform(slid))) { paths(letter, alpha = (slid * 3).coerceAtMost(1f)) }
}

/**
 * Uncovers [content] behind an edge that travels [from] one point [to] another, and lies along [slant].
 * [progress] 0 draws nothing and 1 draws it whole.
 */
private fun DrawScope.reveal(progress: Float, from: Offset, to: Offset, slant: Offset, content: DrawScope.() -> Unit) {
    if (progress <= 0f) return
    if (progress >= 1f) return content()
    val at = from + (to - from) * progress
    val along = slant * (REACH / slant.getDistance())
    val back = (from - to) * (REACH / (from - to).getDistance())
    val uncovered = Path().apply {
        listOf(at + along, at - along, at - along + back, at + along + back).forEachIndexed { i, corner ->
            if (i == 0) moveTo(corner.x, corner.y) else lineTo(corner.x, corner.y)
        }
        close()
    }
    clipPath(uncovered) { content() }
}

/** Draws in artwork units, with the artwork's [center] at [at] on the screen. */
private fun DrawScope.artwork(center: Offset, at: Offset, zoom: Float, content: DrawScope.() -> Unit) = withTransform({
    translate(at.x, at.y)
    scale(zoom, zoom, pivot = Offset.Zero)
    translate(-center.x, -center.y)
}) { content() }

private fun milliseconds(frames: Float): Int = (LAST_FRAME_MS * frames / LAST_FRAME).toInt()

private fun progress(frame: Float, start: Float, end: Float, easing: Easing): Float =
    easing.transform(((frame - start) / (end - start)).coerceIn(0f, 1f))
