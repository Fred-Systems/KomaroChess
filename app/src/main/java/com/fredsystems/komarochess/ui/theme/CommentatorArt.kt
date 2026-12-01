package com.fredsystems.komarochess.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

data class AvatarStyle(val start: Color, val end: Color, val initials: String)

object CommentatorArt {
    private val styles = mapOf(
        "dmitri" to AvatarStyle(Color(0xFF7B4DFF), Color(0xFF2E1A5E), "DK"),
        "maurice" to AvatarStyle(Color(0xFFF2A93B), Color(0xFF7A3E12), "MA"),
        "yasser" to AvatarStyle(Color(0xFF2EC4B6), Color(0xFF124E59), "YS"),
        "zugaddict" to AvatarStyle(Color(0xFFF26D8B), Color(0xFF6B1E3E), "JC")
    )

    fun style(id: String): AvatarStyle =
        styles[id] ?: AvatarStyle(Color(0xFF9C7CFF), Color(0xFF3B2A72), id.take(2).uppercase())

    fun imageAsset(id: String): String? = when (id) {
        "dmitri" -> "images/komarov.jpg"
        "maurice" -> "images/ashley.jpg"
        "yasser" -> "images/seirawan.jpg"
        else -> null
    }
}

@Composable
fun CommentatorAvatar(
    id: String,
    size: Dp,
    modifier: Modifier = Modifier,
    imagePath: String? = null,
    assetImage: String? = null,
    context: android.content.Context = androidx.compose.ui.platform.LocalContext.current
) {
    val style = CommentatorArt.style(id)
    val bitmap = remember(imagePath, assetImage) {
        runCatching {
            val b = if (imagePath != null && File(imagePath).exists()) {
                BitmapFactory.decodeFile(imagePath)
            } else if (assetImage != null) {
                context.assets.open(assetImage).use { BitmapFactory.decodeStream(it) }
            } else null
            b?.asImageBitmap()
        }.getOrNull()
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(style.start, style.end)))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.size(size).clip(CircleShape)
            )
        } else {
            Text(style.initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.36f).sp)
        }
    }
}
