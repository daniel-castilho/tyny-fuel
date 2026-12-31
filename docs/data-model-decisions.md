# Data Model Decisions

Decisões **travadas** do modelo de dados do Tiny Fuel. Manter este arquivo sincronizado sempre que
o modelo ou as validações evoluírem (regra de doc-sync no `AGENTS.md`). O detalhamento de cada
regra de validação (VAL-01..VAL-12) vive no spec da task
[`tasks/001-registrar-abastecimento/spec.md`](../tasks/001-registrar-abastecimento/spec.md).

## 1. Entidade única: `fill_up`

Um abastecimento = um registro. Sem tabelas relacionadas no MVP.

| Coluna | Tipo | Nulável | Notas |
| :--- | :--- | :--- | :--- |
| `id` | `Long` PK auto | não | gerado pelo Room |
| `odometerKm` | `Int` | não | km atual do veículo (inteiro, sem decimal) |
| `amountMinor` | `Long` | não | valor em **unidades mínimas da moeda do local** (ver §2) |
| `currencyCode` | `String` | não | ISO 4217; default `"CAD"` (CAD por enquanto) |
| `litersMilli` | `Long` | não | litros × 1000 (mL) — ver §3 |
| `filledAt` | `Long` | não | instante do abastecimento, UTC millis |
| `isFullTank` | `Boolean` | não | default `true` — "completou o tanque?" |
| `photoMediaId` | `Long?` | sim | `_id` do MediaStore da foto da NF (ver §5) |
| `photoDisplayName` | `String?` | sim | nome de exibição do arquivo da foto |
| `latitude` | `Double?` | sim | GPS do posto (ver §6); `null` se indisponível |
| `longitude` | `Double?` | sim | idem |
| `locationAccuracyM` | `Float?` | sim | precisão horizontal em metros, se houver |
| `locationCapturedAt` | `Long?` | sim | instante (UTC millis) da captura GPS, se houver |
| `createdAt` | `Long` | não | UTC millis |
| `updatedAt` | `Long` | não | UTC millis |

- Índices: `filledAt`, `odometerKm`.
- **Campos derivados não se armazenam:** preço/litro, último KM anterior, resumo mensal — tudo é
  calculado na leitura/exibição.
- Sem `UNIQUE(filledAt, odometerKm)`: dois abastecimentos legítimos podem compartilhar data/KM
  arredondado; a unicidade seria uma constraint falsa.

## 2. Dinheiro: moeda do local, sem conversão na entrada

- **Source of Truth:** `amountMinor` (menor unidade da moeda do local) + `currencyCode` (ISO 4217).
  Ex.: CAD 245,50 → `amountMinor = 24550`, `currencyCode = "CAD"`.
- **Sem conversão na entrada:** o valor é gravado na moeda em que o abastecimento aconteceu.
  Conversão (ex.: exibir em outra moeda) será sempre um **cálculo de exibição futuro**, escolhido
  pelo usuário depois — nunca altera o registro. (ADR-0002.)
- **Expoente vem da moeda, não de "centavos" fixo:** CAD/USD/BRL = 2, JPY = 0, KWD = 3 etc.
  A conversão texto↔`Long` usa o expoente do ISO 4217 da `currencyCode` gravada.
- **Fronteira de entrada:** o único uso de `BigDecimal` é no parse do texto digitado —
  normalizar `,`/`.` → `.`, aplicar a escala do expoente com `HALF_UP` e gravar o `Long`.
- Sem `Float`/`Double` para dinheiro em lugar nenhum.

## 3. Litros: `litersMilli`

- Litros gravados em mililitros (`34,527 L` → `34527`). Aceita `,` ou `.` na digitação; só
  inteiros no banco (evita erro de ponto flutuante em soma/preço).

## 4. KM monotônico é validação, não constraint

- `odometerKm` deve ser ≥ maior KM já registrado (VAL-02, bloqueante) — regra do domínio
  (`FillUpValidator`), **não** constraint de banco.
