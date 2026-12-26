package com.example.customization

/**
 * Purely visual arena background theme definition using ARGB color ints
 * so both Android Canvas (GameRenderer) and Jetpack Compose (Wardrobe preview)
 * can consume it with zero per-frame allocations.
 */
data class ArenaThemeDefinition(
    val id: String,
    val name: String,
    val subtitle: String,
    val backgroundTopArgb: Int,
    val backgroundBottomArgb: Int,
    val voidColorArgb: Int,
    val gridMajorColorArgb: Int,
    val gridSubColorArgb: Int,
    val gridOpacity: Float,
    val accentRingPrimaryArgb: Int,
    val accentRingSecondaryArgb: Int,
    val decorativeColorArgb: Int,
    val boundaryColorArgb: Int,
    val boundaryTrimColorArgb: Int,
)
