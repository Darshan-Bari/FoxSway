# Building and testing FoxSway

[Back to FoxSway](../README.md) · [Player guide](player-guide.md) · [Results and open checks](../tasks.md)

Run the commands from the repository root. The examples use PowerShell. On macOS and Linux, replace `.\gradlew.bat` with `./gradlew`.

## Build

Clone the repository or open it in Android Studio.

```sh
git clone https://github.com/Darshan-Bari/FoxSway.git
cd FoxSway
```

Existing clones can switch to the new remote with `git remote set-url origin https://github.com/Darshan-Bari/FoxSway.git`.

The signed [FoxSway v2.0 ARM64 APK](https://github.com/Darshan-Bari/FoxSway/releases/tag/v2.0) measures **96.78 MB**. Plan for roughly 280 MB for the APK and extracted libraries, plus Android compilation, the Firefox profile and cache. See the [size measurements](../tasks.md#build-measurements).

Use JDK 21 for the Gradle daemon, Android SDK Platform 37.2 and SDK Build Tools. The first build downloads GeckoView from Mozilla Maven. The app targets API 35 and runs on Android 8.0 (API 26) or newer. Java and Kotlin bytecode target JVM 17. Use the checked-in Gradle wrapper.

From the repository root on Windows, adjust these paths if your installation differs.

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :app:assembleDebug
```

Find the APKs in `app/build/outputs/apk/debug/`. Install only the matching CPU build, usually `app-arm64-v8a-debug.apk` for a recent phone or `app-x86_64-debug.apk` for an emulator. The 32-bit ARM build is `armeabi-v7a`.

Run `.\gradlew.bat :app:checkArm64Size` to build minified, resource-shrunk release APKs and check the ARM64 APK against the 120,000,000-byte budget. The release APKs are unsigned until you configure release signing. Keep signing credentials outside the repository. The size check measures the APK file only. Android extracts compressed native libraries during APK installation. Installed storage also includes compiled code, the optional add-on, profile and cache. Use `:app:bundleRelease` to produce an Android App Bundle.

## Official release downloads

The [latest GitHub release](https://github.com/Darshan-Bari/FoxSway/releases/latest) provides three APKs. Choose one for your CPU. Each release uses the same file names so the README download button stays current. The signed APKs and checksums are release assets, outside Git history.

- `FoxSway-arm64-v8a.apk` for modern ARM phones
- `FoxSway-armeabi-v7a.apk` for 32-bit ARM
- `FoxSway-x86_64.apk` for x86-64 emulators

To check a download, compare its SHA-256 digest with the matching entry in `SHA256SUMS.txt` from the **same release**. With Android SDK Build Tools on your path, verify its signing certificate too.

```powershell
Get-FileHash .\FoxSway-arm64-v8a.apk -Algorithm SHA256
apksigner verify --verbose --print-certs .\FoxSway-arm64-v8a.apk
```

The official Android signing certificate has this SHA-256 fingerprint.

```text
9ae8f39ef2da81de236c50d18c663ded6c4d269ff8eb5a605d9fb7dc5021561f
```

Release builds use a dedicated signing key. Android requires a one-time uninstall of earlier debug-signed test builds. Uninstalling removes local app data. Future official updates should use the same key and a higher Android version code. Never commit keystores, passwords or local signing configuration.

## Verification

### Unit tests, lint and playback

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

The test uses a fresh profile, requests the official extension through the Settings UI, checks its reported state after activity recreation, and compares a local control script and a local ad fixture with filtering enabled and disabled. A loopback server checks that blocked requests never reach it. The ad fixture path matches the EasyList rule `/ads/cbr.js$script` bundled with the tested version. No real ad network or media is needed for this check. The test removes its extension afterward. See [tasks.md](../tasks.md) for measured results and remaining device checks.

To compare the two live homepages before and after installing uBlock Origin, use a fresh managed emulator with internet access.

```powershell
.\gradlew.bat "-PsiteProbe=true" "-Pandroid.testInstrumentationRunnerArguments.siteProbe=true" "-Pandroid.testInstrumentationRunnerArguments.class=com.example.foxsway.LiveSiteTest#compareSignedOutPages" :app:pixel2Api35DebugAndroidTest
```

The first flag includes an observer in that debug build only. The observer has no blocking permission. The second flag enables the test. It requests two deliberately missing images per page, checks for response headers on the ordinary image and compares the EasyList-matching image before and after installation. The log reports aggregate request counts separately for each site. Only the control and test requests determine the result. Advertising-domain totals can vary between visits. This test checks request filtering on the homepages without loading a track or video. It cannot establish in-stream ad coverage.

## GitHub Pages and Obtainium

The [public site](https://darshan-bari.github.io/FoxSway/) is separate from the Android APK. To preview it from the repository root, use Node.js 22 or later and an authenticated GitHub CLI.

```sh
node website/build.mjs
python -m http.server 8080 --bind 127.0.0.1 --directory build/pages
```

Open [the local preview](http://127.0.0.1:8080/). The builder reads the latest stable GitHub release for download sizes and stages the five original screenshots from `images/`. Keep the three APK file names and `SHA256SUMS.txt` stable. Upload the complete set before publishing a release. If the files arrive later, rerun the [website workflow](https://github.com/Darshan-Bari/FoxSway/actions/workflows/pages.yml).

The [Obtainium setup link](https://darshan-bari.github.io/FoxSway/#obtainium) opens the same dialog as the desktop QR code. The button uses [Obtainium’s Add link](https://wiki.obtainium.imranr.dev/deep_links/) with the repository URL so it can discover future releases. Keep the application ID and signing key stable for in-place updates. If the site address or repository changes, update both the QR code and the links.
