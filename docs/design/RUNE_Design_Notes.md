# RUNE — Design Notes & Asset Status

Last updated: 2026-12-27
Overall status: **Visual direction approved. Android foundation, character-rendering foundation, character-interaction foundation, temporary RUNE.png preview, Companion Echo Archive, Companion Bond System, Daily Companion Reminder, and Local Backup & Restore built and verified. The approved production idle layer set (body, seven eye overlays, glyph glow, six-frame hover core strip, violet and cyan rings) is integrated as PNG runtime assets under `app/src/main/assets/rune/`.**

---

## 1. How to read these notes

| Label | Meaning |
|---|---|
| **Reference image** | Visual source of truth. Never overwritten, never cropped for production art, never shipped in the app. |
| **Approved visual direction** | The look every RUNE asset must match. It is a target, not a shippable asset. |
| **Visual draft** | Artwork approved as the visual target, but still flattened with backdrop, baked FX, and drawn-in eyes. Not production-ready. |
| **Production-ready asset** | Clean layered export, transparent background, registered anchors, correct canvas size and format, verified against the visual direction. |
| **Blocked / Not started** | No file exists. Nothing is assumed to be in progress. |

**Production-ready runtime assets currently integrated: 12** — `rune_body_idle`, seven `rune_eyes_*` overlays (including `blink`), `rune_glyph_glow`, `rune_hover_core_strip`, `rune_ring_violet`, and `rune_ring_cyan` (see §4 and §5).

---

## 2. Reference images (untouched)

| File | Size | SHA-256 | Role | Status |
|---|---|---|---|---|
| `docs/design/RUNE.png` | 1024 × 1536 px, 32-bit ARGB PNG | `F295F8CFBD71D4BE089B94C5147D2181C4020F036F756C7BB2F2EB5C721DB16F` | **Primary visual reference** for RUNE's appearance and proportions. Also the **latest full-body artwork** and **approved visual target**. | **Visual draft only** — NOT a production asset |
| `docs/design/RUNE_ Mystic Cyber Companion.png` | 1312 × 1199 px, PNG | `7979DC6D1EF41D1693EB4D79433304F8724FB51F4B86EA9DF442950416A310F8` | **Secondary reference**: 6 facial expressions, side and back views, 4 action poses, detail callouts, palette swatches, "gold for special moments" rule. | Concept sheet only — NOT a production asset |

Rules for both files:
- Keep them untouched; never overwrite or edit either file.
- Superseding rule: `RUNE.png` wins for front-view appearance and proportions. The older sheet is used only for elements `RUNE.png` does not show (expressions, other angles, action poses) and those must be adapted to `RUNE.png`'s design and proportions.

### Why `RUNE.png` is a visual draft, not a production asset
- Opaque dark indigo backdrop with broad ambient glow.
- Baked hover FX: thruster plume, ground ripple rings, energy ribbons, floating diamond particles.
- Eyes are already drawn onto the faceplate (no separate expression layer).
- Single flattened image; body, FX, and backdrop are not separated.

It must not be cropped from its background, shipped as-is, or treated as a finished game sprite. It is the **target** that production masters are compared against.

---

## 3. Approved visual direction (from `RUNE.png`)

**Identity:** purple-and-cyan "Mystic Cyber" robotic companion. Calm, mysterious, always at your side.

**Proportions & silhouette**
- Full-body front view, hovering upright, arms relaxed slightly away from the body, legs straight with feet pointed down and close together.
- Helmet occupies roughly the top 30% of the figure height and is wider than the shoulder line; torso compact; legs long and fully armored.
- This exact head-to-body ratio and silhouette are locked. No redesign, no larger-head chibi proportion, no shortening of limbs.

**Head & face**
- Rounded purple crown shell with lilac/pink highlights, segmented top panels, silver/white rim strips framing the sides of the face and chin.
- Two tall pointed silver-and-purple crest fins; large circular ear modules with glowing cyan ring cores in silver/purple housings.
- Glossy near-black navy faceplate with subtle faceted highlights; no nose or mouth.
- Narrow, slanted, leaf-shaped cyan eyes (near-white core + soft cyan bloom), angled symmetrically upward toward the outer corners.

**Armor & body**
- Dark navy mechanical undersuit at neck, upper arms, joints, inner thighs, hands.
- Purple chest armor with silver angular trim; purple rounded shoulder pauldrons; purple V-shaped pelvis plate with a small glowing cyan diamond/triangle at its center.
- Bulky purple forearm gauntlets with silver/lavender upper shells and a circular cyan glow node on each outer side; silver elbow and wrist joints.
- Silver/lavender front thigh plates with cyan vertical seam lines, round dark knee caps with silver-purple guards, armored shins with cyan accents, layered purple/silver boots with cyan-lit details.

**Cyber Glyph**
- Centered glowing cyan emblem on the dark sternum plate: an outer diamond outline enclosing a nested chevron/diamond top with a vertical stem ending in a downward-pointing arrowhead. Shape, placement, and cyan bloom are signature and must be preserved.

**Hands & feet**
- Fully modeled mechanical hands: five articulated digits with visible knuckle segments in silver/gunmetal, dark palms, purple/silver back plates, fingers slightly curled.
- Detailed hover boots with layered armor, pointed toes, cyan accents, no flat ground contact.

**FX & backdrop (separate layers in production)**
- Cyan thruster plume under/between the feet, concentric cyan/violet ripple rings at the base, swirling cyan/violet ribbon arcs around the legs, floating cyan diamond/square particles and small dots.
- FX surround the character and are never part of the body layer.

**Rendering & palette**
- Clean high-gloss 2D illustration: bold dark linework, smooth/cel gradient shading, strong cyan rim light, violet under-lighting.
- Violet/purple, lavender highlights, silver/white, deep navy undersuit/faceplate, cyan glows. Gold is reserved for rare/special moments only.

---

## 4. Production-readiness register

Nothing below exists on disk unless a file path is listed.

