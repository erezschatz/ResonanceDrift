# Changelog

One entry per change, written in the same commit as the change. Newest first.
Versions follow `app/build.gradle.kts` (`versionName`); *Unreleased* collects
what has not yet been installed on the phone as a numbered version.

## Unreleased

### 2026-11-28 — Two Material3 deprecations replaced · 1.0.6 (24)
- 1.0.5 is on the phone (Erez): album art and playback look right; a
  fuller check follows.
- Log-in: the password is an `OutlinedSecureTextField` over a
  `TextFieldState` (`AuthViewModel.password`) instead of a text field with
  `PasswordVisualTransformation`. The field cannot be copied from, and
  whether the last typed character flashes now follows the phone's "Show
  passwords" setting.
- Now Playing's seek bar uses the `SliderState` overload of `Slider`. The
  state is made anew when the duration changes; the drag-then-seek-on-release
  behaviour is unchanged.
- `./gradlew test` (151 JVM tests) passes, and debug and release build, on
  the Mac. Not yet installed on the phone.

### 2026-11-28 — Dependencies brought up to date · 1.0.5 (23)
- Tooling: AGP 9.4.1 → 9.5.3, Gradle 9.6.0 → 9.9.3 (wrapper regenerated),
  Kotlin 2.4.10 → 2.4.21, KSP 2.3.11 → 2.3.14. Android Studio on the Mac is
  now Rabbit 2 (2026.2.2).
- AndroidX: core-ktx 1.19.1, lifecycle 2.11.1, Compose BOM 2026.11.01
  (Compose 1.13), navigation3 1.2.2, DataStore 1.3.0. Kotlin libraries:
  coroutines 1.11.0, serialization 1.13.0. OkHttp 5.5.1, Coil 3.6.3.
- compileSdk is now 37.2 (block form in `app/build.gradle.kts`), because
  Compose 1.13 refuses anything below 37.1. targetSdk stays 37. D44.
- Unchanged, already current: activity-compose, material-icons-extended,
  Media3 1.11.1 (1.12 still RC), Room 2.8.5, JUnit 4, androidx.test.
- New deprecation warnings from Material3, left for now: `PasswordVisualTransformation`
  (AuthScreen) and the value/onValueChange `Slider` (NowPlayingScreen).
- `./gradlew test` run on the Mac after each group: 151 JVM tests, all pass;
  `assembleDebug` and `assembleRelease` (R8) build. Instrumented tests not
  run; not yet installed on the phone.

### 2026-11-27 — Shuffle forgets albums deleted on the server · 1.0.4 (22)
- Step 20, from Erez's report: shuffle picked an album deleted two weeks
  earlier. The album-pool refresh was upsert-only, so the stored pool that
  shuffle starts from (D37) never lost an album. It now replaces the stored
  albums with the server's list, deleting the missing ones and their songs
  (`LibraryDao.replaceAllAlbums`; logged as `library: N stored albums are
  gone from the server; removed`). D43.
- An album the server answers Not Found (4704) for is no longer played from
  the cache: it leaves the cache, and shuffle drops it from the pool and
  picks another at once (`AlbumShuffle.pickPlayable`, at most 5 empty
  picks). An unreachable server still plays the cached album.
- Tests written: three in `AlbumShuffleTest` (JVM), two in `LibraryDaoTest`
  and four in `LibraryRepositoryTest` (device). **Not compiled and not run**
  (no Android SDK in the cloud workspace); the 4704 answer is from Ampache's
  documentation, not yet seen from the real server. `AMPACHE.md` notes it.

