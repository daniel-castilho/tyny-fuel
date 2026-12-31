## Resumo

<!-- O que muda e por quê, em 2–4 linhas. Ligue à story/spec da task, se houver. -->

## Tipo

- [ ] feat (nova funcionalidade)
- [ ] fix (correção)
- [ ] refactor (sem mudança de comportamento)
- [ ] test (testes)
- [ ] docs (documentação)
- [ ] chore (build/dependências)

## Checklist — responda cada item antes do review

- [ ] **Fronteira de arquitetura:** `bash scripts/check-boundaries.sh` e `--self-test` PASS (`domain/` continua Kotlin puro)
- [ ] **Dependências:** nenhuma dependência nova sem aprovação — ou listá-la aqui com o motivo
- [ ] **Foto/GPS nunca bloqueiam:** salvar continua funcionando sem câmera, sem galeria e sem localização
- [ ] **Privacidade/logs:** nenhum log novo com lat/lng, URI/nome de foto ou valores; nenhuma permissão nova sem necessidade
- [ ] **Testes:** comportamento novo coberto (regras de validação citam o ID `VAL-xx` no nome do teste); nenhum teste válido enfraquecido
- [ ] **Build verde:** `./gradlew test lint assembleDebug` passando
- [ ] **Doc-sync:** `CHANGELOG.md` (`[Unreleased]`), `README.md` (Current State), `AGENTS.md` (dívida técnica) — e `docs/data-model-decisions.md` / spec da task, se modelo ou fluxo mudaram
- [ ] **Smoke no S22/Android 16** (se mexeu em UI, permissões, câmera ou GPS): descrever o que foi testado no aparelho — ou marcar N/A com o motivo
