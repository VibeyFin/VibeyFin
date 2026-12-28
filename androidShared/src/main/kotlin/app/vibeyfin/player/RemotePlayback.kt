package app.vibeyfin.player

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import app.vibeyfin.ui.playback.PlaybackStream
import app.vibeyfin.ui.playback.TrackOption

interface RemotePlayback {
    val remote: Player

    fun castMediaItem(stream: PlaybackStream, title: String?, subtitle: String?, artworkUrl: String?): MediaItem

    fun showSubtitle(stream: PlaybackStream, subtitles: List<TrackOption>)
}
