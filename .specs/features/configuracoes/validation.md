# Configurações Validation

**Date**: 2026-11-20
**Spec**: `.specs/features/configuracoes/spec.md`
**Diff range**: `dd303da..HEAD` (`855d42a` … `378f9ef`, 16 commits)
**Verifier**: independent sub-agent (author ≠ verifier)

---

## Validation: configuracoes - PASS ✅ (with spec-precision conflicts to be decided by the user)

Every AC and edge case has a `file:line` test whose assertion targets the spec value; the full gate is green; the sensor killed 27/27 mutants. Two items are spec-precision conflicts, not implementation gaps (see "Defaults-unchanged goal" and "Spec-precision gaps"). They need a user decision, not a fix task.

---

## Task Completion

| Task | Status | Notes |
| ---- | ------ | ----- |
| T1–T16 | ✅ Done | Each task is marked `✅ Complete` in tasks.md, and each has a commit in `dd303da..HEAD` |

---

## Spec-Anchored Acceptance Criteria

Test paths are relative to `app/src/test/java/dev/thoughtsky/app/`.

### CFG-01 / CFG-02: Abrir as Configurações

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --- | --- | --- | --- |
| AC1 botão no rodapé da gaveta | round button "Configurações", footer, on the right | `ui/settings/SettingsScreenTest.kt:60` - `button.top > trash.bottom`, `drawer.bottom - button.bottom < 80.dp`, `button.left > drawer mid` | ✅ |
| AC2 lista na ordem | title "Configurações"; Geral, Tipografia, Temas, Privacidade in that order | `ui/settings/SettingsScreenTest.kt:72` - `title().assertTextEquals("Configurações")`, `assertEquals(tops.sorted(), tops)` | ✅ |
| AC3 subtela com título, Voltar, Fechar | title = item name; "Voltar" and "Fechar" | `ui/settings/SettingsScreenTest.kt:85` - `title().assertTextEquals(name)`, `onNodeWithContentDescription("Fechar").assertIsDisplayed()` | ✅ |
| AC4 Voltar → Configurações | route SETTINGS | `ui/settings/SettingsScreenTest.kt:85` - `assertEquals(Routes.SETTINGS, app.route)` | ✅ |
| AC5 Fechar → lista de notas | route NOTES, no settings left on the back stack | `ui/settings/SettingsScreenTest.kt:101` - `assertEquals(Routes.NOTES, app.route)`, `currentBackStack.none { SETTINGS }`; `:115` | ✅ |
| AC6 guardar no aparelho | value survives a new store instance and activity recreation | `data/SettingsStoreTest.kt:51` - `assertEquals(Settings(darkTheme=ARDOSIA, fontSize=20, relockAfter=ONE_MINUTE), again.settings.value)`; `ui/settings/SettingsRecreateTest.kt:73,93,110,127` | ✅ |
| AC7 valor inválido → padrão | each key falls back to its own default | `domain/SettingsTest.kt:85-203` (one test per key: unknown enum, mistyped, out of range, off-step), e.g. `assertEquals(changed.copy(margin = 16), settingsFrom(storedWith(MARGIN, 32L)))`; `data/SettingsStoreTest.kt:65` corrupted file → `Settings()` | ✅ |

### GER-01 / GER-02: Ícone de título e novas notas

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --- | --- | --- | --- |
| AC1 8 estilos com desenho, marcado, padrão Barras finas | labels Atual…¶ in order, drawing, THIN_BARS selected | `ui/settings/GeneralSettingsScreenTest.kt:68` - `assertEquals(names, TitleIconStyle.entries.map { it.label })`, `expectValue(TitleIconStyleKey, style)`; `:89` - `icon(THIN_BARS).assertIsSelected()`; `domain/SettingsTest.kt:33` | ✅ |
| AC2 editor mostra o estilo | indicator style = chosen, live | `ui/editor/EditorSettingsTest.kt:96` - `assertEquals(TitleIconStyle.H1_TEXT, titleIconStyle())`, then PILCROW | ✅ |
| AC3 "Texto" (padrão) / "Título 1" | both options; Texto selected | `ui/settings/GeneralSettingsScreenTest.kt:89,115` - `row("Texto").assertIsSelected()`; `ui/editor/EditorSettingsTest.kt:161` - `assertTextEquals("")` | ✅ |
| AC4 nota nova `# ` com cursor depois | text `# `, selection 2 | `ui/editor/EditorSettingsTest.kt:108` - `assertTextEquals("# ")`, `assertEquals(TextRange(2), …TextSelectionRange)`; `:151` an existing note is unchanged | ✅ |
| AC5 só `# ` → sem arquivo | no .md file | `ui/editor/EditorSettingsTest.kt:124,135` - `assertEquals(emptyList<File>(), mdFiles())`; `data/NoteRepositoryTest.kt:474,483`; `domain/FileNamesTest.kt:90,111` (`isBlankNote("# ")` true, `isBlankNote("#tag")` false) | ✅ |

