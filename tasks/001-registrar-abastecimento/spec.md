# Spec — Record Fill-up (MVP)

**Status:** Draft (validated in design; ready to start implementation)
**Task:** 001-registrar-abastecimento
**Date:** 2026-05-08

## 1. Summary

Allow the driver to **record a fuel fill-up** with few fields, reliably, even offline. The
record stores the **current odometer**, **amount paid** (in the local currency),
**liters**, **date/time**, **receipt photo (NF)**, and the **gas station GPS location**.

Goal: solve the problem "I lost the receipt / don't remember the last fill-up" with the lowest
possible friction.

## 2. Goals / Non-goals

### Goals (MVP)

- Register a fill-up with 4 fields + 1 photo: **odometer (km), amount, liters, date/time** + receipt photo.
- Capture the gas station **location (GPS)** at registration time (on demand, with permission).
- List fill-ups (most recent first) and see the detail of one (including the receipt photo).
- Edit and delete a record (with confirmation).
- Work **100% offline**, data local on the device (no account, no server).
- Honest data: enough validation to prevent typing mistakes (wrong value/odometer) without
  blocking the user.

### Non-goals (now)

- Gas station price map / "where it's cheapest".
- Analytics charts, reports, or dashboards.
- Trips / route tracking / continuous GPS.
- OCR of the receipt.
- Multiple vehicles (MVP assumes 1 vehicle).
- Login, account, cloud sync, backend.
- Total spent per month beyond a simple count/sum in history (no advanced analytics).

## 3. User flow (main)

1. User opens the app → sees the **History** (list) with a "New fill-up" button.
2. Taps "New fill-up" → **Form** opens (date/time pre-filled with "now"; odometer suggested = last one).
3. Fills **odometer (km)**, **amount (local currency)**, **liters** (decimal keyboard, accepts `,` or `.`).
4. (Optional) Taps **"Take receipt photo"** → captures with the camera (CameraX) or picks from
   gallery; sees the thumbnail. The same action attempts to capture **GPS** (if permitted).
5. Taps **Save** → app validates (see §5). If there are blocking errors, marks the field and explains;
   if there are only warnings, shows a **confirmation** ("does this look right?") with the
   outlier values.
6. Saves and returns to the **History**; the new item appears at the top. Tapping an item opens the
   **Detail** (data + photo).

Alternative flows: **edit** (from detail → form pre-filled, same validations) and **delete** (from
detail, with confirmation).

## 4. UX / UI (guidelines)

- **Simple, one-screen form.** Photo is optional but has a clear spot (thumbnail/placeholder).
- **Keyboard and ergonomics:** numeric keyboard for odometer; decimal for amount/liters;
  "Next" advances between fields; "Save" visible above the keyboard (respects insets/IME —
  edge-to-edge, important on Android 16). Fields with `label` + `placeholder`.
- **Suggested odometer:** show "Last: X km" as a hint; the field can come pre-filled/editable.
- **GPS chip** (non-blocking state): `Capturing…` → `±4 m · 09:41` (tap = recapture) → `No
  location` / `Location blocked` (shortcut to Settings). Never an error that prevents saving.
- **Inline errors** (blocking) below the field; **warnings** grouped in a single confirmation
  dialog (does not bombard with multiple popups).
- **Accessibility:** sufficient contrast, touch targets >= 48dp, contentDescription on icons
  (photo, GPS, delete), clear messages.
- **Language:** UI in pt-BR (current decision); code/commits in English (see `AGENTS.md`).

## 5. Validation rules (two levels)

Implemented in the domain (`FillUpValidator`), pure/testable. Blockers prevent saving; warnings ask
for confirmation.

