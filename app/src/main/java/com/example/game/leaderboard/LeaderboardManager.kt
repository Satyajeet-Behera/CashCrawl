package com.example.game.leaderboard

import com.example.game.entities.WormEntity

data class LeaderboardEntry(
    val rank: Int,
    val ownerId: Long,
    val name: String,
    val weight: Long,
    val isPlayer: Boolean,
)

/**
 * Computes real-time descending weight rankings from currently active worms in the match.
 * Eliminated worms immediately drop out of the live leaderboard.
 */
class LeaderboardManager {

    private var cachedEntries: List<LeaderboardEntry> = emptyList()
    private val sortableWorms = ArrayList<WormEntity>(16)

    fun buildLeaderboard(
        worms: List<WormEntity>,
        maxDisplayed: Int = 5,
    ): List<LeaderboardEntry> {
        sortableWorms.clear()
        for (i in worms.indices) {
            val w = worms[i]
            if (w.isAlive) {
                sortableWorms.add(w)
            }
        }
        sortableWorms.sortWith(
            compareByDescending<WormEntity> { it.weight }
                .thenByDescending { it.isPlayer }
                .thenBy { it.ownerId },
        )

        val entries = ArrayList<LeaderboardEntry>(sortableWorms.size.coerceAtMost(maxDisplayed))
        var playerIncluded = false
        val limit = sortableWorms.size.coerceAtMost(maxDisplayed)
        for (i in 0 until limit) {
            val w = sortableWorms[i]
            if (w.isPlayer) playerIncluded = true
            entries.add(
                LeaderboardEntry(
                    rank = i + 1,
                    ownerId = w.ownerId,
                    name = w.displayName,
                    weight = w.weight,
                    isPlayer = w.isPlayer,
                ),
            )
        }

        // If player is alive outside top-N, append actual player rank entry so player always sees standing
        if (!playerIncluded) {
            for (i in limit until sortableWorms.size) {
                val w = sortableWorms[i]
                if (w.isPlayer) {
                    entries.add(
                        LeaderboardEntry(
                            rank = i + 1,
                            ownerId = w.ownerId,
                            name = w.displayName,
                            weight = w.weight,
                            isPlayer = true,
                        ),
                    )
                    break
                }
            }
        }

        cachedEntries = entries
        return entries
    }

    fun getPlayerCurrentRank(worms: List<WormEntity>): Int {
        var higherCount = 0
        var playerWeight = 0L
        var foundPlayer = false
        for (i in worms.indices) {
            val w = worms[i]
            if (w.isPlayer) {
                playerWeight = w.weight
                foundPlayer = true
                break
            }
        }
        if (!foundPlayer) return 1
        for (i in worms.indices) {
            val w = worms[i]
            if (!w.isPlayer && w.isAlive && w.weight > playerWeight) {
                higherCount++
            }
        }
        return higherCount + 1
    }

    fun latestSnapshot(): List<LeaderboardEntry> = cachedEntries
}
