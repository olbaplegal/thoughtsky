# Editor e Categorias (v1.1) — Tasks

## Execution Protocol (MANDATORY -- do not skip)

Implement these tasks with the `tlc-spec-driven` skill: **activate it by name and follow its Execute flow and Critical Rules.** Do not search for skill files by filesystem path. The skill is the source of truth for the full flow (per-task cycle, sub-agent delegation, adequacy review, Verifier, discrimination sensor).

**If the skill cannot be activated, STOP and tell the user - do not proceed without it.**

---

**Design**: `.specs/features/editor-categorias/design.md`
**Status**: Done

---

## Test Coverage Matrix

> Inferred from the existing suite (`app/src/test/java/dev/thouthsky/app/**`, 197 tests: JUnit for domain/editor/data/ViewModels, Robolectric + compose-ui-test for screens). Guidelines found: none - strong defaults applied.

| Code Layer | Required Test Type | Coverage Expectation | Location Pattern | Run Command |
| ---------- | ------------------ | -------------------- | ---------------- | ----------- |
| domain (Kotlin puro) | unit | Todos os ramos; 1:1 com os ACs; todos os edge cases | `app/src/test/java/dev/thouthsky/app/domain/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| editor (funções puras) | unit | Todos os ramos; 1:1 com BAR-01..04 e EDTOP-01 | `app/src/test/java/dev/thouthsky/app/editor/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| data | unit (pasta temporária real) | Todos os caminhos de I/O + arquivo inválido/ausente + propagação de nomes | `app/src/test/java/dev/thouthsky/app/data/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| ViewModels / LockSession | unit | Todas as transições de estado | `app/src/test/java/dev/thouthsky/app/**/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| Telas Compose | ui (Robolectric) | Caminho feliz + erro/cancelamento + estado vazio de cada AC visível | `app/src/test/java/dev/thouthsky/app/ui/**/*Test.kt` | `./gradlew :app:testDebugUnitTest` |

## Gate Check Commands

| Gate Level | When to Use | Command |
| ---------- | ----------- | ------- |
| Quick | Tarefas com testes unit/ui | `./gradlew :app:testDebugUnitTest` |
| Full | Fim de cada fase | `./gradlew :app:testDebugUnitTest :app:lintDebug` |
| Build | Última tarefa da feature | `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` |

---

## Execution Plan

### Phase 1: Metadados e filtros

```
T1 → T2 → T3 → T4 → T5
```

### Phase 2: Lógica do editor

```
T6 → T7 → T8 → T9 → T10
```

### Phase 3: Navegação, gaveta, lista e bloqueio

```
T11 → T12 → T13 → T14 → T15 → T16
```

### Phase 4: Telas do editor

```
T17 → T18 → T19 → T20
```

---

## Task Breakdown

### T1: NoteMeta

**What**: `NoteMeta` com `withPinned`, `withLocked`, `renamed`, `removed`, `isPinned`, `isLocked` (design).
**Where**: `app/src/main/java/dev/thouthsky/app/domain/NoteMeta.kt`
**Depends on**: None
**Reuses**: -
**Requirement**: META-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes cobrem: marcar/desmarcar, renomear leva as duas marcas, remover, nomes com prefixo `.lixeira/`
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): metadados de nota fixada e bloqueada`

**Status**: ✅ Complete

---

### T2: MetaStore

**What**: Leitura/gravação atômica de `.thouthsky.json` com kotlinx-serialization (adicionar plugin e dependência em versões compatíveis com Kotlin 2.4.20).
**Where**: `app/src/main/java/dev/thouthsky/app/data/MetaStore.kt`
**Depends on**: T1
**Reuses**: padrão `.tmp` + rename de `NoteFileStore`
**Requirement**: META-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes (pasta temporária): ida e volta preserva os conjuntos; formato `{"version":1,"pinned":[…],"locked":[…]}`; arquivo ausente → vazio; JSON inválido → vazio sem exceção; sem `.tmp` sobrando
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(data): arquivo .thouthsky.json de metadados`

**Status**: ✅ Complete

---

### T3: NoteRepository com metadados

