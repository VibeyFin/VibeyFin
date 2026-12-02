package app.vibeyfin.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerChoicesTest {
    @Test
    fun aSavedCodeReadsAsItsEntryAndAnUnknownOneAsTheDefault() {
        assertEquals(VideoFit.Zoom, storedChoice(2, VideoFit.Fit))
        assertEquals(VideoFit.Fit, storedChoice(9, VideoFit.Fit))
        assertEquals(SubtitlePosition.Bottom, storedChoice(null, SubtitlePosition.Bottom))
        assertEquals(listOf(0, 1), storedCodes<UpNextTiming>())
    }

    @Test
    fun eachWayToSeekSaysWhatItShows() {
        assertEquals(
            listOf(true to true, true to false, false to true, false to false),
            SeekControls.entries.map { it.skipButtons to it.doubleTap },
        )
    }
}
