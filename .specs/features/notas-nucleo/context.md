# Núcleo de Notas — Context

**Gathered:** 2026-11-18
**Spec:** `.specs/features/notas-nucleo/spec.md`
**Status:** Ready for design

---

## Feature Boundary

Escrever, salvar como `.md`, listar, organizar por `#tags` (gaveta) e mandar para a lixeira; editor com markdown discreto e barra de formatação; tema que segue o sistema. Busca, menu da nota, temas/tipografia/configurações ficam para funcionalidades seguintes.

---

## Implementation Decisions

### Tecnologia

- Kotlin + Jetpack Compose (escolha do usuário, em vez de Flutter).

### Armazenamento

- Cada nota é um arquivo `.md` (escolha do usuário, em vez de banco local).
- Pasta fixa `Documents/Thoughtsky/` (escolha do usuário), o que exige `MANAGE_EXTERNAL_STORAGE`.

### Arquivo e tags

- O nome do arquivo é o título (a primeira linha).
- As tags são `#tags` no texto, como no Bear; todos os arquivos ficam na raiz da pasta.
- A lixeira é a subpasta `.lixeira/`.

### Agent's Discretion

- Regras de título, nomes repetidos, intervalo do salvamento automático, sintaxe de tag e ordem da lista: definidas como premissas no spec.

### Declined / Undiscussed Gray Areas → Assumptions

- Conflito com edição externa (Syncthing): a última escrita vence, e a lista relê a pasta ao voltar para o app. Registrado no spec.

---

## Specific References

- Design aprovado: https://claude.ai/artifact/RXGCyq9u1icz6P7WcBfVCe (fileiras 1 e 2). Telas A, B, D e H e o editor claro e escuro valem para este corte.
- Referência de comportamento: Bear para iOS (capturas enviadas pelo usuário).

---

## Deferred Ideas

- Busca (tela I).
- Menu da nota: compartilhar, exportar, fixar, arquivar, duplicar, bloquear (tela C).
- Configurações, escolha de temas e tipografia (telas E, F, G).
- Filtros Tarefas/Hoje/Bloqueadas/Fixadas na gaveta.
- Imagens e miniaturas na lista.
