# 002 · Import several files or a whole folder

**Status:** Implemented (PR #…). Built as drawn except: the review's Import button is full
width, as in every other sheet; its folder picker has no New folder here; Unfiled isn't a drop
target (an upload can't be filed there exactly), and dropping works at every desktop size, though
folder cards and sidebar rows only take drops at Expanded, where they're drop targets; while a
folder is listed the review says "Looking through Housing…" without a running count; the
all-added snackbar keeps its wording ("29 documents added"). The SDK's `is_supported_document`
came with fyde-lab/sdk#156.

## Why

Import (and the phone's "+") opens the platform's file picker, which already lets you pick
several files at once (`rememberDocumentPicker`: `OpenMultipleDocuments` on Android,
`allowsMultipleSelection` on iOS, `isMultipleMode` on desktop). Nothing in the UI says so. And
people don't keep papers as a few loose files: they keep a `Scans/` or `Housing/` folder on
their computer or in Files, with subfolders. Today the only way to bring one in is to open each
subfolder and select its files by hand. The folder structure is lost, and the result is a pile
for automatic filing to sort out.

Two other gaps:

- **Import on a folder page ignores the folder.** `FydeSdk.uploadDocument(path)` passes only a
  path, so a file imported from *Housing* is filed anywhere in the vault
  (`../../current/screens/vault-folder-expanded.png`).
- **Files dropped on the desktop window are ignored** (noted in proposal 001's status).

This proposal makes both ways explicit: **files** (one or several) and **a folder** (its PDFs,
subfolders included). A folder gets a review step before it starts, because it's large, has a
structure and usually holds files Fyde can't add. Files go straight into the import panel
(proposal 001), as they do today.

## What changes

### `vault-folder-import-menu` · `vault-home-import-menu` (new): Import offers files or a folder

| Expanded (folder page) | Compact (home) |
|---|---|
| ![](screens/vault-folder-import-menu-expanded.png) | ![](screens/vault-home-import-menu-compact.png) |

- Import (Vault home, folder page, D1/D6's header button) and the phone's "+" circle open an
  `AppDropdownMenu` under the button, instead of the picker directly:
  - **Files…**: "One or several PDFs". Today's picker, multi-select.
  - **A folder…**: "Its PDFs, subfolders included". The platform's folder picker.
- At Expanded the items show their shortcuts (`VaultShortcuts`): ⌘O files, ⇧⌘O folder (Ctrl
  off macOS). The menu's footer says "You can also drop files and folders on the window." It
  only appears where dropping works (desktop).
- The empty states' Import ("No documents yet", "Empty folder") opens the same menu.
- **Where files go** follows where Import was opened: from the home or Unfiled, automatic
  filing across the vault (as today); from a folder page, **within that folder** (automatic
  filing among it and its subfolders: the SDK's `within_folder_id`, as a source's folder does).

Copy (English · French): Files… · Fichiers… ; "One or several PDFs" · "Un ou plusieurs PDF" ;
A folder… · Un dossier… ; "Its PDFs, subfolders included" · "Ses PDF, sous-dossiers compris" ;
"You can also drop files and folders on the window." · "Vous pouvez aussi déposer des fichiers
et des dossiers sur la fenêtre."

### `vault-import-folder-review` (new): review a folder before importing it

| Expanded | Medium | Compact |
|---|---|---|
| ![](screens/vault-import-folder-review-expanded.png) | ![](screens/vault-import-folder-review-medium.png) | ![](screens/vault-import-folder-review-compact.png) |

An `AppBottomSheet`: the centred 500dp panel at Medium/Expanded and a modal sheet at Compact.
It opens once the folder is picked or dropped.

- **Title**: "Import “Housing”" (the folder's name) and Cancel.
- **The folder**: its name and "29 PDFs in 3 folders · 41 MB". The counts only cover files
  that will be imported. Under it, the checkbox **Include its 2 subfolders** (on by default;
  hidden when the folder has none). Unticking it recounts to the folder's own files.
- **Left out**: an Info `AppNote`, "11 other files will be left out: only PDFs can be added
  (8 JPG, 3 other).", listing the most common extensions, then "other". It's shown only when
  something is left out. Hidden files and system files (`.DS_Store`, `Thumbs.db`, `desktop.ini`,
  `._*`) aren't counted or mentioned.
- **Where they go** (`AppRadio` rows in an `AppGroup`; the selected row in `sel`):
  1. **Keep its folders** (the default): "Folders with the same name are filled, not
     duplicated." A preview of the tree it will make, one `FolderFillTile` row per folder with
     its count of PDFs. A folder that already exists at that level (matched by
     `VaultFolders`' name index, ignoring case and accents) is tagged **In your vault** and gets
     the files. Any other is tagged **New folder**. New top-level folders get the usual random
     appearance. Under the tree, where it goes: "In the vault's top level" (from the home) or
     "In Housing" (from a folder page), with **Change** opening `FolderPicker` (as V9 does).
     At most 3 levels are shown; deeper ones read "+ 4 more folders".
  2. **Let Fyde file them**: "Each one goes where documents like it already are." Automatic
     filing, within the open folder when started from a folder page ("…, within Housing").
  3. **All in one folder**: "Choose the folder next." Selecting it opens `FolderPicker`
     (with New folder here). The row then reads the picked path with Change.
- **Footer**: "Files already in your vault are counted as duplicates, not added twice." and the
  primary **Import 29 files** (the count follows the checkbox). It's disabled with "No PDF in
  this folder" when there's nothing to import. At Compact the button is full width under the line.
- **While it scans** (a large folder on Android can take a few seconds): the folder row reads
  "Looking through Housing… 86 files so far" with a spinner. The options can already be chosen,
  and Import waits for the scan to finish.
- **Over the plan**: if the PDFs' total size is more than what `getUsage` says is left
  (`max_size − total_size`), a Warning note: "These files are about 41 MB and your plan has
  12 MB left. Fyde will stop adding them once it's full." Import stays enabled, and the SDK
  refuses each file that doesn't fit, as it does now.

Copy: Import “<name>” · Importer « <nom> » ; "n PDFs in m folders · size" · "n PDF dans m
dossiers · taille" ; Include its n subfolders · Inclure ses n sous-dossiers ; "n other files will
be left out: only PDFs can be added (…)" · "n autres fichiers seront laissés de côté : seuls les
PDF peuvent être ajoutés (…)" ; Where they go · Où les ranger ; Keep its folders · Garder ses
dossiers ; In your vault · Dans votre coffre ; New folder · Nouveau dossier ; Let Fyde file them ·
Laisser Fyde les ranger ; All in one folder · Tout dans un dossier ; Import n files · Importer
n fichiers.

### `vault-folder-import-drop` (new, Expanded): dropping files and folders on the window

![](screens/vault-folder-import-drop-expanded.png)

- Dragging files or folders from the system over the window outlines the content beside the
  sidebar: a 2dp dashed `primary` border on a `pwash` wash, with a card: `UploadGlyph`,
  "Drop to import into Housing" (or "into your vault" from the home), and "Files and folders ·
  only PDFs are added".
- Over a sidebar folder row the outline moves to that row (as `VaultDrag`'s drop targets do),
  and the drop imports into that folder. Over Unfiled it imports with no folder.
- **Dropping files only** sends them straight to the import panel. **Dropping one folder or
  more** opens the review sheet first, one folder at a time. Files dropped with the folders
  join the first folder's batch.
- Desktop only for now. An Android tablet accepts dropped files (`content://` URIs) but not
  folders, so it's left for later (see open questions).

### `vault-import-folder` (changed): the import panel for a folder

| Expanded | Compact |
|---|---|
| ![](screens/vault-import-folder-expanded.png) | ![](screens/vault-import-folder-compact.png) |

Proposal 001's panel, with three additions for a folder:

- **Its source above the title**: a 16dp folder glyph and "Housing folder" (`caption`,
  `textMuted`). Several imports joined into one batch read "2 folders and 3 files".
- **Rows show where a file sat**: "Energy › EDF_2025_11.pdf", the folder part in `textMuted`,
  relative to the picked folder.
- **Left out**: the counts line gains "Left out 11" (the figure in `text`: it isn't an error)
  when the review left files out, and one row, "11 files left out · Only PDFs can be added",
  with **Show** (it lists their names inline, scrolling within the panel) and dismiss.
- "Keep its folders" creates the new folders before the first upload. The current row then
  reads "Creating 1 folder…", and the uploads into each new folder wait until it has synced
  (`awaitFolderSynced`). A folder that can't be created fails its files with the SDK's wording
  and Retry.
- Everything else is as built: one file at a time, Stop / Resume, Reduce, duplicates and errors
  listed until dismissed, the snackbar when everything was added ("29 documents added to
  Housing").

## Navigation

- Import / "+" / empty states → the menu → **Files…** → the file picker → the import panel
  (unchanged); **A folder…** → the folder picker → `vault-import-folder-review` → Import → the
  import panel. Cancel, or cancelling the picker, goes back to where Import was opened.
- On review, Change ("Keep its folders") and "All in one folder" → `FolderPicker` inside the sheet
  (back returns to the review). New folder here → the new-folder form, as S9 does.
- Desktop drop → the panel (files) or the review (folders).
- `SystemBackHandler`: back closes the menu, then the sheet (as Cancel does).

## Components and tokens

- **Reused**: `AppDropdownMenu` / `AppDropdownMenuItem` (with `shortcut`), `AppBottomSheet`,
  `AppGroup`, `AppRadio`, `AppCheckbox`, `AppNote` (Info, Warning), `AppBadge` (the In your vault
  / New folder tags, as proposal 001-sources-file draws them), `FolderFillTile`, `FolderPicker`,
  `ImportPanel`, `AppButton`.
- **Changed `ImportPanel`**: an optional `source` line above the title, a `LeftOut` count tone
  (`text`), a `LeftOut` row kind (`InfoGlyph` in `textMuted`, a Show action), and a `folder`
  prefix on a row's name.
- **New `ImportDropOverlay`** (`components/feedback/`): dashed 2dp `primary` border,
  `AppShapes.card` radius, `pwash` wash at 82%, a centred `surfaceElevated` card
  (`AppShapes.dialog`, the snackbar's shadow), a 52dp `pwash` tile with `UploadGlyph`, title
  `section`, line `caption`.
- **New glyph**: `FolderUploadGlyph` (a folder with an up arrow) for the menu's "A folder…",
  inlined in the mockup until it's in `kit/icons.svg`.
- No new token.
- **App state**: `ImportQueue` gains a batch source (files or a named folder), each file's
  relative folder, a target (`within`, `exact`, or a folder to create, by relative path), and
  the left-out list. A pure `FolderImportPlan` (built from the scanned tree, `VaultFolders`
  and the chosen option, tested like `SourcesImportTest`) builds the preview and the folders to
  create. `App.kt` still makes every `FydeSdk` call.

## Platform pickers

| Platform | Files (today) | A folder | Drop |
|---|---|---|---|
| Desktop | AWT `FileDialog`, multi | AWT can't pick a directory on Linux/Windows: use the XDG portal's `FileChooser` (`directory: true`) on Linux, `JFileChooser` `DIRECTORIES_ONLY` elsewhere (or `apple.awt.fileDialogForDirectories` on macOS) | Compose's `dragAndDropTarget` (`DragData.FilesList`) |
| Android | `OpenMultipleDocuments` | `OpenDocumentTree`, walked with `DocumentsContract` | later |
| iOS | `UIDocumentPicker`, multi | `UIDocumentPicker` for `UTType.folder`, walked with `NSFileManager` inside the folder URL's security scope | later (iPad) |
| Web | stubbed | stubbed | none |

- **Copy on demand.** Android and iOS copy each picked file into the cache before uploading it,
  because the SDK needs a path. Today they copy them all at pick time. A folder of hundreds of
  files must not: the scan reads names and sizes only, and each file is copied just before its
  upload and deleted after. On iOS this means the folder's security scope stays open for the
  whole batch.
- The picker returns a tree (relative path, size), not a flat list of paths. `rememberDocumentPicker`
  gets a sibling, `rememberFolderPicker`, and the drop target hands both to the same entry point.

## SDK and server needs

- **The bridge's `upload_document` takes a folder**: `folder_id` (exact, for "All in one folder"
  and "Keep its folders") and `within_folder_id` (automatic filing within a folder, for files
  imported from a folder page). `fyde-sdk`'s `UploadRequest` already has both. Only
  `sdkBridge/rust/src/lib.rs` (`FydeClient::upload_document`) and `FydeSdk.uploadDocument`
  change.
- **Which files the SDK accepts**: the app shouldn't hard-code ".pdf" to decide what's left out.
  The bridge exposes the SDK's rule, `FydeSdk.isSupportedDocument(name)` (or the list of
  supported extensions). Today it lives only inside `upload`, which fails with
  `UnsupportedDocumentExtension`. When the SDK learns new types, the review follows on its own.
- Creating folders (`createFolder`) and waiting for them (`awaitFolderSynced`) already exist, as
  sources use them. No server change.

## Out of scope / open questions

- **Several files get no review.** Picking eight files from a folder page files them within
  it, and from the home anywhere. Should "All in one folder" also be offered for files (a
  review for any pick of more than one)? Left out to keep today's one-step import.
- **Drop on Android tablets and iPads**: files only on Android (no folders through drag and
  drop), and folders through `UIDropInteraction` on iPad. Proposed later, with the same overlay.
- **Archives** (`.zip`) aren't opened. They're left out like any other non-PDF.
- **Re-importing the same folder** later counts what's already there as duplicates. That's
  correct, but noisy. A "skip what's already in the vault" summary row instead of one row per
  duplicate could follow once the SDK can check checksums without uploading.
- **Very large folders** (thousands of files): should the review cap a batch, or warn above a
  number? No cap proposed. Stop / Resume and the queue handle it, one file at a time.
- Whether a folder import should survive the app closing (proposal 001's open question, made
  more pressing by long batches).
