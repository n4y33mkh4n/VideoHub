package com.example.videohub

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast

/**
 * VideoHub is a lightweight launcher for YouTube in the user's installed Brave browser.
 *
 * Brave owns the browser tab, cookies, media session, background-playback setting,
 * and all YouTube page rendering. This app intentionally has no embedded WebView.
 */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            openYouTubeInBrave()
        }
        finish()
    }

    private fun openYouTubeInBrave() {
        val bravePackages = listOf(
            "com.brave.browser",
            "com.brave.browser_beta",
            "com.brave.browser_nightly"
        )

        val installedBrave = bravePackages.firstOrNull { packageName ->
            runCatching { packageManager.getPackageInfo(packageName, 0) }.isSuccess
        }

        if (installedBrave == null) {
            Toast.makeText(
                this,
                "Brave Browser is not installed. Install Brave, then open VideoHub again.",
                Toast.LENGTH_LONG
            ).show()
            runCatching {
                startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=com.brave.browser")
                    )
                )
            }
            return
        }

        val youtubeIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(YOUTUBE_URL)
        ).apply {
            setPackage(installedBrave)
            addCategory(Intent.CATEGORY_BROWSABLE)
        }

        try {
            startActivity(youtubeIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                this,
                "Could not open YouTube in Brave. Update or reinstall Brave and try again.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    companion object {
        private const val YOUTUBE_URL = "https://m.youtube.com/"
    }
}