**What**: `meta` StateFlow, `setPinned`, `setLocked`; propagar em `save` (renomear), `trash`, `undoTrash`, `restore`, `deleteForever`, `emptyTrash`, `refresh`.
**Where**: `app/src/main/java/dev/thouthsky/app/data/NoteRepository.kt` (modify)
**Depends on**: T2
**Reuses**: `MetaStore`, `NoteMeta`
**Requirement**: META-01, PIN-01, LOCK-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: fixar grava no arquivo; renomear título mantém fixada sob o novo nome; lixeira + restaurar (inclusive com colisão ` 2`) mantém fixada; apagar para sempre e esvaziar removem o registro; registro de nota inexistente é ignorado; falha de gravação propaga `IOException`; `.md` não muda ao bloquear
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(data): repositório mantém fixar e bloquear em dia`

**Status**: ✅ Complete

---

### T4: Filtros e novas seleções

**What**: `hasOpenTask`, `isToday`, `sortForList` e os casos `Tasks`, `Today`, `Locked`, `Pinned` em `ListSelection`.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Filters.kt`
**Depends on**: T3
**Reuses**: `ListSelection` (`domain/TagTree.kt`)
**Requirement**: CAT-02, CAT-03, PIN-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: tarefa aberta conta, só `[x]` não conta, `- [x]` dentro de bloco de código conta conforme regra do design (linha casando o padrão); `isToday` nos limites 00:00/23:59 com fuso explícito; fixadas primeiro e cada grupo por data desc
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): filtros de tarefas, hoje, fixadas e bloqueadas`

**Status**: ✅ Complete

---

### T5: NotesViewModel com categorias e ações

**What**: Filtrar por `Tasks/Today/Locked/Pinned` com títulos "Tarefas", "Hoje", "Bloqueadas", "Fixado"; ordenar fixadas primeiro; `togglePin`, `toggleLock`; estado `notesExpanded` (seta de "Notas").
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/NotesViewModel.kt` (modify)
**Depends on**: T4
**Reuses**: `NoteRepository`, `Filters`
**Requirement**: CAT-01, CAT-02, CAT-03, PIN-01, LOCK-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de cada seleção (conteúdo e título), ordem com fixadas, togglePin/toggleLock refletem no estado e no repositório, recolher/expandir "Notas"
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: unit
**Gate**: full
**Commit**: `feat(ui): categorias e ações de fixar/bloquear no viewmodel da lista`

**Status**: ✅ Complete

---

### T6: EditHistory

