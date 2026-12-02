package com.aistudio.ludoroyale.backend.game

import kotlin.random.Random

enum class LudoColor(
    val displayName: String,
    val startTrackIndex: Int
) {
    RED("You (Red)", 0),
    GREEN("Emerald Bot", 13),
    YELLOW("Gold Bot", 26),
    BLUE("Sapphire Bot", 39)
}

enum class LudoMatchMode(val label: String, val colors: List<LudoColor>) {
    ONE_VS_ONE("1v1 Quick Match", listOf(LudoColor.RED, LudoColor.YELLOW)),
    FOUR_PLAYER("4P Classic Royale", listOf(LudoColor.RED, LudoColor.GREEN, LudoColor.YELLOW, LudoColor.BLUE))
}

data class LudoToken(
    val color: LudoColor,
    val index: Int,
    /**
     * -1 = In base yard
     * 0..50 = On 52-cell shared outer track
     * 51..55 = On player's colored home stretch
     * 56 = Finished in center home
     */
    val progress: Int = -1
) {
    val isInBase: Boolean get() = progress == -1
    val isFinished: Boolean get() = progress == 56
}

data class BoardCoord(val row: Int, val col: Int)

data class LudoGameState(
    val matchId: Long = 0L,
    val tableName: String = "Practice Table",
    val mode: LudoMatchMode = LudoMatchMode.ONE_VS_ONE,
    val entryFeeRupees: Long = 0L,
    val prizePoolRupees: Long = 0L,
    val tokens: List<LudoToken> = emptyList(),
    val activeColors: List<LudoColor> = LudoMatchMode.ONE_VS_ONE.colors,
    val currentTurnIndex: Int = 0,
    val diceValue: Int? = null,
    val awaitingMove: Boolean = false,
    val consecutiveSixes: Int = 0,
    val movableTokenIndices: Set<Int> = emptySet(),
    val turnsPlayed: Int = 0,
    val statusMessage: String = "Roll the dice to begin!",
    val winner: LudoColor? = null
) {
    val currentTurnColor: LudoColor get() = activeColors[currentTurnIndex % activeColors.size]
}

object LudoGameEngine {

    val SAFE_TRACK_INDICES = setOf(0, 8, 13, 21, 26, 34, 39, 47)

    val OUTER_TRACK_COORDS: List<BoardCoord> = listOf(
        // Red exit upward (0..4)
        BoardCoord(13, 6), BoardCoord(12, 6), BoardCoord(11, 6), BoardCoord(10, 6), BoardCoord(9, 6),
        // Left arm bottom row going left (5..10)
        BoardCoord(8, 5), BoardCoord(8, 4), BoardCoord(8, 3), BoardCoord(8, 2), BoardCoord(8, 1), BoardCoord(8, 0),
        // Left turn up (11..12)
        BoardCoord(7, 0), BoardCoord(6, 0),
        // Left arm top row going right (13..17)
        BoardCoord(6, 1), BoardCoord(6, 2), BoardCoord(6, 3), BoardCoord(6, 4), BoardCoord(6, 5),
        // Top arm left col going up (18..23)
        BoardCoord(5, 6), BoardCoord(4, 6), BoardCoord(3, 6), BoardCoord(2, 6), BoardCoord(1, 6), BoardCoord(0, 6),
        // Top turn right (24..25)
        BoardCoord(0, 7), BoardCoord(0, 8),
        // Top arm right col going down (26..30)
        BoardCoord(1, 8), BoardCoord(2, 8), BoardCoord(3, 8), BoardCoord(4, 8), BoardCoord(5, 8),
        // Right arm top row going right (31..36)
        BoardCoord(6, 9), BoardCoord(6, 10), BoardCoord(6, 11), BoardCoord(6, 12), BoardCoord(6, 13), BoardCoord(6, 14),
        // Right turn down (37..38)
        BoardCoord(7, 14), BoardCoord(8, 14),
        // Right arm bottom row going left (39..43)
        BoardCoord(8, 13), BoardCoord(8, 12), BoardCoord(8, 11), BoardCoord(8, 10), BoardCoord(8, 9),
        // Bottom arm right col going down (44..49)
        BoardCoord(9, 8), BoardCoord(10, 8), BoardCoord(11, 8), BoardCoord(12, 8), BoardCoord(13, 8), BoardCoord(14, 8),
        // Bottom turn left (50..51)
        BoardCoord(14, 7), BoardCoord(14, 6)
    )

