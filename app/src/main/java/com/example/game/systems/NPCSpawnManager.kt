package com.example.game.systems

import com.example.game.ai.NPCDifficulty
import com.example.game.ai.NPCPersonality
import com.example.game.core.GameConstants
import com.example.game.entities.NPCWormEntity
import com.example.game.entities.WormEntity
import com.example.game.entities.WormGrowthSystem
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Spawns and resets autonomous NPC worms with unique IDs, distinct original skins,
 * balanced initial weights, safe arena-boundary padding, and player/other-worm spawn separation.
 */
class NPCSpawnManager(
    private val random: Random = Random(5050),
) {
    private data class NpcRosterProfile(
        val ownerId: Long,
        val displayName: String,
        val skinId: String,
        val personality: NPCPersonality,
        val initialWeight: Long,
    )

    private val rosterProfiles: List<NpcRosterProfile> = listOf(
        NpcRosterProfile(101L, "Midas", "bullion_buddy", NPCPersonality.COLLECTOR, 120L),
        NpcRosterProfile(102L, "Viper", "npc_crimson_coral", NPCPersonality.AGGRESSOR, 145L),
        NpcRosterProfile(103L, "Aegis", "sky_glide", NPCPersonality.DEFENDER, 130L),
        NpcRosterProfile(104L, "Snare", "npc_indigo_volt", NPCPersonality.TRAPPER, 160L),
        NpcRosterProfile(105L, "Scavenger", "npc_amber_tangerine", NPCPersonality.OPPORTUNIST, 115L),
        NpcRosterProfile(106L, "Drifter", "mint_banknote", NPCPersonality.EXPLORER, 110L),
        NpcRosterProfile(107L, "Tactician", "royal_sovereign", NPCPersonality.STRATEGIST, 175L),
        NpcRosterProfile(108L, "Vault", "neon_jackpot", NPCPersonality.COLLECTOR, 140L),
        NpcRosterProfile(109L, "Blitz", "npc_magenta_bloom", NPCPersonality.AGGRESSOR, 155L),
        NpcRosterProfile(110L, "Scout", "emerald_dash", NPCPersonality.EXPLORER, 125L),
    )

    fun createInitialNpcs(
        count: Int,
        difficulty: NPCDifficulty,
        playerWorm: WormEntity,
        growthSystem: WormGrowthSystem,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
    ): List<NPCWormEntity> {
        val capped = count.coerceIn(0, GameConstants.MAX_ACTIVE_NPCS.coerceAtMost(rosterProfiles.size))
        val occupiedPositions = ArrayList<Pair<Float, Float>>(capped + 1)
        occupiedPositions.add(playerWorm.headX to playerWorm.headY)

        val result = ArrayList<NPCWormEntity>(capped)
        for (i in 0 until capped) {
            val profile = rosterProfiles[i]
            val (sx, sy) = findSafeSpawnPoint(
                occupiedHeads = occupiedPositions,
                playerX = playerWorm.headX,
                playerY = playerWorm.headY,
                minDistFromPlayer = 950f,
                minDistBetweenNpcs = 750f,
                worldWidth = worldWidth,
                worldHeight = worldHeight,
                boundaryInset = boundaryInset,
            )
            occupiedPositions.add(sx to sy)

            val initialHeading = pickSafeHeadingAwayFromWalls(sx, sy, worldWidth, worldHeight)
            val worm = WormEntity(
                ownerId = profile.ownerId,
                displayName = profile.displayName,
                skinId = profile.skinId,
                isPlayer = false,
                startX = sx,
                startY = sy,
                startHeadingRadians = initialHeading,
                weight = profile.initialWeight,
            )
            growthSystem.reset(worm, initialWeight = profile.initialWeight)

            val npc = NPCWormEntity(
                worm = worm,
                personality = profile.personality,
                difficulty = difficulty,
                seed = profile.ownerId * 7919L + 31L,
                initialWeight = profile.initialWeight,
            )
            // Stagger initial decision delays across NPCs so AI evaluations spread smoothly across frames
            npc.aiState.decisionCooldownSeconds = (i % 6) * 0.04f
            result.add(npc)
        }
        return result
    }

    fun respawnSingleNpc(
        npc: NPCWormEntity,
        allWorms: List<WormEntity>,
        playerWorm: WormEntity,
        growthSystem: WormGrowthSystem,
        difficulty: NPCDifficulty,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
    ) {
        val occupied = ArrayList<Pair<Float, Float>>(allWorms.size)
        for (i in allWorms.indices) {
            val w = allWorms[i]
            if (w.isAlive && w.ownerId != npc.ownerId) {
                occupied.add(w.headX to w.headY)
            }
        }
        val (sx, sy) = findSafeSpawnPoint(
            occupiedHeads = occupied,
            playerX = playerWorm.headX,
            playerY = playerWorm.headY,
            minDistFromPlayer = 1350f,
            minDistBetweenNpcs = 800f,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            boundaryInset = boundaryInset,
        )
        val heading = pickSafeHeadingAwayFromWalls(sx, sy, worldWidth, worldHeight)
        val fairWeight = npc.initialWeight.coerceIn(95L, 190L)
        npc.difficulty = difficulty
        npc.resetAt(
            startX = sx,
            startY = sy,
            startHeadingRadians = heading,
            weight = fairWeight,
            initialDecisionDelaySeconds = random.nextFloat() * 0.15f,
        )
        growthSystem.reset(npc.worm, initialWeight = fairWeight)
    }

    private fun findSafeSpawnPoint(
        occupiedHeads: List<Pair<Float, Float>>,
        playerX: Float,
        playerY: Float,
        minDistFromPlayer: Float,
        minDistBetweenNpcs: Float,
        worldWidth: Float,
        worldHeight: Float,
        boundaryInset: Float,
    ): Pair<Float, Float> {
        val edgeMargin = (boundaryInset + 650f).coerceAtMost(worldWidth * 0.25f)
        val spanX = (worldWidth - edgeMargin * 2f).coerceAtLeast(100f)
        val spanY = (worldHeight - edgeMargin * 2f).coerceAtLeast(100f)

        var bestX = edgeMargin + random.nextFloat() * spanX
        var bestY = edgeMargin + random.nextFloat() * spanY
        var bestMinSeparation = -1f

        repeat(28) {
            val candX = edgeMargin + random.nextFloat() * spanX
            val candY = edgeMargin + random.nextFloat() * spanY
            val distPlayer = hypot(candX - playerX, candY - playerY)
            if (distPlayer < minDistFromPlayer) return@repeat

            var minOther = Float.MAX_VALUE
            for (i in occupiedHeads.indices) {
                val (ox, oy) = occupiedHeads[i]
                val d = hypot(candX - ox, candY - oy)
                if (d < minOther) minOther = d
            }

            if (minOther >= minDistBetweenNpcs) {
                return candX to candY
            }
            if (minOther > bestMinSeparation) {
                bestMinSeparation = minOther
                bestX = candX
                bestY = candY
            }
        }
        return bestX to bestY
    }

    private fun pickSafeHeadingAwayFromWalls(
        spawnX: Float,
        spawnY: Float,
        worldWidth: Float,
        worldHeight: Float,
    ): Float {
        val toCenter = atan2(worldHeight * 0.5f - spawnY, worldWidth * 0.5f - spawnX)
        val offset = (random.nextFloat() - 0.5f) * (PI.toFloat() * 0.65f)
        return WormEntity.normalizeAngle(toCenter + offset)
    }
}
