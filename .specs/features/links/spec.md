# Links entre Notas — Specification

## Problem Statement

Hoje as notas são ilhas: para ir de uma nota a outra o usuário volta à lista e procura. Ele quer ligar notas com `[[Título]]`, como no Obsidian e no Bear: o link aparece destacado no texto, tocar abre a nota, e escrever `[[` ajuda a escolher a nota. O `.md` continua puro e compatível com o Obsidian; os links não quebram quando o título de uma nota muda.

## Goals

- [ ] Escrever `[[Título]]` ou `[[Título|texto]]` numa nota e vê-lo como link roxo; tocar abre a nota citada, ou cria a nota se ela não existe.
- [ ] Inserir um link em no máximo 3 toques: digitar `[[`, tocar na sugestão (a nota certa aparece entre as 5 primeiras ao digitar até 3 letras do título).
- [ ] Renomear uma nota (mudar o título) não deixa nenhum `[[…]]` quebrado nas outras notas.
- [ ] Ver na nota quais outras notas a citam ("Citada por").
- [ ] A prévia da lista mostra o texto do link em roxo, sem colchetes.

## Out of Scope

| Feature | Reason |
| ------- | ------ |
| Links para título de seção `[[Nota#Seção]]` e para bloco `[[Nota^id]]` | Não pedido; o texto inteiro vira o nome da nota procurada (e, não existindo, o link fica quebrado) |
| Embed de nota `![[Nota]]` | Continua texto comum (mesma regra de `![[…]]` dos anexos, AD-007) |
| Links `[texto](Nota.md)` em markdown padrão para outra nota | Só `[[…]]` é link de nota |
| Grafo de notas | Não pedido |
| Links no PDF, no texto copiado e no Compartilhar | Essas saídas continuam com o texto como está |
| Resolver `[[…]]` para nota na lixeira | A nota na lixeira conta como inexistente |
| Atualizar links quando a nota é apagada | Link vira quebrado, como no Obsidian |

---

## Assumptions & Open Questions

