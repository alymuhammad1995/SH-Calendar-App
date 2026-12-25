package com.shoughi.calendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shoughi.calendar.R
import com.shoughi.calendar.ui.theme.ThemeMode

/**
 * The app's settings, laid out the way the iPhone's own Settings is: a small grey heading, then one
 * rounded card holding that topic's rows, then the line that explains it. A row is a line inside its
 * card rather than a card of its own, so the eye reads six topics instead of twenty loose buttons.
 *
 * Every row keeps the behaviour it had: a row that picks a value still picks it, a row that runs
 * something still runs it, and the tags the tests point at are unchanged. The words come from the
 * string table, so the sheet reads in the app's own language.
 */
@Composable
fun SettingsSheet(
    mode: ThemeMode,
    onPick: (ThemeMode) -> Unit,
    weekStart: java.time.DayOfWeek = java.time.DayOfWeek.SATURDAY,
    onWeekStart: (java.time.DayOfWeek) -> Unit = {},
    morningSummary: Boolean = false,
    onMorningSummary: (Boolean) -> Unit = {},
    morningTime: java.time.LocalTime = com.shoughi.calendar.domain.MorningSummaryTime.DEFAULT,
    onMorningTime: (java.time.LocalTime) -> Unit = {},
    appLock: Boolean = false,
    onAppLock: (Boolean) -> Unit = {},
    deviceCalendars: Boolean = false,
    onDeviceCalendars: (Boolean) -> Unit = {},
    /** Whether the invitations he declined are drawn from the phone's calendars. */
    declinedShown: Boolean = true,
    onDeclinedShown: (Boolean) -> Unit = {},
    birthdays: Boolean = false,
    /** Turning it on may need the contacts permission, which the screen asks for. */
    onBirthdays: (Boolean) -> Unit = {},
    weekNumbers: Boolean = false,
    onWeekNumbers: (Boolean) -> Unit = {},
    /** Whether a save, a delete and a move between days can be felt. */
    haptics: Boolean = true,
    onHaptics: (Boolean) -> Unit = {},
    defaultDuration: Int = EventDefaultsSetting.DEFAULT,
    onDefaultDuration: (Int) -> Unit = {},
    defaultScreen: Int = DefaultScreenSetting.DEFAULT,
    onDefaultScreen: (Int) -> Unit = {},
    monthDensity: MonthDensity = MonthDensity.COMPACT,
    onMonthDensity: (MonthDensity) -> Unit = {},
    hijriAdjustment: Int = HijriAdjustmentSetting.DEFAULT,
    onHijriAdjustment: (Int) -> Unit = {},
    primaryCalendar: PrimaryCalendar = PrimaryCalendar.GREGORIAN,
    onPrimaryCalendar: (PrimaryCalendar) -> Unit = {},
    language: com.shoughi.calendar.Language = com.shoughi.calendar.Language.ARABIC,
    onLanguage: (com.shoughi.calendar.Language) -> Unit = {},
    digits: com.shoughi.calendar.DigitStyle = com.shoughi.calendar.DigitStyle.ARABIC_INDIC,
    onDigits: (com.shoughi.calendar.DigitStyle) -> Unit = {},
    font: com.shoughi.calendar.AppFont = com.shoughi.calendar.FontSetting.current,
    onFont: (com.shoughi.calendar.AppFont) -> Unit = {},
    backupStatus: String? = null,
    syncStatus: String? = null,
    onSyncNow: () -> Unit = {},
    onBackup: () -> Unit = {},
    /** Whether a backup is written every night at three. */
    autoBackup: Boolean = false,
    onAutoBackup: (Boolean) -> Unit = {},
    /** Whether the launcher icon follows the date or stays the same. */
    iconMode: com.shoughi.calendar.IconMode = com.shoughi.calendar.IconMode.DATE,
    onIconMode: (com.shoughi.calendar.IconMode) -> Unit = {},
    /** Whether today's events sit in the shade all day. */
    todayNotification: Boolean = false,
    onTodayNotification: (Boolean) -> Unit = {},
    /** Whether those words also show on the lock screen. */
    lockScreen: Boolean = true,
    onLockScreen: (Boolean) -> Unit = {},
    onRestore: () -> Unit = {},
    onExportIcs: () -> Unit = {},
    onImportIcs: () -> Unit = {},
    /** The app's version, shown in About. Empty leaves the line out rather than showing a dash. */
    version: String = "",
    /** Asked from here, the check answers in its own window rather than on this row. */
    onCheckForUpdate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val arabic = language.arabic
    var showAbout by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf(SettingsPage.ROOT) }
    // The widget treatment is read and written straight from its own setting: it is the old app's
    // three treatments, and it changes nothing inside the app itself.
    val settingsContext = androidx.compose.ui.platform.LocalContext.current
    // Google sync: the consent screen comes back through a launcher, so it is only built where an
    // activity can answer it, the same guard the file pickers use.
    val googleState = com.shoughi.calendar.google.GoogleAuth.state
    val activity = settingsContext.findActivity()
    val googleResolution = if (androidx.activity.compose.LocalActivityResultRegistryOwner.current != null) {
        androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
        ) { result ->
            if (activity != null) {
                com.shoughi.calendar.google.GoogleAuth.completeResolution(activity, result.data)
            }
        }
    } else null
    // The world clock keeps its own cities, and its own minute: it is the one screen that has to
    // change while it is open.
    var worldCities by remember { mutableStateOf(com.shoughi.calendar.domain.WorldClockSetting.ids(settingsContext)) }
    var worldNow by remember { mutableStateOf(java.time.Instant.now()) }
    androidx.compose.runtime.LaunchedEffect(page) {
        if (page == SettingsPage.WORLD_CLOCK || page == SettingsPage.WORLD_CLOCK_ADD) {
            while (true) {
                worldNow = java.time.Instant.now()
                kotlinx.coroutines.delay(20_000)
            }
        }
    }
    var widgetStyle by remember {
        mutableStateOf(com.shoughi.calendar.widget.WidgetStyleSetting.get(settingsContext))
    }
    // Hoisted above the page switch: leaving the root for a page and coming back has to land where
    // the reader left it, not at the top of the list.
    val rootScroll = rememberScrollState()

    when (page) {
        SettingsPage.ROOT -> Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(rootScroll)
                .padding(bottom = 18.dp)
        ) {
            // ---- appearance ---------------------------------------------------------------
            SectionHeader(stringResource(R.string.settings_appearance))
            SettingsCard {
                SettingsRow(
                    icon = Icons.Filled.BrightnessAuto,
                    tint = inkTint(),
                    label = stringResource(R.string.settings_appearance),
                    value = stringResource(themeLabel(mode)),
                    tag = "row-theme",
                    divider = true,
                    chevron = true,
                    onClick = { page = SettingsPage.THEME }
                )
                SettingsRow(
                    icon = Icons.Filled.GridView,
                    tint = TintSand,
                    label = stringResource(R.string.settings_widget_style),
                    value = stringResource(widgetStyleLabel(widgetStyle)),
                    tag = "row-widget-style",
                    divider = false,
                    chevron = true,
                    onClick = { page = SettingsPage.WIDGET_STYLE }
                )
            }

            // ---- calendar -----------------------------------------------------------------
            SectionHeader(stringResource(R.string.settings_calendar))
            SettingsCard {
                SettingsRow(
                    icon = Icons.Filled.DateRange,
                    tint = TintTeal,
                    label = stringResource(R.string.settings_week_start),
                    value = com.shoughi.calendar.domain.DateNames.weekday(weekStart, arabic, short = false),
                    tag = "row-week-start",
                    divider = false,
                    chevron = true,
                    onClick = { page = SettingsPage.WEEK_START }
                )
                SettingsRow(
                    icon = Icons.Filled.CalendarMonth,
                    tint = TintSand,
                    label = stringResource(R.string.settings_morning_summary),
                    value = if (morningSummary) {
                        com.shoughi.calendar.domain.DateNames.clockCompact(
                            morningTime.hour, morningTime.minute, arabic
                        )
                    } else {
                        stringResource(R.string.settings_hidden)
                    },
                    tag = "row-morning-summary",
                    divider = true,
                    chevron = false,
                    onClick = { onMorningSummary(!morningSummary) }
                )
                if (morningSummary) {
                    SettingsRow(
                        icon = Icons.Filled.DateRange,
                        tint = TintTeal,
                        label = stringResource(R.string.morning_summary_time),
                        value = com.shoughi.calendar.domain.DateNames.clockCompact(
                            morningTime.hour, morningTime.minute, arabic
                        ),
                        tag = "row-morning-time",
                        divider = true,
                        chevron = true,
                        onClick = { page = SettingsPage.MORNING_TIME }
                    )
                }
                SettingsRow(
                    icon = Icons.Filled.Lock,
                    tint = TintSand,
                    label = stringResource(R.string.settings_app_lock),
                    value = stringResource(
                        if (appLock) R.string.settings_shown else R.string.settings_hidden
                    ),
                    tag = "row-app-lock",
                    divider = true,
                    chevron = false,
                    onClick = { onAppLock(!appLock) }
                )
                SettingsRow(
                    icon = Icons.Filled.CalendarMonth,
                    tint = TintTeal,
                    label = stringResource(R.string.settings_device_calendars),
                    value = stringResource(
                        if (deviceCalendars) R.string.settings_shown else R.string.settings_hidden
                    ),
                    tag = "row-device-calendars",
                    divider = true,
                    chevron = false,
                    onClick = { onDeviceCalendars(!deviceCalendars) }
                )
                if (deviceCalendars) {
                    SettingsRow(
                        icon = Icons.Filled.Remove,
                        tint = TintSand,
                        label = stringResource(R.string.settings_declined_events),
                        value = stringResource(
                            if (declinedShown) R.string.settings_shown else R.string.settings_hidden
                        ),
                        tag = "row-declined-events",
                        divider = true,
                        chevron = false,
                        onClick = { onDeclinedShown(!declinedShown) }
                    )
                }
                SettingsRow(
                    icon = Icons.Filled.DateRange,
                    tint = TintSand,
                    label = stringResource(R.string.settings_birthdays),
                    value = stringResource(
                        if (birthdays) R.string.settings_shown else R.string.settings_hidden
                    ),
                    tag = "row-birthdays",
                    divider = true,
                    chevron = false,
                    onClick = { onBirthdays(!birthdays) }
                )
                SettingsRow(
                    icon = Icons.Filled.Numbers,
                    tint = TintTeal,
                    label = stringResource(R.string.settings_week_numbers),
                    value = stringResource(
                        if (weekNumbers) R.string.settings_shown else R.string.settings_hidden
                    ),
                    tag = "row-week-numbers",
                    divider = true,
                    chevron = false,
                    onClick = { onWeekNumbers(!weekNumbers) }
                )
                SettingsRow(
                    icon = Icons.Filled.Vibration,
                    tint = TintSand,
                    label = stringResource(R.string.settings_haptics),
                    value = stringResource(
                        if (haptics) R.string.settings_shown else R.string.settings_hidden
                    ),
                    tag = "row-haptics",
                    divider = true,
                    chevron = false,
                    onClick = { onHaptics(!haptics) }
                )
                SettingsRow(
                    icon = Icons.Filled.DateRange,
                    tint = TintSand,
                    label = stringResource(R.string.settings_default_duration),
                    value = durationLabel(defaultDuration, arabic),
                    tag = "row-default-duration",
                    divider = true,
                    chevron = true,
                    onClick = { page = SettingsPage.DEFAULT_DURATION }
                )
                SettingsRow(
                    icon = Icons.Filled.CalendarMonth,
                    tint = TintTeal,
                    label = stringResource(R.string.settings_default_screen),
                    value = stringResource(defaultScreenLabel(defaultScreen)),
                    tag = "row-default-screen",
                    divider = true,
                    chevron = true,
                    onClick = { page = SettingsPage.DEFAULT_SCREEN }
                )
                SettingsRow(
                    icon = Icons.Filled.GridView,
                    tint = TintSand,
                    label = stringResource(R.string.settings_month_display),
                    value = stringResource(monthDensity.labelRes),
                    tag = "row-month-display",
                    divider = true,
                    chevron = true,
                    onClick = { page = SettingsPage.MONTH_DISPLAY }
                )
                SettingsRow(
                    icon = Icons.Filled.CalendarMonth,
                    tint = TintViolet,
                    label = stringResource(R.string.settings_primary_calendar),
                    value = stringResource(primaryCalendar.labelRes),
                    tag = "row-primary-calendar",
                    divider = true,
                    chevron = true,
                    onClick = { page = SettingsPage.PRIMARY_CALENDAR }
                )
                SettingsRow(
                    icon = Icons.Filled.Tune,
                    tint = inkTint(),
                    label = stringResource(R.string.settings_hijri_date),
                    value = stringResource(HijriAdjustmentSetting.labelRes(hijriAdjustment)),
                    tag = "row-hijri-date",
                    divider = true,
                    chevron = true,
                    onClick = { page = SettingsPage.HIJRI_DATE }
                )
                SettingsRow(
                    icon = Icons.Filled.DateRange,
                    tint = TintViolet,
                    label = stringResource(R.string.settings_icon),
                    value = stringResource(
                        if (iconMode == com.shoughi.calendar.IconMode.FIXED) R.string.icon_fixed
                        else R.string.icon_date
                    ),
                    tag = "row-icon",
                    divider = true,
                    chevron = false,
                    onClick = {
                        onIconMode(
                            if (iconMode == com.shoughi.calendar.IconMode.FIXED) {
                                com.shoughi.calendar.IconMode.DATE
                            } else {
                                com.shoughi.calendar.IconMode.FIXED
                            }
                        )
                    }
                )
                SettingsRow(
                    icon = Icons.Filled.Notifications,
                    tint = TintTeal,
                    label = stringResource(R.string.settings_today_notification),
                    value = stringResource(
                        if (todayNotification) R.string.settings_shown else R.string.settings_hidden
                    ),
                    tag = "row-today-notification",
                    divider = true,
                    chevron = false,
                    onClick = { onTodayNotification(!todayNotification) }
                )
                // Under the line it belongs to, and only while that line is on: a lock-screen row
                // with nothing to put on the lock screen is a row that lies.
                if (todayNotification) {
                    SettingsRow(
                        icon = Icons.Filled.Lock,
                        tint = TintSand,
                        label = stringResource(R.string.settings_lock_screen),
                        value = stringResource(
                            if (lockScreen) R.string.settings_shown else R.string.settings_hidden
                        ),
                        tag = "row-lock-screen",
                        divider = true,
                        chevron = false,
                        onClick = { onLockScreen(!lockScreen) }
                    )
                }
                SettingsRow(
                    icon = Icons.Filled.Language,
                    tint = inkTint(),
                    label = stringResource(R.string.settings_world_clock),
                    // A bare number read as a stray dot on the row; the row says what the number is,
                    // and says so in words when there is nothing to count.
                    value = if (worldCities.isEmpty()) {
                        stringResource(R.string.world_clock_none)
                    } else {
                        stringResource(
                            R.string.world_clock_count,
                            com.shoughi.calendar.domain.DateNames.digits(worldCities.size, arabic)
                        )
                    },
                    tag = "row-world-clock",
                    divider = true,
                    chevron = true,
                    onClick = { page = SettingsPage.WORLD_CLOCK }
                )
            }

            // ---- language -----------------------------------------------------------------
            SectionHeader(stringResource(R.string.settings_language))
            SettingsCard {
                SettingsRow(
                    icon = Icons.Filled.Language,
                    tint = TintTeal,
                    label = stringResource(R.string.settings_language),
                    value = stringResource(
                        if (arabic) R.string.language_arabic else R.string.language_english
                    ),
                    tag = "row-language",
                    divider = false,
                    chevron = true,
                    onClick = { page = SettingsPage.LANGUAGE }
                )
                // The digits are a choice only inside Arabic: an English interface is written in
                // Western digits whatever this says, so offering the choice there offers nothing.
                if (arabic) SettingsRow(
                    icon = Icons.Filled.Numbers,
                    tint = TintSand,
                    label = stringResource(R.string.settings_digits),
                    value = stringResource(
                        if (digits == com.shoughi.calendar.DigitStyle.ARABIC_INDIC) R.string.digits_short_arabic
                        else R.string.digits_short_western
                    ),
                    tag = "row-digits",
                    divider = true,
                    chevron = true,
                    onClick = { page = SettingsPage.DIGITS }
                )
            }

            // ---- font ---------------------------------------------------------------------
            SectionHeader(stringResource(R.string.settings_font))
            SettingsCard {
                SettingsRow(
                    icon = Icons.Filled.TextFields,
                    tint = TintViolet,
                    label = stringResource(R.string.settings_font),
                    value = font.label,
                    tag = "row-font",
                    divider = false,
                    chevron = true,
                    labelFamily = FontFamily(androidx.compose.ui.text.font.Font(font.familyRes)),
                    onClick = { page = SettingsPage.FONT }
                )
            }

            // ---- backup -------------------------------------------------------------------
            SectionHeader(stringResource(R.string.settings_backup))
            SettingsCard {
                SettingsRow(
                    icon = Icons.Filled.CloudUpload,
                    tint = TintTeal,
                    label = stringResource(R.string.settings_backup_now),
                    tag = "backup-now",
                    divider = false,
                    chevron = true,
                    onClick = onBackup
                )
                SettingsRow(
                    icon = Icons.Filled.Refresh,
                    tint = TintSand,
                    label = stringResource(R.string.settings_auto_backup),
                    value = stringResource(
                        if (autoBackup) R.string.settings_shown else R.string.settings_hidden
                    ),
                    tag = "row-auto-backup",
                    divider = true,
                    chevron = false,
                    onClick = { onAutoBackup(!autoBackup) }
                )
                SettingsRow(
                    icon = Icons.Filled.SettingsBackupRestore,
                    tint = TintSand,
                    label = stringResource(R.string.settings_restore),
                    tag = "restore-now",
                    divider = true,
                    chevron = true,
                    onClick = onRestore
                )
                SettingsRow(
                    icon = Icons.Filled.DateRange,
                    tint = TintViolet,
                    label = stringResource(R.string.settings_export_ics),
                    tag = "export-ics",
                    divider = true,
                    chevron = true,
                    onClick = onExportIcs
                )
                SettingsRow(
                    icon = Icons.Filled.DateRange,
                    tint = TintTeal,
                    label = stringResource(R.string.settings_import_ics),
                    tag = "import-ics",
                    divider = true,
                    chevron = true,
                    onClick = onImportIcs
                )
            }
            // Only the outcome of a press, never a standing explanation: it is the one thing on the
            // sheet that is feedback rather than prose, and without it a backup says nothing back.
            if (backupStatus != null) Footnote(backupStatus, tag = "backup-status")

            // ---- google ---------------------------------------------------------------
            SectionHeader(stringResource(R.string.settings_google))
            SettingsCard {
                SettingsRow(
                    icon = Icons.Filled.CloudUpload,
                    tint = TintTeal,
                    label = stringResource(R.string.settings_google_sync),
                    value = when (googleState) {
                        is com.shoughi.calendar.google.GoogleAuth.State.SignedIn -> googleState.email
                        is com.shoughi.calendar.google.GoogleAuth.State.Working ->
                            stringResource(R.string.google_working)
                        is com.shoughi.calendar.google.GoogleAuth.State.Failed ->
                            stringResource(R.string.google_failed)
                        else -> stringResource(R.string.google_signed_out)
                    },
                    tag = "row-google-sync",
                    divider = false,
                    chevron = true,
                    onClick = { page = SettingsPage.GOOGLE_SYNC }
                )
            }

            // ---- about --------------------------------------------------------------------
            SectionHeader(stringResource(R.string.settings_about))
            SettingsCard {
                SettingsRow(
                    icon = Icons.Filled.Refresh,
                    tint = TintTeal,
                    label = stringResource(R.string.update_check_now),
                    tag = "row-check-update",
                    divider = true,
                    chevron = false,
                    onClick = onCheckForUpdate
                )
                SettingsRow(
                    icon = Icons.Filled.Info,
                    tint = inkTint(),
                    label = stringResource(R.string.about_row),
                    tag = "about-row",
                    divider = false,
                    chevron = true,
                    onClick = { showAbout = true }
                )
            }
        }

        // ---- the pages behind the rows ----------------------------------------------------
        SettingsPage.GOOGLE_SYNC -> OptionPage(
            title = stringResource(R.string.settings_google_sync),
            onBack = { page = SettingsPage.ROOT }
        ) {
            SettingsCard {
                when (val state = googleState) {
                    is com.shoughi.calendar.google.GoogleAuth.State.SignedIn -> {
                        SettingsRow(
                            label = state.email,
                            value = stringResource(R.string.google_connected),
                            tag = "google-account",
                            divider = false,
                            onClick = {}
                        )
                        SettingsRow(
                            label = stringResource(R.string.google_sync_now),
                            tag = "google-sync-now",
                            divider = true,
                            onClick = onSyncNow
                        )
                        SettingsRow(
                            label = stringResource(R.string.google_sign_out),
                            tag = "google-sign-out",
                            divider = true,
                            onClick = { com.shoughi.calendar.google.GoogleAuth.signOut(settingsContext) }
                        )
                    }
                    else -> SettingsRow(
                        label = stringResource(R.string.google_sign_in),
                        tag = "google-sign-in",
                        divider = false,
                        chevron = true,
                        onClick = {
                            activity?.let { host ->
                                com.shoughi.calendar.google.GoogleAuth.signIn(host) { sender ->
                                    googleResolution?.launch(
                                        androidx.activity.result.IntentSenderRequest.Builder(sender).build()
                                    )
                                }
                            }
                        }
                    )
                }
            }
            // No note about Google's "unverified app" screen: the app carries no explanatory prose,
            // and the sentence mixed Arabic with the English button names, which reads scrambled in
            // a right-to-left line. The Google screen speaks for itself.
            // What the last sync did, in counts rather than a sentence.
            if (syncStatus != null) Footnote(syncStatus, tag = "google-sync-status")
        }

        SettingsPage.WORLD_CLOCK -> OptionPage(
            title = stringResource(R.string.settings_world_clock),
            onBack = { page = SettingsPage.ROOT }
        ) {
            SettingsCard {
                // His own time first, then the cities he added in the order he added them.
                SettingsRow(
                    label = stringResource(R.string.world_clock_local),
                    value = com.shoughi.calendar.domain.DateNames.clock(
                        java.time.ZonedDateTime.now().hour,
                        java.time.ZonedDateTime.now().minute,
                        arabic
                    ),
                    tag = "world-clock-local",
                    divider = false,
                    onClick = {}
                )
                com.shoughi.calendar.domain.WorldClock.readings(
                    ids = worldCities, now = worldNow, arabic = arabic
                ).forEachIndexed { index, reading ->
                    SettingsRow(
                        label = reading.city.name(arabic),
                        value = reading.time + dayOffsetMark(reading.dayOffset),
                        tag = "world-clock-" + reading.city.id,
                        divider = true,
                        onClick = {}
                    )
                }
                SettingsRow(
                    icon = Icons.Filled.Add,
                    tint = inkTint(),
                    label = stringResource(R.string.world_clock_add),
                    tag = "world-clock-add",
                    divider = true,
                    chevron = true,
                    onClick = { page = SettingsPage.WORLD_CLOCK_ADD }
                )
            }
        }

        SettingsPage.WORLD_CLOCK_ADD -> OptionPage(
            title = stringResource(R.string.world_clock_add),
            onBack = { page = SettingsPage.WORLD_CLOCK }
        ) {
            SettingsCard {
                com.shoughi.calendar.domain.WorldCities.all.forEachIndexed { index, city ->
                    SettingsRow(
                        label = city.name(arabic),
                        chosen = worldCities.contains(city.id),
                        tag = "world-city-" + city.id,
                        divider = index > 0,
                        onClick = {
                            worldCities = com.shoughi.calendar.domain.WorldClockSetting
                                .toggle(settingsContext, city.id)
                        }
                    )
                }
            }
        }

        SettingsPage.THEME -> OptionPage(
            title = stringResource(R.string.settings_appearance),
            onBack = { page = SettingsPage.ROOT }
        ) {
            SettingsCard {
                listOf(
                    ThemeMode.AUTO to Icons.Filled.BrightnessAuto,
                    ThemeMode.LIGHT to Icons.Filled.Brightness7,
                    ThemeMode.DARK to Icons.Filled.Brightness4,
                    ThemeMode.BLACK to Icons.Filled.Contrast
                ).forEachIndexed { index, (value, icon) ->
                    SettingsRow(
                        label = stringResource(themeLabel(value)),
                        chosen = value == mode,
                        tag = "theme-${value.name}",
                        divider = index > 0,
                        onClick = {
                            onPick(value)
                            page = SettingsPage.ROOT
                        }
                    )
                }
            }
        }

        SettingsPage.WEEK_START -> OptionPage(
            title = stringResource(R.string.settings_week_start),
            onBack = { page = SettingsPage.ROOT }
        ) {
            SettingsCard {
                com.shoughi.calendar.ui.WeekStartSetting.offered().forEachIndexed { index, day ->
                    SettingsRow(
                        label = com.shoughi.calendar.domain.DateNames.weekday(day, arabic, short = false),
                        chosen = day == weekStart,
                        tag = "week-start-${day.name}",
                        divider = index > 0,
                        onClick = {
                            onWeekStart(day)
                            page = SettingsPage.ROOT
                        }
                    )
                }
            }
        }

        SettingsPage.MORNING_TIME -> OptionPage(
            title = stringResource(R.string.morning_summary_time),
            onBack = { page = SettingsPage.ROOT }
        ) {
            SettingsCard {
                // The hour, then the quarter hour: a summary at 7:05 is not a thing anyone asks for.
                SettingsRow(
                    label = "− " + com.shoughi.calendar.domain.DateNames.hourLabel(
                        morningTime.hour, arabic
                    ),
                    tag = "morning-hour-down",
                    divider = false,
                    onClick = {
                        onMorningTime(com.shoughi.calendar.domain.MorningSummaryTime.shift(morningTime, hours = -1))
                    }
                )
                SettingsRow(
                    label = "+ " + com.shoughi.calendar.domain.DateNames.hourLabel(
                        (morningTime.hour + 1) % 24, arabic
                    ),
                    tag = "morning-hour-up",
                    divider = true,
                    onClick = {
                        onMorningTime(com.shoughi.calendar.domain.MorningSummaryTime.shift(morningTime, hours = 1))
                    }
                )
                SettingsRow(
                    label = stringResource(R.string.morning_summary_time) + " · " +
                        com.shoughi.calendar.domain.DateNames.clockCompact(
                            morningTime.hour, morningTime.minute, arabic
                        ),
                    tag = "morning-time-value",
                    divider = true,
                    onClick = {
                        onMorningTime(com.shoughi.calendar.domain.MorningSummaryTime.shift(morningTime, minutes = 15))
                    }
                )
            }
        }

        SettingsPage.DEFAULT_DURATION -> OptionPage(
            title = stringResource(R.string.settings_default_duration),
            onBack = { page = SettingsPage.ROOT }
        ) {
            SettingsCard {
                EventDefaultsSetting.offered.forEachIndexed { index, minutes ->
                    SettingsRow(
                        label = durationLabel(minutes, arabic),
                        chosen = minutes == defaultDuration,
                        tag = "default-duration-$minutes",
                        divider = index > 0,
                        onClick = {
                            onDefaultDuration(minutes)
                            page = SettingsPage.ROOT
                        }
                    )
                }
            }
        }

        SettingsPage.DEFAULT_SCREEN -> OptionPage(
            title = stringResource(R.string.settings_default_screen),
            onBack = { page = SettingsPage.ROOT }
        ) {
            SettingsCard {
                DefaultScreenSetting.offered().forEachIndexed { index, screen ->
                    SettingsRow(
                        label = stringResource(defaultScreenLabel(screen)),
                        chosen = screen == defaultScreen,
                        tag = "default-screen-$screen",
                        divider = index > 0,
                        onClick = {
                            onDefaultScreen(screen)
                            page = SettingsPage.ROOT
                        }
                    )
                }
            }
        }

        SettingsPage.WIDGET_STYLE -> OptionPage(
            title = stringResource(R.string.settings_widget_style),
            onBack = { page = SettingsPage.ROOT }
        ) {
            SettingsCard {
                com.shoughi.calendar.widget.WidgetStyle.entries.forEachIndexed { index, value ->
                    SettingsRow(
                        label = stringResource(widgetStyleLabel(value)),
                        chosen = value == widgetStyle,
                        tag = "widget-style-${value.name}",
                        divider = index > 0,
                        onClick = {
                            widgetStyle = value
                            com.shoughi.calendar.widget.WidgetStyleSetting.set(settingsContext, value)
                            page = SettingsPage.ROOT
                        }
                    )
                }
            }
        }

        SettingsPage.MONTH_DISPLAY -> OptionPage(
            title = stringResource(R.string.settings_month_display),
            onBack = { page = SettingsPage.ROOT }
        ) {
            SettingsCard {
                MonthDensity.entries.forEachIndexed { index, value ->
                    SettingsRow(
                        label = stringResource(value.labelRes),
                        chosen = value == monthDensity,
                        tag = "density-${value.name}",
                        divider = index > 0,
                        onClick = {
                            onMonthDensity(value)
                            page = SettingsPage.ROOT
                        }
                    )
                }
            }
        }

        SettingsPage.PRIMARY_CALENDAR -> OptionPage(
            title = stringResource(R.string.settings_primary_calendar),
            onBack = { page = SettingsPage.ROOT }
        ) {
            SettingsCard {
                PrimaryCalendar.entries.forEachIndexed { index, value ->
                    SettingsRow(
                        label = stringResource(value.labelRes),
                        chosen = value == primaryCalendar,
                        tag = "primary-${value.name}",
                        divider = index > 0,
                        onClick = {
                            onPrimaryCalendar(value)
                            page = SettingsPage.ROOT
                        }
                    )
                }
            }
        }

        SettingsPage.HIJRI_DATE -> OptionPage(
            title = stringResource(R.string.settings_hijri_date),
            onBack = { page = SettingsPage.ROOT }
        ) {
            SettingsCard {
                StepperRow(
                    label = stringResource(R.string.settings_hijri_date),
                    value = stringResource(HijriAdjustmentSetting.labelRes(hijriAdjustment)),
                    valueTag = "hijri-adjustment-label",
                    minusTag = "hijri-minus",
                    plusTag = "hijri-plus",
                    divider = false,
                    onMinus = { onHijriAdjustment((hijriAdjustment - 1).coerceAtLeast(HijriAdjustmentSetting.MIN)) },
                    onPlus = { onHijriAdjustment((hijriAdjustment + 1).coerceAtMost(HijriAdjustmentSetting.MAX)) }
                )
            }
        }

        SettingsPage.LANGUAGE -> OptionPage(
            title = stringResource(R.string.settings_language),
            onBack = { page = SettingsPage.ROOT }
        ) {
            SettingsCard {
                com.shoughi.calendar.Language.entries.forEachIndexed { index, option ->
                    SettingsRow(
                        label = stringResource(
                            if (option == com.shoughi.calendar.Language.ARABIC) R.string.language_arabic
                            else R.string.language_english
                        ),
                        chosen = option == language,
                        tag = "language-${option.tag}",
                        divider = index > 0,
                        onClick = {
                            onLanguage(option)
                            page = SettingsPage.ROOT
                        }
                    )
                }
            }
        }

        SettingsPage.DIGITS -> OptionPage(
            title = stringResource(R.string.settings_digits),
            onBack = { page = SettingsPage.ROOT }
        ) {
            SettingsCard {
                com.shoughi.calendar.DigitStyle.entries.forEachIndexed { index, option ->
                    SettingsRow(
                        label = stringResource(
                            if (option == com.shoughi.calendar.DigitStyle.ARABIC_INDIC) R.string.digits_arabic
                            else R.string.digits_western
                        ),
                        chosen = option == digits,
                        tag = "digits-${option.key}",
                        divider = index > 0,
                        onClick = {
                            onDigits(option)
                            page = SettingsPage.ROOT
                        }
                    )
                }
            }
        }

        SettingsPage.FONT -> OptionPage(
            title = stringResource(R.string.settings_font),
            onBack = { page = SettingsPage.ROOT }
        ) {
            SettingsCard {
                com.shoughi.calendar.AppFont.entries.forEachIndexed { index, option ->
                    SettingsRow(
                        label = option.label,
                        chosen = option == font,
                        tag = "font-${option.key}",
                        divider = index > 0,
                        labelFamily = FontFamily(androidx.compose.ui.text.font.Font(option.familyRes)),
                        onClick = {
                            onFont(option)
                            page = SettingsPage.ROOT
                        }
                    )
                }
            }
        }
    }

    if (showAbout) {
        AboutDialog(
            // The build's own name carries "preview" so it installs beside the old app; inside the
            // app the name is just the app's, with no qualifier.
            appName = stringResource(R.string.about_app_title),
            version = version.takeIf { it.isNotBlank() }?.let { stringResource(R.string.about_version, it) },
            credit = creditLine(
                nameColor = MaterialTheme.colorScheme.primary,
                template = stringResource(R.string.about_credit),
                name = stringResource(R.string.about_developer)
            ),
            close = stringResource(R.string.close),
            licences = stringResource(R.string.about_licences),
            onDismiss = { showAbout = false }
        )
    }
}

