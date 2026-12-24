# Settings reference

Every field of `WidgetSettings` (`core/src/main/kotlin/com/clockweather/core/widget/WidgetSettings.kt`). One JSON string in SharedPreferences `settings`/`json`, always passed through `sanitized()` (clamps ranges, drops bad ids, caps lists), so old or corrupt data loads. **A repo test fails if a field is missing here - add a row in the same change as the field.**

Scope: **W** = affects the home-screen widget, **D** = the in-app dashboard, **S** = a sub-setting of something else.

| Field | Type | Default | What it does |
|---|---|---|---|
| `version` | `Int` | `VERSION` | Schema version of the stored JSON (always rewritten by `sanitized()`). |
| `clockStyle` | `ClockStyle` | `ClockStyle.FLIP` | Clock look: FLIP cards, DIGITAL, ANALOG (plain dial), MINIMAL, POCKET (golden pocket watch). |
| `paletteId` | `String` | `"classic_white"` | Colour palette id from `Palettes.ALL` (card, digit, panel, accent colours). |
| `pocketMetal` | `String` | `"gold"` | [PocketMetal.id], used by the pocket-watch style only. |
| `backgroundAlphaPct` | `Int` | `0` | Plate behind everything: 0 = fully transparent (default, the owner's request). |
| `panelAlphaPct` | `Int` | `75` | Plate of the weather/info panel under the clock. |
| `cornerRadiusDp` | `Int` | `18` |Corner radius (dp) of the plate and panels. |
| `scalePct` | `Int` | `100` | Extra scale on top of the automatic fit to the widget size. |
| `use24h` | `Boolean` | `true` | 24-hour (true) or 12-hour clock. |
| `showAmPm` | `Boolean` | `true` | Show AM/PM next to a 12-hour time. |
| `showClock` | `Boolean` | `true` | Show the clock section. |
| `showWeather` | `Boolean` | `true` | Show the weather panel (icon, temperature). |
| `showHiLo` | `Boolean` | `true` | Show today's max / min. |
| `showOutlook` | `Boolean` | `true` | Show the rain/sunny outlook text. |
| `showGregorianDate` | `Boolean` | `true` | Date line: Gregorian date. |
| `showHebrewDate` | `Boolean` | `true` | Date line: Hebrew date. |
| `showHolidays` | `Boolean` | `true` | Date line: today's holiday with its badge. |
| `showAlarm` | `Boolean` | `true` | Next-alarm chip. |
| `showAgenda` | `Boolean` | `true` | Today's calendar events banner. |
| `showMusic` | `Boolean` | `true` | Music banner switch. The bar needs SoundLikeIt 0.65.0+ and the "Now playing" permission (Settings -> Permissions); without them it never appears. |
| `showWorldClocks` | `Boolean` | `true` | Extra time-zone row. |
| `showSteps` | `Boolean` | `false` | Steps today in the footer (also starts `StepWorker`). |
| `showSunTimes` | `Boolean` | `true` | Sunrise/sunset in the footer. |
| `showNightfall` | `Boolean` | `true` | Nightfall (tzeit) and, on a Shabbat / Yom Tov eve, candle lighting, next to the sun times. Needs [showSunTimes]. |
| `fahrenheit` | `Boolean` | `false` | Temperatures in Fahrenheit. |
| `rainLikelyFromPct` | `Int` | `50` | Rain chance (%) from which the outlook says "rain likely" and the rain alert fires. |
| `rollHebrewAtSunset` | `Boolean` | `true` | The Hebrew date changes at sunset instead of midnight. |
| `inIsrael` | `Boolean` | `true` | Israel holiday rules (one day) instead of diaspora (two days). |
| `language` | `String` | `"system"` | "system", "he" or "en". |
| `calmAnimations` | `Boolean` | `false` | No flip, lid or weather animation anywhere (dashboard too). |
| `animateWeather` | `Boolean` | `true` | Weather illustration loop on every minute tick while the screen is on. |
| `places` | `List<PlaceSetting>` | `emptyList()` | Saved places (max 4) used by the widget and the dashboard. `isCurrent` = follow my location. |
| `worldPlaces` | `List<PlaceSetting>` | `emptyList()` | Extra places around the world, shown with their weather and local time on the dashboard (not used by the widget). |
| `activePlaceId` | `String?` | `null` | Which saved place the widget shows. |
| `worldClocks` | `List<ClockZoneSetting>` | `emptyList()` | Extra time zones (max 3) for the widget row. |
| `alarmPackage` | `String` | `""` | Package whose next alarm is shown; empty = any alarm app (the system's next alarm). |
| `alarmShowWithinHours` | `Int` | `24` | Show the alarm chip only when the alarm is within this many hours (0 = always). |
| `agendaCalendarIds` | `List<Long>` | `emptyList()` | Calendar ids read for events (empty = all). |
| `bedsideButtons` | `String` | `"night"` | Which small buttons the widget corner shows left of the gear: `none`, `night` (moon, opens night clock), `desk` (sun, opens desk clock) or `both`; shown from 150 x 90 dp. Replaces the old on/off `showBedsideButton`. |
| `showSettingsButton` | `Boolean` | `true` | Small gear in the widget corner that opens the app settings. |
| `seasonalTheme` | `Boolean` | `false` | Festive palette on the holiday itself ([Season]). |
| `autoDayNight` | `Boolean` | `false` | At night (after sunset) use [nightPaletteId] instead of the chosen palette. |
| `nightPaletteId` | `String` | `"midnight"` |Palette used at night when `autoDayNight` is on. |
| `autoContent` | `Boolean` | `false` | Smart content: the widget and the dashboard show what matters now and drop what is empty ([com.clockweather.core.auto.AutoContent]). |
| `showSpecialEvents` | `Boolean` | `true` | Special events (birthdays, memorials) from the Special Events app: nearest one in the widget row and the dashboard card. |
| `specialEventsDays` | `Int` | `7` | The widget row shows a special event only when it is at most this many days away (1-30). |
| `showParsha` | `Boolean` | `true` | Date line: the weekly Torah portion on Friday and Shabbat (Hebrew UI). |
| `showOmer` | `Boolean` | `true` | Date line: the Omer count (days 1-49). |
| `showAirQuality` | `Boolean` | `false` | Dashboard weather card: one line with air quality, UV and pollen (needs the extra host `air-quality-api.open-meteo.com`; off by default). |
| `shabbatMode` | `Boolean` | `false` | From candle lighting to nightfall: no animations and no rain alerts; one "candle lighting" notification 15 minutes before it and one "Shabbat ended" notification at nightfall (needs the notification permission). |
| `showTimers` | `Boolean` | `true` | Show an active stopwatch / countdown as a row in the widget. |
| `musicRowActive` | `Boolean` | `false` | DERIVED, never stored: the app sets it while OS Music plays so the layout reserves the banner row. |
| `timerRowActive` | `Boolean` | `false` | DERIVED, never stored by the user: the app sets it from the timer state so the layout plan reserves the row. |
| `showJewishEvents` | `Boolean` | `true` | Widget date line: also show the next Jewish special day when none is today. |
| `jewishEventsDays` | `Int` | `3` | How many days ahead that line looks (1-14). |
| `weatherWarnings` | `Boolean` | `false` | Notify once a day about heat, strong wind or high UV at the active place (opt-in; needs the notification permission). |
| `nativeClock` | `Boolean` | `false` | The time is a real system `TextClock` (updated by the launcher exactly on the minute) instead of digits painted into the widget picture. Only for the plain digital (thin / bold / mono) and minimal looks in the default number font; no animation, shadow or graded digit colour. Other looks stay a picture. |
| `calmAtNight` | `Boolean` | `false` | No widget animations between sunset and sunrise. |
| `backgroundGradient` | `String` | `none` | Two-colour gradient behind the widget (`aurora`, `dusk`, `ocean`, `ember`, `forest`, `candy`, `mono`, `gold`, `sky`, `rose`, `lagoon`, `royal`; see `BackgroundGradients`); drawn at `backgroundAlphaPct`. |
| `textColor` | `String` | `auto` | Colour of loose text on the wallpaper: `auto` (theme), `light`, `dark`, `gold`, `sky`, `mint`, `rose`. |
| `textScalePct` | `Int` | `100` | Size of that text, 70-160 %. Applies to the date line (holidays, Jewish events), alarm, timers, world clocks, Shabbat / fast times and the sun and steps row. |
| `textFont` | `String` | `default` | Font of loose text on the wallpaper (same ids as `numberFont`). |
| `elementColors` | `Map<String,String>` | `{}` | Colour per text line (`date`, `alarm`, `timers`, `world`, `times`, `footer`); a missing line follows `textColor`. |
| `textPlatePct` | `Int` | `0` | Opacity of a soft plate behind that text (0 = none). |
| `analogFace` | `String` | `"classic"` | Analog dial: classic, minimal, numbers, roman, dots, modern, bar. |
| `dialArt` | `String` | `"none"` | Painted dial background of the analog clock: none, wood, marble, enamel, carbon, sunburst, guilloche (art `dial_<id>`; marks and hands turn light on the dark ones). |
| `bedsideLook` | `String` | `"night_white"` | Look of night mode: night white, amber, red, blue or analog (a desk look stored here by an older version moves to `deskLook`). |
| `deskLook` | `String` | `"desk_sunrise"` | Look of desk mode: sunrise, ocean, forest, flip cards, bright analog or light paper. |
| `bedsideItems` | `String` | `"temp,hilo,date,alarm"` | Comma list of what the desk / night screen shows: temp, hilo, date, hebrew, alarm, sun. |
| `analogHands` | `String` | `"round"` | Analog hands: round, sword, slim, bold. |
| `digitalStyle` | `String` | `"thin"` | Digital clock design: thin, bold, mono, stacked (hours over minutes), pill. |
| `goldenClock` | `Boolean` | `false` | Digital clock: a small analog pocket watch beside the time (wide widgets). |
| `weeklyBackup` | `Boolean` | `false` | Write ClockWise-backup.txt to Downloads once a week (Android 10+, no permission). |
| `parkedReminderHours` | `Int` | `0` | Notify once when a FindMyCar vehicle has been parked this many hours; 0 = off. |
| `showHourly` | `Boolean` | `false` | Large widgets: a row with the next six hours (icon, temperature, rain-chance bar) under the weather panel. |
| `stepsDailyGoal` | `Int` | `8000` | Daily step goal (1,000-30,000) for the weekly ring and the streak on the steps card. |
| `cardColor` | `String` | `auto` | Colour of the flip cards (`CardColors` id: white, graphite, black, red, orange, yellow, green, teal, blue, navy, purple, pink, gold, sunset, ocean, aurora, berry, forest); wins over the palette, the seasonal look and the night look. The digit colour follows automatically. |
| `showParkingRow` | `Boolean` | `true` | A widget row with the vehicles parked right now, from FindMyCar (needs its permission); tap opens FindMyCar. |
| `parkingRowActive` | `Boolean` | `false` | DERIVED, never stored: the app sets it while FindMyCar reports an active parking, so the layout reserves the row. |
| `timesRowActive` | `Boolean` | `false` | DERIVED, never stored by the user: the app sets it while Shabbat / fast times apply so the layout reserves the row. |
| `showShabbatTimes` | `Boolean` | `true` | Widget row (and sun card): candle lighting and end of Shabbat / holiday together, from the day before the eve until it ends (Thursday, Friday and Shabbat itself); fast start and end from the day before and on the fast day. |
| `timesPlaceIds` | `List<String>` | `emptyList()` | Saved places (max 3) whose times are shown; empty = the active place. |
| `rainAlert` | `Boolean` | `false` | Notify when rain is about to start at the active place (opt-in; needs the notification permission). |
| `quietHoursEnabled` | `Boolean` | `false` | Quiet hours: no animations and no alerts between these hours. |
| `quietFromHour` | `Int` | `23` |Quiet hours start (hour of day). |
| `quietToHour` | `Int` | `7` |Quiet hours end (hour of day); wraps past midnight when smaller than the start. |
| `weatherAppPackage` | `String` | `""` | Weather app opened by a tap on the weather; empty = the weather screen of this app. |
| `perWidget` | `Map<String, WidgetOverride>` | `emptyMap()` | Per placed widget (key = appWidgetId): own clock style, palette, transparency, scale, 24h, and which sections show; null fields follow the global value (`forWidget(id)`). Edited in Settings -> Widgets on my home screen. |
| `dashboardOrder` | `List<String>` | `emptyList()` | In-app dashboard: card order and hidden cards ([com.clockweather.core.dashboard.DashTile] ids); empty = defaults. |
| `dashboardHidden` | `List<String>` | `emptyList()` | Dashboard cards the owner hid. |
| `agendaRotateSeconds` | `Int` | `30` | Seconds each item stays in a banner with several items (events, parked vehicles): 10, 15, 20, 30 or 60 (`Rotation.ALLOWED`; any other stored value becomes 30). Shown with a fade and a "2/3" counter; 10 and 15 s wake the phone often and settings warn about battery. |
| `agendaWarnMin` | `Int` | `15` | Minutes before a timed calendar reminder starts when its banner text turns yellow; 0 = never (0..120). |
| `agendaNowRedMin` | `Int` | `30` | Minutes from the reminder's start during which its text is red and carries the word "Now" / "עכשיו" in front; 0 = never (0..60). Replaces `agendaRedMin` (default was 15). |
| `agendaHideAfterMin` | `Int` | `120` | Minutes after its start when a timed reminder disappears from banner, list and Home; 0 = stays until it ends (0..720). All-day events are never hidden or coloured. |
| `agendaIncludeAllDay` | `Boolean` | `true` | Include all-day events. |
| `weatherPlaceCount` | `Int` | `1` | 1..3 saved places shown side by side in the widget weather panel (active place first, then the next saved ones). |
| `showTomorrow` | `Boolean` | `false` | Small "tomorrow" high/low in the weather panel. |
| `numberFont` | `String` | `default` | `NumberFont` id: typeface of the clock digits and temperatures (system families, nothing bundled). |
| `autoUpdateCheck` | `Boolean` | `true` | Check for a newer ClockWise (daily `UpdateCheckWorker` and on every app open, throttled 30 min): banner on Home + one quiet notification; never installs by itself. |
| `ignoredAlarmPackages` | `List<String>` | `[]` | Alarm apps whose alarm is never shown (Settings -> Alarm -> "Ignore alarms from this app"). |
