package app.vibeyfin.domain

import app.vibeyfin.data.api.ApiError
import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.data.api.ClientInfoProvider
import app.vibeyfin.data.api.MediaSourceDto
import app.vibeyfin.data.api.MediaStreamDto
import app.vibeyfin.data.api.PlaybackInfoRequestDto
import app.vibeyfin.data.api.authorizationHeader
import app.vibeyfin.data.api.itemsById
import app.vibeyfin.data.api.mediaSegments
import app.vibeyfin.data.api.playbackInfo
import io.ktor.http.HttpHeaders
import io.ktor.http.URLBuilder
import io.ktor.http.appendPathSegments
import kotlinx.coroutines.flow.first

/**
 * Asks the server how to play an item on this device, and turns its answer into something a player
 * can open. Reads the current session from [ConnectionManager] on every call. With nobody signed in
 * the answer is [ApiError.Unauthorized].
 */
class PlaybackRepository(
    private val connection: ConnectionManager,
    private val capabilities: PlaybackCapabilitiesSource,
    private val clientInfo: ClientInfoProvider,
    private val profileSettings: ProfileSettings,
) {
    /**
     * `PlaybackInfo` with this device's profile. With [forceTranscode] the server is told not to
     * direct play or direct stream, for when the device failed to play what it offered first.
     *
     * The server decides: direct play, then direct stream, then transcode.
     *
     * [audioStreamIndex] and [subtitleStreamIndex] are the user's choices ([SUBTITLES_OFF] for no
     * subtitles) for the media source [mediaSourceId]. The server ignores them without the source's
     * id, so they only count together; with none, it picks by the user's own settings.
     *
     * [forCast] asks for a stream a Cast receiver can play. The receiver fetches it itself and can't send
     * headers, so its addresses carry the token instead.
     */
    suspend fun negotiate(
        itemId: String,
        forceTranscode: Boolean = false,
        mediaSourceId: String? = null,
        audioStreamIndex: Int? = null,
        subtitleStreamIndex: Int? = null,
        forCast: Boolean = false,
    ): PlaybackNegotiation {
        // A player that can direct play the file wins, in order. When none can, the first one's answer stands: a server stream.
        val players: List<EngineCapabilities> = if (forCast) listOf(EngineCapabilities(PlaybackEngineChoice.Native, CAST_RECEIVER_CAPABILITIES)) else capabilities.candidates()
        val candidates: List<EngineCapabilities> = if (forceTranscode) players.take(1) else players
        var fallback: PlaybackNegotiation? = null
        for (candidate in candidates) {
            val result = negotiateFor(candidate, itemId, forceTranscode, mediaSourceId, audioStreamIndex, subtitleStreamIndex, forCast)
            if (result !is PlaybackNegotiation.Ready) return result
            if (result.plan.method == PlayMethod.DirectPlay) return result
            if (fallback == null) fallback = result
        }
        return checkNotNull(fallback)
    }

    @Suppress("LongParameterList")
    private suspend fun negotiateFor(
        candidate: EngineCapabilities,
        itemId: String,
        forceTranscode: Boolean,
        mediaSourceId: String?,
        audioStreamIndex: Int?,
        subtitleStreamIndex: Int?,
        forCast: Boolean,
    ): PlaybackNegotiation {
        return connection.asConnected<PlaybackNegotiation>(PlaybackNegotiation.Failed(ApiError.Unauthorized)) { connected ->
            val api = connected.api
            // Read once per call, so one negotiation never mixes two qualities. No profile means Maximum.
            val maxBitrate = effectiveBitrate(profileSettings.maxStreamingBitrate.first() ?: 0)
            val request = PlaybackInfoRequestDto(
                userId = connected.account.userId,
                deviceProfile = candidate.capabilities.toDeviceProfile(maxBitrate, if (forCast) CAST_VIDEO_LIMITS else VIDEO_LIMITS),
                maxStreamingBitrate = maxBitrate,
                enableDirectPlay = !forceTranscode,
                enableDirectStream = !forceTranscode,
                enableTranscoding = true,
                autoOpenLiveStream = false,
                mediaSourceId = mediaSourceId,
                audioStreamIndex = audioStreamIndex.takeIf { mediaSourceId != null },
                subtitleStreamIndex = subtitleStreamIndex.takeIf { mediaSourceId != null },
            )
            val response = when (val result = api.playbackInfo(itemId, request)) {
                is ApiResult.Failure -> return PlaybackNegotiation.Failed(result.error)
                is ApiResult.Success -> result.value
            }
            val sessionId = response.playSessionId ?: return PlaybackNegotiation.Failed(ApiError.BadResponse)
            val choice = chooseSource(response.mediaSources, forceTranscode) ?: return PlaybackNegotiation.NoCompatibleStream
            val source = choice.source
            val method = choice.method
            val url = if (method == PlayMethod.DirectPlay) {
                directPlayUrl(api.baseUrl, itemId, source, clientInfo.current().deviceId, sessionId)
            } else {
                serverUrl(api.baseUrl, checkNotNull(source.transcodingUrl))
            }
            val tracks = source.tracks(api.baseUrl, itemId, candidate.capabilities)
            val token: String? = api.token.takeIf { forCast }
            PlaybackNegotiation.Ready(
                PlaybackPlan(
                    itemId = itemId,
                    mediaSourceId = source.id,
                    playSessionId = sessionId,
                    method = method,
                    url = url.withApiKey(token),
                    // The player sends this on every request; only a stream for a Cast receiver carries the token in its URLs.
                    headers = if (forCast) emptyMap() else mapOf(HttpHeaders.Authorization to clientInfo.current().authorizationHeader(api.token)),
                    runtimeMs = source.runTimeTicks?.div(TICKS_PER_MILLISECOND),
                    audioTracks = tracks.audio,
                    subtitleTracks = tracks.subtitles,
                    subtitleFiles = tracks.subtitleFiles.map { it.copy(url = it.url.withApiKey(token)) },
                    subtitleBurnedIn = tracks.subtitleBurnedIn,
                    embeddedSubtitles = tracks.embeddedSubtitles,
                    audioStreamIndex = tracks.audio.firstOrNull { it.selected }?.index,
                    subtitleStreamIndex = tracks.subtitles.firstOrNull { it.selected }?.index,
                    videoFormat = source.mediaStreams.firstOrNull { it.type == "Video" }?.toVideoFormat(),
                    engine = candidate.engine,
                ),
            )
        }
    }

    /**
     * The skippable parts of an item (intro, credits, recap) the server has marked. Empty when there
     * are none, and on any failure: a server without the endpoint (before 10.10) answers 404, and a
     * missing skip button isn't worth an error.
     */
    suspend fun segments(itemId: String): List<MediaSegment> = connection.asConnected(emptyList()) { connected ->
        when (val result = connected.api.mediaSegments(itemId)) {
            is ApiResult.Success -> result.value.items.map { it.toMediaSegment() }
            is ApiResult.Failure -> emptyList()
        }
    }

    /**
     * The trickplay thumbnails of media source [mediaSourceId], in the width closest to
     * [TRICKPLAY_TARGET_WIDTH]; null when the server has made none for it, or can't be asked.
     */
    suspend fun trickplay(itemId: String, mediaSourceId: String): TrickplayTrack? {
        return connection.asConnected(null) { connected ->
            val item = when (val result = connected.api.itemsById(itemId, connected.account.userId)) {
                is ApiResult.Success -> result.value.items.firstOrNull() ?: return null
                is ApiResult.Failure -> return null
            }
            val track = item.trickplay[mediaSourceId]?.values?.toTrickplayTrack(mediaSourceId) ?: return null
            track.copy(tilesUrl = serverUrl(connected.api.baseUrl, "/Videos/$itemId/Trickplay/${track.width}"))
        }
    }

    companion object {
        /** The `SubtitleStreamIndex` for "no subtitles". */
        const val SUBTITLES_OFF = -1
    }
}

