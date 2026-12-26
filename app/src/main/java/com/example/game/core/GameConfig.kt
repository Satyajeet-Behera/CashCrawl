package com.example.game.core

import com.example.data.GraphicsQuality
import com.example.data.PlayerPreferences
import com.example.game.ai.NPCDifficulty
import com.example.game.money.MoneyPickupCatalog
import com.example.game.money.MoneyPickupDefinition

data class MoneySpawningConfig(
    val targetPickupCount: Int = GameConstants.DEFAULT_MONEY_POPULATION,
    val minSeparationBetweenPickups: Float = 72f,
    val boundaryPadding: Float = 68f,
    val wormHeadSafeClearance: Float = 96f,
    val respawnDelaySeconds: Float = GameConstants.PICKUP_RESPAWN_DELAY_SECONDS,
    val definitions: List<MoneyPickupDefinition> = MoneyPickupCatalog.DEFAULT_DEFINITIONS,
) {
    fun effectiveTargetCount(quality: GraphicsQuality): Int = when (quality) {
        GraphicsQuality.LOW -> (targetPickupCount * 0.75f).toInt().coerceAtLeast(160)
        GraphicsQuality.MEDIUM -> targetPickupCount
        GraphicsQuality.HIGH -> (targetPickupCount * 1.18f).toInt().coerceAtMost(GameConstants.MAX_MONEY_POOL_CAPACITY)
    }
}

data class WormGrowthConfig(
    val initialWeight: Long = GameConstants.INITIAL_WORM_WEIGHT,
    val minWeightForBoost: Long = GameConstants.MIN_WORM_WEIGHT_FOR_BOOST,
    val minSegments: Int = GameConstants.MIN_WORM_SEGMENTS,
    val initialSegments: Int = GameConstants.INITIAL_WORM_SEGMENTS,
    val maxSegments: Int = GameConstants.MAX_WORM_SEGMENTS,
    val growthValueForFullScale: Float = GameConstants.GROWTH_VALUE_FOR_FULL_SCALE,
    val growthSmoothRatePerSec: Float = GameConstants.GROWTH_SMOOTH_RATE_PER_SEC,
    val growthMinRatePerSec: Float = GameConstants.GROWTH_MIN_RATE_PER_SEC,
    val minZoom: Float = GameConstants.MIN_GAMEPLAY_ZOOM,
    val maxZoom: Float = GameConstants.MAX_GAMEPLAY_ZOOM,
)

data class BoostConfig(
    val baseSpeed: Float = GameConstants.DEFAULT_WORM_SPEED,
    val boostSpeedMultiplier: Float = GameConstants.BOOST_SPEED_MULTIPLIER,
    val accelerationRate: Float = GameConstants.BOOST_ACCEL_RATE,
    val decelerationRate: Float = GameConstants.BOOST_DECEL_RATE,
    val massConsumptionPerSecond: Float = GameConstants.BOOST_MASS_CONSUMPTION_PER_SEC,
    val minBoostWeight: Long = GameConstants.MIN_WORM_WEIGHT_FOR_BOOST,
)

data class CombatConfig(
    val activeNpcCount: Int = GameConstants.TEST_NPC_COUNT,
    val maxActiveNpcCount: Int = GameConstants.MAX_ACTIVE_NPCS,
    val npcDifficulty: NPCDifficulty = NPCDifficulty.NORMAL,
    val npcBoostEnabled: Boolean = true,
    val npcAutoRespawn: Boolean = true,
    val lootConversionRatio: Float = GameConstants.LOOT_DROP_CONVERSION_RATIO,
    val maxLootDropsPerElimination: Int = GameConstants.MAX_LOOT_DROPS_PER_ELIMINATION,
    val bodyHitRadiusFactor: Float = 0.88f,
    val headToHeadHitRadiusFactor: Float = 0.90f,
)

data class GameConfig(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val selectedSkinId: String = PlayerPreferences.DEFAULT_SKIN_ID,
    val selectedArenaThemeId: String = PlayerPreferences.DEFAULT_ARENA_THEME_ID,
    val showGrid: Boolean = true,
    val moneySpawning: MoneySpawningConfig = MoneySpawningConfig(),
    val wormGrowth: WormGrowthConfig = WormGrowthConfig(),
    val boostConfig: BoostConfig = BoostConfig(),
    val combatConfig: CombatConfig = CombatConfig(),
) {
    val drawSubGrid: Boolean
        get() = graphicsQuality != GraphicsQuality.LOW

    val drawGlowAccents: Boolean
        get() = graphicsQuality == GraphicsQuality.HIGH
}
