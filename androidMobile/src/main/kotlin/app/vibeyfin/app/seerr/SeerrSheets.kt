package app.vibeyfin.app.seerr

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import app.vibeyfin.R
import app.vibeyfin.app.components.Artwork
import app.vibeyfin.app.components.KeepAtListEnd
import app.vibeyfin.app.components.MenuHeader
import app.vibeyfin.app.components.Skeleton
import app.vibeyfin.app.components.Text
import app.vibeyfin.app.components.VibeyFinMenu
import app.vibeyfin.app.components.VibeyFinMenuItem
import app.vibeyfin.app.components.VibeyFinSheet
import app.vibeyfin.app.components.skeleton
import app.vibeyfin.app.components.unlessSkeleton
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.model.SeerrTitle
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.seerr.SeerrNotice
import app.vibeyfin.ui.seerr.SeerrPickerSeason
import app.vibeyfin.ui.seerr.SeerrSeasonPicker
import app.vibeyfin.ui.seerr.SeerrTitleUiState
import app.vibeyfin.ui.seerr.SeerrTitleViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/** The season picker a show's Request opens: 4K and quality when allowed, All missing seasons, a row for each season, and one action button. */
@Composable
fun SeerrSeasonPickerSheet(
    picker: SeerrSeasonPicker,
    sending: Boolean,
    onAllMissing: (Boolean) -> Unit,
    onSeason: (Int) -> Unit,
    onQuality: (Boolean) -> Unit,
    onProfile: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    VibeyFinSheet(onDismiss) { SeasonPickerContent(picker, sending, onAllMissing, onSeason, onQuality, onProfile, onConfirm) }
}

@Composable
private fun ColumnScope.SeasonPickerContent(
    picker: SeerrSeasonPicker,
    sending: Boolean,
    onAllMissing: (Boolean) -> Unit,
    onSeason: (Int) -> Unit,
    onQuality: (Boolean) -> Unit,
    onProfile: (Int) -> Unit,
    onConfirm: () -> Unit,
) {
    // No stretch at the ends, and scrolling past the end doesn't move the sheet (as the app's other sheets): no bounce at the bottom
    CompositionLocalProvider(LocalOverscrollFactory provides null) {
        Column(Modifier.navigationBarsPadding().padding(bottom = VibeyFinTokens.Space.s4).nestedScroll(remember { KeepAtListEnd }).verticalScroll(rememberScrollState())) {
            Column(Modifier.padding(horizontal = VibeyFinTokens.Space.s5, vertical = VibeyFinTokens.Space.s2)) {
                Text(picker.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
                Text(picker.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                picker.note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = VibeyFinTokens.Space.s2)) }
            }

            if (picker.offer4k) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = VibeyFinTokens.Space.s5, vertical = VibeyFinTokens.Space.s2)) {
                    listOf(false to Strings.seerrStandard, true to Strings.seerr4k).forEachIndexed { index, (is4k, label) ->
                        SegmentedButton(
                            selected = picker.is4k == is4k,
                            onClick = { onQuality(is4k) },
                            shape = SegmentedButtonDefaults.itemShape(index, 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = VibeyFinTokens.Colors.surface1,
                                activeContentColor = VibeyFinTokens.Colors.ink,
                                activeBorderColor = VibeyFinTokens.Colors.surface3,
                                inactiveContainerColor = VibeyFinTokens.Colors.surface3,
                                inactiveContentColor = VibeyFinTokens.Colors.inkMuted,
                                inactiveBorderColor = VibeyFinTokens.Colors.surface3,
                            ),
                        ) { Text(label) }
                    }
                }
            }

            // The quality to ask for, for whoever may choose it: the server's quality profiles, its default picked
            if (picker.qualitiesLoading || picker.qualities.isNotEmpty()) {
                QualityDropdown(picker, onProfile)
                HorizontalDivider(Modifier.padding(horizontal = VibeyFinTokens.Space.s5, vertical = VibeyFinTokens.Space.s2), color = MaterialTheme.colorScheme.outlineVariant)
            }

            if (picker.showsSeasons) {
                Row(
                    Modifier.fillMaxWidth().toggleable(value = picker.allMissing, role = Role.Switch, onValueChange = onAllMissing).padding(horizontal = VibeyFinTokens.Space.s5, vertical = VibeyFinTokens.Space.s3),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(Strings.seerrAllMissingSeasons, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                    Switch(
                        checked = picker.allMissing,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(checkedTrackColor = VibeyFinTokens.Colors.spark, checkedThumbColor = VibeyFinTokens.Colors.onSpark),
                    )
                }
                HorizontalDivider(Modifier.padding(horizontal = VibeyFinTokens.Space.s5), color = MaterialTheme.colorScheme.outlineVariant)

                SeasonRows(picker.seasons, onSeason)
            }

            Button(
                onClick = onConfirm,
                enabled = picker.canConfirm || sending,
                modifier = Modifier.fillMaxWidth().padding(horizontal = VibeyFinTokens.Space.s5, vertical = VibeyFinTokens.Space.s3).height(VibeyFinTokens.Size.buttonLarge),
            ) {
                if (sending) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    // A plus and what it will ask for ("Request 2 seasons")
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(picker.confirmLabel, maxLines = 1)
                }
            }
        }
    }
}

