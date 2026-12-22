package app.vibeyfin.tv.components

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val TvSideMargin: Dp = 48.dp
internal val TvVerticalMargin: Dp = 27.dp

/** Keeps content inside the TV safe area: 48 dp at the sides, 27 dp top and bottom. */
internal fun Modifier.tvSafeArea(): Modifier = padding(horizontal = TvSideMargin, vertical = TvVerticalMargin)
