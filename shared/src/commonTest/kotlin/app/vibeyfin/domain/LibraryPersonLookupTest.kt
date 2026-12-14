package app.vibeyfin.domain

import app.vibeyfin.data.api.ApiError
import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.testing.FakeServer
import app.vibeyfin.testing.Reply
import app.vibeyfin.testing.TestApp
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class LibraryPersonLookupTest {
    private val app: TestApp = TestApp()
    private val people: String = """{"Items":[
        {"Id":"p-other","Name":"Tom Hanks","Type":"Person","ProviderIds":{"Tmdb":"99"}},
        {"Id":"p-tom","Name":"Tom Hanks","Type":"Person","ProviderIds":{"Tmdb":"31"}},
        {"Id":"p-none","Name":"Tom Hardy","Type":"Person"}],"TotalRecordCount":3}"""

    @AfterTest
    fun tearDown() = runTest {
        app.close()
    }

    private suspend fun signedInWithPeople(body: String = people): FakeServer {
        val jellyfin: FakeServer = app.signedIn()
        jellyfin.on("GET", "/Persons") { Reply.json(body) }
        return jellyfin
    }

    @Test
    fun aPersonIsFoundByTheirTmdbIdAmongThoseWithTheSameName() = runTest {
        signedInWithPeople()

        val found: ApiResult<String?> = app.libraryPeople.personByTmdbId("Tom Hanks", 31)

        assertEquals("p-tom", assertIs<ApiResult.Success<String?>>(found).value)
    }

    @Test
    fun aTmdbIdTheLibraryHasNoOneForFindsNobody() = runTest {
        signedInWithPeople()

        val found: ApiResult<String?> = app.libraryPeople.personByTmdbId("Tom Hanks", 7)

        assertEquals(null, assertIs<ApiResult.Success<String?>>(found).value)
    }

    @Test
    fun theTmdbIdsOfEveryoneMatchingATermAreListedLeavingOutPeopleWithoutOne() = runTest {
        signedInWithPeople()

        val ids: ApiResult<Set<Int>> = app.libraryPeople.tmdbIdsMatching("  Tom ")

        assertEquals(setOf(99, 31), assertIs<ApiResult.Success<Set<Int>>>(ids).value)
        assertEquals("Tom", app.jellyfin.requestsTo("GET", "/Persons").single().query["searchTerm"])
    }

    @Test
    fun aServerThatFailsIsAFailureNotAnEmptyAnswer() = runTest {
        val jellyfin: FakeServer = app.signedIn()
        jellyfin.on("GET", "/Persons") { Reply.status(HttpStatusCode.InternalServerError) }

        val found: ApiResult<String?> = app.libraryPeople.personByTmdbId("Tom Hanks", 31)

        assertIs<ApiResult.Failure>(found)
    }

    @Test
    fun withoutASessionTheLookupIsUnauthorized() = runTest {
        val found: ApiResult<Set<Int>> = app.libraryPeople.tmdbIdsMatching("Tom")

        assertEquals(ApiResult.Failure(ApiError.Unauthorized), found)
    }
}
