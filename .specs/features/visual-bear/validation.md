# Revisão Visual (visual-bear) Validation

**Date**: 2026-11-20
**Spec**: `.specs/features/visual-bear/spec.md` (VIS-01..06, SORT-01, GER-07..09)
**Diff range**: `11795d6..c295fc7` on `main` (11 commits, `afd57aa`..`c295fc7`). `d0a3309` (docs for `dados`) landed during validation and is not part of this feature.
**Verifier**: independent sub-agent (author ≠ verifier), iteration 1

## Validation: visual-bear - PASS ✅

**Result**: PASS. Every AC and edge case has `file:line` evidence whose asserted values match the spec. The gate is green: 839 tests, 0 failed, 0 skipped, lint OK, APK built. The sensor killed 43 of 43 mutants. Three items stay for the device check: the pencil glyph on the FAB, the circular shape of the drawer ⋮ and the real biometric prompt. Two spec-precision notes are logged below. Neither blocks the feature.

Test paths are relative to `app/src/test/java/dev/thoughtsky/app/`.

---

## Task Completion

| Task | Status | Notes |
| ---- | ------ | ----- |
| T1 | ✅ Done | `afd57aa` |
| T2 | ✅ Done | `53a1d1a` |
| T3 | ✅ Done | `d75b43b` (SPEC_DEVIATION `domain/NewNote.kt:39`, StartText) |
| T4 | ✅ Done | `ea015df` |
| T5 | ✅ Done | `b44eb73` |
| T6 | ✅ Done | `27ff2ed` |
| T7 | ✅ Done | `1bc9d0e`, `491bd09` |
| T8 | ✅ Done | `9d2838a` |
| T9 | ✅ Done | `4634bc8` |
| T10 | ✅ Done | `c295fc7` |

---

## Spec-Anchored Acceptance Criteria

### VIS-01 / VIS-02 / VIS-06: Gaveta

| Criterion | Spec-defined outcome | Evidence | Result |
| --------- | -------------------- | -------- | ------ |
| AC1 ⋮ at top-left, "Mais opções da gaveta", no logo/name | ⋮ on the left, circular; no "Thoughtsky" | `ui/notes/DrawerMenuTest.kt:91-96`: `more.left - drawer.left < width/4`, `width == height`, `app.count("Thoughtsky") == 0`, the ⋮ above "Notas" | ✅ PASS (the round shape is checked as square bounds only, so the visual goes to UAT) |
| AC2 menu order + divider | backup, restaurar, importar, divider, ordem, expandir, recolher; no "Trocar tema" | `DrawerMenuTest.kt:104-114`: exact label list, divider between "Importar notas" and "Ordem…", `count("Trocar tema") == 0` | ✅ PASS |
| AC3 expand/collapse all | every subtag shown / hidden | `DrawerMenuTest.kt:193-199`: `beta/sub` and `beta/sub/fundo` (level 3) displayed after expanding; `count("sub") == 0` and `count("fundo") == 0` after collapsing | ✅ PASS |
| AC4 selected row `selected`/`onSelected` | fill + content colors | `DrawerMenuTest.kt:215-219`: semantics `palette.selected to palette.onSelected` plus the pixel equals `selected`; an unselected row is `drawer`/`text` | ✅ PASS |
| Edge: Lixeira selected → filled | Lixeira row filled | `ui/trash/TrashScreenTest.kt:226-231`: semantics and pixel `palette.selected` | ✅ PASS |
| AC5 tag order submenu, current checked (default Título) | 3 labels, "Título" selected | `DrawerMenuTest.kt:151-154` | ✅ PASS |
| AC6 tag order applies per level + persisted | TITLE A–Z fold, COUNT desc with ties by title, RECENT by last-modified note; every level; stored | `domain/SortingTest.kt:110-135` (both levels, ties), `ui/notes/NotesViewModelTest.kt:369` (live flow), `DrawerMenuTest.kt:159-182` (screen order + `settingsStore…tagOrder == order`), `ui/settings/SettingsRecreateTest.kt:190` (survives recreate) | ✅ PASS |
| AC7 backup/restaurar/importar start the `dados` flows | the matching flow | `DrawerMenuTest.kt:119-131`: a fake `DataActions` records `backup`/`restore`/`import`, one per tap; `:136-141`: the default shows "Disponível em breve" | ✅ PASS (wiring only. The real flows belong to `dados`, per the confirmed assumption "Os itens abrem os fluxos definidos na funcionalidade dados") |