### GER-03..06: Opções do editor e da lista

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --- | --- | --- | --- |
| AC1 4 chaves e padrões | off / on / off / off | `ui/settings/GeneralSettingsScreenTest.kt:89` - `assertIsOff()/assertIsOn()`; `:130` each switch saved | ✅ |
| AC2 ocultar símbolos fora da linha do cursor | `# ** _ ~~ == <u> </u> \`` transparent and zero width off the cursor line | `editor/HideSyntaxTest.kt:58` - `assertHidden` (Transparent, 0.01.sp, 0.sp) for every symbol of the spec list; `:69` cursor line keeps `colors.syntax`; `ui/editor/EditorSettingsTest.kt:205` - `width(bold) < 0.5f` vs `width(0) > 1f` | ✅ |
| AC3 arquivo intacto | file keeps every symbol | `ui/editor/EditorSettingsTest.kt:222` - `assertEquals(markdown, File(…).readText())`; `editor/HideSyntaxTest.kt:102` | ✅ |
| Edge: cursor muda de linha | old line hides, new line shows | `editor/HideSyntaxTest.kt:90`; `ui/editor/EditorSettingsTest.kt:205` | ✅ |
| AC4 sugestões `#` + letra | existing tags starting with the typed text | `ui/editor/TagSuggestionsTest.kt:70` - `suggestion("#ideias").assertExists()`, `#trabalho` count 0; `:103` `#` without a letter → 0 | ✅ |
| AC5 tocar completa com tag + espaço | `Nota #ideias ` and the cursor after it | `ui/editor/TagSuggestionsTest.kt:70` - `assertTextEquals("Nota #ideias ")`, then `"Nota #ideias x"` | ✅ |
| AC6 desligada → sem sugestões | 0 bars | `ui/editor/TagSuggestionsTest.kt:114` - `assertEquals(0, suggestionsShown())` | ✅ |
| Edge: sem tags → sem barra | 0 bars, also after saving the typed term | `ui/editor/TagSuggestionsTest.kt:124` | ✅ |
| AC7 datas ISO | `AAAA-MM-DD` instead of the relative date | `ui/notes/RelativeDateTest.kt:67-83` - `assertEquals("2025-03-05", …)` (zero padded, zone); `ui/notes/IsoDatesTest.kt:70,78,87` list/trash/search `"2026-11-17"`; `:96` off → relative | ✅ |
| AC8 marcar → fim do bloco | line goes to the end of its block of consecutive task lines | `editor/MoveDoneTaskTest.kt:10,16,30`; `ui/editor/TagSuggestionsTest.kt:153` - field and file `"Tarefas\n- [ ] dois\n- [ ] tres\n- [x] um\nfim"`; `:177` off → no move | ✅ |
| AC9 desmarcar não move | unchanged order | `editor/MoveDoneTaskTest.kt:60`; `ui/editor/TagSuggestionsTest.kt:164` | ✅ |
| Edge: já é a última | nothing moves | `editor/MoveDoneTaskTest.kt:23`; `ui/editor/TagSuggestionsTest.kt:187` | ✅ |

