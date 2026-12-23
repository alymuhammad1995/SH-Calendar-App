package com.shoughi.calendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.shoughi.calendar.ui.CalendarScreen
import com.shoughi.calendar.ui.theme.ShCalendarTheme
import com.shoughi.calendar.ui.theme.ThemeSettings

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(LocaleSupport.wrap(newBase))
    }

    override fun onStart() {
        super.onStart()
        // The launcher icon follows the date, and the switch may only happen while none of our
        // screens is open: this records the right icon and applies it once he leaves.
        IconSwitcher.screenStarted()
        IconSwitcher.sync(this)
    }

    override fun onStop() {
        super.onStop()
        IconSwitcher.screenStopped(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        LanguageSetting.load(this)
        DigitsSetting.apply(this)
        FontSetting.load(this)
        setContent {
            // The user's choice wins over the phone: AUTO follows it, the rest overrule it. The mode
            // is observable state, so picking a theme repaints without recreating the activity.
            val mode = ThemeSettings.mode
            ShCalendarTheme(
                darkTheme = mode.isDark(isSystemInDarkTheme()),
                pureBlack = mode.isPureBlack()
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val language = LanguageSetting.current
                    val arabic = language.arabic
                    // The resources themselves have to change language, not only the flags, so the
                    // screen is given a context configured for the chosen language. It is keyed on
                    // the choice, so switching repaints the same screen in the other language.
                    val localized = androidx.compose.runtime.remember(language) {
                        LocaleSupport.withLocale(
                            this@MainActivity,
                            java.util.Locale.forLanguageTag(language.tag)
                        )
                    }
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalContext provides localized,
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            if (arabic) androidx.compose.ui.unit.LayoutDirection.Rtl
                            else androidx.compose.ui.unit.LayoutDirection.Ltr
                    ) {
                        CalendarScreen(arabic = arabic)
                    }
                }
            }
        }
    }
}
