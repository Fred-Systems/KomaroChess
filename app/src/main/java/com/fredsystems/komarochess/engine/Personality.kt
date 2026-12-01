package com.fredsystems.komarochess.engine

data class Personality(
    val id: String,
    val name: String,
    val title: String,
    val elo: String,
    val style: String,
    val imageAsset: String? = null,
    val aggression: Int = 50,
    val positional: Int = 50,
    val complexity: Int = 50,
    val solidity: Int = 50,
    val materialWeight: Int = 50,
    val stockfishLevel: Int = 0
) {
    val params: IntArray get() = intArrayOf(aggression, positional, complexity, solidity, materialWeight)
}

object Personalities {
    val all = listOf(
        Personality("default", "Balanced", "Default engine", "—", "Even, all-round play"),
        Personality("dmitri", "Dmitri Komarov", "Commentator", "GM", "Solid classical development, warm and practical", "images/komarov.jpg", 42, 68, 45, 70, 52, 7),
        Personality("maurice", "Maurice Ashley", "Commentator", "GM", "Energetic attacking chess with clear plans", "images/ashley.jpg", 72, 50, 62, 45, 50, 8),
        Personality("yasser", "Yasser Seirawan", "Commentator", "GM", "Positional, instructive and patient", "images/seirawan.jpg", 45, 75, 55, 72, 50, 8),
        Personality("zugaddict", "John Chernoff", "Commentator", "NM", "Unpredictable, spirited and tactical", null, 78, 35, 70, 30, 45, 6),
        Personality("morphy", "Paul Morphy", "Historic", "≈2700", "Rapid development, open files, relentless initiative", "images/morphy.jpg", 80, 55, 65, 40, 48, 10),
        Personality("capablanca", "José Raúl Capablanca", "Historic", "≈2700", "Faultless technique and endgame precision", "images/capablanca.jpg", 38, 80, 40, 85, 60, 11),
        Personality("lasker", "Emanuel Lasker", "Historic", "≈2700", "Pragmatic, tough and psychologically sharp", "images/lasker.jpg", 58, 62, 70, 65, 55, 10),
        Personality("tal", "Mikhail Tal", "Historic", "≈2650", "Chaotic sacrifice and tactical mayhem", "images/tal.jpg", 95, 20, 90, 15, 35, 9),
        Personality("carlsen", "Magnus Carlsen", "Archetype", "≈2880", "Grinds down tiny advantages, long endgames", null, 48, 78, 60, 80, 62, 12),
        Personality("kasparov", "Garry Kasparov", "Archetype", "≈2850", "Dynamic preparation and forcing initiative", null, 82, 60, 80, 50, 52, 12),
        Personality("maximum", "Maximum", "Engine", "Raw", "Full-strength calculation, no personality", null, 50, 50, 50, 50, 50, 12)
    )

    fun byId(id: String) = all.firstOrNull { it.id == id } ?: all.first()
}
