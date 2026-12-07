# Menu da Nota e Informações — Design

**Spec**: `.specs/features/menu-nota/spec.md`
**Status**: Approved (o usuário aprovou o spec e autorizou seguir, 2026-11-20)

---

## Architecture Overview

O arquivamento é mais uma marca em `NoteMeta`, guardada em `.thoughtsky.json` (AD-004) e propagada pelo repositório como fixar e bloquear. Um único lugar decide o que é "visível" (fora do arquivo), e a gaveta, a lista, as contagens e a busca passam a usar esse lugar. Texto puro, estatísticas, nomes de exportação e a paginação do PDF são funções puras. As partes do Android (compartilhar, área de transferência, "Salvar como" e o desenho do PDF) ficam atrás de interfaces finas no `AppContainer`, para os testes usarem versões falsas.

```mermaid
graph TD
    ED[EditorScreen: ⋮ e (i)] --> MENU[EditorMenu]
    ED --> INFO[NoteInfoSheet]
    MENU --> NVM[NotesViewModel / repositório: fixar, arquivar, bloquear, lixeira]
    MENU --> SH[NoteSharer: Intent ACTION_SEND + Clipboard]
    MENU --> EX[NoteExporter: DocumentCreator + escritores md/txt/pdf]
    EX --> PT[plainTextOf]
    EX --> PG[paginate: linhas por página A4]
    INFO --> ST[noteStats + datas]
    R[NoteRepository] --> M[(.thoughtsky.json: pinned, locked, archived)]
    L[Lista/Gaveta/Busca] --> V[isVisible: fora do arquivo]
```

---

## Code Reuse Analysis

| Component | Location | How to Use |
| --------- | -------- | ---------- |
| `NoteMeta` (withPinned, renamed, removed, `.lixeira/` keys) | `domain/NoteMeta.kt` | Acrescentar `archived` com as mesmas operações |
| `NoteRepository.setPinned` e propagação | `data/NoteRepository.kt` | `setArchived` no mesmo padrão |
| `ListSelection`, `buildTagTree`, filtros da lista | `domain/TagTree.kt`, `ui/notes/NotesViewModel.kt` | Caso `Archived`; excluir arquivadas das outras seleções e das contagens |
| `search` | `domain/Search.kt` | Excluir arquivadas |
| `plainBodyOf`, `previewOf`, `titleOf`, `tagsOf`, `baseFileName` | `domain/` | Texto puro, estatísticas, nome de exportação |
| `NoteActionsMenu`, snackbar de "Desfazer" da lixeira | `ui/notes/` | Item Arquivar e o padrão de desfazer |
| `openWithUnlock` / `authenticateToUnlock` | `ui/OpenWithUnlock.kt` | Desbloquear pelo ⋮ |
| `EditorTopBar` (onInfo, onMore) | `ui/editor/EditorTopBar.kt` | Ligar o menu e o painel |

---

## Components

### Arquivamento (domain/data)

- `NoteMeta(pinned, locked, archived: Set<String> = emptySet())` com `withArchived`/`isArchived`. As funções `renamed` e `removed` levam as 3 marcas. O formato do JSON ganha `"archived":[…]`; um arquivo antigo, sem essa chave, fica com o conjunto vazio.
- `NoteRepository.setArchived(name, on)`.
- `domain/Filters.kt`: `isVisible(note, meta)` vale quando a nota não está arquivada. `ListSelection.Archived` lista só as arquivadas. As outras seleções, `buildTagTree` (as contagens) e `search` recebem só as notas visíveis.

### Texto puro e estatísticas (domain)

- `domain/PlainText.kt`: `plainTextOf(text)` monta o título e o corpo sem markdown, com as tarefas como `☐ `/`☑ `. Serve para "Texto puro", .txt e PDF.
- `domain/NoteStats.kt`: `noteStats(text) = NoteStats(words, characters, paragraphs, readingMinutes)`, conforme as premissas do spec, calculado sobre `plainTextOf`.
- `domain/DateFormat.kt`: `infoDate(millis, zone)`, no formato `dd/MM/yyyy HH:mm`.

### Exportação (domain + platform)

- `domain/Export.kt`:
  - `enum ExportFormat(ext, mime) { MARKDOWN(".md","text/markdown"), TEXT(".txt","text/plain"), PDF(".pdf","application/pdf") }`.
  - `exportFileName(title, format)` usa `baseFileName`.
  - `paginate(lines, linesPerPage)` faz a quebra de página. A quebra das linhas longas é feita pela medição do Android, no desenhista do PDF.
