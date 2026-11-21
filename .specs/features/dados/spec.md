# Dados: Backup, Restaurar, Importar e Avançado — Specification

## Problem Statement

O usuário quer, como no Bear (`~/dmp/desing-bear2`, fotos 6, 7 e 9), fazer backup de todas as notas e restaurá-lo, importar arquivos de texto como notas e ter uma tela Avançado com as opções que fazem sentido no Thouthsky. Os pontos de entrada ficam no menu ⋮ da gaveta (funcionalidade `visual-bear`) e em Configurações.

## Goals

- [ ] Guardar uma cópia de todas as notas num único arquivo e recuperá-la sem perder nenhuma nota existente.
- [ ] Trazer notas de fora (.md e .txt) para o app em poucos toques.
- [ ] Zerar ou levar as configurações do app sem tocar nas notas.

## Out of Scope

| Feature | Reason |
| ------- | ------ |
| Backup automático/agendado | Não pedido |
| Histórico de arquivo, banco de dados, token de API, notas de boas-vindas (foto 6) | Sem correspondência no Thouthsky (escolha do usuário: Avançado parcial) |
| Excluir a senha das notas (foto 6) | O bloqueio usa a credencial do Android; não há senha própria |
| Importar de outros formatos (Evernote, .docx, .html) | Só .md e .txt nesta rodada |
| Backup das configurações dentro do zip | As configurações têm o "Compartilhar dados do aplicativo" próprio |

---

## Assumptions & Open Questions

| Assumption / decision | Chosen default | Rationale | Confirmed? |
| --------------------- | -------------- | --------- | ---------- |
| Itens desta rodada | Backup, Restaurar backup, Importar notas (com as opções da foto 9) e Avançado parcial (Compartilhar e Excluir dados do aplicativo) | Escolha do usuário (2026-11-20) | y |
| Formato do backup | Um `.zip` com todas as notas `*.md`, a pasta `.lixeira/` e o `.thouthsky.json`, nos mesmos caminhos da pasta | Fácil de abrir em qualquer computador | n |
| Nome do backup | `Thouthsky-backup-AAAA-MM-DD.zip` (data do dia), salvo pelo "Salvar como" do Android | Usuário escolhe onde guardar | n |
| Restaurar | Abre o seletor de arquivo do Android (só `.zip`); pede confirmação "Restaurar o backup? As notas atuais são mantidas."; junta ao que existe sem apagar nada: arquivo com nome igual e mesmo conteúdo é ignorado, com conteúdo diferente entra com ` 2`, ` 3`…; as marcas (fixada, bloqueada, arquivada) do backup valem para as notas restauradas | Nunca perder nota existente | n |
| Zip inválido | "Este arquivo não é um backup do Thouthsky." e nada muda | Erro claro | n |
| Importar notas | Abre o seletor do Android com várias seleções (`.md` e `.txt`); cada arquivo vira uma nota na pasta com o nome pela regra do título; ao terminar mostra "N notas importadas" | Igual ao Bear | n |
| Singular nas mensagens de importação | "1 nota importada" e "1 nota importada, 1 com erro" quando o número é 1; plural nos demais casos ("2 notas importadas", "0 notas importadas, 2 com erro") | Português correto | y |
| Marcas de um backup com `.thouthsky.json` inválido | O app não consegue saber quais notas estavam bloqueadas, então toda nota que o restaurar grava entra bloqueada; as notas já existentes e as marcas atuais não mudam | Nenhuma nota bloqueada pode aparecer desbloqueada; o usuário desbloqueia as que quiser | n |
| Tipos aceitos ao restaurar | O seletor oferece arquivos `application/zip`, `application/x-zip-compressed` e `application/octet-stream`, porque alguns apps marcam o zip com esses tipos | Garantir que o backup apareça no seletor | y |
| Tipos aceitos ao importar | O seletor oferece `text/markdown`, `text/plain`, `text/*` e `application/octet-stream`; só arquivos terminados em `.md` ou `.txt` (sem diferenciar maiúsculas) são importados; os outros contam como erro na mensagem | Alguns apps marcam o `.md` como `application/octet-stream`; Out of Scope limita a importação a `.md` e `.txt` | n |
| Opções de importação | Tela Configurações › Importação com "Usar nome do arquivo como título" (padrão desligada: quando ligada, o nome do arquivo sem extensão entra como primeira linha `# Nome`, salvo se a primeira linha já for igual) e "Evitar etiquetas involuntárias" (padrão desligada: quando ligada, todo `#` que formaria uma tag no texto importado vira `\#`, e o app passa a não reconhecer `\#palavra` como tag), mais o atalho "Importar notas" | desing-bear2 foto 9; "Usar primeira linha como título" não entra porque no Thouthsky o título já é sempre a primeira linha | n |
| Tela Avançado | Configurações › Avançado com "Compartilhar dados do aplicativo" (envia pelo compartilhamento do Android um `thouthsky-configuracoes.json` com todas as opções) e "Excluir dados do aplicativo" (com confirmação, volta todas as configurações ao padrão; não toca em notas, lixeira nem `.thouthsky.json`) | Avançado parcial escolhido pelo usuário | n |
| Confirmação de "Excluir dados do aplicativo" | Título "Excluir dados do aplicativo?", texto "Todas as configurações voltam ao padrão. As notas não mudam." e os botões "Excluir" e "Cancelar" | Deixa claro que as notas não são apagadas | n |
| Lista de Configurações | Passa a ter Geral, Tipografia, Temas, Privacidade, Importação e Avançado, nesta ordem | Foto 8 do Bear + novas telas | n |
| Falhas de arquivo | Backup: "Não foi possível fazer o backup."; restaurar: "Não foi possível restaurar o backup."; importar: arquivos que falham são pulados e a mensagem final diz "N notas importadas, M com erro" | Erros claros, sem fechar o app | n |

