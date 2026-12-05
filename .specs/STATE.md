# STATE

## Decisions

### AD-001
- **Decision**: As notas são arquivos `.md` puros em `Documents/Thouthsky/`, a única fonte de verdade, lidos inteiros para a memória (sem banco nem cache).
- **Reason**: O usuário quer sincronizar por Syncthing e abrir no Obsidian; sem cache, nada fica dessincronizado.
- **Trade-off**: Não há metadados (fixar, arquivar etc. vão ter que viver no texto ou num arquivo à parte); a leitura fica lenta com milhares de notas.
- **Scope**: Todas as funcionalidades que leem ou gravam notas.
- **Date**: 2026-11-18
- **Status**: active

### AD-002
- **Decision**: O acesso à pasta é pela permissão `MANAGE_EXTERNAL_STORAGE` (pasta fixa), não pelo seletor de pastas (SAF).
- **Reason**: Escolha do usuário pela pasta fixa; `java.io.File` é simples e rápido.
- **Trade-off**: Publicar na Play Store exige justificativa ou a migração para o SAF.
- **Scope**: `data/NoteFileStore`, `platform/StoragePermission`.
- **Date**: 2026-11-18
- **Status**: active

### AD-003
- **Decision**: Kotlin + Jetpack Compose, módulo único, injeção manual; a lógica fica em `domain/`, em Kotlin puro testado na JVM, e as telas são testadas com Robolectric.
- **Reason**: Escolha do usuário pela tecnologia; gates rodam sem aparelho.
- **Trade-off**: Sem multiplataforma; o Robolectric não pega diferenças de aparelho real.
- **Scope**: Projeto inteiro.
- **Date**: 2026-11-18
- **Status**: active

### AD-004
- **Decision**: Metadados das notas (fixada, bloqueada) ficam em `Documents/Thouthsky/.thouthsky.json`, chaveados pelo nome do arquivo (`.lixeira/<nome>` para notas na lixeira); os `.md` nunca recebem metadados.
- **Reason**: Decisão do usuário; mantém os `.md` limpos para o Obsidian e o Syncthing sincroniza o JSON junto.
- **Trade-off**: Renomear um `.md` fora do app (ex.: no Obsidian) perde a marca dessa nota; o bloqueio não criptografa o conteúdo.
- **Scope**: Toda funcionalidade que guarda estado por nota (fixar, bloquear e futuras como arquivar).
- **Date**: 2026-11-19
- **Status**: active

### AD-005
- **Decision**: O app usa um único tema escolhido pelo usuário (padrão Papel) e não segue o modo claro/escuro do Android; a tela Temas só tem os cartões, sem ☀/☾ nem textos sobre modo claro/escuro.
- **Reason**: Decisão do usuário (2026-11-20).
- **Trade-off**: Quem usa o Android no modo escuro vê o app claro até escolher outro tema.
- **Scope**: Tema de todo o app (substitui a decisão de 2026-11-18 de seguir o sistema; notas-nucleo TEMA-01 e configuracoes TEMA-02 atualizados).
- **Date**: 2026-11-20
- **Status**: active

### AD-006
- **Decision**: O nome do app é Thoughtsky (rótulo, telas, backups `Thoughtsky-backup-*.zip`) e a pasta das notas é Documents/Thoughtsky. Na abertura, uma Documents/Thouthsky antiga é renomeada para Thoughtsky só quando a nova não existe ou só tem as marcas do Syncthing (`.stfolder`, `.stversions`, `.stignore`, que ficam); se as duas têm arquivos, o app continua em Thouthsky sem misturar nada (o usuário limpa a Thoughtsky antiga do Flutter antes). O pacote `dev.thouthsky.app` e o `.thouthsky.json` não mudam.
- **Reason**: Ajuste de uso do usuário (2026-11-22): "o correto é thoughtsky". A Documents/Thoughtsky do celular é a pasta antiga do app Flutter, sincronizada pelo Syncthing.
- **Trade-off**: Enquanto a Thoughtsky antiga tiver arquivos, as notas seguem em Thouthsky.
- **Scope**: `data/NotesFolder.kt`, `AppContainer`.
- **Date**: 2026-11-22
- **Status**: active

