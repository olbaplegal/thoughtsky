# Imagens e Anexos Design

**Spec**: `.specs/features/anexos/spec.md`
**Status**: Draft

---

## Architecture Overview

A nota continua sendo um único `BasicTextField`. Uma linha de anexo ganha espaço vertical por uma
`VisualTransformation` nova (`AttachmentTransformation`), que reserva a altura da imagem ou do cartão
nessa linha. Por cima do campo, um composable (`AttachmentOverlay`) desenha a imagem ou o cartão no
retângulo da linha. É o mesmo padrão do `TitleIndicator` e das linhas divisórias, que já desenham por
cima do texto usando o `TextLayoutResult`.

```mermaid
graph TD
    Bar[EditorToolbar: Anexar] --> Panel[AttachPanel: Imagem / Câmera / Arquivo]
    Panel --> Picker[AttachmentPicker - platform]
    Picker -->|PickedAttachment| Store[AttachmentStore - data]
    Store -->|anexos/nome| Insert[insertAttachmentLink - editor]
    Insert --> Field[BasicTextField + AttachmentTransformation]
    Info[AttachmentInfoLoader: tipo + tamanho] --> Field
    Field -->|TextLayoutResult| Overlay[AttachmentOverlay: imagem / cartão]
    Overlay -->|toque| Opener[FileOpener - platform]
    Overlay -->|toque longo| Menu[Abrir / Remover da nota]
    Repo[NoteRepository.deleteForever / emptyTrash] --> Store
```

### Abordagens consideradas

| Abordagem | Veredito |
| --------- | -------- |
| **A. Transformação reserva a altura + overlay desenha** | **Escolhida.** Mantém um campo só: Desfazer, seleção, sugestões de tag e salvamento continuam iguais. |
| B. Quebrar a nota em vários campos (texto / imagem / texto) | Rejeitada: o histórico de Desfazer, a seleção que cruza blocos e o cursor entre campos teriam de ser refeitos. |
| C. `InlineTextContent` | Indisponível: `BasicTextField` não aceita conteúdo inline. |

### Como a linha reserva o espaço

`attachmentLines(text)` acha as linhas que são só um link de anexo (fora a primeira linha, que é o
título). Para cada uma, com o bloco já medido (`AttachmentKind` conhecido):

- **Cursor fora da linha**: o texto da linha recebe `hiddenSyntax` (transparente e quase sem largura,
  já usado pelo markdown vivo), então cabe numa linha só. O parágrafo da linha recebe
  `ParagraphStyle(lineHeight = altura do bloco)`. O mapeamento continua identidade.
- **Cursor na linha**: o texto fica visível, e a transformação **insere** dois ZWSP logo depois do
  fim da linha (implementado assim em vez de `"\n" + ZWSP`: as quebras `\n` na borda do parágrafo do bloco são
  desenhadas como ZWSP, como o `TITLE_BREAK`, porque no Android um parágrafo que começa ou termina em `\n` ganha uma
  linha vazia extra). Esse parágrafo inserido recebe `lineHeight = altura do bloco`, então a imagem fica
  embaixo do texto `![](…)` (AC ANX-01.7). O `OffsetMapping` desloca em +2 os offsets depois do ponto
  de inserção; os dois caracteres inseridos voltam para o fim da linha.

A altura em sp é `alturaPx / (density × fontScale)`. A altura do bloco de imagem é
`min(larguraDoCampo × h/w, 400dp)`. A altura do cartão é 56dp. A largura do campo vem do `onSizeChanged`.

---

## Code Reuse Analysis

### Existing Components to Leverage

