# Busca Validation

**Date**: 2026-11-19
**Spec**: `.specs/features/busca/spec.md`
**Diff range**: `2dff3e3..ef9544e` on `main` (11 commits, `6cd8cfc` → `ef9544e`; 29 files, +2387/-51)
**Verifier**: independent sub-agent (author ≠ verifier), first verification

## Validation: busca - PASS ✅

**Result**: PASS. Every acceptance criterion and edge case has a `file:line` assertion that matches the spec outcome. The build gate is green, with tests forced to re-run (448 tests, 0 failed). The sensor killed 23 of 24 mutants. The one survivor (M03) is a proven equivalent mutant. No path was found that shows or matches the body text of a locked note. Four spec-precision gaps and one accepted SPEC_DEVIATION are flagged below. None of them blocks the feature, but G1 needs a decision from the user.

---

## Task Completion

| Task | Status | Notes |
| ---- | ------ | ----- |
| T1–T5 (domain) | ✅ Done | Commits `6cd8cfc`, `dccb1fc`, `666b56f`, `e0bb242`, `38d07af` |
| T6 (ViewModel) | ✅ Done | `9045a0b` |
| T7–T11 (screens) | ✅ Done | `0f7fa97`, `85569fb`, `6f528f8`, `0215662`, `ef9544e` |
| T11 | ✅ Done (with deviation) | The "# @" bar is gated on field focus, not on IME visibility. `SPEC_DEVIATION` at `app/src/main/java/dev/thoughtsky/app/ui/search/SearchScreen.kt:68`. Accepted. It is the same trade-off as the editor (L-006), and the real IME needs a device check |

---

## Spec-Anchored Acceptance Criteria

Test paths are relative to `app/src/test/java/dev/thoughtsky/app/`. Source paths start with `app/src/main/...`. Line numbers were taken from `ef9544e`.

### P1: Abrir e fechar (SRCH-01)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 round magnifier "Buscar" at the right of the title | Circular button, description "Buscar", to the right of the title | `ui/search/SearchScreenTest.kt:63` `onNodeWithContentDescription("Buscar").assertIsDisplayed()`; `:64` `magnifier.left >= title.right`; `:65` vertically overlaps the title; `:66` `assertEquals(magnifier.width, magnifier.height, 0.5f)` | ✅ PASS |
| AC2 tapping opens search, sliding, field focused, keyboard open | Route SEARCH, field focused, `show()` requested | `SearchScreenTest.kt:76` `assertEquals(Routes.SEARCH, app.route)`; `:77` `assertIsFocused()`; `:79` `assertEquals(1, keyboard.shows)`. The slide comes from the NavHost-level `AppTransitions` (`app/src/main/java/dev/thoughtsky/app/ui/AppNavHost.kt:73-76`), which `ui/AppTransitionsTest.kt:83` covers generically | ✅ PASS (no search-route-specific slide assertion, see G3) |
| AC3 Cancelar / back return to the list | Route NOTES | `SearchScreenTest.kt:89` (Cancelar) and `:98` (back) `assertEquals(Routes.NOTES, app.route)` | ✅ PASS |
| AC4 reopening starts empty | Field "" | `SearchScreenTest.kt:111` and `:117` `field().assertTextEquals("")` after Cancelar and after back | ✅ PASS |

