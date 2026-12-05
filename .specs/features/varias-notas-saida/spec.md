# Compartilhar, copiar e exportar várias notas

Pedido do usuário (2026-12-05, item 4 das ideias adiadas): no modo de seleção, "Compartilhar", "Copiar como" e "Exportar" também funcionam com 2 ou mais notas marcadas. Compartilhar e exportar geram um `.zip`; copiar junta as notas num texto só. Substitui a linha "Compartilhar/copiar/exportar várias notas de uma vez" do Out of Scope de `selecao/spec.md` e muda SEL-03 AC 7 (as três ações deixam de ficar desativadas com mais de uma nota).

## Decisões

| Ponto | Decisão | Motivo |
| ----- | ------- | ------ |
| Com 1 nota marcada | Como hoje: compartilha o texto, copia a nota e exporta o arquivo solto | Escolha do usuário |
| Compartilhar (2+) | Janela de compartilhar do Android com um `.zip` com o `.md` de cada nota | Escolha do usuário: compartilhar em zip |
| Exportar ▸ formato (2+) | O submenu continua (Markdown, Texto, PDF); "Salvar como" de um `.zip` com um arquivo por nota naquele formato | Escolha do usuário: exportar em zip |
| Copiar como ▸ formato (2+) | `título` + linha em branco + corpo + linha em branco, e repete; o último corpo não ganha a linha em branco do fim. Em "Texto puro" o título e o corpo vêm sem markdown | Formato pedido pelo usuário |
| Título e corpo | O título é o da nota (`titleOf`, o mesmo que dá nome ao arquivo); o corpo é o texto depois da primeira linha, sem as linhas em branco do começo e do fim. Nota sem corpo: só o título | Mesma regra do resto do app |
| Ordem | A da lista na tela | O que o usuário vê |
| Anexos | Não vão no zip; os links para eles ficam no texto | Escolha do usuário |
| Etiquetas | Segue "Manter etiquetas na exportação" (GER-08 AC 7), em copiar e exportar; compartilhar manda o `.md` como está, como hoje | Mesma regra de uma nota |
| Notas bloqueadas | Se alguma marcada está bloqueada, pede a autenticação uma vez antes; cancelar não faz nada (L-008) | Uma autenticação para a ação inteira, como Desbloquear várias |
| Nome do zip | `Thoughtsky-<N>-notas-<AAAA-MM-DD>.zip` | Diz o que tem e quando |
| Nomes dentro do zip | O nome do arquivo da nota sem `.md`, mais a extensão do formato (`.md`, `.txt`, `.pdf`) | Os nomes de arquivo já são únicos na pasta |
| Mensagens | Copiar: "Copiado" (como hoje). Exportar: "Exportado" / "Não foi possível exportar." (como hoje) | Mesmo padrão |

## Requisito MULT-01: copiar várias

1. WHEN 2 ou mais notas estão marcadas e o usuário escolhe "Copiar como" ▸ "Markdown" THEN o app SHALL copiar, na ordem da lista, `título\n\ncorpo` de cada nota, separadas por uma linha em branco, e mostrar "Copiado".
2. WHEN o formato é "Texto puro" THEN título e corpo SHALL vir sem markdown (`plainTextOf`).

## Requisito MULT-02: compartilhar várias

1. WHEN 2 ou mais notas estão marcadas e o usuário toca em "Compartilhar" THEN o app SHALL abrir a janela de compartilhar com um `.zip` (`application/zip`) com o `.md` de cada nota.

## Requisito MULT-03: exportar várias

1. WHEN 2 ou mais notas estão marcadas e o usuário escolhe "Exportar" ▸ formato THEN o app SHALL pedir onde salvar `Thoughtsky-<N>-notas-<data>.zip` e gravar nele um arquivo por nota naquele formato.
2. Cancelar o "Salvar como" SHALL não gravar nada nem mostrar mensagem; uma falha SHALL mostrar "Não foi possível exportar.".

## Requisito MULT-04: notas bloqueadas

1. WHEN alguma nota marcada está bloqueada THEN copiar, compartilhar e exportar SHALL pedir a autenticação uma vez antes; cancelada, nada acontece.

## Plano de testes

Cada regra uma vez, no nível mais barato; os testes de tela só conferem que cada ação chega na função certa.

| Nível | Teste | Cobre |
| ----- | ----- | ----- |
| Domínio | texto copiado de várias notas | MULT-01 AC 1 e 2 (ordem, separadores, título/corpo, nota sem corpo, texto puro) |
| Domínio | nome do zip e nomes dentro dele | Nome com N e data; extensão por formato |
| Dados | zip gerado | Um arquivo por nota, conteúdo de cada formato |
| Tela | copiar 2 notas | Fiação de MULT-01 |
| Tela | compartilhar 2 notas | Fiação de MULT-02 |
| Tela | exportar 2 notas | Fiação de MULT-03 AC 1 |
| Tela | 2 notas, uma bloqueada, autenticação cancelada | MULT-04 (um caso basta: é a mesma função para as três ações) |
| Tela (alterado) | `contentActionsAreDisabledWithMoreThanOneNote` | Passa a conferir que as três ficam ativas com 2+ |

Não testado de novo: conversão para texto puro (`PlainTextTest`), remoção de etiquetas (`ExportTextTest`), cada formato pela tela, cancelar/falhar o "Salvar como" (o mesmo `NoteExporter` de uma nota, já coberto em `ExportNoteTest`).
