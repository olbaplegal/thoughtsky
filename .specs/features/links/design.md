# Links entre Notas Design

**Spec**: `.specs/features/links/spec.md`
**Status**: Approved

---

## Architecture Overview

Toda a lógica de links é função pura em `domain/Links.kt` (Kotlin puro, testado na JVM, AD-003). A UI só pede ao domínio: onde estão os links, para onde apontam, quais sugestões mostrar. A reescrita na renomeação acontece **dentro do `NoteRepository.save`**, sob o mesmo `Mutex` de toda gravação, então nenhum caminho de salvamento escapa dela. Não há índice nem cache (AD-001): "Citada por" e a resolução leem a lista de notas em memória que o repositório já mantém.

```mermaid
graph TD
    T[texto da nota] --> L[domain/Links.kt]
    L -->|noteLinks| H[MarkdownHighlighter: cor e marcas escondidas]
    L -->|linkAt| E[EditorScreen: toque no link]
    L -->|linkSuggestions| S[LinkSuggestionsBar]
    L -->|retargetLinks| R[NoteRepository.save]
    R --> F[NoteFileStore.writeKeepingTime]
    L -->|backlinksOf| I[NoteInfoSheet: Citada por]
    L -->|previewParts| P[NotesScreen: prévia roxa]
    E -->|Routes.editor file/title| N[AppNavHost]
```

### Abordagens consideradas

| | Abordagem | Veredito |
| - | --------- | -------- |
| **A** | Link por nome de arquivo (`[[nome]]`), regex no domínio, reescrita no `save` do repositório | **Escolhida.** Simples, sem estado novo, o `.md` fica puro e igual ao Obsidian |
| B | Índice de links em cache (`.thoughtsky.json` ou memória persistida) | Rejeitada: viola AD-001 (sem cache) e pode dessincronizar com o Syncthing |
| C | Reescrever os links pelo `EditorViewModel` (`onRenamed`) | Rejeitada: só vale para renomeação pelo editor e fora do `Mutex`, então abre corrida com outros salvamentos |

---

## Code Reuse Analysis

### Existing Components to Leverage

| Component | Location | How to Use |
| --------- | -------- | ---------- |
| `maskCode` (código inline e cercado) | `domain/TagParser.kt` | Tornar `internal` e usar em `noteLinks`: define o que é "código" no app |
| `baseFileName`, `uniqueFileName` | `domain/FileNames.kt` | Resolver o alvo (`baseFileName(alvo)`) e achar o nome novo |
| `fold` | `domain/Fold.kt` | Sugestões sem acento e sem caixa |
| `suggestionsAt` / `Suggestions` / `applySuggestion` | `domain/SearchSuggestions.kt`, `ui/search/SearchToolbar.kt` | Mesmo formato (`start`, `end`, `options`); `complete` não serve (põe espaço), então `completeLink` é próprio |
| `TagSuggestionsBar` | `ui/editor/TagSuggestions.kt` | Extrair a barra de chips para um componente comum e reaproveitar para links |
| `hiddenSyntax`, `visible(start,end)` | `editor/MarkdownHighlighter.kt` | Esconder `[[`, `alvo\|`, `]]` sem mudar o comprimento (mapeamento 1:1 mantido) |
| `taskLineAt` + `pointerInput` | `ui/editor/EditorScreen.kt:513` | Mesmo padrão de gesto para o toque no link (consome o toque) |
| `AttachmentOverlay.onOpen` | `ui/attachments/AttachmentOverlay.kt` | Modelo de "toque abre, não põe cursor" |
| `plainBodyOf` / `previewOf` | `domain/Preview.kt` | Trocar `[[…]]` pelo texto exibido; a busca já usa `plainBodyOf` (LINK-05 AC 4 e 5) |
| `NoteFileStore.writeBytes` | `data/NoteFileStore.kt:71` | Base de `writeKeepingTime` (grava em `x.md` ou `.lixeira/x.md`) |
| `NoteInfoSheet` | `ui/editor/NoteInfoSheet.kt` | Nova linha "Citada por" |

### Integration Points

