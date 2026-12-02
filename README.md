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

## Additional features (v1.1.4)

- **Smart search** in the soundboard: ranked, multi-token and typo-tolerant search over clip names, keys, phrases, categories and commentator names.
- **Move sound packs**: Classic, Aetheris-style, Wood, Digital, Soft, plus an import slot for legally obtained Lichess sounds. Audio mode can be Both, Moves only, Commentary only or Silent.
- **Commentary timing**: Wait (finish before the next), Catch up (queue every move) or Current move (skip stale comments).
- **Twelve Stockfish levels** up to Maximum, and selectable playing **personalities** (commentators, historic masters and archetypes) with distinct engine parameters, Elo labels, profile images and user uploads.
- **Custom commentators**: record your own clips for fifteen move situations, choose whether a situation has one clip or several for variety, add a gallery image, and use them in gameplay.
- **Save/load games in progress**, edit or cancel a pending promotion, and a **commentary log** below the board with replay of individual comments or replay-all while the board replays the moves in order.

See [docs/ART_CREDITS.md](docs/ART_CREDITS.md) for portrait and sound licensing.

## v1.1.10 changes

Smart-search suggestions close when tapped or when Search is pressed. The custom-commentator editor has readable text and 57 common SAN situations. Balanced and Maximum personas have distinct original robot art; photo galleries support swipe with per-image credits. Density can be raised or lowered with a reset button, opening-book randomness has a slider, the splash screen has animated rings/particles, and log comments can be hearted into Favorites.

## v1.1.9 fixes

Soundboard playback state now tracks the exact recording path via collected state, so only the playing clip is marked and it can be paused/resumed; duplicate labels no longer light up together. Search is backed by a cached clip index, Import & Add scrolls with readable text, the clock restarts on New Game, and short (`O-O`) vs long (`O-O-O`) castling selects the correct commentary.

## v1.1.8 changes

Soundboard filters are hidden until **Show filters** is tapped; search stays visible and offers live suggestions. Voices previews a random clip each time, and Import & Add explains each option. The custom-commentator editor has its own solid background. A new **Interrupt** commentary mode stops the current clip and immediately speaks the latest move. Interface density has a wide slider, ten color palettes with previews are available, Green is the default board theme, and a clock button on the Play screen opens full clock setup.

## v1.1.7 fixes

Filter rows now scroll horizontally instead of stretching, the soundboard has a Show all/reset control and all categories, the commentary log dialog scrolls including its action buttons, and update notes scroll. Knight SAN is now `Nf3` instead of `Kf3`. Added a fully customizable clock (presets plus minutes/increment/delay/time-per-move) for engine games, a play-a-friend mode that flips the board each move, and continuous analysis/evaluation while those panels are enabled.

## v1.1.6 fixes

Personality selection is now persisted reliably (the dialog no longer cancels its own save). Board flipping now works and choosing Black auto-flips; move animation no longer re-triggers on navigation. The opening book can be toggled from the Play screen. Engine lines show SAN and numeric evaluations, and the eval bar is white-on-bottom from White's perspective regardless of whose turn it is. Added analysis mode with branch tracking/saving, engine-vs-engine matches with per-side engine/persona/level and commentary-aware pacing, soundboard sorting, and a compact **Import & Add** button in Voices. Persona/commentator photos open full-screen with zoom and credits, with Bio and image-reset controls; added freely licensed Carlsen and Kasparov portraits.

## v1.1.5 fixes

- Commentary playback now advances correctly: a finished clip no longer blocks later clips, so every move can be spoken.
- Commentary-only is the default audio mode (move sounds can be enabled in Settings).
- Replay-all closes the log, resets the board and replays moves one by one, with each move shown while its comment plays and the next move waiting for completion.
- Saved games store their commentary; delete is available in the Load dialog, and the log has a Clear button.
- Board navigation controls (start/back/forward/end), an eval bar and an engine-lines panel with move arrows were added below/around the board.
- Commentator, persona and splash avatars now use the bundled freely licensed images; the level, soundboard, board-theme and piece-theme lists are scrollable with previews.

