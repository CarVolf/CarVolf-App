package com.carvolf.carvolfapp.app.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvIcon
import com.carvolf.carvolfapp.app.design.tokens.CvRadius
import com.carvolf.carvolfapp.app.design.tokens.CvSize
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvType

/** A screen: fixed [topBar], content, and [bottomBar] that stays above the keyboard. */
@Composable
fun CvScreen(modifier: Modifier = Modifier, topBar: (@Composable () -> Unit)? = null, bottomBar: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxSize().background(CvColors.surface).imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (topBar != null) Box(Modifier.widthIn(max = CvSize.contentMax).statusBarsPadding()) { topBar() }
        // A bottom bar already keeps clear of the phone's navigation bar; without one the scrolling content must.
        val insets = if (bottomBar == null) Modifier else Modifier.consumeWindowInsets(WindowInsets.navigationBars)
        Column(Modifier.weight(1f).then(insets).widthIn(max = CvSize.contentMax).fillMaxWidth(), content = content)
        bottomBar?.invoke()
    }
}

/** Scrolling content with the screen's side margins. */
@Composable
fun CvScroll(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = CvSpacing.page).padding(bottom = CvSpacing.xxl), content = content)
}

/** Back arrow and, on most screens, a title. */
@Composable
fun CvTopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().heightIn(min = CvSize.topBar).padding(start = CvSpacing.xs, end = CvSpacing.page), verticalAlignment = Alignment.CenterVertically) {
        CvIconButton(CvIcons.ChevronLeft, "Back", onBack, tint = CvColors.accent)
        Text(title, style = CvType.barTitle, color = CvColors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
    }
}

/** The title of a tab, which has no back arrow. */
@Composable
fun CvTabTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title, style = CvType.barTitle, color = CvColors.ink,
        modifier = modifier.fillMaxWidth().padding(horizontal = CvSpacing.page).padding(top = CvSpacing.xl, bottom = CvSpacing.lg).semantics { heading() },
    )
}

/** The screen's main buttons, fixed at the bottom. */
@Composable
fun CvActionBar(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(CvColors.surface), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.widthIn(max = CvSize.contentMax).navigationBarsPadding().padding(horizontal = CvSpacing.page, vertical = CvSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CvSpacing.sm), content = content,
        )
    }
}

data class CvTab(val label: String, val icon: ImageVector)

@Composable
fun CvBottomNav(tabs: List<CvTab>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    // Out of the way while typing, so search results keep their room.
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    val typing by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    if (typing) return
    Column(modifier.fillMaxWidth().background(CvColors.surface), horizontalAlignment = Alignment.CenterHorizontally) {
        CvDivider()
        Row(Modifier.widthIn(max = CvSize.contentMax).navigationBarsPadding().padding(horizontal = CvSpacing.sm).padding(vertical = CvSpacing.sm), horizontalArrangement = Arrangement.spacedBy(CvSpacing.xs)) {
            tabs.forEachIndexed { i, tab ->
                val on = i == selected
                Column(
                    Modifier.weight(1f).clip(CvRadius.block).background(if (on) CvColors.primary else CvColors.surface)
                        .selectable(on, role = Role.Tab) { onSelect(i) }.semantics { contentDescription = tab.label }.padding(vertical = CvSpacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(CvSpacing.xs),
                ) {
                    CvIconImage(tab.icon, Modifier.size(CvIcon.lg), if (on) CvColors.ink else CvColors.textMuted)
                    // Shrinks to stay whole when the phone's text is large: "Appointments" fills its tab.
                    BasicText(
                        tab.label, style = CvType.nav.copy(color = if (on) CvColors.ink else CvColors.textMuted), maxLines = 1, softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = CvType.nav.fontSize / 2, maxFontSize = CvType.nav.fontSize),
                        modifier = Modifier.clearAndSetSemantics { },
                    )
                }
            }
        }
    }
}
