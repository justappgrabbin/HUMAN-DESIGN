package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.engine.BaseDimension
import com.example.engine.GeneticCodonCatalog
import com.example.engine.HdAssetLoader
import com.example.engine.LetterDimension
import com.example.engine.Scanner
import com.example.engine.TwinTriggerEngine
import com.example.engine.ZodiacFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScannerTest {
    private val four = listOf(BaseDimension.MOVEMENT, BaseDimension.EVOLUTION, BaseDimension.BEING, BaseDimension.DESIGN)

    @Test
    fun theKeyMatchesAllSixtyFourGatesInTheAppsOwnTable() {
        (1..64).forEach { assertEquals(GeneticCodonCatalog.forGate(it).codon, TwinTriggerEngine.codonFor(it)) }
    }

    @Test
    fun beingFollowsTheWheelFromFortyOne() {
        val wheel = HdAssetLoader.constants(ApplicationProvider.getApplicationContext()).raveMandalaOrder.toList()
        val from = wheel.indexOf(41)
        val turned = wheel.drop(from) + wheel.take(from)
        assertEquals(listOf(41, 19, 13, 49), Scanner.wheel.take(4))
        assertEquals(turned, Scanner.wheel)
        assertEquals((1..64).toSet(), Scanner.mawangdui.toSet())
    }

    @Test
    fun hexagramComesOutAsItDidOnTheSheet() {
        assertEquals(listOf(49, 50, 5, 18, 40, 51, 57, 41), Scanner.read("HEXAGRAM", BaseDimension.MOVEMENT))
        assertEquals(listOf(55, 50, 9, 18, 40, 17, 57, 41), Scanner.read("HEXAGRAM", BaseDimension.EVOLUTION))
        assertEquals(listOf(49, 50, 9, 46, 40, 10, 46, 41), Scanner.read("HEXAGRAM", BaseDimension.BEING))
        assertEquals(listOf(41, 19, 43, 32), Scanner.read("MIND", BaseDimension.BEING))
    }

    @Test
    fun everyLetterHasAGateAndEveryWordReadsBack() {
        ('a'..'z').forEach { assertTrue("$it", Scanner.gatesOf(it).isNotEmpty()) }
        // X is T turned; B, O and U are read from where Being, Design and Space are.
        val plain = ('a'..'z').filter { it !in "xboujz" }
        for (d in four) for (w in WORDS) Scanner.read(w, d).zip(w.toList()).forEach { (g, c) ->
            assertTrue(g in Scanner.gatesOf(c))
            if (c in plain) assertEquals(c.uppercaseChar(), TwinTriggerEngine.aminoAcidFor(g))
        }
        val own = WORDS.count { w -> four.map { Scanner.read(w, it) }.toSet().size == 4 }
        println("$own of ${WORDS.size} words have a path of their own in all four")
        assertTrue(own >= WORDS.size * 9 / 10)
        ZodiacFrame.entries.forEach { assertEquals(Scanner.read("sage", LetterDimension.of(it)), Scanner.read("Sage!", it)) }
    }

    @Test
    fun theBantuCapitalsSayWhoLeadsAndTheThreeBlanksHaveTheirDimensions() {
        assertEquals(
            listOf(BaseDimension.BEING, BaseDimension.EVOLUTION, BaseDimension.MOVEMENT, BaseDimension.DESIGN, BaseDimension.SPACE),
            "BANTU".map(LetterDimension::ofCapital),
        )
        assertEquals(listOf(BaseDimension.BEING, BaseDimension.DESIGN, BaseDimension.SPACE), "bou".map { LetterDimension.of(it) })
    }

    private companion object {
        val WORDS = listOf(
            "hexagram", "matter", "energy", "light", "space", "design", "seeing", "creation", "gravity", "taste", "life", "art",
            "time", "sex", "self", "character", "spirit", "nature", "mind", "freedom",
        )
    }
}
