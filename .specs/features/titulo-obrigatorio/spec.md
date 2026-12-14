# Título obrigatório e válido

Pedido do usuário (2026-12-10): hoje dá para escrever uma nota e sair sem título (o nome do arquivo); o usuário deve sempre escrever o título, e os caracteres dele devem ser validados.

## Decisões

| Ponto | Decisão | Motivo |
| ----- | ------- | ------ |
| O que é o título | A linha 1 do texto, sem os `#` e espaços do começo (não a primeira linha preenchida) | É a linha que o editor desenha como título (TIT-01); antes, com a linha 1 vazia, o arquivo ganhava o nome da primeira linha do corpo sem o usuário perceber |
| Nota sem título ao sair | Opção "Nota sem título" (Geral › Editor): "Avisar" (padrão: a nota não sai e o aviso aparece) ou "Usar o começo do texto": a linha do título recebe as primeiras palavras (até 5) da primeira linha do corpo com texto, ou, se houver pontuação (`. , ; : ! ? …` ou um caractere proibido) antes disso, o texto antes da pontuação. Marcadores de lista, citação, tarefa e cabeçalho e o markdown da linha (`* ~ ` + "`" + ` [ ]`) não entram. O corpo fica igual; é um passo de desfazer; o título novo passa pelas mesmas regras; sem palavras para pegar, age como "Avisar" | Escolha do usuário: avisar como padrão; ajustes de 2026-12-10: "Enquanto escrevo" virou "usar a primeira linha", que virou "usar o começo do texto". As 5 palavras são uma escolha do Claude (o usuário disse "as primeiras palavras") |
| Como avisa | Caixa vermelha com bico apontando para o título, logo abaixo dele, como a do Obsidian (imagem do usuário). Não pega toques | Escolha do usuário, para os dois avisos |
| Caracteres proibidos | `\ / : * ? " < > | [ ]` | O Android (SAF) e o Windows (Syncthing) recusam os nove primeiros; `[ ]` quebram os `[[links]]`. `#` e `^` são permitidos (etiquetas no título); decisão do usuário |
| Outros limites | Sem ponto no começo nem no fim; no máximo 100 caracteres | Um nome com ponto no começo fica oculto; os 100 já eram o corte do nome do arquivo |
| Caractere proibido | Pode digitar; o aviso aparece na hora e a nota não sai até corrigir | Escolha do usuário (alternativa B, com a caixa em vez de sublinhado) |
| Notas antigas | Só são cobradas quando editadas nessa abertura; abrir e sair sem mexer não avisa | Não prende quem só está lendo |
| Gravação automática | Continua: enquanto não há título, o arquivo usa o nome de sempre (`titleOf`); ir para o fundo grava sem barrar | Não perder texto se o app for fechado |
| Saídas barradas | Voltar (do sistema e ←) e "Arquivar". Não barram: "Mover para a lixeira", abrir um link (a nota fica por baixo) e a saída forçada de nota bloqueada | A lixeira é descartar; o link volta para a nota |
| Datas de "Criar novas notas com" | Passam a `10-12-2026`, `10-12-2026 14h30`, `2026-12-10` e `2026-12-10 14h30` | A data é o título e tinha `/` ou `:`; decisão do usuário |
| Nome repetido | O título não pode dar o nome de arquivo de outra nota da pasta (sem diferenciar maiúsculas): "Já existe um arquivo com o mesmo nome". Enquanto isso, a gravação automática (1 s parado) não grava; ir para o fundo ainda grava, como `Nome 2.md`, para não perder texto | Pedido do usuário (2026-12-10); antes o app ganhava ` 2` sem avisar. Bug de 2026-12-14: o aviso aparecia, mas a nota já estava gravada como `Nome 2.md` |
| Mensagem da falta de título | "Falta o título" ("Title missing") | Pedido do usuário (2026-12-10), mais simples |
| Como descartar | Apagar todo o texto (nota vazia não é guardada) ou mandar para a lixeira | Sem botão de descartar no aviso |

## Requisito TITULO-01: título obrigatório

1. WHEN o usuário sai de uma nota editada sem título THEN o editor SHALL continuar na nota, mostrar o aviso "Falta o título" e pôr o cursor no fim da linha 1, com o teclado.
2. The app SHALL considerar sem título a nota não vazia cuja linha 1, sem `#` e espaços, é vazia.
3. The aviso de falta de título SHALL aparecer só depois de uma saída barrada, e SHALL sumir quando o título for escrito.
4. The Geral › Editor SHALL ter "Nota sem título" com "Avisar" (padrão) e "Usar o começo do texto".
5. WHILE a opção é "Usar o começo do texto" WHEN o usuário sai de uma nota editada sem título THEN o editor SHALL escrever na linha do título as primeiras palavras (até 5) da primeira linha do corpo com texto, parando na primeira pontuação, sem marcadores nem markdown, e sair; se não houver palavras, ou se o título novo quebrar outra regra (TITULO-02, TITULO-03), SHALL continuar na nota com o aviso.
6. WHEN uma nota é aberta e fechada sem edição THEN o editor SHALL sair sem aviso, seja qual for o título.

## Requisito TITULO-02: caracteres do título

1. WHEN o título de uma nota editada tem `\ / : * ? " < > | [ ]`, começa ou termina com ponto ou passa de 100 caracteres THEN o aviso SHALL aparecer na hora, com a regra quebrada.
2. WHEN o usuário tenta sair (Voltar, ←, Arquivar) com o título inválido THEN o editor SHALL continuar na nota com o cursor no título.
3. WHEN o título é corrigido THEN o aviso SHALL sumir.
4. The app SHALL continuar trocando os caracteres proibidos por `-` no nome do arquivo de notas importadas ou criadas fora do app.
5. The datas de "Criar novas notas com" SHALL ser escritas sem `/` nem `:`.

## Requisito TITULO-03: nome repetido

1. WHEN o título de uma nota editada dá o nome de arquivo de outra nota da pasta (sem diferenciar maiúsculas) THEN o aviso "Já existe um arquivo com o mesmo nome" SHALL aparecer na hora.
2. WHEN o usuário tenta sair (Voltar, ←, Arquivar) com o nome repetido THEN o editor SHALL continuar na nota com o cursor no título, e a outra nota SHALL ficar como estava.
3. WHILE o título dá o nome de outra nota THEN a gravação automática SHALL esperar (sem criar `Nome 2.md`); ir para o fundo SHALL gravar.

## Testes

- `EditorViewModelTest`: a gravação automática espera com o nome de outra nota (TITULO-03 AC 3).
- `domain/FileNamesTest`: `titleProblem` (cada regra uma vez) e `shownTitleProblem` (quando aparece). `titleFromBody`/`withTitleFromBody` (palavras, pontuação, marcadores, nada para pegar). `SettingsTest`: padrão e ida e volta da opção. `NewNoteTest`: formatos das datas.
- Tela (só a fiação): `TitleRequiredTest` (Voltar barrado e liberado, "Usar o começo do texto", caractere proibido barra "Arquivar", nota não mexida sai, nome repetido) e `GeneralSettingsScreenTest` (a opção grava).
- No celular (UAT): posição e cores da caixa nos 4 temas; "Usar o começo do texto" com notas reais (listas, links, pontuação); o teclado abre ao barrar a saída.
