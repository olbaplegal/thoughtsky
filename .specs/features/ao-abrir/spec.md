# Ao abrir o app — Specification

Pedido do usuário (2026-12-05, task 1 do levantamento das configurações do Obsidian): escolher o que o app mostra ao abrir.

## Decisões

| Ponto | Decisão |
| ----- | ------- |
| Quando vale | Só ao abrir o app do zero; voltar do segundo plano (ou girar a tela, trocar o idioma) mantém a tela onde estava |
| Nota bloqueada | Pede o desbloqueio, como ao tocar nela na lista; recusado, fica na lista |
| Última nota | Guardada no aparelho (`thoughtsky_last_note`, fora da pasta das notas), não é uma configuração: não entra em "Compartilhar dados do aplicativo" |

## User Stories

### P1: Ao abrir o app (INI-01)

1. The Geral SHALL mostrar, no topo, "Ao abrir o app" e um botão com a opção em uso e ⇕ (como "Idioma" do Perfil); tocar abre a lista com "Mostrar a lista" (padrão, como antes), "Abrir a última nota" e "Criar uma nota nova", a em uso marcada; a busca nas configurações acha a opção. Toda nota aberta no editor passa a ser a última, com o nome novo se o título a renomear.
2. WHEN "Abrir a última nota" THEN o app SHALL abrir essa nota por cima da lista (Voltar leva à lista).
3. WHEN a última nota não existe mais (apagada, na lixeira, nunca houve) THEN o app SHALL mostrar a lista.
4. WHEN a última nota está bloqueada THEN o app SHALL pedir o desbloqueio antes de abri-la; recusado, fica na lista.
5. WHEN "Criar uma nota nova" THEN o app SHALL abrir o editor de uma nota nova, por cima da lista.
6. Abrir de novo uma tela recriada ou voltar do segundo plano SHALL NOT repetir a ação.

## Testes (sem redundância)

- `SettingsTest`: padrão, ida e volta de cada opção, valor desconhecido → lista.
- `GeneralSettingsScreenTest`: o botão abre a lista e escolher grava (fiação).
- `OpenAtStartTest` (app pela navegação): AC 1 a 5. O AC 6 (só ao abrir do zero) é validado no celular.
