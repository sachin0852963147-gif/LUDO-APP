package com.aistudio.ludoroyale.userpanel

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.ludoroyale.backend.game.LudoColor
import com.aistudio.ludoroyale.backend.game.LudoGameEngine
import com.aistudio.ludoroyale.backend.game.LudoGameState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private fun LudoColor.toComposeColor(): Color = when (this) {
    LudoColor.RED -> Color(0xFFE53935)
    LudoColor.GREEN -> Color(0xFF00C853)
    LudoColor.YELLOW -> Color(0xFFFFB300)
    LudoColor.BLUE -> Color(0xFF1E88E5)
}

@Composable
fun LudoBoardScreen(
    gameState: LudoGameState,
    onRollDice: () -> Unit,
    onMoveToken: (Int) -> Unit,
    onExitGame: (forfeitIfInProgress: Boolean) -> Unit
) {
    var showLeaveDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (gameState.winner != null) {
            onExitGame(false)
        } else {
            showLeaveDialog = true
        }
    }

    val isHumanTurn = gameState.currentTurnColor == LudoColor.RED && gameState.winner == null
    val diceScale by animateFloatAsState(
        targetValue = if (gameState.awaitingMove) 1.08f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "dice_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A191C))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (gameState.winner != null) onExitGame(false) else showLeaveDialog = true
                        },
                        modifier = Modifier.testTag("ludo_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Leave match",
                            tint = Color.White
                        )
                    }
                    Column {
                        Text(
                            text = gameState.tableName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (gameState.prizePoolRupees > 0) {
                                "Entry ₹${gameState.entryFeeRupees} • Prize ₹${gameState.prizePoolRupees}"
                            } else {
                                "Free Practice Match"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF5B82E)
                        )
                    }
                }

                Surface(
                    color = gameState.currentTurnColor.toComposeColor().copy(alpha = 0.22f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = gameState.currentTurnColor.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = gameState.currentTurnColor.toComposeColor(),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Status Banner
            Surface(
                color = Color(0xFF132A2F),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = gameState.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    modifier = Modifier
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("ludo_status_text")
                )
            }

            // 15x15 Ludo Board Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(2.dp, Color(0xFFF5B82E), RoundedCornerShape(16.dp))
                    .background(Color(0xFFF8FAFC))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(gameState.tokens, gameState.movableTokenIndices, isHumanTurn, gameState.awaitingMove) {
                            detectTapGestures { offset ->
                                if (!isHumanTurn || !gameState.awaitingMove) return@detectTapGestures
                                val cellSize = size.width / 15f
                                val tappedToken = gameState.tokens
                                    .filter { it.color == LudoColor.RED && it.index in gameState.movableTokenIndices }
                                    .minByOrNull { token ->
                                        val (rowF, colF) = LudoGameEngine.tokenBoardPosition(token)
                                        val cx = colF * cellSize
                                        val cy = rowF * cellSize
                                        hypot(offset.x - cx, offset.y - cy)
                                    }
                                if (tappedToken != null) {
                                    val (rowF, colF) = LudoGameEngine.tokenBoardPosition(tappedToken)
                                    val dist = hypot(offset.x - colF * cellSize, offset.y - rowF * cellSize)
                                    if (dist <= cellSize * 1.35f) {
                                        onMoveToken(tappedToken.index)
                                    }
                                }
                            }
                        }
                ) {
                    drawLudoBoard()
                    drawTokens(gameState, isHumanTurn)
                }
            }

            // Interactive Dice & Token Quick-Controls
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF132A2F)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Tactile Dice
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .scale(diceScale)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isHumanTurn && !gameState.awaitingMove) Color(0xFFF5B82E)
                                else Color(0xFF23424A)
                            )
                            .clickable(enabled = isHumanTurn && !gameState.awaitingMove) {
                                onRollDice()
                            }
                            .testTag("ludo_roll_dice_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        DicePips(
                            value = gameState.diceValue ?: 6,
                            pipColor = if (isHumanTurn && !gameState.awaitingMove) Color(0xFF0A191C) else Color.White
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when {
                                gameState.winner != null -> "Match Complete"
                                isHumanTurn && !gameState.awaitingMove -> "Tap Dice to Roll"
                                isHumanTurn && gameState.awaitingMove -> "Select Token (Rolled ${gameState.diceValue})"
                                else -> "${gameState.currentTurnColor.displayName} thinking..."
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        // Quick token buttons for 48dp accessible tap targets
                        if (isHumanTurn && gameState.awaitingMove) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                gameState.movableTokenIndices.sorted().forEach { idx ->
                                    Surface(
                                        color = LudoColor.RED.toComposeColor(),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clickable { onMoveToken(idx) }
                                            .testTag("move_token_btn_$idx")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "P${idx + 1}",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            val finishedRed = gameState.tokens.count { it.color == LudoColor.RED && it.isFinished }
                            Text(
                                text = "Your tokens home: $finishedRed / 4 • Turns: ${gameState.turnsPlayed}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }

            // Win/Loss Card
            if (gameState.winner != null) {
                val userWon = gameState.winner == LudoColor.RED
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (userWon) Color(0xFF113B2D) else Color(0xFF3E1C22)
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Match Result",
                            tint = Color(0xFFF5B82E),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (userWon) "You Won the Match!" else "${gameState.winner?.displayName.orEmpty()} Won",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        if (userWon && gameState.prizePoolRupees > 0) {
                            Text(
                                text = "₹${gameState.prizePoolRupees} credited to your Wallet!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF6EE7B7)
                            )
                        }
                        Button(
                            onClick = { onExitGame(false) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF5B82E),
                                contentColor = Color(0xFF0A191C)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ludo_finish_return_button")
                        ) {
                            Text("Back to Lobby", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Leave Match?") },
            text = {
                Text(
                    if (gameState.entryFeeRupees > 0) {
                        "Leaving an active paid match forfeits your ₹${gameState.entryFeeRupees} entry fee."
                    } else {
                        "Leave this practice match and return to the lobby?"
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLeaveDialog = false
                    onExitGame(true)
                }) {
                    Text("Leave Match", color = Color(0xFFEF4444))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text("Resume")
                }
            }
        )
    }
}

@Composable
private fun DicePips(value: Int, pipColor: Color) {
    Canvas(modifier = Modifier.size(42.dp)) {
        val r = size.minDimension * 0.11f
        val left = size.width * 0.24f
        val midX = size.width * 0.5f
        val right = size.width * 0.76f
        val top = size.height * 0.24f
        val midY = size.height * 0.5f
        val bottom = size.height * 0.76f

        val dots = when (value) {
            1 -> listOf(Offset(midX, midY))
            2 -> listOf(Offset(left, top), Offset(right, bottom))
            3 -> listOf(Offset(left, top), Offset(midX, midY), Offset(right, bottom))
            4 -> listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
            5 -> listOf(
                Offset(left, top), Offset(right, top),
                Offset(midX, midY),
                Offset(left, bottom), Offset(right, bottom)
            )
            else -> listOf(
                Offset(left, top), Offset(right, top),
                Offset(left, midY), Offset(right, midY),
                Offset(left, bottom), Offset(right, bottom)
            )
        }
        dots.forEach { pos -> drawCircle(color = pipColor, radius = r, center = pos) }
    }
}

private fun DrawScope.drawLudoBoard() {
    val cell = size.width / 15f
    val borderColor = Color(0xFFCBD5E1)

    // Draw 15x15 base grid cells
    for (r in 0 until 15) {
        for (c in 0 until 15) {
            drawRect(
                color = Color.White,
                topLeft = Offset(c * cell, r * cell),
                size = Size(cell, cell)
            )
            drawRect(
                color = borderColor,
                topLeft = Offset(c * cell, r * cell),
                size = Size(cell, cell),
                style = Stroke(width = 1f)
            )
        }
    }

    // 4 Home Yards (6x6)
    drawYard(0, 0, cell, LudoColor.GREEN.toComposeColor())
    drawYard(0, 9, cell, LudoColor.YELLOW.toComposeColor())
    drawYard(9, 0, cell, LudoColor.RED.toComposeColor())
    drawYard(9, 9, cell, LudoColor.BLUE.toComposeColor())

    // Colored Home Stretches + Start Squares
    LudoGameEngine.HOME_STRETCH_COORDS.forEach { (color, coords) ->
        val cColor = color.toComposeColor()
        coords.forEach { coord ->
            drawRect(
                color = cColor.copy(alpha = 0.85f),
                topLeft = Offset(coord.col * cell, coord.row * cell),
                size = Size(cell, cell)
            )
            drawRect(
                color = Color.White.copy(alpha = 0.6f),
                topLeft = Offset(coord.col * cell, coord.row * cell),
                size = Size(cell, cell),
                style = Stroke(width = 1.5f)
            )
        }
        val startCoord = LudoGameEngine.OUTER_TRACK_COORDS[color.startTrackIndex]
        drawRect(
            color = cColor,
            topLeft = Offset(startCoord.col * cell, startCoord.row * cell),
            size = Size(cell, cell)
        )
    }

    // Safe Stars
    LudoGameEngine.SAFE_TRACK_INDICES.forEach { idx ->
        val coord = LudoGameEngine.OUTER_TRACK_COORDS[idx]
        val isColoredStart = idx in setOf(0, 13, 26, 39)
        if (!isColoredStart) {
            drawRect(
                color = Color(0xFFE2E8F0),
                topLeft = Offset(coord.col * cell, coord.row * cell),
                size = Size(cell, cell)
            )
        }
        drawStar(
            center = Offset((coord.col + 0.5f) * cell, (coord.row + 0.5f) * cell),
            outerRadius = cell * 0.34f,
            color = if (isColoredStart) Color.White else Color(0xFF475569)
        )
    }

    // Center 3x3 Home Triangles
    val left = 6f * cell
    val top = 6f * cell
    val right = 9f * cell
    val bottom = 9f * cell
    val midX = 7.5f * cell
    val midY = 7.5f * cell

    drawTriangle(Offset(left, top), Offset(right, top), Offset(midX, midY), LudoColor.YELLOW.toComposeColor())
    drawTriangle(Offset(right, top), Offset(right, bottom), Offset(midX, midY), LudoColor.BLUE.toComposeColor())
    drawTriangle(Offset(left, bottom), Offset(right, bottom), Offset(midX, midY), LudoColor.RED.toComposeColor())
    drawTriangle(Offset(left, top), Offset(left, bottom), Offset(midX, midY), LudoColor.GREEN.toComposeColor())
}

private fun DrawScope.drawYard(startRow: Int, startCol: Int, cell: Float, color: Color) {
    drawRect(
        color = color,
        topLeft = Offset(startCol * cell, startRow * cell),
        size = Size(6f * cell, 6f * cell)
    )
    drawRect(
        color = Color.White,
        topLeft = Offset((startCol + 0.9f) * cell, (startRow + 0.9f) * cell),
        size = Size(4.2f * cell, 4.2f * cell)
    )
    val offsets = listOf(1.8f to 1.8f, 1.8f to 3.7f, 3.7f to 1.8f, 3.7f to 3.7f)
    offsets.forEach { (rOff, cOff) ->
        drawCircle(
            color = color.copy(alpha = 0.25f),
            radius = cell * 0.52f,
            center = Offset((startCol + cOff) * cell, (startRow + rOff) * cell)
        )
        drawCircle(
            color = color,
            radius = cell * 0.52f,
            center = Offset((startCol + cOff) * cell, (startRow + rOff) * cell),
            style = Stroke(width = 2.5f)
        )
    }
}

private fun DrawScope.drawTriangle(p1: Offset, p2: Offset, p3: Offset, color: Color) {
    val path = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        close()
    }
    drawPath(path = path, color = color)
    drawPath(path = path, color = Color.White, style = Stroke(width = 2f))
}

private fun DrawScope.drawStar(center: Offset, outerRadius: Float, color: Color) {
    val innerRadius = outerRadius * 0.45f
    val path = Path()
    for (i in 0 until 10) {
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

private fun DrawScope.drawTokens(state: LudoGameState, isHumanTurn: Boolean) {
    val cell = size.width / 15f
    val grouped = state.tokens.groupBy { LudoGameEngine.tokenBoardPosition(it) }

    grouped.forEach { (pos, stack) ->
        val (rowF, colF) = pos
        stack.forEachIndexed { stackIdx, token ->
            val spread = if (stack.size > 1) {
                val angle = (stackIdx.toFloat() / stack.size) * 2f * PI.toFloat()
                Offset(cos(angle) * cell * 0.16f, sin(angle) * cell * 0.16f)
            } else {
                Offset.Zero
            }
            val center = Offset(colF * cell + spread.x, rowF * cell + spread.y)
            val radius = if (stack.size > 1) cell * 0.30f else cell * 0.37f
            val isMovable = isHumanTurn && state.awaitingMove &&
                token.color == LudoColor.RED && token.index in state.movableTokenIndices

            if (isMovable) {
                drawCircle(
                    color = Color(0xFF0F172A),
                    radius = radius + 6f,
                    center = center
                )
                drawCircle(
                    color = Color(0xFFF5B82E),
                    radius = radius + 4f,
                    center = center,
                    style = Stroke(width = 4f)
                )
            }
            drawCircle(
                color = Color.White,
                radius = radius,
                center = center
            )
            drawCircle(
                color = token.color.toComposeColor(),
                radius = radius * 0.78f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = radius * 0.25f,
                center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f)
            )
        }
    }
}
