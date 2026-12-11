package app.vibeyfin.ui.seerr

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.vibeyfin.data.api.ApiError
import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.domain.LibraryPersonLookup
import app.vibeyfin.domain.SeerrRepository
import app.vibeyfin.domain.model.SeerrPersonDetails
import app.vibeyfin.i18n.Texts
import app.vibeyfin.ui.common.Strings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A person's Seerr page, laid out as the library's person page: their picture, name, facts and biography, then their movies and shows. */
data class SeerrPersonUiState(
    /** The person is on their way: the page shows its skeleton. */
    val loading: Boolean = true,
    /** Why the person didn't come; the page offers Try again. */
    val message: String? = null,
    val person: SeerrPersonDetails? = null,
    /** "Acting · Born 9 July 1956 · Concord, California, USA". */
    val facts: List<String> = emptyList(),
    /** Each row is hidden when it is empty. */
    val movies: SeerrRow = SeerrRow(kind = null, title = Strings.collectionMovies),
    val shows: SeerrRow = SeerrRow(kind = null, title = Strings.collectionShows),
    /** Why the credits didn't come; the page still shows the person. */
    val creditsMessage: String? = null,
    /** Said in place of the credits when Seerr lists none. */
    val noCreditsText: String? = null,
    /** The same person in the library, by their TMDB id: the page offers their library page. */
    val libraryPersonId: String? = null,
)

private data class SeerrPersonFailures(val person: ApiError? = null, val credits: ApiError? = null)

/** Who a person on TMDB is and what they were in, from Seerr; and whether the library has them too. */
class SeerrPersonViewModel(
    private val personId: Int,
    private val repository: SeerrRepository,
    private val library: LibraryPersonLookup,
) : ViewModel() {
    private val content = MutableStateFlow(SeerrPersonUiState())
    private val failures = MutableStateFlow(SeerrPersonFailures())

    val uiState: StateFlow<SeerrPersonUiState> = combine(content, failures, Texts.language) { state, failed, _ -> state.localized(failed) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SeerrPersonUiState())

    init {
        load()
    }

    /** Tries again whatever failed: the person, or their credits. */
    fun onRetry() {
        if (content.value.person == null) load() else loadCredits()
    }

    private fun load() {
        content.value = SeerrPersonUiState()
        failures.value = SeerrPersonFailures()
        viewModelScope.launch {
            when (val result = repository.person(personId)) {
                is ApiResult.Success -> {
                    content.update { it.copy(loading = false, person = result.value) }
                    findInLibrary(result.value)
                }

                is ApiResult.Failure -> {
                    content.update { it.copy(loading = false) }
                    failures.update { it.copy(person = result.error) }
                }
            }
        }
        loadCredits()
    }

    // Only a way to another page: when the library can't say, the page simply doesn't offer it
    private suspend fun findInLibrary(person: SeerrPersonDetails) {
        val found = (library.personByTmdbId(person.name, person.id) as? ApiResult.Success)?.value
        content.update { it.copy(libraryPersonId = found) }
    }

    private fun loadCredits() {
        content.update { it.copy(movies = it.movies.copy(loading = true), shows = it.shows.copy(loading = true)) }
        failures.update { it.copy(credits = null) }
        viewModelScope.launch {
            when (val result = repository.personCredits(personId)) {
                is ApiResult.Success -> content.update {
                    it.copy(movies = it.movies.copy(titles = result.value.movies, loading = false), shows = it.shows.copy(titles = result.value.shows, loading = false))
                }

                is ApiResult.Failure -> {
                    content.update { it.copy(movies = it.movies.copy(loading = false), shows = it.shows.copy(loading = false)) }
                    failures.update { it.copy(credits = result.error) }
                }
            }
        }
    }

    private fun SeerrPersonUiState.localized(failed: SeerrPersonFailures): SeerrPersonUiState {
        val details = person
        val creditsCame = !movies.loading && !shows.loading && failed.credits == null
        return copy(
            message = failed.person?.let(SeerrMessages::forError),
            facts = details?.let { listOfNotNull(it.knownFor?.let(Strings::seerrDepartment), Strings.bornOn(it.birthday), it.birthplace, Strings.diedOn(it.deathday)) }.orEmpty(),
            movies = movies.copy(title = Strings.collectionMovies),
            shows = shows.copy(title = Strings.collectionShows),
            creditsMessage = failed.credits?.let(SeerrMessages::forError),
            noCreditsText = details?.takeIf { creditsCame && movies.titles.isEmpty() && shows.titles.isEmpty() }?.let { Strings.seerrPersonNoCredits(it.name) },
        )
    }
}
