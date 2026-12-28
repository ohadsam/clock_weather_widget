# Features reference

What the app does, where the code is, which setting controls it and how it is tested. For the owner-facing description see `docs/USER_GUIDE.md`; for design see `docs/ARCHITECTURE.md`. **A repo test fails if a dashboard card id is missing from the table in section 2 - add a row in the same change as a new card.**

## 1. The home-screen widget
Rotating banners (events, parked vehicles): every 10-60 s as chosen (default 30), fade, "2/3" counter (`Rotation`, rotation tick). Desk mode / night clock: ten looks and a choice of shown lines (`BedsideScreen`, `BedsideLooks`); the Home widget controls fold away. Adding any widget opens a 5-step wizard (look, content, permissions/apps, size; `WidgetWizard`). Eleven widget types (picker entries): classic (everything), clock only, weather, agenda (events + alarm), strip (one slim row), plus small tiles (clock 2x2, weather, Hebrew/Gregorian date, next alarm + event, sun + Shabbat times) and a 4x2 clock + weather. Settings -> Widgets tells what a widget's size hides and suggests a taller size or the bigger type (`WidgetFit`). Six painted dial backgrounds (`dialArt`), analog dials, hands and digital designs are chosen in Look (`analogFace`, `analogHands`, `digitalStyle`). All share `ClockWidgetProvider`; the type only changes `WidgetKind.shape(settings)`.

