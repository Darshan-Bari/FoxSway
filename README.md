<h1 align="center"><img src="branding/foxsway/foxsway-lockup.png" alt="FoxSway" width="520"></h1>

<p align="center">
  <strong>Fullscreen YouTube and YouTube Music on Android with optional uBlock Origin.</strong><br>
  <a href="#set-up-foxsway">Get started</a> · <a href="#use-your-accounts">Accounts</a> · <a href="#background-playback">Background playback</a> · <a href="#build">Build</a> · <a href="tasks.md">Test results</a> · <a href="branding/foxsway/">Artwork</a>
</p>

FoxSway opens the original YouTube and YouTube Music mobile sites in its own GeckoView player. No separate Firefox installation is required. When the site allows background playback, you can switch apps or lock your screen and use Android’s media controls. You can also share a YouTube link directly to FoxSway.

The Android app uses Kotlin and Jetpack Compose. The two YouTube tabs share one GeckoView profile and request the site’s dark theme. During a slow launch, **Reload** and **Back to FoxSway** appear after 12 seconds if the launch indicator is still visible. Spotify uses a separate Android WebView, and Media3 plays audio files you choose from your device.

<p align="center">
  <img src="images/foxsway-home.png" width="245" alt="FoxSway Home with Accounts, YouTube, YouTube Music, Spotify and extension settings">
  <img src="images/foxsway-music-launch.png" width="245" alt="YouTube Music loading inside FoxSway">
  <img src="images/foxsway-launcher.png" width="245" alt="FoxSway icon in the Android 15 app drawer">
</p>

## Set up FoxSway

