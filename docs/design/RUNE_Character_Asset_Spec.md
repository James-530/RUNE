# RUNE — Character Asset Specification

Status: **Production idle layer set integrated (2026-12-27) — 12 approved PNG runtime assets are present under `app/src/main/assets/rune/` and wired into the layered stage. Reserved assets (symbols, motes atlas, gold spark, poses, outfits, accessories) remain not started.**
Applies to: Stage 1 character artwork and its registration with the Android rendering foundation.

Related documents:
- `docs/design/RUNE.png` — **primary visual source of truth** (do not modify)
- `docs/design/RUNE_ Mystic Cyber Companion.png` — secondary reference for expressions, angles and poses only (do not modify)
- `docs/design/RUNE_Design_Notes.md` — approved design direction, asset register and stage guardrails
- `app/src/main/java/com/rune/companion/ui/character/` — Android rendering foundation

---

## 1. Source of truth and non-negotiable design rules

1. **`RUNE.png` wins** for RUNE's front-view appearance, proportions, silhouette, armor shapes, colors and lighting. Where the secondary concept sheet differs, adapt it to `RUNE.png`; never the reverse.
2. **Never crop or trace either reference image** to produce an asset. Production art is authored against the references as a clean, separate master.
3. **Never ship either reference image** or any crop of it in the app.
4. Reference SHA-256 values must remain unchanged:

| Reference | SHA-256 |
|---|---|
| `RUNE.png` | `F295F8CFBD71D4BE089B94C5147D2181C4020F036F756C7BB2F2EB5C721DB16F` |
| `RUNE_ Mystic Cyber Companion.png` | `7979DC6D1EF41D1693EB4D79433304F8724FB51F4B86EA9DF442950416A310F8` |

5. **Locked identity — do not redesign, simplify or invent parts:**
   - Helmet occupies roughly the top 30% of the figure height and is wider than the shoulder line; torso compact; legs long and fully armored. No larger-head / chibi proportions and no shortened limbs.
   - Hovering upright front view: arms relaxed slightly away from the body, legs straight, feet pointed down and close together.
   - Purple/lilac crown shell with segmented top panels, silver/white rim strips, two tall pointed silver-and-purple crest fins, and large circular ear modules with glowing cyan ring cores.
   - Glossy near-black navy faceplate with subtle faceted highlights; **no nose, no mouth**.
   - Narrow, slanted, leaf-shaped cyan eyes with a near-white core and soft cyan bloom, angled symmetrically upward toward the outer corners.
   - Dark navy mechanical undersuit at neck, upper arms, joints, inner thighs and hands.
   - Purple chest armor with silver angular trim; purple rounded shoulder pauldrons; purple V-shaped pelvis plate with a small glowing cyan diamond/triangle at its center.
   - Bulky purple forearm gauntlets with silver/lavender upper shells and a circular cyan glow node on each outer side; silver elbow and wrist joints.
   - Silver/lavender front thigh plates with cyan vertical seam lines; round dark knee caps with silver-purple guards; armored shins with cyan accents; layered purple/silver boots with cyan-lit details.
   - Fully modeled mechanical hands: five articulated digits per hand with visible knuckle segments, silver/gunmetal fingers, dark palms, purple/silver back plates, fingers slightly curled.
   - Detailed hover boots with layered armor, pointed toes and cyan accents; no flat ground contact.
   - Centered glowing cyan **Cyber Glyph** on the dark sternum plate, preserving its exact outer diamond outline, nested chevron/diamond top, vertical stem and downward-pointing arrowhead.
   - Clean high-gloss 2D illustration: bold dark linework, smooth/cel gradient shading, strong cyan rim light, violet under-lighting.
   - Palette: violet/purple, lavender highlights, silver/white, deep navy undersuit/faceplate, cyan glows. **Gold is reserved for rare/special moments only** and does not appear in idle artwork.
   - FX are tuned for dark navy/indigo surfaces; never present the character stage on white.

---

## 2. Full-body master artwork requirements (Stage 1)

### 2.1 Master file

