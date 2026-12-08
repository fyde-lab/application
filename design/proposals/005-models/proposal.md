# 005 · Models: pick the OCR writing systems and the document-details model

**Status:** Draft

## Why

Everything Fyde reads, it reads on the device, with models the SDK downloads once
(`fyde-sdk`'s `tools::models`). Today those models are fixed and invisible:

- **OCR** runs PP-OCRv5 mobile with the **Latin** recognition model only
  (`documents/transcript/ocr.rs`, `LATIN_PP_OCRV5_MOBILE_REC`). A scanned page in Chinese, Korean,
  Russian or Arabic is detected but not read, so its text can't be searched. Fyde means to go
  international; that starts with reading other scripts.
- **Document details** (issuer, amount, dates, reference: the pass, the Informations rows and the
  facets) come from **GLiNER-X small**. It's quick, but it often gets amounts wrong, which is the
  detail people check first on an invoice. A small local LLM with a constrained JSON output reads
  totals much better, at the cost of space, memory and speed, which a computer can afford and a
  phone often can't.

There's no screen today where any of this shows. Settings (`../../current/screens/settings-menu-*.png`)
gets one row and one page, **Models**, where each device picks what it downloads.

## What changes

### `settings-menu` (changed): Models

| Today | Proposed |
|---|---|
| ![](../../current/screens/settings-menu-expanded.png) | ![](screens/settings-menu-expanded.png) |
| ![](../../current/screens/settings-menu-compact.png) | ![](screens/settings-menu-compact.png) |

- A row **Models** after Appearance and language (before AI assistants on desktop), glyph
  `i-sparkle`, its value the document-details tier in use on this device (**Fast**, **Balanced**,
  **Best**), or **Downloading…** while one is.
- Every platform with the SDK (desktop, Android, iOS). Not on Web, which has no SDK.

### `settings-models` (new)

| Expanded (a computer) | Compact (a phone) |
|---|---|
| ![](screens/settings-models-expanded.png) | ![](screens/settings-models-compact.png) |

Title **Models**. Intro: "Fyde reads your documents on this computer, with models it downloads
once. Nothing you scan or fetch leaves your devices to be read. Each device picks its own: larger
models read better, but take more space and memory." ("on this phone" on a phone.)

**Text in scans and photos**, "Tick the writing systems your documents use. Pages in another one
are kept, but their text can't be searched."

- One `AppCheckbox` row per PP-OCRv5 recognition model: its name, the main languages it covers
  (caption, truncated), its **cost line** (below) and **Installed** once on the device.
  - Latin · Chinese and Japanese (PP-OCRv5's base recognizer: simplified and traditional Chinese,
    Japanese, English) · Korean · Cyrillic · Arabic, then **Show N more** for Devanagari, Greek,
    Thai, Tamil, Telugu.
  - Ticking one downloads it at once; unticking removes it. The detection model is shared and
    never listed.
  - **Latin is ticked on a new device**, plus the script of the app's language if it isn't Latin.
    The last ticked row can't be unticked (its checkbox reads as disabled, with "Fyde needs at
    least one" as its help).
- Sizes in the mockups are indicative; the real ones come from the SDK's pinned `Model.size`.

**Document details**, "What reads the issuer, amount, dates and reference of each document, for its
pass and your searches."

- A radio group of three tiers, each with its model's name as a caption, one line on what it's
  good at, its size and, while it's on the device, **Installed** / **In use**:
  - **Fast** · GLiNER-X small (today's model). "Quick on any device. Finds issuers and dates;
    often misses amounts." 190 MB, memory 400 MB, CPU Low.
  - **Balanced** · Qwen3 1.7B (ONNX, 4-bit). "Reads totals, VAT and due dates reliably on most
    invoices." 1.2 GB, memory 2 GB, CPU Medium.
  - **Best** · Qwen3 4B (ONNX, 4-bit). "Handles discounts, deposits and several totals." 2.6 GB,
    memory 4 GB, CPU High.
- The tier the device can comfortably run is tagged **Recommended for this computer / phone**
  and is the default for a new device: Best on a computer with 16 GB of RAM or more, Balanced on
  a phone with 6 GB or more, Fast otherwise.
- Qwen3 is multilingual (Chinese included), so the same tiers serve every language Fyde supports.
  Tiers, not model names, are what the user picks: the model behind a tier can change in a later
  release without changing the page.
- Footer: "Models on this computer: 3.9 GB" · **Remove unused models** (removes installed tiers not
  in use).

### Every model's cost line

Each model, OCR script or document-details tier, shows the same three figures, so they compare at
a glance: beside the row at Medium and Expanded, under its caption at Compact.

- **Disk**: the download glyph and its size on disk (`data` type): "1.2 GB".
- **Memory**: the RAM it takes while it runs: "Memory 2 GB". In `warning` when it's more than the
  device can spare (see `settings-models-details`).
- **CPU**: a generic three-step demand, never a benchmark: a three-bar meter and **Low**,
  **Medium** or **High** (the third bar in `warning` for High). It stands for how hard the model
  works the processor, and so how long it takes per document and how much battery it uses.
  The levels are the SDK's, set per model from its size and measured runs, not computed on the
  device.

### `settings-models-downloading` (new): changing tier

![](screens/settings-models-downloading-expanded.png)

- Picking a tier not on the device starts its download: the row shows a progress bar,
  "1.1 of 2.6 GB" and **Cancel**, and "Downloading… Balanced keeps reading new documents until it's
  ready." The previous tier stays **In use** until then; nothing waits on the download.
- A writing system being downloaded shows the same bar and Cancel in its row.
- A failed download keeps the previous tier, with an error note under the group (the SDK's
  wording) and **Retry**.

### `settings-models-ready` (new): re-reading what's there

![](screens/settings-models-ready-expanded.png)

- Once a new tier is in use, a success note: "**Best is ready** and reads every new document.
  Re-read the 42 already in your vault too? About 20 minutes, in the background; details you edited
  stay." **Re-read 42 documents** · **Not now**.
- The same note after ticking a writing system: "Re-read the scanned pages Fyde couldn't read?"
  with the count of pages the SDK left unread.
- Re-reading is a background job like thumbnails: the page can be left; the menu row reads
  **Re-reading 12 of 42** meanwhile.

### `settings-models-details` (new): a tier too big for the device

![](screens/settings-models-details-compact.png)

- A tier needing more memory than the device has stays pickable but dimmed, with a `warning`
  caption: "More than this phone can spare: slow, and it may stop when other apps run.", and its
  Memory figure in `warning`.
  Picking it asks first in an `AppDialog` (not drawn).
- Help under the group: "Each device keeps its own choice: your computer can use Best while this
  phone stays on Balanced."
- **Downloads** (phones only): **Download on Wi-Fi only**, on by default.

## Navigation

Against `../../current/design-system.md` § Navigation › Settings: `settings-menu` → Models →
`settings-models`. It opens beside the menu at Medium and Expanded (Medium is laid out like
Expanded's page, not drawn) and pushes at Compact, like every Settings page.

## Components and tokens

Reused as they are: `AppGroup`/`AppGroupRow`, `AppCheckbox`, `AppSwitch`, `AppBadge` (neutral for
Installed, primary for In use and Recommended), `AppNote` (success, error), `AppDialog`, the text
link. New: a radio row (`AppRadio`, the Material radio in `primary`) and a thin progress bar
(4 dp, `primary` on `border`), both drawn from existing tokens. No new token.

## SDK and server needs

All on-device; the server isn't involved.

- **A model catalogue**: the OCR recognition models per script (each with its dictionary, which
  today is embedded for Latin only) and the document-details tiers, with disk size, memory needed, a CPU demand level
  (low, medium, high) and whether each is on the device.
- **Choosing them per device**: the ticked scripts and the tier, kept with the device's settings
  (`Client::settings`), and the OCR pipeline built with the ticked recognizers (picking one per
  page, e.g. by running each on the first lines or by the document's detected language).
- **Downloads with progress and cancel** through `ModelStore`, and removing a model.
- **An LLM extraction backend** next to GLiNER: Qwen3 1.7B / 4B in ONNX (ONNX Runtime GenAI) with a
  JSON schema for the details, plus rule checks (total = net + VAT) before keeping an amount.
- **A re-read job** over the vault's documents (or their unread pages), as a background job with
  progress, never overwriting a detail the user edited.
- **Device facts**: total RAM, to recommend a tier.

## Out of scope / open questions

- Should OCR scripts be picked automatically from the documents (suggest Korean once Fyde finds
  pages it can't read), rather than ticked up front?
- More tiers or a free list (Phi-4-mini, Gemma 3, any ONNX model) for advanced users.
- The on-device assistant on the roadmap will likely need its own model choice; it could join this
  page later.
- Exact model sizes, memory figures, CPU levels and re-read durations are to be measured.
