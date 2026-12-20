const express = require("express");
const http = require("http");
const cors = require("cors");
const { Server } = require("socket.io");
const { createShuffledDeck, cardPoints, validateDeclaration } = require("./rummyEngine");

const MAX_PLAYERS = 4;
const PORT = process.env.PORT || 3000;

const app = express();
app.use(cors());
app.get("/health", (_, res) => res.json({ status: "ok", rooms: rooms.size }));

const server = http.createServer(app);
const io = new Server(server, {
  cors: { origin: "*", methods: ["GET", "POST"] }
});

const rooms = new Map();

function generateRoomCode() {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  let code = "";
  do {
    code = Array.from({ length: 6 }, () => chars[Math.floor(Math.random() * chars.length)]).join("");
  } while (rooms.has(code));
  return code;
}

function broadcastRoomState(room) {
  io.to(room.code).emit("room_state", {
    roomCode: room.code,
    phase: room.phase,
    maxPlayers: MAX_PLAYERS,
    hostId: room.hostId,
    currentTurnPlayerId: room.currentTurnPlayerId,
    wildJoker: room.wildJoker,
    topDiscard: room.openDeck[room.openDeck.length - 1] || null,
    closedDeckCount: room.closedDeck.length,
    hasDrawnThisTurn: room.hasDrawnThisTurn,
    winnerName: room.winnerName,
    roundMessage: room.roundMessage,
    players: room.players.map((p, idx) => ({
      id: p.id,
      name: p.name,
      seatIndex: idx,
      cardCount: p.hand.length,
      score: p.score,
      isHost: p.id === room.hostId,
      hasDropped: p.hasDropped,
      isConnected: true,
      isMuted: p.isMuted
    }))
  });
}

function sendHands(room) {
  for (const p of room.players) {
    io.to(p.id).emit("your_hand", { cards: p.hand });
  }
}

function advanceTurn(room) {
  const active = room.players.filter((p) => !p.hasDropped);
  if (active.length <= 1) {
    const winner = active[0];
    room.phase = "ROUND_OVER";
    room.winnerName = winner ? winner.name : null;
    room.roundMessage = "All opponents dropped.";
    return;
  }
  const currentIdx = room.players.findIndex((p) => p.id === room.currentTurnPlayerId);
  let nextIdx = (currentIdx + 1) % room.players.length;
  while (room.players[nextIdx].hasDropped) {
    nextIdx = (nextIdx + 1) % room.players.length;
  }
  room.currentTurnPlayerId = room.players[nextIdx].id;
  room.hasDrawnThisTurn = false;
}

