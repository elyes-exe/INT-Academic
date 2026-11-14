package com.example.intapp.ui.management

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.intapp.R
import com.example.intapp.data.repository.Language
import com.example.intapp.data.repository.ThemeMode
import com.example.intapp.ui.components.AppHeaderActions
import com.example.intapp.ui.components.AppTopBarTitle
import com.example.intapp.ui.localizedServerMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamsScreen(
    onBack: () -> Unit,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit,
    viewModel: ManagementViewModel
) {
    val exams by viewModel.exams.collectAsState()
    val loading by viewModel.isLoading.collectAsState()
    val error by viewModel.errorMessage.collectAsState()
    LaunchedEffect(Unit) { viewModel.selectTab(ManagementTab.Exams) }
    Scaffold(topBar = {
        TopAppBar(
            title = { AppTopBarTitle(stringResource(R.string.exams_title)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back)) } },
            actions = {
                IconButton(onClick = { viewModel.selectTab(ManagementTab.Exams) }) { Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.refresh)) }
                AppHeaderActions(currentTheme, currentLanguage, onThemeSelected, onLanguageSelected)
            }
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            if (error != null) Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                Text(localizedServerMessage(error.orEmpty(), currentLanguage), Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (exams.isEmpty() && !loading && error == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_exams_found), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                items(exams) { exam ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(exam.name, style = MaterialTheme.typography.titleMedium)
                            if (!exam.status.isNullOrBlank()) Text(exam.status, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                            if (!exam.className.isNullOrBlank()) Text(stringResource(R.string.class_label, exam.className.orEmpty()), style = MaterialTheme.typography.bodySmall)
                            val dates = listOfNotNull(exam.startDate, exam.endDate).filter(String::isNotBlank).joinToString(" – ")
                            if (dates.isNotBlank()) Text(dates, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            exam.classes?.let { Text(stringResource(R.string.exam_classes_label, it), style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }
        }
    }
}
