# Busca — Specification

## Problem Statement

Com o número de notas crescendo, achar uma nota só pela lista e pelas tags fica lento. O design aprovado tem uma tela de busca (tela I do canvas), e a foto 2 do Bear mostra a lupa no topo da lista. Esta funcionalidade cria a busca no título e no texto das notas, com filtros e atalhos, respeitando as notas bloqueadas.

## Goals

- [ ] Achar uma nota digitando parte do título ou do texto, sem precisar acertar acentos nem maiúsculas.
- [ ] Ver na hora onde o termo aparece (destacado no título e num trecho do texto).
- [ ] Nunca expor o texto de uma nota bloqueada pela busca.

## Out of Scope

| Feature | Reason |
| ------- | ------ |
| Buscar na lixeira | O Bear também não busca na lixeira; o usuário abre a Lixeira para isso |
| Filtro "Com imagem" do design | O app ainda não tem imagens |
| Histórico de buscas recentes | Não está nas referências; rodada futura |
| Destacar o termo dentro do editor ao abrir a nota | Rodada futura |
| Busca com operadores (OR, aspas, exclusão) | Simplicidade; rodada futura |
| Busca dentro de uma tag a partir da tela da tag | A busca é sempre em todas as notas; o atalho `#tag` cobre esse uso |

---

## Assumptions & Open Questions

| Assumption / decision | Chosen default | Rationale | Confirmed? |
| --------------------- | -------------- | --------- | ---------- |
| Onde abrir a busca | Botão circular de lupa à direita do título na lista (foto 2) | Igual ao Bear | n |
| O que é buscado | Título e texto de todas as notas fora da lixeira | Igual ao Bear | n |
| Comparação | Sem diferenciar maiúsculas nem acentos ("reuniao" acha "Reunião") | Digitação rápida no celular | n |
| Várias palavras | A nota precisa conter todas as palavras, em qualquer ordem e posição | Comportamento comum de busca | n |
| Quando busca | A cada letra digitada | Lista pequena em memória; resposta imediata | n |
| Ordem dos resultados | Fixadas primeiro e, em cada grupo, mais recente primeiro (mesma regra da lista) | Consistência com a lista | n |
| Trecho do resultado | Texto sem markdown (fora o título) começando até 30 caracteres antes da primeira ocorrência, ajustado ao início de uma palavra, com "…" na frente quando cortado; no máximo 200 caracteres (contando o "…"), exibido em até 2 linhas; se o termo só aparece no título (ou com o filtro "Só títulos"), a prévia normal | Mostra o contexto do termo; regra definida no design e trazida ao spec após a validação | n |
| Destaque | Fundo na cor de destaque (preenchimento) atrás de cada ocorrência, no título e no trecho | Tela I do design | n |
| Notas bloqueadas | Só casam pelo título; o resultado mostra o cadeado e "Nota bloqueada" no lugar do trecho; abrir pede a autenticação | Lição L-008: proteção vale em toda tela que lista notas | n |
| Filtros derivados do texto em notas bloqueadas | `#tag`, `@tarefas`, o chip "Tarefas" e as sugestões de `#` consideram tags e tarefas abertas escritas no texto de notas bloqueadas (sem mostrar nem casar o texto), como a gaveta já faz | Decisão do usuário (opção a, 2026-11-19) sobre a lacuna G1 da validação | y |
| Filtros | Chips "Tudo", "Só títulos" e "Tarefas" (notas com tarefa aberta); um ativo por vez; "Tudo" por padrão | Tela I sem "Com imagem" | n |
| Atalho `#tag` | Um termo que começa com `#` restringe às notas com essa tag ou subtags | Barra da tela I | n |
| Atalho `@` | `@hoje`, `@tarefas`, `@fixadas` e `@bloqueadas` restringem como as categorias da gaveta (sem diferenciar maiúsculas e acentos) | Barra da tela I, alinhada às categorias | n |
| Barra acima do teclado | Botões "#" e "@"; com o cursor num termo que começa com `#` ou `@`, mostra sugestões (tags existentes ou as 4 opções de `@`) que completam o termo ao tocar | Tela I do design | n |
| Busca vazia | Campo vazio (ou só espaços) mostra "Busque no título e no texto das notas" e nenhum resultado | Evita listar tudo de novo | n |
| Sem resultados | "Nenhuma nota encontrada" | Mensagem clara | n |
| Contagem | Acima dos resultados: "1 nota" ou "N notas" | Tela I do design | n |
| Sair | "Cancelar" ou voltar retorna à lista; a busca não guarda o texto ao sair | Igual ao Bear | n |

