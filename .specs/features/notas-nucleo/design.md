# Núcleo de Notas — Design

**Spec**: `.specs/features/notas-nucleo/spec.md`
**Status**: Approved (abordagem "ler a pasta direto", escolhida pelo usuário em 2026-11-18)

---

## Architecture Overview

Os arquivos `.md` são a única fonte de verdade. Um `NoteRepository` lê a pasta inteira para a memória (`StateFlow<List<Note>>`) ao abrir o app e sempre que ele volta ao primeiro plano. Todas as escritas passam pelo repositório, que atualiza a memória logo depois de gravar. Título, tags e prévia são derivados do texto por funções puras e nunca são guardados.

```mermaid
graph TD
    UI[Telas Compose] --> VM[ViewModels]
    VM --> R[NoteRepository]
    R --> FS[NoteFileStore: java.io.File]
    FS --> D[(Documents/Thoughtsky/*.md)]
    FS --> L[(Documents/Thoughtsky/.lixeira/*.md)]
    R --> P[Funções puras: NoteTitle, FileNames, TagParser, Preview]
    VM --> T[TagTree]
    E[EditorScreen] --> H[MarkdownHighlighter: VisualTransformation]
    E --> F[FormatActions / ListContinuation]
    A[MainActivity onResume] --> R
    A --> SP[StoragePermission]
```

Camadas e regras:

- **domain/**: Kotlin puro, sem Android. Tudo o que tem regra (título, nome de arquivo, tags, árvore, prévia, formatação, continuação de lista, realce) mora aqui e é testado com JUnit na JVM.
- **data/**: `NoteFileStore` (I/O sobre um `File` raiz, que nos testes é uma pasta temporária) e `NoteRepository` (estado em memória, salvamento serializado por `Mutex`).
- **ui/**: Compose + Material 3, com ViewModels. Os testes de tela rodam na JVM com Robolectric e `compose-ui-test`.
- **Injeção**: manual, por um `AppContainer` criado na `Application`. Não usamos Hilt (só 2 ViewModels).

---

## Code Reuse Analysis

Projeto novo: não há código para reaproveitar. O projeto antigo Thoughtsky era Flutter e foi descontinuado.

### Existing Components to Leverage

| Component | Location | How to Use |
| --------- | -------- | ---------- |
| Design aprovado | https://claude.ai/artifact/RXGCyq9u1icz6P7WcBfVCe | Cores, espaçamentos, ícones e textos das telas A, B, D, H e do editor claro e escuro |
| Android SDK, platform 36, build-tools 36 | `~/Android/Sdk` | compileSdk/targetSdk 36 |
| Cache do Gradle (AGP 9.x, Kotlin 2.4.x, Gradle 9.8.2) | `~/.gradle` | Versões já baixadas, o que acelera o primeiro build |

### Integration Points

| System | Integration Method |
| ------ | ------------------ |
| Armazenamento externo | `Environment.getExternalStoragePublicDirectory(DIRECTORY_DOCUMENTS)/Thoughtsky` + `MANAGE_EXTERNAL_STORAGE` |
| Tema do sistema | `isSystemInDarkTheme()` no Compose |
| Syncthing / Obsidian | Indireto: arquivos `.md` comuns na pasta; nada no código |

---

## Components

### NoteTitle / FileNames (domain)

- **Purpose**: Derivar o título e o nome de arquivo seguro de um texto.
- **Location**: `app/src/main/java/dev/thoughtsky/app/domain/FileNames.kt`
- **Interfaces**:
  - `titleOf(text: String): String`: primeira linha não vazia, sem os `#` e espaços do início; "Sem título" se não houver.
  - `baseFileName(title: String): String`: troca `/ \ : * ? " < > |` por `-`, corta em 100 caracteres e remove espaços e pontos do fim.
  - `uniqueFileName(base: String, taken: Set<String>, current: String?): String`: `base.md`, ou `base 2.md`, `base 3.md`…; o próprio arquivo atual não conta como ocupado. A comparação ignora maiúsculas.
- **Dependencies**: nenhuma.

### TagParser (domain)

- **Purpose**: Extrair as tags de um texto.
- **Location**: `domain/TagParser.kt`
- **Interfaces**:
  - `tagsOf(text: String): List<String>`: tags únicas na ordem de aparição. Regex `(?<=^|\s)#([\p{L}\p{N}_\-]+(?:/[\p{L}\p{N}_\-]+)*)`, aplicada depois de remover blocos ``` e trechos entre crases.
  - `tagRanges(text: String): List<IntRange>`: posições das tags no texto, usadas pelo realce.
- **Notes**: `#` seguido de espaço não casa (é título). Uma `/` no fim é descartada.

### TagTree (domain)

- **Purpose**: Montar a árvore de tags com contagens para a gaveta.
- **Location**: `domain/TagTree.kt`
- **Interfaces**:
  - `buildTagTree(notes: List<Note>): List<TagNode>`: nós ordenados alfabeticamente (sem diferenciar maiúsculas). Cada nó conta as notas que têm a tag ou alguma subtag dele. A grafia exibida é a da primeira ocorrência.
  - `matchesTag(note: Note, path: String): Boolean`: a nota tem `path` ou `path/…` (sem diferenciar maiúsculas).

### Preview (domain)

- **Purpose**: Gerar a prévia de 2 linhas sem símbolos de markdown.
- **Location**: `domain/Preview.kt`
- **Interfaces**: `previewOf(text: String): String`: linhas depois do título, sem as vazias, sem os marcadores `#`, `**`, `_`, `*`, `` ` ``, `- [ ]`, `- [x]`, `- `, `> `, unidas por espaço e limitadas a 200 caracteres. A UI corta em 2 linhas.

### NoteFileStore (data)

- **Purpose**: Fazer o I/O dos arquivos sobre uma pasta raiz.
- **Location**: `data/NoteFileStore.kt`
- **Interfaces**:
  - `listNotes(): List<Note>` e `listTrash(): List<Note>`: só `*.md`, lidos em UTF-8 com substituição de bytes inválidos.
  - `write(fileName: String, text: String)`: grava num `.tmp` e depois `renameTo`, para a escrita ser atômica.
  - `rename(from: String, to: String)`, `delete(fileName)`, `moveToTrash(fileName): String`, `restore(fileName): String` (os dois devolvem o nome final, resolvendo colisão), `deleteFromTrash(fileName)`, `emptyTrash()`.
  - `ensureRoot()`: cria a pasta e `.lixeira/` se faltarem.
- **Dependencies**: `java.io.File`, `FileNames`.

### NoteRepository (data)

- **Purpose**: Guardar o estado em memória e fazer as operações atômicas de nota.
- **Location**: `data/NoteRepository.kt`
- **Interfaces**:
  - `notes: StateFlow<List<Note>>` e `trash: StateFlow<List<Note>>`.
  - `suspend fun refresh()`.
  - `suspend fun save(currentFileName: String?, text: String): String?`: grava ou renomeia. Devolve o nome do arquivo, ou `null` se o texto estiver em branco (nesse caso apaga `currentFileName`, se existir). Usa um `Mutex` para serializar as gravações. Pula a escrita se o conteúdo e o nome não mudaram (idempotência).
  - `suspend fun trash(fileName)`, `undoTrash(trashedName, originalName)`, `restore(fileName)`, `deleteForever(fileName)`, `emptyTrash()`.
- **Dependencies**: `NoteFileStore`, `Dispatchers.IO` (injetável nos testes).

### StoragePermission (ui/platform)

- **Purpose**: Consultar e pedir a permissão de acesso a todos os arquivos.
- **Location**: `platform/StoragePermission.kt`
- **Interfaces**: `isGranted(): Boolean` (`Environment.isExternalStorageManager()`) e `requestIntent(): Intent` (`ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` com `package:` + o id do app).
- **Notes**: Fica atrás de uma interface para os testes de UI simularem a permissão concedida ou negada.

### MarkdownHighlighter (editor)

- **Purpose**: Aplicar o markdown discreto sem mudar o texto.
- **Location**: `editor/MarkdownHighlighter.kt`
- **Interfaces**:
  - `highlight(text: String, colors: EditorColors): AnnotatedString`: puro e testável. Pinta os títulos `#`/`##`/`###`, `**negrito**`, `_itálico_`/`*itálico*`, tarefas e tags, com os símbolos na cor de sintaxe.
  - `MarkdownVisualTransformation`: envolve `highlight` com `OffsetMapping.Identity`.
- **Notes**: Na caixa de seleção, `[ ]`/`[x]` é trocado pelos glifos `☐`/`☑` mais 2 espaços de mesmo tamanho, para manter o mapeamento identidade. O toque na caixa é detectado pelo offset do `TextLayoutResult` e chama `toggleTask`.

### FormatActions / ListContinuation (editor)

- **Purpose**: Fazer as edições da barra de formatação e a continuação de listas como funções puras sobre `TextFieldValue`.
- **Location**: `editor/FormatActions.kt`
- **Interfaces**:
  - `toggleBold`, `toggleItalic`, `cycleHeading`, `insertBullet`, `insertTask`, `insertTag`, `toggleTask(value, lineIndex)`: todas recebem e devolvem `TextFieldValue`.
  - `continueList(old: TextFieldValue, new: TextFieldValue): TextFieldValue`: se `new` inseriu um `\n` no fim de uma linha de lista ou tarefa, aplica a continuação ou remove o marcador vazio.

### Telas (ui)

- **Location**: `ui/`
- `PermissionScreen`: título "Permitir acesso às notas", a explicação e o botão "Permitir".
- `NotesScreen`: `ModalNavigationDrawer` com `TagDrawer`, barra do topo com o título da seleção, `LazyColumn` com `SwipeToDismissBox` (para a lixeira), FAB, estado vazio e snackbar "Nota movida para a lixeira" com "Desfazer".
- `TagDrawer`: "Notas", "Sem tag", a árvore expansível com contagens e "Lixeira".
- `TrashScreen`: lista, "Esvaziar lixeira" com confirmação e o estado vazio com a ilustração do céu (vetor).
- `TrashNoteScreen`: leitura apenas, com "Restaurar" e "Apagar para sempre" (este com confirmação).
- `EditorScreen`: `BasicTextField(TextFieldValue)` com `MarkdownVisualTransformation`, a barra de formatação visível enquanto o IME está aberto (`WindowInsets.isImeVisible`) e o salvamento automático.
- **ViewModels**: `NotesViewModel` (seleção atual, lista filtrada, árvore, lixeira) e `EditorViewModel` (texto, nome de arquivo atual, debounce de 1 s, `saveNow()` em `onStop` e ao voltar).
- **Navegação**: `navigation-compose` com as rotas `permission`, `notes`, `editor?file=`, `trash` e `trash/{file}`.

### Tema (ui/theme)

- **Location**: `ui/theme/`
- Papel: fundo `#FBFAF7`, superfície `#F4F2ED`, texto `#1F2026`, secundário `#6B6E78`, sintaxe `#B9BBC2`, destaque `#3F5BD9`.
- Noite: fundo `#1C1D21`, gaveta `#16171A`, superfície `#26272C`, texto `#E8E8EA`, secundário `#9C9EA6`, sintaxe `#55585F`, destaque `#8FA2FF`, preenchimento `#4A63D8`.
- Fontes: Inter (interface) e Literata (editor), embutidas em `res/font`. As duas são OFL, baixadas do repositório google/fonts.

---

## Data Models

```kotlin
data class Note(
    val fileName: String,      // "Reunião de sexta.md": a identidade da nota
    val text: String,
    val modifiedAt: Long,      // File.lastModified()
) {
    val title: String get() = titleOf(text)
    val tags: List<String> get() = tagsOf(text)   // calculado uma vez por instância (lazy)
    val preview: String get() = previewOf(text)
}

data class TagNode(
    val name: String,          // "app"
    val path: String,          // "ideias/app"
    val count: Int,
    val children: List<TagNode>,
)

sealed interface ListSelection {
    data object All : ListSelection
    data object Untagged : ListSelection
    data class Tag(val path: String) : ListSelection
}
```

**Relationships**: uma nota tem N tags derivadas do texto, e uma tag pertence a um caminho da árvore. Nada disso é persistido; tudo é recalculado a partir dos arquivos.

---

## Error Handling Strategy

| Error Scenario | Handling | User Impact |
| -------------- | -------- | ----------- |
| Permissão ausente ou revogada | O `MainActivity` checa em `onResume` e navega para `permission` | Vê a tela "Permitir acesso às notas" |
| Falha de I/O ao gravar | `save` lança `IOException`; o ViewModel captura, mantém o texto e marca `saveFailed` | Snackbar "Não foi possível salvar. Tentaremos de novo."; a próxima gravação tenta de novo |
| Arquivo apagado por fora durante a edição | `write` recria o arquivo | Nenhum |
| Arquivo com UTF-8 inválido | Leitura com substituição; o editor só grava se o texto mudar | Vê `�` nos bytes inválidos |
| Colisão de nome ao renomear ou restaurar | `uniqueFileName` gera ` 2`, ` 3`… | Arquivo com sufixo |
| Gravações concorrentes (debounce + sair) | Um `Mutex` no repositório; o mesmo conteúdo não regrava | Um único arquivo final |

---

## Risks & Concerns

| Concern | Location (file:line) | Impact | Mitigation |
| ------- | -------------------- | ------ | ---------- |
| `MANAGE_EXTERNAL_STORAGE` é restrita na Play Store | `AndroidManifest.xml` (novo) | Publicar na Play exigiria justificativa | Uso pessoal (APK assinado); trocar por SAF depois, se for publicar. Registrado como AD-002 |
| A troca de glifo na caixa de seleção depende de caracteres de mesma largura | `editor/MarkdownHighlighter.kt` (novo) | Cursor desalinhado na linha de tarefa | Teste de UI que confirma o offset do toque; se falhar, desenhar a caixa via `drawBehind` sem trocar caracteres |
| Robolectric precisa suportar o targetSdk 36 | `app/build.gradle.kts` (novo) | Os testes de UI na JVM não rodam | Fixar `@Config(sdk = [35])` nos testes de Robolectric se a 36 não for suportada; conferir no T1 |
| Ler a pasta inteira a cada retomada | `data/NoteRepository.kt` (novo) | Lento com mais de 5 mil notas | Aceito pela escolha "ler a pasta direto"; ler em `Dispatchers.IO` sem bloquear a UI |
| Versões exatas de AGP, Kotlin e Compose BOM não verificadas nesta fase | `gradle/libs.versions.toml` (novo) | O build pode falhar | O T1 fixa as versões estáveis mais recentes e prova com `./gradlew test assembleDebug` |

---

## Tech Decisions (only non-obvious ones)

| Decision | Choice | Rationale |
| -------- | ------ | --------- |
| Editor | `BasicTextField(TextFieldValue)` + `VisualTransformation` | API estável que permite estilos por trecho com mapeamento identidade; a API nova `TextFieldState` ainda não permite estilos na saída de forma simples |
| Identidade da nota | O nome do arquivo | Não há banco; o nome é a chave natural e é estável entre releituras |
| Gravação atômica | `.tmp` + `renameTo` | Evita um `.md` truncado se o app morrer no meio da gravação, e o Syncthing nunca vê um arquivo pela metade |
| Testes de UI | Robolectric + `compose-ui-test` na JVM | O gate roda sem precisar de aparelho conectado |
| Injeção | `AppContainer` manual | Só 2 ViewModels; o Hilt seria cerimônia |
