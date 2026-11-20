# Configurações — Tasks

## Execution Protocol (MANDATORY -- do not skip)

Implement these tasks with the `tlc-spec-driven` skill: **activate it by name and follow its Execute flow and Critical Rules.** Do not search for skill files by filesystem path. The skill is the source of truth for the full flow (per-task cycle, sub-agent delegation, adequacy review, Verifier, discrimination sensor).

**If the skill cannot be activated, STOP and tell the user - do not proceed without it.**

---

**Design**: `.specs/features/configuracoes/design.md`
**Status**: Done

---

## Test Coverage Matrix

> Inferred from the existing suite (448 tests: JUnit for domain/data/ViewModels, Robolectric + compose-ui-test for screens). Guidelines found: none - strong defaults applied. Lessons: L-005 and L-006 (confirmed), L-001, L-003, L-008, L-011 (candidates).

| Code Layer | Required Test Type | Coverage Expectation | Location Pattern | Run Command |
| ---------- | ------------------ | -------------------- | ---------------- | ----------- |
| domain / editor puro | unit | Todos os ramos; 1:1 com os ACs; edge cases | `app/src/test/java/dev/thouthsky/app/{domain,editor}/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| data (SettingsStore) / LockSession | unit | Persistência real (pasta temporária), valores inválidos, prazos com relógio injetável | `app/src/test/java/dev/thouthsky/app/{data,platform}/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| Telas | ui (Robolectric) | Caminho feliz + limites + efeito visível no app de cada AC | `app/src/test/java/dev/thouthsky/app/ui/**/*Test.kt` | `./gradlew :app:testDebugUnitTest` |

## Gate Check Commands

| Gate Level | When to Use | Command |
| ---------- | ----------- | ------- |
| Quick | Tarefas com testes unit/ui | `./gradlew :app:testDebugUnitTest` |
| Full | Fim de fase | `./gradlew :app:testDebugUnitTest :app:lintDebug` |
| Build | Última tarefa | `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` |

---

## Execution Plan

### Phase 1: Modelo, persistência e regras

```
T1 → T2 → T3 → T4 → T5 → T6 → T7
```

### Phase 2: Telas de Configurações

```
T8 → T9 → T10 → T11 → T12
```

### Phase 3: Efeitos no app

```
T13 → T14 → T15 → T16
```

---

## Task Breakdown

### T1: Settings

**What**: `Settings`, enums, padrões, limites, `settingsFrom`/`toRaw` e os passos com trava.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/Settings.kt`
**Depends on**: None
**Reuses**: -
**Requirement**: CFG-02, TIP-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: padrões exatos do spec; ida e volta raw; cada chave inválida/fora do limite/tipo errado → padrão (uma por teste, L-001); passos param nos limites
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(domain): modelo das configurações`

---

### T2: SettingsStore + LocalSettings

**What**: DataStore Preferences, `AppContainer.settingsStore`, `LocalSettings` fornecido na raiz.
**Where**: `app/src/main/java/dev/thouthsky/app/data/SettingsStore.kt`
**Depends on**: T1
**Reuses**: `AppContainer`, `MainActivity`
**Requirement**: CFG-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: update persiste e uma nova instância lê o mesmo valor; arquivo corrompido → padrões; flow emite a mudança
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(data): guardar as configurações no aparelho`

---

### T3: Temas Ardósia e Alto contraste

**What**: `ThemeId`, as duas paletas novas e `ThouthskyTheme(light, dark)` lendo as opções.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/theme/Theme.kt` (modify)
**Depends on**: T2
**Reuses**: `PapelColors`, `NoiteColors`
**Requirement**: TEMA-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: padrão continua Papel/Noite (testes de tema existentes verdes); com escuro=Ardósia no modo escuro o fundo é `#1E2A2A`; com claro=Alto contraste no modo claro o fundo é `#FFFFFF`; mesmo tema nos dois modos funciona
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(ui): temas ardósia e alto contraste`

---

### T4: LockSession com tempo para rebloquear

**What**: Relógio e `relockAfter` injetáveis; `left()` substitui o rebloqueio imediato conforme a opção.
**Where**: `app/src/main/java/dev/thouthsky/app/platform/Authenticator.kt` (modify)
**Depends on**: T3
**Reuses**: `LockSession`
**Requirement**: PRIV-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: IMMEDIATELY igual ao atual (todos os testes de bloqueio existentes verdes); 1 min: desbloqueada antes de 60 s, bloqueada depois; nota aberta não é afetada até sair; adiamento durante autenticação e `renamed` continuam valendo
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(platform): tempo configurável para rebloquear notas`

