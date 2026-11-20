# Revisão Visual — Tasks

## Execution Protocol (MANDATORY -- do not skip)

Implement these tasks with the `tlc-spec-driven` skill: **activate it by name and follow its Execute flow and Critical Rules.** Do not search for skill files by filesystem path. The skill is the source of truth for the full flow (per-task cycle, sub-agent delegation, adequacy review, Verifier, discrimination sensor).

**If the skill cannot be activated, STOP and tell the user - do not proceed without it.**

---

**Design**: `.specs/features/visual-bear/design.md`
**Status**: Done

---

## Test Coverage Matrix

> Inferred from the existing suite (722 tests). Guidelines: none - strong defaults. Lessons: confirmed L-005, L-006; candidates incl. L-001, L-002, L-008, L-009, L-011, L-014, L-017, L-018.

| Code Layer | Required Test Type | Coverage Expectation | Location Pattern | Run Command |
| ---------- | ------------------ | -------------------- | ---------------- | ----------- |
| domain / editor puro | unit | Todos os ramos; 1:1 com os ACs; edge cases | `app/src/test/java/dev/thouthsky/app/{domain,editor}/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| data | unit | Leitura com data de criação e fallback | `app/src/test/java/dev/thouthsky/app/data/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| Telas | ui (Robolectric) | Caminho feliz + cancelamento + persistência de cada AC visível | `app/src/test/java/dev/thouthsky/app/ui/**/*Test.kt` | `./gradlew :app:testDebugUnitTest` |

## Gate Check Commands

| Gate Level | When to Use | Command |
| ---------- | ----------- | ------- |
| Quick | Tarefas com testes | `./gradlew :app:testDebugUnitTest` |
| Full | Fim de fase | `./gradlew :app:testDebugUnitTest :app:lintDebug` |
| Build | Última tarefa | `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` |

---

## Execution Plan

### Phase 1: Preferências e regras

```
T1 → T2 → T3
```

### Phase 2: Gaveta, lista e lixeira

```
T4 → T5 → T6 → T7
```

### Phase 3: Toque longo, Geral e editor

```
T8 → T9 → T10
```

---

## Task Breakdown

### T1: Preferências novas

**What**: `NoteSort`, `TagOrder`, `NewNoteStart` completo (compatível com TEXT/HEADING1), `keepTagsOnExport`, `AddTagsAt` em `Settings`/`settingsFrom`/`toRaw`.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Settings.kt` (modify)
**Depends on**: None
**Reuses**: padrão de `settingsFrom`
**Requirement**: SORT-01, VIS-06, GER-07, GER-08, GER-09
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: padrões exatos; ida e volta; inválido → padrão (um por chave); "TEXT"→EMPTY e "HEADING1"→H1
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Status**: ✅ Complete

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): preferências de ordem, novas notas e tags`

---

### T2: Ordenar notas e etiquetas

**What**: `Note.createdAt` (store com fallback), `sortNotes`, `orderTags`, aplicados pelo `NotesViewModel`/gaveta conforme as preferências.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Sorting.kt`
**Depends on**: T1
**Reuses**: `sortForList`, `fold`, `buildTagTree`
**Requirement**: SORT-01, VIS-06
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: MODIFIED/CREATED/TITLE com fixadas no topo; TITLE sem acento/maiúscula ("Árvore" < "banana" < "Casa") e empate por modificação; TagOrder TITLE/COUNT (empate por título)/RECENT em todos os níveis; createdAt com fallback; busca mantém a ordem própria
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Status**: ✅ Complete

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): ordenar notas e etiquetas`

---

### T3: Nota nova, tags na exportação, posição da tag, título 4

**What**: `newNoteText`, `isUntouchedNewNote`, `stripTags`, `insertTagAt`, estilo de `####`.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/NewNote.kt`
**Depends on**: T2
**Reuses**: `tagRanges`, `infoDate`, `MarkdownHighlighter`
**Requirement**: GER-07, GER-08, GER-09
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: os 9 inícios com texto e cursor exatos (relógio e fuso fixos); nota intocada descartável; stripTags remove tags e linhas só de tags, mantém o resto; insertTagAt CURSOR/START/END (texto e cursor exatos, nota só com título, nota vazia); `#### ` estilizado como título 4
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Status**: ✅ Complete

**Tests**: unit
**Gate**: full
**Commit**: `feat(domain): início da nota nova, tags na exportação e posição da tag`

---

### T4: Gaveta — topo ⋮, ordem das etiquetas, seleção preenchida

