package com.jyotish.sakha.ui.components.wisdom

import android.content.Context
import com.jyotish.sakha.core.model.Nakshatra
import java.time.LocalDate
import kotlin.random.Random

/** The card drawn on [epochDay]: an index into [Nakshatra.entries] and one into [WisdomQuotes.all]. */
data class DrawnCard(val nakshatra: Int, val quote: Int, val epochDay: Long)

/** Chooses the line of wisdom that belongs to a drawn nakshatra. */
object WisdomDraw {
    private val themes = setOf(
        "KARMA", "DHARMA", "DASHA", "KALA", "GOCHARA", "YOGA", "BHAVA", "LAGNA",
        "GRAHA", "REMEDIES", "RETROGRADE", "TITHI", "PANCHANGA", "JYOTISH"
    )

    /** Quote indices grouped by tag, tags normalised to enum style ("Purva Phalguni" becomes PURVA_PHALGUNI). */
    private val byTag: Map<String, List<Int>> by lazy {
        WisdomQuotes.all.indices.groupBy { WisdomQuotes.all[it].tag.uppercase().replace(' ', '_') }
    }

    private fun tagged(vararg tags: String): List<Int> = tags.flatMap { byTag[it].orEmpty() }

    /**
     * Half the time the nakshatra speaks for itself, then its ruling graha, then its rashi, and now and
     * then a general teaching. An empty pool falls back to the whole list so a draw never fails.
     */
    fun pickQuote(nakshatra: Nakshatra, random: Random = Random.Default): Int {
        val own = tagged(nakshatra.name)
        val graha = tagged(nakshatra.ruler.name)
        val rashi = tagged(
            *listOf(nakshatra.pada1Sign, nakshatra.pada2Sign, nakshatra.pada3Sign, nakshatra.pada4Sign)
                .map { it.name }.distinct().toTypedArray()
        )
        val theme = tagged(*themes.toTypedArray())
        val roll = random.nextFloat()
        val pool = when {
            roll < 0.50f -> own
            roll < 0.72f -> graha
            roll < 0.94f -> rashi
            else -> theme
        }
        return if (pool.isEmpty()) random.nextInt(WisdomQuotes.all.size) else pool[random.nextInt(pool.size)]
    }
}

/** Remembers the card drawn today so the home screen can show its line. */
object WisdomStore {
    private const val FILE = "wisdom_prefs"

    fun today(): Long = LocalDate.now().toEpochDay()

    /** Today's card, or null when none was drawn today or the stored indices no longer fit the lists. */
    fun read(context: Context): DrawnCard? {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        if (prefs.getLong("day", -1L) != today()) return null
        val nakshatra = prefs.getInt("nakshatra", -1)
        val quote = prefs.getInt("quote", -1)
        if (nakshatra !in Nakshatra.entries.indices || quote !in WisdomQuotes.all.indices) return null
        return DrawnCard(nakshatra, quote, today())
    }

    fun save(context: Context, card: DrawnCard) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putLong("day", card.epochDay)
            .putInt("nakshatra", card.nakshatra)
            .putInt("quote", card.quote)
            .apply()
    }
}