| Property | Requirement |
|---|---|
| Master path | `docs/design/source/rune_body_idle_master.png` (production master; never packaged) |
| Canvas | **1024 × 1536 px** |
| Format | PNG, 32-bit RGBA (8 bits/channel, straight alpha) |
| Background | **True transparent background** (alpha 0 outside the character), no matte, no painted backdrop |
| Framing | Full body from helmet crest tips to boot toes, horizontally centered, no cropping or clipping at any canvas edge |
| Reserved space | **80–100 px of empty transparent padding below the feet** for the hover core |
| Pose | Idle hover, front view, arms relaxed slightly away from the body, legs straight, feet pointed down and close together |

### 2.2 What the body master contains

- The complete RUNE character with all armor, undersuit, helmet, ear modules, faceplate, hands, boots and the static chest Cyber Glyph.
- The **dark glass faceplate left blank** — no eyes, no eye shapes and no eye glow. Eye overlays are registered later.
- The character's own illustrative lighting: cyan rim light, violet under-lighting and internal glow details that belong to the body itself (ear-module cyan ring cores, gauntlet cyan nodes, pelvis diamond glow, boot accents, and the cyan Cyber Glyph emblem on the sternum).
- Clean anti-aliased silhouette edges with no opaque fringe, halo or backdrop color contamination.

### 2.3 What the body master must NOT contain

- No eyes, eye glow, expressions, expression symbols or eye guide marks.
- No halo rings, ground circle, hover plume, thruster flame, energy ribbons, particles, sparks, ambient glow spill, drop shadow, floor, platform, text, labels, UI or frame.
- No alternative costume, accessories, extra limbs, weapons or redesigned armor.
- No gold accents (gold is reserved for rare/special moments only).
- No white or colored background and no baked vignette.

### 2.4 Definition of done for the body master

- [ ] Matches `RUNE.png`'s head-to-body ratio, silhouette, armor shapes, glyph, hands and feet without redesign.
- [ ] Blank dark faceplate is aligned and large enough for the 320 × 160 eye overlay.
- [ ] Static Cyber Glyph is centered on the sternum and legible without the animated glow layer.
- [ ] Transparent background verified on both `#060818` (RuneAbyss) and `#0B1030` (RuneMidnight) surfaces.
- [ ] No FX, backdrop, text, labels, drop shadow or opaque fringe present.
- [ ] 80–100 px clear space below the feet inside the 1024 × 1536 canvas.
- [ ] Approved by the project owner before any other asset stage begins.

---

## 3. Separate transparent PNG assets

These components are authored and exported as independent layers. Each layer has its own transparent canvas and is drawn at the designated position by the Compose stage.

| Asset | Purpose / content | Master canvas | Runtime path (under `app/src/main/assets/`) | Loader status |
|---|---|---|---|---|
| Body idle | Full-body idle RUNE, blank faceplate, static glyph, no FX | 1024 × 1536 | `rune/character/rune_body_idle.png` | **Wired & integrated** — `RuneAssetPaths.BODY_IDLE` |
| Eyes overlays | 6 expressions + blink, eyes only | 320 × 160 each | `rune/expressions/rune_eyes_<name>.png` | **Wired & integrated** — `RuneAssetPaths.expression(...)` and `RuneAssetPaths.EYES_BLINK` |
| Chest glyph glow | Animated cyan bloom pulse over the chest glyph | 256 × 256 | `rune/effects/rune_glyph_glow.png` | **Wired & integrated** — `RuneAssetPaths.GLYPH_GLOW` |
| Hover core strip | 6-frame cyan thruster plume under/between feet | 1152 × 256 (6 × 192 × 256) | `rune/animations/rune_hover_core_strip.png` | **Wired & integrated** — `RuneAssetPaths.HOVER_CORE_STRIP` |
| Violet hover ring | Outer violet elliptical ripple ring | 768 × 256 | `rune/effects/rune_ring_violet.png` | **Wired & integrated** — `RuneAssetPaths.RING_VIOLET` |
| Cyan hover ring | Inner cyan elliptical ripple ring | 768 × 256 | `rune/effects/rune_ring_cyan.png` | **Wired & integrated** — `RuneAssetPaths.RING_CYAN` |
| Expression symbols | `?`, `z`, `!` symbols near head | 160 × 160 each | `rune/expressions/rune_symbol_question.png`, `rune_symbol_sleep.png`, `rune_symbol_alert.png` | Reserved — not yet wired into loader |
| Motes atlas | 4 × 4 grid of cyan/violet diamond, square and dot particles | 512 × 512 (16 cells of 128 × 128) | `rune/effects/rune_motes_atlas.png` | Reserved — particle rendering deferred until artwork exists |
| Gold spark | Rare/special-moment gold spark | 128 × 128 | `rune/effects/rune_spark_gold.png` | Reserved — never shown in normal idle |
| Action poses | Future approved poses and their FX | 1024 × 1536 each | `rune/character/rune_pose_<name>.png` (or `.webp`) | Future stage |
| Outfits | Future clothing overlay layers registered to the body canvas | 1024 × 1536 | `rune/outfits/rune_outfit_<name>.png` | Future stage |
| Accessories | Future head/back/hand overlays registered to the body canvas | 1024 × 1536 | `rune/accessories/rune_accessory_<name>.png` | Future stage |

