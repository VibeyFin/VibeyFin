package app.vibeyfin.domain

import app.vibeyfin.testing.TestApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayerSettingsTest {
    private val app: TestApp = TestApp()

    @AfterTest
    fun tearDown() = runTest { app.close() }

    @Test
    fun `a new profile plays as the player always has`() = runTest {
        assertNull(app.profileSettings.observe(ProfileSettingDefinitions.DefaultSpeedPercent).first())
        app.signedIn()
        val settings: ProfileSettings = app.profileSettings

        assertEquals(100, settings.observe(ProfileSettingDefinitions.DefaultSpeedPercent).first())
        assertEquals(listOf(50, 75, 100, 125, 150, 200), ProfileSettings.offeredSpeeds(settings.observe(ProfileSettingDefinitions.OfferedSpeeds).first()!!))
        assertEquals(SeekControls.ButtonsAndDoubleTap, settings.seekControls.first())
        assertEquals(true, settings.observe(ProfileSettingDefinitions.AutoPlayNext).first())
        assertEquals(10, settings.observe(ProfileSettingDefinitions.UpNextCountdownSeconds).first())
        assertEquals(UpNextTiming.AtCredits, settings.upNextTiming.first())
        assertEquals(5, settings.observe(ProfileSettingDefinitions.ResumeRewindSeconds).first())
        assertEquals(3, settings.observe(ProfileSettingDefinitions.ControlsHideSeconds).first())
        assertEquals(false, settings.observe(ProfileSettingDefinitions.ShowTotalTime).first())
        assertEquals(VideoFit.Fit, settings.videoFit.first())
        assertEquals(true, settings.observe(ProfileSettingDefinitions.ScrubPreviews).first())
        assertEquals(100, settings.observe(ProfileSettingDefinitions.SubtitleOpacity).first())
        assertEquals(false, settings.observe(ProfileSettingDefinitions.SubtitleBold).first())
        assertEquals(SubtitlePosition.Bottom, settings.subtitlePosition.first())
    }

    @Test
    fun `a choice off its list is ignored`() = runTest {
        app.signedIn()
        val settings: ProfileSettings = app.profileSettings

        settings.set(ProfileSettingDefinitions.DefaultSpeedPercent, 300)
        settings.set(ProfileSettingDefinitions.SeekControls, 9)
        settings.set(ProfileSettingDefinitions.UpNextCountdownSeconds, 7)
        settings.set(ProfileSettingDefinitions.ResumeRewindSeconds, 3)
        settings.set(ProfileSettingDefinitions.ControlsHideSeconds, 60)
        settings.set(ProfileSettingDefinitions.VideoFit, 5)
        settings.set(ProfileSettingDefinitions.SubtitleOpacity, 10)
        settings.set(ProfileSettingDefinitions.SubtitlePosition, 4)
        settings.setSubtitleTextColor(9)

        assertEquals(100, settings.observe(ProfileSettingDefinitions.DefaultSpeedPercent).first())
        assertEquals(SeekControls.ButtonsAndDoubleTap, settings.seekControls.first())
        assertEquals(10, settings.observe(ProfileSettingDefinitions.UpNextCountdownSeconds).first())
        assertEquals(5, settings.observe(ProfileSettingDefinitions.ResumeRewindSeconds).first())
        assertEquals(3, settings.observe(ProfileSettingDefinitions.ControlsHideSeconds).first())
        assertEquals(VideoFit.Fit, settings.videoFit.first())
        assertEquals(100, settings.observe(ProfileSettingDefinitions.SubtitleOpacity).first())
        assertEquals(SubtitlePosition.Bottom, settings.subtitlePosition.first())
        assertEquals(ProfileSettings.DEFAULT_SUBTITLE_TEXT_COLOR, settings.subtitleTextColor.first())
    }

    @Test
    fun `the offered speeds always hold 1x and keep their order`() {
        assertEquals(listOf(50, 100, 200), ProfileSettings.offeredSpeeds("200,50"))
        assertEquals(listOf(100), ProfileSettings.offeredSpeeds("nonsense,999"))
        assertEquals("75,100,175", ProfileSettings.offeredSpeedsValue(listOf(175, 75)))
    }

    @Test
    fun `only a normalised speed list is stored`() = runTest {
        app.signedIn()

        app.profileSettings.set(ProfileSettingDefinitions.OfferedSpeeds, "200,50")
        assertEquals(ProfileSettings.DEFAULT_OFFERED_SPEEDS, app.profileSettings.observe(ProfileSettingDefinitions.OfferedSpeeds).first())

        app.profileSettings.set(ProfileSettingDefinitions.OfferedSpeeds, "50,100,200")
        assertEquals("50,100,200", app.profileSettings.observe(ProfileSettingDefinitions.OfferedSpeeds).first())
    }

    @Test
    fun `resetting the subtitle style also resets opacity and bold and position`() = runTest {
        app.signedIn()
        val settings: ProfileSettings = app.profileSettings
        settings.set(ProfileSettingDefinitions.SubtitleOpacity, 50)
        settings.set(ProfileSettingDefinitions.SubtitleBold, true)
        settings.set(ProfileSettingDefinitions.SubtitlePosition, SubtitlePosition.High.code)
        settings.setSubtitleBackground(ProfileSettings.SUBTITLE_BACKGROUND_OUTLINE)

        settings.resetSubtitleStyle()

        assertEquals(100, settings.observe(ProfileSettingDefinitions.SubtitleOpacity).first())
        assertFalse(settings.observe(ProfileSettingDefinitions.SubtitleBold).first()!!)
        assertEquals(SubtitlePosition.Bottom, settings.subtitlePosition.first())
        assertEquals(ProfileSettings.DEFAULT_SUBTITLE_BACKGROUND, settings.subtitleBackground.first())
    }

    @Test
    fun `turning autoplay off and picking choices is stored for the profile`() = runTest {
        app.signedIn()
        val settings: ProfileSettings = app.profileSettings

        settings.set(ProfileSettingDefinitions.AutoPlayNext, false)
        settings.set(ProfileSettingDefinitions.UpNextTiming, UpNextTiming.AtEnd.code)
        settings.set(ProfileSettingDefinitions.ShowTotalTime, true)
        settings.set(ProfileSettingDefinitions.ScrubPreviews, false)

        assertFalse(settings.observe(ProfileSettingDefinitions.AutoPlayNext).first()!!)
        assertEquals(UpNextTiming.AtEnd, settings.upNextTiming.first())
        assertTrue(settings.observe(ProfileSettingDefinitions.ShowTotalTime).first()!!)
        assertFalse(settings.observe(ProfileSettingDefinitions.ScrubPreviews).first()!!)
    }
}
