# 003 · Delete my account

**Status:** Implemented (PR pending). Built as drawn except: Your account names the plan but
not the username (the SDK has no getter for it: "On the Basic plan. Anyone can then take your
username"); Your folders' caption reads "Their names and what you filed in them" until the folders
load; the welcome note says "this device" rather than "this phone" on phones and tablets alike;
an administrator is told from the role the SDK cached at login, and also when the server refuses.

> **Later change (user deletion):** a user may now only delete **its own user**, never its account:
> accounts and their plans are managed outside the app and the SDK, by admins, and the server keeps
> them. The SDK's `delete_account`/`AccountDeletionRefused` (`account_deletion.v1`) became
> `delete_user`/`UserDeletionRefused` (`user_deletion.v1`, same code 3008), and the app followed:
> the page is now **Delete my profile** (`settings-deleteuser`, `DeleteUserPage.kt`), its Your
> account row became Your username, and the account with its plan moved to the top of What isn't
> erased. The screens below, and the names in this proposal, are as first designed;
> `../../current/` shows the page as built.

## Why

There's no way to leave Fyde. Logging out (`../../current/screens/settings-menu-compact.png`'s
"Log out of this computer") only erases this device's copy: the account, its encrypted vault on
the server, its sources and its other devices' sessions all stay, and only an admin can remove
them (`admin.v1`'s `DeleteUser`). People expect to delete an account themselves (and GDPR's right
to erasure says they should be able to), and the app stores tax notices, payslips and bank
credentials, which makes a clear exit part of the trust it asks for.

Deleting is final in a way nothing else in the app is: the server can't decrypt the vault, so
no one, Fyde included, can restore it. So the page's main job is to **say exactly what will be
erased, with this account's own figures, and what won't**, before asking for the password.

## What changes

### `settings-menu` (changed): Delete my account

| Today | Proposed |
|---|---|
| ![](../../current/screens/settings-menu-compact.png) | ![](screens/settings-menu-compact.png) |
| ![](../../current/screens/settings-menu-expanded.png) | ![](screens/settings-menu-expanded.png) |

Medium: [`screens/settings-menu-medium.png`](screens/settings-menu-medium.png).

- The last group, which held only "Log out of this computer", gets a second row **Delete my
  account** (`TrashGlyph`, `error` label, chevron since it opens a page). Both are the ways out,
  grouped at the bottom where they're found but not hit by chance.
- On every platform (Web has no SDK, so no session and no menu, as today).

### `settings-deleteaccount` (new): what will be erased

| Compact (top) | Compact (scrolled) | Medium |
|---|---|---|
| ![](screens/settings-deleteaccount-compact.png) | ![](screens/settings-deleteaccount-confirm-compact.png) | ![](screens/settings-deleteaccount-medium.png) |

![](screens/settings-deleteaccount-expanded.png)

A Settings page: pushes inside the tab at Compact, opens beside the menu at Medium and Expanded.
Top to bottom:

- **Delete my account**, then "Your vault is erased for good, on the server and on every device.
  No one can bring it back, not even with your recovery kit."
- **What will be erased**: one `AppGroup` row per kind, an `error`-tinted glyph tile, a
  label, a caption saying what exactly, and this account's figure on the right in `data` type.
  Every figure comes from a call the app already makes; while one is loading its row shows no
  figure, and if it fails the row stays, without it (the row is what matters, not the number).

  | Row | Caption | Figure | From |
  |---|---|---|---|
  | Your documents | Their files, text and details, on the server and on your devices | "42 · 300 MB" | facets' total, `getUsage`'s size |
  | Your folders | the top-level folders' names, "and n more" past 5 | "5" | `listFolders` |
  | Your sources | Their accounts and the passwords you saved for them | "4 accounts" | `listInstallations` |
  | Your devices | "This computer and Pixel 9 are signed out" (names from the sessions) | "2" | `listSessions` |
  | Your recovery kit | "Created on Mar 14, 2026. It won't open anything anymore" | | `recoveryKeyStatus` |
  | Your account | "marie, on the Basic plan. Anyone can then take this username" | | the stored username, `getUsage`'s plan |

  A row whose figure is zero stays, captioned plainly ("No sources"), and Your recovery kit
  without one reads "You haven't made one": the list is the same for everyone, so it reads as a
  description of the deletion, not a summary of the vault.