### Stage layer order (back to front, as implemented)

1. `rune_ring_violet`
2. `rune_ring_cyan`
3. `rune_body_idle`
4. `rune_eyes_<expression>` / `rune_eyes_blink`
5. `rune_glyph_glow`
6. `rune_symbol_<kind>` *(reserved; not currently drawn)*
7. `rune_hover_core_strip`
8. Motes — behind and in front of body *(deferred until artwork exists)*

---

## 4. Components that remain part of the main body

Do **not** split these into separate files for the idle character. They stay inside `rune_body_idle` so the silhouette, proportions and registration cannot drift:

- Helmet crown shell, segmented top panels, side/chin rim strips and both crest fins.
- Both circular ear modules including their cyan ring cores and housings.
- The dark glass faceplate panel itself (blank, with subtle faceted highlights) — only the **eyes** are separate overlays.
- Neck, dark mechanical undersuit, chest/sternum armor, silver angular trim and the **static Cyber Glyph emblem**.
- Both shoulder pauldrons, upper arms, elbows, forearm gauntlets (including cyan outer nodes), wrist joints.
- Both fully modeled mechanical hands and all five digits per hand.
- Pelvis V-shaped plate and its small glowing cyan diamond/triangle.
- Thigh plates with cyan seams, knee caps and guards, shins with cyan accents.
- Layered hover boots/feet with pointed toes and cyan accents.
- The character's own material shading, linework, rim light and internal glow details.

The **only** parts deliberately separated from the body are: animated eye overlays, the pulsing chest glyph glow bloom, hover effects, rings, particles, symbols and the gold spark.

---

## 5. Eye expression overlay requirements

### 5.1 Files and canvas

| Property | Requirement |
|---|---|
| Files | `rune_eyes_neutral`, `rune_eyes_happy`, `rune_eyes_curious`, `rune_eyes_thinking`, `rune_eyes_sleepy`, `rune_eyes_surprised`, `rune_eyes_blink` |
| Runtime base paths | `rune/expressions/rune_eyes_<neutral|happy|curious|thinking|sleepy|surprised|blink>` |
| Canvas | **320 × 160 px** for every expression, identical registration |
| Format | Transparent PNG or lossless WebP with straight alpha |
| Contents | **Eyes only** — cyan eye shapes with near-white core and soft cyan bloom. No faceplate fill, no mask, no head, no mouth/nose, no text |

### 5.2 Design rules

- The eyes preserve `RUNE.png`'s shape: narrow, slanted, leaf-shaped cyan eyes with a near-white core and soft cyan bloom, angled symmetrically upward toward the outer corners.
- `neutral` is the default expression and must match `RUNE.png`'s eye look on the blank master faceplate.
- The six expressions follow the secondary concept sheet (`neutral`, `happy`, `curious`, `thinking`, `sleepy`, `surprised`) but are adapted to `RUNE.png`'s faceplate, proportions and eye style. Do not invent new face shapes or add a mouth.
- `blink` is the closed-eye state used by the idle clock: the current expression fades down while `blink` fades in, then reverses.
- All seven overlays must register to the same faceplate position. Do not shift, rotate or scale one expression relative to the others; a pixel-perfect stack test is required.
- Keep all glow inside the 320 × 160 canvas where possible. Transparent pixels outside the eye shapes must remain fully transparent. No opaque rectangular glow plate.
- The eye glow must not be baked into the body master.