### TIP-01: Tipografia

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --- | --- | --- | --- |
| AC1 5 fontes, cada nome na própria fonte | Literata (default), Inter, Sans, Serifa, Mono | `ui/settings/TypographyScreenTest.kt:79` - `assertEquals(name, family, …fontFamily)`, order, `Literata.assertIsSelected()` | ✅ |
| AC2 valores, limites, passos, padrões | 12–24/1/17; 1,2–2,0/0,1/1,6; 8–48/4/16 | `ui/settings/TypographyScreenTest.kt:112` - `"17"`, `"1,6"`, `"16"`; `:123,142,157` stored values at each limit; `domain/SettingsTest.kt:220-286` | ✅ (format ⚠️, see below) |
| Edge: + / − desabilitados nos limites | disabled at 24/12, 2,0/1,2, 48/8 | `ui/settings/TypographyScreenTest.kt:123,142,157` - `plus(…).assertIsNotEnabled()` / `minus(…).assertIsNotEnabled()` | ✅ |
| AC3 prévia muda na hora | font, size, line height and margin of the preview | `ui/settings/TypographyScreenTest.kt:174` - `InterFamily`, `20.sp`, `20*1.8`, 32 dp on both sides | ✅ |
| AC4 editor e nota da lixeira usam o ajuste | font, size, line height (size × multiple), margin | `ui/editor/EditorSettingsTest.kt:169` - `InterFamily`, `20.sp`, `36f`, 32 dp left **and** right; `ui/trash/TrashNoteScreenTest.kt:138` - same values, left margin only | ✅ |
| AC5 Restaurar padrões | only font/size/height/margin reset | `ui/settings/TypographyScreenTest.kt:199` - `assertStored(Settings(isoDates = true))` | ✅ |

### TEMA-02: Temas

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --- | --- | --- | --- |
| AC1 4 cartões com prévia nas cores e ☀ ☾ | Papel, Noite, Ardósia, Alto contraste | `ui/settings/ThemesScreenTest.kt:113` - preview pixel `== palette.background`, text colour `== palette.text`, order | ✅ |
| AC2 marcados (padrão Papel/Noite) | sun on Papel, moon on Noite | `ui/settings/ThemesScreenTest.kt:133` | ✅ |
| AC3 ☀ → modo claro | that theme whenever Android is in light mode | `ui/settings/ThemesScreenTest.kt:162` - background `0xFF1E2A2A`; `ui/theme/ThemeTest.kt:86,96` | ✅ |
| AC4 ☾ → modo escuro | that theme whenever Android is in dark mode | `ui/settings/ThemesScreenTest.kt:142,196` (night qualifier) - `0xFF1E2A2A`; `ui/theme/ThemeTest.kt:67,78` | ✅ |
| AC5 todas as telas, editor, sem reiniciar | live on list + editor | `ui/settings/ThemesScreenTest.kt:162` - Ardósia background on settings, the list and the editor | ✅ |
| Edge: mesmo tema nos dois modos | accepted | `ui/settings/ThemesScreenTest.kt:152`; `ui/theme/ThemeTest.kt:104,112` | ✅ |
| Spec colours Ardósia / Alto contraste | `#1E2A2A/#E3ECEA/#9ED8CF`, `#FFFFFF/#000000/#1C3FBF` | `ui/theme/ThemeTest.kt:120` | ✅ |

### PRIV-01: Privacidade

| Criterion | Spec-defined outcome | `file:line` + assertion | Result |
| --- | --- | --- | --- |
| AC1 4 opções, Imediatamente padrão | Imediatamente, 1/5/15 minutos in that order | `ui/settings/PrivacyScreenTest.kt:51,60,67`; `domain/SettingsTest.kt:51` - millis `0, 60_000, 300_000, 900_000` | ✅ |
| AC2 Imediatamente = como hoje | locks on leaving and in the background | `platform/RelockAfterTest.kt:33,44`; `ui/RelockTimeScreensTest.kt:162,171,237,286` (editor, background, trash, search: 2 prompts) | ✅ |
| AC3 tempo escolhido | no prompt before the time (59 999 ms), a prompt at 60 000 ms; leaving and the background both count | `platform/RelockAfterTest.kt:54,65,76,92,105`; `ui/RelockTimeScreensTest.kt:90,113,135` (list), `:191,216` (trash), `:261` (search) - `assertEquals(1, prompts())` then `2`, `assertEquals(0, shown("senha do cofre"))` | ✅ |
| AC4 tempo passa com a nota aberta | the note is not closed | `platform/RelockAfterTest.kt:127`; `ui/RelockTimeScreensTest.kt:148` - after 10 min still EDITOR, text shown, 1 prompt | ✅ |

**Status**: ✅ Every AC and edge case is covered; 2 spec-precision conflicts are flagged below.

---

## Defaults-unchanged goal (Goal 2 / Success criterion 1)

