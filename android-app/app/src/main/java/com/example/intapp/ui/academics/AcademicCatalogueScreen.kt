package com.example.intapp.ui.academics

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.intapp.R
import com.example.intapp.data.remote.AcademicClassDto
import com.example.intapp.data.repository.Language
import com.example.intapp.data.repository.ThemeMode
import com.example.intapp.ui.components.AppHeaderActions
import com.example.intapp.ui.components.AppTopBarTitle
import com.example.intapp.ui.localizedServerMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicCatalogueScreen(
    onBack: () -> Unit,
    assignedClass: String?,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit,
    viewModel: AcademicCatalogueViewModel
) {
    val catalogue by viewModel.catalogue.collectAsState()
    val selected by viewModel.selectedClass.collectAsState()
    val subjects by viewModel.subjects.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val error by viewModel.error.collectAsState()
    var menu by remember { mutableStateOf(false) }
    LaunchedEffect(assignedClass) { viewModel.load(assignedClass) }

    Scaffold(topBar = {
        TopAppBar(
            title = { AppTopBarTitle(stringResource(R.string.academic_catalogue)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back)) } },
            actions = {
                IconButton(onClick = { viewModel.load(assignedClass) }) { Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.refresh)) }
                AppHeaderActions(currentTheme, currentLanguage, onThemeSelected, onLanguageSelected)
            }
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            if (catalogue != null) {
                Box {
                    OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selected?.name ?: stringResource(R.string.select_class))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        catalogue!!.classes.forEach { academicClass ->
                            DropdownMenuItem(text = { Text(academicClass.name) }, onClick = { menu = false; viewModel.selectClass(academicClass) })
                        }
                    }
                }
                if (selected != null) {
                    Text(
                        text = stringResource(R.string.section_detail, selected!!.sectionName, selected!!.diplomaCode, selected!!.academicYear),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
            if (error != null) Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(localizedServerMessage(error.orEmpty(), currentLanguage), Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (!loading && error == null && selected == null) {
                Text(stringResource(R.string.no_academic_classes), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 24.dp))
            } else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                items(subjects) { subject ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(subject.name, style = MaterialTheme.typography.titleMedium)
                            Text(subject.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            if (subject.description.isNotBlank()) Text(subject.description, style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.semester_label, subject.semester), style = MaterialTheme.typography.labelMedium)
                            if (subject.weeklyHours != null) Text(stringResource(R.string.weekly_hours_label, subject.weeklyHours), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (subjects.isEmpty() && !loading && selected != null && error == null) {
                    item { Text(stringResource(R.string.no_subjects), modifier = Modifier.padding(vertical = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }
}
