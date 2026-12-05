# Modelos — Specification

Pedido do usuário (2026-12-05, task 6 do levantamento das configurações do Obsidian).

## Decisões

| Ponto | Decisão |
| ----- | ------- |
| Onde ficam | `Documents/Thoughtsky/Modelos/`, um `.md` por modelo, sincronizados pelo Syncthing; no Obsidian basta escolher `Modelos` como pasta de modelos. Não aparecem na lista de notas (a lista só lê a raiz) |
| Como abrir | Segurar o ✎; um toque continua criando uma nota vazia |
| Variáveis | `{{date}}` (`dd/MM/yyyy`, ou `yyyy-MM-dd` com "Usar datas ISO 8601"), `{{time}}` (`HH:mm`), `{{title}}` (o nome do modelo); outras ficam como estão |
| Backup | Desde 2026-12-05 (pedido do usuário) o backup inclui `Modelos/` (MOD-04) |

## User Stories

### P1: Modelos

1. (MOD-01) The ⋮ do editor SHALL ter "Salvar como modelo" (depois de Exportar, MENU-01 passa a ter 8 itens): grava o texto da nota em `Modelos/`, com o nome da primeira linha ("Reunião 2" se já existe), e avisa "Modelo "X" salvo".
2. (MOD-02) WHEN o ✎ é segurado THEN SHALL abrir "Novo a partir de modelo" com os modelos por nome; tocar num abre o editor de uma nota nova com o texto do modelo e as variáveis trocadas (a primeira linha é o título). Sem modelos, a lista diz como criar um.
3. (MOD-03) Cada modelo da lista SHALL ter a lixeira, que pergunta "Apagar o modelo "X"?" e apaga o arquivo.

4. (MOD-04) The backup SHALL incluir os `.md` de `Modelos/` (como `Modelos/<nome>.md`); a restauração os devolve como faz com as notas: o mesmo conteúdo é pulado, outro conteúdo entra como "Nome 2"; caminhos para fora da pasta são ignorados.

## Testes (sem redundância)

- `TemplatesTest` (JVM): variáveis e data ISO.
- `TemplateStoreTest` (JVM): salvar pelo título com nome único, listar por nome só os `.md`, apagar.
- `BackupServiceTest` e `RestoreServiceTest`: MOD-04.
- `TemplatesScreenTest` (tela, a fiação): segurar o ✎ e escolher, lista vazia, apagar, Salvar como modelo.
