# RUNE runtime artwork

This folder will hold the production RUNE character layers. **No artwork exists here yet** — these folders are intentionally empty until each asset stage is approved.

| Folder | Planned contents |
|---|---|
| `character/` | Full-body base sprites (`rune_body_idle.webp`) and approved action poses (`rune_pose_*.webp`) |
| `expressions/` | Eye overlays registered to the faceplate (`rune_eyes_neutral.webp`, `happy`, `curious`, `thinking`, `sleepy`, `surprised`, `blink`) and expression symbols (`rune_symbol_*.webp`) |
| `animations/` | Frame strips and frame atlases (`rune_hover_core_strip.webp`, later animation loops) |
| `effects/` | Hover rings, particle atlas, chest glyph glow, gold special-moment spark (`rune_ring_*.webp`, `rune_motes_atlas.webp`, `rune_glyph_glow.webp`, `rune_spark_gold.webp`) |
| `outfits/` | Future clothing layers registered to the body canvas |
| `accessories/` | Future head, back and hand accessory layers |

Visual source of truth: `docs/design/RUNE.png` (with `docs/design/RUNE_ Mystic Cyber Companion.png` as secondary reference). Production masters stay in `docs/design/source/` and are never packaged. See `docs/design/RUNE_Design_Notes.md` for the asset manifest, formats and stage rules.
