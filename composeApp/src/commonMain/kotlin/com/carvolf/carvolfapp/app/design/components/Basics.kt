package com.carvolf.carvolfapp.app.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvIcon
import com.carvolf.carvolfapp.app.design.tokens.CvRadius
import com.carvolf.carvolfapp.app.design.tokens.CvSize
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvStroke
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.app.design.tokens.LOGO_ASPECT
import com.carvolf.carvolfapp.app.design.tokens.Tone
import com.carvolf.carvolfapp.app.design.tokens.carVolfLogo
import com.carvolf.carvolfapp.app.resources.Res
import com.carvolf.carvolfapp.app.resources.sign_in_garage
import com.carvolf.carvolfapp.shared.format.initials
import com.carvolf.carvolfapp.shared.model.AppointmentStatus
import org.jetbrains.compose.resources.painterResource

/**
 * The only way to show the wordmark: one near-black colour, without GARAGE. The colour logo is only on the launcher icon,
 * in the Sign In photo ([CvSignInPhoto]), in the launch intro (SplashIntro) and in the loading logo ([CvLogoLoader]).
 */
@Composable
fun BrandLogo(modifier: Modifier = Modifier) {
    val logo = remember { carVolfLogo(CvColors.ink) }
    Image(logo, contentDescription = "CarVolf", modifier = modifier.width(CvSize.logoWidth).aspectRatio(LOGO_ASPECT))
}

/** The garage at the top of Sign In, cropped as in the Figma design. The picture carries its own colour logo. */
@Composable
fun CvSignInPhoto(modifier: Modifier = Modifier) {
    Image(
        painterResource(Res.drawable.sign_in_garage), contentDescription = "CarVolf garage", contentScale = ContentScale.Crop,
        alignment = BiasAlignment(0f, PHOTO_BIAS), modifier = modifier.fillMaxWidth().aspectRatio(PHOTO_ASPECT),
    )
}

/** 432 by 220 in Figma, starting 320 down a picture 576 tall. */
private const val PHOTO_ASPECT = 432f / 220f
private const val PHOTO_BIAS = 320f / (576f - 220f) * 2 - 1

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

/** The yellow block behind the plate on Add Vehicle. */
@Composable
fun CvHighlight(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(CvColors.primary, CvRadius.card), content = content)
}

/** The grey card that sums up a booking, above the white ones. */
@Composable
fun CvSummaryCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val border = BorderStroke(CvStroke.thin, CvColors.cardBorder)
    val inner: @Composable () -> Unit = { Column(Modifier.padding(horizontal = CvSpacing.card, vertical = CvSpacing.md), content = content) }
    if (onClick == null) Surface(modifier.fillMaxWidth(), CvRadius.field, CvColors.muted, border = border, content = inner)
    else Surface(onClick, modifier.fillMaxWidth(), shape = CvRadius.field, color = CvColors.muted, border = border, content = inner)
}

/** A white card with its own title over a hairline. */
@Composable
fun CvSectionCard(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    CvCard(modifier) {
        Text(title, style = CvType.section, color = CvColors.textSecondary, modifier = Modifier.semantics { heading() })
        CvDivider(Modifier.padding(vertical = CvSpacing.md))
        content()
    }
}

/** A few words on a tint: a service, a registration number, "In 2 Days". */
@Composable
fun CvTag(text: String, modifier: Modifier = Modifier, tone: Tone = CvColors.info) {
    Text(
        text, style = CvType.tag, color = tone.content, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = modifier.background(tone.background, CvRadius.tag).padding(horizontal = CvSpacing.sm, vertical = CvSpacing.xs),
    )
}

/** An icon on a rounded square. Yellow in a menu, near-black with a yellow icon on a service. */
@Composable
fun CvIconTile(icon: ImageVector, modifier: Modifier = Modifier, dark: Boolean = false) {
    Box(modifier.size(CvSize.tile).background(if (dark) CvColors.ink else CvColors.primary, CvRadius.tile), contentAlignment = Alignment.Center) {
        CvIconImage(icon, Modifier.size(CvIcon.md), if (dark) CvColors.primary else CvColors.ink)
    }
}

