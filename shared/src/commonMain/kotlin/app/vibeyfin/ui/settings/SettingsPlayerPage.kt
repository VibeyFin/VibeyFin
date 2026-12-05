package app.vibeyfin.ui.settings

import app.vibeyfin.domain.ProfileSettings
import app.vibeyfin.domain.SeekControls
import app.vibeyfin.domain.UpNextTiming
import app.vibeyfin.domain.VideoFit
import app.vibeyfin.ui.common.Strings

/** The profile's player settings shown on the Player page, as stored; each has today's behaviour as its default. */
data class PlayerSettingsValues(
    val seekControls: Int = SeekControls.ButtonsAndDoubleTap.code,
    val autoPlayNext: Boolean = true,
    val upNextCountdownSeconds: Int = ProfileSettings.DEFAULT_UP_NEXT_COUNTDOWN_SECONDS,
    val upNextTiming: Int = UpNextTiming.AtCredits.code,
    val defaultSpeedPercent: Int = ProfileSettings.DEFAULT_SPEED_PERCENT,
    /** The speeds the menu offers, in percent, 100 always among them. */
    val offeredSpeeds: List<Int> = ProfileSettings.offeredSpeeds(ProfileSettings.DEFAULT_OFFERED_SPEEDS),
    val resumeRewindSeconds: Int = ProfileSettings.DEFAULT_RESUME_REWIND_SECONDS,
    val videoFit: Int = VideoFit.Fit.code,
    val controlsHideSeconds: Int = ProfileSettings.DEFAULT_CONTROLS_HIDE_SECONDS,
    val showTotalTime: Boolean = false,
    val scrubPreviews: Boolean = true,
)

/** The Player page: a link to each part of the player's settings, then the reset for all of them. */
fun skippingPage(v: SettingsValues): SettingsPage = SettingsPage(
    SettingsPageId.Skipping,
    Strings.skippingTitle,
    listOf(
        SettingsSection(
            title = null,
            footer = null,
            items = listOf(
                LinkItem(SettingKey.SeekingPage, Strings.seekingTitle, target = SettingsPageId.Seeking, visible = v.hasProfile),
                LinkItem(SettingKey.AutoplayPage, Strings.autoplayGroup, target = SettingsPageId.Autoplay, visible = v.hasProfile),
                LinkItem(SettingKey.SpeedResumePage, Strings.speedAndResumeTitle, target = SettingsPageId.SpeedResume, visible = v.hasProfile),
                LinkItem(SettingKey.PictureControlsPage, Strings.pictureAndControlsTitle, target = SettingsPageId.PictureControls, visible = v.hasProfile),
                LinkItem(SettingKey.GesturesScreenPage, Strings.gesturesAndScreenTitle, target = SettingsPageId.GesturesScreen, visible = v.hasProfile),
                LinkItem(SettingKey.BufferingPage, Strings.bufferingGroup, target = SettingsPageId.Buffering, visible = v.hasProfile),
            ),
        ),
        SettingsSection(
            title = null,
            footer = Strings.resetPlayerFooter,
            items = listOf(ActionItem(SettingKey.ResetPlayer, Strings.resetPlayer, visible = v.hasProfile)),
        ),
    ),
)

