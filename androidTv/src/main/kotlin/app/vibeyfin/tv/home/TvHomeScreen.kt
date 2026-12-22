package app.vibeyfin.tv.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.HomeFilter
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.tv.components.TvBackdrop
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.TvCardStyle
import app.vibeyfin.tv.components.TvRow
import app.vibeyfin.tv.components.TvSideMargin
import app.vibeyfin.tv.components.TvSidePanel
import app.vibeyfin.tv.components.tvSafeArea
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.home.CategoryButton
import app.vibeyfin.ui.home.CategoryKind
import app.vibeyfin.ui.home.FilterSheet
import app.vibeyfin.ui.home.FocusedBackdrop
import app.vibeyfin.ui.home.FocusedHeadline
import app.vibeyfin.ui.home.HomeExit
import app.vibeyfin.ui.home.HomeUiState
import app.vibeyfin.ui.home.HomeViewModel
import app.vibeyfin.ui.home.TvFocusRow
import app.vibeyfin.ui.home.TvFocusTarget
import app.vibeyfin.ui.home.TvHomePhase
import app.vibeyfin.ui.home.focusedHeadline
import app.vibeyfin.ui.home.tvFocusTarget
import app.vibeyfin.ui.home.tvHomeBlocks
import app.vibeyfin.ui.home.tvHomePhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private enum class HomeLayer { None, Menu, ConfirmSignOut }

/** What a category button or a genre opens: the category page's route arguments, spelled as on the phone. */
internal data class TvListTarget(val kind: String, val id: String? = null, val name: String? = null)

internal fun HomeFilter.toListTarget(): TvListTarget = when (this) {
    HomeFilter.Shows -> TvListTarget("shows")
    HomeFilter.Movies -> TvListTarget("movies")
    HomeFilter.New -> TvListTarget("new")
    HomeFilter.MyList -> TvListTarget("mylist")
    HomeFilter.Library -> TvListTarget("library")
    is HomeFilter.Genre -> TvListTarget("genre", id, name)
}

private class TvHomeActions(
    val onSwitchProfile: () -> Unit,
    val onSwitchServer: () -> Unit,
    val onSignOut: () -> Unit,
    val onCategory: (CategoryKind) -> Unit,
    val onPickOption: (String) -> Unit,
    val onDismissSheet: () -> Unit,
    val onRetrySheet: () -> Unit,
    val onRetryRow: (String) -> Unit,
    val onRetryContinue: () -> Unit,
    val onRefresh: () -> Unit,
    val onOpenItem: (String) -> Unit,
)

