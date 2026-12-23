# Carrying the old app's widgets across

The old app is `alymuhammad1995/SH-Calendar` (checked at 2.16.39, commit cf13ba6). Its widgets are
the reference: the new app must match them, not redesign them. This note is the map from the old
source to this one, so the port is a translation and not a guess.

## What the old app has

Six providers, three shapes in two calendars each:

| shape  | Hijri provider        | Gregorian provider        | size            | resize             |
|--------|-----------------------|---------------------------|-----------------|--------------------|
| month  | `WidgetMonth`         | `WidgetMonthGreg`         | 110dp x 110dp, 2 cells | horizontal + vertical |
| square | `WidgetSquare`        | `WidgetSquareGreg`        | 110dp x 110dp, 2 cells | none          |
| strip  | `WidgetStrip`         | `WidgetStripGreg`         | 110dp x 40dp, 4 cells  | horizontal    |

All six refresh every 30 minutes (`updatePeriodMillis="1800000"`) and also on the app's own
broadcast. The drawing lives in `WidgetSupport.java` (382 lines); each provider is a thin
`onUpdate` that hands its ids to it.

Layouts are `res/layout/widget_{month,square,strip}_s{0,1,2}.xml`, with `_a` (light) and `_n`
(dark) variants of each, so a style is chosen by the app's theme style setting and then drawn on
the card the theme's mode asks for. `WidgetTheme.java` decides dark against black. The Arabic face
follows the app's font pairing through `Fonts.face(Settings.fontPair(context))`.

## What this app has today

Four providers of its own design: month (250dp x 110dp), day (40dp x 40dp), strip (250dp x 40dp)
and a line. They are drawn by `widget/ShCalendar*Widget.kt` from Compose-independent RemoteViews
built in `widget/WidgetContent.kt` and `PublishedMonthGrid.kt`.

## The port

1. Copy the old layouts and their `_a` / `_n` variants into `res/layout/`, and the six
   `res/xml/widget_*_info.xml` files verbatim (sizes, resize modes, 30-minute refresh).
2. Translate `WidgetSupport.java` to `widget/OldWidgetSupport.kt`, keeping its drawing decisions:
   the tile, the red day word, the Gregorian and Hijri lines, the digits setting, the font pairing
   and the dark/black card. Nothing in it is redesigned.
3. Replace the four current providers with the six old ones in the manifest, under the old names,
   and keep the app's own `refreshAll` entry point so a settings change still redraws everything.
4. Delete the four new-design widgets once the six old ones render, so there is one widget set.
5. Capture each of the six, in both languages, both theme modes, on the emulator, before calling
   the item done.
