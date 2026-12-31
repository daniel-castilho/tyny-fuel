# Technical Specification — Registrar Abastecimento (Epic 1, MVP)

**Status:** Draft for Implementation (fase de desenho — sem código ainda)
**Epic Focus:** Registrar/editar/excluir um abastecimento com foto da NF e GPS, o mais simples possível.
**Companions:** `backlog.md` · `implementation-sequence.md`
**Decisões travadas:** [`docs/data-model-decisions.md`](../../docs/data-model-decisions.md) ·
[`docs/adr/0001`](../../docs/adr/0001-native-android-offline-no-account.md) ·
[`docs/adr/0002`](../../docs/adr/0002-store-amount-in-local-currency.md) ·
[`docs/adr/0003`](../../docs/adr/0003-receipt-photo-in-public-gallery.md)

---

## 1. Purpose & Scope

### In Scope (MVP)

- CRUD local de abastecimentos (entidade única `fill_up` — ver data-model-decisions).
- Formulário criar/editar com: KM, valor (moeda do local; CAD por enquanto), litros, data/hora,
  "completou o tanque?" (`isFullTank`, default sim).
- Foto da NF via **CameraX embutida no formulário** ou galeria (`PickVisualMedia`), gravada no
  MediaStore (`Pictures/Abastecimento`) com compressão automática.
- **GPS sob demanda**: ao tirar a foto (ou manualmente), capturar lat/lng do posto; salvar `null`
  se indisponível.
- Histórico (lista + resumo do mês) → formulário → detalhe com foto em zoom nativo.
- Validação em dois níveis (bloqueia / confirma), IDs VAL-01..VAL-12.
- 100% offline: sem conta, sem servidor, sem `INTERNET`. Android 16 (API 36) no Galaxy S22.

### Out of Scope

Mapa de preços de postos, gráficos/relatórios analíticos, rastreamento de viagens/GPS contínuo,
OCR da nota, múltiplos veículos, login/conta/nuvem, backup, migrações de schema.

---

## 2. Fluxo de telas

```
HistoryScreen (inicial) ──FAB ＋──▶ FillUpFormScreen (criar)
       │                                   │  Salvar ──▶ volta ao Histórico
       └── toque num item ──▶ FillUpDetail ┘
                                  └── Editar ──▶ FillUpFormScreen (edição)
```

- **Histórico:** lista por data (recentes primeiro), resumo do mês corrente, estado vazio
  ("Seu primeiro abastecimento" + botão "Registrar") quando não há registros.
- **Formulário:** "Salvar" fixo no rodapé; KM pré-preenchido com o último KM registrado
  (marcado "sugerido"; salvar sem alterar dispara VAL-06); preço/litro exibido somente-leitura em
  tempo real enquanto digita; foto e GPS em chips de estado; teclado não cobre o botão Salvar
  (`imePadding` + `navigationBarsPadding`, edge-to-edge Android 16).
