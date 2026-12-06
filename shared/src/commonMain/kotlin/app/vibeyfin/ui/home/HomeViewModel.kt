package app.vibeyfin.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.vibeyfin.data.api.ApiError
import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.domain.AuthRepository
import app.vibeyfin.domain.ConnectionManager
import app.vibeyfin.domain.ConnectionState
import app.vibeyfin.domain.Download
import app.vibeyfin.domain.DownloadRepository
import app.vibeyfin.domain.DownloadState
import app.vibeyfin.domain.DownloadTarget
import app.vibeyfin.domain.FilterOption
import app.vibeyfin.domain.FilterSet
import app.vibeyfin.domain.HomeFilter
import app.vibeyfin.domain.HomeLayout
import app.vibeyfin.domain.HomeRowSetting
import app.vibeyfin.domain.LibraryRepository
import app.vibeyfin.domain.OfflineMode
import app.vibeyfin.domain.PageSort
import app.vibeyfin.domain.PinLock
import app.vibeyfin.domain.ProfileSettingDefinitions
import app.vibeyfin.domain.ProfileSettings
import app.vibeyfin.domain.RowLook
import app.vibeyfin.domain.SearchHistory
import app.vibeyfin.domain.SeerrConnection
import app.vibeyfin.domain.SeerrState
import app.vibeyfin.domain.WatchChanges
import app.vibeyfin.domain.WatchRepository
import app.vibeyfin.domain.WatchedFilter
import app.vibeyfin.domain.allRowsHidden
import app.vibeyfin.domain.model.FilteredPage
import app.vibeyfin.domain.model.ItemKind
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.domain.profileOrNull
import app.vibeyfin.i18n.Texts
import app.vibeyfin.i18n.localized
import app.vibeyfin.ui.common.LoadMessages
import app.vibeyfin.ui.common.PinPrompt
import app.vibeyfin.ui.common.PinSheetControls
import app.vibeyfin.ui.common.ProfileActions
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.downloads.DownloadAction
import app.vibeyfin.ui.downloads.DownloadFlow
import app.vibeyfin.ui.downloads.RemovalControls
import app.vibeyfin.ui.downloads.RemovePrompt
import app.vibeyfin.ui.downloads.downloadParts
import app.vibeyfin.ui.item.seasonIndex
import kotlinx.coroutines.Job
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Where Home sends the user when they leave it. */
sealed interface HomeExit {
    data class WhoIsWatching(val serverId: String) : HomeExit

    data object Servers : HomeExit
}

data class HomeUiState(
    val userName: String? = null,
    val serverName: String? = null,
    /** The server's id, for routing back to "Who's watching?" on that server. */
    val serverId: String? = null,
    /** The libraries are being listed: until they are, grey rows hold the place of the rows they decide. */
    val loadingLibraries: Boolean = false,
    /** Continue watching: what the user is in the middle of, and the next episode of their shows. */
    val continueRow: ContinueRow = ContinueRow(),
    /** A pull to refresh is running; the cards and rows stay on screen while it does. */
    val refreshing: Boolean = false,
    /** A change that couldn't be saved on the server and was taken back, with what to try; or a removal that can be undone. */
    val actionMessage: String? = null,
    /** [actionMessage] says a card was removed, and its action is Undo rather than Try again. */
    val canUndo: Boolean = false,
    /** Set when the screen should be left: the user chose to, or the session ended. */
    val exit: HomeExit? = null,
    /** The category buttons under the header, in order. */
    val buttons: List<CategoryButton> = categoryButtons(),
    /** The Categories sheet while it is open. */
    val sheet: FilterSheet? = null,
    /** Set when a category page should open (a button or a sheet entry was chosen); the screen calls `onListOpened`. */
    val openList: HomeFilter? = null,
    /**
     * The rows under Continue watching, in order: My List, Recently added in each video library (one failed "Recently
     * added" row when the libraries couldn't be listed), then a row for every genre the server lists. Only rows worth
     * showing (loading, failed or with items) are here.
     */
    val rows: List<MediaRow> = emptyList(),
    /** Everything under the hero, in the profile's order with its hidden rows left out: what the screens draw, top to bottom. */
    val layout: List<HomeBlock> = emptyList(),
    /** The profile hid every Home row: under the hero, Home says where to show them again ([Strings.homeRowsHidden]). */
    val rowsHidden: Boolean = false,
    /** Where in [rows] the genre rows begin (its size when there are none): Seerr's discover rows go just before them. */
    val firstGenreRow: Int = 0,
    /** The featured items above Continue watching, in the order they page; empty until they are picked, and when nothing qualifies. */
    val heroes: List<MediaItem> = emptyList(),
    /** The hero is switched on and being picked: a grey card holds its place, so it does not just appear. */
    val heroLoading: Boolean = false,
    /** How many items the profile's hero features, 0 when it is off. From 2 the grey card keeps room for the page dots. */
    val heroSlots: Int = 0,
    /** How tall the hero is: [ProfileSettings.HERO_SHORT], [ProfileSettings.HERO_STANDARD] or [ProfileSettings.HERO_TALL]. */
    val heroHeight: Int = ProfileSettings.HERO_STANDARD,
    /** How long each page of the hero's carousel shows before it moves on; 0 never moves on by itself. */
    val heroAdvanceMillis: Long = HERO_ADVANCE_MILLIS,
    /** Set when the hero's Play was tapped and the target is known; the screen opens it and calls `onHeroNavHandled`. */
    val heroNav: HeroNav? = null,
    /** A kids profile: the menu has no Sign out. */
    val kidsProfile: Boolean = false,
    /** The PIN sheet, while switching profile or server waits for the profile's PIN. */
    val pinPrompt: PinPrompt? = null,
    /** The profile's downloads by item id: what a Continue watching card's menu shows of its own. */
    val downloads: Map<String, Download> = emptyMap(),
    /** The server lets this user download. Taken as yes until it says otherwise, so the menu entry is not missing while that is read. */
    val canDownload: Boolean = true,
    /** The question before a download is deleted; null when none is asked. */
    val removePrompt: RemovePrompt? = null,
) {
    val actionLabel: String get() = if (canUndo) Strings.undo else Strings.tryAgain

    /** The titles downloaded in full, for the downloaded mark on a row's cards. */
    val downloadedIds: Set<String> get() = downloads.filterValues { it.state == DownloadState.Done }.keys
}

