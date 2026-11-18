# Núcleo de Notas — Tasks

## Execution Protocol (MANDATORY -- do not skip)

Implement these tasks with the `tlc-spec-driven` skill: **activate it by name and follow its Execute flow and Critical Rules.** Do not search for skill files by filesystem path. The skill is the source of truth for the full flow (per-task cycle, sub-agent delegation, adequacy review, Verifier, discrimination sensor).

**If the skill cannot be activated, STOP and tell the user - do not proceed without it.**

---

**Design**: `.specs/features/notas-nucleo/design.md`
**Status**: Done

---

## Test Coverage Matrix

> Generated from the spec and design (no existing repo). Guidelines found: none - strong defaults applied.

| Code Layer | Required Test Type | Coverage Expectation | Location Pattern | Run Command |
| ---------- | ------------------ | -------------------- | ---------------- | ----------- |
| domain (Kotlin puro) | unit | Todos os ramos; 1:1 com os ACs do spec; todos os edge cases listados | `app/src/test/java/dev/thouthsky/app/domain/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| editor (funções puras) | unit | Todos os ramos; 1:1 com EDIT-01..03 | `app/src/test/java/dev/thouthsky/app/editor/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| data (FileStore, Repository) | unit (pasta temporária real) | Todos os caminhos de I/O do design + caminhos de erro (falha de gravação, colisão, arquivo sumido, UTF-8 inválido) | `app/src/test/java/dev/thouthsky/app/data/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| ViewModels | unit (coroutines-test) | Todas as transições de estado; debounce, salvar ao sair, falha | `app/src/test/java/dev/thouthsky/app/ui/**/*ViewModelTest.kt` | `./gradlew :app:testDebugUnitTest` |
| Telas Compose | ui (Robolectric + compose-ui-test) | Caminho feliz + estado vazio + erro de cada AC visível da tela | `app/src/test/java/dev/thouthsky/app/ui/**/*ScreenTest.kt` | `./gradlew :app:testDebugUnitTest` |
| Configuração / scaffold | none | build gate | - | build gate only |

## Gate Check Commands

> Generated from the design - confirm before Execute.

| Gate Level | When to Use | Command |
| ---------- | ----------- | ------- |
| Quick | Tarefas com testes unit/ui | `./gradlew :app:testDebugUnitTest` |
| Full | Fim de cada fase | `./gradlew :app:testDebugUnitTest :app:lintDebug` |
| Build | Tarefa de scaffold e fim da feature | `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` |

---

## Execution Plan

### Phase 1: Fundação e domínio

```
T1 → T2 → T3 → T4 → T5 → T6
```

### Phase 2: Dados e ViewModels

```
T7 → T8 → T9 → T10 → T11
```

### Phase 3: Telas de lista, gaveta e lixeira

```
T12 → T13 → T14 → T15 → T16 → T17 → T18
```

### Phase 4: Editor

```
T19 → T20 → T21 → T22 → T23
```

---

## Task Breakdown

### T1: Criar o projeto Android (scaffold)

**What**: Projeto Gradle Kotlin DSL com módulo `app` (Compose, Material 3, navigation-compose, lifecycle-viewmodel-compose, coroutines, JUnit, Robolectric, compose-ui-test), `applicationId dev.thouthsky.app`, minSdk 30, target/compileSdk 36, `MainActivity` vazia, permissão `MANAGE_EXTERNAL_STORAGE` no manifesto, `.gitignore`, `git init`, e um teste de fumaça Robolectric que sobe a `MainActivity`.
**Where**: `app/build.gradle.kts`
**Depends on**: None
**Reuses**: Cache do Gradle local (`~/.gradle`), Android SDK em `~/Android/Sdk`
**Requirement**: AD-003

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Versões estáveis de AGP/Kotlin/Compose BOM fixadas em `gradle/libs.versions.toml`
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`
- [x] Test count: 1 test passes (fumaça)

