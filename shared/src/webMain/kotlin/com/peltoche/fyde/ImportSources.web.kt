package com.peltoche.fyde

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset

/** `fyde-sdk` isn't linked into the Web target (see `FydeSdk.web.kt`), so there's nothing to import into. */
@Composable
actual fun rememberFolderPicker(onScanning: (name: String) -> Unit, onPicked: (PickedFolder?) -> Unit): () -> Unit {
    val latestOnPicked by rememberUpdatedState(onPicked)
    return remember { { latestOnPicked(null) } }
}

@Composable
actual fun Modifier.importDropTarget(onHover: (Offset?) -> Unit, onDrop: (DroppedImport, Offset) -> Unit): Modifier = this
