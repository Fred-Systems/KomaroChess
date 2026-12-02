package com.fredsystems.komarochess.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.audio.CommentatorCatalog
import com.fredsystems.komarochess.ui.theme.CommentatorArt
import com.fredsystems.komarochess.ui.theme.CommentatorAvatar
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashScreen(onFinish: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2100)
        onFinish()
    }
    val infinite = rememberInfiniteTransition(label = "splash")
    val rotation by infinite.animateFloat(0f, 360f,
        infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing)), label = "rotation")
    val pulse by infinite.animateFloat(0.86f, 1.14f,
        infiniteRepeatable(tween(1600), repeatMode = RepeatMode.Reverse), label = "pulse")
    val glow by infinite.animateFloat(0.35f, 0.75f,
        infiniteRepeatable(tween(2200), repeatMode = RepeatMode.Reverse), label = "glow")
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = Modifier.fillMaxSize().clickable { onFinish() },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = glow * 0.35f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
        )
        Canvas(Modifier.size(320.dp)) {
            val c = Offset(size.width / 2, size.height / 2)
            for (ring in 0..3) {
                val r = size.minDimension * (0.18f + ring * 0.09f)
                drawCircle(
                    color = primary.copy(alpha = 0.28f - ring * 0.05f),
                    radius = r,
                    center = c,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
                )
            }
            for (i in 0..7) {
                val angle = Math.toRadians((rotation + i * 45f).toDouble())
                val radius = size.minDimension * 0.42f
                drawCircle(
                    color = secondary.copy(alpha = 0.7f),
                    radius = 5f,
                    center = Offset(c.x + radius * cos(angle).toFloat(), c.y + radius * sin(angle).toFloat())
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
            Text(
                "KomaroChess",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.graphicsLayer(scaleX = pulse, scaleY = pulse)
            )
            Text("by Fred-Systems", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(38.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                CommentatorCatalog.definitions.forEachIndexed { index, def ->
                    val alpha by infinite.animateFloat(0.25f, 1f,
                        infiniteRepeatable(tween(700, delayMillis = index * 120), RepeatMode.Reverse),
                        label = "avatar$index")
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.alpha(alpha)
                    ) {
                        CommentatorAvatar(def.id, 54.dp, assetImage = CommentatorArt.imageAsset(def.id))
                        Spacer(Modifier.height(6.dp))
                        Text(def.name.split(' ').last(), fontSize = 10.sp, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(38.dp))
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            Spacer(Modifier.height(10.dp))
            Text("Tap to skip", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
