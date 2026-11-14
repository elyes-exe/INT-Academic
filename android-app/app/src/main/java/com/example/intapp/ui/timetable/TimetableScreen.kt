package com.example.intapp.ui.timetable

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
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
import com.example.intapp.data.local.TimetableEntity
import com.example.intapp.data.repository.Language
import com.example.intapp.data.repository.ThemeMode
import com.example.intapp.ui.components.AppHeaderActions
import com.example.intapp.ui.components.AppTopBarTitle
import com.example.intapp.ui.theme.INTAppTheme
import com.example.intapp.ui.localizedServerMessage
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(
    onBack: () -> Unit,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit,
    userRole: String?,
    assignedClassName: String?,
    viewModel: TimetableViewModel
) {
    val selectedView by viewModel.selectedView.collectAsState()
    val selectedDay by viewModel.selectedDay.collectAsState()
    val timetables by viewModel.timetables.collectAsState()
    val classes by viewModel.academicClasses.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isOffline by viewModel.isOffline.collectAsState()
    val context = LocalContext.current
    val canManage = userRole?.lowercase() == "admin" || userRole?.lowercase() == "staff"
    var showScheduleEditor by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<TimetableEntity?>(null) }
    var pendingPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var selectedClassFilter by remember { mutableStateOf("") }
    var showTimetableActions by remember { mutableStateOf(false) }
    val pdfSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val bytes = pendingPdfBytes
        if (uri != null && bytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: error("Unable to open the selected file location.")
            }.onSuccess {
                Toast.makeText(context, context.getString(R.string.timetable_pdf_saved), Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, context.getString(R.string.timetable_pdf_failed), Toast.LENGTH_LONG).show()
            }
        }
        pendingPdfBytes = null
    }
    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(canManage) { if (canManage) viewModel.loadClassOptions() }
    val visibleTimetables = when {
        userRole?.lowercase() == "student" -> timetables.filter { it.className == assignedClassName && !assignedClassName.isNullOrBlank() }
        canManage && selectedClassFilter.isNotBlank() -> timetables.filter { it.className == selectedClassFilter }
        else -> timetables
    }

    val daysOfWeek = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { AppTopBarTitle(stringResource(R.string.title_timetable)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showTimetableActions = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.timetable_actions))
                        }
                        DropdownMenu(expanded = showTimetableActions, onDismissRequest = { showTimetableActions = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.download_timetable_pdf)) },
                                leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                                onClick = {
                                    showTimetableActions = false
                                    pendingPdfBytes = buildTimetablePdf(visibleTimetables, currentLanguage, context)
                                    val classToken = (selectedClassFilter.takeIf { canManage } ?: assignedClassName)
                                        ?.takeIf(String::isNotBlank)?.lowercase()?.replace(Regex("[^a-z0-9]+"), "-")?.trim('-')
                                    pdfSaveLauncher.launch("${classToken ?: "int"}-timetable.pdf")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.refresh_timetable)) },
                                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                onClick = { showTimetableActions = false; viewModel.refresh() }
                            )
                        }
                    }
                    AppHeaderActions(currentTheme, currentLanguage, onThemeSelected, onLanguageSelected)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            if (canManage) FloatingActionButton(onClick = {
                editingSchedule = null
                showScheduleEditor = true
                viewModel.loadEditorOptions(preferredClassName = selectedClassFilter.takeIf(String::isNotBlank))
            }) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.add_schedule))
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
            if (isOffline) {
                Text(stringResource(if (visibleTimetables.isEmpty()) R.string.offline_no_cached_data else R.string.offline_cached_data), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(bottom = 8.dp))
            } else if (errorMessage != null) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Text(localizedServerMessage(errorMessage.orEmpty(), currentLanguage), modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }

            if (canManage && classes.isNotEmpty()) {
                ChoiceField(
                    label = stringResource(R.string.filter_timetable_class),
                    selectedLabel = classes.firstOrNull { it.name == selectedClassFilter }?.name
                        ?: stringResource(R.string.all_classes),
                    options = listOf("" to stringResource(R.string.all_classes)) + classes.map { it.name to it.name },
                    onSelected = { selectedClassFilter = it }
                )
            }

            // View Switcher (Daily vs Weekly)
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = selectedView == TimetableView.DAILY,
                    onClick = { viewModel.setView(TimetableView.DAILY) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text(stringResource(R.string.daily_view))
                }
                SegmentedButton(
                    selected = selectedView == TimetableView.WEEKLY,
                    onClick = { viewModel.setView(TimetableView.WEEKLY) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text(stringResource(R.string.weekly_schedule))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedView == TimetableView.DAILY) {
                // Horizontal Day Selector
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(daysOfWeek) { day ->
                        FilterChip(
                            selected = selectedDay == day,
                            onClick = { viewModel.setSelectedDay(day) },
                            label = { Text(dayLabel(day, currentLanguage)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Filtered List for Selected Day
                val filteredList = visibleTimetables.filter { it.dayOfWeek.equals(selectedDay, ignoreCase = true) }

                if (isLoading && visibleTimetables.isEmpty()) {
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
                                Icons.Rounded.DateRange,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isOffline && visibleTimetables.isEmpty()) stringResource(R.string.offline_no_cached_data) else stringResource(R.string.no_classes_scheduled, selectedDay),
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
                            TimetableCard(
                                item,
                                onDelete = if (canManage) ({ viewModel.deleteSchedule(item.id) {} }) else null,
                                onEdit = if (canManage) ({ editingSchedule = item; showScheduleEditor = true; viewModel.loadEditorOptions(item) }) else null
                            )
                        }
                    }
                }
            } else {
                // Weekly View: Grouped by Day
                if (isLoading && visibleTimetables.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (isOffline && visibleTimetables.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text(stringResource(R.string.offline_no_cached_data), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        daysOfWeek.forEach { day ->
                            val dayItems = visibleTimetables.filter { it.dayOfWeek.equals(day, ignoreCase = true) }
                            if (dayItems.isNotEmpty()) {
                                item {
                                    Text(
                                        text = day.uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                items(dayItems) { item ->
                                    TimetableCard(
                                        item,
                                        onDelete = if (canManage) ({ viewModel.deleteSchedule(item.id) {} }) else null,
                                        onEdit = if (canManage) ({ editingSchedule = item; showScheduleEditor = true; viewModel.loadEditorOptions(item) }) else null
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScheduleEditor) {
        ScheduleEditorDialog(
            viewModel = viewModel,
            currentLanguage = currentLanguage,
            initialSchedule = editingSchedule,
            onDismiss = { showScheduleEditor = false },
            onSaved = { showScheduleEditor = false; editingSchedule = null }
        )
    }
}

@Composable
private fun ScheduleEditorDialog(
    viewModel: TimetableViewModel,
    currentLanguage: Language,
    initialSchedule: TimetableEntity?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val classes by viewModel.academicClasses.collectAsState()
    val selectedClass by viewModel.selectedClass.collectAsState()
    val subjects by viewModel.subjects.collectAsState()
    val selectedSubject by viewModel.selectedSubject.collectAsState()
    val teachers by viewModel.teachers.collectAsState()
    val selectedTeacherId by viewModel.selectedTeacherId.collectAsState()
    val teacherName by viewModel.teacherName.collectAsState()
    val rooms by viewModel.classrooms.collectAsState()
    val selectedRoom by viewModel.selectedClassroom.collectAsState()
    val loading by viewModel.editorLoading.collectAsState()
    val error by viewModel.editorError.collectAsState()
    val teachersForClass = teachers.filter { it.className == selectedClass?.name }
    val availableTeachers = teachersForClass.ifEmpty { teachers.filter { it.className.isBlank() } }
    val assignedTeacher = !selectedSubject?.teacherId.isNullOrBlank()
    val configuredRoomOptions = rooms.filter { timetableRoomLocation(it).isNotBlank() }.map { room ->
        val location = timetableRoomLocation(room)
        room.name to if (room.name.equals(location, ignoreCase = true)) room.name else "${room.name} - $location"
    }
    val representedRoomLocations = rooms.map { timetableRoomLocation(it).replace(" ", "").lowercase() }.filter(String::isNotBlank).toSet()
    val defaultRoomOptions = standardTimetableRooms
        .filter { it.replace(" ", "").lowercase() !in representedRoomLocations }
        .map { it to it }
    val classroomOptions = (configuredRoomOptions + defaultRoomOptions).distinctBy { it.first }.toMutableList().apply {
        if (selectedRoom.isNotBlank() && none { it.first == selectedRoom }) add(0, selectedRoom to selectedRoom)
    }
    var day by remember(initialSchedule?.id) { mutableStateOf(initialSchedule?.dayOfWeek?.lowercase()?.replaceFirstChar(Char::uppercase) ?: "Monday") }
    var time by remember(initialSchedule?.id) { mutableStateOf(initialSchedule?.let { "${it.startTime} - ${it.endTime}" }.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initialSchedule == null) R.string.add_schedule else R.string.edit_schedule)) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                ChoiceField(
                    label = stringResource(R.string.select_class),
                    selectedLabel = selectedClass?.name.orEmpty(),
                    options = classes.map { it.name to it.name },
                    onSelected = { selectedName -> classes.firstOrNull { it.name == selectedName }?.let(viewModel::selectClass) }
                )
                Text(selectedClass?.sectionName.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                ChoiceField(
                    label = stringResource(R.string.subject_field),
                    selectedLabel = selectedSubject?.let { "${it.name} · ${it.category}" }.orEmpty(),
                    options = subjects.map { it.id.toString() to "${it.name} · ${it.category}" },
                    onSelected = { id -> subjects.firstOrNull { it.id.toString() == id }?.let(viewModel::selectSubject) }
                )
                ChoiceField(stringResource(R.string.day_field), day, listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday").map { it to dayLabel(it, currentLanguage) }) { day = it }
                ChoiceField(stringResource(R.string.time_slot_field), time.ifBlank { stringResource(R.string.select_time) }, timeSlots.map { it to it }) { time = it }

                when {
                    assignedTeacher -> OutlinedTextField(value = teacherName, onValueChange = {}, readOnly = true, label = { Text(stringResource(R.string.teacher_field)) }, modifier = Modifier.fillMaxWidth())
                    availableTeachers.isNotEmpty() -> ChoiceField(
                        label = stringResource(R.string.teacher_field),
                        selectedLabel = availableTeachers.firstOrNull { it.id == selectedTeacherId }?.let { listOf(it.fullName, it.className).filter(String::isNotBlank).joinToString(" - ") }.orEmpty(),
                        options = availableTeachers.map { it.id to listOf(it.fullName, it.className).filter(String::isNotBlank).joinToString(" - ") },
                        onSelected = { id -> availableTeachers.firstOrNull { it.id == id }?.let(viewModel::selectTeacher) }
                    )
                    else -> OutlinedTextField(value = teacherName, onValueChange = viewModel::setTeacherName, label = { Text(stringResource(R.string.teacher_field)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }

                ChoiceField(
                    label = stringResource(R.string.classroom_field),
                    selectedLabel = classroomOptions.firstOrNull { it.first == selectedRoom }?.second ?: selectedRoom,
                    options = classroomOptions,
                    onSelected = viewModel::selectClassroom
                )
                if (rooms.none { timetableRoomLocation(it).isNotBlank() }) {
                    Text(stringResource(R.string.default_st_labo_locations), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (subjects.isEmpty() && !loading) Text(stringResource(R.string.no_subjects), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (error != null) Text(localizedServerMessage(error.orEmpty(), currentLanguage), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val complete: (Boolean) -> Unit = { success -> if (success) onSaved() }
                    if (initialSchedule == null) viewModel.createSchedule(day, time, complete)
                    else viewModel.updateSchedule(initialSchedule.id, day, time, complete)
                },
                enabled = !loading && selectedClass != null && selectedSubject != null && time.isNotBlank() && teacherName.isNotBlank() && selectedRoom.isNotBlank()
            ) { Text(stringResource(if (initialSchedule == null) R.string.add_schedule else R.string.save_changes)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun ChoiceField(label: String, selectedLabel: String, options: List<Pair<String, String>>, onSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { expanded = true }, enabled = options.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text(if (selectedLabel.isBlank()) label else selectedLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, title) ->
                DropdownMenuItem(text = { Text(title) }, onClick = { expanded = false; onSelected(value) })
            }
        }
    }
}

private val timeSlots = listOf("08:00 - 09:30", "09:30 - 11:00", "11:00 - 12:30", "12:30 - 14:00", "14:00 - 15:30", "15:30 - 17:00")

private fun buildTimetablePdf(entries: List<TimetableEntity>, language: Language, context: android.content.Context): ByteArray {
    val document = PdfDocument()
    val width = 1400
    val height = 850
    val left = 60f
    val tableWidth = 1280f
    val timeWidth = 180f
    val dayWidth = (tableWidth - timeWidth) / 5f
    val headerTop = 170f
    val headerHeight = 62f
    val rowHeight = 77f
    val days = listOf(
        "MONDAY" to "Monday", "TUESDAY" to "Tuesday", "WEDNESDAY" to "Wednesday",
        "THURSDAY" to "Thursday", "FRIDAY" to "Friday"
    )
    val pages = if (entries.isEmpty()) {
        listOf("" to emptyList())
    } else {
        entries.groupBy { it.className }.toSortedMap().map { (name, pageEntries) -> name to pageEntries }
    }
    val locale = if (language == Language.FR) Locale.FRENCH else Locale.ENGLISH
    val today = Calendar.getInstance()
    val monday = (today.clone() as Calendar).apply {
        val daysSinceMonday = (get(Calendar.DAY_OF_WEEK) + 5) % 7
        add(Calendar.DAY_OF_MONTH, -daysSinceMonday)
    }
    val weekDates = days.mapIndexed { index, (_, dayName) ->
        val date = (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, index) }.time
        dayName to date
    }
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", locale)
    val shortDateFormat = SimpleDateFormat("dd/MM", locale)
    val dateRange = "${dateFormat.format(weekDates.first().second)} - ${dateFormat.format(weekDates.last().second)}"
    val academicStart = today.get(Calendar.YEAR) - if (today.get(Calendar.MONTH) < Calendar.SEPTEMBER) 1 else 0
    val academicYear = "$academicStart/${academicStart + 1}"
    val logo = BitmapFactory.decodeResource(context.resources, R.drawable.int_logo)

    val textColor = Color.rgb(47, 48, 50)
    val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(178, 178, 178); strokeWidth = 1f; style = Paint.Style.STROKE }
    val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(243, 245, 247); style = Paint.Style.FILL }
    val lessonFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(232, 232, 232); style = Paint.Style.FILL }
    val lessonBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(174, 174, 174); strokeWidth = 1f; style = Paint.Style.STROKE }
    val footerLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(150, 150, 150); strokeWidth = 1f }

    fun textPaint(size: Float, bold: Boolean = false, color: Int = textColor) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }

    fun drawCentered(canvas: Canvas, text: String, x: Float, baseline: Float, size: Float, bold: Boolean = false, maxWidth: Float = Float.MAX_VALUE) {
        if (text.isBlank()) return
        val paint = textPaint(size, bold)
        val measured = paint.measureText(text)
        if (measured > maxWidth) paint.textScaleX = maxWidth / measured
        canvas.drawText(text, x, baseline, paint)
    }

    fun drawRight(canvas: Canvas, text: String, x: Float, baseline: Float, size: Float, bold: Boolean = false) {
        val paint = textPaint(size, bold).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(text, x, baseline, paint)
    }

    try {
        pages.forEachIndexed { pageIndex, (className, pageEntries) ->
            val page = document.startPage(PdfDocument.PageInfo.Builder(width, height, pageIndex + 1).create())
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            if (logo != null) canvas.drawBitmap(logo, null, RectF(left, 36f, left + 102f, 138f), Paint(Paint.FILTER_BITMAP_FLAG))

            drawCentered(canvas, if (language == Language.FR) "Emploi du Temps" else "Timetable", width / 2f, 78f, 30f, true)
            val displayedClass = className.ifBlank { if (language == Language.FR) "Emploi du temps de la classe" else "Class timetable" }
            drawCentered(canvas, displayedClass, width / 2f, 112f, 21f, true, 680f)
            drawRight(canvas, if (language == Language.FR) "Année Universitaire : $academicYear" else "Academic year: $academicYear", width - left, 76f, 17f, true)
            drawRight(canvas, dateRange, width - left, 106f, 16f, true)

            val tableBottom = headerTop + headerHeight + rowHeight * timeSlots.size
            canvas.drawRect(left, headerTop, left + tableWidth, headerTop + headerHeight, headerFill)
            canvas.drawRect(left, headerTop, left + tableWidth, tableBottom, gridPaint)
            val timeLabel = if (language == Language.FR) "HORAIRES" else "TIME"
            drawCentered(canvas, timeLabel, left + timeWidth / 2, headerTop + 38f, 15f, true)
            weekDates.forEachIndexed { index, (dayName, date) ->
                val center = left + timeWidth + dayWidth * index + dayWidth / 2
                drawCentered(canvas, dayLabel(dayName, language), center, headerTop + 27f, 16f, true)
                drawCentered(canvas, shortDateFormat.format(date), center, headerTop + 49f, 13f, true)
            }

            for (column in 0..5) {
                val x = left + timeWidth + dayWidth * column
                canvas.drawLine(x, headerTop, x, tableBottom, gridPaint)
            }
            canvas.drawLine(left, headerTop + headerHeight, left + tableWidth, headerTop + headerHeight, gridPaint)

            timeSlots.forEachIndexed { rowIndex, slot ->
                val rowTop = headerTop + headerHeight + rowHeight * rowIndex
                val rowBottom = rowTop + rowHeight
                canvas.drawLine(left, rowBottom, left + tableWidth, rowBottom, gridPaint)
                drawCentered(canvas, slot, left + timeWidth / 2, rowTop + 43f, 15f, true, timeWidth - 14f)
                val start = slot.substringBefore(" - ")

                days.forEachIndexed dayLoop@{ column, (dayKey, _) ->
                    val item = pageEntries.firstOrNull { it.dayOfWeek.equals(dayKey, true) && it.startTime.take(5) == start }
                        ?: return@dayLoop
                    val cellLeft = left + timeWidth + dayWidth * column
                    val cell = RectF(cellLeft + 7f, rowTop + 7f, cellLeft + dayWidth - 7f, rowBottom - 7f)
                    canvas.drawRoundRect(cell, 2f, 2f, lessonFill)
                    canvas.drawRoundRect(cell, 2f, 2f, lessonBorder)

                    val words = item.subjectName.trim().uppercase(locale).split(Regex("\\s+"))
                    val subjectLines = mutableListOf("")
                    words.forEach { word ->
                        val last = subjectLines.last()
                        if (last.isNotEmpty() && "$last $word".length > 25 && subjectLines.size < 2) subjectLines.add(word)
                        else subjectLines[subjectLines.lastIndex] = if (last.isEmpty()) word else "$last $word"
                    }
                    val center = cellLeft + dayWidth / 2
                    if (subjectLines.size == 1) drawCentered(canvas, subjectLines[0], center, rowTop + 31f, 12f, true, dayWidth - 28f)
                    else {
                        drawCentered(canvas, subjectLines[0], center, rowTop + 24f, 11f, true, dayWidth - 28f)
                        drawCentered(canvas, subjectLines[1], center, rowTop + 37f, 11f, true, dayWidth - 28f)
                    }
                    drawCentered(canvas, item.teacher, center, rowTop + if (subjectLines.size == 1) 51f else 53f, 11f, false, dayWidth - 28f)
                    val roomAndTime = listOf(item.room, slot).filter(String::isNotBlank).joinToString(" | ")
                    drawCentered(canvas, roomAndTime, center, rowTop + 68f, 10f, false, dayWidth - 28f)
                }
            }

            canvas.drawLine(left, 798f, width - left, 798f, footerLine)
            val generated = SimpleDateFormat("dd/MM/yyyy HH:mm", locale).format(Date())
            drawRight(canvas, "Page ${pageIndex + 1}/${pages.size}", width - left, 824f, 10f)
            canvas.drawText("${if (language == Language.FR) "Édité le" else "Generated"} $generated", left, 824f, textPaint(10f).apply { textAlign = Paint.Align.LEFT })
            document.finishPage(page)
        }

        return ByteArrayOutputStream().use { output ->
            document.writeTo(output)
            output.toByteArray()
        }
    } finally {
        document.close()
        logo?.recycle()
    }
}

private fun dayLabel(day: String, language: Language): String {
    if (language == Language.EN) return day
    return when (day.lowercase()) {
        "monday" -> "Lundi"; "tuesday" -> "Mardi"; "wednesday" -> "Mercredi"; "thursday" -> "Jeudi"; "friday" -> "Vendredi"; "saturday" -> "Samedi"; "sunday" -> "Dimanche"; else -> day
    }
}

@Composable
fun TimetableCard(item: TimetableEntity, onDelete: (() -> Unit)? = null, onEdit: (() -> Unit)? = null) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            if (onEdit != null || onDelete != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onEdit != null) IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) { Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.edit)) }
                    if (onDelete != null) IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) { Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete)) }
                }
            }
            Text(
                text = item.subjectName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
            if (item.className.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Badge(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                    Text(item.className, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Schedule,
                    contentDescription = "Time",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${item.startTime} - ${item.endTime}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            if (item.teacher.isNotBlank()) {
                Text(stringResource(R.string.teacher_label, item.teacher), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.LocationOn,
                    contentDescription = "Room",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.location_label, item.room),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TimetableScreenPreview() {
    INTAppTheme {
        // Preview layout placeholder
    }
}
