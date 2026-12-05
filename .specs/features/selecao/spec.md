# Seleção de Várias Notas — Specification

## Problem Statement

Hoje o toque longo abre um menu para uma nota só, e deslizar a nota para a esquerda revela Fixar e Lixeira. O usuário quer, como em apps de notas modernos, que o toque longo entre num **modo de seleção** onde dá para marcar várias notas e agir sobre todas pela barra do topo, e que o deslizar seja removido.

## Goals

- [ ] Marcar várias notas e fixar, mandar para a lixeira, arquivar ou bloquear todas de uma vez.
- [ ] A barra do topo mostra só as ações que fazem sentido no modo de seleção.
- [ ] Nenhuma ação na lista acontece por deslizar.

## Out of Scope

| Feature | Reason |
| ------- | ------ |
| "Selecionar todas" | Não pedido |
| Compartilhar/copiar/exportar várias notas de uma vez (juntas ou em zip) | Não pedido; com mais de uma nota essas ações ficam indisponíveis |
| Arrastar para reordenar | Não pedido |

---

## Assumptions & Open Questions

| Assumption / decision | Chosen default | Rationale | Confirmed? |
| --------------------- | -------------- | --------- | ---------- |
| Entrar no modo | Toque longo numa nota entra no modo de seleção com essa nota já selecionada | Pedido do usuário | y |
| Barra do topo no modo | Esquerda: seta voltar ("Sair da seleção"); direita, da esquerda para a direita: Fixar, Lixeira, ⋮; a lupa e o ☰ somem | Pedido do usuário | y |
| Título no modo | À esquerda, logo após a seta, só o número de notas marcadas ("1", "3") (ajuste de 2026-12-04; antes no centro), em 22 sp, peso médio, como a contagem do WhatsApp (ajuste de 2026-12-05; antes 16 sp) | Mostrar quantas estão marcadas | n |
| Marcar e desmarcar | No modo, tocar numa nota alterna a seleção (não abre); a nota selecionada fica com fundo na cor de seleção (sem ✓; ajuste de uso 2026-11-22) | Padrão de seleção do Android | n |
| Toque longo no modo | Dentro do modo, segurar uma nota alterna a seleção dela, como um toque simples (não recomeça a seleção) | Escolha do implementador, aceita na validação | n |
| Sair do modo | Seta voltar, botão voltar do Android, ou desmarcar a última nota; ao sair, nada fica selecionado | Padrão | n |
| Botão de nova nota | Some durante o modo de seleção | Não faz sentido criar nota no meio de uma seleção | n |
| Fixar | "Fixar" fixa todas as selecionadas; se todas já estão fixadas o botão vira "Desafixar" e desafixa todas; depois sai do modo | Comportamento natural | n |
| Lixeira | Manda todas para a lixeira, sai do modo e mostra "Nota movida para a lixeira" (1) ou "N notas movidas para a lixeira" com "Desfazer" (4 s), que devolve todas | Mesmo padrão do Desfazer atual | n |
| Menu ⋮ do modo | "Arquivar"/"Desarquivar" (vira Desarquivar se todas estão arquivadas), "Bloquear"/"Desbloquear" (vira Desbloquear se todas estão bloqueadas), separador, "Compartilhar", "Copiar como" ▸, "Exportar" ▸ — os três últimos só habilitados com exatamente 1 nota selecionada | "Todas as opções restantes"; ações de conteúdo valem para uma nota | n |
| Bloquear várias | Bloqueia todas sem pedir autenticação (como hoje para uma); sem bloqueio de tela no Android mostra "Configure um bloqueio de tela no Android para bloquear notas." e não bloqueia nenhuma | Regra atual de LOCK | y |
| Desbloquear várias | Pede a autenticação uma vez e desbloqueia todas; cancelar não muda nada | Uma autenticação para a ação inteira | n |
| Conteúdo de nota bloqueada | Compartilhar/Copiar como/Exportar com 1 nota bloqueada selecionada pedem a autenticação antes (regra atual, L-008) | Segurança | y |
| Arquivar várias | Arquiva todas, sai do modo e mostra "Nota arquivada" (1) ou "N notas arquivadas" com "Desfazer" | Mesmo padrão | n |
| Onde existe | Em todas as listas de notas (Notas, categorias, tags, Arquivo) e também na Lixeira, com ações próprias | Pedido do usuário (2026-11-21) | y |
| Seleção na Lixeira | Toque longo entra no modo; esquerda: seta "Sair da seleção"; direita, nesta ordem: "Restaurar" e "Apagar para sempre"; sem ⋮, sem lupa e sem ☰ | Pedido do usuário (2026-11-21) | y |
| Restaurar selecionadas | Restaura todas (mesma regra de nome livre ` 2`, ` 3`… e marcas mantidas), sai do modo e mostra "Nota restaurada" (1) ou "N notas restauradas"; não pede autenticação, porque não mostra texto | Mesmo comportamento do Restaurar de uma nota | n |
| Apagar selecionadas | Pede confirmação "Apagar 1 nota para sempre?" / "Apagar N notas para sempre?" com "Apagar" e "Cancelar"; confirmar exclui os arquivos e sai do modo; não pede autenticação | Ação irreversível pede confirmação; não expõe texto | n |
| Deslizar | Removido: deslizar a nota não revela nem faz nenhuma ação | Pedido do usuário | y |
| Mudança de lista | Abrir a gaveta ou trocar de categoria sai do modo de seleção | Evita seleção invisível | n |
| Substitui | LIX-01 AC 1 (deslizar para a lixeira), PIN-01 AC 1 (deslizar revela Fixar), LOCK-01 AC 1 e VIS-05 (menu do toque longo) passam a valer por este modo | Mesmo poder, outra forma | y |

