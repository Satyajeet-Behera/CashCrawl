package com.example.game.ai

import com.example.game.core.BoostConfig
import com.example.game.core.GameConstants
import com.example.game.entities.NPCWormEntity
import com.example.game.entities.WormEntity
import com.example.game.entities.WormGrowthSystem
import com.example.game.money.MoneySpawnManager
import com.example.game.world.WorldRegionManager

/**
 * Updates all active [NPCWormEntity] instances every fixed simulation step:
 * 1. Invokes [NPCBrain.tickBrain] (staggered heavy perception/utility decisions + continuous steering).
 * 2. Applies continuous directional steering (NPCs never become stationary).
 * 3. Drives fair mass-consuming boosting through each NPC's [com.example.input.BoostController].
 */
class NPCController(
    private val sharedBrain: NPCBrain = NPCBrain(),
) {
    var boostEnabled: Boolean = true
    var boostConfig: BoostConfig = BoostConfig()

    fun updateAll(
        npcs: List<NPCWormEntity>,
        allWorms: List<WormEntity>,
        spawnManager: MoneySpawnManager,
        regionManager: WorldRegionManager,
        growthSystem: WormGrowthSystem,
        dtSeconds: Float,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
    ) {
        if (dtSeconds <= 0f) return

        for (i in npcs.indices) {
            val npc = npcs[i]
            val worm = npc.worm
            if (!worm.isAlive) continue

            npc.boostController.config = boostConfig
            worm.maxTurnRateRadPerSec = npc.personality.traits.turnRateRadPerSec

            sharedBrain.tickBrain(
                npc = npc,
                dtSeconds = dtSeconds,
                allWorms = allWorms,
                spawnManager = spawnManager,
                regionManager = regionManager,
                worldWidth = worldWidth,
                worldHeight = worldHeight,
                boundaryInset = boundaryInset,
            )

            // Apply continuous steering heading — worm moves forward at full base/boost speed every step
            worm.setSteeringInput(
                active = true,
                angleRadians = npc.aiState.desiredHeadingRadians,
            )

            // Fair boost application: identical speed & mass consumption rules as the player
            val allowBoost = boostEnabled && npc.aiState.wantsBoost
            npc.boostController.updateBoost(
                worm = worm,
                boostRequested = allowBoost,
                growthSystem = growthSystem,
                dtSeconds = dtSeconds,
            )
        }
    }

    /**
     * Forces immediate full evaluation for all alive NPCs (useful for deterministic unit tests).
     */
    fun forceEvaluateAll(
        npcs: List<NPCWormEntity>,
        allWorms: List<WormEntity>,
        spawnManager: MoneySpawnManager,
        regionManager: WorldRegionManager,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
    ) {
        for (i in npcs.indices) {
            val npc = npcs[i]
            if (!npc.isAlive) continue
            sharedBrain.tickBrain(
                npc = npc,
                dtSeconds = 0f,
                allWorms = allWorms,
                spawnManager = spawnManager,
                regionManager = regionManager,
                worldWidth = worldWidth,
                worldHeight = worldHeight,
                boundaryInset = boundaryInset,
                forceImmediateDecision = true,
            )
        }
    }
}
