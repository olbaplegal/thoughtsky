# Editor e Categorias (v1.1) — Specification

## Problem Statement

A v1 funciona, mas fugiu das referências do Bear que o usuário enviou (capturas do Bear para iOS, `~/dmp/bear.zip`). Ficaram diferentes o editor (topo, indicador de linha e barra inferior), as transições entre telas (fade em vez de deslizar) e a gaveta, que tem 3 categorias em vez das 7 da foto. Esta rodada aproxima essas três partes das fotos e cria o que as categorias novas exigem: fixar e bloquear notas.

## Goals

- [ ] O editor reproduz a estrutura da foto 9: topo com voltar e a pílula (i) ⋮, o ícone de título fixo na primeira linha e a barra com desfazer, refazer, #, teclado, formatação e BIU.
- [ ] Toda navegação entre telas desliza; nenhuma tela entra ou sai com fade.
- [ ] A gaveta mostra Notas, Sem tag, Tarefas, Hoje, Bloqueadas, Fixado e Lixeira, todas funcionando.

## Out of Scope

| Feature | Reason |
| ------- | ------ |
| Ações do (i) e do ⋮ no editor | Decisão do usuário: só o visual nesta rodada |
| Criptografia de notas bloqueadas | Quebraria a leitura no Obsidian (AD-001); o bloqueio é só no app |
| Botão de ordenar (⇕) e o de nuvem/sincronização da gaveta | Sem comportamento definido; rodada futura |
| Busca | Funcionalidade própria |
| Exportar, copiar como, histórico de navegação | Menu completo é rodada futura |
| Revisão visual das outras telas (lista, lixeira) | O usuário citou editor, transições e categorias; outras diferenças entram depois |

---

## Assumptions & Open Questions

