# Dados — Design

**Spec**: `.specs/features/dados/spec.md`
**Status**: Approved (usuário: "vai fundo", 2026-11-20)

---

## Architecture Overview

Backup, restaurar e importar são serviços de dados testáveis na JVM. Eles operam sobre a pasta de notas (`NoteFileStore`/`MetaStore`) e sobre streams que vêm de fora. As partes do Android (o "Salvar como", o seletor de arquivos e o compartilhamento) ficam atrás das interfaces que já existem (`DocumentCreator`) e de uma interface nova, `DocumentPicker` (abrir um ou vários documentos). Uma `RealDataActions` substitui a `ComingSoonDataActions` no `AppContainer` e liga o menu ⋮ da gaveta aos serviços. As telas Importação e Avançado entram em Configurações. O app deixa de reconhecer `\#` como tag em todos os lugares.

```mermaid
graph TD
    MENU[⋮ da gaveta / Configurações] --> DA[RealDataActions]
    DA --> BK[BackupService: zip de *.md, .lixeira/*.md, .thoughtsky.json]
    DA --> RS[RestoreService: lê zip, junta sem apagar, ' 2' em conflito, marcas]
    DA --> IM[ImportService: .md/.txt → notas, opções de título e \\#]
    BK --> DC[DocumentCreator (Salvar como)]
    RS --> DP[DocumentPicker (abrir .zip)]
    IM --> DP
    ADV[Tela Avançado] --> SH[NoteSharer: thoughtsky-configuracoes.json]
    ADV --> SS[SettingsStore.reset]
```

## Components

- **`data/BackupService.kt`**: `writeBackup(out: OutputStream)`. Grava com `ZipOutputStream` em UTF-8 as entradas `<nome>.md`, `.lixeira/<nome>.md` e `.thoughtsky.json`, se existirem, e não altera nada na pasta.
- **`data/RestoreService.kt`**: `restore(input: InputStream): RestoreResult`.
  - **Validação**: o zip é válido se tiver pelo menos um `.md` ou o `.thoughtsky.json`. Entradas com `..`, caminho absoluto ou fora de `''`/`.lixeira/` são ignoradas.
  - **Cópia**: as notas vão pela `NoteFileStore`. Um arquivo de mesmo nome e conteúdo igual é ignorado. Com conteúdo diferente, entra com `uniqueFileName` (` 2`, ` 3`…).
  - **Marcas**: as do backup são aplicadas aos nomes finais (pinned, locked, archived, inclusive as da `.lixeira/`) e juntadas às atuais.
  - **Falha no meio**: o que já foi copiado fica (nada é apagado); o retorno é FAILED.
  - **Resultado**: `RESTORED`, `INVALID` ou `FAILED`, e o repositório faz `refresh()`.
- **`data/ImportService.kt`**: `import(files: List<Pair<String, InputStream>>, options): ImportResult(ok, failed)`.
  - **Leitura**: UTF-8, trocando os bytes inválidos.
  - **`useFileName`**: põe `# <nome sem extensão>` na primeira linha, salvo se ela já for esse título.
  - **`avoidAccidentalTags`**: troca por `\#` todo `#` que `tagRanges` reconhece.
  - **Gravação**: pela regra do título e `uniqueFileName`.
- **`domain/TagParser.kt`**: um `#` precedido por `\` não forma tag. Isso vale para `tagsOf` e `tagRanges`, e portanto para a gaveta, a busca, o realce e a exportação.
- **`domain/Settings.kt`**: `importUseFileName = false`, `importAvoidAccidentalTags = false` e `reset()`, que volta aos padrões.
- **`platform/DocumentPicker.kt`**: `suspend fun open(mimes: List<String>): InputStream?` e `suspend fun openMany(mimes): List<Pair<String, InputStream>>`. A implementação real usa `ActivityResultContracts.OpenDocument` e `OpenMultipleDocuments`, registrados no `MainActivity`; o nome vem de `OpenableColumns.DISPLAY_NAME`. Há um fake para os testes.
- **`platform/RealDataActions.kt`**:
  - **backup**: abre o `DocumentCreator` com `Thoughtsky-backup-AAAA-MM-DD.zip` e `application/zip`.
  - **restore**: abre o `DocumentPicker` só para `.zip` e mostra um diálogo de confirmação; esse diálogo é exibido pela UI por um estado observável.
  - **import**: chama `openMany` com `text/markdown`, `text/plain` e `text/*`.
  - **Mensagens**: as do spec, enviadas pelo `show`.
- **UI**:
  - `SettingsScreen` lista Geral, Tipografia, Temas, Privacidade, Importação e Avançado.
  - `ImportSettingsScreen` tem as 2 chaves e "Importar notas".
  - `AdvancedSettingsScreen` tem "Compartilhar dados do aplicativo" (um JSON das configurações via `NoteSharer` com `EXTRA_STREAM` de um `FileProvider` em cache) e "Excluir dados do aplicativo" (com confirmação e `settingsStore.update { Settings() }`).

## Risks

| Risk | Mitigation |
| ---- | ---------- |
| Zip slip (caminhos maliciosos) | Filtrar as entradas; teste com `../x.md` e caminho absoluto |
| Restaurar no meio de uma edição | O restore usa o Mutex do repositório; nunca apaga nada |
| `FileProvider` para compartilhar o JSON exige configuração no manifesto | Declarar o provider com um path em cache; testar o intent com Robolectric |
| `\#` mudar o comportamento de notas que já existem | Só afeta textos com `\#`, que antes eram tags "acidentais"; testes de não regressão no TagParser |
| Seletores reais do Android não testáveis | Fakes nos testes; conferência no aparelho |
