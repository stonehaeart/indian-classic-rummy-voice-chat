package com.rummy.classic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rummy.classic.model.GamePhase
import com.rummy.classic.ui.components.PlayingCardView
import com.rummy.classic.ui.theme.GoldAccent
import com.rummy.classic.ui.theme.TableFeltDark
import com.rummy.classic.ui.theme.TableGreen
import com.rummy.classic.viewmodel.RummyUiState

@Composable
fun GameTableScreen(
    uiState: RummyUiState,
    onStartGame: () -> Unit,
    onDrawClosed: () -> Unit,
    onDrawOpen: () -> Unit,
    onToggleCard: (String) -> Unit,
    onDiscard: () -> Unit,
    onSort: () -> Unit,
    onDeclare: () -> Unit,
    onDrop: () -> Unit,
    onToggleMute: () -> Unit,
    onSendChat: (String) -> Unit
) {
    var showChat by remember { mutableStateOf(false) }
    var chatDraft by remember { mutableStateOf("") }

    val room = uiState.room
    val isMyTurn = room.currentTurnPlayerId == uiState.myPlayerId
    val isHost = room.hostId == uiState.myPlayerId

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(TableFeltDark)
    ) {
        // Main Table Area
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Room Code, Players, Voice Controls & Chat toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = TableGreen, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "ROOM: ${room.roomCode}",
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            fontSize = 13.sp
                        )
                    }
                    Text(
                        text = "${room.players.size}/${room.maxPlayers} Players",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    room.players.forEach { p ->
                        val active = p.id == room.currentTurnPlayerId && room.phase == GamePhase.PLAYING
                        Surface(
                            color = if (active) GoldAccent else TableGreen,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${p.name} (${p.cardCount})${if (p.isMuted) " 🔇" else " 🎙"}",
                                color = if (active) Color.Black else Color.White,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleMute) {
                        Icon(
                            imageVector = if (uiState.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = "Toggle Microphone",
                            tint = if (uiState.isMuted) Color(0xFFFF8A80) else Color(0xFF69F0AE)
                        )
                    }
                    IconButton(onClick = { showChat = !showChat }) {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = "Toggle Chat",
                            tint = GoldAccent
                        )
                    }
                }
            }

            // Center Deck Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(TableGreen, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                when (room.phase) {
                    GamePhase.WAITING -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Share code ${room.roomCode} with friends (max 4)",
                                color = Color.White,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            if (isHost && room.players.size >= 2) {
                                Button(
                                    onClick = onStartGame,
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                                ) {
                                    Text("Start Game", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Text(
                                    text = if (room.players.size < 2) "Waiting for at least 2 players..." else "Waiting for host to start...",
                                    color = Color(0xFFD1FAE5),
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                    GamePhase.ROUND_OVER -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Round Over! Winner: ${room.winnerName ?: "—"}",
                                color = GoldAccent,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            room.roundMessage?.let {
                                Text(text = it, color = Color.White, fontSize = 13.sp)
                            }
                            if (isHost) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = onStartGame,
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                                ) {
                                    Text("Play Next Round", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    else -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Closed Deck
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable(enabled = isMyTurn && !room.hasDrawnThisTurn) {
                                    onDrawClosed()
                                }
                            ) {
                                Surface(
                                    color = Color(0xFF1E3A8A),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .width(56.dp)
                                        .height(82.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("${room.closedDeckCount}", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text("Closed", color = Color.White, fontSize = 11.sp)
                            }

                            // Wild Joker
                            room.wildJoker?.let { joker ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    PlayingCardView(card = joker, wildRank = joker.rank)
                                    Text("Wild Joker", color = GoldAccent, fontSize = 11.sp)
                                }
                            }

                            // Open Deck (Top Discard)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                room.topDiscard?.let { discard ->
                                    PlayingCardView(
                                        card = discard,
                                        wildRank = room.wildJoker?.rank,
                                        onClick = if (isMyTurn && !room.hasDrawnThisTurn) onDrawOpen else null
                                    )
                                }
                                Text("Open", color = Color.White, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // Bottom Hand + Actions
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    uiState.hand.forEach { card ->
                        PlayingCardView(
                            card = card,
                            wildRank = room.wildJoker?.rank,
                            isSelected = uiState.selectedCardIds.contains(card.id),
                            onClick = { onToggleCard(card.id) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!uiState.errorBanner.isNullOrBlank()) {
                        Text(
                            text = uiState.errorBanner,
                            color = Color(0xFFFFAB91),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Text(
                            text = if (isMyTurn) {
                                if (room.hasDrawnThisTurn) "Your turn: Discard 1 card or Declare" else "Your turn: Draw from Closed or Open deck"
                            } else "Waiting for opponent's turn...",
                            color = if (isMyTurn) GoldAccent else Color(0xFFD1FAE5),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedButton(onClick = onSort) { Text("Sort", fontSize = 12.sp) }
                    OutlinedButton(onClick = onDrop, enabled = room.phase == GamePhase.PLAYING) {
                        Text("Drop", fontSize = 12.sp, color = Color(0xFFFF8A80))
                    }
                    Button(
                        onClick = onDiscard,
                        enabled = isMyTurn && room.hasDrawnThisTurn,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                    ) {
                        Text("Discard", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onDeclare,
                        enabled = isMyTurn && room.hasDrawnThisTurn,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Text("Declare", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Slide-in Chat Drawer
        if (showChat) {
            Column(
                modifier = Modifier
                    .width(240.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF0A241C))
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Table Chat", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(uiState.chatMessages) { msg ->
                        Column {
                            Text(
                                text = msg.senderName,
                                color = GoldAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(text = msg.text, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = chatDraft,
                        onValueChange = { chatDraft = it },
                        placeholder = { Text("Talk...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        onSendChat(chatDraft)
                        chatDraft = ""
                    }) {
                        Icon(Icons.Default.Send, contentDescription = "Send", tint = GoldAccent)
                    }
                }
            }
        }
    }
}
