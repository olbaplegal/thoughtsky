# Anexos Validation

**Date**: 2026-11-23
**Spec**: `.specs/features/anexos/spec.md`
**Diff range**: `ac89f5b..75404ec` (17 task commits, 57 files)
**Verifier**: independent sub-agent (author != verifier)
**Verdict**: PASS (iteration 2; the iteration 1 surviving mutants are all killed, see Iteration 2 at the end)

---

## Task Completion

T1..T17 are all marked Complete in `tasks.md` (spot-checked T1-T12: Status "Complete"; feature Status "Done"). No task is blocked or partial.

---

## Spec-Anchored Acceptance Criteria

Paths are under `app/src/test/java/dev/thoughtsky/app/`.

### ANX-01 (P1: inserir e ver imagem da galeria)

| AC | Spec-defined outcome | `file:line` + assertion | Result |
| -- | -------------------- | ----------------------- | ------ |
| 1 Anexar opens card | "Imagem", "Câmera", "Arquivo" in that order | `ui/editor/AttachPanelTest.kt:82` `assertEquals(listOf("Imagem","Câmera","Arquivo"), items)` (sorted by on-screen left) | PASS |
| 2 Imagem opens image-only picker | picker limited to images | `AttachPanelTest.kt:93` `assertEquals(listOf(AttachmentSource.IMAGE), picker.requests)`. The real mapping to `PickVisualMedia.ImageOnly` is in `platform/AttachmentPicker.kt:68` with no unit test (platform adapter) | PASS at the unit level; Spec-precision gap (see G4) |
| 3 copy byte for byte to `anexos/praia.jpg` | exact bytes, exact path | `AttachPanelTest.kt:94` `assertArrayEquals(bytes, File(anexos,"praia.jpg").readBytes())`; `data/AttachmentStoreTest.kt:~41-43` `assertEquals("anexos/praia.jpg", copy(..))` + `assertArrayEquals` | PASS |
| 4 name collision | `nome 2.ext`, first free `nome N.ext`, case-insensitive | `domain/AttachmentsTest.kt:108-112` (`"praia 2.jpg"`, `"praia 3.jpg"`, `"PRAIA.JPG"` taken); `AttachPanelTest.kt:120` (`Praia.JPG` exists, so `praia 2.jpg`); `AttachmentStoreTest.kt:~50-51` (`"anexos/praia 2.jpg"`, `"anexos/PRAIA 3.JPG"`) | PASS |
| 5 link inserted on own line, `%20`, note saved | `![](anexos/<nome>)`, space as `%20` | `AttachPanelTest.kt:95` `field.assertTextEquals("Nota\n![](anexos/praia.jpg)\n")`; `:121` `"...praia%202.jpg)\n"`; `:108` `assertEquals(.., saved())`; `editor/AttachmentActionsTest.kt:~24,29,45` (empty line, line with text goes below, cursor at the start of the next line); `AttachmentsTest.kt:33` `"![](anexos/minha%20foto.JPG)"` | PASS |
| 6 image drawn: text width, ratio kept, max 400dp | width = text width, 1000x500 gives half the height, tall image gives 400dp | `ui/attachments/AttachmentBlockTest.kt:58` `assertWidthIsEqualTo(300.dp).assertHeightIsEqualTo(150.dp)`; `:65` `assertHeightIsEqualTo(400.dp)`; `:70-71` `150.dp`/`400.dp`; `ui/editor/AttachmentsInEditorTest.kt:97-99` (line height and node size equal `width/2`, node top equals line top). "Centered" and "ratio kept" for a tall image are not asserted (mutant M15 survived) | PASS for width and height; GAP G2 for ratio/centring |
| 7 cursor on line shows `![](…)` above the image | text visible, image on the line below | `AttachmentsInEditorTest.kt:115-124` (`text.length+2`, `blockLine == textLine+1`, node top equals block line top); `editor/AttachmentTransformationTest.kt:58` `"Nota\n$image$zw$zw${zw}fim"` | PASS |
| 8 cancel leaves text | text unchanged | `AttachPanelTest.kt:165` `field.assertTextEquals("Nota")` + `:166` no files | PASS |
| 9 copy fails: message | exact "Não foi possível anexar o arquivo", text unchanged | `AttachPanelTest.kt:182` `onNodeWithText("Não foi possível anexar o arquivo").assertIsDisplayed()`; `:183` text `"Nota"`; `:184` no file; `AttachmentStoreTest.kt:~58-70` leaves no partial file | PASS |

