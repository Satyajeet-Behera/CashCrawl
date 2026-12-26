package com.example.game.combat

import com.example.game.entities.WormEntity
import com.example.game.money.MoneySpawnManager

/**
 * Pooled expanding ring / burst visual effect emitted at an eliminated worm's head & trail.
 */
class EliminationVisualEffect {
    var active: Boolean = false
        private set
    var worldX: Float = 0f
        private set
    var worldY: Float = 0f
        private set
    var radius: Float = 40f
        private set
    var colorArgb: Int = 0xFFFFD54F.toInt()
        private set
    var progress: Float = 0f
        private set

    fun trigger(x: Float, y: Float, startRadius: Float, accentColorArgb: Int) {
        active = true
        worldX = x
        worldY = y
        radius = startRadius
        colorArgb = accentColorArgb
        progress = 0f
    }

    fun update(dtSeconds: Float) {
        if (!active || dtSeconds <= 0f) return
        progress += dtSeconds * 1.55f
        if (progress >= 1f) {
            active = false
        }
    }

    fun clear() {
        active = false
        progress = 0f
    }
}

/**
 * Summary of eliminations resolved during a single fixed simulation tick.
 */
class EliminationTickSummary {
    var playerEliminated: Boolean = false
    var npcEliminationsByPlayer: Int = 0
    var totalEliminations: Int = 0

    fun reset() {
        playerEliminated = false
        npcEliminationsByPlayer = 0
        totalEliminations = 0
    }
}

/**
 * Resolves [CollisionEvent]s produced by [CollisionSystem]:
 * - Immediately marks eliminated worms inactive and stops their movement/collision participation.
 * - Credits eliminations to killers.
 * - Spawns collectible dropped loot via [LootDropManager].
 * - Emits pooled visual elimination burst triggers.
 */
class EliminationSystem(
    val lootDropManager: LootDropManager = LootDropManager(),
) {
    fun processEvents(
        events: List<CollisionEvent>,
        spawnManager: MoneySpawnManager,
        onEliminationEffect: (x: Float, y: Float, radius: Float, isPlayer: Boolean) -> Unit,
        outSummary: EliminationTickSummary,
        resetSummaryFirst: Boolean = true,
    ) {
        if (resetSummaryFirst) {
            outSummary.reset()
        }
        if (events.isEmpty()) return

        for (i in events.indices) {
            when (val event = events[i]) {
                is CollisionEvent.HeadToBody -> {
                    if (event.victim.isAlive) {
                        eliminateSingleWorm(
                            victim = event.victim,
                            killer = event.killer,
                            spawnManager = spawnManager,
                            onEliminationEffect = onEliminationEffect,
                            outSummary = outSummary,
                        )
                    }
                }

                is CollisionEvent.HeadToHead -> {
                    if (event.wormA.isAlive) {
                        eliminateSingleWorm(
                            victim = event.wormA,
                            killer = event.wormB,
                            spawnManager = spawnManager,
                            onEliminationEffect = onEliminationEffect,
                            outSummary = outSummary,
                        )
                    }
                    if (event.wormB.isAlive) {
                        eliminateSingleWorm(
                            victim = event.wormB,
                            killer = event.wormA,
                            spawnManager = spawnManager,
                            onEliminationEffect = onEliminationEffect,
                            outSummary = outSummary,
                        )
                    }
                }
            }
        }
    }

    fun processBoundaryEliminations(
        boundaryVictims: List<WormEntity>,
        spawnManager: MoneySpawnManager,
        worldWidth: Float,
        worldHeight: Float,
        boundaryInset: Float,
        onEliminationEffect: (x: Float, y: Float, radius: Float, isPlayer: Boolean) -> Unit,
        outSummary: EliminationTickSummary,
    ) {
        if (boundaryVictims.isEmpty()) return
        for (i in boundaryVictims.indices) {
            val victim = boundaryVictims[i]
            if (!victim.isAlive) continue
            victim.clampHeadInsideArena(worldWidth, worldHeight, boundaryInset)
            eliminateSingleWorm(
                victim = victim,
                killer = null,
                spawnManager = spawnManager,
                onEliminationEffect = onEliminationEffect,
                outSummary = outSummary,
            )
        }
    }

    private fun eliminateSingleWorm(
        victim: WormEntity,
        killer: WormEntity?,
        spawnManager: MoneySpawnManager,
        onEliminationEffect: (x: Float, y: Float, radius: Float, isPlayer: Boolean) -> Unit,
        outSummary: EliminationTickSummary,
    ) {
        victim.eliminate()
        outSummary.totalEliminations++
        if (victim.isPlayer) {
            outSummary.playerEliminated = true
        }
        if (killer != null && killer.ownerId != victim.ownerId) {
            killer.eliminationsCount++
            if (killer.isPlayer) {
                outSummary.npcEliminationsByPlayer++
            }
        }
        onEliminationEffect(victim.headX, victim.headY, victim.headRadius, victim.isPlayer)
        lootDropManager.dropLootForWorm(victim, spawnManager)
    }
}
