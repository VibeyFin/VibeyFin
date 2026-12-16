package app.vibeyfin.app.player

import android.content.Context
import android.graphics.Typeface
import android.view.accessibility.CaptioningManager
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import app.vibeyfin.domain.ProfileSettings
import app.vibeyfin.domain.SubtitlePosition
import app.vibeyfin.ui.playback.PlaybackUiState

// Caption colors over video, not brand tokens
internal const val SUBTITLE_WHITE = 0xFFFFFFFF.toInt()
internal const val SUBTITLE_YELLOW = 0xFFFFEB3B.toInt()
internal const val SUBTITLE_LIGHT_BLUE = 0xFF8FD3FF.toInt()
internal const val SUBTITLE_GREEN = 0xFF8CF29A.toInt()
internal const val SUBTITLE_PINK = 0xFFFF9AD5.toInt()
internal const val SUBTITLE_BOX = 0xB3000000.toInt()
internal const val SUBTITLE_SHADOW = 0xFF000000.toInt()
internal const val SUBTITLE_TRANSPARENT = 0x00000000

/** Subtitle text size as a fraction of the player height, for sizes S, M, L, XL. */
internal val SUBTITLE_SIZE_FRACTIONS = floatArrayOf(0.04f, 0.0533f, 0.07f, 0.09f)
private val SUBTITLE_COLORS = intArrayOf(SUBTITLE_WHITE, SUBTITLE_YELLOW, SUBTITLE_LIGHT_BLUE, SUBTITLE_GREEN, SUBTITLE_PINK)

// The gap under the subtitles as a fraction of the player height, for the positions bottom, raised and high

// The values of the Subtitle background setting (see PlaybackUiState.subtitleBackground)
private const val BACKGROUND_SHADOW = 1
private const val BACKGROUND_BOX = 2
private const val FULL_ALPHA = 255
private const val PERCENT = 100

/**
 * What the subtitle view should show. [followSystem] means the OS caption settings win and the other
 * values are unused.
 */
internal data class SubtitleViewStyle(
    val followSystem: Boolean,
    val sizeFraction: Float,
    val foreground: Int,
    val background: Int,
    val edgeType: Int,
    val edgeColor: Int,
    val typeface: Typeface?,
    val bottomPaddingFraction: Float,
)

internal fun subtitleStyle(state: PlaybackUiState): SubtitleViewStyle {
    val background: Int = state.subtitleBackground
    val color: Int = SUBTITLE_COLORS[state.subtitleTextColor.coerceIn(0, SUBTITLE_COLORS.lastIndex)]
    val alpha: Int = (FULL_ALPHA * state.subtitleOpacity.coerceIn(0, PERCENT) + PERCENT / 2) / PERCENT
    val edgeType: Int = when (background) {
        BACKGROUND_SHADOW -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
        ProfileSettings.SUBTITLE_BACKGROUND_OUTLINE -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
        else -> CaptionStyleCompat.EDGE_TYPE_NONE
    }

    return SubtitleViewStyle(
        followSystem = state.captionsFollowSystem,
        sizeFraction = SUBTITLE_SIZE_FRACTIONS[state.subtitleSize.coerceIn(0, SUBTITLE_SIZE_FRACTIONS.lastIndex)],
        foreground = (alpha shl 24) or (color and 0xFFFFFF),
        background = if (background == BACKGROUND_BOX) SUBTITLE_BOX else SUBTITLE_TRANSPARENT,
        edgeType = edgeType,
        edgeColor = SUBTITLE_SHADOW,
        typeface = if (state.subtitleBold) Typeface.DEFAULT_BOLD else null,
        bottomPaddingFraction = bottomPaddingFor(state.subtitlePosition),
    )
}

internal fun SubtitleView.apply(style: SubtitleViewStyle) {
    if (style.followSystem) {
        val captioning = context.getSystemService(Context.CAPTIONING_SERVICE) as CaptioningManager

        setApplyEmbeddedStyles(true)
        setStyle(CaptionStyleCompat.createFromCaptionStyle(captioning.userStyle))
        setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * captioning.fontScale)
        setBottomPaddingFraction(SubtitleView.DEFAULT_BOTTOM_PADDING_FRACTION)
    } else {
        // The user chose explicit colors, so a subtitle's own styling must not override them
        setApplyEmbeddedStyles(false)
        setStyle(
            CaptionStyleCompat(
                style.foreground,
                style.background,
                SUBTITLE_TRANSPARENT,
                style.edgeType,
                style.edgeColor,
                style.typeface,
            ),
        )
        setFractionalTextSize(style.sizeFraction)
        setBottomPaddingFraction(style.bottomPaddingFraction)
    }
}

private fun bottomPaddingFor(position: SubtitlePosition): Float = when (position) {
    SubtitlePosition.Bottom -> SubtitleView.DEFAULT_BOTTOM_PADDING_FRACTION
    SubtitlePosition.Raised -> SUBTITLE_RAISED_PADDING
    SubtitlePosition.High -> SUBTITLE_HIGH_PADDING
}

private const val SUBTITLE_RAISED_PADDING: Float = 0.18f
private const val SUBTITLE_HIGH_PADDING: Float = 0.3f
