# Bloquear o app — Specification

Pedido do usuário (2026-12-07, item 33 do backlog): bloquear o app inteiro com biometria, como opção em Privacidade, desligada por padrão.

## Decisões (aprovadas pelo usuário em 2026-12-07)

| Ponto | Decisão |
| ----- | ------- |
| Quando pede de novo | Ao abrir o app do zero e ao voltar do segundo plano depois do tempo de "Bloquear notas depois de" (contado de quando saiu) |
| Notas bloqueadas | Desbloquear o app desbloqueia todas, que voltam a bloquear pelas regras de sempre (PRIV-01) |
| Ligar a opção | Pede a identificação antes; recusada, fica desligada |

## User Stories

### P1: Bloquear o app (APP-LOCK-01)

1. Privacidade SHALL mostrar "Bloquear o app" (desligada por padrão) com a explicação; a busca nas configurações acha a opção.
2. WHEN liga THEN o app SHALL pedir biometria/PIN e só ligar se reconhecido; ligar não tranca o app na hora.
3. WHEN o celular não tem bloqueio de tela THEN a opção SHALL ficar desligada e desativada, com o aviso.
4. WHEN a opção está ligada e o app abre do zero ou volta depois do tempo THEN uma tela de bloqueio SHALL cobrir o app (a tela onde estava fica guardada por baixo, fora da acessibilidade) e pedir na hora; "Desbloquear" pede de novo depois de um cancelamento; Voltar manda o app para o segundo plano.
5. WHEN desbloqueia o app THEN as notas bloqueadas SHALL abrir sem outro pedido (uma nota bloqueada aberta atrás do bloqueio não pede de novo).
6. A tela do PIN de um pedido aberto SHALL NOT contar como saída do app; se o pedido falha, a saída conta.
7. WHEN o bloqueio de tela do celular foi removido depois de ligar a opção THEN o app SHALL abrir (não há como confirmar ninguém).

## Testes (sem redundância)

- `SettingsTest`: padrão desligado, ida e volta, valor inválido.
- `AppLockSessionTest` (JVM): AC 4 a 6, as regras de tempo e do pedido aberto.
- `AppLockTest` (app pela navegação): fiação de AC 2 a 5 — tela de bloqueio e pedido, cancelar e "Desbloquear", nota bloqueada atrás pede uma vez só, o interruptor pede antes de ligar e fica desativado sem credencial.
- No celular: abrir do zero (sem as notas aparecerem antes), Voltar na tela de bloqueio, AC 7.
