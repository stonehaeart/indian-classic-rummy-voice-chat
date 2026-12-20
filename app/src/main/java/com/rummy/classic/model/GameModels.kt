package com.rummy.classic.model

enum class GamePhase {
    LOBBY,
    WAITING,
    PLAYING,
    ROUND_OVER
}

data class PlayerSummary(
    val id: String,
    val name: String,
    val seatIndex: Int,
    val cardCount: Int,
    val score: Int,
    val isHost: Boolean,
    val hasDropped: Boolean,
    val isConnected: Boolean,
    val isMuted: Boolean = false
)

data class RoomState(
    val roomCode: String = "",
    val phase: GamePhase = GamePhase.LOBBY,
    val maxPlayers: Int = 4,
    val hostId: String = "",
    val players: List<PlayerSummary> = emptyList(),
    val currentTurnPlayerId: String = "",
    val wildJoker: Card? = null,
    val topDiscard: Card? = null,
    val closedDeckCount: Int = 0,
    val hasDrawnThisTurn: Boolean = false,
    val winnerName: String? = null,
    val roundMessage: String? = null
)

data class MeldResult(
    val isPureSequence: Boolean,
    val isImpureSequence: Boolean,
    val isSet: Boolean,
    val isValid: Boolean
)

data class HandValidation(
    val isWinningHand: Boolean,
    val pureSequenceCount: Int,
    val totalSequenceCount: Int,
    val penaltyPoints: Int,
    val reason: String
)