- Na **edição**, a checagem usa `MAX(odometerKm)` **excluindo o próprio `id`** (senão o registro
  antigo bloquearia a si mesmo).
- Saltos grandes, KM igual ao último etc. são **confirmação**, não bloqueio (VAL-06/VAL-07).

## 5. Foto da NF: MediaStore por `_id`

- A foto vai para a **galeria pública** via MediaStore, em `Pictures/Abastecimento`
  (ADR-0003). Guardamos o **`_id`** do MediaStore (`photoMediaId`) e o nome de exibição — nunca a
  `Uri` crua como identidade (frágil a mudanças de permissão/provider).
- Fluxo de captura: CameraX → arquivo temporário no `cacheDir` → redimensionar (máx. 1600 px,
  JPEG q80) → inserir no MediaStore com `IS_PENDING = 1` → no "Salvar", publicar
  (`IS_PENDING = 0`) e gravar o `_id`. Descartar/cancelar apaga o pendente (sem órfãs).
  Alternativa: `PickVisualMedia` (galeria do sistema).
- Se o registro for **excluído**, a foto **não** é apagada por padrão (checkbox desmarcado no
  diálogo de exclusão).
- Se a mídia sumir da galeria, o detalhe mostra "Nota não encontrada na galeria" + "Anexar outra"
  — o registro continua válido.
- Imagem no detalhe abre com `ACTION_VIEW` (zoom nativo do sistema); sem SDK de mapas/imagens.

## 6. GPS: sob demanda, nullable, nunca bloqueante

- Campos: `latitude`, `longitude`, `locationAccuracyM`, `locationCapturedAt` — todos anuláveis.
  **`null` é um estado normal e válido** (sem permissão, sem sinal, timeout): o abastecimento
  salva igual, sem GPS.
- Captura **sob demanda** (nunca em background, sem rastreamento de viagens):
  `FusedLocationProviderClient` com `PRIORITY_HIGH_ACCURACY`, `getCurrentLocation` +
  timeout de ~10 s; fallback para `lastKnownLocation` apenas se tiver < 5 min.
- Permissões: `ACCESS_FINE_LOCATION` (+ `ACCESS_COARSE_LOCATION` como aceite parcial).
  Negada → estado "Localização bloqueada" com atalho para
  `Settings.ACTION_APPLICATION_DETAILS_SETTINGS`; nunca re-perguntar automaticamente a cada abertura.
- Disparo natural: junto com "Tirar foto da nota" (mesmo instante, no posto). Chip na UI:
  `Capturando…` → `±4 m · 09:41` (toque recaptura) → `Sem localização` / `Localização bloqueada`.
- Sem geocodificação (não buscamos endereço/place id) e sem permissão de background.
- **Sinergia futura:** `currencyCode` + lat/lng permitirão inferir a moeda do local em viagens,
  sem migração de schema.

## 7. Validação em dois níveis (resumo)

Implementada no `FillUpValidator` (domínio puro, testável sem Android). IDs estáveis VAL-01..VAL-12
citados nos nomes dos testes; lista completa e critérios no spec da task 001.

- **Bloqueia** (campo pintado, foco no 1º erro): KM ≤ 0/vazio; KM < maior registrado (VAL-02);
  valor ≤ 0/vazio; litros ≤ 0/vazio; data > agora + 5 min.
- **Confirma** (um único diálogo, com os valores): KM igual ao último; salto > 1.500 km;
  valor alto; litros > 250 L ou < 5 L; preço/litro fora da faixa plausível; KM maior com data
  anterior ao registro do último KM.
- Foto e GPS **nunca** são bloqueantes.

## 8. Schema: versionamento e rollback

- Desde o primeiro scaffold, o `version` do Room nasce planejado e qualquer evolução seguirá a
  política do projeto (migrações estão **adiadas conscientemente** — ver "Known Technical Debt" no
  `AGENTS.md`; não implementar nada disso por ora).
- Compatibilidade: mudanças de schema devem ser **aditivas primeiro** (expandir antes de remover),
  para uma versão antiga nunca quebrar ao ler um banco mais novo durante atualizações.