### 5.3 Idle blink behaviour (current foundation)

- Blink recurs every ~4200 ms and lasts ~140 ms, driven by the same idle clock as the hover bob.
- If `rune_eyes_blink` is missing, the current expression simply fades out and back in during the blink window.
- The blink overlay is only drawn when both its anchor and image are available.

---

## 6. Chest Cyber Glyph requirements

### 6.1 Signature shape

The Cyber Glyph is the centered cyan emblem on the dark sternum plate and is locked to `RUNE.png`:

- Outer diamond outline.
- Nested chevron/diamond top inside the outer diamond.
- Vertical stem descending from the nested shape.
- Downward-pointing arrowhead at the bottom of the stem.
- Bright cyan line with a soft cyan bloom around it.

Do **not** redesign, simplify, re-orient, mirror or replace the glyph with a logo variant. Its placement relative to the chest armor, collar and pelvis must match `RUNE.png`.

### 6.2 Split between body and glow layer

| Layer | Responsibility |
|---|---|
| `rune_body_idle` | Contains the crisp static Cyber Glyph emblem in the approved shape and position on the dark sternum plate, legible even without the glow layer. No large animated bloom halo baked in. |
| `rune_glyph_glow` | Separate **256 × 256 px** transparent image containing only the soft cyan glyph bloom/pulse overlay. No sternum plate, armor or glyph redesign; it is registered over the static emblem. |

### 6.3 Glow layer rules

- Transparent background; soft alpha falloff to zero at the canvas edges; no visible square boundary.
- Centered on the body's Cyber Glyph center (locked via `RuneAnchors.chestGlyph`).
- Drawn above the body and eyes in the stage order.
- Animated by the current foundation as a subtle alpha pulse between **0.65 and 1.00 alpha** over a **2400 ms** cycle. No independent motion, rotation or scale that would misalign it from the emblem.
- Keep the glow cyan only. Gold is not part of the glyph.
- If the glow asset or its anchor is missing, the static glyph in the body remains visible; no replacement effect is drawn.

---

## 7. Hover effects, particles and energy assets

All FX are separate transparent layers. None of them may be baked into the body, expression overlays or glyph glow. They are designed for dark navy/indigo backgrounds and must not rely on an opaque backdrop.

### 7.1 Hover core strip — `rune_hover_core_strip`

| Property | Requirement |
|---|---|
| Runtime base path | `rune/animations/rune_hover_core_strip` |
| Canvas | **1152 × 256 px** horizontal strip |
| Frames | **6 frames**, each **192 × 256 px**, left to right in playback order (frames 0–5) |
| Format | PNG or WebP with alpha |
| Content | Cyan thruster plume / hover energy under and between the feet, matching `RUNE.png`'s cyan plume language |
| Registration | Each frame shares the same center and scale; no jitter between frames; no feet, ground, ring or opaque background inside the strip |

- Drawn beneath the character at the `hoverCore` anchor (center of the frame canvas).
- Current foundation plays frames at **120 ms per frame** (720 ms loop).
- Frame order must read as a smooth loop: last frame transitions naturally back to frame 0.
- The 80–100 px transparent padding below the body master's feet is reserved for this layer.

### 7.2 Hover rings — `rune_ring_violet` and `rune_ring_cyan`

| Property | Requirement |
|---|---|
| Runtime base paths | `rune/effects/rune_ring_violet` and `rune/effects/rune_ring_cyan` |
| Canvas | **768 × 256 px** each |
| Format | Transparent PNG or lossless WebP |
| Content | Elliptical cyan/violet ripple rings at the base, as seen around the hover zone in `RUNE.png`; no ground plane, opaque center, text or dust baked in |
| Registration | Both files share identical canvas dimensions and center so they align at `ringCenter`; violet is drawn first (behind), cyan second |

- Rings are the backmost stage layers.
- Keep the ring centers transparent or softly transparent so the body and plume remain readable.
- Do not bake the rings into the body or the hover strip.

