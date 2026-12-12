package com.famispace.app.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.famispace.app.R
import com.famispace.app.ui.theme.BlueSecondary

fun childDefaultAvatarDrawable(ageRating: String?, gender: String?): Int? {
    val age = ageRating?.uppercase() ?: "ALL"
    return when (gender?.uppercase()) {
        "BOY" -> when (age) {
            "TODDLER" -> R.drawable.avatar_toddler_boy
            "OLDER_KIDS" -> R.drawable.avatar_older_boy
            else -> R.drawable.avatar_young_boy
        }
        "GIRL" -> when (age) {
            "TODDLER" -> R.drawable.avatar_toddler_girl
            "OLDER_KIDS" -> R.drawable.avatar_older_girl
            else -> R.drawable.avatar_young_girl
        }
        else -> null
    }
}

fun childDefaultAvatar(ageRating: String?, gender: String?): Pair<String, Color> {
    val age = ageRating?.uppercase() ?: "ALL"
    val g = gender?.uppercase() ?: ""
    return when (g) {
        "BOY" -> when (age) {
            "TODDLER" -> "👶" to Color(0xFF38BDF8)
            "YOUNG_KIDS" -> "👦" to Color(0xFF60A5FA)
            "OLDER_KIDS" -> "🧑" to Color(0xFF6366F1)
            else -> "👦" to Color(0xFF38BDF8)
        }
        "GIRL" -> when (age) {
            "TODDLER" -> "👶" to Color(0xFFF472B6)
            "YOUNG_KIDS" -> "👧" to Color(0xFFC084FC)
            "OLDER_KIDS" -> "👩" to Color(0xFFEC4899)
            else -> "👧" to Color(0xFFF472B6)
        }
        else -> when (age) {
            "TODDLER" -> "🧸" to Color(0xFFFBBF24)
            "YOUNG_KIDS" -> "🧒" to Color(0xFF2DD4BF)
            "OLDER_KIDS" -> "🌟" to Color(0xFF10B981)
            else -> "🧒" to BlueSecondary
        }
    }
}

private fun decodeBase64AvatarBitmap(avatarUrl: String): ImageBitmap? {
    if (!avatarUrl.startsWith("data:image/", ignoreCase = true)) return null
    val commaIdx = avatarUrl.indexOf(',')
    if (commaIdx <= 0) return null
    val header = avatarUrl.substring(0, commaIdx).lowercase()
    if (!header.contains("base64")) return null
    return runCatching {
        val rawBytes = Base64.decode(avatarUrl.substring(commaIdx + 1), Base64.DEFAULT)
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)?.asImageBitmap()
    }.getOrNull()
}

@Composable
fun ChildAvatarImage(
    avatarUrl: String?,
    ageRating: String?,
    gender: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fallbackText: String? = null,
    fallbackTextColor: Color = Color.White,
    fallbackFontSize: TextUnit = 22.sp
) {
    val trimmedUrl = avatarUrl?.trim().orEmpty()
    var remoteLoadFailed by remember(trimmedUrl) { mutableStateOf(false) }
    val dataUriBitmap = remember(trimmedUrl) {
        if (trimmedUrl.startsWith("data:image/", ignoreCase = true)) {
            decodeBase64AvatarBitmap(trimmedUrl)
        } else {
            null
        }
    }
    val drawableRes = childDefaultAvatarDrawable(ageRating, gender)
    val (defaultEmoji, _) = childDefaultAvatar(ageRating, gender)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when {
            dataUriBitmap != null -> {
                Image(
                    bitmap = dataUriBitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            trimmedUrl.isNotEmpty() && !trimmedUrl.startsWith("data:image/", ignoreCase = true) && !remoteLoadFailed -> {
                AsyncImage(
                    model = trimmedUrl,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    onError = { remoteLoadFailed = true },
                    modifier = Modifier.fillMaxSize()
                )
            }
            drawableRes != null -> {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Text(
                    text = fallbackText ?: defaultEmoji,
                    color = fallbackTextColor,
                    fontSize = fallbackFontSize,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
