# AGENT.md - memory for the next session

## Release check 0.29.2 (2027-01-01, flip burst time budget)
- Evidence: owner's log: screen-off ticks 0.15 s, screen-on ticks 3.7-4.3 s (snapshot at :00.1, final push at :03.9); sends are 1-2 ms, renders ~20 ms, so the time is in the animation frames (unlogged, ~0.2 s each, likely launcher / binder back-pressure with 1.4 MB bitmaps while it is visible). Fix: wall-clock budget + frame skipping. Not verifiable here: how many frames are skipped on the phone (see `flip burst took` in the log); if the animation turns out choppy the next step is smaller frame bitmaps (only the changed card region) or a TextClock-only mode without animation.

## Release check 0.29.1 (2026-12-31, partial updates for the system clock)
- Hypothesis (not provable here): re-sending the full RemoteViews each minute / screen-on makes the launcher rebuild the TextClock view; partial updates avoid it. Added `pushed widget` timing log. If the owner still sees ~2 s, the log shows `render` vs `send` (bitmap size, up to 1.6 MP = 6 MB ARGB through binder); next step would be a smaller bitmap or a launcher-specific cause (Xiaomi/HyperOS widget host).
- Not verifiable here: everything on the phone.

## Release check 0.29.0 (2026-12-28, weather in words)
- Done: `WeatherWords` + tests (scales: rain mm/h, snow, wind km/h, heat with humidity), weather screen summary / hour rows / PRECIP metric / key, Home card, widget panel two lines.
- Not verifiable here: the layout on the phone (widget panel lower area is ~24 dp: two lines at 10.5 dp may truncate on narrow widgets, text shrinks to 8 dp then ellipsizes); the thresholds are standard scales but "sharav" and "hazy and humid" are heuristics (no visibility or wind-direction data in the request). If wanted, add `visibility` and `wind_direction_10m` to the Open-Meteo request and probe it first.

## Release check 0.28.0 (2026-12-24, optional TextClock)
- Done: `nativeClock` setting (default off) + explanation text; `NativeClock` core tests; layout has 4 TextClocks (one per font face) in a padded box under the tap rows.
- Not verifiable here (CI compiles only): launcher rendering of `autoSizeTextType` TextClock inside RemoteViews, text size matching the old picture, alignment with the clock area on different launchers, `setCharSequence(setFormat12Hour/24Hour)` being honoured. If the size or position is off on the owner's phone, the fix is in `widget_clock.xml` / `setNativeClock` only. The picture clock remains the default and the fallback.

