# Coding Standards — Kotlin / Jetpack Compose (Tiny Fuel)

Convenções do dia a dia, já sobre o scaffold real (Step 1/S1). O playbook completo de testes
entrará junto com o Step 2 (`domain/`); até lá, valem a seção 7 e o checklist final.

## 1. Tooling & versões (fonte única: `gradle/libs.versions.toml`)

| Peça | Versão travada no scaffold |
| :--- | :--- |
| JDK (build) | 17+ (CI usa Temurin 17; desenvolvimento local pode usar 21) |
| Gradle (wrapper) | 8.13 |
| Android Gradle Plugin | 8.13.0 |
| Kotlin | 2.2.20 (+ plugin Compose) |
| Jetpack Compose | BOM 2025.09.00 (Material 3) |
| SDK | compileSdk/targetSdk 36 (Android 16), minSdk 26 |

- Dependência ou versão nova **somente via `gradle/libs.versions.toml`** — e só com aprovação
  (regra 3 do `AGENTS.md`). Nada de versão solta no `build.gradle.kts`.
- Dependências já aprovadas no desenho, ainda não adicionadas (entram nos seus Steps):
  Room (Step 3), CameraX + `PickVisualMedia` (Step 6), FusedLocation (Step 7).

## 2. Estrutura de pacotes

```
app/src/main/java/com/danielcastilho/tinyfuel/
├── domain/   # Kotlin puro: FillUp, FillUpValidator (VAL-01..VAL-12), parsing.
│             #   ZERO android.*, Compose, Room, CameraX, Play Services.
├── data/     # Room, repositório (impl), adapters de captura (CameraX/MediaStore, GPS).
└── ui/       # Compose: telas + ViewModels finos + UiState.
```

Dependência aponta para dentro: `ui` → `domain` ← `data`. A entity do Room não sai de `data/`.

## 3. Naming & estilo Kotlin

- 4 espaços, sem tabs; `kotlin.code.style=official` já está no `gradle.properties`.
- Tipos `PascalCase`; telas `*Screen`; ViewModels `*ViewModel`; arquivo = tipo principal.
- Sem import wildcard em `domain/`/`data/`; em `ui/` (Compose), os wildcards usuais de layout/Material 3 são tolerados.
- Zero número mágico: limites das regras VAL-06..VAL-12 e expoentes de moeda são constantes nomeadas no `domain/`.
- Comentário explica o **porquê**; KDoc só onde a finalidade não é óbvia pelo nome.
- Identificadores, comentários e mensagens de commit em **inglês** (docs e UI em pt-BR).

## 4. Domínio (regras que não se negociam)

- `FillUpValidator` é Kotlin puro e determinístico: recebe o rascunho (e o último KM / o `MAX`
  excluindo o próprio `id` na edição) e devolve erros bloqueantes × avisos de confirmação.
- Dinheiro: `BigDecimal` **só** na fronteira de parse (aceitar `,`/`.`), produzindo
  `amountMinor: Long` + `currencyCode` (expoente ISO 4217 da moeda). Nada de `Float`/`Double` para dinheiro.
- Litros em `litersMilli: Long`; KM `Int`; instantes em UTC millis (`Long`).
- Campos derivados (preço/litro etc.) são calculados, nunca persistidos.

## 5. UI (Compose/Material 3)

- Tela = função de estado + eventos; ViewModel orquestra; regra/validação vivem fora da tela.
- `UiState` imutável (`data class` + `copy`); estado salvo sobrevive à rotação (ViewModel/SavedStateHandle).
- Teclados corretos por campo (`KeyboardType.Number`/`Decimal`, IME `Next` encadeado);
  rodapé com Salvar usa `navigationBarsPadding()` + `imePadding()` (edge-to-edge, Android 16).
- Foto/GPS são estados (`PhotoState`/`LocationState`) e **nunca** bloqueiam o Salvar.

## 6. Erros, logs & privacidade

- Nunca logar lat/lng precisa, URI/nome de foto ou valores monetários em build release.
- Falha de captura (câmera, mídia, GPS) degrada para `null`/`Failed`/`Missing` com caminho de
  recuperação ("Anexar outra", "recapturar"), nunca para crash nem bloqueio do salvamento.
- Sem `INTERNET`, sem segredos no repo; permissões mínimas e sob demanda (câmera só ao fotografar).

## 7. Testes (resumo — playbook completo no Step 2)

- **Domínio (JUnit, sem Android):** `FillUpValidator` VAL-01..VAL-12 e parsing; nome do teste cita o ID da regra.
- **Repositório/Room:** banco em memória. **UI:** estados de campo/foto/GPS. **Smoke:** S22/Android 16.
- Nunca enfraquecer teste válido para fazer a mudança passar; `./gradlew test` + `lint` verdes antes de concluir.

## 8. Documentação & versionamento

- Doc-sync como parte do "Done" (mapa manual no `AGENTS.md`): modelo/validação → `docs/data-model-decisions.md`;
  fluxo → spec da task; marco → `README.md`/`CHANGELOG.md`/`AGENTS.md`.
- Conventional Commits em inglês (`feat(fill-up): ...`), commits pequenos.
- **Não dar push nem criar tag sem o humano pedir.**

## Quick pre-commit checklist

- [ ] `bash scripts/check-boundaries.sh` **e** `--self-test` PASS (domínio puro)
- [ ] Nenhuma dependência nova sem aprovação; versões só em `gradle/libs.versions.toml`
- [ ] Sem import wildcard fora do `ui/`; layout segue `domain/` `data/` `ui/`
- [ ] Invariante/validação no `domain/` (não na tela); limites VAL como constantes nomeadas
- [ ] Room entity não vazou para `ui/`/`domain/`; `BigDecimal` só no parse
- [ ] Foto/GPS continuam nunca-bloqueantes; nenhum log sensível no diff
- [ ] Teste para o comportamento novo (VAL-xx no nome, quando for regra de validação)
- [ ] `./gradlew test lint assembleDebug` verdes
- [ ] Doc-sync feita (CHANGELOG/README/AGENTS e, se aplicável, data-model/spec)
