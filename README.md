# Watch Movie Together (WMT)

WMT (Watch Movie Together) is a small Android app for two people to watch a film together in sync and chat in the same room, either online with a direct video link or offline on a local Wi-Fi/hotspot.

[Download the latest release](https://github.com/famo2004/hampardeh/releases/latest) · Android 8.0+ · Persian and English

## Features

- **Online rooms** – create a room and share the 8-character room code, or join with a code.
- **Direct film links** – paste a direct video URL (MP4 or HLS `m3u8`) and both phones stream it; nothing is uploaded.
- **Synchronized playback** – play, pause, seek and ±10 second skips are sent to the other phone. The room creator (host) sends a position check every 2 seconds so the guest does not drift away.
- **Chat** – text messages inside the room, shown next to the video.
- **Offline Wi-Fi mode** – the host phone picks a video from its own storage and serves it on the local network; the guest phone streams from the host phone's IP address with no internet connection. The guest can also pick its own copy of the film on its phone and only sync controls.
- **Fullscreen player** – landscape fullscreen with custom controls, slider and time display.
- **Persian and English UI** – switch language from the home screen.

## Download and install

1. Open the [latest release](https://github.com/famo2004/hampardeh/releases/latest) and download the APK file listed there (one universal APK).
2. When Android asks, allow installing unknown apps for your browser or file manager.
3. Open the APK and install it. Later versions install over the old one and keep app data.

The release page includes `SHA256SUMS.txt` if you want to verify the download.

## How to use

### Online

1. Both phones need internet.
2. On the host phone: **Create new room**, then send the room code to your partner (copy or share button).
3. On the partner phone: **Join with code** and enter the code.
4. Either side can press the link icon and paste a direct video link. Both phones load it paused; press play on either phone and the other follows.

### Offline (no internet)

1. Turn on the hotspot on the host phone and connect the guest phone to it, or connect both phones to the same Wi-Fi router (no internet needed).
2. On the host phone: **Host the film**, pick the video file, and read the host IP address shown on screen.
3. On the guest phone: **Join a host**, let it find the host automatically or type the host IP, then connect. Optionally pick the same film on the guest phone too.
4. The host chooses the video file; both phones play it in sync and the chat works over the local network.

## Requirements and permissions

- Android 8.0 (API 26) or newer.
- Permission: `INTERNET` (online rooms, and local network sockets for Wi-Fi mode).
- File access uses the system file picker; the app does not request storage permission.
- No camera or microphone permission is requested; there is no video call, only film playback and text chat.

## Privacy

- **Online:** messages (chat, playback controls, room state) are encrypted with AES-GCM using a key derived from the room code, then relayed through the public MQTT broker `wss://broker.emqx.io:8084/mqtt`. Anyone who knows the room code can join, so share it privately. Chat messages are kept in memory only and are not stored on disk.
- **Offline Wi-Fi:** traffic stays on your local network and is not encrypted. Use it on your own hotspot or a trusted Wi-Fi.
- The app has no analytics, ads or tracking. `allowBackup` is disabled.

## Known limitations

- The online relay is a free public broker; if it is blocked or down, online rooms will not connect. There is no fallback server.
- Only direct video URLs work. Web pages, Google Drive share pages, DRM-protected streams and similar links do not play directly.
- Sync is best-effort (typically a fraction of a second apart), not frame-exact. Initial buffering on the guest phone can take a moment, after which it catches up.
- In Wi-Fi mode the host phone must keep the app open in the foreground (the screen may need to stay on) to serve the film.
- If the host phone's local address is hidden by the system, the IP list may be empty; you can read the IP from the phone's Wi-Fi settings instead. Automatic discovery uses UDP broadcast and may not work on every network; typing the IP always works.
- Background playback is not a goal; leaving the app can stop the session.

## Build

Releases are built and signed by GitHub Actions (`.github/workflows/release.yml`). For local builds: JDK 17 + Gradle 8.11.1, then `gradle :app:assembleRelease` (unsigned unless you provide `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).

## Tech stack

- Kotlin 2.0.21, Jetpack Compose (BOM 2024.12.01), Material 3
- AndroidX Media3 1.5.1 (ExoPlayer, HLS, PlayerView)
- OkHttp 4.12.0 with a small built-in MQTT-over-WebSocket client
- Local HTTP video server with Range support and TCP/UDP LAN sync implemented with standard Java sockets

## Credits

- Vazirmatn font by Saber Rastikerdar — SIL Open Font License 1.1.

## License

Personal project — all rights reserved.

© 2026 famo2004
