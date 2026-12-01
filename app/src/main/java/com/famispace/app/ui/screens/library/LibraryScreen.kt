package com.famispace.app.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.famispace.app.data.model.AgeRating
import com.famispace.app.data.model.KidPlaylist
import com.famispace.app.data.model.KidPlaylistItem
import com.famispace.app.data.model.SourceType
import com.famispace.app.data.model.Video
import com.famispace.app.data.repository.FamiSpaceRepository
import com.famispace.app.ui.components.VideoCard
import com.famispace.app.ui.theme.BlueSecondary
import com.famispace.app.ui.theme.PinkPrimary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    repository: FamiSpaceRepository,
    onVideoClick: (String) -> Unit,
    onChannelClick: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Favorites, 1 = My Lists, 2 = History
    var playlists by remember { mutableStateOf<List<KidPlaylist>>(emptyList()) }
    var favoriteVideos by remember { mutableStateOf<List<Video>>(emptyList()) }
    var historyVideos by remember { mutableStateOf<List<Video>>(emptyList()) }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var playlistToDelete by remember { mutableStateOf<KidPlaylist?>(null) }
    val favoriteIds by repository.favoriteIdsFlow.collectAsState()
    val scope = rememberCoroutineScope()

    val refreshAll = {
        scope.launch {
            val plRes = repository.getKidPlaylists()
            val favRes = repository.getFavoriteVideos()
            val localHist = repository.getHistoryVideos().getOrDefault(emptyList())
            val serverHist = repository.getKidHistory().getOrDefault(emptyList())
            val mappedServer = serverHist.map { item ->
                val resolvedId = item.videoId ?: item.youtubeVideoId?.let { "yt:$it" } ?: item.itemKey
                Video(
                    id = resolvedId,
                    title = item.title,
                    description = if (item.isApprovedSearch) "Parent-approved YouTube video" else "",
                    sourceType = if (item.sourceType == "DIRECT") SourceType.DIRECT else SourceType.YOUTUBE,
                    sourceUrl = item.sourceUrl,
                    youtubeVideoId = item.youtubeVideoId,
                    thumbnailUrl = item.thumbnailUrl,
                    channelId = "",
                    channelTitle = item.channelTitle,
                    channelAvatar = "",
                    category = if (item.isApprovedSearch) "Approved Search" else "History",
                    ageRating = AgeRating.ALL
                )
            }
            val seenIds = mappedServer.map { it.id }.toSet()
            playlists = plRes.getOrDefault(emptyList())
            favoriteVideos = favRes.getOrDefault(emptyList())
            historyVideos = mappedServer + localHist.filter { it.id !in seenIds }
            isLoading = false
        }
    }

    LaunchedEffect(favoriteIds) {
        refreshAll()
    }

    val selectedPlaylist = playlists.find { it.id == selectedPlaylistId }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (selectedPlaylist != null) selectedPlaylist.title else "Saved",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    if (selectedPlaylist != null) {
                        IconButton(onClick = { selectedPlaylistId = null }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Saved"
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = PinkPrimary,
                            modifier = Modifier.padding(start = 16.dp, end = 8.dp)
                        )
                    }
                },
                actions = {
                    if (selectedPlaylist == null && selectedSection == 1) {
                        Button(
                            onClick = {
                                newTitle = ""
                                showCreateDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New List", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    } else if (selectedPlaylist != null) {
                        IconButton(onClick = { playlistToDelete = selectedPlaylist }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Playlist",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
        ) {
            if (selectedPlaylist == null) {
                TabRow(
                    selectedTabIndex = selectedSection,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = PinkPrimary
                ) {
                    Tab(
                        selected = selectedSection == 0,
                        onClick = { selectedSection = 0 },
                        text = { Text("Favorites (${favoriteVideos.size})", fontWeight = FontWeight.SemiBold) }
                    )
                    Tab(
                        selected = selectedSection == 1,
                        onClick = { selectedSection = 1 },
                        text = { Text("My Lists (${playlists.size})", fontWeight = FontWeight.SemiBold) }
                    )
                    Tab(
                        selected = selectedSection == 2,
                        onClick = { selectedSection = 2 },
                        text = { Text("History (${historyVideos.size})", fontWeight = FontWeight.SemiBold) }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = PinkPrimary
                    )
                } else if (selectedPlaylist != null) {
                    PlaylistDetailContent(
                        playlist = selectedPlaylist,
                        onVideoClick = onVideoClick,
                        onPlayAll = {
                            val firstVideoId = selectedPlaylist.items.firstOrNull()?.let {
                                it.youtubeVideoId ?: it.videoId ?: it.key
                            }
                            if (firstVideoId != null) onVideoClick(firstVideoId)
                        },
                        onRemoveItem = { itemKey ->
                            scope.launch {
                                val res = repository.removeKidPlaylistItem(selectedPlaylist.id, itemKey)
                                if (res.isSuccess) {
                                    playlists = playlists.map {
                                        if (it.id == selectedPlaylist.id) res.getOrNull() ?: it else it
                                    }
                                }
                            }
                        }
                    )
                } else when (selectedSection) {
                    0 -> {
                        if (favoriteVideos.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text("❤️", fontSize = 40.sp)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No favorites saved yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tap the heart on any video to keep it here!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(favoriteVideos, key = { "fav_${it.id}" }) { video ->
                                    VideoCard(
                                        video = video,
                                        onClick = { onVideoClick(video.id) },
                                        isFavorite = video.id in favoriteIds,
                                        onChannelClick = onChannelClick
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        if (playlists.isEmpty()) {
                            EmptyLibraryView(onCreateClick = {
                                newTitle = ""
                                showCreateDialog = true
                            })
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                item {
                                    Text(
                                        text = "My Custom Lists (${playlists.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Your own safe video collections. Tap to view or add videos from the player.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                items(playlists, key = { it.id }) { playlist ->
                                    KidPlaylistCard(
                                        playlist = playlist,
                                        onClick = { selectedPlaylistId = playlist.id },
                                        onDelete = { playlistToDelete = playlist }
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        if (historyVideos.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "No watch history yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Videos you watch will appear here so you can jump back in.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(historyVideos, key = { "hist_${it.id}" }) { video ->
                                    VideoCard(
                                        video = video,
                                        onClick = { onVideoClick(video.id) },
                                        isFavorite = video.id in favoriteIds,
                                        onChannelClick = onChannelClick
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Create New List Dialog
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = {
                Text("Create New List", fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        "Give your custom list a name:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        placeholder = { Text("e.g. Science Fun, Music...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newTitle.isNotBlank()) {
                            val title = newTitle.trim()
                            showCreateDialog = false
                            scope.launch {
                                val res = repository.createKidPlaylist(title)
                                if (res.isSuccess) {
                                    refreshAll()
                                    res.getOrNull()?.let { selectedPlaylistId = it.id }
                                }
                            }
                        }
                    },
                    enabled = newTitle.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary)
                ) {
                    Text("Create", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Confirm Delete Dialog
    if (playlistToDelete != null) {
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            title = { Text("Delete List?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Are you sure you want to delete '${playlistToDelete?.title}'? This will remove all saved videos in this list.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toDelete = playlistToDelete
                        playlistToDelete = null
                        if (toDelete != null) {
                            if (selectedPlaylistId == toDelete.id) selectedPlaylistId = null
                            scope.launch {
                                repository.deleteKidPlaylist(toDelete.id)
                                refreshAll()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun EmptyLibraryView(onCreateClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(PinkPrimary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.VideoLibrary,
                contentDescription = null,
                tint = PinkPrimary,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "Your Library is Empty",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Create your own playlists to organize videos you like. When watching any video, you can save it to your library!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onCreateClick,
            colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Create New List", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun KidPlaylistCard(
    playlist: KidPlaylist,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail or Icon Box
            val firstItem = playlist.items.firstOrNull()
            Box(
                modifier = Modifier
                    .size(width = 100.dp, height = 64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF202636)),
                contentAlignment = Alignment.Center
            ) {
                if (firstItem != null && firstItem.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = firstItem.thumbnailUrl,
                        contentDescription = playlist.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.PlaylistPlay,
                        contentDescription = null,
                        tint = PinkPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Video count overlay badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .background(Color(0xCC000000), RoundedCornerShape(topStart = 6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${playlist.items.size}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${playlist.items.size} videos",
                    style = MaterialTheme.typography.bodySmall,
                    color = BlueSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete list",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PlaylistDetailContent(
    playlist: KidPlaylist,
    onVideoClick: (String) -> Unit,
    onPlayAll: () -> Unit,
    onRemoveItem: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = playlist.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${playlist.items.size} safe videos in this list",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (playlist.items.isNotEmpty()) {
                    Button(
                        onClick = onPlayAll,
                        colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Play All", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider()
        }

        if (playlist.items.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.PlaylistPlay,
                            contentDescription = null,
                            tint = PinkPrimary.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No videos in this list yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "When watching any video in the Player, tap '+ Add to List' to save it here!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            }
        } else {
            items(playlist.items, key = { it.key }) { item ->
                PlaylistItemRow(
                    item = item,
                    onClick = {
                        val videoId = item.youtubeVideoId ?: item.videoId ?: item.key
                        onVideoClick(videoId)
                    },
                    onRemove = { onRemoveItem(item.key) }
                )
            }
        }
    }
}

@Composable
private fun PlaylistItemRow(
    item: KidPlaylistItem,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 90.dp, height = 56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF202636))
            ) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.channelTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remove from list",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
