package com.example.engine

import android.content.Context
import org.json.JSONObject
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class MatterSheetSize(val l: Int, val assetName: String, val label: String) {
    L24(24, "matter_square24.json", "24×24 (576 particles · 12×12 puckers)"),
    L48(48, "matter_square48.json", "48×48 (2,304 particles · 24×24 puckers)"),
}

data class MatterSheetTopology(
    val gridSizeL: Int,
    val puckerGridDim: Int,
    val particleCount: Int,
    val sourceName: String,
    val ij: IntArray, // flattened [i0, j0, i1, j1, ...]
    val bondsA: IntArray,
    val bondsB: IntArray,
    val bondTypes: IntArray,
    val dihedrals: IntArray, // flattened 4-tuples
    val puckerIndices: IntArray, // L/2 x L/2 nodes where i%2==0 && j%2==0
)

data class MatterSimParams(
    val sheetSize: MatterSheetSize = MatterSheetSize.L24,
    val kT: Double = 0.08,
    val lam: Double = 1.6,
    val kappa: Double = 0.25,
    val fieldStrength: Double = 0.35,
    val fieldTargetWell: Int = 1, // 0 = center, 1..12 = icosahedron unit directions
    val steps: Int = 90,
    val dt: Double = 0.008,
    val seed: Long = 42L,
)

data class MatterSimulationResult(
    val params: MatterSimParams,
    val gridDim: Int,
    val energyPerParticle: Double,
    val bondEnergy: Double,
    val bendingEnergy: Double,
    val wellEnergy: Double,
    val checkerOrder: Double,
    val directionDiversity: Double,
    val dominantFraction: Double,
    val centreFraction: Double,
    val puckerGrid: IntArray, // gridDim * gridDim well indices (0..12)
    val settledZ: DoubleArray, // out-of-plane heights for N particles
) {
    val puckerGrid12x12: IntArray get() = puckerGrid
}

data class MatterObjectiveSpec(
    val targetName: String,
    val understood: Boolean,
    val matchedWords: List<String>,
    val targetChecker: Double?,
    val targetDiversity: Double?,
    val targetCentre: Double?,
    val targetDominant: Double?,
    val targetEnergyLow: Double?,
    val rationale: String,
)

data class MatterCandidateTrial(
    val stage: String, // "Draft", "Improve", "HPO"
    val label: String,
    val params: MatterSimParams,
    val result: MatterSimulationResult,
    val lossScore: Double,
    val qualityScore: Double,
)

data class MatterSearchResult(
    val issueQuery: String,
    val objective: MatterObjectiveSpec,
    val trials: List<MatterCandidateTrial>,
    val bestTrial: MatterCandidateTrial,
)

/**
 * Native Kotlin implementation of Hanakata's 24x24 and 48x48 puckered-sheet programmable matter
 * (576 / 2304 particles, 13 icosahedral pucker states, harmonic bonds A/C/D, dihedral bending,
 * external field coupling, overdamped Langevin dynamics, lam=0 two-state limit) plus AutoMind r1.6 MatterSearch.
 */
object ProgrammableMatterEngine {

    private val PHI = (1.0 + sqrt(5.0)) / 2.0

    // 12 unit icosahedron vertex vectors + center (state 0) -> 13 pucker wells
    val ICO_DIRECTIONS: Array<DoubleArray> by lazy {
        val raw = arrayOf(
            doubleArrayOf(0.0, 1.0, PHI),
            doubleArrayOf(0.0, -1.0, PHI),
            doubleArrayOf(0.0, 1.0, -PHI),
            doubleArrayOf(0.0, -1.0, -PHI),
            doubleArrayOf(1.0, PHI, 0.0),
            doubleArrayOf(-1.0, PHI, 0.0),
            doubleArrayOf(1.0, -PHI, 0.0),
            doubleArrayOf(-1.0, -PHI, 0.0),
            doubleArrayOf(PHI, 0.0, 1.0),
            doubleArrayOf(-PHI, 0.0, 1.0),
            doubleArrayOf(PHI, 0.0, -1.0),
            doubleArrayOf(-PHI, 0.0, -1.0),
        )
        Array(12) { idx ->
            val v = raw[idx]
            val n = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
            doubleArrayOf(v[0] / n, v[1] / n, v[2] / n)
        }
    }

