package com.example.game.combat

import com.example.game.core.CombatConfig
import com.example.game.entities.WormEntity
import com.example.game.money.MoneyPickupCatalog
import com.example.game.money.MoneyPickupType
import com.example.game.money.MoneySpawnManager
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Converts a configurable proportion of an eliminated worm's weight into spread collectible
 * money objects placed around its final path so surviving worms can collect the spoils.
 */
class LootDropManager(
    var config: CombatConfig = CombatConfig(),
    private val random: Random = Random.Default,
) {
    /**
     * Spawns capped, non-stacked collectible loot around [eliminatedWorm]'s body path.
     * Returns the number of collectible items spawned.
     */
    fun dropLootForWorm(
        eliminatedWorm: WormEntity,
        spawnManager: MoneySpawnManager,
    ): Int {
        val totalLootValue = (eliminatedWorm.weight * config.lootConversionRatio)
            .toLong()
            .coerceAtLeast(10L)

        var remaining = totalLootValue
        var spawned = 0
        val maxDrops = config.maxLootDropsPerElimination.coerceAtLeast(1)
        val segCount = eliminatedWorm.segmentCount

        while (remaining > 0L && spawned < maxDrops) {
            val pickedType = chooseLootDenomination(remaining, maxDrops - spawned)
            val def = MoneyPickupCatalog.definitionFor(pickedType)

            // Distribute along the eliminated worm's head and body segments with slight scatter
            val anchorX: Float
            val anchorY: Float
            if (spawned == 0 || segCount <= 0) {
                anchorX = eliminatedWorm.headX
                anchorY = eliminatedWorm.headY
            } else {
                val segIdx = ((spawned.toFloat() / maxDrops) * segCount)
                    .toInt()
                    .coerceIn(0, segCount - 1)
                anchorX = eliminatedWorm.segmentX[segIdx]
                anchorY = eliminatedWorm.segmentY[segIdx]
            }

            val scatterAngle = random.nextFloat() * (2f * PI.toFloat())
            val scatterDist = 18f + random.nextFloat() * 44f
            val dropX = anchorX + cos(scatterAngle) * scatterDist
            val dropY = anchorY + sin(scatterAngle) * scatterDist

            val pickup = spawnManager.spawnDroppedLootAt(pickedType, dropX, dropY) ?: break
            spawned++
            remaining = (remaining - pickup.definition.cashValue).coerceAtLeast(0L)
        }

        return spawned
    }

    private fun chooseLootDenomination(remaining: Long, slotsLeft: Int): MoneyPickupType {
        // Use higher-value denominations first if lots of mass remains so drop count stays compact
        return when {
            remaining >= 100L && (slotsLeft <= 4 || remaining >= 240L) -> MoneyPickupType.GOLD_BAR
            remaining >= 40L -> MoneyPickupType.MONEY_BAG
            remaining >= 15L -> MoneyPickupType.CASH_STACK
            remaining >= 5L -> MoneyPickupType.BANKNOTE_BUNDLE
            else -> MoneyPickupType.GOLD_COIN
        }
    }
}