### P1: Buscar (SRCH-02/03/04)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 every typed word, in title or text, on each keystroke | AND of words, title OR body | `domain/SearchTest.kt:31` `listOf("Both.md")` for "time sexta"; `:41` title and body hits; `ui/search/SearchViewModelTest.kt:74-82` each `setQuery` recomputes | ✅ PASS (M04 killed) |
| AC2 ignores case and accents | "reuniao" finds "Reunião" and "REUNIÃO" | `domain/FoldTest.kt:11-13`; `domain/SearchTest.kt:48-49` `listOf("A.md","B.md","C.md")` for "reuniao" and "REUNIÃO"; `ui/search/SearchResultsTest.kt:78-79` | ✅ PASS (M01, M02 killed) |
| AC3 pinned first, then newest | Order D,A (pinned by date) then B,E,C | `domain/SearchTest.kt:176` `listOf("D.md","A.md","B.md","E.md","C.md")`; `SearchResultsTest.kt:93`; `SearchViewModelTest.kt:141` | ✅ PASS |
| AC4 "1 nota" / "N notas" | Exact strings | `SearchResultsTest.kt:78` `"1 nota"`; `:92` `"2 notas"`; `ui/search/SearchFiltersTest.kt:97` `"3 notas"` | ✅ PASS (M16 killed) |
| AC5 snippet: ≤2 lines, no markdown, starts shortly before the first hit | Design: ≤30 chars before, at a word start, "…" when cut, ≤200 chars; UI `maxLines = 2` | `domain/SearchSnippetTest.kt:18` `"…bbbbbb cccccc dddddd eeeeee obsidian fim"`; `:25` uncut; `:33` earliest of any word; `:41` `"Seção usar obsidian hoje"`; `:50` length 200 | ✅ PASS (M10, M11 killed). ⚠️ "pouco antes" is precise only in design.md (G4). `maxLines = 2` (`SearchResults.kt:127`) is not asserted |
| AC6 title-only hit shows the normal preview | `previewOf`, no snippet ranges | `SearchSnippetTest.kt:59-60` `"nada aqui item"`, `emptyList()`; `SearchResultsTest.kt:115` no spans | ✅ PASS (M22 killed) |
| AC7 accent fill behind every occurrence, title and snippet | `SpanStyle(background = accent@0.35)` on each range | `SearchResultsTest.kt:103` two spans `7..14`, `20..27` with `SpanStyle(background = fill)`; `:105` title span; `SearchSnippetTest.kt:79-81`, `:96-97` (accented original) | ✅ PASS (M12, M13 killed) |
| AC8 tapping a result opens it in the editor | Route EDITOR, file = that note | `SearchResultsTest.kt:135-136` `Routes.EDITOR`, `"Plugins.md"` | ✅ PASS |
| AC9 empty or spaces → hint, no results | "Busque no título e no texto das notas", 0 rows | `SearchScreenTest.kt:127-128`, `:131-132` (spaces); `domain/SearchTest.kt:152-153`; `SearchViewModelTest.kt:93` | ✅ PASS (M14 killed) |
| AC10 nothing matches → "Nenhuma nota encontrada" | Exact string, no list | `SearchResultsTest.kt:123-124` | ✅ PASS (M15 killed) |
| AC11 trash excluded | A trashed note containing the word never shows | `SearchResultsTest.kt:159-161`, `:165`; `SearchViewModelTest.kt:170`, `:182-184` | ✅ PASS (M19 killed) |

### P1: Notas bloqueadas (SRCH-05)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 locked note is searched by title only | A body word finds nothing; the same input matches when unlocked (L-001) | `domain/SearchTest.kt:57-58` (locked → empty, unlocked → hit); `:60` title word + body word → empty; `ui/search/LockedSearchTest.kt:74-75` "cofre" → "Nenhuma nota encontrada", 0 secret nodes; `:83-84` shared word → only the unlocked note; `SearchViewModelTest.kt:154` locking while open stops the match | ✅ PASS (M05 killed). ⚠️ G1: tags and open tasks come from the body |
| AC2 title hit shows lock + "Nota bloqueada" instead of snippet | Row texts `["Senhas","Nota bloqueada"]`, lock description, no body text | `LockedSearchTest.kt:93-95`; domain `SearchSnippetTest.kt:104-105` snippet `""`; under "Só títulos" `SearchFiltersTest.kt:126-127` | ✅ PASS (M20, M21 killed) |
| AC3 tap asks auth before opening; cancel stays on search | Prompt shown; success → editor; cancel → SEARCH, nothing shown | `LockedSearchTest.kt:118-121` (success); `:133-137` (cancel: prompt, `Routes.SEARCH`, no editor, placeholder kept); `:149-152` (no credential); `:166-168` (back re-locks) | ✅ PASS (M17, M18 killed) |