| Feature | Code | Settings | Tests |
|---|---|---|---|
| Clock styles: flip cards, digital, minimal, plain analog, golden pocket watch (gold / silver / rose gold, lid opens on the hour) | `WidgetRenderer.drawClock/drawFlip/drawPocketWatch`, `FlipMath`, `PocketWatchGeometry` | `clockStyle`, `pocketMetal`, `use24h`, `showAmPm`, `scalePct` | `WidgetRendererTest`, `FlipMath` tests, `PocketWatchGeometryTest` |
| Transparent plate, palettes, presets | `Palettes`, `Preset` | `paletteId`, `backgroundAlphaPct`, `panelAlphaPct`, `cornerRadiusDp` | palette contrast test |
| Weather panel: animated painted illustration, now, max/min, rain/sunny outlook, stale label | `WeatherArt`, `WeatherOutlook`, `Freshness` | `showWeather`, `showHiLo`, `showOutlook`, `fahrenheit`, `rainLikelyFromPct`, `animateWeather` | `OpenMeteoTest`, `WeatherAnimTest` |
| Date line: Gregorian + Hebrew date (rolls at sunset), holiday with painted badge | `HebrewCalendar`, `Holidays`, `HolidayBadge` | `showGregorianDate`, `showHebrewDate`, `showHolidays`, `rollHebrewAtSunset`, `inIsrael` | `HebrewCalendarTest`, `HolidayBadgeTest` |
| Next alarm (SmartRing or any alarm app) | `AlarmSource`, `AlarmIndicator` | `showAlarm`, `alarmPackage`, `alarmShowWithinHours` | `AgendaAlarmTest` |
| Today's events banner (device calendar, so Google Calendar) | `CalendarSource`, `Agenda`, `CalendarChangeWorker` | `showAgenda`, `agendaCalendarIds`, `agendaRotateSeconds`, `agendaIncludeAllDay` | `AgendaAlarmTest` |
| World clocks row | `WorldClock` | `showWorldClocks`, `worldClocks` | `ClockTest` |
| Footer: sunrise/sunset, nightfall, candle lighting, steps | `SunTimes`, `Zmanim`, `StepSource`, `StepMath` | `showSunTimes`, `showNightfall`, `showSteps` | `SunTimesTest`, `ZmanimTest`, `StepMathTest` |
| Timers row (up to 3 labelled timers + nearest date countdown) | `TimerList.widgetLines`, `DateCountdowns.widgetLine`, `drawTimers` | `showTimers` | `TimersTest`, `TimerItemsTest` |
| Special events row: the nearest birthday/memorial within N days (from the Special Events app's calendar), e.g. "🎂 דני · בעוד 3 ימים" | `SpecialEvents` (core), `SpecialEventsSource`, `Snapshot.special` | `showSpecialEvents`, `specialEventsDays` | `SpecialEventsTest` |
| Holiday ornament (painted) in the top corner on the holiday, with festive looks on | `drawOrnament`, `Season.ornament`, `orn_*.webp` | `seasonalTheme` | `TimerItemsTest` (seasons) |
| Date line extras: weekly Torah portion (Fri/Sat), Omer count; Hanukkah ornament changes every day with that day's candles (night starts at sunset) | `Parsha`, `Omer`, `Season.ornamentKey/effectiveDay` | `showParsha`, `showOmer` | `JewishDayTest` |
| Shabbat and Yom Tov mode (calm look, no alerts) | `ShabbatMode`, tick in `ClockWidgetProvider` | `shabbatMode` | `JewishDayTest` |
| TalkBack sentence for the whole widget; reduce-motion follows the system; High contrast and Big text presets | `Speech`, `WidgetSpeech`, `Preset` | - | `JewishDayTest` |
| Tap zones: clock -> app, date/events -> calendar, weather -> weather app or our weather screen, alarm -> alarm app, footer -> sun screen, gear -> Settings | `TapZones`, `WidgetTaps`, `widget_clock.xml` | `showSettingsButton`, `weatherAppPackage` | `TapZonesAndHealthTest` |
| Music banner: current + next song, play/pause/skip, radio station (OS Music) | `MusicWatcher`, `MusicBanner`, `Section.MUSIC_BANNER` | `showMusic` | `MusicBannerTest`, `MusicSectionTest`, `WidgetRendererTest` |
| Smart content (show only what matters now) | `AutoContent.apply` in `Snapshot` | `autoContent` | `AutoContentTest` |
| Festive holiday looks, automatic night look | `Season`, `Appearance` | `seasonalTheme`, `autoDayNight`, `nightPaletteId` | `TimerItemsTest` (seasons) |
| Quiet hours (no animation, no alerts) | `QuietHours`, tick in `ClockWidgetProvider` | `quietHoursEnabled`, `quietFromHour`, `quietToHour` | `TimersTest` |
| Per-widget settings: each placed widget can have its own style, palette, transparency and shown sections; the rest follows the global settings | `WidgetOverride`, `WidgetSettings.forWidget`, `Snapshot.build(widgetId)`, `WidgetsSection` | `perWidget` | `PerWidgetTest` |
| Calm animations | checks in tick | `calmAnimations` | - |

## 2. The in-app dashboard (home screen)
`HomeScreen` shows the cards chosen and ordered in Settings -> Dashboard (`Dashboard`, `DashboardEditor`). Cards slide in (skipped in calm mode); tap = drill-down; most have a button to the source app (`SourceApps`).

| Card id | What it shows | Code | Drill-down |
|---|---|---|---|
| `widget` | live widget preview (same renderer), size/wallpaper switches, style, presets, "add widget" | `WidgetTile` | - |
| `today` | **Today and next**: one list of the day's holiday / weekly portion / Omer, weather, alarm, next calendar events, running timers, close special events and the evening's candle-lighting or sunset time (`TodaySummary`, max 9 rows; leads the dashboard with the widget) | `TodayTile` | `TimerItemsTest.todaySummary...` |
| `jewish` | next Jewish special days (Rosh Chodesh, fasts, holidays) with days to go | `JewishTile` | - |
| `date` | Gregorian + Hebrew date, holiday, Omer, weekly portion, and the Shabbat / holiday / fast times (candle lighting, end of Shabbat, fast start and end) | `DateTile`, `TimesPlaces` | `DashDetailScreen(DATE)` = the day browser (`DayBrowserPane`, `DayBrowser`): step by day / week or pick a date; shows that day's dates, holidays, portion, Omer, times, sun times and calendar events, then the notable days after it |
| `weather` | animated icon, now, max/min, rain chance | `WeatherTile` | `WeatherScreen` (pager over places, animated hourly charts: temperature / rain / humidity / UV / wind; feels-like with a comfort word; UV words; rain-radar link) |
| `places` | every saved place at a glance (when 2+) | `PlacesOverview` | `WeatherScreen` at that place |
| `alarm` | next alarm | `AlarmTile` | `DashDetailScreen(ALARM)` + open the alarm app |
| `stopwatch` | any number of labelled stopwatches (start/pause, restart, cancel) | `TimerTiles` | - |
| `countdown` | any number of labelled countdowns, ring progress, per-timer sound (alarm / notification / phone ringtone / none / any ringtone picked with the phone's picker) + vibration, test button, saved presets (one tap starts "Eggs 8 min"); **interval timer** (work / rest / rounds, e.g. 40 s / 20 s x 8: a countdown whose segments chain; a short signal at each switch, the full alert at the end) via `IntervalPlan` | `TimerTiles`, `CountdownAlarm`, `Notifier` | - |
| `date_countdown` | days until a holiday or a chosen date | `DateCountdownTile` | - |
| `agenda` | today's events | `AgendaTile` | `DashDetailScreen(AGENDA)` + open calendar / event |
| `sun` | sunrise, sunset, nightfall, candle lighting | `SunTile` | `DashDetailScreen(SUN)`: 7 days |
| `steps` | today's steps (animated count) | `StepsTile` | - |
| `world` | world clocks | `WorldTile` | - |
| `special_events` | birthdays, anniversaries, memorials and other events from the Special Events app (next 60 days) | `SpecialEventsTile`, `SpecialEventsSource` | open the Special Events app |
| `weather` (week chart) | the weather screen's first tab: seven days of up to five places on one animated graph with rain / heat / cold marks, tap-a-day numbers and advice; days 6-7 flagged less certain, old forecasts flagged | `WeekChartPage`, `WeekChart` | tap a day |
| `parking` | where each vehicle is parked now, with the address, from the FindMyCar app (read-only provider, one-time permission); offers to download FindMyCar when it is missing | `ParkingTile`, `FindMyCarSource` | open FindMyCar; also an optional widget row (`showParking`) |
| `bedside` | night clock (and its sibling screen `desk`, desk clock with its own bright look): big time, chosen lines, screen on, bars hidden, brightness per mode; opened from the widget buttons (`bedsideButtons`) | `BedsideTile`, `BedsideScreen` | full-screen mode, tap to leave |
| `world_places` | weather + local time for up to 10 places around the world | `WorldPlacesTile` | `WeatherScreen` |
| `map` | summary + "open map" | `MapTile` | `PlacePickerScreen` |

## 3. Places, map, weather
- Saved places (max 4) feed the widget; world places (max 10) feed the dashboard. Search by name (Open-Meteo geocoding) or tap on the OpenStreetMap map (`PlacePickerScreen`, `OsmMap`); the picker previews weather and the local time before saving. The map loads only after "Show map". Names for tapped points come from the phone's `Geocoder`, else coordinates (`PlaceIds.coordLabel`).
- `WeatherWorker` refreshes every saved + world place every 30 minutes.

## 4. Alerts and timers
- Interval timer: the receiver of each ending segment starts the next one from the exact end time (no drift), re-arms the alarm and posts a short non-insistent notification; after a reboot `CountdownAlarm.restore` continues the chain.
- Countdown end: one exact `RTC_WAKEUP` alarm per running countdown -> `CountdownReceiver` -> notification channel per (sound x vibration) combination, insistent ring until dismissed or 5 minutes.
- Jewish events (`JewishEvents`): the date line of the widget also shows the next Rosh Chodesh / fast / holiday when it is within `jewishEventsDays`; the `jewish` card lists the next six.
- Weather warnings (`WeatherWarnings`, `WeatherWarningAlerts`): heat, strong wind, high UV on the weather card and as an opt-in notification once a day.
- Weather in words (`WeatherWords`): rain / snow strength + amount, wind steps, heat / sharav / humid heat / cold words; the weather screen (summary, each hour row, "Amount (mm)" chart, key), the Home weather card and the widget weather panel (two lines) all use it.
- Optional system clock (`nativeClock`, default off): a real `TextClock` over the clock area for the plain digital and minimal looks, updated by the launcher itself on the system minute (`NativeClock`, `ClockWidgetProvider.setNativeClock`, `res/layout/widget_clock.xml`); the picture leaves the time out (`RenderState.nativeTime`), the in-app preview always draws it.
- Golden and blue hour (`GoldenHour`) on the sun card. Calm night (`calmAtNight`): no animations after sunset. Per-widget number font, places count and tomorrow line.
- Readable text on light wallpapers (`textColor`, `textPlatePct`) and a small pocket watch beside the digital clock (`goldenClock`).
- Today card: "Read my day aloud" (phone text-to-speech) and, from 18:00, tomorrow's first calendar event. Parked card: navigate button (`geo:` link) and an opt-in "parked N hours" reminder. Weekly backup to Downloads (`WeeklyBackupWorker`).
- Themes gallery (`Themes`), a six-hour row in large widgets (`showHourly`), a weekly steps ring with a streak (`StepGoal`, `stepsDailyGoal`). Tapping the music banner already opens the SoundLikeIt player.
- Month ornaments (round 9 art): with festive looks on (`seasonalTheme`), a painted ornament of the Hebrew month sits in the corner when no holiday is on, and the Shabbat candles from Friday 14:00 to Saturday sunset. A radio broadcast shows a round broadcast badge in the music bar.
- Shabbat / holiday / fast times (`ShabbatTimes`, `TimesPlaces`): a widget row and sun-card lines for the places ticked in Places (else the active place), each in its own time zone. Wear tile (`StatusTileService`): weather, Shabbat/fast times, next alarm, parked vehicles, countdowns, events.
- Rain alert (`RainAlert`, `RainAlerts`): one notification when rain is about to start at the active place; opt-in; muted in quiet hours.
- Notifications need the Android 13+ permission; without it timers still work visually.

## 5. Updates, sharing, backup, guide
- Wear OS (`:wear`, `ClockWiseWear.apk`, same applicationId and signing key as the phone app): a **date tile** (computed on the watch) and a **weather + timers tile** fed by the phone over the Data Layer (`WearSync` -> `DataLayerService` -> `StatusTileService`); read-only, countdown lines are recomputed from their end time at each redraw (about once a minute, the system may stretch that).
- Design touches (2026-11-22): the analog dial draws a daylight arc from sunrise to sunset (`SunArc`); the dashboard weather card shows soft rain / snow while animation is on (`WeatherParticles`); the holiday picture in the header fades in; changing the clock style cross-fades the live preview; the pocket watch draws a chain when `chain_<metal>` art exists (round 8 prompt). Widget itself redraws once a minute, so these motions exist only in the app, not on the home screen.
- Launcher shortcuts (long-press the app icon): weather, desk clock, settings. Candle-lighting notification 15 min before (Shabbat mode on, `CandleAlert`). Backup to / from a file (system picker). The watch status tile also shows up to 2 upcoming special events.
- In-app update check/download/verify/install (`Updater`, `UpdatesSection`, `UpdateMath`); `latest-apk.yml` publishes `ClockWise.apk`, `.sha256`, `version.json`. Share the app straight to WhatsApp, by e-mail, as a link or as the installed APK (`AppSharer`; WhatsApp falls back to the chooser when it is not installed).
- Backup and sharing (`BackupSection`, `LookCode`): `CW1:` look code (no personal data), `CWB1:` full backup (includes places), restore by paste.
- First-run guide (`GuideDialog`), re-shown from Settings.
- Settings -> Permissions (`PermissionsSection`) and Settings -> Widget status (`WidgetStatusSection`: is the minute tick alive, repair button).

## 6. Hebrew / English / RTL
All strings exist in `values/` (Hebrew, default) and `values-en/` (tests enforce key and placeholder parity). The widget and the dashboard follow `language` (`system`/`he`/`en`). Clock digits stay LTR inside RTL text.

## 0.8.0 additions
- Weather panel: `weatherPlaceCount` (1..3 places side by side), `showTomorrow`, `numberFont` (`WidgetRenderer.drawWeatherCells`, `numberTypeface`).
- Settings: pinned live preview (`SettingsPreview`), "Our apps" (`OurAppsSection`, `AppInstaller`), daily update check (`UpdateCheckWorker`, `UpdateBanner`), alarm diagnostics and per-app ignore.