@Composable
internal fun TvHomeRoute(
    onExit: (HomeExit) -> Unit,
    onOpenItem: (String) -> Unit,
    onOpenList: (TvListTarget) -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state: HomeUiState by viewModel.uiState.collectAsStateWithLifecycle()
    var layer: HomeLayer by rememberSaveable { mutableStateOf(HomeLayer.None) }
    val actions: TvHomeActions = remember(viewModel, onOpenItem) {
        TvHomeActions(
            onSwitchProfile = viewModel::onSwitchProfile,
            onSwitchServer = viewModel::onSwitchServer,
            onSignOut = viewModel::onSignOut,
            onCategory = viewModel::onCategory,
            onPickOption = viewModel::onPickOption,
            onDismissSheet = viewModel::onDismissSheet,
            onRetrySheet = viewModel::onRetrySheet,
            onRetryRow = viewModel::onRetryRow,
            onRetryContinue = viewModel::onRetryContinue,
            onRefresh = viewModel::onRefresh,
            onOpenItem = onOpenItem,
        )
    }

    LaunchedEffect(state.exit) { state.exit?.let(onExit) }
    LaunchedEffect(state.openList) {
        state.openList?.let { filter ->
            onOpenList(filter.toListTarget())
            viewModel.onListOpened()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onForeground() }

    TvHomeScreen(state = state, layer = layer, onLayer = { layer = it }, actions = actions)
}

@Composable
private fun TvHomeScreen(state: HomeUiState, layer: HomeLayer, onLayer: (HomeLayer) -> Unit, actions: TvHomeActions) {
    val registry: TvHomeFocusRegistry = remember { TvHomeFocusRegistry() }
    val scope: CoroutineScope = rememberCoroutineScope()
    val backdrop: FocusedBackdrop = remember { FocusedBackdrop(scope) }
    val columnState: LazyListState = rememberLazyListState()
    val shown: MediaItem? by backdrop.item.collectAsStateWithLifecycle()
    val phase: TvHomePhase = tvHomePhase(state)
    val rows: List<TvHomeRow> = remember(state) { tvHomeRows(tvHomeBlocks(state.layout), state, actions.onRetryContinue, actions.onRetryRow) }
    val driver: TvHomeFocusDriver = remember(rows) { TvHomeFocusDriver(registry, rows, columnState) }
    var memory: String? by rememberSaveable { mutableStateOf(null) }
    var hasFocus: Boolean by remember { mutableStateOf(false) }
    val modalOpen: Boolean = layer != HomeLayer.None || state.sheet != null
    val backTarget: TvFocusTarget? = driver.backTarget(memory?.toTvHomeFocus() as? TvHomeFocus.Card)

    BackHandler(enabled = backTarget != null && !modalOpen) { backTarget?.let { target -> scope.launch { driver.focusCard(target) } } }

    LaunchedEffect(phase, modalOpen, hasFocus, driver) {
        if (!hasFocus && !modalOpen) driver.restore(phase, memory?.toTvHomeFocus(), state.buttons.first().kind)
    }

    Box(Modifier.fillMaxSize().onFocusChanged { hasFocus = it.hasFocus }) {
        TvBackdrop(imageUrl = shown?.backdropUrl)
        TvHomePage(
            state = state,
            phase = phase,
            rows = rows,
            registry = registry,
            columnState = columnState,
            headline = shown?.focusedHeadline(),
            onButtonFocused = { kind ->
                memory = TvHomeFocus.Button(kind).encode()
                backdrop.onFocusLeft()
            },
            onProfileFocused = {
                memory = TvHomeFocus.Profile.encode()
                backdrop.onFocusLeft()
            },
            onProfile = { onLayer(HomeLayer.Menu) },
            onCardFocused = { row, item ->
                memory = TvHomeFocus.Card(row.key, item.id, row.items.indexOfFirst { it.id == item.id }).encode()
                backdrop.onFocused(item)
            },
            actions = actions,
        )
        TvHomeLayers(state, layer, onLayer, actions)
    }
}

@Composable
private fun TvHomePage(
    state: HomeUiState,
    phase: TvHomePhase,
    rows: List<TvHomeRow>,
    registry: TvHomeFocusRegistry,
    columnState: LazyListState,
    headline: FocusedHeadline?,
    onButtonFocused: (CategoryKind) -> Unit,
    onProfileFocused: () -> Unit,
    onProfile: () -> Unit,
    onCardFocused: (TvHomeRow.Cards, MediaItem) -> Unit,
    actions: TvHomeActions,
) {
    if (phase == TvHomePhase.Unreachable) {
        TvHomeMessage(
            title = Strings.cantReachServer(state.serverName.orEmpty()),
            text = Strings.cantReachServerHelp,
            modifier = Modifier.fillMaxSize().tvSafeArea(),
        ) {
            TvButton(Strings.tryAgain, actions.onRefresh, primary = true, modifier = Modifier.focusRequester(registry.tryAgain))
            TvButton(Strings.switchServer, actions.onSwitchServer)
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        if (phase == TvHomePhase.Loading) {
            TvHomeTopBarSkeleton()
        } else {
            TvHomeTopBar(state, registry, onButtonFocused, onProfileFocused, onProfile, actions.onCategory)
        }
        when (phase) {
            TvHomePhase.Content -> {
                TvHomeHeadline(headline)
                TvHomeRows(rows, registry, columnState, onOpen = { actions.onOpenItem(it.id) }, onFocused = onCardFocused, modifier = Modifier.weight(1f))
            }

            TvHomePhase.Loading -> {
                TvHomeHeadline(null)
                TvSkeletonRow(TvCardStyle.Wide)
                TvSkeletonRow(TvCardStyle.Poster)
            }

            else -> TvHomeMessage(Strings.homeEmptyTitle, Strings.homeEmptyText, Modifier.fillMaxSize().tvSafeArea()) {}
        }
    }
}

@Composable
private fun TvHomeTopBar(
    state: HomeUiState,
    registry: TvHomeFocusRegistry,
    onButtonFocused: (CategoryKind) -> Unit,
    onProfileFocused: () -> Unit,
    onProfile: () -> Unit,
    onCategory: (CategoryKind) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().tvSafeArea(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2)) {
            state.buttons.forEach { button: CategoryButton ->
                TvButton(
                    label = button.label,
                    onClick = { onCategory(button.kind) },
                    modifier = Modifier.focusRequester(registry.buttons.getValue(button.kind)).onFocusChanged { if (it.isFocused) onButtonFocused(button.kind) },
                )
            }
        }
        TvButton(
            label = state.userName.orEmpty(),
            onClick = onProfile,
            modifier = Modifier.focusRequester(registry.profile).onFocusChanged { if (it.isFocused) onProfileFocused() },
        )
    }
}

