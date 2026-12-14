# STATE

## Decisions

### AD-001
- **Decision**: As notas são arquivos `.md` puros em `Documents/Thoughtsky/`, a única fonte de verdade, lidos inteiros para a memória (sem banco nem cache).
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
- **Status**: superseded by AD-011

### AD-003
- **Decision**: Kotlin + Jetpack Compose, módulo único, injeção manual; a lógica fica em `domain/`, em Kotlin puro testado na JVM, e as telas são testadas com Robolectric.
- **Reason**: Escolha do usuário pela tecnologia; gates rodam sem aparelho.
- **Trade-off**: Sem multiplataforma; o Robolectric não pega diferenças de aparelho real.
- **Scope**: Projeto inteiro.
- **Date**: 2026-11-18
- **Status**: active

### AD-004
- **Decision**: Metadados das notas (fixada, bloqueada) ficam em `Documents/Thoughtsky/.thoughtsky.json`, chaveados pelo nome do arquivo (`.lixeira/<nome>` para notas na lixeira); os `.md` nunca recebem metadados.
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
- **Decision**: O nome do app é Thoughtsky (rótulo, telas, backups `Thoughtsky-backup-*.zip`) e a pasta das notas é Documents/Thoughtsky. Na abertura, uma Documents/Thouthsky antiga é renomeada para Thoughtsky só quando a nova não existe ou só tem as marcas do Syncthing (`.stfolder`, `.stversions`, `.stignore`, que ficam); se as duas têm arquivos, o app continua em Thouthsky sem misturar nada (o usuário limpa a Thoughtsky antiga do Flutter antes). O pacote e o arquivo de marcas mudaram depois, na AD-009.
- **Reason**: Ajuste de uso do usuário (2026-11-22): "o correto é thoughtsky". A Documents/Thoughtsky do celular é a pasta antiga do app Flutter, sincronizada pelo Syncthing.
- **Trade-off**: Enquanto a Thoughtsky antiga tiver arquivos, as notas seguem em Thouthsky.
- **Scope**: `data/NotesFolder.kt`, `AppContainer`.
- **Date**: 2026-11-22
- **Status**: active

### AD-009
- **Decision**: O nome errado sai de todo lugar: pacote e applicationId `dev.thoughtsky.app` (era `dev.thouthsky.app`), classes `Thoughtsky*`, arquivos do aparelho `thoughtsky_*`, `thoughtsky-configuracoes.json` e o arquivo de marcas `.thoughtsky.json`. Um `.thouthsky.json` antigo é renomeado na primeira leitura ou gravação (se o novo já existe, vale o novo e o antigo fica); a restauração aceita backups com o nome antigo. Ficam com o nome antigo só a pasta `Documents/Thouthsky` (ainda migrada, AD-006) e a pasta local do projeto (`~/cod/thouthsky`); o repositório no GitHub virou `olbaplegal/thoughtsky` (o GitHub redireciona o endereço antigo).
- **Reason**: Pedido do usuário (2026-12-07), antes de publicar na Play Store, onde o applicationId não pode mudar depois.
- **Trade-off**: Para o Android é outro app: as configurações, a última nota e as seções recolhidas do app antigo não passam sozinhas (no celular do usuário foram copiadas pelo adb); o app antigo é desinstalado à mão.
- **Scope**: Projeto inteiro.
- **Date**: 2026-12-07
- **Status**: active

### AD-011
- **Decision**: A pasta das notas é escolhida no seletor de pastas do Android (SAF, `ACTION_OPEN_DOCUMENT_TREE`, permissão persistente), um caminho só; o app não pede mais `MANAGE_EXTERNAL_STORAGE`. Os arquivos passam pela interface `Storage`: `SafStorage` no app, `FileStorage` nos testes; o mesmo teste de contrato (`StorageContractTest`) roda nas duas, a SAF sobre um provedor falso que imita o do Android. "Pasta das notas" em Configurações › Avançado troca a pasta.
- **Reason**: Passo 2 para a Play Store, que restringe o acesso a todos os arquivos; decisão do usuário (2026-12-07).
- **Trade-off**: O SAF não troca um arquivo de forma atômica (grava `<nome>.tmp`, apaga o velho e renomeia), não muda a data de modificação (as notas cujos `[[links]]` mudam num renomear ganham data nova, aceito pelo usuário) e não informa a criação (AD-010). Anexos abrem pelo endereço do documento em vez do FileProvider.
- **Scope**: `data/Storage`, `data/SafStorage`, `platform/FolderAccess`, todos os stores, `PermissionScreen`, `AdvancedSettingsScreen`.
- **Date**: 2026-12-07
- **Status**: active

