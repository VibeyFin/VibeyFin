package app.vibeyfin.tv

import android.app.Application
import app.vibeyfin.di.initKoin
import app.vibeyfin.i18n.StringLayers
import org.koin.android.ext.koin.androidContext

class VibeyFinTvApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        initKoin(StringLayers.mobileClient) {
            androidContext(this@VibeyFinTvApplication)
        }
    }
}
