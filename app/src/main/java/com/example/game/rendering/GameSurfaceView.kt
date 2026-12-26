package com.example.game.rendering

import android.content.Context
import android.graphics.PixelFormat
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.example.audio.AndroidCollectionSoundPlayer
import com.example.audio.SoundFeedbackPlayer
import com.example.customization.ArenaThemeDefinition
import com.example.customization.SkinDefinition
import com.example.game.core.GameConfig
import com.example.game.engine.GameEngine
import com.example.game.engine.GameLifecycleController
import com.example.game.engine.GameLoop
import com.example.game.match.MatchStatistics
import com.example.input.BoostTransitionEvent

/**
 * Dedicated Android SurfaceView hosting the live 2D Cash Crawl arena, touch-anywhere steering
 * and two-finger boost input handling, combat rendering, and dynamic camera rendering.
 */
class GameSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : SurfaceView(context, attrs), SurfaceHolder.Callback, GameLifecycleController {

    val engine: GameEngine = GameEngine()
    private val renderer: GameRenderer = GameRenderer()
    private val soundPlayer: SoundFeedbackPlayer = AndroidCollectionSoundPlayer()
    private val renderLock = Any()

    private var gameLoop: GameLoop? = null
    private var currentConfig: GameConfig = GameConfig()
    private var currentArenaTheme: ArenaThemeDefinition? = null
    private var currentPlayerSkin: SkinDefinition? = null
    private var skinResolver: ((String) -> SkinDefinition)? = null

    private var isSurfaceCreated: Boolean = false
    private var isSimulationPaused: Boolean = false

    init {
        holder.setFormat(PixelFormat.OPAQUE)
        holder.addCallback(this)
        isFocusable = false
        isClickable = true
        engine.onPickupsCollectedListener = { summary ->
            soundPlayer.playMoneyCollected(summary.maxSingleCashValue)
        }
        engine.onBoostTransitionListener = { event ->
            when (event) {
                BoostTransitionEvent.STARTED -> soundPlayer.playBoostStarted()
                BoostTransitionEvent.STOPPED -> soundPlayer.playBoostStopped()
                BoostTransitionEvent.NONE -> Unit
            }
        }
        engine.onEliminationEventListener = { playerEliminated ->
            soundPlayer.playElimination(playerEliminated)
            if (isSurfaceCreated) {
                requestRender()
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val handled = engine.onTouchEvent(event)
        return handled || super.onTouchEvent(event)
    }

    fun setSkinResolver(resolver: (String) -> SkinDefinition) {
        synchronized(renderLock) {
            skinResolver = resolver
        }
    }

    fun setOnMatchStatisticsUpdatedListener(listener: ((MatchStatistics) -> Unit)?) {
        engine.onMatchStatisticsUpdatedListener = listener
        listener?.invoke(engine.currentMatchStatistics())
    }

    fun updateVisualState(
        config: GameConfig,
        arenaTheme: ArenaThemeDefinition,
        playerSkin: SkinDefinition,
        sfxEnabled: Boolean = true,
    ) {
        soundPlayer.setSfxEnabled(sfxEnabled)
        val changed = synchronized(renderLock) {
            val diff = currentConfig != config ||
                currentArenaTheme?.id != arenaTheme.id ||
                currentPlayerSkin?.id != playerSkin.id
            val configChanged = currentConfig != config
            currentConfig = config
            currentArenaTheme = arenaTheme
            currentPlayerSkin = playerSkin
            if (configChanged) {
                engine.applyConfig(config)
            } else {
                engine.setSkinId(playerSkin.id)
            }
            diff
        }
        if (changed && isSurfaceCreated) {
            requestRender()
        }
    }

    fun setPaused(paused: Boolean) {
        synchronized(renderLock) {
            isSimulationPaused = paused
            engine.setPaused(paused)
            gameLoop?.setActive(isSurfaceCreated && !paused)
        }
        if (paused && isSurfaceCreated) {
            requestRender()
        }
    }

    fun setDeveloperGrowthFactor(growthFactor: Float) {
        engine.setDeveloperGrowthFactor(growthFactor)
        if (isSimulationPaused && isSurfaceCreated) {
            engine.readSnapshot { world, camera ->
                camera.setTargetZoomForGrowth(world.playerWorm.growthFactor, immediate = true)
            }
            requestRender()
        }
    }

    fun restartMatch() {
        engine.restart()
        setPaused(false)
        requestRender()
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        synchronized(renderLock) {
            isSurfaceCreated = true
        }
        onSurfaceReady()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        synchronized(renderLock) {
            engine.camera.setViewportSize(width, height)
            engine.readSnapshot { world, camera ->
                camera.snapToWorm(world.playerWorm)
            }
        }
        requestRender()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        onDestroySurface()
    }

    override fun onSurfaceReady() {
        requestRender()
        synchronized(renderLock) {
            if (gameLoop == null) {
                gameLoop = GameLoop(engine = engine, renderFrame = ::requestRender)
            }
            gameLoop?.start()
            gameLoop?.setActive(!isSimulationPaused)
        }
    }

    override fun onPauseSimulation() {
        setPaused(true)
    }

    override fun onResumeSimulation() {
        synchronized(renderLock) {
            if (!engine.isPaused) {
                isSimulationPaused = false
                gameLoop?.setActive(isSurfaceCreated)
            }
        }
    }

    override fun onDestroySurface() {
        val loopToStop: GameLoop?
        synchronized(renderLock) {
            isSurfaceCreated = false
            loopToStop = gameLoop
            gameLoop = null
        }
        loopToStop?.stopAndJoin()
    }

    fun releaseResources() {
        onDestroySurface()
        engine.onPickupsCollectedListener = null
        engine.onBoostTransitionListener = null
        engine.onEliminationEventListener = null
        engine.onMatchStatsChangedListener = null
        engine.onMatchStatisticsUpdatedListener = null
        soundPlayer.release()
        synchronized(renderLock) {
            holder.removeCallback(this)
        }
    }

    override fun requestRender() {
        synchronized(renderLock) {
            if (!isSurfaceCreated) return
            val arenaTheme = currentArenaTheme ?: return
            val playerSkin = currentPlayerSkin ?: return
            val surface = holder.surface
            if (surface == null || !surface.isValid) return

            val canvas = try {
                holder.lockCanvas()
            } catch (_: IllegalStateException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            } ?: return

            try {
                engine.readSnapshot { world, camera ->
                    renderer.render(
                        canvas = canvas,
                        world = world,
                        camera = camera,
                        config = currentConfig,
                        arenaTheme = arenaTheme,
                        playerSkin = playerSkin,
                        skinResolver = skinResolver,
                    )
                }
            } finally {
                try {
                    if (holder.surface.isValid && isSurfaceCreated) {
                        holder.unlockCanvasAndPost(canvas)
                    }
                } catch (_: IllegalStateException) {
                    // Surface torn down concurrently during navigation/lifecycle change.
                }
            }
        }
    }
}
