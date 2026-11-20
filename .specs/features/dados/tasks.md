# Dados — Tasks

## Execution Protocol (MANDATORY -- do not skip)

Implement these tasks with the `tlc-spec-driven` skill: **activate it by name and follow its Execute flow and Critical Rules.** Do not search for skill files by filesystem path. The skill is the source of truth for the full flow (per-task cycle, sub-agent delegation, adequacy review, Verifier, discrimination sensor).

**If the skill cannot be activated, STOP and tell the user - do not proceed without it.**

---

**Design**: `.specs/features/dados/design.md`
**Status**: Done

---

## Test Coverage Matrix

> Inferred from the existing suite (~839 tests). Guidelines: none - strong defaults. Lessons: confirmed L-005, L-006; candidates incl. L-001, L-002, L-008, L-011, L-014.

| Code Layer | Required Test Type | Coverage Expectation | Location Pattern | Run Command |
| ---------- | ------------------ | -------------------- | ---------------- | ----------- |
| domain | unit | Todos os ramos; edge cases | `app/src/test/java/dev/thouthsky/app/domain/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| data (serviços) | unit (pasta temporária, zips reais) | Caminho feliz, conflito, inválido, falha, zip slip | `app/src/test/java/dev/thouthsky/app/data/*Test.kt` | `./gradlew :app:testDebugUnitTest` |
| Telas / platform | ui (Robolectric) | Fluxos com fakes: confirmar, cancelar, mensagens | `app/src/test/java/dev/thouthsky/app/{ui,platform}/**/*Test.kt` | `./gradlew :app:testDebugUnitTest` |

## Gate Check Commands

| Gate Level | When to Use | Command |
| ---------- | ----------- | ------- |
| Quick | Tarefas com testes | `./gradlew :app:testDebugUnitTest` |
| Full | Fim de fase | `./gradlew :app:testDebugUnitTest :app:lintDebug` |
| Build | Última tarefa | `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` |

---

## Execution Plan

### Phase 1: Serviços e regras

```
T1 → T2 → T3 → T4
```

### Phase 2: Fluxos e telas

```
T5 → T6 → T7 → T8
```

---

## Task Breakdown

### T1: `\#` não é tag + opções de importação

**What**: TagParser ignora `\#`; `Settings` ganha `importUseFileName`, `importAvoidAccidentalTags` (padrão false) e `reset()`.
**Where**: `app/src/main/java/dev/thouthsky/app/domain/TagParser.kt` (modify)
**Depends on**: None
**Reuses**: `settingsFrom`
**Requirement**: IMP-01, ADV-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: `\#tag` não é tag (tagsOf, tagRanges, gaveta, busca, realce); `#tag` continua; novas chaves com padrão/ida-volta/inválido; reset volta tudo ao padrão
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(domain): escape de tag e opções de importação`
**Status**: ✅ Complete

---

### T2: BackupService

**What**: `writeBackup(out)` com zip das notas, lixeira e `.thouthsky.json`.
**Where**: `app/src/main/java/dev/thouthsky/app/data/BackupService.kt`
**Depends on**: T1
**Reuses**: `NoteFileStore`
**Requirement**: BKP-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: entradas e bytes exatos; lixeira vazia (sem `.lixeira/`); sem `.thouthsky.json` quando não existe; pasta intacta (bytes e mtime); falha de escrita propaga IOException
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(data): backup das notas em zip`
**Status**: ✅ Complete

---

### T3: RestoreService

**What**: `restore(input)` juntando sem apagar, conflitos com ` 2`, marcas aplicadas aos nomes finais, inválido, falha, zip slip.
**Where**: `app/src/main/java/dev/thouthsky/app/data/RestoreService.kt`
**Depends on**: T2
**Reuses**: `uniqueFileName`, `MetaStore`, `NoteRepository` (lock + refresh)
**Requirement**: BKP-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: restaura nota apagada; igual ignorada; diferente vira ` 2` e marcas seguem o nome final; lixeira restaurada; inválido (sem .md/json, zip corrompido) → INVALID sem mudanças; `../x.md` e caminho absoluto ignorados; falha no meio mantém existentes; ida e volta backup→restore reproduz a pasta
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: unit
**Gate**: quick
**Commit**: `feat(data): restaurar backup sem apagar notas`
**Status**: ✅ Complete

