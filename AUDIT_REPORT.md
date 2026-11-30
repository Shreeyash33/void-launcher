# Void Launcher — Project Audit Report

**Date:** 2026-11-23  
**Repo:** `D:\projects\Void Launcher`  
**HEAD:** `2b92d5b Record paused checkpoint before laptop restart`  
**Working tree:** clean except untracked `web_editor/` (out of scope, not committed)  
**Method:** static source review only; no device interaction, no edits to existing code, no build run.  
**Scope:** `app/src/main/java/**/*.kt` + `app/build.gradle.kts` + tests.

---

## 1. Executive summary

- Build was last green on 2026-11-22: `testDebugUnitTest assembleDebug assembleRelease` with `--no-daemon --max-workers=1` (BUILD SUCCESSFUL, 3m 6s). Tests: 35/35, 0 failures.
- The 2026-11-22 interaction batch is implemented and matches its design decisions: editor-first long-press, labelled map, editor boundaries, richer APP_LIST, per-app drawer editing, PAGE_INFO widget, bordered buttons, non-consuming page taps.
- Three follow-up fixes requested at the end of the session are already in `HEAD`: MENU→WIDGETS opens the picker (not the map), the bottom editor hint is one-time only, editor mode is sticky across page swipes.
- No code was changed or committed for this audit. The report file itself (`AUDIT_REPORT.md`) is untracked.

---

## 2. What is implemented per the decision log

| Decision | Status | Evidence |
|---|---|---|
| Empty-area long-press opens canvas editor; map only via explicit binding/button | Done | `MainActivity.onLongPress → enterCanvasEditor()`; `onOpenMap` sets `overview = true`; `MAP` button in editor/HUD |
| App-drawer pages have no canvas editor; unbound long-press is a no-op | Done | `AppDrawerPage.onOpenMap` falls back to a no-op lambda |
| Map cards show `PageInfo.pageType.name` (`HOME`/`WIDGET`/`APP_DRAWER`) | Done | `PageOverview` `typeLabel = page.pageType.name` |
| Editor mode draws faint outlines for all stored item extents; 2.dp primary border on selection | Done | `PageGrid.ItemBoundsOverlay` + `Modifier.border(2.dp, ...)` |
| APP_LIST default 4×3, resizable, one label per row, row tap launches | Done | `BuiltInWidgets.APP_LIST_COL_SPAN=4`, `ROW_SPAN=3`; `AppListWidgetContent` rows are `combinedClickable` |
| APP_LIST editor MENU modal for membership/nickname/appearance | Done | `AppListWidgetMenuModal` |
| Drawer EDIT per-app modal; GLOBAL vs DRAWER_ONLY, mutually exclusive | Done | `AppAppEditModal`, `saveDrawerAppEdit` clears the other scope |
| Drawer-only nicknames & APP_LIST appearance are DataStore-only (outside backup v1) | Done | `LauncherPrefs.DRAWER_NICKNAMES` / `APP_LIST_APPEARANCES`; absent from `BackupPayload` |
| Global nicknames remain in backup via `customizations` | Done | `BackupPayload.customizations` |
| `PAGE_INFO` 2×2 seeded on HOME for fresh install & RESET ALL only | Done | `DefaultLayout.items`; `LauncherRepository.resetToDefault` |
| `showCoordinateDetail` controls PAGE_INFO coordinate line | Done | `PageInfoWidgetContent(page, showCoordinates=showCoordinateDetail)` |
| Bordered buttons (`OutlinedButton`, `BorderStroke(1.dp)`) on CLEAR/SAVE, ADD/REMOVE/CLEAR NAME, EDIT/PIN/REMOVE | Done | `EditorShared.EditorTextAction`; `AppDrawerOverlay.DrawerRow` |
| Page tap does not consume ordinary taps; APP_LIST rows own tap+long-press | Done | `PageGrid` `contentOwnsGestures`; `AppListWidgetContent` `combinedClickable(onClick, onLongClick)` |
| Sticky editor across page swipes | Done | `LaunchedEffect(currentPageId)` no longer clears `canvasEditing`; `SpatialPageCanvas` keeps swipes active while editing |
| One-time editor hint | Done | `LauncherPrefs.editorHintSeen`; `MainActivity.showEditorHint` |

---

## 3. Duplicate code (candidates for extraction)

1. **Outlined button construction** — `EditorShared.EditorTextAction` (editor CLEAR/SAVE/ADD/REMOVE/CLEAR NAME/DENSE) and `AppDrawerOverlay.DrawerRow` (EDIT/PIN) both build an `OutlinedButton` with `BorderStroke(1.dp, ...)`, `ButtonDefaults.outlinedButtonColors`, and `PaddingValues(horizontal = 10.dp, vertical = 4.dp)`. The drawer does not reuse `EditorTextAction`.  
   *Fix:* extract a shared `EditorOutlinedAction(text, onClick, color, enabled)` in `EditorShared.kt` and use it in the drawer.

2. **Read-only "current labels" display** — `AppAppEditModal` prints `GLOBAL:` / `DRAWER:` read-only lines; `AppListWidgetMenuModal` shows per-app nickname fields with SET NAME/CLEAR NAME. Conceptually overlapping but different scopes (drawer app edit vs widget membership), so partial duplication only.

3. **Bordered button colors** — alpha values (`0.6f`, `0.65f`, `0.75f`) are repeated inline in `AppDrawerOverlay` and `EditorShared`. Could be constants.

---

## 4. Dead / unused code (candidates for removal)