- **What isn't erased** (one `AppGroup`, `InfoGlyph` items), because "everything" would be a
  promise the app can't keep:
  - What you saved out of Fyde: downloaded documents, sources files, a printed kit.
  - Your sources' run reports, which were never linked to you (`reports.v1` stores them with no
    user; they stay for fixing sources).
  - A device that's offline keeps its copy until it next connects, then erases it (its next call
    is refused, the SDK turns that into `SessionExpired` and wipes it, as for a revoked device).
- **Before you go** (`AppNote` Info, `DownloadGlyph`): "Fyde can't export your whole vault yet:
  save the documents you want to keep from their page first." and the link **Export my sources
  (4 accounts)**, opening that page (hidden with no account, like its menu row).
- **Your Fyde password** (`AppTextField`, password mode), help "To check it's you. It never
  leaves this device." The password, not typing the username: it proves the person holding the
  unlocked device is the owner, and the server checks it (below).
- **"I understand my vault is erased for good and can't be recovered."** (`AppCheckbox`).
- **Delete my account**: a destructive filled `AppButton`, disabled until there's a password and
  the box is ticked. No dialog after it: the page is the confirmation, and a third step would
  only teach people to click through. At Compact the button is full width at the end of the page;
  at Expanded the checkbox and the button share a row, so the whole page fits 900 px.

### `settings-deleteaccount-deleting` (new) and `-wrongpassword` (new)

| Deleting | Wrong password |
|---|---|
| ![](screens/settings-deleteaccount-deleting-expanded.png) | ![](screens/settings-deleteaccount-wrongpassword-expanded.png) |

- **Deleting…**: the button keeps its colour with a spinner (`loading` + `loadingText`), the
  field and box are locked, back and the menu stay usable but don't cancel it (it's one server
  call: either it happened or it didn't).
- **Wrong password**: the field empties and refocuses with an error border, as DO2c does, and the
  helper becomes "Wrong password. Nothing was erased." The box stays ticked.
- **Any other failure** (offline, server error) shows the SDK's wording in an `AppNote` Error
  above the button, also saying "Nothing was erased." The server only marks the account until
  the request succeeds, so a failure never leaves half an account.
- **Admin account**: the server refuses an admin deleting itself (as `DeleteUser` already does).
  For an admin the page keeps the list but replaces the password, box and button with an
  `AppNote` Warning: "An administrator account can't be deleted from the app. Ask another
  administrator." (not drawn).

### `welcome-deleted` (changed `welcome`): after the deletion

| Compact | Expanded |
|---|---|
| ![](screens/welcome-deleted-compact.png) | ![](screens/welcome-deleted-expanded.png) |

- Once the server has accepted the deletion, the SDK wipes this device exactly as logout does, and
  the app returns to `WelcomeScreen`, which shows an `AppNote` Success: "**Your account is
  deleted.** Your vault is erased from the server and from this phone." ("this computer" on
  desktop). It goes away when the user moves on; it's never shown again.

## Navigation

Against `../../current/design-system.md` § Navigation › Settings:

- `settings-menu` → Delete my account → `settings-deleteaccount` (pushes at Compact, beside the
  menu wider; leaving Settings resets to the menu, and the password is dropped).
- Export my sources (the link) → `settings-exportsources`, as from the menu.
- Delete my account → `settings-deleteaccount-deleting` → `welcome-deleted` (the whole signed-in
  shell is left, as after logout), or back to the page with `-wrongpassword` / an error note.
- On the account's other devices nothing new: their next call ends with `SessionExpired`, so
  `App.kt` returns them to `LoginScreen` with its usual "session ended" notice, and their copy is
  wiped. (A better notice there, "This account was deleted", would need the server to tell a
  deleted account from a revoked session; left out.)

## Components and tokens

- Reused as they are: `AppGroup`/`AppGroupRow`, `AppTextField` (password mode), `AppCheckbox`,
  `AppButton` (`destructive`, `loading`), `AppNote` (Info, Error, Warning, Success),
  `AppTextButton` for the link, the page bar and back control of other Settings pages.
