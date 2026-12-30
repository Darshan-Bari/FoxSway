package com.example.foxsway

import com.example.foxsway.service.PlaybackPositionUpdates
import org.junit.Assert.*
import org.junit.Test

class PlaybackPositionUpdatesTest {
    private var time = 0L
    private var scheduled: Runnable? = null
    private var due = 0L
    private val published = mutableListOf<Long>()
    private val updates = PlaybackPositionUpdates(
        clock = { time },
        schedule = { task, delay ->
            assertNull("Only one callback should be queued", scheduled)
            scheduled = task
            due = time + delay
        },
        cancel = { task ->
            assertSame(task, scheduled)
            scheduled = null
        },
        publish = { published.add(it) },
    )

    private fun advanceTo(now: Long) {
        time = now
        if (time >= due) {
            val task = scheduled
            scheduled = null
            task?.run()
        }
    }

    @Test fun continuousScrubbingPublishesAtMostFiveTimesPerSecondAndKeepsFinalSample() {
        for (ms in 0L until 1_000L step 8) {
            advanceTo(ms)
            updates.changed()
        }
        assertEquals(listOf(0L, 192L, 392L, 592L, 792L), published)
        advanceTo(1_000)
        assertEquals(992L, published.last())
        assertNull(scheduled)
    }

    @Test fun stateChangeDiscardsQueuedSampleAndResumesImmediately() {
        updates.changed()
        advanceTo(50)
        updates.changed()
        updates.reset()
        advanceTo(80)
        updates.changed()
        advanceTo(250)
        assertEquals(listOf(0L, 80L), published)
        assertNull(scheduled)
    }

    @Test fun isolatedSeeksHaveNoDelay() {
        updates.changed()
        advanceTo(2_000)
        updates.changed()
        assertEquals(listOf(0L, 2_000L), published)
        assertNull(scheduled)
    }
}
