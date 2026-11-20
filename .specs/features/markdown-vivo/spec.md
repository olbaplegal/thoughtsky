# Markdown Vivo — Specification

## Problem Statement

Testando no celular, o usuário pediu que o editor se comporte como o Bear ao escrever. Três pontos:

1. Os símbolos de uma marcação já fechada (ex.: `**negrito**`) não devem aparecer, a não ser quando o cursor está dentro dela.
2. O efeito deve começar assim que a marcação é aberta (ex.: `**negrito` já fica em negrito até o `**` de fechamento).
3. O toque nos botões (i) e ⋮ do topo do editor tem um efeito visual estranho no celular dele; deve ser bem desenhado em qualquer aparelho.

## Goals

- [ ] Escrever markdown vendo só o texto formatado, com os símbolos aparecendo apenas onde se está editando.
- [ ] Ver a formatação já ao abrir a marcação, sem esperar o fechamento.
- [ ] O toque em (i) e ⋮ ter o mesmo efeito, contido no formato da pílula, em qualquer celular.

## Out of Scope

| Feature | Reason |
| ------- | ------ |
| Esconder os marcadores de lista `- ` e de citação `> ` | Não pedido; continuam visíveis (tarefas já mostram ☐/☑) |
| Formatação viva de links `[texto](url)` | Não pedido nesta rodada |
| Mudar o efeito de toque dos outros botões do app | Pedido só para (i) e ⋮ |

---

## Assumptions & Open Questions

| Assumption / decision | Chosen default | Rationale | Confirmed? |
| --------------------- | -------------- | --------- | ---------- |
| Símbolos ocultos | Passa a ser o comportamento padrão do editor: a opção "Ocultar markdown" em Configurações › Geral vem **ligada** por padrão; desligada, os símbolos aparecem sempre (apagados), como antes | Pedido do usuário; a opção continua para quem prefere ver tudo | n |
| Aparelhos que já salvaram a opção | Quem já gravou "Ocultar markdown" (ligado ou desligado) antes desta versão mantém o valor salvo; o novo padrão vale para quem nunca salvou | Não mudar sozinho uma escolha já gravada; o usuário confirmou que o markdown vivo funciona no celular dele (2026-11-20) | y |
| Quando um símbolo aparece | Só quando o cursor está dentro da marcação, contando as bordas (do primeiro caractere do símbolo de abertura até logo depois do símbolo de fechamento); para `#`/`##`/`###` de título, quando o cursor está naquela linha de título | "Se o cursor estiver nele, aparece" | n |
| Símbolos tratados | `**`, `_`, `*` (itálico), `~~`, `==`, `<u>`/`</u>`, `` ` `` e o `#` de título; o `#` de tag continua sempre visível | Mesmos símbolos do realce atual | n |
| Marcação aberta sem fechamento | O estilo vale do símbolo de abertura até o fim da linha (o texto da linha seguinte não é afetado); o símbolo de abertura aparece apagado enquanto não houver fechamento | "Fica em negrito até fechar a sintaxe" sem tomar a nota inteira | n |
| Fechamento | Ao digitar o símbolo de fechamento, o estilo passa a valer só entre os dois símbolos | Comportamento do Bear | n |
| Efeito de toque em (i) e ⋮ | Cada botão ocupa metade da pílula; o efeito é um círculo de raio fixo (22 dp, a altura inteira da pílula) centrado no ícone, que fica redondo, sem cortes, com a cor do tema e opacidade padrão do Material 3, igual em qualquer aparelho | Pedido do usuário (2026-11-20): efeito circular, mas consistente entre fabricantes | y |
| Arquivo | O `.md` sempre guarda todos os símbolos (só o desenho muda) | AD-001 | y |

**Open questions:** none - all resolved or logged above.

---

## User Stories

### P1: Símbolos só onde se está editando ⭐ MVP

**User Story**: Como usuário, quero ver `**negrito**` como **negrito**, e os `**` só quando meu cursor estiver ali.

**Why P1**: Pedido direto.

**Acceptance Criteria**:

1. WHILE "Ocultar markdown" está ligada, the editor SHALL desenhar sem cor e sem largura os símbolos de toda marcação fechada que não contém o cursor.
2. WHEN o cursor entra numa marcação (incluindo logo antes do símbolo de abertura e logo depois do de fechamento) THEN o editor SHALL mostrar os símbolos dessa marcação na cor de sintaxe.
3. WHEN o cursor sai da marcação THEN os símbolos dela SHALL voltar a ficar ocultos.
4. The editor SHALL mostrar o `#`/`##`/`###` de um título só quando o cursor está naquela linha.
5. The editor SHALL mostrar sempre o `#` de uma tag.
6. The opção "Ocultar markdown" SHALL vir ligada por padrão; WHILE desligada o editor SHALL mostrar todos os símbolos apagados, como antes.
7. The arquivo `.md` SHALL continuar com todos os símbolos.

**Independent Test**: Escrever `ola **negrito** fim`, tirar o cursor: ver "ola negrito fim" com "negrito" em negrito; tocar no meio de "negrito": ver os `**`.

---

### P1: Efeito ao abrir a marcação ⭐ MVP

**User Story**: Como usuário, quero que o texto fique em negrito assim que eu digito `**`, sem esperar fechar.

**Why P1**: Pedido direto.

**Acceptance Criteria**:

1. WHEN a linha tem `**` sem fechamento THEN o editor SHALL desenhar em negrito o texto depois do `**` até o fim da linha.
2. The regra SHALL valer igual para itálico (`_` e `*`), riscado (`~~`), marca-texto (`==`), sublinhado (`<u>`) e código (`` ` ``), cada um com o seu estilo.
3. WHILE a marcação está aberta o editor SHALL mostrar o símbolo de abertura na cor de sintaxe.
4. WHEN o símbolo de fechamento é digitado THEN o editor SHALL limitar o estilo ao texto entre os dois símbolos.
5. The editor SHALL não estender uma marcação aberta para a linha seguinte.

**Independent Test**: Digitar `**negr` e ver "negr" em negrito; continuar `ito** fim` e ver só "negrito" em negrito.

---

### P2: Toque em (i) e ⋮

**User Story**: Como usuário, quero um efeito de toque bonito e igual em qualquer celular nos botões (i) e ⋮.

**Why P2**: Visual; os botões já funcionam.

**Acceptance Criteria**:

1. The botões (i) e ⋮ SHALL ocupar cada um metade da pílula, com área de toque de pelo menos 44 dp.
2. WHEN o usuário toca em (i) ou ⋮ THEN o efeito de toque SHALL ser um círculo inteiro de raio 22 dp centrado no ícone, sem cortes e sem vazar para fora da pílula.

**Independent Test**: Tocar e segurar em (i) e ⋮ no celular e ver um círculo centrado no ícone, dentro da pílula.

---

## Edge Cases

- IF a linha tem `**a** e **b` THEN o primeiro par SHALL ser uma marcação fechada e o segundo `**` uma marcação aberta até o fim da linha.
- WHEN o cursor está entre duas marcações vizinhas (ex.: logo depois de `**a**` e antes de `_b_`) THEN o editor SHALL mostrar os símbolos das duas.
- IF um símbolo está dentro de código (`` `**x**` ``) THEN ele SHALL ser tratado como texto do código, não como marcação.
- The comprimento do texto desenhado SHALL ser igual ao do texto da nota (sem afetar cursor nem seleção).

---

## Requirement Traceability

| Requirement ID | Story | Phase | Status |
| -------------- | ----- | ----- | ------ |
| LIVE-01 | P1: Símbolos só onde se está editando (AC 1–7) | Execute | Implementing |
| LIVE-02 | P1: Efeito ao abrir a marcação (AC 1–5) | Execute | Implementing |
| LIVE-03 | P2: Toque em (i) e ⋮ (AC 1–2) | Execute | Implementing |

**Coverage:** 3 total, 3 mapped to steps (inline plan S1–S4), 0 unmapped

---

## Success Criteria

- [ ] Com a nota fora de foco, nenhum símbolo de marcação fechada aparece.
- [ ] Digitar `**` já mostra o negrito.
- [ ] O toque em (i) e ⋮ fica contido na pílula no celular do usuário.
