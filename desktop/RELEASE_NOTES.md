# WMT Desktop (Windows) — win-v1.0.0

Portable Windows client for WMT (Watch Movie Together). No installation needed: run `WMT-1.0.0-portable.exe`.

## What it does
- **Online rooms (up to 8 people)** — create a room or join with an 8-character code. Fully compatible with the Android app: same encrypted room protocol (AES-256-GCM with a key derived from the room code, relayed through `broker.emqx.io`), so Windows and Android users can watch together in the same room.
- **Mandatory name** — you must type your name before creating or joining a room.
- **Direct film links** — MP4 and HLS (`.m3u8` via hls.js) links streamed to everyone in sync.
- **Synchronized playback** — play, pause, seek, ±10 s, jump to time, automatic clock master (smallest client id) and 2-second drift checks, same as Android.
- **Chat** — right-side panel that shrinks the film instead of covering it; unread badge; desktop notifications for new messages.
- **Typing pauses the film** — like Android, starting to type in chat pauses playback for everyone.
- **Subtitles** — add an `.srt` or `.vtt` subtitle file (SRT is converted to VTT automatically) and switch it on/off.
- **Film library (upload inside the app)** — copy films from your computer into the app's storage so they stay available next time; delete anytime. A library film is served to everyone in the room over your local Wi-Fi (HTTP with Range support); everyone in the room must be on the same Wi-Fi/hotspot.
- **Player gestures** — drag right/left on the video to seek forward/backward with a time preview; double-click right/left for ±10 seconds; drag up/down on the right half for volume and on the left half for brightness; Space = play/pause, arrow keys = seek.
- **Support page** — chat-style support screen linked to Telegram `@famo2004` (opens Telegram/browser with the message text).
- Blue/purple theme, Persian RTL interface, standard 48 px controls, fullscreen button.

## Not included in this Windows version yet
- Live voice chat and screen sharing between Windows and Android are **not** available in this release (the Android app uses a custom AAC/H.264 stream format that needs a separate desktop implementation). The People tab shows a note about this.
- Embedded subtitle tracks of local MKV/MP4 files are not read by the built-in Chromium player; use an external `.srt` / `.vtt` file.
- The exe is not code-signed, so Windows SmartScreen may show a warning ("More info" → "Run anyway").

## Notes
- This is the first Windows build; it was compiled and its crypto/protocol helpers were unit-tested in CI, but the GUI was not run on a Windows desktop by the build agent. Please report any issue.
