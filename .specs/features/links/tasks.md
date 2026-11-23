# Links entre Notas Tasks

## Execution Protocol (MANDATORY -- do not skip)

Implement these tasks with the `tlc-spec-driven` skill: **activate it by name and follow its Execute flow and Critical Rules.** Do not search for skill files by filesystem path. The skill is the source of truth for the full flow (per-task cycle, sub-agent delegation, adequacy review, Verifier, discrimination sensor).

**If the skill cannot be activated, STOP and tell the user - do not proceed without it.**

---

**Design**: `.specs/features/links/design.md`
**Status**: Approved

---

## Test Coverage Matrix

> Inferido da suíte atual (1075 testes, JUnit + Robolectric + Compose UI test), do mesmo desenho da feature anexos. Guidelines: nenhuma — strong defaults. Lessons confirmadas: L-005 (formatos exibidos definidos na spec: a cor e o sublinhado do link estão nas Assumptions), L-006 e L-009 (não se aplicam: sem IME como critério e sem ícone decorativo).

| Code Layer | Required Test Type | Coverage Expectation | Location Pattern | Run Command |
| ---------- | ------------------ | -------------------- | ---------------- | ----------- |
| Domínio / editor (Kotlin puro, TextFieldValue) | unit | Todos os ramos; 1:1 com os ACs; cada edge case da spec | `app/src/test/java/dev/thouthsky/app/{domain,editor}/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| Dados (pasta, repositório) | unit (TemporaryFolder) | Caminhos principais + falhas (IOException, nota somente leitura) | `app/src/test/java/dev/thouthsky/app/data/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| ViewModel do editor | unit | Estados e adoção de texto de fora, com repositório real em pasta temporária | `app/src/test/java/dev/thouthsky/app/ui/editor/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| Telas (Compose) | ui (Robolectric) | Caminho feliz + cancelamento + mensagens exatas; elementos com test tag | `app/src/test/java/dev/thouthsky/app/ui/**/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| Navegação | ui (Robolectric) | Rota, argumentos codificados, pilha de volta | `app/src/test/java/dev/thouthsky/app/ui/*Test.kt` | `./gradlew :app:testDebugUnitTest` |

## Gate Check Commands

| Gate Level | When to Use | Command |
| ---------- | ----------- | ------- |
| Quick | Cada tarefa: só os testes da tarefa e os que ela pode quebrar | `./gradlew :app:testDebugUnitTest --tests '<classes de teste da tarefa>'` |
| Full | Última tarefa das fases 2 e 3: suíte completa | `./gradlew :app:testDebugUnitTest :app:lintDebug` |
| Build | Última tarefa da spec | `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` |

> Quick: listar com `--tests` as classes novas/alteradas da tarefa e as classes de teste que ela pode quebrar (ex.: T13 → `*MarkdownHighlighterTest*`, `*HideSyntaxTest*`, `*OpenMarkupTest*`).

---

## Execution Plan

### Phase 1: Domínio dos links

```
T1 → T2 → T3 → T4 → T5 → T6
```

### Phase 2: Renomear sem quebrar links

```
T7 → T8 → T9
```

### Phase 3: Editor: realce, sugestões e toque

```
T10 → T11 → T12 → T13 → T14 → T15 → T16 → T17 → T18 → T19
```

### Phase 4: Citada por e prévia da lista

```
T20 → T21 → T22
```

---

## Task Breakdown

### T1: Achar os links do texto

