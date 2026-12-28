package app.vibeyfin.tv.whoswatching

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.model.Profile
import app.vibeyfin.domain.model.ProfileRef
import app.vibeyfin.tv.R
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.TvSideMargin
import app.vibeyfin.tv.components.TvVerticalMargin
import app.vibeyfin.tv.home.requestFocusWhenReady
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.AvatarTint
import app.vibeyfin.ui.common.Placeholders
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.whoswatching.SignInSheet
import app.vibeyfin.ui.whoswatching.WhoIsWatchingUiState
import app.vibeyfin.ui.whoswatching.WhoIsWatchingViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

private const val FOCUS_ATTEMPTS: Int = 20
private const val QUICK_CONNECT_KEY: String = "quick-connect"
private const val OTHER_USER_KEY: String = "other-user"
private const val SKELETON_TILES = 4
private const val TILE_LABEL_LINES = 2
private const val DIMMED_ALPHA = 0.38f
private const val FOCUSED_SCALE = 1.06f
private val TileSize = 112.dp
private val TileShape: RoundedCornerShape = RoundedCornerShape(VibeyFinTokens.Radius.m3Md)

@Composable
internal fun TvWhoIsWatchingRoute(
    serverId: String,
    pinFor: ProfileRef?,
    onSwitchServer: () -> Unit,
    onSignedIn: () -> Unit,
    viewModel: WhoIsWatchingViewModel = koinViewModel(parameters = { parametersOf(serverId, pinFor) }),
) {
    val state: WhoIsWatchingUiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sheet: SignInSheet? = state.sheet
    var rememberedTile: String? by rememberSaveable { mutableStateOf(null) }

    LaunchedEffect(state.signedIn) { if (state.signedIn) onSignedIn() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onAppResumed() }

    BackHandler(enabled = state.pinPrompt != null) { viewModel.onDismissPin() }
    BackHandler(enabled = sheet != null) { viewModel.onDismissSheet() }

    when (sheet) {
        is SignInSheet.QuickConnect -> TvQuickConnectScreen(sheet, serverName = state.serverName, onNewCode = viewModel::onQuickConnectTapped, onUsePassword = viewModel::onOtherUserTapped)

        is SignInSheet.Password, SignInSheet.OtherUser -> TvPasswordScreen(
            sheet = sheet,
            state = state,
            onSubmitPassword = viewModel::onSubmitPassword,
            onSubmitOtherUser = viewModel::onSubmitOtherUser,
            onQuickConnect = viewModel::onQuickConnectTapped,
        )

        null -> TvProfilesScreen(
            state = state,
            rememberedTile = rememberedTile,
            onTileFocused = { rememberedTile = it },
            onProfile = viewModel::onProfileTapped,
            onQuickConnect = viewModel::onQuickConnectTapped,
            onOtherUser = viewModel::onOtherUserTapped,
            onSwitchServer = onSwitchServer,
            onRetry = viewModel::refresh,
        )
    }
}

@Composable
private fun TvProfilesScreen(
    state: WhoIsWatchingUiState,
    rememberedTile: String?,
    onTileFocused: (String) -> Unit,
    onProfile: (Profile) -> Unit,
    onQuickConnect: () -> Unit,
    onOtherUser: () -> Unit,
    onSwitchServer: () -> Unit,
    onRetry: () -> Unit,
) {
    val tileRequesters: MutableMap<String, FocusRequester> = remember { mutableMapOf() }
    val retry: FocusRequester = remember { FocusRequester() }
    val unreachable: Boolean = !state.serverReachable && !state.loading
    val tileCount: Int = if (state.loading) SKELETON_TILES else state.profiles.size

    fun tileModifier(key: String): Modifier = Modifier
        .focusRequester(tileRequesters.getOrPut(key) { FocusRequester() })
        .onFocusChanged { if (it.hasFocus) onTileFocused(key) }

    LaunchedEffect(state.loading, tileCount, unreachable) {
        if (unreachable) {
            retry.requestFocusWhenReady()
        } else if (!state.loading && state.profiles.isNotEmpty()) {
            val firstProfileKey: String = state.profiles.first().userId

            repeat(FOCUS_ATTEMPTS) { attempt ->
                val key: String = if (attempt < FOCUS_ATTEMPTS / 2) rememberedTile ?: firstProfileKey else firstProfileKey
                val focused: Boolean = runCatching { tileRequesters[key]?.requestFocus() }.getOrNull() == true

                if (focused) return@LaunchedEffect

                withFrameNanos {}
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(vertical = TvVerticalMargin),
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (unreachable) {
            Unreachable(state, onRetry, onSwitchServer, retry)
        } else {
            state.serverName?.let { Text(it, style = TvType.meta, color = VibeyFinTokens.Colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            Text(Strings.whoIsWatching, style = TvType.title, color = VibeyFinTokens.Colors.ink)
            state.notice?.let { Text(it, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted, textAlign = TextAlign.Center) }
            state.error?.let { Text(it, style = TvType.body, color = VibeyFinTokens.Colors.danger, textAlign = TextAlign.Center) }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s5, Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = TvSideMargin, vertical = VibeyFinTokens.Space.s5),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.loading) {
                    items(SKELETON_TILES) { PlaceholderTile() }
                } else {
                    items(state.profiles, key = { it.userId }) { profile ->
                        val opening: Boolean = state.openingUserId == profile.userId

                        ProfileTile(
                            profile = profile,
                            opening = opening,
                            dimmed = state.busy && !opening,
                            enabled = !state.busy,
                            onClick = { onProfile(profile) },
                            modifier = tileModifier(profile.userId),
                        )
                    }
                    if (state.quickConnectAvailable) {
                        item(key = QUICK_CONNECT_KEY) {
                            ActionTile(Strings.quickConnect, ImageVector.vectorResource(R.drawable.ic_devices), !state.busy, onQuickConnect, tileModifier(QUICK_CONNECT_KEY))
                        }
                    }
                    item(key = OTHER_USER_KEY) { ActionTile(Strings.otherUser, Icons.Filled.Person, !state.busy, onOtherUser, tileModifier(OTHER_USER_KEY)) }
                }
            }

            TvButton(Strings.switchServer, onSwitchServer)
        }
    }
}

@Composable
private fun Unreachable(state: WhoIsWatchingUiState, onRetry: () -> Unit, onSwitchServer: () -> Unit, retry: FocusRequester) {
    val help: String = listOfNotNull(state.triedAddresses.takeIf { it.isNotEmpty() }?.let(Strings::triedAddresses), Strings.cantReachServerHelp).joinToString(" ")

    Text(Strings.cantReachServer(state.serverName.orEmpty()), style = TvType.title, color = VibeyFinTokens.Colors.ink, textAlign = TextAlign.Center)
    Text(help, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted, textAlign = TextAlign.Center, modifier = Modifier.width(520.dp))
    Row(Modifier.padding(top = VibeyFinTokens.Space.s4), horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3)) {
        TvButton(Strings.tryAgain, onRetry, modifier = Modifier.focusRequester(retry), primary = true)
        TvButton(Strings.switchServer, onSwitchServer)
    }
}

