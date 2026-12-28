package app.vibeyfin.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vibeyfin.app.components.BusyButton
import app.vibeyfin.app.components.SheetColumn
import app.vibeyfin.app.components.VibeyFinSheet
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.quickconnect.ApproveQuickConnectUiState
import app.vibeyfin.ui.quickconnect.ApproveQuickConnectViewModel
import org.koin.androidx.compose.koinViewModel

private const val CODE_GROUP_LENGTH: Int = 3

@Composable
fun QuickConnectConfirmSheet(code: String, onDismiss: () -> Unit) {
    val viewModel: ApproveQuickConnectViewModel = koinViewModel(key = "quick-connect-link-$code")
    val state: ApproveQuickConnectUiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(code) { viewModel.onCodeChange(code) }

    VibeyFinSheet(onDismiss) {
        SheetColumn(onCancel = if (state.done == null) onDismiss else null) {
            Text(Strings.quickConnectConfirmTitle, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = Strings.quickConnectConfirmLead(spacedCode(code), state.profileName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
            state.done?.let { Done(it) }
            if (state.done == null) {
                BusyButton(
                    label = Strings.quickConnectApprove,
                    onClick = viewModel::onApprove,
                    busy = state.approving,
                    busyLabel = Strings.quickConnectApproving,
                    enabled = state.canApprove,
                )
            } else {
                BusyButton(label = Strings.done, onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun Done(text: String) {
    Row(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun spacedCode(code: String): String = "${code.take(CODE_GROUP_LENGTH)} ${code.drop(CODE_GROUP_LENGTH)}"
