package app.vibeyfin.domain

/** A choice kept in its profile column as [code], so reordering the entries never changes what was saved. */
interface StoredChoice {
    val code: Int
}

/** The entry saved as [code]; [default] for a code no entry has. */
inline fun <reified E> storedChoice(code: Int?, default: E): E where E : Enum<E>, E : StoredChoice = enumValues<E>().firstOrNull { it.code == code } ?: default

/** The codes of every entry, in order: what a Settings choice offers and accepts. */
inline fun <reified E> storedCodes(): List<Int> where E : Enum<E>, E : StoredChoice = enumValues<E>().map { it.code }

/** How the player seeks besides the scrubber: with the skip buttons, a double tap, both, or neither. */
enum class SeekControls(override val code: Int, val skipButtons: Boolean, val doubleTap: Boolean) : StoredChoice {
    ButtonsAndDoubleTap(0, skipButtons = true, doubleTap = true),
    ButtonsOnly(1, skipButtons = true, doubleTap = false),
    DoubleTapOnly(2, skipButtons = false, doubleTap = true),
    ScrubberOnly(3, skipButtons = false, doubleTap = false),
}

/** When the Up next card shows: at the credits (the Outro segment, else the last 30 s), or only in the last 30 s. */
enum class UpNextTiming(override val code: Int) : StoredChoice { AtCredits(0), AtEnd(1) }

/** How the picture fills the screen: whole, stretched, or zoomed until no bars are left. */
enum class VideoFit(override val code: Int) : StoredChoice { Fit(0), Fill(1), Zoom(2) }

/** How high subtitles sit over the picture. */
enum class SubtitlePosition(override val code: Int) : StoredChoice { Bottom(0), Raised(1), High(2) }