    // 13 stable pucker wells in displacement space around local grid site
    val PUCKER_WELLS: Array<DoubleArray> by lazy {
        Array(13) { idx ->
            if (idx == 0) doubleArrayOf(0.0, 0.0, 0.0)
            else {
                val u = ICO_DIRECTIONS[idx - 1]
                doubleArrayOf(u[0] * 0.42, u[1] * 0.42, u[2] * 0.42)
            }
        }
    }

    // Rest lengths for bond types 0..3 computed from unit lattice spacing:
    // Type 0 = 1.0 (orthogonal bridge), Type 1 = sqrt(2), Type 2 = 1.0 (pucker arm), Type 3 = sqrt(2)
    private val BOND_R0 = doubleArrayOf(1.0, sqrt(2.0), 1.0, sqrt(2.0))
    private val BOND_K = doubleArrayOf(36.0, 18.0, 42.0, 16.0)

    private val topologyCache = mutableMapOf<MatterSheetSize, MatterSheetTopology>()

    fun loadTopology(
        context: Context? = null,
        sheetSize: MatterSheetSize = MatterSheetSize.L24,
    ): MatterSheetTopology {
        synchronized(this) {
            topologyCache[sheetSize]?.let { return it }
            val text = HdAssetLoader.readAssetText(context, sheetSize.assetName)
            val root = JSONObject(text)
            val l = root.getInt("L")
            val source = root.optString("source", sheetSize.assetName)
            val ijArr = root.getJSONArray("ij")
            val n = ijArr.length()
            val ij = IntArray(n * 2)
            val puckList = mutableListOf<Int>()
            for (idx in 0 until n) {
                val pair = ijArr.getJSONArray(idx)
                val gx = pair.getInt(0)
                val gy = pair.getInt(1)
                ij[idx * 2] = gx
                ij[idx * 2 + 1] = gy
                if (gx % 2 == 0 && gy % 2 == 0) puckList += idx
            }

            val bondsArr = root.getJSONArray("bonds")
            val bCount = bondsArr.length()
            val bondsA = IntArray(bCount)
            val bondsB = IntArray(bCount)
            val bondTypes = IntArray(bCount)
            for (k in 0 until bCount) {
                val tuple = bondsArr.getJSONArray(k)
                bondsA[k] = tuple.getInt(0)
                bondsB[k] = tuple.getInt(1)
                bondTypes[k] = tuple.getInt(2).coerceIn(0, 3)
            }

            val dihArr = root.getJSONArray("dihedrals")
            val dCount = dihArr.length()
            val dihedrals = IntArray(dCount * 4)
            for (k in 0 until dCount) {
                val q = dihArr.getJSONArray(k)
                dihedrals[k * 4] = q.getInt(0)
                dihedrals[k * 4 + 1] = q.getInt(1)
                dihedrals[k * 4 + 2] = q.getInt(2)
                dihedrals[k * 4 + 3] = q.getInt(3)
            }

            val parsed = MatterSheetTopology(
                gridSizeL = l,
                puckerGridDim = l / 2,
                particleCount = n,
                sourceName = source,
                ij = ij,
                bondsA = bondsA,
                bondsB = bondsB,
                bondTypes = bondTypes,
                dihedrals = dihedrals,
                puckerIndices = puckList.toIntArray(),
            )
            topologyCache[sheetSize] = parsed
            return parsed
        }
    }

