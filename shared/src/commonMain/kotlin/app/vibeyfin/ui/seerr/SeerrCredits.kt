package app.vibeyfin.ui.seerr

import app.vibeyfin.data.api.ApiError
import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.domain.SeerrRepository
import app.vibeyfin.domain.model.SeerrTitle
import app.vibeyfin.i18n.Texts
import app.vibeyfin.ui.common.Strings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A person's movies and shows from Seerr, as both person pages list them: rows on a phone, a grid on a wide screen. */
data class SeerrCreditsUi(
    /** Over the two, when the page has other titles before them: "Not in your library". */
    val heading: String? = null,
    val movies: SeerrRow = SeerrRow(kind = null, title = Strings.collectionMovies),
    val shows: SeerrRow = SeerrRow(kind = null, title = Strings.collectionShows),
    /** Why they didn't come; the section offers Try again. */
    val message: String? = null,
) {
    val loading: Boolean get() = movies.loading || shows.loading

    /** Seerr answered with nothing to list. */
    val empty: Boolean get() = !loading && message == null && movies.titles.isEmpty() && shows.titles.isEmpty()
}

/** Loads a person's credits from Seerr for a page, keeping only the titles [keep] lets through. */
class SeerrCreditsLoader(
    private val repository: SeerrRepository,
    private val scope: CoroutineScope,
    private val heading: () -> String? = { null },
    private val keep: (SeerrTitle) -> Boolean = { true },
) {
    private val content = MutableStateFlow(Content())
    private var job: Job? = null

    /** The section, or null while it has nothing to show: not asked for yet, or Seerr signed out. */
    val state: Flow<SeerrCreditsUi?> = combine(content, Texts.language) { shown, _ -> shown.localized() }

    fun load(personId: Int) {
        job?.cancel()
        content.value = Content(asked = true, loading = true)
        job = scope.launch {
            content.value = when (val result = repository.personCredits(personId)) {
                is ApiResult.Success -> Content(asked = true, movies = result.value.movies.filter(keep), shows = result.value.shows.filter(keep))
                is ApiResult.Failure -> Content(asked = true, error = result.error)
            }
        }
    }

    /** Stops asking and hides the section, as when the profile turns Seerr off for these pages. */
    fun clear() {
        job?.cancel()
        content.value = Content()
    }

    private data class Content(
        val asked: Boolean = false,
        val loading: Boolean = false,
        val movies: List<SeerrTitle> = emptyList(),
        val shows: List<SeerrTitle> = emptyList(),
        val error: ApiError? = null,
    )

    private fun Content.localized(): SeerrCreditsUi? {
        if (!asked || error == ApiError.Unauthorized) return null
        return SeerrCreditsUi(
            heading = heading(),
            movies = SeerrRow(kind = null, title = Strings.collectionMovies, titles = movies, loading = loading),
            shows = SeerrRow(kind = null, title = Strings.collectionShows, titles = shows, loading = loading),
            message = error?.let(SeerrMessages::forError),
        )
    }
}
