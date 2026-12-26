package com.example.game.world

import com.example.game.core.GameConstants
import com.example.game.money.MoneyPickup
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Spatial partitioning manager dividing the 8,000 x 8,000 square arena into:
 * 1. Coarse [regionCols] x [regionRows] spawning sectors (8x8 = 64 sectors) to ensure balanced
 *    world-wide collectible distribution.
 * 2. Fine [cellSize] spatial-hash buckets using intrusive primitive index arrays so camera culling,
 *    pickup collision queries, and overlap checks run in O(k) with zero per-frame allocations.
 */
class WorldRegionManager(
    val worldWidth: Float = GameConstants.WORLD_WIDTH,
    val worldHeight: Float = GameConstants.WORLD_HEIGHT,
    val regionCols: Int = GameConstants.WORLD_SPAWN_REGION_COLS,
    val regionRows: Int = GameConstants.WORLD_SPAWN_REGION_ROWS,
    val cellSize: Float = GameConstants.SPATIAL_CELL_SIZE,
    val maxPoolCapacity: Int = GameConstants.MAX_MONEY_POOL_CAPACITY,
) {
    val regionCount: Int = regionCols * regionRows
    val regionWidth: Float = worldWidth / regionCols
    val regionHeight: Float = worldHeight / regionRows

    val cellCols: Int = max(1, ceil((worldWidth / cellSize).toDouble()).toInt())
    val cellRows: Int = max(1, ceil((worldHeight / cellSize).toDouble()).toInt())
    private val totalCells: Int = cellCols * cellRows

    private val cellHeads = IntArray(totalCells) { INVALID_SLOT }
    private val nextInCell = IntArray(maxPoolCapacity) { INVALID_SLOT }
    private val prevInCell = IntArray(maxPoolCapacity) { INVALID_SLOT }
    private val slotCell = IntArray(maxPoolCapacity) { INVALID_SLOT }
    private val slotRegion = IntArray(maxPoolCapacity) { INVALID_SLOT }

    private val regionCounts = IntArray(regionCount)

    fun clear() {
        cellHeads.fill(INVALID_SLOT)
        nextInCell.fill(INVALID_SLOT)
        prevInCell.fill(INVALID_SLOT)
        slotCell.fill(INVALID_SLOT)
        slotRegion.fill(INVALID_SLOT)
        regionCounts.fill(0)
    }

    fun insert(pickup: MoneyPickup) {
        val slot = pickup.slotIndex
        if (slot !in 0 until maxPoolCapacity) return
        if (slotCell[slot] != INVALID_SLOT) {
            remove(slot)
        }

        val cellIdx = cellIndexFor(pickup.x, pickup.y)
        val prevHead = cellHeads[cellIdx]
        prevInCell[slot] = INVALID_SLOT
        nextInCell[slot] = prevHead
        if (prevHead != INVALID_SLOT) {
            prevInCell[prevHead] = slot
        }
        cellHeads[cellIdx] = slot
        slotCell[slot] = cellIdx

        val regionIdx = regionIndexFor(pickup.x, pickup.y)
        slotRegion[slot] = regionIdx
        regionCounts[regionIdx]++
    }

    fun remove(slot: Int) {
        if (slot !in 0 until maxPoolCapacity) return
        val cellIdx = slotCell[slot]
        if (cellIdx == INVALID_SLOT) return

        val prev = prevInCell[slot]
        val next = nextInCell[slot]
        if (prev != INVALID_SLOT) {
            nextInCell[prev] = next
        } else {
            cellHeads[cellIdx] = next
        }
        if (next != INVALID_SLOT) {
            prevInCell[next] = prev
        }

        prevInCell[slot] = INVALID_SLOT
        nextInCell[slot] = INVALID_SLOT
        slotCell[slot] = INVALID_SLOT

        val regionIdx = slotRegion[slot]
        if (regionIdx in 0 until regionCount && regionCounts[regionIdx] > 0) {
            regionCounts[regionIdx]--
        }
        slotRegion[slot] = INVALID_SLOT
    }

    fun getRegionCount(regionIndex: Int): Int =
        if (regionIndex in 0 until regionCount) regionCounts[regionIndex] else 0

    fun regionLeft(regionIndex: Int): Float = (regionIndex % regionCols) * regionWidth
    fun regionTop(regionIndex: Int): Float = (regionIndex / regionCols) * regionHeight
    fun regionRight(regionIndex: Int): Float = regionLeft(regionIndex) + regionWidth
    fun regionBottom(regionIndex: Int): Float = regionTop(regionIndex) + regionHeight

    fun regionIndexFor(worldX: Float, worldY: Float): Int {
        val col = floor((worldX / regionWidth).toDouble()).toInt().coerceIn(0, regionCols - 1)
        val row = floor((worldY / regionHeight).toDouble()).toInt().coerceIn(0, regionRows - 1)
        return row * regionCols + col
    }

    fun cellIndexFor(worldX: Float, worldY: Float): Int {
        val col = floor((worldX / cellSize).toDouble()).toInt().coerceIn(0, cellCols - 1)
        val row = floor((worldY / cellSize).toDouble()).toInt().coerceIn(0, cellRows - 1)
        return row * cellCols + col
    }

    /**
     * Iterates all pickup slots inside spatial cells intersecting the specified world bounds.
     * Safe against removing the currently visited slot during iteration.
     */
    inline fun forEachSlotInBounds(
        minX: Float,
        minY: Float,
        maxX: Float,
        maxY: Float,
        visitor: (slotIndex: Int) -> Unit,
    ) {
        val startCol = floor((max(0f, minX) / cellSize).toDouble()).toInt().coerceIn(0, cellCols - 1)
        val endCol = floor((min(worldWidth - 0.01f, maxX) / cellSize).toDouble()).toInt().coerceIn(0, cellCols - 1)
        val startRow = floor((max(0f, minY) / cellSize).toDouble()).toInt().coerceIn(0, cellRows - 1)
        val endRow = floor((min(worldHeight - 0.01f, maxY) / cellSize).toDouble()).toInt().coerceIn(0, cellRows - 1)

        for (row in startRow..endRow) {
            val rowOffset = row * cellCols
            for (col in startCol..endCol) {
                var current = headForCell(rowOffset + col)
                while (current != INVALID_SLOT) {
                    val next = nextSlot(current)
                    visitor(current)
                    current = next
                }
            }
        }
    }

    @PublishedApi
    internal fun headForCell(cellIdx: Int): Int = cellHeads[cellIdx]

    @PublishedApi
    internal fun nextSlot(slot: Int): Int = nextInCell[slot]

    companion object {
        const val INVALID_SLOT = -1
    }
}