---

### T5: Mover tarefa concluída para o fim

**What**: `moveDoneTaskToEnd(text, line)`.
**Where**: `app/src/main/java/dev/thouthsky/app/editor/MoveDoneTask.kt`
**Depends on**: T4
**Reuses**: `lineStartOf`
**Requirement**: GER-06
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: 1ª de 3 vai para o fim do bloco; última fica; blocos separados por linha comum não se misturam; linhas `[x]` existentes contam como bloco; texto fora do bloco intacto
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(editor): mover tarefa concluída para o fim do bloco`

---

### T6: Nota vazia com "# " e data ISO

**What**: `isBlankNote` usado no `NoteRepository.save`; `listDate(…, iso)` em ISO.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/FileNames.kt` (modify)
**Depends on**: T5
**Reuses**: `relativeDate`
**Requirement**: GER-02, GER-05
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: "# " e "#" e "  #  " são vazias (repositório não deixa arquivo); "# a" não é; `#tag` não é; ISO `2026-11-19` no fuso dado; não-ISO igual ao atual
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(domain): nota só com título vazio e data iso`

---

### T7: Ocultar markdown no realce

**What**: `highlight(…, hideSyntaxOutside)` escondendo símbolos fora da linha do cursor.
**Where**: `app/src/main/java/dev/thouthsky/app/editor/MarkdownHighlighter.kt` (modify)
**Depends on**: T6
**Reuses**: técnica do marcador de tarefa
**Requirement**: GER-03
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: cada símbolo (`#`, `**`, `_`, `~~`, `==`, `<u>`, `</u>`, `` ` ``) fora da linha do cursor recebe estilo invisível; na linha do cursor fica com a cor de sintaxe; sem o parâmetro igual ao atual; comprimento preservado
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: unit
**Gate**: full
**Status**: ✅ Complete
**Commit**: `feat(editor): ocultar símbolos do markdown fora da linha do cursor`

---

### T8: Abrir Configurações e navegar

**What**: Botão "Configurações" no rodapé da gaveta, `SettingsScreen` com os 4 itens, rotas das subtelas, "Voltar" e "Fechar".
**Where**: `app/src/main/java/dev/thouthsky/app/ui/settings/SettingsScreen.kt`
**Depends on**: None (fase anterior concluída)
**Reuses**: `CircleIconButton`, `AppTransitions`
**Requirement**: CFG-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: botão no rodapé à direita; lista na ordem; cada item abre a subtela com o título; Voltar volta à lista; Fechar volta às notas
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(ui): tela de configurações`

---

### T9: Tela Geral

**What**: Ícone de título (8 desenhos), Criar novas notas com, as 4 chaves.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/settings/GeneralSettingsScreen.kt`
**Depends on**: T8
**Reuses**: `TitleIcon`, `SettingsStore`
**Requirement**: GER-01, GER-02, GER-03, GER-04, GER-05, GER-06
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: padrões marcados conforme spec; escolher cada opção grava no store (e sobrevive a recriar a activity, L-002); 8 estilos listados com nome
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(ui): configurações gerais`

---

### T10: Tela Tipografia

**What**: Fontes (nome na própria fonte), tamanho/altura/margens com − +, prévia, Restaurar padrões.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/settings/TypographyScreen.kt`
**Depends on**: T9
**Reuses**: `Settings` passos
**Requirement**: TIP-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: valores exibidos; + e − mudam e desabilitam nos limites; prévia muda tamanho/fonte; Restaurar volta aos padrões
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(ui): configurações de tipografia`

---

### T11: Tela Temas

**What**: 4 cartões com prévia e ☀/☾; marcação dos temas em uso.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/settings/ThemesScreen.kt`
**Depends on**: T10
**Reuses**: `ThemeId.colors()`
**Requirement**: TEMA-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: 4 cartões na ordem; Papel ☀ e Noite ☾ marcados por padrão; tocar ☾ em Ardósia grava e marca; app inteiro muda de tema sem reiniciar
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(ui): escolha de temas`

---

### T12: Tela Privacidade

**What**: "Bloquear notas depois de" com as 4 opções.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/settings/PrivacyScreen.kt`
**Depends on**: T11
**Reuses**: `SettingsStore`
**Requirement**: PRIV-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: 4 opções na ordem; "Imediatamente" marcada por padrão; escolher grava
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: ui
**Gate**: full
**Status**: ✅ Complete
**Commit**: `feat(ui): configurações de privacidade`

