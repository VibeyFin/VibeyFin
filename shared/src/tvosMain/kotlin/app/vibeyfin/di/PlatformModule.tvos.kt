package app.vibeyfin.di

import app.vibeyfin.domain.DownloadFiles
import app.vibeyfin.domain.DownloadScheduler
import app.vibeyfin.domain.NoDownloadFiles
import app.vibeyfin.domain.NoDownloadScheduler
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

actual fun platformModule(): Module = module {
    includes(applePlatformModule(cachesDirectory()))

    // Apple TV has no downloads.
    single<DownloadFiles> { NoDownloadFiles }
    single<DownloadScheduler> { NoDownloadScheduler }
}

// tvOS gives an app no persistent folder: Caches can be emptied while the app is not running, and it then starts at Add server.
@OptIn(ExperimentalForeignApi::class)
private fun cachesDirectory(): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = NSCachesDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return checkNotNull(url?.path) { "Caches directory is unavailable." }
}
