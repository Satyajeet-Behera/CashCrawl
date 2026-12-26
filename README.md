# CASH CRAWL

**CASH CRAWL** is an original, single-player 2D arcade survival and money-collection mobile game built natively for Android in horizontal landscape orientation.

You control a colourful, expressive worm navigating a massive 8,000 × 8,000 square treasury arena filled with gold coins, banknote bundles, cash stacks, money bags, and gold bars. Steer from anywhere on screen, use two fingers to boost, outmaneuver rival worms into your body to claim their dropped loot, climb the live leaderboard, and customize both your worm skin and arena atmosphere.

---

## Technology Stack

- **Language:** Kotlin
- **UI & Navigation:** Jetpack Compose + Material 3 + Navigation Compose
- **2D Gameplay Surface:** Android `SurfaceView` + `android.graphics.Canvas`
- **Multitouch Input:** Pointer-ID-safe full-screen touch steering & two-finger boost (`MultiTouchState`, `TouchInputController`, `BoostController`)
- **Game Loop & Physics:** Fixed-timestep simulation (`GameEngine` + `GameLoop`), continuous movement, path-history body-following (`PathHistoryBuffer`), spatial hashing (`WorldRegionManager`, `CollisionSystem`)
- **Audio Feedback:** Low-overhead synthesized PCM chimes, boost SFX, and elimination cues (`AndroidCollectionSoundPlayer`)
- **Architecture:** MVVM + Manual `AppContainer` Dependency Injection
- **Local Persistence:** Jetpack Preferences DataStore (`SettingsRepository`)
- **Image Loading:** Coil Compose (`AsyncImage`)
- **Build System:** Gradle (Kotlin DSL)
- **Testing:** JUnit 4 + Robolectric + Jetpack Compose UI Test

---

## Project Objectives

1. Deliver a polished, commercially viable Google Play Store game suitable for children, teenagers, and adults.
2. Maintain smooth 60 FPS performance on capable devices while scaling gracefully to older hardware (e.g., 3 GB RAM, Android 8.1+ devices).
3. Keep the 2D simulation and `Canvas` rendering cleanly decoupled from Jetpack Compose recomposition.
4. Guarantee continuous forward worm movement as an engine-level invariant across every phase.
5. Build an original brand identity, palette (Gold, Emerald Green, Sky Blue, Deep Navy), custom worm artwork, customizable arena themes, and fair cosmetic-only customization.

---

## Current Development Phase

**PHASE 4 — Advanced Touch Controls, Two-Finger Boost, Combat, Collision Detection and Elimination System (Complete)**

Phase 4 removes the virtual joystick and boost button completely, replacing them with modern arcade controls and full combat survival:
- **Touch-Anywhere Steering & Two-Finger Boost:** Touch anywhere on the playfield to steer smoothly relative to the worm's head (never stopping on release); hold a second finger anywhere on screen to boost at `160%` speed while gradually consuming mass down to the minimum threshold (`80` weight / `14` segments).
- **Dismissible First-Match Tutorial:** Clean bottom banner (`"Touch anywhere to steer. Use two fingers to boost!"`) persisted in DataStore once dismissed.
- **Ownership-Aware Combat & Collision (`CollisionSystem`):** Spatial-hashed swept segment checks allow self-body overlap and body-to-body crossing while eliminating any worm whose head hits another worm's body (and deterministically eliminating both in head-to-head impacts).
- **Elimination, Loot Drops & Test NPCs:** Eliminated worms burst into glowing rings, drop proportional collectible money around their path (`LootDropManager`), and leave the live leaderboard immediately; 6 wandering test bots (`TestNPCController`) exercise combat safely ahead of Phase 5 AI.
- **Live Leaderboard & Game Over Flow:** Top-right descending leaderboard with highlighted player rank, plus a rich Game Over screen (`Final Weight`, `Cash Collected`, `Pickups`, `Time Survived`, `NPCs KOs`, `Final Rank`) with instant `Restart` and `Return to Home`.
