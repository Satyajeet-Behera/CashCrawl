package com.example.game.world

import com.example.data.GraphicsQuality
import com.example.data.PlayerPreferences
import com.example.game.combat.CollisionEvent
import com.example.game.combat.CollisionSystem
import com.example.game.combat.EliminationSystem
import com.example.game.combat.EliminationTickSummary
import com.example.game.combat.EliminationVisualEffect
import com.example.game.combat.LootDropManager
import com.example.game.core.GameConfig
import com.example.game.core.GameConstants
import com.example.game.entities.WormEntity
import com.example.game.entities.WormGrowthSystem
import com.example.game.leaderboard.LeaderboardManager
import com.example.game.match.MatchPhaseStatus
import com.example.game.match.MatchStatistics
import com.example.game.match.MatchManager
import com.example.game.money.CollectionTickSummary
import com.example.game.money.MoneyCollectionSystem
import com.example.game.money.MoneyPickupDefinition
import com.example.game.money.MoneySpawnManager
import com.example.game.money.PickupVisualEffect
import com.example.game.money.PlayerMatchStatistics
import com.example.game.systems.NPCPopulationManager
import com.example.game.systems.NPCSpawnManager
import kotlin.random.Random

/**
 * Pure Kotlin representation of the Cash Crawl 8,000 x 8,000 square arena, player & multi-personality AI NPCs,
 * spatially partitioned money spawning, exact same-location respawning, deadly square world boundary,
 * ownership-aware combat collision/elimination, dropped loot, live leaderboard, and match statistics.
 */
