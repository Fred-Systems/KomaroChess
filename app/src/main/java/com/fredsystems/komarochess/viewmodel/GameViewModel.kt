package com.fredsystems.komarochess.viewmodel

import android.app.Application
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fredsystems.komarochess.audio.MoveContext
import com.fredsystems.komarochess.audio.CommentaryLogEntry
import com.fredsystems.komarochess.audio.CommentaryLogStore
import kotlinx.coroutines.flow.MutableStateFlow
import com.fredsystems.komarochess.book.OpeningBook
import com.fredsystems.komarochess.chess.BoardState
import com.fredsystems.komarochess.chess.Piece as UiPiece
import com.fredsystems.komarochess.chess.PieceColor
import com.fredsystems.komarochess.chess.PieceType
import com.fredsystems.komarochess.chess.SanGenerator
import com.fredsystems.komarochess.chess.BoardArrow
import androidx.compose.ui.graphics.Color
import com.fredsystems.komarochess.data.AppSettings
import com.fredsystems.komarochess.data.LibraryRepository
import com.fredsystems.komarochess.data.SettingsRepository
import com.fredsystems.komarochess.engine.AetherisEngine
import com.fredsystems.komarochess.engine.StockfishEngine
import com.fredsystems.komarochess.engine.StockfishLevel
import com.fredsystems.komarochess.engine.Personalities
import com.fredsystems.komarochess.engine.MatchConfig
import com.fredsystems.komarochess.engine.MatchSideConfig
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.Side
import com.github.bhlangonijr.chesslib.Square
import com.github.bhlangonijr.chesslib.move.Move
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class GameViewModel(
    app: Application,
    val settingsRepo: SettingsRepository,
    val libraryRepo: LibraryRepository,
    private val onMoveEvent: (MoveContext) -> Unit,
    private val onSound: (String) -> Unit,
    private val isCommentaryPlaying: () -> Boolean = { false }
) : AndroidViewModel(app) {
    private var board = Board()
    private val positions = mutableListOf(board.fen)
    val moveList = mutableStateListOf<String>()
    val sanList = mutableStateListOf<String>()
    val historyIndex = mutableIntStateOf(0)

    val boardState = mutableStateOf(toUi(board))
    val settings = mutableStateOf(AppSettings())
    val engineThinking = mutableStateOf(false)
    val engineError = mutableStateOf<String?>(null)
    val promotionRequest = mutableStateOf<Pair<Int, Int>?>(null)
    val lastBookMove = mutableStateOf(false)
    val evaluation = mutableIntStateOf(0)
    val gameResult = mutableStateOf<String?>(null)
    val moveNumber = mutableIntStateOf(0)
    val sessionLog = mutableStateOf<List<CommentaryLogEntry>>(emptyList())
    val commentaryRequest = MutableStateFlow<Pair<Long, CommentaryLogEntry>?>(null)
    val loadedCommentary = mutableStateOf<List<CommentaryLogEntry>>(emptyList())
    val analysisLines = mutableStateOf<List<String>>(emptyList())
    val analysisArrows = mutableStateOf<List<BoardArrow>>(emptyList())
    val matchConfig = mutableStateOf<MatchConfig?>(null)
    val vsFriend = mutableStateOf(false)
    val whiteTimeMs = mutableLongStateOf(300_000L)
    val blackTimeMs = mutableLongStateOf(300_000L)
    val analysisEnabled = mutableStateOf(false)
    val evalEnabled = mutableStateOf(false)
    private var clockJob: Job? = null
    private var clockDelayUntil = 0L
    private var analysisJob: Job? = null
    private var evalJob: Job? = null
    val analysisMode = mutableStateOf(false)
    val analysisBranches = mutableStateListOf<String>()
    private val mainLine = mutableListOf<String>()

    private var generation = 0
    private var searchJob: Job? = null
    private var book: OpeningBook? = null
    private val stockfish = StockfishEngine(app)
    private val recentBookMoves = mutableListOf<String>()
    private var lastSettingsEngine = "aetheris_classic"

    init {
        viewModelScope.launch {
            settingsRepo.settings.collect { s ->
                val changed = s.selectedEngine != lastSettingsEngine
                settings.value = s
                lastSettingsEngine = s.selectedEngine
                if (changed) {
                    stopEngine()
                    maybeEngineMove()
                }
                if (s.clockEnabled && clockJob == null) startClock()
                if (!s.clockEnabled) stopClock()
            }
        }
        viewModelScope.launch(Dispatchers.Default) {
            book = runCatching { OpeningBook(getApplication()) }.getOrNull()
        }
    }

    fun newGame(colorChoice: String = settings.value.playerColor) {
        stopEngine()
        board = Board()
        positions.clear(); positions += board.fen
        moveList.clear(); sanList.clear()
        historyIndex.intValue = 0
        recentBookMoves.clear()
        gameResult.value = null
        engineError.value = null
        lastBookMove.value = false
        if (settings.value.clockEnabled) startClock()
        viewModelScope.launch {
            settingsRepo.update { it.copy(playerColor = colorChoice, flipped = colorChoice == "black") }
        }
        viewModelScope.launch {
            val s = settingsRepo.settings.first()
            settings.value = s.copy(playerColor = colorChoice, flipped = colorChoice == "black")
            boardState.value = toUi(board).copy(sideToMove = if (colorChoice == "white") PieceColor.WHITE else PieceColor.BLACK)
            maybeEngineMove()
        }
    }

    fun flipBoard() {
        viewModelScope.launch { settingsRepo.update { it.copy(flipped = !it.flipped) } }
    }

    fun onSquareClick(index: Int) {
        if (matchConfig.value != null) return
        if (boardState.value.gameOver || (historyIndex.intValue != moveList.size && !analysisMode.value)) return
        val selected = boardState.value.selectedSquare
        if (selected == null) {
            val piece = board.getPiece(Square.values()[index])
            val expected = if (board.sideToMove == Side.WHITE) PieceColor.WHITE else PieceColor.BLACK
            if (piece != Piece.NONE && colorOf(piece) == expected) selectSquare(index)
        } else if (selected == index) {
            boardState.value = boardState.value.copy(selectedSquare = null, legalTargets = emptySet())
        } else {
            val target = Square.values()[index]
            val candidates = board.legalMoves().filter {
                it.from == Square.values()[selected] && it.to == target
            }
            when {
                candidates.isEmpty() -> {
                    val piece = board.getPiece(target)
                    val expected = if (board.sideToMove == Side.WHITE) PieceColor.WHITE else PieceColor.BLACK
                    if (piece != Piece.NONE && colorOf(piece) == expected) selectSquare(index)
                    else boardState.value = boardState.value.copy(selectedSquare = null, legalTargets = emptySet())
                }
                candidates.size > 1 && candidates.any { it.promotion != Piece.NONE } -> {
                    promotionRequest.value = selected to index
                }
                else -> makeMove(candidates.first())
            }
        }
    }

    private fun selectSquare(index: Int) {
        val targets = board.legalMoves().filter { it.from == Square.values()[index] }.map { it.to.ordinal }.toSet()
        boardState.value = boardState.value.copy(selectedSquare = index, legalTargets = targets)
    }

    fun choosePromotion(type: PieceType) {
        val request = promotionRequest.value ?: return
        promotionRequest.value = null
        val piece = when (type) {
            PieceType.QUEEN -> Piece.WHITE_QUEEN
            PieceType.ROOK -> Piece.WHITE_ROOK
            PieceType.BISHOP -> Piece.WHITE_BISHOP
            PieceType.KNIGHT -> Piece.WHITE_KNIGHT
            else -> Piece.WHITE_QUEEN
        }.let { if (board.sideToMove == Side.BLACK) pieceOfBlack(it) else it }
        val move = board.legalMoves().firstOrNull {
            it.from == Square.values()[request.first] && it.to == Square.values()[request.second] && it.promotion == piece
        } ?: return
        makeMove(move)
    }

    fun cancelPromotion() { promotionRequest.value = null }

    private fun pieceOfBlack(piece: Piece) = when (piece) {
        Piece.WHITE_QUEEN -> Piece.BLACK_QUEEN
        Piece.WHITE_ROOK -> Piece.BLACK_ROOK
        Piece.WHITE_BISHOP -> Piece.BLACK_BISHOP
        Piece.WHITE_KNIGHT -> Piece.BLACK_KNIGHT
        else -> piece
    }

    private fun makeMove(move: Move) {
        val fenBefore = board.fen
        val movedSide = board.sideToMove
        val san = SanGenerator.generate(board, move)
        val from = move.from.ordinal
        val to = move.to.ordinal
        val pawnMove = board.getPiece(move.from) == Piece.WHITE_PAWN || board.getPiece(move.from) == Piece.BLACK_PAWN
        val isCapture = board.getPiece(move.to) != Piece.NONE ||
            (pawnMove && move.from.file != move.to.file && board.getEnPassant() == move.to)
        val isCastle = board.getPiece(move.from) == Piece.WHITE_KING || board.getPiece(move.from) == Piece.BLACK_KING
        val castle = isCastle && kotlin.math.abs(from - to) == 2
        val isPromotion = move.promotion != Piece.NONE
        if (!board.doMove(move)) return

        if (analysisMode.value && moveList.size > historyIndex.intValue) {
            val discarded = moveList.drop(historyIndex.intValue)
            analysisBranches.add("${historyIndex.intValue}|${discarded.joinToString(" ")}")
        }
        while (moveList.size > historyIndex.intValue) {
            moveList.removeAt(moveList.lastIndex)
            sanList.removeAt(sanList.lastIndex)
            positions.removeAt(positions.lastIndex)
        }
        val uci = move.toString().lowercase(Locale.ROOT)
        moveList += uci
        sanList += san
        positions += board.fen
        historyIndex.intValue = moveList.size
        moveNumber.intValue += 1

        val isCheck = board.isKingAttacked()
        val isMate = board.isMated()
        val draw = board.isDraw() || board.isStaleMate()
        boardState.value = toUi(board).copy(
            lastMoveFrom = from, lastMoveTo = to, moveNumber = moveNumber.intValue
        )

        val sound = when {
            isMate || isCheck -> "check"
            isCapture -> "capture"
            else -> "move"
        }
        onSound(sound)

        val s = settings.value
        if (s.clockEnabled) {
            val target = if (movedSide == Side.WHITE) whiteTimeMs else blackTimeMs
            target.longValue += s.clockIncrementSeconds * 1000L
            if (s.clockTimePerMoveSeconds > 0) target.longValue = s.clockTimePerMoveSeconds * 1000L
            clockDelayUntil = System.currentTimeMillis() + s.clockDelaySeconds * 1000L
        }
        if (vsFriend.value) {
            val flip = board.sideToMove == Side.BLACK
            viewModelScope.launch { settingsRepo.update { it.copy(flipped = flip) } }
        }

        val ctx = MoveContext(
            san = san,
            uci = uci,
            isCapture = isCapture,
            isCheck = isCheck,
            isCheckmate = isMate,
            isCastle = castle,
            isPromotion = isPromotion,
            isGameStart = moveList.size == 1,
            isGameEnd = isMate || draw,
            endState = if (isMate) "checkmate" else if (board.isStaleMate()) "stalemate" else if (draw) "draw" else "",
            isOpening = moveList.size <= 12,
            ply = moveList.size,
            fenBefore = fenBefore,
            fenAfter = board.fen
        )
        onMoveEvent(ctx)

        if (isMate || draw) {
            gameResult.value = if (isMate) "Checkmate — ${if (board.sideToMove == Side.WHITE) "Black" else "White"} wins"
            else if (board.isStaleMate()) "Stalemate" else "Draw"
            viewModelScope.launch {
                libraryRepo.saveGame(pgn(), moveList.joinToString(" "), gameResult.value ?: "Draw")
            }
        } else {
            maybeEngineMove()
        }
        refreshEvaluation()
    }

    private fun goTo(index: Int, playCommentary: Boolean = true) {
        stopEngine()
        val target = index.coerceIn(0, positions.lastIndex)
        board.loadFromFen(positions[target])
        historyIndex.intValue = target
        boardState.value = toUi(board).copy(moveNumber = target)
        gameResult.value = null
        refreshEvaluation()
        if (playCommentary && target > 0) {
            sessionLog.value.firstOrNull { it.ply == target }?.let {
                commentaryRequest.value = System.currentTimeMillis() to it
            }
        }
    }

    fun undo() = goTo(historyIndex.intValue - 2)

    fun redo() {
        val step = 2
        goTo(historyIndex.intValue + step)
    }

    fun goToStart() = goTo(0)
    fun goToEnd() = goTo(moveList.size)
    fun goBack() = goTo(historyIndex.intValue - 1)
    fun goForward() = goTo(historyIndex.intValue + 1)

    private fun maybeEngineMove() {
        if (boardState.value.gameOver || historyIndex.intValue != moveList.size) return
        if (vsFriend.value) return
        val match = matchConfig.value
        if (match != null) {
            viewModelScope.launch {
                val deadline = System.currentTimeMillis() + 20_000L
                while (isCommentaryPlaying() && System.currentTimeMillis() < deadline) {
                    kotlinx.coroutines.delay(120)
                }
                if (matchConfig.value != null && !boardState.value.gameOver) startEngineSearch()
            }
            return
        }
        val s = settings.value
        val engineSide = if (s.playerColor == "white") Side.BLACK else Side.WHITE
        if (board.sideToMove == engineSide) startEngineSearch()
    }

    fun startMatch(config: MatchConfig) {
        matchConfig.value = config
        newGame("white")
    }

    fun stopMatch() {
        matchConfig.value = null
        stopEngine()
    }

    fun startFriendGame() {
        matchConfig.value = null
        vsFriend.value = true
        newGame("white")
    }

    fun stopFriendGame() {
        vsFriend.value = false
    }

    fun forceEngineMove() = startEngineSearch()

    fun stopEngine() {
        generation++
        searchJob?.cancel()
        searchJob = null
        engineThinking.value = false
        stockfish.stop()
    }

    private fun startEngineSearch() {
        val token = ++generation
        engineThinking.value = true
        engineError.value = null
        val s = settings.value
        searchJob = viewModelScope.launch(Dispatchers.Default) {
            try {
                val fen = board.fen
                val legal = board.legalMoves().map { it.toString().lowercase(Locale.ROOT) }
                var uci: String? = null
                if (s.openingBookEnabled) {
                    uci = book?.choose(fen, legal, recentBookMoves, s.bookVariety, s.bookRandomness)
                    if (uci != null) recentBookMoves += uci
                }
                lastBookMove.value = uci != null
                if (uci == null) {
                    val match = matchConfig.value
                    val side: MatchSideConfig? = when {
                        match != null && board.sideToMove == Side.WHITE -> match.white
                        match != null && board.sideToMove == Side.BLACK -> match.black
                        else -> null
                    }
                    val personaId = side?.personalityId ?: s.personalityId
                    val engineId = side?.engine ?: s.selectedEngine
                    val level = side?.level ?: s.stockfishLevel
                    val persona = Personalities.byId(personaId)
                    uci = if (engineId == "stockfish") {
                        val sfLevel = if (persona.stockfishLevel > 0) persona.stockfishLevel else level
                        stockfish.bestMove(fen, StockfishLevel.of(sfLevel))
                    } else {
                        AetherisEngine.bestMove(fen, 6, 900, persona.params)
                    }
                }
                val move = legalMove(uci, legal) ?: error("Engine returned an illegal move: $uci")
                withContext(Dispatchers.Main) {
                    if (generation == token) {
                        engineThinking.value = false
                        makeMove(move)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (generation == token) {
                        engineThinking.value = false
                        engineError.value = e.message ?: "Engine unavailable"
                    }
                }
            }
        }
    }

    private fun legalMove(uci: String, legal: List<String>): Move? {
        val match = legal.firstOrNull { it.equals(uci, ignoreCase = true) } ?: return null
        val from = Square.valueOf(match.substring(0, 2).uppercase(Locale.ROOT))
        val to = Square.valueOf(match.substring(2, 4).uppercase(Locale.ROOT))
        val promo = if (match.length > 4) when (match[4].lowercaseChar()) {
            'q' -> Piece.WHITE_QUEEN
            'r' -> Piece.WHITE_ROOK
            'b' -> Piece.WHITE_BISHOP
            'n' -> Piece.WHITE_KNIGHT
            else -> Piece.WHITE_QUEEN
        }.let { if (board.sideToMove == Side.BLACK) pieceOfBlack(it) else it } else Piece.NONE
        return board.legalMoves().firstOrNull {
            it.from == from && it.to == to && it.promotion == promo
        }
    }

    private fun refreshEvaluation() {
        viewModelScope.launch(Dispatchers.Default) {
            val score = runCatching { AetherisEngine.evaluate(board.fen) }.getOrDefault(0)
            withContext(Dispatchers.Main) { evaluation.intValue = score }
        }
    }

    fun pgn(): String {
        val sb = StringBuilder()
        sanList.forEachIndexed { i, san ->
            if (i % 2 == 0) sb.append("${i / 2 + 1}. ")
            sb.append(san).append(' ')
        }
        return sb.toString().trim()
    }

    private fun colorOf(piece: Piece): PieceColor =
        if (piece.name.startsWith("WHITE")) PieceColor.WHITE else PieceColor.BLACK

    private fun toUi(b: Board): BoardState {
        val map = mutableMapOf<Int, UiPiece>()
        b.boardToArray().forEachIndexed { i, piece ->
            if (piece != Piece.NONE) {
                val color = if (piece.name.startsWith("WHITE")) PieceColor.WHITE else PieceColor.BLACK
                val type = when {
                    piece.name.contains("PAWN") -> PieceType.PAWN
                    piece.name.contains("KNIGHT") -> PieceType.KNIGHT
                    piece.name.contains("BISHOP") -> PieceType.BISHOP
                    piece.name.contains("ROOK") -> PieceType.ROOK
                    piece.name.contains("QUEEN") -> PieceType.QUEEN
                    else -> PieceType.KING
                }
                map[i] = UiPiece(type, color)
            }
        }
        val checkSquare = if (b.isKingAttacked()) b.getKingSquare(b.sideToMove).ordinal else null
        val over = b.isMated() || b.isDraw() || b.isStaleMate()
        val text = when {
            b.isMated() -> "Checkmate — ${if (b.sideToMove == Side.WHITE) "Black" else "White"} wins"
            b.isStaleMate() -> "Stalemate"
            b.isDraw() -> "Draw"
            b.isKingAttacked() -> "Check!"
            else -> "${if (b.sideToMove == Side.WHITE) "White" else "Black"} to move"
        }
        return BoardState(
            pieces = map,
            sideToMove = if (b.sideToMove == Side.WHITE) PieceColor.WHITE else PieceColor.BLACK,
            checkSquare = checkSquare,
            gameOver = over,
            statusText = text,
            selectedSquare = null,
            legalTargets = emptySet()
        )
    }

    private fun startClock() {
        clockJob?.cancel()
        val s = settings.value
        whiteTimeMs.longValue = s.clockInitialMinutes * 60_000L
        blackTimeMs.longValue = s.clockInitialMinutes * 60_000L
        clockDelayUntil = 0L
        clockJob = viewModelScope.launch(Dispatchers.Default) {
            var last = System.currentTimeMillis()
            while (true) {
                kotlinx.coroutines.delay(250)
                val now = System.currentTimeMillis()
                val delta = now - last
                last = now
                if (boardState.value.gameOver) break
                if (now < clockDelayUntil) continue
                if (board.sideToMove == Side.WHITE) whiteTimeMs.longValue -= delta else blackTimeMs.longValue -= delta
                withContext(Dispatchers.Main) {
                    if (whiteTimeMs.longValue <= 0L || blackTimeMs.longValue <= 0L) {
                        gameResult.value = if (whiteTimeMs.longValue <= 0L) "Black wins on time" else "White wins on time"
                        stopEngine()
                        clockJob?.cancel()
                    }
                }
            }
        }
    }

    private fun stopClock() {
        clockJob?.cancel()
        clockJob = null
    }

    fun setClockEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.update { it.copy(clockEnabled = enabled) } }
    }

    fun setAnalysisEnabled(enabled: Boolean) {
        analysisEnabled.value = enabled
        if (enabled) {
            analyze()
            if (analysisJob == null) analysisJob = viewModelScope.launch(Dispatchers.Default) {
                while (analysisEnabled.value) {
                    kotlinx.coroutines.delay(2000)
                    analyze()
                }
            }
        } else {
            analysisJob?.cancel(); analysisJob = null
            analysisLines.value = emptyList(); analysisArrows.value = emptyList()
        }
    }

    fun setEvalEnabled(enabled: Boolean) {
        evalEnabled.value = enabled
        if (enabled) {
            refreshEvaluation()
            if (evalJob == null) evalJob = viewModelScope.launch(Dispatchers.Default) {
                while (evalEnabled.value) {
                    kotlinx.coroutines.delay(1500)
                    refreshEvaluation()
                }
            }
        } else { evalJob?.cancel(); evalJob = null }
    }

    fun analyze() {
        viewModelScope.launch(Dispatchers.IO) {
            val raw = AetherisEngine.analysis(board.fen, 8, 1500, 3)
            val lines = raw.lineSequence().map { line ->
                val pv = line.substringBefore('|').trim()
                val cp = line.substringAfter('|').trim().toIntOrNull()
                val san = pvToSan(pv)
                "$pv|${formatCp(cp)}|$san"
            }.filter { it.substringBefore('|').isNotBlank() }.take(3).toList()
            val arrows = lines.mapNotNull { line ->
                val uci = line.substringBefore('|').trim().split(' ').firstOrNull()
                if (uci != null && uci.length >= 4) {
                    val from = com.github.bhlangonijr.chesslib.Square.valueOf(uci.substring(0, 2).uppercase()).ordinal
                    val to = com.github.bhlangonijr.chesslib.Square.valueOf(uci.substring(2, 4).uppercase()).ordinal
                    BoardArrow(from, to, Color(0xFFF2C14E))
                } else null
            }
            withContext(Dispatchers.Main) {
                analysisLines.value = lines
                analysisArrows.value = arrows
            }
        }
    }

    private fun formatCp(cp: Int?): String {
        if (cp == null) return ""
        val pawns = cp / 100.0
        return if (pawns >= 0) "+${"%.1f".format(pawns)}" else "%.1f".format(pawns)
    }

    private fun pvToSan(pv: String): String {
        val temp = Board()
        temp.loadFromFen(board.fen)
        return pv.split(' ').mapNotNull { uci ->
            if (uci.length < 4) return@mapNotNull null
            val from = com.github.bhlangonijr.chesslib.Square.valueOf(uci.substring(0, 2).uppercase())
            val to = com.github.bhlangonijr.chesslib.Square.valueOf(uci.substring(2, 4).uppercase())
            val promo = if (uci.length > 4) when (uci[4].lowercaseChar()) {
                'q' -> Piece.WHITE_QUEEN; 'r' -> Piece.WHITE_ROOK
                'b' -> Piece.WHITE_BISHOP; else -> Piece.WHITE_KNIGHT
            }.let { if (temp.sideToMove == Side.BLACK) pieceOfBlack(it) else it } else Piece.NONE
            val move = temp.legalMoves().firstOrNull {
                it.from == from && it.to == to && it.promotion == promo
            } ?: return@mapNotNull null
            val san = SanGenerator.generate(temp, move)
            if (!temp.doMove(move)) return@mapNotNull null
            san
        }.joinToString(" ")
    }

    fun playUci(uci: String) {
        val legal = board.legalMoves().map { it.toString().lowercase(Locale.ROOT) }
        legalMove(uci, legal)?.let { makeMove(it) }
    }

    fun saveGameNow() {
        val entries = sessionLog.value
        viewModelScope.launch(Dispatchers.IO) {
            val id = libraryRepo.saveGame(pgn(), moveList.joinToString(" "), "Saved in progress")
            CommentaryLogStore.save(getApplication(), id, entries)
        }
    }

    fun loadGameFrom(uciMoves: String, commentary: List<CommentaryLogEntry> = emptyList()) {
        loadedCommentary.value = commentary
        sessionLog.value = commentary
        stopEngine()
        board = Board()
        positions.clear(); positions += board.fen
        moveList.clear(); sanList.clear()
        recentBookMoves.clear()
        gameResult.value = null
        uciMoves.split(' ').map { it.trim().lowercase(Locale.ROOT) }.filter { it.length in 4..5 }
            .forEach { uci ->
                val legal = board.legalMoves().map { it.toString().lowercase(Locale.ROOT) }
                val move = legalMove(uci, legal) ?: return@forEach
                val san = SanGenerator.generate(board, move)
                if (board.doMove(move)) {
                    moveList += uci
                    sanList += san
                    positions += board.fen
                }
            }
        historyIndex.intValue = moveList.size
        moveNumber.intValue = moveList.size
        boardState.value = toUi(board).copy(moveNumber = moveList.size)
    }

    fun navigateTo(ply: Int, playCommentary: Boolean = true) = goTo(ply, playCommentary)

    fun enterAnalysis() {
        stopEngine()
        stopMatch()
        mainLine.clear()
        mainLine.addAll(moveList)
        analysisBranches.clear()
        analysisMode.value = true
    }

    fun exitAnalysis() {
        analysisMode.value = false
        loadGameFrom(mainLine.joinToString(" "))
    }

    fun saveAnalysis() {
        val data = org.json.JSONObject().apply {
            put("mainLine", mainLine.joinToString(" "))
            put("current", moveList.joinToString(" "))
            val arr = org.json.JSONArray()
            analysisBranches.forEach { arr.put(it) }
            put("branches", arr)
        }
        viewModelScope.launch(Dispatchers.IO) {
            val dir = java.io.File(getApplication<android.app.Application>().filesDir, "analysis").apply { mkdirs() }
            java.io.File(dir, "analysis-${System.currentTimeMillis()}.json").writeText(data.toString())
        }
    }

    fun setSessionLog(entries: List<CommentaryLogEntry>) { sessionLog.value = entries }

    override fun onCleared() {
        super.onCleared()
        stopEngine()
    }
}
