<h1 align="center"><img src="branding/foxsway/foxsway-lockup.png" alt="FoxSway" width="520"></h1>

<p align="center">
  <strong>Fullscreen YouTube and YouTube Music on Android with optional uBlock Origin.</strong><br>
  <a href="#set-up-foxsway">Get started</a> · <a href="#use-your-accounts">Accounts</a> · <a href="#background-playback">Background playback</a> · <a href="#build">Build</a> · <a href="tasks.md">Test results</a> · <a href="branding/foxsway/">Artwork</a>
</p>

FoxSway opens the original YouTube and YouTube Music mobile sites in its own GeckoView player. No separate Firefox installation is required. When the site allows background playback, you can switch apps or lock your screen and use Android’s media controls. You can also share a YouTube link directly to FoxSway.

The Android app uses Kotlin and Jetpack Compose. The two YouTube tabs share one GeckoView profile and request the site’s dark theme. During a slow launch, **Reload** and **Back to FoxSway** appear after 12 seconds if the launch indicator is still visible. Media3 plays audio files you choose from your device.

<p align="center">
  <img src="images/foxsway-home.png" width="245" alt="FoxSway Home with Accounts, YouTube, YouTube Music and extension settings">
  <img src="images/foxsway-music-launch.png" width="245" alt="YouTube Music loading inside FoxSway">
  <img src="images/foxsway-launcher.png" width="245" alt="FoxSway icon in the Android 15 app drawer">
</p>

## Set up FoxSway

