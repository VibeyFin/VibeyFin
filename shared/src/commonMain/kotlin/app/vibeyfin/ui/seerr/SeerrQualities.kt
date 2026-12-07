package app.vibeyfin.ui.seerr

import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.domain.SeerrRepository
import app.vibeyfin.domain.model.QualityOptions
import app.vibeyfin.domain.model.SeerrMediaType
import app.vibeyfin.domain.model.SeerrQuality
import app.vibeyfin.ui.common.Strings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The quality profiles a request sheet offers for [type], read once per tier (false standard, true 4K). */
internal class SeerrQualities(private val repository: SeerrRepository, private val type: SeerrMediaType) {
    // Null where Seerr has no server for the tier.
    private val read = mutableMapOf<Boolean, QualityOptions?>()
    private val reading = mutableSetOf<Boolean>()

    fun isLoading(is4k: Boolean): Boolean = is4k in reading

    /** Reads the tier's profiles unless they are read or on their way; [onChange] runs as the read starts and as it ends. */
    fun load(scope: CoroutineScope, is4k: Boolean, onChange: () -> Unit) {
        if (is4k in read || is4k in reading) return
        reading += is4k
        onChange()
        scope.launch {
            val result = repository.qualityOptions(type, is4k)
            reading -= is4k
            // Only an answer is kept: after a failure the next time the sheet opens asks again (this time Seerr's default is used)
            if (result is ApiResult.Success) read[is4k] = result.value
            onChange()
        }
    }

    /** The sheet's rows, with [chosen] (or the server's default) selected. */
    fun rows(is4k: Boolean, chosen: Int?): List<SeerrQualityRow> {
        val options = read[is4k]
        val selected = chosen ?: options?.defaultProfileId
        return options?.profiles.orEmpty().map { SeerrQualityRow(it.id, it.name ?: Strings.seerrQualityNumber(it.id), selected = it.id == selected) }
    }

    /** What the request asks for: [chosen], or the server's default, on that tier's server; null when there is nothing to choose. */
    fun choice(is4k: Boolean, chosen: Int?): SeerrQuality? {
        val options = read[is4k] ?: return null
        val profile = chosen ?: options.defaultProfileId ?: return null
        return SeerrQuality(options.serverId, profile)
    }
}
