# ADR 0002: Store the amount in the local currency, without converting on entry

- **Status:** accepted
- **Date:** 2026-12-30
- **Epic:** 1 (Registrar abastecimento)

## Context

O usuário está no Canadá e os valores de entrada são **CAD**. Mas abastecimentos futuros podem
acontecer em outros países/moedas (viagens). A regra definida: "vai ter que armazenar na moeda do
local, depois eu escolho em qual moeda eu converto o valor."

Converter na entrada destruiria informação de forma irreversível (taxa do dia, arredondamento) e
misturaria moedas diferentes num único número. Decisão sobre **exibição**/conversão fica para depois.

## Decision

Persistir cada valor como **`amountMinor: Long` + `currencyCode: String` (ISO 4217)**, na moeda em
que o abastecimento aconteceu — **sem conversão no momento da entrada**. Default hoje: `"CAD"`.

- O expoente (quantidade de casas) vem da moeda pelo ISO 4217 (CAD/USD/BRL = 2, JPY = 0, KWD = 3),
  nunca de um "×100 centavos" fixo.
- O parse da digitação (`BigDecimal`, aceitando `,` ou `.`) existe só na fronteira de entrada, para
  produzir o `Long` em unidades mínimas.
- Qualquer conversão futura é **cálculo de exibição** (moeda escolhida pelo usuário + taxa), nunca
  alteração do registro gravado.

## Rejected

- **Converter tudo para CAD na entrada:** perda irreversível de precisão/dado; impede responder
  "quanto gastei nos EUA?" no futuro.
- **Guardar o texto formatado (`"245,50"`):** parse frágil dependente de locale; impossibilita somas.
- **`amount: Double`/`Float`:** erro de representação binária em dinheiro somado ao longo de anos.

## Consequences

**Positive**

- Registro fiel e auditável: o valor gravado é exatamente o da nota, na moeda da nota.
- Multimoeda futuro **sem migração de schema**: basta exibir/convertendo na leitura.
- Sinergia com o GPS já gravado (`latitude`/`longitude`): a moeda do local poderá ser inferida em
  viagens, pré-preenchendo a `currencyCode`.

**Negative / trade-offs**

- Totais entre moedas diferentes não são somáveis diretamente: qualquer resumo agregado precisará
  de uma taxa (hoje: enquanto tudo for CAD, some-se só dentro da mesma `currencyCode`).
- A UI de entrada precisa saber a moeda corrente (default CAD) e o seu expoente.
