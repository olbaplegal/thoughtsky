# Núcleo de Notas (notas-nucleo) Validation

**Date**: 2026-11-18
**Spec**: `.specs/features/notas-nucleo/spec.md`
**Diff range**: `1fdfd1a..1b3d4ab` on `main` (whole feature). This round re-verified the fix commits `08671e6..1b3d4ab`: `aaeeca9`, `105b12a`, `fbda31e`, `1bf8cb5`, `1b3d4ab` (10 files, +222/-5).
**Verifier**: independent sub-agent (author ≠ verifier), re-verification iteration 2 of 3

## Validation: notas-nucleo - PASS ✅

**Result**: PASS. Every acceptance criterion (P1 and P2) is backed by a `file:line` assertion that matches the spec outcome. The gate is green, with tests forced to re-run. All 9 sensor mutants were killed, including the old survivor M11. Two SPEC_DEVIATIONs remain; both are accepted, documented, and now tested.

---

## Iteration 2: how the previous gaps were resolved

| # | Previous gap | Resolution | Evidence |
| - | ------------ | ---------- | -------- |
| 1 | M11 survived: inline-code masking in `TagParser.kt` was not discriminated (TAG-01 AC2) | ✅ Resolved (`aaeeca9`). The new tests put the `#` after a space inside backticks, so only the masking can exclude it | `domain/TagParserTest.kt:46` - `assertEquals(listOf("fora"), tagsOf("use \`a #dentro\` e #fora"))`; `:78` - `assertEquals(listOf(18..22), tagRanges(text))`; `editor/MarkdownHighlighterTest.kt:168-169`. M11 re-run: **killed** (3 tests failed) |
| 2 | TEMA-01 AC3 untested | ✅ Resolved (`105b12a`). The real `MainActivity` goes light → `+night` → `scenario.recreate()` | `ui/editor/ThemeChangeTest.kt:66` light bg `#FBFAF7`; `:72` - `assertTextEquals("Viagem\nmalas")`; `:73` - `assertEquals(Color(0xFF1C1D21), editorBackground())`; `:79-80` same file, no duplicate. Mutants M22, M23 and M24 **killed** |
| 3 | TEMA-01 AC4: Literata half untested | ✅ Resolved (`fbda31e`) | `ui/editor/EditorScreenTest.kt:190` - `assertEquals(LiterataFamily, fieldLayout().layoutInput.style.fontFamily)`; `ui/trash/TrashNoteScreenTest.kt:77` (trash note text); Inter on real UI nodes: `ui/notes/NotesScreenTest.kt:83`. M19 **killed** |
| 4 | NOTA-01 AC1 "keyboard open" and EDIT-02 AC8 "IME closes → toolbar hidden" untested | ✅ Resolved (`1bf8cb5`). A fake `SoftwareKeyboardController` is injected, and IME window insets are simulated | `ui/editor/EditorScreenTest.kt:92` - `assertEquals(1, keyboard.shows)`; `:234` toolbar shown with IME visible; `:237-238` - `assertIsNotFocused()`, toolbar `assertDoesNotExist()` after the IME hides. M17 and M18 **killed** |
| 5 | NOTA-05 AC9: relative-date format undefined in spec | ✅ Resolved (`1b3d4ab`). spec.md Assumptions now has a row "Data relativa na lista" with every threshold, and AC9 points to it | `ui/notes/RelativeDateTest.kt:20-62` pins each rule and boundary (59 s/60 s, 59/60 min, 23:50→00:10 = "20 min atrás", 6 d/7 d, other year). M20 and M21 **killed** |

---

## Task Completion