| Item | Target | Status | Notes |
|---|---|---|---|
| Approved visual direction | `docs/design/RUNE.png` | **Approved (draft)** | Target only; not shippable |
| Stage 1 — `rune_body_idle_master.png` (full-body idle, transparent, blank faceplate, no FX) | 1024 × 1536 RGBA PNG master in `docs/design/source/` | **Approved & integrated (2026-12-27)** | Master `docs/design/source/rune_body_idle_master.png`, SHA-256 `EF176D591EA8FB757A7D5141E54F96D2F8CBDCE19B87A11206573BA132B364F3`; byte-identical runtime copy `app/src/main/assets/rune/character/rune_body_idle.png` |
| `rune_eyes_*` overlays (neutral, happy, curious, thinking, sleepy, surprised, blink) | 320 × 160 px each, registered to faceplate | **Approved & integrated (2026-12-27)** | Masters under `docs/design/source/expressions/`; byte-identical runtime copies under `app/src/main/assets/rune/expressions/` |
| `rune_glyph_glow` | 256 × 256 px | **Approved & integrated (2026-12-27)** | Master `docs/design/source/effects/rune_glyph_glow.png`; runtime copy `app/src/main/assets/rune/effects/rune_glyph_glow.png` |
| `rune_hover_core_strip` (6 frames) | 1152 × 256 px strip | **Approved & integrated (2026-12-27)** | Master `docs/design/source/rune_hover_core_strip_master.png`; runtime copy `app/src/main/assets/rune/animations/rune_hover_core_strip.png` |
| `rune_ring_cyan`, `rune_ring_violet` | 768 × 256 px each | **Approved & integrated (2026-12-27)** | Masters `docs/design/source/rune_ring_{cyan,violet}_master.png`; runtime copies `app/src/main/assets/rune/effects/rune_ring_{cyan,violet}.png` |
| `rune_motes_atlas` | 512 × 512 px (4 × 4 grid of 128 px cells) | **Not started** | Reserved; particle rendering deferred until artwork is approved |
| `rune_symbol_question`, `rune_symbol_sleep`, `rune_symbol_alert` | 160 × 160 px each | **Not started** | Reserved |
| `rune_spark_gold` | 128 × 128 px | **Not started** | Rare/special moments only |
| Action poses (music, meditate, holo-panel, rising) and their FX | 1024 × 1536 px each | **Not started** | Deferred |
| Outfits and accessories | Registered overlay layers | **Not started** | Deferred |
| Artwork runtime exports | `app/src/main/assets/rune/<folder>/rune_*.png` | **Integrated (2026-12-27)** | 12 approved PNGs copied byte-for-byte from `docs/design/source/`; draft idle frames, preview, and `.gitkeep` markers retained |
| Android project foundation | Single `:app` Compose module, package `com.rune.companion` | **Built (2026-12-23)** | Debug APK builds; minimal dark foundation screen only |
| Android character rendering | Compose layered-2D stage (`ui/character/`) | **Production idle layers integrated (2026-12-27)** | Asset loader with cache, production/staged fallback resolver, body/expression/hover/energy layers, idle bob + blink gated by asset presence, visibility and lifecycle; measured anchors configured; eyes and glyph glow follow the shared body bob |
| Android character interaction | Pure interaction engine + stage tap handling (`ui/character/RuneInteraction.kt`, `RuneCharacterStage.kt`) | **Foundation built (2026-12-23)** | Temporary Happy tap reaction with 800 ms cooldown and 1.8 s duration on the existing active idle clock; shared stage-fit/body hit-test geometry; accessible interaction action; Neutral fallback for missing expression art; no persistence, artwork, or extra effects added |
| Android Companion Echo Archive | Read-only Collection archive (`collection/`, `ui/collection/RuneCollectionScreen.kt`) | **Built (2026-12-23)** | Claimed quest rewards grouped by date newest first with quest title, XP, claim time, total Echo/day summary, unknown-quest fallback, lazy list, lifecycle refresh; reads existing quest ledger only, no new persistence or rewards |
| Android Companion Bond | Persistent relationship progression (`bond/`, `ui/home/RuneBondCard.kt`) | **Built (2026-12-24)** | Separate from XP/levels/Achievements; gains from accepted interactions (capped 5/day), unique claims (+2), and later-day returns (+2; first visit is baseline); five levels, dismissible milestone banner, Home overlay card, local `rune_bond_state`; no artwork or rewards |
| Android Daily Companion Reminder | Opt-in local daily reminder (`reminder/`, Settings section) | **Built (2026-12-24)** | Off by default at 08:00 local; settings in `rune_reminder_settings`; inexact Doze-friendly one-shot `AlarmManager` chain; separate notification channel; boot/time/timezone/package reschedule; native time picker and permission warnings; no artwork or new dependencies |
| Android Local Backup & Restore | Offline JSON export/import for all six SharedPreferences stores (`backup/`, Settings section) | **Built (2026-12-24)** | Versioned `rune-backup` JSON v1 via SAF; strict pure-Kotlin JSON parser/validator; 2 MiB limit; duplicate-key/claim rejection; summary + explicit confirmation; durable temp/sync/atomic-rename recovery journal; six-store commit apply, verify, rollback; `RuneApplication` startup recovery blocking inconsistent use; platform backup/device transfer disabled; no database, cloud, artwork, or new dependencies |

**Next asset work:** reserved assets (symbols, motes atlas, gold spark, action poses, outfits, accessories) and any future ring scale/alpha/rotation animation remain unimplemented. Wait for explicit approval before generating or adding any further artwork or features.

---

## 5. Integrated production asset plan

### Layer stack, back to front (as implemented)
1. `rune_ring_violet` — static RGBA layer at the hover base; drawn behind the body; fixed during body bob. Future scale/alpha/rotation animation is deferred.
2. `rune_ring_cyan` — static RGBA layer at the hover base; drawn above violet and behind the body; fixed during body bob. Future scale/alpha animation is deferred.
3. `rune_body_idle` — production master with shared vertical sinusoidal bob (±10 design units, 3600 ms period); small tilt is not implemented.
4. `rune_eyes_<expression>` / `rune_eyes_blink` — registered to the faceplate, crossfade and blink; follows the shared body bob.
5. `rune_glyph_glow` — chest glyph pulse (0.65–1.00 alpha, 2400 ms period); registered to the static emblem; follows the shared body bob.
6. `rune_symbol_<kind>` — reserved; pop/fade near head (`?`, `z`, `!`), not drawn.
7. `rune_hover_core_strip` — 6 frames of 192 × 256, 120 ms per frame (720 ms loop), fixed at the hover base during body bob.
8. Motes — procedural particles from atlas, behind and in front of body; deferred.

### Bob policy (approved)
The production body applies the shared vertical bob offset (`RuneIdleMotion.bobOffset`, ±10 design units over 3600 ms). Eye overlays (`RuneExpressionLayer`) and chest glyph glow (`RuneEnergyEffectLayer`) apply the exact same offset to their anchor positions so they stay registered to the body throughout the cycle. Hover core and both hover rings remain fixed at the hover base and do not follow the bob. The same bob math is shared through `RuneAnchor.toStagePoint(verticalOffset)`.

### Formats, canvas sizes, and runtime paths
Runtime artwork is shipped as **PNG** copies byte-identical to the approved PNG masters (WebP conversion was not used). The loader still tries `.png` first and then `.webp`; only one format exists per base path.

