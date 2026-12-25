# RUNE

RUNE is a native Android companion app built with Kotlin and Jetpack Compose. It uses the dark purple-and-cyan **Mystic Cyber** visual identity and works entirely offline with local device storage.

Visual direction, reference images, and artwork status are documented in [`docs/design/RUNE_Design_Notes.md`](docs/design/RUNE_Design_Notes.md).

## Current features

### Five-screen app shell

- **Home** - Shows the RUNE character stage with tap interaction. The six-frame production idle animation (`rune/animations/rune_idle/idle_01.png` through `idle_06.png`) plays at 180 ms per frame with a smooth sinusoidal floating bob when available; otherwise Home uses a production body asset or the temporary `RUNE.png` preview. If none is available, it displays the foundation title screen.
- **Quests** — Functional daily quest board with progress, rewards, and explicit **Claim Reward** buttons.
- **Collection** — Read-only **Companion Echo Archive** showing claimed quest rewards grouped by date, with total Echo and active-day counts.
- **Progression** — Shows current level, total XP, progress toward the next level, pending level-up banners, and a **View Achievements** button that opens the Achievements screen.
- **Settings** — Controls the opt-in **Daily Reminder**, Quick Ball (including overlay/notification permissions and optional Quick Ball Accessibility status), and **Local Backup** export/import.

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
- A backup is a UTF-8 JSON file (`rune-backup-YYYY-MM-DD.json`) with `"format": "rune-backup"`, `"version": 1`, and six sections covering quest progress/claims, progression XP/claim markers/pending level-up, achievements, Bond, Daily Reminder, and the saved Quick Ball position. Derived data (Collection, levels, achievement progress, Bond level) is rebuilt from that state.
- Export builds the complete deterministic JSON before writing and never changes app data on cancellation or write failure. Import enforces a strict 2 MiB limit and validates UTF-8, JSON structure, required fields, types, dates, IDs, numeric ranges, claim uniqueness, cross-store rules, duplicate object keys, and versions before anything is restored.
- Import shows a validated summary (claims, XP/level, achievements, Bond, reminder) and requires explicit confirmation. Cancellation never changes data; the validated payload is kept only in memory while confirmation is pending.
- A confirmed restore first durably writes the complete previous and target states to a private recovery journal (temp file, sync, atomic rename). Only then does it write all six stores with synchronous `commit()`, verify all six match the target, and delete the journal. Any failure rolls all six stores back to the previous state and verifies the rollback; if rollback fails, the journal is retained and the app shows a recovery warning.
- `RuneApplication` runs startup recovery before any activity, receiver, or service reads persisted state. It finishes a verified target, keeps an intact previous state, or rolls a mixed state back to previous before removing the journal. If recovery cannot complete safely, normal app use is blocked until retry succeeds. Recovery only finishes or rolls back a previously confirmed restore; it never imports an external backup.
- Successful restore refreshes cached controllers and reconciles the Daily Reminder alarm. A restored Quick Ball position does not move an already-running overlay; it applies the next time Quick Ball starts.
- Android platform backup and device-to-device transfer are disabled for RUNE data; local JSON export/import is the only backup and restore path. All six preference files, keys, encodings, and defaults are unchanged, and normal Quick Ball drag saving still uses `apply()`.

### Floating Quick Ball

