package app.vibeyfin.app.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.vibeyfin.R
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.ui.common.AvatarTint
import app.vibeyfin.ui.settings.SettingKey

/** The Material Symbol in front of a row on the Settings root, the same rows iOS gives an SF Symbol; null for a row with none. */
@DrawableRes
internal fun settingsIcon(key: SettingKey): Int? = when (key) {
    SettingKey.Skipping -> R.drawable.ic_settings_fast_forward
    SettingKey.AudioSubtitles -> R.drawable.ic_settings_subtitles
    SettingKey.Quality -> R.drawable.ic_settings_high_quality
    SettingKey.Featured -> R.drawable.ic_settings_auto_awesome
    SettingKey.HomeRows -> R.drawable.ic_settings_view_agenda
    SettingKey.Tabs -> R.drawable.ic_settings_tab
    SettingKey.LibrarySearch -> R.drawable.ic_settings_search
    SettingKey.ItemPage -> R.drawable.ic_settings_article
    SettingKey.Theme -> R.drawable.ic_settings_palette
    SettingKey.Notifications -> R.drawable.ic_settings_notifications
    SettingKey.DownloadsPage -> R.drawable.ic_settings_download
    SettingKey.Seerr -> R.drawable.ic_settings_move_to_inbox
    SettingKey.ThisDevicePage -> R.drawable.ic_settings_smartphone
    SettingKey.AdvancedPage -> R.drawable.ic_settings_tune
    SettingKey.DevFlag -> R.drawable.ic_settings_build
    else -> null
}

private val IconTileSize: Dp = 32.dp
private val IconSize: Dp = 20.dp

/** A root row's icon on a round `surface-3` background, the same size and colour on every row. */
@Composable
internal fun SettingsIconTile(@DrawableRes icon: Int) {
    Box(Modifier.size(IconTileSize).clip(CircleShape).background(VibeyFinTokens.Colors.surface3), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = null, tint = VibeyFinTokens.Colors.ink, modifier = Modifier.size(IconSize))
    }
}

/** The profile's picture: its initial on the profile's own colour, a rounded square like its tile in "Who's watching?". */
@Composable
internal fun ProfileAvatar(name: String, size: Dp) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(VibeyFinTokens.Radius.m3Md)).background(VibeyFinTokens.Colors.avatars[AvatarTint.of(name)]),
        contentAlignment = Alignment.Center,
    ) {
        Text(name.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall, color = VibeyFinTokens.Colors.ink)
    }
}

/** The card at the top of the Settings root: the profile's picture, its name and what the row opens. */
@Composable
internal fun ProfileCardText(name: String, caption: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s1 / 2)) {
        Text(name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(caption, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal val ProfileCardAvatar: Dp = 56.dp

/** Where a row's text starts, for the divider under it: after its picture or icon and the gap, or at the row's own padding. */
internal fun rowTextStart(key: SettingKey, withIcon: Boolean): Dp = VibeyFinTokens.Space.s4 + when {
    key == SettingKey.ProfileCard -> ProfileCardAvatar + VibeyFinTokens.Space.s4
    withIcon && settingsIcon(key) != null -> IconTileSize + VibeyFinTokens.Space.s4
    else -> 0.dp
}

internal val ProfileHeaderAvatar: Dp = 64.dp
