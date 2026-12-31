# Registrar Abastecimento (Epic 1) — Backlog (MVP)

**Companions:** `spec.md` · `implementation-sequence.md`
**Epic Goal:** Permitir registrar, listar, editar e excluir abastecimentos (KM, valor, litros,
data, foto da NF, GPS) num app Android nativo offline — o mais simples possível.
**MVP Scope:** Stories S1–S9

---

## Story Map

```text
FUNDAÇÃO
S1 Scaffold Gradle/Android (Kotlin + Compose, API 36, minSdk 26)
S2 Modelo Room fill_up + DAO + repositório

DOMÍNIO
S3 FillUpValidator (VAL-01..VAL-12) + parsing de valor/litros, com testes

TELAS
S4 Histórico (lista, resumo do mês, estado vazio)
S5 Formulário criar/editar (campos, preço/L ao vivo, validações na UI)
S6 Foto da NF: CameraX + galeria → MediaStore
S7 GPS sob demanda (FusedLocation)
S8 Detalhe (zoom da foto, geo:, editar/excluir preservando a foto)

FECHAMENTO
S9 Smoke tests no Galaxy S22 / Android 16 + edge-to-edge
```

---

## Stories Breakdown

| ID | Story Title | Priority | Target Modules / Components | Notes |
| :--- | :--- | :--- | :--- | :--- |
| **S1** | Scaffold do projeto (`app` único, Kotlin/Compose Material 3, targetSdk 36, minSdk 26) | Must | `build.gradle.kts`, `settings.gradle.kts`, `AndroidManifest.xml` | Sem permissão `INTERNET`; atualizar matriz de comandos do `AGENTS.md`/README ao nascer |
| **S2** | Room: `FillUpEntity`/`FillUpDao`/`AppDatabase` + `FillUpRepository` | Must | `data/` (entity/DAO), interface no `domain/` | Campos exatamente como `docs/data-model-decisions.md` §1; índices `filledAt`, `odometerKm` |
| **S3** | `FillUpValidator` puro + parsing (`amountMinor`/`currencyCode`, `litersMilli`) | Must | `domain/` | Cobre VAL-01..VAL-12; edição exclui o próprio `id` (VAL-02). Testes nomeados por ID da regra |
| **S4** | `HistoryScreen`: lista, resumo do mês, estado vazio, FAB ＋ | Must | `ui/` | Fonte: `MAX(odometerKm)` alimenta o "sugerido" do formulário |
| **S5** | `FillUpFormScreen` (create/edit): teclado numérico/decimal, IME Next, preço/L ao vivo, diálogo único de confirmação | Must | `ui/` + `domain/` | `Save` com trava anti-duplo-toque; falha de gravação preserva campos/foto/GPS |
| **S6** | Foto: CameraX no form + `PickVisualMedia`; pipeline MediaStore `IS_PENDING` | Must | `data/` adapters, `ui/` | `Pictures/Abastecimento`; máx. 1600 px JPEG q80; descartar apaga pendente |
| **S7** | GPS sob demanda: permissão, fix com timeout, chip de estado, recaptura | Must | `data/` adapter, `ui/` | Salva `null` se indisponível; nunca bloqueia (VAL §4.3 do spec) |
| **S8** | `FillUpDetail`: foto `ACTION_VIEW`, `geo:`, editar, excluir (foto preservada por padrão) | Must | `ui/` | Estado `Missing` se a mídia sumir da galeria |
| **S9** | Smoke no S22/Android 16: permissões negadas, teclado, edge-to-edge, rotação | Must | aparelho real | Checklist na §7 do spec |

---

## Definition of Done (Epic)

- [ ] S1–S9 concluídas e verificadas no Galaxy S22 (Android 16).
- [ ] `./gradlew test` e `./gradlew lint` verdes; nenhum teste válido enfraquecido.
- [ ] Grep de fronteira do `AGENTS.md` (regra 1) retorna 0 matches em `domain/`.
- [ ] Foto/GPS falhando nunca impede salvar; exclusão preserva a foto por padrão.
- [ ] Doc-sync do marco feito: `README.md` (Current State), `CHANGELOG.md` (`[Unreleased]`),
      `AGENTS.md` (dívida técnica), `docs/data-model-decisions.md` se o modelo mudou.
