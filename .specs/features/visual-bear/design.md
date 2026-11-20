# Revisão Visual — Design

**Spec**: `.specs/features/visual-bear/spec.md`
**Status**: Approved (usuário: "vai fundo", 2026-11-20)

---

## Architecture Overview

As preferências novas (ordem das notas, ordem das etiquetas, a lista completa de "Criar novas notas com", manter etiquetas na exportação e adicionar tags em) entram no `Settings` já existente, que é guardado no DataStore e chega às telas pelo `LocalSettings`. As regras são funções puras: ordenar notas e tags, montar o texto inicial de uma nota nova, tirar as tags do texto exportado e escolher onde o botão # insere. A Lixeira deixa de ter rota própria e vira `ListSelection.Trash` na tela da lista. O menu ⋮ da gaveta chama uma interface `DataActions`: a funcionalidade `dados` fornece a implementação real, e até lá o padrão mostra "Disponível em breve".

## Code Reuse

| Component | Location | How |
| --------- | -------- | --- |
| `Settings`/`settingsFrom` | `domain/Settings.kt` | Novos campos com padrão e leitura compatível (TEXT→EMPTY, HEADING1→H1) |
| `sortForList`, `buildTagTree` | `domain/Filters.kt`, `domain/TagTree.kt` | Recebem a ordem escolhida |
| `NoteFileStore.createdAt` | `data/NoteFileStore.kt` | `Note.createdAt` preenchido na leitura (com fallback) |
| `NotesScreen`, `TagDrawer`, `NoteActionsMenu`, `TrashScreen`/`TrashNoteScreen` | `ui/notes`, `ui/trash` | Topo ⋮, seleção preenchida, ⇕, título ⌄, Lixeira como seleção, menu completo |
| `EditorMenu` (Compartilhar/Copiar/Exportar), `NoteSharer`, `NoteExporter`, `authenticateToUnlock` | `ui/editor`, `platform`, `ui` | Reusados no toque longo; nota bloqueada autentica antes |
| `MarkdownHighlighter`, `BlockActions` | `editor/` | Título nível 4 |

## Components (novos ou alterados)

- **`domain/Settings.kt`**:
  - `enum NoteSort { MODIFIED, CREATED, TITLE }` (padrão MODIFIED);
  - `enum TagOrder { TITLE, COUNT, RECENT }` (padrão TITLE);
  - `enum NewNoteStart { H1, H2, H3, H4, DATE, DATE_ISO, DATE_TIME, DATE_TIME_ISO, EMPTY }` (padrão EMPTY; valores antigos "TEXT"→EMPTY e "HEADING1"→H1);
  - `keepTagsOnExport: Boolean = true`;
  - `enum AddTagsAt { CURSOR, START, END }` (padrão CURSOR).
- **`domain/Note.kt`**: novo campo `createdAt: Long`; o `NoteFileStore` o preenche com `createdAt()` ou, sem essa informação, com `modifiedAt`.
- **`domain/Sorting.kt`**: `sortNotes(notes, meta, sort)`, com as fixadas primeiro; TITLE compara com `fold` e desempata pela data de modificação mais recente. `orderTags(nodes, order)` ordena cada nível recursivamente.
- **`domain/NewNote.kt`**: `newNoteText(start, now, zone): TextFieldValue`, com os formatos do spec (`dd/MM/yyyy`, `yyyy-MM-dd`, `dd/MM/yyyy HH:mm`, `yyyy-MM-dd HH:mm`); nas datas, o cursor fica na segunda linha. `isUntouchedNewNote(text, start)` decide se a nota nova pode ser descartada.
- **`domain/ExportText.kt`**: `stripTags(text)` remove as tags (usando `tagRanges`) e as linhas que ficam vazias por isso. O `NoteExporter` e o "Copiar como" chamam essa função quando `keepTagsOnExport` está desligada.
- **`editor/FormatActions.kt`**: `insertTagAt(value, mode)` para CURSOR (como hoje), START (linha nova depois do título) e END (nova última linha).
- **`editor/MarkdownHighlighter.kt`**: estilo para `#### `.
- **UI**:
  - **`TagDrawer`**:
    - topo com o ⋮ e o seu `DropdownMenu`, incluindo o submenu "Ordem da lista de etiquetas";
    - ⇕ na linha "Notas";
    - seleção com `selected`/`onSelected`.
  - **`NotesScreen`**: título com ⌄ e o menu "Ordenar por" (mais "Esvaziar lixeira" quando a seleção é Trash); FAB `CircleShape` de 56 dp; a seleção Trash usa as notas da lixeira e abre `TrashNoteScreen`; o texto do vazio passa a ser "Oba! A lixeira está vazia!".
  - **`NoteActionsMenu`**: os 7 itens na ordem do editor.
  - **`GeneralSettingsScreen`**: as 3 opções novas.
  - **`EditorScreen`**: usa `newNoteText` e `insertTagAt`.
- **`platform/DataActions.kt`**: `interface DataActions { fun backup(); fun restore(); fun import() }`, guardada no `AppContainer`. A implementação padrão mostra o snackbar "Disponível em breve", e a funcionalidade `dados` a troca pela real.
- **Rota `trash`**: removida; abrir a Lixeira passa a ser `select(ListSelection.Trash)`.

## Risks

| Risk | Mitigation |
| ---- | ---------- |
| Ler a data de criação de cada nota a cada refresh | Um `stat` por arquivo, barato; mede-se no T2 |
| Ao tirar a rota da Lixeira, perder os testes e a proteção de nota bloqueada da lixeira (L-008, L-011) | Os testes de LockedTrash e da lixeira são adaptados à nova tela, com a mesma rigidez; `TrashNoteScreen` e o `LockedNoteGate` continuam iguais |
| Leitura de valores antigos de `NewNoteStart` | Testes de compatibilidade em `settingsFrom` |