**What**: `domain/Links.kt` com `NoteLink` e `noteLinks(text)`: `[[alvo]]` e `[[alvo|texto]]`, com `shownStart/shownEnd`; ignora código inline e cercado (`maskCode` passa a `internal`), `![[…]]` e `\[[…]]`; formas inválidas (`[[]]`, `[[ ]]`, `[[a|]]`, `[[a|b|c]]`, `[[a` sem fechar na linha) não são link.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Links.kt` (new)
**Depends on**: None
**Reuses**: `maskCode` de `TagParser.kt`
**Requirement**: LINK-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: `[[Plano]]` e `[[Plano|meu plano]]` com offsets exatos; espaços nas pontas do alvo e do texto ignorados; cada forma inválida do AC 11 devolve lista vazia; link dentro de `` `…` `` e de bloco ``` ``` ``` não conta; `![[x]]` e `\[[x]]` não contam; dois links na mesma linha; link em linha de título
- [ ] Teste que falharia se `maskCode` não fosse aplicado (um link dentro de código que casaria sem a máscara)
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(domain): achar links [[…]] no texto`

---

### T2: Resolver o alvo e achar o link sob um offset

**What**: `resolveLink(target, notes)` e `linkAt(text, offset)` em `Links.kt`. O alvo é comparado por `baseFileName(alvo)` com o nome do arquivo sem `.md`, sem diferenciar maiúsculas; `linkAt` devolve o link cujo texto exibido contém o offset.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Links.kt` (modify)
**Depends on**: T1
**Reuses**: `baseFileName`
**Requirement**: LINK-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: `[[plano]]` acha `Plano.md`; `[[A: b]]` acha `A- b.md`; `[[Plano 2]]` acha `Plano 2.md` e `[[Plano]]` continua achando `Plano.md`; alvo inexistente devolve null; a lista de notas recebida já exclui a lixeira (nota só na lixeira não é achada); `linkAt` no início, no meio e no fim do texto exibido acha o link, fora dele devolve null; com alias, só o `texto` conta como exibido
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(domain): resolver o alvo de um link para uma nota`

---

### T3: Reescrever links para o nome novo

**What**: `retargetLinks(text, oldBase, newBase): Retargeted` em `Links.kt`: troca o alvo dos links cujo `baseFileName(alvo)` iguala `oldBase` sem caixa; mantém o alias; sem alias o link vira `[[newBase]]`; links que não resolvem para o nome antigo ficam intactos.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Links.kt` (modify)
**Depends on**: T2
**Reuses**: `noteLinks`
**Requirement**: LINK-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: `[[Velho]]` vira `[[Novo]]`; `[[Velho|meu texto]]` vira `[[Novo|meu texto]]`; `[[velho]]` (caixa diferente) também; `[[Outro]]` e `[[Velho 2]]` ficam; link dentro de código não muda; texto sem link devolve `changed = false` e o mesmo texto; vários links no mesmo texto; `Plano 2` como novo nome aponta para `Plano 2` sem tocar em `[[Plano]]` de outra nota
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(domain): reescrever links para o nome novo da nota`

---

### T4: Sugestões e conclusão do link

**What**: `linkSuggestions(text, cursor, notes, self)` e `completeLink(text, suggestions, name)` em `Links.kt`: com `[[` aberto na linha do cursor (sem `]]` depois), até 5 notas contendo o digitado (sem caixa e sem acento, via `fold`), as que começam pelo digitado primeiro, cada grupo da mais recente à mais antiga; sem digitado, as 5 mais recentes; sem a própria nota; vazio vira null; fora de código. `completeLink` troca o trecho aberto por `[[Nome]]` e põe o cursor depois de `]]`.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Links.kt` (modify)
**Depends on**: T3
**Reuses**: `fold`, `SuggestionEdit`
**Requirement**: LINK-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: `[[` vazio lista as 5 mais recentes (com 7 notas); `[[pla` acha `Plano` e `Explicação` não, `[[acao` acha `Ação`; ordem começa-com antes de contém, cada grupo por recência; a própria nota nunca aparece; nenhum achado devolve null; `[[Plano]]` já fechado devolve null; `]]` digitado depois do cursor na linha devolve null; dentro de código devolve null; cursor em outra linha devolve null; `completeLink` troca `[[pla` por `[[Plano]]`, cursor após `]]`, e um `]]` já existente logo depois não duplica
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(domain): sugestões e conclusão de links`

---

### T5: Citada por

**What**: `backlinksOf(note, notes)` em `Links.kt`: notas (sem a própria) com algum link que resolve para `note`, da mais recente à mais antiga, cada uma uma só vez.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Links.kt` (modify)
**Depends on**: T4
**Reuses**: `resolveLink`
**Requirement**: LINK-04
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: A cita `[[B]]` → `backlinksOf(B)` = [A]; A com dois links para B aparece uma vez; B citando a si mesma não aparece; ordem por modificação; nota que cita `[[Outro]]` não aparece; link com alias conta; nota sem nenhuma citação devolve lista vazia
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(domain): notas que citam uma nota`

---

### T6: Prévia sem colchetes e com faixas dos links

**What**: `plainBodyOf` troca `[[Título]]` por `Título` e `[[Título|texto]]` por `texto`; `previewParts(text)` devolve o texto da prévia (200 caracteres) e as faixas dos links, para pintar. Links são trocados antes dos marcadores `*`/`_`.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Preview.kt` (modify)
**Depends on**: T5
**Reuses**: `plainBodyOf`
**Requirement**: LINK-05
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: `Veja [[Plano]]` → `Veja Plano` com faixa 5..9; `[[Plano|meu plano]]` → `meu plano`; link quebrado também; dois links com faixas certas; faixa cortada pelo limite de 200 caracteres some ou é truncada; `**[[A]]**` tem a faixa de `A`; `plainBodyOf` sem links não muda (testes antigos de `PreviewTest`); busca por `meu plano` acha nota com `[[Plano|meu plano]]` e por `[[` não acha nota só por colchetes (`SearchTest`)
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(domain): prévia e busca mostram o texto dos links`

---

### T7: Gravar mantendo a data de modificação

**What**: `NoteFileStore.writeKeepingTime(path, text, modifiedAt)`: grava como `writeBytes` (`x.md` ou `.lixeira/x.md`) e restaura `lastModified`.
**Where**: `app/src/main/java/dev/thouthsky/app/data/NoteFileStore.kt` (modify)
**Depends on**: None
**Reuses**: `writeBytes`
**Requirement**: LINK-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes (TemporaryFolder): gravar em `x.md` e em `.lixeira/x.md` preserva o `modifiedAt` dado; o texto novo está lido de volta; sem sobra de `.tmp`; falha de escrita lança `IOException`
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(dados): gravar nota mantendo a data de modificação`