**Open questions:** none - all resolved or logged above.

---

## User Stories

### P1: Backup ⭐ MVP

**User Story**: Como usuário, quero salvar todas as notas num único arquivo.

**Why P1**: Escolha do usuário.

**Acceptance Criteria**:

1. WHEN o usuário escolhe "Fazer backup de todas as notas" THEN o app SHALL abrir o "Salvar como" com o nome `Thouthsky-backup-AAAA-MM-DD.zip`.
2. WHEN o usuário confirma THEN o app SHALL gravar um `.zip` com todos os `.md` da pasta, os da `.lixeira/` e o `.thouthsky.json`, nos mesmos caminhos, e mostrar "Backup concluído".
3. IF o usuário cancela THEN o app SHALL não gravar nada e não mostrar mensagem.
4. IF a gravação falha THEN o app SHALL mostrar "Não foi possível fazer o backup.".
5. The backup SHALL não alterar nenhum arquivo da pasta de notas.

**Independent Test**: Fazer backup e abrir o .zip no PC: as notas, a lixeira e o `.thouthsky.json` estão lá.

---

### P1: Restaurar backup ⭐ MVP

**User Story**: Como usuário, quero recuperar as notas de um backup sem perder as atuais.

**Why P1**: Escolha do usuário.

**Acceptance Criteria**:

1. WHEN o usuário escolhe "Restaurar backup" THEN o app SHALL abrir o seletor de arquivo do Android para arquivos zip (`application/zip`, `application/x-zip-compressed` ou `application/octet-stream`).
2. WHEN um arquivo é escolhido THEN o app SHALL pedir "Restaurar o backup? As notas atuais são mantidas." com "Restaurar" e "Cancelar".
3. WHEN o usuário confirma THEN o app SHALL copiar as notas e a lixeira do backup para a pasta sem apagar nada; arquivos iguais SHALL ser ignorados e arquivos com o mesmo nome e conteúdo diferente SHALL entrar com ` 2`, ` 3`…
4. WHEN a restauração termina THEN as marcas fixada/bloqueada/arquivada do backup SHALL valer para as notas restauradas (com os nomes finais) e a lista SHALL ser recarregada, com a mensagem "Backup restaurado".
5. IF o arquivo não é um backup válido (sem nenhum `.md` nem `.thouthsky.json`, ou zip corrompido) THEN o app SHALL mostrar "Este arquivo não é um backup do Thouthsky." e não mudar nada.
6. IF a cópia falha no meio THEN o app SHALL mostrar "Não foi possível restaurar o backup." e manter o que já existia.

**Independent Test**: Fazer backup, apagar uma nota para sempre, mudar outra, restaurar: a apagada volta, a mudada fica e a versão do backup entra como " 2".

---

### P1: Importar notas ⭐ MVP

