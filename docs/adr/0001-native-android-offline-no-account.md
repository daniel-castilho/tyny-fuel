# ADR 0001: Native Android (Kotlin), offline, no account, no server

- **Status:** accepted
- **Date:** 2026-12-30
- **Epic:** 1 (Registrar abastecimento)

## Context

O uso é pessoal e simples: registrar abastecimentos do próprio veículo num aparelho só (Galaxy S22,
Android 16), possivelmente em locais com sinal ruim (estrada, posto rural). O requisito ativo é
"muito simples mesmo": registrar km, valor, litros, foto da nota fiscal e o GPS do posto.

Alternativas consideradas: app web/PWA aberto no navegador; framework multiplataforma
(React Native/Expo, Flutter); app com backend (conta + servidor + sincronização).

## Decision

Construir **Android nativo em Kotlin + Jetpack Compose (Material 3)**, **100% offline e local-first**:
sem conta/login, sem servidor, **sem permissão de `INTERNET`**. Persistência local com Room (SQLite);
foto na galeria pública via MediaStore. Aparelho de referência: Galaxy S22, Android 16 (API 36),
com `minSdk 26` previsto.

## Rejected

- **PWA/web app:** câmera, GPS preciso e MediaStore no Android são piores/mais limitados no navegador;
  exige hospedagem (servidor) só para servir o app.
- **Multiplataforma (Expo/Flutter):** abstração sem ganho — o alvo é um único aparelho Android; perde
  acesso direto às APIs corretas do Android 16 (CameraX, MediaStore `IS_PENDING`, edge-to-edge).
- **Com backend/conta:** cadastro, servidor e sincronização são exatamente o peso que o requisito
  rejeita; backup/sync ficam adiados conscientemente (ver dívida técnica no `AGENTS.md`).

## Consequences

**Positive**

- Melhor integração com câmera/galeria/GPS do Android 16; funciona sem sinal nenhum.
- Superfície mínima: sem rede não há vazamento de dados por rede; nada para manter no ar.
- Distribuição simples: um APK/AAB sideloadável, sem infraestrutura.

**Negative / trade-offs**

- Os dados vivem e morrem no aparelho: trocar de celular sem backup perde o histórico (adiado por
  decisão explícita — registrado como dívida técnica, não esquecimento).
- iOS fica fora; portar depois significaria reescrever a camada de plataforma.
- Sem telemetria/servidor, crashes só são visíveis pelo próprio uso no aparelho.
