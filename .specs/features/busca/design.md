# Busca — Design

**Spec**: `.specs/features/busca/spec.md`
**Status**: Approved (o usuário autorizou seguir direto após aprovar o spec, 2026-11-19)

---

## Architecture Overview

A busca roda em memória sobre `NoteRepository.notes` e `meta`, que já ficam carregados (AD-001). Toda a regra fica em funções puras em `domain/`; um `SearchViewModel` combina texto, filtro, notas e meta, calcula os resultados em `Dispatchers.Default` e expõe o estado à `SearchScreen`. Abrir uma nota bloqueada reusa o fluxo `Authenticator` + `LockSession` da lista.

```mermaid
graph TD
    NS[NotesScreen: lupa] --> NAV[Routes.SEARCH]
    NAV --> SS[SearchScreen]
    SS --> SVM[SearchViewModel]
    SVM --> R[NoteRepository: notes + meta]
    SVM --> Q[parseQuery]
    SVM --> S[search: matching, ordem, trecho, destaques]
    SS --> SUG[suggestionsAt]
    SS --> AU[Authenticator + LockSession]
    S --> F[fold: sem acento/maiúscula, mesmo tamanho]
```

---

## Code Reuse Analysis

| Component | Location | How to Use |
| --------- | -------- | ---------- |
| `sortForList`, `hasOpenTask`, `isToday` | `domain/Filters.kt` | Ordem dos resultados, filtro "Tarefas", `@hoje`, `@tarefas` |
| `matchesTag`, `buildTagTree` | `domain/TagTree.kt` | Atalho `#tag` e lista de tags das sugestões |
| `previewOf` | `domain/Preview.kt` | Prévia quando o termo só está no título; base para limpar o markdown do trecho |
| `NoteMeta` | `domain/NoteMeta.kt` | Fixadas e bloqueadas |
| `CircleIconButton`, padrão de linha de `NoteItem` | `ui/notes/NotesScreen.kt` | Lupa na lista; visual dos resultados |
| Fluxo de abrir nota bloqueada (`authenticate()` + `lockSession.unlock`) | `ui/notes/NotesScreen.kt:125-140` | Extrair para uma função compartilhada e usar nos resultados |
| `AppTransitions` | `ui/AppTransitions.kt` | A rota nova herda o deslizar |
| `TestApp`, `FakeAuthenticator`, teclado falso | testes | Testes de UI |

---

## Components

### fold (domain)

- **Location**: `domain/Fold.kt`
- **Interface**: `fold(text: String): String`: troca cada caractere pela letra base em minúscula (NFD do caractere, sem marcas combinantes), **mantendo o mesmo tamanho**, para que os índices achados no texto dobrado sirvam no texto original.

### parseQuery (domain)

- **Location**: `domain/SearchQuery.kt`
- **Interface**: `parseQuery(raw: String): SearchQuery`, com `SearchQuery(words: List<String>, tags: List<String>, scopes: Set<SearchScope>)` e `enum SearchScope { TODAY, TASKS, PINNED, LOCKED }`.
- **Regras**: separa por espaço; um termo `#x` vai para `tags` (sem o `#`); `@hoje`, `@tarefas`, `@fixadas` e `@bloqueadas` (dobrados) vão para `scopes`; o resto vai para `words`, já dobrado. Uma consulta vazia tem as três listas vazias.

### search (domain)

- **Location**: `domain/Search.kt`
- **Interface**: `search(notes, meta, query, filter: SearchFilter, now, zone): List<SearchHit>`, com `enum SearchFilter { ALL, TITLES, TASKS }`.
- **SearchHit**: `note`, `locked`, `titleRanges: List<IntRange>`, `snippet: String` e `snippetRanges: List<IntRange>`.
- **Regras**:
  - **Sem resultado:** se `words`, `tags` e `scopes` estão todos vazios, a lista é vazia.
  - **Casamento:** cada palavra precisa estar no título dobrado ou, se a nota não está bloqueada e o filtro não é TITLES, no texto dobrado.
  - **Restrições:** as tags e os escopos se aplicam como na gaveta; o filtro TASKS exige `hasOpenTask`.
  - **Ordem:** a de `sortForList`.
