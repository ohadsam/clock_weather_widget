# Music integration (SoundLikeIt)

The widget's music bar shows what SoundLikeIt (`com.ohadsam.osmusic`, 0.65.0+) plays. Rule: **never** declare a notification listener, accessibility or SMS permission here (Google Play Protect blocks the install; `RepoHygieneTest` enforces it).

## Contract (mirror of SoundLikeIt's `docs/CLOCKWISE_INTEGRATION.md`)
- Custom permission `com.ohadsam.osmusic.permission.READ_NOW_PLAYING` (dangerous), declared by SoundLikeIt, requested here at runtime from Settings -> Permissions (row visible only when SoundLikeIt is installed).
- Provider `content://com.ohadsam.osmusic.public`: `call("session")` returns a Bundle with `token` (a `MediaSession.Token`), empty when nothing plays.
- `MusicWatcher.now(ctx)` builds a `MediaController` from the token: title, artist, duration <= 0 = live radio, next song from the queue, play state. `MusicWatcher.act` sends play/pause/skipToNext, or opens the app if the session is unavailable.
- SoundLikeIt sends the explicit broadcast `com.ohadsam.osmusic.action.STATE_CHANGED` to `MusicStateReceiver` (permission-protected on both sides, no data) when playback starts/stops; the receiver calls `ClockWidgetProvider.updateAll`.
- Song text is untrusted: `MusicBanner.lines` cleans and clamps it.

## Not verified (needs a phone)
Permission prompt when SoundLikeIt is installed after ClockWise; whether Media3 publishes the queue (next song) to the platform session; redraw latency while the song changes without a play-state change.
