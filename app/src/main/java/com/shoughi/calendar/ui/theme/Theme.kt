package com.shoughi.calendar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.shoughi.calendar.AppFont
import com.shoughi.calendar.FontSetting
import com.shoughi.calendar.LanguageSetting
import com.shoughi.calendar.R

private val Teal = Color(0xFF0E7C74)
private val TealLight = Color(0xFF5FD3C7)
private val Sand = Color(0xFFB4650A)
private val Ink = Color(0xFF141A21)
private val InkSurface = Color(0xFF1B232C)
private val Paper = Color(0xFFFFFBF4)

private val LightScheme = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    secondary = Sand,
    background = Paper,
    onBackground = Color(0xFF1B1C1E),
    surface = Color.White,
    onSurface = Color(0xFF1B1C1E),
    surfaceVariant = Color(0xFFEFE9DF),
    onSurfaceVariant = Color(0xFF4A4640),
    // Without these two, every outlined field drew Material's own purple-grey border: a third
    // colour that belongs to no part of this app. Warm grey, out of the same ink as the text.
    outline = Color(0xFF8A8378),
    outlineVariant = Color(0xFFD8D1C4),
    // The surfaces a dialog or a menu is painted on. Without them Material draws its own lavender
    // tint, which is the one colour that belongs to no part of this app.
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBF6EC),
    surfaceContainer = Color(0xFFF6F1E6),
    surfaceContainerHigh = Color(0xFFF1EBDF),
    surfaceContainerHighest = Color(0xFFECE5D8)
)

private val DarkScheme = darkColorScheme(
    primary = TealLight,
    onPrimary = Color(0xFF00332F),
    secondary = Color(0xFFF0B072),
    background = Ink,
    onBackground = Color(0xFFE6E8EA),
    surface = InkSurface,
    onSurface = Color(0xFFE6E8EA),
    surfaceVariant = Color(0xFF28323D),
    onSurfaceVariant = Color(0xFFC3C7CB),
    outline = Color(0xFF6E7681),
    outlineVariant = Color(0xFF39424C),
    surfaceContainerLowest = Color(0xFF141A21),
    surfaceContainerLow = Color(0xFF1F2831),
    surfaceContainer = Color(0xFF232D37),
    surfaceContainerHigh = Color(0xFF28323D),
    surfaceContainerHighest = Color(0xFF2E3944)
)

private val BlackScheme = darkColorScheme(
    primary = TealLight,
    onPrimary = Color(0xFF00332F),
    secondary = Color(0xFFF0B072),
    background = Color.Black,
    onBackground = Color(0xFFE6E8EA),
    surface = Color(0xFF0B0B0B),
    onSurface = Color(0xFFE6E8EA),
    surfaceVariant = Color(0xFF141414),
    onSurfaceVariant = Color(0xFFB9BEC3),
    outline = Color(0xFF5A5F66),
    outlineVariant = Color(0xFF2A2A2A),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF101010),
    surfaceContainer = Color(0xFF141414),
    surfaceContainerHigh = Color(0xFF191919),
    surfaceContainerHighest = Color(0xFF1E1E1E)
)

/**
 * The typeface the app is written in, as one family the whole interface shares.
 *
 * Arabic takes the font he picked (IBM Plex Sans Arabic unless he changes it) and English takes
 * Inter, because a Latin letter belongs in a Latin face: the Arabic fonts each carry a Latin cut,
 * but it is not the one the rest of the app was drawn with. Both are bundled, so nothing is
 * downloaded and the first frame is already in the right face.
 */
fun appFontFamily(font: AppFont, arabic: Boolean): FontFamily =
    if (arabic) FontFamily(Font(font.familyRes)) else FontFamily(Font(font.latinRes))

/** Every text style in the app, in the chosen family, at the weights the screens were drawn at. */
private fun appTypography(family: FontFamily) = Typography(
    headlineSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    // SemiBold rather than Medium: every heading in the app is drawn at this weight, and a heading
    // that weighs the same as the text under it is a line, not a heading.
    titleMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = family, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = family, fontSize = 14.sp),
    labelSmall = TextStyle(fontFamily = family, fontSize = 11.sp)
)

@Composable
fun ShCalendarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    font: AppFont = FontSetting.current,
    arabic: Boolean = LanguageSetting.current.arabic,
    content: @Composable () -> Unit
) {
    val scheme = when {
        darkTheme && pureBlack -> BlackScheme
        darkTheme -> DarkScheme
        else -> LightScheme
    }
    // Keyed on the choice, so picking another font builds one new typography instead of one per frame.
    val typography = remember(font, arabic) { appTypography(appFontFamily(font, arabic)) }
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
