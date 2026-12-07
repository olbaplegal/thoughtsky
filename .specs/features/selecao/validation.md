# selecao Validation

## Validation: selecao - PASS ✅

## Iteration 2 (re-verification) - PASS ✅

**Date**: 2026-11-21
**Diff range**: `df0b3f9..7e4c3ce` (fix commit `7e4c3ce`, test + spec only; no production code changed)
**Verifier**: independent sub-agent (author ≠ verifier), fresh run

### Fix evidence

| Gap | Spec-defined outcome | `file:line` + assertion | Result |
| --- | -------------------- | ----------------------- | ------ |
| SEL-03 AC3 plural at N=2 (Fix 1, M10) | archiving 2 notes shows "2 notas arquivadas" with "Desfazer" for 4 s | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionMenuTest.kt:216` - `rule.onNodeWithText("2 notas arquivadas").assertIsDisplayed()` at 3.8 s; `:217` "Desfazer" displayed; `:221` - `assertEquals(0, app.count("2 notas arquivadas"))` after 4.8 s; `:222` exact meta JSON | ✅ PASS |
| Assumption "Toque longo no modo" (`.specs/features/selecao/spec.md:31`, M27) | inside the mode, a long press toggles that note like a tap; it does not restart the selection | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionModeTest.kt:176` - after long press Livro then Ideia: `assertTrue(isMarked("Livro"))`, `assertTrue(isMarked("Ideia"))`, title `"2 selecionadas"`; long press Ideia again: `assertFalse(isMarked("Ideia"))`, `assertTrue(isMarked("Livro"))`, title `"1 selecionada"` (`:183`–`:187`) | ✅ PASS |

Singular boundary still covered (`SelectionMenuTest.kt:178`) and N=3 (`:192`), so the archive message is now pinned at 1, 2 and 3. The new test asserts the exact spec wording of the new assumption row (toggle, not restart) and is claimed by it (no unclaimed test).

### Gate

- **Command**: `./gradlew :app:testDebugUnitTest --rerun :app:lintDebug :app:assembleDebug`
- **Exit code**: 0 (BUILD SUCCESSFUL; `testDebugUnitTest` and `lintDebug` executed)
- **Tests**: 962 passed, 0 failed, 0 errors, 0 skipped (961 at iteration 1 → +1, the new long-press test; no test removed)

### Discrimination sensor (scratch worktree at `7e4c3ce`)

| # | File | Mutation | Tests run | Killed? |
| - | ---- | -------- | --------- | ------- |
| M10 | `app/src/main/java/dev/thoughtsky/app/ui/notes/NotesScreen.kt:115` | `archivedMessage`: `count == 1` → `count <= 2` (singular up to 2) | `SelectionMenuTest` | ✅ Killed (`archiveUndoStaysForFourSeconds`) |
| M27 | `app/src/main/java/dev/thoughtsky/app/ui/notes/NotesScreen.kt:400` | list `onLongClick` always `onStartSelection` (restarts selection in mode) | `SelectionModeTest` | ✅ Killed (`longPressInsideTheModeTogglesTheNote`) |
| M16 | `app/src/main/java/dev/thoughtsky/app/ui/notes/NotesScreen.kt:257` | `withNoteText` skips auth for locked notes | `SelectionMenuTest` | ✅ Killed (7 locked share/copy/export tests) |
| M18b | `app/src/main/java/dev/thoughtsky/app/ui/notes/NotesScreen.kt:545` | `NoteItem` row gets a horizontal `draggable` + `offset` (row slides on swipe) | `NoSwipeActionsTest` | ✅ Killed (both tests, `AssertionError` at `NoSwipeActionsTest.kt:59`, compiled fine) |

**Sensor outcome**: 4/4 killed. Worktree removed with `git worktree remove --force` + `git worktree prune`; real tree `git status --porcelain` identical to the pre-sensor baseline (only this untracked report and the modified `.specs/LESSONS.md` / `.specs/lessons.json`). No `git stash` used.

### Requirement traceability