/** The player's sub-pages, each one part of what the Player page links to. */
fun playerSubPages(v: SettingsValues): List<SettingsPage> = listOf(
    SettingsPage(SettingsPageId.Seeking, Strings.seekingTitle, listOf(skippingSection(v))),
    SettingsPage(SettingsPageId.Autoplay, Strings.autoplayGroup, listOf(autoplaySection(v))),
    SettingsPage(SettingsPageId.SpeedResume, Strings.speedAndResumeTitle, listOf(speedResumeSection(v))),
    SettingsPage(SettingsPageId.PictureControls, Strings.pictureAndControlsTitle, listOf(pictureSection(v), controlsSection(v))),
    SettingsPage(
        SettingsPageId.GesturesScreen,
        Strings.gesturesAndScreenTitle,
        listOf(
            SettingsSection(
                Strings.swipeGesturesGroup,
                Strings.swipeGesturesHelp,
                items = listOf(ToggleItem(SettingKey.SwipeGestures, Strings.swipeGestures, checked = v.swipeGestures, visible = v.hasProfile)),
            ),
            SettingsSection(
                Strings.screenGroup,
                Strings.dimWhenPausedHelp,
                items = listOf(
                    ChoiceItem(
                        SettingKey.DimWhenPaused,
                        Strings.dimWhenPaused,
                        value = v.dimWhenPausedMinutes,
                        options = ProfileSettings.DIM_WHEN_PAUSED_CHOICES.map { SettingOption(it, dimWhenPausedLabel(it)) },
                        visible = v.hasProfile,
                    ),
                ),
            ),
            SettingsSection(
                title = null,
                Strings.pictureInPictureHelp,
                items = listOf(ToggleItem(SettingKey.PictureInPicture, Strings.pictureInPicture, checked = v.pictureInPicture, visible = v.hasProfile)),
            ),
        ),
    ),
    SettingsPage(
        SettingsPageId.Buffering,
        Strings.bufferingGroup,
        listOf(
            SettingsSection(
                title = null,
                Strings.bufferAheadHelp,
                items = listOf(
                    ChoiceItem(
                        SettingKey.BufferAhead,
                        Strings.bufferAhead,
                        value = v.bufferAheadSeconds,
                        options = ProfileSettings.BUFFER_AHEAD_CHOICES.map { SettingOption(it, bufferLabel(it)) },
                        visible = v.hasProfile,
                    ),
                ),
            ),
        ),
    ),
)

/** One switch per speed the player can offer; 1x is always offered, so it is a row that says so. */
fun speedsPage(v: SettingsValues): SettingsPage {
    val offered: List<Int> = v.player.offeredSpeeds
    val rows: List<SettingItem> = ProfileSettings.SPEED_PERCENT_CHOICES.map { percent ->
        val label: String = Strings.speedValue(percent / PERCENT)

        if (percent == ProfileSettings.DEFAULT_SPEED_PERCENT) {
            InfoItem(SettingKey.SpeedOption, label, value = Strings.offeredSpeedAlways, visible = v.hasProfile)
        } else {
            ToggleItem(SettingKey.SpeedOption, label, checked = percent in offered, code = percent.toString(), visible = v.hasProfile)
        }
    }

    return SettingsPage(SettingsPageId.Speeds, Strings.offeredSpeedsTitle, listOf(SettingsSection(title = null, footer = Strings.offeredSpeedsFooter, items = rows)))
}

private fun skippingSection(v: SettingsValues): SettingsSection = SettingsSection(
    Strings.skippingGroup,
    Strings.skippingFooter,
    items = listOf(
        ChoiceItem(
            SettingKey.SkipBack,
            Strings.skipBack,
            value = v.skipBackSeconds,
            options = ProfileSettings.SKIP_BACK_CHOICES.map { SettingOption(it, Strings.skipSecondsShort(it)) },
            visible = v.hasProfile,
        ),
        ChoiceItem(
            SettingKey.SkipForward,
            Strings.skipForward,
            value = v.skipForwardSeconds,
            options = ProfileSettings.SKIP_FORWARD_CHOICES.map { SettingOption(it, Strings.skipSecondsShort(it)) },
            visible = v.hasProfile,
        ),
        ChoiceItem(
            SettingKey.SeekControls,
            Strings.seekControlsTitle,
            Strings.seekControlsHelp,
            value = v.player.seekControls,
            options = SeekControls.entries.map { SettingOption(it.code, Strings.seekControlsLabel(it)) },
            visible = v.hasProfile,
        ),
        ToggleItem(SettingKey.AutoSkip, Strings.autoSkipSegments, Strings.autoSkipHelp, checked = v.autoSkipSegments, visible = v.hasProfile),
    ),
)

