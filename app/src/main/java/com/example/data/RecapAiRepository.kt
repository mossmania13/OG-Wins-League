package com.example.data

import com.example.model.GameStatus
import com.example.model.League
import com.example.model.ManagerStandingRow
import com.example.model.NbaGameImpact
import com.example.model.RecapMode
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RecapAiRepository {
    private val model by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    fun streamLeagueRecap(
        league: League,
        standings: List<ManagerStandingRow>,
        todaysGames: List<NbaGameImpact>,
        mode: RecapMode
    ): Flow<String> {
        val prompt = buildPrompt(league, standings, todaysGames, mode)
        return model.generateContentStream(prompt).map { chunk -> chunk.text.orEmpty() }
    }

    private fun buildPrompt(
        league: League,
        standings: List<ManagerStandingRow>,
        todaysGames: List<NbaGameImpact>,
        mode: RecapMode
    ): String {
        val standingsBlock = if (standings.isEmpty()) {
            "No teams have been drafted yet."
        } else {
            standings.joinToString("\n") { row ->
                val teamBreakdown = row.teamDetails.joinToString(", ") { detail ->
                    val s = detail.standing
                    if (s != null) {
                        "${detail.franchise.abbrev} (${s.wins}-${s.losses}, ${s.streak}, L10 ${s.lastTen})"
                    } else {
                        detail.franchise.abbrev
                    }
                }.ifBlank { "No teams assigned" }

                "#${row.rank} ${row.manager.displayName}: ${row.totalWins} W - ${row.totalLosses} L " +
                    "(${"%.1f".format(row.winPct * 100)}%, GB ${"%.1f".format(row.gamesBack)}, " +
                    "82-game pace: ${"%.1f".format(row.projectedTotalWins)} wins) | Teams: $teamBreakdown"
            }
        }

        val gamesBlock = if (todaysGames.isEmpty()) {
            "No NBA games listed on today's slate."
        } else {
            todaysGames.take(12).joinToString("\n") { impact ->
                val g = impact.game
                val awayOwner = impact.awayOwner?.displayName ?: "Undrafted"
                val homeOwner = impact.homeOwner?.displayName ?: "Undrafted"
                val h2h = if (impact.isHeadToHead) " [HEAD-TO-HEAD MANAGER BATTLE]" else ""
                val score = when (g.status) {
                    GameStatus.SCHEDULED -> g.statusDetail
                    GameStatus.LIVE -> "LIVE ${g.awayScore}-${g.homeScore} (${g.statusDetail})"
                    GameStatus.FINAL -> "FINAL ${g.awayScore}-${g.homeScore}"
                }
                "- ${g.awayAbbrev} ($awayOwner) @ ${g.homeAbbrev} ($homeOwner): $score$h2h"
            }
        }

        val taskDirective = when (mode) {
            RecapMode.WEEKLY_RECAP -> """
                Write a lively, punchy NBA broadcast studio Weekly League Recap (300-420 words).
                Include:
                1. A catchy broadcast headline on line 1 (no markdown hashtags).
                2. "Top of the Board": spotlight the #1 manager and who is chasing closest.
                3. "Stock Up / Stock Down": highlight standout hot or cold NBA teams swinging manager totals.
                4. "Friendly Trash Talk & Watchlist": playful, PG-rated sports-desk banter for the league group chat.
            """.trimIndent()

            RecapMode.TONIGHTS_GUIDE -> """
                Write a crisp "Tonight's Rooting Guide" broadcast desk briefing (250-350 words).
                Include:
                1. A sharp broadcast title on line 1 (no markdown hashtags).
                2. "Marquee Head-to-Head Matchups": highlight games where two drafted managers clash.
                3. "Must-Have Wins Tonight": which managers stand to gain the biggest boost or close the gap in the standings tonight.
                4. "Upset Alert": one underdog drafted team to watch.
            """.trimIndent()

            RecapMode.POWER_RANKINGS -> """
                Write an entertaining "2026-27 Wins League Power Rankings" column (300-420 words).
                Include:
                1. A punchy headline on line 1 (no markdown hashtags).
                2. Group managers into 3 tiers (Championship Favorites, Dark Horse Contenders, Needs a Heater) using their real 82-game projected win paces and team depth.
                3. Name one "MVP Franchise Pick" across the league so far.
            """.trimIndent()
        }

        return """
            You are the lead studio analyst for the "${league.name}" (${league.season} NBA Wins Pool), where each manager drafts NBA teams and sums their regular-season wins.
            Stay 100% grounded in the real stats provided below—do not invent fake win totals or teams not listed. Keep formatting clean plain text with short paragraphs and clear section titles (avoid markdown asterisks or hashes).

            LIVE LEAGUE STANDINGS:
            $standingsBlock

            TODAY'S NBA SLATE & MANAGER IMPACT:
            $gamesBlock

            ASSIGNMENT:
            $taskDirective
        """.trimIndent()
    }
}
