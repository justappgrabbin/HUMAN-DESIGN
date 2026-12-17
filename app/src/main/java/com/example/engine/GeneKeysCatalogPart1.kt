package com.example.engine

data class GeneKeySpec(
    val key: Int,
    val shadow: String,
    val gift: String,
    val siddhi: String,
    val programmingPartner: Int,
    val dilemma: String,
    val repressiveShadow: String,
    val reactiveShadow: String,
    val contemplationPrompt: String,
)

internal object GeneKeysCatalogPart1 {
    val KEYS_1_TO_32: Map<Int, GeneKeySpec> = mapOf(
        1 to GeneKeySpec(
            1, "Entropy", "Freshness", "Beauty", 2,
            "Numbness vs Creative Fire", "Depressive", "Frenzied",
            "Where are you forcing novelty instead of letting original rhythm emerge out of stillness?",
        ),
        2 to GeneKeySpec(
            2, "Dislocation", "Orientation", "Unity", 1,
            "Lostness vs Magnetic Trust", "Lost / Disconnected", "Controlling Direction",
            "What happens when you stop steering and listen to how your body naturally orients?",
        ),
        3 to GeneKeySpec(
            3, "Chaos", "Innovation", "Innocence", 50,
            "Disorder vs Playful Mutation", "Stuck / Paralysed", "Hyperactive / Disruptive",
            "Which apparent mess in your life is actually raw material waiting for patient innovation?",
        ),
        4 to GeneKeySpec(
            4, "Intolerance", "Understanding", "Forgiveness", 49,
            "Mental Rigidity vs Spacious Compassion", "Cynical / Distant", "Moralising / Indignant",
            "What softens when you release the demand for an intellectual answer before offering kindness?",
        ),
        5 to GeneKeySpec(
            5, "Impatience", "Patience", "Timelessness", 35,
            "Rushing Time vs Organic Rhythm", "Fatalistic", "Agitated / Rushed",
            "Notice where hurry masks fear; how does your energy settle when you trust your own timing?",
        ),
        6 to GeneKeySpec(
            6, "Conflict", "Diplomacy", "Peace", 36,
            "Emotional Armour vs Tactful Openness", "Passive / Over-accommodating", "Defensive / Combative",
            "Where can you keep an open emotional boundary without absorbing or attacking another's wave?",
        ),
        7 to GeneKeySpec(
            7, "Division", "Guidance", "Virtue", 13,
            "Power Struggles vs Resonant Leadership", "Dictatorial / Secretive", "Submissive / Rebellious",
            "Are you stepping forward because people invite your clarity, or trying to out-rank opposition?",
        ),
        8 to GeneKeySpec(
            8, "Mediocrity", "Style", "Exquisiteness", 14,
            "Imitation vs Authentic Signal", "Bland / Conformist", "Rebellious for Attention",
            "What would your contribution look like if you stopped editing it to fit an existing template?",
        ),
        9 to GeneKeySpec(
            9, "Inertia", "Determination", "Invincibility", 16,
            "Overwhelm in Details vs Patient Focus", "Lethargic / Distracted", "Obsessive / Fixated",
            "Which single small action repeated quietly today builds unstoppable momentum?",
        ),
        10 to GeneKeySpec(
            10, "Self-Obsession", "Naturalness", "Being", 15,
            "Narcissistic Comparison vs Ease in Skin", "Self-Denying", "Vain / Self-Preoccupied",
            "Notice how effortless presence feels the moment you stop rehearsing how you appear.",
        ),
        11 to GeneKeySpec(
            11, "Obscurity", "Idealism", "Light", 12,
            "Lost in Illusion vs Inspired Vision", "Daydreaming / Unfocussed", "Dogmatic Fanatic",
            "Which recurring image or idea deserves practical grounding rather than endless mental loops?",
        ),
        12 to GeneKeySpec(
            12, "Vanity", "Discrimination", "Purity", 11,
            "Emotional Masking vs Pure Articulation", "Mute / Withdrawn", "Elitist / Condescending",
            "Wait for the right mood and listener—does this word arise from sincerity or performance?",
        ),
        13 to GeneKeySpec(
            13, "Discord", "Discernment", "Empathy", 7,
            "Selective Hearing vs Deep Witnessing", "Gossiping / Curious", "Secretive / Cynical",
            "What story from your past becomes wise counsel when heard without blame?",
        ),
        14 to GeneKeySpec(
            14, "Compromise", "Competence", "Bounteousness", 8,
            "Selling Out Vitality vs Devoted Craft", "Subservient / Drained", "Greedy / Exploitative",
            "Where are you trading your living energy for security instead of backing what truly excites you?",
        ),
        15 to GeneKeySpec(
            15, "Dullness", "Magnetism", "Florescence", 10,
            "Grey Monotony vs Natural Extremes", "Apathetic / Flat", "Erratic / Extreme",
            "What swings in your daily rhythm are actually healthy seasons rather than flaws to flatten?",
        ),
        16 to GeneKeySpec(
            16, "Indifference", "Versatility", "Mastery", 9,
            "Skimming vs Wholehearted Skill", "Numb / Unengaged", "Dilettante / Scattered",
            "What craft calls for your full enthusiasm long enough for repetition to turn into fluency?",
        ),
        17 to GeneKeySpec(
            17, "Opinion", "Far-Sightedness", "Omniscience", 18,
            "Argument vs Pattern Synthesis", "Uncertain / Agreeable", "Dogmatic / Argumentative",
            "Can you hold your perspective lightly enough to include the grain of truth in the opposite view?",
        ),
        18 to GeneKeySpec(
            18, "Judgement", "Integrity", "Perfection", 17,
            "Fault-Finding vs Constructive Repair", "Inferiority / Self-Blame", "Hyper-Critical",
            "Before pointing out what is broken, ask: does correcting this actually serve life and love here?",
        ),
        19 to GeneKeySpec(
            19, "Co-Dependence", "Sensitivity", "Sacrifice", 33,
            "Emotional Neediness vs Attuned Sovereignty", "Clingy / Needy", "Isolated / Aloof",
            "Where can you feel another's mood acutely while still honouring your own breathing space?",
        ),
        20 to GeneKeySpec(
            20, "Superficiality", "Self-Assurance", "Presence", 34,
            "Busy Mind vs Embodied Now", "Absent / Scattered", "Hyper-Verbal / Hectic",
            "Pause mid-sentence: is this action emerging from quiet presence or restless distraction?",
        ),
        21 to GeneKeySpec(
            21, "Control", "Authority", "Valour", 48,
            "Micromanagement vs Calm Stewardship", "Submissive / Victimised", "Domineering / Rigid",
            "Where are you gripping outcomes out of anxiety where clear delegation would restore trust?",
        ),
        22 to GeneKeySpec(
            22, "Dishonour", "Graciousness", "Grace", 47,
            "Moody Blame vs Emotional Dignity", "Sullen / Unworthy", "Haughty / Theatrical",
            "When a dark wave passes through your feelings, how can you remain courteous toward yourself and others?",
        ),
        23 to GeneKeySpec(
            23, "Complexity", "Simplicity", "Quintessence", 43,
            "Over-Explaining vs Distilled Essence", "Mute / Incoherent", "Verbose / Fragmented",
            "If you had only one clear sentence to express your insight today, what would remain?",
        ),
        24 to GeneKeySpec(
            24, "Addiction", "Invention", "Silence", 44,
            "Compulsive Loops vs Creative Breakthrough", "Compulsive Repetition", "Restless Craving",
            "Which mental loop wants to be felt directly in stillness rather than silenced by distraction?",
        ),
        25 to GeneKeySpec(
            25, "Constriction", "Acceptance", "Universal Love", 46,
            "Wounded Guarding vs Tender Heart", "Frozen / Cold", "Martyred / Hypersensitive",
            "Can you meet today's imperfection without contracting your chest or hardening your humour?",
        ),
        26 to GeneKeySpec(
            26, "Pride", "Artfulness", "Invisibility", 45,
            "Ego Persuasion vs Heart-Led Craft", "Boastful / Insecure", "Manipulative / Grandiose",
            "Does this pitch genuinely serve the listener, or is ego seeking applause?",
        ),
        27 to GeneKeySpec(
            27, "Selfishness", "Altruism", "Selflessness", 28,
            "Scarcity Care vs Nourishing Abundance", "Self-Neglecting", "Self-Centred / Hoarding",
            "Have you nourished your own body well enough today that generosity flows naturally?",
        ),
        28 to GeneKeySpec(
            28, "Purposelessness", "Totality", "Immortality", 27,
            "Fear of Meaninglessness vs Bold Engagement", "Nihilistic / Hopeless", "Reckless Gambler",
            "What struggle feels undeniably worth entering with your whole heart regardless of guarantees?",
        ),
        29 to GeneKeySpec(
            29, "Half-Heartedness", "Commitment", "Devotion", 30,
            "Scattered Promises vs Clean Yes", "Over-Committed", "Fickle / Non-Committal",
            "Which half-kept obligation needs a clean completion or honest release so your true yes shines?",
        ),
        30 to GeneKeySpec(
            30, "Desire", "Lightness", "Rapture", 29,
            "Grasping Hunger vs Playful Yearning", "Jaded / Cynical", "Dramatic / Consumed",
            "How does desire feel when you enjoy the spark of longing without clinging to a fixed outcome?",
        ),
        31 to GeneKeySpec(
            31, "Arrogance", "Leadership", "Humility", 41,
            "Ego Spokesperson vs Servant Voice", "Self-Effacing / Timid", "Condescending / Vain",
            "Speak from tested observation rather than status; real authority never needs to boast.",
        ),
        32 to GeneKeySpec(
            32, "Failure", "Preservation", "Veneration", 42,
            "Fear of Loss vs Wise Continuity", "Paranoid / Stagnant", "Workaholic / Rigid",
            "What enduring value in your life is already proving steady across changing seasons?",
        ),
    )
}
