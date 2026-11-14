package com.example.intapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.intapp.BuildConfig
import com.example.intapp.R
import com.example.intapp.data.local.UserEntity
import com.example.intapp.data.repository.Language
import com.example.intapp.data.repository.ThemeMode
import com.example.intapp.navigation.NavKey

data class AppChromeState(
    val user: UserEntity,
    val onNavigate: (NavKey) -> Unit,
    val onLogout: () -> Unit
)

val LocalAppChromeState = compositionLocalOf<AppChromeState?> { null }

@Composable
fun AppTopBarTitle(title: String) {
    val user = LocalAppChromeState.current?.user
    val roleLabel = when (user?.role?.lowercase()) {
        "admin" -> stringResource(R.string.role_admin)
        "staff" -> stringResource(R.string.role_staff)
        "teacher" -> stringResource(R.string.role_teacher)
        "prof" -> stringResource(R.string.role_professor)
        "student" -> stringResource(R.string.role_student)
        else -> ""
    }
    val contextLabel = user?.className?.takeIf(String::isNotBlank) ?: roleLabel
    Column(Modifier.fillMaxWidth()) {
        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (contextLabel.isNotBlank()) {
            Text(contextLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AppHeaderActions(
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit
) {
    val chrome = LocalAppChromeState.current
    var showProfileMenu by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        ThemeAndLanguageControls(currentTheme, currentLanguage, onThemeSelected, onLanguageSelected)
        if (chrome != null) {
            IconButton(onClick = { chrome.onNavigate(NavKey.Announcements) }) {
                Icon(Icons.Rounded.Notifications, contentDescription = stringResource(R.string.announcements_card_title))
            }
            IconButton(onClick = { showProfileMenu = true }, modifier = Modifier.size(48.dp)) {
                UserAvatar(chrome.user, size = 36.dp)
            }
        }
    }
    if (showProfileMenu && chrome != null) {
        ModalBottomSheet(onDismissRequest = { showProfileMenu = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    UserAvatar(chrome.user, size = 56.dp)
                    Column(Modifier.weight(1f)) {
                        Text(chrome.user.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(chrome.user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                SheetAction(Icons.Rounded.AccountCircle, stringResource(R.string.profile_title)) {
                    showProfileMenu = false
                    chrome.onNavigate(NavKey.Profile)
                }
                SheetAction(Icons.Rounded.Settings, stringResource(R.string.settings_title)) {
                    showProfileMenu = false
                    chrome.onNavigate(NavKey.Settings)
                }
                HorizontalDivider()
                SheetAction(Icons.AutoMirrored.Rounded.Logout, stringResource(R.string.logout), isDestructive = true) {
                    showProfileMenu = false
                    chrome.onLogout()
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AppBottomNavigation(currentRoute: NavKey, onNavigate: (NavKey) -> Unit) {
    val chrome = LocalAppChromeState.current ?: return
    var showMore by remember { mutableStateOf(false) }
    val directRoutes = setOf(NavKey.Dashboard, NavKey.Timetable, NavKey.Announcements)
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        NavigationBarItem(
            selected = currentRoute == NavKey.Dashboard,
            onClick = { onNavigate(NavKey.Dashboard) },
            icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_home)) }
        )
        NavigationBarItem(
            selected = currentRoute == NavKey.Timetable,
            onClick = { onNavigate(NavKey.Timetable) },
            icon = { Icon(Icons.Rounded.DateRange, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_timetable)) }
        )
        NavigationBarItem(
            selected = currentRoute == NavKey.Announcements,
            onClick = { onNavigate(NavKey.Announcements) },
            icon = { Icon(Icons.Rounded.Notifications, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_announcements)) }
        )
        NavigationBarItem(
            selected = currentRoute !in directRoutes,
            onClick = { showMore = true },
            icon = { Icon(Icons.Rounded.MoreHoriz, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_more)) }
        )
    }
    if (showMore) {
        ModalBottomSheet(onDismissRequest = { showMore = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.nav_more), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 8.dp))
                SheetAction(Icons.Rounded.MenuBook, stringResource(R.string.materials_title)) { showMore = false; onNavigate(NavKey.Materials) }
                SheetAction(Icons.Rounded.People, stringResource(R.string.students_title)) { showMore = false; onNavigate(NavKey.Students) }
                SheetAction(Icons.Rounded.WorkOutline, stringResource(R.string.stages_title)) { showMore = false; onNavigate(NavKey.Internships) }
                SheetAction(Icons.Rounded.School, stringResource(R.string.academic_catalogue)) { showMore = false; onNavigate(NavKey.Academics) }
                if (chrome.user.role.lowercase() in listOf("admin", "staff")) {
                    SheetAction(Icons.Rounded.ManageAccounts, stringResource(R.string.management_title)) { showMore = false; onNavigate(NavKey.Management) }
                }
                SheetAction(Icons.Rounded.AccountCircle, stringResource(R.string.profile_title)) { showMore = false; onNavigate(NavKey.Profile) }
                SheetAction(Icons.Rounded.Settings, stringResource(R.string.settings_title)) { showMore = false; onNavigate(NavKey.Settings) }
            }
        }
    }
}

@Composable
fun UserAvatar(user: UserEntity?, size: Dp, imageOverride: Any? = null, modifier: Modifier = Modifier) {
    val initials = user?.name.orEmpty().trim().split(Regex("\\s+")).filter(String::isNotBlank).take(2).joinToString("") { it.take(1) }.uppercase().ifBlank { "INT" }
    val picture = imageOverride ?: profilePictureUrl(user?.profilePicture)
    Box(
        modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(initials, color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelLarge)
        if (picture != null) {
            AsyncImage(
                model = picture,
                contentDescription = stringResource(R.string.profile_picture),
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
    }
}

fun profilePictureUrl(path: String?): String? {
    if (path.isNullOrBlank()) return null
    if (path.startsWith("https://") || path.startsWith("http://")) return path
    return BuildConfig.API_BASE_URL.trimEnd('/') + "/" + path.trimStart('/')
}

@Composable
private fun SheetAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(icon, contentDescription = null, tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            Text(label, color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        }
    }
}
