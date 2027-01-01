package com.bshehhe.wantmatch.data

data class Product(
    val id: Long,
    val name: String,
    val price: String = "",
    val note: String = "",
    val wins: Int = 0,
    val losses: Int = 0
) {
    val score: Int get() = wins - losses
    val comparisons: Int get() = wins + losses
}

data class MatchRecord(
    val id: Long,
    val winnerId: Long,
    val loserId: Long,
    val winnerName: String,
    val loserName: String,
    val timestamp: Long
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }
