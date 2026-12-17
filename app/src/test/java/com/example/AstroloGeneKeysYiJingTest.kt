package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.AcgAngleType
import com.example.engine.AstroMansionTimingEngine
import com.example.engine.AstrologyEngine
import com.example.engine.BirthInput
import com.example.engine.BodyGraphAnalyzer
import com.example.engine.GeneKeysEngine
import com.example.engine.GoldenPathSequence
import com.example.engine.GoldenPathSphereId
import com.example.engine.HellenisticAndAcgReferenceEngine
import com.example.engine.YiJingEngine
import com.example.engine.ZodiacFrame
import com.example.firebase.NodeCalculationMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AstroloGeneKeysYiJingTest {

    private val ctx: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun all64GeneKeysAreCompleteAndPartnerSymmetric() {
        val keys = GeneKeysEngine.allKeys()
        assertEquals(64, keys.size)
        keys.forEach { k ->
            assertTrue("Missing shadow for ${k.key}", k.shadow.isNotBlank())
            assertTrue("Missing gift for ${k.key}", k.gift.isNotBlank())
            assertTrue("Missing siddhi for ${k.key}", k.siddhi.isNotBlank())
            assertTrue("Missing prompt for ${k.key}", k.contemplationPrompt.isNotBlank())
            val partner = GeneKeysEngine.keyForGate(k.programmingPartner)
            assertEquals("Partner symmetry broken at key ${k.key}", k.key, partner.programmingPartner)
            assertNotEquals("Key ${k.key} cannot partner itself", k.key, partner.key)
        }
    }

    @Test
    fun goldenPathAndHellenisticAndAcgEnginesCalculateCleanly() {
        val sample = BodyGraphAnalyzer.calculateChart(
            BirthInput(
                name = "Astrolo Sample",
                birthDate = "1990-06-15",
                birthTime = "14:30",
                timezoneId = "America/New_York",
                utcOffsetMinutes = -240,
                nodeMode = NodeCalculationMode.TRUE,
            ),
            ctx,
        )
        val profile = GeneKeysEngine.buildGoldenPath(sample)
        assertEquals(11, profile.spheres.size)
        assertEquals(4, profile.spheresForSequence(GoldenPathSequence.ACTIVATION).size)
        assertEquals(5, profile.spheresForSequence(GoldenPathSequence.VENUS).size)
        assertEquals(4, profile.spheresForSequence(GoldenPathSequence.PEARL).size)
        assertEquals(
            profile.bySphere(GoldenPathSphereId.LIFES_WORK).keySpec.key,
            profile.spheresForSequence(GoldenPathSequence.PEARL)[2].keySpec.key,
        )

        val wheel = AstrologyEngine.buildWheelReport(sample, context = ctx)
        val hellenistic = HellenisticAndAcgReferenceEngine.buildHellenisticReport(sample, wheel, ctx)
        assertEquals(7, hellenistic.lots.size)
        assertEquals(7, hellenistic.dignityScores.size)
        assertEquals(4, hellenistic.runeOverlays.size)
        assertTrue(hellenistic.antiscia.isNotEmpty())

        val acg = AstrologyEngine.calculateAstrocartography(sample, ctx)
        assertEquals(10, acg.planetaryLines.size)
        assertEquals(2, acg.extraLines.size) // Chiron + North Node
        assertEquals(12, HellenisticAndAcgReferenceEngine.ACG_REFERENCE.size)
        HellenisticAndAcgReferenceEngine.ACG_REFERENCE.forEach { ref ->
            assertEquals(4, ref.angleMeanings.size)
            AcgAngleType.entries.forEach { angle ->
                assertTrue(ref.angleMeanings[angle].orEmpty().isNotBlank())
            }
        }

        val mansion = AstroMansionTimingEngine.buildReport(sample, wheel, hellenistic, 2026, ctx)
        assertTrue(mansion.annualProfection.profectedHouse in 1..12)
        assertEquals(12, mansion.zodiacalReleasingSpirit.size)
        assertTrue(mansion.solarArcDirections.isNotEmpty())
        assertTrue(mansion.solarArcOffsetDeg in 0.0..360.0)
    }

    @Test
    fun yiJingStructuralTransformsMatchClassicalIdentities() {
        val qian = YiJingEngine.buildReport(1)
        assertEquals("\u4DC0", qian.primary.unicodeChar)
        assertEquals(1, qian.nuclearHexagram.number)
        assertEquals(2, qian.oppositeHexagram.number)
        assertEquals(1, qian.invertedHexagram.number)
        assertEquals(63, qian.shaoYongIndex)

        val zhun = YiJingEngine.buildReport(3)
        assertEquals(23, zhun.nuclearHexagram.number)
        assertEquals(50, zhun.oppositeHexagram.number)
        assertEquals(4, zhun.invertedHexagram.number)

        val jiji = YiJingEngine.buildReport(63)
        assertEquals(64, jiji.nuclearHexagram.number)
        assertEquals(64, jiji.oppositeHexagram.number)
        assertEquals(64, jiji.invertedHexagram.number)

        val toggledBits = YiJingEngine.toggleLineBit("111111", 1)
        assertEquals("011111", toggledBits)
        assertEquals(44, YiJingEngine.hexagramForBits(toggledBits).number)
    }
}
