package app.vibeyfin.domain

import app.vibeyfin.data.api.ClientInfo
import app.vibeyfin.data.api.CodecProfileDto
import app.vibeyfin.data.api.DeviceProfileDto
import app.vibeyfin.data.api.DirectPlayProfileDto
import app.vibeyfin.data.api.ProfileConditionDto
import app.vibeyfin.data.api.SubtitleProfileDto
import app.vibeyfin.data.api.TranscodingProfileDto

/**
 * What this device's player can decode, in the server's names (`h264`, `aac`, `mkv`). The server
 * plays a file directly only when its container and codecs are all listed here; otherwise it
 * remuxes or transcodes.
 */
data class PlaybackCapabilities(
    /** Containers the player opens directly, e.g. `mp4`, `mkv`. */
    val containers: List<String>,
    val videoCodecs: List<String>,
    val audioCodecs: List<String>,
    /**
     * Text subtitle formats the player loads from a separate file (`srt`, `vtt`, `ass`). The server
     * sends the chosen track as one of these; a subtitle it can't send that way (an image-based one,
     * or any when this is empty) is burned into the video instead, which means a transcode.
     */
    val subtitleFormats: List<String> = emptyList(),
    /**
     * Subtitle formats the player reads out of the video file itself, text and image-based alike. The
     * server then leaves the track in the stream (`Embed`) instead of burning it in, and the player
     * shows the one the state marks as selected.
     */
    val embeddedSubtitleFormats: List<String> = emptyList(),
    /**
     * Text subtitle codecs the player takes as a file it fetches itself, from the server's subtitle
     * endpoint by track index. No delivery method from the server is needed, so every such track in the
     * file can be shown without a new stream.
     */
    val fetchedSubtitleCodecs: List<String> = emptyList(),
    /**
     * Video codecs the player takes inside the server's HLS stream. A file in one of these is repackaged
     * (a remux) instead of re-encoded when only its container or audio is the problem.
     */
    val streamVideoCodecs: List<String> = listOf("h264"),
    /** The player can switch to an audio track other than the file's first; without it the server sends a remux with the chosen one. */
    val switchesAudio: Boolean = true,
)

/** Reports [PlaybackCapabilities] for this device. Bound per platform in `platformModule()`. */
interface PlaybackCapabilitiesSource {
    fun current(): PlaybackCapabilities

    /** The players to try for a video, in order, each with what it can play. Platforms with one player have the one. */
    fun candidates(): List<EngineCapabilities> = listOf(EngineCapabilities(PlaybackEngineChoice.Native, current()))
}

/** What [engine] can play. */
data class EngineCapabilities(val engine: PlaybackEngineChoice, val capabilities: PlaybackCapabilities)

/**
 * The bitrate the Maximum quality choice asks the server for, in bits per second. Above it the
 * server transcodes down, even when the device could decode the file. Generous because most servers
 * are on the same network. A lower quality is a profile setting ([ProfileSettings.maxStreamingBitrate]).
 */
const val MAX_STREAMING_BITRATE = 60_000_000

/** The bitrate to ask for given a quality setting: 0 is Maximum, anything else is the cap itself. */
fun effectiveBitrate(setting: Int): Int = if (setting == 0) MAX_STREAMING_BITRATE else setting

private const val VIDEO = "Video"

// Optional: a stream that doesn't say (no level in its metadata) is judged by the player instead.
private fun lessThanOrEqual(property: String, value: String) = ProfileConditionDto(condition = "LessThanEqual", property = property, value = value, isRequired = false)

// Transcodes are always AAC stereo in HLS, and H.264 unless the file's own codec can be carried as it is.
private const val TRANSCODE_AUDIO = "aac"

/**
 * The most a phone's hardware decoder is trusted with for [codec], whatever the container: 10-bit H.264 and very high levels
 * are where it gives up. Levels are as the server counts them (level × 10). Streaming states them to the server as codec
 * profile conditions, and a downloaded file is held to the same limits, so both choose a player the same way.
 */
