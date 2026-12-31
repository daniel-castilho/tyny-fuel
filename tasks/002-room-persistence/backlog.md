# Room Persistence (Step 3 / S2) — Backlog

**Companions:** `spec.md` · `implementation-sequence.md` · `dev-prompt.md`
**Epic Goal:** Persist fill-ups in Room (`fill_up` v1) behind the `FillUpRepository` domain port,
with entity↔domain mapping and tests at both levels (JVM + instrumented).
**Scope:** Stories S1–S6 · Prerequisites: Steps 1–2 completed (green CI on `main`)

---

## Story Map

```text
FOUNDATION
S1 Room/KSP dependencies in catalog + plugins (locked versions from spec §5)

SCHEMA AND ACCESS
S2 FillUpEntity (fill_up v1, indexes) + AppDatabase (factory)
S3 FillUpDao (suspend) + RoomFillUpRepository + explicit mappers

TESTS
S4 JVM mapper tests (full round-trip, nulls, defaults)
S5 Instrumented in-memory Room test (CRUD, ordering, MAX with exclusion, last)

CLOSURE
S6 Full verification (test/lint/builds) + milestone doc-sync
```

---

## Stories Breakdown

| ID | Story Title | Priority | Target Modules / Components | Notes |
| :--- | :--- | :--- | :--- | :--- |
| **S1** | Add Room 2.7.2 (runtime/ktx/compiler via KSP 2.2.20-2.0.4) and `androidx.test.ext:junit` 1.3.0 to `libs.versions.toml`; `ksp` plugins (root `apply false` + app); `testInstrumentationRunner` | Must | `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts` | Only coordinates from spec §5. Scaffold build stays green after wiring |
| **S2** | `FillUpEntity` per spec §3.1 + `AppDatabase` v1 with `create(context)` (`tyny-fuel.db`, `exportSchema=false`) | Must | `data/FillUpEntity.kt`, `data/AppDatabase.kt` | Indexes `filledAt`, `odometerKm`; default `currencyCode = CAD` via `CurrencyCodes` |
| **S3** | `FillUpDao` (suspend) + `FillUpRepository` interface in `domain` + `RoomFillUpRepository` + `internal` field-by-field mappers | Must | `domain/FillUpRepository.kt`, `data/FillUpDao.kt`, `data/RoomFillUpRepository.kt`, `data/FillUpMappers.kt` | Behavioral contracts from spec §3.2; entity does not leak; no Flow/DI/migrations |
| **S4** | JVM mapper tests: full round-trip, round-trip with null photo/GPS, entity defaults (CAD/fullTank) | Must | `app/src/test/.../data/FillUpMappersTest.kt` | Runs in `./gradlew test` (CI). No Android/mocks |
| **S5** | Instrumented test with `Room.inMemoryDatabaseBuilder`: add/get, list ordering, `MAX` with/without exclusion, last by date, update/delete affected rows, missing id → null | Must | `app/src/androidTest/.../data/FillUpRepositoryRoomTest.kt` | `allowMainThreadQueries` **only** in test; evidence via `connectedDebugAndroidTest` (S22/emulator) |
| **S6** | Final verification + doc-sync (CHANGELOG, README, AGENTS, coding-standards §1, testing-playbook §2) | Must | repo docs | Command outputs pasted in the final report; no numbers from memory |

---

## Definition of Done (Package)

- [ ] S1–S6 completed; `test`/`lint`/`assembleDebug`/`assembleDebugAndroidTest` green on JDK 21.
- [ ] Instrumented test green on S22/API 36 emulator — or the gap explicitly recorded with the reason (never reported as green without evidence).
- [ ] `bash scripts/check-boundaries.sh` and `--self-test` PASS (repository has no forbidden imports in `domain/`).
- [ ] No dependency outside spec §5; Step 2 `FillUp`/validator/parser untouched.
- [ ] Spec §7 doc-sync applied in the same change set.