/** Which screen the sheet is showing: the list of rows, or the page one of them opens. */
private enum class SettingsPage {
    ROOT, THEME, WEEK_START, MORNING_TIME, DEFAULT_DURATION, DEFAULT_SCREEN, MONTH_DISPLAY, PRIMARY_CALENDAR, HIJRI_DATE, LANGUAGE, DIGITS, FONT,
    WIDGET_STYLE, WORLD_CLOCK, WORLD_CLOCK_ADD, GOOGLE_SYNC
}

/** "ساعة", "نصف ساعة", "ساعتين": a length in the words a person uses for it. */
/** The same words in the app's own digits: English reads "45 minutes", Arabic reads «٤٥ دقيقة». */
@Composable
private fun durationLabel(minutes: Int, arabic: Boolean): String = when (minutes) {
    30 -> stringResource(R.string.duration_half_hour)
    60 -> stringResource(R.string.duration_hour)
    90 -> stringResource(R.string.duration_hour_half)
    120 -> stringResource(R.string.duration_two_hours)
    else -> stringResource(R.string.duration_minutes, com.shoughi.calendar.domain.DateNames.digits(minutes, arabic))
}

/** The name of a screen in the tabs' own words, so the setting and the tab row agree. */
@androidx.annotation.StringRes
private fun defaultScreenLabel(screen: Int): Int = when (screen) {
    DefaultScreenSetting.WEEK -> com.shoughi.calendar.R.string.view_week
    DefaultScreenSetting.DAY -> com.shoughi.calendar.R.string.view_day
    DefaultScreenSetting.YEAR -> com.shoughi.calendar.R.string.view_year
    DefaultScreenSetting.AGENDA -> com.shoughi.calendar.R.string.view_agenda
    else -> com.shoughi.calendar.R.string.view_month
}

