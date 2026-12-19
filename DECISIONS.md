# DECISIONS — WMT UI/UX revision

- **D-01 Player host:** kept a single `WatchViewModel` hoisted in `AppRoot`; FULL uses `WatchScreen` PlayerView and MINI uses `MiniPlayer` PlayerView bound to the same ExoPlayer (no new dependency; Media3 reattaches surface without recreating the player). Audio/connection continue when minimized.
- **D-02 Chat UI:** removed the side drawer; adopted live overlay lane (no backgrounds, lower third, 3.5 s hold) plus full-screen Chat Hall on Back. Existing message model reused; no protocol change.
- **D-03 IME:** replaced custom keyboard with system IME (`adjustNothing` + `imePadding` on composer/Hall) per FND-6/FND-7. The earlier custom keyboard requirement was superseded by this spec.
- **D-04 Orientation:** removed portrait lock; manifest handles config changes so player/state survive rotation.
- **D-05 Home modes:** merged the two online cards into one Online mode with a compact "both have film · no data use" toggle; Wi-Fi mode has its own Host/Connect labels.
- **D-06 Settings:** moved language, update check, support and about into a Settings dialog on Home; bottom navigation reduced to Watch and Film picker. Update check still posts system notification; update badge dot shown on settings icon.
- **D-07 Picker links:** outbound link uses TMDB search page URL (no unlicensed download source); no new dependencies (posters remain bundled drawables).
- **D-08 Mini-player chrome:** video + sync dot + paused glyph + unread badge; position kept in memory (normalized clamping at layout bounds), TalkBack custom corner actions. No persisted position across app restarts.
- **D-09 Chat burst/rate:** local send limited to one message per ~450 ms; lane caps at 4 portrait / 3 landscape lines.
- **D-10 Support tab:** removed from bottom bar (HOME-6 optional adoption) and moved to Settings.
- **D-11 Security note (out of scope):** room-code-derived AES key remains unchanged as required; 40-bit code entropy documented in AUDIT as a future improvement.
- **D-12 Poster licensing:** existing bundled poster images from previous work kept; licensing should be reviewed before store distribution.
