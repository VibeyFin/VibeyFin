package app.vibeyfin.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.vibeyfin.data.api.ApiError
import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.domain.ConnectionManager
import app.vibeyfin.domain.LibraryRepository
import app.vibeyfin.domain.OfflineLibrary
import app.vibeyfin.domain.OfflineMode
import app.vibeyfin.domain.ProfileSettingDefinitions
import app.vibeyfin.domain.ProfileSettings
import app.vibeyfin.domain.SearchHistory
import app.vibeyfin.domain.SeerrConnection
import app.vibeyfin.domain.SeerrRepository
import app.vibeyfin.domain.SeerrState
import app.vibeyfin.domain.model.RequestState
import app.vibeyfin.domain.model.SearchKind
import app.vibeyfin.domain.model.SearchResult
import app.vibeyfin.domain.model.SeerrCastMember
import app.vibeyfin.domain.model.SeerrMediaType
import app.vibeyfin.domain.model.SeerrTitle
import app.vibeyfin.domain.model.notInLibrary
import app.vibeyfin.domain.profileOrNull
import app.vibeyfin.i18n.Texts
import app.vibeyfin.ui.common.LoadMessages
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.common.sessionEnded
import app.vibeyfin.ui.home.HomeExit
import app.vibeyfin.ui.seerr.SeerrMessages
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Which matches the page lists: everything, one kind, the studios Seerr found, or only what Seerr found that isn't in the library. */
enum class SearchFilter {
    All,
    Movies,
    Shows,
    Episodes,
    People,
    Collections,
    Studios,
    NotInLibrary,
    ;

    /** Only Seerr answers it, so it is offered only while Seerr is signed in. */
    val needsSeerr: Boolean get() = this == Studios || this == NotInLibrary
}

/** One filter button, ready to draw. */
data class SearchChip(val filter: SearchFilter, val label: String, val selected: Boolean)

/** The matches of one kind, under their heading. */
data class SearchGroup(val kind: SearchKind, val title: String, val results: List<SearchResult>)

