# Changelog

## [2.1.0] - 2026-12-18
### Added
- Cross-platform ADPCM voice chat compatible between Android, Windows and Web; microphone button in the room bar on all three clients.
- Smooth playback sync using playback-rate correction instead of repeated seeks.
- Subtitles: more text/background colours; working opacity, text colour and bold settings; web enables embedded tracks when supported.
- Movie poster images for all 60 catalogue films in the Film picker.
- Background update check with WorkManager + Atom fallback on Android; periodic checks on Windows and Web; release date shown.

### Removed
- AI/DeepSeek chat, simulated assistant and WebView completely removed; only genre-based film picking remains.
- Telegram upload bot button removed from all versions.

### Fixed
- Film upload now returns real direct links via pomf2.lain.la on all versions.
- Update notifications with direct download buttons for Android APK, Windows EXE and Web PWA.

## [2.0.2] - 2026-12-17
### Added
- Host approval for joining rooms with pending-request dialog; waiting screen with a playable Snake game.
- Bottom tab navigation (Watch / AI picker / Support) with Back history returning to the previous page.
- Typing banner at the top of the video for everyone; typing still pauses the film.
- In-app update checker with notification, dialog and direct download buttons for Android APK, Windows EXE and Web PWA.
- Subtitle background opacity, text colour and bold text options.
- Simulated local DeepSeek-like assistant and fixed in-app DeepSeek WebView; responsive AI tab.
- Voice chat: 48 kHz AAC-LC (~21 ms frames), echo cancellation/noise suppression, low-latency non-blocking playback.

### Fixed
- Upload film now uses pomf2.lain.la with real direct video links (temp.sh/tmpfiles links were HTML pages and did not play on other devices).
- Full 33-language translations for all strings.

## [2.0.1] - 2026-12-17
### Fixed
- Corrected the WMT full name to "Watch Movies Together" in the app and documentation.
- Completed all UI translations for all 33 selectable languages.
- Cleaned SHA256SUMS formatting for release files.

### Added
- Persian description, features list and an all-versions download box in the GitHub README.
- Offline AI film recommender added to the Windows desktop client and the Web PWA.

## [2.0.0] - 2026-12-17
### Added
- New WMT logo, adaptive launcher icons (all densities), new white notification icon with purple accent colour.
- Both-have-the-film mode (mode 1): each device plays its own local copy; only controls and chat use the internet.
- Upload film and get a playback link (temp.sh and tmpfiles.org) plus direct hand-off to @catuploadbot on Telegram.
- Host can close the room for everyone (`room_closed`) and send all members back to the home screen.
- Recent rooms on the home screen with one-tap rejoin (stored in preferences, removable).
- Per-device subtitle size and background colour settings.
- AI film picker screen: favourite genres for both people, liked films, offline recommendation engine, and in-app DeepSeek WebView (captcha solved by the user).
- Language picker with 33 languages, RTL support, and translations for main world languages.
- Web PWA (GitHub Pages): online rooms, encrypted chat, direct links, sync, shared-film mode, subtitles, room closing.
- Windows desktop client updated to win-v1.1.0 with the same new features.

### Changed
- Faster sync and lower playback latency: tuned ExoPlayer buffering, nearest-sync seeks, 1-second ticks, tighter drift thresholds.
- Redesigned responsive gradient buttons and icon badges; no text clipping in narrow portrait screens.
- Emulator UI test covers the language picker and AI screen.

## [1.4.0] - 2026-12-17
### Added
- Join and leave notifications for room members.
### Changed
- App starts in portrait by default (rotate button still available); responsive chat panel width in portrait.
- GitHub repository renamed to `wmt`.

## [1.3.0] - 2026-12-17

### Added
- App opens in landscape by default (Home, Support and room), with a rotate button in the player bar to switch to portrait/landscape at any time.
- Names are mandatory: creating or joining any room requires a non-empty display name, with an inline error message.

### Changed
- Volume/brightness gestures rewritten: the right half of the video controls volume and the left half controls brightness, using the value at drag start (no jumpy/failed volume changes); swipe direction is decided after accumulating movement so vertical swipes are not mistaken for seeking.
- Opening the chat/voice panel now shrinks the film area smoothly (the panel sits beside the video instead of covering it with a dark scrim); the film stays visible and controllable while chatting.
- Larger, standard 48 dp touch targets for the overlay buttons (subtitles, jump-to-time, rotate); polished home hero banner.
- Emulator UI test now also checks: landscape start, required name error, room creation after entering a name, and that opening chat shrinks the film area.