1. **Unrecognised gesture triggers/actions** — `GestureTrigger` defines `TRIPLE_TAP`, `PINCH_ZOOM_IN/OUT`, `SWIPE_2_*`, `SWIPE_3_*` but `SpatialPageCanvas` only recognises `LONG_PRESS` and `DOUBLE_TAP`. `GestureAction.ZOOM_IN`, `ZOOM_OUT`, `LOCK_SCREEN`, `LOCK_LAUNCHER` all resolve to `GestureTarget.UNSUPPORTED` in `GestureDispatch`. These are part of the public enum surface but never acted on.

2. **`floatingPointerId`** (`MainActivity.kt:244`) — declared, assigned `null` in several places, but never read anywhere in the file. Suspect dead.

3. **`withTimeoutOrNull` import** in `SpatialPageCanvas.kt:38` (kotlinx.coroutines) is used inside `awaitEachGesture`; the subagent previously flagged the ambiguity between Compose's `AwaitPointerEventScope.withTimeoutOrNull` and the coroutine import. It compiles but is fragile.

4. **`PageGrid.ACTION_ZONE` (32.dp)** — only used for the APP_LIST widget action zone; the top-right MENU/`RESIZE`/`REMOVE` text actions are handled outside the grid. Still used, so not dead, but narrow in scope.

---

## 5. Logic & consistency issues (do not fix yet)

1. **BackupValidator col/row inconsistency (known pre-existing)** — `BackupValidator.validate` requires `item.col >= 1` and `item.row >= 1` (`BackupValidator.kt:125-126`), but `GridItemEntity.col/row` default to `0` and the grid is 0-based everywhere (`PageGrid`, `DefaultLayout` seeds PAGE_INFO at col=1,row=1 which is 1-based). A valid item at column 0 or row 0 would fail import validation.

2. **Editor hint initial state** — `MainActivity` collects `editorHintSeen` with `initial = true` so returning users never see a hint flash before the DataStore value arrives. Correct behaviour, but worth documenting since `initial` masks the real persisted value until first emission.

3. **`PageGrid` pointerInput keys include lambdas** (`onTap`, `onLongPress`, `onMove`, `boxWidth`) — recomposition during a press restarts the gesture detector. Works but fragile; noted previously in the subagent diagnosis.

4. **`LauncherPrefs.reset()`** clears the entire DataStore (`it.clear()`), which wipes gesture bindings, drawer nicknames, and APP_LIST appearances together with theme/orientation. Consistent with "DataStore-only, outside backup v1" but aggressive.

5. **`MainActivity.kt` is a god object** (~1950 lines): navigation state, backup export/import, widget binding, background resolution, gesture binding, editor sheets, drawer modals, restore logic. High coupling; any change risks regressions.

6. **Manifest intent filters** — `grep` returned no visible matches; per prior context, `MainActivity` has `MAIN`+`LAUNCHER` plus `MAIN`+`HOME`. Not verified in this audit (read-only, phone untouched).

---

## 6. Test coverage

- 22 JVM test files under `app/src/test/java/com/ark/voidlauncher/`: backup (7), domain (12 incl. placement, gestures, graph validator, history), editor validation (2).
- No UI/Compose tests; all verification has been device-driven via ADB.
- Backup v1 is tested; drawer nicknames and APP_LIST appearances (DataStore-only, outside backup v1) have no dedicated tests visible.

---

## 7. Suggested remediation (for Gemma or a later session)

Do not apply these now — this is a report only.

**Priority A (correctness):**
1. Reconcile `BackupValidator` col/row bounds with the 0-based grid (either change validator to `>= 0` or store 1-based and convert at the boundary). Confirm which convention `DefaultLayout`/`PageGrid` actually use.
2. Remove or annotate unrecognised `GestureTrigger`/`GestureAction` enum entries so the API surface matches what `SpatialPageCanvas`/`GestureDispatch` actually implement.
3. Investigate `floatingPointerId` — remove if truly unused.

**Priority B (maintainability):**
4. Extract shared outlined-button composable from `EditorShared.EditorTextAction` and reuse in `AppDrawerOverlay.DrawerRow`.
5. Split `MainActivity.kt` into smaller holders: navigation/page state, backup flow, widget flow, editor flow, gesture binding. Keep `LauncherRepository` as the write surface already is.
6. Add unit tests for drawer-nickname scope exclusivity and APP_LIST appearance DataStore persistence (currently untested DataStore-only scopes).
7. Qualify `withTimeoutOrNull` in `SpatialPageCanvas` (Compose scope) or replace with `awaitLongPressOrCancellation`.

**Priority C (polish):**
8. Centralise button alpha constants (`0.6f`/`0.65f`/`0.75f`) in `EditorShared`.
9. Document the `editorHintSeen` `initial = true` masking behaviour.

---

## 8. File inventory

- Source Kotlin files: 83 (under `app/src/main/java`)
- Test Kotlin files: 22
- Gradle: `app/build.gradle.kts` — Compose UI 1.6.7, Material3 1.2.1, Room 2.6.1, Datastore 1.0.0, Kotlin 1.9.24, minSdk 24, compileSdk 34, no minification. No new dependencies since the pinned toolchain was set.
- Untracked/out of scope: `web_editor/` (do not commit), `downloadable/` (git-ignored APKs), `backups/` (source zips, latest `20261122-135212`)

---

## 9. Bottom line

The interaction batch and its follow-up fixes are implemented correctly per the spec and were device-verified before the pause. The main audit findings are the known `BackupValidator` col/row inconsistency, a small amount of duplicated outlined-button code, some unused gesture enum entries, and the large `MainActivity` god class. None of these block the current state; they are refactoring candidates for a later session.
