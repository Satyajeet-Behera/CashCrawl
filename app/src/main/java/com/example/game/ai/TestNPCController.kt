package com.example.game.ai

import com.example.game.core.GameConstants
import com.example.game.entities.WormEntity
import com.example.game.entities.WormGrowthSystem
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Phase 4 basic test-opponent controller providing predictable wandering NPCs
 * to exercise worm-to-worm combat, self-overlap protection, dropped loot, and live rankings.
 *
 * Intentionally excludes advanced hunting, trapping, personalities, and strategic pathfinding (Phase 5).
 */
class TestNPCController {

    private data class NpcTemplate(
        val ownerId: Long,
        val name: String,
        val skinId: String,
        val initialWeight: Long,
        val spawnAngleRad: Float,
        val spawnDistance: Float,
        val initialHeadingRad: Float,
        val wanderFrequency: Float,
        val wanderAmplitude: Float,
    )

    private val templates = listOf(
        NpcTemplate(101L, "Penny Bot", "sky_glide", 115L, 0.4f, 1150f, 2.3f, 0.65f, 0.55f),
        NpcTemplate(102L, "Mint Bot", "mint_banknote", 145L, 1.5f, 1450f, 3.8f, 0.52f, 0.65f),
        NpcTemplate(103L, "Vault Bot", "royal_sovereign", 180L, 2.6f, 1650f, -0.7f, 0.45f, 0.50f),
        NpcTemplate(104L, "Bullion Bot", "bullion_buddy", 215L, -2.5f, 1500f, 0.5f, 0.60f, 0.60f),
        NpcTemplate(105L, "Jackpot Bot", "neon_jackpot", 130L, -1.4f, 1250f, 1.6f, 0.72f, 0.48f),
        NpcTemplate(106L, "Copper Bot", "emerald_dash", 160L, -0.45f, 1800f, -2.2f, 0.50f, 0.62f),
    )

    fun createTestNpcs(
        count: Int,
        worldCenterX: Float,
        worldCenterY: Float,
        growthSystem: WormGrowthSystem,
    ): List<WormEntity> {
        val capped = count.coerceIn(0, templates.size)
        val result = ArrayList<WormEntity>(capped)
        for (i in 0 until capped) {
            val t = templates[i]
            val sx = (worldCenterX + cos(t.spawnAngleRad) * t.spawnDistance)
                .coerceIn(450f, GameConstants.WORLD_WIDTH - 450f)
            val sy = (worldCenterY + sin(t.spawnAngleRad) * t.spawnDistance)
                .coerceIn(450f, GameConstants.WORLD_HEIGHT - 450f)

            val npc = WormEntity(
                ownerId = t.ownerId,
                displayName = t.name,
                skinId = t.skinId,
                isPlayer = false,
                startX = sx,
                startY = sy,
                startHeadingRadians = t.initialHeadingRad,
                weight = t.initialWeight,
            )
            growthSystem.reset(npc, initialWeight = t.initialWeight)
            result.add(npc)
        }
        return result
    }

    fun resetNpcs(
        npcs: List<WormEntity>,
        worldCenterX: Float,
        worldCenterY: Float,
        growthSystem: WormGrowthSystem,
    ) {
        for (i in npcs.indices) {
            if (i >= templates.size) break
            val t = templates[i]
            val sx = (worldCenterX + cos(t.spawnAngleRad) * t.spawnDistance)
                .coerceIn(450f, GameConstants.WORLD_WIDTH - 450f)
            val sy = (worldCenterY + sin(t.spawnAngleRad) * t.spawnDistance)
                .coerceIn(450f, GameConstants.WORLD_HEIGHT - 450f)
            val npc = npcs[i]
            npc.reset(
                startX = sx,
                startY = sy,
                startHeadingRadians = t.initialHeadingRad,
                initialWeight = t.initialWeight,
            )
            growthSystem.reset(npc, initialWeight = t.initialWeight)
        }
    }

    fun updateSteering(
        npcs: List<WormEntity>,
        worldWidth: Float,
        worldHeight: Float,
        worldTimeSeconds: Float,
    ) {
        val margin = 420f
        for (i in npcs.indices) {
            val npc = npcs[i]
            if (!npc.isAlive) continue

            val t = templates[i % templates.size]
            val nearEdge = npc.headX < margin || npc.headX > worldWidth - margin ||
                npc.headY < margin || npc.headY > worldHeight - margin

            val desiredAngle = if (nearEdge) {
                atan2(worldHeight * 0.5f - npc.headY, worldWidth * 0.5f - npc.headX)
            } else {
                val baseAngle = t.initialHeadingRad + worldTimeSeconds * 0.22f * if (i % 2 == 0) 1f else -1f
                val wave = sin(worldTimeSeconds * t.wanderFrequency + i * 1.3f) * t.wanderAmplitude
                WormEntity.normalizeAngle(baseAngle + wave)
            }

            // Keep test NPC turn rate gentle and predictable
            npc.maxTurnRateRadPerSec = 2.6f
            npc.setSteeringInput(active = true, angleRadians = desiredAngle)
        }
    }
}