**Tests**: none
**Gate**: build
**Commit**: `chore: scaffold do projeto Android Thouthsky`

**Status**: ✅ Complete

---

### T2: FileNames (título e nome de arquivo)

**What**: `titleOf`, `baseFileName`, `uniqueFileName` conforme o design.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/FileNames.kt`
**Depends on**: T1
**Reuses**: -
**Requirement**: NOTA-03

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes cobrem: título com `#`, linhas vazias antes, texto vazio → "Sem título", cada caractere proibido → `-`, corte em 100, colisão → ` 2`/` 3`, arquivo atual não conta como ocupado, colisão sem diferenciar maiúsculas
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): título e nome de arquivo das notas`

**Status**: ✅ Complete

---

### T3: TagParser

**What**: `tagsOf` e `tagRanges` conforme o design.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/TagParser.kt`
**Depends on**: T2
**Reuses**: -
**Requirement**: TAG-01

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes cobrem: tag simples, aninhada, acentuada, `# ` título não é tag, `#` colado em palavra não é tag, dentro de crases e de bloco ``` ignorada, `/` final descartada, duplicadas sem diferenciar maiúsculas, ranges corretos
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): reconhecimento de #tags`

**Status**: ✅ Complete

---

### T4: Preview

**What**: `previewOf` conforme o design.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Preview.kt`
**Depends on**: T3
**Reuses**: `FileNames.titleOf`
**Requirement**: NOTA-05

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes cobrem: remove título, remove cada marcador markdown, ignora linhas vazias, limite de 200, nota só com título → prévia vazia
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): prévia da nota sem markdown`

**Status**: ✅ Complete

---

### T5: Modelo Note

**What**: `data class Note` com `title`, `tags`, `preview` derivados (lazy).
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Note.kt`
**Depends on**: T4
**Reuses**: `titleOf`, `tagsOf`, `previewOf`
**Requirement**: NOTA-05, TAG-01

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes cobrem: arquivo vazio → título "Sem título"; propriedades derivadas batem com as funções
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): modelo Note`

**Status**: ✅ Complete

---

### T6: TagTree

**What**: `TagNode`, `buildTagTree`, `matchesTag`, `ListSelection`.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/TagTree.kt`
**Depends on**: T5
**Reuses**: `Note.tags`
**Requirement**: TAG-02, TAG-03

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes cobrem: aninhamento `ideias/app` sob `ideias`, contagem inclui subtags sem contar a mesma nota 2 vezes, ordem alfabética, maiúsculas unificadas com grafia da 1ª ocorrência, `matchesTag` para tag pai/filha/não-relacionada, nota sem tag
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: unit
**Gate**: full
**Commit**: `feat(domain): árvore de tags com contagens`

**Status**: ✅ Complete

---

### T7: NoteFileStore

**What**: I/O de notas e lixeira sobre um `File` raiz, gravação atômica via `.tmp`.
**Where**: `app/src/main/java/dev/thouthsky/app/data/NoteFileStore.kt`
**Depends on**: None (a fase anterior inteira já está concluída)
**Reuses**: `uniqueFileName`, `Note`
**Requirement**: PASTA-01, PASTA-02, LIX-01, LIX-02, NOTA-02

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes (pasta temporária) cobrem: `ensureRoot` cria pasta e `.lixeira`; lista só `.md`; UTF-8 inválido lido com `�`; gravação exata em UTF-8 sem `.tmp` sobrando; rename; mover para lixeira e restaurar com colisão; apagar; esvaziar só `.md` da lixeira; recria arquivo apagado por fora
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(data): armazenamento de notas em arquivos .md`

**Status**: ✅ Complete

---

### T8: NoteRepository — leitura e gravação

