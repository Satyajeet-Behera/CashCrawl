package com.example.customization

import com.example.data.PlayerPreferences
import com.example.data.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class ArenaThemeCatalogItem(
    val theme: ArenaThemeDefinition,
    val isSelected: Boolean,
)

/**
 * Manages the 8 Phase 2 arena background themes.
 * All 8 themes are freely available without coins or in-app purchases,
 * while preserving clean contrast for worms, eyes, and upcoming money pickups.
 */
class ArenaThemeManager(
    private val settingsRepository: SettingsRepository,
) {
    val themes: List<ArenaThemeDefinition> = listOf(
        ArenaThemeDefinition(
            id = PlayerPreferences.DEFAULT_ARENA_THEME_ID,
            name = "Sky Blue",
            subtitle = "Crisp sky-blue arena floor with soft cloud-azure grid & rings",
            backgroundTopArgb = 0xFF4F97D8.toInt(),
            backgroundBottomArgb = 0xFF3677B8.toInt(),
            voidColorArgb = 0xFF1A4373.toInt(),
            gridMajorColorArgb = 0xFF70B4EC.toInt(),
            gridSubColorArgb = 0xFF5EA3E0.toInt(),
            gridOpacity = 0.78f,
            accentRingPrimaryArgb = 0xFFCDE9FF.toInt(),
            accentRingSecondaryArgb = 0xFFFFD84D.toInt(),
            decorativeColorArgb = 0xFF10B981.toInt(),
            boundaryColorArgb = 0xFFFF4D6D.toInt(),
            boundaryTrimColorArgb = 0xFFFFD84D.toInt(),
        ),
        ArenaThemeDefinition(
            id = "emerald_green",
            name = "Emerald Green",
            subtitle = "Rich treasury jade floor with glowing mint geometry",
            backgroundTopArgb = 0xFF082D24.toInt(),
            backgroundBottomArgb = 0xFF041A15.toInt(),
            voidColorArgb = 0xFF020F0C.toInt(),
            gridMajorColorArgb = 0xFF145343.toInt(),
            gridSubColorArgb = 0xFF0D382D.toInt(),
            gridOpacity = 0.88f,
            accentRingPrimaryArgb = 0xFF34D399.toInt(),
            accentRingSecondaryArgb = 0xFFFACC15.toInt(),
            decorativeColorArgb = 0xFFF5B700.toInt(),
            boundaryColorArgb = 0xFFFF6B6B.toInt(),
            boundaryTrimColorArgb = 0xFFFDE047.toInt(),
        ),
        ArenaThemeDefinition(
            id = "midnight_black",
            name = "Midnight Black",
            subtitle = "Stealth obsidian floor with cool steel-blue grid",
            backgroundTopArgb = 0xFF111620.toInt(),
            backgroundBottomArgb = 0xFF07090E.toInt(),
            voidColorArgb = 0xFF030407.toInt(),
            gridMajorColorArgb = 0xFF253042.toInt(),
            gridSubColorArgb = 0xFF171E2B.toInt(),
            gridOpacity = 0.85f,
            accentRingPrimaryArgb = 0xFF38BDF8.toInt(),
            accentRingSecondaryArgb = 0xFFF5B700.toInt(),
            decorativeColorArgb = 0xFF94A3B8.toInt(),
            boundaryColorArgb = 0xFFFF5C77.toInt(),
            boundaryTrimColorArgb = 0xFF38BDF8.toInt(),
        ),
        ArenaThemeDefinition(
            id = "royal_purple",
            name = "Royal Purple",
            subtitle = "Deep velvet amethyst floor with sovereign gold trim",
            backgroundTopArgb = 0xFF1F123D.toInt(),
            backgroundBottomArgb = 0xFF100824.toInt(),
            voidColorArgb = 0xFF080414.toInt(),
            gridMajorColorArgb = 0xFF3B246B.toInt(),
            gridSubColorArgb = 0xFF261647.toInt(),
            gridOpacity = 0.88f,
            accentRingPrimaryArgb = 0xFFC084FC.toInt(),
            accentRingSecondaryArgb = 0xFFF5B700.toInt(),
            decorativeColorArgb = 0xFF38BDF8.toInt(),
            boundaryColorArgb = 0xFFFF5C77.toInt(),
            boundaryTrimColorArgb = 0xFFFFD84D.toInt(),
        ),
        ArenaThemeDefinition(
            id = "crimson_red",
            name = "Crimson Red",
            subtitle = "Deep ruby vault floor with warm amber accents",
            backgroundTopArgb = 0xFF2E0D17.toInt(),
            backgroundBottomArgb = 0xFF17050B.toInt(),
            voidColorArgb = 0xFF0B0205.toInt(),
            gridMajorColorArgb = 0xFF571E2F.toInt(),
            gridSubColorArgb = 0xFF3A121F.toInt(),
            gridOpacity = 0.84f,
            accentRingPrimaryArgb = 0xFFFB7185.toInt(),
            accentRingSecondaryArgb = 0xFFFBBF24.toInt(),
            decorativeColorArgb = 0xFFF5B700.toInt(),
            boundaryColorArgb = 0xFFFFA94D.toInt(),
            boundaryTrimColorArgb = 0xFFFFE066.toInt(),
        ),
        ArenaThemeDefinition(
            id = "rose_pink",
            name = "Rose Pink",
            subtitle = "Dusk orchid plum floor with sky-blue highlights",
            backgroundTopArgb = 0xFF2E122C.toInt(),
            backgroundBottomArgb = 0xFF180817.toInt(),
            voidColorArgb = 0xFF0C040C.toInt(),
            gridMajorColorArgb = 0xFF592555.toInt(),
            gridSubColorArgb = 0xFF3A1738.toInt(),
            gridOpacity = 0.82f,
            accentRingPrimaryArgb = 0xFFF472B6.toInt(),
            accentRingSecondaryArgb = 0xFF7DD3FC.toInt(),
            decorativeColorArgb = 0xFFFDE047.toInt(),
            boundaryColorArgb = 0xFFFF5C77.toInt(),
            boundaryTrimColorArgb = 0xFFF9A8D4.toInt(),
        ),
        ArenaThemeDefinition(
            id = "electric_teal",
            name = "Electric Teal",
            subtitle = "Abyssal cyan lagoon floor with crisp aqua lines",
            backgroundTopArgb = 0xFF072B36.toInt(),
            backgroundBottomArgb = 0xFF04171E.toInt(),
            voidColorArgb = 0xFF020B0F.toInt(),
            gridMajorColorArgb = 0xFF115263.toInt(),
            gridSubColorArgb = 0xFF0B3744.toInt(),
            gridOpacity = 0.90f,
            accentRingPrimaryArgb = 0xFF22D3EE.toInt(),
            accentRingSecondaryArgb = 0xFF34D399.toInt(),
            decorativeColorArgb = 0xFFF5B700.toInt(),
            boundaryColorArgb = 0xFFFF5C77.toInt(),
            boundaryTrimColorArgb = 0xFF67E8F9.toInt(),
        ),
        ArenaThemeDefinition(
            id = "golden_dusk",
            name = "Golden Dusk",
            subtitle = "Warm bronze bullion floor with emerald & gold rings",
            backgroundTopArgb = 0xFF291B0C.toInt(),
            backgroundBottomArgb = 0xFF140D05.toInt(),
            voidColorArgb = 0xFF0A0602.toInt(),
            gridMajorColorArgb = 0xFF54391A.toInt(),
            gridSubColorArgb = 0xFF362410.toInt(),
            gridOpacity = 0.86f,
            accentRingPrimaryArgb = 0xFFF5B700.toInt(),
            accentRingSecondaryArgb = 0xFF10B981.toInt(),
            decorativeColorArgb = 0xFFFFD84D.toInt(),
            boundaryColorArgb = 0xFFFF6B6B.toInt(),
            boundaryTrimColorArgb = 0xFFFFD84D.toInt(),
        ),
    )

    val catalogItemsFlow: Flow<List<ArenaThemeCatalogItem>> =
        settingsRepository.preferencesFlow.map { prefs ->
            themes.map { theme ->
                ArenaThemeCatalogItem(
                    theme = theme,
                    isSelected = theme.id == prefs.selectedArenaThemeId,
                )
            }
        }

    fun getThemeById(id: String): ArenaThemeDefinition =
        themes.firstOrNull { it.id == id } ?: themes.first()

    suspend fun selectTheme(themeId: String) {
        val resolved = getThemeById(themeId)
        settingsRepository.setSelectedArenaThemeId(resolved.id)
    }
}
