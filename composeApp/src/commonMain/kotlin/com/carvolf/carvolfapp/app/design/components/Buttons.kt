package com.carvolf.carvolfapp.app.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvIcon
import com.carvolf.carvolfapp.app.design.tokens.CvRadius
import com.carvolf.carvolfapp.app.design.tokens.CvSize
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvStroke
import com.carvolf.carvolfapp.app.design.tokens.CvType

/** Primary is yellow, one per screen. Outline is for other actions, Danger for the last step of something destructive. */
enum class ButtonKind { Primary, Outline, Danger }

/** A pill, full width unless [modifier] says otherwise. While [loading] it shows a spinner and can't be tapped. */
@Composable
fun CvButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val outline = kind == ButtonKind.Outline
    val container = when {
        outline -> if (pressed) CvColors.pressed else CvColors.muted
        !enabled -> CvColors.disabled
        kind == ButtonKind.Danger -> CvColors.danger
        else -> if (pressed) CvColors.primaryPressed else CvColors.primary
    }
    val content = when {
        !enabled -> CvColors.onDisabled
        kind == ButtonKind.Danger -> CvColors.onInk
        outline -> CvColors.textSecondary
        else -> CvColors.ink
    }
    Surface(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = CvRadius.pill,
        color = container,
        border = if (outline) BorderStroke(CvStroke.thin, if (enabled) CvColors.outlineBorder else CvColors.fieldBorder) else null,
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) { role = Role.Button; if (loading) stateDescription = "Working" },
    ) {
        Row(
            Modifier.heightIn(min = CvSize.button).padding(horizontal = CvSpacing.md, vertical = CvSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) CircularProgressIndicator(Modifier.size(CvIcon.md), color = content, strokeWidth = CvStroke.focus)
            else if (icon != null) CvIconImage(icon, Modifier.size(CvIcon.md), content)
            Text(text, style = CvType.button, color = content, textAlign = TextAlign.Center)
        }
    }
}

/** [contentDescription] is what a screen reader says: name the action and its object. */
@Composable
fun CvIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, outlined: Boolean = false, tint: Color = CvColors.ink) {
    Surface(
        onClick = onClick,
        shape = if (outlined) CvRadius.tile else CvRadius.pill,
        color = Color.Transparent,
        border = if (outlined) BorderStroke(CvStroke.thin, CvColors.fieldBorder) else null,
        modifier = modifier.size(CvSize.touch).semantics { this.contentDescription = contentDescription; role = Role.Button },
    ) { Box(contentAlignment = Alignment.Center) { CvIconImage(icon, Modifier.size(if (outlined) CvIcon.md else CvIcon.lg), tint) } }
}
