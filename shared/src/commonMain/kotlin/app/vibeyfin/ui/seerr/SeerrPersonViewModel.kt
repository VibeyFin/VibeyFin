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

/**
 * The Seerr page of someone the library doesn't have, laid out as the library's person page: their picture, name, facts and
 * biography, then their movies and shows. Someone the library has opens the library's page instead ([openLibraryPerson]).
 */
data class SeerrPersonUiState(
    /** The person is on their way, or the library is being asked for them: the page shows its skeleton. */
    val loading: Boolean = true,
    /** Why the person didn't come; the page offers Try again. */
    val message: String? = null,
    val person: SeerrPersonDetails? = null,
    /** "Acting · Born 9 July 1956 · Concord, California, USA". */
    val facts: List<String> = emptyList(),
    val credits: SeerrCreditsUi = SeerrCreditsUi(),
    /** Said in place of the credits when Seerr lists none. */
    val noCreditsText: String? = null,
    /** The library has them too: the screen opens their library page in this one's place, then calls `onLibraryPersonOpened`. */
    val openLibraryPerson: String? = null,
)

private data class SeerrPersonContent(
    val loading: Boolean = true,
    val person: SeerrPersonDetails? = null,
    val failure: ApiError? = null,
    val openLibraryPerson: String? = null,
)

/** Who a person on TMDB is and what they were in, from Seerr; or, when the library has them, the way to the library's page. */
class SeerrPersonViewModel(
    private val personId: Int,
    private val repository: SeerrRepository,
    private val library: LibraryPersonLookup,
) : ViewModel() {
    private val content: MutableStateFlow<SeerrPersonContent> = MutableStateFlow(SeerrPersonContent())
    private val credits: SeerrCreditsLoader = SeerrCreditsLoader(repository, viewModelScope)

    val uiState: StateFlow<SeerrPersonUiState> = combine(content, credits.state, Texts.language) { shown, listed, _ -> shown.localized(listed ?: SeerrCreditsUi()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SeerrPersonUiState())

    init {
        load()
    }

    /** Tries again whatever failed: the person, or their credits. */
    fun onRetry() {
        if (content.value.person == null) load() else credits.load(personId)
    }

    fun onLibraryPersonOpened() {
        content.update { it.copy(openLibraryPerson = null) }
    }

    private fun load() {
        content.value = SeerrPersonContent()
        credits.load(personId)
        viewModelScope.launch {
            when (val result = repository.person(personId)) {
                is ApiResult.Success -> {
                    val libraryPersonId: String? = findInLibrary(result.value)
                    content.value = SeerrPersonContent(loading = libraryPersonId != null, person = result.value, openLibraryPerson = libraryPersonId)
                }

                is ApiResult.Failure -> content.value = SeerrPersonContent(loading = false, failure = result.error)
            }
        }
    }

    private suspend fun findInLibrary(person: SeerrPersonDetails): String? = (library.personByTmdbId(person.name, person.id) as? ApiResult.Success)?.value

    private fun SeerrPersonContent.localized(listed: SeerrCreditsUi): SeerrPersonUiState = SeerrPersonUiState(
        loading = loading,
        message = failure?.let(SeerrMessages::forError),
        person = person,
        facts = person?.facts().orEmpty(),
        credits = listed,
        noCreditsText = person?.takeIf { listed.empty }?.let { Strings.seerrPersonNoCredits(it.name) },
        openLibraryPerson = openLibraryPerson,
    )
}

private fun SeerrPersonDetails.facts(): List<String> = listOfNotNull(knownFor?.let(Strings::seerrDepartment), Strings.bornOn(birthday), birthplace, Strings.diedOn(deathday))