**What**: Histórico com agrupamento por palavra, limite 100, `canUndo/canRedo`.
**Where**: `app/src/main/java/dev/thouthsky/app/editor/EditHistory.kt`
**Depends on**: None
**Reuses**: -
**Requirement**: BAR-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: desfazer volta o estado anterior; refazer reaplica; nova edição após desfazer limpa o refazer; agrupamento por palavra (espaço/quebra/apagar/ação começam passo novo); 101 passos → o mais antigo some; histórico novo vazio
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(editor): histórico de desfazer e refazer`

**Status**: ✅ Complete

---

### T7: BlockActions

**What**: `applyBlock` para H1, H2, H3, BULLET, NUMBERED, TASK, QUOTE, CODE, DIVIDER, LINK.
**Where**: `app/src/main/java/dev/thouthsky/app/editor/BlockActions.kt`
**Depends on**: T6
**Reuses**: estilo de `FormatActions`
**Requirement**: BAR-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes por bloco (texto e cursor resultantes exatos), troca de marcador existente (`# ` → `## `, `- ` → `- [x] `), CODE envolve a linha em ```` ``` ````, DIVIDER insere `---` em linha nova, LINK insere `[texto](url)` com `texto` selecionado
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(editor): ações do painel de blocos`

**Status**: ✅ Complete

---

### T8: StyleActions

**What**: `applyStyle` para BOLD `**`, ITALIC `_`, UNDERLINE `<u></u>`, STRIKE `~~`, CODE `` ` ``, HIGHLIGHT `==`; `toggleBold/toggleItalic` delegam.
**Where**: `app/src/main/java/dev/thouthsky/app/editor/StyleActions.kt`
**Depends on**: T7
**Reuses**: `FormatActions`
**Requirement**: BAR-04
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de cada estilo com e sem seleção (texto e cursor exatos); testes existentes de `FormatActions` continuam passando
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(editor): ações do painel de estilos`

**Status**: ✅ Complete

---

### T9: lineIndicator

**What**: `lineIndicator(text, cursor)` → "≡1"/"≡2"/"≡3"/"≡".
**Where**: `app/src/main/java/dev/thouthsky/app/editor/LineIndicator.kt`
**Depends on**: T8
**Reuses**: -
**Requirement**: EDTOP-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: cursor em `# `, `## `, `### `, parágrafo, linha vazia, `#tag` (parágrafo), `####` (parágrafo), cursor no fim do texto
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(editor): indicador do tipo de linha`

**Status**: ✅ Complete

---

### T10: Realce dos novos estilos

**What**: `MarkdownHighlighter` realça `~~riscado~~`, `<u>sublinhado</u>`, `` `código` ``, `==marca-texto==` com símbolos na cor de sintaxe.
**Where**: `app/src/main/java/dev/thouthsky/app/editor/MarkdownHighlighter.kt` (modify)
**Depends on**: T9
**Reuses**: `highlight()`
**Requirement**: BAR-04
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: estilo e cor de sintaxe nos ranges exatos de cada caso; comprimento preservado; testes existentes passam
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: unit
**Gate**: full
**Commit**: `feat(editor): realce de riscado, sublinhado, código e marca-texto`

**Status**: ✅ Complete

---

### T11: Transições deslizantes

**What**: `AppTransitions` (slide, sem fade) aplicado ao `NavHost`.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/AppTransitions.kt`
**Depends on**: None
**Reuses**: `AppNavHost`
**Requirement**: NAV-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Teste de UI com relógio pausado no meio da transição ao abrir e ao voltar: a tela nova está deslocada horizontalmente e não há alpha < 1; ao fim (300 ms) está em x=0
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): transições deslizantes entre telas`

**Status**: ✅ Complete

---

### T12: Gaveta com as 7 categorias

**What**: `TagDrawer` com "Notas" (seta) → Sem tag, Tarefas, Hoje, Bloqueadas, Fixado; Lixeira; tags; ícones da foto 5.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/TagDrawer.kt` (modify)
**Depends on**: T11
**Reuses**: `NotesViewModel`, `ThouthskyIcons`
**Requirement**: CAT-01, CAT-02, CAT-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: ordem exata dos itens; seta recolhe/expande as 5; tocar em cada categoria filtra a lista e muda o título
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): gaveta com tarefas, hoje, bloqueadas e fixado`

**Status**: ✅ Complete

---

### T13: Authenticator e LockSession

**What**: Interface `Authenticator`, `BiometricAuthenticator` (androidx.biometric), `LockSession` com `lockAll` no ON_STOP do processo; `MainActivity` vira `FragmentActivity`; `AppContainer` expõe os dois; `FakeAuthenticator` nos testes.
**Where**: `app/src/main/java/dev/thouthsky/app/platform/Authenticator.kt`
**Depends on**: T12
**Reuses**: `AppContainer`
**Requirement**: LOCK-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: `LockSession` unlock/isUnlocked/lockAll; app em segundo plano (ON_STOP) bloqueia tudo; smoke test e ThemeChangeTest continuam passando com `FragmentActivity`
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(platform): autenticação por biometria e sessão de desbloqueio`

**Status**: ✅ Complete

---

### T14: Fixar pela lista

**What**: Deslizar revela [Fixar | Lixeira]; Fixar/Desafixar; alfinete ao lado da data; fixadas no topo.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/NotesScreen.kt` (modify)
**Depends on**: T13
**Reuses**: revelar-ao-deslizar existente
**Requirement**: PIN-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: deslizar mostra os dois botões; Fixar move a nota ao topo com alfinete e grava em `.thouthsky.json`; Desafixar devolve à ordem por data
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): fixar nota deslizando na lista`

**Status**: ✅ Complete

---

### T15: Toque longo e notas bloqueadas na lista

**What**: Menu de toque longo (Fixar/Desafixar, Bloquear/Desbloquear, Mover para lixeira); linha bloqueada com cadeado e "Nota bloqueada"; abrir bloqueada pede autenticação; mensagem sem credencial.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/NoteActionsMenu.kt`
**Depends on**: T14
**Reuses**: `Authenticator`, `LockSession`, `NotesViewModel`
**Requirement**: LOCK-01, LOCK-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI (FakeAuthenticator): menu com as 3 opções e rótulos corretos; Bloquear mostra "Nota bloqueada" sem prévia e não altera o `.md`; abrir com sucesso navega e mostra o texto; cancelar fica na lista; Desbloquear exige autenticação; sem credencial mostra "Configure um bloqueio de tela no Android para bloquear notas." e não bloqueia
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): menu da nota e bloqueio com biometria`

