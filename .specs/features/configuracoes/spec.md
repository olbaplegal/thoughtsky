# Configurações — Specification

## Problem Statement

O app já tem escolhas guardadas sem ter onde mudá-las: o ícone de título com 8 estilos e os temas desenhados (Papel, Noite, Ardósia, Alto contraste). E o usuário quer as preferências do Bear (fotos 7, 8, 10, 14, 15 e 17): opções gerais do editor, tipografia, temas e privacidade. Esta funcionalidade cria a tela de Configurações com Geral, Tipografia, Temas e Privacidade e faz cada opção valer no app.

## Goals

- [ ] Toda opção listada aqui muda o app na hora e continua valendo depois de fechar e abrir o app.
- [ ] Com as opções no padrão, o app só muda o que os padrões definem (margens 16 dp dos dois lados e altura da linha 1,6, também na nota da lixeira); o resto fica como antes. Decisão do usuário (opção a, 2026-11-20).

## Out of Scope

| Feature | Reason |
| ------- | ------ |
| Espaço entre parágrafos e recuo de parágrafo (Tipografia do Bear) | O Compose não tem espaçamento de parágrafo; simular exigiria estilos de parágrafo, que já causaram linhas em branco extras no Android (ver editor-categorias) |
| Opções de conteúdo da web, backup, importar, Bear PRO, ícone do aplicativo | Sem funcionalidade correspondente no app |
| "Adicionar tags em: no final da nota" | Depende de inserção automática de tags, que não existe |
| WikiLinks e emoji no autocompletar | Só tags nesta rodada |
| Sincronizar as configurações entre aparelhos | As configurações ficam só no aparelho |
| Bloquear o app inteiro com Face ID/biometria | Diferente de bloquear notas; rodada futura |

---

## Assumptions & Open Questions