| Assumption / decision | Chosen default | Rationale | Confirmed? |
| --------------------- | -------------- | --------- | ---------- |
| Fixar e bloquear nesta rodada | Implementar os dois | Decisão do usuário | y |
| Onde guardar fixada/bloqueada | Arquivo oculto `Documents/Thoughtsky/.thoughtsky.json`, chaveado pelo nome do arquivo | Decisão do usuário; mantém os `.md` limpos e o Syncthing leva junto | y |
| Botões de formatação | O ícone de documento abre o painel de blocos e o BIU abre o painel de estilos | Decisão do usuário | y |
| (i) e ⋮ no topo do editor | Só visual; o toque mostra "Em breve" | Decisão do usuário (só o visual) | n |
| Onde fixar, bloquear e mandar para a lixeira | Deslizar a nota para a esquerda revela Fixar e Lixeira (como no design B); o toque longo abre um menu com Fixar/Desafixar, Bloquear/Desbloquear e Mover para lixeira | O ⋮ do editor ficou só visual, então as ações vão para a lista | n |
| Bloqueio | Pede a biometria ou o PIN do celular (BiometricPrompt com credencial do aparelho); o `.md` não é criptografado | Criptografia quebraria o Obsidian | n |
| Quando a nota volta a bloquear | Ao sair da nota ou quando o app vai para segundo plano | Simples e seguro; o Bear usa um tempo configurável, que fica para depois | n |
| Celular sem biometria nem PIN | "Bloquear" mostra "Configure um bloqueio de tela no Android para bloquear notas." e não bloqueia | Sem credencial não há como proteger | n |
| Tarefas | Notas com ao menos uma tarefa aberta (`- [ ] `) | Igual ao Bear | n |
| Hoje | Notas modificadas no dia atual (fuso do celular) | Igual ao Bear | n |
| Fixadas na lista | Aparecem no topo de qualquer lista, com o ícone de alfinete, ordenadas por data entre si | Igual ao Bear | n |
| Ícone de título | Fixo à esquerda da primeira linha da nota (o título), sempre visível; estilo padrão "Barras finas" (opção B do canvas): traço fino com barra longa em cima, duas barras curtas embaixo e o "1" ao lado, em cinza; não aparece nas outras linhas; tocar abre o painel de blocos | Decisão do usuário (2026-11-19), escolhida entre 8 opções desenhadas no canvas | y |
| Outros estilos do ícone | O código guarda os 8 estilos do canvas (Atual, Barras finas, H1, H₁, #, T, etiqueta H1, ¶) para a futura personalização nas Configurações; nesta versão não há tela de escolha e vale sempre o padrão | Decisão do usuário (2026-11-19) | y |
| Painel de blocos | Título 1, Título 2, Título 3, Lista, Lista numerada, Tarefa, Citação, Bloco de código, Linha divisória, Link. "Linha divisória" põe uma linha em branco antes de `---` quando a linha anterior tem texto; "Link" com seleção usa a seleção como texto do link e seleciona `url` | Formatações de bloco do markdown; sem a linha em branco o Obsidian leria o texto acima de `---` como título (setext) | n |
| Painel de estilos (BIU) | Negrito `**`, Itálico `_`, Sublinhado `<u></u>`, Riscado `~~`, Código `` ` ``, Marca-texto `==` | O sublinhado e o marca-texto usam a sintaxe que o Obsidian exibe | n |
| Desfazer/refazer | Histórico da edição da nota aberta, até 100 passos; zera ao fechar a nota | O padrão de editores | n |
| Transição | Abrir uma tela desliza da direita (300 ms) e voltar desliza para a direita; a gaveta não muda | "Deslizamento ou pop, nada de fade" | n |
| `.thoughtsky.json` corrompido ou ausente | Tratado como vazio (nada fixado nem bloqueado) e reescrito na próxima mudança | Não pode impedir o app de abrir | n |
| Nota renomeada ou na lixeira | O registro em `.thoughtsky.json` acompanha o novo nome; ao apagar para sempre, o registro sai | Fixar/bloquear não pode se perder ao mudar o título | n |

**Open questions:** none - all resolved or logged above.

---

## User Stories

### P1: Transições deslizantes ⭐ MVP

**User Story**: Como usuário, quero que as telas deslizem ao abrir e voltar, para a navegação ter a sensação do Bear.

**Why P1**: Pedido direto; o fade atual incomoda.

**Acceptance Criteria**:

1. WHEN uma tela nova é aberta THEN o app SHALL fazê-la entrar deslizando da direita para a esquerda em 300 ms.
2. WHEN o usuário volta THEN o app SHALL fazer a tela atual sair deslizando para a direita em 300 ms, revelando a anterior.
3. The app SHALL não usar animação de fade (mudança de opacidade) em nenhuma transição entre telas.

**Independent Test**: Abrir uma nota e voltar; ver as telas deslizarem, sem esmaecer.

---

### P1: Categorias da gaveta ⭐ MVP

**User Story**: Como usuário, quero as categorias Tarefas, Hoje, Bloqueadas e Fixado na gaveta, como no Bear.

**Why P1**: Pedido direto (foto 5).

**Acceptance Criteria**:

1. WHEN o usuário abre a gaveta THEN o app SHALL mostrar, nesta ordem, "Notas" e dentro dele "Sem tag", "Tarefas", "Hoje", "Bloqueadas" e "Fixado"; depois "Lixeira"; depois as tags.
2. WHEN o usuário toca na seta de "Notas" THEN o app SHALL recolher ou expandir as 5 subcategorias.
3. WHEN o usuário toca em "Tarefas" THEN o app SHALL listar só as notas com ao menos uma linha `- [ ] `.
4. WHEN o usuário toca em "Hoje" THEN o app SHALL listar só as notas cuja data de modificação é o dia atual.
5. WHEN o usuário toca em "Bloqueadas" THEN o app SHALL listar só as notas bloqueadas.
6. WHEN o usuário toca em "Fixado" THEN o app SHALL listar só as notas fixadas.
7. The app SHALL usar os ícones da foto 5: bandeja (Sem tag), quadrado (Tarefas), calendário (Hoje), cadeado (Bloqueadas) e alfinete (Fixado).

**Independent Test**: Criar notas com tarefa aberta, fixada e bloqueada e conferir cada categoria.

---

### P1: Fixar notas ⭐ MVP

**User Story**: Como usuário, quero fixar notas importantes no topo.

**Why P1**: A categoria "Fixado" depende disso.

**Acceptance Criteria**:

1. WHEN o usuário desliza uma nota para a esquerda THEN o app SHALL revelar os botões "Fixar" e "Lixeira".
2. WHEN o usuário toca em "Fixar" THEN o app SHALL gravar a nota como fixada em `.thoughtsky.json`.
3. WHEN uma nota está fixada THEN a lista SHALL mostrá-la acima das não fixadas, com o ícone de alfinete ao lado da data.
4. WHEN o usuário toca em "Desafixar" numa nota fixada THEN o app SHALL removê-la de `.thoughtsky.json` e devolvê-la à ordem por data.
5. WHEN uma nota fixada é renomeada pela mudança de título THEN o app SHALL manter a nota fixada com o novo nome em `.thoughtsky.json`.
6. IF `.thoughtsky.json` não existe ou não é JSON válido THEN o app SHALL tratar nenhuma nota como fixada e não mostrar erro.

**Independent Test**: Fixar uma nota antiga, vê-la no topo, mudar o título, conferir que continua fixada; abrir `.thoughtsky.json` e ver o nome.

---

### P1: Bloquear notas ⭐ MVP

**User Story**: Como usuário, quero bloquear notas com a digital ou o PIN, para que ninguém leia pelo app.

**Why P1**: A categoria "Bloqueadas" depende disso.

**Acceptance Criteria**:

1. WHEN o usuário segura o dedo numa nota THEN o app SHALL abrir um menu com "Fixar" ou "Desafixar", "Bloquear" ou "Desbloquear" e "Mover para lixeira".
2. WHEN o usuário escolhe "Bloquear" THEN o app SHALL gravar a nota como bloqueada em `.thoughtsky.json`.
3. WHILE a nota está bloqueada a lista SHALL mostrar o título com um cadeado e, no lugar da prévia, "Nota bloqueada".
4. WHEN o usuário toca numa nota bloqueada THEN o app SHALL pedir a biometria ou o PIN do Android antes de mostrar o texto.
5. IF a autenticação falha ou é cancelada THEN o app SHALL voltar para a lista sem mostrar o texto.
6. WHEN o usuário sai da nota ou o app vai para segundo plano THEN o app SHALL exigir a autenticação de novo para reabrir a nota.
7. WHEN o usuário escolhe "Desbloquear" THEN o app SHALL pedir a autenticação e, se ela der certo, remover o bloqueio em `.thoughtsky.json`.
8. IF o celular não tem biometria nem PIN configurados THEN o app SHALL mostrar "Configure um bloqueio de tela no Android para bloquear notas." e não bloquear.
9. The app SHALL não alterar o conteúdo do `.md` ao bloquear ou desbloquear.

**Independent Test**: Bloquear uma nota, ver "Nota bloqueada" na lista, abrir com a digital, sair e confirmar que pede de novo.

---

### P1: Topo do editor e indicador de linha ⭐ MVP

**User Story**: Como usuário, quero o topo do editor igual ao do Bear, com o indicador do tipo de linha.

**Why P1**: Pedido direto (foto 9).

**Acceptance Criteria**:

1. The editor SHALL mostrar no topo, à esquerda, um botão circular de voltar e, à direita, uma pílula com os botões (i) e ⋮.
2. WHEN o usuário toca em (i) ou ⋮ THEN o app SHALL mostrar a mensagem "Em breve".
3. The editor SHALL mostrar o ícone de título no estilo padrão "Barras finas" (traço fino: barra longa em cima, duas barras curtas embaixo e "1" ao lado) fixo à esquerda da primeira linha da nota, em qualquer posição do cursor.
4. The editor SHALL não mostrar o ícone de título ao lado de nenhuma outra linha.
5. WHEN o usuário toca no ícone de título THEN o editor SHALL abrir o painel de blocos.
6. The editor SHALL começar o texto da segunda linha em diante (e a continuação quebrada da primeira) na mesma reta vertical da borda esquerda do ícone de título; só a primeira linha começa depois do ícone.
7. The app SHALL ter prontos para uso os 8 estilos do ícone de título (Atual, Barras finas, H1, H₁, #, T, etiqueta H1, ¶), cada um cabendo na margem do ícone, com "Barras finas" como padrão.

**Independent Test**: Escrever um título e alguns parágrafos; mover o cursor entre as linhas e ver o ícone de título parado na primeira linha.

---

### P1: Barra do editor igual à foto ⭐ MVP

**User Story**: Como usuário, quero a barra do editor do Bear: desfazer, refazer, #, teclado, formatação e BIU.

**Why P1**: Pedido direto (foto 9).

**Acceptance Criteria**:

1. WHILE o teclado está aberto o editor SHALL mostrar acima dele uma barra em pílula com, da esquerda para a direita: Desfazer, Refazer, # , Esconder teclado, Formatação e BIU.
2. WHEN o usuário toca em Desfazer THEN o editor SHALL voltar o texto para o estado anterior à última edição.
3. WHEN o usuário toca em Refazer THEN o editor SHALL reaplicar a última edição desfeita.
4. WHILE não há o que desfazer (ou refazer) o botão correspondente SHALL aparecer desabilitado.
5. WHEN o usuário toca em # THEN o editor SHALL inserir `#` no cursor.
6. WHEN o usuário toca em Esconder teclado THEN o editor SHALL fechar o teclado.
7. WHEN o usuário toca em Formatação THEN o editor SHALL abrir o painel de blocos com Título 1, Título 2, Título 3, Lista, Lista numerada, Tarefa, Citação, Bloco de código, Linha divisória e Link.
8. WHEN o usuário escolhe um item do painel de blocos THEN o editor SHALL aplicar o marcador na linha atual (`# `, `## `, `### `, `- `, `1. `, `- [ ] `, `> `), envolver a linha em ```` ``` ````, inserir `---` numa linha nova (com uma linha em branco antes quando a linha anterior tem texto, para o Obsidian não tornar esse texto um título) ou inserir `[texto](url)` com `texto` selecionado (com uma seleção, ela vira o texto do link e `url` fica selecionado), e fechar o painel.
9. WHEN o usuário toca em BIU THEN o editor SHALL abrir o painel de estilos com Negrito, Itálico, Sublinhado, Riscado, Código e Marca-texto.
10. WHEN o usuário escolhe um estilo com texto selecionado THEN o editor SHALL envolver a seleção com `**`, `_`, `<u>`/`</u>`, `~~`, `` ` `` ou `==`.
11. WHEN o usuário escolhe um estilo sem seleção THEN o editor SHALL inserir o par de marcadores com o cursor no meio.
12. The editor SHALL exibir em realce discreto `~~riscado~~`, `<u>sublinhado</u>`, `` `código` `` e `==marca-texto==`, com os símbolos na cor de sintaxe.

**Independent Test**: Digitar, desfazer e refazer; aplicar Título 2 pelo painel e Riscado pelo BIU; conferir o markdown no arquivo.

---

## Edge Cases

- WHEN o histórico passa de 100 passos THEN o editor SHALL descartar o passo mais antigo.
- WHEN a nota é fechada e reaberta THEN o editor SHALL começar com o histórico de desfazer vazio.
- IF uma nota fixada vai para a lixeira e é restaurada THEN o app SHALL mantê-la fixada.
- WHEN uma nota é apagada para sempre THEN o app SHALL remover o registro dela de `.thoughtsky.json`.
- IF o `.thoughtsky.json` lista uma nota que não existe mais THEN o app SHALL ignorar esse registro.
- WHEN uma nota é apagada por ficar sem texto ao sair do editor THEN o app SHALL remover o registro dela de `.thoughtsky.json`.
- WHILE uma nota bloqueada está na lixeira a lista da lixeira SHALL mostrar o cadeado e "Nota bloqueada" no lugar da prévia, e abri-la SHALL exigir a mesma autenticação.
- WHILE a autenticação está em andamento o app SHALL não rebloquear notas por ir para segundo plano.
- WHEN o título de uma nota bloqueada e desbloqueada muda THEN o app SHALL manter a nota desbloqueada sob o novo nome até a pessoa sair dela.

---

## Requirement Traceability

| Requirement ID | Story | Phase | Status |
| -------------- | ----- | ----- | ------ |
| NAV-01 | P1: Transições deslizantes (AC 1–3) | Design | Verified |
| CAT-01 | P1: Categorias — gaveta, ordem, ícones, recolher (AC 1, 2, 7) | Design | Verified |
| CAT-02 | P1: Categorias — filtros Tarefas e Hoje (AC 3, 4) | Design | Verified |
| CAT-03 | P1: Categorias — filtros Bloqueadas e Fixado (AC 5, 6) | Design | Verified |
| META-01 | P1: Fixar — `.thoughtsky.json`, renomear, lixeira, apagar, arquivo inválido (Fixar AC 2, 5, 6 + edge cases) | Design | Verified |
| PIN-01 | P1: Fixar — deslizar, topo da lista, alfinete, desafixar (AC 1, 3, 4) | Design | Verified |
| LOCK-01 | P1: Bloquear — menu de toque longo e gravação (AC 1, 2, 9) | Design | Verified |
| LOCK-02 | P1: Bloquear — autenticação, rebloqueio, sem credencial (AC 3–8) | Design | Verified |
| EDTOP-01 | P1: Topo do editor e indicador (AC 1–7) | Design | Implementing |
| BAR-01 | P1: Barra — desfazer/refazer e histórico (AC 2–4 + edge cases) | Design | Verified |
| BAR-02 | P1: Barra — layout, #, teclado (AC 1, 5, 6) | Design | Verified |
| BAR-03 | P1: Barra — painel de blocos (AC 7, 8) | Design | Verified |
| BAR-04 | P1: Barra — painel de estilos e realce (AC 9–12) | Design | Verified |

**Coverage:** 13 total, 13 mapped to tasks, 0 unmapped

---

## Success Criteria

- [ ] Lado a lado com as fotos 5 e 9, a gaveta e o editor têm os mesmos elementos na mesma ordem.
- [ ] Nenhuma transição com fade.
- [ ] Fixar e bloquear sobrevivem a renomear a nota, mandá-la para a lixeira e restaurá-la, e reabrir o app.
