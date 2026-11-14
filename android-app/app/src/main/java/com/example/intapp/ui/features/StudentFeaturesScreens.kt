package com.example.intapp.ui.features

import android.content.Intent
import android.app.DownloadManager
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.intapp.R
import com.example.intapp.data.remote.*
import com.example.intapp.data.repository.Language
import com.example.intapp.data.repository.ThemeMode
import com.example.intapp.ui.components.*
import com.example.intapp.notifications.chatMutePreferenceKey
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

private val api get() = RetrofitClient.apiService

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeatureAppBar(
    title: String,
    onBack: () -> Unit,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit
) {
    TopAppBar(
        title = { AppTopBarTitle(title) },
        navigationIcon = { IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") } },
        actions = { AppHeaderActions(currentTheme, currentLanguage, onThemeSelected, onLanguageSelected) },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
    )
}

@Composable
private fun FeatureError(message: String?) {
    if (!message.isNullOrBlank()) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
            Text(message, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
        }
    }
}

@Composable
private fun FeatureNotice(message: String?) {
    if (!message.isNullOrBlank()) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
            Text(message, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun FeatureDropdown(label: String, selected: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(if (selected.isBlank()) label else selected, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f)); Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.heightIn(max = 360.dp)) {
            options.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { onSelect(option); expanded = false }) }
        }
    }
}

private data class PickedPdf(val uri: Uri, val name: String, val bytes: ByteArray)

private fun loadPickedPdf(context: android.content.Context, uri: Uri): PickedPdf {
    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    } ?: "document.pdf"
    require(name.endsWith(".pdf", true)) { "Choose a PDF file." }
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Cannot read this file.")
    require(bytes.isNotEmpty() && bytes.size <= 4 * 1024 * 1024) { "PDF files must be no larger than 4 MB." }
    require(bytes.size >= 5 && bytes.copyOfRange(0, 5).decodeToString() == "%PDF-") { "The selected file is not a valid PDF." }
    return PickedPdf(uri, name.replace(Regex("[^A-Za-z0-9._() -]"), "_"), bytes)
}

private fun pickedPdfPart(pdf: PickedPdf, field: String): okhttp3.MultipartBody.Part =
    okhttp3.MultipartBody.Part.createFormData(field, pdf.name, pdf.bytes.toRequestBody("application/pdf".toMediaType()))

private data class PickedChatAttachment(val uri: Uri, val name: String, val mimeType: String, val bytes: ByteArray)

private fun loadPickedChatAttachment(context: android.content.Context, uri: Uri): PickedChatAttachment {
    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    } ?: "attachment"
    val mime = context.contentResolver.getType(uri)?.lowercase()
        ?: when (name.substringAfterLast('.', "").lowercase()) {
            "pdf" -> "application/pdf"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> ""
        }
    require(mime == "application/pdf" || mime in setOf("image/jpeg", "image/png", "image/webp")) { "Choose a JPG, PNG, WEBP image, or PDF file." }
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Cannot read this attachment.")
    require(bytes.isNotEmpty() && bytes.size <= 4 * 1024 * 1024) { "Attachments must be smaller than 4 MB." }
    if (mime == "application/pdf") require(bytes.size >= 5 && bytes.copyOfRange(0, 5).decodeToString() == "%PDF-") { "Choose a valid PDF file." }
    else if (mime == "image/jpeg") require(bytes.size >= 3 && bytes[0] == 0xff.toByte() && bytes[1] == 0xd8.toByte() && bytes[2] == 0xff.toByte()) { "Choose a valid JPG image." }
    else if (mime == "image/png") require(bytes.size >= 8 && bytes.copyOfRange(0, 8).contentEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a))) { "Choose a valid PNG image." }
    else require(bytes.size >= 12 && bytes.copyOfRange(0, 4).decodeToString() == "RIFF" && bytes.copyOfRange(8, 12).decodeToString() == "WEBP") { "Choose a valid WEBP image." }
    return PickedChatAttachment(uri, name.replace(Regex("[^A-Za-z0-9._() -]"), "_"), mime, bytes)
}

private fun downloadPdf(context: android.content.Context, url: String, fileName: String) {
    runCatching {
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._() -]"), "_").ifBlank { "subject-material.pdf" }
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(safeName)
            .setDescription("INT subject material")
            .setMimeType("application/pdf")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName)
        (context.getSystemService(android.content.Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
        Toast.makeText(context, "PDF download started. Check Downloads.", Toast.LENGTH_SHORT).show()
    }.onFailure {
        Toast.makeText(context, it.message ?: "Unable to download this PDF.", Toast.LENGTH_LONG).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialsScreen(
    onBack: () -> Unit,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit
) {
    val context = LocalContext.current
    val user = LocalAppChromeState.current?.user
    val role = user?.role?.lowercase().orEmpty()
    val manager = role in listOf("admin", "staff")
    val canUpload = manager || role in listOf("teacher", "prof")
    val scope = rememberCoroutineScope()
    var className by remember(user?.id) { mutableStateOf(user?.className.orEmpty()) }
    var classes by remember { mutableStateOf(emptyList<AcademicClassDto>()) }
    var subjects by remember { mutableStateOf(emptyList<AcademicSubjectDto>()) }
    var materials by remember { mutableStateOf(emptyList<LearningMaterialDto>()) }
    var selectedSubject by remember { mutableStateOf<AcademicSubjectDto?>(null) }
    var title by remember { mutableStateOf("") }
    var pdf by remember { mutableStateOf<PickedPdf?>(null) }
    var loading by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) runCatching { loadPickedPdf(context, uri) }.onSuccess { pdf = it; error = null }.onFailure { error = it.message }
    }

    LaunchedEffect(manager) {
        if (manager) runCatching { api.getAcademicCatalogue("2026-2027").requireSuccess() }
            .onSuccess { catalogue -> classes = catalogue.classes; if (className.isBlank()) className = catalogue.classes.firstOrNull()?.name.orEmpty() }
            .onFailure { error = it.message }
    }
    LaunchedEffect(className) {
        if (className.isBlank()) { materials = emptyList(); subjects = emptyList(); return@LaunchedEffect }
        loading = true
        runCatching { api.getLearningMaterials(className).requireData("materials") { it.materials } }
            .onSuccess { materials = it }
            .onFailure { error = it.message }
        if (canUpload) runCatching { api.getAcademicSubjects(className, "2026-2027").requireSuccess() }
            .onSuccess { subjects = it.subjects; if (selectedSubject?.id !in it.subjects.map(AcademicSubjectDto::id)) selectedSubject = it.subjects.firstOrNull() }
            .onFailure { error = it.message }
        loading = false
    }

    Scaffold(topBar = { FeatureAppBar("Subject materials", onBack, currentTheme, currentLanguage, onThemeSelected, onLanguageSelected) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("PDF lessons and resources, organized by class and subject.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            if (manager) FeatureDropdown("Choose class", className, classes.map(AcademicClassDto::name)) { className = it }
            FeatureError(error); FeatureNotice(notice)
            if (canUpload) Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Upload a subject PDF", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (!manager) Text(className, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FeatureDropdown("Choose subject", selectedSubject?.name.orEmpty(), subjects.map(AcademicSubjectDto::name)) { name -> selectedSubject = subjects.firstOrNull { it.name == name } }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("PDF title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedButton(onClick = { picker.launch("application/pdf") }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.AttachFile, null); Spacer(Modifier.width(8.dp)); Text(pdf?.name ?: "Choose PDF") }
                    Button(onClick = {
                        val selected = pdf; val subject = selectedSubject
                        if (selected == null || subject == null || title.isBlank()) { error = "Choose a subject, title, and PDF."; return@Button }
                        busy = true; error = null; notice = null
                        scope.launch {
                            runCatching {
                                api.uploadLearningMaterial(
                                    className.toRequestBody("text/plain".toMediaType()), subject.id.toString().toRequestBody("text/plain".toMediaType()),
                                    title.trim().toRequestBody("text/plain".toMediaType()), pickedPdfPart(selected, "file")
                                ).requireData("material") { it.material }
                            }.onSuccess { title = ""; pdf = null; notice = "PDF uploaded for ${subject.name}."; runCatching { api.getLearningMaterials(className).requireData("materials") { it.materials } }.onSuccess { materials = it } }
                                .onFailure { error = it.message }
                            busy = false
                        }
                    }, enabled = !busy && title.isNotBlank() && pdf != null && selectedSubject != null, modifier = Modifier.align(Alignment.End)) {
                        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(Icons.Rounded.Upload, null)
                        Spacer(Modifier.width(8.dp)); Text("Upload PDF")
                    }
                    Text("PDF only, up to 4 MB.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(className.ifBlank { "Class materials" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                if (!loading && materials.isEmpty()) item { Text("No PDFs yet. Uploaded resources will appear here.", modifier = Modifier.fillMaxWidth().padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(materials, key = { it.id }) { material ->
                    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.PictureAsPdf, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                            Column(Modifier.weight(1f)) { Text(material.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("${material.subjectName} · ${material.fileName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2) }
                            IconButton(onClick = { downloadPdf(context, material.fileUrl, material.fileName) }) { Icon(Icons.Rounded.Download, contentDescription = "Download PDF") }
                            if (canUpload && (manager || material.uploadedBy == user?.id)) IconButton(onClick = {
                                scope.launch { runCatching { api.deleteLearningMaterial(material.id.toString()).requireSuccess() }.onSuccess { materials = materials.filterNot { it.id == material.id } }.onFailure { error = it.message } }
                            }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete PDF", tint = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentsScreen(
    onBack: () -> Unit,
    onOpenGroupChat: () -> Unit,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit
) {
    val user = LocalAppChromeState.current?.user
    val manager = user?.role?.lowercase() in listOf("admin", "staff")
    var students by remember { mutableStateOf(emptyList<StudentDto>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val userClass = user?.className.orEmpty()

    LaunchedEffect(user?.id) {
        loading = true
        runCatching {
            api.getDashboardItems("students").requireData("data") { response ->
                response.data.orEmpty().map { item ->
                    StudentDto(item.idAsString(), item.name.orEmpty(), item.email.orEmpty(), item.studentClass ?: item.className, item.enrollment)
                }
            }
        }.onSuccess { students = it }.onFailure { error = it.message }
        loading = false
    }
    val visibleStudents = if (manager || userClass.isBlank()) students else students.filter { it.className == userClass }

    Scaffold(topBar = { FeatureAppBar(stringResource(R.string.students_title), onBack, currentTheme, currentLanguage, onThemeSelected, onLanguageSelected) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (userClass.isNotBlank()) Text(userClass, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Button(onClick = onOpenGroupChat, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                Icon(Icons.Rounded.Forum, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.group_chat_title))
            }
            FeatureError(error)
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                if (!loading && visibleStudents.isEmpty()) item {
                    Text("No students are available for this class yet.", modifier = Modifier.fillMaxWidth().padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(visibleStudents, key = { it.id }) { student ->
                    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(42.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(student.name.trim().split(Regex("\\s+")).take(2).joinToString("") { it.take(1) }.uppercase(), color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(student.name, fontWeight = FontWeight.SemiBold)
                                Text(student.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (!student.className.isNullOrBlank()) Text(student.className.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupChatScreen(
    onBack: () -> Unit,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit
) {
    val user = LocalAppChromeState.current?.user
    val role = user?.role?.lowercase().orEmpty()
    val manager = role in listOf("admin", "staff")
    val scope = rememberCoroutineScope()
    var className by remember(user?.id) { mutableStateOf(user?.className.orEmpty()) }
    var classes by remember { mutableStateOf(emptyList<AcademicClassDto>()) }
    var messages by remember { mutableStateOf(emptyList<ChatMessageDto>()) }
    var draft by remember { mutableStateOf("") }
    var selectedAttachment by remember { mutableStateOf<PickedChatAttachment?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    var pendingUnsend by remember { mutableStateOf<ChatMessageDto?>(null) }
    var unsendingId by remember { mutableStateOf<Long?>(null) }
    val context = LocalContext.current
    val chatPreferences = remember { context.getSharedPreferences("int_chat_preferences", android.content.Context.MODE_PRIVATE) }
    var muted by remember(className) { mutableStateOf(chatPreferences.getBoolean(chatMutePreferenceKey(className), false)) }
    val listState = rememberLazyListState()
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) runCatching { loadPickedChatAttachment(context, uri) }.onSuccess { selectedAttachment = it; error = null }.onFailure { error = it.message }
    }
    val attachmentPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) runCatching { loadPickedChatAttachment(context, uri) }.onSuccess { selectedAttachment = it; error = null }.onFailure { error = it.message }
    }

    LaunchedEffect(manager) {
        if (manager) runCatching { api.getAcademicCatalogue("2026-2027").requireSuccess() }
            .onSuccess { classes = it.classes; if (className.isBlank()) className = it.classes.firstOrNull()?.name.orEmpty() }
            .onFailure { error = it.message }
    }
    LaunchedEffect(className) {
        if (className.isBlank()) return@LaunchedEffect
        while (true) {
            runCatching { api.getChatMessages(className).requireData("messages") { it.messages } }
                .onSuccess { messages = it; error = null }
                .onFailure { error = it.message }
            delay(5000)
        }
    }
    LaunchedEffect(messages.lastOrNull()?.id) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Scaffold(topBar = { FeatureAppBar(stringResource(R.string.group_chat_title), onBack, currentTheme, currentLanguage, onThemeSelected, onLanguageSelected) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (manager) Box(Modifier.weight(1f)) { FeatureDropdown("Choose class", className, classes.map(AcademicClassDto::name)) { className = it } }
                else Text(className, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = {
                    muted = !muted
                    chatPreferences.edit().putBoolean(chatMutePreferenceKey(className), muted).apply()
                }, enabled = className.isNotBlank()) {
                    Icon(if (muted) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications, contentDescription = if (muted) "Unmute chat notifications" else "Mute chat notifications")
                }
            }
            if (muted) Text("Chat notifications are muted for this class.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FeatureError(error)
            LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().weight(1f), reverseLayout = false, verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                if (messages.isEmpty()) item { Text("No messages yet. Start the conversation with your class.", modifier = Modifier.fillMaxWidth().padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(messages, key = { it.id }) { message ->
                    val mine = message.senderId == user?.id
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                        Column(Modifier.widthIn(max = 320.dp).clip(RoundedCornerShape(18.dp)).background(if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (mine) "You" else message.senderName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                if (mine) IconButton(
                                    onClick = { pendingUnsend = message },
                                    enabled = unsendingId != message.id,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.unsend_message), modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (message.attachmentType == "image" && !message.attachmentUrl.isNullOrBlank()) {
                                AsyncImage(model = message.attachmentUrl, contentDescription = message.attachmentName ?: "Shared image", modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                            }
                            if (message.attachmentType == "pdf" && !message.attachmentUrl.isNullOrBlank()) {
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(message.attachmentUrl))) }.onFailure { error = "Unable to open this PDF." } }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Icon(Icons.Rounded.PictureAsPdf, null, tint = MaterialTheme.colorScheme.primary)
                                    Text(message.attachmentName ?: "Open PDF", style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (message.message.isNotBlank()) Text(message.message, style = MaterialTheme.typography.bodyMedium)
                            Text(message.createdAt.take(16).replace('T', ' '), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (selectedAttachment != null) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(if (selectedAttachment?.mimeType?.startsWith("image/") == true) Icons.Rounded.Image else Icons.Rounded.PictureAsPdf, null)
                        Text(selectedAttachment?.name.orEmpty(), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { selectedAttachment = null }) { Icon(Icons.Rounded.Close, contentDescription = "Remove attachment") }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                IconButton(onClick = { imagePicker.launch("image/*") }, enabled = !sending && className.isNotBlank()) { Icon(Icons.Rounded.Image, contentDescription = "Choose photo") }
                IconButton(onClick = { attachmentPicker.launch("application/pdf") }, enabled = !sending && className.isNotBlank()) { Icon(Icons.Rounded.AttachFile, contentDescription = "Attach PDF") }
                OutlinedTextField(value = draft, onValueChange = { draft = it.take(2000) }, modifier = Modifier.weight(1f), placeholder = { Text("Write a message…") }, maxLines = 4)
                FilledIconButton(onClick = {
                    val text = draft.trim()
                    val file = selectedAttachment
                    if ((text.isNotEmpty() || file != null) && !sending) {
                        sending = true; error = null
                        scope.launch { runCatching {
                            if (file == null) api.postChatMessage(ChatMessageRequest(text, className.takeIf { manager })).requireData("message") { it.message }
                            else {
                                val part = okhttp3.MultipartBody.Part.createFormData("attachment", file.name, file.bytes.toRequestBody(file.mimeType.toMediaType()))
                                api.postChatAttachment(text.toRequestBody("text/plain".toMediaType()), className.takeIf { manager }?.toRequestBody("text/plain".toMediaType()), part).requireData("message") { it.message }
                            }
                        }
                            .onSuccess { posted -> messages = (messages + posted).takeLast(100); draft = ""; selectedAttachment = null }
                            .onFailure { error = it.message }
                            sending = false
                        }
                    } else if (file != null) error = "Unable to send this attachment."
                }, enabled = (draft.isNotBlank() || selectedAttachment != null) && !sending && className.isNotBlank()) {
                    if (sending) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                }
            }
        }
    }

    pendingUnsend?.let { message ->
        AlertDialog(
            onDismissRequest = { pendingUnsend = null },
            title = { Text(stringResource(R.string.unsend_message_title)) },
            text = { Text(stringResource(R.string.unsend_message_confirmation)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingUnsend = null
                    unsendingId = message.id
                    scope.launch {
                        runCatching { api.unsendChatMessage(message.id).requireSuccess() }
                            .onSuccess {
                                messages = messages.filterNot { it.id == message.id }
                                error = null
                            }
                            .onFailure { error = it.message ?: "Unable to unsend the message." }
                        unsendingId = null
                    }
                }) { Text(stringResource(R.string.unsend_message)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingUnsend = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InternshipsScreen(
    onBack: () -> Unit,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit
) {
    val context = LocalContext.current
    val user = LocalAppChromeState.current?.user
    val role = user?.role?.lowercase().orEmpty()
    val manager = role in listOf("admin", "staff")
    val student = role == "student"
    val scope = rememberCoroutineScope()
    var className by remember(user?.id) { mutableStateOf(user?.className.orEmpty()) }
    var classes by remember { mutableStateOf(emptyList<AcademicClassDto>()) }
    var subjects by remember { mutableStateOf(emptyList<AcademicSubjectDto>()) }
    var selectedSubject by remember { mutableStateOf<AcademicSubjectDto?>(null) }
    var offers by remember { mutableStateOf(emptyList<InternshipDto>()) }
    var applications by remember { mutableStateOf<Map<Long, List<InternshipApplicationDto>>>(emptyMap()) }
    var title by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var pdf by remember { mutableStateOf<PickedPdf?>(null) }
    var selectedOffer by remember { mutableStateOf<Long?>(null) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) runCatching { loadPickedPdf(context, uri) }.onSuccess { pdf = it; error = null }.onFailure { error = it.message }
    }

    suspend fun refreshOffers() {
        loading = true
        runCatching { api.getInternships().requireData("internships") { it.internships } }
            .onSuccess { offers = it }
            .onFailure { error = it.message }
        loading = false
    }
    LaunchedEffect(manager) {
        if (manager) runCatching { api.getAcademicCatalogue("2026-2027").requireSuccess() }
            .onSuccess { classes = it.classes; if (className.isBlank()) className = it.classes.firstOrNull()?.name.orEmpty() }
            .onFailure { error = it.message }
        refreshOffers()
    }
    LaunchedEffect(className, manager) {
        if (manager && className.isNotBlank()) runCatching { api.getAcademicSubjects(className, "2026-2027").requireSuccess() }
            .onSuccess { subjects = it.subjects; if (selectedSubject?.id !in it.subjects.map(AcademicSubjectDto::id)) selectedSubject = it.subjects.firstOrNull() }
            .onFailure { error = it.message }
    }

    Scaffold(topBar = { FeatureAppBar(stringResource(R.string.stages_title), onBack, currentTheme, currentLanguage, onThemeSelected, onLanguageSelected) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Stage offers for each class and subject. Send your CV as a PDF.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 5.dp))
            FeatureError(error); FeatureNotice(notice)
            if (manager) Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Add a stage offer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(title, { title = it }, label = { Text("Offer title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(company, { company = it }, label = { Text("Company") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    FeatureDropdown("Choose class", className, classes.map(AcademicClassDto::name)) { className = it; selectedSubject = null }
                    FeatureDropdown("Choose subject", selectedSubject?.name.orEmpty(), subjects.map(AcademicSubjectDto::name)) { name -> selectedSubject = subjects.firstOrNull { it.name == name } }
                    OutlinedTextField(description, { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Button(onClick = {
                        val subject = selectedSubject
                        if (title.isBlank() || description.isBlank() || subject == null) { error = "Enter a title and description, then choose a class subject."; return@Button }
                        busy = true; error = null
                        scope.launch { runCatching { api.createInternship(InternshipRequest(title = title.trim(), company = company.trim(), description = description.trim(), className = className, subjectId = subject.id)).requireData("internship") { it.internship } }
                            .onSuccess { title = ""; company = ""; description = ""; notice = "Stage offer published."; refreshOffers() }
                            .onFailure { error = it.message }; busy = false
                        }
                    }, enabled = !busy && selectedSubject != null, modifier = Modifier.align(Alignment.End)) { Text("Publish offer") }
                }
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                if (!loading && offers.isEmpty()) item { Text("No stage offers are available for your class yet.", modifier = Modifier.fillMaxWidth().padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(offers, key = { it.id }) { offer ->
                    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.WorkOutline, null, tint = MaterialTheme.colorScheme.primary)
                                Column(Modifier.weight(1f)) { Text(offer.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold); Text("${offer.company.ifBlank { "INT opportunity" }} · ${offer.subjectName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                if (manager) IconButton(onClick = { scope.launch { runCatching { api.deleteInternship(offer.id.toString()).requireSuccess() }.onSuccess { refreshOffers() }.onFailure { error = it.message } } }) { Icon(Icons.Rounded.DeleteOutline, "Delete offer", tint = MaterialTheme.colorScheme.error) }
                            }
                            Text(offer.description, style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (student) {
                                    OutlinedButton(onClick = { selectedOffer = offer.id; picker.launch("application/pdf") }, modifier = Modifier.weight(1f)) { Icon(Icons.Rounded.AttachFile, null); Spacer(Modifier.width(6.dp)); Text(if (selectedOffer == offer.id) pdf?.name ?: "Choose CV PDF" else "Choose CV PDF", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    Button(onClick = {
                                        val picked = if (selectedOffer == offer.id) pdf else null
                                        if (picked == null) { error = "Choose your CV PDF before applying."; return@Button }
                                        busy = true; error = null; notice = null
                                        scope.launch { runCatching { api.applyToInternship(offer.id.toString(), pickedPdfPart(picked, "cv")).requireSuccess() }
                                            .onSuccess { notice = "Your CV was sent successfully."; pdf = null; selectedOffer = null }
                                            .onFailure { error = it.message }; busy = false
                                        }
                                    }, enabled = !busy && selectedOffer == offer.id && pdf != null) { Text("Apply") }
                                }
                                TextButton(onClick = {
                                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${offer.contactEmail}?subject=${Uri.encode(offer.title)}"))
                                    runCatching { context.startActivity(intent) }.onFailure { error = "No email app is available." }
                                }) { Icon(Icons.Rounded.Email, null); Spacer(Modifier.width(4.dp)); Text("Email INT") }
                                if (manager) TextButton(onClick = {
                                    scope.launch { runCatching { api.getInternshipApplications(offer.id.toString()).requireData("applications") { it.applications } }
                                        .onSuccess { applications = applications + (offer.id to it) }
                                        .onFailure { error = it.message }
                                    }
                                }) { Text("Applications") }
                            }
                            applications[offer.id]?.forEach { application ->
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) { Text(application.studentName, fontWeight = FontWeight.Medium); Text(application.studentEmail, style = MaterialTheme.typography.bodySmall) }
                                        IconButton(onClick = {
                                            val subjectLine = "Your application for ${offer.title}"
                                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${application.studentEmail}?subject=${Uri.encode(subjectLine)}"))
                                            runCatching { context.startActivity(intent) }.onFailure { error = "No email app is available." }
                                        }) { Icon(Icons.Rounded.Email, contentDescription = "Contact ${application.studentName}") }
                                        IconButton(onClick = { scope.launch {
                                            runCatching { api.downloadInternshipCv(application.id.toString()).requireSuccess().bytes() }
                                                .onSuccess { bytes ->
                                                    runCatching {
                                                        val file = File(context.cacheDir, "cv-${application.id}.pdf").apply { writeBytes(bytes) }
                                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                                                        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                                                    }.onFailure { error = "Install a PDF reader to open this CV." }
                                                }.onFailure { error = it.message }
                                        } }) { Icon(Icons.Rounded.Download, "Download CV") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            TextButton(onClick = {
                runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:intyathrebstage@gmail.com"))) }
                    .onFailure { error = "No email app is available." }
            }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Contact intyathrebstage@gmail.com") }
        }
    }
}
