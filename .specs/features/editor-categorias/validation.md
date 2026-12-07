# Editor e Categorias (editor-categorias, v1.1) Validation

**Date**: 2026-11-19
**Spec**: `.specs/features/editor-categorias/spec.md`
**Diff range**: `7f4ddfb..aba4df8` on `main`. Iteration 3 covers `b2d11ee..aba4df8` (1 commit, `aba4df8`, test only). Iteration 2 focused on `37fa4f4..b2d11ee` (5 commits: `fcc7136`, `9902126`, `32d678b`, `2b4d7fb`, `b2d11ee`; 17 files, +660/-24)
**Verifier**: independent sub-agent (author ≠ verifier). Re-verification, iteration 3 of 3 (final)

## Validation: editor-categorias - PASS ✅ (iteration 3)

**Result**: PASS. The only iteration-2 gap (surviving mutant S11) is closed: commit `aba4df8` added `LockedTrashTest.pinScreenDuringReauthenticationDoesNotAskTwice`, and re-injected S11 is now killed by it. No production code changed since `b2d11ee` (`git diff b2d11ee HEAD -- app/src/main` is empty). Gate green: 350 tests, 0 failed, lint 0 errors, APK built. Sensor this iteration: 3/3 killed. No gaps remain.

---

## Iteration 3: re-verification of Fix 1

| Check | Evidence | Result |
| ----- | -------- | ------ |
| Production code unchanged | `git diff b2d11ee HEAD -- app/src/main` → empty. HEAD = `aba4df8` | ✅ |
| New test matches spec edge case (spec line 184: "WHILE a autenticação está em andamento o app SHALL não rebloquear notas por ir para segundo plano") | `app/src/test/java/dev/thoughtsky/app/ui/trash/LockedTrashTest.kt:170-189`. Opens a locked trashed note (`:172-174`, text == secret). With `authenticator.hold = true`, background + return re-prompts once: `:178` `assertEquals(listOf(UNLOCK_PROMPT_TITLE, UNLOCK_PROMPT_TITLE), app.authenticator.prompts)`. While that prompt is open, a second background + return (the PIN screen) happens (`:181`), then `finish(true)` (`:182`). Asserts: `:185` prompts still exactly 2 (no extra prompt, no relock-triggered re-ask); `:186` `assertEquals(Routes.TRASH_NOTE, app.route)` (not kicked out); `:187` `assertTrue(app.container.lockSession.isUnlocked(trashKey))`; `:188` `TRASH_NOTE_TEXT_TAG` `assertTextEquals(secret)` | ✅ Matches the spec outcome and the Fix 1 task exactly |
| S11 re-injected (`LockedNoteGate.kt:43`, `lockSession.isAuthenticating ||` removed) | Scratch worktree `…/scratchpad/verify-v11c`: `:app:testDebugUnitTest --rerun` exit 1; failing test: `LockedTrashTest > pinScreenDuringReauthenticationDoesNotAskTwice` (only failure) | ✅ Killed |
| Sanity: S10 re-injected (`EditorScreen.kt:164`, same guard removed) | exit 1; failing: `AuthInProgressTest > pinScreenDuringReauthenticationInEditorDoesNotAskTwice` | ✅ Killed |
| Sanity: S6 re-injected (`Authenticator.kt:96` → always `lockAll()`) | exit 1; failing: `AuthInProgressTest > backgroundDuringAuthenticationDoesNotLock` | ✅ Killed |
| Gate on the real tree | `./gradlew :app:testDebugUnitTest --rerun :app:lintDebug :app:assembleDebug` exit 0. JUnit XML: 350 tests, 0 failures, 0 errors, 0 skipped (349 + 1 new). Lint 0 errors, 16 warnings (unchanged set). `app-debug.apk` built | ✅ |
| Isolation | Real-tree `git status --porcelain` before and after: `M .specs/LESSONS.md`, `M .specs/lessons.json`, `?? .specs/features/editor-categorias/validation.md`. Worktree removed with `--force` and pruned; `git worktree list` shows only the main tree. No `git stash` used | ✅ |

---

## Iteration 2 report (kept for evidence; its single gap is resolved above)

