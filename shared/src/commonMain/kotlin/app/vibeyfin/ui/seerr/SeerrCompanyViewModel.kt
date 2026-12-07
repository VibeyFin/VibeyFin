package app.vibeyfin.ui.seerr

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.vibeyfin.data.api.ApiError
import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.domain.SeerrRepository
import app.vibeyfin.domain.model.SeerrCompany
import app.vibeyfin.domain.model.SeerrCompanyKind
import app.vibeyfin.domain.model.SeerrCompanyPage
import app.vibeyfin.domain.model.SeerrTitle
import app.vibeyfin.i18n.Texts
import app.vibeyfin.ui.common.Strings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** A studio's or network's page, laid out as a person's: its logo and name, what Seerr says of it, then a grid of its titles. */
data class SeerrCompanyUiState(
    /** The first page is on its way: the page shows its skeleton. */
    val loading: Boolean = true,
    /** Why the first page didn't come; the page offers Try again. */
    val message: String? = null,
    val company: SeerrCompany? = null,
    /** "Studio · Burbank, California". */
    val facts: List<String> = emptyList(),
    /** Its description, when Seerr has one. */
    val about: String? = null,
    /** "Movies" over a studio's grid, "Shows" over a network's. */
    val titlesTitle: String = "",
    val titles: List<SeerrTitle> = emptyList(),
    /** Seerr has more pages: the grid asks for the next as its end comes into view. */
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false,
    /** A later page didn't come: what is shown stays, and the end of the grid offers Try again for that page alone. */
    val loadMoreFailed: Boolean = false,
    /** Said in place of the grid when Seerr lists nothing for it. */
    val emptyText: String? = null,
)

/** A studio's movies or a network's shows from Seerr's discover, a page at a time. */
class SeerrCompanyViewModel(
    private val kind: SeerrCompanyKind,
    private val companyId: Int,
    private val repository: SeerrRepository,
) : ViewModel() {
    private val content = MutableStateFlow(SeerrCompanyUiState())
    private val failure = MutableStateFlow<ApiError?>(null)
    private val cursor = PageCursor()
    private val page = MutableStateFlow<SeerrCompanyPage?>(null)

    val uiState: StateFlow<SeerrCompanyUiState> = combine(content, page, failure, Texts.language) { state, shown, error, _ -> state.localized(shown, error) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SeerrCompanyUiState())

    init {
        load()
    }

    /** Try again: the first page when it never came, otherwise the page that failed. */
    fun onRetry() {
        if (cursor.page == 0) {
            content.update { it.copy(loading = true) }
            failure.value = null
        }
        load()
    }

    /** The grid came near its end: the next page, if there is one. */
    fun onLoadMore() {
        if (cursor.canLoadMore(blocked = failure.value != null || content.value.loadMoreFailed)) load()
    }

    private fun load() {
        cursor.start(viewModelScope) {
            content.update { it.copy(loadingMore = cursor.page > 0, loadMoreFailed = false) }
            when (val result = repository.company(kind, companyId, cursor.page + 1)) {
                is ApiResult.Success -> {
                    cursor.reached(result.value.titles.page, result.value.titles.totalPages)
                    page.value = result.value
                    content.update { state ->
                        state.copy(
                            loading = false,
                            loadingMore = false,
                            hasMore = cursor.hasMore,
                            titles = (state.titles + result.value.titles.titles).distinctBy { it.type to it.tmdbId },
                        )
                    }
                }

                // A later page failing leaves what is shown; the first one failing is the page's error state.
                is ApiResult.Failure -> {
                    if (cursor.page == 0) failure.value = result.error
                    content.update { if (cursor.page == 0) it.copy(loading = false, loadingMore = false) else it.copy(loadingMore = false, loadMoreFailed = true) }
                }
            }
        }
    }

    private fun SeerrCompanyUiState.localized(shown: SeerrCompanyPage?, error: ApiError?): SeerrCompanyUiState {
        shown ?: return copy(message = error?.let(SeerrMessages::forError))
        val word = if (kind == SeerrCompanyKind.Studio) Strings.seerrStudio else Strings.seerrNetwork
        return copy(
            message = null,
            company = shown.company,
            facts = listOfNotNull(word, shown.headquarters),
            about = shown.description,
            titlesTitle = if (kind == SeerrCompanyKind.Studio) Strings.collectionMovies else Strings.collectionShows,
            emptyText = if (titles.isEmpty() && !loading) Strings.seerrCompanyEmpty(shown.company.name) else null,
        )
    }
}
