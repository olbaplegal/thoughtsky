# Markdown Vivo (markdown-vivo) Validation

**Date**: 2026-11-20
**Spec**: `.specs/features/markdown-vivo/spec.md` (LIVE-01..03) + rewritten GER-03 in `.specs/features/configuracoes/spec.md`
**Diff range**: `26d1d4e..5be1aa9` on `main` (feature `26d1d4e..76afd08`, fixes `76afd08..5be1aa9`: `cfbfe82`, `77268cd`, `5be1aa9`)
**Verifier**: independent sub-agent (author ≠ verifier), iteration 2 of max 3

## Validation: markdown-vivo - PASS ✅

**Result**: PASS. Every iteration-1 gap is closed with evidence. The gate is green (722 tests, 0 failed, lint 0 errors, APK built). The sensor killed 8 of 8 mutants, including M13, which survived iteration 1. The only open items are the ripple visuals and the real-font width, which go to the device check (coordinator decision, as in iteration 1).

---

## Iteration 2

### Previous gaps, re-checked (evidence-or-zero)

| # | Iteration-1 gap | Fix | Evidence | Status |
| - | --------------- | --- | -------- | ------ |
| 1 | M13 survived: dropping `&& focused` at `EditorScreen.kt:171` was not caught (LIVE-01 AC1, success criterion "fora de foco, nenhum símbolo") | `cfbfe82` adds the UI test `symbolsHideWhenTheEditorLosesFocus` | `app/src/test/java/dev/thoughtsky/app/ui/editor/EditorSettingsTest.kt:252` `width(open) > 1f && width(close) > 1f` (shown while focused, cursor inside). `:255` `assertIsNotFocused()` after the IME closes. `:257` `width(it) < 0.5f` for `open, open+1, close, close+1`. M13 is now killed by this test on the full suite, and so are N4/N5 (the focus-loss wiring) | ✅ Closed |
| 2 | Spec-precision gap: do stored `hideMarkdown` values migrate on upgrade? | spec.md Assumptions row "Aparelhos que já salvaram a opção": keep the stored value, and the new default applies only when nothing is stored (confirmed y). `77268cd` adds the tests | `app/src/test/java/dev/thoughtsky/app/data/SettingsStoreTest.kt:100` `assertFalse(store.settings.value.hideMarkdown)` with `false` stored by an earlier version. `:102` same after `update { fontSize = 20 }` (the rewrite-all-keys path). `:109` `assertTrue(...hideMarkdown)` with nothing stored. Code: `Settings.kt:110` reads the stored value, falling back to the default. `SettingsStore.kt:44-51` writes it back. N1, N2 and M12 are killed | ✅ Closed |
| 3 | Minor: `<u>` opened with a space after it, unlike the other openings | `5be1aa9`: `UNDERLINE_OPEN = <u>(?=\S)` | `app/src/test/java/dev/thoughtsky/app/editor/OpenMarkupTest.kt:116`: `"a <u>"` and `"a <u> b"` are added to `notOpenings`, which asserts no weight, style, decoration, font family or background at any index. N3 (revert to `(?=[^\n])`) is killed | ✅ Closed |

### Spot-check: the rest still holds

`git diff 76afd08 5be1aa9` touches only `spec.md` (+1 Assumptions row), `MarkdownHighlighter.kt` (1 regex), and three test files (+3 tests, 1 list extended). No test was removed or weakened. The highlighter's visibility rule (`MarkdownHighlighter.kt:91`), the settings defaults and the pill layout are unchanged since iteration 1, so the iteration-1 AC evidence below still applies. The earlier high-value mutants M1 (closing border exclusive) and M12 (default off) were re-run and are still killed.

### Spec-Anchored Acceptance Criteria (current)

Test paths are relative to `app/src/test/java/dev/thoughtsky/app/`.