/** The name of the theme on the root row: what the setting is set to, not what it could be. */
@androidx.annotation.StringRes
/** "غدًا" or "أمس" beside a city whose date is not the phone's date. */
@Composable
private fun dayOffsetMark(offset: Int): String = when {
    offset > 0 -> " · " + stringResource(R.string.world_clock_tomorrow)
    offset < 0 -> " · " + stringResource(R.string.world_clock_yesterday)
    else -> ""
}

/** The activity behind a context, for the calls that need one - sign-in among them. */
private fun android.content.Context.findActivity(): android.app.Activity? {
    var context = this
    while (context is android.content.ContextWrapper) {
        if (context is android.app.Activity) return context
        context = context.baseContext
    }
    return null
}

/** The old app's three widget treatments, named the way it named them. */
private fun widgetStyleLabel(style: com.shoughi.calendar.widget.WidgetStyle): Int = when (style) {
    com.shoughi.calendar.widget.WidgetStyle.CLEAR -> R.string.widget_style_clear
    com.shoughi.calendar.widget.WidgetStyle.LIGHT -> R.string.widget_style_light
    com.shoughi.calendar.widget.WidgetStyle.NASKH -> R.string.widget_style_naskh
}

private fun themeLabel(mode: ThemeMode): Int = when (mode) {
    ThemeMode.AUTO -> R.string.settings_auto
    ThemeMode.LIGHT -> R.string.settings_light
    ThemeMode.DARK -> R.string.settings_dark
    ThemeMode.BLACK -> R.string.settings_black
}

