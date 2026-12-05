# Título destacado no editor

Pedido do usuário (2026-12-04): o título (a primeira linha, que também dá nome ao arquivo) tem que ficar um pouco maior que o corpo e separado dele por um espaço, para dar para diferenciar os dois.

## Decisões

| Ponto | Decisão | Motivo |
| ----- | ------- | ------ |
| Qual linha | A primeira linha do texto, a mesma que já recua para o ícone do título (EDTOP-01 AC 6) | É o parágrafo que o editor já trata como título |
| Tamanho | 1,25 × o tamanho do texto (Configurações → Tipografia), no mesmo peso e na mesma cor do corpo | "Um pouco maior"; acompanha o tamanho escolhido. Ajuste de 2026-12-05: sem negrito, que deixava o título com aparência mais escura que o corpo |
| Título com `#` | Os tamanhos de `#`, `##`… continuam valendo sobre o do título | Quem escreve `# Título` já escolheu o tamanho |
| Altura de linha | 1,0 × o tamanho do título, seja qual for a altura de linha do corpo (que vai de 1,2 a 2,0) | Ajuste de 2026-12-05: o título longo ficava com as linhas muito espaçadas; o usuário comparou 1,3 e 1,15 no celular e escolheu 1,0 |
| Espaço | Meia linha do corpo (0,5 × tamanho × altura da linha) abaixo do título | Separação visível sem parecer linha vazia |
| Título longo | Quando o título quebra em várias linhas, cada uma ganha o mesmo espaço abaixo | Limite do `ParagraphStyle` do Compose (a altura da linha vale para o parágrafo todo) |
| Nota vazia | Desenhada com o tamanho e a altura de linha do título | O ícone do título não muda de lugar ao digitar a primeira letra (ajuste de 2026-12-05) |
| Tocar no título | Em qualquer ponto da linha do título, também depois do texto, o cursor vai para o título (fim dele) | Ajuste de 2026-12-05: antes, tocar depois do texto levava ao começo do corpo |
| Tocar abaixo do texto | O campo ocupa a tela toda; tocar abaixo do texto põe o cursor no fim do corpo; numa nota só com título (ou vazia), cria a primeira linha do corpo | Ajuste de 2026-12-05: escrever no corpo sem dar Enter no título |
| Arquivo | O `.md` não muda | Só aparência |

## Requisito TIT-01

1. WHEN uma nota é aberta no editor THEN a primeira linha SHALL aparecer com 1,25 × o tamanho do texto, no mesmo peso e na mesma cor do corpo.
2. WHEN a primeira linha começa com `# `, `## `, `### ` ou `#### ` THEN o tamanho do nível de título SHALL valer no lugar do 1,25 ×.
3. WHEN a nota tem texto abaixo do título THEN o corpo SHALL começar meia linha abaixo do fim do título.
4. The editor SHALL manter o ícone do título fixo no lugar de sempre (no meio da primeira linha do título, sem contar o espaço), com o meio do ícone no meio das letras minúsculas do título (metade da altura do "x" da fonte, medida pelo Android; o desenho do ícone fica 1 dp acima disso, a pedido do usuário), na nota vazia e depois da primeira letra: a nota sobe (ou desce) o necessário para isso (ajuste de 2026-12-05, com imagem de referência do usuário). A área de toque do ícone continua sendo a linha sem o espaço.
5. The app SHALL gravar o `.md` sem nenhuma mudança por causa do destaque.
6. The editor SHALL desenhar as linhas do título com 1,0 × o tamanho dele (ajuste de 2026-12-05).

**Independent Test**: abrir uma nota com título e corpo; o título fica maior e com um respiro até o corpo.

## Requisito TIT-02: tocar no título

1. WHEN o usuário toca na linha do título depois do texto dele THEN o cursor SHALL ir para o fim do título, não para o corpo.

## Requisito TIT-03: tocar abaixo do texto

1. The editor SHALL ocupar ao menos a altura da tela, e tocar abaixo do texto SHALL pôr o cursor no fim do corpo.
2. WHEN a nota não tem quebra de linha (só o título, ou vazia) e o usuário toca abaixo do texto THEN o editor SHALL acrescentar uma quebra de linha e pôr o cursor na primeira linha do corpo.

## Requisito TIT-04: cursor do tamanho da fonte

Ajuste de 2026-12-05: o cursor padrão do campo tem a altura da linha inteira, e a linha do título (e a linha vazia logo abaixo dele) inclui o espaço até o corpo, o que deixava o cursor enorme.

1. WHILE o editor tem o foco e nada está selecionado o cursor SHALL ter a altura da fonte no ponto onde está (a do título, a do corpo ou a de um nível de título `#`), apoiado na linha de base, e não a altura da linha.
2. The cursor SHALL piscar (500 ms aceso, 500 ms apagado) e voltar aceso a cada mudança de texto ou de posição.
