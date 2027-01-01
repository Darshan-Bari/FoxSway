<h1 align="center">
  <img src="branding/foxsway/readme-banner.svg" width="100%" alt="FoxSway">
</h1>

<p align="center">
  <strong>YouTube and YouTube Music for Android</strong><br>
  A floating player, lock-screen controls and optional uBlock Origin.
</p>

<p align="center">
  <a href="https://github.com/Darshan-Bari/FoxSway/releases"><img src="https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FDarshan-Bari%2FFoxSway%2Fbadges%2Fapk-downloads.json&amp;logo=android&amp;logoColor=white&amp;labelColor=24232d&amp;color=c64e09" alt="APK downloads"></a>
  <a href="https://github.com/Darshan-Bari/FoxSway/stargazers"><img src="https://img.shields.io/github/stars/Darshan-Bari/FoxSway?label=Stars&amp;logo=github&amp;labelColor=24232d&amp;color=ae6103&amp;style=flat" alt="GitHub stars"></a>
  <a href="https://github.com/Darshan-Bari/FoxSway/releases/latest"><img src="https://img.shields.io/github/v/release/Darshan-Bari/FoxSway?label=Release&amp;labelColor=24232d&amp;color=276e68" alt="Latest release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/Darshan-Bari/FoxSway?label=License&amp;labelColor=24232d&amp;color=6552a1" alt="License"></a>
</p>

<p align="center">
  <a href="https://github.com/Darshan-Bari/FoxSway/releases/latest/download/FoxSway-arm64-v8a.apk"><img src="branding/foxsway/download-android.svg" width="281" alt="Download the latest FoxSway APK for ARM64"></a><br>
  <sub>Android 8.0+ · <a href="https://github.com/Darshan-Bari/FoxSway/releases/latest">Other devices, checksums and release notes</a></sub>
</p>

<p align="center">
  <a href="https://darshan-bari.github.io/FoxSway/">Website</a> ·
  <a href="https://darshan-bari.github.io/FoxSway/#obtainium">Add to Obtainium</a> ·
  <a href="#build">Build from source</a> ·
  <a href="#get-started">Get started</a> ·
  <a href="#player-gestures">Gestures</a> ·
  <a href="#faq">FAQ</a> ·
  <a href="tasks.md#emulator-results">Tests</a>
</p>

<p align="center">
  <a href="images/foxsway-home.png"><img src="images/foxsway-home.png" width="30%" alt="FoxSway Home with YouTube, YouTube Music and uBlock Origin"></a>&nbsp;
  <a href="images/foxsway-youtube.png"><img src="images/foxsway-youtube.png" width="30%" alt="The YouTube feed and search field inside FoxSway"></a>&nbsp;
  <a href="images/foxsway-music.png"><img src="images/foxsway-music.png" width="30%" alt="YouTube Music mixes with a track playing in the bottom bar"></a>
</p>

## Get started

FoxSway brings both mobile sites into one app using Mozilla’s **GeckoView**. Your familiar feeds and search stay intact. No separate Firefox installation required.