**Status**: ✅ Complete

---

### T16: Rebloqueio no editor

**What**: Editor recusa nota bloqueada fora da `LockSession` e volta à lista; sair da nota chama `lockAll`.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorScreen.kt` (modify)
**Depends on**: T15
**Reuses**: `LockSession`
**Requirement**: LOCK-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: abrir, voltar e reabrir pede autenticação de novo; ON_STOP com nota aberta → ao voltar, pede autenticação; rota direta para nota bloqueada sem sessão não mostra o texto
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: ui
**Gate**: full
**Commit**: `feat(ui): rebloquear nota ao sair`

**Status**: ✅ Complete

---

### T17: Topo do editor e indicador de linha

**What**: Voltar à esquerda, pílula (i) ⋮ à direita ("Em breve"), indicador "≡N" na linha do cursor que abre o painel de blocos (o painel em si vem no T19; aqui o toque só sinaliza a abertura via estado).
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorTopBar.kt`
**Depends on**: None (fases anteriores concluídas)
**Reuses**: `lineIndicator`, `TextLayoutResult`
**Requirement**: EDTOP-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: botões presentes com contentDescription; tocar (i)/⋮ mostra "Em breve"; indicador muda entre "≡1"/"≡2"/"≡3"/"≡" ao mover o cursor; posição vertical acompanha a linha do cursor (inclusive linha que quebra)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): topo do editor e indicador de linha`

**Status**: ✅ Complete

---

### T18: Barra nova do editor

**What**: Barra em pílula: Desfazer, Refazer, #, Esconder teclado, Documento, BIU; desfazer/refazer ligados ao `EditHistory` com estados desabilitados.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorToolbar.kt`
**Depends on**: T17
**Reuses**: `EditHistory`, teclado falso dos testes
**Requirement**: BAR-01, BAR-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: ordem dos 6 botões; desfazer/refazer alteram o texto e o arquivo; desabilitados sem histórico; # insere `#`; teclado chama `hide()`; histórico vazio ao reabrir a nota
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): barra do editor com desfazer, refazer e teclado`

**Status**: ✅ Complete

---

### T19: Painel de blocos

**What**: Painel acima da barra (teclado aberto) com os 10 blocos; aberto pelo botão Documento e pelo indicador.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/BlockPanel.kt`
**Depends on**: T18
**Reuses**: `applyBlock`
**Requirement**: BAR-03, EDTOP-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: abre pelos dois caminhos; lista os 10 itens; escolher Título 2 grava `## ` no arquivo e fecha o painel; indicador passa a "≡2"
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): painel de blocos do editor`

**Status**: ✅ Complete

---

### T20: Painel de estilos

**What**: Painel BIU com os 6 estilos aplicando `applyStyle`.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/StylePanel.kt`
**Depends on**: T19
**Reuses**: `applyStyle`
**Requirement**: BAR-04
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: abre pelo BIU; lista os 6; Riscado com seleção grava `~~…~~` no arquivo; sem seleção insere o par com cursor no meio
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

**Tests**: ui
**Gate**: build
**Commit**: `feat(ui): painel de estilos do editor`

**Status**: ✅ Complete

---

## Phase Execution Map

```
Phase 1:  T1 → T2 → T3 → T4 → T5
Phase 2:  T6 → T7 → T8 → T9 → T10
Phase 3:  T11 → T12 → T13 → T14 → T15 → T16
Phase 4:  T17 → T18 → T19 → T20
```

## Validation Tables

### Diagram-Definition Cross-Check

| Task | Depends On | Diagram | Status |
| ---- | ---------- | ------- | ------ |
| T1, T6, T11, T17 | None (fase anterior concluída) | início de fase | ✅ |
| demais | tarefa anterior | cadeia da fase | ✅ |


### Test Co-location Validation

| Tasks | Layer | Matrix | Task | Status |
| ----- | ----- | ------ | ---- | ------ |
| T1, T4 | domain | unit | unit | ✅ |
| T2, T3 | data | unit | unit | ✅ |
| T5, T13 | ViewModel / LockSession | unit | unit | ✅ |
| T6–T10 | editor puro | unit | unit | ✅ |
| T11, T12, T14–T20 | telas | ui | ui | ✅ |
