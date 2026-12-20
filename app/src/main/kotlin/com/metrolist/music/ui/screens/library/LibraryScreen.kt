/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.metrolist.music.ui.screens.library

import androidx.compose.runtime.Composable
import com.metrolist.music.LocalNavController

/** Blue-style music library: liked and downloaded tracks only. */
@Composable
fun LibraryScreen() {
    LibrarySongsScreen(
        navController = LocalNavController.current,
        onDeselect = {},
    )
}