| Task | Status | Notes |
| ---- | ------ | ----- |
| T1–T22 | ✅ Done | Marked complete in tasks.md, and each has a commit in range |
| T16 | ✅ Done (with deviation) | Reveal + trash button instead of `SwipeToDismissBox`. `SPEC_DEVIATION` at `app/src/main/java/dev/thoughtsky/app/ui/notes/NotesScreen.kt:186`. Consistent with spec LIX-01 AC1 ("desliza … e toca em lixeira"); accepted |
| T23 | ✅ Done (with deviation) | Toolbar gated on focus, and focus is cleared when the IME hides. `SPEC_DEVIATION` at `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt:96`. The bridge is now tested (`EditorScreenTest.kt:231-238`) |
| Fixes 1–5 | ✅ Done | Commits `aaeeca9`, `105b12a`, `fbda31e`, `1bf8cb5`, `1b3d4ab`. Test- and spec-only, plus one KDoc line in `EditorScreen.kt` |

---

## Spec-Anchored Acceptance Criteria

Paths are relative to `app/src/test/java/dev/thoughtsky/app/` unless they start with `app/`. Line numbers were re-derived on `1b3d4ab`.

### P1: Escrever e reabrir notas (NOTA-01..05)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| NOTA-01 AC1: new note → editor empty, cursor in text, keyboard open | empty field, focused, IME requested | `ui/editor/EditorScreenTest.kt:75` - `assertIsDisplayed().assertIsFocused().assertTextEquals("")`; `:92` - `assertEquals(1, keyboard.shows)`; `ui/notes/NotesScreenTest.kt:101-102` - `assertEquals(Routes.EDITOR, app.route)`, `assertNull(app.argument("file"))` | ✅ PASS (M17 killed) |
| NOTA-02 AC2: 1 s after typing stops → write `<título>.md` | nothing before 1000 ms; file at 1000 ms | `ui/editor/EditorViewModelTest.kt:66` - `assertEquals(emptyList<String>(), mdNames())` @999 ms; `:76-77` - `listOf("Ideia.md")`, `"Ideia\ntexto"`; UI `ui/editor/EditorScreenTest.kt:136,139` | ✅ PASS (M1 killed, iteration 1) |
| NOTA-02 AC3: leaving editor → write immediately | file written without waiting | `ui/editor/EditorViewModelTest.kt:104` - `assertEquals("Saindo\nagora", …readText())`; `ui/editor/EditorScreenTest.kt:104,117,127` (system back, Voltar, ON_STOP) | ✅ PASS (M15 killed, iteration 1) |
| NOTA-02 AC8: exact text, UTF-8, no header/metadata | bytes == UTF-8 of typed text | `data/NoteFileStoreTest.kt:97` - `assertArrayEquals(text.toByteArray(UTF_8), …readBytes())`; `ui/editor/EditorScreenTest.kt:104` | ✅ PASS |
| NOTA-03 AC4: first line changes → rename on next save | old file gone, new name holds text | `data/NoteRepositoryTest.kt:56-58` - `assertEquals("Plano final.md", second)`, `mdNames()==["Plano final.md"]` | ✅ PASS (M8 killed, iteration 1) |
| NOTA-03 AC5: name taken → ` 2` / next free | ` 2`, then ` 3` | `domain/FileNamesTest.kt:63-66`; `data/NoteRepositoryTest.kt:67-69` | ✅ PASS (M2 killed, iteration 1) |
| NOTA-03 AC6: `/ \ : * ? " < > \|` → `-` | each → `-` | `domain/FileNamesTest.kt:32` - `assertEquals("a-b", baseFileName("a${c}b"))`; `data/NoteRepositoryTest.kt:76` | ✅ PASS |
| NOTA-04 AC7: leave with no text → no file | no file | `ui/editor/EditorViewModelTest.kt:128,141`; `data/NoteRepositoryTest.kt:93-94`; `ui/editor/EditorScreenTest.kt:147` - `assertEquals(emptyList<String>(), mdFiles())` | ✅ PASS (M7 killed, iteration 1) |
| NOTA-05 AC9: title, ≤2 preview lines without markdown, relative date in the "Data relativa na lista" format | title + clean preview, max 2 lines, spec format | `ui/notes/NotesScreenTest.kt:55-58` - titles, `"Pauta: orçamento ligar"`, `"Agora"`, `"3 dias atrás"`; `:71-72` - `assertEquals(2, lineCount)`; `ui/notes/RelativeDateTest.kt:20-62` - each spec rule incl. `:52` `"20 min atrás"` across midnight, `:62` `"15 dez 2025"` | ✅ PASS (spec now defines the format; M13, M20, M21 killed) |
| NOTA-05 AC10: newest first | descending mtime | `data/NoteRepositoryTest.kt:137`; `ui/notes/NotesScreenTest.kt:55` | ✅ PASS (M9 killed, iteration 1) |
| NOTA-05 AC11: tap note → editor with file text | field == file | `ui/editor/EditorScreenTest.kt:157` - `assertTextEquals("Livro\nler o capítulo 3")`; `ui/notes/NotesScreenTest.kt:112-113` | ✅ PASS |
| NOTA-05 AC12: foreground → re-read folder | external file appears | `ui/PermissionScreenTest.kt:106-108` | ✅ PASS |
| NOTA-05 AC13: empty → "Nenhuma nota ainda" + new note | exact text + FAB | `ui/notes/NotesScreenTest.kt:91-92` | ✅ PASS |

