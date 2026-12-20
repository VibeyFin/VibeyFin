package app.vibeyfin.tv.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.TvRow
import app.vibeyfin.tv.components.TvSidePanel
import app.vibeyfin.tv.components.tvSafeArea
import app.vibeyfin.tv.start.TvLockup
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.home.HomeExit
import app.vibeyfin.ui.home.HomeUiState
import app.vibeyfin.ui.home.HomeViewModel
import org.koin.androidx.compose.koinViewModel

private enum class HomeLayer { None, Menu, ConfirmSignOut }

@Composable
internal fun TvHomeRoute(onExit: (HomeExit) -> Unit, viewModel: HomeViewModel = koinViewModel()) {
    val state: HomeUiState by viewModel.uiState.collectAsStateWithLifecycle()
    var layer: HomeLayer by rememberSaveable { mutableStateOf(HomeLayer.None) }

    LaunchedEffect(state.exit) { state.exit?.let(onExit) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onForeground() }

    TvHomeScreen(
        state = state,
        layer = layer,
        onLayer = { layer = it },
        onSwitchProfile = viewModel::onSwitchProfile,
        onSwitchServer = viewModel::onSwitchServer,
        onSignOut = viewModel::onSignOut,
    )
}

@Composable
private fun TvHomeScreen(
    state: HomeUiState,
    layer: HomeLayer,
    onLayer: (HomeLayer) -> Unit,
    onSwitchProfile: () -> Unit,
    onSwitchServer: () -> Unit,
    onSignOut: () -> Unit,
) {
    val profileButton: FocusRequester = remember { FocusRequester() }

    LaunchedEffect(layer) { if (layer == HomeLayer.None) profileButton.requestFocus() }

    Box(Modifier.fillMaxSize()) {
        TvLockup(Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().tvSafeArea(), contentAlignment = Alignment.TopEnd) {
            TvButton(
                label = state.userName.orEmpty(),
                onClick = { onLayer(HomeLayer.Menu) },
                enabled = layer == HomeLayer.None,
                modifier = Modifier.focusRequester(profileButton),
            )
        }

        when (layer) {
            HomeLayer.None -> Unit
            HomeLayer.Menu -> ProfileMenu(state, onClose = { onLayer(HomeLayer.None) }, onSwitchProfile, onSwitchServer, onSignOut = { onLayer(HomeLayer.ConfirmSignOut) })
            HomeLayer.ConfirmSignOut -> ConfirmSignOut(onConfirm = onSignOut, onCancel = { onLayer(HomeLayer.None) }, onBack = { onLayer(HomeLayer.Menu) })
        }
    }
}

@Composable
private fun ProfileMenu(state: HomeUiState, onClose: () -> Unit, onSwitchProfile: () -> Unit, onSwitchServer: () -> Unit, onSignOut: () -> Unit) {
    val first: FocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { first.requestFocus() }

    TvSidePanel(title = state.userName.orEmpty(), onDismiss = onClose) {
        TvRow(Strings.switchProfile, onSwitchProfile, Modifier.focusRequester(first))
        TvRow(Strings.switchServer, onSwitchServer)
        if (!state.kidsProfile) TvRow(Strings.signOut, onSignOut)
    }
}

@Composable
private fun ConfirmSignOut(onConfirm: () -> Unit, onCancel: () -> Unit, onBack: () -> Unit) {
    val confirm: FocusRequester = remember { FocusRequester() }

    BackHandler(onBack = onBack)
    LaunchedEffect(Unit) { confirm.requestFocus() }

    Column(
        modifier = Modifier.fillMaxSize().background(VibeyFinTokens.Colors.bg).tvSafeArea(),
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(Strings.signOutConfirmTitle, style = TvType.title, color = VibeyFinTokens.Colors.ink)
        Text(Strings.signOutConfirmMessage, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted, textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3)) {
            TvButton(Strings.signOut, onConfirm, primary = true, modifier = Modifier.focusRequester(confirm))
            TvButton(Strings.cancel, onCancel)
        }
    }
}
