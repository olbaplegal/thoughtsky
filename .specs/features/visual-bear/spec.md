# Revisão Visual (fotos do Bear) — Specification

## Problem Statement

Comparando o app com as fotos do Bear (`~/dmp/desing-bear`, fotos 1–5, 19 e 20, e `~/dmp/desing-bear2`, fotos 1–3, 7 e 8), o usuário escolheu: o topo da gaveta com o menu ⋮ (backup, restaurar, importar, ordem das etiquetas, expandir/recolher), a seleção preenchida, a ordenação das notas, o botão redondo de nova nota, a Lixeira como categoria, o menu completo no toque longo, o texto da lixeira vazia e novas opções em Configurações › Geral (criar novas notas com, manter etiquetas na exportação, adicionar tags em). Backup, restaurar, importar e a tela Avançado ficam na funcionalidade `dados`.

## Goals

- [ ] Gaveta, lista e lixeira com a mesma estrutura das fotos 1–5.
- [ ] Escolher a ordem das notas e ela valer em todas as listas.
- [ ] As ações de compartilhar, copiar e exportar também pelo toque longo, sem furar o bloqueio.

## Out of Scope

| Feature | Reason |
| ------- | ------ |
| Botão de nuvem (sincronização) no topo da gaveta | O app não tem sincronização própria |
| Miniaturas de imagens na lista | Depende da funcionalidade de imagens |
| Ilustração do urso da lixeira | É da identidade do Bear; mantemos a ilustração do céu |
| Copiar link, Copiar identificador, Duplicar, Somente leitura, Remover etiquetas (fotos 19–20) | Não escolhidos |
| Busca dentro da Lixeira | A lupa na Lixeira abre a busca normal |

---

## Assumptions & Open Questions

| Assumption / decision | Chosen default | Rationale | Confirmed? |
| --------------------- | -------------- | --------- | ---------- |
| Itens desta rodada | Topo da gaveta com ⋮ (backup, restaurar, importar, ordem das etiquetas, expandir/recolher), seleção preenchida, ordenar notas, botão redondo, Lixeira como categoria, menu do toque longo completo, texto da lixeira vazia, Geral: criar novas notas com (lista completa), manter etiquetas na exportação, adicionar tags em | Escolha do usuário (2026-11-20) | y |
| Topo da gaveta | Some o logo e o nome "Thoughtsky"; fica um botão circular ⋮ ("Mais opções da gaveta") à esquerda, com: "Fazer backup de todas as notas", "Restaurar backup", "Importar notas", separador, "Ordem da lista de etiquetas" ▸, "Expandir todas as tags" e "Recolher todas as tags" (sem "Trocar tema") | desing-bear2 fotos 7–8; escolha do usuário; nuvem fora | y |
| Ordem da lista de etiquetas | "Título" (padrão, A–Z sem acento/maiúscula), "Número de notas" (mais notas primeiro, empate por título) e "Mais usada primeiro" (tag cuja nota mais recente foi modificada por último vem primeiro); vale para as tags de cada nível; guardada no aparelho | desing-bear2 foto 8 | n |
| Backup, restaurar e importar no ⋮ | Os itens abrem os fluxos definidos na funcionalidade `dados` | Separar o escopo | y |
| Criar novas notas com (lista completa) | (Título 1–4 removidos em 2026-11-22: o título é texto puro) Data (`20/11/2026`), Data (ISO 8601) (`2026-11-20`), Data e hora (`20/11/2026 15:21`), Data e hora (ISO 8601) (`2026-11-20 15:21`) e Vazio (padrão); nas opções de data a primeira linha é a data e o cursor vai para a linha seguinte; quem tinha "Texto" passa a "Vazio" e quem tinha "Título 1" continua em "Título 1"; o editor passa a desenhar `####` como título 4 | desing-bear2 foto 2; escolha do usuário | n |
| Manter etiquetas na exportação | Ligado por padrão; desligado, as `#tags` são removidas do texto exportado (.md, .txt, PDF) e do "Copiar como" (markdown e texto puro); linhas que só tinham tags somem | desing-bear2 fotos 1–3; escolha do usuário | n |
| Adicionar tags em | "No cursor" (padrão, comportamento atual), "No início da nota" (linha logo depois do título) e "No final da nota" (nova última linha): onde o botão # da barra do editor coloca o `#` | Mantém o comportamento atual como padrão | n |
| Seleção na gaveta | O item selecionado tem fundo inteiro na cor de seleção do tema e texto/ícone na cor sobre a seleção (`selected`/`onSelected` da paleta) | Fotos 1 e 4 | n |
| Ordenar por | "Data de modificação" (padrão), "Data de criação" e "Título (A–Z)"; fixadas continuam no topo; vale para todas as listas (categorias, tags, Arquivo e Lixeira); a busca mantém a ordem própria; a escolha fica guardada no aparelho | Bear tem a ordenação no ⇕ e no título | n |
| Onde ordenar | Botão ⇕ ("Ordenar notas") na linha "Notas" da gaveta e a seta ⌄ ao lado do título da lista; os dois abrem o mesmo menu "Ordenar por", com a opção atual marcada | Fotos 1 e 2 | n |
| Título (A–Z) | Ordem alfabética sem diferenciar maiúsculas nem acentos; empates pela data de modificação mais recente | Comportamento esperado | n |
| Data de criação | A mesma do painel (i): criação do arquivo, ou modificação se o sistema não informar | Coerência com menu-nota | n |
| Botão de nova nota | Círculo de 56 dp, cor de destaque, ícone de lápis | Foto 2 | n |
| Lixeira como categoria | Abre na mesma tela da lista, como as outras categorias: botão ☰ (abre a gaveta) à esquerda, título "Lixeira ⌄" com o ícone de lixeira, lupa à direita; some o botão voltar e a linha "N nota(s) / Esvaziar lixeira" | Foto 3 | n |
| Esvaziar lixeira | No menu da seta do título da Lixeira, abaixo de "Ordenar por", com a mesma confirmação de hoje | Foto 3: ações pelo título | n |
| Abrir nota da lixeira | Continua abrindo a nota só para leitura, com Restaurar e Apagar para sempre, e a mesma proteção de nota bloqueada | Regras de LIX-02 e LOCK-02 | y |
| Texto da lixeira vazia | Uma linha: "Oba! A lixeira está vazia!", com a ilustração do céu | Escolha do usuário | y |
| Menu do toque longo | Mesma ordem do ⋮ do editor: Compartilhar, Copiar como ▸, Exportar ▸, separador, Fixar no topo/Desafixar, Arquivar/Desarquivar, Bloquear/Desbloquear, separador, Mover para lixeira | Fotos 19–20 + coerência com o editor | n |
| Nota bloqueada no toque longo | Compartilhar, Copiar como e Exportar pedem a autenticação antes; se cancelar, nada acontece | L-008: nenhuma tela lê texto bloqueado sem autenticação | n |
| Substitui | Esta funcionalidade substitui, na v1, a tela própria da Lixeira (LIX-02 AC 4, 8 e 9 passam a valer pela lista) | Mesmo comportamento, outra tela | n |