| System | Integration Method |
| ------ | ------------------ |
| `NoteRepository.save` | Depois de `store.rename`, chama `retargetAll(oldBase, newBase)` sob o `Mutex` |
| `AppNavHost` / `Routes.EDITOR` | Argumento novo `title` (nota nova vinda de link quebrado); abrir link = `navController.navigate(Routes.editor(...))` empilhado |
| `EditorViewModel` | Passa a adotar texto de fora (ver Componentes) |
| `Theme` | Cor `link` em `ThoughtskyColors` e em `EditorColors` |

---

## Components

### Links (domain)

- **Purpose**: Achar, resolver, sugerir e reescrever `[[…]]`.
- **Location**: `domain/Links.kt`
- **Interfaces**:
  - `noteLinks(text: String): List<NoteLink>` - `NoteLink(start, end, target, alias, targetStart, shownStart, shownEnd)`; ignora código, `![[`, `\[[` e formas inválidas (LINK-01 AC 9, 11)
  - `resolveLink(target: String, notes: List<Note>): Note?` - `baseFileName(target.trim())` sem caixa contra `fileName.removeSuffix(".md")`; as `notes` já excluem a lixeira (AC 10)
  - `linkAt(text: String, offset: Int): NoteLink?` - link cujo texto exibido contém `offset`
  - `retargetLinks(text: String, oldBase: String, newBase: String): Retargeted` - `Retargeted(text, changed: Boolean)`; só toca links cujo `baseFileName(alvo)` iguala `oldBase` sem caixa; mantém o alias; sem alias vira `[[newBase]]` (LINK-03 AC 1-3, 9, 10)
  - `backlinksOf(note: Note, notes: List<Note>): List<Note>` - notas (sem a própria) com algum link que resolve para `note`, da mais recente à mais antiga, sem repetição (LINK-04)
  - `linkSuggestions(text: String, cursor: Int, notes: List<Note>, self: String?): LinkSuggestions?` - `LinkSuggestions(start, end, options: List<String>)` com até 5 nomes; vazio vira `null` (LINK-02)
  - `completeLink(text: String, s: LinkSuggestions, name: String): SuggestionEdit` - troca `[[pla` por `[[Nome]]`, cursor depois de `]]`
  - `previewParts(text: String): PreviewText` - texto da prévia (200 caracteres) mais as faixas dos links, para pintar de roxo
  - `mapCursor(old: String, new: String, cursor: Int): Int` - cursor depois de uma troca externa (prefixo/sufixo comuns)
- **Dependencies**: `TagParser.maskCode`, `FileNames`, `Fold`
- **Reuses**: ver tabela acima

### Realce e marcas escondidas (editor)

- **Purpose**: Pintar o link em roxo e esconder `[[`, `alvo|`, `]]` fora do cursor.
- **Location**: `editor/MarkdownHighlighter.kt` (`highlight` ganha o parâmetro `resolved: (NoteLink) -> Boolean`; `EditorColors` ganha `link`)
- **Interfaces**: `highlight(text, colors, hideSyntax, cursor, linkExists)`; link resolvido: cor `link`; quebrado: cor `link` com sublinhado tracejado (`TextDecoration`; se o Compose não tiver tracejado, sublinhado pontilhado desenhado em `drawBehind`, decisão de implementação)
- **Dependencies**: `noteLinks`
- **Reuses**: `visible`, `hiddenSyntax`, `syntax`. As marcas do link seguem a regra da spec (só sob o cursor), com `hideSyntax` ligado ou não, então usam `visible` como se fosse `true`; o comprimento não muda

### Toque no link (editor)

- **Purpose**: Abrir a nota citada sem mover o cursor.
- **Location**: `ui/editor/EditorScreen.kt` (novo `pointerInput` ao lado do de tarefas) e `ui/editor/LinkActions.kt`
- **Interfaces**: `linkUnderTap(position, text, layout, mapping, slop): NoteLink?` (como `taskLineAt`); `EditorScreen(onOpenLink: (fileName: String?, title: String) -> Unit)`; o clique chama `viewModel.flush()` e depois `onOpenLink`
- **Regras**: link para a própria nota: não faz nada; nota bloqueada: o `EditorScreen` do destino já exige autenticação; link quebrado: `onOpenLink(null, alvo)`
- **Dependencies**: `linkAt`, `resolveLink`, `layoutAttachments.mapping`
- **Reuses**: `taskLineAt`

### Sugestões de link (editor)

