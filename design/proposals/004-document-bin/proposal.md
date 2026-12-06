# 004 · Document bin

**Status:** Draft

## Why

Today, deleting a document erases it from the vault and from every device, with no way back. The
dialog says so (`../../current/screens/vault-document-delete-compact.png`): "You won't be able to
get it back." The same goes for the documents of a folder deleted with "Delete them too"
(`../../current/screens/vault-folder-delete-compact.png`), and for several similar documents
deleted at once. One wrong tap on a payslip or a tax notice loses it for good.

The SDK now has a bin (fyde-lab/sdk#160, bound in fyde-lab/application#156):
- Deleting a document moves it to the bin.
- It stays there for the account's retention: 1 to 365 days, 30 by default, the same on every
  device.
- After that, it's deleted for good.
- It can be restored, deleted for good earlier, or the whole bin emptied.

This proposal is the app's side of it.

## What changes

### Moving a document to the bin (changed `vault-document-delete`, now `vault-document-trashed`)

| Today | Proposed |
|---|---|
| ![](../../current/screens/vault-document-delete-compact.png) | ![](screens/vault-document-trashed-compact.png) |
| ![](../../current/screens/vault-document-delete-expanded.png) | ![](screens/vault-document-trashed-expanded.png) |

**Where.** Every place that deletes a document now moves it to the bin, through
`FydeSdk.trashDocument`:
- V8's sheet
- D2's button, "…" menu and right-click
- ⌘⌫ / Delete
- the similar documents' `SelectionBar`

**No confirmation dialog.** Moving to the bin can be undone, so V10/D2c are no longer shown for
it. A dialog would only teach people to click through the one that matters: deleting for good.

**The snackbar.** The document closes, and a snackbar reads "“EDF bill March 2026” moved to the
bin", with **Undo** (`FydeSdk.restoreDocument`). For several documents it reads "3 documents
moved to the bin", and Undo restores them all.

**Labels.** "Delete" becomes **Move to bin**: on V8's sheet, D2's menu and the `SelectionBar`.
The shortcut keeps its keys.

**Sidebar.** At Expanded, the Bin row's count goes up as the document syncs.

### Deleting a folder with its documents (`vault-folder-delete`, changed)

| Today | Proposed |
|---|---|
| ![](../../current/screens/vault-folder-delete-compact.png) | ![](screens/vault-folder-delete-compact.png) |

- The second choice, "Delete them too / Deleted from all your devices.", becomes **Move them to
  the bin** / "Erased for good after 30 days."
- The figure is the account's retention, not always 30.
- The SDK already trashes a deleted folder's documents. The subfolders are still deleted, since
  folders have no bin.

### The way to the bin (`vault-home`, changed)

| Expanded (sidebar) | Compact and Medium (end of the home) |
|---|---|
| ![](screens/vault-home-expanded.png) | ![](screens/vault-home-end-compact.png) |

**At Expanded,** a **Bin** row sits in the sidebar's bottom group, above Sources: `TrashGlyph`,
with the count of documents in the bin.
- It shows only while the bin holds documents, as Unfiled does at the top.
- It's selected while the bin is open.

**At Compact and Medium** (the rail has no room for it), the home ends with a one-row `AppGroup`
below Latest arrivals: **Bin** · "4 documents", with a neutral `TrashGlyph` tile and a chevron.
- It's hidden while the bin is empty.

### `vault-bin` (new): the bin

| Compact | Expanded |
|---|---|
| ![](screens/vault-bin-compact.png) | ![](screens/vault-bin-expanded.png) |

A vault page (`VaultPage.Bin`):
- At Compact, under a page bar titled Bin.
- At Medium, the same single column.
- At Expanded, it fills the content beside the sidebar.

**Intro.** "Documents stay here 30 days, then they're erased for good from all your devices."
The figure is the retention. Then the **Change** link, which opens the retention picker below.
At Compact the link reads "Keep them 30 days · Change".

**The list.** One row per document, most recently moved first, newest at the top:
- The tile shows the folder's colour and glyph (Unfiled's tile when it has none).
- The row shows the title.
- The time left: "28 days left", "Erased tomorrow", "Erased today". It's in `warning` from 2 days
  left, and computed from the SDK's `deletedAt`, never by the app re-applying the retention.
