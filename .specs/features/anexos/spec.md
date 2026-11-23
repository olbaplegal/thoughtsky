# Imagens e Anexos — Specification

## Problem Statement

Hoje uma nota só guarda texto. O usuário quer pôr fotos e arquivos (PDF, áudio, documentos) dentro das notas, como no Bear: a imagem aparece no meio do texto e o arquivo aparece como um cartão que abre no app do sistema. A barra do editor também fica mais enxuta: saem os botões "Tag" e "Esconder teclado" e entra "Anexar". Tudo continua em arquivos comuns: o `.md` guarda só o link, em markdown padrão, e o arquivo fica numa pasta ao lado das notas, de modo que o Obsidian também mostre as imagens.

## Goals

- [ ] Inserir na nota uma imagem da galeria, uma foto da câmera ou qualquer arquivo, em no máximo 3 toques a partir do editor (Anexar → origem → arquivo).
- [ ] A barra do editor tem 5 botões: Desfazer, Refazer, Anexar, Formatação, Estilos.
- [ ] A imagem aparece desenhada dentro do editor, na largura do texto; o arquivo aparece como cartão com ícone e nome.
- [ ] O `.md` fica legível em qualquer leitor de markdown (`![](anexos/foto.jpg)`), e os anexos entram no backup.

## Out of Scope

| Feature | Reason |
| ------- | ------ |
| Embeds do Obsidian `![[foto.jpg]]` | O usuário escolheu markdown padrão; `![[…]]` continua como texto comum |
| Imagens da internet (`![](https://…)`) | Precisaria de rede e cache; continuam como texto comum |
| Receber imagem pelo "Compartilhar" de outro app | Não escolhido nesta funcionalidade |
| Comprimir ou redimensionar a imagem ao anexar | O arquivo é copiado como está |
| Editar, recortar ou girar imagens | Não pedido |
| Anexos no PDF, no texto copiado ou no Compartilhar da nota | Essas saídas continuam só com o texto |
| GIF animado | O GIF aparece parado (primeiro quadro) |
| Criptografar anexos de notas bloqueadas | O bloqueio não criptografa (decisão travada) |

---

## Assumptions & Open Questions