## Release check 0.27.7 (2026-12-24, snapshot per tick)
- Done: found why a minute tick with the screen on took 4-5 s (a full `Snapshot.build` per animation frame); frames reuse one snapshot. Not verifiable here: the new duration on the phone (the log lines `data snapshot built in` and `tick done in` show it; expect ~1 s or less).
- Open idea, not built (needs the owner's decision because fonts/looks change): native `TextClock`/`AnalogClock` in the RemoteViews for the digital / minimal / analog styles. `TextClock` cannot use the app's custom number fonts, the flip-card look cannot be done natively, and positions must be matched to the bitmap layout; the flip style would stay a bitmap.

## Release check 0.27.6 (2026-12-24, wake-up alarm)
- Analysis of the 0.27.5 log: after `MY_PACKAGE_REPLACED` only 3 lines are new, but the older part shows: ticks while the screen is off arrive when the phone wakes (`late` 7-40 s), the process had been killed (`screen-wake receiver registered` again after a 578 s gap), so no SCREEN_ON redraw happened; the late tick then played the flip (3.6-5 s). Fixes: RTC_WAKEUP alarm + no animation for ticks > 3 s late.
- Trade-off, say it openly: one wake-up per minute costs some battery. In deep Doze Android still limits exact alarms to about one per 9 minutes; the screen-on path covers that. If the owner prefers battery, revert `TickScheduler` to `RTC`.
- Not verifiable here: the phone.

## Release check 0.27.5 (2026-12-24, battery row)
- Done: Permissions card row with the battery-optimization state and a button to the system list. Not verifiable here: the intent opens the right screen on Xiaomi/Android 17 (falls back to app settings if it fails).

## Release check 0.27.4 (2026-12-24, wake redraw by minute, search)
- Done: log analysis (Xiaomi): screen-off ticks are 7-20 s late (RTC alarm, drift +0.25 s/min) and a wake in that window showed the old minute; `repair(wrongMinuteOnly)` fixes it; search labels extended; extra log lines.
- Not verifiable here: the phone. If a stale minute still appears right after waking, the new log lines `repair redraws at once: widget shows minute -N` / `repair drew in N ms` tell whether the wake broadcast came late (Xiaomi may delay SCREEN_ON receivers for unrestricted-battery-off apps). A 40 s `tick done` was seen once after the app update (cold start).

## Release check 0.27.3 (2026-12-23, instant redraw after sleep)
- Done: diagnostic log analysed (Xiaomi, Android 17, batteryUnrestricted=false): ticks are skipped while the screen is off in Doze (gaps up to 30 min, heartbeat repairs), and each wake-up tick took 4 s because of the flip burst. Animations are now gated on `showedPreviousMinute` (`TickState.last` minute == now minute - 1).
- Not verifiable here: the phone. Expect: waking after a long sleep shows the right time at once; the flip still plays on ordinary minute changes while the screen is on. Missed ticks in Doze themselves cannot be fixed by the app; owner can set battery to "No restrictions".

## Release check 0.27.2 (2026-12-23, fresh preview on open)
- Done: stale preview cause = the in-app tick state survived while the app was in the background and only changed at the next 15 s timer; `rememberLiveTick` bumps it on ON_RESUME and at minute boundaries.
- Not verifiable here: that the first frame after resume is already correct on the phone (the lifecycle callback runs before the first draw by design, but only the phone proves it). Home-screen widget itself is unchanged.

## Release check 0.27.1 (2026-12-20, fast times)
- Done: probe against Hebcal (api-probe run) shows our NOAA maths equals Hebcal to the minute (e.g. Petah Tikva 2026-12-20 dawn 16.1 deg 05:18, sunrise 06:36, sunset 16:39, nightfall 8.5 deg 17:19). The owner's 05:24 = sunrise - 72 and 16:58 = sunset + 19, so fasts now use those (`ShabbatTimes.fastStart/fastEnd`); reference test added.
- Not verifiable here: the sunset + 19 min end rule is fitted to ONE owner data point (16:58); if another fast date differs from the owner's calendar, ask for it and adjust `FAST_END_MINUTES_AFTER_SUNSET`. Sources vary (Hebcal tzeit 7.083 deg would give 17:12). Candle lighting minutes by place are conventions, not maths.

## Release check 0.27.0 (2026-12-20, day browser)
- Done: times on the Date card; day browser (step, pick date, events of the day, notable days ahead); core tests for describe / upcoming / shift.
- Not verifiable here: the Material date picker dialog and the layout of the browser on the phone (`:app` compiles only in CI); RTL order of the four step buttons (first = "previous week" at the start edge); calendar events need the calendar permission and the selected calendars.

## Release check 0.26.0 (2026-12-19, times window)
- Done: `ShabbatTimes` shows entry + end from the day before the eve until the end, fasts from the day before; tests rewritten (Thursday, Saturday, Friday night, ordinary fast eve, every rest day in two years).
- Process note: this session's container is new and could not download Gradle dependencies (Maven returned 429), so `:core:test` ran only on GitHub Actions for this change. The branch is the dev branch `claude/clock-weather-widget-n9su71` (CLAUDE.md no longer names `main`): main was not touched.
- Not verifiable here: the longer line fitting the widget's times row on narrow widgets (it is the same single line, fitted by `fitText`, but with two parts always present it shrinks more).

## Release check 0.25.0 (2026-12-19, diagnostic log)
- Done: `DiagLog` (file, ~200 KB ring), lines for tick received (lateness, screen / doze / power-saver), tick done (ms), armed next tick, rotation turn, wake receiver, heartbeat, repair, onUpdate, boot / replace actions, errors with stack head; per-widget try/catch in `pushAll`; panel with show / copy / share / clear in Widget status.
- Not verifiable here: the cause of the stale minute (screenshot: 19:39 at 19:42). Next step when it recurs: owner copies the log (Settings -> Widget status -> Show log -> Copy) right after seeing it; look for a gap between `armed` and `tick recv`, a `doze=true` tick, an `ERROR` line, or no `wake` line at screen-on.

## Release check 0.24.5 (2026-12-18, open the alarm app)
- Done: manifest `<queries>` for SmartRing / Google Clock / Samsung Clock and the SHOW_ALARMS intent; launch order owner intent -> chosen app -> SmartRing -> SHOW_ALARMS -> other clocks.
- Not verifiable here: that SmartRing starts from the widget tap on the phone (root cause is a likely one: package visibility; the other possible one is that the alarm is not reported by Android, which 0.24.4 notes).

## Release check 0.24.4 (2026-12-18, stuck clock + alarm indicator)
- Done: tick classification no longer skips a late minute tick; `ScreenWake` redraws on screen-on / unlock (stale > 65 s) and on next-alarm change; tests for the new tick rule.
- Honest limits: I could not reproduce the stall without the phone (the screenshot shows 15:15 at 15:24; likely a delayed or dropped exact alarm in Doze or an OEM battery cleaner). If it still happens, Settings -> Widget status shows the lateness log; setting the app to "no restrictions" in battery settings helps on most OEMs. For the alarm: if Settings -> Alarm says no alarm is detected, the alarm app is not registering with Android's alarm-clock API (SmartRing falls back to an inexact alarm when exact alarms are not allowed for it), which no widget can see.

## Release check 0.24.3 (2026-12-13, red "now" for 30 min)
- Done: red period default 30 min under a new setting name; the "Now" prefix already comes from `Agenda.bannerText` for every started event. Not verifiable here: legibility on the phone.

## Release check 0.24.2 (2026-12-13, desk layout fit)
- Done: all desk / night looks fit the width (size from `fitSp`), no wrapping, narrow screens stack split / analog looks. Root cause: fixed 100 sp digits in 22 dp padded cards need about 380 dp.
- Not verifiable here: how each look and each look in landscape and at large font scales appears on the phone (the font scale still enlarges sp text).

## Release check 0.24.1 (2026-12-13, crash fix)
- Done: `sec_bedside` added to `SearchIndex.SECTIONS`; new hygiene test. Root cause: 0.21.0 added labels for a new section without listing the section; no test covered the pairing and CI cannot open the screens.
- Not verifiable here: opening Settings and Search on the phone after the update.

## Release check 0.24.0 (2026-12-13, reminder colours)
- Done: yellow / red / hide for timed calendar events, three sliders, colours picked for light or dark panel ink; tests for the timing edges, zero = off, all-day exempt, clamping.
- Not verifiable here: legibility of the yellow and red on every palette and photo background, and that the minute tick redraws exactly at the boundaries (it re-renders each minute, so up to one minute late).
- Update banner fix: tap now opens Settings at Updates and runs check -> download -> verify -> installer. Not verifiable here: that the system installer prompt appears on every Android version and after the allow-installs screen the owner has to tap the button again.
- Note: I read "reminders" as calendar events in the banner and list; timers and parking reminders are unchanged.

## Release check 0.23.0 (2026-12-13, night / desk buttons)
- Done: `bedsideButtons` (none/night/desk/both), per-mode looks, `desk` screen route, second widget button slot (`tap_desk`), system bars hidden while a mode is open. Tests: button helpers, look per mode, legacy migration.
- Not verifiable here: the two buttons side by side next to the gear on a real launcher (34 dp targets), bar hiding on each Android version, brightness restore after leaving by the back gesture.

## Release check 0.22.1 (2026-12-13, banner period setting back)
- Done: `agendaRotateSeconds` is live again (10/15/20/30/60 chips, red battery note for 10/15 s), the tick wakes at that period while a banner rotates (`TickMath.nextTickMs(now, sec)`, `isRotationTick`), `TickState.rotating` now stores the period. Tests: allowed set divides 60, sanitising, wake-up arithmetic, battery flag.
- Not verifiable here: real battery cost of 10 s, whether the OS delays exact alarms at that rate (Doze), fade smoothness at 10 s.

## Release check 0.22.0 (2026-12-12, rotating banners)
- Done: `Rotation` + `TickMath.nextTickMs/isHalfTick` (tested), :30 half tick (only while a banner has several items, only with the screen on), fade frames (3 out + 3 in) on the :00 and :30 turns, counter "n/m", slider removed. Reviews: architecture (pure core), QA (single item = no rotation and no extra wake-ups; screen off / calm / reduce-motion = no fade), battery (a second alarm per minute only when needed), UI/RTL (counter on the end side).
- Not verifiable here: smoothness of the fade (each frame is a full bitmap push, 90 ms apart), exact-alarm availability (without it the half tick can be late and the :30 turn shifts), launcher throttling of widget updates, and whether the timers/times rows should rotate too (they show all lines at once, so they were left alone).

## Release check 0.21.0 (2026-12-12, desk / night looks, fold controls)
- Done: `BedsideLooks` (10 looks, 4 layouts, contrast of desk looks tested), `bedsideItems`, new `BedsideScreen`, settings card with "Try it now", Home widget controls fold (pref `ui/widget_controls_open`). Reviews: architecture (data in :core), QA (empty item list shows just the time; no forecast just skips weather lines), UI/RTL (centred layouts; SPLIT row flips with the locale), performance (forecast re-read once a minute), security (no new permission or network).
- Not verifiable here: look on a phone/tablet, burn-in on OLED for the bright looks (the bright desk looks are meant for a plugged-in phone), text overflow with all six lines on a small phone.

## Release check 0.20.0 (2026-12-12, add-widget wizard)
- Done: `WidgetConfigActivity` is now a Compose host for `WidgetWizard` (5 steps), logic in core `WidgetWizard` (tested). Reviews: architecture (logic in :core), QA (RESULT_OK before the UI so cancel keeps a working widget; invalid id finishes), UI/RTL (reuses ChipRow/SwitchRow, 48 dp buttons), security (no new permission; requests only existing ones, user taps each), privacy (nothing leaves the phone).
- Not verifiable here: how each launcher presents the configure activity, back-button behaviour mid wizard, the permission dialogs returning into the step, preview image sizes.
- The wizard's palette pick sets only the per-widget `paletteId` (the global holiday/auto-night look can still override it).

## Release check 0.19.0 (2026-12-12, round-10 art)
- Done: 6 dials keyed with an anti-aliased circular mask (not colour key, so no magenta fringe), 6 previews wired into the new info XMLs, `dialArt` setting, ink colour by `DialArt.dark`, roomy/too-small advice. Art QC by eye on a montage: good, style consistent.
- Not verifiable here: dial + hands legibility on a phone, painted dial radius vs hand length, the "roomy" threshold (>= 2 spare cells) feeling right.

## Release check 0.18.0 (2026-12-11, widget variants)
- Done: 6 new `WidgetKind`s (+ providers, info XMLs, manifest receivers, strings), `WidgetFit` (pure, tested) shown per widget in Settings, procedural analog faces/hands + digital styles. Reviews: architecture (logic in core, renderer only draws), QA (every kind plans to a non-empty widget, tested), UI/RTL (chips reuse ChipRow), security (no new permission or host), performance (draw code only).
- Not verifiable here: how tiles look at 2x1/2x2, label overlap on the numbers/roman dials, stacked/pill digital in odd sizes, the cell estimate (73 dp per cell) on other launchers.
- Open: round 10 art (painted dials, tile previews) waits for the owner.
## Release check 0.17.2 (2026-12-11, candle lighting 20 min)
- `Zmanim.candleMinutesFor`: 40 near Jerusalem, 20 elsewhere in Israel (bounding box), 18 abroad. Haifa's customary 30 not applied. Tests updated; CI is the only gate.

## Release check 0.17.1 (2026-12-11, week chart: 7 days, labels, table)
- Root cause of "only two days": `forecastUrl` default was 3 days. Existing caches stay short until the next refresh; the week page triggers one. Not verifiable here: that Open-Meteo returns 7 daily + 168 hourly entries within the 512 KB cap (it is far below), label overlap with 4-5 places on a real screen.

## Release check 0.17.0 (2026-12-11, week chart)
- Done: `WeekChart` (core, pure, tested: marks, shared axis, advice, staleness, low confidence) + `WeekChartPage` (animated Canvas, multi-place chips, tap-a-day numbers, RTL mirrored by hand, contentDescription = the advice). CI is the compile gate.
- Reviews: architecture (core pure, time a parameter), QA (no forecast -> empty state + per-place note; forecast shorter than 7 days -> nulls, never invented), UI/RTL (axis, bars and lines mirrored in Hebrew), security/performance (no new permission or host; Canvas only).
- Not verifiable here: how the chart looks and animates on the phone, tap accuracy per day column in RTL, readability with 5 places.

## Release check 0.14.0 (2026-12-10, owner bug list)
- Fixed: footer (steps + sun times) pushed out by the new times row; Rosh Chodesh hidden by Hanukkah; Jerusalem candles 40 min; weather opens on today; pocket watch beside digital; FindMyCar permission help; midnight phantom alarm hidden; places hint; text size/colours.
- STILL UNKNOWN: which app registers the phantom alarm (only a 00:00 one is hidden). Ask the owner to read the Settings -> Alarm diagnostic row and tell which app it names, then use "ignore this app".
- FindMyCar permission: needs FindMyCar >= 1.62 installed; Android decides whether to show the question (custom dangerous permission): not verifiable here.
- Needs a phone: all of it.

## Release check 0.13.x (2026-12-09)
- Done: Shabbat/fast times for several places (`ShabbatTimes`, `timesPlaceIds`), Wear tile with times/alarm/parking, round 9 art, themes, hourly row, steps ring. Review found and fixed: no times row on Friday night.
- Computation is approximate (sunset minus 18 min, nightfall 8.5 degrees, fasts: sunrise-72 / sunset+19): compare with a trusted calendar before the owner relies on it; Jerusalem's own custom (40 min) is not set.
- Needs a phone/watch: row layout, per-place zones, Wear tile rendering and Data Layer delivery.

## Release check 0.9.0/0.9.1 (2026-12-09, by reading + CI green)
- Done: Jewish events (date line + card), weather warnings (+ opt-in daily notification), golden/blue hour, golden-hour card beside the digital clock, calm night, per-widget number font/places/tomorrow, text colour + plate. Core tests + CI green; store updated.
- Reviews: architecture (logic in :core, tests) nothing; QA: polar-day sun times and a wide-widget golden card are only checked by reading; UI/RTL: card sits at the end side, text plate default off (owner may want a default); security: no new permission, notification opt-in; performance: one extra measure per loose line.
- NOT built yet from the suggestion list: seasonal ornaments (needs ChatGPT art), themes gallery, hourly strip, parked-car navigation + reminder, weekly backup, Wear tile, "read my day", steps goal ring, evening calendar preview.
- Needs a phone: all looks, notification, calm night timing.

## 0.6.1 install fix (2026-12-08)
- Owner could not install: Play Protect "App blocked to protect the device". Cause = `NotificationListenerService` declared for the music banner (0.5.0). Removed it; test guard added. NOT verified on a phone (only the owner can confirm the install). Music banner needs a permission-free source (SoundLikeIt would have to publish its state: broadcast or read-only provider) - open.

## Music banner (0.5.0, 2026-12-04, built from the OS Music session)
- Done: pure rules + tests in core, `MUSIC_BANNER` section (bottom row), renderer pill, tap zones in `widget_clock.xml` (two rows, LTR/RTL), `MusicWatcher` + listener service + receiver, settings section, docs.
- Radio = media-session duration <= 0 (no length). OPEN, phone only: Notification Access grant flow, real OS Music metadata and queue ("next" needs OS Music to publish its queue; Media3 does by default), tap zones on a real launcher, a brief "radio" flash while a song is still loading (duration not known yet).
- Lesson: this repo's real branch is `main`; the clone's default HEAD was a stale branch 64 commits behind. Always `git fetch origin main` and check the version before editing.

## Release 0.4.0 (2026-11-22, release checklist by reading + CI)
- Done since 0.3.0: Wear OS module (`:wear`, date tile + weather/timers/events tile fed over the Data Layer), interval timer, Havdalah + candle-lighting notifications, air quality line, share to WhatsApp / e-mail, launcher shortcuts, backup to a file, daylight arc on the analog dial, rain/snow on the weather card, chain art for the pocket watch, "Today and next" dashboard card, round 7B ornaments (Purim, flag, Hanukkah days).
- Reviews (by reading the diff): architecture OK (`:core` stays pure; app code only fills facts); security OK (no new permission; Data Layer item is local to the owner's paired devices; backup file import is capped at 200 KB and prefix-checked; exported services are the tile services and the GMS listener only); performance OK (WearSync sends only changes; particles only while animation is on); QA: Today card rows capped at 9, empty state text, old watch payloads still decode.
- Lint lesson: `Crossfade` target state must be used in the lambda (now a per-style test tag).
- OPEN / not verifiable without a phone and a watch: everything visual (arc, chain placement on the bow, particles), the Data Layer link (phone to watch), shortcuts, notifications timing, file backup picker, update-over-install, Special Events provider permission, Hanukkah flame alignment. special_events: its full 4-persona checklist was not run.

## Recently done (2026-11-20/21, sessions 2-3)
Everything in `docs/CHANGELOG.md` 0.2.0, ledger rows R39-R64. Release checklist run on 2026-11-21 by reading the code (see "Review 2026-11-21" below). Honest gaps: no emulator UI tests with screenshots, no per-widget settings, no `/simplify` or `/code-review` tool run, nothing verified on a phone.

## Review 2026-11-21 evening (release checklist for 0.3.0, by reading)
- New: special events through the other app's local calendar (no new permission; `queries` entry for its package), ornaments (keyed from ChatGPT round 7; Purim needs 7B), per-widget overrides (`WidgetOverride`), emulator workflow (default branch is not `main`, so `ui-tests.yml` starts on a push touching `androidTest`).
- Architecture: pure logic in core with tests (`SpecialEvents`, `WidgetOverride`); `Snapshot.special` caches the calendar query for 3 minutes. Security: the calendar rows are untrusted (cleaned); the other app is only read through the system calendar provider. QA: the UI test caught a real wrong assertion (brand is an image). Performance: one extra calendar query per 3 minutes.
- Open: Purim fix (prompt 7B), phone verification of everything, direct provider in Special Events (optional, needs the owner's go-ahead).

## Review 2026-11-21 (release checklist, by reading)
- Architecture: new logic is in `:core` with tests (timers, date countdowns, look codes, seasons, tap zones, health, rain alert, quiet hours, auto content); `:app` only reads sources and draws. One known wart: `WidgetSettings.timerRowActive` is a derived field (documented, reset by `sanitized()`).
- QA: fixed by review - timer card changes now apply to the latest stored timer (no stale overwrite), `MainActivity.update` compared new settings with themselves (weather not refreshed on place change), `RECEIVE_BOOT_COMPLETED` was missing.
- UI/UX: touch targets >= 48 dp on the new controls; cards respect calm animations; every new string exists in he and en (hygiene test). Not checked: font scale 2.0, RTL mirroring of the new screens, contrast over real wallpapers (needs a phone/emulator).
- Security: notifications and alarms use immutable PendingIntents and non-exported receivers; backup/look codes are decoded defensively (size caps, sanitised); the backup text contains places (warned in the UI); map tiles load only after the user presses "Show map" (disclosed in Privacy).
- Performance: timer cards decode the stored list 4x per second only while visible; widget redraw is still once per minute; no new wake locks (one `RTC_WAKEUP` alarm per running countdown).

## Recently done (2026-11-19, session 1)
- Copied + adapted skills from `ohadsam/distance_analyzer` (`app-development`, release checklist) and `ohadsam/special_events` (`android-native-dev`) into `.claude/skills/`.
- `:core` pure logic with 50+ JVM tests (green locally): Hebrew calendar + holidays + gematria, Open-Meteo parser/URLs + WMO mapping + outlook text, offline sunrise/sunset, world clocks, flip math, widget settings (sanitised JSON), palettes (contrast-tested), layout tiers, agenda rotation, next-alarm indicator, untrusted-text cleaner, repo hygiene tests.
- `:app` first batch written (NOT yet compiled anywhere until CI runs): widget provider + bitmap renderer (4 clock styles, flip animation burst, weather panel, date/holiday line, alarm chip, agenda banner, world clocks, footer), minute tick via exact alarms, WorkManager weather refresh, calendar/alarm/location data sources, Compose app (Home preview, Settings sections, Weather detail), he/en strings.
- ChatGPT prompts 1-4 written (`docs/prompts/`), registered in `docs/PENDING_CHATGPT_PROMPTS.md`.
- CI: `android-ci.yml`, `latest-apk.yml` (in-place update check), `api-probe.yml`.

## Logo (2026-11-19)
Approved logo integrated: `scripts/make-art-assets.py logo` keys the magenta sheets in `design/logo/originals/` into `design/logo/*.png` and writes `app/src/main/res/drawable-nodpi/{ic_launcher_fg,ic_launcher_mono,brand_lockup_light,brand_lockup_dark}.png`. The old placeholder icon is removed. Not yet compiled in CI at the time of writing.

## Weather art (2026-11-19)
16 approved illustrations are in `app/src/main/res/drawable-nodpi/wx_*.webp` (made by `scripts/make-art-assets.py weather` from `design/weather/originals/`). `WeatherArt` already loads them by name; the code-drawn placeholder is only the fallback. Light clouds are pale on a light wallpaper (soft blue shade keeps them visible) - check on a phone.

## Weather animations (2026-11-20)
15 loops integrated (6 reworked with 12 unique frames, sparkle dimming repaired by `repair_dim_sparkles`; thunderstorm reworked in round 5C): `res/drawable-nodpi/wxa_<sky>_<day|night>_<k>.webp` (unique frames, 320 px) + generated `WeatherAnimTable.kt`; made by `python3 -I scripts/make-art-assets.py anim <dir with the 180 ChatGPT PNGs>` (the ChatGPT originals, ~40 MB, are NOT in git; ask the owner for the zips again if a re-run is needed). `WeatherArt.draw(animMs)` plays them; the widget plays one loop per minute tick (setting animateWeather); WeatherScreen loops continuously. Not verified on a phone: launcher throttling of 8 fps updates, battery.

## Pocket watch (2026-11-20)
Painted art integrated: `pw_case`, `pw_open_cream|ivory|black`, `pw_hand_*` in drawable-nodpi, geometry in generated `PocketWatchGeometry`. `WidgetRenderer.drawPocketWatch` draws open face + live hands + crown/bow, and squashes the lower case art towards the hinge for the lid animation (plays on the hour from `ClockWidgetProvider.playLidOpening`). Not compiled/verified on a phone yet. Optional later: silver/rose bezels, chain.

## UI art (2026-11-20)
`python3 -I scripts/make-art-assets.py ui` keys `design/ui/originals` into `drawable-nodpi/preview_*.webp` and `spot_*.webp`. previewImage set on the 5 widget infos; spots used in Home/Weather/Settings empty states.

## Holiday badges (2026-11-20)
13 painted badges in `drawable-nodpi/hol_*.webp` (from `design/holidays/originals` via `make-art-assets.py holidays`); `HolidayBadge` (core) maps holiday ids to them; `drawDateLine` draws the badge before the text.

## Updates, share, forecast charts (2026-11-20)
Written, NOT yet verified by CI or a phone. The first APK with the updater must be installed by hand; the updater needs `version.json`, which exists only after the next `latest-apk` publish.

## Review of updater/share (2026-11-20, by reading the code; CI green on 206d811)
Checked: downloads only from allowed hosts with every redirect re-validated; size caps; SHA-256, package, higher versionCode and same signing certificate checked before install; `InstallReceiver` not exported with an explicit mutable PendingIntent (required by PackageInstaller); FileProvider exposes only `cache/share`. Nothing blocking. Still needs a phone: the installer prompt, "install unknown apps" flow, share sheet.

## Open items (next)
1. Push, read CI, fix `:app` compile errors (first compile ever). Then run `api-probe.yml` and adjust `OpenMeteo` if the shape differs.
2. Owner runs ChatGPT round 1 (weather art) then 4, 2, 3; integrate (validate, key out #FF00FF, drawables, tests).
3. See `docs/PLAN.md` batches 3+: steps (Health Connect), per-region tap zones from LayoutPlan, in-app guide + screenshots from emulator tests (`ui-tests.yml`), What's New, update check + share app, permissions screen, widget configuration per widget id, drill-down screens (clock settings, location).
4. Owner must confirm the holiday rules (REQUESTS R-DOM-1) and the calendar route (device calendar, which already carries Google Calendar).

## Not verifiable here (needs CI or a phone)
Everything in `:app`; widget look on a real launcher and wallpapers; flip burst smoothness and launcher throttling; exact-alarm behaviour; battery; Google Calendar content; Open-Meteo field names; SmartRing `getNextAlarmClock` showing up under its package.
