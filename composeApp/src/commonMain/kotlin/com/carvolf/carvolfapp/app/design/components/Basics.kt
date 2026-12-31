package com.carvolf.carvolfapp.app.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvIcon
import com.carvolf.carvolfapp.app.design.tokens.CvRadius
import com.carvolf.carvolfapp.app.design.tokens.CvSize
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvStroke
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.app.design.tokens.LOGO_ASPECT
import com.carvolf.carvolfapp.app.design.tokens.carVolfLogo
import com.carvolf.carvolfapp.shared.format.initials
import com.carvolf.carvolfapp.shared.format.shortMonth
import com.carvolf.carvolfapp.shared.model.AppointmentStatus
import kotlinx.datetime.LocalDate

/** The only way to show the wordmark: one near-black colour, without GARAGE. */
@Composable
fun BrandLogo(modifier: Modifier = Modifier) {
    val logo = remember { carVolfLogo(CvColors.ink) }
    Image(logo, contentDescription = "CarVolf", modifier = modifier.width(CvSize.logoWidth).aspectRatio(LOGO_ASPECT))
}

@Composable
fun CvIconImage(icon: ImageVector, modifier: Modifier = Modifier, tint: Color = CvColors.ink) {
    Icon(icon, contentDescription = null, tint = tint, modifier = modifier.size(CvIcon.lg))
}

/** A white card with a hairline border; tappable when [onClick] is given. [rows]: its rows bring their own height, so it adds little above and below. */
@Composable
fun CvCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, rows: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val base = modifier.fillMaxWidth()
    val border = BorderStroke(CvStroke.thin, CvColors.cardBorder)
    val inner: @Composable () -> Unit = { Column(Modifier.padding(horizontal = CvSpacing.card, vertical = if (rows) CvSpacing.xxs else CvSpacing.card), content = content) }
    if (onClick == null) {
        Surface(modifier = base, shape = CvRadius.card, color = CvColors.surface, border = border, content = inner)
    } else {
        Surface(onClick = onClick, modifier = base, shape = CvRadius.card, color = CvColors.surface, border = border, content = inner)
    }
}

/** The yellow block: the plate on Add Vehicle, the time on Appointment. */
@Composable
fun CvHighlight(modifier: Modifier = Modifier, active: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(if (active) CvColors.primary else CvColors.muted, CvRadius.card), content = content)
}

@Composable
fun CvDivider(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(CvStroke.thin).background(CvColors.divider))

@Composable
fun CvSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, style = CvType.section, color = CvColors.ink,
        modifier = modifier.padding(top = CvSpacing.section, bottom = CvSpacing.sectionTitle).semantics { heading() },
    )
}

/** Small grey text under a group, lined up with the text inside the pills. */
@Composable
fun CvNote(text: String, modifier: Modifier = Modifier) {
    Text(text, style = CvType.note, color = CvColors.textMuted, modifier = modifier.padding(horizontal = CvSpacing.noteInset))
}

/** A garage's initials. Decorative: its name is always beside it. */
@Composable
fun CvInitials(name: String, modifier: Modifier = Modifier, large: Boolean = false) {
    Box(
        modifier.size(if (large) CvSize.tileLarge else CvSize.tile).background(CvColors.muted, CvRadius.tile).clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) { Text(initials(name), style = if (large) CvType.cardTitle else CvType.price, color = CvColors.ink) }
}

/** The black day tile on an appointment. */
@Composable
fun CvDateTile(date: LocalDate, modifier: Modifier = Modifier) {
    Column(
        modifier.width(CvSize.dateTileWidth).heightIn(min = CvSize.dateTileHeight).background(CvColors.ink, CvRadius.tile).padding(vertical = CvSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(date.day.toString(), style = CvType.title, color = CvColors.onInk)
        Text(date.shortMonth, style = CvType.note, color = CvColors.onInk)
    }
}

@Composable
fun CvStatusBadge(status: AppointmentStatus, modifier: Modifier = Modifier) {
    val (tone, icon) = when (status) {
        AppointmentStatus.Requested -> CvColors.info to CvIcons.Clock
        AppointmentStatus.Confirmed -> CvColors.success to CvIcons.Check
        AppointmentStatus.CheckedIn -> CvColors.success to CvIcons.CircleCheck
        AppointmentStatus.Declined -> CvColors.error to CvIcons.X
        AppointmentStatus.Cancelled -> CvColors.neutral to CvIcons.X
        AppointmentStatus.NoShow -> CvColors.warning to CvIcons.TriangleAlert
    }
    Row(
        modifier.heightIn(min = CvSize.badge).background(tone.background, CvRadius.pill).padding(horizontal = CvSpacing.stack),
        horizontalArrangement = Arrangement.spacedBy(CvSpacing.xs), verticalAlignment = Alignment.CenterVertically,
    ) {
        CvIconImage(icon, Modifier.size(CvIcon.sm), tone.content)
        Text(status.label, style = CvType.note.copy(fontWeight = CvType.label.fontWeight), color = tone.content)
    }
}

/** Text that opens something. Near-black and heavier, never yellow. */
@Composable
fun CvTextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = CvColors.ink, style: TextStyle = CvType.bodyStrong) {
    Box(
        modifier.clip(CvRadius.pill).clickable(role = Role.Button, onClick = onClick).heightIn(min = CvSize.touch).padding(horizontal = CvSpacing.sm),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = style, color = color, textAlign = TextAlign.Center) }
}

/** An icon with a title and detail: opening hours, address. */
@Composable
fun CvInfoRow(icon: ImageVector, title: String, detail: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
        CvIconImage(icon, Modifier.size(CvIcon.md))
        Column(Modifier.weight(1f)) {
            Text(title, style = CvType.item, color = CvColors.ink)
            Text(detail, style = CvType.body, color = CvColors.textSecondary)
        }
    }
}

/** A tappable settings row. */
@Composable
fun CvMenuRow(title: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, detail: String? = null, danger: Boolean = false, chevron: Boolean = true) {
    val color = if (danger) CvColors.danger else CvColors.ink
    Row(
        modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = CvSize.touch).padding(vertical = CvSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(CvSpacing.md), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) CvIconImage(icon, Modifier.size(CvIcon.md), color)
        Column(Modifier.weight(1f)) {
            Text(title, style = CvType.item, color = color)
            if (detail != null) Text(detail, style = CvType.note, color = CvColors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (chevron) CvIconImage(CvIcons.ChevronRight, Modifier.size(CvIcon.md))
    }
}

/** The debug-only strip that says the data is not real. */
@Composable
fun CvSampleNotice(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().background(CvColors.info.background, CvRadius.card).border(CvStroke.thin, CvColors.info.background, CvRadius.card).padding(CvSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm),
    ) {
        CvIconImage(CvIcons.Info, Modifier.size(CvIcon.md), CvColors.info.content)
        Text(text, style = CvType.note, color = CvColors.info.content)
    }
}
