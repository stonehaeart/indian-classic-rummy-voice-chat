package com.rummy.classic.network

import com.google.gson.Gson
import com.rummy.classic.BuildConfig
import com.rummy.classic.model.Card
import com.rummy.classic.model.ChatMessage
import com.rummy.classic.model.GamePhase
import com.rummy.classic.model.PlayerSummary
import com.rummy.classic.model.Rank
import com.rummy.classic.model.RoomState
import com.rummy.classic.model.Suit
import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONArray
import org.json.JSONObject

interface RummySocketListener {
    fun onConnected(socketId: String)
    fun onDisconnected()
    fun onError(message: String)
    fun onRoomStateUpdated(state: RoomState)
    fun onHandUpdated(cards: List<Card>)
    fun onChatMessage(message: ChatMessage)
    fun onRtcSignal(fromPeerId: String, type: String, payload: JSONObject)
    fun onPeerJoinedVoice(peerId: String)
    fun onPeerLeftVoice(peerId: String)
}

class RummySocketClient(
    private val serverUrl: String = BuildConfig.SERVER_URL,
    private val listener: RummySocketListener
) {
    private var socket: Socket? = null
    private val gson = Gson()

    val socketId: String?
        get() = socket?.id()

    fun connect() {
        if (socket?.connected() == true) return
        val options = IO.Options.builder()
            .setTransports(arrayOf("websocket"))
            .setReconnection(true)
            .build()

        socket = IO.socket(serverUrl, options).apply {
            on(Socket.EVENT_CONNECT) {
                id()?.let { listener.onConnected(it) }
            }
            on(Socket.EVENT_DISCONNECT) {
                listener.onDisconnected()
            }
            on("room_error") { args ->
                val obj = args.firstOrNull() as? JSONObject
                listener.onError(obj?.optString("message") ?: "Unknown room error")
            }
            on("room_state") { args ->
                val obj = args.firstOrNull() as? JSONObject ?: return@on
                listener.onRoomStateUpdated(parseRoomState(obj))
            }
            on("your_hand") { args ->
                val obj = args.firstOrNull() as? JSONObject ?: return@on
                val arr = obj.optJSONArray("cards") ?: JSONArray()
                listener.onHandUpdated(parseCards(arr))
            }
            on("chat_message") { args ->
                val obj = args.firstOrNull() as? JSONObject ?: return@on
                listener.onChatMessage(
                    ChatMessage(
                        id = obj.optString("id"),
                        senderId = obj.optString("senderId"),
                        senderName = obj.optString("senderName"),
                        text = obj.optString("text"),
                        timestamp = obj.optLong("timestamp")
                    )
                )
            }
            on("rtc_peer_joined") { args ->
                val obj = args.firstOrNull() as? JSONObject ?: return@on
                listener.onPeerJoinedVoice(obj.optString("peerId"))
            }
            on("rtc_peer_left") { args ->
                val obj = args.firstOrNull() as? JSONObject ?: return@on
                listener.onPeerLeftVoice(obj.optString("peerId"))
            }
            on("rtc_signal") { args ->
                val obj = args.firstOrNull() as? JSONObject ?: return@on
                val from = obj.optString("from")
                val type = obj.optString("type")
                val payload = obj.optJSONObject("payload") ?: JSONObject()
                listener.onRtcSignal(from, type, payload)
            }
            connect()
        }
    }

    fun disconnect() {
        socket?.disconnect()
        socket?.off()
        socket = null
    }

    fun createRoom(playerName: String) {
        socket?.emit("create_room", JSONObject().put("playerName", playerName.trim()))
    }

    fun joinRoom(roomCode: String, playerName: String) {
        socket?.emit(
            "join_room",
            JSONObject()
                .put("roomCode", roomCode.trim().uppercase())
                .put("playerName", playerName.trim())
        )
    }

    fun startGame(roomCode: String) {
        socket?.emit("start_game", JSONObject().put("roomCode", roomCode))
    }

    fun drawCard(roomCode: String, fromOpenDeck: Boolean) {
        socket?.emit(
            "draw_card",
            JSONObject()
                .put("roomCode", roomCode)
                .put("source", if (fromOpenDeck) "OPEN" else "CLOSED")
        )
    }

    fun discardCard(roomCode: String, cardId: String) {
        socket?.emit(
            "discard_card",
            JSONObject()
                .put("roomCode", roomCode)
                .put("cardId", cardId)
        )
    }

    fun declareHand(roomCode: String, groups: List<List<Card>>) {
        val groupsJson = JSONArray()
        groups.forEach { group ->
            val arr = JSONArray()
            group.forEach { arr.put(it.id) }
            groupsJson.put(arr)
        }
        socket?.emit(
            "declare_hand",
            JSONObject()
                .put("roomCode", roomCode)
                .put("groups", groupsJson)
        )
    }

    fun dropRound(roomCode: String) {
        socket?.emit("drop_round", JSONObject().put("roomCode", roomCode))
    }

    fun sendChat(roomCode: String, text: String) {
        socket?.emit(
            "chat_message",
            JSONObject()
                .put("roomCode", roomCode)
                .put("text", text.trim())
        )
    }

    fun notifyMuteState(roomCode: String, isMuted: Boolean) {
        socket?.emit(
            "voice_mute_state",
            JSONObject()
                .put("roomCode", roomCode)
                .put("isMuted", isMuted)
        )
    }

    fun sendRtcSignal(targetPeerId: String, type: String, payload: JSONObject) {
        socket?.emit(
            "rtc_signal",
            JSONObject()
                .put("target", targetPeerId)
                .put("type", type)
                .put("payload", payload)
        )
    }

    private fun parseRoomState(obj: JSONObject): RoomState {
        val playersArr = obj.optJSONArray("players") ?: JSONArray()
        val players = mutableListOf<PlayerSummary>()
        for (i in 0 until playersArr.length()) {
            val p = playersArr.getJSONObject(i)
            players.add(
                PlayerSummary(
                    id = p.optString("id"),
                    name = p.optString("name"),
                    seatIndex = p.optInt("seatIndex"),
                    cardCount = p.optInt("cardCount"),
                    score = p.optInt("score"),
                    isHost = p.optBoolean("isHost"),
                    hasDropped = p.optBoolean("hasDropped"),
                    isConnected = p.optBoolean("isConnected", true),
                    isMuted = p.optBoolean("isMuted", false)
                )
            )
        }

        val phase = when (obj.optString("phase")) {
            "WAITING" -> GamePhase.WAITING
            "PLAYING" -> GamePhase.PLAYING
            "ROUND_OVER" -> GamePhase.ROUND_OVER
            else -> GamePhase.LOBBY
        }

        return RoomState(
            roomCode = obj.optString("roomCode"),
            phase = phase,
            maxPlayers = obj.optInt("maxPlayers", 4),
            hostId = obj.optString("hostId"),
            players = players,
            currentTurnPlayerId = obj.optString("currentTurnPlayerId"),
            wildJoker = obj.optJSONObject("wildJoker")?.let { parseCard(it) },
            topDiscard = obj.optJSONObject("topDiscard")?.let { parseCard(it) },
            closedDeckCount = obj.optInt("closedDeckCount"),
            hasDrawnThisTurn = obj.optBoolean("hasDrawnThisTurn"),
            winnerName = obj.optString("winnerName").ifEmpty { null },
            roundMessage = obj.optString("roundMessage").ifEmpty { null }
        )
    }

    private fun parseCards(arr: JSONArray): List<Card> {
        val list = mutableListOf<Card>()
        for (i in 0 until arr.length()) {
            list.add(parseCard(arr.getJSONObject(i)))
        }
        return list
    }

    private fun parseCard(obj: JSONObject): Card {
        val suit = runCatching { Suit.valueOf(obj.optString("suit")) }.getOrDefault(Suit.SPADES)
        val rank = runCatching { Rank.valueOf(obj.optString("rank")) }.getOrDefault(Rank.ACE)
        return Card(
            id = obj.optString("id"),
            suit = suit,
            rank = rank,
            deckIndex = obj.optInt("deckIndex", 0)
        )
    }
}
