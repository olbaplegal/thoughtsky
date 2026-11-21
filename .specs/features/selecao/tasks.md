# Seleção de Várias Notas — Tasks

## Execution Protocol (MANDATORY -- do not skip)

Implement these tasks with the `tlc-spec-driven` skill: **activate it by name and follow its Execute flow and Critical Rules.** Do not search for skill files by filesystem path. The skill is the source of truth for the full flow (per-task cycle, sub-agent delegation, adequacy review, Verifier, discrimination sensor).

**If the skill cannot be activated, STOP and tell the user - do not proceed without it.**

---

**Design**: inline (sem design.md: estado de seleção no `NotesViewModel`, operações em lote no repositório, barra do topo alternada na `NotesScreen`; reusa `NoteOutput`, `authenticateToUnlock`, snackbar com Desfazer e o diálogo de confirmação da lixeira)
**Status**: Done

---

## Test Coverage Matrix

> Inferred from the existing suite (911 tests). Guidelines: none - strong defaults. Lessons: L-001, L-002, L-008, L-011, L-014, L-017, L-019.

| Code Layer | Required Test Type | Coverage Expectation | Location Pattern | Run Command |
| ---------- | ------------------ | -------------------- | ---------------- | ----------- |
| ViewModel / repositório | unit | Todas as transições de seleção e operações em lote, com desfazer | `app/src/test/java/dev/thouthsky/app/{ui,data}/**/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| Telas | ui (Robolectric) | Caminho feliz + cancelamento + mensagens exatas de cada AC | `app/src/test/java/dev/thouthsky/app/ui/**/*Test.kt` | `./gradlew :app:testDebugUnitTest` |

## Gate Check Commands

| Gate Level | When to Use | Command |
| ---------- | ----------- | ------- |
| Quick | Tarefas com testes | `./gradlew :app:testDebugUnitTest` |
| Full | Fim de fase | `./gradlew :app:testDebugUnitTest :app:lintDebug` |
| Build | Última tarefa | `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` |

---

## Execution Plan

### Phase 1: Seleção

```
T1 → T2 → T3 → T4 → T5 → T6
```

---

## Task Breakdown

### T1: Estado de seleção e operações em lote

**What**: Seleção no `NotesViewModel` (entrar, alternar, sair, sair ao esvaziar/trocar de lista/nota sumir) e operações em lote (fixar/desafixar, lixeira + desfazer de todas, arquivar + desfazer, bloquear, desbloquear, restaurar, apagar para sempre).
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/NotesViewModel.kt` (modify)
**Depends on**: None
**Reuses**: `NoteRepository` (exclusive), `NoteMeta`
**Requirement**: SEL-01, SEL-02, SEL-03, SEL-05
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: transições; "Fixar" vs "Desafixar" (misto → Fixar); lixeira de N e desfazer devolve todas; arquivar/desarquivar N; bloquear N (misto bloqueia as que faltam); restaurar N com ` 2` e marcas; apagar N remove arquivos e registros; nota que some sai da seleção
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(ui): estado de seleção e ações em lote`

---

### T2: Remover o deslizar

**What**: Tirar o revelar-ao-deslizar da lista e da lixeira.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/NotesScreen.kt` (modify)
**Depends on**: T1
**Reuses**: -
**Requirement**: SEL-04
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: deslizar para os dois lados não revela botões nem muda nada; testes antigos de deslizar substituídos (listar no relatório)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(ui): remover ações por deslizar`

---

### T3: Modo de seleção na lista

**What**: Toque longo entra; barra do topo com seta, "N selecionadas", Fixar/Lixeira/⋮; esconde lupa, ☰ e Nova nota; toque alterna; linha selecionada com fundo e ✓; voltar do Android e gaveta saem.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/SelectionBar.kt`
**Depends on**: T2
**Reuses**: `NotesViewModel`
**Requirement**: SEL-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: cada AC de SEL-01 (strings e ordem exatas, botões escondidos, alternar, ✓ e fundo, saídas)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(ui): modo de seleção na lista`

---

### T4: Fixar e Lixeira na barra

**What**: Botões da barra com mensagens e Desfazer.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/SelectionBar.kt` (modify)
**Depends on**: T3
**Reuses**: snackbar com Desfazer
**Requirement**: SEL-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: Fixar/Desafixar; "Nota movida para a lixeira" vs "N notas movidas para a lixeira"; Desfazer devolve todas; arquivos conferidos
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(ui): fixar e mandar para a lixeira em lote`

---

### T5: ⋮ do modo de seleção

**What**: Arquivar/Desarquivar, Bloquear/Desbloquear (autenticação única), Compartilhar/Copiar como/Exportar só com 1 (autenticação se bloqueada); remove o antigo menu do toque longo.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/SelectionMenu.kt`
**Depends on**: T4
**Reuses**: `NoteOutput`, `authenticateToUnlock`
**Requirement**: SEL-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: itens e separador; desabilitados com >1; "Nota arquivada"/"N notas arquivadas" + Desfazer; bloquear sem credencial; desbloquear pede 1 vez, cancelar não muda; 1 nota bloqueada: compartilhar/copiar/exportar cancelado não faz nada e autenticado faz (L-008/L-011); testes antigos do menu de toque longo substituídos (listar)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: ui
**Gate**: full
**Status**: ✅ Complete
**Commit**: `feat(ui): menu do modo de seleção`

---

### T6: Seleção na Lixeira

**What**: Modo na Lixeira com Restaurar e Apagar para sempre (confirmação), sem ⋮/lupa/☰, menu do título indisponível.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/TrashSelectionBar.kt`
**Depends on**: T5
**Reuses**: T1, diálogo de confirmação
**Requirement**: SEL-05
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: cada AC de SEL-05 (strings exatas, "Nota restaurada"/"N notas restauradas", confirmação singular/plural, cancelar mantém modo, arquivos e registros removidos, nenhum texto de nota bloqueada exibido)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

**Tests**: ui
**Gate**: build
**Status**: ✅ Complete
**Commit**: `feat(ui): seleção na lixeira para restaurar ou apagar`

---

## Validation Tables

| Tasks | Layer | Matrix | Task | Status |
| ----- | ----- | ------ | ---- | ------ |
| T1 | ViewModel/repositório | unit | unit | ✅ |
| T2–T6 | telas | ui | ui | ✅ |
