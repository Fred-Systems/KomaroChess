package com.fredsystems.komarochess.ui.play

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.LastPage
import androidx.compose.material.icons.filled.NavigateBefore
import androidx.compose.material.icons.filled.NavigateNext
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.audio.CommentaryStatus
import com.fredsystems.komarochess.chess.BoardThemes
import com.fredsystems.komarochess.chess.ChessBoard
import com.fredsystems.komarochess.data.AppSettings
import com.fredsystems.komarochess.data.CommentaryMode
import com.fredsystems.komarochess.viewmodel.GameViewModel

@Composable
fun PlayScreen(
    vm: GameViewModel,
    settings: AppSettings,
    commentary: CommentaryStatus,
    onNewGame: () -> Unit,
    onEnginePicker: () -> Unit,
    onLevels: () -> Unit,
    onLog: () -> Unit,
    onSave: () -> Unit,
    onLoad: () -> Unit,
    onPersona: () -> Unit,
    onToggleBook: () -> Unit,
    onMatch: () -> Unit,
    onAnalysis: () -> Unit,
    onMainLine: () -> Unit,
    onSaveAnalysis: () -> Unit,
    onFriend: () -> Unit,
    onClock: () -> Unit
) {
    val state = vm.boardState.value
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (settings.playerColor == "white") "You · White" else "You · Black",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AssistChip(
                    onClick = onEnginePicker,
                    label = { Text(engineName(settings.selectedEngine), fontSize = 11.sp) },
                    modifier = Modifier.height(30.dp),
                    colors = AssistChipDefaults.assistChipColors()
                )
                AssistChip(
                    onClick = {},
                    enabled = false,
                    leadingIcon = {
                        Icon(
                            if (settings.commentaryEnabled && settings.commentaryMode != CommentaryMode.SILENT)
                                Icons.Filled.Mic else Icons.Filled.MicOff,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    label = { Text(if (commentary.text == "Speaking") "On" else "Off", fontSize = 11.sp) },
                    modifier = Modifier.height(30.dp)
                )
                AssistChip(
                    onClick = onToggleBook,
                    leadingIcon = { Icon(Icons.Filled.Book, null, Modifier.size(14.dp)) },
                    label = { Text(if (settings.openingBookEnabled) "Book" else "No book", fontSize = 11.sp) },
                    modifier = Modifier.height(30.dp)
                )
            }
        }
        if (settings.clockEnabled) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatClock(vm.whiteTimeMs.longValue), fontSize = 13.sp,
                    color = if (state.sideToMove == com.fredsystems.komarochess.chess.PieceColor.WHITE)
                        MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatClock(vm.blackTimeMs.longValue), fontSize = 13.sp,
                    color = if (state.sideToMove == com.fredsystems.komarochess.chess.PieceColor.BLACK)
                        MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(4.dp))
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopStart) {
            val size = maxOf(200.dp, minOf(maxWidth - (if (vm.evalEnabled.value) 54.dp else 8.dp), 460.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (vm.evalEnabled.value) EvaluationBar(vm.evaluation.intValue, state.sideToMove, size)
                ChessBoard(
                    board = state,
                    onSquareClick = { vm.onSquareClick(it) },
                    modifier = Modifier.width(size).height(size),
                    pieceSet = settings.pieceSet,
                    boardTheme = BoardThemes.byId(settings.boardTheme),
                    flipped = settings.flipped,
                    arrows = vm.analysisArrows.value
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallAction(Icons.Filled.FirstPage, "Start") { vm.goToStart() }
            SmallAction(Icons.Filled.NavigateBefore, "Back") { vm.goBack() }
            SmallAction(Icons.Filled.NavigateNext, "Forward") { vm.goForward() }
            SmallAction(Icons.Filled.LastPage, "End") { vm.goToEnd() }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(onClick = { vm.setEvalEnabled(!vm.evalEnabled.value) }, modifier = Modifier.weight(1f),
                contentPadding = ButtonDefaults.TextButtonContentPadding) {
                Icon(Icons.Filled.Assessment, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Eval", fontSize = 12.sp)
            }
            FilledTonalButton(onClick = { vm.setAnalysisEnabled(!vm.analysisEnabled.value) }, modifier = Modifier.weight(1f),
                contentPadding = ButtonDefaults.TextButtonContentPadding) {
                Icon(Icons.Filled.Book, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Lines", fontSize = 12.sp)
            }
        }
        if (vm.analysisEnabled.value) {
            Card(modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))) {
                Column(Modifier.padding(8.dp)) {
                    if (vm.analysisLines.value.isEmpty()) Text("Analysing…", fontSize = 11.sp)
                    vm.analysisLines.value.forEach { line ->
                        val parts = line.split('|')
                        val score = parts.getOrNull(1).orEmpty()
                        val san = parts.getOrNull(2).orEmpty()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("$score  $san", Modifier.weight(1f), fontSize = 10.sp, maxLines = 2)
                            TextButton(onClick = {
                                parts.getOrNull(0).orEmpty().split(' ').firstOrNull()?.let { vm.playUci(it) }
                            }) {
                                Text("Play", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = state.statusText,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        if (vm.engineError.value != null) {
            Text(
                text = vm.engineError.value!!,
                color = MaterialTheme.colorScheme.error,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(4.dp))

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), MaterialTheme.shapes.small)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(vm.sanList) { i, san ->
                Text(
                    text = "${i / 2 + 1}${if (i % 2 == 0) "." else "…"} $san",
                    fontSize = 12.sp,
                    color = if (i == vm.sanList.lastIndex) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (i == vm.sanList.lastIndex) FontWeight.Bold else FontWeight.Normal
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallAction(Icons.Filled.Undo, "Undo") { vm.undo() }
            SmallAction(Icons.Filled.Redo, "Redo") { vm.redo() }
            SmallAction(Icons.Filled.Flip, "Flip") { vm.flipBoard() }
            SmallAction(Icons.Filled.Casino, "Engine move") { vm.forceEngineMove() }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallAction(Icons.Filled.List, "Log") { onLog() }
            SmallAction(Icons.Filled.Save, "Save") { onSave() }
            SmallAction(Icons.Filled.Restore, "Load") { onLoad() }
            SmallAction(Icons.Filled.Person, "Style") { onPersona() }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onNewGame,
                modifier = Modifier.weight(1f),
                contentPadding = ButtonDefaults.TextButtonContentPadding
            ) {
                Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New game", fontSize = 12.sp)
            }
            FilledTonalButton(
                onClick = onLevels,
                modifier = Modifier.weight(1f),
                contentPadding = ButtonDefaults.TextButtonContentPadding
            ) {
                Icon(Icons.Filled.EmojiEvents, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Level", fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        FilledTonalButton(onClick = onClock, modifier = Modifier.fillMaxWidth(),
            contentPadding = ButtonDefaults.TextButtonContentPadding) {
            Text(if (settings.clockEnabled) "Clock: on — configure" else "Turn on chess clock", fontSize = 12.sp)
        }
        FilledTonalButton(onClick = { if (vm.vsFriend.value) vm.stopFriendGame() else onFriend() },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = ButtonDefaults.TextButtonContentPadding) {
            Text(if (vm.vsFriend.value) "Stop friend game" else "Play a friend", fontSize = 12.sp)
        }
        FilledTonalButton(onClick = onMatch, modifier = Modifier.fillMaxWidth(),
            contentPadding = ButtonDefaults.TextButtonContentPadding) {
            Icon(Icons.Filled.SportsEsports, null, Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (vm.matchConfig.value != null) "Match running — configure / stop" else "Set up engine match", fontSize = 12.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onAnalysis, modifier = Modifier.weight(1f),
                contentPadding = ButtonDefaults.TextButtonContentPadding) {
                Text(if (vm.analysisMode.value) "Leave analysis" else "Analyze", fontSize = 12.sp)
            }
            FilledTonalButton(onClick = onMainLine, modifier = Modifier.weight(1f),
                enabled = vm.analysisMode.value,
                contentPadding = ButtonDefaults.TextButtonContentPadding) {
                Text("Main line", fontSize = 12.sp)
            }
            FilledTonalButton(onClick = onSaveAnalysis, modifier = Modifier.weight(1f),
                enabled = vm.analysisMode.value,
                contentPadding = ButtonDefaults.TextButtonContentPadding) {
                Text("Save", fontSize = 12.sp)
            }
        }
        if (vm.analysisMode.value && vm.analysisBranches.isNotEmpty()) {
            Text("Branches: ${vm.analysisBranches.joinToString("; ")}", fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(6.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.Book, null, Modifier.size(14.dp))
                Text(
                    "Book ${if (settings.openingBookEnabled) "on" else "off"}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(Icons.Filled.PlayArrow, null, Modifier.size(14.dp))
                Text(
                    if (vm.engineThinking.value) "Engine thinking…" else "Ready",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun formatClock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "${total / 60}:${"%02d".format(total % 60)}"
}

@Composable
private fun EvaluationBar(score: Int, side: com.fredsystems.komarochess.chess.PieceColor, height: androidx.compose.ui.unit.Dp) {
    val whiteScore = if (side == com.fredsystems.komarochess.chess.PieceColor.BLACK) -score else score
    val whiteShare = (1f / (1f + Math.exp(-whiteScore.coerceIn(-800, 800) / 300.0))).toFloat()
    Column(Modifier.width(12.dp).height(height).background(MaterialTheme.colorScheme.surfaceVariant)) {
        Box(Modifier.fillMaxWidth().height(height * (1f - whiteShare)).background(Color(0xFF1A1626)))
        Box(Modifier.fillMaxWidth().height(height * whiteShare).background(Color(0xFFF2EEE8)))
    }
}

@Composable
private fun SmallAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
            Icon(icon, label, Modifier.size(20.dp))
        }
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun engineName(id: String) = when (id) {
    "stockfish" -> "Stockfish"
    else -> "Aetheris Classic"
}
