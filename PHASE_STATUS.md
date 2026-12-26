# CASH CRAWL — Phase Status

## Current Phase
**Phase 5: Advanced NPC Intelligence, Smart Opponents, AI Movement, Arena Improvements and World Mechanics**

**Status:** Completed (verified via Gradle build and 28/28 JUnit + Robolectric physics, AI, boundary, same-location respawn, Canvas rendering, DataStore migration, and Compose UI tests)

---

## Implemented Functionality (Phases 1–5)

1. **Sky Blue Default Arena & Preference Migration (`ArenaThemeManager`, `SettingsRepository`)**
   - Replaced the old dark-navy default arena backdrop with a polished, comfortable `Sky Blue` theme (`0xFF4F97D8 -> 0xFF3677B8`) featuring clear gridlines, soft rings, bright worms, crisp cash collectibles, and a high-contrast crimson-gold boundary while keeping the app HUD unchanged.
   - Migrated legacy unmigrated `deep_ocean_blue` defaults to `sky_blue` while preserving any theme intentionally chosen by the user across all 8 arena themes (`Sky Blue`, `Emerald Green`, `Midnight Black`, `Royal Purple`, `Crimson Red`, `Rose Pink`, `Electric Teal`, `Golden Dusk`).

2. **Exact Same-Location Cash Respawning (`WorldPickupRegistry`, `PickupRespawnManager`, `MoneySpawnManager`)**
   - Separated fixed permanent world pickup slots from temporary elimination dropped loot (`spawnDroppedLootAt`).
   - Permanent pickups retain their unique ID, original coordinates `(originX, originY)`, denomination, and growth value when collected by either the player or an NPC anywhere on the 8,000 × 8,000 map (independent of camera position), automatically reactivating at the exact same location after `1.6s` with head-clearance deferral.

3. **Deadly Square World Boundary (`WorldBoundarySystem`, `EliminationSystem`, `WormEntity`)**
   - Head contact with the visible square perimeter (`BOUNDARY_COLLISION_INSET + headRadius`) immediately eliminates the worm (player or NPC), halts movement/boost, prevents out-of-bounds crossing, drops loot, and displays Game Over on player elimination while trailing body contact alone remains non-lethal.

4. **Modular 7-Personality NPC AI & Population Management (`game/ai/*`, `game/entities/NPCWormEntity.kt`, `game/systems/*`)**
   - Implemented seven genuinely distinct local AI personalities (`Collector`, `Aggressor`, `Defender`, `Trapper`, `Opportunist`, `Explorer`, `Strategist`) backed by bounded `NearbyEntityScanner`, `ThreatDetector`, decaying short-term threat memory, `TargetSelector`, `UtilityAI`, `BehaviourEvaluator`, predictive `CollisionAvoidance`, `BoundaryAvoidance`, and sector-spread `WaypointNavigator`.
   - Configurable `NPCDifficulty` (`Easy`, `Normal`, `Hard`, `Expert`) and `NPCPopulationManager` (`8` active default, `MAX_ACTIVE_NPCS = 10`, clean elimination cleanup, bounded delayed replacement spawns).
   - Staggered AI decision timers keep simulation lightweight while NPCs move continuously every frame and boost fairly through `BoostController` (consuming mass down to `80` weight).

5. **Asset Originality & Commercial Licensing Register (`ASSET_LICENSING.md`)**
   - Documented all first-party procedural Canvas/Compose artwork, adaptive launcher icon resources, synthesized PCM audio, and Apache-2.0 Material icons with zero unverified third-party assets.

---

## Tested Functionality

- **Gradle Build & Kotlin Compilation:** Verified via `compile_applet` (`Build succeeded`).
- **Full Automated Test Suite (`./gradlew :app:testDebugUnitTest` — 28 tests passed, 0 failures):**
  - `GameFoundationTest` (20 tests):
    - Continuous worm movement invariant (no stationary stalls), smooth steering + release glide, and safe interior movement.
    - All 5 money denominations, 64-sector distribution, head-only collection, and **exact same-location respawning** (verified across all 5 denominations, player + NPC collection, off-camera coordinates, zero duplicate slots, and head-clearance deferral).
    - **Deadly square world boundary**: player & NPC head elimination, boost stop, `GAME_OVER` transition, no out-of-bounds crossing, and body-only non-lethality.
    - **All 7 NPC personalities**: spawn verification, continuous movement during staggered AI ticks, independent paths/headings, distinct behavioural decisions (`Collector`, `Defender`, `Aggressor`, `Trapper`, `Explorer`), predictive boundary & collision avoidance, bounded awareness (non-omniscience), and fair NPC mass-consuming boost cutoff.
    - Ownership-aware combat collision rules, elimination loot drops, dynamic descending leaderboard updates, clean match restart, 8-theme 1280×720 Canvas rendering, multitouch steering & 2-finger boost, plus **full 10-NPC + 600-pickup + 1280×720 rendering stress test** (completed 3 simulated seconds with zero crashes).
  - `SettingsPersistenceTest` (4 tests): Verified `sky_blue` fresh default, `deep_ocean_blue -> sky_blue` migration, preservation of manually chosen `emerald_green` / `royal_purple`, and coin skin persistence.
  - `CashCrawlUiAndNavigationTest` (1 test) & `GameOverUiTest` (1 test): Verified `arena_card_sky_blue` in Wardrobe, landscape HUD, live leaderboard, no joystick/boost button, tutorial banner, pause/restart, Game Over stats, and Settings.
  - `ExampleRobolectricTest` & `ExampleUnitTest` (2 tests): Core application & arithmetic sanity checks.

---

## Performance Observations

- Spatial partitioning (`250 × 250` cell hash in `WorldRegionManager`), bounded `awarenessRadius` scanning, zero-allocation pickup/opponent arrays, and staggered AI decision intervals (`0.20s–0.30s`) keep full 10-NPC + 600-pickup simulation + 1280×720 Canvas rendering responsive on JVM/Robolectric stress runs without GC thrashing.

---

## Pending Functionality (Scheduled for Phases 6–10)

- **Phase 6–8:** 6 power-up boosters (`Cash Magnet`, `Wealth Multiplier`, `Turbo Token`, `Eagle Vision`, `Loot Radar`, `Smooth Control`), background music soundtrack, and remaining 94 skins.
- **Phase 9–10:** Google AdMob, Google Play Billing, and final release optimization.

---

## Remaining Limitations

- Physical Android 8.1 / 3 GB RAM device thermal throttling, live touch latency, and real display hardware 60 FPS frame pacing cannot be executed directly inside this headless build environment.