**Open questions:** none - all resolved or logged above.

---

## User Stories

### P1: Abrir e fechar a busca ⭐ MVP

**User Story**: Como usuário, quero tocar na lupa e digitar na hora, para buscar sem passos extras.

**Why P1**: Porta de entrada da funcionalidade.

**Acceptance Criteria**:

1. The lista SHALL mostrar à direita do título um botão circular de lupa com a descrição "Buscar".
2. WHEN o usuário toca na lupa THEN o app SHALL abrir a tela de busca deslizando, com o campo "Buscar" focado e o teclado aberto.
3. WHEN o usuário toca em "Cancelar" ou volta THEN o app SHALL voltar para a lista.
4. WHEN o usuário abre a busca de novo THEN o campo SHALL estar vazio.

**Independent Test**: Tocar na lupa, ver o teclado aberto, tocar em Cancelar e voltar à lista.

---

### P1: Buscar no título e no texto ⭐ MVP

**User Story**: Como usuário, quero digitar palavras e ver as notas que as contêm, com o termo destacado.

**Why P1**: É a busca em si.

**Acceptance Criteria**:

1. WHEN o usuário digita THEN o app SHALL listar, a cada letra, as notas fora da lixeira cujo título ou texto contém todas as palavras digitadas.
2. The app SHALL comparar sem diferenciar maiúsculas nem acentos ("reuniao" acha "Reunião" e "REUNIÃO").
3. The app SHALL ordenar os resultados com as fixadas primeiro e, em cada grupo, a mais recente primeiro.
4. The app SHALL mostrar acima dos resultados "1 nota" ou "N notas" com o total encontrado.
5. WHEN uma palavra aparece no texto THEN o resultado SHALL mostrar um trecho de até 2 linhas, sem símbolos markdown, que começa pouco antes da primeira ocorrência.
6. WHEN as palavras aparecem só no título THEN o resultado SHALL mostrar a prévia normal da nota.
7. The app SHALL destacar cada ocorrência das palavras no título e no trecho com o fundo da cor de destaque.
8. WHEN o usuário toca num resultado THEN o app SHALL abrir a nota no editor.
9. WHILE o campo está vazio ou só com espaços a tela SHALL mostrar "Busque no título e no texto das notas" e nenhum resultado.
10. IF nenhuma nota casa THEN a tela SHALL mostrar "Nenhuma nota encontrada".
11. The app SHALL não incluir notas da lixeira nos resultados.

**Independent Test**: Com notas "Reunião de sexta" e "Plugins (… obsidian …)", digitar "reuniao" e "obsidian"; ver os resultados, a contagem e o destaque.

---

### P1: Busca com notas bloqueadas ⭐ MVP

**User Story**: Como usuário, quero que a busca nunca mostre nem procure dentro do texto de uma nota bloqueada.

**Why P1**: Segurança; uma nota bloqueada não pode vazar pela busca.

**Acceptance Criteria**:

1. The app SHALL procurar numa nota bloqueada só pelo título, nunca pelo texto.
2. WHEN uma nota bloqueada casa pelo título THEN o resultado SHALL mostrar o cadeado e "Nota bloqueada" no lugar do trecho.
3. WHEN o usuário toca numa nota bloqueada nos resultados THEN o app SHALL pedir a autenticação antes de abrir, e SHALL ficar na busca se ela for cancelada.

**Independent Test**: Bloquear uma nota cujo texto tem "segredo" e título "Senhas"; buscar "segredo" (nada) e "senhas" (aparece bloqueada, sem trecho).

---

### P2: Filtros

**User Story**: Como usuário, quero restringir a busca a títulos ou a notas com tarefas.

**Why P2**: Refina, mas a busca já é útil sem isso.

**Acceptance Criteria**:

