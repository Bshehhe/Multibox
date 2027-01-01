package com.bshehhe.wantmatch.data

import kotlin.random.Random

data class TournamentMatch(
    val aId: Long,
    val bId: Long?,
    val winnerId: Long? = null
)

data class TournamentDecision(
    val roundIndex: Int,
    val matchIndex: Int,
    val winnerId: Long
)

data class TournamentState(
    val id: Long,
    val participants: List<Long>,
    val rounds: List<List<TournamentMatch>>,
    val currentRound: Int,
    val currentMatch: Int,
    val championId: Long?,
    val createdAt: Long,
    val decisions: List<TournamentDecision> = emptyList()
) {
    val isComplete: Boolean get() = championId != null
}

object TournamentEngine {
    fun create(productIds: List<Long>, now: Long = System.currentTimeMillis()): TournamentState? {
        if (productIds.size < 2 || productIds.distinct().size != productIds.size) return null
        val shuffled = productIds.shuffled(Random(now))
        return createFromOrder(shuffled, now)
    }

    private fun createFromOrder(ids: List<Long>, now: Long): TournamentState {
        val size = nextPowerOfTwo(ids.size)
        val byeCount = size - ids.size
        val firstRound = buildList {
            ids.take(byeCount).forEach { id -> add(TournamentMatch(id, null, id)) }
            ids.drop(byeCount).chunked(2).forEach { pair ->
                add(TournamentMatch(pair[0], pair.getOrNull(1)))
            }
        }
        return advance(TournamentState(
            id = now,
            participants = ids,
            rounds = listOf(firstRound),
            currentRound = 0,
            currentMatch = 0,
            championId = null,
            createdAt = now
        ))
    }

    fun choose(state: TournamentState, winnerId: Long): TournamentState? {
        if (state.isComplete) return null
        val round = state.rounds.getOrNull(state.currentRound) ?: return null
        val match = round.getOrNull(state.currentMatch) ?: return null
        if (winnerId != match.aId && winnerId != match.bId) return null
        val updatedRounds = state.rounds.mapIndexed { r, matches ->
            if (r != state.currentRound) matches else matches.mapIndexed { m, item ->
                if (m == state.currentMatch) item.copy(winnerId = winnerId) else item
            }
        }
        val decision = TournamentDecision(state.currentRound, state.currentMatch, winnerId)
        return advance(state.copy(rounds = updatedRounds, decisions = state.decisions + decision))
    }

    fun undo(state: TournamentState): TournamentState? {
        if (state.decisions.isEmpty()) return null
        val previousDecisions = state.decisions.dropLast(1)
        var rebuilt = createFromOrder(state.participants, state.createdAt)
        for (decision in previousDecisions) {
            val match = rebuilt.rounds.getOrNull(decision.roundIndex)?.getOrNull(decision.matchIndex)
                ?: break
            if (match.winnerId != null) continue
            rebuilt = choose(rebuilt, decision.winnerId) ?: break
        }
        return rebuilt
    }

    private fun advance(input: TournamentState): TournamentState {
        var state = input
        while (!state.isComplete) {
            val round = state.rounds[state.currentRound]
            val unresolved = round.indexOfFirst { it.winnerId == null }
            if (unresolved >= 0) return state.copy(currentMatch = unresolved)

            if (round.size == 1) {
                return state.copy(championId = round.first().winnerId, currentMatch = 0)
            }

            val winners = round.mapNotNull { it.winnerId }
            val nextRound = winners.chunked(2).map { pair ->
                val a = pair[0]
                val b = pair.getOrNull(1)
                TournamentMatch(a, b, if (b == null) a else null)
            }
            state = state.copy(
                rounds = state.rounds + listOf(nextRound),
                currentRound = state.currentRound + 1,
                currentMatch = 0
            )
        }
        return state
    }

    private fun nextPowerOfTwo(value: Int): Int {
        var result = 1
        while (result < value) result *= 2
        return result
    }
}
