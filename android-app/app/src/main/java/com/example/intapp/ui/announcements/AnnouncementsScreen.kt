package com.example.intapp.ui.announcements

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.intapp.R
import com.example.intapp.data.local.AnnouncementEntity
import com.example.intapp.data.remote.AnnouncementPdf
import com.example.intapp.data.repository.Language
import com.example.intapp.data.repository.ThemeMode
import com.example.intapp.ui.components.AppHeaderActions
import com.example.intapp.ui.components.AppTopBarTitle
import com.example.intapp.ui.theme.INTAppTheme
import com.example.intapp.ui.localizedServerMessage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun currentDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private fun normalizeTarget(value: String?): String = when (value?.trim()?.lowercase()) {
    "student", "students" -> "Students"
    "staff" -> "Staff"
    "parent", "parents" -> "Parents"
    else -> "All"
}

private fun targetLabel(value: String, language: Language): String = when (normalizeTarget(value)) {
    "Students" -> if (language == Language.FR) "Étudiants" else "Students"
    "Staff" -> if (language == Language.FR) "Personnel" else "Staff"
    "Parents" -> "Parents"
    else -> if (language == Language.FR) "Tous" else "All"
}

private fun priorityLabel(value: String, language: Language): String = when (value.lowercase()) {
    "low" -> if (language == Language.FR) "Faible" else "Low"
    "medium" -> if (language == Language.FR) "Moyenne" else "Medium"
    "high" -> if (language == Language.FR) "Élevée" else "High"
    else -> if (language == Language.FR) "Normale" else "Normal"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnnouncementsScreen(
    onBack: () -> Unit,
    userRole: String?,
    userName: String?,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit,
    viewModel: AnnouncementsViewModel
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedRoleFilter by viewModel.selectedRoleFilter.collectAsState()
    val announcements by viewModel.announcements.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isOffline by viewModel.isOffline.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingAnnouncement by remember { mutableStateOf<AnnouncementEntity?>(null) }
    var deletingAnnouncement by remember { mutableStateOf<AnnouncementEntity?>(null) }
    var selectedPdf by remember { mutableStateOf<AnnouncementPdf?>(null) }
    var attachmentError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) runCatching {
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null } ?: "attachment.pdf"
            require(name.endsWith(".pdf", true)) { "Choose a PDF file." }
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Cannot read this file.")
            require(bytes.isNotEmpty() && bytes.size <= 4 * 1024 * 1024) { "PDF files must be no larger than 4 MB." }
            require(bytes.size >= 5 && bytes.copyOfRange(0, 5).decodeToString() == "%PDF-") { "The selected file is not a valid PDF." }
            AnnouncementPdf(name.replace(Regex("[^A-Za-z0-9._() -]"), "_"), bytes)
        }.onSuccess { selectedPdf = it; attachmentError = null }.onFailure { attachmentError = it.message ?: "Unable to read this PDF." }
    }

    val canPost = userRole?.lowercase() == "admin" || userRole?.lowercase() == "staff"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { AppTopBarTitle(stringResource(R.string.title_announcements)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.refresh_announcements))
                    }
                    AppHeaderActions(currentTheme, currentLanguage, onThemeSelected, onLanguageSelected)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            if (canPost) {
                FloatingActionButton(
                    onClick = { editingAnnouncement = null; showCreateDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.post_announcement))
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text(stringResource(R.string.search_announcements)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = stringResource(R.string.clear_search))
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Role Filter Chips
            val roles = listOf("ALL", "STUDENTS", "STAFF", "PARENTS")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(roles) { role ->
                    val roleLabel = when (role) {
                        "ALL" -> stringResource(R.string.role_all)
                        "STUDENTS" -> stringResource(R.string.role_student)
                        "STAFF" -> stringResource(R.string.role_staff)
                        "PARENTS" -> stringResource(R.string.role_parents)
                        else -> role
                    }
                    FilterChip(
                        selected = selectedRoleFilter == role,
                        onClick = { viewModel.setRoleFilter(role) },
                        label = { Text(roleLabel) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            attachmentError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            if (isOffline) {
                Text(stringResource(if (announcements.isEmpty()) R.string.offline_no_cached_data else R.string.offline_cached_data), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(bottom = 8.dp))
            } else if (errorMessage != null) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Text(localizedServerMessage(errorMessage.orEmpty(), currentLanguage), modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }

            // Filter announcements by search query and role filter
            val filteredList = announcements.filter { item ->
                val normalizedTarget = item.targetRole.trim().uppercase()
                val matchesRole = selectedRoleFilter == "ALL" || normalizedTarget == selectedRoleFilter || normalizedTarget == "ALL"
                val accountCanSee = when (userRole?.lowercase()) {
                    "student" -> normalizedTarget in listOf("ALL", "STUDENT", "STUDENTS")
                    "admin", "staff", "teacher", "prof" -> normalizedTarget in listOf("ALL", "STAFF", "STUDENT", "STUDENTS", "PARENTS")
                    else -> false
                }
                val matchesSearch = searchQuery.isBlank() ||
                        item.title.contains(searchQuery, ignoreCase = true) ||
                        item.content.contains(searchQuery, ignoreCase = true) ||
                        item.author.contains(searchQuery, ignoreCase = true)
                matchesRole && accountCanSee && matchesSearch
            }

            if (isLoading && announcements.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (filteredList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Rounded.Notifications,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isOffline && announcements.isEmpty()) stringResource(R.string.offline_no_cached_data) else stringResource(R.string.no_announcements_found),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(filteredList) { item ->
                        AnnouncementCard(
                            item = item,
                            canManage = canPost,
                            language = currentLanguage,
                            onOpenPdf = { url -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } },
                            onEdit = { editingAnnouncement = item; selectedPdf = null; showCreateDialog = true },
                            onDelete = { deletingAnnouncement = item }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateAnnouncementDialog(
            initial = editingAnnouncement,
            language = currentLanguage,
            selectedPdfName = selectedPdf?.name,
            selectedPdf = selectedPdf,
            onPickPdf = { pdfPicker.launch("application/pdf") },
            onClearPdf = { selectedPdf = null },
            onDismiss = { showCreateDialog = false },
            onSubmit = { title, content, target, priority, date, attachment ->
                val done: (Boolean) -> Unit = { success ->
                    if (success) {
                        showCreateDialog = false
                        editingAnnouncement = null
                        selectedPdf = null
                    }
                }
                val edited = editingAnnouncement
                if (edited == null) viewModel.createAnnouncement(title, content, target, priority, date, attachment, done)
                else viewModel.updateAnnouncement(edited.id, title, content, target, priority, date, attachment, done)
            }
        )
    }
    deletingAnnouncement?.let { announcement ->
        AlertDialog(
            onDismissRequest = { deletingAnnouncement = null },
            title = { Text(stringResource(R.string.delete_record_title)) },
            text = { Text(stringResource(R.string.delete_record_message, announcement.title)) },
            confirmButton = { TextButton(onClick = { viewModel.deleteAnnouncement(announcement.id) { deleted -> if (deleted) deletingAnnouncement = null } }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { deletingAnnouncement = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
fun AnnouncementCard(item: AnnouncementEntity, canManage: Boolean, language: Language, onOpenPdf: (String) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menuExpanded by remember(item.id) { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                        Text(targetLabel(item.targetRole, language), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
                    }
                    if (canManage) Box {
                        IconButton(onClick = { menuExpanded = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.more_options)) }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.edit)) }, onClick = { menuExpanded = false; onEdit() })
                            DropdownMenuItem(text = { Text(stringResource(R.string.delete)) }, onClick = { menuExpanded = false; onDelete() })
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!item.attachmentUrl.isNullOrBlank()) {
                OutlinedButton(onClick = { onOpenPdf(item.attachmentUrl) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.PictureAsPdf, null); Spacer(Modifier.width(8.dp)); Text(item.attachmentName ?: "Open attached PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.author.isNotBlank()) Text(stringResource(R.string.by_author, item.author), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                if (item.priority.isNotBlank()) Text(priorityLabel(item.priority, language), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Text(
                    text = item.date,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
fun CreateAnnouncementDialog(
    initial: AnnouncementEntity?,
    language: Language,
    selectedPdfName: String?,
    selectedPdf: AnnouncementPdf?,
    onPickPdf: () -> Unit,
    onClearPdf: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, AnnouncementPdf?) -> Unit
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var content by remember(initial?.id) { mutableStateOf(initial?.content.orEmpty()) }
    var targetRole by remember(initial?.id) { mutableStateOf(normalizeTarget(initial?.targetRole)) }
    var priority by remember(initial?.id) { mutableStateOf(initial?.priority?.ifBlank { "Normal" } ?: "Normal") }
    var date by remember(initial?.id) { mutableStateOf(initial?.date?.take(10)?.ifBlank { currentDate() } ?: currentDate()) }
    var expanded by remember { mutableStateOf(false) }
    var priorityExpanded by remember { mutableStateOf(false) }

    val roles = listOf("All", "Students", "Staff", "Parents")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.post_new_announcement else R.string.edit_announcement)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.title_field)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (initial?.attachmentName != null) Text("Attached: ${initial.attachmentName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = onPickPdf, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.AttachFile, null); Spacer(Modifier.width(6.dp)); Text(selectedPdfName ?: "Attach PDF (optional)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (selectedPdfName != null) TextButton(onClick = onClearPdf) { Text("Remove") }
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(stringResource(R.string.content_field)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text(stringResource(R.string.announcement_date)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { expanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.target_role_field, targetLabel(targetRole, language)))
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        roles.forEach { role ->
                            DropdownMenuItem(
                                text = { Text(targetLabel(role, language)) },
                                onClick = {
                                    targetRole = role
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { priorityExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.priority_field, priorityLabel(priority, language)))
                    }
                    DropdownMenu(expanded = priorityExpanded, onDismissRequest = { priorityExpanded = false }) {
                        listOf("Low", "Normal", "Medium", "High").forEach { option ->
                            DropdownMenuItem(text = { Text(priorityLabel(option, language)) }, onClick = { priority = option; priorityExpanded = false })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && content.isNotBlank() && date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                        onSubmit(title, content, targetRole, priority, date, selectedPdf)
                    }
                },
                enabled = title.isNotBlank() && content.isNotBlank() && date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))
            ) {
                Text(stringResource(if (initial == null) R.string.post else R.string.save_changes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun AnnouncementsScreenPreview() {
    INTAppTheme {
        // Preview placeholder
    }
}
