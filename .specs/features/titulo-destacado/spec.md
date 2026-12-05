# Título destacado no editor

Pedido do usuário (2026-12-04): o título (a primeira linha, que também dá nome ao arquivo) tem que ficar um pouco maior que o corpo e separado dele por um espaço, para dar para diferenciar os dois.

## Decisões

| Ponto | Decisão | Motivo |
| ----- | ------- | ------ |
| Qual linha | A primeira linha do texto, a mesma que já recua para o ícone do título (EDTOP-01 AC 6) | É o parágrafo que o editor já trata como título |
| Tamanho | 1,25 × o tamanho do texto (Configurações → Tipografia), em negrito | "Um pouco maior"; acompanha o tamanho escolhido |
| Título com `#` | Os tamanhos de `#`, `##`… continuam valendo sobre o do título | Quem escreve `# Título` já escolheu o tamanho |
| Espaço | Meia linha do corpo (0,5 × tamanho × altura da linha) abaixo do título | Separação visível sem parecer linha vazia |
| Título longo | Quando o título quebra em várias linhas, cada uma ganha o mesmo espaço abaixo | Limite do `ParagraphStyle` do Compose (a altura da linha vale para o parágrafo todo) |
| Arquivo | O `.md` não muda | Só aparência |

## Requisito TIT-01

1. WHEN uma nota é aberta no editor THEN a primeira linha SHALL aparecer em negrito com 1,25 × o tamanho do texto.
2. WHEN a primeira linha começa com `# `, `## `, `### ` ou `#### ` THEN o tamanho do nível de título SHALL valer no lugar do 1,25 ×.
3. WHEN a nota tem texto abaixo do título THEN o corpo SHALL começar meia linha abaixo do fim do título.
4. The editor SHALL manter o ícone do título centrado na primeira linha do título (sem contar o espaço).
5. The app SHALL gravar o `.md` sem nenhuma mudança por causa do destaque.

**Independent Test**: abrir uma nota com título e corpo; o título fica maior, em negrito, e com um respiro até o corpo.
