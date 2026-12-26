# CASH CRAWL

**CASH CRAWL** is an original, single-player 2D arcade survival and money-collection mobile game built natively for Android in horizontal landscape orientation.

You control a colourful, expressive worm navigating a massive 8,000 × 8,000 Sky Blue treasury arena filled with gold coins, banknote bundles, cash stacks, money bags, and gold bars. Steer from anywhere on screen, use two fingers to boost, outmaneuver seven distinct intelligent NPC AI personalities into your body or the deadly square arena boundary, collect dropped loot, climb the live leaderboard, and customize your worm skin and arena atmosphere.

---

## Technology Stack

- **Language:** Kotlin
- **UI & Navigation:** Jetpack Compose + Material 3 + Navigation Compose
- **2D Gameplay Surface:** Android `SurfaceView` + `android.graphics.Canvas`
- **Multitouch Input:** Pointer-ID-safe full-screen touch steering & two-finger boost (`MultiTouchState`, `TouchInputController`, `BoostController`)
- **NPC AI Architecture:** Local modular Utility AI + State Machine + Predictive Steering (`NPCBrain`, `NPCController`, 7 `NPCBehaviour` personalities, `NPCPopulationManager`) — zero GenAI calls
- **Game Loop & Physics:** Fixed-timestep simulation (`GameEngine` + `GameLoop`), continuous movement, path-history body-following (`PathHistoryBuffer`), spatial hashing (`WorldRegionManager`, `CollisionSystem`), exact-location pickup respawning (`PickupRespawnManager`), deadly perimeter (`WorldBoundarySystem`)
- **Audio Feedback:** Synthesized PCM chimes, boost SFX, and elimination cues (`AndroidCollectionSoundPlayer`)
- **Architecture:** MVVM + Manual `AppContainer` Dependency Injection
- **Local Persistence:** Jetpack Preferences DataStore (`SettingsRepository`)
- **Build System:** Gradle (Kotlin DSL)
- **Testing:** JUnit 4 + Robolectric + Jetpack Compose UI Test

---

## Permanent Architectural & Gameplay Guarantees

1. **Sky Blue Default Arena:** `Sky Blue` (`sky_blue`) is the default gameplay arena background with clean preference migration from legacy `deep_ocean_blue` (preserving manual player theme selections and keeping the app HUD unchanged).
2. **Exact Same-Location Cash Respawning:** Every permanent world pickup preserves its unique ID, `(originX, originY)`, denomination, and growth value; after collection by player or NPC anywhere across the 8,000 × 8,000 world, it respawns at the exact same location once its delay expires and head clearance is safe.
3. **Deadly Square World Boundary:** Worm heads reaching or crossing the visible perimeter trigger immediate elimination without allowing wall clipping or body-only false eliminations.
4. **Seven Independent NPC Personalities:** `Collector`, `Aggressor`, `Defender`, `Trapper`, `Opportunist`, `Explorer`, and `Strategist` operate continuously on staggered decision timers without freezing, with limited awareness radius and zero unfair cheats.
5. **Original & Commercially Licensed Assets:** All artwork, skins, collectibles, arena visuals, and synthesized audio are 100% original/first-party or Apache-2.0 (`ASSET_LICENSING.md`).

---

## Current Development Phase

**PHASE 5 — Advanced NPC Intelligence, Smart Opponents, AI Movement, Arena Improvements and World Mechanics (Complete)**

Phase 5 upgrades CASH CRAWL into a living, competitive arena:
- **Sky Blue Default Arena & Migration:** Fresh Sky Blue arena backdrop with crisp contrast against worms, money, and the glowing perimeter border, while preserving all 8 customizable themes.
- **Fixed-Slot Same-Location Money Respawning (`WorldPickupRegistry` + `PickupRespawnManager`):** Whole-map camera-independent exact-location respawning separated cleanly from temporary dropped elimination loot.
- **Deadly Square Boundary (`WorldBoundarySystem`):** World-space perimeter enforcement eliminating player or NPC heads on impact while giving smart NPCs predictive boundary avoidance.
- **Modular 7-Personality NPC AI & Population Management:** Fair, bounded-perception NPCs (`8` active default, up to `10` max) using independent waypoints, predictive collision avoidance, tactical flanking/trapping, desirability-scored cash hunting, and mass-consuming boost.
