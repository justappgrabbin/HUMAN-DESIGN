package com.example.engine

import android.content.Context

/**
 * How a visitor finds someone else's Indiverse house.
 *
 * Everyone's house is the same six pieces. Where each piece stands in it is the person's own, read from their gate in each
 * dimension: a whole line is one way and a broken line is the other. When a visitor walks in, their house is laid against the
 * host's with the same [Mesh] used everywhere else, one line at a time. A piece the two agree on stands where the host built it.
 * The pieces they differ on trade places among themselves, the lowest going to the highest of them, so a house that differs
 * everywhere is turned right over (roof on the ground) and every piece is still somewhere. Where nothing meshes, the pieces
 * cannot be located at all.
 * The host's own house is never changed: this is worked out for the one who is looking, and it can be traced back to the bits.
 */
enum class IndiverseDimension(val title: String, val frame: ZodiacFrame?) {
    MOVEMENT("Movement", ZodiacFrame.DRACONIC_MEAN),
    EVOLUTION("Evolution", ZodiacFrame.SIDEREAL_FAGAN),
    BEING("Being", ZodiacFrame.TROPICAL),
    DESIGN("Design", ZodiacFrame.DRACONIC_TRUE),

    /** The whole of the other four, never calculated of its own. */
    SPACE("Space", null),
}

enum class PieceRelation {
    /** Both houses have this piece in the same place. */
    SAME_PLACE,

    /** The two houses differ on it, so it stands where the other differing pieces' order puts it. */
    OPPOSITE_SIDE,

    /** Nothing meshes, so there is no telling where it is. */
    NOT_FOUND,
}

/** One of the six pieces, line 1 at the foot of the house and line 6 at the top. */
data class SeenPiece(
    val line: Int,
    /** Where the host built it. */
    val builtAt: Int,
    /** Where the visitor finds it, or null where nothing meshes. */
    val foundAt: Int?,
    val relation: PieceRelation,
)

data class SeenDimension(
    val dimension: IndiverseDimension,
    val hostGate: Int,
    val visitorGate: Int,
    /** The mesh of the visitor's lines against the host's, so what is seen can be traced to where it came from. */
    val mesh: Mesh.Quality,
    val pieces: List<SeenPiece>,
)

data class IndiverseVisit(val dimensions: List<SeenDimension>) {
    fun of(dimension: IndiverseDimension): SeenDimension = dimensions.first { it.dimension == dimension }
}

object IndiverseView {
    /** Movement leads by default. From Being it reads Being, Movement, Space, Design, Evolution. */
    val MOVEMENT_FIRST = listOf(
        IndiverseDimension.MOVEMENT, IndiverseDimension.EVOLUTION, IndiverseDimension.BEING,
        IndiverseDimension.DESIGN, IndiverseDimension.SPACE,
    )
    val BEING_FIRST = listOf(
        IndiverseDimension.BEING, IndiverseDimension.MOVEMENT, IndiverseDimension.SPACE,
        IndiverseDimension.DESIGN, IndiverseDimension.EVOLUTION,
    )

    /** The Sun a person is born under, in each of the four frames. */
    fun houseGates(traits: TwinTraits): Map<ZodiacFrame, Int> =
        ZodiacFrame.entries.associateWith { f -> traits.frame(f).chart.personalityActivations.first { it.body == PlanetBody.SUN }.gate }

    /** A house as six lines bottom first. */
    fun linesOf(gate: Int): String = TwinTriggerEngine.linesOfGate(gate)

    /**
     * Space is what most of the four say line by line. CLOSEST: where two say one thing and two the other, the one on the body
     * (Being) decides, because it is the one that stands on the ground.
     */
    fun whole(gates: Map<ZodiacFrame, Int>): String {
        val four = ZodiacFrame.entries.map { linesOf(gates.getValue(it)) }
        val onTheBody = linesOf(gates.getValue(ZodiacFrame.TROPICAL))
        return (0 until 6).joinToString("") { i ->
            when (four.count { it[i] == '1' }) {
                in 3..4 -> "1"
                in 0..1 -> "0"
                else -> onTheBody[i].toString()
            }
        }
    }

    fun linesIn(dimension: IndiverseDimension, gates: Map<ZodiacFrame, Int>): String =
        dimension.frame?.let { linesOf(gates.getValue(it)) } ?: whole(gates)

    /** What a visitor finds in the host's house, dimension by dimension, in the order whoever is leading reads them. */
    fun visit(
        host: Map<ZodiacFrame, Int>,
        visitor: Map<ZodiacFrame, Int>,
        order: List<IndiverseDimension> = MOVEMENT_FIRST,
    ): IndiverseVisit = IndiverseVisit(
        order.map { d ->
            val h = linesIn(d, host)
            val v = linesIn(d, visitor)
            val mesh = Mesh.of(v, h)
            // CLOSEST: the pieces that differ keep their own set of places but in the opposite order, so none ever shares a place.
            val differing = mesh.differs.sorted()
            val reversed = differing.zip(differing.reversed()).toMap()
            SeenDimension(
                dimension = d,
                hostGate = TwinTriggerEngine.gateOfLines(h),
                visitorGate = TwinTriggerEngine.gateOfLines(v),
                mesh = mesh,
                pieces = (1..6).map { line ->
                    val relation = when {
                        !mesh.meshes -> PieceRelation.NOT_FOUND
                        line in mesh.differs -> PieceRelation.OPPOSITE_SIDE
                        else -> PieceRelation.SAME_PLACE
                    }
                    SeenPiece(
                        line = line,
                        builtAt = line,
                        foundAt = when (relation) {
                            PieceRelation.SAME_PLACE -> line
                            PieceRelation.OPPOSITE_SIDE -> reversed.getValue(line)
                            PieceRelation.NOT_FOUND -> null
                        },
                        relation = relation,
                    )
                },
            )
        },
    )

    /** Two people, worked out from their traits. */
    fun visit(host: TwinTraits, visitor: TwinTraits, order: List<IndiverseDimension> = MOVEMENT_FIRST): IndiverseVisit =
        visit(houseGates(host), houseGates(visitor), order)

    /** From a visitor's birth alone. */
    fun visitFromBirth(host: TwinTraits, visitor: BirthInput, context: Context? = null): IndiverseVisit =
        visit(host, TwinTraitEngine.fromBirth(visitor, context))
}