data class SearchUiState(
    /** What is in the field, as typed. */
    val query: String = "",
    /** A search is on its way (the field has text and nothing has answered for it yet). */
    val loading: Boolean = false,
    /** Why the search didn't run, with what to try. */
    val message: String? = null,
    /** The answer for [searched]: movies, shows, episodes, people, collections, in that order; kinds with no match are left out. */
    val groups: List<SearchGroup> = emptyList(),
    /** The text the groups answer; empty until a search has come back. */
    val searched: String = "",
    /** Which kind is listed; [SearchFilter.All] lists every group. */
    val filter: SearchFilter = SearchFilter.All,
    /** What was searched for before, newest first; shown while the field is empty. */
    val history: List<String> = emptyList(),
    /** Set when the session ended and the screen must be left. */
    val exit: HomeExit? = null,
    /** The app is offline: the search covers only what is downloaded, and the page says so. */
    val offline: Boolean = false,
    /** What Seerr found for [searched]; null when Seerr isn't there for this profile, or offline: then nothing of Seerr shows. */
    val seerr: SeerrSearch? = null,
    /** Seerr is signed in for this profile, so the "Not in library" filter is offered. */
    val seerrReady: Boolean = false,
) {
    /** The field is empty: the page invites a search. */
    val showsPrompt: Boolean get() = query.isBlank()

    /** The library's groups the chosen filter lists; none under "Studios" or "Not in library". */
    val visibleGroups: List<SearchGroup>
        get() = when (filter) {
            SearchFilter.All -> groups
            SearchFilter.Studios, SearchFilter.NotInLibrary -> emptyList()
            else -> groups.filter { it.kind == filter.kind }
        }

    /**
     * The "Not in your library" group as the filter lists it, always after the library's groups; null when it doesn't show. Movies and
     * Shows narrow it to that kind of title, Studios to the studios alone and People to the people alone; Episodes and Collections hide
     * it. Seerr's people the library found by name are left out. A group with nothing in it doesn't show.
     */
    val seerrGroup: SeerrSearch?
        get() {
            val found = seerr ?: return null
            if (showsPrompt) return null
            if (filter == SearchFilter.Episodes || filter == SearchFilter.Collections) return null
            if (found !is SeerrSearch.Found) return found
            val people = found.people.notFoundInLibrary()
            val shown = when (filter) {
                SearchFilter.Movies -> SeerrSearch.Found(found.titles.filter { it.type == SeerrMediaType.Movie })
                SearchFilter.Shows -> SeerrSearch.Found(found.titles.filter { it.type == SeerrMediaType.Show })
                SearchFilter.Studios -> SeerrSearch.Found(titles = emptyList(), studios = found.studios)
                SearchFilter.People -> SeerrSearch.Found(titles = emptyList(), people = people)
                else -> found.copy(people = people)
            }
            return shown.takeUnless { it.isEmpty }
        }

    // Library search hits carry no TMDB id, so the same person is recognised by name
    private fun List<SeerrCastMember>.notFoundInLibrary(): List<SeerrCastMember> {
        val libraryNames: Set<String> = groups.filter { it.kind == SearchKind.Person }.flatMap { group -> group.results.map { it.title.lowercase() } }.toSet()

        return filterNot { it.name.lowercase() in libraryNames }
    }

    /** The library found nothing, but Seerr's group shows: a line says so above it (issue #14). */
    val libraryNoMatch: Boolean
        get() = !filter.needsSeerr && answered && visibleGroups.isEmpty() && seerrGroup != null

    // A search came back for what is typed, without a failure.
    private val answered: Boolean get() = !showsPrompt && !loading && message == null && searched.isNotEmpty()

    /** The buttons above the results: All, then a kind each. Only shown once something is typed. */
    val chips: List<SearchChip>
        get() = listOf(
            SearchFilter.All to Strings.searchAll,
            SearchFilter.Movies to Strings.searchMovies,
            SearchFilter.Shows to Strings.searchShows,
            SearchFilter.Episodes to Strings.searchEpisodes,
            SearchFilter.People to Strings.searchPeople,
            SearchFilter.Collections to Strings.searchCollections,
            SearchFilter.Studios to Strings.seerrNetworksAndStudios,
            SearchFilter.NotInLibrary to Strings.seerrNotInLibraryChip,
        )
            // What is downloaded is movies and episodes; the rest has nothing to find offline.
            .filter { (filter, _) -> !offline || filter == SearchFilter.All || filter == SearchFilter.Movies || filter == SearchFilter.Episodes }
            .filter { (filter, _) -> !filter.needsSeerr || (seerrReady && !offline) }
            .map { (filter, label) -> SearchChip(filter, label, selected = filter == this.filter) }

    /** A search came back and held nothing in what the filter lists, in the library or from Seerr. */
    val noResults: Boolean get() = answered && visibleGroups.isEmpty() && seerrGroup == null
}

/**
 * Searches the library as the user types, a moment after the last key, and groups what matches. Offline it searches what is
 * downloaded instead, by title, show and cast, and starts over when the app goes offline or comes back.
 */