// One row per season: a checkbox at the start, the name with its episode count under it, and for a season that can't be asked for
// (available, requested, approved) a muted row with the checkbox off and its state's icon and word at the end.
@Composable
private fun SeasonRows(seasons: List<SeerrPickerSeason>, onSeason: (Int) -> Unit) {
    seasons.forEach { season ->
        Row(
            Modifier.fillMaxWidth().heightIn(min = ROW_HEIGHT)
                .toggleable(value = season.selected, enabled = !season.locked, role = Role.Checkbox, onValueChange = { onSeason(season.number) })
                .padding(horizontal = VibeyFinTokens.Space.s5)
                .semantics(mergeDescendants = true) { contentDescription = season.description },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s4),
        ) {
            Checkbox(
                checked = season.selected,
                onCheckedChange = null,
                enabled = !season.locked,
                colors = CheckboxDefaults.colors(
                    checkedColor = VibeyFinTokens.Colors.spark,
                    checkmarkColor = VibeyFinTokens.Colors.onSpark,
                    uncheckedColor = VibeyFinTokens.Colors.inkMuted,
                    disabledUncheckedColor = VibeyFinTokens.Colors.line,
                ),
            )
            Column(Modifier.weight(1f)) {
                Text(season.name, style = MaterialTheme.typography.bodyLarge, color = if (season.locked) VibeyFinTokens.Colors.inkMuted else MaterialTheme.colorScheme.onSurface)
                Text(season.episodes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            season.stateLabel?.takeIf { season.locked }?.let { label ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s1)) {
                    Icon(painterResource(stateIconOf(season.state)), contentDescription = null, tint = VibeyFinTokens.Colors.inkMuted, modifier = Modifier.size(14.dp))
                    Text(label, style = MaterialTheme.typography.bodySmall, color = VibeyFinTokens.Colors.inkMuted)
                }
            }
        }
    }
}

// The quality to ask for: M3's exposed dropdown, a read-only field with the chosen profile that opens a plain list of the server's
// profiles (no search) right under it, as wide as the field. The default is chosen to begin with.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QualityDropdown(picker: SeerrSeasonPicker, onProfile: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val chosen = picker.qualities.firstOrNull { it.selected }

    ExposedDropdownMenuBox(
        expanded = open,
        onExpandedChange = { if (!picker.qualitiesLoading) open = it },
        modifier = Modifier.padding(horizontal = VibeyFinTokens.Space.s5, vertical = VibeyFinTokens.Space.s2),
    ) {
        OutlinedTextField(
            value = if (picker.qualitiesLoading) "" else chosen?.name.orEmpty(),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            enabled = !picker.qualitiesLoading,
            label = { Text(Strings.seerrQuality) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = VibeyFinTokens.Colors.surface2,
        ) {
            picker.qualities.forEach { quality ->
                VibeyFinMenuItem(quality.name, icon = null, selected = quality.selected) {
                    open = false
                    onProfile(quality.id)
                }
            }
        }
    }
}