- **Trecho**:
  - Se a nota está bloqueada, o trecho fica vazio (a UI mostra "Nota bloqueada").
  - Se alguma palavra aparece no corpo, o trecho é o texto sem markdown a partir de até 30 caracteres antes da primeira ocorrência (ajustado ao início de uma palavra), com "…" na frente se cortado, até 200 caracteres. Os `snippetRanges` cobrem cada ocorrência de cada palavra no trecho.
  - Senão, o trecho é `previewOf`, sem destaques.
- **Destaque no título**: `titleRanges` traz todas as ocorrências de cada palavra no título exibido.

### suggestionsAt (domain)

- **Location**: `domain/SearchSuggestions.kt`
- **Interface**: `suggestionsAt(text, cursor, tags: List<String>): Suggestions?`, com `Suggestions(start, end, options: List<String>)`.
- **Regras**: devolve null se o termo sob o cursor não começa com `#` nem `@`. Com `#`, sugere as tags (caminho completo) que começam com o que já foi digitado, em ordem alfabética. Com `@`, sugere `@hoje`, `@tarefas`, `@fixadas` e `@bloqueadas` filtradas pelo prefixo. Aplicar uma sugestão troca `start..end` pela opção mais um espaço.

### SearchViewModel (ui)

- **Location**: `ui/search/SearchViewModel.kt`
- **State**: `query: String`, `filter: SearchFilter`, `hits: List<SearchHit>` e `tags: List<String>`.
- **Calculation**: `combine(repository.notes, repository.meta, query, filter)` calcula em `Dispatchers.Default` (injetável nos testes), com o relógio injetável para `@hoje`.

### SearchScreen (ui)

- **Location**: `ui/search/SearchScreen.kt`
- **Layout**: campo arredondado com lupa e "Limpar", "Cancelar" à direita; chips (Tudo, Só títulos, Tarefas); contagem; lista; mensagens de vazio e de nada encontrado; barra "# @" com sugestões acima do teclado.
- **Results**: o título e o trecho recebem destaque com `SpanStyle(background = accentFill.copy(alpha = 0.35f))`. A nota bloqueada mostra o cadeado e "Nota bloqueada". Tocar abre a nota, passando pela autenticação se ela estiver bloqueada.
- **Navigation**: `Routes.SEARCH`. A lupa (`CircleIconButton(Search, "Buscar")`) fica à direita do título na `NotesScreen`. Como o ViewModel tem o escopo do destino da rota, a busca reabre vazia.

---

## Error Handling Strategy

| Error Scenario | Handling | User Impact |
| -------------- | -------- | ----------- |
| Autenticação cancelada num resultado bloqueado | Continua na busca | Nada abre |
| Sem credencial no celular | A mesma mensagem da lista | Snackbar "Configure um bloqueio de tela…" |
| Termo com caracteres de regex | A busca usa `indexOf` no texto dobrado, sem regex | Casamento literal |

---

## Risks & Concerns

| Concern | Location | Impact | Mitigation |
| ------- | -------- | ------ | ---------- |
| Vazamento do texto de nota bloqueada | `domain/Search.kt` | Segurança (lição L-008) | Regra no domínio (corpo nunca consultado) + testes de UI e de domínio + mutantes pelo verificador |
| O `fold` mudar o tamanho do texto (ligaduras como "ß"/"ﬁ") | `domain/Fold.kt` | Destaque desalinhado | Dobrar caractere por caractere e ficar com 1 caractere: se a decomposição gera mais de um caractere base, mantém o caractere original em minúscula. Testado |
| Busca a cada letra em notas grandes | `SearchViewModel` | Trava a UI | Calcular em `Dispatchers.Default`; `collectLatest` cancela a busca anterior |
| Duplicar o fluxo de autenticação (lição L-011) | `NotesScreen` / `SearchScreen` | Uma cópia pode ficar sem a proteção | Extrair a função `openWithUnlock` compartilhada e testar nas duas telas |

---

## Tech Decisions

| Decision | Choice | Rationale |
| -------- | ------ | --------- |
| Dobra de acentos | Por caractere, sem mudar o tamanho | Os índices servem direto para destacar o texto original |
| Busca sem regex | `indexOf` no texto dobrado | Casamento literal, sem escapar caracteres |
