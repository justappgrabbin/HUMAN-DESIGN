package com.example

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppLaunchCrashTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(object : TestWatcher() {
            override fun starting(description: Description) {
                TestAuthBridge.overrideUidForUnitTests = "test_resident_1"
            }

            override fun finished(description: Description) {
                TestAuthBridge.overrideUidForUnitTests = null
            }
        })
        .around(composeRule)

    private fun pressBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun selectDropdownOption(anchorTag: String, optionTag: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag(anchorTag).fetchSemanticsNodes().isNotEmpty()
        }
        runCatching { composeRule.onNodeWithTag(anchorTag).performScrollTo() }
        composeRule.onNodeWithTag(anchorTag).performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag(optionTag).fetchSemanticsNodes().isNotEmpty()
        }
        runCatching { composeRule.onNodeWithTag(optionTag).performScrollTo() }
        composeRule.onNodeWithTag(optionTag).performClick()
        composeRule.waitForIdle()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun launch_and_exercise_all_screens_and_dropdowns() {
        // Social Home is now the launch destination; exercise all three direct social tabs.
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("social_post_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("social_sub_channels").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_sub_dm").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_sub_feed").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_post_input").performScrollTo().performTextReplacement("Home shared post")
        composeRule.onNodeWithTag("social_publish_post_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Every original workspace remains reachable from the primary navigation.
        composeRule.onNodeWithTag("nav_tab_bodygraph").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("bg_view_dropdown").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        // Exercise Minimal Focus mode toggle chip (on -> essential views, then off -> full 18 views)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("bg_focus_mode_toggle").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("bg_focus_mode_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bg_focus_mode_toggle").performClick()
        composeRule.waitForIdle()

        // Exercise Zodiac Frame & BodyGraph Layer Filter dropdowns, then inspect canvas
        val mainList = composeRule.onAllNodes(hasScrollToIndexAction())[0]
        mainList.performScrollToNode(hasTestTag("zodiac_frame_dropdown"))
        composeRule.waitForIdle()
        selectDropdownOption("zodiac_frame_dropdown", "frame_chip_draconicMean")
        selectDropdownOption("zodiac_frame_dropdown", "frame_chip_tropical")

        mainList.performScrollToNode(hasTestTag("bg_layer_filter_dropdown"))
        composeRule.waitForIdle()
        selectDropdownOption("bg_layer_filter_dropdown", "bg_layer_filter_individual")
        selectDropdownOption("bg_layer_filter_dropdown", "bg_layer_filter_all")

        mainList.performScrollToNode(hasTestTag("bodygraph_canvas"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bodygraph_canvas").performClick()
        composeRule.waitForIdle()
        pressBack()
        composeRule.waitForIdle()

        // Scroll to variable arrow D and tap it
        mainList.performScrollToNode(hasTestTag("variable_arrow_D"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("variable_arrow_D").performClick()
        composeRule.waitForIdle()
        pressBack()
        composeRule.waitForIdle()

        // Exercise Edit Chart dialog
        composeRule.onNodeWithTag("edit_chart_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("editor_birth_date").performTextReplacement("1988")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("editor_birth_date").performTextReplacement("1990-05-15")
        composeRule.waitForIdle()
        pressBack()
        composeRule.waitForIdle()

        // Switch across Core Mechanics, Readings & Cycles via the grouped BodyGraph Explorer Dropdown
        listOf(
            "bg_subtab_variables_phs",
            "bg_subtab_rave_psych",
            "bg_subtab_lines_384",
            "bg_subtab_dreamrave",
            "bg_subtab_penta_forms",
            "bg_subtab_yijing",
            "bg_subtab_taibu_bazi",
            "readings_subtab_deep_maps",
            "readings_subtab_lenses",
            "readings_subtab_body_career",
            "readings_subtab_horoscope",
            "bg_subtab_gene_keys",
            "cycles_subtab_transits",
            "cycles_subtab_mandala_astro",
            "cycles_subtab_progressions",
            "cycles_subtab_astro_boolean",
            "cycles_subtab_returns",
            "bg_subtab_graph",
        ).forEach { optionTag ->
            selectDropdownOption("bg_view_dropdown", optionTag)
        }

        // Exercise Gene Keys & Golden Path sequence selector and YiJing line flipper
        selectDropdownOption("bg_view_dropdown", "bg_subtab_gene_keys")
        selectDropdownOption("gk_sequence_dropdown", "gk_seq_venus")
        selectDropdownOption("gk_sequence_dropdown", "gk_seq_pearl")
        selectDropdownOption("bg_view_dropdown", "bg_subtab_yijing")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("yijing_line_toggle_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("yijing_line_toggle_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("yijing_reset_lines_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("yijing_reset_lines_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Exercise BaZi & Taibu Divination + Daily Horoscope
        selectDropdownOption("bg_view_dropdown", "bg_subtab_taibu_bazi")
        selectDropdownOption("taibu_mode_dropdown", "taibu_mode_meihua")
        composeRule.onNodeWithTag("meihua_cast_now_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        selectDropdownOption("taibu_mode_dropdown", "taibu_mode_liuren")
        selectDropdownOption("bg_view_dropdown", "readings_subtab_horoscope")
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("horoscope_sign_dropdown").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("horoscope_sign_dropdown").performScrollTo()
        selectDropdownOption("horoscope_sign_dropdown", "horoscope_sign_leo")

        // Exercise Mandala & Astrology internal module dropdown + Hellenistic & ACG + Jyotish dropdowns
        selectDropdownOption("bg_view_dropdown", "cycles_subtab_mandala_astro")
        selectDropdownOption("mandala_astro_dropdown", "ma_tab_astro_wheel")
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("astro_hellenistic_dropdown").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("astro_hellenistic_dropdown").performScrollTo()
        selectDropdownOption("astro_hellenistic_dropdown", "hellenistic_tab_dignities")
        selectDropdownOption("astro_hellenistic_dropdown", "hellenistic_tab_profections")
        selectDropdownOption("astro_hellenistic_dropdown", "hellenistic_tab_solar_arcs")
        selectDropdownOption("astro_hellenistic_dropdown", "hellenistic_tab_fixed_stars")
        selectDropdownOption("astro_hellenistic_dropdown", "hellenistic_tab_runes")

        selectDropdownOption("mandala_astro_dropdown", "ma_tab_relocation_acg")
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("acg_planet_filter_dropdown").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("acg_planet_filter_dropdown").performScrollTo()
        selectDropdownOption("acg_planet_filter_dropdown", "acg_filter_healing_nodes")
        composeRule.onNodeWithTag("acg_line_ref_dropdown").performScrollTo()
        selectDropdownOption("acg_line_ref_dropdown", "acg_ref_venus")

        selectDropdownOption("mandala_astro_dropdown", "ma_tab_jyotish")
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("jyotish_view_dropdown").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("jyotish_view_dropdown").performScrollTo()
        selectDropdownOption("jyotish_view_dropdown", "jyotish_mode_panchanga")
        selectDropdownOption("jyotish_view_dropdown", "jyotish_mode_ashtakavarga")
        selectDropdownOption("jyotish_view_dropdown", "jyotish_mode_dasha")

        listOf(
            "ma_tab_ephemeris_2027",
            "ma_tab_rave_mandala",
        ).forEach { maTag ->
            selectDropdownOption("mandala_astro_dropdown", maTag)
        }
        pressBack()
        composeRule.waitForIdle()

        // Switch to RESONANCE top tab and exercise Resident Identity, Pods, Opportunity, Social, Synastry, Penta
        composeRule.onNodeWithTag("nav_tab_resonance").performClick()
        composeRule.waitForIdle()
        selectDropdownOption("resonance_mode_dropdown", "res_tab_resident_identity")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("resident_save_button").fetchSemanticsNodes().isNotEmpty()
        }
        selectDropdownOption("resonance_mode_dropdown", "res_tab_pods")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("create_pod_button").fetchSemanticsNodes().isNotEmpty()
        }
        selectDropdownOption("resonance_mode_dropdown", "res_tab_opportunity")
        composeRule.onNodeWithTag("opp_discover_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("opp_share_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("opp_share_button").performScrollTo()
        composeRule.waitForIdle()
        selectDropdownOption("opp_outreach_dropdown", "opp_outreach_linkedin_dm")

        selectDropdownOption("resonance_mode_dropdown", "res_tab_social")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("social_post_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Home shared post").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("social_post_input").performScrollTo().performTextReplacement("Testing live circle update")
        composeRule.onNodeWithTag("social_publish_post_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_sub_channels").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_sub_dm").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_sub_feed").performClick()
        composeRule.waitForIdle()

        selectDropdownOption("resonance_mode_dropdown", "res_tab_synastry")
        selectDropdownOption("resonance_mode_dropdown", "res_tab_penta")
        selectDropdownOption("resonance_mode_dropdown", "res_tab_directory")

        // Switch to SCIENCE top tab and exercise My Life Vault + Digital Twin + AutoMind 1.6 dropdown
        composeRule.onNodeWithTag("nav_tab_science").performClick()
        composeRule.waitForIdle()
        selectDropdownOption("science_mode_dropdown", "science_tab_my_life_vault")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("digital_twin_section").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag("twin_traits_panel").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("twin_frame_siderealFagan").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("twin_center_line").performScrollTo().assertExists()
        assertTrue(composeRule.onAllNodesWithTag("twin_below_line").fetchSemanticsNodes().size == 26)
        composeRule.onNodeWithTag("twin_trait_wheel").performScrollTo().performTouchInput { click(Offset(width * 0.98f, height * 0.5f)) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("twin_gate_detail").assertExists()
        // Letters reach the twin, land as situations, and can be taken back.
        composeRule.onNodeWithTag("twin_say_input").performScrollTo()
            .performTextReplacement(twinWords("11", "11", "11", "11", "11", "11", "00", "00", "00") + " and I am proud of the revolution")
        composeRule.onNodeWithTag("twin_say_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("twin_hexagram_counts").assertExists()
        assertTrue(composeRule.onAllNodesWithTag("twin_situation").fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithTag("twin_back_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("twin_hexagram_counts").assertDoesNotExist()
        composeRule.onNodeWithTag("twin_character_open").performScrollTo().assertExists()
        composeRule.onNodeWithTag("twin_agent_open").performScrollTo().assertExists()
        // Switched on, its swarm moves by itself and spells something, with nothing said to it.
        composeRule.onNodeWithTag("twin_swarm_ticker").assertDoesNotExist()
        composeRule.onNodeWithTag("toggle_digital_twin_chip").performScrollTo().performClick()
        repeat(90) {
            composeRule.mainClock.advanceTimeBy(2_100)
            Thread.sleep(30)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("twin_swarm_ticker").performScrollTo().assertExists()
        composeRule.onNodeWithTag("twin_swarm_word").assertExists()
        // Something on this screen or in the sky gave it its first capital, and it says where it connected.
        composeRule.onNodeWithTag("twin_swarm_leading").assertTextContains("leads", substring = true)
        assertTrue(composeRule.onAllNodesWithTag("twin_swarm_walked").fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithTag("twin_swarm_letters_Being").assertDoesNotExist()
        composeRule.onNodeWithTag("twin_swarm_letters_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("twin_swarm_letters_Being").assertExists()
        composeRule.onNodeWithTag("toggle_digital_twin_chip").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("twin_swarm_ticker").assertDoesNotExist()
        composeRule.mainClock.advanceTimeBy(10_000) // let the "paused" notice go before pressing what is under it
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("indiverse_panel").performScrollTo().assertExists()
        // The agent page is the whole one, kept in the app's own files and not trimmed.
        val agentPage = java.io.File("src/main/assets/agent/index.html")
        assertTrue(agentPage.length() > 25_000_000L)
        assertTrue(agentPage.inputStream().use { String(it.readNBytes(64)) }.contains("<!DOCTYPE html>", ignoreCase = true))

        selectDropdownOption("science_mode_dropdown", "science_tab_matter_lab")
        selectDropdownOption("matter_sheet_size_dropdown", "matter_size_48")
        selectDropdownOption("matter_regime_dropdown", "matter_regime_two_state")
        composeRule.onNodeWithTag("matter_search_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        selectDropdownOption("science_mode_dropdown", "science_tab_automind_search")
        composeRule.onNodeWithTag("automind_bm25_button").performClick()
        composeRule.waitForIdle()

        selectDropdownOption("science_mode_dropdown", "science_tab_daily_assistance")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("daily_note_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("daily_note_input").performScrollTo().performTextReplacement("Clear sacral response before sprint")
        composeRule.onNodeWithTag("save_daily_checkin_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("assemble_assistance_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(4_500)
        composeRule.waitForIdle()

        selectDropdownOption("science_mode_dropdown", "science_tab_playable")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("play_new_title_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("play_new_title_input").performScrollTo().performTextReplacement("Evening walk vs coffee")
        composeRule.onNodeWithTag("play_opt_a_input").performScrollTo().performTextReplacement("Evening walk")
        composeRule.onNodeWithTag("play_opt_b_input").performScrollTo().performTextReplacement("Late coffee")
        composeRule.onNodeWithTag("seal_playable_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("play_choose_a").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("play_choose_a").performClick()
        composeRule.onNodeWithTag("play_choose_a").performClick()
        composeRule.onNodeWithTag("play_choose_a").performClick()
        composeRule.onNodeWithTag("play_complete_btn").performClick()
        composeRule.waitForIdle()

        selectDropdownOption("science_mode_dropdown", "science_tab_knowledge")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("library_note_title_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("library_note_title_input").performScrollTo().performTextReplacement("Test Field Guide")
        composeRule.onNodeWithTag("library_note_body_input").performScrollTo().performTextReplacement("Calm verification tests one hypothesis at a time without guesswork.")
        composeRule.onNodeWithTag("library_ingest_text_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("library_search_input").performScrollTo().performTextReplacement("one hypothesis")
        composeRule.onNodeWithTag("library_search_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        selectDropdownOption("science_mode_dropdown", "science_tab_sage_coach")
        selectDropdownOption("sage_workflow_dropdown", "coach_wf_startup")
        composeRule.onNodeWithTag("coach_ans1_input").performScrollTo().performTextReplacement("Manual concierge pilot this week")
        composeRule.onNodeWithTag("save_coach_session_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        selectDropdownOption("science_mode_dropdown", "science_tab_neuroweaver")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("neuroweaver_weave_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("neuroweaver_weave_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        selectDropdownOption("science_mode_dropdown", "science_tab_beer_prob")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("beer_option_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("beer_option_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("beer_run_sim_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        selectDropdownOption("science_mode_dropdown", "science_tab_decision_cabinet")
        selectDropdownOption("science_mode_dropdown", "science_tab_cultivation_stellar")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("stellar_exp_title_input").fetchSemanticsNodes().isNotEmpty()
        }
        selectDropdownOption("science_mode_dropdown", "science_tab_apps")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("add_extension_button").fetchSemanticsNodes().isNotEmpty()
        }
        selectDropdownOption("science_mode_dropdown", "science_tab_settings")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("save_assessment_settings_btn").fetchSemanticsNodes().isNotEmpty()
        }
        selectDropdownOption("science_mode_dropdown", "science_tab_trackers_pdf")
        selectDropdownOption("science_mode_dropdown", "science_tab_lab")

        // AI Consultant dropdown modes & message send
        composeRule.onNodeWithTag("nav_tab_ai_consultant").performClick()
        composeRule.waitForIdle()
        listOf(
            "consultant_mode_life_coach",
            "consultant_mode_mimo_interview",
            "consultant_mode_choice_assistant",
            "consultant_mode_chart_reader",
        ).forEach { modeTag ->
            selectDropdownOption("consultant_mode_dropdown", modeTag)
        }
        composeRule.onNodeWithTag("consultant_message_input").performTextReplacement("Compare Tropical and Draconic Mean")
        composeRule.onNodeWithTag("consultant_send_button").performClick()
        composeRule.waitForIdle()
    }

    /** Words that spell the given nucleotides, found by looking, so the screen test writes no word by hand. */
    private fun twinWords(vararg nucleotides: String): String {
        val letters = "abcdefghijklmnopqrstuvwxyz"
        return nucleotides.joinToString(" ") { n ->
            var found: String? = null
            loop@ for (a in letters) for (b in letters) for (c in letters) {
                if (com.example.engine.TwinTriggerEngine.nucleotideOf("$a$b$c") == n) { found = "$a$b$c"; break@loop }
            }
            found!!
        }
    }
}