### 7.3 Motes / particle atlas — `rune_motes_atlas` *(reserved, not yet rendered)*

| Property | Requirement |
|---|---|
| Runtime base path | `rune/effects/rune_motes_atlas` |
| Canvas | **512 × 512 px** |
| Grid | **4 × 4 cells**, each **128 × 128 px**, no gutters or overlapping cells |
| Content | Cyan/violet diamond and square particles and small dots matching the floating particles in `RUNE.png`; each cell is one particle with transparent background |
| Status | **Deferred.** The approved rendering adjustment is to keep energy/particle support simple and asset-driven; no atlas/particle system is implemented until actual artwork is available and approved |

- Particles must not be baked into other layers.
- Keep individual cells centered with padding so they do not clip at cell edges.
- Particle behavior and draw order (behind and in front of body) will be specified when the artwork is approved; do not guess or implement now.

### 7.4 Expression symbols — `rune_symbol_*` *(reserved, not yet rendered)*

- `rune_symbol_question`, `rune_symbol_sleep`, `rune_symbol_alert`: **160 × 160 px** each, transparent PNG / lossless WebP.
- They are separate UI-style symbols near the head and are not part of the eye overlays.
- Reserved for a later approved stage; not drawn by the current foundation.

### 7.5 Gold spark — `rune_spark_gold` *(reserved, rare/special moments only)*

- **128 × 128 px** transparent PNG / lossless WebP.
- Gold is reserved for rare/special moments only; never include it in the idle body, glyph glow, rings, hover strip or normal idle expression overlays.
- Not drawn by the current foundation.

---

## 8. Dimensions, transparency and export requirements

### 8.1 Design-space mapping

| Concept | Value |
|---|---|
| Master body canvas | 1024 × 1536 px = 512 × 768 design units (2 px per design unit) |
| Compose stage | 768 × 900 design units |
| Body placement in stage | left `128`, top `24`, size `512 × 768` design units |
| Stage scaling | uniformly scaled and centered inside available space; aspect ratio is never stretched |
| Expression overlay draw size | 160 × 80 design units (from 320 × 160 px) |
| Hover strip frame draw size | 96 × 128 design units (from 192 × 256 px) per frame, 6 frames |
| Ring draw size | 384 × 128 design units (from 768 × 256 px) |
| Glyph glow draw size | 128 × 128 design units (from 256 × 256 px) |

### 8.2 Transparency rules (all layers)

- True alpha transparency; **no white, black, navy or checkerboard matte baked into the PNG**.
- No opaque background rectangle around glow/blur FX. Soft glows must fade to fully transparent at edges.
- Clean anti-aliased edges with no white or light fringe when composited over `#060818` / `#0B1030`.
- Use straight (non-premultiplied) RGBA PNG masters. Do not apply destructive background removal on top of a finished composite; export layers cleanly from the source artwork.
- Keep all glow, soft edges and shadowing inside each asset's own canvas so nothing clips at canvas borders.
- Verify artwork on dark navy/indigo only; do not judge or tune FX on white.

### 8.3 Export rules

| Stage | Format | Location |
|---|---|---|
| Production master | 32-bit RGBA PNG | `docs/design/source/` (never packaged), including `expressions/` and `effects/` subfolders |
| Runtime export | PNG or WebP with alpha | `app/src/main/assets/rune/<folder>/<asset-base-name>.png` or `.webp` |
| Current integrated choice | Approved PNG copies, byte-identical to masters (no WebP conversion, no artwork edits) | `app/src/main/assets/rune/` |
| Loader behavior | Tries **`.png` first, then `.webp`** for each base path | `RuneAssetLoader.kt` |

- Do not ship both `.png` and `.webp` for the same base path; the `.png` would win and cause confusion.
- Do not place runtime artwork in Android `res/`; it belongs in `assets/rune/`.
- Only approved production files are packaged; reserved/future folders keep `.gitkeep` markers until separately approved.

### 8.4 Bob and hover-base policy

