# Third-party licenses and attribution

## Application

KomaroChess is distributed under the **GNU General Public License v3.0** (`LICENSE`). This is required because the chessboard UI, native engine sources and related code are derived from [Aetheris Chess](https://github.com/Fred-Systems/Aetheris.chess.engine), which is GPLv3.

## Aetheris Classic engine

- Source: https://github.com/Fred-Systems/Aetheris.chess.engine
- License: GPLv3 (`LICENSE` in this repository)
- Native engine C++ sources: `app/src/main/cpp/`
- Prebuilt libraries: `app/src/main/jniLibs/{arm64-v8a,armeabi-v7a}/libaetheris.so`, extracted unchanged from the official Aetheris release APK.

## Stockfish

- Stockfish sf_19 official Android binaries from https://github.com/official-stockfish/Stockfish/releases/tag/sf_19
- License: GPLv3. Full text: `docs/licenses/Stockfish-Copying.txt`
- Contributor list: `docs/licenses/Stockfish-AUTHORS`
- Corresponding source: https://github.com/official-stockfish/Stockfish/archive/refs/tags/sf_19.tar.gz
- The Stockfish executable is shipped as a separate program in `lib/<abi>/libstockfish.so` and communicates with the app only over UCI.

## Lichess chess-openings (opening book)

- Source: https://github.com/lichess-org/chess-openings
- License: CC0-1.0 (no attribution required; notice retained in `docs/licenses/lichess-chess-openings-COPYING.txt`)
- Data files: `app/src/main/assets/book/{a,b,c,d,e}.tsv`

## Chess piece artwork

- Source: Lichess (cburnett and additional sets) — https://github.com/lichess-org/lila/tree/master/public/piece
- License: GPLv2-or-later / CC BY-SA 3.0 (dual licensed)
- Attribution: `app/src/main/assets/pieces/ATTRIBUTION.txt`

## Voice recordings

The Dmitlichess repository (https://github.com/vincentsimard/dmitlichess) is WTFPL-licensed for its **source code**. The `.ogg` recordings of Dmitri Komarov, Maurice Ashley, Yasser Seirawan and John Chernoff were extracted from third-party broadcasts and no redistribution permission from the speakers or broadcasters is documented. KomaroChess therefore **does not include any of those recordings**. Users may import libraries they are legally entitled to use; see `docs/COMMENTATOR_LIBRARIES.md`.

## Generated audio

The move, capture and check sounds in `app/src/main/assets/sounds/` were synthesized for KomaroChess and carry no third-party rights.
