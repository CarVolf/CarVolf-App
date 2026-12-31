package com.carvolf.carvolfapp.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.components.ButtonKind
import com.carvolf.carvolfapp.app.design.components.CvButton
import com.carvolf.carvolfapp.app.design.components.CvSheet
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.shared.format.placeLine

/** Opens other apps. [call] only fills in the dialler: the customer places the call. */
class Links(private val open: (String) -> Unit) {
    fun call(phone: String) = open("tel:$phone")
    fun directions(address: String) = open("https://www.google.com/maps/search/?api=1&query=${encode(address)}")

    private fun encode(text: String) = text.encodeToByteArray().joinToString("") { b ->
        val c = b.toInt().toChar()
        if (c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9') c.toString() else "%" + (b.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0')
    }
}

@Composable
fun rememberLinks(): Links {
    val handler = LocalUriHandler.current
    var failed by remember { mutableStateOf(false) }
    if (failed) InfoSheet("Not Opened", "No app on this phone can open this.") { failed = false }
    // openUri throws when no app can take the link.
    return remember(handler) { Links { uri -> try { handler.openUri(uri) } catch (_: IllegalArgumentException) { failed = true } } }
}

@Composable
fun CallAndDirections(garageName: String, phone: String, address: String, modifier: Modifier = Modifier) {
    val links = rememberLinks()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(CvSpacing.stack)) {
        // Garages don't always give a number.
        if (phone.isNotBlank()) CvButton("Call", { links.call(phone) }, Modifier.weight(1f), ButtonKind.Outline, CvIcons.Phone)
        CvButton("Directions", { links.directions(placeLine(garageName, address)) }, Modifier.weight(1f), ButtonKind.Outline, CvIcons.Navigation)
    }
}

@Composable
fun InfoSheet(title: String, message: String, onDismiss: () -> Unit) {
    CvSheet(title, onDismiss) {
        Text(message, style = CvType.body, color = CvColors.textSecondary)
        CvButton("Close", onDismiss, kind = ButtonKind.Outline)
    }
}

/** The legal texts, which the owner still has to provide. */
enum class LegalText(val title: String) { Terms("Terms"), Privacy("Privacy Policy") }

@Composable
fun LegalSheet(text: LegalText, onDismiss: () -> Unit) =
    InfoSheet(text.title, "This text is not written yet. It will be here before the app is released.", onDismiss)
