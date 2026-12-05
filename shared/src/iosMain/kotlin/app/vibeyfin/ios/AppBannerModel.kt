package app.vibeyfin.ios

import app.vibeyfin.ui.banner.AppBannerViewModel

/** The offline toast of [AppBannerViewModel] as SwiftUI needs it: its words once, then null after [onToastShown]. */
class AppBannerModel {
    private val host = ViewModelHost(AppBannerViewModel::class) { it.get<AppBannerViewModel>() }

    fun observeToast(onChange: (String?) -> Unit) = host.observe(host.viewModel.toast, onChange)

    fun onToastShown() = host.viewModel.onToastShown()

    fun close() = host.close()
}
