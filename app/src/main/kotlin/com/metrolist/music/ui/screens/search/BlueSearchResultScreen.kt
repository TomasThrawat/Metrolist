/**
 * Track-only online search results used by the compact Blue-style app.
 */
package com.metrolist.music.ui.screens.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.LocalNavController
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.extensions.toMediaMetadata
import com.metrolist.music.playback.queues.YouTubeQueue
import com.metrolist.music.ui.component.YouTubeListItem
import com.metrolist.music.utils.SearchRoutes
import com.metrolist.music.viewmodels.OnlineSearchViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction

@Composable
fun BlueSearchResultScreen(
    viewModel: OnlineSearchViewModel = hiltViewModel(),
) {
    val navController = LocalNavController.current
    val encodedQuery = navController.currentBackStackEntry?.arguments?.getString("query").orEmpty()
    val initialQuery = remember(encodedQuery) { SearchRoutes.decodeQuery(encodedQuery) }
    var query by rememberSaveable { mutableStateOf(initialQuery) }

    val playerConnection = LocalPlayerConnection.current ?: return
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val metadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()
    val playing by playerConnection.isEffectivelyPlaying.collectAsStateWithLifecycle()
    val page = filter?.value?.let { viewModel.viewStateMap[it] }
    val songs = page?.items.orEmpty().filterIsInstance<SongItem>()
    val listState = rememberLazyListState()

    LaunchedEffect(initialQuery) {
        query = initialQuery
    }
    LaunchedEffect(listState, songs.size, page?.continuation) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .distinctUntilChanged()
            .collect { index ->
                if (index != null && index >= songs.size - 4 && page?.continuation != null) {
                    viewModel.loadMore()
                }
            }
    }

    Column {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.search_yt_music)) },
            leadingIcon = {
                IconButton(onClick = { navController.navigateUp() }) {
                    Icon(
                        painter = painterResource(R.drawable.arrow_back),
                        contentDescription = stringResource(R.string.dismiss),
                    )
                }
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = null,
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    if (query.isNotBlank()) {
                        navController.navigate(SearchRoutes.resultRoute(query)) {
                            popUpTo(SearchRoutes.ROUTE) { inclusive = true }
                        }
                    }
                },
            ),
        )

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
}
