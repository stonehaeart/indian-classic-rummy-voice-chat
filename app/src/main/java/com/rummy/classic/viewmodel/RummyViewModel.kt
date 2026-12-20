package com.rummy.classic.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rummy.classic.engine.RummyValidator
import com.rummy.classic.model.Card
import com.rummy.classic.model.ChatMessage
import com.rummy.classic.model.RoomState
import com.rummy.classic.network.RummySocketClient
import com.rummy.classic.network.RummySocketListener
import com.rummy.classic.voice.WebRtcVoiceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

data class RummyUiState(
    val isConnected: Boolean = false,
    val myPlayerId: String = "",
    val playerName: String = "",
    val room: RoomState = RoomState(),
    val hand: List<Card> = emptyList(),
    val selectedCardIds: Set<String> = emptySet(),
    val chatMessages: List<ChatMessage> = emptyList(),
    val isMuted: Boolean = false,
    val voicePermissionGranted: Boolean = false,
    val errorBanner: String? = null
)

class RummyViewModel(application: Application) : AndroidViewModel(application), RummySocketListener {

    private val _uiState = MutableStateFlow(RummyUiState())
    val uiState: StateFlow<RummyUiState> = _uiState.asStateFlow()

    private val socketClient = RummySocketClient(listener = this)
    private val voiceManager = WebRtcVoiceManager(application) { targetId, type, payload ->
        socketClient.sendRtcSignal(targetId, type, payload)
    }

    init {
        socketClient.connect()
    }

    fun updatePlayerName(name: String) {
        _uiState.update { it.copy(playerName = name) }
    }

    fun createRoom() {
        val name = _uiState.value.playerName.ifBlank { "Player" }
        _uiState.update { it.copy(playerName = name, errorBanner = null) }
        socketClient.createRoom(name)
    }

    fun joinRoom(code: String) {
        val name = _uiState.value.playerName.ifBlank { "Player" }
        if (code.trim().length < 4) {
            _uiState.update { it.copy(errorBanner = "Enter a valid room code.") }
            return
        }
        _uiState.update { it.copy(playerName = name, errorBanner = null) }
        socketClient.joinRoom(code, name)
    }

    fun startGame() {
        val code = _uiState.value.room.roomCode
        if (code.isNotEmpty()) socketClient.startGame(code)
    }

    fun drawFromClosed() {
        socketClient.drawCard(_uiState.value.room.roomCode, fromOpenDeck = false)
    }

    fun drawFromOpen() {
        socketClient.drawCard(_uiState.value.room.roomCode, fromOpenDeck = true)
    }

    fun toggleCardSelection(cardId: String) {
        _uiState.update { state ->
            val updated = if (state.selectedCardIds.contains(cardId)) {
                state.selectedCardIds - cardId
            } else {
                state.selectedCardIds + cardId
            }
            state.copy(selectedCardIds = updated)
        }
    }

    fun discardSelected() {
        val selected = _uiState.value.selectedCardIds
        if (selected.size != 1) {
            _uiState.update { it.copy(errorBanner = "Select exactly 1 card to discard.") }
            return
        }
        socketClient.discardCard(_uiState.value.room.roomCode, selected.first())
        _uiState.update { it.copy(selectedCardIds = emptySet(), errorBanner = null) }
    }

    fun sortHand() {
        _uiState.update { state ->
            state.copy(hand = RummyValidator.sortCards(state.hand))
        }
    }

    fun declareHand() {
        val hand = _uiState.value.hand
        // Default auto-partition into groups of 3-3-3-4 for quick declaration;
        // players can also extend UI to drag cards into custom groups.
        val groups = listOf(
            hand.subList(0, minOf(3, hand.size)),
            hand.subList(minOf(3, hand.size), minOf(6, hand.size)),
            hand.subList(minOf(6, hand.size), minOf(9, hand.size)),
            hand.subList(minOf(9, hand.size), hand.size)
        ).filter { it.isNotEmpty() }

        socketClient.declareHand(_uiState.value.room.roomCode, groups)
    }

    fun dropRound() {
        socketClient.dropRound(_uiState.value.room.roomCode)
    }

    fun sendChatMessage(text: String) {
        if (text.isBlank()) return
        socketClient.sendChat(_uiState.value.room.roomCode, text)
    }

    fun onVoicePermissionResult(granted: Boolean) {
        _uiState.update { it.copy(voicePermissionGranted = granted) }
        if (granted) {
            voiceManager.initialize()
            voiceManager.setMuted(_uiState.value.isMuted)
        }
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.isMuted
        _uiState.update { it.copy(isMuted = nextMuted) }
        if (_uiState.value.voicePermissionGranted) {
            voiceManager.setMuted(nextMuted)
        }
        val code = _uiState.value.room.roomCode
        if (code.isNotEmpty()) {
            socketClient.notifyMuteState(code, nextMuted)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorBanner = null) }
    }

    // ---- RummySocketListener callbacks ----

    override fun onConnected(socketId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isConnected = true, myPlayerId = socketId) }
        }
    }

    override fun onDisconnected() {
        viewModelScope.launch {
            _uiState.update { it.copy(isConnected = false) }
        }
    }

    override fun onError(message: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorBanner = message) }
        }
    }

    override fun onRoomStateUpdated(state: RoomState) {
        viewModelScope.launch {
            _uiState.update { it.copy(room = state) }
        }
    }

    override fun onHandUpdated(cards: List<Card>) {
        viewModelScope.launch {
            _uiState.update { it.copy(hand = cards, selectedCardIds = emptySet()) }
        }
    }

    override fun onChatMessage(message: ChatMessage) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(chatMessages = (state.chatMessages + message).takeLast(60))
            }
        }
    }

    override fun onPeerJoinedVoice(peerId: String) {
        if (_uiState.value.voicePermissionGranted) {
            voiceManager.createOfferForPeer(peerId)
        }
    }

    override fun onPeerLeftVoice(peerId: String) {
        voiceManager.removePeer(peerId)
    }

    override fun onRtcSignal(fromPeerId: String, type: String, payload: JSONObject) {
        if (_uiState.value.voicePermissionGranted) {
            voiceManager.handleSignal(fromPeerId, type, payload)
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
        socketClient.disconnect()
    }
}
