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

/** "Request more seasons" on a library show's page; null while Seerr has no season of it left to ask for. */
val LocalRequestMoreSeasons = compositionLocalOf<(() -> Unit)?> { null }

/** Hosts Seerr's request sheet for a library show; returns null while it has no season left to ask for. */
@Composable
fun rememberRequestMoreSeasons(tmdbId: Int, onNotice: (String) -> Unit): (() -> Unit)? {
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

    return if (state.canRequest) viewModel::onRequest else null
}
