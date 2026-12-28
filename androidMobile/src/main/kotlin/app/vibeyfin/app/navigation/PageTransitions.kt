package app.vibeyfin.app.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally

/** How a page opens over the one before and goes back from it: the app's own way, for the nav host and for panes that push pages. */
object PageTransitions {
    const val SLIDE_MS: Int = 180

    // A switch, not an opening: cross-fade with no scale
    const val SWITCH_FADE_MS: Int = 110

    private const val SLIDE_FRACTION: Int = 5
    private const val OPEN_START_SCALE: Float = 0.92f

    /** A page opening: it grows a little into place as it fades in. */
    fun open(): EnterTransition = scaleIn(tween(SLIDE_MS), initialScale = OPEN_START_SCALE) + fadeIn(tween(SLIDE_MS))

    /** The page under one that opens. */
    fun under(): ExitTransition = fadeOut(tween(SLIDE_MS))

    /** The page coming back as the one over it goes. */
    fun back(): EnterTransition = slideInHorizontally(tween(SLIDE_MS)) { -it / SLIDE_FRACTION } + fadeIn(tween(SLIDE_MS))

    /** The page going back. */
    fun backOut(): ExitTransition = slideOutHorizontally(tween(SLIDE_MS)) { it / SLIDE_FRACTION } + fadeOut(tween(SLIDE_MS))

    /** One page in place of another at the same depth, as a tab switch. */
    fun switchIn(): EnterTransition = fadeIn(tween(SWITCH_FADE_MS))

    fun switchOut(): ExitTransition = fadeOut(tween(SWITCH_FADE_MS))
}
