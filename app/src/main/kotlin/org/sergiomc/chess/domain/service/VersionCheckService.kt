package org.sergiomc.chess.domain.service

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import dagger.hilt.android.qualifiers.ApplicationContext
import org.sergiomc.chess.BuildConfig
import androidx.core.net.toUri

internal fun isAppVersionOutdated(currentVersion: String, minimumVersion: String): Boolean {
    return try {
        val current = parseSemanticVersion(currentVersion)
        val minimum = parseSemanticVersion(minimumVersion)

        when {
            current.major < minimum.major -> true
            current.major > minimum.major -> false
            current.minor < minimum.minor -> true
            current.minor > minimum.minor -> false
            else -> current.patch < minimum.patch
        }
    } catch (_: Exception) {
        false
    }
}

private fun parseSemanticVersion(version: String): VersionParts {
    val normalized = version.trim().removePrefix("v")
    val parts = normalized.split('.')

    fun parsePart(index: Int): Int {
        val raw = parts.getOrNull(index).orEmpty()
        val numericPrefix = raw.takeWhile { it.isDigit() }
        return numericPrefix.toIntOrNull() ?: 0
    }

    return VersionParts(
        major = parsePart(0),
        minor = parsePart(1),
        patch = parsePart(2)
    )
}

private data class VersionParts(val major: Int, val minor: Int, val patch: Int)

/**
 * Service to check if the current app version is up to date.
 * Fetches the minimum required version from Firebase and compares it with the current version.
 */
class VersionCheckService @Inject constructor(
    private val functions: FirebaseFunctions,
    @ApplicationContext
    private val context: Context
) {

    private companion object {
        const val TAG = "VersionCheckService"
        const val INTERNAL_TEST_PLAY_STORE_URL = "https://play.google.com/apps/internaltest/4701043832845544718"
    }

    /**
     * Represents the result of a version check
     */
    sealed class VersionCheckResult {
        data object UpToDate : VersionCheckResult()
        data class UpdateRequired(val minimumVersion: String) : VersionCheckResult()
        data class Error(val message: String) : VersionCheckResult()
    }

    /**
     * Checks if the current app version meets the minimum requirement
     */
    suspend fun checkVersion(): VersionCheckResult {
        return try {
            Log.d(TAG, "checkVersion(): start, currentVersion=${BuildConfig.VERSION_NAME}")
            val minimumResponse = functions.getHttpsCallable("getMinimumAppVersion").call().await()

            @Suppress("UNCHECKED_CAST")
            val data = minimumResponse.getData() as? Map<String, Any>
            val minimumVersion = data?.get("minimumVersion") as? String
                ?: return VersionCheckResult.Error("Could not parse minimum version")

            Log.d(TAG, "checkVersion(): minimumVersion from backend=$minimumVersion")

            return if (isVersionOutdated(minimumVersion)) {
                Log.w(
                    TAG,
                    "checkVersion(): update required, current=${BuildConfig.VERSION_NAME}, minimum=$minimumVersion"
                )
                VersionCheckResult.UpdateRequired(minimumVersion)
            } else {
                Log.d(
                    TAG,
                    "checkVersion(): up to date, current=${BuildConfig.VERSION_NAME}, minimum=$minimumVersion"
                )
                VersionCheckResult.UpToDate
            }
        } catch (e: Exception) {
            Log.e(TAG, "checkVersion(): error", e)
            VersionCheckResult.Error(e.message ?: "Unknown error checking version")
        }
    }

    fun getCurrentVersion(): String = BuildConfig.VERSION_NAME

    /**
     * Compares two version strings in format "major.minor.patch"
     * Returns true if current version is less than minimum version
     */
    private fun isVersionOutdated(minimumVersion: String): Boolean {
        return isAppVersionOutdated(
            currentVersion = BuildConfig.VERSION_NAME,
            minimumVersion = minimumVersion
        )
    }

    /**
     * Opens the Play Store to update the app
     */
    fun openPlayStore() {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = INTERNAL_TEST_PLAY_STORE_URL.toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            Log.d(TAG, "openPlayStore(): opening internal test URL=$INTERNAL_TEST_PLAY_STORE_URL")
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "openPlayStore(): failed to open internal test URL", e)
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    data = "market://details?id=${context.packageName}".toUri()
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                Log.d(TAG, "openPlayStore(): falling back to market details for package=${context.packageName}")
                context.startActivity(intent)
            } catch (fallbackError: Exception) {
                Log.e(TAG, "openPlayStore(): fallback market link also failed", fallbackError)
            }
        }
    }

}


