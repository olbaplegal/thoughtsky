# menu-nota Validation

## Validation: menu-nota - PASS ✅

**Date**: 2026-11-20
**Spec**: `.specs/features/menu-nota/spec.md`
**Diff range**: `c96502e..HEAD` (HEAD = `22ee144`, 11 commits, 56 files, +2729/−99)
**Verifier**: independent sub-agent (author ≠ verifier)

T = `app/src/test/java/dev/thoughtsky/app/`, S = `app/src/main/java/dev/thoughtsky/app/`.

---

## Task Completion

| Task | Status | Notes |
| ---- | ------ | ----- |
| T1–T11 (tasks.md) | ✅ Done | All `**Status**: ✅ Complete`, feature `Status: Done`; one commit per task in range |

---

## Spec-Anchored Acceptance Criteria

### MENU-01: Menu ⋮ do editor

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 items/order | Compartilhar, Copiar como, Exportar, Fixar no topo/Desafixar, Arquivar/Desarquivar, Bloquear/Desbloquear, Mover para lixeira | `app/src/test/java/dev/thoughtsky/app/ui/editor/EditorMenuTest.kt:88` - `assertEquals(listOf("Compartilhar", …, "Mover para lixeira"), menuLabels())`; opposite labels `EditorMenuTest.kt:100` | ✅ PASS |
| AC2 danger color + 2 separators | separators before "Fixar no topo" and before "Mover para lixeira"; trash in danger color | `app/src/test/java/dev/thoughtsky/app/ui/editor/EditorMenuTest.kt:111` - `assertEquals(2, dividers.size)`, bounds ordering, `assertEquals(PapelColors.danger, itemNode("Mover para lixeira").config[MenuLabelColorKey])` | ✅ PASS |
| AC3 pin/unpin as in list | `.thoughtsky.json` pinned + pinned first with pin icon | `app/src/test/java/dev/thoughtsky/app/ui/editor/EditorMenuTest.kt:129` - exact JSON `{"version":1,"pinned":["Ideia.md"],"locked":[]}`, `listedTitles() == ["Ideia","Livro"]`, `PINNED_DESCRIPTION` | ✅ PASS |
| AC4 lock/unlock same rules | unlock asks "Desbloquear nota"; cancel keeps locked; no credential → "Configure um bloqueio de tela no Android para bloquear notas." | `EditorMenuTest.kt:149`, `app/src/test/java/dev/thoughtsky/app/ui/editor/EditorMenuTest.kt:160` - `assertEquals(listOf("Desbloquear nota"), app.authenticator.prompts)`; `:170` cancel; `:182`, `:192` exact message | ✅ PASS |
| AC5 trash → list + undo | file in `.lixeira`, back to Notes, "Nota movida para a lixeira" + "Desfazer" restores | `app/src/test/java/dev/thoughtsky/app/ui/editor/EditorMenuTest.kt:205` - `assertEquals(Routes.NOTES, app.route)`, trash file text, snackbar text, undo restores | ✅ PASS |
| AC6 no "Em breve" on ⋮ | 0 "Em breve" | `EditorMenuTest.kt:88` - `assertEquals(0, app.count("Em breve"))`; `app/src/test/java/dev/thoughtsky/app/ui/editor/NoteInfoSheetTest.kt:163` | ✅ PASS |

