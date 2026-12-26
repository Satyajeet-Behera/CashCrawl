package com.example.game.ai

/**
 * Configurable NPC AI difficulty levels.
 * Fairness guarantee: difficulty tunes awareness, reaction cadence, predictive lookahead,
 * and tactical precision — never speed hacks, collision immunity, mass cheats, or full-map omniscience.
 */
enum class NPCDifficulty(
    val displayName: String,
    val awarenessRadius: Float,
    val decisionIntervalMultiplier: Float,
    val predictionHorizonSeconds: Float,
    val evasionSkill: Float,
    val attackPrecision: Float,
    val headingNoiseRadians: Float,
    val boostWillingness: Float,
    val threatMemorySeconds: Float,
) {
    EASY(
        displayName = "Easy",
        awarenessRadius = 620f,
        decisionIntervalMultiplier = 1.45f,
        predictionHorizonSeconds = 0.28f,
        evasionSkill = 0.58f,
        attackPrecision = 0.45f,
        headingNoiseRadians = 0.24f,
        boostWillingness = 0.30f,
        threatMemorySeconds = 1.2f,
    ),
    NORMAL(
        displayName = "Normal",
        awarenessRadius = 860f,
        decisionIntervalMultiplier = 1.0f,
        predictionHorizonSeconds = 0.48f,
        evasionSkill = 0.80f,
        attackPrecision = 0.72f,
        headingNoiseRadians = 0.13f,
        boostWillingness = 0.65f,
        threatMemorySeconds = 2.0f,
    ),
    HARD(
        displayName = "Hard",
        awarenessRadius = 1040f,
        decisionIntervalMultiplier = 0.78f,
        predictionHorizonSeconds = 0.66f,
        evasionSkill = 0.93f,
        attackPrecision = 0.88f,
        headingNoiseRadians = 0.07f,
        boostWillingness = 0.85f,
        threatMemorySeconds = 2.6f,
    ),
    EXPERT(
        displayName = "Expert",
        awarenessRadius = 1180f,
        decisionIntervalMultiplier = 0.62f,
        predictionHorizonSeconds = 0.82f,
        evasionSkill = 0.98f,
        attackPrecision = 0.96f,
        headingNoiseRadians = 0.04f,
        boostWillingness = 0.96f,
        threatMemorySeconds = 3.2f,
    ),
}
