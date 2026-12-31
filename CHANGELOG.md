# Changelog

All notable changes to Tiny Fuel will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/); this project
intends to follow [Semantic Versioning](https://semver.org/) starting from its first tag.

## [Unreleased]

### Added

- **Documentation foundation (Phase 0)** — repo criado ainda em fase de desenho/spec, sem código:
  - `AGENTS.md` — regras vinculantes (pureza do `domain/`, UI fina, sem dependência nova sem
    aprovação, doc-sync como parte do "Done", dívida técnica estacionada)
  - `README.md` — visão geral, stack prevista, arquitetura alvo, Current State e Roadmap
  - `docs/data-model-decisions.md` — decisões travadas do modelo `fill_up` (dinheiro na moeda do
    local, GPS nullable sob demanda, foto via MediaStore por `_id`, validações em dois níveis)
  - `docs/lessons.md` — disciplina de debugging transferida; lições de Android a preencher quando
    a dor acontecer
  - `docs/adr/0001` — Android nativo, offline, sem conta/servidor
  - `docs/adr/0002` — valor guardado na moeda do local (`amountMinor` + `currencyCode`), sem
    converter na entrada
  - `docs/adr/0003` — foto da NF na galeria pública via MediaStore, guardando o `_id`
  - `tasks/001-registrar-abastecimento/` — spec do MVP (regras VAL-01..VAL-12), backlog (S1–S9) e
    sequência de implementação passo a passo com "Done when"
