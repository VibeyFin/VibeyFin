package app.vibeyfin.tv.home

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.TvRow
import app.vibeyfin.tv.components.TvSidePanel
import app.vibeyfin.tv.components.TvTextField
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.PinPrompt
import app.vibeyfin.ui.common.Strings

/** The PIN a profile asks for before switching away, drawn as a side panel; "Forgot PIN?" asks for the Jellyfin password instead. */
@Composable
internal fun TvPinPanel(
    prompt: PinPrompt,
    onSubmitPin: (String) -> Unit,
    onSubmitPassword: (String) -> Unit,
    onForgot: () -> Unit,
    onDismiss: () -> Unit,
) {
    var entry: String by remember(prompt.forgot, prompt.confirming) { mutableStateOf("") }
    val field: FocusRequester = remember { FocusRequester() }
    val submit: () -> Unit = { if (prompt.forgot) onSubmitPassword(entry) else onSubmitPin(entry) }

    LaunchedEffect(prompt.forgot, prompt.confirming) { field.requestFocusWhenReady() }

    TvSidePanel(title = Strings.pinTitle, onDismiss = onDismiss) {
        Text(prompt.message, style = TvType.body, color = VibeyFinTokens.Colors.ink)
        TvTextField(
            label = if (prompt.forgot) Strings.password else Strings.pinTitle,
            value = entry,
            onValueChange = { entry = it },
            password = true,
            marked = prompt.error != null,
            onDone = submit,
            modifier = Modifier.focusRequester(field),
        )
        prompt.error?.let { Text(it, style = TvType.meta, color = VibeyFinTokens.Colors.danger) }
        TvButton(Strings.done, submit, primary = true, busy = prompt.checking)
        if (!prompt.forgot) TvRow(Strings.pinForgot, onForgot, Modifier.fillMaxWidth())
    }
}
