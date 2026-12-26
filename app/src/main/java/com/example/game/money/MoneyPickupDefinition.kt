package com.example.game.money

/**
 * Five original Cash Crawl collectible denominations arranged from common coins to rare gold bars.
 */
enum class MoneyPickupType {
    GOLD_COIN,
    BANKNOTE_BUNDLE,
    CASH_STACK,
    MONEY_BAG,
    GOLD_BAR,
}

/**
 * Immutable balancing and presentation configuration for a collectible denomination.
 */
data class MoneyPickupDefinition(
    val type: MoneyPickupType,
    val id: String,
    val displayName: String,
    val cashValue: Long,
    val growthValue: Float,
    val spawnWeight: Float,
    val visualRadius: Float,
    val collectionRadius: Float,
    val primaryColorArgb: Int,
    val secondaryColorArgb: Int,
    val accentColorArgb: Int,
    val badgeText: String,
)

/**
 * Centralized Phase 3 collectible catalog and rarity probabilities:
 * - Single gold coin: 55% (value 1, growth 1)
 * - Small banknote bundle: 25% (value 5, growth 5)
 * - Cash stack: 12% (value 15, growth 15)
 * - Money bag: 6% (value 40, growth 40)
 * - Gold bar: 2% (value 100, growth 100)
 */
object MoneyPickupCatalog {
    val GOLD_COIN = MoneyPickupDefinition(
        type = MoneyPickupType.GOLD_COIN,
        id = "gold_coin",
        displayName = "Gold Coin",
        cashValue = 1L,
        growthValue = 1f,
        spawnWeight = 0.55f,
        visualRadius = 15f,
        collectionRadius = 30f,
        primaryColorArgb = 0xFFFFCA28.toInt(),
        secondaryColorArgb = 0xFFD48806.toInt(),
        accentColorArgb = 0xFFFFF3B0.toInt(),
        badgeText = "$1",
    )

    val BANKNOTE_BUNDLE = MoneyPickupDefinition(
        type = MoneyPickupType.BANKNOTE_BUNDLE,
        id = "banknote_bundle",
        displayName = "Banknote Bundle",
        cashValue = 5L,
        growthValue = 5f,
        spawnWeight = 0.25f,
        visualRadius = 19f,
        collectionRadius = 34f,
        primaryColorArgb = 0xFF28D17C.toInt(),
        secondaryColorArgb = 0xFF12804A.toInt(),
        accentColorArgb = 0xFFFFE066.toInt(),
        badgeText = "$5",
    )

    val CASH_STACK = MoneyPickupDefinition(
        type = MoneyPickupType.CASH_STACK,
        id = "cash_stack",
        displayName = "Cash Stack",
        cashValue = 15L,
        growthValue = 15f,
        spawnWeight = 0.12f,
        visualRadius = 24f,
        collectionRadius = 38f,
        primaryColorArgb = 0xFF1AE682.toInt(),
        secondaryColorArgb = 0xFF0E683B.toInt(),
        accentColorArgb = 0xFFFFD644.toInt(),
        badgeText = "$15",
    )

    val MONEY_BAG = MoneyPickupDefinition(
        type = MoneyPickupType.MONEY_BAG,
        id = "money_bag",
        displayName = "Money Bag",
        cashValue = 40L,
        growthValue = 40f,
        spawnWeight = 0.06f,
        visualRadius = 28f,
        collectionRadius = 42f,
        primaryColorArgb = 0xFFF5D89A.toInt(),
        secondaryColorArgb = 0xFFB88838.toInt(),
        accentColorArgb = 0xFF20DF7F.toInt(),
        badgeText = "$40",
    )

    val GOLD_BAR = MoneyPickupDefinition(
        type = MoneyPickupType.GOLD_BAR,
        id = "gold_bar",
        displayName = "Gold Bar",
        cashValue = 100L,
        growthValue = 100f,
        spawnWeight = 0.02f,
        visualRadius = 31f,
        collectionRadius = 46f,
        primaryColorArgb = 0xFFFFD740.toInt(),
        secondaryColorArgb = 0xFFC67E00.toInt(),
        accentColorArgb = 0xFFFFF8D6.toInt(),
        badgeText = "$100",
    )

    val DEFAULT_DEFINITIONS: List<MoneyPickupDefinition> = listOf(
        GOLD_COIN,
        BANKNOTE_BUNDLE,
        CASH_STACK,
        MONEY_BAG,
        GOLD_BAR,
    )

    fun definitionFor(type: MoneyPickupType): MoneyPickupDefinition = when (type) {
        MoneyPickupType.GOLD_COIN -> GOLD_COIN
        MoneyPickupType.BANKNOTE_BUNDLE -> BANKNOTE_BUNDLE
        MoneyPickupType.CASH_STACK -> CASH_STACK
        MoneyPickupType.MONEY_BAG -> MONEY_BAG
        MoneyPickupType.GOLD_BAR -> GOLD_BAR
    }
}
