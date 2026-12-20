package app.vibeyfin.tv.addserver

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.DiscoveredServer
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.TvRow
import app.vibeyfin.tv.components.TvTextField
import app.vibeyfin.tv.components.tvSafeArea
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.addserver.AddServerStep
import app.vibeyfin.ui.addserver.AddServerUiState
import app.vibeyfin.ui.addserver.AddServerViewModel
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.servers.ServerRow
import app.vibeyfin.ui.servers.ServersUiState
import app.vibeyfin.ui.servers.ServersViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

private val ColumnWidth = 440.dp

private enum class FirstFocus { SavedServer, FoundServer, Address }

@Composable
internal fun TvAddServerRoute(
    onOpenServer: (serverId: String) -> Unit,
    serversViewModel: ServersViewModel = koinViewModel(),
    addServerViewModel: AddServerViewModel = koinViewModel(parameters = { parametersOf(null, true) }),
) {
    val servers: ServersUiState by serversViewModel.uiState.collectAsStateWithLifecycle()
    val addServer: AddServerUiState by addServerViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(addServer.savedServerId) { addServer.savedServerId?.let(onOpenServer) }

    TvAddServerScreen(
        servers = servers,
        addServer = addServer,
        onOpenSaved = { row -> onOpenServer(row.server.id) },
        onOpenFound = { found ->
            addServerViewModel.onAddressChange(found.address)
            addServerViewModel.onConnect()
        },
        onAddressChange = addServerViewModel::onAddressChange,
        onConnect = addServerViewModel::onConnect,
    )
}

@Composable
private fun TvAddServerScreen(
    servers: ServersUiState,
    addServer: AddServerUiState,
    onOpenSaved: (ServerRow) -> Unit,
    onOpenFound: (DiscoveredServer) -> Unit,
    onAddressChange: (String) -> Unit,
    onConnect: () -> Unit,
) {
    val step: AddServerStep = addServer.step
    val busy: Boolean = step is AddServerStep.Checking || addServer.saving || addServer.savedServerId != null
    val firstFocus: FirstFocus = when {
        servers.servers.isNotEmpty() -> FirstFocus.SavedServer
        servers.discovered.isNotEmpty() -> FirstFocus.FoundServer
        else -> FirstFocus.Address
    }
    val initialFocus: FocusRequester = remember { FocusRequester() }

    LaunchedEffect(firstFocus) { if (addServer.address.isEmpty()) initialFocus.requestFocus() }

    Box(Modifier.fillMaxSize().tvSafeArea(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.width(ColumnWidth).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(Strings.addServer, style = TvType.title, color = VibeyFinTokens.Colors.ink)

            servers.servers.forEachIndexed { index, row ->
                TvRow(
                    title = row.server.name,
                    subtitle = row.server.addresses.firstOrNull(),
                    onClick = { onOpenSaved(row) },
                    modifier = if (index == 0 && firstFocus == FirstFocus.SavedServer) Modifier.focusRequester(initialFocus) else Modifier,
                )
            }

            FoundServers(servers, firstFocus, initialFocus, enabled = !busy, onOpenFound = onOpenFound)

            TvTextField(
                label = Strings.serverAddress,
                value = addServer.address,
                onValueChange = onAddressChange,
                onDone = onConnect,
                marked = step is AddServerStep.Failed,
                modifier = if (firstFocus == FirstFocus.Address) Modifier.focusRequester(initialFocus) else Modifier,
            )
            Text(
                text = (step as? AddServerStep.Failed)?.message ?: Strings.serverAddressHelp,
                style = TvType.meta,
                color = if (step is AddServerStep.Failed) VibeyFinTokens.Colors.danger else VibeyFinTokens.Colors.inkMuted,
                textAlign = TextAlign.Start,
            )
            TvButton(
                label = if (busy) Strings.connecting else Strings.addServer,
                onClick = onConnect,
                primary = true,
                busy = busy,
                enabled = addServer.canConnect,
            )
        }
    }
}

@Composable
private fun FoundServers(
    servers: ServersUiState,
    firstFocus: FirstFocus,
    initialFocus: FocusRequester,
    enabled: Boolean,
    onOpenFound: (DiscoveredServer) -> Unit,
) {
    if (!servers.canSearch) return

    when {
        servers.discovered.isNotEmpty() -> {
            Text(Strings.onYourNetwork, style = TvType.meta, color = VibeyFinTokens.Colors.inkMuted)
            servers.discovered.forEachIndexed { index, found ->
                TvRow(
                    title = found.name,
                    subtitle = found.address,
                    onClick = { if (enabled) onOpenFound(found) },
                    modifier = if (index == 0 && firstFocus == FirstFocus.FoundServer) Modifier.focusRequester(initialFocus) else Modifier,
                )
            }
        }

        servers.searching -> Text(Strings.lookingForServers, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted)

        servers.servers.isEmpty() -> Text(Strings.noServersFoundHelp, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted, textAlign = TextAlign.Center)
    }
}