---

### T8: Renomear atualiza os links das outras notas

**What**: `NoteRepository.save`: depois de renomear `Velho.md` para `Novo.md`, percorre as notas da pasta e da lixeira (bloqueadas e arquivadas também) com `retargetLinks` e grava só as que mudaram, com `writeKeepingTime`. `IOException` por nota é engolida e a próxima segue. A pasta `anexos/` e as marcas do `.thouthsky.json` não mudam.
**Where**: `app/src/main/java/dev/thouthsky/app/data/NoteRepository.kt` (modify)
**Depends on**: T7
**Reuses**: `retargetLinks`, `writeKeepingTime`
**Requirement**: LINK-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: A com `[[B]]`, renomear B para C → A tem `[[C]]` e continua na mesma posição da lista (modifiedAt igual); alias mantido; nota bloqueada, arquivada e na lixeira reescritas; sem nenhum link a mudar nenhuma outra nota é gravada (modifiedAt e conteúdo iguais); falha ao gravar A (arquivo somente leitura) não impede a renomeação nem a atualização de D; link para outra nota `Plano` não muda quando B vira `Plano 2`; salvar sem renomear não reescreve ninguém
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(dados): renomear nota atualiza os links das outras`

---

### T9: Renomear atualiza os links da própria nota

**What**: `NoteRepository.save`: o texto da nota renomeada passa por `retargetLinks(velho, novo)` antes de ser gravado em `Novo.md`; o texto que o repositório guarda é o reescrito.
**Where**: `app/src/main/java/dev/thouthsky/app/data/NoteRepository.kt` (modify)
**Depends on**: T8
**Reuses**: `retargetLinks`
**Requirement**: LINK-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: nota B com `[[B]]` na segunda linha, título muda para `C` → `C.md` tem `[[C]]`; `repository.notes` mostra o texto reescrito; nota sem auto-link grava o texto como está; nota nova (sem `currentFileName`) não reescreve nada; `Full gate` da fase passa: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: unit
**Gate**: full
**Status**: ⬜ Pending
**Commit**: `feat(dados): renomear atualiza os links da própria nota`

---

### T10: Cursor depois de uma troca externa

**What**: `mapCursor(old, new, cursor)` em `Links.kt`: prefixo e sufixo comuns; cursor antes da troca fica, depois dela anda pela diferença de tamanho, dentro dela vai para o fim do trecho novo.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Links.kt` (modify)
**Depends on**: None
**Reuses**: —
**Requirement**: LINK-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: troca depois do cursor não move; troca antes do cursor move pela diferença (positiva e negativa); cursor dentro do trecho trocado vai ao fim do novo; textos iguais devolvem o mesmo cursor; resultado sempre entre 0 e `new.length`
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(domain): posição do cursor depois de troca externa do texto`

---

### T11: Editor adota o texto que mudou no arquivo

**What**: `EditorViewModel` observa `repository.notes`: quando o arquivo da nota tem texto diferente do salvo e não há digitação pendente (`state.text == savedText`), adota esse texto e publica `EditorUiState.external` (texto e contador). Depois de um `save()` com renomeação, adota também o texto reescrito da própria nota.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorViewModel.kt` (modify)
**Depends on**: T10
**Reuses**: `savedText`, `saveMutex`
**Requirement**: LINK-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: outro salvamento reescreve o arquivo da nota aberta → `state.text`, `savedText` e `external` mudam; com digitação pendente (`text != savedText`) nada é adotado; depois do `save()` que renomeia e reescreve o auto-link, `state.text` é o texto reescrito; sem mudança de arquivo `external` fica null; nada é regravado por adoção (nenhuma escrita extra no repositório)
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(editor): adotar o texto que mudou no arquivo da nota`

---

### T12: Cor do link em cada tema

**What**: `ThouthskyColors` e `EditorColors` ganham `link` (roxo no estilo do Obsidian, um por tema) com contraste mínimo de 4,5:1 sobre o fundo do tema.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/theme/Theme.kt` (modify)
**Depends on**: T11
**Reuses**: `accent`
**Requirement**: LINK-01, LINK-05
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: para cada tema, `link` tem contraste ≥ 4,5:1 com `background` e com `surface`; `link` é diferente de `accent` e de `text`; `toEditorColors()` leva `link` adiante
- [ ] Gate check passes: quick

