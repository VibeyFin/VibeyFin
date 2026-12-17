package app.vibeyfin.ios

import app.vibeyfin.di.initKoin
import org.koin.mp.KoinPlatform

internal expect val deviceStringLayers: List<String>

/** Called once from the SwiftUI app's `init`. Named without an `init` prefix, which Obj-C export rewrites. */
fun startKoinIos() {
    if (KoinPlatform.getKoinOrNull() == null) initKoin(deviceStringLayers)
}