**Open questions:** none - all resolved or logged above.

---

## User Stories

### P1: Modo de seleção ⭐ MVP

**User Story**: Como usuário, quero segurar uma nota para selecionar várias e ver as ações no topo.

**Why P1**: Pedido direto.

**Acceptance Criteria**:

1. WHEN o usuário segura o dedo numa nota (fora da Lixeira) THEN o app SHALL entrar no modo de seleção com essa nota selecionada.
2. WHILE o modo de seleção está ativo a barra do topo SHALL mostrar à esquerda a seta "Sair da seleção" e, logo à direita dela, alinhado à esquerda, só o número de notas selecionadas ("1", "3"), e à direita, nesta ordem, os botões "Fixar" (ou "Desafixar"), "Mover para lixeira" e "Mais opções".
3. WHILE o modo de seleção está ativo o app SHALL esconder a lupa, o ☰ e o botão "Nova nota".
4. WHILE o modo de seleção está ativo, WHEN o usuário toca numa nota THEN o app SHALL alternar a seleção dela sem abri-la.
5. The nota selecionada SHALL aparecer com o fundo na cor de seleção do tema, sem ✓ (ajuste de uso 2026-11-22). Os botões à direita da barra de seleção não têm círculo de fundo.
6. WHEN o usuário toca na seta, aperta o voltar do Android ou desmarca a última nota THEN o app SHALL sair do modo sem nenhuma nota selecionada.
7. WHEN o usuário abre a gaveta ou troca de lista THEN o app SHALL sair do modo de seleção.
8. WHEN o usuário segura o dedo numa nota da Lixeira THEN o app SHALL entrar no modo de seleção da Lixeira (história "Seleção na Lixeira").

**Independent Test**: Segurar uma nota, tocar em outras duas, ver "3" e a barra; tocar na seta e voltar à lista normal.

---

### P1: Ações da barra ⭐ MVP

**User Story**: Como usuário, quero fixar e mandar para a lixeira todas as notas selecionadas.

**Why P1**: Pedido direto.

**Acceptance Criteria**:

1. WHEN o usuário toca em "Fixar" THEN o app SHALL fixar todas as selecionadas e sair do modo.
2. WHILE todas as selecionadas estão fixadas o botão SHALL ser "Desafixar", e tocá-lo SHALL desafixar todas e sair do modo.
3. WHEN o usuário toca em "Mover para lixeira" THEN o app SHALL mandar todas as selecionadas para a lixeira, sair do modo e mostrar "Nota movida para a lixeira" (uma) ou "N notas movidas para a lixeira" (várias) com "Desfazer" por 4 s.
4. WHEN o usuário toca em "Desfazer" THEN o app SHALL devolver todas essas notas.

**Independent Test**: Selecionar 2 notas, mandar para a lixeira, ver "2 notas movidas para a lixeira", desfazer e ver as 2 de volta.

---

### P1: Menu ⋮ do modo ⭐ MVP

**User Story**: Como usuário, quero as outras ações no ⋮ do modo de seleção.

**Why P1**: Pedido direto ("todas as opções restantes").

**Acceptance Criteria**:

1. WHEN o usuário toca em "Mais opções" THEN o menu SHALL mostrar "Arquivar" (ou "Desarquivar"), "Bloquear" (ou "Desbloquear"), um separador, "Compartilhar", "Copiar como" e "Exportar".
2. WHILE mais de uma nota está selecionada "Compartilhar", "Copiar como" e "Exportar" SHALL aparecer desabilitados.
3. WHEN o usuário escolhe "Arquivar" THEN o app SHALL arquivar todas, sair do modo e mostrar "Nota arquivada" ou "N notas arquivadas" com "Desfazer" por 4 s.
4. WHILE todas as selecionadas estão arquivadas o item SHALL ser "Desarquivar" e SHALL desarquivar todas.
5. WHEN o usuário escolhe "Bloquear" THEN o app SHALL bloquear todas e sair do modo; IF o Android não tem bloqueio de tela THEN SHALL mostrar "Configure um bloqueio de tela no Android para bloquear notas." e não bloquear nenhuma.
6. WHILE todas as selecionadas estão bloqueadas o item SHALL ser "Desbloquear", que SHALL pedir a autenticação uma vez e desbloquear todas; cancelar SHALL não mudar nada.
7. WHEN exatamente uma nota está selecionada THEN "Compartilhar", "Copiar como" e "Exportar" SHALL funcionar como no ⋮ do editor, pedindo a autenticação antes se a nota estiver bloqueada.