### P2: Filtros (SRCH-06)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 chips Tudo / Só títulos / Tarefas below the field, Tudo active | 3 chips, Tudo selected, below the field | `SearchFiltersTest.kt:74-77` | ✅ PASS |
| AC2 tap activates one, deactivates others, re-searches | Exactly one selected; results change | `SearchFiltersTest.kt:84-89`; `:98-100`; `SearchViewModelTest.kt:106-114` | ✅ PASS |
| AC3 Só títulos matches only titles | Body-only note excluded | `domain/SearchTest.kt:79`; `SearchFiltersTest.kt:99` `listOf("Obsidian")` | ✅ PASS (M06 killed) |
| AC4 Tarefas → only open `- [ ] ` | Done/no-task excluded | `domain/SearchTest.kt:88-89`; `SearchFiltersTest.kt:115` | ✅ PASS (M07 killed) |

### P2: Atalhos (SRCH-07/08)

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --------- | -------------------- | ----------------------- | ------ |
| AC1 `#tag` restricts to the tag and its subtags, not matched as text | Tag + `tag/sub`, not `tagnovas`, not plain word | `domain/SearchTest.kt:100-101`; `domain/SearchQueryTest.kt:29-31`; `SearchToolbarTest.kt:115-116` | ✅ PASS (M08 killed) |
| AC2 the four `@` act like drawer categories | today / open task / pinned / locked | `domain/SearchTest.kt:115`, `:122`, `:128`, `:134`; `SearchQueryTest.kt:38-45` (case and accents); `SearchViewModelTest.kt:204` (injected clock) | ✅ PASS (M09, M24 killed) |
| AC3 other `@x` is plain text | Word `@outro` | `SearchQueryTest.kt:51`; `SearchToolbarTest.kt:168` | ✅ PASS |
| AC4 bar with "#" and "@" above the keyboard inserts at the cursor | Bar shown while the IME is open | `SearchToolbarTest.kt:81-86` (bar shown, below chips); `:94`, `:98`, `:102` insert at cursor | ✅ PASS with accepted SPEC_DEVIATION (focus proxy; device check) |
| AC5 `#` term → matching tags; tap completes with tag + space | Prefix-filtered, alphabetical; `"#ideias "` | `domain/SearchSuggestionsTest.kt:15-20`; `:68`; `SearchToolbarTest.kt:111`, `:114` | ✅ PASS (M23 killed) |
| AC6 `@` term → matching options; tap completes + space | `@fix` → `@fixadas`; `"@fixadas "` | `SearchSuggestionsTest.kt:35-41`; `SearchToolbarTest.kt:128-132`, `:140` | ✅ PASS |
| AC7 shortcuts only → every note that passes | `#ideias` alone lists all with the tag, in list order | `domain/SearchTest.kt:144-145`; `SearchSnippetTest.kt:113-115` | ✅ PASS |

**Status**: ✅ All ACs covered; ⚠️ 4 spec-precision gaps flagged (G1–G4).

---

## Edge Cases

- [x] Repeated word → every visible occurrence highlighted: `domain/SearchSnippetTest.kt:79-81`, `ui/search/SearchResultsTest.kt:103` (M13 killed)
- [x] Regex characters are literal: `domain/SearchTest.kt:161-162` (`indexOf`, no regex in `Search.kt`)
- [x] Unknown `#tag` → "Nenhuma nota encontrada": `domain/SearchTest.kt:107`, `ui/search/SearchToolbarTest.kt:159`
- [x] Note edited, pinned, locked or trashed while search is open → results reflect it: `ui/search/SearchViewModelTest.kt:127-128`, `:141`, `:154`, `:170`; return from editor `SearchResultsTest.kt:148-150`
- [x] Text > 1 MB stays responsive (off the main thread): `SearchViewModelTest.kt:216-218` shows the result is computed only on the injected dispatcher. Production uses `Dispatchers.Default` (`app/src/main/java/dev/thoughtsky/app/AppContainer.kt:27`) with `mapLatest`. This is a proxy: real responsiveness needs a device check

---

## Lock-Leak Probe (L-008 / L-011)

I traced every path where a locked note's body could be rendered or matched:

