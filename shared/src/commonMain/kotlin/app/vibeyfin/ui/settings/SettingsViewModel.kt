package app.vibeyfin.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.vibeyfin.data.api.ApiError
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
import app.vibeyfin.domain.MoveDirection
import app.vibeyfin.domain.PinGates
import app.vibeyfin.domain.PinLock
import app.vibeyfin.domain.ProfilePolicy
import app.vibeyfin.domain.ProfileSetting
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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
    private val genresError = MutableStateFlow<ApiError?>(null)
    private val genreSaving: Mutex = Mutex()
    private val homeLibraries = MutableStateFlow<List<MediaItem>>(emptyList())
    private val openRow = MutableStateFlow<String?>(null)
    private var genreLoad: Job? = null
    private val pin = PinGate(pins, auth, viewModelScope)
    private val kidsGuard = KidsGuard(profileSettings)

    // Each change to Home's rows starts from the whole arrangement, so a row the profile never touched keeps its place.
    private val homeRows: ArrangedSetting<String, HomeRowSetting> = ArrangedSetting(
        viewModelScope,
        read = { arrangedHomeRows(storedHomeRows(), homeLibraries.value) },
        write = { rows -> profileSettings.setHomeRowLayout(HomeLayout.keepingUnlisted(HomeLayout.parse(storedHomeRows()), rows)) },
        keyOf = { it },
    )
    private val tabs: ArrangedSetting<AppTab, TabSetting> = ArrangedSetting(
        viewModelScope,
        read = { TabLayout.parse(profileSettings.observe(ProfileSettingDefinitions.TabLayoutSetting).first().orEmpty()) },
        write = profileSettings::setTabLayout,
        keyOf = { id -> AppTab.entries.firstOrNull { it.name == id } },
    )
    private val itemSections: ArrangedSetting<ItemSection, ItemSectionSetting> = ArrangedSetting(
        viewModelScope,
        read = { ItemLayout.parse(profileSettings.observe(ProfileSettingDefinitions.ItemSections).first().orEmpty()) },
        write = profileSettings::setItemSections,
        keyOf = { id -> ItemSection.entries.firstOrNull { it.name == id } },
    )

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
                    genresError.value = null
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
        live(genresError),
        (devFlags?.toggleChanges ?: flowOf(emptyList<DevFlagToggle>())) to (devFlags?.toggles() ?: emptyList<DevFlagToggle>()),
    )

    /** Eager, so the reads start with the ViewModel and not when the screen first draws. */
    val uiState: StateFlow<SettingsUiState> = combine(sources.map { it.first }) { state(it.asList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, state(sources.map { it.second }))

    private fun state(latest: List<Any?>): SettingsUiState {
        val defaults = SettingsValues()
        val connected = latest[CONNECTION] as? ConnectionState.Connected
        val profile = connected?.account?.key()
        val settings = (latest[PROFILE] as ProfileValues).shownFor(connected?.account?.let { ProfileRef(it.serverId, it.userId) })

        // The saved server, not the one the connection started with: addresses can be added later.
        val server = (latest[SERVERS] as List<*>).filterIsInstance<Server>().firstOrNull { it.id == connected?.server?.id } ?: connected?.server
        val kids = settings.readOrNull(ProfileSettingDefinitions.KidsProfile)
        val values = SettingsValues(
            alwaysAskWhoIsWatching = latest[ALWAYS_ASK] as Boolean? ?: defaults.alwaysAskWhoIsWatching,
            appLanguage = latest[APP_LANGUAGE] as String?,
            appLanguages = appLanguages,
            appVersion = appVersion,
            subtitleStyleApplies = subtitleStyleApplies,
            hasProfile = settings.hasProfile,
            // Until the flag is read a signed-in profile counts as a kids one, so rows a kids profile must not see never flash by.
            kidsProfile = kids ?: settings.hasProfile,
            pinGates = settings[ProfileSettingDefinitions.PinGateSwitches],
            policy = latest[POLICY] as PolicyState,
            notificationsEnabled = settings[ProfileSettingDefinitions.NotificationsEnabled],
            notificationScope = settings[ProfileSettingDefinitions.NotificationScope],
            newTitlesCheckHours = settings[ProfileSettingDefinitions.NewTitlesCheckHours],
            downloadNotifications = settings[ProfileSettingDefinitions.DownloadNotifications],
            downloadAlerts = downloadAlerts,
            notificationsBlocked = latest[NOTIFICATIONS_BLOCKED] as Boolean,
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
            offlineMode = latest[OFFLINE_MODE] as Boolean? ?: defaults.offlineMode,
            downloadOverMobile = settings[ProfileSettingDefinitions.DownloadOverMobile],
            autoCleanWatched = settings[ProfileSettingDefinitions.AutoCleanWatched],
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
            home = homeValues(settings, latest),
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
            languagePrefs = latest[LANGUAGE_PREFS] as LanguagePrefs?,
            languages = latest[LANGUAGES].cast(),
            languageStatus = latest[LANGUAGE_STATUS] as LanguageStatus,
            searches = latest[SEARCHES].cast(),
            seerrStatus = seerrStatus(latest[SEERR] as SeerrState),
            devToggles = latest[DEV_TOGGLES].cast(),
        )
        return SettingsUiState(
            pages = settingsPages(values),
            hasProfile = values.hasProfile,
            confirmSignOut = latest[CONFIRM_SIGN_OUT] as Boolean,
            confirmPurgeDownloads = latest[CONFIRM_PURGE_DOWNLOADS] as Boolean,
            confirmResetAll = latest[CONFIRM_RESET_ALL] as Boolean,
            homeRows = values.home.rows,
            homeRowLook = values.home.row,
            tabs = values.home.tabs,
            itemSections = values.home.itemSections,
            serverId = connected?.server?.id.orEmpty(),
            kidsProfile = kids == true,
            pinPrompt = latest[PIN_PROMPT] as PinPrompt?,
            // Locked for a signed-in profile until its gate is known to be off or its PIN was entered; never by default unlocked.
            locked = profile != null && latest[UNLOCKED_FOR] != profile,
            leave = latest[LEAVE] as Boolean,
            disconnected = latest[CONNECTION] is ConnectionState.Disconnected,
            requestNotificationPermission = latest[REQUEST_PERMISSION] as Boolean,
            closePage = latest[CLOSE_PAGE] as SettingsPageId?,
        )
    }

    // The switches and choices that only save one profile setting; the rest are handled in [onToggle] and [onChoose].
    private val profileToggles: Map<SettingKey, ProfileSetting<Boolean>> = mapOf(
        SettingKey.ShowStats to ProfileSettingDefinitions.ShowPlaybackStats,
        SettingKey.AutoSkip to ProfileSettingDefinitions.AutoSkipSegments,
        SettingKey.PictureInPicture to ProfileSettingDefinitions.PictureInPicture,
        SettingKey.SwipeGestures to ProfileSettingDefinitions.SwipeGestures,
        SettingKey.ShowWatchedInRows to ProfileSettingDefinitions.ShowWatchedInRows,
        SettingKey.SeerrInSearch to ProfileSettingDefinitions.SeerrInSearch,
        SettingKey.SeerrOnPersonPages to ProfileSettingDefinitions.SeerrOnPersonPages,
        SettingKey.ShowCommunityRating to ProfileSettingDefinitions.ShowCommunityRating,
        SettingKey.ShowCriticRating to ProfileSettingDefinitions.ShowCriticRating,
        SettingKey.ShowAgeRating to ProfileSettingDefinitions.ShowAgeRating,
        SettingKey.CaptionsFollowSystem to ProfileSettingDefinitions.CaptionsFollowSystem,
        SettingKey.AutoPlayNext to ProfileSettingDefinitions.AutoPlayNext,
        SettingKey.ScrubPreviews to ProfileSettingDefinitions.ScrubPreviews,
        SettingKey.SubtitleBold to ProfileSettingDefinitions.SubtitleBold,
        SettingKey.AutoCleanWatched to ProfileSettingDefinitions.AutoCleanWatched,
        SettingKey.DownloadNotifications to ProfileSettingDefinitions.DownloadNotifications,
    )

    private val pinToggles: Map<SettingKey, suspend ProfileSettings.(Boolean) -> Unit> = mapOf(
        SettingKey.PinOpenProfile to ProfileSettings::setPinOpenProfile,
        SettingKey.PinOpenSettings to ProfileSettings::setPinOpenSettings,
        SettingKey.PinSwitchProfile to ProfileSettings::setPinSwitchProfile,
    )

    private val profileChoices: Map<SettingKey, ProfileSetting<Int>> = mapOf(
        SettingKey.BingeThreshold to ProfileSettingDefinitions.BingeThreshold,
        SettingKey.HomeGenreRows to ProfileSettingDefinitions.HomeGenreRows,
        SettingKey.LibraryView to ProfileSettingDefinitions.LibraryView,
        SettingKey.LibraryGrid to ProfileSettingDefinitions.LibraryGrid,
        SettingKey.HomeHeroItems to ProfileSettingDefinitions.HomeHeroItems,
        SettingKey.SkipBack to ProfileSettingDefinitions.SkipBackSeconds,
        SettingKey.SkipForward to ProfileSettingDefinitions.SkipForwardSeconds,
        SettingKey.BufferAhead to ProfileSettingDefinitions.BufferAheadSeconds,
        SettingKey.DimWhenPaused to ProfileSettingDefinitions.DimWhenPausedMinutes,
        SettingKey.Quality to ProfileSettingDefinitions.MaxStreamingBitrate,
        SettingKey.SubtitleSize to ProfileSettingDefinitions.SubtitleSize,
        SettingKey.SubtitleColor to ProfileSettingDefinitions.SubtitleTextColor,
        SettingKey.SubtitleBackground to ProfileSettingDefinitions.SubtitleBackground,
        SettingKey.NotificationScope to ProfileSettingDefinitions.NotificationScope,
        SettingKey.NewTitlesCheck to ProfileSettingDefinitions.NewTitlesCheckHours,
        SettingKey.SeekControls to ProfileSettingDefinitions.SeekControls,
        SettingKey.UpNextCountdown to ProfileSettingDefinitions.UpNextCountdownSeconds,
        SettingKey.UpNextTiming to ProfileSettingDefinitions.UpNextTiming,
        SettingKey.DefaultSpeed to ProfileSettingDefinitions.DefaultSpeedPercent,
        SettingKey.ResumeRewind to ProfileSettingDefinitions.ResumeRewindSeconds,
        SettingKey.VideoFit to ProfileSettingDefinitions.VideoFit,
        SettingKey.ControlsHide to ProfileSettingDefinitions.ControlsHideSeconds,
        SettingKey.SubtitleOpacity to ProfileSettingDefinitions.SubtitleOpacity,
        SettingKey.SubtitlePosition to ProfileSettingDefinitions.SubtitlePosition,
        SettingKey.HeroSource to ProfileSettingDefinitions.HeroSource,
        SettingKey.HeroHeight to ProfileSettingDefinitions.HeroHeight,
        SettingKey.HeroPace to ProfileSettingDefinitions.HeroAdvanceSeconds,
    )

    /** A [ToggleItem] was switched. Keys that are not toggles are ignored. */
    fun onToggle(key: SettingKey, value: Boolean) {
        viewModelScope.launch {
            profileToggles[key]?.let { setting -> return@launch profileSettings.set(setting, value) }
            pinToggles[key]?.let { save -> return@launch save(profileSettings, value) }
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
                    profileSettings.set(ProfileSettingDefinitions.KeepSearchHistory, value)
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

    /** Turning off the default speed sets it back to 1x, so playback never starts at a speed the menu doesn't offer. */
    fun onToggleOption(key: SettingKey, code: String, value: Boolean) {
        if (key == SettingKey.GenreOption) return toggleGenre(code, value)
        if (key == SettingKey.DevFlag) {
            devFlags?.set(code, value)
            return
        }
        val percent: Int = code.toIntOrNull()?.takeIf { key == SettingKey.SpeedOption } ?: return

        viewModelScope.launch {
            val offered: List<Int> = ProfileSettings.offeredSpeeds(profileSettings.observe(ProfileSettingDefinitions.OfferedSpeeds).first() ?: ProfileSettings.DEFAULT_OFFERED_SPEEDS)
            val changed: List<Int> = if (value) offered + percent else offered - percent

            profileSettings.set(ProfileSettingDefinitions.OfferedSpeeds, ProfileSettings.offeredSpeedsValue(changed))
            if (!value && profileSettings.observe(ProfileSettingDefinitions.DefaultSpeedPercent).first() == percent) profileSettings.set(ProfileSettingDefinitions.DefaultSpeedPercent, ProfileSettings.DEFAULT_SPEED_PERCENT)
        }
    }

    fun onMoveHomeRow(id: String, direction: MoveDirection): Unit = homeRows.move(id, direction, skip = if (uiState.value.homeRows.none { it.id in HomeLayout.SEERR_ROWS }) HomeLayout.SEERR_ROWS else emptySet())

    fun onReorderHomeRows(ids: List<String>): Unit = homeRows.reorder(ids)

    fun onShowHomeRow(id: String, shown: Boolean): Unit = homeRows.show(id, shown)

    private fun homeValues(settings: ProfileValues, latest: List<Any?>): HomeSettingsValues {
        val tabs: List<TabSetting> = TabLayout.parse(settings[ProfileSettingDefinitions.TabLayoutSetting])
        val arranged: List<HomeRowSetting> = arrangedHomeRows(settings[ProfileSettingDefinitions.HomeRowLayout], latest[HOME_LIBRARIES].cast())
        val rowEntries: List<HomeRowEntry> = homeRowEntries(
            arranged,
            latest[HOME_LIBRARIES].cast<List<MediaItem>>().associate { HomeLayout.latest(it.id) to it.title },
            seerr = seerrStatus(latest[SEERR] as SeerrState) != null,
        )

        return HomeSettingsValues(
            heroSource = settings[ProfileSettingDefinitions.HeroSource],
            heroHeight = settings[ProfileSettingDefinitions.HeroHeight],
            heroAdvanceSeconds = settings[ProfileSettingDefinitions.HeroAdvanceSeconds],
            genreIds = ProfileSettings.homeGenreIds(settings[ProfileSettingDefinitions.HomeGenreIds]),
            genres = latest[GENRES].cast(),
            genresError = latest[GENRES_ERROR] as ApiError?,
            rows = rowEntries,
            row = (latest[OPEN_ROW] as String?)?.let { id -> lookEntry(id, arranged, rowEntries) },
            tabs = tabEntries(tabs),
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
            seerrOnPersonPages = settings[ProfileSettingDefinitions.SeerrOnPersonPages],
            startTab = TabLayout.start(tabs, settings[ProfileSettingDefinitions.StartTab], offline = false),
        )
    }

    fun onMoveItemSection(id: String, direction: MoveDirection): Unit = itemSections.move(id, direction)

    fun onReorderItemSections(ids: List<String>): Unit = itemSections.reorder(ids)

    fun onShowItemSection(id: String, shown: Boolean): Unit = itemSections.show(id, shown)

    fun onMoveTab(id: String, direction: MoveDirection): Unit = tabs.move(id, direction)

    fun onReorderTabs(ids: List<String>): Unit = tabs.reorder(ids)

    fun onShowTab(id: String, shown: Boolean): Unit = tabs.show(id, shown)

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
    fun onRenameHomeRow(id: String, name: String): Unit = editHomeRows { HomeLayout.rename(it, id, name) }

    private fun editHomeRows(change: (List<HomeRowSetting>) -> List<HomeRowSetting>): Unit = homeRows.edit(change)

    private suspend fun storedHomeRows(): String = profileSettings.observe(ProfileSettingDefinitions.HomeRowLayout).first().orEmpty()

    private fun arrangedHomeRows(stored: String, libraries: List<MediaItem>): List<HomeRowSetting> = HomeLayout.arrange(HomeLayout.parse(stored), HomeLayout.defaultOrder(homeLibraryRows(libraries).map { HomeLayout.latest(it.id) }))

    // A genre turned on goes to the end of the chosen ones, so the rows come in the order they were turned on.
    private fun toggleGenre(id: String, on: Boolean) {
        viewModelScope.launch {
            genreSaving.withLock {
                val chosen: List<String> = ProfileSettings.homeGenreIds(profileSettings.observe(ProfileSettingDefinitions.HomeGenreIds).first().orEmpty())
                val changed: List<String> = if (on) (chosen - id) + id else chosen - id

                profileSettings.set(ProfileSettingDefinitions.HomeGenreIds, changed.joinToString(","))
            }
        }
    }

    // The server's genres for the Choose genres page, biggest first. A failure is shown on the page, which offers Try again.
    private fun loadGenres() {
        genresError.value = null
        genreLoad = viewModelScope.launch {
            launch { loadLibraries() }

            when (val listed = library.genres()) {
                is ApiResult.Success -> genres.value = listed.value.sortedWith(compareByDescending<FilterOption> { it.count ?: 0 }.thenBy { it.name.lowercase() })
                is ApiResult.Failure -> genresError.value = listed.error
            }
        }
    }

    private suspend fun loadLibraries() {
        (library.libraries() as? ApiResult.Success)?.let { homeLibraries.value = it.value }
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
            profileChoices[key]?.let { setting -> return@launch profileSettings.set(setting, value) }
            when (key) {
                SettingKey.Theme -> ThemeIds.all.getOrNull(value)?.let { profileSettings.setThemeId(it) }

                SettingKey.TimeDisplay -> profileSettings.set(ProfileSettingDefinitions.ShowTotalTime, value == TIME_TOTAL)

                SettingKey.SubtitleMode -> {
                    val mode = SubtitleMode.entries.getOrNull(value) ?: return@launch
                    saveLanguages({ it.copy(subtitleMode = mode) }) { languagePreferences.setSubtitleMode(mode) }
                }

                // In gigabytes; 0 is no limit.
                SettingKey.AppLanguage -> preferences.setAppLanguage(appLanguages.getOrNull(value - 1)?.tag)

                SettingKey.SearchStartFilter -> SearchFilter.entries.getOrNull(value)?.let { profileSettings.set(ProfileSettingDefinitions.SearchStartFilter, it.name) }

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
            else -> GridDensity.entries.firstOrNull { it.code == value }?.let { grid -> editLook { it.copy(grid = grid) } }
        }
    }

    private val pageResets: Map<SettingKey, List<ProfileSetting<*>>> = mapOf(
        SettingKey.ResetPlayer to ProfileSettingDefinitions.playerPage,
        SettingKey.ResetTabs to ProfileSettingDefinitions.tabsPage,
        SettingKey.ResetItemPage to ProfileSettingDefinitions.itemPage,
        SettingKey.ResetFeatured to ProfileSettingDefinitions.featuredPage,
        SettingKey.ResetLibrarySearch to ProfileSettingDefinitions.librarySearchPage,
        SettingKey.ResetDownloads to ProfileSettingDefinitions.downloadsPage,
        SettingKey.ResetNotifications to ProfileSettingDefinitions.notificationsPage,
    )

    private suspend fun reset(key: SettingKey, settings: List<ProfileSetting<*>>) {
        profileSettings.reset(settings)
        // A download that waits is looked at again under the settings it now has
        if (key == SettingKey.ResetDownloads) downloads.schedule()
    }

    /** An [ActionItem] was tapped. Keys without an action yet are ignored. */
    fun onAction(key: SettingKey) {
        viewModelScope.launch {
            pageResets[key]?.let { settings -> return@launch reset(key, settings) }
            when (key) {
                SettingKey.ResetSubtitles -> profileSettings.resetSubtitleStyle()

                SettingKey.GenresRetry -> loadGenres()

                SettingKey.SwitchProfile -> guarded(PinReason.SwitchProfile, { it.switchProfile }) { connection.switchProfile() }

                // A kids profile has no Sign out row; this keeps a stale tap from reaching it.
                SettingKey.SignOut -> if (!kidsGuard.isKidsProfile()) confirmSignOut.value = true

                SettingKey.PurgeDownloads -> confirmPurgeDownloads.value = true

                SettingKey.ResetHomeRows -> profileSettings.resetHomeRowLayout()

                SettingKey.ResetHomeRow -> editLook { RowLook() }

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
        if (page == SettingsPageId.HomeGenres && genresError.value != null) loadGenres()
        if (page == SettingsPageId.HomeRows && homeLibraries.value.isEmpty()) viewModelScope.launch { loadLibraries() }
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
        applicationScope.launch {
            profileSettings.resetAll()
            downloads.schedule()
        }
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
private const val GENRES_ERROR = 25
private const val DEV_TOGGLES = 26

private const val MB_PER_GB = 1_000L
