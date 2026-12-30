# RUNE

RUNE is a native Android companion app built with Kotlin and Jetpack Compose. It uses the dark purple-and-cyan **Mystic Cyber** visual identity and works entirely offline with local device storage.

Visual direction, reference images, and artwork status are documented in [`docs/design/RUNE_Design_Notes.md`](docs/design/RUNE_Design_Notes.md).

## Current features

### Five-screen app shell

- **Home** — Shows the RUNE character stage with tap interaction and an entry point to **Customize RUNE**. In production-layered mode, Home renders the transparent production body (`rune/character/rune_body_idle.png`) with measured anchors, violet and cyan hover rings, pulsing chest glyph glow, animated hover core strip, and expression eye overlays with blinking. If the production body is unavailable or fails dimension checks, Home falls back to the six-frame idle animation (`rune/animations/rune_idle/idle_01.png` through `idle_06.png`) at 180 ms per frame, then to the temporary `RUNE.png` preview; if none is available, it displays the foundation title screen.
- **Quests** — Functional daily quest board with progress, rewards, and explicit **Claim Reward** buttons.
- **Collection** — Read-only **Companion Echo Archive** showing claimed quest rewards grouped by date, with total Echo and active-day counts.
- **Progression** — Shows current level, total XP, progress toward the next level, pending level-up banners, and a **View Achievements** button that opens the Achievements screen.
- **Settings** — Controls the opt-in **Daily Reminder**, Quick Ball (including overlay/notification permissions, optional Quick Ball Accessibility status, and **Quick Ball Items**), and **Local Backup** export/import.

### Daily Companion Reminder

- Daily Reminder is **off by default** and must be explicitly enabled in Settings. The default time is **08:00** local device time and can be changed with the native Android time picker.
- When enabled, RUNE schedules one inexact, Doze-friendly local notification each day using `AlarmManager` (`setAndAllowWhileIdle`). No exact-alarm permissions or new dependencies are used.
- The notification uses a separate **Daily Reminder** channel from Quick Ball and shows **RUNE is waiting** / **Your daily check-in and Bond are ready.** Tapping it opens RUNE.
- After delivery, the next daily reminder is scheduled automatically. The reminder is also rescheduled after device boot, time changes, timezone changes, and app updates.
- Enabling on Android 13+ requests notification permission if needed. If permission is denied, the reminder stays off with an explanation; if revoked later, Settings warns that notifications are off and links to notification settings.
- Scheduling and save failures keep the previous saved state and show an inline error. Settings are stored locally in `rune_reminder_settings`, written with `commit()`.
- The reminder does not change quest, progression, achievement, collection, Bond, Quick Ball, or character behavior.

### Local Backup & Restore

- Settings provides offline **Export Backup** and **Import Backup** using Android's Storage Access Framework. No network, cloud service, or new dependency is used.
- A backup is a UTF-8 JSON file (`rune-backup-YYYY-MM-DD.json`) with `"format": "rune-backup"`, `"version": 1`, and seven sections covering quest progress/claims, progression XP/claim markers/pending level-up, achievements, Bond, Daily Reminder, the saved Quick Ball position, and `customization` (equipped outfit, head accessory, and effect). Derived data (Collection, levels, achievement progress, Bond level) is rebuilt from that state.
- Export builds the complete deterministic JSON before writing and never changes app data on cancellation or write failure. Import enforces a strict 2 MiB limit and validates UTF-8, JSON structure, required fields, types, dates, IDs, numeric ranges, claim uniqueness, cross-store rules, duplicate object keys, and versions before anything is restored.
- Import shows a validated summary (claims, XP/level, achievements, Bond, reminder, equipped cosmetics) and requires explicit confirmation. Cancellation never changes data; the validated payload is kept only in memory while confirmation is pending.
- A confirmed restore first durably writes the complete previous and target states to a private recovery journal (temp file, sync, atomic rename). Only then does it write all seven stores with synchronous `commit()`, verify all seven match the target, and delete the journal. Any failure rolls all seven stores back to the previous state and verifies the rollback; if rollback fails, the journal is retained and the app shows a recovery warning.
- `RuneApplication` runs startup recovery before any activity, receiver, or service reads persisted state. It finishes a verified target, keeps an intact previous state, or rolls a mixed state back to previous before removing the journal. If recovery cannot complete safely, normal app use is blocked until retry succeeds. Recovery only finishes or rolls back a previously confirmed restore; it never imports an external backup.
- Successful restore refreshes cached controllers and reconciles the Daily Reminder alarm. A restored Quick Ball position does not move an already-running overlay; it applies the next time Quick Ball starts.
- Android platform backup and device-to-device transfer are disabled for RUNE data; local JSON export/import is the only backup and restore path. All seven backed-up preference files, keys, encodings, and defaults are unchanged, and normal Quick Ball drag saving still uses `apply()`. Quick Ball Items selections are kept in the separate `quick_ball_items` preference file and are not part of version 1 backups; after a restore or fresh install, all ten actions are enabled until the user customizes them again.
- To ensure visual consistency, unavailable non-default cosmetic IDs are normalized to their slot defaults during backup import, restore, rollback/recovery, and customization state loading. Older backups or data from different environments may lose equipped cosmetic selections if the corresponding artwork is unavailable locally; this normalization protects the app state without modifying the original backup file.

