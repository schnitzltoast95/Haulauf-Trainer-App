package com.example.myapplication.data

val BADGE_THRESHOLDS = listOf(250, 1000, 3000, 10000)

private val germanBadges = mapOf(
    "oberhau" to listOf("Schulterklopfer", "Kragenknacker", "Schulterspalter", "Aus eins mach zwei"),
    "unterhau" to listOf("Tiefstarter", "Aufsteiger", "Kellerrebell", "Zwergenschlächter"),
    "twerhau" to listOf("Helikopter des Todes", "Seitenhieb", "Breitseite", "Horizonterweiterer"),
    "schielhau" to listOf("Platzmacher", "Kante zeigen", "Kurz und schneidig", "Platzhirsch"),
    "krumphau" to listOf("Krumme Sache", "Schräger Vogel", "Kurvenkünstler", "Gerade kann jeder"),
    "scheitelhau" to listOf("Scheitelzieher", "Scheitelrichter", "Scheitelspalter", "Kahlschlag"),
    "zornhau" to listOf("Grummelgeselle", "Streithansel", "Zornfürst", "Zorn des Jüngsten Gerichts"),
    "sturzhau" to listOf("Spitzenwender", "Überflieger", "Im Sturzflug", "Tod von oben"),
    "prellhau" to listOf("Ohrklopfer", "Schellenverteiler", "Backpfeifenbaron", "Das klingelt morgen noch"),
    "blendhau" to listOf("Bandpraktikant", "Überraschungsbeauftragter", "Kopfblitzmeister", "Albtraum im Band"),
    "vom_tag" to listOf("Hochhalter", "Dachwächter", "Wolkenkratzer", "Das Dach der Welt"),
    "alber" to listOf("Bodenständig", "Tiefstapler", "Tiefenwirkung", "Auf alles gefasst"),
    "pflug" to listOf("Ackergaul", "Kleinbauer", "Großbauer", "Furche und Schrecken"),
    "ochs" to listOf("Sturkopf", "Hornochse", "Kampfstier", "Minotaurus"),
    "gerader_stich" to listOf("Spitzenlehrling", "Punktlanderer", "Herr der Geraden", "Adlerauge"),
    "halber_stich" to listOf("Kurzpraktikant", "Kurzstreckenpieker", "Kurzstreckenmeister", "Großmeister der kleinen Wege"),
    "wechselstich" to listOf("Seitenwechsel", "Kapitelwechsel", "Plot Twist", "Das Ende bestimme ich"),
    "durchstich" to listOf("Lückenlehrling", "Lückenjäger", "Lückenfürst", "Lückenimperator"),
    "unterstich" to listOf("Kellerlehrling", "Kellerpieker", "Untergrundboss", "Herr der Unterwelt"),
)

fun badgeTitles(moveId: String, moveName: String, german: Boolean): List<String> =
    if (german) germanBadges[moveId] ?: listOf("$moveName · Lehrling", "$moveName · Kenner", "$moveName · Könner", "$moveName · Legende")
    else listOf("$moveName · Apprentice", "$moveName · Adept", "$moveName · Expert", "$moveName · Legend")

fun badgeArtworkAsset(moveId: String, level: Int, earned: Boolean): String {
    require(level in 1..BADGE_THRESHOLDS.size)
    val group = moveId.takeIf { it in germanBadges } ?: "custom"
    val state = if (earned) "gold" else "gray"
    return "badges/$group/${level}_$state.svg"
}