- Body idle: shared vertical sinusoidal bob `±10` design units over a `3600 ms` period (`RuneIdleMotion.bobOffset` in `RuneStageSpec.kt` measurement convention, 1 design unit = 2 master pixels). Body timing and amplitude are fixed.
- Eye overlays and chest glyph glow: apply the exact same vertical bob offset to their anchor positions (`RuneAnchor.toStagePoint(verticalOffset)`) so they remain registered to the body at every point of the cycle, including minimum (`-10`), midpoint (`0`), and maximum (`+10`).
- Hover core strip and both rings: remain fixed at their measured hover-base anchors and do **not** follow the body bob.

---

## 9. Character anchor measurement and configuration

### 9.1 Anchor model

Anchors are defined in `app/src/main/java/com/rune/companion/ui/character/RuneStageSpec.kt`:

```kotlin
data class RuneAnchor(val x: Float, val y: Float) // normalized 0..1 in 768 x 900 stage space

data class RuneAnchors(
    val faceplate: RuneAnchor? = RuneAnchor(0.5007f, 0.1878f),
    val chestGlyph: RuneAnchor? = RuneAnchor(0.5046f, 0.3300f),
    val leftHand: RuneAnchor? = RuneAnchor(0.7051f, 0.5233f),
    val rightHand: RuneAnchor? = RuneAnchor(0.2949f, 0.5233f),
    val headTop: RuneAnchor? = RuneAnchor(0.5000f, 0.0389f),
    val hoverCore: RuneAnchor? = RuneAnchor(0.5046f, 0.7794f),
    val ringCenter: RuneAnchor? = RuneAnchor(0.5046f, 0.7794f),
)
```

**Anchors are measured from the approved `rune_body_idle_master.png` and approved hover-base composite and are configured as defaults.** `RuneAnchors.Unset` equals the configured defaults; `RuneHomeScreen` and `RuneCustomizationScreen` rely on these defaults when they call `RuneCharacterStage` without an explicit `anchors` argument. A layer still skips safely if its anchor is explicitly set to `null`; values were not estimated from `RUNE.png`.

### 9.2 Anchor meanings (where each center is measured)

| Anchor | Measurement point | Used by |
|---|---|---|
| `faceplate` | Center of the 320 × 160 eye overlay registration (center of the eye band on the faceplate) | `RuneExpressionLayer` |
| `chestGlyph` | Center of the 256 × 256 glyph-glow canvas, aligned to the static Cyber Glyph emblem | `RuneEnergyEffectLayer` |
| `leftHand` | Center of the character's own left palm/mechanical hand (viewer's right in the front view) | Reserved for future features |
| `rightHand` | Center of the character's own right palm/mechanical hand (viewer's left in the front view) | Reserved for future features |
| `headTop` | Visual top center of the helmet/crest silhouette | Reserved for future features |
| `hoverCore` | Center of a 192 × 256 hover-strip frame, placed under/between the feet | `RuneHoverCoreLayer` |
| `ringCenter` | Center of the 768 × 256 ring canvas, aligned to the hover base | `RuneHoverRingLayer` |

### 9.3 Measurement procedure (after master approval only)

1. Work from the **approved** `rune_body_idle_master.png` (1024 × 1536 px) and, for stage-only FX anchors, the approved full-resolution FX master/composite. Record the exact master filename and pixel coordinate for each measurement.
2. Measure the chosen point in master pixels `(px, py)` relative to the master's top-left corner.
3. Convert the body-master pixel to the 768 × 900 stage design space:
   - `stageX = 128 + (px / 1024) × 512` = `128 + px / 2`
   - `stageY = 24 + (py / 1536) × 768` = `24 + py / 2`
4. Normalize for `RuneAnchor`:
   - `x = stageX / 768`
   - `y = stageY / 900`
5. Round to 4 decimal places (or better) and record the measured pixel plus normalized value in the anchor table in `docs/design/RUNE_Design_Notes.md`.
6. For `hoverCore` and `ringCenter`, measure on an aligned full-stage composite using the same normalization (`x = stageX / 768`, `y = stageY / 900`), and record which layer was used to locate the point.
7. Configure anchors in one place (`RuneStageSpec.kt`) as `RuneAnchors(...)` defaults so `RuneCharacterStage` uses them automatically or via an explicit `anchors` argument. Validate every value is within `0f..1f` and that the layer lands on the intended feature at multiple screen sizes/aspect ratios.
8. Update or add unit tests for the configured anchor values and keep `RuneAnchors.Unset` available for missing-anchor behavior.

