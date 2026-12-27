# FoxTune implementation tasks

Goal — open the real YouTube and YouTube Music websites inside FoxTune with Mozilla GeckoView and optional, genuine uBlock Origin. Keep the existing local player available. No playlist redesign.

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
- [x] Verify a local browser media session, fullscreen, Android Back, picture-in-picture eligibility and pause on Home. Check the system picture-in-picture window separately on a phone.

## 5. Verify and document

- [x] Run JVM tests, lint and debug builds. Update managed-device tests for GeckoView, session reuse and routing.
- [x] Verify a signed extension install in a disposable profile, activity recreation, controlled blocking, disable, re-enable and removal.
- [x] Build and measure release artifacts, then document installation, size, supported behavior and remaining checks.

## 6. Release checks on a physical ARM64 phone

- [ ] Measure storage after installation, after enabling uBlock Origin and after 30 minutes of browsing. Clear the cache and confirm the add-on is still enabled.
- [ ] Cold-start both shortcuts, switch between YouTube and Music, then force-stop and reopen FoxTune. Confirm extension settings persist and no hidden tab plays audio.
- [ ] With media you have permission to play, check seeking, fullscreen rotation, Back, Home, picture-in-picture, audio interruptions and battery use. Record the phone model and Android version.
- [ ] Check the external sign-in handoff and offline retry. Do not expect the external browser’s session to carry over.
- [ ] Verify the signed, shrunk release on a device before publishing. Record a short demonstration with the controlled filtering check and measured size for the project portfolio.

## Emulator results

All 25 JVM tests passed. Android lint reported zero errors and 44 warnings. The ARM64 debug APK passed Android's signature verifier. The release APKs are unsigned.

On the API 35 managed emulator, YouTube and YouTube Music both reached their approved HTTPS destinations in GeckoView. Spotify opened in WebView. All three views detached on return to Home. The local Media3 test verified screen-off playback, pause, seek, resume, saved position and stop. All 12 Android tests passed across separate runs. A headless graphics stall interrupted the combined run. The last browser test ran directly with Android instrumentation on a fresh copy of the API 35 emulator after a Gradle install timeout.

The browser test used a generated test signal on a local HTML page. Gecko reported playback and fullscreen. Android’s Back dispatcher exited fullscreen while playback continued. Returning Home paused the tab. The test checked picture-in-picture eligibility without opening the system window. It did not play videos or music from either live site.

The opt-in API 35 test installed uBlock Origin 1.78.2 from Mozilla after the permission prompt. Its enabled state survived activity recreation. With the add-on enabled, the loopback server received only the ordinary script. Before installation and after disabling the extension, it received both that script and the simulated ad. The test re-enabled and removed the extension. This verifies an actual network rule. It does not measure ad coverage on either live site.

## Build measurements

The ARM64 budget is for one compressed release APK. Each APK contains one engine. Measurements use decimal MB (1 MB = 1,000,000 bytes).

| Device | Debug APK | Unsigned release APK |
| --- | ---: | ---: |
| ARM64 | 119.05 MB | 98.46 MB |
| ARM 32-bit | 113.47 MB | 95.49 MB |
| x86-64 emulator | 126.04 MB | 103.67 MB |

The ARM64 release measured 98,455,549 bytes. The compressed APK plus 182,857,456 bytes of unpacked native libraries totals about 281 MB before Android compilation, extension and browsing data. This is an estimate for a sideloaded installation. On the x86-64 test device the debug app directory measured 320,952 KiB before profile data. The optional extension is fetched separately from Mozilla. Its filters and the site cache grow independently.

The build pins GeckoView 162.0.20261218144139, builds against SDK 37.2, and still targets API 35 with a minimum of 26. The Gradle plugin warns that its tested compile SDK is 37.0. Retest after each browser update.