| Assumption / decision | Chosen default | Rationale | Confirmed? |
| --------------------- | -------------- | --------- | ---------- |
| Sintaxe no `.md` | Imagem: `![](anexos/<nome>)`; outro arquivo: `[<nome>](anexos/<nome>)`; espaços no caminho viram `%20` | Escolha do usuário (markdown padrão); `%20` é o que o Obsidian entende | y |
| Pasta dos anexos | `anexos/` dentro da pasta das notas (Documents/Thoughtsky/anexos), criada no primeiro anexo | Junto das notas, segue nos backups e na pasta sincronizada | n |
| Nome do arquivo copiado | O nome original do arquivo; se já existe na pasta, `nome 2.ext`, `nome 3.ext`… (sem diferenciar maiúsculas). Foto da câmera: `Foto AAAA-MM-DD HH-mm-ss.jpg` | Mesmo padrão dos nomes de nota | n |
| Mesmo arquivo anexado duas vezes | Gera uma segunda cópia (`nome 2.ext`); não há deduplicação | Simples e previsível | n |
| Cópia | Byte a byte, sem compressão | Fora de escopo comprimir | n |
| O que é imagem | Extensões `png`, `jpg`, `jpeg`, `gif`, `webp`, `bmp`, `heic`, `heif` (sem diferenciar maiúsculas); qualquer outra vira cartão | Formatos que o Android decodifica | n |
| Onde inserir no app | Botão novo "Anexar" (ícone de clipe) na barra do editor, entre Refazer e Formatação, no grupo da direita junto de Formatação e Estilos (ajuste de uso 2026-11-23); tocar abre um cartão acima da barra com "Imagem" (galeria), "Câmera" e "Arquivo". Tocar em Anexar de novo, ou abrir Formatação/Estilos, fecha o cartão | Escolha do usuário (opção B): anexar tem botão próprio, separado da formatação | y |
| Barra do editor | Saem "Tag" e "Esconder teclado"; a barra fica Desfazer, Refazer, Anexar, Formatação, Estilos | Pedido do usuário | y |
| Tags sem o botão | Digitar `#` pelo teclado continua criando a tag e mostrando as sugestões (já funciona hoje: as sugestões dependem só do texto) | Pedido do usuário | y |
| Esconder o teclado sem o botão | O gesto/botão Voltar do Android esconde o teclado, e o editor perde o foco como hoje | O botão era redundante | n |
| Opção "Adicionar tags em" (Configurações) | Removida: só valia para o botão Tag. Um valor salvo antes é ignorado | Opção sem efeito confunde | n |
| Onde o link entra no texto | Numa linha própria: na linha do cursor se ela está vazia; senão, numa linha nova logo abaixo dela. O cursor vai para o início da linha seguinte ao link (criada se não existir) | A imagem ocupa a linha toda | n |
| Tamanho da imagem no editor | Largura do texto, proporção mantida, altura máxima de 400dp (mais alta: reduzida para caber em 400dp, centralizada) | Uma foto em pé não ocupa a tela toda | n |
| Markup da imagem | A linha mostra só a imagem; com o cursor na linha, o texto `![](…)` aparece numa linha acima da imagem | Mesma regra dos símbolos de markdown (só sob o cursor) | n |
| Toque na imagem ou no cartão | Abre o arquivo no app do sistema (visualizador de imagens, leitor de PDF…) | Como no Bear | n |
| Toque longo na imagem ou no cartão | Menu com "Abrir" e "Remover da nota"; "Remover da nota" apaga a linha do link (é desfazível com Desfazer) | Forma descobrível de tirar o anexo | n |
| Arquivo dos anexos ao remover/apagar | Remover da nota ou mandar a nota para a lixeira não apaga o arquivo; "Apagar para sempre" e "Esvaziar lixeira" apagam de `anexos/` os arquivos que nenhuma nota (nem da lixeira) cita mais | O Desfazer e a lixeira continuam funcionando; não sobra lixo | n |
| Arquivo citado não encontrado | Cartão "Arquivo não encontrado" com o nome; tocar não faz nada | Nota vinda do Obsidian ou com anexo apagado fora do app | n |
| Caminho relativo | O caminho do link é relativo à pasta das notas (também para notas na lixeira) | Todas as notas ficam na raiz da pasta | n |
| Miniatura na lista | A primeira imagem da nota aparece como miniatura quadrada de 48dp à direita do cartão da nota; nota bloqueada não mostra miniatura | Como no Bear; nota bloqueada não revela conteúdo | n |
| Prévia da lista | Links de imagem somem da prévia; links de arquivo aparecem só com o nome (o texto entre colchetes) | A prévia é texto limpo | n |
| Backup | O zip inclui todos os arquivos de `anexos/` como `anexos/<nome>` | Backup completo | n |
| Restaurar | Arquivos de `anexos/` do backup que não existem na pasta são copiados; um que já existe (mesmo nome) é mantido como está | Não sobrescreve nada | n |
| Câmera | Usa o app de câmera do sistema; não pede permissão de câmera ao app | Intent de captura não precisa da permissão | n |

**Open questions:** none - all resolved or logged above (required before the spec is confirmed).

---

## User Stories

### P1: Inserir e ver uma imagem da galeria ⭐ MVP

**User Story**: Como quem escreve notas, quero pôr uma foto da galeria na nota e vê-la no meio do texto, para guardar imagens junto das ideias.

**Why P1**: É o núcleo da funcionalidade.

**Acceptance Criteria**:

1. WHEN o usuário toca em "Anexar" na barra do editor THEN o editor SHALL mostrar acima da barra um cartão com "Imagem", "Câmera" e "Arquivo", nessa ordem.
2. WHEN o usuário toca em "Imagem" no cartão de anexar THEN o editor SHALL abrir o seletor de fotos do Android limitado a imagens.
3. WHEN o usuário escolhe uma imagem `praia.jpg` e `anexos/praia.jpg` não existe THEN o app SHALL copiar o arquivo byte a byte para `anexos/praia.jpg` na pasta das notas.
4. WHEN o usuário escolhe uma imagem cujo nome já existe em `anexos/` THEN o app SHALL copiá-la como `nome 2.ext` (ou o primeiro `nome N.ext` livre, sem diferenciar maiúsculas).
5. WHEN a imagem foi copiada como `anexos/<nome>` THEN o editor SHALL inserir `![](anexos/<nome>)`, com espaços escritos como `%20`, numa linha própria segundo a regra de "Onde o link entra no texto", e salvar a nota.
6. WHILE uma linha contém só um link de imagem para um arquivo que existe e o cursor não está nessa linha o editor SHALL desenhar a imagem no lugar do texto, na largura do texto, com a proporção mantida e altura de no máximo 400dp.
7. WHILE o cursor está numa linha de imagem o editor SHALL mostrar o texto `![](…)` numa linha acima da imagem.
8. WHEN o usuário cancela o seletor de fotos THEN o editor SHALL deixar o texto como estava.
9. IF a cópia do arquivo falha THEN o editor SHALL mostrar "Não foi possível anexar o arquivo" e deixar o texto como estava.

