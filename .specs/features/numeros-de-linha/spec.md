# Números das linhas no editor

Pedido do usuário (2026-12-04): uma opção para mostrar o número das linhas, como no Obsidian, com números menores no celular.

## Decisões

| Ponto | Decisão | Motivo |
| ----- | ------- | ------ |
| Onde liga | Configurações → Geral → Editor: chave "Mostrar números das linhas", desligada por padrão | Junto das outras opções do editor; quem não pediu não vê mudança |
| O que conta | As linhas do corpo (separadas por `\n`), inclusive as vazias; o título não conta e a primeira linha do corpo é a 1; uma linha longa que quebra na tela tem um número só | Como no Obsidian (a referência); ajuste de 2026-12-05: o título fica sem número |
| Onde fica | Coluna à esquerda do texto, números alinhados à direita, na linha de base da primeira linha desenhada de cada linha | Igual à referência; não cobre o texto |
| Tamanho | 0,7 × o tamanho do texto, fonte monoespaçada, cor de sintaxe (apagada) | "Os números seriam menores"; não disputa com o texto |
| Largura | A do maior número + 8 dp; cresce com o número de dígitos | Sem espaço sobrando em notas curtas |

## Requisito LIN-01

1. The tela Geral SHALL mostrar, no grupo Editor, a chave "Mostrar números das linhas", desligada por padrão, e gravar o valor escolhido.
2. WHILE a chave está desligada o editor SHALL não mostrar números.
3. WHILE a chave está ligada o editor SHALL mostrar à esquerda do texto, sem cobri-lo, uma coluna com os números das linhas em 0,7 × o tamanho do texto, na cor de sintaxe.
4. WHILE a chave está ligada o editor SHALL mostrar um número por linha do corpo (a primeira linha depois do título é a 1; 2, 3…, inclusive linhas vazias), na linha de base da primeira linha desenhada dela; o título SHALL ficar sem número; uma linha que quebra na tela SHALL ter um número só.
5. WHEN o texto muda THEN os números SHALL acompanhar as linhas novas e as removidas.
6. WHILE uma tabela é desenhada como grade (TAB-02) o editor SHALL mostrar, como o Obsidian, um número só para ela: o da sua primeira linha, na linha de base do cabeçalho; as outras linhas da tabela SHALL ficar sem número, e a contagem continua depois dela com o número de cada linha (decisão de 2026-12-10: antes todos os números da tabela caíam no mesmo lugar, um sobre o outro).

**Independent Test**: ligar a chave, abrir uma nota com uma linha longa e linhas vazias; o título fica sem número, cada linha do corpo tem o seu (a primeira é 1), a longa só um.
