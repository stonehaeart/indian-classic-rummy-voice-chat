package com.rummy.classic

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.rummy.classic.model.GamePhase
import com.rummy.classic.ui.screens.GameTableScreen
import com.rummy.classic.ui.screens.LobbyScreen
import com.rummy.classic.ui.theme.IndianClassicRummyTheme
import com.rummy.classic.viewmodel.RummyViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: RummyViewModel by viewModels()

    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onVoicePermissionResult(granted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestAudioPermissionIfNeeded()

        setContent {
            IndianClassicRummyTheme {
                val uiState by viewModel.uiState.collectAsState()

                if (uiState.room.phase == GamePhase.LOBBY) {
                    LobbyScreen(
                        isConnected = uiState.isConnected,
                        playerName = uiState.playerName,
                        errorBanner = uiState.errorBanner,
                        onPlayerNameChange = viewModel::updatePlayerName,
                        onCreateRoom = viewModel::createRoom,
                        onJoinRoom = viewModel::joinRoom
                    )
                } else {
                    GameTableScreen(
                        uiState = uiState,
                        onStartGame = viewModel::startGame,
                        onDrawClosed = viewModel::drawFromClosed,
                        onDrawOpen = viewModel::drawFromOpen,
                        onToggleCard = viewModel::toggleCardSelection,
                        onDiscard = viewModel::discardSelected,
                        onSort = viewModel::sortHand,
                        onDeclare = viewModel::declareHand,
                        onDrop = viewModel::dropRound,
                        onToggleMute = viewModel::toggleMute,
                        onSendChat = viewModel::sendChatMessage
                    )
                }
            }
        }
    }

    private fun requestAudioPermissionIfNeeded() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            viewModel.onVoicePermissionResult(true)
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
}