    val HOME_STRETCH_COORDS: Map<LudoColor, List<BoardCoord>> = mapOf(
        LudoColor.RED to listOf(
            BoardCoord(13, 7), BoardCoord(12, 7), BoardCoord(11, 7), BoardCoord(10, 7), BoardCoord(9, 7)
        ),
        LudoColor.GREEN to listOf(
            BoardCoord(7, 1), BoardCoord(7, 2), BoardCoord(7, 3), BoardCoord(7, 4), BoardCoord(7, 5)
        ),
        LudoColor.YELLOW to listOf(
            BoardCoord(1, 7), BoardCoord(2, 7), BoardCoord(3, 7), BoardCoord(4, 7), BoardCoord(5, 7)
        ),
        LudoColor.BLUE to listOf(
            BoardCoord(7, 13), BoardCoord(7, 12), BoardCoord(7, 11), BoardCoord(7, 10), BoardCoord(7, 9)
        )
    )

    val BASE_YARD_COORDS: Map<LudoColor, List<Pair<Float, Float>>> = mapOf(
        LudoColor.RED to listOf(10.8f to 1.8f, 10.8f to 3.7f, 12.7f to 1.8f, 12.7f to 3.7f),
        LudoColor.GREEN to listOf(1.8f to 1.8f, 1.8f to 3.7f, 3.7f to 1.8f, 3.7f to 3.7f),
        LudoColor.YELLOW to listOf(1.8f to 10.8f, 1.8f to 12.7f, 3.7f to 10.8f, 3.7f to 12.7f),
        LudoColor.BLUE to listOf(10.8f to 10.8f, 10.8f to 12.7f, 12.7f to 10.8f, 12.7f to 12.7f)
    )

    fun createNewGame(
        matchId: Long,
        tableName: String,
        mode: LudoMatchMode,
        entryFeeRupees: Long,
        prizePoolRupees: Long
    ): LudoGameState {
        val tokens = mode.colors.flatMap { color ->
            (0 until 4).map { idx -> LudoToken(color = color, index = idx, progress = -1) }
        }
        return LudoGameState(
            matchId = matchId,
            tableName = tableName,
            mode = mode,
            entryFeeRupees = entryFeeRupees,
            prizePoolRupees = prizePoolRupees,
            tokens = tokens,
            activeColors = mode.colors,
            currentTurnIndex = 0,
            statusMessage = "Your turn! Roll the dice."
        )
    }

    fun globalTrackIndex(token: LudoToken): Int? {
        if (token.progress !in 0..50) return null
        return (token.color.startTrackIndex + token.progress) % 52
    }

    fun tokenBoardPosition(token: LudoToken): Pair<Float, Float> {
        return when {
            token.progress == -1 -> BASE_YARD_COORDS[token.color]!![token.index]
            token.progress in 0..50 -> {
                val coord = OUTER_TRACK_COORDS[globalTrackIndex(token)!!]
                (coord.row + 0.5f) to (coord.col + 0.5f)
            }
            token.progress in 51..55 -> {
                val coord = HOME_STRETCH_COORDS[token.color]!![token.progress - 51]
                (coord.row + 0.5f) to (coord.col + 0.5f)
            }
            else -> when (token.color) {
                LudoColor.RED -> 8.1f to 7.5f
                LudoColor.GREEN -> 7.5f to 6.9f
                LudoColor.YELLOW -> 6.9f to 7.5f
                LudoColor.BLUE -> 7.5f to 8.1f
            }
        }
    }

    fun rollDice(state: LudoGameState, forcedRoll: Int? = null): LudoGameState {
        if (state.winner != null || state.awaitingMove) return state
        val roll = forcedRoll ?: Random.nextInt(1, 7)
        val currentColor = state.currentTurnColor
        val newSixCount = if (roll == 6) state.consecutiveSixes + 1 else 0

        if (newSixCount >= 3) {
            val nextTurn = (state.currentTurnIndex + 1) % state.activeColors.size
            val nextColor = state.activeColors[nextTurn]
            return state.copy(
                diceValue = roll,
                awaitingMove = false,
                consecutiveSixes = 0,
                movableTokenIndices = emptySet(),
                currentTurnIndex = nextTurn,
                turnsPlayed = state.turnsPlayed + 1,
                statusMessage = "${currentColor.displayName} rolled three 6s! Turn passes to ${nextColor.displayName}."
            )
        }

        val movable = state.tokens
            .filter { it.color == currentColor && canMoveToken(it, roll) }
            .map { it.index }
            .toSet()

        if (movable.isEmpty()) {
            val nextTurn = (state.currentTurnIndex + 1) % state.activeColors.size
            val nextColor = state.activeColors[nextTurn]
            return state.copy(
                diceValue = roll,
                awaitingMove = false,
                consecutiveSixes = 0,
                movableTokenIndices = emptySet(),
                currentTurnIndex = nextTurn,
                turnsPlayed = state.turnsPlayed + 1,
                statusMessage = "${currentColor.displayName} rolled $roll — no valid moves. ${nextColor.displayName}'s turn."
            )
        }

        return state.copy(
            diceValue = roll,
            awaitingMove = true,
            consecutiveSixes = newSixCount,
            movableTokenIndices = movable,
            turnsPlayed = state.turnsPlayed + 1,
            statusMessage = if (currentColor == LudoColor.RED) {
                "Rolled $roll! Tap a highlighted token."
            } else {
                "${currentColor.displayName} rolled $roll..."
            }
        )
    }

