package com.carvolf.carvolfapp.app.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvIcon
import com.carvolf.carvolfapp.app.design.tokens.CvRadius
import com.carvolf.carvolfapp.app.design.tokens.CvSize
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvStroke
import com.carvolf.carvolfapp.app.design.tokens.CvType

/**
 * Continue with Google. Google's branding rules set its colours, its wording and the four-colour G, which is why the G is
 * here and not in CvIcons. Don't restyle it: developers.google.com/identity/branding-guidelines.
 */
@Composable
fun CvGoogleButton(onClick: () -> Unit, modifier: Modifier = Modifier, loading: Boolean = false) {
    Surface(
        onClick = onClick,
        enabled = !loading,
        shape = CvRadius.pill,
        color = CvColors.surface,
        border = BorderStroke(CvStroke.thin, CvColors.googleBorder),
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) { role = Role.Button; if (loading) stateDescription = "Working" },
    ) {
        Row(
            Modifier.heightIn(min = CvSize.button).padding(horizontal = CvSpacing.md, vertical = CvSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(CvSpacing.md, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) CircularProgressIndicator(Modifier.size(CvIcon.md), color = CvColors.googleText, strokeWidth = CvStroke.focus)
            else Image(GoogleG, contentDescription = null, Modifier.size(CvIcon.md))
            Text("Continue with Google", style = CvType.button, color = CvColors.googleText)
        }
    }
}

private val GoogleG: ImageVector by lazy {
    fun ImageVector.Builder.part(color: Color, path: String) = addPath(PathParser().parsePathString(path).toNodes(), fill = SolidColor(color))
    ImageVector.Builder("Google", 24.dp, 24.dp, 48f, 48f).apply {
        part(CvColors.googleRed, "M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z")
        part(CvColors.googleBlue, "M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z")
        part(CvColors.googleYellow, "M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z")
        part(CvColors.googleGreen, "M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z")
    }.build()
}