### P1: Permissão e pasta (PASTA-01..02)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| PASTA-01 AC1: no permission → texts | "Permitir acesso às notas", "Permitir" | `ui/PermissionScreenTest.kt:64-65` | ✅ PASS |
| PASTA-01 AC2: system all-files screen | action + `package:dev.thoughtsky.app` | `ui/PermissionScreenTest.kt:74-75` | ✅ PASS |
| PASTA-01 AC3: back with permission → folder + list | folder exists, list shown | `ui/PermissionScreenTest.kt:85-87`; `data/NoteFileStoreTest.kt:37-38` | ✅ PASS |
| PASTA-02 AC4: write fails → keep text, message, retry | exact message; text kept; next save writes | `ui/editor/EditorScreenTest.kt:169` - `onNodeWithText("Não foi possível salvar. Tentaremos de novo.").assertIsDisplayed()`; `:170` text kept; `:175` written after retry; `ui/editor/EditorViewModelTest.kt:152-161` | ✅ PASS (M16 killed, iteration 1) |
| PASTA-02 AC5: ignore non-`.md` | only `.md` | `data/NoteFileStoreTest.kt:51-52` | ✅ PASS |

### P1: Tags e gaveta (TAG-01..03)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| TAG-01 AC1: `#` + letters/digits/`_`/`-`/`/` at line start or after space | recognized | `domain/TagParserTest.kt:10,15,20,25,35` | ✅ PASS (M3 killed, iteration 1) |
| TAG-01 AC2: not a tag: `# ` heading, inline code, fenced block | ignored | `domain/TagParserTest.kt:30` heading; `:46` - `assertEquals(listOf("fora"), tagsOf("use \`a #dentro\` e #fora"))`; `:78` - `assertEquals(listOf(18..22), tagRanges(text))`; `:52` fenced → `listOf("depois")`; `editor/MarkdownHighlighterTest.kt:168-169` | ✅ PASS (M11 killed this round) |
| TAG-01 AC7: case-insensitive, first spelling | merged | `domain/TagParserTest.kt:62` - `listOf("Ideias","x")`; `domain/TagTreeTest.kt:46-49` | ✅ PASS |
| TAG-02 AC3: `a/b` under `a` | child node, indented | `domain/TagTreeTest.kt:15-17`; `ui/notes/TagDrawerTest.kt:84-87` | ✅ PASS |
| TAG-02 AC4: drawer items A→Z with counts | four item types, order, counts | `ui/notes/TagDrawerTest.kt:59-64`; `domain/TagTreeTest.kt:39` | ✅ PASS |
| TAG-02 AC8: arrow expands/collapses | child shown, then gone | `ui/notes/TagDrawerTest.kt:82,91` | ✅ PASS |
| TAG-03 AC5: tap tag → filter + title | filtered list + tag title | `ui/notes/TagDrawerTest.kt:72-73`; `ui/notes/NotesViewModelTest.kt:80-85`; `domain/TagTreeTest.kt:74` | ✅ PASS (M10 killed, iteration 1) |
| TAG-03 AC6: "Sem tag" → only untagged | only untagged | `ui/notes/TagDrawerTest.kt:99-100` | ✅ PASS |