/**
 * A page behind a row: a bar at the top with the way back and the setting's own name, then the
 * choices. The bar carries the title because the tab underneath has none of its own.
 */
@Composable
private fun OptionPage(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings-back")) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp),
            content = content
        )
    }
}

// ---- the pieces the sheet is built from ------------------------------------------------------

/** The four colours the leading icons are drawn in: one per topic, so a row is recognised by shape. */
private val TintTeal = Color(0xFF0E7C74)
private val TintSand = Color(0xFFB4650A)
private val TintViolet = Color(0xFF5B5BD6)
private val TintInk = Color(0xFF4A4640)
private val TintInkDark = Color(0xFFCFC9BD)

/**
 * The ink tint, lifted on a dark page: the warm dark grey that reads on cream all but vanishes on
 * the dark surface, so the rows that wear it take a light grey instead.
 */
@Composable
private fun inkTint(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) TintInkDark else TintInk

/** A topic's heading: small, grey, and above the card rather than inside it. */
@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 20.dp, bottom = 7.dp),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** One rounded card holding a topic's rows. */
@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/** The line under a card that explains it, or says what the last action did. */
@Composable
private fun Footnote(text: String, tag: String? = null) {
    Text(
        text = text,
        modifier = Modifier
            .padding(start = 28.dp, end = 28.dp, top = 7.dp)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** The hairline between two rows, inset past the icon so it starts at the label. */
@Composable
private fun RowDivider(inset: androidx.compose.ui.unit.Dp = 56.dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = inset)
            .height(1.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    )
}

/** The leading icon, in a small rounded square tinted with its topic's colour. */
@Composable
private fun LeadingIcon(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .background(tint.copy(alpha = 0.14f), RoundedCornerShape(7.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp), tint = tint)
    }
}

