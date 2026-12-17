package com.example.engine

import kotlin.math.exp
import kotlin.math.ln
import kotlin.random.Random

/**
 * Challenging Probability & Statistics Problems + Live Monte Carlo Simulator
 * inspired by shenxiangzhuang/beer (structured across Mystery, Fifty, and Miscellaneous).
 */
enum class BeerSectionKind(val label: String, val tagline: String) {
    ALL("All Collections", "Full Mystery, Fifty & Miscellaneous index"),
    MYSTERY("Mystery", "Counter-intuitive paradoxes & conditional surprises"),
    FIFTY("Fifty", "Signature classic combinatorial & distribution puzzles"),
    MISCELLANEOUS("Miscellaneous", "Random walks, ruin frontiers & decision odds"),
}

enum class BeerProblemId {
    SECRETARY_STOPPING,
    MONTY_HALL_N_DOOR,
    SLEEPING_BEAUTY,
    BIRTHDAY_COLLISION,
    COUPON_COLLECTOR_64,
    GAMBLERS_RUIN,
    SIMPSONS_PARADOX,
    TWO_ENVELOPES,
}

data class BeerProblemSpec(
    val id: BeerProblemId,
    val title: String,
    val section: BeerSectionKind,
    val prompt: String,
    val intuitionOptions: List<String>,
    val correctOptionIndex: Int,
    val analyticalLabel: String,
    val analyticalValue: Double,
    val metricUnit: String,
    val derivationSummary: String,
    val chartParallelBuilder: (CalculatedChart) -> String,
)

data class MonteCarloResult(
    val problemId: BeerProblemId,
    val trialsRun: Int,
    val empiricalValue: Double,
    val analyticalValue: Double,
    val metricUnit: String,
    val convergenceTrace: List<Float>,
)

object BeerProbabilityEngine {

