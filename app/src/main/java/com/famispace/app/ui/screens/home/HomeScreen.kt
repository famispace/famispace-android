package com.famispace.app.ui.screens.home

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.famispace.app.R
import com.famispace.app.data.model.AgeRating
import com.famispace.app.data.model.Category
import com.famispace.app.data.model.HomeShelfVideoDto
import com.famispace.app.data.model.Video
import com.famispace.app.data.model.calmDailyHash
import com.famispace.app.data.model.isWatchedIn
import com.famispace.app.data.model.matchesCategory
import com.famispace.app.data.model.resolvedCategories
import com.famispace.app.ui.components.CategoryChip
import com.famispace.app.ui.components.FamiSpaceTopBar
import com.famispace.app.ui.components.ParentalGateDialog
import com.famispace.app.ui.components.VideoCard
import com.famispace.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val TODDLER_CANONICAL_CHANNEL_ORDER = listOf(
    "Music & Rhymes",
    "Animals & Nature",
    "Learning & ABCs",
    "Art & Crafts",
    "Kids Yoga & Active",
    "Stories & Reading",
    "Cartoons & Fun"
)

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onVideoClick: (String) -> Unit,
    unreadNotifications: Int = 0,
    onNavigateToNotifications: () -> Unit = {},
    onProfileSwitcherClick: () -> Unit = {},
    onParentLockClick: () -> Unit = {},
    onChannelClick: (String) -> Unit = {},
    onToddlerChannelClick: (String) -> Unit = {},
    onOpenChannelsTab: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val ageFilter by viewModel.ageFilterFlow.collectAsState()
    val favoriteIds by viewModel.favoriteIdsFlow.collectAsState()
    val isToddler = ageFilter == "TODDLER"
    val isYoungKids = ageFilter == "YOUNG_KIDS"
    val isOlderKids = !isToddler && !isYoungKids
    val prefs = remember { viewModel.repository.getPreferences() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedFeedCategory by remember { mutableStateOf<String?>(null) }
    var creatorUpsellDismissed by remember { mutableStateOf(prefs.creatorUpsellDismissed) }
    var isToddlerCoolingDown by remember(isToddler) {
        mutableStateOf(isToddler && prefs.isToddlerCoolingDown())
    }
    var cooldownRemainingMinutes by remember(isToddler) {
        mutableIntStateOf(if (isToddler) prefs.getToddlerCooldownRemainingMinutes() else 0)
    }
    var showWakeGate by remember { mutableStateOf(false) }

    val enabledToddlerTopics = prefs.toddlerEnabledTopics
    val visibleAllVideos = remember(state.allVideos, isToddler) {
        if (isToddler) state.allVideos.filter { video ->
            val cats = video.resolvedCategories()
            cats.any { isToddlerAppropriateCategory(it) } &&
                (video.ageRating == AgeRating.TODDLER || cats.all { isToddlerAppropriateCategory(it) })
        } else state.allVideos
    }
    val visibleCategories = remember(state.categories, visibleAllVideos, isToddler, enabledToddlerTopics) {
        val base = if (visibleAllVideos.isNotEmpty()) {
            state.categories.filter { cat -> visibleAllVideos.any { it.matchesCategory(cat.name) } }
        } else {
            emptyList()
        }
        if (isToddler) {
            val allowed = if (enabledToddlerTopics.isNotEmpty()) {
                enabledToddlerTopics.toSet()
            } else {
                TODDLER_CANONICAL_CHANNEL_ORDER.toSet()
            }
            base
                .filter { it.name in allowed && isToddlerAppropriateCategory(it.name) }
                .sortedBy { cat ->
                    val idx = TODDLER_CANONICAL_CHANNEL_ORDER.indexOf(cat.name)
                    if (idx >= 0) idx else 999
                }
        } else {
            base
        }
    }

    LaunchedEffect(isToddler) {
        if (isToddler) {
            state.selectedCategory?.let { sel ->
                if (!isToddlerAppropriateCategory(sel)) {
                    viewModel.selectCategory(sel)
                }
            }
            selectedFeedCategory = null
            while (true) {
                isToddlerCoolingDown = prefs.isToddlerCoolingDown()
                cooldownRemainingMinutes = prefs.getToddlerCooldownRemainingMinutes()
                delay(1000L)
            }
        } else {
            isToddlerCoolingDown = false
            cooldownRemainingMinutes = 0
        }
    }

    LaunchedEffect(Unit) {
        viewModel.updateRemainingTime()
    }

    val showSwitcher = prefs.hasParentBackupSession() || viewModel.repository.isParentMode()

    Scaffold(
        topBar = {
            FamiSpaceTopBar(
                remainingMinutes = state.remainingMinutes,
                childName = prefs.loggedInName,
                isToddler = isToddler,
                unreadNotifications = unreadNotifications,
                onNotificationsClick = onNavigateToNotifications,
                showNotificationsButton = !isToddler,
                showProfileSwitcherButton = !isToddler && showSwitcher,
                onProfileSwitcherClick = onProfileSwitcherClick,
                onParentLockClick = onParentLockClick
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = PinkPrimary
                )
            } else if (state.errorMessage != null && state.categories.isEmpty() && state.allVideos.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Cannot connect to FamiSpace Server",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.errorMessage ?: "Check backend status or server URL",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.loadData() },
                        colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary)
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry")
                    }
                }
            } else if (isOlderKids) {
                OlderKidsHomeContent(
                    state = state,
                    categories = visibleCategories,
                    allVideos = visibleAllVideos,
                    favoriteIds = favoriteIds,
                    creatorUpsellDismissed = creatorUpsellDismissed,
                    onDismissCreatorUpsell = {
                        prefs.creatorUpsellDismissed = true
                        creatorUpsellDismissed = true
                    },
                    onSelectCategory = { viewModel.selectCategory(it) },
                    onVideoClick = onVideoClick,
                    onChannelClick = onChannelClick,
                    onShelfVideoClick = { item ->
                        viewModel.openShelfVideo(
                            item = item,
                            onNavigateToVideo = onVideoClick,
                            onBlockedMessage = { msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        )
                    },
                    onOpenChannelsTab = onOpenChannelsTab,
                    onParentLockClick = onParentLockClick
                )
            } else {
                PictureTopicHomeContent(
                    state = state,
                    categories = visibleCategories,
                    allVideos = visibleAllVideos,
                    selectedFeedCategory = selectedFeedCategory,
                    onSelectFeedCategory = { selectedFeedCategory = it },
                    isToddler = isToddler,
                    favoriteIds = favoriteIds,
                    isToddlerCoolingDown = isToddlerCoolingDown,
                    cooldownRemainingMinutes = cooldownRemainingMinutes,
                    onWakeToddlerTvClick = { showWakeGate = true },
                    onToddlerChannelClick = { topic ->
                        if (isToddlerCoolingDown) {
                            Toast.makeText(context, "Shhh... TV is napping 🌙", Toast.LENGTH_SHORT).show()
                        } else {
                            onToddlerChannelClick(topic)
                        }
                    },
                    onSelectCategory = { viewModel.selectCategory(it) },
                    onVideoClick = onVideoClick,
                    onChannelClick = onChannelClick,
                    onShelfVideoClick = { item ->
                        viewModel.openShelfVideo(
                            item = item,
                            onNavigateToVideo = onVideoClick,
                            onBlockedMessage = { msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        )
                    },
                    onParentLockClick = onParentLockClick
                )
            }
        }
    }

    if (showWakeGate) {
        ParentalGateDialog(
            onDismiss = { showWakeGate = false },
            verifyPin = { pin -> pin == prefs.parentPin },
            onSuccess = {
                showWakeGate = false
                prefs.wakeToddlerTv()
                isToddlerCoolingDown = false
                cooldownRemainingMinutes = 0
                scope.launch { viewModel.repository.wakeToddlerTvWithPin(prefs.parentPin) }
                Toast.makeText(context, "Toddler TV is awake! ☀️", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun ContinueWatchingShelf(
    videos: List<Video>,
    onVideoClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Continue Watching",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(videos, key = { "cw_${it.id}" }) { video ->
                Card(
                    modifier = Modifier
                        .width(196.dp)
                        .clickable { onVideoClick(video.id) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            AsyncImage(
                                model = video.thumbnailUrl,
                                contentDescription = video.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Resume",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = video.channelTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExternalVideoShelfRow(
    title: String,
    subtitle: String?,
    items: List<HomeShelfVideoDto>,
    watchedKeys: Set<String>,
    accentColor: Color,
    keyPrefix: String,
    onItemClick: (HomeShelfVideoDto) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { "${keyPrefix}_${it.youtubeVideoId}" }) { item ->
                val isWatched = item.youtubeVideoId in watchedKeys ||
                    (!item.curatedVideoId.isNullOrBlank() && item.curatedVideoId in watchedKeys)
                Card(
                    modifier = Modifier
                        .width(216.dp)
                        .clickable { onItemClick(item) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            AsyncImage(
                                model = item.thumbnailUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (!item.badgeLabel.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(accentColor.copy(alpha = 0.92f))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = item.badgeLabel,
                                        color = Color.Black,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (isWatched) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.72f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Watched ✓",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.channelTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CuratedShelfRow(
    title: String,
    subtitle: String? = null,
    videos: List<Video>,
    watchedKeys: Set<String>,
    keyPrefix: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    onVideoClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                TextButton(
                    onClick = onActionClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = actionLabel,
                        color = PinkPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(videos, key = { "${keyPrefix}_${it.id}" }) { video ->
                val isWatched = video.isWatchedIn(watchedKeys)
                Card(
                    modifier = Modifier
                        .width(210.dp)
                        .clickable { onVideoClick(video.id) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            AsyncImage(
                                model = video.thumbnailUrl,
                                contentDescription = video.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isWatched) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.72f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Watched ✓",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (video.duration > 0) {
                                val mins = video.duration / 60
                                val secs = video.duration % 60
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.72f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = String.format("%d:%02d", mins, secs),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = video.channelTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OlderKidsHomeContent(
    state: HomeUiState,
    categories: List<Category>,
    allVideos: List<Video>,
    favoriteIds: Set<String>,
    creatorUpsellDismissed: Boolean,
    onDismissCreatorUpsell: () -> Unit,
    onSelectCategory: (String?) -> Unit,
    onVideoClick: (String) -> Unit,
    onChannelClick: (String) -> Unit,
    onShelfVideoClick: (HomeShelfVideoDto) -> Unit,
    onOpenChannelsTab: () -> Unit,
    onParentLockClick: () -> Unit = {}
) {
    val selectedCat = state.selectedCategory
    val dailyPicks = remember(allVideos, state.watchedKeys) {
        val unwatched = allVideos.filterNot { it.isWatchedIn(state.watchedKeys) }
        (if (unwatched.size >= 4) unwatched else allVideos).take(8)
    }
    val spotlightCap = if (state.parentApprovedVideos.isNotEmpty() && state.trustedChannelVideos.isNotEmpty()) 0 else 1
    val spotlightRows = remember(categories, allVideos, state.dailySeed, spotlightCap) {
        if (spotlightCap == 0) {
            emptyList()
        } else {
            categories
                .map { cat -> cat to allVideos.filter { it.matchesCategory(cat.name) } }
                .filter { (_, list) -> list.size >= 3 }
                .sortedBy { (cat, _) -> calmDailyHash(state.dailySeed, "cat:${cat.name}") }
                .take(spotlightCap)
        }
    }
    val exploreFeed = remember(allVideos) {
        allVideos.take(40)
    }
    val (topicUnwatched, topicWatched) = remember(state.videos, state.watchedKeys) {
        state.videos.partition { !it.isWatchedIn(state.watchedKeys) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Compact Topic Filter Chips replace the nursery 2-col picture grid for Older Kids (7+)
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    CategoryChip(
                        name = "✨ For Today",
                        isSelected = selectedCat == null,
                        onClick = { onSelectCategory(null) }
                    )
                }
                items(categories, key = { "chip_${it.id}" }) { cat ->
                    CategoryChip(
                        name = "${topicEmojiForCategory(cat.name)} ${cat.name}",
                        isSelected = selectedCat == cat.name,
                        onClick = { onSelectCategory(cat.name) }
                    )
                }
            }
        }

        if (selectedCat == null) {
            if (state.continueWatchingVideos.isNotEmpty()) {
                item {
                    ContinueWatchingShelf(
                        videos = state.continueWatchingVideos,
                        onVideoClick = onVideoClick
                    )
                }
            }

            if (state.parentApprovedVideos.isNotEmpty()) {
                item {
                    ExternalVideoShelfRow(
                        title = "From Grown-Ups",
                        subtitle = null,
                        items = state.parentApprovedVideos,
                        watchedKeys = state.watchedKeys,
                        accentColor = GreenSuccess,
                        keyPrefix = "ok_parent",
                        onItemClick = onShelfVideoClick
                    )
                }
            }

            if (state.trustedChannelVideos.isNotEmpty()) {
                item {
                    ExternalVideoShelfRow(
                        title = "New From Your @Channels",
                        subtitle = null,
                        items = state.trustedChannelVideos,
                        watchedKeys = state.watchedKeys,
                        accentColor = CyanAccent,
                        keyPrefix = "ok_trusted",
                        onItemClick = onShelfVideoClick
                    )
                }
            } else if (!creatorUpsellDismissed && !state.isLoadingShelves && state.trustedChannelsCount == 0) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Want fresh creator uploads here?",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Subscribe to @SciShowKids or @NatGeoKids in Channels — once Trusted by a parent, new videos appear right here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenChannelsTab,
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text("Channels", fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = onDismissCreatorUpsell,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (dailyPicks.isNotEmpty()) {
                item {
                    CuratedShelfRow(
                        title = "Today's Fresh Picks",
                        subtitle = null,
                        videos = dailyPicks,
                        watchedKeys = state.watchedKeys,
                        keyPrefix = "ok_daily",
                        onVideoClick = onVideoClick
                    )
                }
            } else if (!state.isLoading && state.parentApprovedVideos.isEmpty() && state.trustedChannelVideos.isEmpty()) {
                item {
                    EmptyCuratedFeedCard(onParentLockClick = onParentLockClick)
                }
            }

            spotlightRows.forEach { (cat, catVideos) ->
                item(key = "spotlight_${cat.id}") {
                    CuratedShelfRow(
                        title = "${topicEmojiForCategory(cat.name)} ${cat.name}",
                        videos = catVideos.take(6),
                        watchedKeys = state.watchedKeys,
                        keyPrefix = "spot_${cat.id}",
                        actionLabel = "See all →",
                        onActionClick = { onSelectCategory(cat.name) },
                        onVideoClick = onVideoClick
                    )
                }
            }

            if (exploreFeed.isNotEmpty()) {
                item {
                    Text(
                        text = "Explore More Safe Videos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(exploreFeed, key = { "ok_feed_${it.id}" }) { video ->
                    VideoCard(
                        video = video,
                        onClick = { onVideoClick(video.id) },
                        isFavorite = video.id in favoriteIds,
                        onChannelClick = onChannelClick
                    )
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${topicEmojiForCategory(selectedCat)} $selectedCat",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = { onSelectCategory(null) }) {
                        Text("Reset", color = PinkPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (state.isLoadingTopicVideos) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PinkPrimary)
                    }
                }
            } else if (state.videos.isEmpty()) {
                item {
                    Text(
                        text = "No videos for this topic yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else {
                items(topicUnwatched, key = { "ok_top_unw_${it.id}" }) { video ->
                    VideoCard(
                        video = video,
                        onClick = { onVideoClick(video.id) },
                        isFavorite = video.id in favoriteIds,
                        onChannelClick = onChannelClick
                    )
                }
                if (topicWatched.isNotEmpty()) {
                    item {
                        Text(
                            text = "Watch Again (${topicWatched.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(topicWatched, key = { "ok_top_w_${it.id}" }) { video ->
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

@Composable
private fun PictureTopicHomeContent(
    state: HomeUiState,
    categories: List<Category>,
    allVideos: List<Video>,
    selectedFeedCategory: String?,
    onSelectFeedCategory: (String?) -> Unit,
    isToddler: Boolean,
    favoriteIds: Set<String>,
    isToddlerCoolingDown: Boolean = false,
    cooldownRemainingMinutes: Int = 0,
    onWakeToddlerTvClick: () -> Unit = {},
    onToddlerChannelClick: (String) -> Unit = {},
    onSelectCategory: (String) -> Unit,
    onVideoClick: (String) -> Unit,
    onChannelClick: (String) -> Unit,
    onShelfVideoClick: (HomeShelfVideoDto) -> Unit = {},
    onParentLockClick: () -> Unit = {}
) {
    val selectedCat = state.selectedCategory
    var selectedToddlerPlaylistId by remember { mutableStateOf<String?>(null) }
    val selectedToddlerPlaylist = remember(isToddler, selectedToddlerPlaylistId, state.toddlerPlaylists) {
        if (!isToddler || selectedToddlerPlaylistId == null) null
        else state.toddlerPlaylists.firstOrNull { (it.id ?: it.topic) == selectedToddlerPlaylistId }
    }
    val tileColors = listOf(PinkPrimary, CyanAccent, MintSuccess, YellowWarning, BlueSecondary)
    val filteredFeedVideos = remember(allVideos, selectedFeedCategory) {
        val base = if (selectedFeedCategory == null) allVideos else allVideos.filter { it.matchesCategory(selectedFeedCategory) }
        base.take(40)
    }
    val (topicUnwatched, topicWatched) = remember(state.videos, state.watchedKeys) {
        state.videos.partition { !it.isWatchedIn(state.watchedKeys) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (selectedCat == null) {
            if (!isToddler && state.continueWatchingVideos.isNotEmpty()) {
                item {
                    ContinueWatchingShelf(
                        videos = state.continueWatchingVideos,
                        onVideoClick = onVideoClick
                    )
                }
            }

            if (!isToddler && state.parentApprovedVideos.isNotEmpty()) {
                item {
                    ExternalVideoShelfRow(
                        title = "From Grown-Ups",
                        subtitle = null,
                        items = state.parentApprovedVideos,
                        watchedKeys = state.watchedKeys,
                        accentColor = GreenSuccess,
                        keyPrefix = "yk_parent",
                        onItemClick = onShelfVideoClick
                    )
                }
            }

            if (!isToddler && state.trustedChannelVideos.isNotEmpty()) {
                item {
                    ExternalVideoShelfRow(
                        title = "New From Your @Channels",
                        subtitle = null,
                        items = state.trustedChannelVideos,
                        watchedKeys = state.watchedKeys,
                        accentColor = CyanAccent,
                        keyPrefix = "yk_trusted",
                        onItemClick = onShelfVideoClick
                    )
                }
            }

            if (!isToddler || selectedToddlerPlaylist == null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                ) {
                    Text(
                        text = if (isToddler) "Playlists 📺" else "Pick a Topic",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (isToddler) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Tap a playlist to see its videos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            }

            if (isToddler && isToddlerCoolingDown) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "🌙 Shhh... TV is Napping",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "Back in $cooldownRemainingMinutes minute${if (cooldownRemainingMinutes == 1) "" else "s"}. Time to play with blocks or read a book!",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE0E7FF)
                            )
                            OutlinedButton(
                                onClick = onWakeToddlerTvClick,
                                shape = RoundedCornerShape(99.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFDE68A))
                            ) {
                                Text("🔑 Parent: Wake Up TV", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (isToddler && selectedToddlerPlaylist != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedButton(
                                onClick = { selectedToddlerPlaylistId = null },
                                shape = RoundedCornerShape(99.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("← Back", fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = selectedToddlerPlaylist.displayTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isToddlerCoolingDown && selectedToddlerPlaylist.videos.isNotEmpty()) {
                            Button(
                                onClick = {
                                    onToddlerChannelClick(selectedToddlerPlaylist.id ?: selectedToddlerPlaylist.topic)
                                },
                                shape = RoundedCornerShape(99.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("▶ Play Loop", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (selectedToddlerPlaylist.videos.isEmpty()) {
                    item {
                        Text(
                            text = "No videos in this playlist yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                } else {
                    items(selectedToddlerPlaylist.videos, key = { "tod_pl_vid_${it.id}" }) { video ->
                        VideoCard(
                            video = video,
                            onClick = { onVideoClick(video.id) },
                            isFavorite = video.id in favoriteIds,
                            onChannelClick = onChannelClick
                        )
                    }
                }
            } else if (isToddler) {
                if (state.toddlerPlaylists.isEmpty() && !state.isLoading) {
                    item {
                        EmptyCuratedFeedCard(onParentLockClick = onParentLockClick)
                    }
                }
                items(state.toddlerPlaylists, key = { "tod_pl_${it.id ?: it.topic}" }) { pl ->
                    val coverImg: String? = pl.thumbnailUrl?.takeIf { it.isNotBlank() }
                        ?: pl.videos.firstOrNull()?.thumbnailUrl?.takeIf { it.isNotBlank() }
                    val videoCount = pl.videos.size
                    val isTvMode = !pl.mode.equals("ON_DEMAND", ignoreCase = true)
                    val modeBadge = if (isTvMode) "📺 TV Mode" else "🎬 On-Demand"
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isTvMode && !isToddlerCoolingDown && pl.videos.isNotEmpty()) {
                                    onToddlerChannelClick(pl.id ?: pl.topic)
                                } else {
                                    selectedToddlerPlaylistId = pl.id ?: pl.topic
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .background(Color(0xFF0F172A)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (coverImg != null) {
                                    AsyncImage(
                                        model = coverImg,
                                        contentDescription = pl.displayTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.PlaylistPlay,
                                        contentDescription = null,
                                        tint = PinkPrimary,
                                        modifier = Modifier.size(48.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp)
                                        .background(Color(0xD10F172A), RoundedCornerShape(99.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (isTvMode) "📺 TV" else "🎬 On-Demand",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (isToddlerCoolingDown) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .background(Color(0xDB0F172A), RoundedCornerShape(99.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "😴 Napping",
                                            color = Color(0xFF93C5FD),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .background(Color(0xD10F172A), RoundedCornerShape(99.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "$videoCount video${if (videoCount == 1) "" else "s"}",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = pl.displayTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$videoCount video${if (videoCount == 1) "" else "s"} • $modeBadge",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BlueSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            } else {
            val rows = categories.chunked(2)
            if (rows.isEmpty() && !state.isLoading && allVideos.isEmpty() && state.parentApprovedVideos.isEmpty() && state.trustedChannelVideos.isEmpty()) {
                item {
                    EmptyCuratedFeedCard(onParentLockClick = onParentLockClick)
                }
            }
            items(rows.size) { rowIndex ->
                val pair = rows[rowIndex]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEachIndexed { colIndex, category ->
                        val accent = tileColors[(rowIndex * 2 + colIndex) % tileColors.size]
                        val imgModel = topicImageForCategory(category.name, state.allVideos, isToddler)
                        val topicLabel = displayTopicLabel(category.name, isToddler)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(if (isToddler) 154.dp else 138.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    width = 1.5.dp,
                                    color = accent.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .clickable {
                                    if (isToddler) {
                                        onToddlerChannelClick(category.name)
                                    } else {
                                        onSelectCategory(category.name)
                                    }
                                }
                        ) {
                            AsyncImage(
                                model = imgModel,
                                contentDescription = topicLabel,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = if (isToddler) {
                                                listOf(
                                                    Color.Black.copy(alpha = 0.0f),
                                                    Color.Black.copy(alpha = 0.14f),
                                                    Color.Black.copy(alpha = 0.78f)
                                                )
                                            } else {
                                                listOf(
                                                    Color.Black.copy(alpha = 0.08f),
                                                    Color.Black.copy(alpha = 0.35f),
                                                    Color.Black.copy(alpha = 0.85f)
                                                )
                                            }
                                        )
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = topicEmojiForCategory(category.name, isToddler),
                                    fontSize = if (isToddler) 22.sp else 18.sp
                                )
                            }
                            Text(
                                text = topicLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            }

            if (!isToddler && allVideos.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Safe Videos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                CategoryChip(
                                    name = "All Videos",
                                    isSelected = selectedFeedCategory == null,
                                    onClick = { onSelectFeedCategory(null) }
                                )
                            }
                            items(categories) { cat ->
                                CategoryChip(
                                    name = displayTopicLabel(cat.name, isToddler = false),
                                    isSelected = selectedFeedCategory == cat.name,
                                    onClick = {
                                        onSelectFeedCategory(if (selectedFeedCategory == cat.name) null else cat.name)
                                    }
                                )
                            }
                        }
                    }
                }

                items(filteredFeedVideos, key = { "feed_${it.id}" }) { video ->
                    VideoCard(
                        video = video,
                        onClick = { onVideoClick(video.id) },
                        isFavorite = video.id in favoriteIds,
                        onChannelClick = onChannelClick
                    )
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onSelectCategory(selectedCat) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "All Topics",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("All Topics", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "${topicEmojiForCategory(selectedCat, isToddler)} ${displayTopicLabel(selectedCat, isToddler)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            if (state.isLoadingTopicVideos) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PinkPrimary)
                    }
                }
            } else if (state.videos.isEmpty()) {
                item {
                    Text(
                        text = "No videos for this topic yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else {
                items(topicUnwatched, key = { "yk_top_unw_${it.id}" }) { video ->
                    VideoCard(
                        video = video,
                        onClick = { onVideoClick(video.id) },
                        isFavorite = video.id in favoriteIds,
                        onChannelClick = onChannelClick
                    )
                }
                if (topicWatched.isNotEmpty()) {
                    item {
                        Text(
                            text = "Watch Again (${topicWatched.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(topicWatched, key = { "yk_top_w_${it.id}" }) { video ->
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

private fun topicImageForCategory(
    name: String,
    allVideos: List<Video>,
    isToddler: Boolean = false
): Any {
    val lower = name.lowercase()
    if (isToddler) {
        when {
            lower.contains("animal") || lower.contains("nature") -> return R.drawable.topic_toddler_animals
            lower.contains("cartoon") || lower.contains("fun") -> return R.drawable.topic_toddler_cartoons
            lower.contains("craft") || lower.contains("art") -> return R.drawable.topic_toddler_art
            lower.contains("yoga") || lower.contains("active") -> return R.drawable.topic_toddler_dance
            lower.contains("learn") || lower.contains("abc") -> return R.drawable.topic_toddler_abcs
            lower.contains("music") || lower.contains("rhyme") -> return R.drawable.topic_toddler_music
            lower.contains("stor") || lower.contains("read") -> return R.drawable.topic_toddler_stories
        }
    }
    val preset = when {
        lower.contains("animal") || lower.contains("nature") -> "https://images.unsplash.com/photo-1534447677768-be436bb09401?w=600&h=400&fit=crop"
        lower.contains("cartoon") || lower.contains("fun") -> "https://images.unsplash.com/photo-1587654780291-39c9404d746b?w=600&h=400&fit=crop"
        lower.contains("craft") || lower.contains("art") -> "https://images.unsplash.com/photo-1513364776144-60967b0f800f?w=600&h=400&fit=crop"
        lower.contains("discovery") || lower.contains("world") -> "https://images.unsplash.com/photo-1451187580459-43490279c0fa?w=600&h=400&fit=crop"
        lower.contains("yoga") || lower.contains("active") -> "https://images.unsplash.com/photo-1544367567-0f2fcb009e0b?w=600&h=400&fit=crop"
        lower.contains("learn") || lower.contains("abc") -> "https://images.unsplash.com/photo-1503676260728-1c00da094a0b?w=600&h=400&fit=crop"
        lower.contains("music") || lower.contains("rhyme") -> "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=600&h=400&fit=crop"
        lower.contains("science") || lower.contains("space") -> "https://images.unsplash.com/photo-1446776811953-b23d57bd21aa?w=600&h=400&fit=crop"
        lower.contains("math") || lower.contains("coding") -> "https://images.unsplash.com/photo-1515879218367-8466d910aaa4?w=600&h=400&fit=crop"
        lower.contains("stor") || lower.contains("read") -> "https://images.unsplash.com/photo-1512820790803-83ca734da794?w=600&h=400&fit=crop"
        lower.contains("game") || lower.contains("gaming") -> "https://images.unsplash.com/photo-1550745165-9bc0b252726f?w=600&h=400&fit=crop"
        lower.contains("hobb") || lower.contains("diy") -> "https://images.unsplash.com/photo-1581092160607-ee22621dd758?w=600&h=400&fit=crop"
        lower.contains("sport") || lower.contains("outdoor") -> "https://images.unsplash.com/photo-1579952363873-27f3bade9f55?w=600&h=400&fit=crop"
        lower.contains("cook") || lower.contains("bak") -> "https://images.unsplash.com/photo-1556910103-1c02745aae4d?w=600&h=400&fit=crop"
        else -> null
    }
    return preset
        ?: allVideos.firstOrNull { it.category.equals(name, ignoreCase = true) }?.thumbnailUrl
        ?: "https://images.unsplash.com/photo-1579202673506-ca3ce28943ef?w=600&h=400&fit=crop"
}

private val TODDLER_TOPIC_NAMES = setOf(
    "cartoons & fun",
    "learning & abcs",
    "music & rhymes",
    "animals & nature",
    "art & crafts",
    "stories & reading",
    "kids yoga & active"
)

private fun isToddlerAppropriateCategory(name: String): Boolean {
    return name.trim().lowercase() in TODDLER_TOPIC_NAMES
}

private fun displayTopicLabel(name: String, isToddler: Boolean): String {
    if (!isToddler) return name
    return when (name.trim().lowercase()) {
        "music & rhymes" -> "Songs & Rhymes"
        "animals & nature" -> "Cute Animals"
        "cartoons & fun" -> "Cartoons & Fun"
        "learning & abcs" -> "ABCs & Colors"
        "stories & reading" -> "Bedtime Stories"
        "art & crafts" -> "Colors & Play"
        "kids yoga & active" -> "Sing & Dance"
        else -> name
    }
}

private fun topicEmojiForCategory(name: String, isToddler: Boolean = false): String {
    val lower = name.lowercase()
    if (isToddler) {
        return when {
            lower.contains("animal") || lower.contains("nature") -> "🐶"
            lower.contains("cartoon") || lower.contains("fun") -> "🧸"
            lower.contains("craft") || lower.contains("art") -> "🎨"
            lower.contains("yoga") || lower.contains("active") -> "🤸"
            lower.contains("learn") || lower.contains("abc") -> "🔤"
            lower.contains("music") || lower.contains("rhyme") -> "🎵"
            lower.contains("stor") || lower.contains("read") -> "📖"
            else -> "🎬"
        }
    }
    return when {
        lower.contains("animal") || lower.contains("nature") -> "🦁"
        lower.contains("cartoon") || lower.contains("fun") -> "🎨"
        lower.contains("craft") || lower.contains("art") -> "✂️"
        lower.contains("discovery") || lower.contains("world") -> "🌍"
        lower.contains("yoga") || lower.contains("active") -> "🤸"
        lower.contains("learn") || lower.contains("abc") -> "📚"
        lower.contains("music") || lower.contains("rhyme") -> "🎵"
        lower.contains("science") || lower.contains("space") -> "🚀"
        lower.contains("math") || lower.contains("coding") -> "🔢"
        lower.contains("stor") || lower.contains("read") -> "📖"
        lower.contains("game") || lower.contains("gaming") -> "🎮"
        lower.contains("hobb") || lower.contains("diy") -> "🛠️"
        lower.contains("sport") || lower.contains("outdoor") -> "⚽"
        lower.contains("cook") || lower.contains("bak") -> "🧁"
        else -> "🎬"
    }
}

@Composable
private fun EmptyCuratedFeedCard(
    onParentLockClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = "🎬", fontSize = 40.sp)
            Text(
                text = "No Videos Curated Yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Ask a grown-up to choose a Team FamiSpace recommended playlist or add curated videos for this profile.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onParentLockClick,
                colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                shape = RoundedCornerShape(99.dp)
            ) {
                Text("Parent Setup (PIN)", fontWeight = FontWeight.Bold)
            }
        }
    }
}
