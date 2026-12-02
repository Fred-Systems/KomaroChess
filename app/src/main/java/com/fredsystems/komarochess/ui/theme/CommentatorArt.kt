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

    val credits = mapOf(
        "dmitri" to ("Giuseppe Gabelli · CC BY-SA 4.0" to "https://commons.wikimedia.org/wiki/File:Komarov_Dimitri_TDC_46.jpg"),
        "maurice" to ("Jennifer Huemmer · CC BY-SA 4.0" to "https://commons.wikimedia.org/wiki/File:Maurice_Ashley_playing_chess.jpg"),
        "yasser" to ("Fernando Pereira / Anefo · CC0" to "https://commons.wikimedia.org/wiki/File:Yasser_Seirawan_1980.jpg"),
        "morphy" to ("Public domain" to "https://commons.wikimedia.org/wiki/File:Paul_Morphy_1859_photo_portrait.jpg"),
        "capablanca" to ("Agence Rol · Public domain" to "https://commons.wikimedia.org/wiki/File:Jos%C3%A9_Ra%C3%BAl_Capablanca_1921.jpg"),
        "lasker" to ("Frank Eugene · Public domain" to "https://commons.wikimedia.org/wiki/File:Frank_Eugene_Smith_-_Bildnis_Schachweltmeister_Dr._Emanuel_Lasker.jpg"),
        "tal" to ("Gerhard Hund · CC BY-SA 3.0" to "https://commons.wikimedia.org/wiki/File:Mikhail_Tal_1961_Oberhausen.jpg"),
        "carlsen" to ("Lennart Ootes · CC BY-SA 4.0" to "https://commons.wikimedia.org/wiki/File:FIDE_World_FR_Chess_Championship_2019_-_Magnus_Carlsen_(cropped1).jpg"),
        "kasparov" to ("Comet Photo AG / ETH Zürich · CC BY-SA 3.0" to "https://commons.wikimedia.org/wiki/File:Garry_Kasparov_-_1987_-_cropped.jpg"),
        "default" to ("Original KomaroChess artwork" to "Generated for KomaroChess"),
        "maximum" to ("Original KomaroChess artwork" to "Generated for KomaroChess")
    )

    fun gallery(id: String): List<Pair<String, Pair<String, String>>> {
        val base = imageAsset(id) ?: return emptyList()
        val credit = credits[id] ?: ("Original artwork" to "On this device")
        return listOf(base to credit) + listOf(2, 3).mapNotNull { n ->
            val alt = "images/gallery_${id}_$n.jpg"
            if (base.contains("robot")) null else alt to ("Variation of " + credit.first to credit.second)
        }
    }

    fun imageAsset(id: String): String? = when (id) {
        "default" -> "images/robot_balanced.png"
        "maximum" -> "images/robot_maximum.png"
        "dmitri" -> "images/komarov.jpg"
        "maurice" -> "images/ashley.jpg"
        "yasser" -> "images/seirawan.jpg"
        "morphy" -> "images/morphy.jpg"
        "capablanca" -> "images/capablanca.jpg"
        "lasker" -> "images/lasker.jpg"
        "tal" -> "images/tal.jpg"
        "carlsen" -> "images/carlsen.jpg"
        "kasparov" -> "images/kasparov.jpg"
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
