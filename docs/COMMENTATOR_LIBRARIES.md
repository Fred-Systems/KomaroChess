# Commentator libraries

KomaroChess supports any number of commentators. The app ships descriptor metadata for four voices known from the Dmitlichess extension, but **no recordings** (see licensing note below).

## Library format

Import a ZIP (or a folder through the system file picker) with this layout:

```
<commentator-id>/
  meta.json
  e4_1.ogg
  e4_2.ogg
  check_1.ogg
  O-O_1.ogg
  ...
```

`meta.json` follows the Dmitlichess format:

```json
{
  "name": "Commentator Name",
  "icon": "portrait.png",
  "sounds": {
    "e4": ["e4_1.ogg", "e4_2.ogg"],
    "check": ["check_1.ogg"],
    "O-O": ["O-O_1.ogg"]
  }
}
```

Keys are SAN-like notation (`Nf3`, `exd5`, `O-O`, `O-O-O`) or category keys (`check`, `checkmate`, `draw`, `resign`, `stalemate`, `flag`, `signoff`, `start`, `fill`, `misc`, `long`, `x`). KomaroChess maps a move to exact-SAN keys first, then to the most appropriate category key, weighting thumbs-up/thumbs-down and avoiding immediate repetition.

The importer accepts the four known ids (`dmitri`, `maurice`, `yasser`, `zugaddict`) and any additional commentator id, so new voices can be added in future updates without redesigning the audio system. Ratings, favorites and playback counts are keyed by `<commentator-id>|<key>|<file>` and therefore stay independent per commentator.

## Licensing

The WTFPL license in the Dmitlichess repository applies to the Chrome extension source. The recordings were extracted from third-party streams and the repository contains no permission from the four commentators or the broadcasters. Mozilla's add-on listing states "License WTFPL" for the add-on, but a WTFPL grant can only transfer rights the publisher actually owns.

**Do not redistribute those recordings unless you have written confirmation from the rights holders.** If you do obtain permission, place the authorized ZIP on a download page you control and import it in the app; the app itself contains no network dependency for commentary.

Recordings with no `meta.json` are still imported: each `.ogg` is indexed by its filename and categorized heuristically.
