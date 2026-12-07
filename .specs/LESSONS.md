# LESSONS - auto-maintained by scripts/lessons.py

> Machine-owned. Do NOT hand-edit. Changes are overwritten on the next `lessons.py` write.
> Canonical state lives in `.specs/lessons.json`. Edit lessons only via the script.
> promote_threshold=2 distinct features · window_days=45 · quarantine_threshold=2

## Confirmed (load these at Specify/Design)

Corroborated across multiple features. Safe to apply as guidance.

### L-005 - Define user-visible display formats such as relative dates explicitly in the spec instead of leaving them to the implementer
- signal: `spec_precision_gap` · recurrence: 3 feature(s) · scope: `spec` · harmful: 1
- features: notas-nucleo, busca, configuracoes
- evidence: NOTA-05 AC9 (spec) (+2 more)
- last seen: 2026-11-20T12:33:48Z

### L-006 - When a criterion depends on IME visibility, name a testable proxy in the design and plan device UAT for the real signal
- signal: `spec_deviation` · recurrence: 2 feature(s) · scope: `ui` · harmful: 0
- features: notas-nucleo, busca
- evidence: SPEC_DEVIATION app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt:96 (ui) (+1 more)
- last seen: 2026-11-20T02:45:49Z

### L-009 - Give decorative icons named in a criterion a test-visible identity or list them as an explicit UAT item
- signal: `ac_gap` · recurrence: 2 feature(s) · scope: `ui` · harmful: 0
- features: editor-categorias, visual-bear
- evidence: CAT-01 AC7; app/src/main/java/dev/thoughtsky/app/ui/notes/TagDrawer.kt:53 (ui) (+1 more)
- last seen: 2026-11-20T18:45:49Z

## Candidates (under observation - do NOT load as guidance yet)

Seen once or not yet corroborated. Tracked, not trusted.

### L-001 - Test each exclusion rule with an input that would match if that rule alone were removed, not one already rejected by another rule
- signal: `surviving_mutant` · recurrence: 1 feature(s) · scope: `domain` · harmful: 0
- features: notas-nucleo
- evidence: M11 app/src/main/java/dev/thoughtsky/app/domain/TagParser.kt:22 (domain)
- last seen: 2026-11-18T20:43:39Z

### L-002 - Cover state-survives-configuration-change criteria with an activity recreate test that asserts the preserved state
- signal: `ac_gap` · recurrence: 1 feature(s) · scope: `ui` · harmful: 0
- features: notas-nucleo
- evidence: TEMA-01 AC3 (ui)
- last seen: 2026-11-18T20:43:39Z

### L-003 - Assert every part of a conjunctive criterion; evidence for one half does not cover the other
- signal: `ac_gap` · recurrence: 1 feature(s) · scope: `ui` · harmful: 0
- features: notas-nucleo
- evidence: TEMA-01 AC4 app/src/test/java/dev/thoughtsky/app/ui/theme/ThemeTest.kt:43 (ui)
- last seen: 2026-11-18T20:43:39Z

### L-004 - When a criterion requires the soft keyboard, inject a fake keyboard controller and assert show or hide was requested
- signal: `ac_gap` · recurrence: 1 feature(s) · scope: `ui` · harmful: 0
- features: notas-nucleo
- evidence: NOTA-01 AC1 app/src/main/java/dev/thoughtsky/app/ui/editor/EditorScreen.kt:134 (ui)
- last seen: 2026-11-18T20:43:39Z

### L-007 - Check that components named in the design match the interaction the spec criterion describes before writing tasks
- signal: `spec_deviation` · recurrence: 1 feature(s) · scope: `design` · harmful: 0
- features: notas-nucleo
- evidence: SPEC_DEVIATION app/src/main/java/dev/thoughtsky/app/ui/notes/NotesScreen.kt:186 (design)
- last seen: 2026-11-18T20:43:39Z

