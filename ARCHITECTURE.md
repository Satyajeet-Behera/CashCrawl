# CASH CRAWL — Architecture & Gameplay Systems

## 1. Application Architecture

CASH CRAWL follows a modular **MVVM + Repository** architecture with manual constructor injection via `AppContainer` (`CashCrawlApplication`), keeping startup fast and memory overhead minimal for older 3 GB RAM Android 8.1 devices.

```
app/src/main/java/com/example/
├── CashCrawlApplication.kt         # Initializes AppContainer
├── AppContainer.kt                 # Single source of dependencies
├── MainActivity.kt                 # Edge-to-edge landscape host + CashCrawlTheme
├── audio/
│   └── CollectionSoundPlayer.kt    # Synthesized pickup chimes, boost & elimination SFX
├── data/
│   ├── PlayerPreferences.kt        # Preferences model (Sky Blue default + legacy migration flag)
│   └── SettingsRepository.kt       # DataStore persistence + safe deep_ocean_blue -> sky_blue migration
├── economy/
│   └── CurrencyManager.kt          # Persistent gold coin wallet facade (kept separate from match weight)
├── customization/
│   ├── SkinDefinition.kt           # Cosmetic worm skin schema & pattern enums
│   ├── SkinManager.kt              # 6 player skins (+ 100-skin catalog metadata) + 4 NPC rival palettes
│   ├── ArenaThemeDefinition.kt     # 8 arena background color/grid/ring schemas
│   └── ArenaThemeManager.kt        # Sky Blue default + 7 alternate themes
├── input/
│   ├── MultiTouchState.kt          # Allocation-free pointer-ID multitouch state machine
│   ├── SteeringController.kt       # Touch-anywhere screen->world steering relative to worm head
│   ├── BoostController.kt          # Smooth 160% boost ramp, mass consumption & min-weight cutoff
│   └── TouchInputController.kt     # Coordinates multitouch state, steering, and boost
├── game/
│   ├── core/                       # GameConstants, GameConfig (BoostConfig, CombatConfig), GamePhaseState
│   ├── world/
│   │   ├── WorldConfig.kt
│   │   ├── WorldRegionManager.kt   # 8x8 sectors + 250x250 spatial hash
│   │   ├── WorldBoundarySystem.kt  # Deadly world-space perimeter head collision detection
│   │   ├── WorldPickupRegistry.kt  # Separates permanent world pickup slots from dropped loot slots
│   │   ├── PickupRespawnManager.kt # Timed same-location reactivation + head-clearance deferral
│   │   └── GameWorld.kt            # Authoritative 8,000 x 8,000 world state & tick coordinator
│   ├── money/                      # MoneyPickupDefinition, MoneyPickup, MoneySpawnManager,
│   │                               # MoneyCollectionSystem, PlayerMatchStatistics, PickupVisualEffect
│   ├── entities/
│   │   ├── WormEntity.kt           # Core continuous-motion worm & boundary clamping
│   │   ├── NPCWormEntity.kt        # Pairs WormEntity with NPCPersonality, NPCState, NPCDifficulty & BoostController
│   │   ├── PathHistoryBuffer.kt
│   │   └── WormGrowthSystem.kt
│   ├── combat/                     # CollisionEvent, CollisionSystem, LootDropManager, EliminationSystem
│   ├── systems/
│   │   ├── NPCSpawnManager.kt      # Unique-ID/skin multi-personality spawning with safety clearance
│   │   └── NPCPopulationManager.kt # Configurable 7-10 active cap, cleanup & delayed safe respawning
│   ├── ai/
│   │   ├── NPCDifficulty.kt        # Easy / Normal / Hard / Expert fair intelligence parameters
│   │   ├── NPCPersonality.kt       # 7 distinct personality trait profiles
│   │   ├── NPCState.kt             # Seeded RNG, staggered cooldowns, waypoints & decaying threat memory
│   │   ├── NPCBrain.kt             # Staggered AI brain + O(1) perimeter reflex without stopping movement
│   │   ├── NPCController.kt        # Continuous steering & fair mass-consuming NPC boost execution
│   │   ├── perception/             # NearbyEntityScanner (bounded vision), ThreatDetector, NPCPerception
│   │   ├── decision/               # TargetSelector, UtilityAI, BehaviourEvaluator
│   │   ├── steering/               # BoundaryAvoidance, CollisionAvoidance, WaypointNavigator, NPCSteering
│   │   └── behaviours/             # Collector, Aggressor, Defender, Trapper, Opportunist, Explorer, Strategist
│   ├── leaderboard/                # LeaderboardManager (live descending active-worm rankings)
│   ├── match/                      # MatchManager, MatchStatistics (survival timer, KOs, Game Over)
│   ├── engine/                     # GameEngine, GameLoop, GameLifecycleController
│   └── rendering/                  # Camera2D, WormRenderer, MoneyPickupRenderer, GameRenderer, GameSurfaceView
└── ui/
    ├── theme/                      # Color.kt, Type.kt, Theme.kt
    ├── components/                 # CashCrawlLogo, WormIllustration, CoinBalancePill
    ├── navigation/                 # NavigationRoutes, AppNavigation
    └── screens/                    # Home, Game, Wardrobe, Settings + ViewModels
```

