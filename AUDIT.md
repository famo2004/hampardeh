# AUDIT — WMT Android UI/UX revision

- **Stack:** Kotlin 2.0.21, Jetpack Compose (BOM 2024.12.01), Material 3, Media3/ExoPlayer 1.5.1, minSdk 26, targetSdk 35, edge-to-edge enabled in `MainActivity`.
- **Room panel:** previously a right-side `DrawerPanel` overlay that shrank the film area (`contentW = fullW - sideDrawerW`) with Chat and Voice/People tabs; it was removed in favor of a live overlay lane + composer and a full-screen `ChatHall`. The film is always full-bleed (`WatchScreen` root `Box`).
- **Player/session:** `WatchViewModel` owns ExoPlayer, transport, sync, chat, voice and screen share. It is now created and retained in `AppRoot` for the whole room session (not closed when minimizing) and renders via `PlayerView` in FULL (WatchScreen) or as a small draggable `MiniPlayer` overlay above all in-app screens.
- **Chat:** one source of truth `WatchUiState.messages`; overlay lane derives transient lines from newly received messages only (no history replay); Hall renders the full in-memory history.
- **Keyboard:** custom in-app keyboard removed; system IME is used (manifest `adjustNothing`, `imePadding` only on composer/Hall). Previously custom keyboard was implemented inside `ChatPanel`.
- **Orientation:** manifest had `screenOrientation="portrait"`; removed so sensor/system auto-rotate works. Configuration changes are handled by `configChanges` so the ViewModel/player survive rotation.
- **Modes:** online card and "both have film" were separate cards; now one segmented Online/Wi-Fi selector and a compact both-local toggle inside Online.
- **Home:** hero banner and three long cards removed; compact header, capability chips, name chip/input, one mode card with primary/secondary CTA above fold; language/update/support/about moved into a Settings dialog with update dot.
- **Picker:** genre rows now horizontally scrollable compact chips, results are compact rows (56x84 poster), long-press selects with haptics, detail sheet has Copy title and Open link (TMDB search URL, configurable in code), clipboard/haptics handled.
- **Local Wi-Fi chat:** LAN transport carries the same chat/sync messages; composer works in LAN rooms too.
- **Unchanged:** room encryption (AES-GCM with room code), MQTT relay, LAN HTTP video server, sync protocol, voice ADPCM, screen share, room code format, 8 participants, language persistence, update check.
- **Manifest:** `supportsPictureInPicture=true`, `resizeableActivity=true`, `enableOnBackInvokedCallback=true`, `windowSoftInputMode=adjustNothing`.