1. Open the **uBlock Origin** card on Home or open **Settings**. Choose **Get uBlock Origin**.
2. Review the permissions for [uBlock Origin by Raymond Hill](https://addons.mozilla.org/firefox/addon/ublock-origin/). Choose **Allow and install** to install it in the FoxSway profile. Cancelling leaves both websites usable without the add-on.
3. Wait for **Enabled** and a version number, then tap **YouTube** or **YouTube Music**. The first page may take longer to open while uBlock Origin prepares its filters. Refresh any previously open page after changing the extension. Settings also provides an update check, a switch and removal.
4. **Tap with two fingers** anywhere on a service to reveal **Home**, **Refresh**, **Accounts** and **Open in browser**. Exit fullscreen video first. The controls also have an accessibility action and respond to the hardware Menu key. The two sites keep separate tabs in the same profile while FoxSway is running. Inactive pages may be discarded under memory pressure. Press and hold the Android launcher icon for direct shortcuts.

Use Android’s **Share** menu with a public YouTube or YouTube Music watch, playlist, live, Shorts, channel or supported artist link. FoxSway keeps the content identifier and drops tracking parameters, fragments and timestamps. It rejects unsupported hosts, redirects and non-HTTPS input.

GeckoView downloads the extension from Mozilla Add-ons on request, verifies its signature and prompts for permissions. FoxSway checks the extension ID before approval. The extension controls its own filters. Enabling it does not guarantee a particular page or video will work. YouTube [describes its policy on ad blocking](https://support.google.com/youtube/answer/14129599). For sign-in, see [Use your accounts](#use-your-accounts).

## Use your accounts

### YouTube and YouTube Music in FoxSway

[Preview the Accounts chooser](images/foxsway-accounts.png)

1. Enable **uBlock Origin** on Home if you want filtering. Tap **Accounts** and choose **YouTube** or **Music**. You can also start from the service menu or the site’s own sign-in link.
2. Select **In FoxSway** and tap **Sign in**. FoxSway opens the site's fixed sign-in address in a temporary window with the same GeckoView profile as the player. Check for **accounts.google.com** in the header before entering any Google credentials. The **×** closes the window without changing your launch preferences.
3. When the site returns to YouTube, FoxSway opens the chosen player and sets both YouTube sites to open in FoxSway. Check the website’s profile menu to confirm your account. A redirect alone cannot establish that you signed in. If you previously saved a different browser, selecting **In FoxSway** and returning replaces that choice for both sites.
4. To remove the local session, go to **Settings → Player storage → Clear YouTube sign-in** and confirm. This deletes cookies in the built-in GeckoView profile. Spotify, separate browser tabs and uBlock Origin settings stay separate. Clearing the browser cache alone keeps cookies.

[Google may reject sign-in in an embedded browser](https://support.google.com/accounts/answer/7675428?hl=en). This option uses the YouTube website's own sign-in pages. FoxSway does not request Google OAuth access in GeckoView, collect credentials or import cookies from another browser. The login window restricts top-level pages to approved YouTube and Google paths, displays the current hostname and blocks screenshots. The site and GeckoView manage the account session. Ad filtering and background playback remain subject to site behavior.

### Browser fallback and Spotify

Choose **Browser options** during sign-in or **Browser tab** in Accounts to use a trusted installed browser with [Android Custom Tabs](https://developer.android.com/develop/ui/views/layout/webapps/in-app-browsing-embedded-web). For Spotify, choose [**Continue with Google**](https://support.spotify.com/us/article/google-login-help/) on Spotify’s login page. Spotify uses the browser option only.

Leave **Always open** unchecked for a single visit. Checking it saves the browser when the tab opens, even if you cancel. Cards marked **Account tab**, favorites, recents, shortcuts and supported shared links follow the saved choice. Restore defaults in Accounts to undo it. Browser sign-in stays in that browser, which controls playback and filtering there. FoxSway’s own uBlock Origin cannot filter a separate browser tab.

## Background playback

Open **YouTube Music** or **YouTube** inside FoxSway and start playback. Swipe to Android Home, switch apps or lock the screen. FoxSway keeps the current Gecko media session and provides Android media controls while the page plays. Tap the notification to return. Pause and resume work through the system media session. Seek and skip depend on what the page supports. Paused controls expire after two minutes.

Choosing **Home** in FoxSway’s two-finger menu or switching to another service pauses the old tab. Swiping FoxSway away from Recents stops the browser session. On compatible devices, leaving a playing fullscreen video requests picture-in-picture.

The website can still pause its own player. Availability depends on the service, account and region. See [YouTube Music’s background playback requirements](https://support.google.com/youtubemusic/answer/9266556?hl=en). FoxSway cannot grant Premium features.

## Play your audio

1. Open **Library → Add audio**. Select one or more audio files with Android’s document picker.
2. Tap a track to start playing. The queue follows the order in **Tracks**. The mini-player stays available on Home, Library and Settings.
3. Tap the mini-player to seek, replay the current track, skip tracks, add a favorite or stop playback. **Previous** restarts the current track after three seconds. Near the beginning, it goes to the previous track.
4. Use the Android media notification, lock screen or headset controls while the app is in the background.

The player saves the most recent local position while playing and when paused. After reopening the app, tap Play to continue an unfinished track from the last saved position. **Stop playback** clears the active queue and saved position. Removing a track from Library releases FoxSway’s access to the file and keeps the original intact.

### Favorites and history

Use the heart beside a track or **⋮ → Add to favorites** on a service card. Both appear under **Library → Favorites**. **Library → Recent** shows up to 20 distinct tracks and service destinations, newest first. **Clear history** leaves favorites and launch defaults intact. A service entry records that FoxSway opened the destination. FoxSway cannot see what you listened to there.

## Opening a service

| Action | What happens |
| --- | --- |
| Tap a card | Respect a saved choice. YouTube and YouTube Music initially use GeckoView. Spotify initially tries its app, a Custom Tab, then an HTTPS handler. |
| Tap ⋮ → **Set default** | When account tabs are off, save **App or browser**, **Browser** or **FoxSway** for that service. |
| Tap ⋮ → **Open in browser** | Use the browser route once. Android may ask you to choose a handler. |
| Tap ⋮ → **Browse in FoxSway** | Open the built-in player for one visit. Tap with two fingers to show controls. |
| Press Back while browsing | Exit fullscreen video, then go through page history, then return to the previous screen. |

Opening a service pauses the local player. Each website handles sign-in, streaming and subscriptions. The local Media3 queue only accepts audio files you have selected. The two GeckoView tabs share a separate Android foreground service for browser media.

During a cold launch, the service icon stays visible until the first page renders. If loading takes longer than 12 seconds, use **Reload** or **Back to FoxSway**.

The embedded view is limited to the selected service’s HTTPS pages. A restricted navigation, missing WebView, offline connection or page failure offers **Retry**, **Open in browser**, **Sign in with Google** and **Home**. Retry and browser handoff start at the service homepage, keeping redirects and login parameters out of the external intent.

## Privacy and filters

- FoxSway uses the system picker for persistent read access to the files you choose. It does not scan the device or request broad storage access. Track names, document identifiers, the resume position, history, favorites and launch choices stay in app-private storage and are excluded from Android backup and transfer.
- Local playback uses an [Android Media3 session service](https://developer.android.com/media/media3/session/background-playback) for the media notification and background audio. It handles audio focus and pauses when headphones disconnect. Device settings determine which controls appear on the lock screen.
- GeckoView uses a persistent profile distinct from Firefox and Android WebView. **Clear browser cache** clears its network and image caches while keeping cookies and add-on settings. Browser data can outlive tabs. The Mozilla profile is excluded from Android backup and transfer.
- Embedded browsing stays on the selected service’s approved HTTPS hosts. Recognized login links open the account chooser. Its sign-in window has a separate allowlist. Android permission and media capture requests are denied. It never imports passwords or cookies from other apps.

### Spotify WebView only

These legacy filters and counters have no effect on the GeckoView tabs or uBlock Origin.
- JavaScript and DOM storage are enabled for streaming sites. The embedded view denies web permission requests, third-party cookies, file and content access, and mixed HTTP content. Playback requires a user gesture.
- The [bundled host list](app/src/main/assets/adblock_hosts.txt) works without downloading lists. **Settings → Update filters** fetches [EasyList](https://easylist.to/easylist/easylist.txt), [EasyPrivacy](https://easylist.to/easylist/easyprivacy.txt) and [uBlock filters](https://github.com/uBlockOrigin/uAssets/blob/master/filters/filters.txt). Each project maintains its own list and licensing terms.
- FoxSway reads unconditional whole-domain rules such as `||ads.example^` and exceptions such as `@@||media.ads.example^`. It skips paths, modifiers, conditional sections, wildcards, cosmetic rules and scripts. Matching includes subdomains. An exception takes precedence over a block.
- Updates run off the main thread. Each list has an 8 MiB limit. A failed or unusable download leaves the previous copy active. Successful lists apply to subsequent embedded requests and reload from private storage at startup.
- Counters measure blocked WebView subresource requests, including analytics. They cannot measure ads removed or filter other apps, browser tabs or media served from the same host as the content.

## Build

Clone the repository or open it in Android Studio.

```sh
git clone https://github.com/Darshan-Bari/FoxSway.git
cd FoxSway
```

Existing clones can switch to the new remote with `git remote set-url origin https://github.com/Darshan-Bari/FoxSway.git`.

**Upgrading from an earlier build?** The Android application ID is now `com.example.foxsway`. Android installs it alongside the old package. Your settings, selected files and browser profile stay with the old app. In the new install, set up uBlock Origin again and reselect any local audio you want to use. Keep the old installation until you have checked the new one.

The ARM64 release APK is **97.05 MB**. Plan for roughly 280 MB for the APK and extracted libraries, plus Android compilation, the Firefox profile and cache. See the [size measurements](tasks.md#build-measurements).

Use JDK 21 for the Gradle daemon, Android SDK Platform 37.2 and SDK Build Tools. The first build downloads GeckoView from Mozilla Maven. The app targets API 35 and runs on Android 8.0 (API 26) or newer. Java and Kotlin bytecode target JVM 17. Use the checked-in Gradle wrapper.

From the repository root on Windows, adjust these paths if your installation differs.

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :app:assembleDebug
```

Find the APKs in `app/build/outputs/apk/debug/`. Install only the matching CPU build, usually `app-arm64-v8a-debug.apk` for a recent phone or `app-x86_64-debug.apk` for an emulator. The 32-bit ARM build is `armeabi-v7a`. On macOS or Linux use `./gradlew`.

Run `.\gradlew.bat :app:checkArm64Size` to build minified, resource-shrunk release APKs and check the ARM64 APK against the 120,000,000-byte budget. The release APKs are unsigned until you configure release signing. Keep signing credentials outside the repository. The size check measures the APK file only. Android extracts compressed native libraries during APK installation. Installed storage also includes compiled code, the optional add-on, profile and cache. For Play distribution use `:app:bundleRelease` so the store can optimize delivery per device.

## Verification

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:pixel2Api35DebugAndroidTest
```

The first command runs JVM tests and lint. Open `app/build/reports/tests/testDebugUnitTest/index.html` and `app/build/reports/lint-results-debug.html` for details.

The second command runs Android tests on a [Gradle-managed emulator](https://developer.android.com/studio/test/managed-devices). Install the Android Emulator and enable hardware virtualization first. The first run downloads the Android 15 AOSP system image (about 782 MB on x86-64) and creates a Pixel 2 snapshot. Later runs reuse it. Open `app/build/reports/androidTests/managedDevice/` for the report.

If the emulator stalls during graphics initialization, try the [Android managed-device software renderer](https://developer.android.com/studio/test/managed-devices) in a separate run.

```powershell
.\gradlew.bat "-Pandroid.testoptions.manageddevices.emulator.gpu=swiftshader_indirect" :app:pixel2Api35DebugAndroidTest
```

The emulator tests use a temporary silent WAV for the native player. The GeckoView tests use a local HTML page with a quiet 100 Hz test signal to exercise fullscreen, Back, Android Home and screen lock. They check that the page’s media clock advances with the screen off, responds to Android pause and resume, and stops when returning to FoxSway’s Home. The navigation tests visit the three public service homepages. They require no accounts. A page that offers a working recovery screen passes the navigation test. Check the `FoxSwayQA` log entries to distinguish page loads from recovery and to see the playback measurements.

To test an existing disposable emulator, use `.\gradlew.bat :app:connectedDebugAndroidTest` with only that emulator connected. The Android test runner can replace and remove the debug app and its data. The picker and live homepage tests skip physical devices.

To opt into the signed add-on integration test, run this on the managed emulator with network access.

```powershell
.\gradlew.bat "-Pandroid.testInstrumentationRunnerArguments.liveUbo=true" :app:pixel2Api35DebugAndroidTest
```

The test uses a fresh profile, requests the official extension through the Settings UI, checks its reported state after activity recreation, and compares a local control script and a local ad fixture with filtering enabled and disabled. A loopback server checks that blocked requests never reach it. The ad fixture path matches the EasyList rule `/ads/cbr.js$script` bundled with the tested version. No real ad network or media is needed for this check. The test removes its extension afterward. See [tasks.md](tasks.md) for measured results and remaining device checks.

To compare the two live homepages before and after installing uBlock Origin, use a fresh managed emulator with internet access.

```powershell
.\gradlew.bat "-PsiteProbe=true" "-Pandroid.testInstrumentationRunnerArguments.siteProbe=true" "-Pandroid.testInstrumentationRunnerArguments.class=com.example.foxsway.LiveSiteTest#compareSignedOutPages" :app:pixel2Api35DebugAndroidTest
```

The first flag includes an observer in that debug build only. The observer has no blocking permission. The second flag enables the test. It requests two deliberately missing images per page, checks for response headers on the ordinary image and compares the EasyList-matching image before and after installation. The log reports aggregate request counts separately for each site. Only the control and test requests determine the result. Advertising-domain totals can vary between visits. This test checks request filtering on the homepages without loading a track or video. It cannot establish in-stream ad coverage.