### P1: Lixeira (LIX-01..02)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| LIX-01 AC1: swipe + trash → `.lixeira/` | moved | `ui/notes/SwipeToTrashTest.kt:54-55`; `data/NoteFileStoreTest.kt:142-144` | ✅ PASS (M4 killed, iteration 1) |
| LIX-01 AC2: snackbar + "Desfazer" for 4 s | shown at 3.8 s, gone at 4.8 s | `ui/notes/SwipeToTrashTest.kt:57-58,80,83,88` | ✅ PASS (M14 killed, iteration 1) |
| LIX-01 AC3: "Desfazer" → back, same name | same name | `ui/notes/SwipeToTrashTest.kt:68-69`; `data/NoteRepositoryTest.kt:208-209` | ✅ PASS |
| LIX-02 AC4: "Lixeira" lists trashed | list | `ui/trash/TrashScreenTest.kt:57` | ✅ PASS |
| LIX-02 AC5: read-only + 2 actions | not editable, both buttons | `ui/trash/TrashNoteScreenTest.kt:63-68` - `keyNotDefined(EditableText)`, `keyNotDefined(SetText)`, both displayed | ✅ PASS |
| LIX-02 AC6: "Restaurar" → back, ` 2` if taken | `Ideia velha 2.md` | `ui/trash/TrashNoteScreenTest.kt:86-89,99-100`; `data/NoteFileStoreTest.kt:175-177` | ✅ PASS (M5 killed, iteration 1) |
| LIX-02 AC7: "Apagar para sempre" + confirm | dialog; deleted; cancel keeps | `ui/trash/TrashNoteScreenTest.kt:109-115,127` | ✅ PASS |
| LIX-02 AC8: "Esvaziar lixeira" + confirm | `.md` gone, others kept | `ui/trash/TrashScreenTest.kt:69-75`; `data/NoteFileStoreTest.kt:199` | ✅ PASS |
| LIX-02 AC9: empty-trash texts | exact texts | `ui/trash/TrashScreenTest.kt:96-97` | ✅ PASS (illustration cosmetic, not asserted) |
| LIX-02 AC10: trash excluded from counts/list | excluded | `ui/notes/NotesViewModelTest.kt:123-124`; `ui/notes/TagDrawerTest.kt:63` | ✅ PASS |

