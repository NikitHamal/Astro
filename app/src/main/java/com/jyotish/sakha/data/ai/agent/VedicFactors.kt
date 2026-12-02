package com.jyotish.sakha.data.ai.agent

import com.jyotish.sakha.core.model.VedicChart

/**
 * Whole-sign factor sheet for the agent: house lords and where they sit, dignities, aspects received,
 * Jaimini karakas, upapada, navamsa, combustion and the common doshas. Everything here is derived from
 * the stored sidereal longitudes, so the model reads facts instead of calculating them in its head.
 */
object VedicFactors {
    private val SIGNS = listOf("Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces")
    private val LORDS = listOf("MARS", "VENUS", "MERCURY", "MOON", "SUN", "MERCURY", "VENUS", "MARS", "JUPITER", "SATURN", "SATURN", "JUPITER")
    private val EXALT = mapOf("SUN" to 0, "MOON" to 1, "MARS" to 9, "MERCURY" to 5, "JUPITER" to 3, "VENUS" to 11, "SATURN" to 6)
    private val OWN = mapOf(
        "SUN" to listOf(4), "MOON" to listOf(3), "MARS" to listOf(0, 7), "MERCURY" to listOf(2, 5),
        "JUPITER" to listOf(8, 11), "VENUS" to listOf(1, 6), "SATURN" to listOf(9, 10)
    )
    private val FRIENDS = mapOf(
        "SUN" to listOf("MOON", "MARS", "JUPITER"), "MOON" to listOf("SUN", "MERCURY"),
        "MARS" to listOf("SUN", "MOON", "JUPITER"), "MERCURY" to listOf("SUN", "VENUS"),
        "JUPITER" to listOf("SUN", "MOON", "MARS"), "VENUS" to listOf("MERCURY", "SATURN"),
        "SATURN" to listOf("MERCURY", "VENUS")
    )
    private val ENEMIES = mapOf(
        "SUN" to listOf("VENUS", "SATURN"), "MOON" to emptyList(), "MARS" to listOf("MERCURY"),
        "MERCURY" to listOf("MOON"), "JUPITER" to listOf("MERCURY", "VENUS"),
        "VENUS" to listOf("SUN", "MOON"), "SATURN" to listOf("SUN", "MOON", "MARS")
    )
    private val BURN = mapOf("MOON" to 12.0, "MARS" to 17.0, "MERCURY" to 14.0, "JUPITER" to 11.0, "VENUS" to 10.0, "SATURN" to 15.0)
    private val SEVEN = listOf("SUN", "MOON", "MARS", "MERCURY", "JUPITER", "VENUS", "SATURN")
    private val KARAKA_NAMES = listOf("Atmakaraka", "Amatyakaraka", "Bhratrikaraka", "Matrikaraka", "Putrakaraka", "Gnatikaraka", "Darakaraka")

    private fun idx(lon: Double): Int = ((lon % 360.0 + 360.0) % 360.0 / 30.0).toInt() % 12
    private fun deg(lon: Double): Double = (lon % 360.0 + 360.0) % 360.0 % 30.0
    private fun r2(v: Double): Double = Math.round(v * 100.0) / 100.0
    private fun navamsa(lon: Double): Int = (((lon % 360.0 + 360.0) % 360.0) * 9.0 / 30.0).toInt() % 12

    private fun dignity(planet: String, sign: Int): String {
        if (EXALT[planet] == sign) return "exalted"
        if (EXALT[planet]?.let { (it + 6) % 12 } == sign) return "debilitated"
        if (OWN[planet]?.contains(sign) == true) return "own sign"
        if (planet == "RAHU" || planet == "KETU") return "shadow planet"
        val lord = LORDS[sign]
        return when {
            FRIENDS[planet]?.contains(lord) == true -> "friend's sign"
            ENEMIES[planet]?.contains(lord) == true -> "enemy's sign"
            else -> "neutral sign"
        }
    }

    private fun aspectOffsets(planet: String): List<Int> = when (planet) {
        "MARS" -> listOf(4, 7, 8)
        "JUPITER" -> listOf(5, 7, 9)
        "SATURN" -> listOf(3, 7, 10)
        "RAHU", "KETU" -> listOf(5, 7, 9)
        else -> listOf(7)
    }