### AD-007
- **Decision**: Anexos ficam em `anexos/` dentro da pasta das notas, com o nome original (` 2`, ` 3`… se repetido). A nota cita com markdown padrão relativo à pasta das notas: imagem `![](anexos/<nome>)`, outro arquivo `[<nome>](anexos/<nome>)`, espaços como `%20`. `![[…]]` e URLs não são anexos.
- **Reason**: Spec anexos (2026-11-23): o `.md` continua legível em qualquer leitor, e o Obsidian mostra as imagens.
- **Trade-off**: O app ignora os embeds `![[…]]` do Obsidian.
- **Scope**: `domain/Attachments.kt`, `data/AttachmentStore.kt`, e qualquer funcionalidade futura que leia links.
- **Date**: 2026-11-23
- **Status**: active

### AD-008
- **Decision**: Links entre notas são `[[nome]]` e `[[nome|texto]]` no `.md`; o nome é comparado, sem diferenciar maiúsculas, com o nome do arquivo sem `.md` (`baseFileName` do alvo). Quando um salvamento renomeia o arquivo, `NoteRepository.save` reescreve, sob o `Mutex`, os links de todas as notas (inclusive bloqueadas, arquivadas e na lixeira), mantendo a data de modificação delas. Não há índice nem cache de links.
- **Reason**: Spec links (2026-11-23): o `.md` fica compatível com o Obsidian e nenhum link quebra ao mudar um título.
- **Trade-off**: Renomear mexe em vários `.md` de uma vez (o Syncthing sincroniza todos); uma nota que falhar ao gravar fica com o link antigo; links para `Nota#Seção` não funcionam.
- **Scope**: `domain/Links.kt`, `data/NoteRepository.kt`, e qualquer funcionalidade futura que leia ou renomeie notas.
- **Date**: 2026-11-23
- **Status**: active

## Handoff

- **Feature**: `links` (links entre notas `[[…]]`): Execute concluído na branch `feat/links` (22 de 22 tarefas), PR aberto para a `main`.
- **Phase / Task**: Validate, ainda não iniciado. Build gate passou: 1216 testes (linha de base 1075), lint com 0 erros, `assembleDebug` ok.
- **Next step**: validação da feature e UAT no celular. O layout de texto do Robolectric não tem largura real de glifos, então estes pontos só se confirmam no aparelho: tocar no texto de um link abre a nota sem mover o cursor; tocar ao lado do link e o toque longo põem o cursor/selecionam como no texto comum; o sublinhado tracejado do link quebrado fica sob o texto certo (inclusive com quebra de linha e anexos acima); Voltar de uma nota aberta por link volta à de origem.
- **Desvios do design** (registrar na validação):
  - A busca comparava o texto cru do `.md`, não o `plainBodyOf` como o design supunha; agora compara `withLinksShown(text)` (só os links trocados pelo texto exibido), o que cumpre LINK-05 AC 4 e 5 sem mudar o resto da busca.
  - `highlight` não ganhou `linkExists`: a cor é a mesma para link achado e quebrado; o tracejado é desenhado no `drawBehind` do editor a partir de `brokenLinkRanges`, exposto em semântica (`BrokenLinkRanges`) para os testes.
  - `linkUnderTap` não usa `slop` e recebe a geometria por `TapGeometry`, testada com uma grade monoespaçada.
  - O campo do editor ganhou uma ação de acessibilidade "Abrir link <texto>" por link (TalkBack e testes de tela).
  - Renomear para um nome com `[` ou `]` não reescreve links (evita `[[C [[x]]]]`).
  - `NoteLink` não tem `targetStart` (o modelo de dados do design também não).
- **Blockers**: none
- **Uncommitted files**: none
- **Branch**: feat/links
