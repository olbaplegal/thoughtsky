# Imagens e Anexos Tasks

## Execution Protocol (MANDATORY -- do not skip)

Implement these tasks with the `tlc-spec-driven` skill: **activate it by name and follow its Execute flow and Critical Rules.** Do not search for skill files by filesystem path. The skill is the source of truth for the full flow (per-task cycle, sub-agent delegation, adequacy review, Verifier, discrimination sensor).

**If the skill cannot be activated, STOP and tell the user - do not proceed without it.**

---

**Design**: `.specs/features/anexos/design.md`
**Status**: Done

---

## Test Coverage Matrix

> Inferido da suíte atual (973 testes, JUnit + Robolectric + Compose UI test). Guidelines: nenhuma — strong defaults. Lessons: L-005, L-006, L-009.

| Code Layer | Required Test Type | Coverage Expectation | Location Pattern | Run Command |
| ---------- | ------------------ | -------------------- | ---------------- | ----------- |
| Domínio / editor (Kotlin puro, TextFieldValue) | unit | Todos os ramos; 1:1 com os ACs; cada edge case da spec | `app/src/test/java/dev/thouthsky/app/{domain,editor}/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| Dados (pasta, backup, restaurar, repositório) | unit (TemporaryFolder) | Caminhos principais + falhas (IOException, `.tmp` apagado) | `app/src/test/java/dev/thouthsky/app/data/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| Telas (Compose) | ui (Robolectric) | Caminho feliz + cancelamento + mensagens exatas; ícones/blocos com test tag (L-009) | `app/src/test/java/dev/thouthsky/app/ui/**/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| Platform (Activity, intents, decodificação real) | none (fake nos testes; UAT no aparelho) | — | — | build gate |

## Gate Check Commands

| Gate Level | When to Use | Command |
| ---------- | ----------- | ------- |
| Quick | Cada tarefa: só os testes da tarefa e os que ela pode quebrar | `./gradlew :app:testDebugUnitTest --tests '<classes de teste da tarefa>'` |
| Full | Última tarefa de cada fase: suíte completa | `./gradlew :app:testDebugUnitTest :app:lintDebug` |
| Build | Fim da spec, e tarefas sem testes | `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` |

> Quick: listar com `--tests` as classes novas/alteradas da tarefa e as classes de teste das telas que a tarefa toca (ex.: T1 → `*EditorToolbarTest*`, `*EditorScreenTest*`, `*GeneralSettings*`, `*Settings*`). A suíte completa roda só no fim da fase.

---

## Execution Plan

### Phase 1: Barra do editor e fundação

```
T1 → T2 → T3 → T4 → T5 → T6
```

### Phase 2: Inserir e desenhar no editor

```
T7 → T8 → T9 → T10 → T11 → T12
```

### Phase 3: Lista, lixeira e dados

```
T13 → T14 → T15 → T16 → T17
```

---

## Task Breakdown

### T1: Barra com 5 botões e sem "Adicionar tags em"

**What**: A barra do editor fica Desfazer, Refazer, Anexar, Formatação, Estilos. "Anexar" abre e fecha o cartão de anexar (vazio por enquanto, só o `PanelCard` com tag), e abrir Formatação ou Estilos fecha esse cartão. Sai `insertTagAt`/`AddTagsAt`/`addTagsAt` e o grupo "Adicionar tags em" das Configurações (um valor salvo é ignorado). O ícone `Paperclip` é novo.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorToolbar.kt` (modify; mais EditorScreen, Icons, Settings, GeneralSettingsScreen e FormatActions, que deixam de usar o que saiu)
**Depends on**: None
**Reuses**: `ToolButton`, `PanelCard`
**Requirement**: ANX-07
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: 5 botões na ordem exata, sem "Tag" e "Esconder teclado"; Anexar abre o cartão, tocar de novo fecha; Formatação com o cartão aberto troca de painel; digitar `#ide` mostra as sugestões; Configurações sem "Adicionar tags em"; preferência antiga `addTagsAt=END` é lida sem erro
- [x] Testes antigos do botão Tag e de "Adicionar tags em" removidos, cada um com o motivo citado (AC ANX-07.2/.5) no commit
- [x] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(editor): barra com Anexar e sem Tag e Esconder teclado`

---

### T2: Regras de anexos no domínio

**What**: `domain/Attachments.kt` com `isImageName`, `attachmentMarkdown`, `attachmentLines`, `referencedAttachments`, `firstImagePath`, `uniqueAttachmentName` e `cameraPhotoName`, como no design.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Attachments.kt` (new)
**Depends on**: T1
**Reuses**: padrão de `uniqueFileName`
**Requirement**: ANX-01, ANX-02, ANX-04, ANX-06
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: as 8 extensões de imagem (maiúsculas também) e `pdf` não; `%20` para espaços e decodificação de volta; linha só com link vira `AttachmentLine`, linha com texto junto não; o título nunca; `![[x.png]]` e `http(s)://` não; `[a.pdf](anexos/a.pdf)` é arquivo; `nome 2.ext`/`nome 3.ext` sem diferenciar maiúsculas; `Foto 2026-11-23 14-05-33.jpg` na zona dada; `referencedAttachments` acha links no meio do texto também
- [x] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(domain): regras de nomes e links de anexos`

---

### T3: Inserir e remover a linha do anexo

**What**: `editor/AttachmentActions.kt` com `insertAttachmentLink` e `removeAttachmentLine`.
**Where**: `app/src/main/java/dev/thouthsky/app/editor/AttachmentActions.kt` (new)
**Depends on**: T2
**Reuses**: `lineStartOf`/`lineEndOf`
**Requirement**: ANX-01, ANX-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: cursor em linha vazia → link nela; cursor em linha com texto → link na linha de baixo; cursor no fim do texto → cria a linha seguinte; cursor termina no início da linha depois do link; remover apaga a linha e a quebra dela (no meio e no fim do texto)
- [x] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(editor): inserir e remover a linha de um anexo`

