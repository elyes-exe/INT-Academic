package com.example.intapp.ui.management

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.intapp.R
import com.example.intapp.data.remote.*
import com.example.intapp.data.repository.Language
import com.example.intapp.data.repository.ThemeMode
import com.example.intapp.ui.components.AppHeaderActions
import com.example.intapp.ui.components.AppTopBarTitle
import com.example.intapp.ui.localizedServerMessage

private data class RecordEdit(
    val resource: String,
    val id: String?,
    val title: String,
    val fields: List<Pair<String, String>>,
    val initialValues: Map<String, String> = emptyMap()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagementDashboardScreen(
    onBack: () -> Unit,
    userRole: String?,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit,
    viewModel: ManagementViewModel
) {
    val isAdmin = userRole?.lowercase() == "admin"
    val canManage = isAdmin || userRole?.lowercase() == "staff"
    val tabs = buildList {
        add(ManagementTab.Students); add(ManagementTab.Staff); add(ManagementTab.Teachers)
        add(ManagementTab.Classrooms); add(ManagementTab.Exams)
        if (isAdmin) add(ManagementTab.Accounts)
    }
    val selectedTab by viewModel.selectedTab.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadData() }
    val students by viewModel.students.collectAsState()
    val staff by viewModel.staff.collectAsState()
    val teachers by viewModel.teachers.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val classrooms by viewModel.classrooms.collectAsState()
    val exams by viewModel.exams.collectAsState()
    val classes by viewModel.classOptions.collectAsState()
    val search by viewModel.searchQuery.collectAsState()
    val loading by viewModel.isLoading.collectAsState()
    val error by viewModel.errorMessage.collectAsState()
    var edit by remember { mutableStateOf<RecordEdit?>(null) }
    var deleteTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    val tabIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val editStudentTitle = stringResource(R.string.edit_student)
    val editStaffTitle = stringResource(R.string.edit_staff)
    val editClassroomTitle = stringResource(R.string.edit_classroom)
    val editExamTitle = stringResource(R.string.edit_exam)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { AppTopBarTitle(stringResource(R.string.management_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back)) } },
                actions = {
                    IconButton(onClick = viewModel::loadData) { Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.refresh)) }
                    AppHeaderActions(currentTheme, currentLanguage, onThemeSelected, onLanguageSelected)
                }
            )
        },
        floatingActionButton = {
            if (canManage && selectedTab != ManagementTab.Accounts && selectedTab != ManagementTab.Teachers) {
                FloatingActionButton(onClick = { edit = newRecordSpec(selectedTab) }) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.add_record))
                }
            }
        }
    ) { padding ->
        if (!canManage) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text(stringResource(R.string.management_forbidden), color = MaterialTheme.colorScheme.error) }
        } else Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryScrollableTabRow(selectedTabIndex = tabIndex, edgePadding = 16.dp) {
                tabs.forEach { tab ->
                    Tab(selected = selectedTab == tab, onClick = { viewModel.selectTab(tab) }, text = {
                        Text(stringResource(when (tab) {
                            ManagementTab.Students -> R.string.tab_students
                            ManagementTab.Staff -> R.string.tab_staff
                            ManagementTab.Teachers -> R.string.tab_teachers
                            ManagementTab.Classrooms -> R.string.tab_classrooms
                            ManagementTab.Exams -> R.string.tab_exams
                            ManagementTab.Accounts -> R.string.tab_accounts
                        }))
                    }, icon = {
                        Icon(when (tab) {
                            ManagementTab.Students -> Icons.Rounded.School
                            ManagementTab.Staff, ManagementTab.Teachers -> Icons.Rounded.Person
                            ManagementTab.Classrooms -> Icons.Rounded.MeetingRoom
                            ManagementTab.Exams -> Icons.Rounded.Assignment
                            ManagementTab.Accounts -> Icons.Rounded.VerifiedUser
                        }, contentDescription = null)
                    })
                }
            }
            OutlinedTextField(
                value = search,
                onValueChange = viewModel::setSearchQuery,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.search_management_placeholder)) },
                singleLine = true
            )
            if (error != null) Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text(localizedServerMessage(error.orEmpty(), currentLanguage), modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())

            val empty = when (selectedTab) {
                ManagementTab.Students -> students.isEmpty()
                ManagementTab.Staff -> staff.isEmpty()
                ManagementTab.Teachers -> teachers.isEmpty()
                ManagementTab.Classrooms -> classrooms.isEmpty()
                ManagementTab.Exams -> exams.isEmpty()
                ManagementTab.Accounts -> accounts.isEmpty()
            }
            val emptyLabel = when (selectedTab) {
                ManagementTab.Students -> R.string.no_students_found
                ManagementTab.Staff -> R.string.no_staff_found
                ManagementTab.Teachers -> R.string.no_teachers_found
                ManagementTab.Classrooms -> R.string.no_classrooms_found
                ManagementTab.Exams -> R.string.no_exams_found
                ManagementTab.Accounts -> R.string.no_accounts_found
            }
            if (empty && !loading && error == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(stringResource(emptyLabel), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else LazyColumn(contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (selectedTab) {
                    ManagementTab.Students -> items(students.filter { it.name.contains(search, true) || it.email.contains(search, true) }) { item ->
                        InfoCard(item.name, item.email, listOfNotNull(item.className, item.enrollment),
                            onEdit = { edit = RecordEdit("students", item.id, editStudentTitle, studentFields(), mapOf("name" to item.name, "email" to item.email, "class" to item.className.orEmpty(), "enrollment" to item.enrollment.orEmpty())) },
                            onDelete = { deleteTarget = Triple("students", item.id, item.name) })
                    }
                    ManagementTab.Staff -> items(staff.filter { it.name.contains(search, true) || it.email.contains(search, true) || it.department.orEmpty().contains(search, true) }) { item ->
                        InfoCard(item.name, item.email, listOfNotNull(item.position, item.department, item.joinDate),
                            onEdit = { edit = RecordEdit("staff", item.id, editStaffTitle, staffFields(), mapOf("name" to item.name, "email" to item.email, "position" to item.position.orEmpty(), "department" to item.department.orEmpty(), "joinDate" to item.joinDate.orEmpty())) },
                            onDelete = { deleteTarget = Triple("staff", item.id, item.name) })
                    }
                    ManagementTab.Teachers -> items(teachers.filter { it.fullName.contains(search, true) || it.className.contains(search, true) }) { item ->
                        InfoCard(item.fullName, stringResource(R.string.assigned_class_label, item.className), emptyList())
                    }
                    ManagementTab.Classrooms -> items(classrooms.filter { it.name.contains(search, true) || it.floor.orEmpty().contains(search, true) }) { item ->
                        InfoCard(item.name, item.floor.orEmpty(), listOfNotNull(item.capacity?.let { stringResource(R.string.capacity_label, it) }, item.classSize?.let { stringResource(R.string.class_size_label, it) }),
                            onEdit = { edit = RecordEdit("classrooms", item.id, editClassroomTitle, classroomFields(), mapOf("name" to item.name, "floor" to item.floor.orEmpty(), "capacity" to item.capacity?.toString().orEmpty(), "classSize" to item.classSize?.toString().orEmpty())) },
                            onDelete = { deleteTarget = Triple("classrooms", item.id, item.name) })
                    }
                    ManagementTab.Exams -> items(exams.filter { it.name.contains(search, true) || it.className.orEmpty().contains(search, true) }) { item ->
                        InfoCard(item.name, item.status.orEmpty(), listOfNotNull(item.className, item.startDate, item.endDate, item.classes?.let { stringResource(R.string.exam_classes_label, it) }),
                            onEdit = { edit = RecordEdit("exams", item.id, editExamTitle, examFields(), mapOf("name" to item.name, "status" to item.status.orEmpty(), "startDate" to item.startDate.orEmpty(), "endDate" to item.endDate.orEmpty(), "classes" to item.classes?.toString().orEmpty(), "className" to item.className.orEmpty())) },
                            onDelete = { deleteTarget = Triple("exams", item.id, item.name) })
                    }
                    ManagementTab.Accounts -> items(accounts.filter { it.fullName.contains(search, true) || it.email.contains(search, true) }) { account ->
                        AdminAccountCard(account, classes, currentLanguage, viewModel)
                    }
                }
            }
        }
    }

    edit?.let { spec ->
        RecordDialog(spec, currentLanguage, onDismiss = { edit = null }) { values ->
            viewModel.saveResource(spec.resource, spec.id, values) { succeeded -> if (succeeded) edit = null }
        }
    }
    deleteTarget?.let { (resource, id, title) ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.delete_record_title)) },
            text = { Text(stringResource(R.string.delete_record_message, title)) },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteResource(resource, id) { deleted -> if (deleted) deleteTarget = null } }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
private fun InfoCard(title: String, subtitle: String, details: List<String>, onEdit: (() -> Unit)? = null, onDelete: (() -> Unit)? = null) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            details.filter(String::isNotBlank).forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (onEdit != null || onDelete != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onEdit != null) TextButton(onClick = onEdit) { Text(stringResource(R.string.edit)) }
                if (onDelete != null) TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.delete)) }
            }
        }
    }
}

@Composable
private fun AdminAccountCard(account: AccountDto, classes: List<AcademicClassDto>, language: Language, viewModel: ManagementViewModel) {
    var classMenu by remember(account.id) { mutableStateOf(false) }
    var roleMenu by remember(account.id) { mutableStateOf(false) }
    val needsClass = account.role in listOf("student", "teacher")
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(account.fullName, style = MaterialTheme.typography.titleMedium)
            Text(account.email, style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.account_role_status, displayRole(account.role, language), displayStatus(account.status, language)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            Box {
                OutlinedButton(onClick = { classMenu = true }, enabled = classes.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                    Text(account.className?.takeIf(String::isNotBlank) ?: stringResource(R.string.assign_class))
                }
                DropdownMenu(expanded = classMenu, onDismissRequest = { classMenu = false }) {
                    classes.forEach { option -> DropdownMenuItem(text = { Text(option.name) }, onClick = { classMenu = false; viewModel.assignClass(account, option.name) }) }
                }
            }
            Box {
                OutlinedButton(onClick = { roleMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.change_role, displayRole(account.role, language)))
                }
                DropdownMenu(expanded = roleMenu, onDismissRequest = { roleMenu = false }) {
                    listOf("admin", "staff", "teacher", "prof", "student").forEach { role ->
                        DropdownMenuItem(text = { Text(displayRole(role, language)) }, onClick = { roleMenu = false; viewModel.changeRole(account, role) })
                    }
                }
            }
            if (account.status == "pending" || account.status == "rejected") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.verifyAccount(account) }, enabled = !needsClass || !account.className.isNullOrBlank(), modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.verify_account))
                    }
                    if (account.status == "pending") OutlinedButton(onClick = { viewModel.rejectAccount(account) }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.reject_account))
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordDialog(spec: RecordEdit, language: Language, onDismiss: () -> Unit, onSave: (Map<String, String>) -> Unit) {
    val values = remember(spec.resource, spec.id) { mutableStateMapOf<String, String>().apply { putAll(spec.initialValues) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(spec.title.ifBlank { stringResource(R.string.add_record) }) },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                spec.fields.forEach { (key, label) ->
                    OutlinedTextField(
                        value = values[key].orEmpty(),
                        onValueChange = { values[key] = it },
                        label = { Text(fieldLabel(label, language)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = if (key in listOf("capacity", "classSize", "classes")) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default
                    )
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(values.toMap()) }, enabled = spec.fields.all { (key, _) -> values[key].orEmpty().isNotBlank() }) { Text(stringResource(R.string.save_changes)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

private fun newRecordSpec(tab: ManagementTab) = when (tab) {
    ManagementTab.Students -> RecordEdit("students", null, "", studentFields())
    ManagementTab.Staff -> RecordEdit("staff", null, "", staffFields())
    ManagementTab.Classrooms -> RecordEdit("classrooms", null, "", classroomFields())
    ManagementTab.Exams -> RecordEdit("exams", null, "", examFields())
    else -> null
}

private fun studentFields() = listOf("name" to "name", "email" to "email", "class" to "student_class", "enrollment" to "enrollment_date")
private fun staffFields() = listOf("name" to "name", "email" to "email", "position" to "position", "department" to "department", "joinDate" to "join_date")
private fun classroomFields() = listOf("name" to "name", "floor" to "floor", "capacity" to "capacity", "classSize" to "class_size")
private fun examFields() = listOf("name" to "name", "status" to "status", "startDate" to "start_date", "endDate" to "end_date", "classes" to "classes_count", "className" to "student_class")

private fun displayRole(role: String, language: Language) = when (role.lowercase()) {
    "admin" -> if (language == Language.FR) "Administrateur" else "Administrator"
    "staff" -> if (language == Language.FR) "Personnel" else "Staff"
    "teacher" -> if (language == Language.FR) "Enseignant" else "Teacher"
    "prof" -> if (language == Language.FR) "Professeur" else "Professor"
    else -> if (language == Language.FR) "Étudiant" else "Student"
}

private fun displayStatus(status: String, language: Language) = when (status.lowercase()) {
    "verified" -> if (language == Language.FR) "Vérifié" else "Verified"
    "rejected" -> if (language == Language.FR) "Refusé" else "Rejected"
    else -> if (language == Language.FR) "En attente" else "Pending"
}

private fun fieldLabel(key: String, language: Language) = if (language == Language.FR) when (key) {
    "name" -> "Nom"; "email" -> "Adresse e-mail"; "student_class" -> "Classe"; "enrollment_date" -> "Date d’inscription";
    "position" -> "Poste"; "department" -> "Département"; "join_date" -> "Date d’arrivée"; "floor" -> "Étage";
    "capacity" -> "Capacité"; "class_size" -> "Effectif"; "status" -> "État"; "start_date" -> "Date de début";
    "end_date" -> "Date de fin"; "classes_count" -> "Nombre de classes"; else -> key
} else when (key) {
    "name" -> "Name"; "email" -> "Email"; "student_class" -> "Class"; "enrollment_date" -> "Enrollment date";
    "position" -> "Position"; "department" -> "Department"; "join_date" -> "Join date"; "floor" -> "Floor";
    "capacity" -> "Capacity"; "class_size" -> "Class size"; "status" -> "Status"; "start_date" -> "Start date";
    "end_date" -> "End date"; "classes_count" -> "Number of classes"; else -> key
}
