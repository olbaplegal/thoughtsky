# Thoughtsky

Notas em Markdown para Android. Simples e só no seu celular.

As notas são arquivos `.md` comuns numa pasta que você escolhe. Dá para abrir a mesma pasta no Obsidian ou sincronizar com o Syncthing. O app não pede nenhuma permissão, nem internet: nada sai do celular.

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
