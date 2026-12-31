# FoxSway implementation tasks

Goal — open the real YouTube and YouTube Music websites inside FoxSway with Mozilla GeckoView and optional, genuine uBlock Origin. Keep the existing local player available. No playlist redesign.

## 1. Set the size budget and add GeckoView

- [x] Record the previous universal debug APK size (17,820,344 bytes). Use this only as the pre-migration debug baseline.
- [x] Pin the stable GeckoView dependency from Mozilla. Confirm SDK requirements and supported ABIs.
- [x] Package a single ABI per APK, retain emulator support, enable release shrinking and enforce a 120 MB (120,000,000 bytes) ARM64 APK budget.
- [x] Measure APKs separately from the installed app directory. Keep track of profile and cache growth in device QA.

## 2. Make the websites the primary experience

- [x] Share one lazy GeckoRuntime. Keep separate sessions for YouTube and YouTube Music in one persistent profile.
- [x] Keep every launch in FoxSway. Ignore old external app and browser preferences.
- [x] Keep original website layouts. Support Back, fullscreen, reload, site switching, lifecycle cleanup and recovery from failed loads and renderer crashes.
- [x] Restrict player navigation to approved HTTPS pages. Open first-party sign-in in the protected FoxSway window.

## 3. Enable uBlock Origin

- [x] Offer user-approved installation of Mozilla's signed uBlock Origin extension. Check its identity and present permissions.
- [x] Report actual extension state, handle errors and provide update, enable and disable controls.
- [x] Remove legacy WebView domain filters. Keep uBlock Origin as the only site filter.

## 4. Integrate with Android

- [x] Connect the Compose UI, local audio player, shortcuts and player settings.
- [x] Add direct launch shortcuts, handle supported shared links and provide cache management.
- [x] Verify a browser media session, fullscreen, Android Back and pause on FoxSway’s own Home screen.
- [x] Reproduce an audio pause on document visibility change. Verify Android Home, direct screen lock, screen off after Home and pause and resume from Android.
- [x] Check real Android PiP entry, changing video frames and expansion to the original player from inline, fullscreen and manual entry.
- [x] Preserve the selected media session on Android Home and screen lock. Provide a foreground service, lock-screen controls, audio focus handling and pause on headphone disconnect.

### YouTube accounts in FoxSway

- [x] Use a temporary screenshot-protected window for the two YouTube sites’ own login pages. Show the current host, restrict navigation and share the player’s persistent GeckoView profile. Keep OAuth authorization outside the player.
- [x] Preserve the player on cancel, offer retry in the app and support confirmed cookie removal in Settings.
- [x] Check both empty Google prompts with the signed extension enabled and no Firefox installation.
- [ ] Complete a manual test account login if Google permits it, including any additional verification. Confirm the account on both websites after switching, restarting, background playback and cookie removal. Check a real ad opportunity separately.

### YouTube-only navigation

- [x] Remove the third streaming service, its debug activities, WebView, domain lists and artwork.
- [x] Remove Custom Tabs, browser discovery, external launchers and saved routing choices. Keep local files, favorites, recents and shared links.
- [x] Limit Accounts to YouTube and YouTube Music. Verify both sign-in windows run inside FoxSway and use the player’s non-private profile settings.

### Fullscreen service screens

- [x] Replace the wallpaper, clock and floating controls with a compact service list, illustrated header and native bottom navigation.
- [x] Offer Home, Refresh and Accounts via two-finger tap, accessibility action and hardware Menu key. Suppress controls during fullscreen video.
- [x] Show a service icon on first load, ignore the initial empty document, and reveal the page on first contentful paint or successful load. Offer Reload and Back to FoxSway after 12 seconds. Request the site’s dark theme in GeckoView.
- [x] Recognize sign-in links without forwarding arbitrary login parameters or closing the Music page.

### Scrolling, dragging and seeking