**Open questions:** none - all resolved or logged above.

---

## User Stories

### P1: Gaveta como na foto ⭐ MVP

**User Story**: Como usuário, quero a gaveta com o ⋮ no topo e a seleção preenchida, como no Bear.

**Why P1**: Escolha do usuário.

**Acceptance Criteria**:

1. The gaveta SHALL mostrar no topo, à esquerda, um botão circular ⋮ com a descrição "Mais opções da gaveta", e SHALL não mostrar o logo nem o nome "Thoughtsky".
2. WHEN o usuário toca no ⋮ THEN o app SHALL mostrar, nesta ordem, "Fazer backup de todas as notas", "Restaurar backup", "Importar notas", um separador, "Ordem da lista de etiquetas", "Expandir todas as tags" e "Recolher todas as tags".
3. WHEN o usuário escolhe "Expandir todas as tags" THEN a gaveta SHALL mostrar todas as subtags; WHEN escolhe "Recolher todas as tags" THEN SHALL esconder todas as subtags.
4. The item selecionado na gaveta SHALL ter fundo na cor `selected` do tema e texto e ícone na cor `onSelected`.
5. WHEN o usuário toca em "Ordem da lista de etiquetas" THEN o menu SHALL mostrar "Título", "Número de notas" e "Mais usada primeiro", com a atual marcada (padrão "Título").
6. WHEN o usuário escolhe uma ordem de etiquetas THEN a gaveta SHALL ordenar as tags de cada nível por essa regra e guardar a escolha no aparelho.
7. WHEN o usuário escolhe "Fazer backup de todas as notas", "Restaurar backup" ou "Importar notas" THEN o app SHALL iniciar o fluxo correspondente da funcionalidade `dados`.

**Independent Test**: Abrir a gaveta, ver o ⋮ sem o logo, recolher todas as tags, tocar numa tag e ver o fundo preenchido.

---

### P1: Ordenar notas ⭐ MVP

