package com.peltoche.fyde

import androidx.compose.runtime.Composable

/**
 * Puts plain text on the system clipboard, or null where the app doesn't
 * copy anything: only the desktop has a page that does (AI assistants'
 * address, key and setup snippets), so the other platforms leave it out
 * rather than carry a clipboard of their own.
 */
@Composable
expect fun rememberTextCopier(): ((String) -> Unit)?
