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
        assertNull(app.profileSettings.defaultSpeedPercent.first())
        app.signedIn()
        val settings: ProfileSettings = app.profileSettings

        assertEquals(100, settings.defaultSpeedPercent.first())
        assertEquals(listOf(50, 75, 100, 125, 150, 200), ProfileSettings.offeredSpeeds(settings.offeredSpeeds.first()!!))
        assertEquals(ProfileSettings.SEEK_BUTTONS_AND_DOUBLE_TAP, settings.seekControls.first())
        assertEquals(true, settings.autoPlayNext.first())
        assertEquals(10, settings.upNextCountdownSeconds.first())
        assertEquals(ProfileSettings.UP_NEXT_AT_CREDITS, settings.upNextTiming.first())
        assertEquals(5, settings.resumeRewindSeconds.first())
        assertEquals(3, settings.controlsHideSeconds.first())
        assertEquals(false, settings.showTotalTime.first())
        assertEquals(ProfileSettings.VIDEO_FIT, settings.videoFit.first())
        assertEquals(true, settings.scrubPreviews.first())
        assertEquals(100, settings.subtitleOpacity.first())
        assertEquals(false, settings.subtitleBold.first())
        assertEquals(ProfileSettings.SUBTITLE_AT_BOTTOM, settings.subtitlePosition.first())
    }

    @Test
    fun `a choice off its list is ignored`() = runTest {
        app.signedIn()
        val settings: ProfileSettings = app.profileSettings

        settings.setDefaultSpeedPercent(300)
        settings.setSeekControls(9)
        settings.setUpNextCountdownSeconds(7)
        settings.setResumeRewindSeconds(3)
        settings.setControlsHideSeconds(60)
        settings.setVideoFit(5)
        settings.setSubtitleOpacity(10)
        settings.setSubtitlePosition(4)
        settings.setSubtitleTextColor(9)

        assertEquals(100, settings.defaultSpeedPercent.first())
        assertEquals(ProfileSettings.SEEK_BUTTONS_AND_DOUBLE_TAP, settings.seekControls.first())
        assertEquals(10, settings.upNextCountdownSeconds.first())
        assertEquals(5, settings.resumeRewindSeconds.first())
        assertEquals(3, settings.controlsHideSeconds.first())
        assertEquals(ProfileSettings.VIDEO_FIT, settings.videoFit.first())
        assertEquals(100, settings.subtitleOpacity.first())
        assertEquals(ProfileSettings.SUBTITLE_AT_BOTTOM, settings.subtitlePosition.first())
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

        app.profileSettings.setOfferedSpeeds("200,50")
        assertEquals(ProfileSettings.DEFAULT_OFFERED_SPEEDS, app.profileSettings.offeredSpeeds.first())

        app.profileSettings.setOfferedSpeeds("50,100,200")
        assertEquals("50,100,200", app.profileSettings.offeredSpeeds.first())
    }

    @Test
    fun `resetting the subtitle style also resets opacity and bold and position`() = runTest {
        app.signedIn()
        val settings: ProfileSettings = app.profileSettings
        settings.setSubtitleOpacity(50)
        settings.setSubtitleBold(true)
        settings.setSubtitlePosition(ProfileSettings.SUBTITLE_HIGH)
        settings.setSubtitleBackground(ProfileSettings.SUBTITLE_BACKGROUND_OUTLINE)

        settings.resetSubtitleStyle()

        assertEquals(100, settings.subtitleOpacity.first())
        assertFalse(settings.subtitleBold.first()!!)
        assertEquals(ProfileSettings.SUBTITLE_AT_BOTTOM, settings.subtitlePosition.first())
        assertEquals(ProfileSettings.DEFAULT_SUBTITLE_BACKGROUND, settings.subtitleBackground.first())
    }

    @Test
    fun `turning autoplay off and picking choices is stored for the profile`() = runTest {
        app.signedIn()
        val settings: ProfileSettings = app.profileSettings

        settings.setAutoPlayNext(false)
        settings.setUpNextTiming(ProfileSettings.UP_NEXT_AT_END)
        settings.setShowTotalTime(true)
        settings.setScrubPreviews(false)

        assertFalse(settings.autoPlayNext.first()!!)
        assertEquals(ProfileSettings.UP_NEXT_AT_END, settings.upNextTiming.first())
        assertTrue(settings.showTotalTime.first()!!)
        assertFalse(settings.scrubPreviews.first()!!)
    }
}
