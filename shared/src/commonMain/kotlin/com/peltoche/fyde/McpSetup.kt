package com.peltoche.fyde

/**
 * The MCP clients Settings' AI assistants page shows how to set up
 * (proposal 002 § settings-mcp-running): each with what to paste, built
 * from the running server's address and key by [mcpSetupSnippet].
 */
enum class McpSetupApp { ClaudeCode, ClaudeDesktop, Cursor, Other }

/** The name the server is registered under in each client's configuration. */
private const val MCP_SERVER_NAME = "fyde"

/**
 * What to paste into [app] to connect it to the local MCP server at [url]
 * with [token]: a terminal command for Claude Code, a `mcpServers` entry for
 * Claude Desktop (through `mcp-remote`, since its configuration only
 * launches local commands) and Cursor, the address and header otherwise.
 * The page shows it with [maskedMcpToken] in place of [token] and copies it
 * with the real one.
 */
fun mcpSetupSnippet(app: McpSetupApp, url: String, token: String): String = when (app) {
    McpSetupApp.ClaudeCode ->
        "claude mcp add --transport http $MCP_SERVER_NAME $url --header \"Authorization: Bearer $token\""
    McpSetupApp.ClaudeDesktop -> """
        {
          "mcpServers": {
            "$MCP_SERVER_NAME": {
              "command": "npx",
              "args": ["mcp-remote", "$url", "--header", "Authorization:Bearer $token"]
            }
          }
        }
    """.trimIndent()
    McpSetupApp.Cursor -> """
        {
          "mcpServers": {
            "$MCP_SERVER_NAME": {
              "url": "$url",
              "headers": { "Authorization": "Bearer $token" }
            }
          }
        }
    """.trimIndent()
    McpSetupApp.Other -> "$url\nAuthorization: Bearer $token"
}

/**
 * [token] as the page shows it until the user reveals it: its first four
 * characters, then dots, so it can be told apart from a new key without
 * being readable over a shoulder.
 */
fun maskedMcpToken(token: String): String = token.take(4) + "•".repeat(16)
