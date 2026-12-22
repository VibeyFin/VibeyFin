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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.HomeFilter
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.tv.components.TvAvatar
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.TvCardStyle
import app.vibeyfin.tv.components.TvRow
import app.vibeyfin.tv.components.TvSideMargin
import app.vibeyfin.tv.components.TvSidePanel
import app.vibeyfin.tv.components.tvSafeArea
import app.vibeyfin.tv.components.tvSkeleton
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

private const val TOP_SCRIM: Float = 0.85f

private val TopBarInset: Dp = 72.dp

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
    val onSubmitPin: (String) -> Unit,
    val onSubmitPassword: (String) -> Unit,
    val onForgotPin: () -> Unit,
    val onDismissPin: () -> Unit,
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
            onSubmitPin = viewModel::onSubmitPin,
            onSubmitPassword = viewModel::onSubmitPassword,
            onForgotPin = viewModel::onForgotPin,
            onDismissPin = viewModel::onDismissPin,
        )
    }

    LaunchedEffect(state.exit) { state.exit?.let(onExit) }
    LaunchedEffect(state.openList) {
        state.openList?.let { filter ->
            viewModel.onListOpened()
            onOpenList(filter.toListTarget())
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
    val topInsetPx: Int = with(LocalDensity.current) { TopBarInset.roundToPx() }
    val shown: MediaItem? by backdrop.item.collectAsStateWithLifecycle()
    val phase: TvHomePhase = tvHomePhase(state)
    val rows: List<TvHomeRow> = remember(state) { tvHomeRows(tvHomeBlocks(state.layout), state, actions.onRetryContinue, actions.onRetryRow) }
    val driver: TvHomeFocusDriver = remember(rows, topInsetPx) { TvHomeFocusDriver(registry, rows, columnState, topInsetPx) }
    val modalOpen: Boolean = layer != HomeLayer.None || state.sheet != null || state.pinPrompt != null
    var memory: String? by rememberSaveable { mutableStateOf(null) }
    var hasFocus: Boolean by remember { mutableStateOf(false) }
    var focusedItem: MediaItem? by remember { mutableStateOf(null) }
    val allItems: List<MediaItem> = rows.filterIsInstance<TvHomeRow.Cards>().flatMap { it.items }
    val headlineItem: MediaItem? = allItems.firstOrNull { it.id == focusedItem?.id } ?: allItems.firstOrNull()
    val backTarget: TvFocusTarget? = driver.backTarget(memory?.toTvHomeFocus() as? TvHomeFocus.Card)

    BackHandler(enabled = backTarget != null && !modalOpen) { backTarget?.let { target -> scope.launch { driver.focusCard(target) } } }

    LaunchedEffect(phase, modalOpen, hasFocus, driver) {
        if (!hasFocus && !modalOpen) driver.restore(phase, memory?.toTvHomeFocus(), state.buttons.firstOrNull()?.kind)
    }

    Box(Modifier.fillMaxSize().background(VibeyFinTokens.Colors.bg).onFocusChanged { hasFocus = it.hasFocus }) {
        TvHomePage(
            state = state,
            phase = phase,
            rows = rows,
            registry = registry,
            columnState = columnState,
            backdropUrl = (shown ?: headlineItem)?.backdropUrl,
            headline = headlineItem?.focusedHeadline(),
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
                val previousRow: String? = (memory?.toTvHomeFocus() as? TvHomeFocus.Card)?.rowKey

                memory = TvHomeFocus.Card(row.key, item.id, row.items.indexOfFirst { it.id == item.id }).encode()
                focusedItem = item
                backdrop.onFocused(item)
                if (previousRow != row.key) scope.launch { driver.scrollToRow(row.key) }
            },
            actions = actions,
            modifier = Modifier.focusProperties { canFocus = !modalOpen },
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
    backdropUrl: String?,
    headline: FocusedHeadline?,
    onButtonFocused: (CategoryKind) -> Unit,
    onProfileFocused: () -> Unit,
    onProfile: () -> Unit,
    onCardFocused: (TvHomeRow.Cards, MediaItem) -> Unit,
    actions: TvHomeActions,
    modifier: Modifier = Modifier,
) {
    if (phase == TvHomePhase.Unreachable) {
        TvHomeMessage(
            title = Strings.cantReachServer(state.serverName.orEmpty()),
            text = Strings.cantReachServerHelp,
            modifier = modifier.fillMaxSize().tvSafeArea(),
        ) {
            TvButton(Strings.tryAgain, actions.onRefresh, primary = true, modifier = Modifier.focusRequester(registry.tryAgain))
            TvButton(Strings.switchServer, actions.onSwitchServer)
        }
        return
    }

    val skeleton: Boolean = phase == TvHomePhase.Loading
    val shownRows: List<TvHomeRow> = if (skeleton) listOf(TvHomeRow.Loading("skeleton-continue", TvCardStyle.Wide), TvHomeRow.Loading("skeleton-posters", TvCardStyle.Poster)) else rows

    Box(modifier.fillMaxSize()) {
        when (phase) {
            TvHomePhase.Content, TvHomePhase.Loading -> TvHomeRows(
                rows = shownRows,
                registry = registry,
                listState = columnState,
                onOpen = { actions.onOpenItem(it.id) },
                onFocused = onCardFocused,
                hero = { TvHomeHero(backdropUrl.takeUnless { skeleton }, headline.takeUnless { skeleton }) },
                modifier = Modifier.fillMaxSize(),
            )

            else -> TvHomeMessage(Strings.homeEmptyTitle, Strings.homeEmptyText, Modifier.fillMaxSize().tvSafeArea()) {}
        }
        Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(VibeyFinTokens.Colors.bg.copy(alpha = TOP_SCRIM), Color.Transparent)))) {
            TvHomeTopBar(state, registry, skeleton, onButtonFocused, onProfileFocused, onProfile, actions.onCategory)
        }
    }
}