---

### T13: Editor — ícone, nova nota, tipografia e ocultar markdown

**What**: O editor (e a nota da lixeira) lê `LocalSettings`: estilo do ícone, `# ` em nota nova, fonte/tamanho/altura/margem, ocultar símbolos fora da linha do cursor.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/EditorScreen.kt` (modify)
**Depends on**: None (fase anterior concluída)
**Reuses**: T6, T7, `TitleIndicator`
**Requirement**: GER-01, GER-02, GER-03, TIP-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: estilo escolhido aparece; nova nota com "Título 1" começa com `# ` e cursor depois, e sair sem digitar não deixa arquivo; fonte/tamanho/altura/margem aplicados ao campo (TextLayoutResult); com ocultar ligado, símbolo de outra linha invisível e o da linha do cursor visível, arquivo intacto; padrão = comportamento atual (testes existentes verdes)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(editor): aplicar ícone, tipografia e ocultar markdown`

---

### T14: Editor — autocompletar tags e mover tarefas

**What**: Sugestões de tag na barra do editor quando ligado; mover tarefa ao marcar quando ligado.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/editor/TagSuggestions.kt`
**Depends on**: T13
**Reuses**: `suggestionsAt`, `moveDoneTaskToEnd`
**Requirement**: GER-04, GER-06
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: `#id` mostra `ideias` e tocar completa com espaço; desligado não mostra; sem tags não mostra; marcar a 1ª de 3 tarefas move no campo e no arquivo; desmarcar não move; desligado não move
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(editor): autocompletar tags e mover tarefas concluídas`

---

### T15: Lista com datas ISO

**What**: A lista (e a lixeira e a busca, onde mostram data) usa `listDate` com a opção.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/NotesScreen.kt` (modify)
**Depends on**: T14
**Reuses**: `listDate`
**Requirement**: GER-05
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: ligado mostra `AAAA-MM-DD` na lista, na lixeira e na busca; desligado mostra a data relativa
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Status**: ✅ Complete
**Commit**: `feat(ui): datas iso na lista`

---

### T16: Privacidade nas telas protegidas

**What**: A `LockSession` recebe a opção do store; testes do prazo no editor, na lixeira e na busca.
**Where**: `app/src/main/java/dev/thouthsky/app/AppContainer.kt` (modify)
**Depends on**: T15
**Reuses**: T4
**Requirement**: PRIV-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI (relógio injetável): com 1 minuto, sair e reabrir antes do prazo não pede autenticação e depois pede — no editor, na nota da lixeira e pela busca (L-008/L-011); "Imediatamente" igual ao atual
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

**Tests**: ui
**Gate**: build
**Status**: ✅ Complete
**Commit**: `feat(platform): aplicar o tempo de rebloqueio nas telas`

---

## Validation Tables

| Tasks | Layer | Matrix | Task | Status |
| ----- | ----- | ------ | ---- | ------ |
| T1, T5–T7 | domain/editor | unit | unit | ✅ |
| T2, T4 | data/platform | unit | unit | ✅ |
| T3, T8–T16 | telas | ui | ui | ✅ |
