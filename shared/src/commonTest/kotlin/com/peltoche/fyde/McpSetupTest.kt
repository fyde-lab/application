package com.peltoche.fyde

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class McpSetupTest {
    private val url = "http://127.0.0.1:40052/mcp"
    private val token = "0123456789abcdef"

    @Test
    fun everySnippetCarriesTheAddressAndTheKey() {
        McpSetupApp.entries.forEach { app ->
            val snippet = mcpSetupSnippet(app, url, token)
            assertTrue(url in snippet, "$app's snippet lacks the address")
            assertTrue(token in snippet, "$app's snippet lacks the key")
        }
    }

    @Test
    fun claudeCodeGetsAnHttpServerWithTheBearerHeader() {
        assertEquals(
            "claude mcp add --transport http fyde $url --header \"Authorization: Bearer $token\"",
            mcpSetupSnippet(McpSetupApp.ClaudeCode, url, token),
        )
    }

    @Test
    fun claudeDesktopGoesThroughMcpRemote() {
        val snippet = mcpSetupSnippet(McpSetupApp.ClaudeDesktop, url, token)
        assertTrue("\"command\": \"npx\"" in snippet)
        assertTrue("[\"mcp-remote\", \"$url\", \"--header\", \"Authorization:Bearer $token\"]" in snippet)
    }

    @Test
    fun cursorGetsTheUrlAndHeaders() {
        val snippet = mcpSetupSnippet(McpSetupApp.Cursor, url, token)
        assertTrue("\"url\": \"$url\"" in snippet)
        assertTrue("\"headers\": { \"Authorization\": \"Bearer $token\" }" in snippet)
    }

    @Test
    fun theMaskedKeyKeepsOnlyItsStart() {
        val masked = maskedMcpToken(token)
        assertTrue(masked.startsWith("0123"))
        assertFalse("4567" in masked)
        assertEquals(mcpSetupSnippet(McpSetupApp.Other, url, masked), "$url\nAuthorization: Bearer $masked")
    }
}
