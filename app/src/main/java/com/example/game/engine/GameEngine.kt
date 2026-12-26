package com.example.game.engine

import android.view.MotionEvent
import com.example.game.core.GameConfig
import com.example.game.core.GameConstants
import com.example.game.match.MatchPhaseStatus
import com.example.game.match.MatchStatistics
import com.example.game.money.CollectionTickSummary
import com.example.game.money.MatchStatsSnapshot
import com.example.game.rendering.Camera2D
import com.example.game.world.GameWorld
import com.example.input.BoostTransitionEvent
import com.example.input.TouchInputController

/**
 * Pure Kotlin fixed-timestep simulation engine decoupled from Android Views and Compose state.
 * Coordinates multitouch steering, two-finger boost, world updates, money collection/respawn,
 * combat collision/elimination, leaderboard rankings, and camera tracking at 60 Hz.
 */
class GameEngine(
    val world: GameWorld = GameWorld(),
    val camera: Camera2D = Camera2D(),
    val touchInputController: TouchInputController = TouchInputController(),
) {
    private val stateLock = Any()

    @Volatile
    var isPaused: Boolean = false
        private set

    @Volatile
    var onPickupsCollectedListener: ((CollectionTickSummary) -> Unit)? = null

    @Volatile
    var onBoostTransitionListener: ((BoostTransitionEvent) -> Unit)? = null

    @Volatile
    var onEliminationEventListener: ((playerEliminated: Boolean) -> Unit)? = null

    @Volatile
    var onMatchStatsChangedListener: ((MatchStatsSnapshot) -> Unit)? = null

    @Volatile
    var onMatchStatisticsUpdatedListener: ((MatchStatistics) -> Unit)? = null

    private var accumulatorSeconds: Float = 0f
    private var lastPublishedWeight: Long = -1L
    private var lastPublishedCash: Long = -1L
    private var lastPublishedAliveMask: Int = -1
    private var lastPublishedBoost: Boolean = false
    private var lastStatsPushTime: Float = 0f

    init {
        camera.configureZoomBounds(
            minGameplayZoom = world.config.wormGrowth.minZoom,
            maxGameplayZoom = world.config.wormGrowth.maxZoom,
        )
        camera.snapToWorm(world.playerWorm)
    }

    fun onTouchEvent(event: MotionEvent): Boolean =
        touchInputController.onTouchEvent(event)

    fun applyConfig(config: GameConfig) {
        synchronized(stateLock) {
            world.applyRuntimeConfig(config)
            touchInputController.boostController.config = config.boostConfig
            camera.configureZoomBounds(
                minGameplayZoom = config.wormGrowth.minZoom,
                maxGameplayZoom = config.wormGrowth.maxZoom,
            )
            setSkinId(config.selectedSkinId)
        }
    }

    fun setSteeringInput(active: Boolean, angleRadians: Float) {
        synchronized(stateLock) {
            world.playerWorm.setSteeringInput(active, angleRadians)
        }
    }

    fun setPaused(paused: Boolean) {
        synchronized(stateLock) {
            isPaused = paused
            world.matchManager.setPaused(paused)
            if (paused) {
                accumulatorSeconds = 0f
                touchInputController.resetInputState()
            }
        }
    }

    fun setSkinId(skinId: String) {
        synchronized(stateLock) {
            world.playerWorm.skinId = skinId
        }
    }

    fun setDeveloperGrowthFactor(growthFactor: Float) {
        val richStats: MatchStatistics
        synchronized(stateLock) {
            world.growthSystem.setSimulatedGrowthFactor(world.playerWorm, growthFactor)
            camera.setTargetZoomForGrowth(growthFactor)
            richStats = buildCurrentMatchStatisticsLocked()
        }
        publishStats(richStats)
    }

    fun restart(skinId: String = world.playerWorm.skinId) {
        val richStats: MatchStatistics
        synchronized(stateLock) {
            accumulatorSeconds = 0f
            isPaused = false
            touchInputController.resetInputState()
            world.reset(skinId)
            touchInputController.boostController.resetWormBoost(world.playerWorm)
            camera.snapToWorm(world.playerWorm)
            richStats = buildCurrentMatchStatisticsLocked()
            lastPublishedWeight = richStats.currentWeight
            lastPublishedCash = richStats.totalCashCollected
            lastPublishedBoost = richStats.isBoostActive
            lastPublishedAliveMask = computeAliveMaskLocked()
            lastStatsPushTime = 0f
        }
        publishStats(richStats)
    }

    fun currentMatchStats(): MatchStatsSnapshot =
        synchronized(stateLock) {
            world.matchStatistics.snapshot(camera.targetZoom)
        }

    fun currentMatchStatistics(): MatchStatistics =
        synchronized(stateLock) {
            buildCurrentMatchStatisticsLocked()
        }

    /**
     * Advances simulation using fixed-timestep accumulation to keep movement speed,
     * two-finger boost, collision detection, and camera tracking smooth and frame-rate independent.
     * Returns true if at least one simulation step executed.
     */
    fun update(frameDeltaSeconds: Float): Boolean {
        var anyCollected = false
        var maxCollectedValue = 0L
        var goldCount = 0
        var totalCollectedCount = 0
        var boostEvent = BoostTransitionEvent.NONE
        var anyElimination = false
        var playerWasEliminated = false
        var statsToPublish: MatchStatistics? = null

        synchronized(stateLock) {
            if (isPaused ||
                world.matchManager.status == MatchPhaseStatus.GAME_OVER ||
                frameDeltaSeconds <= 0f
            ) {
                return false
            }

            val clampedDelta = frameDeltaSeconds.coerceAtMost(GameConstants.MAX_FRAME_DELTA_SECONDS)
            accumulatorSeconds += clampedDelta

            var stepped = false
            val fixedDt = GameConstants.FIXED_TIMESTEP_SECONDS
            while (accumulatorSeconds >= fixedDt) {
                if (world.matchManager.status == MatchPhaseStatus.GAME_OVER) {
                    accumulatorSeconds = 0f
                    break
                }

                val transition = touchInputController.applyToPlayerWorm(
                    worm = world.playerWorm,
                    camera = camera,
                    growthSystem = world.growthSystem,
                    dtSeconds = fixedDt,
                    acceptInput = true,
                )
                if (transition != BoostTransitionEvent.NONE) {
                    boostEvent = transition
                }

                val summary = world.step(fixedDt)
                if (world.playerWorm.isAlive) {
                    camera.update(world.playerWorm, fixedDt)
                }

                if (summary.collectedCount > 0) {
                    anyCollected = true
                    totalCollectedCount += summary.collectedCount
                    goldCount += summary.goldCoinCount
                    if (summary.maxSingleCashValue > maxCollectedValue) {
                        maxCollectedValue = summary.maxSingleCashValue
                    }
                }

                if (world.lastEliminationSummary.totalEliminations > 0) {
                    anyElimination = true
                    if (world.lastEliminationSummary.playerEliminated) {
                        playerWasEliminated = true
                        touchInputController.resetInputState()
                    }
                }

                accumulatorSeconds -= fixedDt
                stepped = true
            }
            if (!stepped) return false

            val aliveMask = computeAliveMaskLocked()
            val periodicRefreshDue = (world.worldTimeSeconds - lastStatsPushTime) >= 0.35f
            if (anyCollected ||
                anyElimination ||
                playerWasEliminated ||
                boostEvent != BoostTransitionEvent.NONE ||
                world.playerWorm.weight != lastPublishedWeight ||
                world.matchStatistics.totalCashCollected != lastPublishedCash ||
                world.playerWorm.isBoosting != lastPublishedBoost ||
                aliveMask != lastPublishedAliveMask ||
                periodicRefreshDue
            ) {
                lastPublishedWeight = world.playerWorm.weight
                lastPublishedCash = world.matchStatistics.totalCashCollected
                lastPublishedBoost = world.playerWorm.isBoosting
                lastPublishedAliveMask = aliveMask
                lastStatsPushTime = world.worldTimeSeconds
                statsToPublish = buildCurrentMatchStatisticsLocked()
            }
        }

        if (anyCollected) {
            onPickupsCollectedListener?.let { listener ->
                val summary = CollectionTickSummary().apply {
                    collectedCount = totalCollectedCount
                    goldCoinCount = goldCount
                    maxSingleCashValue = maxCollectedValue
                }
                listener(summary)
            }
        }
        if (boostEvent != BoostTransitionEvent.NONE) {
            onBoostTransitionListener?.invoke(boostEvent)
        }
        if (anyElimination) {
            onEliminationEventListener?.invoke(playerWasEliminated)
        }
        statsToPublish?.let { publishStats(it) }
        return true
    }

    /**
     * Direct deterministic fixed step primarily for unit tests and step validation.
     */
    fun stepFixed(dtSeconds: Float = GameConstants.FIXED_TIMESTEP_SECONDS) {
        synchronized(stateLock) {
            if (isPaused || world.matchManager.status == MatchPhaseStatus.GAME_OVER) return
            if (touchInputController.consumeTouchActivityIfPresent(world.playerWorm)) {
                touchInputController.applyToPlayerWorm(
                    worm = world.playerWorm,
                    camera = camera,
                    growthSystem = world.growthSystem,
                    dtSeconds = dtSeconds,
                    acceptInput = true,
                )
            }
            world.step(dtSeconds)
            if (world.playerWorm.isAlive) {
                camera.update(world.playerWorm, dtSeconds)
            }
        }
    }

    fun <T> readSnapshot(block: (GameWorld, Camera2D) -> T): T =
        synchronized(stateLock) {
            block(world, camera)
        }

    private fun buildCurrentMatchStatisticsLocked(): MatchStatistics =
        world.buildMatchStatistics(
            targetZoom = camera.targetZoom,
            minBoostWeight = touchInputController.boostController.config.minBoostWeight,
        )

    private fun computeAliveMaskLocked(): Int {
        var mask = 0
        for (i in world.allWorms.indices) {
            if (world.allWorms[i].isAlive && i < 31) {
                mask = mask or (1 shl i)
            }
        }
        return mask
    }

    private fun publishStats(richStats: MatchStatistics) {
        onMatchStatsChangedListener?.invoke(richStats.toLegacySnapshot())
        onMatchStatisticsUpdatedListener?.invoke(richStats)
    }
}
