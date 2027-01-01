package com.bshehhe.wantmatch.data

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class AppData(
    val products: List<Product>,
    val history: List<MatchRecord>,
    val theme: ThemeMode,
    val tournament: TournamentState? = null
)

class WantMatchRepository(private val preferences: SharedPreferences) {
    fun load(): AppData {
        val raw = preferences.getString("app_data", null)
            ?: preferences.getString("products", "[]")
            ?: "[]"
        return runCatching {
            val root = JSONObject(raw)
            val products = decodeProducts(root.optJSONArray("products") ?: JSONArray())
            val history = decodeHistory(root.optJSONArray("history") ?: JSONArray())
            val theme = runCatching { ThemeMode.valueOf(root.optString("theme", "SYSTEM")) }
                .getOrDefault(ThemeMode.SYSTEM)
            val tournament = root.optJSONObject("tournament")?.let(::decodeTournament)
            AppData(products, history, theme, tournament)
        }.getOrElse {
            val legacy = runCatching { decodeProducts(JSONArray(raw)) }.getOrDefault(emptyList())
            AppData(legacy, emptyList(), ThemeMode.SYSTEM)
        }
    }

    fun save(data: AppData) {
        val root = JSONObject()
            .put("products", JSONArray().apply {
                data.products.forEach { p ->
                    put(JSONObject().put("id", p.id).put("name", p.name)
                        .put("price", p.price).put("note", p.note)
                        .put("wins", p.wins).put("losses", p.losses))
                }
            })
            .put("history", JSONArray().apply {
                data.history.forEach { h ->
                    put(JSONObject().put("id", h.id).put("winnerId", h.winnerId)
                        .put("loserId", h.loserId).put("winnerName", h.winnerName)
                        .put("loserName", h.loserName).put("timestamp", h.timestamp))
                }
            })
            .put("theme", data.theme.name)
        data.tournament?.let { root.put("tournament", encodeTournament(it)) }
        preferences.edit().putString("app_data", root.toString()).apply()
    }

    private fun encodeTournament(t: TournamentState) = JSONObject()
        .put("id", t.id)
        .put("participants", JSONArray().apply { t.participants.forEach { put(it) } })
        .put("rounds", JSONArray().apply {
            t.rounds.forEach { round ->
                put(JSONArray().apply {
                    round.forEach { match ->
                        put(JSONObject().put("aId", match.aId)
                            .put("bId", match.bId ?: JSONObject.NULL)
                            .put("winnerId", match.winnerId ?: JSONObject.NULL))
                    }
                })
            }
        })
        .put("currentRound", t.currentRound)
        .put("currentMatch", t.currentMatch)
        .put("championId", t.championId ?: JSONObject.NULL)
        .put("createdAt", t.createdAt)
        .put("mode", t.mode.name)
        .put("maxRounds", t.maxRounds ?: JSONObject.NULL)
        .put("decisions", JSONArray().apply {
            t.decisions.forEach { d ->
                put(JSONObject().put("roundIndex", d.roundIndex)
                    .put("matchIndex", d.matchIndex).put("winnerId", d.winnerId))
            }
        })

    private fun decodeTournament(o: JSONObject): TournamentState? = runCatching {
        val participantsArray = o.optJSONArray("participants") ?: JSONArray()
        val participants = (0 until participantsArray.length()).map { participantsArray.getLong(it) }
        val roundsArray = o.optJSONArray("rounds") ?: JSONArray()
        val rounds = (0 until roundsArray.length()).map { r ->
            val matches = roundsArray.getJSONArray(r)
            (0 until matches.length()).map { m ->
                val item = matches.getJSONObject(m)
                val b = item.opt("bId").takeUnless { it == null || it == JSONObject.NULL }?.toString()?.toLongOrNull()
                val winner = item.opt("winnerId").takeUnless { it == null || it == JSONObject.NULL }?.toString()?.toLongOrNull()
                TournamentMatch(item.getLong("aId"), b, winner)
            }
        }
        val decisionsArray = o.optJSONArray("decisions") ?: JSONArray()
        val decisions = (0 until decisionsArray.length()).map { i ->
            val d = decisionsArray.getJSONObject(i)
            TournamentDecision(d.getInt("roundIndex"), d.getInt("matchIndex"), d.getLong("winnerId"))
        }
        if (participants.size < 2 || rounds.isEmpty()) return@runCatching null
        TournamentState(
            id = o.optLong("id"), participants = participants, rounds = rounds,
            currentRound = o.optInt("currentRound").coerceIn(0, rounds.lastIndex),
            currentMatch = o.optInt("currentMatch").coerceAtLeast(0),
            championId = o.opt("championId").takeUnless { it == null || it == JSONObject.NULL }?.toString()?.toLongOrNull(),
            createdAt = o.optLong("createdAt"),
            decisions = decisions,
            mode = runCatching {
                TournamentMode.valueOf(o.optString("mode", "CLASSIC"))
            }.getOrDefault(TournamentMode.CLASSIC),
            maxRounds = if (o.isNull("maxRounds")) null else o.optInt("maxRounds").coerceAtLeast(1)
        )
    }.getOrNull()

    private fun decodeProducts(array: JSONArray): List<Product> =
        (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val name = o.optString("name").trim()
            if (name.isBlank()) return@mapNotNull null
            Product(o.optLong("id", i.toLong() + 1L), name, o.optString("price"),
                o.optString("note"), o.optInt("wins").coerceAtLeast(0),
                o.optInt("losses").coerceAtLeast(0))
        }

    private fun decodeHistory(array: JSONArray): List<MatchRecord> =
        (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            MatchRecord(o.optLong("id"), o.optLong("winnerId"), o.optLong("loserId"),
                o.optString("winnerName"), o.optString("loserName"), o.optLong("timestamp"))
        }
}
