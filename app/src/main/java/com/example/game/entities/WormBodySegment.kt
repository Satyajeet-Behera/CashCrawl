package com.example.game.entities

/**
 * Ownership-aware descriptor for a worm body segment used in collision queries and documentation.
 * High-frequency simulation paths read primitive arrays directly from [WormEntity] to avoid GC churn.
 */
data class WormBodySegment(
    val ownerId: Long,
    val segmentIndex: Int,
    val x: Float,
    val y: Float,
    val radius: Float,
) {
    fun belongsTo(wormOwnerId: Long): Boolean = ownerId == wormOwnerId
}
