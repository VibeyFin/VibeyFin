package app.vibeyfin.ui.home

import app.vibeyfin.domain.CardSize
import app.vibeyfin.domain.GridDensity
import app.vibeyfin.domain.RowArtwork
import app.vibeyfin.domain.RowLook
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.ui.common.Strings

/** The picture a card shows for the row's artwork, its shape and its BlurHash. */
data class CardPicture(val url: String?, val aspectRatio: Float, val blurHash: String?)

/** What a card shows over and under its picture, as the row's look asks. */
data class CardMarks(
    val showsTitle: Boolean,
    /** How far in the user is, from 0 to 1; null for no bar. */
    val progress: Float?,
    val watched: Boolean,
    val downloaded: Boolean,
    /** "★ 7.8"; null for no rating. */
    val rating: String?,
)

/** This item's picture for [artwork]; a wide picture falls back to the other wide one, then to the poster. */
fun MediaItem.cardPicture(artwork: RowArtwork): CardPicture = when (artwork) {
    RowArtwork.Poster -> CardPicture(posterUrl, posterAspectRatio, posterBlurHash)

    RowArtwork.Landscape -> backdropUrl?.let { CardPicture(it, WIDE, backdropBlurHash) }
        ?: landscapeUrl?.let { CardPicture(it, WIDE, landscapeBlurHash) }
        ?: CardPicture(posterUrl, posterAspectRatio, posterBlurHash)

    RowArtwork.Thumb -> landscapeUrl?.let { CardPicture(it, WIDE, landscapeBlurHash) }
        ?: backdropUrl?.let { CardPicture(it, WIDE, backdropBlurHash) }
        ?: CardPicture(posterUrl, posterAspectRatio, posterBlurHash)
}

/** A loading card's picture: none yet, in the shape the row's real cards will have, so they replace it without moving. */
fun MediaItem.placeholderPicture(artwork: RowArtwork): CardPicture = CardPicture(url = null, aspectRatio = if (artwork == RowArtwork.Poster) posterAspectRatio else WIDE, blurHash = null)

/** What [item]'s card shows in a row that looks like this; [downloadedIds] are the profile's finished downloads. */
fun RowLook.marks(item: MediaItem, downloadedIds: Set<String>): CardMarks = CardMarks(
    showsTitle = titles,
    progress = item.progress.takeIf { progress },
    watched = watched && item.played,
    downloaded = downloaded && item.id in downloadedIds,
    rating = item.rating?.takeIf { rating && it > 0 }?.let(Strings::ratingTag),
)

/** A card's width as a share of a medium poster's, so each app scales its own poster width (phone or tablet). */
val RowLook.widthScale: Float
    get() = size.scale * if (artwork == RowArtwork.Poster) 1f else WIDE_CARD_SCALE

val CardSize.scale: Float
    get() = when (this) {
        CardSize.Small -> SMALL_SCALE
        CardSize.Medium -> 1f
        CardSize.Large -> LARGE_SCALE
    }

/** The smallest width of a See all grid's poster as a share of today's, so fewer or more fit across. */
val GridDensity.scale: Float
    get() = when (this) {
        GridDensity.Compact -> COMPACT_GRID_SCALE
        GridDensity.Standard -> 1f
        GridDensity.Large -> LARGE_GRID_SCALE
    }

private const val WIDE: Float = 16f / 9f

/** How much wider a wide card is than a poster of the same size. */
internal const val WIDE_CARD_SCALE: Float = 1.6f
private const val SMALL_SCALE: Float = 0.8f
private const val LARGE_SCALE: Float = 1.3f
private const val COMPACT_GRID_SCALE: Float = 0.72f
private const val LARGE_GRID_SCALE: Float = 1.5f
