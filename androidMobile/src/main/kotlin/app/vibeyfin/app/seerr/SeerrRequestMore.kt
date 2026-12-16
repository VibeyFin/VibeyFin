package app.vibeyfin.app.seerr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vibeyfin.domain.model.SeerrMediaType
import app.vibeyfin.ui.seerr.SeerrTitleViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/** "Request more seasons" beside Play: a skeleton while Seerr is asked ([loading]), then [onRequest]. */
class RequestMoreSeasons(val loading: Boolean, val onRequest: () -> Unit)

/** "Request more seasons" on a library show's page; null once Seerr has no season of it left to ask for. */
val LocalRequestMoreSeasons = compositionLocalOf<RequestMoreSeasons?> { null }

/** Hosts Seerr's request sheet for a library show. */
@Composable
fun rememberRequestMoreSeasons(tmdbId: Int, onNotice: (String) -> Unit): RequestMoreSeasons? {
    val viewModel: SeerrTitleViewModel = koinViewModel(key = "seerr-request-$tmdbId", parameters = { parametersOf(SeerrMediaType.Show, tmdbId) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect

        viewModel.onNoticeShown()
        onNotice(notice.text)
    }

    state.picker?.let { picker ->
        SeerrSeasonPickerSheet(
            picker = picker,
            sending = state.sending,
            onAllMissing = viewModel::onPickerAllMissing,
            onSeason = viewModel::onPickerSeason,
            onQuality = viewModel::onPickerQuality,
            onProfile = viewModel::onPickerProfile,
            onConfirm = viewModel::onPickerConfirm,
            onDismiss = viewModel::onPickerDismiss,
        )
    }

    return when {
        state.loading -> RequestMoreSeasons(loading = true, onRequest = {})
        state.canRequest -> RequestMoreSeasons(loading = false, onRequest = viewModel::onRequest)
        else -> null
    }
}
