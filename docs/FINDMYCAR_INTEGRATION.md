# FindMyCar integration (parked vehicles)

The "Parked vehicles" dashboard card shows where each vehicle is parked, with the address, from the FindMyCar app (`com.ohadsam.findmycar`, ohadsam/find_my_car). Rule: no notification listener / accessibility / SMS permission (Play Protect).

## Contract (mirror of FindMyCar's `docs`/CLAUDE.md section "ClockWise provider")
- Custom permission `com.ohadsam.findmycar.permission.READ_PARKING` (dangerous), declared by FindMyCar, requested here at runtime (Settings -> Permissions, or the card itself). Row visible only when FindMyCar is installed.
- Provider `content://com.ohadsam.findmycar.public`: `call("parkings")` returns a Bundle with `json`, a JSON array of the vehicles that are parked now: `{id, name, icon, address, lat, lng, timestamp}` (address may be empty until reverse geocoding finishes; `timestamp` ISO-8601).
- `FindMyCarSource.parked(ctx)` -> `ParkedVehicles.parse` (strings cleaned and clamped: they come from another app).
- Not installed: the card shows `OurAppRow` (download + install through `AppInstaller`, same source as the store: `releases/latest/download/FindMyCar.apk`).

## Not verified (needs a phone)
The permission prompt when FindMyCar is installed after ClockWise; that FindMyCar's release asset is installable over the sideloaded copy.