/**
 * The hero: the items once picked, or [loading] while they are being picked; [slots] is the profile's setting.
 * [ready] is false until the profile's hero setting has been read: Home waits for it, so the grey card is in its very first frame, not slid in later.
 */
private data class HeroState(val items: List<MediaItem> = emptyList(), val loading: Boolean = false, val ready: Boolean = false, val slots: Int = 0) {
    /** [items] with the one with [id] changed; the same when it is no longer featured. */
    fun withItem(id: String, change: (MediaItem) -> MediaItem) = copy(items = items.map { if (it.id == id) change(it) else it })
}

/** Home's rows in the profile's order; [seerr] is whether the Home rows editor lists Seerr's. */
private data class ArrangedRows(val rows: List<HomeRowSetting>, val seerr: Boolean)

/** The sheet and the page to open, which change together. */
private data class CategoryUi(
    val sheet: SheetSource? = null,
    val openList: HomeFilter? = null,
    val heroNav: HeroNav? = null,
)

private data class CategoryScreen(
    val sheet: FilterSheet? = null,
    val openList: HomeFilter? = null,
    val heroNav: HeroNav? = null,
)

/** Where the hero's Play goes: the player on an item, or (when no episode could be found) the item's page. */
sealed interface HeroNav {
    data class Play(val itemId: String) : HeroNav

    data class Details(val itemId: String) : HeroNav
}

// How many recently added titles, and how many favourites, the hero is picked from.
private const val HERO_CANDIDATES = 40
private const val MILLIS_PER_SECOND = 1_000L

private fun rowCounts(stored: String?): Map<String, Int> = HomeLayout.parse(stored.orEmpty()).associate { it.id to it.look.count }

// Back online, Home is read again at once and then after each of these, until the server answers.
private val BACK_ONLINE_WAITS: List<Duration> = listOf(1.seconds, 2.seconds, 4.seconds, 8.seconds)

// How many genre rows load from the server at the same time; the rest wait their turn, top to bottom.
private const val GENRE_ROWS_AT_ONCE = 4

// The id of the My List row, the first of Home's rows.
private const val MY_LIST_ID = HomeLayout.MY_LIST

// The id of the row that stands in for the Recently added rows when the libraries couldn't be listed.
private const val LIBRARIES_FAILED_ID = "latest:failed"

// A card "Remove from Continue watching" took out, and where it was.
private data class RemovedCard(val item: MediaItem, val index: Int)

private data class Libraries(
    val items: List<MediaItem> = emptyList(),
    val loading: Boolean = false,
    val error: ApiError? = null,
)

private data class ContinueSource(
    val items: List<MediaItem> = emptyList(),
    val loading: Boolean = false,
    val error: ApiError? = null,
) {
    fun toRow(): ContinueRow = ContinueRow(cards = items.map { it.toContinueCard() }, loading = loading, message = error?.let { LoadMessages.forError(it) })
}

private data class RowSource(
    val id: String,
    val seeAll: SeeAll? = null,
    val items: List<MediaItem> = emptyList(),
    val loading: Boolean = true,
    val error: ApiError? = null,
) {
    fun toRow(): MediaRow = MediaRow(id = id, title = title(), items = items, loading = loading, message = error?.let { LoadMessages.forError(it) }, seeAll = seeAll)

    private fun title(): String = when (val to = seeAll) {
        is SeeAll.Library -> Strings.recentlyAddedIn(to.library.title)
        is SeeAll.Genre -> to.filter.name
        SeeAll.MyList -> Strings.myList
        null -> Strings.recentlyAdded
    }
}

private enum class ActionFailure {
    MarkWatched,
    RemoveFromContinue,
    RestoreToContinue,
    AddToMyList,
    RemoveFromMyList,
}

private fun ActionFailure.message(): String = when (this) {
    ActionFailure.MarkWatched -> LoadMessages.MARK_WATCHED_FAILED
    ActionFailure.RemoveFromContinue -> LoadMessages.REMOVE_FROM_CONTINUE_FAILED
    ActionFailure.RestoreToContinue -> LoadMessages.RESTORE_TO_CONTINUE_FAILED
    ActionFailure.AddToMyList -> LoadMessages.ADD_TO_MY_LIST_FAILED
    ActionFailure.RemoveFromMyList -> LoadMessages.REMOVE_FROM_MY_LIST_FAILED
}

private data class SheetSource(
    val options: List<FilterOption> = emptyList(),
    val loading: Boolean = true,
    val error: ApiError? = null,
) {
    fun toSheet(): FilterSheet = FilterSheet(
        kind = CategoryKind.Categories,
        title = Strings.filterCategories,
        options = options,
        loading = loading,
        message = error?.let { LoadMessages.forError(it) },
    )
}

// Coming back to Home reloads Continue watching if it has been this long since it last loaded.
private val FOREGROUND_REFRESH_AFTER = 60.seconds