    fun simulate(
        params: MatterSimParams,
        context: Context? = null,
    ): MatterSimulationResult {
        val topo = loadTopology(context, params.sheetSize)
        val n = topo.particleCount
        val boxL = topo.gridSizeL.toDouble()
        val halfBox = boxL * 0.5
        val rng = Random(params.seed)

        // Initial positions: unit grid + small alternating out-of-plane perturbation on pucker centers
        val px = DoubleArray(n)
        val py = DoubleArray(n)
        val pz = DoubleArray(n)
        val refX = DoubleArray(n)
        val refY = DoubleArray(n)
        val isPucker = BooleanArray(n)
        val fieldDir = if (params.fieldTargetWell in 1..12) ICO_DIRECTIONS[params.fieldTargetWell - 1]
        else doubleArrayOf(0.0, 0.0, 1.0)

        for (i in 0 until n) {
            val gx = topo.ij[i * 2].toDouble()
            val gy = topo.ij[i * 2 + 1].toDouble()
            refX[i] = gx
            refY[i] = gy
            px[i] = gx
            py[i] = gy
            val pucker = (topo.ij[i * 2] % 2 == 0) && (topo.ij[i * 2 + 1] % 2 == 0)
            isPucker[i] = pucker
            pz[i] = if (pucker) {
                val parity = ((topo.ij[i * 2] / 2) + (topo.ij[i * 2 + 1] / 2)) % 2
                (if (parity == 0) 0.25 else -0.25) + (rng.nextGaussian() * 0.03)
            } else {
                rng.nextGaussian() * 0.015
            }
        }

        val fx = DoubleArray(n)
        val fy = DoubleArray(n)
        val fz = DoubleArray(n)
        val noiseAmp = sqrt(2.0 * max(0.0, params.kT) * params.dt)

        fun wrapDelta(d: Double): Double {
            var v = d
            if (v > halfBox) v -= boxL
            else if (v < -halfBox) v += boxL
            return v
        }

        var lastBondE = 0.0
        var lastBendE = 0.0
        var lastWellE = 0.0

        val bCount = topo.bondsA.size
        val dCount = topo.dihedrals.size / 4

        for (step in 0 until params.steps.coerceIn(1, 240)) {
            fx.fill(0.0)
            fy.fill(0.0)
            fz.fill(0.0)
            var eBond = 0.0
            var eBend = 0.0
            var eWell = 0.0

            // 1) Harmonic bond forces
            for (k in 0 until bCount) {
                val a = topo.bondsA[k]
                val b = topo.bondsB[k]
                val bType = topo.bondTypes[k]
                val r0 = BOND_R0[bType]
                val kb = BOND_K[bType]

                val dx = wrapDelta(px[b] - px[a])
                val dy = wrapDelta(py[b] - py[a])
                val dz = pz[b] - pz[a]
                val r = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-6)
                val dr = r - r0
                eBond += 0.5 * kb * dr * dr
                val fMag = kb * dr / r
                val fxb = fMag * dx
                val fyb = fMag * dy
                val fzb = fMag * dz
                fx[a] += fxb
                fy[a] += fyb
                fz[a] += fzb
                fx[b] -= fxb
                fy[b] -= fyb
                fz[b] -= fzb
            }

            // 2) Out-of-plane dihedral bending stiffness (kappa * (z1 + z2 - z3 - z4) stabilization)
            if (params.kappa > 0.0) {
                for (k in 0 until dCount) {
                    val i1 = topo.dihedrals[k * 4]
                    val i2 = topo.dihedrals[k * 4 + 1]
                    val i3 = topo.dihedrals[k * 4 + 2]
                    val i4 = topo.dihedrals[k * 4 + 3]
                    val bend = (pz[i1] - pz[i2]) + (pz[i4] - pz[i3])
                    eBend += 0.15 * params.kappa * bend * bend
                    val g = -0.3 * params.kappa * bend
                    fz[i1] += g
                    fz[i2] -= g
                    fz[i3] -= g
                    fz[i4] += g
                }
            }

            // 3) 13 icosahedral pucker well potential (skipped when lam == 0 for original 2-state limit) + external field
            for (idx in topo.puckerIndices) {
                val ux = wrapDelta(px[idx] - refX[idx])
                val uy = wrapDelta(py[idx] - refY[idx])
                val uz = pz[idx]

                if (params.lam > 0.0) {
                    var bestW = 0
                    var bestD2 = Double.MAX_VALUE
                    for (w in 0 until 13) {
                        val well = PUCKER_WELLS[w]
                        val wx = ux - well[0]
                        val wy = uy - well[1]
                        val wz = uz - well[2]
                        val d2 = wx * wx + wy * wy + wz * wz
                        if (d2 < bestD2) {
                            bestD2 = d2
                            bestW = w
                        }
                    }
                    val nearest = PUCKER_WELLS[bestW]
                    val rx = ux - nearest[0]
                    val ry = uy - nearest[1]
                    val rz = uz - nearest[2]
                    eWell += 0.5 * params.lam * bestD2
                    fx[idx] -= params.lam * rx
                    fy[idx] -= params.lam * ry
                    fz[idx] -= params.lam * rz
                }

                // External alignment field
                if (params.fieldTargetWell == 0 && abs(params.fieldStrength) > 1e-6) {
                    // Flattening isotropic field toward center state 0
                    fx[idx] -= params.fieldStrength * ux
                    fy[idx] -= params.fieldStrength * uy
                    fz[idx] -= params.fieldStrength * uz
                    eWell += 0.5 * params.fieldStrength * (ux * ux + uy * uy + uz * uz)
                } else if (abs(params.fieldStrength) > 1e-6) {
                    fx[idx] += params.fieldStrength * fieldDir[0]
                    fy[idx] += params.fieldStrength * fieldDir[1]
                    fz[idx] += params.fieldStrength * fieldDir[2]
                    eWell -= params.fieldStrength * (ux * fieldDir[0] + uy * fieldDir[1] + uz * fieldDir[2])
                }
            }

            // 4) Overdamped Langevin update + mild planar anchor for non-pucker frame
            for (i in 0 until n) {
                if (!isPucker[i]) {
                    fx[i] -= 1.2 * wrapDelta(px[i] - refX[i])
                    fy[i] -= 1.2 * wrapDelta(py[i] - refY[i])
                    fz[i] -= 2.0 * pz[i]
                }
                px[i] = (px[i] + params.dt * fx[i] + noiseAmp * rng.nextGaussian() + boxL) % boxL
                py[i] = (py[i] + params.dt * fy[i] + noiseAmp * rng.nextGaussian() + boxL) % boxL
                pz[i] = (pz[i] + params.dt * fz[i] + noiseAmp * rng.nextGaussian()).coerceIn(-1.2, 1.2)
            }

            lastBondE = eBond
            lastBendE = eBend
            lastWellE = eWell
        }

