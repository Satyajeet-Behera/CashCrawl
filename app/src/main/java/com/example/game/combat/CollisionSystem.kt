package com.example.game.combat

import com.example.game.core.CombatConfig
import com.example.game.core.GameConstants
import com.example.game.entities.WormEntity
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Allocation-free spatial-hash collision detection engine operating strictly in world coordinates.
 *
 * Enforced rules:
 * 1. Unique ownership check (`attacker.ownerId != ownerWorm.ownerId`) preserves full self-body overlap immunity.
 * 2. Body-to-body overlap between different worms does not trigger elimination.
 * 3. Swept head-segment vs. body-segment distance checks prevent fast boosting worms from tunneling.
 * 4. Deterministic head-to-head checks eliminate both colliding worms consistently.
 * 5. Eliminated worms (`!worm.isAlive`) are excluded and duplicate events per tick are prevented.
 */
class CollisionSystem(
    var config: CombatConfig = CombatConfig(),
    val worldWidth: Float = GameConstants.WORLD_WIDTH,
    val worldHeight: Float = GameConstants.WORLD_HEIGHT,
    val cellSize: Float = GameConstants.SPATIAL_CELL_SIZE,
    maxTrackedSegments: Int = DEFAULT_MAX_SEGMENT_NODES,
) {
    private val cellCols: Int = max(1, ceil((worldWidth / cellSize).toDouble()).toInt())
    private val cellRows: Int = max(1, ceil((worldHeight / cellSize).toDouble()).toInt())
    private val cellHeads = IntArray(cellCols * cellRows) { INVALID_NODE }

    private var nodeWormIdx = IntArray(maxTrackedSegments)
    private var nodeSegIdx = IntArray(maxTrackedSegments)
    private var nodeNext = IntArray(maxTrackedSegments)
    private var nodeCount = 0

    private val eliminatedThisTick = HashSet<Long>(16)

    fun detectCollisions(
        worms: List<WormEntity>,
        outEvents: MutableList<CollisionEvent>,
    ) {
        outEvents.clear()
        if (worms.size < 2) return

        eliminatedThisTick.clear()
        rebuildSegmentSpatialHash(worms)

        // 1. Check head-to-other-body collisions using swept head path + spatial hash
        for (i in worms.indices) {
            val attacker = worms[i]
            if (!attacker.isAlive || attacker.ownerId in eliminatedThisTick) continue

            val minX = min(attacker.previousHeadX, attacker.headX) - attacker.headRadius - MAX_SEGMENT_QUERY_PADDING
            val minY = min(attacker.previousHeadY, attacker.headY) - attacker.headRadius - MAX_SEGMENT_QUERY_PADDING
            val maxX = max(attacker.previousHeadX, attacker.headX) + attacker.headRadius + MAX_SEGMENT_QUERY_PADDING
            val maxY = max(attacker.previousHeadY, attacker.headY) + attacker.headRadius + MAX_SEGMENT_QUERY_PADDING

            val startCol = floor((max(0f, minX) / cellSize).toDouble()).toInt().coerceIn(0, cellCols - 1)
            val endCol = floor((min(worldWidth - 0.01f, maxX) / cellSize).toDouble()).toInt().coerceIn(0, cellCols - 1)
            val startRow = floor((max(0f, minY) / cellSize).toDouble()).toInt().coerceIn(0, cellRows - 1)
            val endRow = floor((min(worldHeight - 0.01f, maxY) / cellSize).toDouble()).toInt().coerceIn(0, cellRows - 1)

            var hitFound = false
            for (row in startRow..endRow) {
                if (hitFound) break
                val rowOffset = row * cellCols
                for (col in startCol..endCol) {
                    if (hitFound) break
                    var node = cellHeads[rowOffset + col]
                    while (node != INVALID_NODE) {
                        val ownerWorm = worms[nodeWormIdx[node]]
                        // STRICT OWNERSHIP CHECK: Never collide a worm's head with its own segments
                        if (ownerWorm.isAlive && ownerWorm.ownerId != attacker.ownerId) {
                            val segIdx = nodeSegIdx[node]
                            val sx = ownerWorm.segmentX[segIdx]
                            val sy = ownerWorm.segmentY[segIdx]
                            val segRadius = ownerWorm.segmentRadiusForIndex(segIdx) * config.bodyHitRadiusFactor
                            val hitDist = attacker.headRadius + segRadius

                            val distSq = distanceSqPointToSegment(
                                px = sx,
                                py = sy,
                                ax = attacker.previousHeadX,
                                ay = attacker.previousHeadY,
                                bx = attacker.headX,
                                by = attacker.headY,
                            )
                            if (distSq <= hitDist * hitDist) {
                                eliminatedThisTick.add(attacker.ownerId)
                                outEvents.add(
                                    CollisionEvent.HeadToBody(
                                        victim = attacker,
                                        killer = ownerWorm,
                                        impactX = attacker.headX,
                                        impactY = attacker.headY,
                                    ),
                                )
                                hitFound = true
                                break
                            }
                        }
                        node = nodeNext[node]
                    }
                }
            }
        }

        // 2. Deterministic head-to-head check (simultaneous pair rule: both worms eliminated)
        for (i in worms.indices) {
            val wormA = worms[i]
            if (!wormA.isAlive) continue
            for (j in (i + 1) until worms.size) {
                val wormB = worms[j]
                if (!wormB.isAlive || wormA.ownerId == wormB.ownerId) continue

                val hitRadius = (wormA.headRadius + wormB.headRadius) * config.headToHeadHitRadiusFactor
                val distSq = distanceSqSegmentToSegment(
                    ax1 = wormA.previousHeadX,
                    ay1 = wormA.previousHeadY,
                    ax2 = wormA.headX,
                    ay2 = wormA.headY,
                    bx1 = wormB.previousHeadX,
                    by1 = wormB.previousHeadY,
                    bx2 = wormB.headX,
                    by2 = wormB.headY,
                )
                if (distSq <= hitRadius * hitRadius) {
                    outEvents.add(
                        CollisionEvent.HeadToHead(
                            wormA = wormA,
                            wormB = wormB,
                            impactX = (wormA.headX + wormB.headX) * 0.5f,
                            impactY = (wormA.headY + wormB.headY) * 0.5f,
                        ),
                    )
                }
            }
        }
    }

    private fun rebuildSegmentSpatialHash(worms: List<WormEntity>) {
        cellHeads.fill(INVALID_NODE)
        nodeCount = 0

        for (wIdx in worms.indices) {
            val worm = worms[wIdx]
            if (!worm.isAlive) continue
            val segCount = worm.segmentCount
            for (sIdx in 0 until segCount) {
                if (nodeCount >= nodeWormIdx.size) {
                    growNodeCapacity()
                }
                val sx = worm.segmentX[sIdx]
                val sy = worm.segmentY[sIdx]
                val col = floor((sx / cellSize).toDouble()).toInt().coerceIn(0, cellCols - 1)
                val row = floor((sy / cellSize).toDouble()).toInt().coerceIn(0, cellRows - 1)
                val cellIdx = row * cellCols + col

                val node = nodeCount++
                nodeWormIdx[node] = wIdx
                nodeSegIdx[node] = sIdx
                nodeNext[node] = cellHeads[cellIdx]
                cellHeads[cellIdx] = node
            }
        }
    }

    private fun growNodeCapacity() {
        val newCap = nodeWormIdx.size * 2
        nodeWormIdx = nodeWormIdx.copyOf(newCap)
        nodeSegIdx = nodeSegIdx.copyOf(newCap)
        nodeNext = nodeNext.copyOf(newCap)
    }

    companion object {
        private const val INVALID_NODE = -1
        private const val DEFAULT_MAX_SEGMENT_NODES = 2048
        private const val MAX_SEGMENT_QUERY_PADDING = 72f

        fun distanceSqPointToSegment(
            px: Float,
            py: Float,
            ax: Float,
            ay: Float,
            bx: Float,
            by: Float,
        ): Float {
            val abx = bx - ax
            val aby = by - ay
            val abLenSq = abx * abx + aby * aby
            if (abLenSq <= 0.0001f) {
                val dx = px - ax
                val dy = py - ay
                return dx * dx + dy * dy
            }
            val t = (((px - ax) * abx + (py - ay) * aby) / abLenSq).coerceIn(0f, 1f)
            val cx = ax + abx * t
            val cy = ay + aby * t
            val dx = px - cx
            val dy = py - cy
            return dx * dx + dy * dy
        }

        fun distanceSqSegmentToSegment(
            ax1: Float,
            ay1: Float,
            ax2: Float,
            ay2: Float,
            bx1: Float,
            by1: Float,
            bx2: Float,
            by2: Float,
        ): Float {
            // Evaluate endpoint-to-segment distances (sufficient & exact when segments do not cross)
            // plus intersection check for crossing trajectories between ticks.
            if (segmentsIntersect(ax1, ay1, ax2, ay2, bx1, by1, bx2, by2)) return 0f
            val d1 = distanceSqPointToSegment(ax1, ay1, bx1, by1, bx2, by2)
            val d2 = distanceSqPointToSegment(ax2, ay2, bx1, by1, bx2, by2)
            val d3 = distanceSqPointToSegment(bx1, by1, ax1, ay1, ax2, ay2)
            val d4 = distanceSqPointToSegment(bx2, by2, ax1, ay1, ax2, ay2)
            return min(min(d1, d2), min(d3, d4))
        }

        private fun segmentsIntersect(
            ax1: Float,
            ay1: Float,
            ax2: Float,
            ay2: Float,
            bx1: Float,
            by1: Float,
            bx2: Float,
            by2: Float,
        ): Boolean {
            val d1 = cross(bx2 - bx1, by2 - by1, ax1 - bx1, ay1 - by1)
            val d2 = cross(bx2 - bx1, by2 - by1, ax2 - bx1, ay2 - by1)
            val d3 = cross(ax2 - ax1, ay2 - ay1, bx1 - ax1, by1 - ay1)
            val d4 = cross(ax2 - ax1, ay2 - ay1, bx2 - ax1, by2 - ay1)
            return ((d1 > 0f && d2 < 0f) || (d1 < 0f && d2 > 0f)) &&
                ((d3 > 0f && d4 < 0f) || (d3 < 0f && d4 > 0f))
        }

        private fun cross(ax: Float, ay: Float, bx: Float, by: Float): Float =
            ax * by - ay * bx
    }
}
