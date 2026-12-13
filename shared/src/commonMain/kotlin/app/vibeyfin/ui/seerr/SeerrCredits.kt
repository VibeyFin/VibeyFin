package app.vibeyfin.ui.seerr

import app.vibeyfin.data.api.ApiError
import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.domain.SeerrRepository
import app.vibeyfin.domain.model.SeerrPersonCredits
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

/** A person's titles from Seerr, as both person pages list them: rows on a phone, a grid of each on a wide screen. */
data class SeerrCreditsUi(
    /** Movies and Shows on Seerr's own page; one "Not in your library" row mixing both on the library's. */
    val rows: List<SeerrRow> = emptyList(),
    /** Why they didn't come; the section offers Try again. */
    val message: String? = null,
) {
    val loading: Boolean get() = rows.any { it.loading }

    /** Seerr answered with nothing to list. */
    val empty: Boolean get() = !loading && message == null && rows.all { it.titles.isEmpty() }
}

/**
 * Loads a person's credits from Seerr for a page, keeping only the titles [keep] lets through: as Movies and Shows, or, with
 * [together], as one row of both under that title.
 */
class SeerrCreditsLoader(
    private val repository: SeerrRepository,
    private val scope: CoroutineScope,
    private val together: (() -> String)? = null,
    private val keep: (SeerrTitle) -> Boolean = { true },
) {
    private val content: MutableStateFlow<Content> = MutableStateFlow(Content())
    private var job: Job? = null

    /** The section, or null while it has nothing to show: not requested for yet, or Seerr signed out. */
    val state: Flow<SeerrCreditsUi?> = combine(content, Texts.language) { shown, _ -> shown.localized() }

    fun load(personId: Int) {
        job?.cancel()
        content.value = Content(requested = true, loading = true)
        job = scope.launch {
            content.value = when (val result = repository.personCredits(personId)) {
                is ApiResult.Success -> Content(requested = true, credits = SeerrPersonCredits(result.value.titles.filter(keep)))
                is ApiResult.Failure -> Content(requested = true, error = result.error)
            }
        }
    }

    /** Stops asking and hides the section, as when the profile turns Seerr off for these pages. */
    fun clear() {
        job?.cancel()
        content.value = Content()
    }

    private data class Content(
        val requested: Boolean = false,
        val loading: Boolean = false,
        val credits: SeerrPersonCredits = SeerrPersonCredits(emptyList()),
        val error: ApiError? = null,
    )

    private fun Content.localized(): SeerrCreditsUi? {
        if (!requested || error == ApiError.Unauthorized) return null
        val rows: List<SeerrRow> = together?.let { title -> listOf(row(title(), credits.titles)) }
            ?: listOf(row(Strings.collectionMovies, credits.movies), row(Strings.collectionShows, credits.shows))

        return SeerrCreditsUi(rows = rows, message = error?.let(SeerrMessages::forError))
    }

    private fun Content.row(title: String, titles: List<SeerrTitle>): SeerrRow = SeerrRow(kind = null, title = title, titles = titles, loading = loading)
}
