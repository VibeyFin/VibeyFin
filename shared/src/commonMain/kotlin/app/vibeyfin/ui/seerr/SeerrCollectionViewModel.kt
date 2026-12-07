package app.vibeyfin.ui.seerr

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.vibeyfin.data.api.ApiError
import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.domain.RequestOutcome
import app.vibeyfin.domain.SeerrConnection
import app.vibeyfin.domain.SeerrRepository
import app.vibeyfin.domain.SeerrState
import app.vibeyfin.domain.model.RequestState
import app.vibeyfin.domain.model.SeerrCollection
import app.vibeyfin.domain.model.SeerrMediaType
import app.vibeyfin.domain.model.SeerrPermissions
import app.vibeyfin.domain.model.SeerrQuality
import app.vibeyfin.domain.model.SeerrTitle
import app.vibeyfin.i18n.Texts
import app.vibeyfin.ui.common.Strings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A collection's Seerr page: the library collection page's header and rows, with each movie's Seerr state and one request for the missing ones. */
data class SeerrCollectionUiState(
    /** The collection is being read: the page shows its skeleton. */
    val loading: Boolean = true,
    /** The collection couldn't be read; the page offers Try again. */
    val message: String? = null,
    val name: String = "",
    val overview: String? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    /** "3 movies · 1 in your library". */
    val facts: List<String> = emptyList(),
    /** The heading over its movies, as the library collection page heads its groups. */
    val partsTitle: String = "",
    /** Its movies, oldest first. */
    val parts: List<SeerrTitle> = emptyList(),
    /** "Request 2 missing movies"; quiet once nothing is left to ask for, or when the profile may not request. */
    val primary: SeerrPrimary? = null,
    /** The request is on its way: the button shows a spinner and ignores taps. */
    val sending: Boolean = false,
    /** The request sheet, for a profile that may choose the quality or 4K. */
    val picker: SeerrSeasonPicker? = null,
    val notice: SeerrNotice? = null,
)

/** What the last request asked for, kept so Try again sends it once more. */
private data class MissingAttempt(val is4k: Boolean, val quality: SeerrQuality?)

/**
 * A TMDB collection on Seerr. "Request missing" asks for every movie nobody has asked for yet, one request each, in the quality the
 * profile may choose; it stops at the first refusal and says why. A request is a write: it is never repeated by itself.
 */