/**
 * The menu a long press on a Seerr poster opens. It has a ViewModel of its own for as long as it is open. A request ends it: the
 * message about it goes to [onNotice], which the screen under it shows. A show's Request swaps the menu for its season picker.
 */
@Composable
fun SeerrMenuSheet(title: SeerrTitle, onDetails: () -> Unit, onTrailer: (String) -> Unit, onNotice: (SeerrNotice) -> Unit, onDismiss: () -> Unit) {
    val owner = remember(title) {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }

    DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }

    val viewModel: SeerrTitleViewModel = koinViewModel(viewModelStoreOwner = owner, key = "seerr-menu", parameters = { parametersOf(title.type, title.tmdbId) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect

        viewModel.onNoticeShown()
        onNotice(notice)
        onDismiss()
    }

    VibeyFinSheet(onDismiss) {
        val picker = state.picker

        if (picker != null) {
            SeasonPickerContent(picker, state.sending, viewModel::onPickerAllMissing, viewModel::onPickerSeason, viewModel::onPickerQuality, viewModel::onPickerProfile, viewModel::onPickerConfirm)
        } else {
            MenuContent(title, state, viewModel, onDetails, onTrailer)
        }
    }
}

@Composable
private fun MenuContent(title: SeerrTitle, state: SeerrTitleUiState, viewModel: SeerrTitleViewModel, onDetails: () -> Unit, onTrailer: (String) -> Unit) {
    Column(Modifier.navigationBarsPadding().padding(bottom = VibeyFinTokens.Space.s4)) {
        MenuHeader(
            title = title.title,
            subtitle = state.menuSubtitle.ifEmpty { Strings.seerrMenuSubtitle(Strings.seerrTitleMeta(title.year, title.type), title.state) },
            imageUrl = title.posterUrl,
        )
        HorizontalDivider(Modifier.padding(horizontal = VibeyFinTokens.Space.s4), color = MaterialTheme.colorScheme.outlineVariant)

        if (state.loading) {
            // Every row comes at once, so none appears late under a finger
            Skeleton {
                Column {
                    MenuRow(Strings.seerrRequest, Icons.Filled.Add, onClick = {})
                    MenuRow(Strings.details, Icons.Filled.Info, onClick = {})
                    MenuRow(Strings.trailer, null, onClick = {}, resource = R.drawable.ic_trailer)
                }
            }
            return@Column
        }

        // Someone asked for it: where it stands is a row of its own, not a button
        state.menuStatus?.let { status ->
            Row(Modifier.fillMaxWidth().heightIn(min = ROW_HEIGHT).padding(horizontal = VibeyFinTokens.Space.s4), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s4)) {
                Icon(painterResource(stateIconOf(state.state)), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Column {
                    Text(status, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    state.menuStatusDetail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }

        if (state.canRequest) {
            MenuRow(state.primary?.label ?: Strings.seerrRequest, Icons.Filled.Add, viewModel::onRequest)
            if (state.offer4k) MenuRow(Strings.seerrRequest4k, Icons.Filled.Add, viewModel::onRequest4k)
        }
        MenuRow(Strings.details, Icons.Filled.Info, onDetails)
        state.trailerUrl?.let { url -> MenuRow(Strings.trailer, null, { onTrailer(url) }, R.drawable.ic_trailer) }
        if (state.cancelRequestId != null) MenuRow(Strings.seerrCancelRequest, Icons.Filled.Close, viewModel::onCancelRequest)
    }
}

@Composable
private fun MenuRow(label: String, icon: ImageVector?, onClick: () -> Unit, resource: Int? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = ROW_HEIGHT).unlessSkeleton { clickable(role = Role.Button, onClick = onClick) }.padding(horizontal = VibeyFinTokens.Space.s4),
        horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = MaterialTheme.colorScheme.onSurfaceVariant

        icon?.let { Icon(it, contentDescription = null, tint = tint, modifier = Modifier.skeleton(CircleShape)) }
        resource?.let { Icon(painterResource(it), contentDescription = null, tint = tint, modifier = Modifier.skeleton(CircleShape)) }
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

private val ROW_HEIGHT = 56.dp
