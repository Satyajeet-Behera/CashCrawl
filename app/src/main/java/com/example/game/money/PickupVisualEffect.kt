package com.example.game.money

/**
 * Pooled soft feedback animation triggered at a collectible's world location upon pickup.
 */
class PickupVisualEffect {
    var active: Boolean = false
        private set
    var worldX: Float = 0f
        private set
    var worldY: Float = 0f
        private set
    var cashValue: Long = 0L
        private set
    var label: String = ""
        private set
    var colorArgb: Int = 0xFFFFD54F.toInt()
        private set
    var progress: Float = 0f
        private set
    var baseRadius: Float = 24f
        private set

    fun trigger(
        x: Float,
        y: Float,
        value: Long,
        accentColorArgb: Int,
        radius: Float,
    ) {
        active = true
        worldX = x
        worldY = y
        cashValue = value
        label = "+$value"
        colorArgb = accentColorArgb
        progress = 0f
        baseRadius = radius
    }

    fun update(dtSeconds: Float) {
        if (!active || dtSeconds <= 0f) return
        progress += dtSeconds * 2.1f
        if (progress >= 1f) {
            active = false
        }
    }

    fun clear() {
        active = false
        progress = 0f
    }
}