class HomeViewModel(
    private val connection: ConnectionManager,
    private val library: LibraryRepository,
    private val watch: WatchRepository,
    private val changes: WatchChanges,
    private val clock: Clock,
    private val profileSettings: ProfileSettings,
    searchHistory: SearchHistory,
    pins: PinLock,
    auth: AuthRepository,
    private val downloads: DownloadRepository,
    offline: OfflineMode,
    /** How long to wait between tries at reading Home again once the app is back online; the server may not answer at once. */
    private val backOnlineWaits: List<Duration> = BACK_ONLINE_WAITS,
    seerr: SeerrConnection? = null,
) : ViewModel(),
    PinSheetControls,
    RemovalControls {
    private val profile = ProfileActions(connection, profileSettings, searchHistory, pins, auth, downloads, viewModelScope)
    private val downloadFlow = DownloadFlow(viewModelScope, downloads) { connection.state.value.profileOrNull() }
    private val exit = profile.exit

    // Signed in, the libraries are always on their way, so the first thing to show is loading, not empty.
    private val libraries = MutableStateFlow(Libraries(loading = true))
    private val continueRow = MutableStateFlow(ContinueSource(loading = true))
    private val continueView: Flow<ContinueRow> = continueRow.localized { source -> source.toRow() }
    private val refreshing = MutableStateFlow(false)

    private var continueReload: Job? = null
    private var refresh: Job? = null
    private var continueLoadedAt: Instant? = null

    private val actionMessage = MutableStateFlow<ActionFailure?>(null)
    private val actionText: Flow<String?> = actionMessage.localized { failure -> failure?.message() }
    private val removedCard = MutableStateFlow<RemovedCard?>(null)
    private val removedNotice: Flow<String?> = removedCard.localized { removed -> removed?.let { Strings.removedFromContinueWatching } }

    private val latestRows = MutableStateFlow<List<RowSource>>(emptyList())
    private val genreRows = MutableStateFlow<List<RowSource>>(emptyList())

    // The first row under Continue watching; hidden while the user has nothing on My List.
    private val myListRow = MutableStateFlow<RowSource?>(null)

    // Picked once per session (a new profile or address picks again).
    private val hero = MutableStateFlow(HeroState())
    private val heroLoads: Mutex = Mutex()

    // The featured items whose My List write is in flight; a second tap on one waits for it.
    private val heroWriting = mutableSetOf<String>()

    // False from a new session until Continue watching has answered once; the rows below wait for it (a later retry of it
    // does not hide them again).
    private val continueAnswered = MutableStateFlow(false)
    private val rows = combine(myListRow, latestRows, genreRows, continueAnswered, Texts.language) { myList, latest, genres, answered, _ ->
        // Shown from top to bottom: each waits for the rows above it, Continue watching first.
        revealInOrder((listOfNotNull(myList) + latest + genres).map { it.toRow() }, aboveLoading = !answered).filter { it.isVisible }
    }

    private val categoryUi = MutableStateFlow(CategoryUi())
    private val categories: Flow<CategoryScreen> = categoryUi.localized { ui ->
        CategoryScreen(sheet = ui.sheet?.toSheet(), openList = ui.openList, heroNav = ui.heroNav)
    }
    private var sheetJob: Job? = null

    // The sheets' lists, fetched once per session when first opened.
    private var genreOptions: List<FilterOption>? = null

    private val screen = combine(connection.state, exit, libraries, continueView, refreshing) { state, exit, libraries, continueRow, refreshing ->
        when (state) {
            is ConnectionState.Connected -> HomeUiState(
                userName = state.account.name,
                serverName = state.server.name,
                serverId = state.server.id,
                loadingLibraries = libraries.loading,
                continueRow = continueRow,
                refreshing = refreshing,
                exit = exit,
            )

            // A rejected token ended the session: back to "Who's watching?", where the tile is now locked.
            is ConnectionState.Expired -> HomeUiState(
                serverId = state.serverId,
                exit = HomeExit.WhoIsWatching(state.serverId),
            )

            ConnectionState.Disconnected -> HomeUiState(exit = exit)
        }
    }

    // The profile's arrangement of Home's rows over the rows there are: the libraries' rows come from the libraries as listed.
    private val arranged: Flow<ArrangedRows> = combine(profileSettings.observe(ProfileSettingDefinitions.HomeRowLayout), libraries, seerr?.state ?: flowOf(SeerrState.Hidden)) { stored, libs, seerrState ->
        val libraryRows: List<String> = if (libs.error != null) listOf(LIBRARIES_FAILED_ID) else homeLibraryRows(libs.items).map { latestId(it) }

        ArrangedRows(HomeLayout.arrange(HomeLayout.parse(stored.orEmpty()), HomeLayout.defaultOrder(libraryRows)), seerrState !is SeerrState.Hidden)
    }

    private val content = combine(screen, actionText, categories, combine(rows, arranged) { rows, arranged -> rows to arranged }, hero) { screen, message, categories, (rows, arranged), hero ->
        // A signed-in Home waits for the hero setting to be read, so everything appears in the same first frame.
        if (screen.userName != null && !hero.ready) return@combine HomeUiState()
        screen.copy(
            heroes = hero.items,
            heroLoading = hero.loading,
            heroSlots = hero.slots,
            actionMessage = message,
            sheet = categories.sheet,
            openList = categories.openList,
            heroNav = categories.heroNav,
            rows = rows,
            layout = homeBlocks(arranged.rows, rows, screen.loadingLibraries),
            rowsHidden = allRowsHidden(arranged.rows, arranged.seerr),
            firstGenreRow = rows.indexOfFirst { it.seeAll is SeeAll.Genre }.let { if (it < 0) rows.size else it },
        )
    }

    // How the hero looks, from the profile: its height and how long each page shows.
    private val heroLook: Flow<Pair<Int, Long>> = combine(profileSettings.observe(ProfileSettingDefinitions.HeroHeight), profileSettings.observe(ProfileSettingDefinitions.HeroAdvanceSeconds)) { height, seconds ->
        (height ?: ProfileSettings.HERO_STANDARD) to (seconds ?: ProfileSettings.DEFAULT_HERO_ADVANCE_SECONDS) * MILLIS_PER_SECOND
    }

    val uiState: StateFlow<HomeUiState> = combine(
        content,
        combine(profileSettings.kidsProfile, heroLook) { kids, look -> kids to look },
        profile.pinPrompt,
        downloadParts(connection, downloads, downloadFlow, downloadFlow.canDownload),
        removedNotice,
    ) { content, (kids, look), prompt, parts, removed ->
        content.copy(
            heroHeight = look.first,
            heroAdvanceMillis = look.second,
            kidsProfile = kids == true,
            pinPrompt = prompt,
            actionMessage = removed ?: content.actionMessage ?: parts.message,
            canUndo = removed != null,
            downloads = parts.byId,
            canDownload = parts.canDownload,
            removePrompt = parts.removal,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        // Load for the session we are in, and again if it becomes another profile or address.
        viewModelScope.launch {
            connection.state
                .map { (it as? ConnectionState.Connected)?.let { c -> Triple(c.server.id, c.account.userId, c.api.baseUrl) } }
                .filterNotNull()
                .distinctUntilChanged()
                .collectLatest {
                    // Another profile or address has its own genres.
                    sheetJob?.cancel()
                    categoryUi.value = CategoryUi()
                    removedCard.value = null
                    retryFailed = null
                    genreOptions = null
                    latestRows.value = emptyList()
                    genreRows.value = emptyList()
                    myListRow.value = RowSource(MY_LIST_ID, SeeAll.MyList)
                    // The grey card is up from the first state when the profile has the hero on, so it is there, not slid in later.
                    val slots = profileSettings.homeHeroItems.first() ?: ProfileSettings.DEFAULT_HOME_HERO_ITEMS
                    hero.value = HeroState(loading = slots > 0, ready = true, slots = slots)
                    continueAnswered.value = false
                    coroutineScope {
                        launch {
                            loadLibraries()
                            loadLatestRows(quiet = false)
                        }
                        launch { loadContinue(first = true) }
                        launch { loadGenreRows(quiet = false) }
                        launch { loadMyList(quiet = false) }
                        launch { loadHeroIfEnabled() }
                        launch { downloadFlow.refreshCanDownload() }
                    }
                }
        }
        // The setting changed (from Settings, while Home waits underneath): the genre rows are listed again, keeping the ones still shown.
        viewModelScope.launch {
            profileSettings.homeGenreRows.filterNotNull().distinctUntilChanged().drop(1).collect {
                if (connection.state.value is ConnectionState.Connected) loadGenreRows(quiet = true)
            }
        }
        // Other genres were chosen in Settings while Home waits underneath.
        viewModelScope.launch {
            profileSettings.observe(ProfileSettingDefinitions.HomeGenreIds).filterNotNull().distinctUntilChanged().drop(1).collect {
                if (connection.state.value is ConnectionState.Connected) loadGenreRows(quiet = true)
            }
        }
        // The hero's source changed in Settings: it is picked again from there.
        viewModelScope.launch {
            profileSettings.observe(ProfileSettingDefinitions.HeroSource).filterNotNull().distinctUntilChanged().drop(1).collect {
                if (connection.state.value is ConnectionState.Connected) loadHeroIfEnabled()
            }
        }
        // Watched titles were hidden or shown again in Settings while Home waits underneath.
        viewModelScope.launch {
            profileSettings.showWatchedInRows.filterNotNull().distinctUntilChanged().drop(1).collect {
                if (connection.state.value is ConnectionState.Connected) {
                    launch { loadLatestRows(quiet = true) }
                    launch { loadGenreRows(quiet = true) }
                }
            }
        }
        // The hero's number changed in Settings: it is picked again for the new number, or goes when switched off.
        viewModelScope.launch {
            profileSettings.homeHeroItems.filterNotNull().distinctUntilChanged().drop(1).collect { slots ->
                if (slots == 0) {
                    hero.value = HeroState(ready = true)
                } else if (connection.state.value is ConnectionState.Connected) {
                    loadHeroIfEnabled()
                }
            }
        }
        // A row set to hold more or fewer titles is read again.
        viewModelScope.launch {
            profileSettings.observe(ProfileSettingDefinitions.HomeRowLayout).map(::rowCounts).distinctUntilChanged().drop(1).collect { onRefresh() }
        }
        // Back online after being offline: everything is read again, and again until the server answers, since a network that has just
        // come back often can't reach it yet.
        viewModelScope.launch {
            offline.isOffline.drop(1).distinctUntilChanged().filter { !it }.collectLatest { reloadUntilAnswered() }
        }
        // What was watched changed (a play session ended, something was marked): bring the row up to date.
        viewModelScope.launch {
            changes.events.collect {
                reloadContinue()
                // A favourite may have changed too.
                if (connection.state.value is ConnectionState.Connected) launch { loadMyList(quiet = true) }
            }
        }
    }

    /** "Try again" on one row: only it reloads. */
    fun onRetryRow(id: String) {
        if (id == MY_LIST_ID) {
            myListRow.update { it?.copy(loading = true, error = null) }
            viewModelScope.launch { loadMyList(quiet = false) }
            return
        }
        if (id == LIBRARIES_FAILED_ID) {
            latestRows.updateRow(id) { it.copy(loading = true, error = null) }
            viewModelScope.launch {
                loadLibraries()
                loadLatestRows(quiet = false)
            }
            return
        }
        val row = (latestRows.value + genreRows.value).firstOrNull { it.id == id } ?: return
        val to = row.seeAll
        viewModelScope.launch {
            when (to) {
                is SeeAll.Library -> {
                    latestRows.updateRow(id) { it.copy(loading = true, error = null) }
                    loadLatest(to.library, quiet = false)
                }

                is SeeAll.Genre -> {
                    genreRows.updateRow(id) { it.copy(loading = true, error = null) }
                    loadGenreRow(to.filter, quiet = false)
                }

                SeeAll.MyList, null -> Unit
            }
        }
    }

    // The cards with a change on its way to the server; a second tap on one waits for it.
    private val changing = mutableSetOf<String>()
    private var retryFailed: (() -> Unit)? = null

    /**
     * "Mark as watched" on a Continue watching card: the card goes at once and the server is told after.
     * If that fails the card comes back where it was, with a message. A rejected token ends the session
     * instead, so no message.
     */
    fun onMarkWatched(cardId: String) {
        takeCardOut(cardId, ActionFailure.MarkWatched, { onMarkWatched(cardId) }) { watch.setPlayed(cardId, played = true) }
    }

    /** "Remove from Continue watching": like [onMarkWatched], and once it is saved the message offers Undo. */
    fun onRemoveFromContinueWatching(cardId: String) {
        if (continueRow.value.items.none { it.id == cardId && it.resumePositionMs > 0 }) return
        takeCardOut(cardId, ActionFailure.RemoveFromContinue, { onRemoveFromContinueWatching(cardId) }, removed = { removedCard.value = it }) { item ->
            watch.removeFromContinueWatching(item.id, item.seriesId)
        }
    }

    private fun takeCardOut(
        cardId: String,
        failure: ActionFailure,
        retry: () -> Unit,
        removed: (RemovedCard) -> Unit = {},
        save: suspend (MediaItem) -> ApiResult<Unit>,
    ) {
        val row = continueRow.value
        val index = row.items.indexOfFirst { it.id == cardId }
        if (index < 0 || !changing.add(cardId)) return
        val item = row.items[index]
        actionMessage.value = null
        removedCard.value = null
        continueRow.value = row.copy(items = row.items - item)
        viewModelScope.launch {
            val result = save(item)
            changing.remove(cardId)
            when (result) {
                is ApiResult.Success -> removed(RemovedCard(item, index))

                is ApiResult.Failure -> {
                    putCardBack(item, index)
                    failed(result.error, failure, retry)
                }
            }
        }
    }

    private fun putCardBack(item: MediaItem, index: Int) {
        continueRow.update { current ->
            if (current.items.any { it.id == item.id }) {
                current
            } else {
                current.copy(items = current.items.toMutableList().apply { add(index.coerceAtMost(size), item) })
            }
        }
    }

    private fun failed(error: ApiError, failure: ActionFailure, retry: () -> Unit) {
        if (error == ApiError.Unauthorized) return
        retryFailed = retry
        actionMessage.value = failure
    }

    private fun undoRemoval(removed: RemovedCard) {
        val item = removed.item
        if (!changing.add(item.id)) return
        removedCard.value = null
        putCardBack(item, removed.index)
        viewModelScope.launch {
            val result = watch.restoreToContinueWatching(item.id, item.seriesId, item.resumePositionMs)
            changing.remove(item.id)
            if (result is ApiResult.Failure) {
                continueRow.update { current -> current.copy(items = current.items.filterNot { it.id == item.id }) }
                failed(result.error, ActionFailure.RestoreToContinue) { undoRemoval(removed) }
            }
        }
    }

    /** The message's action: Undo a removal, or try again what failed, or else the download that could not be asked for. */
    fun onRetryAction() {
        removedCard.value?.let {
            undoRemoval(it)
            return
        }
        val retry = retryFailed
        if (retry == null) {
            if (downloadFlow.message.value != null) downloadFlow.retry()
            return
        }
        retryFailed = null
        retry()
    }

    fun onDismissMessage() {
        actionMessage.value = null
        removedCard.value = null
        retryFailed = null
        downloadFlow.dismissMessage()
    }

    /** "Download" in a Continue watching card's menu: a movie or an episode goes straight into the queue. */
    fun onDownload(cardId: String) {
        val item = continueRow.value.items.firstOrNull { it.id == cardId } ?: return
        downloadFlow.start(DownloadTarget.Item(cardId), item.toContinueCard().title, ask = false)
    }

    /** Pause, resume or remove (after asking) the download of a Continue watching card. */
    fun onDownloadAction(cardId: String, action: DownloadAction) {
        val download = uiState.value.downloads[cardId] ?: return
        downloadFlow.act(download, action)
    }

    override fun onConfirmRemove() = downloadFlow.confirmRemove()

    override fun onDismissRemoval() = downloadFlow.dismissRemoval()

    fun onRetryContinue() {
        continueReload?.cancel()
        continueReload = viewModelScope.launch { loadContinue(first = true) }
    }

    /** Pull to refresh: both reload, the old content stays up, and a failure leaves it as it was. */
    fun onRefresh() {
        if (connection.state.value !is ConnectionState.Connected) return
        refresh?.cancel()
        refresh = viewModelScope.launch {
            refreshing.value = true
            try {
                reload()
            } finally {
                refreshing.value = false
            }
        }
    }

    // Reads everything again, keeping what is on screen where a read fails; true when the server answered every part.
    private suspend fun reload(): Boolean = coroutineScope {
        // Continue watching is asked first; the rest follow at once.
        val answers: List<Deferred<Boolean>> = listOf(
            async { loadContinue(first = false) },
            async {
                val librariesAnswered: Boolean = loadLibraries(quiet = true)
                val latestAnswered: Boolean = loadLatestRows(quiet = true)

                librariesAnswered && latestAnswered
            },
            async { loadGenreRows(quiet = true) },
            async { loadMyList(quiet = true) },
            async { hero.value.items.isNotEmpty() || loadHeroIfEnabled() },
        )

        answers.awaitAll().all { it }
    }

    // One more try after the last wait, so the waits are spaces between tries.
    private suspend fun reloadUntilAnswered() {
        for (wait in backOnlineWaits) {
            if (reloadWhenConnected()) return
            delay(wait)
        }
        reloadWhenConnected()
    }

    private suspend fun reloadWhenConnected(): Boolean = connection.state.value is ConnectionState.Connected && reload()

    /**
     * The app came back to the foreground, where the user may have watched something on another
     * device. Reloads Continue watching unless it was loaded a minute ago or less.
     */
    fun onForeground() {
        val loadedAt = continueLoadedAt ?: return
        if (clock.now() - loadedAt >= FOREGROUND_REFRESH_AFTER) reloadContinue()
    }

    private fun reloadContinue() {
        if (connection.state.value !is ConnectionState.Connected) return
        continueReload?.cancel()
        continueReload = viewModelScope.launch { loadContinue(first = false) }
    }

    // [first] puts the skeleton up (a new session, or "Try again"); otherwise the cards on screen stay
    // until the answer replaces them, and a failure leaves them as they were.
    // True when the server answered.
    private suspend fun loadContinue(first: Boolean): Boolean {
        if (first) continueRow.value = ContinueSource(loading = true)
        val result = watch.continueWatching(rowCount(HomeLayout.CONTINUE))
        continueLoadedAt = clock.now()
        continueAnswered.value = true
        when (result) {
            is ApiResult.Success -> continueRow.value = ContinueSource(items = result.value)
            is ApiResult.Failure -> if (first) continueRow.value = ContinueSource(error = result.error)
        }
        return result is ApiResult.Success
    }

    private suspend fun loadLibraries(quiet: Boolean = false): Boolean {
        val before = libraries.value
        if (!quiet || before.items.isEmpty()) libraries.value = Libraries(loading = true)
        val result = library.libraries()
        libraries.value = when (result) {
            is ApiResult.Success -> Libraries(items = result.value)
            is ApiResult.Failure -> if (quiet && before.items.isNotEmpty()) before else Libraries(error = result.error)
        }

        return result is ApiResult.Success
    }

    // One "Recently added" row per library that holds video; the rows keep their order while each loads on its own.
    private suspend fun loadLatestRows(quiet: Boolean): Boolean {
        // Without the libraries there is nothing to ask for: one row says why, where their rows would be, and tries again.
        libraries.value.error?.let { error ->
            latestRows.value = listOf(RowSource(LIBRARIES_FAILED_ID, loading = false, error = error))
            return false
        }
        val videoLibraries = homeLibraryRows(libraries.value.items)
        latestRows.update { old ->
            videoLibraries.map { videoLibrary ->
                // A refresh keeps what is on screen until the answer comes.
                old.firstOrNull { it.id == latestId(videoLibrary) }?.takeIf { quiet }
                    ?: RowSource(latestId(videoLibrary), SeeAll.Library(videoLibrary))
            }
        }

        return coroutineScope { videoLibraries.map { videoLibrary -> async { loadLatest(videoLibrary, quiet) } }.awaitAll().all { it } }
    }

    private suspend fun loadLatest(videoLibrary: MediaItem, quiet: Boolean): Boolean {
        val result = library.latest(videoLibrary.id, limit = rowCount(latestId(videoLibrary)), hideWatched = profileSettings.hidesWatchedInRows())
        latestRows.updateRow(latestId(videoLibrary)) { row ->
            when (result) {
                is ApiResult.Success -> row.copy(items = result.value, loading = false, error = null)
                is ApiResult.Failure -> failed(row, result.error, quiet)
            }
        }

        return result is ApiResult.Success
    }

    // Every genre, biggest first, a row each; they are optional, so a failure to list them shows nothing. True when every read answered.
    private suspend fun loadGenreRows(quiet: Boolean): Boolean {
        val listed = library.genres()
        if (listed is ApiResult.Success) genreOptions = listed.value
        // The profile's setting: every genre, none, the biggest few, or the ones it chose in the order it chose them.
        val limit = profileSettings.homeGenreRows.first() ?: ProfileSettings.HOME_GENRES_ALL
        val chosen: List<String> = ProfileSettings.homeGenreIds(profileSettings.observe(ProfileSettingDefinitions.HomeGenreIds).first().orEmpty())
        val all: List<FilterOption> = (listed as? ApiResult.Success)?.value.orEmpty()
        val top = all
            .sortedWith(compareByDescending<FilterOption> { it.count ?: 0 }.thenBy { it.name.lowercase() })
            .let { sorted ->
                when {
                    limit == ProfileSettings.HOME_GENRES_NONE -> emptyList()
                    limit == ProfileSettings.HOME_GENRES_CHOSEN -> chosen.mapNotNull { id -> all.firstOrNull { it.id == id } }
                    limit > 0 -> sorted.take(limit)
                    else -> sorted
                }
            }
        if (listed is ApiResult.Failure && quiet) return false
        val filters = top.map { HomeFilter.Genre(it.id, it.name) }
        genreRows.update { old ->
            filters.map { filter ->
                old.firstOrNull { it.id == genreId(filter) }?.takeIf { quiet }
                    ?: RowSource(genreId(filter), SeeAll.Genre(filter))
            }
        }
        // Every genre has a row, so only a few ask the server at a time, in the order they are shown.
        val turns = Semaphore(GENRE_ROWS_AT_ONCE)
        val rowsAnswered: List<Boolean> = coroutineScope { filters.map { filter -> async { turns.withPermit { loadGenreRow(filter, quiet) } } }.awaitAll() }

        return listed is ApiResult.Success && rowsAnswered.all { it }
    }

    private suspend fun loadGenreRow(filter: HomeFilter.Genre, quiet: Boolean): Boolean {
        val result = library.filteredPage(filter, FilterSet(sort = PageSort.Rating, watched = WatchedFilter.Unwatched.takeIf { profileSettings.hidesWatchedInRows() }), limit = rowCount(HomeLayout.GENRES))
        genreRows.updateRow(genreId(filter)) { row ->
            when (result) {
                is ApiResult.Success -> row.copy(items = result.value.items, loading = false, error = null)
                is ApiResult.Failure -> failed(row, result.error, quiet)
            }
        }

        return result is ApiResult.Success
    }

    /**
     * Play on the hero. A movie plays at once. A show plays the episode it is up to (the next up, a half-watched one included), or
     * its first episode when it was never started or is finished; if that cannot be found the show's page opens instead.
     */
    fun onHeroPlay(itemId: String) {
        val item = hero.value.items.firstOrNull { it.id == itemId } ?: return
        if (item.kind != ItemKind.Series) {
            categoryUi.update { it.copy(heroNav = HeroNav.Play(item.id)) }
            return
        }
        viewModelScope.launch {
            val episode = (watch.nextUpOf(item.id) as? ApiResult.Success)?.value?.id ?: firstEpisodeOf(item.id)
            categoryUi.update { it.copy(heroNav = if (episode != null) HeroNav.Play(episode) else HeroNav.Details(item.id)) }
        }
    }

    // The first episode of the first real season (not Specials), or of the first season there is.
    private suspend fun firstEpisodeOf(seriesId: String): String? {
        val seasons = (library.seasons(seriesId) as? ApiResult.Success)?.value.orEmpty()
        val season = seasons.firstOrNull { (it.seasonIndex ?: 0) > 0 } ?: seasons.firstOrNull() ?: return null
        return (library.episodes(seriesId, season.id) as? ApiResult.Success)?.value?.firstOrNull()?.id
    }

    /** The screen has opened what the hero's Play asked for. */
    fun onHeroNavHandled() = categoryUi.update { it.copy(heroNav = null) }

    /** "My List" on a featured item: shown at once, taken back with a message if the server can't save it. */
    fun onHeroMyList(itemId: String) {
        val before = hero.value.items.firstOrNull { it.id == itemId } ?: return
        if (!heroWriting.add(itemId)) return
        val target = !before.isFavorite
        actionMessage.value = null
        hero.update { it.withItem(itemId) { item -> item.copy(isFavorite = target) } }
        viewModelScope.launch {
            val result = watch.setFavorite(itemId, target)
            heroWriting.remove(itemId)
            if (result is ApiResult.Failure) {
                hero.update { it.withItem(itemId) { item -> item.copy(isFavorite = before.isFavorite) } }
                if (result.error != ApiError.Unauthorized) {
                    actionMessage.value = if (target) ActionFailure.AddToMyList else ActionFailure.RemoveFromMyList
                }
            }
        }
    }

    // Picks the hero when the profile has it on; a grey card stands in until it is known, and goes if nothing qualifies.
    private suspend fun loadHeroIfEnabled(): Boolean = heroLoads.withLock {
        val slots = profileSettings.homeHeroItems.first() ?: ProfileSettings.DEFAULT_HOME_HERO_ITEMS
        if (slots == 0) {
            hero.value = HeroState(ready = true)
            return@withLock true
        }
        hero.update { it.copy(loading = it.items.isEmpty(), slots = slots) }

        loadHero(slots)
    }

    // Picks up to [count] featured items from where the profile's hero picks from. It is optional: a list that fails is left out,
    // and when none answers the hero on screen stays. True when every list answered.
    private suspend fun loadHero(count: Int): Boolean {
        val source: Int = profileSettings.observe(ProfileSettingDefinitions.HeroSource).first() ?: ProfileSettings.HERO_FROM_NEW_AND_MY_LIST
        val results: List<ApiResult<FilteredPage>> = coroutineScope {
            heroQueries(source).map { (filter, set) -> async { library.filteredPage(filter, set, limit = HERO_CANDIDATES, fields = "Genres") } }.awaitAll()
        }
        val answered: List<FilteredPage> = results.mapNotNull { (it as? ApiResult.Success)?.value }

        if (answered.isEmpty()) {
            hero.update { it.copy(loading = false, ready = true, slots = count) }
        } else {
            hero.value = HeroState(items = pickHeroes(answered.flatMap { it.items }, count, Random.Default), loading = false, ready = true, slots = count)
        }

        return answered.size == results.size
    }

    // The lists the hero picks from for [source] (one of ProfileSettings.HERO_SOURCE_CHOICES).
    private fun heroQueries(source: Int): List<Pair<HomeFilter, FilterSet>> {
        val added: Pair<HomeFilter, FilterSet> = HomeFilter.New to FilterSet(sort = PageSort.Added)
        val myList: Pair<HomeFilter, FilterSet> = HomeFilter.MyList to FilterSet(sort = PageSort.Added)

        return when (source) {
            ProfileSettings.HERO_FROM_NEW -> listOf(added)
            ProfileSettings.HERO_FROM_MY_LIST -> listOf(myList)
            ProfileSettings.HERO_FROM_UNWATCHED -> listOf(HomeFilter.Library to FilterSet(sort = PageSort.Rating, watched = WatchedFilter.Unwatched))
            else -> listOf(added, myList)
        }
    }

    // What is on My List, newest additions first; the row is hidden while it is empty.
    private suspend fun loadMyList(quiet: Boolean): Boolean {
        val result = library.filteredPage(HomeFilter.MyList, FilterSet(sort = PageSort.Added), limit = rowCount(HomeLayout.MY_LIST))
        myListRow.update { row ->
            val base = row ?: RowSource(MY_LIST_ID, SeeAll.MyList)
            when (result) {
                is ApiResult.Success -> base.copy(items = result.value.items, loading = false, error = null)
                is ApiResult.Failure -> failed(base, result.error, quiet)
            }
        }
        if (result is ApiResult.Success) syncHeroFavourites(result.value)

        return result is ApiResult.Success
    }

    // Brings the featured items' hearts in line with My List, which may have changed elsewhere (a poster's menu, a long press on
    // the hero, an item's page). On the list is certain; off it only when the row holds the whole list. One whose own write is
    // still in flight keeps what was tapped.
    private fun syncHeroFavourites(myList: FilteredPage) {
        val onList = myList.items.mapTo(mutableSetOf()) { it.id }
        val complete = !myList.hasMore
        hero.update { state ->
            state.copy(
                items = state.items.map { item ->
                    when {
                        item.id in heroWriting -> item
                        item.id in onList -> item.copy(isFavorite = true)
                        complete -> item.copy(isFavorite = false)
                        else -> item
                    }
                },
            )
        }
    }

    // A refresh that fails leaves the row as it was; a first load or a retry shows why.
    private fun failed(row: RowSource, error: ApiError, quiet: Boolean): RowSource = if (quiet && row.items.isNotEmpty()) row.copy(loading = false) else row.copy(items = emptyList(), loading = false, error = error)

    private fun latestId(videoLibrary: MediaItem): String = HomeLayout.latest(videoLibrary.id)

    // How many titles row [id] holds, as the profile set its look.
    private suspend fun rowCount(id: String): Int = rowCounts(profileSettings.observe(ProfileSettingDefinitions.HomeRowLayout).first())[id] ?: RowLook.DEFAULT_COUNT

    private fun genreId(filter: HomeFilter.Genre) = "genre:${filter.id}"

    private fun MutableStateFlow<List<RowSource>>.updateRow(id: String, transform: (RowSource) -> RowSource) = update { rows -> rows.map { if (it.id == id) transform(it) else it } }

    /**
     * A tap on a category button. Shows, Movies and New open their page at once; Studios and Categories open a
     * sheet to pick from, and the pick opens the page.
     */
    fun onCategory(kind: CategoryKind) {
        when (kind) {
            CategoryKind.Shows -> categoryUi.update { it.copy(openList = HomeFilter.Shows) }
            CategoryKind.Movies -> categoryUi.update { it.copy(openList = HomeFilter.Movies) }
            CategoryKind.New -> categoryUi.update { it.copy(openList = HomeFilter.New) }
            CategoryKind.Categories -> openSheet()
        }
    }

    /** An entry of the open sheet was chosen: its page opens and the sheet closes. */
    fun onPickOption(id: String) {
        val sheet = categoryUi.value.sheet ?: return
        val option = sheet.options.firstOrNull { it.id == id } ?: return
        val filter = HomeFilter.Genre(option.id, option.name)
        sheetJob?.cancel()
        categoryUi.value = CategoryUi(openList = filter)
    }

    /** The screen has opened the page asked for. */
    fun onListOpened() = categoryUi.update { it.copy(openList = null) }

    fun onDismissSheet() {
        sheetJob?.cancel()
        categoryUi.update { it.copy(sheet = null) }
    }

    /** "Try again" in the sheet. */
    fun onRetrySheet() {
        val sheet = categoryUi.value.sheet ?: return
        categoryUi.update { it.copy(sheet = sheet.copy(loading = true, error = null)) }
        loadSheet()
    }

    private fun openSheet() {
        val cached = genreOptions
        categoryUi.update { it.copy(sheet = SheetSource(options = cached.orEmpty(), loading = cached == null)) }
        if (cached == null) loadSheet()
    }

    private fun loadSheet() {
        sheetJob?.cancel()
        sheetJob = viewModelScope.launch {
            val result = library.genres()
            if (result is ApiResult.Success) genreOptions = result.value
            categoryUi.update { ui ->
                val sheet = ui.sheet ?: return@update ui
                ui.copy(
                    sheet = when (result) {
                        is ApiResult.Success -> sheet.copy(options = result.value, loading = false, error = null)
                        is ApiResult.Failure -> sheet.copy(loading = false, error = result.error)
                    },
                )
            }
        }
    }

    /** Leaves this profile signed in and goes back to "Who's watching?" on the same server, after its PIN if it asks. */
    fun onSwitchProfile() = profile.switchProfile()

    /** Leaving for the servers list is leaving the profile too, so it asks for the PIN the same way. */
    fun onSwitchServer() = profile.switchServer()

    /** A PIN was entered in the open PIN sheet. */
    override fun onSubmitPin(pin: String) = profile.submitPin(pin)

    /** "Forgot PIN?": the PIN sheet asks for the profile's Jellyfin password instead. */
    override fun onForgotPin() = profile.forgotPin()

    /** The Jellyfin password entered after "Forgot PIN?". */
    override fun onSubmitPassword(password: String) = profile.submitPassword(password)

    override fun onDismissPin() = profile.dismissPin()

    /** Revokes the token, locks the profile here and goes back to "Who's watching?"; a kids profile can't. */
    fun onSignOut() = profile.signOut()
}