@Composable
private fun TileSurface(onClick: () -> Unit, enabled: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(TileSize),
        shape = ClickableSurfaceDefaults.shape(TileShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = VibeyFinTokens.Colors.surface3,
            focusedContainerColor = VibeyFinTokens.Colors.surface3,
            pressedContainerColor = VibeyFinTokens.Colors.surface3,
            disabledContainerColor = VibeyFinTokens.Colors.surface3,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = FOCUSED_SCALE),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(2.dp, VibeyFinTokens.Colors.focus), inset = 2.dp, shape = TileShape)),
    ) { content() }
}

@Composable
private fun ProfileTile(profile: Profile, opening: Boolean, dimmed: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier = Modifier.width(TileSize),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2),
    ) {
        TileSurface(onClick, enabled, modifier.alphaIf(dimmed)) {
            Box(Modifier.fillMaxSize().background(VibeyFinTokens.Colors.avatars[AvatarTint.of(profile.name)]), contentAlignment = Alignment.Center) {
                Text(profile.name.take(1).uppercase(), style = TvType.title, color = VibeyFinTokens.Colors.ink)
                if (profile.locked || profile.pinRequiredToOpen) LockBadge()
                if (opening) {
                    Box(Modifier.fillMaxSize().background(VibeyFinTokens.Colors.scrim), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp, color = VibeyFinTokens.Colors.ink)
                    }
                }
            }
        }
        Text(profile.name, style = TvType.heading, color = VibeyFinTokens.Colors.ink, textAlign = TextAlign.Center, maxLines = TILE_LABEL_LINES, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ActionTile(label: String, icon: ImageVector, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier = Modifier.width(TileSize),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2),
    ) {
        TileSurface(onClick, enabled, modifier.alphaIf(!enabled)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = VibeyFinTokens.Colors.inkMuted, modifier = Modifier.size(TileSize * 0.4f))
            }
        }
        Text(label, style = TvType.heading, color = VibeyFinTokens.Colors.ink, textAlign = TextAlign.Center, maxLines = TILE_LABEL_LINES, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlaceholderTile() {
    val name: String = Placeholders.profile.name

    Column(
        modifier = Modifier.width(TileSize),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2),
    ) {
        Box(Modifier.size(TileSize).background(VibeyFinTokens.Colors.surface2, TileShape))
        Text(name, style = TvType.heading, color = VibeyFinTokens.Colors.surface2, maxLines = 1, modifier = Modifier.background(VibeyFinTokens.Colors.surface2, RoundedCornerShape(4.dp)))
    }
}

@Composable
private fun BoxScope.LockBadge() {
    Box(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(6.dp)
            .size(24.dp)
            .background(VibeyFinTokens.Colors.scrim, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.Lock, contentDescription = null, tint = VibeyFinTokens.Colors.ink, modifier = Modifier.size(14.dp))
    }
}

private fun Modifier.alphaIf(dimmed: Boolean): Modifier = if (dimmed) alpha(DIMMED_ALPHA) else this
