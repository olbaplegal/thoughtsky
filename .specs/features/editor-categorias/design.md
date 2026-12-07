# Editor e Categorias (v1.1) — Design

**Spec**: `.specs/features/editor-categorias/spec.md`
**Status**: Approved

---

## Architecture Overview

A arquitetura continua a mesma da v1 (AD-001, AD-003): os `.md` são a fonte das notas, a lógica fica em Kotlin puro e as telas em Compose. O que muda:

1. **Metadados**: o arquivo `.thoughtsky.json` (AD-004) guarda as notas fixadas e bloqueadas. O `NoteRepository` lê esse arquivo junto com as notas e o mantém em dia ao renomear, mandar para a lixeira, restaurar e apagar.
2. **Categorias**: `ListSelection` ganha `Tasks`, `Today`, `Locked` e `Pinned`; os filtros são funções puras.
3. **Bloqueio**: um `Authenticator` (BiometricPrompt) fica atrás de uma interface, e uma `LockSession` em memória diz quais notas estão desbloqueadas agora.
4. **Editor**: histórico de desfazer/refazer, ações de bloco e de estilo e o indicador de linha viram funções puras; a tela ganha o topo novo, o indicador, a barra nova e dois painéis.
5. **Navegação**: as transições do `NavHost` passam a deslizar.

```mermaid
graph TD
    NS[NotesScreen + TagDrawer] --> NVM[NotesViewModel]
    ES[EditorScreen] --> EVM[EditorViewModel]
    NVM --> R[NoteRepository]
    EVM --> R
    R --> FS[NoteFileStore: *.md]
    R --> MS[MetaStore: .thoughtsky.json]
    NVM --> F[Filters: hasOpenTask, isToday, pinned first]
    ES --> H[EditHistory]
    ES --> BA[BlockActions / StyleActions]
    ES --> LI[lineIndicator]
    ES --> MH[MarkdownHighlighter + novos estilos]
    NS --> AU[Authenticator: BiometricPrompt]
    ES --> LS[LockSession]
    NAV[AppNavHost] --> TR[AppTransitions: slide]
```

---

## Code Reuse Analysis

### Existing Components to Leverage

| Component | Location | How to Use |
| --------- | -------- | ---------- |
| `NoteRepository` (Mutex, StateFlows, atomic write) | `data/NoteRepository.kt` | Estender com `meta` e com `setPinned`/`setLocked`; propagar renomeações |
| `NoteFileStore.write` (gravação atômica `.tmp` + rename) | `data/NoteFileStore.kt` | O `MetaStore` usa o mesmo padrão de gravação |
| `ListSelection`, `matchesTag` | `domain/TagTree.kt` | Acrescentar os casos novos |
| `FormatActions`, `ListContinuation` | `editor/` | As novas ações seguem o mesmo estilo (`TextFieldValue` → `TextFieldValue`); `toggleBold` etc. viram casos do `applyStyle` |
| `MarkdownHighlighter` | `editor/MarkdownHighlighter.kt` | Acrescentar riscado, sublinhado, código e marca-texto |
| `EditorScreen` (foco, salvar ao sair, toque em tarefa) | `ui/editor/EditorScreen.kt` | Trocar a barra e o topo; manter salvamento e tarefas |
| `TagDrawer`, `NotesScreen` (revelar ao deslizar) | `ui/notes/` | Acrescentar as categorias, o botão Fixar, o toque longo e as linhas bloqueadas |
| `ThoughtskyIcons` | `ui/theme/Icons.kt` | Acrescentar os ícones novos (bandeja, quadrado, calendário, cadeado, alfinete, desfazer, refazer, teclado, documento) |
| `TestApp` + fakes de permissão e teclado | `app/src/test/...` | Acrescentar um `FakeAuthenticator` |

### Integration Points

| System | Integration Method |
| ------ | ------------------ |
| `androidx.biometric` (BiometricPrompt) | `Authenticator` com `BIOMETRIC_STRONG or DEVICE_CREDENTIAL`; o `MainActivity` passa a herdar de `FragmentActivity` (exigência do BiometricPrompt) |
| `kotlinx-serialization-json` | Ler e gravar o `.thoughtsky.json` em Kotlin puro (o `org.json` do Android não roda nos testes da JVM) |
| Navigation Compose | `enterTransition`, `exitTransition`, `popEnterTransition` e `popExitTransition` no `NavHost` |

---

## Components

### NoteMeta (domain)

