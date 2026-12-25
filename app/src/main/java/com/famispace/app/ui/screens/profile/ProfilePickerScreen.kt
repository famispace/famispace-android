package com.famispace.app.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.famispace.app.data.model.ParentChildDto
import com.famispace.app.data.repository.FamiSpaceRepository
import com.famispace.app.ui.components.ChildAvatarImage
import com.famispace.app.ui.components.ParentalGateDialog
import com.famispace.app.ui.theme.BlueSecondary
import com.famispace.app.ui.theme.CyanAccent
import com.famispace.app.ui.theme.MintSuccess
import com.famispace.app.ui.components.famiSpaceBackground
import com.famispace.app.ui.theme.PinkPrimary
import com.famispace.app.ui.theme.YellowWarning
import kotlinx.coroutines.launch

@Composable
fun ProfilePickerScreen(
    repository: FamiSpaceRepository,
    onChildSelected: () -> Unit,
    onOpenParentDashboard: () -> Unit,
    onAddFirstChild: () -> Unit
) {
    val prefs = remember { repository.getPreferences() }
    val scope = rememberCoroutineScope()
    var children by remember { mutableStateOf(prefs.getCachedChildren()) }
    var isLoading by remember { mutableStateOf(children.isEmpty()) }
    var isSwitching by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showParentPinGate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (repository.isParentMode()) {
            repository.getParentChildren()
                .onSuccess { children = it }
                .onFailure { if (children.isEmpty()) errorMessage = it.message }
        }
        isLoading = false
    }

    val palette = listOf(
        listOf(PinkPrimary, Color(0xFFFF758C)),
        listOf(BlueSecondary, CyanAccent),
        listOf(MintSuccess, Color(0xFF00B4D8)),
        listOf(YellowWarning, Color(0xFFFB8500))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .famiSpaceBackground()
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Who's Watching?",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap a profile to start watching",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PinkPrimary)
                }
            } else if (children.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, PinkPrimary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isSwitching) { onAddFirstChild() }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(PinkPrimary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = PinkPrimary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Add Your First Child Profile",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Ready in under 60 seconds — pick Toddler (1.5–3) or Young Kids (4–6) with a calm starter pack.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(children, key = { _, child -> child.id }) { idx, child ->
                        ChildProfileTile(
                            child = child,
                            gradientColors = palette[idx % palette.size],
                            enabled = !isSwitching,
                            onClick = {
                                isSwitching = true
                                errorMessage = null
                                scope.launch {
                                    val res = repository.switchToChildProfile(child.id)
                                    isSwitching = false
                                    res.onSuccess { onChildSelected() }
                                        .onFailure { err -> errorMessage = err.message ?: "Unable to open profile" }
                                }
                            }
                        )
                    }

                    item(span = { GridItemSpan(2) }) {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BlueSecondary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !isSwitching) {
                        if (repository.isParentMode()) {
                            onOpenParentDashboard()
                        } else {
                            showParentPinGate = true
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(BlueSecondary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = BlueSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Parent Studio",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (repository.isParentMode()) "Manage kids, approvals & controls" else "Enter 4-digit PIN to open controls",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (repository.isParentMode()) "Open ›" else "🔒 PIN",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = BlueSecondary
                    )
                }
            }
        }

        if (isSwitching) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PinkPrimary)
            }
        }
    }

    if (showParentPinGate) {
        ParentalGateDialog(
            onDismiss = { showParentPinGate = false },
            verifyPin = { pin -> prefs.verifyPin(pin) },
            onSuccess = {
                showParentPinGate = false
                if (repository.restoreParentSession()) {
                    onOpenParentDashboard()
                } else {
                    errorMessage = "Parent session unavailable. Please sign in as parent."
                }
            }
        )
    }
}

@Composable
private fun ChildProfileTile(
    child: ParentChildDto,
    gradientColors: List<Color>,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val tierEmoji = when (child.ageRating.uppercase()) {
        "TODDLER" -> "🧸"
        "YOUNG_KIDS" -> "🎒"
        "OLDER_KIDS" -> "🚀"
        else -> "🌟"
    }
    val tierLabel = when (child.ageRating.uppercase()) {
        "TODDLER" -> "Toddlers (1.5–3)"
        "YOUNG_KIDS" -> "Young Kids (4–6)"
        "OLDER_KIDS" -> "Older Kids (7+)"
        else -> "All Ages"
    }
    val initial = child.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "K"

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, gradientColors.first().copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(colors = gradientColors)),
                    contentAlignment = Alignment.Center
                ) {
                    ChildAvatarImage(
                        avatarUrl = child.avatarUrl,
                        ageRating = child.ageRating,
                        gender = child.gender,
                        contentDescription = child.name,
                        modifier = Modifier.fillMaxSize(),
                        fallbackText = initial,
                        fallbackTextColor = Color.White,
                        fallbackFontSize = 30.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = tierEmoji, fontSize = 14.sp)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = child.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(gradientColors.first().copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = tierLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = gradientColors.first(),
                    maxLines = 1
                )
            }
        }
    }
}