**Independent Test**: Abrir uma nota, Anexar → Imagem, escolher uma foto: a foto aparece no texto, `anexos/` tem o arquivo e o `.md` tem `![](anexos/…)`.

---

### P1: Barra do editor mais enxuta ⭐ MVP

**User Story**: Como quem escreve, quero uma barra só com o que uso, para achar os botões mais rápido.

**Why P1**: O botão Anexar entra nessa barra; os dois que saem não fazem falta.

**Acceptance Criteria**:

1. WHILE o editor está focado a barra SHALL mostrar exatamente 5 botões, nesta ordem: "Desfazer", "Refazer", "Anexar", "Formatação", "Estilos".
2. The barra do editor SHALL não ter os botões "Tag" nem "Esconder teclado".
3. WHEN o usuário digita `#` seguido de uma letra pelo teclado THEN o editor SHALL mostrar as sugestões de tags como hoje.
4. WHILE o cartão de anexar está aberto, WHEN o usuário toca em "Formatação" ou "Estilos" THEN o editor SHALL fechar o cartão de anexar e abrir o painel tocado.
5. The tela de Configurações SHALL não ter a opção "Adicionar tags em".

**Independent Test**: Abrir uma nota e contar 5 botões na barra; digitar `#ide` e ver as sugestões.

---

### P1: Anexar outros arquivos como cartão ⭐ MVP

**User Story**: Como quem escreve notas, quero anexar um PDF ou outro arquivo e abri-lo pela nota.

**Why P1**: Escolhido pelo usuário junto das imagens.

**Acceptance Criteria**:

1. WHEN o usuário toca em "Arquivo" THEN o editor SHALL abrir o seletor de documentos do Android aceitando qualquer tipo.
2. WHEN o usuário escolhe um arquivo que não é imagem (ex.: `contrato.pdf`) THEN o app SHALL copiá-lo para `anexos/` com a mesma regra de nomes e o editor SHALL inserir `[contrato.pdf](anexos/contrato.pdf)` numa linha própria.
3. WHEN o usuário escolhe pelo "Arquivo" um arquivo que é imagem THEN o editor SHALL inserir um link de imagem `![](anexos/<nome>)`.
4. WHILE uma linha contém só um link para um arquivo de `anexos/` que não é imagem e o cursor não está nessa linha o editor SHALL desenhar no lugar do texto um cartão com um ícone de arquivo e o nome do arquivo.

**Independent Test**: Anexar → Arquivo, escolher um PDF: aparece um cartão "contrato.pdf"; tocar nele abre o leitor de PDF.

---

### P1: Abrir e remover um anexo ⭐ MVP

**User Story**: Como quem lê a nota, quero abrir a imagem ou o arquivo em tela cheia e poder tirá-lo da nota.

**Why P1**: Sem abrir e remover, o anexo vira um peso morto.

**Acceptance Criteria**:

1. WHEN o usuário toca numa imagem ou num cartão de arquivo THEN o app SHALL abrir o arquivo no app do sistema para o tipo dele.
2. IF nenhum app do sistema abre o tipo do arquivo THEN o app SHALL mostrar "Nenhum app para abrir este arquivo".
3. WHEN o usuário segura uma imagem ou um cartão de arquivo THEN o editor SHALL mostrar um menu com "Abrir" e "Remover da nota".
4. WHEN o usuário toca em "Remover da nota" THEN o editor SHALL apagar a linha do link e o arquivo SHALL continuar em `anexos/`.
5. WHEN o usuário toca em Desfazer logo depois de "Remover da nota" THEN o editor SHALL devolver a linha do link e a imagem ou cartão SHALL aparecer de novo.
6. IF o link aponta para um arquivo de `anexos/` que não existe THEN o editor SHALL desenhar um cartão "Arquivo não encontrado" com o nome do arquivo, e tocar nele SHALL não abrir nada.

**Independent Test**: Tocar numa foto abre o visualizador; segurar → Remover da nota tira a foto; Desfazer a traz de volta.

---

### P2: Foto da câmera

**User Story**: Como quem anota na rua, quero tirar uma foto direto para a nota.

**Why P2**: Escolhido pelo usuário; a galeria já cobre o caso base.