### SORT-01: Ordenar notas

| Criterion | Spec-defined outcome | Evidence | Result |
| --------- | -------------------- | -------- | ------ |
| AC1 ⇕ "Ordenar notas" on the "Notas" row | inside the row bounds | `ui/notes/SortMenuTest.kt:101-103` | ✅ PASS |
| AC2 title has ⌄ that opens the same menu | arrow right of the title | `SortMenuTest.kt:91-93`, `:111-114` | ✅ PASS |
| AC3 "Ordenar por" + 3 options, current checked, default Modificação | exact labels, selection | `SortMenuTest.kt:79-85` (`assertSortMenu`), used at `:106`, `:114`, `:126` | ✅ PASS |
| AC4 every list (categorias, tags, Arquivo, Lixeira), pinned on top | Notas, tag, Arquivo, Lixeira reordered | `SortMenuTest.kt:121-146` (four lists), `:151-159` (Data de criação), `:164-169` (pinned first); `domain/SortingTest.kt:52-80` (pinned first in all 3 orders, trash `.lixeira/` key) | ✅ PASS |
| AC5 Título fold + tie by most recent modification | "Árvore" < "banana" < "Casa" | `SortingTest.kt:31-42` | ✅ PASS |
| AC6 stored, kept on reopen | survives recreate | `ui/settings/SettingsRecreateTest.kt:205` (`listOf("Árvore","banana","Casa")` after `recreate()`), `domain/SettingsTest.kt:116` round trip | ✅ PASS |
| AC7 search keeps its own order | pinned + modification | `SortingTest.kt:85-93` (full order with a pinned note); `SortMenuTest.kt:184` (UI, first two rows `Casa, banana` ≠ title order `Árvore, banana`) | ✅ PASS |
| Edge: same title → most recent first | | `SortingTest.kt:37-42` | ✅ PASS |
| Edge: pinned stays above in Título | | `SortMenuTest.kt:164-169`, `SortingTest.kt:57` | ✅ PASS |
| Edge: invalid stored order → Modificação | | `SettingsTest.kt:90` (unknown), `mistypedNoteSortIsModified` (Int) | ✅ PASS |
| "Data de criação" = file creation or modification | fallback | `data/NoteFileStoreTest.kt:242-256` | ✅ PASS |

### VIS-03: Botão redondo

| Criterion | Spec-defined outcome | Evidence | Result |
| --------- | -------------------- | -------- | ------ |
| AC1 56 dp circle, accent, pencil | 56×56, accent inside, corner outside the circle | `ui/notes/NewNoteButtonTest.kt:42-55`: width/height 56 dp, accent pixel, corner pixel = background | ✅ PASS (the pencil glyph is not asserted. The code uses `ThoughtskyIcons.Pen` at `NotesScreen.kt:286`, so it goes to UAT, L-009) |

### VIS-04: Lixeira como categoria

| Criterion | Spec-defined outcome | Evidence | Result |
| --------- | -------------------- | -------- | ------ |
| AC1 same screen, ☰ / "Lixeira ⌄" + trash icon / lupa, no back | layout + route NOTES | `ui/trash/TrashScreenTest.kt:97-105` (order ☰ < title < lupa, `TitleIconKey == Trash`, arrow, no "Voltar"); `ui/TestApp.kt` `assertOnTrashList` (`route == NOTES`, title "Lixeira") | ✅ PASS |
| AC2 no "N nota(s) / Esvaziar" row | | `TrashScreenTest.kt:114-116` | ✅ PASS |
| AC3 title menu: Ordenar por, below it Esvaziar | Esvaziar only in the trash | `TrashScreenTest.kt:126-129`; `:140` other lists have no Esvaziar | ✅ PASS |
| AC4 confirm → delete every `.md` | `.md` gone, `.txt` kept | `TrashScreenTest.kt:150-159`; cancelling keeps them, `:168-171` | ✅ PASS |
| AC5 open read-only with Restaurar/Apagar; locked asks for authentication | TRASH_NOTE route; lock guard | `TrashScreenTest.kt:188-193`; `ui/trash/LockedTrashTest.kt` (`openingAsksForAuthenticationAndSuccessShowsText`, `cancelledAuthenticationStaysOnTrashWithoutText` asserting `secretShown() == 0`) | ✅ PASS |
| AC6 empty → sky + "Oba! A lixeira está vazia!" | exact text | `TrashScreenTest.kt:178-180` | ✅ PASS |
| AC7 no FAB on Lixeira | absent in the trash, present in Notas and Arquivo | `TrashScreenTest.kt:202-211` | ✅ PASS |

