package com.bshehhe.wantmatch.data

import kotlin.random.Random

enum class TournamentMode {
    CLASSIC,
    QUICK,
    CUSTOM
}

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
    val decisions: List<TournamentDecision> = emptyList(),
    val mode: TournamentMode = TournamentMode.CLASSIC,
    val maxRounds: Int? = null
) {
    val isComplete: Boolean
        get() {
            if (championId != null) return true
            val limit = maxRounds ?: return false
            val round = rounds.getOrNull(currentRound) ?: return false
            return currentRound >= limit - 1 && round.all { it.winnerId != null }
        }

    val finalistIds: List<Long>
        get() {
            if (!isComplete) return emptyList()
            if (championId != null) return listOf(championId)
            return rounds.getOrNull(currentRound)
                .orEmpty()
                .mapNotNull { it.winnerId }
                .distinct()
        }
}

object TournamentEngine {

    fun create(
        productIds: List<Long>,
        now: Long = System.currentTimeMillis(),
        mode: TournamentMode = TournamentMode.CLASSIC,
        customRounds: Int? = null
    ): TournamentState? {
        if (productIds.size < 2 || productIds.distinct().size != productIds.size) {
            return null
        }

        val shuffled = productIds.shuffled(Random(now))
        val maximum = ceilLog2(productIds.size)

        val limit = when (mode) {
            TournamentMode.CLASSIC -> null
            TournamentMode.QUICK -> 1
            TournamentMode.CUSTOM -> customRounds?.coerceIn(1, maximum) ?: return null
        }

        return createFromOrder(shuffled, now, mode, limit)
    }

    private fun createFromOrder(
        ids: List<Long>,
        now: Long,
        mode: TournamentMode,
        maxRounds: Int?
    ): TournamentState {
        val firstRound = if (mode == TournamentMode.CLASSIC) {
            val size = nextPowerOfTwo(ids.size)
            val byeCount = size - ids.size

            buildList {
                ids.take(byeCount).forEach { id ->
                    add(TournamentMatch(id, null, id))
                }
                ids.drop(byeCount).chunked(2).forEach { pair ->
                    add(TournamentMatch(pair[0], pair.getOrNull(1)))
                }
            }
        } else {
            ids.chunked(2).map { pair ->
                TournamentMatch(
                    aId = pair[0],
                    bId = pair.getOrNull(1),
                    winnerId = if (pair.size == 1) pair[0] else null
                )
            }
        }

        return advance(
            TournamentState(
                id = now,
                participants = ids,
                rounds = listOf(firstRound),
                currentRound = 0,
                currentMatch = 0,
                championId = null,
                createdAt = now,
                mode = mode,
                maxRounds = maxRounds
            )
        )
    }

    fun choose(state: TournamentState, winnerId: Long): TournamentState? {
        if (state.isComplete) return null

        val round = state.rounds.getOrNull(state.currentRound) ?: return null
        val match = round.getOrNull(state.currentMatch) ?: return null

        if (winnerId != match.aId && winnerId != match.bId) return null

        val updatedRounds = state.rounds.mapIndexed { roundIndex, matches ->
            if (roundIndex != state.currentRound) {
                matches
            } else {
                matches.mapIndexed { matchIndex, item ->
                    if (matchIndex == state.currentMatch) {
                        item.copy(winnerId = winnerId)
                    } else {
                        item
                    }
                }
            }
        }

        val decision = TournamentDecision(
            state.currentRound,
            state.currentMatch,
            winnerId
        )

        return advance(
            state.copy(
                rounds = updatedRounds,
                decisions = state.decisions + decision
            )
        )
    }

    fun undo(state: TournamentState): TournamentState? {
        if (state.decisions.isEmpty()) return null

        val previousDecisions = state.decisions.dropLast(1)

        var rebuilt = createFromOrder(
            state.participants,
            state.createdAt,
            state.mode,
            state.maxRounds
        )

        for (decision in previousDecisions) {
            if (rebuilt.isComplete) break

            val match = rebuilt.rounds
                .getOrNull(decision.roundIndex)
                ?.getOrNull(decision.matchIndex)
                ?: break

            if (match.winnerId != null) continue

            rebuilt = choose(rebuilt, decision.winnerId) ?: break
        }

        return rebuilt
    }

    private fun advance(input: TournamentState): TournamentState {
        var state = input

        while (true) {
            val round = state.rounds.getOrNull(state.currentRound)
                ?: return state

            val unresolved = round.indexOfFirst { it.winnerId == null }

            if (unresolved >= 0) {
                return state.copy(currentMatch = unresolved)
            }

            if (round.size == 1) {
                return state.copy(
                    championId = round.first().winnerId,
                    currentMatch = 0
                )
            }

            if (
                state.maxRounds != null &&
                state.currentRound + 1 >= state.maxRounds
            ) {
                return state.copy(currentMatch = 0)
            }

            val winners = round.mapNotNull { it.winnerId }

            val nextRound = winners.chunked(2).map { pair ->
                TournamentMatch(
                    aId = pair[0],
                    bId = pair.getOrNull(1),
                    winnerId = if (pair.size == 1) pair[0] else null
                )
            }

            state = state.copy(
                rounds = state.rounds + listOf(nextRound),
                currentRound = state.currentRound + 1,
                currentMatch = 0
            )
        }
    }

    private fun ceilLog2(value: Int): Int {
        var result = 0
        var size = 1

        while (size < value) {
            size *= 2
            result++
        }

        return result.coerceAtLeast(1)
    }

    private fun nextPowerOfTwo(value: Int): Int {
        var result = 1

        while (result < value) {
            result *= 2
        }

        return result
    }
}
