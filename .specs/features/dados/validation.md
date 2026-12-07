# Dados (backup, restaurar, importar, Importação, Avançado) Validation

**Date**: 2026-11-21
**Spec**: `.specs/features/dados/spec.md` (BKP-01, BKP-02, IMP-01, ADV-01)
**Diff range**: `d0a3309..e370c58` on `main`: `a4ba939`, `3b81584`, `4ab4194`, `4c7b3dc`, `2a458d1`, `1c0b9f1`, `9e1ee58`, `82cca77`, `1f68e1a`, `e370c58`. `7c54a89` is in the range but only records the visual-bear validation, so it is not part of this feature.
**Verifier**: independent sub-agent (author ≠ verifier), iteration 1

## Validation: dados - PASS ✅

**Result**: PASS. Every AC and edge case has `file:line` evidence, and each asserted value matches the outcome the spec defines. The gate is green: 907 tests, 0 failed, 0 skipped (839 before the feature, so 68 are new). Lint passed and the APK built. The sensor killed 26 of 26 behaviour mutants, and a control run with no mutation passed. Two spec-precision notes and one minor data-safety observation are logged below. None of them blocks the feature.

Test paths are relative to `app/src/test/java/dev/thoughtsky/app/`. Main paths are relative to `app/src/main/java/dev/thoughtsky/app/`.

---

## Task Completion

| Task | Status | Notes |
| ---- | ------ | ----- |
| T1 | ✅ Done | `a4ba939` |
| T2 | ✅ Done | `3b81584` |
| T3 | ✅ Done | `4ab4194`, `2a458d1` (idempotent restore) |
| T4 | ✅ Done | `4c7b3dc` |
| T5 | ✅ Done | `1c0b9f1` |
| T6 | ✅ Done | `9e1ee58`, `e370c58` (restore mimes) |
| T7 | ✅ Done | `82cca77`, `e370c58` (singular message) |
| T8 | ✅ Done | `1f68e1a` |

---

## Spec-Anchored Acceptance Criteria

### BKP-01: Backup

| Criterion | Spec-defined outcome | Evidence | Result |
| --------- | -------------------- | -------- | ------ |
| AC1 "Salvar como" with the name | `Thoughtsky-backup-AAAA-MM-DD.zip` | `ui/notes/BackupFlowTest.kt:78`: `creator.requests == [("Thoughtsky-backup-2026-03-04.zip", "application/zip")]` (fixed clock, `:41`, `:52`) | ✅ PASS |
| AC2 zip contents + "Backup concluído" | every `.md`, `.lixeira/*.md` and `.thoughtsky.json`, same paths and bytes | `data/BackupServiceTest.kt:75-85`: exact key list (non-notes `foto.png`, `.tmp`, `sub/` and `.lixeira/anexo.txt` excluded), exact bytes including invalid UTF-8; `ui/notes/BackupFlowTest.kt:82-91`: real zip entries map plus "Backup concluído" displayed | ✅ PASS |
| AC3 cancel | nothing written, no message | `ui/notes/BackupFlowTest.kt:103-106`: `downloads.list()` empty, `count("Backup concluído") == 0`, `count("Não foi possível fazer o backup.") == 0` | ✅ PASS |
| AC4 write failure | "Não foi possível fazer o backup." | `ui/notes/BackupFlowTest.kt:117`, `:129` (write failure and provider refusal); `data/BackupServiceTest.kt:131` (`assertThrows(IOException)`) | ✅ PASS |
| AC5 folder untouched | no file changed | `data/BackupServiceTest.kt:120`: `before == snapshot()` (bytes and mtime); `ui/notes/BackupFlowTest.kt:92` | ✅ PASS |
| Edge: empty trash | only notes and `.thoughtsky.json` | `data/BackupServiceTest.kt:96-97`: keys == `[.thoughtsky.json, A.md]`, no `.lixeira` entry | ✅ PASS |

### BKP-02: Restaurar backup

