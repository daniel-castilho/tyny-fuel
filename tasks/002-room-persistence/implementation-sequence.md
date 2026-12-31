# Persistência Room (Step 3 / S2) — Implementation Sequence

**Companions:** `spec.md` · `backlog.md` · `dev-prompt.md`
**Rule:** Finish each step's "Done when" before moving to the next. Do not invent scope.

---

## Step 0 — Preflight (ambiente e baseline)

1. Confirmar a toolchain do Gradle em **JDK 21** (JDK embutido do Android Studio).
   Não usar JDK mais novo do PATH (ex.: 27) — em erro de toolchain, parar e reportar.
2. Relêr `AGENTS.md`, `docs/data-model-decisions.md` e o `spec.md` deste pacote.
3. Confirmar árvore limpa e baseline verde **antes** de mexer no código:
   `./gradlew test lint assembleDebug` + `bash scripts/check-boundaries.sh` (+ `--self-test`).

**Done when:** baseline verde registrado (saídas coladas) e nenhuma dúvida de contrato em aberto
(dúvidas viram pergunta ao arquiteto, não chute no código).

---

## Step 1 — Dependências e wiring (`S1`)

1. Em `gradle/libs.versions.toml`: adicionar `room = "2.7.2"`, `ksp = "2.2.20-2.0.4"` e
   `androidxTestExtJunit = "1.3.0"`; bibliotecas `room-runtime`, `room-ktx`, `room-compiler`,
   `androidx-test-ext-junit`; plugin `ksp`.
2. Em `build.gradle.kts` (raiz): declarar o plugin `ksp` com `apply false`.
3. Em `app/build.gradle.kts`: aplicar `ksp`; `testInstrumentationRunner =
   "androidx.test.runner.AndroidJUnitRunner"`; dependências `implementation` (runtime/ktx),
   `ksp` (compiler) e `androidTestImplementation` (test-ext-junit) — somente estas (spec §5).
4. Rodar `./gradlew assembleDebug` (o wiring sozinho não pode quebrar o scaffold).

**Done when:** build de debug verde com o KSP aplicado e nenhuma coordenada fora da spec §5 no diff.

---

## Step 2 — Schema e banco (`S2`)

1. Criar `data/FillUpEntity.kt` conforme a tabela da spec §3.1 (tabela `fill_up`, PK
   auto-generate, índices `filledAt`/`odometerKm`, default `currencyCode` via `CurrencyCodes.CAD`).
2. Criar `data/AppDatabase.kt`: `@Database(version = 1, exportSchema = false)`, `fillUpDao()`
   abstrato e `companion create(context)` com `applicationContext` e nome `"tyny-fuel.db"`.
   Sem `fallbackToDestructiveMigration`/builders de migração.
3. Rodar `./gradlew assembleDebug` (Room gera a implementação via KSP).

**Done when:** APK de debug monta com a entity registrada e o `*Impl` gerado, sem warnings de schema.

---

## Step 3 — DAO, contrato e implementação (`S3`)

1. Criar a interface `domain/FillUpRepository.kt` com as assinaturas exatas da spec §3.2
   (somente tipos de `domain/`).
2. Criar `data/FillUpDao.kt` com funções `suspend`: insert (`Long`), update (linhas),
   delete-by-id, get-by-id, lista `ORDER BY filledAt DESC, id DESC`,
   `MAX(odometerKm)` com exclusão por id e `getMostRecent` (`LIMIT 1`, mesma ordem).
3. Criar `data/FillUpMappers.kt`: `FillUp.toEntity()` / `FillUpEntity.toDomain()` `internal`,
   campo a campo, traduzindo apenas `*Millis` ↔ colunas da spec §3.1.
4. Criar `data/RoomFillUpRepository.kt` implementando a interface via DAO + mappers nos dois
   sentidos (sem Flow, sem DI, sem tipos de `data/` nas assinaturas).
5. Rodar `bash scripts/check-boundaries.sh` (+ `--self-test`) e `./gradlew assembleDebug`.

**Done when:** gate de fronteira PASS, build verde e nenhum import proibido em `domain/`.

---

## Step 4 — Testes JVM dos mappers (`S4`)

1. Criar `app/src/test/java/.../data/FillUpMappersTest.kt` com: round-trip completo campo a
   campo; round-trip com foto/GPS nulos preservados; defaults da entity (CAD, `isFullTank=true`).
2. Rodar `./gradlew test` (suíte JVM inteira: Steps 2–3).

**Done when:** `./gradlew test` verde incluindo os novos testes — nomeados pelo comportamento
que travam, sem qualquer mock de Android.

---

## Step 5 — Teste instrumentado do Room (`S5`)

1. Criar `app/src/androidTest/java/.../data/FillUpRepositoryRoomTest.kt` com
   `Room.inMemoryDatabaseBuilder(...).allowMainThreadQueries()` **somente no teste**, cobrindo:
   add→id gerado e get round-trip; ordem da lista; `MAX` com/sem exclusão (VAL-02); último por
   data; update/delete por linhas afetadas; id ausente → `null`/`false`.
2. Compilar com `./gradlew assembleDebugAndroidTest`.
3. Executar com `./gradlew connectedDebugAndroidTest` em S22 ou emulador API 36.

**Done when:** androidTest compila **e** o run instrumentado fica verde no aparelho/emulador —
ou a impossibilidade está registrada explicitamente no relatório (com o motivo), nunca omitida.

---

## Step 6 — Verificação final e doc-sync (`S6`)

1. Rodar a bateria completa: `bash scripts/check-boundaries.sh` (+ `--self-test`),
   `./gradlew test lint assembleDebug assembleDebugAndroidTest`.
2. Aplicar o doc-sync da spec §7 no mesmo conjunto (CHANGELOG, README Current State,
   AGENTS dívida item 5, coding-standards §1, testing-playbook §2).
3. Conferir o diff: nenhuma dependência além da spec §5; `FillUp`/validador/parser do Step 2
   intocados; nenhum arquivo de UI/migração criado.

**Done when:** bateria verde com saídas coladas no relatório final + doc-sync aplicada —
pacote pronto para review/commit conforme o `dev-prompt.md`.