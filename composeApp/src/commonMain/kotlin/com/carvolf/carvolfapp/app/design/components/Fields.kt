package com.carvolf.carvolfapp.app.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvIcon
import com.carvolf.carvolfapp.app.design.tokens.CvRadius
import com.carvolf.carvolfapp.app.design.tokens.CvSize
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvStroke
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.shared.validation.Mobile
import com.carvolf.carvolfapp.shared.validation.OneTimeCode
import com.carvolf.carvolfapp.shared.validation.Registration

/** Label above, control, one line of error below. */
@Composable
fun CvField(label: String, modifier: Modifier = Modifier, error: String? = null, control: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
        Text(label, style = CvType.fieldLabel, color = CvColors.ink)
        control()
        if (error != null) CvFieldError(error)
    }
}

@Composable
fun CvFieldError(error: String, modifier: Modifier = Modifier) {
    Row(
        modifier.semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(CvSpacing.xs), verticalAlignment = Alignment.CenterVertically,
    ) {
        CvIconImage(CvIcons.CircleAlert, Modifier.size(CvIcon.sm), CvColors.danger)
        Text(error, style = CvType.note, color = CvColors.danger)
    }
}

/** The frame around an input: grey, blue in focus, red on error. */
private fun Modifier.fieldFrame(focused: Boolean, error: Boolean, shape: Shape = CvRadius.field): Modifier =
    background(CvColors.surface, shape).border(
        if (focused || error) CvStroke.focus else CvStroke.thin,
        when { error -> CvColors.danger; focused -> CvColors.accent; else -> CvColors.fieldBorder }, shape,
    )

/** A text field. With [lines] over 1 it is a text area. */
@Composable
fun CvTextField(
    label: String,
    state: TextFieldState,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    error: String? = null,
    lines: Int = 1,
    inputTransformation: InputTransformation? = null,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    autoCorrect: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    /** The keyboard's action goes to the field below instead of [onDone]. */
    hasNext: Boolean = false,
    /** What the phone's password manager may fill in. */
    autofill: ContentType? = null,
    onDone: (() -> Unit)? = null,
) {
    CvField(label, modifier, error) {
        val interaction = remember { MutableInteractionSource() }
        val focused by interaction.collectIsFocusedAsState()
        val focus = LocalFocusManager.current
        val area = lines > 1
        BasicTextField(
            state = state,
            inputTransformation = inputTransformation,
            lineLimits = if (area) TextFieldLineLimits.MultiLine(minHeightInLines = lines) else TextFieldLineLimits.SingleLine,
            textStyle = CvType.field.copy(color = CvColors.ink),
            cursorBrush = SolidColor(CvColors.ink),
            keyboardOptions = KeyboardOptions(capitalization, autoCorrectEnabled = autoCorrect, keyboardType = keyboardType, imeAction = if (area) ImeAction.Default else if (hasNext) ImeAction.Next else ImeAction.Done),
            // A text area keeps Enter for a new line.
            onKeyboardAction = if (area) null else KeyboardActionHandler { if (hasNext) focus.moveFocus(FocusDirection.Down) else { focus.clearFocus(); onDone?.invoke() } },
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label; if (error != null) error(error); if (autofill != null) contentType = autofill },
            decorator = { inner ->
                Box(
                    Modifier.fieldFrame(focused, error != null)
                        .heightIn(min = if (area) CvSize.textArea else CvSize.field)
                        .padding(horizontal = CvSpacing.fieldInset, vertical = if (area) CvSpacing.lg else CvSpacing.sm),
                    contentAlignment = if (area) Alignment.TopStart else Alignment.CenterStart,
                ) {
                    if (state.text.isEmpty()) Text(placeholder, style = CvType.field, color = CvColors.onDisabled)
                    inner()
                }
            },
        )
    }
}

