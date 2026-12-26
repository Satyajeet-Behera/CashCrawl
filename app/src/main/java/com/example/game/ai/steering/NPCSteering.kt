package com.example.game.ai.steering

import com.example.game.ai.NPCDecisionOutput
import com.example.game.ai.NPCMode
import com.example.game.ai.NPCPersonality
import com.example.game.ai.decision.SelectedOpponentTarget
import com.example.game.ai.decision.SelectedPickupTarget
import com.example.game.ai.perception.NPCPerception
import com.example.game.core.GameConstants
import com.example.game.entities.NPCWormEntity
import com.example.game.entities.WormEntity
import com.example.game.world.WorldRegionManager
import kotlin.math.atan2
import kotlin.math.sin

/**
 * Translates chosen [NPCMode], tactical targets, and local hazards into smooth, continuous
 * heading & strategic boost commands while avoiding walls, obstacles, and stationary loops.
 */
class NPCSteering(
    private val boundaryAvoidance: BoundaryAvoidance = BoundaryAvoidance(),
    private val collisionAvoidance: CollisionAvoidance = CollisionAvoidance(boundaryAvoidance),
    private val waypointNavigator: WaypointNavigator = WaypointNavigator(),
) {

    fun computeSteering(
        npc: NPCWormEntity,
        mode: NPCMode,
        perception: NPCPerception,
        pickupTarget: SelectedPickupTarget,
        opponentTarget: SelectedOpponentTarget,
        regionManager: WorldRegionManager,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
        wantsBoost: Boolean,
        utilityScore: Float,
        outDecision: NPCDecisionOutput,
    ) {
        val selfWorm = npc.worm
        val state = npc.aiState

        var targetX = selfWorm.headX
        var targetY = selfWorm.headY
        var rawDesiredHeading = selfWorm.headingRadians

        when (mode) {
            NPCMode.AVOID_BOUNDARY -> {
                rawDesiredHeading = boundaryAvoidance.computeSafeInwardHeading(
                    worm = selfWorm,
                    desiredHeadingRadians = perception.threatAssessment.suggestedEscapeHeading,
                    worldWidth = worldWidth,
                    worldHeight = worldHeight,
                    boundaryInset = boundaryInset,
                )
                targetX = worldWidth * 0.5f
                targetY = worldHeight * 0.5f
                state.targetPickupId = -1L
                state.targetOpponentId = -1L
            }

            NPCMode.EVADE_THREAT -> {
                rawDesiredHeading = perception.threatAssessment.suggestedEscapeHeading
                targetX = selfWorm.headX + kotlin.math.cos(rawDesiredHeading) * 320f
                targetY = selfWorm.headY + kotlin.math.sin(rawDesiredHeading) * 320f
                state.targetPickupId = -1L
                state.targetOpponentId = -1L
            }

            NPCMode.SEEK_CASH -> {
                if (pickupTarget.found) {
                    targetX = pickupTarget.x
                    targetY = pickupTarget.y
                    rawDesiredHeading = atan2(targetY - selfWorm.headY, targetX - selfWorm.headX)
                    state.targetPickupId = pickupTarget.pickupId
                    state.targetOpponentId = -1L
                } else {
                    val (wx, wy) = waypointNavigator.ensureWaypointAndGetTarget(
                        npc = npc,
                        env = perception.environment,
                        regionManager = regionManager,
                        worldWidth = worldWidth,
                        worldHeight = worldHeight,
                        boundaryInset = boundaryInset,
                        preferUnoccupiedRegions = false,
                    )
                    targetX = wx
                    targetY = wy
                    rawDesiredHeading = atan2(wy - selfWorm.headY, wx - selfWorm.headX)
                }
            }

            NPCMode.ATTACK_INTERCEPT -> {
                if (opponentTarget.found) {
                    targetX = opponentTarget.interceptX
                    targetY = opponentTarget.interceptY
                    rawDesiredHeading = atan2(targetY - selfWorm.headY, targetX - selfWorm.headX)
                    state.targetOpponentId = opponentTarget.ownerId
                    state.targetPickupId = -1L
                } else {
                    val (wx, wy) = waypointNavigator.ensureWaypointAndGetTarget(
                        npc = npc,
                        env = perception.environment,
                        regionManager = regionManager,
                        worldWidth = worldWidth,
                        worldHeight = worldHeight,
                        boundaryInset = boundaryInset,
                    )
                    targetX = wx
                    targetY = wy
                    rawDesiredHeading = atan2(wy - selfWorm.headY, wx - selfWorm.headX)
                }
            }

            NPCMode.TRAP_MANEUVER -> {
                if (opponentTarget.found) {
                    // Trappers weave smoothly in curved flanking arcs instead of a rigid straight chase
                    targetX = opponentTarget.trapX
                    targetY = opponentTarget.trapY
                    val baseAngle = atan2(targetY - selfWorm.headY, targetX - selfWorm.headX)
                    val weave = sin(state.decisionCycleCount * 0.45f + state.wanderPhaseOffset) * 0.24f
                    rawDesiredHeading = WormEntity.normalizeAngle(baseAngle + weave * state.preferredFlankSign)
                    state.targetOpponentId = opponentTarget.ownerId
                    state.targetPickupId = -1L
                } else {
                    val (wx, wy) = waypointNavigator.ensureWaypointAndGetTarget(
                        npc = npc,
                        env = perception.environment,
                        regionManager = regionManager,
                        worldWidth = worldWidth,
                        worldHeight = worldHeight,
                        boundaryInset = boundaryInset,
                    )
                    targetX = wx
                    targetY = wy
                    rawDesiredHeading = atan2(wy - selfWorm.headY, wx - selfWorm.headX)
                }
            }

            NPCMode.EXPLORE -> {
                val (wx, wy) = waypointNavigator.ensureWaypointAndGetTarget(
                    npc = npc,
                    env = perception.environment,
                    regionManager = regionManager,
                    worldWidth = worldWidth,
                    worldHeight = worldHeight,
                    boundaryInset = boundaryInset,
                    preferUnoccupiedRegions = npc.personality == NPCPersonality.EXPLORER,
                )
                targetX = wx
                targetY = wy
                val baseAngle = atan2(wy - selfWorm.headY, wx - selfWorm.headX)
                // Gentle natural curve modulation so explorers sweep naturally rather than laser-line marching
                val gentleSway = sin(state.decisionCycleCount * 0.35f + state.wanderPhaseOffset) * 0.14f
                rawDesiredHeading = WormEntity.normalizeAngle(baseAngle + gentleSway)
                state.targetPickupId = -1L
                state.targetOpponentId = -1L
            }
        }

        // Apply predictive collision & boundary avoidance on top of tactical heading
        val safeHeading = collisionAvoidance.chooseSafeHeading(
            npc = npc,
            desiredHeadingRadians = rawDesiredHeading,
            env = perception.environment,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            boundaryInset = boundaryInset,
        )

        // Subtle human-like heading imperfection scaled by NPCDifficulty (zero jitter during urgent evasion)
        val noiseAmplitude = if (mode == NPCMode.AVOID_BOUNDARY || mode == NPCMode.EVADE_THREAT) {
            npc.difficulty.headingNoiseRadians * 0.15f
        } else {
            npc.difficulty.headingNoiseRadians
        }
        val noise = (state.rng.nextFloat() * 2f - 1f) * noiseAmplitude

        outDecision.desiredHeadingRadians = WormEntity.normalizeAngle(safeHeading + noise)
        outDecision.wantsBoost = wantsBoost
        outDecision.mode = mode
        outDecision.targetX = targetX
        outDecision.targetY = targetY
        outDecision.utilityScore = utilityScore
    }
}
