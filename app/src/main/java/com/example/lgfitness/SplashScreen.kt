package com.example.lgfitness

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lgfitness.ui.theme.NeonGreen
import kotlinx.coroutines.delay

private const val SPLASH_DURATION_MS = 2800L

@Composable
fun SplashScreen(
    viewModel: MainViewModel,
    onAutoLoginSuccess: (String) -> Unit,
    onNext: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val title = stringResource(R.string.app_name)
    val subtitle = stringResource(R.string.app_subtitle)
    var animationDone by remember { mutableStateOf(false) }
    var sessionChecked by remember { mutableStateOf(false) }

    val masterProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        masterProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = SPLASH_DURATION_MS.toInt(), easing = FastOutSlowInEasing)
        )
        animationDone = true
    }

    LaunchedEffect(animationDone) {
        if (animationDone && !sessionChecked) {
            sessionChecked = true
            viewModel.tryAutoLogin(context) { success, role ->
                if (success && role != null) onAutoLoginSuccess(role)
                else onNext()
            }
        }
    }

    val t = masterProgress.value

    val logoScale = when {
        t < 0.15f -> 0f
        t < 0.35f -> (t - 0.15f) / 0.2f * 1.2f
        t < 0.45f -> 1.2f - ((t - 0.35f) / 0.1f) * 0.2f
        else -> 1f
    }

    val logoAlpha = ((t - 0.1f) / 0.25f).coerceIn(0f, 1f)
    val glowAlpha = ((t - 0.25f) / 0.3f).coerceIn(0f, 0.85f)
    val logoRotationY = ((t - 0.3f) / 0.25f).coerceIn(0f, 1f) * 18f

    val titleChars = title.length
    val titleStart = 0.38f
    val titleEnd = 0.72f
    val titleProgress = ((t - titleStart) / (titleEnd - titleStart)).coerceIn(0f, 1f)
    val visibleLetters = (titleProgress * titleChars).toInt().coerceIn(0, titleChars)

    val subtitleAlpha = ((t - 0.68f) / 0.15f).coerceIn(0f, 1f)
    val pulseScale = 1f + 0.04f * kotlin.math.sin((t * 12f).toDouble()).toFloat().coerceAtLeast(0f) * if (t > 0.75f) 1f else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .scale(glowAlpha * 1.3f)
                .alpha(glowAlpha * 0.5f)
                .blur(32.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonGreen.copy(alpha = 0.7f), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.scale(pulseScale)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_app_logo),
                contentDescription = "Anup Fitness Logo",
                modifier = Modifier
                    .size(120.dp)
                    .scale(logoScale)
                    .alpha(logoAlpha)
                    .graphicsLayer {
                        rotationY = logoRotationY
                        cameraDistance = 12f * density
                    }
            )

            Spacer(modifier = Modifier.height(28.dp))

            Row {
                title.forEachIndexed { index, char ->
                    val charAlpha = if (index < visibleLetters) 1f else 0f
                    val charOffset = if (index < visibleLetters) 0.dp else 8.dp
                    Text(
                        text = char.toString(),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White.copy(alpha = charAlpha),
                        fontSize = 28.sp,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier
                            .alpha(charAlpha)
                            .offset(y = charOffset)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = NeonGreen,
                letterSpacing = 2.sp,
                modifier = Modifier.alpha(subtitleAlpha)
            )
        }
    }
}
