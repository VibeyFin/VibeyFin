package app.vibeyfin.tv.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private val ScrollMargin: Dp = 24.dp

/** Scrolls the least that shows a focused item's whole row with the same margin on both sides, whichever way it moves. */
@OptIn(ExperimentalFoundationApi::class)
internal class TvMarginScroll(private val marginPx: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val trailing: Float = offset + size

        return when {
            size + 2 * marginPx >= containerSize -> offset - marginPx
            offset < marginPx -> offset - marginPx
            trailing > containerSize - marginPx -> trailing - (containerSize - marginPx)
            else -> 0f
        }
    }
}

internal val TvScrollMargin: Dp = ScrollMargin

/** The whole row (title, cards, captions) is brought into view when focus enters it, not only the focused card. */
@Composable
internal fun Modifier.tvKeepInView(): Modifier {
    val requester: BringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope: CoroutineScope = rememberCoroutineScope()

    return bringIntoViewRequester(requester).onFocusChanged { focus -> if (focus.hasFocus) scope.launch { requester.bringIntoView() } }
}
