package com.peltoche.fyde

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class FydeSdkJvmTest {
    @Test
    fun `initialize reaches the native fyde-sdk client and surfaces connection failures`() = runBlocking {
        // The underlying gRPC channel connects lazily, so `initialize`
        // itself always succeeds without dialing the server; the login
        // call below is what actually exercises the real JNI call into
        // fyde-sdk (via :sdkBridge) end-to-end, and, since no server is
        // listening on this port, expects to fail with a connection error
        // rather than a linkage error.
        FydeSdk.initialize("http://127.0.0.1:1", "http://127.0.0.1:1").getOrThrow()

        val result = FydeSdk.login("username", "password")

        assertTrue(result.isFailure, "expected a connection failure, got $result")
        // fyde-sdk's own failures reach the UI as its user-facing wording,
        // never as the technical description (which it only logs).
        val error = assertIs<FydeSdkException>(result.exceptionOrNull())
        val userMessage = assertNotNull(error.userMessage, "expected fyde-sdk's user-facing wording")
        assertTrue("127.0.0.1" !in userMessage, "expected no technical detail, got $userMessage")
    }

    @Test
    fun `setLanguage persists and getLanguage reads it back through the native fyde-sdk client`() = runBlocking {
        // Purely local (no gRPC round trip), unlike login/register above, so
        // this doesn't need a live server to exercise the real JNI call into
        // fyde-sdk end-to-end. Doesn't assert an initial `null` value: the
        // default storage path is real, on-disk state shared across test
        // runs on this machine, so a prior run may already have set one.
        FydeSdk.initialize("http://127.0.0.1:1", "http://127.0.0.1:1").getOrThrow()

        FydeSdk.setLanguage("fr").getOrThrow()
        assertEquals("fr", FydeSdk.getLanguage().getOrThrow())

        FydeSdk.setLanguage("en").getOrThrow()
        assertEquals("en", FydeSdk.getLanguage().getOrThrow())
    }

    @Test
    fun `setSetting persists and getSetting reads it back through the native fyde-sdk client`() = runBlocking {
        // Purely local, like setLanguage above.
        FydeSdk.initialize("http://127.0.0.1:1", "http://127.0.0.1:1").getOrThrow()

        FydeSdk.setSetting("appearance", "dark").getOrThrow()
        assertEquals("dark", FydeSdk.getSetting("appearance").getOrThrow())

        FydeSdk.setSetting("appearance", "light").getOrThrow()
        assertEquals("light", FydeSdk.getSetting("appearance").getOrThrow())
    }

    @Test
    fun `the app reads only attributes the SDK defines by default, with their types and order`() {
        // The SDK is the one source of default attributes: the pass's
        // layout must never read one it doesn't define, or as another type.
        val defaults = FydeSdk.defaultAttributes().associateBy { it.name }
        val readAs = mapOf(
            AttributeNames.ISSUED_ON to FydeAttributeType.DATE,
            AttributeNames.ISSUER to FydeAttributeType.STRING,
            AttributeNames.REFERENCE to FydeAttributeType.STRING,
            AttributeNames.PERIOD_START to FydeAttributeType.DATE,
            AttributeNames.PERIOD_END to FydeAttributeType.DATE,
            AttributeNames.TOTAL_AMOUNT to FydeAttributeType.AMOUNT,
            AttributeNames.DUE_ON to FydeAttributeType.DATE,
            AttributeNames.GROSS_PAY to FydeAttributeType.AMOUNT,
            AttributeNames.NET_PAY to FydeAttributeType.AMOUNT,
            AttributeNames.TAX_YEAR to FydeAttributeType.INTEGER,
            AttributeNames.TAX_AMOUNT to FydeAttributeType.AMOUNT,
        )
        for ((name, type) in readAs) {
            val definition = assertNotNull(defaults[name], "$name isn't one of the SDK's default attributes")
            assertEquals(type, definition.type, name)
            assertTrue(definition.isDefault, name)
        }
        // What common tests order Informations by is the SDK's own order.
        assertEquals(SDK_DEFAULT_ORDER, FydeSdk.defaultAttributes().map { it.name }.take(SDK_DEFAULT_ORDER.size))
    }
}