Configured anchors are recorded in §11 and in `docs/design/RUNE_Design_Notes.md`; do not change anchor values without an approved artwork/registration change.

---

## 10. Asset integration and verification checklist

### 10.1 Before adding an asset

- [ ] The asset stage is explicitly approved; no later-stage asset is produced early.
- [ ] Master is authored from scratch against the references; no crop/trace of either reference image.
- [ ] `RUNE.png` and the secondary reference remain untouched (SHA-256 re-checked).
- [ ] No placeholder, generated substitute or silhouette art is added to the project.

### 10.2 Per-asset technical checks

- [ ] Exact runtime base name, folder and extension match `RuneAssetPaths` / the naming table in section 3.
- [ ] Canvas dimensions match section 8 exactly (body 1024 × 1536; eyes 320 × 160; glyph glow 256 × 256; hover strip 1152 × 256 with 6 × 192 × 256 frames; rings 768 × 256; motes atlas 512 × 512 with 4 × 4 × 128 px cells; symbols 160 × 160; spark 128 × 128).
- [ ] 32-bit RGBA with true transparent background; no matte, opaque rectangle, fringe or clipped glow at canvas edges.
- [ ] Preview on `#060818` and `#0B1030`; no white halo or light fringe.
- [ ] One format per base path (`.png` takes precedence over `.webp` in the loader).
- [ ] File size is reasonable and the image decodes with `BitmapFactory` as ARGB_8888.

### 10.3 Design and registration checks

- [ ] Body matches `RUNE.png` proportions, silhouette, armor, mechanical hands (five digits each), hover boots, cyan/ purple palette and static Cyber Glyph; no redesign or gold.
- [ ] Faceplate is blank in the body master; no eye glow baked in.
- [ ] All seven eye overlays align pixel-for-pixel on the faceplate; neutral matches `RUNE.png`; blink works; no mouth/nose added.
- [ ] Glyph glow is transparent-only bloom, centered on the static emblem, with no visible square edge and no golden tint.
- [ ] Hover strip frames share registration and loop smoothly 0 → 5 → 0; no feet, ground or opaque backdrop in the strip.
- [ ] Violet and cyan rings share identical canvas/center and align at `ringCenter`; violet drawn behind cyan.
- [ ] Reserved assets (symbols, motes atlas, gold spark, action poses, outfits, accessories) are not wired into the idle stage without a separate approved task.
- [ ] No FX or backdrop is baked into the body or eye overlays.

### 10.4 Integration checks

- [ ] `docs/design/source/` holds the approved masters (never packaged); `app/src/main/assets/rune/<folder>/` holds only the approved runtime exports.
- [ ] Assets load using the existing `RuneAssetCache`; no repeated decode during recomposition; no new dependencies added.
- [x] Anchors are measured from the approved master, recorded in the design notes, and configured in `RuneStageSpec.kt`; on-device visual registration verification remains a manual check.
- [x] Production runtime PNGs are byte-identical to approved masters; draft idle frames, preview, and Quick Ball assets/behavior are preserved.
- [ ] Foundation fallback still works when the body asset is missing (existing title, tagline, divider and status message preserved; no placeholder character).
- [ ] Idle clock only runs with the body loaded, the stage visible and lifecycle `RESUMED`; bob stops on pause/background.
- [ ] Particle/mote rendering, symbols and gold spark remain deferred until their artwork is approved and a separate implementation is authorized.
- [ ] `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest` succeeds; verify stage on device or emulator at phone and tablet widths.
- [ ] Reference image hashes are unchanged; `docs/design/RUNE_Design_Notes.md` status/register/change log is updated to match what actually exists.

---

## 11. Current state

### Integrated production runtime assets (2026-12-27)

All 12 approved master PNGs were copied byte-for-byte from `docs/design/source/` to the exact `RuneAssetPaths` runtime paths; each is a valid 8-bit RGBA PNG with the approved dimensions and a SHA-256 identical to its source master.

