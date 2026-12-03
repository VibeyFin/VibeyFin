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
import app.vibeyfin.ui.settings.LinkItem
import app.vibeyfin.ui.settings.SettingItem
import app.vibeyfin.ui.settings.SettingKey

private val SettingsIcons: Map<SettingKey, Int> = mapOf(
    SettingKey.Skipping to R.drawable.ic_settings_fast_forward,
    SettingKey.AudioSubtitles to R.drawable.ic_settings_subtitles,
    SettingKey.Quality to R.drawable.ic_settings_high_quality,
    SettingKey.Featured to R.drawable.ic_settings_auto_awesome,
    SettingKey.HomeRows to R.drawable.ic_settings_view_agenda,
    SettingKey.Tabs to R.drawable.ic_settings_tab,
    SettingKey.LibrarySearch to R.drawable.ic_settings_search,
    SettingKey.ItemPage to R.drawable.ic_settings_article,
    SettingKey.Theme to R.drawable.ic_settings_palette,
    SettingKey.Notifications to R.drawable.ic_settings_notifications,
    SettingKey.DownloadsPage to R.drawable.ic_settings_download,
    SettingKey.Seerr to R.drawable.ic_settings_move_to_inbox,
    SettingKey.ThisDevicePage to R.drawable.ic_settings_smartphone,
    SettingKey.AdvancedPage to R.drawable.ic_settings_tune,
    SettingKey.DevFlag to R.drawable.ic_settings_build,
    SettingKey.AutoplayPage to R.drawable.ic_settings_autoplay,
    SettingKey.BufferingPage to R.drawable.ic_settings_hourglass_empty,
    SettingKey.GesturesScreenPage to R.drawable.ic_settings_swipe,
    SettingKey.PictureControlsPage to R.drawable.ic_settings_aspect_ratio,
    SettingKey.PinPage to R.drawable.ic_settings_lock,
    SettingKey.SeekingPage to R.drawable.ic_settings_sync_alt,
    SettingKey.SpeedResumePage to R.drawable.ic_settings_speed,
    SettingKey.SubtitleStylePage to R.drawable.ic_settings_text_fields,
    SettingKey.AudioLanguage to R.drawable.ic_settings_volume_up,
    SettingKey.SubtitleLanguage to R.drawable.ic_settings_closed_caption,
    SettingKey.ChooseGenres to R.drawable.ic_settings_theater_comedy,
    SettingKey.OfferedSpeeds to R.drawable.ic_settings_format_list_bulleted,
    SettingKey.QuickConnect to R.drawable.ic_settings_key,
)

/** The Material Symbol in front of a row that opens a page (and the root's switches), the same rows iOS gives an SF Symbol; null for none. */
@DrawableRes
internal fun settingsIcon(key: SettingKey): Int? = SettingsIcons[key]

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

/** A row's icon: every row that opens a page has one, and on the root its switches too. */
@DrawableRes
internal fun rowIcon(item: SettingItem, root: Boolean): Int? = if (item is LinkItem || root) settingsIcon(item.key) else null

/** Where a row's text starts, for the divider under it: after its picture or icon and the gap, or at the row's own padding. */
internal fun rowTextStart(item: SettingItem, root: Boolean): Dp = VibeyFinTokens.Space.s4 + when {
    item.key == SettingKey.ProfileCard -> ProfileCardAvatar + VibeyFinTokens.Space.s4
    rowIcon(item, root) != null -> IconTileSize + VibeyFinTokens.Space.s4
    else -> 0.dp
}

internal val ProfileHeaderAvatar: Dp = 64.dp
