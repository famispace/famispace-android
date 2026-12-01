package com.famispace.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.famispace.app.ui.navigation.Screen
import com.famispace.app.ui.theme.PinkPrimary

object ParentNavSection {
    const val APPROVALS = "parent_dashboard/approvals"
    const val KIDS = "parent_dashboard/kids"
    const val CONTROLS = "parent_dashboard/controls"
}

@Composable
fun FamiSpaceBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    isSimpleMode: Boolean = false,
    isParentMode: Boolean = false,
    parentBadgeCount: Int = 0,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        val items: List<Triple<String, String, ImageVector>> = if (isParentMode) {
            listOf(
                Triple(ParentNavSection.APPROVALS, "Approvals", Icons.Default.Inbox),
                Triple(ParentNavSection.KIDS, "My Kids", Icons.Default.FamilyRestroom),
                Triple(ParentNavSection.CONTROLS, "Controls", Icons.Default.Tune)
            )
        } else if (isSimpleMode) {
            listOf(
                Triple(Screen.Home.route, "TV", Icons.Default.Tv),
                Triple(Screen.Favorites.route, "Favorites", Icons.Default.Favorite)
            )
        } else {
            listOf(
                Triple(Screen.Home.route, "Home", Icons.Default.Home),
                Triple(Screen.Channels.route, "Channels", Icons.Default.Tv),
                Triple(Screen.Library.route, "Saved", Icons.Default.Favorite),
                Triple(Screen.Search.route, "Search", Icons.Default.Search)
            )
        }

        items.forEach { (route, label, icon) ->
            val isSelected = when {
                isParentMode -> currentRoute == route
                route == Screen.Library.route ->
                    currentRoute == Screen.Library.route ||
                        currentRoute == "playlists" ||
                        currentRoute == Screen.Favorites.route
                route == Screen.Channels.route ->
                    currentRoute == Screen.Channels.route || currentRoute?.startsWith("channel/") == true
                else -> currentRoute == route
            }
            NavigationBarItem(
                selected = isSelected,
                onClick = { onNavigate(route) },
                icon = {
                    if (isParentMode && route == ParentNavSection.APPROVALS && parentBadgeCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge {
                                    Text(if (parentBadgeCount > 9) "9+" else parentBadgeCount.toString())
                                }
                            }
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (isSelected) PinkPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (isSelected) PinkPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                label = {
                    Text(
                        text = label,
                        color = if (isSelected) PinkPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = PinkPrimary.copy(alpha = 0.15f)
                )
            )
        }
    }
}