| Path | Finding |
| ---- | ------- |
| Word matching | `app/src/main/java/dev/thoughtsky/app/domain/Search.kt:100` sets `body = null` for a locked note, so only the folded title is checked. ✅ |
| Snippet / snippet ranges | `Search.kt:46` returns before `plainBodyOf` for a locked note (empty snippet, no ranges). ✅ |
| UI row | `app/src/main/java/dev/thoughtsky/app/ui/search/SearchResults.kt:118-120` shows `LOCKED_PREVIEW` from `hit.locked`. It is a second, independent guard (M21 killed). The accessibility text is the lock description + title + "Nota bloqueada" + date (`LockedSearchTest.kt:93-94`). ✅ |
| Title highlights | Computed on the title only. The title is searchable by spec. ✅ |
| Count | Counts title-matched hits only. ✅ |
| "Só títulos" filter | The locked branch runs before the TITLES branch (`Search.kt:46-47`). Tested at `SearchFiltersTest.kt:126-127`. ✅ |
| Open from results | Uses the shared `openWithUnlock` (`app/src/main/java/dev/thoughtsky/app/ui/OpenWithUnlock.kt:23-38`) and ignores `LockSession`, so every open asks for auth. The editor's own gate (`EditorScreen.kt:109`) is a second guard. Both copies are tested (L-011): search `LockedSearchTest.kt:118-137`, list `ui/notes/LockFromListTest` (in the sensor's test set, M18 killed). ✅ |
| `#tag`, `@tarefas`, "Tarefas" chip | ⚠️ These filter locked notes by data derived from the **body** (tags and `- [ ] ` lines). They expose one bit each (has tag X / has an open task), never the text. This is identical to the drawer's Tag and Tarefas categories (`NotesViewModel.kt:163-164`). See G1 |
| `#` suggestions | ⚠️ The tag list is `buildTagTree(all notes)` (`SearchViewModel.kt:61`), so tag names written in locked bodies are suggested. The drawer already shows the same tree (`NotesViewModel.kt:74`). See G1 |
| Trash | Not searched (out of scope). `TrashScreen.kt:69-80` keeps its own unlock copy, which predates this diff and is not touched by it |

No path renders or matches the free text of a locked note.

---

## Discrimination Sensor

Expanded tier. Each mutant ran alone in a scratch worktree (`git worktree add …/scratchpad/verify-busca HEAD`). The tests run were `dev.thoughtsky.app.domain.*`, `dev.thoughtsky.app.ui.search.*` and `ui.notes.LockFromListTest` with `--rerun`. Unmutated baseline: exit 0. The non-trivial mutants were confirmed to compile, so every kill is a test failure, not a compile error.

| # | File:line (main) | Mutation | Killed? |
| - | ---------------- | -------- | ------- |
| M01 | `domain/Fold.kt:22` | No accent folding (`c.lowercaseChar()`) | ✅ Killed |
| M02 | `domain/Fold.kt:22` | No lowercasing | ✅ Killed |
| M03 | `domain/Fold.kt:20` | Surrogate guard removed | ⚪ Survived, **equivalent**: for all 2048 surrogates, NFD+strip+lowercase returns the char unchanged (checked on JDK 17, diff=0) |
| M04 | `domain/Search.kt:101` | `words.all` → `words.any` (AND→OR) | ✅ Killed |
| M05 | `domain/Search.kt:100` | Locked body is matched | ✅ Killed |
| M06 | `domain/Search.kt:100` | TITLES filter matches body | ✅ Killed |
| M07 | `domain/Search.kt:96` | TASKS filter ignored | ✅ Killed |
| M08 | `domain/Search.kt:97` | `#tag` exact only (no subtags) | ✅ Killed |
| M09 | `domain/SearchQuery.kt:10` | `@fixadas` → LOCKED scope | ✅ Killed |
| M10 | `domain/Search.kt:63` | Snippet not moved to a word start | ✅ Killed |
| M11 | `domain/Search.kt:53` | No "…" ellipsis | ✅ Killed |
| M12 | `domain/Search.kt:55` | Snippet ranges ignore the ellipsis offset | ✅ Killed |
| M13 | `domain/Search.kt:72` | Only the first occurrence highlighted | ✅ Killed |
| M14 | `domain/Search.kt:37` | Empty query lists every note | ✅ Killed |
| M15 | `ui/search/SearchResults.kt:65` | "Nenhuma nota encontrada" removed | ✅ Killed |
| M16 | `ui/search/SearchResults.kt:48` | Count always plural | ✅ Killed |
| M17 | `ui/search/SearchScreen.kt:89` | Search opens a locked note without auth | ✅ Killed |
| M18 | `ui/OpenWithUnlock.kt:33` | Cancelled auth still opens (shared guard) | ✅ Killed |
| M19 | `ui/search/SearchViewModel.kt:53` | Trash notes included | ✅ Killed |
| M20 | `domain/Search.kt:46` | Locked hit gets a body snippet | ✅ Killed |
| M21 | `ui/search/SearchResults.kt:118` | UI drops the "Nota bloqueada" placeholder | ✅ Killed |
| M22 | `domain/Search.kt:47` | TITLES shows a highlighted body snippet | ✅ Killed |
| M23 | `domain/SearchSuggestions.kt:34` | Completion without the trailing space | ✅ Killed |
| M24 | `domain/SearchQuery.kt:39` | `@` shortcuts parsed as words | ✅ Killed |