- **Purpose**: Lista de notas ao digitar `[[`.
- **Location**: `ui/editor/LinkSuggestions.kt`; usada em `EditorScreen.kt:436`, no mesmo ponto das sugestões de tag
- **Interfaces**: `editorLinkSuggestions(value, notes, meta, fileName): LinkSuggestions?`; `LinkSuggestionsBar(options, onPick)` (barra comum extraída de `TagSuggestionsBar`)
- **Dependencies**: `linkSuggestions`, `completeLink`
- **Reuses**: `TagSuggestionsBar`; ignora `settings.autocompleteTags` (tags e links são recursos diferentes)

### Renomeação com links (data)

- **Purpose**: Manter links válidos quando o título renomeia o arquivo.
- **Location**: `data/NoteRepository.kt` (`save`) e `data/NoteFileStore.kt` (`writeKeepingTime`)
- **Interfaces**:
  - `NoteFileStore.writeKeepingTime(path: String, text: String, modifiedAt: Long)` - `writeBytes` seguido de `File.setLastModified`
  - `NoteRepository.retargetAll(oldBase, newBase, ownName)` (privada, no `Mutex`): percorre `store.listNotes()` e `store.listTrash()`; para cada nota com `changed`, grava com o `modifiedAt` original; `IOException` por nota é engolida e segue para a próxima; só depois de `store.rename` e `store.write(target, ...)` da própria nota; notas bloqueadas, arquivadas e da lixeira entram igual (LINK-03 AC 5, 8)
  - O texto da própria nota passa por `retargetLinks` antes de `store.write(target, ...)` (AC 4)
- **Dependencies**: `retargetLinks`, `NoteFileStore`
- **Reuses**: `updateMeta` fica como está (não há marcas para mudar); `reload()` no fim

### Editor adota texto de fora

- **Purpose**: Depois de uma renomeação, o editor aberto (ele mesmo ou outro na pilha de volta) não pode sobrescrever links reescritos com texto velho.
- **Location**: `ui/editor/EditorViewModel.kt`, `ui/editor/EditorScreen.kt`
- **Interfaces**: `EditorUiState.external: ExternalText?` (`text`, número incremental); o ViewModel observa `repository.notes`; quando o arquivo da nota tem texto diferente de `savedText` **e** `state.text == savedText` (nenhuma digitação pendente), adota: `savedText` e `state.text` passam a ser o do arquivo. O `EditorScreen` aplica com `mapCursor` e zera o histórico de desfazer (desfazer não restaura links velhos)
- **Dependencies**: `mapCursor`
- **Reuses**: `savedText`, `saveMutex`

### Nota nova vinda de link quebrado

- **Purpose**: Abrir uma nota que já nasce com o título do link.
- **Location**: `ui/AppNavHost.kt` (`Routes.editor(file, title)`, argumento `title` anulável), `EditorViewModel(initialText)`, `EditorScreen`
- **Regras**: com `title`, o texto inicial é o título, o cursor vai ao fim e o editor **não** aplica "Criar novas notas com"; `isUntouchedNewNote` não vale (o título é conteúdo, spec Edge Cases)
- **Reuses**: caminho de nota nova já existente (`fileName == null`)

### Citada por (folha de informações)

- **Purpose**: Listar quem cita esta nota.
- **Location**: `ui/editor/NoteInfoSheet.kt`
- **Interfaces**: `NoteInfoSheet(..., citedBy: List<Note>, onOpenNote: (String) -> Unit)`; a linha só existe com `citedBy` não vazio; `EditorScreen` calcula `backlinksOf` com `remember(notes, value.text)` (o editor passa o texto atual como nota)
- **Reuses**: `InfoRow`

### Prévia colorida (lista)

- **Purpose**: Mostrar o texto do link em roxo na prévia.
- **Location**: `domain/Preview.kt` (`plainBodyOf` troca `[[…]]` pelo texto exibido; `previewParts` devolve as faixas), `domain/Note.kt` (`previewLinks` lazy), `ui/notes/NotesScreen.kt:589` (`AnnotatedString` com `SpanStyle(color = colors.link)`)
- **Reuses**: `plainBodyOf` (a busca herda o texto sem colchetes); a nota bloqueada segue com `LOCKED_PREVIEW`

---

## Data Models

