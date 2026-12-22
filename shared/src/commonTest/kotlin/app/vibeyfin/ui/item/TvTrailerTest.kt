package app.vibeyfin.ui.item

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TvTrailerTest {
    @Test
    fun aRemoteTrailerIsDropped() {
        val remote: Trailer = Trailer.Remote("https://www.youtube.com/watch?v=abc")

        assertNull(remote.serverHostedOrNull())
    }

    @Test
    fun aServerHostedTrailerIsKept() {
        val local: Trailer = Trailer.Local("trailer-1")

        assertEquals(Trailer.Local("trailer-1"), local.serverHostedOrNull())
    }

    @Test
    fun noTrailerLeavesNothingToShow() {
        val none: Trailer? = null

        assertNull(none.serverHostedOrNull())
    }
}
