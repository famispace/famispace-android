package com.famispace.app.ui.screens.favorites

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.famispace.app.data.model.AgeRating
import com.famispace.app.data.model.SourceType
import com.famispace.app.data.model.Video
import com.famispace.app.data.repository.FamiSpaceRepository
import com.famispace.app.ui.components.VideoCard
import com.famispace.app.ui.theme.PinkPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    repository: FamiSpaceRepository,
    onVideoClick: (String) -> Unit,
    onChannelClick: ((String) -> Unit)? = null,
    onParentLockClick: (() -> Unit)? = null
) {
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var favoriteVideos by remember { mutableStateOf<List<Video>>(emptyList()) }
    var historyVideos by remember { mutableStateOf<List<Video>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val favoriteIds by repository.favoriteIdsFlow.collectAsState()
    val prefs = remember { repository.getPreferences() }
    val ageFilter by prefs.ageFilterFlow.collectAsState()
    val isToddler = ageFilter == "TODDLER"
    var isCoolingDown by remember(isToddler) {
        mutableStateOf(isToddler && prefs.isToddlerCoolingDown())
    }
    var cooldownRemainingMinutes by remember(isToddler) {
        mutableIntStateOf(if (isToddler) prefs.getToddlerCooldownRemainingMinutes() else 0)
    }
    val scope = rememberCoroutineScope()

    LaunchedEffect(isToddler) {
        if (isToddler) {
            selectedTabIndex = 0
            while (true) {
                isCoolingDown = prefs.isToddlerCoolingDown()
                cooldownRemainingMinutes = prefs.getToddlerCooldownRemainingMinutes()
                delay(1000L)
            }
        } else {
            isCoolingDown = false
            cooldownRemainingMinutes = 0
        }
    }

    fun loadData() {
        scope.launch {
            isLoading = true
            val favRes = repository.getFavoriteVideos()
            val histRes = repository.getHistoryVideos()
            val serverHist = repository.getKidHistory().getOrDefault(emptyList())
            val localHist = histRes.getOrDefault(emptyList())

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
            val mergedHistory = mappedServer + localHist.filter { it.id !in seenIds }

            favoriteVideos = favRes.getOrDefault(emptyList())
            historyVideos = mergedHistory
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isToddler) "Favorites" else "My Library", fontWeight = FontWeight.Bold) },
                actions = {
                    if (onParentLockClick != null) {
                        IconButton(onClick = onParentLockClick) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Parent Controls",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isToddler && isCoolingDown) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🌙", style = MaterialTheme.typography.displayMedium)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Favorites Are Napping Too",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "TV is resting for $cooldownRemainingMinutes more minute${if (cooldownRemainingMinutes == 1) "" else "s"}. Time to play with blocks or read a book!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFE0E7FF),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            } else {
            if (!isToddler) {
                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = PinkPrimary
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = { Text("Favorites (${favoriteVideos.size})", fontWeight = FontWeight.SemiBold) }
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = { Text("Watch History (${historyVideos.size})", fontWeight = FontWeight.SemiBold) }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = PinkPrimary
                    )
                } else {
                    val currentList = if (selectedTabIndex == 0) favoriteVideos else historyVideos
                    if (currentList.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (selectedTabIndex == 0) "No favorites saved yet" else "No watch history yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (selectedTabIndex == 0) "Tap the heart on any video to keep it here!" else "Watch some videos to see them here.",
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
                            items(currentList) { video ->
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
}
