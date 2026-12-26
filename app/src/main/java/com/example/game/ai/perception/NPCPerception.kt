package com.example.game.ai.perception

import com.example.game.core.GameConstants
import com.example.game.entities.NPCWormEntity
import com.example.game.entities.WormEntity
import com.example.game.money.MoneySpawnManager

/**
 * Coordinates bounded local scanning and threat detection for an [NPCWormEntity],
 * updating short-term decaying threat memory without omniscient map knowledge.
 */
class NPCPerception(
    private val scanner: NearbyEntityScanner = NearbyEntityScanner(),
    private val threatDetector: ThreatDetector = ThreatDetector(),
) {
    val environment: PerceivedEnvironment = PerceivedEnvironment()
    val threatAssessment: ThreatAssessment = ThreatAssessment()

    fun perceive(
        npc: NPCWormEntity,
        allWorms: List<WormEntity>,
        spawnManager: MoneySpawnManager,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
    ) {
        val awareness = npc.difficulty.awarenessRadius
        scanner.scanEnvironment(
            selfWorm = npc.worm,
            allWorms = allWorms,
            spawnManager = spawnManager,
            awarenessRadius = awareness,
            outEnv = environment,
        )

        threatDetector.evaluate(
            selfWorm = npc.worm,
            npcState = npc.aiState,
            env = environment,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            boundaryInset = boundaryInset,
            outThreat = threatAssessment,
        )

        if (threatAssessment.hasActiveThreat) {
            npc.aiState.recordThreatMemory(
                x = threatAssessment.nearestThreatX,
                y = threatAssessment.nearestThreatY,
                strength = threatAssessment.opponentDanger,
                durationSeconds = npc.difficulty.threatMemorySeconds,
            )
        }
    }
}