| Criterion | Spec-defined outcome | Evidence | Result |
| --------- | -------------------- | -------- | ------ |
| AC1 picker for zip | `application/zip`, `application/x-zip-compressed`, `application/octet-stream` | `ui/notes/RestoreFlowTest.kt:88`, `:170`; `ui/notes/DrawerMenuTest.kt:144`: exact list | ✅ PASS |
| AC2 confirmation | "Restaurar o backup? As notas atuais são mantidas." with "Restaurar"/"Cancelar", nothing changed yet | `ui/notes/RestoreFlowTest.kt:89-92` | ✅ PASS |
| AC3 merge without deleting; same → skipped; different → ` 2`, ` 3` | exact bytes and names | `data/RestoreServiceTest.kt:83-86` (deleted note returns; identical note keeps its mtime); `:107-112` (`Plano 2.md`, `Ideia 3.md`, originals unchanged); `:155-157` (next free suffix); `ui/notes/RestoreFlowTest.kt:104-112` | ✅ PASS |
| AC4 marks under the final names, list reloaded, "Backup restaurado" | pinned/locked/archived follow the final name | `data/RestoreServiceTest.kt:113-117` (`pinned={Plano 2.md}`, `archived={Ideia 3.md}`, existing `locked={Plano.md}` kept); `:193-194` (trash marks `.lixeira/Velha 2.md`); `:88` (repo reloaded); `ui/notes/RestoreFlowTest.kt:113-116` | ✅ PASS |
| AC5 invalid → message, nothing changes | "Este arquivo não é um backup do Thoughtsky." | `data/RestoreServiceTest.kt:226-227` (no notes, empty zip, not a zip, truncated zip, corrupted bytes → `INVALID`, snapshot unchanged); `ui/notes/RestoreFlowTest.kt:129-131` | ✅ PASS |
| AC6 failure midway → message, existing kept | "Não foi possível restaurar o backup." | `data/RestoreServiceTest.kt:268-275` (`FAILED`, existing bytes and mtime unchanged, nothing deleted); `ui/notes/RestoreFlowTest.kt:144-146`; picker refusal `:157-159` | ✅ PASS |
| Edge: zip slip | `../`, absolute, nested and backslash paths ignored | `data/RestoreServiceTest.kt:239-241` (7 malicious names, nothing outside the folder); `:251-253` (only bad paths → INVALID) | ✅ PASS |
| Edge: idempotent restore | second restore adds nothing | `data/RestoreServiceTest.kt:136-138` (snapshot equal after second run); `:173` (` 10` copy counts) | ✅ PASS |
| Independent Test (round trip) | backup → restore reproduces the folder | `data/RestoreServiceTest.kt:296-297` | ✅ PASS |

### IMP-01: Importar notas