- **Purpose**: Representar as notas fixadas e bloqueadas, com operações puras.
- **Location**: `domain/NoteMeta.kt`
- **Interfaces**:
  - `data class NoteMeta(val pinned: Set<String> = emptySet(), val locked: Set<String> = emptySet())`: os conjuntos guardam nomes de arquivo.
  - `withPinned(name, on)`, `withLocked(name, on)`, `renamed(from, to)` (move as marcas para o nome novo), `removed(name)`.
  - `isPinned(name)`, `isLocked(name)`.
- **Notes**: Os nomes da lixeira são guardados como `.lixeira/<nome>`, para não colidir com uma nota viva de mesmo nome. Mandar para a lixeira vira `renamed("<nome>", ".lixeira/<nome-na-lixeira>")` e restaurar faz o inverso.

### MetaStore (data)

- **Purpose**: Ler e gravar o `.thoughtsky.json`.
- **Location**: `data/MetaStore.kt`
- **Interfaces**: `read(): NoteMeta` (se o arquivo não existe ou é inválido, devolve `NoteMeta()`) e `write(meta: NoteMeta)` (atômico via `.tmp`).
- **Format**: `{"version":1,"pinned":["Nota.md"],"locked":[".lixeira/Velha.md"]}`.

### NoteRepository (data, modify)

- **Adds**: `meta: StateFlow<NoteMeta>`, `suspend setPinned(name, on)` e `suspend setLocked(name, on)`.
- **Changes**: `save` com renomeação chama `meta.renamed`; `trash`, `undoTrash` e `restore` levam as marcas junto; `deleteForever` e `emptyTrash` removem as marcas; `refresh` relê o meta. Registros sem arquivo são ignorados na leitura, mas mantidos no arquivo.

### Filters (domain)

- **Location**: `domain/Filters.kt`
- **Interfaces**: `hasOpenTask(text)` (alguma linha casa `^\s*- \[ \] `), `isToday(modifiedAt, now, zone)` e `sortForList(notes, meta)` (fixadas primeiro e, dentro de cada grupo, por data decrescente).
- **ListSelection**: ganha `Tasks`, `Today`, `Locked` e `Pinned` (em `domain/TagTree.kt`).

### Authenticator / LockSession (platform)

- **Location**: `platform/Authenticator.kt`
- **Interfaces**:
  - `interface Authenticator { fun canAuthenticate(): Boolean; suspend fun authenticate(title: String): Boolean }`.
  - `class LockSession { fun unlock(name); fun isUnlocked(name): Boolean; fun lockAll() }`: em memória, no `AppContainer`. O `lockAll()` roda no `ON_STOP` do app (`ProcessLifecycleOwner`) e ao sair do editor.
- **Implementation**: `BiometricAuthenticator(activity: FragmentActivity)` usa o `BiometricManager.canAuthenticate(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)` e o `BiometricPrompt` dentro de `suspendCancellableCoroutine`.

### EditHistory (editor)

- **Location**: `editor/EditHistory.kt`
- **Interfaces**: `record(value)`, `undo(current): TextFieldValue?`, `redo(current): TextFieldValue?`, `canUndo` e `canRedo`; limite de 100.
- **Coalescing**: caracteres digitados em sequência (uma inserção de 1 caractere logo após outra, sem espaço nem quebra de linha) entram no mesmo passo. Um espaço, uma quebra de linha, um apagamento, uma colagem ou uma ação da barra começam um passo novo. Assim o desfazer volta palavra por palavra, como num editor comum.

### BlockActions / StyleActions / lineIndicator (editor)

- **Location**: `editor/BlockActions.kt`, `editor/StyleActions.kt`, `editor/LineIndicator.kt`
- **Interfaces**:
  - `applyBlock(value, Block)`, com `enum class Block { H1, H2, H3, BULLET, NUMBERED, TASK, QUOTE, CODE, DIVIDER, LINK }`. Os marcadores de linha substituem o marcador de bloco que já existir na linha (por exemplo, `## ` sobre `# `).
  - `applyStyle(value, Style)`, com `enum class Style { BOLD, ITALIC, UNDERLINE, STRIKE, CODE, HIGHLIGHT }`. Envolve a seleção ou insere o par com o cursor no meio.
  - `lineIndicator(text, cursor): String`, que devolve "≡1", "≡2", "≡3" ou "≡".
- **Reuses**: `FormatActions.toggleBold`/`toggleItalic` passam a delegar para `applyStyle`, e `cycleHeading` sai da barra (os testes dele continuam valendo enquanto a função existir).

### Telas (ui, modify)