## Important: voice recordings are NOT bundled

The source project [dmitlichess](https://github.com/vincentsimard/dmitlichess) is licensed WTFPL, but that license covers the **extension source code**. The four voice libraries it contains (~8,800 `.ogg` clips) were, by the project's own README, *extracted* from third-party streams/clips. No permission from the four speakers or the broadcasters is documented, and the add-on store listing does not grant redistribution rights for the recordings themselves.

Bundling those recordings in a redistributed APK would therefore not be legally defensible. KomaroChess consequently ships **no voice recordings**. The complete audio subsystem is implemented and works as soon as a legally obtained library is imported:

1. Open **Voices → Import library (ZIP)**.
2. Download the repository ZIP from https://github.com/vincentsimard/dmitlichess and select it with the Android file picker. No extraction, renaming or reorganization is needed — the importer finds the four commentator folders at any nesting depth (including `dmitlichess-master/app/ogg/<id>/`). An extracted folder can also be selected with the **Folder** button.
3. The import screen shows per-commentator progress, successful/missing/invalid counts and final storage usage. Files are staged and validated before the existing library is replaced; re-importing reuses identical recordings.

Verified against the original archive: **8,772 indexed recordings** — Dmitri Komarov 2,040 · Maurice Ashley 2,308 · Yasser Seirawan 2,000 · John Chernoff 2,424. Yasser's folder also contains 22 `.ogg` files that are not referenced by `meta.json`; they are reported as unreferenced and skipped (~207 MB indexed, ~216 MB including extras).

The library stays on the device, works offline, and is available immediately to the Soundboard, Favorites and gameplay commentary. See [docs/COMMENTATOR_LIBRARIES.md](docs/COMMENTATOR_LIBRARIES.md).

## Updates

**Settings → Updates → Check for updates** queries the GitHub releases API. If a newer release with an APK exists, KomaroChess offers **Download & install**: the APK is downloaded to the app's private `updates/` folder and the Android installer is opened immediately. Android may ask once for "install unknown apps" permission; this cannot be bypassed. Normal gameplay remains fully offline and never requires the network.

If the app ever fails to start, a stack trace is written to `filesDir/crash-report.txt` and shown in a dedicated error screen (and again on the next launch) so it can be reported without logcat.

The app has an original adaptive launcher icon and a short animated splash screen featuring stylized commentator avatars. **Voices** shows each commentator with an avatar, short biography, enable switch, Preview, Use and Soundboard controls. The avatars are original monogram artwork, not photographs of the commentators.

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

`./gradlew testDebugUnitTest` runs 32 JVM tests covering chess rules (castling, en passant, promotion, checkmate, SAN generation), commentary selection, opening-book paths, soundboard search and the library importer (original/nested ZIP layouts, missing folders, malformed metadata, missing and invalid audio, duplicate imports, corrupt archives, commentator association and metadata preservation). The importer was additionally validated against a locally generated ZIP of the real Dmitlichess repository: 8,772 indexed clips across all four commentators, 0 missing, 0 invalid, 22 unreferenced extras. No device tests are included because no emulator/system image is available; on-device verification on the DuoQin F21 Pro is still recommended.

## Licenses and attribution

See [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) and the files in `docs/licenses/`.

- Application code that reuses Aetheris: **GPLv3** (same license as the upstream project). Full text in `LICENSE`.
- Aetheris Classic native engine: GPLv3; C++ sources included in `app/src/main/cpp/`.
- Stockfish sf_19: **GPLv3**; binaries from official releases, with `Copying.txt` and `AUTHORS` in `docs/licenses/`.
- Lichess chess openings: **CC0-1.0**; source TSVs in `app/src/main/assets/book/`.
- Lichess cburnett and other piece sets: GPLv2+/CC BY-SA 3.0; attribution in `app/src/main/assets/pieces/ATTRIBUTION.txt`.
- Move/check/capture sounds: synthesized for this project; no third-party audio.

Developed by **Fred-Systems**.
