package app.vibeyfin.tv.player

import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import app.vibeyfin.tv.R

/** The picture and its subtitles, in the system's caption style. */
@OptIn(UnstableApi::class)
@Composable
internal fun TvPlayerPicture(player: Player, modifier: Modifier = Modifier) {
    AndroidView(
        factory = { viewContext ->
            (LayoutInflater.from(viewContext).inflate(R.layout.player_view_surface, null) as PlayerView).also {
                it.player = player
                it.setKeepContentOnPlayerReset(true)
                it.subtitleView?.setUserDefaultStyle()
                it.subtitleView?.setUserDefaultTextSize()
            }
        },
        update = { it.player = player },
        modifier = modifier.fillMaxSize(),
    )
}