```kotlin
data class NoteLink(
    val start: Int, val end: Int,        // do primeiro "[" ao último "]" + 1
    val target: String,                   // alvo já sem espaços nas pontas
    val alias: String?,                   // texto depois de "|", ou null
    val shownStart: Int, val shownEnd: Int, // trecho exibido: alias, ou o alvo
)
data class LinkSuggestions(val start: Int, val end: Int, val options: List<String>)
data class Retargeted(val text: String, val changed: Boolean)
data class PreviewText(val text: String, val links: List<IntRange>)
```

Sem modelo persistido novo: os links vivem só no texto do `.md`.

---

## Error Handling Strategy

| Error Scenario | Handling | User Impact |
| -------------- | -------- | ----------- |
| Falha ao gravar uma nota citante na renomeação | `IOException` engolida por nota; as demais seguem | Renomeação vale; a nota que falhou fica com link antigo, sem mensagem (decisão da spec) |
| `store.rename` da própria nota falha | Exceção sobe como hoje; nenhuma reescrita roda | `saveFailed` do editor, como hoje |
| Alvo do link inexiste | `resolveLink` devolve `null` | Link tracejado; toque cria nota |
| Toque num link enquanto há texto não salvo | `flush()` antes de navegar | Nota de origem salva; Voltar volta |

---

## Risks & Concerns

| Concern | Location (file:line) | Impact | Mitigation |
| ------- | -------------------- | ------ | ---------- |
| `highlight` já é uma função longa (regex, zonas, spans) e ganha mais um bloco | `editor/MarkdownHighlighter.kt:96` | Mais difícil de testar e de ler | Os links vêm de `noteLinks`, em teste próprio; o `highlight` só aplica estilos, com testes de realce por caso |
| Gravar de novo uma nota de fora reseta a data de criação (rename atômico `.tmp`), igual a um salvamento normal | `data/NoteFileStore.kt:71` | "Criada em" das notas reescritas pode mudar | Comportamento já existente em todo salvamento; só a data de modificação é preservada (spec); registrar como limitação, sem tarefa |
| Editor aberto na pilha de volta guarda texto velho depois que outra nota o reescreveu | `ui/editor/EditorViewModel.kt:63` | Digitar nele sobrescreveria links novos | Mecanismo "adota texto de fora" (só sem digitação pendente) |
| Digitar durante o salvamento da renomeação deixa link próprio velho | `ui/editor/EditorViewModel.kt:73` | Janela de milissegundos; link de si mesmo fica quebrado | Aceito: o `retarget` roda de novo no próximo salvamento que renomeie; rara |
| Toque que abre em vez de pôr cursor conflita com o gesto do `BasicTextField` | `ui/editor/EditorScreen.kt:513` | Toque em link não abre, ou abre e move o cursor | Mesmo padrão provado de `taskLineAt` (consome na passagem `Initial`); teste de UI cobre |
| Cada tecla com `[[` recalcula sugestões sobre todas as notas | `ui/editor/EditorScreen.kt:436` | Custo O(notas) por tecla; AD-001 já aceita a leitura inteira em memória | Cálculo só quando há `[[` aberto na linha do cursor; 5 resultados |
| Teste de cobertura: nenhum teste de notas bloqueadas/da lixeira reescritas | `data/NoteRepository.kt` | Reescrita incompleta passaria | Tarefas de teste para bloqueada, arquivada e lixeira (LINK-03 AC 5) |

---

## Tech Decisions (only non-obvious ones)

| Decision | Choice | Rationale |
| -------- | ------ | --------- |
| Identidade do link | Nome do arquivo sem `.md`, comparado sem caixa | O nome já deriva do título; sem id novo; igual ao Obsidian |
| Onde reescrever | Dentro de `NoteRepository.save`, sob o `Mutex` | Atômico com a renomeação; vale para qualquer chamador |
| Sugestões independem de `autocompleteTags` | Sempre ativas | A opção fala de tags; link é outro recurso |
| Toque no link | `pointerInput` no `Initial`, como tarefas | Padrão já testado no app |
| Marcas do link | Só sob o cursor, mesmo com "Ocultar markdown" desligado | Spec: "mesma regra de marcas, só sob o cursor" |
| Rewrite sem alias | O link passa a mostrar o nome novo | Spec (LINK-03 AC 3) |

> **Project-level decision:** AD-008 (link `[[nome]]` pelo nome do arquivo, reescrito no `save`) foi registrado em `.specs/STATE.md`.
