package app.vibeyfin.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.dev.DevFlagToggle
import app.vibeyfin.dev.DevFlags
import app.vibeyfin.domain.AppTab
import app.vibeyfin.domain.AuthRepository
import app.vibeyfin.domain.CardSize
import app.vibeyfin.domain.ConnectionManager
import app.vibeyfin.domain.ConnectionState
import app.vibeyfin.domain.DevicePreferences
import app.vibeyfin.domain.DownloadRepository
import app.vibeyfin.domain.FilterOption
import app.vibeyfin.domain.GridDensity
import app.vibeyfin.domain.HomeLayout
import app.vibeyfin.domain.HomeRowSetting
import app.vibeyfin.domain.ItemLayout
import app.vibeyfin.domain.ItemSection
import app.vibeyfin.domain.ItemSectionSetting
import app.vibeyfin.domain.Language
import app.vibeyfin.domain.LanguagePreferences
import app.vibeyfin.domain.LanguagePrefs
import app.vibeyfin.domain.LibraryRepository
import app.vibeyfin.domain.PinGates
import app.vibeyfin.domain.PinLock
import app.vibeyfin.domain.ProfilePolicy
import app.vibeyfin.domain.ProfileSettingDefinitions
import app.vibeyfin.domain.ProfileSettings
import app.vibeyfin.domain.ProfileValues
import app.vibeyfin.domain.RowArtwork
import app.vibeyfin.domain.RowLook
import app.vibeyfin.domain.SearchHistory
import app.vibeyfin.domain.SeerrConnection
import app.vibeyfin.domain.SeerrState
import app.vibeyfin.domain.ServerRepository
import app.vibeyfin.domain.SubtitleMode
import app.vibeyfin.domain.TabLayout
import app.vibeyfin.domain.TabSetting
import app.vibeyfin.domain.ThemeIds
import app.vibeyfin.domain.accountOrNull
import app.vibeyfin.domain.model.Account
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.domain.model.ProfileRef
import app.vibeyfin.domain.model.Server
import app.vibeyfin.domain.rowLookOffer
import app.vibeyfin.i18n.AppLanguage
import app.vibeyfin.i18n.Texts
import app.vibeyfin.ui.common.KidsGuard
import app.vibeyfin.ui.common.PinGate
import app.vibeyfin.ui.common.PinPrompt
import app.vibeyfin.ui.common.PinReason
import app.vibeyfin.ui.common.PinSheetControls
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.home.homeLibraryRows
import app.vibeyfin.ui.item.ShownRatings
import app.vibeyfin.ui.search.SearchFilter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    /** The Settings tree, one page per id; draw a page's [SettingsPage.visibleOnly]. */
    val pages: Map<SettingsPageId, SettingsPage> = settingsPages(SettingsValues()),
    /** Whether there is a signed-in profile whose settings are shown below the device ones. */
    val hasProfile: Boolean = false,
    /** Sign out was tapped and waits for the confirmation. */
    val confirmSignOut: Boolean = false,
    /** "Delete downloaded files" was tapped and waits for the confirmation. */
    val confirmPurgeDownloads: Boolean = false,
    /** "Reset all settings" was tapped and waits for the confirmation. */
    val confirmResetAll: Boolean = false,
    /** Home's rows for the Home rows page's editor ([CustomKind.HomeRowsEditor]), in the profile's order. */
    val homeRows: List<HomeRowEntry> = emptyList(),
    /** A title page's sections for the Title pages page's editor ([CustomKind.ItemSectionsEditor]), in the profile's order. */
    val itemSections: List<HomeRowEntry> = emptyList(),
    /** The tabs for the Tabs page's editor ([CustomKind.TabsEditor]), in the profile's order. */
    val tabs: List<HomeRowEntry> = emptyList(),
    /** The row whose own page is open, for its preview ([CustomKind.RowLookPreview]). */
    val homeRowLook: HomeRowLookEntry? = null,
    /** The connected server's id, for the native app to open "Who's watching?" there after Switch profile or Sign out. Empty when disconnected. */
    val serverId: String = "",
    /** A kids profile is signed in; its pages leave out Advanced, Sign out and Notifications. */
    val kidsProfile: Boolean = false,
    /** The PIN sheet, while one is open. */
    val pinPrompt: PinPrompt? = null,
    /**
     * Settings waits for the profile's PIN, or has not yet found out whether it needs one: draw no pages while true, only a
     * progress indicator (and the PIN sheet once it is asked). It starts true so a gated profile never sees its settings flash by.
     */
    val locked: Boolean = true,
    /** The PIN to open Settings was dismissed: the native screen goes back. */
    val leave: Boolean = false,
    /** The connection is Disconnected (switch profile, sign out), not merely expired: the native screen leaves. */
    val disconnected: Boolean = false,
    /**
     * One-shot: notifications were just switched on, so the native screen asks the OS for notification permission and
     * then calls [SettingsViewModel.onNotificationPermissionRequested]. If the OS says no, it calls
     * [SettingsViewModel.onNotificationPermissionDenied].
     */
    val requestNotificationPermission: Boolean = false,
    /**
     * One-shot: the page the native screen should close, as after picking a language from its list. The screen showing that page goes
     * back and calls [SettingsViewModel.onPageClosed]. Null otherwise.
     */
    val closePage: SettingsPageId? = null,
)

