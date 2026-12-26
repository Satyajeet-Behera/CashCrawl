package com.example.customization

import androidx.compose.ui.graphics.Color
import com.example.data.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class WardrobeCatalogSummary(
    val totalPlannedSkins: Int = 100,
    val plannedCoinSkins: Int = 50,
    val plannedPremiumSkins: Int = 50,
    val phase1PreviewSkins: Int = 6,
)

data class SkinCatalogItem(
    val skin: SkinDefinition,
    val isUnlocked: Boolean,
    val isEquipped: Boolean,
)

/**
 * Manages the Cash Crawl worm skin catalog and equips/unlocks skins via SettingsRepository.
 * Phase 1 provides 6 distinct original designs while establishing the 100-skin catalog structure
 * (50 coin-unlockable + 50 premium cosmetic skins).
 */
class SkinManager(
    private val settingsRepository: SettingsRepository,
) {
    val catalogSummary = WardrobeCatalogSummary()

    val previewSkins: List<SkinDefinition> = listOf(
        SkinDefinition(
            id = "emerald_dash",
            name = "Emerald Dash",
            subtitle = "Crisp mint scales with sunny gold stripes",
            category = SkinCategory.STARTER,
            unlockMethod = SkinUnlockMethod.FREE_STARTER,
            primaryColor = Color(0xFF10B981),
            secondaryColor = Color(0xFF059669),
            bellyColor = Color(0xFFA7F3D0),
            accentColor = Color(0xFFF5B700),
            pattern = SkinPattern.CLASSIC_BANDS,
        ),
        SkinDefinition(
            id = "sky_glide",
            name = "Sky Glider",
            subtitle = "Breezy cyan ribbon with cloud-white highlights",
            category = SkinCategory.STARTER,
            unlockMethod = SkinUnlockMethod.FREE_STARTER,
            primaryColor = Color(0xFF38BDF8),
            secondaryColor = Color(0xFF0284C7),
            bellyColor = Color(0xFFE0F2FE),
            accentColor = Color(0xFFFDE047),
            pattern = SkinPattern.SKY_RIBBON,
        ),
        SkinDefinition(
            id = "bullion_buddy",
            name = "Bullion Buddy",
            subtitle = "24K shimmering spots minted for vault runners",
            category = SkinCategory.GOLD_VAULT,
            unlockMethod = SkinUnlockMethod.GOLD_COINS,
            coinCost = 150,
            primaryColor = Color(0xFFF5B700),
            secondaryColor = Color(0xFFD97706),
            bellyColor = Color(0xFFFEF3C7),
            accentColor = Color(0xFF10B981),
            pattern = SkinPattern.GOLD_SPOTS,
        ),
        SkinDefinition(
            id = "mint_banknote",
            name = "Mint Note",
            subtitle = "Banknote green chevrons with crisp treasury trim",
            category = SkinCategory.GOLD_VAULT,
            unlockMethod = SkinUnlockMethod.GOLD_COINS,
            coinCost = 350,
            primaryColor = Color(0xFF22C55E),
            secondaryColor = Color(0xFF14532D),
            bellyColor = Color(0xFFDCFCE7),
            accentColor = Color(0xFFFACC15),
            pattern = SkinPattern.MINT_CHEVRON,
        ),
        SkinDefinition(
            id = "royal_sovereign",
            name = "Vault Sovereign",
            subtitle = "Crowned navy velvet with regal gold plating",
            category = SkinCategory.PREMIUM_ELITE,
            unlockMethod = SkinUnlockMethod.REAL_MONEY_IAP,
            premiumPriceLabel = "$1.99",
            primaryColor = Color(0xFF3B82F6),
            secondaryColor = Color(0xFF1E3A8A),
            bellyColor = Color(0xFFDBEAFE),
            accentColor = Color(0xFFFFD84D),
            pattern = SkinPattern.ROYAL_CROWN,
            hasCrownAccessory = true,
        ),
        SkinDefinition(
            id = "neon_jackpot",
            name = "Jackpot Pulse",
            subtitle = "Electric berry-coral glow with arcade wave rings",
            category = SkinCategory.PREMIUM_ELITE,
            unlockMethod = SkinUnlockMethod.REAL_MONEY_IAP,
            premiumPriceLabel = "$2.99",
            primaryColor = Color(0xFFA855F7),
            secondaryColor = Color(0xFFFF5C77),
            bellyColor = Color(0xFFFCE7F3),
            accentColor = Color(0xFF38BDF8),
            pattern = SkinPattern.COSMIC_NEON,
        ),
    )

    val catalogItemsFlow: Flow<List<SkinCatalogItem>> =
        settingsRepository.preferencesFlow.map { prefs ->
            previewSkins.map { skin ->
                val unlocked = skin.unlockMethod == SkinUnlockMethod.FREE_STARTER ||
                    skin.id in prefs.unlockedSkinIds
                SkinCatalogItem(
                    skin = skin,
                    isUnlocked = unlocked,
                    isEquipped = prefs.selectedSkinId == skin.id,
                )
            }
        }

    private val npcExclusiveSkins: List<SkinDefinition> = listOf(
        SkinDefinition(
            id = "npc_crimson_coral",
            name = "Crimson Coral",
            subtitle = "NPC Rival Palette",
            category = SkinCategory.STARTER,
            unlockMethod = SkinUnlockMethod.FREE_STARTER,
            primaryColor = Color(0xFFEF4444),
            secondaryColor = Color(0xFF991B1B),
            bellyColor = Color(0xFFFEE2E2),
            accentColor = Color(0xFFFDE047),
            pattern = SkinPattern.CLASSIC_BANDS,
        ),
        SkinDefinition(
            id = "npc_amber_tangerine",
            name = "Amber Comet",
            subtitle = "NPC Rival Palette",
            category = SkinCategory.STARTER,
            unlockMethod = SkinUnlockMethod.FREE_STARTER,
            primaryColor = Color(0xFFF97316),
            secondaryColor = Color(0xFF9A3412),
            bellyColor = Color(0xFFFFEDD5),
            accentColor = Color(0xFFFEF08A),
            pattern = SkinPattern.GOLD_SPOTS,
        ),
        SkinDefinition(
            id = "npc_indigo_volt",
            name = "Indigo Volt",
            subtitle = "NPC Rival Palette",
            category = SkinCategory.STARTER,
            unlockMethod = SkinUnlockMethod.FREE_STARTER,
            primaryColor = Color(0xFF6366F1),
            secondaryColor = Color(0xFF312E81),
            bellyColor = Color(0xFFE0E7FF),
            accentColor = Color(0xFF38BDF8),
            pattern = SkinPattern.MINT_CHEVRON,
        ),
        SkinDefinition(
            id = "npc_magenta_bloom",
            name = "Magenta Bloom",
            subtitle = "NPC Rival Palette",
            category = SkinCategory.STARTER,
            unlockMethod = SkinUnlockMethod.FREE_STARTER,
            primaryColor = Color(0xFFEC4899),
            secondaryColor = Color(0xFF831843),
            bellyColor = Color(0xFFFCE7F3),
            accentColor = Color(0xFF5EEAD4),
            pattern = SkinPattern.COSMIC_NEON,
        ),
    )

    fun getSkinById(id: String): SkinDefinition =
        previewSkins.firstOrNull { it.id == id }
            ?: npcExclusiveSkins.firstOrNull { it.id == id }
            ?: previewSkins.first()

    suspend fun equipSkin(skinId: String) {
        settingsRepository.setSelectedSkinId(skinId)
    }

    suspend fun unlockCoinSkin(skin: SkinDefinition): Boolean {
        if (skin.unlockMethod != SkinUnlockMethod.GOLD_COINS) return false
        return settingsRepository.unlockSkinWithCoins(skin.id, skin.coinCost)
    }
}
