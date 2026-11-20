# Menu da Nota e Informações — Specification

## Problem Statement

No editor, os botões ⋮ e (i) só mostram "Em breve" (decisão da v1.1). O usuário quer, como no Bear (fotos 11, 12, 19 e 20), compartilhar, copiar e exportar a nota, arquivar notas sem apagá-las e ver as informações da nota (estatísticas, datas, arquivo e tags).

## Goals

- [ ] Do editor, levar a nota para outro app, para a área de transferência ou para um arquivo em no máximo 3 toques.
- [ ] Tirar notas da frente sem apagar, com um lugar para encontrá-las de volta (Arquivo).
- [ ] Ver na hora quantas palavras a nota tem e quando foi criada e modificada.

## Out of Scope

| Feature | Reason |
| ------- | ------ |
| Duplicar e "Tornar somente leitura" | Não escolhidos pelo usuário nesta rodada |
| Buscar dentro da nota, histórico de navegação, controles laterais | Não escolhidos; rodada futura |
| Copiar link / identificador da nota | O app não tem links internos entre notas |
| Exportar várias notas de uma vez | Uma nota por vez nesta rodada |
| PDF com formatação rica (títulos, negrito, listas desenhadas) | O PDF é texto simples com o título em destaque; formatação completa fica para depois |

---

## Assumptions & Open Questions

| Assumption / decision | Chosen default | Rationale | Confirmed? |
| --------------------- | -------------- | --------- | ---------- |
| Itens do menu ⋮ | Compartilhar; Copiar como ▸ (Markdown, Texto puro); Exportar ▸ (Markdown (.md), Texto (.txt), PDF); separador; Fixar no topo/Desafixar; Arquivar/Desarquivar; Bloquear/Desbloquear; separador; Mover para lixeira (em vermelho) | Escolha do usuário + ações que já existem | y |
| Painel (i) | Palavras, caracteres, parágrafos, tempo de leitura, criada em, modificada em, arquivo e tags | Escolha do usuário | y |
| Como o painel aparece | Folha que sobe de baixo (bottom sheet) sobre o editor, fechada com arrastar ou tocar fora | Padrão do Android para informação temporária | n |
| Compartilhar | Abre o compartilhamento do Android com o texto da nota em markdown e o título como assunto | Leva a nota para qualquer app | n |
| Copiar como | "Markdown" copia o texto do arquivo; "Texto puro" copia título e corpo sem símbolos markdown (marcadores de tarefa viram "☐ "/"☑ "); depois mostra "Copiado" | Igual ao Bear | n |
| Exportar | Abre o seletor de arquivo do Android ("Salvar como") com o nome sugerido `<título>.md`, `<título>.txt` ou `<título>.pdf`; a nota original não muda; ao terminar mostra "Exportado"; cancelar não mostra nada | Usuário escolhe onde salvar sem permissão extra | n |
| Conteúdo do .txt | Mesmo texto do "Texto puro" | Coerência | n |
| Conteúdo do PDF | Página A4, título em negrito e maior, depois o corpo como texto puro, com quebra de linha e de página automáticas | PDF simples e legível | n |
| Arquivar | Grava `archived` para a nota no `.thouthsky.json` (AD-004); a nota sai de "Notas", das tags, de Sem tag, Tarefas, Hoje, Fixado, Bloqueadas e da busca, e aparece só em "Arquivo" | Igual ao Bear | n |
| Onde fica "Arquivo" | Na gaveta, logo acima de "Lixeira", com ícone de caixa de arquivo | Foto 1 do Bear e design V1 | n |
| Arquivar pelo editor | Grava, volta para a lista e mostra "Nota arquivada" com "Desfazer" por 4 s | Mesmo padrão da lixeira | n |
| Arquivar pela lista | O menu de toque longo ganha "Arquivar"/"Desarquivar" | Consistência entre os dois menus | n |
| Nota arquivada aberta | Abre no editor normalmente; o ⋮ mostra "Desarquivar" | Arquivar não é bloquear | n |
| Arquivo + outras marcas | Uma nota arquivada mantém fixada/bloqueada; o registro acompanha renomear, ir para a lixeira, restaurar e apagar (como fixar) | Regra de AD-004 | n |
| Contagem de palavras | Sequências de letras ou dígitos no texto sem símbolos markdown (título incluído) | Não contar `#`, `**`, `- [ ]` | n |
| Contagem de caracteres | Caracteres do texto sem símbolos markdown, sem contar quebras de linha | Igual ao Bear | n |
| Parágrafos | Linhas com texto (as vazias não contam) | Simples | n |
| Tempo de leitura | Palavras ÷ 200, arredondado para cima: "1 min", "2 min"…; com 0 palavras, "0 min" | 200 palavras/min | n |
| Datas no painel | Formato `19/11/2026 14:05` (dia/mês/ano hora:minuto, 24 h, fuso do celular); "Criada em" usa a data de criação do arquivo e, se o sistema não a fornecer, a de modificação | Lição L-005: formato definido no spec | n |
| Arquivo no painel | Nome do arquivo `.md` (ex.: `Reunião de sexta.md`) | Útil para achar no Obsidian | n |
| Tags no painel | Lista das tags da nota como etiquetas; sem tags, "Nenhuma" | Igual ao Bear | n |

