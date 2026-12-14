<p align="center">
  <img src="docs/logo.svg" alt="" width="112">
</p>

<h1 align="center">Thoughtsky</h1>

<p align="center">Notas em Markdown para Android. Design voltado para notas rápidas.</p>

As notas são arquivos `.md` comuns numa pasta que você escolhe. Dá para abrir a mesma pasta no Obsidian ou sincronizar com o Syncthing. O app não pede nenhuma permissão, nem internet: nada sai do celular.

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/shots/dark/lista.webp"><img src="docs/shots/light/lista.webp" alt="Lista de notas" width="240"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/shots/dark/editor.webp"><img src="docs/shots/light/editor.webp" alt="Editor com Markdown formatado" width="240"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/shots/dark/links.webp"><img src="docs/shots/light/links.webp" alt="Links entre notas" width="240"></picture>
</p>

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/shots/dark/anexos.webp"><img src="docs/shots/light/anexos.webp" alt="Nota com imagem anexada" width="240"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/shots/dark/modelos.webp"><img src="docs/shots/light/modelos.webp" alt="Nova nota a partir de modelo" width="240"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/shots/dark/bloqueio.webp"><img src="docs/shots/light/bloqueio.webp" alt="Nota bloqueada na lista" width="240"></picture>
</p>

## Recursos

- **Markdown vivo**: títulos, listas, tarefas, citações, tabelas e código formatados enquanto você escreve.
- **Links entre notas** com `[[Nome]]`, reescritos quando uma nota muda de nome.
- **Tags** com `#tag`, numa gaveta com a contagem de notas.
- **Busca** em todas as notas.
- **Anexos**: imagens, fotos da câmera e arquivos.
- **Fixar, arquivar e lixeira.**
- **Notas bloqueadas** e bloqueio do app com digital ou PIN.
- **Modelos** para notas que se repetem.
- **Exportar** em Markdown, texto ou PDF; compartilhar ou copiar várias notas de uma vez.
- **Backup e restauração** em `.zip`.
- **Quatro temas**: Papel, Noite, Ardósia e Alto contraste.

## Instalar

Baixe o APK na página de [Releases](../../releases) e abra no celular. O Android vai pedir para permitir a instalação pelo navegador.

Requer Android 11 ou mais novo.

## Compilar

Precisa do JDK 17 e do Android SDK.

```sh
./gradlew assembleDebug        # APK de teste
./gradlew testDebugUnitTest    # testes
```

Feito em Kotlin com Jetpack Compose.

## Licenças

As fontes Inter e Literata usam a SIL Open Font License (veja [`licenses/`](licenses)).
