package com.carvolf.carvolfapp.app.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvIcon
import com.carvolf.carvolfapp.app.design.tokens.CvRadius
import com.carvolf.carvolfapp.app.design.tokens.CvSize
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvStroke
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.shared.format.formatDate
import com.carvolf.carvolfapp.shared.format.fullName
import com.carvolf.carvolfapp.shared.format.shortName
import kotlinx.datetime.LocalDate

/** A filter or a time: a pill that turns yellow when chosen. */
@Composable
fun CvChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, large: Boolean = false) {
    Box(
        modifier.heightIn(min = if (large) CvSize.time else CvSize.chip).clip(CvRadius.pill)
            .background(if (selected) CvColors.primary else CvColors.surface)
            .border(CvStroke.thin, if (selected) CvColors.primary else CvColors.fieldBorder, CvRadius.pill)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = CvSpacing.card),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = CvType.label, color = CvColors.ink, maxLines = 1) }
}

/** Parts of one list, side by side: Upcoming and Past. Only the chosen one is filled. */
@Composable
fun <T> CvTabs(options: List<T>, selected: T, onSelect: (T) -> Unit, text: (T) -> String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
        options.forEach { option ->
            val on = option == selected
            Box(
                Modifier.heightIn(min = CvSize.time).clip(CvRadius.pill).background(if (on) CvColors.primary else CvColors.surface)
                    .selectable(on, role = Role.Tab) { onSelect(option) }.padding(horizontal = CvSpacing.lg),
                contentAlignment = Alignment.Center,
            ) { Text(text(option), style = CvType.label, color = if (on) CvColors.ink else CvColors.textSecondary, maxLines = 1) }
        }
    }
}

/** One choice out of a few, joined in a single field: Fuel. */
@Composable
fun <T> CvSegmented(options: List<T>, selected: T?, onSelect: (T) -> Unit, text: (T) -> String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(CvRadius.field).border(CvStroke.thin, CvColors.fieldBorder, CvRadius.field)) {
        options.forEachIndexed { i, option ->
            val on = option == selected
            if (i > 0) Box(Modifier.width(CvStroke.thin).fillMaxHeight().background(CvColors.fieldBorder))
            Box(
                Modifier.weight(1f).heightIn(min = CvSize.segment).fillMaxHeight().background(if (on) CvColors.primary else CvColors.surface)
                    .selectable(on, role = Role.RadioButton) { onSelect(option) },
                contentAlignment = Alignment.Center,
            ) { Text(text(option), style = CvType.label, color = CvColors.ink, maxLines = 1) }
        }
    }
}

/** A day to choose; struck through and off when the garage is closed. */
@Composable
fun CvDay(date: LocalDate, selected: Boolean, available: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = if (available) CvColors.ink else CvColors.unavailable
    val strike = if (available) null else TextDecoration.LineThrough
    val spoken = "${date.dayOfWeek.fullName} ${formatDate(date)}" + if (available) "" else ", closed"
    Column(
        modifier.heightIn(min = CvSize.day).clip(CvRadius.day)
            .background(when { selected -> CvColors.primary; available -> CvColors.surface; else -> CvColors.muted })
            .border(if (selected) CvStroke.focus else CvStroke.thin, if (selected) CvColors.ink else CvColors.fieldBorder, CvRadius.day)
            .selectable(selected, enabled = available, role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(date.day.toString(), style = CvType.dayNumber, color = color, textDecoration = strike)
        Text(date.dayOfWeek.shortName, style = CvType.tag, color = if (selected || !available) color else CvColors.textSecondary, textDecoration = strike)
    }
}

/** A service to tick. The whole row is the target. */
@Composable
fun CvCheckRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(
        modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox, onValueChange = onChange).heightIn(min = CvSize.touch),
        horizontalArrangement = Arrangement.spacedBy(CvSpacing.md), verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = CvType.item, color = CvColors.ink, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = CvType.body, color = CvColors.textSecondary)
        Box(
            Modifier.size(CvSize.check).background(if (checked) CvColors.primary else CvColors.surface, CvRadius.check)
                .border(CvStroke.thin, if (checked) CvColors.ink else CvColors.checkBorder, CvRadius.check),
            contentAlignment = Alignment.Center,
        ) { if (checked) CvIconImage(CvIcons.Check, Modifier.size(CvIcon.sm)) }
    }
}
