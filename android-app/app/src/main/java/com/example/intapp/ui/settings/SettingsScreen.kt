package com.example.intapp.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.intapp.R
import com.example.intapp.data.repository.Language
import com.example.intapp.data.repository.ThemeMode
import com.example.intapp.ui.components.AppHeaderActions
import com.example.intapp.ui.components.AppTopBarTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit
) {
    Scaffold(topBar = {
        TopAppBar(
            title = { AppTopBarTitle(stringResource(R.string.settings_title)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back)) } },
            actions = { AppHeaderActions(currentTheme, currentLanguage, onThemeSelected, onLanguageSelected) }
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.settings_appearance), style = MaterialTheme.typography.titleLarge)
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.theme_preference), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.theme_preference_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(if (currentTheme == ThemeMode.DARK) Icons.Rounded.DarkMode else Icons.Rounded.LightMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = currentTheme == ThemeMode.LIGHT, onClick = { onThemeSelected(ThemeMode.LIGHT) }, label = { Text(stringResource(R.string.theme_light)) })
                    FilterChip(selected = currentTheme == ThemeMode.DARK, onClick = { onThemeSelected(ThemeMode.DARK) }, label = { Text(stringResource(R.string.theme_dark)) })
                    FilterChip(selected = currentTheme == ThemeMode.SYSTEM, onClick = { onThemeSelected(ThemeMode.SYSTEM) }, label = { Text(stringResource(R.string.theme_system)) })
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.language_preference), style = MaterialTheme.typography.titleMedium)
                    }
                    Text(stringResource(R.string.language_preference_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = currentLanguage == Language.EN, onClick = { onLanguageSelected(Language.EN) }, label = { Text(stringResource(R.string.language_english)) })
                        FilterChip(selected = currentLanguage == Language.FR, onClick = { onLanguageSelected(Language.FR) }, label = { Text(stringResource(R.string.language_french)) })
                    }
                }
            }
        }
    }
}
