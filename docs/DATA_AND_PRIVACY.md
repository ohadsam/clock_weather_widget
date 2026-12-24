# Data, permissions and privacy

The promise: **everything stays on the device**; the network is used only for the things below, only when needed, and every permission is optional. **Repo tests fail if a manifest permission or a network host in the code is missing from this file - update it in the same change.**

## 1. Permissions (AndroidManifest.xml)
| Permission | Why | Needed for | Without it |
|---|---|---|---|
| `INTERNET` | weather, city search, update check, map tiles | weather, places, updates, map | widget shows clock/date and the last cached weather |
| `ACCESS_COARSE_LOCATION` | optional "my location" place (approximate only) | the "my location" place (the last position is also kept on the phone only, so times stay right when no fix is available) | pick a city by search or map |
| `READ_CALENDAR` | today's events (Google Calendar syncs into the device calendar) and the calendar of the Special Events app (birthdays, memorials), read only | events banner / card | no events |
| `READ_NOW_PLAYING` (custom permission of SoundLikeIt) | read the playing song, next song and play state through SoundLikeIt's read-only provider (media-session token); play/pause/next from the banner | the music bar in the widget | no bar. Never "Notification access": it was removed in 0.6.1 because Google Play Protect blocks side-loaded apps that declare a notification listener, accessibility service or SMS permission (enforced by `RepoHygieneTest`) |
| `SCHEDULE_EXACT_ALARM` (<= API 32) and `USE_EXACT_ALARM` | the minute tick and the countdown end on the exact moment | clock accuracy, countdown | alarms become inexact (the clock may be late); Settings -> Permissions and Widget status say so |
| `RECEIVE_BOOT_COMPLETED` | re-arm the minute tick after a reboot | clock after reboot | the heartbeat worker repairs it within 15 min |
| `POST_NOTIFICATIONS` (Android 13+) | countdown finished, rain alert | those two notifications | no notifications |
| `ACTIVITY_RECOGNITION` | steps from the phone's step counter | steps | no steps |
| `READ_UPCOMING` (custom permission of the Special Events app) | read the upcoming events straight from its read-only provider (titles, types, dates) | birthdays/memorials in the widget without the calendar export | the calendar export route is used instead |
| `READ_PARKING` (custom permission of the FindMyCar app) | read which vehicles are parked and their address through FindMyCar's read-only provider | the "Parked vehicles" card | the card says how to allow it, nothing is read |
| `REQUEST_INSTALL_PACKAGES` | install an app update from inside the app | in-app update | install the APK by hand |
The Settings -> Permissions screen lists each one with its state and an Allow / Open settings button. It also shows the battery-optimization state of the app (read-only check, opens the system list; no permission is declared for it).

## 2. Network hosts (HTTPS only)
| Host | What is sent | When |
|---|---|---|
| `api.open-meteo.com` | rounded latitude/longitude of saved places | every 30 min by `WeatherWorker`, on refresh, when a place is added |
| `air-quality-api.open-meteo.com` | rounded latitude/longitude of the active place, only when "Air quality" is on | with each weather refresh |
| `geocoding-api.open-meteo.com` | the text you typed in place search | when you press Search |
| `github.com` and `githubusercontent.com` | nothing personal (a plain GET of `version.json` and the APK) | only when you press "Check for updates" / download |
| `www.windy.com` | opened in the browser (not by the app) only when you tap "Rain radar"; the place coordinates are in the link | only on that tap |
| `tile.openstreetmap.org` | the map area you look at, your IP address | only after you press "Show map" |
No analytics, no ads, no accounts, no crash reporting. The phone's own geocoder (Android `Geocoder`) may be used to name a tapped map point; that is the phone's service, not ours.

## 3. What is stored on the device (SharedPreferences, app-private)
| File | Content |
|---|---|
| `settings` / `json` | all settings (`docs/SETTINGS_REFERENCE.md`), including saved places and calendar ids |
| `forecast` | raw weather JSON per place + fetch time |
| `timers` | stopwatches, countdowns (labels, sound / ringtone choices), saved presets, date countdowns |
| `tick` | when the minute tick last ran and how late the last 30 ticks were (shown in Settings -> Widget status) |
| `diag.log` (app-private file, newest ~200 KB) | diagnostic log of widget ticks, alarms armed, screen wake-ups and errors; no places, titles or names; shown in Settings -> Widget status, leaves the phone only if the owner copies or shares it, cleared by "Clear" |
| `steps` | today's baseline and last reading of the step counter |
| `airq` | last air-quality JSON of the active place (only when switched on) |
| `wear_sync` | the last state sent to the watch (to send only changes) |
| `rain_alert` | when the last rain notification was shown |
| `parking_reminder` | per parking, the start time we already reminded about |
| `steps_history` | daily step totals of the last 30 days (never leaves the phone) |
| `weather_warning` | the day the last weather-warning notification was shown |
| `candle_alert` | the date of the last "candle lighting" notification |
| `havdalah_alert` | the date of the last "Shabbat ended" notification |
| `update` | last install status |
| `guide` | whether the first-run guide was shown |
Cache directories: `cache/updates` (a downloaded APK, replaced on the next download), `cache/share` (the APK copy made for sharing), `cache/osmdroid` (map tiles). Backup (`allowBackup=true`) lets Android's own backup restore these on a new phone.

## 4. What leaves the device by user action
- "Share my look" (`CW1:` code): appearance only, no places or personal data.
- "Back up all settings" (`CWB1:` text): **includes saved places and calendar ids**. The UI warns; keep it private.
- Backup to / from a file: only through the system file picker (the file you choose; no storage permission). It has the same content as the text backup (**includes saved places**).
- Move to a new phone: the backup text is written to `cache/share/ClockWise-backup.txt` and handed to the system share sheet; nothing leaves the phone unless the person picks a target.
- Share the app: a link or the APK itself.
- **Watch (Wear OS tile)**: when a paired watch has the same app installed, the phone sends it one small JSON (`WearSync`): the active place's name, temperature, high/low, rain chance, sky word and the label and end time of the running / paused countdowns. It travels over the Google Play services Data Layer between the owner's own devices (Bluetooth / Wi-Fi); no server, no new permission, nothing is sent when no watch is paired. The watch keeps the last copy in its own app-private storage. The phone app depends on `play-services-wearable` for this.

## 5. Untrusted input
Calendar titles/locations, place names, pasted codes and the update manifest are treated as untrusted: length-clamped, control and bidi characters stripped (`Untrusted.clean`), JSON parsed defensively with size caps, and everything stored passes `WidgetSettings.sanitized()` or a list `clean()`.

## Automatic update check and downloading our other apps (0.8.0)
Once a day (switch: Settings -> Updates) ClockWise asks `github.com` for the release manifest and compares one version number; nothing is downloaded or installed without a tap. "Our apps" downloads an APK from the owner's own GitHub releases (host allow-list `github.com` / `*.githubusercontent.com`, SHA-256 checked when the release publishes one, package name and signing key checked) and hands it to Android's installer, which asks for confirmation.