| Assumption / decision | Chosen default | Rationale | Confirmed? |
| --------------------- | -------------- | --------- | ---------- |
| Sintaxe | `[[alvo]]` e `[[alvo|texto]]`. O alvo e o texto não têm `[`, `]` nem quebra de linha; o alvo não tem `\|` e não é só espaços; o texto não é vazio. Espaços nas pontas do alvo e do texto são ignorados | Compatível com o Obsidian | y (alias) |
| Como o alvo acha a nota | O alvo é transformado por `baseFileName` e comparado, sem diferenciar maiúsculas, com o nome do arquivo sem `.md` das notas fora da lixeira. Vale também para `Nota 2` (nota com sufixo de nome repetido) | O nome do arquivo já é o título sanitizado (`NoteRepository.save`), então `[[Título com : dois pontos]]` acha `Título com - dois pontos.md` | n |
| Onde não há link | Dentro de code span, de bloco de código, depois de `!` (`![[…]]`) ou com `\` antes do primeiro `[` | Mesma regra de tags e anexos | n |
| Link quebrado | Aparece em roxo com sublinhado tracejado (o link que acha a nota, em roxo liso). Tocar abre uma nota nova com o alvo como título (primeira linha), que fica salva ao sair como qualquer nota nova | Escolha do usuário (cria a nota) | y |
| Abrir o link | Tocar no texto do link abre a nota citada no editor, empilhada: Voltar retorna à nota de origem, que é salva antes. Link de uma nota para ela mesma: o toque não faz nada. Nota bloqueada: passa pelo desbloqueio de sempre | Como abrir da lista; Voltar volta | n |
| Toque no link × cursor | Um toque no texto do link abre a nota (não põe o cursor). Para editar o link, toque ao lado dele ou use toque longo, que seleciona/põe o cursor como no texto comum | Mesmo comportamento do toque no anexo | n |
| Marcas do link | `[[`, `]]` e o `alvo\|` do alias ficam escondidos; aparecem (cursor dentro ou encostado no link) como nas demais marcas de markdown, só sob o cursor | Mesma regra de "Markup" já em uso | n |
| Cor do link | Roxo no estilo do Obsidian, uma cor `link` em cada tema, com contraste mínimo de 4,5:1 sobre o fundo do tema | Pedido do usuário (cor do Obsidian); tema único (AD-005) | y |
| Sugestões ao digitar `[[` | Enquanto há `[[` aberto na linha do cursor (sem `]]` depois), mostrar até 5 notas fora da lixeira, sem a própria nota, cujo nome contém o que foi digitado (sem diferenciar maiúsculas e acentos); sem nada digitado, as 5 mais recentes (por modificação); ordem: nome começa com o digitado, depois as demais, cada grupo da mais recente à mais antiga. Tocar insere `[[Nome]]` no lugar do trecho aberto e põe o cursor depois de `]]` | Mesma mecânica das sugestões de tag | y |
| Notas arquivadas e bloqueadas nas sugestões | Aparecem como as demais | Arquivar e bloquear não escondem o título | n |
| Atualizar links ao renomear | Quando o salvamento muda o nome do arquivo de `Velho.md` para `Novo.md`, todo `[[…]]` cujo alvo resolve para `Velho` passa a apontar para `Novo` (o texto do alias é mantido; sem alias o link passa a mostrar `Novo`). Vale para todas as notas, inclusive bloqueadas, arquivadas, na lixeira e a própria nota que se cita | Escolha do usuário; nenhum link quebra | y |
| Notas reescritas na renomeação | Só os `.md` que tinham algum link a atualizar são gravados, mantendo a data de modificação original, para não mudarem de posição na lista | Reescrever não deve embaralhar a ordenação | n |
| Falha ao reescrever outra nota | A renomeação da nota editada vale; as outras notas que puderam ser gravadas são atualizadas; as que falharam ficam com o link antigo, sem mensagem | Melhor esforço, sem travar a edição | n |
| "Citada por" | Folha de informações da nota ganha a seção "Citada por" com os títulos das notas fora da lixeira que citam esta (inclusive bloqueadas, só o título); tocar abre a nota. Sem citações: a seção não aparece | Escolha do usuário (backlinks); mesma regra de título aparecendo na lista | y |
| Prévia da lista | `[[Título]]` vira `Título` e `[[Título\|texto]]` vira `texto`, em roxo; links quebrados e com acento seguem a mesma regra. Nota bloqueada continua mostrando "Nota bloqueada" | Pedido do usuário (prévia com cor) | y |
| Busca | A busca compara o texto com os links já sem colchetes (`plainBodyOf`) | Mesmo texto da prévia | n |
| Título da nota com `[[…]]` | `titleOf` não muda; um título com colchetes vira nome de arquivo com colchetes, sem tratamento especial | Caso raro, fora do pedido | n |
| Backup, restaurar, importar | Sem mudança: os `[[…]]` são texto do `.md` | Nada a fazer | n |

**Open questions:** none - all resolved or logged above (required before the spec is confirmed).

---

## User Stories

### P1: Ver e abrir links ⭐ MVP

**User Story**: Como quem escreve notas, quero que `[[Título]]` apareça como link e que tocar nele abra a nota, para navegar entre ideias ligadas.

**Why P1**: É o núcleo da funcionalidade.

**Acceptance Criteria**:

1. WHILE o texto tem `[[Plano]]` e existe a nota `Plano.md` o editor SHALL mostrar `Plano` em roxo, sem os colchetes, quando o cursor não está no link.
2. WHILE o texto tem `[[Plano|meu plano]]` o editor SHALL mostrar `meu plano` em roxo, sem `[[`, `Plano|` e `]]`, quando o cursor não está no link.
3. WHILE o cursor está dentro do link ou encostado nele o editor SHALL mostrar o texto completo `[[…]]`, com o conteúdo em roxo.
4. WHILE o alvo do link não acha nenhuma nota o editor SHALL mostrar o link em roxo com sublinhado tracejado.
5. WHEN o usuário toca no texto de um link que acha a nota `Plano.md` THEN o app SHALL salvar a nota atual e abrir `Plano.md` no editor, com Voltar retornando à nota de origem.
6. WHEN o usuário toca num link quebrado com alvo `Ideia nova` THEN o app SHALL abrir uma nota nova cuja primeira linha é `Ideia nova`.
7. WHEN o usuário toca num link para a própria nota THEN o editor SHALL não navegar.
8. WHEN o usuário toca num link para uma nota bloqueada THEN o app SHALL abrir a nota pelo desbloqueio de sempre.
9. The editor SHALL não tratar como link o `[[…]]` que está dentro de code span, dentro de bloco de código, depois de `!` ou depois de `\`.
10. The editor SHALL resolver o alvo comparando `baseFileName(alvo)` com o nome do arquivo sem `.md`, sem diferenciar maiúsculas, entre as notas fora da lixeira.
11. IF o texto tem `[[]]`, `[[ ]]`, `[[a|]]`, `[[a|b|c]]` ou `[[a` sem fechar na mesma linha THEN o editor SHALL mostrar o trecho como texto comum.

**Independent Test**: Escrever `[[Plano]]` numa nota e tocar: a nota `Plano` abre (ou nasce vazia com título `Plano`); Voltar traz a primeira nota de volta.

---

### P1: Inserir link com sugestões ⭐ MVP

**User Story**: Como quem escreve, quero que `[[` me mostre as minhas notas, para ligar sem decorar o título.

**Why P1**: Sem isso o usuário teria que digitar o título exato de cabeça.

**Acceptance Criteria**:

1. WHEN o usuário digita `[[` numa linha THEN o editor SHALL mostrar a lista de sugestões com as 5 notas mais recentes fora da lixeira, sem a nota atual.
2. WHILE há `[[` aberto na linha do cursor, WHEN o usuário digita `pla` THEN o editor SHALL listar até 5 notas cujo nome contém `pla`, sem diferenciar maiúsculas e acentos, as que começam por `pla` primeiro e cada grupo da mais recente à mais antiga.
3. WHEN o usuário toca numa sugestão `Plano` THEN o editor SHALL trocar o trecho aberto `[[pla` por `[[Plano]]` e pôr o cursor depois de `]]`.
4. WHEN o usuário digita `]]` ou apaga o `[[` THEN o editor SHALL fechar a lista de sugestões.
5. IF nenhuma nota contém o que foi digitado THEN o editor SHALL não mostrar lista de sugestões.
6. The editor SHALL não oferecer sugestões dentro de code span nem de bloco de código.

**Independent Test**: Digitar `[[pl` numa nota com uma nota `Plano`: a sugestão aparece; tocar nela deixa `[[Plano]]` no texto.

---

### P1: Renomear uma nota sem quebrar links ⭐ MVP

**User Story**: Como quem reorganiza notas, quero mudar o título de uma nota sem quebrar os links que apontam para ela.

**Why P1**: Como o nome do arquivo segue o título, sem isso renomear quebraria os links em silêncio.

**Acceptance Criteria**:

1. WHEN o salvamento renomeia `Velho.md` para `Novo.md` THEN o app SHALL trocar, em todo `[[…]]` de outras notas cujo alvo resolve para `Velho`, o alvo por `Novo`.
2. WHEN o link atualizado tinha alias, como `[[Velho|meu texto]]`, THEN o app SHALL deixar `[[Novo|meu texto]]`.
3. WHEN o link atualizado não tinha alias, como `[[Velho]]`, THEN o app SHALL deixar `[[Novo]]`.
4. WHEN a nota que está sendo renomeada cita a si mesma THEN o app SHALL atualizar esse link no texto salvo também.
5. WHEN a renomeação atualiza links THEN o app SHALL atualizar também as notas bloqueadas, arquivadas e na lixeira que tenham esses links.
6. WHEN a renomeação reescreve uma nota THEN o app SHALL manter a data de modificação original dessa nota.
7. WHEN a renomeação não encontra nenhum link a atualizar THEN o app SHALL não gravar nenhuma outra nota.
8. IF a gravação de uma nota que cita falha THEN o app SHALL concluir a renomeação, atualizar as demais notas e deixar essa nota com o link antigo.
9. WHEN o novo nome termina com sufixo de repetição, como `Plano 2.md`, THEN o app SHALL apontar os links para `Plano 2` e não mexer em links que apontam para outra nota `Plano`.
10. The app SHALL não alterar links que não resolvem para o nome antigo.

**Independent Test**: Nota A com `[[B]]`; renomear B para `C`: A passa a ter `[[C]]` e B não sobe na lista.

---

### P2: Citada por

**User Story**: Como quem escreve, quero ver quais notas citam a que estou lendo, para achar o contexto.

**Why P2**: Útil, mas o fluxo principal funciona sem.

**Acceptance Criteria**:

1. WHEN o usuário abre as informações de uma nota citada por outras notas THEN a folha SHALL mostrar a seção "Citada por" com o título de cada nota fora da lixeira que a cita, da mais recente à mais antiga.
2. WHEN o usuário toca num título da seção "Citada por" THEN o app SHALL abrir essa nota.
3. WHILE nenhuma nota cita a nota aberta a folha SHALL não mostrar a seção "Citada por".
4. The seção "Citada por" SHALL listar cada nota uma só vez, mesmo com vários links para a nota aberta, e SHALL não listar a própria nota.

**Independent Test**: A cita `[[B]]`; abrir B → informações: "Citada por: A".

---

### P2: Links na prévia da lista

**User Story**: Como quem olha a lista, quero ver os links da nota destacados na prévia, para reconhecer notas conectadas.

**Why P2**: Acabamento; o editor funciona sem.

**Acceptance Criteria**:

1. WHEN uma nota tem `[[Plano]]` no corpo THEN a prévia da lista SHALL mostrar `Plano` em roxo, sem colchetes.
2. WHEN uma nota tem `[[Plano|meu plano]]` no corpo THEN a prévia da lista SHALL mostrar `meu plano` em roxo, sem `Plano|`.
3. WHILE uma nota está bloqueada a lista SHALL mostrar "Nota bloqueada" no lugar da prévia.
4. WHEN o usuário busca por `meu plano` THEN a busca SHALL achar a nota que tem `[[Plano|meu plano]]`.
5. WHEN o usuário busca por `[[` THEN a busca SHALL não achar nota só por causa de colchetes de link.

**Independent Test**: Nota com `Veja [[Plano]]` no corpo: a prévia da lista mostra "Veja Plano" com "Plano" em roxo.

---

## Edge Cases

- IF o alvo tem caracteres proibidos em nome de arquivo (`[[A: b]]`) THEN o app SHALL resolver pelo nome sanitizado (`A- b`).
- WHEN um link quebrado vira nota nova e o usuário sai sem digitar nada além do título THEN o app SHALL manter a nota (o título é conteúdo).
- IF o link atualizado fica numa nota aberta no editor durante a renomeação THEN o app SHALL não perder o que o usuário digitou nela.

---

## Requirement Traceability

| Requirement ID | Story | Phase | Status |
| -------------- | ----- | ----- | ------ |
| LINK-01 | P1: Ver e abrir links | - | Pending |
| LINK-02 | P1: Inserir link com sugestões | - | Pending |
| LINK-03 | P1: Renomear uma nota sem quebrar links | - | Pending |
| LINK-04 | P2: Citada por | - | Pending |
| LINK-05 | P2: Links na prévia da lista | - | Pending |

**Coverage:** 5 total, 0 mapped to tasks, 5 unmapped ⚠️

---

## Success Criteria

- [ ] Do editor, `[[` + 3 letras + 1 toque insere um link para a nota certa.
- [ ] Renomear uma nota citada por N outras notas deixa 0 links quebrados e não muda a ordem da lista.
- [ ] Um `.md` com `[[Título]]` abre no Obsidian mostrando o mesmo link.
