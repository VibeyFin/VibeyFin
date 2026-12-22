package app.vibeyfin.app.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.cast.Cast
import androidx.media3.cast.CastTrackSelector
import androidx.media3.cast.DefaultMediaItemConverter
import androidx.media3.cast.MediaItemConverter
import androidx.media3.cast.RemoteCastPlayer
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackGroup
import androidx.media3.common.util.UnstableApi
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import app.vibeyfin.player.RemotePlayback
import app.vibeyfin.player.toMediaItem
import app.vibeyfin.ui.playback.PlaybackStream
import app.vibeyfin.ui.playback.SUBTITLES_OFF
import app.vibeyfin.ui.playback.TrackOption
import com.google.android.gms.cast.CastMediaControlIntent
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.MediaTrack
import com.google.android.gms.cast.framework.CastOptions
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.OptionsProvider
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.SessionProvider
import com.google.android.gms.cast.framework.media.CastMediaOptions
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.common.collect.ImmutableSet

private const val RECEIVER_APP_ID: String = CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID

private val CAST_ROUTES: MediaRouteSelector = MediaRouteSelector.Builder()
    .addControlCategory(CastMediaControlIntent.categoryForCast(RECEIVER_APP_ID))
    .build()

/**
 * Looks for Cast devices while the app is on screen. Play services takes a few seconds to learn that a TV runs the
 * receiver, so the player, which opens in less, would otherwise show no Cast button.
 */
internal class CastDiscovery(private val context: Context) : DefaultLifecycleObserver {
    private val routes: MediaRouter.Callback = object : MediaRouter.Callback() {}

    override fun onStart(owner: LifecycleOwner) {
        if (!castAvailable(context)) return

        Cast.getSingletonInstance(context)
        MediaRouter.getInstance(context).addCallback(CAST_ROUTES, routes, MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY)
    }

    override fun onStop(owner: LifecycleOwner) {
        if (!castAvailable(context)) return

        MediaRouter.getInstance(context).removeCallback(routes)
    }
}

/** Read by the Cast framework from the manifest. The player's own media notification and session follow the cast, so the framework's are off. */
class VibeyFinCastOptions : OptionsProvider {
    override fun getCastOptions(context: Context): CastOptions = CastOptions.Builder()
        .setReceiverApplicationId(RECEIVER_APP_ID)
        .setResumeSavedSession(false)
        .setEnableReconnectionService(false)
        .setStopReceiverApplicationWhenEndingSession(true)
        .setCastMediaOptions(CastMediaOptions.Builder().setNotificationOptions(null).setMediaSessionEnabled(false).build())
        .build()

    override fun getAdditionalSessionProviders(context: Context): List<SessionProvider> = emptyList()
}

internal enum class CastDeviceState { Available, Connecting, Connected }

/** A Cast device on the network, as the device list shows it; [description] is the system's own words for it ("Google TV"). */
internal data class CastDevice(val id: String, val name: String, val description: String?, val state: CastDeviceState)

/**
 * The Cast side of the player screen: the devices found on the network, the session with one of them and
 * the receiver's player. Made only when Google Play services is on the device; without it the screen has
 * no Cast button at all.
 */
@OptIn(UnstableApi::class)
@Stable
internal class PlayerCast(private val context: Context) : RemotePlayback {
    private val router: MediaRouter = MediaRouter.getInstance(context)
    private val selector: MediaRouteSelector = CAST_ROUTES
    private val subtitles: CastSubtitleSelector = CastSubtitleSelector()

    /** The receiver's player; it plays only while a session is up. */
    override val remote: RemoteCastPlayer = RemoteCastPlayer.Builder(context)
        .setMediaItemConverter(CastItemConverter())
        .setTrackSelector(subtitles)
        .build()

    var devices: List<CastDevice> by mutableStateOf(emptyList())
        private set

    /** The device a session is up with; null while there is none. */
    var connectedDevice: String? by mutableStateOf(null)
        private set

    // Told when the receiver reaches the end of the video or can't play it, which RemoteCastPlayer never reports
    private var onFinished: () -> Unit = {}
    private var onFailed: () -> Unit = {}
    private var client: RemoteMediaClient? = null

    // Starts true so the idle receiver met on connecting isn't taken for an ending
    private var idleHandled: Boolean = true