### 2026-11-09 — Step 19 planned: skips by outcome
- New step file `docs/tasks/19-skips-by-outcome.md` and PLAN row. After the
  Ampache history reset (to 2026-11-07, D41's date) the app's 4 `skip` rows
  match only next-button presses; albums left mid-song for another album
  leave no skip. The step starts by reading the server's skip rule, then
  defines a skip by outcome. Docs only, nothing built.

### 2026-11-07 — Step 18 verified on the phone (1.0.3); nothing left planned
- Album detail and playlist detail both open with the playing song
  highlighted mid-screen; the list stays put on an auto-advance; an album
  with nothing of it playing shows no mark. Step 18 done. The plan has no
  open step.

### 2026-11-07 — Lists mark the playing song · 1.0.3 (21)
- Step 18: album detail and playlist detail highlight the row of the song
  the player is on, by song id, and scroll it to the middle of the screen
  once when the screen opens; afterwards the highlight follows the player
  and the list stays put (D42: Erez chose this over ReDrift's collapsed
  view). `ui/components/PlayingSong.kt`; tests in `PlayingSongTest`.
- W12 and W13 closed (below).

### 2026-11-07 — W12 and W13 closed
- W12 (one 429 after a doubled Play, 11-02) and W13 (audio-focus bursts in
  the car, 11-03) closed with the cause unknown and nothing to change;
  Erez could not recall either. The watch list is W8 alone.

### 2026-11-07 — Step 15 closed: the W7 test passes (1.0.2); phase 1 complete
- Paused at 11 s of a song still downloading, app swiped away, launched
  5.5 h later: the handshake for the expired token ran before the restore,
  the first stream request carried the new token, no 403, no recovery.
  `logs/resonancedrift-diagnostics-2026-11-07.txt`. Every acceptance
  criterion of step 15 is ticked; steps 15, 16 and 17 are done, which is the
  end of phase 1. Step 18 remains a proposal in the week review.

### 2026-11-07 — Steps 16 and 17 verified on the phone (1.0.2)
- One album played with a pause near the end of song 2: songs 1 and 2 once
  each in Ampache's recent plays, song 3 absent. Step 16 done.
- The queue panel opens at the current song and follows auto-advance while
  open. Step 17 done.

### 2026-11-07 — The week's fixes · 1.0.2 (20)
- The queue restore waits for a live session token: `Session.freshLogin()`
  re-handshakes when the stored expiry has passed, before the saved queue is
  set, so the first stream request of a run no longer carries yesterday's
  token (step 15 W7; 5 of 28 restores in the week got a 403, one audibly).
  Every handshake is now logged (`session: handshake (why)`). D40, which
  also accepts W2 (the connection reset after long pauses). Tests:
  `freshLogin` and `isStale` in `SessionTest`.
- The playback log gains the rest of what it could not say in the week:
  `load canceled` (W1) and `library: <what> failed (…)` for every refresh
  and fetch (W11). `LibraryRepository` logs through a callback wired in
  `AppGraph`, like `Session`.
- Step 16: the stream URL carries `cache=1`, so the server stops counting
  the prefetch as a play; `record_play` is the only source of plays. D41.
  Ampache's "now playing" box no longer shows the app's streams (accepted).
  Tests: `AmpacheUrlsTest`, `SongUriResolverTest`.
- Step 17: the Now Playing queue panel scrolls to the current song in a
  `LaunchedEffect` once the list has a viewport, and follows auto-advance
  and picks while open. `QueuePanelTest`. Not yet on the phone: Erez
  installs and runs the W7, step 16 and step 17 tests.

### 2026-11-07 — The week reviewed in full
- All sixteen diagnostics copies of 2026-10-26 to 11-06 are in `docs/logs/`
  (thirteen added), with a review and plan (`2026-11-07-week-review.md`):
  28 runs, no playback failure, one audible 1.3 s gap.
- That gap is a bug: the restore streams with the stored token before the
  launch handshake replaces it (W7, 5 of 28 restores got a 403; the recovery
  path handled the one that reached the player). Fix proposed for 1.0.2,
  not built.
- Step 15: acceptance criterion 1 ticked; W2 and W10 explained (connection
  resets after long pauses and handover outages, all retried unheard); W3,
  W4, W5, W6, W9 closed; W12 (one 429), W13 (focus-loss bursts) added.
  Step 18 proposed (lists mark the playing song). No code change.

### 2026-11-01 — Field logs compiled; steps 16 and 17 opened
- Diagnostics of 2026-10-30 and 11-01 and the Ampache server log of 10-30 are
  in `docs/logs/`, with a review (`2026-11-01-review.md`): no playback
  failure in five runs.
- Step 16: every song is registered twice by the server, once when the
  prefetch stream starts and once on `record_play`; fix proposed
  (`cache=1` on the stream URL), not built.
- Step 17: the Now Playing queue does not open at the current song; cause
  open.
- Step 15 gains W11, the review's evidence, a "For Erez" section (the only
  things asked of him; W3 and W9 downgraded to explained unless they recur)
  and an agenda for the weekend review. Decision D39. No code change.

