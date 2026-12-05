# Puxar a nota esconde o teclado

Pedido do usuário (2026-12-05): ao arrastar a nota com o dedo descendo (voltando para o começo dela), o teclado se esconde, como no Bear/iOS. Substitui o plano de rolagem ao arrastar a seleção até a borda, que foi abandonado.

## Decisões

| Ponto | Decisão | Motivo |
| ----- | ------- | ------ |
| Qual gesto | Só arrastar o texto com o dedo descendo | Escolha do usuário |
| O que conta | Só o dedo: o toque que desce mais que a tolerância de toque antes do tempo do toque longo. A rolagem que segue o cursor ao digitar não esconde | A tela que rola sozinha não pode fechar o teclado enquanto se digita; o Compose marca essa rolagem como se fosse do dedo, por isso o gesto é lido no toque e não na rolagem |
| Toque longo e arrasto | Não esconde | É seleção de texto |
| Depois de esconder | O campo perde o foco, como ao fechar o teclado pelo Voltar (EDIT-02 AC 8) | Mesmo comportamento já existente |
| No topo da nota | Puxar para baixo também esconde, mesmo sem ter o que rolar | É o mesmo gesto |
| Alças da seleção | Arrastar uma alça não esconde o teclado | A alça não rola a nota (SELTXT-01) |

## Requisito ROLTEC-01

1. WHEN o usuário arrasta a nota com o dedo descendo enquanto o campo tem o foco THEN o editor SHALL esconder o teclado.
2. WHEN o usuário arrasta a nota com o dedo subindo THEN o editor SHALL manter o teclado.
3. WHEN a tela rola sozinha para mostrar o cursor THEN o editor SHALL manter o teclado.
4. WHEN o usuário segura o dedo (toque longo) e depois arrasta para baixo THEN o editor SHALL manter o teclado (é seleção).
