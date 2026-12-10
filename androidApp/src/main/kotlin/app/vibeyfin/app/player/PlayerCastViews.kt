package app.vibeyfin.app.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.vibeyfin.R
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.ui.common.Strings
import coil3.compose.AsyncImage

private val BACKDROP_BLUR = 24.dp
private val CAST_ROW_HEIGHT = 56.dp
private val PILL_MAX_WIDTH = 320.dp

/** What the screen shows while the picture is on the TV: the item's artwork, blurred and dimmed on the scrim. */
@Composable
internal fun CastBackdrop(artworkUrl: String?, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(VibeyFinTokens.Colors.surface2)) {
        if (artworkUrl != null) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(BACKDROP_BLUR),
            )
        }

        Box(Modifier.fillMaxSize().background(VibeyFinTokens.Colors.scrim))
    }
}

/** The status over the transport while casting; a status, not a button: the Cast button is the way to switch or stop. */
@Composable
internal fun CastingPill(device: String, modifier: Modifier = Modifier) {
    val text: String = Strings.castingTo(device)

    Row(
        modifier = modifier
            .widthIn(max = PILL_MAX_WIDTH)
            .background(VibeyFinTokens.Colors.scrimStrong, CircleShape)
            .padding(horizontal = VibeyFinTokens.Space.s4, vertical = VibeyFinTokens.Space.s2)
            .clearAndSetSemantics { contentDescription = text },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2),
    ) {
        Icon(painterResource(R.drawable.ic_cast), contentDescription = null, tint = VibeyFinTokens.Colors.ink, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = VibeyFinTokens.Colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The devices to cast to, a check on the connected one, and "Stop casting" while there is one. */
@Composable
internal fun CastDialog(devices: List<CastDevice>, connected: Boolean, onSelect: (CastDevice) -> Unit, onStop: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VibeyFinTokens.Colors.surface2,
        title = { Text(Strings.castTo) },
        text = {
            Column {
                devices.forEach { device -> CastDeviceRow(device) { onSelect(device) } }
            }
        },
        confirmButton = {
            if (connected) FilledTonalButton(onClick = onStop) { Text(Strings.stopCasting) }
        },
    )
}

@Composable
private fun CastDeviceRow(device: CastDevice, onClick: () -> Unit) {
    val state: String? = when (device.state) {
        CastDeviceState.Connected -> Strings.castConnected
        CastDeviceState.Connecting -> Strings.castConnecting
        CastDeviceState.Available -> null
    }
    val detail: String? = Strings.metaLine(device.description, state)
    val connected: Boolean = device.state == CastDeviceState.Connected

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = CAST_ROW_HEIGHT)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected = connected },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s4),
    ) {
        Icon(painterResource(R.drawable.ic_cast), contentDescription = null, tint = VibeyFinTokens.Colors.inkMuted)
        Column(Modifier.weight(1f)) {
            Text(device.name, style = MaterialTheme.typography.bodyLarge, color = VibeyFinTokens.Colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = VibeyFinTokens.Colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (connected) Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = VibeyFinTokens.Colors.ink)
    }
}

/** The Cast button in the top bar: shown only while a device is found, drawn pressed while a session is up. */
class CastButton(val connected: Boolean, val onClick: () -> Unit)
