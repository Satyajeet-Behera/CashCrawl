package com.example.game.systems

import com.example.game.ai.NPCController
import com.example.game.ai.NPCDifficulty
import com.example.game.core.GameConstants
import com.example.game.entities.NPCWormEntity
import com.example.game.entities.WormEntity
import com.example.game.entities.WormGrowthSystem
import com.example.game.money.MoneySpawnManager
import com.example.game.world.WorldRegionManager

/**
 * Manages the active NPC arena population:
 * - Maintains a configurable bounded population (default 8, max [GameConstants.MAX_ACTIVE_NPCS]).
 * - Immediately cleans up AI state when an NPC is eliminated.
 * - Handles safe delayed replacement respawns away from the player without infinite population growth.
 */
class NPCPopulationManager(
    val spawnManager: NPCSpawnManager = NPCSpawnManager(),
    val controller: NPCController = NPCController(),
) {
    val npcs: MutableList<NPCWormEntity> = ArrayList(GameConstants.MAX_ACTIVE_NPCS)
    private val respawnDelayTimers = FloatArray(GameConstants.MAX_ACTIVE_NPCS)

    var targetActiveCount: Int = GameConstants.TEST_NPC_COUNT
        private set
    var difficulty: NPCDifficulty = NPCDifficulty.NORMAL
        private set
    var autoRespawnEnabled: Boolean = true
    var respawnDelaySeconds: Float = 3.2f

    fun initializePopulation(
        desiredCount: Int = targetActiveCount,
        difficulty: NPCDifficulty = this.difficulty,
        playerWorm: WormEntity,
        growthSystem: WormGrowthSystem,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
        outAllWorms: MutableList<WormEntity>,
        outNpcWorms: MutableList<WormEntity>,
    ) {
        this.difficulty = difficulty
        this.targetActiveCount = desiredCount.coerceIn(0, GameConstants.MAX_ACTIVE_NPCS)
        npcs.clear()
        respawnDelayTimers.fill(-1f)

        val created = spawnManager.createInitialNpcs(
            count = targetActiveCount,
            difficulty = difficulty,
            playerWorm = playerWorm,
            growthSystem = growthSystem,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            boundaryInset = boundaryInset,
        )
        npcs.addAll(created)
        syncWormLists(playerWorm, outAllWorms, outNpcWorms)
    }

    fun resetPopulation(
        playerWorm: WormEntity,
        growthSystem: WormGrowthSystem,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
        outAllWorms: MutableList<WormEntity>,
        outNpcWorms: MutableList<WormEntity>,
    ) {
        initializePopulation(
            desiredCount = targetActiveCount,
            difficulty = difficulty,
            playerWorm = playerWorm,
            growthSystem = growthSystem,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            boundaryInset = boundaryInset,
            outAllWorms = outAllWorms,
            outNpcWorms = outNpcWorms,
        )
    }

    fun configure(desiredCount: Int, newDifficulty: NPCDifficulty) {
        val clamped = desiredCount.coerceIn(0, GameConstants.MAX_ACTIVE_NPCS)
        targetActiveCount = clamped
        difficulty = newDifficulty
        for (i in npcs.indices) {
            npcs[i].difficulty = newDifficulty
        }
    }

    fun updateAI(
        dtSeconds: Float,
        allWorms: List<WormEntity>,
        moneySpawnManager: MoneySpawnManager,
        regionManager: WorldRegionManager,
        growthSystem: WormGrowthSystem,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
    ) {
        controller.updateAll(
            npcs = npcs,
            allWorms = allWorms,
            spawnManager = moneySpawnManager,
            regionManager = regionManager,
            growthSystem = growthSystem,
            dtSeconds = dtSeconds,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            boundaryInset = boundaryInset,
        )
    }

    fun onEliminationsProcessed() {
        for (i in npcs.indices) {
            val npc = npcs[i]
            if (!npc.isAlive && respawnDelayTimers[i] < 0f) {
                npc.deactivateAfterElimination()
                respawnDelayTimers[i] = respawnDelaySeconds
            }
        }
    }

    fun updateRespawnQueue(
        dtSeconds: Float,
        allWorms: List<WormEntity>,
        playerWorm: WormEntity,
        growthSystem: WormGrowthSystem,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
    ) {
        if (!autoRespawnEnabled || dtSeconds <= 0f) return

        var currentAliveCount = 0
        for (i in npcs.indices) {
            if (npcs[i].isAlive) currentAliveCount++
        }

        for (i in npcs.indices) {
            val npc = npcs[i]
            if (npc.isAlive) {
                respawnDelayTimers[i] = -1f
                continue
            }
            if (currentAliveCount >= targetActiveCount) continue
            if (respawnDelayTimers[i] < 0f) {
                respawnDelayTimers[i] = respawnDelaySeconds
            }
            respawnDelayTimers[i] -= dtSeconds
            if (respawnDelayTimers[i] <= 0f) {
                spawnManager.respawnSingleNpc(
                    npc = npc,
                    allWorms = allWorms,
                    playerWorm = playerWorm,
                    growthSystem = growthSystem,
                    difficulty = difficulty,
                    worldWidth = worldWidth,
                    worldHeight = worldHeight,
                    boundaryInset = boundaryInset,
                )
                respawnDelayTimers[i] = -1f
                currentAliveCount++
            }
        }
    }

    fun activeAliveCount(): Int {
        var count = 0
        for (i in npcs.indices) {
            if (npcs[i].isAlive) count++
        }
        return count
    }

    private fun syncWormLists(
        playerWorm: WormEntity,
        outAllWorms: MutableList<WormEntity>,
        outNpcWorms: MutableList<WormEntity>,
    ) {
        outNpcWorms.clear()
        outAllWorms.clear()
        outAllWorms.add(playerWorm)
        for (i in npcs.indices) {
            val worm = npcs[i].worm
            outNpcWorms.add(worm)
            outAllWorms.add(worm)
        }
    }
}