| Asset | Canvas | Runtime path under `app/src/main/assets/` | Status |
|---|---|---|---|
| `rune_body_idle` | 1024 × 1536 RGBA | `rune/character/rune_body_idle.png` | Integrated |
| `rune_eyes_neutral`, `_happy`, `_curious`, `_thinking`, `_sleepy`, `_surprised`, `_blink` | 320 × 160 RGBA each | `rune/expressions/rune_eyes_<name>.png` | Integrated |
| `rune_glyph_glow` | 256 × 256 RGBA | `rune/effects/rune_glyph_glow.png` | Integrated |
| `rune_hover_core_strip` | 1152 × 256 (6 frames of 192 × 256) RGBA | `rune/animations/rune_hover_core_strip.png` | Integrated |
| `rune_ring_violet`, `rune_ring_cyan` | 768 × 256 RGBA each | `rune/effects/rune_ring_{violet,cyan}.png` | Integrated |
| `rune_motes_atlas` | 512 × 512 (4 × 4 cells of 128 × 128) | `rune/effects/rune_motes_atlas.png` | Reserved; not present |
| `rune_symbol_*` | 160 × 160 each | `rune/expressions/rune_symbol_*.png` | Reserved; not present |
| `rune_spark_gold` | 128 × 128 | `rune/effects/rune_spark_gold.png` | Reserved; not present |
| Action poses (later) | 1024 × 1536 each | `rune/character/rune_pose_<name>.png` | Future stage |
| Outfits and accessories (later) | 1024 × 1536 | `rune/outfits/...`, `rune/accessories/...` | Future stage |

All integrated runtime files are 8-bit RGBA PNGs with transparent backgrounds and SHA-256 hashes identical to their `docs/design/source/` masters. The source masters stay in `docs/design/source/` and are never packaged.

### Stage 1 idle-body definition of done
- 1024 × 1536 RGBA PNG, true transparent background, clean anti-aliased edges with no backdrop fringe.
- Full body from helmet crest to feet, centered, matching `RUNE.png` proportions, silhouette, armor shapes, glyph, hands, and feet.
- Dark glass faceplate left blank (no eyes, no eye glow) so eye overlays can be registered on top.
- No halo rings, ground circle, hover plume, particles, sparks, ambient glow spill, drop shadow, floor, text, or labels.
- About 80–100 px of empty padding below the feet for the hover core.
- No cropping or tracing from either reference image; authored against the references.

### Design-space stage and anchors
- Body design space: 512 × 768 units, exported at 2× (1024 × 1536 px).
- Compose stage: 768 × 900 design units so rings and particles are never clipped.
- Anchors are measured from the approved `rune_body_idle_master.png` (and the approved hover-base composite for hover FX) and configured in `RuneAnchors` in `RuneStageSpec.kt`. `RuneAnchors.Unset` now equals the configured defaults:

| Anchor | Normalized (x, y) | Stage position | Master pixel |
|---|---|---|---|
| `faceplate` | `(0.5007, 0.1878)` | `(384.5376, 169.02)` | `(513.0752, 290.04)` |
| `chestGlyph` | `(0.5046, 0.3300)` | `(387.5328, 297.0)` | `(519.0656, 546.0)` |
| `leftHand` | `(0.7051, 0.5233)` | `(541.5168, 470.97)` | `(827.0336, 893.94)` |
| `rightHand` | `(0.2949, 0.5233)` | `(226.4832, 470.97)` | `(196.9664, 893.94)` |
| `headTop` | `(0.5000, 0.0389)` | `(384.0, 35.01)` | `(512.0, 22.02)` |
| `hoverCore` | `(0.5046, 0.7794)` | `(387.5328, 701.46)` | `(519.0656, 1354.92)` |
| `ringCenter` | `(0.5046, 0.7794)` | `(387.5328, 701.46)` | `(519.0656, 1354.92)` |

### Folder layout (current)
Android `res/` folders cannot be nested, so the organized runtime artwork lives under `app/src/main/assets/rune/` and is loaded from there.

```
docs/design/
├─ RUNE.png                              (reference, untouched)
├─ RUNE_ Mystic Cyber Companion.png      (reference, untouched)
├─ RUNE_Design_Notes.md                  (this file)
└─ source/                               (approved production masters, not packaged)
   ├─ rune_body_idle_master.png
   ├─ rune_body_reference.webp           (reference only; PNG-encoded container)
   ├─ rune_hover_core_strip_master.png
   ├─ rune_ring_violet_master.png
   ├─ rune_ring_cyan_master.png
   ├─ expressions/                       rune_eyes_{neutral,happy,curious,thinking,sleepy,surprised,blink}.png
   └─ effects/                           rune_glyph_glow.png

app/src/main/assets/rune/
├─ README.md
├─ character/                            rune_body_idle.png (production)
├─ expressions/                          rune_eyes_*.png (7 production overlays)
├─ animations/                           rune_hover_core_strip.png (production); rune_idle/idle_01..06.png (draft fallback, unchanged)
├─ effects/                              rune_glyph_glow.png, rune_ring_violet.png, rune_ring_cyan.png (production)
├─ preview/                              rune_reference_preview.png (temporary fallback, unchanged)
├─ outfits/                              reserved for future approved layers (`.gitkeep` only)
└─ accessories/                          reserved for future approved layers (`.gitkeep` only)
```

### Future clothing and accessory layers
- Drawn over the body in slot order: back accessory → body → outfit → chest glyph/glow → eyes → head/face accessory → FX.
- Outfits never erase the base character, so removal is instant.
- Items covering the chest leave the glyph visible or provide a cutout for the glow.
- Registered to the same 1024 × 1536 body canvas.
- Gold accents reserved for rare/special items and moments.

---

## 6. Android foundation (built 2026-12-23)

| Setting | Value |
|---|---|
| Project root | `C:\Users\coron\Documents\RUNE` — single `:app` module, Kotlin DSL + version catalog |
| Gradle | 9.8.2 (wrapper; `gradle-9.8.2-all.zip`) |
| Android Gradle Plugin | 9.4.1 with built-in Kotlin 2.2.10 (no separate Kotlin Android plugin) |
| Compose compiler | `org.jetbrains.kotlin.plugin.compose` 2.2.10 |
| Compose | BOM 2026.12.00 (UI/foundation/runtime 1.13.1, Material3 1.5.0) |
| SDK levels | compileSdk 37 + `compileSdkMinor = 2` (android-37.2), targetSdk 37, minSdk 26 |
| Gradle JDK / bytecode | Temurin 21.0.13.1 / Java and Kotlin target 17 |
| Package / app label | `com.rune.companion` / RUNE |
| Dependencies | core-ktx 1.20.0, lifecycle-runtime-ktx 2.11.1, activity-compose 1.13.1, Compose UI/graphics/tooling-preview, Material3, plus JUnit/AndroidX test basics. No Room, DataStore, Hilt, Navigation, Coil, or Lottie/Rive yet. |
| Current UI | `RuneHomeScreen` hosts `RuneCharacterStage`; with the approved production body present it renders the `PRODUCTION_LAYERED` idle stack (rings, body, expressions/blink, glyph glow, hover core), while the six-frame draft idle and temporary `RUNE.png` preview remain fallbacks; it overlays the compact Bond card, and keeps the dark Mystic Cyber foundation screen and status text if no character is available |
| Runtime artwork folders | `app/src/main/assets/rune/` holds the 12 approved production PNGs (`character/`, `expressions/`, `animations/`, `effects/`), the unchanged six draft idle frames under `animations/rune_idle/`, the temporary preview under `preview/`, and `.gitkeep` markers in reserved folders |
| Launcher icon | Simple geometric placeholder adaptive icon; final branding comes later |

