package com.fredsystems.komarochess.engine

data class MatchSideConfig(
    val engine: String = "aetheris_classic",
    val personalityId: String = "default",
    val level: Int = 4
)

data class MatchConfig(
    val white: MatchSideConfig = MatchSideConfig(),
    val black: MatchSideConfig = MatchSideConfig(engine = "stockfish", personalityId = "kasparov", level = 8)
)