- **Detalhe:** todos os campos, foto (toque → `ACTION_VIEW` zoom nativo), localização via intent
  `geo:` (sem SDK de mapas), Editar e Excluir (diálogo com checkbox "apagar também a foto da
  galeria", **desmarcado por padrão**).

---

## 3. Modelo de dados (resumo)

Uma linha por abastecimento. Campos e tipos completos em `docs/data-model-decisions.md` §1.
Pontos que o implementador não deve reinterpretar: `amountMinor` + `currencyCode` sem conversão na
entrada; `litersMilli`; `filledAt` UTC millis; foto por `photoMediaId` (`_id` do MediaStore);
GPS anulável. Derivados (preço/litro, último KM, resumo mensal) **não** se armazenam.

---

## 4. Validação — `FillUpValidator` (domínio puro)

Validação em **duas passagens**: erros bloqueantes primeiro (pintam o campo e focam o 1º);
se passar, um **único** diálogo de confirmação reúne todos os avisos, com os valores.

### 4.1 Bloqueantes

| ID | Regra |
| :--- | :--- |
| VAL-01 | KM vazio ou ≤ 0 |
| VAL-02 | KM < maior KM já registrado (na edição, exclui o próprio `id` do `MAX`) |
| VAL-03 | Valor vazio ou ≤ 0 |
| VAL-04 | Litros vazio ou ≤ 0 |
| VAL-05 | Data/hora > agora + 5 min |

### 4.2 Confirmações (um diálogo só, exibindo os valores)

| ID | Regra |
| :--- | :--- |
| VAL-06 | KM igual ao último registrado (ex.: salvou sem alterar o sugerido) |
| VAL-07 | Salto > 1.500 km desde o último abastecimento |
| VAL-08 | Valor > 5.000 unidades da moeda (CAD 5.000 hoje; limite na moeda do registro) |
| VAL-09 | Litros > 250 L |
| VAL-10 | Litros < 5 L (possível troca com preço/litro) |
| VAL-11 | Preço/litro derivado fora de 0,50–5,00 na moeda do local |
| VAL-12 | KM maior que o último, mas data **anterior** ao registro do último KM |

### 4.3 Nunca bloqueantes

Foto ausente/falhando e GPS indisponível/negado **nunca** impedem salvar (gravam `null`).
Falha ao gravar no Room preserva todos os campos digitados, a foto já capturada e o GPS já fixado.

---

## 5. Foto da NF

- Entradas: CameraX (preview dentro do formulário) ou galeria (`PickVisualMedia`).
- Pipeline: captura → `cacheDir` → redimensionar (máx. 1600 px, JPEG q80) → MediaStore
  `Pictures/Abastecimento` com `IS_PENDING = 1` → publicar no Salvar junto do registro.
- Descartar/cancelar apaga o pendente (sem órfãs na galeria).
- Estados (`PhotoState`): `None`, `Ready(mediaId, uri)`, `Saving`, `Failed`, `Missing`
  (arquivo sumiu da galeria → "Nota não encontrada na galeria" + "Anexar outra").

## 6. GPS

- `FusedLocationProviderClient`, `PRIORITY_HIGH_ACCURACY`, `getCurrentLocation` com timeout ~10 s;
  fallback `lastKnownLocation` só se < 5 min. Sem serviço em background, sem geocodificação.
- Disparo: botão/chip no formulário (e automático junto de "Tirar foto da nota"); toque recaptura.
- Estados (`LocationState`): `Idle`, `RequestingPermission`, `Fixing`, `Ready(lat, lng, ±m)`,
  `Denied` (link para configurações do app), `Unavailable`. Sempre salva com `null` se não houver fix.

---

## 7. Critérios de aceitação

- [ ] Consigo registrar um abastecimento só com KM, valor, litros, data e foto da NF — sem conta, sem rede.
- [ ] O valor é gravado na moeda do local (`amountMinor` + `currencyCode`, default `CAD`) **sem conversão**.
- [ ] Com permissão concedida, lat/lng do posto são gravados; negada/indisponível, o registro salva com `null`.
- [ ] VAL-01..VAL-05 bloqueiam; VAL-06..VAL-12 pedem confirmação única; foto/GPS falhando nunca bloqueiam.
- [ ] Na edição, o KM do próprio registro não bloqueia a si mesmo (VAL-02 exclui o `id`).
- [ ] A foto aparece na galeria em `Pictures/Abastecimento` e abre em zoom a partir do detalhe;
      excluir o registro **não** apaga a foto (salvo opt-in explícito).
- [ ] Histórico, formulário e detalhe funcionam no Galaxy S22 / Android 16 com teclado aberto e
      edge-to-edge corretos.
- [ ] `./gradlew test` e `./gradlew lint` verdes; testes de domínio citam os IDs VAL-xx.

### Matriz de aceitação (critério → verificação)

| Critério | Como verificar |
| :--- | :--- |
| VAL-01..VAL-12 | Testes unitários do `FillUpValidator` (um+ por regra, incl. caminho de rejeição) |
| Moeda local sem conversão | Teste de parse (`"245,50"` → `24550`/`CAD`) + inspeção do registro gravado |
| GPS concedido/negado/indisponível | Smoke manual no S22 (3 cenários) + estados `LocationState` em teste de UI |
| Foto câmera/galeria/ausente | Smoke manual + `PhotoState.Missing` quando a mídia é apagada da galeria |
| Exclusão preserva foto | Teste do fluxo no detalhe (checkbox desmarcado por padrão) |
| Android 16 edge-to-edge | Smoke manual com teclado aberto nos 3 sentidos |
