package com.example.game.engine

/**
 * Lifecycle contract separating the Android SurfaceView / Compose lifecycle from the game engine.
 * Phase 1 uses on-demand static rendering; Phase 2 will attach a fixed-timestep GameLoop here.
 */
interface GameLifecycleController {
    fun onSurfaceReady()
    fun onPauseSimulation()
    fun onResumeSimulation()
    fun onDestroySurface()
    fun requestRender()
}