### L-008 - When a per-note protection follows the note into another state, enforce and test it on every screen that lists or opens notes in that state
- signal: `ac_gap` · recurrence: 1 feature(s) · scope: `ui` · harmful: 0
- features: editor-categorias
- evidence: LOCK-02 AC3/AC4; app/src/main/java/dev/thoughtsky/app/ui/trash/TrashNoteScreen.kt:90 (ui)
- last seen: 2026-11-19T14:29:41Z

### L-010 - State in the spec any extra markup an insertion adds to stay valid markdown, such as a blank line before a divider
- signal: `spec_precision_gap` · recurrence: 1 feature(s) · scope: `spec` · harmful: 0
- features: editor-categorias
- evidence: BAR-03 AC8 DIVIDER; editor/BlockActionsTest.kt:91 (spec)
- last seen: 2026-11-19T14:29:41Z

### L-011 - When a guard is duplicated into a second component, test the guard in every copy, not only the first
- signal: `surviving_mutant` · recurrence: 1 feature(s) · scope: `ui` · harmful: 0
- features: editor-categorias
- evidence: validation.md S11 app/src/main/java/dev/thoughtsky/app/ui/LockedNoteGate.kt:43 (ui)
- last seen: 2026-11-19T14:58:49Z

### L-012 - When a per-note protection and a content-derived filter both apply, state in the spec which one wins for protected notes
- signal: `spec_precision_gap` · recurrence: 1 feature(s) · scope: `spec` · harmful: 0
- features: busca
- evidence: validation.md G1 SRCH-05 AC1 vs SRCH-07 AC2 domain/Search.kt:96-98 (spec)
- last seen: 2026-11-20T02:45:49Z

### L-013 - When a spec promises defaults leave the app unchanged, check every new default value against the current hardcoded values and resolve any mismatch in the spec
- signal: `spec_precision_gap` · recurrence: 1 feature(s) · scope: `spec` · harmful: 0
- features: configuracoes
- evidence: spec.md Goals/Success criterion 1 vs Assumptions (margem 16, altura 1,6) + TIP-01 AC4 (spec)
- last seen: 2026-11-20T12:33:43Z

### L-014 - Cover each SPEC_DEVIATION behaviour with its own test, not only the behaviour the spec lists
- signal: `spec_deviation` · recurrence: 1 feature(s) · scope: `editor` · harmful: 0
- features: configuracoes
- evidence: MarkdownHighlighter.kt:80 SPEC_DEVIATION (hides * of *italic*) (editor)
- last seen: 2026-11-20T12:33:43Z

### L-015 - Assert lock-session state after editor actions that keep the note open, not only the route
- signal: `surviving_mutant` · recurrence: 1 feature(s) · scope: `ui` · harmful: 0
- features: menu-nota
- evidence: validation.md M27 (EditorScreen.kt toggleArchive) (ui)
- last seen: 2026-11-20T14:06:51Z

### L-016 - State in the spec whether inline tags count as text or as markup for plain-text output and statistics
- signal: `spec_precision_gap` · recurrence: 1 feature(s) · scope: `spec` · harmful: 0
- features: menu-nota
- evidence: validation.md note 1 (SHARE-01 AC4, INFO-01 AC2) (spec)
- last seen: 2026-11-20T14:06:51Z

### L-017 - When a screen passes state to a renderer only under a UI condition such as focus, test the screen with that condition false, not only the renderer with a null input
- signal: `surviving_mutant` · recurrence: 1 feature(s) · scope: `ui` · harmful: 0
- features: markdown-vivo
- evidence: validation.md M13 EditorScreen.kt:171 (ui)
- last seen: 2026-11-20T15:06:46Z

### L-018 - When a spec changes a setting default, state whether installs that already stored the old value keep it or migrate
- signal: `spec_precision_gap` · recurrence: 1 feature(s) · scope: `spec` · harmful: 0
- features: markdown-vivo
- evidence: validation.md Fix 2 SettingsStore.kt:44-51 (spec)
- last seen: 2026-11-20T15:06:46Z