### ANX-07 (P1: barra mais enxuta)

| AC | Spec-defined outcome | `file:line` + assertion | Result |
| -- | -------------------- | ----------------------- | ------ |
| 1 five buttons in order | Desfazer, Refazer, Anexar, Formatação, Estilos | `ui/editor/EditorToolbarTest.kt:64` `assertEquals(listOf("Desfazer","Refazer","Anexar","Formatação","Estilos"), TOOLBAR_BUTTONS)`; `:66-69` real left coordinates are sorted and `distinct().size == 5` | PASS |
| 2 no Tag / Esconder teclado | none exist | `EditorToolbarTest.kt:71` `onAllNodesWithContentDescription("Tag").assertCountEquals(0)`; `:72` same for "Esconder teclado" | PASS |
| 3 `#`+letter shows suggestions | suggestions as today | `ui/editor/TagSuggestionsTest.kt:69-77` (pre-existing GER-04 test, unmodified, still green; no toolbar button in the flow) | PASS (inherited, still green) |
| 4 Formatação/Estilos close the card | card closed, tapped panel open | `EditorToolbarTest.kt:92-93` `ATTACH_PANEL_TAG` count 0, `BLOCK_PANEL_TAG` count 1; `:~96-97` for Estilos | PASS |
| 5 no "Adicionar tags em" | option absent | `ui/settings/GeneralSettingsScreenTest.kt:183-185` count 0 for "Adicionar tags em" and the 3 values; `domain/SettingsTest.kt` `oldAddTagsAtValueIsIgnored` (a saved value is ignored) | PASS |

### ANX-02 (P1: outros arquivos como cartão)

| AC | Spec-defined outcome | `file:line` + assertion | Result |
| -- | -------------------- | ----------------------- | ------ |
| 1 Arquivo opens any-type picker | accepts any type | `AttachPanelTest.kt:131` `assertEquals(listOf(AttachmentSource.FILE), requests)`. `"*/*"` is in `AttachmentPicker.kt:69`, not unit-tested | PASS at the unit level; G4 |
| 2 non-image copied and linked | `[contrato.pdf](anexos/contrato.pdf)` on its own line | `AttachPanelTest.kt:132-133` `files()==["contrato.pdf"]`, `field.assertTextEquals("Nota\n[contrato.pdf](anexos/contrato.pdf)\n")` | PASS |
| 3 image chosen by Arquivo | image link | `AttachPanelTest.kt:142` `"Nota\n![](anexos/mapa.PNG)\n"` | PASS |
| 4 card with icon and name, 56dp | card with file name | `AttachmentBlockTest.kt:80-81` `assertHeightIsEqualTo(56.dp)`, `onNodeWithText("contrato.pdf")`; `AttachmentsInEditorTest.kt:141` `attachment_card:contrato.pdf` displayed | PASS (the icon is not asserted; non-spec-defined detail) |

### ANX-03 (P1: abrir e remover)

