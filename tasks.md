# FoxSway implementation tasks

Goal — open the real YouTube and YouTube Music websites inside FoxSway with Mozilla GeckoView and optional, genuine uBlock Origin. Keep the existing local player available. No playlist redesign.

## 1. Set the size budget and add GeckoView

- [x] Record the previous universal debug APK size (17,820,344 bytes). Use this only as the pre-migration debug baseline.
- [x] Pin the stable GeckoView dependency from Mozilla. Confirm SDK requirements and supported ABIs.
- [x] Package a single ABI per APK, retain emulator support, enable release shrinking and enforce a 120 MB (120,000,000 bytes) ARM64 APK budget.
- [x] Measure APKs separately from the installed app directory. Keep track of profile and cache growth in device QA.

## 2. Make the websites the primary experience

- [x] Share one lazy GeckoRuntime. Keep separate sessions for YouTube and YouTube Music in one persistent profile.
- [x] Prefer embedded browsing for both services. Preserve explicit saved preferences and existing external launch options.
- [x] Keep original website layouts. Support Back, fullscreen, reload, site switching, lifecycle cleanup and recovery from failed loads and renderer crashes.
- [x] Restrict navigation and permissions. Use a visible external-browser option for unsupported sign-in flows.

## 3. Enable uBlock Origin

- [x] Offer user-approved installation of Mozilla's signed uBlock Origin extension. Check its identity and present permissions.
- [x] Report actual extension state, handle errors and provide update, enable and disable controls.
- [x] Keep the legacy domain filters separate from GeckoView. Never represent a filter list or a successful page load as proof that uBlock works.

## 4. Integrate with Android

- [x] Connect the existing Compose UI, local player, service launch preferences and browser settings.
- [x] Add direct launch shortcuts, handle supported shared links and provide cache management.
- [x] Verify a browser media session, fullscreen, Android Back, picture-in-picture eligibility and pause on FoxSway’s own Home screen.
- [x] Preserve the selected media session on Android Home and screen lock. Provide a foreground service, lock-screen controls, audio focus handling and pause on headphone disconnect.

### YouTube accounts in FoxSway

- [x] Use a temporary screenshot-protected window for the two YouTube sites’ own login pages. Show the current host, restrict navigation and share the player’s persistent GeckoView profile. Keep OAuth authorization outside the player.
- [x] Keep the existing player on cancel. Offer separate browser tabs as a fallback and keep Spotify independent. Add a confirmed cookie removal action in Settings.
- [x] Check both empty Google prompts with the signed extension enabled and no Firefox installation.
- [ ] Complete a manual test account login if Google permits it, including any additional verification. Confirm the account on both websites after switching, restarting, background playback and cookie removal. Check a real ad opportunity separately.

### Google sign-in and browser sessions

- [x] Add an Accounts chooser to Home, service menus and embedded browsers. Launch fixed provider sign-in pages in a browser-owned Android Custom Tab.
- [x] Share a pinned browser between YouTube and YouTube Music. Keep Spotify independent. Apply the choices to cards, favorites, recent services, shortcuts and supported shared links.
- [x] Restore previous defaults without touching browser sessions. Handle missing browsers without silently changing the selected browser.
- [x] Verify Android’s non-default browser discovery, the three provider login screens, shortcut routing and sanitized shared links.

### Fullscreen service screens

- [x] Replace the wallpaper, clock and floating controls with a compact service list, illustrated header and native bottom navigation.
- [x] Offer Home, Refresh, Accounts and browser handoff via two-finger tap, accessibility action and hardware Menu key. Suppress controls during fullscreen video.
- [x] Show a service icon on first load, ignore the initial empty document, and reveal the page on first contentful paint or successful load. Offer Reload and Back to FoxSway after 12 seconds. Request the site’s dark theme in GeckoView.
- [x] Keep the built-in player as the default. Only save account routing when selected. Recognize trusted sign-in links without forwarding arbitrary login parameters or closing the Music page.

## 5. Verify and document

- [x] Run JVM tests, lint and debug builds. Update managed-device tests for GeckoView, session reuse and routing.
- [x] Verify a signed extension install in a disposable profile, activity recreation, controlled blocking, disable, re-enable and removal.
- [x] Build and measure release artifacts, then document installation, size, supported behavior and remaining checks.
- [x] Compare signed-out live YouTube and YouTube Music homepages with and without the signed extension. Report controlled filtering and ad-domain counts separately.
- [x] Verify the extension remains enabled after process restart and clearing Gecko caches on Android 15.
- [x] Check Android Home, screen off, pause, resume and direct lock on the Music route with generated audio and the extension installed.
- [x] Exercise inactive tab cleanup under memory pressure and simulate renderer crash and kill callbacks.
- [x] Cold-start both shortcut intents and check offline recovery in a regular debug build on the emulator.
- [ ] Reproduce or rule out the native Gecko crash under sustained load on physical hardware. Capture a native backtrace if it recurs.