/** A password, hidden unless the eye is tapped. [new]: one being chosen, so a password manager can suggest one. */
@Composable
fun CvPasswordField(label: String, state: TextFieldState, onDone: () -> Unit, modifier: Modifier = Modifier, error: String? = null, new: Boolean = false) {
    // Not saveable: a password is hidden again whenever the screen is made anew.
    var shown by remember { mutableStateOf(false) }
    CvField(label, modifier, error) {
        val interaction = remember { MutableInteractionSource() }
        val focused by interaction.collectIsFocusedAsState()
        BasicSecureTextField(
            state = state,
            textObfuscationMode = if (shown) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
            textStyle = CvType.field.copy(color = CvColors.ink),
            cursorBrush = SolidColor(CvColors.ink),
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            onKeyboardAction = { onDone() },
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = label
                if (error != null) error(error)
                contentType = if (new) ContentType.NewPassword else ContentType.Password
            },
            decorator = { inner ->
                Row(
                    Modifier.fieldFrame(focused, error != null).heightIn(min = CvSize.field).padding(start = CvSpacing.fieldInset, end = CvSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { inner() }
                    CvIconButton(if (shown) CvIcons.EyeOff else CvIcons.Eye, if (shown) "Hide Password" else "Show Password", { shown = !shown }, tint = CvColors.textSecondary)
                }
            },
        )
    }
}

/** Mobile number with a fixed +91. [state] holds the digits only; a pasted "+91 98290 12345" is understood. */
@Composable
fun CvMobileField(label: String, state: TextFieldState, onDone: () -> Unit, modifier: Modifier = Modifier, error: String? = null) {
    CvField(label, modifier, error) {
        val interaction = remember { MutableInteractionSource() }
        val focused by interaction.collectIsFocusedAsState()
        BasicTextField(
            state = state,
            inputTransformation = MobileDigits,
            outputTransformation = MobileSpacing,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = CvType.field.copy(color = CvColors.ink),
            cursorBrush = SolidColor(CvColors.ink),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
            onKeyboardAction = { onDone() },
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label; if (error != null) error(error) },
            decorator = { inner ->
                Row(
                    Modifier.fieldFrame(focused, error != null).heightIn(min = CvSize.field).padding(horizontal = CvSpacing.fieldInset),
                    horizontalArrangement = Arrangement.spacedBy(CvSpacing.md), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("+91", style = CvType.field, color = CvColors.textMuted)
                    Box(Modifier.width(CvStroke.thin).height(CvIcon.lg).background(CvColors.fieldBorder))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (state.text.isEmpty()) Text("Mobile number", style = CvType.field, color = CvColors.onDisabled)
                        inner()
                    }
                }
            },
        )
    }
}

private val MobileDigits = InputTransformation {
    val typed = asCharSequence().toString()
    val digits = Mobile.normalise(typed).take(10)
    if (digits != typed) replace(0, length, digits)
}

/** Shows ten digits as "98290 12345" without storing the space. */
private val MobileSpacing = OutputTransformation { if (length > 5) insert(5, " ") }

/** Capitals and spaces, as on the plate; no more letters and digits than a plate has. */
val RegistrationInput = InputTransformation {
    val typed = asCharSequence().toString()
    if (Registration.normalise(typed).length > Registration.MAX_LENGTH || typed.length > Registration.MAX_LENGTH * 2) revertAllChanges()
    else if (typed.uppercase() != typed) replace(0, length, typed.uppercase())
}

@Composable
fun CvSearchField(state: TextFieldState, placeholder: String, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val focus = LocalFocusManager.current
    BasicTextField(
        state = state,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = CvType.field.copy(color = CvColors.ink),
        cursorBrush = SolidColor(CvColors.ink),
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words, autoCorrectEnabled = false, imeAction = ImeAction.Search),
        onKeyboardAction = { focus.clearFocus() },
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = placeholder },
        decorator = { inner ->
            Row(
                Modifier.fieldFrame(focused, false).heightIn(min = CvSize.field).padding(start = CvSpacing.fieldInset, end = CvSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(CvSpacing.stack), verticalAlignment = Alignment.CenterVertically,
            ) {
                CvIconImage(CvIcons.Search, Modifier.size(CvIcon.md), CvColors.accent)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (state.text.isEmpty()) Text(placeholder, style = CvType.field, color = CvColors.onDisabled, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    inner()
                }
                if (state.text.isNotEmpty()) CvIconButton(CvIcons.X, "Clear search", { state.clearText() })
            }
        },
    )
}