| Criterion | Spec-defined outcome | Evidence | Result |
| --------- | -------------------- | -------- | ------ |
| AC1 picker with several `.md`/`.txt` (⋮ and Configurações) | multi-select picker | `ui/notes/ImportFlowTest.kt:67`, `ui/settings/ImportSettingsScreenTest.kt:139`: `openMany` with `text/markdown, text/plain, text/*` | ⚠️ Spec-precision gap (mimes not defined in the spec; see note 2) |
| AC2 one note per file, title-rule name, ` 2` on collision | exact names and text | `data/ImportServiceTest.kt:52-55`, `:65`, `:75-77`; `ui/notes/ImportFlowTest.kt:68-71` | ✅ PASS |
| AC3 "Usar nome do arquivo como título" | `# <name>` first line unless already there | `data/ImportServiceTest.kt:100-101`, `:109-110`; `ui/notes/ImportFlowTest.kt:98-101` | ✅ PASS |
| AC4 "Evitar etiquetas involuntárias" | only tag-forming `#` become `\#` | `data/ImportServiceTest.kt:121-123` (`C#`, `a#b`, headings and code untouched), `:131` (off), `:139` (both options) | ✅ PASS |
| AC5 `\#palavra` never a tag (drawer, search, highlighting) | not a tag; `#tag` still a tag | `domain/TagParserTest.kt` `escapedHashIsNotTag`/`rangesSkipEscapedHash`; `domain/TagTreeTest.kt` `escapedHashIsNotInTheDrawer`; `domain/SearchTest.kt` `escapedHashIsNotFoundByTagShortcut`; `editor/MarkdownHighlighterTest.kt` `escapedHashHasNoTagStyle`; `domain/ExportTextTest.kt` `escapedHashStaysWhenTagsAreStripped` (all killed M18) | ✅ PASS |
| AC6 message + list shows the notes | "N notas importadas" / ", M com erro"; singular "1 nota importada" | `platform/ImportMessageTest.kt:12`, `:17`, `:22`, `:27` (exact strings); `ui/notes/ImportFlowTest.kt:72-74`, `:86`; `ui/settings/ImportSettingsScreenTest.kt:144-150` | ✅ PASS |
| AC7 Importação screen | two switches off by default and "Importar notas" | `ui/settings/ImportSettingsScreenTest.kt:103-106`, `:117`, `:123-124`; `domain/SettingsTest.kt:57-58`, `:63-67`; `ui/settings/SettingsRecreateTest.kt` `importChoicesSurviveRecreation` | ✅ PASS |
| Edge: invalid UTF-8 | bytes become `�` | `data/ImportServiceTest.kt:149-150` | ✅ PASS |
| Edge: same file twice | second gets ` 2` | `data/ImportServiceTest.kt:87-88` | ✅ PASS |
| Failed files skipped and counted | `ok=1, failed=2`, nothing else written | `data/ImportServiceTest.kt:167-169` | ✅ PASS |

### ADV-01: Avançado

| Criterion | Spec-defined outcome | Evidence | Result |
| --------- | -------------------- | -------- | ------ |
| AC1 settings list order | Geral, Tipografia, Temas, Privacidade, Importação, Avançado | `ui/settings/ImportSettingsScreenTest.kt:78-82` (tops sorted, 6 rows) | ✅ PASS |
| AC2 share `thoughtsky-configuracoes.json` with every option | ACTION_SEND, file name, every key | `ui/settings/AdvancedSettingsScreenTest.kt:105-124`: chooser + send, `lastPathSegment == "thoughtsky-configuracoes.json"`, the 18 keys exactly, `settingsFrom(values) == changed` | ✅ PASS |
| AC3 Excluir + confirm → defaults | `Settings()`, Papel and Literata | `ui/settings/AdvancedSettingsScreenTest.kt:137-145`; cancel keeps settings `:159-160`; `domain/SettingsTest.kt:83` | ✅ PASS (dialog text not in the spec, see note 1) |
| AC4 notes, trash and `.thoughtsky.json` untouched | bytes equal | `ui/settings/AdvancedSettingsScreenTest.kt:146-147` | ✅ PASS |

**Status**: ✅ All ACs covered. ⚠️ 2 spec-precision gaps flagged.

### Spec-precision notes

1. **Excluir dialog wording (ADV-01 AC3)**: the spec only says "com confirmação". The author chose the title "Excluir dados do aplicativo?", the body "Todas as configurações voltam ao padrão. As notas não mudam." and the buttons "Excluir"/"Cancelar" (`ui/settings/AdvancedSettingsScreen.kt:46-48`). The wording is reasonable but not anchored in the spec.
2. **Import picker types (IMP-01 AC1)**: the spec names `.md` and `.txt` but no MIME list. The code offers `text/markdown`, `text/plain` and `text/*` (`platform/RealDataActions.kt:32`) and does not filter by extension, so any text file can be imported (for example `.csv`), while Out of Scope limits import to `.md` and `.txt`. Some providers label `.md` as `application/octet-stream`, and those files would not be selectable. This is the same class of problem that `e370c58` fixed for restore. Needs a device check.

---

## Data Safety