### SHARE-01: Compartilhar e copiar

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 share | ACTION_SEND in chooser, EXTRA_TEXT = markdown, EXTRA_SUBJECT = title | `app/src/test/java/dev/thoughtsky/app/ui/editor/ShareCopyTest.kt:79` - `assertEquals(noteText, send.getStringExtra(Intent.EXTRA_TEXT))`, `assertEquals("Título", …EXTRA_SUBJECT)` | ✅ PASS |
| AC2 submenu | "Markdown", "Texto puro" | `app/src/test/java/dev/thoughtsky/app/ui/editor/ShareCopyTest.kt:115` - `assertEquals(listOf("‹ Voltar", "Markdown", "Texto puro"), menuLabels())` | ✅ PASS |
| AC3 markdown copy | exact file text + "Copiado" | `app/src/test/java/dev/thoughtsky/app/ui/editor/ShareCopyTest.kt:130` - `assertEquals(noteText, clipboardText())` + "Copiado" displayed | ✅ PASS |
| AC4 plain copy | no markdown, "☐ "/"☑ ", "Copiado" | `app/src/test/java/dev/thoughtsky/app/ui/editor/ShareCopyTest.kt:141` - `assertEquals("Título\nnegrito e itálico #casa\n☐ pão\n☑ leite", clipboardText())`; domain `app/src/test/java/dev/thoughtsky/app/domain/PlainTextTest.kt:16` | ✅ PASS (⚠️ note 1) |

### EXP-01: Exportar

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 formats | "Markdown (.md)", "Texto (.txt)", "PDF" | `app/src/test/java/dev/thoughtsky/app/ui/editor/ExportNoteTest.kt:88` - `assertEquals(listOf("‹ Voltar", "Markdown (.md)", "Texto (.txt)", "PDF"), menuLabels())` | ✅ PASS |
| AC2 suggested name | `<título>.md/.txt/.pdf` | `ExportNoteTest.kt:99/110/122` - `creator.requests == [("Título.md","text/markdown")]` etc.; `app/src/test/java/dev/thoughtsky/app/domain/ExportTest.kt:11` | ✅ PASS (real picker: device) |
| AC3 content + "Exportado" | md = markdown, txt = plain, PDF A4 bold title + plain body | `app/src/test/java/dev/thoughtsky/app/ui/editor/ExportNoteTest.kt:103` - `assertArrayEquals(noteText.toByteArray(), …)`; `:114` plain; `:126` `pdf.calls == [("Título", "negrito e itálico\n☐ pão\n☑ leite")]`; A4 layout `app/src/test/java/dev/thoughtsky/app/platform/A4PdfLayoutTest.kt` | ✅ PASS (PdfDocument drawing: device) |
| AC4 cancel | nothing written, no message | `app/src/test/java/dev/thoughtsky/app/ui/editor/ExportNoteTest.kt:134` - `downloads.list()` empty, `count("Exportado") == 0`, `count("Não foi possível exportar.") == 0` | ✅ PASS |
| AC5 failure | "Não foi possível exportar." | `app/src/test/java/dev/thoughtsky/app/ui/editor/ExportNoteTest.kt:147` - message displayed, `count("Exportado") == 0` | ✅ PASS |
| AC6 original untouched | `.md` bytes same, no meta file, no new files | `app/src/test/java/dev/thoughtsky/app/ui/editor/ExportNoteTest.kt:80` - `assertOriginalIntact()` used in every export test | ✅ PASS |
| Edge: forbidden chars | `.md` rule (`-`) | `app/src/test/java/dev/thoughtsky/app/ui/editor/ExportNoteTest.kt:158` - `"Plano- 2026-27.pdf"`; `ExportTest.kt` `"a-b-c-d-e-f-g-h-i.pdf"` | ✅ PASS |
| Edge: long text PDF | continues on new pages, no text lost | `app/src/test/java/dev/thoughtsky/app/platform/A4PdfLayoutTest.kt` - `assertEquals(lines, layout.pages.flatten())`; `app/src/test/java/dev/thoughtsky/app/platform/PdfPagesTest.kt` `[70, 73, 57]` | ✅ PASS (layout only) |

