package app.vibeyfin.data.seerr

import app.vibeyfin.data.api.ApiError
import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.testing.FakeJellyfin
import app.vibeyfin.testing.Reply
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class SeerrApiTest {
    private val network = FakeJellyfin()
    private val seerr = network.server("http://seerr:5055")

    @Test
    fun searchTermsArePercentEncodedStrictlyAsSeerrInsists() {
        assertEquals("living%20dead", seerrQueryEncode("living dead"))
        assertEquals("ocean%27s%2011", seerrQueryEncode("ocean's 11"))
        assertEquals("am%C3%A9lie", seerrQueryEncode("amélie"))
        assertEquals("a-b_c.d~e", seerrQueryEncode("a-b_c.d~e"))
        assertEquals("%2B%26%3D%3F%2F", seerrQueryEncode("+&=?/"))
    }

    @Test
    fun theSessionIsReadFromItsCookieOnly() {
        assertEquals("s%3Aabc.def", SeerrApi.sessionCookie("connect.sid=s%3Aabc.def; Path=/; HttpOnly; SameSite=Lax"))
        assertNull(SeerrApi.sessionCookie("other=1; Path=/"))
        assertNull(SeerrApi.sessionCookie("connect.sid=; Path=/"))
    }

    @Test
    fun aSignInHandsBackTheSessionWhichLaterCallsSendAsACookie() = runTest {
        seerr.on("POST", "/api/v1/auth/jellyfin/quickconnect/authenticate") {
            Reply(HttpStatusCode.OK, """{"id":7,"displayName":"Alex","jellyfinUserId":"u1","permissions":32}""", "application/json", mapOf(HttpHeaders.SetCookie to "connect.sid=s%3Axyz; Path=/; HttpOnly"))
        }
        seerr.on("GET", "/api/v1/auth/me", Reply.json("""{"id":7}"""))
        val api = network.seerrFactory.create("http://seerr:5055")

        val signIn = assertIs<ApiResult.Success<SeerrSignIn>>(api.quickConnectAuthenticate("secret-1")).value
        api.withSession(signIn.session).me()

        assertEquals("s%3Axyz", signIn.session)
        assertEquals("u1", signIn.user.jellyfinUserId)
        assertEquals("""{"secret":"secret-1"}""", network.requestsTo("POST", "/api/v1/auth/jellyfin/quickconnect/authenticate").single().body)
        assertEquals("connect.sid=s%3Axyz", network.requestsTo("GET", "/api/v1/auth/me").single().cookie)
        // Seerr is never sent the Jellyfin header.
        assertNull(network.requestsTo("GET", "/api/v1/auth/me").single().authorization)
    }

    @Test
    fun aSignInWithoutASessionCookieIsABadResponse() = runTest {
        seerr.on("POST", "/api/v1/auth/jellyfin", Reply.json("""{"id":7}"""))

        val result = network.seerrFactory.create("http://seerr:5055").signInWithPassword("Alex", "pw")

        assertEquals(ApiResult.Failure(ApiError.BadResponse), result)
    }

    @Test
    fun aSeerr401IsNeverReportedAsARejectedJellyfinToken() = runTest {
        val reported = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { network.unauthorized.tokens.collect { reported += it } }
        seerr.on("GET", "/api/v1/auth/me", Reply.status(HttpStatusCode.Unauthorized))

        val result = network.seerrFactory.create("http://seerr:5055", session = "old").me()

        assertEquals(ApiResult.Failure(ApiError.Unauthorized), result)
        assertEquals(emptyList(), reported)
    }

    @Test
    fun aMovieNamesItsCollectionAndStudiosAndAShowItsNetworks() = runTest {
        seerr.on(
            "GET",
            "/api/v1/movie/120",
            Reply.json(
                """{"id":120,"collection":{"id":119,"name":"The Ring Collection","posterPath":"/p.jpg","backdropPath":"/b.jpg"},
            "productionCompanies":[{"id":12,"name":"New Line Cinema","originCountry":"US","logoPath":"/l.png"},{"id":11,"name":"WingNut Films","logoPath":null}]}""",
            ),
        )
        seerr.on("GET", "/api/v1/tv/1399", Reply.json("""{"id":1399,"networks":[{"id":49,"name":"HBO","originCountry":"US","logoPath":"/h.png"}]}"""))
        val api = network.seerrFactory.create("http://seerr:5055")

        val movie = assertIs<ApiResult.Success<SeerrMovieDto>>(api.movie(120)).value
        val show = assertIs<ApiResult.Success<SeerrTvDto>>(api.show(1399)).value

        assertEquals(SeerrCollectionRefDto(119, "The Ring Collection", "/p.jpg", "/b.jpg"), movie.collection)
        assertEquals(listOf(SeerrCompanyDto(12, "New Line Cinema", "/l.png"), SeerrCompanyDto(11, "WingNut Films", null)), movie.productionCompanies)
        assertEquals(listOf(SeerrCompanyDto(49, "HBO", "/h.png")), show.networks)
    }

    @Test
    fun aCollectionComesWithItsMoviesAndAStudioOrNetworkWithAPageOfItsTitles() = runTest {
        seerr.on(
            "GET",
            "/api/v1/collection/119",
            Reply.json(
                """{"id":119,"name":"The Ring Collection","overview":"Three films.","posterPath":"/p.jpg","backdropPath":"/b.jpg",
            "parts":[{"id":121,"mediaType":"movie","title":"Two","releaseDate":"2002-12-18"},{"id":120,"mediaType":"movie","title":"One","releaseDate":"2001-12-18","mediaInfo":{"status":5}}]}""",
            ),
        )
        seerr.on(
            "GET",
            "/api/v1/discover/movies/studio/12",
            Reply.json(
                """{"page":2,"totalPages":23,"totalResults":444,
            "studio":{"id":12,"name":"New Line Cinema","originCountry":"US","description":"","headquarters":"Burbank, California","logoPath":"/l.png"},
            "results":[{"id":120,"mediaType":"movie","title":"One"}]}""",
            ),
        )
        seerr.on(
            "GET",
            "/api/v1/discover/tv/network/49",
            Reply.json(
                """{"page":1,"totalPages":20,"network":{"id":49,"name":"HBO","headquarters":"New York City, New York","logoPath":"/h.png"},
            "results":[{"id":1399,"mediaType":"tv","name":"Thrones"}]}""",
            ),
        )
        val api = network.seerrFactory.create("http://seerr:5055")

        val collection = assertIs<ApiResult.Success<SeerrCollectionDto>>(api.collection(119)).value
        val studio = assertIs<ApiResult.Success<SeerrCompanyPageDto>>(api.studioTitles(12, page = 2)).value
        val channel = assertIs<ApiResult.Success<SeerrCompanyPageDto>>(api.networkTitles(49)).value

        assertEquals(listOf(121, 120), collection.parts.map { it.id })
        assertEquals("Three films.", collection.overview)
        assertEquals(5, collection.parts[1].mediaInfo?.status)
        assertEquals("2", network.requestsTo("GET", "/api/v1/discover/movies/studio/12").single().query["page"])
        assertEquals(SeerrCompanyDetailsDto(12, "New Line Cinema", "/l.png", "Burbank, California", ""), studio.studio)
        assertEquals(23, studio.totalPages)
        assertEquals(listOf(120), studio.results.map { it.id })
        assertEquals("HBO", channel.network?.name)
        assertEquals(listOf("Thrones"), channel.results.map { it.name })
    }

    @Test
    fun aPersonComesWithTheirDetailsAndTheirCreditsAsCastAndCrew() = runTest {
        seerr.on(
            "GET",
            "/api/v1/person/31",
            Reply.json(
                """{"id":31,"name":"Tom Hanks","birthday":"1956-07-09","deathday":null,"knownForDepartment":"Acting","alsoKnownAs":[],"gender":2,
            "biography":"An actor.","popularity":40.1,"placeOfBirth":"Concord, California, USA","profilePath":"/t.jpg","adult":false,"imdbId":"nm0000158"}""",
            ),
        )
        seerr.on(
            "GET",
            "/api/v1/person/31/combined_credits",
            Reply.json(
                """{"id":31,
            "cast":[{"id":13,"mediaType":"movie","title":"Forrest Gump","releaseDate":"1994-06-23","posterPath":"/f.jpg","voteCount":28000,"character":"Forrest","creditId":"a","adult":false,"mediaInfo":{"status":5,"jellyfinMediaId":"jf-13"}}],
            "crew":[{"id":4613,"mediaType":"tv","name":"Band of Brothers","firstAirDate":"2001-09-09","voteCount":3500,"department":"Production","job":"Executive Producer","creditId":"b","adult":false}]}""",
            ),
        )
        val api = network.seerrFactory.create("http://seerr:5055")

        val person = assertIs<ApiResult.Success<SeerrPersonDto>>(api.person(31)).value
        val credits = assertIs<ApiResult.Success<SeerrCombinedCreditsDto>>(api.personCredits(31)).value

        assertEquals(SeerrPersonDto(31, "Tom Hanks", "1956-07-09", null, "Acting", "An actor.", "Concord, California, USA", "/t.jpg"), person)
        assertEquals(listOf(13), credits.cast.map { it.id })
        assertEquals(28000, credits.cast.single().voteCount)
        assertEquals(5, credits.cast.single().mediaInfo?.status)
        assertEquals(listOf("Band of Brothers"), credits.crew.map { it.name })
        assertEquals("tv", credits.crew.single().mediaType)
    }
}
