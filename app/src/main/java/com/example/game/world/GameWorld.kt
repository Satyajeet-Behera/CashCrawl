package com.example.game.world

import com.example.data.GraphicsQuality
import com.example.data.PlayerPreferences
import com.example.game.ai.TestNPCController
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
import com.example.game.match.MatchManager
import com.example.game.match.MatchPhaseStatus
import com.example.game.match.MatchStatistics
import com.example.game.money.CollectionTickSummary
import com.example.game.money.MoneyCollectionSystem
import com.example.game.money.MoneyPickupDefinition
import com.example.game.money.MoneySpawnManager
import com.example.game.money.PickupVisualEffect
import com.example.game.money.PlayerMatchStatistics
import kotlin.random.Random

/**
 * Pure Kotlin representation of the Cash Crawl 8,000 x 8,000 square arena, player & test NPC worms,
 * spatially partitioned money spawning/collection, combat collision/elimination, dropped loot,
 * live leaderboard, and match statistics.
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

    val growthSystem: WormGrowthSystem = WormGrowthSystem(config = config.wormGrowth)
    val collectionSystem: MoneyCollectionSystem = MoneyCollectionSystem()
    val matchStatistics: PlayerMatchStatistics = PlayerMatchStatistics(config.wormGrowth.initialWeight)
    val matchManager: MatchManager = MatchManager(config.wormGrowth.initialWeight)
    val leaderboardManager: LeaderboardManager = LeaderboardManager()

    val testNpcController: TestNPCController = TestNPCController()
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
        npcWorms.addAll(
            testNpcController.createTestNpcs(
                count = GameConstants.TEST_NPC_COUNT,
                worldCenterX = centerX,
                worldCenterY = centerY,
                growthSystem = growthSystem,
            ),
        )
        allWorms.add(playerWorm)
        allWorms.addAll(npcWorms)
        reset(skinId = playerWorm.skinId)
    }

    fun applyRuntimeConfig(gameConfig: GameConfig) {
        growthSystem.config = gameConfig.wormGrowth
        spawnManager.config = gameConfig.moneySpawning
        collisionSystem.config = gameConfig.combatConfig
        eliminationSystem.lootDropManager.config = gameConfig.combatConfig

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

        // 1. Update predictable test NPC steering
        testNpcController.updateSteering(
            npcs = npcWorms,
            worldWidth = width,
            worldHeight = height,
            worldTimeSeconds = worldTimeSeconds,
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

        // 3. Collect money for alive worms (player records match statistics, NPCs also grow & respawn loot)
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

        // 4. Smoothly interpolate growth/shrinkage along path history for all alive worms
        for (i in allWorms.indices) {
            val worm = allWorms[i]
            if (worm.isAlive) {
                growthSystem.update(worm, dtSeconds)
            }
        }
        matchStatistics.syncCurrentWeight(playerWorm.weight)

        // 5. Ownership-aware combat collision detection & elimination resolution
        collisionSystem.detectCollisions(allWorms, tickCollisionEvents)
        if (tickCollisionEvents.isNotEmpty()) {
            val rankAtElimination = leaderboardManager.getPlayerCurrentRank(allWorms)
            eliminationSystem.processEvents(
                events = tickCollisionEvents,
                spawnManager = spawnManager,
                onEliminationEffect = ::triggerEliminationEffect,
                outSummary = lastEliminationSummary,
            )
            if (lastEliminationSummary.npcEliminationsByPlayer > 0) {
                matchManager.recordPlayerKills(lastEliminationSummary.npcEliminationsByPlayer)
            }
            if (lastEliminationSummary.playerEliminated) {
                matchManager.endMatchOnPlayerElimination(rankAtElimination)
            }
        }

        // 6. Animate spawn pop-ins, collection rings & elimination bursts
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
        testNpcController.resetNpcs(
            npcs = npcWorms,
            worldCenterX = centerX,
            worldCenterY = centerY,
            growthSystem = growthSystem,
        )
        matchStatistics.reset(config.wormGrowth.initialWeight)
        matchManager.reset(config.wormGrowth.initialWeight)
        lastTickSummary.reset()
        lastEliminationSummary.reset()
        tickCollisionEvents.clear()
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