### 2026-10-27 — Step 15, day 2 clean
- A second day on 1.0.1 (19) with no playback failure.
- New on the watch list: W7, an expired token gave a 403 on the restored
  queue's next song (not heard, recovery not exercised); W8, audio
  underruns with a full buffer; W9, a glitch heard that the log does not
  show; W10, one slow connection. W5 explained (the headset switches itself
  off 35 s after a pause); W6 now has a pattern.

### 2026-10-27 — README
- A public README: what the app is, why it replaced ReDrift, what it does,
  how it is built, and how it was made (the Unities). No setup and no
  screenshots yet; those stay with phase 2.

### 2026-10-26 — Step 15, day 1 clean
- A full day on 1.0.1 (19) with no playback failure in the log.
- Step 15 gains a watch list for log peculiarities that are not failures
  (W1–W6), and a rule for when they are reviewed: the week's end
  (2026-11-01), a proven bug, or a test needed on the phone.

### 2026-10-25 — Step 14 closed; step 15 (testing and fixes) opened
- 1.0 is on the phone as a signed release build. The week of daily use and
  ReDrift's icon move to step 15, which now ends phase 1. Decision D38.

## 1.0 — 2026-10-25

Phase 1's app: everything below, steps 00–14. 1.0 (18) is the first release
build on the phone; 1.0.1 (19) its first fixes.

### 2026-10-25 — Readable error names in the release log; faster first shuffle · 1.0.1 (19)
- R8 keeps exception class names, so the playback log's error lines read
  `HttpDataSourceException`, not `n41`.
- Shuffle starts from the album ids stored on the phone and refreshes them
  from the server behind it, instead of waiting for the whole list on the
  first shuffle after each app start. Decision D37.

### 2026-10-25 — Release build (step 14) · 1.0 (18)
- `versionName` 1.0. The R8-shrunk release build is 5.1 MB (debug: 75 MB);
  no keep rules were needed. It launches on the emulator.
- `docs/SETUP.md` §6: how to choose the release password, generate the key,
  and install the release build on the phone (once: uninstall the debug build).

### 2026-10-25 — Step 13 verified on the phone (1.16)
- Force-stop restore, restore with shuffle on, and Ampache play counts all
  checked on 1.16. Step 13 closed.

### 2026-10-25 — Queue persistence and scrobbling (step 13) · 1.16 (17)
- The queue, song and position are saved as you listen (every 10 s, and on
  every change) and come back paused when the app is opened again; shuffle
  carries on if it was on. Songs not in the cache are fetched; missing ones
  are skipped. Decision D36.
- `record_play` once per song start, so the server's play counts and recent
  plays follow what was heard; a resumed restored song is not counted twice.
- Tests: 13 JVM (135), 2 on the real player (31 instrumented).

### 2026-10-25 — Step 12 verified; log tweaks · 1.15 (16)
- Album shuffle field test passed on 1.14: albums changed on their own with the
  screen locked and the app swiped away, over 2 h in one service run, no
  album twice. Step 12 closed.
- Playback log: `shuffle:` lines name the album and say "1 song"; seeks within
  a song are logged; 1500 events kept instead of 300 (300 was about two hours).