---

### T4: Pasta anexos/

**What**: `data/AttachmentStore.kt` com `copyIn`, `file`, `names` e `deleteUnreferenced`.
**Where**: `app/src/main/java/dev/thouthsky/app/data/AttachmentStore.kt` (new)
**Depends on**: T3
**Reuses**: tmp + rename do `NoteFileStore`
**Requirement**: ANX-01, ANX-02, ANX-06
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: cria `anexos/` na primeira cópia; bytes idênticos; nome repetido → `nome 2.ext`; stream que lança `IOException` → exceção e nenhum arquivo (nem `.tmp`) sobra; `deleteUnreferenced` apaga só candidatos não citados
- [x] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(data): pasta de anexos com cópia atômica`

---

### T5: Seletor, câmera e abrir arquivo (platform)

**What**: `AttachmentPicker` (interface + `ActivityAttachmentPicker` + `NoAttachmentPicker`/fake) e `FileOpener` (interface + real + fake). Paths novos no FileProvider (pasta das notas e `cache/camera/`). Tudo ligado no `AppContainer` e no `MainActivity`.
**Where**: `app/src/main/java/dev/thouthsky/app/platform/AttachmentPicker.kt` (new; o FileOpener, os paths do FileProvider, o AppContainer e o MainActivity entram junto, como ligação)
**Depends on**: T4
**Reuses**: padrão de `DocumentPicker`/`ActivityDocumentCreator`
**Requirement**: ANX-01, ANX-02, ANX-03, ANX-04
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Build verde; o `AppContainer` dos testes usa os fakes
- [x] Gate check passes: `./gradlew :app:lintDebug :app:assembleDebug` + quick das telas que usam o `AppContainer` (`*EditorScreenTest*`, `*DataSettings*`)

**Tests**: none
**Gate**: build
**Status**: ✅ Complete
**Commit**: `feat(platform): seletor de anexos, câmera e abrir arquivo`

---

### T6: Tipo, tamanho e bitmap dos anexos

**What**: `ui/attachments/AttachmentInfo.kt` com `AttachmentKind`, `AttachmentImages` (real com BitmapFactory/ImageDecoder + LruCache) e `FakeAttachmentImages` em test, injetado pelo `AppContainer`.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/attachments/AttachmentInfo.kt` (new)
**Depends on**: T5
**Reuses**: —
**Requirement**: ANX-01, ANX-02, ANX-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: arquivo inexistente → `Missing`; extensão não imagem → `File`; bytes que não são imagem com extensão `.jpg` → `File`; PNG válido gerado no teste → `Image(w, h)` (se o Robolectric não decodificar, o teste fica no fake e a decodificação real vai para a UAT, registrada no commit)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: unit
**Gate**: full
**Status**: ✅ Complete
**Commit**: `feat(ui): tipo e imagem dos anexos`

---

### T7: Cartão de anexar e inserção no editor