### Floating Quick Ball

- A 56dp Mystic Cyber orb is displayed over other apps using an Android overlay window. Drag it to move, or tap it to expand.
- The collapsed orb snaps to the nearest left or right safe-area edge after a drag, stays vertically draggable along that edge, and saves its final edge and vertical position in the existing `quick_ball_position` format. Legacy between-edge positions load on the nearest edge without rewriting storage until the next drag or minimize. Double-tapping the closed orb collapses the orb window into a slim edge tab at the same vertical position (24dp touch window with a 14dp visual handle); single tap opens the wheel after the double-tap timeout, tapping the minimized tab opens the wheel immediately, dragging the tab moves it along the edge (saving the new position), and swiping it away from the edge restores the full orb.
- Tapping the orb transforms it smoothly into the animated RUNE character (96dp) near the center of a transparent dock-edge-mirrored semicircle menu (180dp × 276dp base). A right-docked menu opens left like `(`; a left-docked menu opens right like `)`. Only the RUNE character, semicircular arc, icons, and glow effects are drawn; the menu has no filled panel or rectangular window background. It prefers the production layered character assets, falling back to the six-frame idle sequence (`rune/animations/rune_idle/`) with shared timing and then to the temporary `RUNE.png` preview if unavailable; assets are decoded once at a size appropriate for the 96dp character and cached for the service lifetime. No Compose renderer is used in the overlay, the minimized orb stays static, and the character/wheel animation loop stops while collapsed, hidden, detached, or destroyed.
- All ten icon-only actions sit on a rotating wheel with 36° spacing: **Home**, **Back**, **Recent Apps**, **Power Menu**, **Lock Screen**, **Volume Up**, **Volume Down**, **Screenshot**, **Open RUNE**, and **Hide Quick Ball**. Five icons are visible at a time across the 90° semicircular arc, fading near the edges; the 108dp arc radius and 20dp icon radius leave clear gaps between tap targets. Dragging an icon or the arc moves the icons smoothly along the arc; releasing eases them to the nearest 36° slot without running an action. Tap an icon to run it. Volume Up/Down adjust media volume and keep the menu open for repeated use; all other actions close the menu as before.
- Drag the center RUNE character or empty open area to move the expanded menu inside the safe area; the menu stays where released when dragged. Dragging an action icon or the arc rotates the wheel, and action tiles never execute unless they receive a clean tap. Close the expanded menu with an action, outside touch, or a background tap; minimize belongs only to the closed orb. Double-tap minimize is decided by `QuickBallOrbTapRules` using the first tap's up time and position, the second tap's down time and position, `ViewConfiguration.getDoubleTapTimeout()`, and twice the scaled touch slop. The first clean tap schedules a delayed single tap; a valid second tap cancels it and collapses the orb into the edge tab, while movement beyond touch slop starts a drag and protects taps. `ACTION_CANCEL` or pointer loss resets the gesture safely. On the minimized tab, a tap or a swipe away from the edge (detected by `QuickBallEdgeSwipeRecognizer` using raw screen coordinates, active pointer ID, complete touch sequence, scaled touch slop, and `ACTION_UP` confirmation) restores the full orb.
- Tapping the character, the arc, or outside closes the wheel and returns the orb to its previous dock. On normal close, tapping outside lets the underlying app still receive the tap.
- Safe-area placement respects system bars, display cutouts, gesture areas, and an 8dp margin; expanded sizing scales down when needed and the window is recalculated on rotation.
- Permissions: **Display over other apps** (`SYSTEM_ALERT_WINDOW`), foreground service (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`), notifications on Android 13+ (`POST_NOTIFICATIONS`), and normal **Modify audio settings** (`MODIFY_AUDIO_SETTINGS`) for the volume actions. No storage permission is needed for screenshots because RUNE uses MediaStore on Android 11+.
- Optional **Accessibility** access (`QuickBallAccessibilityService`) is used only for Home, Back, Recent Apps, Power Menu, Lock Screen, and Screenshot. Its configuration requests no window-content retrieval, gesture capture, key filtering, event subscription, touch exploration, or data collection; `onAccessibilityEvent` and `onInterrupt` are no-ops. The service is never enabled automatically and must be turned on by the user in system Accessibility settings. Settings shows its status and opens system Accessibility settings. Android 13/14 may require allowing restricted settings from the app info menu before a sideloaded copy can be enabled; RUNE does not bypass this.
- Home, Back, Recent Apps, Power Menu, Lock Screen, and Screenshot remain visible in the wheel but appear dimmed and show an explanation when Accessibility is off. Lock Screen requires Android 9+ (API 28), and Screenshot requires Android 11+ (API 30) with `canTakeScreenshot`. The Power Menu action only opens the system power dialog; RUNE never directly powers off or reboots the device.
- Volume Up/Down and Open RUNE/Hide Quick Ball work without Accessibility. Screenshot temporarily hides the orb so it is not captured, saves PNGs to `Pictures/RUNE` through MediaStore, and reports secure-window, rate-limit, or storage failures.
- **Quick Ball Items** in Settings lets the user individually enable or disable any of the ten wheel actions. Every action is enabled by default, preserving the original smooth 36° rotating wheel. With a reduced selection, the wheel packs consecutive enabled actions into its five visible slots so no empty slot is ever shown; swiping cycles hidden enabled actions into view and hides another enabled action. With five or fewer items enabled, all are visible and rotation is disabled. Disabled actions are absent from both the wheel and its accessibility virtual node tree, and changes take effect immediately on an open wheel without restarting RUNE. If all actions are disabled, the wheel still opens with RUNE and the arc but shows no actions, and Settings explains how to reopen Quick Ball Items. Disabling **Hide Quick Ball** does not remove the **Hide Quick Ball** control in RUNE Settings.
- Quick Ball runs through a `specialUse` foreground service with a notification. Position is restored across restarts and screen rotations. It does not start automatically after reboot.

### Daily Quests

- Three local daily quests reset automatically at local midnight:
  - **Daily Check-in** — Open RUNE (10 XP)
  - **Visit the Quest Board** — Open the Quests screen (10 XP)
  - **Quick Ball Ready** — Have Quick Ball running when opening Quests (15 XP)
- Completing a quest does not automatically claim its reward; the player must press **Claim Reward**.
- Claimed rewards are recorded in a persistent claim ledger with date, quest ID, reward XP, and timestamp.
- Progress and claims survive app restarts and work offline.
- Claiming is protected against repeated claims for the same quest and date.

### XP and level progression

- Total XP comes from claimed daily quests, read from the quest claim ledger without changing or duplicating it.
- Each claim is processed once using a saved claim marker, preventing duplicate XP on repeated synchronization or app restarts.
- The next level requires `100 × current level` additional XP.
- Progression displays total XP, current level, current-level progress, and the remaining XP needed for the next level.
- Level-up events are saved until dismissed and survive app restarts.
- Progression data is stored locally in `rune_progression_state`; failed saves do not publish unsaved XP or claim markers and can retry safely.

### Achievements

- Five persistent milestones are tracked from existing quest claims and progression level:
  - **First Steps** — claim 1 quest reward
  - **Dedicated** — claim Daily Check-in on 7 different days
  - **Rising Star** — reach Level 5
  - **Quest Master** — claim 25 quest rewards
  - **Consistent** — claim quest rewards on 30 different days
- Achievements are a secondary screen opened from Progression; the five primary navigation destinations are unchanged.
- Unlocked achievement IDs are stored permanently in `rune_achievement_state`. An unlocked achievement stays unlocked and cannot be awarded twice.
- New unlocks are only published after a successful save; a failed save keeps the previous state and retries on a later refresh. Storage is not written when nothing new unlocks.
- Achievements do not grant XP or other rewards.

### Companion Echo Archive

- **Collection** is a read-only chronological archive built from existing quest claim records.
- Summary cards show the total number of recorded Echoes and how many days have at least one Echo.
- Claims are grouped by local date, newest first, with each Echo showing the quest title, XP earned, and claim time.
- Duplicate claims with the same date and quest ID are counted once; unknown or future quest IDs remain visible with an **Unknown Quest** fallback title.
- The archive refreshes when Collection opens or resumes and uses a lazy list for long histories.
- Collection adds no new persistence, storage keys, rewards, currencies, or gameplay mechanics, and never writes, deletes, or modifies quest records.

### Character rendering

- Home includes a layered Compose character stage under `ui/character/` with an asset cache, idle clock, and layers for cosmetic effects, hover rings, body, expression eyes (plus blink), pulsing chest glyph glow, and animated hover core strip.
- Production layered assets under `app/src/main/assets/rune/` are integrated and registered to measured anchors in `RuneAnchors` (`RuneStageSpec.kt`):
  - `character/rune_body_idle.png` (1024 × 1536) — primary transparent production body.
  - `expressions/rune_eyes_*.png` (320 × 160) — Neutral, Happy, Curious, Thinking, Sleepy, Surprised, and Blink overlays.
  - `effects/rune_ring_violet.png` and `effects/rune_ring_cyan.png` (768 × 256) — hover rings rendered behind the body.
  - `effects/rune_glyph_glow.png` (256 × 256) — pulsing chest glyph glow (2.4 s period, 0.65–1.0 alpha).
  - `animations/rune_hover_core_strip.png` (1152 × 256, six 192 × 256 frames) — animated hover core strip below the body.
- Source precedence in `RuneCharacterAssetResolver` is: `PRODUCTION_LAYERED` (when `rune_body_idle.png` matches the approved 1024 × 1536 master dimensions) → `DRAFT_FALLBACK` (the six 512 × 512 `rune/animations/rune_idle/` frames at 180 ms/frame) → `PREVIEW_FALLBACK` (temporary `rune/preview/rune_reference_preview.png`) → `NONE` (foundation title screen).
- The draft fallback idle animation loads `idle_01.png` through `idle_06.png` in order, decodes each once into the process-wide asset cache, and loops at 180 ms per frame (5.6 FPS, 1.08 s per cycle) on the existing idle clock. The supplied frames already contain vertical motion, so 83 ms/frame was rejected and 120 ms/frame was reverted after reading as too fast. Motion combines with a 3.6-second sinusoidal ease-in-out float (10 design-unit amplitude) drawn full-canvas inside the 512 × 768 design body slot using uniform aspect-fit scaling; no cropping or repeated per-frame decoding is performed.
- Animation runs only while the stage is present, visible, and the lifecycle is RESUMED; pausing freezes the clock without jumping on resume. Quick Ball's expanded view uses the same shared timing and sinusoidal float only while expanded, interactive, attached, and window-visible; elapsed idle time freezes when hidden so resume does not jump.
- The temporary preview is controlled by `RuneTemporaryPreview` in `ui/character/`. It is a flattened image with an opaque backdrop kept only as a fallback; the original reference image in `docs/design/` remains untouched.

### Character interaction and behavior

- Tapping inside the character's body area triggers a temporary **Happy** reaction with a configurable 800 ms cooldown and 1.8-second reaction duration.
- Taps outside the body area or during cooldown are ignored. Reactions return to the normal expression automatically while idle bob, blink, hover effects, and glyph animation continue unchanged.
- Interaction timing uses the existing active idle clock, so reactions and cooldowns freeze when the stage is hidden or the app is paused. Interaction state is temporary and in-memory only.
- A shared, in-memory `RuneBehaviorController` (under `behavior/`) drives visible expression reactions in production-layered mode using strict priority ordering with per-type durations and cooldowns (no event queue): `ForegroundGreeting` (Curious), `LevelUp` (Surprised), `AchievementUnlocked` (Happy), `BondMilestone` (Happy), `QuestClaimed` (Happy), `CustomizationChanged` (Curious), and `SubtleIdleMoment` (Thinking, after 12 s of eligible idle time on Home).
- All six logical expressions (Neutral, Happy, Curious, Thinking, Sleepy, Surprised) plus Blink have integrated PNG assets registered to the measured `faceplate` anchor. If an expression asset is missing or invalid, rendering falls back to Neutral without placeholder art.
- The character stage exposes an accessible **Interact with RUNE** action.

### Companion Awareness

- Home shows at most one understated contextual caption above the Bond card, selected by pure `RuneAwarenessEngine` rules in strict priority order: **long absence** (2 or more calendar days since the previous recorded visit), **late night** (22:00–04:59 local time), **pending daily quests** (at least one unclaimed quest), then silence.
- When a cue appears, RUNE may briefly express a matching existing eye expression through the lowest-priority `AwarenessMoment` behavior event (priority `-1`): **Happy** for long absence, **Sleepy** for late night, **Curious** for pending quests. It lasts 1.6 seconds with an 8-second cooldown and never interrupts an active higher-priority reaction (greeting, level-up, achievement, Bond milestone, quest claim, customization, or idle moment).
- Awareness is calculated once on Home `ON_RESUME` from local date/hour, the previously recorded Bond visit date (captured before the daily visit is recorded), and already-loaded quest state. Repeated resumes with the same cue and local date reuse one deduplicated event identity, avoiding message or expression spam. No timer, background service, new artwork, or storage change is involved.

### Companion Bond

- **Bond** is a persistent relationship level kept separate from XP, player levels, Achievements, and Collection. It adds no currency or items; while two customization catalog entries reference Bond levels, no non-default cosmetic artwork is installed yet.
- Bond gains from existing activities:
  - **Accepted character interactions** — +1 Bond, up to 5 per local calendar day.
  - **Claimed daily quest rewards** — +2 Bond per unique claim, keyed by date + quest ID.
  - **Returning on a later day** — +2 Bond when RUNE is opened or resumed on a strictly later local calendar date. The first recorded visit establishes the baseline date and awards 0 Bond.
- Five cumulative levels: **First Signal** (0), **Echo** (25), **Resonance** (75), **Harmony** (150), and **Mystic Bond** (250).
- Crossing a threshold records a one-time milestone banner on Home until dismissed; milestones grant no XP or other rewards.
- Existing unique quest claims are synchronized once, including claims made before this update. Duplicate claim records are counted once.
- Bond state is stored locally in `rune_bond_state` with save-before-publish behavior; failed saves keep the last saved state and can retry. No other feature's storage format is changed.
- Home shows a compact Bond card with level, total Bond, and progress; accepted interactions update it immediately. The card overlays the lower Home area without changing the character stage, rendering layers, or interaction cooldown rules.

### Customization

- **Customize RUNE** is a secondary screen opened from Home with live character preview, **Outfits**, **Head**, and **Effects** tabs, and explicit **Equip** / **Unequip** controls.
- Selections are persisted locally in `rune_customization_state` (save-before-publish) and included in local backups and restores.
- The catalog defines nine entries (three defaults plus six unlockable items tied to Bond level, player level, or achievements), **but only the three default/no-item choices are currently exposed**. Non-default items are hidden until their approved runtime artwork exists under `app/src/main/assets/rune/`.

## Architecture and persistence

- Single `:app` Android module using Kotlin, Jetpack Compose, and Material 3.
- Pure Kotlin rule engines handle quest rules, claim-ledger encoding, progression math, achievements, collection archive grouping, Bond progression, customization unlock/equip rules, behavior priority/timing/foreground gating, reminder scheduling, backup JSON parsing/encoding/validation, and character interaction/geometry logic. Small controller objects expose state through `StateFlow`.
- The Quick Ball overlay uses classic Android Views/Canvas because it is displayed through `WindowManager`.
- No backend, accounts, cloud sync, or network requirement. All state is stored locally with `SharedPreferences`:

| Preferences file | Purpose |
|---|---|
| `quick_ball_position` | Quick Ball orb position |
| `quick_ball_items` | Enabled Quick Ball wheel actions (defaults to all ten when absent) |
| `rune_quest_state` | Daily quest progress and claim ledger |
| `rune_progression_state` | Total XP, processed claim markers, and pending level-up |
| `rune_achievement_state` | Permanently unlocked achievement IDs |
| `rune_bond_state` | Bond points, processed claim keys, visit/interaction dates, daily interaction count, and pending milestone |
| `rune_customization_state` | Equipped customization selections (outfit, head accessory, and effect) |
| `rune_reminder_settings` | Daily Reminder enabled flag and local reminder time |

- `filesDir/restore_journal.json` is a private, temporary restore recovery journal. It is written only during a confirmed restore and deleted after verification (or after recovery finishes); it is never included in backups.
- Android cloud backup and device-to-device transfer are explicitly disabled (`allowBackup="false"` and exclusion rules in `backup_rules.xml` / `data_extraction_rules.xml`).

## Requirements

- Windows, macOS, or Linux with Android Studio 2026.2.2 (or newer)
- JDK 21 (Temurin 21 recommended) selected as the Gradle JDK
- Android SDK Platform 37 and Build-Tools 37.0.0
- Android device or emulator running API 26 or newer

## Build and test

Build the debug APK:

```powershell
.\gradlew.bat :app:assembleDebug
```

The debug APK is written to `app\build\outputs\apk\debug\app-debug.apk`.

Run JVM unit tests:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Build the Android instrumentation test APK:

```powershell
.\gradlew.bat :app:assembleDebugAndroidTest
```

Run all three checks together:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
```

On macOS or Linux, use `./gradlew` instead of `.\gradlew.bat`.

### Current verification

- Latest confirmed automated build/test run (prior to this documentation-only update):
  - `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest --console=plain` → **BUILD SUCCESSFUL**.
  - JVM unit tests: **52 suites / 533 tests passed, 0 failed, 0 errors, 0 skipped**, covering quests, progression, achievements, collection, Bond, customization, reminder scheduling, backup/restore/recovery, behavior engine/controller/foreground gate/idle moment/companion awareness, Quick Ball geometry/actions/item selection/character loader/wheel accessibility helpers, navigation, and character stage assets/layout/motion/expressions/cosmetics/interaction.
  - Android instrumentation tests: **compiled only** (`:app:assembleDebugAndroidTest`). `app/src/androidTest/` contains the `ExampleInstrumentedTest.kt` scaffold and four Stage 15.8 test classes (`RuneAppShellComposeTest`, `RuneCharacterStageComposeTest`, `RuneCustomizationScreenComposeTest`, and `QuickBallWheelViewAccessibilityViewTest`); **no instrumentation tests were executed on a device or emulator**.
- No builds or tests were run for this documentation-only sync.
- Physical-device verification has **not** been performed for the recent Quick Ball wheel virtual accessibility tree (`AccessibilityNodeProvider`), behavior/idle-moment reactions, backdrop caching/refresh cleanup, or animation smoothness. In an earlier Xiaomi 11T (Android 14) inspection, the overlay service and expanded wheel window geometry were observed, but MIUI rejected shell/UiAutomation input injection and the probe could not dispatch through the optional Accessibility service; no on-device swipe or TalkBack verification is claimed.

## Project layout

- `app/src/main/java/com/rune/companion/`
  - `quests/` — daily quest models, catalog, rules, claim codec, store, and controller
  - `progression/` — level rules, XP synchronization, persistence, and controller
  - `achievements/` — achievement catalog, rules, persistence, and controller
  - `collection/` — read-only Echo Archive models, grouping engine, and controller
  - `bond/` — Bond catalog, pure progression engine, persistence store, and controller
  - `customization/` — cosmetic catalog, unlock/equip engine, persistence store, and controller
  - `behavior/` — foreground gate, behavior priority/timing engine, and shared controller
  - `reminder/` — daily reminder schedule engine, settings store, scheduler, notification, receivers, and controller
  - `backup/` — pure JSON parser/writer, backup codec/validator, restore coordinator/journal, and SAF backup controller
  - `quickball/` — floating orb service, expanded semicircle menu view (with virtual `AccessibilityNodeProvider`), docking/wheel geometry, action rules, optional accessibility service, system actions, screenshot saver, character loader, and position store
  - `RuneApplication.kt` — startup restore-journal recovery before app components use persisted state
  - `ui/` — app shell, navigation, theme, shared components, screens, and character stage
- `app/src/main/res/` — strings, colors, themes, and notification/launcher resources
- `app/src/main/assets/rune/` — runtime artwork folders: `character/` (`rune_body_idle.png`), `expressions/` (six expression PNGs plus blink), `effects/` (violet/cyan hover rings and glyph glow), `animations/` (`rune_hover_core_strip.png` and six `rune_idle/` fallback frames), and `preview/` (temporary `rune_reference_preview.png` fallback)
- `app/src/test/` — JVM unit tests (52 test files) covering quests, progression, achievements, collection, Bond, customization, behavior/awareness, reminder scheduling, backup/restore/recovery, Quick Ball geometry/actions/item selection/accessibility helpers/character loader, navigation, and character rendering/motion/interaction logic
- `app/src/androidTest/` — `ExampleInstrumentedTest.kt` scaffold plus four Stage 15.8 test classes (UI shell/navigation, character stage, customization defaults, and Quick Ball wheel virtual accessibility tree). These tests are **compiled only** and have not yet been executed on a device or emulator.
- `docs/design/` — reference images, design notes, and character asset specification
- `gradle/` — Gradle wrapper configuration and version catalog

## Current limitations

- Customization currently exposes only the three default/no-item options (`Default Outfit`, `No Head Accessory`, `No Effect`); the six unlockable catalog items remain hidden because approved cosmetic artwork is not yet installed. Collection is a read-only archive of claimed quest rewards, not an illustrated item gallery.
- Bond does not track interaction history beyond the daily cap and last interaction date; it also does not award a new daily return until the app is next opened or resumed on a later date.
- Daily Reminder uses inexact alarms, so delivery can be delayed by Doze or OEM battery management (especially Xiaomi/HyperOS). It sends one generic reminder per day, does not skip reminders when the app was already opened, and can be stopped by force-stopping the app until it is opened again.
- Production layered character assets (body, six expression PNGs plus blink, violet/cyan hover rings, chest glyph glow, hover core strip, and measured anchors) are integrated. Reserved assets—including outfits, head accessories, cosmetic effects, motes/particles, and extra poses—are not started yet. The flattened `RUNE.png` preview remains as a last-resort fallback with an opaque backdrop.
- There is no cloud backup or cross-device sync. Platform auto-backup and device-to-device transfer are disabled; backups are user-managed local JSON files only.
- Backup format is version 1 only; unsupported or future versions are rejected rather than migrated. Backups exclude Android permissions, notification channels/preferences, scheduled alarms, active notifications, running Quick Ball/service state, Quick Ball Items selections, UI state, and app code/assets. A backup larger than 2 MiB cannot be imported or exported.
- If a recovery journal is corrupted or cannot be read, the app keeps it and blocks normal use instead of risking partial data; there is no automatic repair or reset path.
- On Xiaomi/HyperOS, Quick Ball may require user-configured background or autostart permissions to remain running; RUNE does not bypass system security restrictions.
- Quick Ball’s expanded character prefers the production layered assets; if unavailable it falls back to the six-frame idle animation and then the temporary flattened `RUNE.png` preview. The preview has an opaque backdrop and is not production transparent artwork.
- Quick Ball global actions require the user to enable RUNE’s optional Accessibility service; they are unavailable while it is off. On Android 13/14 sideloaded installs, system Restricted Settings may block enabling the service until allowed from app info. Screenshot also requires Android 11+ and can fail on secure windows or when the system rate limit is hit.
- Quick Ball edge docking, semicircle rendering, and expanded-overlay window state were previously inspected on a physical Xiaomi 11T (Android 14), but closed-orb double-tap minimize could not be executed on-device because MIUI rejected shell/UiAutomation input injection and the optional Accessibility service was unavailable to the probe. Gesture behavior is covered by **pure JVM unit tests only** — not by instrumentation tests and not physically verified. TalkBack traversal of the expanded Quick Ball wheel virtual accessibility tree and Home/Quick Ball animation smoothness/performance have also not been physically verified on-device.
- Quick Ball Items live updates to an already-open wheel, filtered-wheel rotation balance, and TalkBack traversal of the filtered virtual node tree have not yet been physically verified on a device.
- Companion Awareness recalculates only on Home `ON_RESUME`, so the caption and expression do not update live while Home stays open (for example at midnight or after claiming the last quest without leaving Home). Its caption, TalkBack reading, and expression presentation have not yet been physically verified on a device.
- Reported test counts apply strictly to JVM unit tests under `app/src/test/`. Android instrumentation tests under `app/src/androidTest/` include the `ExampleInstrumentedTest.kt` scaffold and four Stage 15.8 Compose UI/accessibility tests; these are **compiled only** and have not been executed on a device or emulator.