**Open questions:** none - all resolved or logged above.

---

## User Stories

### P1: Menu ⋮ do editor ⭐ MVP

**User Story**: Como usuário, quero um menu com as ações da nota aberta.

**Why P1**: Base de todas as outras histórias.

**Acceptance Criteria**:

1. WHEN o usuário toca em ⋮ no editor THEN o app SHALL abrir um menu com, nesta ordem: "Compartilhar", "Copiar como", "Exportar", "Fixar no topo" (ou "Desafixar"), "Arquivar" (ou "Desarquivar"), "Bloquear" (ou "Desbloquear") e "Mover para lixeira".
2. The menu SHALL mostrar "Mover para lixeira" na cor de perigo e separadores antes de "Fixar no topo" e antes de "Mover para lixeira".
3. WHEN o usuário escolhe "Fixar no topo"/"Desafixar" THEN o app SHALL fixar ou desafixar a nota como na lista.
4. WHEN o usuário escolhe "Bloquear"/"Desbloquear" THEN o app SHALL seguir as mesmas regras e mensagens do menu da lista (autenticação para desbloquear; sem credencial, "Configure um bloqueio de tela no Android para bloquear notas.").
5. WHEN o usuário escolhe "Mover para lixeira" THEN o app SHALL mandar a nota para a lixeira, voltar para a lista e mostrar "Nota movida para a lixeira" com "Desfazer".
6. The botão ⋮ SHALL não mostrar mais "Em breve".

**Independent Test**: Abrir uma nota, tocar em ⋮, fixar, e ver a nota fixada na lista.

---

### P1: Compartilhar e copiar ⭐ MVP

**User Story**: Como usuário, quero mandar a nota para outro app ou copiar o texto.

**Why P1**: Escolhido pelo usuário.

**Acceptance Criteria**:

1. WHEN o usuário escolhe "Compartilhar" THEN o app SHALL abrir o compartilhamento do Android com o texto markdown da nota e o título como assunto.
2. WHEN o usuário escolhe "Copiar como" THEN o menu SHALL mostrar "Markdown" e "Texto puro".
3. WHEN o usuário escolhe "Markdown" THEN o app SHALL copiar o texto exato do arquivo e mostrar "Copiado".
4. WHEN o usuário escolhe "Texto puro" THEN o app SHALL copiar título e corpo sem símbolos markdown, com tarefas como "☐ "/"☑ ", e mostrar "Copiado".

**Independent Test**: Copiar como texto puro uma nota com `# Título` e `**negrito**` e colar: "Título" e "negrito" sem símbolos.

---

### P1: Exportar ⭐ MVP

**User Story**: Como usuário, quero salvar uma cópia da nota como .md, .txt ou PDF.

**Why P1**: Escolhido pelo usuário.

**Acceptance Criteria**:

1. WHEN o usuário escolhe "Exportar" THEN o menu SHALL mostrar "Markdown (.md)", "Texto (.txt)" e "PDF".
2. WHEN o usuário escolhe um formato THEN o app SHALL abrir o "Salvar como" do Android com o nome sugerido `<título>.md`, `<título>.txt` ou `<título>.pdf`.
3. WHEN o usuário confirma THEN o app SHALL gravar o texto markdown (.md), o texto puro (.txt) ou um PDF A4 com o título em negrito e o corpo em texto puro, e mostrar "Exportado".
4. IF o usuário cancela o "Salvar como" THEN o app SHALL não gravar nada e não mostrar mensagem.
5. IF a gravação falha THEN o app SHALL mostrar "Não foi possível exportar.".
6. The app SHALL não alterar o arquivo original da nota ao exportar.

**Independent Test**: Exportar como .txt para Downloads e abrir: texto puro igual ao "Copiar como Texto puro".

---

### P1: Arquivar ⭐ MVP

**User Story**: Como usuário, quero arquivar notas que não uso mais sem apagá-las.

**Why P1**: Escolhido pelo usuário.

**Acceptance Criteria**:

1. WHEN o usuário escolhe "Arquivar" (no ⋮ do editor ou no toque longo da lista) THEN o app SHALL gravar a nota como arquivada em `.thouthsky.json`.
2. WHEN a nota é arquivada pelo editor THEN o app SHALL voltar para a lista e mostrar "Nota arquivada" com "Desfazer" por 4 s; "Desfazer" SHALL desarquivar.
3. The app SHALL não mostrar notas arquivadas em "Notas", nas tags, em "Sem tag", "Tarefas", "Hoje", "Fixado", "Bloqueadas", nas contagens da gaveta nem na busca.
4. The gaveta SHALL mostrar "Arquivo", logo acima de "Lixeira", com o ícone de caixa de arquivo.
5. WHEN o usuário toca em "Arquivo" THEN a lista SHALL mostrar só as notas arquivadas, com o título "Arquivo".
6. WHEN o usuário escolhe "Desarquivar" THEN o app SHALL remover a marca e a nota SHALL voltar às listas normais.
7. The app SHALL não alterar o conteúdo do `.md` ao arquivar ou desarquivar.
8. WHEN uma nota arquivada é renomeada, vai para a lixeira, é restaurada ou é apagada para sempre THEN o registro em `.thouthsky.json` SHALL acompanhar como acontece com fixar.

**Independent Test**: Arquivar uma nota, vê-la sumir de Notas e da busca, achá-la em Arquivo, desarquivar.

---

### P1: Painel de informações (i) ⭐ MVP

**User Story**: Como usuário, quero ver as estatísticas e os dados da nota.

**Why P1**: Escolhido pelo usuário.

**Acceptance Criteria**:

1. WHEN o usuário toca em (i) no editor THEN o app SHALL abrir uma folha de baixo com "Palavras", "Caracteres", "Parágrafos", "Tempo de leitura", "Criada em", "Modificada em", "Arquivo" e "Tags".
2. The painel SHALL contar palavras, caracteres e parágrafos conforme as premissas, sem os símbolos markdown.
3. The painel SHALL mostrar o tempo de leitura como "N min", com N = palavras ÷ 200 arredondado para cima ("0 min" com 0 palavras).
4. The painel SHALL mostrar as datas no formato `19/11/2026 14:05`.
5. The painel SHALL mostrar o nome do arquivo `.md` e as tags da nota (ou "Nenhuma").
6. WHILE o painel está aberto e a nota muda THEN os números SHALL refletir o texto atual.
7. The botão (i) SHALL não mostrar mais "Em breve".

**Independent Test**: Nota "# Reunião\nlevar a pauta #trabalho" → 4 palavras, "1 min", tag "trabalho", arquivo "Reunião.md".

---

## Edge Cases

- IF a nota ainda não tem arquivo (nota nova vazia) THEN o painel SHALL mostrar "—" em "Criada em", "Modificada em" e "Arquivo".
- WHEN a nota nova é compartilhada, copiada ou exportada antes de existir arquivo THEN o app SHALL usar o texto atual do editor.
- IF o título tem caracteres proibidos em nome de arquivo THEN o nome sugerido na exportação SHALL usar a mesma regra do nome do `.md` (troca por `-`).
- IF o texto é muito longo THEN o PDF SHALL continuar em novas páginas sem cortar texto.
- WHEN uma nota arquivada é fixada THEN ela SHALL continuar fora de "Fixado" até ser desarquivada.
- The app SHALL não sugerir no autocompletar de tags do editor as tags que só existem em notas arquivadas.

---

## Requirement Traceability

| Requirement ID | Story | Phase | Status |
| -------------- | ----- | ----- | ------ |
| MENU-01 | P1: Menu ⋮ — itens, ordem, ações existentes (AC 1–6) | Execute | Implementing |
| SHARE-01 | P1: Compartilhar e copiar (AC 1–4) | Execute | Implementing |
| EXP-01 | P1: Exportar (AC 1–6 + edge cases de nome e PDF longo) | Execute | Implementing |
| ARQ-01 | P1: Arquivar — marca, desfazer, desarquivar, metadados (AC 1, 2, 6–8) | Execute | Implementing |
| ARQ-02 | P1: Arquivar — esconder das listas/busca, categoria Arquivo (AC 3–5 + edge case) | Execute | Implementing |
| INFO-01 | P1: Painel (i) (AC 1–7 + edge case) | Execute | Implementing |

**Coverage:** 6 total, 0 mapped to tasks, 6 unmapped ⚠️

---

## Success Criteria

- [ ] Nenhum botão do editor mostra mais "Em breve".
- [ ] Uma nota arquivada nunca aparece fora de "Arquivo" até ser desarquivada.
- [ ] Exportar nunca altera a nota original.
