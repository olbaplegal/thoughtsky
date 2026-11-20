# Menu da Nota e Informações — Tasks

## Execution Protocol (MANDATORY -- do not skip)

Implement these tasks with the `tlc-spec-driven` skill: **activate it by name and follow its Execute flow and Critical Rules.** Do not search for skill files by filesystem path. The skill is the source of truth for the full flow (per-task cycle, sub-agent delegation, adequacy review, Verifier, discrimination sensor).

**If the skill cannot be activated, STOP and tell the user - do not proceed without it.**

---

**Design**: `.specs/features/menu-nota/design.md`
**Status**: Done

---

## Test Coverage Matrix

> Inferred from the existing suite (608 tests: JUnit for domain/data, Robolectric + compose-ui-test for screens). Guidelines found: none - strong defaults applied. Lessons: confirmed L-005, L-006; candidates L-001, L-008, L-011, L-013, L-014.

| Code Layer | Required Test Type | Coverage Expectation | Location Pattern | Run Command |
| ---------- | ------------------ | -------------------- | ---------------- | ----------- |
| domain | unit | Todos os ramos; 1:1 com os ACs; edge cases | `app/src/test/java/dev/thouthsky/app/domain/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| data / platform | unit (pasta temporária; Robolectric para intents e clipboard) | Caminhos de I/O e erro | `app/src/test/java/dev/thouthsky/app/{data,platform}/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| Telas | ui (Robolectric) | Caminho feliz + cancelamento/erro de cada AC visível | `app/src/test/java/dev/thouthsky/app/ui/**/*Test.kt` | `./gradlew :app:testDebugUnitTest` |

## Gate Check Commands

| Gate Level | When to Use | Command |
| ---------- | ----------- | ------- |
| Quick | Tarefas com testes unit/ui | `./gradlew :app:testDebugUnitTest` |
| Full | Fim de fase | `./gradlew :app:testDebugUnitTest :app:lintDebug` |
| Build | Última tarefa | `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` |

---

## Execution Plan

### Phase 1: Domínio e dados

```
T1 → T2 → T3 → T4 → T5
```

### Phase 2: Telas e integrações

```
T6 → T7 → T8 → T9 → T10 → T11
```

---

## Task Breakdown

### T1: Marca de arquivada

**What**: `archived` em `NoteMeta` (operações, JSON compatível com arquivo antigo) e `NoteRepository.setArchived` com propagação.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/NoteMeta.kt` (modify)
**Depends on**: None
**Reuses**: padrão de `pinned`
**Requirement**: ARQ-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: arquivar grava `"archived"` no `.thouthsky.json`; JSON antigo sem a chave lê vazio; renomear, lixeira, restaurar (com colisão), apagar para sempre e esvaziar levam/removem a marca; `.md` intacto
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): marca de nota arquivada`
**Status**: ✅ Complete

---

### T2: Esconder arquivadas e seleção Arquivo

**What**: `isVisible`, `ListSelection.Archived`; arquivadas fora das outras seleções, das contagens/árvore de tags e da busca (inclusive sugestões de tag).
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Filters.kt` (modify)
**Depends on**: T1
**Reuses**: `buildTagTree`, `search`
**Requirement**: ARQ-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes (cada lugar com uma nota arquivada que apareceria se só aquela regra fosse removida, L-001): All, Untagged, Tasks, Today, Locked, Pinned, Tag, contagens da árvore, `search`, tags das sugestões; Archived lista só arquivadas; arquivada+fixada fora de Fixado
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): esconder notas arquivadas das listas e da busca`
**Status**: ✅ Complete

---

### T3: Texto puro e estatísticas

**What**: `plainTextOf` e `noteStats`.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/NoteStats.kt`
**Depends on**: T2
**Reuses**: `plainBodyOf`, `titleOf`
**Requirement**: SHARE-01, INFO-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: título + corpo sem símbolos; tarefas `☐ `/`☑ `; palavras/caracteres/parágrafos exatos em exemplos do spec ("# Reunião\nlevar a pauta #trabalho" → 4 palavras); tempo 0/1/2 min nos limites (0, 1, 200, 201 palavras)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): texto puro e estatísticas da nota`
**Status**: ✅ Complete

---

### T4: Exportação pura

**What**: `ExportFormat`, `exportFileName`, `paginate`.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Export.kt`
**Depends on**: T3
**Reuses**: `baseFileName`
**Requirement**: EXP-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: nomes `.md/.txt/.pdf` com caracteres proibidos trocados; mimes; paginação exata (limites e texto longo em várias páginas sem perder linha)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): nomes e paginação da exportação`
**Status**: ✅ Complete

---

### T5: Datas do painel

