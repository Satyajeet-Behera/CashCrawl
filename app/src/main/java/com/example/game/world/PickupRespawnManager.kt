package com.example.game.world

import com.example.game.core.GameConstants
import com.example.game.entities.WormEntity
import com.example.game.money.MoneyPickup
import com.example.game.money.MoneySpawnManager

/**
 * Manages same-location timed respawning for all collected permanent world collectibles.
 *
 * Guarantees:
 * - Every permanent pickup returns to its exact original (originX, originY), ID, and denomination.
 * - Respawning executes across the entire 8,000 x 8,000 world regardless of camera visibility.
 * - If any alive worm head occupies the pickup's collection zone when its timer expires,
 *   reactivation is safely deferred until clear so no instant duplicate collection occurs.
 */
class PickupRespawnManager(
    var respawnDelaySeconds: Float = GameConstants.PICKUP_RESPAWN_DELAY_SECONDS,
    val maxCapacity: Int = GameConstants.MAX_MONEY_POOL_CAPACITY,
) {
    private val pendingSlots = IntArray(maxCapacity)
    private val inPendingQueue = BooleanArray(maxCapacity)
    var pendingCount: Int = 0
        private set

    fun clear() {
        inPendingQueue.fill(false)
        pendingCount = 0
    }

    fun scheduleRespawn(pickup: MoneyPickup) {
        val slot = pickup.slotIndex
        if (slot !in 0 until maxCapacity || !pickup.isPermanentWorldSlot) return
        pickup.respawnTimerSeconds = respawnDelaySeconds.coerceAtLeast(0.05f)
        pickup.waitingForClearance = false
        if (!inPendingQueue[slot]) {
            inPendingQueue[slot] = true
            pendingSlots[pendingCount++] = slot
        }
    }

    fun update(
        dtSeconds: Float,
        aliveWorms: List<WormEntity>,
        spawnManager: MoneySpawnManager,
    ) {
        if (pendingCount == 0 || dtSeconds <= 0f) return

        var writeIdx = 0
        for (i in 0 until pendingCount) {
            val slot = pendingSlots[i]
            val pickup = spawnManager.getPickupAtSlot(slot)
            if (!pickup.isPermanentWorldSlot || pickup.active) {
                inPendingQueue[slot] = false
                continue
            }

            if (pickup.respawnTimerSeconds > 0f) {
                pickup.respawnTimerSeconds = (pickup.respawnTimerSeconds - dtSeconds).coerceAtLeast(0f)
            }

            if (pickup.respawnTimerSeconds <= 0f) {
                val occupiedByHead = isPositionOccupiedByAnyHead(
                    worldX = pickup.originX,
                    worldY = pickup.originY,
                    pickupCollectionRadius = pickup.originDefinition.collectionRadius,
                    worms = aliveWorms,
                )
                if (!occupiedByHead) {
                    spawnManager.reactivatePermanentPickup(pickup)
                    inPendingQueue[slot] = false
                    continue
                } else {
                    pickup.waitingForClearance = true
                }
            }

            pendingSlots[writeIdx++] = slot
        }
        pendingCount = writeIdx
    }

    private fun isPositionOccupiedByAnyHead(
        worldX: Float,
        worldY: Float,
        pickupCollectionRadius: Float,
        worms: List<WormEntity>,
    ): Boolean {
        for (i in worms.indices) {
            val worm = worms[i]
            if (!worm.isAlive) continue
            val safeRadius = worm.headRadius +
                pickupCollectionRadius +
                GameConstants.PICKUP_REACTIVATION_CLEARANCE_PADDING
            val dx = worm.headX - worldX
            val dy = worm.headY - worldY
            if (dx * dx + dy * dy <= safeRadius * safeRadius) {
                return true
            }
        }
        return false
    }
}
