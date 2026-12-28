package app.vibeyfin.app.player

import android.graphics.Typeface
import androidx.media3.ui.CaptionStyleCompat
import app.vibeyfin.domain.ProfileSettings
import app.vibeyfin.domain.SubtitlePosition
import app.vibeyfin.ui.playback.PlaybackUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SubtitleStyleTest {
    private fun custom(
        size: Int = 1,
        color: Int = 0,
        background: Int = 0,
        opacity: Int = 100,
        bold: Boolean = false,
        position: SubtitlePosition = SubtitlePosition.Bottom,
    ): SubtitleViewStyle = subtitleStyle(
        PlaybackUiState(
            captionsFollowSystem = false,
            subtitleSize = size,
            subtitleTextColor = color,
            subtitleBackground = background,
            subtitleOpacity = opacity,
            subtitleBold = bold,
            subtitlePosition = position,
        ),
    )

    @Test
    fun `the follow system flag is copied and explicit values are ignored by the view`() {
        assertTrue(subtitleStyle(PlaybackUiState(captionsFollowSystem = true)).followSystem)
        assertEquals(false, custom().followSystem)
    }

    @Test
    fun `size, colour and background map to distinct values`() {
        val sizes = (0..3).map { custom(size = it).sizeFraction }

        assertEquals(sizes.sorted(), sizes)
        assertEquals(4, sizes.toSet().size)
        assertEquals(5, ProfileSettings.SUBTITLE_COLOR_CHOICES.map { custom(color = it).foreground }.toSet().size)

        val none = custom(background = 0)
        val shadow = custom(background = 1)
        val box = custom(background = 2)
        val outline = custom(background = ProfileSettings.SUBTITLE_BACKGROUND_OUTLINE)

        assertEquals(SUBTITLE_TRANSPARENT, none.background)
        assertEquals(CaptionStyleCompat.EDGE_TYPE_NONE, none.edgeType)
        assertEquals(CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW, shadow.edgeType)
        assertEquals(SUBTITLE_BOX, box.background)
        assertEquals(CaptionStyleCompat.EDGE_TYPE_OUTLINE, outline.edgeType)
        assertEquals(SUBTITLE_TRANSPARENT, outline.background)
        assertNotEquals(shadow, box)
    }

    @Test
    fun `opacity lowers only the text's alpha`() {
        val full = custom(opacity = 100).foreground
        val half = custom(opacity = 50).foreground

        assertEquals(0xFF, full ushr 24)
        assertEquals(0x80, half ushr 24)
        assertEquals(full and 0xFFFFFF, half and 0xFFFFFF)
    }

    @Test
    fun `bold picks a bold typeface and the default has none`() {
        assertNull(custom(bold = false).typeface)
        assertEquals(Typeface.DEFAULT_BOLD, custom(bold = true).typeface)
    }

    @Test
    fun `a higher position lifts the subtitles further from the bottom`() {
        val paddings = SubtitlePosition.entries.map { custom(position = it).bottomPaddingFraction }

        assertEquals(paddings.sorted(), paddings)
        assertEquals(3, paddings.toSet().size)
    }
}
