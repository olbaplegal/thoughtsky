# Busca — Tasks

## Execution Protocol (MANDATORY -- do not skip)

Implement these tasks with the `tlc-spec-driven` skill: **activate it by name and follow its Execute flow and Critical Rules.** Do not search for skill files by filesystem path. The skill is the source of truth for the full flow (per-task cycle, sub-agent delegation, adequacy review, Verifier, discrimination sensor).

**If the skill cannot be activated, STOP and tell the user - do not proceed without it.**

---

**Design**: `.specs/features/busca/design.md`
**Status**: Done

---

## Test Coverage Matrix

> Inferred from the existing suite (356 tests: JUnit for domain/ViewModels, Robolectric + compose-ui-test for screens). Guidelines found: none - strong defaults applied. Candidate lessons applied: L-001, L-003, L-005, L-008, L-011.

| Code Layer | Required Test Type | Coverage Expectation | Location Pattern | Run Command |
| ---------- | ------------------ | -------------------- | ---------------- | ----------- |
| domain | unit | Todos os ramos; 1:1 com os ACs; todos os edge cases | `app/src/test/java/dev/thouthsky/app/domain/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| ViewModel | unit | Todas as transições de estado | `app/src/test/java/dev/thouthsky/app/ui/search/*ViewModelTest.kt` | `./gradlew :app:testDebugUnitTest` |
| Telas | ui (Robolectric) | Caminho feliz + vazio + erro/cancelamento de cada AC visível | `app/src/test/java/dev/thouthsky/app/ui/search/*Test.kt` | `./gradlew :app:testDebugUnitTest` |

## Gate Check Commands

| Gate Level | When to Use | Command |
| ---------- | ----------- | ------- |
| Quick | Tarefas com testes unit/ui | `./gradlew :app:testDebugUnitTest` |
| Full | Fim de fase | `./gradlew :app:testDebugUnitTest :app:lintDebug` |
| Build | Última tarefa | `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` |

---

## Execution Plan

### Phase 1: Domínio da busca

```
T1 → T2 → T3 → T4 → T5
```

### Phase 2: Tela da busca

```
T6 → T7 → T8 → T9 → T10 → T11
```

---

## Task Breakdown

### T1: fold

**What**: `fold(text)` sem acentos e em minúsculas, mesmo tamanho do original.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Fold.kt`
**Depends on**: None
**Reuses**: -
**Requirement**: SRCH-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: "Reunião"→"reuniao", "ÇÃO"→"cao", tamanho sempre igual (inclusive "ß", "ﬁ", emoji), texto sem acento intacto
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): dobrar acentos e maiúsculas para a busca`
**Status**: ✅ Complete

---

### T2: parseQuery

**What**: `SearchQuery`, `SearchScope` e `parseQuery` (design).
**Where**: `app/src/main/java/dev/thouthsky/app/domain/SearchQuery.kt`
**Depends on**: T1
**Reuses**: `fold`
**Requirement**: SRCH-02, SRCH-07
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: palavras dobradas; `#tag` vai para tags; os 4 `@` (com acento/maiúscula) viram escopos; `@outro` vira palavra; espaços extras; vazio
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): interpretar a consulta da busca`
**Status**: ✅ Complete

---

### T3: search — casamento e ordem

**What**: `SearchFilter`, `SearchHit` e `search()` (casamento, bloqueadas só pelo título, tags, escopos, filtros, ordem); `snippet`/`ranges` podem ficar vazios até o T4.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Search.kt`
**Depends on**: T2
**Reuses**: `sortForList`, `hasOpenTask`, `isToday`, `matchesTag`
**Requirement**: SRCH-02, SRCH-05, SRCH-06, SRCH-07
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes (cada regra com uma entrada que casaria se só ela fosse removida, lição L-001): todas as palavras exigidas; título ou corpo; acentos; bloqueada não casa pelo corpo e casa pelo título com `locked=true`; TITLES ignora o corpo; TASKS exige tarefa aberta; `#tag` inclui subtags e não casa como texto; cada `@`; só atalhos lista tudo que passa; consulta vazia → vazio; caracteres de regex literais; ordem fixadas+data
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): buscar notas por título e texto`
**Status**: ✅ Complete

---

### T4: search — trecho e destaques

**What**: `snippet`, `snippetRanges` e `titleRanges` conforme o design.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Search.kt` (modify)
**Depends on**: T3
**Reuses**: `previewOf`
**Requirement**: SRCH-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: trecho começa ≤30 chars antes da 1ª ocorrência em início de palavra com "…"; sem markdown; só no título → `previewOf` sem ranges; todas as ocorrências destacadas (título e trecho); ranges corretos com acento no original; bloqueada → trecho vazio
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): trecho e destaques dos resultados`
**Status**: ✅ Complete

---

### T5: suggestionsAt

**What**: Sugestões de `#` e `@` sob o cursor e a substituição ao aplicar.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/SearchSuggestions.kt`
**Depends on**: T4
**Reuses**: -
**Requirement**: SRCH-08
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: `#id` sugere tags com o prefixo em ordem; `@fi` → `@fixadas`; cursor fora de termo `#`/`@` → null; aplicar troca o termo e põe espaço; cursor no meio do termo
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: unit
**Gate**: full
**Commit**: `feat(domain): sugestões de tag e atalhos na busca`
**Status**: ✅ Complete

---

### T6: SearchViewModel

**What**: Estado (query, filter, hits, tags) com cálculo em dispatcher injetável.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/search/SearchViewModel.kt`
**Depends on**: None (fase anterior concluída)
**Reuses**: `NoteRepository`, `search`, `parseQuery`, `buildTagTree`
**Requirement**: SRCH-02, SRCH-06
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: digitar atualiza hits; trocar filtro refaz; mudança no repositório (editar/fixar/bloquear/lixeira) reflete; tags para sugestões
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(ui): viewmodel da busca`
**Status**: ✅ Complete

---

### T7: Lupa, rota e campo da busca

**What**: Lupa "Buscar" na lista, `Routes.SEARCH`, `SearchScreen` com campo focado + teclado, "Cancelar", texto de vazio, reabrir vazio.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/search/SearchScreen.kt`
**Depends on**: T6
**Reuses**: `CircleIconButton`, `AppTransitions`, teclado falso
**Requirement**: SRCH-01, SRCH-04
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: lupa à direita do título; abre com foco e `show()` do teclado; Cancelar e voltar retornam à lista; reabrir vem vazio; vazio mostra "Busque no título e no texto das notas"
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): abrir a busca pela lupa`
**Status**: ✅ Complete

---

### T8: Resultados

**What**: Contagem "1 nota"/"N notas", itens com título e trecho destacados, "Nenhuma nota encontrada", tocar abre o editor.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/search/SearchResults.kt`
**Depends on**: T7
**Reuses**: visual de `NoteItem`
**Requirement**: SRCH-02, SRCH-03, SRCH-04
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: contagem singular/plural; destaque presente nas ocorrências (span de fundo no AnnotatedString exibido); sem resultado mostra a mensagem; tocar abre a nota certa; nota da lixeira não aparece
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): resultados da busca com destaque`
**Status**: ✅ Complete

---

### T9: Resultados bloqueados

**What**: Extrair `openWithUnlock` compartilhado (lista + busca); resultado bloqueado com cadeado e "Nota bloqueada"; abrir pede autenticação; cancelar fica na busca.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/OpenWithUnlock.kt`
**Depends on**: T8
**Reuses**: fluxo de `NotesScreen.kt:125-140`, `Authenticator`, `LockSession`
**Requirement**: SRCH-05
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: buscar palavra só do corpo de nota bloqueada → nada; buscar pelo título → resultado com cadeado e "Nota bloqueada", sem trecho; tocar pede autenticação (sucesso abre, cancelar fica); testes de bloqueio da lista continuam verdes (L-011)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): proteger notas bloqueadas na busca`
**Status**: ✅ Complete

---

### T10: Chips de filtro

**What**: Chips "Tudo", "Só títulos", "Tarefas" com um ativo por vez.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/search/SearchFilters.kt`
**Depends on**: T9
**Reuses**: `SearchViewModel`
**Requirement**: SRCH-06
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: "Tudo" ativo ao abrir; tocar ativa um e desativa os outros (estado selecionado na semântica); "Só títulos" e "Tarefas" mudam os resultados
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): filtros da busca`
**Status**: ✅ Complete

---

### T11: Barra # @ e sugestões

**What**: Barra acima do teclado com "#" e "@" e as sugestões que completam o termo.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/search/SearchToolbar.kt`
**Depends on**: T10
**Reuses**: `suggestionsAt`
**Requirement**: SRCH-07, SRCH-08
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: botões inserem `#`/`@`; com `#id` aparecem as tags e tocar completa e filtra; com `@fix` aparece `@fixadas` e tocar filtra; `#tag` inexistente → "Nenhuma nota encontrada"
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

**Tests**: ui
**Gate**: build
**Commit**: `feat(ui): atalhos # e @ na busca`
**Status**: ✅ Complete

---

## Validation Tables

| Tasks | Layer | Matrix | Task | Status |
| ----- | ----- | ------ | ---- | ------ |
| T1–T5 | domain | unit | unit | ✅ |
| T6 | ViewModel | unit | unit | ✅ |
| T7–T11 | telas | ui | ui | ✅ |
