# Configurações — Design

**Spec**: `.specs/features/configuracoes/spec.md`
**Status**: Approved (o usuário aprovou o spec e autorizou seguir, 2026-11-20)

---

## Architecture Overview

As opções viram um `Settings` imutável em Kotlin puro, com padrões e limites. Um `SettingsStore` (Jetpack DataStore Preferences) guarda e expõe `settings: StateFlow<Settings>`; o `AppContainer` cria o store e a raiz do app fornece as opções por um `CompositionLocal` (`LocalSettings`). Cada efeito lê as opções no lugar onde age: o tema na raiz, a tipografia e o markdown no editor, as datas na lista, o tempo de bloqueio na `LockSession`. As regras novas (mover tarefa, nota vazia, data ISO, ocultar símbolos) são funções puras.

```mermaid
graph TD
    DS[(DataStore no aparelho)] --> SS[SettingsStore]
    SS -->|StateFlow Settings| C[AppContainer]
    C --> ROOT[MainActivity: ThoughtskyTheme + LocalSettings]
    ROOT --> SCR[Telas de Configurações]
    SCR --> SS
    ROOT --> ED[Editor: ícone, tipografia, ocultar markdown, autocompletar, mover tarefas, nova nota]
    ROOT --> LST[Lista: datas ISO]
    C --> LS[LockSession: tempo para rebloquear]
```

---

## Code Reuse Analysis

| Component | Location | How to Use |
| --------- | -------- | ---------- |
| `TitleIconStyle`, `TitleIcon` | `ui/editor/TitleIcons.kt` | Seletor do ícone e editor |
| `ThoughtskyColors`, `PapelColors`, `NoiteColors`, `ThoughtskyTheme` | `ui/theme/Theme.kt` | Acrescentar Ardósia e Alto contraste; o tema recebe o par (claro, escuro) |
| `highlight` / `MarkdownVisualTransformation` | `editor/MarkdownHighlighter.kt` | Novo parâmetro para ocultar símbolos fora da linha do cursor |
| `toggleTask`, `lineStartOf` | `editor/FormatActions.kt` | Base para mover a tarefa concluída |
| `suggestionsAt`, `Suggestions.complete` | `domain/SearchSuggestions.kt` | Autocompletar tags no editor (só `#`) |
| `relativeDate` | `ui/notes/RelativeDate.kt` | Formatar a data em ISO quando ligado |
| `LockSession` | `platform/Authenticator.kt` | Tempo para rebloquear com relógio injetável |
| `CircleIconButton`, `AppTransitions`, `TestApp` | ui e testes | Botão da gaveta, rotas, testes |

---

## Components

### Settings (domain)

- **Location**: `domain/Settings.kt`
- **Model**:

```kotlin
data class Settings(
    val titleIcon: TitleIconChoice = TitleIconChoice.THIN_BARS,   // espelha TitleIconStyle (domínio não depende de UI)
    val newNoteStart: NewNoteStart = NewNoteStart.TEXT,           // TEXT | HEADING1
    val hideMarkdown: Boolean = false,
    val autocompleteTags: Boolean = true,
    val isoDates: Boolean = false,
    val moveDoneTasks: Boolean = false,
    val font: TextFont = TextFont.LITERATA,                       // LITERATA | INTER | SYSTEM_SANS | SYSTEM_SERIF | SYSTEM_MONO
    val fontSize: Int = 17,                                       // 12..24
    val lineHeight: Float = 1.6f,                                 // 1.2..2.0, passo 0.1
    val margin: Int = 16,                                         // 8..48, passo 4
    val lightTheme: ThemeId = ThemeId.PAPEL,
    val darkTheme: ThemeId = ThemeId.NOITE,
    val relockAfter: RelockAfter = RelockAfter.IMMEDIATELY,       // IMMEDIATELY | ONE_MINUTE | FIVE_MINUTES | FIFTEEN_MINUTES
)
```

- **Functions**: `settingsFrom(raw: Map<String, Any?>): Settings` (cada chave inválida, fora do limite ou desconhecida vira o padrão) e `Settings.toRaw()`. Mais `stepFontSize(+1/-1)`, `stepLineHeight`, `stepMargin` e `canIncrease`/`canDecrease`, que travam nos limites.

### SettingsStore (data)

- **Location**: `data/SettingsStore.kt`
- **Interface**: `settings: StateFlow<Settings>` e `suspend fun update(transform: (Settings) -> Settings)`. Usa o DataStore Preferences no arquivo `thoughtsky_settings`. Nos testes, a pasta do DataStore é injetável (TemporaryFolder).
- **Dependency**: `androidx.datastore:datastore-preferences` (versão estável compatível com compileSdk 36).

### Temas (ui/theme)

