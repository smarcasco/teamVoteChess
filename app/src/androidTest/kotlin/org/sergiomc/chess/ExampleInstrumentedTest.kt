package org.sergiomc.chess

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        // Context of the app under test.
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        // ApplicationId is defined in the module config; accept either the old org.sergiomc.chess
        // or the current application id prefix used in this project.
        val pkg = appContext.packageName
        assertTrue(pkg.startsWith("org.sergiomc."))
    }
}