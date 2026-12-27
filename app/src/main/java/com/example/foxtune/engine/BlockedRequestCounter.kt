package com.example.foxtune.engine

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Keep one immutable baseline even after persisting a batch of requests. */
class BlockedRequestCounter(private val baseline: Long, private val persist: (Long) -> Unit) {
    private val count = MutableStateFlow(0L)
    val session = count.asStateFlow()
    private var saved = 0L
    val total: Long get() = baseline + count.value

    @Synchronized
    fun record() {
        count.value++
        if (count.value - saved >= 10) flush()
    }

    @Synchronized
    fun flush() {
        if (count.value != saved) {
            persist(total)
            saved = count.value
        }
    }
}
