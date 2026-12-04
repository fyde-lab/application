# 002 · Local MCP server: let AI assistants on this computer read the vault

**Status:** Implemented (PR pending). Built differently, following what `fyde-sdk`'s `mcp` domain
offers:

- **The tools write.** Besides searching and reading, an assistant can upload documents, rename,
  retype and move them, and create, rename and move folders; nothing deletes. The page's It can /
  It can't lists and the confirmation say so.
- **No list of connected apps**: the SDK doesn't report MCP clients.
- **New key** disables then enables the server on the same port (the SDK issues a token per
  enable), and the key is the SDK's 64 hex characters, not `fyde_mcp_…`.
- **Port**: `DEFAULT_MCP_SERVER_PORT` (40052) rather than one picked at first enable; Use another
  port asks the SDK for any free one. A failed turn-on shows the SDK's error under the switch, left
  off (`settings-mcp-port-taken`); Stopped is a server enabled but not running since launch.
- **Logout** doesn't clear the setting itself: the SDK's wipe disables it.
- Not built: the confirmation as a screenshot (it's the page's own state), the setup chip
  remembered across launches, the starting spinner as a fixture.

## Why

People already ask AI assistants (Claude, ChatGPT, Cursor…) about their paperwork: "how much did
EDF bill me in 2025?", "find my last payslip", "which insurance covers the flat?". Today they have
to find the document in Fyde, download it and paste it into the assistant. The vault is encrypted
end to end, so the server can't offer this: only a device holding the key can.

The Model Context Protocol (MCP) is how these assistants reach outside data. A desktop app is a
natural place to host an MCP server: it holds the key, it's where the assistants run, and it's
open while the user works. This proposal adds a **local MCP server, desktop only**, that the user
turns on once in Settings and that then **starts by itself every time Fyde opens**.

It concerns Settings (`../../current/screens/settings-menu-expanded.png`), which gets one row and
one page.

## What changes

### `settings-menu` (changed): AI assistants

| Today | Proposed |
|---|---|
| ![](../../current/screens/settings-menu-expanded.png) | ![](screens/settings-menu-expanded.png) |

- A row **AI assistants** at the end of the menu's main group, after Appearance and language,
  with the server glyph (`i-server`, already in the sprite) and its state as the value: **Off**,
  **On** (in `success`) while the server runs, **Stopped** (in `error`) when it's on but couldn't
  start.
- **Desktop only** (`Platform.isDesktop`): Android, iOS and Web never show the row. On a desktop
  window narrowed to Compact it pushes like every Settings page (not drawn: the same content in
  one column under the page bar).

### `settings-mcp` (new): off

![](screens/settings-mcp-expanded.png)

- Title **AI assistants**. Intro: "Let AI apps on this computer, such as Claude, ChatGPT or
  Cursor, search and read your vault. Fyde runs a local MCP server for them: it only answers apps
  on this computer, and only while Fyde is open and you're signed in."
- **Local MCP server** (`AppSwitch` in an `AppGroup` row), "Starts by itself whenever Fyde opens
  on this computer." One switch is both "enable" and "start automatically": there's no manual
  Start button and no separate autostart option. On means running whenever Fyde is open and
  signed in on this computer, off means never.
- **What an assistant gets**: a two-column card (stacked at Medium).
  - *It can*: search your documents by their text, folder and year; read a document's text and
    details (issuer, amount, dates); list your folders; find documents similar to one.
  - *It can't*: add, move, rename or delete anything; see your Fyde password, your recovery kit or
    your sources' credentials; reach your vault from another computer.
- Warning note: "**What an assistant reads leaves your sealed vault.** It's decrypted on this
  computer and sent to the assistant's provider (Anthropic, OpenAI…), under that provider's
  rules, not Fyde's." This is the one place the app admits a way out of the seal, so it says it
  plainly, as the trust pattern asks for wherever a secret is handled (design-system.md § Trust).

### `settings-mcp-confirm` (new): turning it on

![](screens/settings-mcp-confirm-expanded.png)

- Flipping the switch on opens an `AppDialog` first: **"Open your vault to AI apps?"** "Any app on
  this computer that you give the connection key to can search and read all your documents,
  whenever Fyde is open." / "What it reads is sent to its provider, outside your sealed vault.
  You can turn this off, or change the key, at any time." **Cancel** · **Turn on** (filled
  `primary`, not destructive: nothing is lost).
