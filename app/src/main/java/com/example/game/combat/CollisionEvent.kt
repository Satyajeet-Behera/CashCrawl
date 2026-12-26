package com.example.game.combat

import com.example.game.entities.WormEntity

/**
 * Deterministic world-space collision events produced by [CollisionSystem] and resolved by [EliminationSystem].
 */
sealed interface CollisionEvent {
    val impactX: Float
    val impactY: Float

    /**
     * [victim]'s head collided with [killer]'s body segment (`victim.ownerId != killer.ownerId`).
     */
    data class HeadToBody(
        val victim: WormEntity,
        val killer: WormEntity,
        override val impactX: Float,
        override val impactY: Float,
    ) : CollisionEvent

    /**
     * Deterministic head-to-head rule: direct head-to-head collision eliminates both [wormA] and [wormB].
     */
    data class HeadToHead(
        val wormA: WormEntity,
        val wormB: WormEntity,
        override val impactX: Float,
        override val impactY: Float,
    ) : CollisionEvent
}
