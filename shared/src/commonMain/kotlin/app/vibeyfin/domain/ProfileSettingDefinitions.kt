package app.vibeyfin.domain

import app.vibeyfin.data.db.AccountDao
import app.vibeyfin.data.db.NEW_PROFILE_HOME_GENRE_ROWS
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Every setting of a profile, once: its default, which values it accepts, and how the [AccountDao] reads and writes it. */
object ProfileSettingDefinitions {
    val ShowPlaybackStats = ProfileSetting(
        default = false,
        read = { dao, a -> dao.observeShowPlaybackStats(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setShowPlaybackStats(a.serverId, a.userId, v) },
    )

    val BingeThreshold = ProfileSetting(
        default = ProfileSettings.DEFAULT_BINGE_THRESHOLD,
        accepts = { it == 0 || it in 2..5 },
        read = { dao, a -> dao.observeBingeThreshold(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setBingeThreshold(a.serverId, a.userId, v) },
    )

    val HomeGenreRows = ProfileSetting(
        default = NEW_PROFILE_HOME_GENRE_ROWS,
        accepts = { it in ProfileSettings.HOME_GENRE_CHOICES },
        read = { dao, a -> dao.observeHomeGenreRows(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setHomeGenreRows(a.serverId, a.userId, v) },
    )

    val HomeHeroItems = ProfileSetting(
        default = ProfileSettings.DEFAULT_HOME_HERO_ITEMS,
        accepts = { it in ProfileSettings.HOME_HERO_CHOICES },
        read = { dao, a -> dao.observeHomeHeroItems(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setHomeHeroItems(a.serverId, a.userId, v) },
    )

    val ShowWatchedInRows = ProfileSetting(
        default = true,
        read = { dao, a -> dao.observeShowWatchedInRows(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setShowWatchedInRows(a.serverId, a.userId, v) },
    )

    val SkipBackSeconds = ProfileSetting(
        default = ProfileSettings.DEFAULT_SKIP_BACK_SECONDS,
        accepts = { it in ProfileSettings.SKIP_BACK_CHOICES },
        read = { dao, a -> dao.observeSkipBackSeconds(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setSkipBackSeconds(a.serverId, a.userId, v) },
    )

    val SkipForwardSeconds = ProfileSetting(
        default = ProfileSettings.DEFAULT_SKIP_FORWARD_SECONDS,
        accepts = { it in ProfileSettings.SKIP_FORWARD_CHOICES },
        read = { dao, a -> dao.observeSkipForwardSeconds(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setSkipForwardSeconds(a.serverId, a.userId, v) },
    )

    val AutoSkipSegments = ProfileSetting(
        default = false,
        read = { dao, a -> dao.observeAutoSkipSegments(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setAutoSkipSegments(a.serverId, a.userId, v) },
    )

    val PictureInPicture = ProfileSetting(
        default = true,
        read = { dao, a -> dao.observePictureInPicture(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setPictureInPicture(a.serverId, a.userId, v) },
    )

    val SwipeGestures = ProfileSetting(
        default = true,
        read = { dao, a -> dao.observeSwipeGestures(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setSwipeGestures(a.serverId, a.userId, v) },
    )

    val DimWhenPausedMinutes = ProfileSetting(
        default = ProfileSettings.DEFAULT_DIM_WHEN_PAUSED_MINUTES,
        accepts = { it in ProfileSettings.DIM_WHEN_PAUSED_CHOICES },
        read = { dao, a -> dao.observeDimWhenPausedMinutes(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setDimWhenPausedMinutes(a.serverId, a.userId, v) },
    )

    val BufferAheadSeconds = ProfileSetting(
        default = ProfileSettings.DEFAULT_BUFFER_AHEAD_SECONDS,
        accepts = { it in ProfileSettings.BUFFER_AHEAD_CHOICES },
        read = { dao, a -> dao.observeBufferAheadSeconds(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setBufferAheadSeconds(a.serverId, a.userId, v) },
    )

    val MaxStreamingBitrate = ProfileSetting(
        default = 0,
        accepts = { it in ProfileSettings.QUALITY_CHOICES },
        read = { dao, a -> dao.observeMaxStreamingBitrate(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setMaxStreamingBitrate(a.serverId, a.userId, v) },
    )

    val CaptionsFollowSystem = ProfileSetting(
        default = true,
        read = { dao, a -> dao.observeCaptionsFollowSystem(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setCaptionsFollowSystem(a.serverId, a.userId, v) },
    )

    val SubtitleSize = ProfileSetting(
        default = ProfileSettings.DEFAULT_SUBTITLE_SIZE,
        accepts = { it in ProfileSettings.SUBTITLE_SIZE_CHOICES },
        read = { dao, a -> dao.observeSubtitleSize(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setSubtitleSize(a.serverId, a.userId, v) },
    )

    val SubtitleTextColor = ProfileSetting(
        default = ProfileSettings.DEFAULT_SUBTITLE_TEXT_COLOR,
        accepts = { it in ProfileSettings.SUBTITLE_COLOR_CHOICES },
        read = { dao, a -> dao.observeSubtitleTextColor(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setSubtitleTextColor(a.serverId, a.userId, v) },
    )

    val SubtitleBackground = ProfileSetting(
        default = ProfileSettings.DEFAULT_SUBTITLE_BACKGROUND,
        accepts = { it in ProfileSettings.SUBTITLE_BACKGROUND_CHOICES },
        read = { dao, a -> dao.observeSubtitleBackground(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setSubtitleBackground(a.serverId, a.userId, v) },
    )

    val NotificationsEnabled = ProfileSetting(
        default = false,
        read = { dao, a -> dao.observeNotificationsEnabled(a.serverId, a.userId) },
        write = { dao, a, v ->
            dao.setNotificationsEnabled(a.serverId, a.userId, v)
            if (!v) dao.clearNotified(a.serverId, a.userId)
        },
    )

    val DownloadNotifications = ProfileSetting(
        default = true,
        read = { dao, a -> dao.observeDownloadNotifications(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setDownloadNotifications(a.serverId, a.userId, v) },
    )

    val NotificationScope = ProfileSetting(
        default = ProfileSettings.DEFAULT_NOTIFICATION_SCOPE,
        accepts = { it in ProfileSettings.NOTIFICATION_SCOPE_CHOICES },
        read = { dao, a -> dao.observeNotificationScope(a.serverId, a.userId) },
        write = { dao, a, v ->
            val before = dao.observeNotificationScope(a.serverId, a.userId).first() ?: ProfileSettings.DEFAULT_NOTIFICATION_SCOPE
            dao.setNotificationScope(a.serverId, a.userId, v)
            if (v != before) dao.clearNotified(a.serverId, a.userId)
        },
    )

    val KidsProfile = ProfileSetting(
        default = false,
        read = { dao, a -> dao.observeKidsProfile(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setKidsProfile(a.serverId, a.userId, v) },
    )

    /** Written by the three PIN switches, not as a whole. */
    val PinGateSwitches = ProfileSetting(
        default = PinGates(),
        read = { dao, a -> dao.observePinGates(a.serverId, a.userId).map { it.toGates() } },
    )

    val DownloadOverMobile = ProfileSetting(
        default = false,
        read = { dao, a -> dao.observeDownloadOverMobile(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setDownloadOverMobile(a.serverId, a.userId, v) },
    )

    val AutoCleanWatched = ProfileSetting(
        default = false,
        read = { dao, a -> dao.observeAutoCleanWatched(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setAutoCleanWatched(a.serverId, a.userId, v) },
    )

    val StorageLimitMb = ProfileSetting(
        default = ProfileSettings.NO_STORAGE_LIMIT,
        accepts = { it >= ProfileSettings.NO_STORAGE_LIMIT },
        read = { dao, a -> dao.observeStorageLimitMb(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setStorageLimitMb(a.serverId, a.userId, v) },
    )

    val ThemeId = ProfileSetting(
        default = ThemeIds.DEFAULT,
        accepts = { it in ThemeIds.all },
        read = { dao, a -> dao.observeThemeId(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setThemeId(a.serverId, a.userId, v) },
    )

    val DefaultSpeedPercent = ProfileSetting(
        default = ProfileSettings.DEFAULT_SPEED_PERCENT,
        accepts = { it in ProfileSettings.SPEED_PERCENT_CHOICES },
        read = { dao, a -> dao.observeDefaultSpeedPercent(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setDefaultSpeedPercent(a.serverId, a.userId, v) },
    )

    val OfferedSpeeds = ProfileSetting(
        default = ProfileSettings.DEFAULT_OFFERED_SPEEDS,
        accepts = { it == ProfileSettings.offeredSpeedsValue(ProfileSettings.offeredSpeeds(it)) },
        read = { dao, a -> dao.observeOfferedSpeeds(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setOfferedSpeeds(a.serverId, a.userId, v) },
    )

    val SeekControls = ProfileSetting(
        default = app.vibeyfin.domain.SeekControls.ButtonsAndDoubleTap.code,
        accepts = { it in storedCodes<app.vibeyfin.domain.SeekControls>() },
        read = { dao, a -> dao.observeSeekControls(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setSeekControls(a.serverId, a.userId, v) },
    )

    val AutoPlayNext = ProfileSetting(
        default = true,
        read = { dao, a -> dao.observeAutoPlayNext(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setAutoPlayNext(a.serverId, a.userId, v) },
    )

    val UpNextCountdownSeconds = ProfileSetting(
        default = ProfileSettings.DEFAULT_UP_NEXT_COUNTDOWN_SECONDS,
        accepts = { it in ProfileSettings.UP_NEXT_COUNTDOWN_CHOICES },
        read = { dao, a -> dao.observeUpNextCountdownSeconds(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setUpNextCountdownSeconds(a.serverId, a.userId, v) },
    )

    val UpNextTiming = ProfileSetting(
        default = app.vibeyfin.domain.UpNextTiming.AtCredits.code,
        accepts = { it in storedCodes<app.vibeyfin.domain.UpNextTiming>() },
        read = { dao, a -> dao.observeUpNextTiming(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setUpNextTiming(a.serverId, a.userId, v) },
    )

    val ResumeRewindSeconds = ProfileSetting(
        default = ProfileSettings.DEFAULT_RESUME_REWIND_SECONDS,
        accepts = { it in ProfileSettings.RESUME_REWIND_CHOICES },
        read = { dao, a -> dao.observeResumeRewindSeconds(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setResumeRewindSeconds(a.serverId, a.userId, v) },
    )

    val ControlsHideSeconds = ProfileSetting(
        default = ProfileSettings.DEFAULT_CONTROLS_HIDE_SECONDS,
        accepts = { it in ProfileSettings.CONTROLS_HIDE_CHOICES },
        read = { dao, a -> dao.observeControlsHideSeconds(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setControlsHideSeconds(a.serverId, a.userId, v) },
    )

    val ShowTotalTime = ProfileSetting(
        default = false,
        read = { dao, a -> dao.observeShowTotalTime(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setShowTotalTime(a.serverId, a.userId, v) },
    )

    val VideoFit = ProfileSetting(
        default = app.vibeyfin.domain.VideoFit.Fit.code,
        accepts = { it in storedCodes<app.vibeyfin.domain.VideoFit>() },
        read = { dao, a -> dao.observeVideoFit(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setVideoFit(a.serverId, a.userId, v) },
    )

    val ScrubPreviews = ProfileSetting(
        default = true,
        read = { dao, a -> dao.observeScrubPreviews(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setScrubPreviews(a.serverId, a.userId, v) },
    )

    val SubtitleOpacity = ProfileSetting(
        default = ProfileSettings.DEFAULT_SUBTITLE_OPACITY,
        accepts = { it in ProfileSettings.SUBTITLE_OPACITY_CHOICES },
        read = { dao, a -> dao.observeSubtitleOpacity(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setSubtitleOpacity(a.serverId, a.userId, v) },
    )

    val SubtitleBold = ProfileSetting(
        default = false,
        read = { dao, a -> dao.observeSubtitleBold(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setSubtitleBold(a.serverId, a.userId, v) },
    )

    val SubtitlePosition = ProfileSetting(
        default = app.vibeyfin.domain.SubtitlePosition.Bottom.code,
        accepts = { it in storedCodes<app.vibeyfin.domain.SubtitlePosition>() },
        read = { dao, a -> dao.observeSubtitlePosition(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setSubtitlePosition(a.serverId, a.userId, v) },
    )

    val HeroSource = ProfileSetting(
        default = ProfileSettings.HERO_FROM_NEW_AND_MY_LIST,
        accepts = { it in ProfileSettings.HERO_SOURCE_CHOICES },
        read = { dao, a -> dao.observeHeroSource(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setHeroSource(a.serverId, a.userId, v) },
    )

    val HeroHeight = ProfileSetting(
        default = ProfileSettings.HERO_STANDARD,
        accepts = { it in ProfileSettings.HERO_HEIGHT_CHOICES },
        read = { dao, a -> dao.observeHeroHeight(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setHeroHeight(a.serverId, a.userId, v) },
    )

    val HeroAdvanceSeconds = ProfileSetting(
        default = ProfileSettings.DEFAULT_HERO_ADVANCE_SECONDS,
        accepts = { it in ProfileSettings.HERO_ADVANCE_CHOICES },
        read = { dao, a -> dao.observeHeroAdvanceSeconds(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setHeroAdvanceSeconds(a.serverId, a.userId, v) },
    )

    val HomeGenreIds = ProfileSetting(
        default = "",
        read = { dao, a -> dao.observeHomeGenreIds(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setHomeGenreIds(a.serverId, a.userId, v) },
    )

    val HomeRowLayout = ProfileSetting(
        default = "",
        read = { dao, a -> dao.observeHomeRowLayout(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setHomeRowLayout(a.serverId, a.userId, v) },
    )

    val TabLayoutSetting = ProfileSetting(
        default = "",
        read = { dao, a -> dao.observeTabLayout(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setTabLayout(a.serverId, a.userId, v) },
    )

    val StartTab = ProfileSetting(
        default = AppTab.Home.name,
        accepts = { value -> AppTab.entries.any { it.name == value } },
        read = { dao, a -> dao.observeStartTab(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setStartTab(a.serverId, a.userId, v) },
    )

    val LibraryView = ProfileSetting(
        default = ProfileSettings.LIBRARY_POSTERS,
        accepts = { it == ProfileSettings.LIBRARY_POSTERS || it == ProfileSettings.LIBRARY_LIST },
        read = { dao, a -> dao.observeLibraryView(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setLibraryView(a.serverId, a.userId, v) },
    )

    val LibraryGrid = ProfileSetting(
        default = GridDensity.Standard.code,
        accepts = { it in storedCodes<GridDensity>() },
        read = { dao, a -> dao.observeLibraryGrid(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setLibraryGrid(a.serverId, a.userId, v) },
    )

    val SearchStartFilter = ProfileSetting(
        default = "All",
        accepts = { it in SEARCH_START_FILTERS },
        read = { dao, a -> dao.observeSearchStartFilter(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setSearchStartFilter(a.serverId, a.userId, v) },
    )

    val KeepSearchHistory = ProfileSetting(
        default = true,
        read = { dao, a -> dao.observeKeepSearchHistory(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setKeepSearchHistory(a.serverId, a.userId, v) },
    )

    val SeerrInSearch = ProfileSetting(
        default = true,
        read = { dao, a -> dao.observeSeerrInSearch(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setSeerrInSearch(a.serverId, a.userId, v) },
    )

    val SeerrOnPersonPages = ProfileSetting(
        default = true,
        read = { dao, a -> dao.observeSeerrOnPersonPages(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setSeerrOnPersonPages(a.serverId, a.userId, v) },
    )

    val ItemSections = ProfileSetting(
        default = "",
        read = { dao, a -> dao.observeItemSections(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setItemSections(a.serverId, a.userId, v) },
    )

    val ShowCommunityRating = ProfileSetting(
        default = true,
        read = { dao, a -> dao.observeShowCommunityRating(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setShowCommunityRating(a.serverId, a.userId, v) },
    )

    val ShowCriticRating = ProfileSetting(
        default = true,
        read = { dao, a -> dao.observeShowCriticRating(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setShowCriticRating(a.serverId, a.userId, v) },
    )

    val ShowAgeRating = ProfileSetting(
        default = true,
        read = { dao, a -> dao.observeShowAgeRating(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setShowAgeRating(a.serverId, a.userId, v) },
    )

    val NewTitlesCheckHours = ProfileSetting(
        default = ProfileSettings.DEFAULT_CHECK_HOURS,
        accepts = { it in ProfileSettings.CHECK_HOURS_CHOICES },
        read = { dao, a -> dao.observeProfileCheckHours(a.serverId, a.userId) },
        write = { dao, a, v -> dao.setProfileCheckHours(a.serverId, a.userId, v) },
    )

    /** The settings on the Title pages page, which "Reset title pages" puts back. */
    val itemPage: List<ProfileSetting<*>> by lazy { listOf(ItemSections, ShowCommunityRating, ShowCriticRating, ShowAgeRating) }

    /** The settings on the Player page, which "Reset player settings" puts back. */
    val playerPage: List<ProfileSetting<*>> = listOf(
        SkipBackSeconds, SkipForwardSeconds, SeekControls, AutoSkipSegments, AutoPlayNext, UpNextCountdownSeconds, UpNextTiming, BingeThreshold,
        DefaultSpeedPercent, OfferedSpeeds, ResumeRewindSeconds, VideoFit, ControlsHideSeconds, ShowTotalTime, ScrubPreviews, PictureInPicture,
        SwipeGestures, DimWhenPausedMinutes, BufferAheadSeconds,
    )

    val featuredPage: List<ProfileSetting<*>> by lazy { listOf(HomeHeroItems, HeroSource, HeroHeight, HeroAdvanceSeconds) }

    val librarySearchPage: List<ProfileSetting<*>> by lazy { listOf(LibraryView, LibraryGrid, SearchStartFilter, KeepSearchHistory, SeerrInSearch, SeerrOnPersonPages) }

    val downloadsPage: List<ProfileSetting<*>> by lazy { listOf(DownloadOverMobile, AutoCleanWatched, StorageLimitMb) }

    val notificationsPage: List<ProfileSetting<*>> by lazy { listOf(NotificationsEnabled, NotificationScope, NewTitlesCheckHours, DownloadNotifications) }

    val tabsPage: List<ProfileSetting<*>> by lazy { listOf(TabLayoutSetting, StartTab) }

    /** What "Reset all settings" keeps: a kids profile stays one, and its PIN gates are the PIN's own. */
    val keptOnReset: Set<ProfileSetting<*>> by lazy { setOf(KidsProfile, PinGateSwitches) }

    internal val all: List<ProfileSetting<*>> = listOf(
        ShowPlaybackStats, BingeThreshold, HomeGenreRows, HomeHeroItems, ShowWatchedInRows, SkipBackSeconds, SkipForwardSeconds, AutoSkipSegments,
        PictureInPicture, SwipeGestures, DimWhenPausedMinutes, BufferAheadSeconds, MaxStreamingBitrate, CaptionsFollowSystem, SubtitleSize, SubtitleTextColor,
        SubtitleBackground, NotificationsEnabled, DownloadNotifications, NotificationScope, KidsProfile, PinGateSwitches, DownloadOverMobile, AutoCleanWatched,
        StorageLimitMb, ThemeId, DefaultSpeedPercent, OfferedSpeeds, SeekControls, AutoPlayNext, UpNextCountdownSeconds, UpNextTiming,
        ResumeRewindSeconds, ControlsHideSeconds, ShowTotalTime, VideoFit, ScrubPreviews, SubtitleOpacity, SubtitleBold, SubtitlePosition,
        HeroSource, HeroHeight, HeroAdvanceSeconds, HomeGenreIds, HomeRowLayout, TabLayoutSetting, StartTab, LibraryView, LibraryGrid, SearchStartFilter,
        KeepSearchHistory, SeerrInSearch, NewTitlesCheckHours, ItemSections, ShowCommunityRating, ShowCriticRating, ShowAgeRating,
    )
}

// The Search filters a search can start on: the picker leaves out Seerr's, which only applies once there are results
private val SEARCH_START_FILTERS: Set<String> = setOf("All", "Movies", "Shows", "Episodes", "People", "Collections")
