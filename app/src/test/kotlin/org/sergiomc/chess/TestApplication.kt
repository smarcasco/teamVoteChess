package org.sergiomc.chess

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.sergiomc.chess.UiText

// Test Application used by Robolectric unit tests.
// It avoids running production initialization (DeviceTokenRegistrar / Ads)
// but sets up a minimal FirebaseApp and UiText so tests depending on them won't crash.
class TestApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        val options = FirebaseOptions.Builder()
            .setApplicationId("1:fake:android:fake")
            .setApiKey("fake-api-key")
            .setProjectId("fake-project")
            .build()
        // Initialize only if no FirebaseApp is present (tests may run multiple times in same JVM)
        if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseApp.initializeApp(this, options)
        }

        // Initialize UiText so i18n lookups don't fail in tests that use resources via assets
        UiText.init(this)
    }
}

