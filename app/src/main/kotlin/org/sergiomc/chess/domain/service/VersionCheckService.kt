package org.sergiomc.chess.domain.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import org.sergiomc.chess.BuildConfig

/**
 * Service to check if the current app version is up to date.
 * Fetches the minimum required version from Firebase and compares it with the current version.
 */
class VersionCheckService @Inject constructor(
    private val functions: FirebaseFunctions,
    private val context: Context
) {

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
            val currentVersion = BuildConfig.VERSION_NAME
            val minimumResponse = functions.getHttpsCallable("getMinimumAppVersion").call().await()

            @Suppress("UNCHECKED_CAST")
            val data = minimumResponse.data as? Map<String, Any>
            val minimumVersion = data?.get("minimumVersion") as? String
                ?: return VersionCheckResult.Error("Could not parse minimum version")

            return if (isVersionOutdated(currentVersion, minimumVersion)) {
                VersionCheckResult.UpdateRequired(minimumVersion)
            } else {
                VersionCheckResult.UpToDate
            }
        } catch (e: Exception) {
            VersionCheckResult.Error(e.message ?: "Unknown error checking version")
        }
    }

    /**
     * Compares two version strings in format "major.minor.patch"
     * Returns true if current version is less than minimum version
     */
    private fun isVersionOutdated(currentVersion: String, minimumVersion: String): Boolean {
        return try {
            val current = parseVersion(currentVersion)
            val minimum = parseVersion(minimumVersion)

            // Compare major.minor.patch
            when {
                current.major < minimum.major -> true
                current.major > minimum.major -> false
                current.minor < minimum.minor -> true
                current.minor > minimum.minor -> false
                else -> current.patch < minimum.patch
            }
        } catch (e: Exception) {
            // If parsing fails, assume update is needed to be safe
            false
        }
    }

    /**
     * Parses a version string "major.minor.patch" into three integers
     */
    private fun parseVersion(version: String): Version {
        val parts = version.trim().split(".")
        return Version(
            major = parts.getOrNull(0)?.toIntOrNull() ?: 0,
            minor = parts.getOrNull(1)?.toIntOrNull() ?: 0,
            patch = parts.getOrNull(2)?.toIntOrNull() ?: 0
        )
    }

    /**
     * Opens the Play Store to update the app
     */
    fun openPlayStore() {
        try {
            val packageName = context.packageName
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // If Play Store link fails, try opening with market:// scheme
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse("market://details?id=${context.packageName}")
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                // Silently fail - user will have to manually update
            }
        }
    }

    private data class Version(val major: Int, val minor: Int, val patch: Int)
}


