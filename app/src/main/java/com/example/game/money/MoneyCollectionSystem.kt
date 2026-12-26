package com.example.game.money

import com.example.game.core.GameConstants
import com.example.game.entities.WormEntity
import com.example.game.entities.WormGrowthSystem
import com.example.game.world.WorldRegionManager

/**
 * Reusable zero-allocation summary of all pickups collected by a worm in a single fixed step.
 */
class CollectionTickSummary {
    var collectedCount: Int = 0
    var totalCash: Long = 0L
    var totalGrowth: Float = 0f
    var goldCoinCount: Int = 0
    var maxSingleCashValue: Long = 0L

    fun reset() {
        collectedCount = 0
        totalCash = 0L
        totalGrowth = 0f
        goldCoinCount = 0
        maxSingleCashValue = 0L
    }
}

/**
 * Central head-based money collection system designed for both the player worm (Phase 3)
 * and upcoming AI NPC worms (Phase 4).
 *
 * Uses [WorldRegionManager] spatial cells to inspect only nearby pickups, guarantees each pickup
 * can only be collected once, updates [WormGrowthSystem], and triggers world-wide replacement spawning.
 */
class MoneyCollectionSystem {

    fun collectForWorm(
        worm: WormEntity,
        spawnManager: MoneySpawnManager,
        regionManager: WorldRegionManager,
        growthSystem: WormGrowthSystem,
        matchStatistics: PlayerMatchStatistics? = null,
        onEffectTriggered: ((x: Float, y: Float, definition: MoneyPickupDefinition) -> Unit)? = null,
        outSummary: CollectionTickSummary? = null,
    ): Int {
        outSummary?.reset()

        val headX = worm.headX
        val headY = worm.headY
        val headRadius = worm.headRadius
        val searchRadius = headRadius + GameConstants.PICKUP_DEFAULT_MAX_RADIUS

        var collectedNow = 0
        regionManager.forEachSlotInBounds(
            minX = headX - searchRadius,
            minY = headY - searchRadius,
            maxX = headX + searchRadius,
            maxY = headY + searchRadius,
        ) { slot ->
            val pickup = spawnManager.getPickupAtSlot(slot)
            if (!pickup.active || pickup.collected) return@forEachSlotInBounds

            val def = pickup.definition
            val triggerRadius = headRadius + def.collectionRadius
            val dx = pickup.x - headX
            val dy = pickup.y - headY
            if (dx * dx + dy * dy <= triggerRadius * triggerRadius) {
                if (pickup.markCollected()) {
                    collectedNow++
                    growthSystem.addGrowth(worm, def.growthValue)
                    matchStatistics?.recordPickup(def, worm.weight)

                    if (outSummary != null) {
                        outSummary.collectedCount++
                        outSummary.totalCash += def.cashValue
                        outSummary.totalGrowth += def.growthValue
                        if (def.type == MoneyPickupType.GOLD_COIN) {
                            outSummary.goldCoinCount++
                        }
                        if (def.cashValue > outSummary.maxSingleCashValue) {
                            outSummary.maxSingleCashValue = def.cashValue
                        }
                    }

                    onEffectTriggered?.invoke(pickup.x, pickup.y, def)
                    spawnManager.recyclePickup(pickup)
                    spawnManager.maintainPopulation(
                        avoidX = headX,
                        avoidY = headY,
                        avoidRadius = headRadius,
                    )
                }
            }
        }
        return collectedNow
    }
}
