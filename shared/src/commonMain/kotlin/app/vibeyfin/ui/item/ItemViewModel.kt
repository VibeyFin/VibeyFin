package app.vibeyfin.ui.item

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.vibeyfin.data.api.ApiError
import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.domain.ConnectionManager
import app.vibeyfin.domain.Download
import app.vibeyfin.domain.DownloadRepository
import app.vibeyfin.domain.DownloadTarget
import app.vibeyfin.domain.ItemLayout
import app.vibeyfin.domain.ItemSection
import app.vibeyfin.domain.LibraryRepository
import app.vibeyfin.domain.PlaybackNegotiation
import app.vibeyfin.domain.PlaybackPlan
import app.vibeyfin.domain.PlaybackRepository
import app.vibeyfin.domain.ProfileSettingDefinitions
import app.vibeyfin.domain.ProfileSettings
import app.vibeyfin.domain.SeerrConnection
import app.vibeyfin.domain.SeerrRepository
import app.vibeyfin.domain.SeerrState
import app.vibeyfin.domain.SubtitleDeletion
import app.vibeyfin.domain.SubtitleRepository
import app.vibeyfin.domain.WatchChanges
import app.vibeyfin.domain.WatchRepository
import app.vibeyfin.domain.model.ItemKind
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.domain.model.SeerrMediaType
import app.vibeyfin.domain.model.SeerrTitle
import app.vibeyfin.domain.model.notInLibrary
import app.vibeyfin.domain.profileOrNull
import app.vibeyfin.domain.shownKeys
import app.vibeyfin.i18n.Texts
import app.vibeyfin.ui.common.LoadMessages
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.common.sessionEnded
import app.vibeyfin.ui.downloads.DownloadAction
import app.vibeyfin.ui.downloads.DownloadBadge
import app.vibeyfin.ui.downloads.DownloadFlow
import app.vibeyfin.ui.downloads.DownloadPrompt
import app.vibeyfin.ui.downloads.RemovePrompt
import app.vibeyfin.ui.downloads.badge
import app.vibeyfin.ui.downloads.downloadParts
import app.vibeyfin.ui.downloads.label
import app.vibeyfin.ui.downloads.progress
import app.vibeyfin.ui.home.HomeExit
import app.vibeyfin.ui.home.MediaRow
import app.vibeyfin.ui.subtitles.SubtitleAdded
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/** The selected season's episodes: while another season loads the old list stays on screen. */
data class EpisodeList(
    val items: List<MediaItem> = emptyList(),
    val loading: Boolean = false,
    /** Why the season's episodes didn't load, with what to try. */
    val message: String? = null,
)

/** A show's seasons, which one is selected, and its episodes. Empty for a movie or an episode. */
data class SeasonsState(
    val seasons: List<MediaItem> = emptyList(),
    val loading: Boolean = false,
    val message: String? = null,
    val selectedId: String? = null,
    val episodes: EpisodeList = EpisodeList(),
    /** The episode Play starts: the show's next up, else its first. Marked current in the list. */
    val startEpisode: MediaItem? = null,
    /** What Play starts is known (or known to be nothing): until then the page shows a grey button where Play will be. */
    val playSettled: Boolean = false,
)

/** The trailer the page can play: one the server holds, which the player opens, or a page on the web, which the system opens. */
sealed interface Trailer {
    data class Local(val itemId: String) : Trailer

    data class Remote(val url: String) : Trailer
}

/** A tile in "More like this": one of the library's, or a Seerr title the library doesn't have (it can be requested). */
sealed interface SimilarTile {
    /** Unique in the row. */
    val key: String

    data class Library(val item: MediaItem) : SimilarTile {
        override val key: String get() = "jf-${item.id}"
    }

    data class Seerr(val title: SeerrTitle) : SimilarTile {
        override val key: String get() = "seerr-${title.type}-${title.tmdbId}"
    }
}

