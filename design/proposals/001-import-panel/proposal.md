# 001 · Import panel

**Status:** Implemented (PR #…). Built as drawn except: duplicates have no Open (fyde-sdk keeps the existing document's id private, see below); files dropped onto the window aren't imported (the app has no external drop yet); at Compact the content gets no extra bottom padding for the reduced button.

## Why

Importing several files gives almost no feedback today: Import (or the phone's "+") opens the file
picker, then `App.kt` uploads the files one after the other behind a busy flag, and when the
last one is done a snackbar says how many were added. Until then the user can't see how far it
got. A failure turns into a single note ("2 of 8 files couldn't be added") that doesn't say which
files or why. A duplicate is reported as a failure, although the file is already in the vault.
Nothing can be retried or stopped. See `../../current/screens/vault-home-{compact,expanded}.png`.

This proposes a persistent **import panel**, after Immich's upload panel. It counts what has
been processed and what's left, how many files were added, how many were duplicates and how many
failed, and lists the files that need a look. It can be reduced to a round button that keeps
counting.

## What changes

### `vault-import` (new): the panel while importing

| Expanded | Medium | Compact |
|---|---|---|
| ![](screens/vault-import-expanded.png) | ![](screens/vault-import-medium.png) | ![](screens/vault-import-compact.png) |

- **Opens** as soon as files are picked or dropped, over whatever screen is open, and stays
  across destinations (Vault, Sources, Settings): the imports go on meanwhile. Expanded and
  Medium: 400dp wide, floating 32dp (24dp at Medium) from the content's bottom-right corner.
  Compact: full width less the 16dp margins, docked 16dp above the bottom bar.
- **Header**: what's left and what's done, "3 remaining · 5 of 8 processed" (`bodyEmphasis`).
  Under it, the three outcomes, "Added 3 · Duplicates 1 · Errors 1" (`caption`), each count in
  its colour: `success`, `warning`, `error`. The labels carry the meaning, so colour never does
  it alone. Then an `AppProgressBar` at processed / total.
- **Actions**: Stop (text button: the word, because a stop square beside the dash reads as
  "maximise") and Reduce (dash). Stop never asks for confirmation and never comes in `error`
  (as the Sources tab's Stop): the file in progress finishes, the ones not started are dropped,
  and the header reads "Stopped · 5 of 8 processed", with Resume importing the dropped ones.
- **List**: only the files that need something, in an `AppGroup`. A successful file isn't listed:
  it shows up in Latest arrivals and its folder once synced.
  - The file in progress: spinner, its name, "Encrypting and filing…". The SDK's `upload` is one
    call per file (read, checksum, transcribe, embed, classify, publish), so there's no
    per-file percentage.
  - **A duplicate** (`DuplicateDocument`, the file's checksum is already in the vault): the
    `warning` triangle, "Duplicate: already in your vault", **Open** (the existing document) and
    dismiss (×). It's counted under Duplicates, never under Errors, and never offered a retry:
    the vault already has the file.
  - **An error**: the `error` alert, the SDK's localized message as its line (never an exception
    text), dismiss (×), and Retry where retrying can help (network or server errors, `Io`). An
    `UnsupportedDocumentExtension` or a `DocumentTooLarge` gets no Retry.
  - More than four rows scroll inside the panel (at most half the window's height).
- **Adding while it runs**: Import, the phone's "+" or a drop adds the files to the same queue
  ("… of 11"). Files are still uploaded one at a time (one `FydeClient`).

Copy (English · French): "n remaining · i of n processed" · "n restant(s) · i traité(s) sur n";
Added · Ajoutés; Duplicates · Doublons; Errors · Erreurs; "Duplicate: already in your vault" ·
"Doublon : déjà dans votre coffre"; "Encrypting and filing…" · "Chiffrement et rangement…"; Stop ·
Arrêter; Resume · Reprendre; Open · Ouvrir; Retry · Réessayer; "Done · n of n processed" ·
"Terminé · n traité(s) sur n". The glossary rules out "doublons" for *similar* documents only. An
exact duplicate is a different thing, and gets the word.

### `vault-import-reduced` (new): reduced to a button

| Expanded | Compact |
|---|---|
| ![](screens/vault-import-reduced-expanded.png) | ![](screens/vault-import-reduced-compact.png) |

- Reduce turns the panel into a 56dp `surfaceElevated` circle in the panel's corner, holding the
  upload glyph in `primary` with a 3dp ring filling at processed / total. An `AppBadge` on its
  top-left counts the files remaining (`primary`). Tapping or clicking it opens the panel again.
- Read by screen readers as "Importing: 3 remaining, 5 of 8 processed".
- At Compact it sits over the list's bottom-right, as a FAB would: the content below gets bottom
  padding so its last row can scroll clear of it.

### `vault-import-done` (new): finished, with files to look at

| Expanded | Expanded, reduced | Compact |
|---|---|---|
| ![](screens/vault-import-done-expanded.png) | ![](screens/vault-import-done-reduced-expanded.png) | ![](screens/vault-import-done-compact.png) |

- "Done · 8 of 8 processed", the final counts, the full bar. Close (×) replaces Stop.
- **Nothing to look at** (every file added): the panel closes itself and the snackbar confirms
  it, as today ("8 documents added").
- **Duplicates or errors left**: the panel stays (reduced, if it was) until each row is dismissed
  or the panel is closed. The reduced button's ring goes, and its badge turns `error` and counts
  the rows left (duplicates and errors), "Import finished: 4 files need a look".
- Retrying a row puts it back in the queue, and the panel counts again.

## Navigation

- From Import (Vault home, folder page, D1/D6's header button), the phone's "+" circle and, at
  Expanded, files dropped onto the window. Into the panel; Open on a duplicate → that
  document's page (V6 / D2), the panel staying open.
- The panel lives in `TopLevelScaffold` (beside the snackbar host), not in a screen, so changing
  destination or crossing a size class keeps it. Logging out drops the queue (local state is
  wiped).
- `SystemBackHandler`: back reduces the open panel before anything else goes back.

## Components and tokens

- **New `ImportPanel`** (`components/feedback/`): `surfaceElevated`, `AppShapes.dialog` (10dp),
  the snackbar's M3 shadow, `space5` padding; header `bodyEmphasis` + `caption`; an
  `AppProgressBar`; an `AppGroup` of rows (`row-compact` 56dp, `space4` gaps, file name
  `bodyEmphasis`, line `caption` in `textMuted`, `warning` or `error`); `AppIconButton`s and small
  Text `AppButton`s.
- **New `ImportButton`**: a 56dp circle, `surfaceElevated`, the ring in `primary` on a `border`
  track, an `AppBadge` (`primary`, or `error` when finished) ringed in `background`.
- **New glyphs**: `UploadGlyph` (a cloud with an up arrow) and `MinimizeGlyph` (a dash), in the
  sprite's hand. They aren't in `kit/icons.svg` yet, so they're inlined in the mockup.
- No new token. Both components land in `DesignSystemScreen.kt` with the implementation.
- App state: an import queue owned by `App.kt` (per the rule that it owns every `FydeSdk` call),
  replacing `VaultContainer`'s `isUploading` / `notice` and the "n couldn't be added" note.

## SDK and server needs

- **Open on a duplicate** needs the existing document's id. fyde-sdk has it
  (`ErrorKind::DuplicateDocument(existing)`), but `FfiError` is a flat error (code and localized
  message only), so the bindings drop it. Either `upload_document` returns an
  `FfiUploadOutcome` (`Added(id)` / `Duplicate(existing_id)`) instead of failing, or the bridge
  gets a lookup by checksum. Until then the duplicate row has no Open.
- Everything else is there: `uploadDocument` per file, `FfiError`'s codes to tell a duplicate
  (`DuplicateDocument`) and retryable failures (`ServerUnreachable`, `ServerUnavailable`, `Io`)
  apart from final ones (`UnsupportedDocumentExtension`, `DocumentTooLarge`).

## Out of scope / open questions

- Sources' runs: they have their own progress (S4, the Sources tab). Should the panel also list
  documents a running source is downloading, as one queue? Left out: runs already have Stop,
  statuses and outcomes of their own.
- Immich's settings gear: there's nothing to configure about an import yet (no folder to
  import into, no concurrency), so it's left out (honest UI).
- Per-file progress: needs `upload` to report its steps (as `ProgressStep` does for runs).
- Whether the queue should survive the app closing (iOS and Android may kill it mid-import).
