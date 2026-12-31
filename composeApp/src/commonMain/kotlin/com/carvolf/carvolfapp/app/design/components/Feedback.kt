package com.carvolf.carvolfapp.app.design.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvIcon
import com.carvolf.carvolfapp.app.design.tokens.CvMotion
import com.carvolf.carvolfapp.app.design.tokens.CvRadius
import com.carvolf.carvolfapp.app.design.tokens.CvSize
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvStroke
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.shared.model.StepState
import com.carvolf.carvolfapp.shared.model.TimelineStep

/** Nothing here, or it could not load: one sentence and the one next action. */
@Composable
fun CvMessage(icon: ImageVector, title: String, message: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}, primary: Boolean = false) {
    Column(
        modifier.fillMaxWidth().padding(vertical = CvSpacing.huge, horizontal = CvSpacing.lg).semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(CvSpacing.sm),
    ) {
        Box(Modifier.size(CvSize.tileLarge).background(CvColors.muted, CvRadius.pill), contentAlignment = Alignment.Center) { CvIconImage(icon) }
        Text(title, style = CvType.barTitle, color = CvColors.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = CvSpacing.sm))
        Text(message, style = CvType.body, color = CvColors.textSecondary, textAlign = TextAlign.Center)
        if (action != null) CvButton(action, onAction, Modifier.padding(top = CvSpacing.md), if (primary) ButtonKind.Primary else ButtonKind.Outline)
    }
}

@Composable
fun CvLoadError(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) =
    CvMessage(CvIcons.CircleAlert, "Not Loaded", message, modifier, "Try Again", onRetry)

/** A failed action, shown beside its button. */
@Composable
fun CvInlineError(message: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().background(CvColors.error.background, CvRadius.field).padding(CvSpacing.md).semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm),
    ) {
        CvIconImage(CvIcons.CircleAlert, Modifier.size(CvIcon.md), CvColors.error.content)
        Text(message, style = CvType.body, color = CvColors.error.content)
    }
}

/** Grey card shapes while a list or page loads. */
@Composable
fun CvLoading(modifier: Modifier = Modifier, cards: Int = 3) {
    val pulse by rememberInfiniteTransition().animateFloat(1f, 0.5f, infiniteRepeatable(tween(CvMotion.PULSE), RepeatMode.Reverse))
    Column(modifier.fillMaxWidth().semantics { contentDescription = "Loading" }, verticalArrangement = Arrangement.spacedBy(CvSpacing.stack)) {
        repeat(cards) { Box(Modifier.fillMaxWidth().height(CvSize.textArea).alpha(pulse).background(CvColors.muted, CvRadius.card)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CvSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = CvRadius.sheet,
        containerColor = CvColors.surface,
        scrimColor = CvColors.scrim,
        dragHandle = { Box(Modifier.padding(top = CvSpacing.sm).size(CvSpacing.xxxl, CvSpacing.xs).background(CvColors.fieldBorder, CvRadius.pill)) },
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(horizontal = CvSpacing.page).padding(bottom = CvSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(CvSpacing.md),
        ) {
            Text(title, style = CvType.cardTitle, color = CvColors.ink, modifier = Modifier.padding(top = CvSpacing.md).semantics { heading() })
            content()
        }
    }
}

/** Asked before anything that can't be undone. [confirm] names the action. */
@Composable
fun CvConfirmSheet(title: String, message: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit, loading: Boolean = false, error: String? = null, keep: String = "Go Back") {
    CvSheet(title, onDismiss) {
        Text(message, style = CvType.body, color = CvColors.textSecondary)
        if (error != null) CvInlineError(error)
        CvButton(confirm, onConfirm, kind = ButtonKind.Danger, loading = loading)
        CvButton(keep, onDismiss, kind = ButtonKind.Outline)
    }
}

/** The steps of a booking: solid between finished steps, dashed towards the next one. */
@Composable
fun CvTimeline(steps: List<TimelineStep>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        steps.forEachIndexed { i, step ->
            val next = steps.getOrNull(i + 1)
            Row(Modifier.height(IntrinsicSize.Min).semantics(mergeDescendants = true) { }, horizontalArrangement = Arrangement.spacedBy(CvSpacing.card)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    StepDot(step.state)
                    if (next != null) {
                        val solid = next.state != StepState.Next
                        Box(
                            Modifier.padding(vertical = CvSpacing.xs).width(CvStroke.step).weight(1f).drawBehind {
                                val dash = size.width * 2
                                drawLine(
                                    if (solid) CvColors.ink else CvColors.stepNext, Offset(center.x, 0f), Offset(center.x, size.height), size.width,
                                    pathEffect = if (solid) null else PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
                                )
                            },
                        )
                    }
                }
                Column(Modifier.weight(1f).heightIn(min = if (next == null) CvSize.step else CvSize.fieldLarge).padding(top = CvSpacing.xs, bottom = CvSpacing.xs), verticalArrangement = Arrangement.spacedBy(CvSpacing.xs)) {
                    Text(step.title, style = CvType.item, color = if (step.state == StepState.Next) CvColors.textMuted else CvColors.ink)
                    if (step.detail != null) Text(step.detail.orEmpty(), style = CvType.body, color = CvColors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun StepDot(state: StepState) {
    val base = Modifier.size(CvSize.step)
    when (state) {
        StepState.Done -> Box(base.background(CvColors.ink, CvRadius.pill), Alignment.Center) { CvIconImage(CvIcons.Check, Modifier.size(CvIcon.sm), CvColors.primary) }
        StepState.Current -> Box(base.background(CvColors.ink, CvRadius.pill), Alignment.Center) { Box(Modifier.size(CvSpacing.md).background(CvColors.primary, CvRadius.pill)) }
        StepState.Next -> Box(base.border(CvStroke.focus, CvColors.stepNext, CvRadius.pill))
        StepState.Stopped -> Box(base.background(CvColors.danger, CvRadius.pill), Alignment.Center) { CvIconImage(CvIcons.X, Modifier.size(CvIcon.sm), CvColors.onInk) }
    }
}
