# AGENTS.md — WMT (Watch Movies Together)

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
- Latest release: v1.0.0 (2026-12-18, tag `v1.0.0`) — clean public release.
- Latest desktop release: win-v1.0.0 (`WMT-1.0.0-portable.exe`).
- Repository cleaned: all previous releases, tags, old release-notes files and old workflow runs removed.
- WMT full name: **Watch Movies Together** (use this everywhere; do not write "Watch Movie Together").
- Web PWA: https://famo2004.github.io/wmt/ (source in `web/`, deployed by `.github/workflows/pages.yml`; Pages build type = workflow).
- Testing status: compile gate + JVM unit tests + R8/signed dry-run pass in CI. The app has NOT been run on a real phone by the agent; user tests the APK on two phones.
- Key backup given to user: yes (2026-12-17) — copies at `~/OpenCode/keys/hampardeh/` and `/sdcard/OpenCode/keys-backup/hampardeh/`.
- Stack: Kotlin 2.0.21, Compose BOM 2024.12.01, AGP 8.7.3, Gradle 8.11.1, minSdk 26, targetSdk 35.
- Languages: English (default resources) + Persian (`values-fa`), in-app switch stored in SharedPreferences key `lang` (default `fa`).
- Fonts: Vazirmatn (SIL OFL 1.1) bundled in `res/font`.
- Permissions: `INTERNET`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION`. File access uses the system document picker (no storage permission).
- Dependencies: Media3 1.5.1 (exoplayer, exoplayer-hls, ui), OkHttp 4.12.0, Compose Material3 + icons-extended, JUnit 4.13.2 (tests only). `settings.gradle.kts` adds `https://repo1.maven.org/maven2` as an extra Maven repo because repo.maven.apache.org rate-limited CI once (429).

## Architecture notes
- Single module `:app`, package `com.famo2004.hampardeh`.
- `WmtApp.kt` (Application): creates notification channels, installs crash handler that writes `filesDir/last_crash.txt`.
- `MainActivity` -> `ui/AppRoot.kt` (custom navigation: Home / Support / Watch; language wrapper via Configuration; asks POST_NOTIFICATIONS once on first launch, key `notif_asked`).
- `ui/home/HomeScreen.kt`: blue/purple redesigned home; display name field (`display_name`), create/join online room, join LAN host dialog with UDP auto-discovery and optional local file, support entry.
- `ui/support/SupportScreen.kt`: chat-style support page; messages stored in prefs `support_messages`; sending opens Telegram `@famo2004` via `tg://resolve?domain=famo2004&text=...` (fallback `https://t.me/...`), shows last crash report with copy/send/delete.
- `ui/watch/WatchViewModel.kt`: ExoPlayer + transport + multi-peer registry (max 8) + sync + chat + typing/mic pause + voice + screen share + notifications. State `WatchUiState`.
- `ui/watch/WatchScreen.kt`: full-screen cinema layout; gesture layer (left vertical = window brightness, right vertical = STREAM_MUSIC volume, double-tap left = -10 s, right = +10 s); top overlay with room chip/people/chat/more; bottom glass controls + time jump dialog; right-side AnimatedVisibility drawer (physical right via AbsoluteAlignment.TopRight) with Chat and Voice/People tabs; chat closed by default.
- `ui/components/WmtComponents.kt`: GradientButton, SoftCard, IconBadge. `ui/theme/Theme.kt`: blue/purple palette + brandGradient().
- `net/`: `OnlineLink` (minimal MQTT 3.1.1 over WebSocket via OkHttp, `wss://broker.emqx.io:8084/mqtt`, header `Sec-WebSocket-Protocol: mqtt`, encrypted JSON via AES-GCM `RoomCipher`, java.util.Base64), `LanLink.kt` (host accepts up to 7 guests; guest lines relayed to other guests; single writer coroutine with Channel; HTTP video server with Range; UDP discovery), `MqttWsClient`.
- `voice/VoiceChat.kt`: AudioRecord 16 kHz mono -> MediaCodec AAC-LC (512-sample chunks, ~32 ms) -> `voice_cfg`/`voice_frame` (base64) messages; receiver uses one MediaCodec decoder + AudioTrack per sender on a HandlerThread; own mic on mutes remote playback (echo reduction); `voice_stop` on stop.
- `screenshare/`: `ScreenShareService` (foreground service type mediaProjection, MediaProjection + VirtualDisplay + H.264 MediaCodec encoder, max 960 px, 15 fps, 800 kbps, emits `ScreenPacket` on `ScreenShareHub`), `RemoteScreenDecoder` (H.264 decoder to Surface on HandlerThread); VM sends `screen_cfg`/`screen_frame`/`screen_stop`/`screen_key`; UI shows TextureView in `RemoteScreenLayer`.
- `notify/ChatNotifier.kt`: single message notification (id 2001) updated on incoming chat, channels `wmt_messages` / `wmt_screenshare`.
- `util/TimeUtils.kt`: `parseTimestampToMs` (SS, MM:SS, HH:MM:SS, Persian/Arabic digits), `formatTimeMs`, `SyncPolicy` (pure master election/tick/drift rules, unit tested).
- Sync protocol JSON messages (all stamped with `from` + `name`, optional `to` for targeted messages): `hello` (heartbeat every 2.5 s, includes role/mic/typing), `presence` (mic/typing changes), `state` (targeted to a newcomer by the previous master: source/playing/pos), `source`, `sync` {pos, playing}, `tick` (clock master = smallest client id, every 2 s), `chat`, `bye`, `full` (targeted refusal when 8 already), `room_full` (LAN host refusal), `voice_cfg`, `voice_frame`, `voice_stop`, `screen_cfg`, `screen_frame`, `screen_stop`, `screen_key`.
- Master election: `SyncPolicy.masterId` = min(clientId + peers). If master leaves, remaining peers elect the next smallest after the 9 s timeout.
- Typing/mic pause: `notifyTyping()` and `setMicOn(true)` call `pauseForTalk()` (pause + broadcast sync false) and send `presence`; peers receiving mic/typing false->true also pause locally.
- Offline video: host phone runs `LanVideoServer` on port 8766+ serving `/video` from the picked content URI; guest URL is rebuilt from the TCP socket's local address so it always matches the guest's subnet.
- Preferences file `hampardeh_prefs`: `lang`, `client_id`, `display_name`, `notif_asked`, `support_messages`.
- Tests: `app/src/test/java/com/famo2004/hampardeh/{TimeUtilsTest,RoomCryptoTest}.kt`, run by `gradle :app:testDebugUnitTest` in verify.yml.

