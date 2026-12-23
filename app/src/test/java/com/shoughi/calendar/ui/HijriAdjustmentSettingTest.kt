package com.shoughi.calendar.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.shoughi.calendar.LocaleSupport
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The sighting shift has to be a real setting: remembered across a restart, bounded to the two days
 * a sighting can actually differ, and describable in words the screen can show.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "ar")
class HijriAdjustmentSettingTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun aFreshInstallIsUnshifted() {
        assertEquals(0, HijriAdjustmentSetting.get(context))
    }

    @Test
    fun theChoiceSurvivesARestart() {
        HijriAdjustmentSetting.set(context, 2)
        assertEquals("the shift should have been kept", 2, HijriAdjustmentSetting.get(context))
        HijriAdjustmentSetting.set(context, -1)
        assertEquals(-1, HijriAdjustmentSetting.get(context))
    }

    @Test
    fun theShiftCannotGoBeyondTwoDaysEitherWay() {
        HijriAdjustmentSetting.set(context, 9)
        assertEquals("nine days is not a sighting", HijriAdjustmentSetting.MAX, HijriAdjustmentSetting.get(context))
        HijriAdjustmentSetting.set(context, -9)
        assertEquals(HijriAdjustmentSetting.MIN, HijriAdjustmentSetting.get(context))
    }

    /**
     * The words come from the string table, so the sheet says them in the app's own language. Arabic
     * is read straight from the Arabic table; English from the English one, which is what makes the
     * English sheet English.
     */
    private val arabic = LocaleSupport.withLocale(context, java.util.Locale.forLanguageTag("ar"))
    private val english = LocaleSupport.withLocale(context, java.util.Locale.forLanguageTag("en"))

    @Test
    fun everyStepSaysWhatItMeans() {
        assertEquals("بدون تعديل", arabic.getString(HijriAdjustmentSetting.labelRes(0)))
        assertEquals("a positive shift puts the Hijri date ahead", "متقدم يوم", arabic.getString(HijriAdjustmentSetting.labelRes(1)))
        assertEquals("متقدم يومين", arabic.getString(HijriAdjustmentSetting.labelRes(2)))
        assertEquals("متأخر يوم", arabic.getString(HijriAdjustmentSetting.labelRes(-1)))
        assertEquals("متأخر يومين", arabic.getString(HijriAdjustmentSetting.labelRes(-2)))
        assertEquals("anything else reads as no shift", "بدون تعديل", arabic.getString(HijriAdjustmentSetting.labelRes(7)))
    }

    @Test
    fun theSameStepsReadInEnglish() {
        assertEquals("No adjustment", english.getString(HijriAdjustmentSetting.labelRes(0)))
        assertEquals("One day ahead", english.getString(HijriAdjustmentSetting.labelRes(1)))
        assertEquals("Two days ahead", english.getString(HijriAdjustmentSetting.labelRes(2)))
        assertEquals("One day behind", english.getString(HijriAdjustmentSetting.labelRes(-1)))
        assertEquals("Two days behind", english.getString(HijriAdjustmentSetting.labelRes(-2)))
    }

    /** The month display row is the other Arabic-in-English corner of that sheet. */
    @Test
    fun theMonthDisplayNamesReadInBothLanguages() {
        assertEquals("مؤشر", arabic.getString(MonthDensity.COMPACT.shortRes))
        assertEquals("مؤشر واحد", arabic.getString(MonthDensity.COMPACT.labelRes))
        assertEquals("Dot", english.getString(MonthDensity.COMPACT.shortRes))
        assertEquals("One dot", english.getString(MonthDensity.COMPACT.labelRes))
        assertEquals("Per event", english.getString(MonthDensity.STACKED.shortRes))
        assertEquals("Names", english.getString(MonthDensity.DETAILS.shortRes))
        assertEquals("Gregorian", english.getString(PrimaryCalendar.GREGORIAN.labelRes))
        assertEquals("Hijri", english.getString(PrimaryCalendar.HIJRI.labelRes))
        assertEquals("ميلادي", arabic.getString(PrimaryCalendar.GREGORIAN.labelRes))
        assertEquals("هجري", arabic.getString(PrimaryCalendar.HIJRI.labelRes))
    }
}
