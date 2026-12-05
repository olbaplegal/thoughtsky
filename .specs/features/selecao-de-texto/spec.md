# Seleção de texto no editor

Bug relatado pelo usuário (2026-12-05): ao arrastar para cima a alça de cima da seleção, o texto se move para baixo em vez de acompanhar o dedo; ao arrastar para baixo a alça de baixo, ela anda umas 2 linhas e solta.

## Causa

O editor rola a tela para acompanhar o cursor ao digitar (commit e89bdbc): a cada mudança de texto, de seleção ou do teclado, ele traz para a vista o fim da seleção e mais uma linha. Arrastar uma alça muda a seleção a cada movimento, então a tela rolava durante o arrasto: com a alça de cima, para o fim da seleção (lá embaixo); com a de baixo, uma linha à frente do dedo, até a alça perder o toque.

## Requisito SELTXT-01

1. WHILE um trecho está selecionado (início ≠ fim), WHEN a seleção muda THEN o editor SHALL trazer para a vista só a linha da ponta que se moveu (a alça arrastada): nada rola enquanto ela está na tela, e a tela acompanha a alça quando ela passa da borda (ajuste de 2026-12-05: o usuário quer que a tela siga a alça ao arrastar).
2. WHILE nada está selecionado (só o cursor), o editor SHALL continuar trazendo a linha do cursor (e mais uma) para cima do teclado a cada mudança de texto, de cursor ou do teclado.
