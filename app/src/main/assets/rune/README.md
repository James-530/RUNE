# RUNE runtime artwork

Production PNG artwork is packaged here as byte-identical copies of the approved masters in `docs/design/source/`. Do not edit runtime copies directly; edit only approved masters in a separate artwork stage and re-export.

| Folder | Runtime contents |
|---|---|
| `character/` | `rune_body_idle.png` — 1024 × 1536 RGBA PNG production body |
| `expressions/` | `rune_eyes_neutral.png`, `rune_eyes_happy.png`, `rune_eyes_curious.png`, `rune_eyes_thinking.png`, `rune_eyes_sleepy.png`, `rune_eyes_surprised.png`, `rune_eyes_blink.png` — 320 × 160 RGBA PNG each |
| `animations/` | `rune_hover_core_strip.png` — 1152 × 256 RGBA PNG, 6 frames of 192 × 256; `rune_idle/` retains the six 512 × 512 draft fallback frames unchanged |
| `effects/` | `rune_glyph_glow.png` — 256 × 256 RGBA PNG; `rune_ring_violet.png` and `rune_ring_cyan.png` — 768 × 256 RGBA PNG each |
| `preview/` | `rune_reference_preview.png` — temporary flattened fallback copy of `RUNE.png`, not production artwork |
| `outfits/`, `accessories/` | Reserved for future approved layers (`.gitkeep` only) |

## Loader and layers

- The loader tries `.png` first, then `.webp`, for each base path; only one format is shipped per base path.
- When `rune_body_idle.png` is valid, the stage enters `PRODUCTION_LAYERED` and draws, back to front: hover rings (violet, then cyan), body, expressions/blink, glyph glow, hover core strip.
- Production body: shared vertical bob of ±10 design units over a 3600 ms sinusoidal cycle. Eye overlays and chest glyph glow follow the same bob offset.
- Hover core: 6 frames at 120 ms/frame (720 ms loop), fixed at the hover base (does not follow body bob).
- Hover rings: static RGBA layers fixed at the hover base (do not follow body bob).
- Blink: 4200 ms interval, 140 ms duration. Glyph glow pulses between 0.65 and 1.00 alpha over 2400 ms.
- Draft fallback: if the production body is missing or invalid, the six draft idle frames (`animations/rune_idle/idle_01..06.png`, 512 × 512) are used, then the temporary preview. Quick Ball continues to use the draft idle frames first and remains unchanged.

Visual source of truth: `docs/design/RUNE.png` (with `docs/design/RUNE_ Mystic Cyber Companion.png` as secondary reference). Production masters stay in `docs/design/source/` and are never packaged. See `docs/design/RUNE_Design_Notes.md` and `docs/design/RUNE_Character_Asset_Spec.md` for the full asset manifest, formats and stage rules.
