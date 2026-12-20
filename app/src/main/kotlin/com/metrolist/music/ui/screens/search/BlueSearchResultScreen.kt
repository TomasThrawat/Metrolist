/**
 * Track-only online search results used by the compact Blue-style app.
 */
package com.metrolist.music.ui.screens.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.extensions.toMediaMetadata
import com.metrolist.music.playback.queues.YouTubeQueue
import com.metrolist.music.ui.component.YouTubeListItem
import com.metrolist.music.viewmodels.OnlineSearchViewModel
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun BlueSearchResultScreen(
    viewModel: OnlineSearchViewModel = hiltViewModel(),
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val metadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()
    val playing by playerConnection.isEffectivelyPlaying.collectAsStateWithLifecycle()
    val page = filter?.value?.let { viewModel.viewStateMap[it] }
    val songs = page?.items.orEmpty().filterIsInstance<SongItem>()
    val listState = rememberLazyListState()

    LaunchedEffect(listState, songs.size, page?.continuation) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .distinctUntilChanged()
            .collect { index ->
                if (index != null && index >= songs.size - 4 && page?.continuation != null) {
                    viewModel.loadMore()
                }
            }
    }

    LazyColumn(state = listState) {
        items(songs, key = { "song_${it.id}" }) { song ->
            YouTubeListItem(
                item = song,
                isActive = metadata?.id == song.id,
                isPlaying = playing,
                isSwipeable = false,
                modifier = Modifier.fillMaxWidth().clickable {
                    if (metadata?.id == song.id) {
                        playerConnection.togglePlayPause()
                    } else {
                        playerConnection.playQueue(YouTubeQueue.radio(song.toMediaMetadata()))
                    }
                },
            )
        }
        if (page == null) item { CircularProgressIndicator() }
    }
}