    fun compute(chart: VedicChart): Map<String, Any?> {
        val lagna = idx(chart.ascendant)
        val pos = chart.planetPositions.map { p ->
            Triple(p.planet.name.uppercase(), p.longitude, p)
        }
        val byName = pos.associate { it.first to it.second }
        fun signOf(name: String): Int? = byName[name]?.let { idx(it) }
        fun houseOf(sign: Int): Int = (sign - lagna + 12) % 12 + 1
        fun signFor(house: Int): Int = (lagna + house - 1) % 12

        val placements = pos.associate { (name, lon, p) ->
            val s = idx(lon)
            val nav = navamsa(lon)
            name to mapOf(
                "sign" to SIGNS[s], "degree" to r2(deg(lon)), "house" to houseOf(s),
                "nakshatra" to p.nakshatra.name, "pada" to p.nakshatraPada,
                "retrograde" to p.isRetrograde, "dignity" to dignity(name, s),
                "navamsaSign" to SIGNS[nav], "vargottama" to (nav == s)
            )
        }

        val sunLon = byName["SUN"]
        val combust = if (sunLon == null) emptyList() else BURN.mapNotNull { (n, orb) ->
            val lon = byName[n] ?: return@mapNotNull null
            var d = Math.abs(lon - sunLon) % 360.0
            if (d > 180.0) d = 360.0 - d
            val retro = pos.firstOrNull { it.first == n }?.third?.isRetrograde == true
            val limit = if (retro && (n == "MERCURY" || n == "VENUS")) orb - 2.0 else orb
            if (d <= limit) "$n (${r2(d)} deg from Sun)" else null
        }

        val houses = (1..12).associate { h ->
            val s = signFor(h)
            val lord = LORDS[s]
            val lordSign = signOf(lord)
            val occupants = pos.filter { idx(it.second) == s }.map { it.first }
            val aspectors = pos.filter { (n, lon, _) ->
                val from = idx(lon)
                from != s && aspectOffsets(n).any { off -> (from + off - 1) % 12 == s }
            }.map { it.first }
            h to mapOf(
                "sign" to SIGNS[s], "lord" to lord,
                "lordHouse" to lordSign?.let { houseOf(it) }, "lordSign" to lordSign?.let { SIGNS[it] },
                "lordDignity" to lordSign?.let { dignity(lord, it) },
                "occupants" to occupants, "aspectedBy" to aspectors
            )
        }

        val ranked = SEVEN.mapNotNull { n -> byName[n]?.let { n to deg(it) } }.sortedByDescending { it.second }
        val karakas = ranked.mapIndexed { i, (n, d) -> KARAKA_NAMES.getOrElse(i) { "Extra" } to "$n (${r2(d)} deg)" }.toMap()

        val s12 = signFor(12)
        val lord12 = LORDS[s12]
        val ulBase = signOf(lord12)
        val upapada: Map<String, Any?>? = ulBase?.let { ls ->
            val steps = (ls - s12 + 12) % 12
            var ul = (ls + steps) % 12
            if (ul == s12 || ul == (s12 + 6) % 12) ul = (s12 + 9) % 12
            mapOf(
                "sign" to SIGNS[ul], "houseFromLagna" to houseOf(ul), "lord" to LORDS[ul],
                "lordHouse" to signOf(LORDS[ul])?.let { houseOf(it) },
                "occupants" to pos.filter { idx(it.second) == ul }.map { it.first },
                "secondFromUpapada" to SIGNS[(ul + 1) % 12],
                "secondOccupants" to pos.filter { idx(it.second) == (ul + 1) % 12 }.map { it.first }
            )
        }

        fun marsFrom(ref: Int?): Int? = ref?.let { r -> signOf("MARS")?.let { (it - r + 12) % 12 + 1 } }
        val bad = setOf(1, 2, 4, 7, 8, 12)
        val marsLagna = marsFrom(lagna)
        val marsMoon = marsFrom(signOf("MOON"))
        val marsVenus = marsFrom(signOf("VENUS"))
        val manglik = mapOf(
            "marsFromLagna" to marsLagna, "marsFromMoon" to marsMoon, "marsFromVenus" to marsVenus,
            "doshaFromLagna" to (marsLagna in bad), "doshaFromMoon" to (marsMoon in bad), "doshaFromVenus" to (marsVenus in bad)
        )

        val rahu = byName["RAHU"]
        val ketu = byName["KETU"]
        val kalasarpa = if (rahu == null || ketu == null) null else {
            fun inArc(start: Double, x: Double): Boolean = ((x - start + 360.0) % 360.0) < 180.0
            val others = SEVEN.mapNotNull { byName[it] }
            others.all { inArc(rahu, it) } || others.all { inArc(ketu, it) }
        }

        val gandanta = pos.filter { (n, lon, _) ->
            val s = idx(lon)
            val d = deg(lon)
            n != "RAHU" && n != "KETU" && ((s in listOf(3, 7, 11) && d >= 26.6667) || (s in listOf(0, 4, 8) && d < 3.3334))
        }.map { it.first }

        val navLagna = navamsa(chart.ascendant)
        val nav7 = (navLagna + 6) % 12
        val navamsaInfo = mapOf(
            "lagna" to SIGNS[navLagna], "seventhSign" to SIGNS[nav7], "seventhLord" to LORDS[nav7],
            "seventhLordNavamsaSign" to byName[LORDS[nav7]]?.let { SIGNS[navamsa(it)] },
            "venusNavamsaSign" to byName["VENUS"]?.let { SIGNS[navamsa(it)] },
            "jupiterNavamsaSign" to byName["JUPITER"]?.let { SIGNS[navamsa(it)] }
        )

        val seventh = houses[7]
        val seventhLord = seventh?.get("lord") as? String
        return mapOf(
            "ok" to true,
            "method" to "Sidereal whole-sign houses from the stored lagna",
            "lagna" to SIGNS[lagna],
            "placements" to placements,
            "houses" to houses,
            "combust" to combust,
            "jaiminiKarakas" to karakas,
            "upapadaLagna" to upapada,
            "marriage" to mapOf(
                "seventhHouseSign" to seventh?.get("sign"),
                "seventhLord" to seventhLord,
                "seventhLordPlacement" to seventhLord?.let { placements[it] },
                "venus" to placements["VENUS"], "jupiter" to placements["JUPITER"],
                "darakaraka" to karakas["Darakaraka"],
                "manglik" to manglik,
                "rahuKetuAxis" to mapOf("rahuHouse" to rahu?.let { houseOf(idx(it)) }, "ketuHouse" to ketu?.let { houseOf(idx(it)) }),
                "navamsa" to navamsaInfo
            ),
            "kalaSarpa" to kalasarpa,
            "gandanta" to gandanta
        )
    }
}