- At Expanded the caption also gives the folder path and the day it was moved ("moved here
  Mar 14"), and the time left sits in `data` type before the buttons.

**Row actions.**
- **Restore** (`FydeSdk.restoreDocument`). The row leaves once the event syncs, with a snackbar:
  "“EDF bill March 2026” restored to Housing › Energy". A document whose folder has been
  deleted meanwhile is restored to Unfiled; the SDK's resolver already does this.
- **Delete for good** confirms first with today's V10/D2c dialog. Its title becomes "Delete for
  good?" and its copy stays: "…will be erased from your vault and your 2 devices. You won't be
  able to get it back." It then calls `FydeSdk.deleteDocumentPermanently`.
  - At Expanded it's an error text button on the row.
  - At Compact it's in the row's "…" menu, which also holds Restore.
- A row doesn't open the document: documents in the bin aren't searchable or browsable, and the
  page is for deciding what to keep. (Open question below.)

**Empty bin.** An outlined destructive button:
- At Expanded, at the top right where Import sits on the home.
- At Compact, full width below the list.

**When the bin is empty** (`vault-bin-empty`), the page shows the empty state: "The bin is empty"
/ "Documents you delete wait here 30 days before they're erased for good." This is reached after
emptying it or restoring the last one; otherwise the way in is hidden.

![](screens/vault-bin-empty-compact.png)

### `vault-bin-clear` (new): emptying the bin

| Compact | Expanded |
|---|---|
| ![](screens/vault-bin-clear-compact.png) | ![](screens/vault-bin-clear-expanded.png) |

- A destructive `AppDialog`, shaped like V10/D2c: **Empty the bin?** / "Its 4 documents will be
  erased from your vault and your 2 devices. You won't be able to get them back." / **Empty bin**
  · Cancel.
- It calls `FydeSdk.emptyBin`, stays busy until that's done, then shows a snackbar: "4 documents
  erased".
- A failure keeps the dialog open with the SDK's wording in its note, as V10's does.

### `vault-bin-retention` (new): how long documents stay

| Compact (shortened) | Expanded |
|---|---|
| ![](screens/vault-bin-retention-compact.png) | ![](screens/vault-bin-retention-expanded.png) |

A sheet at Compact, a centred panel wider.

**Copy.** **Keep deleted documents for**, then "On all your devices. Documents already in the bin
count from the day they were moved there."

**Choices.** A radio group of 7 days · 30 days (Default) · 90 days · 1 year. The SDK accepts any
value from 1 to 365; the app offers these four.
- If the account holds another value (set elsewhere, e.g. over MCP), it shows as a fifth,
  selected choice, "45 days".

**Button.** **Keep 7 days** (the picked value). It's disabled on the current value and calls
`FydeSdk.setBinRetention`.

**Shortening the retention** past documents already in the bin shows an `AppNote` Warning: "2
documents have been in the bin longer than 7 days: they'll be erased for good now." This is
counted from the listed documents' `trashedAt`. The SDK's purge job erases them once the change
has synced.

**Where else.** Reached only from the bin page: the retention matters only to someone looking at
the bin. Settings doesn't repeat it.

## Navigation

Against `../../current/design-system.md` § Navigation › Vault:

- **Ways in:**
  - At Expanded: the sidebar's Bin row.
  - At Compact/Medium: the home's Bin row.
  - Both are hidden while the bin is empty.
- **Leaving:** back returns to the home, or at Expanded wherever the sidebar goes. The system
  back gesture does the same, through `AppPageBar`.
- **Change** → `vault-bin-retention` → back to the bin.
- **Empty bin** → `vault-bin-clear` → the bin, empty.
- **Delete for good** → V10/D2c → the bin.
- **Snackbars:**
  - The trashed-document snackbar's Undo restores and stays on the page the user is on.
  - Restore's snackbar has no action.

## Components and tokens

- **Reused as they are:**
  - `AppPageBar`, `AppGroup`/`AppGroupRow`, the document row's folder tile
  - `AppButton` (outlined destructive, text)
  - `AppDialog` (destructive), `AppSheet`, the radio group of D9's folder deletion
  - `AppNote` Warning, `AppSnackbarHost` with an action
  - the sidebar row, the empty state
- **Glyphs:** `TrashGlyph` exists. No new glyph or token.

## SDK and server needs

None. Everything is in fyde-sdk (merged) and the bindings (#156):
- `trashDocument`, `restoreDocument`
- `listBin` (`FfiTrashedDocument`: metadata, `trashedAt`, `deletedAt`)
- `deleteDocumentPermanently`, `emptyBin`
- `binRetention`, `setBinRetention`
- `FfiEventType`'s `DocumentTrashed`, `DocumentRestored`, `BinRetentionChanged`, which reload the
  bin and the sidebar like any changelog event

The server isn't involved: deleting for good never frees the server's copy of the upload.

## Out of scope / open questions

- **Opening a document from the bin** (read-only, to check what it is before restoring).
  `listBin` returns its metadata, but the document page's reads (thumbnail, similar documents)
  would need checking against a trashed document. Proposed: no, for now.
- **Selecting several documents in the bin** to restore or delete them for good. Not now; Empty
  bin covers the common case.
- **A Settings row for the retention.** It's an account setting like others in Settings, but it's
  only meaningful from the bin. Proposed: the bin only.
- **The MCP page's copy**: "Move to bin" is already the only destructive tool. Nothing to change.
- **French:**
  - Corbeille, Placer dans la corbeille
  - « … » placé dans la corbeille · Annuler
  - Restaurer, Supprimer définitivement
  - Vider la corbeille, Vider la corbeille ?
  - Conserver les documents supprimés pendant
  - 7 jours · 30 jours · 90 jours · 1 an
  - Encore 28 jours, Effacé demain