- **AppTransitions** (`ui/AppTransitions.kt`): enter `slideInHorizontally(tween(300)) { it }`, exit `slideOutHorizontally(tween(300)) { -it / 3 }`, popEnter `slideInHorizontally(tween(300)) { -it / 3 }`, popExit `slideOutHorizontally(tween(300)) { it }`. Nenhuma usa `fadeIn` ou `fadeOut`.
- **TagDrawer**: "Notas" com a seta de recolher e as 5 subcategorias com os ícones da foto 5; depois "Lixeira" e as tags.
- **NotesScreen**:
  - O deslizar revela [Fixar | Lixeira] (Fixar com o fundo azul-escuro do design B).
  - O toque longo abre um `DropdownMenu` com Fixar/Desafixar, Bloquear/Desbloquear e Mover para lixeira.
  - Uma linha bloqueada mostra o cadeado e "Nota bloqueada"; o alfinete aparece ao lado da data.
  - Tocar numa nota bloqueada chama o `Authenticator` antes de navegar.
- **EditorScreen**:
  - **Topo**: voltar à esquerda e a pílula (i) ⋮ à direita, que mostram o snackbar "Em breve".
  - **Indicador**: um `Box` na margem esquerda, posicionado no `top` da linha do cursor via `TextLayoutResult.getLineTop`. As margens laterais do texto aumentam para caber o indicador.
  - **Barra**: a pílula com Desfazer, Refazer, #, Teclado, Documento e BIU.
  - **Painéis**: aparecem acima da barra e mantêm o teclado aberto; o de blocos é uma grade com ícone e nome, e o de estilos é uma linha de botões.
  - **Nota bloqueada**: se a nota está bloqueada e não está na `LockSession`, o editor não mostra o texto e volta para a lista. É uma defesa extra, porque a lista já autentica antes.

---

## Error Handling Strategy

| Error Scenario | Handling | User Impact |
| -------------- | -------- | ----------- |
| `.thoughtsky.json` inválido | `MetaStore.read` devolve vazio e registra no log | Nada fixado nem bloqueado; o arquivo é reescrito na próxima mudança |
| Falha ao gravar o `.thoughtsky.json` | `IOException` propagada ao ViewModel | Snackbar "Não foi possível salvar. Tentaremos de novo." (a mensagem que já existe) |
| Sem biometria nem PIN | `canAuthenticate()` falso | Snackbar "Configure um bloqueio de tela no Android para bloquear notas." |
| Autenticação cancelada ou falha | `authenticate` devolve falso | Continua na lista, sem abrir a nota |

---

## Risks & Concerns

| Concern | Location (file:line) | Impact | Mitigation |
| ------- | -------------------- | ------ | ---------- |
| O bloqueio não criptografa | `.thoughtsky.json` / `*.md` | Quem tem acesso à pasta ou ao Obsidian lê a nota | Registrado no spec e na conversa com o usuário; a criptografia fica como decisão futura |
| O BiometricPrompt exige `FragmentActivity` | `MainActivity.kt:10` | Trocar a classe base pode afetar o edge-to-edge e o setContent | `FragmentActivity` herda de `ComponentActivity`; conferir com o teste de fumaça e o `ThemeChangeTest` |
| Não dá para testar o BiometricPrompt no Robolectric | `platform/Authenticator.kt` (novo) | A parte real não tem teste automático | A lógica fica atrás da interface e é testada com o fake; a implementação real é fina e o usuário confere no celular |
| O indicador "≡N" depende do layout do texto | `ui/editor/EditorScreen.kt` | Posição errada com quebra de linha visual | Usar a linha visual onde está o cursor (`getLineForOffset`) e testar com uma linha longa que quebra |
| Testar "sem fade" é indireto | `ui/AppTransitions.kt` (novo) | Uma transição com alpha passaria despercebida | Teste de UI com o relógio pausado no meio da transição: a tela nova está deslocada horizontalmente e sem alpha < 1 |
| As marcas da lixeira usam o prefixo `.lixeira/` | `domain/NoteMeta.kt` (novo) | Colisão de nomes entre nota viva e da lixeira | Coberto por testes de lixeira, restauração com colisão e apagar para sempre |

---

## Tech Decisions (only non-obvious ones)

| Decision | Choice | Rationale |
| -------- | ------ | --------- |
| Formato dos metadados | `kotlinx-serialization-json` | Roda na JVM pura dos testes; o `org.json` não |
| Agrupamento do desfazer | Por palavra | Desfazer caractere por caractere é penoso e desfazer a sessão inteira é grosseiro demais |
| Painéis de formatação | Painéis acima da barra, com o teclado aberto | Um bottom sheet fecharia o teclado e cobriria o texto |
| Transição de saída | A tela de baixo desliza 1/3 para a esquerda | O efeito "push/pop" do iOS que aparece nas fotos |
