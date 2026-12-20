package com.rummy.classic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.rummy.classic.ui.theme.GoldAccent
import com.rummy.classic.ui.theme.TableFeltDark
import com.rummy.classic.ui.theme.TableGreen

@Composable
fun LobbyScreen(
    isConnected: Boolean,
    playerName: String,
    errorBanner: String?,
    onPlayerNameChange: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit
) {
    var roomCodeInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TableFeltDark)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "INDIAN CLASSIC RUMMY",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = GoldAccent,
            letterSpacing = 2.sp
        )
        Text(
            text = if (isConnected) "Online • Max 4 Players • Voice & Chat" else "Connecting to server...",
            color = if (isConnected) Color(0xFFA7F3D0) else Color(0xFFFDE68A),
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = TableGreen),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.width(440.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = playerName,
                    onValueChange = onPlayerNameChange,
                    label = { Text("Your Name") },
                    singleLine = true,
                    modifier = Modifier.width(400.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = roomCodeInput,
                        onValueChange = { roomCodeInput = it.uppercase().take(6) },
                        label = { Text("Room Code") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onJoinRoom(roomCodeInput) },
                        enabled = isConnected && roomCodeInput.length >= 4,
                        modifier = Modifier.height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                    ) {
                        Text("Join Room", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = onCreateRoom,
                    enabled = isConnected,
                    modifier = Modifier
                        .width(400.dp)
                        .height(48.dp)
                ) {
                    Text("Create New Room (Up to 4 Players)", color = GoldAccent)
                }

                if (!errorBanner.isNullOrBlank()) {
                    Text(text = errorBanner, color = Color(0xFFFFAB91), fontSize = 12.sp)
                }
            }
        }
    }
}
