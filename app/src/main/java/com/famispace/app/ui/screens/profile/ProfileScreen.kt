package com.famispace.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.famispace.app.data.model.Video
import com.famispace.app.ui.components.ChildAvatarImage
import com.famispace.app.data.repository.FamiSpaceRepository
import com.famispace.app.ui.components.ParentalGateDialog
import com.famispace.app.ui.components.VideoCard
import com.famispace.app.ui.theme.BlueSecondary
import com.famispace.app.ui.theme.PinkLight
import com.famispace.app.ui.theme.PinkPrimary
import com.famispace.app.ui.theme.YellowWarning
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    repository: FamiSpaceRepository,
    onBackClick: () -> Unit,
    onNavigateToFavorites: () -> Unit = {},
    onNavigateToParental: () -> Unit = {},
    onVideoClick: (String) -> Unit = {},
    onLoggedOut: () -> Unit
) {
    val prefs = repository.getPreferences()
    var showParentalGate by remember { mutableStateOf(false) }
    val themeMode by prefs.themeModeFlow.collectAsState()
    val ageFilter by prefs.ageFilterFlow.collectAsState()
    val favoriteIds by repository.favoriteIdsFlow.collectAsState()
    var favoriteVideos by remember { mutableStateOf<List<Video>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(favoriteIds) {
        scope.launch {
            val res = repository.getFavoriteVideos()
            favoriteVideos = res.getOrDefault(emptyList())
        }
    }

    val isParent = repository.isParentMode()
    val displayName = if (isParent) prefs.loggedInName.ifBlank { "Parent" } else prefs.loggedInName.ifBlank { "FamiSpace Explorer" }
    val rawEmail = prefs.loggedInEmail
    val email = when {
        rawEmail.isBlank() -> "Not signed in"
        rawEmail.endsWith("@profiles.famispace.local", ignoreCase = true) -> "Passwordless Child Profile"
        else -> rawEmail
    }
    val initial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: if (isParent) "P" else "F"
    val remainingMinutes = prefs.getRemainingMinutes()

    val ageLabel = when (ageFilter) {
        "TODDLER" -> "Toddlers (1.5–3)"
        "YOUNG_KIDS" -> "Young Kids (4–6)"
        "OLDER_KIDS" -> "Older Kids (7+)"
        else -> "All Ages"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Profile", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. User Identity & Stats Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(PinkPrimary, BlueSecondary)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!isParent) {
                            ChildAvatarImage(
                                avatarUrl = prefs.loggedInAvatarUrl,
                                ageRating = ageFilter,
                                gender = prefs.loggedInGender,
                                contentDescription = displayName,
                                modifier = Modifier.fillMaxSize(),
                                fallbackText = initial,
                                fallbackTextColor = Color.White,
                                fallbackFontSize = 32.sp
                            )
                        } else {
                            Text(
                                text = initial,
                                color = Color.White,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(PinkPrimary.copy(alpha = 0.14f))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isParent) "Parent Account" else ageLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PinkPrimary
                        )
                    }

                    if (!isParent) {
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(PinkPrimary.copy(alpha = 0.12f))
                                    .clickable(onClick = onNavigateToFavorites)
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "❤️ ${favoriteIds.size}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PinkPrimary
                                )
                                Text(
                                    text = "Favorites",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${remainingMinutes}m",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (remainingMinutes < 10) Color(0xFFDC2626) else BlueSecondary
                                )
                                Text(
                                    text = "Left Today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (!isParent) {
                // 2. Favorites Section (List of Favorites under Profile)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "❤️",
                                    fontSize = 18.sp
                                )
                                Text(
                                    text = "My Favorites",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "(${favoriteVideos.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PinkPrimary
                                )
                            }
                            if (favoriteVideos.isNotEmpty()) {
                                TextButton(onClick = onNavigateToFavorites) {
                                    Text(
                                        text = "See All ›",
                                        fontWeight = FontWeight.Bold,
                                        color = PinkPrimary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (favoriteVideos.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No favorite videos yet!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tap the heart icon when watching any video to save it here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                favoriteVideos.take(6).forEach { video ->
                                    VideoCard(
                                        video = video,
                                        onClick = { onVideoClick(video.id) },
                                        isFavorite = true
                                    )
                                }

                                if (favoriteVideos.size > 6) {
                                    OutlinedButton(
                                        onClick = onNavigateToFavorites,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = "View All ${favoriteVideos.size} Favorites ›",
                                            fontWeight = FontWeight.Bold,
                                            color = PinkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Theme Selector Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "App Theme",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Choose how FamiSpace looks on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemeOptionTile(
                            label = "Light",
                            icon = Icons.Default.LightMode,
                            selected = themeMode == "LIGHT",
                            onClick = { prefs.themeMode = "LIGHT" },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeOptionTile(
                            label = "Dark",
                            icon = Icons.Default.DarkMode,
                            selected = themeMode == "DARK",
                            onClick = { prefs.themeMode = "DARK" },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeOptionTile(
                            label = "System",
                            icon = Icons.Default.BrightnessAuto,
                            selected = themeMode == "SYSTEM",
                            onClick = { prefs.themeMode = "SYSTEM" },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Actions
            if (!isParent) {
                OutlinedButton(
                    onClick = onNavigateToFavorites,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = PinkPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Favorites Library (${favoriteVideos.size})", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = { showParentalGate = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = PinkPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Parental Controls", fontWeight = FontWeight.SemiBold)
                }
            } else {
                OutlinedButton(
                    onClick = onNavigateToParental,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = PinkPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Parental Settings", fontWeight = FontWeight.SemiBold)
                }
            }

            if (repository.isLoggedIn()) {
                Button(
                    onClick = {
                        repository.logout()
                        onLoggedOut()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            val context = LocalContext.current
            val versionLabel = remember(context) {
                try {
                    val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                    val vCode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                        pInfo.longVersionCode
                    } else {
                        @Suppress("DEPRECATION")
                        pInfo.versionCode.toLong()
                    }
                    "FamiSpace v${pInfo.versionName} (Build $vCode)"
                } catch (_: Exception) {
                    "FamiSpace"
                }
            }
            Text(
                text = versionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp)
            )
        }
    }

    if (showParentalGate) {
        ParentalGateDialog(
            onDismiss = { showParentalGate = false },
            onSuccess = {
                showParentalGate = false
                onNavigateToParental()
            },
            verifyPin = { pin -> prefs.verifyPin(pin) }
        )
    }
}

@Composable
private fun ThemeOptionTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) PinkPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val bgColor = if (selected) PinkPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(width = if (selected) 2.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) PinkPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) PinkPrimary else MaterialTheme.colorScheme.onSurface
            )
            if (selected) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = PinkPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