- **Restore never deletes or overwrites**: new files use `uniqueFileName` over the current names (`data/RestoreService.kt:125`). Mutants M3 (overwrite) and M11 (delete the conflicting note) were killed.
- **Idempotent**: same bytes under the name or a ` N` copy are skipped (`:121-124`). M4 was killed.
- **Invalid or truncated zips rejected with no change**: end-record check (`:59`) and the "no note and no meta" check (`:76`). M5 and M6 were killed.
- **Zip slip**: only flat `<name>.md` names are accepted (`:90-91`). M7 was killed.
- **Marks on final names, current marks kept**: `:102-112`. M8, M9 and M12 were killed.
- **Partial failure**: `FAILED`, and existing files keep their bytes and mtime. M10 was killed.
- **Backup is read-only on the folder**: `data/BackupService.kt` only lists and reads files. Mtime and bytes are asserted unchanged.
- **Excluir dados**: only `onUpdate { it.reset() }` (`ui/AppNavHost.kt:157`). M22 (also deleting `.thoughtsky.json`) was killed.
- **Locked notes**: import creates only new, unlocked notes from outside files. Restore writes marks under the repository lock before the lists are re-read (`data/NoteRepository.kt` `exclusive`), so no intermediate state reaches the UI. The zip itself carries raw `.md` text by design (AD-001/AD-004), so this is not a gap. **Minor observation (non-blocking, no AC)**: if writing `.thoughtsky.json` fails after the notes were copied (the `FAILED` path), or the backup's own `.thoughtsky.json` is invalid, notes that were locked in the backup appear unlocked after the reload. This needs a backup made outside the app or an I/O failure on the last write. Writing the meta before the notes, or locking restored names on failure, would close it.

---

## Discrimination Sensor

