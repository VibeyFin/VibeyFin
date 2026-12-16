package app.vibeyfin.ios

import app.vibeyfin.di.initKoin
import app.vibeyfin.i18n.StringLayers
import org.koin.mp.KoinPlatform

/** Called once from the SwiftUI app's `init`. Named without an `init` prefix, which Obj-C export rewrites. */
fun startKoinIos() {
    if (KoinPlatform.getKoinOrNull() == null) initKoin(StringLayers.mobileClient)
}
