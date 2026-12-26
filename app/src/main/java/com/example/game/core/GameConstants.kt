package com.example.game.core

object GameConstants {
    const val WORLD_WIDTH = 8000f
    const val WORLD_HEIGHT = 8000f
    const val WORLD_CENTER_X = WORLD_WIDTH / 2f
    const val WORLD_CENTER_Y = WORLD_HEIGHT / 2f

    const val MAJOR_GRID_STEP = 400f
    const val BOUNDARY_STROKE_WORLD_WIDTH = 28f

    const val TARGET_FPS = 60
    const val FIXED_TIMESTEP_SECONDS = 1f / TARGET_FPS
    const val MAX_FRAME_DELTA_SECONDS = 0.05f

    // Player worm initial geometry, movement & boost physics
    const val MIN_WORM_SEGMENTS = 14
    const val INITIAL_WORM_SEGMENTS = 18
    const val MAX_WORM_SEGMENTS = 110
    const val MAX_SIMULATED_DEV_SEGMENTS = MAX_WORM_SEGMENTS
    const val INITIAL_WORM_WEIGHT = 100L
    const val MIN_WORM_WEIGHT_FOR_BOOST = 80L
    const val DEFAULT_HEAD_RADIUS = 26f
    const val DEFAULT_SEGMENT_RADIUS = 22f
    const val DEFAULT_SEGMENT_SPACING = 17f
    const val DEFAULT_WORM_SPEED = 320f
    const val BOOST_SPEED_MULTIPLIER = 1.60f
    const val BOOST_ACCEL_RATE = 10.5f
    const val BOOST_DECEL_RATE = 9.0f
    const val BOOST_MASS_CONSUMPTION_PER_SEC = 8.5f
    const val MAX_TURN_RATE_RAD_PER_SEC = 4.6f
    const val PATH_SAMPLE_STEP = 4f
    const val GROWTH_VALUE_FOR_FULL_SCALE = 2400f
    const val GROWTH_SMOOTH_RATE_PER_SEC = 5.5f
    const val GROWTH_MIN_RATE_PER_SEC = 20f

    // Spatial world partitioning, money spawning & combat pools
    const val WORLD_SPAWN_REGION_COLS = 8
    const val WORLD_SPAWN_REGION_ROWS = 8
    const val SPATIAL_CELL_SIZE = 250f
    const val DEFAULT_MONEY_POPULATION = 520
    const val MAX_MONEY_POOL_CAPACITY = 800
    const val MAX_COLLECTION_EFFECTS = 32
    const val MAX_ELIMINATION_EFFECTS = 16
    const val PICKUP_DEFAULT_MAX_RADIUS = 48f
    const val PICKUP_RESPAWN_DELAY_SECONDS = 1.6f
    const val PICKUP_REACTIVATION_CLEARANCE_PADDING = 18f
    const val BOUNDARY_COLLISION_INSET = BOUNDARY_STROKE_WORLD_WIDTH * 0.5f
    const val TEST_NPC_COUNT = 8
    const val MAX_ACTIVE_NPCS = 10
    const val LOOT_DROP_CONVERSION_RATIO = 0.55f
    const val MAX_LOOT_DROPS_PER_ELIMINATION = 18

    // Camera tracking & dynamic growth zoom
    const val CAMERA_TRACKING_SPEED = 7.5f
    const val CAMERA_LOOKAHEAD_DISTANCE = 135f
    const val CAMERA_ZOOM_SMOOTH_SPEED = 4.5f
    const val MIN_GAMEPLAY_ZOOM = 0.44f
    const val MAX_GAMEPLAY_ZOOM = 1.05f
    const val SMALL_WORM_ZOOM = 0.96f
    const val MEDIUM_WORM_ZOOM = 0.68f
    const val LARGE_WORM_ZOOM = 0.46f

    // Legacy bounds retained for compatibility
    const val MIN_PREVIEW_ZOOM = MIN_GAMEPLAY_ZOOM
    const val MAX_PREVIEW_ZOOM = MAX_GAMEPLAY_ZOOM
    const val DEFAULT_PREVIEW_ZOOM = SMALL_WORM_ZOOM

    const val PLAYER_OWNER_ID = 1L
}
