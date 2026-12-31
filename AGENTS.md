# AGENTS.md — Guidelines for AI & Human Contributors

**Tiny Fuel** — app **Android nativo** (Kotlin + Jetpack Compose) para registrar abastecimentos do
veículo: km atual, valor, litros, data/hora, **foto da nota fiscal** e **localização (GPS) do posto**.
É **local-first/offline**: sem conta, sem servidor e sem permissão de `INTERNET`. Os dados ficam só
no aparelho (banco local + foto na galeria).

- **Repositório:** `daniel-castilho/tyny-fuel`
- **Plataforma alvo:** Android 16 (API 36) no Galaxy S22; `minSdk 26` previsto (confirmar no scaffold).
- **Estado atual:** boilerplate criado (Step 1/S1) — scaffold Gradle/Android com tela inicial;
  domínio, dados e telas do MVP ainda não implementados (task 001). Ver `README.md` →
  "Current State".

Sources of truth: `README.md`, `docs/data-model-decisions.md`,
`tasks/001-registrar-abastecimento/spec.md`, `build.gradle.kts`,
`settings.gradle.kts` e `AndroidManifest.xml`. Re-read the relevant parts before starting any task.

> **Scope of this file:** this documents the **target** architecture and standards we are building
> toward, not only the current on-disk code. Where the code does **not** yet conform, the gap is
> tracked in [Known Technical Debt](#-known-technical-debt) and must not be silently ignored.

---

## 🚫 Critical Rules (Never Violate)

1. **Domain Purity (Kotlin puro):** o pacote `domain/` (modelo `FillUp`, `FillUpValidator`,
   conversão de valores/litros) é **Kotlin puro** — nunca importa `android.*`,
   `androidx.compose.*`, `androidx.room.*`, `androidx.camera.*` nem
   `com.google.android.gms.*` (FusedLocation). Só depende da linguagem/stdlib e dos próprios tipos.

   _Verification commands before declaring a task done (o `--self-test` prova que o gate
   realmente pega violações — rode os dois):_

   ```bash
   bash scripts/check-boundaries.sh            # must PASS (0 violations in domain/)
   bash scripts/check-boundaries.sh --self-test  # must PASS: proves the gate catches violations
   ```

   _Must return 0 matches._

2. **Thin UI:** telas Compose só renderizam estado e disparam eventos. Regra de negócio e validação
   vivem no `domain` (e orquestração no ViewModel). A Room entity (`@Entity`) **não vaza** de
   `data/` para `ui/` nem para `domain/` — mapear para o modelo de domínio na fronteira.

3. **No Unapproved Dependencies:** não adicionar nem remover dependência (`build.gradle.kts`) sem
   aprovação explícita do humano. Já aprovadas no desenho: Jetpack Compose (Material 3), Room
   (SQLite), CameraX, Play Services Location (FusedLocation) e Kotlin coroutines. Validação de
   fronteira: qualquer dependência nova de rede/servidor está **fora** do desenho atual.

4. **Privacy & Logs:** nunca logar latitude/longitude precisas, URI ou nome da foto, nem valores
   monetários em log de release. **Foto ou GPS falhando nunca bloqueia o salvar** — o registro é
   salvo com `photoMediaId = null` / `latitude = null` (ver `docs/data-model-decisions.md`).

5. **Invariants Live in the Domain:** moeda guardada como `amountMinor` + `currencyCode` (ISO 4217)
   **na moeda do local, sem conversão na entrada**; expoente vem da moeda (não "centavos" fixo);
   litros em `litersMilli` (mL); KM monotônico é **validação** (com exclusão do próprio `id` na
   edição), não constraint de banco; campos derivados (preço/litro etc.) **não** se armazenam.

6. **Doc Sync is Part of Done:** após qualquer marco (feature nova, mudança de comportamento,
   resolução de dívida) o mesmo conjunto — ou o commit seguinte imediato — MUST atualizar:
   1. `README.md` → "Current State" / "Roadmap"
   2. `CHANGELOG.md` → entrada em `[Unreleased]` (Keep a Changelog)
   3. `AGENTS.md` → "Known Technical Debt" (adicionar ou limpar)
   4. Se mudou modelo/validação: `docs/data-model-decisions.md`; se mudou fluxo:
      `tasks/001-registrar-abastecimento/spec.md`
   _Work is NOT done while documentation describes a stale state._

7. **Test Suite Integrity:** `./gradlew test` e `./gradlew lint` devem passar antes de concluir
   qualquer tarefa. Testes de domínio são Kotlin puro (sem mocks de Android); nunca enfraquecer um
   teste válido para fazer a mudança passar. Nomes de teste de validação citam o ID da regra
   (ex.: `VAL-02`) — ver o spec da task.

8. **No Push or Release Without the Human Asking:** não dar push, não publicar e não criar tag
   sem pedido explícito do humano.

**Idioma (regra adotada na Fase 0, a confirmar):** identificadores, comentários de código e mensagens
de commit em **inglês**; documentos de decisão (`README.md`, `docs/`, `tasks/`) e strings de UI em
**pt-BR**.

---

## 🛠️ Commands Matrix

| Purpose | Command | Notes |
| :--- | :--- | :--- |
| Unit tests (domínio + repositório) | `./gradlew test` | loop rápido, sem aparelho |
| Lint | `./gradlew lint` | antes de concluir |
| Build debug | `./gradlew assembleDebug` | APK |
| Install on device (S22) | `./gradlew installDebug` | smoke manual no Android 16 |

> Requires JDK 17+ and Android SDK 36 (`platforms;android-36`, `build-tools;36.0.0`).
> Architecture boundary check: `scripts/check-boundaries.sh` (rule 1 above).

---

## 🏗️ Architecture & Layer Responsibilities (alvo)

Módulo único `app`, três pacotes, dependência sempre para dentro (`ui` → `domain` ← `data`):

```
app/src/main/java/<pacote>/
├── domain/    # Kotlin puro: FillUp, FillUpValidator (VAL-01..VAL-12), parsing de
│              #   valor/litros (aceitar "," e "."), constantes de limite. Zero Android.
├── data/      # Room (@Entity FillUpEntity, DAO, Database), implementação do repositório,
│              #   adapters de captura: CameraX + MediaStore (foto), FusedLocation (GPS).
└── ui/        # Compose: HistoryScreen, FillUpFormScreen (create/edit), FillUpDetail;
               #   ViewModels finos + UiState. Nenhuma regra aqui.
```

- **domain** não conhece Room, Compose, CameraX nem Play Services.
- **data** traduz entre o modelo de domínio e Room/MediaStore/Location.
- **ui** consome estado (`FillUpFormUiState`, `PhotoState`, `LocationState`) e só dispara ações.

---

## 📐 Conventions & Standards (Kotlin/Compose)

- 4 espaços, sem tabs. Sem import wildcard nas camadas `domain`/`data`
  (no `ui`/Compose, os wildcards usuais de Material 3 são tolerados).
- Naming: modelo `FillUp`; telas `*Screen`; ViewModels `*ViewModel`; repositório
  `FillUpRepository` (interface no `domain`, implementação no `data`).
- Nada de número mágico: limites de validação (VAL-06..VAL-12) e expoentes de moeda são constantes nomeadas.
- O único lugar que usa `BigDecimal` é a fronteira de entrada (parse do texto → `Long` em unidades
  mínimas); o restante do código trabalha com `Long`/`Int`.
- Comentário explica o **porquê**, não o quê. Javadoc/KDoc só onde a finalidade não é óbvia pelo nome.

---

## 🧪 Testing Strategy

- **Domain (JUnit, puro):** `FillUpValidator` — todos os VAL-01..VAL-12, incluindo a edição que
  exclui o próprio `id` da checagem de monotonicidade; parsing aceitando `,` e `.`.
- **Repository/Room:** banco em memória (instrumentado/emulador quando houver scaffold).
- **UI Compose:** campos, erros que pintam o campo, estados de foto (`PhotoState`) e GPS
  (`LocationState`).
- **Smoke manual no S22/Android 16:** câmera, galeria, permissões negadas, teclado abrindo/fechando.
- Foco de desenho completo (testing playbook) entra junto com o primeiro código — conforme a
  análise prévia que originou esta Fase 0.

---

## 📝 Commit & Git Standards

Conventional Commits, em inglês, imperativo:

- `feat(fill-up): add receipt photo capture with CameraX`
- `fix(validation): exclude self id from odometer monotonicity check (VAL-02)`
- `docs: record currency storage decision in ADR-0002`
- `test:` / `refactor:` / `chore:` idem

Commits pequenos e focados. **Não dar push sem o humano pedir** (regra 8).

---

## 🏷️ Releases

- Seguir [Keep a Changelog](https://keepachangelog.com/) + SemVer a partir da primeira tag.
- Promover `[Unreleased]` → versão no `CHANGELOG.md`, atualizar "Current State" no `README.md` e
  esta seção de dívida — tudo no mesmo conjunto.
- Tag anotada só em marco com Definition of Done cumprida **e** pedido explícito do humano.

---

## 📑 Known Technical Debt

Itens **adiados conscientemente** (não "corrigir" em silêncio; não introduzir novas violações):

1. **Migrações de schema (Room):** adiado por decisão explícita — não discutir/implementar por ora.
2. **Exibição multimoeda / conversão:** o storage já guarda `amountMinor` + `currencyCode` sem
   conversão; a escolha de moeda de exibição e a taxa serão decisão futura, sempre cálculo de exibição.
3. **Backup:** nenhum por agora — só local (decisão explícita do desenho).
4. **License do repositório:** a decidir pelo humano.
5. **Scaffold:** criado (Step 1/S1); domínio, Room e telas do MVP (Steps 2–9) ainda não implementados.

---

## 📑 Mapa manual de impacto de docs

Antes de concluir qualquer mudança, pergunte (sem script, por ora):

- Tocou **Room entity/DAO**? → atualizar `docs/data-model-decisions.md`.
- Tocou **fluxo/validação**? → atualizar `tasks/001-registrar-abastecimento/spec.md`.
- Tocou **versão/comportamento visível**? → `CHANGELOG.md` (`[Unreleased]`) + "Current State" do `README.md`.
- Nada disso? → seguir (e, se o drift se repetir, aí sim automatizar um gate).

---

## 🔍 Operational Discipline & Debugging Guidelines

- **Research beats trial-and-error:** com a falha não explicável pela evidência local, pesquisar
  primeiro (texto exato do erro + componente + versão). Inventariar **todos** os erros e fixar os
  mais fáceis primeiro; uma causa-raiz por edição. Detalhes em `docs/lessons.md`.
- **Zero-from-memory:** todo número citado num handoff (contagem de testes, sha, versão de API)
  vem de **saída de comando colada**, nunca da memória. Omitir um número é aceitável; inventar, nunca.
