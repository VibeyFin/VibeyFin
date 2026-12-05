package app.vibeyfin.ui.banner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.vibeyfin.domain.OfflineMode
import app.vibeyfin.ui.common.Strings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** Going offline is said once, as a toast; coming back online says nothing. */
class AppBannerViewModel(offline: OfflineMode) : ViewModel() {
    private val _toast = MutableStateFlow<String?>(null)

    /** What the toast says, once, as the app goes offline; [onToastShown] once it is up. */
    val toast: StateFlow<String?> = _toast.asStateFlow()

    init {
        viewModelScope.launch {
            combine(offline.isOffline, offline.manual) { isOffline, manual ->
                when {
                    manual -> Strings.offlineModeToast
                    isOffline -> Strings.offlineToast
                    else -> null
                }
            }.distinctUntilChanged().collect { message -> if (message != null) _toast.value = message }
        }
    }

    fun onToastShown() {
        _toast.value = null
    }
}
