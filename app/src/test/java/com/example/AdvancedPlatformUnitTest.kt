package com.example

import com.example.engine.AspectConfig
import com.example.engine.AstrologyEngine
import com.example.engine.AutoMindSearchEngine
import com.example.engine.BirthInput
import com.example.engine.BodyGraphAnalyzer
import com.example.engine.CenterId
import com.example.engine.CyclesAndEphemerisEngine
import com.example.engine.DecisionAndCultivationEngine
import com.example.engine.DesignOfFormSpecies
import com.example.engine.DreamRaveEngine
import com.example.engine.EphemerisEngine
import com.example.engine.GeneticCodonCatalog
import com.example.engine.GroupAndFormsEngine
import com.example.engine.HouseSystem
import com.example.engine.LineMechanicsEngine
import com.example.engine.MatterSimParams
import com.example.engine.PlanetBody
import com.example.engine.ProgrammableMatterEngine
import com.example.engine.VariablesEngine
import com.example.engine.ZodiacFrame
import com.example.firebase.AiConsultationRequest
import com.example.firebase.ConsultationMessage
import com.example.firebase.LocalSynthesisAiRepository
import com.example.firebase.NodeCalculationMode
import com.example.firebase.StudyReferenceDoc
import com.example.ui.viewmodel.ConsultantMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class AdvancedPlatformUnitTest {

    private fun sampleInput(
        name: String = "Test Subject",
        date: String = "1988-10-09",
        time: String = "09:15",
        tz: String = "America/New_York",
        offsetMin: Int = -240,
        lat: Double = 40.7128,
        lon: Double = -74.0060,
    ) = BirthInput(
        name = name,
        birthDate = date,
        birthTime = time,
        timezoneId = tz,
        utcOffsetMinutes = offsetMin,
        uncertaintyMinutes = 0,
        nodeMode = NodeCalculationMode.TRUE,
        placeLabel = "New York, NY",
        latitudeDeg = lat,
        longitudeDeg = lon,
    )

    @Test
    fun variables_phs_and_rave_psych_complete() {
        val chart = BodyGraphAnalyzer.calculateChart(sampleInput(), context = null)
        val report = VariablesEngine.buildReport(chart)

        assertTrue(report.code.matches(Regex("^P[LR]{2} D[LR]{2}$")))
        assertEquals(16, VariablesEngine.all16Profiles().size)
        assertTrue(report.medicalDisclaimer.contains("NOT medical advice"))

        // 6 determinations, 6 cognitions, 6 environments, 6 motivations & transference pairs, 6 perspectives
        for (c in 1..6) {
            for (t in 1..6) {
                val det = VariablesEngine.determinationFor(c, t)
                val env = VariablesEngine.environmentFor(c, t)
                val cog = VariablesEngine.cognitionFor(t)
                val mot = VariablesEngine.motivationFor(c, t)
                val pers = VariablesEngine.perspectiveFor(c, t)
                assertTrue(det.name.isNotBlank() && det.activeCondition.isNotBlank())
                assertTrue(env.name.isNotBlank() && env.activeOrientation.isNotBlank())
                assertTrue(cog.name.isNotBlank())
                assertTrue(mot.transferenceColor in 1..6 && mot.transferenceColor != c)
                assertTrue(pers.distractionColor in 1..6 && pers.distractionColor != c)
            }
        }
        for (b in 1..5) {
            val baseSpec = VariablesEngine.baseOrientationFor(b)
            assertTrue(baseSpec.establishedTeaching.isNotBlank())
            assertTrue(baseSpec.unresolvedNote.isNotBlank())
        }
    }

    @Test
    fun line_mechanics_384_and_codons_complete() {
        val chart = BodyGraphAnalyzer.calculateChart(sampleInput(), context = null)
        var totalLines = 0
        val allGodheadGates = mutableSetOf<Int>()

        for (gate in 1..64) {
            val report = LineMechanicsEngine.inspectGate(gate, chart, context = null)
            assertEquals(6, report.lines.size)
            totalLines += report.lines.size
            assertTrue(report.codonInfo.codon.length == 3)
            assertTrue(report.codonInfo.aminoAcid.isNotBlank())
        }
        assertEquals(384, totalLines)

        assertEquals(16, GeneticCodonCatalog.GODHEADS.size)
        GeneticCodonCatalog.GODHEADS.forEach { g ->
            assertEquals(4, g.gates.size)
            allGodheadGates += g.gates
        }
        assertEquals((1..64).toSet(), allGodheadGates)

        // Fixing resolution returns valid symbol/state
        val act = chart.personalityActivations.first()
        val fixing = LineMechanicsEngine.resolveFixing(chart, act.gate, act.line, act.body, context = null)
        assertTrue(fixing.title.isNotBlank())
    }

    @Test
    fun astrology_houses_polar_fallback_relocation_acg_and_jyotish() {
        val chart = BodyGraphAnalyzer.calculateChart(sampleInput(), context = null)

        HouseSystem.entries.forEach { sys ->
            val wheel = AstrologyEngine.buildWheelReport(chart, sys, AspectConfig(includeMinor = true), context = null)
            assertEquals(12, wheel.houseCuspsDeg.size)
            assertTrue(wheel.placements.size >= 14)
            assertNotNull(wheel.chironDeg)
            assertTrue(wheel.aspects.isNotEmpty())
        }

        // Polar fallback advisory when latitude is inside polar circle under Placidus
        val polarWheel = AstrologyEngine.buildWheelReport(
            chart = chart,
            houseSystem = HouseSystem.PLACIDUS,
            overrideLatDeg = 72.0,
            overrideLonDeg = 25.0,
            overridePlaceLabel = "Arctic",
            context = null,
        )
        assertNotEquals(HouseSystem.PLACIDUS, polarWheel.effectiveHouseSystem)
        assertNotNull(polarWheel.polarFallbackAdvisory)

        // Relocation shifts Ascendant / MC across cities
        val tokyoWheel = AstrologyEngine.buildWheelReport(
            chart = chart,
            houseSystem = HouseSystem.PLACIDUS,
            overrideLatDeg = 35.6762,
            overrideLonDeg = 139.6503,
            overridePlaceLabel = "Tokyo",
            context = null,
        )
        val nyWheel = AstrologyEngine.buildWheelReport(chart, HouseSystem.PLACIDUS, context = null)
        assertTrue(kotlin.math.abs(tokyoWheel.ascendantDeg - nyWheel.ascendantDeg) > 10.0)

        val acg = AstrologyEngine.calculateAstrocartography(chart, context = null)
        assertEquals(10, acg.planetaryLines.size)
        assertTrue(acg.cityResonances.isNotEmpty())

        val jyotish = AstrologyEngine.calculateJyotishComparison(chart, context = null)
        assertTrue(jyotish.ayanamsaDeg in 22.0..26.0)
        assertEquals(9, jyotish.dashaTimeline.size)
        assertTrue(jyotish.nonEquivalenceNotice.contains("Lahiri"))

        // Frames stay explicit and distinct
        val faganChart = BodyGraphAnalyzer.calculateChartInFrame(sampleInput(), ZodiacFrame.SIDEREAL_FAGAN, context = null)
        assertEquals(ZodiacFrame.SIDEREAL_FAGAN, faganChart.zodiacFrame)
        val pSunTrop = chart.personalityActivations.first { it.body == PlanetBody.SUN }.lonDeg
        val pSunFagan = faganChart.personalityActivations.first { it.body == PlanetBody.SUN }.lonDeg
        assertTrue(kotlin.math.abs(EphemerisEngine.signedAngleDiff(pSunTrop, pSunFagan)) > 20.0)
    }

    @Test
    fun dreamrave_penta_wa_and_forms_mechanics() {
        val chartA = BodyGraphAnalyzer.calculateChart(sampleInput("Alice", "1988-10-09", "09:15"), context = null)
        val chartB = BodyGraphAnalyzer.calculateChart(sampleInput("Bob", "1991-03-22", "18:40"), context = null)
        val chartC = BodyGraphAnalyzer.calculateChart(sampleInput("Cara", "1984-07-14", "04:05"), context = null)

        val dream = DreamRaveEngine.analyzeChart(chartA, Instant.now(), context = null)
        assertTrue(dream.activeCenters.all { it in DreamRaveEngine.DREAM_CENTERS })
        assertTrue(dream.activeGates.all { it in DreamRaveEngine.DREAM_GATES })
        assertTrue(dream.inactiveWakingCenters.all { it in DreamRaveEngine.OFFLINE_CENTERS })
        assertEquals(
            DreamRaveEngine.OFFLINE_CENTERS.filter { chartA.definedCenters.contains(it) },
            dream.inactiveWakingCenters,
        )

        val penta2 = GroupAndFormsEngine.analyzePenta(listOf(chartA, chartB), isBusinessBg5 = true)
        val penta3 = GroupAndFormsEngine.analyzePenta(listOf(chartA, chartB, chartC), isBusinessBg5 = true)
        assertEquals(6, penta3.slots.size)
        assertFalse(penta2.isTruePentaSize)
        assertTrue(penta3.isTruePentaSize)

        val wa = GroupAndFormsEngine.analyzeWa(listOf(chartA, chartB, chartC), isBusiness = true)
        assertEquals(3, wa.participantCount)

        DesignOfFormSpecies.entries.forEach { species ->
            val form = GroupAndFormsEngine.analyzeForm(chartA, species, context = null)
            assertTrue(form.activeGatesInForm.all { it in species.relevantGates })
        }
    }

    @Test
    fun extended_cycles_and_reflector_lunar_tracker() {
        val chart = BodyGraphAnalyzer.calculateChart(sampleInput(), context = null)
        val cycles = CyclesAndEphemerisEngine.computeExtendedCycles(chart, 2026, Instant.parse("2026-06-15T12:00:00Z"), context = null)
        assertEquals(2026, cycles.hdNewYearYear)
        assertTrue(cycles.hdNewYearUtc.startsWith("2026-01-"))
        assertTrue(cycles.lunarPhasesAndEclipses.isNotEmpty())
        assertTrue(cycles.ephemerisTransitions.isNotEmpty())
        assertTrue(cycles.globalCycleContext.shift2027Contrast.contains("2027"))

        val refCycle = CyclesAndEphemerisEngine.buildReflectorLunarCycle(chart, Instant.parse("2026-06-15T12:00:00Z"), context = null)
        assertEquals(29, refCycle.days.size)
    }

    @Test
    fun automind_matter_bm25_and_decision_cultivation() {
        val chart = BodyGraphAnalyzer.calculateChart(sampleInput(), context = null)

        // Hanakata 24x24 programmable matter
        val topo = ProgrammableMatterEngine.loadTopology(context = null)
        assertEquals(24, topo.gridSizeL)
        assertEquals(576, topo.particleCount)
        assertEquals(144, topo.puckerIndices.size)

        val sim = ProgrammableMatterEngine.simulate(MatterSimParams(steps = 45), context = null)
        assertEquals(144, sim.puckerGrid12x12.size)
        assertFalse(sim.energyPerParticle.isNaN())
        assertTrue(sim.energyPerParticle.isFinite())

        val matterSearch = ProgrammableMatterEngine.searchSheetForIssue("antiferro checkerboard order", context = null)
        assertTrue(matterSearch.trials.size >= 7)
        assertNotNull(matterSearch.bestTrial)

        // Deterministic BM25 corpus (338 papers + 150 techniques) + 6-dimension evaluator
        val corpus = AutoMindSearchEngine.loadStaticCorpus(context = null)
        assertEquals(488, corpus.size)
        val quotes = AutoMindSearchEngine.searchBm25("graph neural network time series", context = null)
        assertTrue(quotes.isNotEmpty())
        quotes.forEach { q ->
            val src = corpus.first { it.id == q.docId }
            assertTrue(src.fullText.isNotEmpty() && q.verbatimExcerpt.isNotBlank())
        }

        val badEval = AutoMindSearchEngine.evaluateSixDimensions(
            "You must always do this guaranteed path.",
            "Never try the opposite because it is fatal.",
            "Feel better.",
            "unknown",
            chart,
            "career choice",
        )
        assertTrue(badEval.flaggedPrescriptiveWords.isNotEmpty())
        assertTrue(badEval.neutrality < 80)

        val adaptive = AutoMindSearchEngine.runAdaptiveSearch("time-series sleep rhythm", chart, context = null)
        assertEquals(5, adaptive.candidates.size)
        assertTrue(adaptive.winningCandidate.evaluation.overallScore >= 60)

        // Decision Cabinet & Stellar Lab
        assertEquals(10, DecisionAndCultivationEngine.ADVISORS.size)
        assertEquals(7, DecisionAndCultivationEngine.STELLAR_SYSTEMS.size)
        val dMap = DecisionAndCultivationEngine.buildDecisionMap(
            "Role shift", "Considering move vs staying", "Accept remote role", "Stay current lead",
            setOf("analyst", "munger", "hd_strategist"), chart,
        )
        assertEquals(3, dMap.advisorNotes.size)
        assertTrue(dMap.neutralNextExperiment.contains("A/B Test"))
    }

    @Test
    fun local_synthesis_consultant_and_30day_ephemeris() = runBlocking {
        val trop = BodyGraphAnalyzer.calculateChartInFrame(sampleInput(), ZodiacFrame.TROPICAL, context = null)
        val fagan = BodyGraphAnalyzer.calculateChartInFrame(sampleInput(), ZodiacFrame.SIDEREAL_FAGAN, context = null)
        val drac = BodyGraphAnalyzer.calculateChartInFrame(sampleInput(), ZodiacFrame.DRACONIC_MEAN, context = null)

        val repo = LocalSynthesisAiRepository(appContext = null)
        assertFalse(repo.isPlaceholderMode)

        val gateNum = trop.personalityActivations.first().gate
        val attached = StudyReferenceDoc(
            id = "doc_1",
            title = "Embodied Clarity Notes",
            mimeType = "text/plain",
            storedFileName = "doc_1.txt",
            textContent = "Somatic clarity emerges after sleeping on an emotional wave rather than rushing.",
            byteSize = 84L,
            enabled = true,
            addedAtMs = 1_700_000_000_000L,
        )
        val req = AiConsultationRequest(
            mode = ConsultantMode.CHART_READER,
            chart = trop,
            frameCharts = mapOf(
                ZodiacFrame.TROPICAL to trop,
                ZodiacFrame.SIDEREAL_FAGAN to fagan,
                ZodiacFrame.DRACONIC_MEAN to drac,
            ),
            progression = null,
            activeManual = null,
            claims = emptyList(),
            history = emptyList(),
            userMessage = "Inspect Gate $gateNum and compare Tropical vs Fagan and Draconic Mean with sleep clarity",
            attachedDocTitles = listOf(attached.title),
            attachedDocs = listOf(attached),
        )
        val reply = repo.streamConsultation(req).first()
        assertFalse(reply.contains("Sample Response", ignoreCase = true))
        assertFalse(reply.contains("requires Firebase", ignoreCase = true))
        assertTrue(reply.contains("Gate $gateNum"))
        assertTrue(reply.contains("Tropical"))
        assertTrue(reply.contains("Embodied Clarity Notes"))

        val mimoTurn2 = repo.streamConsultation(
            req.copy(
                mode = ConsultantMode.MIMO_INTERVIEW,
                history = listOf(
                    ConsultationMessage(id = "m1", role = "user", content = "I feel scattered about next career step"),
                    ConsultationMessage(id = "m2", role = "assistant", content = "Let's test one observation"),
                ),
                userMessage = "More energy in small team design sprints",
            ),
        ).first()
        assertTrue(mimoTurn2.contains("Stage 2"))

        val manual = repo.synthesizeSelfManual(
            chart = trop,
            nextVersion = 2,
            transcript = "USER: I need sustainable focus and quiet environment",
        )
        assertFalse(manual.valueHierarchy.contains("Sample Draft", ignoreCase = true))
        assertTrue(manual.fullMarkdown.contains("Operating Manual") || manual.fullMarkdown.contains("Self-Manual"))

        val ext30 = CyclesAndEphemerisEngine.computeExtendedCycles(
            natalChart = trop,
            referenceYear = 2026,
            referenceInstant = Instant.parse("2026-06-15T12:00:00Z"),
            context = null,
            transitionDays = 30,
        )
        assertTrue(ext30.ephemerisTransitions.size > 10)
    }
}