| Component | Location | How to Use |
| --------- | -------- | ---------- |
| `hiddenSyntax` | `editor/MarkdownHighlighter.kt:82` | Esconde o texto do link fora do cursor |
| `TitleIndentTransformation` | `editor/TitleIndent.kt` | A transformação nova envolve essa (fica por fora) |
| `TitleIndicator` (overlay pelo layout) | `ui/editor/EditorTopBar.kt:108` | Mesmo padrão de posicionar pelo `getLineTop` |
| `PanelCard` / `PanelItem` | `ui/editor/BlockPanel.kt` | O cartão de anexar reutiliza o visual |
| `EditorPanel` + `panel` state | `ui/editor/EditorScreen.kt` | Valor novo `ATTACH` |
| `DocumentPicker` / `NoDocumentPicker` | `platform/DocumentPicker.kt` | Padrão de interface + fake para os testes |
| `uniqueFileName` | `domain/FileNames.kt:34` | Mesmo algoritmo para `nome 2.ext` |
| `NoteFileStore.writeBytes` (tmp + rename) | `data/NoteFileStore.kt` | Cópia atômica para `anexos/` |
| `update(..., action = true)` + `EditHistory` | `ui/editor/EditorScreen.kt` | Inserir e remover anexo como passos de Desfazer |
| FileProvider `${applicationId}.files` | `AndroidManifest.xml:26` | Novos paths para `anexos/` e para a câmera |

### Integration Points

| System | Integration Method |
| ------ | ------------------ |
| `AppContainer` | Novos campos `attachments: AttachmentStore`, `attachmentPicker`, `fileOpener`, injetados como o `documentPicker` |
| `NoteRepository` | `deleteForever` / `emptyTrash` chamam a limpeza de anexos órfãos dentro do mesmo lock |
| `BackupService` / `RestoreService` | Entradas `anexos/<nome>` no zip |
| `previewOf` | Remove os links de imagem; mostra os links de arquivo só pelo texto |
| `NotesScreen` (cartão da nota) | Miniatura de 48dp à direita |
| `TrashNoteScreen` | Texto dividido em segmentos; linhas de anexo viram `AttachmentBlock` |
| Settings | Remove `addTagsAt` / `AddTagsAt` / o grupo "Adicionar tags em" |

---

## Components

### domain/Attachments.kt (Kotlin puro)

- **Purpose**: Regras de anexos sem Android: nomes, sintaxe, parse e referências.
- **Interfaces**:
  - `const val ATTACHMENTS_DIR = "anexos"`
  - `isImageName(name: String): Boolean`: extensões da spec, sem diferenciar maiúsculas
  - `attachmentMarkdown(name: String): String`: `![](anexos/a%20b.jpg)` ou `[a b.pdf](anexos/a%20b.pdf)`
  - `attachmentLines(text: String): List<AttachmentLine>`: linhas (fora o título) que são só um link para um caminho relativo; `![[…]]` e `http(s)://` ficam de fora
  - `data class AttachmentLine(val start: Int, val end: Int, val path: String, val image: Boolean)`: `path` decodificado (`%20` → espaço), relativo à pasta das notas
  - `referencedAttachments(text: String): Set<String>`: nomes em `anexos/` citados (por qualquer link, não só em linha própria)
  - `firstImagePath(text: String): String?`: o primeiro link de imagem
  - `uniqueAttachmentName(name: String, taken: Set<String>): String`
  - `cameraPhotoName(now: Long, zone: ZoneId): String`: `Foto AAAA-MM-DD HH-mm-ss.jpg`
- **Reuses**: o padrão de `FileNames.kt`

### editor/AttachmentActions.kt

- **Purpose**: Edição de texto dos anexos.
- **Interfaces**:
  - `insertAttachmentLink(value: TextFieldValue, markdown: String): TextFieldValue`: linha própria, e o cursor vai para o início da linha seguinte
  - `removeAttachmentLine(value: TextFieldValue, line: AttachmentLine): TextFieldValue`: apaga a linha e a quebra de linha dela

### editor/AttachmentTransformation.kt

- **Purpose**: Reserva a altura das linhas de anexo (veja "Como a linha reserva o espaço").
- **Interfaces**: `class AttachmentTransformation(inner: VisualTransformation, blocks: Map<Int, Float /*altura sp*/>, cursor: TextRange?) : VisualTransformation`, em que `blocks` vai do início da linha para a altura. Implementa `equals`/`hashCode` como as outras.
- **Reuses**: `hiddenSyntax`

### data/AttachmentStore.kt