| ID | Level | Rule | Criterion (MVP) |
| :--- | :--- | :--- | :--- |
| VAL-01 | Block | Odometer required and > 0 | empty or `<= 0` → block |
| VAL-02 | Block | Odometer must not regress | `< max(odometerKm)` of other records → block |
| VAL-03 | Block | Amount required and > 0 | empty or `<= 0` → block |
| VAL-04 | Block | Liters required and > 0 | empty or `<= 0` → block |
| VAL-05 | Block | Date not in the future (tolerance) | > now + 5 min → block |
| VAL-06 | Confirm | Odometer equal to last | `== lastOdometer` → confirm (resupply/rounding) |
| VAL-07 | Confirm | Odometer jump too large | `> lastOdometer + 1500 km` → confirm |
| VAL-08 | Confirm | Very high amount | `> 5000.00` in the record's currency → confirm |
| VAL-09 | Confirm | Liters above plausible | `> 250 L` → confirm |
| VAL-10 | Confirm | Liters below plausible (swap) | `< 5 L` (and > 0) → confirm (amount↔liters swap) |
| VAL-11 | Confirm | Price/liter implausible | price/liter outside `[0.50, 5.00]` in local currency/L → confirm |
| VAL-12 | Confirm | Date incoherent with odometer | odometer > last but date before last fill-up's date → confirm |

Notes: VAL-02 compares with the **maximum** odometer recorded (robust against out-of-order entries).
On **edit**, exclude the record's own `id` from the comparison. Limits (1500 km, 250 L, 5.00/L)
are named constants in the domain — easy to calibrate.

## 6. Out of scope and future

- **Future (no commitment):** 1-tap "repeat last fill-up"; full-tank consumption (km/L); CSV
  export; reminder; multiple vehicles; OCR; price totalization/charts.
- **Currency/display conversion** and the local-currency rate: future decision (display calculation);
  the input value is never converted (ADR-0002).

## 7. Risks & mitigations

| Risk | Impact | Mitigation |
| :--- | :--- | :--- |
| Typo in odometer/amount/liters | Wrong history | 2-level validation (VAL-01..12) + confirmation with values |
| Photo large / storage | Storage growth | Resize/compress on save (max 1600 px, JPEG ~80) |
| `Uri`/photo permission breaks | "Lost" photo | Persist MediaStore `_id` (ADR-0003); "not found" placeholder |
| Denied/unavailable GPS | No location | Nullable fields; never blocks; "Blocked" state with Settings |
| Camera save/discard leaves orphan | Gallery trash | `IS_PENDING` + temp in `cacheDir`; discard deletes pending |
| No backup / uninstall | Data loss | Accepted in MVP (local-only); future export/backup is a parked debt |
| Date/locale formatting | Confusing display | Format with device locale; persist UTC millis |

## 8. Acceptance criteria (MVP)

- [ ] Create a fill-up with odometer, amount, liters, date/time and save it offline.
- [ ] Amount stored as `amountMinor` + `currencyCode` (CAD) without conversion; liters in `litersMilli`.
- [ ] Blocking validations (VAL-01..05) prevent saving and indicate the field; confirmations
      (VAL-06..12) ask for confirmation with the values.
- [ ] Receipt photo: capture via CameraX **or** gallery, saved in `Pictures/Abastecimento`, thumbnail
      in the form/detail; cancel/discard leaves no orphan photo.
- [ ] GPS: when permission granted, saves lat/lng/accuracy/time; when denied/unavailable, saves
      without location and shows non-blocking state; no background tracking.
- [ ] History lists records (most recent first) and opens the detail; edit and delete work (delete
      asks for confirmation; photo kept by default).
- [ ] Data persists when reopening the app (Room). No `INTERNET` permission.
- [ ] Basic tests for `FillUpValidator` (blocking + confirmation cases) pass.

## 9. References

- `docs/data-model-decisions.md` — data model decisions (source of truth)
- `docs/adr/0001-native-android-offline-no-account.md`
- `docs/adr/0002-store-amount-in-local-currency.md`
- `docs/adr/0003-receipt-photo-in-public-gallery.md`
- `AGENTS.md` — repo rules
