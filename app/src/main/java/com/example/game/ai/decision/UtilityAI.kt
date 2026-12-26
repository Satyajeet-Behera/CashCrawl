package com.example.game.ai.decision

import com.example.game.ai.NPCMode
import com.example.game.ai.perception.ThreatAssessment
import com.example.game.entities.NPCWormEntity

/**
 * Evaluates normalized utility scores for every candidate [NPCMode] given current perception,
 * personality traits, weight/growth status, and threat level.
 */
data class UtilityScores(
    var avoidBoundary: Float = 0f,
    var evadeThreat: Float = 0f,
    var seekCash: Float = 0f,
    var attackIntercept: Float = 0f,
    var trapManeuver: Float = 0f,
    var explore: Float = 0f,
) {
    fun bestMode(): NPCMode {
        var bestMode = NPCMode.EXPLORE
        var bestVal = explore
        if (seekCash > bestVal) {
            bestVal = seekCash
            bestMode = NPCMode.SEEK_CASH
        }
        if (attackIntercept > bestVal) {
            bestVal = attackIntercept
            bestMode = NPCMode.ATTACK_INTERCEPT
        }
        if (trapManeuver > bestVal) {
            bestVal = trapManeuver
            bestMode = NPCMode.TRAP_MANEUVER
        }
        if (evadeThreat > bestVal) {
            bestVal = evadeThreat
            bestMode = NPCMode.EVADE_THREAT
        }
        if (avoidBoundary > bestVal) {
            bestVal = avoidBoundary
            bestMode = NPCMode.AVOID_BOUNDARY
        }
        return bestMode
    }

    fun scoreFor(mode: NPCMode): Float = when (mode) {
        NPCMode.AVOID_BOUNDARY -> avoidBoundary
        NPCMode.EVADE_THREAT -> evadeThreat
        NPCMode.SEEK_CASH -> seekCash
        NPCMode.ATTACK_INTERCEPT -> attackIntercept
        NPCMode.TRAP_MANEUVER -> trapManeuver
        NPCMode.EXPLORE -> explore
    }
}

class UtilityAI {

    fun computeUtilities(
        npc: NPCWormEntity,
        threat: ThreatAssessment,
        pickupTarget: SelectedPickupTarget,
        opponentTarget: SelectedOpponentTarget,
        outScores: UtilityScores,
    ) {
        val traits = npc.personality.traits
        val difficulty = npc.difficulty
        val currentWeight = npc.worm.weight

        // 1. Boundary avoidance escalates exponentially close to the deadly square perimeter
        outScores.avoidBoundary = when {
            threat.distanceToNearestBoundary < 180f -> 3.0f
            threat.boundaryDanger > 0.35f -> threat.boundaryDanger * 2.15f
            else -> threat.boundaryDanger * 0.65f
        }

        // 2. Threat evasion scales with opponent proximity, relative size, and personality safety weight
        val imminentBoost = if (threat.immediateCollisionImminent) 1.15f else 0f
        val evasionScale = traits.safetyWeight * (0.65f + difficulty.evasionSkill * 0.45f)
        outScores.evadeThreat = (threat.opponentDanger * evasionScale * (1.1f - traits.riskTolerance * 0.35f)) +
            imminentBoost

        // 3. Cash collection utility
        outScores.seekCash = if (pickupTarget.found) {
            val earlyGameHunger = if (currentWeight < 160L) 1.18f else 0.96f
            val baseCashUtility = (pickupTarget.desirabilityScore * 0.16f).coerceIn(0.28f, 1.45f)
            baseCashUtility * traits.cashPriority * earlyGameHunger
        } else {
            0.05f
        }

        // 4. Aggressive interception utility (dampened when immediate survival threat is high)
        val attackSafetyGate = if (threat.opponentDanger > 0.72f || threat.boundaryDanger > 0.55f) 0.25f else 1f
        outScores.attackIntercept = if (opponentTarget.found) {
            opponentTarget.opportunityScore * traits.aggressionWeight * difficulty.attackPrecision * attackSafetyGate
        } else {
            0f
        }

        // 5. Curved trapping utility (stronger when NPC has decent body length >= 20 segments)
        val lengthFactor = (npc.worm.segmentCount / 22f).coerceIn(0.55f, 1.35f)
        outScores.trapManeuver = if (opponentTarget.found) {
            opponentTarget.opportunityScore * traits.trapperBias * lengthFactor * difficulty.attackPrecision * attackSafetyGate
        } else {
            0f
        }

        // 6. Exploration baseline (ensures continuous roving across sparse sectors when pickups/opponents are scarce)
        outScores.explore = (0.42f * traits.explorationWeight) +
            if (!pickupTarget.found) 0.38f else 0f
    }
}