- A 56dp Mystic Cyber orb is displayed over other apps using an Android overlay window. Drag it to move, or tap it to expand.
- The collapsed orb snaps to the nearest left or right safe-area edge after a drag, stays vertically draggable along that edge, and saves its final edge and vertical position in the existing `quick_ball_position` format. Legacy between-edge positions load on the nearest edge without rewriting storage until the next drag or minimize. Double-tapping the closed orb collapses the orb window into a slim edge tab at the same vertical position (24dp touch window with a 14dp visual handle); single tap opens the wheel after the double-tap timeout, and tapping the tab or swiping it away from the edge restores the full orb.
- Tapping the orb transforms it smoothly into the animated RUNE character (96dp) near the center of a transparent dock-edge-mirrored semicircle menu (180dp × 276dp base). A right-docked menu opens left like `(`; a left-docked menu opens right like `)`. Only the RUNE character, semicircular arc, icons, and glow effects are drawn; the menu has no filled panel or rectangular window background. It reuses the same six-frame idle sequence and shared timing as Home, with frames decoded once at a size appropriate for the 96dp character and cached for the service lifetime; the production body asset or temporary `RUNE.png` preview remains the fallback if the frames are unavailable. No Compose renderer is used in the overlay, the minimized orb stays static, and the character/wheel animation loop stops while collapsed, hidden, detached, or destroyed.
- All ten icon-only actions sit on a rotating wheel with 36° spacing: **Home**, **Back**, **Recent Apps**, **Power Menu**, **Lock Screen**, **Volume Up**, **Volume Down**, **Screenshot**, **Open RUNE**, and **Hide Quick Ball**. Five icons are visible at a time across the 90° semicircular arc, fading near the edges; the 108dp arc radius and 20dp icon radius leave clear gaps between tap targets. Dragging an icon or the arc moves the icons smoothly along the arc; releasing eases them to the nearest 36° slot without running an action. Tap an icon to run it. Volume Up/Down adjust media volume and keep the menu open for repeated use; all other actions close the menu as before.
- Drag the center RUNE character or empty open area to move the expanded menu inside the safe area; the menu stays where released when dragged. Dragging an action icon or the arc rotates the wheel, and action tiles never execute unless they receive a clean tap. Close the expanded menu with an action, outside touch, or a background tap; minimize belongs only to the closed orb. Double-tap minimize is decided by `QuickBallOrbTapRules` using the first tap's up time and position, the second tap's down time and position, `ViewConfiguration.getDoubleTapTimeout()`, and twice the scaled touch slop. The first clean tap schedules a delayed single tap; a valid second tap cancels it and collapses the orb into the edge tab, while movement beyond touch slop starts a drag and protects taps. `ACTION_CANCEL` or pointer loss resets the gesture safely. On the minimized tab, a tap or a swipe away from the edge (detected by `QuickBallEdgeSwipeRecognizer` using raw screen coordinates, active pointer ID, complete touch sequence, scaled touch slop, and `ACTION_UP` confirmation) restores the full orb.
- Tapping the character, the arc, or outside closes the wheel and returns the orb to its previous dock. On normal close, tapping outside lets the underlying app still receive the tap.
- Safe-area placement respects system bars, display cutouts, gesture areas, and an 8dp margin; expanded sizing scales down when needed and the window is recalculated on rotation.
- Permissions: **Display over other apps** (`SYSTEM_ALERT_WINDOW`), foreground service (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`), notifications on Android 13+ (`POST_NOTIFICATIONS`), and normal **Modify audio settings** (`MODIFY_AUDIO_SETTINGS`) for the volume actions. No storage permission is needed for screenshots because RUNE uses MediaStore on Android 11+.
- Optional **Accessibility** access (`QuickBallAccessibilityService`) is used only for Home, Back, Recent Apps, Power Menu, Lock Screen, and Screenshot. Its configuration requests no window-content retrieval, gesture capture, key filtering, event subscription, touch exploration, or data collection; `onAccessibilityEvent` and `onInterrupt` are no-ops. The service is never enabled automatically and must be turned on by the user in system Accessibility settings. Settings shows its status and opens system Accessibility settings. Android 13/14 may require allowing restricted settings from the app info menu before a sideloaded copy can be enabled; RUNE does not bypass this.
- Home, Back, Recent Apps, Power Menu, Lock Screen, and Screenshot remain visible in the wheel but appear dimmed and show an explanation when Accessibility is off. Lock Screen requires Android 9+ (API 28), and Screenshot requires Android 11+ (API 30) with `canTakeScreenshot`. The Power Menu action only opens the system power dialog; RUNE never directly powers off or reboots the device.
- Volume Up/Down and Open RUNE/Hide Quick Ball work without Accessibility. Screenshot temporarily hides the orb so it is not captured, saves PNGs to `Pictures/RUNE` through MediaStore, and reports secure-window, rate-limit, or storage failures.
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

### Character rendering foundation

- Home includes a layered Compose character stage under `ui/character/` with an asset cache, idle clock, and layers for hover rings, body, expressions, chest energy, and hover core.
- The first production idle animation loads the six supplied full-canvas 512 × 512 RGBA PNG frames from `app/src/main/assets/rune/animations/rune_idle/` in order, decodes each once into the process-wide asset cache, and loops at 180 ms per frame (5.6 FPS, 1.08 s per cycle) on the existing idle clock. The supplied frames already contain vertical motion, so 83 ms/frame was rejected because it would turn the six-frame loop into a ~2 Hz bounce; 120 ms/frame was tried and reverted after it read as too fast, returning to the original 180 ms pacing. Frames are combined with a 3.6-second sinusoidal ease-in-out float (10 design-unit amplitude), drawn full-canvas inside the existing 512 × 768 body slot using uniform aspect-fit scaling, preserving stage dimensions, positioning, proportions, and the existing interaction behavior; no cropping or repeated per-frame decoding is performed.
- Animation runs only while the stage is present, visible, and the lifecycle is RESUMED; pausing freezes the clock without jumping on resume. If any idle frame fails to load, Home falls back to the production body asset, then to the temporary `RUNE.png` preview; if that is unavailable too, Home shows the foundation title screen. Quick Ball's expanded view uses the same shared frame timing and sinusoidal float, only while expanded, interactive, attached, and window-visible; elapsed idle time freezes when hidden so resume does not jump.
- The temporary preview is controlled by `RuneTemporaryPreview` in `ui/character/`. It is displayed in the existing full 2:3 character body area without cropping or distortion, and the original reference image in `docs/design/` remains untouched.
- The preview is a flattened image with an opaque backdrop, not production artwork. Remove `RuneTemporaryPreview.kt`, the preview asset under `app/src/main/assets/rune/preview/`, and its Home fallback once transparent production character art is available.

### Character interaction foundation

- Tapping inside the character's body area triggers a temporary **Happy** reaction with a configurable 800 ms cooldown and 1.8-second reaction duration.
- Taps outside the body area or during cooldown are ignored. Reactions return to the normal expression automatically while idle bob, blink, hover effects, and glyph animation continue unchanged.
- Interaction timing uses the existing active idle clock, so reactions and cooldowns freeze when the stage is hidden or the app is paused.
- Interaction state is temporary and in-memory only; it resets when leaving Home or restarting the app.
- Logical expression states are ready for Neutral, Happy, Curious, Thinking, Sleepy, and Surprised. Missing expression artwork falls back to Neutral without adding placeholder art.
- The character stage exposes an accessible **Interact with RUNE** action. Visible expression changes await approved character artwork and measured anchors.

### Companion Bond

- **Bond** is a persistent relationship level kept separate from XP, player levels, Achievements, and Collection. It adds no currency, items, outfits, or artwork.
- Bond gains from existing activities:
  - **Accepted character interactions** — +1 Bond, up to 5 per local calendar day.
  - **Claimed daily quest rewards** — +2 Bond per unique claim, keyed by date + quest ID.
  - **Returning on a later day** — +2 Bond when RUNE is opened or resumed on a strictly later local calendar date. The first recorded visit establishes the baseline date and awards 0 Bond.
- Five cumulative levels: **First Signal** (0), **Echo** (25), **Resonance** (75), **Harmony** (150), and **Mystic Bond** (250).
- Crossing a threshold records a one-time milestone banner on Home until dismissed; milestones grant no XP or other rewards.
- Existing unique quest claims are synchronized once, including claims made before this update. Duplicate claim records are counted once.
- Bond state is stored locally in `rune_bond_state` with save-before-publish behavior; failed saves keep the last saved state and can retry. No other feature's storage format is changed.
- Home shows a compact Bond card with level, total Bond, and progress; accepted interactions update it immediately. The card overlays the lower Home area without changing the character stage, preview asset, rendering layers, or interaction cooldown rules.

## Architecture and persistence

- Single `:app` Android module using Kotlin, Jetpack Compose, and Material 3.
- Pure Kotlin rule engines handle quest rules, claim-ledger encoding, progression math, achievements, collection archive grouping, Bond progression, reminder scheduling, backup JSON parsing/encoding/validation, and character interaction/geometry logic. Small controller objects expose state through `StateFlow`.
- The Quick Ball overlay uses classic Android Views/Canvas because it is displayed through `WindowManager`.
- No backend, accounts, cloud sync, or network requirement. All state is stored locally with `SharedPreferences`:

| Preferences file | Purpose |
|---|---|
| `quick_ball_position` | Quick Ball orb position |
| `rune_quest_state` | Daily quest progress and claim ledger |
| `rune_progression_state` | Total XP, processed claim markers, and pending level-up |
| `rune_achievement_state` | Permanently unlocked achievement IDs |
| `rune_bond_state` | Bond points, processed claim keys, visit/interaction dates, daily interaction count, and pending milestone |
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

### Current verification (2026-12-25)

- `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest --console=plain` → **BUILD SUCCESSFUL**.
- JVM unit tests: **239 passed, 0 failed, 0 skipped** across 21 suites, including idle-animation frame path, shared 180 ms sequencing, looping, fallback frame count, visibility/lifecycle gating, eased-bob continuity, stage-spec, interaction, and geometry tests, Quick Ball idle-animation gate transitions and shared frame timing, plus all existing backup, restore, reminder, Bond, collection, quest, progression, achievement, and character tests plus Quick Ball action, docking, closed-orb double-tap timing/slop rules, closed-orb edge-tab placement, semicircle geometry, left/right mirroring, rotation, dedicated edge-swipe recognition for tab restore (raw coordinates, active pointer ID, complete sequence, touch-slop threshold, pointer cancellation, tap protection, quick swipes, and gesture arbitration), volume menu persistence, and availability tests.
- Debug APK rebuilt at `app\build\outputs\apk\debug\app-debug.apk` (17,560,948 bytes).
- Instrumentation-test APK compiled only at `app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk` (1,123,190 bytes); instrumentation tests were **not executed**.
- Both reference image SHA-256 hashes were rechecked and are unchanged.
- Physical Xiaomi 11T (Android 14) inspection confirmed the overlay service and expanded wheel window geometry, but full gesture execution was not completed: MIUI rejected shell/UiAutomation input injection and the probe could not dispatch through the optional Accessibility service. No on-device swipe verification is claimed.

## Project layout

- `app/src/main/java/com/rune/companion/`
  - `quests/` — daily quest models, catalog, rules, claim codec, store, and controller
  - `progression/` — level rules, XP synchronization, persistence, and controller
  - `achievements/` — achievement catalog, rules, persistence, and controller
  - `collection/` — read-only Echo Archive models, grouping engine, and controller
  - `bond/` — Bond catalog, pure progression engine, persistence store, and controller
  - `reminder/` — daily reminder schedule engine, settings store, scheduler, notification, receivers, and controller
  - `backup/` — pure JSON parser/writer, backup codec/validator, restore coordinator/journal, and SAF backup controller
  - `quickball/` — floating orb service, expanded semicircle menu view, docking/wheel geometry, action rules, optional accessibility service, system actions, screenshot saver, character loader, and position store
  - `RuneApplication.kt` — startup restore-journal recovery before app components use persisted state
  - `ui/` — app shell, navigation, theme, shared components, screens, and character stage
- `app/src/main/res/` — strings, colors, themes, and notification/launcher resources
- `app/src/main/assets/rune/` — runtime artwork folders; `animations/rune_idle/` holds the six supplied production idle frames, while `preview/` holds the temporary `RUNE.png` fallback
- `app/src/test/` — JVM unit tests for quest, progression, achievement, collection archive, Bond progression, reminder scheduling, backup JSON/codec/validation and restore recovery, Quick Ball orb/docking/semicircle geometry, left/right mirroring, action availability and volume persistence, gesture detection, and character motion, interaction, and stage geometry logic
- `app/src/androidTest/` — Android instrumentation test scaffold
- `docs/design/` — reference images, design notes, and character asset specification
- `gradle/` — Gradle wrapper configuration and version catalog

## Current limitations

- Outfits and accessories are not implemented. Collection is a read-only archive of claimed quest rewards, not an illustrated item gallery. Bond levels and milestone banners do not unlock visual rewards or artwork.
- Bond does not track interaction history beyond the daily cap and last interaction date; it also does not award a new daily return until the app is next opened or resumed on a later date.
- Daily Reminder uses inexact alarms, so delivery can be delayed by Doze or OEM battery management (especially Xiaomi/HyperOS). It sends one generic reminder per day, does not skip reminders when the app was already opened, and can be stopped by force-stopping the app until it is opened again.
- The Home character stage uses the supplied six-frame idle animation when loaded; tap interaction and the temporary flattened `RUNE.png` fallback remain foundations until expressions, anchors, and separated effects are supplied. Visible expression changes, separated effects, and additional feedback are not available yet.
- There is no cloud backup or cross-device sync. Platform auto-backup and device-to-device transfer are disabled; backups are user-managed local JSON files only.
- Backup format is version 1 only; unsupported or future versions are rejected rather than migrated. Backups exclude Android permissions, notification channels/preferences, scheduled alarms, active notifications, running Quick Ball/service state, UI state, and app code/assets. A backup larger than 2 MiB cannot be imported or exported.
- If a recovery journal is corrupted or cannot be read, the app keeps it and blocks normal use instead of risking partial data; there is no automatic repair or reset path.
- On Xiaomi/HyperOS, Quick Ball may require user-configured background or autostart permissions to remain running; RUNE does not bypass system security restrictions.
- Quick Ball’s expanded character uses the supplied six-frame idle animation; if those frames are unavailable it falls back to the production body asset or the temporary flattened `RUNE.png` preview. The preview has an opaque backdrop and is not production transparent artwork.
- Quick Ball global actions require the user to enable RUNE’s optional Accessibility service; they are unavailable while it is off. On Android 13/14 sideloaded installs, system Restricted Settings may block enabling the service until allowed from app info. Screenshot also requires Android 11+ and can fail on secure windows or when the system rate limit is hit.
- Quick Ball edge docking, semicircle rendering, and expanded-overlay window state were inspected on a physical Xiaomi 11T (Android 14), but the closed-orb double-tap minimize could not be executed on-device because MIUI rejected shell/UiAutomation input injection and the optional Accessibility service was unavailable to the probe. Gesture behavior is covered by pure JVM tests and compiled instrumentation-test coverage; it is not claimed as physically verified. The smoother Home idle timing and expanded Quick Ball character animation were verified by automated build/tests only; no physical-device animation or performance verification was performed.
- README/docs test status applies to JVM unit tests; instrumentation tests are compiled only unless explicitly run on a device/emulator.