---

### T4: ImportService

**What**: importar arquivos com as opções; resultado ok/falhas.
**Where**: `app/src/main/java/dev/thouthsky/app/data/ImportService.kt`
**Depends on**: T3
**Reuses**: `tagRanges`, `titleOf`, `uniqueFileName`
**Requirement**: IMP-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes: .md e .txt viram notas com o texto; nome pela regra do título; colisão ` 2`; mesmo arquivo duas vezes; useFileName (com e sem 1ª linha igual); avoidAccidentalTags troca só os `#` de tag; UTF-8 inválido com `�`; arquivo que falha conta em `failed`
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug`

**Tests**: unit
**Gate**: full
**Commit**: `feat(data): importar arquivos md e txt como notas`
**Status**: ✅ Complete

---

### T5: DocumentPicker e RealDataActions — backup

**What**: `DocumentPicker` (real + fake), `RealDataActions` no AppContainer; fluxo de backup com mensagens.
**Where**: `app/src/main/java/dev/thouthsky/app/platform/RealDataActions.kt`
**Depends on**: None (fase anterior concluída)
**Reuses**: `DocumentCreator`, `BackupService`
**Requirement**: BKP-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: ⋮ › "Fazer backup de todas as notas" pede `Thouthsky-backup-AAAA-MM-DD.zip` (relógio fixo) e `application/zip`; grava o zip; "Backup concluído"; cancelar sem mensagem; falha "Não foi possível fazer o backup."
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): fazer backup pelo menu da gaveta`
**Status**: ✅ Complete

---

### T6: Restaurar pelo menu

**What**: fluxo de restaurar com seletor, confirmação e mensagens.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/notes/RestoreDialog.kt`
**Depends on**: T5
**Reuses**: `RestoreService`, `DocumentPicker`
**Requirement**: BKP-02
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: seletor só `.zip`; diálogo "Restaurar o backup? As notas atuais são mantidas." com Restaurar/Cancelar; restaurar recarrega a lista e mostra "Backup restaurado"; inválido mostra "Este arquivo não é um backup do Thouthsky."; falha "Não foi possível restaurar o backup."; cancelar no seletor/diálogo não muda nada
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): restaurar backup pelo menu da gaveta`
**Status**: ✅ Complete

---

### T7: Importar (menu e Configurações › Importação)

**What**: fluxo de importar e tela Importação (2 chaves + atalho); lista de Configurações com Importação e Avançado.
**Where**: `app/src/main/java/dev/thouthsky/app/ui/settings/ImportSettingsScreen.kt`
**Depends on**: T6
**Reuses**: `ImportService`, `DocumentPicker`
**Requirement**: IMP-01, ADV-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: ordem das 6 seções; chaves com padrão desligado e persistência; importar pelo ⋮ e pela tela cria as notas e mostra "N notas importadas" / "N notas importadas, M com erro"; opções aplicadas
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest`

**Tests**: ui
**Gate**: quick
**Commit**: `feat(ui): importar notas e tela de importação`
**Status**: ✅ Complete

---

### T8: Tela Avançado

**What**: "Compartilhar dados do aplicativo" (JSON via FileProvider) e "Excluir dados do aplicativo" (confirmação, reset).
**Where**: `app/src/main/java/dev/thouthsky/app/ui/settings/AdvancedSettingsScreen.kt`
**Depends on**: T7
**Reuses**: `NoteSharer`, `SettingsStore`
**Requirement**: ADV-01
**Tools**: MCP: NONE · Skill: NONE
**Done when**:
- [x] Testes de UI: intent de compartilhamento com o arquivo `thouthsky-configuracoes.json` contendo todas as opções; excluir pede confirmação, volta Papel/Literata/padrões; notas, lixeira e `.thouthsky.json` intactos (bytes)
- [x] Gate check passes: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

**Tests**: ui
**Gate**: build
**Commit**: `feat(ui): tela avançado com compartilhar e excluir dados`
**Status**: ✅ Complete

---

## Validation Tables

| Tasks | Layer | Matrix | Task | Status |
| ----- | ----- | ------ | ---- | ------ |
| T1 | domain | unit | unit | ✅ |
| T2–T4 | data | unit | unit | ✅ |
| T5–T8 | telas/platform | ui | ui | ✅ |
