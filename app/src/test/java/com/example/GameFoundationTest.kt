package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.customization.ArenaThemeManager
import com.example.customization.SkinManager
import com.example.data.DataStoreSettingsRepository
import com.example.data.GraphicsQuality
import com.example.game.ai.NPCDifficulty
import com.example.game.ai.NPCMode
import com.example.game.ai.NPCPersonality
import com.example.game.core.CombatConfig
import com.example.game.core.GameConfig
import com.example.game.core.GameConstants
import com.example.game.core.MoneySpawningConfig
import com.example.game.engine.GameEngine
import com.example.game.entities.WormEntity
import com.example.game.match.MatchPhaseStatus
import com.example.game.money.MoneyPickupType
import com.example.game.rendering.Camera2D
import com.example.game.rendering.GameRenderer
import com.example.game.world.GameWorld
import com.example.game.world.WorldConfig
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GameFoundationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    // =========================================================================
    // A. CONTINUOUS WORM MOVEMENT INVARIANT
    // =========================================================================

    @Test
    fun `worm starts moving automatically without touching joystick and maintains constant base speed`() {
        val world = GameWorld(random = Random(42))
        val engine = GameEngine(world = world)
        engine.camera.setViewportSize(1280, 720)
        // Isolate pure continuous forward movement invariant from NPC combat interference
        engine.applyConfig(GameConfig(combatConfig = CombatConfig(activeNpcCount = 0)))

        val startX = world.playerWorm.headX
        val startY = world.playerWorm.headY

        // 1. Leave joystick completely untouched for 10 seconds (600 ticks)
        val dt = GameConstants.FIXED_TIMESTEP_SECONDS
        repeat(600) {
            val prevX = world.playerWorm.headX
            val prevY = world.playerWorm.headY
            engine.stepFixed(dt)
            val stepDist = hypot(world.playerWorm.headX - prevX, world.playerWorm.headY - prevY)
            // Must move continuously at constant speed on every tick (even when collecting/growing)
            assertEquals(
                "Step distance must stay constant at baseSpeed * dt",
                GameConstants.DEFAULT_WORM_SPEED * dt,
                stepDist,
                0.35f,
            )
        }

        val totalDisplacement = hypot(world.playerWorm.headX - startX, world.playerWorm.headY - startY)
        assertTrue("Worm must keep travelling without input", totalDisplacement > 2500f)
    }

    @Test
    fun `worm turns smoothly with joystick, continues gliding on release, and never stops at corners`() {
        val worm = WormEntity(
            ownerId = 1L,
            displayName = "Test",
            skinId = "emerald_dash",
            isPlayer = true,
            startX = 4000f,
            startY = 4000f,
            startHeadingRadians = 0f,
        )

        // Steer 90 degrees for one fixed tick -> gradual smooth turn
        worm.setSteeringInput(active = true, angleRadians = (PI / 2.0).toFloat())
        worm.step(GameConstants.FIXED_TIMESTEP_SECONDS, 8000f, 8000f)
        assertTrue("Turn should be smooth and bounded", worm.headingRadians in 0.01f..0.25f)

        // Release joystick -> keep gliding continuously in last heading
        val releasedHeading = worm.headingRadians
        val xAtRelease = worm.headX
        val yAtRelease = worm.headY
        worm.setSteeringInput(active = false, angleRadians = 0f)
        repeat(60) {
            worm.step(GameConstants.FIXED_TIMESTEP_SECONDS, 8000f, 8000f)
        }
        assertEquals(releasedHeading, worm.headingRadians, 0.001f)
        val distanceMoved = hypot(worm.headX - xAtRelease, worm.headY - yAtRelease)
        assertEquals(GameConstants.DEFAULT_WORM_SPEED * 1.0f, distanceMoved, 2.0f)

        // Corner interior glide: worm moves continuously along safe interior corridor without stalling
        val cornerWorm = WormEntity(
            ownerId = 2L,
            displayName = "CornerTest",
            skinId = "emerald_dash",
            isPlayer = true,
            startX = 7600f,
            startY = 7400f,
            startHeadingRadians = (PI / 2.0).toFloat(),
        )
        repeat(20) {
            val prevDist = cornerWorm.totalDistanceTravelled
            cornerWorm.step(GameConstants.FIXED_TIMESTEP_SECONDS, 8000f, 8000f)
            assertTrue(
                "Worm must never stall inside arena",
                cornerWorm.totalDistanceTravelled > prevDist + 1f,
            )
        }
    }

    // =========================================================================
    // B. MONEY SYSTEM: TYPES, DISTRIBUTION, WORLD COVERAGE, COLLECTION & RESPAWN
    // =========================================================================

    @Test
    fun `all 5 money denominations spawn with expected rarity distribution across entire 8000x8000 map`() {
        val world = GameWorld(
            config = WorldConfig(
                moneySpawning = MoneySpawningConfig(targetPickupCount = 640),
            ),
            random = Random(1337),
        )
        val pickups = world.spawnManager.snapshotAllActivePickups()
        assertEquals(640, pickups.size)

        // Verify all 64 spatial regions (1000x1000 each across 8000x8000) have pickups
        for (regionIdx in 0 until world.regionManager.regionCount) {
            assertTrue(
                "Region $regionIdx should contain money coverage",
                world.regionManager.getRegionCount(regionIdx) >= 1,
            )
        }

        // Verify pickups exist far outside the initial center viewport
        val farPickups = pickups.count { it.x < 1000f || it.x > 7000f || it.y < 1000f || it.y > 7000f }
        assertTrue("Money must populate outer world perimeter sectors", farPickups > 200)

        // Verify player head clearance on initial spawn
        val worm = world.playerWorm
        pickups.forEach { p ->
            assertTrue(p.x > 0f && p.x < GameConstants.WORLD_WIDTH)
            assertTrue(p.y > 0f && p.y < GameConstants.WORLD_HEIGHT)
            val distFromHead = hypot(p.x - worm.headX, p.y - worm.headY)
            assertTrue("Initial money must not spawn directly inside player head", distFromHead > worm.headRadius)
        }

        // Sample 5,000 weighted rolls to confirm rarity probabilities (55/25/12/6/2)
        val counts = mutableMapOf<MoneyPickupType, Int>()
        repeat(5000) {
            val def = world.spawnManager.rollWeightedDefinition()
            counts[def.type] = (counts[def.type] ?: 0) + 1
        }
        MoneyPickupType.entries.forEach { type ->
            assertTrue("Missing type $type", (counts[type] ?: 0) > 0)
        }
        val coinPct = (counts[MoneyPickupType.GOLD_COIN] ?: 0) / 5000f
        val bundlePct = (counts[MoneyPickupType.BANKNOTE_BUNDLE] ?: 0) / 5000f
        val stackPct = (counts[MoneyPickupType.CASH_STACK] ?: 0) / 5000f
        val bagPct = (counts[MoneyPickupType.MONEY_BAG] ?: 0) / 5000f
        val barPct = (counts[MoneyPickupType.GOLD_BAR] ?: 0) / 5000f

        assertEquals(0.55f, coinPct, 0.04f)
        assertEquals(0.25f, bundlePct, 0.04f)
        assertEquals(0.12f, stackPct, 0.03f)
        assertEquals(0.06f, bagPct, 0.02f)
        assertEquals(0.02f, barPct, 0.015f)
    }

    @Test
    fun `head triggers single collection and schedules exact same-location respawn`() {
        val world = GameWorld(
            config = WorldConfig(
                moneySpawning = MoneySpawningConfig(
                    targetPickupCount = 320,
                    respawnDelaySeconds = 0.6f,
                ),
            ),
            random = Random(99),
        )
        val initialPop = world.spawnManager.activeCount
        assertEquals(320, initialPop)

        // Place a Cash Stack directly ahead of the worm's head (+X direction)
        val targetX = world.playerWorm.headX + 35f
        val targetY = world.playerWorm.headY
        val stackPickup = world.spawnManager.spawnSpecificAt(MoneyPickupType.CASH_STACK, targetX, targetY)!!
        val stackOriginalId = stackPickup.id

        // Place a distant Gold Bar near tail to verify tail does not collect pickups
        val tailX = world.playerWorm.segmentX[world.playerWorm.segmentCount - 1]
        val tailY = world.playerWorm.segmentY[world.playerWorm.segmentCount - 1]
        val tailPickup = world.spawnManager.spawnSpecificAt(MoneyPickupType.GOLD_BAR, tailX, tailY)!!
        val tailOriginalId = tailPickup.id

        // Step 15 frames so head passes cleanly through targetX
        var collectedStacks = 0
        repeat(15) {
            val summary = world.step(GameConstants.FIXED_TIMESTEP_SECONDS)
            collectedStacks += summary.collectedCount
        }

        // Original stack pickup must be collected once and enter respawn queue (not teleported randomly)
        assertFalse("Collected permanent slot must be inactive during respawn delay", stackPickup.active)
        assertEquals(stackOriginalId, stackPickup.id)
        assertEquals(targetX, stackPickup.originX, 0.01f)
        assertEquals(targetY, stackPickup.originY, 0.01f)
        assertTrue(
            "Tail/distant Gold Bar should not be collected by tail",
            tailPickup.active && tailPickup.id == tailOriginalId,
        )
        assertTrue("Match cash should include at least the $15 stack", world.matchStatistics.totalCashCollected >= 15L)
        assertTrue("Collected objects >= 1", world.matchStatistics.collectedObjectCount >= 1)
        assertTrue(collectedStacks >= 1)

        // Advance simulation past 0.6s respawn delay while player has moved clear -> exact same-spot respawn!
        repeat(45) {
            world.step(GameConstants.FIXED_TIMESTEP_SECONDS)
        }
        assertTrue("Permanent Cash Stack must reactivate after delay", stackPickup.active)
        assertEquals(stackOriginalId, stackPickup.id)
        assertEquals(targetX, stackPickup.x, 0.01f)
        assertEquals(targetY, stackPickup.y, 0.01f)
        assertEquals(MoneyPickupType.CASH_STACK, stackPickup.definition.type)
    }

    // =========================================================================
    // C & D. WORM GROWTH, PATH FOLLOWING, SELF-OVERLAP & CAMERA INTEGRATION
    // =========================================================================

    @Test
    fun `progressive growth increases weight immediately, adds segments smoothly, and zooms camera out`() {
        val world = GameWorld(random = Random(7))
        val engine = GameEngine(world = world)
        engine.camera.setViewportSize(1280, 720)

        val initialSegments = world.playerWorm.segmentCount
        val initialZoom = engine.camera.zoom
        val initialWeight = world.playerWorm.weight

        // Collect a small coin (+1)
        world.spawnManager.spawnSpecificAt(
            MoneyPickupType.GOLD_COIN,
            world.playerWorm.headX + 20f,
            world.playerWorm.headY,
        )
        engine.stepFixed()
        val weightAfterCoin = world.matchStatistics.currentWeight
        assertTrue("Coin must increase weight immediately", weightAfterCoin >= initialWeight + 1L)
        assertEquals(1, world.matchStatistics.goldCoinsCollected)

        // Collect multiple Gold Bars (+100 each) directly along the head path
        repeat(6) { idx ->
            world.spawnManager.spawnSpecificAt(
                MoneyPickupType.GOLD_BAR,
                world.playerWorm.headX + 20f + idx * 10f,
                world.playerWorm.headY,
            )
            repeat(5) {
                engine.stepFixed()
            }
        }

        // Advance simulation smoothly to let growth interpolation & camera zoom progress
        repeat(120) {
            val targetAngle = world.playerWorm.headingRadians + 0.08f
            world.playerWorm.setSteeringInput(true, targetAngle)
            engine.stepFixed()
        }

        assertTrue("Large money must increase weight significantly", world.matchStatistics.currentWeight >= initialWeight + 601L)
        assertTrue("Worm segment count must grow noticeably", world.playerWorm.segmentCount > initialSegments + 12)
        assertTrue("Camera must smoothly zoom out as worm grows", engine.camera.zoom < initialZoom - 0.06f)

        // Verify worm head remains inside screen bounds and segments maintain consistent spacing
        val headScreenX = engine.camera.worldToScreenX(world.playerWorm.headX)
        val headScreenY = engine.camera.worldToScreenY(world.playerWorm.headY)
        assertTrue("Worm head must stay inside camera viewport", headScreenX in 0f..1280f && headScreenY in 0f..720f)

        val expectedSpacing = world.playerWorm.segmentSpacing
        for (i in 0 until world.playerWorm.segmentCount - 1) {
            val dx = world.playerWorm.segmentX[i] - world.playerWorm.segmentX[i + 1]
            val dy = world.playerWorm.segmentY[i] - world.playerWorm.segmentY[i + 1]
            val spacing = hypot(dx, dy)
            assertTrue(
                "Grown segment $i spacing ($spacing) must stay close to $expectedSpacing",
                abs(spacing - expectedSpacing) <= expectedSpacing * 0.25f,
            )
        }
    }

    @Test
    fun `body segments follow curved head path and allow self-body overlap`() {
        val worm = WormEntity(
            ownerId = 1L,
            displayName = "Test",
            skinId = "emerald_dash",
            isPlayer = true,
            startX = 4000f,
            startY = 4000f,
            startHeadingRadians = 0f,
        )

        repeat(180) {
            val targetAngle = worm.headingRadians + 0.12f
            worm.setSteeringInput(active = true, angleRadians = targetAngle)
            worm.step(GameConstants.FIXED_TIMESTEP_SECONDS, 8000f, 8000f)
        }

        val expectedSpacing = worm.segmentSpacing
        for (i in 0 until worm.segmentCount - 1) {
            val dx = worm.segmentX[i] - worm.segmentX[i + 1]
            val dy = worm.segmentY[i] - worm.segmentY[i + 1]
            val spacing = hypot(dx, dy)
            assertTrue(
                "Segment $i spacing ($spacing) must stay close to $expectedSpacing",
                abs(spacing - expectedSpacing) <= expectedSpacing * 0.25f,
            )
        }
        assertTrue(worm.totalDistanceTravelled > 900f)
    }

    @Test
    fun `engine handles pause, restart, forward camera lookahead, and dev growth zoom`() {
        val engine = GameEngine()
        engine.camera.setViewportSize(1280, 720)

        assertTrue(engine.camera.x > engine.world.playerWorm.headX)

        val smallZoom = Camera2D.computeZoomForGrowthFactor(0f)
        val mediumZoom = Camera2D.computeZoomForGrowthFactor(0.5f)
        val largeZoom = Camera2D.computeZoomForGrowthFactor(1.0f)
        assertTrue(smallZoom > mediumZoom && mediumZoom > largeZoom)

        engine.setDeveloperGrowthFactor(1.0f)
        repeat(90) {
            engine.stepFixed()
        }
        assertTrue(
            "Camera zoom (${engine.camera.zoom}) should interpolate smoothly toward large-worm zoom",
            engine.camera.zoom < smallZoom - 0.2f,
        )

        // Pause freezes simulation & camera
        engine.setPaused(true)
        val pausedHeadX = engine.world.playerWorm.headX
        val pausedCamX = engine.camera.x
        assertFalse(engine.update(0.1f))
        assertEquals(pausedHeadX, engine.world.playerWorm.headX, 0.001f)
        assertEquals(pausedCamX, engine.camera.x, 0.001f)

        // Restart resets worm, money population, and stats cleanly
        engine.restart()
        assertFalse(engine.isPaused)
        assertEquals(GameConstants.WORLD_CENTER_X, engine.world.playerWorm.headX, 0.1f)
        assertEquals(GameConstants.WORLD_CENTER_Y, engine.world.playerWorm.headY, 0.1f)
        assertEquals(0L, engine.world.matchStatistics.totalCashCollected)
        assertEquals(GameConstants.INITIAL_WORM_WEIGHT, engine.world.matchStatistics.currentWeight)
    }

    // =========================================================================
    // E. CAMERA BOUNDS & RENDER PERFORMANCE WITH ACTIVE COLLECTIBLES
    // =========================================================================

    @Test
    fun `camera clamps zoom and computes culled bounds within world`() {
        val camera = Camera2D()
        camera.setViewportSize(1280, 720)

        assertEquals(GameConstants.MIN_GAMEPLAY_ZOOM, camera.setZoom(0.01f), 0.0001f)
        assertEquals(GameConstants.MAX_GAMEPLAY_ZOOM, camera.setZoom(10.0f), 0.0001f)

        val bounds = RectF()
        camera.getVisibleWorldBounds(bounds)
        assertTrue(bounds.left >= 0f && bounds.top >= 0f)
        assertTrue(bounds.right <= GameConstants.WORLD_WIDTH && bounds.bottom <= GameConstants.WORLD_HEIGHT)
    }

    @Test
    fun `renderer draws all 5 collectible types, bursts, and worm efficiently across 8 themes`() {
        val scope = CoroutineScope(Job() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tempFolder.newFolder(), "renderer_themes.preferences_pb") },
        )
        val repo = DataStoreSettingsRepository(dataStore)
        val skinManager = SkinManager(repo)
        val arenaThemeManager = ArenaThemeManager(repo)

        val world = GameWorld(
            config = WorldConfig(moneySpawning = MoneySpawningConfig(targetPickupCount = 600)),
            random = Random(2026),
        )
        // Ensure all 5 types are inside the visible center viewport during render verification
        MoneyPickupType.entries.forEachIndexed { idx, type ->
            world.spawnManager.spawnSpecificAt(
                type = type,
                worldX = world.centerX + 90f + idx * 75f,
                worldY = world.centerY + 40f,
            )
        }

        val engine = GameEngine(world = world)
        engine.camera.setViewportSize(1280, 720)
        engine.camera.snapToWorm(world.playerWorm)

        val renderer = GameRenderer()
        val bitmap = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Render across all 8 arena themes & run 60-step burst to confirm smooth execution
        arenaThemeManager.themes.forEach { theme ->
            engine.stepFixed()
            renderer.render(
                canvas = canvas,
                world = world,
                camera = engine.camera,
                config = GameConfig(
                    graphicsQuality = GraphicsQuality.HIGH,
                    selectedArenaThemeId = theme.id,
                ),
                arenaTheme = theme,
                playerSkin = skinManager.previewSkins.first(),
            )
            val centerPixel = bitmap.getPixel(640, 360)
            assertTrue("Rendered pixel for ${theme.name} should be opaque", centerPixel != 0)
        }

        bitmap.recycle()
        scope.cancel()
    }

    // =========================================================================
    // F. PHASE 4 — TOUCH-ANYWHERE STEERING & TWO-FINGER MULTITOUCH BOOST
    // =========================================================================

    @Test
    fun `touch anywhere steers worm smoothly toward pointer and lifting finger keeps continuous speed`() {
        val engine = GameEngine(world = GameWorld(random = Random(11)))
        engine.camera.setViewportSize(1280, 720)
        engine.camera.snapToWorm(engine.world.playerWorm)

        val headScreenX = engine.camera.worldToScreenX(engine.world.playerWorm.headX)
        val headScreenY = engine.camera.worldToScreenY(engine.world.playerWorm.headY)

        // Touch below worm head (+Y in screen space -> +PI/2 angle)
        val downEvent = android.view.MotionEvent.obtain(
            100L,
            100L,
            android.view.MotionEvent.ACTION_DOWN,
            headScreenX,
            headScreenY + 240f,
            0,
        )
        assertTrue(engine.onTouchEvent(downEvent))
        downEvent.recycle()

        repeat(20) { engine.stepFixed() }
        assertTrue(
            "Worm should steer smoothly downward (+Y radians), got ${engine.world.playerWorm.headingRadians}",
            engine.world.playerWorm.headingRadians > 0.35f,
        )

        // Move finger above worm head (-Y -> steers upward smoothly)
        val moveEvent = android.view.MotionEvent.obtain(
            100L,
            200L,
            android.view.MotionEvent.ACTION_MOVE,
            headScreenX,
            headScreenY - 260f,
            0,
        )
        engine.onTouchEvent(moveEvent)
        moveEvent.recycle()

        val headingBeforeMoveSteps = engine.world.playerWorm.headingRadians
        repeat(25) { engine.stepFixed() }
        assertTrue(
            "Moving finger should update target direction smoothly",
            engine.world.playerWorm.headingRadians < headingBeforeMoveSteps,
        )

        // Lift finger -> worm preserves heading and never stops moving forward
        val upEvent = android.view.MotionEvent.obtain(
            100L,
            300L,
            android.view.MotionEvent.ACTION_UP,
            headScreenX,
            headScreenY - 260f,
            0,
        )
        engine.onTouchEvent(upEvent)
        upEvent.recycle()
        engine.stepFixed()

        val headingAtRelease = engine.world.playerWorm.headingRadians
        val posBeforeReleaseGlideX = engine.world.playerWorm.headX
        val posBeforeReleaseGlideY = engine.world.playerWorm.headY
        repeat(30) { engine.stepFixed() }
        assertEquals(headingAtRelease, engine.world.playerWorm.headingRadians, 0.002f)
        val distMoved = hypot(
            engine.world.playerWorm.headX - posBeforeReleaseGlideX,
            engine.world.playerWorm.headY - posBeforeReleaseGlideY,
        )
        assertEquals(GameConstants.DEFAULT_WORM_SPEED * 0.5f, distMoved, 3.0f)
    }

    @Test
    fun `two finger boost handles arbitrary release orders and ACTION_CANCEL without stuck boost`() {
        val engine = GameEngine(world = GameWorld(random = Random(12)))
        engine.camera.setViewportSize(1280, 720)
        engine.camera.snapToWorm(engine.world.playerWorm)

        // 1) Press finger 0 -> steering only (no boost)
        val p0Down = obtainMultiTouchEvent(
            action = android.view.MotionEvent.ACTION_DOWN,
            pointerIds = intArrayOf(0),
            xs = floatArrayOf(900f),
            ys = floatArrayOf(360f),
        )
        engine.onTouchEvent(p0Down)
        p0Down.recycle()
        engine.stepFixed()
        assertFalse(engine.world.playerWorm.isBoosting)

        // 2) Add finger 1 -> two fingers down activates boost
        val p1Down = obtainMultiTouchEvent(
            action = android.view.MotionEvent.ACTION_POINTER_DOWN or
                (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
            pointerIds = intArrayOf(0, 1),
            xs = floatArrayOf(900f, 300f),
            ys = floatArrayOf(360f, 500f),
        )
        engine.onTouchEvent(p1Down)
        p1Down.recycle()
        engine.stepFixed()
        assertTrue("Second finger must activate boost", engine.world.playerWorm.isBoosting)

        // 3) Lift steering finger FIRST (pointer index 0) -> boost stops cleanly & no stuck state
        val p0UpFirst = obtainMultiTouchEvent(
            action = android.view.MotionEvent.ACTION_POINTER_UP or
                (0 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
            pointerIds = intArrayOf(0, 1),
            xs = floatArrayOf(900f, 300f),
            ys = floatArrayOf(360f, 500f),
        )
        engine.onTouchEvent(p0UpFirst)
        p0UpFirst.recycle()
        engine.stepFixed()
        assertFalse("Lifting finger 0 must deactivate boost", engine.world.playerWorm.isBoosting)
        assertFalse("Lifting steering finger leaves worm gliding cleanly", engine.world.playerWorm.hasActiveSteering)

        // 4) Lift remaining finger 1, then re-engage 2 fingers & cancel via ACTION_CANCEL
        val p1Up = obtainMultiTouchEvent(
            action = android.view.MotionEvent.ACTION_UP,
            pointerIds = intArrayOf(1),
            xs = floatArrayOf(300f),
            ys = floatArrayOf(500f),
        )
        engine.onTouchEvent(p1Up)
        p1Up.recycle()

        val reDown0 = obtainMultiTouchEvent(
            action = android.view.MotionEvent.ACTION_DOWN,
            pointerIds = intArrayOf(0),
            xs = floatArrayOf(800f),
            ys = floatArrayOf(400f),
        )
        val reDown1 = obtainMultiTouchEvent(
            action = android.view.MotionEvent.ACTION_POINTER_DOWN or
                (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
            pointerIds = intArrayOf(0, 1),
            xs = floatArrayOf(800f, 200f),
            ys = floatArrayOf(400f, 200f),
        )
        engine.onTouchEvent(reDown0)
        engine.onTouchEvent(reDown1)
        reDown0.recycle()
        reDown1.recycle()
        engine.stepFixed()
        assertTrue(engine.world.playerWorm.isBoosting)

        // Lift finger 1 (boost finger) before finger 0 -> boost stops while finger 0 keeps steering
        val p1UpFirst = obtainMultiTouchEvent(
            action = android.view.MotionEvent.ACTION_POINTER_UP or
                (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
            pointerIds = intArrayOf(0, 1),
            xs = floatArrayOf(800f, 200f),
            ys = floatArrayOf(400f, 200f),
        )
        engine.onTouchEvent(p1UpFirst)
        p1UpFirst.recycle()
        engine.stepFixed()
        assertFalse(engine.world.playerWorm.isBoosting)
        assertTrue("Finger 0 should still steer when boost finger lifts", engine.world.playerWorm.hasActiveSteering)

        // Re-boost then fire ACTION_CANCEL -> must clear both steering and boost cleanly
        val reAdd1 = obtainMultiTouchEvent(
            action = android.view.MotionEvent.ACTION_POINTER_DOWN or
                (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
            pointerIds = intArrayOf(0, 1),
            xs = floatArrayOf(800f, 200f),
            ys = floatArrayOf(400f, 200f),
        )
        val cancelEvent = obtainMultiTouchEvent(
            action = android.view.MotionEvent.ACTION_CANCEL,
            pointerIds = intArrayOf(0, 1),
            xs = floatArrayOf(800f, 200f),
            ys = floatArrayOf(400f, 200f),
        )
        engine.onTouchEvent(reAdd1)
        engine.stepFixed()
        assertTrue(engine.world.playerWorm.isBoosting)
        engine.onTouchEvent(cancelEvent)
        reAdd1.recycle()
        cancelEvent.recycle()
        engine.stepFixed()

        assertFalse("ACTION_CANCEL must clear boost state", engine.world.playerWorm.isBoosting)
        assertFalse("ACTION_CANCEL must clear steering", engine.world.playerWorm.hasActiveSteering)
        assertEquals(0, engine.touchInputController.multiTouchState.currentSnapshot().activePointerCount)
    }

    // =========================================================================
    // G. PHASE 4 — BOOST PHYSICS, MASS CONSUMPTION & MINIMUM LENGTH FLOOR
    // =========================================================================

    @Test
    fun `two finger boost accelerates smoothly, consumes mass gradually, and stops at minimum length`() {
        val world = GameWorld(random = Random(31))
        val engine = GameEngine(world = world)
        engine.camera.setViewportSize(1280, 720)
        // Isolate pure boost physics from random pickups, NPC intercepts, and east wall impact
        engine.applyConfig(GameConfig(combatConfig = CombatConfig(activeNpcCount = 0)))
        world.spawnManager.populateInitialWorld(desiredCount = 0, avoidX = 0f, avoidY = 0f, avoidRadius = 0f)
        world.playerWorm.reset(startX = 800f, startY = 4000f, startHeadingRadians = 0f, initialWeight = GameConstants.INITIAL_WORM_WEIGHT)
        world.growthSystem.reset(world.playerWorm, GameConstants.INITIAL_WORM_WEIGHT)
        // Give player extra growth above initial weight so shrinking is clearly measurable within safe arena runway
        world.growthSystem.addGrowth(world.playerWorm, 70f)
        repeat(60) { engine.stepFixed() }

        val preBoostWeight = world.playerWorm.weight
        val preBoostSegments = world.playerWorm.segmentCount

        // Hold two fingers down
        val p0 = obtainMultiTouchEvent(
            action = android.view.MotionEvent.ACTION_DOWN,
            pointerIds = intArrayOf(0),
            xs = floatArrayOf(1100f),
            ys = floatArrayOf(360f),
        )
        val p1 = obtainMultiTouchEvent(
            action = android.view.MotionEvent.ACTION_POINTER_DOWN or
                (1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT),
            pointerIds = intArrayOf(0, 1),
            xs = floatArrayOf(1100f, 180f),
            ys = floatArrayOf(360f, 360f),
        )
        engine.onTouchEvent(p0)
        engine.onTouchEvent(p1)
        p0.recycle()
        p1.recycle()

        // Step 45 ticks (0.75s) -> smooth acceleration toward 160% speed and gradual shrink
        repeat(45) { engine.stepFixed() }
        assertTrue(world.playerWorm.isBoosting)
        assertTrue(
            "Boost speed (${world.playerWorm.speed}) should exceed 1.45x base speed",
            world.playerWorm.speed > GameConstants.DEFAULT_WORM_SPEED * 1.45f,
        )
        assertTrue("Boost must gradually consume worm weight", world.playerWorm.weight < preBoostWeight)

        // Continue holding two fingers until weight reaches minimum boost floor
        repeat(1800) {
            if (!world.playerWorm.isBoosting && world.playerWorm.weight <= GameConstants.MIN_WORM_WEIGHT_FOR_BOOST) {
                return@repeat
            }
            engine.stepFixed()
        }

        assertEquals(GameConstants.MIN_WORM_WEIGHT_FOR_BOOST, world.playerWorm.weight)
        assertFalse("Boost must stop automatically at minimum weight floor", world.playerWorm.isBoosting)

        // Let smooth length shrinkage & speed deceleration settle
        repeat(90) { engine.stepFixed() }
        assertTrue(
            "Boost consumption should smoothly reduce segment count",
            world.playerWorm.segmentCount < preBoostSegments,
        )
        assertTrue(
            "Worm must never shrink below minimum permitted segments",
            world.playerWorm.segmentCount >= GameConstants.MIN_WORM_SEGMENTS,
        )
        assertEquals(GameConstants.DEFAULT_WORM_SPEED, world.playerWorm.speed, 1.5f)
    }

    // =========================================================================
    // H. PHASE 4 — OWNERSHIP-AWARE COLLISION RULES & HEAD-TO-HEAD COMBAT
    // =========================================================================

    @Test
    fun `collision system preserves self-overlap and body-to-body safety while eliminating head-to-other-body`() {
        val collisionSystem = com.example.game.combat.CollisionSystem()
        val events = mutableListOf<com.example.game.combat.CollisionEvent>()

        // 1. Tight self-looping player worm must NEVER trigger self-collision
        val selfLoopWorm = WormEntity(
            ownerId = 1L,
            displayName = "Player",
            skinId = "emerald_dash",
            isPlayer = true,
            startX = 4000f,
            startY = 4000f,
            startHeadingRadians = 0f,
        )
        selfLoopWorm.applyGrowthState(0.5f, 60)
        repeat(240) {
            selfLoopWorm.setSteeringInput(true, selfLoopWorm.headingRadians + 0.16f)
            selfLoopWorm.step(GameConstants.FIXED_TIMESTEP_SECONDS, 8000f, 8000f)
        }
        val otherFarNpc = WormEntity(
            ownerId = 101L,
            displayName = "FarBot",
            skinId = "sky_glide",
            isPlayer = false,
            startX = 2000f,
            startY = 2000f,
        )
        collisionSystem.detectCollisions(listOf(selfLoopWorm, otherFarNpc), events)
        assertTrue("Self-body overlap must NEVER trigger elimination", events.isEmpty())

        // 2. Body-to-body overlap (bodies crossing with heads far apart) must be allowed
        val wormA = WormEntity(1L, "Player", "emerald_dash", true, startX = 4600f, startY = 4000f, startHeadingRadians = 0f)
        val wormB = WormEntity(2L, "Bot", "sky_glide", false, startX = 3900f, startY = 4600f, startHeadingRadians = (PI / 2.0).toFloat())
        // Position middle body segments to overlap at (4200, 4200) while heads stay > 600 units away
        wormA.segmentX[5] = 4200f
        wormA.segmentY[5] = 4200f
        wormB.segmentX[5] = 4200f
        wormB.segmentY[5] = 4200f
        collisionSystem.detectCollisions(listOf(wormA, wormB), events)
        assertTrue("Body-to-body overlap between worms must not eliminate either worm", events.isEmpty())

        // 3. Player head -> NPC body eliminates Player (victim = Player, killer = NPC)
        val player = WormEntity(1L, "Player", "emerald_dash", true, startX = 4000f, startY = 4000f)
        val npc = WormEntity(101L, "Bot1", "sky_glide", false, startX = 4150f, startY = 4000f)
        // Put NPC's 5th body segment directly on player's head path
        npc.segmentX[5] = player.headX
        npc.segmentY[5] = player.headY
        collisionSystem.detectCollisions(listOf(player, npc), events)
        assertEquals(1, events.size)
        val hit = events.first() as com.example.game.combat.CollisionEvent.HeadToBody
        assertEquals(player.ownerId, hit.victim.ownerId)
        assertEquals(npc.ownerId, hit.killer.ownerId)

        // 4. NPC head -> Player body eliminates NPC (victim = NPC, killer = Player)
        val player2 = WormEntity(1L, "Player", "emerald_dash", true, startX = 3000f, startY = 3000f)
        val npc2 = WormEntity(102L, "Bot2", "mint_banknote", false, startX = 3100f, startY = 3100f)
        player2.segmentX[6] = npc2.headX
        player2.segmentY[6] = npc2.headY
        collisionSystem.detectCollisions(listOf(player2, npc2), events)
        assertEquals(1, events.size)
        val npcHit = events.first() as com.example.game.combat.CollisionEvent.HeadToBody
        assertEquals(npc2.ownerId, npcHit.victim.ownerId)
        assertEquals(player2.ownerId, npcHit.killer.ownerId)

        // 5. NPC head -> another NPC body eliminates attacking NPC
        val npcAttacker = WormEntity(103L, "Bot3", "bullion_buddy", false, startX = 2500f, startY = 2500f)
        val npcTarget = WormEntity(104L, "Bot4", "neon_jackpot", false, startX = 2700f, startY = 2500f)
        npcTarget.segmentX[4] = npcAttacker.headX
        npcTarget.segmentY[4] = npcAttacker.headY
        collisionSystem.detectCollisions(listOf(npcAttacker, npcTarget), events)
        assertEquals(1, events.size)
        val npcVsNpc = events.first() as com.example.game.combat.CollisionEvent.HeadToBody
        assertEquals(npcAttacker.ownerId, npcVsNpc.victim.ownerId)
        assertEquals(npcTarget.ownerId, npcVsNpc.killer.ownerId)

        // 6. Swept fast-boost collision prevents tunneling when head crosses an opponent segment between ticks
        val fastWorm = WormEntity(1L, "Fast", "emerald_dash", true, startX = 5000f, startY = 5000f, startHeadingRadians = 0f)
        fastWorm.speed = 6000f
        fastWorm.step(GameConstants.FIXED_TIMESTEP_SECONDS, 8000f, 8000f) // jumps +100 units in 1 step
        val barrierWorm = WormEntity(200L, "Wall", "sky_glide", false, startX = 5200f, startY = 5200f)
        barrierWorm.segmentX[4] = 5050f // midpoint of swept segment [5000 -> 5100]
        barrierWorm.segmentY[4] = 5000f
        collisionSystem.detectCollisions(listOf(fastWorm, barrierWorm), events)
        assertTrue("Swept collision check must catch fast boosting tunnelers", events.isNotEmpty())

        // 7. Deterministic head-to-head collision eliminates BOTH worms
        val headA = WormEntity(1L, "A", "emerald_dash", true, startX = 6000f, startY = 6000f, startHeadingRadians = 0f)
        val headB = WormEntity(105L, "B", "sky_glide", false, startX = 6020f, startY = 6000f, startHeadingRadians = PI.toFloat())
        collisionSystem.detectCollisions(listOf(headA, headB), events)
        assertTrue(events.any { it is com.example.game.combat.CollisionEvent.HeadToHead })
        val h2h = events.first { it is com.example.game.combat.CollisionEvent.HeadToHead } as com.example.game.combat.CollisionEvent.HeadToHead
        assertTrue(
            (h2h.wormA.ownerId == 1L && h2h.wormB.ownerId == 105L) ||
                (h2h.wormA.ownerId == 105L && h2h.wormB.ownerId == 1L),
        )
    }

    // =========================================================================
    // I. PHASE 4 — ELIMINATION LOOT DROPS, LEADERBOARD, GAME OVER & RESTART
    // =========================================================================

    @Test
    fun `npc elimination drops collectable loot, updates leaderboard, and player death triggers game over and clean restart`() {
        val world = GameWorld(random = Random(77))
        val engine = GameEngine(world = world)
        engine.camera.setViewportSize(1280, 720)

        // Verify initial leaderboard contains all alive worms sorted descending by weight
        val initialLeaderboard = world.leaderboardManager.buildLeaderboard(
            worms = world.allWorms,
            maxDisplayed = world.allWorms.size,
        )
        assertEquals(world.allWorms.size, initialLeaderboard.size)
        for (i in 0 until initialLeaderboard.size - 1) {
            assertTrue(initialLeaderboard[i].weight >= initialLeaderboard[i + 1].weight)
        }

        // Grow player above all NPCs and verify player climbs to rank #1
        world.growthSystem.addGrowth(world.playerWorm, 300f)
        world.growthSystem.update(world.playerWorm, 1f)
        val grownLeaderboard = world.leaderboardManager.buildLeaderboard(world.allWorms)
        assertTrue("Player with 400 weight must climb leaderboard", grownLeaderboard.first().isPlayer)
        assertEquals(1, grownLeaderboard.first().rank)

        // Force NPC #0's head to collide with Player's trailing body segment -> NPC eliminated!
        val victimNpc = world.npcWorms.first()
        val victimStartWeight = victimNpc.weight
        val pickupsBeforeKill = world.spawnManager.activeCount
        // Place victim NPC head onto player's 6th body segment
        victimNpc.reset(
            startX = world.playerWorm.segmentX[6],
            startY = world.playerWorm.segmentY[6],
            startHeadingRadians = 0f,
            initialWeight = victimStartWeight,
        )
        engine.stepFixed()

        assertFalse("Eliminated NPC must be marked dead", victimNpc.isAlive)
        assertTrue("Player elimination count should increment", world.matchManager.npcsEliminated >= 1)
        assertTrue(
            "Eliminated NPC must drop collectible loot pickups",
            world.spawnManager.activeCount > pickupsBeforeKill,
        )

        // Verify eliminated NPC no longer moves or remains on leaderboard
        val deadX = victimNpc.headX
        val deadY = victimNpc.headY
        repeat(10) { engine.stepFixed() }
        assertEquals(deadX, victimNpc.headX, 0.001f)
        assertEquals(deadY, victimNpc.headY, 0.001f)
        val afterKillBoard = world.leaderboardManager.buildLeaderboard(
            worms = world.allWorms,
            maxDisplayed = world.allWorms.size,
        )
        assertFalse(afterKillBoard.any { it.ownerId == victimNpc.ownerId })

        // Verify player can collect dropped loot near victim position
        val droppedPickup = world.spawnManager.snapshotAllActivePickups()
            .minByOrNull { hypot(it.x - deadX, it.y - deadY) }!!
        val distanceToVictim = hypot(droppedPickup.x - deadX, droppedPickup.y - deadY)
        assertTrue("Dropped loot should be near elimination site", distanceToVictim < 260f)

        // Now eliminate player against an alive NPC body -> triggers GAME_OVER & MatchStatistics
        val aliveNpc = world.npcWorms.first { it.isAlive }
        world.playerWorm.reset(
            startX = aliveNpc.segmentX[5],
            startY = aliveNpc.segmentY[5],
            startHeadingRadians = 0f,
            initialWeight = world.playerWorm.weight,
        )
        engine.stepFixed()

        assertFalse(world.playerWorm.isAlive)
        assertEquals(com.example.game.match.MatchPhaseStatus.GAME_OVER, world.matchManager.status)
        val finalStats = engine.currentMatchStatistics()
        assertTrue(finalStats.isMatchOver)
        assertTrue(finalStats.npcsEliminated >= 1)
        assertTrue(finalStats.currentRank in 1..finalStats.totalContenders)

        // Restart cleanly resets player, NPCs, boost, match state, camera while preserving skin
        val chosenSkin = "royal_sovereign"
        engine.setSkinId(chosenSkin)
        engine.restart(chosenSkin)
        assertTrue(world.playerWorm.isAlive)
        assertEquals(chosenSkin, world.playerWorm.skinId)
        assertEquals(GameConstants.INITIAL_WORM_WEIGHT, world.playerWorm.weight)
        assertEquals(GameConstants.INITIAL_WORM_SEGMENTS, world.playerWorm.segmentCount)
        assertFalse(world.playerWorm.isBoosting)
        assertEquals(com.example.game.match.MatchPhaseStatus.ACTIVE, world.matchManager.status)
        assertEquals(0, world.matchManager.npcsEliminated)
        assertTrue("All NPCs must respawn alive on restart", world.npcWorms.all { it.isAlive })
    }

    @Test
    fun `canvas renders multiple active worms, boost glow, and elimination effects smoothly at 1280x720`() {
        val scope = CoroutineScope(Job() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tempFolder.newFolder(), "phase4_render.preferences_pb") },
        )
        val repo = DataStoreSettingsRepository(dataStore)
        val skinManager = SkinManager(repo)
        val arenaThemeManager = ArenaThemeManager(repo)

        val world = GameWorld(random = Random(888))
        val engine = GameEngine(world = world)
        engine.camera.setViewportSize(1280, 720)
        engine.camera.snapToWorm(world.playerWorm)

        // Bring NPCs into visible camera viewport & activate boost + elimination burst
        world.npcWorms.forEachIndexed { idx, npc ->
            npc.reset(
                startX = world.centerX + 120f + idx * 45f,
                startY = world.centerY - 110f + idx * 40f,
                startHeadingRadians = idx * 0.6f,
                initialWeight = 130L + idx * 20L,
            )
        }
        world.playerWorm.isBoosting = true
        world.playerWorm.boostBlend = 1f
        world.eliminationEffects[0].trigger(world.centerX + 160f, world.centerY + 80f, 36f, 0xFFFFD84D.toInt())

        val renderer = GameRenderer()
        val bitmap = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        repeat(20) {
            engine.stepFixed()
            renderer.render(
                canvas = canvas,
                world = world,
                camera = engine.camera,
                config = GameConfig(graphicsQuality = GraphicsQuality.HIGH),
                arenaTheme = arenaThemeManager.themes.first(),
                playerSkin = skinManager.previewSkins.first(),
                skinResolver = skinManager::getSkinById,
            )
        }
        assertTrue(bitmap.getPixel(640, 360) != 0)
        bitmap.recycle()
        scope.cancel()
    }

    // =========================================================================
    // J. PHASE 5 — EXACT SAME-LOCATION RESPAWN (ALL 5 TYPES, NPC, OFF-CAMERA, CLEARANCE)
    // =========================================================================

    @Test
    fun `all 5 denominations respawn at exact original coordinates for player, NPCs, off-camera, and defer when occupied`() {
        val world = GameWorld(
            config = WorldConfig(
                moneySpawning = MoneySpawningConfig(
                    targetPickupCount = 120,
                    respawnDelaySeconds = 1.2f,
                ),
            ),
            random = Random(314),
        )
        // Clear NPC interference during controlled slot checks except one deterministic NPC
        world.npcPopulationManager.autoRespawnEnabled = false
        for (i in 1 until world.npcWorms.size) {
            world.npcWorms[i].eliminate()
        }

        // 1. Test all 5 denominations placed cleanly along player path + far off-camera corner
        val slotRecords = MoneyPickupType.entries.mapIndexed { idx, type ->
            val x = if (idx < 4) 1500f + idx * 140f else 7420f
            val y = if (idx < 4) 4000f else 7380f
            val pickup = world.spawnManager.spawnSpecificAt(type, x, y)!!
            Triple(pickup, pickup.id, Pair(pickup.originX, pickup.originY))
        }
        val permanentSlotsBefore = world.spawnManager.pickupRegistry.permanentSlotCount

        // Player collects the first 4 pickups sequentially; NPC #0 collects off-camera slot #4 at (7420, 7380)
        for (idx in 0 until 4) {
            val (pickup, _, pos) = slotRecords[idx]
            world.playerWorm.reset(pos.first - 10f, pos.second, 0f, initialWeight = 120L)
            repeat(6) {
                world.step(GameConstants.FIXED_TIMESTEP_SECONDS)
            }
            assertFalse("${pickup.originDefinition.type} should become inactive on collection", pickup.active)
        }

        val (offCamPickup, offCamId, offCamPos) = slotRecords[4]
        val collectorNpc = world.npcWorms[0]
        collectorNpc.reset(offCamPos.first - 12f, offCamPos.second, 0f, initialWeight = 130L)
        repeat(6) {
            world.step(GameConstants.FIXED_TIMESTEP_SECONDS)
        }
        assertFalse("Off-camera pickup collected by NPC must go inactive", offCamPickup.active)

        // Move both player & NPC safely away from all 5 origins and advance 1.3s (> 1.2s delay)
        world.playerWorm.reset(3000f, 3000f, 0f, initialWeight = world.playerWorm.weight)
        collectorNpc.reset(6000f, 6000f, 0f, initialWeight = collectorNpc.weight)
        repeat(78) {
            world.step(GameConstants.FIXED_TIMESTEP_SECONDS)
        }

        // Verify exact same slot, exact same ID, exact same coordinates, exact same denomination, zero duplicate slots
        slotRecords.forEach { (pickup, expectedId, expectedPos) ->
            assertTrue("Pickup $expectedId must reactivate after respawn timer", pickup.active)
            assertFalse(pickup.collected)
            assertEquals(expectedId, pickup.id)
            assertEquals(expectedPos.first, pickup.x, 0.001f)
            assertEquals(expectedPos.second, pickup.y, 0.001f)
        }
        assertEquals(offCamId, offCamPickup.id)
        assertEquals(permanentSlotsBefore, world.spawnManager.pickupRegistry.permanentSlotCount)

        // 2. Verify safe head-clearance deferral: hold player head right over pickup origin as timer expires
        val guardedPickup = slotRecords[0].first
        val guardedPos = slotRecords[0].third
        world.playerWorm.reset(guardedPos.first - 8f, guardedPos.second, 0f, initialWeight = 120L)
        repeat(3) { world.step(GameConstants.FIXED_TIMESTEP_SECONDS) }
        assertFalse(guardedPickup.active)

        // Hold head stationary over guardedPos via direct respawnManager updates for >1.2s
        world.playerWorm.reset(guardedPos.first, guardedPos.second, 0f, initialWeight = 120L)
        repeat(80) {
            world.spawnManager.updateRespawns(GameConstants.FIXED_TIMESTEP_SECONDS, world.allWorms)
        }
        assertFalse("Pickup must defer reactivation while head occupies its radius", guardedPickup.active)
        assertTrue(guardedPickup.waitingForClearance)

        // Move head away and tick once -> pickup returns cleanly at exact origin
        world.playerWorm.reset(guardedPos.first + 350f, guardedPos.second, 0f, initialWeight = 120L)
        world.spawnManager.updateRespawns(GameConstants.FIXED_TIMESTEP_SECONDS, world.allWorms)
        assertTrue("Pickup must reactivate immediately once head moves clear", guardedPickup.active)
        assertEquals(guardedPos.first, guardedPickup.x, 0.001f)
        assertEquals(guardedPos.second, guardedPickup.y, 0.001f)
    }

    // =========================================================================
    // K. PHASE 5 — DEADLY SQUARE WORLD BOUNDARY (PLAYER + NPC)
    // =========================================================================

    @Test
    fun `deadly world boundary eliminates player and NPCs on head contact without allowing crossing or body-only false kills`() {
        val world = GameWorld(random = Random(515))
        world.npcPopulationManager.autoRespawnEnabled = false

        // 1. Body-only contact near boundary while head is safely inside must NOT eliminate
        val safeHeadWorm = WormEntity(900L, "BodyWallSafe", "emerald_dash", false, startX = 280f, startY = 4000f, startHeadingRadians = 0f)
        safeHeadWorm.segmentX[5] = GameConstants.BOUNDARY_COLLISION_INSET + 1f
        safeHeadWorm.segmentY[5] = 4000f
        assertFalse(world.worldBoundarySystem.isHeadTouchingBoundary(safeHeadWorm))

        // 2. NPC head hitting top wall eliminates that NPC immediately and drops loot
        val edgeNpc = world.npcWorms.first()
        val npcMaxHeadBound = world.width - world.worldBoundarySystem.boundaryInset - edgeNpc.headRadius
        edgeNpc.reset(4000f, world.worldBoundarySystem.boundaryInset + edgeNpc.headRadius + 4f, (-PI / 2.0).toFloat(), 140L)
        repeat(4) { world.step(GameConstants.FIXED_TIMESTEP_SECONDS) }
        assertFalse("NPC reaching square boundary must be eliminated", edgeNpc.isAlive)
        assertTrue("NPC head must stay clamped within visible world boundary", edgeNpc.headY >= world.worldBoundarySystem.boundaryInset)

        // 3. Player head hitting right boundary triggers elimination, stops movement/boost, preserves stats, and triggers GAME_OVER
        world.playerWorm.reset(npcMaxHeadBound - 4f, 4000f, 0f, initialWeight = 220L)
        world.playerWorm.isBoosting = true
        world.step(GameConstants.FIXED_TIMESTEP_SECONDS)
        world.step(GameConstants.FIXED_TIMESTEP_SECONDS)

        assertFalse("Player head touching right perimeter must be eliminated", world.playerWorm.isAlive)
        assertFalse("Player boost must disable immediately on boundary elimination", world.playerWorm.isBoosting)
        assertEquals(0f, world.playerWorm.speed, 0.001f)
        assertTrue("Player head must not cross outside arena boundary", world.playerWorm.headX <= world.width - world.worldBoundarySystem.boundaryInset)
        assertEquals(MatchPhaseStatus.GAME_OVER, world.matchManager.status)
    }

    // =========================================================================
    // L. PHASE 5 — 7 NPC PERSONALITIES, INTELLIGENCE, FAIRNESS & AVOIDANCE
    // =========================================================================

    @Test
    fun `all 7 npc personalities spawn cleanly, move continuously without freezing, and show distinct decision profiles`() {
        val world = GameWorld(random = Random(620))
        val engine = GameEngine(world = world)
        engine.camera.setViewportSize(1280, 720)
        engine.applyConfig(
            GameConfig(
                combatConfig = CombatConfig(
                    activeNpcCount = 8,
                    npcDifficulty = NPCDifficulty.NORMAL,
                ),
            ),
        )

        val npcs = world.npcPopulationManager.npcs
        assertEquals(8, npcs.size)
        val presentPersonalities = npcs.map { it.personality }.toSet()
        assertEquals(
            "All 7 distinct NPC personalities must be active in arena",
            NPCPersonality.entries.toSet(),
            presentPersonalities,
        )

        // Verify unique ownerIds, distinct starting headings/positions, and player separation
        assertEquals(npcs.size, npcs.map { it.ownerId }.toSet().size)
        npcs.forEach { npc ->
            val distFromPlayer = hypot(npc.worm.headX - world.playerWorm.headX, npc.worm.headY - world.playerWorm.headY)
            assertTrue("NPC ${npc.worm.displayName} must not spawn on player", distFromPlayer > 600f)
        }

        // Run 120 ticks (2 seconds): verify every alive NPC moves continuously on every step (never stalls during AI ticks)
        val startPositions = npcs.map { it.worm.headX to it.worm.headY }
        repeat(120) {
            val prevPositions = npcs.map { it.worm.headX to it.worm.headY }
            engine.stepFixed(GameConstants.FIXED_TIMESTEP_SECONDS)
            npcs.forEachIndexed { idx, npc ->
                if (npc.isAlive) {
                    val stepDist = hypot(npc.worm.headX - prevPositions[idx].first, npc.worm.headY - prevPositions[idx].second)
                    assertTrue(
                        "NPC ${npc.worm.displayName} must never become stationary (stepDist=$stepDist)",
                        stepDist > GameConstants.DEFAULT_WORM_SPEED * GameConstants.FIXED_TIMESTEP_SECONDS * 0.85f,
                    )
                }
            }
        }

        // Verify independent movement paths (curved tactics can reduce Euclidean chord, so check actual travelled distance + heading divergence)
        val travelledDistances = npcs.map { it.worm.totalDistanceTravelled }
        assertTrue("All NPCs must travel continuously across path", travelledDistances.all { it > 550f })
        val headings = npcs.map { it.worm.headingRadians }
        assertTrue("NPCs must diverge across independent headings", headings.toSet().size >= 5)

        // Verify controlled scenario differences between personalities without stacking NPCs on top of each other:
        world.spawnManager.populateInitialWorld(desiredCount = 0, avoidX = 0f, avoidY = 0f, avoidRadius = 0f)
        val controller = world.npcPopulationManager.controller

        val collector = npcs.first { it.personality == NPCPersonality.COLLECTOR }
        val defender = npcs.first { it.personality == NPCPersonality.DEFENDER }
        val aggressor = npcs.first { it.personality == NPCPersonality.AGGRESSOR }
        val trapper = npcs.first { it.personality == NPCPersonality.TRAPPER }
        val explorer = npcs.first { it.personality == NPCPersonality.EXPLORER }

        // Explorer with open arena explores via independent waypoint
        explorer.resetAt(4000f, 4000f, 0f, weight = 140L)
        controller.forceEvaluateAll(listOf(explorer), listOf(explorer.worm), world.spawnManager, world.regionManager)
        assertEquals(NPCMode.EXPLORE, explorer.currentMode)

        // Collector with a nearby Gold Bar prioritizes SEEK_CASH
        val goldBar = world.spawnManager.spawnSpecificAt(MoneyPickupType.GOLD_BAR, 4260f, 3960f)!!
        collector.resetAt(4000f, 4000f, 0f, weight = 140L)
        world.playerWorm.reset(4220f, 4090f, 0.2f, initialWeight = 165L)
        controller.forceEvaluateAll(listOf(collector), listOf(collector.worm, world.playerWorm), world.spawnManager, world.regionManager)
        assertTrue(goldBar.active)
        assertEquals(NPCMode.SEEK_CASH, collector.currentMode)

        // Defender with a close larger rival prioritizes EVADE_THREAT
        defender.resetAt(4000f, 4000f, 0f, weight = 140L)
        world.playerWorm.reset(4165f, 4030f, 3.0f, initialWeight = 420L)
        controller.forceEvaluateAll(listOf(defender), listOf(defender.worm, world.playerWorm), world.spawnManager, world.regionManager)
        assertEquals(NPCMode.EVADE_THREAT, defender.currentMode)

        // Aggressor & Trapper with size advantage and vulnerable rival cruising ahead engage ATTACK_INTERCEPT / TRAP_MANEUVER
        world.playerWorm.reset(4420f, 4120f, 0.3f, initialWeight = 130L)
        aggressor.resetAt(4000f, 4000f, 0f, weight = 260L)
        trapper.resetAt(4000f, 4000f, 0f, weight = 260L)
        trapper.worm.applyGrowthState(0.35f, 32)
        controller.forceEvaluateAll(listOf(aggressor), listOf(aggressor.worm, world.playerWorm), world.spawnManager, world.regionManager)
        controller.forceEvaluateAll(listOf(trapper), listOf(trapper.worm, world.playerWorm), world.spawnManager, world.regionManager)
        assertTrue(
            "Aggressor/Trapper should prioritize tactical offense or interception differently from Defender",
            aggressor.currentMode == NPCMode.ATTACK_INTERCEPT || trapper.currentMode == NPCMode.TRAP_MANEUVER,
        )
        assertTrue(
            "Personalities should exhibit genuinely distinct modes",
            setOf(collector.currentMode, defender.currentMode, aggressor.currentMode, trapper.currentMode, explorer.currentMode).size >= 3,
        )
    }

    @Test
    fun `npc predictive boundary avoidance, collision avoidance, and fair mass-consuming boost work accurately`() {
        val world = GameWorld(random = Random(707))
        val controller = world.npcPopulationManager.controller

        // 1. Boundary avoidance turns NPC safely inward before hitting deadly perimeter
        val borderNpc = world.npcPopulationManager.npcs.first()
        borderNpc.resetAt(
            startX = 7760f,
            startY = 4000f,
            startHeadingRadians = 0f, // heading directly toward east boundary
            weight = 150L,
        )
        repeat(45) {
            world.step(GameConstants.FIXED_TIMESTEP_SECONDS)
        }
        assertTrue("Smart NPC must detect boundary and survive via inward steering", borderNpc.isAlive)
        assertTrue(
            "NPC heading should turn away from east wall (+X), heading=${borderNpc.worm.headingRadians}",
            abs(borderNpc.worm.headingRadians) > 0.7f,
        )

        // 2. NPC boosting consumes mass fairly and obeys exact minimum weight cutoff
        val boostNpc = world.npcPopulationManager.npcs[1]
        boostNpc.resetAt(3000f, 3000f, 0f, weight = 105L)
        repeat(40) {
            boostNpc.boostController.updateBoost(
                worm = boostNpc.worm,
                boostRequested = true,
                growthSystem = world.growthSystem,
                dtSeconds = GameConstants.FIXED_TIMESTEP_SECONDS,
            )
            boostNpc.worm.step(GameConstants.FIXED_TIMESTEP_SECONDS, world.width, world.height)
            world.growthSystem.update(boostNpc.worm, GameConstants.FIXED_TIMESTEP_SECONDS)
        }
        assertTrue("NPC boost must consume weight fairly", boostNpc.worm.weight < 105L)
        repeat(300) {
            boostNpc.boostController.updateBoost(
                worm = boostNpc.worm,
                boostRequested = true,
                growthSystem = world.growthSystem,
                dtSeconds = GameConstants.FIXED_TIMESTEP_SECONDS,
            )
        }
        assertEquals(GameConstants.MIN_WORM_WEIGHT_FOR_BOOST, boostNpc.worm.weight)
        assertFalse("NPC boost must cut off fairly at minimum boost weight", boostNpc.worm.isBoosting)

        // 3. Awareness fairness: an opponent 4000 units away is NOT seen by bounded scanner
        val farWorm = world.npcPopulationManager.npcs[2]
        farWorm.resetAt(1200f, 1200f, 0f, weight = 140L)
        world.playerWorm.reset(6800f, 6800f, 0f, initialWeight = 500L)
        controller.forceEvaluateAll(listOf(farWorm), world.allWorms, world.spawnManager, world.regionManager)
        assertTrue("Distant player beyond awarenessRadius must not overwrite NPC opponent target", farWorm.aiState.targetOpponentId != world.playerWorm.ownerId)
    }

    @Test
    fun `full npc population, 600 pickups, combat, leaderboard, and 1280x720 rendering sustain smooth performance`() {
        val scope = CoroutineScope(Job() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tempFolder.newFolder(), "phase5_perf.preferences_pb") },
        )
        val repo = DataStoreSettingsRepository(dataStore)
        val skinManager = SkinManager(repo)
        val arenaThemeManager = ArenaThemeManager(repo)

        val world = GameWorld(
            config = WorldConfig(moneySpawning = MoneySpawningConfig(targetPickupCount = 600)),
            random = Random(2027),
        )
        val engine = GameEngine(world = world)
        engine.camera.setViewportSize(1280, 720)
        engine.applyConfig(
            GameConfig(
                graphicsQuality = GraphicsQuality.HIGH,
                selectedArenaThemeId = arenaThemeManager.themes.first().id,
                combatConfig = CombatConfig(
                    activeNpcCount = GameConstants.MAX_ACTIVE_NPCS,
                    npcDifficulty = NPCDifficulty.HARD,
                ),
            ),
        )
        assertEquals(GameConstants.MAX_ACTIVE_NPCS, world.npcWorms.size)

        val renderer = GameRenderer()
        val bitmap = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val startNanos = System.nanoTime()
        // Run 180 fixed ticks (3 simulated seconds) with full 10 AI NPCs + 600 pickups + periodic Canvas draws
        for (tick in 0 until 180) {
            engine.stepFixed(GameConstants.FIXED_TIMESTEP_SECONDS)
            if (tick % 3 == 0) {
                renderer.render(
                    canvas = canvas,
                    world = world,
                    camera = engine.camera,
                    config = GameConfig(
                        graphicsQuality = GraphicsQuality.HIGH,
                        selectedArenaThemeId = arenaThemeManager.themes.first().id,
                    ),
                    arenaTheme = arenaThemeManager.themes.first(),
                    playerSkin = skinManager.previewSkins.first(),
                    skinResolver = skinManager::getSkinById,
                )
            }
        }
        val elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L

        val board = world.leaderboardManager.buildLeaderboard(world.allWorms)
        assertTrue("Leaderboard must stay populated and sorted descending", board.isNotEmpty())
        for (i in 0 until board.size - 1) {
            assertTrue(board[i].weight >= board[i + 1].weight)
        }
        assertTrue("Sky Blue rendered viewport pixel must remain valid & opaque", bitmap.getPixel(640, 360) != 0)
        assertTrue("3-second 10-NPC + 600-pickup + 60-render stress burst took ${elapsedMs}ms (expected < 10000ms)", elapsedMs < 10_000L)

        bitmap.recycle()
        scope.cancel()
    }

    private fun obtainMultiTouchEvent(
        action: Int,
        pointerIds: IntArray,
        xs: FloatArray,
        ys: FloatArray,
    ): android.view.MotionEvent {
        val props = Array(pointerIds.size) { i ->
            android.view.MotionEvent.PointerProperties().apply {
                id = pointerIds[i]
                toolType = android.view.MotionEvent.TOOL_TYPE_FINGER
            }
        }
        val coords = Array(pointerIds.size) { i ->
            android.view.MotionEvent.PointerCoords().apply {
                x = xs[i]
                y = ys[i]
                pressure = 1f
                size = 1f
            }
        }
        return android.view.MotionEvent.obtain(
            500L,
            500L,
            action,
            pointerIds.size,
            props,
            coords,
            0,
            0,
            1f,
            1f,
            0,
            0,
            android.view.InputDevice.SOURCE_TOUCHSCREEN,
            0,
        )
    }
}