**Iteration-2 outcome** (superseded): not ready, on one minor test gap. Both iteration-1 gaps are fixed with evidence. The trash lock bypass is closed, and the drawer icons are now asserted. All three new spec edge cases are implemented, and every lock bypass I probed is closed. The gate is green: 349 tests, 0 failed, lint 0 errors, APK built. One sensor mutant survived out of 16 (S11). The PIN-screen guard of the trashed-note gate (`LockedNoteGate`) has no test. The code is correct today, but nothing would catch its removal. A verifier probe confirmed that removing it makes the app ask for the PIN a third time. Per validate.md, a surviving mutant becomes a fix task.

---

## Iteration 2: how the previous gaps were resolved

| # | Iteration-1 gap | Fix | Evidence | Status |
| - | --------------- | --- | -------- | ------ |
| 1 | **SECURITY** (LOCK-02 AC 3/4): a locked note could be read through the trash (preview in the list, full text on tap, no prompt) | `fcc7136`. `TrashScreen` passes `locked = meta.isLocked(TRASH_PREFIX + name)` to `NoteItem` (`app/src/main/java/dev/thoughtsky/app/ui/trash/TrashScreen.kt:119`). Tapping goes through `Authenticator` + `LockSession.unlock` (`:69-80`). The `TRASH_NOTE` route is wrapped in the new `LockedNoteGate` (`app/src/main/java/dev/thoughtsky/app/ui/AppNavHost.kt:109-140`, `app/src/main/java/dev/thoughtsky/app/ui/LockedNoteGate.kt`). It refuses a direct route without a session, re-prompts after background, and relocks on leave/restore/delete | `ui/trash/LockedTrashTest.kt:79-81`, `:89-91`, `:100-103`, `:112-114`, `:120-131`, `:139-148`, `:163-165`, `:176-182`, `:195-198`. Mutants S1–S5, S13 killed | ✅ Resolved |
| 2 | CAT-01 AC7: no evidence for the drawer icons | `2b4d7fb`. Each drawer row's icon is exposed through the semantics key `DrawerIconKey` (`app/src/main/java/dev/thoughtsky/app/ui/notes/TagDrawer.kt:51`, `:189`) | `ui/notes/DrawerCategoriesTest.kt:104-115`: per row, `assertEquals(tag, listOf(icon), icons)` for Untagged/Square/Calendar/Lock/Pin. S9 (Tarefas→Calendar) was killed by `categoriesUseTheIconsOfPhotoFive` | ✅ Resolved. Visual likeness to photo 5 is still UAT |
| 3 | On-device concern: PIN entry stops the process and relocks, so the editor re-prompts in a loop | `9902126`. `LockSession.guarding()` counts open prompts. A process `ON_STOP` during a prompt is deferred, and applied only if the prompt fails (`app/src/main/java/dev/thoughtsky/app/platform/Authenticator.kt:93-118`). `AppContainer.authenticator` is always wrapped (`AppContainer.kt:34-37`). The editor's `ON_START` re-prompt skips while a prompt is open (`EditorScreen.kt:164`), and so does `LockedNoteGate.kt:43` | `platform/AuthInProgressTest.kt:62-69`, `:83`, `:100`, `:107-110`. S6, S7, S10, S14 killed. **S11 (same guard in `LockedNoteGate`) survived** | ⚠️ Resolved in code. Test gap on the trash path (Fix 1 below) |
| 4 | On-device concern: renaming an open, unlocked locked note lost the unlock (stop/start or rotation re-prompted or kicked the user out) | `32d678b`. `EditorViewModel` calls `onRenamed(from, to)` when a save changes the file name (`EditorViewModel.kt:70`), wired to `LockSession.renamed` (`AppNavHost.kt:146`, `Authenticator.kt:82-85`) | `platform/LockSessionTest.kt:28-32`; `ui/editor/RelockEditorTest.kt:135-144`; `ui/editor/RenameLockedNoteTest.kt:80-83` (real `MainActivity` recreate). S8, S12 killed | ✅ Resolved |
| 5 | Spec-precision: DIVIDER blank line and LINK-with-selection were not in the spec | `b2d11ee`. Both are now in BAR-03 AC 8 (spec line 165) and in the Assumptions table (line 42) | `editor/BlockActionsTest.kt:91-95`, `:101-102`, `:108` | ✅ Resolved |

