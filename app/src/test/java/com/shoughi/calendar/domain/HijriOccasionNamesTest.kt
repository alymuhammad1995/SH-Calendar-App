package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The app is written in Arabic and English, so every occasion has a name in both and shows the one
 * the app is set to. A name that exists in one language only would put Arabic on the English grid.
 */
class HijriOccasionNamesTest {

    @Test
    fun everyOccasionHasBothNames() {
        HijriOccasions.ALL.forEach { occasion ->
            assertTrue("Arabic name of ${occasion.month}/${occasion.day}", occasion.nameAr.isNotBlank())
            assertTrue("English name of ${occasion.month}/${occasion.day}", occasion.nameEn.isNotBlank())
        }
    }

    @Test
    fun theEnglishNamesCarryNoArabicLetters() {
        HijriOccasions.ALL.forEach { occasion ->
            val arabic = occasion.nameEn.filter { it in '\u0600'..'\u06FF' }
            assertTrue("${occasion.nameEn} still has Arabic letters: $arabic", arabic.isEmpty())
        }
    }

    @Test
    fun theNameFollowsTheLanguage() {
        val eid = HijriOccasions.ALL.first { it.nameEn == "Eid al-Fitr" }
        assertEquals("عيد الفطر", eid.name(arabic = true))
        assertEquals("Eid al-Fitr", eid.name(arabic = false))
    }
}
