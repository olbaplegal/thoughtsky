# Tabelas Design

**Spec**: `.specs/features/tabelas/spec.md`

## Abordagem

Reaproveita o mecanismo dos anexos: um bloco reserva a altura da grade no texto (parágrafo com `lineHeight` da grade, texto escondido com `hiddenSyntax`, mapeamento identidade) e um overlay desenha por cima.

- `domain/Tables.kt`: `MarkdownTable(start, end, header, aligns, rows)` e `markdownTables(text)`; `TableAlign`; `tableCellText(raw)` tira os símbolos.
- `editor/AttachmentTransformation.kt`: `AttachmentLayout.of` ganha `ends` (início do bloco → fim), para blocos de várias linhas; os `\n` internos de um bloco fechado são desenhados como ZWSP (um parágrafo só, uma linha só). Anexos continuam com uma linha.
- `ui/editor/TableBlock.kt`: `measureTable(table, measurer, styles, maxWidth, …)` → `TableGeometry` (larguras das colunas, alturas das linhas, `TextLayoutResult` de cada célula, largura e altura totais); `TableOverlay` desenha num `Canvas` cada tabela fechada no topo da linha do seu bloco, sem consumir toques (o toque cai no campo, no texto escondido da tabela, e o cursor entra nela).
- `EditorScreen`: as tabelas fechadas (cursor fora, mesmo critério de `attachmentCursor`) entram em `blockHeights` e `blockEnds`; os links dentro delas não abrem e não ganham tracejado.

## Semântica para testes

`TableOverlay` tem test tag `TABLE_BLOCK_TAG` por tabela e a propriedade `TableCells` (cabeçalho + linhas, já limpos).
