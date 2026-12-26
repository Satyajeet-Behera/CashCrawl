package com.example.customization

import androidx.compose.ui.graphics.Color

enum class SkinCategory(val displayName: String) {
    STARTER("Starter"),
    GOLD_VAULT("Gold Vault"),
    PREMIUM_ELITE("Premium Elite"),
}

enum class SkinUnlockMethod {
    FREE_STARTER,
    GOLD_COINS,
    REAL_MONEY_IAP,
}

enum class SkinPattern {
    CLASSIC_BANDS,
    SKY_RIBBON,
    GOLD_SPOTS,
    MINT_CHEVRON,
    ROYAL_CROWN,
    COSMIC_NEON,
}

/**
 * Purely cosmetic worm customization descriptor.
 * Skins never grant speed, magnet, weight, or collision advantages.
 */
data class SkinDefinition(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: SkinCategory,
    val unlockMethod: SkinUnlockMethod,
    val coinCost: Int = 0,
    val premiumPriceLabel: String? = null,
    val primaryColor: Color,
    val secondaryColor: Color,
    val bellyColor: Color,
    val accentColor: Color,
    val pattern: SkinPattern,
    val hasCrownAccessory: Boolean = false,
)
