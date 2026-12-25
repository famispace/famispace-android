package com.famispace.app.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.famispace.app.ui.theme.PinkPrimary
import kotlinx.coroutines.delay

/**
 * Displays a playlist's explicit cover image if provided; otherwise renders an
 * auto-advancing crossfade carousel of video thumbnails from inside the playlist.
 */
@Composable
fun PlaylistThumbnailCarousel(
    coverUrl: String,
    videoThumbnailUrls: List<String>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fallbackIcon: ImageVector = Icons.Default.PlaylistPlay,
    intervalMs: Long = 2800L
) {
    val cleanCover = coverUrl.trim()
    val slides = remember(cleanCover, videoThumbnailUrls) {
        if (cleanCover.isNotBlank()) {
            listOf(cleanCover)
        } else {
            videoThumbnailUrls.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        }
    }

    var currentIndex by remember(slides) { mutableIntStateOf(0) }

    LaunchedEffect(slides, intervalMs) {
        if (slides.size > 1) {
            while (true) {
                delay(intervalMs)
                currentIndex = (currentIndex + 1) % slides.size
            }
        }
    }

    Box(
        modifier = modifier.background(Color(0xFF202636)),
        contentAlignment = Alignment.Center
    ) {
        when {
            slides.isEmpty() -> {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    tint = PinkPrimary,
                    modifier = Modifier.size(32.dp)
                )
            }
            slides.size == 1 -> {
                AsyncImage(
                    model = slides[0],
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Crossfade(
                    targetState = slides[currentIndex % slides.size],
                    animationSpec = tween(durationMillis = 550),
                    label = "playlistThumbCarousel"
                ) { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Subtle carousel position dots
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(4.dp)
                        .background(Color(0x730F172A), RoundedCornerShape(99.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeIdx = currentIndex % slides.size
                    slides.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx == activeIdx) Color.White else Color.White.copy(alpha = 0.45f)
                                )
                        )
                    }
                }
            }
        }
    }
}
