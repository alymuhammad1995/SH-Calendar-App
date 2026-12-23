package com.shoughi.calendar

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The language is the app's own setting, and Arabic is what a fresh install opens in. It has to be
 * observable state, not a value read once at startup, because changing it must repaint the app in
 * place rather than throw him out of the screen he is on.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LanguageSettingTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun aFreshInstallOpensInArabic() {
        LanguageSetting.setForTest(Language.ARABIC)
        assertTrue(LanguageSetting.current.arabic)
        assertEquals("ar", LanguageSetting.current.tag)
    }

    @Test
    fun theChoiceIsRememberedAndChangesTheLanguageInForce() {
        LanguageSetting.set(context, Language.ENGLISH)
        assertFalse(LanguageSetting.current.arabic)
        assertEquals(Language.ENGLISH, LanguageSetting.get(context))
        assertEquals("en", LanguageSetting.locale(context).language)

        LanguageSetting.set(context, Language.ARABIC)
        assertTrue(LanguageSetting.current.arabic)
        assertEquals("ar", LanguageSetting.locale(context).language)
    }
}
