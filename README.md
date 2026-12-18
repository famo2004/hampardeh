# WMT — تماشای هم‌زمان فیلم (Watch Movies Together)

**WMT مخفف Watch Movies Together است**: یک برنامه‌ی تماشای گروهی فیلم برای ۲ تا ۸ نفر روی اندروید، ویندوز و مرورگر (آیفون و اندروید) با چت، همگام‌سازی دقیق، زیرنویس، گفتگوی صوتی و اشتراک صفحه.

> **نکته‌ی مهم:** بهتر است همه‌ی اعضای اتاق از یک نسخه‌ی برنامه استفاده کنند تا بهترین هم‌خوانی و کمترین مشکل را داشته باشند.

## دانلود همه‌ی نسخه‌ها

| نسخه | دانلود | مناسب برای |
|---|---|---|
| اندروید `v1.0.0` | [WMT-v1.0.0-universal.apk](https://github.com/famo2004/wmt/releases/download/v1.0.0/WMT-v1.0.0-universal.apk) | اندروید ۸.۰ به بالا — یک فایل برای همه‌ی گوشی‌ها |
| ویندوز `win-v1.0.0` | [نصب‌کننده WMT-1.0.0-setup.exe](https://github.com/famo2004/wmt/releases/download/win-v1.0.0/WMT-1.0.0-setup.exe) · [نسخه پرتابل WMT-1.0.0-portable.exe](https://github.com/famo2004/wmt/releases/download/win-v1.0.0/WMT-1.0.0-portable.exe) | ویندوز ۱۰ و ۱۱ — نسخه نصبی یا پرتابل بدون نصب |
| وب / آیفون (PWA) | [باز کردن نسخه‌ی وب](https://famo2004.github.io/wmt/) | آیفون، اندروید و مرورگر — با «افزودن به صفحه‌ی اصلی» نصب می‌شود |
| همه‌ی انتشارها | [صفحه‌ی Releases](https://github.com/famo2004/wmt/releases) | نسخه‌های قبلی، یادداشت انتشار و فایل هش |

هش SHA-256 هر فایل در فایل `SHA256SUMS.txt` کنار همان انتشار قرار دارد.

## امکانات و آپشن‌های برنامه

- **اتاق آنلاین ۲ تا ۸ نفره**: ساختن اتاق با کد ۸ حرفی یا ورود با کد؛ پیام‌ها با AES-GCM و کلید ساخته‌شده از کد اتاق رمزگذاری می‌شوند.
- **تأیید ورود توسط میزبان**: مهمان تا وقتی میزبان اجازه نداده در صفحه‌ی انتظار می‌ماند و می‌تواند بازی مار بازی کند؛ میزبان درخواست‌ها را قبول یا رد می‌کند.
- **اعلان «در حال نوشتن» بالای صفحه**: وقتی کسی در حال تایپ است، بالای تصویر فیلم نشان داده می‌شود و فیلم برای همه متوقف می‌شود.
- **اعلان نسخه‌ی جدید و دانلود مستقیم**: برنامه نسخه‌های جدید را از گیت‌هاب بررسی می‌کند، نوتیف می‌دهد و دکمه‌ی دانلود مستقیم APK، نسخه‌ی ویندوز و نسخه‌ی وب نشان می‌دهد.
- **تب‌های جدا**: بخش تماشا، انتخاب فیلم و پشتیبانی هر کدام تب جداگانه دارند و دکمه‌ی برگشت به صفحه‌ی قبلی برمی‌گردد.
- **لینک مستقیم فیلم**: پخش MP4 و HLS (m3u8) روی همه‌ی دستگاه‌ها.
- **همگام‌سازی پخش**: پخش، توقف، جستجو و جلو/عقب ۱۰ ثانیه برای همه هم‌زمان؛ تیک‌های یک‌ثانیه‌ای و اصلاح خودکار اختلاف زمانی.
- **حالت «هر دو فیلم را داریم»**: هر دستگاه نسخه‌ی محلی خودش را پخش می‌کند و فقط پیام‌های کنترلی و چت از اینترنت رد می‌شود؛ هیچ دیتای ویدیویی مصرف نمی‌شود.
- **آپلود فیلم و گرفتن لینک پخش**: آپلود رایگان به `pomf2.lain.la` (تا ۱ گیگابایت، لینک مستقیم ویدیو که روی همه‌ی دستگاه‌ها پخش می‌شود).
- **چت اتاق**: پنل کناری ریسپانسیو با نشانگر تایپ، پیام‌های خوانده‌نشده و اعلان پیام؛ تایپ کردن فیلم را برای همه متوقف می‌کند.
- **گفتگوی صوتی**: میکروفون زنده در اتاق در هر سه نسخه (اندروید، ویندوز و وب) با کدک سبک و سازگار بین هر سه نسخه؛ روشن کردن میکروفون فیلم را متوقف می‌کند.
- **اشتراک صفحه**: نمایش صفحه‌ی گوشی برای همه‌ی اعضای اتاق با H.264 (اندروید).
- **زیرنویس**: انتخاب زیرنویس داخلی فیلم یا افزودن فایل SRT/VTT، تنظیم اندازه، پس‌زمینه، شفافیت پس‌زمینه، رنگ متن و ضخیم بودن (بولد) برای هر دستگاه.
- **کتابخانه‌ی فیلم**: ذخیره‌ی فیلم در حافظه‌ی برنامه و پخش بعدی؛ پخش روی وای‌فای محلی برای اعضای اتاق.
- **حالت آفلاین روی وای‌فای/هات‌اسپات**: میزبان فیلم را روی شبکه‌ی محلی پخش می‌کند، مهمان‌ها بدون اینترنت وصل می‌شوند.
- **حذف عضو توسط میزبان** و **کپی لینک و اشتراک‌گذاری اتاق** در وب و ویندوز اضافه شد؛ مهمان نسخه‌ی وب بدون نیاز به تأیید وارد اتاق می‌شود.
- **بستن اتاق برای همه**: میزبان اتاق را می‌بندد و همه به صفحه‌ی اصلی برمی‌گردند.
- **اتاق‌های اخیر**: ذخیره‌ی اتاق‌های قبلی و ورود دوباره بدون وارد کردن کد.
- **انتخاب فیلم**: انتخاب ژانرهای مورد علاقه‌ی خود و پارتنر و فیلم‌های پسندیده‌ی قبلی و دیدن پیشنهادها از کاتالوگ داخلی همراه با عکس پوستر فیلم.
- **۳۳ زبان با انتخابگر زبان**: فارسی، انگلیسی، عربی، ترکی، روسی، آلمانی، فرانسوی، اسپانیایی، پرتغالی، چینی، ژاپنی، کره‌ای، هندی، اردو، اندونزیایی و زبان‌های دیگر با پشتیبانی راست‌به‌چپ.
- **حالت پنجره کوچک (تصویر در تصویر)**: با بیرون رفتن از برنامه در حین تماشا، فیلم در پنجره‌ی کوچک روی برنامه‌های دیگر باز می‌ماند و اتاق بسته نمی‌شود.
- **حرکات لمسی پخش‌کننده**: کشیدن افقی برای جستجو، کشیدن عمودی برای صدا و نور، دوبار لمس برای ۱۰± ثانیه، رفتن به زمان دلخواه.
- **پشتیبانی**: صفحه‌ی چت‌مانند متصل به تلگرام `@famo2004` و ارسال گزارش خطای آخر برنامه.
- **ظاهر و برند جدید**: لوگو، آیکون‌های adaptive و تک‌رنگ اندروید، آیکون نوتیفیکیشن سفید با رنگ ارغوانی و دکمه‌های گرادیانی بازطراحی‌شده.

> نسخه‌ی وب در فاز اول گفتگوی صوتی و اشتراک صفحه ندارد. نسخه‌ی ویندوز گفتگوی صوتی و اشتراک صفحه ندارد، ولی بقیه‌ی امکانات بالا را دارد.

## English

## Features

- **Rooms for 1 to 8 people** – create a room and share the 8-character room code (copy/share), or join with a code. The participant list shows who is in the room and who keeps the playback clock (host / master).
- **Direct film links** – paste a direct video URL (MP4 or HLS `m3u8`) and everyone streams it; nothing is uploaded.
- **Synchronized playback** – any participant can play, pause, seek and skip ±10 seconds. The clock master sends a position check every 2 seconds so everyone stays in sync; if the master leaves, another participant takes over automatically.
- **Voice chat** – turn on your microphone in the room panel to talk live. Turning on a microphone pauses the film for everyone. While your microphone is on, incoming voices are muted to reduce echo.
- **Typing pauses the film** – when someone types a chat message, playback pauses for everyone and a typing indicator is shown.
- **Right-side room panel** – chat and voice/people live in a slide-out panel on the right. It is closed by default so the film gets the whole screen; the chat button shows an unread badge.
- **Chat notifications** – notification permission is requested on first launch; new chat messages show a notification.
- **Screen sharing** – share your phone screen with the room (foreground service with a Stop action, H.264 stream).
- **Player gestures** – swipe right to go forward and swipe left to go backward (with a time preview HUD); swipe up/down on the right half for volume, on the left half for brightness; double-tap right for +10 seconds, left for -10 seconds; tap to show/hide controls. The chat/voice panel sits beside the film and shrinks it instead of covering it.
- **Subtitles** – choose an embedded subtitle track of the film, turn subtitles off, or add an external `.srt` / `.vtt` subtitle file from the phone (CC button on the player bar or Subtitles in the menu).
- **Landscape-first UI** – the app starts in landscape; a rotate button switches between landscape and portrait at any time. A display name is required before entering any room.
- **Film library (upload in the app)** – "Change film" opens a source picker: paste a direct link, upload a film from the phone into the app's private storage (kept for next sessions, delete anytime), or choose a saved film. In Wi-Fi rooms and in online rooms where everyone shares the same Wi-Fi/hotspot, the film is served to everyone over local HTTP.
- **Jump to time** – enter a time such as `12:34` or `1:05:20` (Persian digits accepted) to seek there.
- **Offline Wi-Fi mode** – the host phone picks a video from storage and serves it on the local network to up to 7 guests with no internet connection; guests can also pick their own local copy of the film. Chat, voice and screen share work over the local network too.
- **Support page** – a chat-style screen linked to Telegram `@famo2004`; it can open Telegram with your message pre-filled and can copy/send the last error report.
- **Both have the film mode:** each device plays its own local copy of the film; only control messages and chat travel over the internet — no video data is used.
- **Upload film and get a link:** free upload to pomf2.lain.la (up to 1 GB) returning a real direct video link that plays on Android, Windows and Web.
- **Close room for everyone:** the host can close the room; all members are notified (`room_closed`) and returned home.
- **Recent rooms:** the home screen remembers your last rooms and lets you rejoin without typing the code (saved locally, removable).
- **Subtitle appearance:** per-device subtitle size (10–40) and background colour (none, black, purple, yellow, blue).
- **Film picker:** choose genres for you and your partner plus liked films, get suggestions from the offline catalogue with a poster image for every film.
- **33 languages** with a searchable-style picker and RTL support (Persian, English, Arabic, Turkish, Russian, German, French, Spanish, Portuguese, Chinese, Hindi, Urdu, Indonesian and more; main languages translated, missing strings fall back to English).
- **New WMT brand:** logo, adaptive and monochrome launcher icons and a white notification icon with purple accent colour.
- **Faster sync:** tuned buffering, nearest-sync seeks, 1-second ticks and tighter drift thresholds.

## Download and install

1. Open the [latest release](https://github.com/famo2004/hampardeh/releases/latest) and download the APK file listed there (one universal APK).
2. When Android asks, allow installing unknown apps for your browser or file manager.
3. Open the APK and install it. Later versions install over the old one and keep app data.

The release page includes `SHA256SUMS.txt` if you want to verify the download.

## How to use

### Online

1. Everyone needs internet. Enter your name on the home screen (optional).
2. On the host phone: **Create new room**, then share the room code with your friends (copy or share button).
3. On the other phones: **Join with code** and enter the code. Up to 8 people in total can join.
4. Anyone can press the link icon and paste a direct video link. All phones load it paused; press play on any phone and the others follow.
5. Tap the chat icon (top bar) or the people badge to open the right-side panel for chat, voice and the participant list.

### Offline (no internet)

1. Turn on the hotspot on the host phone and connect the guest phones to it, or connect all phones to the same Wi-Fi router (no internet needed).
2. On the host phone: **Host the film**, pick the video file, and read the host IP address shown on screen (tap it to copy).
3. On guest phones: **Join a host**, let it find the host automatically or type the host IP, then connect. Optionally pick the same film on the guest phone too.
4. The host chooses the video file; all phones play it in sync, chat/voice/screen share work over the local network.

## Requirements and permissions

- Android 8.0 (API 26) or newer.
- `INTERNET` – online rooms and local sockets for Wi-Fi mode.
- `POST_NOTIFICATIONS` – requested on first launch for chat notifications and the screen-share notification.
- `RECORD_AUDIO` – requested when you turn on the microphone for voice chat.
- `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PROJECTION` – keeps screen sharing running with a visible notification while you share.
- File access uses the system file picker; the app does not request storage permission. No camera or location access.

## Privacy

- **Online:** text messages, playback controls, chat, voice frames and screen frames are encrypted with AES-GCM using a key derived from the room code and relayed through the public MQTT broker `wss://broker.emqx.io:8084/mqtt`. Anyone who knows the room code can join, so share it privately. Chat messages, voice and screen frames are kept in memory only; chat history is not stored on disk.
- **Offline Wi-Fi:** traffic stays on your local network and is not encrypted. Use it on your own hotspot or a trusted Wi-Fi.
- **Support:** messages are stored locally on your phone; when you send one, it is opened in Telegram and delivered through your Telegram account. The last crash report stays on the device until you delete it or send it.
- The app has no analytics, ads or tracking. `allowBackup` is disabled.

## Known limitations

- The online relay is a free public broker; if it is blocked or down, online rooms will not connect. There is no fallback server.
- Only direct video URLs work. Web pages, Google Drive share pages, DRM-protected streams and similar links do not play directly.
- Sync is best-effort (typically a fraction of a second apart), not frame-exact. Initial buffering on a phone can take a moment, after which it catches up.
- Live voice and screen sharing have not been tested on real devices yet. Voice quality and latency depend on the broker and network; while your microphone is on, other voices are muted to avoid echo; headphones are recommended. Voice is mono 16 kHz AAC (~32 kbit/s), screen share is H.264 at max 960 px, 15 fps, ~800 kbit/s. A phone that joins an active screen share may wait up to a second (or until the screen changes) for a key frame.
- In Wi-Fi mode the host phone must keep the app open in the foreground (the screen may need to stay on) to serve the film.
- If the host phone's local address is hidden by the system, the IP list may be empty; you can read the IP from the phone's Wi-Fi settings instead. Automatic discovery uses UDP broadcast and may not work on every network; typing the IP always works.
- The brightness gesture changes the brightness of this app's window only and resets when you leave the room.
- Saving a film in the library copies it into the app's private storage, using extra phone storage; the copy is removed when the app is uninstalled.
- Sharing a local/library film inside an online room only works when all members are on the same Wi-Fi/hotspot. Watching a local film over the internet without uploading is not possible without a media server; use a direct link for that.
- External subtitle files (SRT/VTT) are local to the phone that adds them; embedded subtitle tracks inside the film are available to everyone.
- A message written on the Support page opens Telegram with the text; you still press Send in Telegram to deliver it to `@famo2004`. Replies arrive in your Telegram app, not inside WMT.
- Background playback is not a goal; leaving the app can stop the session (screen sharing keeps running as a foreground service until stopped).
- In the web PWA, voice chat and screen sharing are not available yet, and uploading from the browser depends on the host allowing CORS (if it fails, use a direct link or the Telegram bot).


## Web PWA (iPhone / browser)

The installable web app is published on GitHub Pages: https://famo2004.github.io/wmt/ — open it in Safari/Chrome and choose "Add to Home Screen". It supports online rooms (encrypted, compatible with Android and Windows), direct MP4/HLS links, chat, synchronization, both-have-the-film mode (each device opens its own file), external SRT/VTT subtitles with size/background/opacity/text colour/bold, recent rooms, room closing, uploading a film to get a direct link, update banner with direct downloads, separate Watch/Film picker/Support tabs, voice chat, and the film picker with posters. Voice chat and screen sharing are not included in the first web phase.

## Windows desktop client

A portable Windows client is available from the [Windows release](https://github.com/famo2004/wmt/releases/tag/win-v1.0.0) (`WMT-1.0.0-portable.exe`, no installation needed; built from the `desktop/` Electron project). It is compatible with Android online rooms (same encrypted room protocol) and supports: up to 8 people per room, mandatory name, direct MP4/HLS links, synchronized playback/seek/jump-to-time, chat in a right-side panel that shrinks the film, typing pauses the film, desktop notifications, external SRT/VTT subtitles with size/background/opacity/text colour/bold, persistent film library shared over local Wi-Fi, both-have-the-film mode, closing the room for everyone, recent rooms, upload-to-link (pomf2.lain.la), separate Watch/Film picker/Support tabs, an update banner with direct downloads, a complete film picker with posters, voice chat, player gestures and Telegram support page. Screen sharing is not available in the Windows client yet, and embedded subtitles of local files are not read (use an SRT/VTT file). Build it with the `Windows Build` GitHub Actions workflow.

## Build

Releases are built and signed by GitHub Actions (`.github/workflows/release.yml`). CI also runs JVM unit tests and a compile gate on every push (`.github/workflows/verify.yml`). For local builds: JDK 17 + Gradle 8.11.1, then `gradle :app:assembleRelease` (unsigned unless you provide `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).

## Tech stack

- Kotlin 2.0.21, Jetpack Compose (BOM 2024.12.01), Material 3
- AndroidX Media3 1.5.1 (ExoPlayer, HLS, PlayerView, subtitles via SubtitleConfiguration and track selection)
- OkHttp 4.12.0 with a small built-in MQTT-over-WebSocket client
- MediaCodec / AudioRecord / AudioTrack for AAC voice streaming
- MediaProjection + MediaCodec H.264 for screen sharing
- Local HTTP video server with Range support and TCP/UDP LAN sync implemented with standard Java sockets
- JUnit 4.13.2 for JVM unit tests, Compose UI Test + AndroidX Test Runner for the emulator UI test workflow (`.github/workflows/emulator.yml`)

## Credits

- Vazirmatn font by Saber Rastikerdar — SIL Open Font License 1.1.

## License

Personal project — all rights reserved.

© 2026 famo2004