**User Story**: Como usuário, quero trazer arquivos .md e .txt para o app.

**Why P1**: Escolha do usuário.

**Acceptance Criteria**:

1. WHEN o usuário escolhe "Importar notas" (no ⋮ da gaveta ou em Configurações › Importação) THEN o app SHALL abrir o seletor do Android permitindo escolher vários `.md` e `.txt`.
2. WHEN os arquivos são escolhidos THEN o app SHALL criar uma nota por arquivo com o texto dele, com o nome pela regra do título (e ` 2`, ` 3`… em colisões).
3. WHILE "Usar nome do arquivo como título" está ligada o app SHALL pôr `# <nome do arquivo sem extensão>` como primeira linha, a menos que a primeira linha já seja esse título.
4. WHILE "Evitar etiquetas involuntárias" está ligada o app SHALL escrever `\#` no lugar de cada `#` do texto importado que formaria uma tag.
5. The app SHALL não reconhecer `\#palavra` como tag em nenhum lugar (gaveta, busca, realce).
6. WHEN a importação termina THEN o app SHALL mostrar "N notas importadas" (ou "N notas importadas, M com erro") e a lista SHALL mostrar as novas notas.
7. The tela Configurações › Importação SHALL mostrar as duas chaves (padrão desligadas) e o atalho "Importar notas".

**Independent Test**: Importar `ideias.txt` e `plano.md`; com "Usar nome do arquivo como título", a nota de `ideias.txt` começa com `# ideias`.

---

### P2: Avançado

**User Story**: Como usuário, quero levar ou zerar as configurações do app.

**Why P2**: Escolha do usuário (parcial).

**Acceptance Criteria**:

1. The lista de Configurações SHALL mostrar Geral, Tipografia, Temas, Privacidade, Importação e Avançado, nesta ordem.
2. WHEN o usuário toca em "Compartilhar dados do aplicativo" THEN o app SHALL abrir o compartilhamento do Android com o arquivo `thouthsky-configuracoes.json` contendo todas as opções.
3. WHEN o usuário toca em "Excluir dados do aplicativo" e confirma THEN o app SHALL voltar todas as configurações ao padrão.
4. The "Excluir dados do aplicativo" SHALL não apagar nem alterar notas, lixeira ou `.thouthsky.json`.

**Independent Test**: Mudar o tema e a fonte, excluir os dados do aplicativo, ver Papel e Literata de volta e as notas intactas.

---

## Edge Cases

- WHEN o backup é feito com a lixeira vazia THEN o `.zip` SHALL conter só as notas e o `.thouthsky.json`.
- IF o zip tem caminhos fora da pasta (ex.: `../x.md`) THEN o app SHALL ignorar esses itens (proteção contra zip malicioso).
- IF um arquivo importado não é UTF-8 válido THEN o app SHALL importá-lo trocando os bytes inválidos por `�`, como na leitura normal.
- WHEN o mesmo arquivo é importado duas vezes THEN a segunda SHALL entrar com ` 2`.
- IF a gravação das marcas falha ou o `.thouthsky.json` do backup é inválido THEN nenhuma nota bloqueada no backup SHALL aparecer desbloqueada no app.
- WHEN o mesmo backup é restaurado mais de uma vez THEN o app SHALL não criar cópias novas: uma nota do backup é ignorada se já existir nota com o mesmo conteúdo com o mesmo nome ou com o nome seguido de ` 2`, ` 3`… (restaurar é idempotente).

---

## Requirement Traceability

| Requirement ID | Story | Phase | Status |
| -------------- | ----- | ----- | ------ |
| BKP-01 | P1: Backup (AC 1–5 + edge case) | Execute | Implementing |
| BKP-02 | P1: Restaurar backup (AC 1–6 + edge case de caminhos) | Execute | Implementing |
| IMP-01 | P1: Importar notas (AC 1–7 + edge cases) | Execute | Implementing |
| ADV-01 | P2: Avançado (AC 1–4) | Execute | Implementing |

**Coverage:** 4 total, 0 mapped to tasks, 4 unmapped ⚠️

---

## Success Criteria

- [ ] Fazer backup e restaurar nunca apaga uma nota existente.
- [ ] Importar 10 arquivos de uma vez cria 10 notas.
- [ ] Excluir os dados do aplicativo nunca toca nas notas.