- **Purpose**: A pasta `anexos/`.
- **Interfaces**:
  - `copyIn(displayName: String, open: () -> InputStream): String`: cria a pasta, escolhe o nome único, copia para `.tmp` e renomeia; devolve `anexos/<nome>`; `IOException` em falha (o `.tmp` é apagado)
  - `file(path: String): File`
  - `names(): Set<String>`
  - `deleteUnreferenced(candidates: Set<String>, stillReferenced: Set<String>)`
- **Reuses**: o `move` do `NoteFileStore` (tmp + rename)

### platform/AttachmentPicker.kt

- **Purpose**: Galeria, documentos e câmera.
- **Interfaces**:
  - `suspend fun pick(source: AttachmentSource): PickResult`
  - `enum class AttachmentSource { IMAGE, CAMERA, FILE }`
  - `sealed interface PickResult { Cancelled; NoApp; data class Picked(val displayName: String?, val open: () -> InputStream, val cleanup: () -> Unit) }`. `displayName = null` para a câmera (o editor usa `cameraPhotoName`).
  - `ActivityAttachmentPicker(activity)`: `PickVisualMedia(ImageOnly)`, `OpenDocument(arrayOf("*/*"))` e `TakePicture` gravando em `cache/camera/`. O nome vem de `OpenableColumns.DISPLAY_NAME`. `ActivityNotFoundException` vira `NoApp`.
  - `NoAttachmentPicker` (sempre `Cancelled`) para os testes
- **Reuses**: o padrão `ActivityDocumentCreator` / `DocumentPicker`

### platform/FileOpener.kt

- **Purpose**: Abrir um anexo no app do sistema.
- **Interfaces**: `fun open(file: File): Boolean`, que devolve false quando nenhum app abre o tipo. Usa `ACTION_VIEW` com URI do FileProvider, o MIME pela extensão (`MimeTypeMap`) e `FLAG_GRANT_READ_URI_PERMISSION`. `NoFileOpener` grava as aberturas para os testes.

### ui/attachments/AttachmentInfo.kt

- **Purpose**: Saber o tipo e o tamanho de cada anexo e carregar os bitmaps.
- **Interfaces**:
  - `sealed interface AttachmentKind { data class Image(val width: Int, val height: Int); data object File; data object Missing }`
  - `interface AttachmentImages { suspend fun kind(file: File, image: Boolean): AttachmentKind; suspend fun bitmap(file: File, targetWidthPx: Int): ImageBitmap? }`. A implementação real usa `BitmapFactory` (`inJustDecodeBounds`) para o tamanho e `ImageDecoder` com tamanho alvo para o bitmap, com `LruCache` de 1/8 da memória. Imagem que não decodifica vira `File`.
  - `FakeAttachmentImages` para os testes (tamanho fixo, bitmap de cor sólida)
- O editor faz `produceState` das `kind` das linhas de anexo, chaveado pelos caminhos. Enquanto o tipo não é conhecido, a linha aparece como texto comum.

### ui/attachments/AttachmentBlock.kt

- **Purpose**: O desenho de um anexo: a imagem (largura cheia, `ContentScale.Fit`, até 400dp), o cartão (ícone de clipe + nome, 56dp) ou o cartão "Arquivo não encontrado".
- **Interfaces**: `@Composable AttachmentBlock(kind, name, bitmapLoader, onOpen: (() -> Unit)?, onRemove: (() -> Unit)?)`. O toque chama `onOpen`. O toque longo abre um `DropdownMenu` com "Abrir" e "Remover da nota", só quando `onRemove != null`.
- Test tags: `attachment_image:<nome>`, `attachment_card:<nome>` e `attachment_missing:<nome>` (L-009).

### ui/attachments/AttachmentOverlay.kt

- **Purpose**: No editor, posiciona um `AttachmentBlock` no retângulo reservado de cada linha de anexo, usando `layout.getLineTop(line)` da linha do bloco (o parágrafo inserido quando o cursor está na linha).

### ui/editor/AttachPanel.kt

- `AttachPanel(onChoose: (AttachmentSource) -> Unit)`: `PanelCard` com "Imagem", "Câmera" e "Arquivo".

### EditorToolbar (modify)

- `TOOLBAR_BUTTONS = listOf("Desfazer", "Refazer", "Anexar", "Formatação", "Estilos")`. Saem os parâmetros `onTag` e `onHideKeyboard` e entra `onAttach`. O ícone `ThoughtskyIcons.Paperclip` é novo.

