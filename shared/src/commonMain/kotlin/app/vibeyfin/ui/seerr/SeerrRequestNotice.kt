package app.vibeyfin.ui.seerr

import app.vibeyfin.data.api.ApiError
import app.vibeyfin.domain.RequestOutcome
import app.vibeyfin.domain.model.SeerrMediaType
import app.vibeyfin.ui.common.Strings

/** What to tell the profile about a request of [type] that wasn't sent; null for one that was. */
internal fun RequestOutcome.problemNotice(type: SeerrMediaType): SeerrNotice? = when (this) {
    is RequestOutcome.Sent -> null

    is RequestOutcome.QuotaReached -> {
        val left = quota?.forType(type)
        val text = if (left != null && left.remaining > 0) {
            SeerrMessages.tooManySeasons(left.remaining)
        } else {
            SeerrMessages.quotaReached(left?.limit, left?.days, movies = type == SeerrMediaType.Movie)
        }
        SeerrNotice(text, failure = true)
    }

    RequestOutcome.AlreadyRequested -> SeerrNotice(SeerrMessages.ALREADY_REQUESTED, failure = true)

    RequestOutcome.NotAllowed -> SeerrNotice(SeerrMessages.NOT_ALLOWED, failure = true)

    is RequestOutcome.Failed -> {
        val text = if (error == ApiError.Network) SeerrMessages.REQUEST_UNREACHABLE else SeerrMessages.REQUEST_FAILED
        SeerrNotice(text, SeerrNoticeAction.TryAgain, Strings.tryAgain, failure = true)
    }
}