### Notes
- A Windows (.exe) client is not included in this release; it is a separate desktop project planned as the next step.

## [1.2.0] - 2026-12-17

### Added
- Horizontal swipe on the video: swipe right to go forward, swipe left to go backward, with a live time preview HUD; double-tap right/left still jumps ±10 s and vertical swipes on the right/left control volume/brightness.
- Subtitles: detect and choose embedded subtitle tracks (including HLS/local files), turn subtitles off, or add an external SRT/VTT subtitle file from the phone. CC button in the player bar and "Subtitles" in the menu.
- Film library ("upload"): copy a film from the phone into the app's private storage (persists across sessions), play it later without picking it again, delete saved films. In Wi-Fi/LAN rooms and in online rooms where everyone is on the same Wi-Fi/hotspot, the library film is served to everyone over local HTTP.
- New app logo: blue/purple gradient adaptive icon with a film-frame + play mark, and a matching splash logo.
- Microphone quick button directly in the room top bar.
- Android instrumentation test for the main flow (home → create room → drawer → voice tab → back → join dialog → support → back) and an Emulator Test GitHub Actions workflow.

### Fixed
- Root cause of dead buttons / rooms not opening: replacing `LocalContext` with a configuration context hid the Activity from `LocalActivityResultRegistryOwner` / `LocalOnBackPressedDispatcherOwner`, so `rememberLauncherForActivityResult` and `BackHandler` threw an `IllegalStateException` and aborted the room screen. Both owners are now provided explicitly in `AppRoot`.
- Emulator UI test workflow now runs via `scripts/emulator_test.sh` and saves screenshots to the app media directory.

### Changed
- "Change film" now opens a source picker dialog: direct link, upload to library, or pick from the saved library.
- Online rooms can now share a local film over the local network too (requires all members on the same Wi-Fi/hotspot).
- Local file picker works in online rooms as well, not only in Wi-Fi mode.

## [1.1.0] - 2026-12-17

### Added
- Rooms for 1 to 8 people; participant list and automatic clock coordinator (master).
- Live voice chat: microphone button in the room panel streams AAC voice frames to everyone; turning a microphone on pauses the film for everyone.
- Typing in the chat pauses the film for everyone; typing indicator in chat.
- Screen sharing with MediaProjection + H.264 streaming to all room members (foreground service with stop action).
- Right-side slide-out room panel (closed by default) with Chat and Voice/People tabs; unread badge on the chat button.
- Blue and purple theme and a full UI redesign (gradient buttons, cards, glass overlay controls).
- Player gestures: swipe up/down on the right side = volume, on the left side = brightness; double-tap right = +10 s, double-tap left = -10 s; HUD overlay.
- Jump-to-time dialog (accepts SS, MM:SS, HH:MM:SS and Persian digits).
- Chat notifications with notification permission requested on first launch.
- Support screen with chat-style UI linked to Telegram @famo2004 (opens Telegram with the message text) and last crash report sharing.
- Crash logger and in-app error screen when a room fails to open.
- JVM unit tests for time parsing, sync policy and room encryption, run by CI.

### Changed
- Entering a room no longer forces an orientation change (a likely cause of the Create Room button issue); the cinema layout is full-screen by default.
- Offline Wi-Fi host now accepts up to 7 guests, relays messages between them and serves the video to all of them.
- Room sync now works with any number of participants: the smallest client id sends clock ticks, any participant can play/pause/seek.

### Fixed
- MQTT WebSocket handshake now sends the required `mqtt` subprotocol header.
- CI signing/package verification works with the current build-tools output format.

## [1.0.0] - 2026-12-17

### Added
- Online rooms with 8-character room code, share/copy actions.
- Direct video link playback (MP4 and HLS m3u8) streamed on both phones.
- Synchronized play/pause/seek/skip with host tick drift correction.
- In-room text chat.
- Offline Wi-Fi mode: host phone serves a local video file over local HTTP, guest streams it or uses its own local copy; controls and chat over local TCP with UDP auto-discovery.
- Fullscreen landscape player, custom controls, Persian and English languages.
