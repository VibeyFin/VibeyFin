package app.vibeyfin.tv.components

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val SideMargin = 48.dp
private val VerticalMargin = 27.dp

/** Keeps content inside the TV safe area: 48 dp at the sides, 27 dp top and bottom. */
internal fun Modifier.tvSafeArea(): Modifier = padding(horizontal = SideMargin, vertical = VerticalMargin)