### 2026-10-24 — Album shuffle (step 12) · 1.14 (15)
- `AlbumShuffle` in the service: a random album from the whole library;
  at the last-but-one song the next one (not in the last 50, not in the
  queue) is fetched and appended, so album boundaries are ordinary gapless
  transitions. History written when an album starts. Failed fetches retry
  after 30 s. Decision D35.
- Pool: every album, paged past 5000 and cached; offline, the cached ids.
- Commands `SHUFFLE_START(albumId?)`, `SHUFFLE_CONTINUE`, `SHUFFLE_STOP`,
  `NEXT_ALBUM`; state to the UI through session extras.
- Wired: Shuffle all (Albums), Shuffle (Album detail), the shuffle toggle and
  Next album (Now Playing). Playing anything from a list turns shuffle off.
- Tests: 9 against a fake queue and library (121 JVM); three album boundaries
  on the real player (29 instrumented).

### 2026-10-24 — Now Playing spacing and bigger controls · 1.13 (14)
- Step 11 verified on the phone on 1.12, airplane-mode previous included;
  Ampache sends no Content-Length on streams (every `stream` line said so).
  Step 11 closed.
- Now Playing: the art, the song's lines and the seek bar with controls are
  spread over the full height instead of stacked at the top; transport icons
  40 dp (in 56 dp targets), play/pause 64 dp.

### 2026-10-24 — Now Playing (step 11) and the media cache fix · 1.12 (13)
- **Fix: songs were mostly not being cached.** ExoPlayer marks song loads
  "don't cache if the length is unknown", and the OkHttp source knows a length
  only from `Content-Length`; streams without it were never saved, so offline
  "previous" failed (the step-05 bug). The resolver now clears the flag.
  Reproduced and verified in `OfflinePreviousTest` against a fake server.
- Now Playing: big art; artist, album · year and genre line as plain-looking
  links to their detail screens; seek bar; shuffle and Next album shown
  (step 12); queue bottom sheet with jump and remove; ⋮ menu with Copy
  diagnostics and Log out (confirmed). Decision D34.
- The `stream` log line also says the length the server sent, or "no length".
- MediaItems carry artist id and genres for the links.
- Tests: genre line, Navigator.leave (112 JVM); offline previous with and
  without a length, a direct cached read, MediaItems links (28 instrumented).

### 2026-10-24 — Search (step 10) · 1.11 (12)
- One box: albums (by title, by artist, from matching songs; de-duplicated,
  up to 50) as a grid, then the matching songs; "No results" only when both
  are empty. Three parallel requests; a failed one degrades its section.
- Album → Album detail; song → plays alone → Now Playing.
- Debounced (350 ms, from 2 characters); the query survives tab switches.
  Decision D33.
- The step-07 placeholder screen is gone; every tab is real now.
- Tests: album merging (3 JVM, 110 total), search and degradation against a
  fake server (2 instrumented, 23 total).
- Verified on the phone the same day; step 10 closed.

### 2026-10-24 — Playlists (step 09, light) and ReDrift's icon · 1.10 (11)
- Playlists list (cache-first, song counts) → Playlist detail: every song
  with artist and duration; Play; tap a song to play the playlist from it.
- Remove a song via its ⋮ menu: server first, then the cache with the
  version bump; the row dims meanwhile; a refusal shows the error and keeps
  the row. Not on smart playlists. Decision D32.
- The launcher icon is ReDrift's wave art (adaptive, sized for the circle).
- Tests: removal accepted / refused (21 instrumented; 107 JVM).
- Verified on the phone the same day, with a 2718-song smart playlist; step
  09 closed.

### 2026-10-24 — Docs: step 09 (Playlists) kept light
- Task 09 rewritten: list, full-list detail, play from any song, remove song;
  no collapsed "now playing / next up" view. Decision D31; SPEC scope updated.

### 2026-10-24 — Spinner while a song starts, stream timing, no Genre "Play all" · 1.9 (10)
- The mini player's and Now Playing's play/pause shows a spinner while a song
  is starting or the buffer refills; tapping it pauses (toggle by
  playWhenReady). Decision D30.
