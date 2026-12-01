package com.famispace.app.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.famispace.app.data.repository.FamiSpaceRepository
import com.famispace.app.ui.theme.BlueSecondary
import com.famispace.app.ui.theme.PinkPrimary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickParentSheet(
    repository: FamiSpaceRepository,
    onDismiss: () -> Unit,
    onSwitchProfile: () -> Unit,
    onEnterParentDashboard: () -> Unit,
    onOpenDeviceSettings: () -> Unit,
    onLoggedOut: () -> Unit
) {
    val prefs = remember { repository.getPreferences() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeMode by prefs.themeModeFlow.collectAsState()
    val ageFilter by prefs.ageFilterFlow.collectAsState()
    val isToddler = ageFilter == "TODDLER"
    var remainingMinutes by remember { mutableIntStateOf(prefs.getRemainingMinutes()) }

    val ageLabel = when (ageFilter.uppercase()) {
        "TODDLER" -> "Toddlers (1.5–3)"
        "YOUNG_KIDS" -> "Young Kids (4–6)"
        "OLDER_KIDS" -> "Older Kids (7+)"
        else -> "All Ages"
    }
    val childName = prefs.loggedInName.ifBlank { "Kid Profile" }
    val canSwitchHousehold = prefs.hasParentBackupSession() || repository.isParentMode()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Quick Parent Controls",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "$childName • $ageLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AssistChip(
                    onClick = {},
                    label = {
                        Text(
                            text = if (remainingMinutes < 0) "No Limit" else "${remainingMinutes}m left",
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        prefs.addUsedWatchTime(-15 * 60)
                        remainingMinutes = prefs.getRemainingMinutes()
                        Toast.makeText(context, "Added +15 minutes for today!", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.MoreTime, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+15m Bonus", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                OutlinedButton(
                    onClick = {
                        prefs.addUsedWatchTime(-prefs.getUsedSecondsToday())
                        remainingMinutes = prefs.getRemainingMinutes()
                        Toast.makeText(context, "Today's watch timer reset", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Timer", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            if (prefs.isCurrentlyQuietHours()) {
                OutlinedButton(
                    onClick = {
                        prefs.snoozeQuietHoursTwoHours()
                        Toast.makeText(context, "Quiet Hours snoozed for 2 hours ☀️", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("🌙 Snooze Quiet Hours (2h)", color = BlueSecondary, fontWeight = FontWeight.Bold)
                }
            }

            if (prefs.episodeLimitPerSession > 0) {
                OutlinedButton(
                    onClick = {
                        prefs.resetSessionEpisodes()
                        Toast.makeText(context, "Session episode counter reset", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🎬 Reset Episode Limit (${prefs.sessionEpisodesWatched}/${prefs.episodeLimitPerSession})",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (isToddler) {
                OutlinedButton(
                    onClick = {
                        prefs.wakeToddlerTv()
                        scope.launch { repository.wakeToddlerTvWithPin(prefs.parentPin) }
                        Toast.makeText(context, "Toddler TV is awake! ☀️", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("☀️ Wake Up Toddler TV", color = PinkPrimary, fontWeight = FontWeight.Bold)
                }
            }

            Text(
                text = "App Theme",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("LIGHT" to "Light", "DARK" to "Dark", "SYSTEM" to "System").forEach { (code, label) ->
                    FilterChip(
                        selected = themeMode == code,
                        onClick = { prefs.themeMode = code },
                        label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider()

            if (canSwitchHousehold) {
                Button(
                    onClick = {
                        onDismiss()
                        onSwitchProfile()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.People, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Switch Child Profile (\"Who's Watching?\")", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        if (repository.isParentMode() || repository.restoreParentSession()) {
                            onEnterParentDashboard()
                        } else {
                            onOpenDeviceSettings()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = BlueSecondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enter Parent Studio", color = BlueSecondary, fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenDeviceSettings()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = BlueSecondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Device Parental Controls", color = BlueSecondary, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        repository.logout()
                        onLoggedOut()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = Color(0xFFDC2626))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out Device", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