data class ItemUiState(
    /** The sections under the hero, in the profile's order with its hidden ones left out; each draws only when it has something. */
    val sections: List<ItemSection> = ItemSection.entries,
    /** The ratings the profile shows; [facts] and the placeholder page omit the rest. */
    val ratings: ShownRatings = ShownRatings(),
    val item: MediaItem? = null,
    /** The short facts under the title: "S1 E3", year, age rating, runtime or seasons, and the ratings the profile shows. */
    val facts: List<String> = emptyList(),
    val loading: Boolean = true,
    /** Why the item didn't load, with what to try. */
    val message: String? = null,
    /** A change that couldn't be saved on the server and was taken back, with what to try. */
    val actionMessage: String? = null,
    /** The trailer under Play; null when there is none, and then the page has no Trailer button. */
    val trailer: Trailer? = null,
    /** "More like this"; null until the page is read, and not [MediaRow.isVisible] when the server knows nothing like it. */
    val similar: MediaRow? = null,
    /**
     * "More like this" as it is drawn once read: the library's titles with Seerr's recommendations the library doesn't have mixed
     * in (one after every two of the library's), when Seerr is connected. Only the library's while Seerr's are on their way.
     */
    val similarTiles: List<SimilarTile> = emptyList(),
    /** "In collections": the box sets the item is part of; not [MediaRow.isVisible] when it is in none. Null until the page is read. */
    val collections: MediaRow? = null,
    /** "Extras": behind the scenes and the like; not [MediaRow.isVisible] when the item has none. Null until the page is read. */
    val extras: MediaRow? = null,
    /** A show's seasons and episodes. */
    val seasons: SeasonsState = SeasonsState(),
    /** A show Seerr knows, by its TMDB id: the page hosts Seerr's request sheet for it and offers its missing seasons. */
    val requestSeasonsOf: Int? = null,
    /** The profile's downloads by item id: what the buttons and the episode list show of each. */
    val downloads: Map<String, Download> = emptyMap(),
    /** The server lets this user download. Taken as yes until it says otherwise, so the button is not missing while that is read. */
    val canDownload: Boolean = true,
    /** The question before a season or a show is downloaded; null when none is asked. */
    val downloadPrompt: DownloadPrompt? = null,
    /** The question before downloads are deleted; null when none is asked. */
    val removePrompt: RemovePrompt? = null,
    /** How Play will deliver the title, asked of the server when the page opens; null until it answers or when it can't say. */
    val playout: PlayoutTags? = null,
    /** Set when the session ended and the screen must be left. */
    val exit: HomeExit? = null,
    /** The server lets this user add subtitles, and the device is online. */
    val canSearchSubtitles: Boolean = false,
    /** The user is an administrator, the only users the server lets delete a subtitle file, and the device is online. */
    val canDeleteSubtitles: Boolean = false,
    /** The question before a subtitle file is deleted on the server; null when none is asked. */
    val subtitleDeletePrompt: DeletableSubtitle? = null,
    /** The stream index of the subtitle file being deleted: the page leaves it out until the server answers. */
    val deletingSubtitle: Int? = null,
    /** A short message that goes by itself. */
    val notice: String? = null,
) {
    /** "Search for subtitles" in the technical info: a movie or an episode only, since subtitles belong to one file, and not what plays from a download. */
    val offersSubtitleSearch: Boolean
        get() = canSearchSubtitles && hasOwnSubtitles

    // Subtitles belong to one streamed file: a movie or an episode, and not what plays from a download.
    private val hasOwnSubtitles: Boolean get() = item?.canPlay == true && download?.badge != DownloadBadge.Done

    /** The title's external subtitle files, which "Delete subtitles" lists. */
    val deletableSubtitles: List<DeletableSubtitle> get() = item?.deletableSubtitles().orEmpty().filterNot { it.streamIndex == deletingSubtitle }

    /** "Delete subtitles" in the technical info: on the same titles as the search, and only when there is a file to delete. */
    val offersSubtitleDelete: Boolean
        get() = canDeleteSubtitles && hasOwnSubtitles && deletableSubtitles.isNotEmpty()

    /** The page's own movie or episode as a download, or null when it is not one. */
    val download: Download? get() = item?.let { downloads[it.id] }

    /** The downloads of a show's episodes, whatever their state. */
    val seriesDownloads: List<Download> get() = item?.takeIf { isSeries }?.let { show -> downloads.values.filter { it.seriesId == show.id } }.orEmpty()

    /** Whether the page offers Download: for a movie, an episode, or a show, when the server lets the user. */
    val offersDownload: Boolean get() = canDownload && (item?.canPlay == true || isSeries)

    /** What the Download button shows: the page's own download, or for a show all its episodes' together. */
    val downloadBadge: DownloadBadge get() = if (isSeries) seriesDownloads.badge() else download?.badge ?: DownloadBadge.None

    /** How far the downloads under the button are, for its ring; null when no size is known. */
    val downloadProgress: Float? get() = if (isSeries) seriesDownloads.progress() else download?.progress

    /** The word under the button's icon; for a show with episodes on the device, how many. */
    val downloadLabel: String
        get() = if (isSeries && downloadBadge == DownloadBadge.Done) Strings.downloadedCount(seriesDownloads.size) else downloadBadge.label

    /** What a screen reader says for the button. */
    val downloadDescription: String
        get() {
            val title = item?.title.orEmpty()
            return if (downloadBadge == DownloadBadge.None) Strings.downloadDescription(title) else Strings.downloadActionDescription(title, downloadLabel)
        }

    /** The one badge for the picture ("4K", "Dolby Vision"), shown beside the facts; null when there is none. */
    val badge: String? get() = item?.formatBadge()

    /** The server says the user has watched it: the page shows a check icon beside the facts. */
    val watched: Boolean get() = item?.played == true

    /** On "My List" (a favourite). */
    val isFavorite: Boolean get() = item?.isFavorite == true

    /** The menu entry that flips the watched mark, worded for what it will do. */
    val markLabel: String
        get() = when {
            isSeries -> if (item?.played == true) Strings.markSeriesUnwatched else Strings.markSeriesWatched
            item?.played == true -> Strings.markUnwatched
            else -> Strings.markWatched
        }

    /** Every episode of the selected season is watched; a season with any left still offers to mark it watched. */
    val seasonWatched: Boolean get() = seasons.episodes.items.isNotEmpty() && seasons.episodes.items.all { it.played }

    /** The entry that marks the selected season, worded for what it will do; null on a movie and until the season's episodes are shown. */
    val seasonMarkLabel: String?
        get() = when {
            !isSeries || seasons.episodes.loading || seasons.episodes.items.isEmpty() -> null
            seasonWatched -> Strings.markSeasonUnwatched
            else -> Strings.markSeasonWatched
        }

    /** The file's details, collapsed at the bottom of the page; empty when the server sent none. */
    val technical: List<TechnicalLine> get() = item?.technicalLines(playoutTags, offersSubtitleSearch, offersSubtitleDelete, deletingSubtitle).orEmpty()

    private val isSeries: Boolean get() = item?.kind == ItemKind.Series

    /** What Play opens the player on: the item itself, or for a show the episode to watch next. */
    val playTarget: MediaItem? get() = if (isSeries) seasons.startEpisode else item?.takeIf { it.canPlay }

    /** The tags in the technical info. None for a download, which plays from the device without asking the server. */
    val playoutTags: PlayoutTags? get() = playout?.takeUnless { playTarget?.let { downloads[it.id]?.badge == DownloadBadge.Done } == true }

    /** A show's Play is on its way: the page draws a grey button of the same size so Play does not pop in. */
    val playLoading: Boolean get() = isSeries && playTarget == null && !seasons.playSettled

    /** Whether the page offers Play. */
    val canPlay: Boolean get() = playTarget != null

    /** Whether the page offers the watched mark: for the item itself, and for a show as a whole (all its episodes). */
    val canMark: Boolean get() = item?.canPlay == true || isSeries

    private val resuming: Boolean get() = playTarget?.let { !it.played && it.resumePositionMs > 0 } == true

    /** The primary button: "Play", "Resume · 38m left", and for a show which episode: "Play S2 E4", "Resume S2 E4 from 12:30". */
    val playLabel: String
        get() {
            val target = playTarget ?: return Strings.play
            if (isSeries) {
                val episode = target.episodeLabel() ?: return if (resuming) Strings.resume else Strings.play
                return if (resuming) Strings.resumeEpisodeFrom(episode, target.resumePositionMs) else Strings.playEpisode(episode)
            }
            if (!resuming) return Strings.play
            return target.runtimeMs?.let { Strings.resumeTimeLeft(it - target.resumePositionMs) } ?: Strings.resume
        }

    /** Whether "Start over" is offered beside the primary button: only when there is something to resume. */
    val canStartOver: Boolean get() = resuming
}