## Decisions taken without asking
- 2026-12-17: App display name changed to "WMT" (Watch Movies Together) before the first release, at the user's request. Package/repo/internal keys stay `hampardeh` so updates and signing never change.
- 2026-12-17: Online relay uses the free public EMQX MQTT broker over WebSocket; room messages AES-GCM encrypted with a key derived from the room code. The room code is the shared secret.
- 2026-12-17: LAN mode does not encrypt traffic (local network only).
- 2026-12-17: Offline "both phones have the file" is supported by letting the LAN guest pick a local copy; the host always serves the film on local HTTP so the guest can also stream it.
- 2026-12-17: License: personal project, all rights reserved (no LICENSE file yet).

## TODO / ideas the user mentioned
- v1.1.0 batch (2026-12-17): blue/purple theme, screen share, voice chat, typing/mic pauses film, chat notifications + startup permission, chat closed by default, up to 8 people per room, pro UI redesign, investigate Create Room button, support page linked to Telegram @famo2004, right-side drawer for chat/voice, volume/brightness/double-tap gestures, jump to timestamp. All implemented in v1.1.0; runtime behavior still to be confirmed by user on real phones.
- Support page currently opens Telegram with the text (no bot backend); replies stay in Telegram. If the user provides a bot token/backend later, in-app two-way support chat could be added.
- Real-device testing checklist: create room (button), join with code, 3+ peers, voice both ways, typing pause, screen share, notifications, gestures, time jump, LAN host with 2+ guests, support/Telegram deep link.

## v1.2.0 notes (2026-12-17)
- Added horizontal swipe seek, subtitles (embedded track selection + external SRT/VTT via MediaItem.SubtitleConfiguration), persistent film library (`data/FilmLibrary.kt`, files in `filesDir/films`, metadata `films.json`), new adaptive gradient logo + splash layer, quick mic button in top bar.
- Source picker dialog (`SourceDialog`) is used in all modes: direct link (online), upload to library, or pick saved film. Local films are served via `LanVideoServer` in online rooms too (URL built from first local IPv4); works only on the same Wi-Fi.
- Test tags are in `ui/TestTags.kt`; Android UI test `app/src/androidTest/.../AppFlowTest.kt` + workflow `emulator.yml` (API 30 x86_64, uploads screenshots to artifact `emulator-shots`).
- substring caveat: `player.trackSelectionParameters` selection changes are local only; external subtitle files are not shared to peers.

