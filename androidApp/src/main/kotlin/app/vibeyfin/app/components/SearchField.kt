package app.vibeyfin.app.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.ui.common.Strings

/**
 * A search pill as One UI draws it: a solid `surface-3` capsule a step lighter than the cards under it, a muted search icon, no
 * underline, and a clear button once something is typed. A picker sheet and the Settings root have one. [autoFocus] puts the cursor
 * in it at once.
 */
@Composable
fun SearchField(query: String, hint: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, autoFocus: Boolean = false) {
    val focus: FocusRequester = remember { FocusRequester() }
    val muted: Color = MaterialTheme.colorScheme.onSurfaceVariant

    if (autoFocus) LaunchedEffect(Unit) { focus.requestFocus() }
    TextField(
        value = query,
        onValueChange = onChange,
        singleLine = true,
        placeholder = { Text(hint, color = muted) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = muted) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) { Icon(Icons.Filled.Clear, contentDescription = Strings.clearSearch, tint = muted) }
            }
        },
        shape = RoundedCornerShape(50),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = VibeyFinTokens.Colors.surface3,
            unfocusedContainerColor = VibeyFinTokens.Colors.surface3,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        ),
        modifier = modifier.heightIn(min = VibeyFinTokens.Size.touch + VibeyFinTokens.Space.s1).focusRequester(focus),
    )
}
