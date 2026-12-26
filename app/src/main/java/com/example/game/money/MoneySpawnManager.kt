package com.example.game.money

import com.example.game.core.GameConstants
import com.example.game.core.MoneySpawningConfig
import com.example.game.entities.WormEntity
import com.example.game.world.PickupRespawnManager
import com.example.game.world.WorldPickupRegistry
import com.example.game.world.WorldRegionManager
import kotlin.math.PI
import kotlin.random.Random

/**
 * Manages object-pooled permanent world collectible slots and temporary dropped loot across
 * the 8,000 x 8,000 arena.
 *
 * Phase 5 Permanent Respawn Rule:
 * - Permanent world pickups retain their slot, unique pickup ID, original coordinates (originX, originY),
 *   and original denomination/growth value across collections.
 * - Collecting a permanent pickup schedules [PickupRespawnManager] so it reappears at the EXACT same
 *   world location after [MoneySpawningConfig.respawnDelaySeconds] (with head-clearance deferral).
 * - Temporary elimination dropped loot uses a separate slot lifecycle so it never interferes with
 *   permanent world-slot respawning.
 */
class MoneySpawnManager(
    val regionManager: WorldRegionManager,
    var config: MoneySpawningConfig = MoneySpawningConfig(),
    private val random: Random = Random.Default,
    val maxCapacity: Int = GameConstants.MAX_MONEY_POOL_CAPACITY,
) {
    private val pool: Array<MoneyPickup> = Array(maxCapacity) { MoneyPickup(slotIndex = it) }
    private val freeSlots = IntArray(maxCapacity)
    private var freeTop: Int = 0

    val pickupRegistry = WorldPickupRegistry(maxCapacity = maxCapacity)
    val respawnManager = PickupRespawnManager(
        respawnDelaySeconds = config.respawnDelaySeconds,
        maxCapacity = maxCapacity,
    )

    // Tracks slots currently animating pop-in scale (0.15 -> 1.0) without iterating the whole pool
    private val poppingSlots = IntArray(maxCapacity)
    private var poppingCount: Int = 0

    private var nextPickupId: Long = 1L
    private var targetPopulation: Int = config.targetPickupCount.coerceIn(1, maxCapacity)

    var activeCount: Int = 0
        private set

    init {
        resetPoolState()
    }

    private fun resetPoolState() {
        regionManager.clear()
        pickupRegistry.clear()
        respawnManager.clear()
        respawnManager.respawnDelaySeconds = config.respawnDelaySeconds
        freeTop = maxCapacity
        for (i in 0 until maxCapacity) {
            pool[i].deactivate()
            freeSlots[i] = maxCapacity - 1 - i
        }
        poppingCount = 0
        activeCount = 0
    }

    fun getPickupAtSlot(slotIndex: Int): MoneyPickup = pool[slotIndex]

    fun getTargetPopulation(): Int = targetPopulation

    fun setTargetPopulation(desiredCount: Int, avoidX: Float, avoidY: Float, avoidRadius: Float) {
        val clamped = desiredCount.coerceIn(1, maxCapacity)
        targetPopulation = clamped
        respawnManager.respawnDelaySeconds = config.respawnDelaySeconds
        while (pickupRegistry.permanentSlotCount < targetPopulation && freeTop > 0) {
            val chosenRegion = pickLeastPopulatedCandidateRegion()
            if (spawnInsideRegion(
                    regionIndex = chosenRegion,
                    avoidX = avoidX,
                    avoidY = avoidY,
                    avoidRadius = avoidRadius,
                    immediateFullScale = false,
                ) == null
            ) {
                break
            }
        }
    }

    fun populateInitialWorld(
        desiredCount: Int = config.targetPickupCount,
        avoidX: Float = regionManager.worldWidth * 0.5f,
        avoidY: Float = regionManager.worldHeight * 0.5f,
        avoidRadius: Float = GameConstants.DEFAULT_HEAD_RADIUS,
    ) {
        resetPoolState()
        targetPopulation = desiredCount.coerceIn(0, maxCapacity)
        if (targetPopulation <= 0) return

        val regions = regionManager.regionCount
        val basePerRegion = targetPopulation / regions
        val remainder = targetPopulation % regions

        for (regionIdx in 0 until regions) {
            repeat(basePerRegion) {
                spawnInsideRegion(
                    regionIndex = regionIdx,
                    avoidX = avoidX,
                    avoidY = avoidY,
                    avoidRadius = avoidRadius,
                    immediateFullScale = true,
                )
            }
        }

        if (remainder > 0) {
            val indices = IntArray(regions) { it }
            for (i in regions - 1 downTo 1) {
                val j = random.nextInt(i + 1)
                val tmp = indices[i]
                indices[i] = indices[j]
                indices[j] = tmp
            }
            for (k in 0 until remainder) {
                spawnInsideRegion(
                    regionIndex = indices[k],
                    avoidX = avoidX,
                    avoidY = avoidY,
                    avoidRadius = avoidRadius,
                    immediateFullScale = true,
                )
            }
        }
    }

    /**
     * Handles post-collection lifecycle:
     * - Removes from spatial grid and decrements active count.
     * - Permanent world slots keep their fixed slot, ID, origin coordinates, and denomination,
     *   entering [PickupRespawnManager] for exact-location reactivation.
     * - Temporary dropped loot returns its slot cleanly to the pool.
     */
    fun handlePickupCollected(pickup: MoneyPickup) {
        val slot = pickup.slotIndex
        regionManager.remove(slot)
        if (activeCount > 0) {
            activeCount--
        }
        if (pickup.isPermanentWorldSlot) {
            respawnManager.respawnDelaySeconds = config.respawnDelaySeconds
            respawnManager.scheduleRespawn(pickup)
        } else {
            recycleTemporaryPickup(pickup)
        }
    }

    /**
     * Reactivates an existing permanent world pickup at its exact original location,
     * ID, and denomination once its respawn timer has elapsed and position is clear.
     */
    fun reactivatePermanentPickup(pickup: MoneyPickup) {
        if (!pickup.isPermanentWorldSlot || pickup.active) return
        val slot = pickup.slotIndex
        pickup.reactivateAtOrigin(initialScale = 0.15f)
        regionManager.insert(pickup)
        activeCount++
        if (poppingCount < maxCapacity) {
            poppingSlots[poppingCount++] = slot
        }
    }

    fun updateRespawns(dtSeconds: Float, aliveWorms: List<WormEntity>) {
        respawnManager.respawnDelaySeconds = config.respawnDelaySeconds
        respawnManager.update(dtSeconds, aliveWorms, this)
    }

    /**
     * Deterministic spawn helper for placing a permanent world pickup at specific coordinates.
     */
    fun spawnSpecificAt(
        type: MoneyPickupType,
        worldX: Float,
        worldY: Float,
    ): MoneyPickup? {
        if (freeTop <= 0) return null
        val def = config.definitions.firstOrNull { it.type == type }
            ?: MoneyPickupCatalog.definitionFor(type)
        val clampedX = worldX.coerceIn(config.boundaryPadding, regionManager.worldWidth - config.boundaryPadding)
        val clampedY = worldY.coerceIn(config.boundaryPadding, regionManager.worldHeight - config.boundaryPadding)
        return activatePermanentSlot(
            def = def,
            worldX = clampedX,
            worldY = clampedY,
            immediateFullScale = true,
        )
    }

    /**
     * Spawns temporary dropped loot upon worm elimination without overwriting permanent world slots.
     */
    fun spawnDroppedLootAt(
        type: MoneyPickupType,
        worldX: Float,
        worldY: Float,
    ): MoneyPickup? {
        if (freeTop <= 0) return null
        val def = config.definitions.firstOrNull { it.type == type }
            ?: MoneyPickupCatalog.definitionFor(type)
        val clampedX = worldX.coerceIn(config.boundaryPadding, regionManager.worldWidth - config.boundaryPadding)
        val clampedY = worldY.coerceIn(config.boundaryPadding, regionManager.worldHeight - config.boundaryPadding)
        val slot = freeSlots[--freeTop]
        val pickup = pool[slot]
        val rotation = (random.nextFloat() - 0.5f) * (PI.toFloat() * 0.45f)
        val phase = random.nextFloat() * (2f * PI.toFloat())
        pickup.activateTemporaryLoot(
            pickupId = nextPickupId++,
            pickupDefinition = def,
            worldX = clampedX,
            worldY = clampedY,
            rotationRad = rotation,
            phase = phase,
            initialScale = 0.25f,
        )
        pickupRegistry.registerTemporaryLootSlot(pickup)
        regionManager.insert(pickup)
        activeCount++
        if (poppingCount < maxCapacity) {
            poppingSlots[poppingCount++] = slot
        }
        return pickup
    }

    fun recycleTemporaryPickup(pickup: MoneyPickup) {
        val slot = pickup.slotIndex
        regionManager.remove(slot)
        pickupRegistry.unregisterTemporaryLootSlot(slot)
        pickup.deactivate()
        if (freeTop < maxCapacity) {
            freeSlots[freeTop++] = slot
        }
    }

    fun updateSpawnAnimations(dtSeconds: Float) {
        if (poppingCount == 0 || dtSeconds <= 0f) return
        val delta = dtSeconds * 4.5f
        var writeIdx = 0
        for (i in 0 until poppingCount) {
            val slot = poppingSlots[i]
            val p = pool[slot]
            if (!p.active || p.spawnProgress >= 1f) {
                continue
            }
            p.spawnProgress = (p.spawnProgress + delta).coerceAtMost(1f)
            if (p.spawnProgress < 1f) {
                poppingSlots[writeIdx++] = slot
            }
        }
        poppingCount = writeIdx
    }

    fun rollWeightedDefinition(): MoneyPickupDefinition {
        val defs = config.definitions
        if (defs.isEmpty()) return MoneyPickupCatalog.GOLD_COIN

        var totalWeight = 0f
        for (i in defs.indices) {
            totalWeight += defs[i].spawnWeight.coerceAtLeast(0f)
        }
        if (totalWeight <= 0f) return defs[0]

        var roll = random.nextFloat() * totalWeight
        for (i in defs.indices) {
            roll -= defs[i].spawnWeight.coerceAtLeast(0f)
            if (roll <= 0f) return defs[i]
        }
        return defs[defs.lastIndex]
    }

    fun snapshotAllActivePickups(): List<MoneyPickup> {
        val list = ArrayList<MoneyPickup>(activeCount)
        for (i in 0 until maxCapacity) {
            val p = pool[i]
            if (p.active && !p.collected) {
                list.add(p)
            }
        }
        return list
    }

    private fun pickLeastPopulatedCandidateRegion(): Int {
        val regionCount = regionManager.regionCount
        var bestRegion = random.nextInt(regionCount)
        var bestCount = regionManager.getRegionCount(bestRegion)

        repeat(5) {
            val candidate = random.nextInt(regionCount)
            val count = regionManager.getRegionCount(candidate)
            if (count < bestCount) {
                bestCount = count
                bestRegion = candidate
            }
        }
        return bestRegion
    }

    private fun spawnInsideRegion(
        regionIndex: Int,
        avoidX: Float,
        avoidY: Float,
        avoidRadius: Float,
        immediateFullScale: Boolean,
    ): MoneyPickup? {
        if (freeTop <= 0) return null
        val def = rollWeightedDefinition()

        val margin = config.boundaryPadding.coerceAtLeast(def.visualRadius + 24f)
        val rLeft = regionManager.regionLeft(regionIndex).coerceAtLeast(margin)
        val rTop = regionManager.regionTop(regionIndex).coerceAtLeast(margin)
        val rRight = regionManager.regionRight(regionIndex).coerceAtMost(regionManager.worldWidth - margin)
        val rBottom = regionManager.regionBottom(regionIndex).coerceAtMost(regionManager.worldHeight - margin)

        val spanX = (rRight - rLeft).coerceAtLeast(1f)
        val spanY = (rBottom - rTop).coerceAtLeast(1f)
        val headClearSq = (avoidRadius + def.collectionRadius + config.wormHeadSafeClearance).let { it * it }
        val minSepSq = config.minSeparationBetweenPickups * config.minSeparationBetweenPickups

        var chosenX = rLeft + random.nextFloat() * spanX
        var chosenY = rTop + random.nextFloat() * spanY

        for (attempt in 0 until 10) {
            val candX = rLeft + random.nextFloat() * spanX
            val candY = rTop + random.nextFloat() * spanY

            val dxHead = candX - avoidX
            val dyHead = candY - avoidY
            if (dxHead * dxHead + dyHead * dyHead < headClearSq) {
                continue
            }

            if (!hasNearbyOverlap(candX, candY, minSepSq)) {
                chosenX = candX
                chosenY = candY
                break
            }
            if (attempt == 9) {
                chosenX = candX
                chosenY = candY
            }
        }

        val finalDx = chosenX - avoidX
        val finalDy = chosenY - avoidY
        if (finalDx * finalDx + finalDy * finalDy < headClearSq) {
            val fallbackRegion = (regionIndex + regionManager.regionCount / 2) % regionManager.regionCount
            val fLeft = regionManager.regionLeft(fallbackRegion).coerceAtLeast(margin)
            val fTop = regionManager.regionTop(fallbackRegion).coerceAtLeast(margin)
            val fRight = regionManager.regionRight(fallbackRegion).coerceAtMost(regionManager.worldWidth - margin)
            val fBottom = regionManager.regionBottom(fallbackRegion).coerceAtMost(regionManager.worldHeight - margin)
            chosenX = fLeft + random.nextFloat() * (fRight - fLeft).coerceAtLeast(1f)
            chosenY = fTop + random.nextFloat() * (fBottom - fTop).coerceAtLeast(1f)
        }

        return activatePermanentSlot(
            def = def,
            worldX = chosenX,
            worldY = chosenY,
            immediateFullScale = immediateFullScale,
        )
    }

    private fun hasNearbyOverlap(x: Float, y: Float, minSepSq: Float): Boolean {
        val searchR = config.minSeparationBetweenPickups
        var overlapped = false
        regionManager.forEachSlotInBounds(
            minX = x - searchR,
            minY = y - searchR,
            maxX = x + searchR,
            maxY = y + searchR,
        ) { slot ->
            val existing = pool[slot]
            if (existing.active && !existing.collected) {
                val dx = existing.x - x
                val dy = existing.y - y
                if (dx * dx + dy * dy < minSepSq) {
                    overlapped = true
                    return@forEachSlotInBounds
                }
            }
        }
        return overlapped
    }

    private fun activatePermanentSlot(
        def: MoneyPickupDefinition,
        worldX: Float,
        worldY: Float,
        immediateFullScale: Boolean,
    ): MoneyPickup? {
        if (freeTop <= 0) return null
        val slot = freeSlots[--freeTop]
        val pickup = pool[slot]
        val rotation = (random.nextFloat() - 0.5f) * (PI.toFloat() * 0.45f)
        val phase = random.nextFloat() * (2f * PI.toFloat())
        pickup.activatePermanent(
            pickupId = nextPickupId++,
            pickupDefinition = def,
            worldX = worldX,
            worldY = worldY,
            rotationRad = rotation,
            phase = phase,
            initialScale = if (immediateFullScale) 1f else 0.15f,
        )
        pickupRegistry.registerPermanentSlot(pickup)
        regionManager.insert(pickup)
        activeCount++
        if (!immediateFullScale && poppingCount < maxCapacity) {
            poppingSlots[poppingCount++] = slot
        }
        return pickup
    }
}