### P2: Editor (EDIT-01..03)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| EDIT-01 AC1: headings H1/H2/H3, `#` faded | 24/20/18 sp, syntax color | `editor/MarkdownHighlighterTest.kt:40-54,62` | ✅ PASS |
| EDIT-01 AC2: bold | bold inner, faded markers | `editor/MarkdownHighlighterTest.kt:71-75` | ✅ PASS |
| EDIT-01 AC3: italic | italic inner, faded markers | `editor/MarkdownHighlighterTest.kt:88-92,101` | ✅ PASS |
| EDIT-01 AC4: task box ☐/☑ | glyph | `editor/MarkdownHighlighterTest.kt:110-116`; `ui/editor/EditorScreenTest.kt:285` | ✅ PASS |
| EDIT-01 AC5: tap box toggles `[ ]`↔`[x]` | file holds `[x]`, then `[ ]` | `ui/editor/EditorScreenTest.kt:290-292,313-315`; `editor/FormatActionsTest.kt:113,120` | ✅ PASS |
| EDIT-01 AC6: `[x]` → strike + secondary | LineThrough + secondary | `editor/MarkdownHighlighterTest.kt:134-138` | ✅ PASS |
| EDIT-01 AC7: tags styled | accent + tag background | `editor/MarkdownHighlighterTest.kt:148-152,168-169` | ✅ PASS |
| EDIT-02 AC8: toolbar with 6 buttons while keyboard open | shown iff IME open | `ui/editor/EditorScreenTest.kt:199-200` shown + 6 buttons when focused; `:210` hidden without focus; `:234` shown with IME insets visible; `:237-238` - `assertIsNotFocused()`, `onNodeWithTag(FORMAT_TOOLBAR_TAG).assertDoesNotExist()` after the IME hides | ✅ PASS with accepted SPEC_DEVIATION (focus proxy, `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt:96`). The IME → clearFocus bridge (`EditorScreen.kt:140-147`) is now tested, M18 killed. Real-device IME is covered by UAT |
| EDIT-02 AC9: Negrito wraps selection | `**…**` | `editor/FormatActionsTest.kt:20,26`; `ui/editor/EditorScreenTest.kt:250,252` | ✅ PASS |
| EDIT-02 AC10: Negrito no selection → `****`, cursor middle | cursor +2 | `editor/FormatActionsTest.kt:32-33` | ✅ PASS |
| EDIT-02 AC11: Título cycle | full cycle | `editor/FormatActionsTest.kt:54-60` | ✅ PASS |
| EDIT-02 AC12: Lista/Tarefa at line start | line-start insert | `editor/FormatActionsTest.kt:79-80,86-87`; `ui/editor/EditorScreenTest.kt:270-272` | ✅ PASS |
| EDIT-02 AC13: Tag → `#` at cursor | `#` at cursor | `editor/FormatActionsTest.kt:99-100,106` | ✅ PASS |
| EDIT-03 AC14: Enter continues marker | `- ` / `- [ ] ` | `editor/ListContinuationTest.kt:21,27,33,40`; `ui/editor/EditorScreenTest.kt:324,328` | ✅ PASS |
| EDIT-03 AC15: Enter on marker-only line removes it | removed | `editor/ListContinuationTest.kt:46-48,54`; `ui/editor/EditorScreenTest.kt:330,333` | ✅ PASS (M6 killed, iteration 1) |

### P2: Tema do sistema (TEMA-01)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| TEMA-01 AC1: light → Papel | `#FBFAF7`/`#1F2026`/`#3F5BD9` | `ui/theme/ThemeTest.kt:40-42` | ✅ PASS |
| TEMA-01 AC2: dark → Noite | `#1C1D21`/`#E8E8EA`/`#8FA2FF` | `ui/theme/ThemeTest.kt:51-53` | ✅ PASS |
| TEMA-01 AC3: system mode changes with app open → switch theme, keep text | dark bg after recreate, text unchanged, same note | `ui/editor/ThemeChangeTest.kt:66` - `assertEquals(Color(0xFFFBFAF7), editorBackground())`; `:72` - `assertTextEquals("Viagem\nmalas")`; `:73` - `assertEquals(Color(0xFF1C1D21), editorBackground())`; `:79-80` - `listOf("Viagem.md")`, `"Viagem\nmalas e mapa"` | ✅ PASS (M22, M23, M24 killed) |
| TEMA-01 AC4: Inter in UI, Literata in note text | both families | `ui/theme/ThemeTest.kt:43,54` + `ui/notes/NotesScreenTest.kt:83` - `assertEquals(InterFamily, …fontFamily)`; `ui/editor/EditorScreenTest.kt:190` - `assertEquals(LiterataFamily, fieldLayout().layoutInput.style.fontFamily)`; `ui/trash/TrashNoteScreenTest.kt:77` | ✅ PASS (M19 killed) |

**Status**: ✅ All ACs covered. 55/55 match the spec outcome with evidence. No spec-precision gaps remain; the NOTA-05 AC9 format is now defined in spec.md. Two documented SPEC_DEVIATIONs are accepted.

---

## Edge Cases

