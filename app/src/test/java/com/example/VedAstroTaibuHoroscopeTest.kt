package com.example

import com.example.engine.AstrologyEngine
import com.example.engine.BirthInput
import com.example.engine.BodyGraphAnalyzer
import com.example.engine.DailyHoroscopeEngine
import com.example.engine.EphemerisEngine
import com.example.engine.TaibuBaZiEngine
import com.example.engine.VedAstroExtensionsEngine
import com.example.engine.ZodiacFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VedAstroTaibuHoroscopeTest {

    private val ctx by lazy { RuntimeEnvironment.getApplication() }

    private val sampleInput = BirthInput(
        name = "Sample",
        birthDate = "1990-05-15",
        birthTime = "14:22",
        timezoneId = "America/New_York",
        utcOffsetMinutes = -240,
        latitudeDeg = 40.7128,
        longitudeDeg = -74.0060,
        placeLabel = "New York, NY",
    )

    private val partnerInput = BirthInput(
        name = "Partner",
        birthDate = "1992-11-08",
        birthTime = "09:15",
        timezoneId = "UTC",
        utcOffsetMinutes = 0,
        latitudeDeg = 51.5074,
        longitudeDeg = -0.1278,
        placeLabel = "London, UK",
    )

    @Test
    fun vedastro_panchanga_sav337_and_ashtakoota_match_are_exact() {
        val chartA = BodyGraphAnalyzer.calculateChart(sampleInput, ctx)
        val chartB = BodyGraphAnalyzer.calculateChart(partnerInput, ctx)
        val jyotish = AstrologyEngine.calculateJyotishComparison(chartA, context = ctx)
        val panchanga = VedAstroExtensionsEngine.calculatePanchanga(jyotish, chartA.birthJdUt, chartA.input.utcOffsetMinutes)
        assertTrue(panchanga.tithiNumber in 1..30)
        assertEquals(3, panchanga.muhurthaWindows.size)
        assertTrue(panchanga.nakshatraName.isNotBlank())

        val sav = VedAstroExtensionsEngine.calculateAshtakavarga(jyotish)
        assertEquals(12, sav.entries.size)
        assertEquals(337, sav.totalSavBindus)
        assertEquals(337, sav.grahaTotals.values.sum())

        val match = VedAstroExtensionsEngine.calculateAshtakootaMatch(chartA, chartB, ctx)
        assertEquals(8, match.kootas.size)
        assertEquals(36.0, match.maxTotalScore, 0.001)
        assertTrue(match.totalScore in 0.0..36.0)
    }

    @Test
    fun taibu_bazi_4pillars_meihua_and_liuren_are_deterministic() {
        val chart = BodyGraphAnalyzer.calculateChart(sampleInput, ctx)
        val baZi = TaibuBaZiEngine.calculateBaZiChart(chart)
        assertEquals(4, baZi.pillars.size)
        assertEquals(1990, baZi.baZiSolarYear)
        // 1990 is Geng-Wu (Horse)
        assertEquals("Horse", baZi.zodiacAnimal)
        assertEquals("庚", baZi.pillars[0].stem.hanzi)
        assertEquals("午", baZi.pillars[0].branch.hanzi)
        assertEquals(5, baZi.wuXingShares.size)

        // Verify known Day Pillar anchor: 2024-01-01 = Jia-Zi (甲子)
        val anchor2024 = BodyGraphAnalyzer.calculateChart(
            sampleInput.copy(birthDate = "2024-01-01", birthTime = "12:00"),
            ctx,
        )
        val b2024 = TaibuBaZiEngine.calculateBaZiChart(anchor2024)
        assertEquals("甲子", b2024.pillars[2].hanziPair)

        val meihua = TaibuBaZiEngine.castMeihuaYishu(5, 8, 11)
        assertTrue(meihua.movingLine in 1..6)
        assertTrue(meihua.tiYongVerdict.isNotBlank())
        assertTrue(meihua.primaryHexagram.number in 1..64)

        val liuren = TaibuBaZiEngine.castXiaoLiuren(4, 18, 7)
        assertEquals(6, liuren.allPalaces.size)
        assertTrue(liuren.finalPalace.englishTitle.isNotBlank())
    }

    @Test
    fun daily_horoscope_and_zodiac_compatibility_produce_grounded_scores() {
        val chartA = BodyGraphAnalyzer.calculateChart(sampleInput, ctx)
        val chartB = BodyGraphAnalyzer.calculateChart(partnerInput, ctx)

        val horoscope = DailyHoroscopeEngine.buildDailyHoroscope(chartA, Instant.parse("2026-06-15T12:00:00Z"), ctx)
        assertEquals(12, horoscope.signPulses.size)
        assertEquals(4, horoscope.cosmicMeters.size)
        assertTrue(horoscope.overallVibeScore in 1..100)
        assertTrue(horoscope.sunSign.contains("Taurus"))

        val compat = DailyHoroscopeEngine.buildZodiacCompatibility(chartA, chartB, ctx)
        assertTrue(compat.compatibilityScore in 1..100)
        assertEquals(4, compat.categoryScores.size)
        assertTrue(compat.topCrossAspects.isNotEmpty())
    }
}