    fun canMoveToken(token: LudoToken, dice: Int): Boolean {
        if (token.isFinished) return false
        if (token.isInBase) return dice == 6
        return token.progress + dice <= 56
    }

    fun moveToken(state: LudoGameState, tokenIndex: Int): LudoGameState {
        if (!state.awaitingMove || state.winner != null) return state
        val dice = state.diceValue ?: return state
        val currentColor = state.currentTurnColor
        if (tokenIndex !in state.movableTokenIndices) return state

        val updatedTokens = state.tokens.toMutableList()
        val movingIdx = updatedTokens.indexOfFirst { it.color == currentColor && it.index == tokenIndex }
        if (movingIdx == -1) return state

        val movingToken = updatedTokens[movingIdx]
        val nextProgress = if (movingToken.isInBase) 0 else movingToken.progress + dice
        val movedToken = movingToken.copy(progress = nextProgress)
        updatedTokens[movingIdx] = movedToken

        // Check capture on shared outer track (not in safe zones)
        var capturedAny = false
        val targetGlobal = globalTrackIndex(movedToken)
        if (targetGlobal != null && targetGlobal !in SAFE_TRACK_INDICES) {
            for (i in updatedTokens.indices) {
                val other = updatedTokens[i]
                if (other.color != currentColor && globalTrackIndex(other) == targetGlobal) {
                    updatedTokens[i] = other.copy(progress = -1)
                    capturedAny = true
                }
            }
        }

        // Check win
        val allFinished = updatedTokens.filter { it.color == currentColor }.all { it.isFinished }
        if (allFinished) {
            return state.copy(
                tokens = updatedTokens,
                awaitingMove = false,
                movableTokenIndices = emptySet(),
                winner = currentColor,
                statusMessage = if (currentColor == LudoColor.RED) {
                    "Victory! All 4 tokens reached Home!"
                } else {
                    "${currentColor.displayName} won the match!"
                }
            )
        }

        val reachedHome = movedToken.isFinished
        val bonusTurn = (dice == 6 || capturedAny || reachedHome)

        val nextTurnIndex = if (bonusTurn) {
            state.currentTurnIndex
        } else {
            (state.currentTurnIndex + 1) % state.activeColors.size
        }
        val nextColor = state.activeColors[nextTurnIndex]

        val eventMsg = when {
            capturedAny -> "${currentColor.displayName} captured an opponent & gets a bonus roll!"
            reachedHome -> "${currentColor.displayName} reached Home! Bonus roll!"
            dice == 6 -> "${currentColor.displayName} rolled 6! Roll again."
            else -> "${nextColor.displayName}'s turn."
        }

        return state.copy(
            tokens = updatedTokens,
            awaitingMove = false,
            movableTokenIndices = emptySet(),
            currentTurnIndex = nextTurnIndex,
            consecutiveSixes = if (bonusTurn) state.consecutiveSixes else 0,
            statusMessage = eventMsg
        )
    }

    fun chooseBotMove(state: LudoGameState): Int? {
        val dice = state.diceValue ?: return null
        val color = state.currentTurnColor
        val candidates = state.tokens.filter { it.color == color && it.index in state.movableTokenIndices }
        if (candidates.isEmpty()) return null

        return candidates.maxByOrNull { token ->
            val nextProgress = if (token.isInBase) 0 else token.progress + dice
            val simulated = token.copy(progress = nextProgress)
            val targetGlobal = globalTrackIndex(simulated)
            var score = nextProgress * 2
            if (nextProgress == 56) score += 250 // Finish token
            if (token.isInBase && dice == 6) score += 160 // Deploy from yard
            if (targetGlobal != null && targetGlobal !in SAFE_TRACK_INDICES) {
                val canCapture = state.tokens.any { it.color != color && globalTrackIndex(it) == targetGlobal }
                if (canCapture) score += 300 // Capture opponent!
            }
            if (targetGlobal != null && targetGlobal in SAFE_TRACK_INDICES) score += 90
            if (nextProgress in 51..55) score += 110
            score
        }?.index
    }
}
