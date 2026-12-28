package app.vibeyfin.tv.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties

/** Only a blocked page carries the property: a `canFocus = true` that is always there breaks the Down search from a button into a lazy list or grid. */
internal fun Modifier.tvFocusBlocked(blocked: Boolean): Modifier = if (blocked) focusProperties { canFocus = false } else this