- [x] Empty `.md` → "Sem título": `data/NoteFileStoreTest.kt:61-62`, `domain/NoteTest.kt:11`
- [x] Invalid UTF-8 → `�`, not rewritten until edited: `data/NoteFileStoreTest.kt:80-81`; `ui/editor/EditorViewModelTest.kt:181,185,190`
- [x] File deleted while open → recreated: `data/NoteRepositoryTest.kt:161-162`; `data/NoteFileStoreTest.kt:117`
- [x] Title > 100 chars → cut at 100: `domain/FileNamesTest.kt:40` (M12 killed, iteration 1)
- [x] Repeated quick save → one file, final content: `ui/editor/EditorViewModelTest.kt:118-119`; `data/NoteRepositoryTest.kt:112-114`

---

## Discrimination Sensor (iteration 2)

Scratch: `git worktree add …/scratchpad/verify-wt2 HEAD` (`1b3d4ab`) + `local.properties`. Each mutant was applied alone by exact single-occurrence string replace. The targeted test classes then ran with `./gradlew :app:testDebugUnitTest --rerun --tests …`, and the file was restored with `git checkout`. Every kill was a test assertion failure, not a compile error. The failing test was named in each case; for M22, M23 and M24 the assertion message was read from the JUnit XML. The worktree was removed with `--force`, followed by `git worktree prune`. The real tree's `git status --porcelain` matched the pre-sensor baseline (untracked `.specs/LESSONS.md`, `.specs/lessons.json`, `.specs/features/notas-nucleo/validation.md`).

| Mutation | File:line | Description | Killed? |
| -------- | --------- | ----------- | ------- |
| M11 (re-run) | `app/src/main/java/dev/thoughtsky/app/domain/TagParser.kt:22` | Removed inline-code masking `.replace(INLINE_CODE, ::blank)` | ✅ Killed: `tagAfterSpaceInsideInlineCodeIsIgnored`, `rangesSkipTagAfterSpaceInsideInlineCode`, `MarkdownHighlighterTest.tagAfterSpaceInsideInlineCodeHasNoTagStyle` |
| M17 | `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt:135` | Removed `keyboard?.show()` on new note | ✅ Killed: `newNoteOpensTheKeyboard` |
| M18 | `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt:145` | Removed `focusManager.clearFocus()` when IME hides | ✅ Killed: `toolbarHidesWhenKeyboardCloses` |
| M19 | `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt:178` | Editor text `LiterataFamily` → `FontFamily.Default` | ✅ Killed: `noteTextUsesLiterata` |
| M20 | `app/src/main/java/dev/thoughtsky/app/ui/notes/RelativeDate.kt:24` | Off-by-one `days < 7` → `days <= 7` | ✅ Killed: `sevenDaysTurnIntoTheDate` |
| M21 | `app/src/main/java/dev/thoughtsky/app/ui/notes/RelativeDate.kt:21` | Off-by-one `minutes < 60` → `minutes <= 60` | ✅ Killed: `sixtyMinutesTurnIntoHours` |
| M22 | `app/src/main/java/dev/thoughtsky/app/ui/AppNavHost.kt:112` | Editor ViewModel via `remember {}` instead of `viewModel {}` (does not survive recreate) | ✅ Killed: `ThemeChangeTest` - expected `[Viagem.md]` but was `[Viagem 2.md, Viagem.md]` |
| M23 | `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt:106` | Field state `rememberSaveable` → `remember` | ✅ Killed: `ThemeChangeTest` - expected `[Viagem.md]` but was `[e mapaViagem.md]` (cursor lost on recreate) |
| M24 | `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt:150` | Editor `containerColor` pinned to `PapelColors.background` (ignores theme switch) | ✅ Killed: `ThemeChangeTest` - expected Noite `#1C1D21` but was `#FBFAF7` |

**Sensor depth**: expanded (re-run of the iteration-1 survivor plus 8 new behavior-level mutants on every newly covered behavior). Iteration 1: 15/16 killed (M1–M16, `validation.md` history).
**Result**: 9/9 killed. PASS ✅

---

## Code Quality

