# Commentator libraries

KomaroChess supports any number of commentators. The app ships descriptor metadata for four voices known from the Dmitlichess extension, but **no recordings**.

## One-tap import of the original Dmitlichess ZIP

1. Download the repository ZIP from https://github.com/vincentsimard/dmitlichess (the **Code → Download ZIP** button).
2. In KomaroChess open **Voices → Import library (ZIP)** and select that ZIP with the Android file picker.
3. Nothing else is required: no extraction, renaming, moving or per-commentator selection.

The importer scans every nested directory level for the `dmitri`, `maurice`, `yasser` and `zugaddict` folders, so both of these work:

```
dmitlichess-master/app/ogg/dmitri/meta.json
dmitlichess-master/app/ogg/dmitri/e4_1.ogg
...
```

```
dmitri/meta.json
dmitri/e4_1.ogg
...
```

An already-extracted folder can be selected with the **Folder** button instead.

## What the importer does

- Reads each `meta.json` and uses **its references** to build the clip index; filenames are never invented from the key. Original filenames and the original `meta.json` are preserved byte-for-byte.
- Accepts `sounds` values that are arrays of filenames, a single filename, or objects containing `file`/`filename`/`name` with optional `phrase`/`transcription`; malformed entries are skipped and reported.
- Copies audio with a streaming buffer (the library is never loaded into memory), validates the OGG header of each clip, and reports missing references, invalid files and unreferenced extras per commentator.
- Writes everything into a staging directory first. The installed library is only swapped in after validation; a failed swap restores the previous library. Stale staging directories are cleaned up on the next import.
- Re-importing the same archive reuses identical local recordings (hard link or local copy), so favorites, ratings and playback history keyed by `commentator|key|file` are preserved.
- Checks free storage before copying and handles corrupt archives and interrupted imports without damaging the installed library.

## Verified counts from the original archive

| Commentator | Indexed in `meta.json` | Notes |
|---|---:|---|
| Dmitri Komarov (`dmitri`) | 2,040 | |
| Maurice Ashley (`maurice`) | 2,308 | |
| Yasser Seirawan (`yasser`) | 2,000 | 22 additional `.ogg` files exist but are not referenced by `meta.json`; reported and skipped |
| John Chernoff (`zugaddict`) | 2,424 | |
| **Total** | **8,772** | ~207 MB indexed; ~216 MB including unreferenced extras |

These numbers are validation data, not hardcoded requirements; any library with the same layout is accepted.

## Library format for other sources

```
<commentator-id>/
  meta.json
  e4_1.ogg
  check_1.ogg
  ...
```

`meta.json` format:

```json
{
  "name": "Commentator Name",
  "sounds": {
    "e4": ["e4_1.ogg", "e4_2.ogg"],
    "check": ["check_1.ogg"]
  }
}
```

Ratings, favorites and playback counts are keyed by `<commentator-id>|<key>|<file>` and stay independent per commentator.

## Licensing

The WTFPL in the Dmitlichess repository applies to its **source code**. The recordings were extracted from third-party broadcasts and no permission from the four commentators or the broadcasters is documented. KomaroChess **does not bundle** them; import only a library you are legally entitled to use. The app performs no network download of recordings and never uploads imported audio.