**What**: Topo com ⋮ (7 itens na ordem; backup/restaurar/importar chamam `DataActions`, padrão "Disponível em breve"), submenu de ordem das etiquetas, expandir/recolher todas, seleção `selected`/`onSelected`, sem logo/nome.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/TagDrawer.kt` (modify)
**Depends on**: None (fase anterior concluída)
**Reuses**: `DropdownMenu`, `CircleIconButton`
**Requirement**: VIS-01, VIS-02, VIS-06
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: sem "Thouthsky" na gaveta; ⋮ com os itens na ordem; backup/restaurar/importar chamam o `DataActions` (fake); ordem de etiquetas muda a gaveta e persiste; expandir/recolher todas; item selecionado com fundo `selected` (pixel ou semântica) inclusive Lixeira (a Lixeira só vira seleção no T7; o fundo dela é testado lá)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Status**: ✅ Complete

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): topo da gaveta com menu e seleção preenchida`

---

### T5: Ordenar por (⇕ e título ⌄)

**What**: ⇕ na linha "Notas" e seta ⌄ no título abrindo "Ordenar por" com a atual marcada; aplica a todas as listas.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/SortMenu.kt`
**Depends on**: T4
**Reuses**: T2
**Requirement**: SORT-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: os dois caminhos abrem o menu; escolher "Título (A–Z)" reordena Notas, uma tag, Arquivo e Lixeira; persiste após recriar; busca inalterada
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Status**: ✅ Complete

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): ordenar notas pela gaveta e pelo título`

---

### T6: Botão de nova nota redondo

**What**: FAB circular de 56 dp.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/NotesScreen.kt` (modify)
**Depends on**: T5
**Reuses**: -
**Requirement**: VIS-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Teste de UI: "Nova nota" tem 56×56 dp e é circular (pixel de canto transparente/fundo)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Status**: ✅ Complete

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): botão redondo de nova nota`

---

### T7: Lixeira como categoria

**What**: `ListSelection.Trash` na lista (☰, título "Lixeira ⌄" com ícone, lupa), "Esvaziar lixeira" no menu do título, texto "Oba! A lixeira está vazia!", rota `trash` removida; abrir nota da lixeira mantém `TrashNoteScreen` + proteção.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/NotesScreen.kt` (modify)
**Depends on**: T6
**Reuses**: `TrashNoteScreen`, `LockedNoteGate`, `NightSky`
**Requirement**: VIS-04
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: topo sem voltar; sem "N nota(s)"; esvaziar pelo menu com confirmação; texto do vazio; abrir nota da lixeira (bloqueada pede autenticação; cancelar fica na lista); testes antigos da lixeira e de LockedTrash adaptados com a mesma rigidez (listar cada um no relatório)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Status**: ✅ Complete

**Tests**: ui
**Gate**: full
**Commit**: `feat(ui): lixeira como categoria da lista`

---

### T8: Menu completo no toque longo

**What**: 7 itens na ordem do editor; Compartilhar/Copiar como/Exportar com autenticação para bloqueadas.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/NoteActionsMenu.kt` (modify)
**Depends on**: None (fase anterior concluída)
**Reuses**: `NoteSharer`, `NoteExporter`, `authenticateToUnlock`
**Requirement**: VIS-05
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: ordem/separadores; copiar markdown e exportar .md iguais ao editor; nota bloqueada: cancelar não copia/exporta/compartilha, autenticar sim (L-008/L-011)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Status**: ✅ Complete

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): menu completo no toque longo`

---

### T9: Geral — novas opções

**What**: "Criar novas notas com" (9 opções), "Manter etiquetas na exportação", "Adicionar tags em".
**Where**: `app/src/main/java/dev/thouthsky/app/ui/settings/GeneralSettingsScreen.kt` (modify)
**Depends on**: T8
**Reuses**: `SettingsStore`
**Requirement**: GER-07, GER-08, GER-09
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: opções e padrões; escolher grava e sobrevive a recriar (L-002); testes antigos de "Texto/Título 1" adaptados (reportar)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Status**: ✅ Complete

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): novas opções em configurações gerais`

---

### T10: Editor e exportação usam as opções

**What**: nota nova com `newNoteText` (descartar se intocada), botão # com `insertTagAt`, exportar/copiar com `stripTags` quando desligado.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorScreen.kt` (modify)
**Depends on**: T9
**Reuses**: T3, `NoteExporter`
**Requirement**: GER-07, GER-08, GER-09
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: cada tipo de início (amostra: H2, H4, Data ISO, Data e hora) com cursor certo; sair intocada não deixa arquivo; # em START/END/CURSOR grava no arquivo; exportar .txt e copiar markdown sem tags quando desligado e com tags quando ligado (editor e toque longo)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

**Status**: ✅ Complete

**Tests**: ui
**Gate**: build
**Commit**: `feat(editor): aplicar novas opções de nota, tags e exportação`

---

## Validation Tables

| Tasks | Layer | Matrix | Task | Status |
| ----- | ----- | ------ | ---- | ------ |
| T1–T3 | domain | unit | unit | ✅ |
| T4–T10 | telas | ui | ui | ✅ |