| Runtime path under `app/src/main/assets/` | Dimensions | Source master | Role / timing |
|---|---|---|---|
| `rune/character/rune_body_idle.png` | 1024 × 1536 | `docs/design/source/rune_body_idle_master.png` | Production body; static master + shared 3600 ms ±10 design-unit bob |
| `rune/expressions/rune_eyes_neutral.png` | 320 × 160 | `docs/design/source/expressions/rune_eyes_neutral.png` | Default expression; follows body bob |
| `rune/expressions/rune_eyes_happy.png` | 320 × 160 | `docs/design/source/expressions/rune_eyes_happy.png` | Expression overlay; follows body bob |
| `rune/expressions/rune_eyes_curious.png` | 320 × 160 | `docs/design/source/expressions/rune_eyes_curious.png` | Expression overlay; follows body bob |
| `rune/expressions/rune_eyes_thinking.png` | 320 × 160 | `docs/design/source/expressions/rune_eyes_thinking.png` | Expression overlay; follows body bob |
| `rune/expressions/rune_eyes_sleepy.png` | 320 × 160 | `docs/design/source/expressions/rune_eyes_sleepy.png` | Expression overlay; follows body bob |
| `rune/expressions/rune_eyes_surprised.png` | 320 × 160 | `docs/design/source/expressions/rune_eyes_surprised.png` | Expression overlay; follows body bob |
| `rune/expressions/rune_eyes_blink.png` | 320 × 160 | `docs/design/source/expressions/rune_eyes_blink.png` | Blink overlay; 4200 ms interval, 140 ms duration; follows body bob |
| `rune/effects/rune_glyph_glow.png` | 256 × 256 | `docs/design/source/effects/rune_glyph_glow.png` | Chest glyph glow; 0.65–1.00 alpha pulse over 2400 ms; follows body bob |
| `rune/animations/rune_hover_core_strip.png` | 1152 × 256 | `docs/design/source/rune_hover_core_strip_master.png` | 6 × 192 × 256 frames; 120 ms/frame (720 ms loop); fixed at hover base |
| `rune/effects/rune_ring_violet.png` | 768 × 256 | `docs/design/source/rune_ring_violet_master.png` | Static outer ring at hover base; fixed |
| `rune/effects/rune_ring_cyan.png` | 768 × 256 | `docs/design/source/rune_ring_cyan_master.png` | Static inner ring at hover base; fixed; drawn above violet |

- **Active rendering mode:** `PRODUCTION_LAYERED` automatically when the valid 1024 × 1536 `rune_body_idle.png` is loaded. Layers draw back to front: cosmetic effect → hover rings (violet, then cyan) → body → outfit → head accessory → eyes → chest glyph glow → hover core. Missing/invalid overlays are skipped individually. If the production body is missing or invalid, `DRAFT_FALLBACK` uses the preserved six 512 × 512 draft idle frames (180 ms/frame) and `PREVIEW_FALLBACK` uses the temporary preview; Quick Ball still prefers the draft frames and is unchanged.
- **Anchors:** measured and configured in `RuneAnchors`: `faceplate (0.5007, 0.1878)`, `chestGlyph (0.5046, 0.3300)`, `leftHand (0.7051, 0.5233)`, `rightHand (0.2949, 0.5233)`, `headTop (0.5000, 0.0389)`, `hoverCore (0.5046, 0.7794)`, `ringCenter (0.5046, 0.7794)`. `RuneAnchors.Unset` equals the configured defaults.
- **Reserved, not yet wired/present:** expression symbols, motes atlas, gold spark, action poses, outfits, accessories; future ring scale/alpha/rotation animation, body tilt, and procedural particles remain deferred.
- **Verification (2026-12-27):** `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest --console=plain` → BUILD SUCCESSFUL; 460 JVM tests across 43 suites passed (0 failed/errors/skipped); all 12 runtime assets verified byte-identical to their masters and present in the debug APK.
- **Manual checks pending:** on-device/emulator validation of production layer registration through the bob cycle, blink crossfade, hover loop, ring transparency/layering, phone/tablet layouts, fallback behavior, and Quick Ball animation. Automated JVM build/tests only; no device testing was performed.
