# Kestriel — Product Spec (v1)

Source of truth for the native Android app. Do not silently drop features.
If a platform limit blocks a feature, document the limit and ship the closest valid alternative.

## Vision

Premium, lightweight, stable all-in-one media application for a **single user**:

1. Core media player (audio + video, broad format support via Media3)
2. Media library (scan, metadata, playlists, favorites, sort/filter)
3. Private media vault (real AES-GCM, password, app-private storage)
4. In-app browser (tabs, address, history, clipboard URL)
5. IDM-style download manager (queue, pause/resume, destinations)
6. Cobalt integration (self-hosted instance URL + API key; no DRM circumvention claims)
7. Premium Compose UI
8. Efficient architecture, testable pure logic where possible

## Non-goals (v1)

- Multi-user accounts / cloud sync of personal media
- DRM removal
- Shipping a web-only PWA as the product
- Pretending unsupported containers play when Media3 cannot decode them

## 1. Core Media Player

- Media3 ExoPlayer / MediaSession
- Containers/codecs: everything Media3 + device decoders support; surface honest errors for the rest
- Controls: play/pause, prev/next, seek, speed, volume, fullscreen, aspect ratio, subtitle track, audio track, repeat, shuffle
- Resume position per item
- Background audio via MediaSession service
- Picture-in-Picture where system supports it
- Large files: stream from URI / file descriptor; do not load entire file into RAM for playback

## 2. Library

- User-triggered scan (SAF folder / MediaStore); no silent full-disk scrape without permission
- Metadata: name, size, duration, added, last played, kind
- Playlists, favorites
- Sort: name, size, date added, last played (asc/desc)
- Filter: all / video / audio / favorites
- Search by name

## 3. Vault (BC hybrid)

- **B**: exportable sealed file (header + AES-GCM frames)
- **C**: app-private encrypted storage (no hide path only)
- Password to key derivation (PBKDF2); data key wrapped
- Import from library / completed download / file picker
- Wrong password or tamper - hard fail, no partial plaintext leak
- Optional Rust/JNI seal path post-v1; Kotlin Security Crypto is v1 default

## 4. Browser

- WebView tabs, address bar, history, bookmarks
- Clipboard URL detection into grab/download flow
- Sites that block embedding: show blocked state + open external / probe URL
- Server-side or in-app probe for direct media links; SSRF-safe URL rules for any proxy

## 5. Download Manager

- Queue with concurrency limit (default 2)
- States: waiting, processing, downloading, paused, completed, failed, cancelled
- HTTP Range pause/resume; if server ignores Range, restart and say so
- Destination: library or vault
- Cobalt path for supported sites; direct HTTP otherwise
- Duplicate detection for active tasks

## 6. Cobalt

- User configures base URL (+ optional API key)
- Parse tunnel / redirect / picker / error statuses
- Quality / format selection when API returns options
- Do not bundle or hard-require public bot-protected endpoints

## 7. UI

- Jetpack Compose, dark default + light
- Primary navigation: Library, Playlists, Vault, Browser, Downloads
- Theater / player chrome with essential controls
- Grab sheet for URL to probe / Cobalt / enqueue

## 8. Architecture

- Domain packages over framework details
- Room for library/playlists/tasks metadata; DataStore for settings
- WorkManager + foreground service for downloads and durable work
- Pure Kotlin for sort, queue machine, cobalt parse, vault framing — unit tested on JVM
- GitHub Actions produces APK artifacts; release tag v1.0.0 when feature bar met

## 9. Testing bar

- Unit tests: sort/filter, download state machine, cobalt parse, vault seal round-trip
- Instrumentation later: playback smoke, permission flows
- No silent omission of SPEC features; gaps listed in release notes

## Release

- v1.0.0: debug/release APK via CI, core player + library + vault + downloads + basic browser + Cobalt client wired
- Signing secrets required for Play-ready release builds