@Composable
fun CvDivider(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(CvStroke.thin).background(CvColors.divider))

@Composable
fun CvSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, style = CvType.section, color = CvColors.textSecondary,
        modifier = modifier.padding(top = CvSpacing.section, bottom = CvSpacing.sectionTitle).semantics { heading() },
    )
}

/** Small grey text under a group, or beside a field. */
@Composable
fun CvNote(text: String, modifier: Modifier = Modifier) {
    Text(text, style = CvType.note, color = CvColors.textMuted, modifier = modifier.padding(horizontal = CvSpacing.noteInset))
}

/** A garage's initials. Decorative: the name is always beside it. */
@Composable
fun CvInitials(name: String, modifier: Modifier = Modifier, large: Boolean = false) {
    Box(
        modifier.size(if (large) CvSize.tileLarge else CvSize.tile).background(CvColors.muted, CvRadius.tile).clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) { Text(initials(name), style = if (large) CvType.title else CvType.price, color = CvColors.accent) }
}

/** The customer's first letter in a circle. Decorative: the name is always beside it. */
@Composable
fun CvAvatar(name: String, modifier: Modifier = Modifier) {
    Box(modifier.size(CvSize.avatar).background(CvColors.muted, CvRadius.pill).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        Text(initials(name).take(1), style = CvType.hero, color = CvColors.accent)
    }
}

/** Where a car's picture would be: CarVolf has none. */
@Composable
fun CvCarTile(modifier: Modifier = Modifier) {
    Box(modifier.size(CvSize.tileLarge).background(CvColors.muted, CvRadius.block), contentAlignment = Alignment.Center) {
        CvIconImage(CvIcons.Car, Modifier.size(CvIcon.shortcut), CvColors.textMuted)
    }
}

/** A grey label and its value on one line: "Fuel: Diesel". */
@Composable
fun CvLabelled(label: String, value: String, modifier: Modifier = Modifier, style: TextStyle = CvType.body) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = CvColors.textSecondary)) { append("$label ") }
            append(value)
        },
        style = style, color = CvColors.ink, modifier = modifier,
    )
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
        modifier.heightIn(min = CvSize.badge).background(tone.background, CvRadius.tag).padding(horizontal = CvSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(CvSpacing.xs), verticalAlignment = Alignment.CenterVertically,
    ) {
        CvIconImage(icon, Modifier.size(CvIcon.sm), tone.content)
        Text(status.label, style = CvType.tag, color = tone.content)
    }
}

/** Text that opens something. Blue, never yellow. */
@Composable
fun CvTextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = CvColors.accent, style: TextStyle = CvType.bodyStrong) {
    Box(
        modifier.clip(CvRadius.pill).clickable(role = Role.Button, onClick = onClick).heightIn(min = CvSize.touch).padding(horizontal = CvSpacing.sm),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = style, color = color, textAlign = TextAlign.Center) }
}

/** An icon with a title and detail: opening hours, address. */
@Composable
fun CvInfoRow(icon: ImageVector, title: String, detail: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
        CvIconImage(icon, Modifier.size(CvIcon.lg), CvColors.accent)
        Column(Modifier.weight(1f)) {
            Text(title, style = CvType.item, color = CvColors.ink)
            Text(detail, style = CvType.body, color = CvColors.textSecondary)
        }
    }
}

/** A tappable settings row, its icon on a yellow tile and the chevron right after the title, as in the Figma design. */
@Composable
fun CvMenuRow(title: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, detail: String? = null, danger: Boolean = false, chevron: Boolean = true) {
    val color = if (danger) CvColors.danger else CvColors.ink
    Row(
        modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = CvSize.touch).padding(vertical = CvSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(CvSpacing.md), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) CvIconTile(icon)
        Column(Modifier.weight(1f, fill = false)) {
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
        modifier.fillMaxWidth().background(CvColors.info.background, CvRadius.field).padding(CvSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm),
    ) {
        CvIconImage(CvIcons.Info, Modifier.size(CvIcon.md), CvColors.info.content)
        Text(text, style = CvType.note, color = CvColors.info.content)
    }
}