| Principle | Status |
| --------- | ------ |
| Minimum code | ✅ (fixes are test/spec-only, plus one KDoc line) |
| Surgical changes | ✅ (`TestApp.launch` gained an optional `keyboard` param; existing callers unchanged) |
| No scope creep | ✅ |
| Matches patterns | ✅ (reuses `fieldLayout()` / `GetTextLayoutResult`, `TestApp`, Robolectric NATIVE graphics) |
| Spec-anchored outcome check (asserted values match spec) | ✅ |
| Per-layer Coverage Expectation met | ✅ |
| Every test maps to a spec requirement | ✅ (every new test carries an AC comment) |
| Documented guidelines followed | none (tasks.md: "Guidelines found: none - strong defaults applied") |

Deviation notes:
1. Swipe reveal instead of `SwipeToDismissBox` matches LIX-01 AC1. Accepted.
2. Toolbar uses focus as the IME proxy. The IME-hide → clearFocus bridge is now tested with simulated insets. Accepted; confirm on a real device in UAT.
3. Robolectric SDK 35 + `TestThoughtskyApplication` is test infrastructure only. Accepted.
4. Minor (non-blocking): `toggleBold`/`toggleItalic` only wrap/insert, which is all the spec requires. The names overstate the behavior.

---

## Gate Check

- **Gate command**: `./gradlew :app:testDebugUnitTest --rerun :app:lintDebug :app:assembleDebug` (Build gate from tasks.md, test task forced)
- **Result**: BUILD SUCCESSFUL, exit 0. 197 passed, 0 failed, 0 errors, 0 skipped (23 test classes; result XMLs freshly written). Lint: 0 errors, 12 warnings (same as iteration 1). `app-debug.apk` assembled.
- **Test count before feature**: 1 (`MainActivitySmokeTest`)
- **Test count at iteration 1**: 184
- **Test count after feature**: 197
- **Delta**: +196 overall; +13 this round (TagParser 2, MarkdownHighlighter 1, EditorScreen 3, ThemeChange 1, NotesScreen 1, TrashNoteScreen 1, RelativeDate 4). No tests removed or weakened.
- **Skipped tests**: none
- **Failures**: none

---

## Fix Plans

None. No blocking issues remain.

---

## Requirement Traceability Update

| Requirement | Previous Status | New Status |
| ----------- | --------------- | ---------- |
| NOTA-01 | Implementing | ✅ Verified |
| NOTA-02 | Implementing | ✅ Verified |
| NOTA-03 | Implementing | ✅ Verified |
| NOTA-04 | Implementing | ✅ Verified |
| NOTA-05 | Implementing | ✅ Verified |
| PASTA-01 | Implementing | ✅ Verified |
| PASTA-02 | Implementing | ✅ Verified |
| TAG-01 | Implementing | ✅ Verified |
| TAG-02 | Implementing | ✅ Verified |
| TAG-03 | Implementing | ✅ Verified |
| LIX-01 | Implementing | ✅ Verified |
| LIX-02 | Implementing | ✅ Verified |
| EDIT-01 | Implementing | ✅ Verified |
| EDIT-02 | Implementing | ✅ Verified (accepted SPEC_DEVIATION: focus proxy for IME; device UAT) |
| EDIT-03 | Implementing | ✅ Verified |
| TEMA-01 | Implementing | ✅ Verified |

(The verifier does not edit spec.md. The orchestrator should apply these statuses.)

---

## Summary

**Overall**: ✅ Ready

**Spec-anchored check**: 55/55 ACs and 5/5 edge cases match the spec outcome with `file:line` evidence. 0 spec-precision gaps.
**Sensor**: 9/9 mutations killed this round (M11 re-run + M17–M24)
**Gate**: 197 passed, 0 failed, 0 skipped; lint 0 errors; assemble OK

**What works**: the whole P1 core and the P2 editor and theme. All five gaps from iteration 1 are closed with discriminating tests.

**Issues found**: none blocking.

**Next steps**: interactive UAT on the device (real IME show/hide with the toolbar, real system dark-mode switch), then mark the feature done.
