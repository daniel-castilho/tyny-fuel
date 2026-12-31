# Lessons learned

Lições duráveis de engenharia do Tiny Fuel. Adicionar a este arquivo **sempre que uma falha não
óbvia ou decisão custar tempo real de debugging** — lição só entra quando doeu de verdade; nada é
pré-inventado aqui.

> **How this file was seeded (policy).** Este arquivo foi populado a partir dos projetos irmãos
> (`url-shortener-service`, `spotpobre`, `tyny-pulse`), cujas disciplinas são idênticas. As lições
> **específicas da stack deles** (Spring, DynamoDB, Testcontainers, Tauri/Rust) **não** foram
> trazidas — não se aplicam a um app Android offline. O que foi mantido é a **disciplina geral de
> como atacar falhas**; o restante será substituído por lições reais do Tiny Fuel conforme
> surgirem. Update in the same spirit: keep what's durable, drop what's specific to another stack.

---

## Debugging discipline (how to attack failures)

- **Research beats trial-and-error.** Quando a falha não é explicável de imediato pela evidência
  local (logcat, saída do build, código), buscar a fonte primária **primeiro**: texto exato do
  erro + componente + versão (ex.: "CameraX `ImageCapture` error code X", "MediaStore
  `IS_PENDING` Android 16"). Rules of thumb herdadas dos projetos irmãos: fixar versão citada na
  query, preferir documentação oficial/issue do mantenedor ao primeiro palpite de fórum.
- **Triage easiest first.** Com uma parede de erros (build ou testes), inventariar **todos**
  (`grep` da saída, `sort -u`) antes de tocar em código; corrigir primeiro os independentes e
  baratos (import errado, recurso faltando) para reduzir ruído, e depois re-executar para expor
  os erros profundos. Uma causa-raiz por edição.
- **Falha de boot ≠ falha de asserção.** Se o app/build não sobe (manifest, recurso, configuração
  do Gradle), ler o log de startup (Logcat/`./gradlew` output) antes de culpar regra de negócio
  ou teste.
- **Zero-from-memory (ver regra no `AGENTS.md`):** números de handoff (contagem de testes, SHA,
  API testada) só de saída de comando colada.

## Android / CameraX / MediaStore / permissões

_(A preencher quando a dor acontecer. Nenhuma lição registrada ainda — projeto sem código.)_

Itens esperados aqui quando surgirem: pegadinhas de scoped storage e `IS_PENDING`, ciclo de vida
do CameraX, fluxo de permissão de localização negada (sem re-prompt automático), edge-to-edge no
Android 16 (`WindowInsets`, `imePadding`).

---

## Pending lessons & future log

_(Seção atualizada conforme novas lições e achados de infraestrutura/debugging emergirem.)_