    private val routes: MediaRouter.Callback = object : MediaRouter.Callback() {
        override fun onRouteAdded(router: MediaRouter, route: MediaRouter.RouteInfo): Unit = refreshDevices()

        override fun onRouteRemoved(router: MediaRouter, route: MediaRouter.RouteInfo): Unit = refreshDevices()

        override fun onRouteChanged(router: MediaRouter, route: MediaRouter.RouteInfo): Unit = refreshDevices()

        override fun onRouteSelected(router: MediaRouter, route: MediaRouter.RouteInfo, reason: Int): Unit = refreshDevices()

        override fun onRouteUnselected(router: MediaRouter, route: MediaRouter.RouteInfo, reason: Int): Unit = refreshDevices()
    }

    private val sessions: SessionManagerListener<CastSession> = object : SessionManagerListener<CastSession> {
        override fun onSessionStarted(session: CastSession, sessionId: String): Unit = connected(session)

        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean): Unit = connected(session)

        override fun onSessionEnded(session: CastSession, error: Int): Unit = disconnected()

        override fun onSessionStartFailed(session: CastSession, error: Int): Unit = disconnected()

        override fun onSessionResumeFailed(session: CastSession, error: Int): Unit = disconnected()

        override fun onSessionStarting(session: CastSession): Unit = refreshDevices()

        override fun onSessionEnding(session: CastSession): Unit = Unit

        override fun onSessionResuming(session: CastSession, sessionId: String): Unit = Unit

        override fun onSessionSuspended(session: CastSession, reason: Int): Unit = Unit
    }

    private val receiver: RemoteMediaClient.Callback = object : RemoteMediaClient.Callback() {
        override fun onStatusUpdated(): Unit = receiverStatusChanged()
    }

    fun start() {
        router.addCallback(selector, routes, MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY)
        Cast.getSingletonInstance(context).addSessionManagerListener(sessions)
        Cast.getSingletonInstance(context).getCurrentCastSession()?.takeIf { it.isConnected }?.let(::connected)
        refreshDevices()
    }

    // The screen is gone, so nothing would report what the TV plays: the session ends with it
    fun stop() {
        router.removeCallback(routes)
        Cast.getSingletonInstance(context).removeSessionManagerListener(sessions)
        client?.unregisterCallback(receiver)
        if (connectedDevice != null) disconnect()
        remote.release()
    }

    /** What to do when the receiver reaches the end of the video, or gives up on it. */
    fun onReceiverIdle(finished: () -> Unit, failed: () -> Unit) {
        onFinished = finished
        onFailed = failed
    }

    /** Starts a session with [device]; the screen hears of it through [connectedDevice] once it is up. */
    fun connect(device: CastDevice) {
        router.routes.firstOrNull { it.id == device.id }?.select()
    }

    /** Ends the session and stops the receiver; the video comes back to the phone. */
    fun disconnect() {
        router.unselect(MediaRouter.UNSELECT_REASON_STOPPED)
    }

    /** Shows the subtitle the state marks as selected, if the stream brought it as a file the receiver can load. */
    override fun showSubtitle(stream: PlaybackStream, subtitles: List<TrackOption>) {
        val selected: Int? = subtitles.firstOrNull { it.selected }?.index?.takeIf { it != SUBTITLES_OFF }

        this.subtitles.wanted = stream.subtitleFiles.firstOrNull { it.index == selected }?.url
    }

    override fun castMediaItem(stream: PlaybackStream, title: String?, subtitle: String?, artworkUrl: String?): MediaItem = stream.toCastMediaItem(title, subtitle, artworkUrl)

    private fun connected(session: CastSession) {
        client?.unregisterCallback(receiver)
        client = session.remoteMediaClient?.also { it.registerCallback(receiver) }
        idleHandled = true
        connectedDevice = session.castDevice?.friendlyName.orEmpty()
        refreshDevices()
    }

    private fun disconnected() {
        client?.unregisterCallback(receiver)
        client = null
        connectedDevice = null
        refreshDevices()
    }

    private fun receiverStatusChanged() {
        val status: RemoteMediaClient = client ?: return

        if (status.playerState != MediaStatus.PLAYER_STATE_IDLE) {
            idleHandled = false
            return
        }

        if (idleHandled) return

        when (status.idleReason) {
            MediaStatus.IDLE_REASON_FINISHED -> onFinished()
            MediaStatus.IDLE_REASON_ERROR -> onFailed()
            else -> return
        }

        idleHandled = true
    }

    // Without a Cast framework that loaded, a device picked would never connect
    private fun refreshDevices() {
        if (Cast.getSingletonInstance(context).castContextLoadFailure != null) {
            devices = emptyList()
            return
        }

        devices = router.routes
            .filter { !it.isDefaultOrBluetooth && it.isEnabled && it.matchesSelector(selector) }
            .map { CastDevice(it.id, it.name, it.description, it.castState()) }
    }

    private fun MediaRouter.RouteInfo.castState(): CastDeviceState = when (connectionState) {
        MediaRouter.RouteInfo.CONNECTION_STATE_CONNECTED -> CastDeviceState.Connected
        MediaRouter.RouteInfo.CONNECTION_STATE_CONNECTING -> CastDeviceState.Connecting
        else -> CastDeviceState.Available
    }
}

