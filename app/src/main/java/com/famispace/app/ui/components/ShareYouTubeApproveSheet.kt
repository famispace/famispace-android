package com.famispace.app.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.famispace.app.data.model.ParentChildDto
import com.famispace.app.data.model.YouTubeSharePreviewDto
import com.famispace.app.data.repository.FamiSpaceRepository
import com.famispace.app.ui.theme.BlueSecondary
import com.famispace.app.ui.theme.GreenSuccess
import com.famispace.app.ui.theme.PinkLight
import com.famispace.app.ui.theme.PinkPrimary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareYouTubeApproveSheet(
    initialSharedText: String,
    repository: FamiSpaceRepository,
    onDismiss: () -> Unit,
    onApproved: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { repository.getPreferences() }

    var inputText by remember(initialSharedText) { mutableStateOf(initialSharedText.trim()) }
    var isPreviewLoading by remember { mutableStateOf(false) }
    var isApproving by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<YouTubeSharePreviewDto?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var children by remember { mutableStateOf(prefs.getCachedChildren()) }
    var selectedChildIds by remember {
        mutableStateOf(prefs.getCachedChildren().map { it.id }.toSet())
    }
    var channelTrustLevel by remember { mutableStateOf("TRUSTED") }

    fun loadPreview(text: String) {
        if (text.isBlank()) {
            preview = null
            return
        }
        scope.launch {
            isPreviewLoading = true
            errorMsg = null
            val res = repository.previewSharedYouTube(text)
            isPreviewLoading = false
            res.onSuccess { preview = it }
                .onFailure { err ->
                    preview = null
                    errorMsg = err.message ?: "Could not recognize YouTube link or @handle"
                }
        }
    }

    LaunchedEffect(Unit) {
        repository.getParentChildren(useBackupParentAuth = true).onSuccess { list ->
            children = list
            if (selectedChildIds.isEmpty()) {
                selectedChildIds = list.map { it.id }.toSet()
            }
        }
        if (inputText.isNotBlank()) {
            loadPreview(inputText)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PinkPrimary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = PinkPrimary
                    )
                }
                Column {
                    Text(
                        text = "Approve from YouTube",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Send a YouTube video, Shorts link, or @channel to your child's safe feed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text("YouTube link or @handle") },
                placeholder = { Text("https://youtu.be/... or @SciShowKids") },
                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                trailingIcon = {
                    if (inputText.isNotBlank()) {
                        TextButton(onClick = { loadPreview(inputText) }) {
                            Text("Preview", fontWeight = FontWeight.Bold, color = PinkPrimary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (isPreviewLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PinkPrimary, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Fetching YouTube preview...", style = MaterialTheme.typography.bodySmall)
                }
            }

            preview?.let { item ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.thumbnailUrl.isNotBlank()) {
                            AsyncImage(
                                model = item.thumbnailUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 100.dp, height = 60.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (item.kind == "CHANNEL") "YouTube Channel" else "YouTube Video",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (item.kind == "CHANNEL") BlueSecondary else GreenSuccess
                            )
                            Text(
                                text = item.title.ifBlank { item.handle ?: "YouTube" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (item.channelTitle.isNotBlank()) {
                                Text(
                                    text = item.channelTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (item.kind == "CHANNEL") {
                    Text(
                        text = "Channel Trust Level",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = channelTrustLevel == "TRUSTED",
                            onClick = { channelTrustLevel = "TRUSTED" },
                            label = { Text("✓ Trusted (Auto-Play)", fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = channelTrustLevel == "SUPERVISED",
                            onClick = { channelTrustLevel = "SUPERVISED" },
                            label = { Text("👁 Supervised", fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (children.isNotEmpty()) {
                Text(
                    text = "Approve for Child Profiles",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    children.take(4).forEach { child ->
                        val isSel = child.id in selectedChildIds
                        FilterChip(
                            selected = isSel,
                            onClick = {
                                selectedChildIds = if (isSel && selectedChildIds.size > 1) {
                                    selectedChildIds - child.id
                                } else {
                                    selectedChildIds + child.id
                                }
                            },
                            label = { Text(child.name, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
                        )
                    }
                }
            } else {
                Text(
                    text = "No child profiles found yet. Add a child in My Kids first.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PinkLight
                )
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    color = PinkLight,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    if (inputText.isBlank()) {
                        errorMsg = "Enter a YouTube link or @handle"
                        return@Button
                    }
                    isApproving = true
                    errorMsg = null
                    scope.launch {
                        val res = repository.quickApproveSharedYouTube(
                            sharedText = inputText,
                            childIds = selectedChildIds.toList(),
                            trustLevel = channelTrustLevel
                        )
                        isApproving = false
                        res.onSuccess { result ->
                            val who = result.approvedChildNames.joinToString(", ")
                            Toast.makeText(
                                context,
                                "Approved \"${result.title}\" for $who!",
                                Toast.LENGTH_LONG
                            ).show()
                            onApproved()
                            onDismiss()
                        }.onFailure { err ->
                            errorMsg = err.message ?: "Failed to approve link"
                        }
                    }
                },
                enabled = !isApproving && inputText.isNotBlank() && children.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isApproving) "Approving..." else "Approve & Send to FamiSpace",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