**Tests**: ui
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(tema): cor do link em cada tema`

---

### T13: Link roxo, tracejado quando quebrado, marcas sob o cursor

**What**: `highlight` pinta o texto exibido do link com `link`; link que não acha nota ganha sublinhado tracejado (ou pontilhado, decisão da implementação); `[[`, `alvo|` e `]]` ficam escondidos com `hiddenSyntax` fora do cursor e visíveis (cor `syntax`) com o cursor dentro ou encostado; comprimento do texto não muda.
**Where**: `app/src/main/java/dev/thouthsky/app/editor/MarkdownHighlighter.kt` (modify)
**Depends on**: T12
**Reuses**: `visible`, `hiddenSyntax`, `syntax`
**Requirement**: LINK-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: link resolvido tem `link` só no trecho exibido e marcas escondidas sem cursor; link com alias esconde `Plano|`; cursor dentro/encostado mostra tudo com o conteúdo roxo; link quebrado tem a decoração tracejada e o resolvido não; vale com `hideSyntax` ligado e desligado; link em código não é pintado; `highlight(...).length == text.length`; testes antigos de `MarkdownHighlighterTest`/`HideSyntaxTest` passam
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(editor): realce dos links entre notas`

---

### T14: Barra de sugestões comum e sugestões de link

**What**: `ui/editor/LinkSuggestions.kt` com `editorLinkSuggestions(value, notes, fileName)` e `LinkSuggestionsBar`; a barra de chips sai de `TagSuggestions.kt` para um composable comum que as duas usam, sem mudar as tags.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/LinkSuggestions.kt` (new)
**Depends on**: T13
**Reuses**: `TagSuggestionsBar`, `linkSuggestions`
**Requirement**: LINK-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: `editorLinkSuggestions` com seleção colapsada devolve as opções; com seleção estendida devolve null; barra mostra as opções na ordem e tocar chama `onPick` com o nome; a barra de tags continua com o mesmo `TAG_SUGGESTIONS_TAG` e comportamento (`TagSuggestions*Test` passam)
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: ui
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(editor): barra de sugestões de links`

