# FoxSway player guide

[Back to FoxSway](../README.md) · [Video gestures](../README.md#player-gestures) · [FAQ](../README.md#faq)

## Opening a service

Tap **YouTube** or **YouTube Music** on Home. Press and hold the Android launcher icon for shortcuts. Each service keeps its own tab in the same GeckoView profile. Android can discard inactive pages under memory pressure. Opening a service pauses local playback.

- **Find FoxSway’s menu.** Exit fullscreen and tap with two fingers. You can also use the hardware Menu key or the accessibility action. Choose **Home**, **Refresh** or **Accounts**.
- **Open a shared link.** In Android’s Share menu, choose FoxSway for a public video, playlist, live stream, Short, channel or supported artist link. FoxSway keeps the content identifier and drops tracking parameters, fragments and timestamps. It rejects unsupported hosts, redirects and non-HTTPS input.
- **Recover a page.** If the launch screen stays visible for 12 seconds, try **Reload** or **Back to FoxSway**. If a shared track or video fails, choose **Retry** to reopen that link.

## Accounts and filters

1. On Home, open **Accounts** or use a service card’s three-dot menu. Choose **YouTube** or **Music** and tap **Sign in**.
2. Only enter Google credentials when the sign-in window displays **accounts.google.com**. The window blocks screenshots. Use **×** to cancel without closing the player.
3. Check your profile and library on both services after signing in. They share cookies, but a redirect alone does not confirm success. [Google can restrict in-app sign-in](https://support.google.com/accounts/answer/7675428?hl=en). You can continue signed out.

To enable [uBlock Origin](https://addons.mozilla.org/firefox/addon/ublock-origin/), choose **Get uBlock Origin** in Settings. Review the permissions and tap **Allow and install**. Cancelling leaves both services usable. Initial filter setup may slow the first page load. Once Settings shows **Enabled** and a version, refresh any open pages. You can check for updates, disable filtering or remove the extension from the same screen.

To clear sign-in cookies, choose **Settings → Player storage → Clear YouTube sign-in** and confirm. **Clear player cache** clears network and image caches while keeping cookies. Both actions preserve the extension and its settings.

## Playback outside the app

- **YouTube Music.** Press Android Home or lock the screen while a track plays. Use the notification or lock screen to pause and resume. Tap the notification to return. The site determines whether seeking and skipping are available. Paused controls expire after two minutes.
- **YouTube.** Press Android Home during regular or fullscreen playback to request picture-in-picture. You can also choose **Picture-in-picture** from FoxSway’s two-finger menu outside fullscreen. Expand the floating window to return to the same page.

If playback stops, check the [playback FAQ](../README.md#faq). Using **Home** in FoxSway’s menu or switching services pauses the previous tab. Removing FoxSway from Android Recents ends the browser session.

## Play your audio

1. Open **Library → Add audio**. Select one or more audio files with Android’s document picker.
2. Tap a track to start playing. The queue follows the order in **Tracks**. The mini-player stays available on Home, Library and Settings.
3. Tap the mini-player to seek, replay the current track, skip tracks, add a favorite or stop playback. **Previous** restarts the current track after three seconds. Near the beginning, it goes to the previous track.
4. Use the Android media notification, lock screen or headset controls while the app is in the background.

The player saves the most recent local position while playing and when paused. After reopening the app, tap Play to continue an unfinished track from the last saved position. **Stop playback** clears the active queue and saved position. Removing a track from Library releases FoxSway’s access to the file and keeps the original intact.

### Favorites and history

Use the heart beside a track or **⋮ → Add to favorites** on a service card. Both appear under **Library → Favorites**. **Library → Recent** shows up to 20 distinct tracks and service destinations, newest first. **Clear history** keeps favorites. For a service, Recent records the destination you opened, without a list of individual videos or songs.

## Privacy and storage

- Android’s file picker gives FoxSway persistent read access to the audio files you choose. The app does not scan your device. Track names, document identifiers, playback position, history, favorites and launch choices stay in app-private storage. Android backup and transfer exclude this data and the GeckoView profile.
- Local playback uses an [Android Media3 session service](https://developer.android.com/media/media3/session/background-playback). It handles audio focus and pauses when headphones disconnect.
- Site cookies and caches can outlive tabs. The profile is separate from Firefox and Android WebView. The player restricts browsing to approved HTTPS hosts. The sign-in window has a separate allowlist. FoxSway denies web requests for Android permissions and media capture. It does not import cookies, collect Google credentials or request app OAuth access.
- The bundled YouTube extension handles gestures locally. Touch coordinates stay on the page. A listener sends a playback flag to FoxSway so that silent videos can enter picture-in-picture even without an Android media session. This extension operates independently of optional uBlock Origin.

## Shared links on a fresh install

If you see **This link opens outside YouTube** on a new profile, the site may have redirected outside the allowed player hosts. Open YouTube from FoxSway Home first. If the shared page stays blank, close and reopen FoxSway, then share the link again.

## Moving from the old package

The current Android application ID is `com.example.foxsway`. Android installs it alongside the old package. Settings, selected files and the browser profile stay with the old installation. Set up uBlock Origin again and reselect any local audio in the new installation before removing the old app.