/** A field that opens a list in a sheet. [searchable] for long lists. */
@Composable
fun <T> CvSelectField(
    label: String,
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    text: (T) -> String,
    modifier: Modifier = Modifier,
    placeholder: String = "Choose",
    error: String? = null,
    enabled: Boolean = true,
    searchable: Boolean = false,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    CvField(label, modifier, error) {
        Row(
            Modifier.fillMaxWidth().fieldFrame(false, error != null).clip(CvRadius.field)
                .clickable(enabled = enabled, role = Role.DropdownList) { focus.clearFocus(); open = true }
                .semantics { contentDescription = label; if (error != null) error(error) }
                .heightIn(min = CvSize.field).padding(horizontal = CvSpacing.fieldInset),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                selected?.let(text) ?: placeholder, style = CvType.field, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (selected == null) CvColors.onDisabled else CvColors.ink, modifier = Modifier.weight(1f),
            )
            CvIconImage(CvIcons.ChevronDown, Modifier.size(CvIcon.md), if (enabled) CvColors.ink else CvColors.stepNext)
        }
    }
    if (open) CvOptionSheet(label, options, selected, { onSelect(it); open = false }, text, { open = false }, searchable)
}

@Composable
private fun <T> CvOptionSheet(title: String, options: List<T>, selected: T?, onSelect: (T) -> Unit, text: (T) -> String, onDismiss: () -> Unit, searchable: Boolean) {
    val search = rememberTextFieldState()
    val query = search.text.trim()
    val shown = options.filter { text(it).contains(query, ignoreCase = true) }
    CvSheet(title, onDismiss) {
        if (searchable) CvSearchField(search, "Search ${title.lowercase()}")
        if (shown.isEmpty()) Text("Nothing matches \"$query\".", style = CvType.body, color = CvColors.textMuted, modifier = Modifier.padding(CvSpacing.sm))
        // Not filling the sheet, so a short list gives a short sheet.
        LazyColumn(Modifier.weight(1f, fill = false)) {
            items(shown) { option ->
                Row(
                    Modifier.fillMaxWidth().clickable { onSelect(option) }.semantics { this.selected = option == selected }
                        .heightIn(min = CvSize.touch).padding(horizontal = CvSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text(option), style = CvType.field, color = CvColors.ink, modifier = Modifier.weight(1f))
                    if (option == selected) CvIconImage(CvIcons.Check, Modifier.size(CvIcon.md))
                }
            }
        }
    }
}

/** The six boxes of the one-time code. The digits come from [CvKeypad]. */
@Composable
fun CvCodeBoxes(code: String, modifier: Modifier = Modifier, error: Boolean = false) {
    Row(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "Code, ${code.length} of ${OneTimeCode.LENGTH} digits entered" },
        horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm),
    ) {
        repeat(OneTimeCode.LENGTH) { i ->
            Box(Modifier.weight(1f).fieldFrame(focused = i == code.length, error = error).height(CvSize.codeBox), contentAlignment = Alignment.Center) {
                Text(code.getOrNull(i)?.toString().orEmpty(), style = CvType.digit, color = CvColors.ink)
            }
        }
    }
}

/** The app's own number pad, as in the design, so the code never needs the phone's keyboard. */
@Composable
fun CvKeypad(onDigit: (Char) -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().background(CvColors.keypad).padding(CvSpacing.stack), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
        listOf("123", "456", "789", " 0<").forEach { keys ->
            Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
                keys.forEach { key ->
                    val slot = Modifier.weight(1f).heightIn(min = CvSize.key)
                    if (key == ' ') Box(slot) else Box(
                        slot.clip(CvRadius.pill).background(CvColors.surface)
                            .clickable(role = Role.Button) { if (key == '<') onDelete() else onDigit(key) }
                            .then(if (key == '<') Modifier.semantics { contentDescription = "Delete digit" } else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (key == '<') CvIconImage(CvIcons.Delete) else Text(key.toString(), style = CvType.digit.copy(fontWeight = CvType.label.fontWeight), color = CvColors.ink)
                    }
                }
            }
        }
    }
}