**User Story**: Como usuário, quero escolher a ordem das notas.

**Why P1**: Escolha do usuário.

**Acceptance Criteria**:

1. The gaveta SHALL mostrar na linha "Notas" um botão ⇕ com a descrição "Ordenar notas".
2. The título da lista SHALL ter uma seta ⌄ que abre o mesmo menu.
3. WHEN o usuário toca no ⇕ ou no título THEN o app SHALL mostrar "Ordenar por" com "Data de modificação", "Data de criação" e "Título (A–Z)", com a opção atual marcada (padrão "Data de modificação").
4. WHEN o usuário escolhe uma ordem THEN todas as listas (categorias, tags, Arquivo e Lixeira) SHALL usar essa ordem, com as fixadas no topo.
5. WHILE a ordem é "Título (A–Z)" a lista SHALL ordenar alfabeticamente sem diferenciar maiúsculas nem acentos, com empates pela data de modificação mais recente.
6. The app SHALL guardar a ordem escolhida no aparelho e mantê-la ao reabrir.
7. The busca SHALL manter a ordem própria (fixadas e data de modificação).

**Independent Test**: Escolher "Título (A–Z)" e ver "Árvore" antes de "banana" e de "Casa"; fechar e abrir o app e ver a mesma ordem.

---

### P1: Botão de nova nota redondo ⭐ MVP

**User Story**: Como usuário, quero o botão de nova nota redondo, como no Bear.

**Why P1**: Escolha do usuário.

**Acceptance Criteria**:

1. The botão "Nova nota" SHALL ser um círculo de 56 dp na cor de destaque com o ícone de lápis.

**Independent Test**: Ver o botão redondo no canto inferior direito.

---

### P1: Lixeira como categoria ⭐ MVP

**User Story**: Como usuário, quero a Lixeira com o mesmo topo das outras listas, como na foto 3.

**Why P1**: Escolha do usuário.

**Acceptance Criteria**:

1. WHEN o usuário toca em "Lixeira" na gaveta THEN o app SHALL mostrar a lista da lixeira na mesma tela das outras categorias, com ☰ à esquerda, título "Lixeira ⌄" com o ícone de lixeira e lupa à direita, sem botão voltar.
2. The tela SHALL não mostrar a linha "N nota(s) / Esvaziar lixeira".
3. WHEN o usuário toca no título "Lixeira ⌄" THEN o menu SHALL mostrar "Ordenar por" e, abaixo, "Esvaziar lixeira".
4. WHEN o usuário escolhe "Esvaziar lixeira" e confirma THEN o app SHALL excluir todos os `.md` da lixeira.
5. WHEN o usuário toca numa nota da lixeira THEN o app SHALL abri-la só para leitura com "Restaurar" e "Apagar para sempre", pedindo a autenticação se ela estiver bloqueada.
6. WHILE a lixeira está vazia a tela SHALL mostrar a ilustração do céu e o texto "Oba! A lixeira está vazia!".
7. WHILE a seleção é "Lixeira" a tela SHALL não mostrar o botão "Nova nota" (foto 3).

**Independent Test**: Abrir a Lixeira pela gaveta, ver o ☰ e o título com ⌄, esvaziar pelo menu do título e ver "Oba! A lixeira está vazia!".

---

### P1: Menu completo no toque longo ⭐ MVP

**User Story**: Como usuário, quero compartilhar, copiar e exportar a nota também pela lista.

**Why P1**: Escolha do usuário.

**Acceptance Criteria**:

1. WHEN o usuário segura o dedo numa nota THEN o menu SHALL mostrar, nesta ordem: "Compartilhar", "Copiar como", "Exportar", "Fixar no topo" (ou "Desafixar"), "Arquivar" (ou "Desarquivar"), "Bloquear" (ou "Desbloquear") e "Mover para lixeira", com separadores antes de "Fixar no topo" e antes de "Mover para lixeira".
2. WHEN o usuário escolhe "Compartilhar", "Copiar como" ou "Exportar" THEN o app SHALL fazer o mesmo que no ⋮ do editor (mesmos textos, nomes e mensagens).
3. IF a nota está bloqueada THEN "Compartilhar", "Copiar como" e "Exportar" SHALL pedir a autenticação antes, e SHALL não fazer nada se ela for cancelada.

**Independent Test**: Segurar numa nota bloqueada, escolher Copiar como ▸ Markdown, cancelar a digital (nada copiado), repetir e autenticar (texto copiado).

---

### P1: Novas opções em Configurações › Geral ⭐ MVP