io.on("connection", (socket) => {
  socket.on("create_room", ({ playerName }) => {
    const code = generateRoomCode();
    const room = {
      code,
      phase: "WAITING",
      hostId: socket.id,
      players: [{ id: socket.id, name: (playerName || "Host").slice(0, 20), hand: [], score: 0, hasDropped: false, isMuted: false }],
      closedDeck: [],
      openDeck: [],
      wildJoker: null,
      currentTurnPlayerId: "",
      hasDrawnThisTurn: false,
      winnerName: null,
      roundMessage: null
    };
    rooms.set(code, room);
    socket.join(code);
    socket.data.roomCode = code;
    broadcastRoomState(room);
  });

  socket.on("join_room", ({ roomCode, playerName }) => {
    const code = String(roomCode || "").toUpperCase().trim();
    const room = rooms.get(code);
    if (!room) return socket.emit("room_error", { message: "Room not found." });
    if (room.players.length >= MAX_PLAYERS) return socket.emit("room_error", { message: "Room is full (max 4 players)." });
    if (room.phase === "PLAYING") return socket.emit("room_error", { message: "Game already in progress." });

    room.players.push({
      id: socket.id,
      name: (playerName || "Player").slice(0, 20),
      hand: [],
      score: 0,
      hasDropped: false,
      isMuted: false
    });
    socket.join(code);
    socket.data.roomCode = code;

    // Notify existing players so WebRTC audio mesh connects immediately
    socket.to(code).emit("rtc_peer_joined", { peerId: socket.id });
    broadcastRoomState(room);
  });

  socket.on("start_game", ({ roomCode }) => {
    const room = rooms.get(roomCode);
    if (!room || room.hostId !== socket.id || room.players.length < 2) return;

    const deck = createShuffledDeck(2);
    room.players.forEach((p) => {
      p.hand = deck.splice(0, 13);
      p.hasDropped = false;
    });
    room.wildJoker = deck.pop();
    room.openDeck = [deck.pop()];
    room.closedDeck = deck;
    room.phase = "PLAYING";
    room.currentTurnPlayerId = room.players[0].id;
    room.hasDrawnThisTurn = false;
    room.winnerName = null;
    room.roundMessage = null;

    sendHands(room);
    broadcastRoomState(room);
  });

  socket.on("draw_card", ({ roomCode, source }) => {
    const room = rooms.get(roomCode);
    if (!room || room.phase !== "PLAYING" || room.currentTurnPlayerId !== socket.id || room.hasDrawnThisTurn) return;

    const player = room.players.find((p) => p.id === socket.id);
    if (!player) return;

    const drawn = source === "OPEN" ? room.openDeck.pop() : room.closedDeck.pop();
    if (!drawn) return;

    player.hand.push(drawn);
    room.hasDrawnThisTurn = true;
    io.to(player.id).emit("your_hand", { cards: player.hand });
    broadcastRoomState(room);
  });

  socket.on("discard_card", ({ roomCode, cardId }) => {
    const room = rooms.get(roomCode);
    if (!room || room.phase !== "PLAYING" || room.currentTurnPlayerId !== socket.id || !room.hasDrawnThisTurn) return;

    const player = room.players.find((p) => p.id === socket.id);
    if (!player) return;

    const idx = player.hand.findIndex((c) => c.id === cardId);
    if (idx === -1) return;

    const [discarded] = player.hand.splice(idx, 1);
    room.openDeck.push(discarded);
    advanceTurn(room);

    io.to(player.id).emit("your_hand", { cards: player.hand });
    broadcastRoomState(room);
  });

  socket.on("declare_hand", ({ roomCode, groups }) => {
    const room = rooms.get(roomCode);
    if (!room || room.phase !== "PLAYING" || room.currentTurnPlayerId !== socket.id) return;

    const player = room.players.find((p) => p.id === socket.id);
    if (!player) return;

    const byId = new Map(player.hand.map((c) => [c.id, c]));
    const mappedGroups = (groups || [])
      .map((arr) => arr.map((id) => byId.get(id)).filter(Boolean))
      .filter((g) => g.length > 0);

    // If declaring with 14 cards, drop the extra card into open deck implicitly
    const wildRank = room.wildJoker?.rank;
    const result = validateDeclaration(mappedGroups, wildRank);

    if (result.valid) {
      room.phase = "ROUND_OVER";
      room.winnerName = player.name;
      room.roundMessage = "Valid declaration!";
      room.players.forEach((p) => {
        if (p.id !== player.id && !p.hasDropped) {
          const pts = Math.min(80, p.hand.reduce((sum, c) => sum + cardPoints(c, wildRank), 0));
          p.score += pts;
        }
      });
    } else {
      player.score += 80;
      player.hasDropped = true;
      socket.emit("room_error", { message: `Wrong show (+80 pts): ${result.reason}` });
      advanceTurn(room);
    }

    broadcastRoomState(room);
  });

  socket.on("drop_round", ({ roomCode }) => {
    const room = rooms.get(roomCode);
    if (!room || room.phase !== "PLAYING") return;

    const player = room.players.find((p) => p.id === socket.id);
    if (!player || player.hasDropped) return;

    player.hasDropped = true;
    player.score += room.hasDrawnThisTurn ? 40 : 20;
    if (room.currentTurnPlayerId === socket.id) advanceTurn(room);
    broadcastRoomState(room);
  });

  socket.on("chat_message", ({ roomCode, text }) => {
    const room = rooms.get(roomCode);
    if (!room || !text) return;
    const player = room.players.find((p) => p.id === socket.id);
    if (!player) return;

    io.to(roomCode).emit("chat_message", {
      id: `${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
      senderId: socket.id,
      senderName: player.name,
      text: String(text).slice(0, 240),
      timestamp: Date.now()
    });
  });

  socket.on("voice_mute_state", ({ roomCode, isMuted }) => {
    const room = rooms.get(roomCode);
    if (!room) return;
    const player = room.players.find((p) => p.id === socket.id);
    if (player) {
      player.isMuted = Boolean(isMuted);
      broadcastRoomState(room);
    }
  });

  // WebRTC audio signaling relay
  socket.on("rtc_signal", ({ target, type, payload }) => {
    if (!target) return;
    io.to(target).emit("rtc_signal", { from: socket.id, type, payload });
  });

  socket.on("disconnect", () => {
    const code = socket.data.roomCode;
    if (!code || !rooms.has(code)) return;
    const room = rooms.get(code);
    room.players = room.players.filter((p) => p.id !== socket.id);
    socket.to(code).emit("rtc_peer_left", { peerId: socket.id });

    if (room.players.length === 0) {
      rooms.delete(code);
      return;
    }
    if (room.hostId === socket.id) {
      room.hostId = room.players[0].id;
    }
    if (room.currentTurnPlayerId === socket.id && room.phase === "PLAYING") {
      room.currentTurnPlayerId = room.players[0].id;
    }
    broadcastRoomState(room);
  });
});

server.listen(PORT, "0.0.0.0", () => {
  console.log(`Indian Classic Rummy server running on port ${PORT}`);
});
