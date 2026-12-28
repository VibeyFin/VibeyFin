package app.vibeyfin.di

import app.vibeyfin.data.download.IosBackgroundTransfer
import app.vibeyfin.data.download.IosDownloadFiles
import app.vibeyfin.data.download.IosDownloadScheduler
import app.vibeyfin.data.download.IosPlayableVideo
import app.vibeyfin.domain.DownloadAlerts
import app.vibeyfin.domain.DownloadFiles
import app.vibeyfin.domain.DownloadRunner
import app.vibeyfin.domain.DownloadScheduler
import app.vibeyfin.domain.ExternalVideoTransfer
import app.vibeyfin.domain.PlayableVideo
import app.vibeyfin.ios.IosDownloadAlerts
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

actual fun platformModule(): Module = module {
    includes(applePlatformModule(appSupportDirectory()))

    // Downloads: the files in Documents, so they show in the Files app under "On My iPhone / VibeyFin" (out of backups), and videos
    // through a background URLSession.
    single { IosDownloadFiles("${documentsDirectory()}/Downloads") }
    single<DownloadFiles> { get<IosDownloadFiles>() }
    single { IosBackgroundTransfer(get(), get()) }
    single<ExternalVideoTransfer> { get<IosBackgroundTransfer>() }
    // A download is kept as the server sent it; an engine plays it, so a codec no engine lists is refused before it is fetched.
    single<PlayableVideo> { IosPlayableVideo(get()) }
    single<DownloadScheduler> { IosDownloadScheduler(get(ApplicationScope), get()) { get<DownloadRunner>() } }
    single { IosDownloadAlerts() }
    single<DownloadAlerts> { get<IosDownloadAlerts>() }
}

// Documents is what the Files app shows of the app (with `UIFileSharingEnabled`); only the downloads go there.
@OptIn(ExperimentalForeignApi::class)
private fun documentsDirectory(): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return checkNotNull(url?.path) { "Documents directory is unavailable." }
}

// Application Support is private to the app and, unlike Documents, not shown in the Files app.
@OptIn(ExperimentalForeignApi::class)
private fun appSupportDirectory(): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return checkNotNull(url?.path) { "Application Support directory is unavailable." }
}