| Requirement | Iteration 1 | Iteration 2 |
| ----------- | ----------- | ----------- |
| SEL-01 | ✅ Verified | ✅ Verified (+ long-press-in-mode assumption covered) |
| SEL-02 | ✅ Verified | ✅ Verified |
| SEL-03 | ❌ Needs Fix | ✅ Verified |
| SEL-04 | ✅ Verified | ✅ Verified |
| SEL-05 | ✅ Verified | ✅ Verified |

### Summary

**Overall**: ✅ Ready. 31/31 ACs + 3 edge cases + the new assumption are evidenced; the iteration-1 survivor M10 and the optional M27 are now killed; M25 stays an equivalent mutant (restored notes leave the list). No gaps remain. Still needs on-device UAT for the items listed at the end of iteration 1.

---

## Iteration 1 - FAIL ❌ (superseded by iteration 2)

**Date**: 2026-11-21
**Spec**: `.specs/features/selecao/spec.md`
**Diff range**: `d714d76..HEAD` (HEAD = `df0b3f9`; 7 commits; `7495c23` "ícone do app" is unrelated and excluded from coverage but included in the gate)
**Verifier**: independent sub-agent (author ≠ verifier)

T = `app/src/test/java/dev/thoughtsky/app/ui/`, S = `app/src/main/java/dev/thoughtsky/app/ui/notes/`.

---

## Task Completion

| Task | Status | Notes |
| ---- | ------ | ----- |
| T1–T6 | ✅ Done | All `✅ Complete` in tasks.md; one commit per task in range (`606bd37`, `ce3a9a1`, `3a11347`, `99bf336`, `afc7298`, `df0b3f9`) |

---

## Spec-Anchored Acceptance Criteria

### SEL-01: Modo de seleção

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 long press enters with note selected | mode on, that note marked, stays on list | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionModeTest.kt:96` - `assertTextEquals("1 selecionada")`, `assertTrue(isMarked("Livro"))`, `assertEquals(Routes.NOTES, app.route)`; VM `SelectionViewModelTest.kt:69` - `assertEquals(listOf("Ideia.md"), vm.selected())` | ✅ PASS |
| AC2 bar layout + order | arrow "Sair da seleção" left; "1 selecionada"/"N selecionadas" center; Fixar, Mover para lixeira, Mais opções in order | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionModeTest.kt:109` - `assertTextEquals("3 selecionadas")`, bounds `exit.right <= title.left`, `title.right <= pin.left`, `pin.right <= trash.left`, `trash.right <= more.left` | ✅ PASS |
| AC3 hides lupa, ☰, Nova nota | none of them exist | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionModeTest.kt:142` - `SEARCH_DESCRIPTION`, `"Abrir tags"`, `"Nova nota"`, `NEW_NOTE_BUTTON_TAG` `.assertDoesNotExist()` | ✅ PASS |
| AC4 tap toggles without opening | count changes, route stays, no auth, no locked text | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionModeTest.kt:155` - `"2 selecionadas"`→`"3"`→`"2"`, `assertEquals(Routes.NOTES, app.route)`, `authenticator.prompts == []`, `count("senha do cofre") == 0` | ✅ PASS |
| AC5 selection color + ✓ | `PapelColors.selected` background, `Selecionada` ✓ | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionModeTest.kt:101` - `assertEquals(PapelColors.selected, background("Livro"))`, `assertTrue(isMarked("Livro"))`; unselected `PapelColors.background` line 103 | ✅ PASS (✓ "à esquerda" position not asserted - UAT) |
| AC6 arrow / Android back / last unmark exit | normal bar back, nothing marked | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionModeTest.kt:176` (arrow, then tap opens editor), `:190` (back; `assertFalse(rule.activity.isFinishing)`), `:203` (last unmark); `assertNotSelecting()` at `:79` checks no ✓ and default background on every row | ✅ PASS |
| AC7 drawer / list change exits | mode off; new list has nothing selected | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionModeTest.kt:215` - edge swipe opens drawer, `SELECTION_TITLE_TAG` gone, new list "casa" `assertNotSelecting()`; VM `SelectionViewModelTest.kt:108` | ✅ PASS |
| AC8 long press in Lixeira enters trash mode | trash mode with note marked | `app/src/test/java/dev/thoughtsky/app/ui/trash/TrashSelectionTest.kt:101` | ✅ PASS |
| Edge: selected note vanishes | removed from selection; mode ends when empty; not re-marked when it returns | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionViewModelTest.kt:120` - `selected() == ["Ideia.md"]`, return under same name stays unmarked, `assertFalse(selecting)` | ✅ PASS |

