package com.carvolf.carvolfapp.app.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvTypography
import com.carvolf.carvolfapp.app.design.tokens.LocalCvTypography
import com.carvolf.carvolfapp.app.design.tokens.sjProFamily

/** Tokens for the Cv* components. Material 3 is only the engine for sheets, so its colours follow ours. */
@Composable
fun CarVolfTheme(content: @Composable () -> Unit) {
    val family = sjProFamily()
    val type = remember(family) { CvTypography(family) }
    val scheme = remember {
        lightColorScheme(
            primary = CvColors.ink, onPrimary = CvColors.onInk, background = CvColors.surface, onBackground = CvColors.ink,
            surface = CvColors.surface, onSurface = CvColors.ink, surfaceContainerLow = CvColors.surface, error = CvColors.danger, scrim = CvColors.scrim,
        )
    }
    CompositionLocalProvider(LocalCvTypography provides type) { MaterialTheme(colorScheme = scheme, content = content) }
}
