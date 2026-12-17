package com.example

import com.example.engine.BeerProbabilityEngine
import com.example.engine.BeerProblemId
import com.example.engine.BirthInput
import com.example.engine.BodyGraphAnalyzer
import com.example.engine.NeuroWeaverEngine
import com.example.engine.NeuroWeaverLens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NeuroWeaverBeerUnitTest {

    private val ctx by lazy { RuntimeEnvironment.getApplication() }

    private val sampleInput = BirthInput(
        name = "Test Explorer",
        birthDate = "1992-08-14",
        birthTime = "09:15",
        timezoneId = "America/Los_Angeles",
        utcOffsetMinutes = -420,
        latitudeDeg = 34.0522,
        longitudeDeg = -118.2437,
        placeLabel = "Los Angeles, CA",
    )

    @Test
    fun neuroweaver_produces_four_vectors_and_two_layer_protocol() {
        val sampleChart = BodyGraphAnalyzer.calculateChart(sampleInput, ctx)
        val out = NeuroWeaverEngine.weave(
            chart = sampleChart,
            lens = NeuroWeaverLens.CONSCIOUSNESS_WITNESS,
            inquiry = "How do I filter signal from noisy external urgency?",
            depthLevel = 4,
        )
        assertEquals(4, out.boundaryVectors.size)
        assertEquals(4, out.recursiveLoop.size)
        assertTrue(out.layer1PrePrompt.contains("LAYER 1"))
        assertTrue(out.layer2PlatformingPrompt.contains("LAYER 2"))
        assertTrue(out.layer2PlatformingPrompt.contains(sampleChart.authority.name))
        assertTrue(out.compositeCoherence in 45..100)
    }

    @Test
    fun beer_monte_carlo_converges_near_analytical_values() {
        val monty = BeerProbabilityEngine.simulate(BeerProblemId.MONTY_HALL_N_DOOR, trials = 3000, seed = 42)
        assertTrue("Expected ~0.667, got ${monty.empiricalValue}", abs(monty.empiricalValue - (2.0 / 3.0)) < 0.04)
        assertTrue(monty.convergenceTrace.size >= 10)

        val sec = BeerProbabilityEngine.simulate(BeerProblemId.SECRETARY_STOPPING, trials = 2500, seed = 42)
        assertTrue("Expected ~0.368, got ${sec.empiricalValue}", abs(sec.empiricalValue - (1.0 / kotlin.math.E)) < 0.05)

        val coupon = BeerProbabilityEngine.simulate(BeerProblemId.COUPON_COLLECTOR_64, trials = 600, seed = 42)
        assertTrue("Expected ~303.6 draws, got ${coupon.empiricalValue}", abs(coupon.empiricalValue - 303.6) < 25.0)
    }
}
