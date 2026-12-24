# The frames the phone takes for us

The screens tour (`ScreensTourTest`) photographs the app so a change can be looked at instead of
argued about. It writes each picture into the app's own files directory, and the gate's evidence
step pulls them off the emulator.

## Where the picture comes from

- A page with one window is captured from the app's own root. That is every page without a sheet
  open, and it is the only route that cannot pick up something the system is drawing on top.
- A sheet or a dialog is a second window, and the framebuffer is the only route to it.

## What does not work on the CI emulator

The emulator draws in software and its launcher, Quickstep, gives up under the load. Its
"isn't responding" box is a system window: it landed across the middle of the year page, it
swallowed the taps that open the calendars sheet, and its window was the second root a theme test
tripped over. `hide_error_dialogs`, force-stopping the launcher, and turning the launcher off were
all tried; the box still appears on a loaded run.

For the same reason the framebuffer sometimes returns nothing at all for a second window: the
widget-style, about and calendars frames come back at 94 to 101 bytes on some runs. The tour now
refuses to save a frame that is empty or identical to the one before it, so a run that could not
photograph a sheet is red and says why, instead of putting a blank or a stale picture where evidence
should be.

The screens themselves are photographed correctly whenever the emulator is behaving: the year page
with the Hijri numbers under the Gregorian ones and no band under December, and the calendars sheet
with المناسبات الدينية and المناسبات الوطنية, were both taken this way.

## What to do when a frames run is red

Re-run it. The failure is the emulator's, not the app's, and the log line names the frame that came
back empty. Do not make the tour tolerate an empty frame: a picture of nothing is worse than a
missing picture, because it looks like proof.
