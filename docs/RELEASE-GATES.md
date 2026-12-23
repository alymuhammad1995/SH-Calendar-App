# Release gates

Two gates stand between a build and Aly's phone. Neither may be skipped, and neither may be
satisfied by a fresh install when the question is about upgrading.

## Identity on record

- Application ID: `com.shoughi.calendar`
- Legacy app (installed on his phone): `com.aly.hijricalendar`, version 2.16.39 (versionCode 67),
  signer certificate SHA-256 `441c8aea05d0141c8b722a6f284f32c88a8dd62adbe6a22bf41a829d484a2de4`.
- Signer today: debug builds are signed with the machine's debug keystore, certificate SHA-256
  `80db5e59c9023eaaef8a4982d7618e0ca2e04e48aaf367449d3c11c547b799e8`, valid to 11 December 2056.
  Neither key is in this repository: it is public, and a key in a public repository lets anyone sign
  an APK that Android installs as an upgrade over someone's data. `docs/SIGNING.md` says where both
  keys live and what each one is for.

- **A release keystore for this app exists as of 23 December 2026**, generated here because the
  decision was delegated: RSA 4096, alias `sh-calendar`, valid to 10 May 2054, certificate SHA-256
  `DA:7D:C8:5D:13:32:76:94:13:A3:AD:5A:05:CF:7C:44:6A:44:65:4C:7C:8B:83:26:3C:ED:07:88:FC:1E:6E:49`.
  It is kept **outside the repository** at `/home/sandbox/keys/sh-calendar-release.jks`, with its
  passwords in `/home/sandbox/keys/release.properties` (mode 600), and copies of both at
  `/workspace/sh-calendar-keys/` and `/downloads/keystore/`. It is never committed: a signing key in
  a git history is a key that can be stolen and used to sign a build that is not his.
  The first build signed with it is the first publish, and from that moment the key cannot change
  without every user uninstalling. Until then a build handed to him for testing is still signed with
  the install key above, so it upgrades over what is already on his phone.

## Gate 1 - before the first APK reaches him

1. The application ID differs from `com.aly.hijricalendar`, so both apps install side by side.
2. The preview build is visually distinguishable from the legacy icon and name.
3. Side-by-side installation is proven on a phone that already has the legacy app installed, and
   the legacy app is untouched afterwards.

The proof is `scripts/gate1.sh`: it refuses to run unless the legacy app is already on the phone,
installs this build beside it, checks both packages are present, launches both, and runs the
instrumented suite on the device. One command, and it fails loudly at the step that failed.

**Status: written, run on CI emulators, not yet green.** The machine this app is built on has no
device, no emulator, no `/dev/kvm` and 2 GB of RAM, so the gate runs on GitHub Actions instead:
`.github/workflows/gate1.yml`, one job per API level (24 and 34), installing the legacy APK beside
this build, launching both, and running the whole instrumented suite.

Two rules came out of running it:

- **A red suite may not look green.** The emulator action can hand back a green step while tests
  failed inside it, so a final step reads the JUnit results the run produced and fails the job on any
  failure, error, or short count. "Nothing ran" is red too.
- **A skipped gate is not a proven gate.** `LiveSyncGateTest` fails when it was told to prove the
  gate and has no token, and `.github/workflows/live-sync.yml` fails the run when the gate skipped.

What has actually been proven on the emulator: the app installs beside the legacy app, both launch,
and the instrumented suite has run end to end on API 34 (33 tests, one of them the live gate skipping
itself for want of a token). The suite has not yet had a run with zero failures.

**Gate 1 result, 23 December 2026: green on both API levels.** Run
`https://github.com/alymuhammad1995/SH-Calendar-App/actions/runs/51388614644` on commit `93f91dc`:
API 24 and API 34, 0 failures, one skip on each (the live gate skipping itself while Gate 1 was the
question). The legacy APK came from its own release with its SHA-256 checked, installed beside this
build, both apps launched, and the whole instrumented suite ran.

**Live-sync gate result, 23 December 2026: green.** Run
`https://github.com/alymuhammad1995/SH-Calendar-App/actions/runs/51397335047` on commit `f4c3793`:
the gate created a calendar of its own, created an event in it, took an edit made on Google, kept a
weekly series as one series, deleted an event here so the deletion reached Google, took a deletion
made on Google, and deleted the test calendar afterwards. Nothing outside that calendar was touched,
and his real calendars were never written to. One test, 0 failures, 0 skips.

What those two gates do **not** prove: the app's own sign-in screen on his phone, which no emulator
can prove for him, and anything about a release build, which waits for his word.

**Account note (23 December 2026):** the private repository's Actions minutes ran out and the
account's spending limit is zero, so the gates moved to the public repository `SH-Calendar-App`,
where Actions is free. That is also why no signing key and no copy of the old app's APK is in the
tree: `docs/SIGNING.md` records where both keys live.

**Blocked on the account, not the code (23 December 2026):** GitHub stopped starting jobs, saying
"recent account payments have failed or your spending limit needs to be increased". Until that is
settled on the account neither gate can run, and nothing may be reported as green on the strength of
a run that did not happen.

## Gate 2 - before the first publish of this app