### ARQ-01 / ARQ-02: Arquivar

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 mark in `.thoughtsky.json` (editor + list) | `archived: [...]` | `app/src/test/java/dev/thoughtsky/app/ui/editor/ArchiveFromEditorTest.kt:86` and `app/src/test/java/dev/thoughtsky/app/ui/notes/ArchiveFromListTest.kt:114` - exact JSON `{"version":1,"pinned":[],"locked":[],"archived":["…"]}` | ✅ PASS |
| AC2 editor → list, "Nota arquivada"+"Desfazer" 4 s, undo unarchives | | `ArchiveFromEditorTest.kt:76` (route NOTES, snackbar, undo → JSON without archived, note back); `app/src/test/java/dev/thoughtsky/app/ui/editor/ArchiveFromEditorTest.kt:99` - visible at 3.8 s, gone after 4.8 s | ✅ PASS |
| AC3 hidden in Notas, tags, Sem tag, Tarefas, Hoje, Fixado, Bloqueadas, drawer counts, search | | `app/src/test/java/dev/thoughtsky/app/domain/FiltersTest.kt:113`–`:158` (one test per selection, each with a control that the note would show without the mark); counts `app/src/test/java/dev/thoughtsky/app/ui/notes/NotesViewModelTest.kt:318`, UI `ArchiveFromListTest.kt:118` `hasText("1")`; search `app/src/test/java/dev/thoughtsky/app/domain/SearchTest.kt:183`; search suggestions `app/src/test/java/dev/thoughtsky/app/ui/search/SearchViewModelTest.kt:223` | ✅ PASS |
| AC4 "Arquivo" right above "Lixeira", archive-box icon | | `app/src/test/java/dev/thoughtsky/app/ui/notes/ArchiveFromListTest.kt:86` - bounds, 2 dp gap, `drawerIcons == [ThoughtskyIcons.Archive]` | ✅ PASS |
| AC5 "Arquivo" lists only archived, title "Arquivo" | | `ArchiveFromListTest.kt:124` `assertTextEquals("Arquivo")`; `app/src/test/java/dev/thoughtsky/app/domain/FiltersTest.kt:158`; `NotesViewModelTest.kt:333` | ✅ PASS |
| AC6 Desarquivar (list + editor; editor stays open) | | `app/src/test/java/dev/thoughtsky/app/ui/notes/ArchiveFromListTest.kt:130`; `ArchiveFromEditorTest.kt:122` - `Routes.EDITOR`, JSON without archived, menu item 4 = "Arquivar" | ✅ PASS |
| AC7 `.md` unchanged | bytes + mtime | `app/src/test/java/dev/thoughtsky/app/data/NoteRepositoryTest.kt:505` - `bytesBefore.contentEquals(md.readBytes())`, `md.lastModified() == 1_000_000L`; `ArchiveFromListTest.kt:115` `assertArrayEquals(oldBytes, …)` | ✅ PASS |
| AC8 follows rename/trash/restore/delete | | `app/src/test/java/dev/thoughtsky/app/data/NoteRepositoryTest.kt:527` rename, `:538` trash+restore with collision, `:555` undo trash, `:572` delete forever + empty trash, `:593` blank save; `NoteMetaTest.kt:90`, `:101` | ✅ PASS |
| Edge: archived + pinned stays out of Fixado | | `app/src/test/java/dev/thoughtsky/app/domain/FiltersTest.kt:144` | ✅ PASS |
| Edge: editor autocomplete skips tags only in archived notes | | `app/src/test/java/dev/thoughtsky/app/ui/editor/ArchivedTagSuggestionsTest.kt:42` (domain, with control) and `:57` (real editor: `suggested("#tralha") == 0`) | ✅ PASS |

