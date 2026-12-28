package com.example.foxtune

import android.app.Notification
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Debug
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Log
import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.example.foxtune.data.LibraryStore
import com.example.foxtune.model.playbackTime
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises the real picker, decoder, foreground notification and Android media session. */
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 29)
class BackgroundPlaybackTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun silentWave(context: Context, title: String): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, "$title.wav")
            put(MediaStore.Downloads.MIME_TYPE, "audio/wav")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values))
        try {
            // 90 seconds, mono 16-bit PCM at 8 kHz. All samples are zero.
            val bytes = 90 * 8000 * 2
            val wav = ByteBuffer.allocate(44 + bytes).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray())
                putInt(36 + bytes)
                put("WAVEfmt ".toByteArray())
                putInt(16)
                putShort(1)
                putShort(1)
                putInt(8000)
                putInt(16000)
                putShort(2)
                putShort(16)
                put("data".toByteArray())
                putInt(bytes)
            }
            checkNotNull(resolver.openOutputStream(uri)).use { it.write(wav.array()) }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return uri
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }

    @Suppress("DEPRECATION")
    private fun notificationController(context: Context): MediaController? {
        val notifications = context.getSystemService(NotificationManager::class.java).activeNotifications
        val token = notifications.firstNotNullOfOrNull {
            it.notification.extras.getParcelable<MediaSession.Token>(Notification.EXTRA_MEDIA_SESSION)
        }
        return token?.let { MediaController(context, it) }
    }

    private fun await(label: String, timeoutMs: Long = 15_000L, condition: () -> Boolean) {
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        while (!condition()) {
            check(SystemClock.elapsedRealtime() < deadline) { "Timed out waiting for $label" }
            SystemClock.sleep(150)
        }
    }

    private fun UiDevice.clickInPicker(selector: BySelector) {
        await("document picker item $selector") {
            try {
                val item = findObject(selector) ?: return@await false
                item.click()
                true
            } catch (_: StaleObjectException) {
                // DocumentsUI can rebuild the list while its storage providers initialize.
                false
            }
        }
    }

    private fun mediaKey(controller: MediaController, code: Int) {
        controller.dispatchMediaButtonEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        controller.dispatchMediaButtonEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    @Test fun pickerToScreenOffPlaybackAndMediaKeys() {
        // Screen power changes and temporary documents are for a clean emulator only.
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val app = compose.activity.application as FoxSwayApplication
        val store = app.libraryStore
        assumeTrue(store.library.value.tracks.isEmpty())
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val name = "FoxSwayQA${SystemClock.elapsedRealtime()}"
        val uri = silentWave(app, name)
        var controller: MediaController? = null
        try {
            compose.onNodeWithText("Library").performClick()
            compose.onNodeWithText("Add audio").performClick()
            // DocumentsUI does not always index a newly published download in Recents.
            val selector = By.textContains(name)
            if (!device.wait(Until.hasObject(selector), 3_000)) {
                device.clickInPicker(By.desc("Show roots"))
                device.clickInPicker(By.text("Downloads"))
            }
            device.clickInPicker(selector)
            await("persisted picker access") {
                store.library.value.tracks.any { it.title.contains(name) }
            }
            val track = store.library.value.tracks.single { it.title.contains(name) }
            assertTrue(app.contentResolver.persistedUriPermissions.any { it.uri.toString() == track.uri && it.isReadPermission })
            compose.waitForIdle()
            compose.onNodeWithText(track.title).performClick()
            await("media notification") {
                controller = notificationController(app)
                controller != null
            }
            val remote = checkNotNull(controller)
            await("initial playback") { remote.playbackState?.state == PlaybackState.STATE_PLAYING }
            val initialPss = Debug.getPss()
            device.pressHome()
            device.sleep()
            assertTrue(!device.isScreenOn)
            val screenOffAt = SystemClock.elapsedRealtime()
            // A busy emulator can decode slower than wall time. Check distinct writes
            // after screen-off and actual media progress, independently of clock speed.
            fun position() = store.bookmark.value?.positionMs ?: 0L
            val before = position()
            await("periodic background bookmark", 25_000L) { position() > before }
            val first = position()
            await("second background checkpoint", 35_000L) {
                position() > first && position() >= 19_000L
            }
            val screenOffMs = SystemClock.elapsedRealtime() - screenOffAt
            assertTrue(!device.isScreenOn)
            mediaKey(remote, KeyEvent.KEYCODE_MEDIA_PAUSE)
            await("pause from a media key") { remote.playbackState?.state == PlaybackState.STATE_PAUSED }
            val pausedAt = checkNotNull(remote.playbackState).position
            assertTrue("Position after screen off = $pausedAt", pausedAt >= 19_000L)
            remote.transportControls.seekTo(45_000L)
            await("notification seek") { (remote.playbackState?.position ?: -1L) in 44_000L..46_000L }
            mediaKey(remote, KeyEvent.KEYCODE_MEDIA_PLAY)
            await("resume from a media key") { remote.playbackState?.state == PlaybackState.STATE_PLAYING }
            // Android may extrapolate the remote position ahead of the decoder. Wait for
            // real progress on the service as well as the system media session.
            await("playback advancing after seek", 30_000L) {
                (remote.playbackState?.position ?: 0L) >= 46_000L && position() >= 46_000L
            }
            remote.transportControls.pause()
            await("saved position") {
                val paused = remote.playbackState
                paused?.state == PlaybackState.STATE_PAUSED && position() >= 46_000L &&
                    kotlin.math.abs(position() - paused.position) <= 1_000L
            }
            val restored = LibraryStore(app)
            assertEquals(track, restored.library.value.tracks.single())
            assertEquals(store.bookmark.value, restored.bookmark.value)
            assertEquals(track.uri, restored.library.value.recent.first())
            Log.i("FoxSwayQA", "screenOffMs=$screenOffMs firstSaveMs=$first pausedMs=$pausedAt " +
                "resumedMs=${store.bookmark.value?.positionMs} pssKiB=$initialPss,${Debug.getPss()}")
            device.wakeUp()
            device.executeShellCommand("wm dismiss-keyguard")
            app.startActivity(Intent(app, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            // The service checkpoint and the reconnected controller can straddle a
            // whole-second boundary. Apply the same one-second tolerance as above.
            val saved = checkNotNull(restored.bookmark.value).positionMs
            val pausedLabels = (-1..1).map { "Paused • ${playbackTime(saved + it * 1_000L)}" }
            compose.waitUntil(timeoutMillis = 30_000) {
                pausedLabels.any { compose.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }
            }
            compose.onNode(SemanticsMatcher("Mini-player") {
                it.config.getOrNull(SemanticsActions.OnClick)?.label == "Show player"
            }).performClick()
            compose.onNodeWithText("Stop playback").performScrollTo().performClick()
            await("notification and position cleared") {
                notificationController(app) == null && store.bookmark.value == null
            }
            compose.onNodeWithText("Local audio").assertIsDisplayed()
            compose.onNodeWithText("Paused •", substring = true).assertDoesNotExist()
            assertTrue(LibraryStore(app).bookmark.value == null)
        } finally {
            if (!device.isScreenOn) device.wakeUp()
            controller?.transportControls?.stop()
            store.library.value.tracks.firstOrNull { it.title.contains(name) }?.let(store::remove)
            app.contentResolver.delete(uri, null, null)
        }
    }
}
