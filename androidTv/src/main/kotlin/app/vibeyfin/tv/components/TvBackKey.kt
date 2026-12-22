package app.vibeyfin.tv.components

import androidx.activity.OnBackPressedDispatcher
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/** Compose drops focus on a Back key that reaches it, so the remote's Back goes straight to the dispatcher and focus stays where it is. */
internal fun Modifier.tvBackKey(dispatcher: OnBackPressedDispatcher): Modifier = onPreviewKeyEvent { event ->
    val isBack: Boolean = event.key == Key.Back

    if (isBack && event.type == KeyEventType.KeyUp) dispatcher.onBackPressed()

    isBack
}
