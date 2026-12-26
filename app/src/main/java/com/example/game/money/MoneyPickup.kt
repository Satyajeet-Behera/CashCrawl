package com.example.game.money

/**
 * Pooled world collectible entity representing either:
 * 1. A permanent world pickup slot whose [originX], [originY], [originDefinition], and [id]
 *    are preserved permanently across collections so it respawns at the exact same location.
 * 2. A temporary dropped-loot pickup spawned upon worm elimination.
 */
class MoneyPickup(
    val slotIndex: Int,
) {
    var id: Long = 0L
        internal set
    var definition: MoneyPickupDefinition = MoneyPickupCatalog.GOLD_COIN
        internal set
    val type: MoneyPickupType
        get() = definition.type

    var originDefinition: MoneyPickupDefinition = MoneyPickupCatalog.GOLD_COIN
        internal set
    var originX: Float = 0f
        internal set
    var originY: Float = 0f
        internal set
    var isPermanentWorldSlot: Boolean = false
        internal set

    var x: Float = 0f
        internal set
    var y: Float = 0f
        internal set
    var rotationRadians: Float = 0f
        internal set
    var animPhase: Float = 0f
        internal set
    var spawnProgress: Float = 1f
        internal set

    var active: Boolean = false
        internal set
    var collected: Boolean = false
        internal set
    var respawnTimerSeconds: Float = 0f
        internal set
    var waitingForClearance: Boolean = false
        internal set

    internal fun activatePermanent(
        pickupId: Long,
        pickupDefinition: MoneyPickupDefinition,
        worldX: Float,
        worldY: Float,
        rotationRad: Float,
        phase: Float,
        initialScale: Float = 1f,
    ) {
        id = pickupId
        originDefinition = pickupDefinition
        originX = worldX
        originY = worldY
        isPermanentWorldSlot = true

        definition = pickupDefinition
        x = worldX
        y = worldY
        rotationRadians = rotationRad
        animPhase = phase
        spawnProgress = initialScale.coerceIn(0.1f, 1f)
        active = true
        collected = false
        respawnTimerSeconds = 0f
        waitingForClearance = false
    }

    internal fun reactivateAtOrigin(initialScale: Float = 0.15f) {
        definition = originDefinition
        x = originX
        y = originY
        spawnProgress = initialScale.coerceIn(0.1f, 1f)
        active = true
        collected = false
        respawnTimerSeconds = 0f
        waitingForClearance = false
    }

    internal fun activateTemporaryLoot(
        pickupId: Long,
        pickupDefinition: MoneyPickupDefinition,
        worldX: Float,
        worldY: Float,
        rotationRad: Float,
        phase: Float,
        initialScale: Float = 0.15f,
    ) {
        id = pickupId
        originDefinition = pickupDefinition
        originX = worldX
        originY = worldY
        isPermanentWorldSlot = false

        definition = pickupDefinition
        x = worldX
        y = worldY
        rotationRadians = rotationRad
        animPhase = phase
        spawnProgress = initialScale.coerceIn(0.1f, 1f)
        active = true
        collected = false
        respawnTimerSeconds = 0f
        waitingForClearance = false
    }

    internal fun markCollected(): Boolean {
        if (!active || collected) return false
        collected = true
        active = false
        return true
    }

    internal fun deactivate() {
        active = false
        collected = false
        isPermanentWorldSlot = false
        respawnTimerSeconds = 0f
        waitingForClearance = false
    }
}