---

## Task Completion

| Task | Status | Notes |
| ---- | ------ | ----- |
| T1–T20 | ✅ Done | Unchanged since iteration 1 |
| Fix 1 / Fix 2 (iteration 1) | ✅ Done | `fcc7136`, `2b4d7fb` |
| On-device follow-ups | ✅ Done | `9902126`, `32d678b`. Spec `b2d11ee` |
| T14 / T18 | ✅ (pre-existing v1 deviations) | `SPEC_DEVIATION` at `app/src/main/java/dev/thoughtsky/app/ui/notes/NotesScreen.kt:258`. Focus-gated bar at `EditorScreen.kt:85`. Both carried over from v1 and accepted in iteration 1 |

---

## Spec-Anchored Acceptance Criteria

Paths are relative to `app/src/test/java/dev/thoughtsky/app/` unless they start with `app/`. Line numbers are on `b2d11ee`. Test files unchanged since `37fa4f4` keep their iteration-1 citations. The citations in changed files were re-derived.

### P1: Transições deslizantes (NAV-01)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1: opening slides in from the right in 300 ms | enters from the right; 300 ms | `ui/AppTransitionsTest.kt:91`, `:99` - `assertEquals(0.dp, left("white"))`; app `:141` | ✅ PASS |
| AC2: back slides out to the right, revealing the previous | exits right | `ui/AppTransitionsTest.kt:114-115`, `:122-123`; app `:148`, `:153` | ✅ PASS |
| AC3: no fade | alpha 1 | `ui/AppTransitionsTest.kt:93-94`, `:116-117` (exact pixel colours) | ✅ PASS |

### P1: Categorias da gaveta (CAT-01..03)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| CAT-01 AC1: order and nesting | exact order | `ui/notes/DrawerCategoriesTest.kt:82-84` - `top(a) < top(b)`; `:94-95` indentation | ✅ PASS |
| CAT-01 AC2: Notas arrow collapses/expands | 5 hidden then shown | `ui/notes/DrawerCategoriesTest.kt:124`, `:130`; `ui/notes/NotesViewModelTest.kt:311-313` | ✅ PASS |
| CAT-01 AC7: icons tray/square/calendar/lock/pin | that icon per row | `ui/notes/DrawerCategoriesTest.kt:114` - `assertEquals(tag, listOf(icon), icons)` for `Untagged`, `Square`, `Calendar`, `Lock`, `Pin` (paths at `app/src/main/java/dev/thoughtsky/app/ui/theme/Icons.kt:18-28`). S9 killed | ✅ PASS (likeness to photo 5: UAT) |
| CAT-02 AC3: Tarefas | only `- [ ] ` notes | `domain/FiltersTest.kt:13-36`; `ui/notes/NotesViewModelTest.kt:213-214`; `ui/notes/DrawerCategoriesTest.kt:142` - `listOf("Compras")` | ✅ PASS |
| CAT-02 AC4: Hoje | today, phone time zone | `domain/FiltersTest.kt:45-59`; `ui/notes/NotesViewModelTest.kt:229-230`; `ui/notes/DrawerCategoriesTest.kt:146` | ✅ PASS |
| CAT-03 AC5: Bloqueadas | only locked | `ui/notes/NotesViewModelTest.kt:240-241`; `ui/notes/DrawerCategoriesTest.kt:150` - `listOf("Segredo")` | ✅ PASS |
| CAT-03 AC6: Fixado | only pinned | `ui/notes/NotesViewModelTest.kt:251-252`; `ui/notes/DrawerCategoriesTest.kt:154` - `listOf("Topo")` | ✅ PASS |