### AD-010
- **Decision**: A data de criação de cada nota fica no `.thoughtsky.json`, em `"created"` (nome → epoch ms, chaves da lixeira como `.lixeira/<nome>`), gravada na primeira leitura em que o app vê a nota: a que o armazenamento informa ou, sem ela, a de modificação. Daí em diante vale a guardada; ela segue a nota ao renomear, ir para a lixeira e voltar.
- **Reason**: O seletor de pastas (SAF), exigido para a Play Store, não informa a data de criação; decisão do usuário (2026-12-07). As notas que já existiam receberam a data verdadeira numa versão que ainda tinha o acesso a todos os arquivos.
- **Trade-off**: O `.thoughtsky.json` passa a ser regravado quando aparecem notas novas (também as que chegam pelo Syncthing); uma nota criada fora do app fica com a data de modificação de quando o app a viu.
- **Scope**: `NoteMeta`, `MetaStore`, `NoteRepository.reload`.
- **Date**: 2026-12-07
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

- **Feature**: nenhuma em andamento. Entraram na `main` e foram validadas no celular: `links` (PR #1), `selecao` com a contagem à esquerda (PR #2), `titulo-destacado` (PR #3), `numeros-de-linha` (PR #4), `tabelas` (PR #5), `selecao-de-texto` (PR #6) `rolar-esconde-teclado` (PR #8, aprovada pelo usuário no celular em 2026-12-05) e `varias-notas-saida` (PR #9, compartilhar, copiar e exportar várias notas; testada pelo usuário no celular em 2026-12-05); ajuste do `titulo-destacado` (PR #11: altura de linha do título 1,0 e título alinhado ao ícone pelo meio das minúsculas, aprovado pelo usuário no celular em 2026-12-05).
- **Phase / Task**: todas as features do plano concluídas e validadas. Último build gate: 1368 testes, lint com 0 erros, `assembleDebug` ok (2026-12-10, `titulo-obrigatorio`).
- **Validado no celular pelo usuário (2026-12-05)**: busca nas configurações (CFG-03), Perfil e app em português e inglês (PERF-01..04), Ao abrir o app (INI-01), pares automáticos (PAR-01), recolher seções (DOBRA-01), modelos (MOD-01..04) e as escolhas em botão que abre a lista (Idioma, Ao abrir o app, Criar novas notas com, Fonte do texto, Bloquear notas depois de).
- **titulo-obrigatorio (2026-12-10)**: título obrigatório e validado (TITULO-01, TITULO-02), na `main`; falta o usuário conferir no celular os itens de UAT da spec.
- **Next step**: aguardando o próximo pedido do usuário. Todas as tasks do levantamento do Obsidian estão feitas ou tiradas; o próximo pedido sai do backlog abaixo ou é novo.
- **Abandonado**: rolar a tela ao arrastar a alça da seleção até a borda (SELTXT-01, decisão de 2026-12-05). Com um trecho selecionado a tela fica parada.
- **Fluidez do editor (adiado pelo usuário em 2026-12-05)**: medido no celular (120 Hz, nota de 5 parágrafos) com `dumpsys gfxinfo`. Ao rolar com o teclado fechado, 10% dos quadros passam de 19 ms; ao fechar o teclado puxando a nota, de 32 ms. Todos os quadros atrasados são lentos no cálculo da tela (UI thread), não na GPU. Suspeitas e próximos passos, se o usuário retomar:
  1. Gravar um trace do Perfetto rolando com o teclado fechado, para achar o que é recalculado a cada quadro (ícone do título, números das linhas, anexos, desenho do cursor e dos divisores).
  2. Tirar o `BoxWithConstraints` do `EditorScreen` (usado para `minFieldHeight`, TIT-03): ele recompõe todo o editor a cada quadro da animação do teclado.
  3. Se ainda travar ao puxar: esconder o teclado só ao soltar o dedo (muda ROLTEC-01, precisa de aval) e adiar a perda de foco até o fim da animação.
- **Desvios do design de links** (registro):
  - A busca comparava o texto cru do `.md`, não o `plainBodyOf` como o design supunha; agora compara `withLinksShown(text)` (só os links trocados pelo texto exibido), o que cumpre LINK-05 AC 4 e 5 sem mudar o resto da busca.
  - `highlight` não ganhou `linkExists`: a cor é a mesma para link achado e quebrado; o tracejado é desenhado no `drawBehind` do editor a partir de `brokenLinkRanges`, exposto em semântica (`BrokenLinkRanges`) para os testes.
  - `linkUnderTap` não usa `slop` e recebe a geometria por `TapGeometry`, testada com uma grade monoespaçada.
  - O campo do editor ganhou uma ação de acessibilidade "Abrir link <texto>" por link (TalkBack e testes de tela).
  - Renomear para um nome com `[` ou `]` não reescreve links (evita `[[C [[x]]]]`).
  - `NoteLink` não tem `targetStart` (o modelo de dados do design também não).
- **Tasks futuras (levantamento das configurações do Obsidian 1.15.1, escolhidas pelo usuário em 2026-12-05)**: cada uma vira uma task, direto na `main` (desde 2026-12-05), com o plano resumido antes de implementar. Ordem livre.
  1. ~~**Nota ao abrir o app**: configuração para, ao abrir o app, mostrar a lista (como hoje), abrir a última nota aberta ou criar uma nota nova. Esforço baixo.~~ Feita (`ao-abrir`, INI-01).
  3. ~~**Pares automáticos**: digitar `(`, `[` ou `"` fecha o par e deixa o cursor no meio. Esforço baixo.~~ Feita (`pares-automaticos`, PAR-01).
  6. ~~**Modelos**: criar uma nota a partir de um modelo (ex.: "Reunião", "Lista de compras"). Esforço médio.~~ Feita (`modelos`, MOD-01..03). Todas as tasks do levantamento estão feitas ou tiradas.
  7. ~~**Recolher seções**: esconder o conteúdo abaixo de um cabeçalho `#` e mostrar de novo. Esforço médio a alto.~~ Feita (`recolher-secoes`, DOBRA-01).
  - Fora por decisão do usuário: liga/desliga do corretor ortográfico, notas diárias, histórico de versões da nota, pinça mudando a fonte, confirmar antes de excluir e cor de destaque (tiradas em 2026-12-05).
- **Backlog (o que ficou de fora das specs, levantado em 2026-12-05 e conferido no código; mesma numeração da lista mostrada ao usuário)**: ⭐ = ficou de fora só porque dependia de imagens ou de links, que o app agora tem. Feitos e tirados da lista: 4 (várias notas: compartilhar, copiar, exportar; `varias-notas-saida`) e 21 (ordenar na gaveta, já existia); a 36 perdeu o autocompletar de `[[links]]` (feito em `links`).
  - Busca: 6. Destacar o termo buscado dentro da nota ao abri-la · 9. Buscar dentro de uma tag, a partir da tela da tag · 10. Buscar na lixeira
  - Menu da nota (⋮): 11. ⭐ Copiar link da nota (`[[Nome]]`) · 13. Tornar a nota somente leitura · 14. Buscar dentro da nota · 17. Remover etiquetas da nota
  - Editor e markdown: 18. Formatação viva de links `[texto](url)`, como já acontece com `[[…]]` · 19. Esconder os marcadores de lista `- ` e de citação `> `
  - Links entre notas: 22. Links para seção (`[[Nota#Seção]]`) e para bloco (`[[Nota^id]]`) · 23. Mostrar a nota embutida (`![[Nota]]`) · 24. Reconhecer `[texto](Nota.md)` como link de nota
  - Anexos: 29. Comprimir ou redimensionar a imagem ao anexar · 31. GIF animado (hoje aparece parado)
  - Configurações e dados: 34. Backup automático ou agendado
  - Tirados pelo usuário em 2026-12-07: 1 (miniatura da imagem na lista), 2 (arrastar para reordenar), 3 (selecionar todas), 5 (filtro "Com imagem"), 7 (histórico de buscas), 8 (busca com operadores), 12 (duplicar nota), 15 (histórico de navegação), 16 (PDF com formatação), 20 (tags com espaço), 25 (grafo), 26 (links no PDF/cópia/Compartilhar), 27 (receber imagem pelo Compartilhar), 28 (imagens da internet), 30 (editar imagens), 32 (anexos no PDF/cópia/Compartilhar), 35 (importar de outros formatos), 36 (emoji no autocompletar), 37 (espaço entre parágrafos e recuo).
  - Do levantamento do Obsidian, "talvez valham a pena" (não escolhidos ainda): ação ao puxar para baixo (ex.: abrir a busca; hoje o gesto esconde o teclado) · barra de ferramentas configurável · tela cheia na leitura · converter HTML ao colar · sumário dos `#` títulos da nota · comandos de barra (`/`) · excluir anexos junto com a nota quando nenhuma outra os usa
  - Fora da lista: fluidez do editor (adiada; plano acima, começa por um trace do Perfetto)
- **Bloquear o app** (`bloquear-app`, APP-LOCK-01, item 33 do backlog, 2026-12-07): feito; aguarda o teste do usuário no celular.
- **Tela de abertura** (2026-12-07): a logo fica até a primeira leitura da pasta (no máximo 2 s), para a lista não aparecer vazia; o zoom da logo foi feito e tirado a pedido do usuário.
- **Distribuição (2026-12-14)**: o usuário desistiu da Play Store; o APK sai pelo GitHub Releases (`v0.1.0` publicada em 2026-12-14, `./gradlew assembleRelease`, assinado com a chave de upload, que agora é a chave do app para sempre) e o site (`thoughtsky-site`) tem um link "GitHub" para o repositório no topo e no rodapé. O repositório vai ficar público. Para uma versão nova: subir `versionCode`/`versionName`, `assembleRelease`, tag `vX.Y.Z` e `gh release create` com o APK.
- **Play Store** (pedido do usuário em 2026-12-07; um passo por vez, só quando o usuário pedir):
  1. ~~Trocar o nome errado `thouthsky` por `thoughtsky` (pacote, classes, docs, repositório).~~ Feito.
  2. ~~Trocar o acesso a todos os arquivos pelo seletor de pastas (SAF, AD-011).~~ Feito em `0bbcde0`; abrir o app ~1,71 s (era ~1,57 s), leitura das notas em paralelo. **Conferido no celular em 2026-12-14** (numa pasta de teste, depois apagada): criar e editar (sem `.tmp`), renomear (link `[[…]]` reescrito), lixeira e restaurar, anexar (Arquivo) e abrir o anexo, backup e restauração (sem duplicar o que já existe), "Pasta das notas" › Trocar e voltar (a pasta antiga perde a permissão; a volta não pede de novo). Bug achado e corrigido: com duas `MainActivity` na tarefa (ex.: "Abrir" na Play Store e depois o ícone), fechar a de cima deixava os seletores mortos e Anexar › Arquivo derrubava o app; agora `launchMode="singleTask"`.
  3. Versão de release assinada: feita em 2026-12-14. Chave de upload em `~/keys/thoughtsky-upload.jks` (PKCS12, alias `upload`, RSA 4096, válida até 2056, SHA-256 `1F:4E:BF:AB:…:8A:29`); caminho e senha em `~/.gradle/gradle.properties` (`thoughtsky.upload.*`), sem eles o release sai sem assinatura. Release com R8 e `shrinkResources` (`proguard-rules.pro` só guarda as linhas dos erros; as bibliotecas trazem as próprias regras). `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`. O build `releaseCheck` é o release assinado com a chave de debug, para instalar por cima do app do celular sem perder dados. **Conferido no celular em 2026-12-14** com o `releaseCheck` (APK 5,6 MB, era 39 MB): abrir, criar, renomear (link reescrito), fixar, bloquear e arquivar (marcas gravadas em `.thoughtsky.json`), exportar PDF, lixeira pela seleção, todas as telas de Configurações e a busca, sem nenhum erro no logcat; `versionCode` 1 / `versionName` 0.1.0 ficam para o primeiro envio.
  4. Conta de desenvolvedor do Google Play (US$ 25, verificação de identidade). Conta pessoal nova exige **teste fechado com 12 testadores por 14 dias** antes da produção.
  5. Ficha da loja: ícone 512×512, imagem de destaque 1024×500, capturas de tela, descrição curta e longa (pt e en), **política de privacidade** (URL pública; pode ser uma página no GitHub dizendo que nada sai do celular), formulário de Segurança dos dados, classificação indicativa, público-alvo.
  6. Conferir o `targetSdk` exigido pela Play no momento do envio.
- **Celular**: o `adb shell svc power stayon wireless` ficou ligado na medição de 2026-12-07; desligar com `adb shell svc power stayon false`. O app antigo `dev.thouthsky.app` ainda pode estar instalado (o usuário desinstala).
- **Blockers**: none
- **Uncommitted files**: none
- **Branch**: main
