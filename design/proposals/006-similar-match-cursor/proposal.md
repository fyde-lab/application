# 006 · Similar documents: a minimum match

**Status:** Implemented (fyde-lab/application#PR_NUMBER)

## Why

The similar page (V16, D11) lists every document the SDK finds down to its floor (25%), with no
box ticked (`../../current/screens/vault-similar-compact.png`). What people do there is clean up
near-duplicates: the same bill uploaded twice, a payslip fetched by two sources. Those sit at the
top, above 85–90%, and the rest of the list (a payment schedule at 62%, a water bill at 41%) is
noise for that job. Today they have to tick each close one by hand, and **Select all** also takes
the noise, which a Move or Delete then carries along.

This proposal adds a cursor setting the minimum match. Only documents at or above it are
listed, and all of them start ticked, so the usual clean-up is one move of the cursor, then Move
or Delete.

## What changes

### `vault-similar` (changed): the page as it opens

| Today | Proposed |
|---|---|
| ![](../../current/screens/vault-similar-compact.png) | ![](screens/vault-similar-compact.png) |
| ![](../../current/screens/vault-similar-medium.png) | ![](screens/vault-similar-medium.png) |

**The cursor.** Between the starting document and the list, an `AppGroup` holds:
- **Minimum match**, with the value at its end in `data`, coloured `primary` ("85%").
- An `AppSlider` (new) from **25%** to **100%** in steps of 5%. 25% is the SDK's floor
  (`DEFAULT_SIMILAR_MIN_CONFIDENCE`), so the left end shows what the page shows today.
- Its two ends, "25%" and "100%", in `micro`, muted.

**At 85% by default.** The page always opens at 85%. The value isn't saved: the next similar
page starts at 85% again.

**Only what matches is listed.** The SDK is asked for the similar documents *at that match or
more* (`FydeSdk.similarDocuments`' new minimum, see below). The app never filters the list
itself. The section title counts what's listed ("3 documents").

**All listed are ticked.** When the page opens, every listed document is ticked, so the
selection bar shows at once ("3 selected", Move, Delete). The section's action reads
**Deselect all**.
- The starting document ("This document") is *not* ticked: deleting the document you came from
  should be a choice, never the default. It can still be ticked by hand, or with Select all.

### `vault-similar-raised` (new): moving the cursor

| 95% |
|---|
| ![](screens/vault-similar-raised-compact.png) |

- While dragging, the value follows the thumb ("95%") and the thumb shows its pressed halo; the
  list doesn't change yet.
- On release (or on each step with the arrow keys), the SDK is asked again at the new value. The
  previous list stays until it answers: no skeleton flash.
- When the answer comes, **the ticks are reset to every listed document**, as on opening. In the
  example, 95% leaves the two bills at 99% and 96%, both ticked: "2 selected".
- Lowering the cursor works the same way: the documents that come back are listed and ticked.

### `vault-similar-unticked` (new): unticking by hand

| One unticked |
|---|
| ![](screens/vault-similar-unticked-compact.png) |

- Unticking works as today, with a row's checkbox; "2 selected" follows.
- The action reads **Select all** once one isn't ticked, and ticks them all again.
- Hand ticks last until the cursor moves: moving it starts again from every listed document.
- A list re-read on a changelog event (a document deleted elsewhere) keeps the ticks: only
  documents that are gone drop out, as today.

**Tapping a row opens it, at every size.** Today, below Expanded, once something is ticked,
tapping a row ticks it. With every row ticked from the start, that would leave no way to open a
document from the list. So the row opens the document (as at Expanded), and the checkbox alone
ticks.

### `vault-similar-none` (new): nothing at that match

| 100% |
|---|
| ![](screens/vault-similar-none-compact.png) |

- When nothing is at the cursor's value or more: the empty state with `SlidersGlyph`, **Nothing
  at 100%**, "No other document is that close to this one. Lower the minimum match to see more."
- The cursor stays, so it can be lowered right there. No selection bar unless the starting
  document is ticked.
- Today's "No similar documents" state stays for when the SDK finds nothing even at 25%.

### `vault-similar-beside` (changed): D11 at Expanded

| Today | Proposed |
|---|---|
| ![](../../current/screens/vault-similar-beside-expanded.png) | ![](screens/vault-similar-beside-expanded.png) |

- The same cursor at the top of D2's list column, the selection bar stacked at the column's foot
  as today. Rows open beside, as today.

### Copy

| English | French |
|---|---|
| Minimum match | Ressemblance minimale |
| Minimum match, 85% (screen readers) | Ressemblance minimale, 85 % |
| Nothing at 95% | Rien à 95 % |
| No other document is that close to this one. Lower the minimum match to see more. | Aucun autre document n'est aussi proche de celui-ci. Baissez la ressemblance minimale pour en voir plus. |

## Navigation

Unchanged: V6c / D2's **See all** opens the page, back returns where it was opened from. The
cursor's value lives in the page (`VaultPage.Similar`), so opening a document from the list and
coming back keeps it, and the ticks.

## Components and tokens

- **New `AppSlider`** (`components/form/`): a 4dp track, the active part `primary` and the rest
  `highest` (`surfaceContainerHighest`); a 20dp `primary` thumb ringed with `surface`, a 12dp
  `primary` halo at 16% while pressed; 48dp touch height. Discrete steps, no tick marks. Arrow
  keys move it a step.
- `AppGroup`, `SectionTitleWithAction`, `DocumentRow` with its checkbox, `SimilarityBadge`,
  `SelectionBar`, `AppEmptyState` and `SlidersGlyph` reused as they are.
- No new token.

## SDK and server needs

- **Nothing in `fyde-sdk`**: `DocumentsService::similar(id, min_confidence, limit)` already takes
  a minimum.
- **The bindings**: `FydeClient::similar_documents` passes `DEFAULT_SIMILAR_MIN_CONFIDENCE`
  today; it takes `min_confidence` instead. They also export the SDK's floor, so the cursor's left
  end comes from the SDK, not from a number written in the app.
- The page keeps asking for at most 50 documents.

## Out of scope / open questions

- The document's own section (V6c, D2: the three closest) is unchanged: it stays at the SDK's
  floor, so it can show a 62% document the page then leaves out at 85%. Should it follow 85%
  too, and hide when nothing reaches it?
- The value isn't remembered between pages or devices. If people keep moving it to the same
  place, it could become a setting.
- Steps of 5% keep the cursor easy to set on a phone; finer steps would need a field.