internal data class VideoLimit(val codec: String, val maxLevel: Int? = null, val maxBitDepth: Int? = null) {
    /** A file that doesn't say its level or bit depth passes: the player judges it. */
    fun allows(level: Int?, bitDepth: Int?) = (maxLevel == null || level == null || level <= maxLevel) && (maxBitDepth == null || bitDepth == null || bitDepth <= maxBitDepth)
}

// 5.2 is the newest H.264 level common phone decoders handle.
internal val VIDEO_LIMITS = listOf(
    VideoLimit("h264", maxLevel = 52, maxBitDepth = 8),
    VideoLimit("hevc", maxBitDepth = 10),
)

/**
 * What Google's Default Media Receiver plays on every Cast device, the oldest Chromecast included: the receiver can't be
 * asked, so this is the common ground. A file outside it is remuxed or transcoded to H.264 and AAC in HLS.
 */
val CAST_RECEIVER_CAPABILITIES = PlaybackCapabilities(
    containers = listOf("mp4", "m4v", "webm"),
    videoCodecs = listOf("h264", "vp8"),
    audioCodecs = listOf("aac", "mp3", "opus", "vorbis", "flac"),
    subtitleFormats = listOf("vtt"),
    switchesAudio = false,
)

// H.264 level 4.1 at 8 bits is the most the first Chromecasts decode.
internal val CAST_VIDEO_LIMITS = listOf(VideoLimit("h264", maxLevel = 41, maxBitDepth = 8))

/** Whether a [codec] video with this [level] and [bitDepth] is within [VIDEO_LIMITS]; a codec with no limit always is. */
internal fun withinVideoLimits(codec: String, level: Int?, bitDepth: Int?) = VIDEO_LIMITS.firstOrNull { it.codec == codec }?.allows(level, bitDepth) ?: true

internal fun PlaybackCapabilities.toDeviceProfile(maxBitrate: Int, videoLimits: List<VideoLimit> = VIDEO_LIMITS): DeviceProfileDto = DeviceProfileDto(
    name = ClientInfo.CLIENT_NAME,
    maxStreamingBitrate = maxBitrate,
    maxStaticBitrate = maxBitrate,
    directPlayProfiles = listOf(
        DirectPlayProfileDto(
            container = containers.joinToString(","),
            type = VIDEO,
            videoCodec = videoCodecs.joinToString(","),
            audioCodec = audioCodecs.joinToString(","),
        ),
    ),
    transcodingProfiles = listOf(
        TranscodingProfileDto(
            container = "ts",
            type = VIDEO,
            protocol = "hls",
            context = "Streaming",
            videoCodec = streamVideoCodecs.joinToString(","),
            audioCodec = TRANSCODE_AUDIO,
            maxAudioChannels = "2",
            minSegments = 1,
            breakOnNonKeyFrames = true,
        ),
    ),
    subtitleProfiles = subtitleFormats.map { SubtitleProfileDto(format = it, method = "External") } +
        embeddedSubtitleFormats.map { SubtitleProfileDto(format = it, method = "Embed") },
    codecProfiles = videoLimits.map { limit ->
        CodecProfileDto(
            type = VIDEO,
            codec = limit.codec,
            conditions = listOfNotNull(
                limit.maxLevel?.let { lessThanOrEqual("VideoLevel", it.toString()) },
                limit.maxBitDepth?.let { lessThanOrEqual("VideoBitDepth", it.toString()) },
            ),
        )
    } + listOfNotNull(FIRST_AUDIO_ONLY.takeUnless { switchesAudio }),
)

private val FIRST_AUDIO_ONLY = CodecProfileDto(
    type = "VideoAudio",
    conditions = listOf(ProfileConditionDto(condition = "Equals", property = "IsSecondaryAudio", value = "false", isRequired = false)),
)