class SearchViewModel(
    private val library: LibraryRepository,
    private val history: SearchHistory,
    private val connection: ConnectionManager,
    private val offlineMode: OfflineMode,
    private val offlineLibrary: OfflineLibrary,
    private val seerr: SeerrConnection,
    private val seerrRepository: SeerrRepository,
    private val profileSettings: ProfileSettings,
) : ViewModel() {
    private val content = MutableStateFlow(SearchUiState())
    private val failures = MutableStateFlow(SearchFailures())
    private var job: Job? = null
    private var seerrJob: Job? = null
    private val seerrState: StateFlow<SeerrState> = seerr.state

    // The filter a new search starts on: the profile's choice; a filter that needs Seerr is never one
    private val startFilter: StateFlow<SearchFilter> = profileSettings.observe(ProfileSettingDefinitions.SearchStartFilter)
        .map { name -> SearchFilter.entries.firstOrNull { it.name == name && !it.needsSeerr } ?: SearchFilter.All }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SearchFilter.All)

    private val keepsHistory: StateFlow<Boolean> = profileSettings.observe(ProfileSettingDefinitions.KeepSearchHistory).map { it != false }.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private val asksSeerr: StateFlow<Boolean> = profileSettings.observe(ProfileSettingDefinitions.SeerrInSearch).map { it != false }.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val uiState: StateFlow<SearchUiState> = combine(
        content,
        combine(history.entries, keepsHistory) { entries, keeps -> if (keeps) entries else emptyList() },
        connection.sessionEnded(),
        offlineMode.isOffline,
        combine(seerrState, failures, asksSeerr, Texts.language) { seerr, failed, asks, _ -> Triple(seerr, failed, asks) },
    ) { content, history, exit, offline, (seerr, failed, asks) ->
        val ready = seerr is SeerrState.Ready && !offline && asks
        content.copy(
            history = history,
            exit = exit,
            offline = offline,
            seerrReady = ready,
            // Seerr signing out (or the app going offline) takes its group and its filter away at once.
            seerr = (failed.seerr?.let { SeerrSearch.Failed(SeerrMessages.forError(it)) } ?: content.seerr).takeIf { ready },
            message = failed.search?.let { LoadMessages.forError(it) },
            groups = content.groups.map { it.copy(title = it.kind.groupTitle()) },
            filter = if (!ready && content.filter.needsSeerr) SearchFilter.All else content.filter,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState(offline = offlineMode.isOffline.value))

    init {
        // Search opens on the profile's start filter; a filter picked after that is kept, also when the field is cleared.
        viewModelScope.launch {
            startFilter.collect { filter -> if (content.value.searched.isEmpty() && content.value.query.isBlank()) content.update { it.copy(filter = filter) } }
        }
        // Going offline, or coming back, answers the same text from the other place.
        viewModelScope.launch {
            offlineMode.isOffline.drop(1).collect {
                val term = content.value.query.trim()
                if (term.isNotEmpty()) onRetry()
            }
        }
    }

    /** The field changed: searches [text] once the user pauses, and drops any older search still out. */
    fun onQueryChange(text: String) {
        job?.cancel()
        // A Try again still on its way belongs to the old text
        seerrJob?.cancel()
        val term = text.trim()
        if (term.isEmpty()) {
            content.value = SearchUiState(query = text, filter = content.value.filter)
            failures.value = SearchFailures()
            return
        }
        // What was found for the older text stays on screen, dimmed by `loading`, until the new answer replaces it.
        content.update { it.copy(query = text, loading = true) }
        failures.update { it.copy(search = null) }
        job = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            search(term)
        }
    }

    /** A filter button was tapped: the same answer, narrowed to one kind or widened to all. */
    fun onFilter(filter: SearchFilter) {
        content.update { it.copy(filter = filter) }
    }

    /** A match was opened: what was typed is worth finding again. */
    fun onResultOpened() {
        val term = content.value.query
        if (keepsHistory.value) viewModelScope.launch { history.record(term) }
    }

    /** The keyboard's search key. */
    fun onSubmit() = onResultOpened()

    /** A past search was tapped: it runs again, and moves to the front. */
    fun onHistoryPicked(term: String) {
        onQueryChange(term)
    }

    /** The × on one past search. */
    fun onHistoryRemoved(term: String) {
        viewModelScope.launch { history.remove(term) }
    }

    /** "Clear all" on the past searches. */
    fun onHistoryCleared() {
        viewModelScope.launch { history.clear() }
    }

    /** "Clear": empties the field. */
    fun onClear() = onQueryChange("")

    /** "Try again" in the Seerr group: asks Seerr again for the same text, leaving the library's answer alone. */
    fun onSeerrRetry() {
        val term = content.value.searched.ifEmpty { content.value.query.trim() }
        if (term.isEmpty()) return
        seerrJob?.cancel()
        seerrJob = viewModelScope.launch { searchSeerr(term) }
    }

    /** "Try again" after a failure. */
    fun onRetry() {
        val term = content.value.query.trim()
        if (term.isEmpty()) return
        job?.cancel()
        content.update { it.copy(loading = true) }
        failures.update { it.copy(search = null) }
        job = viewModelScope.launch { search(term) }
    }

    private suspend fun search(term: String) {
        seerrJob?.cancel()
        if (offlineMode.isOffline.value) {
            val profile = connection.state.value.profileOrNull()
            val found = if (profile == null) emptyList() else offlineLibrary.search(profile, term)
            content.update { it.copy(loading = false, groups = found.grouped(), searched = term, seerr = null) }
            failures.value = SearchFailures()
            return
        }
        // Seerr is asked alongside the library and answers on its own: the library's groups never wait for it.
        coroutineScope {
            seerrJob = launch { searchSeerr(term) }
            when (val result = library.search(term)) {
                is ApiResult.Success -> {
                    content.update { it.copy(loading = false, groups = result.value.grouped(), searched = term) }
                    failures.update { it.copy(search = null) }
                }

                is ApiResult.Failure -> {
                    content.update { it.copy(loading = false) }
                    failures.update { it.copy(search = result.error) }
                }
            }
        }
    }

    private suspend fun searchSeerr(term: String) {
        if (seerrState.value !is SeerrState.Ready || !asksSeerr.value) {
            content.update { it.copy(seerr = null) }
            failures.update { it.copy(seerr = null) }
            return
        }
        content.update { it.copy(seerr = SeerrSearch.Searching) }
        failures.update { it.copy(seerr = null) }
        val (result, studios) = coroutineScope {
            val titles = async { seerrRepository.search(term) }
            val studios = async { seerrRepository.searchStudios(term) }
            titles.await() to studios.await()
        }
        when (result) {
            is ApiResult.Success -> {
                // A title Seerr knows is in the library is already among the library's groups; studios that didn't come leave the titles be.
                val titles = result.value.titles.filter { it.notInLibrary() }.distinctBy { it.type to it.tmdbId }
                val found = SeerrSearch.Found(titles, (studios as? ApiResult.Success)?.value.orEmpty(), result.value.people.distinctBy { it.id })
                content.update { it.copy(seerr = found) }
            }

            // Signed out of Seerr meanwhile: the group goes, as Seerr does.
            is ApiResult.Failure -> if (result.error == ApiError.Unauthorized) {
                content.update { it.copy(seerr = null) }
            } else {
                failures.update { it.copy(seerr = result.error) }
            }
        }
    }

    private fun List<SearchResult>.grouped(): List<SearchGroup> = SearchKind.entries.mapNotNull { kind ->
        filter { it.kind == kind }.takeIf { it.isNotEmpty() }?.let { SearchGroup(kind, kind.groupTitle(), it) }
    }

    companion object {
        /** How long after the last key a search starts. */
        const val DEBOUNCE_MS = 300L
    }
}

private data class SearchFailures(val search: ApiError? = null, val seerr: ApiError? = null)

private fun SearchKind.groupTitle(): String = when (this) {
    SearchKind.Movie -> Strings.searchMovies
    SearchKind.Show -> Strings.searchShows
    SearchKind.Episode -> Strings.searchEpisodes
    SearchKind.Person -> Strings.searchPeople
    SearchKind.Collection -> Strings.searchCollections
}

private val SearchFilter.kind: SearchKind
    get() = when (this) {
        SearchFilter.Movies -> SearchKind.Movie
        SearchFilter.Shows -> SearchKind.Show
        SearchFilter.Episodes -> SearchKind.Episode
        SearchFilter.People -> SearchKind.Person
        SearchFilter.Collections -> SearchKind.Collection
        SearchFilter.All, SearchFilter.Studios, SearchFilter.NotInLibrary -> error("$this lists no one kind of the library's")
    }