### P1: Fixar notas (META-01, PIN-01)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| PIN-01 AC1: swipe reveals Fixar and Lixeira | both visible | `ui/notes/PinFromListTest.kt:69-71` | ✅ PASS |
| META-01 AC2: Fixar writes json | `pinned:["Antiga.md"]` | `ui/notes/PinFromListTest.kt:83`; `data/NoteRepositoryTest.kt:276`; `data/MetaStoreTest.kt:39` | ✅ PASS |
| PIN-01 AC3: pinned first, pin icon | order + icon | `domain/FiltersTest.kt:73-76`; `ui/notes/PinFromListTest.kt:84-86` | ✅ PASS |
| PIN-01 AC4: Desafixar | `pinned: []`, date order | `ui/notes/PinFromListTest.kt:101-103`; `ui/notes/NotesViewModelTest.kt:281-282` | ✅ PASS |
| META-01 AC5: rename keeps pin | `pinned:["Plano.md"]` | `data/NoteRepositoryTest.kt:319-321` | ✅ PASS |
| META-01 AC6: missing/invalid json | empty, no error | `data/MetaStoreTest.kt:51`, `:57-60`; `data/NoteRepositoryTest.kt:435-439` | ✅ PASS |

### P1: Bloquear notas (LOCK-01, LOCK-02)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| LOCK-01 AC1: long-press menu | 3 items, labels switch | `ui/notes/LockFromListTest.kt:81-85`, `:93-97` | ✅ PASS |
| LOCK-01 AC2: Bloquear writes json | `locked:["Segredo.md"]` | `ui/notes/LockFromListTest.kt:109`; `data/NoteRepositoryTest.kt:301` | ✅ PASS |
| LOCK-01 AC9: `.md` unchanged | same bytes/mtime | `data/NoteRepositoryTest.kt:303-309`; `ui/notes/LockFromListTest.kt:115`, `:184` | ✅ PASS |
| LOCK-02 AC3: lock + "Nota bloqueada" instead of preview | list **and trash list** | list `ui/notes/LockFromListTest.kt:110-113`; trash `ui/trash/LockedTrashTest.kt:79-81` - 1 × `LOCKED_DESCRIPTION`, 1 × `LOCKED_PREVIEW`, `assertEquals(0, secretShown())`. S1 killed | ✅ PASS (was ❌) |
| LOCK-02 AC4: tap asks for auth before text | prompt, then text | list `ui/notes/LockFromListTest.kt:139-142`; trash `ui/trash/LockedTrashTest.kt:89-91` - `prompts == [UNLOCK_PROMPT_TITLE]`, `TRASH_NOTE_TEXT_TAG` text `== secret`; direct routes refused: editor `ui/editor/RelockEditorTest.kt:155-163`, trash `ui/trash/LockedTrashTest.kt:122-131` (no text in any of 20 frames, `prompts == []`). S2, S3, S4 killed | ✅ PASS (was ❌) |
| LOCK-02 AC5: failure/cancel → back, no text | list/trash, no text | `ui/notes/LockFromListTest.kt:153-156`; `ui/editor/RelockEditorTest.kt:96-99`; trash `ui/trash/LockedTrashTest.kt:100-103`, `:163-165`. S5 killed | ✅ PASS |
| LOCK-02 AC6: leave/background → auth again | re-prompt | `ui/editor/RelockEditorTest.kt:73-74`, `:78-80`, `:96`, `:109-111`; `platform/LockSessionTest.kt:57-60`; trash `ui/trash/LockedTrashTest.kt:143`, `:147`, `:163`. M08, S13 killed | ✅ PASS (real `ProcessLifecycleOwner`: device check) |
| LOCK-02 AC7: Desbloquear asks auth | json without note | `ui/notes/LockFromListTest.kt:167-169`, `:179-183` | ✅ PASS |
| LOCK-02 AC8: no credential → message, no lock | exact message | `ui/notes/LockFromListTest.kt:127-129`; trash open: `ui/trash/LockedTrashTest.kt:112-114` | ✅ PASS |

### P1: Topo do editor e indicador (EDTOP-01)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1: back left, (i) ⋮ pill right | positions | `ui/editor/EditorTopBarTest.kt:72-76` | ✅ PASS (shapes: UAT) |
| AC2: "Em breve" | exact text | `ui/editor/EditorTopBarTest.kt:85`, `:94` | ✅ PASS |
| AC3: "≡1/2/3" beside the line | text + position | `editor/LineIndicatorTest.kt:15-19`; `ui/editor/EditorTopBarTest.kt:105-109` | ✅ PASS |
| AC4: paragraph "≡" | "≡" | `editor/LineIndicatorTest.kt:25-35`; `ui/editor/EditorTopBarTest.kt:111`, `:125` | ✅ PASS |
| AC5: tap opens blocks panel | panel | `ui/editor/BlockPanelTest.kt:93-96` | ✅ PASS |

