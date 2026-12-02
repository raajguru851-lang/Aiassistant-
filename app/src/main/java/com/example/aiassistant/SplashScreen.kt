package com.example.aiassistant

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val grow = remember { Animatable(0.3f) }
    val fade = remember { Animatable(0f) }
    val inf = rememberInfiniteTransition(label = "splash")
    val pulse by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "pulse")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(5000, easing = LinearEasing)), label = "spin")

    LaunchedEffect(Unit) {
        launch { grow.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 90f)) }
        launch { fade.animateTo(1f, tween(1000)) }
        delay(2800)
        onFinished()
    }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF0A0A18), Color(0xFF1C1040), Color(0xFF0A0A18)))
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    for (i in 0..2) {
                        val p = (pulse + i / 3f) % 1f
                        drawCircle(
                            color = Color(0xFF7C4DFF).copy(alpha = (1f - p) * 0.55f),
                            radius = size.minDimension / 2f * (0.45f + 0.55f * p),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                    rotate(spin, center) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(Color(0xFF00E5FF), Color(0xFF7C4DFF), Color(0xFFFF4081), Color(0xFF00E5FF)),
                                center
                            ),
                            radius = size.minDimension * 0.30f,
                            style = Stroke(width = 6.dp.toPx())
                        )
                    }
                }
                Box(
                    Modifier.size(100.dp).scale(grow.value).background(
                        Brush.radialGradient(listOf(Color(0xFFD1C4E9), Color(0xFF7C4DFF), Color(0xFF304FFE))),
                        CircleShape
                    )
                )
            }
            Spacer(Modifier.height(28.dp))
            Text("AI Assistant", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.alpha(fade.value))
            Spacer(Modifier.height(6.dp))
            Text("Tumhara apna smart dost", color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp,
                modifier = Modifier.alpha(fade.value))
        }
    }
}
