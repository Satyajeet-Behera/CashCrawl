package com.example.game.ai

import com.example.game.core.GameConstants
import kotlin.random.Random

/**
 * Discrete high-level tactical states used by an NPC worm's AI state machine.
 */
enum class NPCMode {
    EXPLORE,
    SEEK_CASH,
    ATTACK_INTERCEPT,
    TRAP_MANEUVER,
    EVADE_THREAT,
    AVOID_BOUNDARY,
}

/**
 * Output decision produced by [NPCBrain] and applied every frame without pausing movement.
 */
data class NPCDecisionOutput(
    var desiredHeadingRadians: Float = 0f,
    var wantsBoost: Boolean = false,
    var mode: NPCMode = NPCMode.EXPLORE,
    var targetX: Float = GameConstants.WORLD_CENTER_X,
    var targetY: Float = GameConstants.WORLD_CENTER_Y,
    var utilityScore: Float = 0f,
)

/**
 * Independent per-NPC AI runtime state, including its own seeded RNG, staggered decision cooldown,
 * exploration waypoint, and short-term decaying threat memory (no full-map omniscience).
 */
class NPCState(
    seed: Long,
    initialHeadingRadians: Float = 0f,
) {
    val rng: Random = Random(seed)

    var currentMode: NPCMode = NPCMode.EXPLORE
    var desiredHeadingRadians: Float = initialHeadingRadians
    var wantsBoost: Boolean = false

    // Staggered AI re-evaluation timer so NPCs stay responsive while never computing full utility every tick
    var decisionCooldownSeconds: Float = 0f
    var decisionCycleCount: Int = 0

    // Independent exploration waypoint & sector tracking
    var waypointX: Float = GameConstants.WORLD_CENTER_X
    var waypointY: Float = GameConstants.WORLD_CENTER_Y
    var hasWaypoint: Boolean = false
    var currentTargetRegion: Int = -1
    var waypointTimerSeconds: Float = 0f

    // Current selected tactical target (pickup or opponent)
    var targetPickupId: Long = -1L
    var targetOpponentId: Long = -1L
    var targetX: Float = GameConstants.WORLD_CENTER_X
    var targetY: Float = GameConstants.WORLD_CENTER_Y

    // Short-term threat memory (fades out once opponent leaves awareness range)
    var hasThreatMemory: Boolean = false
    var lastThreatX: Float = 0f
    var lastThreatY: Float = 0f
    var lastThreatStrength: Float = 0f
    var threatMemoryRemainingSeconds: Float = 0f

    // Curved flanking direction preference (+1f or -1f) for natural non-identical paths
    var preferredFlankSign: Float = if (rng.nextBoolean()) 1f else -1f
    var wanderPhaseOffset: Float = rng.nextFloat() * 6.2831855f
    var modeHoldTimerSeconds: Float = 0f

    fun reset(initialHeadingRadians: Float, startX: Float, startY: Float, initialCooldown: Float) {
        currentMode = NPCMode.EXPLORE
        desiredHeadingRadians = initialHeadingRadians
        wantsBoost = false
        decisionCooldownSeconds = initialCooldown
        decisionCycleCount = 0
        waypointX = startX
        waypointY = startY
        hasWaypoint = false
        currentTargetRegion = -1
        waypointTimerSeconds = 0f
        targetPickupId = -1L
        targetOpponentId = -1L
        targetX = startX
        targetY = startY
        clearThreatMemory()
        preferredFlankSign = if (rng.nextBoolean()) 1f else -1f
        modeHoldTimerSeconds = 0f
    }

    fun recordThreatMemory(x: Float, y: Float, strength: Float, durationSeconds: Float) {
        hasThreatMemory = true
        lastThreatX = x
        lastThreatY = y
        lastThreatStrength = strength
        threatMemoryRemainingSeconds = durationSeconds
    }

    fun decayTimers(dtSeconds: Float) {
        if (dtSeconds <= 0f) return
        if (decisionCooldownSeconds > 0f) {
            decisionCooldownSeconds = (decisionCooldownSeconds - dtSeconds).coerceAtLeast(0f)
        }
        if (waypointTimerSeconds > 0f) {
            waypointTimerSeconds = (waypointTimerSeconds - dtSeconds).coerceAtLeast(0f)
        }
        if (modeHoldTimerSeconds > 0f) {
            modeHoldTimerSeconds = (modeHoldTimerSeconds - dtSeconds).coerceAtLeast(0f)
        }
        if (hasThreatMemory) {
            threatMemoryRemainingSeconds -= dtSeconds
            if (threatMemoryRemainingSeconds <= 0f) {
                clearThreatMemory()
            }
        }
    }

    fun clearThreatMemory() {
        hasThreatMemory = false
        lastThreatX = 0f
        lastThreatY = 0f
        lastThreatStrength = 0f
        threatMemoryRemainingSeconds = 0f
    }
}