### INFO-01: Painel (i)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 rows in order | Palavras … Tags | `app/src/test/java/dev/thoughtsky/app/ui/editor/NoteInfoSheetTest.kt:77` - full `rows()` list equality | ✅ PASS |
| AC2 counts per assumptions | Independent test: 4 words | `NoteInfoSheetTest.kt:77` (4 / 20 / 2); `app/src/test/java/dev/thoughtsky/app/domain/NoteStatsTest.kt:10`, `:17`, `:27` | ✅ PASS (⚠️ note 1) |
| AC3 reading time ceil(words/200), "0 min" | | `app/src/test/java/dev/thoughtsky/app/domain/NoteStatsTest.kt:37` - 1→1, 200→1, 201→2, 0→0; UI "1 min"/"0 min" | ✅ PASS |
| AC4 date `19/11/2026 14:05`, fallback to modified | | `NoteInfoSheetTest.kt:86` `"19/11/2026 14:05"`; `app/src/test/java/dev/thoughtsky/app/ui/editor/NoteInfoSheetTest.kt:112` fallback; `app/src/test/java/dev/thoughtsky/app/domain/DateFormatTest.kt:16`, `:23`, `:30` | ✅ PASS |
| AC5 file name + tags / "Nenhuma" | | `NoteInfoSheetTest.kt:88-89`, `app/src/test/java/dev/thoughtsky/app/ui/editor/NoteInfoSheetTest.kt:97`, `:104` | ✅ PASS |
| AC6 live update | | `app/src/test/java/dev/thoughtsky/app/ui/editor/NoteInfoSheetTest.kt:146` - 4→6 words, 29 chars, 3 paragraphs, tags updated | ✅ PASS |
| AC7 no "Em breve" | | `NoteInfoSheetTest.kt:163`; `EditorTopBarTest` (replaced tests) | ✅ PASS |
| Edge: new note "—" | Criada/Modificada/Arquivo "—" | `app/src/test/java/dev/thoughtsky/app/ui/editor/NoteInfoSheetTest.kt:124` | ✅ PASS |
| Edge: share/copy/export of new note uses editor text | | `ShareCopyTest.kt:93`, `:152`; `app/src/test/java/dev/thoughtsky/app/ui/editor/ExportNoteTest.kt:167` | ✅ PASS |

**Status**: ✅ All ACs covered. ⚠️ Note 1 (interpretation, not a gap): the spec does not say whether `#tag` text is a "markdown symbol". The implementation keeps tags in Texto puro/.txt/PDF (`PlainTextTest.kt:53`) and leaves them out of words, characters and paragraphs (`NoteStatsTest.kt:10`). The Independent Test ("4 palavras") requires leaving them out of the counts, so this choice is consistent with the spec. A line that holds only a tag counts as no paragraph.

---

## Archived-note surface probe

The rule lives in one place (`S/domain/Filters.kt` `isVisible`/`inSelection`). It is used by the list (`notesIn`), the drawer counts (`buildTagTree(visibleNotes)`), search (`visibleNotes` before matching), search `#` suggestions and the editor autocomplete (`isVisible`). I checked every consumer of `repository.notes`: `NotesViewModel`, `SearchViewModel`, `EditorViewModel.notes` (used only for autocomplete and `modifiedAt`). None is left unfiltered. Mutants M1–M6 and M25 (one per surface) were all killed. Archiving touches only `.thoughtsky.json` (`NoteRepository.setArchived` → `updateMeta`). The `.md` bytes and mtime are asserted unchanged.

## Lock safety

- ⋮ "Desbloquear" calls the shared `authenticateToUnlock` (`S/ui/editor/EditorScreen.kt` `toggleLock`). This is tested at `EditorMenuTest.kt:160/170/192`, and mutant M28 (skip authentication) was killed.
- Share, copy, export and the info sheet read `value.text`, which exists only inside the editor's `Scaffold`. A locked note opened without a session (`refused`), or hidden on return from the background (`hidden`), returns before the `Scaffold` is composed, so neither the ⋮ nor the (i) exists then. The list's long-press menu has no share, copy or export. Search never shows archived notes, and locked notes keep the title-only rule there. No path reads a locked note's text from a closed state.
- Device observation (not a spec gap): opening "Salvar como" (DocumentsUI, opaque) stops the activity. On a locked note this may trigger the process ON_STOP re-lock, which re-prompts on return. Needs a check on the device.

---

## Discrimination Sensor

Scratch worktree at `HEAD` (`scratchpad/verify-menu`), removed and pruned afterwards. The real tree's `git status --porcelain` was identical before and after (empty). A baseline run in the scratch passed. A killed mutant was re-run verbosely and showed a real assertion failure (`EditorMenuTest > menuHasTwoDividersAndTrashInDangerColor FAILED`).

