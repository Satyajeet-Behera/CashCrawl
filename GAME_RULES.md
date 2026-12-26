# CASH CRAWL — Gameplay Rules Specification

> **Status:** Phase 5 rules are active. Sky Blue is the default arena theme, permanent cash pickups respawn at their exact original coordinates, the square arena boundary is deadly on head contact, and seven autonomous AI NPC personalities compete under identical physics, collision, and boost rules. Power-up boosters, ads, and IAP remain scheduled for Phases 6–9.

---

## 1. Worm Collision & Boundary Rules (MANDATORY — Active in Phase 5)

The following rules are strictly enforced by `CollisionSystem`, `WorldBoundarySystem`, and `EliminationSystem`:

1. **The player's head can touch, overlap and pass through its own body.** *(Active)*
2. **An NPC's head can touch, overlap and pass through its own body.** *(Active)*
3. **The player's head colliding with an NPC's body eliminates the player.** *(Active)*
4. **An NPC's head colliding with the player's body eliminates that NPC.** *(Active)*
5. **An NPC's head colliding with another NPC's body eliminates the attacking NPC.** *(Active)*
6. **A worm must never be eliminated by collision with its own body.** *(Active)*
7. **Body-to-body overlap between different worms is allowed.** *(Active)*
8. **Different worms and their body segments carry unique ownership identifiers (`ownerId: Long`).** *(Active)*
9. **The collision system distinguishes between self-owned body segments and segments belonging to other worms (`ownerWorm.ownerId != attacker.ownerId`).** *(Active)*
10. **Self-collision false positives are strictly prohibited.** *(Active Guardrail)*
11. **Head-to-head collision behaviour is deterministic: swept segment-to-segment head impact eliminates both colliding worms simultaneously.** *(Active)*
12. **Deadly Square World Boundary:** Any worm (player or NPC) whose head reaches or touches the visible square boundary perimeter (`BOUNDARY_COLLISION_INSET + headRadius`) is immediately eliminated. Worms cannot cross outside `[0, 8000]`, teleport back, or survive by stalling silently against the edge. Trailing body contact alone against the perimeter does not trigger elimination. *(Active in Phase 5)*

---

## 2. Touch Controls, Boost & Continuous Movement Invariant

- **Touch-Anywhere Controls (Permanent):** No virtual joystick or dedicated boost button exists anywhere in the gameplay UI.
- **Continuous Forward Movement:** Every alive worm (player and all AI NPCs) moves continuously forward every fixed simulation frame (`DEFAULT_WORM_SPEED = 320f`); NPCs never become stationary during AI decision calculations.
- **One-Finger Steering:** Touching anywhere on screen steers smoothly relative to the player's head; lifting all fingers preserves the last valid heading.
- **Two-Finger Boost:** Holding two or more simultaneous fingers activates `1.60x` speed boost while consuming mass (`8.5` weight/sec) down to the minimum boost threshold (`80L` weight / `14` segments).
- **Fair NPC Boosting:** AI NPCs may trigger boost strategically through the exact same `BoostController`, consuming mass down to `80L` weight with zero free or infinite boost.

---

## 3. Money Spawning, Exact Same-Location Respawn & Elimination Loot

- Five original denominations populate all 64 regions of the `8,000 × 8,000` arena:
  - **Gold Coin:** Cash `1`, Growth `1`, Probability `55%`
  - **Banknote Bundle:** Cash `5`, Growth `5`, Probability `25%`
  - **Cash Stack:** Cash `15`, Growth `15`, Probability `12%`
  - **Money Bag:** Cash `40`, Growth `40`, Probability `6%`
  - **Gold Bar:** Cash `100`, Growth `100`, Probability `2%`
- **Exact Same-Location Respawning (`WorldPickupRegistry` + `PickupRespawnManager`):**
  - Permanent world pickup slots preserve their unique pickup ID, original coordinates `(originX, originY)`, denomination, and growth value.
  - Whenever collected by either the player or an NPC—whether inside or outside the player's camera view—the slot becomes inactive and reactivates at the **exact same coordinates** after `PICKUP_RESPAWN_DELAY_SECONDS` (`1.6s`), safely deferring reactivation until any worm's head clears its collection zone.
- **Elimination Dropped Loot (`LootDropManager`):**
  - Eliminated worms convert `55%` of their weight into up to `18` temporary dropped loot pickups scattered around their body path without altering any permanent world pickup slots.

---

## 4. Fair NPC Intelligence Rules (Active in Phase 5)

- **Seven Personalities:** `Collector`, `Aggressor`, `Defender`, `Trapper`, `Opportunist`, `Explorer`, and `Strategist` operate independently with distinct decision weights, waypoints, and boost thresholds.
- **Zero Cheating:** NPCs have bounded perception (`awarenessRadius`), decaying short-term threat memory, standard collision & boundary rules, normal speed limits, and fair mass-consuming boost.
- **Live Leaderboard & Match End:** Active contenders remain ranked descending by live weight; eliminated worms drop out immediately. Player elimination (via enemy body, head-to-head, or world boundary) transitions cleanly to the Game Over summary (`Restart` / `Return to Home`).
