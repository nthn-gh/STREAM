# Third-party assets

## DM Sans (font)

| | |
|---|---|
| Used for | All text in the app (`ui/theme/Typography.kt`) |
| File | `app/src/main/res/font/dm_sans.ttf`, the **variable** font with weight (100-1000) and optical-size (9-40) axes, unmodified |
| Source | https://github.com/google/fonts/tree/main/ofl/dmsans (`DMSans[opsz,wght].ttf`), last changed upstream in commit `db50662ac42c` (2023-06-14); font version 4.004 |
| SHA-256 | `8cd08d97e89c24d0aa92edd2f0f4c8ee6195eee9b7c9f154865a58b02f0c1c0d` |
| Licence | SIL Open Font License 1.1, Copyright 2014 The DM Sans Project Authors (https://github.com/googlefonts/dm-fonts) |
| Licence file | `app/src/main/assets/licenses/DMSans-OFL.txt` (ships inside the app, as the OFL requires when the font is redistributed) |
| Downloaded | 2026-10-13, bundled in the app; no runtime font provider |

Notes
- Variable fonts need Android 8.0 (API 26) or newer; the app's `minSdk` is 26.
- The italic file (`DMSans-Italic[opsz,wght].ttf`) is not bundled: the app uses no italics.
- To update: download the new file, check it, replace `dm_sans.ttf`, and update the commit, version and SHA-256 above.