internal class Tracks(
    val audio: List<PlaybackTrack>,
    val subtitles: List<PlaybackTrack>,
    val subtitleFiles: List<SubtitleFile>,
    val subtitleBurnedIn: Boolean,
    val embeddedSubtitles: List<Int>,
)

/**
 * The audio and subtitle tracks of this source. The server says which are selected: the user's
 * choice if the request named this source, else what it picked from the user's settings.
 *
 * Each subtitle has a delivery method that says what would happen if it were shown: `External` is a
 * file for the player to load, `Embed` stays inside the file for the player to read, `Encode` is burned into the video. So every file is listed, for
 * switching without asking again, and a selected subtitle that is `Encode` is a burn-in.
 */
internal fun MediaSourceDto.tracks(baseUrl: String, itemId: String? = null, player: PlaybackCapabilities? = null): Tracks {
    val audio = mediaStreams.filter { it.type == "Audio" }
    val subtitles = mediaStreams.filter { it.type == "Subtitle" }
    val audioIndex = defaultAudioStreamIndex?.takeIf { it >= 0 } ?: audio.firstOrNull()?.index
    val subtitleIndex = defaultSubtitleStreamIndex?.takeIf { it >= 0 }
    val serverFiles = subtitles.filter { it.deliveryMethod == "External" }.mapNotNull { it.toSubtitleFile(baseUrl) }
    // The player's own say, not the server's delivery method: a direct play never burns anything in.
    val inFile = subtitles.filter { !it.isExternal }
    val embedded = inFile.filter { it.codec.isPlayerCodec(player?.embeddedSubtitleFormats) }.map { it.index }
    val fetchedFiles = if (itemId == null) {
        emptyList()
    } else {
        inFile.filter { it.codec.isPlayerCodec(player?.fetchedSubtitleCodecs) }.map {
            SubtitleFile(it.index, serverUrl(baseUrl, "/Videos/$itemId/$id/Subtitles/${it.index}/0/Stream.srt"), "application/x-subrip", it.trackLanguage(), it.name())
        }
    }
    return Tracks(
        audio = audio.map { PlaybackTrack(it.index, it.name(), it.index == audioIndex, it.codec, it.trackLanguage(), it.isDefault) },
        subtitles = subtitles.map { PlaybackTrack(it.index, it.name(), it.index == subtitleIndex, language = it.trackLanguage(), default = it.isDefault, forced = it.isForced) },
        subtitleFiles = serverFiles + fetchedFiles.filter { fetched -> serverFiles.none { it.index == fetched.index } },
        subtitleBurnedIn = subtitles.firstOrNull { it.index == subtitleIndex }?.deliveryMethod == "Encode",
        embeddedSubtitles = embedded,
    )
}