### VIS-05: Menu do toque longo

| Criterion | Spec-defined outcome | Evidence | Result |
| --------- | -------------------- | -------- | ------ |
| AC1 7 items in order, dividers before Fixar no topo and before Mover | exact list; the Des- labels | `ui/notes/LongPressMenuTest.kt:97-106` (labels + 2 divider positions), `:118-121` (Desafixar/Desarquivar/Desbloquear) | ✅ PASS |
| AC2 same as the editor ⋮ | same texts, names, messages | `LongPressMenuTest.kt:130-135` (share intent text and subject), `:144-147` (copy markdown + "Copiado"), `:157` (plain text), `:169-172` (export `Título.md` + "Exportado"), `:182-183` (.txt), `:194` (failure message) | ✅ PASS |
| AC3 locked: authenticate first; cancelled → nothing | prompt once; nothing shared, copied or exported | `LongPressMenuTest.kt:205-206` (share cancelled: no activity), `:215-216`, `:227-229` (copy cancelled: clipboard null, no "Copiado"), `:239-241`, `:252-253` (no credential), `:264-267` (export cancelled: no request, no file), `:277-280` | ✅ PASS |

### GER-07 / GER-08 / GER-09: Configurações › Geral

| Criterion | Spec-defined outcome | Evidence | Result |
| --------- | -------------------- | -------- | ------ |
| GER-07 AC1 9 options in order, default Vazio | exact labels, order | `ui/settings/GeneralSettingsScreenTest.kt:99`, `:141-149` (on-screen order), `:152-166` (each one saved); `domain/SettingsTest.kt:58` | ✅ PASS |
| GER-07 AC2 title marker + cursor after it | `# `/`## `/`### `/`#### ` | `domain/NewNoteTest.kt:20-23`; UI: `ui/editor/NewNoteOptionsTest.kt` H2 (`"## "`, 3), H4 (`"#### "`, 5); `ui/editor/EditorSettingsTest.kt:125` H1 | ✅ PASS |
| GER-07 AC3 date on line 1, cursor at the start of line 2 | `20/11/2026`, `2026-11-20`, `20/11/2026 15:21`, `2026-11-20 15:21` | `NewNoteTest.kt:29-32` (all 4, exact cursor), `:45-47` (time zone); UI: `NewNoteOptionsTest` DATE_ISO (`"2026-11-20\n"`, 11), DATE_TIME (`"20/11/2026 15:21\n"`, 17), typing goes to line 2 | ✅ PASS |
| GER-07 AC4 untouched new note → no file | no `.md` | `NewNoteOptionsTest` `leavingANewNoteWithOnlyTheDateLeavesNoFile`, `…Heading4…`, `newNoteEditedBackToOnlyTheDateLeavesNoFile`; `NewNoteTest.kt:52-85` | ✅ PASS |
| GER-07 AC5 `#### ` drawn as level-4 title | heading style | `editor/MarkdownHighlighterTest.kt:62-70` (17 sp bold, `#` in syntax color, next line unstyled) | ✅ PASS (17 sp is the design's value. The spec says only "título 4") |
| GER-08 AC6 switch shown, on by default | | `GeneralSettingsScreenTest.kt:102`, `:170-178`; `SettingsTest.kt:52` | ✅ PASS |
| GER-08 AC7 off → tags stripped from .md/.txt/PDF and Copiar como; tag-only lines removed | exact stripped text | `domain/ExportTextTest.kt:11-28`; `ui/editor/ExportTagsTest.kt` editor + long press × md/txt/pdf/copy md/copy plain (`"Ideia\n**texto**\nfim"`, `"Ideia\ntexto\nfim"`, PDF `"texto\nfim"`), on → kept | ✅ PASS |
| GER-09 AC8 options, default No cursor | | `GeneralSettingsScreenTest.kt` `defaultsAreMarked`, `:183-193` | ✅ PASS |
| GER-09 AC9 START after the title / END on a new last line, cursor after `#` | exact text + cursor | `editor/FormatActionsTest.kt` `tagAtStart…`, `tagAtEnd…`, `tagInANoteWithOnlyTheTitle`, `tagInAnEmptyNote`; UI file content `NewNoteOptionsTest` `hashAtTheStartOfTheNote` = `"Ideia\n#casa\ncorpo\nfim"`, END = `"Ideia\ncorpo\nfim\n#casa"` | ✅ PASS |
| GER-07..09 AC10 stored; TEXT→Vazio, HEADING1→Título 1 | compat | `SettingsTest.kt:67`, `:72`, `:116`; `ui/settings/SettingsRecreateTest.kt:104` (survives recreate) | ✅ PASS |

**Status**: ✅ All ACs covered (2 sub-parts go to UAT: the pencil glyph and the ⋮ shape).

---

## Lock safety (L-008 / L-011)

- Long-press Compartilhar, Copiar como and Exportar all go through `withNoteText` (`ui/notes/NotesScreen.kt:226-229`), which authenticates whenever the note is locked. Each of the three paths has its own cancelled and authenticated test (`LongPressMenuTest.kt:200-281`). Mutants M28 (guard removed), M29, M30 and M31 (each action bypasses the guard) are all killed. This is the L-011 "test every copy" check.
- The trash as a category uses the `.lixeira/` key for both the preview (`NotesScreen.kt:296`) and the open guard (`:204-209`). M41 (the row ignores the lock) and M38 (the guard ignores the lock) are killed by `LockedTrashTest`.
- Trash rows have no long-press menu, so no new path reads a locked trashed note's text.
- Sorting by title uses only the title, which the list already shows for locked notes. No new text is exposed.

## Adapted tests (author points 5–7)

| Test | Adaptation | Judgment |
| ---- | ---------- | -------- |
| `ui/trash/TrashScreenTest.kt` | The `Routes.TRASH` route became `assertOnTrashList` (route NOTES + title "Lixeira"). "Esvaziar lixeira" is reached from the title menu. The empty texts follow the new spec. | Same or stronger: adds the layout, no-count-row, other-lists, FAB and selected-row tests. The one renamed test (`emptyTrashShowsClearSky`) is now `emptyTrashShowsTheSkyAndTheText` and also asserts the old text is gone |
| `ui/trash/LockedTrashTest.kt` | `Routes.TRASH` asserts replaced by `assertOnTrashList`. The restore test now switches to "Notas" before checking the locked preview. | Equally strict. `secretShown() == 0` assertions are all kept |
| `ui/trash/TrashNoteScreenTest.kt` | Restore: the list stays on Lixeira (empty text asserted), then "Notas" shows the note | Stronger (asserts both lists) |
| `ui/RelockTimeScreensTest.kt` | Navigation to the trash uses the drawer; `Routes.TRASH` became `assertOnTrashList` | Equally strict |
| `ui/notes/IsoDatesTest.kt` | `go(Routes.TRASH)` became `app.openTrash()`; the popBackStack step was removed because no route exists anymore | Equally strict |
| `ui/notes/LockFromListTest.kt` | "Fixar" became "Fixar no topo", as VIS-05 AC1 says | Correct |
| `editor/MarkdownHighlighterTest.kt` `notHeadings` | `#### Quatro` is now a heading (GER-07 AC5). The samples are now `##### Cinco` and `####Quatro`, and the new `level4Heading` test covers the `####` case | Correct. It keeps the "too many #" and "no space" rules |
| `SortMenuTest.searchKeepsItsOwnOrder` (point 7) | Checks only the first 2 rows | Enough to catch a wrong order (`Casa, banana` vs the title order `Árvore, banana`). The full order with a pinned note is in `SortingTest.kt:85-93` |

Author points 1–4: (1) accepted, see VIS-06 AC7 above. (2) The SPEC_DEVIATION keeps `domain/` free of Compose. The editor converts StartText at the call site, and the behaviour is tested end-to-end in `NewNoteOptionsTest`. (3) Restore keeps the list on Lixeira and the FAB is hidden only there; both are tested, but the spec does not say where the list lands after a restore (spec-precision note 1). (4) Share keeps tags: GER-08 AC7 names only Exportar and Copiar como, and the editor's share also keeps tags, so this matches VIS-05 AC2. Always authenticating for a locked note is the literal reading of VIS-05 AC3.

---

## Discrimination Sensor

Run in a scratch `git worktree` at HEAD `c295fc7`. Each mutant ran with the covering test classes (`--rerun`), and failures were read from the JUnit XML. The worktree was removed and pruned afterwards. The real tree's `git status --porcelain` matched the baseline (empty).

| # | File | Mutation | Killed? |
| - | ---- | -------- | ------- |
| M1 | `domain/Sorting.kt:11` | pinned-first removed | ✅ |
| M2 | `domain/Sorting.kt:15` | TITLE without `fold` | ✅ |
| M3 | `domain/Sorting.kt:15` | title tie-break ascending | ✅ |
| M4 | `domain/Sorting.kt:14` | CREATED ignores `createdAt` | ✅ |
| M5 | `domain/Sorting.kt:31` | COUNT ascending | ✅ |
| M6 | `domain/Sorting.kt:37` | children not reordered | ✅ |
| M7 | `domain/Sorting.kt:33` | RECENT uses min instead of max | ✅ |
| M8 | `domain/Settings.kt` | "TEXT" → H1 | ✅ |
| M9 | `domain/Settings.kt` | "HEADING1" → EMPTY | ✅ |
| M10 | `domain/NewNote.kt:50` | date cursor −1 | ✅ |
| M11 | `domain/NewNote.kt:13` | ISO date-time pattern with `T` | ✅ |
| M12 | `domain/NewNote.kt:18` | H3 marker without the space | ✅ |
| M13 | `domain/NewNote.kt:24` | DATE uses the ISO format | ✅ |
| M14 | `ui/editor/EditorScreen.kt` | untouched-note discard removed | ✅ |
| M15 | `domain/ExportText.kt:20` | tag-only lines kept | ✅ |
| M16 | `domain/ExportText.kt:33` | space before a tag kept | ✅ |
| M17 | `editor/FormatActions.kt` | START inserts before the title | ✅ |
| M18 | `editor/FormatActions.kt` | END always adds `\n#` | ✅ |
| M19 | `ui/editor/EditorScreen.kt` | # button ignores `addTagsAt` | ✅ |
| M20 | `editor/MarkdownHighlighter.kt:34` | heading regex back to `#{1,3}` | ✅ |
| M21 | `editor/MarkdownHighlighter.kt:60` | H4 SemiBold instead of Bold | ✅ |
| M22 | `ui/notes/TagDrawer.kt:233-234` | Restaurar/Importar swapped | ✅ |
| M23 | `ui/notes/TagDrawer.kt:235` | menu divider removed | ✅ |
| M24 | `ui/notes/NotesScreen.kt:254` | Restaurar calls import | ✅ |
| M25 | `ui/notes/TagDrawer.kt:330` | no selection fill | ✅ |
| M26 | `ui/notes/NotesScreen.kt:406` | Esvaziar on every list | ✅ |
| M27 | `ui/notes/NotesScreen.kt:279` | FAB shown on the trash | ✅ |
| M28 | `ui/notes/NotesScreen.kt:227` | long-press lock guard removed | ✅ |
| M29 | `ui/notes/NotesScreen.kt:231` | share bypasses the guard | ✅ |
| M30 | `ui/notes/NotesScreen.kt:236` | export bypasses the guard | ✅ |
| M31 | `ui/notes/NotesScreen.kt:232` | copy bypasses the guard | ✅ |
| M32 | `ui/notes/NotesScreen.kt:237` | long-press export ignores keepTags | ✅ |
| M33 | `ui/editor/NoteOutput.kt:26` | copy ignores keepTags | ✅ |
| M34 | `ui/editor/EditorScreen.kt` | editor export ignores keepTags | ✅ |
| M35 | `ui/notes/NotesViewModel.kt` | trash list ignores the chosen sort | ✅ |
| M36 | `ui/notes/NotesViewModel.kt` | expand-all only top level | ✅ |
| M37 | `ui/notes/NotesViewModel.kt` | lists ignore the chosen sort | ✅ |
| M38 | `ui/notes/NotesScreen.kt:206` | trash open guard ignores the lock | ✅ |
| M39 | `data/NoteFileStore.kt:102` | `createdAt` not read | ✅ |
| M40 | `ui/settings/GeneralSettingsScreen.kt` | wrong "Data (ISO 8601)" label | ✅ |
| M41 | `ui/notes/NotesScreen.kt:296` | trash row ignores the lock (preview leak) | ✅ |
| M42 | `ui/notes/NotesScreen.kt:373` | no trash icon in the title | ✅ |
| M43 | `domain/NewNote.kt:61` | any text counts as an untouched date note | ✅ |

**Sensor depth**: expanded (lock paths and data-integrity paths)
**Result**: 43/43 killed - PASS ✅

---

## Code Quality

| Principle | Status |
| --------- | ------ |
| Minimum code | ✅ (`NoteActionsMenu` reuses `EditorMenu`; `NoteOutput` is shared by the editor and the list) |
| Surgical changes | ✅ |
| No scope creep | ✅ (`DataActions` is the seam the spec defers to `dados`) |
| Matches patterns | ✅ (`settingsFrom` enum pattern, `openWithUnlock` guard) |
| Spec-anchored outcome check | ✅ |
| Per-layer coverage (domain 1:1, UI happy + cancel + persistence) | ✅ |
| Every test maps to a spec requirement | ✅ |
| Documented guidelines followed: none (strong defaults applied) | ✅ |

---

## Edge Cases

- [x] Lixeira selected → filled (`TrashScreenTest.kt:226`)
- [x] Same title → most recent first (`SortingTest.kt:37`)
- [x] Pinned stays above in Título (`SortMenuTest.kt:164`)
- [x] Invalid stored order → Modificação (`SettingsTest.kt:90`)

---

## Gate Check

- **Gate command**: `./gradlew :app:testDebugUnitTest --rerun :app:lintDebug :app:assembleDebug` (exit 0)
- **Result**: 839 passed, 0 failed, 0 skipped; lint OK; APK assembled
- **Test count before feature**: 722 (markdown-vivo validation)
- **Test count after feature**: 839
- **Delta**: +117. No test deleted; one renamed (`emptyTrashShowsClearSky` → `emptyTrashShowsTheSkyAndTheText`)
- **Failures**: none

---

## Spec-precision notes (non-blocking)

1. **Where the list lands after "Restaurar"**: the spec does not say. The implementation stays on Lixeira, and the tests pin this (`TrashNoteScreenTest`, `LockedTrashTest`). The spec should confirm it.
2. **VIS-06 AC7**: the real backup, restore and import flows are deferred to `dados`. Only the `DataActions` wiring can be verified now (`DrawerMenuTest.kt:119`). Re-check this when `dados` lands.

## Needs on-device check (UAT)

- The pencil glyph on the round "Nova nota" button (VIS-03; not asserted, L-009).
- The drawer ⋮ is visibly circular (VIS-01 AC1; the test checks only square bounds).
- The real biometric/PIN prompt from the long-press menu on a locked note (VIS-05 AC3; the tests use FakeAuthenticator).
- Side by side with photos 1–5 (success criterion 1).

---

## Requirement Traceability Update

| Requirement | Previous Status | New Status |
| ----------- | --------------- | ---------- |
| VIS-01 | Implementing | ✅ Verified |
| VIS-02 | Implementing | ✅ Verified |
| SORT-01 | Implementing | ✅ Verified |
| VIS-03 | Implementing | ✅ Verified (pencil → UAT) |
| VIS-04 | Implementing | ✅ Verified |
| VIS-05 | Implementing | ✅ Verified |
| VIS-06 | Implementing | ✅ Verified (AC7 wiring; flows in `dados`) |
| GER-07 | Implementing | ✅ Verified |
| GER-08 | Implementing | ✅ Verified |
| GER-09 | Implementing | ✅ Verified |

---

## Summary

**Overall**: ✅ Ready

**Spec-anchored check**: all ACs and edge cases matched the spec outcome; 2 spec-precision notes
**Sensor**: 43/43 mutants killed
**Gate**: 839 passed, 0 failed

**Next steps**: run the device UAT items above. Confirm spec-precision note 1 in spec.md.
