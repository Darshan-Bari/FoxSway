package com.example.foxsway.engine

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsService
import androidx.core.net.toUri
import com.example.foxsway.model.BrowserDestination

internal data class AccountBrowser(val packageName: String, val label: String)

// Require a general HTTPS handler with a Custom Tabs service. Exclude site-specific deep links.
@Suppress("DEPRECATION")
internal fun Context.accountBrowsers(): List<AccountBrowser> {
    val probe = Intent(Intent.ACTION_VIEW, "https://www.example.com/".toUri())
        .addCategory(Intent.CATEGORY_BROWSABLE)
    val defaultBrowser = probe.resolveActivity(packageManager)?.packageName
    val flags = PackageManager.MATCH_DEFAULT_ONLY or PackageManager.GET_RESOLVED_FILTER
    val tabs = Intent(CustomTabsService.ACTION_CUSTOM_TABS_CONNECTION)
    val providers = packageManager.queryIntentServices(tabs, 0)
        .filter { it.serviceInfo.exported }.map { it.serviceInfo.packageName }.toSet()
    // Android can return only the default browser for an unqualified HTTPS query.
    return providers.mapNotNull { candidate ->
        val handler = packageManager.queryIntentActivities(probe.setPackage(candidate), flags)
            .firstOrNull { it.activityInfo.exported && it.filter?.countDataAuthorities() == 0 }
            ?: return@mapNotNull null
        val app = handler.activityInfo.applicationInfo
        AccountBrowser(candidate, app.loadLabel(packageManager).toString())
    }.sortedWith(compareBy({ it.packageName != defaultBrowser }, { it.packageName != "com.android.chrome" }, { it.label }))
}

internal fun accountTabIntent(destination: BrowserDestination, browser: AccountBrowser, signIn: Boolean): Intent? {
    val url = destination.accountUrl(signIn) ?: return null
    val colors = CustomTabColorSchemeParams.Builder()
        .setToolbarColor(0xff151518.toInt())
        .setNavigationBarColor(0xff101012.toInt())
        .build()
    val tab = CustomTabsIntent.Builder()
        .setDefaultColorSchemeParams(colors)
        .setColorScheme(CustomTabsIntent.COLOR_SCHEME_DARK)
        .setUrlBarHidingEnabled(!signIn)
        .build()
    return tab.intent.apply {
        setPackage(browser.packageName)
        addCategory(Intent.CATEGORY_BROWSABLE)
        data = url.toUri()
    }
}

/** A missing browser must never silently hand an account session to another app. */
internal fun Context.openAccountTab(destination: BrowserDestination, packageName: String, signIn: Boolean): Boolean {
    val browser = accountBrowsers().find { it.packageName == packageName } ?: return false
    val intent = accountTabIntent(destination, browser, signIn) ?: return false
    return try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
