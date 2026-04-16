package org.sergiomc.chess

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class VoteChessApp : Application() {
    override fun onCreate() {
        super.onCreate()
        UiText.init(this)
    }
}