**What**: `notes`/`trash` StateFlows, `refresh`, `save` (renomeia, nota vazia apaga, Mutex, pula escrita idêntica), ordenação por data.
**Where**: `app/src/main/java/dev/thouthsky/app/data/NoteRepository.kt`
**Depends on**: T7
**Reuses**: `NoteFileStore`, `titleOf`, `baseFileName`
**Requirement**: NOTA-02, NOTA-03, NOTA-04, NOTA-05

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes cobrem: nova nota cria `<título>.md`; mudar título renomeia; colisão vira ` 2`; texto em branco apaga arquivo atual e retorna null; duas gravações concorrentes → um arquivo final; gravação idêntica não altera `lastModified`; lista ordenada por data desc; `IOException` propagada
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(data): repositório de notas com salvamento`

**Status**: ✅ Complete

---

### T9: NoteRepository — lixeira

**What**: `trash`, `undoTrash`, `restore`, `deleteForever`, `emptyTrash` atualizando os StateFlows.
**Where**: `app/src/main/java/dev/thouthsky/app/data/NoteRepository.kt` (modify)
**Depends on**: T8
**Reuses**: `NoteFileStore`
**Requirement**: LIX-01, LIX-02

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes cobrem cada operação, colisão ao restaurar, notas da lixeira fora de `notes`
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(data): operações de lixeira no repositório`

**Status**: ✅ Complete

---

### T10: NotesViewModel

**What**: Seleção (`All`/`Untagged`/`Tag`), lista filtrada, árvore, tags expandidas, lixeira com desfazer, refresh.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/NotesViewModel.kt`
**Depends on**: T9
**Reuses**: `NoteRepository`, `buildTagTree`, `matchesTag`
**Requirement**: TAG-02, TAG-03, LIX-01, NOTA-05

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes cobrem: filtro por tag inclui subtags, "Sem tag", título da seleção, expandir/recolher, trash + undo devolvem a nota, refresh relê
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(ui): ViewModel da lista e da gaveta`

**Status**: ✅ Complete

---

### T11: EditorViewModel

