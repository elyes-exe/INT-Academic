package com.example.intapp.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.intapp.R
import com.example.intapp.data.remote.DashboardCounts
import com.example.intapp.data.repository.Language
import com.example.intapp.data.repository.ThemeMode
import com.example.intapp.ui.auth.AuthViewModel
import com.example.intapp.ui.components.AppHeaderActions
import com.example.intapp.ui.components.AppTopBarTitle
import com.example.intapp.ui.components.UserAvatar
import com.example.intapp.ui.localizedServerMessage
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onLogout: () -> Unit,
    onNavigateToTimetable: () -> Unit,
    onNavigateToExams: () -> Unit,
    onNavigateToStudents: () -> Unit,
    onNavigateToInternships: () -> Unit,
    onNavigateToAcademics: () -> Unit,
    onNavigateToAnnouncements: () -> Unit,
    onNavigateToManagement: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSettings: () -> Unit,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit,
    authViewModel: AuthViewModel,
    dashboardViewModel: DashboardViewModel
) {
    val currentUser by authViewModel.currentUser.collectAsState()
    val role = currentUser?.role?.lowercase()
    val canManage = role == "admin" || role == "staff"
    val isAdmin = role == "admin"
    val summary by dashboardViewModel.summary.collectAsState()
    val loading by dashboardViewModel.loading.collectAsState()
    val error by dashboardViewModel.error.collectAsState()
    LaunchedEffect(role) { dashboardViewModel.refresh(role) }
    val roleLabel = when (role) {
        "admin" -> stringResource(R.string.role_admin)
        "staff" -> stringResource(R.string.role_staff)
        "teacher", "prof" -> stringResource(R.string.role_teacher)
        "student" -> stringResource(R.string.role_student)
        else -> stringResource(R.string.role_user)
    }
    val dateLabel = remember(currentLanguage) {
        DateFormat.getDateInstance(DateFormat.FULL, Locale.forLanguageTag(currentLanguage.code)).format(Date())
    }
    val todayLabel = stringResource(R.string.today_date, dateLabel)

    Scaffold(topBar = {
        TopAppBar(
            title = { AppTopBarTitle(stringResource(R.string.app_name)) },
            actions = {
                IconButton(onClick = { dashboardViewModel.refresh(role) }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.refresh))
                }
                AppHeaderActions(currentTheme, currentLanguage, onThemeSelected, onLanguageSelected)
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )
    }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    UserAvatar(currentUser, size = 62.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            stringResource(R.string.welcome_back_first_name, currentUser?.name?.substringBefore(' ') ?: ""),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(todayLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .76f))
                        AssistChip(
                            onClick = {},
                            label = { Text(roleLabel) },
                            leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = .78f),
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                leadingIconContentColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
                if (role == "student" && !currentUser?.className.isNullOrBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .12f))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(stringResource(R.string.your_class), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .76f))
                            Text(currentUser?.className.orEmpty(), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (isAdmin || role == "student") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.dashboard_overview), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    when {
                        loading && summary == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        error != null -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
                            Text(localizedServerMessage(error.orEmpty(), currentLanguage), Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        summary?.counts != null -> if (isAdmin) {
                            SummaryCards(summary!!.counts!!)
                        } else {
                            SummaryCard(
                                stringResource(R.string.tab_students),
                                summary!!.counts!!.students,
                                Modifier.fillMaxWidth()
                            )
                        }
                        summary != null -> Text(stringResource(R.string.offline_no_cached_data), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (role == "student") {
                Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.announcements_card_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            TextButton(onClick = onNavigateToAnnouncements) { Text(stringResource(R.string.view_all)) }
                        }
                        val latest = summary?.latestAnnouncements.orEmpty()
                        if (latest.isEmpty()) {
                            Text(stringResource(R.string.no_announcements), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else latest.take(3).forEach { item ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(item.title.orEmpty(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(item.content.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                Text(item.date.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (item != latest.take(3).last()) HorizontalDivider()
                        }
                    }
                }
            }

            Text(stringResource(R.string.quick_access), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            val studentsLabel = stringResource(R.string.students_title)
            val stagesLabel = stringResource(R.string.stages_title)
            val features = buildList {
                add(DashboardFeature(stringResource(R.string.timetable_card_title), Icons.Rounded.DateRange, onNavigateToTimetable))
                add(DashboardFeature(stringResource(R.string.materials_title), Icons.Rounded.MenuBook, onNavigateToExams))
                add(DashboardFeature(studentsLabel, Icons.Rounded.People, onNavigateToStudents))
                add(DashboardFeature(stagesLabel, Icons.Rounded.WorkOutline, onNavigateToInternships))
                add(DashboardFeature(stringResource(R.string.academic_catalogue), Icons.Rounded.School, onNavigateToAcademics))
                add(DashboardFeature(stringResource(R.string.announcements_card_title), Icons.Rounded.Notifications, onNavigateToAnnouncements))
                if (canManage) add(DashboardFeature(stringResource(R.string.management_title), Icons.Rounded.ManageAccounts, onNavigateToManagement))
                add(DashboardFeature(stringResource(R.string.profile_title), Icons.Rounded.AccountCircle, onNavigateToProfile))
                add(DashboardFeature(stringResource(R.string.settings_title), Icons.Rounded.Settings, onNavigateToSettings))
            }
            features.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { feature -> DashboardFeatureCard(feature, Modifier.weight(1f)) }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

private data class DashboardFeature(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val onClick: () -> Unit
)

@Composable
private fun DashboardFeatureCard(feature: DashboardFeature, modifier: Modifier = Modifier) {
    ElevatedCard(
        onClick = feature.onClick,
        modifier = modifier.heightIn(min = 112.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(feature.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(25.dp))
            Text(feature.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SummaryCards(counts: DashboardCounts) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            SummaryCard(stringResource(R.string.tab_students), counts.students, Modifier.weight(1f))
            SummaryCard(stringResource(R.string.tab_teachers), counts.staff, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            SummaryCard(stringResource(R.string.tab_classrooms), counts.classrooms, Modifier.weight(1f))
            SummaryCard(stringResource(R.string.exams_title), counts.exams, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            SummaryCard(stringResource(R.string.tab_accounts), counts.accounts, Modifier.weight(1f))
            SummaryCard(stringResource(R.string.pending_accounts_count), counts.pendingAccounts, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SummaryCard(title: String, value: Int, modifier: Modifier = Modifier) {
    Card(modifier, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value.toString(), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