**compileSdk note:** Compose 1.13.1 AAR metadata requires `minCompileSdk=37` with `minCompileMinorSdk=1` (API 37.1+). Android SDK Platform 37.2 was installed additively via the official Android CLI (`platforms/android-37.2`); existing SDK platforms were not modified. `targetSdk` remains 37.

**Verification (no emulator used):**
- `gradlew.bat :app:assembleDebug` → BUILD SUCCESSFUL. APK: `app/build/outputs/apk/debug/app-debug.apk` (debug-signed, 12.4 MB).
- `gradlew.bat :app:testDebugUnitTest :app:assembleDebugAndroidTest` → BUILD SUCCESSFUL. 1 unit test passed; instrumented-test APK compiled only (not executed).
- Reference image SHA-256 values re-checked and unchanged.

### Character-rendering foundation (built 2026-12-23)

| Item | Detail |
|---|---|
| Package | `com.rune.companion.ui.character` — no new dependencies |
| Asset loader | `RuneAssetLoader.kt` decodes transparent artwork from `assets/rune/...` off the main thread into `ImageBitmap`; tries `.png` then `.webp`; process-wide `RuneAssetCache` avoids repeated loads/decodes during recomposition, including a cached six-frame idle animation; missing files resolve to `Missing` |
| Stage | `RuneCharacterStage.kt` — design-space 768 × 900 stage, uniformly scaled and centered; production layer order back to front: cosmetic effect → hover rings (violet, then cyan) → body → outfit → head accessory → eyes → chest glyph glow → hover core |
| Layers | `RuneBodyLayer` (production body or full-canvas draft frames with uniform aspect fit, vertical bob), `RuneExpressionLayer` (eyes overlay + blink crossfade, follows body bob), `RuneHoverEffectLayer` / `RuneHoverCoreLayer` (static rings + 6-frame hover strip fixed at hover base), `RuneEnergyEffectLayer` (glyph glow pulse follows body bob; motes/particles deferred until artwork exists) |
| Idle clock | `RuneIdleClock.kt` — one `withFrameNanos` loop; runs only while the loaded character is on the stage, `isVisible` is true, and the lifecycle is `RESUMED`; time freezes on pause and resumes without jumping; production/draft character bob is a 3.6 s sinusoidal ease-in-out vertical float of ±10 design units; draft idle frames advance at 180 ms each (1.08 s loop) |
| Anchors | `RuneAnchors` in `RuneStageSpec.kt` — measured normalized stage coordinates configured by default (see §5 table); layers still skip safely if an anchor is explicitly set to `null` |
| Missing artwork | `RuneCharacterAssetResolver` selects `PRODUCTION_LAYERED` when a valid 1024 × 1536 production body is loaded; otherwise it falls back to the six draft idle frames (`DRAFT_FALLBACK`), then the temporary `RUNE.png` preview (`PREVIEW_FALLBACK`) when enabled, and keeps the foundation content when none is loaded; no placeholder art or silhouette is drawn. Non-body production FX missing/invalid are skipped individually without breaking the layered stage |
| Artwork | 12 approved production PNGs integrated byte-for-byte: body (1024 × 1536), 7 expressions (320 × 160), glyph glow (256 × 256), hover core strip (1152 × 256), violet and cyan rings (768 × 256 each). The six supplied 512 × 512 RGBA draft idle frames remain under `animations/rune_idle/`, and the temporary `preview/rune_reference_preview.png` copy remains as fallback |