| AC | Spec-defined outcome | `file:line` + assertion | Result |
| -- | -------------------- | ----------------------- | ------ |
| 1 tap opens in the system app | `FileOpener` gets the right file (decoded name) | `ui/editor/OpenAttachmentTest.kt:55` `assertEquals(listOf(File(root,"anexos/a.png")), fileOpener.opened)`; `:64` `"anexos/meu contrato.pdf"` (`%20` decoded) | PASS |
| 2 no app: message | exact "Nenhum app para abrir este arquivo" | `OpenAttachmentTest.kt:74` `onNodeWithText("Nenhum app para abrir este arquivo").assertIsDisplayed()` | PASS |
| 3 long press menu | "Abrir" then "Remover da nota" | `AttachmentBlockTest.kt:122-124` both displayed, `open.top < remove.top`; `OpenAttachmentTest.kt:83-85` Abrir from the menu opens | PASS |
| 4 remove deletes the line, file stays | text `"Nota\nfim"`, file kept | `ui/editor/RemoveAttachmentTest.kt:78` `field.assertTextEquals("Nota\nfim")`; `:81` saved `.md`; `:82` `assertArrayEquals(byteArrayOf(1,2,3), file.readBytes())`; `AttachmentActionsTest.kt:~56-58,63-65` | PASS |
| 5 Desfazer restores | text and image back | `RemoveAttachmentTest.kt:97-98` `assertTextEquals(text)`, `attachment_image:a.png` displayed; `:100` saved | PASS |
| 6 missing file: card | "Arquivo não encontrado" + name, tap does nothing | `AttachmentBlockTest.kt:107-108,111` text, name, `opens == 0`; `OpenAttachmentTest.kt:94` `assertEquals(emptyList<File>(), opened)`; `AttachmentsInEditorTest.kt:148` `attachment_missing:sumiu.png` | PASS |

### ANX-04 (P2: câmera)

| AC | Spec-defined outcome | `file:line` + assertion | Result |
| -- | -------------------- | ----------------------- | ------ |
| 1 Câmera opens the camera | request is CAMERA | `AttachPanelTest.kt:154` `assertEquals(listOf(AttachmentSource.CAMERA), requests)`. The manifest has no CAMERA permission (grep of `AndroidManifest.xml` returned none) | PASS |
| 2 name `Foto AAAA-MM-DD HH-mm-ss.jpg`, local time, link | exact name | `AttachPanelTest.kt:155` `listOf("Foto 2026-11-23 14-05-33.jpg")`; `:156` link with `%20`; `AttachmentsTest.kt:119-120` (zone applied: `14-05-33` vs `17-05-33`) | PASS |
| 3 back without a photo | text intact, no file | `AttachPanelTest.kt:170-172` `field.assertTextEquals("Nota")`, `files()` empty after Camera cancel | PASS |
| 4 no camera app | exact "Nenhum app de câmera" | `AttachPanelTest.kt:195` `onNodeWithText("Nenhum app de câmera").assertIsDisplayed()` | PASS |

### ANX-05 (P2: miniatura e prévia)

| AC | Spec-defined outcome | `file:line` + assertion | Result |
| -- | -------------------- | ----------------------- | ------ |
| 1 thumbnail 48dp square, centre-cropped, to the right | 48dp x 48dp | `ui/notes/NoteThumbnailTest.kt:50` `assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)`; absent when there is no image (`:57`), missing file (`:64`), undecodable (`:73`). Centre-crop is not asserted (mutant M13 survived); position on the right is not asserted | PASS for 48dp; GAP G1 for crop |
| 2 locked note: no thumbnail | none | `NoteThumbnailTest.kt:82` `assertEquals(0, thumbnails())` with the note locked in the folder list. The same gate in the trash list (`NotesScreen.kt:397`) is not tested (mutant M14 survived) | PASS (folder list); GAP G3 (trash list) |
| 3 preview omits image links, shows file text | `"antes depois"`, `"contrato.pdf"` | `domain/PreviewTest.kt:57-58` `assertEquals("antes depois", previewOf(..))`, `assertEquals("", previewOf("T\n![](anexos/a.jpg)"))`; `:63-64` `assertEquals("contrato.pdf", ..)` | PASS |

### ANX-06 (P2: backup e lixeira)

| AC | Spec-defined outcome | `file:line` + assertion | Result |
| -- | -------------------- | ----------------------- | ------ |
| 1 zip has `anexos/<nome>` byte for byte | entries and bytes | `data/BackupServiceTest.kt:136-143` `assertEquals(listOf("A.md","anexos/foto.jpg","anexos/meu contrato.pdf"), keys.sorted())`, `assertArrayEquals(photo, entries["anexos/foto.jpg"])` | PASS |
| 2 restore copies the missing ones, keeps existing | a new one is created, an existing one with different bytes is kept | `data/RestoreServiceTest.kt:411-415` `assertArrayEquals(photo, bytesOf("anexos/foto.jpg"))`; `:418-422` `assertEquals("meu", ..)` and `"o"` for the new one | PASS |
| 3 trashing keeps files | file kept, also after restore | `data/NoteRepositoryTest.kt:620-627` `assertEquals(listOf("a.jpg"), attachmentNames())` twice | PASS |
| 4 delete forever / empty trash deletes orphans only | orphans deleted; files cited by a folder note or another trashed note kept | `NoteRepositoryTest.kt:631` (orphan deleted: `emptyList`), `:641` (kept by a folder note), `:652` (kept by another trashed note, then deleted), `:665` (`listOf("c.png")` after empty), `:679` (a file never cited is kept); `AttachmentStoreTest.kt:~96-99` | PASS |