- Playback log: a `stream song-N: answered in … ms, first bytes at … ms
  (new/reused connection)` line per stream request (`StreamTiming`).
- Genre detail: "Play all" removed; `LibraryRepository.genreSongs` with it.
- Tests: `StreamTiming` (2 new, 107 JVM).
- Verified on the phone the same day: spinner placement good; starts 0.65–1.15 s.

### 2026-10-24 — Browse: Albums, Artists, Genres and their details (step 08) · 1.8 (9)
- Albums: a random page as a grid (art, name, artist · year), Refresh for
  another page; "Shuffle all" shown disabled until step 12.
- Album detail: art, name, artist (opens Artist detail), songs · year; Play;
  tap a track to play the album from it and open Now Playing.
- Artists and Genres: full cached lists → Artist detail (albums newest first)
  and Genre detail (Play all; albums by year, then name).
- A ViewModel per back-stack entry (`lifecycle-viewmodel-navigation3`) and a
  unique id per stack entry, so the same album can be on the stack twice.
  Decision D29.
- The step-07 "Play a random album" stop-gap is gone; Albums is the real grid.
- Swipe back fades like every other screen change instead of shrinking the
  screen.
- Verified on the phone the same day; step 08 closed.
- Tests: formatting, deep stacks, genre sort (105 JVM, 19 instrumented).

### 2026-10-24 — Step 07 verified on the phone (1.7)
- Tabs, back and predictive back, mini player, Now Playing and Copy
  diagnostics checked on the Pixel. Step 07 closed.

### 2026-10-24 — Navigation, bottom bar, mini player (step 07) · 1.7 (8)
- Five tabs (Albums, Artists, Genres, Playlists, Search) with a back stack
  per tab; back pops within a tab, then to Albums, then out; predictive back.
  Decision D28.
- Mini player above the bar on every tab (art, title, artist, play/pause);
  tap opens Now Playing, a full-screen route without the bars.
- `PlayerConnection` now exposes the current item, queue, index and position.
- Tab screens are placeholders. The dev screen is deleted: "Play a random
  album" is on Albums until step 08; Copy diagnostics and Log out are on
  Now Playing until step 11.
- Coil art keyed by album id from the MediaItem's extras.
- Tests: `Navigator` back rules (6 new, 100 JVM).

### 2026-10-24 — Cached lists follow the server on refetch (step 06)
- A removed playlist's cached songs are dropped with it; a playlist refresh
  skipped because of a removal fetches once more.
- Fix: a finished refresh could be reported with the list as it was before
  the refresh wrote; `Done` now comes with a fresh read.
- Tests: refetch against a fake server (artists, playlist songs, removal
  during a fetch), artist albums and playlist removal (18 instrumented).

### 2026-10-24 — Library data layer (step 06)
- Room `Db` with `albums`, `artists`, `genres`, `songs`, `playlists`,
  `playlist_songs`, `shuffle_history`, `queue_state`; schema exported to
  `app/schemas/`. Decision D27.
- `LibraryRepository`: cache-first `Flow<Listing<T>>` for artists, genres,
  playlists, an artist's albums, an album's songs, a playlist's songs;
  API-only random Albums page and Genre detail; remove song from playlist.
- `playlist_songs` version counter: a removal during a refresh survives it.
- `ShuffleHistory` (newest 50) and `QueueStateStore`, not yet wired in
  (steps 12, 13).
- `StoredLogin.albumCount` from the handshake, for the random page's offset.
- Coil's image loader on the shared OkHttp client; art requests keyed by
  album id, not by the token-bearing URL.
- Tests: refresh flow, offsets, converters, song round-trip, album count
  (JVM, 94 total); DAOs, version counter, 50-cap, queue state (13
  instrumented, run on the API 37 emulator). No version bump: nothing to
  install yet.

### 2026-10-23 — Offline-previous bug attached to step 11
- "Previous song offline did not play" and "one truncated diagnostics copy"
  moved from task 05's notes to step 11 as acceptance criteria.

