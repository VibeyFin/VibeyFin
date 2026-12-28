package app.vibeyfin.tv.whoswatching

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.TvTextField
import app.vibeyfin.tv.components.tvSafeArea
import app.vibeyfin.tv.home.requestFocusWhenReady
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.whoswatching.SignInSheet
import app.vibeyfin.ui.whoswatching.WhoIsWatchingUiState

private val FormWidth = 440.dp

/** Password for a profile, or username and password for Other user. Back returns to the profiles. */
@Composable
internal fun TvPasswordScreen(
    sheet: SignInSheet,
    state: WhoIsWatchingUiState,
    onSubmitPassword: (String) -> Unit,
    onSubmitOtherUser: (String, String) -> Unit,
    onQuickConnect: () -> Unit,
) {
    val profile = (sheet as? SignInSheet.Password)?.profile
    var username: String by rememberSaveable(sheet) { mutableStateOf("") }
    var password: String by rememberSaveable(sheet) { mutableStateOf("") }
    val firstField: FocusRequester = remember { FocusRequester() }
    val canSubmit: Boolean = !state.signingIn && (profile != null || username.isNotBlank())
    val submit: () -> Unit = {
        if (canSubmit) {
            if (profile != null) onSubmitPassword(password) else onSubmitOtherUser(username, password)
        }
    }

    LaunchedEffect(sheet) { firstField.requestFocusWhenReady() }

    Column(
        modifier = Modifier.fillMaxSize().tvSafeArea(),
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(profile?.let { Strings.signInAs(it.name) } ?: Strings.signInAsAnotherUser, style = TvType.title, color = VibeyFinTokens.Colors.ink)
        state.sheetNotice?.let { Text(it, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted, textAlign = TextAlign.Center) }

        Column(Modifier.width(FormWidth), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3)) {
            if (profile == null) {
                TvTextField(Strings.username, username, { username = it }, marked = state.error != null, modifier = Modifier.focusRequester(firstField))
            }
            TvTextField(
                label = Strings.password,
                value = password,
                onValueChange = { password = it },
                password = true,
                marked = state.error != null,
                onDone = submit,
                modifier = if (profile != null) Modifier.focusRequester(firstField) else Modifier,
            )
            state.error?.let { Text(it, style = TvType.meta, color = VibeyFinTokens.Colors.danger) }
        }

        TvButton(
            label = if (state.signingIn) Strings.signingIn else Strings.signIn,
            onClick = submit,
            primary = true,
            busy = state.signingIn,
            enabled = canSubmit,
        )
        if (state.quickConnectAvailable) TvButton(Strings.useQuickConnectInstead, onQuickConnect)
        Text(Strings.passwordNotKept, style = TvType.meta, color = VibeyFinTokens.Colors.inkMuted)
    }
}
