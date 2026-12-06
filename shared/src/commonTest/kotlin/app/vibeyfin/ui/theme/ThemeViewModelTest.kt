package app.vibeyfin.ui.theme

import app.vibeyfin.domain.DevicePreferences
import app.vibeyfin.domain.ThemeIds
import app.vibeyfin.testing.TestApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds

class ThemeViewModelTest {
    private val app: TestApp = TestApp()

    @AfterTest
    fun tearDown() = runTest {
        Dispatchers.resetMain()
        app.close()
    }

    @Test
    fun `the theme is the default while nobody is signed in and for a profile that never chose one`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val viewModel: ThemeViewModel = ThemeViewModel(app.profileSettings, app.preferences)

        assertEquals(ThemeIds.DEFAULT, viewModel.themeId.value)

        app.signedIn()

        assertEquals(ThemeIds.DEFAULT, viewModel.themeId.first())
    }

    @Test
    fun `a picked theme applies at once and is remembered for the next launch`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val viewModel: ThemeViewModel = ThemeViewModel(app.profileSettings, app.preferences)
        val subscription: Job = backgroundScope.launchCollecting(viewModel)

        app.signedIn()
        app.profileSettings.setThemeId("midnight")

        assertEquals("midnight", viewModel.themeId.first { it == "midnight" })
        assertEquals("midnight", app.preferences.launchThemeId.first { it == "midnight" })
        subscription.cancel()
    }

    @Test
    fun `the profile grid keeps the theme of the profile just left`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val viewModel: ThemeViewModel = ThemeViewModel(app.profileSettings, app.preferences)
        val subscription: Job = backgroundScope.launchCollecting(viewModel)

        app.signedIn()
        app.profileSettings.setThemeId("dusk")
        viewModel.themeId.first { it == "dusk" }
        app.connection.switchProfile()

        assertEquals("dusk", viewModel.themeId.value)
        subscription.cancel()
    }

    @Test
    fun `a theme still applies when it can't be remembered for the next launch`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val full: DevicePreferences = object : DevicePreferences by app.preferences {
            override suspend fun setLaunchThemeId(id: String): Unit = throw IllegalStateException("disk full")
        }
        val viewModel: ThemeViewModel = ThemeViewModel(app.profileSettings, full)
        val subscription: Job = backgroundScope.launchCollecting(viewModel)

        app.signedIn()
        app.profileSettings.setThemeId("midnight")

        assertEquals("midnight", viewModel.themeId.first { it == "midnight" })
        subscription.cancel()
    }

    @Test
    fun `the next launch opens in the last profile's theme before anyone signs in`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        app.preferences.setLaunchThemeId("forest")

        val viewModel: ThemeViewModel = ThemeViewModel(app.profileSettings, app.preferences)

        assertEquals("forest", viewModel.themeId.value)
    }

    @Test
    fun `a remembered theme that no longer exists opens in the default`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        app.preferences.setLaunchThemeId("retired-theme")

        val viewModel: ThemeViewModel = ThemeViewModel(app.profileSettings, app.preferences)

        assertEquals(ThemeIds.DEFAULT, viewModel.themeId.value)
    }

    @Test
    fun `storage that never answers opens in the default theme`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val stuck: DevicePreferences = object : DevicePreferences by app.preferences {
            override val launchThemeId: Flow<String?> = flow { awaitCancellation() }
        }

        val viewModel: ThemeViewModel = ThemeViewModel(app.profileSettings, stuck, startupReadTimeout = 10.milliseconds)

        assertEquals(ThemeIds.DEFAULT, viewModel.themeId.value)
    }

    private fun CoroutineScope.launchCollecting(viewModel: ThemeViewModel): Job = launch { viewModel.themeId.collect {} }
}
