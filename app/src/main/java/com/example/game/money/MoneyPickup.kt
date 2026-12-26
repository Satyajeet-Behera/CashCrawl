package com.example.game.money

/**
 * Pooled world collectible entity representing any Cash Crawl money denomination.
 * Mutated in-place inside [MoneySpawnManager]'s object pool to avoid runtime GC churn.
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

    internal fun activate(
        pickupId: Long,
        pickupDefinition: MoneyPickupDefinition,
        worldX: Float,
        worldY: Float,
        rotationRad: Float,
        phase: Float,
        initialScale: Float = 0.15f,
    ) {
        id = pickupId
        definition = pickupDefinition
        x = worldX
        y = worldY
        rotationRadians = rotationRad
        animPhase = phase
        spawnProgress = initialScale.coerceIn(0.1f, 1f)
        active = true
        collected = false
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
    }
}