1. Open the **uBlock Origin** card on Home or open **Settings**. Choose **Get uBlock Origin**.
2. Review the permissions for [uBlock Origin by Raymond Hill](https://addons.mozilla.org/firefox/addon/ublock-origin/). Choose **Allow and install** to install it in the FoxSway profile. Cancelling leaves both websites usable without the add-on.
3. Wait for **Enabled** and a version number, then tap **YouTube** or **YouTube Music**. The first page may take longer to open while uBlock Origin prepares its filters. Refresh any previously open page after changing the extension. Settings also provides an update check, a switch and removal.
4. **Tap with two fingers** anywhere on a service to reveal **Home**, **Refresh** and **Accounts**. Exit fullscreen video first. The controls also have an accessibility action and respond to the hardware Menu key. The two sites keep separate tabs in the same profile while FoxSway is running. Inactive pages may be discarded under memory pressure. Press and hold the Android launcher icon for direct shortcuts.

Use Android’s **Share** menu with a public YouTube or YouTube Music watch, playlist, live, Shorts, channel or supported artist link. FoxSway keeps the content identifier and drops tracking parameters, fragments and timestamps. It rejects unsupported hosts, redirects and non-HTTPS input.

GeckoView downloads the extension from Mozilla Add-ons on request, verifies its signature and prompts for permissions. FoxSway checks the extension ID before approval. The extension controls its own filters. Enabling it does not guarantee a particular page or video will work. YouTube [describes its policy on ad blocking](https://support.google.com/youtube/answer/14129599). For sign-in, see [Use your accounts](#use-your-accounts).

## YouTube video gestures

Start on the picture, away from buttons and the timeline. These controls apply to regular YouTube watch pages. The site still handles taps, the timeline, Shorts and YouTube Music.

| Gesture | Result |
| --- | --- |
| Drag left or right | Preview a time and lift to seek once. Slide upward during the drag for smaller adjustments. |
| Hold a playing video | Play at 2× until release, then return to the previous speed. |
| Swipe up on the video | Enter fullscreen. Swipe down at normal zoom to return. |
| Pinch in fullscreen | Zoom up to 4×, then drag to pan. Pinch back to fit. |
| Drag down on the inline player | Float the same video over the watch page. Scroll the recommendations underneath it. |
| Drag or pinch the floating player | Move it to a corner or change its size. Tap the picture to expand. Use the buttons to pause, resume or close. |

The floating player stays on the current watch page. Android Home uses the separate system picture-in-picture window. Available gestures depend on the website's layout and media type. Streams without a finite timeline skip seeking.

## Use your accounts

<img align="right" src="images/foxsway-accounts.png" width="210" alt="Sign in to YouTube or Music inside FoxSway">

1. Tap **Accounts** on Home. Choose **YouTube** or **Music** and tap **Sign in**. You can also start from a service’s three-dot menu or its own sign-in link.
2. FoxSway opens the service’s sign-in page in a protected window. Check that the header shows **accounts.google.com** before entering Google credentials. Complete any verification Google offers. The **×** closes the window and leaves the player available.
3. When YouTube returns to its home page, check your profile menu and Library on both sites. The two players and the temporary window use the same persistent GeckoView profile. A redirect alone does not confirm sign-in. Enable **uBlock Origin** from Home for filtering in that profile.
4. To remove sign-in cookies on this device, go to **Settings → Player storage → Clear YouTube sign-in** and confirm. The separate **Clear player cache** action keeps cookies. Both actions keep the extension and its settings.

[Google may decline sign-in in embedded browsers](https://support.google.com/accounts/answer/7675428?hl=en). If a step is unsupported, close the sign-in window to continue signed out. FoxSway has no external sign-in fallback. It uses the sites’ own login pages and does not request app OAuth access, collect credentials or import cookies. Sign-in stays on approved Google and YouTube HTTPS paths. The window displays the current hostname and blocks screenshots.

<br clear="right">

## Background playback

- **YouTube Music** — Start a track, then press Android Home or lock the screen. FoxSway keeps the playing page active for audio without opening a floating window. Use the lock screen or notification to pause and resume. Tap the notification to return. Seeking and skipping depend on the page. Paused controls expire after two minutes.
- **YouTube** — While a video plays, press Android Home to request picture-in-picture (PiP). This works from the regular player and fullscreen on supported devices. You can also tap with two fingers in the regular player and choose **Picture-in-picture**. Expand the floating video to return to the same page. If the window doesn't appear, check **Settings → Apps → Special app access → Picture-in-picture → FoxSway** and allow access.

Choosing **Home** in FoxSway’s two-finger menu or switching to another service pauses the old tab. Swiping FoxSway away from Recents stops the browser session.

The website can still pause its own player. Availability depends on the service, account and region. See [YouTube Music’s background playback requirements](https://support.google.com/youtubemusic/answer/9266556?hl=en). FoxSway cannot grant Premium features.

## Play your audio

1. Open **Library → Add audio**. Select one or more audio files with Android’s document picker.
2. Tap a track to start playing. The queue follows the order in **Tracks**. The mini-player stays available on Home, Library and Settings.
3. Tap the mini-player to seek, replay the current track, skip tracks, add a favorite or stop playback. **Previous** restarts the current track after three seconds. Near the beginning, it goes to the previous track.
4. Use the Android media notification, lock screen or headset controls while the app is in the background.

The player saves the most recent local position while playing and when paused. After reopening the app, tap Play to continue an unfinished track from the last saved position. **Stop playback** clears the active queue and saved position. Removing a track from Library releases FoxSway’s access to the file and keeps the original intact.

### Favorites and history

Use the heart beside a track or **⋮ → Add to favorites** on a service card. Both appear under **Library → Favorites**. **Library → Recent** shows up to 20 distinct tracks and service destinations, newest first. **Clear history** keeps favorites. A service entry records that FoxSway opened the destination. FoxSway cannot see what you listened to there.

## Opening a service

Tap a card, shortcut, favorite or recent item to open the service inside FoxSway. Public shared links also use the built-in player. Previous app and browser launch preferences are ignored. The three-dot menu offers sign-in and favorites.

Opening a service pauses local playback. YouTube and Music use separate pages with shared account cookies and an Android foreground service for active media. If a shared video or track fails to load, tap **Retry** to reopen the link or **Home** to return to FoxSway.

## Privacy and filters

- FoxSway uses the system picker for persistent read access to the files you choose. It does not scan the device or request broad storage access. Track names, document identifiers, the resume position, history, favorites and launch choices stay in app-private storage and are excluded from Android backup and transfer.
- Local playback uses an [Android Media3 session service](https://developer.android.com/media/media3/session/background-playback) for the media notification and background audio. It handles audio focus and pauses when headphones disconnect. Device settings determine which controls appear on the lock screen.
- GeckoView uses a persistent profile distinct from Firefox and Android WebView. **Clear player cache** clears its network and image caches while keeping cookies and add-on settings. Browser data can outlive tabs. The Mozilla profile is excluded from Android backup and transfer.
- Watch gestures run locally in the same bundled extension. Touch coordinates stay on the page. The controls add no network requests, permissions or analytics.
- A bundled YouTube video listener helps Android enter PiP when a silent clip has no media session. Its message contains only a playback flag and is handled locally by the YouTube player. It is separate from the optional uBlock Origin installation.
- Embedded browsing stays on the selected service’s approved HTTPS hosts. Recognized login links open the account chooser. Its sign-in window has a separate allowlist. Android permission and media capture requests are denied. It never imports passwords or cookies from other apps.

## Build

Clone the repository or open it in Android Studio.

```sh
git clone https://github.com/Darshan-Bari/FoxSway.git
cd FoxSway
```

Existing clones can switch to the new remote with `git remote set-url origin https://github.com/Darshan-Bari/FoxSway.git`.

**Upgrading from an earlier build?** The Android application ID is now `com.example.foxsway`. Android installs it alongside the old package. Your settings, selected files and browser profile stay with the old app. In the new install, set up uBlock Origin again and reselect any local audio you want to use. Keep the old installation until you have checked the new one.

The optimized ARM64 test APK measures **96.77 MB**. Plan for roughly 280 MB for the APK and extracted libraries, plus Android compilation, the Firefox profile and cache. See the [size measurements](tasks.md#build-measurements).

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

The emulator tests use a temporary silent WAV for the native player. The GeckoView tests use a local HTML page with a quiet 100 Hz test signal and a generated VP8 clip. They verify two distinct frames on the Android display after entering PiP from the regular player, fullscreen and the two-finger menu. They also exercise Back, Android Home and screen lock. They check that the page’s media clock advances with the screen off, responds to Android pause and resume, and stops when returning to FoxSway’s Home. The navigation tests visit both public service homepages. They require no accounts. A page that offers a working recovery screen passes the navigation test. Check the `FoxSwayQA` log entries to distinguish page loads from recovery and to see the playback measurements.

To test an existing disposable emulator, use `.\gradlew.bat :app:connectedDebugAndroidTest` with only that emulator connected. The Android test runner can replace and remove the debug app and its data. The picker and live homepage tests skip physical devices.

### Scrolling and player gestures

`WatchGesturesTest` runs the packaged CSS and JavaScript against a generated watch page on a disposable emulator. It uses real Android gestures, a looping VP8 clip and an instrumented timeline. It checks that each scrub writes to the timeline once. It also exercises docking, scrolling behind the player, resizing, fullscreen, zoom, pan and temporary speed changes. Test the public watch page separately when YouTube changes the layout.

On a disposable emulator with an empty FoxSway history, run the motion check separately from builds and other tests.

```powershell
.\gradlew.bat "-Pandroid.testInstrumentationRunnerArguments.playerMotion=true" "-Pandroid.testInstrumentationRunnerArguments.class=com.example.foxsway.PlayerMotionTest" :app:pixel2Api35DebugAndroidTest
```

`PlayerMotionTest` opens each player with a local scrolling feed, a moving canvas video and a simulated seek bar. Each round sends three swipes, a vertical player drag and a horizontal seek through Android. It checks that the page received the gestures, the video was playing and the app menu stayed closed. The test runs two rounds per player. The fixture never modifies a live site.

Look for `FoxSwayMotion` in the test logs. `p50ms` and `p95ms` measure the median and 95th percentile of page animation frame intervals during the gestures. Lower values mean fewer delays for page animation. These are sensitive to emulator load and exclude independent compositor frames. Verify perceived smoothness on a phone using the same feed and video, resolution, refresh rate, battery mode and extension settings across builds.

To compare Android touch handling within one app process, add `"-Pandroid.testInstrumentationRunnerArguments.playerMotionCompare=true"` to the command above. Each player runs four rounds on the same generated page. YouTube uses the normal path, the direct path twice, then the normal path. Music reverses that order. The test disables direct routing in control rounds by clearing the target after each touch begins.

`dispatchP50us` and `dispatchP95us` time the Android window’s synchronous processing of move events, in microseconds. They exclude input queueing and display latency. `directMoves` counts moves routed to the active GeckoView after it accepts a single-finger drag. Initial taps, adding a finger, lifting and cancellation still go through Android and Compose. The timing code runs only in instrumentation tests.

### Extension checks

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
