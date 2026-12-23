import re

# --- 1. view model: the chosen density, persisted ---
p = "app/src/main/java/com/shoughi/calendar/ui/MonthViewModel.kt"
s = open(p).read()
old = """    var firstDayOfWeek by mutableStateOf(WeekStartSetting.get(application))
        private set"""
new = """    var firstDayOfWeek by mutableStateOf(WeekStartSetting.get(application))
        private set
    /** How much of each day the month grid shows: one indicator, one per event, or the titles. */
    var monthDensity by mutableStateOf(MonthDensitySetting.get(application))
        private set"""
assert old in s
s = s.replace(old, new)
old = """    fun changeWeekStart(day: DayOfWeek) {
        firstDayOfWeek = day
        WeekStartSetting.set(getApplication(), day)
    }"""
new = """    fun changeWeekStart(day: DayOfWeek) {
        firstDayOfWeek = day
        WeekStartSetting.set(getApplication(), day)
    }

    fun changeMonthDensity(density: MonthDensity) {
        monthDensity = density
        MonthDensitySetting.set(getApplication(), density)
    }"""
assert old in s
s = s.replace(old, new)
open(p, "w").write(s)
print("viewmodel ok")

# --- 2. settings sheet: a section of its own, next to the theme and the week start ---
p = "app/src/main/java/com/shoughi/calendar/ui/SettingsSheet.kt"
s = open(p).read()
old = """    weekStart: java.time.DayOfWeek = java.time.DayOfWeek.SATURDAY,
    onWeekStart: (java.time.DayOfWeek) -> Unit = {},"""
new = """    weekStart: java.time.DayOfWeek = java.time.DayOfWeek.SATURDAY,
    onWeekStart: (java.time.DayOfWeek) -> Unit = {},
    monthDensity: MonthDensity = MonthDensity.COMPACT,
    onMonthDensity: (MonthDensity) -> Unit = {},"""
assert old in s
s = s.replace(old, new)
# append the density section at the end of the sheet's Column, before its closing brace
marker = "        Spacer(Modifier.height(12.dp))\n    }\n}"
assert marker in s, s[-600:]
s = s.replace(marker, """        Spacer(Modifier.height(16.dp))
        Text(
            text = "عرض الشهر",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "ما يظهر تحت كل يوم في شبكة الشهر",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        MonthDensity.entries.forEach { value ->
            val chosen = value == monthDensity
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .testTag("density-${value.name}"),
                shape = RoundedCornerShape(12.dp),
                color = if (chosen) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                onClick = { onMonthDensity(value) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = value.arabic,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = value.hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (chosen) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}""")
open(p, "w").write(s)
print("settings sheet ok")

# --- 3. host: pass the density down and the picker in ---
p = "app/src/main/java/com/shoughi/calendar/ui/CalendarScreen.kt"
s = open(p).read()
old = """                weekStart = viewModel.firstDayOfWeek,
                onWeekStart = { viewModel.changeWeekStart(it) },"""
new = """                weekStart = viewModel.firstDayOfWeek,
                onWeekStart = { viewModel.changeWeekStart(it) },
                monthDensity = viewModel.monthDensity,
                onMonthDensity = viewModel::changeMonthDensity,"""
assert old in s
s = s.replace(old, new)
old = """            0 -> MonthScreenContent(
                month = month,
                selectedDate = selectedDate,
                firstDayOfWeek = firstDayOfWeek,"""
new = """            0 -> MonthScreenContent(
                month = month,
                selectedDate = selectedDate,
                firstDayOfWeek = firstDayOfWeek,
                density = density,"""
assert old in s
s = s.replace(old, new)
open(p, "w").write(s)
print("host ok")
