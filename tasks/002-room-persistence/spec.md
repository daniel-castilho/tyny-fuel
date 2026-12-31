# Technical Specification — Persistência Room (Step 3 / S2)

**Status:** Ready for Implementation
**Epic:** 1 — Registrar abastecimento (`tasks/001-registrar-abastecimento/`)
**Companions:** `backlog.md` · `implementation-sequence.md` · `dev-prompt.md`
**Pré-requisitos concluídos:** Step 1 (scaffold, commit `49f7848`) · Step 2 (domínio, commit `c21c9e2`, CI verde)

**Fontes da verdade (ler antes de implementar):** `AGENTS.md` ·
`docs/data-model-decisions.md` (§1–§8) · `docs/adr/0002` (moeda local) ·
`docs/adr/0003` (foto por `_id`) · `tasks/001-registrar-abastecimento/spec.md`

---

## 1. Purpose & Scope

### In Scope (este pacote)

- Tabela Room `fill_up` (schema v1) exatamente conforme `docs/data-model-decisions.md` §1.
- Porta de persistência no domínio: `FillUpRepository` (interface em `domain/`).
- Implementação Room em `data/`: `FillUpEntity`, `FillUpDao`, `AppDatabase`,
  `RoomFillUpRepository` e o mapeamento entity↔domínio.
- Testes: round-trip dos mappers em JVM e teste instrumentado com banco Room em memória.

### Out of Scope (não implementar agora)

UI/telas, foto (CameraX/MediaStore), GPS, migrações de schema, backup, `Flow`/observables no
repositório, frameworks de DI, múltiplas entidades/veículos, qualquer dependência fora da lista
aprovada na §5, e qualquer alteração de comportamento já travado nos Steps 1–2.

---

## 2. Decisões herdadas (não reabrir)

| Decisão | Fonte |
| :--- | :--- |
| Entidade única `fill_up`; derivados **não** se armazenam; sem `UNIQUE(filledAt, odometerKm)` | data-model §1 |
| Dinheiro: `amountMinor` + `currencyCode` ISO 4217 **sem conversão na entrada** (default CAD; JPY=0, KWD=3…) | data-model §2 · ADR-0002 |
| Litros em `litersMilli`; KM `Int`; instantes UTC millis | data-model §3–§4 |
| Monotonicidade do KM é validação de domínio, **não** constraint de banco | data-model §4 |
| Foto por `photoMediaId` (`_id` MediaStore); GPS anulável | data-model §5–§6 · ADR-0003 |
| `domain/` é Kotlin puro; a Room entity **não vaza** para `domain/`/`ui/` | `AGENTS.md` regra 1–2 |

---

## 3. Solução técnica

### 3.1 Schema (`data/FillUpEntity.kt`)

Uma `@Entity(tableName = "fill_up")`, índices em `filledAt` e `odometerKm`:

| Coluna (entity) | Tipo Room/Kotlin | Default | Espelha (`FillUp` domínio) |
| :--- | :--- | :--- | :--- |
| `id` | `Long` PK auto-generate | `0` | `id` |
| `odometerKm` | `Int` | — | `odometerKm` |
| `amountMinor` | `Long` | — | `amountMinor` |
| `currencyCode` | `String` | `"CAD"` | `currencyCode` |
| `litersMilli` | `Long` | — | `litersMilli` |
| `filledAt` | `Long` | — | `filledAtMillis` |
| `isFullTank` | `Boolean` | `true` | `isFullTank` |
| `photoMediaId` | `Long?` | `null` | `photoMediaId` |
| `photoDisplayName` | `String?` | `null` | `photoDisplayName` |
| `latitude` / `longitude` | `Double?` | `null` | `latitude` / `longitude` |
| `locationAccuracyM` | `Float?` | `null` | `locationAccuracyM` |
| `locationCapturedAt` | `Long?` | `null` | `locationCapturedAtMillis` |
| `createdAt` / `updatedAt` | `Long` | `0` | `createdAtMillis` / `updatedAtMillis` |

### 3.2 Contrato do repositório (`domain/FillUpRepository.kt`)

Interface pura de domínio (somente tipos do `domain/`; nenhum import `androidx.*`/`android.*`):

```kotlin
interface FillUpRepository {
    suspend fun add(fillUp: FillUp): Long          // ignora o id de entrada; retorna o gerado
    suspend fun update(fillUp: FillUp): Boolean    // true se atualizou uma linha
    suspend fun deleteById(id: Long): Boolean      // true se apagou uma linha
    suspend fun getById(id: Long): FillUp?         // null se ausente
    suspend fun listAll(): List<FillUp>            // mais recentes primeiro (filledAt DESC, id DESC)
    suspend fun maxOdometerKmExcluding(id: Long?): Int?  // null = sem exclusão (criação)
    suspend fun lastFillUp(): FillUp?              // maior filledAt (desempate: maior id)
}
```

Contratos comportamentais:

- `add` sempre insere (id auto-gerado); nunca faz upsert silencioso.
- `update`/`deleteById` refletem linhas afetadas (`> 0`) — `false` para id inexistente, sem exceção.
- `maxOdometerKmExcluding(null)` = `MAX(odometerKm)` geral; com id = máximo excluindo esse registro
  (suporte ao VAL-02 na edição). Tabela vazia/sem linhas resultantes → `null`.
- "Último" = mais recente por `filledAt` (desempate `id DESC`), **não** maior KM — quem precisa do
  maior KM usa `maxOdometerKmExcluding`.

