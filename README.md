# Indian Classic Rummy (Android + Multiplayer Server)

Complete GitHub-ready Android game project written in **Kotlin + Jetpack Compose**, featuring **13-Card Indian Classic Rummy** for **2–4 online players**, **room code creation & joining**, **real-time WebRTC voice chat**, and **in-game text chat**.

## Features

- **13-Card Indian Classic Rummy Rules**
  - 2 standard decks (104 cards) + 2 printed jokers + random wild joker per round.
  - Pure sequence, impure sequence, and set validation (`RummyValidator.kt` + unit tests).
  - Points calculation (Face cards & Ace = 10, numbered cards = face value, jokers = 0, max 80 pts; first drop = 20, middle drop = 40, wrong show = 80).
  - Card selection, sorting, manual grouping, draw from closed/open deck, discard, and declare.
- **Online Multiplayer (Max 4 Players)**
  - Create a private room and get a shareable 6-character **Room Code** (e.g. `RUM482`).
  - Join an existing room with the code.
  - Server-authoritative deck dealing and turn management via Node.js + Socket.IO (`server/`).
- **Online Talking Inside the App**
  - **Voice Chat (WebRTC Audio Mesh)**: Up to 4 players talk live while playing with mute/unmute mic control and runtime `RECORD_AUDIO` permission handling.
  - **Text Chat**: Slide-in in-game chat drawer during matches.

## Project Structure

```text
indian-classic-rummy/
├── .github/workflows/android-ci.yml   # GitHub Actions CI for Android & Server
├── app/                               # Android client (Kotlin + Jetpack Compose)
│   └── src/main/java/com/rummy/classic/
│       ├── engine/RummyValidator.kt   # 13-card Indian Rummy validator & scorer
│       ├── model/                     # Card, GameState, Player, ChatMessage models
│       ├── network/RummySocketClient.kt
│       ├── voice/WebRtcVoiceManager.kt
│       ├── viewmodel/RummyViewModel.kt
│       └── ui/                        # LobbyScreen, GameTableScreen, PlayingCardView
├── server/                            # Node.js + Express + Socket.IO + WebRTC signaling
│   ├── package.json
│   ├── index.js
│   └── rummyEngine.js
└── build.gradle.kts / settings.gradle.kts
```

## Quick Start

### 1. Run the Multiplayer & Voice Signaling Server

```bash
cd server
npm install
npm start
```

The server listens on `http://0.0.0.0:3000` by default (override with `PORT`). For production over the internet, deploy `server/` to Render, Railway, Fly.io, or any VPS with HTTPS/WSS.

### 2. Configure & Run the Android App

1. Open the root folder in **Android Studio** (JDK 17, Android SDK 34+).
2. Update `SERVER_URL` in `app/build.gradle.kts` if not using the Android Emulator:
   - Android Emulator: `http://10.0.2.2:3000` (default)
   - Physical device on same Wi-Fi: `http://<YOUR_PC_LAN_IP>:3000`
   - Deployed server: `https://your-rummy-server.example.com`
3. Sync Gradle and run on an emulator or physical Android device (Android 8.0 / API 26+).
4. Grant Microphone permission when prompted inside a game room to enable voice chat.

> **Note on WebRTC over cellular/different networks:** The default config uses Google's public STUN server (`stun:stun.l.google.com:19302`). For reliable voice chat across strict NATs/mobile carriers, add a TURN server (e.g., coturn or Metered TURN) in `WebRtcVoiceManager.kt`.

### 3. Push to Your GitHub Repository

```bash
git init
git add .
git commit -m "Initial commit: Indian Classic Rummy Android app with voice chat"
git branch -M main
git remote add origin https://github.com/<YOUR_USERNAME>/<YOUR_REPO>.git
git push -u origin main
```

GitHub Actions (`.github/workflows/android-ci.yml`) will automatically run unit tests, build the debug APK, and syntax-check the server on every push.
