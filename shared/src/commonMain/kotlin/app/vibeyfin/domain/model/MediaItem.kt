package app.vibeyfin.domain.model

import app.vibeyfin.domain.StreamTrack
import app.vibeyfin.domain.VideoFormat
import kotlinx.serialization.Serializable

enum class ItemKind {
    /** A library: Movies, Shows, Music. */
    Library,

    /** A plain folder inside a library. */
    Folder,
    Movie,
    Series,
    Season,
    Episode,

    /** A collection (box set): films or shows grouped by the server. */
    Collection,

    /** Anything else; opens like a folder if the server says it holds items. */
    Other,
}

/** Width over height of the picture shapes the screens and their skeletons share, so a placeholder is the shape of the real picture. */
object MediaAspect {
    /** A poster: movies, shows, seasons and collections. */
    const val POSTER: Float = 2f / 3f

    /** A 16:9 picture: a Continue card, an episode's card in a search, a library. */
    const val WIDE: Float = 16f / 9f

    /** An episode's still. */
    const val EPISODE_STILL: Float = 1.6f

    /** Home's hero billboard on a phone and, when the screen is [HERO_WIDE], a tablet. */
    const val HERO: Float = 4f / 3f
    const val HERO_WIDE: Float = 2.6f

    /** The backdrop picture behind an item's page; the page lays it out to the screen. */
    const val ITEM_BACKDROP: Float = 16f / 9f
}

/** A library, folder, series, season, movie or episode, as the screens show it. Serializable so a download can keep it. */
@Serializable
data class MediaItem(
    val id: String,
    val title: String,
    val kind: ItemKind,
    /** Holds other items, so it opens a list. Anything else opens its detail page. */
    val isFolder: Boolean,
    val year: Int?,
    val runtimeMinutes: Int?,
    val genres: List<String>,
    val overview: String?,
    /** Out of 10, from the server's community rating. */
    val rating: Double?,
    /** An age rating such as PG-13. */
    val ageRating: String?,
    /** The critics' score out of 100, when the server has one. */
    val criticRating: Int? = null,
    /** When it was released or first aired, as `2015-09-22`; null when the server has no date. */
    val premiereDate: String? = null,
    /** For an episode: the show's name. */
    val seriesName: String?,
    val seasonNumber: Int?,
    val episodeNumber: Int?,
    /** Width over height of [posterUrl]; posters are tall, episode stills and libraries are wide. */
    val posterAspectRatio: Float,
    val posterUrl: String?,
    val backdropUrl: String?,
    /** For an episode or a season: the show it belongs to. */
    val seriesId: String? = null,
    val runtimeMs: Long? = null,
    /** Where the server says the user stopped; 0 when they haven't started it, or have finished it. */
    val resumePositionMs: Long = 0,
    /** The server's own verdict on whether the user has watched it; it decides this from its resume thresholds. */
    val played: Boolean = false,
    /** A 16:9 picture for a card: the item's Thumb, else its Backdrop, else its Primary image. */
    val landscapeUrl: String? = null,
    /** The BlurHash of [posterUrl]'s picture, drawn in its place while it loads. */
    val posterBlurHash: String? = null,
    /** The BlurHash of [backdropUrl]'s picture. */
    val backdropBlurHash: String? = null,
    /** The BlurHash of [landscapeUrl]'s picture, whichever image type that turned out to be. */
    val landscapeBlurHash: String? = null,
    /** The file's video picture; null when the server wasn't asked for streams or the item has no video. */
    val videoFormat: VideoFormat? = null,
    val audioTracks: List<StreamTrack> = emptyList(),
    val subtitleTracks: List<StreamTrack> = emptyList(),
    /** How much storage the file takes on the server, in bytes; null when the server wasn't asked for its sources or doesn't know. */
    val fileBytes: Long? = null,
    /** On a library: what it holds (`movies`, `tvshows`, `music`, ...); null for mixed content or anything that is not a library. */
    val collectionType: String? = null,
    /** The item's `Logo` image (its title as artwork), when it has one. */
    val logoUrl: String? = null,
    /** The actors and guest stars, in the server's order; only on an item read for its page. */
    val cast: List<CastMember> = emptyList(),
    /** On a series: how many seasons it has. */
    val seasonCount: Int? = null,
    /** The user has put it on "My List" (the server's favourites). */
    val isFavorite: Boolean = false,
    /** How many trailers the server holds for it. */
    val localTrailerCount: Int = 0,
    /** The first trailer on the web, a page to open; null when the server knows none. */
    val remoteTrailerUrl: String? = null,
    /** TMDB's id for it, when the server knows it (detail pages only): what Seerr names it by. */
    val tmdbId: Int? = null,
) {
    /** How far in the user is, from 0 to 1; null when they haven't started or the length isn't known. */
    val progress: Float?
        get() = runtimeMs?.takeIf { it > 0 && resumePositionMs > 0 }
            ?.let { (resumePositionMs.toFloat() / it).coerceIn(0f, 1f) }

    /**
     * The server's picture for a library has its name written on it, so a caption under it would
     * say the name twice. Screens leave the caption off and describe the picture with the title.
     */
    val nameIsOnPoster: Boolean get() = kind == ItemKind.Library && posterUrl != null

    /**
     * Opens a list of what is inside it (a library, a folder, a season) instead of a page of its own. A show is a folder
     * for the server, but it has its page: the hero, its seasons and episodes.
     */
    val opensList: Boolean get() = isFolder && kind != ItemKind.Series

    /** Only a movie or a show has a trailer to look for: a collection, a season, an episode or a folder never does, so nothing asks. */
    val canHaveTrailer: Boolean get() = kind == ItemKind.Movie || kind == ItemKind.Series

    /** A library of films or shows (or a mix), which Home gives a "Recently added" row; music, books, photos and live TV do not. */
    val holdsVideo: Boolean
        get() = kind == ItemKind.Library && (collectionType == null || collectionType in VIDEO_COLLECTIONS)

    /** Movies and episodes play. Other kinds, such as music or extras, are not offered yet. */
    val canPlay: Boolean get() = kind == ItemKind.Movie || kind == ItemKind.Episode
}

/** One person in an item's cast: [role] is the part they play; [imageUrl] is null when the server has no picture of them. */
@Serializable
data class CastMember(
    val id: String,
    val name: String,
    val role: String?,
    val imageUrl: String?,
)

/** One page of a list that can be longer than we ask for at once. */
data class ItemPage(
    val items: List<MediaItem>,
    /** How many items the list holds in all, across every page. */
    val total: Int,
    val startIndex: Int,
) {
    val hasMore: Boolean get() = items.isNotEmpty() && startIndex + items.size < total
}

/** One page of a category page. [total] is null while unknown (filters checked on the device); [nextIndex] is where the next page starts on the server. */
data class FilteredPage(
    val items: List<MediaItem>,
    val total: Int?,
    val nextIndex: Int,
    val hasMore: Boolean,
)

private val VIDEO_COLLECTIONS = setOf("movies", "tvshows", "homevideos", "musicvideos", "boxsets")