Sensor depth: P0-expanded (data integrity). Runs in an isolated worktree (`git worktree add <scratchpad>/verify-dados HEAD`) with targeted test classes per mutant. Failing test names were read from the JUnit XML, so every kill is an assertion failure and not a build error. Control M0 (no mutation, 136 tests across the feature's classes) passed.

| Mutation | File:line | Description | Killed? (by) |
| -------- | --------- | ----------- | ------------ |
| 1 | `data/BackupService.kt:35` | trash entries dropped | ✅ `BackupServiceTest.zipHasNotesTrashAndMetaWithExactBytes` |
| 2 | `data/BackupService.kt:35` | `.thoughtsky.json` dropped | ✅ `BackupServiceTest.emptyTrashHasNoTrashEntries` |
| 3 | `data/RestoreService.kt:125` | overwrite instead of ` 2` | ✅ `RestoreServiceTest.differentContentEntersWithSuffixAndMarksFollowFinalName` |
| 4 | `data/RestoreService.kt:121` | idempotence off (copies not checked) | ✅ `RestoreServiceTest.restoringTheSameBackupTwiceAddsNothing` |
| 5 | `data/RestoreService.kt:76` | zip with no `.md`/json accepted | ✅ `RestoreServiceTest.invalidBackupsChangeNothing` |
| 6 | `data/RestoreService.kt:59` | truncated zip accepted | ✅ `RestoreServiceTest.invalidBackupsChangeNothing` |
| 7 | `data/RestoreService.kt:91` | zip slip accepted | ✅ `RestoreServiceTest.entriesOutsideTheFolderAreIgnored` |
| 8 | `data/RestoreService.kt:105` | pinned marks not mapped to final names | ✅ `RestoreServiceTest.differentContentEntersWithSuffixAndMarksFollowFinalName` |
| 9 | `data/RestoreService.kt:106` | locked marks not mapped to final names | ✅ `RestoreServiceTest.trashIsRestoredWithItsMarks` |
| 10 | `data/RestoreService.kt:49` | copy failure reported as RESTORED | ✅ `RestoreServiceTest.failureMidwayKeepsExistingNotes`, `RestoreFlowTest.failureMidwaySaysTheRestoreFailed` |
| 11 | `data/RestoreService.kt:125` | conflicting existing note deleted | ✅ `RestoreServiceTest.failureMidwayKeepsExistingNotes` |
| 12 | `data/RestoreService.kt:111` | current marks dropped | ✅ `RestoreServiceTest.differentContentEntersWithSuffixAndMarksFollowFinalName` |
| 13 | `data/RestoreService.kt:100` | trash restored into the notes folder | ✅ `RestoreServiceTest.trashIsRestoredWithItsMarks` |
| 14 | `data/ImportService.kt:32` | useFileName condition inverted | ✅ `ImportServiceTest.useFileNameAddsTitleLine` |
| 15 | `data/ImportService.kt:25` | avoidAccidentalTags ignored | ✅ `ImportServiceTest.avoidAccidentalTagsEscapesOnlyTagHashes` |
| 16 | `data/ImportService.kt:62` | no suffix on collision | ✅ `ImportServiceTest.collisionEntersWithSuffix` |
| 17 | `data/ImportService.kt:66` | failed file counted as ok | ✅ `ImportServiceTest.failingFilesCountAsFailed` |
| 18 | `domain/TagParser.kt:7` | `\#word` recognised as tag | ✅ `TagTreeTest`, `SearchTest`, `MarkdownHighlighterTest` escaped-hash tests |
| 19 | `platform/RealDataActions.kt:36` | singular "1 nota importada" lost | ✅ `ImportMessageTest.oneNoteIsSingular` |
| 20 | `platform/RealDataActions.kt:24` | `application/octet-stream` dropped from restore mimes | ✅ `RestoreFlowTest.choosingAFileAsksForConfirmation` |
| 21 | `platform/RealDataActions.kt:87` | restore confirmation skipped | ✅ `RestoreFlowTest.choosingAFileAsksForConfirmation` |
| 22 | `ui/AppNavHost.kt:157` | Excluir also deletes `.thoughtsky.json` | ✅ `AdvancedSettingsScreenTest.deleteAsksThenResetsTheSettingsAndKeepsTheNotes` |
| 23 | `domain/Settings.kt:168` | settings JSON missing `importAvoidAccidentalTags` | ✅ `AdvancedSettingsScreenTest.shareSendsTheSettingsFileWithEveryOption` |
| 24 | `ui/settings/AdvancedSettingsScreen.kt:41` | Excluir confirmation skipped | ✅ `AdvancedSettingsScreenTest.cancellingTheConfirmationKeepsTheSettings` |
| 25 | `platform/RealDataActions.kt:41` | backup name without `.zip` | ✅ `BackupFlowTest.backupSavesTheZipOfTheFolderAndSaysDone` |
| 26 | `domain/Settings.kt:181` | reset is a no-op | ✅ `SettingsTest.resetReturnsEveryOptionToDefault` |

**Result**: 26/26 killed, PASS ✅. Isolation: the worktree was removed and pruned, and the real tree's `git status --porcelain` matched the baseline (empty).

---

## Code Quality

| Principle | Status |
| --------- | ------ |
| Minimum code | ✅ |
| Surgical changes | ✅ (`NoteFileStore.writeBytes`/`readBytes`/`trashNames`, `NoteRepository.exclusive` and `decodeMeta` are small extractions that the new services use) |
| No scope creep | ✅ |
| Matches patterns | ✅ (`DocumentPicker` mirrors `DocumentCreator`; `Fake*` test doubles) |
| Spec-anchored outcome check (asserted values match spec) | ✅ |
| Per-layer Coverage Expectation met (domain 1:1 ACs; data happy/conflict/invalid/failure/zip slip; UI confirm/cancel/messages) | ✅ |
| Every test maps to a spec requirement (comments cite AC/edge case) | ✅ |
| Documented guidelines followed: none (strong defaults applied) | ✅ |

### Author choices judged

- **Restore-confirmation state in `RealDataActions`** (app-scoped `restorePending` + `chosen` stream): this is sound. The state outlives the activity, so the dialog comes back after a recreate. There is no recreate test, and there is a related device risk: `ActivityDocumentPicker` ignores a picker result that arrives after the activity was recreated, so a restore or import started before a rotation or process-pressure recreate is silently dropped. This follows the existing `DocumentCreator` pattern. Device check.
- **Staying on Configurações › Importação after import**: the message shows in the screen's own snackbar and the title stays "Importação" (`ui/settings/ImportSettingsScreenTest.kt:145`). This is acceptable. The message is lost if the person leaves before the import finishes.
- **Picker-open failures**: when the picker cannot open, backup and restore show their failure message (`ui/notes/BackupFlowTest.kt:129`, `ui/notes/RestoreFlowTest.kt:157`), while import is silent (`ui/notes/ImportFlowTest.kt:126-127`). The spec defines no message for import. This is inconsistent but within the spec.
- **Excluir dialog strings**: these are not in the spec (spec-precision note 1).

---

## Edge Cases

- [x] Backup with empty trash → only notes + `.thoughtsky.json`
- [x] Zip paths outside the folder ignored (`../`, `/abs`, `.lixeira/../`, `..\`, nested)
- [x] Invalid UTF-8 imported with `�`
- [x] Same file imported twice → ` 2`
- [x] Same backup restored twice → no new copies (including ` 10`)

---

## Gate Check

- **Gate command**: `./gradlew :app:testDebugUnitTest --rerun :app:lintDebug :app:assembleDebug`
- **Result**: BUILD SUCCESSFUL (exit 0). 907 passed, 0 failed, 0 skipped. Lint OK, APK assembled.
- **Test count before feature** (`d0a3309`): 839
- **Test count after feature**: 907
- **Delta**: +68 new tests. No tests were deleted and no assertions were weakened.

---

## Interactive UAT / Needs on-device check

| # | Check | Why |
| - | ----- | --- |
| 1 | Import picker shows `.md` files from Files/Drive/Syncthing folders | `.md` is often labelled `application/octet-stream` (note 2) |
| 2 | Restore picker shows the backup zip from Downloads/Drive | mime labels vary per provider |
| 3 | Real "Salvar como" writes a zip that opens on a PC with notes, `.lixeira/` and `.thoughtsky.json` | BKP-01 Independent Test |
| 4 | Share sheet receives `thoughtsky-configuracoes.json` (FileProvider grant works in the target app) | ADV-01 AC2 on a real device |
| 5 | Rotate while the restore/import picker is open | result after recreate is ignored |

---

## Fix Plans

None required for PASS. Optional follow-ups:

1. **(Minor, data safety / locked notes)** Write the restored marks before the note files, or on failure lock the restored names that the backup marked locked, so a failed meta write cannot show backup-locked notes unlocked. `data/RestoreService.kt:93-113`.
2. **(Spec)** Define the import MIME list and an extension filter (`.md`/`.txt` only) in the spec, then align `IMPORT_MIMES`.
3. **(Spec)** Record the Excluir dialog wording in the spec Assumptions.

---

## Requirement Traceability Update

| Requirement | Previous Status | New Status |
| ----------- | --------------- | ---------- |
| BKP-01 | Implementing | ✅ Verified |
| BKP-02 | Implementing | ✅ Verified |
| IMP-01 | Implementing | ✅ Verified (spec-precision note 2) |
| ADV-01 | Implementing | ✅ Verified (spec-precision note 1) |

---

## Summary

**Overall**: ✅ Ready

**Spec-anchored check**: all ACs and edge cases matched their spec outcome; 2 spec-precision gaps flagged
**Sensor**: 26/26 mutations killed (control passed)
**Gate**: 907 passed, 0 failed

**What works**: backup and restore without loss (suffixes, idempotence, invalid/truncated/zip-slip rejection, marks on final names, partial failure keeps the folder), import with both options and the singular/plural messages, `\#` excluded everywhere, Importação and Avançado screens with sharing and resetting the settings that leave the notes untouched.

**Issues found**: none blocking; see Fix Plans for the optional items.

**Next steps**: device checks 1-5; optional fixes above.
