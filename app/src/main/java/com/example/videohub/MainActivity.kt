package com.example.videohub

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.browser.customtabs.CustomTabsIntent

/**
 * Minimal launcher: Brave owns YouTube rendering, Shields, cookies, and media playback.
 * No WebView, dashboard, browser UI, or background service is used in VideoHub.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            openInBrave()
        }
        finish()
    }

    private fun openInBrave() {
        val bravePackages = listOf(
            "com.brave.browser",
            "com.brave.browser_beta",
            "com.brave.browser_nightly"
        )

        val installedBrave = bravePackages.firstOrNull { packageName ->
            runCatching {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }.isSuccess
        }

        if (installedBrave == null) {
            openBraveStoreListing()
            return
        }

        try {
            if (USE_CUSTOM_TAB) {
                val customTab = CustomTabsIntent.Builder()
                    .setShowTitle(false)
                    .setUrlBarHidingEnabled(true)
                    .setShareState(CustomTabsIntent.SHARE_STATE_OFF)
                    .setInstantAppsEnabled(false)
                    .build()

                // The package must be set on the inner Intent, not CustomTabsIntent.
                customTab.intent.setPackage(installedBrave)
                customTab.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                customTab.launchUrl(this, Uri.parse(YOUTUBE_URL))
            } else {
                // A plain ACTION_VIEW intent can be more reliable for background play,
                // but it generally exposes more of Brave's browser chrome.
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(YOUTUBE_URL)).apply {
                    setPackage(installedBrave)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            }
        } catch (_: ActivityNotFoundException) {
            showLaunchError()
        } catch (_: Exception) {
            showLaunchError()
        }
    }

    private fun openBraveStoreListing() {
        try {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=com.brave.browser")
                )
            )
            return
        } catch (_: ActivityNotFoundException) {
            // Fall back to the HTTPS Play Store listing.
        } catch (_: Exception) {
            // Fall back to the HTTPS Play Store listing.
        }

        try {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=com.brave.browser")
                )
            )
        } catch (_: ActivityNotFoundException) {
            showLaunchError()
        } catch (_: Exception) {
            showLaunchError()
        }
    }

    private fun showLaunchError() {
        Toast.makeText(
            this,
            "Could not open YouTube in Brave",
            Toast.LENGTH_SHORT
        ).show()
    }

    companion object {
        const val USE_CUSTOM_TAB = true
        private const val YOUTUBE_URL = "https://m.youtube.com/"
    }
}
