# Perfil — Specification

Pedido do usuário (2026-12-05): uma tela "Perfil", inspirada no "Sobre" do Obsidian, com a versão, o idioma (só português e inglês por agora) e "Obter ajuda", que abre uma issue do GitHub. "Compartilhar dados do aplicativo" sai de Avançado e vai para o Perfil. O app inteiro passa a ter os textos em arquivos de tradução (`values/strings.xml` em português, o padrão; `values-en/strings.xml` em inglês).

## Decisões

| Ponto | Decisão |
| ----- | ------- |
| Nome | "Perfil" (item e título da tela) |
| Tradução | O app inteiro de uma vez; o conteúdo das notas e os nomes de arquivos que o app gera (`Thoughtsky-backup-….zip`, `Sem título.md`, `Foto ….jpg`) não são traduzidos |
| Idioma | O idioma por app do Android (13+: também em Configurações do Android › Apps › Thoughtsky › Idioma); até o 12, guardado pelo app e aplicado ao recriar a tela. Sem escolha, segue o do celular: inglês em inglês, português em qualquer outro |
| Obter ajuda | `https://github.com/olbaplegal/thoughtsky/issues/new`, mesmo com o repositório privado (só abre para quem tem acesso) |

## User Stories

### P1: Perfil

1. (PERF-01) The tela "Configurações" SHALL mostrar "Perfil" no topo, num grupo só dele, acima de Geral; tocar abre a tela "Perfil" com Voltar e Fechar.
2. (PERF-01) The Perfil SHALL mostrar "Versão X (N)", com o `versionName` e o `versionCode` instalados.
3. (PERF-02) The Perfil SHALL mostrar "Idioma", "Alterar o idioma de exibição." e um botão com o idioma em uso e ⇕; tocar abre a lista dos idiomas ("Português do Brasil", "English", cada nome no próprio idioma), com a em uso marcada; tocar em outro troca o idioma do app na hora; fora da lista fecha sem mudar.
4. (PERF-02) Every texto do app SHALL existir em português e em inglês, com os mesmos valores (`%s`, `%d`).
5. (PERF-03) The Perfil SHALL mostrar "Obter ajuda", "Obter ajuda ao usar o Thoughtsky." e o botão "Abrir", que abre a página de nova issue no navegador.
6. (PERF-04) "Compartilhar dados do aplicativo" (ADV-01 AC 2) SHALL ficar no Perfil, não mais em Avançado; a busca nas configurações acha "Idioma", "Obter ajuda" e ele em "Perfil".

## Testes (sem redundância)

- `StringsTest` (JVM): toda chave do português existe no inglês com os mesmos valores (AC 4).
- `ProfileScreenTest` (tela, só a fiação): versão, tocar em English chama a troca, "Abrir" abre o link.
- O compartilhamento continua testado em `AdvancedSettingsScreenTest`, agora entrando pelo Perfil; a ordem das seções em `ImportSettingsScreenTest`.
- As telas continuam testadas em português (`robolectric.properties`: `qualifiers=pt-rBR`); não há teste de tela repetido em inglês.