@Composable
private fun TvHomeTopBarSkeleton() {
    val colors = VibeyFinTokens.Colors

    Row(Modifier.fillMaxWidth().tvSafeArea(), horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2)) {
        repeat(CategoryKind.entries.size) {
            Box(Modifier.background(colors.surface2, RoundedCornerShape(50)).size(width = 96.dp, height = 36.dp))
        }
    }
}

@Composable
private fun TvHomeLayers(state: HomeUiState, layer: HomeLayer, onLayer: (HomeLayer) -> Unit, actions: TvHomeActions) {
    state.sheet?.let { sheet -> CategorySheet(sheet, actions) }

    when (layer) {
        HomeLayer.None -> Unit
        HomeLayer.Menu -> ProfileMenu(state, onClose = { onLayer(HomeLayer.None) }, actions.onSwitchProfile, actions.onSwitchServer, onSignOut = { onLayer(HomeLayer.ConfirmSignOut) })
        HomeLayer.ConfirmSignOut -> ConfirmSignOut(onConfirm = actions.onSignOut, onCancel = { onLayer(HomeLayer.None) }, onBack = { onLayer(HomeLayer.Menu) })
    }
}

@Composable
private fun CategorySheet(sheet: FilterSheet, actions: TvHomeActions) {
    val first: FocusRequester = remember { FocusRequester() }

    LaunchedEffect(sheet.loading, sheet.options.size) { if (!sheet.loading && (sheet.options.isNotEmpty() || sheet.message != null)) first.requestFocus() }

    TvSidePanel(title = sheet.title, onDismiss = actions.onDismissSheet) {
        when {
            sheet.loading -> Text(Strings.loadingPage, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted)

            sheet.message != null -> {
                Text(sheet.message.orEmpty(), style = TvType.body, color = VibeyFinTokens.Colors.inkMuted)
                TvRow(Strings.tryAgain, actions.onRetrySheet, Modifier.focusRequester(first))
            }

            sheet.isEmpty -> Text(sheet.emptyText, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted)

            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2)) {
                itemsIndexed(sheet.options, key = { _, option -> option.id }) { index, option ->
                    TvRow(option.name, { actions.onPickOption(option.id) }, if (index == 0) Modifier.focusRequester(first) else Modifier)
                }
            }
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