| Criterion | `file:line` + assertion | Result |
| --------- | ----------------------- | ------ |
| LIVE-01 AC1: closed markup without the cursor, or not focused → no color, no width | `editor/HideSyntaxTest.kt:56-61` (`assertHidden`: Transparent / 0.01.sp / 0.sp). Unfocused wiring: `ui/editor/EditorSettingsTest.kt:255-257` | ✅ PASS (M13, N4, N5 killed) |
| LIVE-01 AC2: cursor in the markup, borders inclusive → syntax color | `editor/HideSyntaxTest.kt:68-73`; `ui/editor/EditorSettingsTest.kt:218` | ✅ PASS (M1 killed) |
| LIVE-01 AC3: leaving hides again | `editor/HideSyntaxTest.kt:80-84`, `:95-98` | ✅ PASS |
| LIVE-01 AC4: heading `#` only on its line | `editor/HideSyntaxTest.kt:112-122` | ✅ PASS |
| LIVE-01 AC5: tag `#` always shown | `editor/HideSyntaxTest.kt:127-132` | ✅ PASS |
| LIVE-01 AC6: on by default (fresh install); stored value kept; off → all shown | `domain/SettingsTest.kt:35`; `data/SettingsStoreTest.kt:100`, `:102`, `:109`; `editor/HideSyntaxTest.kt:175-182` | ✅ PASS (M12, N1, N2 killed) |
| LIVE-01 AC7: `.md` keeps every symbol | `ui/editor/EditorSettingsTest.kt:232-234` | ✅ PASS |
| LIVE-02 AC1-AC2: opening styles to the end of the line, with each markup's own style | `editor/OpenMarkupTest.kt:34-56`. Space after an opening does not open: `editor/OpenMarkupTest.kt:116` | ✅ PASS (N3 killed) |
| LIVE-02 AC3: opening symbol in syntax color | `editor/OpenMarkupTest.kt:54-55` | ✅ PASS |
| LIVE-02 AC4: closing limits the style | `editor/OpenMarkupTest.kt:66-73` | ✅ PASS |
| LIVE-02 AC5: never crosses into the next line | `editor/OpenMarkupTest.kt:58-59`; `editor/MarkdownHighlighterTest.kt:245` | ✅ PASS |
| LIVE-03 AC1: each button is half the pill, ≥ 44 dp, Role.Button | `ui/editor/EditorTopBarTest.kt:96-103` | ✅ PASS |
| LIVE-03 AC2: 22 dp round ripple, uncut | no pixel test | ⏭️ Device check |
| GER-03 AC1-AC3 | `ui/settings/GeneralSettingsScreenTest.kt:95`; `ui/editor/EditorSettingsTest.kt:226-234`, `:243-258` | ✅ PASS |

**Status**: ✅ All automatable ACs covered. No spec-precision gaps remain.

### Discrimination Sensor (iteration 2)

Scratch: `git worktree add …/scratchpad/verify-live2 5be1aa9` with `local.properties` copied. Each mutant was applied after `git checkout -- .` in the scratch only. Tests run: `editor.*`, `ui.editor.*`, `ui.settings.*`, `domain.SettingsTest`, `data.SettingsStoreTest`. M13 ran against the full suite. "Killed" means failing tests were read from the JUnit XML, not a compile error.

| # | File | Mutation | Killed by | Killed? |
| - | ---- | -------- | --------- | ------- |
| M13 | `ui/editor/EditorScreen.kt:171` | drop `&& focused` | `EditorSettingsTest.symbolsHideWhenTheEditorLosesFocus` (full suite) | ✅ Killed |
| N1 | `domain/Settings.kt:110` | the stored `hideMarkdown` is ignored on read (always the default) | `SettingsStoreTest`, `SettingsRecreateTest`, `GeneralSettingsScreenTest`, `SettingsTest` | ✅ Killed |
| N2 | `domain/Settings.kt:92` | `hideMarkdown` not written by `toRaw`, so `update` resets it to the default | `SettingsStoreTest.storedHideMarkdownOffIsKept`, `EditorSettingsTest.withTheOptionOffEverySymbolShows`, `SettingsRecreateTest`, … | ✅ Killed |
| N3 | `editor/MarkdownHighlighter.kt:48` | `<u>(?=\S)` → `<u>(?=[^\n])` (a space opens) | `OpenMarkupTest.notOpenings` | ✅ Killed |
| N4 | `ui/editor/EditorScreen.kt` (IME LaunchedEffect) | remove `focusManager.clearFocus()` when the keyboard closes | `EditorSettingsTest.symbolsHideWhenTheEditorLosesFocus`, `EditorScreenTest.toolbarHidesWhenKeyboardCloses` | ✅ Killed |
| N5 | `ui/editor/EditorScreen.kt:395` | `focused = focused \|\| it.isFocused` (focus loss never clears) | same two tests | ✅ Killed |
| M1 | `editor/MarkdownHighlighter.kt:91` | `cursor.min <= end` → `<` (earlier high-value) | `HideSyntaxTest` ×3 | ✅ Killed |
| M12 | `domain/Settings.kt:47` | default `hideMarkdown = false` (earlier high-value) | `SettingsStoreTest.nothingStoredGivesHideMarkdownOn`, `GeneralSettingsScreenTest.defaultsAreMarked`, `SettingsTest.defaultsAreTheSpecDefaults`, … | ✅ Killed |