- `platform/NoteExporter.kt`:
  - `interface DocumentCreator { suspend fun create(suggestedName: String, mime: String): OutputStream? }`: a implementação real usa `ActivityResultContracts.CreateDocument` + `contentResolver.openOutputStream`, e null significa que a pessoa cancelou.
  - `PdfWriter` usa `android.graphics.pdf.PdfDocument`, A4 (595×842 pt), margem de 56 pt, título em negrito de 18 pt e corpo de 12 pt com `StaticLayout`, abrindo página nova quando a anterior enche.
  - `NoteExporter(creator, pdfWriter)`.
- **Testes**: um `DocumentCreator` falso grava em `TemporaryFolder`, e o PDF é conferido pelos bytes `%PDF` e pela quantidade de páginas (`PdfRenderer`, se o Robolectric suportar; senão, o teste fica na paginação pura e o PDF entra na lista de conferência no aparelho).

### Compartilhar e copiar (platform)

- `platform/NoteSharer.kt`: `share(context, title, text)`, com `Intent.ACTION_SEND`, `EXTRA_SUBJECT`, `EXTRA_TEXT` e `createChooser`; e `copy(context, label, text)` com o `ClipboardManager`.
- **Testes**: o Robolectric captura o intent iniciado e o conteúdo da área de transferência.

### Telas

- **`ui/editor/EditorMenu.kt`**: `DropdownMenu` ancorado no ⋮. Os submenus de "Copiar como" e "Exportar" trocam o conteúdo do menu por uma segunda lista com "‹ Voltar". Os rótulos e a ordem são os do spec. Separadores com `HorizontalDivider`, e "Mover para lixeira" na cor `danger`.
- **`ui/editor/NoteInfoSheet.kt`**: `ModalBottomSheet` com linhas rótulo/valor e as etiquetas das tags; recalcula a cada mudança do texto.
- **`EditorScreen`**:
  - **Ligação**: liga `onMore`/`onInfo`, com o nome atual do arquivo vindo do `EditorViewModel`.
  - **Lixeira e arquivar**: "Mover para lixeira" e "Arquivar" chamam `saveNow()`, executam a ação e voltam para a lista, que mostra o snackbar ("Nota movida para a lixeira" ou "Nota arquivada", com "Desfazer"). O sinal para a lista vai pelo `SavedStateHandle` do destino anterior.
- **`TagDrawer`**: item "Arquivo" (ícone de caixa) acima de "Lixeira".
- **`NoteActionsMenu`**: item "Arquivar"/"Desarquivar".
- **Lista**: título "Arquivo" quando essa seleção está ativa.

---

## Error Handling Strategy

| Error Scenario | Handling | User Impact |
| -------------- | -------- | ----------- |
| "Salvar como" cancelado | `create` devolve null | Nada acontece |
| Falha ao escrever a exportação | `IOException` capturada | Snackbar "Não foi possível exportar." |
| Falha ao gravar a marca de arquivada | O mesmo tratamento de fixar | "Não foi possível salvar. Tentaremos de novo." |
| Nota nova ainda sem arquivo | O painel mostra "—"; compartilhar, copiar e exportar usam o texto do editor | Nenhum |

---

## Risks & Concerns

| Concern | Location | Impact | Mitigation |
| ------- | -------- | ------ | ---------- |
| Esquecer de excluir as arquivadas em algum lugar | gaveta, lista, contagens, busca, sugestões de tag | Nota arquivada aparece | Um único `isVisible` + um teste por lugar (L-001, L-008); o verificador faz mutantes |
| PdfDocument no Robolectric | `platform/NoteExporter.kt` | Teste do PDF limitado | Paginação pura testada; o PDF real entra na conferência no aparelho |
| `CreateDocument` exige uma activity registrada | `MainActivity` | Teste difícil | A interface `DocumentCreator` é injetada no `AppContainer`; fake nos testes |
| Data de criação indisponível em alguns armazenamentos | `NoteFileStore.createdAt` | Data errada | Usa a de modificação quando não há data de criação (premissa do spec) |

---

## Tech Decisions

| Decision | Choice | Rationale |
| -------- | ------ | --------- |
| Submenus | Trocar o conteúdo do mesmo `DropdownMenu` | Material 3 não tem submenu aninhado nativo; evita menus sobrepostos |
| PDF | `PdfDocument` do Android | Sem dependências novas |
| Exportação | "Salvar como" do Android (SAF) | Escolher onde salvar sem permissão extra |
