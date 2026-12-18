package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.engine.MatterSheetSize
import com.example.engine.MatterSimParams
import com.example.engine.ProgrammableMatterEngine
import com.example.engine.R16WorkflowsEngine
import com.example.firebase.AssessmentRecordEntry
import com.example.firebase.AssessmentSettings
import com.example.firebase.CultivationProfile
import com.example.firebase.Resonance16Store
import com.example.firebase.StudyReferenceDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class R16IntegrationAndMatter48UnitTest {

    @Test
    fun matter_48x48_topology_lam0_and_r16_vocabulary_work() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()

        val topo48 = ProgrammableMatterEngine.loadTopology(ctx, MatterSheetSize.L48)
        assertEquals(48, topo48.gridSizeL)
        assertEquals(24, topo48.puckerGridDim)
        assertEquals(2304, topo48.particleCount)
        assertEquals(576, topo48.puckerIndices.size)

        val sim48 = ProgrammableMatterEngine.simulate(
            MatterSimParams(sheetSize = MatterSheetSize.L48, lam = 1.6, steps = 25),
            context = ctx,
        )
        assertEquals(24, sim48.gridDim)
        assertEquals(576, sim48.puckerGrid.size)
        assertTrue(sim48.energyPerParticle.isFinite())

        // Original two-state baseline (lam = 0.0)
        val simTwoState = ProgrammableMatterEngine.simulate(
            MatterSimParams(sheetSize = MatterSheetSize.L24, lam = 0.0, fieldStrength = 0.0, steps = 25),
            context = ctx,
        )
        assertEquals(144, simTwoState.puckerGrid.size)
        assertTrue(simTwoState.energyPerParticle.isFinite())

        // r1.6 vocabulary parsing: burnout/stress -> energy_low; gibberish -> understood=false
        val matched = ProgrammableMatterEngine.parseIssueTargets("I feel burnout and tension in my checkerboard split")
        assertTrue(matched.understood)
        assertNotNull(matched.targetEnergyLow)
        assertNotNull(matched.targetChecker)

        val unmatched = ProgrammableMatterEngine.parseIssueTargets("zxcvbnm qwertypoiu")
        assertFalse(unmatched.understood)
        assertTrue(unmatched.matchedWords.isEmpty())

        val search48 = ProgrammableMatterEngine.searchSheetForIssue("explore creative entropy", MatterSheetSize.L48, ctx)
        assertEquals(24, search48.bestTrial.result.gridDim)
        assertTrue(search48.bestTrial.qualityScore in 0.0..1.0)
    }

    @Test
    fun knowledge_library_cleaning_extraction_and_exact_quote_search() {
        val htmlClean = R16WorkflowsEngine.cleanUploadedText(
            "notes.html",
            "<html><head><style>body{}</style></head><body><h1>Resonance Study</h1><p>Sleeping on an emotional wave yields clearer decisions &amp; calmer action.</p></body></html>",
        )
        assertFalse(htmlClean.contains("<html>"))
        assertTrue(htmlClean.contains("clearer decisions & calmer action"))

        val csvClean = R16WorkflowsEngine.cleanUploadedText("log.csv", "\"date\",\"note\"\n2026-05-01,Sacral yes with high energy")
        assertTrue(csvClean.contains("date | note"))
        assertTrue(csvClean.contains("Sacral yes with high energy"))

        val extract = R16WorkflowsEngine.extractSummaryAndKeywords(
            "Grounded observation keeps symbolic chart interpretation separate from empirical testing. " +
                "Repeated evidence trials reveal what actually holds true in real life under calm scrutiny. " +
                "Authority timing prevents hasty commitments during transient emotional highs.",
        )
        assertEquals(64, extract.sha256.length)
        assertTrue(extract.topKeywords.isNotEmpty())
        assertTrue(extract.extractiveSummary.isNotBlank())

        val doc = StudyReferenceDoc(
            id = "d1",
            title = "Empirical Manual",
            mimeType = "text/plain",
            storedFileName = "d1.txt",
            textContent = "Keep symbolic interpretation separate from falsifiable evidence. Never pressure an emotional wave decision.",
            byteSize = 105L,
            enabled = true,
            addedAtMs = 1L,
        )
        val quotes = R16WorkflowsEngine.searchKnowledgeExactQuotes(listOf(doc), "falsifiable evidence")
        assertEquals(1, quotes.size)
        assertTrue(quotes.first().exactPhraseMatch)
        assertTrue(quotes.first().quote.contains("falsifiable evidence"))
    }

    @Test
    fun cultivation_contradiction_flip_play_evaluation_extensions_and_assessment() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val store = Resonance16Store(ctx)

        // Enable autonomous cultivation (L2 Crisis OS) -> seeds sealed 3-round experiment
        store.saveCultivationProfile(
            CultivationProfile(
                northStar = "Steady empirical clarity",
                quarterGoal = "Wait 24h on big choices",
                enabled = true,
                initialLayer = 2,
            ),
            chartId = "c_test",
        )
        val snap1 = store.stateFlow.value
        val firstSealed = snap1.playableExperiments.first { it.chartId == "c_test" && it.status == "Sealed" }
        val firstTarget = firstSealed.targetOption

        // Contradict first sealed target by choosing optionB 3 times
        val contradictionOutcome = store.completePlayableExperiment(
            firstSealed.id,
            listOf(firstSealed.optionB, firstSealed.optionB, firstSealed.optionB),
        )
        assertNotNull(contradictionOutcome)
        assertEquals("Contradicted", contradictionOutcome?.status)

        // Contradiction automatically triggers next cycle and flips target to alternative
        val snap2 = store.stateFlow.value
        val flippedSealed = snap2.playableExperiments.first { it.chartId == "c_test" && it.status == "Sealed" }
        assertTrue(flippedSealed.targetOption != firstTarget)

        // URL validation rejects unsafe schemes
        assertTrue(R16WorkflowsEngine.validateExtensionUrl("javascript:alert(1)").isFailure)
        assertTrue(R16WorkflowsEngine.validateExtensionUrl("ftp://example.org/file").isFailure)
        assertTrue(R16WorkflowsEngine.validateExtensionUrl("https://stellar.example.org/app").isSuccess)

        val addedExt = store.addResidentExtension(
            name = "Breathing Timer",
            kind = "activity",
            description = "Slow physiological sigh practice",
            launchUrl = "",
            assessmentPrompt = "Did you feel calmer after 3 cycles?",
        ).getOrThrow()

        // Assessment due gating & once-per-day constraint
        val settings = AssessmentSettings(enabled = true, assessmentTimeHhMm = "18:00", extensionId = addedExt.id)
        val tooEarly = R16WorkflowsEngine.checkAssessmentDue(settings, addedExt, emptyList(), "2026-12-18", "17:30")
        assertFalse(tooEarly.due)

        val dueNow = R16WorkflowsEngine.checkAssessmentDue(settings, addedExt, emptyList(), "2026-12-18", "18:05")
        assertTrue(dueNow.due)

        val rec = store.recordAssessmentResponse(addedExt.id, "2026-12-18", "Noticeably calmer breathing").getOrThrow()
        assertEquals("2026-12-18", rec.scheduledDate)

        // Duplicate on same date blocked
        assertTrue(store.recordAssessmentResponse(addedExt.id, "2026-12-18", "Second entry").isFailure)
        val afterRecord = R16WorkflowsEngine.checkAssessmentDue(
            settings,
            addedExt,
            listOf(AssessmentRecordEntry(rec.id, rec.extensionId, rec.extensionName, rec.scheduledDate, rec.response, rec.createdAtMs)),
            "2026-12-18",
            "19:00",
        )
        assertFalse(afterRecord.due)
    }
}
