# AGENTS.md — WMT (Watch Movie Together)

> Internal project name / repo / package prefix: `hampardeh` (never rename the package or applicationId).

## Identity (never change)
- applicationId: `com.famo2004.hampardeh`
- Signing key exists in GitHub Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).
- Public fingerprint (SHA-256): `3b8e59048a62ab8f7b4413aa4efd62bc384ff1855582f968a870f055bad2009c`
- Key backup files (not in repo): `~/OpenCode/keys/hampardeh/release.jks` and `CREDENTIALS.txt` (created 2026-12-17, must be handed to the user).

## Non-negotiable rules
1. Never generate, replace or commit a keystore. Run `ghx.py secrets famo2004/hampardeh` first thing each session.
2. No debug builds. Releases only, only when the user asks, tag `vX.Y.Z` == `VERSION_NAME` in `gradle.properties`.
3. Never change applicationId, signing config, CI guards, or reuse/move a tag.
4. Ask the user before each change batch; report after.

## Current state
- Latest release: v1.0.0 (2026-12-17, tag `v1.0.0`). Asset: `WMT-v1.0.0-universal.apk` (2.2 MB).
- Key backup given to user: yes (2026-12-17) — copies at `~/OpenCode/keys/hampardeh/` and `/sdcard/OpenCode/keys-backup/hampardeh/`.
- Stack: Kotlin 2.0.21, Compose BOM 2024.12.01, AGP 8.7.3, Gradle 8.11.1, minSdk 26, targetSdk 35.
- Languages: English (default resources) + Persian (`values-fa`), in-app switch stored in SharedPreferences key `lang` (default `fa`).
- Fonts: Vazirmatn (SIL OFL 1.1) bundled in `res/font`.
- Permissions: `INTERNET` only. File access uses the system document picker (no storage permission).
- Dependencies: Media3 1.5.1 (exoplayer, exoplayer-hls, ui), OkHttp 4.12.0, Compose Material3 + icons-extended.

## Architecture notes
- Single module `:app`, package `com.famo2004.hampardeh`.
- `MainActivity` -> `ui/AppRoot.kt` (custom 2-screen navigation: Home / Watch; language wrapper via Configuration).
- `ui/home/HomeScreen.kt`: create/join online room, join LAN host dialog with UDP auto-discovery and optional local file.
- `ui/watch/WatchViewModel.kt`: holds ExoPlayer, transport, sync logic, chat, state (`WatchUiState`).
- `ui/watch/WatchScreen.kt`: Compose UI, PlayerView via AndroidView, custom controls, fullscreen orientation handling, chat.
- `net/`: `OnlineLink` (minimal MQTT 3.1.1 over WebSocket using OkHttp, `wss://broker.emqx.io:8084/mqtt`, encrypted JSON via AES-GCM `RoomCipher`), `LanLink.kt` (TCP sync lines, HTTP video server with Range, UDP discovery), `MqttWsClient`.
- Sync protocol JSON messages: `hello`, `state` (host -> guest on join), `source`, `sync` {pos, playing}, `tick` (host every 2 s), `chat`. Host is the clock authority; guest corrects drift from ticks.
- Offline video: host phone runs `LanVideoServer` on port 8766+ serving `/video` from the picked content URI; guest URL is rebuilt from the TCP socket's local address so it always matches the guest's subnet.
- Preferences file `hampardeh_prefs`: `lang`, `client_id`.

## Decisions taken without asking
- 2026-12-17: App display name changed to "WMT" (Watch Movie Together) before the first release, at the user's request. Package/repo/internal keys stay `hampardeh` so updates and signing never change.
- 2026-12-17: Online relay uses the free public EMQX MQTT broker over WebSocket; room messages AES-GCM encrypted with a key derived from the room code. The room code is the shared secret.
- 2026-12-17: LAN mode does not encrypt traffic (local network only).
- 2026-12-17: Offline "both phones have the file" is supported by letting the LAN guest pick a local copy; the host always serves the film on local HTTP so the guest can also stream it.
- 2026-12-17: License: personal project, all rights reserved (no LICENSE file yet).

## TODO / ideas the user mentioned
- Watch films together and chat like Google Meet.
- Send a direct film download link and play it without uploading.
- If one pauses, the other pauses too.
- Upload/pick a file and watch offline on both phones in sync.
