# Tabelas

Pedido do usuário (2026-12-04): "as tabelas atualmente ficam todas quebradas, quando copio e colo". Não estava no plano. O usuário escolheu a **grade desenhada**: longe do cursor, a tabela markdown vira uma grade com bordas, cabeçalho em negrito e células alinhadas; com o cursor nela, aparece o markdown cru para editar (como os anexos e o `---`). O `.md` não muda.

## Decisões

| Ponto | Decisão | Motivo |
| ----- | ------- | ------ |
| Sintaxe | Tabela do GFM: linha de cabeçalho com `\|`, linha separadora (`---`, `:--`, `--:`, `:-:` por coluna, com o mesmo número de colunas do cabeçalho) e as linhas seguintes que têm `\|`, até uma linha vazia ou sem `\|`. Os `\|` das pontas são opcionais; `\\\|` é um `\|` dentro da célula | É o que Obsidian, GitHub e quem copia de chats/sites usam |
| Onde não vale | Dentro de bloco de código (```` ``` ````) e na primeira linha da nota (o título) | Código é texto literal; o título tem o seu desenho |
| Quando vira grade | Quando o cursor não toca a tabela (do começo do cabeçalho ao fim da última linha, inclusive), ou com o editor sem foco | Mesmo critério dos anexos |
| Células | Texto sem os símbolos de markdown (`**`, `_`, `~~`, `==`, `` ` ``, `<u>`); link `[[a\|b]]` mostra `b`. Linha com menos células ganha células vazias; com mais, as sobras são ignoradas | Regra do GFM |
| Alinhamento | `:--` esquerda, `--:` direita, `:-:` centro; sem `:` esquerda | Regra do GFM |
| Largura | Cada coluna com a largura do texto mais longo; se a tabela não cabe, as colunas estreitas ficam como estão e as largas dividem o resto, com o texto quebrando dentro da célula (mínimo 40 dp por coluna) | Tabela inteira à vista no celular, sem rolagem lateral |
| Aparência | Texto em 0,9 × o tamanho do editor, mesma fonte; cabeçalho em negrito com fundo leve; bordas finas na cor de sintaxe | Discreta, no tema escolhido |
| Tocar na grade | Põe o cursor na tabela e ela vira markdown cru | Editar sem botão novo |
| Fora do editor | A prévia da lista, a busca e a lixeira não mudam | Fora do pedido |

## Requisitos

### TAB-01: Reconhecer a tabela

1. WHEN o texto tem uma linha com `|`, seguida da linha separadora com o mesmo número de colunas THEN o app SHALL tratar essas linhas e as seguintes com `|` (até uma linha vazia ou sem `|`) como uma tabela.
2. The app SHALL ler o alinhamento de cada coluna da linha separadora.
3. The app SHALL completar com células vazias as linhas com menos células e ignorar as células a mais.
4. The app SHALL não reconhecer tabela dentro de bloco de código nem começando na primeira linha da nota.
5. The app SHALL tratar `\|` como `|` dentro da célula e mostrar a célula sem os símbolos de markdown.

### TAB-02: Grade no editor

1. WHILE o cursor não toca uma tabela (ou o editor está sem foco) o editor SHALL desenhar no lugar dela uma grade com bordas, o cabeçalho em negrito com fundo, e cada célula com o alinhamento da coluna.
2. WHILE a grade está desenhada o markdown da tabela SHALL ficar invisível e o texto abaixo SHALL começar logo depois da grade.
3. WHEN a tabela é mais larga que o editor THEN as colunas SHALL dividir a largura e o texto SHALL quebrar dentro das células.
4. WHEN o usuário toca na grade THEN o cursor SHALL ir para a tabela e o editor SHALL mostrar o markdown cru dela.
5. WHEN o cursor sai da tabela THEN o editor SHALL voltar a mostrar a grade.
6. The app SHALL gravar o `.md` sem mudança por causa da grade.
7. WHILE a grade está desenhada, tocar nela SHALL não abrir um link `[[…]]` escondido na tabela.

**Independent Test**: colar uma tabela de 3 colunas no fim de uma nota, sair dela; ela aparece como grade alinhada; tocar nela mostra o markdown.
