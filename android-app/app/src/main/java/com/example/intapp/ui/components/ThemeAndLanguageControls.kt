package com.example.intapp.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.intapp.R
import com.example.intapp.data.repository.Language
import com.example.intapp.data.repository.ThemeMode

@Composable
fun ThemeAndLanguageControls(
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit,
    modifier: Modifier = Modifier
) {
    var themeMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Language Toggle Badge Button
        FilterChip(
            selected = true,
            onClick = {
                val nextLanguage = if (currentLanguage == Language.EN) Language.FR else Language.EN
                onLanguageSelected(nextLanguage)
            },
            label = {
                Text(
                    text = currentLanguage.label,
                    style = MaterialTheme.typography.labelMedium
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            modifier = Modifier.height(36.dp)
        )

        // Theme Toggle Icon & Menu
        Box {
            IconButton(
                onClick = { themeMenuExpanded = true },
                modifier = Modifier.size(40.dp)
            ) {
                val (icon, contentDesc) = when (currentTheme) {
                    ThemeMode.LIGHT -> Icons.Rounded.LightMode to stringResource(R.string.theme_light)
                    ThemeMode.DARK -> Icons.Rounded.DarkMode to stringResource(R.string.theme_dark)
                    ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto to stringResource(R.string.theme_system)
                }
                Icon(
                    imageVector = icon,
                    contentDescription = contentDesc,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            DropdownMenu(
                expanded = themeMenuExpanded,
                onDismissRequest = { themeMenuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.theme_system)) },
                    leadingIcon = { Icon(Icons.Rounded.BrightnessAuto, contentDescription = null) },
                    onClick = {
                        onThemeSelected(ThemeMode.SYSTEM)
                        themeMenuExpanded = false
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.theme_light)) },
                    leadingIcon = { Icon(Icons.Rounded.LightMode, contentDescription = null) },
                    onClick = {
                        onThemeSelected(ThemeMode.LIGHT)
                        themeMenuExpanded = false
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.theme_dark)) },
                    leadingIcon = { Icon(Icons.Rounded.DarkMode, contentDescription = null) },
                    onClick = {
                        onThemeSelected(ThemeMode.DARK)
                        themeMenuExpanded = false
                    }
                )
            }
        }
    }
}
