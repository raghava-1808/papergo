package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.BrandConfig
import com.example.ui.theme.ActionOrange
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SplashScreen(
    onSplashComplete: () -> Unit
) {
    val logoScale = remember { Animatable(0.68f) }
    val logoAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(24f) }
    val taglineAlpha = remember { Animatable(0f) }
    val taglineOffsetY = remember { Animatable(18f) }
    val progressFraction = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_ambient")
    val shimmerShift by infiniteTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "square_shimmer"
    )
    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_pulse"
    )

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(durationMillis = 450))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            delay(280)
            launch { titleAlpha.animateTo(1f, animationSpec = tween(durationMillis = 460)) }
            titleOffsetY.animateTo(0f, animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing))
        }
        launch {
            delay(520)
            launch { taglineAlpha.animateTo(1f, animationSpec = tween(durationMillis = 460)) }
            taglineOffsetY.animateTo(0f, animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing))
        }
        launch {
            progressFraction.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2850, easing = FastOutSlowInEasing)
            )
        }

        delay(3000)
        onSplashComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .safeDrawingPadding()
            .testTag("splash_screen")
    ) {
        // Soft ambient glow behind the square logo
        Canvas(modifier = Modifier.fillMaxSize()) {
            val side = size.minDimension * 0.56f * auraPulse
            val topLeft = Offset((size.width - side) / 2f, size.height * 0.42f - side / 2f)
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ActionOrange.copy(alpha = 0.14f),
                        NavyPrimary.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.42f),
                    radius = side * 0.72f
                ),
                topLeft = topLeft,
                size = Size(side, side),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Square PaprGo logo badge with animated square accent border
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(164.dp)
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val inset = 4.dp.toPx()
                    val corner = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                    val frameSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val frameTopLeft = Offset(inset, inset)

                    drawRoundRect(
                        color = BorderSubtle.copy(alpha = 0.85f),
                        topLeft = frameTopLeft,
                        size = frameSize,
                        cornerRadius = corner,
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    val startX = size.width * shimmerShift
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                NavyPrimary.copy(alpha = 0.45f),
                                ActionOrange,
                                NavyPrimary.copy(alpha = 0.45f),
                                Color.Transparent
                            ),
                            start = Offset(startX - size.width * 0.4f, 0f),
                            end = Offset(startX + size.width * 0.4f, size.height)
                        ),
                        topLeft = frameTopLeft,
                        size = frameSize,
                        cornerRadius = corner,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, NavyPrimary.copy(alpha = 0.14f)),
                    shadowElevation = 12.dp,
                    modifier = Modifier.size(136.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_paprgo_mark),
                        contentDescription = "${BrandConfig.BRAND_NAME} Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .padding(4.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = NavyPrimary)) {
                        append("Papr")
                    }
                    withStyle(SpanStyle(color = ActionOrange)) {
                        append("Go")
                    }
                },
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                modifier = Modifier
                    .offset { IntOffset(0, titleOffsetY.value.roundToInt()) }
                    .alpha(titleAlpha.value)
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Print before you arrive",
                style = MaterialTheme.typography.titleSmall.copy(
                    letterSpacing = 0.3.sp
                ),
                color = TextSecondary,
                modifier = Modifier
                    .offset { IntOffset(0, taglineOffsetY.value.roundToInt()) }
                    .alpha(taglineAlpha.value)
            )
        }

        // Bottom 3-second progress bar & region caption
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 40.dp)
                .alpha(taglineAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(150.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(BorderSubtle)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.value.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(NavyPrimary, ActionOrange)
                            )
                        )
                )
            }

            Text(
                text = BrandConfig.PILOT_REGION,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}
