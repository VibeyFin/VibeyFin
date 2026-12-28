package app.vibeyfin.ui.quickconnect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.vibeyfin.domain.ConnectionManager
import app.vibeyfin.domain.ConnectionState
import app.vibeyfin.domain.PinLock
import app.vibeyfin.domain.accountOrNull
import app.vibeyfin.ui.common.Strings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** What a scanned Quick Connect link does once the app is inside a profile. */
sealed interface QuickConnectLinkRoute {
    /** Opens the approval screen with [code] filled in; approving stays a tap. */
    data class Approve(val code: String) : QuickConnectLinkRoute

    data class Refused(val message: String) : QuickConnectLinkRoute
}

/**
 * Turns a `vibeyfin://quick-connect` link, scanned from a TV's QR code, into the approval screen with the code filled in.
 * It never approves by itself, never signs a profile in, and waits until the app is inside a profile. A link for another
 * server, or for a profile whose PIN guards Settings, is refused with a message instead.
 */
class QuickConnectLinkViewModel(
    private val connection: ConnectionManager,
    private val pins: PinLock,
) : ViewModel() {
    private val pending = MutableStateFlow<QuickConnectLink?>(null)
    private val inApp = MutableStateFlow(false)
    private val _route = MutableStateFlow<QuickConnectLinkRoute?>(null)
    val route: StateFlow<QuickConnectLinkRoute?> = _route.asStateFlow()

    init {
        viewModelScope.launch {
            combine(pending, connection.state, inApp) { link, state, inApp -> if (inApp) link?.let { it to state } else null }
                .collect { pair -> pair?.let { (link, state) -> resolve(link, state) } }
        }
    }

    fun onLinkOpened(url: String) {
        QuickConnectLink.parse(url)?.let { pending.value = it }
    }

    /** Whether the app is past startup and "Who's watching?", inside a signed-in profile; nothing is routed before that. */
    fun onInApp(inApp: Boolean) {
        this.inApp.value = inApp
    }

    fun onRouted() {
        _route.value = null
    }

    private suspend fun resolve(link: QuickConnectLink, state: ConnectionState) {
        val account = state.accountOrNull() ?: return
        if (pending.value != link) return

        val route: QuickConnectLinkRoute = when {
            account.serverId != link.serverId -> QuickConnectLinkRoute.Refused(Strings.quickConnectLinkOtherServer)
            pins.gates(account.serverId, account.userId).openSettings -> QuickConnectLinkRoute.Refused(Strings.quickConnectLinkNeedsPin)
            else -> QuickConnectLinkRoute.Approve(link.code)
        }

        pending.compareAndSet(link, null)
        _route.value = route
    }
}
