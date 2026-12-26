package com.example.input

import android.view.MotionEvent
import kotlin.math.hypot

/**
 * Immutable snapshot of multitouch steering & two-finger boost intent passed between
 * the Android touch layer and the fixed-timestep game simulation without GC allocations.
 */
data class InputSnapshot(
    val hasSteeringTarget: Boolean = false,
    val steeringScreenX: Float = 0f,
    val steeringScreenY: Float = 0f,
    val isBoostRequested: Boolean = false,
    val activePointerCount: Int = 0,
)

/**
 * Pointer-ID-safe multitouch state machine supporting arbitrary finger press/release orders.
 * - First active finger becomes the steering pointer.
 * - Two or more simultaneous active fingers activate boost while keeping the first finger steering.
 * - If the steering finger lifts while another finger remains, steering clears smoothly so the worm
 *   preserves its last valid heading and disables boost (since < 2 fingers remain).
 * - If the remaining finger subsequently drags deliberately or touches down again, steering resumes.
 */
class MultiTouchState {

    private val lock = Any()
    private val pointerIds = IntArray(MAX_POINTERS) { INVALID_POINTER_ID }
    private val pointerXs = FloatArray(MAX_POINTERS)
    private val pointerYs = FloatArray(MAX_POINTERS)
    private var activeCount: Int = 0

    private var steeringPointerId: Int = INVALID_POINTER_ID
    private var pendingHoldPointerId: Int = INVALID_POINTER_ID
    private var pendingHoldOriginX: Float = 0f
    private var pendingHoldOriginY: Float = 0f

    private var hasSteeringTarget: Boolean = false
    private var steeringScreenX: Float = 0f
    private var steeringScreenY: Float = 0f
    private var pendingSync: Boolean = false

    fun handleMotionEvent(event: MotionEvent): Boolean {
        return synchronized(lock) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    clearLocked()
                    val idx = event.actionIndex
                    onPointerDownLocked(event.getPointerId(idx), event.getX(idx), event.getY(idx))
                    pendingSync = true
                    true
                }

                MotionEvent.ACTION_POINTER_DOWN -> {
                    val idx = event.actionIndex
                    onPointerDownLocked(event.getPointerId(idx), event.getX(idx), event.getY(idx))
                    pendingSync = true
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    for (i in 0 until event.pointerCount) {
                        onPointerMoveLocked(event.getPointerId(i), event.getX(i), event.getY(i))
                    }
                    pendingSync = true
                    true
                }

                MotionEvent.ACTION_POINTER_UP -> {
                    val idx = event.actionIndex
                    onPointerUpLocked(event.getPointerId(idx))
                    pendingSync = true
                    true
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    clearLocked()
                    pendingSync = true
                    true
                }

                else -> false
            }
        }
    }

    fun onPointerDown(pointerId: Int, x: Float, y: Float) {
        synchronized(lock) {
            onPointerDownLocked(pointerId, x, y)
            pendingSync = true
        }
    }

    fun onPointerMove(pointerId: Int, x: Float, y: Float) {
        synchronized(lock) {
            onPointerMoveLocked(pointerId, x, y)
            pendingSync = true
        }
    }

    fun onPointerUp(pointerId: Int) {
        synchronized(lock) {
            onPointerUpLocked(pointerId)
            pendingSync = true
        }
    }

    fun clearAll() {
        synchronized(lock) {
            clearLocked()
            pendingSync = true
        }
    }

    fun consumeTouchActivityNeeded(): Boolean = synchronized(lock) {
        val needed = activeCount > 0 || pendingSync
        if (activeCount == 0) {
            pendingSync = false
        }
        needed
    }

    fun currentSnapshot(): InputSnapshot = synchronized(lock) {
        InputSnapshot(
            hasSteeringTarget = hasSteeringTarget,
            steeringScreenX = steeringScreenX,
            steeringScreenY = steeringScreenY,
            isBoostRequested = activeCount >= 2,
            activePointerCount = activeCount,
        )
    }

    private fun onPointerDownLocked(pointerId: Int, x: Float, y: Float) {
        val existingIdx = findPointerIndexLocked(pointerId)
        if (existingIdx >= 0) {
            pointerXs[existingIdx] = x
            pointerYs[existingIdx] = y
        } else if (activeCount < MAX_POINTERS) {
            pointerIds[activeCount] = pointerId
            pointerXs[activeCount] = x
            pointerYs[activeCount] = y
            activeCount++
        }

        if (steeringPointerId == INVALID_POINTER_ID) {
            steeringPointerId = pointerId
            pendingHoldPointerId = INVALID_POINTER_ID
            hasSteeringTarget = true
            steeringScreenX = x
            steeringScreenY = y
        }
    }

    private fun onPointerMoveLocked(pointerId: Int, x: Float, y: Float) {
        val idx = findPointerIndexLocked(pointerId)
        if (idx < 0) return
        pointerXs[idx] = x
        pointerYs[idx] = y

        if (pointerId == steeringPointerId) {
            hasSteeringTarget = true
            steeringScreenX = x
            steeringScreenY = y
        } else if (steeringPointerId == INVALID_POINTER_ID && pointerId == pendingHoldPointerId) {
            // Re-acquire steering only if the remaining finger drags intentionally past slop
            if (hypot(x - pendingHoldOriginX, y - pendingHoldOriginY) >= REACQUIRE_DRAG_SLOP_PX) {
                steeringPointerId = pointerId
                pendingHoldPointerId = INVALID_POINTER_ID
                hasSteeringTarget = true
                steeringScreenX = x
                steeringScreenY = y
            }
        }
    }

    private fun onPointerUpLocked(pointerId: Int) {
        val idx = findPointerIndexLocked(pointerId)
        if (idx >= 0) {
            val lastIdx = activeCount - 1
            if (idx != lastIdx) {
                pointerIds[idx] = pointerIds[lastIdx]
                pointerXs[idx] = pointerXs[lastIdx]
                pointerYs[idx] = pointerYs[lastIdx]
            }
            pointerIds[lastIdx] = INVALID_POINTER_ID
            activeCount--
        }

        if (activeCount <= 0) {
            clearLocked()
            return
        }

        if (pointerId == steeringPointerId) {
            // Release steering cleanly so worm preserves its last valid heading;
            // remaining finger becomes hold candidate until intentionally dragged or re-touched.
            steeringPointerId = INVALID_POINTER_ID
            hasSteeringTarget = false
            pendingHoldPointerId = pointerIds[0]
            pendingHoldOriginX = pointerXs[0]
            pendingHoldOriginY = pointerYs[0]
        } else if (pointerId == pendingHoldPointerId) {
            pendingHoldPointerId = pointerIds[0]
            pendingHoldOriginX = pointerXs[0]
            pendingHoldOriginY = pointerYs[0]
        }
    }

    private fun clearLocked() {
        for (i in 0 until activeCount) {
            pointerIds[i] = INVALID_POINTER_ID
        }
        activeCount = 0
        steeringPointerId = INVALID_POINTER_ID
        pendingHoldPointerId = INVALID_POINTER_ID
        hasSteeringTarget = false
    }

    private fun findPointerIndexLocked(pointerId: Int): Int {
        for (i in 0 until activeCount) {
            if (pointerIds[i] == pointerId) return i
        }
        return -1
    }

    companion object {
        private const val MAX_POINTERS = 10
        private const val INVALID_POINTER_ID = -1
        private const val REACQUIRE_DRAG_SLOP_PX = 24f
    }
}
