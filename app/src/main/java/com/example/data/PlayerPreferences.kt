package com.example.data

enum class GraphicsQuality(val label: String, val gridSubdivisions: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 4);

    companion object {
        fun fromStored(value: String?): GraphicsQuality =
            entries.firstOrNull { it.name == value } ?: MEDIUM
    }
}

data class PlayerPreferences(
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val selectedSkinId: String = DEFAULT_SKIN_ID,
    val selectedArenaThemeId: String = DEFAULT_ARENA_THEME_ID,
    val unlockedSkinIds: Set<String> = DEFAULT_UNLOCKED_SKINS,
    val goldCoins: Int = DEFAULT_GOLD_COINS,
    val playerName: String = DEFAULT_PLAYER_NAME,
    val controlsTutorialDismissed: Boolean = false,
) {
    companion object {
        const val DEFAULT_SKIN_ID = "emerald_dash"
        const val DEFAULT_ARENA_THEME_ID = "sky_blue"
        const val LEGACY_DEFAULT_ARENA_THEME_ID = "deep_ocean_blue"
        const val DEFAULT_GOLD_COINS = 250
        const val DEFAULT_PLAYER_NAME = "Vault Rookie"
        val DEFAULT_UNLOCKED_SKINS = setOf("emerald_dash", "sky_glide")
    }
}
