package app.vibeyfin.domain

import app.vibeyfin.data.db.AccountDao
import app.vibeyfin.domain.model.Account
import app.vibeyfin.domain.model.ProfileRef
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The settings of the profile that is signed in now, read from [ConnectionManager] each time so a
 * switch of profile switches the settings too. Device-wide options are in [DevicePreferences].
 * Each setting is defined once in [ProfileSettingDefinitions]; the properties and setters here are one-liners on it.
 */
class ProfileSettings(
    private val dao: AccountDao,
    private val connection: ConnectionManager,
) {
    /**
     * Every setting of the profile signed in now, as far as read; a switch of profile starts again from nothing read, so the previous
     * profile's values never show under the new one.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val values: Flow<ProfileValues> = connection.state
        .map { it.accountOrNull() }
        .distinctUntilChanged()
        .flatMapLatest { account -> if (account == null) flowOf(ProfileValues(null)) else valuesOf(account) }

    private fun valuesOf(account: Account): Flow<ProfileValues> = channelFlow {
        val read = MutableStateFlow(ProfileValues(ProfileRef(account.serverId, account.userId)))
        for (setting in ProfileSettingDefinitions.all) launch { collectInto(read, setting, account) }
        read.collect { send(it) }
    }

    private suspend fun <T : Any> collectInto(read: MutableStateFlow<ProfileValues>, setting: ProfileSetting<T>, account: Account) {
        setting.observe(dao, account).collect { value -> read.update { it.with(setting, value) } }
    }

    private fun <T : Any> observe(setting: ProfileSetting<T>): Flow<T?> = forAccount { account -> setting.observe(dao, account) }

    private suspend fun <T : Any> set(setting: ProfileSetting<T>, value: T) {
        if (!setting.accepts(value)) return
        connection.asAccount(Unit) { account -> setting.write(dao, account, value) }
    }

    private suspend fun update(write: suspend AccountDao.(Account) -> Unit) {
        connection.asAccount(Unit) { account -> dao.write(account) }
    }

    /** Whether the player shows its stats overlay. Null when nobody is signed in. Off by default. */
    val showPlaybackStats: Flow<Boolean?> = observe(ProfileSettingDefinitions.ShowPlaybackStats)

    /** Episodes in a row before "Still watching?" appears; 0 is off. Null when nobody is signed in. Three by default. */
    val bingeThreshold: Flow<Int?> = observe(ProfileSettingDefinitions.BingeThreshold)

    /** How many genre rows Home shows: [HOME_GENRES_ALL], [HOME_GENRES_NONE], or the biggest this many. Null when nobody is signed in. */
    val homeGenreRows: Flow<Int?> = observe(ProfileSettingDefinitions.HomeGenreRows)

    /** How many items Home features above Continue watching, one of [HOME_HERO_CHOICES]; 0 is off. One by default. Null when nobody is signed in. */
    val homeHeroItems: Flow<Int?> = observe(ProfileSettingDefinitions.HomeHeroItems)

    /** Whether Home's Recently added and genre rows, and More like this, include watched titles. On by default. Null when nobody is signed in. */
    val showWatchedInRows: Flow<Boolean?> = observe(ProfileSettingDefinitions.ShowWatchedInRows)

    /** True when the profile signed in now has switched watched titles out of the rows. */
    suspend fun hidesWatchedInRows(): Boolean = showWatchedInRows.first() == false

    /** Seconds the skip-back button jumps; one of [SKIP_BACK_CHOICES]. Null when nobody is signed in. */
    val skipBackSeconds: Flow<Int?> = observe(ProfileSettingDefinitions.SkipBackSeconds)

    /** Seconds the skip-forward button jumps; one of [SKIP_FORWARD_CHOICES]. Null when nobody is signed in. */
    val skipForwardSeconds: Flow<Int?> = observe(ProfileSettingDefinitions.SkipForwardSeconds)

    /** Whether the player skips intros and recaps without asking. Off by default. Null when nobody is signed in. */
    val autoSkipSegments: Flow<Boolean?> = observe(ProfileSettingDefinitions.AutoSkipSegments)

    /** Whether the player offers picture-in-picture and starts it when the app is left. On by default. Null when nobody is signed in. */
    val pictureInPicture: Flow<Boolean?> = observe(ProfileSettingDefinitions.PictureInPicture)

    /** Whether a vertical swipe on the player changes the volume and the brightness. On by default. Null when nobody is signed in. */
    val swipeGestures: Flow<Boolean?> = observe(ProfileSettingDefinitions.SwipeGestures)

    /** Minutes paused before the player dims the screen, one of [DIM_WHEN_PAUSED_CHOICES]; 0 is never. Null when nobody is signed in. */
    val dimWhenPausedMinutes: Flow<Int?> = observe(ProfileSettingDefinitions.DimWhenPausedMinutes)

    /** Seconds of video the player loads ahead; one of [BUFFER_AHEAD_CHOICES]. Null when nobody is signed in. */
    val bufferAheadSeconds: Flow<Int?> = observe(ProfileSettingDefinitions.BufferAheadSeconds)

    /** Highest streaming bitrate in bits per second, one of [QUALITY_CHOICES]; 0 is Maximum. Null when nobody is signed in. */
    val maxStreamingBitrate: Flow<Int?> = observe(ProfileSettingDefinitions.MaxStreamingBitrate)

    /** Whether subtitles use the platform's caption style. Null when nobody is signed in. */
    val captionsFollowSystem: Flow<Boolean?> = observe(ProfileSettingDefinitions.CaptionsFollowSystem)

    /** Subtitle size, one of [SUBTITLE_SIZE_CHOICES]. Null when nobody is signed in. */
    val subtitleSize: Flow<Int?> = observe(ProfileSettingDefinitions.SubtitleSize)

    /** Subtitle text colour, one of [SUBTITLE_COLOR_CHOICES]. Null when nobody is signed in. */
    val subtitleTextColor: Flow<Int?> = observe(ProfileSettingDefinitions.SubtitleTextColor)

    /** Subtitle background, one of [SUBTITLE_BACKGROUND_CHOICES]. Null when nobody is signed in. */
    val subtitleBackground: Flow<Int?> = observe(ProfileSettingDefinitions.SubtitleBackground)

    /** Whether the app posts notifications for the profile. Off by default. Null when nobody is signed in. */
    val notificationsEnabled: Flow<Boolean?> = observe(ProfileSettingDefinitions.NotificationsEnabled)

    /** Whether the app notifies when the profile's downloads finish or fail. On by default. Null when nobody is signed in. */
    val downloadNotifications: Flow<Boolean?> = observe(ProfileSettingDefinitions.DownloadNotifications)

    /** What notifies, one of [NOTIFICATION_SCOPE_CHOICES]. Null when nobody is signed in. */
    val notificationScope: Flow<Int?> = observe(ProfileSettingDefinitions.NotificationScope)

    /** Whether the profile is a Kids profile. Off by default. Null when nobody is signed in. */
    val kidsProfile: Flow<Boolean?> = observe(ProfileSettingDefinitions.KidsProfile)

    /** When the profile asks for its PIN. Null when nobody is signed in. */
    val pinGates: Flow<PinGates?> = observe(ProfileSettingDefinitions.PinGateSwitches)

    /** Whether downloads may use mobile data. Off by default. Null when nobody is signed in. */
    val downloadOverMobile: Flow<Boolean?> = observe(ProfileSettingDefinitions.DownloadOverMobile)

    /** Whether a download is removed once watched. Off by default. Null when nobody is signed in. */
    val autoCleanWatched: Flow<Boolean?> = observe(ProfileSettingDefinitions.AutoCleanWatched)

    /** The most the downloads may take, in megabytes; [NO_STORAGE_LIMIT] when there is no limit. Null when nobody is signed in. */
    val storageLimitMb: Flow<Long?> = observe(ProfileSettingDefinitions.StorageLimitMb)

    /** The id of the profile's colour theme, one of [ThemeIds.all]; an unknown stored id is [ThemeIds.DEFAULT]. Null when nobody is signed in. */
    val themeId: Flow<String?> = observe(ProfileSettingDefinitions.ThemeId)

    /** Accepts one of [ThemeIds.all]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setThemeId(value: String) = set(ProfileSettingDefinitions.ThemeId, value)

    /** Accepts one of [SKIP_BACK_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setSkipBackSeconds(value: Int) = set(ProfileSettingDefinitions.SkipBackSeconds, value)

    /** Accepts one of [SKIP_FORWARD_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setSkipForwardSeconds(value: Int) = set(ProfileSettingDefinitions.SkipForwardSeconds, value)

    /** Accepts one of [BUFFER_AHEAD_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setBufferAheadSeconds(value: Int) = set(ProfileSettingDefinitions.BufferAheadSeconds, value)

    /** Accepts one of [QUALITY_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setMaxStreamingBitrate(value: Int) = set(ProfileSettingDefinitions.MaxStreamingBitrate, value)

    /** Does nothing when nobody is signed in. */
    suspend fun setCaptionsFollowSystem(value: Boolean) = set(ProfileSettingDefinitions.CaptionsFollowSystem, value)

    /** Accepts one of [SUBTITLE_SIZE_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setSubtitleSize(value: Int) = set(ProfileSettingDefinitions.SubtitleSize, value)

    /** Accepts one of [SUBTITLE_COLOR_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setSubtitleTextColor(value: Int) = set(ProfileSettingDefinitions.SubtitleTextColor, value)

    /** Accepts one of [SUBTITLE_BACKGROUND_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setSubtitleBackground(value: Int) = set(ProfileSettingDefinitions.SubtitleBackground, value)

    /**
     * Does nothing when nobody is signed in. Switching off forgets what was notified, so switching on again starts
     * with [NewTitlesPoller]'s first-poll rule instead of announcing the titles added in between.
     */
    suspend fun setNotificationsEnabled(value: Boolean) = set(ProfileSettingDefinitions.NotificationsEnabled, value)

    /** Does nothing when nobody is signed in. */
    suspend fun setDownloadNotifications(value: Boolean) = set(ProfileSettingDefinitions.DownloadNotifications, value)

    /**
     * Accepts one of [NOTIFICATION_SCOPE_CHOICES]; anything else is ignored. Does nothing when nobody is signed in.
     * A different scope forgets what was notified, like switching off, so a wider scope doesn't announce a backlog.
     */
    suspend fun setNotificationScope(value: Int) = set(ProfileSettingDefinitions.NotificationScope, value)

    /** Does nothing when nobody is signed in. */
    suspend fun setKidsProfile(value: Boolean) = set(ProfileSettingDefinitions.KidsProfile, value)

    /** Does nothing when nobody is signed in. */
    suspend fun setPinOpenProfile(value: Boolean) = update { setPinOpenProfile(it.serverId, it.userId, value) }

    /** Does nothing when nobody is signed in. */
    suspend fun setPinOpenSettings(value: Boolean) = update { setPinOpenSettings(it.serverId, it.userId, value) }

    /** Does nothing when nobody is signed in. */
    suspend fun setPinSwitchProfile(value: Boolean) = update { setPinSwitchProfile(it.serverId, it.userId, value) }

    /** Puts all four subtitle options back to their defaults in one write. Does nothing when nobody is signed in. */
    suspend fun resetSubtitleStyle() = update { resetSubtitleStyle(it.serverId, it.userId) }

    /** Does nothing when nobody is signed in. */
    suspend fun setPictureInPicture(value: Boolean) = set(ProfileSettingDefinitions.PictureInPicture, value)

    /** Does nothing when nobody is signed in. */
    suspend fun setSwipeGestures(value: Boolean) = set(ProfileSettingDefinitions.SwipeGestures, value)

    /** Accepts one of [DIM_WHEN_PAUSED_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setDimWhenPausedMinutes(value: Int) = set(ProfileSettingDefinitions.DimWhenPausedMinutes, value)

    /** Does nothing when nobody is signed in. */
    suspend fun setAutoSkipSegments(value: Boolean) = set(ProfileSettingDefinitions.AutoSkipSegments, value)

    /** Does nothing when nobody is signed in. */
    suspend fun setDownloadOverMobile(value: Boolean) = set(ProfileSettingDefinitions.DownloadOverMobile, value)

    /** Does nothing when nobody is signed in. */
    suspend fun setAutoCleanWatched(value: Boolean) = set(ProfileSettingDefinitions.AutoCleanWatched, value)

    /** Accepts [NO_STORAGE_LIMIT] or a positive size; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setStorageLimitMb(value: Long) = set(ProfileSettingDefinitions.StorageLimitMb, value)

    /** Accepts one of [HOME_HERO_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setHomeHeroItems(value: Int) = set(ProfileSettingDefinitions.HomeHeroItems, value)

    /** Does nothing when nobody is signed in. */
    suspend fun setShowWatchedInRows(value: Boolean) = set(ProfileSettingDefinitions.ShowWatchedInRows, value)

    /** Does nothing when nobody is signed in. */
    suspend fun setShowPlaybackStats(value: Boolean) = set(ProfileSettingDefinitions.ShowPlaybackStats, value)

    /** Accepts 0 (off) or 2 to 5; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setBingeThreshold(value: Int) = set(ProfileSettingDefinitions.BingeThreshold, value)

    /** Accepts one of [HOME_GENRE_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setHomeGenreRows(value: Int) = set(ProfileSettingDefinitions.HomeGenreRows, value)

    /** The speed playback starts at, in percent, one of [SPEED_PERCENT_CHOICES]. Null when nobody is signed in. */
    val defaultSpeedPercent: Flow<Int?> = observe(ProfileSettingDefinitions.DefaultSpeedPercent)

    /** Accepts one of [SPEED_PERCENT_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setDefaultSpeedPercent(value: Int): Unit = set(ProfileSettingDefinitions.DefaultSpeedPercent, value)

    /** The speeds the player's menu offers, as percents joined by commas; 100 is always one. Null when nobody is signed in. */
    val offeredSpeeds: Flow<String?> = observe(ProfileSettingDefinitions.OfferedSpeeds)

    /** Accepts a list [offeredSpeedsValue] writes; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setOfferedSpeeds(value: String): Unit = set(ProfileSettingDefinitions.OfferedSpeeds, value)

    /** How the player seeks besides the scrubber, one of [SEEK_CONTROLS_CHOICES]. Null when nobody is signed in. */
    val seekControls: Flow<Int?> = observe(ProfileSettingDefinitions.SeekControls)

    /** Accepts one of [SEEK_CONTROLS_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setSeekControls(value: Int): Unit = set(ProfileSettingDefinitions.SeekControls, value)

    /** Whether the next episode starts by itself after a countdown. Null when nobody is signed in. */
    val autoPlayNext: Flow<Boolean?> = observe(ProfileSettingDefinitions.AutoPlayNext)

    /** Does nothing when nobody is signed in. */
    suspend fun setAutoPlayNext(value: Boolean): Unit = set(ProfileSettingDefinitions.AutoPlayNext, value)

    /** How long the Up next card counts down, in seconds, one of [UP_NEXT_COUNTDOWN_CHOICES]. Null when nobody is signed in. */
    val upNextCountdownSeconds: Flow<Int?> = observe(ProfileSettingDefinitions.UpNextCountdownSeconds)

    /** Accepts one of [UP_NEXT_COUNTDOWN_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setUpNextCountdownSeconds(value: Int): Unit = set(ProfileSettingDefinitions.UpNextCountdownSeconds, value)

    /** When the Up next card shows, one of [UP_NEXT_TIMING_CHOICES]. Null when nobody is signed in. */
    val upNextTiming: Flow<Int?> = observe(ProfileSettingDefinitions.UpNextTiming)

    /** Accepts one of [UP_NEXT_TIMING_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setUpNextTiming(value: Int): Unit = set(ProfileSettingDefinitions.UpNextTiming, value)

    /** How far before where the user stopped resuming starts, in seconds, one of [RESUME_REWIND_CHOICES]. Null when nobody is signed in. */
    val resumeRewindSeconds: Flow<Int?> = observe(ProfileSettingDefinitions.ResumeRewindSeconds)

    /** Accepts one of [RESUME_REWIND_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setResumeRewindSeconds(value: Int): Unit = set(ProfileSettingDefinitions.ResumeRewindSeconds, value)

    /** How long the player's controls stay after a touch, in seconds, one of [CONTROLS_HIDE_CHOICES]. Null when nobody is signed in. */
    val controlsHideSeconds: Flow<Int?> = observe(ProfileSettingDefinitions.ControlsHideSeconds)

    /** Accepts one of [CONTROLS_HIDE_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setControlsHideSeconds(value: Int): Unit = set(ProfileSettingDefinitions.ControlsHideSeconds, value)

    /** Whether the player shows the total length instead of the time left. Null when nobody is signed in. */
    val showTotalTime: Flow<Boolean?> = observe(ProfileSettingDefinitions.ShowTotalTime)

    /** Does nothing when nobody is signed in. */
    suspend fun setShowTotalTime(value: Boolean): Unit = set(ProfileSettingDefinitions.ShowTotalTime, value)

    /** How the picture fills the screen, one of [VIDEO_FIT_CHOICES]. Null when nobody is signed in. */
    val videoFit: Flow<Int?> = observe(ProfileSettingDefinitions.VideoFit)

    /** Accepts one of [VIDEO_FIT_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setVideoFit(value: Int): Unit = set(ProfileSettingDefinitions.VideoFit, value)

    /** Whether the scrubber shows trickplay pictures while dragging. Null when nobody is signed in. */
    val scrubPreviews: Flow<Boolean?> = observe(ProfileSettingDefinitions.ScrubPreviews)

    /** Does nothing when nobody is signed in. */
    suspend fun setScrubPreviews(value: Boolean): Unit = set(ProfileSettingDefinitions.ScrubPreviews, value)

    /** Subtitle text opacity in percent, one of [SUBTITLE_OPACITY_CHOICES]. Null when nobody is signed in. */
    val subtitleOpacity: Flow<Int?> = observe(ProfileSettingDefinitions.SubtitleOpacity)

    /** Accepts one of [SUBTITLE_OPACITY_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setSubtitleOpacity(value: Int): Unit = set(ProfileSettingDefinitions.SubtitleOpacity, value)

    /** Whether subtitle text is bold. Null when nobody is signed in. */
    val subtitleBold: Flow<Boolean?> = observe(ProfileSettingDefinitions.SubtitleBold)

    /** Does nothing when nobody is signed in. */
    suspend fun setSubtitleBold(value: Boolean): Unit = set(ProfileSettingDefinitions.SubtitleBold, value)

    /** How high subtitles sit, one of [SUBTITLE_POSITION_CHOICES]. Null when nobody is signed in. */
    val subtitlePosition: Flow<Int?> = observe(ProfileSettingDefinitions.SubtitlePosition)

    /** Accepts one of [SUBTITLE_POSITION_CHOICES]; anything else is ignored. Does nothing when nobody is signed in. */
    suspend fun setSubtitlePosition(value: Int): Unit = set(ProfileSettingDefinitions.SubtitlePosition, value)

    /** Where the hero picks its titles from, one of [HERO_SOURCE_CHOICES]. Null when nobody is signed in. */
    val heroSource: Flow<Int?> = observe(ProfileSettingDefinitions.HeroSource)

    /** Does nothing when nobody is signed in. */
    suspend fun setHeroSource(value: Int): Unit = set(ProfileSettingDefinitions.HeroSource, value)

    /** How tall the hero is, one of [HERO_HEIGHT_CHOICES]. Null when nobody is signed in. */
    val heroHeight: Flow<Int?> = observe(ProfileSettingDefinitions.HeroHeight)

    /** Does nothing when nobody is signed in. */
    suspend fun setHeroHeight(value: Int): Unit = set(ProfileSettingDefinitions.HeroHeight, value)

    /** Seconds each hero page shows before the carousel moves on; 0 never moves on by itself. Null when nobody is signed in. */
    val heroAdvanceSeconds: Flow<Int?> = observe(ProfileSettingDefinitions.HeroAdvanceSeconds)

    /** Does nothing when nobody is signed in. */
    suspend fun setHeroAdvanceSeconds(value: Int): Unit = set(ProfileSettingDefinitions.HeroAdvanceSeconds, value)

    /** The genres chosen for Home's rows, by id, joined by commas; used when the genre rows are set to Chosen. Null when nobody is signed in. */
    val homeGenreIds: Flow<String?> = observe(ProfileSettingDefinitions.HomeGenreIds)

    /** Does nothing when nobody is signed in. */
    suspend fun setHomeGenreIds(value: String): Unit = set(ProfileSettingDefinitions.HomeGenreIds, value)

    /** Home's rows as the profile arranged them ([HomeLayout]); empty is today's order. Null when nobody is signed in. */
    val homeRowLayout: Flow<String?> = observe(ProfileSettingDefinitions.HomeRowLayout)

    /** Does nothing when nobody is signed in. */
    suspend fun setHomeRowLayout(rows: List<HomeRowSetting>): Unit = set(ProfileSettingDefinitions.HomeRowLayout, HomeLayout.serialize(rows))

    /** Puts Home's rows back in today's order, all shown, with their own titles. Does nothing when nobody is signed in. */
    suspend fun resetHomeRowLayout(): Unit = set(ProfileSettingDefinitions.HomeRowLayout, "")

    /** The tabs as the profile arranged them ([TabLayout]); empty is today's tabs. Null when nobody is signed in. */
    val tabLayout: Flow<String?> = observe(ProfileSettingDefinitions.TabLayoutSetting)

    /** Does nothing when nobody is signed in. */
    suspend fun setTabLayout(tabs: List<TabSetting>): Unit = set(ProfileSettingDefinitions.TabLayoutSetting, TabLayout.serialize(tabs))

    /** The tab the app opens on, by [AppTab] name. Null when nobody is signed in. */
    val startTab: Flow<String?> = observe(ProfileSettingDefinitions.StartTab)

    /** Does nothing when nobody is signed in. */
    suspend fun setStartTab(tab: AppTab): Unit = set(ProfileSettingDefinitions.StartTab, tab.name)

    /** Puts the tabs back to today's: every tab, in today's order, opening on Home. Does nothing when nobody is signed in. */
    suspend fun resetTabs(): Unit = reset(listOf(ProfileSettingDefinitions.TabLayoutSetting, ProfileSettingDefinitions.StartTab))

    /** How the Library tab and category pages list titles: [LIBRARY_POSTERS] or [LIBRARY_LIST]. Null when nobody is signed in. */
    val libraryView: Flow<Int?> = observe(ProfileSettingDefinitions.LibraryView)

    /** Does nothing when nobody is signed in. */
    suspend fun setLibraryView(value: Int): Unit = set(ProfileSettingDefinitions.LibraryView, value)

    /** How many posters fit across those pages, a [GridDensity] ordinal. Null when nobody is signed in. */
    val libraryGrid: Flow<Int?> = observe(ProfileSettingDefinitions.LibraryGrid)

    /** Does nothing when nobody is signed in. */
    suspend fun setLibraryGrid(value: Int): Unit = set(ProfileSettingDefinitions.LibraryGrid, value)

    /** The Search filter a new search starts on, by name. Null when nobody is signed in. */
    val searchStartFilter: Flow<String?> = observe(ProfileSettingDefinitions.SearchStartFilter)

    /** Does nothing when nobody is signed in. */
    suspend fun setSearchStartFilter(value: String): Unit = set(ProfileSettingDefinitions.SearchStartFilter, value)

    /** Whether Search keeps what was searched for. Null when nobody is signed in. */
    val keepSearchHistory: Flow<Boolean?> = observe(ProfileSettingDefinitions.KeepSearchHistory)

    /** Does nothing when nobody is signed in. */
    suspend fun setKeepSearchHistory(value: Boolean): Unit = set(ProfileSettingDefinitions.KeepSearchHistory, value)

    /** Whether Search also asks Seerr. Null when nobody is signed in. */
    val seerrInSearch: Flow<Boolean?> = observe(ProfileSettingDefinitions.SeerrInSearch)

    /** Does nothing when nobody is signed in. */
    suspend fun setSeerrInSearch(value: Boolean): Unit = set(ProfileSettingDefinitions.SeerrInSearch, value)

    /** The sections of a title's page as the profile arranged them ([ItemLayout]). Null when nobody is signed in. */
    val itemSections: Flow<String?> = observe(ProfileSettingDefinitions.ItemSections)

    /** Does nothing when nobody is signed in. */
    suspend fun setItemSections(sections: List<ItemSectionSetting>): Unit = set(ProfileSettingDefinitions.ItemSections, ItemLayout.serialize(sections))

    /** Which ratings a title shows. Null when nobody is signed in. */
    val showCommunityRating: Flow<Boolean?> = observe(ProfileSettingDefinitions.ShowCommunityRating)
    val showCriticRating: Flow<Boolean?> = observe(ProfileSettingDefinitions.ShowCriticRating)
    val showAgeRating: Flow<Boolean?> = observe(ProfileSettingDefinitions.ShowAgeRating)

    /** Does nothing when nobody is signed in. */
    suspend fun setShowCommunityRating(value: Boolean): Unit = set(ProfileSettingDefinitions.ShowCommunityRating, value)

    /** Does nothing when nobody is signed in. */
    suspend fun setShowCriticRating(value: Boolean): Unit = set(ProfileSettingDefinitions.ShowCriticRating, value)

    /** Does nothing when nobody is signed in. */
    suspend fun setShowAgeRating(value: Boolean): Unit = set(ProfileSettingDefinitions.ShowAgeRating, value)

    /** How often, in hours, the device looks for new titles for this profile. Null when nobody is signed in. */
    val newTitlesCheckHours: Flow<Int?> = observe(ProfileSettingDefinitions.NewTitlesCheckHours)

    /** Does nothing when nobody is signed in, or for a value off [CHECK_HOURS_CHOICES]. */
    suspend fun setNewTitlesCheckHours(hours: Int): Unit = set(ProfileSettingDefinitions.NewTitlesCheckHours, hours)

    /** Puts a title page's sections and ratings back to today's. Does nothing when nobody is signed in. */
    suspend fun resetItemPage(): Unit = reset(ProfileSettingDefinitions.itemPage)

    /** Puts every setting on the Player page back to its default. Does nothing when nobody is signed in. */
    suspend fun resetPlayer(): Unit = reset(ProfileSettingDefinitions.playerPage)

    /** Puts the profile's settings back to their defaults, all but [ProfileSettingDefinitions.keptOnReset]. Does nothing when nobody is signed in. */
    suspend fun resetAll(): Unit = reset(ProfileSettingDefinitions.all.filterNot { it in ProfileSettingDefinitions.keptOnReset })

    private suspend fun reset(settings: List<ProfileSetting<*>>) {
        settings.forEach { setting -> resetOne(setting) }
    }

    private suspend fun <T : Any> resetOne(setting: ProfileSetting<T>): Unit = set(setting, setting.default)

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> forAccount(observe: (Account) -> Flow<T?>): Flow<T?> = connection.state
        .map { it.accountOrNull() }
        .distinctUntilChanged()
        .flatMapLatest { account -> if (account == null) flowOf(null) else observe(account) }

    companion object {
        const val DEFAULT_SKIP_BACK_SECONDS = 10
        const val DEFAULT_SKIP_FORWARD_SECONDS = 10

        /** The skip-back lengths, in seconds, in the order the setting lists them. */
        val SKIP_BACK_CHOICES = listOf(5, 10, 15, 30)

        /** The skip-forward lengths, in seconds, in the order the setting lists them. */
        val SKIP_FORWARD_CHOICES = listOf(10, 15, 30, 45, 60)

        const val DEFAULT_DIM_WHEN_PAUSED_MINUTES = 5

        /** How long the player waits while paused before it dims the screen, in minutes, in the order the setting lists them; 0 is never. */
        val DIM_WHEN_PAUSED_CHOICES = listOf(0, 1, 2, 5, 10, 15)

        const val DEFAULT_BUFFER_AHEAD_SECONDS = 20

        /** How far ahead the player loads, in seconds, in the order the setting lists them; 0 is Auto, the platform player's own choice. */
        val BUFFER_AHEAD_CHOICES = listOf(0, 10, 20, 30, 40, 50, 60)

        /** Streaming bitrate caps in bits per second, in the order the setting lists them; 0 is Maximum. */
        val QUALITY_CHOICES = listOf(0, 40_000_000, 10_000_000, 4_000_000, 1_500_000)

        /** Medium text, white, over a shadow; the same values the DAO's reset query writes. */
        const val DEFAULT_SUBTITLE_SIZE = 1

        const val DEFAULT_SUBTITLE_TEXT_COLOR = 0

        const val DEFAULT_SUBTITLE_BACKGROUND = 1

        /** Subtitle sizes: small, medium, large, extra large. */
        val SUBTITLE_SIZE_CHOICES = listOf(0, 1, 2, 3)

        /** Subtitle text colours: white, yellow, light blue, green, pink. */
        val SUBTITLE_COLOR_CHOICES = listOf(0, 1, 2, 3, 4)

        /** Subtitle backgrounds: none, shadow, box, outline. */
        val SUBTITLE_BACKGROUND_CHOICES = listOf(0, 1, 2, 3)

        const val SUBTITLE_BACKGROUND_OUTLINE = 3

        const val DEFAULT_SUBTITLE_OPACITY = 100

        /** Subtitle text opacity, in percent. */
        val SUBTITLE_OPACITY_CHOICES = listOf(100, 75, 50)

        const val SUBTITLE_AT_BOTTOM = 0

        const val SUBTITLE_RAISED = 1

        const val SUBTITLE_HIGH = 2

        /** How high subtitles sit: at the bottom, raised, high. */
        val SUBTITLE_POSITION_CHOICES = listOf(SUBTITLE_AT_BOTTOM, SUBTITLE_RAISED, SUBTITLE_HIGH)

        /** The hero picks from what was added lately and from My List, as before it could be chosen. */
        const val HERO_FROM_NEW_AND_MY_LIST = 0

        const val HERO_FROM_NEW = 1

        const val HERO_FROM_MY_LIST = 2

        /** The hero picks unwatched titles at random from the whole library, the best rated first. */
        const val HERO_FROM_UNWATCHED = 3

        val HERO_SOURCE_CHOICES = listOf(HERO_FROM_NEW_AND_MY_LIST, HERO_FROM_NEW, HERO_FROM_MY_LIST, HERO_FROM_UNWATCHED)

        const val HERO_SHORT = 0

        const val HERO_STANDARD = 1

        /** The Library tab and category pages show posters in a grid, or a list. */
        const val LIBRARY_POSTERS = 0
        const val LIBRARY_LIST = 1

        const val HERO_TALL = 2

        val HERO_HEIGHT_CHOICES = listOf(HERO_SHORT, HERO_STANDARD, HERO_TALL)

        const val DEFAULT_HERO_ADVANCE_SECONDS = 8

        /** How long each hero page shows, in seconds; 0 never moves on by itself. */
        val HERO_ADVANCE_CHOICES = listOf(0, 5, 8, 12, 20)

        /** Home shows a row for each genre the profile chose ([homeGenreIds]). */
        const val HOME_GENRES_CHOSEN = -2

        /** The chosen genre ids stored as [value], in the order they were stored, without blanks or repeats. */
        fun homeGenreIds(value: String): List<String> = value.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()

        const val DEFAULT_SPEED_PERCENT = 100

        /** Every speed the player can offer, in percent. */
        val SPEED_PERCENT_CHOICES = listOf(50, 75, 100, 125, 150, 175, 200)

        /** The speeds the menu offers until the profile changes them. */
        const val DEFAULT_OFFERED_SPEEDS = "50,75,100,125,150,200"

        /** The offered speeds stored as [value], in [SPEED_PERCENT_CHOICES] order with 100 always among them; unknown parts are dropped. */
        fun offeredSpeeds(value: String): List<Int> {
            val parts: Set<Int> = value.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet() + DEFAULT_SPEED_PERCENT

            return SPEED_PERCENT_CHOICES.filter { it in parts }
        }

        /** How [speeds] are stored: the same normalised list [offeredSpeeds] reads. */
        fun offeredSpeedsValue(speeds: Collection<Int>): String = offeredSpeeds(speeds.joinToString(",")).joinToString(",")

        const val SEEK_BUTTONS_AND_DOUBLE_TAP = 0

        const val SEEK_BUTTONS_ONLY = 1

        const val SEEK_DOUBLE_TAP_ONLY = 2

        const val SEEK_SCRUBBER_ONLY = 3

        /** How the player seeks besides the scrubber. */
        val SEEK_CONTROLS_CHOICES = listOf(SEEK_BUTTONS_AND_DOUBLE_TAP, SEEK_BUTTONS_ONLY, SEEK_DOUBLE_TAP_ONLY, SEEK_SCRUBBER_ONLY)

        const val DEFAULT_UP_NEXT_COUNTDOWN_SECONDS = 10

        /** How long the Up next card counts down, in seconds. */
        val UP_NEXT_COUNTDOWN_CHOICES = listOf(5, 10, 15, 20, 30)

        /** Up next shows when the credits start, or in the last 30 seconds when the episode has none marked. */
        const val UP_NEXT_AT_CREDITS = 0

        /** Up next shows in the last 30 seconds, whatever the credits. */
        const val UP_NEXT_AT_END = 1

        val UP_NEXT_TIMING_CHOICES = listOf(UP_NEXT_AT_CREDITS, UP_NEXT_AT_END)

        const val DEFAULT_RESUME_REWIND_SECONDS = 5

        /** How far before where the user stopped resuming starts, in seconds; 0 is right there. */
        val RESUME_REWIND_CHOICES = listOf(0, 5, 10, 15, 30)

        const val DEFAULT_CONTROLS_HIDE_SECONDS = 3

        /** How long the controls stay after a touch, in seconds. */
        val CONTROLS_HIDE_CHOICES = listOf(2, 3, 5, 8)

        /** The whole picture shows, with bars where its shape differs from the screen's. */
        const val VIDEO_FIT = 0

        /** The picture is stretched to the screen. */
        const val VIDEO_FILL = 1

        /** The picture fills the screen and its edges are cut off. */
        const val VIDEO_ZOOM = 2

        val VIDEO_FIT_CHOICES = listOf(VIDEO_FIT, VIDEO_FILL, VIDEO_ZOOM)

        /** Notification scope: new episodes of the shows the profile follows, and new movies. */
        const val NOTIFY_FOLLOWED = 0

        /** Notification scope: everything new in the library. */
        const val NOTIFY_EVERYTHING = 1

        const val DEFAULT_NOTIFICATION_SCOPE = NOTIFY_FOLLOWED

        /** What notifies, in the order the setting lists them. */
        val NOTIFICATION_SCOPE_CHOICES = listOf(NOTIFY_FOLLOWED, NOTIFY_EVERYTHING)

        /** How often, in hours, the device looks for new titles. */
        const val DEFAULT_CHECK_HOURS = 4
        val CHECK_HOURS_CHOICES = listOf(1, 2, DEFAULT_CHECK_HOURS, 8, 24)

        /** Episodes in a row before the player asks "Are you still watching?". */
        const val DEFAULT_BINGE_THRESHOLD = 3

        /** The downloads' storage limit when there is none. */
        const val NO_STORAGE_LIMIT = 0L

        /** Every genre gets a row on Home (what a profile that existed before the limit was added keeps). */
        const val HOME_GENRES_ALL = 0

        /** Home shows no genre rows. */
        const val HOME_GENRES_NONE = -1

        /** The Home hero features one item, as before it could feature more. */
        const val DEFAULT_HOME_HERO_ITEMS = 1

        /** How many items the Home hero features, in the order the setting lists them; 0 is off, 2 and up a carousel. */
        val HOME_HERO_CHOICES = listOf(0, 1, 2, 3, 4, 5)

        /** The choices, in the order the setting lists them. */
        val HOME_GENRE_CHOICES = listOf(HOME_GENRES_ALL, 20, 10, 5, 3, HOME_GENRES_CHOSEN, HOME_GENRES_NONE)
    }
}
