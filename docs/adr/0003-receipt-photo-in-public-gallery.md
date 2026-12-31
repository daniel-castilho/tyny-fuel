# ADR 0003: Receipt photo in the public gallery via MediaStore, referenced by `_id`

- **Status:** accepted
- **Date:** 2026-12-30
- **Epic:** 1 (Registrar abastecimento)

## Context

O requisito central: "permitir que eu tire uma foto da NF e armazene isso", com a foto acessível
depois pelo próprio usuário. Opções de armazenamento no Android: arquivos internos do app
(`filesDir`), galeria pública via MediaStore, ou nuvem/conta. Também importa **como referenciar** a
foto no banco: pela `Uri` completa ou pelo `_id` do MediaStore.

## Decision

Gravar a foto da NF na **galeria pública** via MediaStore, em `Pictures/Abastecimento`, e guardar no
Room apenas o **`photoMediaId` (o `_id` do MediaStore)** + `photoDisplayName`. Fluxo: CameraX →
temporário no `cacheDir` → redimensionar (máx. 1600 px, JPEG q80) → inserir com `IS_PENDING = 1` →
publicar (`IS_PENDING = 0`) **no salvar**, já com o registro. Descartar/cancelar apaga o pendente
(sem arquivos órfãos). Alternativa de entrada: `PickVisualMedia` da galeria do sistema.

## Rejected

- **Armazenamento interno (`filesDir`):** a foto some se o app for desinstalado e não é acessível
  pelo usuário fora do app — ruim para um comprovante que o dono quer ver/guardar.
- **Guardar a `Uri` (`content://…`) como identidade:** URIs são frágeis (permissões concedidas,
  re-registro do provider); o `_id` é a chave estável do MediaStore.
- **Nuvem/conta:** fora do desenho offline/sem conta (ADR-0001).

## Consequences

**Positive**

- A nota é um arquivo real do usuário (`Pictures/Abastecimento`), visível em qualquer app de fotos,
  inclusive após desinstalar o Tiny Fuel.
- Publicar só no salvar elimina lixo de fotos pendentes de formulários abandonados.
- Excluir um abastecimento **não** apaga a foto por padrão (checkbox desmarcado no diálogo) — o
  comprovante sobrevive ao registro, se o usuário quiser.

**Negative / trade-offs**

- Se o usuário apagar a foto da galeria, o registro fica com uma referência quebrada: a UI trata
  isso como estado esperado ("Nota não encontrada na galeria" + "Anexar outra"), nunca como erro fatal.
- Dependência da semântica do MediaStore no Android 16 (scoped storage, `IS_PENDING`) — risco
  conhecido e concentrado no adapter de `data/`.
