package com.example.foxsway.service

/**
 * Coalesce position samples on the main thread. Android advances the displayed time from
 * the sample's elapsed-realtime timestamp and playback rate between updates.
 */
internal class PlaybackPositionUpdates(
    private val clock: () -> Long,
    private val schedule: (Runnable, Long) -> Unit,
    private val cancel: (Runnable) -> Unit,
    private val publish: (Long) -> Unit,
) : Runnable {
    private var sampleTime = 0L
    private var nextUpdate = 0L
    private var pending = false

    fun changed() {
        sampleTime = clock()
        if (pending) return
        val delay = nextUpdate - sampleTime
        if (delay <= 0) {
            run()
        } else {
            pending = true
            schedule(this, delay)
        }
    }

    override fun run() {
        pending = false
        nextUpdate = clock() + INTERVAL_MS
        publish(sampleTime)
    }

    // A play, pause, track change or shutdown supersedes any queued position sample.
    fun reset() {
        if (pending) cancel(this)
        pending = false
        nextUpdate = 0L
    }

    private companion object {
        const val INTERVAL_MS = 200L
    }
}
