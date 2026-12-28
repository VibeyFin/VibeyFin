package app.vibeyfin.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room3.Room
import androidx.room3.RoomDatabase
import app.vibeyfin.data.db.VibeyFinDatabase
import app.vibeyfin.data.platform.DeviceInfo
import app.vibeyfin.data.platform.IosDeviceInfo
import app.vibeyfin.data.platform.IosNetworkMonitor
import app.vibeyfin.data.platform.IosPlaybackCapabilities
import app.vibeyfin.data.prefs.createDevicePreferencesDataStore
import app.vibeyfin.data.vault.KeychainTokenVault
import app.vibeyfin.data.vault.TokenVault
import app.vibeyfin.domain.LanDiscovery
import app.vibeyfin.domain.NetworkMonitor
import app.vibeyfin.domain.NoLanDiscovery
import app.vibeyfin.domain.NoProgressSyncScheduler
import app.vibeyfin.domain.PlaybackCapabilitiesSource
import app.vibeyfin.domain.ProgressSyncScheduler
import org.koin.core.module.Module
import org.koin.dsl.module

/** What iOS and tvOS bind alike. [databaseDirectory] holds the database and the device preferences. */
fun applePlatformModule(databaseDirectory: String): Module = module {
    single<RoomDatabase.Builder<VibeyFinDatabase>> {
        Room.databaseBuilder<VibeyFinDatabase>(name = "$databaseDirectory/vibeyfin.db")
    }
    single<DataStore<Preferences>> {
        createDevicePreferencesDataStore("$databaseDirectory/device.preferences_pb")
    }
    single<TokenVault> { KeychainTokenVault() }
    single<DeviceInfo> { IosDeviceInfo() }
    single<PlaybackCapabilitiesSource> { IosPlaybackCapabilities() }
    // Broadcasting needs a multicast entitlement Apple has to approve, so Apple apps add servers by address.
    single<LanDiscovery> { NoLanDiscovery }
    single<NetworkMonitor> { IosNetworkMonitor() }
    single<ProgressSyncScheduler> { NoProgressSyncScheduler }
}