**Sensor depth**: expanded (8 mutants on the fixed areas plus 2 earlier ones).
**Result**: 8/8 killed - PASS ✅
**Isolation**: the scratch worktree was removed and pruned (`git worktree list` shows only the main tree). The real tree's porcelain afterwards was `M .specs/LESSONS.md`, `M .specs/lessons.json`, `?? .specs/features/markdown-vivo/validation.md`. The only change from the baseline is that `?? .specs/features/visual-bear/` is gone. Two docs-only commits landed on `main` during the run from another session: `9e9aabf` and `11795d6`, which add `.specs/features/{dados,visual-bear}/*.md`. They are not sensor side effects: the sensor never touched the main tree, and the scratch was a detached HEAD. The code under test is unchanged.

### Gate Check

- **Gate command**: `./gradlew :app:testDebugUnitTest --rerun :app:lintDebug :app:assembleDebug` (at `5be1aa9`)
- **Outcome**: BUILD SUCCESSFUL, exit 0. 722 passed, 0 failed, 0 errors, 0 skipped (JUnit XML). Lint: 0 errors (16 warnings). `app-debug.apk` built (up to date).
- **Test count**: 704 before the feature → 719 at iteration 1 → 722 now (+3 tests: `symbolsHideWhenTheEditorLosesFocus`, `storedHideMarkdownOffIsKept`, `nothingStoredGivesHideMarkdownOn`). None deleted.

### Code Quality (fix commits)

| Principle | Status |
| --------- | ------ |
| Minimum code / surgical changes | ✅ one regex in production code. The rest is tests and one spec row |
| No scope creep | ✅ |
| Matches patterns | ✅ (the `<u>` lookahead now matches the other openings' "non-space after" rule) |
| Tests map to spec | ✅ each new test cites LIVE-01 AC1/AC6 or the new Assumptions row |
| Spec-anchored outcome check | ✅ |

### Requirement Traceability Update (for the orchestrator to apply to spec.md)

| Requirement | Previous Status | New Status |
| ----------- | --------------- | ---------- |
| LIVE-01 | Implementing (Needs Fix) | ✅ Verified |
| LIVE-02 | Implementing | ✅ Verified |
| LIVE-03 | Implementing | ✅ Verified (AC1). AC2 pending the device check |
| GER-03 | Verified pending the M13 fix | ✅ Verified |

### Remaining gaps

None automatable. Two notes from iteration 1 are out of the spec's scope and are not gaps: (a) an unclosed opening nested inside a closed markup styles to the end of the line. (b) The visual ripple mutants (P1 clip, P2 radius, P3 bounded) still have no test by design; they go to the device check.

### Needs on-device check

- The (i)/⋮ ripple is one whole round 22 dp circle centred on the icon, uncut and not leaking (LIVE-03 AC2).
- Hidden symbols take no visible width (0.01 sp) with the user's font.
- Closing the keyboard hides the symbols. This is now covered by a Robolectric IME-insets test, so it is only a quick confirmation.

---

## Iteration 1 (history, superseded)

Range `26d1d4e..76afd08`. Gate green (719 tests). 17 of 23 mutants killed. Gaps: M13 (`&& focused` unprotected), a spec-precision gap on keeping stored `hideMarkdown` on upgrade, and a minor issue where `<u>` opened with a space after it. M14/M15 were superseded by the rewritten pill code; P1-P3 are visual (device check). All three gaps are closed in iteration 2 above.