// The countdown and its timing only matter while the next episode plays by itself.
private fun autoplaySection(v: SettingsValues): SettingsSection {
    val autoplay: Boolean = v.hasProfile && v.player.autoPlayNext

    return SettingsSection(
        Strings.autoplayGroup,
        footer = if (autoplay) Strings.upNextTimingHelp else null,
        items = listOf(
            ToggleItem(SettingKey.AutoPlayNext, Strings.autoplayNextTitle, Strings.autoplayNextHelp, checked = v.player.autoPlayNext, visible = v.hasProfile),
            ChoiceItem(
                SettingKey.UpNextCountdown,
                Strings.upNextCountdownTitle,
                value = v.player.upNextCountdownSeconds,
                options = ProfileSettings.UP_NEXT_COUNTDOWN_CHOICES.map { SettingOption(it, Strings.skipSecondsShort(it)) },
                visible = autoplay,
            ),
            ChoiceItem(
                SettingKey.UpNextTiming,
                Strings.upNextTimingTitle,
                value = v.player.upNextTiming,
                options = UpNextTiming.entries.map { SettingOption(it.code, Strings.upNextTimingLabel(it)) },
                visible = autoplay,
            ),
            ChoiceItem(
                SettingKey.BingeThreshold,
                Strings.stillWatchingAfterTitle,
                Strings.stillWatchingAfterHelp,
                value = v.bingeThreshold,
                options = listOf(SettingOption(0, Strings.stillWatchingOff)) + (2..5).map { SettingOption(it, Strings.stillWatchingAfter(it)) },
                visible = v.hasProfile,
            ),
        ),
    )
}

// The default speed offers only what the menu offers.
private fun speedResumeSection(v: SettingsValues): SettingsSection = SettingsSection(
    title = null,
    footer = null,
    items = listOf(
        ChoiceItem(
            SettingKey.DefaultSpeed,
            Strings.defaultSpeedTitle,
            value = v.player.defaultSpeedPercent.takeIf { it in v.player.offeredSpeeds } ?: ProfileSettings.DEFAULT_SPEED_PERCENT,
            options = v.player.offeredSpeeds.map { SettingOption(it, Strings.speedValue(it / PERCENT)) },
            visible = v.hasProfile,
        ),
        LinkItem(
            SettingKey.OfferedSpeeds,
            Strings.offeredSpeedsTitle,
            target = SettingsPageId.Speeds,
            value = Strings.offeredSpeedsSummary(v.player.offeredSpeeds.size),
            visible = v.hasProfile,
        ),
        ChoiceItem(
            SettingKey.ResumeRewind,
            Strings.resumeRewindTitle,
            value = v.player.resumeRewindSeconds,
            options = ProfileSettings.RESUME_REWIND_CHOICES.map { SettingOption(it, Strings.resumeRewindLabel(it)) },
            visible = v.hasProfile,
        ),
    ),
)

private fun pictureSection(v: SettingsValues): SettingsSection = SettingsSection(
    title = null,
    Strings.videoFitHelp,
    items = listOf(
        ChoiceItem(
            SettingKey.VideoFit,
            Strings.videoFitTitle,
            value = v.player.videoFit,
            options = VideoFit.entries.map { SettingOption(it.code, Strings.videoFitLabel(it)) },
            visible = v.hasProfile,
        ),
    ),
)

private fun controlsSection(v: SettingsValues): SettingsSection = SettingsSection(
    Strings.controlsGroup,
    Strings.scrubPreviewsHelp,
    items = listOf(
        ChoiceItem(
            SettingKey.ControlsHide,
            Strings.controlsHideTitle,
            value = v.player.controlsHideSeconds,
            options = ProfileSettings.CONTROLS_HIDE_CHOICES.map { SettingOption(it, Strings.skipSecondsShort(it)) },
            visible = v.hasProfile,
        ),
        ChoiceItem(
            SettingKey.TimeDisplay,
            Strings.timeDisplayTitle,
            value = if (v.player.showTotalTime) TIME_TOTAL else TIME_LEFT,
            options = listOf(SettingOption(TIME_LEFT, Strings.timeDisplayLabel(total = false)), SettingOption(TIME_TOTAL, Strings.timeDisplayLabel(total = true))),
            visible = v.hasProfile,
        ),
        ToggleItem(SettingKey.ScrubPreviews, Strings.scrubPreviewsTitle, checked = v.player.scrubPreviews, visible = v.hasProfile),
    ),
)

private fun dimWhenPausedLabel(minutes: Int): String = if (minutes == 0) Strings.dimWhenPausedNever else Strings.minutesShort(minutes)

// "Auto" for 0, else "20 s", as the mockup shows buffer lengths.
private fun bufferLabel(seconds: Int): String = if (seconds == 0) Strings.bufferAheadAuto else Strings.skipSecondsShort(seconds)

private const val PERCENT: Float = 100f

/** The "Time on the right" choice: the time left. */
internal const val TIME_LEFT: Int = 0

/** The "Time on the right" choice: the total length. */
internal const val TIME_TOTAL: Int = 1
