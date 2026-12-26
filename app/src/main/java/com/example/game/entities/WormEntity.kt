package com.example.game.entities

import com.example.game.core.GameConstants
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Reusable arcade worm entity supporting continuous forward steering, smooth turning,
 * two-finger boost velocity & mass state, path-history body following, combat lifecycle,
 * and strict ownership-tagged self-body overlap immunity.
 */
class WormEntity(
    val ownerId: Long,
    val displayName: String,
    var skinId: String,
    val isPlayer: Boolean,
    startX: Float = GameConstants.WORLD_CENTER_X,
    startY: Float = GameConstants.WORLD_CENTER_Y,
    startHeadingRadians: Float = 0f,
    var weight: Long = GameConstants.INITIAL_WORM_WEIGHT,
) {
    var headX: Float = startX
        private set
    var headY: Float = startY
        private set
    var previousHeadX: Float = startX
        private set
    var previousHeadY: Float = startY
        private set

    var headingRadians: Float = startHeadingRadians
        private set
    var targetHeadingRadians: Float = startHeadingRadians
        private set
    var hasActiveSteering: Boolean = false
        private set

    var isAlive: Boolean = true
        private set
    var isBoosting: Boolean = false
    var boostBlend: Float = 0f
    var eliminationsCount: Int = 0
        internal set

    var speed: Float = GameConstants.DEFAULT_WORM_SPEED
    var maxTurnRateRadPerSec: Float = GameConstants.MAX_TURN_RATE_RAD_PER_SEC
    var headRadius: Float = GameConstants.DEFAULT_HEAD_RADIUS
        private set
    var segmentRadius: Float = GameConstants.DEFAULT_SEGMENT_RADIUS
        private set
    var segmentSpacing: Float = GameConstants.DEFAULT_SEGMENT_SPACING
        private set

    var segmentCount: Int = GameConstants.INITIAL_WORM_SEGMENTS
        private set
    var growthFactor: Float = 0f
        private set
    var growthValueTarget: Float = 0f
        internal set
    var growthValueSmoothed: Float = 0f
        internal set
    var totalDistanceTravelled: Float = 0f
        private set

    var segmentX: FloatArray = FloatArray(GameConstants.MAX_WORM_SEGMENTS + 16)
        private set
    var segmentY: FloatArray = FloatArray(GameConstants.MAX_WORM_SEGMENTS + 16)
        private set
    var segmentAngle: FloatArray = FloatArray(GameConstants.MAX_WORM_SEGMENTS + 16)
        private set

    private val pathHistory = PathHistoryBuffer(initialCapacity = 4096)
    private val scratchSample = PathHistoryBuffer.SamplePoint()

    init {
        reset(startX, startY, startHeadingRadians, initialWeight = weight)
    }

    fun reset(
        startX: Float = GameConstants.WORLD_CENTER_X,
        startY: Float = GameConstants.WORLD_CENTER_Y,
        startHeadingRadians: Float = 0f,
        initialWeight: Long = GameConstants.INITIAL_WORM_WEIGHT,
    ) {
        headX = startX
        headY = startY
        previousHeadX = startX
        previousHeadY = startY
        headingRadians = normalizeAngle(startHeadingRadians)
        targetHeadingRadians = headingRadians
        hasActiveSteering = false
        isAlive = true
        isBoosting = false
        boostBlend = 0f
        eliminationsCount = 0
        speed = GameConstants.DEFAULT_WORM_SPEED
        weight = initialWeight
        growthValueTarget = (initialWeight - GameConstants.INITIAL_WORM_WEIGHT).toFloat()
        growthValueSmoothed = growthValueTarget
        applyGrowthState(
            growthFactor = 0f,
            targetSegmentCount = GameConstants.INITIAL_WORM_SEGMENTS,
        )

        val neededTrail = (GameConstants.MAX_WORM_SEGMENTS + 10) * GameConstants.DEFAULT_SEGMENT_SPACING
        totalDistanceTravelled = pathHistory.initializeTrail(
            headX = headX,
            headY = headY,
            headingRadians = headingRadians,
            trailLength = neededTrail,
            stepDistance = GameConstants.PATH_SAMPLE_STEP,
        )
        syncSegmentsFromPath()
    }

    fun eliminate() {
        isAlive = false
        isBoosting = false
        boostBlend = 0f
        hasActiveSteering = false
        speed = 0f
    }

    fun setSteeringInput(active: Boolean, angleRadians: Float) {
        if (!isAlive) return
        hasActiveSteering = active
        if (active) {
            targetHeadingRadians = normalizeAngle(angleRadians)
        } else {
            // Preserve current heading on release so the worm keeps moving smoothly forward
            targetHeadingRadians = headingRadians
        }
    }

    /**
     * Applies progressive length and body thickness from [WormGrowthSystem] without pausing or slowing movement.
     */
    fun applyGrowthState(
        growthFactor: Float,
        targetSegmentCount: Int,
        radiusScaleMultiplier: Float = 1f + growthFactor.coerceIn(0f, 1f) * 0.50f,
    ) {
        val clampedFactor = growthFactor.coerceIn(0f, 1f)
        val clampedSegments = targetSegmentCount.coerceIn(
            GameConstants.MIN_WORM_SEGMENTS,
            GameConstants.MAX_WORM_SEGMENTS,
        )
        this.growthFactor = clampedFactor
        this.segmentCount = clampedSegments
        headRadius = GameConstants.DEFAULT_HEAD_RADIUS * radiusScaleMultiplier
        segmentRadius = GameConstants.DEFAULT_SEGMENT_RADIUS * radiusScaleMultiplier
        segmentSpacing = GameConstants.DEFAULT_SEGMENT_SPACING * radiusScaleMultiplier
        ensureSegmentCapacity(clampedSegments)
        syncSegmentsFromPath()
    }

    /**
     * Adjusts simulated worm size for developer testing of camera zoom and long-body following.
     */
    fun setSimulatedGrowthFactor(factor: Float) {
        val clamped = factor.coerceIn(0f, 1f)
        val segs = (
            GameConstants.INITIAL_WORM_SEGMENTS +
                ((GameConstants.MAX_SIMULATED_DEV_SEGMENTS - GameConstants.INITIAL_WORM_SEGMENTS) * clamped)
            ).roundToInt()
        applyGrowthState(growthFactor = clamped, targetSegmentCount = segs)
    }

    /**
     * Returns the visual/collision radius of segment [index] accounting for tail taper.
     */
    fun segmentRadiusForIndex(index: Int): Float {
        val fromTail = segmentCount - 1 - index
        return when {
            fromTail == 0 -> segmentRadius * 0.56f
            fromTail == 1 -> segmentRadius * 0.70f
            fromTail == 2 -> segmentRadius * 0.84f
            fromTail == 3 -> segmentRadius * 0.93f
            else -> segmentRadius
        }
    }

    fun step(dtSeconds: Float, worldWidth: Float, worldHeight: Float) {
        if (!isAlive || dtSeconds <= 0f) return

        previousHeadX = headX
        previousHeadY = headY

        // 1. Smoothly turn toward target heading when steered
        if (hasActiveSteering) {
            val delta = shortestSignedAngleDelta(headingRadians, targetHeadingRadians)
            val maxTurn = maxTurnRateRadPerSec * dtSeconds
            headingRadians = if (kotlin.math.abs(delta) <= maxTurn) {
                targetHeadingRadians
            } else {
                normalizeAngle(headingRadians + kotlin.math.sign(delta) * maxTurn)
            }
        }

        // 2. Advance head continuously at frame-rate-independent speed (normal or boost)
        val prevX = headX
        val prevY = headY
        var nextX = prevX + cos(headingRadians) * speed * dtSeconds
        var nextY = prevY + sin(headingRadians) * speed * dtSeconds

        // 3. Keep inside square world bounds smoothly while guaranteeing continuous motion
        val margin = headRadius + 8f
        var hitX = false
        var hitY = false
        if (nextX < margin) {
            nextX = margin
            hitX = true
        } else if (nextX > worldWidth - margin) {
            nextX = worldWidth - margin
            hitX = true
        }
        if (nextY < margin) {
            nextY = margin
            hitY = true
        } else if (nextY > worldHeight - margin) {
            nextY = worldHeight - margin
            hitY = true
        }

        var moved = hypot(nextX - prevX, nextY - prevY)
        if ((hitX || hitY) && !hasActiveSteering) {
            val redirectedHeading = if (moved > speed * dtSeconds * 0.25f) {
                atan2(nextY - prevY, nextX - prevX)
            } else {
                val toCenterX = worldWidth * 0.5f - nextX
                val toCenterY = worldHeight * 0.5f - nextY
                atan2(toCenterY, toCenterX)
            }
            headingRadians = normalizeAngle(redirectedHeading)
            targetHeadingRadians = headingRadians
            if (moved < speed * dtSeconds * 0.75f) {
                val remaining = (speed * dtSeconds - moved).coerceAtLeast(0f)
                nextX = (nextX + cos(headingRadians) * remaining).coerceIn(margin, worldWidth - margin)
                nextY = (nextY + sin(headingRadians) * remaining).coerceIn(margin, worldHeight - margin)
                moved = hypot(nextX - prevX, nextY - prevY)
            }
        }
        headX = nextX
        headY = nextY

        // 4. Record head path history (self-overlap is always allowed—never blocked or penalized)
        if (moved > 0.001f) {
            totalDistanceTravelled += moved
            if (pathHistory.distanceFromLast(headX, headY) >= GameConstants.PATH_SAMPLE_STEP ||
                moved >= GameConstants.PATH_SAMPLE_STEP
            ) {
                pathHistory.append(headX, headY, totalDistanceTravelled)
            }
        }

        // 5. Place body segments along the exact historical path behind the head
        syncSegmentsFromPath()

        // 6. Safely prune old path samples beyond longest possible segment + generous margin
        val neededDistance = (GameConstants.MAX_WORM_SEGMENTS + 10) * segmentSpacing + 240f
        pathHistory.pruneOlderThan(totalDistanceTravelled - neededDistance)
    }

    private fun syncSegmentsFromPath() {
        for (i in 0 until segmentCount) {
            val targetDist = totalDistanceTravelled - (i + 1) * segmentSpacing
            pathHistory.sampleAtDistance(targetDist, scratchSample)
            segmentX[i] = scratchSample.x
            segmentY[i] = scratchSample.y
            segmentAngle[i] = scratchSample.angleRadians
        }
    }

    private fun ensureSegmentCapacity(required: Int) {
        if (required <= segmentX.size) return
        val newCap = (required * 1.5f).toInt().coerceAtLeast(required + 16)
        segmentX = segmentX.copyOf(newCap)
        segmentY = segmentY.copyOf(newCap)
        segmentAngle = segmentAngle.copyOf(newCap)
    }

    companion object {
        fun normalizeAngle(angle: Float): Float {
            var a = angle % (2f * PI.toFloat())
            if (a > PI.toFloat()) a -= 2f * PI.toFloat()
            if (a < -PI.toFloat()) a += 2f * PI.toFloat()
            return a
        }

        fun shortestSignedAngleDelta(from: Float, to: Float): Float =
            atan2(sin(to - from), cos(to - from))
    }
}
