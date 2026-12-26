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
│   ├── PlayerPreferences.kt        # Preferences model + GraphicsQuality + tutorial flag
│   └── SettingsRepository.kt       # DataStore-backed local persistence
├── economy/
│   └── CurrencyManager.kt          # Persistent gold coin wallet facade (kept separate from match weight)
├── customization/
│   ├── SkinDefinition.kt           # Cosmetic worm skin schema & pattern enums
│   ├── SkinManager.kt              # 6 Phase 1 skins + 100-skin catalog metadata
│   ├── ArenaThemeDefinition.kt     # 8 arena background color/grid/ring schemas
│   └── ArenaThemeManager.kt        # Arena theme catalog & DataStore selection
├── input/
│   ├── MultiTouchState.kt          # Allocation-free pointer-ID multitouch state machine
│   ├── SteeringController.kt       # Touch-anywhere screen->world steering relative to worm head
│   ├── BoostController.kt          # Smooth 160% boost ramp, mass consumption & min-weight cutoff
│   └── TouchInputController.kt     # Coordinates multitouch state, steering, and boost
├── game/
│   ├── core/                       # GameConstants, GameConfig (BoostConfig, CombatConfig), GamePhaseState
│   ├── world/                      # WorldConfig, WorldRegionManager, GameWorld (8000 x 8000 arena)
│   ├── money/                      # MoneyPickupDefinition, MoneyPickup, MoneySpawnManager,
│   │                               # MoneyCollectionSystem, PlayerMatchStatistics, PickupVisualEffect
│   ├── entities/                   # WormEntity, WormBodySegment, PathHistoryBuffer, WormGrowthSystem
│   ├── combat/                     # CollisionEvent, CollisionSystem, LootDropManager, EliminationSystem
│   ├── ai/                         # TestNPCController (6 predictable Phase 4 wandering test bots)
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

## 2. Touch Controls, Boost & Continuous Movement Invariant

- **No Virtual Joystick or Boost Button:** Both were permanently removed in Phase 4 so the entire landscape `SurfaceView` is unobstructed and touch-sensitive.
- **Always Moving Forward:** `WormEntity.step()` unconditionally advances the head by `heading * speed * dtSeconds` on every `1/60s` fixed timestep.
- **One-Finger Touch-Anywhere Steering:** `SteeringController` maps the steering pointer's screen coordinates through `Camera2D` into world space and smoothly turns the worm toward the touch angle relative to its head. Lifting all fingers preserves the last valid heading indefinitely.
- **Two-Finger Multitouch Boost (`MultiTouchState` + `BoostController`):**
  - Any 2+ simultaneous active pointers activate boost (accelerating smoothly up to `1.60x` base speed) while continuing 1-finger steering.
  - Pointer-ID tracking handles arbitrary press/release orders (`ACTION_POINTER_UP` on finger 0 or finger 1) and `ACTION_CANCEL` with zero stuck boost states. If the steering finger lifts first, steering clears cleanly so the worm keeps gliding until the remaining finger drags intentionally (`>= 24px`) or touches again.
  - Boosting gradually consumes mass (`8.5` weight/sec) and shrinks `segmentCount` smoothly via `WormGrowthSystem`, cutting off automatically at `MIN_WORM_WEIGHT_FOR_BOOST = 80L` / `MIN_WORM_SEGMENTS = 14`.

---

## 3. Spatial Combat, Eliminations & Dropped Loot (Phase 4)

- **Allocation-Free Swept Collision Engine (`CollisionSystem`):**
  - Rebuilds an intrusive primitive spatial hash (`250 × 250` cells) over all alive worms' body segments each tick.
  - Evaluates swept `previousHead -> head` distance checks against opponent body segments, enforcing strict `ownerWorm.ownerId != attacker.ownerId` so a worm's head can always pass safely through its own body.
  - Body-to-body crossings between different worms never trigger elimination.
  - Swept segment-to-segment head-to-head checks deterministically eliminate both worms on frontal impact.
- **Eliminations & Loot (`EliminationSystem` + `LootDropManager`):**
  - Eliminated worms cease movement and collision immediately (`WormEntity.eliminate()`), emit pooled expanding ring effects (`EliminationVisualEffect`), trigger audio feedback, and convert `55%` of their weight into up to `18` collectible pickups distributed around their path.
- **Test NPCs (`TestNPCController`):**
  - Spawns 6 predictable wandering bots (`Penny Bot`, `Mint Bot`, `Vault Bot`, `Bullion Bot`, `Jackpot Bot`, `Copper Bot`) using gentle sinusoidal wandering and boundary avoidance (saving advanced AI personalities/hunting for Phase 5).

---

## 4. World Partitioning, Money, Leaderboard & Game Over

- **Money System:** `WorldRegionManager` (`64` regions + `250 × 250` spatial hash) + `MoneySpawnManager` (`800`-slot pool across all 5 denominations: Gold Coin `55%`, Banknote Bundle `25%`, Cash Stack `12%`, Money Bag `6%`, Gold Bar `2%`) + unified `MoneyCollectionSystem` shared by player and NPC worms.
- **Live Leaderboard (`LeaderboardManager`):** Sorts alive worms descending by weight (`maxDisplayed = 5`, always appending the player if outside top 5) and removes eliminated worms immediately.
- **Match Lifecycle (`MatchManager` + `GameScreen`):** Tracks survival time, NPC eliminations, and rank; transitions to `GAME_OVER` on player elimination to present the match summary modal (`Final Weight`, `Cash Collected`, `Pickups`, `Time Survived`, `NPCs KOs`, `Final Rank`) with `Restart` (full reset preserving skin & arena theme) and `Return to Home`.

---

## 5. Planned Gameplay Modules (Phase 5–10)

- **Smart NPC AI & Personalities (Phase 5):** 7 distinct AI archetypes (`Collector`, `Aggressor`, `Defender`, `Trapper`, `Opportunist`, `Explorer`, `Strategist`), tactical cutting-off, loot seeking, and obstacle avoidance.
- **Power-Up Boosters & Expanded Catalog (Phase 6–8):** 6 collectible boosters (`Cash Magnet`, `Wealth Multiplier`, `Turbo Token`, `Eagle Vision`, `Loot Radar`, `Smooth Control`), full music soundtrack, and remaining 94 skins.
- **Monetization & Release Prep (Phase 9–10):** Google AdMob, Google Play Billing, and final optimization.
