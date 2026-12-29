package com.famispace.app.ui.screens.parental

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.famispace.app.ui.components.AgeGroupFeatureCard
import com.famispace.app.ui.components.CULTURE_OPTIONS_WITH_FLAGS
import com.famispace.app.ui.components.LANGUAGE_OPTIONS_WITH_FLAGS
import com.famispace.app.ui.components.PlaylistThumbnailCarousel
import com.famispace.app.ui.components.isMultiOptionSelected
import com.famispace.app.ui.components.toggleMultiSelection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.famispace.app.R
import com.famispace.app.data.model.Channel
import com.famispace.app.data.model.ChildCurationDataDto
import com.famispace.app.data.model.GlobalParentalControlsDto
import com.famispace.app.data.model.KidActivityHistoryData
import com.famispace.app.data.model.PairCodeDto
import com.famispace.app.data.model.ParentChildDto
import com.famispace.app.data.model.ParentVideoRequestDto
import com.famispace.app.data.model.Playlist
import com.famispace.app.data.model.Video
import com.famispace.app.data.model.WeeklyInsightsDataDto
import com.famispace.app.data.model.displaySubtitle
import com.famispace.app.data.repository.FamiSpaceRepository
import com.famispace.app.ui.components.ChildAvatarImage
import com.famispace.app.ui.components.FamilyLinkTipsCard
import com.famispace.app.ui.components.LocalIsDarkTheme
import com.famispace.app.ui.components.ShareYouTubeApproveSheet
import com.famispace.app.ui.components.YouTubeIFramePlayer
import com.famispace.app.ui.components.childDefaultAvatar
import com.famispace.app.ui.components.famiSpaceBackground
import com.famispace.app.ui.theme.BlueSecondary
import com.famispace.app.ui.theme.GreenSuccess
import com.famispace.app.ui.theme.PinkLight
import com.famispace.app.ui.theme.PinkPrimary
import com.famispace.app.ui.theme.YellowWarning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentDashboardScreen(
    repository: FamiSpaceRepository,
    activeSection: Int = 0, // 0 = Approvals, 1 = My Kids, 2 = Controls
    onOpenProfilePicker: () -> Unit = {},
    onWatchAsChild: () -> Unit = {},
    onOpenAddChildImmediately: Boolean = false,
    onPendingCountChanged: (Int) -> Unit = {},
    onLogout: () -> Unit,
    unreadNotifications: Int = 0,
    onOpenNotifications: () -> Unit = {}
) {
    val prefs = repository.getPreferences()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(true) }
    var children by remember { mutableStateOf<List<ParentChildDto>>(emptyList()) }
    var videoRequests by remember { mutableStateOf<List<ParentVideoRequestDto>>(emptyList()) }
    var globalControls by remember { mutableStateOf(GlobalParentalControlsDto()) }
    var childForInsights by remember { mutableStateOf<ParentChildDto?>(null) }
    var weeklyInsights by remember { mutableStateOf<WeeklyInsightsDataDto?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var isAddingChild by remember { mutableStateOf(onOpenAddChildImmediately) }
    var newlyCreatedChildReady by remember { mutableStateOf<Pair<ParentChildDto, Int>?>(null) }
    var shareTipDismissed by remember { mutableStateOf(prefs.shareTipDismissed) }
    var childToEdit by remember { mutableStateOf<ParentChildDto?>(null) }
    var childForCuration by remember { mutableStateOf<ParentChildDto?>(null) }
    var childForActivityHistory by remember { mutableStateOf<ParentChildDto?>(null) }
    var childToDelete by remember { mutableStateOf<ParentChildDto?>(null) }
    var busyRequestId by remember { mutableStateOf<String?>(null) }
    var videoRequestToPreview by remember { mutableStateOf<ParentVideoRequestDto?>(null) }
    var pairCodeDialog by remember { mutableStateOf<PairCodeDto?>(null) }
    var isGeneratingPairCodeForId by remember { mutableStateOf<String?>(null) }
    var isSwitchingChildId by remember { mutableStateOf<String?>(null) }
    var showShareYouTubeSheet by remember { mutableStateOf(false) }
    var avatarUploadTargetChildId by remember { mutableStateOf<String?>(null) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val targetId = avatarUploadTargetChildId
        avatarUploadTargetChildId = null
        if (uri != null && targetId != null) {
            scope.launch {
                val dataUrl = withContext(Dispatchers.IO) {
                    compressAvatarUriToDataUrl(context, uri)
                }
                if (dataUrl == null) {
                    Toast.makeText(context, "Unable to process image", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                repository.updateChildAvatar(targetId, dataUrl)
                    .onSuccess { updated ->
                        children = children.map { if (it.id == updated.id) updated else it }
                        prefs.saveCachedChildren(children)
                        Toast.makeText(context, "Avatar updated!", Toast.LENGTH_SHORT).show()
                    }
                    .onFailure { err ->
                        Toast.makeText(context, err.message ?: "Failed to upload avatar", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    fun loadDashboard() {
        scope.launch {
            isLoading = true
            errorMessage = null
            val childrenDef = async { repository.getParentChildren() }
            val requestsDef = async { repository.getParentVideoRequests() }
            val globalDef = async { repository.getParentGlobalControls() }
            val insightsDef = async { repository.getParentWeeklyInsights() }
            val cRes = childrenDef.await()
            val rRes = requestsDef.await()
            val gRes = globalDef.await()
            val iRes = insightsDef.await()
            cRes.onSuccess { children = it }
                .onFailure { errorMessage = it.message }
            rRes.onSuccess { videoRequests = it }
                .onFailure { if (errorMessage == null) errorMessage = it.message }
            gRes.onSuccess { globalControls = it }
            iRes.onSuccess { weeklyInsights = it }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadDashboard()
    }

    val pendingCount = videoRequests.count { it.status == "PENDING" }
    LaunchedEffect(pendingCount) {
        onPendingCountChanged(pendingCount)
    }

    if (isAddingChild) {
        AddChildAccountView(
            repository = repository,
            onBack = { isAddingChild = false },
            onSubmit = { name, ageRating, birthday, gender, religion, contentLanguage, curatedPlaylistIds, curatedChannelIds, onDone ->
                scope.launch {
                    val res = repository.registerParentChild(
                        email = null,
                        name = name,
                        password = null,
                        ageRating = ageRating,
                        birthday = birthday,
                        gender = gender,
                        religion = religion,
                        contentLanguage = contentLanguage,
                        curatedPlaylistIds = curatedPlaylistIds,
                        curatedChannelIds = curatedChannelIds
                    )
                    res.onSuccess { newChild ->
                        children = listOf(newChild) + children
                        prefs.saveCachedChildren(children)
                        isAddingChild = false
                        if (curatedPlaylistIds.isEmpty() && curatedChannelIds.isEmpty()) {
                            childForCuration = newChild
                        } else {
                            newlyCreatedChildReady = newChild to (curatedPlaylistIds.size + curatedChannelIds.size)
                        }
                        Toast.makeText(context, "${newChild.name}'s profile is ready!", Toast.LENGTH_SHORT).show()
                        onDone(null)
                    }.onFailure { err ->
                        onDone(err.message ?: "Failed to create child profile")
                    }
                }
            }
        )
        return
    }

    newlyCreatedChildReady?.let { (readyChild, starterCount) ->
        ChildReadyToWatchView(
            child = readyChild,
            starterPackCount = starterCount,
            isSwitching = isSwitchingChildId == readyChild.id,
            onStartWatching = {
                isSwitchingChildId = readyChild.id
                scope.launch {
                    val res = repository.switchToChildProfile(readyChild.id)
                    isSwitchingChildId = null
                    res.onSuccess {
                        newlyCreatedChildReady = null
                        onWatchAsChild()
                    }.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Unable to switch profile", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onOpenShareApprove = {
                showShareYouTubeSheet = true
            },
            onOpenDashboard = {
                newlyCreatedChildReady = null
            }
        )
        if (showShareYouTubeSheet) {
            ShareYouTubeApproveSheet(
                initialSharedText = "",
                repository = repository,
                onDismiss = { showShareYouTubeSheet = false },
                onApproved = { loadDashboard() }
            )
        }
        return
    }

    childForInsights?.let { targetChild ->
        val childInsight = weeklyInsights?.children?.firstOrNull { it.childId == targetChild.id }
        ChildInsightsDialog(
            child = targetChild,
            insight = childInsight,
            allowFullInsights = weeklyInsights?.allowWeeklyInsights == true,
            onDismiss = { childForInsights = null }
        )
    }

    if (childForCuration != null) {
        val target = childForCuration!!
        CurateChildVideosView(
            child = target,
            repository = repository,
            onChildUpdated = { plIds, chIds, vidIds ->
                val updatedChild = target.copy(
                    curatedPlaylistIds = plIds,
                    curatedChannelIds = chIds,
                    curatedVideoIds = vidIds
                )
                childForCuration = updatedChild
                children = children.map { if (it.id == target.id) updatedChild else it }
                prefs.saveCachedChildren(children)
            },
            onBack = { childForCuration = null }
        )
        return
    }

    if (childForActivityHistory != null) {
        ChildActivityHistoryView(
            child = childForActivityHistory!!,
            repository = repository,
            onPreviewVideo = { videoRequestToPreview = it },
            onBack = { childForActivityHistory = null }
        )
        if (videoRequestToPreview != null) {
            val req = videoRequestToPreview!!
            ParentVideoPreviewDialog(
                request = req,
                isPending = req.status == "PENDING",
                isBusy = busyRequestId == req.id,
                onDismiss = { videoRequestToPreview = null },
                onDecide = { id, dec ->
                    busyRequestId = id
                    scope.launch {
                        val res = repository.decideParentVideoRequest(id, dec)
                        busyRequestId = null
                        res.onSuccess { updated ->
                            videoRequests = videoRequests.map { if (it.id == id) updated else it }
                            videoRequestToPreview = null
                        }
                    }
                }
            )
        }
        return
    }

    if (childToEdit != null) {
        val target = childToEdit!!
        EditChildControlsView(
            child = target,
            globalControls = globalControls,
            onBack = { childToEdit = null },
            onWakeToddlerTv = { onDone ->
                scope.launch {
                    val res = repository.wakeChildToddlerTv(target.id)
                    res.onSuccess {
                        Toast.makeText(context, "Toddler TV woken up for ${target.name}!", Toast.LENGTH_SHORT).show()
                        onDone(null)
                    }.onFailure { err ->
                        onDone(err.message ?: "Failed to wake Toddler TV")
                    }
                }
            },
            onSave = { overrides, onDone ->
                scope.launch {
                    val res = repository.updateParentChildOverrides(target.id, overrides)
                    res.onSuccess { updated ->
                        children = children.map { if (it.id == target.id) updated else it }
                        childToEdit = null
                        Toast.makeText(context, "Updated controls for ${target.name}", Toast.LENGTH_SHORT).show()
                        onDone(null)
                    }.onFailure { err ->
                        onDone(err.message ?: "Failed to update overrides")
                    }
                }
            }
        )
        return
    }

    val pullRefreshState = rememberPullToRefreshState()
    if (pullRefreshState.isRefreshing) {
        LaunchedEffect(true) {
            loadDashboard()
        }
    }
    LaunchedEffect(isLoading) {
        if (!isLoading && pullRefreshState.isRefreshing) {
            pullRefreshState.endRefresh()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(PinkPrimary)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "PARENT",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = prefs.loggedInName.ifBlank { "Parent Mode" },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenProfilePicker) {
                        Icon(
                            imageVector = Icons.Default.People,
                            contentDescription = "Who's Watching?",
                            tint = PinkPrimary
                        )
                    }
                    IconButton(onClick = onOpenNotifications) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifications > 0) {
                                    Badge {
                                        Text(if (unreadNotifications > 9) "9+" else unreadNotifications.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                )
            )
        },
        floatingActionButton = {
            if (activeSection == 1) {
                FloatingActionButton(
                    onClick = { isAddingChild = true },
                    containerColor = PinkPrimary,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Add Child Profile")
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .famiSpaceBackground()
                .padding(paddingValues)
                .nestedScroll(pullRefreshState.nestedScrollConnection)
        ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            if (errorMessage != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PinkPrimary.copy(alpha = 0.12f))
                ) {
                    Text(
                        text = errorMessage!!,
                        color = PinkLight,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PinkPrimary)
                }
            } else {
                when (activeSection) {
                    0 -> VideoRequestsTab(
                        requests = videoRequests,
                        busyRequestId = busyRequestId,
                        showShareTip = !shareTipDismissed,
                        onDismissShareTip = {
                            shareTipDismissed = true
                            prefs.shareTipDismissed = true
                        },
                        onOpenShareApprove = { showShareYouTubeSheet = true },
                        onPreviewVideo = { videoRequestToPreview = it },
                        onDecide = { requestId, decision ->
                            busyRequestId = requestId
                            scope.launch {
                                val res = repository.decideParentVideoRequest(requestId, decision)
                                busyRequestId = null
                                res.onSuccess { updated ->
                                    videoRequests = videoRequests.map {
                                        if (it.id == requestId) updated else it
                                    }
                                    Toast.makeText(
                                        context,
                                        if (decision == "APPROVED") "Video approved" else "Request declined",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        err.message ?: "Failed to update request",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    )

                    1 -> MyKidsTab(
                        children = children,
                        weeklyInsights = weeklyInsights,
                        isGeneratingPairCodeForId = isGeneratingPairCodeForId,
                        isSwitchingChildId = isSwitchingChildId,
                        onAddChild = { isAddingChild = true },
                        onWatchAsChild = { child ->
                            isSwitchingChildId = child.id
                            scope.launch {
                                val res = repository.switchToChildProfile(child.id)
                                isSwitchingChildId = null
                                res.onSuccess { onWatchAsChild() }
                                    .onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Unable to switch profile", Toast.LENGTH_SHORT).show()
                                    }
                            }
                        },
                        onPairDevice = { child ->
                            isGeneratingPairCodeForId = child.id
                            scope.launch {
                                val res = repository.generateChildPairCode(child.id)
                                isGeneratingPairCodeForId = null
                                res.onSuccess { dto -> pairCodeDialog = dto }
                                    .onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Unable to generate pairing code", Toast.LENGTH_SHORT).show()
                                    }
                            }
                        },
                        onViewInsights = { childForInsights = it },
                        onViewHistory = { childForActivityHistory = it },
                        onCurateVideos = { childForCuration = it },
                        onEditOverrides = { childToEdit = it },
                        onDeleteChild = { childToDelete = it },
                        onUploadChildAvatar = { target ->
                            avatarUploadTargetChildId = target.id
                            avatarPickerLauncher.launch("image/*")
                        }
                    )

                    else -> ControlsTab(
                        repository = repository,
                        globalControls = globalControls,
                        onSaveGlobal = { updated, onDone ->
                            scope.launch {
                                val res = repository.updateParentGlobalControls(updated)
                                res.onSuccess { saved ->
                                    globalControls = saved
                                    loadDashboard()
                                    Toast.makeText(context, "Global controls saved for all kids", Toast.LENGTH_SHORT).show()
                                    onDone()
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Failed to save global controls", Toast.LENGTH_SHORT).show()
                                    onDone()
                                }
                            }
                        },
                        onOpenProfilePicker = onOpenProfilePicker,
                        onLogout = onLogout
                    )
                }
            }
        }
        PullToRefreshContainer(
            state = pullRefreshState,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        }
    }

    if (pairCodeDialog != null) {
        val info = pairCodeDialog!!
        val formattedCode = if (info.code.length == 6) {
            "${info.code.take(3)} ${info.code.drop(3)}"
        } else {
            info.code
        }
        AlertDialog(
            onDismissRequest = { pairCodeDialog = null },
            title = { Text("Pair ${info.childName}'s Device", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "On the child's Android phone or tablet, tap \"Pair Kid Device\" on the login screen and enter:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = PinkPrimary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formattedCode,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 4.sp,
                            color = PinkPrimary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                    Text(
                        text = "Single-use code • Expires in 10 minutes",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Tip: After pairing, block YouTube & browsers in Family Link so this device stays FamiSpace-only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BlueSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { pairCodeDialog = null },
                    colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (childToDelete != null) {
        val target = childToDelete!!
        AlertDialog(
            onDismissRequest = { childToDelete = null },
            title = { Text("Remove Child Profile?") },
            text = { Text("Remove ${target.name} from your family?") },
            confirmButton = {
                Button(
                    onClick = {
                        childToDelete = null
                        scope.launch {
                            val res = repository.deleteParentChild(target.id)
                            res.onSuccess {
                                children = children.filterNot { it.id == target.id }
                                Toast.makeText(context, "Child account removed", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Failed to remove", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { childToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (videoRequestToPreview != null) {
        val req = videoRequestToPreview!!
        ParentVideoPreviewDialog(
            request = req,
            isPending = req.status == "PENDING",
            isBusy = busyRequestId == req.id,
            onDismiss = { videoRequestToPreview = null },
            onDecide = { id, dec ->
                busyRequestId = id
                scope.launch {
                    val res = repository.decideParentVideoRequest(id, dec)
                    busyRequestId = null
                    res.onSuccess { updated ->
                        videoRequests = videoRequests.map {
                            if (it.id == id) updated else it
                        }
                        videoRequestToPreview = null
                        Toast.makeText(
                            context,
                            if (dec == "APPROVED") "Video approved" else "Request declined",
                            Toast.LENGTH_SHORT
                        ).show()
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.message ?: "Failed to update request",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )
    }

    if (showShareYouTubeSheet) {
        ShareYouTubeApproveSheet(
            initialSharedText = "",
            repository = repository,
            onDismiss = { showShareYouTubeSheet = false },
            onApproved = { loadDashboard() }
        )
    }
}

@Composable
private fun VideoRequestsTab(
    requests: List<ParentVideoRequestDto>,
    busyRequestId: String?,
    showShareTip: Boolean = false,
    onDismissShareTip: () -> Unit = {},
    onOpenShareApprove: () -> Unit,
    onPreviewVideo: (ParentVideoRequestDto) -> Unit,
    onDecide: (String, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showShareTip) {
            item(key = "share_youtube_hero_tip") {
                ShareYouTubeTipCard(
                    onTryPaste = onOpenShareApprove,
                    onDismiss = onDismissShareTip
                )
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PinkPrimary.copy(alpha = 0.08f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenShareApprove() }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(PinkPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Approve a YouTube Video or @Channel",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Paste a link here — or tap Share → FamiSpace from the YouTube app",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (requests.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.CheckCircleOutline,
                            contentDescription = null,
                            tint = GreenSuccess,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Pending Requests",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "When your child searches YouTube for a new video, their request will appear here for approval.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(requests, key = { it.id }) { req ->
            val isPending = req.status == "PENDING"
            val statusColor = when (req.status) {
                "APPROVED" -> GreenSuccess
                "REJECTED" -> PinkLight
                else -> YellowWarning
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (req.thumbnailUrl.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(width = 104.dp, height = 62.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onPreviewVideo(req) }
                            ) {
                                AsyncImage(
                                    model = req.thumbnailUrl,
                                    contentDescription = req.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.35f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Preview Video",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = req.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${req.channelTitle} • Requested by ${req.kidName.ifBlank { req.kidEmail }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(statusColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = req.status,
                                    color = statusColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    val isRejected = req.status.equals("REJECTED", ignoreCase = true)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onPreviewVideo(req) },
                            modifier = if (isPending || isRejected) Modifier.weight(1f) else Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Preview")
                        }
                        if (isPending) {
                            OutlinedButton(
                                onClick = { onDecide(req.id, "REJECTED") },
                                enabled = busyRequestId != req.id,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Decline")
                            }
                            Button(
                                onClick = { onDecide(req.id, "APPROVED") },
                                enabled = busyRequestId != req.id,
                                colors = ButtonDefaults.buttonColors(containerColor = GreenSuccess),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Approve", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        } else if (isRejected) {
                            Button(
                                onClick = { onDecide(req.id, "APPROVED") },
                                enabled = busyRequestId != req.id,
                                colors = ButtonDefaults.buttonColors(containerColor = GreenSuccess),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Approve", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentVideoPreviewDialog(
    request: ParentVideoRequestDto,
    isPending: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onDecide: (String, String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = PinkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Preview Video Request",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val vidId = request.youtubeVideoId.ifBlank {
                    val regex = "vi/([^/]+)".toRegex()
                    regex.find(request.thumbnailUrl)?.groupValues?.getOrNull(1) ?: ""
                }

                if (vidId.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                    ) {
                        YouTubeIFramePlayer(
                            videoId = vidId,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else if (request.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = request.thumbnailUrl,
                        contentDescription = request.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = request.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${request.channelTitle} • Requested by ${request.kidName.ifBlank { request.kidEmail }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (vidId.isNotBlank()) {
                    val ytUrl = "https://www.youtube.com/watch?v=$vidId"
                    val context = LocalContext.current
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(ytUrl))
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Review on YouTube",
                            tint = BlueSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = ytUrl,
                            fontSize = 11.sp,
                            color = BlueSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val isRejected = request.status.equals("REJECTED", ignoreCase = true)
                if (isPending) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDecide(request.id, "REJECTED")
                                onDismiss()
                            },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Decline")
                        }
                        Button(
                            onClick = {
                                onDecide(request.id, "APPROVED")
                                onDismiss()
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = GreenSuccess),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Approve", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (isRejected) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Close")
                        }
                        Button(
                            onClick = {
                                onDecide(request.id, "APPROVED")
                                onDismiss()
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = GreenSuccess),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Approve", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close Preview")
                    }
                }
            }
        }
    }
}

@Composable
private fun MyKidsTab(
    children: List<ParentChildDto>,
    weeklyInsights: WeeklyInsightsDataDto? = null,
    isGeneratingPairCodeForId: String? = null,
    isSwitchingChildId: String? = null,
    onAddChild: () -> Unit,
    onWatchAsChild: (ParentChildDto) -> Unit,
    onPairDevice: (ParentChildDto) -> Unit,
    onViewInsights: (ParentChildDto) -> Unit,
    onViewHistory: (ParentChildDto) -> Unit,
    onCurateVideos: (ParentChildDto) -> Unit,
    onEditOverrides: (ParentChildDto) -> Unit,
    onDeleteChild: (ParentChildDto) -> Unit,
    onUploadChildAvatar: (ParentChildDto) -> Unit = {}
) {
    if (children.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.FamilyRestroom,
                    contentDescription = null,
                    tint = BlueSecondary,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No Child Profiles Yet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Add a passwordless child profile in seconds — no email or password required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAddChild,
                    colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary)
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Child Profile", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(children, key = { it.id }) { child ->
            val ageText = when (child.ageRating.uppercase()) {
                "TODDLER" -> "Toddlers (1.5–3)"
                "YOUNG_KIDS" -> "Young Kids (4–6)"
                "OLDER_KIDS" -> "Older Kids (7+)"
                else -> "All Ages"
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val (avatarEmoji, avatarTint) = childDefaultAvatar(child.ageRating, child.gender)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(avatarTint.copy(alpha = 0.2f))
                                .clickable { onUploadChildAvatar(child) },
                            contentAlignment = Alignment.Center
                        ) {
                            ChildAvatarImage(
                                avatarUrl = child.avatarUrl,
                                ageRating = child.ageRating,
                                gender = child.gender,
                                contentDescription = child.name,
                                modifier = Modifier.fillMaxSize(),
                                fallbackText = avatarEmoji,
                                fallbackFontSize = 22.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = child.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$ageText • Limit: ${child.dailyLimitMinutes}m/day",
                                style = MaterialTheme.typography.labelSmall,
                                color = BlueSecondary
                            )
                        }
                        IconButton(onClick = { onViewInsights(child) }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Default.Insights,
                                contentDescription = "Weekly Insights",
                                tint = BlueSecondary
                            )
                        }
                        IconButton(onClick = { onViewHistory(child) }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Activity & Search History",
                                tint = GreenSuccess
                            )
                        }
                        IconButton(onClick = { onEditOverrides(child) }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Kid Controls",
                                tint = BlueSecondary
                            )
                        }
                        IconButton(onClick = { onDeleteChild(child) }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove child",
                                tint = PinkLight
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onCurateVideos(child) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp), tint = PinkPrimary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Curate", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onWatchAsChild(child) },
                            enabled = isSwitchingChildId != child.id,
                            colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isSwitchingChildId == child.id) "Opening..." else "Watch", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onPairDevice(child) },
                            enabled = isGeneratingPairCodeForId != child.id,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isGeneratingPairCodeForId == child.id) "..." else "Pair", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private fun formatInsightTag(raw: String): String {
    val clean = raw.substringAfter(":").replace("-", " ").replace("_", " ").trim()
    return clean.split(" ")
        .filter { it.isNotBlank() }
        .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
        .ifBlank { raw }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChildInsightsDialog(
    child: ParentChildDto,
    insight: com.famispace.app.data.model.WeeklyChildInsightDto?,
    allowFullInsights: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Insights, contentDescription = null, tint = BlueSecondary)
                Text(
                    text = "${child.name}'s Insights (7d)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (insight == null || (insight.videosWatched7d == 0 && insight.searches7d == 0)) {
                    Text(
                        text = "No watch activity in the past 7 days yet. Topics, channels, and tags/keywords ${child.name} watches will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = BlueSecondary.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = insight.videosWatched7d.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BlueSecondary
                                )
                                Text("Watched", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            color = GreenSuccess.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = insight.approvedRequests7d.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = GreenSuccess
                                )
                                Text("Approved", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            color = PinkPrimary.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = insight.searches7d.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PinkPrimary
                                )
                                Text("Searches", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    if (insight.topTopics.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Top Topics", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            insight.topTopics.forEach { topic ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(topic.topic, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        Text("${topic.count} vids • ${topic.percent}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    LinearProgressIndicator(
                                        progress = { (topic.percent / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(99.dp)),
                                        color = BlueSecondary,
                                        trackColor = BlueSecondary.copy(alpha = 0.14f)
                                    )
                                }
                            }
                        }
                    }

                    if (insight.topTags.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Tags & Keywords Watched", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                insight.topTags.forEach { t ->
                                    Surface(
                                        color = PinkPrimary.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(99.dp)
                                    ) {
                                        Text(
                                            text = "${formatInsightTag(t.tag)} (${t.count})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PinkPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (insight.topKeywords.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Search Keywords", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                insight.topKeywords.forEach { kw ->
                                    Surface(
                                        color = BlueSecondary.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(99.dp)
                                    ) {
                                        Text(
                                            text = "${kw.keyword} (${kw.count})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = BlueSecondary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (insight.topChannels.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Top Channels", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            insight.topChannels.forEach { ch ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = ch.channelTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${ch.count} vids",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (!allowFullInsights) {
                        Text(
                            text = "Showing top summary (Free). Family Pass unlocks full topic, channel, and tag breakdowns.",
                            style = MaterialTheme.typography.labelSmall,
                            color = PinkPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun ControlsTab(
    repository: FamiSpaceRepository,
    globalControls: GlobalParentalControlsDto,
    onSaveGlobal: (GlobalParentalControlsDto, () -> Unit) -> Unit,
    onOpenProfilePicker: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { repository.getPreferences() }
    val themeMode by prefs.themeModeFlow.collectAsState()
    var pin by remember(globalControls) { mutableStateOf(globalControls.parentPin) }
    var dailyLimit by remember(globalControls) { mutableStateOf(globalControls.dailyLimitMinutes.toString()) }
    var ageRating by remember(globalControls) { mutableStateOf(globalControls.ageRating) }
    var ytSearchEnabled by remember(globalControls) { mutableStateOf(globalControls.youtubeSearchEnabled) }
    var ytRequireApproval by remember(globalControls) { mutableStateOf(globalControls.searchRequireApproval) }
    var contentLanguage by remember(globalControls) { mutableStateOf(globalControls.contentLanguage) }
    var cultureMode by remember(globalControls) { mutableStateOf(globalControls.cultureMode) }
    var quietHoursEnabled by remember(globalControls) { mutableStateOf(globalControls.quietHoursEnabled) }
    var quietHoursStart by remember(globalControls) { mutableStateOf(globalControls.quietHoursStart) }
    var quietHoursEnd by remember(globalControls) { mutableStateOf(globalControls.quietHoursEnd) }
    var episodeLimit by remember(globalControls) { mutableIntStateOf(globalControls.episodeLimitPerSession) }
    var isSaving by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Global Parental Controls (All Kids)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Applies to all kids by default unless overridden on an individual child in My Kids.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
                        label = { Text("Global PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dailyLimit,
                        onValueChange = { if (it.all(Char::isDigit)) dailyLimit = it },
                        label = { Text("Daily Limit (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Age Rating Tier", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "Default experience for kids unless overridden on an individual profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        "TODDLER" to "Tier 1: 1.5–3 yo",
                        "YOUNG_KIDS" to "Tier 2: 4–6 yo",
                        "OLDER_KIDS" to "Tier 3: 7+ yo",
                        "ALL" to "All Ages"
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = ageRating == code,
                            onClick = { ageRating = code },
                            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                        )
                    }
                }
                AgeGroupFeatureCard(ageRating = ageRating)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("YouTube Search", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = ytSearchEnabled, onCheckedChange = { ytSearchEnabled = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Require Parent Approval", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = ytRequireApproval, onCheckedChange = { ytRequireApproval = it })
                }
                Text("Family Language (multi-select)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LANGUAGE_OPTIONS_WITH_FLAGS.forEach { (code, label) ->
                        FilterChip(
                            selected = isMultiOptionSelected(contentLanguage, code, "all", ignoreCase = true),
                            onClick = { contentLanguage = toggleMultiSelection(contentLanguage, code, "all", ignoreCase = true) },
                            label = { Text(label, fontSize = 11.sp, maxLines = 1) }
                        )
                    }
                }
                Text("Culture Focus (multi-select)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CULTURE_OPTIONS_WITH_FLAGS.forEach { (code, label) ->
                        FilterChip(
                            selected = isMultiOptionSelected(cultureMode, code, "GLOBAL", ignoreCase = false),
                            onClick = { cultureMode = toggleMultiSelection(cultureMode, code, "GLOBAL", ignoreCase = false) },
                            label = { Text(label, fontSize = 11.sp, maxLines = 1) }
                        )
                    }
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Scheduled Quiet Hours", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Show sleeping screen during bedtime", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = quietHoursEnabled, onCheckedChange = { quietHoursEnabled = it })
                }
                if (quietHoursEnabled) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("19:30" to "06:30", "20:00" to "07:00", "21:00" to "07:00").forEach { (s, e) ->
                            FilterChip(
                                selected = quietHoursStart == s && quietHoursEnd == e,
                                onClick = { quietHoursStart = s; quietHoursEnd = e },
                                label = { Text("$s–$e", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = quietHoursStart,
                            onValueChange = { quietHoursStart = it },
                            label = { Text("Start (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = quietHoursEnd,
                            onValueChange = { quietHoursEnd = it },
                            label = { Text("End (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text("Stop After N Videos (Per Session)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Off", 1 to "1", 2 to "2", 3 to "3", 5 to "5").forEach { (cnt, label) ->
                        FilterChip(
                            selected = episodeLimit == cnt,
                            onClick = { episodeLimit = cnt },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Button(
                    onClick = {
                        val trimmedPin = pin.trim()
                        if (trimmedPin.length != 4 || !trimmedPin.all { it.isDigit() }) {
                            Toast.makeText(context, "Parent PIN must be 4 digits", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        isSaving = true
                        onSaveGlobal(
                            globalControls.copy(
                                parentPin = trimmedPin,
                                dailyLimitMinutes = dailyLimit.toIntOrNull() ?: 45,
                                ageRating = ageRating,
                                youtubeSearchEnabled = ytSearchEnabled,
                                searchRequireApproval = ytRequireApproval,
                                contentLanguage = contentLanguage,
                                cultureMode = cultureMode,
                                quietHoursEnabled = quietHoursEnabled,
                                quietHoursStart = quietHoursStart.ifBlank { "20:00" },
                                quietHoursEnd = quietHoursEnd.ifBlank { "07:00" },
                                episodeLimitPerSession = episodeLimit
                            )
                        ) { isSaving = false }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isSaving) "Saving..." else "Save Global Controls", fontWeight = FontWeight.Bold)
                }
            }
        }

        FamilyLinkTipsCard()

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "App Theme & Switcher",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("LIGHT" to "Light", "DARK" to "Dark", "SYSTEM" to "System").forEach { (code, label) ->
                        FilterChip(
                            selected = themeMode == code,
                            onClick = { prefs.themeMode = code },
                            label = { Text(label, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenProfilePicker,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.People, contentDescription = null, tint = PinkPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open \"Who's Watching?\" Switcher", color = PinkPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (prefs.loggedInName.isNotBlank() || prefs.loggedInEmail.isNotBlank()) {
            val summary = listOf(prefs.loggedInName, prefs.loggedInEmail)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
            Text(
                text = "Signed in as $summary",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = PinkPrimary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sign Out of Parent Mode", color = PinkPrimary, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ShareYouTubeTipCard(
    onTryPaste: () -> Unit,
    onDismiss: (() -> Unit)? = null
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, PinkPrimary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(PinkPrimary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = null,
                        tint = PinkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tip: Share straight from YouTube",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Add any video your child loves in 2 taps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onDismiss != null) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Dismiss tip",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "1" to "Open YouTube",
                    "2" to "Tap Share",
                    "3" to "Pick FamiSpace"
                ).forEach { (num, label) ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(PinkPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = num,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onTryPaste,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Try pasting a link", fontSize = 12.sp)
                }
                if (onDismiss != null) {
                    TextButton(onClick = onDismiss) {
                        Text("Got it", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChildReadyToWatchView(
    child: ParentChildDto,
    starterPackCount: Int,
    isSwitching: Boolean,
    onStartWatching: () -> Unit,
    onOpenShareApprove: () -> Unit,
    onOpenDashboard: () -> Unit
) {
    val tierLabel = when (child.ageRating.uppercase()) {
        "TODDLER" -> "Toddler TV (1.5–3)"
        "YOUNG_KIDS" -> "Young Kids (4–6)"
        "OLDER_KIDS" -> "Older Kids (7+)"
        else -> "All Ages"
    }
    BackHandler(enabled = !isSwitching) { onOpenDashboard() }

    Scaffold(
        containerColor = if (LocalIsDarkTheme.current) Color.Transparent else MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(GreenSuccess.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = GreenSuccess,
                    modifier = Modifier.size(44.dp)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${child.name}'s calm space is ready!",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$tierLabel • $starterPackCount starter pack${if (starterPackCount == 1) "" else "s"} ready to play",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Button(
                onClick = onStartWatching,
                enabled = !isSwitching,
                colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSwitching) "Opening ${child.name}'s space..." else "Start Watching as ${child.name}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            ShareYouTubeTipCard(onTryPaste = onOpenShareApprove)

            TextButton(
                onClick = onOpenDashboard,
                enabled = !isSwitching
            ) {
                Text("Open Parent Dashboard instead")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddChildAccountView(
    repository: FamiSpaceRepository,
    onBack: () -> Unit,
    onSubmit: (
        name: String,
        ageRating: String,
        birthday: String?,
        gender: String?,
        religion: String?,
        contentLanguage: String,
        curatedPlaylistIds: List<String>,
        curatedChannelIds: List<String>,
        onDone: (String?) -> Unit
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var birthday by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf<String?>(null) }
    var ageRating by remember { mutableStateOf("TODDLER") }
    var contentLanguage by remember { mutableStateOf("all") }
    var religion by remember { mutableStateOf<String?>(null) }
    var showOtherAges by remember { mutableStateOf(false) }
    var showMoreDetails by remember { mutableStateOf(false) }
    var showStarterChannels by remember { mutableStateOf(false) }
    var showAllFaiths by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var starterPlaylists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    var selectedPlaylistIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var userCustomizedPlaylists by remember { mutableStateOf(false) }
    var selectedStarterTags by remember { mutableStateOf<Set<String>>(emptySet()) }
    var previewingStarterPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var starterChannels by remember { mutableStateOf<List<Channel>>(emptyList()) }
    var selectedChannelIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var previewingStarterChannel by remember { mutableStateOf<Channel?>(null) }

    fun pickDefaultStarterIds(playlists: List<Playlist>, tier: String): Set<String> {
        val ranked = playlists
            .filter { it.isRecommended && (it.videoCount > 0 || it.videoIds.isNotEmpty()) }
            .sortedWith(
                compareByDescending<Playlist> { pl ->
                    when {
                        pl.ageRating == tier -> 3
                        pl.ageRating == "ALL" -> 2
                        tier == "TODDLER" && pl.ageRating == "YOUNG_KIDS" -> 1
                        tier == "YOUNG_KIDS" && pl.ageRating == "TODDLER" -> 1
                        else -> 0
                    }
                }.thenByDescending { if (it.videoCount > 0) it.videoCount else it.videoIds.size }
            )
        val exact = ranked.filter { it.ageRating == tier }
        val pool = if (exact.size >= 2) exact else ranked
        return pool.take(3).map { it.id }.toSet()
    }

    LaunchedEffect(Unit) {
        repository.getPlaylists().onSuccess { list ->
            starterPlaylists = list
            if (!userCustomizedPlaylists) {
                selectedPlaylistIds = pickDefaultStarterIds(list, ageRating)
            }
        }
        repository.getChannels().onSuccess { list ->
            starterChannels = list.filter { it.videoCount > 0 }
        }
    }

    LaunchedEffect(ageRating) {
        if (starterPlaylists.isNotEmpty() && !userCustomizedPlaylists) {
            selectedPlaylistIds = pickDefaultStarterIds(starterPlaylists, ageRating)
        }
        if (ageRating == "TODDLER") {
            selectedChannelIds = emptySet()
            showStarterChannels = false
        }
    }

    previewingStarterChannel?.let { previewCh ->
        val isSelected = selectedChannelIds.contains(previewCh.id)
        ChannelPreviewDialog(
            channel = previewCh,
            repository = repository,
            isSubscribed = isSelected,
            onToggleChannel = {
                selectedChannelIds = if (isSelected) {
                    selectedChannelIds - previewCh.id
                } else {
                    selectedChannelIds + previewCh.id
                }
            },
            onDismiss = { previewingStarterChannel = null }
        )
    }

    previewingStarterPlaylist?.let { previewPl ->
        val isSelected = selectedPlaylistIds.contains(previewPl.id)
        PlaylistPreviewDialog(
            playlist = previewPl,
            repository = repository,
            isAdded = isSelected,
            onTogglePlaylist = {
                userCustomizedPlaylists = true
                selectedPlaylistIds = if (isSelected) {
                    selectedPlaylistIds - previewPl.id
                } else {
                    selectedPlaylistIds + previewPl.id
                }
            },
            onDismiss = { previewingStarterPlaylist = null }
        )
    }

    val languageOptions = LANGUAGE_OPTIONS_WITH_FLAGS

    val religionOptions = listOf(
        "NONE" to "None (Secular)",
        "ISLAM" to "Islam",
        "CHRISTIANITY" to "Christianity",
        "CATHOLICISM" to "Catholicism",
        "HINDUISM" to "Hinduism",
        "BUDDHISM" to "Buddhism",
        "JUDAISM" to "Judaism",
        "CONFUCIANISM" to "Confucianism"
    )

    fun suggestTierFromBirthday(raw: String): String? {
        val parts = raw.trim().split("-")
        val year = parts.firstOrNull()?.toIntOrNull() ?: return null
        if (year !in 2005..2026) return null
        val approxAge = 2026 - year
        return when {
            approxAge <= 3 -> "TODDLER"
            approxAge <= 6 -> "YOUNG_KIDS"
            else -> "OLDER_KIDS"
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(birthday) {
            val parts = birthday.trim().split("-")
            if (parts.size == 3) {
                val y = parts[0].toIntOrNull()
                val m = parts[1].toIntOrNull()
                val d = parts[2].toIntOrNull()
                if (y != null && m != null && d != null && m in 1..12 && d in 1..31) {
                    val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                        clear()
                        set(y, m - 1, d)
                    }
                    cal.timeInMillis
                } else System.currentTimeMillis()
            } else System.currentTimeMillis()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = millis
                            }
                            val formatted = String.format(
                                "%04d-%02d-%02d",
                                cal.get(java.util.Calendar.YEAR),
                                cal.get(java.util.Calendar.MONTH) + 1,
                                cal.get(java.util.Calendar.DAY_OF_MONTH)
                            )
                            birthday = formatted
                            errorMsg = null
                            suggestTierFromBirthday(formatted)?.let {
                                ageRating = it
                                userCustomizedPlaylists = false
                                if (it == "OLDER_KIDS" || it == "ALL") showOtherAges = true
                            }
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK", color = PinkPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    BackHandler(enabled = !isSaving) { onBack() }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Quick Start Profile",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Ready to watch in under 60 seconds",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !isSaving) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Q1: Name
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "1. What's your child's name?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    placeholder = { Text("e.g. Maya") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Q2: Age Tier (Early age groups spotlighted)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "2. Choose their age experience",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(
                        Triple("TODDLER", "Tier 1: Toddler TV", "1.5–3 yo • Calm dial, no skipping & Nap Cooldown"),
                        Triple("YOUNG_KIDS", "Tier 2: Young Kids", "4–6 yo • Visual topics, stories & calm picks")
                    ).forEach { (code, title, subtitle) ->
                        val selected = ageRating == code
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) PinkPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) PinkPrimary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (ageRating != code) {
                                        ageRating = code
                                        userCustomizedPlaylists = false
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (selected) PinkPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (selected) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = PinkPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
                TextButton(
                    onClick = { showOtherAges = !showOtherAges },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = if (showOtherAges) "Hide other ages" else "Older child (7+) or All Ages?",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = if (showOtherAges) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showOtherAges) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("OLDER_KIDS" to "Tier 3: Older Kids (7+ yo)", "ALL" to "All Ages").forEach { (code, label) ->
                            FilterChip(
                                selected = ageRating == code,
                                onClick = {
                                    if (ageRating != code) {
                                        ageRating = code
                                        userCustomizedPlaylists = false
                                    }
                                },
                                label = { Text(label, fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                AgeGroupFeatureCard(
                    ageRating = ageRating,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Q3: Language & optional Faith filter
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "3. Language & family filter",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    languageOptions.forEach { (code, label) ->
                        FilterChip(
                            selected = isMultiOptionSelected(contentLanguage, code, "all", ignoreCase = true),
                            onClick = { contentLanguage = toggleMultiSelection(contentLanguage, code, "all", ignoreCase = true) },
                            label = {
                                Text(
                                    label,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (religion == null) "Faith filter: None (Secular only)" else "Faith filter: ${religionOptions.firstOrNull { it.first == religion }?.second ?: religion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { showAllFaiths = !showAllFaiths },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(if (showAllFaiths) "Done" else "Change", fontSize = 12.sp)
                    }
                }
                if (showAllFaiths) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        religionOptions.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowItems.forEach { (code, label) ->
                                    val isSel = if (code == "NONE") religion == null else religion == code
                                    FilterChip(
                                        selected = isSel,
                                        onClick = { religion = if (code == "NONE") null else code },
                                        label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Auto-preselected Starter Pack
            if (starterPlaylists.isNotEmpty()) {
                val starterTagOptions = if (ageRating == "TODDLER") {
                    listOf("music", "animals", "stories", "calm", "abcs", "art")
                } else {
                    listOf("science", "phonics", "stories", "animals", "art", "music", "calm")
                }
                val sortedPlaylists = starterPlaylists.sortedWith(
                    compareByDescending<Playlist> { pl ->
                        val isSelectedBoost = if (selectedPlaylistIds.contains(pl.id)) 10 else 0
                        val ageScore = if (pl.ageRating == ageRating) 2 else if (pl.ageRating == "ALL") 1 else 0
                        val plTags = pl.tags.map { it.lowercase() }
                        val tagHits = selectedStarterTags.count { st ->
                            plTags.contains(st) || pl.category.lowercase().contains(st)
                        }
                        ageScore * 100 + tagHits * 30 + isSelectedBoost + (if (pl.isRecommended) 5 else 0)
                    }
                )
                val selectedVideoCount = starterPlaylists
                    .filter { selectedPlaylistIds.contains(it.id) }
                    .sumOf { if (it.videoCount > 0) it.videoCount else it.videoIds.size }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ready-to-Play Starter Pack",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = PinkPrimary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text(
                                    text = "${selectedPlaylistIds.size} picked • $selectedVideoCount videos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PinkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "We pre-selected calm playlists for this age tier. Tap any card to preview or uncheck to customize.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(starterTagOptions, key = { "st_tag_$it" }) { tag ->
                                val active = selectedStarterTags.contains(tag)
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        selectedStarterTags = if (active) selectedStarterTags - tag else selectedStarterTags + tag
                                    },
                                    label = { Text("#$tag", fontSize = 11.sp) }
                                )
                            }
                        }
                        sortedPlaylists.take(8).forEach { pl ->
                            val isSelected = selectedPlaylistIds.contains(pl.id)
                            val count = if (pl.videoCount > 0) pl.videoCount else pl.videoIds.size
                            val tagLine = pl.tags.take(3).joinToString(" · ") { "#$it" }
                            val coverUrl = pl.thumbnailUrl.ifBlank { pl.previewVideos.firstOrNull()?.thumbnailUrl.orEmpty() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) PinkPrimary.copy(alpha = 0.06f) else Color.Transparent)
                                    .clickable { previewingStarterPlaylist = pl }
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        userCustomizedPlaylists = true
                                        selectedPlaylistIds = if (checked) {
                                            selectedPlaylistIds + pl.id
                                        } else {
                                            selectedPlaylistIds - pl.id
                                        }
                                    }
                                )
                                if (coverUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = coverUrl,
                                        contentDescription = pl.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 52.dp, height = 38.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pl.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$count videos • ${pl.ageRating.replace('_', ' ')}${if (tagLine.isNotBlank()) " • $tagLine" else ""}",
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

            // Collapsible optional details (Birthday, Gender)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showMoreDetails = !showMoreDetails }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Optional details (Birthday, Gender)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (showMoreDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (showMoreDetails) {
                        Column(
                            modifier = Modifier.padding(bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = birthday,
                                onValueChange = {
                                    birthday = it
                                    errorMsg = null
                                    suggestTierFromBirthday(it)?.let { tier ->
                                        ageRating = tier
                                        userCustomizedPlaylists = false
                                        if (tier == "OLDER_KIDS" || tier == "ALL") showOtherAges = true
                                    }
                                },
                                label = { Text("Birthday (YYYY-MM-DD)") },
                                placeholder = { Text("Tap calendar icon or type YYYY-MM-DD") },
                                trailingIcon = {
                                    IconButton(onClick = { showDatePicker = true }) {
                                        Icon(Icons.Default.DateRange, contentDescription = "Select Birthday", tint = PinkPrimary)
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    null to "Not set",
                                    "BOY" to "Boy",
                                    "GIRL" to "Girl"
                                ).forEach { (code, label) ->
                                    FilterChip(
                                        selected = gender == code,
                                        onClick = { gender = code },
                                        label = { Text(label, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (ageRating != "TODDLER" && starterChannels.isNotEmpty()) {
                val sortedChannels = starterChannels.sortedWith(
                    compareBy<Channel> {
                        val r = it.ageRating ?: "ALL"
                        if (r == ageRating) 0 else if (r == "ALL") 1 else 2
                    }
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showStarterChannels = !showStarterChannels }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Optional starter @YouTube channels (${selectedChannelIds.size} selected)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = if (showStarterChannels) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (showStarterChannels) {
                            Column(
                                modifier = Modifier.padding(bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                sortedChannels.forEach { ch ->
                                    val isSelected = selectedChannelIds.contains(ch.id)
                                    val count = ch.videoCount
                                    val chAge = ch.ageRating ?: "ALL"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { previewingStarterChannel = ch }
                                            .padding(vertical = 4.dp, horizontal = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = { checked ->
                                                selectedChannelIds = if (checked) {
                                                    selectedChannelIds + ch.id
                                                } else {
                                                    selectedChannelIds - ch.id
                                                }
                                            }
                                        )
                                        val chCoverUrl = ch.thumbnailUrl.ifBlank { ch.bannerUrl.orEmpty().ifBlank { ch.avatarUrl } }
                                        if (chCoverUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = chCoverUrl,
                                                contentDescription = ch.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(width = 52.dp, height = 38.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ch.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "YouTube Channel • $count videos • ${chAge.replace('_', ' ')}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (errorMsg != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (name.isBlank()) {
                            errorMsg = "Please enter your child's name."
                            return@Button
                        }
                        isSaving = true
                        errorMsg = null
                        onSubmit(
                            name,
                            ageRating,
                            birthday.trim().ifBlank { null },
                            gender,
                            religion,
                            contentLanguage,
                            selectedPlaylistIds.toList(),
                            selectedChannelIds.toList()
                        ) { err ->
                            isSaving = false
                            if (err != null) errorMsg = err
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                    modifier = Modifier.weight(1.7f)
                ) {
                    Text(
                        if (isSaving) "Setting up..."
                        else if (selectedPlaylistIds.isNotEmpty() || selectedChannelIds.isNotEmpty()) "Save & Start Watching"
                        else "Create Child Profile",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditChildControlsView(
    child: ParentChildDto,
    globalControls: GlobalParentalControlsDto,
    onBack: () -> Unit,
    onWakeToddlerTv: ((String?) -> Unit) -> Unit = {},
    onSave: (Map<String, Any?>, (String?) -> Unit) -> Unit
) {
    var dailyLimit by remember { mutableStateOf(child.dailyLimitMinutes.toString()) }
    var pin by remember { mutableStateOf(child.parentPin) }
    var ageRating by remember { mutableStateOf(child.ageRating) }
    var gender by remember { mutableStateOf(child.gender) }
    var ytEnabled by remember { mutableStateOf(child.youtubeSearchEnabled) }
    var toddlerLoopMinutes by remember { mutableIntStateOf(child.toddlerLoopMinutes) }
    var toddlerCooldownMinutes by remember { mutableIntStateOf(child.toddlerCooldownMinutes) }
    var toddlerSubStage by remember { mutableStateOf(child.toddlerSubStage) }
    var contentLanguage by remember { mutableStateOf(child.contentLanguage) }
    var cultureMode by remember { mutableStateOf(child.cultureMode) }
    var religion by remember { mutableStateOf(child.religion) }
    var quietHoursEnabled by remember { mutableStateOf(child.quietHoursEnabled) }
    var quietHoursStart by remember { mutableStateOf(child.quietHoursStart) }
    var quietHoursEnd by remember { mutableStateOf(child.quietHoursEnd) }
    var episodeLimit by remember { mutableIntStateOf(child.episodeLimitPerSession) }
    var enabledTopics by remember {
        mutableStateOf(
            if (child.toddlerEnabledTopics.isNotEmpty()) child.toddlerEnabledTopics.toSet()
            else setOf("Music & Rhymes", "Animals & Nature", "Learning & ABCs", "Art & Crafts", "Kids Yoga & Active", "Stories & Reading")
        )
    }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val allToddlerTopics = listOf(
        "Music & Rhymes",
        "Animals & Nature",
        "Learning & ABCs",
        "Art & Crafts",
        "Kids Yoga & Active",
        "Stories & Reading",
        "Cartoons & Fun"
    )

    fun doSave() {
        if (pin.length != 4) {
            errorMsg = "PIN must be 4 digits"
            return
        }
        isSaving = true
        onSave(
            mapOf(
                "dailyLimitMinutes" to (dailyLimit.toIntOrNull() ?: globalControls.dailyLimitMinutes),
                "parentPin" to pin,
                "ageRating" to ageRating,
                "gender" to gender,
                "youtubeSearchEnabled" to if (ageRating == "TODDLER") false else ytEnabled,
                "toddlerLoopMinutes" to toddlerLoopMinutes,
                "toddlerCooldownMinutes" to toddlerCooldownMinutes,
                "toddlerSubStage" to toddlerSubStage,
                "contentLanguage" to contentLanguage,
                "cultureMode" to cultureMode,
                "religion" to religion,
                "quietHoursEnabled" to quietHoursEnabled,
                "quietHoursStart" to quietHoursStart.ifBlank { "20:00" },
                "quietHoursEnd" to quietHoursEnd.ifBlank { "07:00" },
                "episodeLimitPerSession" to episodeLimit,
                "toddlerEnabledTopics" to allToddlerTopics.filter { it in enabledTopics }
            )
        ) { err ->
            isSaving = false
            if (err != null) errorMsg = err
        }
    }

    BackHandler(enabled = !isSaving) { onBack() }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "${child.name} • Parental Controls",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Individual settings & age tier overrides",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !isSaving) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = { doSave() },
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(if (isSaving) "Saving..." else "Save")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = null,
                        tint = PinkPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Global defaults: ${globalControls.dailyLimitMinutes}m/day • ${globalControls.contentLanguage.uppercase()} • PIN ${globalControls.parentPin}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text("Age Rating Tier", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    "TODDLER" to "Tier 1: 1.5–3 yo",
                    "YOUNG_KIDS" to "Tier 2: 4–6 yo",
                    "OLDER_KIDS" to "Tier 3: 7+ yo",
                    "ALL" to "All Ages"
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = ageRating == code,
                        onClick = { ageRating = code },
                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                    )
                }
            }
            AgeGroupFeatureCard(ageRating = ageRating)

            Text("Gender (Optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(null to "Not set", "BOY" to "Boy", "GIRL" to "Girl").forEach { (code, label) ->
                    FilterChip(
                        selected = gender == code,
                        onClick = { gender = code },
                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (ageRating == "TODDLER") {
                Text("Toddler TV Session Loop", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 15, 20).forEach { mins ->
                        FilterChip(
                            selected = toddlerLoopMinutes == mins,
                            onClick = { toddlerLoopMinutes = mins },
                            label = { Text("${mins}m", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("Nap Cooldown", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 30, 45, 60).forEach { mins ->
                        FilterChip(
                            selected = toddlerCooldownMinutes == mins,
                            onClick = { toddlerCooldownMinutes = mins },
                            label = { Text("${mins}m", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("Development Sub-stage", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("AUTO" to "Auto", "EARLY" to "1.5-2y", "OLDER" to "2-3y").forEach { (code, label) ->
                        FilterChip(
                            selected = toddlerSubStage == code,
                            onClick = { toddlerSubStage = code },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        isSaving = true
                        onWakeToddlerTv { err ->
                            isSaving = false
                            if (err != null) errorMsg = err
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("☀️ Wake Up Toddler TV Now")
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dailyLimit,
                        onValueChange = { if (it.all(Char::isDigit)) dailyLimit = it },
                        label = { Text("Daily Limit (minutes)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
                        label = { Text("Parent PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("YouTube Search Enabled", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Allow searching allowed channels on YouTube", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = ytEnabled, onCheckedChange = { ytEnabled = it })
                        }
                    }
                }
            }

            Text("Quiet Hours & Episode Auto-Stop", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Scheduled Quiet Hours", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = quietHoursEnabled, onCheckedChange = { quietHoursEnabled = it })
            }
            if (quietHoursEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quietHoursStart,
                        onValueChange = { quietHoursStart = it },
                        label = { Text("Start (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = quietHoursEnd,
                        onValueChange = { quietHoursEnd = it },
                        label = { Text("End (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Text("Stop After N Videos", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0 to "Off", 1 to "1", 2 to "2", 3 to "3", 5 to "5").forEach { (cnt, label) ->
                    FilterChip(
                        selected = episodeLimit == cnt,
                        onClick = { episodeLimit = cnt },
                        label = { Text(label, fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text("Family Language (multi-select)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LANGUAGE_OPTIONS_WITH_FLAGS.forEach { (code, label) ->
                    FilterChip(
                        selected = isMultiOptionSelected(contentLanguage, code, "all", ignoreCase = true),
                        onClick = { contentLanguage = toggleMultiSelection(contentLanguage, code, "all", ignoreCase = true) },
                        label = { Text(label, fontSize = 11.sp, maxLines = 1) }
                    )
                }
            }

            Text("Culture Focus (multi-select)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CULTURE_OPTIONS_WITH_FLAGS.forEach { (code, label) ->
                    FilterChip(
                        selected = isMultiOptionSelected(cultureMode, code, "GLOBAL", ignoreCase = false),
                        onClick = { cultureMode = toggleMultiSelection(cultureMode, code, "GLOBAL", ignoreCase = false) },
                        label = { Text(label, fontSize = 11.sp, maxLines = 1) }
                    )
                }
            }

            Text("Faith & Religious Content Filter", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text(
                "Optional faith filter. If None, videos and stories with religious themes are completely hidden.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val relOptions = listOf(
                "NONE" to "None (Secular Only)",
                "ISLAM" to "Islam",
                "CHRISTIANITY" to "Christianity",
                "CATHOLICISM" to "Catholicism",
                "HINDUISM" to "Hinduism",
                "BUDDHISM" to "Buddhism",
                "JUDAISM" to "Judaism",
                "CONFUCIANISM" to "Confucianism"
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                relOptions.take(2).forEach { (code, label) ->
                    FilterChip(
                        selected = if (code == "NONE") religion == null else religion == code,
                        onClick = { religion = if (code == "NONE") null else code },
                        label = { Text(label, fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                relOptions.slice(2..4).forEach { (code, label) ->
                    FilterChip(
                        selected = religion == code,
                        onClick = { religion = code },
                        label = { Text(label, fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                relOptions.drop(5).forEach { (code, label) ->
                    FilterChip(
                        selected = religion == code,
                        onClick = { religion = code },
                        label = { Text(label, fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    isSaving = true
                    onSave(
                        mapOf(
                            "parentPin" to null,
                            "dailyLimitMinutes" to null,
                            "ageRating" to null,
                            "religion" to null,
                            "youtubeSearchEnabled" to null,
                            "quietHoursEnabled" to null,
                            "quietHoursStart" to null,
                            "quietHoursEnd" to null,
                            "episodeLimitPerSession" to null
                        )
                    ) { err ->
                        isSaving = false
                        if (err != null) errorMsg = err
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reset to Global Controls")
            }

            if (errorMsg != null) {
                Text(errorMsg!!, color = PinkLight, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = { doSave() },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Text(if (isSaving) "Saving Changes..." else "Save Changes", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChildActivityHistoryView(
    child: ParentChildDto,
    repository: FamiSpaceRepository,
    onPreviewVideo: (ParentVideoRequestDto) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(enabled = true) { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Watch, 1 = Searches, 2 = Requests
    var isLoading by remember { mutableStateOf(true) }
    var data by remember { mutableStateOf(KidActivityHistoryData()) }

    fun resolveVideoUrl(item: com.famispace.app.data.model.KidHistoryItem): String? {
        val ytId = item.youtubeVideoId?.trim()?.ifBlank { null }
            ?: if (item.sourceType == "YOUTUBE" && !item.videoId.isNullOrBlank()) item.videoId.trim() else null
            ?: if (!item.videoId.isNullOrBlank() && item.videoId.length == 11 && !item.videoId.contains("-")) item.videoId.trim() else null
        if (!ytId.isNullOrBlank()) {
            return "https://www.youtube.com/watch?v=$ytId"
        }
        if (item.sourceUrl.isNotBlank() && (item.sourceUrl.startsWith("http://") || item.sourceUrl.startsWith("https://"))) {
            return item.sourceUrl
        }
        return null
    }

    fun resolveYoutubeId(item: com.famispace.app.data.model.KidHistoryItem): String {
        return item.youtubeVideoId?.trim()?.ifBlank { null }
            ?: if (item.sourceType == "YOUTUBE" && !item.videoId.isNullOrBlank()) item.videoId.trim() else null
            ?: if (!item.videoId.isNullOrBlank() && item.videoId.length == 11 && !item.videoId.contains("-")) item.videoId.trim() else null
            ?: run {
                val regex = "vi/([^/]+)".toRegex()
                regex.find(item.thumbnailUrl)?.groupValues?.getOrNull(1) ?: ""
            }
    }

    fun loadHistory() {
        scope.launch {
            isLoading = true
            repository.getChildActivityHistory(child.id).onSuccess {
                data = it
            }
            isLoading = false
        }
    }

    LaunchedEffect(child.id) {
        loadHistory()
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "${child.name} • Activity History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${child.ageRating.replace('_', ' ')} • Activity & Channels",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Parent Dashboard"
                        )
                    }
                },
                actions = {
                    if (activeTab == 0 || activeTab == 1) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    if (activeTab == 0) {
                                        repository.clearChildWatchHistory(child.id)
                                    } else {
                                        repository.clearChildSearchHistory(child.id)
                                    }
                                    loadHistory()
                                }
                            }
                        ) {
                            Text("Clear Tab", color = PinkLight, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
                if (child.ageRating == "TODDLER") {
                    Text(
                        text = "Toddler TV Mode is linear & search-free (Watched history only).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                } else {
                    TabRow(selectedTabIndex = activeTab) {
                        Tab(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            text = { Text("Watched (${data.watchHistory.size})", fontSize = 10.sp) }
                        )
                        Tab(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            text = { Text("Searches (${data.searchHistory.size})", fontSize = 10.sp) }
                        )
                        Tab(
                            selected = activeTab == 2,
                            onClick = { activeTab = 2 },
                            text = { Text("Requests (${data.videoRequests.size})", fontSize = 10.sp) }
                        )
                        Tab(
                            selected = activeTab == 3,
                            onClick = { activeTab = 3 },
                            text = { Text("@Channels (${data.youtubeSubscriptions.size})", fontSize = 10.sp) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PinkPrimary)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (activeTab) {
                            0 -> {
                                if (data.watchHistory.isEmpty()) {
                                    item {
                                        Text(
                                            text = "No videos watched yet.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    items(data.watchHistory, key = { it.id }) { item ->
                                        val yId = resolveYoutubeId(item)
                                        val reviewUrl = resolveVideoUrl(item)
                                        val thumbUrl = item.thumbnailUrl.ifBlank {
                                            if (yId.isNotBlank()) "https://img.youtube.com/vi/$yId/mqdefault.jpg" else ""
                                        }

                                        Card(
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (thumbUrl.isNotBlank()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(width = 96.dp, height = 58.dp)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .clickable {
                                                                    if (reviewUrl != null) {
                                                                        onPreviewVideo(
                                                                            ParentVideoRequestDto(
                                                                                id = item.id,
                                                                                kidId = child.id,
                                                                                kidEmail = child.email,
                                                                                kidName = child.name,
                                                                                youtubeVideoId = yId,
                                                                                title = item.title,
                                                                                channelTitle = item.channelTitle,
                                                                                thumbnailUrl = thumbUrl,
                                                                                status = "APPROVED",
                                                                                createdAt = item.watchedAt
                                                                            )
                                                                        )
                                                                    }
                                                                }
                                                        ) {
                                                            AsyncImage(
                                                                model = thumbUrl,
                                                                contentDescription = item.title,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .background(Color.Black.copy(alpha = 0.3f)),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.PlayArrow,
                                                                    contentDescription = "Preview",
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(24.dp)
                                                                )
                                                            }
                                                        }
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = item.title,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = "${item.channelTitle} • ${if (item.isApprovedSearch) "Approved Search" else "Curated"}",
                                                            fontSize = 11.sp,
                                                            color = BlueSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (item.watchedAt.isNotBlank()) {
                                                            Text(
                                                                text = item.watchedAt,
                                                                fontSize = 10.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }

                                                if (!reviewUrl.isNullOrBlank()) {
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        OutlinedButton(
                                                            onClick = {
                                                                onPreviewVideo(
                                                                    ParentVideoRequestDto(
                                                                        id = item.id,
                                                                        kidId = child.id,
                                                                        kidEmail = child.email,
                                                                        kidName = child.name,
                                                                        youtubeVideoId = yId,
                                                                        title = item.title,
                                                                        channelTitle = item.channelTitle,
                                                                        thumbnailUrl = thumbUrl,
                                                                        status = "APPROVED",
                                                                        createdAt = item.watchedAt
                                                                    )
                                                                )
                                                            },
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                            modifier = Modifier
                                                                .height(30.dp)
                                                                .weight(1f)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.PlayArrow,
                                                                contentDescription = null,
                                                                tint = PinkPrimary,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text(
                                                                text = "Preview In-App",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                        }

                                                        Button(
                                                            onClick = {
                                                                try {
                                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(reviewUrl))
                                                                    context.startActivity(intent)
                                                                } catch (e: Exception) {
                                                                    Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show()
                                                                }
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                            modifier = Modifier
                                                                .height(30.dp)
                                                                .weight(1f)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                                contentDescription = null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text(
                                                                text = "Review Content",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color.White
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier
                                                            .clickable {
                                                                try {
                                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(reviewUrl))
                                                                    context.startActivity(intent)
                                                                } catch (_: Exception) {}
                                                            }
                                                            .padding(vertical = 2.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Link,
                                                            contentDescription = "Link",
                                                            tint = BlueSecondary,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = reviewUrl,
                                                            fontSize = 10.sp,
                                                            color = BlueSecondary,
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

                            1 -> {
                                if (data.searchHistory.isEmpty()) {
                                    item {
                                        Text(
                                            text = "No YouTube search queries logged yet.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    items(data.searchHistory, key = { it.id }) { item ->
                                        val searchUrl = "https://www.youtube.com/results?search_query=" + Uri.encode(item.query)
                                        Card(
                                            shape = RoundedCornerShape(10.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                                            )
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "🔍 \"${item.query}\"",
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp
                                                        )
                                                        Text(
                                                            text = "${item.resultsCount} results • ${item.searchedAt}",
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            try {
                                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(searchUrl))
                                                                context.startActivity(intent)
                                                            } catch (_: Exception) {}
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                        modifier = Modifier.height(28.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(13.dp),
                                                            tint = BlueSecondary
                                                        )
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text("Review Search", fontSize = 10.sp, color = BlueSecondary)
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = searchUrl,
                                                    fontSize = 10.sp,
                                                    color = BlueSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.clickable {
                                                        try {
                                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(searchUrl))
                                                            context.startActivity(intent)
                                                        } catch (_: Exception) {}
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            2 -> {
                                if (data.videoRequests.isEmpty()) {
                                    item {
                                        Text(
                                            text = "No YouTube video requests yet.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    items(data.videoRequests, key = { it.id }) { req ->
                                        val reqUrl = if (req.youtubeVideoId.isNotBlank()) "https://www.youtube.com/watch?v=${req.youtubeVideoId}" else null
                                        Card(
                                            shape = RoundedCornerShape(10.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                                            )
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = req.title,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${req.channelTitle} • Status: ${req.status}",
                                                        fontSize = 11.sp,
                                                        color = when (req.status) {
                                                            "APPROVED" -> GreenSuccess
                                                            "REJECTED" -> PinkLight
                                                            else -> YellowWarning
                                                        }
                                                    )
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        OutlinedButton(
                                                            onClick = { onPreviewVideo(req) },
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                                                            Spacer(modifier = Modifier.width(2.dp))
                                                            Text("Preview", fontSize = 10.sp)
                                                        }
                                                        if (!reqUrl.isNullOrBlank()) {
                                                            OutlinedButton(
                                                                onClick = {
                                                                    try {
                                                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(reqUrl))
                                                                        context.startActivity(intent)
                                                                    } catch (_: Exception) {}
                                                                },
                                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                                modifier = Modifier.height(28.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                                    contentDescription = null,
                                                                    tint = BlueSecondary,
                                                                    modifier = Modifier.size(13.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(2.dp))
                                                                Text("Link", fontSize = 10.sp, color = BlueSecondary)
                                                            }
                                                        }
                                                    }
                                                }
                                                if (!reqUrl.isNullOrBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = reqUrl,
                                                        fontSize = 10.sp,
                                                        color = BlueSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.clickable {
                                                            try {
                                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(reqUrl))
                                                                context.startActivity(intent)
                                                            } catch (_: Exception) {}
                                                        }
                                                    )
                                                }
                                                if (req.createdAt.isNotBlank()) {
                                                    Text(
                                                        text = req.createdAt,
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {
                                if (data.youtubeSubscriptions.isEmpty()) {
                                    item {
                                        Text(
                                            text = "No @YouTube channels subscribed yet.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    items(data.youtubeSubscriptions, key = { "sub_${it.handle}" }) { sub ->
                                        val cleanHandle = sub.handle.removePrefix("@").let { "@$it" }
                                        val channelUrl = "https://www.youtube.com/$cleanHandle"
                                        Card(
                                            shape = RoundedCornerShape(10.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                                            )
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.clickable {
                                                                try {
                                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(channelUrl))
                                                                    context.startActivity(intent)
                                                                } catch (_: Exception) {}
                                                            }
                                                        ) {
                                                            Text(
                                                                text = sub.handle,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontSize = 13.sp,
                                                                color = BlueSecondary
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Icon(
                                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                                contentDescription = "Open Channel",
                                                                tint = BlueSecondary,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = sub.title,
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    val trustColor = when (sub.trustLevel) {
                                                        "TRUSTED" -> GreenSuccess
                                                        "BLOCKED" -> PinkLight
                                                        else -> YellowWarning
                                                    }
                                                    val trustLabel = when (sub.trustLevel) {
                                                        "TRUSTED" -> "✓ Trusted"
                                                        "BLOCKED" -> "Blocked"
                                                        else -> "Supervised"
                                                    }
                                                    Text(
                                                        text = trustLabel,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = trustColor
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    listOf(
                                                        "TRUSTED" to "Trust (Auto)",
                                                        "SUPERVISED" to "Supervise",
                                                        "BLOCKED" to "Block"
                                                    ).forEach { (level, label) ->
                                                        val isCurrent = sub.trustLevel == level
                                                        OutlinedButton(
                                                            onClick = {
                                                                if (!isCurrent) {
                                                                    scope.launch {
                                                                        repository.updateChildYouTubeSubscriptionTrust(
                                                                            childId = child.id,
                                                                            handle = sub.handle,
                                                                            trustLevel = level
                                                                        )
                                                                        loadHistory()
                                                                    }
                                                                }
                                                            },
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                            modifier = Modifier.height(30.dp).weight(1f)
                                                        ) {
                                                            Text(
                                                                text = label,
                                                                fontSize = 10.sp,
                                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                                                color = if (isCurrent) PinkPrimary else MaterialTheme.colorScheme.onSurface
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
                    }
                }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurateChildVideosView(
    child: ParentChildDto,
    repository: FamiSpaceRepository,
    onChildUpdated: (curatedPlaylistIds: List<String>, curatedChannelIds: List<String>, curatedVideoIds: List<String>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var curationData by remember { mutableStateOf<ChildCurationDataDto?>(null) }

    var showAddUrlInput by remember { mutableStateOf(false) }
    var urlInput by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var catalogQuery by remember { mutableStateOf("") }
    var catalogResults by remember { mutableStateOf<List<Video>>(emptyList()) }
    var isSearchingCatalog by remember { mutableStateOf(false) }
    var previewingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var previewingChannel by remember { mutableStateOf<Channel?>(null) }
    var previewingVideo by remember { mutableStateOf<Video?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showParentPicksScreen by remember { mutableStateOf(false) }
    var pendingThumbTarget by remember { mutableStateOf<((String) -> Unit)?>(null) }
    val playlistThumbPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val callback = pendingThumbTarget
        pendingThumbTarget = null
        if (uri != null && callback != null) {
            isBusy = true
            scope.launch {
                val dataUrl = withContext(Dispatchers.IO) {
                    compressThumbnailUriToDataUrl(context, uri)
                }
                isBusy = false
                if (dataUrl == null) {
                    Toast.makeText(context, "Could not read selected image.", Toast.LENGTH_SHORT).show()
                } else {
                    callback(dataUrl)
                }
            }
        }
    }

    fun reloadCuration(notifyParent: Boolean = false) {
        scope.launch {
            isLoading = curationData == null
            errorMsg = null
            repository.getChildCuration(child.id)
                .onSuccess { data ->
                    curationData = data
                    if (notifyParent) {
                        onChildUpdated(data.curatedPlaylistIds, data.curatedChannelIds, data.curatedVideoIds)
                    }
                }
                .onFailure { err ->
                    errorMsg = err.message ?: "Failed to load curation"
                }
            isLoading = false
        }
    }

    LaunchedEffect(child.id) {
        reloadCuration()
    }

    if (showParentPicksScreen) {
        var previewingRequest by remember { mutableStateOf<ParentVideoRequestDto?>(null) }
        ManageParentPicksView(
            child = child,
            parentPicks = curationData?.parentPicks.orEmpty(),
            hiddenParentPicks = curationData?.hiddenParentPicks.orEmpty(),
            unapprovedRequests = curationData?.unapprovedRequests.orEmpty(),
            parentPicksMode = curationData?.parentPicksMode ?: "TV",
            isBusy = isBusy,
            errorMsg = errorMsg,
            onBack = { showParentPicksScreen = false },
            onToggleMode = { nextMode ->
                isBusy = true
                scope.launch {
                    repository.setChildPlaylistMode(child.id, "pl-parent-picks", nextMode)
                        .onSuccess {
                            reloadCuration(notifyParent = false)
                            Toast.makeText(
                                context,
                                "Parent Picks set to ${if (nextMode == "TV") "TV Mode" else "On-Demand"}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        .onFailure { err -> errorMsg = err.message }
                    isBusy = false
                }
            },
            onWatch = { vid -> previewingVideo = vid },
            onRemove = { vid ->
                isBusy = true
                scope.launch {
                    repository.removeChildParentPick(child.id, vid.id)
                        .onSuccess {
                            reloadCuration(notifyParent = true)
                            Toast.makeText(
                                context,
                                "Removed from Parent Picks (still approved — add back anytime under Removed)",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        .onFailure { err -> errorMsg = err.message }
                    isBusy = false
                }
            },
            onRestore = { vid ->
                isBusy = true
                scope.launch {
                    repository.addChildCuratedVideo(child.id, videoId = vid.id)
                        .onSuccess {
                            reloadCuration(notifyParent = true)
                            Toast.makeText(
                                context,
                                "Added back to Parent Picks!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        .onFailure { err -> errorMsg = err.message }
                    isBusy = false
                }
            },
            onPreviewRequest = { req -> previewingRequest = req },
            onApproveRequest = { req ->
                isBusy = true
                scope.launch {
                    repository.decideParentVideoRequest(req.id, "APPROVED")
                        .onSuccess {
                            reloadCuration(notifyParent = true)
                            Toast.makeText(
                                context,
                                "Approved and added to Parent Picks!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        .onFailure { err -> errorMsg = err.message }
                    isBusy = false
                }
            }
        )
        previewingVideo?.let { vid ->
            VideoPreviewDialog(
                video = vid,
                onDismiss = { previewingVideo = null }
            )
        }
        previewingRequest?.let { req ->
            ParentVideoPreviewDialog(
                request = req,
                isPending = req.status.equals("PENDING", ignoreCase = true),
                isBusy = isBusy,
                onDismiss = { previewingRequest = null },
                onDecide = { id, dec ->
                    isBusy = true
                    scope.launch {
                        repository.decideParentVideoRequest(id, dec)
                            .onSuccess {
                                reloadCuration(notifyParent = true)
                                Toast.makeText(
                                    context,
                                    if (dec == "APPROVED") "Approved and added to Parent Picks!" else "Request declined",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            .onFailure { err -> errorMsg = err.message }
                        isBusy = false
                    }
                }
            )
        }
        return
    }

    BackHandler(enabled = !isBusy) { onBack() }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "${child.name} • Curate Videos",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isBusy) "Updating changes…" else "Add videos or choose Team FamiSpace playlists",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isBusy) PinkPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, enabled = !isBusy) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (isBusy) {
                            Surface(
                                color = PinkPrimary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 2.dp,
                                        color = PinkPrimary
                                    )
                                    Text(
                                        text = "Updating…",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PinkPrimary
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent
                    )
                )
                if (isBusy) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = PinkPrimary,
                        trackColor = PinkPrimary.copy(alpha = 0.15f)
                    )
                }
            }
        }
    ) { innerPadding ->
        if (isLoading && curationData == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PinkPrimary)
            }
            return@Scaffold
        }

        val data = curationData
        val isToddlerChild = (data?.childAgeRating ?: child.ageRating).equals("TODDLER", ignoreCase = true)
        val curatedPlaylistSet = data?.curatedPlaylistIds?.toSet().orEmpty()
        val curatedChannelSet = data?.curatedChannelIds?.toSet().orEmpty()
        val curatedVideoSet = data?.curatedVideoIds?.toSet().orEmpty()
        val totalVideos = data?.totalCuratedVideos ?: 0

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "curation_summary") {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (totalVideos == 0) YellowWarning.copy(alpha = 0.14f) else GreenSuccess.copy(alpha = 0.12f)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (totalVideos == 0) {
                                "No curated videos yet for ${child.name}"
                            } else {
                                "$totalVideos curated video(s) active"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (totalVideos == 0) YellowWarning else GreenSuccess
                        )
                        Text(
                            text = if (totalVideos == 0) {
                                if (isToddlerChild) {
                                    "Choose pre-curated or custom Toddler TV channels below, or paste a video link."
                                } else {
                                    "Choose playlists or channels below, or paste a YouTube/video link or pick from our safe catalog."
                                }
                            } else {
                                if (isToddlerChild) {
                                    "${curatedPlaylistSet.size} Toddler TV channel(s) • ${curatedVideoSet.size} individual video(s)"
                                } else {
                                    "${curatedPlaylistSet.size} playlist(s) • ${curatedChannelSet.size} YouTube channel(s) • ${curatedVideoSet.size} individual video(s)"
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (errorMsg != null) {
                item(key = "curation_error") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item(key = "add_individual_video") {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Add an Individual Video",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (showAddUrlInput) {
                                TextButton(
                                    onClick = { showAddUrlInput = false },
                                    enabled = !isBusy
                                ) {
                                    Text("Cancel")
                                }
                            } else {
                                Button(
                                    onClick = { showAddUrlInput = true },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Video", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (showAddUrlInput) {
                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = { urlInput = it },
                                label = { Text("YouTube or video URL") },
                                placeholder = { Text("https://youtube.com/watch?v=...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = titleInput,
                                    onValueChange = { titleInput = it },
                                    label = { Text("Title (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val trimmedUrl = urlInput.trim()
                                        if (trimmedUrl.isBlank()) {
                                            errorMsg = "Please enter a video URL."
                                            return@Button
                                        }
                                        isBusy = true
                                        errorMsg = null
                                        scope.launch {
                                            repository.addChildCuratedVideo(
                                                childId = child.id,
                                                url = trimmedUrl,
                                                title = titleInput.trim().ifBlank { null }
                                            ).onSuccess {
                                                urlInput = ""
                                                titleInput = ""
                                                showAddUrlInput = false
                                                Toast.makeText(context, "Video added for ${child.name}", Toast.LENGTH_SHORT).show()
                                                reloadCuration(notifyParent = true)
                                            }.onFailure { err ->
                                                errorMsg = err.message ?: "Failed to add video"
                                            }
                                            isBusy = false
                                        }
                                    },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary)
                                ) {
                                    Text("Add URL", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = catalogQuery,
                                onValueChange = { catalogQuery = it },
                                label = { Text("Search FamiSpace safe catalog") },
                                placeholder = { Text("e.g. phonics, animals, origami") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    isSearchingCatalog = true
                                    scope.launch {
                                        repository.getVideos(search = catalogQuery.trim())
                                            .onSuccess { list -> catalogResults = list.take(8) }
                                            .onFailure { err -> errorMsg = err.message }
                                        isSearchingCatalog = false
                                    }
                                },
                                enabled = !isSearchingCatalog && !isBusy
                            ) {
                                Text(if (isSearchingCatalog) "..." else "Find")
                            }
                        }

                        if (catalogResults.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                catalogResults.forEach { vid ->
                                    val alreadyAdded = curatedVideoSet.contains(vid.id)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = vid.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${vid.category} • ${vid.duration}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (alreadyAdded) {
                                            Text(
                                                text = "Added ✓",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = GreenSuccess
                                            )
                                        } else {
                                            TextButton(
                                                onClick = {
                                                    isBusy = true
                                                    scope.launch {
                                                        repository.addChildCuratedVideo(childId = child.id, videoId = vid.id)
                                                            .onSuccess { reloadCuration(notifyParent = true) }
                                                            .onFailure { err -> errorMsg = err.message }
                                                        isBusy = false
                                                    }
                                                },
                                                enabled = !isBusy
                                            ) {
                                                Text("+ Add", fontWeight = FontWeight.Bold, color = PinkPrimary)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val addedVideos = data?.addedVideos.orEmpty()
                        if (addedVideos.isNotEmpty()) {
                            HorizontalDivider()
                            Text(
                                text = "Individually Added (${addedVideos.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            addedVideos.forEach { vid ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = vid.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = vid.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = { previewingVideo = vid }) {
                                        Text("Watch", fontSize = 12.sp)
                                    }
                                    TextButton(
                                        onClick = {
                                            isBusy = true
                                            scope.launch {
                                                repository.removeChildCuratedVideo(child.id, vid.id)
                                                    .onSuccess { reloadCuration(notifyParent = true) }
                                                    .onFailure { err -> errorMsg = err.message }
                                                isBusy = false
                                            }
                                        },
                                        enabled = !isBusy
                                    ) {
                                        Text("Remove", color = PinkLight, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val parentPicks = data?.parentPicks.orEmpty()
            val hiddenParentPicks = data?.hiddenParentPicks.orEmpty()
            val unapprovedRequests = data?.unapprovedRequests.orEmpty()
            if (parentPicks.isNotEmpty() || hiddenParentPicks.isNotEmpty() || unapprovedRequests.isNotEmpty()) {
                item(key = "parent_picks_card") {
                    val picksMode = (data?.parentPicksMode ?: "TV").uppercase()
                    val modeLabel = if (picksMode == "TV") "📺 TV Mode" else "🎬 On-Demand"
                    val extraParts = buildList {
                        if (hiddenParentPicks.isNotEmpty()) add("${hiddenParentPicks.size} removed")
                        if (unapprovedRequests.isNotEmpty()) add("${unapprovedRequests.size} not approved")
                    }
                    val subtitleSuffix = if (extraParts.isNotEmpty()) " • ${extraParts.joinToString(", ")}" else ""
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.clickable { showParentPicksScreen = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "⭐ Parent Picks (${parentPicks.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$modeLabel • Auto-grouped videos not in a subscribed playlist$subtitleSuffix",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { showParentPicksScreen = true },
                                colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Manage", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item(key = "recommended_playlists_header") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isToddlerChild) {
                            "Pre-Curated Toddler TV Channels (Team FamiSpace)"
                        } else {
                            "Recommended Playlists by Team FamiSpace"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isToddlerChild) {
                            "Ready-made calm Toddler TV channels curated by Team FamiSpace (or create your own in Curator Studio)."
                        } else {
                            "Ready-made playlists already filled with vetted videos."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val recommended = (data?.recommendedPlaylists.orEmpty()).sortedWith(
                compareBy<Playlist>(
                    { if (curatedPlaylistSet.contains(it.id)) 0 else 1 },
                    { if (it.ageRating == (data?.childAgeRating ?: child.ageRating)) 0 else if (it.ageRating == "ALL") 1 else 2 }
                )
            )
            items(recommended, key = { "rec_${it.id}" }) { pl ->
                val isSelected = curatedPlaylistSet.contains(pl.id)
                val count = if (pl.videoCount > 0) pl.videoCount else pl.videoIds.size
                val previewTitles = pl.previewVideos.take(3).joinToString(" · ") { it.title }
                val previewThumbUrls = pl.previewVideos.map { it.thumbnailUrl }.filter { it.isNotBlank() }.distinct()
                val hasAnyCover = pl.thumbnailUrl.isNotBlank() || previewThumbUrls.isNotEmpty()
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) GreenSuccess.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.clickable { previewingPlaylist = pl }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasAnyCover) {
                                PlaylistThumbnailCarousel(
                                    coverUrl = pl.thumbnailUrl,
                                    videoThumbnailUrls = previewThumbUrls,
                                    contentDescription = pl.title,
                                    modifier = Modifier
                                        .size(width = 64.dp, height = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pl.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                val plModeLabel = if (pl.mode.equals("TV", ignoreCase = true) || pl.ageRating.equals("TODDLER", ignoreCase = true)) "TV Mode" else "On-Demand"
                                Text(
                                    text = "$count videos • ${pl.ageRating.replace('_', ' ')} • $plModeLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BlueSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            val isTv = pl.mode.equals("TV", ignoreCase = true) || (pl.mode.isBlank() && isToddlerChild)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = {
                                        isBusy = true
                                        val nextMode = if (isTv) "ON_DEMAND" else "TV"
                                        scope.launch {
                                            repository.setChildPlaylistMode(child.id, pl.id, nextMode)
                                                .onSuccess { reloadCuration(notifyParent = true) }
                                                .onFailure { err -> errorMsg = err.message }
                                            isBusy = false
                                        }
                                    },
                                    enabled = !isBusy,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (isTv) "📺 TV" else "🎬 On-Demand",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (isSelected) {
                                    OutlinedButton(
                                        onClick = {
                                            isBusy = true
                                            scope.launch {
                                                repository.toggleChildPlaylist(child.id, pl.id, add = false)
                                                    .onSuccess { reloadCuration(notifyParent = true) }
                                                    .onFailure { err -> errorMsg = err.message }
                                                isBusy = false
                                            }
                                        },
                                        enabled = !isBusy
                                    ) {
                                        Text("✓ Added", color = GreenSuccess, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            isBusy = true
                                            scope.launch {
                                                repository.toggleChildPlaylist(child.id, pl.id, add = true)
                                                    .onSuccess { reloadCuration(notifyParent = true) }
                                                    .onFailure { err -> errorMsg = err.message }
                                                isBusy = false
                                            }
                                        },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary)
                                    ) {
                                        Text("+ Choose", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        if (pl.description.isNotBlank()) {
                            Text(
                                text = pl.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (pl.tags.isNotEmpty()) {
                            Text(
                                text = pl.tags.take(4).joinToString(" · ") { "#$it" },
                                style = MaterialTheme.typography.labelSmall,
                                color = BlueSecondary
                            )
                        }
                        if (previewTitles.isNotBlank()) {
                            Text(
                                text = "Includes: $previewTitles",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            val recommendedChannels = (data?.recommendedChannels.orEmpty()).sortedWith(
                compareBy<Channel>(
                    { if (curatedChannelSet.contains(it.id)) 0 else 1 },
                    {
                        val r = it.ageRating ?: "ALL"
                        if (r == (data?.childAgeRating ?: child.ageRating)) 0 else if (r == "ALL") 1 else 2
                    }
                )
            )
            item(key = "parent_custom_playlists_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Your Custom Playlists",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Create your own playlists and optionally publish them for other parents.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showCreatePlaylistDialog = true },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("+ Create", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            val parentCustom = data?.parentPlaylists.orEmpty()
            items(parentCustom, key = { "par_${it.id}" }) { pl ->
                val isSelected = curatedPlaylistSet.contains(pl.id)
                val isPublished = pl.isRecommended
                val count = if (pl.videoCount > 0) pl.videoCount else pl.videoIds.size
                val coverUrl = pl.thumbnailUrl.ifBlank { pl.previewVideos.firstOrNull()?.thumbnailUrl.orEmpty() }
                val isTv = pl.mode.equals("TV", ignoreCase = true) || (pl.mode.isBlank() && isToddlerChild)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) GreenSuccess.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.clickable { previewingPlaylist = pl }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (coverUrl.isNotBlank()) {
                                AsyncImage(
                                    model = coverUrl,
                                    contentDescription = pl.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 64.dp, height = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pl.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$count videos • ${if (isTv) "TV Mode" else "On-Demand"} • ${if (isPublished) "🌐 Published" else "🔒 Private"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BlueSecondary
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    isBusy = true
                                    scope.launch {
                                        repository.toggleChildPlaylist(child.id, pl.id, add = !isSelected)
                                            .onSuccess { reloadCuration(notifyParent = true) }
                                            .onFailure { err -> errorMsg = err.message }
                                        isBusy = false
                                    }
                                },
                                enabled = !isBusy,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (isSelected) "✓ Added" else "+ Choose",
                                    fontSize = 11.sp,
                                    color = if (isSelected) GreenSuccess else PinkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    isBusy = true
                                    val nextMode = if (isTv) "ON_DEMAND" else "TV"
                                    scope.launch {
                                        repository.setChildPlaylistMode(child.id, pl.id, nextMode)
                                            .onSuccess { reloadCuration(notifyParent = true) }
                                            .onFailure { err -> errorMsg = err.message }
                                        isBusy = false
                                    }
                                },
                                enabled = !isBusy,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(if (isTv) "📺 TV" else "🎬 On-Demand", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (!isToddlerChild && recommendedChannels.isNotEmpty()) {
                item(key = "recommended_channels_header") {
                    Column(
                        modifier = Modifier.padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Recommended YouTube Channels",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Subscribe your child to curated YouTube channels (no child Google account needed); new videos added to a channel appear automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(recommendedChannels, key = { "rec_ch_${it.id}" }) { ch ->
                    val isSub = curatedChannelSet.contains(ch.id)
                    val chCount = ch.videoCount
                    val chAge = ch.ageRating ?: "ALL"
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSub) GreenSuccess.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.clickable { previewingChannel = ch }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val chCoverUrl = ch.thumbnailUrl.ifBlank { ch.bannerUrl.orEmpty().ifBlank { ch.avatarUrl } }
                                if (chCoverUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = chCoverUrl,
                                        contentDescription = ch.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 64.dp, height = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ch.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "YouTube Channel • $chCount videos • ${chAge.replace('_', ' ')}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BlueSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                if (isSub) {
                                    OutlinedButton(
                                        onClick = {
                                            isBusy = true
                                            scope.launch {
                                                repository.toggleChildChannel(child.id, ch.id, add = false)
                                                    .onSuccess { reloadCuration(notifyParent = true) }
                                                    .onFailure { err -> errorMsg = err.message }
                                                isBusy = false
                                            }
                                        },
                                        enabled = !isBusy
                                    ) {
                                        Text("✓ Subscribed", color = GreenSuccess, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            isBusy = true
                                            scope.launch {
                                                repository.toggleChildChannel(child.id, ch.id, add = true)
                                                    .onSuccess { reloadCuration(notifyParent = true) }
                                                    .onFailure { err -> errorMsg = err.message }
                                                isBusy = false
                                            }
                                        },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary)
                                    ) {
                                        Text("+ Subscribe", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            if (ch.description.isNotBlank()) {
                                Text(
                                    text = ch.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        val isToddlerForDialog = (curationData?.childAgeRating ?: child.ageRating).equals("TODDLER", ignoreCase = true)
        var newTitle by remember { mutableStateOf("") }
        var newThumb by remember { mutableStateOf("") }
        var newMode by remember { mutableStateOf(if (isToddlerForDialog) "TV" else "ON_DEMAND") }
        var newPublish by remember { mutableStateOf(false) }
        val candidateVideos = remember(curationData) {
            ((curationData?.addedVideos.orEmpty()) + (curationData?.parentPicks.orEmpty()))
                .distinctBy { it.id }
        }
        var selectedVideoIds by remember { mutableStateOf(emptySet<String>()) }

        AlertDialog(
            onDismissRequest = { if (!isBusy) showCreatePlaylistDialog = false },
            title = { Text("Create Custom Playlist", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Playlist title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Playlist Thumbnail (optional)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (newThumb.isNotBlank()) {
                            AsyncImage(
                                model = newThumb,
                                contentDescription = "Selected playlist thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    pendingThumbTarget = { dataUrl -> newThumb = dataUrl }
                                    playlistThumbPickerLauncher.launch("image/*")
                                },
                                enabled = !isBusy
                            ) {
                                Text(if (newThumb.isBlank()) "Upload Image" else "Change Image")
                            }
                            if (newThumb.isNotBlank()) {
                                TextButton(
                                    onClick = { newThumb = "" },
                                    enabled = !isBusy
                                ) {
                                    Text("Remove")
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = newMode == "TV",
                            onClick = { newMode = "TV" },
                            label = { Text("📺 TV Mode") }
                        )
                        FilterChip(
                            selected = newMode == "ON_DEMAND",
                            onClick = { newMode = "ON_DEMAND" },
                            label = { Text("🎬 On-Demand") }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { newPublish = !newPublish },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = newPublish, onCheckedChange = { newPublish = it })
                        Text("Publish for other parents", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (candidateVideos.isEmpty()) {
                        Text(
                            text = "Optional: you can add videos to this playlist later.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Videos (${selectedVideoIds.size} selected — optional)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        candidateVideos.forEach { vid ->
                            val checked = vid.id in selectedVideoIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedVideoIds = if (checked) selectedVideoIds - vid.id else selectedVideoIds + vid.id
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { next ->
                                        selectedVideoIds = if (next) selectedVideoIds + vid.id else selectedVideoIds - vid.id
                                    }
                                )
                                Text(
                                    text = vid.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanTitle = newTitle.trim()
                        if (cleanTitle.isBlank()) {
                            errorMsg = "Playlist title is required."
                            return@Button
                        }
                        isBusy = true
                        scope.launch {
                            repository.createParentPlaylist(
                                title = cleanTitle,
                                thumbnailUrl = newThumb.trim().ifBlank { null },
                                ageRating = curationData?.childAgeRating ?: child.ageRating,
                                mode = newMode,
                                isPublished = newPublish,
                                videoIds = selectedVideoIds.toList()
                            ).onSuccess { created ->
                                repository.toggleChildPlaylist(child.id, created.id, add = true)
                                showCreatePlaylistDialog = false
                                Toast.makeText(context, "Playlist created!", Toast.LENGTH_SHORT).show()
                                reloadCuration(notifyParent = true)
                            }.onFailure { err ->
                                errorMsg = err.message ?: "Failed to create playlist"
                            }
                            isBusy = false
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary)
                ) {
                    Text(if (isBusy) "Creating…" else "Create", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCreatePlaylistDialog = false },
                    enabled = !isBusy
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    previewingChannel?.let { ch ->
        val isSub = curationData?.curatedChannelIds?.contains(ch.id) == true
        ChannelPreviewDialog(
            channel = ch,
            repository = repository,
            isSubscribed = isSub,
            onToggleChannel = {
                isBusy = true
                scope.launch {
                    repository.toggleChildChannel(child.id, ch.id, add = !isSub)
                        .onSuccess { reloadCuration(notifyParent = true) }
                        .onFailure { err -> errorMsg = err.message }
                    isBusy = false
                }
            },
            onDismiss = { previewingChannel = null }
        )
    }

    previewingPlaylist?.let { pl ->
        val isAdded = curationData?.curatedPlaylistIds?.contains(pl.id) == true
        PlaylistPreviewDialog(
            playlist = pl,
            repository = repository,
            isAdded = isAdded,
            onTogglePlaylist = {
                isBusy = true
                scope.launch {
                    repository.toggleChildPlaylist(child.id, pl.id, add = !isAdded)
                        .onSuccess { reloadCuration(notifyParent = true) }
                        .onFailure { err -> errorMsg = err.message }
                    isBusy = false
                }
            },
            onDismiss = { previewingPlaylist = null }
        )
    }

    previewingVideo?.let { vid ->
        VideoPreviewDialog(
            video = vid,
            onDismiss = { previewingVideo = null }
        )
    }
}

@Composable
private fun ChannelPreviewDialog(
    channel: Channel,
    repository: FamiSpaceRepository,
    isSubscribed: Boolean? = null,
    onToggleChannel: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var videos by remember { mutableStateOf<List<Video>>(emptyList()) }
    var activeVideo by remember { mutableStateOf<Video?>(null) }

    LaunchedEffect(channel.id) {
        isLoading = true
        errorMsg = null
        repository.getChannelDetail(channel.id)
            .onSuccess { detail -> videos = detail.videos }
            .onFailure { err -> errorMsg = err.message ?: "Unable to load channel videos" }
        isLoading = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "YouTube Channel • ${if (videos.isNotEmpty()) videos.size else channel.videoCount} videos • ${(channel.ageRating ?: "ALL").replace('_', ' ')}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BlueSecondary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                    }
                }

                if (channel.description.isNotBlank()) {
                    Text(
                        text = channel.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                activeVideo?.let { playing ->
                    val ytId = playing.youtubeVideoId?.takeIf { it.isNotBlank() } ?: run {
                        "vi/([^/]+)".toRegex().find(playing.thumbnailUrl)?.groupValues?.getOrNull(1)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!ytId.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black)
                            ) {
                                YouTubeIFramePlayer(
                                    videoId = ytId,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(playing.sourceUrl)))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Open Video in Browser")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = playing.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { activeVideo = null }) {
                                Text("Hide Player", fontSize = 11.sp)
                            }
                        }
                    }
                }

                HorizontalDivider()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) {
                    when {
                        isLoading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = PinkPrimary, modifier = Modifier.size(28.dp))
                            }
                        }
                        errorMsg != null -> {
                            Text(
                                text = errorMsg!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = PinkLight,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        videos.isEmpty() -> {
                            Text(
                                text = "No approved videos in this channel yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        else -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.heightIn(max = 280.dp)
                            ) {
                                items(videos, key = { it.id }) { vid ->
                                    val isPlayingThis = activeVideo?.id == vid.id
                                    val mins = vid.duration / 60
                                    val secs = vid.duration % 60
                                    val durLabel = if (vid.duration > 0) "${mins}:${secs.toString().padStart(2, '0')}" else ""
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isPlayingThis) PinkPrimary.copy(alpha = 0.12f)
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                            )
                                            .clickable { activeVideo = vid }
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (vid.thumbnailUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = vid.thumbnailUrl,
                                                contentDescription = vid.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .width(72.dp)
                                                    .height(44.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = vid.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = listOfNotNull(
                                                    vid.channelTitle.takeIf { it.isNotBlank() },
                                                    durLabel.takeIf { it.isNotBlank() }
                                                ).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = if (isPlayingThis) "Playing" else "▶ Watch",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isPlayingThis) GreenSuccess else PinkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (onToggleChannel != null && isSubscribed != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Close")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (isSubscribed) {
                            OutlinedButton(onClick = onToggleChannel) {
                                Text("✓ Subscribed (Remove)", color = GreenSuccess, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = onToggleChannel,
                                colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary)
                            ) {
                                Text("+ Subscribe Child", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistPreviewDialog(
    playlist: Playlist,
    repository: FamiSpaceRepository,
    isAdded: Boolean? = null,
    onTogglePlaylist: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var videos by remember { mutableStateOf<List<Video>>(emptyList()) }
    var activeVideo by remember { mutableStateOf<Video?>(null) }

    LaunchedEffect(playlist.id) {
        isLoading = true
        errorMsg = null
        repository.getPlaylistDetail(playlist.id)
            .onSuccess { detail ->
                videos = detail.videos
            }
            .onFailure { err ->
                errorMsg = err.message ?: "Unable to load playlist videos"
            }
        isLoading = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playlist.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${if (videos.isNotEmpty()) videos.size else playlist.videoCount} videos • ${playlist.ageRating.replace('_', ' ')}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BlueSecondary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                    }
                }

                if (playlist.description.isNotBlank()) {
                    Text(
                        text = playlist.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                activeVideo?.let { playing ->
                    val ytId = playing.youtubeVideoId?.takeIf { it.isNotBlank() } ?: run {
                        "vi/([^/]+)".toRegex().find(playing.thumbnailUrl)?.groupValues?.getOrNull(1)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!ytId.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black)
                            ) {
                                YouTubeIFramePlayer(
                                    videoId = ytId,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(playing.sourceUrl)))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Open Video in Browser")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = playing.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { activeVideo = null }) {
                                Text("Hide Player", fontSize = 11.sp)
                            }
                        }
                    }
                }

                HorizontalDivider()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) {
                    when {
                        isLoading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = PinkPrimary, modifier = Modifier.size(28.dp))
                            }
                        }
                        errorMsg != null -> {
                            Text(
                                text = errorMsg!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = PinkLight,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        videos.isEmpty() -> {
                            Text(
                                text = "No approved videos in this playlist yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        else -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.heightIn(max = 280.dp)
                            ) {
                                items(videos, key = { it.id }) { vid ->
                                    val isPlayingThis = activeVideo?.id == vid.id
                                    val mins = vid.duration / 60
                                    val secs = vid.duration % 60
                                    val durLabel = if (vid.duration > 0) "${mins}:${secs.toString().padStart(2, '0')}" else ""
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isPlayingThis) PinkPrimary.copy(alpha = 0.12f)
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                            )
                                            .clickable { activeVideo = vid }
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (vid.thumbnailUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = vid.thumbnailUrl,
                                                contentDescription = vid.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .width(72.dp)
                                                    .height(44.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = vid.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = listOfNotNull(
                                                    vid.channelTitle.takeIf { it.isNotBlank() },
                                                    durLabel.takeIf { it.isNotBlank() }
                                                ).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = if (isPlayingThis) "Playing" else "▶ Watch",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isPlayingThis) GreenSuccess else PinkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (onTogglePlaylist != null && isAdded != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Close")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (isAdded) {
                            OutlinedButton(onClick = onTogglePlaylist) {
                                Text("✓ Added (Remove)", color = GreenSuccess, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = onTogglePlaylist,
                                colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary)
                            ) {
                                Text("+ Add to Child", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ManageParentPicksView(
    child: ParentChildDto,
    parentPicks: List<Video>,
    hiddenParentPicks: List<Video>,
    unapprovedRequests: List<ParentVideoRequestDto>,
    parentPicksMode: String,
    isBusy: Boolean,
    errorMsg: String?,
    onBack: () -> Unit,
    onToggleMode: (String) -> Unit,
    onWatch: (Video) -> Unit,
    onRemove: (Video) -> Unit,
    onRestore: (Video) -> Unit,
    onPreviewRequest: (ParentVideoRequestDto) -> Unit,
    onApproveRequest: (ParentVideoRequestDto) -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Active, 1 = Removed, 2 = Not Approved
    var searchQuery by remember { mutableStateOf("") }
    var sourceFilter by remember { mutableStateOf("ALL") } // ALL, INDIVIDUAL, CHANNEL, APPROVED_REQUEST

    val normalizedMode = parentPicksMode.uppercase()
    val filteredVideos = remember(parentPicks, searchQuery, sourceFilter) {
        val q = searchQuery.trim().lowercase()
        parentPicks.filter { v ->
            val src = v.parentPickSource ?: "INDIVIDUAL"
            val matchesSource = sourceFilter == "ALL" || src == sourceFilter
            val matchesQuery = q.isEmpty() ||
                v.title.lowercase().contains(q) ||
                v.channelTitle.lowercase().contains(q) ||
                v.category.lowercase().contains(q)
            matchesSource && matchesQuery
        }
    }
    val filteredRemoved = remember(hiddenParentPicks, searchQuery) {
        val q = searchQuery.trim().lowercase()
        hiddenParentPicks.filter { v ->
            q.isEmpty() ||
                v.title.lowercase().contains(q) ||
                v.channelTitle.lowercase().contains(q) ||
                v.category.lowercase().contains(q)
        }
    }
    val filteredRequests = remember(unapprovedRequests, searchQuery) {
        val q = searchQuery.trim().lowercase()
        unapprovedRequests.filter { r ->
            q.isEmpty() ||
                r.title.lowercase().contains(q) ||
                r.channelTitle.lowercase().contains(q) ||
                r.status.lowercase().contains(q)
        }
    }

    BackHandler(enabled = !isBusy) { onBack() }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "${child.name} • Parent Picks",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isBusy) "Updating changes…" else "${parentPicks.size} video(s) not in a subscribed playlist",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isBusy) PinkPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, enabled = !isBusy) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (isBusy) {
                            Surface(
                                color = PinkPrimary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 2.dp,
                                        color = PinkPrimary
                                    )
                                    Text(
                                        text = "Updating…",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PinkPrimary
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent
                    )
                )
                if (isBusy) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = PinkPrimary,
                        trackColor = PinkPrimary.copy(alpha = 0.15f)
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (errorMsg != null) {
                item(key = "pp_error") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item(key = "pp_mode_card") {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Playback Mode",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (normalizedMode == "TV") {
                                    "Plays as a calm looping TV channel"
                                } else {
                                    "Kids pick videos on demand"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                onToggleMode(if (normalizedMode == "TV") "ON_DEMAND" else "TV")
                            },
                            enabled = !isBusy
                        ) {
                            Text(
                                text = if (normalizedMode == "TV") "📺 TV Mode" else "🎬 On-Demand",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            item(key = "pp_section_tabs") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = listOf(
                        0 to "Active (${parentPicks.size})",
                        1 to "Removed (${hiddenParentPicks.size})",
                        2 to "Not Approved (${unapprovedRequests.size})"
                    )
                    tabs.forEach { (idx, label) ->
                        FilterChip(
                            selected = selectedSection == idx,
                            onClick = { selectedSection = idx },
                            label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
            }

            item(key = "pp_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search title, channel, or category…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (selectedSection == 0) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val filters = listOf(
                                "ALL" to "All (${parentPicks.size})",
                                "INDIVIDUAL" to "Individual",
                                "CHANNEL" to "Channel",
                                "APPROVED_REQUEST" to "Approved Request"
                            )
                            filters.forEach { (key, label) ->
                                FilterChip(
                                    selected = sourceFilter == key,
                                    onClick = { sourceFilter = key },
                                    label = { Text(label, fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }
            }

            if (selectedSection == 1) {
                item(key = "pp_removed_hint") {
                    Text(
                        text = "Approved videos removed from Parent Picks are not rejected. Tap Add Back anytime to return them to ${child.name}'s feed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (filteredRemoved.isEmpty()) {
                    item(key = "pp_removed_empty") {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Text(
                                text = if (hiddenParentPicks.isEmpty()) {
                                    "No removed videos. Videos you remove from Parent Picks stay approved and appear here."
                                } else {
                                    "No removed videos match your search."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(filteredRemoved, key = { "pp_rem_${it.id}" }) { vid ->
                        val sourceLabel = when (vid.parentPickSource) {
                            "INDIVIDUAL" -> "Individually Added"
                            "CHANNEL" -> "Subscribed Channel"
                            "APPROVED_REQUEST" -> "Approved Request"
                            else -> "Approved"
                        }
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (vid.thumbnailUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = vid.thumbnailUrl,
                                        contentDescription = vid.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 72.dp, height = 46.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = vid.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Approved • $sourceLabel • ${vid.channelTitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GreenSuccess,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    TextButton(
                                        onClick = { onWatch(vid) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Watch", fontSize = 12.sp)
                                    }
                                    TextButton(
                                        onClick = { onRestore(vid) },
                                        enabled = !isBusy,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Add Back", color = GreenSuccess, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (selectedSection == 2) {
                item(key = "pp_unapproved_hint") {
                    Text(
                        text = "Declined and pending video requests for ${child.name}. Preview and approve them anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (filteredRequests.isEmpty()) {
                    item(key = "pp_unapproved_empty") {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Text(
                                text = if (unapprovedRequests.isEmpty()) {
                                    "No rejected or pending videos right now."
                                } else {
                                    "No rejected or pending videos match your search."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(filteredRequests, key = { "pp_req_${it.id}" }) { req ->
                        val statusColor = if (req.status.equals("REJECTED", ignoreCase = true)) PinkLight else YellowWarning
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (req.thumbnailUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = req.thumbnailUrl,
                                        contentDescription = req.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 72.dp, height = 46.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = req.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${req.status} • ${req.channelTitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    TextButton(
                                        onClick = { onPreviewRequest(req) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Preview", fontSize = 12.sp)
                                    }
                                    TextButton(
                                        onClick = { onApproveRequest(req) },
                                        enabled = !isBusy,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Approve", color = GreenSuccess, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (filteredVideos.isEmpty()) {
                item(key = "pp_empty") {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = if (parentPicks.isEmpty()) {
                                "No videos left in Parent Picks. All allowed videos are inside subscribed playlists."
                            } else {
                                "No videos match your search or filter."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(filteredVideos, key = { "pp_${it.id}" }) { vid ->
                    val sourceLabel = when (vid.parentPickSource) {
                        "INDIVIDUAL" -> "Individually Added"
                        "CHANNEL" -> "Subscribed Channel"
                        "APPROVED_REQUEST" -> "Approved Request"
                        else -> "Parent Pick"
                    }
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (vid.thumbnailUrl.isNotBlank()) {
                                AsyncImage(
                                    model = vid.thumbnailUrl,
                                    contentDescription = vid.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 72.dp, height = 46.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = vid.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$sourceLabel • ${vid.channelTitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                TextButton(
                                    onClick = { onWatch(vid) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Watch", fontSize = 12.sp)
                                }
                                TextButton(
                                    onClick = { onRemove(vid) },
                                    enabled = !isBusy,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Remove", color = PinkLight, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoPreviewDialog(
    video: Video,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ytId = video.youtubeVideoId?.takeIf { it.isNotBlank() } ?: run {
        "vi/([^/]+)".toRegex().find(video.thumbnailUrl)?.groupValues?.getOrNull(1)
    }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                    }
                }
                if (!ytId.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                    ) {
                        YouTubeIFramePlayer(
                            videoId = ytId,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(video.sourceUrl)))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Video in Browser")
                    }
                }
                Text(
                    text = "${video.channelTitle.ifBlank { "FamiSpace" }} • ${video.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun compressAvatarUriToDataUrl(
    context: Context,
    uri: Uri,
    maxBytes: Int = 45_000
): String? = compressImageUriToDataUrl(
    context = context,
    uri = uri,
    targetDimensions = listOf(256 to 256, 192 to 192, 144 to 144),
    fallbackSize = 128 to 128,
    maxBytes = maxBytes
)

private fun compressThumbnailUriToDataUrl(
    context: Context,
    uri: Uri,
    maxBytes: Int = 60_000
): String? = compressImageUriToDataUrl(
    context = context,
    uri = uri,
    targetDimensions = listOf(480 to 270, 360 to 202, 320 to 180),
    fallbackSize = 256 to 144,
    maxBytes = maxBytes
)

private fun compressImageUriToDataUrl(
    context: Context,
    uri: Uri,
    targetDimensions: List<Pair<Int, Int>>,
    fallbackSize: Pair<Int, Int>,
    maxBytes: Int
): String? {
    return runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return@runCatching null

        var sampleSize = 1
        while (origW / sampleSize > 960 && origH / sampleSize > 960) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@runCatching null

        val targetRatio = targetDimensions.first().let { (w, h) -> w.toFloat() / h.toFloat() }
        val srcRatio = decoded.width.toFloat() / decoded.height.toFloat()
        val (cropW, cropH) = if (srcRatio > targetRatio) {
            ((decoded.height * targetRatio).toInt().coerceIn(1, decoded.width)) to decoded.height
        } else {
            decoded.width to ((decoded.width / targetRatio).toInt().coerceIn(1, decoded.height))
        }
        val xOffset = ((decoded.width - cropW) / 2).coerceAtLeast(0)
        val yOffset = ((decoded.height - cropH) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(decoded, xOffset, yOffset, cropW, cropH)
        if (cropped !== decoded) decoded.recycle()

        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        val mime = "image/webp"

        for ((targetW, targetH) in targetDimensions) {
            val scaled = if (cropped.width != targetW || cropped.height != targetH) {
                Bitmap.createScaledBitmap(cropped, targetW, targetH, true)
            } else {
                cropped
            }
            for (q in listOf(78, 65, 52)) {
                val baos = ByteArrayOutputStream()
                scaled.compress(format, q, baos)
                val bytes = baos.toByteArray()
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val dataUrl = "data:$mime;base64,$b64"
                if (dataUrl.length <= maxBytes) {
                    if (scaled !== cropped) scaled.recycle()
                    cropped.recycle()
                    return@runCatching dataUrl
                }
            }
            if (scaled !== cropped) scaled.recycle()
        }
        val (fbW, fbH) = fallbackSize
        val tiny = Bitmap.createScaledBitmap(cropped, fbW, fbH, true)
        cropped.recycle()
        val baos = ByteArrayOutputStream()
        tiny.compress(Bitmap.CompressFormat.JPEG, 55, baos)
        tiny.recycle()
        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        "data:image/jpeg;base64,$b64"
    }.getOrNull()
}