---

### T15: Sugestões de link no editor

**What**: `EditorScreen` mostra `LinkSuggestionsBar` junto das sugestões de tag (independente de `autocompleteTags`); tocar insere `[[Nome]]` como uma ação desfazível e põe o cursor depois de `]]`; digitar `]]` ou apagar o `[[` fecha a barra; também aplica `external` do ViewModel (com `mapCursor`, histórico de desfazer zerado) e passa a `linkExists` ao realce.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorScreen.kt` (modify)
**Depends on**: T14
**Reuses**: `applySuggestion` (padrão), `highlight`
**Requirement**: LINK-02, LINK-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: digitar `[[` mostra a barra com as 5 notas recentes; `[[pl` filtra; tocar em `Plano` deixa `[[Plano]]` e o cursor depois; Desfazer volta a `[[pl`; digitar `]]` fecha a barra; sem match não há barra; com `autocompleteTags` desligado a barra de link ainda aparece; mudança externa do arquivo com texto limpo atualiza o campo e o cursor e desabilita Desfazer; o link existente aparece roxo e o quebrado tracejado (por test tag)
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: ui
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(editor): sugestões de link ao digitar [[`

---

### T16: Achar o link sob o toque

**What**: `ui/editor/LinkActions.kt` com `linkUnderTap(position, text, layout, mapping, slop)`, nos moldes de `taskLineAt`: converte o ponto tocado em offset do texto e devolve o `NoteLink` do texto exibido.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/LinkActions.kt` (new)
**Depends on**: T15
**Reuses**: `taskLineAt`
**Requirement**: LINK-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes (como os de `taskLineAt`): toque sobre o texto exibido devolve o link; toque na margem ou numa palavra fora do link devolve null; link com alias usa só o texto exibido; mapeamento de anexos aberto (offsets deslocados) ainda acha o link certo
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: ui
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(editor): achar o link sob o toque`

---

### T17: Nota nova com o título do link

**What**: `EditorViewModel(initialText)` e o texto inicial do `EditorScreen`: com título vindo de um link quebrado a nota nasce com esse título, cursor no fim, sem "Criar novas notas com" e sem ser tratada como nota nova intocada.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorViewModel.kt` (modify)
**Depends on**: T16
**Reuses**: caminho de nota nova
**Requirement**: LINK-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: `EditorViewModel(repo, null, initialText = "Ideia nova")` começa com esse texto e sem `fileName`; salvar grava `Ideia nova.md`; sair sem digitar mais nada mantém a nota (título é conteúdo)
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: unit
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(editor): nota nova que nasce com o título do link`

---

### T18: Tocar no link abre a nota

**What**: `EditorScreen` ganha `onOpenLink(fileName: String?, title: String)`; um `pointerInput` (como o das tarefas, passagem `Initial`, consome o toque) acha o link; link resolvido: `flush()` e `onOpenLink(nota, alvo)`; link quebrado: `flush()` e `onOpenLink(null, alvo)`; link para a própria nota não faz nada. O texto inicial usa o título quando `initialText` vem preenchido.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorScreen.kt` (modify)
**Depends on**: T17
**Reuses**: `pointerInput` das tarefas
**Requirement**: LINK-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: tocar em `[[Plano]]` salva e chama `onOpenLink("Plano.md", "Plano")`; em link quebrado chama `onOpenLink(null, "Ideia nova")`; link para a própria nota não chama nada; o cursor não se move com o toque no link; tocar fora do link posiciona o cursor como antes; toque longo no link seleciona o texto como no texto comum; o texto não salvo é salvo antes de navegar
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: ui
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(editor): tocar no link abre a nota`

---

### T19: Navegação dos links

**What**: `Routes.editor(file, title)` com argumento `title` anulável; `AppNavHost` liga `onOpenLink` a `navController.navigate(...)` empilhado (Voltar volta à nota de origem) e passa `initialText` ao `EditorViewModel`; nota bloqueada passa pelo desbloqueio de sempre.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/AppNavHost.kt` (modify)
**Depends on**: T18
**Reuses**: `Routes.editor`
**Requirement**: LINK-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: `Routes.editor(null, "Ideia nova")` codifica o título (com `%`, `/`, `?` e espaços) e decodifica de volta; abrir link navega para o editor da nota citada e Voltar retorna à de origem; link quebrado abre editor com o título; link para nota bloqueada pede o desbloqueio; `Full gate` da fase passa: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: ui
**Gate**: full
**Status**: ⬜ Pending
**Commit**: `feat(navegacao): abrir links entre notas`

---

### T20: Citada por na folha de informações

**What**: `NoteInfoSheet` ganha `citedBy: List<Note>` e `onOpenNote`; a linha "Citada por" lista os títulos, tocar chama `onOpenNote(fileName)`; sem citações a linha não existe.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/NoteInfoSheet.kt` (modify)
**Depends on**: None
**Reuses**: `InfoRow`
**Requirement**: LINK-04
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: com 2 notas citando aparecem os 2 títulos na ordem dada; tocar chama `onOpenNote` com o arquivo certo; sem citações não há o rótulo "Citada por"; título de nota bloqueada aparece (só o título); as linhas antigas da folha não mudam
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: ui
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(editor): seção Citada por na folha de informações`

---

### T21: Ligar Citada por ao editor

**What**: `EditorScreen` calcula `backlinksOf` (com o texto atual do editor) e passa `citedBy` à folha; tocar num título salva e abre essa nota empilhada, como o link.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorScreen.kt` (modify)
**Depends on**: T20
**Reuses**: `backlinksOf`, `onOpenLink`
**Requirement**: LINK-04
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: abrir informações de B (citada por A) mostra "Citada por" com A; tocar em A salva e chama `onOpenLink("A.md", ...)`; nota sem citações não mostra a seção; uma nota na lixeira que cita B não aparece
- [ ] Gate check passes: quick (`--tests` com as classes da tarefa)

**Tests**: ui
**Gate**: quick
**Status**: ⬜ Pending
**Commit**: `feat(editor): ligar Citada por ao editor`

---

### T22: Prévia colorida na lista

**What**: `Note.previewLinks` (lazy, de `previewParts`) e `NotesScreen` desenha a prévia como `AnnotatedString` com `SpanStyle(color = link)` nas faixas; nota bloqueada continua com "Nota bloqueada".
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/NotesScreen.kt` (modify)
**Depends on**: T21
**Reuses**: `preview`
**Requirement**: LINK-05
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [ ] Testes: nota com `Veja [[Plano]]` mostra `Veja Plano` na prévia, com `Plano` na cor `link` (asserção no `AnnotatedString` da prévia, test tag) e sem colchetes; alias mostra só o texto; nota bloqueada mostra "Nota bloqueada" e nenhum span de link; nota sem link tem prévia igual à de antes; `NoteTest` cobre `previewLinks`
- [ ] Build gate da spec passa: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

**Tests**: ui
**Gate**: build
**Status**: ⬜ Pending
**Commit**: `feat(lista): links roxos na prévia das notas`

---

## Phase Execution Map

```
Phase 1 → Phase 2 → Phase 3 → Phase 4

Phase 1:  T1 ------→ T2 ------→ T3 ------→ T4 ------→ T5 ------→ T6
Phase 2:  T7 ------→ T8 ------→ T9
Phase 3:  T10 ------→ T11 ------→ T12 ------→ T13 ------→ T14 ------→ T15 ------→ T16 ------→ T17 ------→ T18 ------→ T19
Phase 4:  T20 ------→ T21 ------→ T22
```

Execução estritamente sequencial dentro de cada fase.
