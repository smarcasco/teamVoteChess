package org.sergiomc.chess

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import org.sergiomc.chess.ads.AdManager

@HiltAndroidApp
class VoteChessApp : Application() {
    override fun onCreate() {
        super.onCreate()
        UiText.init(this)
        AdManager.initialize(this)
    }
}
