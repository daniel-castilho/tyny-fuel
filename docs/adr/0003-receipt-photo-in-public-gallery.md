# ADR-0003 — Receipt photo in the public gallery via MediaStore, storing the `_id`

- **Status:** Accepted
- **Date:** 2026-05-08
- **Deciders:** Daniel (product/owner) + architecture support

## Context

Each fill-up can have a **receipt photo** as proof. The photo must be viewable outside the
app (gallery) and the capture must not be fragile on Android 16 (scoped storage,
permissions, save/discard). The app is offline (ADR-0001).

## Decision

- Save the photo to the **public gallery** via **MediaStore**, collection `Pictures/` in the
  relative path `Pictures/Abastecimento` (visible in the "Abastecimento" album). MIME `image/jpeg`.
- Persist in the record the **`_id`** from MediaStore (`photoMediaId`, `Long`) and the
  `photoDisplayName`; **never** the raw content `Uri` as identity (fragile across
  permission/provider changes).
- **Capture flow (atomic, no orphans):** CameraX captures to a temporary file in `cacheDir` →
  resize (max 1600 px, JPEG quality 80) → insert into MediaStore with `IS_PENDING = 1` →
  on "Save" publish (`IS_PENDING = 0`) and store the `_id`. Cancel/discard removes the pending item.
  Alternative: `PickVisualMedia` (system gallery, no storage permission).
- **Deletion:** deleting the fill-up record **does not** delete the photo by default (unchecked
  checkbox in the dialog). Deleting the file in the gallery does not break the record: the detail
  shows "Receipt not found in gallery" + "Attach another".
- **Viewing:** open with `ACTION_VIEW` (native system viewer, zoom/pan) — no image/maps SDK.

## Rationale

- **Public gallery** meets the expectation of "seeing the receipt outside the app" and Android's
  sharing/backup.
- **`_id` as key** is stable within MediaStore; the `content://` URI is resolved on demand.
- **`IS_PENDING` + temp in cache** avoids orphan photos when the user gives up on saving and
  avoids exposing an incomplete file.
- **Resize/quality** controls storage (long receipts) with no noticeable visual loss.

## Consequences

- **Positive:** photo accessible in the gallery; robust flow (no orphans); record remains valid even
  without media.
- **Negative / trade-offs:** depends on MediaStore (Android-specific behavior to smoke-test on S22/API 36);
  deleting the record does not garbage-collect the photo (deliberate decision, avoids accidental loss).
- **Revisit if:** a "clean up orphan photos" or in-app "private backup" feature is created — reassess
  deletion policy and storage.

## References

- `docs/data-model-decisions.md` §5
- `tasks/001-registrar-abastecimento/spec.md` (photo flow and acceptance criteria)
- ADR-0001 (offline)