/** The screen's [PlayerCast], or null on a device without Google Play services (de-Googled phones), where nothing about Cast shows. */
@Composable
internal fun rememberPlayerCast(): PlayerCast? {
    val context: Context = LocalContext.current.applicationContext
    val cast: PlayerCast? = remember(context) { if (castAvailable(context)) PlayerCast(context) else null }

    DisposableEffect(cast) {
        cast?.start()
        onDispose { cast?.stop() }
    }

    return cast
}

private fun castAvailable(context: Context): Boolean = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

/** The stream as an item for the receiver: its type from the address, since the receiver can't sniff a URL with a query. */
@OptIn(UnstableApi::class)
internal fun PlaybackStream.toCastMediaItem(title: String?, subtitle: String?, artworkUrl: String?): MediaItem = toMediaItem(title, subtitle, artworkUrl)
    .buildUpon()
    .setMimeType(castMimeType(url))
    .build()

private fun castMimeType(url: String): String {
    val path: String = Uri.parse(url).path.orEmpty().lowercase()

    return when {
        path.endsWith(".m3u8") -> MimeTypes.APPLICATION_M3U8
        path.endsWith(".webm") -> MimeTypes.VIDEO_WEBM
        else -> MimeTypes.VIDEO_MP4
    }
}

/** Media3's conversion, with each subtitle file added as a WebVTT text track the receiver can show. */
@OptIn(UnstableApi::class)
private class CastItemConverter : MediaItemConverter {
    private val standard: DefaultMediaItemConverter = DefaultMediaItemConverter()

    override fun toMediaQueueItem(mediaItem: MediaItem): MediaQueueItem {
        val info: MediaInfo = checkNotNull(standard.toMediaQueueItem(mediaItem).media)
        val tracks: List<MediaTrack> = mediaItem.localConfiguration?.subtitleConfigurations.orEmpty().mapIndexed { position, file ->
            MediaTrack.Builder(position + 1L, MediaTrack.TYPE_TEXT)
                .setContentId(file.uri.toString())
                .setContentType(file.mimeType)
                .setSubtype(MediaTrack.SUBTYPE_SUBTITLES)
                .setName(file.label)
                .setLanguage(file.language)
                .build()
        }
        val withTracks: MediaInfo = MediaInfo.Builder(info.contentId)
            .setContentUrl(info.contentUrl.orEmpty())
            .setContentType(info.contentType)
            .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
            .setMetadata(info.metadata)
            .setCustomData(info.customData)
            .setMediaTracks(tracks)
            .build()

        return MediaQueueItem.Builder(withTracks).build()
    }

    override fun toMediaItem(mediaQueueItem: MediaQueueItem): MediaItem = standard.toMediaItem(mediaQueueItem)
}

/** Keeps the receiver showing the one subtitle file [wanted] names, or none, and leaves its audio and video as they are. */
@OptIn(UnstableApi::class)
private class CastSubtitleSelector : CastTrackSelector() {
    var wanted: String? = null
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    override fun evaluate(request: CastTrackSelectorRequest): CastTrackSelectorResult {
        val kept: List<TrackGroup> = request.currentlySelectedTrackGroups.filter { it.type != C.TRACK_TYPE_TEXT }
        val subtitle: TrackGroup? = request.trackGroupList.firstOrNull { it.type == C.TRACK_TYPE_TEXT && it.getFormat(0).id == wanted }

        return request.buildResultUpon().setSelections(ImmutableSet.copyOf(kept + listOfNotNull(subtitle))).build()
    }
}
