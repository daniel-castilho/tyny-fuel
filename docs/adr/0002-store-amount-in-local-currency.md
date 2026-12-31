# ADR-0002 — Store amount in the local currency, with no conversion on entry

- **Status:** Accepted
- **Date:** 2026-05-08
- **Deciders:** Daniel (product/owner) + architecture support

## Context

A fill-up happens in the country where the user is (today Canada, `CAD`). The value
typed is the **receipt amount**. Converting to a "base" currency on entry would require an
exchange rate at the exact moment, a network/source dependency, and would introduce rounding error —
and the app is offline with no server (ADR-0001).

## Decision

- Persist the amount as `amountMinor` (**minor units** of the local currency, `Long`) +
  `currencyCode` (**ISO 4217**, `String`). Example: CAD 245.50 → `amountMinor = 24550`,
  `currencyCode = "CAD"`. Initial default `CAD`.
- **No conversion on entry.** The Source of Truth is the value in the currency of the place where the
  fuel was purchased.
- The minor-unit **exponent comes from the currency** (ISO 4217): CAD/USD/BRL = 2, JPY = 0, KWD = 3
  etc. The text↔`Long` conversion uses the stored currency's exponent.
- **Input boundary:** the only use of `BigDecimal` is parsing typed text (accepts `,`/`.`,
  scale by exponent with `HALF_UP`) producing the `Long`. No `Float`/`Double` for money.
- Any **conversion is a future display calculation**, chosen by the user (display currency/rate
  decided later), and **never overwrites** the stored record. Derived fields (price/liter) are
  not stored.

## Rationale

- **Fidelity to the receipt:** the stored value is exactly what was paid, auditable.
- **Offline-compatible:** no exchange-rate dependency on save.
- **Evolution-safe:** storing `currencyCode` + `amountMinor` (with correct exponent) allows, in the
  future, summing by currency or converting for display without migrating the original fact.
- **Numeric precision:** integer minor units + `BigDecimal` only at the edge eliminates
  floating-point rounding.

## Consequences

- **Positive:** exact, offline record; simple multi-currency-ready schema (no rework) for display.
- **Negative / trade-offs:** summing "total spent" across mixed currencies requires conversion at
  read time (deferred decision); UI must format by `currencyCode` exponent.
- **Revisit if:** a future "consolidated total in currency X" report becomes a priority — then define
  rate source and display currency (display calculation, never mutation of the record).

## References

- `docs/data-model-decisions.md` §2
- ADR-0001 (offline, no server)
- `tasks/001-registrar-abastecimento/spec.md` (VAL-03/VAL-08/VAL-11)