/**
 * A row: the icon, the setting's name and its explanation, and on the right whatever the row does —
 * a tick when it is the chosen one, a chevron when it opens something, a value when it shows one.
 */
@Composable
private fun SettingsRow(
    icon: ImageVector? = null,
    tint: Color? = null,
    label: String,
    chosen: Boolean = false,
    tag: String,
    divider: Boolean,
    value: String? = null,
    chevron: Boolean = false,
    labelFamily: FontFamily? = null,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (divider) RowDivider(inset = if (icon != null) 56.dp else 16.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag)
                .semantics { selected = chosen },
            color = MaterialTheme.colorScheme.surface,
            onClick = onClick
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (icon != null && tint != null) LeadingIcon(icon, tint)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = labelFamily ?: MaterialTheme.typography.bodyLarge.fontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (value != null && !chosen) Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                when {
                    chosen -> Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    chevron -> Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** A number with a minus and a plus either side of it, the way the phone steps a value. */
@Composable
private fun StepperRow(
    icon: ImageVector? = null,
    tint: Color? = null,
    label: String,
    value: String,
    valueTag: String,
    minusTag: String,
    plusTag: String,
    divider: Boolean = true,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    if (divider) RowDivider()
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 11.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (icon != null && tint != null) LeadingIcon(icon, tint)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
    // The stepper sits under its name rather than beside it: beside it, "التاريخ الهجري" had no room
    // and broke into three lines at 320dp.
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = value,
            modifier = Modifier.weight(1f).testTag(valueTag),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        IconButton(onClick = onMinus, modifier = Modifier.testTag(minusTag)) {
            Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onPlus, modifier = Modifier.testTag(plusTag)) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * The credit line: the sentence in the text's own colour, the developer's name in the app's own
 * teal.
 *
 * It was a system blue of its own, and a blue in a cream and teal app reads as a link to somewhere.
 * A credit is not something to press, and nothing here is pressable, so the name wears the colour
 * the app already uses for the thing it is pointing at.
 */
private fun creditLine(template: String, name: String, nameColor: Color): AnnotatedString = buildAnnotatedString {
    val marker = template.indexOf("%1\$s")
    if (marker < 0) {
        append(template)
        return@buildAnnotatedString
    }
    append(template.substring(0, marker))
    pushStyle(SpanStyle(color = nameColor))
    append(name)
    pop()
    append(template.substring(marker + 4))
}

/**
 * About, in its own window. Every word is read in the sheet's composition and passed in, because a
 * dialog's own context is the activity's and would answer in the phone's language, not the app's.
 */
@Composable
private fun AboutDialog(
    appName: String,
    version: String?,
    credit: AnnotatedString,
    close: String,
    licences: String,
    onDismiss: () -> Unit
) {
    var showLicences by remember { mutableStateOf(false) }
    if (showLicences) {
        LicencesDialog(title = licences, close = close, onDismiss = { showLicences = false })
        return
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(close, color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = { showLicences = true }) {
                Text(licences, color = MaterialTheme.colorScheme.primary)
            }
        },
        title = { Text(appName, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column {
                if (version != null) Text(
                    version,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Who made it, with the name in the app's teal and the words around it in the
                // text's own colour.
                Text(credit, modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    )
}

/** The font a licence file belongs to, as the font is named on the phone. */
private fun licenceFontName(file: String): String = when (file.substringBefore('.')) {
    "ibm-plex" -> "IBM Plex Sans Arabic"
    "almarai" -> "Almarai"
    "cairo" -> "Cairo"
    "inter" -> "Inter"
    else -> file.substringBefore('.').replaceFirstChar { it.uppercase() }
}

/**
 * The font licences, read from the files shipped inside the APK rather than from a line of text on
 * the About screen. The files are the licence as its authors publish it, so the attribution travels
 * with the app exactly as the OFL asks.
 */
@Composable
private fun LicencesDialog(title: String, close: String, onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val text = remember {
        runCatching {
            context.assets.list("licenses").orEmpty().sorted().joinToString("\n\n") { name ->
                licenceFontName(name) + "\n\n" +
                    context.assets.open("licenses/" + name).bufferedReader().readText()
            }
        }.getOrDefault("")
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(close, color = MaterialTheme.colorScheme.primary)
            }
        },
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            androidx.compose.foundation.rememberScrollState().let { scroll ->
                // The licence is English prose: it is laid out left to right and left aligned even
                // in an Arabic interface, or every line breaks against the wrong margin.
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides
                        androidx.compose.ui.unit.LayoutDirection.Ltr
                ) {
                    Text(
                        text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(scroll),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start
                    )
                }
            }
        }
    )
}