The goal "Com tudo no padrão, nenhuma tela muda" is **not met literally**. Compared with `dd303da`, the default settings change:
- **Editor**: side padding 12/26 dp → 16/16 dp (`EditorScreen.kt` `padding(horizontal = settings.margin.dp)`), line height 28 sp → 27,2 sp (17 × 1,6).
- **Opened trashed note**: 18 sp / 28 sp / 24 dp → 17 sp / 27,2 sp / 16 dp.

**Judgement: this is a conflict inside the spec, not an implementation gap.** The Assumptions table fixes those exact defaults ("Altura da linha … padrão 1,6 — Padrão próximo do atual (28/17)", "Margens laterais … padrão 16, aplicada nos dois lados"), and TIP-01 AC4 makes the trashed note follow the same settings. A single setting cannot reproduce two different old sizes, or an asymmetric 12/26 padding, so the spec cannot meet both rules. The implementation follows the more specific rules (Assumptions + AC). Nothing records the trade-off: there is no `SPEC_DEVIATION`, no STATE.md decision and no test of the old values.

**Recommendation:** get a user decision, then record it in STATE.md.
- (a) Accept and amend the Goal to "only the typography moves to the new defaults (16 dp margins, 1,6 line height, 17 sp in the trash)". This is the cheapest option and is consistent with the Assumptions. **Recommended.**
- (b) Or keep the old look: change the line height default (for example a 28 sp equivalent) and keep a fixed extra end gutter for the title icon. This changes spec values.

Everything else keeps the old look by default: Papel/Noite (`ui/theme/ThemeTest.kt:45,56`), relative dates (`ui/notes/IsoDatesTest.kt:96`), symbols shown on every line (`ui/editor/EditorSettingsTest.kt:235`), an empty new note (`:161`), no task moving (`ui/editor/TagSuggestionsTest.kt:177`), Imediatamente relocking (`ui/RelockTimeScreensTest.kt:162`) and Literata.

---

## Lock probe (L-008 / L-011)

- `LockSession.isUnlocked` has callers only at the points where a note is about to be shown: `OpenWithUnlock.kt:32` (list and search), `TrashScreen.kt:72`, `EditorScreen.kt:118` (initial check and ON_START) and `LockedNoteGate.kt:36` (trashed note). No list or preview code calls it, so the countdown stops only when a note is opened or shown again. Locked previews stay hidden whatever the session state.
- The side effect resets the timer for the whole session: reopening any unlocked note inside the window restarts the countdown for every unlocked note. That is not a bypass, because each of those notes can be opened without a prompt during the window anyway. It is noted for awareness only.
- A false answer never clears `leftAt`, so probing a note that was never unlocked does not extend access.
- IMMEDIATELY: `left()` → `lockAll()`, and `leftAt` stays null, so behaviour is as before. All four screens are tested (`ui/RelockTimeScreensTest.kt:162,171,237,286`). The pre-existing lock tests still pass.
- Editor and trashed note: when the session is not valid, `hidden = refused` / `LockedNoteGate` draws an empty Box and leaves (unchanged code path). Relocking after the background is tested with no text shown (`ui/RelockTimeScreensTest.kt:113,216` - `assertEquals(0, shown(…))`).
- A live change of the choice is read when the session is queried (`platform/RelockAfterTest.kt:146`). Switching to Imediatamente with a countdown pending locks on the next query.

No bypass found.

---

## Other judged points

