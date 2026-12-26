package com.example.game.world

import com.example.game.core.GameConstants
import com.example.game.core.MoneySpawningConfig
import com.example.game.core.WormGrowthConfig

data class WorldConfig(
    val width: Float = GameConstants.WORLD_WIDTH,
    val height: Float = GameConstants.WORLD_HEIGHT,
    val majorGridStep: Float = GameConstants.MAJOR_GRID_STEP,
    val centerVaultRadius: Float = 620f,
    val moneySpawning: MoneySpawningConfig = MoneySpawningConfig(),
    val wormGrowth: WormGrowthConfig = WormGrowthConfig(),
)