**Sensor depth**: expanded (24 manual mutants)
**Result**: 23/23 non-equivalent killed (24 injected, 23 killed, 1 survived as an equivalent) - PASS ✅
**Isolation**: worktree removed with `--force` and pruned. The real tree's `git status --porcelain` equalled the empty pre-sensor baseline. The tree was compared before this report was written.

---

## Code Quality

| Principle | Status |
| --------- | ------ |
| Minimum code | ✅ Pure domain functions; one ViewModel; `plainBodyOf` was extracted from `previewOf` without changing its behaviour |
| Surgical changes | ✅ `NotesScreen` was changed only for the magnifier and the shared `openWithUnlock` |
| No scope creep | ✅ "Limpar" and the results scrolling to the top are both in design.md (Layout). Keeping the text through an editor round-trip does not conflict with "não guarda o texto ao sair", because reopening starts empty (tested) |
| Matches patterns | ✅ `CircleIconButton`, `TestApp`, fake keyboard, `FakeAuthenticator` |
| Spec-anchored outcome check | ✅ Asserted strings and values match the spec (exact messages, counts, ranges, routes) |
| Per-layer coverage | ✅ Domain 1:1 with ACs; ViewModel covers every transition; screens cover happy, empty and cancel/error paths |
| Every test maps to a requirement | ✅ Each test carries an SRCH/AC, edge-case, or design comment |
| Documented guidelines | none - strong defaults applied (as tasks.md states) |

---

## Gate Check

- **Gate command**: `./gradlew :app:testDebugUnitTest --rerun :app:lintDebug :app:assembleDebug` (JDK 17.0.20.1)
- **Result**: BUILD SUCCESSFUL, exit 0. 448 passed, 0 failed, 0 errors, 0 skipped. The XML results are fresh from this run
- **Lint**: 0 errors, 16 warnings. None are in files this feature added
- **Assemble**: `app/build/outputs/apk/debug/app-debug.apk` built
- **Test count before feature**: 356 (tasks.md Test Coverage Matrix)
- **Test count after feature**: 448
- **Delta**: +92. This equals the tests in the 11 new Fold/Search*/ui.search test classes, so no older test was removed
- **Skipped tests**: none
- **Failures**: none

---

## Spec-Precision Gaps and Notes

### G1 (⚠️ needs a decision from the user): locked notes vs body-derived filters