### SEL-02: Ações da barra

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 Fixar pins all + exits (+ mixed edge) | exact `.thoughtsky.json`, order, mode off | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionBarActionsTest.kt:82` - `{"version":1,"pinned":["Antiga.md","Livro.md","Solta.md"],"locked":[]}`, `listedTitles()`, `assertModeLeft()`; VM `SelectionViewModelTest.kt:144` | ✅ PASS |
| AC2 Desafixar when all pinned | label swap; unpin all + exit | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionModeTest.kt:129` (label both ways); `SelectionBarActionsTest.kt:95` - `{"version":1,"pinned":["Ideia.md"],"locked":[]}` | ✅ PASS |
| AC3 trash all, singular/plural, Desfazer 4 s | "Nota movida para a lixeira" / "N notas movidas para a lixeira" | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionBarActionsTest.kt:106` (singular), `:119` ("3 notas movidas para a lixeira", files moved), `:152` (Desfazer at 3.8 s, gone after 4.8 s) | ✅ PASS |
| AC4 Desfazer restores all | same names, marks, order | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionBarActionsTest.kt:135` - files back, `trashDir` empty, meta JSON unchanged; VM `SelectionViewModelTest.kt:188` | ✅ PASS |

### SEL-03: Menu ⋮ do modo

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 items + divider | Arquivar, Bloquear, divider, Compartilhar, Copiar como, Exportar | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionMenuTest.kt:127` - exact `menuLabels()` list, 1 divider between items[1] and items[2] | ✅ PASS |
| AC2 content actions disabled with >1 | disabled, clicks do nothing | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionMenuTest.kt:160` - `assertIsNotEnabled()` ×3, no submenu, `assertNull(startedActivity())` | ✅ PASS |
| AC3 archive all, "Nota arquivada"/"N notas arquivadas", Desfazer 4 s | exact strings | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionMenuTest.kt:178` (singular), `:192` ("3 notas arquivadas" + undo restores JSON), `:210` (4 s window) | ⚠️ PASS with weak plural boundary - "2 notas arquivadas" never asserted (mutant M10 survived) |
| AC4 Desarquivar when all archived | label swap; unarchive all | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionMenuTest.kt:143` (labels), `:226` - `{"version":1,…,"archived":["Terceira.md"]}` | ✅ PASS |
| AC5 Bloquear all / no credential | locks without auth; no-credential message and nothing locked | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionMenuTest.kt:240` - exact JSON, `prompts == []`; `:253` - exact message, `assertFalse(metaFile.exists())` | ✅ PASS |
| AC6 Desbloquear: one auth; cancel changes nothing | 1 prompt; cancel keeps meta | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionMenuTest.kt:265` - `prompts == [UNLOCK_PROMPT_TITLE]`, JSON; `:277` - meta unchanged, no locked text, mode kept | ✅ PASS |
| AC7 single note share/copy/export as editor; locked asks auth | exact text/intents; cancel → nothing | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionMenuTest.kt:292`–`:447` (12 tests, 1:1 with the former VIS-05 tests) | ✅ PASS |
| Edge: mixed lock → "Bloquear" locks missing | label "Bloquear"; all locked after | `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionMenuTest.kt:152`, `:240` | ✅ PASS |

### SEL-04: Sem ações por deslizar

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 swipe either way does nothing (list + trash) | no revealed buttons, row does not move, files/meta untouched | `app/src/test/java/dev/thoughtsky/app/ui/notes/NoSwipeActionsTest.kt:53` (`revealedActions == 0`, `bounds.left` unchanged), `:64`, `:84` | ✅ PASS |

### SEL-05: Seleção na Lixeira

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 long press enters | note marked, selection color | `app/src/test/java/dev/thoughtsky/app/ui/trash/TrashSelectionTest.kt:101` | ✅ PASS |
| AC2 bar: arrow, count, Restaurar then Apagar para sempre; no ⋮/lupa/☰ | bounds order; absent nodes | `app/src/test/java/dev/thoughtsky/app/ui/trash/TrashSelectionTest.kt:113` | ✅ PASS |
| AC3 tap toggles, title menu unavailable | no open, no auth, no "Esvaziar lixeira" | `app/src/test/java/dev/thoughtsky/app/ui/trash/TrashSelectionTest.kt:134` | ✅ PASS |
| AC4 restore all (` 2`, marks), messages | "Nota restaurada"/"N notas restauradas" | `app/src/test/java/dev/thoughtsky/app/ui/trash/TrashSelectionTest.kt:170` ("2 notas restauradas", `Velha 2.md`, meta JSON), `:191` (singular) | ✅ PASS |
| AC5 confirmation singular/plural | "Apagar 1 nota para sempre?"/"Apagar N notas para sempre?", Apagar/Cancelar | `app/src/test/java/dev/thoughtsky/app/ui/trash/TrashSelectionTest.kt:202`, `:218` | ✅ PASS |
| AC6 confirm deletes files + records; cancel keeps mode | trash dir + JSON exact; mode kept on cancel | `app/src/test/java/dev/thoughtsky/app/ui/trash/TrashSelectionTest.kt:214`, `:234` | ✅ PASS |
| AC7 no text shown/copied | no prompts, secret never in tree, clipboard null | `app/src/test/java/dev/thoughtsky/app/ui/trash/TrashSelectionTest.kt:184`, `:227` | ✅ PASS |

**Status**: 31/31 criteria + 3 edge cases have evidence; 1 weak assertion (SEL-03 AC3 plural at N=2) exposed by a surviving mutant.

---

## Replaced Tests Judgment

| Old | New | Judgment |
| --- | --- | -------- |
| `PinFromListTest.swipeRevealsPinAndTrash` (PIN-01 AC1) | removed; behaviour now forbidden by `NoSwipeActionsTest` | ✅ superseded correctly (spec "Substitui" row) |
| `PinFromListTest` pin/unpin/write-failure via swipe | same assertions via long press + bar `Fixar`/`Desafixar` (exact JSON, order, pin icon, failure message kept) | ✅ equally strict; adds `Fixar` absent on pinned note |
| `SwipeToTrashTest` → `TrashFromListTest` | same LIX-01 AC2/undo/4 s assertions via selection bar | ✅ equally strict |
| `LongPressMenuTest` (14 tests, deleted) | `SelectionMenuTest` reproduces all 12 share/copy/export/locked tests 1:1 with identical assertions; the 7-item-order test is replaced by the SEL-03 AC1 order test | ✅ no assertion weakened; pin/trash moved to the bar (spec) |
| `LockFromListTest` menu tests | now assert ⋮ labels Bloquear/Desbloquear; pin/trash via bar with same file/JSON checks | ✅ matches new spec (Fixar/Lixeira no longer in the ⋮) |
| `ArchiveFromListTest`, `ExportTagsTest` helpers | add one tap on "Mais opções" after the long press | ✅ assertions unchanged |

Superseded code gone: `SwipeActions`, `SwipeAction`, `NoteActionsMenu.kt` deleted (no references left in `app/src`). Test count 911 → 961 (+50).

---

## Lock Safety (L-008 / L-011)

- Selection taps never call `open`/`openTrashed` (`S/NotesScreen.kt` list and trash `onClick`); asserted by `SelectionModeTest.kt:155` and `TrashSelectionTest.kt:134` (no prompts, secret text absent). Mutant M23 (trash tap opens) killed.
- Share/Copiar/Exportar go through `withNoteText` (auth for locked notes); M16 (skip auth) killed by `SelectionMenuTest` locked tests.
- Desbloquear asks once (M14 killed) and cancel changes nothing (M13 killed). Bloquear/archive/pin/trash/restore/delete never expose text.

---

## Author Choices Judged

| Choice | Judgment |
| ------ | -------- |
| "Desarquivar" shows no message | Acceptable - SEL-03 AC4 defines no message (only AC3 for Arquivar) |
| Share/Copy/Export keep selection mode | Acceptable - spec silent; leaves state consistent |
| Cancelled Desbloquear / no-credential Bloquear keep mode | Consistent with "cancelar SHALL não mudar nada"; tested (`SelectionMenuTest.kt:287`) |
| Long press in mode toggles | Reasonable, but untested (M27 survived) - not a spec requirement, informational |

---

## Discrimination Sensor

Scratch worktree at `HEAD`, 9 selection-related test classes per mutant. Real tree porcelain identical to baseline (empty) after `git worktree remove` + `prune`.

| # | File | Mutation | Killed? |
| - | ---- | -------- | ------- |
| M01 | `S/NotesViewModel.kt:140` | toggle never unmarks | ✅ |
| M02 | `S/NotesViewModel.kt:129` | `select()` keeps selection | ✅ |
| M03 | `S/NotesScreen.kt` drawer `snapshotFlow` | drawer open does not clear | ✅ |
| M04 | `S/NotesScreen.kt` `BackHandler` | back disabled | ✅ |
| M05 | `S/NotesViewModel.kt:122` | vanished-note pruning removed | ✅ |
| M06 | `S/NotesViewModel.kt:154` | pin decision `all`→`any` (mixed) | ✅ |
| M07 | `S/NotesViewModel.kt:65` | Desafixar when any pinned | ✅ |
| M08 | `S/NotesViewModel.kt:162` | undo trash restores only first | ✅ |
| M09 | `S/NotesScreen.kt` `trashedMessage` | plural string wrong | ✅ |
| M10 | `S/NotesScreen.kt` `archivedMessage` | singular used up to N=2 | ❌ Survived |
| M11 | `S/NotesViewModel.kt:177` | `lastArchived` not set (undo no-op) | ✅ |
| M12 | `S/NotesScreen.kt` `lockSelected` | no `canAuthenticate()` check | ✅ |
| M13 | `S/NotesScreen.kt` `lockSelected` | unlock ignores cancelled auth | ✅ |
| M14 | `S/NotesScreen.kt` `lockSelected` | one auth per note | ✅ |
| M15 | `S/NotesScreen.kt` `single = true` | content actions enabled with >1 | ✅ |
| M16 | `S/NotesScreen.kt` `withNoteText` | locked content without auth | ✅ |
| M17 | `S/NotesScreen.kt` FAB condition | FAB shown while selecting | ✅ |
| M18 | `S/NotesScreen.kt` `NoteItem` | draggable offset inside the clickable node | ✅ (only by the drawer test; content-only slide is not observable by bounds) |
| M18b | `S/NotesScreen.kt` `NoteItem` | whole row slides on swipe | ✅ (`NoSwipeActionsTest` both tests) |
| M19 | `S/TrashSelectionBar.kt:10` | "Nota restaurada" never used | ✅ |
| M20 | `S/NotesScreen.kt` delete dialog | cancel exits mode | ✅ |
| M21 | `S/TrashSelectionBar.kt:13` | singular question never used | ✅ |
| M22 | `S/TrashSelectionBar.kt:22` | Restaurar/Apagar order swapped | ✅ |
| M23 | `S/NotesScreen.kt` trash `onClick` | tap opens trashed note while selecting | ✅ |
| M24 | `S/NotesViewModel.kt:203` | delete-forever is a no-op | ✅ |
| M25 | `S/NotesViewModel.kt:196` | restore keeps selection | ⚪ Survived - equivalent (restored notes leave the list, pruning ends the mode) |
| M26 | `S/NotesScreen.kt` topBar | normal TopBar (lupa/☰) while selecting | ✅ |
| M27 | `S/NotesScreen.kt` list `onLongClick` | long press in mode restarts selection | ⚪ Survived - unspecified author choice |

**Sensor depth**: expanded (28 mutants).
**Sensor outcome**: 25 killed, 1 real survivor (M10), 2 non-spec survivors (M25 equivalent, M27 unspecified).

---

## Code Quality

| Principle | Status |
| --------- | ------ |
| Minimum code | ✅ |
| Surgical changes | ✅ (EditorMenuItem gained `enabled`; `ConfirmDialog.text` nullable; both needed) |
| No scope creep | ✅ |
| Matches patterns | ✅ |
| Spec-anchored outcome check | ⚠️ SEL-03 AC3 plural at N=2 |
| Per-layer coverage (VM 1:1, UI happy+edge+cancel) | ✅ |
| Every test maps to a requirement | ✅ |
| Documented guidelines followed: none - strong defaults applied | ✅ |

---

## Edge Cases

- [x] Selected note vanishes → leaves selection; mode ends when empty (`SelectionViewModelTest.kt:120`)
- [x] Mixed pinned → "Fixar" pins all (`SelectionBarActionsTest.kt:82`, `SelectionViewModelTest.kt:144`)
- [x] Mixed locked → "Bloquear" locks the missing ones (`SelectionMenuTest.kt:152`, `:240`)

---

## Gate Check

- **Gate command**: `./gradlew :app:testDebugUnitTest --rerun :app:lintDebug :app:assembleDebug`
- **Exit code**: 0 (BUILD SUCCESSFUL; test task and lint executed)
- **Tests**: 961 passed, 0 failed, 0 errors, 0 skipped
- **Test count before feature** (`d714d76`): 911
- **Test count after feature**: 961
- **Delta**: +50

---

## Fix Plans

### Fix 1: Assert the plural archive message at N=2

- **Root cause**: archive plural is asserted only at N=1 and N=3; an off-by-one in `archivedMessage` (singular up to 2) passes.
- **Fix task**: in `app/src/test/java/dev/thoughtsky/app/ui/notes/SelectionMenuTest.kt` `archiveUndoStaysForFourSeconds` (2 notes), assert `rule.onNodeWithText("2 notas arquivadas").assertIsDisplayed()` before advancing the clock (and optionally `assertEquals(0, app.count("Nota arquivada"))`).
- **Priority**: Minor.

### Optional (not blocking)

- Add a test that a long press inside the mode toggles (M27), if that behaviour is to be kept.

---

## Requirement Traceability Update

| Requirement | Previous Status | New Status |
| ----------- | --------------- | ---------- |
| SEL-01 | Implementing | ✅ Verified |
| SEL-02 | Implementing | ✅ Verified |
| SEL-03 | Implementing | ❌ Needs Fix (Fix 1, test-only) |
| SEL-04 | Implementing | ✅ Verified |
| SEL-05 | Implementing | ✅ Verified |

---

## Summary

**Overall**: ❌ Not Ready - one test-only fix

**Spec-anchored check**: 31/31 ACs + 3 edge cases evidenced; 1 weak plural assertion
**Sensor**: 25/28 killed (1 real survivor M10; M25 equivalent; M27 unspecified)
**Gate**: 961 passed, 0 failed

**What works**: the whole selection flow, bulk actions with exact messages and undo, lock safety (single auth, cancel, content auth), trash selection, and no swipe actions.

**Issues found**: SEL-03 AC3 plural at N=2 unasserted → Fix 1.

**Next steps**: apply Fix 1, re-run the Verifier.

**Needs on-device check (UAT)**: ✓ drawn to the left of the title; selection color in dark theme; edge-swipe drawer on a real device clears the mode; long-press haptics; that no swipe moves the row on a real touchscreen.