- `enum class ThemeId(label) { PAPEL("Papel"), NOITE("Noite"), ARDOSIA("Ardósia"), ALTO_CONTRASTE("Alto contraste") }`, com `ThemeId.colors()`.
- **ArdosiaColors**: fundo `#1E2A2A`, gaveta `#182222`, superfície `#2A3838`, texto `#E3ECEA`, secundário `#9DB3AF`, sintaxe `#58706B`, destaque `#9ED8CF`, sobre o destaque `#10201E`, selecionado `#2F5752`, sobre o selecionado `#E3ECEA`, divisória `#2F3E3D`, perigo `#F2857B`, ação fixar `#2B4A46`.
- **AltoContrasteColors**: fundo `#FFFFFF`, gaveta `#F2F2F2`, superfície `#EDEDED`, texto `#000000`, secundário `#3D3D3D`, sintaxe `#8A8A8A`, destaque `#1C3FBF`, sobre o destaque `#FFFFFF`, selecionado `#1C3FBF`, sobre o selecionado `#FFFFFF`, divisória `#BDBDBD`, perigo `#B3261E`, ação fixar `#1C3FBF`.
- `ThoughtskyTheme(light: ThemeId, dark: ThemeId)` escolhe pelo `isSystemInDarkTheme()`. O `MainActivity` lê as opções do store.

### LocalSettings (ui)

- `val LocalSettings = staticCompositionLocalOf { Settings() }`, fornecido na raiz com `collectAsState()`. As telas de Configurações recebem um callback `onUpdate` ligado ao store.

### Regras puras novas

- `editor/MoveDoneTask.kt`: `moveDoneTaskToEnd(text, line): String` move a linha marcada para o fim do bloco contínuo de linhas `- [ ]`/`- [x]`. Se já é a última, devolve igual. O `toggleTask` chama essa função quando a opção está ligada e a tarefa passou de `[ ]` para `[x]`.
- `domain/FileNames.kt`: `isBlankNote(text)` vale para texto em branco ou só `#` (com espaços). O `NoteRepository.save` usa `isBlankNote` no lugar de `isBlank`.
- `ui/notes/RelativeDate.kt`: `listDate(modifiedAt, now, zone, iso: Boolean)`, que em ISO devolve `yyyy-MM-dd`.
- `editor/MarkdownHighlighter.kt`: `highlight(text, colors, hideSyntaxOutside: IntRange? = null)`. Quando o intervalo é dado (a linha do cursor), os símbolos fora dele recebem `SpanStyle(color = Transparent, fontSize = 0.01.sp, letterSpacing = 0.sp)`, a mesma técnica que já esconde o `- ` das tarefas. A transformação passa a depender da linha do cursor.

### LockSession (modify)

- O construtor ganha `clock: () -> Long` e `relockAfter: () -> RelockAfter`.
- `lockAll()` passa a ser `left()`: com IMMEDIATELY limpa tudo, como hoje; com um tempo, guarda o instante. `isUnlocked(name)` fica falso se o tempo passou desde o último `left()`. Voltar antes do prazo mantém tudo desbloqueado.
- As proteções existentes (`guarding`, o adiamento durante a autenticação, `renamed`) continuam e são testadas de novo.

### Telas (ui/settings)

- **Rotas**: `settings`, `settings/geral`, `settings/tipografia`, `settings/temas` e `settings/privacidade`. "Fechar" faz `popBackStack(Routes.NOTES, false)`.
- **Telas**: `SettingsScreen` (lista em grupo arredondado, como na foto 8), `GeneralSettingsScreen` (grupos: Editor, Novas notas, Ícone de título com os 8 desenhos, Lista), `TypographyScreen` (fontes, ajustes − +, prévia e "Restaurar padrões", como na foto 7), `ThemesScreen` (cartões com prévia e ☀ ☾, como na foto 10) e `PrivacyScreen` (opções de tempo, como na foto 17).
- **Gaveta**: botão circular "Configurações" no rodapé, à direita.

---

## Error Handling Strategy

| Error Scenario | Handling | User Impact |
| -------------- | -------- | ----------- |
| Preferência corrompida, de outro tipo ou fora do limite | `settingsFrom` usa o padrão da chave | Nada visível |
| Falha de I/O do DataStore | `catch` emite os padrões e registra no log | O app abre com os padrões |

---

## Risks & Concerns

| Concern | Location | Impact | Mitigation |
| ------- | -------- | ------ | ---------- |
| Ocultar símbolos com fonte de 0,01 sp pode deixar o cursor ou a seleção estranhos | `MarkdownHighlighter.kt` | Edição esquisita perto dos símbolos | Os símbolos aparecem na linha do cursor; teste de UI do cursor + conferência no emulador |
| A transformação recria a cada mudança de linha do cursor | `EditorScreen.kt` | Desempenho | Recriar só quando a linha do cursor muda (`remember(line)`) |
| A mudança na `LockSession` pode reabrir falhas de bloqueio (L-008, L-011) | `platform/Authenticator.kt` | Segurança | Todos os testes de bloqueio existentes continuam; testes novos com relógio injetável nas 3 telas (editor, lixeira, busca) |
| O DataStore assíncrono atrasa o primeiro frame | `MainActivity` | O tema pisca | Usar `runBlocking { first() }` na criação (arquivo pequeno), documentado |
| Fontes do sistema variam por aparelho | `TypographyScreen` | Aparência diferente | Aceito; são as fontes padrão do Android |

---

## Tech Decisions

| Decision | Choice | Rationale |
| -------- | ------ | --------- |
| Persistência | DataStore Preferences | Padrão atual do Android para preferências; assíncrono e testável |
| Ocultar símbolos | Span invisível e quase sem largura, mesmo tamanho de texto | Mantém o mapeamento identidade (sem os problemas de paragraph style) |
| Settings no domínio sem depender da UI | `TitleIconChoice` espelha `TitleIconStyle` | O domínio continua em Kotlin puro testável na JVM |
