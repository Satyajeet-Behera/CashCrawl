package com.example.game.entities

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Allocation-free circular buffer storing the worm head's historical path in world coordinates
 * alongside cumulative arc length travelled.
 * Supports O(1) append, O(1) tail pruning, and O(log N) binary-search arc-length sampling.
 */
class PathHistoryBuffer(initialCapacity: Int = 2048) {

    data class SamplePoint(
        var x: Float = 0f,
        var y: Float = 0f,
        var angleRadians: Float = 0f,
    )

    private var xs = FloatArray(initialCapacity)
    private var ys = FloatArray(initialCapacity)
    private var dists = FloatArray(initialCapacity)
    private var capacity = initialCapacity
    private var startIndex = 0
    var size: Int = 0
        private set

    fun clear() {
        startIndex = 0
        size = 0
    }

    /**
     * Populates a straight initial trail behind [headX], [headY] opposite [headingRadians]
     * so all initial segments start evenly spaced with valid path samples.
     */
    fun initializeTrail(
        headX: Float,
        headY: Float,
        headingRadians: Float,
        trailLength: Float,
        stepDistance: Float,
    ): Float {
        clear()
        val steps = (trailLength / stepDistance).toInt().coerceAtLeast(2)
        val dx = cos(headingRadians)
        val dy = sin(headingRadians)
        var cumulative = 0f
        for (i in steps downTo 0) {
            val distBack = i * stepDistance
            val px = headX - dx * distBack
            val py = headY - dy * distBack
            if (i < steps) {
                cumulative += stepDistance
            }
            append(px, py, cumulative)
        }
        return cumulative
    }

    fun append(x: Float, y: Float, cumulativeDistance: Float) {
        if (size == capacity) {
            grow()
        }
        val insertIndex = (startIndex + size) % capacity
        xs[insertIndex] = x
        ys[insertIndex] = y
        dists[insertIndex] = cumulativeDistance
        size++
    }

    fun lastX(): Float = xs[(startIndex + size - 1) % capacity]
    fun lastY(): Float = ys[(startIndex + size - 1) % capacity]
    fun lastDistance(): Float = dists[(startIndex + size - 1) % capacity]

    fun distanceFromLast(x: Float, y: Float): Float {
        if (size == 0) return 0f
        return hypot(x - lastX(), y - lastY())
    }

    /**
     * Samples an interpolated world position and tangent angle at [targetDistance]
     * along the stored head path. Uses binary search over monotonically increasing distances.
     */
    fun sampleAtDistance(targetDistance: Float, outPoint: SamplePoint) {
        if (size == 0) return
        if (size == 1) {
            outPoint.x = xs[startIndex]
            outPoint.y = ys[startIndex]
            return
        }

        val firstDist = dists[startIndex]
        if (targetDistance <= firstDist) {
            val idx0 = startIndex
            val idx1 = (startIndex + 1) % capacity
            outPoint.x = xs[idx0]
            outPoint.y = ys[idx0]
            outPoint.angleRadians = kotlin.math.atan2(ys[idx1] - ys[idx0], xs[idx1] - xs[idx0])
            return
        }

        val lastLogical = size - 1
        val lastIdx = (startIndex + lastLogical) % capacity
        if (targetDistance >= dists[lastIdx]) {
            val prevIdx = (startIndex + lastLogical - 1) % capacity
            outPoint.x = xs[lastIdx]
            outPoint.y = ys[lastIdx]
            outPoint.angleRadians = kotlin.math.atan2(
                ys[lastIdx] - ys[prevIdx],
                xs[lastIdx] - xs[prevIdx],
            )
            return
        }

        // Binary search in logical [0 .. lastLogical]
        var lo = 0
        var hi = lastLogical
        while (lo + 1 < hi) {
            val mid = (lo + hi) ushr 1
            val midDist = dists[(startIndex + mid) % capacity]
            if (midDist <= targetDistance) {
                lo = mid
            } else {
                hi = mid
            }
        }

        val i0 = (startIndex + lo) % capacity
        val i1 = (startIndex + hi) % capacity
        val d0 = dists[i0]
        val d1 = dists[i1]
        val span = d1 - d0
        val t = if (span > 0.0001f) ((targetDistance - d0) / span).coerceIn(0f, 1f) else 0f

        val x0 = xs[i0]
        val y0 = ys[i0]
        val x1 = xs[i1]
        val y1 = ys[i1]
        outPoint.x = x0 + (x1 - x0) * t
        outPoint.y = y0 + (y1 - y0) * t
        outPoint.angleRadians = kotlin.math.atan2(y1 - y0, x1 - x0)
    }

    /**
     * Safely discards historical points strictly older than [minDistanceToKeep]
     * while keeping at least 2 anchor points so interpolation always has a valid bracket.
     */
    fun pruneOlderThan(minDistanceToKeep: Float) {
        while (size > 2) {
            val nextIdx = (startIndex + 1) % capacity
            if (dists[nextIdx] < minDistanceToKeep) {
                startIndex = nextIdx
                size--
            } else {
                break
            }
        }
    }

    private fun grow() {
        val newCap = capacity * 2
        val newXs = FloatArray(newCap)
        val newYs = FloatArray(newCap)
        val newDists = FloatArray(newCap)
        for (i in 0 until size) {
            val oldIdx = (startIndex + i) % capacity
            newXs[i] = xs[oldIdx]
            newYs[i] = ys[oldIdx]
            newDists[i] = dists[oldIdx]
        }
        xs = newXs
        ys = newYs
        dists = newDists
        startIndex = 0
        capacity = newCap
    }
}
