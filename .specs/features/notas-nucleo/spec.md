# Núcleo de Notas — Specification

## Problem Statement

O usuário quer um app Android de notas em markdown com a calma e a tipografia do Bear, mas cujas notas sejam arquivos `.md` comuns numa pasta do celular, para poder sincronizá-las (Syncthing) e abri-las no Obsidian. Este é o primeiro corte do Thoughtsky: escrever, organizar por `#tags` e descartar notas, com o visual do design aprovado (https://claude.ai/artifact/RXGCyq9u1icz6P7WcBfVCe).

## Goals

- [ ] Criar, editar e reabrir uma nota em menos de 3 toques a partir da lista.
- [ ] Cada nota existe como um arquivo `.md` legível em `Documents/Thoughtsky/`, sem metadados extras.
- [ ] Navegar por tags (inclusive aninhadas) pela gaveta lateral.
- [ ] O app segue o tema do sistema (Papel no claro, Noite no escuro).

## Out of Scope

| Feature | Reason |
| ------- | ------ |
| Busca | Funcionalidade própria (próxima spec) |
| Menu da nota: compartilhar, exportar, copiar link, fixar, arquivar, duplicar, bloquear | Funcionalidade própria (menu da nota) |
| Filtros Tarefas, Hoje, Bloqueadas, Fixadas na gaveta | Dependem de fixar/bloquear/tarefas; vêm depois |
| Escolha de temas, tipografia e tela de configurações | Funcionalidade própria; aqui só o tema automático |
| Imagens, anexos e miniaturas na lista | Exige gestão de arquivos de mídia; depois |
| Desfazer/refazer na barra | O teclado e o campo do Android já oferecem o básico; depois |
| Sincronização dentro do app | Feita por fora (Syncthing) |
| Tags com espaço (`#tag com espaço#`) | Sintaxe extra; pouca demanda no MVP |
| iOS | Decisão: Kotlin + Compose, só Android |

---

## Assumptions & Open Questions

| Assumption / decision | Chosen default | Rationale | Confirmed? |
| --------------------- | -------------- | --------- | ---------- |
| Tecnologia | Kotlin + Jetpack Compose, minSdk 30 (Android 11) | Escolha do usuário; minSdk 30 é onde existe o fluxo de "acesso a todos os arquivos" | y |
| Armazenamento | Um arquivo `.md` por nota em `/storage/emulated/0/Documents/Thoughtsky/` | Escolha do usuário (pasta fixa) | y |
| Permissão | `MANAGE_EXTERNAL_STORAGE`, pedida na primeira abertura | Necessária para pasta fixa fora do app no Android 11+ | y |
| Nome do arquivo | Título da nota + `.md` | Escolha do usuário | y |
| Tags | `#tags` escritas no texto; todos os arquivos na raiz da pasta | Escolha do usuário (como no Bear) | y |
| Título | Primeira linha não vazia, sem `#` iniciais e espaços; vazia → "Sem título" | Padrão do Bear | n |
| Caracteres proibidos no nome | `/ \ : * ? " < > |` viram `-`; nome limitado a 100 caracteres | Nomes válidos em Android e Windows (Obsidian no PC) | n |
| Nomes repetidos | Acrescenta ` 2`, ` 3`… ao nome do arquivo | Evita sobrescrever outra nota | n |
| Salvamento | Automático 1 s após parar de digitar e ao sair do editor | Sem botão salvar, como no Bear | n |
| Nota vazia | Ao sair do editor, nota sem texto não é gravada (ou é apagada se já existia como arquivo novo desta sessão) | Evita lixo de "Sem título" | n |
| Lixeira | Subpasta `Documents/Thoughtsky/.lixeira/`; sem expiração automática | Pasta com ponto fica oculta no Obsidian | n |
| Sintaxe de tag | `#` seguido de letra/dígito/`_`/`-`, com `/` para aninhar; precedido de início de linha ou espaço; ignorada em blocos/trechos de código; `# ` (com espaço) é título | Padrão Bear/Obsidian | n |
| Comparação de tags | Sem diferenciar maiúsculas; exibe a grafia da primeira ocorrência | Evita `#Ideias` e `#ideias` duplicadas | n |
| Ordem da lista | Data de modificação do arquivo, mais recente primeiro | Padrão do Bear | n |
| Prévia na lista | Até 2 linhas do texto depois do título, sem símbolos markdown | Igual ao design | n |
| Data relativa na lista | Pela diferença até agora: menos de 1 min → "Agora"; de 1 a 59 min → "N min atrás"; 60 min ou mais no mesmo dia → "N h atrás" (horas inteiras); dia anterior → "Ontem"; de 2 a 6 dias → "N dias atrás"; 7 dias ou mais → dia e mês abreviado ("15 nov"), com o ano se for outro ano ("15 dez 2025"). Os minutos valem antes do dia: 23:50 visto às 00:10 é "20 min atrás" | Curto como no Bear; dias contados pelo calendário local | n |
| Mudanças externas (Syncthing) | A lista relê a pasta ao voltar para o app; ao gravar, a última escrita vence | Simples e previsível; conflitos raros em uso pessoal | n |
| Arquivos que não são `.md` | Ignorados (não aparecem nem são alterados) | A pasta pode ter outros arquivos | n |
| Nome do app e pacote | "Thoughtsky", `dev.thoughtsky.app` | Nome dado pelo usuário (até 2026-12-07 o pacote era `dev.thouthsky.app`) | n |

**Open questions:** none - all resolved or logged above.

---

## User Stories

### P1: Escrever e reabrir notas ⭐ MVP

**User Story**: Como usuário, quero criar uma nota, escrever em markdown e encontrá-la na lista depois, para capturar ideias sem pensar em arquivos.

**Why P1**: É o motivo do app existir.

**Acceptance Criteria**:

1. WHEN o usuário toca no botão de nova nota THEN o app SHALL abrir o editor vazio com o cursor no texto e o teclado aberto.
2. WHEN o usuário para de digitar por 1 s THEN o app SHALL gravar o texto em `Documents/Thoughtsky/<título>.md`.
3. WHEN o usuário sai do editor THEN o app SHALL gravar o texto imediatamente.
4. WHEN a primeira linha da nota muda THEN o app SHALL renomear o arquivo para o novo título na próxima gravação.
5. IF já existe outro arquivo com o mesmo nome THEN o app SHALL gravar como `<título> 2.md` (ou o próximo número livre).
6. IF o título contém `/ \ : * ? " < > |` THEN o app SHALL trocar cada um por `-` no nome do arquivo.
7. IF o usuário sai do editor com a nota sem nenhum texto THEN o app SHALL não deixar arquivo dessa nota na pasta.
8. The app SHALL gravar no arquivo exatamente o texto digitado, em UTF-8, sem cabeçalho nem metadados.
9. WHEN a lista é exibida THEN o app SHALL mostrar cada nota com título, até 2 linhas de prévia sem símbolos markdown e a data relativa da modificação (formato em "Data relativa na lista", acima).
10. The app SHALL ordenar a lista pela data de modificação, mais recente primeiro.
11. WHEN o usuário toca numa nota da lista THEN o app SHALL abrir o editor com o texto do arquivo.
12. WHEN o app volta ao primeiro plano THEN o app SHALL reler a pasta e atualizar a lista.
13. WHILE a pasta não tem nenhuma nota o app SHALL mostrar um estado vazio com o texto "Nenhuma nota ainda" e o botão de nova nota.

**Independent Test**: Criar uma nota "Reunião de sexta", sair, ver o arquivo `Reunião de sexta.md` na pasta e a nota no topo da lista; reabrir e ver o mesmo texto.

---

### P1: Permissão e pasta ⭐ MVP

**User Story**: Como usuário, quero que o app peça o acesso necessário uma vez e explique por quê, para que minhas notas fiquem numa pasta que eu possa sincronizar.

**Why P1**: Sem acesso à pasta nada funciona.

**Acceptance Criteria**:

1. WHILE nenhuma pasta das notas foi escolhida (ou o acesso a ela foi perdido) o app SHALL mostrar a tela "Escolher a pasta das notas" com a explicação e o botão "Escolher pasta" (AD-011).
2. WHEN o usuário toca em "Escolher pasta" THEN o app SHALL abrir o seletor de pastas do Android, começando em `Documents/Thoughtsky` quando existe.
3. WHEN o usuário escolhe uma pasta THEN o app SHALL guardar o acesso a ela, criar a lixeira se não existir e mostrar a lista. "Pasta das notas" em Configurações › Avançado mostra a pasta e troca por outra.
4. IF a gravação de um arquivo falha THEN o app SHALL manter o texto no editor e mostrar a mensagem "Não foi possível salvar. Tentaremos de novo." e tentar de novo na próxima gravação.
5. The app SHALL ignorar arquivos da pasta que não terminam em `.md`.

**Independent Test**: Instalar do zero, negar e ver a tela de permissão; conceder e ver a pasta criada e a lista vazia.

---

### P1: Tags e gaveta ⭐ MVP

**User Story**: Como usuário, quero escrever `#tags` no texto e navegar por elas numa gaveta lateral, para organizar sem pastas.

**Why P1**: Organização por tags é o centro do modelo do Bear.

**Acceptance Criteria**:

1. The app SHALL reconhecer como tag o `#` seguido de letras, dígitos, `_`, `-` e `/`, no início de linha ou após espaço.
2. The app SHALL não reconhecer como tag um `#` seguido de espaço (título) nem um `#` dentro de código (entre crases ou em bloco ```).
3. WHEN uma tag contém `/` THEN o app SHALL exibi-la na gaveta como subnível da tag pai (ex.: `ideias/app` dentro de `ideias`).
4. WHEN o usuário abre a gaveta THEN o app SHALL mostrar "Notas", "Sem tag", as tags em ordem alfabética com o número de notas de cada uma e "Lixeira".
5. WHEN o usuário toca numa tag THEN o app SHALL mostrar na lista só as notas com essa tag ou com subtags dela e mostrar o nome da tag no topo.
6. WHEN o usuário toca em "Sem tag" THEN o app SHALL mostrar só as notas sem nenhuma tag.
7. The app SHALL tratar tags que diferem só em maiúsculas como a mesma tag.
8. WHEN o usuário toca na seta de uma tag com subtags THEN o app SHALL expandir ou recolher as subtags.

**Independent Test**: Criar notas com `#ideias/app` e `#leituras`; abrir a gaveta, ver `ideias > app` e `leituras` com contagens; tocar em `ideias` e ver só a nota correspondente.

---

### P1: Lixeira ⭐ MVP

**User Story**: Como usuário, quero mandar notas para a lixeira e recuperá-las, para apagar sem medo.

**Why P1**: Apagar é uma operação básica e precisa ser reversível.

**Acceptance Criteria**:

1. WHEN o usuário desliza uma nota da lista para a esquerda e toca em lixeira THEN o app SHALL mover o arquivo para `Documents/Thoughtsky/.lixeira/`.
2. WHEN uma nota vai para a lixeira THEN o app SHALL mostrar a mensagem "Nota movida para a lixeira" com a ação "Desfazer" por 4 s.
3. WHEN o usuário toca em "Desfazer" THEN o app SHALL devolver o arquivo para a pasta principal com o mesmo nome.
4. WHEN o usuário abre "Lixeira" na gaveta THEN o app SHALL listar as notas de `.lixeira/`.
5. WHEN o usuário toca numa nota da lixeira THEN o app SHALL abri-la só para leitura com as ações "Restaurar" e "Apagar para sempre".
6. WHEN o usuário escolhe "Restaurar" THEN o app SHALL mover o arquivo de volta para a pasta principal, usando ` 2`, ` 3`… se o nome estiver ocupado.
7. WHEN o usuário escolhe "Apagar para sempre" e confirma THEN o app SHALL excluir o arquivo.
8. WHEN o usuário escolhe "Esvaziar lixeira" e confirma THEN o app SHALL excluir todos os arquivos `.md` de `.lixeira/`.
9. WHILE a lixeira está vazia o app SHALL mostrar a ilustração do céu com "Céu limpo por aqui" e "A lixeira está vazia.".
10. The app SHALL não contar notas da lixeira nas tags nem em "Notas".

**Independent Test**: Mandar uma nota para a lixeira, ver o arquivo em `.lixeira/`, desfazer; mandar de novo, restaurar pela tela da lixeira; mandar e apagar para sempre.

---

### P2: Editor com markdown discreto e barra de formatação

**User Story**: Como usuário, quero ver o markdown formatado enquanto escrevo, com os símbolos apagados, e uma barra para formatar sem decorar a sintaxe.

**Why P2**: É o diferencial de experiência, mas o app já é útil com texto simples.

**Acceptance Criteria**:

1. WHEN uma linha começa com `#`, `##` ou `###` seguido de espaço THEN o editor SHALL exibir a linha como título de nível 1, 2 ou 3 com os `#` na cor de sintaxe apagada.
2. WHEN um trecho está entre `**` THEN o editor SHALL exibi-lo em negrito com os `**` na cor apagada.
3. WHEN um trecho está entre `_` ou `*` simples THEN o editor SHALL exibi-lo em itálico com os símbolos na cor apagada.
4. WHEN uma linha começa com `- [ ] ` ou `- [x] ` THEN o editor SHALL exibir uma caixa de seleção no lugar, marcada para `[x]`.
5. WHEN o usuário toca na caixa de seleção THEN o editor SHALL alternar entre `[ ]` e `[x]` no texto.
6. WHEN o texto `[x]` está marcado THEN o editor SHALL exibir o resto da linha riscado e na cor secundária.
7. The editor SHALL exibir tags com fundo de etiqueta e na cor de destaque.
8. WHILE o teclado está aberto o editor SHALL mostrar acima dele a barra com Título, Negrito, Itálico, Lista, Tarefa e Tag.
9. WHEN o usuário toca em Negrito com texto selecionado THEN o editor SHALL envolver a seleção em `**`.
10. WHEN o usuário toca em Negrito sem seleção THEN o editor SHALL inserir `****` e posicionar o cursor no meio.
11. WHEN o usuário toca em Título THEN o editor SHALL alternar o início da linha entre nada, `# `, `## ` e `### `.
12. WHEN o usuário toca em Lista ou Tarefa THEN o editor SHALL inserir `- ` ou `- [ ] ` no início da linha atual.
13. WHEN o usuário toca em Tag THEN o editor SHALL inserir `#` na posição do cursor.
14. WHEN o usuário aperta Enter numa linha de lista ou tarefa não vazia THEN o editor SHALL iniciar a próxima linha com o mesmo marcador (`- ` ou `- [ ] `).
15. WHEN o usuário aperta Enter numa linha que contém só o marcador THEN o editor SHALL remover o marcador e não continuar a lista.

**Independent Test**: Digitar `# Título`, `**negrito**` e `- [ ] tarefa`; ver a formatação; tocar na caixa e ver `[x]` no arquivo.

---

### P2: Tema do sistema

> **Atualizado em 2026-11-20:** por decisão do usuário, o app não segue mais o modo claro/escuro do Android. O tema é um só, escolhido em Configurações › Temas, com padrão Papel (ver `configuracoes` TEMA-02).

**User Story**: Como usuário, quero que o app use o tema claro Papel por padrão, e que mudar o modo do Android não atrapalhe o que estou escrevendo.

**Why P2**: Decisão do usuário; o app funciona sem isso, mas fica fora do design.

**Acceptance Criteria**:

1. WHILE nenhum tema foi escolhido o app SHALL usar o tema Papel (fundo `#FBFAF7`, texto `#1F2026`, destaque `#3F5BD9`), com o Android no modo claro ou no escuro.
2. The tema Noite SHALL ter fundo `#1C1D21`, texto `#E8E8EA` e destaque `#8FA2FF`.
3. WHEN o modo do Android muda com o app aberto THEN o app SHALL manter o tema e o texto em edição.
4. The app SHALL usar Inter na interface e Literata no texto das notas (salvo outra fonte escolhida em Tipografia).

**Independent Test**: Alternar o modo escuro do Android com uma nota aberta e ver o tema continuar Papel, com o texto intacto.

---

## Edge Cases

- IF a pasta tem um arquivo `.md` vazio THEN o app SHALL listá-lo como "Sem título".
- IF um arquivo `.md` não é UTF-8 válido THEN o app SHALL abri-lo trocando bytes inválidos por `�` e não regravá-lo até o usuário editar.
- IF um arquivo some da pasta enquanto está aberto no editor THEN o app SHALL recriá-lo na próxima gravação.
- WHEN o título tem mais de 100 caracteres THEN o app SHALL cortar o nome do arquivo em 100 caracteres.
- IF o usuário toca várias vezes seguidas em gravar (sair e voltar rápido) THEN o app SHALL gravar o arquivo uma única vez com o conteúdo final, sem criar duplicatas.

---

## Requirement Traceability

| Requirement ID | Story | Phase | Status |
| -------------- | ----- | ----- | ------ |
| NOTA-01 | P1: Escrever e reabrir — criar nota (AC 1) | Design | Verified |
| NOTA-02 | P1: Escrever e reabrir — salvamento automático e ao sair (AC 2, 3, 8) | Design | Verified |
| NOTA-03 | P1: Escrever e reabrir — nome do arquivo, renomear, duplicatas, caracteres (AC 4, 5, 6) | Design | Verified |
| NOTA-04 | P1: Escrever e reabrir — nota vazia descartada (AC 7) | Design | Verified |
| NOTA-05 | P1: Escrever e reabrir — lista, prévia, ordem, abrir, reler, vazio (AC 9–13) | Design | Verified |
| PASTA-01 | P1: Permissão e pasta — tela de permissão e criação da pasta (AC 1–3) | Design | Verified |
| PASTA-02 | P1: Permissão e pasta — falha de gravação e arquivos não .md (AC 4, 5) | Design | Verified |
| TAG-01 | P1: Tags — reconhecimento de tags (AC 1, 2, 7) | Design | Verified |
| TAG-02 | P1: Tags — gaveta com árvore e contagens (AC 3, 4, 8) | Design | Verified |
| TAG-03 | P1: Tags — filtrar lista por tag e Sem tag (AC 5, 6) | Design | Verified |
| LIX-01 | P1: Lixeira — mover e desfazer (AC 1–3) | Design | Verified |
| LIX-02 | P1: Lixeira — listar, restaurar, apagar, esvaziar, vazio (AC 4–10) | Design | Verified |
| EDIT-01 | P2: Editor — realce de markdown e tags (AC 1–7) | Design | Verified |
| EDIT-02 | P2: Editor — barra de formatação (AC 8–13) | Design | Verified |
| EDIT-03 | P2: Editor — continuação de listas (AC 14, 15) | Design | Verified |
| TEMA-01 | P2: Tema do sistema (AC 1–4) | Design | Verified |

**Coverage:** 16 total, 16 mapped to tasks, 0 unmapped

---

## Success Criteria

- [ ] Uma nota criada no celular aparece como `.md` legível no Obsidian do PC após o Syncthing sincronizar.
- [ ] Nenhuma nota é perdida ao sair do editor, trocar de app ou girar a tela.
- [ ] Todas as telas do núcleo batem com o design aprovado nos temas claro e escuro.
