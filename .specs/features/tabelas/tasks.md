# Tabelas Tasks

**Design**: `.specs/features/tabelas/design.md`
**Status**: Done

| Gate | Comando |
| ---- | ------- |
| Quick | `./gradlew :app:testDebugUnitTest --tests '<classes da tarefa>'` |
| Build | `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` |

### T1: Reconhecer tabelas ✅ Complete
**What**: `markdownTables`, `TableAlign`, `tableCellText`. **Where**: `domain/Tables.kt`. **Tests**: `TablesTest` (TAB-01 AC 1–5).

### T2: Blocos de várias linhas ✅ Complete
**What**: `AttachmentLayout.of(…, ends)` e `AttachmentTransformation(…, ends)`. **Where**: `editor/AttachmentTransformation.kt`. **Tests**: `AttachmentTransformationTest` (bloco de 3 linhas: um parágrafo, `\n` internos como ZWSP, mesmo comprimento).

### T3: Grade no editor ✅ Complete
**What**: `measureTable`, `TableOverlay`, ligação no `EditorScreen` (alturas, fins, links escondidos). **Where**: `ui/editor/TableBlock.kt`, `ui/editor/EditorScreen.kt`. **Tests**: `TableBlockTest` (larguras) e `TablesInEditorTest` (TAB-02 AC 1–7).

### T4: Build gate ✅ Complete