| # | File | Mutation | Killed? |
| - | ---- | -------- | ------- |
| M1 | `S/domain/Filters.kt` | drop `if (!isVisible) return false` (archived in all categories) | ✅ |
| M2 | `S/ui/notes/NotesViewModel.kt` | tag tree from all notes | ✅ |
| M3 | `S/domain/Search.kt` | search over all notes | ✅ |
| M4 | `S/ui/search/SearchViewModel.kt` | `#` suggestions from all notes | ✅ |
| M5 | `S/ui/editor/TagSuggestions.kt` | drop `isVisible` filter | ✅ |
| M6 | `S/ui/editor/EditorScreen.kt` | autocomplete gets default `NoteMeta()` | ✅ |
| M7 | `S/domain/NoteMeta.kt` | `renamed` does not move archived (rename/trash/restore) | ✅ |
| M8 | `S/ui/notes/NotesViewModel.kt` | `undoArchive` re-archives | ✅ |
| M9 | `S/ui/editor/EditorMenu.kt` | swap Arquivar/Bloquear | ✅ |
| M10 | `S/domain/PlainText.kt` | done task → "☐ " | ✅ |
| M11 | `S/domain/NoteStats.kt` | reading time floor | ✅ |
| M12 | `S/domain/NoteStats.kt` | characters count line breaks | ✅ |
| M13 | `S/domain/NoteStats.kt` | paragraphs count empty lines | ✅ |
| M14 | `S/domain/NoteStats.kt` | counts include tags | ✅ |
| M15 | `S/domain/DateFormat.kt` | `dd/MM/yy` | ✅ |
| M16 | `S/domain/Export.kt` | name skips `baseFileName` rule | ✅ |
| M17 | `S/domain/Export.kt` | .txt mime `text/markdown` | ✅ |
| M18 | `S/platform/NoteExporter.kt` | cancel → EXPORTED | ✅ |
| M19 | `S/ui/editor/EditorScreen.kt` | FAILED → no message | ✅ |
| M20 | `S/platform/NoteExporter.kt` | .txt writes markdown | ✅ |
| M21 | `S/ui/editor/EditorScreen.kt` | copy markdown/plain swapped | ✅ |
| M22 | `S/platform/NoteSharer.kt` | subject = text | ✅ |
| M23 | `S/ui/editor/NoteInfoSheet.kt` | file "" instead of "—" | ✅ |
| M24 | `S/data/MetaStore.kt` | `archived` always encoded | ✅ |
| M25 | `S/domain/Filters.kt` | Arquivo lists every note | ✅ |
| M26 | `S/ui/editor/EditorMenu.kt` | trash in text color | ✅ |
| M27 | `S/ui/editor/EditorScreen.kt` | Desarquivar via `saveAndLeaveWith(onUnarchive)` | ❌ Survived: equivalent for the spec. `saveAndLeaveWith` navigates only for a blank note (the trash/archive callbacks do the navigation), so the only difference is an extra `lockSession.left()`, which no spec AC covers |
| M27b | `S/ui/editor/EditorScreen.kt` | Desarquivar archives and leaves | ✅ |
| M28 | `S/ui/editor/EditorScreen.kt` | ⋮ Desbloquear skips authentication | ✅ |

**Sensor depth**: expanded (29 behaviour-level mutants)
**Result**: 28/29 killed, 1 equivalent survivor (M27, no spec-observable behaviour) - PASS ✅

---

## Code Quality

| Principle | Status |
| --------- | ------ |
| Minimum code / no scope creep | ✅ (no Duplicar, read-only or other out-of-scope items) |
| Surgical changes | ✅ (`belongsTo` moved into domain `inSelection`; `emptyTrash` uses `filterNames`. Both are needed for the third mark) |
| Matches patterns | ✅ (same snackbar/undo pattern, AD-004 meta store, fakes behind `AppContainer`) |
| Spec-anchored outcome check | ✅ exact strings, JSON and counts asserted |
| Per-layer coverage (domain 1:1, UI happy + cancel + error) | ✅ |
| Every new test maps to an AC, edge case or Done-when | ✅ |
| Guidelines | none - strong defaults applied |

