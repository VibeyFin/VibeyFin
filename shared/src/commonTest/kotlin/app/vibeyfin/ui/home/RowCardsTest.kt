package app.vibeyfin.ui.home

import app.vibeyfin.domain.CardSize
import app.vibeyfin.domain.RowArtwork
import app.vibeyfin.domain.RowLook
import app.vibeyfin.domain.model.ItemKind
import app.vibeyfin.domain.model.MediaItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RowCardsTest {
    private val item = MediaItem(
        id = "m1", title = "Film", kind = ItemKind.Movie, isFolder = false, year = 2020, runtimeMinutes = 100, genres = emptyList(), overview = null,
        rating = 7.84, ageRating = null, seriesName = null, seasonNumber = null, episodeNumber = null, posterAspectRatio = 2f / 3f,
        posterUrl = "poster", backdropUrl = "backdrop", landscapeUrl = "thumb", runtimeMs = 100_000, resumePositionMs = 25_000, played = true,
    )

    @Test
    fun eachArtworkPicksItsPictureAndAWidePictureFallsBack() {
        assertEquals("poster", item.cardPicture(RowArtwork.Poster).url)
        assertEquals("backdrop", item.cardPicture(RowArtwork.Landscape).url)
        assertEquals("thumb", item.cardPicture(RowArtwork.Thumb).url)
        assertEquals("backdrop", item.copy(landscapeUrl = null).cardPicture(RowArtwork.Thumb).url)
        assertEquals("poster", item.copy(backdropUrl = null, landscapeUrl = null).cardPicture(RowArtwork.Landscape).url)
        assertEquals(2f / 3f, item.copy(backdropUrl = null, landscapeUrl = null).cardPicture(RowArtwork.Landscape).aspectRatio)
    }

    @Test
    fun aLoadingCardHasNoPictureButTheShapeOfTheRowsArtwork() {
        val placeholder: MediaItem = item.copy(posterUrl = null, backdropUrl = null, landscapeUrl = null)

        assertEquals(2f / 3f, placeholder.placeholderPicture(RowArtwork.Poster).aspectRatio)
        assertEquals(16f / 9f, placeholder.placeholderPicture(RowArtwork.Landscape).aspectRatio)
        assertEquals(16f / 9f, placeholder.placeholderPicture(RowArtwork.Thumb).aspectRatio)
        assertNull(placeholder.placeholderPicture(RowArtwork.Thumb).url)
    }

    @Test
    fun todaysLookShowsTheTitleProgressAndWatchedOnly() {
        val marks: CardMarks = RowLook().marks(item, downloadedIds = setOf("m1"))

        assertTrue(marks.showsTitle)
        assertEquals(0.25f, marks.progress)
        assertTrue(marks.watched)
        assertFalse(marks.downloaded)
        assertNull(marks.rating)
    }

    @Test
    fun aLookCanShowDownloadsAndRatingAndHideTheRest() {
        val marks: CardMarks = RowLook(titles = false, progress = false, watched = false, downloaded = true, rating = true).marks(item, setOf("m1"))

        assertEquals(CardMarks(showsTitle = false, progress = null, watched = false, downloaded = true, rating = "★ 7.8"), marks)
    }

    @Test
    fun wideAndLargeCardsAreWider() {
        assertEquals(1f, RowLook().widthScale)
        assertEquals(1.6f * 1.3f, RowLook(artwork = RowArtwork.Landscape, size = CardSize.Large).widthScale)
    }
}
