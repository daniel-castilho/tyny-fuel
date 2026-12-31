# Persistência Room (Step 3 / S2) — Backlog

**Companions:** `spec.md` · `implementation-sequence.md` · `dev-prompt.md`
**Epic Goal:** Persistir abastecimentos em Room (`fill_up` v1) atrás da porta `FillUpRepository`
do domínio, com mapeamento entity↔domínio e testes nos dois níveis (JVM + instrumentado).
**Escopo:** Stories S1–S6 · Pré-requisitos: Steps 1–2 concluídos (CI verde em `main`)

---

## Story Map

```text
FUNDAÇÃO
S1 Dependências Room/KSP no catálogo + plugins (versões travadas da spec §5)

ESQUEMA E ACESSO
S2 FillUpEntity (fill_up v1, índices) + AppDatabase (factory)
S3 FillUpDao (suspend) + RoomFillUpRepository + mappers explícitos

TESTES
S4 Testes JVM dos mappers (round-trip completo, nulos, defaults)
S5 Teste instrumentado Room em memória (CRUD, ordem, MAX com exclusão, último)

FECHAMENTO
S6 Verificação completa (test/lint/builds) + doc-sync do marco
```

---

## Stories Breakdown

| ID | Story Title | Priority | Target Modules / Components | Notes |
| :--- | :--- | :--- | :--- | :--- |
| **S1** | Adicionar Room 2.7.2 (runtime/ktx/compiler via KSP 2.2.20-2.0.4) e `androidx.test.ext:junit` 1.3.0 ao `libs.versions.toml`; plugins `ksp` (root `apply false` + app); `testInstrumentationRunner` | Must | `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts` | Somente as coordenadas da spec §5. Build do scaffold continua verde após o wiring |
| **S2** | `FillUpEntity` conforme spec §3.1 + `AppDatabase` v1 com `create(context)` (`tyny-fuel.db`, `exportSchema=false`) | Must | `data/FillUpEntity.kt`, `data/AppDatabase.kt` | Índices `filledAt`, `odometerKm`; default `currencyCode = CAD` via `CurrencyCodes` |
| **S3** | `FillUpDao` (suspend) + interface `FillUpRepository` no `domain` + `RoomFillUpRepository` + mappers `internal` campo a campo | Must | `domain/FillUpRepository.kt`, `data/FillUpDao.kt`, `data/RoomFillUpRepository.kt`, `data/FillUpMappers.kt` | Contratos comportamentais da spec §3.2; entity não vaza; sem Flow/DI/migrações |
| **S4** | Testes JVM de mapper: round-trip total, round-trip com foto/GPS nulos, defaults da entity (CAD/fullTank) | Must | `app/src/test/.../data/FillUpMappersTest.kt` | Roda em `./gradlew test` (CI). Sem Android/mocks |
| **S5** | Teste instrumentado com `Room.inMemoryDatabaseBuilder`: add/get, ordem da lista, `MAX` com/sem exclusão, último por data, update/delete afetados, id ausente → null | Must | `app/src/androidTest/.../data/FillUpRepositoryRoomTest.kt` | `allowMainThreadQueries` **só** no teste; evidência via `connectedDebugAndroidTest` (S22/emulador) |
| **S6** | Verificação final + doc-sync (CHANGELOG, README, AGENTS, coding-standards §1, testing-playbook §2) | Must | docs do repo | Saídas de comando coladas no relatório; nada de números de memória |

---

## Definition of Done (Pacote)

- [ ] S1–S6 concluídas; `test`/`lint`/`assembleDebug`/`assembleDebugAndroidTest` verdes no JDK 21.
- [ ] Teste instrumentado verde em S22/emulador API 36 — ou pendência explicitamente registrada com o motivo (nunca reportado como verde sem evidência).
- [ ] `bash scripts/check-boundaries.sh` e `--self-test` PASS (repositório sem imports proibidos no `domain/`).
- [ ] Nenhuma dependência fora da spec §5; `FillUp`/validador/parser do Step 2 intocados.
- [ ] Doc-sync do §7 da spec aplicada no mesmo conjunto.