- [x] Use a dedicated GeckoView SurfaceView on both service screens and skip crossfades across the player boundary. Keep the protected account dialog separate.
- [x] Stop the two-finger menu detector at the first sign of scrolling, pinching or a long press. Leave the page in control of the gesture.
- [x] Send position-only changes to Android media controls at most five times per second during continuous seeking. Preserve the last sample and publish play, pause and metadata changes immediately.
- [x] Add a repeatable opt-in emulator test for feed scrolling, vertical player dragging and horizontal seeking in both routes.
- [x] Route established single-finger drags directly to the full-screen GeckoView. Preserve Android motion history and the original event coordinates. Reset on release, cancellation, additional fingers, focus loss and player removal.
- [x] Compare both touch paths on the same generated pages and record move dispatch times separately from page animation.
- [x] Request a higher refresh rate on the active player during direct drags on Android 15+. Restore the original request on every exit path.
- [x] Add one seek per scrub with fine adjustment, fullscreen swipes, temporary 2× speed, pinch zoom and pan to the YouTube watch player.
- [x] Keep the same video running in a movable, resizable in-page player with pause, close and expand controls. Reset on navigation and when Android takes over.
- [x] Exercise the bundled gesture code on a recorded VP8 clip. Verify two-finger resizing, feed scrolling, zoom and pan with Android input.

## 5. Verify and document

- [x] Run JVM tests, lint and debug builds. Update managed-device tests for GeckoView, session reuse and routing.
- [x] Verify a signed extension install in a disposable profile, activity recreation, controlled blocking, disable, re-enable and removal.
- [x] Build and measure release artifacts, then document installation, size, supported behavior and remaining checks.
- [x] Compare signed-out live YouTube and YouTube Music homepages with and without the signed extension. Report controlled filtering and ad-domain counts separately.
- [x] Verify the extension remains enabled after process restart and clearing Gecko caches on Android 15.
- [x] Check Android Home, screen off, pause, resume and direct lock on the Music route with generated audio and the extension installed.
- [x] Exercise inactive tab cleanup under memory pressure and simulate renderer crash and kill callbacks.
- [x] Confirm that Retry preserves a shared watch link after a failed load. Test an external Play request on a page that refuses it while hidden.
- [x] Cold-start both shortcut intents and check offline recovery in a regular debug build on the emulator.
- [x] Check live YouTube Music on the signed, optimized x86-64 emulator build. Verify audio frames after Android Home and direct lock, pause and resume while locked, and return to the same track.
- [x] Check the optimized ARM64 test APK's package name, ABI, signed size, ZIP alignment, signature schemes, signing certificate and packaged assets. Physical playback validation and production signing remain separate.
- [ ] Reproduce or rule out the native Gecko crash under sustained load on physical hardware. Capture a native backtrace if it recurs.

## 6. Release checks on a physical ARM64 phone

- [ ] Measure storage after installation, after enabling uBlock Origin and after 30 minutes of browsing. Clear the cache and confirm the add-on is still enabled.
- [ ] Cold-start both shortcuts, switch between YouTube and Music, then force-stop and reopen FoxSway. Confirm extension settings persist and no hidden tab plays audio.
- [ ] With media you have permission to play on each site, check Android Home, app switching, direct screen lock, track transitions and lock-screen controls. Record the phone model, Android version and whether the service permits background playback.
- [ ] Compare live feed scrolling, vertical player gestures and seek response on an ARM64 device at its normal refresh rate. Compare the same content with uBlock Origin enabled on both builds.
- [ ] Check seeking, fullscreen rotation, Back, picture-in-picture, headphone disconnect, audio interruptions and battery use.
- [ ] Check in-stream ad behavior on permitted media with a comparable control. A run without an ad opportunity is inconclusive.
- [ ] Verify the signed-in profile, subscriptions and personal library in both services. Check restart, switching accounts, offline retry and sign-out.
- [ ] Verify the signed, shrunk release on a device before publishing. Record a short demonstration with the controlled filtering check and measured size for the project portfolio.

## GitHub release v2.0

