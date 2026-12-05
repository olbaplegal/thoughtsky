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

- **Feature**: nenhuma em andamento. Entraram na `main` e foram validadas no celular: `links` (PR #1), `selecao` com a contagem à esquerda (PR #2), `titulo-destacado` (PR #3), `numeros-de-linha` (PR #4), `tabelas` (PR #5), `selecao-de-texto` (PR #6) `rolar-esconde-teclado` (PR #8, aprovada pelo usuário no celular em 2026-12-05) e `varias-notas-saida` (PR #9, compartilhar, copiar e exportar várias notas; testada pelo usuário no celular em 2026-12-05); ajuste do `titulo-destacado` (PR #11: altura de linha do título 1,0 e título alinhado ao ícone pelo meio das minúsculas, aprovado pelo usuário no celular em 2026-12-05).
- **Phase / Task**: todas as features do plano concluídas e validadas. Último build gate: 1315 testes (PR #10 tirou 14 testes de tela repetidos), lint com 0 erros, `assembleDebug` ok.
- **Validado no celular pelo usuário (2026-12-05)**: busca nas configurações (CFG-03), Perfil e app em português e inglês (PERF-01..04), Ao abrir o app (INI-01), pares automáticos (PAR-01), recolher seções (DOBRA-01), modelos (MOD-01..04) e as escolhas em botão que abre a lista (Idioma, Ao abrir o app, Criar novas notas com, Fonte do texto, Bloquear notas depois de).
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
  - Lista de notas: 1. ⭐ Miniatura da primeira imagem anexada em cada nota da lista · 2. Arrastar para reordenar notas
  - Seleção: 3. "Selecionar todas"
  - Busca: 5. ⭐ Filtro "Com imagem" · 6. Destacar o termo buscado dentro da nota ao abri-la · 7. Histórico de buscas recentes · 8. Busca com operadores (OU, aspas, excluir palavra) · 9. Buscar dentro de uma tag, a partir da tela da tag · 10. Buscar na lixeira
  - Menu da nota (⋮): 11. ⭐ Copiar link da nota (`[[Nome]]`) · 12. Duplicar nota · 13. Tornar a nota somente leitura · 14. Buscar dentro da nota · 15. Histórico de navegação entre notas · 16. PDF com formatação (títulos, negrito, listas desenhadas) · 17. Remover etiquetas da nota
  - Editor e markdown: 18. Formatação viva de links `[texto](url)`, como já acontece com `[[…]]` · 19. Esconder os marcadores de lista `- ` e de citação `> ` · 20. Tags com espaço (`#tag com espaço#`)
  - Links entre notas: 22. Links para seção (`[[Nota#Seção]]`) e para bloco (`[[Nota^id]]`) · 23. Mostrar a nota embutida (`![[Nota]]`) · 24. Reconhecer `[texto](Nota.md)` como link de nota · 25. Grafo de notas · 26. Links no PDF, no texto copiado e no Compartilhar
  - Anexos: 27. Receber imagem pelo "Compartilhar" de outro app · 28. Mostrar imagens da internet (`![](https://…)`) · 29. Comprimir ou redimensionar a imagem ao anexar · 30. Editar, recortar ou girar imagens · 31. GIF animado (hoje aparece parado) · 32. Anexos no PDF, no texto copiado e no Compartilhar
  - Configurações e dados: 33. Bloquear o app inteiro com biometria · 34. Backup automático ou agendado · 35. Importar de outros formatos (Evernote, .docx, .html) · 36. Emoji no autocompletar · 37. Espaço entre parágrafos e recuo de parágrafo (Tipografia)
  - Do levantamento do Obsidian, "talvez valham a pena" (não escolhidos ainda): ação ao puxar para baixo (ex.: abrir a busca; hoje o gesto esconde o teclado) · barra de ferramentas configurável · tela cheia na leitura · converter HTML ao colar · sumário dos `#` títulos da nota · comandos de barra (`/`) · excluir anexos junto com a nota quando nenhuma outra os usa
  - Fora da lista: fluidez do editor (adiada; plano acima, começa por um trace do Perfetto)
- **Blockers**: none
- **Uncommitted files**: none
- **Branch**: main