### Edge cases

| Edge case | `file:line` + assertion | Result |
| --------- | ----------------------- | ------ |
| Text beside the link is plain text | `AttachmentsTest.kt:64-66` `emptyList` for `veja ![]…`, `![]… veja`, `- ![]…`; `AttachmentsInEditorTest.kt:133-134` no `attachment_image`, text length unchanged | PASS |
| Image exists but cannot be decoded: file card with name | `AttachmentBlockTest.kt:98-100` card shown, image node absent, name shown; `AttachmentsInEditorTest.kt:156-157`; `AttachmentInfoTest.kt:49` `AttachmentKind.File` for non-image bytes | PASS |
| `![[x.png]]` / `http(s)://` is plain text | `AttachmentsTest.kt:78-81` `emptyList` for `![[x.png]]`, `http`, `https`, `mailto`. Tested at the domain level only; the editor consumes `attachmentLines`, so the chain is covered by AC 6 tests | PASS |
| Trash note screen draws them, no long-press menu | `ui/trash/TrashAttachmentsTest.kt:49-51` image and text around it; `:58` tap opens; `:66-67` no "Remover da nota" or "Abrir" after the long press; `AttachmentBlockTest.kt:150-151`. A file card or missing card in the trash is not tested; it shares the same composable | PASS |

**Status**: 7/7 ACs and 4/4 edge cases have `file:line` evidence with exact strings, 48/56/400dp, `nome 2.ext`, `Foto ….jpg`, `%20` and the 5-button order. Spec-precision gaps G1-G4 flagged below.

---

## Declared deviations (judged against the spec)