**What**: Estado do texto, nome atual, debounce de 1 s, `saveNow()`, nota vazia descartada, `saveFailed` com nova tentativa.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorViewModel.kt`
**Depends on**: T10
**Reuses**: `NoteRepository.save`
**Requirement**: NOTA-01, NOTA-02, NOTA-04, PASTA-02

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes (tempo virtual) cobrem: nada salvo antes de 1 s; salva após 1 s parado; digitação contínua reinicia o prazo; `saveNow` salva imediatamente; vazio não deixa arquivo; falha mantém texto e marca `saveFailed`, próxima gravação tenta de novo e limpa a flag; abrir nota existente carrega o texto
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: unit
**Gate**: full
**Commit**: `feat(ui): ViewModel do editor com salvamento automático`

**Status**: ✅ Complete

---

### T12: Tema Papel/Noite e fontes

**What**: `ThouthskyTheme` com as cores do design para claro/escuro do sistema, Inter e Literata em `res/font`.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/theme/Theme.kt`
**Depends on**: None (a fase anterior inteira já está concluída)
**Reuses**: Cores do design
**Requirement**: TEMA-01

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Teste de UI: em modo claro o fundo é `#FBFAF7` e o destaque `#3F5BD9`; em modo escuro `#1C1D21` e `#8FA2FF`
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): tema Papel/Noite seguindo o sistema`

**Status**: ✅ Complete

---

### T13: Permissão e navegação

**What**: `StoragePermission`, `PermissionScreen`, `AppContainer`, `NavHost` com as rotas, checagem em `onResume` que cria a pasta e faz `refresh`.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/AppNavHost.kt`
**Depends on**: T12
**Reuses**: `NoteRepository`, `NoteFileStore.ensureRoot`
**Requirement**: PASTA-01, NOTA-05 (AC 12)

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes de UI: sem permissão mostra "Permitir acesso às notas"; tocar "Permitir" dispara o intent de acesso a todos os arquivos; com permissão mostra a lista; retomar o app relê a pasta
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): tela de permissão e navegação`

**Status**: ✅ Complete

---

### T14: NotesScreen — lista

**What**: Barra do topo, itens (título, prévia 2 linhas, data relativa), FAB, estado vazio "Nenhuma nota ainda", abrir nota.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/NotesScreen.kt`
**Depends on**: T13
**Reuses**: `NotesViewModel`
**Requirement**: NOTA-01, NOTA-05

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes de UI: itens na ordem e com título/prévia; estado vazio; FAB navega para editor novo; toque abre a nota
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): lista de notas`

**Status**: ✅ Complete

---

### T15: TagDrawer

**What**: Gaveta com "Notas", "Sem tag", árvore expansível com contagens e "Lixeira".
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/TagDrawer.kt`
**Depends on**: T14
**Reuses**: `NotesViewModel`, `TagNode`
**Requirement**: TAG-02, TAG-03

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes de UI: itens e contagens visíveis; tocar tag filtra e muda o título; seta expande/recolhe subtags; "Sem tag" filtra
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): gaveta de tags`

**Status**: ✅ Complete

---

### T16: Deslizar para a lixeira com desfazer

**What**: `SwipeToDismissBox` com ação lixeira e snackbar "Nota movida para a lixeira" / "Desfazer" (4 s).
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/NotesScreen.kt` (modify)
**Depends on**: T15
**Reuses**: `NotesViewModel.trash/undo`
**Requirement**: LIX-01

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes de UI: deslizar + lixeira remove da lista e mostra snackbar; "Desfazer" devolve a nota
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): mover nota para a lixeira deslizando`

**Status**: ✅ Complete

---

### T17: TrashScreen

**What**: Lista da lixeira, "Esvaziar lixeira" com confirmação, estado vazio com ilustração do céu.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/trash/TrashScreen.kt`
**Depends on**: T16
**Reuses**: `NotesViewModel`, vetor da ilustração
**Requirement**: LIX-02

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes de UI: lista as notas da lixeira; esvaziar pede confirmação e esvazia; vazio mostra "Céu limpo por aqui" e "A lixeira está vazia."
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): tela da lixeira`

**Status**: ✅ Complete

---

### T18: TrashNoteScreen

**What**: Nota da lixeira só leitura com "Restaurar" e "Apagar para sempre" (confirmação).
**Where**: `app/src/main/java/dev/thouthsky/app/ui/trash/TrashNoteScreen.kt`
**Depends on**: T17
**Reuses**: `NotesViewModel`
**Requirement**: LIX-02

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes de UI: texto não editável; restaurar volta a nota para a lista; apagar pede confirmação e remove o arquivo
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: ui
**Gate**: full
**Commit**: `feat(ui): restaurar ou apagar nota da lixeira`

**Status**: ✅ Complete

---

### T19: EditorScreen básico

**What**: Editor em Literata com `BasicTextField`, foco e teclado ao criar, salvar ao sair (`onStop`/voltar), snackbar de falha.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorScreen.kt`
**Depends on**: None (a fase anterior inteira já está concluída)
**Reuses**: `EditorViewModel`
**Requirement**: NOTA-01, NOTA-02, PASTA-02

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes de UI: nova nota abre com foco no campo; digitar e voltar grava o arquivo; abrir nota mostra o texto; falha mostra "Não foi possível salvar. Tentaremos de novo."
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): editor de notas`

**Status**: ✅ Complete

---

### T20: MarkdownHighlighter

**What**: `highlight()` e `MarkdownVisualTransformation` (títulos, negrito, itálico, tarefas com glifo, tags), mapeamento identidade.
**Where**: `app/src/main/java/dev/thouthsky/app/editor/MarkdownHighlighter.kt`
**Depends on**: T19
**Reuses**: `tagRanges`
**Requirement**: EDIT-01

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes cobrem cada AC de EDIT-01 (estilos e cor de sintaxe nos ranges certos), comprimento do texto transformado == original, `[x]` riscado
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(editor): realce discreto de markdown`