## Root cause of "buttons don't work / room doesn't open" (fixed in v1.2.0)
- AppRoot replaces `LocalContext` with `createConfigurationContext(...)`. In activity-compose 1.9.3, `LocalActivityResultRegistryOwner.current` and `LocalOnBackPressedDispatcherOwner.current` fall back to `findOwner(LocalContext.current)`. The configuration context hides the Activity, so every `rememberLauncherForActivityResult` (file pickers, mic permission, screen capture, notification permission in dialogs) and `BackHandler` inside the provider threw `IllegalStateException: No ActivityResultRegistryOwner was provided...` during composition, aborting WatchScreen and dialogs.
- Fix: AppRoot explicitly provides `LocalActivityResultRegistryOwner provides activity` and `LocalOnBackPressedDispatcherOwner provides activity` alongside the localized LocalContext.
- Verified by emulator UI test (`.github/workflows/emulator.yml`, `AppFlowTest`): home -> create room (WatchScreen composed) -> chat drawer -> voice tab -> close -> back -> language toggle -> join dialog -> cancel -> support screen -> back. Passed on API 30 x86_64 emulator. Screenshots are saved to app media dir during test.

## v1.3.0 notes (2026-12-17)
- Manifest activity `screenOrientation="sensorLandscape"`; rotate button switches SENSOR_PORTRAIT/SENSOR_LANDSCAPE. `FullscreenEffect` no longer called.
- Root room layout is `BoxWithConstraints`: film area width animates to `fullWidth - sideDrawerWidth` when drawer open; drawer aligned `AbsoluteAlignment.TopRight` (no scrim, no overlay).
- Gestures: horizontal swipe = seek, right half vertical = volume, left half vertical = brightness (start value captured on drag start); double tap left/right ±10 s.
- Home requires non-empty `display_name` for all 4 room entry actions (inline NAME_ERROR).
- NYI / next: Windows .exe client (separate Electron/Compose Desktop project compatible with MQTT online protocol).

## Desktop (Windows) client — win-v1.0.0 (2026-12-17)
- `desktop/` is an Electron app (main.js + room.js + preload.js + renderer/{index.html,style.css,app.js}); `room.js` replicates Android's RoomCipher (AES-256-GCM, key SHA-256("hampardeh/v1|CODE"), base64 nopad(iv+ct+tag), topic SHA-256("topic|CODE") first 8 bytes hex) and MQTT-over-WSS (wss://broker.emqx.io:8084/mqtt, subprotocol mqtt).
- Protocol JSON messages match Android: hello/presence/state/source/sync/tick/chat/full/room_full/bye. Voice/screen messages are not implemented on Windows (People tab shows a note); external SRT/VTT subtitles only.
- Workflow `.github/workflows/windows.yml` runs node tests + builds a portable exe with electron-builder and publishes release `win-v1.0.0` (asset `WMT-1.0.0-portable.exe`).

## v2.0.0 notes (2026-12-17)
- Branding applied: new adaptive/monochrome launcher icons in `res/mipmap-*`, `ic_notification` in `res/drawable-*` (white, purple notification colour `#7C3AED`), `wmt_logo` in `res/drawable-nodpi`.
- `WatchConfig.bothLocal`: mode 1 "both have the film" (online room, each device plays local file; protocol source kind `both`, no LAN video server). Helpers in `WatchViewModel.useBothLocalVideo/applySourceInternal`.
- `room_closed` protocol message + host menu item `closeRoomForAll`; UI shows "Room closed" and leaves.
- `data/RoomHistory.kt` stores recent rooms in prefs `recent_rooms`; home lists/rejoins/removes.
- `net/FileUploader.kt` uploads to temp.sh (POST multipart `file`) / tmpfiles.org (POST multipart, `/dl/` link); UI in WatchScreen UploadDialog + Telegram bot button `https://t.me/catuploadbot`. Desktop main.js `upload:file` IPC streams multipart with Node https.
- Subtitle prefs `sub_size` (10–40sp) / `sub_bg` (ARGB int), applied to Media3 `subtitleView` (CaptionStyleCompat) and CSS vars on desktop/web.
- `data/AiRecommender.kt` offline catalogue + scoring; `ui/ai/AiScreen.kt` genres/liked films + in-app DeepSeek WebView (`https://chat.deepseek.com/`). Desktop opens a child BrowserWindow; web PWA doesn't include AI screen.
- i18n: `util/AppLanguages.kt` 33 languages, `resourceConfigurations` includes all codes, RTL set; `values-{ar,tr,ru,de,fr,es,pt,zh,hi,ur,id}` partial core translations with English fallback. Home language button opens picker dialog.
- Sync tuning: ExoPlayer DefaultLoadControl 1500/15000/700/1200, SeekParameters.CLOSEST_SYNC, SyncPolicy TICK_MS=1000, HEARTBEAT_MS=1800, DRIFT_COOLDOWN_MS=1200, thresholds online 400ms / LAN 160ms.
- UI: `GradientButton` redesigned (shadow, border, icon badge, min-height, 2-line wrap); SoftCard/IconBadge polished.
- Web PWA `web/`: WebCrypto AES-GCM + browser MQTT WebSocket (`web/room.js`), UI in `web/app.js`; PWA manifest + service worker; test `web/test.js`.
- Optional VirusTotal step in release.yml/windows.yml uses `scripts/vt_scan.sh` and secret `VIRUSTOTAL_API_KEY` (not configured yet, so skipped); releases include SHA256SUMS.txt.
- Emulator test passed on API 30 after language dialog + AI screen updates; dry-run signed release passed; v2.0.0 APK SHA256: `377abd9207ba4b649bc6a93ff4bd17fee89162548e3d6a1f3d5220c7e20a58d3`; win-v1.1.0 exe SHA256: `d1c19cff54184bd55190cf41fccb505821f5da6c0f0b5c3bd9465bf12a8f1f81`.