### P1: Barra do editor (BAR-01..04)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| BAR-02 AC1: bar order | 6 buttons, left→right | `ui/editor/EditorToolbarTest.kt:62-67`; `ui/editor/EditorScreenTest.kt:236-241` | ✅ PASS |
| BAR-01 AC2/3/4: undo/redo/disabled | exact text, enabled state | `ui/editor/EditorToolbarTest.kt:94-96`, `:108-111`, `:74-83`; `editor/EditHistoryTest.kt:52`, `:65`, `:88` | ✅ PASS |
| BAR-02 AC5/6: # and hide keyboard | `"Ideia\na#"`; 1 hide | `ui/editor/EditorToolbarTest.kt:121`, `:127`, `:143` | ✅ PASS |
| BAR-03 AC7: 10 blocks | 10 named | `ui/editor/BlockPanelTest.kt:69-75` | ✅ PASS |
| BAR-03 AC8 (updated spec): markers, ```, `---` with blank line under text, `[texto](url)` / selection → text and `url` selected; panel closes | exact text + selection | `editor/BlockActionsTest.kt:20-31`, `:75-78`, `:91-95`, `:101-102` (`TextRange(1, 6)`), `:108` (`"ver [site](url)"`, `TextRange(11, 14)`); `ui/editor/BlockPanelTest.kt:108-113` | ✅ PASS (spec-precision note closed) |
| BAR-04 AC9–11: styles panel and wrapping | exact text/cursor | `ui/editor/StylePanelTest.kt:69-74`, `:88-90`; `editor/StyleActionsTest.kt:21-26`, `:33-38` | ✅ PASS |
| BAR-04 AC12: quiet highlight | syntax colour on markers | `editor/MarkdownHighlighterTest.kt:205`, `:211`, `:217`, `:223` | ✅ PASS ("discreto": UAT) |

**Status**: ✅ Every AC has `file:line` evidence that matches the spec outcome. No spec-precision gaps remain open.

---

## Edge Cases

- [x] History > 100 drops the oldest: `editor/EditHistoryTest.kt:156-157`
- [x] Reopen → empty history: `ui/editor/EditorToolbarTest.kt:159-160`
- [x] Pinned note trashed/restored stays pinned: `data/NoteRepositoryTest.kt:331-338`, `:351-356`
- [x] Delete forever removes record: `data/NoteRepositoryTest.kt:370-371`, `:407-408`
- [x] Record of a missing note ignored: `data/NoteRepositoryTest.kt:418`, `:421-425`
- [x] Blank-on-exit removes record: `data/NoteRepositoryTest.kt:384-391`
- [x] **(new, spec line 183)** Locked note in the trash: the trash list shows the lock and "Nota bloqueada", and opening requires the same auth. `ui/trash/LockedTrashTest.kt:79-81` (row), `:89-91` (prompt then text), `:100-103` (cancel stays on `Routes.TRASH`, no text), `:112-114` (no credential), `:120-131` (direct route), `:139-148` (leave relocks), `:153-165` (background re-prompts), `:176-182` (restore keeps it locked: `isLocked("Segredo.md")`, `LOCKED_PREVIEW` in the list), `:195-198` (delete forever removes the record)
- [x] **(new, spec line 184)** No relock for background while auth is in progress. `platform/AuthInProgressTest.kt:62` and `:65` (`isUnlocked("Diário.md")` across background and after success), `:69` (normal lock afterwards), `:83` (failed auth applies the deferred lock), `:100` and `:107-110` (editor: PIN screen does not add a prompt, note stays open). Trashed note (`LockedNoteGate.kt:43`): `ui/trash/LockedTrashTest.kt:178`, `:185-188` (PIN screen during re-auth adds no prompt, route stays `TRASH_NOTE`, session unlocked, text shown). S11 killed in iteration 3
- [x] **(new, spec line 185)** Renaming an unlocked locked note keeps it unlocked under the new name until leaving. `platform/LockSessionTest.kt:28-32`; `ui/editor/RelockEditorTest.kt:135-139` and `:144` (leaving locks `Cofre.md`); `ui/editor/RenameLockedNoteTest.kt:80-83` (activity recreate, 1 prompt only)

---

## Other lock bypasses probed

Rule checked: a locked note's text must never render without an unlocked session.

| Surface | Finding | Evidence |
| ------- | ------- | -------- |
| Note list (all selections: Notas, Sem tag, Tarefas, Hoje, Bloqueadas, Fixado, tags) | One `NoteItem` path with `locked = state.meta.isLocked(...)`; preview replaced by `LOCKED_PREVIEW` | `app/src/main/java/dev/thoughtsky/app/ui/notes/NotesScreen.kt:188-201`, `:362`; `ui/notes/LockFromListTest.kt:110-113` | 
| Trash list | Fixed | `ui/trash/LockedTrashTest.kt:79-81` |
| Trash note (`trash/{file}`, including a direct route) | Gated by `LockedNoteGate` | `ui/trash/LockedTrashTest.kt:120-131` |
| Editor (`editor/{file}`, including a direct route) | Guard unchanged; still refused | `ui/editor/RelockEditorTest.kt:149-164` |
| Restore from the trash | `lockAll()`, then the note goes back to the list locked | `ui/trash/LockedTrashTest.kt:176-182` |
| Snackbars | Only fixed strings ("Nota movida para a lixeira", no-credential, "Em breve", save failed). No note text | `NotesScreen.kt:111-122`, `TrashScreen.kt:74`, `EditorScreen.kt:127`, `:181` |
| Drawer counts | Counts only | - |
| Startup or rename race between `notes` and `meta` (`NoteRepository.reload` sets `_notes` before `_meta`, `app/src/main/java/dev/thoughtsky/app/data/NoteRepository.kt:151-153`) | Verifier probe (scratch, deleted): `NotesViewModel.state` collected with an unconfined dispatcher during first load and a rename `Segredo.md → Cofre.md`. **0 states** listed a locked note without its lock (`combine` batches the updates) | probe output `PROBE leaks=[]` |
| Drawer tag tree | Tags written inside a locked note still appear in the drawer with counts (`buildTagTree(notes)` over all notes). The spec does not cover this; the title is shown by design too. Advisory only, not a gap | `app/src/main/java/dev/thoughtsky/app/ui/notes/NotesViewModel.kt:74` |

No bypass found that renders note body text without a session.

---

## Discrimination Sensor

Run in an isolated worktree (`git worktree add …/9d178500-…/scratchpad/verify-v11b HEAD`, `local.properties` copied). Each mutant got the full `:app:testDebugUnitTest --rerun`, then a `git checkout` of the file. None hit a compilation error. I re-ran S6, S9 and S14 verbosely: S6 was killed by `AuthInProgressTest > backgroundDuringAuthenticationDoesNotLock`, and S9 by `DrawerCategoriesTest > categoriesUseTheIconsOfPhotoFive`. S14 was killed by `AuthInProgressTest > backgroundDuringAuthenticationDoesNotLock` and `pinScreenDuringReauthenticationInEditorDoesNotAskTwice`.

| Mutation | File | Description | Killed? |
| -------- | ---- | ----------- | ------- |
| S1 | `app/src/main/java/dev/thoughtsky/app/ui/trash/TrashScreen.kt:119` | trash row `locked = false` | ✅ Killed |
| S2 | `app/src/main/java/dev/thoughtsky/app/ui/trash/TrashScreen.kt:71` | trash tap opens without auth | ✅ Killed |
| S3 | `app/src/main/java/dev/thoughtsky/app/ui/LockedNoteGate.kt:38` | gate renders content before refusing (`hidden = false`) | ✅ Killed |
| S4 | `app/src/main/java/dev/thoughtsky/app/ui/LockedNoteGate.kt:37` | gate never refuses a direct route | ✅ Killed |
| S5 | `app/src/main/java/dev/thoughtsky/app/ui/LockedNoteGate.kt:50-51` | failed re-auth shows text instead of leaving | ✅ Killed |
| S6 | `app/src/main/java/dev/thoughtsky/app/platform/Authenticator.kt:96` | auth-in-progress guard removed (always `lockAll`) | ✅ Killed |
| S7 | `app/src/main/java/dev/thoughtsky/app/platform/Authenticator.kt:114` | deferred lock not applied after failed auth | ✅ Killed |
| S8 | `app/src/main/java/dev/thoughtsky/app/platform/Authenticator.kt:84` | `LockSession.renamed` no-op | ✅ Killed |
| S9 | `app/src/main/java/dev/thoughtsky/app/ui/notes/TagDrawer.kt:59` | Tarefas icon swapped to Calendar | ✅ Killed |
| S10 | `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt:164` | editor `ON_START` ignores prompt-in-progress | ✅ Killed |
| S11 | `app/src/main/java/dev/thoughtsky/app/ui/LockedNoteGate.kt:43` | trashed-note gate `ON_START` ignores prompt-in-progress | ❌ Survived in iter 2 → ✅ **Killed in iter 3** by `LockedTrashTest > pinScreenDuringReauthenticationDoesNotAskTwice` |
| S12 | `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorViewModel.kt:70` | rename does not call `onRenamed` | ✅ Killed |
| S13 | `app/src/main/java/dev/thoughtsky/app/ui/AppNavHost.kt:114` | leaving the trashed note does not relock | ✅ Killed |
| S14 | `app/src/main/java/dev/thoughtsky/app/AppContainer.kt:36` | authenticator not wrapped by `guarding` | ✅ Killed |
| M08 (iter-1) | `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt:155` | leaving the editor does not relock | ✅ Killed |
| M09 (iter-1) | `app/src/main/java/dev/thoughtsky/app/ui/notes/NotesScreen.kt:135` | auth cancel still opens the note | ✅ Killed |

**S11 is not an equivalent mutant.** A verifier probe (scratch, deleted) copied `AuthInProgressTest.pinScreenDuringReauthenticationInEditorDoesNotAskTwice` onto a trashed locked note. On HEAD it passes (`prompts=[Desbloquear nota, Desbloquear nota]`). With S11 it fails: `expected:<[Desbloquear nota, Desbloquear nota]> but was:<[Desbloquear nota, Desbloquear nota, Desbloquear nota]>`. That is the extra PIN prompt the fix was meant to prevent.

**Sensor depth**: expanded, P0 (auth/lock): 16 mutants.
**Iteration-2 sensor outcome**: 15/16 killed, 1 survived (S11). **Iteration 3**: S11, S10, S6 re-injected, 3/3 killed. Combined: 16/16 mutants killed ✅

**Isolation**: the real tree's `git status --porcelain` was captured before the sensor (`M .specs/LESSONS.md`, `M .specs/lessons.json`, `?? …/validation.md`). After `git worktree remove --force` and `git worktree prune` it matched exactly (diff empty). HEAD is still `b2d11ee`.

---

## Code Quality

| Principle | Status |
| --------- | ------ |
| Minimum code | ✅ `LockedNoteGate` is small and mirrors the editor guard; `guarding` is a thin decorator |
| Surgical changes | ✅ Only the lock path, trash screens, drawer row semantics and editor rename callback changed |
| No scope creep | ✅ |
| Matches patterns | ✅ Same `LifecycleEventEffect(ON_START)` pattern as `EditorScreen`; same `TestApp` harness |
| Spec-anchored outcome check | ✅ |
| Per-layer coverage | ✅ Iteration 3: the trashed-note gate's prompt-in-progress branch is now covered (`ui/trash/LockedTrashTest.kt:170-189`) |
| Every test maps to a spec requirement | ✅ Each new test names its AC or edge case in a comment |
| Documented guidelines followed | none in the repo - strong defaults applied |

Note: `LockedNoteGate` duplicates the editor's inline guard (`EditorScreen.kt:155-176`). This is acceptable now. A future refactor could route the editor through the gate as well.

---

## Gate Check

- **Gate command**: `./gradlew :app:testDebugUnitTest --rerun :app:lintDebug :app:assembleDebug`
- **Iteration 3**: exit 0, BUILD SUCCESSFUL. **350 passed, 0 failed, 0 errors, 0 skipped** (JUnit XML). Lint 0 errors, 16 warnings. APK built. Delta +1 (`pinScreenDuringReauthenticationDoesNotAskTwice`); nothing removed or weakened
- **Iteration 2 (below)**:
- **Result**: exit 0, BUILD SUCCESSFUL. **349 passed, 0 failed, 0 errors, 0 skipped** (JUnit XML)
- **Lint**: 0 errors, 16 warnings (same pre-existing set as iteration 1)
- **assembleDebug**: `app/build/outputs/apk/debug/app-debug.apk` built
- **Test count**: before the feature 197; iteration 1 had 333; now 349. **Delta +16** since iteration 1, matching the 16 `@Test` methods added in the fix diff. No tests were removed and no assertions weakened. The `BlockActionsTest` diff only changes comments

---

## Fix Plans

### Fix 1 (Minor, test gap) - ✅ DONE in `aba4df8`, verified in iteration 3: protect the trashed-note gate's prompt-in-progress guard
- **Root cause**: `LockedNoteGate.kt:43` skips `ON_START` re-prompts while `lockSession.isAuthenticating`. Only the editor's copy of this guard is tested (`platform/AuthInProgressTest.kt:89-111`). Removing it from the gate adds a third prompt when the PIN screen stops and restarts the activity during re-auth of a trashed locked note.
- **Fix task**: add a test to `ui/trash/LockedTrashTest.kt` (or `platform/AuthInProgressTest.kt`). Open a trashed locked note, set `hold = true`, background and return (prompt #2), background and return again, then `finish(true)`. Assert `prompts == [UNLOCK_PROMPT_TITLE, UNLOCK_PROMPT_TITLE]`, route `Routes.TRASH_NOTE`, and `TRASH_NOTE_TEXT_TAG` text == secret. No production code change is needed.
- **Verify**: re-inject S11 and confirm the new test fails.

---

## Requirement Traceability Update

| Requirement | Previous Status | New Status |
| ----------- | --------------- | ---------- |
| NAV-01 | ✅ Verified | ✅ Verified |
| CAT-01 | ⚠️ Needs Fix | ✅ Verified (icon likeness: UAT) |
| CAT-02 | ✅ Verified | ✅ Verified |
| CAT-03 | ✅ Verified | ✅ Verified |
| META-01 | ✅ Verified | ✅ Verified |
| PIN-01 | ✅ Verified | ✅ Verified |
| LOCK-01 | ✅ Verified | ✅ Verified |
| LOCK-02 | ⚠️ Needs Fix (iter 2) | ✅ Verified (iter 3) |
| EDTOP-01 | ✅ Verified | ✅ Verified |
| BAR-01 | ✅ Verified | ✅ Verified |
| BAR-02 | ✅ Verified | ✅ Verified |
| BAR-03 | ✅ Verified | ✅ Verified |
| BAR-04 | ✅ Verified | ✅ Verified |

---

## Summary

**Overall**: ✅ Ready (iteration 3). No gaps remain.

**Spec-anchored check**: every AC and all 9 edge cases have evidence that matches the spec outcome. 0 spec-precision gaps.
**Sensor**: 16/16 killed overall (S11 killed in iteration 3; S10, S6 re-killed)
**Gate**: 350 passed, 0 failed; lint 0 errors; APK built

**What works**: the trash bypass is closed in the list, on tap, on a direct route, after background, and on leave/restore/delete. The drawer icons are asserted. Process background is deferred during auth and applied after a failed prompt. A renamed unlocked note stays unlocked. All iteration-1 behaviour still holds; M08 and M09 were re-killed.

**Issues found**: none open. Fix 1 (S11) resolved in `aba4df8`.

**Next steps**: on-device UAT (list below).

**Needs on-device check**: real `BiometricPrompt` with PIN fallback, in the editor and on a trashed note. One prompt per re-auth, and no loop when the PIN screen lasts over ~700 ms (process `ON_STOP`). Background relock through the real `ProcessLifecycleOwner`. The order in which the prompt result and activity `ON_START` arrive is device-dependent: Robolectric fakes it with `hold`/`finish`. Drawer icons against photo 5. Pill/round shapes and the "discreto" highlight.
