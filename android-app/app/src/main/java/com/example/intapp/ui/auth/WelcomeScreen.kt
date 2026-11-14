package com.example.intapp.ui.auth

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.intapp.R
import com.example.intapp.data.local.UserEntity
import com.example.intapp.ui.components.UserAvatar
import kotlinx.coroutines.delay

@Composable
fun WelcomeScreen(user: UserEntity?, onContinue: () -> Unit) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            .getOrDefault(false)
    }
    val reveal by animateFloatAsState(
        targetValue = 1f,
        animationSpec = if (reducedMotion) tween(0) else tween(3000, easing = LinearEasing),
        label = "welcomeReveal"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    LaunchedEffect(Unit) {
        delay(3000)
        onContinue()
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(Modifier.size(156.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val ringRadius = size.minDimension * .43f
                    drawCircle(
                        color = primaryColor.copy(alpha = if (reducedMotion) .10f else .06f + .08f * reveal),
                        radius = ringRadius + 9.dp.toPx()
                    )
                    drawCircle(
                        color = primaryColor.copy(alpha = .20f),
                        radius = ringRadius,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    if (!reducedMotion) {
                        drawArc(
                            color = primaryColor.copy(alpha = .82f),
                            startAngle = -90f,
                            sweepAngle = 100f * reveal,
                            useCenter = false,
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }
                }
                UserAvatar(user, size = 104.dp, imageOverride = null, modifier = Modifier.scale(if (reducedMotion) 1f else .88f + .12f * reveal))
            }
            Spacer(Modifier.height(28.dp))
            Text(
                stringResource(R.string.welcome_animation_title, user?.name.orEmpty()),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.scale(if (reducedMotion) 1f else .96f + .04f * reveal)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.welcome_animation_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(42.dp))
            CircularProgressIndicator(
                progress = { if (reducedMotion) 0.72f else reveal },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(36.dp),
                strokeWidth = 3.dp
            )
        }
    }
}
