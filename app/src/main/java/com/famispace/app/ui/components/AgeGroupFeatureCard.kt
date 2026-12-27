package com.famispace.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.famispace.app.R

private data class AgeGroupInfo(
    val code: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val tintLight: Color,
    val illustrationRes: Int,
    val features: List<Pair<String, String>>
)

private fun ageGroupInfoFor(ageRating: String): AgeGroupInfo {
    return when (ageRating.uppercase()) {
        "TODDLER" -> AgeGroupInfo(
            code = "TODDLER",
            badge = "Tier 1 · 1.5–3 yo",
            title = "Calm, Linear TV — Zero Rabbit Holes",
            subtitle = "Built for little eyes and peaceful family routines.",
            accent = Color(0xFFD97706),
            tintLight = Color(0xFFFFF8E1),
            illustrationRes = R.drawable.age_toddler,
            features = listOf(
                "Single-Channel TV Dial" to "Gentle linear playlists with no skipping ahead or autoplay traps.",
                "Nap Cooldown Timer" to "Automatic cozy rest break when each viewing loop finishes.",
                "Search-Free & Safe" to "Only parent-approved videos — no YouTube search bar."
            )
        )
        "YOUNG_KIDS" -> AgeGroupInfo(
            code = "YOUNG_KIDS",
            badge = "Tier 2 · 4–6 yo",
            title = "Guided Discovery & Cozy Stories",
            subtitle = "Playful visual browsing with you safely in charge.",
            accent = Color(0xFF0D9488),
            tintLight = Color(0xFFECFEFF),
            illustrationRes = R.drawable.age_young_kids,
            features = listOf(
                "Visual Topic Cards" to "Kid-friendly icons for stories, songs, crafts, and learning.",
                "On-Demand + TV Mode" to "Mix parent-picked playlists with calm themed channels.",
                "Parent-Approved Search" to "Kids can request videos; nothing plays without your approval."
            )
        )
        "OLDER_KIDS" -> AgeGroupInfo(
            code = "OLDER_KIDS",
            badge = "Tier 3 · 7+ yo",
            title = "Independent Exploring, Parent-Guided",
            subtitle = "More room for curiosity, with clear family guardrails.",
            accent = Color(0xFF4361EE),
            tintLight = Color(0xFFEEF2FF),
            illustrationRes = R.drawable.age_older_kids,
            features = listOf(
                "Trusted Creators" to "Follow science, coding, art & documentary channels you approve.",
                "Supervised Search" to "Optional YouTube search with instant approval requests.",
                "Smart Limits & Insights" to "Daily screen-time limits plus watched topic summaries."
            )
        )
        else -> AgeGroupInfo(
            code = "ALL",
            badge = "All Ages",
            title = "Shared Family Favorites",
            subtitle = "Great for siblings watching together in the living room.",
            accent = Color(0xFFE11D48),
            tintLight = Color(0xFFFFF1F2),
            illustrationRes = R.drawable.age_all_ages,
            features = listOf(
                "Full Curated Library" to "Browse approved playlists spanning multiple age groups.",
                "Mixed Channels" to "Blend calm favorites, music, and fun learning picks.",
                "Flexible Controls" to "Adjust daily limits, language & faith filters anytime."
            )
        )
    }
}

@Composable
fun AgeGroupFeatureCard(
    ageRating: String,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.let {
        (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.5f
    }

    AnimatedContent(
        targetState = ageRating.uppercase(),
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "age_group_feature_card",
        modifier = modifier.fillMaxWidth()
    ) { targetTier ->
        val info = ageGroupInfoFor(targetTier)
        val bgColor = if (isDark) info.accent.copy(alpha = 0.14f) else info.tintLight
        val borderColor = info.accent.copy(alpha = if (isDark) 0.45f else 0.30f)

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = info.illustrationRes),
                        contentDescription = info.badge,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(info.accent.copy(alpha = if (isDark) 0.28f else 0.14f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = info.badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color.White else info.accent
                            )
                        }
                        Text(
                            text = info.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 18.sp
                        )
                        Text(
                            text = info.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    info.features.forEach { (featureTitle, featureDesc) ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = info.accent,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = featureTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = featureDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 15.sp,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