        // Classify L/2 x L/2 pucker centers into 13 states
        val dim = topo.puckerGridDim
        val puckerGrid = IntArray(topo.puckerIndices.size)
        val counts = IntArray(13)
        for (pIdx in topo.puckerIndices.indices) {
            val node = topo.puckerIndices[pIdx]
            val ux = wrapDelta(px[node] - refX[node])
            val uy = wrapDelta(py[node] - refY[node])
            val uz = pz[node]
            var bestW = 0
            var bestD2 = Double.MAX_VALUE
            for (w in 0 until 13) {
                val well = PUCKER_WELLS[w]
                val wx = ux - well[0]
                val wy = uy - well[1]
                val wz = uz - well[2]
                val d2 = wx * wx + wy * wy + wz * wz
                if (d2 < bestD2) {
                    bestD2 = d2
                    bestW = w
                }
            }
            puckerGrid[pIdx] = bestW
            counts[bestW]++
        }

        // Checkerboard order across pucker sublattice (anti-correlated neighbors along z/state)
        var altPairs = 0
        var totalPairs = 0
        for (ry in 0 until dim) {
            for (rx in 0 until dim) {
                val a = puckerGrid[ry * dim + rx]
                val bRight = puckerGrid[ry * dim + ((rx + 1) % dim)]
                val bDown = puckerGrid[((ry + 1) % dim) * dim + rx]
                val za = PUCKER_WELLS[a][2]
                val zr = PUCKER_WELLS[bRight][2]
                val zd = PUCKER_WELLS[bDown][2]
                if ((za >= 0 && zr < 0) || (za < 0 && zr >= 0)) altPairs++
                if ((za >= 0 && zd < 0) || (za < 0 && zd >= 0)) altPairs++
                totalPairs += 2
            }
        }
        val checkerOrder = if (totalPairs > 0) altPairs.toDouble() / totalPairs.toDouble() else 0.0

        val totalPuckers = puckerGrid.size.toDouble().coerceAtLeast(1.0)
        var entropy = 0.0
        var maxCount = 0
        for (w in 0 until 13) {
            if (counts[w] > maxCount) maxCount = counts[w]
            if (counts[w] > 0) {
                val p = counts[w] / totalPuckers
                entropy -= p * ln(p)
            }
        }
        val diversity = (entropy / ln(13.0)).coerceIn(0.0, 1.0)
        val dominant = maxCount / totalPuckers
        val centre = counts[0] / totalPuckers
        val totalE = (lastBondE + lastBendE + lastWellE) / n.toDouble()