@Composable
private fun TvHomeTopBar(
    state: HomeUiState,
    registry: TvHomeFocusRegistry,
    skeleton: Boolean,
    onButtonFocused: (CategoryKind) -> Unit,
    onProfileFocused: () -> Unit,
    onProfile: () -> Unit,
    onCategory: (CategoryKind) -> Unit,
) {
    val pill: Shape = RoundedCornerShape(50)
    val grey: Modifier = if (skeleton) Modifier.tvSkeleton(pill) else Modifier
    val greyRound: Modifier = if (skeleton) Modifier.tvSkeleton(CircleShape) else Modifier

    Row(
        modifier = Modifier.fillMaxWidth().tvSafeArea(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3)) {
            state.buttons.forEach { button: CategoryButton ->
                TvButton(
                    label = button.label,
                    onClick = { onCategory(button.kind) },
                    modifier = Modifier
                        .focusRequester(registry.buttons.getValue(button.kind))
                        .onFocusChanged { if (it.isFocused) onButtonFocused(button.kind) }
                        .then(grey),
                )
            }
        }
        TvAvatar(
            initial = state.userName.orEmpty().take(1).uppercase().ifEmpty { " " },
            onClick = onProfile,
            modifier = Modifier.focusRequester(registry.profile).onFocusChanged { if (it.isFocused) onProfileFocused() }.then(greyRound),
        )
    }
}

@Composable
private fun TvHomeLayers(state: HomeUiState, layer: HomeLayer, onLayer: (HomeLayer) -> Unit, actions: TvHomeActions) {
    state.sheet?.let { sheet -> CategorySheet(sheet, actions) }
    state.pinPrompt?.let { prompt -> TvPinPanel(prompt, actions.onSubmitPin, actions.onSubmitPassword, actions.onForgotPin, actions.onDismissPin) }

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