private data class SeasonMark(val seasonId: String, val watched: Boolean)

private enum class ItemAction { MarkWatched, MarkUnwatched, AddToMyList, RemoveFromMyList, SubtitleDelete }

private data class ItemFailures(
    val load: ApiError? = null,
    val action: ItemAction? = null,
    val similar: ApiError? = null,
    val collections: ApiError? = null,
    val extras: ApiError? = null,
    val seasons: ApiError? = null,
    val episodes: ApiError? = null,
    val plan: PlaybackPlan? = null,
)

private fun ItemUiState.localized(failures: ItemFailures, ratings: ShownRatings): ItemUiState = copy(
    facts = item?.facts(ratings).orEmpty(),
    ratings = ratings,
    message = failures.load?.let(LoadMessages::forError),
    actionMessage = failures.action?.message(),
    playout = failures.plan?.toPlayoutTags(),
    similar = similar?.localized(Strings.moreLikeThis, failures.similar),
    collections = collections?.localized(Strings.inCollections, failures.collections),
    extras = extras?.localized(Strings.extras, failures.extras),
    seasons = seasons.copy(
        message = failures.seasons?.let(LoadMessages::forError),
        episodes = seasons.episodes.copy(message = failures.episodes?.let(LoadMessages::forError)),
    ),
)

private fun MediaRow.localized(title: String, failure: ApiError?): MediaRow = copy(title = title, message = failure?.let(LoadMessages::forError))

private fun ItemAction.message(): String = when (this) {
    ItemAction.MarkWatched -> LoadMessages.MARK_WATCHED_FAILED
    ItemAction.MarkUnwatched -> LoadMessages.MARK_UNWATCHED_FAILED
    ItemAction.AddToMyList -> LoadMessages.ADD_TO_MY_LIST_FAILED
    ItemAction.RemoveFromMyList -> LoadMessages.REMOVE_FROM_MY_LIST_FAILED
    ItemAction.SubtitleDelete -> LoadMessages.SUBTITLE_DELETE_FAILED
}

