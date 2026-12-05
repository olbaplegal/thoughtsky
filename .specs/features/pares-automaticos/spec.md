# Pares automáticos — Specification

Pedido do usuário (2026-12-05, task 3 do levantamento das configurações do Obsidian).

## Decisões

| Ponto | Decisão |
| ----- | ------- |
| Pares | `(` `)`, `[` `]`, `{` `}`, `"` `"`, `` ` `` `` ` ``; sem `'` (quebraria apóstrofos) e sem pares de markdown (`**`, `__`, `~~`, `==`) |
| Padrão | Ligada, como no Obsidian |
| Links | `[[` vira `[[]]`; as sugestões de link (LINK-02) continuam com um `]]` logo depois do cursor, e escolher uma não duplica o `]]`. Consequência: o cursor logo antes do `]]` de um link existente também mostra sugestões (antes não mostrava) |

## User Stories

### P1: Pares automáticos (PAR-01)

1. WHEN uma abertura é digitada com o cursor antes de espaço, fim de linha, fim do texto ou um fechamento THEN o editor SHALL pôr o fechamento logo depois, com o cursor no meio.
2. Antes de outro caractere, a abertura SHALL NOT fechar; `"` e `` ` `` também não fecham depois de letra, número ou da mesma aspa (```` ``` ```` de bloco de código fica com 3).
3. WHEN um fechamento é digitado logo antes do mesmo caractere THEN o cursor SHALL só passar por cima dele.
4. WHEN uma abertura é digitada com um trecho selecionado THEN o trecho SHALL ficar entre o par, ainda selecionado.
5. WHEN Apagar é tocado entre um par vazio THEN os dois SHALL ser apagados.
6. The Geral › Editor SHALL ter "Pares automáticos" (liga/desliga); desligada, o editor não faz nada disso. A busca nas configurações acha a opção.

## Testes (sem redundância)

- `AutoPairTest` (JVM): AC 1 a 5.
- `LinksTest`: sugestões com o `]]` fechado logo depois do cursor.
- `SettingsTest`: padrão ligado; `EditorSettingsTest`: a fiação no editor segue a opção (AC 6).