Minor robustness notes (not ACs): `NoteExporter` catches only `IOException`. A `SecurityException` from `openOutputStream`, or `ActivityNotFoundException` when there is no document provider, would not become "Não foi possível exportar.". `.thoughtsky.json` omits `archived` when it is empty (`MetaStoreTest.kt:91` old file reads fine; M24 killed), so old files stay compatible.

---

## Edge Cases

- [x] New note: "—" for dates and file (`NoteInfoSheetTest.kt:124`)
- [x] New note share/copy/export uses editor text (`ShareCopyTest.kt:93`, `:152`, `ExportNoteTest.kt:167`)
- [x] Forbidden chars → `-` (`ExportNoteTest.kt:158`)
- [x] Long PDF continues on new pages (`A4PdfLayoutTest`, `PdfPagesTest`)
- [x] Archived + pinned stays out of Fixado (`FiltersTest.kt:144`)
- [x] Editor autocomplete skips archived-only tags (`ArchivedTagSuggestionsTest.kt:57`)

---

## Gate Check

- **Gate command**: `./gradlew :app:testDebugUnitTest --rerun :app:lintDebug :app:assembleDebug`
- **Exit**: 0 (BUILD SUCCESSFUL)
- **Tests**: 702 passed, 0 failed, 0 errors, 0 skipped (JUnit XML in `app/build/test-results/testDebugUnitTest`)
- **Test count before feature**: 608 (tasks.md matrix). **After**: 702. **Delta**: +94
- **Replaced tests**: 2 in `EditorTopBarTest` ("Em breve" behaviour removed by MENU-01 AC6 / INFO-01 AC7), rewritten to assert the new behaviour plus `count("Em breve") == 0`. Not weakened. `TagDrawerTest` gained `performScrollTo()` because the drawer is longer with "Arquivo". Same assertions.
- **Lint**: 0 errors, 16 warnings (dependency/AGP versions, OldTargetApi, MissingApplicationIcon, UseKtx). None come from feature code.
- **assembleDebug**: `app-debug.apk` built

---

## Needs on-device check (not testable under Robolectric)

1. Real `A4PdfWriter.write` with `PdfDocument`: the PDF opens, is A4, the title is bold and larger, and the body continues across pages (tested via layout + `FakePdfWriter` only).
2. Real "Salvar como" (`ActivityDocumentCreator` / `CreateDocument`): suggested name per mime, cancel says nothing, file written to Downloads, result after process recreation.
3. Real Android share sheet (only the chooser intent is captured) and clipboard paste in another app.
4. Bottom sheet closes by dragging and by tapping outside (assumption, not confirmed).
5. Locked note: export/share then return. Is the note re-locked and re-prompted after DocumentsUI?
6. "Criada em" on the device's real storage (creation time may be missing → modified fallback).

---

## Requirement Traceability Update

| Requirement | Previous | New |
| ----------- | -------- | --- |
| MENU-01 | Implementing | ✅ Verified |
| SHARE-01 | Implementing | ✅ Verified |
| EXP-01 | Implementing | ✅ Verified (PDF drawing + picker: device UAT) |
| ARQ-01 | Implementing | ✅ Verified |
| ARQ-02 | Implementing | ✅ Verified |
| INFO-01 | Implementing | ✅ Verified |

---

## Summary

**Overall**: ✅ Ready (pending device UAT for the items above)
**Spec-anchored check**: 31/31 ACs + 6/6 edge cases matched the spec outcome; 1 interpretation note (tags in Texto puro / counts)
**Sensor**: 28/29 killed (1 equivalent survivor)
**Gate**: 702 passed, 0 failed