    val PROBLEMS: List<BeerProblemSpec> = listOf(
        BeerProblemSpec(
            id = BeerProblemId.SECRETARY_STOPPING,
            title = "The Secretary Problem (Optimal Stopping)",
            section = BeerSectionKind.MYSTERY,
            prompt = "100 candidates arrive in random order. After rejecting the first r candidates to set a benchmark, you pick the very next candidate better than all prior ones. What r maximizes finding the #1 candidate?",
            intuitionOptions = listOf("Stop after ~10% (r=10)", "Stop after ~37% (n/e ≈ 37)", "Stop at 50% (r=50)"),
            correctOptionIndex = 1,
            analyticalLabel = "P(best) = 1/e ≈ 36.79%",
            analyticalValue = 1.0 / kotlin.math.E,
            metricUnit = "prob",
            derivationSummary = "Skipping N/e ≈ 37% yields a 1/e ≈ 36.8% win rate regardless of how large N grows.",
            chartParallelBuilder = { chart ->
                "Optimal stopping mirrors ${chart.authority.name}: sample ~37% of a cycle before committing rather than leaping at candidate #1."
            },
        ),
        BeerProblemSpec(
            id = BeerProblemId.MONTY_HALL_N_DOOR,
            title = "Monty Hall & Host Conditioning",
            section = BeerSectionKind.MYSTERY,
            prompt = "3 doors (1 prize). After you pick Door 1, a knowledgeable host opens a losing Door 3. Should you stay or switch to Door 2?",
            intuitionOptions = listOf("Both 50% (stay or switch equal)", "Switch wins 66.7% (2/3)", "Stay wins 66.7%"),
            correctOptionIndex = 1,
            analyticalLabel = "P(win | switch) = 2/3 ≈ 66.67%",
            analyticalValue = 2.0 / 3.0,
            metricUnit = "prob",
            derivationSummary = "Your first pick catches the prize 1/3 of the time; the remaining 2/3 probability concentrates onto the single unopened door.",
            chartParallelBuilder = { chart ->
                "Notice how new information changes conditional probabilities—aligns with ${chart.type.name} responding cleanly to fresh external signals."
            },
        ),
        BeerProblemSpec(
            id = BeerProblemId.SLEEPING_BEAUTY,
            title = "Sleeping Beauty (Halfer vs. Thirder)",
            section = BeerSectionKind.MYSTERY,
            prompt = "Coin flip determines awakenings: Heads = Monday only; Tails = Monday & Tuesday (amnesia between). On any waking interview, what is the relative frequency that the coin landed Heads?",
            intuitionOptions = listOf("50% (Halfer physical prior)", "33.3% (1/3 Thirder waking frequency)", "25% (conditional Tails split)"),
            correctOptionIndex = 1,
            analyticalLabel = "Waking frequency P(Heads | awake) = 1/3 ≈ 33.33%",
            analyticalValue = 1.0 / 3.0,
            metricUnit = "prob",
            derivationSummary = "Across N experiments, Heads produces ~0.5N awakenings while Tails produces ~1.0N awakenings—so 1 of 3 total waking states occurs under Heads.",
            chartParallelBuilder = { chart ->
                "Separates prior frequency from observer-state frequency—valuable for ${chart.profile.code} experimentation across repeated days."
            },
        ),
        BeerProblemSpec(
            id = BeerProblemId.BIRTHDAY_COLLISION,
            title = "23-Person Birthday / Gate Collision",
            section = BeerSectionKind.FIFTY,
            prompt = "Among 23 randomly chosen people (365 equally likely days), what is the probability that at least two share the exact same birthday?",
            intuitionOptions = listOf("~6.3% (23/365)", "~25.0%", "~50.7%"),
            correctOptionIndex = 2,
            analyticalLabel = "1 - Π(365-k)/365 ≈ 50.73%",
            analyticalValue = 0.507297,
            metricUnit = "prob",
            derivationSummary = "Pairs grow quadratically (23×22/2 = 253 pairs!), rapidly driving collision likelihood past 50%.",
            chartParallelBuilder = { chart ->
                "Explains why small Penta circles (${chart.definedChannels.size} channels) frequently produce sudden electromagnetic gate overlaps."
            },
        ),
        BeerProblemSpec(
            id = BeerProblemId.COUPON_COLLECTOR_64,
            title = "64-Gate Coupon Collector",
            section = BeerSectionKind.FIFTY,
            prompt = "Sampling 64 I'Ching / Human Design gates uniformly at random with replacement, what is the expected number of draws to collect all 64 distinct gates?",
            intuitionOptions = listOf("128 draws (2 × 64)", "~303 draws (64 · H_64)", "4,096 draws (64²)"),
            correctOptionIndex = 1,
            analyticalLabel = "E[T] = 64 · Σ(1/k) ≈ 303.6 draws",
            analyticalValue = 64.0 * (1..64).sumOf { 1.0 / it },
            metricUnit = "draws",
            derivationSummary = "The final rare gates dominate total wait time via the Harmonic sum H_64 ≈ 4.7439, giving 64 × 4.7439 ≈ 303.6.",
            chartParallelBuilder = { chart ->
                "Completing rare experiences across all 64 gates slows near the tail—patience with ${chart.type.strategy} beats brute force."
            },
        ),
        BeerProblemSpec(
            id = BeerProblemId.GAMBLERS_RUIN,
            title = "Gambler's Ruin (Fair Coin Walk)",
            section = BeerSectionKind.MISCELLANEOUS,
            prompt = "Start with $30 capital and bet $1 on fair 50/50 coin flips until reaching $100 goal or $0 ruin. What is your probability of hitting $100 first?",
            intuitionOptions = listOf("30.0% (i / N)", "50.0% (fair coin)", "15.0%"),
            correctOptionIndex = 0,
            analyticalLabel = "P(win) = 30 / 100 = 30.00%",
            analyticalValue = 0.30,
            metricUnit = "prob",
            derivationSummary = "Under a zero-drift martingale, E[final bankroll] must equal initial capital $30 = 100·p + 0·(1-p), forcing p = 0.30.",
            chartParallelBuilder = { chart ->
                "Highlights asymmetric bankroll survival—use ${chart.authority.name} to size experiments before variance hits ruin."
            },
        ),
        BeerProblemSpec(
            id = BeerProblemId.SIMPSONS_PARADOX,
            title = "Simpson's Paradox in Decision Mixing",
            section = BeerSectionKind.MYSTERY,
            prompt = "A treatment has higher success than control in Subgroup A (80% vs 70%) AND higher success in Subgroup B (40% vs 30%). Can control win overall when combined?",
            intuitionOptions = listOf("Impossible—both subgroups favor treatment", "Yes—confounded sample weights can invert total", "Only with negative sample size"),
            correctOptionIndex = 1,
            analyticalLabel = "Confounded Total Rate Inversion = 100% Realizable",
            analyticalValue = 1.0,
            metricUnit = "prob",
            derivationSummary = "If treatment receives mostly hard Subgroup B cases while control gets mostly easy Subgroup A cases, the aggregated average reverses sign.",
            chartParallelBuilder = { chart ->
                "Why ${chart.profile.code} self-experiments must stratify outcomes by emotional/solar context before averaging!"
            },
        ),
        BeerProblemSpec(
            id = BeerProblemId.TWO_ENVELOPES,
            title = "Two-Envelope Expected Value Trap",
            section = BeerSectionKind.MISCELLANEOUS,
            prompt = "Envelope A holds \$X; Envelope B holds \$2X or \$X/2 equally often? Why does naively computing E[switch] = 0.5(2X) + 0.5(X/2) = 1.25X fail in bounded real draws?",
            intuitionOptions = listOf("Switching always gains +25%", "Bounded priors break equal conditional symmetry", "Division by 2 makes expectations negative"),
            correctOptionIndex = 1,
            analyticalLabel = "Net switch edge under uniform bounded prior [1..100] = 0%",
            analyticalValue = 0.50, // 50% chance B > A in finite symmetric draw
            metricUnit = "prob",
            derivationSummary = "In any finite bounded distribution, large observed X makes doubling impossible or rare, restoring true 50/50 symmetry when unconditional.",
            chartParallelBuilder = { chart ->
                "Guards against infinite-prior illusion—anchors ${chart.type.name} decisions in bounded real constraints."
            },
        ),
    )