**What**: `AttachPanel` com "Imagem", "Câmera" e "Arquivo". A escolha chama o picker, copia pelo `AttachmentStore`, insere com `insertAttachmentLink` como passo de Desfazer e salva. As mensagens "Não foi possível anexar o arquivo" e "Nenhum app de câmera" são mostradas nos casos de erro. A câmera usa `cameraPhotoName`; o "Arquivo" que é imagem vira link de imagem.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/AttachPanel.kt` (new; mais EditorScreen, que faz a ligação)
**Depends on**: None (fase 1 concluída)
**Reuses**: `PanelCard`, `PanelItem`, `update(action = true)`
**Requirement**: ANX-01, ANX-02, ANX-04
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes (fake picker): itens na ordem exata; Imagem → `anexos/praia.jpg` com os bytes e `![](anexos/praia.jpg)` no `.md`; nome repetido → `praia 2.jpg`; Arquivo PDF → `[contrato.pdf](anexos/contrato.pdf)`; Arquivo PNG → link de imagem; Câmera → `Foto <data>.jpg`; cancelar → texto igual e nenhum arquivo; stream falha → mensagem exata e texto igual; câmera `NoApp` → "Nenhum app de câmera"; Desfazer tira o link
- [x] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(editor): anexar imagem, foto ou arquivo pela barra`

---

### T8: Transformação que reserva a altura

**What**: `AttachmentTransformation`: fora do cursor, o texto fica oculto e o parágrafo recebe a altura do bloco (mapeamento identidade); com o cursor na linha, insere `"\n"+ZWSP` com a altura do bloco e usa o `OffsetMapping` deslocado.
**Where**: `app/src/main/java/dev/thouthsky/app/editor/AttachmentTransformation.kt` (new)
**Depends on**: T7
**Reuses**: `hiddenSyntax`, `TitleIndentTransformation`
**Requirement**: ANX-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: sem cursor na linha, texto transformado tem o mesmo tamanho, a linha usa `hiddenSyntax` e o `ParagraphStyle` com a altura; com cursor, texto + 2 caracteres, `originalToTransformed`/`transformedToOriginal` corretos antes, dentro, nos inseridos e depois; vários blocos; sem blocos = igual ao `inner`
- [x] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(editor): espaço reservado para imagens e cartões no texto`

---

### T9: Desenho do anexo (imagem, cartão, não encontrado)

**What**: `AttachmentBlock`: imagem na largura com até 400dp, cartão de 56dp com ícone e nome, cartão "Arquivo não encontrado". O toque chama `onOpen`; o toque longo abre o menu "Abrir"/"Remover da nota". Cada variante tem test tag.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/attachments/AttachmentBlock.kt` (new)
**Depends on**: T8
**Reuses**: `ThouthskyTheme`
**Requirement**: ANX-01, ANX-02, ANX-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: imagem 1000×500 numa largura de 300dp → 300×150dp; imagem 500×2000 → altura 400dp; cartão mostra o nome; não encontrado mostra "Arquivo não encontrado" + nome e o toque não chama nada; o toque longo mostra "Abrir" e "Remover da nota" nessa ordem; sem `onRemove`, o toque longo não mostra menu
- [x] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(ui): desenho de imagem e cartão de anexo`

---

### T10: Imagens e cartões dentro do editor

**What**: No `EditorScreen`, o `produceState` dos tipos alimenta a `AttachmentTransformation`, e o `AttachmentOverlay` põe os `AttachmentBlock` nas linhas. Todo uso de offset no layout (`taskLineAt`, `dividersToDraw`, rolagem do cursor, título vazio) passa pelo `OffsetMapping`.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/attachments/AttachmentOverlay.kt` (new; mais EditorScreen, que faz a ligação)
**Depends on**: T9
**Reuses**: padrão do `TitleIndicator`
**Requirement**: ANX-01, ANX-02, ANX-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: nota com `![](anexos/a.png)` mostra a imagem (tag) e não mostra o texto do link; cursor na linha mostra o texto e a imagem continua; `veja ![](anexos/a.png)` não desenha; link para arquivo inexistente → cartão não encontrado; com o cursor na linha da imagem, tocar na caixa de uma tarefa abaixo marca a tarefa certa; divisória abaixo da imagem continua na linha certa
- [x] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(editor): imagens e cartões desenhados no texto`

---

### T11: Abrir anexo pelo toque

**What**: O toque no bloco abre pelo `FileOpener`; sem app aparece "Nenhum app para abrir este arquivo".
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorScreen.kt` (modify)
**Depends on**: T10
**Reuses**: `notify`
**Requirement**: ANX-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes (fake opener): tocar na imagem abre `anexos/a.png`; tocar no cartão abre o PDF; opener devolve false → mensagem exata; "Abrir" do menu abre
- [x] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(editor): tocar no anexo abre no app do sistema`

---

### T12: Remover da nota

**What**: "Remover da nota" chama `removeAttachmentLine` como passo de Desfazer; o arquivo fica em `anexos/`.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorScreen.kt` (modify)
**Depends on**: T11
**Reuses**: `update(action = true)`
**Requirement**: ANX-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: remover tira a linha do texto salvo e o arquivo continua; Desfazer devolve a linha e a imagem aparece de novo
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: ui
**Gate**: full
**Status**: ✅ Complete
**Commit**: `feat(editor): remover anexo da nota pelo toque longo`

