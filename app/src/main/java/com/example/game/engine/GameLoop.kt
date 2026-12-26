package com.example.game.engine

import android.os.SystemClock

/**
 * Dedicated background loop thread driving [GameEngine.update] and [renderFrame]
 * independently of the UI/Compose thread, while respecting pause and surface teardown.
 */
class GameLoop(
    private val engine: GameEngine,
    private val renderFrame: () -> Unit,
) {
    private val lifecycleLock = Any()
    private var workerThread: Thread? = null

    @Volatile
    private var running: Boolean = false

    @Volatile
    private var active: Boolean = false

    fun start() {
        synchronized(lifecycleLock) {
            if (running) {
                active = true
                (lifecycleLock as Object).notifyAll()
                return
            }
            running = true
            active = true
            workerThread = Thread(::runLoop, "CashCrawlGameLoop").apply {
                isDaemon = true
                start()
            }
        }
    }

    fun setActive(isActive: Boolean) {
        synchronized(lifecycleLock) {
            active = isActive
            (lifecycleLock as Object).notifyAll()
        }
    }

    fun stopAndJoin(timeoutMs: Long = 350L) {
        val threadToJoin: Thread?
        synchronized(lifecycleLock) {
            running = false
            active = false
            (lifecycleLock as Object).notifyAll()
            threadToJoin = workerThread
            workerThread = null
        }
        if (threadToJoin != null && threadToJoin !== Thread.currentThread()) {
            try {
                threadToJoin.join(timeoutMs)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
    }

    private fun runLoop() {
        var lastNanos = SystemClock.elapsedRealtimeNanos()
        val targetFrameNanos = 16_666_667L

        while (running) {
            synchronized(lifecycleLock) {
                while (running && !active) {
                    try {
                        (lifecycleLock as Object).wait()
                    } catch (_: InterruptedException) {
                        return
                    }
                    lastNanos = SystemClock.elapsedRealtimeNanos()
                }
            }
            if (!running) break

            val nowNanos = SystemClock.elapsedRealtimeNanos()
            val dtSeconds = (nowNanos - lastNanos) / 1_000_000_000f
            lastNanos = nowNanos

            if (!engine.isPaused) {
                engine.update(dtSeconds)
                renderFrame()
            }

            val elapsedNanos = SystemClock.elapsedRealtimeNanos() - nowNanos
            val sleepMs = (targetFrameNanos - elapsedNanos) / 1_000_000L
            if (sleepMs > 1L) {
                try {
                    Thread.sleep(sleepMs)
                } catch (_: InterruptedException) {
                    break
                }
            }
        }
    }
}
