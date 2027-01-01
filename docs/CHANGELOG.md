# Changelog

## 0.29.2
- FIX (root cause of the "few seconds" delay, from the owner's 0.29.1 log): with the screen on, the flip burst of 8 frames took ~3.8 s (`minute tick draws` at :00.0, the last push at :03.9) while a tick with the screen off took 0.15 s, so the new minute was fully visible only after the animation. The burst now runs on a wall-clock budget of `FlipMath.DURATION_MS` (450 ms): frames whose time has passed are skipped, the last frame (the new minute) is always pushed, and the log says `flip burst took N ms, K of 8 frames skipped`.
- The 0.29.1 partial update applies only to the system-clock mode (the log shows `full` because the owner's widgets were in the normal picture mode).

## 0.29.1
- FIX (system clock mode): every minute and every screen-on the whole widget view was re-sent (`updateAppWidget`), so the launcher rebuilt the clock view together with the picture and could show it late or blank for a moment. Now ticks and screen-on repairs send only the new picture (`partiallyUpdateAppWidget`, same layout, clock view untouched); a full update still happens on every settings change, every repair button, and every 10th minute as a safety net.
- LOG: every plain redraw logs `pushed widget N KIND: render X ms, send Y ms, picture WxH (KB), partial|full, system clock`, so a slow launcher hand-over (big picture) can be told apart from a slow draw.
- NOTE: the in-widget TextClock itself is updated by the launcher process on the system minute; if a delay of seconds remains, the log lines show whether our side is fast.

## 0.29.0
- NEW: weather in words, in the app and in the widget (`WeatherWords`, pure and tested). Rain and snow now say how hard (drizzle, light / moderate / heavy / torrential rain, light / heavy snow, freezing rain, hail, thunderstorm) and how much (mm), next to the chance in %. Wind says calm / light / moderate / strong / very strong / gale / storm with km/h. Heat says pleasant ... hot, hot and humid, sharav (hot and dry), severe and extreme heat, hazy and humid (an estimate from humidity and a clear sky: the forecast has no visibility), and cold words down to freezing; "feels like" is used when known.
- App, weather screen: the summary has precipitation (strongest hour, total, chance), wind and heat lines (now and the day's peak, with the hour) with a colour dot for how much attention it deserves; every hour row has a second line with the same three words for that hour; new chart metric "Amount (mm)" with the value of the highest bar (the rain % chart also labels its highest bar); a collapsible key explains every scale. Home weather card shows the two lines too.
- Widget: the weather panel's lower area has two lines: rain / snow in words with amount and chance (else the outlook as before), and heat with "feels like" plus wind. Narrow panels shrink the text; single-line panels keep the old line.
- Not done: the six-hour strip and the multi-place cells of the widget stay graphical (too small for words).

## 0.28.0
- NEW: optional system clock. Settings -> Look -> "System clock (TextClock) instead of a picture" (`nativeClock`, OFF by default, so nothing changes unless chosen). The time becomes a real Android `TextClock` over the clock area, updated by the launcher itself on the system minute (exact, no app alarm, no battery cost) like stock clock widgets. Works for the plain digital looks (thin / bold / mono) and minimal, in the default number font; the picture leaves the time out. Limits (explained next to the switch): no flip animation, no shadow, no graded digit colour; flip, analog, pocket watch, stacked, pill, golden clock and custom number fonts stay pictures. The in-app preview always draws the picture version. Pure decision logic in `NativeClock` (tested); view wiring in `ClockWidgetProvider.setNativeClock`.

## 0.27.7
- FIX (the real delay): the new minute appeared 3-5 s after the minute boundary. Every one of the 8 flip frames rebuilt the whole data snapshot (calendar query, alarm, steps, music, parking, settings: ~0.5 s each), so the burst that is designed to last 0.45 s took 4 s and the new digits only landed at its end. The frames of one tick now share the snapshot built for the first frame (`frameCache`), so the flip takes about a second. The same saving applies to the banner fade, the pocket-watch lid and the weather loop. The log shows `data snapshot ... built in N ms`.
- RESEARCH (how stock clock widgets stay exact): Google / Samsung / HTC-style clock widgets do not draw the time themselves. They use `TextClock` / `AnalogClock` inside RemoteViews; the launcher process updates those views from the system time tick, so they never wait for an app alarm or process, and cost no battery. ClockWise draws the whole face as one bitmap, so it depends on its own alarm. See `docs/ARCHITECTURE.md` for the hybrid option (native `TextClock` for the digital / minimal styles).

## 0.27.6
- FIX: the widget still showed an old minute for 10-40 s after the screen came on (diagnostic log 0.27.5: the process is killed while the screen is off, the screen-on receiver dies with it, and the minute alarm was a plain `RTC` alarm that only fired when the phone woke by itself). The minute alarm is now `RTC_WAKEUP`, so the widget is already drawn with the right minute (plain, ~150 ms) when the screen turns on. Cost: one short wake-up per minute.
- FIX: a tick that is more than 3 s late no longer plays the 4-second flip (it showed the old digits flipping slowly on top of the delay); the right time is drawn at once.

## 0.27.5
- NEW: Settings -> Permissions has a "Battery optimization" row showing at a glance whether the app is unrestricted or restricted (`PowerManager.isIgnoringBatteryOptimizations`), with a button that opens the system battery-optimization list. No new manifest permission (the settings list needs none). It is counted in the permissions summary and is searchable.

## 0.27.4
- FIX: the widget could show the previous minute for up to ~20 s when the screen was turned on. From the diagnostic log: the minute alarm is `RTC` (it does not wake a sleeping phone, on purpose) and fires 7-20 s late while the screen is off; the screen-on redraw was skipped because "the last draw was under 65 s ago", although that draw was the previous minute. The screen-on / unlock redraw now compares MINUTES (does the widget show this minute?) and draws at once, plain; the late tick that follows no longer animates.
- FIX: global search now finds buttons, hints and headings, not only switches and sliders: "Diagnostic log" (and copy / share / clear), "Repair now", open alarm app, night / desk try buttons, calendar permission, "use my location", guide and more (`SearchIndex.LABELS`, new hygiene test).
- LOG: the diagnostic header now shows the app standby bucket and the alarm type; the screen-on repair logs which minute the widget showed and how long the redraw took.

## 0.27.3
- FIX: after the phone slept (screen off / Doze delays the minute alarms) the widget showed the old time until the 4-second flip animation finished. From the diagnostic log: every wake-up redraw ran the full flip burst (about 4 s), and a second tick in the same minute ran it again. Now the animations (flip, banner fade, pocket-watch lid, weather loop) play only when the widget was showing the previous minute; otherwise the correct time is pushed at once, plain.
- NOTE: while the screen is off, Android may delay the minute alarms (Doze, Xiaomi battery rules; the log header shows `batteryUnrestricted=false`). Nothing is visible then, and the first draw at screen-on is now immediate. Setting the app to "No restrictions" in battery settings keeps the ticks on time.

## 0.27.2
- FIX: the widget preview in the app (Home card and the Settings preview) showed the time it was last seen for a few seconds after the app was opened, then jumped to the right time. The preview now refreshes the moment the app returns to the foreground, exactly at every full minute, and at least every 15 s (`rememberLiveTick`), so the first frame already shows the correct time.

## 0.27.1
- FIX: fast times now follow the Israeli calendar convention the owner expects: the fast starts at dawn = sunrise minus 72 minutes (was the sun 16.1 degrees below the horizon, 6 minutes earlier in Petah Tikva) and ends 19 minutes after sunset (was nightfall at 8.5 degrees, 21 minutes later). Petah Tikva on 2026-12-20 now shows 05:24 / 16:58, as in the owner's calendar. Shabbat / holiday end stays at nightfall 8.5 degrees; candle lighting unchanged.
- VALIDATION: new `ZmanimReferenceTest` compares our offline sunrise, sunset, dawn (16.1 degrees) and nightfall (8.5 degrees) with Hebcal's zmanim API for 7 places (Petah Tikva, Jerusalem, Eilat, Haifa, New York, London, Sydney) on solstice / equinox / winter dates: all within 2 minutes (most exact). The maths was right; only the fast convention differed.

## 0.27.0
- NEW: the "Date and holidays" card in the app shows candle lighting, end of Shabbat / holiday and fast times (same lines as the widget row).
- NEW: day browser. Tapping that card opens a browser: previous / next day and week, "Today", and a date picker; for the chosen day it shows the dates, holidays, weekly portion, Omer, Shabbat / holiday / fast times, sunrise / sunset / nightfall and calendar events, and below it "From here on": the next 20 notable days, each tappable. Pure logic in `DayBrowser` (tested); the screen is `DayBrowserPane`. Replaces the old fixed "upcoming holidays" list.

## 0.26.0
- CHANGE: the Shabbat / holiday / fast times row now shows both times for the whole period. Shabbat and holidays: candle lighting and the end (Shabbat ends / holiday ends / fast ends) appear on the day before the eve (Thursday), on the eve (Friday, also after sunset), and on Shabbat or the holiday itself until it ends. Fasts: start and end appear the day before (start "tomorrow") and on the fast day until it ends (Tisha B'Av and Yom Kippur keep their evening start). On the first day of a Yom Tov the evening line is "candles after nightfall" as before (`ShabbatTimes`, tests updated for the new rule).

## 0.25.0
- NEW: diagnostic log (Settings -> Widget status -> Diagnostic log). Every tick records how late it ran and the phone state (screen, Doze, battery saver); also alarms armed, screen wake-ups, heartbeat, repairs and any error with its source line. Show it, copy it, share it or clear it; the header lists the device, Android version, exact-alarm and battery-restriction state. No personal data, and it stays on the phone unless you share it (`DiagLog`).
- FIX: an exception while drawing one widget no longer aborts the others or silently kills the tick; it is caught per widget and written to the log.

## 0.24.5
- FIX: tapping the alarm row (or "Open the alarm app") did not open SmartRing. Android 11+ hides other apps unless they are listed in the manifest `<queries>`; SmartRing and the other clock apps were not, so the fallback launch found nothing, and SmartRing does not answer the generic "show alarms" request. The three known alarm apps and the "show alarms" intent are now listed, and the order is: the app that owns the next alarm, the app chosen in Settings -> Alarm, SmartRing, whatever answers "show alarms", other known clocks.

## 0.24.4
- FIX (clock looked stuck): a minute tick that arrived more than half a rotation period late (Doze, launcher) was mistaken for a banner-rotation turn, which redraws nothing while the screen is off, so a minute could be skipped. A tick is now a rotation turn only when this minute's real tick already ran (`TickMath.isRotationTick(now, period, lastMinuteTick)`).
- NEW safety net: `ScreenWake` redraws the widget at once when the screen turns on or the phone is unlocked and the last minute tick is over 65 s old.
- FIX (new alarm not shown): the "next alarm changed" broadcast cannot be received by a manifest receiver on modern Android, so a new alarm appeared only at the next tick, and not at all while ticks stalled. `ScreenWake` now registers that receiver while the process lives and redraws immediately. Note: an alarm app that cannot use exact alarms falls back to an inexact alarm that Android does not report as the "next alarm"; the widget can only show alarms Android reports (Settings -> Alarm shows what it sees).

## 0.24.3
- CHANGE: an event that is happening now stays red for 30 minutes from its start (was 15) and shows "Now" / "עכשיו" before its title. The setting is now `agendaNowRedMin` (default 30; 0 turns the red off); the old `agendaRedMin` value is ignored so everyone gets the new default.

## 0.24.2
- FIX: the desk "flip cards" look overflowed an upright phone: the hour card was wider than the screen and its two digits wrapped on top of each other. The cards, the time of every desk / night look and the analog layout now scale to the screen width (`BedsideLooks.fitSp`); on a narrow screen the split and analog looks stack the time above the lines (`BedsideLooks.narrow`); time text never wraps.

## 0.24.1
- FIX (crash): opening Settings or Search showed "Key sec_bedside is missing in the map" and closed. The desk / night section had search labels but was missing from the section list (`SearchIndex.SECTIONS`) since 0.21.0. Added, plus a hygiene test that every label's section is in the list.

## 0.24.0
- FIX: tapping the "new version" banner on Home only opened Settings at the top, so nothing visibly happened. It now opens Settings at the Updates section, which checks, downloads, verifies and, when installing from this app is allowed, hands the file to the system installer (you confirm there); otherwise it shows the "allow installs" button. The buttons in the section still work step by step.
- NEW: calendar reminders show their urgency. A timed event turns yellow in the last 15 minutes before it starts, red for 15 minutes from its start, and is hidden 2 hours after its start (`Agenda.urgency`, `Agenda.forToday(hideAfterMin)`). All three times are sliders in Settings -> Calendar (`agendaWarnMin`, `agendaNowRedMin`, `agendaHideAfterMin`; 0 turns a colour off, 0 for hiding keeps the event until it ends). Colours adapt to light and dark panels. All-day events are unchanged.

## 0.23.0
- NEW: Settings -> Desk / night clock chooses which small buttons the widget shows: none, night (moon), desk (sun) or both. Each opens its own mode: night mode shows the chosen night look (dim, lowest brightness), desk mode shows its own chosen desk look (bright). Both keep the screen on, hide the status and navigation bars and restore brightness and bars when you leave. Two "Try" buttons open either mode from Settings.
- CHANGE: the look is now stored per mode (`bedsideLook` = night, new `deskLook` = desk); an older desk look stored in `bedsideLook` moves to `deskLook`. `showBedsideButton` became `bedsideButtons` (default night only, as before).

## 0.22.1
- CHANGE: the "switch banner item every" choice is back in Settings -> Calendar, now for every banner with several items (events, parked vehicles). Only periods the widget can really keep are offered: 10, 15, 20, 30 (default) and 60 seconds (all divide a minute, so every turn lands on a tick; `Rotation.ALLOWED`, tested). 10 and 15 s are marked in red with a note that they wake the phone often and cost battery; 30 s and more are easy on it. At 60 s no extra wake-ups are needed.
- The widget tick now wakes at the chosen period only while a banner has several items (`TickMath.nextTickMs`, `isRotationTick`); an old stored value (such as 8) becomes 30.

## 0.22.0
- NEW: banners with more than one item (today's calendar events, parked vehicles) now take turns by themselves every 30 seconds: the text fades out, the next item fades in, and after the last one it starts again from the first. A small counter at the end of the banner ("2/3") says which item of how many is showing. The item is a pure function of the clock (`Rotation`, tested), so the widget and the app preview agree.
- HOW: the widget's tick wakes at :00 and :30 only while such a banner has several items (`TickState.rotating`, `TickMath.nextTickMs`); with the screen off, calm animations or "remove animations" there is no fade (an instant change, or nothing at all when the screen is off). The :00 turn fades together with the flip of the clock.
- CHANGE: the "change event every N seconds" slider is gone (a half-minute wake-up cannot honour 8 s); `agendaRotateSeconds` stays in the settings file only so old backups load. The "+N" suffix became the "2/3" counter.
- Not verifiable here: how smooth the fade looks on a phone and how the launcher paces repeated widget updates.

## 0.21.0
- NEW: desk mode and night clock with ten looks (Settings -> Desk mode and night clock, "Try it now"): five night looks (dim white, warm amber, deep red, calm blue, analog dial; lowest brightness, no bright colours) and six desk looks (sunrise, ocean, forest, flip cards, bright analog, light paper; brighter, with high-contrast text, tested). Four layouts: big time, time beside the details, flip cards, analog dial.
- NEW: choose what the screen shows: current temperature with the sky symbol, today's high and low, Gregorian date, Hebrew date, next alarm, sunrise and sunset (`bedsideItems`). The weather comes from the saved forecast (nothing new is fetched); the screen stays on while open and a tap leaves.
- NEW: on the Home screen the widget settings under the live preview (clock style, ready-made looks, add widget) fold away with one tap and the choice is remembered, so the data cards come up first.
- NEW: a small round moon button inside the widget, beside the gear (150 x 90 dp and up), opens the desk / night screen with one tap (`showBedsideButton`, on by default; drawn by the renderer, tap zone `tap_bedside`).
- Not verifiable here: how each look and layout appears on a phone and a tablet, and the exact fit of the moon beside the gear on each launcher.

## 0.20.0
- NEW: an add-widget wizard. When a widget is placed, a short guided setup opens (5 steps, progress shown, skip any time; the widget is already placed and stays): 1 what this widget type is (with its picture and current size), 2 the look (clock style if it has a clock, colours), 3 what to show (only the switches this type can change: a "Small weather" has no clock switch), 4 permissions and other apps the chosen items need (location, calendar, steps, SoundLikeIt, FindMyCar), each with a state and an "Allow" button, or "open Our apps" when the other app is missing, 5 the right size: the verdict for the current size, the recommended size in cells, and a better widget type when the content fits one (for example only a clock -> "Small clock").
- The choices are saved as this widget's own override (only what differs from the global settings), so other widgets keep following the global settings. `WidgetOverride` gained `showShabbatTimes`, `showSteps`, `showParkingRow`, `showMusic`.
- All decisions are pure and tested (`WidgetWizard`: options per type, needs, size advice, best type, override); the screens are `WidgetWizard.kt` in :app. Not verifiable here: the wizard on a phone and what each launcher does when it opens a configure screen.

## 0.19.1
- FIX: the automatic update check did not seem to work. It relied only on a daily background job, which battery saver can delay for many hours, and the Home banner was computed once and never refreshed. Now the check also runs every time the app opens (at most every 30 minutes, `Updater.runCheck`), the banner updates live when a newer version is found, and the result of the last check (time and outcome) is stored for diagnosis. A newer version is still announced once by a quiet notification.

## 0.19.0
- NEW: the round-10 art is in. Six painted analog dial backgrounds (walnut wood, marble, ivory enamel, carbon fibre, sunburst metal, gold guilloche; `dialArt`, `dial_<id>.webp` keyed to a clean circle). The marks and hands switch to light on the dark dials (wood, carbon) and dark on the others, and every dial/hand style combines with every painted dial.
- NEW: the widget picker now shows the right preview for each new type (small clock, small weather, date, alarm + event, sun + Shabbat, clock + weather 4x2), replacing the reused pictures.
- NEW: size advice goes both ways. Too small -> "make it N cells tall or use the bigger type" (as before); a widget with lots of spare room -> "N cells are enough for what you chose: make it smaller or add more items" (`FitReport.roomy`, tested).
- Art check: 12 images, dials 512 px on exact #FF00FF, previews 640x360; originals in `design/dials/originals` and `design/previews/originals`. Not verifiable here: how the painted dials look under the hands on a phone.

## 0.18.1
- FIX: the in-app "What's new" was stale (an old text). It now shows the current version's list (Settings -> What's new) and a one-time dialog appears on the Home screen after an update (a first install only records the version). `whats_new_body` must start with the version; a hygiene test fails otherwise, and the release-checklist now requires rewriting it every release.

## 0.18.0
- NEW: six small widget types in the launcher picker: small clock (2x2), small weather, Hebrew + Gregorian date, next alarm and event, sun and Shabbat times (all 2x1/2x2), and a medium clock + weather (4x2). Each shows only what its name says (`WidgetKind.shape`), so a small home screen is not crowded.
- NEW: "too small" help. Settings -> Widgets on my home screen tells, per placed widget, what its size hides (e.g. "Agenda, Sun and steps") and suggests either a taller size (in launcher cells) or the bigger widget type (`WidgetFit`, pure and tested; says when the width is the problem).
- NEW: seven analog dials (classic, minimal, numbers, roman, dots, modern, bold bars), four hand styles (round, sword, slim, bold) and five digital designs (thin, bold, mono, hours over minutes, in a pill): `analogFace`, `analogHands`, `digitalStyle`. All drawn in code, so they work at every size.
- DOCS: ChatGPT round 10 prompt (6 painted dials + 6 picker previews) registered as waiting.
- Not verifiable here: how each tile and dial looks on a phone (CI proves it compiles and the pure logic).
## 0.17.2
- CHANGE: candle lighting is 20 minutes before sunset in Israeli places (was 18); Jerusalem stays 40 and places abroad keep 18 (`Zmanim.DEFAULT_CANDLE_MINUTES`, `DIASPORA_CANDLE_MINUTES`; tested).

## 0.17.1
- FIX (build): an unescaped apostrophe in an English string broke the release build; a hygiene test now catches it locally, and the :core test task declares docs/app/workflows as inputs so edits there can no longer be hidden by Gradle's test cache.
- FIX: the week chart showed only two days because the app fetched a 3-day forecast (the cache could even start yesterday). The forecast is now fetched for 7 days (`OpenMeteo.DEFAULT_DAYS`, tested), and the week page refreshes an older short cache by itself and re-reads it while it arrives; if the server returns fewer days, the days it has are shown.
- NEW: above every point of the chart the sky icon and the day's low/high ("16°/24°"; with more than three places only the numbers, staggered), and under the chart a table per place: day, sky, low - high, rain chance and millimetres, strongest wind and UV of the day (from the hourly data). Far-off days are dimmed in the table.

## 0.17.0
- NEW: a week chart inside the weather screen (first tab, "📈 Week chart"): the next seven days of one to five saved places on a shared axis, animated (the temperature band and its dashed low line are revealed day by day; rain-chance bars grow up). Days with rain, heat (35 C+, "heat wave" for three hot days in a row) or cold (5 C or below) are marked; tap a day for the exact low/high, rain chance and millimetres of every place; plain advice lists rainy days, heat waves, the best day out (dry and 18-30 C) and, with several places, which is warmest, coolest and rainiest.
- ACCURACY: every number is straight from the saved Open-Meteo forecast (nothing is invented; a day the forecast does not reach stays empty), days 6-7 are drawn with hollow dots and flagged "less certain", a forecast older than six hours is flagged with a warning, and the source and "rain is a chance, not a promise" are stated on the page. Model, marks and advice are pure :core code with tests.

## 0.16.4
- FIX: picking a colour look did nothing while "holiday look" (e.g. the blue Hanukkah cards) or "automatic night look" was on: they silently overrode the choice. Picking a look now switches both off, with a hint explaining it.
- NEW: a colour for the flip cards themselves (`cardColor`, 18 colours and gradients, independent of the look; the digit colour follows automatically and is tested for contrast). It wins over the palette, holiday and night looks.
- FIX: the parked-vehicles widget row could stay hidden because an earlier build had saved the switch as off; the setting is now stored under a new name (`showParkingRow`, on by default), so old saved values no longer apply.

## 0.16.3
- CHANGE: the stacked sheets behind the flip cards now match the original HTC clock: hairline-thin, pale sheets peeking out above and a thin one below each card (instead of darker, thicker layers).

## 0.16.2
- NEW: the flip-card clock shows two more cards peeking out behind each digit card (darker, slightly narrower), like the stack of pages in the original HTC clock.

## 0.16.1
- FIX: choosing a colour look changed almost nothing on a bare wallpaper (the digital / minimal clock and the date text always used the palette's near-white text colour). The big digits now fade from the palette accent to its light colour, and the rounded panels carry a soft diagonal tint of the accent, so every look is visible in the widget and the preview.
- FIX: the parked-vehicles row is placed right after the weather panel (before date, alarm and agenda) and is 26 dp tall, so small widgets no longer drop it for lack of room.
- NEW: under the parking switch in Settings a line says why the row is or is not there (FindMyCar missing, permission not granted, no active parking, or N active parkings).

## 0.16.0
- FIX: the parked-vehicles widget row was off by default, so it never appeared; it is now on by default (it still shows only while FindMyCar reports an active parking and the permission is granted) and ranks before the world clocks and footer when space is short.
- NEW: global search (magnifier on the home and settings screens): finds every setting, settings section, dashboard card and main screen in Hebrew or English (niqqud- and case-insensitive); a result opens Settings with that section expanded and scrolled into view. A hygiene test fails when a settings row is missing from the index (`SearchIndex.LABELS`).
- NEW: 16 more colour looks for the flip-card clock and panels (rose gold, lavender, mint, coral, royal blue, crimson, emerald, amber, aurora, neon, candy, steel, chocolate, sunrise, ice, plum; every one passes the contrast test) and 12 background gradients for the widget (`backgroundGradient`).

## 0.15.2
- CHECK/FIX: candle lighting is shown on the eve of every major holiday, whatever the weekday (test over two years of holiday eves, none missing, none shown the day before). On the first day of a two-day Yom Tov (and on a Shabbat that is also the first day) the line now says "candles after <nightfall>" instead of an early sunset time, since the new flame is lit from an existing one after the day ends.

## 0.15.1
- CHANGE: the Shabbat row shows the candle-lighting time (now preceded by the weekly portion, "פרשת ...") only on Friday / the eve of a holiday, not all week; the end of Shabbat still shows during Shabbat, fast times as before (tests updated).
- NEW: an optional widget row with the vehicles parked right now (`showParking`, from FindMyCar, name + age over the address, several vehicles take turns, tap opens FindMyCar); layout section `PARKING` and tap target `PARKING` (tested).

## 0.15.0
- FIX: Shabbat / holiday / fast / sun times for "My location" were computed for coordinates 0,0 (the place was saved without a position). The saved place now gets the phone's real last-known position (remembered on the device, never sent anywhere); while no position is known nothing is shown instead of wrong times (`SunTimes.unknownPlace`, tested).
- FIX: with the hourly row off, the times / steps rows floated far under the weather panel because empty rows (no alarm, no events) still reserved space; empty rows now give their space back.
- CHANGE: the hourly weather row is half its former height (small icon, hour above temperature, thin rain bar).
- NEW: a font for the loose text on the wallpaper (`textFont`) and a colour for each text line separately (`elementColors`: date, alarm, timers, world clocks, Shabbat times, steps/sun).
- CHANGE: the pocket watch beside the digital clock is a small decoration (about a quarter of its former size), open, and its lid animates on the hour.

## 0.14.2
- FIX: "Check for updates" (and the daily check, and downloading our other apps) always said "no connection": GitHub answers a release download with a redirect to a signed address of about 500 characters and the safety check rejected anything over 400. The limit is now 2048 (hosts are still only github.com / githubusercontent.com over HTTPS); test with a 500+ character redirect.

## 0.14.1
- FIX: the widget (and the weather card, Today card and watch tile) reported rain from hours that had already passed ("rain chance 12 hours ago"); the rain chance and the sky now come only from the hours still ahead today (`Forecast.todayRemaining`, tested). The weather screen's day detail is unchanged (it is a whole-day view on purpose).

## 0.14.0
- FIX: the steps and sun-time row (footer) disappeared when the new Shabbat-times row was active; the footer now has priority (regression test).
- FIX: Rosh Chodesh was hidden when another holiday (Hanukkah) fell on the same day; the date line and card list both (`Holidays.headline`).
- FIX: Jerusalem candle lighting is 40 minutes before sunset (automatic within about 15 km of Jerusalem), elsewhere 18.
- FIX: the weather screen opens on today (a cache from last night started on yesterday).
- FIX: the pocket watch beside the digital clock appears in less wide clock areas too.
- FIX: FindMyCar permission: the card says what to do (update FindMyCar if it does not define the permission; open app settings when Android shows no question).
- FIX: an alarm at exactly 00:00 is treated as a leftover and hidden (the Settings diagnostic row still shows what the system reports).
- Places: a clear hint on how to show the weather of several places in the widget.
- Text on the wallpaper: size (70-160 %) and more colours (sky, mint, rose).
- Not verified on a real phone: all of the above.

## 0.13.1
- FIX: on Friday evening after sunset the times row showed nothing; it now shows when Shabbat ends (found in the release review; regression test added).

## 0.13.0
- Shabbat / holiday entry and exit times and fast start/end times (`ShabbatTimes`): a widget row and sun-card lines for one or several places (`showShabbatTimes`, `timesPlaceIds`).
- Wear OS status tile now also shows the Shabbat/fast times, the next alarm and the parked vehicles (`WearState.times/alarm/parking`).
- Not verified on a real phone or watch: the times against a trusted source, the row layout, the tile on a watch.

## 0.12.0
- Round 9 art integrated: 12 Hebrew-month ornaments, Shabbat candles, radio badge (`MonthOrnaments`); six more badges are in the app for a later per-station choice.
- Known art issue: radio_badge_4 (violet) and radio_badge_6 (rose) lose colour in keying (magenta-leaning, as with the Purim mask); they are not used yet; regenerate them on a different key colour before a per-station choice.
- Not verified on a real phone: how the ornaments look in the corner and the radio badge in the music bar.

## 0.11.0
- Themes gallery in Settings -> Look (seven ready-made looks).
- Next six hours row in large wide widgets (`showHourly`): icon, temperature, rain-chance bar.
- Steps card: weekly goal ring and streak (`stepsDailyGoal`).
- Still not built: seasonal Hebrew-month ornaments and radio-station logos (need ChatGPT art, prompts in `docs/prompts`), Wear OS tile.
- Not verified on a real phone: the hourly row layout, the ring.

## 0.10.0
- Pocket watch beside the digital clock replaces the golden-hour card on the clock (golden hour stays on the sun card).
- Today card: "Read my day aloud"; from 18:00 the first event of tomorrow.
- Parked vehicles: "Navigate to the car" and an opt-in reminder after N hours (`parkedReminderHours`).
- Weekly automatic backup to Downloads (`weeklyBackup`, Android 10+).
- Still not built: seasonal ornaments, themes gallery, hourly strip, Wear tile, steps goal ring, radio logo art, music tap-to-open.
- Not verified on a real phone: text-to-speech, the geo link, reminders, the backup file, the pocket watch beside the clock.

## 0.9.1
- Text on the wallpaper (date line, alarm, timers, world clocks, sun times): choose its colour and an optional soft plate behind it (`textColor`, `textPlatePct`).
- A small gold analog pocket watch beside the big digital clock (`goldenClock`; the owner meant the pocket watch, not golden hour).
- Not verified on a real phone: looks and sizes.

## 0.9.0
- Jewish events: the widget date line shows the next Rosh Chodesh / fast / holiday (`showJewishEvents`, `jewishEventsDays`); new "Jewish events" dashboard card.
- Weather warnings for heat, strong wind and high UV on the weather card; opt-in daily notification (`weatherWarnings`).
- Golden hour and blue hour on the sun card.
- Calm night (`calmAtNight`); per-widget number font, number of places and tomorrow line.
- Not built yet from the suggestion list: seasonal ornaments for Hebrew months, themes gallery, hourly strip in the large widget, parked-car navigation and reminder, weekly backup, Wear tile, "read my day", steps goal ring, evening calendar preview.
- Not verified on a real phone: all of the above (CI proves compile and unit tests only).

## 0.8.0
- Weather: up to 3 saved places side by side in the widget panel (`weatherPlaceCount`); a small tomorrow high/low (`showTomorrow`); number fonts (`numberFont`) for clock digits and temperatures.
- Settings: the live widget preview is pinned at the top (`SettingsPreview`).
- Alarm: the widget's alarm tap goes through our own `openalarm` screen (owner app, system list, known clock apps, in-app card); Settings shows the alarm the system reports and its owner app, with "Ignore alarms from this app" (`ignoredAlarmPackages`) for a phantom 00:00 alarm.
- Updates: daily check (`UpdateCheckWorker`) with a Home banner and one quiet notification (`autoUpdateCheck`).
- "Our apps": download and install PresentSimple, SoundLikeIt and FindMyCar from inside the app (`AppInstaller`).
- Parked vehicles card from FindMyCar (permission `READ_PARKING`), each vehicle with its address; offers the download when FindMyCar is missing.
- Not verified on a real phone: all of the above (CI proves compile and unit tests only).

## 0.7.0
- The music bar is back, without "Notification access": SoundLikeIt 0.65.0 publishes its media-session token through a read-only provider guarded by its own permission `READ_NOW_PLAYING`; `MusicWatcher` builds a `MediaController` (song, next song, play state, play/pause/next); `MusicStateReceiver` (sender must hold the permission) redraws the widget on playback changes; Settings -> Permissions has a "Now playing" row (shown only when SoundLikeIt is installed).
- Docs: `docs/MUSIC_INTEGRATION.md`, DATA_AND_PRIVACY permission table, USER_GUIDE, SETTINGS_REFERENCE.
- Not verified on a real phone: the permission prompt, token validity after SoundLikeIt restarts, redraw timing.

## 0.6.1
- FIX: Google Play Protect blocked the install ("App blocked to protect the device ... sensitive personal information"). Cause: the 0.5.0 music banner declared a Notification-access service. It is removed (no `NotificationListenerService` in the APK); the music banner has no live source for now and Settings says so. A `RepoHygieneTest` guard fails the build if the manifest ever declares a notification listener, accessibility service or SMS permission again.

## 0.6.0
- "Move to a new phone" (Settings -> Backup and sharing): writes the full backup (`CWB1:` text) to a private cache file and opens the share sheet (Bluetooth, Quick Share, WhatsApp, Drive); on the new phone "Load backup from file" restores it. Nothing is sent unless the person picks a target; no new permission.
- Wording: the music app is now called SoundLikeIt (package unchanged).

## 0.5.1
- OS Music is optional: when it is not installed, Settings -> Music banner says so and hides the "Notification access" button; the widget never shows the banner and nothing fails (taps fall back to the clock). Test `noMusicAppMeansNoBannerAndNoFailure`.

## 0.5.0
- Music banner: while the owner's music app (OS Music) is playing, the widget shows a small pill in the widget's own style: current song, next song, and play/pause + skip buttons. A radio broadcast shows the station only (no next, no skip). Tapping the name opens the player.
- Settings -> Music banner: a switch to hide it, and a button to the system "Notification access" screen (the one permission Android requires to see another app's media session; no notification is read or stored).
- The banner is planned like every other section (never takes the clock's share, absent on tiny widgets, bottom row), mirrors for Hebrew, buttons have TalkBack labels and 40 dp tap zones. Clock-only and weather widgets never show it.

## 0.4.0
- New dashboard card "Today and next": holiday, weather, alarm, next events, timers, special events and sunset / candle lighting in one list.
- Launcher shortcuts, candle-lighting notification, backup to/from a file, upcoming events on the watch tile.
- Analog dial shows the daylight arc; rain / snow over the dashboard weather card; holiday picture and style preview animate in.
- Watch tile with the phone's weather and running timers (Data Layer link; read-only).
- Share the app directly by WhatsApp or e-mail (next to link / APK) in Settings -> Updates.
- Wear OS date tile (`ClockWiseWear.apk`, standalone): weekday + date, Hebrew date, holiday or weekly portion.
- Interval timer (work / rest / rounds) on the countdown card.
- Optional air quality / UV / pollen line on the dashboard weather card (off by default; one extra Open-Meteo host).
- "Shabbat ended" notification at nightfall (with Shabbat mode on).
- Ornaments: Purim mask no longer keyed out, Star of David on the flag, Hanukkah picture per day (1-8 candles).
- Direct read of upcoming events from the Special Events app (its new read-only provider), with the calendar as fallback.
- Weekly Torah portion and Omer count; Hanukkah ornament per day; Shabbat and Yom Tov mode; bedside clock; UV and wind charts with comfort words and a rain-radar link; timer presets and a phone ringtone picker; TalkBack description, High-contrast and Big-text presets; two-column dashboard on tablets.
- Birthdays, anniversaries and memorials from the Special Events app (through its calendar) in the widget row and a dashboard card.
- Painted holiday ornaments in the widget corner and the dashboard header on the holiday (festive looks).
- Per-widget settings: each placed widget can have its own look and items.
- Emulator UI tests with screenshots; complete documentation set kept honest by repo tests.

## 0.3.0
- Weekly portion, Omer, Hanukkah picture per day, Shabbat mode, bedside clock, timer presets and ringtones (first build on the `latest` release; its notes were folded into 0.4.0 below).
## 0.2.0
- Dashboard home screen with animated, customisable cards (widget preview, date and holidays, weather, places, alarm, events, sun and nightfall, steps, world clocks, map) and drill-downs; shortcuts to the calendar and alarm apps.
- Hourly forecast with animated charts (temperature, rain, humidity); several places side by side; map place picker (OpenStreetMap) and places around the world with local time.
- Several labelled stopwatches and countdowns with pause, restart and cancel; per-countdown ringtone and vibration; days-until-event cards; timers show in the widget.
- Widget: tap each part to open the matching app, settings gear, smart content, quiet hours, festive holiday looks, automatic night look, widget status and repair.
- Updates and sharing from inside the app; nightfall and candle lighting; steps counter; rain alert; backup and share-my-look codes; first-run guide; silver and rose-gold pocket watch.

## 0.1.0
- Foundation: native Android app with a transparent, resizable home-screen widget (flip cards, digital, analog, minimal).
- Hebrew + Gregorian date, holidays, weather (Open-Meteo) with max/min and rain/sunny outlook, next alarm, today's calendar events banner, extra time zones, sunrise/sunset.
- App: live widget preview, settings (look, what to show, places, time zones, alarm app, calendar, units), weather details by hour.