private fun String?.isPlayerCodec(codecs: List<String>?) = this != null && codecs?.any { it.equals(this, ignoreCase = true) } == true

private fun MediaStreamDto.trackLanguage() = language?.takeIf { it.isNotBlank() && !it.equals("und", ignoreCase = true) }

/** The server's own name for the track; failing that, what the file says about it. */
internal fun MediaStreamDto.name(): String? = displayTitle?.takeIf { it.isNotBlank() }
    ?: title?.takeIf { it.isNotBlank() }
    ?: listOfNotNull(language?.takeIf { it.isNotBlank() }, codec?.uppercase()).joinToString(" · ").ifEmpty { null }

private fun MediaStreamDto.toSubtitleFile(baseUrl: String): SubtitleFile? {
    val path = deliveryUrl ?: return null
    val extension = path.substringBefore('?').substringAfterLast('.', "").lowercase()
    val mimeType = when (extension) {
        "vtt" -> "text/vtt"
        "srt" -> "application/x-subrip"
        "ass", "ssa" -> "text/x-ssa"
        else -> return null
    }
    return SubtitleFile(index, serverUrl(baseUrl, path), mimeType, language?.takeIf { it.isNotBlank() }, name())
}

// `GET /Videos/{id}/stream.{container}?static=true`: the file as it is on the server.
private fun directPlayUrl(baseUrl: String, itemId: String, source: MediaSourceDto, deviceId: String, playSessionId: String): String {
    // The extension helps players that choose a parser by file name; ffprobe-style names can list several.
    val container = source.container?.substringBefore(',')?.trim()?.takeIf { it.isNotEmpty() }
    return URLBuilder(baseUrl).apply {
        appendPathSegments("Videos", itemId, if (container != null) "stream.$container" else "stream")
        parameters.append("static", "true")
        parameters.append("mediaSourceId", source.id)
        parameters.append("deviceId", deviceId)
        parameters.append("playSessionId", playSessionId)
        source.etag?.let { parameters.append("tag", it) }
    }.buildString()
}

// A URL the server already signed (its transcoding URLs carry the key) is left as it is.
private fun String.withApiKey(token: String?): String = when {
    token == null -> this
    contains("ApiKey=", ignoreCase = true) || contains("api_key=", ignoreCase = true) -> this
    else -> URLBuilder(this).apply { parameters.append("ApiKey", token) }.buildString()
}

// The server gives paths such as `/videos/{id}/master.m3u8?...`; they hang off its address.
private fun serverUrl(baseUrl: String, path: String): String = when {
    path.startsWith("http://", ignoreCase = true) || path.startsWith("https://", ignoreCase = true) -> path
    path.startsWith("/") -> baseUrl.trimEnd('/') + path
    else -> baseUrl.trimEnd('/') + "/" + path
}