- Asked every time it's turned on, not only the first time: it's rare, and it's what opens the
  vault.
- Turn on saves the setting, then the switch's row shows **Starting…** (a small spinner in the
  status row, not drawn) until the SDK reports the server up or failed.
- Turning it off needs no confirmation: the server stops at once, and connected apps get errors
  until it's on again.

### `settings-mcp-running` (new): on

| Expanded | Medium |
|---|---|
| ![](screens/settings-mcp-running-expanded.png) | ![](screens/settings-mcp-running-medium.png) |

- The switch's group gains a status row: a `success` dot, **Running**, the address in `data`
  type (`http://127.0.0.1:48151/mcp`), **Copy address**. At Medium the address wraps under the
  status.
- **Connection key**: the bearer token apps send, masked (`fyde_mcp_••••`), with the eye to show
  it and **Copy**. Help: "Apps send it with each request. A new key disconnects every app set up
  with this one." **New key** (text button) replaces it at once; no dialog, since nothing is lost
  that can't be set up again, but a snackbar says "New key made: set your apps up again".
- **Set up an app**: chips for **Claude Code**, **Claude Desktop**, **Cursor** and **Other**,
  each showing what to paste, in a code block with **Copy** (the copied text holds the real key;
  the block shows it masked):
  - Claude Code: `claude mcp add --transport http fyde http://127.0.0.1:48151/mcp --header
    "Authorization: Bearer <key>"`, "Run it in a terminal. The copied command holds the key."
  - Claude Desktop: the `mcpServers` entry for `claude_desktop_config.json`, through `mcp-remote`
    (Claude Desktop's config only launches local commands), "Add it to
    claude_desktop_config.json (Settings › Developer › Edit config in Claude), then restart
    Claude. Needs Node.js."
  - Cursor: the `mcpServers` entry for `~/.cursor/mcp.json` with `url` and `headers`.
  - Other: the address, the header name (`Authorization: Bearer <key>`) and "Any app that speaks
    MCP over Streamable HTTP can connect."
  - The chip picked last is remembered on this computer.
- **Apps that connected**: one row per MCP client since Fyde opened, named by what the client
  reports (`clientInfo.name` at MCP initialisation, e.g. Claude Code), its initials on a neutral
  tile, "Last request 2 min ago · 14 since Fyde opened". Hidden until one connects. No request
  contents are shown or kept: only which app and when.
- The menu row reads **On**.

### `settings-mcp-failed` (new): couldn't start

![](screens/settings-mcp-failed-expanded.png)

- The switch stays on (the user's choice is kept), and an error note replaces the status row,
  worded by the SDK: "**The server couldn't start.** Another app on this computer is already using
  port 48151." with **Retry** and **Use another port**, then the help "Another port changes the
  address: apps already set up need the new one." The key stays shown, since it doesn't change.
- Use another port makes the SDK pick a new free port, saves it and starts again.
- The menu row reads **Stopped** in `error`. Nothing else in the app warns: the server isn't
  something every screen should know about.

### When it starts and stops

- **Starts** as soon as a session is open with the setting on: at app launch when the session
  was kept, or right after login/registration, before the Opening screen finishes replaying
  (requests made during replay answer from what's synced so far).
- **Stops** when Fyde quits, on logout, on an expired session (`SessionExpiry`) and when the
  switch is turned off. Logging out also clears the setting and the key with the rest of the
  device's local state, so the next account on this computer starts with it off.
- The port is picked once (a free one, at first turn-on) and kept, so apps' configs keep working
  across restarts.

## Navigation

Against `../../current/design-system.md` § Navigation › Settings:

- `settings-menu` → AI assistants (desktop only) → `settings-mcp`. The switch on →
  `settings-mcp-confirm` → Turn on → `settings-mcp-running` (or `settings-mcp-failed`); Cancel →
  back to `settings-mcp` with the switch off. The switch off → `settings-mcp` at once.
- It opens beside the menu at Medium and Expanded and pushes at Compact (a narrow desktop window),
  like every Settings page; leaving Settings resets to the menu as today.

## Components and tokens

- Reused as they are: `AppGroup` / `AppGroupRow`, `AppSwitch`, `AppNote` (Warning, Error),
  `AppDialog`, `AppTextButton`, `AppButton` (outlined, for the code block's Copy), the eye toggle
  of `AppTextField`'s password mode, snackbars, the `success`/`error` text colours of `SourceStatus`.
- New, private to this page until reused:
  - `CodeBlock`: `surfaceVariant` wash (as `AppNote` Info), radius `sm`, `data` type, wrapping or
    scrolling sideways, a trailing Copy. Copy shows "Copied" for 2 s.
  - The setup chips: today's chips (`AppChip`, as the search's facets) used as a
    single-choice tab row.
  - A connected-app row: a 36dp neutral tile with two initials, name, caption.
- No new token, no new glyph (`i-server`, `i-check`, `i-x`, `i-alert`, `i-eye` already exist).

## SDK and server needs

Nothing on the server: requests never leave the computer, and "What the server sees" doesn't
change. In `fyde-sdk`, since the rules (what's exposed, auth, lifecycle) are business logic, and
the bridge only forwards them:

- **An `mcp` domain** (`mod.rs` / `service.rs`), behind a cargo feature only the desktop build of
  `sdkBridge` turns on (as `fyde-browser-wry` is desktop-only), so mobile builds never pull in the
  HTTP server.
- **Transport**: MCP over Streamable HTTP (`rmcp` or equivalent), bound to `127.0.0.1` only (never
  `0.0.0.0`), at `/mcp`. Every request needs `Authorization: Bearer <key>`; the `Origin` header is
  checked against localhost to block DNS-rebinding from web pages, as the MCP spec requires.
- **Read-only tools**, each a thin call on existing services, through the same local database the
  app reads:
  - `search_documents(query, folder?, year?, limit?)` → `search_documents` (ids, titles, dates,
    folder path, issuer/amount attributes);
  - `get_document(id)` → its metadata, attributes and extracted text (not the file);
  - `list_folders()` → the folder tree with paths and counts;
  - `similar_documents(id)` → `similar` at its default confidence.
- **Settings and secrets**: enabled flag and port in the device's settings (`Client::settings`,
  local, never synced); the key (32 random bytes, `fyde_mcp_` + base64url) in the OS credential
  store with the session, cleared on logout. `regenerate_key()` invalidates the old one at once.
- **Lifecycle**: the SDK starts the server itself when a session opens with the flag on, and stops
  it on logout, session end and drop of the client, so the app doesn't orchestrate it.
- **Bridge (`FfiMcp…`)**, through `FydeClient::localized` like every call:
  `mcpStatus() -> FfiMcpStatus { Off, Starting, Running { url }, Failed { error } }`,
  `setMcpEnabled(bool)`, `mcpKey()`, `regenerateMcpKey()`, `useAnotherMcpPort()`,
  `mcpClients() -> [FfiMcpClient { name, lastRequestAt, requestCount }]`. A port in use comes back
  as its own error code (`McpPortInUse`), worded in the user's language.
- `App.kt` polls `mcpStatus` and `mcpClients` while the page is open (as it polls
  `syncProgress`), and reads `mcpStatus` for the menu row's value when Settings opens.

## Out of scope / open questions

- **Write tools** (file a document into a folder, rename a folder): left out. Read-only keeps the
  promise simple ("It can't change anything") and the risk low. A later "Allow changes" switch,
  with its own confirmation, could add `move_document` and `create_folder`.
- **Handing the file itself** (a PDF as an MCP resource) so the assistant can read scans the SDK
  extracted no text from. More data leaves the vault per request; left out until text extraction
  is known to fall short.
- **Per-folder access** (only Taxes and Housing). Useful, but one more picker; not in v1.
- **A stdio entry point** (`fyde mcp` launching a shim that forwards to the running app), so
  Claude Desktop wouldn't need `npx mcp-remote` and Node.js. It needs a command-line mode in the
  desktop distribution; worth it if most users are on Claude Desktop.
- **Approving each new app** (a prompt "Claude Code wants to read your vault" on first request)
  instead of trusting whoever has the key. Stronger, but it interrupts the assistant mid-answer.
- **A sign in the shell** while it runs (next to the seal line in the sidebar): not drawn, since
  the seal line says nothing about local state today; to reconsider if users forget it's on.
- **Launching Fyde at login** so the server is there before the assistant: an OS integration of
  its own, not part of this.
- Copy is English only; French: Assistants IA, Serveur MCP local, Clé de connexion, Nouvelle clé,
  Configurer une application, Applications connectées, Ouvrir votre coffre aux applications IA ?
