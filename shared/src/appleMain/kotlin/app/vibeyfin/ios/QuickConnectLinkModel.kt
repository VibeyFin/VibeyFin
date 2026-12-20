package app.vibeyfin.ios

import app.vibeyfin.ui.quickconnect.QuickConnectLinkRoute
import app.vibeyfin.ui.quickconnect.QuickConnectLinkViewModel

class QuickConnectLinkModel {
    private val host = ViewModelHost(QuickConnectLinkViewModel::class) { it.get<QuickConnectLinkViewModel>() }

    fun observe(onChange: (QuickConnectLinkRoute?) -> Unit) = host.observe(host.viewModel.route, onChange)

    fun onLinkOpened(url: String) = host.viewModel.onLinkOpened(url)

    fun onInApp(inApp: Boolean) = host.viewModel.onInApp(inApp)

    fun onRouted() = host.viewModel.onRouted()

    fun close() = host.close()
}
