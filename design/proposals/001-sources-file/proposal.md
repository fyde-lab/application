# 001 · Sources file: export your sources, import them into a new vault

**Status:** Draft

## Why

Setting up sources is the slowest part of creating a vault: one connect form per account
(`../../current/screens/connect-source-expanded.png`), its credentials typed again, a folder
picked or created for each (`connect-source-folder-new`). Someone who already did it once has
nothing to start from:

- moving to a new account (a second household vault, a fresh start after a lost password with no
  recovery kit);
- setting up a partner's vault with the same providers and the same folder layout;
- keeping a backup of how their sources are set up.

Today there's no way to take a vault's sources out of it, and onboarding's sources step
(`../../current/screens/onboarding-sources-compact.png`) only offers picking them one by one.

## What changes

A **sources file** holds the setup of some or all of a vault's source accounts: for each one the
source (script id), its account name, its parameters (credentials, the passwords optional), and
where it files (Automatic filing, or its folder as a path of names with the top-level folder's
colour and icon). No documents, no run history. It's encrypted on the device with a password
chosen for that file, never the Fyde password, and it never goes through the server.

It's **exported** from Settings and **imported** during vault creation (with the same import
offered from Sources, since that's where existing folders come into play).

### `onboarding-sources` (changed)

| Today | Proposed |
|---|---|
| ![](../../current/screens/onboarding-sources-compact.png) | ![](screens/onboarding-sources-compact.png) |
| ![](../../current/screens/onboarding-sources-expanded.png) | ![](screens/onboarding-sources-expanded.png) |

- A row **Import a sources file** between the intro and the plan counter, outlined in `primary`
  so it reads as the other way through this step, not as one more source. Subtitle "Exported
  from another Fyde vault" (Compact), "Set up the sources you exported from another Fyde vault,
  with their folders" (wider). It opens the platform's file picker (the same
  `rememberDocumentPicker` path as Import in the vault), filtered to `.fydesources`.
- Ticking sources, Skip and "Connect n sources" are unchanged. Ticks made before opening the
  import are kept if the user comes back.

### `onboarding-import-unlock` (new), `onboarding-import-unlock-error` (new state)

| Compact | Expanded | Wrong password |
|---|---|---|
| ![](screens/onboarding-import-unlock-compact.png) | ![](screens/onboarding-import-unlock-expanded.png) | ![](screens/onboarding-import-unlock-error-compact.png) |

- "Open your sources file", "It was locked with its own password when it was exported."
- **File**: the picked file's name and size, with **Change** (the picker again).
- **File password** (focused, with its eye): "The one chosen for this file, not your Fyde
  password."
- Info note: "Opened on this device (computer): neither the file nor its password is sent
  anywhere."
- **Open the file** (Enter submits). While the key is derived it's busy ("Opening…", as
  sign-in's DO2b): the key derivation is deliberately slow.
- A wrong password empties and refocuses the field under the error note "This password doesn't
  open this file. Check it, or ask whoever exported it." (drawn at Compact; wider it's the same
  note in the 440dp column). A file that isn't a sources file, or one written by a newer Fyde,
  stays here with the SDK's wording ("This isn't a Fyde sources file." / "This file was made by
  a newer version of Fyde: update the app to open it.").
- Back returns to the picker with its ticks.

### `onboarding-import-review` (new)

| Compact | Expanded |
|---|---|
| ![](screens/onboarding-import-review-compact.png) | ![](screens/onboarding-import-review-expanded.png) |