### L-019 - When a screen is merged into another, state in the spec where the user lands after each action that used to return to the old screen
- signal: `spec_precision_gap` · recurrence: 1 feature(s) · scope: `spec` · harmful: 0
- features: visual-bear
- evidence: validation.md note 1 (VIS-04, list after Restaurar) (spec)
- last seen: 2026-11-20T18:45:49Z

### L-020 - Keep UI framework types out of domain function signatures named in the design
- signal: `spec_deviation` · recurrence: 1 feature(s) · scope: `design` · harmful: 0
- features: visual-bear
- evidence: SPEC_DEVIATION app/src/main/java/dev/thoughtsky/app/domain/NewNote.kt:39 (design)
- last seen: 2026-11-20T18:45:50Z

### L-021 - When a criterion says an action asks for confirmation, write the dialog title, body and button labels in the spec
- signal: `spec_precision_gap` · recurrence: 1 feature(s) · scope: `spec` · harmful: 0
- features: dados
- evidence: validation.md note 1: ui/settings/AdvancedSettingsScreen.kt:46-48 (ADV-01 AC3) (spec)
- last seen: 2026-11-21T04:09:28Z

### L-022 - For every file picker criterion, list the exact MIME types offered and any extension filter in the spec
- signal: `spec_precision_gap` · recurrence: 1 feature(s) · scope: `spec` · harmful: 0
- features: dados
- evidence: validation.md note 2: platform/RealDataActions.kt:32 (IMP-01 AC1) (spec)
- last seen: 2026-11-21T04:09:28Z

### L-023 - Assert count-based plural messages at N=2 as well as N=1 and a larger N
- signal: `surviving_mutant` · recurrence: 1 feature(s) · scope: `ui` · harmful: 0
- features: selecao
- evidence: validation.md M10 (SelectionMenuTest.kt:210) (ui)
- last seen: 2026-11-21T05:33:43Z

### L-024 - Assert how an image is cropped or fitted (pixel sample), not only the size of its container
- signal: `surviving_mutant` · recurrence: 1 feature(s) · scope: `ui` · harmful: 0
- features: anexos
- evidence: M13 NotesScreen.kt:635 (ui)
- last seen: 2026-11-23T15:36:22Z

### L-025 - When a privacy gate is applied in several list views, test it in each view
- signal: `surviving_mutant` · recurrence: 1 feature(s) · scope: `ui` · harmful: 0
- features: anexos
- evidence: M14 NotesScreen.kt:397 (ui)
- last seen: 2026-11-23T15:36:22Z

### L-026 - Assert the drawn content's proportion and alignment, not only the bounding node height
- signal: `surviving_mutant` · recurrence: 1 feature(s) · scope: `ui` · harmful: 0
- features: anexos
- evidence: M15 AttachmentBlock.kt Image ContentScale (ui)
- last seen: 2026-11-23T15:36:22Z

### L-027 - Expose platform contract values (mime filters, permissions) as testable constants or assert them in an instrumented test
- signal: `spec_precision_gap` · recurrence: 1 feature(s) · scope: `platform` · harmful: 0
- features: anexos
- evidence: G4 AttachmentPicker.kt:68-69 (platform)
- last seen: 2026-11-23T15:36:22Z

### L-028 - Update design.md when the implementation changes a declared mechanism, so the deviation does not outlive the task
- signal: `spec_deviation` · recurrence: 1 feature(s) · scope: `editor` · harmful: 0
- features: anexos
- evidence: AttachmentTransformation.kt:30 (editor)
- last seen: 2026-11-23T15:36:22Z

### L-029 - Escape `{` and `}` in every Regex: Android's ICU rejects a bare `}` that the JVM of the unit tests accepts
- signal: `crash_on_device` · recurrence: 1 feature(s) · scope: `domain` · harmful: 0
- features: modelos
- evidence: Templates.kt:13 (`\{\{...}}` crashed on the phone with PatternSyntaxException; 1315 JVM tests passed)
- last seen: 2026-12-05T17:30:00Z

## Quarantined (failed when applied - ignore)

A confirmed lesson that recurred alongside failure. Kept for the maintainer to review.

_none_