## 6. Release checks on a physical ARM64 phone

- [ ] Measure storage after installation, after enabling uBlock Origin and after 30 minutes of browsing. Clear the cache and confirm the add-on is still enabled.
- [ ] Cold-start both shortcuts, switch between YouTube and Music, then force-stop and reopen FoxSway. Confirm extension settings persist and no hidden tab plays audio.
- [ ] With media you have permission to play on each site, check Android Home, app switching, direct screen lock, track transitions and lock-screen controls. Record the phone model, Android version and whether the service permits background playback.
- [ ] Check seeking, fullscreen rotation, Back, picture-in-picture, headphone disconnect, audio interruptions and battery use.
- [ ] Check in-stream ad behavior on permitted media with a comparable control. A run without an ad opportunity is inconclusive.
- [ ] With a test account, complete Google sign-in and confirm YouTube and Music reuse the browser session after restart. Check Spotify’s separate Google login, account switching, sign-out, offline retry and restoring defaults. Confirm embedded sessions remain separate.
- [ ] Verify the signed, shrunk release on a device before publishing. Record a short demonstration with the controlled filtering check and measured size for the project portfolio.

## Emulator results

### In-app account checks

On a fresh Android 15 emulator with no Firefox install, signed uBlock Origin 1.78.2 was enabled in FoxSway. YouTube and Music both reached accounts.google.com and displayed the empty email prompt. The first check could see only the hostname. Enabling Gecko’s accessibility tree in the opt-in test allowed the test runner to verify the public form labels. No credentials were entered. The test confirmed cancellation and browser fallback without changing player preferences or recents. An identifier prompt does not prove Google will accept a particular account.

The debug build and all 33 JVM tests passed. Lint reported 0 errors and 16 warnings. The ARM64 debug APK measured 116,987,135 bytes. To repeat the live check, use an empty English-language emulator and run `YouTubeAccountTest` with instrumentation argument `-e liveAccounts true`.

Seven account instrumentation tests passed together. The playback test originally tapped before the Compose test clock removed the launch overlay. After adding an explicit UI readiness check, the original generated-audio fixture passed separately on that same profile. It advanced by 5,253 ms while minimized, 10,105 ms while the screen was off and 5,210 ms after direct lock. Pause, resume and returning Home worked. Settings confirmed cookie removal and the extension remained enabled. An authenticated song and in-stream ads were not tested.

### Earlier fullscreen interface and playback

The updated ARM64 debug APK measured 116,987,135 bytes and passed Android’s APK signature verification. The debug builds and all 30 JVM tests passed. Lint reported 0 errors and 16 warnings. These measurements are for the debug build. The release numbers below are from the earlier package migration.

On a disposable Android 15 x86-64 emulator without Firefox, a sign-in request on a controlled Music page opened the account chooser. Closing it kept the page available. The fullscreen test exited video with Back, opened controls with two fingers and confirmed playback stopped on FoxSway Home.

The first background run failed at the Android Home keypress assertion. The isolated retry passed. With generated test audio, the GeckoView media clock advanced from 3,123 to 8,250 ms after minimizing, from 8,559 to 18,602 ms with the screen off and from 26,462 to 31,578 ms after a direct lock. Android pause and resume worked. These numbers measure the test page, not an authenticated YouTube Music track.

In a separate run, signed uBlock Origin 1.78.2 blocked the local ad script while allowing the control script. Disabling the extension restored both scripts. This does not verify live in-stream ads. The website’s signed-in session remains in the selected browser, outside the built-in player.

On the final dark-theme build, the generated audio advanced 5.2 seconds while minimized, 10.3 seconds with the screen off and 5.0 seconds during a direct lock. Android’s System UI showed a temporary warning during this run. The test continued after selecting Wait, including pause and resume, then stopped playback on FoxSway Home.

The initial live test waited for all YouTube page resources and timed out. It now checks that GeckoView displays the correct session and an allowed URL, and that the launch overlay has cleared. This verifies navigation and screen cleanup. It cannot tell whether the entire feed is ready.

The empty-document regression, three service controls tests, launcher, account return and playback tests passed on Android 15. The live run on the 2 GB software-rendered emulator reached Spotify and Music, then the emulator display stalled during YouTube. The run was interrupted without a test result for that step. The isolated retry passed on a fresh 3 GB emulator using host graphics. Spotify used WebView, Music and YouTube used GeckoView, and all three views detached on exit without showing the recovery screen. All eight final checks passed across these two runs. Low-memory physical devices still need testing.

### Earlier account tab checks

The debug APKs built successfully. All 28 JVM tests and 13 targeted Android tests passed. Lint reported 0 errors and 17 warnings.

