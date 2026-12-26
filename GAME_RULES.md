# CASH CRAWL — Gameplay Rules Specification

> **Status:** All 11 core collision rules, touch-anywhere steering, two-finger boost, continuous forward movement, 8,000 × 8,000 world money spawning/respawning, proportional elimination loot drops, live leaderboard rankings, and Game Over match summary are active in Phase 4. Advanced NPC personalities, power-up boosters, ads, and IAP remain scheduled for Phases 5–9.

---

## 1. Worm Collision Rules (MANDATORY — Active in Phase 4)

The following 11 rules are foundational to CASH CRAWL and are strictly enforced by `CollisionSystem` and `EliminationSystem`:

1. **The player's head can touch, overlap and pass through its own body.** *(Active)*
2. **An NPC's head can touch, overlap and pass through its own body.** *(Active)*
3. **The player's head colliding with an NPC's body eliminates the player.** *(Active)*
4. **An NPC's head colliding with the player's body eliminates that NPC.** *(Active)*
5. **An NPC's head colliding with another NPC's body eliminates the attacking NPC.** *(Active)*
6. **A worm must never be eliminated by collision with its own body.** *(Active)*
7. **Body-to-body overlap between different worms is allowed.** *(Active)*
8. **Different worms and their body segments carry unique ownership identifiers (`ownerId: Long`).** *(Active)*
9. **The collision system distinguishes between self-owned body segments and segments belonging to other worms (`ownerWorm.ownerId != attacker.ownerId`).** *(Active)*
10. **Never implement a generic head-to-body collision rule that accidentally treats a worm's own body as an opponent.** *(Active Guardrail)*
11. **Head-to-head collision behaviour is deterministic: swept segment-to-segment head impact eliminates both colliding worms simultaneously.** *(Active)*

---

## 2. Touch Controls, Boost & Continuous Movement Invariant (Active in Phase 4)

- **Touch-Anywhere Controls (Permanent):** The virtual joystick and visible boost button are permanently removed; the entire gameplay viewport is touch-sensitive.
- **Continuous Forward Movement:** Every alive worm moves forward continuously inside the `8,000 × 8,000` square arena at frame-rate-independent speed (`DEFAULT_WORM_SPEED = 320f`).
- **One-Finger Steering:** Touching and dragging anywhere on screen steers smoothly relative to the worm's head (`MAX_TURN_RATE_RAD_PER_SEC = 4.6f`). Lifting all fingers preserves the last valid heading without stopping or slowing forward motion.
- **Two-Finger Boost:** Holding two or more simultaneous fingers activates boost (`1.60x` speed with smooth acceleration/deceleration), glowing aura trail, and gradual mass/segment consumption (`8.5` weight/sec) down to the hard minimum floor (`MIN_WORM_WEIGHT_FOR_BOOST = 80L`, `MIN_WORM_SEGMENTS = 14`), where boost automatically stops.
- **Safe Multitouch Release:** Releasing pointers in any order or receiving `ACTION_CANCEL` never leaves boost stuck active.
- **First-Match Tutorial:** Displayed once at the bottom of the gameplay screen (`"Touch anywhere to steer. Use two fingers to boost!"`) and permanently hidden via DataStore when dismissed.

---

## 3. Money Spawning, Collection & Elimination Loot Rules (Active)

- Five original denominations populate all 64 regions of the `8,000 × 8,000` world:
  - **Gold Coin:** Cash `1`, Growth `1`, Probability `55%`
  - **Banknote Bundle:** Cash `5`, Growth `5`, Probability `25%`
  - **Cash Stack:** Cash `15`, Growth `15`, Probability `12%`
  - **Money Bag:** Cash `40`, Growth `40`, Probability `6%`
  - **Gold Bar:** Cash `100`, Growth `100`, Probability `2%`
- Only a worm's head (`headRadius + collectionRadius`) triggers pickup collection; trailing body segments do not collect pickups.
- Every pickup can only be collected once (`MoneyPickup.markCollected()`). Collecting below `targetPickupCount` immediately spawns a replacement pickup elsewhere in the arena.
- When any worm is eliminated, `55%` of its weight is converted into up to `18` collectible loot pickups scattered cleanly along its eliminated body path (`LootDropManager`).
- Session statistics (`totalCashCollected`, `currentWeight`, `highestWeightReached`, `collectedObjectCount`, `goldCoinsCollected`, `npcsEliminated`, `timeSurvivedSeconds`) remain separate from persistent Wardrobe gold coins until economy conversion is introduced.

---

## 4. Growth, Camera, Leaderboard & Game Over Rules (Active)

- Collected pickups increase official worm weight immediately while `WormGrowthSystem` smoothly extends body segments (`14..110`) and radius along `PathHistoryBuffer`; boosting smoothly shrinks length back down to the `14`-segment minimum floor.
- `Camera2D` smoothly zooms out (`0.96x` small → `0.68x` medium → `0.46x` large) as worm size grows.
- **Live Leaderboard:** Displays active worms sorted descending by current weight; eliminated worms drop out immediately.
- **Match End:** When the player is eliminated, simulation enters `GAME_OVER` and presents the Game Over summary (`Final Weight`, `Cash Collected`, `Pickups`, `Time Survived`, `NPCs KOs`, `Final Rank`) with `Restart` (full reset retaining skin/arena choice) and `Return to Home`.