**What**: `NoteFileStore.createdAt` (com fallback) e `infoDate`.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/DateFormat.kt`
**Depends on**: T4
**Reuses**: `NoteFileStore`
**Requirement**: INFO-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: formato `19/11/2026 14:05` com fuso explícito (zero à esquerda); createdAt devolve atributo de criação e cai para modificação quando indisponível; arquivo inexistente → null
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: unit
**Gate**: full
**Commit**: `feat(data): datas de criação e formato do painel`
**Status**: ✅ Complete

---

### T6: Arquivo na gaveta e na lista

**What**: Item "Arquivo" acima de "Lixeira"; título "Arquivo"; toque longo com "Arquivar"/"Desarquivar".
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/TagDrawer.kt` (modify)
**Depends on**: None (fase anterior concluída)
**Reuses**: `NoteActionsMenu`, `NotesViewModel`
**Requirement**: ARQ-01, ARQ-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: "Arquivo" logo acima de "Lixeira" com ícone identificável (L-009); arquivar pelo toque longo some de Notas/tag/contagem e aparece em Arquivo; desarquivar volta
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): categoria arquivo e arquivar pela lista`
**Status**: ✅ Complete

---

### T7: Menu ⋮ do editor

**What**: `EditorMenu` com itens/ordem/separadores/cor e as ações Fixar, Bloquear/Desbloquear e Mover para lixeira (volta à lista com Desfazer); ⋮ sem "Em breve".
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorMenu.kt`
**Depends on**: T6
**Reuses**: `authenticateToUnlock`, repositório, snackbar da lista
**Requirement**: MENU-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: ordem exata dos 7 itens com rótulos alternados (Fixar/Desafixar etc.); separadores; perigo na lixeira; fixar reflete na lista; bloquear/desbloquear com sucesso, cancelamento e sem credencial; lixeira volta com "Nota movida para a lixeira" + Desfazer; nenhum "Em breve"
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(editor): menu da nota no editor`
**Status**: ✅ Complete

---

### T8: Compartilhar e Copiar como

**What**: `NoteSharer` e os itens Compartilhar e Copiar como ▸ Markdown/Texto puro.
**Where**: `app/src/main/java/dev/thouthsky/app/platform/NoteSharer.kt`
**Depends on**: T7
**Reuses**: `plainTextOf`
**Requirement**: SHARE-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: intent ACTION_SEND com texto e assunto exatos (nota nova sem arquivo usa o texto do editor); submenu com os 2 itens; clipboard com markdown exato / texto puro exato; "Copiado"
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(editor): compartilhar e copiar a nota`
**Status**: ✅ Complete

---

### T9: Exportar

**What**: `DocumentCreator` (real com CreateDocument; fake nos testes), `PdfWriter`, `NoteExporter` e o submenu Exportar.
**Where**: `app/src/main/java/dev/thouthsky/app/platform/NoteExporter.kt`
**Depends on**: T8
**Reuses**: `ExportFormat`, `exportFileName`, `paginate`, `plainTextOf`
**Requirement**: EXP-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: submenu com 3 formatos; nome sugerido e mime corretos; .md com texto exato, .txt com texto puro exato; PDF começa com `%PDF` (e páginas, se testável); cancelar não grava nem mostra; falha mostra "Não foi possível exportar."; arquivo original intacto
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(editor): exportar a nota em md, txt e pdf`
**Status**: ✅ Complete
**Note**: o `PdfDocument` não funciona no Robolectric ("document is closed!"). Testados: a quebra de linha e de página reais (`A4PdfLayoutTest`) e o PDF gravado com título e corpo certos (`FakePdfWriter`). Os bytes `%PDF` e as páginas desenhadas ficam para a conferência no aparelho.

---

### T10: Arquivar pelo editor

**What**: "Arquivar"/"Desarquivar" no ⋮; arquivar volta à lista com "Nota arquivada" + Desfazer (4 s).
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorScreen.kt` (modify)
**Depends on**: T9
**Reuses**: snackbar com desfazer da lista
**Requirement**: ARQ-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: arquivar salva o texto, volta à lista, mostra a mensagem, nota some; Desfazer devolve; abrir uma arquivada mostra "Desarquivar" e desarquivar funciona
- [x] Testes: o autocompletar de tags do editor não sugere tags que só existem em notas arquivadas (edge case do spec)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(editor): arquivar pelo menu da nota`
**Status**: ✅ Complete

---

### T11: Painel (i)

**What**: `NoteInfoSheet` com as 8 linhas, atualização ao vivo e "—" sem arquivo; (i) sem "Em breve".
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/NoteInfoSheet.kt`
**Depends on**: T10
**Reuses**: `noteStats`, `infoDate`, `createdAt`, `tagsOf`
**Requirement**: INFO-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: rótulos na ordem; valores exatos para a nota do spec; datas no formato; tags ou "Nenhuma"; nota nova mostra "—"; editar com o painel aberto atualiza; nenhum "Em breve" restante no editor
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

**Tests**: ui
**Gate**: build
**Commit**: `feat(editor): painel de informações da nota`
**Status**: ✅ Complete

---

## Validation Tables

| Tasks | Layer | Matrix | Task | Status |
| ----- | ----- | ------ | ---- | ------ |
| T1–T5 | domain/data | unit | unit | ✅ |
| T6–T11 | telas/platform | ui | ui | ✅ |