**Acceptance Criteria**:

1. WHEN o usuário toca em "Câmera" THEN o editor SHALL abrir o app de câmera do sistema para tirar uma foto.
2. WHEN a foto é tirada THEN o app SHALL salvá-la como `anexos/Foto AAAA-MM-DD HH-mm-ss.jpg` (hora local da captura) e o editor SHALL inserir o link de imagem dela.
3. WHEN o usuário volta da câmera sem tirar foto THEN o editor SHALL deixar o texto como estava e não SHALL criar arquivo em `anexos/`.
4. IF o aparelho não tem app de câmera THEN o editor SHALL mostrar "Nenhum app de câmera".

**Independent Test**: Anexar → Câmera, tirar foto: aparece na nota com nome `Foto 2026-…jpg`.

---

### P2: Miniatura e prévia na lista

**User Story**: Como quem procura uma nota, quero ver a foto dela na lista.

**Why P2**: Ajuda a reconhecer a nota; não é necessário para anexar.

**Acceptance Criteria**:

1. WHEN uma nota tem pelo menos um link de imagem para um arquivo que existe THEN o cartão dela na lista SHALL mostrar a primeira imagem como miniatura quadrada de 48dp, recortada no centro, à direita do texto.
2. WHILE a nota está bloqueada o cartão dela SHALL não mostrar miniatura.
3. The prévia da lista SHALL omitir os links de imagem e SHALL mostrar os links de arquivo só pelo texto entre colchetes.

**Independent Test**: Uma nota com foto mostra a miniatura na lista; bloqueá-la esconde a miniatura.

---

### P2: Anexos no backup e na lixeira

**User Story**: Como dono das notas, quero que os anexos sigam no backup e não sobrem arquivos órfãos.

**Why P2**: Integridade dos dados; não impede anexar.

**Acceptance Criteria**:

1. WHEN o usuário faz um backup THEN o zip SHALL conter cada arquivo de `anexos/` como `anexos/<nome>`, byte a byte.
2. WHEN o usuário restaura um backup THEN o app SHALL copiar para `anexos/` cada anexo do zip cujo nome não existe lá e SHALL manter sem mudança um que já existe.
3. WHEN uma nota vai para a lixeira THEN o app SHALL manter os arquivos que ela cita em `anexos/`.
4. WHEN o usuário apaga uma nota para sempre ou esvazia a lixeira THEN o app SHALL apagar de `anexos/` cada arquivo citado pelas notas apagadas que nenhuma outra nota (da pasta ou da lixeira) cita.

**Independent Test**: Backup com uma foto contém `anexos/foto.jpg`; apagar para sempre a única nota que cita a foto apaga o arquivo.

---

## Edge Cases

- WHEN a linha tem texto além do link de imagem (ex.: `veja ![](anexos/a.jpg)`) THEN o editor SHALL mostrar a linha como texto comum, sem desenhar a imagem.
- IF o arquivo de imagem existe mas não pode ser decodificado THEN o editor SHALL desenhar o cartão de arquivo com o nome dele.
- WHEN o link é `![[x.png]]` ou aponta para `http(s)://` THEN o editor SHALL mostrar a linha como texto comum.
- WHEN a nota está na lixeira (tela da nota da lixeira) THEN o app SHALL desenhar as imagens e cartões da mesma forma, sem menu de toque longo.

---

## Requirement Traceability

| Requirement ID | Story | Phase | Status |
| -------------- | ----- | ----- | ------ |
| ANX-01 | P1: Inserir e ver uma imagem da galeria | - | Verified |
| ANX-02 | P1: Anexar outros arquivos como cartão | - | Verified |
| ANX-07 | P1: Barra do editor mais enxuta | - | Verified |
| ANX-03 | P1: Abrir e remover um anexo | - | Verified |
| ANX-04 | P2: Foto da câmera | - | Verified |
| ANX-05 | P2: Miniatura e prévia na lista | - | Verified |
| ANX-06 | P2: Anexos no backup e na lixeira | - | Verified |

**Coverage:** 7 total, 0 mapped to tasks, 7 unmapped ⚠️

---

## Success Criteria

- [ ] Uma foto da galeria entra na nota em 3 toques (Anexar → Imagem → foto) e aparece desenhada no texto.
- [ ] O mesmo `.md` aberto no Obsidian mostra a imagem.
- [ ] Nenhum arquivo de `anexos/` fica sem nota que o cite depois de "Apagar para sempre" ou "Esvaziar lixeira".