- [x] Generate the optimized ABI splits, sign all three with the dedicated release key, and verify the package, signing certificate, alignment and bundled gesture assets.
- [x] Check the signed x86-64 build on the disposable Android 15 emulator. YouTube and Music opened from the app. A public video played, entered the draggable miniplayer, expanded and continued in Android picture-in-picture.
- [x] Generate SHA-256 checksums and prepare a README download button with an alternate APK selector on the [release page](https://github.com/Darshan-Bari/FoxSway/releases/tag/v2.0).
- [ ] Recheck shared links on a new profile across regions. The test video redirected to a blocked host on first launch. Opening the YouTube homepage in FoxSway, reopening FoxSway and sharing the link again worked. The navigation allowlist remains unchanged.

| Release APK | Bytes |
| --- | ---: |
| `FoxSway-arm64-v8a.apk` | 96,779,822 |
| `FoxSway-armeabi-v7a.apk` | 93,814,350 |
| `FoxSway-x86_64.apk` | 101,989,886 |

All 23 JVM tests passed. Android lint reported 0 errors and 13 warnings. The ARM builds were verified as packages. The physical-device checks above remain open.

## Emulator results

### YouTube watch gestures on Android 15

On the 720 × 1280 x86-64 emulator, the opt-in `PlayerMotionTest` completed 40 gestures in eight rounds with no cancellations. The generated pages recorded a median animation interval of 17 ms per round. Seven rounds had a 33 ms p95 and one had a 17 ms p95. Of 4,242 samples, 19 exceeded 50 ms. These page callbacks exclude compositor work and do not measure the live YouTube site.

| Mean of per-round Android dispatch times | Normal median | Direct median | Normal p95 | Direct p95 |
| --- | ---: | ---: | ---: | ---: |
| YouTube | 4.07 ms | 2.96 ms | 11.31 ms | 9.27 ms |
| YouTube Music | 2.52 ms | 2.64 ms | 7.39 ms | 7.97 ms |

The direct route was faster on the YouTube fixture. Music showed mixed results across runs and slightly higher average dispatch times. The comparison uses both routes in the same debug build. It does not isolate the refresh hint or establish a speedup over the previous APK.

On the signed-out mobile site, the [NASA test clip](https://www.youtube.com/watch?v=1Pm4MbIwRDw) kept playing while dragged from the bottom-right to the top-left. The recommendations filled the vacated space and scrolled behind it. Tapping restored the picture. Dragging across the video, moving the site's seek bar, swiping into and out of fullscreen and pressing Android Home for system PiP worked. A first attempt left YouTube's 2× indicator active after a drag. Delivering the original movement and release to the site fixed that conflict.

The local `WatchGesturesTest` also checked fine seeking, one timeline write per drag, pinch resizing, zoom, pan and restoring the original speed. A long-press test failed during integration. After protecting the pending hold from Gecko's context menu, the rerun passed. The other seven Android checks passed across direct input, menus, fullscreen, PiP, screen lock and playback controls. Music advanced 5,094 ms after Home, 10,082 ms with the screen off and 5,088 ms on direct lock. These audio checks used the local test signal.

The tests used the disposable Android 15 emulator. Physical ARM64 frame pacing, thermal limits and the full range of live site layouts still require device testing.

The optimized ARM64 package measured 96,722,713 bytes unsigned and 96,771,632 bytes with the local test signature. The signed build grew by 4,249 bytes over the previous playback test build. Its v2 and v3 signatures, 16 KB alignment and bundled asset hashes passed verification. All 23 JVM tests passed. Debug lint reported 0 errors and 13 warnings.

### Live YouTube Music playback on Android 15

The optimized x86-64 APK played a [non-musical noise recording](https://music.youtube.com/watch?v=dc9LetByQxY) on the signed-out site in a disposable emulator. Before the fix, Android could pause the page while locked, but Play left it paused until FoxSway was visible. The updated build resumed from the same position while still locked. A separate Android Home test and a direct lock from the foreground both kept the player running.

Android's audio mixer reported the following increases in its 48 kHz frame counter for FoxSway. Each pair of readings was taken in the indicated state. These are short observations of delivered audio, independent of the media notification's estimated position.

| State | Additional frames | Audio delivered |
| --- | ---: | ---: |
| Android Home visible | 363,764 | 7.58 s |
| Screen off after Home | 364,480 | 7.59 s |
| Direct lock from player | 312,256 | 6.51 s |

With the screen off, Pause stopped the active audio output at 30.26 seconds. Play restarted it at 30.28 seconds. After direct lock, the player showed 0:57. This run used a clean profile without uBlock Origin. Account-specific playback, track changes and extended listening on a phone still need testing.

### Retry and lock-screen controls

All 23 JVM tests passed. Android lint reported zero errors and 13 warnings. The Android 15 regression run passed five tests on a disposable x86-64 emulator using software graphics. The retry test fails the initial shared Music link without contacting the site, taps Retry and verifies that both requests target the same allowed watch URL. The renderer test closes and reopens a lost session. The other three tests check background audio and moving video in PiP.

The audio fixture also ignores an external Play request while its document is hidden. FoxSway now activates only the selected page when Android sends Play. It never initiates playback just because the screen was locked. If the player does not start, FoxSway releases that temporary activation after eight seconds. In this run the playback clock advanced by 5,146 ms on Android Home, 10,186 ms with the screen off and 5,190 ms after locking directly from the player. The test checked that pause stopped the clock and Play restarted it with the screen off.

### Background audio and picture-in-picture on Android 15

The Music regression page pauses its generated audio whenever the document becomes hidden. With the previous app the page paused at 723 ms after pressing Android Home. With the fix, the page's own playback clock advanced by 5,186 ms after Home, 10,285 ms with the display off and 5,056 ms after locking directly from the player. Android pause and resume worked with the display off. Choosing Home inside FoxSway stopped playback.

The YouTube regression page generates a moving VP8 video and covers the inline player with an opaque button. The test checks that Android enters PiP, two different video frames appear on the device display and playback advances after returning to the same session. It passed from the regular player, fullscreen and the two-finger menu. An earlier implementation opened a blank floating window and failed the frame check.

In two signed-out checks on YouTube, pressing Android Home during [a shuttle launch](https://www.youtube.com/watch?v=PZGxf9A9oUA) and [NASA's silent solar array footage](https://www.youtube.com/watch?v=1Pm4MbIwRDw) opened a floating video. Screenshots taken at different times showed different scenes in both cases. Keeping the source viewport stable fixed a pause seen when the watch page shrank with the PiP window. These were short playback checks. They do not establish continuous playback across track changes.

The checks use a disposable x86-64 emulator at 720 × 1280. Both signed-out sites also loaded and detached in a separate check. Generated media isolates app behavior from service and account restrictions. Physical ARM64 and signed-in playback remain open checks.

### Touch dispatch on Android 15

The debug comparison used the same process, a 720 × 1280 x86-64 emulator and a generated feed with moving video. Each path had two rounds per player, with 245 move events per round. The control used normal Compose dispatch. The optimized path sent 235 moves per round directly to the active GeckoView after the drag threshold. The test reversed the order for Music. Values below are the average of the two per-round percentiles, rounded to hundredths of a millisecond.

| Player | Normal median | Direct median | Normal p95 | Direct p95 |
| --- | ---: | ---: | ---: | ---: |
| YouTube | 2.16 ms | 1.52 ms | 7.27 ms | 6.43 ms |
| YouTube Music | 1.88 ms | 1.54 ms | 7.50 ms | 6.44 ms |

All 40 gestures completed, including 24 feed swipes, eight player drags and eight seeks. Each round recorded a player drag across 51% of the viewport, a seek to 80% and zero canceled player or seek gestures. The page animation median and p95 were 17 ms in every round. Emulator load varies considerably between sessions. Compare paths in the same run using the [motion test instructions](docs/development.md#scrolling-and-player-gestures).

These results cover 1,960 synchronous Android move dispatches. Live network playback, time from touch to a visible frame, physical refresh rates and filtering overhead still need phone testing.

All 23 JVM tests and nine targeted Android tests passed across the final runs. Lint reported zero errors and 13 warnings. The Android checks covered touch coordinates and event history, cancellation, extra fingers, menu controls, fullscreen, Back, account navigation, player gestures and both signed-out homepages. The first combined homepage check timed out on Music. After isolating the generated sign-in page and closing inactive test sessions, both live pages loaded and detached in the same test order.

On the Music route, generated audio advanced 5,025 ms after minimizing, 10,117 ms with the screen off and 5,207 ms under direct lock. Pause and resume worked.

### Earlier player motion on Android 15

The opt-in `PlayerMotionTest` used the same 720 × 1280 x86-64 emulator and generated feed for both debug builds. Each round used 50 input steps per swipe, three feed swipes, one vertical drag and one horizontal seek. Both sites use the same player layout for this fixture. No account, network media or extension was involved in the timing test.

| Player and round | Previous texture p50 / p95 | Default surface p50 / p95 |
| --- | ---: | ---: |
| YouTube 1 | 17 / 383 ms | 67 / 250 ms |
| YouTube 2 | 150 / 367 ms | 133 / 333 ms |
| Music 1 | 150 / 350 ms | 133 / 367 ms |
| Music 2 | Input timed out | 117 / 300 ms |

The original build logged a Gecko GPU process timeout and stopped responding to Android input during the final round. The updated build completed all 20 gestures. Each round registered scrolling, a drag across 51% of the viewport and a seek to 80%, with zero pointer cancellations on the player and seek bar. The two-finger menu still opened after the gestures.

These are page `requestAnimationFrame` intervals. The emulator varied substantially between rounds. YouTube's 95th percentile decreased in both rounds, while the first Music round had a longer 95th percentile. The measurements cannot establish a speedup on phones, a display frame rate, or performance with the live YouTube player and uBlock Origin. See the [motion test instructions](docs/development.md#scrolling-and-player-gestures).

The updated debug build passed all 23 JVM tests. Lint reported 0 errors and 13 warnings. Seven Android checks passed across the motion, controls, playback and navigation runs. Both signed-out public homepages loaded in GeckoView and detached on Home. Fullscreen, Back, menu actions and suppression of the menu during scrolling passed.

The Music playback check now waits for the activity to stop and lose focus before measuring the media clock. An earlier assertion using the Android Home key result failed even though the launcher was visible. After the test fix, the generated audio advanced 5,229 ms while minimized, 10,186 ms with the display off and 5,200 ms during direct screen lock. Pause, resume and return to the same tab passed.

### Earlier YouTube-only build

The ARM64 debug APK measured 116,557,933 bytes and passed Android’s signature check. All 20 JVM tests passed. Lint reported 0 errors and 13 warnings.

On a disposable Android 15 emulator with uBlock Origin 1.78.2 enabled and no Chrome or Firefox installation, seven account and navigation tests passed. Both services reached the Google email prompt in FoxSway. The login window used a non-private GeckoView session with the same storage context ID as the selected player. The tests checked cancellation, protected navigation, the two service options, shortcuts, Settings and Library. No account credentials were entered. Google acceptance, two-step verification, cross-site account persistence and signed-in ad filtering are still unverified.

Two more Android tests passed in the same profile. Both signed-out services reached their approved GeckoView pages and detached on Home. On the Music route the generated test audio advanced 5,221 ms when minimized, 11,373 ms with the display off and 5,164 ms during a direct lock. Pause and resume worked. This is a controlled playback test, not an authenticated track.

### Earlier in-app account checks

On a fresh Android 15 emulator with no Firefox install, signed uBlock Origin 1.78.2 was enabled in FoxSway. YouTube and Music both reached accounts.google.com and displayed the empty email prompt. The first check could see only the hostname. Enabling Gecko’s accessibility tree in the opt-in test allowed the test runner to verify the public form labels. No credentials were entered. The test confirmed cancellation without changing player preferences or recents. An identifier prompt does not prove Google will accept a particular account.

The debug build and all 33 JVM tests passed. Lint reported 0 errors and 16 warnings. The ARM64 debug APK measured 116,987,135 bytes. To repeat the live check, use an empty English-language emulator and run `YouTubeAccountTest` with instrumentation argument `-e liveAccounts true`.

Seven account instrumentation tests passed together. The playback test originally tapped before the Compose test clock removed the launch overlay. After adding an explicit UI readiness check, the original generated-audio fixture passed separately on that same profile. It advanced by 5,253 ms while minimized, 10,105 ms while the screen was off and 5,210 ms after direct lock. Pause, resume and returning Home worked. Settings confirmed cookie removal and the extension remained enabled. An authenticated song and in-stream ads were not tested.

### Earlier fullscreen interface and playback

The updated ARM64 debug APK measured 116,987,135 bytes and passed Android’s APK signature verification. The debug builds and all 30 JVM tests passed. Lint reported 0 errors and 16 warnings. These measurements are for the debug build. The release numbers below are from the earlier package migration.

On a disposable Android 15 x86-64 emulator without Firefox, a sign-in request on a controlled Music page opened the account chooser. Closing it kept the page available. The fullscreen test exited video with Back, opened controls with two fingers and confirmed playback stopped on FoxSway Home.

The first background run failed at the Android Home keypress assertion. The isolated retry passed. With generated test audio, the GeckoView media clock advanced from 3,123 to 8,250 ms after minimizing, from 8,559 to 18,602 ms with the screen off and from 26,462 to 31,578 ms after a direct lock. Android pause and resume worked. These numbers measure the test page, not an authenticated YouTube Music track.

In a separate run, signed uBlock Origin 1.78.2 blocked the local ad script while allowing the control script. Disabling the extension restored both scripts. This does not verify live in-stream ads.

On the final dark-theme build, the generated audio advanced 5.2 seconds while minimized, 10.3 seconds with the screen off and 5.0 seconds during a direct lock. Android’s System UI showed a temporary warning during this run. The test continued after selecting Wait, including pause and resume, then stopped playback on FoxSway Home.

The initial live test waited for all YouTube page resources and timed out. It now checks that GeckoView displays the correct session and an allowed URL, and that the launch overlay has cleared. This verifies navigation and screen cleanup. It cannot tell whether the entire feed is ready.

An earlier 2 GB software-rendered emulator stalled when reaching YouTube. A fresh 3 GB emulator using host graphics passed the navigation rerun. Low-memory phone testing is still pending.

### Earlier package checks

All 25 JVM tests passed. Android lint reported zero errors and 17 warnings. The ARM64 debug APK passed Android's signature verifier. The Gradle release outputs are unsigned. The optional site probe is absent from all six standard debug and release APKs. Physical ARM64 verification is still pending.

The Android 15 emulator displayed the FoxSway icon in the [app drawer](images/foxsway-launcher.png) and the matching wordmark on [Home](images/foxsway-home.png). The application ID and namespace are now `com.example.foxsway`. Both shortcuts target the new package. Android keeps its private storage separate from older installations.

### Package migration checks

Seventeen Android tests passed across several runs on an API 35 x86-64 emulator. The seven navigation checks cover the application ID, launcher label, adaptive icon, both static shortcut targets and access to the media service. Cold-starting each shortcut separately brought the new activity to the foreground and recorded its expected destination. Android’s launch command timed out before the activity appeared. The emulator logged display times of 17–19 seconds on the last pair of launches.

Both Gecko playback tests passed with local generated audio. On the Music route, playback advanced 5.1 seconds after minimizing, 10.1 seconds while the display was off, and 5.1 seconds after locking directly. Android pause and resume worked. The native audio test, three Gecko lifecycle checks and the signed uBlock Origin control test also passed. The control test blocked the simulated ad only while filtering was enabled.

A GPU timeout interrupted one run during activity teardown. The recovery screens passed on a fresh emulator. Repeat online checks on physical ARM64 hardware.

### Earlier browser checks

On the API 35 managed emulator, YouTube and YouTube Music both reached their approved HTTPS destinations in GeckoView. Both service views detached on return to Home. The local Media3 test verified screen-off playback, pause, seek, resume, saved position and stop. The original 12 Android tests passed across separate runs. A headless graphics stall interrupted the combined run, so browser checks also ran directly through Android instrumentation.

With the extension installed, the standard debug build cold-started both shortcut intents on the API 35 emulator. YouTube reached `m.youtube.com` and Music displayed the signed-out homepage. Starting Music offline showed **Retry**, **Open in browser** and **Home**. After connectivity returned, tapping **Retry** loaded Music and its Search control in the same process.

### Background audio

Use Android Home, switch apps or lock the screen to leave audio running. Choosing Home inside FoxSway or switching services pauses the selected page. The Android media notification and lock screen use the page’s media session. Controls expire after two minutes of pause.

The GeckoView tests use a local page with a 100 Hz test signal. They check the media element’s playback clock independently of Android’s estimated position. Back exits fullscreen, while in-app Home pauses playback and dismisses the browser notification. That earlier fullscreen test checked eligibility. The current test opens the Android PiP window and checks two distinct frames.

On Android 15 with uBlock Origin installed, the following positions were read from the Music tab’s local test player. This test substitutes generated audio for an online track.

| Action | Before | After |
| --- | ---: | ---: |
| Minimize with Android Home | 3.375 s | 8.595 s |
| Switch the screen off while minimized | 8.595 s | 18.761 s |
| Pause and resume using the Android media session | 18.761 s | 21.110 s |
| Lock directly from the playing tab | 25.287 s | 30.447 s |

The test confirms the page was paused during the pause interval and that the original tab remained active on unlock. An earlier run timed out waiting for playback to start. The test now confirms that the page received the initial Play tap and never retries Play during a background measurement. Website playback can still depend on the account, region and service policy.

### uBlock Origin

The opt-in API 35 test installed uBlock Origin 1.78.2 from Mozilla after the permission prompt. Its enabled state survived activity recreation. With the add-on enabled, the loopback server received only the ordinary script. Before installation and after disabling the extension, it received both that script and the simulated ad. The test re-enabled and removed the extension. This verifies an actual network rule.

The signed extension survived a process restart and clearing Gecko caches. In a separate live test we loaded the signed-out homepages before and after installing the extension. We counted completed requests to DoubleClick, Google Syndication, Google Ad Services and Google Ads hosts for each page load and the following 15 seconds.

| Site | Requests without uBO | Requests with uBO | EasyList test image with uBO |
| --- | ---: | ---: | --- |
| YouTube | 2 | 0 | Aborted |
| YouTube Music | 3 | 0 | Aborted |

These counts exclude the two test images and site telemetry. The ordinary image received response headers in both modes. The EasyList-matching image received them only without uBlock. An image can fail decoding after receiving a response, so the test checks headers independently. Requests to ad domains can include measurement. Their count does not establish how many ads a user would have seen or heard. Neither test covers in-stream ads.

One repeat of the homepage test during release compilation ended in a native Gecko SIGSEGV on the x86-64 emulator. The complete four-page comparison passed on a fresh emulator when run separately. No native backtrace was available to establish the cause. Regression tests for retaining an attached GeckoView under memory pressure, releasing an inactive tab after detach, and reopening after simulated renderer crash and kill callbacks passed. These cover the app’s handling of a lost renderer. A fatal signal in the main process remains a separate risk.

## Build measurements

An earlier signed ARM64 playback build installed and launched on Android 15. The readable APK directory used 273,375 KiB, excluding Android's compilation directory and private data. This measurement predates the Retry and lock-screen Play fixes. Playback on physical hardware remains unverified.

The playback build passed the ARM64 size check. Measurements use decimal MB. The budget is 120 MB per compressed release APK.

| Device | Debug APK | Unsigned release APK |
| --- | ---: | ---: |
| ARM64 | 116.65 MB | 96.72 MB |
| ARM 32-bit | 111.08 MB | 93.75 MB |
| x86-64 emulator | 123.64 MB | 101.93 MB |

The unsigned ARM64 release measured 96,716,760 bytes. The compressed APK plus 182,857,456 bytes of unpacked native libraries totals about 280 MB before Android compilation, extension and browsing data. This is an estimate for a sideloaded installation.

The local `FoxSway-arm64-playback.apk` test build measured 96,767,383 bytes. It passed APK Signature Scheme v2 and v3 verification and the 16 KiB ZIP alignment check. The test certificate matches the previous optimized APK. The package contains the ARM64 engine and video-state listener and excludes the optional diagnostic add-on. The standard release output remains unsigned.

On the earlier x86-64 test device the debug app directory measured 320,952 KiB before profile data. A separate x86-64 debug run measured 81,604 KiB of app data after the four homepage loads and extension install, including 76,224 KiB in the Mozilla profile. This includes both browsing and extension data. The optional extension is fetched separately from Mozilla. Its filters and the site cache grow independently.

The build pins GeckoView 162.0.20261218144139, builds against SDK 37.2, and still targets API 35 with a minimum of 26. The Gradle plugin warns that its tested compile SDK is 37.0. Retest after each browser update.