### 2026-10-23 — Steps 04 and 05 verified on the phone (1.6)
- A full album played through a locked screen and in a pocket over Bluetooth;
  airplane mode, elevator and Wi-Fi handovers all resumed in place. The
  milestone after 04 holds: the rewrite's reason is proven.
- Steps 04 and 05 closed. Kept the 10:15 run's report as
  `docs/logs/2026-10-23-1015-run.txt`. Open notes in task 05: previous song
  offline did not play; one diagnostics copy came out truncated.

### 2026-10-22 — Docs: the phone is a Pixel 10
- `SETUP.md` and task 01 said Pixel 9; corrected. D26 records the correction
  to D6 (decision unchanged).

### 2026-10-22 — Dev screen: random album · 1.6 (7)
- The dev screen loads a random album and offers "Another album", so phone
  tests stream from the network instead of the media cache filled by earlier
  tests (the first album was cached by the 1.4 test).

### 2026-10-21 — Network recovery and playback log (step 05, in progress) · 1.5 (6)
- Step 05 started before step 04 closed, to explain 1.4's locked-screen
  hiccups (D24).
- Failing loads retry ~10 min with backoff instead of failing the song;
  after that `NetworkRecovery` resumes in place for ~30 min and immediately
  when the network returns. 401/403 from the stream renews the token. Never
  skips to the next song. Decision D25.
- `PlaybackLog`: 300 events, persisted, previous run kept; tokens scrubbed.
  `PlaybackEvents` logs state with position and buffer, focus/suppression,
  transitions, loads, audio underruns, errors.
- Dev screen: "Copy diagnostics" (device, version, player state, this run,
  previous run).
- `Session.renewToken()` for the stream's 401/403.
- Tests: ring buffer, rotation, scrubbing, report; retry schedules and
  classification; renewToken (19 new, 86 total).

### 2026-10-21 — Playback service (step 04, in progress) · 1.4 (5)
- `PlaybackService` (`MediaSessionService`, `foregroundServiceType=
  mediaPlayback`) owns one ExoPlayer: audio focus, pause on unplug,
  `WAKE_MODE_NETWORK`, 2–3 min buffers, `rd://song/<id>` → stream URL with the
  current token → 512 MB cache keyed by song → OkHttp.
- `MediaItems`: song metadata (title, artist, album, year, track, duration,
  512 px art) for the notification and lock screen.
- `PlayerConnection`: the UI's MediaController, connected while the app is visible.
- Notification permission asked once on first launch.
- TEMPORARY dev screen replaces the logged-in placeholder: the first album,
  Play album, Pause/Resume, Log out. Removed in step 07. Decision D23.
- Tests: `SongUriResolverTest` (5 new, 67 total).
- Phone (1.4): streaming, notification art, lock-screen controls, unplug,
  Bluetooth and swipe-from-Recents verified. Open: hiccups mid-song while
  locked; full album not yet played through.

### 2026-10-21 — Step 03 done: Ampache client
- `AmpacheClient` covers every action in `docs/AMPACHE.md`: albums, album,
  album_songs, artists, artist, artist_albums, artist_songs, genres, genre,
  genre_albums, genre_songs, playlists, playlist, playlist_songs,
  playlist_remove_song, song, record_play, advanced_search (album by
  title/artist, song by title). `fetchAllPages` pages 5000 at a time.
- DTOs in `ampache/model/` (Album, Song, Artist, Genre, Playlist, Ref) with
  lenient ids and counts; playlist ids are strings. Decision D22.
- `AmpacheUrls.stream` and `AmpacheUrls.art`, pinned to ReDrift's strings.
- The Json configuration moved from `AppGraph` to `AmpacheClient.json` so the
  tests parse with the same one.
- `app/src/test/fixtures/capture.sh` captures the real server's answers;
  18 fixtures captured and committed. They showed single objects at the top
  level, string ids, and a server reporting API 8.1.0 (`docs/AMPACHE.md`).
- Tests: 36 new (fixture parsing, client shapes, URLs, paging); 62 total, all
  passing. No UI changes; no version bump.