1. The tela SHALL mostrar abaixo do campo os chips "Tudo", "Só títulos" e "Tarefas", com "Tudo" ativo ao abrir.
2. WHEN o usuário toca num chip THEN o app SHALL ativá-lo, desativar os outros e refazer a busca.
3. WHILE "Só títulos" está ativo o app SHALL casar as palavras só no título.
4. WHILE "Tarefas" está ativo o app SHALL listar só notas com ao menos uma tarefa aberta (`- [ ] `).

**Independent Test**: Buscar uma palavra que está no texto de uma nota e no título de outra; com "Só títulos", só a segunda aparece.

---

### P2: Atalhos `#` e `@`

**User Story**: Como usuário, quero filtrar por tag ou por categoria digitando `#tag` ou `@hoje`.

**Why P2**: Atalho de quem usa muito; a gaveta já faz parte disso.

**Acceptance Criteria**:

1. WHEN um termo começa com `#` THEN o app SHALL restringir os resultados às notas com essa tag ou com subtags dela, e não buscar esse termo como texto.
2. WHEN um termo é `@hoje`, `@tarefas`, `@fixadas` ou `@bloqueadas` THEN o app SHALL restringir os resultados como a categoria correspondente da gaveta.
3. IF um termo começa com `@` e não é uma das 4 opções THEN o app SHALL tratá-lo como texto comum.
4. WHILE o teclado está aberto a busca SHALL mostrar acima dele uma barra com os botões "#" e "@", que inserem o símbolo no cursor.
5. WHILE o cursor está num termo que começa com `#` a barra SHALL mostrar as tags existentes que começam com o que foi digitado; tocar numa SHALL completar o termo com a tag e um espaço.
6. WHILE o cursor está num termo que começa com `@` a barra SHALL mostrar as opções `@hoje`, `@tarefas`, `@fixadas` e `@bloqueadas` que começam com o que foi digitado; tocar numa SHALL completar o termo e um espaço.
7. WHEN só há atalhos no campo (sem palavras) THEN o app SHALL listar todas as notas que passam pelos atalhos.

**Independent Test**: Digitar `#ideias` e ver só as notas da tag; digitar `@fix` e tocar na sugestão `@fixadas`.

---

## Edge Cases

- WHEN a mesma palavra aparece várias vezes THEN o app SHALL destacar todas as ocorrências visíveis.
- IF o termo contém caracteres especiais de regex (`(`, `*`, `.`) THEN o app SHALL tratá-los como texto literal.
- WHEN `#tag` aponta para uma tag que não existe THEN o app SHALL mostrar "Nenhuma nota encontrada".
- WHEN uma nota muda (editada, fixada, bloqueada, enviada à lixeira) com a busca aberta THEN os resultados SHALL refletir a mudança ao voltar para a busca.
- IF o texto da nota é maior que 1 MB THEN a busca SHALL continuar respondendo sem travar a tela (busca fora da thread principal).

---

## Requirement Traceability

| Requirement ID | Story | Phase | Status |
| -------------- | ----- | ----- | ------ |
| SRCH-01 | P1: Abrir e fechar (AC 1–4) | Execute | Verified |
| SRCH-02 | P1: Buscar — casamento, acentos, ordem, contagem, lixeira (AC 1–4, 11) | Execute | Verified |
| SRCH-03 | P1: Buscar — trecho, prévia, destaque (AC 5–7) | Execute | Verified |
| SRCH-04 | P1: Buscar — abrir, vazio, sem resultados (AC 8–10) | Execute | Verified |
| SRCH-05 | P1: Notas bloqueadas (AC 1–3) | Execute | Verified |
| SRCH-06 | P2: Filtros (AC 1–4) | Execute | Verified |
| SRCH-07 | P2: Atalhos — `#tag` e `@` (AC 1–3, 7) | Execute | Verified |
| SRCH-08 | P2: Atalhos — barra e sugestões (AC 4–6) | Execute | Verified |

**Coverage:** 8 total, 8 mapped to tasks, 0 unmapped

---

## Success Criteria

- [ ] Achar qualquer nota digitando 1 ou 2 palavras do título ou do texto, sem acento.
- [ ] Nenhuma palavra do texto de nota bloqueada aparece ou casa na busca.
- [ ] A tela bate com a tela I do design (campo com Cancelar, chips, contagem, destaque, barra # @).
