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

## Lucide (icons)

| | |
|---|---|
| Used for | Every icon in the app (`ui/icons/StreamIcons.kt`) |
| Files | `app/src/main/java/com/tech/stream/ui/icons/StreamIcons.kt`, **generated** from the icon data of lucide-vue-next 1.0.0 by `tools/gen-stream-icons.mjs`; only the icons the app uses are included (no icon library is a dependency) |
| Source | https://lucide.dev, https://github.com/lucide-icons/lucide, via the npm package `lucide-vue-next` 1.0.0 (the same version the therapist portal uses, so web and Android draw the same glyphs) |
| Licence | ISC (portions MIT, from Feather): Copyright (c) Cole Bemis 2013-2026 for the Feather portions; Lucide Contributors 2026 |
| Licence file | `app/src/main/assets/licenses/Lucide-ISC.txt` (ships inside the app) |

Notes
- Why not a Lucide library: `com.composables:icons-lucide-android` 2.2.1 (the maintained one) is built with Kotlin 2.2.21 and Compose foundation 1.9.3, which would force this project (Kotlin 2.1.10, Compose BOM 2024.12.01) to upgrade; `com.composables:icons-lucide` 1.1.0 pulls JetBrains Compose Multiplatform artifacts. Generating the ~70 icons we use needs neither.
- To add an icon: add a row to the mapping table (portal `docs/icon-set.md`, mirrored in `docs/icon-set.md` here), add it to the list in `tools/gen-stream-icons.mjs`, and run `node tools/gen-stream-icons.mjs <path to node_modules/lucide-vue-next/dist/esm/icons>`.