class GameWorld(
    val config: WorldConfig = WorldConfig(),
    random: Random = Random.Default,
) {
    val width: Float get() = config.width
    val height: Float get() = config.height
    val centerX: Float get() = config.width * 0.5f
    val centerY: Float get() = config.height * 0.5f

    val playerWorm: WormEntity = WormEntity(
        ownerId = GameConstants.PLAYER_OWNER_ID,
        displayName = PlayerPreferences.DEFAULT_PLAYER_NAME,
        skinId = PlayerPreferences.DEFAULT_SKIN_ID,
        isPlayer = true,
        startX = centerX,
        startY = centerY,
        startHeadingRadians = 0f,
        weight = config.wormGrowth.initialWeight,
    )

    val regionManager: WorldRegionManager = WorldRegionManager(
        worldWidth = width,
        worldHeight = height,
    )

    val spawnManager: MoneySpawnManager = MoneySpawnManager(
        regionManager = regionManager,
        config = config.moneySpawning,
        random = random,
    )

    val worldBoundarySystem: WorldBoundarySystem = WorldBoundarySystem(
        worldWidth = width,
        worldHeight = height,
        boundaryInset = GameConstants.BOUNDARY_COLLISION_INSET,
    )

    val growthSystem: WormGrowthSystem = WormGrowthSystem(config = config.wormGrowth)
    val collectionSystem: MoneyCollectionSystem = MoneyCollectionSystem()
    val matchStatistics: PlayerMatchStatistics = PlayerMatchStatistics(config.wormGrowth.initialWeight)
    val matchManager: MatchManager = MatchManager(config.wormGrowth.initialWeight)
    val leaderboardManager: LeaderboardManager = LeaderboardManager()

    val npcPopulationManager: NPCPopulationManager = NPCPopulationManager(
        spawnManager = NPCSpawnManager(random = Random(random.nextLong())),
    )
    val npcWorms: MutableList<WormEntity> = ArrayList()
    val allWorms: MutableList<WormEntity> = ArrayList()

    val collisionSystem: CollisionSystem = CollisionSystem(
        worldWidth = width,
        worldHeight = height,
    )
    val eliminationSystem: EliminationSystem = EliminationSystem(
        lootDropManager = LootDropManager(random = random),
    )

    private val tickCollisionEvents: MutableList<CollisionEvent> = ArrayList(16)
    private val tickBoundaryVictims: MutableList<WormEntity> = ArrayList(8)
    private val reusableCollectionSummary = CollectionTickSummary()

    val lastTickSummary: CollectionTickSummary = CollectionTickSummary()
    val lastEliminationSummary: EliminationTickSummary = EliminationTickSummary()

    val visualEffects: Array<PickupVisualEffect> = Array(GameConstants.MAX_COLLECTION_EFFECTS) {
        PickupVisualEffect()
    }
    private var nextEffectSlot: Int = 0

    val eliminationEffects: Array<EliminationVisualEffect> = Array(GameConstants.MAX_ELIMINATION_EFFECTS) {
        EliminationVisualEffect()
    }
    private var nextEliminationEffectSlot: Int = 0

    var worldTimeSeconds: Float = 0f
        private set

    val previewVaultRings: List<Float> = listOf(
        config.centerVaultRadius * 0.45f,
        config.centerVaultRadius,
        config.centerVaultRadius * 1.65f,
    )

    init {
        reset(skinId = playerWorm.skinId)
    }

    fun applyRuntimeConfig(gameConfig: GameConfig) {
        growthSystem.config = gameConfig.wormGrowth
        spawnManager.config = gameConfig.moneySpawning
        collisionSystem.config = gameConfig.combatConfig
        eliminationSystem.lootDropManager.config = gameConfig.combatConfig
        npcPopulationManager.controller.boostConfig = gameConfig.boostConfig
        npcPopulationManager.controller.boostEnabled = gameConfig.combatConfig.npcBoostEnabled
        npcPopulationManager.autoRespawnEnabled = gameConfig.combatConfig.npcAutoRespawn

        val prevCount = npcPopulationManager.targetActiveCount
        npcPopulationManager.configure(
            desiredCount = gameConfig.combatConfig.activeNpcCount,
            newDifficulty = gameConfig.combatConfig.npcDifficulty,
        )
        if (gameConfig.combatConfig.activeNpcCount != prevCount && worldTimeSeconds < 0.25f) {
            npcPopulationManager.resetPopulation(
                playerWorm = playerWorm,
                growthSystem = growthSystem,
                worldWidth = width,
                worldHeight = height,
                boundaryInset = worldBoundarySystem.boundaryInset,
                outAllWorms = allWorms,
                outNpcWorms = npcWorms,
            )
        }

        val desiredCount = gameConfig.moneySpawning.effectiveTargetCount(gameConfig.graphicsQuality)
        spawnManager.setTargetPopulation(
            desiredCount = desiredCount,
            avoidX = playerWorm.headX,
            avoidY = playerWorm.headY,
            avoidRadius = playerWorm.headRadius,
        )
    }

    fun updateGraphicsQuality(quality: GraphicsQuality) {
        val desiredCount = config.moneySpawning.effectiveTargetCount(quality)
        spawnManager.setTargetPopulation(
            desiredCount = desiredCount,
            avoidX = playerWorm.headX,
            avoidY = playerWorm.headY,
            avoidRadius = playerWorm.headRadius,
        )
    }

    fun step(dtSeconds: Float): CollectionTickSummary {
        worldTimeSeconds += dtSeconds
        lastTickSummary.reset()
        lastEliminationSummary.reset()

        if (matchManager.status != MatchPhaseStatus.GAME_OVER) {
            matchManager.advanceTime(dtSeconds)
        }

        // 1. Update intelligent 7-personality NPC AI brains, continuous steering, and fair boost
        npcPopulationManager.updateAI(
            dtSeconds = dtSeconds,
            allWorms = allWorms,
            moneySpawnManager = spawnManager,
            regionManager = regionManager,
            growthSystem = growthSystem,
            worldWidth = width,
            worldHeight = height,
            boundaryInset = worldBoundarySystem.boundaryInset,
        )

        // 2. Step all alive worms continuously
        for (i in allWorms.indices) {
            val worm = allWorms[i]
            if (worm.isAlive) {
                worm.step(
                    dtSeconds = dtSeconds,
                    worldWidth = width,
                    worldHeight = height,
                )
            }
        }

        // 3. Collect money for alive worms (player & NPCs use identical collection & slot rules)
        for (i in allWorms.indices) {
            val worm = allWorms[i]
            if (!worm.isAlive) continue
            if (worm.isPlayer) {
                collectionSystem.collectForWorm(
                    worm = worm,
                    spawnManager = spawnManager,
                    regionManager = regionManager,
                    growthSystem = growthSystem,
                    matchStatistics = matchStatistics,
                    onEffectTriggered = ::triggerPickupEffect,
                    outSummary = lastTickSummary,
                )
            } else {
                collectionSystem.collectForWorm(
                    worm = worm,
                    spawnManager = spawnManager,
                    regionManager = regionManager,
                    growthSystem = growthSystem,
                    matchStatistics = null,
                    onEffectTriggered = null,
                    outSummary = reusableCollectionSummary,
                )
            }
        }

        // 4. Advance world-wide permanent same-location money respawns (independent of camera bounds)
        spawnManager.updateRespawns(dtSeconds, allWorms)

        // 5. Smoothly interpolate growth/shrinkage along path history for all alive worms
        for (i in allWorms.indices) {
            val worm = allWorms[i]
            if (worm.isAlive) {
                growthSystem.update(worm, dtSeconds)
            }
        }
        matchStatistics.syncCurrentWeight(playerWorm.weight)

        // 6. Deadly square world boundary detection (head touching/reaching perimeter eliminates worm)
        val rankBeforeCombat = leaderboardManager.getPlayerCurrentRank(allWorms)
        worldBoundarySystem.detectBoundaryCollisions(allWorms, tickBoundaryVictims)
        if (tickBoundaryVictims.isNotEmpty()) {
            eliminationSystem.processBoundaryEliminations(
                boundaryVictims = tickBoundaryVictims,
                spawnManager = spawnManager,
                worldWidth = width,
                worldHeight = height,
                boundaryInset = worldBoundarySystem.boundaryInset,
                onEliminationEffect = ::triggerEliminationEffect,
                outSummary = lastEliminationSummary,
            )
        }

        // 7. Ownership-aware worm-to-worm combat collision detection & elimination resolution
        collisionSystem.detectCollisions(allWorms, tickCollisionEvents)
        if (tickCollisionEvents.isNotEmpty()) {
            eliminationSystem.processEvents(
                events = tickCollisionEvents,
                spawnManager = spawnManager,
                onEliminationEffect = ::triggerEliminationEffect,
                outSummary = lastEliminationSummary,
                resetSummaryFirst = false,
            )
        }

        if (lastEliminationSummary.totalEliminations > 0) {
            if (lastEliminationSummary.npcEliminationsByPlayer > 0) {
                matchManager.recordPlayerKills(lastEliminationSummary.npcEliminationsByPlayer)
            }
            if (lastEliminationSummary.playerEliminated) {
                matchManager.endMatchOnPlayerElimination(rankBeforeCombat)
            }
            npcPopulationManager.onEliminationsProcessed()
        }

        // 8. Bounded safe NPC replacement respawning (respects active cap & player safety clearance)
        if (matchManager.status != MatchPhaseStatus.GAME_OVER) {
            npcPopulationManager.updateRespawnQueue(
                dtSeconds = dtSeconds,
                allWorms = allWorms,
                playerWorm = playerWorm,
                growthSystem = growthSystem,
                worldWidth = width,
                worldHeight = height,
                boundaryInset = worldBoundarySystem.boundaryInset,
            )
        }

        // 9. Animate spawn pop-ins, collection rings & elimination bursts
        spawnManager.updateSpawnAnimations(dtSeconds)
        for (i in visualEffects.indices) {
            if (visualEffects[i].active) {
                visualEffects[i].update(dtSeconds)
            }
        }
        for (i in eliminationEffects.indices) {
            if (eliminationEffects[i].active) {
                eliminationEffects[i].update(dtSeconds)
            }
        }

        return lastTickSummary
    }

    fun buildMatchStatistics(targetZoom: Float, minBoostWeight: Long): MatchStatistics {
        val entries = leaderboardManager.buildLeaderboard(allWorms)
        val aliveRank = leaderboardManager.getPlayerCurrentRank(allWorms)
        return matchManager.buildStatistics(
            playerStats = matchStatistics,
            playerWorm = playerWorm,
            totalContenders = allWorms.size,
            aliveRank = aliveRank,
            leaderboard = entries,
            targetZoom = targetZoom,
            minBoostWeight = minBoostWeight,
        )
    }

    fun reset(skinId: String = playerWorm.skinId) {
        worldTimeSeconds = 0f
        playerWorm.skinId = skinId
        playerWorm.reset(
            startX = centerX,
            startY = centerY,
            startHeadingRadians = 0f,
            initialWeight = config.wormGrowth.initialWeight,
        )
        growthSystem.reset(playerWorm, config.wormGrowth.initialWeight)
        npcPopulationManager.resetPopulation(
            playerWorm = playerWorm,
            growthSystem = growthSystem,
            worldWidth = width,
            worldHeight = height,
            boundaryInset = worldBoundarySystem.boundaryInset,
            outAllWorms = allWorms,
            outNpcWorms = npcWorms,
        )
        matchStatistics.reset(config.wormGrowth.initialWeight)
        matchManager.reset(config.wormGrowth.initialWeight)
        lastTickSummary.reset()
        lastEliminationSummary.reset()
        tickCollisionEvents.clear()
        tickBoundaryVictims.clear()
        for (i in visualEffects.indices) {
            visualEffects[i].clear()
        }
        nextEffectSlot = 0
        for (i in eliminationEffects.indices) {
            eliminationEffects[i].clear()
        }
        nextEliminationEffectSlot = 0
        spawnManager.populateInitialWorld(
            desiredCount = spawnManager.getTargetPopulation(),
            avoidX = playerWorm.headX,
            avoidY = playerWorm.headY,
            avoidRadius = playerWorm.headRadius,
        )
        leaderboardManager.buildLeaderboard(allWorms)
    }

    private fun triggerPickupEffect(x: Float, y: Float, definition: MoneyPickupDefinition) {
        val effect = visualEffects[nextEffectSlot]
        nextEffectSlot = (nextEffectSlot + 1) % visualEffects.size
        effect.trigger(
            x = x,
            y = y,
            value = definition.cashValue,
            accentColorArgb = definition.primaryColorArgb,
            radius = definition.visualRadius,
        )
    }

    private fun triggerEliminationEffect(x: Float, y: Float, radius: Float, isPlayer: Boolean) {
        val effect = eliminationEffects[nextEliminationEffectSlot]
        nextEliminationEffectSlot = (nextEliminationEffectSlot + 1) % eliminationEffects.size
        effect.trigger(
            x = x,
            y = y,
            startRadius = radius * 1.3f,
            accentColorArgb = if (isPlayer) 0xFFFF5C77.toInt() else 0xFFFFD84D.toInt(),
        )
    }
}