## v2.0.1 notes (2026-12-17)
- Corrected full name to "Watch Movies Together" in app strings, README, web manifest, desktop package and AGENTS.
- All 33 languages in `res/values-xx/strings.xml` now cover every string (manual keys kept; missing keys filled via `scripts/translate_strings.py` using the public Google Translate web endpoint; re-runnable).
- Desktop `renderer/ai.js` and web `ai.js` hold the offline recommender catalogue (generated from `AiRecommender.kt`); desktop and web AI dialogs use it. Desktop still opens DeepSeek in a child BrowserWindow; web opens chat.deepseek.com in a new tab.
- GitHub repo description (Persian, WMT = Watch Movies Together), homepage and topics set via API; README has a Persian description, feature list and an all-versions download box.
- Desktop version 1.1.1; release notes `win-v1.1.1.md`; Android notes `v2.0.1.md`.

## v2.0.2 notes (2026-12-17/18)
- Upload service fixed: `net/FileUploader.kt`, desktop `main.js` and web `app.js` now upload to `pomf2.lain.la` (`POST /upload.php`, multipart field `files[]`, JSON `files[0].url`), direct Range-capable video URLs up to 1 GiB. temp.sh/tmpfiles removed (they returned HTML pages). Telegram bot button remains for larger files.
- Update checker: `update/UpdateChecker.kt` (GitHub releases API, semver compare, prefs `update_notified_tag`/`update_dialog_dismissed`), `ChatNotifier.CHANNEL_UPDATES` + `notifyUpdate`, HomeScreen update card/dialog/manual check; DownloadManager on API 29+ else browser. Desktop `app:checkUpdate` + `app:downloadUpdate` (saves to Downloads) + banner; web `APP_VERSION='2.0.2'` + `checkWebUpdate` + banner.
- Tabs: `ui/MainTabs.kt` (Watch/Home, AI, Support) with `NavigationBar`; AppRoot hoists `tab`/`tabHistory` (back returns to previous tab/page); Support/AI back call `backInTabs`; AppFlowTest uses `TAB_SUPPORT`/`TAB_AI`/`TAB_WATCH`. Desktop and web home have matching main tabs.
- Host approval: guest roles start `approved=false`; `buildHello` includes `pending`; new messages `join_pending`, `join_ok`, `join_reject`; host keeps pending map, shows `PendingGuestsDialog` (approve/reject); guest shows `WaitingApprovalScreen` with Snake game until approved (120s pending timeout).
- Typing: `typingNames` now also shows a top-center purple banner in WatchScreen (visible with controls closed), plus desktop/web `#typing-banner`.
- Subtitles: prefs `sub_opacity`, `sub_text`, `sub_bold` (plus existing `sub_size`, `sub_bg`); Media3 CaptionStyleCompat uses combined alpha, text colour, Typeface bold; desktop/web CSS vars `--cue-color`, `--cue-weight` and UI controls.
- AI tab: responsive layout, internal sub-tabs Recommend / Assistant chat (`data/LocalAiAssistant.kt` offline simulated assistant), WebView improvements (back handling, reload, progress, error card with fallback to local assistant).
- Voice: `VoiceChat.kt` now 48 kHz mono AAC-LC 48 kbps (~21 ms frames), `VOICE_COMMUNICATION` source with AcousticEchoCanceler/NoiseSuppressor, low-latency AudioTrack + non-blocking writes, decode drain order fixed.
- Releases: v2.0.2 APK SHA256 `ef8cbc4693e8040fd7b6b3ad3423ccd76393e92966f7a6ad2263a61a2e19423b`; win-v1.1.2 EXE SHA256 `5e40dbe36646e4ffbb8e9128e4066e6057dc10f3848617f35dc03580702e9935`. Verify, dry-run, emulator, Windows build, Pages all passed.