1. **[Download the ARM64 APK](https://github.com/Darshan-Bari/FoxSway/releases/latest/download/FoxSway-arm64-v8a.apk)** for most Android phones. Open the downloaded file and follow Android’s install prompt. For a 32-bit ARM device or an x86-64 emulator, pick the matching APK from [Releases](https://github.com/Darshan-Bari/FoxSway/releases/latest).
2. **Want filtering?** Tap **uBlock Origin → Get uBlock Origin**, review the permissions and choose **Allow and install**. Wait for **Enabled** and a version number.
3. **Open YouTube or YouTube Music.** Start signed out, or open **Accounts** on Home to [sign in](#faq). You can also use Android’s **Share → FoxSway** to open a supported link.

**Keep FoxSway up to date.** [Add FoxSway to Obtainium](https://darshan-bari.github.io/FoxSway/#obtainium) on Android or scan the setup page’s QR code from your computer. Choose **Open Obtainium** and confirm **Add**. To set it up manually, paste `https://github.com/Darshan-Bari/FoxSway` into Obtainium’s **Add app** screen. If prompted, choose the APK that matches your device.

> **Coming from a test build?** The official APK uses a new signing key. If you installed a debug-signed copy, uninstall it before installing the official build. Uninstalling clears FoxSway’s local settings, sign-in, extension and saved library entries. Your original audio files stay on your device.

> **Tap with two fingers** on either site to reveal **Home**, **Refresh** and **Accounts**. Exit fullscreen first.

## Player gestures

On a YouTube watch page, **drag the video down** and move it to a corner. Scroll through recommendations while it plays, then tap the floating picture to bring it back.

| On the video | What happens |
| --- | --- |
| Drag left or right | Preview the time. Lift to seek, or slide upward first for finer control. |
| Press and hold | Play at 2× until you let go. |
| Swipe up | Enter fullscreen. Swipe down at normal zoom to exit. |
| Pinch in fullscreen | Zoom up to 4×. Drag to pan and pinch back to fit. |
| Drag or pinch the miniplayer | Snap it to a corner or resize it. Use its buttons to pause or close. |

Start on the picture, clear of the player buttons and timeline. Shorts and YouTube Music keep their own gestures. Seeking requires a video with a finite timeline.

## Background playback

**Watching YouTube?** Press Android Home during playback to request picture-in-picture. The in-page miniplayer stays on the watch page, while Android’s floating window follows you into other apps.

**Listening to Music?** Start a track, then press Android Home or lock the phone. When the site allows background playback, you can pause and resume from the notification or lock screen.

Choosing **Home inside FoxSway** pauses the current tab. Swiping FoxSway away from Recents ends the browser session.

<details>
<summary><strong>See the music player and account chooser</strong></summary>

<p align="center">
  <a href="images/foxsway-music-playing.png"><img src="images/foxsway-music-playing.png" width="36%" alt="Browsing YouTube Music tracks while a song plays"></a>&nbsp;
  <a href="images/foxsway-accounts.png"><img src="images/foxsway-accounts.png" width="36%" alt="FoxSway’s account chooser for YouTube and Music"></a>
</p>

</details>

## FAQ

See the [player guide](docs/player-guide.md) for shared links, local audio, privacy settings and help moving from the old app.

<details>
<summary><strong>Does uBlock Origin block every ad?</strong></summary>

No. FoxSway installs [Raymond Hill’s uBlock Origin](https://addons.mozilla.org/firefox/addon/ublock-origin/) from Mozilla Add-ons on request. GeckoView verifies the signature and FoxSway checks the extension ID. You can update, disable or remove it in **Settings**. Refresh open pages after a change.

The [filtering tests](tasks.md#ublock-origin) verify blocked requests. In-stream ads and playback can change as the sites and filters evolve. See [YouTube’s policy](https://support.google.com/youtube/answer/14129599).

</details>

<details>
<summary><strong>Can I use the same account for both services?</strong></summary>

Both sites share one FoxSway profile. Open **Accounts**, choose a service and select **Sign in**. Check that the protected window shows **accounts.google.com** before entering Google credentials. After signing in, check the profile menu on each site.

[Google may restrict embedded sign-in](https://support.google.com/accounts/answer/7675428?hl=en). If so, close the window to continue signed out. FoxSway uses the sites’ own login pages and never imports passwords or cookies from other apps.

</details>

<details>
<summary><strong>Why did playback stop or picture-in-picture disappear?</strong></summary>

Check **Android Settings → Apps → Special app access → Picture-in-picture → FoxSway**. You can also open the two-finger menu on a regular video and choose **Picture-in-picture**.

Switching services pauses the previous tab. The site can also pause playback based on the content, region or account. FoxSway cannot grant Premium access. See [YouTube Music’s background playback requirements](https://support.google.com/youtubemusic/answer/9266556?hl=en).

</details>

<details>
<summary><strong>What stays on my phone?</strong></summary>

FoxSway stores cookies and site data in its own GeckoView profile. Under **Settings → Player storage**, **Clear player cache** keeps cookies. **Clear YouTube sign-in** removes sign-in cookies. Both keep your extension settings.

**Library → Add audio** opens Android’s file picker. FoxSway reads only the files you select. Favorites, recent destinations and your local playback position stay in app-private storage. Removing a track from Library keeps the original file.

</details>

## Build

Use **JDK 21**, Android SDK Platform **37.2** and the Android SDK Build Tools. The first build downloads GeckoView from Mozilla Maven.

```sh
git clone https://github.com/Darshan-Bari/FoxSway.git
cd FoxSway
./gradlew :app:assembleDebug
```

On Windows, use `.\gradlew.bat :app:assembleDebug` in PowerShell for the last step. Install the matching APK from `app/build/outputs/apk/debug/`.

| Device | APK |
| --- | --- |
| 64-bit ARM phones | `app-arm64-v8a-debug.apk` |
| 32-bit ARM phones | `app-armeabi-v7a-debug.apk` |
| x86-64 emulators | `app-x86_64-debug.apk` |

The [official ARM64 APK for v2.0](https://github.com/Darshan-Bari/FoxSway/releases/tag/v2.0) is **96.78 MB**. Allow roughly **280 MB** for the package and extracted libraries, plus compiled code, profile data and cache. Debug builds are larger.

## Contribute

FoxSway uses Kotlin and Jetpack Compose for the Android UI, [GeckoView](app/src/main/java/com/example/foxsway/engine/GeckoViewManager.kt) for the two sites and Media3 for local audio. The [watch gestures](app/src/main/assets/video-state/) run inside the YouTube page.

[Report a bug](https://github.com/Darshan-Bari/FoxSway/issues/new) with your phone model, Android version, affected service, whether uBlock Origin was enabled and steps to reproduce. Leave out account details and private links.

[Development and tests](docs/development.md) · [Roadmap and results](tasks.md) · [Brand assets](branding/foxsway/)

## License

FoxSway’s original code and documentation are available under the [MIT License](LICENSE). The FoxSway name, logo, artwork and screenshots are excluded. Third-party software and content retain their own licenses.

FoxSway is an independent project. [Mozilla GeckoView](https://hg.mozilla.org/releases/mozilla-release/rev/b9752a64d66f3a56ba7c6ae2811da23650f41a50) is distributed under the [Mozilla Public License 2.0](https://www.mozilla.org/MPL/2.0/). uBlock Origin is an optional download from Mozilla Add-ons.

<p align="center"><strong>If FoxSway earns a spot on your home screen, star the project on GitHub ★</strong></p>