- "Review the import", "6 accounts in <file>. Untick what you don't want in this vault."
- The plan counter (`AppPlanQuota`) counting **sources, not accounts**, as everywhere: the two
  Ameli accounts take one slot. The ticks start as many accounts as fit the plan, in the file's
  order; at the limit unticked accounts of a new source dim and can't be ticked until one is
  unticked (the same rule as the picker's limit, design-system § Plan quota). A further account
  of a source already ticked is never dimmed: it takes no slot.
- **Accounts**, one row each: checkbox, the source's tile, "Source · Account name" (the account
  part only when the file holds several accounts of that source), the identifier it signs in
  with (wider only: it's what tells two accounts apart), and where it will file: the folder's
  tile and path with a **New folder** tag (`AppBadge` Primary) when that folder doesn't exist
  yet, **In your vault** (`AppBadge` Neutral) when it does, or Automatic filing on its sparkle
  tile. "Deselect all" / "Select all" above the list.
- Rows that can't be imported, dimmed and never tickable, with the reason as their subtitle:
  "No longer offered by Fyde" (the script isn't in `listPublicScripts` any more), "Already in
  your sources" (see below). Unticked accounts show no tag: nothing is created for them.
- One line (Compact, above the button) or info note (wider) lists the folders that will be
  created, top-level ones in bold, "with the colours and icons they had", and says that folders
  already in the vault are used as they are.
- **Import n accounts** (Cancel beside it wider; back at Compact). It's disabled with nothing
  ticked.

#### How folders are matched

For each ticked account with a folder, the path is walked from the top of the vault:

1. At each level, a folder of the same name **ignoring case and accents** (the rule
   `VaultFolders` already indexes by, and the name-clash rule uses) is that level's folder; it's
   used as it is, keeping its own colour and icon.
2. The first level with no match, and everything under it, is **created**: a top-level folder
   with the colour and icon the file carries, a subfolder under its parent (taking its colour,
   as any subfolder).
3. Two accounts filing into the same new folder (or sharing a new parent) create it once.
4. Folders are created first, as `createFolder` changelog events; each install then waits for
   its folder to sync (`awaitFolderSynced`, as the connect form does today).

In onboarding the vault has no folder yet, so every folder is new (drawn). From Sources the vault
has its own (see `sources-tab-import-review`).

#### Already in your sources

An account whose source and identifier (the first non-secret parameter, the one the SDK labels an
account by) match an installation already in this vault isn't imported again: two installations
signing in to the same account would each sign in once a day. During onboarding that can't
happen; from Sources it's the common case when importing a file into the vault it came from.

#### Without passwords

A file exported without passwords holds everything but the secret parameters. Its rows read
"Password to enter" (`AppBadge` Warning) instead of the folder tag, and **Import** goes through
the existing connect step (`connect-source`) for each of them in turn, with the fields and File
into already filled from the file and only the password empty, as "SOURCE 1 OF 4". The folders
are created before that queue starts, so File into shows them.

### `onboarding-import-done` (new): the run question

| Compact | Expanded |
|---|---|
| ![](screens/onboarding-import-done-compact.png) | ![](screens/onboarding-import-done-expanded.png) |

- "4 accounts imported", "Your sources and their 5 folders are set up in this vault.", one row per
  account with its folder and "Imported" (`SourceStatus` up-to-date colours, check glyph).
- The question, in a card: **"Fetch their documents now?"** "All 4 accounts sign in to their
  sites from this device, side by side. Some may send you a code by SMS or e-mail: stay nearby
  for a few minutes."
  - **Fetch from all 4 now** (filled): runs every imported account at once
    (`ScraperRuns.runOnceInstalled` per installation, as the connect step does for one) and
    opens `onboarding-import-fetching`.
  - **Later**: to the vault. Nothing runs; each account starts from Sources with Run now. Wider,
    a caption under the card says so. (There's no scheduled run in fyde-sdk to promise.)
- The brand panel's list under Your sources shows each imported account as done.
- An account the SDK refused (`installScript` failing: the plan limit reached meanwhile, the
  server unreachable) shows its row in `error` with the SDK's wording and **Retry**, and isn't
  counted in the title ("3 of 4 accounts imported"); the others are kept. Folders already created
  stay.

### `onboarding-import-fetching` (new)

| Compact | Expanded |
|---|---|
| ![](screens/onboarding-import-fetching-compact.png) | ![](screens/onboarding-import-fetching-expanded.png) |

- "Fetching your documents", "4 accounts at once. They keep going if you continue."
- One row per account with its live `SourceStatus` ("Fetching… 3 / 10", "Signing in…", "Up to
  date · 12 documents", or a failure with the SDK's reason). An account waiting for a code is
  tinted `warning` with **Enter the code** (Compact: Enter), opening the existing question
  dialog; when two ask at once, they're answered one at a time, in the order they asked.
- Info note: "A source that needs a code asks here, one at a time." (wider: "…Once you continue,
  Fyde tells you while it's open.")
- **Continue to the vault** never stops a run: like the single-source step's Next source, they
  carry on and show in Sources. The brand panel lists each account's state ("fetching", "needs a
  code", "fetched", "signing in").
- No per-run stepper here: with several accounts, one line each is what fits; the stepper stays
  on the single-source step and in Sources' detail.

### `sources-tab-import-review` (new): importing into a vault that has folders

![](screens/sources-tab-import-review-expanded.png)

- From Sources, the catalogue (`sources-tab-catalogue`) gets the same **Import a sources file**
  row above All sources (not drawn: the row as on `onboarding-sources`). It leads through the
  same unlock and review pages, inside the tab (in the table's place at Expanded, beside the
  panel, as connecting does), then the same done question and fetching rows, ending on Sources.
- Drawn with a file exported from another vault: EDF · Country house (a further EDF account,
  taking no slot) files into Housing › Country house, where **Housing is in the vault and Country
  house is new**; Impôts files into Taxes, **in your vault**; Free is past the plan's limit;
  Ameli · Marie is **already in your sources**; Pajemploi is no longer offered. The note: "1
  folder will be created: Country house, in your Housing folder. Housing and Taxes are already in
  your vault: they're used as they are."

### `settings-menu` (changed), `settings-export-sources` (new)

| Today | Proposed |
|---|---|
| ![](../../current/screens/settings-menu-compact.png) | ![](screens/settings-menu-compact.png) |

| Compact | Expanded |
|---|---|
| ![](screens/settings-export-sources-compact.png) | ![](screens/settings-export-sources-expanded.png) |

- The Settings menu gets **Export my sources** in its own group above Log out (it's about the
  user's data, not a preference), with the download glyph and the number of accounts ("4
  accounts"). It's hidden while the vault has no source. It pushes at Compact and opens beside
  the menu at Medium and Expanded, like every Settings page.
- The page:
  - "One encrypted file with your sources: each account, its credentials and the folder it files
    into (wider: …with that folder's colour and icon). Import it when you create another vault.
    No documents are in it."
  - **Accounts**: every installation, all ticked, with "Deselect all"; each row shows where it
    files (wider: and its identifier).
  - **Include passwords** (`AppSwitch`, on): "Off: the file keeps usernames and folders, and the
    import asks for each password again."
  - **File password**: "New password for this file" with the strength meter from the SDK's
    `analyzePassword` (a weak one can't be submitted, as Change password), and "Confirm it".
  - Warning note: "**Anyone with this file and its password can sign in to these sites as you.**
    Choose a password you don't use elsewhere: Fyde can't recover it." (Shown only with Include
    passwords on; off, an info note says the file holds usernames, not passwords.)
  - **Export n accounts** (pinned at Compact): the SDK writes the encrypted file, then the
    platform's save dialog (`rememberDocumentSaver`, as the recovery kit's PDF) proposes
    `fyde-sources-<yyyy-mm-dd>.fydesources`. A snackbar confirms "Sources file saved · 4
    accounts"; the page goes back to the menu and both password fields are cleared. Cancelling
    the save dialog keeps the page as it was.
- Android keeps the page out of screenshots (`ScreenshotGuard`), as the recovery kit does.

### Medium

Not drawn, as no layout is new: the onboarding pages sit in the 440dp (unlock) or 600dp (review,
done, fetching) column under the 96dp brand band; the Sources review fills the tab beside the
rail; the export page opens beside the Settings list pane.

## Navigation

Against `../../current/design-system.md` § Navigation:

- **Vault creation**: `onboarding-sources` → Import a sources file → file picker →
  `onboarding-import-unlock` (back: the picker) → `onboarding-import-review` (back: unlock) →
  Import → `onboarding-import-done` (or, for a file without passwords, `connect-source` for each
  account in turn, then done) → Fetch now → `onboarding-import-fetching` → Continue → Vault; or
  Later → Vault. Importing ends vault creation: to add more sources, Sources.
- **Sources**: `sources-tab-catalogue` → Import a sources file → the same unlock and review
  (`sources-tab-import-review`), done and fetching pages inside the tab → Sources.
- **Settings**: menu → Export my sources (`settings-export-sources`) → save dialog → back to the
  menu with a snackbar.

## Components and tokens

- Reused as they are: `AppButton`, `AppTextButton`, `AppTextField` (password with eye),
  `PasswordStrengthMeter`, `AppCheckbox`, `AppSwitch`, `AppGroup` / `AppGroupRow`, `AppNote`,
  `AppErrorNote`, `AppPlanQuota`, `SourceStatus`, `AppImageTile`, `FolderFillTile`, the
  vault-creation brand panel's source list, `AppDialog` (the source's question).
- Brought into screens: `AppBadge` (*catalogue only* today) for New folder (Primary), In your
  vault (Neutral) and Password to enter (Warning).
- New, private to the import pages until reused: an account row with a checkbox, the account's
  name and identifier, and a trailing folder path and tag (`ImportAccountRow`).
- No new token.

## SDK and server needs

Nothing on the server: the file never goes through it, so "What the server sees" doesn't change.
In `fyde-sdk` (and the bridge's `Ffi*` mirrors), since encryption and business rules live there:

- **A sources file format**: versioned, a clear header (magic, version, KDF parameters, salt),
  then the payload encrypted with a key derived from the file's password (Argon2id, then AES-256-GCM
  as the documents use). Errors with their own codes: wrong password (an authentication failure,
  indistinguishable from a corrupted file), not a sources file, newer version.
- **`export_sources(installation_ids, include_secrets, password) -> bytes`**: reads the
  installations (script id, label, parameters, minus secrets when asked) and resolves each one's
  folder id to its path of names and its top-level appearance.
- **`open_sources_file(bytes, password) -> SourcesFile`** and an **import plan**
  (`plan_sources_import(file) -> ImportPlan`): per account, importable / no longer offered /
  already installed (same script and identifier) / missing secrets; per folder path, matched to
  an existing folder id or to be created. Matching by name ignoring case and accents belongs
  here, not in the app (the app only shows the plan).
- **`import_sources(file, account_ids) -> per-account outcome`**: creates the missing folders,
  then installs and enables each account with its resolved folder, going on past a refusal. The
  app's existing `installScript`, `createFolder`, `enableScript` and `awaitFolderSynced` could do
  it from the app, but the order and the matching are business logic.
- The bridge exposes them through `FydeClient::localized`, like every call.

## Out of scope / open questions

- **Confirming with the Fyde password before exporting.** The file holds every provider
  password; anyone at an unlocked device could export it. Asking the Fyde password first is
  safer, but the SDK has no way to check it locally yet (M4's "Check my password" isn't built
  either). Proposed: add it once the SDK can verify the password on the device.
- **Changing an account's folder in the review** (opening the folder picker from a row): left
  out to keep the review one decision; the folder can be changed from Sources afterwards.
- **Importing into a vault from the phone's share sheet** (opening a `.fydesources` file from
  Files or an e-mail): not designed; the file picker only.
- **Which device runs the imported sources**: the one that imported them, as for a source
  connected by hand.
- **Exporting several vaults' worth**: a file is one vault's selection; merging files isn't
  designed.
- Copy is English only here; the French wording follows the glossary (fichier de sources,
  Exporter mes sources, Importer un fichier de sources, Nouveau dossier, Déjà dans vos sources).
