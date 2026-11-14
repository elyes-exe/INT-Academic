package com.example.intapp.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.intapp.R
import com.example.intapp.data.repository.Language
import com.example.intapp.data.repository.ThemeMode
import com.example.intapp.ui.components.ThemeAndLanguageControls

@Composable
internal fun AuthScreenFrame(
    currentTheme: ThemeMode,
    currentLanguage: Language,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (Language) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = when (currentTheme) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val backgroundResource = if (isDark) R.drawable.campus_background_dark else R.drawable.campus_background_light

    BoxWithConstraints(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(backgroundResource),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (isDark) 0.43f else 0.17f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.int_logo),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(42.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "INT App",
                    color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.weight(1f))
                ThemeAndLanguageControls(
                    currentTheme = currentTheme,
                    currentLanguage = currentLanguage,
                    onThemeSelected = onThemeSelected,
                    onLanguageSelected = onLanguageSelected
                )
            }

            Spacer(Modifier.weight(1f))
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().weight(8f),
                contentAlignment = Alignment.Center
            ) {
                val formMaxHeight = maxHeight
                Card(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth()
                        .heightIn(max = formMaxHeight),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xE617212D) else Color(0xEEF8FAFD)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 20.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isDark) Color.White.copy(alpha = 0.38f)
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = formMaxHeight)
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        content = content
                    )
                }
            }
            Spacer(Modifier.weight(1f))
        }
    }
}