**User Story**: Como usuário, quero escolher como as notas novas começam, se as tags vão na exportação e onde o botão # coloca a tag.

**Why P1**: Escolha do usuário (desing-bear2 fotos 1–3).

**Acceptance Criteria**:

1. The opção "Criar novas notas com" SHALL listar Data, Data (ISO 8601), Data e hora, Data e hora (ISO 8601) e Vazio, com "Vazio" como padrão. Desde 2026-12-05 (pedido do usuário) é um botão com a opção em uso e ⇕, que abre a lista, como "Idioma" e "Ao abrir o app".
2. ~~WHILE uma opção de título está escolhida…~~ Removido em 2026-11-22 (ajuste de uso): nenhuma opção põe marcador de título; a nota nova SHALL começar sem `#` e o título é a primeira linha em texto puro.
3. WHILE uma opção de data está escolhida uma nota nova SHALL começar com a data do momento no formato da opção (`20/11/2026`, `2026-11-20`, `20/11/2026 15:21` ou `2026-11-20 15:21`) na primeira linha e o cursor no início da linha seguinte.
4. IF o usuário sai de uma nota nova sem digitar nada além do que foi inserido automaticamente THEN o app SHALL não deixar arquivo.
5. The editor SHALL desenhar uma linha `#### ` como título de nível 4.
6. The tela Geral SHALL mostrar "Manter etiquetas na exportação" (padrão ligada).
7. WHILE "Manter etiquetas na exportação" está desligada, exportar (.md, .txt, PDF) e "Copiar como" SHALL remover as `#tags` do texto, e linhas que só tinham tags SHALL sumir.
8. The tela Geral SHALL mostrar "Adicionar tags em" com "No cursor" (padrão), "No início da nota" e "No final da nota".
9. WHILE "No início da nota" está escolhido o botão # SHALL inserir `#` numa linha nova logo depois do título, com o cursor depois do `#`; WHILE "No final da nota", numa nova última linha.
10. The app SHALL guardar essas opções no aparelho; quem tinha "Texto" ou um dos antigos "Título 1–4" SHALL ficar com "Vazio" (ajuste de uso 2026-11-22: o título é texto puro, sem `#`).

**Independent Test**: Escolher "Data (ISO 8601)" e criar uma nota (primeira linha `2026-11-20`); desligar "Manter etiquetas na exportação" e copiar como texto puro uma nota com `#tag` (sem a tag); escolher "No final da nota" e tocar em # (o `#` vai para a última linha).

---

## Edge Cases

- WHEN a gaveta está em "Lixeira" THEN o item "Lixeira" SHALL aparecer selecionado (fundo preenchido).
- IF duas notas têm o mesmo título THEN a ordem "Título (A–Z)" SHALL pôr primeiro a modificada mais recentemente.
- WHEN uma nota fixada está na ordem "Título (A–Z)" THEN ela SHALL continuar acima das não fixadas.
- IF o valor guardado da ordem é inválido THEN o app SHALL usar "Data de modificação".

---

## Requirement Traceability

| Requirement ID | Story | Phase | Status |
| -------------- | ----- | ----- | ------ |
| VIS-01 | P1: Gaveta — topo ⋮ e expandir/recolher (AC 1, 3) | Execute | Verified |
| VIS-02 | P1: Gaveta — seleção preenchida (AC 4 + edge case) | Execute | Verified |
| SORT-01 | P1: Ordenar notas (AC 1–7 + edge cases) | Execute | Verified |
| VIS-03 | P1: Botão redondo (AC 1) | Execute | Verified |
| VIS-04 | P1: Lixeira como categoria (AC 1–7) | Execute | Verified |
| VIS-05 | P1: Menu completo no toque longo (AC 1–3) | Execute | Verified |
| VIS-06 | P1: Gaveta — menu ⋮ completo e ordem das etiquetas (AC 2, 5–7) | Execute | Verified |
| GER-07 | P1: Geral — criar novas notas com (AC 1–5, 10) | Execute | Verified |
| GER-08 | P1: Geral — manter etiquetas na exportação (AC 6, 7) | Execute | Verified |
| GER-09 | P1: Geral — adicionar tags em (AC 8, 9) | Execute | Verified |

**Coverage:** 10 total, 10 mapped to tasks, 0 unmapped

---

## Success Criteria

- [ ] Lado a lado com as fotos 1–5, gaveta, lista e lixeira têm os mesmos elementos (fora nuvem, miniaturas e urso).
- [ ] Nenhuma ação do toque longo expõe texto de nota bloqueada sem autenticação.