/** Device-wide settings from [DevicePreferences] and the signed-in profile's from the database, built into pages by [settingsPages]. */
class SettingsViewModel(
    private val preferences: DevicePreferences,
    private val profileSettings: ProfileSettings,
    private val connection: ConnectionManager,
    private val servers: ServerRepository,
    private val pins: PinLock,
    private val policy: ProfilePolicy,
    private val languagePreferences: LanguagePreferences,
    auth: AuthRepository,
    private val downloads: DownloadRepository,
    private val library: LibraryRepository,
    private val applicationScope: CoroutineScope,
    private val appVersion: String = "",
    private val subtitleStyleApplies: Boolean = true,
    private val downloadAlerts: Boolean = false,
    seerr: SeerrConnection? = null,
    private val appLanguages: List<AppLanguage> = emptyList(),
    language: StateFlow<String> = Texts.language,
    private val searchHistory: SearchHistory? = null,
    private val devFlags: DevFlags? = null,
) : ViewModel(),
    PinSheetControls {
    private val confirmSignOut = MutableStateFlow(false)
    private val confirmPurgeDownloads = MutableStateFlow(false)
    private val confirmResetAll = MutableStateFlow(false)
    private val genres = MutableStateFlow<List<FilterOption>?>(null)
    private val homeLibraries = MutableStateFlow<List<MediaItem>>(emptyList())
    private val openRow = MutableStateFlow<String?>(null)
    private var genreLoad: Job? = null
    private val pin = PinGate(pins, auth, viewModelScope)
    private val kidsGuard = KidsGuard(profileSettings)

    // The profile whose PIN to open Settings is known not to be needed or has been entered. Only the gate collector below and a passed
    // PIN set it; the state is locked for every other profile, so the lock comes from the data and not from which collector ran first.
    private val unlockedFor = MutableStateFlow<ProfileKey?>(null)
    private val leave = MutableStateFlow(false)
    private val requestNotificationPermission = MutableStateFlow(false)
    private val notificationsBlocked = MutableStateFlow(false)
    private val policyState = MutableStateFlow<PolicyState>(PolicyState.Loading)
    private var policyLoad: Job? = null
    private val languagePrefs = MutableStateFlow<LanguagePrefs?>(null)
    private val languages = MutableStateFlow<List<Language>>(emptyList())
    private val languageStatus = MutableStateFlow<LanguageStatus>(LanguageStatus.Loading)
    private val searches = MutableStateFlow<Map<SettingsPageId, String>>(emptyMap())
    private val closePage = MutableStateFlow<SettingsPageId?>(null)
    private var languageLoad: Job? = null

    init {
        // Decided per profile as the connection gets one, so Settings opened before the profile is signed in still asks.
        // The same profile coming back (Forgot PIN signs in again) is not asked twice.
        viewModelScope.launch {
            connection.state
                .map { it.accountOrNull() }
                .distinctUntilChangedBy { it?.serverId to it?.userId }
                .collect { account ->
                    // Limits read for the previous profile must not show for this one.
                    policyLoad?.cancel()
                    policyState.value = PolicyState.Loading
                    // Nor its languages: they are read afresh for each profile, so the root row can sum them up.
                    languageLoad?.cancel()
                    languagePrefs.value = null
                    languages.value = emptyList()
                    languageStatus.value = LanguageStatus.Loading
                    searches.value = emptyMap()
                    genreLoad?.cancel()
                    genres.value = null
                    homeLibraries.value = emptyList()
                    if (account != null) loadLanguages()
                    if (account != null) loadGenres()
                    // A profile met again (after Disconnected) is decided again.
                    unlockedFor.value = null
                    if (account == null) return@collect
                    val key = account.key()
                    if (pins.gates(account.serverId, account.userId).openSettings) {
                        pin.ask(PinReason.OpenSettings, account.serverId, account.userId, account.name, onDismiss = { leave.value = true }) {
                            unlockedFor.value = key
                        }
                    } else {
                        unlockedFor.value = key
                    }
                }
        }
        // A dialog left open while the connection drops (a revoked token, say) would otherwise wait for a session that is gone.
        viewModelScope.launch {
            connection.state.collect {
                if (it !is ConnectionState.Connected) {
                    confirmSignOut.value = false
                    confirmPurgeDownloads.value = false
                    confirmResetAll.value = false
                }
            }
        }
    }

    // Each source with the value it starts from. A Room or DataStore read starts from null ("not read yet"), so the page is drawn from
    // the defaults at once and no source that is slow on a cold start, or right after a sign-in, holds the others back.
    private val sources: List<Pair<Flow<Any?>, Any?>> = listOf(
        unread(preferences.alwaysAskWhoIsWatching),
        profileSettings.values to ProfileValues(null),
        live(connection.state),
        servers.servers.onStart { emit(emptyList()) } to emptyList<Server>(),
        live(confirmSignOut),
        live(pin.prompt),
        live(unlockedFor),
        live(leave),
        live(policyState),
        live(requestNotificationPermission),
        live(notificationsBlocked),
        unread(preferences.offlineMode),
        live(languagePrefs),
        live(languages),
        live(languageStatus),
        live(searches),
        live(closePage),
        live(confirmPurgeDownloads),
        live(seerr?.state ?: MutableStateFlow<SeerrState>(SeerrState.Hidden)),
        unread(preferences.appLanguage),
        live(language),
        live(confirmResetAll),
        live(genres),
        live(homeLibraries),
        live(openRow),
        (devFlags?.toggleChanges ?: flowOf(emptyList<DevFlagToggle>())) to (devFlags?.toggles() ?: emptyList<DevFlagToggle>()),
    )

    /** Eager, so the reads start with the ViewModel and not when the screen first draws. */
    val uiState: StateFlow<SettingsUiState> = combine(sources.map { it.first }) { state(it.asList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, state(sources.map { it.second }))

    private fun state(v: List<Any?>): SettingsUiState {
        val defaults = SettingsValues()
        val connected = v[CONNECTION] as? ConnectionState.Connected
        val profile = connected?.account?.key()
        val settings = (v[PROFILE] as ProfileValues).shownFor(connected?.account?.let { ProfileRef(it.serverId, it.userId) })

        // The saved server, not the one the connection started with: addresses can be added later.
        val server = (v[SERVERS] as List<*>).filterIsInstance<Server>().firstOrNull { it.id == connected?.server?.id } ?: connected?.server
        val kids = settings.readOrNull(ProfileSettingDefinitions.KidsProfile)
        val values = SettingsValues(
            alwaysAskWhoIsWatching = v[ALWAYS_ASK] as Boolean? ?: defaults.alwaysAskWhoIsWatching,
            appLanguage = v[APP_LANGUAGE] as String?,
            appLanguages = appLanguages,
            appVersion = appVersion,
            subtitleStyleApplies = subtitleStyleApplies,
            hasProfile = settings.hasProfile,
            // Until the flag is read a signed-in profile counts as a kids one, so rows a kids profile must not see never flash by.
            kidsProfile = kids ?: settings.hasProfile,
            pinGates = settings[ProfileSettingDefinitions.PinGateSwitches],
            policy = v[POLICY] as PolicyState,
            notificationsEnabled = settings[ProfileSettingDefinitions.NotificationsEnabled],
            notificationScope = settings[ProfileSettingDefinitions.NotificationScope],
            newTitlesCheckHours = settings[ProfileSettingDefinitions.NewTitlesCheckHours],
            downloadNotifications = settings[ProfileSettingDefinitions.DownloadNotifications],
            downloadAlerts = downloadAlerts,
            notificationsBlocked = v[NOTIFICATIONS_BLOCKED] as Boolean,
            showPlaybackStats = settings[ProfileSettingDefinitions.ShowPlaybackStats],
            bingeThreshold = settings[ProfileSettingDefinitions.BingeThreshold],
            homeGenreRows = settings[ProfileSettingDefinitions.HomeGenreRows],
            homeHeroItems = settings[ProfileSettingDefinitions.HomeHeroItems],
            showWatchedInRows = settings[ProfileSettingDefinitions.ShowWatchedInRows],
            skipBackSeconds = settings[ProfileSettingDefinitions.SkipBackSeconds],
            skipForwardSeconds = settings[ProfileSettingDefinitions.SkipForwardSeconds],
            autoSkipSegments = settings[ProfileSettingDefinitions.AutoSkipSegments],
            bufferAheadSeconds = settings[ProfileSettingDefinitions.BufferAheadSeconds],
            pictureInPicture = settings[ProfileSettingDefinitions.PictureInPicture],
            swipeGestures = settings[ProfileSettingDefinitions.SwipeGestures],
            dimWhenPausedMinutes = settings[ProfileSettingDefinitions.DimWhenPausedMinutes],
            offlineMode = v[OFFLINE_MODE] as Boolean? ?: defaults.offlineMode,
            downloadOverMobile = settings[ProfileSettingDefinitions.DownloadOverMobile],
            storageLimitGb = (settings[ProfileSettingDefinitions.StorageLimitMb] / MB_PER_GB).toInt(),
            maxStreamingBitrate = settings[ProfileSettingDefinitions.MaxStreamingBitrate],
            themeId = settings[ProfileSettingDefinitions.ThemeId],
            captionsFollowSystem = settings[ProfileSettingDefinitions.CaptionsFollowSystem],
            subtitleSize = settings[ProfileSettingDefinitions.SubtitleSize],
            subtitleTextColor = settings[ProfileSettingDefinitions.SubtitleTextColor],
            subtitleBackground = settings[ProfileSettingDefinitions.SubtitleBackground],
            subtitleOpacity = settings[ProfileSettingDefinitions.SubtitleOpacity],
            subtitleBold = settings[ProfileSettingDefinitions.SubtitleBold],
            subtitlePosition = settings[ProfileSettingDefinitions.SubtitlePosition],
            home = homeValues(settings, v),
            player = PlayerSettingsValues(
                seekControls = settings[ProfileSettingDefinitions.SeekControls],
                autoPlayNext = settings[ProfileSettingDefinitions.AutoPlayNext],
                upNextCountdownSeconds = settings[ProfileSettingDefinitions.UpNextCountdownSeconds],
                upNextTiming = settings[ProfileSettingDefinitions.UpNextTiming],
                defaultSpeedPercent = settings[ProfileSettingDefinitions.DefaultSpeedPercent],
                offeredSpeeds = ProfileSettings.offeredSpeeds(settings[ProfileSettingDefinitions.OfferedSpeeds]),
                resumeRewindSeconds = settings[ProfileSettingDefinitions.ResumeRewindSeconds],
                videoFit = settings[ProfileSettingDefinitions.VideoFit],
                controlsHideSeconds = settings[ProfileSettingDefinitions.ControlsHideSeconds],
                showTotalTime = settings[ProfileSettingDefinitions.ShowTotalTime],
                scrubPreviews = settings[ProfileSettingDefinitions.ScrubPreviews],
            ),
            profileName = connected?.account?.name.orEmpty(),
            serverName = server?.name.orEmpty(),
            serverAddresses = server?.addresses.orEmpty(),
            languagePrefs = v[LANGUAGE_PREFS] as LanguagePrefs?,
            languages = v[LANGUAGES].cast(),
            languageStatus = v[LANGUAGE_STATUS] as LanguageStatus,
            searches = v[SEARCHES].cast(),
            seerrStatus = seerrStatus(v[SEERR] as SeerrState),
            devToggles = v[DEV_TOGGLES].cast(),
        )
        return SettingsUiState(
            pages = settingsPages(values),
            hasProfile = values.hasProfile,
            confirmSignOut = v[CONFIRM_SIGN_OUT] as Boolean,
            confirmPurgeDownloads = v[CONFIRM_PURGE_DOWNLOADS] as Boolean,
            confirmResetAll = v[CONFIRM_RESET_ALL] as Boolean,
            homeRows = values.home.rows,
            homeRowLook = values.home.row,
            tabs = values.home.tabs,
            itemSections = values.home.itemSections,
            serverId = connected?.server?.id.orEmpty(),
            kidsProfile = kids == true,
            pinPrompt = v[PIN_PROMPT] as PinPrompt?,
            // Locked for a signed-in profile until its gate is known to be off or its PIN was entered; never by default unlocked.
            locked = profile != null && v[UNLOCKED_FOR] != profile,
            leave = v[LEAVE] as Boolean,
            disconnected = v[CONNECTION] is ConnectionState.Disconnected,
            requestNotificationPermission = v[REQUEST_PERMISSION] as Boolean,
            closePage = v[CLOSE_PAGE] as SettingsPageId?,
        )
    }

    /** A developer flag's switch was flipped; [id] is its [ToggleItem.devFlagId]. */
    fun onDevFlag(id: String, value: Boolean) {
        devFlags?.set(id, value)
    }
    // The switches and choices that only save one profile setting; the rest are handled in [onToggle] and [onChoose].
    private val profileToggles: Map<SettingKey, suspend ProfileSettings.(Boolean) -> Unit> = mapOf(
        SettingKey.ShowStats to ProfileSettings::setShowPlaybackStats,
        SettingKey.AutoSkip to ProfileSettings::setAutoSkipSegments,
        SettingKey.PictureInPicture to ProfileSettings::setPictureInPicture,
        SettingKey.SwipeGestures to ProfileSettings::setSwipeGestures,
        SettingKey.ShowWatchedInRows to ProfileSettings::setShowWatchedInRows,
        SettingKey.SeerrInSearch to ProfileSettings::setSeerrInSearch,
        SettingKey.ShowCommunityRating to ProfileSettings::setShowCommunityRating,
        SettingKey.ShowCriticRating to ProfileSettings::setShowCriticRating,
        SettingKey.ShowAgeRating to ProfileSettings::setShowAgeRating,
        SettingKey.CaptionsFollowSystem to ProfileSettings::setCaptionsFollowSystem,
        SettingKey.AutoPlayNext to ProfileSettings::setAutoPlayNext,
        SettingKey.ScrubPreviews to ProfileSettings::setScrubPreviews,
        SettingKey.SubtitleBold to ProfileSettings::setSubtitleBold,
        SettingKey.DownloadNotifications to ProfileSettings::setDownloadNotifications,
        SettingKey.PinOpenProfile to ProfileSettings::setPinOpenProfile,
        SettingKey.PinOpenSettings to ProfileSettings::setPinOpenSettings,
        SettingKey.PinSwitchProfile to ProfileSettings::setPinSwitchProfile,
    )

    private val profileChoices: Map<SettingKey, suspend ProfileSettings.(Int) -> Unit> = mapOf(
        SettingKey.BingeThreshold to ProfileSettings::setBingeThreshold,
        SettingKey.HomeGenreRows to ProfileSettings::setHomeGenreRows,
        SettingKey.LibraryView to ProfileSettings::setLibraryView,
        SettingKey.LibraryGrid to ProfileSettings::setLibraryGrid,
        SettingKey.HomeHeroItems to ProfileSettings::setHomeHeroItems,
        SettingKey.SkipBack to ProfileSettings::setSkipBackSeconds,
        SettingKey.SkipForward to ProfileSettings::setSkipForwardSeconds,
        SettingKey.BufferAhead to ProfileSettings::setBufferAheadSeconds,
        SettingKey.DimWhenPaused to ProfileSettings::setDimWhenPausedMinutes,
        SettingKey.Quality to ProfileSettings::setMaxStreamingBitrate,
        SettingKey.SubtitleSize to ProfileSettings::setSubtitleSize,
        SettingKey.SubtitleColor to ProfileSettings::setSubtitleTextColor,
        SettingKey.SubtitleBackground to ProfileSettings::setSubtitleBackground,
        SettingKey.NotificationScope to ProfileSettings::setNotificationScope,
        SettingKey.NewTitlesCheck to ProfileSettings::setNewTitlesCheckHours,
        SettingKey.SeekControls to ProfileSettings::setSeekControls,
        SettingKey.UpNextCountdown to ProfileSettings::setUpNextCountdownSeconds,
        SettingKey.UpNextTiming to ProfileSettings::setUpNextTiming,
        SettingKey.DefaultSpeed to ProfileSettings::setDefaultSpeedPercent,
        SettingKey.ResumeRewind to ProfileSettings::setResumeRewindSeconds,
        SettingKey.VideoFit to ProfileSettings::setVideoFit,
        SettingKey.ControlsHide to ProfileSettings::setControlsHideSeconds,
        SettingKey.SubtitleOpacity to ProfileSettings::setSubtitleOpacity,
        SettingKey.SubtitlePosition to ProfileSettings::setSubtitlePosition,
        SettingKey.HeroSource to ProfileSettings::setHeroSource,
        SettingKey.HeroHeight to ProfileSettings::setHeroHeight,
        SettingKey.HeroPace to ProfileSettings::setHeroAdvanceSeconds,
    )

    /** A [ToggleItem] was switched. Keys that are not toggles are ignored. */
    fun onToggle(key: SettingKey, value: Boolean) {
        viewModelScope.launch {
            profileToggles[key]?.let { save -> return@launch save(profileSettings, value) }
            when (key) {
                SettingKey.AlwaysAsk -> preferences.setAlwaysAskWhoIsWatching(value)

                SettingKey.OfflineMode -> preferences.setOfflineMode(value)

                // A download that waits for Wi-Fi is looked at again at once.
                SettingKey.DownloadOverMobile -> {
                    profileSettings.setDownloadOverMobile(value)
                    downloads.schedule()
                }

                SettingKey.KidsProfile -> if (value) {
                    profileSettings.setKidsProfile(true)
                } else {
                    // Turning kids mode on needs nothing; turning it off asks for the PIN whenever there is one.
                    guarded(PinReason.KidsOff, { it.hasPin }) { profileSettings.setKidsProfile(false) }
                }

                SettingKey.Notifications -> {
                    // A kids profile has no Notifications page; this keeps a stale toggle from reaching it.
                    if (kidsGuard.isKidsProfile()) return@launch
                    profileSettings.setNotificationsEnabled(value)
                    notificationsBlocked.value = false
                    requestNotificationPermission.value = value
                }

                SettingKey.KeepSearchHistory -> {
                    profileSettings.setKeepSearchHistory(value)
                    if (!value) searchHistory?.clear()
                }

                SettingKey.RowTitles -> editLook { it.copy(titles = value) }

                SettingKey.RowProgress -> editLook { it.copy(progress = value) }

                SettingKey.RowWatched -> editLook { it.copy(watched = value) }

                SettingKey.RowDownloaded -> editLook { it.copy(downloaded = value) }

                SettingKey.RowRating -> editLook { it.copy(rating = value) }

                SettingKey.RememberTracks -> saveLanguages({ it.copy(rememberTracks = value) }) { languagePreferences.setRememberTracks(value) }

                else -> Unit
            }
        }
    }

    /** A switch row was switched: one with a [ToggleItem.code] goes to [onToggleOption], the rest to [onToggle]. */
    fun onSwitch(item: ToggleItem, value: Boolean) {
        val code: String? = item.code

        if (code != null) onToggleOption(item.key, code, value) else onToggle(item.key, value)
    }

    /**
     * A [ToggleItem] with a [ToggleItem.code] was switched: a speed in the menu, by its percent. Turning off the default speed sets the
     * default back to 1x, so playback never starts at a speed the menu doesn't offer. Other keys are ignored.
     */
    fun onToggleOption(key: SettingKey, code: String, value: Boolean) {
        if (key == SettingKey.GenreOption) return toggleGenre(code, value)
        val percent: Int = code.toIntOrNull()?.takeIf { key == SettingKey.SpeedOption } ?: return

        viewModelScope.launch {
            val offered: List<Int> = ProfileSettings.offeredSpeeds(profileSettings.offeredSpeeds.first() ?: ProfileSettings.DEFAULT_OFFERED_SPEEDS)
            val changed: List<Int> = if (value) offered + percent else offered - percent

            profileSettings.setOfferedSpeeds(ProfileSettings.offeredSpeedsValue(changed))
            if (!value && profileSettings.defaultSpeedPercent.first() == percent) profileSettings.setDefaultSpeedPercent(ProfileSettings.DEFAULT_SPEED_PERCENT)
        }
    }

    /** Moves Home's row [id] one place up or down on the Home rows page. */
    fun onMoveHomeRow(id: String, up: Boolean) = editHomeRows { rows ->
        val unlisted: Set<String> = if (uiState.value.homeRows.none { it.id in HomeLayout.SEERR_ROWS }) HomeLayout.SEERR_ROWS else emptySet()

        HomeLayout.move(rows, id, up, unlisted)
    }

    /** The Home rows page's rows were dragged into [ids], the order of every row the page lists. */
    fun onReorderHomeRows(ids: List<String>) = editHomeRows { HomeLayout.reorder(it, ids) }

    /** Shows or hides Home's row [id]. */
    fun onShowHomeRow(id: String, shown: Boolean) = editHomeRows { HomeLayout.show(it, id, shown) }

    private fun homeValues(settings: ProfileValues, v: List<Any?>): HomeSettingsValues {
        val arranged: List<HomeRowSetting> = arrangedHomeRows(settings[ProfileSettingDefinitions.HomeRowLayout], v[HOME_LIBRARIES].cast())
        val rowEntries: List<HomeRowEntry> = homeRowEntries(
            arranged,
            v[HOME_LIBRARIES].cast<List<MediaItem>>().associate { HomeLayout.latest(it.id) to it.title },
            seerr = seerrStatus(v[SEERR] as SeerrState) != null,
        )

        return HomeSettingsValues(
            heroSource = settings[ProfileSettingDefinitions.HeroSource],
            heroHeight = settings[ProfileSettingDefinitions.HeroHeight],
            heroAdvanceSeconds = settings[ProfileSettingDefinitions.HeroAdvanceSeconds],
            genreIds = ProfileSettings.homeGenreIds(settings[ProfileSettingDefinitions.HomeGenreIds]),
            genres = v[GENRES].cast(),
            rows = rowEntries,
            row = (v[OPEN_ROW] as String?)?.let { id -> lookEntry(id, arranged, rowEntries) },
            tabs = tabEntries(TabLayout.parse(settings[ProfileSettingDefinitions.TabLayoutSetting])),
            itemSections = itemSectionEntries(ItemLayout.parse(settings[ProfileSettingDefinitions.ItemSections])),
            ratings = ShownRatings(
                community = settings[ProfileSettingDefinitions.ShowCommunityRating],
                critic = settings[ProfileSettingDefinitions.ShowCriticRating],
                age = settings[ProfileSettingDefinitions.ShowAgeRating],
            ),
            libraryView = settings[ProfileSettingDefinitions.LibraryView],
            libraryGrid = settings[ProfileSettingDefinitions.LibraryGrid],
            searchStart = SearchFilter.entries.firstOrNull { it.name == settings[ProfileSettingDefinitions.SearchStartFilter] } ?: SearchFilter.All,
            keepSearchHistory = settings[ProfileSettingDefinitions.KeepSearchHistory],
            seerrInSearch = settings[ProfileSettingDefinitions.SeerrInSearch],
            startTab = TabLayout.start(TabLayout.parse(settings[ProfileSettingDefinitions.TabLayoutSetting]), settings[ProfileSettingDefinitions.StartTab], offline = false),
        )
    }

    /** Moves the title page section named [id] one place up or down. */
    fun onMoveItemSection(id: String, up: Boolean) = editItemSections { sections -> sectionOf(id)?.let { ItemLayout.move(sections, it, up) } ?: sections }

    /** The title page's sections were dragged into [ids], every section's name. */
    fun onReorderItemSections(ids: List<String>) = editItemSections { sections -> ItemLayout.reorder(sections, ids.mapNotNull(::sectionOf)) }

    /** Shows or hides the title page section named [id]. */
    fun onShowItemSection(id: String, shown: Boolean) = editItemSections { sections -> sectionOf(id)?.let { ItemLayout.show(sections, it, shown) } ?: sections }

    private fun editItemSections(change: (List<ItemSectionSetting>) -> List<ItemSectionSetting>) {
        viewModelScope.launch { profileSettings.setItemSections(change(ItemLayout.parse(profileSettings.itemSections.first().orEmpty()))) }
    }

    private fun sectionOf(id: String): ItemSection? = ItemSection.entries.firstOrNull { it.name == id }

    /** Moves the tab named [id] one place up or down on the Tabs page. */
    fun onMoveTab(id: String, up: Boolean) = editTabs { tabs -> tabOf(id)?.let { TabLayout.move(tabs, it, up) } ?: tabs }

    /** The Tabs page's tabs were dragged into [ids], every tab's name. */
    fun onReorderTabs(ids: List<String>) = editTabs { tabs -> TabLayout.reorder(tabs, ids.mapNotNull(::tabOf)) }

    /** Shows or hides the tab named [id]; Home stays. */
    fun onShowTab(id: String, shown: Boolean) = editTabs { tabs -> tabOf(id)?.let { TabLayout.show(tabs, it, shown) } ?: tabs }

    private fun editTabs(change: (List<TabSetting>) -> List<TabSetting>) {
        viewModelScope.launch { profileSettings.setTabLayout(change(TabLayout.parse(profileSettings.tabLayout.first().orEmpty()))) }
    }

    private fun tabOf(id: String): AppTab? = AppTab.entries.firstOrNull { it.name == id }

    /** Home's row [id] was tapped on the Home rows page: its own page is about it from now. */
    fun onOpenHomeRow(id: String) {
        openRow.value = id
    }

    // A change to the look of the row whose page is open.
    private fun editLook(change: (RowLook) -> RowLook) {
        val id: String = openRow.value ?: return

        editHomeRows { rows -> HomeLayout.setLook(rows, id, change(rows.firstOrNull { it.id == id }?.look ?: RowLook())) }
    }

    private fun lookEntry(id: String, arranged: List<HomeRowSetting>, entries: List<HomeRowEntry>): HomeRowLookEntry? {
        val setting: HomeRowSetting = arranged.firstOrNull { it.id == id } ?: return null

        return HomeRowLookEntry(id, entries.firstOrNull { it.id == id }?.title.orEmpty(), setting.look, rowLookOffer(id))
    }

    /** Gives Home's row [id] its own [name]; a blank one goes back to the row's own title. */
    fun onRenameHomeRow(id: String, name: String) = editHomeRows { HomeLayout.rename(it, id, name) }

    // Each change starts from the whole arrangement, so a row the profile never touched keeps its place in the stored order.
    private fun editHomeRows(change: (List<HomeRowSetting>) -> List<HomeRowSetting>) {
        viewModelScope.launch {
            val arranged: List<HomeRowSetting> = arrangedHomeRows(profileSettings.homeRowLayout.first().orEmpty(), homeLibraries.value)

            profileSettings.setHomeRowLayout(change(arranged))
        }
    }

    private fun arrangedHomeRows(stored: String, libraries: List<MediaItem>): List<HomeRowSetting> = HomeLayout.arrange(HomeLayout.parse(stored), HomeLayout.defaultOrder(homeLibraryRows(libraries).map { HomeLayout.latest(it.id) }))

    // A genre turned on goes to the end of the chosen ones, so the rows come in the order they were turned on.
    private fun toggleGenre(id: String, on: Boolean) {
        viewModelScope.launch {
            val chosen: List<String> = ProfileSettings.homeGenreIds(profileSettings.homeGenreIds.first().orEmpty())
            val changed: List<String> = if (on) (chosen - id) + id else chosen - id

            profileSettings.setHomeGenreIds(changed.joinToString(","))
        }
    }

    // The server's genres for the Choose genres page, biggest first. A failure leaves the page saying they are being read; reopening
    // Settings asks again.
    private fun loadGenres() {
        genreLoad = viewModelScope.launch {
            launch { (library.libraries() as? ApiResult.Success)?.let { homeLibraries.value = it.value } }
            val listed = library.genres()

            if (listed is ApiResult.Success) genres.value = listed.value.sortedWith(compareByDescending<FilterOption> { it.count ?: 0 }.thenBy { it.name.lowercase() })
        }
    }

    /** A language was picked from [key]'s list by its [code]; "" is no preference. Other keys are ignored. */
    fun onChooseLanguage(key: SettingKey, code: String) {
        viewModelScope.launch {
            val language = code.ifBlank { null }
            when (key) {
                SettingKey.AudioLanguage -> {
                    pickedFrom(SettingsPageId.AudioLanguage)
                    saveLanguages({ it.copy(audioLanguage = language) }) { languagePreferences.setAudioLanguage(language) }
                }

                SettingKey.SubtitleLanguage -> {
                    pickedFrom(SettingsPageId.SubtitleLanguage)
                    saveLanguages({ it.copy(subtitleLanguage = language) }) { languagePreferences.setSubtitleLanguage(language) }
                }

                else -> Unit
            }
        }
    }

    /** A [ChoiceItem] option was picked. Keys that are not choices are ignored; the setters ignore values off their lists. */
    fun onChoose(key: SettingKey, value: Int) {
        viewModelScope.launch {
            profileChoices[key]?.let { save -> return@launch save(profileSettings, value) }
            when (key) {
                SettingKey.Theme -> ThemeIds.all.getOrNull(value)?.let { profileSettings.setThemeId(it) }

                SettingKey.TimeDisplay -> profileSettings.setShowTotalTime(value == TIME_TOTAL)

                SettingKey.SubtitleMode -> {
                    val mode = SubtitleMode.entries.getOrNull(value) ?: return@launch
                    saveLanguages({ it.copy(subtitleMode = mode) }) { languagePreferences.setSubtitleMode(mode) }
                }

                // In gigabytes; 0 is no limit.
                SettingKey.AppLanguage -> preferences.setAppLanguage(appLanguages.getOrNull(value - 1)?.tag)

                SettingKey.SearchStartFilter -> SearchFilter.entries.getOrNull(value)?.let { profileSettings.setSearchStartFilter(it.name) }

                SettingKey.StartTab -> AppTab.entries.getOrNull(value)?.let { profileSettings.setStartTab(it) }

                SettingKey.RowArtwork, SettingKey.RowCardSize, SettingKey.RowCount, SettingKey.RowGrid -> chooseRowLook(key, value)

                SettingKey.StorageLimit -> {
                    profileSettings.setStorageLimitMb(value * MB_PER_GB)
                    downloads.schedule()
                }

                else -> Unit
            }
        }
    }

    private fun chooseRowLook(key: SettingKey, value: Int) {
        when (key) {
            SettingKey.RowArtwork -> RowArtwork.entries.getOrNull(value)?.let { artwork -> editLook { it.copy(artwork = artwork) } }
            SettingKey.RowCardSize -> CardSize.entries.getOrNull(value)?.let { size -> editLook { it.copy(size = size) } }
            SettingKey.RowCount -> if (value in RowLook.COUNT_CHOICES) editLook { it.copy(count = value) }
            else -> GridDensity.entries.getOrNull(value)?.let { grid -> editLook { it.copy(grid = grid) } }
        }
    }

    /** An [ActionItem] was tapped. Keys without an action yet are ignored. */
    fun onAction(key: SettingKey) {
        viewModelScope.launch {
            when (key) {
                SettingKey.ResetSubtitles -> profileSettings.resetSubtitleStyle()

                SettingKey.SwitchProfile -> guarded(PinReason.SwitchProfile, { it.switchProfile }) { connection.switchProfile() }

                // A kids profile has no Sign out row; this keeps a stale tap from reaching it.
                SettingKey.SignOut -> if (!kidsGuard.isKidsProfile()) confirmSignOut.value = true

                SettingKey.PurgeDownloads -> confirmPurgeDownloads.value = true

                SettingKey.ResetPlayer -> profileSettings.resetPlayer()

                SettingKey.ResetHomeRows -> profileSettings.resetHomeRowLayout()

                SettingKey.ResetHomeRow -> editLook { RowLook() }

                SettingKey.ResetTabs -> profileSettings.resetTabs()

                SettingKey.ResetItemPage -> profileSettings.resetItemPage()

                // A kids profile has no Reset all row; this keeps a stale tap from reaching it.
                SettingKey.ResetAll -> if (!kidsGuard.isKidsProfile()) confirmResetAll.value = true

                SettingKey.RemovePin -> guarded(PinReason.RemovePin, { it.hasPin }) { pins.removePin() }

                SettingKey.SetPin -> choosePin()

                // The current PIN first, then a new one typed twice.
                SettingKey.ChangePin -> guarded(PinReason.ChangePin, { it.hasPin }) { choosePin() }

                else -> Unit
            }
        }
    }

    /**
     * A page was opened. The Kids and PIN page reads the Jellyfin user's limits then, every time it opens and not
     * cached; reopening it is the retry after a failed read. Other pages need nothing.
     */
    fun onPageOpened(page: SettingsPageId) {
        // The languages were read with the profile; opening their page is the retry after a failed read.
        if (page == SettingsPageId.AudioSubtitles && languageStatus.value is LanguageStatus.LoadFailed) loadLanguages()
        // A language list opens with its whole list, not the search left from last time.
        if (page == SettingsPageId.AudioLanguage || page == SettingsPageId.SubtitleLanguage) searches.value = searches.value - page
        if (page != SettingsPageId.KidsAndPin) return
        policyLoad?.cancel()
        policyState.value = PolicyState.Loading
        policyLoad = viewModelScope.launch {
            policyState.value = when (val result = policy.load()) {
                is ApiResult.Success -> PolicyState.Loaded(result.value)
                is ApiResult.Failure -> PolicyState.Failed(result.error)
            }
        }
    }

    /** The native screen closed the page [SettingsUiState.closePage] asked for: the one-shot is spent. */
    fun onPageClosed() {
        closePage.value = null
    }

    // A language was picked from its list: the list is done with, so its search is cleared and the screen closes it.
    private fun pickedFrom(page: SettingsPageId) {
        searches.value = searches.value - page
        closePage.value = page
    }

    /** What is typed in the search field of [page]; the page comes back filtered. */
    fun onSearch(page: SettingsPageId, query: String) {
        searches.value = searches.value + (page to query)
    }

    // Reads the account's preferred languages, and the languages the server knows, for the profile signed in now.
    private fun loadLanguages() {
        languageLoad?.cancel()
        languageStatus.value = LanguageStatus.Loading
        languageLoad = viewModelScope.launch {
            val read = languagePreferences.load()
            if (read is ApiResult.Success) {
                // The names are a nicety: without them the rows show the codes.
                languages.value = languagePreferences.languages()
                languagePrefs.value = read.value
            }
            languageStatus.value = when (read) {
                is ApiResult.Success -> LanguageStatus.Ready
                is ApiResult.Failure -> LanguageStatus.LoadFailed(read.error)
            }
        }
    }

    // Shows [change] at once and saves it with [save]. What the server saved replaces it; a failure puts the values from before back and
    // says so on the page. Only while the values were read: the rows are inert otherwise.
    private suspend fun saveLanguages(change: (LanguagePrefs) -> LanguagePrefs, save: suspend () -> ApiResult<LanguagePrefs>) {
        val before = languagePrefs.value ?: return
        if (languageStatus.value !is LanguageStatus.Ready && languageStatus.value !is LanguageStatus.SaveFailed) return
        languagePrefs.value = change(before)
        when (val saved = save()) {
            is ApiResult.Success -> {
                languagePrefs.value = saved.value
                languageStatus.value = LanguageStatus.Ready
            }

            is ApiResult.Failure -> {
                languagePrefs.value = before
                languageStatus.value = LanguageStatus.SaveFailed(saved.error)
            }
        }
    }

    /** The native screen showed the OS permission prompt (or found it needless): the one-shot is spent. */
    fun onNotificationPermissionRequested() {
        requestNotificationPermission.value = false
    }

    /** The OS refused notification permission: the setting goes back off and the page says where to allow it. */
    fun onNotificationPermissionDenied() {
        requestNotificationPermission.value = false
        notificationsBlocked.value = true
        viewModelScope.launch { profileSettings.setNotificationsEnabled(false) }
    }

    private fun choosePin() {
        connection.asAccount(Unit) { pin.choose(it.serverId, it.userId, it.name) }
    }

    /** The user confirmed signing out: revokes the token and returns to "Who's watching?". */
    fun onConfirmSignOut() {
        confirmSignOut.value = false
        val account = connection.state.value.accountOrNull()
        // The screen leaves right away and clears this view model, so the revoke, the lock and the clean-up must not depend on viewModelScope.
        applicationScope.launch {
            account?.let { downloads.purge(ProfileRef(it.serverId, it.userId)) }
            connection.signOut()
        }
    }

    fun onDismissSignOut() {
        confirmSignOut.value = false
    }

    /** The user confirmed deleting the profile's downloaded files. */
    fun onConfirmPurgeDownloads() {
        confirmPurgeDownloads.value = false
        connection.asAccount(Unit) { account ->
            // Deleting gigabytes must not stop because the screen was left.
            applicationScope.launch { downloads.purge(ProfileRef(account.serverId, account.userId)) }
        }
    }

    fun onDismissPurgeDownloads() {
        confirmPurgeDownloads.value = false
    }

    /** The user confirmed putting the profile's settings back to their defaults. */
    fun onConfirmResetAll() {
        confirmResetAll.value = false
        applicationScope.launch { profileSettings.resetAll() }
    }

    fun onDismissResetAll() {
        confirmResetAll.value = false
    }

    /** A PIN was entered in the open PIN sheet. */
    override fun onSubmitPin(pin: String) = this.pin.submitPin(pin)

    /** "Forgot PIN?": the sheet asks for the profile's Jellyfin password instead. */
    override fun onForgotPin() = pin.forgotPin()

    /** The Jellyfin password entered after "Forgot PIN?". */
    override fun onSubmitPassword(password: String) = pin.submitPassword(password)

    override fun onDismissPin() = pin.dismiss()

    // Runs [action] for the signed-in profile, after its PIN when [needed] says so for its current [PinGates].
    private suspend fun guarded(reason: PinReason, needed: (PinGates) -> Boolean, action: suspend () -> Unit) {
        connection.asAccount(Unit) { account ->
            if (needed(pins.gates(account.serverId, account.userId))) {
                pin.ask(reason, account.serverId, account.userId, account.name, onPass = action)
            } else {
                action()
            }
        }
    }
}

// The Seerr row's value; null hides it.
private fun seerrStatus(state: SeerrState): String? = when (state) {
    SeerrState.Hidden -> null
    SeerrState.NotSet -> Strings.seerrNotSetUp
    is SeerrState.Off -> Strings.seerrOff
    is SeerrState.Connecting -> Strings.seerrSigningIn
    is SeerrState.Ready -> Strings.seerrConnected
    is SeerrState.NeedsPassword, is SeerrState.Unavailable -> Strings.seerrNotSignedIn
}

// A source's value as the type its flow has; [combine] hands them over as `Any?`.
@Suppress("UNCHECKED_CAST")
private fun <T> Any?.cast(): T = this as T

private fun <T> unread(flow: Flow<T?>): Pair<Flow<Any?>, Any?> = flow.onStart { emit(null) } to null

private fun <T> live(flow: StateFlow<T>): Pair<Flow<Any?>, Any?> = flow to flow.value

/** A profile by server and user id. */
private typealias ProfileKey = Pair<String, String>

private fun Account.key(): ProfileKey = serverId to userId

// The positions of the sources in [SettingsViewModel.sources].
private const val ALWAYS_ASK = 0
private const val PROFILE = 1
private const val CONNECTION = 2
private const val SERVERS = 3
private const val CONFIRM_SIGN_OUT = 4
private const val PIN_PROMPT = 5
private const val UNLOCKED_FOR = 6
private const val LEAVE = 7
private const val POLICY = 8
private const val REQUEST_PERMISSION = 9
private const val NOTIFICATIONS_BLOCKED = 10
private const val OFFLINE_MODE = 11
private const val LANGUAGE_PREFS = 12
private const val LANGUAGES = 13
private const val LANGUAGE_STATUS = 14
private const val SEARCHES = 15
private const val CLOSE_PAGE = 16
private const val CONFIRM_PURGE_DOWNLOADS = 17
private const val SEERR = 18
private const val APP_LANGUAGE = 19

// [APP_LANGUAGE] + 1 is the app's language, read only to draw the pages again
private const val CONFIRM_RESET_ALL = 21
private const val GENRES = 22
private const val HOME_LIBRARIES = 23
private const val OPEN_ROW = 24
private const val DEV_TOGGLES = 25

private const val MB_PER_GB = 1_000L