- **Where**: `app/src/main/java/dev/thoughtsky/app/domain/Search.kt:96-98` (TASKS chip, `#tag`, `@tarefas`) and `ui/search/SearchViewModel.kt:61` (tag suggestions)
- **Conflict**: SRCH-05 AC1 says a locked note is searched "só pelo título, nunca pelo texto". SRCH-07 AC2 says `@` behaves "como a categoria da gaveta", and SRCH-06 AC4 says "Tarefas" lists notes with an open task. The implementation follows the drawer. A locked note can appear for `#segredo` / `@tarefas` / "Tarefas", and its tag names appear in `#` suggestions. The text itself is never shown (`LockedSearchTest.kt:103-107`).
- **Recommendation**: Have the user confirm one of two options. Either record it in spec Assumptions ("restrições de tag/tarefa seguem a gaveta e valem para notas bloqueadas"), or exclude locked notes from tag/task restrictions in the search **and** the drawer together (L-008: one rule on every screen).

### G2 (accepted SPEC_DEVIATION): bar on focus, not on IME visibility (SRCH-08 AC4)

- `SearchScreen.kt:68`. Accepted, for the same reason as the editor. On a device, check that hiding the keyboard with the field still focused does not leave the bar floating at the bottom.

### G3 (minor): slide transition not asserted for the search route (SRCH-01 AC2)

- The slide is inherited from the NavHost defaults, but no test opens SEARCH and checks the slide. Optional fix: add a SEARCH case to `ui/AppTransitionsTest.kt`, or keep it as a UAT item.

### G4 (minor): snippet start "pouco antes" and 200-char cap are only in design.md (SRCH-03 AC5)

- The tests pin the design values (≤30 chars, word start, "…", 200). The spec wording is imprecise. Optional fix: copy the numbers into the spec's Assumptions row "Trecho do resultado".

### Other notes (no action required)

- A lone `#` is ignored (`SearchQuery.kt:38`), so the field shows "Nenhuma nota encontrada" instead of the empty-search hint. The spec does not cover this case.
- `#tag` matching ignores case but not accents (`TagTree.kt matchesTag`), while suggestions ignore both. Typing `#idéias` by hand will not find `#ideias`, even though `#IDÉ` suggests `#Ideias`. This is minor and does not contradict the spec.
- The highlight is accent at 35% alpha (`SearchResults.kt:45`), as design.md specifies. The contrast on a device is a UAT item.
- `spec.md` Traceability still says "Coverage: 8 total, 0 mapped" and the status column says "Implementing". The orchestrator should update both (see below).

---

## Requirement Traceability Update

| Requirement | Previous Status | New Status |
| ----------- | --------------- | ---------- |
| SRCH-01 | Implementing | ✅ Verified |
| SRCH-02 | Implementing | ✅ Verified |
| SRCH-03 | Implementing | ✅ Verified |
| SRCH-04 | Implementing | ✅ Verified |
| SRCH-05 | Implementing | ✅ Verified (G1 decision pending) |
| SRCH-06 | Implementing | ✅ Verified |
| SRCH-07 | Implementing | ✅ Verified |
| SRCH-08 | Implementing | ✅ Verified (SPEC_DEVIATION, device check) |

---

## Interactive UAT / On-Device Checks (not performed by the Verifier)

1. The keyboard really opens on entering search, and the "# @" bar sits right above it. Hide the IME with the back gesture: the bar should not linger (G2).
2. Search slides in from the right and back slides out (G3).
3. The highlight colour (accent 35%) is readable in the light and dark themes.
4. Typing stays smooth on a note > 1 MB.
5. Biometric/PIN prompt from a locked result. Cancelling stays on search.

---

## Summary

**Overall**: ✅ Ready (G1 needs the user's confirmation)

**Spec-anchored check**: 29/29 ACs + 5/5 edge cases matched the spec outcome; 4 spec-precision gaps flagged (G1–G4)
**Sensor**: 24 injected, 23 killed, 1 equivalent survivor
**Gate**: 448 passed, 0 failed; lint 0 errors; APK assembled

**What works**: accent/case-insensitive AND search, ordering, count, snippet and highlights, empty and no-result states, trash exclusion, locked-note protection (domain and UI double guard, shared unlock tested in both screens), chips, `#`/`@` shortcuts and suggestions.

**Issues found**: none blocking. G1 is a spec conflict for the user to resolve.

**Next steps**: The orchestrator marks SRCH-01..08 Verified in spec.md, asks the user about G1, and runs the on-device checks.