/** One item's page: its metadata, its cast and what is like it, and for a show its seasons and episodes. */
class ItemViewModel(
    private val itemId: String,
    private val library: LibraryRepository,
    private val connection: ConnectionManager,
    private val watch: WatchRepository,
    changes: WatchChanges,
    private val downloads: DownloadRepository,
    private val playback: PlaybackRepository,
    private val seerr: SeerrRepository,
    private val seerrConnection: SeerrConnection,
    private val subtitles: SubtitleRepository,
    private val profileSettings: ProfileSettings,
) : ViewModel() {
    // Seerr's recommendations for this title, not in the library; mixed into "More like this".
    private var seerrSimilar: List<SeerrTitle> = emptyList()
    private val content = MutableStateFlow(ItemUiState())
    private val failures = MutableStateFlow(ItemFailures())
    private var episodesJob: Job? = null
    private val downloadFlow = DownloadFlow(viewModelScope, downloads) { connection.state.value.profileOrNull() }
    private val canDownload = MutableStateFlow(true)
    private val canSearchSubtitles = MutableStateFlow(false)
    private val canDeleteSubtitles = MutableStateFlow(false)
    private var failedSubtitleDelete: DeletableSubtitle? = null

    private val downloadParts = downloadParts(connection, downloads, downloadFlow, canDownload)

    private val shownRatings: Flow<ShownRatings> = profileSettings.shownRatings()

    private val sections: Flow<List<ItemSection>> = profileSettings.observe(ProfileSettingDefinitions.ItemSections).map { ItemLayout.parse(it.orEmpty()).shownKeys() }

    private val localizedContent: Flow<ItemUiState> = combine(content, failures, shownRatings, sections, Texts.language) { content, failures, ratings, sections, _ ->
        content.localized(failures, ratings).copy(sections = sections)
    }

    val uiState: StateFlow<ItemUiState> = combine(localizedContent, connection.sessionEnded(), downloadParts, canSearchSubtitles, canDeleteSubtitles) { content, exit, parts, canSearch, canDelete ->
        content.copy(
            exit = exit,
            canSearchSubtitles = canSearch,
            canDeleteSubtitles = canDelete,
            downloads = parts.byId,
            canDownload = parts.canDownload,
            downloadPrompt = parts.prompt,
            removePrompt = parts.removal,
            actionMessage = content.actionMessage ?: parts.message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ItemUiState())

    init {
        load()
        // Whether this user may download is read once, quietly: it only decides whether the button is there.
        viewModelScope.launch {
            val profile = connection.state.value.profileOrNull() ?: return@launch
            downloads.canDownload(profile)?.let { canDownload.value = it }
        }
        // What was watched changed (playback ended): bring the Resume button and the marks up to date, quietly.
        viewModelScope.launch { changes.events.collect { refresh() } }
        viewModelScope.launch { probePlayout() }
        viewModelScope.launch { subtitles.available.collect { canSearchSubtitles.value = it } }
        viewModelScope.launch { subtitles.deletable.collect { canDeleteSubtitles.value = it } }
    }

    /** Asks before deleting the subtitle file at [streamIndex]: it goes for every user and can't be undone. */
    fun onDeleteSubtitle(streamIndex: Int) {
        val track = content.value.item?.deletableSubtitles()?.firstOrNull { it.streamIndex == streamIndex } ?: return
        content.update { it.copy(subtitleDeletePrompt = track) }
    }

    fun onCancelDeleteSubtitle() {
        content.update { it.copy(subtitleDeletePrompt = null) }
    }

    fun onConfirmDeleteSubtitle() {
        val track = content.value.subtitleDeletePrompt ?: return
        content.update { it.copy(subtitleDeletePrompt = null) }
        deleteSubtitle(track)
    }

    private fun deleteSubtitle(track: DeletableSubtitle) {
        failedSubtitleDelete = null
        failures.update { it.copy(action = null) }
        content.update { it.copy(deletingSubtitle = track.streamIndex) }
        viewModelScope.launch {
            val result = subtitles.delete(itemId, track.streamIndex)
            // Deleting moves the indexes of the tracks after it, so the item is read again before anything else is deleted, and the
            // hidden index is let go in the same update, or another track that took it would vanish for a moment.
            refresh { it.copy(deletingSubtitle = null) }
            content.update { it.copy(deletingSubtitle = null) }
            when (result) {
                SubtitleDeletion.Deleted -> content.update { it.copy(notice = Strings.subtitleDeleted(track.name)) }

                SubtitleDeletion.AlreadyGone -> content.update { it.copy(notice = LoadMessages.SUBTITLE_ALREADY_GONE) }

                is SubtitleDeletion.Failed if result.error == ApiError.Forbidden -> content.update { it.copy(notice = LoadMessages.SUBTITLE_DELETE_NOT_ALLOWED) }

                is SubtitleDeletion.Failed -> {
                    failedSubtitleDelete = track
                    failures.update { it.copy(action = ItemAction.SubtitleDelete) }
                }
            }
        }
    }

    /** A subtitle reached the server: the page reads the item again, so the track is in the technical info. */
    fun onSubtitleAdded(added: SubtitleAdded) {
        onNotice(Strings.subtitlesAdded(added.languageName))
        viewModelScope.launch { refresh() }
    }

    fun onNotice(text: String) {
        content.update { it.copy(notice = text) }
    }

    fun onDismissNotice() {
        content.update { it.copy(notice = null) }
    }

    fun onRetry() = load()

    // Asks the server how the title Play would start is delivered, again whenever that title changes (a show's next episode).
    // A download plays from the device, so there is nothing to ask. No answer, an error or no way to play leaves the line out:
    // it is a hint, not something to report.
    private suspend fun probePlayout() {
        val target = content.map { it.playTarget?.id }.distinctUntilChanged()
        combine(target, downloadParts) { id, parts -> id to (id?.let { parts.byId[it]?.badge } == DownloadBadge.Done) }
            .distinctUntilChanged()
            .collectLatest { (id, downloaded) ->
                failures.update { it.copy(plan = null) }
                if (id == null || downloaded) return@collectLatest
                val ready = playback.negotiate(id) as? PlaybackNegotiation.Ready ?: return@collectLatest
                failures.update { it.copy(plan = ready.plan) }
            }
    }

    /** "Try again" on "More like this". */
    fun onRetrySimilar() {
        viewModelScope.launch { loadSimilar() }
    }

    /** "Try again" on "Extras". */
    fun onRetryExtras() {
        viewModelScope.launch { loadExtras() }
    }

    /** "Try again" on "In collections". */
    fun onRetryCollections() {
        viewModelScope.launch { loadCollections() }
    }

    /** "Try again" on a show's seasons. */
    fun onRetrySeasons() {
        viewModelScope.launch { loadSeasons() }
    }

    /** "Try again" on the selected season's episodes. */
    fun onRetryEpisodes() {
        val season = content.value.seasons.selectedId ?: return
        selectSeason(season, force = true)
    }

    /** A season button was tapped: the list swaps in place, and the old one stays until the new one is there. */
    fun onSelectSeason(seasonId: String) = selectSeason(seasonId, force = false)

    private fun selectSeason(seasonId: String, force: Boolean) {
        val current = content.value.seasons
        if (!force && current.selectedId == seasonId) return
        episodesJob?.cancel()
        // The old season's cards go at once, so the page shows the new season loading, not the old one under another name.
        failures.update { it.copy(episodes = null) }
        content.update { it.copy(seasons = it.seasons.copy(selectedId = seasonId, episodes = EpisodeList(loading = true))) }
        episodesJob = viewModelScope.launch { loadEpisodes(seasonId, setStart = false) }
    }

    // Reads the item again without the spinner; a failure leaves the page as it was. [alongside] goes into the same update.
    private suspend fun refresh(alongside: (ItemUiState) -> ItemUiState = { it }) {
        val shown = content.value.item ?: return
        val result = library.item(itemId) as? ApiResult.Success ?: return
        content.update { alongside(it.copy(item = result.value)) }
        if (shown.kind == ItemKind.Series) {
            val next = watch.nextUpOf(itemId) as? ApiResult.Success
            if (next != null) {
                val start = next.value ?: firstEpisode()
                content.update { it.copy(seasons = it.seasons.copy(startEpisode = start ?: it.seasons.startEpisode)) }
            }
            // The marks in the list follow what was just watched.
            content.value.seasons.selectedId?.let { season ->
                (library.episodes(itemId, season) as? ApiResult.Success)?.let { episodes ->
                    content.update { it.copy(seasons = it.seasons.copy(episodes = EpisodeList(episodes.value))) }
                }
            }
        }
    }

    // Nothing next up (never started, or finished): Play starts the first real season's first episode, as when the page opened.
    private suspend fun firstEpisode(): MediaItem? {
        val seasons = content.value.seasons.seasons
        val opening = seasons.firstOrNull { (it.seasonIndex ?: 0) > 0 } ?: seasons.firstOrNull() ?: return null
        return (library.episodes(itemId, opening.id) as? ApiResult.Success)?.value?.firstOrNull()
    }

    private var writing = false

    /**
     * Flips the watched mark. The page shows the change at once and the server is told after; if that
     * fails the page goes back and says so. A rejected token ends the session instead, so no message.
     */
    fun onTogglePlayed() {
        val before = content.value.item ?: return
        if (!(before.canPlay || before.kind == ItemKind.Series) || writing) return
        writing = true
        failedSeason = null
        val target = !before.played
        val shown = before.copy(played = target, resumePositionMs = 0)
        failures.update { it.copy(action = null) }
        content.update { it.copy(item = shown) }
        viewModelScope.launch {
            val result = watch.setPlayed(itemId, target)
            writing = false
            if (result is ApiResult.Failure) {
                content.update { it.copy(item = before) }
                failures.update { it.copy(action = failureAction(result.error, target)) }
            } else if (before.kind == ItemKind.Series) {
                // Every episode changed with it: the list's marks and what Play starts are read again.
                loadSeasons()
            }
        }
    }

    /** The watched mark of an episode in the list, from its long-press menu: shown at once, taken back if it can't be saved. */
    fun onToggleEpisodePlayed(episodeId: String) {
        val before = content.value.seasons.episodes.items.firstOrNull { it.id == episodeId } ?: return
        val target = !before.played
        failedSeason = null
        replaceEpisode(before.copy(played = target, resumePositionMs = 0))
        viewModelScope.launch {
            val result = watch.setPlayed(episodeId, target)
            if (result is ApiResult.Failure) {
                replaceEpisode(before)
                failures.update { it.copy(action = failureAction(result.error, target)) }
            }
        }
    }

    private var writingSeason = false

    // The season mark that last failed, so "Try again" repeats that one.
    private var failedSeason: SeasonMark? = null

    /** "Mark season as watched" (or unwatched, once all of it is): shown on every episode at once, taken back if it can't be saved. */
    fun onToggleSeasonPlayed() {
        val state = content.value
        val seasonId = state.seasons.selectedId ?: return
        if (state.seasonMarkLabel == null || writingSeason) return
        markSeason(seasonId, !state.seasonWatched)
    }

    private fun markSeason(seasonId: String, target: Boolean) {
        val before = content.value.seasons.episodes.takeIf { content.value.seasons.selectedId == seasonId }
        writingSeason = true
        failedSeason = null
        failedFavorite = false
        failures.update { it.copy(action = null) }
        before?.let { shown -> replaceEpisodes(seasonId, shown.copy(items = shown.items.map { it.copy(played = target, resumePositionMs = 0) })) }
        viewModelScope.launch {
            val result = watch.setPlayed(seasonId, target)
            writingSeason = false
            if (result is ApiResult.Failure) {
                before?.let { replaceEpisodes(seasonId, it) }
                failedSeason = SeasonMark(seasonId, target).takeIf { result.error != ApiError.Unauthorized }
                failures.update { it.copy(action = failureAction(result.error, target)) }
            }
        }
    }

    private fun replaceEpisodes(seasonId: String, episodes: EpisodeList): Unit = content.update { state ->
        if (state.seasons.selectedId != seasonId) state else state.copy(seasons = state.seasons.copy(episodes = episodes))
    }

    private fun replaceEpisode(episode: MediaItem) = content.update { state ->
        state.copy(seasons = state.seasons.copy(episodes = state.seasons.episodes.copy(items = state.seasons.episodes.items.map { if (it.id == episode.id) episode else it })))
    }

    private fun failureAction(error: ApiError, markedWatched: Boolean): ItemAction? = when {
        error == ApiError.Unauthorized -> null
        markedWatched -> ItemAction.MarkWatched
        else -> ItemAction.MarkUnwatched
    }

    private var writingFavorite = false

    // Which change last failed, so "Try again" repeats that one.
    private var failedFavorite = false

    /**
     * Puts the item on "My List" or takes it off. The page shows the change at once and the server is told after; if that fails
     * the page goes back and says so. A rejected token ends the session instead, so no message.
     */
    fun onToggleFavorite() {
        val before = content.value.item ?: return
        if (writingFavorite) return
        writingFavorite = true
        failedFavorite = false
        failedSeason = null
        val target = !before.isFavorite
        failures.update { it.copy(action = null) }
        content.update { it.copy(item = before.copy(isFavorite = target)) }
        viewModelScope.launch {
            val result = watch.setFavorite(itemId, target)
            writingFavorite = false
            if (result is ApiResult.Failure) {
                failedFavorite = result.error != ApiError.Unauthorized
                val action: ItemAction? = when {
                    result.error == ApiError.Unauthorized -> null
                    target -> ItemAction.AddToMyList
                    else -> ItemAction.RemoveFromMyList
                }
                content.update { it.copy(item = it.item?.copy(isFavorite = before.isFavorite)) }
                failures.update { it.copy(action = action) }
            }
        }
    }

    /** "Try again" on the failure message: the page was taken back, so doing the change again repeats it. */
    fun onRetryAction() {
        val failedDelete = failedSubtitleDelete?.takeIf { failures.value.action == ItemAction.SubtitleDelete }
        val seasonToRetry = failedSeason

        when {
            failedDelete != null -> deleteSubtitle(failedDelete)
            failures.value.action == null && downloadFlow.message.value != null -> downloadFlow.retry()
            seasonToRetry != null -> markSeason(seasonToRetry.seasonId, seasonToRetry.watched)
            failedFavorite -> onToggleFavorite()
            else -> onTogglePlayed()
        }
    }

    fun onDismissMessage() {
        failedSeason = null
        failures.update { it.copy(action = null) }
        downloadFlow.dismissMessage()
    }

    /** The Download button on a movie's or an episode's page: puts it in the queue. A show's button opens a menu instead. */
    fun onDownload() {
        val item = content.value.item?.takeIf { it.canPlay } ?: return
        downloadFlow.start(DownloadTarget.Item(item.id), item.title, ask = false)
    }

    /** "Download episode" in an episode's menu. */
    fun onDownloadEpisode(episodeId: String) {
        val episode = content.value.seasons.episodes.items.firstOrNull { it.id == episodeId } ?: return
        downloadFlow.start(DownloadTarget.Item(episode.id), episode.title, ask = false)
    }

    /** "Download all episodes" on a show's page: asks first, with how many and how much room. */
    fun onDownloadSeries() {
        val show = content.value.item?.takeIf { it.kind == ItemKind.Series } ?: return
        downloadFlow.start(DownloadTarget.Series(show.id), show.title, ask = true)
    }

    /** "Download Season 2" on a show's page: asks first. */
    fun onDownloadSeason(seasonId: String) {
        val show = content.value.item?.takeIf { it.kind == ItemKind.Series } ?: return
        val season = content.value.seasons.seasons.firstOrNull { it.id == seasonId } ?: return
        downloadFlow.start(DownloadTarget.Season(show.id, seasonId), season.seasonLabel, ask = true)
    }

    /** Pause, resume or remove (after asking) the download of [itemId], whether it is the page's own or an episode's. */
    fun onDownloadAction(itemId: String, action: DownloadAction) {
        val download = uiState.value.downloads[itemId] ?: return
        downloadFlow.act(download, action)
    }

    /** Asks before removing every download of the show. */
    fun onRemoveSeriesDownloads() {
        val state = uiState.value
        val show = state.item ?: return
        downloadFlow.askRemove(state.seriesDownloads, show.title)
    }

    fun onToggleUnwatchedOnly() = downloadFlow.toggleUnwatchedOnly()

    fun onConfirmDownload() = downloadFlow.confirm()

    fun onDismissDownloadPrompt() = downloadFlow.dismiss()

    fun onConfirmRemove() = downloadFlow.confirmRemove()

    fun onDismissRemoval() = downloadFlow.dismissRemoval()

    private fun load() {
        episodesJob?.cancel()
        failures.value = ItemFailures()
        content.value = ItemUiState(loading = true)
        viewModelScope.launch {
            when (val result = library.item(itemId)) {
                is ApiResult.Success -> {
                    val item = result.value
                    content.value = ItemUiState(item = item, loading = false, trailer = item.remoteTrailerUrl?.takeIf { item.canHaveTrailer }?.let { Trailer.Remote(it) })
                    // The rest of the page loads on its own: each part fails and retries alone.
                    coroutineScope {
                        launch { loadSimilar() }
                        launch { loadSeerrSimilar(item) }
                        // A trailer the server holds plays in the app and wins over one on the web.
                        if (item.canHaveTrailer && item.localTrailerCount > 0) launch { loadLocalTrailer() }
                        // Movies and shows can be in collections; an episode or a season is not.
                        if (item.kind == ItemKind.Movie || item.kind == ItemKind.Series) launch { loadCollections() }
                        if (item.kind == ItemKind.Movie || item.kind == ItemKind.Series) launch { loadExtras() }
                        if (item.kind == ItemKind.Series) launch { loadSeasons() }
                    }
                }

                is ApiResult.Failure -> {
                    content.value = ItemUiState(loading = false)
                    failures.value = ItemFailures(load = result.error)
                }
            }
        }
    }

    private suspend fun loadLocalTrailer() {
        val trailer = (library.localTrailer(itemId) as? ApiResult.Success)?.value ?: return
        content.update { it.copy(trailer = Trailer.Local(trailer.id)) }
    }

    private suspend fun loadExtras() {
        content.update { it.copy(extras = MediaRow("extras", Strings.extras, loading = true)) }
        failures.update { it.copy(extras = null) }
        val result = library.specialFeatures(itemId)
        failures.update { it.copy(extras = (result as? ApiResult.Failure)?.error) }
        content.update {
            it.copy(
                extras = when (result) {
                    is ApiResult.Success -> MediaRow("extras", Strings.extras, items = result.value, loading = false)
                    is ApiResult.Failure -> MediaRow("extras", Strings.extras, loading = false)
                },
            )
        }
    }

    private suspend fun loadCollections() {
        content.update { it.copy(collections = MediaRow("collections", Strings.inCollections, loading = true)) }
        failures.update { it.copy(collections = null) }
        val result = library.collectionsOf(itemId)
        failures.update { it.copy(collections = (result as? ApiResult.Failure)?.error) }
        content.update {
            it.copy(
                collections = when (result) {
                    is ApiResult.Success -> MediaRow("collections", Strings.inCollections, items = result.value, loading = false)
                    is ApiResult.Failure -> MediaRow("collections", Strings.inCollections, loading = false)
                },
            )
        }
    }

    private suspend fun loadSimilar() {
        content.update { it.copy(similar = MediaRow("similar", Strings.moreLikeThis, loading = true)) }
        failures.update { it.copy(similar = null) }
        val result = library.similar(itemId, hideWatched = profileSettings.hidesWatchedInRows())
        failures.update { it.copy(similar = (result as? ApiResult.Failure)?.error) }
        content.update {
            val similar = when (result) {
                is ApiResult.Success -> MediaRow("similar", Strings.moreLikeThis, items = result.value, loading = false)
                is ApiResult.Failure -> MediaRow("similar", Strings.moreLikeThis, loading = false)
            }
            it.copy(similar = similar, similarTiles = mixSimilar(similar.items, seerrSimilar))
        }
    }

    // Seerr's recommendations for a movie or show, when Seerr is connected (never for a kids profile, which has no Seerr). A failure
    // just leaves them out: the row is the library's, as without Seerr.
    private suspend fun loadSeerrSimilar(item: MediaItem) {
        val tmdbId = item.tmdbId ?: return
        val type = when (item.kind) {
            ItemKind.Movie -> SeerrMediaType.Movie
            ItemKind.Series -> SeerrMediaType.Show
            else -> return
        }
        // Seerr may still be signing in as the app starts; wait a moment for it rather than leaving its titles out
        val settled = withTimeoutOrNull(SEERR_WAIT) { seerrConnection.state.first { it !is SeerrState.Connecting } }
        if (settled !is SeerrState.Ready) return
        if (type == SeerrMediaType.Show) content.update { it.copy(requestSeasonsOf = tmdbId) }
        val page = (seerr.recommendations(type, tmdbId) as? ApiResult.Success)?.value ?: return
        seerrSimilar = page.titles.filter { it.notInLibrary() }.take(SEERR_SIMILAR_LIMIT)
        content.update { it.copy(similarTiles = mixSimilar(it.similar?.items.orEmpty(), seerrSimilar)) }
    }

    // The seasons and the episode to watch next, then the episodes of the season that episode is in.
    private suspend fun loadSeasons() {
        // A reload (after marking the whole show) keeps the Play button it had.
        failures.update { it.copy(seasons = null, episodes = null) }
        content.update { it.copy(seasons = SeasonsState(loading = true, startEpisode = it.seasons.startEpisode, playSettled = it.seasons.playSettled)) }
        val (seasons, next) = coroutineScope {
            val seasons = async { library.seasons(itemId) }
            val next = async { watch.nextUpOf(itemId) }
            seasons.await() to next.await()
        }
        if (seasons is ApiResult.Failure) {
            failures.update { it.copy(seasons = seasons.error) }
            content.update { it.copy(seasons = SeasonsState(playSettled = true)) }
            return
        }
        val list = (seasons as ApiResult.Success).value
        val nextEpisode = (next as? ApiResult.Success)?.value
        // Opens on the season of the episode Play starts; a show never started opens on its first real season, not Specials.
        val opening = list.firstOrNull { nextEpisode != null && it.seasonIndex == nextEpisode.seasonNumber }
            ?: list.firstOrNull { (it.seasonIndex ?: 0) > 0 }
            ?: list.firstOrNull()
        // The episodes are already marked as loading, so the page never shows "no episodes" in between.
        content.update {
            it.copy(
                seasons = SeasonsState(
                    seasons = list,
                    selectedId = opening?.id,
                    startEpisode = nextEpisode,
                    episodes = EpisodeList(loading = opening != null),
                    // With a next-up episode Play is known now; otherwise it waits for the first season's episodes.
                    playSettled = nextEpisode != null || opening == null,
                ),
            )
        }
        if (opening != null) {
            loadEpisodes(opening.id, setStart = nextEpisode == null)
        }
    }

    private suspend fun loadEpisodes(seasonId: String, setStart: Boolean) {
        val result = library.episodes(itemId, seasonId)
        // Another season was chosen while this was out: its own answer is the one that counts.
        if (content.value.seasons.selectedId != seasonId) return
        failures.update { it.copy(episodes = (result as? ApiResult.Failure)?.error) }
        content.update { state ->
            val seasons = state.seasons
            state.copy(
                seasons = when (result) {
                    is ApiResult.Success -> seasons.copy(
                        episodes = EpisodeList(items = result.value),
                        // A show with nothing next up (never started, or finished) plays from its first episode.
                        startEpisode = seasons.startEpisode ?: if (setStart) result.value.firstOrNull() else null,
                    )

                    is ApiResult.Failure -> seasons.copy(episodes = EpisodeList())
                }.let { it.copy(playSettled = true) },
            )
        }
    }
}

private const val SEERR_SIMILAR_LIMIT = 10
private val SEERR_WAIT = 5.seconds

/**
 * The library's titles with Seerr's mixed in, one after every two of the library's, and the rest of either at the end. A title
 * twice (the same id) is shown once.
 */
internal fun mixSimilar(library: List<MediaItem>, seerr: List<SeerrTitle>): List<SimilarTile> {
    val own = library.distinctBy { it.id }.map { SimilarTile.Library(it) }
    val others = seerr.distinctBy { "${it.type}-${it.tmdbId}" }.map { SimilarTile.Seerr(it) }
    val mixed = ArrayList<SimilarTile>(own.size + others.size)
    var next = 0
    own.forEachIndexed { index, tile ->
        mixed += tile
        if (index % 2 == 1 && next < others.size) mixed += others[next++]
    }
    mixed += others.drop(next)
    return mixed
}
