# Room Persistence (Step 3 / S2) — Implementation Sequence

**Companions:** `spec.md` · `backlog.md` · `dev-prompt.md`
**Rule:** Finish each step's "Done when" before moving to the next. Do not invent scope.

---

## Step 0 — Preflight (environment and baseline)

1. Confirm the Gradle toolchain is on **JDK 21** (Android Studio bundled JDK).
   Do not use a newer JDK from PATH (e.g., 27) — on toolchain error, stop and report.
2. Re-read `AGENTS.md`, `docs/data-model-decisions.md`, and this package's `spec.md`.
3. Confirm a clean tree and green baseline **before** touching code:
   `./gradlew test lint assembleDebug` + `bash scripts/check-boundaries.sh` (+ `--self-test`).

**Done when:** green baseline recorded (outputs pasted) and no open contract doubt
(doubts become a question to the architect, not a guess in code).

---

## Step 1 — Dependencies and wiring (`S1`)

1. In `gradle/libs.versions.toml`: add `room = "2.7.2"`, `ksp = "2.2.20-2.0.4"`, and
   `androidxTestExtJunit = "1.3.0"`; libraries `room-runtime`, `room-ktx`, `room-compiler`,
   `androidx-test-ext-junit`; plugin `ksp`.
2. In root `build.gradle.kts`: declare the `ksp` plugin with `apply false`.
3. In `app/build.gradle.kts`: apply `ksp`; `testInstrumentationRunner =
   "androidx.test.runner.AndroidJUnitRunner"`; `implementation` dependencies (runtime/ktx),
   `ksp` (compiler), and `androidTestImplementation` (test-ext-junit) — only these (spec §5).
4. Run `./gradlew assembleDebug` (wiring alone must not break the scaffold).

**Done when:** debug build green with KSP applied and no coordinate outside spec §5 in the diff.

---

## Step 2 — Schema and database (`S2`)

1. Create `data/FillUpEntity.kt` per spec §3.1 table (`fill_up` table, auto-generate PK,
   `filledAt`/`odometerKm` indexes, `currencyCode` default via `CurrencyCodes.CAD`).
2. Create `data/AppDatabase.kt`: `@Database(version = 1, exportSchema = false)`, abstract `fillUpDao()`
   and `companion create(context)` with `applicationContext` and name `"tyny-fuel.db"`.
   No `fallbackToDestructiveMigration`/migration builders.
3. Run `./gradlew assembleDebug` (Room generates the implementation via KSP).

**Done when:** debug APK builds with the entity registered and the generated `*Impl`, no schema warnings.

---

## Step 3 — DAO, contract, and implementation (`S3`)

1. Create the `domain/FillUpRepository.kt` interface with the exact signatures from spec §3.2
   (only `domain/` types).
2. Create `data/FillUpDao.kt` with `suspend` functions: insert (`Long`), update (rows),
   delete-by-id, get-by-id, list `ORDER BY filledAt DESC, id DESC`,
   `MAX(odometerKm)` with id exclusion, and `getMostRecent` (`LIMIT 1`, same order).
3. Create `data/FillUpMappers.kt`: `internal` `FillUp.toEntity()` / `FillUpEntity.toDomain()`,
   field by field, translating only `*Millis` ↔ columns from spec §3.1.
4. Create `data/RoomFillUpRepository.kt` implementing the interface via DAO + mappers in both
   directions (no Flow, no DI, no `data/` types in signatures).
5. Run `bash scripts/check-boundaries.sh` (+ `--self-test`) and `./gradlew assembleDebug`.

**Done when:** boundary gate PASS, build green, and no forbidden import in `domain/`.

---

## Step 4 — JVM mapper tests (`S4`)

1. Create `app/src/test/java/.../data/FillUpMappersTest.kt` with: full field-by-field round-trip;
   round-trip with null photo/GPS preserved; entity defaults (CAD, `isFullTank=true`).
2. Run `./gradlew test` (full JVM suite: Steps 2–3).

**Done when:** `./gradlew test` green including the new tests — named after the behavior
they lock, with no Android mock.

---

## Step 5 — Instrumented Room test (`S5`)

1. Create `app/src/androidTest/java/.../data/FillUpRepositoryRoomTest.kt` with
   `Room.inMemoryDatabaseBuilder(...).allowMainThreadQueries()` **only in the test**, covering:
   add→generated id and get round-trip; list ordering; `MAX` with/without exclusion (VAL-02); last by
   date; update/delete affected rows; missing id → `null`/`false`.
2. Compile with `./gradlew assembleDebugAndroidTest`.
3. Run with `./gradlew connectedDebugAndroidTest` on S22 or API 36 emulator.

**Done when:** androidTest compiles **and** the instrumented run is green on device/emulator —
or the impossibility is explicitly recorded in the report (with reason), never omitted.

---

## Step 6 — Final verification and doc-sync (`S6`)

1. Run the full battery: `bash scripts/check-boundaries.sh` (+ `--self-test`),
   `./gradlew test lint assembleDebug assembleDebugAndroidTest`.
2. Apply the spec §7 doc-sync in the same change set (CHANGELOG, README Current State,
   AGENTS debt item 5, coding-standards §1, testing-playbook §2).
3. Check the diff: no dependency outside spec §5; Step 2 `FillUp`/validator/parser
   untouched; no UI/migration file created.

**Done when:** green battery with outputs pasted in the final report + doc-sync applied —
package ready for review/commit per `dev-prompt.md`.
