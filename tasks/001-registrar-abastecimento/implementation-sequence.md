# Registrar Abastecimento (Epic 1) — Implementation Sequence (MVP)

**Companions:** `spec.md` · `backlog.md`
**Rule:** Finish each step's "Done when" before moving to the next. Do not invent scope.

---

## Step 0 — Analysis & Interface Review (desenho)

1. Revisar `docs/data-model-decisions.md`, os ADRs 0001–0003 e o `spec.md` desta task.
2. Confirmar o alvo: Android 16 (API 36), Galaxy S22, `minSdk 26` previsto.
3. Conferir as dependências aprovadas (`AGENTS.md` regra 3) — Room, CameraX, FusedLocation,
   Compose Material 3, coroutines. Nenhuma outra sem aprovação.

**Done when:** spec revisado e nenhuma dúvida de modelo/validação em aberto (ou dúvida registrada
como pergunta ao humano no spec).

---

## Step 1 — Scaffold (`S1`)

1. Criar o projeto Gradle/Android: módulo único `app`, Kotlin + Compose (Material 3),
   `targetSdk 36`, `minSdk 26`, sem permissão `INTERNET` no manifest.
2. Criar os pacotes `domain/`, `data/`, `ui/` (vazios ou só com placeholders reais).
3. Ajustar a matriz de comandos do `AGENTS.md` e o "Getting Started" do `README.md` à realidade.

**Done when:** `./gradlew assembleDebug` gera o APK e ele instala no S22 abrindo uma tela vazia.

---

## Step 2 — Domain: model + validator (`S3`)

1. Implementar `FillUp` (domínio) e o parsing de fronteira: valor (`amountMinor` + `currencyCode`,
   expoente ISO 4217, aceitando `,`/`.`) e litros (`litersMilli`).
2. Implementar `FillUpValidator` puro cobrindo VAL-01..VAL-12 (bloqueantes × confirmações),
   com a exclusão do próprio `id` na edição (VAL-02).
3. Testes JUnit um-a-um por regra (nome citando o ID), incluindo caminhos de rejeição.

**Done when:** `./gradlew test` verde só com testes do `domain/` — nenhum import `android.*` lá dentro.

---

## Step 3 — Data: Room + repository (`S2`)

1. `FillUpEntity`, `FillUpDao`, `AppDatabase` exatamente conforme `data-model-decisions.md` §1
   (default `currencyCode = "CAD"`, índices `filledAt`/`odometerKm`).
2. `FillUpRepository` (interface no `domain`, implementação no `data`) com: inserir, atualizar,
   excluir, listar (recentes primeiro), `maxOdometerKm(excludingId?)`, último registro.
3. Mapeamento entity ↔ domínio na fronteira (a entity não vaza).

**Done when:** testes de repositório (banco em memória) verdes e grep de fronteira (regra 1) limpo.

---

## Step 4 — UI: History (`S4`)

1. `HistoryScreen` como tela inicial: lista, resumo do mês (quantidade e somas **por moeda**),
   estado vazio com CTA, FAB ＋.
2. Navegação para o formulário (criar) e para o detalhe (toque) — stub do detalhe é aceitável aqui.

**Done when:** com registros de teste no banco, a lista abre correta e o FAB leva ao formulário.

---

## Step 5 — UI: Form create/edit (`S5`)

1. `FillUpFormScreen` + ViewModel com `FillUpFormUiState` (textos, `filledAt`, `isFullTank`,
   estados de foto/GPS ainda simplificados, `saveState`).
2. KM sugerido = último KM (chip "sugerido"); teclado numérico/decimal com IME Next encadeado;
   preço/litro somente-leitura atualizado ao vivo.
3. Validação em duas passagens (bloqueantes pintam campo e focam o 1º; avisos em diálogo único).
   "Salvar" fixo no rodapé com `imePadding()`/`navigationBarsPadding()`; trava anti-duplo-toque.
   Falha de gravação preserva o digitado.

**Done when:** consigo criar e editar um abastecimento sem foto/GPS, com VAL-01..VAL-12 visíveis na UI.

---

## Step 6 — Photo: CameraX + gallery → MediaStore (`S6`)

1. Preview CameraX no formulário ("Tirar foto") + botão "Escolher da galeria" (`PickVisualMedia`,
   permissão de CAMERA só quando for tirar a foto).
2. Pipeline: `cacheDir` → resize máx. 1600 px / JPEG q80 → MediaStore `Pictures/Abastecimento`
   com `IS_PENDING = 1` → `PhotoState.Ready(mediaId)`. Publicar no salvar; descartar apaga o pendente.
3. Miniatura/chip no form com remover/trocar; nunca bloqueia o salvar.

**Done when:** foto tirada/escolhida aparece no form, sobrevive ao salvar em
`Pictures/Abastecimento`, e cancelar o formulário não deixa órfã na galeria.

---

## Step 7 — Location: on-demand GPS (`S7`)

1. Permissão fine/coarse sob demanda (chip no form); `FusedLocationProviderClient`
   `HIGH_ACCURACY`, timeout ~10 s, fallback `lastKnownLocation` (< 5 min).
2. `LocationState` completo (incl. `Denied` com deep-link para configurações; sem re-prompt automático).
3. Disparo junto de "Tirar foto da nota"; toque recaptura; resultado gravado nos campos anuláveis.

**Done when:** com permissão, o chip mostra `±Xm · HH:mm` e o registro sai com lat/lng; negada,
salva com `null` e fluxo de salvar intacto.

---

## Step 8 — UI: Detail + delete (`S8`)

1. `FillUpDetail`: campos, foto com zoom via `ACTION_VIEW`, localização via intent `geo:`,
   Editar (reusa o form em modo edição), Excluir com checkbox "apagar também a foto da galeria"
   **desmarcado por padrão**.
2. Estado `Missing`: mídia apagada da galeria → mensagem + "Anexar outra".

**Done when:** detalhe abre a foto em zoom, excluir sem opt-in mantém o arquivo na galeria.

---

## Step 9 — Hardening & smoke (`S9`)

1. `./gradlew test` + `./gradlew lint` verdes; grep de fronteira limpo; revisar logs (regra 4).
2. Smoke manual no S22/Android 16: câmera, galeria, permissões (concedida/negada), teclado/IME,
   rotação, edge-to-edge, reabrir o app com dados persistidos.
3. Doc-sync do marco (regra 6 do `AGENTS.md`) e entrada no `CHANGELOG.md`.

**Done when:** checklist da matriz de aceitação (spec §7) verificado no aparelho e Definition of
Done do backlog (S1–S9) integralmente marcada.