- **Task box tap** (`taskLineAt` by vertical position): a tap on the text does not toggle, and the right line toggles (`ui/editor/EditorScreenTest.kt:266` unchanged and green; `ui/editor/TagSuggestionsTest.kt:153,187` toggle the 1st and 3rd lines exactly). Sensor M26 confirms it.
- **Hide markdown `*`** (SPEC_DEVIATION, `MarkdownHighlighter.kt:80`): the `*` of `*italic*` is hidden too. This is reasonable and consistent with `_`, but no test covers it (HideSyntaxTest's symbol table has no `*`). The file is unchanged (`ui/editor/EditorSettingsTest.kt:222`). Tags keep their `#` (they are not styled through `syntax()`).
- **Tag autocomplete** leaves out the term being typed (`ui/editor/TagSuggestionsTest.kt:124`, sensor M23).
- **New note "Título 1"**: `# ` is only in the field, so an untouched note leaves no file (`ui/editor/EditorSettingsTest.kt:124`).
- **Status bar icons** follow the palette (`ui/settings/ThemesScreenTest.kt:181,196` through `WindowCompat` insets controller flags). The real rendering needs a device check.
- **Number formats** (`TypographyScreen.kt:60` SPEC_DEVIATION): "17", "1,6", "16" (no unit, Brazilian comma). The spec gives "1,6" and "8 a 48 dp" but no display format → ⚠️ spec-precision gap (lesson L-005 recurs).

### Spec-precision gaps

1. Goal 2 / Success criterion 1 conflicts with the default values in Assumptions and with TIP-01 AC4 (see above).
2. TIP-01 AC2: the display format of the values (units, decimal separator) is not defined. The implementation shows "17", "1,6", "16", which matches the spec's own notation for 1,6.

---

## Discrimination Sensor

Expanded tier: an isolated worktree at `scratchpad/verify-cfg` (HEAD `378f9ef`). Each mutant ran with the targeted test classes. The worktree baseline (unmutated) was green.

| Mutation | File | Description | Killed? |
| --- | --- | --- | --- |
| M1 | `app/src/main/java/dev/thoughtsky/app/domain/Settings.kt` | settingsFrom: out-of-range fontSize kept (`takeIf { true }`) | ✅ Killed |
| M2 | `app/src/main/java/dev/thoughtsky/app/domain/Settings.kt` | settingsFrom: margin step check removed | ✅ Killed |
| M3 | `app/src/main/java/dev/thoughtsky/app/domain/Settings.kt` | canIncrease FONT_SIZE `<` → `<=` (limit 24) | ✅ Killed |
| M4 | `app/src/main/java/dev/thoughtsky/app/domain/Settings.kt` | stepMargin step 4 → 2 | ✅ Killed |
| M5 | `app/src/main/java/dev/thoughtsky/app/data/SettingsStore.kt` | store ignores the saved file on open (persistence) | ✅ Killed |
| M6 | `app/src/main/java/dev/thoughtsky/app/domain/Settings.kt` | toRaw drops the margin key (persistence) | ✅ Killed |
| M7 | `app/src/main/java/dev/thoughtsky/app/ui/theme/Theme.kt` | light/dark theme mapping swapped | ✅ Killed |
| M8 | `app/src/main/java/dev/thoughtsky/app/ui/theme/Theme.kt` | status bar icons always light-appearance | ✅ Killed |
| M9 | `app/src/main/java/dev/thoughtsky/app/platform/Authenticator.kt` | relock boundary `>=` → `>` (60 000 ms) | ✅ Killed |
| M10 | `app/src/main/java/dev/thoughtsky/app/platform/Authenticator.kt` | IMMEDIATELY: left() no longer locks | ✅ Killed |
| M11 | `app/src/main/java/dev/thoughtsky/app/platform/Authenticator.kt` | countdown restarts on every leave (not from the first) | ✅ Killed |
| M12 | `app/src/main/java/dev/thoughtsky/app/platform/Authenticator.kt` | note shown again does not stop the countdown | ✅ Killed |
| M13 | `app/src/main/java/dev/thoughtsky/app/ui/OpenWithUnlock.kt` | list/search opener: skip-when-unlocked removed | ✅ Killed |
| M14 | `app/src/main/java/dev/thoughtsky/app/ui/trash/TrashScreen.kt` | trash opener copy: skip-when-unlocked removed | ✅ Killed |
| M15 | `app/src/main/java/dev/thoughtsky/app/editor/MoveDoneTask.kt` | moveDoneTaskToEnd ignores the block end | ✅ Killed |
| M16 | `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt` | move-done-tasks setting ignored (always moves) | ✅ Killed |
| M17 | `app/src/main/java/dev/thoughtsky/app/domain/FileNames.kt` | isBlankNote treats `#tag` as blank | ✅ Killed |
| M18 | `app/src/main/java/dev/thoughtsky/app/domain/FileNames.kt` | isBlankNote: `# ` no longer blank | ✅ Killed |
| M19 | `app/src/main/java/dev/thoughtsky/app/ui/notes/RelativeDate.kt` | ISO date without zero padding | ✅ Killed |
| M20 | `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt` | hide-markdown: no cursor-line exception | ✅ Killed |
| M21 | `app/src/main/java/dev/thoughtsky/app/editor/MarkdownHighlighter.kt` | cursor-line range end off-by-one | ✅ Killed |
| M22 | `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt` | autocomplete toggle off ignored | ✅ Killed |
| M23 | `app/src/main/java/dev/thoughtsky/app/ui/editor/TagSuggestions.kt` | autocomplete includes the term being typed | ✅ Killed |
| M24 | `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt` | title icon style not applied (fixed THIN_BARS) | ✅ Killed |
| M25 | `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt` | new note heading `# ` → `#` | ✅ Killed |
| M26 | `app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt` | task tap: x check removed (tap on text toggles) | ✅ Killed |
| M27 | `app/src/main/java/dev/thoughtsky/app/ui/trash/TrashNoteScreen.kt` | trash note margin fixed at 24 dp | ✅ Killed |

Kills were confirmed as test failures, not compile errors, by re-running M1/M17/M19/M24 (`38 tests completed, 2 failed`, `51/5`, `20/1`, `11/1`).

**Sensor depth**: expanded (≥12)
**Result**: 27/27 killed - PASS ✅

Isolation: the real tree's `git status --porcelain` was empty before the sensor and was empty again after it, before this report was written. The worktree was removed and pruned.

---

## Code Quality

| Principle | Status |
| --- | --- |
| Minimum code / surgical changes | ✅ Changes are scoped to settings and their consumers. `CircleIconButton` gained an optional colour parameter, and `tagPaths` moved to the domain for reuse |
| No scope creep | ✅ The status bar icon colouring (T11) is a needed consequence of theme choice |
| Matches patterns | ✅ The guard stays shared (`openWithUnlock`), and the trash copy is tested separately (L-011) |
| Spec-anchored outcomes | ✅ Exact values are asserted (colours, sp, dp, stored `Settings`) |
| Every test maps to an AC / edge case / Done-when | ✅ Tests are labelled with AC ids |
| Guidelines | none in the repo; strong defaults applied |

---

## Edge Cases

- [x] Same theme in both modes - `ui/settings/ThemesScreenTest.kt:152`
- [x] Cursor leaves a line → its symbols hide, the new line's show - `editor/HideSyntaxTest.kt:90`
- [x] Checked task already last → nothing moves - `editor/MoveDoneTaskTest.kt:23`
- [x] + / − disabled at the limits - `ui/settings/TypographyScreenTest.kt:123,142,157`
- [x] No tags → no suggestion bar - `ui/editor/TagSuggestionsTest.kt:124`

---

## Gate Check

- **Gate command**: `./gradlew :app:testDebugUnitTest --rerun :app:lintDebug :app:assembleDebug` (the Build gate of tasks.md, with tests forced to re-run)
- **Result**: PASS - BUILD SUCCESSFUL, exit 0. 609 tests passed, 0 failed, 0 errors, 0 skipped. lintDebug and assembleDebug OK
- **Test count before feature** (`dd303da`, `@Test` count): 448
- **Test count after feature**: 609
- **Delta**: +161. No `@Test` was removed in the diff
- **Skipped tests**: none

---

## Fix Plans

No blocking fix. Optional hardening:
1. Add `*` (`*italic*`) to `HideSyntaxTest.symbolLines` so the SPEC_DEVIATION behaviour has a test (Minor).
2. Assert the right-hand margin in `TrashNoteScreenTest.trashedNoteUsesTheChosenTypography` as well (Cosmetic).
3. Decide on the defaults-unchanged conflict and record it in STATE.md (spec decision).

---

## Requirement Traceability Update

| Requirement | Previous | New |
| --- | --- | --- |
| CFG-01, CFG-02, GER-01..06, TIP-01, TEMA-02, PRIV-01 | Implementing | ✅ Verified (TIP-01: defaults conflict with Goal 2, pending user decision) |

---

## Summary

**Overall**: ✅ Ready (pending a user decision on the defaults-unchanged wording)
**Spec-anchored check**: 11/11 requirements covered (all ACs + 5 edge cases); 2 spec-precision gaps
**Sensor**: 27/27 killed
**Gate**: 609 passed, 0 failed

**Needs on-device check**: status bar / navigation bar icon contrast on each palette (Ardósia in light mode, Alto contraste in dark mode), real IME with the tag suggestion bar (L-006), visual feel of hidden markdown (near zero-width), system fonts on the phone, relock timing with real biometrics after 1 min in the background.