| Deviation | Verdict |
| --------- | ------- |
| Cursor on an image line inserts 2 zero-width chars instead of `"\n"+ZWSP` (`editor/AttachmentTransformation.kt:30`) | ACCEPTED. The spec-visible outcome of AC 6/7 is unchanged: text `![](…)` above the image, text length +2, offsets mapped, tasks and dividers below still work (`AttachmentTransformationTest.kt:58,67-82`; `AttachmentsInEditorTest.kt:115-125,161-203`; mutant M6 killed). The `design.md` text should be updated to match the code. |
| NoApp for Imagem/Arquivo shows "Não foi possível anexar o arquivo" (`EditorScreen.kt:318`) | ACCEPTED, but untested. The spec defines a NoApp message only for the camera ("Nenhum app de câmera"), so reusing the generic failure message is within the spec. Only the camera branch is asserted (`AttachPanelTest.kt:192-196`). G4. |
| "Arquivo não encontrado" card has long-press "Remover da nota" (not in the spec) | ACCEPTED. It is additive and does not contradict AC 3 (which names image and file cards) or AC 6 (tap does nothing). It is untested: `AttachmentBlockTest.kt:105-113` only taps, and `RemoveAttachmentTest` uses an existing image. G4. |
| Restore skips `anexos/` names containing `..`, so `a..b.jpg` is skipped too (`RestoreService.kt:100`) | ACCEPTED with a note. It is a safe path-traversal guard (`RestoreServiceTest.kt:426-440`), but it silently drops a legitimate file name that a backup (which includes everything) contains. This is a rare data-loss edge in ANX-06 AC 2, which says "cada anexo do zip". Suggest an exact-segment check (`name != ".."`), since `/` and `\` are already rejected. |

---

## Discrimination Sensor

Depth: P0-style (data integrity), 15 behavior-level mutations in an isolated worktree (`git worktree add ... HEAD`, removed with `--force`). Tests run per mutant on the relevant classes. Compile errors: 0 for every row below (one early mutant that did not compile was discarded and redone as M3).

| # | File:line | Mutation | Test classes run | Killed? |
| - | --------- | -------- | ---------------- | ------- |
| M1 | `data/NoteRepository.kt:155` | orphan cleanup ignores the trash: `remaining = store.listNotes()` only (deletes a file still cited by a trashed note) | NoteRepositoryTest | Killed (1 failed) |
| M2 | `domain/Attachments.kt` (`uniqueAttachmentName`) | collision counter `n = 2` becomes `3` (off by one) | AttachmentsTest, AttachmentStoreTest | Killed (2 failed) |
| M3 | `domain/Preview.kt` | preview keeps the image link (drop `IMAGE_LINK` removal) | PreviewTest | Killed (1 failed) |
| M4 | `ui/notes/NotesScreen.kt:415` | thumbnail shown for a locked note (`if (locked) null` becomes `if (false)`) | NoteThumbnailTest | Killed (1 failed) |
| M5 | `editor/AttachmentActions.kt:21` | link not on its own line (drop the `"\n"` before the link) | AttachmentActionsTest, AttachPanelTest | Killed (9 failed) |
| M6 | `editor/AttachmentTransformation.kt` (`originalToTransformed`) | offset-mapping shift `it < offset` becomes `it <= offset` | AttachmentTransformationTest, AttachmentsInEditorTest | Killed (6 failed) |
| M7 | `data/BackupService.kt:37` | backup omits `anexos/` (`.take(0)`) | BackupServiceTest | Killed (1 failed) |
| M8 | `data/RestoreService.kt:106` | restore overwrites an existing attachment (remove the `exists() continue`) | RestoreServiceTest | Killed (1 failed) |
| M9 | `domain/Attachments.kt` (`attachmentMarkdown`) | spaces not encoded as `%20` | AttachmentsTest, AttachPanelTest | Killed (4 failed) |
| M10 | `ui/attachments/AttachmentBlock.kt:50` | max image height 400dp becomes 500dp | AttachmentBlockTest | Killed (2 failed) |
| M11 | `domain/Attachments.kt` (`CAMERA_FORMAT`) | `HH-mm-ss` becomes `HH.mm.ss` | AttachmentsTest | Killed (1 failed) |
| M12 | `ui/notes/NotesScreen.kt:620` | thumbnail 48dp becomes 56dp | NoteThumbnailTest | Killed (1 failed) |
| M13 | `ui/notes/NotesScreen.kt:635` | thumbnail `ContentScale.Crop` becomes `Fit` (no centre-crop) | NoteThumbnailTest | **Survived** |
| M14 | `ui/notes/NotesScreen.kt:397` | thumbnail shown for a locked note in the trash list | NoteThumbnailTest, *Search*, *Selection* | **Survived** |
| M15 | `ui/attachments/AttachmentBlock.kt` (`Image(... ContentScale.Fit)`) | editor image stretched (`FillBounds`), proportion/centring lost | AttachmentBlockTest, AttachmentsInEditorTest | **Survived** |

**Result**: 15 injected, 12 killed, 3 survived (iteration 1; all 3 killed in iteration 2).

The real working tree was never edited. `git status --porcelain` after cleanup is byte-identical to the baseline taken before the sensor; `git worktree list` shows only the main tree.

---

## Code Quality

| Principle | Status |
| --------- | ------ |
| Minimum code | OK. Platform adapters and fakes are small and each is used. |
| Surgical changes | OK. Touched settings, toolbar, notes list, trash screen and `shared_files.xml` all trace to ANX-05/06/07. |
| No scope creep | One addition outside the spec: long-press "Remover da nota" on the missing card (declared). |
| Matches patterns | OK (Fake* platform doubles, `TestApp`, tag constants). |
| Spec-anchored outcome check | OK except G1-G4. |
| Every test maps to a spec requirement | OK. Tests carry ANX-xx comments; `AttachmentInfoTest.fakeFollowsTheSameKindRules` is a fake-contract test supporting ANX-01..03. |
| Documented guidelines followed | none - strong defaults applied. |

---

## Gate Check

- **Gate command**: `./gradlew :app:testDebugUnitTest :app:lintDebug` (run in the real tree, once as a normal run and once with `--rerun-tasks` to rule out cached results)
- **Result**: 1069 tests, 1069 passed, 0 failed, 0 errors, 0 skipped. Lint: exit 0, 0 issues.
- **Test count after feature**: 1069 (expected 1069, matches)
- **Skipped tests**: none
- **Failures**: none
- Test removals in the diff are the Tag/Esconder teclado/`addTagsAt` tests (FormatActionsTest -36 lines, SettingsTest); they were replaced by the ANX-07 assertions at `EditorToolbarTest.kt:60-72`, `GeneralSettingsScreenTest.kt:180-186` and `SettingsTest.oldAddTagsAtValueIsIgnored`. Justified; no weakened assertions found.

---

## Fix Plans

### Fix 1: Assert the thumbnail is centre-cropped (G1, M13) - Minor
- **Root cause**: `NoteThumbnailTest` only asserts size and presence.
- **Fix task**: with an `ImageBitmap` of 2:1 whose left and right halves have different colours, render `NoteThumbnail` and assert the pixel at the centre and that the sides are cropped (or assert the `ContentScale.Crop` effect through a pixel sample).
- **Verify**: re-run M13 (`Crop` becomes `Fit`) and expect it killed.

### Fix 2: Assert ratio and centring of a tall image in the editor (G2, M15) - Minor
- **Root cause**: `AttachmentBlockTest.tallImageIsAtMost400dp` asserts only the 400dp height of the container node.
- **Fix task**: for a 500x2000 image at 300dp, assert the drawn image is 100dp wide and horizontally centred (render a bitmap with a distinct colour and sample pixels left/centre/right), and that a 1000x500 image fills the node.
- **Verify**: re-run M15 (`Fit` becomes `FillBounds`) and expect it killed.

### Fix 3: Locked note in the trash list shows no thumbnail (G3, M14) - Minor
- **Fix task**: in `NoteThumbnailTest` (or a trash-list test) lock a trashed note holding an image and assert `thumbnails() == 0` in the trash list.
- **Verify**: re-run M14 and expect it killed.

### Fix 4 (optional, spec-precision): untested declared behaviour (G4)
- Add tests for: NoApp on Imagem/Arquivo shows "Não foi possível anexar o arquivo"; long-press on the missing card offers "Remover da nota"; the platform contract values (`PickVisualMedia.ImageOnly`, `"*/*"`, `TakePicture` without a CAMERA permission) in an instrumented test or by exposing the mapping as a pure function. Consider narrowing the `..` rule in restore to an exact `..` segment.

### Spec-precision gaps flagged
- G1: "recortada no centro" (ANX-05 AC 1) is asserted only by size.
- G2: "proporção mantida ... centralizada" for a tall image (ANX-01 AC 6 and Assumptions) is asserted only by the container height.
- G3: "nota bloqueada não mostra miniatura" is tested only for the folder list, not the trash list.
- G4: ANX-01 AC 2 / ANX-02 AC 1 (picker mime constraints) have no unit evidence; the spec does not define a NoApp message for Imagem/Arquivo.

---

## Requirement Traceability Update

| Requirement | Previous Status | New Status |
| ----------- | --------------- | ---------- |
| ANX-01 | Implementing | Needs strengthening (G2) |
| ANX-02 | Implementing | Verified (G4 note) |
| ANX-03 | Implementing | Verified |
| ANX-04 | Implementing | Verified |
| ANX-05 | In Design | Needs strengthening (G1, G3) |
| ANX-06 | Implementing | Verified |
| ANX-07 | Implementing | Verified |

---

## Summary

**Overall (iteration 1)**: not passing (minor, test-strength only; no AC is functionally broken). Superseded by Iteration 2: PASS.

**Spec-anchored check**: 7/7 ACs and 4/4 edge cases matched the spec outcome | 4 spec-precision gaps (G1-G4)
**Sensor**: 12/15 mutations killed, 3 survived (M13, M14, M15)
**Gate**: 1069 passed, 0 failed, lint clean

**What works**: insertion rules, name collisions, `%20`, offset mapping, open/remove/undo, backup/restore, orphan cleanup, the toolbar, and the exact messages, all discriminated by the tests.

**Issues found**: the three visual outcomes in Fix 1-3 are not asserted.

**Next steps**: implement Fix 1-3 (and optionally Fix 4), then re-verify (1 of at most 3 iterations).


---

## Iteration 2 (scoped re-verification)

**Date**: 2026-11-23
**Diff range**: `ac89f5b..8f24c73` (fixes in `afb255c`, `8f24c73`)
**Verdict**: PASS

### Mutants re-run (isolated worktree, removed with `--force`)

| # | Mutation | Test class | Result |
| - | -------- | ---------- | ------ |
| M13 | thumbnail `Crop` becomes `Fit` (`NotesScreen.kt:635`) | NoteThumbnailTest | Killed (`thumbnailIsCenterCropped`) |
| M14 | thumbnail shown for a locked note in the trash list (`NotesScreen.kt:397`) | NoteThumbnailTest | Killed (`lockedNoteInTheTrashHasNoThumbnail`) |
| M15 | editor image `Fit` becomes `FillBounds` (`AttachmentBlock.kt:98`) | AttachmentBlockTest, AttachmentsInEditorTest | Killed (`tallImageKeepsItsProportionCentered`) |
| D1 | dividers drawn without `originalToTransformed` (`EditorScreen.kt:503`) | AttachmentsInEditorTest | Killed (`dividerBelowTheImageStaysOnItsLine`) |
| D3 | extra divider line drawn at the block line | AttachmentsInEditorTest | Survived, equivalent: the divider is drawn with `drawBehind` on the field and the image block is an overlay above it, so a line there is never visible. Not a user-observable behavior. |
| R1 | restore accepts `..` as a name (`RestoreService.kt` `isAttachmentName`) | RestoreServiceTest | Killed (`restoreIgnoresAttachmentNamesWithFoldersOrDotDot`) |

6 injected, 5 killed, 1 survived (D3, equivalent). The real tree `git status --porcelain` equals the baseline.

### Gaps

- G1 (M13), G2 (M15), G3 (M14): closed, mutants killed.
- Restore `..` guard: fixed in `RestoreService.kt` (only `.` or `..` as a whole name is refused); `a..b.jpg` restored, tested.
- G4 NoApp for Imagem/Arquivo and long press on the missing card: now tested (`AttachPanelTest.noGalleryOrFilesAppCannotAttach`, `noFilesAppCannotAttach`, `AttachmentBlockTest.missingCardLongPressOffersOnlyRemove`).
- G4 picker constraints (`PickVisualMedia.ImageOnly`, `"*/*"`): moved to device UAT. Accepted: it is an Activity-result contract constant with no logic, the unit level already asserts the `AttachmentSource` requested.
- Divider test change (`AttachmentsInEditorTest`): not weakened. The fake image is now solid red, so "no divider over the image" compares the block middle with the image colour sampled inside the block; a visible line would change those pixels. The preceding "no divider on its line" assertion and the offset-mapping mutant D1 still discriminate.
- `design.md` now records the two-ZWSP deviation.

### Gate

**Result**: PASS. `./gradlew :app:testDebugUnitTest :app:lintDebug`: 1075 tests, 1075 passed, 0 failed, 0 errors, 0 skipped. Lint exit 0.

### Device UAT list

1. Imagem opens the system gallery picker limited to images.
2. Arquivo opens the picker with any file type.
3. Câmera takes a photo with no CAMERA permission prompt, name `Foto AAAA-MM-DD HH-mm-ss.jpg`.
4. Pick/take, open (tap) and remove + Desfazer on a real image and PDF.
5. Thumbnail looks centre-cropped in the notes list; no thumbnail on locked notes (folder and trash).
6. Cursor on the image line: text `![](...)` above the image, no extra blank line.
7. Backup then restore on the phone keeps `anexos/`.

### Lessons

L-024..L-028 stay as candidates: the lessons layer has no resolve action, and each has one feature of evidence. No new grounded failure in this iteration, so none added.

## Device UAT

**Result**: PASS. O usuário conferiu no celular (Galaxy M53, Android 16) em 2026-11-23 e aprovou ("esta tudo certo").
