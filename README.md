# KomaroChess

A complete, offline Android chess application by **Fred-Systems**, built around the Aetheris chessboard and engine family with a multi-commentator voice layer inspired by the Dmitlichess Chrome extension.

KomaroChess is a real, playable app: no accounts, no servers, no online gameplay dependency, and no network access required after installation.

## Features

### Play
- Aetheris chessboard and Lichess artwork reused from the Aetheris project (piece designs, board themes, legal-move and last-move highlights, check highlight, slide animations, tap and drag input).
- Full chess rules via `chesslib`: castling, en passant, promotion (with a piece chooser), check, checkmate, stalemate, draw, undo/redo, board flip, move list.
- Two offline engines:
  - **Aetheris Classic** (default) — native JNI engine, classical profile, bundled `libaetheris.so` for arm64-v8a and armeabi-v7a.
  - **Stockfish sf_19** — real official native UCI binary bundled for arm64-v8a and armeabi-v7a, driven over stdin/stdout on a background thread so the UI never blocks.
- Eight Stockfish strength levels (Beginner → Extreme) mapped to `Skill Level`, `UCI_LimitStrength` and `UCI_Elo`. The level selector affects Stockfish only.
- Offline opening book generated from Lichess's CC0 `chess-openings` ECO data, with weighted, randomized move selection and recent-move avoidance. Toggleable in Settings.
- New game as White, Black or random; engine selection available directly from the Play screen.

### Voices and soundboard
- Multi-commentator architecture supporting any number of voices. Four descriptors are built in: Dmitri Komarov, Maurice Ashley, Yasser Seirawan and John Chernoff ("ZugAddict").
- Four gameplay modes: single commentator, random commentator, rotation, silent. Individual commentators can be enabled/disabled.
- Context-sensitive commentary selection from SAN, capture/check/checkmate/castling/promotion/opening/game-end flags, with weighted random choice.
- Thumbs-up increases selection weight; thumbs-down decreases it; star adds to Favorites. These are independent and stored per clip and per commentator in Room.
- Queue-based playback with no overlap, stop/pause, adjustable volume and master on/off.
- Searchable soundboard: by name/key, category, commentator and playback history; browse all, recent, popular or favorites; play all favorites.
- Offline library import from a ZIP or a folder (SAF) with progress and storage information.

### Design
- Jetpack Compose + Material 3, with light, dark and system themes.
- Designed for narrow phones such as the **DuoQin F21 Pro** (Android 11 / SDK 30): board fills the available width, controls wrap instead of horizontal scrolling, compact navigation bar, system-bar-aware edge-to-edge layout.
- Also scales to tablets and larger displays.

## Important: voice recordings are NOT bundled

The source project [dmitlichess](https://github.com/vincentsimard/dmitlichess) is licensed WTFPL, but that license covers the **extension source code**. The four voice libraries it contains (~8,800 `.ogg` clips) were, by the project's own README, *extracted* from third-party streams/clips. No permission from the four speakers or the broadcasters is documented, and the add-on store listing does not grant redistribution rights for the recordings themselves.

Bundling those recordings in a redistributed APK would therefore not be legally defensible. KomaroChess consequently ships **no voice recordings**. The complete audio subsystem is implemented and works as soon as a legally obtained library is imported:

1. Open **Voices → Import voice libraries**.
2. Import a ZIP or folder laid out as `<commentator-id>/meta.json` plus `<commentator-id>/*.ogg`, matching the Dmitlichess `meta.json` format (`{"name": ..., "icon": ..., "sounds": {"<key>": ["file.ogg", ...]}}`).
3. The library is indexed locally, works fully offline, and can be searched, rated, starred and used for gameplay commentary.

If you hold written redistribution permission, you may add the authorized files to a distribution ZIP and point users at it. See [docs/COMMENTATOR_LIBRARIES.md](docs/COMMENTATOR_LIBRARIES.md).

## Build

Requirements: Android Studio / Android SDK 35, NDK is **not** required for the app build (native libraries are prebuilt from upstream sources), JDK 17+.

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

To produce a **signed** release, provide the signing environment (never commit these values):

```bash
export KOMARO_KEYSTORE_PATH=/path/to/komarochess-release.jks
export KOMARO_KEYSTORE_PASSWORD='...'
export KOMARO_KEY_ALIAS=komarochess
export KOMARO_KEY_PASSWORD='...'
./gradlew assembleRelease
```

Output: `app/build/outputs/apk/release/app-release.apk`. Verify with:

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

## Architecture

```
app/src/main/java/com/fredsystems/komarochess/
├── chess/        BoardState model, reusable ChessBoard, SAN generator, themes and piece sets
├── engine/       Aetheris Classic JNI wrapper, Stockfish UCI process and level table
├── book/         CC0 ECO/PGN opening tree with weighted selection
├── audio/        Multi-commentator libraries, selector, queue, move sounds
├── data/         Room database (ratings, favorites, history) and DataStore preferences
├── viewmodel/    Game state, move application, engine scheduling
└── ui/           Play, Soundboard, Favorites, Voices, Settings screens
```

## Testing

`./gradlew testDebugUnitTest` runs JVM tests covering chess rules (castling, en passant, promotion, checkmate, SAN generation), commentary selection (ratings, repetition, modes, levels) and opening-book path selection. No device tests are included because no emulator/system image is available in the build environment; on-device verification on the DuoQin F21 Pro is recommended before publication to your own users.

## Licenses and attribution

See [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) and the files in `docs/licenses/`.

- Application code that reuses Aetheris: **GPLv3** (same license as the upstream project). Full text in `LICENSE`.
- Aetheris Classic native engine: GPLv3; C++ sources included in `app/src/main/cpp/`.
- Stockfish sf_19: **GPLv3**; binaries from official releases, with `Copying.txt` and `AUTHORS` in `docs/licenses/`.
- Lichess chess openings: **CC0-1.0**; source TSVs in `app/src/main/assets/book/`.
- Lichess cburnett and other piece sets: GPLv2+/CC BY-SA 3.0; attribution in `app/src/main/assets/pieces/ATTRIBUTION.txt`.
- Move/check/capture sounds: synthesized for this project; no third-party audio.

Developed by **Fred-Systems**.