| Assumption / decision | Chosen default | Rationale | Confirmed? |
| --------------------- | -------------- | --------- | ---------- |
| Itens de Geral nesta rodada | Ícone de título, Criar novas notas com, Ocultar markdown, Autocompletar tags, Usar datas ISO 8601, Mover tarefas concluídas para o fim | Decisão do usuário | y |
| Tipografia, Temas e Privacidade | Entram nesta rodada | Decisão do usuário | y |
| Onde abrir | Botão circular de ajustes (ícone de controles deslizantes) no rodapé da gaveta, à direita, como na foto 1 | Igual ao Bear | n |
| Onde as opções ficam guardadas | No aparelho (Jetpack DataStore), fora da pasta das notas | São preferências do aparelho, não das notas (AD-001 continua valendo para as notas) | n |
| Navegação | "Configurações" lista Geral, Tipografia, Temas e Privacidade; cada subtela tem voltar (‹) e fechar (✕), como nas fotos | Igual ao Bear | n |
| Criar novas notas com | Opções "Texto" (nota vazia, padrão) e "Título 1" (a nota nova começa com `# ` e o cursor depois) | Padrão mantém o comportamento atual | n |
| Ocultar markdown | **Ligado** por padrão (markdown vivo, ver `markdown-vivo/spec.md` LIVE-01); ligado, os símbolos (`**`, `_`, `*`, `~~`, `==`, `<u>`/`</u>`, `` ` ``) de uma marcação ficam invisíveis e sem largura, menos na marcação onde está o cursor (das bordas inclusive), onde aparecem apagados; o `#` de título aparece só com o cursor naquela linha; desligado, todos aparecem apagados | Escrever vendo só o texto formatado, como no Bear (antes: desligado por padrão e por linha do cursor) | n |
| Autocompletar tags | Ligado por padrão; ao digitar `#` seguido de letras no editor, a barra acima do teclado mostra as tags existentes que começam com o digitado; tocar completa com a tag e um espaço | Mesma lógica das sugestões da busca | n |
| Usar datas ISO 8601 | Desligado por padrão; ligado, a lista mostra a data de modificação como `2026-11-19` em vez de "Ontem", "2 h atrás" etc. | Pedido do Bear (foto 14) | n |
| Mover tarefas concluídas para o fim | Desligado por padrão; ligado, ao marcar uma tarefa (`[ ]`→`[x]`) a linha vai para o fim do bloco contínuo de linhas de tarefa onde está; desmarcar não move | Igual ao Bear | n |
| Fontes do texto | Literata (padrão), Inter, Sans do sistema, Serifa do sistema, Mono do sistema | Usa só as fontes já embutidas e as do Android; nenhum download novo | n |
| Tamanho da fonte | 12 a 24 sp, passo 1, padrão 17 | Faixa do Bear; padrão atual | n |
| Altura da linha | 1,2 a 2,0 (múltiplo do tamanho), passo 0,1, padrão 1,6 | Padrão próximo do atual (28/17) | n |
| Margens laterais | 8 a 48 dp, passo 4, padrão 16, aplicada nos dois lados do texto do editor | O Bear chama de largura da linha; aqui é a margem | n |
| Restaurar padrões (Tipografia) | Volta fonte, tamanho, altura e margens aos padrões | Igual ao Bear | n |
| Como os valores aparecem (Tipografia) | Tamanho e margens como número inteiro ("17", "16"); altura da linha com uma casa decimal e vírgula ("1,6") | Formato brasileiro; trazido ao spec após a validação (lacuna de precisão) | n |
| Temas | Um único tema em uso; tocar no cartão escolhe o tema; o app não segue o modo claro/escuro do Android; padrão Papel | Decisão do usuário (2026-11-20), substitui os botões ☀/☾ e o "segue o tema do sistema" | y |
| Cores dos temas novos | Ardósia: fundo `#1E2A2A`, texto `#E3ECEA`, destaque `#9ED8CF`; Alto contraste: fundo `#FFFFFF`, texto `#000000`, destaque `#1C3FBF` (como no canvas, tela F) | Design aprovado | n |
| Privacidade: rebloquear depois de | Opções "Imediatamente" (padrão, comportamento atual), "1 minuto", "5 minutos", "15 minutos"; conta a partir de sair da nota ou de o app ir para segundo plano | Bear tem "Bloquear notas depois" (foto 17) | n |
| Valor salvo inválido ou de versão antiga | Ignorado; vale o padrão daquela opção | Não pode impedir o app de abrir | n |

**Open questions:** none - all resolved or logged above.

---

## User Stories

### P1: Abrir as Configurações ⭐ MVP

**User Story**: Como usuário, quero abrir as Configurações pela gaveta e navegar entre as seções.

**Why P1**: Porta de entrada de tudo.

**Acceptance Criteria**:

1. The gaveta SHALL mostrar no rodapé, à direita, um botão circular de ajustes com a descrição "Configurações".
2. WHEN o usuário toca nele THEN o app SHALL abrir a tela "Configurações" com os itens "Geral", "Tipografia", "Temas" e "Privacidade", nesta ordem.
3. WHEN o usuário toca num item THEN o app SHALL abrir a subtela com o título do item, um botão voltar ("Voltar") e um botão fechar ("Fechar").
4. WHEN o usuário toca em "Voltar" numa subtela THEN o app SHALL voltar para "Configurações".
5. WHEN o usuário toca em "Fechar" THEN o app SHALL voltar para a lista de notas.
6. The app SHALL guardar cada opção no aparelho e mantê-la depois de fechar e abrir o app.
7. IF um valor guardado é inválido THEN o app SHALL usar o padrão daquela opção.

**Independent Test**: Abrir pela gaveta, entrar em Geral, voltar, entrar em Temas, fechar e ver a lista.

---

### P2: Localizar configurações

**User Story**: Como usuário, quero buscar uma configuração pelo nome em vez de procurar seção por seção (pedido de 2026-12-05, inspirado no "Localizar configurações" do Obsidian).

**Why P2**: As seções já cobrem tudo; a busca encurta o caminho.

**Acceptance Criteria**:

1. The tela "Configurações" SHALL mostrar, acima das seções, um campo com a lupa e o texto "Localizar configurações...", com "Limpar" (✕) enquanto houver texto.
2. WHEN o usuário digita THEN as seções SHALL dar lugar às configurações achadas, cada uma com o nome e, embaixo, onde fica ("Geral › Editor"). A busca ignora acentos e maiúsculas; primeiro vêm as que têm o texto no nome, depois as que o têm numa opção (ex.: "Literata"), no grupo ou na seção, cada parte na ordem das telas.
3. IF nada é achado THEN a tela SHALL mostrar "Nenhuma configuração encontrada".
4. WHEN o usuário toca num resultado THEN o app SHALL abrir a seção dele no topo, parar um instante (400 ms), rolar até a configuração e destacá-la na cor de destaque por um instante; voltar mostra "Configurações" com a busca vazia (ajustes do usuário em 2026-12-05).
5. The nome de cada configuração SHALL ser o mesmo na tela e na busca (uma constante só para os dois).

**Independent Test**: Buscar "numeros", tocar em "Mostrar números das linhas" e ver a linha destacada em Geral.

---

### P1: Geral — ícone de título e novas notas ⭐ MVP

**User Story**: Como usuário, quero escolher o ícone de título e se a nota nova começa como título.

**Why P1**: Pedido direto; o ícone já está pronto no código.

**Acceptance Criteria**:

1. The tela Geral SHALL mostrar "Ícone de título" com os 8 estilos (Atual, Barras finas, H1, H₁, #, T, Etiqueta H1, ¶), cada um com o desenho do ícone, e o escolhido marcado; padrão "Barras finas".
2. WHEN o usuário escolhe um estilo THEN o editor SHALL passar a mostrar esse estilo na primeira linha.
3. The tela Geral SHALL mostrar "Criar novas notas com" com as opções "Texto" (padrão) e "Título 1".
4. WHILE "Título 1" está escolhido uma nota nova SHALL começar com o texto `# ` e o cursor depois dele.
5. IF a pessoa sai de uma nota nova que só tem `# ` THEN o app SHALL tratá-la como vazia e não deixar arquivo.

**Independent Test**: Escolher "H1" e "Título 1"; criar uma nota e ver `# ` e o ícone H1.

---

### P1: Geral — opções do editor e da lista ⭐ MVP

**User Story**: Como usuário, quero ocultar o markdown, ter sugestões de tags, datas ISO e tarefas concluídas no fim.

**Why P1**: Escolhidos pelo usuário para esta rodada.

**Acceptance Criteria**:

1. The tela Geral SHALL mostrar as chaves "Ocultar markdown" (padrão ligada), "Autocompletar tags" (padrão ligada), "Usar datas ISO 8601" (padrão desligada) e "Mover tarefas concluídas para o fim" (padrão desligada).
2. WHILE "Ocultar markdown" está ligada o editor SHALL desenhar os símbolos `**`, `_`, `*`, `~~`, `==`, `<u>`, `</u>` e `` ` `` sem cor e sem largura em toda marcação que não contém o cursor, e o `#` de título em toda linha sem o cursor.
3. WHILE "Ocultar markdown" está ligada o arquivo SHALL continuar com todos os símbolos (só o desenho muda).
4. WHILE "Autocompletar tags" está ligada e o cursor está num termo do editor que começa com `#` seguido de ao menos uma letra, a barra acima do teclado SHALL mostrar as tags existentes que começam com o digitado.
5. WHEN o usuário toca numa sugestão de tag no editor THEN o editor SHALL completar o termo com a tag e um espaço.
6. WHILE "Autocompletar tags" está desligada o editor SHALL não mostrar sugestões de tag.
7. WHILE "Usar datas ISO 8601" está ligada a lista SHALL mostrar a data de modificação no formato `AAAA-MM-DD` (ex.: `2026-11-19`) em vez da data relativa.
8. WHILE "Mover tarefas concluídas para o fim" está ligada, WHEN o usuário marca uma tarefa THEN o editor SHALL mover essa linha para o fim do bloco contínuo de linhas de tarefa onde ela está.
9. WHEN o usuário desmarca uma tarefa THEN o editor SHALL não mover a linha.

**Independent Test**: Ligar cada chave e ver o efeito: símbolos somem fora da linha atual; `#id` sugere `#ideias`; datas viram `2026-11-19`; marcar a 1ª tarefa de 3 a leva para o fim.

---

### P1: Tipografia ⭐ MVP

**User Story**: Como usuário, quero ajustar fonte, tamanho, altura da linha e margens do texto das notas.

**Why P1**: Escolhido pelo usuário para esta rodada.

**Acceptance Criteria**:

1. The tela Tipografia SHALL mostrar "Fonte do texto" com Literata (padrão), Inter, Sans do sistema, Serifa do sistema e Mono do sistema, cada nome escrito na própria fonte. Desde 2026-12-05 (pedido do usuário) é um botão com a fonte em uso (na própria fonte) e ⇕, que abre a lista, como "Idioma".
2. The tela Tipografia SHALL mostrar "Tamanho da fonte" (12 a 24, passo 1, padrão 17), "Altura da linha" (1,2 a 2,0, passo 0,1, padrão 1,6) e "Margens laterais" (8 a 48 dp, passo 4, padrão 16), cada um com o valor atual e botões − e + que param nos limites.
3. The tela Tipografia SHALL mostrar uma prévia de texto que muda na hora com cada ajuste.
4. WHEN um ajuste muda THEN o editor e a nota aberta da lixeira SHALL usar a nova fonte, tamanho, altura da linha e margem.
5. WHEN o usuário toca em "Restaurar padrões" THEN o app SHALL voltar fonte, tamanho, altura e margens aos padrões.

**Independent Test**: Escolher Inter, tamanho 20, altura 1,8, margem 32; abrir uma nota e ver o texto maior e espaçado; restaurar.

---

### P1: Temas ⭐ MVP

**User Story**: Como usuário, quero tocar num tema e o app inteiro passar a usá-lo.

**Why P1**: Os temas já estão desenhados; escolhido pelo usuário.

**Acceptance Criteria**:

1. The tela Temas SHALL mostrar os cartões Papel, Noite, Ardósia e Alto contraste, cada um com uma prévia de texto nas cores do tema, sem botões nem textos sobre modo claro ou escuro.
2. The tela Temas SHALL marcar o cartão do tema em uso (padrão Papel).
3. WHEN o usuário toca num cartão THEN o app SHALL passar a usar esse tema.
4. The app SHALL usar o tema escolhido independentemente do modo claro ou escuro do Android.
5. The app SHALL aplicar o tema escolhido em todas as telas, inclusive o editor, sem reiniciar.

**Independent Test**: Tocar em Ardósia e ver o fundo `#1E2A2A` em todas as telas, com o Android no modo claro ou no escuro.

---

### P1: Privacidade ⭐ MVP

**User Story**: Como usuário, quero escolher quanto tempo uma nota desbloqueada fica aberta antes de bloquear de novo.

**Why P1**: Escolhido pelo usuário para esta rodada.

**Acceptance Criteria**:

1. The tela Privacidade SHALL mostrar "Bloquear notas depois de" com "Imediatamente" (padrão), "1 minuto", "5 minutos" e "15 minutos". Desde 2026-12-05 (pedido do usuário) é um botão com a opção em uso e ⇕, que abre a lista, como "Idioma".
2. WHILE "Imediatamente" está escolhido o app SHALL rebloquear como hoje: ao sair da nota ou quando o app vai para segundo plano.
3. WHILE um tempo está escolhido, WHEN o usuário sai da nota ou o app vai para segundo plano THEN a nota SHALL continuar desbloqueada até esse tempo passar, e depois exigir a autenticação.
4. IF o tempo passa com a nota aberta na tela THEN o app SHALL não fechar a nota; a regra vale ao sair e voltar.

**Independent Test**: Escolher "1 minuto"; abrir uma nota bloqueada, sair e reabrir antes de 1 minuto (sem pedir) e depois de 1 minuto (pede).

---

## Edge Cases

- WHEN o modo claro/escuro do Android muda com o app aberto THEN o app SHALL manter o tema escolhido.
- WHEN "Ocultar markdown" está ligada e o cursor sai de uma marcação THEN os símbolos dela SHALL sumir e os da marcação onde o cursor entrou SHALL aparecer.
- IF uma tarefa marcada já é a última do bloco THEN o editor SHALL não mover nada.
- WHEN o tamanho da fonte está em 24 THEN o botão + SHALL ficar desabilitado (e − em 12); o mesmo vale nos limites dos outros ajustes.
- IF não existe nenhuma tag nas notas THEN o autocompletar SHALL não mostrar a barra de sugestões.

---

## Requirement Traceability

| Requirement ID | Story | Phase | Status |
| -------------- | ----- | ----- | ------ |
| CFG-01 | P1: Abrir — gaveta, lista, subtelas, voltar/fechar (AC 1–5) | Execute | Verified |
| CFG-02 | P1: Abrir — guardar e valores inválidos (AC 6, 7) | Execute | Verified |
| GER-01 | P1: Geral — ícone de título (AC 1, 2) | Execute | Verified |
| GER-02 | P1: Geral — criar novas notas com (AC 3–5) | Execute | Verified |
| GER-03 | P1: Geral — ocultar markdown (opções AC 1–3 + edge case) | Execute | Verified |
| GER-04 | P1: Geral — autocompletar tags (opções AC 4–6 + edge case) | Execute | Verified |
| GER-05 | P1: Geral — datas ISO (opções AC 7) | Execute | Verified |
| GER-06 | P1: Geral — tarefas concluídas para o fim (opções AC 8, 9 + edge case) | Execute | Verified |
| TIP-01 | P1: Tipografia (AC 1–5 + edge case) | Execute | Verified |
| TEMA-02 | P1: Temas (AC 1–5 + edge case) | Execute | Verified |
| PRIV-01 | P1: Privacidade (AC 1–4) | Execute | Verified |
| CFG-03 | P2: Localizar configurações (AC 1–5) | Execute | Implemented |

**Coverage:** 12 total, 12 mapped to tasks, 0 unmapped

---

## Success Criteria

- [ ] Com tudo no padrão, nenhuma tela muda em relação à versão atual além das margens e da altura da linha definidas nos padrões.
- [ ] Cada opção muda o app na hora e sobrevive a fechar e abrir o app.
- [ ] As telas seguem as fotos 7, 8, 10, 14, 15 e 17 e os quadros E, F e G do canvas.
