package app.vibeyfin.app.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.ui.common.Strings

/**
 * The app's one search field, on the Search tab, the Settings root and in a picker sheet: a pill as One UI draws it, a solid
 * `surface-3` capsule, a muted search icon, no underline, and a clear button once something is typed. [autoFocus] puts the cursor
 * in it at once; [onSubmit] runs on the keyboard's search key.
 */
@Composable
fun SearchField(
    query: String,
    hint: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false,
    onSubmit: () -> Unit = {},
) {
    val focus: FocusRequester = remember { FocusRequester() }

    if (autoFocus) LaunchedEffect(Unit) { focus.requestFocus() }
    TextField(
        value = query,
        onValueChange = onChange,
        singleLine = true,
        placeholder = { SearchHint(hint) },
        leadingIcon = { SearchIcon() },
        trailingIcon = { if (query.isNotEmpty()) ClearButton { onChange("") } },
        keyboardOptions = SearchKeyboard,
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        shape = PillShape,
        colors = searchColors(),
        modifier = modifier.heightIn(min = VibeyFinTokens.Size.touch + VibeyFinTokens.Space.s1).focusRequester(focus),
    )
}

/** The same field for a caller that keeps the cursor and selection itself, as the Search tab does when a past search is picked. */
@Composable
fun SearchField(
    value: TextFieldValue,
    hint: String,
    onChange: (TextFieldValue) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    onSubmit: () -> Unit = {},
) {
    TextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        placeholder = { SearchHint(hint) },
        leadingIcon = { SearchIcon() },
        trailingIcon = { if (value.text.isNotEmpty()) ClearButton(onClear) },
        keyboardOptions = SearchKeyboard,
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        shape = PillShape,
        colors = searchColors(),
        modifier = modifier.heightIn(min = VibeyFinTokens.Size.touch + VibeyFinTokens.Space.s1),
    )
}

private val PillShape: RoundedCornerShape = RoundedCornerShape(50)
private val SearchKeyboard: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)

@Composable
private fun SearchHint(hint: String) {
    Text(hint, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SearchIcon() {
    Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ClearButton(onClear: () -> Unit) {
    IconButton(onClick = onClear) {
        Icon(Icons.Filled.Clear, contentDescription = Strings.clearSearch, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun searchColors(): TextFieldColors = TextFieldDefaults.colors(
    focusedContainerColor = VibeyFinTokens.Colors.surface3,
    unfocusedContainerColor = VibeyFinTokens.Colors.surface3,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
)