**Stage 1 foundation verification (2026-12-23, no emulator used):**
- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest` → BUILD SUCCESSFUL.
- Unit tests: existing test plus new `RuneIdleMotionTest` and `RuneStageSpecTest` passed; instrumented-test APK compiled only (not executed).
- Reference image SHA-256 values re-checked and unchanged.

### Production idle asset integration (2026-12-27)

- **Bob alignment fix:** `RuneAnchor.toStagePoint(verticalOffset)` in `RuneDraw.kt` accepts the shared vertical offset. `RuneExpressionLayer` (faceplate/eyes) and `RuneEnergyEffectLayer` (chest glyph glow) pass `RuneIdleMotion.bobOffset(timeMs)` so both follow the production body's exact ±10 design-unit vertical bob over the 3600 ms sinusoidal cycle. Body bob timing/amplitude are unchanged. Hover core and both rings remain fixed at the hover base. Added `RuneBodyLayoutTest` checks that eye and glyph centers track the body's production placement at minimum (900 ms), midpoint (1800 ms), and maximum (2700 ms) bob offsets.
- **Runtime assets:** all 12 approved master PNGs were copied byte-for-byte to the exact `RuneAssetPaths` locations listed in §5 with no artwork edits or WebP conversion. Each runtime file is a valid 8-bit RGBA PNG with the approved canvas dimensions and a SHA-256 identical to its source master.
- **Loader/validator compatibility:** no loader, resolver, or validator changes were needed. `RuneAssetPaths` already covers the body, all 7 expressions + blink, glyph glow, hover core strip, and both rings. A valid 1024 × 1536 body selects `PRODUCTION_LAYERED`; each overlay is dimension-validated and skipped safely if missing or invalid. Decoded production cache footprint is ~10.24 MiB if all 12 are loaded, within the 32 MiB cache budget.
- **Paths, dimensions, timings:**
  - Body: `rune/character/rune_body_idle.png`, 1024 × 1536, static master + 3600 ms sinusoidal ±10 design-unit bob.
  - Eyes: `rune/expressions/rune_eyes_{neutral,happy,curious,thinking,sleepy,surprised,blink}.png`, 320 × 160 each; blink every 4200 ms for 140 ms; expressions follow body bob.
  - Glyph glow: `rune/effects/rune_glyph_glow.png`, 256 × 256; alpha pulse 0.65–1.00 over 2400 ms; follows body bob.
  - Hover core strip: `rune/animations/rune_hover_core_strip.png`, 1152 × 256 = 6 frames of 192 × 256; 120 ms per frame (720 ms loop); fixed at hover base.
  - Rings: `rune/effects/rune_ring_violet.png` and `rune/effects/rune_ring_cyan.png`, 768 × 256 each; static; violet behind cyan; fixed at hover base.
- **Preserved behavior:** all six draft idle frames under `assets/rune/animations/rune_idle/`, the temporary preview, fallback rendering modes, and the Quick Ball loader/assets/behavior are unchanged. Quick Ball continues to prefer its six draft idle frames over the production body.
- **Not implemented / manual checks:** ring scale/alpha/rotation animation, tilt, motes, symbols, and gold spark remain deferred. On-device visual alignment, blink, hover loop, ring layering, and device-width rendering checks have not been performed; automated JVM/build validation only.
- **Verification (2026-12-27):** `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest --console=plain` → BUILD SUCCESSFUL; **460 JVM tests across 43 suites passed (0 failed/errors/skipped)**; debug APK 19,396,150 bytes with all 12 production PNGs packaged; instrumentation APK compiled only (1,123,190 bytes); all 12 runtime hashes match their source masters and reference/image source hashes remained unchanged.

### Temporary RUNE.png preview (2026-12-23)

- `docs/design/RUNE.png` is copied byte-for-byte to `app/src/main/assets/rune/preview/rune_reference_preview.png`; the original reference remains untouched and has the same SHA-256 as the copy.
- `RuneTemporaryPreview.kt` holds the preview switch and asset path. `RuneHomeScreen` loads the preview only when the production idle animation and `BODY_IDLE` artwork are unavailable, and retains `FoundationContent` if none loads.
- The 1024 × 1536 (2:3) image is displayed through the existing body slot at 512 × 768 design units, the full 2:3 body rectangle in the 768 × 900 stage. Existing stage-fit scaling keeps the full image visible without cropping or distortion, and interaction/geometry behavior is unchanged.
- The flattened reference has an opaque dark indigo backdrop and baked-in effects. It is a temporary visual preview, not transparent production artwork; layers, expressions, idle bob, and interaction state remain independent of the baked image.
- Removal: delete the preview PNG and `assets/rune/preview/`, delete `RuneTemporaryPreview.kt`, restore `RuneHomeScreen` to use the production idle animation and `RuneAssetPaths.BODY_IDLE`, and remove these preview notes.

### Companion Bond System (built 2026-12-24)

- Pure `BondEngine` with `BondCatalog` levels: **First Signal** (0), **Echo** (25), **Resonance** (75), **Harmony** (150), **Mystic Bond** (250). Bond is independent of XP, player level, Achievements, and Collection.
- Progress sources: accepted character interaction (+1, max 5 per local day), unique quest claim keyed by date + quest ID (+2, including one-time historical synchronization), and a return on a strictly later local date (+2). The first recorded app visit sets the baseline date with 0 Bond.
- `BondStateStore` uses a new `rune_bond_state` preferences file with save-before-publish behavior and failure logging; no protected system's storage format changes.
- `RuneCharacterStage` gains an optional accepted-interaction callback; cooldown, timing, geometry, and rendering are unchanged. `MainActivity.onResume()` records the Bond daily visit alongside the existing quest open event.
- `RuneBondCard` overlays the lower Home area with level, total Bond, progress, and a dismissible one-time milestone banner. The temporary preview asset, stage sizing, layers, and artwork remain unchanged.

### Daily Companion Reminder (built 2026-12-24)

- Pure `ReminderSchedule` computes the next local trigger with `java.time`, handling exact-time boundaries, timezones, DST gaps, and ambiguous fall-back times.
- `ReminderSettingsStore` uses a separate `rune_reminder_settings` preferences file (default off, 08:00 local) written with `commit()`. No existing preference files or keys are touched.
- `DailyReminderScheduler` uses `AlarmManager.setAndAllowWhileIdle` as an inexact, Doze-friendly one-shot alarm; no exact-alarm permissions are requested. `DailyReminderReceiver` shows the reminder and schedules the next day.
- `DailyReminderNotifier` uses the separate `rune_daily_reminder` channel and existing monochrome notification icon; tapping opens RUNE.
- `ReminderRescheduleReceiver` restores scheduling after boot, time changes, timezone changes, and package replacement. `ReminderController` keeps previous state on scheduling/save failure and publishes `StateFlow` UI state.
- Settings adds `RuneReminderSection` with enable switch, time display, native Android `TimePickerDialog`, notification permission warnings/request, and an open-notification-settings action. Existing Quick Ball controls are preserved; no Home, character, artwork, navigation, or gameplay systems changed.

### Local Backup & Restore (built 2026-12-24)

- Pure JVM backup core: `BackupJson` (strict parser/writer for objects, arrays, strings with escapes, booleans, null, integers, finite numbers; rejects duplicate keys, trailing content, malformed escapes, and non-finite numbers), `BackupCodec` (version 1 `rune-backup` envelope and journal codec with deterministic ordering), and `BackupValidator` (all six sections, types, ranges, dates, known IDs, unique claims, cross-store claim-key subsets, pending level/milestone bounds, and semantic rules). Unknown fields inside version 1 are ignored; unsupported versions are rejected.
- Backup format excludes raw preference XML and derived data; it stores logical state for quests (active date, progress, claims), progression (total XP, processed claim keys, pending level-up), achievements (unlocked IDs), Bond (points, processed claim keys, dates, daily interactions, pending milestone), reminder (enabled, hour, minute), and Quick Ball (x/y fractions). The six existing preference files, keys, encodings, and defaults are unchanged; Quick Ball drag saving still uses `apply()`, with a separate commit-based `saveForRestore()`.
- `BackupController` handles SAF `CreateDocument("application/json")` export (`rune-backup-YYYY-MM-DD.json`, UTF-8 without BOM, complete buffer written only after build) and `OpenDocument` import with a strict 2 MiB read bound and strict UTF-8 decoding. Imported data is validated and summarized before an explicit confirmation dialog; cancellation leaves data untouched and the pending target exists in memory only.
- `AndroidBackupStateStore` maps the six stores to backup data and applies all six with synchronous `commit()` calls. On restore success, controllers reload (quest, progression, achievements, Bond, collection) and reminder scheduling is reconciled; a running Quick Ball overlay is not moved, and the restored fraction is used on the next Quick Ball start.
- `BackupRestoreCoordinator` uses `FileRestoreJournalStore` under `filesDir` (`restore_journal.json`): writes previous + target to a temp file, flushes and `fd.sync()`, then atomically renames; SharedPreferences are not touched until the journal write succeeds. It verifies all six stores against the target before deleting the journal. On failure it rolls back and verifies previous; failed rollback retains the journal and returns a recovery-required result.
- `RuneApplication` runs journal recovery in `onCreate()` before activities, receivers, or services read state. It keeps a verified target, removes the journal when previous is intact, restores and verifies previous from a mixed state, or blocks normal use (settings screen shows a retry recovery screen; receivers/Quick Ball service no-op) while retaining the journal. Recovery never imports external backups.
- Manifest sets `android:allowBackup="false"` and `RuneApplication`; `res/xml/backup_rules.xml` and `data_extraction_rules.xml` explicitly exclude all domains from cloud backup and device transfer while preserving existing permissions, channels, and receivers.
- Settings adds a `RuneBackupSection` below the unchanged Reminder and Quick Ball sections, with ghost-style Export Backup / Import Backup actions, loading/working state, inline success/failure messages, validated summary dialog, and destructive restore confirmation. Existing five primary navigation destinations and gameplay rules are unchanged.
- Tests: `BackupJsonTest`, `BackupCodecTest`, `BackupValidatorTest`, and `BackupRestoreCoordinatorTest` cover parsing/writing, deterministic round-trip, unknown fields, unsupported versions, type/range/semantic rejections, duplicate keys/claims, success, failure rollback, failed rollback journal retention, crash recovery for previous/target/mixed states, corrupted/invalid journals, and journal-delete failure.

### Quick Ball upgrade (built 2026-12-24)

- **Orb and docking:** keeps the 56dp Mystic Cyber orb in `QuickBallOverlayView` and the existing `QuickBallPositionStore` schema (`quick_ball_position` with `x_fraction`/`y_fraction`). Collapsed drags snap to the nearest left/right safe-area edge and remain vertically draggable; `x=0` means left and `x=1` means right. Legacy intermediate positions load on the nearest side without migrating storage; the normalized dock is saved only after a completed drag or minimize. Double-tapping the closed orb collapses the orb window into a 24dp-wide slim edge tab (14dp visual handle, 40dp tall) at the same vertical position; single tap opens the wheel after the double-tap timeout, and tapping the tab or swiping it away from the edge restores the full orb. Safe area uses `currentWindowMetrics` system bars, display cutout, gesture insets, and an 8dp margin (API 30+), with the existing fallback on older versions.
- **Expanded character and semicircle menu:** replacing the old two-button menu, `QuickBallWheelView` is a plain Android Canvas view (no Compose in the overlay) that animates the orb into a transparent dock-edge-mirrored semicircle menu (180dp × 276dp base) with the RUNE character reduced to 96dp near the semicircle center. A right-docked menu opens left like `(`; a left-docked menu opens right like `)`, mirroring automatically. Only the RUNE character, semicircular arc stroke, icons, and glow effects are drawn; the filled glass panel is gone, the view background is explicitly transparent, and the overlay window uses `PixelFormat.TRANSLUCENT` with no rectangular background or dim behind. All ten icon-only actions sit on a continuously rotating wheel at 36° spacing; up to five icons are visible across the 90° semicircular arc at a 108dp wheel radius with 20dp icon radius and edge fade. Dragging the icon or arc zone moves icons smoothly along the arc; releasing eases to the nearest 36° slot without executing anything, and tapping an icon selects it. Gestures stay pending until movement exceeds the lock distance (1.5× touch slop or 12dp), and active pointer IDs are tracked across `ACTION_DOWN`/`ACTION_MOVE`/`ACTION_UP`/`ACTION_CANCEL`/`ACTION_POINTER_UP`; any movement beyond touch slop cancels a tap. Action-area drags rotate the wheel, the character or empty open area moves the whole expanded window inside the safe area, and the menu stays where released when dragged. Minimize belongs only to the closed orb: `QuickBallOrbTapRules` detects a double tap using the first tap's up time and position, the second tap's down time and position, `ViewConfiguration.getDoubleTapTimeout()`, and twice the scaled touch slop. The first clean tap schedules a delayed single tap; a valid second tap cancels it and collapses the orb window into the edge tab, while movement beyond touch slop starts a drag and protects taps. `ACTION_CANCEL` or pointer loss resets the gesture safely. On the minimized tab, a tap or a swipe away from the edge detected by `QuickBallEdgeSwipeRecognizer` (raw screen coordinates, active pointer ID, complete touch sequence, scaled touch slop, `ACTION_UP` confirmation, safe reset) restores the full orb. Normal close returns the orb to its previously saved dock.
- **Character source:** `QuickBallCharacterLoader` decodes the six supplied idle frames once into a Quick Ball-sized cached set (sampled for the 96dp character), with `rune/character/rune_body_idle` then `rune/preview/rune_reference_preview` as fallback; all bitmaps are recycled on service release. The expanded character reuses the shared frame sequence, 180 ms frame timing, sinusoidal bob, and `QuickBallIdleAnimation` visibility/transition gate; the collapsed/minimized orb stays static. No new artwork, reference edits, large assets, or dependencies were added.
- **Actions:** Home, Back, Recent Apps, Power Menu, Lock Screen, Volume Up, Volume Down, Screenshot, Open RUNE, Hide Quick Ball. Power Menu only invokes the system power dialog (`GLOBAL_ACTION_POWER_DIALOG`); RUNE never directly powers off or reboots. Volume uses `AudioManager` media stream with the normal `MODIFY_AUDIO_SETTINGS` permission; Volume Up/Down leave the expanded menu open for repeated taps while every other action keeps its existing collapse behavior. Screenshot (API 30+) temporarily hides the orb, calls `AccessibilityService.takeScreenshot`, copies/closes the hardware buffer, restores the orb, and saves PNG via MediaStore into `Pictures/RUNE` with `IS_PENDING` (no storage permission). Open RUNE uses the explicit `MainActivity` intent and overlay exemption.
- **Optional Accessibility scope:** `QuickBallAccessibilityService` is a minimal service for global actions and screenshots only. Its XML requests `canTakeScreenshot=true` with `canRetrieveWindowContent=false`, `canPerformGestures=false`, `canRequestFilterKeyEvents=false`, default flags, no event types, and no touch exploration; `onAccessibilityEvent`/`onInterrupt` are no-ops and no data is collected. It is never auto-enabled or bypasses consent. Settings shows status and opens system Accessibility settings. Home/Back/Recents/Power Menu/Lock/Screenshot remain visible but dimmed when unavailable and show feedback without closing the wheel; Lock requires API 28+ and Screenshot API 30+.
- **Permissions:** existing overlay/foreground/notification permissions unchanged, plus normal `MODIFY_AUDIO_SETTINGS`. Accessibility is user-enabled generally, not a runtime permission.
- **Tests:** pure JVM tests cover edge snapping/nearest side, legacy fraction compatibility, vertical safe-area clamping, expanded placement/scaling, semicircle dimensions, continuous arc icon positions and 36° spacing/tap-target clearance, left/right mirroring, smooth rotation along the arc and snap/focus, action availability by Accessibility and SDK, volume menu persistence, gesture-zone hit testing, action-area rotation versus menu drag, tap decisions and movement-cancelled action protection, closed-orb double-tap timeout/slop rules, edge-swipe recognition for tab restore across both dock sides, touch-slop threshold, quick swipes without move events, peak travel retention across jitter/release drift, active pointer ID mismatch and cancellation, complete touch-sequence retention and reset, tap protection after movement away and back, minimized edge-tab placement, and restore to the same vertical position. No device/emulator instrumentation test was run.
- **Verification (2026-12-24):** `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest --console=plain` → BUILD SUCCESSFUL; 229 JVM tests passed (0 failed/skipped) across 20 suites; debug APK 16,320,264 bytes at `app/build/outputs/apk/debug/app-debug.apk`; instrumentation APK compiled only (1,122,134 bytes); reference image SHA-256 hashes unchanged.
- **Closed-orb double-tap minimize (2026-12-25):** switched minimize to a double tap on the closed orb because on-device swipe minimize did not trigger: `QuickBallOrbTapRules` uses first-up/second-down timing and position with the system double-tap timeout and twice scaled touch slop; the single tap is delayed by the double-tap timeout so a second tap can cancel it, and dragging beyond touch slop still moves/docks the orb and protects taps. Double-tap minimize collapses the window to a slim on-screen edge tab (24dp touch window, 14dp visual handle) while preserving vertical position and the existing fraction format; tapping or swiping the tab away from the edge restores the full orb using `QuickBallEdgeSwipeRecognizer`. The opened wheel has no action-area or edge-drag minimize; action/arc drags rotate, character/background drags move the menu, and normal close restores the saved dock. Removed obsolete swipe-threshold minimize code and tests. **Verification (2026-12-25):** exact Gradle command → BUILD SUCCESSFUL; **229 JVM tests passed (0 failed/skipped) across 20 suites**; debug APK 17,560,948 bytes; instrumentation APK compiled only (1,123,190 bytes); reference image SHA-256 hashes unchanged. Physical Xiaomi 11T (Android 14) inspection confirmed the foreground service and expanded overlay window (`495×759px` right-docked wheel), but full gesture execution could not be completed: MIUI rejected shell/UiAutomation input injection (`INJECT_EVENTS`) and the optional Accessibility service was not bound for the probe. On-device double-tap verification is not claimed.
- **Limitations:** Quick Ball's expanded character uses the supplied idle frames and keeps the temporary flattened preview only as fallback; Quick Ball Accessibility actions require manual user enablement and on Android 13/14 sideloaded installs may require allowing Restricted Settings from app info; screenshot can fail on secure windows or system rate limits; full overlay gestures and animation smoothness have not been physically verified on the Xiaomi 11T because MIUI blocked probe input injection and no on-device animation check was performed.

---

## 7. Guardrails

- Do not redesign RUNE. No larger-head chibi proportions; preserve `RUNE.png`'s head-to-body ratio.
- Do not overwrite or edit either reference image.
- Do not crop the character from its background or use reference crops as production artwork.
- Do not generate expressions, animation frames, or FX until the current stage is approved.
- The approved production idle layer set is integrated; do not generate or add further character artwork (symbols, motes, gold spark, poses, outfits, accessories) or additional features until explicitly approved.
- Rendering approach is fixed as layered 2D raster art in Jetpack Compose: no 3D engine, no Lottie/Rive, no extra dependencies. The approved exception is the Quick Ball overlay, which uses classic Android Views/Canvas because it is hosted in `WindowManager`.
- FX are tuned for dark navy/indigo surfaces; the character stage must not be placed on white.
- Wait for explicit approval between asset stages.

---

## 8. Change log

- **2026-12-23** — Notes created. `RUNE.png` registered as primary visual reference, latest full-body artwork, and approved visual direction (visual draft, not production asset). Older concept sheet retained as secondary reference. Stage 1 recorded as blocked; all other assets recorded as not started. No production-ready assets exist.
- **2026-12-23** — Android foundation scaffolded (Gradle 9.8.2, AGP 9.4.1 built-in Kotlin 2.2.10, Compose BOM 2026.12.00, compileSdk 37.2 / targetSdk 37 / minSdk 26, package `com.rune.companion`). Runtime artwork folders created under `app/src/main/assets/rune/` (empty). Debug APK build, unit test, and instrumented-test compilation passed without an emulator. No character artwork generated and no character code added.
- **2026-12-23** — Stage 1 character-rendering foundation implemented under `ui/character/`: cached PNG/WebP asset loader, modular body/expression/hover/energy layers, idle bob + blink clock gated by body asset, stage visibility and `RESUMED` lifecycle, configurable unset `RuneAnchors`, and foundation-screen fallback when artwork is absent. No dependencies, SDK settings, reference images, or artwork added. Build, unit tests and instrumented-test compilation passed.
- **2026-12-23** — Character interaction foundation implemented under `ui/character/`: pure `RuneInteractionEngine` with configurable cooldown and temporary Happy reaction using the existing active idle clock, shared stage-fit and body hit-test geometry reused by rendering, accessible stage tap action, and Neutral fallback when an expression overlay is unavailable. Interaction state is temporary and in-memory; idle motion, blink, hover, glyph pulse, expression support and anchors are unchanged. No dependencies, persistence, artwork, or extra effects added.
- **2026-12-23** — Temporary `RUNE.png` preview added: byte-identical preview copy under `assets/rune/preview/`, `RuneTemporaryPreview.kt` switch/path, and `RuneHomeScreen` fallback that prioritizes production body art, then preview, then foundation content. Original reference image unchanged; no dependencies, stage geometry, interaction, or rendering architecture changes.
- **2026-12-23** — Step 7 Companion Echo Archive implemented for Collection: read-only archive of claimed quest rewards grouped by date newest first, summary counts, quest title/XP/claim time cards, unknown quest fallback, useful empty state, resume refresh, and lazy list. Deduplicates by date + quest ID and reads existing `rune_quest_state` without adding persistence, rewards, dependencies, or changes to other systems.
- **2026-12-24** — Step 8 Companion Bond System implemented: pure Bond engine and catalog, `rune_bond_state` store, controller, Home Bond card with dismissible milestone banner, accepted-interaction callback on `RuneCharacterStage`, Home lifecycle refresh, and daily visit hook in `MainActivity.onResume()`. First visit baseline awards 0 Bond; later dates award +2; accepted interactions +1 up to 5/day; unique claims +2 with one-time historical synchronization. Kept separate from XP, levels, Achievements, Collection, Quick Ball, and character artwork; no dependencies added.
- **2026-12-24** — Step 9 Daily Companion Reminder implemented: opt-in off-by-default local reminder at a default 08:00 local time in new `rune_reminder_settings`; pure `ReminderSchedule` with timezone/DST tests; inexact one-shot `AlarmManager` scheduling; separate `rune_daily_reminder` notification channel; boot/time/timezone/package reschedule receivers; Settings section with native time picker, permission request/warnings, and failure handling. No new dependencies, exact-alarm permissions, artwork, or changes to existing gameplay, Quick Ball, Home, or navigation systems.
- **2026-12-24** — Step 10 Local Backup & Restore implemented: offline versioned JSON v1 backup for all six stores via SAF, strict pure-Kotlin JSON/codec/validator, 2 MiB limit, validated summary and explicit confirmation, durable recovery journal with atomic temp/sync/rename, six-store commit apply/verify/rollback, `RuneApplication` startup recovery with blocked-use fallback, controller reload and reminder reconciliation after restore, Settings Local Backup section, explicit platform backup/device-transfer exclusions, and backup unit test suites. Six-store schemas, gameplay rules, Quick Ball apply behavior, permissions, notification channels, navigation, artwork, and dependencies unchanged.
- **2026-12-24** — Complete Quick Ball upgrade implemented: edge-docking orb with persisted existing fraction format, animated RUNE character transformation and rotating 10-action radial icon wheel in plain Views/Canvas, expanded-menu dragging and edge-swipe minimize, global actions through a minimal optional Accessibility service, volume permission, MediaStore screenshot flow, Settings Accessibility status/open-settings UI, pure docking/wheel/gesture/action tests, and documentation. Old two-button menu removed; no dependencies, backup format changes, artwork changes, or unrelated system changes. Required Gradle build/test command passed with 218 JVM tests; instrumentation compiled only.
- **2026-12-24** — Quick Ball refinements implemented: replaced the radial wheel with a dock-edge-mirrored semicircle menu (right-docked opens left, left-docked opens right) with ten actions across the 180° arc and reduced RUNE character; Volume Up/Down keep the menu open; inward action-area swipes minimize and re-dock the orb on the matching edge with vertical position preserved without triggering actions; semicircle/mirroring/gesture/volume tests and docs updated. No dependencies, artwork, backup format, or unrelated system changes. Required Gradle build/test command passed with 224 JVM tests (20 suites, 0 failed/skipped); debug APK 16,320,264 bytes; instrumentation compiled only; reference hashes unchanged.
- **2026-12-24** — Quick Ball refinement regressions fixed: restored continuous wheel rotation so icons move smoothly along the semicircle arc during drag with eased 36° snap animation; widened angular spacing and icon/character sizing (36° spacing, 5 visible icons, 108dp arc radius, 20dp icon radius, 96dp character) to remove crowding; fixed action-area swipe-to-minimize by using raw coordinates, a stable 1.5×/12dp gesture lock, 48dp inward release threshold, and no mid-swipe window movement, preserving vertical position and action-tap protection; updated geometry/gesture tests and docs. No dependencies, permissions, artwork, storage changes, or unrelated system changes. Required Gradle build/test command passed with 225 JVM tests (20 suites, 0 failed/skipped); debug APK 16,320,264 bytes; instrumentation compiled only; reference hashes unchanged.
- **2026-12-24** — Quick Ball expanded overlay background and minimize gesture corrected: removed the filled semicircular glass panel, explicitly cleared the wheel view and translucent window background so only RUNE, the arc stroke, icons, and glow draw; traced and fixed the action-area swipe path with peak inward-travel tracking across move/up events and touch-up resolution for quick swipes; preserved rotation animation, layout, volume menu persistence, and all ten actions. Added tracker/up-mode/end-to-end docking regression tests and updated docs. Required Gradle build/test command passed with 229 JVM tests (20 suites, 0 failed/skipped); debug APK 16,320,264 bytes; instrumentation compiled only; reference hashes unchanged.
- **2026-12-25** - Quick Ball minimize changed to a double tap on the closed orb after swipe minimize failed to trigger: added `QuickBallOrbTapRules` (double-tap timeout and slop, delayed single tap so the second tap cancels it) and kept edge-tab minimize/restore (tap or edge-away swipe via `QuickBallEdgeSwipeRecognizer`); dragging still moves/docks and protects taps, and the opened wheel keeps rotation/menu-drag/close behavior. Removed obsolete swipe-threshold minimize tests and added double-tap timing/slop plus edge-tab placement/restore regression tests. Required Gradle build/test command passed with 229 JVM tests (20 suites, 0 failed/skipped); debug APK 17,560,948 bytes; instrumentation compiled only; reference hashes unchanged. Physical Xiaomi 11T probe remained blocked from full gesture execution by MIUI input-injection restrictions; no physical double-tap verification claimed.
- **2026-12-25** — First production idle animation implemented: inspected all six supplied 512 × 512 RGBA frames in `assets/rune/animations/rune_idle/` (transparent, consistently aligned, unchanged), added cached six-frame loading and `RuneIdleAnimationState`, wired Home to prefer the animation over the body/preview fallback, and added `RuneIdleMotion.idleFrameIndex` (180 ms per frame, loops 6 → 1) on the existing visible/resumed idle clock. `RuneBodyLayer` draws full-canvas frames with uniform aspect fit inside the existing body slot and keeps the temporary preview fallback. Added frame-path, timing, sequencing, and looping tests; no new dependencies, expressions, effects, outfits, or unrelated features. Required Gradle build/test command passed with **231 JVM tests (20 suites, 0 failed/skipped)**; debug APK 17,560,948 bytes; instrumentation APK compiled only (1,123,190 bytes); reference image hashes unchanged. Automated verification only; physical-device animation testing not performed.
- **2026-12-25** — Idle animation smoothness and expanded Quick Ball animation upgrade: evaluated the six-frame cycle (frames already contain ~20 px of vertical motion; 83 ms/frame would create a ~2 Hz bounce) and kept the original **180 ms/frame (5.6 FPS, 1.08 s cycle)** paired with the existing **3.6 s sinusoidal ease-in-out float (10 design-unit amplitude)** (120 ms/frame was tried briefly and reverted as too fast). Shared `RuneIdleMotion.shouldAnimate` and `QuickBallIdleAnimation` gate Home and Quick Ball animation to visible/resumed/present and expanded/interactive/visible/attached states; hidden Quick Ball windows freeze elapsed time without jumping. Quick Ball reuses the same frames, timing, and float, caches sampled bitmaps once per service, recycles them on release, keeps the minimized orb static, and stops its frame loop on collapse/hide/detach. Home and Quick Ball each keep cached frames and allocate no bitmaps per frame. Added/updated timing, looping, fallback-count, visibility/lifecycle gate, eased-bob continuity, and Quick Ball state-transition tests. Required Gradle build/test command passed with **239 JVM tests (21 suites, 0 failed/skipped)**; debug APK 17,560,948 bytes; instrumentation APK compiled only (1,123,190 bytes); supplied frame and reference image hashes unchanged. Automated verification only; no physical-device animation testing performed.
- **2026-12-27** — Stage 14.8 production idle asset integration: eyes and chest glyph glow now follow the body's shared ±10 design-unit / 3600 ms vertical bob via `RuneAnchor.toStagePoint(verticalOffset)`; hover core and rings remain fixed at hover base. All 12 approved master PNGs copied byte-for-byte to their runtime paths under `app/src/main/assets/rune/` (no artwork edits, no WebP conversion); runtime README, design notes, and asset spec updated. Existing loader/validators/RuneAnchors cover the production set without code changes; `PRODUCTION_LAYERED` activates automatically with a valid body; draft/preview fallback and Quick Ball assets/behavior preserved. Added bob-alignment tests at minimum, midpoint, and maximum offsets; no new dependencies or unrelated changes. `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest --console=plain` → BUILD SUCCESSFUL with **460 JVM tests across 43 suites passed (0 failed/errors/skipped)**; all 12 runtime hashes verified against their masters and packaged in the debug APK. Automated verification only; on-device visual checks pending.
