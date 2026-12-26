package com.example.game.world

import com.example.game.core.GameConstants
import com.example.game.money.MoneyPickup

/**
 * Maintains distinct tracking for fixed permanent world-pickup slots (preserving original
 * ID, coordinates, and denomination) separately from temporary elimination dropped loot.
 */
class WorldPickupRegistry(
    val maxCapacity: Int = GameConstants.MAX_MONEY_POOL_CAPACITY,
) {
    private val permanentSlotMask = BooleanArray(maxCapacity)
    private val permanentSlotList = IntArray(maxCapacity)
    var permanentSlotCount: Int = 0
        private set

    private val temporaryLootSlotList = IntArray(maxCapacity)
    var temporaryLootCount: Int = 0
        private set

    fun clear() {
        permanentSlotMask.fill(false)
        permanentSlotCount = 0
        temporaryLootCount = 0
    }

    fun registerPermanentSlot(pickup: MoneyPickup) {
        val slot = pickup.slotIndex
        if (slot !in 0 until maxCapacity) return
        if (!permanentSlotMask[slot]) {
            permanentSlotMask[slot] = true
            permanentSlotList[permanentSlotCount++] = slot
        }
    }

    fun registerTemporaryLootSlot(pickup: MoneyPickup) {
        val slot = pickup.slotIndex
        if (slot !in 0 until maxCapacity) return
        if (permanentSlotMask[slot]) return
        for (i in 0 until temporaryLootCount) {
            if (temporaryLootSlotList[i] == slot) return
        }
        if (temporaryLootCount < maxCapacity) {
            temporaryLootSlotList[temporaryLootCount++] = slot
        }
    }

    fun unregisterTemporaryLootSlot(slot: Int) {
        for (i in 0 until temporaryLootCount) {
            if (temporaryLootSlotList[i] == slot) {
                val last = temporaryLootCount - 1
                temporaryLootSlotList[i] = temporaryLootSlotList[last]
                temporaryLootCount--
                return
            }
        }
    }

    fun isPermanentSlot(slot: Int): Boolean =
        slot in 0 until maxCapacity && permanentSlotMask[slot]

    fun forEachPermanentSlot(visitor: (slotIndex: Int) -> Unit) {
        for (i in 0 until permanentSlotCount) {
            visitor(permanentSlotList[i])
        }
    }

    fun forEachTemporaryLootSlot(visitor: (slotIndex: Int) -> Unit) {
        for (i in 0 until temporaryLootCount) {
            visitor(temporaryLootSlotList[i])
        }
    }
}
