package app.vibeyfin.ios

import app.vibeyfin.domain.model.SeerrCompanyKind
import app.vibeyfin.domain.model.SeerrMediaType
import app.vibeyfin.ui.seerr.MyRequestsUiState
import app.vibeyfin.ui.seerr.MyRequestsViewModel
import app.vibeyfin.ui.seerr.RequestFilter
import app.vibeyfin.ui.seerr.SeerrCollectionUiState
import app.vibeyfin.ui.seerr.SeerrCollectionViewModel
import app.vibeyfin.ui.seerr.SeerrCompanyUiState
import app.vibeyfin.ui.seerr.SeerrCompanyViewModel
import app.vibeyfin.ui.seerr.SeerrHomeUiState
import app.vibeyfin.ui.seerr.SeerrHomeViewModel
import app.vibeyfin.ui.seerr.SeerrListKind
import app.vibeyfin.ui.seerr.SeerrListUiState
import app.vibeyfin.ui.seerr.SeerrListViewModel
import app.vibeyfin.ui.seerr.SeerrPersonUiState
import app.vibeyfin.ui.seerr.SeerrPersonViewModel
import org.koin.core.parameter.parametersOf

/** Seerr's rows on Home (My requests and the discover rows), as SwiftUI needs them. */
class SeerrHomeModel {
    private val host = ViewModelHost(SeerrHomeViewModel::class) { it.get<SeerrHomeViewModel>() }

    fun observe(onChange: (SeerrHomeUiState) -> Unit) = host.observe(host.viewModel.uiState, onChange)

    fun onRefresh() = host.viewModel.onRefresh()

    fun onForeground() = host.viewModel.onForeground()

    fun close() = host.close()
}

/** A discover list's See all page. */
class SeerrListModel(kind: SeerrListKind) {
    private val host = ViewModelHost(SeerrListViewModel::class) { it.get<SeerrListViewModel> { parametersOf(kind) } }

    fun observe(onChange: (SeerrListUiState) -> Unit) = host.observe(host.viewModel.uiState, onChange)

    fun onRetry() = host.viewModel.onRetry()

    fun onLoadMore() = host.viewModel.onLoadMore()

    fun onTypeFilter(type: SeerrMediaType?) = host.viewModel.onTypeFilter(type)

    fun close() = host.close()
}

/** The My requests page. */
class MyRequestsModel {
    private val host = ViewModelHost(MyRequestsViewModel::class) { it.get<MyRequestsViewModel>() }

    fun observe(onChange: (MyRequestsUiState) -> Unit) = host.observe(host.viewModel.uiState, onChange)

    fun onFilter(filter: RequestFilter) = host.viewModel.onFilter(filter)

    fun onLoadMore() = host.viewModel.onLoadMore()

    fun onRetry() = host.viewModel.onRetry()

    fun close() = host.close()
}

/** A TMDB collection's Seerr page and its request sheet. */
class SeerrCollectionModel(collectionId: Int) {
    private val host = ViewModelHost(SeerrCollectionViewModel::class) { it.get<SeerrCollectionViewModel> { parametersOf(collectionId) } }

    fun observe(onChange: (SeerrCollectionUiState) -> Unit): Unit = host.observe(host.viewModel.uiState, onChange)

    fun onRetry(): Unit = host.viewModel.onRetry()

    fun onRequestMissing(): Unit = host.viewModel.onRequestMissing()

    fun onPickerQuality(is4k: Boolean): Unit = host.viewModel.onPickerQuality(is4k)

    fun onPickerProfile(id: Int): Unit = host.viewModel.onPickerProfile(id)

    fun onPickerConfirm(): Unit = host.viewModel.onPickerConfirm()

    fun onPickerDismiss(): Unit = host.viewModel.onPickerDismiss()

    fun onRetryRequest(): Unit = host.viewModel.onRetryRequest()

    fun onNoticeShown(): Unit = host.viewModel.onNoticeShown()

    fun close(): Unit = host.close()
}

/** A studio's or network's Seerr page. */
class SeerrCompanyModel(kind: SeerrCompanyKind, companyId: Int) {
    private val host = ViewModelHost(SeerrCompanyViewModel::class) { it.get<SeerrCompanyViewModel> { parametersOf(kind, companyId) } }

    fun observe(onChange: (SeerrCompanyUiState) -> Unit): Unit = host.observe(host.viewModel.uiState, onChange)

    fun onRetry(): Unit = host.viewModel.onRetry()

    fun onLoadMore(): Unit = host.viewModel.onLoadMore()

    fun close(): Unit = host.close()
}

/** A person's Seerr page. */
class SeerrPersonModel(personId: Int) {
    private val host = ViewModelHost(SeerrPersonViewModel::class) { it.get<SeerrPersonViewModel> { parametersOf(personId) } }

    fun observe(onChange: (SeerrPersonUiState) -> Unit): Unit = host.observe(host.viewModel.uiState, onChange)

    fun onRetry(): Unit = host.viewModel.onRetry()

    fun onLibraryPersonOpened(): Unit = host.viewModel.onLibraryPersonOpened()

    fun close(): Unit = host.close()
}
