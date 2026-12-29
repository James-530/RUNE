

\---

name: rune-android-compose

description: RUNE-specific Android development guidance for Kotlin, Jetpack Compose, UI architecture, character behavior, animation, lifecycle, storage, testing, and performance. Load when working on the RUNE Android application.

\---



\# RUNE Android + Kotlin + Compose Skill



\## 1. Project Identity



RUNE is an offline-first Android companion application.



Technology:

\- Kotlin

\- Jetpack Compose

\- Material 3

\- Gradle

\- Android SDK

\- JVM unit tests



Namespace: `com.rune.companion`



Use the existing project architecture and dependencies. Do not introduce new frameworks or libraries without explicit approval.



\## 2. Core Development Rules



\- Inspect existing implementation before proposing changes.

\- Follow existing naming, package, and architecture conventions.

\- Prefer small, focused, maintainable changes.

\- Avoid unnecessary abstractions and overengineering.

\- Keep implementations beginner-maintainable.

\- Preserve existing functionality unless the task explicitly requires changing it.

\- Do not duplicate existing functionality.

\- Do not assume documentation is more current than the actual source code.



\## 3. Jetpack Compose Rules



\- Prefer small, reusable composables.

\- Keep UI rendering separate from business logic.

\- Use lifecycle-aware state collection where appropriate.

\- Avoid unnecessary recompositions.

\- Use stable keys for dynamic lists.

\- Keep animations cancellable and lifecycle-aware.

\- Avoid unnecessary polling and continuously running effects.

\- Use LaunchedEffect and remember appropriately.

\- Do not put substantial business logic directly inside composables.

\- Preserve existing navigation and screen-state behavior.



\## 4. RUNE Character and Animation



RUNE uses layered, pre-rendered 2D artwork with a 3D-like appearance.



Important visual identity:

\- Void Navy and Mystic Indigo backgrounds.

\- Arcane Violet and Ethereal Lilac accents.

\- Cyber Cyan eyes and highlights.

\- Dark glass faceplate.

\- Purple crown.

\- Cyber Glyph on the chest.



Character rules:

\- Preserve the approved master character design and proportions.

\- Do not redesign RUNE without approval.

\- Preserve existing animation timings, anchors, and asset dimensions unless explicitly approved.

\- Prefer existing animation and rendering systems over introducing another framework.

\- Avoid unnecessary image loading, allocations, and per-frame object creation.

\- Keep animation behavior consistent across Home, Customization, and Quick Ball where applicable.

\- Do not replace production artwork with placeholders without approval.



\## 5. Architecture and Storage



\- Preserve the existing offline-first architecture.

\- Use existing SharedPreferences-based persistence patterns.

\- Do not introduce Room, DataStore, Hilt, or other dependencies without approval.

\- Preserve backup and restore compatibility.

\- Do not change existing storage keys or serialized formats casually.

\- Keep behavior logic independent from UI rendering where practical.

\- Respect existing lifecycle and foreground/background handling.



\## 6. Quick Ball



\- Preserve existing overlay and service architecture.

\- Respect Android permission and foreground-service requirements.

\- Do not use privileged workarounds.

\- Preserve Quick Ball position persistence and backup compatibility.

\- Avoid unnecessary rendering overhead.

\- Keep accessibility behavior and descriptions functional.

\- Do not alter approved wheel geometry or interactions without approval.



\## 7. Testing and Validation



Use the project's existing test infrastructure.



Standard validation command from the project root:



&#x20;   .\\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest --console=plain



Validation expectations:

\- Run focused tests for focused changes.

\- Run the full JVM unit-test suite when appropriate.

\- Build the debug APK after meaningful implementation changes.

\- Compile Android instrumentation tests when appropriate.

\- Do not claim that instrumentation tests ran on a device if only compilation occurred.

\- Clearly report manual device checks that remain outstanding.

\- Do not modify tests merely to make a failing implementation pass.



\## 8. Git and Project Safety



\- Inspect git status before implementation.

\- Preserve existing uncommitted changes.

\- Never use destructive Git commands.

\- Never discard, overwrite, or revert unrelated work.

\- Do not commit or push without explicit approval.

\- Do not modify global OpenCode configuration when working on this project.



\## 9. Approval Boundaries



Follow the user's approval requirements and Ponytail's orchestration policy.



Before significant implementation:

1\. Inspect relevant source files.

2\. Explain the proposed change and affected files.

3\. Identify risks and compatibility concerns.

4\. Wait for approval when required.



Approval for one task does not automatically authorize unrelated changes.



Do not independently expand the task scope.



\## 10. Reporting



After implementation, report:

\- What changed.

\- Which files changed.

\- Tests and builds actually executed.

\- Results and failures.

\- Remaining manual device validation.

\- Any unresolved risks.



Be concise, factual, and transparent.