class SeerrCollectionViewModel(
    private val collectionId: Int,
    private val repository: SeerrRepository,
    private val seerr: SeerrConnection,
) : ViewModel() {
    private val content = MutableStateFlow(SeerrCollectionUiState())
    private val failure = MutableStateFlow<ApiError?>(null)
    private val qualities = SeerrQualities(repository, SeerrMediaType.Movie)

    private val loaded = MutableStateFlow<SeerrCollection?>(null)
    private var chosenProfile: Int? = null
    private var lastAttempt: MissingAttempt? = null

    val uiState: StateFlow<SeerrCollectionUiState> = combine(content, loaded, failure, Texts.language) { state, _, error, _ -> state.localized(error) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SeerrCollectionUiState())

    init {
        load(showSkeleton = true)
    }

    /** Try again after the collection couldn't be read. */
    fun onRetry(): Unit = load(showSkeleton = true)

    /** The primary button: sends at once, or opens the sheet when the profile may choose the quality or 4K. */
    fun onRequestMissing() {
        if (content.value.sending || loaded.value == null) return
        val is4k = missing(is4k = false).isEmpty() && offers4k()
        if (!choosesQuality() && !offers4k()) {
            send(MissingAttempt(is4k = false, quality = null))
            return
        }
        openPicker(is4k)
    }

    /** Standard or 4K in the sheet. */
    fun onPickerQuality(is4k: Boolean): Unit = openPicker(is4k)

    /** A quality profile in the sheet. */
    fun onPickerProfile(id: Int) {
        chosenProfile = id
        refreshPicker()
    }

    fun onPickerConfirm() {
        val picker = content.value.picker?.takeIf { it.canConfirm } ?: return
        send(MissingAttempt(picker.is4k, qualities.choice(picker.is4k, chosenProfile)))
    }

    fun onPickerDismiss() {
        content.update { it.copy(picker = null) }
    }

    /** "Try again" on a request that failed: the movies still missing, asked for as before. */
    fun onRetryRequest() {
        send(lastAttempt ?: return)
    }

    fun onNoticeShown() {
        content.update { it.copy(notice = null) }
    }

    private fun openPicker(is4k: Boolean) {
        chosenProfile = null
        content.update { it.copy(picker = picker(is4k)) }
        if (choosesQuality()) qualities.load(viewModelScope, is4k, ::refreshPicker)
    }

    private fun refreshPicker() {
        content.update { state -> state.copy(picker = state.picker?.let { picker(it.is4k) }) }
    }

    private fun send(attempt: MissingAttempt) {
        val asked = missing(attempt.is4k)
        if (content.value.sending || asked.isEmpty()) return
        lastAttempt = attempt
        content.update { it.copy(sending = true) }
        viewModelScope.launch {
            var sent = 0
            var problem: SeerrNotice? = null
            for (part in asked) {
                val outcome = repository.request(SeerrMediaType.Movie, part.tmdbId, is4k = attempt.is4k, quality = attempt.quality)
                if (outcome is RequestOutcome.Sent) {
                    sent++
                } else if (outcome != RequestOutcome.AlreadyRequested) {
                    // A quota, a missing permission or Seerr out of reach would refuse the rest the same way
                    problem = outcome.problemNotice(SeerrMediaType.Movie)
                    break
                }
            }
            val notice = problem ?: if (sent > 0) SeerrNotice(Strings.seerrRequestedMovies(sent)) else SeerrNotice(SeerrMessages.ALREADY_REQUESTED, failure = true)
            content.update { it.copy(sending = false, picker = null, notice = notice) }
            load(showSkeleton = false)
        }
    }

    private fun load(showSkeleton: Boolean) {
        if (showSkeleton) {
            content.update { it.copy(loading = true) }
            failure.value = null
        }
        viewModelScope.launch {
            when (val result = repository.collection(collectionId)) {
                is ApiResult.Success -> {
                    loaded.value = result.value
                    failure.value = null
                    content.update { it.copy(loading = false) }
                }

                is ApiResult.Failure -> {
                    if (loaded.value == null) failure.value = result.error
                    content.update { it.copy(loading = false) }
                }
            }
        }
    }

    private fun SeerrCollectionUiState.localized(error: ApiError?): SeerrCollectionUiState {
        val shown = loaded.value ?: return copy(message = error?.let(SeerrMessages::forError))
        val inLibrary = shown.parts.count { it.state == RequestState.Available || it.state == RequestState.PartlyAvailable }
        return copy(
            message = null,
            name = shown.name,
            overview = shown.overview,
            posterUrl = shown.posterUrl,
            backdropUrl = shown.backdropUrl,
            facts = listOfNotNull(Strings.collectionMovieCount(shown.parts.size), inLibrary.takeIf { it > 0 }?.let(Strings::seerrCollectionInLibrary)),
            partsTitle = Strings.collectionMovies,
            parts = shown.parts,
            primary = primary(),
            picker = picker?.let { picker(it.is4k) },
        )
    }

    private fun primary(): SeerrPrimary {
        val missing = missing(is4k = false).size.takeIf { it > 0 } ?: missing(is4k = true).size.takeIf { offers4k() && it > 0 }
        return if (missing == null) SeerrPrimary(Strings.seerrCollectionNothingMissing, enabled = false) else SeerrPrimary(Strings.seerrRequestMissingMovies(missing), enabled = mayRequest())
    }

    private fun picker(is4k: Boolean): SeerrSeasonPicker {
        val count = missing(is4k).size
        val shown = loaded.value
        return SeerrSeasonPicker(
            title = Strings.seerrRequest,
            subtitle = shown?.let { Strings.seerrPickerMovieSubtitle(it.name, Strings.collectionMovieCount(it.parts.size)) }.orEmpty(),
            showsSeasons = false,
            qualities = if (choosesQuality()) qualities.rows(is4k, chosenProfile) else emptyList(),
            qualitiesLoading = qualities.isLoading(is4k),
            allMissing = true,
            offer4k = offers4k(),
            is4k = is4k,
            seasons = emptyList(),
            confirmLabel = Strings.seerrRequestMovieCount(count),
            canConfirm = count > 0,
        )
    }

    // Nobody asked for it in that quality, or the request was declined.
    private fun missing(is4k: Boolean): List<SeerrTitle> = loaded.value?.parts.orEmpty().filter {
        val state = if (is4k) it.state4k else it.state
        state == RequestState.NotRequested || state == RequestState.Declined
    }

    private fun ready(): SeerrState.Ready? = seerr.state.value as? SeerrState.Ready

    private fun permissions(): SeerrPermissions? = ready()?.user?.permissions

    private fun mayRequest(): Boolean = permissions()?.canRequest(SeerrMediaType.Movie) != false

    private fun choosesQuality(): Boolean = permissions()?.canChooseQuality == true

    private fun offers4k(): Boolean {
        val ready = ready() ?: return false
        return ready.features.has4k(SeerrMediaType.Movie) && ready.user.permissions.canRequest4k(SeerrMediaType.Movie)
    }
}