### 3.3 DAO e mapeamento (`data/`)

- `FillUpDao`: funções `suspend` com `@Insert` (retorna `Long`), `@Update` (retorna linhas),
  `@Query` para delete-by-id, get-by-id, listagem ordenada, `MAX(odometerKm)` com exclusão e
  `getMostRecent` (`ORDER BY filledAt DESC, id DESC LIMIT 1`).
- Mappers explícitos campo a campo (`FillUp.toEntity()` / `FillUpEntity.toDomain()`, visibilidade
  `internal`), traduzindo apenas os nomes `*Millis` ↔ colunas (§3.1). Nada de reflection/cópia parcial.
- `RoomFillUpRepository(dao)` mapeia na entrada e na saída; nenhum tipo de `data/` aparece nas
  assinaturas públicas do repositório.

### 3.4 Banco (`data/AppDatabase.kt`)

- `@Database(entities = [FillUpEntity::class], version = 1, exportSchema = false)`.
- Factory `AppDatabase.create(context)` usando `context.applicationContext`, nome de arquivo
  `"tyny-fuel.db"`. Sem builders de migração/destructive fallback neste step (schema nasce v1 e é
  pré-release; política de migração está adiada no `AGENTS.md`).

---

## 4. Arquitetura resultante

```
com.danielcastilho.tinyfuel/
├── domain/  FillUp.kt · MoneyParser.kt · FillUpValidator.kt · FillUpRepository.kt (novo)
└── data/    FillUpEntity.kt · FillUpDao.kt · AppDatabase.kt ·
             RoomFillUpRepository.kt · FillUpMappers.kt        (todos novos)
```

Injeção manual: quem monta o grafo (App/futuro `MainActivity`) chama `AppDatabase.create(ctx)`,
obtém `fillUpDao()` e constrói `RoomFillUpRepository(dao)`. Sem framework de DI.

---

## 5. Dependências aprovadas (únicas permitidas neste pacote)

Versões **somente** em `gradle/libs.versions.toml`:

| Coordenada | Versão | Uso |
| :--- | :--- | :--- |
| `androidx.room:room-runtime` | 2.7.2 | runtime |
| `androidx.room:room-ktx` | 2.7.2 | suporte a `suspend` |
| `androidx.room:room-compiler` | 2.7.2 | via **KSP** (não kapt) |
| `com.google.devtools.ksp` (plugin) | 2.2.20-2.0.4 | casa com Kotlin 2.2.20 |
| `androidx.test.ext:junit` | 1.3.0 | somente `androidTest` |

Pré-requisito de ambiente: **JDK 21** para o Gradle (SDK/JDK do Android Studio).
**Não** usar JDK instalado mais novo no PATH (ex.: 27) — o Gradle 8.13 travado não o suporta;
em caso de erro de toolchain, parar e reportar, não trocar versões por conta própria.

---

## 6. Testes e critérios de aceitação

| # | Critério | Verificação |
| :--- | :--- | :--- |
| A1 | Schema v1 com colunas/índices da §3.1 | Inspeção da entity + build verde |
| A2 | `add` retorna id gerado; `getById` faz round-trip completo (incl. nulos) | Teste instrumentado (banco em memória) |
| A3 | `listAll` retorna mais recentes primeiro | Teste instrumentado |
| A4 | `maxOdometerKmExcluding(null)` e com exclusão do próprio registro (VAL-02) | Teste instrumentado |
| A5 | `lastFillUp` = maior `filledAt` (desempate id) | Teste instrumentado |
| A6 | `update`/`deleteById` retornam afetados; id inexistente → `false`/`null`, sem exceção | Teste instrumentado |
| A7 | Mappers preservam **todos** os campos (com e sem foto/GPS) | Teste JVM `FillUpMappersTest` em `./gradlew test` |
| A8 | `domain/` continua puro | `bash scripts/check-boundaries.sh` + `--self-test` PASS |
| A9 | Nenhuma dependência fora da §5; nenhuma UI/migração/Flow | Diff revisado contra esta spec |

Comandos de referência: `./gradlew test lint assembleDebug assembleDebugAndroidTest` e, para o
teste instrumentado, `./gradlew connectedDebugAndroidTest` (S22 ou emulador API 36).
O CI atual não roda testes conectados — o run instrumentado é evidência do dev/ambiente local;
se indisponível, registrar a pendência explicitamente em vez de fingir verde.

---

## 7. Entregas de documentação (doc-sync do dev)

No mesmo conjunto/commit do código: `CHANGELOG.md` (`[Unreleased]` ← Step 3) · `README.md`
(Current State) · `AGENTS.md` (item 5 da dívida: Steps 1–3) · `docs/coding-standards.md` §1
(Room deixa de ser "por adicionar") · `docs/testing-playbook.md` §2 (linha Repository/Room).
Números citados no relatório final (testes, SHAs) somente de saídas de comando coladas.

## 8. Riscos e notas ao implementador

- **KSP × Kotlin:** se o plugin KSP 2.2.20-2.0.4 não resolver com o Kotlin travado, **parar e
  reportar** — não migrar para kapt nem mexer em versões sem aprovação.
- `allowMainThreadQueries()` é **só** no builder do teste em memória; nunca em `AppDatabase.create`.
- Não alterar `FillUp`/validador/parser do Step 2 neste pacote (diffs neles = regressão de escopo).
- Rollback trivial: reverter o commit deste step (schema v1 pré-release, sem dados de usuário).