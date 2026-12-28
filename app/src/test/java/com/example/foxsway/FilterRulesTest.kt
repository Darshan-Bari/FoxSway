package com.example.foxsway

import com.example.foxsway.engine.BlockedRequestCounter
import com.example.foxsway.engine.DomainRules
import com.example.foxsway.engine.FilterFile
import com.example.foxsway.engine.FilterUpdateManager
import java.io.File
import java.io.IOException
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FilterRulesTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun matchesDomainsAndRespectsMoreSpecificExceptions() {
        val rules = DomainRules.parse(sequenceOf("||Ads.example^", "@@||media.ads.example^", "||scdn.co^"))
        assertTrue(rules.blocks("ads.example"))
        assertTrue(rules.blocks("CDN.ads.example."))
        assertFalse(rules.blocks("notads.example"))
        assertFalse(rules.blocks("media.ads.example"))
        assertFalse(rules.blocks("sub.media.ads.example"))
        assertFalse(rules.blocks("audio-fa.scdn.co"))
    }

    @Test fun ignoresUnsupportedSyntaxInsteadOfBroadeningIt() {
        val rules = DomainRules.parse(sequenceOf(
            "||example.org^\$third-party", "||example.org/ad.png", "||*.example.org^",
            "example.org##.ad", "||-bad.test^", "||bad..test^", "||com^",
            "!#if env_firefox", "||only.test^", "!#else", "||other.test^", "!#endif",
            "||ok.test^", "@@||ok.test^\$image",
        ))
        assertEquals(setOf("ok.test"), rules.blocked)
        assertTrue(rules.allowed.isEmpty())
    }

    @Test fun invalidUpdateKeepsLastGoodFileAndCanBeRetried() {
        val file = temp.newFile()
        FilterFile.install(file, "||first.test^".byteInputStream())
        assertThrows(IOException::class.java) {
            FilterFile.install(file, "<html>Bad download</html>".byteInputStream())
        }
        assertTrue(FilterFile.read(file).blocks("first.test"))
        FilterFile.install(file, "||second.test^".byteInputStream())
        assertEquals(setOf("second.test"), FilterFile.read(file).blocked)
    }

    @Test fun oversizedUpdateLeavesNoPartialFile() {
        val file = File(temp.root, "list")
        assertThrows(IOException::class.java) {
            FilterFile.install(file, ByteArray(8 * 1024 * 1024 + 1).inputStream())
        }
        assertTrue(temp.root.listFiles()!!.isEmpty())
    }

    @Test fun restoresValidListsIndependently() = runBlocking {
        temp.newFile("easylist.txt").writeText("||restored.example^")
        temp.newFile("easyprivacy.txt").writeText("invalid")
        var active = emptyList<DomainRules>()
        val manager = FilterUpdateManager(temp.root, { active = it.toList() })
        manager.restore()
        assertTrue(active.single().blocks("restored.example"))
        assertTrue(manager.status.value.lastUpdate > 0)
    }

    @Test fun partialRefreshKeepsPreviousRulesAndPublishesSuccesses() = runBlocking {
        temp.newFile("easyprivacy.txt").writeText("||old.example^")
        var active = emptySet<String>()
        val manager = FilterUpdateManager(temp.root, { rules ->
            active = rules.flatMap { it.blocked }.toSet()
        }) { _, file ->
            if (file.name == "easyprivacy.txt") throw IOException("Unavailable")
            FilterFile.install(file, "||new.example^".byteInputStream())
        }

        manager.restore()
        manager.updateFilters()

        assertEquals(setOf("old.example", "new.example"), active)
        assertEquals(listOf("EasyPrivacy"), manager.status.value.failed)
        assertFalse(manager.status.value.updating)
    }

    @Test fun allSourcesFailWithoutChangingLastSuccessOrExistingRules() = runBlocking {
        temp.newFile("easylist.txt").writeText("||good.test^")
        var active = emptyList<DomainRules>()
        val manager = FilterUpdateManager(temp.root, { active = it.toList() }) { _, _ -> throw IOException() }
        manager.restore()
        val previous = manager.status.value.lastUpdate
        manager.updateFilters()
        assertEquals(previous, manager.status.value.lastUpdate)
        assertTrue(active.single().blocks("good.test"))
        assertEquals(3, manager.status.value.failed?.size)
        assertFalse(manager.status.value.updating)
    }

    @Test fun batchesOnceThenFlushesRemainingRequests() {
        val saves = mutableListOf<Long>()
        val counter = BlockedRequestCounter(100) { saves.add(it) }
        for (n in 0..21) {
            assertEquals(n.toLong(), counter.session.value)
            assertEquals(100L + n, counter.total)
            if (n < 21) counter.record()
        }
        assertEquals(listOf(110L, 120L), saves)
        counter.flush()
        counter.flush()
        assertEquals(listOf(110L, 120L, 121L), saves)
        val restarted = BlockedRequestCounter(saves.last()) {}
        assertEquals(121L, restarted.total)
        assertEquals(0L, restarted.session.value)
    }

    @Test fun concurrentCallbacksNeverLoseOrDuplicateARequest() {
        var saved = 0L
        val counter = BlockedRequestCounter(0) { saved = it }
        List(8) { thread { repeat(501) { counter.record() } } }.forEach { it.join() }
        counter.flush()
        assertEquals(4008L, saved)
        assertEquals(saved, counter.total)
    }
}
