# Testing Playbook

Como desenhar, rodar, diagnosticar e manter os testes do Tiny Fuel. Nasceu no Step 2 (domínio)
e cresce junto com os Steps seguintes (Room → UI → smoke), sem reescrever o que já vale.

## 1. Testing principles

1. Testar **regras observáveis e contratos**, não detalhes internos de implementação.
2. Loop de feedback o mais rápido possível, na camada mais baixa adequada (`./gradlew test`,
   sem aparelho nem emulador para o domínio).
3. Invariantes de domínio (`FillUpValidator`, parsing) testados em **Kotlin puro, sem mocks de Android**.
4. Cada caminho de rejeição (bloqueio VAL-01..05, confirmação VAL-06..12, parse inválido) vale
   tanto quanto o caminho feliz — e tem teste próprio.
5. Testes **determinísticos, isolados e repetíveis** (relógio injetado via contexto, nada de
   "agora" real nas asserções de validação).
6. Nunca apagar ou enfraquecer um teste válido só para o build passar.

## 2. Test taxonomy

| Level | Location | Runtime | Purpose | Status |
| :--- | :--- | :--- | :--- | :--- |
| **Domain unit** | `app/src/test/.../domain/` | JVM (`./gradlew test`) | `FillUpValidator` VAL-01..VAL-12, `MoneyParser` (expoente ISO 4217, `,`/`.`), derivados do `FillUp` (preço/litro). Zero mocks, zero Android. | ✅ Step 2 (este playbook) |
| **Repository/Room** | `data/` (testes instrumentados/em memória) | Emulador/aparelho | CRUD do `fill_up`, `MAX(odometerKm)` com/sem exclusão de `id`, mapeamento entity↔domínio. | ⏳ Step 3 |
| **UI Compose** | `ui/` | JVM/Robolectric ou instrumentado | Campos pintam erro do 1º bloqueante, diálogo único de confirmações, estados `PhotoState`/`LocationState`, Salvar nunca trava por foto/GPS. | ⏳ Steps 5–8 |
| **Manual smoke** | Galaxy S22 / Android 16 | Aparelho real | Câmera, galeria (`Pictures/Abastecimento`), permissões concedida/negada, teclado+edge-to-edge, rotação. | ⏳ Step 9 |

## 3. Commands & execution

```bash
bash scripts/check-boundaries.sh            # fronteira domain/ (e --self-test)
./gradlew test                              # loop rápido: JVM, sem aparelho (rápido)
./gradlew lint                              # antes de concluir qualquer tarefa
./gradlew assembleDebug                     # APK de debug
./gradlew installDebug                      # smoke no S22 conectado
```

No CI (`.github/workflows/ci.yml`): boundary gate (+ self-test) → `test lint assembleDebug`,
a cada push/PR — o espelho fiel dos comandos acima.

## 4. Mandatory patterns

- **Nome de teste cita a regra:** métodos de validação começam com o ID (`VAL-01 …`, `VAL-02 …`),
  no formato backtick do Kotlin, para a rastreabilidade regra→teste ser visível sem ferramenta.
- **Fronteiras explícitas:** limiares exatos são testados dos dois lados (ex.: VAL-05 exatamente
  no skew passa, +1 ms bloqueia; VAL-08 exatamente 5.000,00 não confirma; VAL-10/11 nos limites).
- **Edição é caso próprio:** VAL-02 com o `MAX` excluindo o próprio `id` tem teste dedicado.
- **Duas passagens:** erros bloqueantes suprimem avisos (o diálogo de confirmação só aparece
  com o formulário válido) — comportamento travado por teste.
- **Parse é fronteira:** `MoneyParser` aceita `,`/`.` e separador de milhar, aplica o expoente
  ISO 4217 da moeda com `HALF_UP`; entrada vazia/alfanumérica/com sinal → `null` (a validação bloqueia).

## 5. Traceability matrix (VAL → testes)

| Regra | Tipo | Test class |
| :--- | :--- | :--- |
| VAL-01 KM vazio/≤0 | Bloquear | `FillUpValidatorTest` |
| VAL-02 KM < maior registrado (edição exclui o `id`) | Bloquear | `FillUpValidatorTest` |
| VAL-03 Valor vazio/≤0 | Bloquear | `FillUpValidatorTest` |
| VAL-04 Litros vazios/≤0 | Bloquear | `FillUpValidatorTest` |
| VAL-05 Data > agora + 5 min (limite exato passa) | Bloquear | `FillUpValidatorTest` |
| VAL-06 KM igual ao último | Confirmar | `FillUpValidatorTest` |
| VAL-07 Salto > 1.500 km | Confirmar | `FillUpValidatorTest` |
| VAL-08 Valor > 5.000 unid. da moeda (limite exato passa) | Confirmar | `FillUpValidatorTest` |
| VAL-09 Litros > 250 L | Confirmar | `FillUpValidatorTest` |
| VAL-10 Litros < 5 L (limite exato passa) | Confirmar | `FillUpValidatorTest` |
| VAL-11 Preço/litro fora de 0,50–5,00 (fronteiras passam) | Confirmar | `FillUpValidatorTest` |
| VAL-12 KM maior com data anterior ao último | Confirmar | `FillUpValidatorTest` |
| Parse valor/litros (expoentes, separadores, inválidos) | — | `MoneyParserTest` |
| Derivados (preço/litro, litros=0) | — | `FillUpTest` |

## 6. Regression checklist (por área — usar a cada marco)

| Área | Must verify |
| :--- | :--- |
| KM | VAL-01/02/06/07/12; edição não bloqueia contra si mesma; "sugerido" = último KM (Step 5) |
| Valor | VAL-03/08/11; parse `,`/`.`; gravado em unidades mínimas da moeda **sem conversão** (CAD hoje) |
| Litros | VAL-04/09/10; `litersMilli` (34,527 → 34527) |
| Data | VAL-05 (skew de 5 min), VAL-12; persistido em UTC millis |
| Foto | Câmera/galeria → MediaStore `Pictures/Abastecimento`; cancelar não deixa órfã; excluir registro preserva a foto (Steps 6/8) |
| GPS | Concedido grava lat/lng; negado/indisponível salva com `null`; nunca bloqueia (Step 7) |
| Plataforma | Smoke no S22/Android 16: teclado, IME, edge-to-edge, rotação, reabrir o app com dados |

## 7. Definition of Done for Testing

- [ ] Regra/comportamento novo tem teste no nível certo (domínio puro sempre que for regra).
- [ ] Pelo menos um caminho feliz **e** um de rejeição/confirmacao cobertos.
- [ ] `bash scripts/check-boundaries.sh` e `--self-test` PASS.
- [ ] `./gradlew test` e `./gradlew lint` verdes; nenhum teste válido enfraquecido.
- [ ] Se mexeu em UI/permissões/câmera/GPS: smoke descrito no S22 (ou N/A justificado).

## 8. Document maintenance

Ao adicionar nível de teste novo (Room, UI, smoke), atualizar a taxonomia (§2), a matriz (§5)
e este playbook **no mesmo conjunto** da mudança — doc-sync é parte do "Done" (rule no `AGENTS.md`).