        return MatterSimulationResult(
            params = params,
            gridDim = dim,
            energyPerParticle = totalE,
            bondEnergy = lastBondE / n.toDouble(),
            bendingEnergy = lastBendE / n.toDouble(),
            wellEnergy = lastWellE / n.toDouble(),
            checkerOrder = checkerOrder,
            directionDiversity = diversity,
            dominantFraction = dominant,
            centreFraction = centre,
            puckerGrid = puckerGrid,
            settledZ = pz,
        )
    }

    private data class VocabRule(
        val words: List<String>,
        val targetField: String,
        val targetValue: Double,
    )

    private val R16_VOCABULARY = listOf(
        VocabRule(listOf("checker", "alternat", "antiferro", "contrast", "balance", "conflict", "split"), "checker_order", 0.90),
        VocabRule(listOf("explore", "variety", "diverse", "options", "possibilit", "creative", "adapt", "entrop"), "direction_diversity", 0.85),
        VocabRule(listOf("focus", "align", "agree", "together", "commit", "unite", "unify", "direction"), "dominant_fraction", 0.88),
        VocabRule(listOf("rest", "still", "neutral", "centre", "center", "pause", "flat", "quiet", "calm", "ground"), "centre_fraction", 0.82),
        VocabRule(listOf("tension", "stress", "strain", "pressure", "overwhelm", "burnout"), "energy_low", 0.90),
    )

    fun parseIssueTargets(issueText: String): MatterObjectiveSpec {
        val q = issueText.lowercase()
        val matchedWords = mutableListOf<String>()
        val targets = mutableMapOf<String, Double>()
        R16_VOCABULARY.forEach { rule ->
            val hit = rule.words.firstOrNull { w -> q.contains(w) }
            if (hit != null && rule.targetField !in targets) {
                targets[rule.targetField] = rule.targetValue
                matchedWords += hit
            }
        }
        val understood = matchedWords.isNotEmpty()
        val targetName = when {
            "checker_order" in targets -> "Antiferromagnetic Checkerboard Order"
            "centre_fraction" in targets -> "Flat / Center-State Relaxation"
            "direction_diversity" in targets -> "High-Diversity Multi-Well Exploration"
            "energy_low" in targets -> "Low-Tension Relaxed Equilibrium"
            "dominant_fraction" in targets -> "Coherent Aligned Domain"
            else -> "Coherent Aligned Baseline (No direct vocabulary match)"
        }
        val rationale = if (understood) {
            "Mapped r1.6 issue terms [${matchedWords.joinToString()}] -> ${targets.entries.joinToString { "${it.key}=${it.value}" }}."
        } else {
            "None of the issue words directly matched r1.6 targets; showing coherent baseline fallback without claiming word match."
        }
        return MatterObjectiveSpec(
            targetName = targetName,
            understood = understood,
            matchedWords = matchedWords,
            targetChecker = targets["checker_order"],
            targetDiversity = targets["direction_diversity"],
            targetCentre = targets["centre_fraction"],
            targetDominant = targets["dominant_fraction"],
            targetEnergyLow = targets["energy_low"],
            rationale = rationale,
        )
    }

    /**
     * AutoMind Draft -> Improve -> HPO deterministic search over Hanakata sheet parameters.
     */
    fun searchSheetForIssue(
        issueText: String,
        sheetSize: MatterSheetSize = MatterSheetSize.L24,
        context: Context? = null,
    ): MatterSearchResult {
        val obj = parseIssueTargets(issueText)
        fun scorePair(res: MatterSimulationResult): Pair<Double, Double> {
            val parts = mutableListOf<Double>()
            obj.targetChecker?.let { parts += 1.0 - abs(res.checkerOrder - it).coerceIn(0.0, 1.0) }
            obj.targetDiversity?.let { parts += 1.0 - abs(res.directionDiversity - it).coerceIn(0.0, 1.0) }
            obj.targetCentre?.let { parts += 1.0 - abs(res.centreFraction - it).coerceIn(0.0, 1.0) }
            obj.targetDominant?.let { parts += 1.0 - abs(res.dominantFraction - it).coerceIn(0.0, 1.0) }
            obj.targetEnergyLow?.let { want ->
                val got = 1.0 / (1.0 + max(res.energyPerParticle, 0.0))
                parts += 1.0 - abs(got - want).coerceIn(0.0, 1.0)
            }
            if (parts.isEmpty()) {
                parts += 1.0 - abs(res.dominantFraction - 0.82).coerceIn(0.0, 1.0)
                parts += 1.0 - abs(res.checkerOrder - 0.25).coerceIn(0.0, 1.0)
            }
            val quality = (parts.average()).coerceIn(0.0, 1.0)
            val loss = (1.0 - quality) + res.energyPerParticle * 0.04
            return loss to quality
        }

        val simSteps = if (sheetSize == MatterSheetSize.L48) 35 else 75
        // Stage 1: Draft broad regime seeds (including r1.6 lam=0 two-state baseline)
        val drafts = listOf(
            "Low-Temp Aligned" to MatterSimParams(sheetSize = sheetSize, kT = 0.03, lam = 2.0, kappa = 0.35, fieldStrength = 0.75, fieldTargetWell = 1, steps = simSteps),
            "Checkerboard Antiferro" to MatterSimParams(sheetSize = sheetSize, kT = 0.06, lam = 2.2, kappa = 0.08, fieldStrength = 0.05, fieldTargetWell = 1, steps = simSteps),
            "Two-State (lam=0)" to MatterSimParams(sheetSize = sheetSize, kT = 0.10, lam = 0.0, kappa = 0.30, fieldStrength = 0.0, fieldTargetWell = 1, steps = simSteps),
            "Thermal Multi-Well" to MatterSimParams(sheetSize = sheetSize, kT = 0.28, lam = 1.1, kappa = 0.12, fieldStrength = 0.02, fieldTargetWell = 2, steps = simSteps),
            "Flattening Field" to MatterSimParams(sheetSize = sheetSize, kT = 0.04, lam = 1.4, kappa = 0.65, fieldStrength = 0.90, fieldTargetWell = 0, steps = simSteps),
        ).map { (label, p) ->
            val sim = simulate(p, context)
            val (loss, qual) = scorePair(sim)
            MatterCandidateTrial("Draft", label, p, sim, loss, qual)
        }

        val bestDraft = drafts.minBy { it.lossScore }

        // Stage 2: Improve around best draft
        val impSteps = if (sheetSize == MatterSheetSize.L48) 45 else 85
        val improveCandidates = listOf(
            "Refine Stiffness+" to bestDraft.params.copy(kappa = (bestDraft.params.kappa + 0.18).coerceAtMost(1.0), steps = impSteps),
            "Refine Field+" to bestDraft.params.copy(fieldStrength = (bestDraft.params.fieldStrength + 0.25).coerceAtMost(1.2), steps = impSteps),
            "Refine Well Depth+" to bestDraft.params.copy(lam = (bestDraft.params.lam + 0.5).coerceAtMost(3.2), steps = impSteps),
        ).map { (label, p) ->
            val sim = simulate(p, context)
            val (loss, qual) = scorePair(sim)
            MatterCandidateTrial("Improve", label, p, sim, loss, qual)
        }

        val bestImprove = (drafts + improveCandidates).minBy { it.lossScore }

        // Stage 3: Fine HPO temperature & field micro-tuning
        val hpoSteps = if (sheetSize == MatterSheetSize.L48) 55 else 100
        val hpoCandidates = listOf(
            "HPO Cool Anneal" to bestImprove.params.copy(kT = (bestImprove.params.kT * 0.5).coerceAtLeast(0.015), steps = hpoSteps),
            "HPO Warm Jitter" to bestImprove.params.copy(kT = (bestImprove.params.kT * 1.4).coerceAtMost(0.40), steps = hpoSteps),
        ).map { (label, p) ->
            val sim = simulate(p, context)
            val (loss, qual) = scorePair(sim)
            MatterCandidateTrial("HPO", label, p, sim, loss, qual)
        }

        val allTrials = drafts + improveCandidates + hpoCandidates
        val best = allTrials.minBy { it.lossScore }
        return MatterSearchResult(
            issueQuery = issueText,
            objective = obj,
            trials = allTrials,
            bestTrial = best,
        )
    }
}
