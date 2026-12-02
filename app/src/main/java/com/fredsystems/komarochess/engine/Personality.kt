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
    val stockfishLevel: Int = 0,
    val bio: String = ""
) {
    val params: IntArray get() = intArrayOf(aggression, positional, complexity, solidity, materialWeight)
}

object Personalities {
    val all = listOf(
        Personality("default", "Balanced", "Default engine", "—", "Even, all-round play", "images/robot_balanced.png",
            bio = "The neutral setting: no special bias, just the engine's own balanced judgement."),
        Personality("dmitri", "Dmitri Komarov", "Commentator", "GM", "Solid classical development, warm and practical", "images/komarov.jpg", 42, 68, 45, 70, 52, 7,
            bio = "Bulgarian grandmaster and trainer, famous for warm, rapid commentary. His engine persona prefers sound development and practical, reliable plans."),
        Personality("maurice", "Maurice Ashley", "Commentator", "GM", "Energetic attacking chess with clear plans", "images/ashley.jpg", 72, 50, 62, 45, 50, 8,
            bio = "The first Black grandmaster, a veteran broadcaster and teacher. This persona plays energetic, purposeful chess with an eye on the initiative."),
        Personality("yasser", "Yasser Seirawan", "Commentator", "GM", "Positional, instructive and patient", "images/seirawan.jpg", 45, 75, 55, 72, 50, 8,
            bio = "Four-time US champion known for thoughtful, witty instruction. His persona values structure, plans and patient improvement."),
        Personality("zugaddict", "John Chernoff", "Commentator", "NM", "Unpredictable, spirited and tactical", null, 78, 35, 70, 30, 45, 6,
            bio = "National master and streamer whose spontaneous reactions became an online-chess staple. Expect an unpredictable, tactical style."),
        Personality("morphy", "Paul Morphy", "Historic", "≈2700", "Rapid development, open files, relentless initiative", "images/morphy.jpg", 80, 55, 65, 40, 48, 10,
            bio = "The 'Pride and Sorrow of Chess' dominated 19th-century play with rapid development and overwhelming activity."),
        Personality("capablanca", "José Raúl Capablanca", "Historic", "≈2700", "Faultless technique and endgame precision", "images/capablanca.jpg", 38, 80, 40, 85, 60, 11,
            bio = "World champion renowned for almost error-free technique and crushing endgame play."),
        Personality("lasker", "Emanuel Lasker", "Historic", "≈2700", "Pragmatic, tough and psychologically sharp", "images/lasker.jpg", 58, 62, 70, 65, 55, 10,
            bio = "The longest-reigning world champion combined deep calculation with a highly practical, combative approach."),
        Personality("tal", "Mikhail Tal", "Historic", "≈2650", "Chaotic sacrifice and tactical mayhem", "images/tal.jpg", 95, 20, 90, 15, 35, 9,
            bio = "The 'Magician from Riga' sacrificed material fearlessly to create dizzying tactical complications."),
        Personality("carlsen", "Magnus Carlsen", "Archetype", "≈2880", "Grinds down tiny advantages, long endgames", "images/carlsen.jpg", 48, 78, 60, 80, 62, 12,
            bio = "World champion famous for converting the smallest edge into a win, especially in long endgames."),
        Personality("kasparov", "Garry Kasparov", "Archetype", "≈2850", "Dynamic preparation and forcing initiative", "images/kasparov.jpg", 82, 60, 80, 50, 52, 12,
            bio = "Dominant world champion known for opening preparation, dynamic attacks and relentless pressure."),
        Personality("maximum", "Maximum", "Engine", "Raw", "Full-strength calculation, no personality", "images/robot_maximum.png", 50, 50, 50, 50, 50, 12,
            bio = "No human-style bias: the engine simply searches as deeply as the selected time allows.")
    )

    fun byId(id: String) = all.firstOrNull { it.id == id } ?: all.first()
}