On an Android 15 x86-64 emulator, both YouTube sign-in buttons opened the Google email prompt for YouTube in Firefox 162.0.2. Spotify’s login page offered **Continue with Google**, which opened the Google prompt for Spotify. Testing stopped at the empty email field. No credentials were entered. Authenticated playback and session persistence still need an account check.

Firefox was installed separately for the test. WebView Shell stayed the default browser. Both launcher shortcuts and a shared Music link reached Firefox, including a cold launch after force-stopping FoxSway. Without a compatible browser, the account action was disabled and the chooser offered installation guidance.

All 25 JVM tests passed. Android lint reported zero errors and 17 warnings. The ARM64 debug APK passed Android's signature verifier. The Gradle release outputs are unsigned. The optional site probe is absent from all six standard debug and release APKs. Physical ARM64 verification is still pending.

The Android 15 emulator displayed the FoxSway icon in the [app drawer](images/foxsway-launcher.png) and the matching wordmark on [Home](images/foxsway-home.png). The application ID and namespace are now `com.example.foxsway`. Both shortcuts target the new package. Android keeps its private storage separate from older installations.

### Package migration checks

Seventeen Android tests passed across several runs on an API 35 x86-64 emulator. The seven navigation checks cover the application ID, launcher label, adaptive icon, both static shortcut targets and access to the media service. Cold-starting each shortcut separately brought the new activity to the foreground and recorded its expected destination. Android’s launch command timed out before the activity appeared. The emulator logged display times of 17–19 seconds on the last pair of launches.

Both Gecko playback tests passed with local generated audio. On the Music route, playback advanced 5.1 seconds after minimizing, 10.1 seconds while the display was off, and 5.1 seconds after locking directly. Android pause and resume worked. The native audio test, three Gecko lifecycle checks and the signed uBlock Origin control test also passed. The control test blocked the simulated ad only while filtering was enabled.

The first service run opened all three online destinations and detached their views. Gecko then reported a GPU timeout during activity teardown, and we stopped the stalled run. All three service tests passed separately on a fresh emulator. That emulator initially had no default network, so the rerun exercised the recovery screens. Repeat the online test on physical ARM64 hardware before release.

### Earlier browser checks

On the API 35 managed emulator, YouTube and YouTube Music both reached their approved HTTPS destinations in GeckoView. Spotify opened in WebView. All three views detached on return to Home. The local Media3 test verified screen-off playback, pause, seek, resume, saved position and stop. The original 12 Android tests passed across separate runs. A headless graphics stall interrupted the combined run, so browser checks also ran directly through Android instrumentation.

With the extension installed, the standard debug build cold-started both shortcut intents on the API 35 emulator. YouTube reached `m.youtube.com` and Music displayed the signed-out homepage. Starting Music offline showed **Retry**, **Open in browser** and **Home**. After connectivity returned, tapping **Retry** loaded Music and its Search control in the same process.

### Background audio

Use Android Home, switch apps or lock the screen to leave audio running. Choosing Home inside FoxSway or switching services pauses the selected page. The Android media notification and lock screen use the page’s media session. Controls expire after two minutes of pause.

The GeckoView tests use a local page with a 100 Hz test signal. They check the media element’s playback clock independently of Android’s estimated position. Back exits fullscreen, while in-app Home pauses playback and dismisses the browser notification. The fullscreen test checks picture-in-picture eligibility without opening a system window.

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

The ARM64 budget is for one compressed release APK. Each APK contains one engine. Measurements use decimal MB (1 MB = 1,000,000 bytes).

| Device | Debug APK | Unsigned release APK |
| --- | ---: | ---: |
| ARM64 | 116.99 MB | 97.05 MB |
| ARM 32-bit | 111.41 MB | 94.09 MB |
| x86-64 emulator | 123.98 MB | 102.26 MB |

The FoxSway ARM64 release measured 97,049,117 bytes. The compressed APK plus 182,857,456 bytes of unpacked native libraries totals about 280 MB before Android compilation, extension and browsing data. This is an estimate for a sideloaded installation.

For comparison, a test copy of the previous optimized build signed with the Android debug certificate measured 98,508,092 bytes and passed APK Signature Scheme v2 and v3 verification.

On the earlier x86-64 test device the debug app directory measured 320,952 KiB before profile data. A separate x86-64 debug run measured 81,604 KiB of app data after the four homepage loads and extension install, including 76,224 KiB in the Mozilla profile. This includes both browsing and extension data. The optional extension is fetched separately from Mozilla. Its filters and the site cache grow independently.

The build pins GeckoView 162.0.20261218144139, builds against SDK 37.2, and still targets API 35 with a minimum of 26. The Gradle plugin warns that its tested compile SDK is 37.0. Retest after each browser update.