## v2.1.0 notes (2026-12-18)
- Removed AI/DeepSeek and simulated assistant completely; `ui/ai/AiScreen.kt` is now a responsive film picker with genres, liked films and results with bundled poster images (`data/PosterAssets.kt`, `res/drawable-nodpi/poster_*.jpg`, `web/assets/posters/`, `desktop/renderer/posters/`).
- Cross-platform voice: `voice/Adpcm.kt` + rewritten `voice/VoiceChat.kt` use 16 kHz mono IMA ADPCM, 40 ms frames, base64 in `voice_frame`; Android, Windows and Web (`web/voice.js` + `desktop/renderer/voice.js`) are wire-compatible. Mic button in room bar on all three; mic on pauses film + mutes remote voice.
- Sync: `WatchViewModel.applyTick` and desktop/web `applyTick` use playback-rate smoothing for small drift, seek only for large drift (>1.4 s online), fixed play/pause seek target.
- Subtitles: additional colours (red/blue/purple text, red/green bg), opacity/text/bold in all versions; web/desktop enable browser-exposed embedded text tracks.
- Update notices: `UpdateWorker` + WorkManager 6h periodic check, Atom feed fallback, release date in `UpdateInfo.publishedAt` shown in UI; desktop/web poll every 30 min + visibilitychange.
- Upload: pomf2.lain.la direct link across Android/Windows/Web; Telegram upload bot removed; unused old upload strings removed.
- Tabs and back history; typing banner; host approval + Snake game (Android).
- Final clean releases: v2.1.0 APK SHA256 `904fd25e1d6df3d6cd236879a08aa0478536f6b82c5d01846b19f5dc628f2498`; win-v1.2.0 EXE SHA256 `0ac6772efe73a3bbb640644e5c21ca8c7d7a279c9bdcdb74d1204f4a059b05bf`.
- Installed OpenCode skill `~/.config/opencode/skills/clean-repo-release-workflow/SKILL.md`.

## Clean release 1.0.0 (2026-12-18)
- Repository reset to a clean first public release `v1.0.0` / `win-v1.0.0`: all old releases/tags/workflow runs/release-notes deleted; version numbers set to 1.0.0 in gradle.properties, desktop/package.json, desktop/main.js and web/app.js; README download box updated.

## Revised 1.0.0 work (same version, no bump)
- Snake slower + D-pad spacing; Android PiP (`MainActivity` callbacks + manifest supportsPictureInPicture); subtitle overlay drawn in Compose from `onCues` (rounded/no stroke, opacity only background); bottom CC removed; Android custom chat keyboard; smaller room controls; 24 kHz ADPCM voice; Web/Windows approval protocol + pending dialog + waiting screen; Web/Windows JPEG screen share + Android JPEG viewer; Windows NSIS installer + compression/electronLanguages; update manifest `version.json` (jsDelivr/raw fallback) used by Android/Windows/Web; repo description rewritten.

## Web approval removal + kick/copy/share (same 1.0.0)
- Web host auto-accepts everyone; web guest sends `noapproval: true` in `hello` and never waits (approved=true). Android/Windows hosts auto-accept guests that send `noapproval`. Android/Windows guest still uses approval with Windows pending dialog/notification.
- New `kick` protocol message: host removes a member in Android (`kickPeer` in VoicePanel/Drawer), Web and Desktop (`kickPeer` button in People list); target guest shows kicked message and leaves. Host adds id to blocked set.
- Web/Desktop room bar has copy room link (`https://famo2004.github.io/wmt/?room=CODE`) and share buttons; web parses `?room=` and opens Join dialog prefilled.
- README/release notes note: use the same app version on all devices for best compatibility.

## UI/UX revision (same version 1.0.0, 2026-12-19)
- See `AUDIT.md` and `DECISIONS.md`. Implemented: full-bleed stage, live overlay chat lane + thin composer, Back -> draggable MiniPlayer + full-screen ChatHall, system IME (`adjustNothing`), portrait lock removed, compact Home with mode selector + Settings dialog (language/update/support/about), compact Film picker rows with poster, long-press selection + haptics, Copy title and Open link (TMDB search), README/release notes updated.