- The erased rows' glyph tile is the tinted `AppIconTile` (`tintOf(error)`, `error` glyph)
  rather than the neutral one: it's the one list in the app where every row is something being
  lost.
- Glyphs already in the app: `TrashGlyph`, `PagesGlyph`, `FolderGlyph`, `PlugGlyph`,
  `LaptopGlyph`, `KeyGlyph`, `InfoGlyph`, `DownloadGlyph`. New: `UserGlyph`, from the kit
  sprite's `i-user` (the Your account row). No new token.

## SDK and server needs

None of this exists yet.

**Server** (`fyde-server`):

- `account_deletion.v1`: **`StartDeleteAccount` / `FinishDeleteAccount`**, authenticated, an OPAQUE login
  exchange for the session's user (same messages as `StartLogin`/`FinishLogin`, the user taken
  from the session, never the request). `FinishDeleteAccount` verifies the finalization
  (`ServerLogin::finish`) and only then marks the account deleted: it can no longer sign in or
  be recovered, and every session of it is refused (`UNAUTHENTICATED`), so each device wipes
  itself at its next call. The password is checked by the server, unlike
  `change_password`'s client-side check: a stolen unlocked device, or a buggy client, must not be
  able to erase an account the way it can already read it.
- A background purge job (a pass at server start, then every minute) erases each marked account
  with `admin::delete_user`'s cascade, moved out of `admin` into one service both call
  (sessions revoked, `user_scripts`, changelog entries, attribute definitions, the user row with
  its OPAQUE record, wrapped master key and recovery key columns, its size released, then its
  account), in one unit of work per account, retried on the next pass if it fails. Until then
  the username stays taken. Reports aren't touched (they hold no user). An admin is refused
  (`FailedPrecondition`), as `DeleteUser` refuses deleting oneself.
- An open `ConsumeSince` stream of a deleted user ends within `SESSION_CHECK_INTERVAL` of the
  purge, as for a revoked session.
- Logs: RPC spans carry `user_id`; how long logs are kept should be stated in "What the server
  sees" if it's more than days. (Open question below.)

**SDK** (`fyde-sdk`, `users` domain):

- `UsersService::delete_account(password: &str) -> Result<()>`: runs the OPAQUE exchange against
  the two RPCs, then always `clear_local_state` (secrets, DB, client dir, MCP server, embedding
  cache) exactly like `logout`, once the server answered success. A wrong password is
  `InvalidCredentials` (3001, already worded); an admin's refusal a new
  **`AccountDeletionRefused` (3008)** in `for_each_error_code!`, with wording in every language.
  Nothing is wiped locally if the server didn't confirm.
- `Client`'s other domains need nothing: the wipe is logout's.
- Bindings: `FydeClient.deleteAccount(password)` through `FydeClient::localized`, and
  `FfiError`'s new variant from `for_each_error_code!`. `../server/tests/` gets an end-to-end
  `delete_account_test.rs` (a second device ends with `SessionExpired`; the username can be
  registered again).

**App**: `FydeSdk.deleteAccount`, `App.kt` holding the page's state (figures reloaded as it
opens), and `Screen.Welcome`'s notice after success.

## Out of scope / open questions

- **Exporting the whole vault first** (the original design's M12: a ZIP of decrypted documents in
  their folders). It belongs on this page's "Before you go" once it exists; it's a feature of
  its own.
- **A grace period** (deletion scheduled for 7 days, cancellable by signing in). Safer against a
  hasty tap or a thief with the password, but the server would keep the data meanwhile and every
  client would need a "scheduled for deletion" state. Proposed immediate, as the page says.
- **Recovery-key-only users**: someone who forgot their password must first recover with the
  kit (which sets a new password), then delete. Fine for now.
- **Log retention**: should "What the server sees" and this page name how long technical logs
  keep the account's id?
- **Telling other devices why**: "This account was deleted" on their login screen instead of
  the generic session-ended notice (needs a distinct status from the server).
- Copy is English only; French: Supprimer mon compte, Ce qui sera effacé, Ce qui n'est pas effacé,
  Avant de partir, Votre mot de passe Fyde, « Je comprends que mon coffre est effacé
  définitivement et ne peut pas être récupéré. », Suppression…, Votre compte est supprimé.