**Status**: ✅ Complete

---

### T21: FormatActions

**What**: `toggleBold`, `toggleItalic`, `cycleHeading`, `insertBullet`, `insertTask`, `insertTag`, `toggleTask`.
**Where**: `app/src/main/java/dev/thouthsky/app/editor/FormatActions.kt`
**Depends on**: T20
**Reuses**: -
**Requirement**: EDIT-02, EDIT-01 (AC 5)

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes cobrem cada AC de EDIT-02 com e sem seleção, ciclo de títulos completo, `toggleTask` nos dois sentidos
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(editor): ações da barra de formatação`

**Status**: ✅ Complete

---

### T22: ListContinuation

**What**: `continueList(old, new)` para listas e tarefas.
**Where**: `app/src/main/java/dev/thouthsky/app/editor/ListContinuation.kt`
**Depends on**: T21
**Reuses**: -
**Requirement**: EDIT-03

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes cobrem: continua `- ` e `- [x] ` (também após `- [x] `), linha só com marcador remove o marcador, Enter no meio do texto e fora de lista não mexe
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(editor): continuação automática de listas`

**Status**: ✅ Complete

---

### T23: Barra de formatação e caixas de tarefa no editor

**What**: Ligar realce, barra acima do teclado (Título, Negrito, Itálico, Lista, Tarefa, Tag), continuação de lista e toque na caixa de tarefa no `EditorScreen`.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorScreen.kt` (modify)
**Depends on**: T22
**Reuses**: `MarkdownVisualTransformation`, `FormatActions`, `continueList`
**Requirement**: EDIT-01, EDIT-02, EDIT-03

**Tools**:

- MCP: NONE
- Skill: NONE

**Done when**:

- [x] Testes de UI: barra visível com o campo focado; tocar Negrito envolve a seleção; tocar na caixa de tarefa grava `[x]` no arquivo; Enter em linha de lista continua o marcador
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

**Tests**: ui
**Gate**: build
**Commit**: `feat(editor): barra de formatação e tarefas clicáveis`

**Status**: ✅ Complete

---

## Phase Execution Map

```
Phase 1 → Phase 2 → Phase 3 → Phase 4

Phase 1:  T1 → T2 → T3 → T4 → T5 → T6
Phase 2:  T7 → T8 → T9 → T10 → T11
Phase 3:  T12 → T13 → T14 → T15 → T16 → T17 → T18
Phase 4:  T19 → T20 → T21 → T22 → T23
```

---

## Validation Tables

### Diagram-Definition Cross-Check

| Task | Depends On (task body) | Diagram Shows | Status |
| ---- | ---------------------- | ------------- | ------ |
| T1 | None | início da Fase 1 | ✅ |
| T2–T6 | tarefa anterior | cadeia da Fase 1 | ✅ |
| T7 | None (fase anterior concluída) | início da Fase 2 | ✅ |
| T8–T11 | tarefa anterior | cadeia da Fase 2 | ✅ |
| T12 | None (fase anterior concluída) | início da Fase 3 | ✅ |
| T13–T18 | tarefa anterior | cadeia da Fase 3 | ✅ |
| T19 | None (fase anterior concluída) | início da Fase 4 | ✅ |
| T20–T23 | tarefa anterior | cadeia da Fase 4 | ✅ |

### Test Co-location Validation

| Task | Code Layer | Matrix Requires | Task Says | Status |
| ---- | ---------- | --------------- | --------- | ------ |
| T1 | scaffold | none | none (+ teste de fumaça) | ✅ |
| T2–T6 | domain | unit | unit | ✅ |
| T7–T9 | data | unit | unit | ✅ |
| T10–T11 | ViewModels | unit | unit | ✅ |
| T12–T19 | telas Compose | ui | ui | ✅ |
| T20–T22 | editor puro | unit | unit | ✅ |
| T23 | tela Compose | ui | ui | ✅ |
