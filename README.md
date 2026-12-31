# Tiny Fuel

App **Android nativo** (Kotlin + Jetpack Compose) para registrar os abastecimentos do veículo:
km atual, valor, litros, data/hora, **foto da nota fiscal** e **localização (GPS) do posto**.
Local-first e offline — sem conta, sem servidor, sem nuvem obrigatória.

> **Status: boilerplate criado (Step 1/S1).** Scaffold Gradle/Android com a tela inicial já
> compilando; domínio, Room e telas do MVP ainda não implementados. Ver "Current State" abaixo.

## O que faz (MVP)

- Registrar um abastecimento em **4 campos + 1 foto**: KM, valor, litros, data/hora e a foto da NF
  (câmera embutida via CameraX ou galeria), com a localização GPS capturada sob demanda.
- Histórico simples dos abastecimentos, com quantidade mensal; tocar abre o detalhe (incl. a nota).
- Validação em dois níveis (bloqueia / confirma) para erros de digitação — foto ou GPS falhando
  **nunca** impede salvar.

## O que não faz (de propósito)

Sem mapa de preços de postos, sem gráficos analíticos, sem viagens/rastreamento GPS contínuo, sem
OCR da nota, sem múltiplos veículos, sem login/conta e sem servidor.

## Tech Stack (prevista)

| Camada | Tecnologia |
| :--- | :--- |
| Linguagem / UI | Kotlin + Jetpack Compose (Material 3) |
| Persistência local | Room (SQLite) — banco no aparelho |
| Foto da NF | CameraX (captura) ou galeria, gravada via MediaStore em `Pictures/Abastecimento` |
| Localização | Play Services Location (FusedLocation), sob demanda |
| Plataforma | Android 16 (API 36) — aparelho de referência: Galaxy S22; `minSdk 26` previsto |

Sem permissão de `INTERNET`: nada sai do aparelho.

## Architecture (alvo)

Módulo único `app`, três pacotes com dependência apontando para dentro:

- `domain/` — Kotlin puro: modelo `FillUp`, `FillUpValidator` (VAL-01..VAL-12), parsing de
  valor/litros. Zero `android.*`, Compose, Room, CameraX ou Play Services.
- `data/` — Room, repositório, adapters de captura (CameraX/MediaStore, FusedLocation).
- `ui/` — telas Compose (`HistoryScreen`, `FillUpFormScreen`, `FillUpDetail`) + ViewModels finos.

O modelo de dados decidido está em [`docs/data-model-decisions.md`](docs/data-model-decisions.md);
as decisões estruturais, em [`docs/adr/`](docs/adr/).

## Requirements (para desenvolver)

- Android Studio (versão atual) + JDK 21
- Android SDK Platform 36 (Android 16)
- Um aparelho/emulador Android 16 para smoke tests (referência: Galaxy S22)

## Getting Started

Com JDK 17+ e o Android SDK 36 instalados, a partir da raiz do repositório:

```bash
./gradlew test            # testes unitários (domínio puro, sem aparelho)
./gradlew lint            # lint antes de concluir
./gradlew assembleDebug   # APK de debug
./gradlew installDebug    # instala no aparelho conectado
```

## Current State

- **Fase 0 concluída (documentação):** `AGENTS.md`, este README, `CHANGELOG.md`,
  `docs/data-model-decisions.md`, `docs/lessons.md`, ADRs 0001–0003 e o trio de tasks do MVP
  (`tasks/001-registrar-abastecimento/`).
- **Boilerplate criado (Step 1/S1):** projeto Gradle/Android (Kotlin + Compose, API 36) com tela
  inicial; build (`assembleDebug`), testes e lint executados sobre o scaffold.
- **Step 2 (domínio) criado:** `FillUp`, parser de valor/litros (ISO 4217) e `FillUpValidator`
  (VAL-01..VAL-12) com testes unitários puros — ver `docs/testing-playbook.md`.
- **Sem Room/telas do MVP ainda.** Próximo passo: Step 3 da sequência de implementação
  (Room `fill_up` + `FillUpRepository`).

## Roadmap

1. **MVP (task 001):** registrar/listar/editar/excluir abastecimento com foto da NF e GPS.
2. Estacionados conscientemente (sem compromisso de data): exibição/conversão multimoeda,
   estratégia de backup, migrações de schema — ver "Known Technical Debt" no `AGENTS.md`.

## Documentation

| Document | Purpose |
| :--- | :--- |
| `AGENTS.md` | Regras vinculantes para humano + IA (fronteiras, doc-sync, convenções) |
| `CHANGELOG.md` | Histórico de mudanças (Keep a Changelog + SemVer) |
| `docs/data-model-decisions.md` | Decisões travadas do modelo de dados (dinheiro, GPS, foto, validações) |
| `docs/lessons.md` | Lições duráveis de debugging/engenharia |
| `docs/coding-standards.md` | Convenções Kotlin/Compose e checklist pré-commit |
| `docs/testing-playbook.md` | Taxonomia de testes, matriz VAL→teste e checklist de regressão |
| `docs/adr/0001-native-android-offline-no-account.md` | ADR-0001: Android nativo, offline, sem conta/servidor |
| `docs/adr/0002-store-amount-in-local-currency.md` | ADR-0002: valor na moeda do local, sem converter na entrada |
| `docs/adr/0003-receipt-photo-in-public-gallery.md` | ADR-0003: foto da NF na galeria via MediaStore (`_id`) |
| `tasks/001-registrar-abastecimento/spec.md` | Spec do MVP (fluxo, validações VAL-01..VAL-12, aceitação) |
| `tasks/001-registrar-abastecimento/backlog.md` | Stories S1–S9 do MVP |
| `tasks/001-registrar-abastecimento/implementation-sequence.md` | Sequência passo a passo, cada um com "Done when" |

## Contributing

Projeto pessoal, desenvolvido solo com assistência de IA. Antes de contribuir, leia o
[`AGENTS.md`](AGENTS.md) — regras de arquitetura, idioma (código/commits em inglês; docs e UI em
pt-BR) e a regra de **doc-sync como parte do "Done"**. Não adicionar dependência nova sem aprovação.

## License

A definir (ver "Known Technical Debt" no `AGENTS.md`).