> **Package & Orientation:** `app/build.gradle.kts` preserves `namespace = "com.example"` for template `R` resource compatibility while assigning `applicationId = "com.aistudio.cashcrawl.vkpzmw"`. `MainActivity` locks to `sensorLandscape`.

---

## 2. Phase 5 World Mechanics & Arena Customization

- **Sky Blue Default Theme & Safe Migration (`ArenaThemeManager` + `DataStoreSettingsRepository`):**
  - `Sky Blue` (`sky_blue`: soft top-to-bottom azure gradient `0xFF4F97D8 -> 0xFF3677B8`, crisp light-azure gridlines, soft cloud rings, vivid crimson-gold perimeter border) is the default theme for new installs.
  - Existing preferences storing the legacy default `deep_ocean_blue` migrate automatically to `sky_blue`, while manually chosen themes (`Emerald Green`, `Royal Purple`, etc.) are preserved untouched. HUD colors remain fixed deep navy.
- **Exact Same-Location Cash Respawning (`WorldPickupRegistry` + `PickupRespawnManager`):**
  - Permanent world pickups retain their exact `slotIndex`, `id`, `originX`, `originY`, and `originDefinition` across collections by either the player or NPCs.
  - `PickupRespawnManager` advances cooldown timers (`PICKUP_RESPAWN_DELAY_SECONDS = 1.6s`) across the entire `8,000 × 8,000` world independent of camera bounds, and defers reactivation if any alive worm's head currently occupies the pickup's radius.
  - Temporary elimination loot uses `MoneySpawnManager.spawnDroppedLootAt()` so combat loot never corrupts or duplicates permanent world slots.
- **Deadly Square World Boundary (`WorldBoundarySystem`):**
  - Enforces world-space perimeter collision (`BOUNDARY_COLLISION_INSET + headRadius`) against worm heads for both the player and NPCs without permitting crossing or body-only false kills.

---

## 3. Modular NPC AI Architecture (`com.example.game.ai`)

- **Bounded Perception & Short-Term Threat Memory (`perception/*`):**
  - `NearbyEntityScanner` queries `WorldRegionManager` strictly within `NPCDifficulty.awarenessRadius` (`620..1180` units)—NPCs are never omniscient across the 8,000 × 8,000 arena.
  - `ThreatDetector` evaluates approaching rival heads, nearest body segment distances, weight ratios, boundary proximity, available open space, and short-term decaying threat memory.
- **Utility Decision & Target Desirability (`decision/*`):**
  - `TargetSelector` scores visible collectibles by value, high-denomination bonus, dropped-loot priority, local opponent danger, travel time, and turn angle; evaluates opponent intercept/trap openings using predicted velocity and safe wall clearance.
  - `UtilityAI` & `BehaviourEvaluator` dispatch to the seven distinct personality behaviours (`CollectorBehaviour`, `AggressorBehaviour`, `DefenderBehaviour`, `TrapperBehaviour`, `OpportunistBehaviour`, `ExplorerBehaviour`, `StrategistBehaviour`) with mode-hold hysteresis.
- **Predictive Steering & Continuous Movement (`steering/*` + `NPCController`):**
  - `CollisionAvoidance` samples symmetric forward fan angles over the difficulty's prediction horizon around opponent heads/bodies; `BoundaryAvoidance` generates smooth inward headings; `WaypointNavigator` rotates across unoccupied arena sectors.
  - Heavy perception & utility ticks are **staggered** (`0.20s–0.30s` intervals scaled by difficulty), while `NPCController` and `WormEntity.step()` steer and move every NPC **continuously at 60 Hz**—no NPC ever pauses to think.
  - Strategic NPC boosting runs through `BoostController`, consuming mass down to `MIN_WORM_WEIGHT_FOR_BOOST` under identical player physics.

---

## 4. Population & Combat Integration (`com.example.game.systems`)

- `NPCSpawnManager` creates up to `MAX_ACTIVE_NPCS = 10` (`8` default) rivals covering all 7 personalities with distinct skins, names, seeded RNGs, and balanced weights away from the player and perimeter.
- `NPCPopulationManager` monitors eliminated NPCs, clears their AI state/boost immediately, respects the configurable cap, and schedules delayed safe replacement spawns far from the player.

---

## 5. Planned Gameplay Modules (Phase 6–10)

- **Power-Up Boosters & Expanded Catalog (Phase 6–8):** 6 collectible boosters (`Cash Magnet`, `Wealth Multiplier`, `Turbo Token`, `Eagle Vision`, `Loot Radar`, `Smooth Control`), full music soundtrack, and remaining 94 skins.
- **Monetization & Release Prep (Phase 9–10):** Google AdMob, Google Play Billing, and final release optimization.