    fun simulate(
        problemId: BeerProblemId,
        trials: Int = 1500,
        seed: Int = 2026,
    ): MonteCarloResult {
        val spec = PROBLEMS.first { it.id == problemId }
        val rng = Random(seed)
        val n = trials.coerceIn(200, 5000)
        val checkpoints = 24
        val step = (n / checkpoints).coerceAtLeast(1)
        val trace = mutableListOf<Float>()

        var accum = 0.0
        when (problemId) {
            BeerProblemId.SECRETARY_STOPPING -> {
                val pool = (0 until 100).toMutableList()
                val r = 37
                for (t in 1..n) {
                    pool.shuffle(rng)
                    val bestBench = pool.take(r).max()
                    var picked = pool.last()
                    for (idx in r until pool.size) {
                        if (pool[idx] > bestBench) {
                            picked = pool[idx]
                            break
                        }
                    }
                    if (picked == 99) accum += 1.0
                    if (t % step == 0 || t == n) trace.add((accum / t).toFloat())
                }
            }

            BeerProblemId.MONTY_HALL_N_DOOR -> {
                for (t in 1..n) {
                    val prize = rng.nextInt(3)
                    val pick = rng.nextInt(3)
                    // Switch wins whenever initial pick != prize
                    if (pick != prize) accum += 1.0
                    if (t % step == 0 || t == n) trace.add((accum / t).toFloat())
                }
            }

            BeerProblemId.SLEEPING_BEAUTY -> {
                var headWakings = 0
                var totalWakings = 0
                for (t in 1..n) {
                    val isHeads = rng.nextBoolean()
                    if (isHeads) {
                        headWakings += 1
                        totalWakings += 1
                    } else {
                        totalWakings += 2
                    }
                    if (t % step == 0 || t == n) trace.add((headWakings.toDouble() / totalWakings.coerceAtLeast(1)).toFloat())
                }
                accum = (headWakings.toDouble() / totalWakings.coerceAtLeast(1)) * n
            }

            BeerProblemId.BIRTHDAY_COLLISION -> {
                val seen = BooleanArray(365)
                for (t in 1..n) {
                    seen.fill(false)
                    var collision = false
                    for (p in 0 until 23) {
                        val b = rng.nextInt(365)
                        if (seen[b]) {
                            collision = true
                            break
                        }
                        seen[b] = true
                    }
                    if (collision) accum += 1.0
                    if (t % step == 0 || t == n) trace.add((accum / t).toFloat())
                }
            }

            BeerProblemId.COUPON_COLLECTOR_64 -> {
                val collected = BooleanArray(64)
                val effTrials = n.coerceAtMost(1500)
                val effStep = (effTrials / checkpoints).coerceAtLeast(1)
                for (t in 1..effTrials) {
                    collected.fill(false)
                    var unique = 0
                    var draws = 0
                    while (unique < 64) {
                        val g = rng.nextInt(64)
                        draws++
                        if (!collected[g]) {
                            collected[g] = true
                            unique++
                        }
                    }
                    accum += draws.toDouble()
                    if (t % effStep == 0 || t == effTrials) trace.add((accum / t).toFloat())
                }
                return MonteCarloResult(
                    problemId = problemId,
                    trialsRun = effTrials,
                    empiricalValue = accum / effTrials,
                    analyticalValue = spec.analyticalValue,
                    metricUnit = spec.metricUnit,
                    convergenceTrace = trace,
                )
            }

            BeerProblemId.GAMBLERS_RUIN -> {
                val effTrials = n.coerceAtMost(800)
                val effStep = (effTrials / checkpoints).coerceAtLeast(1)
                for (t in 1..effTrials) {
                    var bankroll = 30
                    while (bankroll in 1..99) {
                        bankroll += if (rng.nextBoolean()) 1 else -1
                    }
                    if (bankroll >= 100) accum += 1.0
                    if (t % effStep == 0 || t == effTrials) trace.add((accum / t).toFloat())
                }
                return MonteCarloResult(
                    problemId = problemId,
                    trialsRun = effTrials,
                    empiricalValue = accum / effTrials,
                    analyticalValue = spec.analyticalValue,
                    metricUnit = spec.metricUnit,
                    convergenceTrace = trace,
                )
            }

            BeerProblemId.SIMPSONS_PARADOX -> {
                // Simulate noisy Subgroup A/B confounded sampling validating paradox inversion rate
                for (t in 1..n) {
                    var treatWins = 0
                    var treatN = 0
                    var ctrlWins = 0
                    var ctrlN = 0
                    repeat(20) {
                        // Treatment mostly receives B (0.40), 20% A (0.80)
                        val isA = rng.nextDouble() < 0.2
                        val p = if (isA) 0.80 else 0.40
                        treatN++
                        if (rng.nextDouble() < p) treatWins++
                    }
                    repeat(20) {
                        // Control mostly receives A (0.70), 20% B (0.30)
                        val isA = rng.nextDouble() < 0.8
                        val p = if (isA) 0.70 else 0.30
                        ctrlN++
                        if (rng.nextDouble() < p) ctrlWins++
                    }
                    val inverted = (ctrlWins.toDouble() / ctrlN) > (treatWins.toDouble() / treatN)
                    if (inverted) accum += 1.0
                    if (t % step == 0 || t == n) trace.add((accum / t).toFloat())
                }
            }

            BeerProblemId.TWO_ENVELOPES -> {
                // Draw bounded pair (X, 2X) for X in 1..100, inspect random envelope, switch blindly
                for (t in 1..n) {
                    val small = rng.nextInt(1, 101)
                    val large = small * 2
                    val pickedFirstIsLarge = rng.nextBoolean()
                    val switched = if (pickedFirstIsLarge) small else large
                    val kept = if (pickedFirstIsLarge) large else small
                    if (switched > kept) accum += 1.0
                    if (t % step == 0 || t == n) trace.add((accum / t).toFloat())
                }
            }
        }

        return MonteCarloResult(
            problemId = problemId,
            trialsRun = n,
            empiricalValue = accum / n,
            analyticalValue = spec.analyticalValue,
            metricUnit = spec.metricUnit,
            convergenceTrace = trace,
        )
    }
}