This build is a separate app, not a replacement for the legacy one: his own spec says so, and gate 1
exists because the two are meant to sit side by side. Replacing the legacy app in place is not this
app's job, so the legacy signer is not this app's signer. (The legacy key does exist, in a private
folder in his own Google Drive; it is simply not the key this app needs.)

**Status: blocked on a decision that is Aly's.** Publishing this app needs a signing key of its own,
and nobody else can choose it for him:

- A signing key is permanent from the first publish. Changing it afterwards means every user must
  uninstall and reinstall, and any data on the phone goes with the uninstall.
- The key must be generated and stored by him, or generated here and handed to him to keep, and that
  choice is his.
- Nothing is created, signed or published until he decides.

What is already true and needs no key:

1. The app installs, runs and keeps its data through its own versioned database migrations, proven on
   both API levels.
2. The backup file round trip is proven on a device within one install: a backup restores what it
   held and nothing else.
3. The cross-install round trip is proven on the JVM, and it found two real defects the first time it
   ran: a missing note or place came back from a restore as the four letters `null`, because a JSON
   null read as text is a string, and a calendar's own default reminder was not in the file at all,
   so every restore quietly reset it to ten minutes. Both are fixed, and both are now covered on a
   device as well. `BackupAcrossInstallsTest` writes a database, exports it, deletes the database the
   way an uninstall does, restores into a brand new one and compares every field, then restores a
   second time to prove nothing is duplicated. What is still only proven on a device, not here, is
   Android's own uninstall step, which is the platform's behaviour rather than this app's code.
3. A fresh install proves nothing about migration and is not evidence for anything here.

## Key stability - his data has to survive every build he installs

Aly's instruction, relayed by main on 19 December 2026: "Plan for his data to survive in place ...
the signing key must stay the same across every build he installs from here until he decides
otherwise. A release key that cannot upgrade over a debug-signed install is a trap he would hit as
lost data."

He is right, and the trap is easy to walk into, so it is written down here as a rule rather than a
preference:

1. **The debug key is this app's key for now.** Every build handed to him is signed with the same
   key, the one already on his phone. Android upgrades an app only when the package name and the
   signing certificate both match; if either changes, the only way forward is an uninstall, and an
   uninstall takes his events with it.
2. **The keystore is part of the app's identity, not build noise.** It lives on the build machine at
   `~/.android/debug.keystore` and a copy is kept at
   `/downloads/keystore/sh-calendar-install-key.jks`. If the machine is rebuilt and the keystore is
   not carried over, the next build is a different app to Android and his preview cannot be upgraded.
   Before any build is handed over, its certificate is checked against the fingerprint above.
3. **The application ID stays `com.shoughi.calendar`.** A changed application ID is a different app
   too: it installs beside the preview with an empty database, which reads exactly like lost data.
4. **Version codes only go up.** Every build handed over carries a higher version code than the last
   one he installed, and the name says which build it is.
5. **A release key is a decision for Aly, brought with the migration path written out**: what happens
   to the events on his phone, how they leave the old install, how they arrive in the new one, and
   what he does with the file. It is never a quiet switch, and it is never made to "tidy up" signing.

The way out is proven before it is needed, not after: a backup exported from one install, the app
removed, a fresh install of the next build, and that backup restored, with events, places, notes,
repeats and reminders all intact. Verified with disposable data, never with his.

## Two deliberate differences, on purpose

Comparing every screen against Google Calendar and Apple Calendar turns up two places where this app
does not behave like them. Neither is a gap to close, and both are here so nobody "fixes" them later.

1. **Hijri is the calendar it reads first, and it now is one.** (Rewritten 23 December 2026: the
   paragraph that stood here described the app before the Hijri work landed, and every claim in it
   is now false.)
   Google and Apple treat a Hijri calendar as a second calendar you subscribe to and switch on.
   This app carries the Hijri date on every date it shows, and it can be the primary calendar: the
   month grid draws Hijri months with the Gregorian day small under them, the agenda, the year page
   and all six widgets follow the same choice, and a monthly or yearly repeat can count in Hijri
   months and years, so "every Ramadan" is expressible. The conversion is Umm al-Qura from the
   platform's own tables, tested day by day across a whole year.

   The sighting adjustment is a real setting: a row in Settings with a stepper for one or two days
   either way, saved in preferences, carried in the backup file, honoured by the widgets and by the
   repeat engine, and covered by tests for the setting itself and for every place it reaches.

2. **The theme is a setting in the app, not a copy of the phone.** Google and Apple both follow the
   system light or dark switch and offer no third answer. Here the theme is chosen in settings -
   light, dark, black, or follow the phone - and the choice survives a restart, because a black
   theme on an OLED phone is a battery decision that belongs to the person holding it.

## Scope decision: what an event holds

An event carries a title, a start, a length, a calendar, a repeat rule, reminders, a place and a
note. Invitees, attachments, travel time and video links are deliberately absent.

The reason, in Aly's words relayed by main on 19 December 2026: "Place and note, nothing else.
Invitees, attachments, travel time and video links are a different product and I am not taking them
on in this build."

This is a decision, not a gap. It should not be "fixed" by a later agent reading the comparison
against Google and Apple: those four things turn a personal calendar into a scheduling product, with
guest lists, replies, free/busy lookup and a server behind it. The comparison line that lists them
stays in the record as the reason this decision exists.