**Independent Test**: Selecionar 3 notas, ⋮ › Arquivar, ver "3 notas arquivadas"; selecionar 1 nota bloqueada, ⋮ › Copiar como › Markdown, cancelar a digital (nada copiado).

---

### P1: Seleção na Lixeira ⭐ MVP

**User Story**: Como usuário, quero selecionar várias notas da lixeira para restaurar ou apagar de uma vez.

**Why P1**: Pedido do usuário.

**Acceptance Criteria**:

1. WHEN o usuário segura o dedo numa nota da Lixeira THEN o app SHALL entrar no modo de seleção com essa nota selecionada.
2. WHILE o modo de seleção da Lixeira está ativo a barra do topo SHALL mostrar à esquerda a seta "Sair da seleção" e, logo à direita dela, alinhado à esquerda, só o número de notas selecionadas ("1", "3"), e à direita, nesta ordem, "Restaurar" e "Apagar para sempre", sem ⋮, lupa ou ☰.
3. WHILE o modo está ativo, tocar numa nota da lixeira SHALL alternar a seleção dela sem abri-la, e o menu do título ("Esvaziar lixeira") SHALL ficar indisponível.
4. WHEN o usuário toca em "Restaurar" THEN o app SHALL restaurar todas as selecionadas (nome livre com ` 2`, ` 3`… e marcas mantidas), sair do modo e mostrar "Nota restaurada" ou "N notas restauradas".
5. WHEN o usuário toca em "Apagar para sempre" THEN o app SHALL pedir "Apagar 1 nota para sempre?" ou "Apagar N notas para sempre?" com "Apagar" e "Cancelar".
6. WHEN o usuário confirma THEN o app SHALL excluir os arquivos selecionados da lixeira (e seus registros em `.thouthsky.json`) e sair do modo; WHEN cancela THEN nada SHALL mudar e o modo SHALL continuar.
7. The ações da Lixeira SHALL não mostrar nem copiar o texto de nenhuma nota.

**Independent Test**: Na Lixeira, segurar uma nota, marcar outra, tocar em Restaurar e ver "2 notas restauradas"; repetir com Apagar para sempre, confirmar e ver a lixeira sem elas.

---

### P1: Sem ações por deslizar ⭐ MVP

**User Story**: Como usuário, quero que deslizar uma nota não faça nada.

**Why P1**: Pedido direto.

**Acceptance Criteria**:

1. WHEN o usuário desliza uma nota para qualquer lado THEN o app SHALL não revelar botões nem mudar a nota.

**Independent Test**: Deslizar uma nota para a esquerda e para a direita e ver que nada acontece.

---

## Edge Cases

- WHEN uma nota selecionada some da lista (por exemplo, mudada por fora pelo Syncthing) THEN o app SHALL tirá-la da seleção e, se não sobrar nenhuma, sair do modo.
- WHEN a seleção mistura notas fixadas e não fixadas THEN o botão SHALL ser "Fixar" e fixar todas.
- WHEN a seleção mistura bloqueadas e não bloqueadas THEN o item SHALL ser "Bloquear" e bloquear as que faltam.

---

## Requirement Traceability

| Requirement ID | Story | Phase | Status |
| -------------- | ----- | ----- | ------ |
| SEL-01 | P1: Modo de seleção (AC 1–8 + edge case de nota que some) | Execute | Verified |
| SEL-02 | P1: Ações da barra (AC 1–4 + edge case misto de fixar) | Execute | Verified |
| SEL-03 | P1: Menu ⋮ do modo (AC 1–7 + edge case misto de bloquear) | Execute | Verified |
| SEL-04 | P1: Sem ações por deslizar (AC 1) | Execute | Verified |
| SEL-05 | P1: Seleção na Lixeira (AC 1–7) | Execute | Verified |

**Coverage:** 5 total, 5 mapped to tasks, 0 unmapped

---

## Success Criteria

- [ ] Fixar, mandar para a lixeira, arquivar e bloquear 5 notas leva no máximo 7 toques.
- [ ] Nenhuma ação da lista acontece por deslizar.
- [ ] Nenhuma ação do modo de seleção expõe o texto de uma nota bloqueada sem autenticação.
