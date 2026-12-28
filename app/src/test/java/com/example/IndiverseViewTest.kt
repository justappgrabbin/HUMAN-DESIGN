package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.BirthInput
import com.example.engine.IndiverseDimension
import com.example.engine.IndiverseView
import com.example.engine.Mesh
import com.example.engine.PieceRelation
import com.example.engine.TwinTraitEngine
import com.example.engine.TwinTriggerEngine
import com.example.engine.ZodiacFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IndiverseViewTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private fun everywhere(lines: String): Map<ZodiacFrame, Int> =
        ZodiacFrame.entries.associateWith { TwinTriggerEngine.gateOfLines(lines) }

    @Test
    fun theSameHouseIsFoundWhereItWasBuilt() {
        val v = IndiverseView.visit(everywhere("101101"), everywhere("101101"))
        v.dimensions.forEach { d ->
            assertTrue(d.mesh.meshes && d.mesh.kind == Mesh.Kind.RESONANCE && d.mesh.strength == 1.0)
            d.pieces.forEach { assertEquals(PieceRelation.SAME_PLACE, it.relation); assertEquals(it.builtAt, it.foundAt) }
        }
    }

    @Test
    fun aHouseThatIsTheOppositeIsTurnedRightOver() {
        val v = IndiverseView.visit(everywhere("110100"), everywhere("001011"))
        v.dimensions.forEach { d ->
            assertEquals(Mesh.Kind.HARMONY, d.mesh.kind)
            assertEquals(1.0, d.mesh.strength, 0.0)
            // the roof is on the ground and the door is opposite
            d.pieces.forEach { assertEquals(7 - it.line, it.foundAt) }
        }
    }

    @Test
    fun whereNothingMeshesNothingCanBeLocated() {
        // three lines agree and three differ
        val v = IndiverseView.visit(everywhere("111111"), everywhere("111000"))
        v.dimensions.forEach { d ->
            assertTrue(!d.mesh.meshes)
            d.pieces.forEach { assertEquals(PieceRelation.NOT_FOUND, it.relation); assertNull(it.foundAt) }
        }
    }

    @Test
    fun everyPieceAlwaysHasItsOwnPlaceAndTheMeshCanBeTracedBack() {
        val gates = 1..64
        for (h in gates) for (g in gates) {
            val host = everywhere(TwinTriggerEngine.linesOfGate(h))
            val visitor = everywhere(TwinTriggerEngine.linesOfGate(g))
            val d = IndiverseView.visit(host, visitor).of(IndiverseDimension.BEING)
            val mesh = Mesh.of(TwinTriggerEngine.linesOfGate(g), TwinTriggerEngine.linesOfGate(h))
            assertEquals(mesh, d.mesh)
            val found = d.pieces.mapNotNull { it.foundAt }
            if (mesh.meshes) {
                assertEquals((1..6).toSet(), found.toSet()) // a permutation: none shares a place, none is lost
                // the pieces that agree have not moved
                d.pieces.filter { it.line !in mesh.differs }.forEach { assertEquals(it.line, it.foundAt) }
                // the ones that differ keep their own set of places
                assertEquals(mesh.differs, d.pieces.filter { it.line in mesh.differs }.mapNotNull { it.foundAt }.toSet())
            } else {
                assertTrue(found.isEmpty())
            }
        }
    }

    @Test
    fun spaceIsWhatMostOfTheFourSayAndTheBodyDecidesATie() {
        val gates = mapOf(
            ZodiacFrame.TROPICAL to TwinTriggerEngine.gateOfLines("101010"),
            ZodiacFrame.DRACONIC_MEAN to TwinTriggerEngine.gateOfLines("101010"),
            ZodiacFrame.DRACONIC_TRUE to TwinTriggerEngine.gateOfLines("111000"),
            ZodiacFrame.SIDEREAL_FAGAN to TwinTriggerEngine.gateOfLines("000111"),
        )
        // lines 1, 3 and 5 are whole in three of the four, and lines 2, 4 and 6 are broken in three of the four
        assertEquals("101010", IndiverseView.whole(gates))
        val tie = mapOf(
            ZodiacFrame.TROPICAL to TwinTriggerEngine.gateOfLines("111111"),
            ZodiacFrame.DRACONIC_MEAN to TwinTriggerEngine.gateOfLines("111111"),
            ZodiacFrame.DRACONIC_TRUE to TwinTriggerEngine.gateOfLines("000000"),
            ZodiacFrame.SIDEREAL_FAGAN to TwinTriggerEngine.gateOfLines("000000"),
        )
        assertEquals("111111", IndiverseView.whole(tie)) // two and two: the one on the body stands
    }

    @Test
    fun theOrderWhoeverIsLeadingReadsThemIsKept() {
        val host = everywhere("100110")
        val visitor = everywhere("110011")
        val a = IndiverseView.visit(host, visitor)
        val b = IndiverseView.visit(host, visitor, IndiverseView.BEING_FIRST)
        assertEquals(listOf("Movement", "Evolution", "Being", "Design", "Space"), a.dimensions.map { it.dimension.title })
        assertEquals(listOf("Being", "Movement", "Space", "Design", "Evolution"), b.dimensions.map { it.dimension.title })
        // the order changes what comes first and nothing else
        IndiverseDimension.entries.forEach { assertEquals(a.of(it), b.of(it)) }
    }

    @Test
    fun twoRealPeopleAreSeenDifferentlyAndAPersonIsAtHomeInTheirOwnHouse() {
        val alice = TwinTraitEngine.fromBirth(BirthInput("Alice", "1990-06-15", "14:30", "America/New_York", -240), ctx)
        val bob = TwinTraitEngine.fromBirth(BirthInput("Bob", "1988-10-09", "20:30", "Asia/Shanghai", 480), ctx)
        val home = IndiverseView.visit(alice, alice)
        home.dimensions.forEach { d -> assertTrue(d.pieces.all { it.relation == PieceRelation.SAME_PLACE }) }
        val away = IndiverseView.visit(alice, bob)
        assertNotEquals(home, away)
        // from the other side it is not the same walk: the host persists and the visitor's view is their own
        val back = IndiverseView.visit(bob, alice)
        assertEquals(away.of(IndiverseDimension.BEING).mesh.differs, back.of(IndiverseDimension.BEING).mesh.differs)
        assertEquals(alice.frame(ZodiacFrame.TROPICAL).chart.personalityActivations.first { it.body.name == "SUN" }.gate,
            away.of(IndiverseDimension.BEING).hostGate)
    }
}
