package com.shoughi.calendar.domain

import android.content.Context
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * A city the world clock can show, with the zone it keeps time in.
 *
 * The id is what he chose and what is stored; several cities share one zone (Jeddah and Mecca keep
 * Riyadh's time), so the zone cannot be the key.
 */
data class WorldCity(val id: String, val zone: String, val arabic: String, val english: String) {
    fun name(arabic: Boolean): String = if (arabic) this.arabic else english
}

/**
 * The cities the world clock offers.
 *
 * They are the ones people here actually call: the Gulf, Cairo and Alexandria, then the cities the
 * family and the work are in. Every one carries a zone id, so the time it shows is the time the
 * phone's own zone database says, daylight saving included, and nothing is guessed.
 */
object WorldCities {

    val all: List<WorldCity> = listOf(
        WorldCity("cairo", "Africa/Cairo", "القاهرة", "Cairo"),
        WorldCity("alexandria", "Africa/Cairo", "الإسكندرية", "Alexandria"),
        WorldCity("riyadh", "Asia/Riyadh", "الرياض", "Riyadh"),
        WorldCity("jeddah", "Asia/Riyadh", "جدة", "Jeddah"),
        WorldCity("mecca", "Asia/Riyadh", "مكة المكرمة", "Mecca"),
        WorldCity("dubai", "Asia/Dubai", "دبي", "Dubai"),
        WorldCity("abudhabi", "Asia/Dubai", "أبوظبي", "Abu Dhabi"),
        WorldCity("doha", "Asia/Qatar", "الدوحة", "Doha"),
        WorldCity("kuwait", "Asia/Kuwait", "الكويت", "Kuwait"),
        WorldCity("manama", "Asia/Bahrain", "المنامة", "Manama"),
        WorldCity("muscat", "Asia/Muscat", "مسقط", "Muscat"),
        WorldCity("amman", "Asia/Amman", "عمّان", "Amman"),
        WorldCity("beirut", "Asia/Beirut", "بيروت", "Beirut"),
        WorldCity("damascus", "Asia/Damascus", "دمشق", "Damascus"),
        WorldCity("baghdad", "Asia/Baghdad", "بغداد", "Baghdad"),
        WorldCity("khartoum", "Africa/Khartoum", "الخرطوم", "Khartoum"),
        WorldCity("tripoli", "Africa/Tripoli", "طرابلس", "Tripoli"),
        WorldCity("tunis", "Africa/Tunis", "تونس", "Tunis"),
        WorldCity("algiers", "Africa/Algiers", "الجزائر", "Algiers"),
        WorldCity("casablanca", "Africa/Casablanca", "الدار البيضاء", "Casablanca"),
        WorldCity("nouakchott", "Africa/Nouakchott", "نواكشوط", "Nouakchott"),
        WorldCity("istanbul", "Europe/Istanbul", "إسطنبول", "Istanbul"),
        WorldCity("london", "Europe/London", "لندن", "London"),
        WorldCity("paris", "Europe/Paris", "باريس", "Paris"),
        WorldCity("berlin", "Europe/Berlin", "برلين", "Berlin"),
        WorldCity("amsterdam", "Europe/Amsterdam", "أمستردام", "Amsterdam"),
        WorldCity("madrid", "Europe/Madrid", "مدريد", "Madrid"),
        WorldCity("rome", "Europe/Rome", "روما", "Rome"),
        WorldCity("moscow", "Europe/Moscow", "موسكو", "Moscow"),
        WorldCity("newyork", "America/New_York", "نيويورك", "New York"),
        WorldCity("chicago", "America/Chicago", "شيكاغو", "Chicago"),
        WorldCity("losangeles", "America/Los_Angeles", "لوس أنجلوس", "Los Angeles"),
        WorldCity("toronto", "America/Toronto", "تورونتو", "Toronto"),
        WorldCity("saopaulo", "America/Sao_Paulo", "ساو باولو", "São Paulo"),
        WorldCity("karachi", "Asia/Karachi", "كراتشي", "Karachi"),
        WorldCity("delhi", "Asia/Kolkata", "دلهي", "Delhi"),
        WorldCity("jakarta", "Asia/Jakarta", "جاكرتا", "Jakarta"),
        WorldCity("kualalumpur", "Asia/Kuala_Lumpur", "كوالالمبور", "Kuala Lumpur"),
        WorldCity("tokyo", "Asia/Tokyo", "طوكيو", "Tokyo"),
        WorldCity("shanghai", "Asia/Shanghai", "شنغهاي", "Shanghai"),
        WorldCity("sydney", "Australia/Sydney", "سيدني", "Sydney"),
    )

    fun byId(id: String): WorldCity? = all.firstOrNull { it.id == id }
}

/** What one city's clock says at a moment, and whether its date is ahead of or behind today's. */
data class WorldReading(
    val city: WorldCity,
    val time: String,
    /** Whole days this city's date is from the phone's date: -1, 0 or 1. */
    val dayOffset: Int
)

object WorldClock {

    fun reading(
        city: WorldCity,
        now: Instant = Instant.now(),
        phoneZone: ZoneId = ZoneId.systemDefault(),
        arabic: Boolean = true
    ): WorldReading {
        val there: ZonedDateTime = now.atZone(city.let { runCatching { ZoneId.of(it.zone) }.getOrDefault(phoneZone) })
        val here: LocalDate = now.atZone(phoneZone).toLocalDate()
        val offset = Duration.between(here.atStartOfDay(), there.toLocalDate().atStartOfDay()).toDays().toInt()
        return WorldReading(
            city = city,
            time = DateNames.clock(there.hour, there.minute, arabic),
            dayOffset = offset
        )
    }

    fun readings(
        ids: List<String>,
        now: Instant = Instant.now(),
        phoneZone: ZoneId = ZoneId.systemDefault(),
        arabic: Boolean = true
    ): List<WorldReading> = ids.mapNotNull { WorldCities.byId(it) }
        .map { reading(it, now, phoneZone, arabic) }
}

/**
 * The cities he has added, in the order he added them. The phone's own zone is not stored: it is
 * the first row of the screen and always the time he is living in.
 */
object WorldClockSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "world-cities"

    fun ids(context: Context): List<String> = context
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString(KEY, "")
        .orEmpty()
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() && WorldCities.byId(it) != null }

    fun set(context: Context, ids: List<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, ids.distinct().joinToString(","))
            .apply()
    }

    fun toggle(context: Context, id: String): List<String> {
        val current = ids(context)
        val next = if (current.contains(id)) current - id else current + id
        set(context, next)
        return next
    }
}
