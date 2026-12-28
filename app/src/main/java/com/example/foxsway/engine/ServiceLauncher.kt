package com.example.foxsway.engine

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import com.example.foxsway.model.MusicService

internal enum class LaunchTarget { PROVIDER, CUSTOM_TAB, SYSTEM }

internal fun launchWithFallback(browserOnly: Boolean, tryLaunch: (LaunchTarget) -> Boolean): Boolean =
    (!browserOnly && tryLaunch(LaunchTarget.PROVIDER)) ||
        tryLaunch(LaunchTarget.CUSTOM_TAB) || tryLaunch(LaunchTarget.SYSTEM)

fun Context.openService(service: MusicService, browserOnly: Boolean = false): Boolean {
    val uri = Uri.parse(service.url)
    return launchWithFallback(browserOnly) { target ->
        try {
            when (target) {
                LaunchTarget.PROVIDER -> {
                    val launcher = packageManager.getLaunchIntentForPackage(service.appPackage)
                    startActivity(launcher ?: Intent(Intent.ACTION_VIEW, uri).setPackage(service.appPackage))
                }
                LaunchTarget.CUSTOM_TAB -> {
                    val browser = CustomTabsClient.getPackageName(this, null)
                        ?: return@launchWithFallback false
                    val tab = CustomTabsIntent.Builder().setShowTitle(true).build()
                    tab.intent.setPackage(browser)
                    tab.launchUrl(this, uri)
                }
                LaunchTarget.SYSTEM -> {
                    val intent = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
                    // Prefer a browser even if the provider claims HTTPS app links.
                    val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.example.com/"))
                        .addCategory(Intent.CATEGORY_BROWSABLE)
                    val handler = probe.resolveActivity(packageManager)
                    if (handler != null && handler.packageName != "android") {
                        intent.setPackage(handler.packageName)
                    }
                    startActivity(intent)
                }
            }
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
