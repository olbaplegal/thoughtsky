# Recolher seções — Specification

Pedido do usuário (2026-12-05, task 7 do levantamento das configurações do Obsidian).

## Decisões

| Ponto | Decisão |
| ----- | ------- |
| Setinha | À esquerda do título, na margem do editor, sempre visível: ▾ aberta, ▸ recolhida. A margem esquerda virou a coluna das setinhas (mesma largura, o texto não se move) |
| Guardar | Por nota, no aparelho (`thoughtsky_folds.json`, fora da pasta das notas), pela linha do título; o `.md` não muda |
| Padrão | "Recolher seções" ligada, em Geral › Editor |

## User Stories

### P1: Recolher seções (DOBRA-01)

1. Cada título `#`…`######` do corpo (não o título da nota, não dentro de código) com algo embaixo SHALL ter uma setinha; a seção vai até o próximo título do mesmo nível ou maior, ou até o fim.
2. WHEN a setinha é tocada THEN o conteúdo da seção SHALL sumir, com "…" no fim da linha do título e sem números de linha para ele; tocar de novo mostra. Uma seção dentro de outra recolhida já some com ela. Anexos e tabelas da seção somem também.
3. As seções recolhidas SHALL ficar guardadas por nota: reabrir a nota as mantém. Mudar o texto da linha do título esquece aquela seção.
4. WHEN o cursor cai no trecho escondido (tocar no "…", busca, setas) THEN a seção SHALL abrir. Recolher com o cursor dentro leva o cursor para o fim da linha do título.
5. The Geral › Editor SHALL ter "Recolher seções" (liga/desliga); desligada, não há setinhas e nada fica escondido. A busca nas configurações acha a opção.

## Testes (sem redundância)

- `FoldsTest` (JVM): AC 1, 2 e 4 (as regras).
- `FoldHeadingsTest` (tela, a fiação): a setinha esconde, guarda e reabre; o cursor abre; desligada não mostra.
- `SettingsTest`: padrão ligado.