---

### T13: Prévia sem links de anexo

**What**: `previewOf`/`plainBodyOf` omitem links de imagem e mostram links de arquivo pelo texto entre colchetes.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Preview.kt` (modify)
**Depends on**: None (fase 2 concluída)
**Reuses**: `attachmentLines`/regex do T2
**Requirement**: ANX-05
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: `![](anexos/a.jpg)` some; `[contrato.pdf](anexos/contrato.pdf)` vira `contrato.pdf`; texto em volta continua
- [x] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(domain): prévia sem links de anexo`

---

### T14: Miniatura na lista

**What**: O cartão da nota mostra a primeira imagem (`firstImagePath`, arquivo existente) como miniatura quadrada de 48dp, recortada no centro, à direita; nota bloqueada não mostra.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/NotesScreen.kt` (modify)
**Depends on**: T13
**Reuses**: `AttachmentImages`
**Requirement**: ANX-05
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: nota com imagem mostra a miniatura (tag) de 48×48dp; nota sem imagem não; nota com link para imagem inexistente não; nota bloqueada não
- [x] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(lista): miniatura da primeira imagem da nota`

---

### T15: Anexos na nota da lixeira

**What**: `TrashNoteScreen` divide o texto em segmentos; as linhas de anexo viram `AttachmentBlock` (tocar abre, sem menu de toque longo).
**Where**: `app/src/main/java/dev/thouthsky/app/ui/trash/TrashNoteScreen.kt` (modify)
**Depends on**: T14
**Reuses**: `attachmentLines`, `AttachmentBlock`
**Requirement**: ANX-01, ANX-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: nota da lixeira com imagem mostra a imagem e o texto em volta; o toque longo não mostra menu; o toque abre
- [x] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(lixeira): imagens e cartões na nota da lixeira`

---

### T16: Limpar anexos órfãos

**What**: `deleteForever` e `emptyTrash` apagam de `anexos/` os arquivos citados pelas notas apagadas que nenhuma nota restante (pasta + lixeira) cita; lixeira e restaurar não mexem em anexos.
**Where**: `app/src/main/java/dev/thouthsky/app/data/NoteRepository.kt` (modify)
**Depends on**: T15
**Reuses**: `referencedAttachments`, `AttachmentStore.deleteUnreferenced`
**Requirement**: ANX-06
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: mandar para a lixeira mantém; apagar para sempre a única nota que cita → arquivo apagado; citado por outra nota (da pasta ou da lixeira) → mantido; esvaziar lixeira com 2 notas; anexo nunca citado (posto à mão) não é apagado
- [x] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(data): apagar para sempre remove anexos órfãos`

---

### T17: Anexos no backup e na restauração

**What**: `BackupService` inclui `anexos/<nome>`; `RestoreService` copia os anexos que não existem e mantém os que existem.
**Where**: `app/src/main/java/dev/thouthsky/app/data/BackupService.kt` (modify; mais RestoreService)
**Depends on**: T16
**Reuses**: `AttachmentStore`
**Requirement**: ANX-06
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: zip contém `anexos/foto.jpg` byte a byte; restaurar cria o anexo que falta; restaurar não sobrescreve um existente de conteúdo diferente; nomes com `/` ou `..` no zip são ignorados
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

**Tests**: unit
**Gate**: build
**Status**: ✅ Complete
**Commit**: `feat(dados): anexos no backup e na restauração`

---

## Phase Execution Map

```
Phase 1 → Phase 2 → Phase 3

Phase 1:  T1 → T2 → T3 → T4 → T5 → T6
Phase 2:  T7 → T8 → T9 → T10 → T11 → T12
Phase 3:  T13 → T14 → T15 → T16 → T17
```

## UAT no aparelho (depois do Verifier)

- Galeria, câmera e PDF reais; HEIC; foto de 12 MP sem travar; abrir no visualizador; o mesmo `.md` no Obsidian mostra a imagem.