### 2026-10-19 — Log out keeps server and username · 1.3 (4)
- Log out now forgets only the password hash, token and expiry; the auth
  screen comes back with server URL and username filled in. Decision D21.
- Tests: 26 total (logout keeps the account; prefill after restart; empty on
  a fresh install).

### 2026-10-19 — Step 02 done; auth screen fixes · 1.2 (3)
- Verified on the phone against the real server (1.1): errors, login, restart
  offline, log out.
- URL and username fields: autocorrect and auto-capitalisation off (Gboard
  inserted a space after each "."); whitespace is also stripped from the URL.
- Errors read plainly ("Wrong username or password.", "Can't reach the
  server…", "…doesn't look like an Ampache server."); the technical detail
  stays in the exception message for logs.

### 2026-10-19 — Login and session (step 02, in progress) · 1.1 (2)
- Auth screen (server URL, username, password, Connect) with inline errors:
  unreachable, plain http blocked, non-JSON answer, wrong credentials.
- `AmpacheClient` handshake + ping; `Session` keeps the token, re-handshakes
  silently on expiry and retries once, pings on foreground when < 20 min
  remain (throttled to once a minute). Decision D20.
- `Settings` (DataStore) stores server, username, password hash, token, expiry.
- Logged-in placeholder screen with Log out, until navigation (task 07).
- Tests: hash vectors, URL building, expiry maths, re-auth-then-retry against
  MockWebServer (19 new, 24 total).

### 2026-10-19 — Step 01 done: toolchain green on the Mac
- First real build: Gradle sync, Assemble Project and `./gradlew test` pass;
  Run ▶ installs on the Pixel 9 and shows the "ResonanceDrift" placeholder.
- AGP 9.4.0 → 9.4.1 in `gradle/libs.versions.toml` (Studio's upgrade prompt
  during the first sync; the build above ran on 9.4.1).
- `docs/SETUP.md`: Build → *Assemble Project* (the old *Make Project*).

### 2026-10-19 — Windows PC demoted to optional backup
- Task 01 acceptance is Mac-only; the Windows check moved to its notes.
- `docs/SETUP.md`, `docs/SPEC.md` and task 14 say Windows is optional. Decision D19.

### 2026-10-19 — Build JDK pinned in the repo
- Added `gradle/gradle-daemon-jvm.properties` (Daemon JVM criteria, JDK 25),
  generated by Studio's *Gradle JVM criteria* setting.
- `docs/SETUP.md` step 3 rewritten: the old "Gradle JDK" setting does not exist
  in current Studio. Decision D18.

### 2026-10-17 — Documentation restructured under the Unities
- `CLAUDE.md` now holds only the working discipline and per-commit checklist.
- Spec moved to `docs/SPEC.md`; setup guide to `docs/SETUP.md`.
- Added `docs/DECISIONS.md` (D1–D17, from the October 12 design session),
  `docs/PLAN.md` with one task file per step in `docs/tasks/`,
  `docs/AMPACHE.md` (the server contract as ReDrift used it) and
  `docs/REDRIFT.md` (the predecessor: location, what carries over, what does not).
- This changelog.

### 2026-10-12 — Project skeleton
- Gradle project: AGP 9.4 (built-in Kotlin), Kotlin 2.4.10, Compose BOM
  2026.09.00, Media3 1.11.1, Room 2.8.5, Navigation 3 1.2.0; versions in
  `gradle/libs.versions.toml`; wrapper pinned to Gradle 9.6.0.
- Shared debug keystore committed; release signing optional via
  `keystore.properties`, falling back to the debug key.
- Manifest with the phase-1 permissions; vector adaptive launcher icon.
- `ResonanceDriftApp`, `AppGraph` (OkHttp + Json), placeholder `MainActivity`,
  light theme carrying ReDrift's colours.
- `ampache/AlbumNames` ("Artist - Album" prefix stripping) with unit tests —
  the first ported behaviour and the toolchain's smoke test.
- Not yet built on a machine with an Android SDK (see task 01).