### EditorScreen (modify)

- `EditorPanel.ATTACH`. A escolha chama o picker, depois `withContext(io) { attachments.copyIn(...) }`, depois `update(insertAttachmentLink(...), action = true)`. Uma falha mostra "Não foi possível anexar o arquivo", e `NoApp` mostra "Nenhum app de câmera".
- Todo uso de offsets do texto no `TextLayoutResult` (`taskLineAt`, `dividersToDraw`, a rolagem até o cursor, `isOnEmptyTitle`) passa pelo `OffsetMapping` da transformação atual (`originalToTransformed`).

---

## Data Models

```kotlin
data class AttachmentLine(val start: Int, val end: Int, val path: String, val image: Boolean)
sealed interface AttachmentKind { Image(width, height); File; Missing }
sealed interface PickResult { Cancelled; NoApp; Picked(displayName: String?, open, cleanup) }
```

Na pasta: `anexos/<nome>`. O `.thoughtsky.json` não muda.

---

## Error Handling Strategy

| Error Scenario | Handling | User Impact |
| -------------- | -------- | ----------- |
| Cópia falha (disco cheio, URI inválida) | `IOException`, `.tmp` apagado, texto sem mudança | "Não foi possível anexar o arquivo" |
| Seletor cancelado / câmera sem foto | `Cancelled`; o arquivo temporário da câmera é apagado | Nada muda |
| Sem app de câmera | `NoApp` | "Nenhum app de câmera" |
| Sem app para abrir o tipo | `FileOpener.open` = false | "Nenhum app para abrir este arquivo" |
| Arquivo citado não existe | `AttachmentKind.Missing` | Cartão "Arquivo não encontrado" |
| Imagem não decodifica | `AttachmentKind.File` | Cartão com o nome |
| Falha ao apagar órfão | Ignorada (o arquivo fica) | Nada; a nota já foi apagada |

---

## Risks & Concerns

| Concern | Location (file:line) | Impact | Mitigation |
| ------- | -------------------- | ------ | ---------- |
| O mapeamento deixa de ser identidade quando o cursor está numa linha de anexo; o código usa offsets do texto direto no layout | `ui/editor/EditorScreen.kt` (`taskLineAt`, `dividersToDraw`, `cursorView`) | A tarefa errada é marcada ou a divisória sai no lugar errado | Mapear sempre por `originalToTransformed`. Teste: marcar uma tarefa abaixo de uma imagem com o cursor na linha da imagem |
| `TitleIndentTransformation` supõe mapeamento identidade | `editor/TitleIndent.kt:38` | Recuo errado | A `AttachmentTransformation` fica por fora (é aplicada depois), e o título nunca é linha de anexo |
| Fotos grandes (12 MP) no editor | AttachmentImages | Falta de memória ou travadas | Decodificar com tamanho alvo = largura do campo, `LruCache` e carregar em `Dispatchers.IO` |
| Robolectric não decodifica imagens reais | testes | Testes frágeis | `AttachmentImages` injetável, com fake nos testes de UI; a decodificação real é conferida no aparelho (UAT) |
| O toque na imagem é do overlay, não do campo | AttachmentOverlay | Pôr o cursor na linha pelo toque fica impossível | Aceito: a remoção é pelo menu de toque longo; o markup aparece pelo teclado ou pelo Desfazer |
| `cache/camera/` acumula fotos não usadas | ActivityAttachmentPicker | Lixo no cache | `cleanup()` depois da cópia ou do cancelamento |

---

## Tech Decisions

| Decision | Choice | Rationale |
| -------- | ------ | --------- |
| Biblioteca de imagens | Nenhuma (BitmapFactory + ImageDecoder, minSdk 30) | Sem dependência nova; o uso é simples |
| Altura reservada | `ParagraphStyle.lineHeight` | Funciona dentro do `BasicTextField` sem conteúdo inline |
| Pasta e sintaxe | `anexos/` + markdown padrão relativo à pasta das notas | Vira o AD-007 (vale para toda funcionalidade futura que leia links) |
