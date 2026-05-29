package org.sergiomc.chess

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import org.sergiomc.chess.ads.AdManager
import org.sergiomc.chess.notifications.DeviceTokenRegistrar

@HiltAndroidApp
class VoteChessApp : Application() {
    override fun onCreate() {
        super.onCreate()
        UiText.init(this)
        AdManager.initialize(this)
        // Try to register FCM device token (no-op if user not signed in)
        DeviceTokenRegistrar.register(this)
    }
}
