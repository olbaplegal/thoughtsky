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

## Handoff

- **Feature**: anexos (imagens e anexos), concluída e verificada: 17 tarefas (ac89f5b..75404ec), mais as correções da verificação (afb255c, 8f24c73). Verifier PASS na iteração 2, `validation.md` escrito.
- **Phase / Task**: Execute concluído; 1075 testes passando, lint OK. Requisitos ANX-01..07 em Verified.
- **Next step**: UAT no celular com o APK novo. A lista de 7 itens está em `.specs/features/anexos/validation.md` (seção "Device UAT list"): seletores reais, câmera, PDF, foto de 12 MP, miniatura, cursor na linha da imagem, backup/restauração. Abrir o mesmo `.md` no Obsidian. Depois disso, a próxima funcionalidade: Duplicar / Somente leitura / Buscar na nota, links `[[…]]` ou release assinada.
- **Blockers**: none (o celular não estava conectado ao adb no fim da sessão)
- **Uncommitted files**: none
- **Branch**: main
