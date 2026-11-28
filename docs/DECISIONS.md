# Decisions

Dated, append-only. Each entry: what was decided, what was rejected, why. A
decision is reversed by a new entry that names the one it supersedes — never by
editing the old one. Read this before proposing an alternative that is already
listed as rejected.

Format: `D<n> · YYYY-MM-DD · title` → **Decision** / **Rejected** / **Why**.

---

## D1 · 2026-10-12 · Abandon the PWA; go native

**Decision.** ReDrift (the PWA) is retired as the direction. The music player
is rebuilt as a native Android app under the original name, ResonanceDrift.

**Rejected.** Another round of fixing the PWA's background-playback bug.

**Why.** ReDrift does 100% of what is wanted and works ~99% of the time. The
1% — freezes, the next track not starting, mid-track stops when the phone
locks, stutter without network — has one root cause: Android does not let a
browser page own audio playback. Every fix attempted (a 4-song blob preload
window, a preload gate, a stall watchdog, lifecycle hooks, synchronous
transitions) was negotiating with Chrome's tab lifecycle, and Android does not
negotiate. A `MediaSessionService` owning the player is the only layer where
the problem does not exist. No urgency: ReDrift keeps working meanwhile, and
once ResonanceDrift works it is a finished project needing almost no updates.

## D2 · 2026-10-12 · Kotlin + Media3, not React Native, Flutter or Capacitor

**Decision.** Kotlin, Jetpack Compose, Media3 (ExoPlayer + `MediaSessionService`).

**Rejected.**
- *React Native + react-native-track-player.* Known language; the recent RN
  work (Attic) went smoothly; portfolio value. But RNTP is a community wrapper
  over Media3 with a history of breaking on RN upgrades and a long tail of
  "playback stops on Android N" issues fixed a release late. When it fails you
  debug through two layers in a language you do not read — "flying blind"
  relocated, not removed.
- *Flutter + just_audio/audio_service.* Best cross-platform audio story, but a
  new language for an Android-only personal app.
- *Capacitor wrapping the PWA.* Same WebView, same throttling, same bug.

**Why.** Every option is ExoPlayer underneath; the only question is how many
layers sit between us and it when something goes wrong at 1%. Kotlin + Media3
is zero layers, the most documented and battle-tested Android media code there
is, and the stack trace is the real one. Erez: "I want the best answer" and is
willing to take the Kotlin plunge despite less fluency and more scaffolding
hassle than RN. Portfolio value is deferred to phase 2, not off.

## D3 · 2026-10-12 · Full native UI, no WebView hybrid

**Decision.** Compose for all UI from day one.

**Rejected.** A Kotlin shell (service + Media3) with ReDrift's existing
web-component UI in a WebView over a JS bridge — would have reused ~90% of
ReDrift and kept the Kotlin surface to a few hundred rote lines.

**Why.** Erez, from the Mandy experience: "it's going to be rewritten. There
will be bugs and those bugs will be caused by the shortcut we took, and before
phase 1 is done that 'ever want to' will become 'now'." Do it right once.

## D4 · 2026-10-12 · Phase-1 scope

**Decision.** ReDrift v5.13 feature parity **plus** ReDrift's TODO steps 1, 2
and 4 (year + tappable artist/album in Now Playing; genre line, Genre detail,
Genres tab; songs in search). Genres becomes a browse view like Artists and
Albums. Songs are reachable only through search; the standalone Songs view is
dropped (it was dead code in ReDrift).

**Rejected.** Pure parity (cheaper, but those screens are being rebuilt
anyway); lyrics (TODO step 3 — parked until the server is confirmed to return
non-empty `lyrics`); ratings/favourites; dark theme; tablet; Android Auto;
Play Store.

## D5 · 2026-10-12 · No offline / download-ahead; survive connection loss

**Decision.** No explicit download-ahead and no offline mode. ExoPlayer's
transparent cache (`CacheDataSource` over a bounded `SimpleCache`) is the only
caching. Playback must **not stop** on a temporary connection loss: generous
buffers plus `NetworkRecovery` (retry instead of fail; re-arm when the network
returns).

**Rejected.** Porting ReDrift's 4-songs-ahead download window.

**Why.** The window existed because a locked browser page cannot fetch; a
foreground service can. The real requirement is "driving on a data connection
stays smooth", which buffers and retry satisfy. Erez: anyone wanting offline
"has a stadium looking for a show, not a show looking for a stadium."

## D6 · 2026-10-12 · minSdk 34, phone only

**Decision.** `minSdk = 34`. Phone layouts only.

**Rejected.** Lower minSdk; tablet layouts; Android Auto (explicitly no longer
wanted or used since Sept 2026).

**Why.** The only target device is a Pixel 9; anything older would not run on
it anyway. Fewer API branches.

## D7 · 2026-10-12 · Light theme only, simple and clean

**Decision.** One light colour scheme carrying ReDrift's indigo (#6366F1) and
surfaces; dynamic colour off; the system dark-mode setting ignored.

**Rejected.** Dark theme; Material You dynamic colour.

## D8 · 2026-10-12 · Restore the queue paused; never auto-resume

**Decision.** On launch the persisted queue is restored, prepared at the saved
position, **paused**.

**Rejected.** ReDrift's auto-resume.

**Why.** Erez: it never worked after a session expiry forced a re-login, and
when it did work it was annoying — opening the app to browse started music.
Android also will not let a cold-started service begin audio on its own.

## D9 · 2026-10-12 · Icons from `material-icons-extended`

**Decision.** Depend on `androidx.compose.material:material-icons-extended`
(pinned separately; it left the Compose BOM).

**Why.** The previous Kotlin attempt kept hitting icons that "weren't in the
free version". They were in the core `Icons.Default` set, which is tiny; the
extended artifact has every Material icon and costs nothing.

## D10 · 2026-10-12 · No DI framework; manual wiring in `AppGraph`

**Decision.** One `AppGraph` class constructs every singleton by hand in
dependency order. ViewModels get dependencies through a tiny factory.

**Rejected.** Hilt, Dagger, Koin.

**Why.** Annotation-driven injection is exactly the kind of hidden control
flow that made the last Kotlin attempt feel like flying blind. A file you can
read top to bottom is the architecture.

## D11 · 2026-10-12 · Rote libraries only; no application framework

**Decision.** OkHttp, kotlinx.serialization, Room, DataStore, Coil, coroutines.
Each solves one solved problem and imposes no architecture.

**Rejected.** Retrofit, Ktor, Gson/Moshi, Realm/SQLDelight, RxJava/LiveData.

**Why.** Erez's standing position: a framework is "someone else's opinion",
fine for rote parts, harmful where it hides control flow.

## D12 · 2026-10-12 · Shared debug keystore committed to the repo

**Decision.** `keystore/debug.keystore` is committed; both machines' debug
builds sign with it. The release key stays outside the repo on both machines
(`keystore.properties`, gitignored) and release falls back to the debug key
when absent.

**Rejected.** Per-machine default debug keys.

**Why.** Android refuses to update an app signed with a different key. With
two development machines and one phone, per-machine keys would force an
uninstall (and lose the queue) on every switch. Private repo, personal app —
committing a debug key is harmless.

## D13 · 2026-10-12 · `WAKE_MODE_NETWORK`, unconditionally

**Decision.** ExoPlayer holds CPU + Wi-Fi wake locks while playing.

**Rejected.** `WAKE_MODE_LOCAL` (CPU only) or none.

**Why.** A streaming player with the screen off needs the radio awake; the
locks are held only while playing and released on pause, so the battery cost
is the cost of streaming. This is also precisely the mechanism a browser page
could never ask for.

## D14 · 2026-10-12 · Package name `net.erezschatz.resonancedrift`

**Decision.** Reverse of Erez's domain plus the app name. Fixed from the first
install; changing it later makes Android treat the app as a different one.

## D15 · 2026-10-12 · Navigation 3, not Navigation-Compose

**Decision.** `androidx.navigation3` (stable 1.2.0).

**Rejected.** `navigation-compose` (Navigation 2).

**Why.** Navigation 2 is in maintenance mode. Nav3's model — the back stack is
a plain list the app owns — also fits the no-hidden-control-flow stance.
Supersedes the spec's first draft, which named Navigation-Compose.

## D16 · 2026-10-12 · AGP 9 with built-in Kotlin

**Decision.** AGP 9.x compiles Kotlin itself; no `org.jetbrains.kotlin.android`
plugin. Compose compiler, serialization and KSP plugins remain separate.

**Why.** It is the current default and AGP 9 rejects the old plugin. Versions
are pinned only in `gradle/libs.versions.toml`.

## D17 · 2026-10-17 · Documentation lives in the repo, under the Unities

**Decision.** `CLAUDE.md` is only *how to work here*. The spec, this decision
log, the ordered plan with one file per task, the Ampache contract, the ReDrift
reference and the setup guide live in `docs/`. A changelog is kept at the
root. Every commit updates the relevant ones (see `CLAUDE.md`).

**Rejected.** Keeping spec and rules together in `CLAUDE.md`; keeping decision
history in chat.

**Why.** Erez's working discipline, "the Unities": unity of *place* (everything
about the project is in the repo), *time* (docs, tests, changelog written with
the code, not later — especially with an LLM, whatever is unwritten is lost),
*action* (one account of the work, no parallel narratives). A new session must
be able to pick up from the repo alone.

## D18 · 2026-10-19 · Build JDK pinned in the repo by Daemon JVM criteria

**Decision.** `gradle/gradle-daemon-jvm.properties` is committed and pins the
Gradle daemon to JDK 25 (with per-OS toolchain download links). This file, not
a Studio setting, decides which JDK runs the build.

**Rejected.** The old SETUP step: "set Studio's *Gradle JDK* to the embedded
JetBrains Runtime on each machine". Current Studio no longer has that
dropdown; it has *Gradle JVM criteria*, which writes this file.

**Why.** Unity of place: the build's JDK is a property of the project and
belongs in the repo, not in each machine's IDE settings, where the two
machines drift apart ("it builds for me"). Bytecode target stays Java 17
(`app/build.gradle.kts`); this only chooses the JDK that runs Gradle.

## D19 · 2026-10-19 · The Windows PC is an optional backup

**Decision.** The Mac is the only machine the plan depends on. The Windows PC
may be set up later as a backup; no task's acceptance requires it.

**Rejected.** Task 01 requiring a green build and install from Windows as
well as the Mac.

**Why.** Erez may do little or no work on Windows. Making it mandatory would
block step 01 on a machine that may never be used. The shared debug keystore
(committed) and the JVM criteria file (D18) keep it cheap to add later.

## D20 · 2026-10-19 · Session rules

**Decision.**
- *Logged in* means "credentials are stored", not "the token is valid". A
  restart goes straight past the auth screen, with or without network.
- A dead token (Session Expired envelope, HTTP 401/403, or a `ping` without
  `session_expire`) triggers one silent re-handshake with the stored password
  hash, then one retry of the failed call. Concurrent failures share one
  re-handshake.
- Only a *rejected* re-handshake (the password changed) returns to the auth
  screen, prefilled with server and username. A network failure during
  re-handshake is just an error; the user stays logged in.
- Log out clears local state only; no `goodbye` call.
- A server address typed without a scheme gets `https://`.

**Rejected.** ReDrift's `handleSessionExpired()`, which cleared credentials and
showed the login screen on any expiry (it stored only the token, so it had no
choice). Calling `goodbye` on log out (ReDrift did): it needs the network,
and an orphaned server session expires on its own.

**Why.** Task 02's promise: "I never see a login screen again unless I log out
or the password changes." Storing the password hash is what makes that
possible.

## D21 · 2026-10-19 · Log out keeps server and username

**Decision.** Log out forgets the password hash, token and expiry, and keeps
the server URL and username so the auth screen comes back prefilled. Supersedes
the "clears everything" wording of task 02 and the log-out line of D20.

**Rejected.** Clearing everything (as first built and verified in 1.1).

**Why.** Erez: one server, one user — retyping the address after a log out
is friction with no benefit. The password still has to be typed again.

## D22 · 2026-10-21 · Ampache client shape: stateless calls, lenient numbers, string playlist ids

**Decision.**
- `AmpacheClient` stays stateless: one method per action, each taking
  `server` and `token`. Callers go through `Session.call { server, token -> … }`,
  which owns re-authentication. Paging is a helper (`fetchAllPages`) that takes
  a per-page lambda, so each page re-authenticates on its own.
- Ids and counts are read by small lenient serializers (`model/Lenient.kt`):
  string or number; counts that are `""`/`null`/unreadable become 0; a
  non-numeric id is a shape error (`NotJson`), not a crash.
- Playlist ids are `String`, not `Long`.
- Single-object actions accept `{key: x}`, `{key: [x]}` and a bare top-level `x`.

**Rejected.** A stateful client holding the token (would duplicate
`Session`'s job and its re-auth rule); `Long` playlist ids as `AMPACHE.md`
first said; relying on `Json { isLenient }` alone for quoted numbers.

**Why.** Ampache lists smart playlists with ids like `smart_12`; a `Long` would
fail the whole `playlists` call the day one exists. Ids have been strings in
Ampache 6 and numbers before; one serializer reads both regardless of how the
JSON decoder is configured. The fixtures (task 03) will show which forms this
server actually uses.

## D23 · 2026-10-21 · Playback service wiring details (step 04)

**Decision.**
- `PlayerConnection` (the UI's `MediaController`) is a process singleton in
  `AppGraph`, connected only while the Activity is started (`onStart`/`onStop`).
- The media cache lives in `filesDir/media-cache`, bounded by the 512 MB LRU
  evictor.
- `onTaskRemoved` is not overridden: Media3's default keeps the service when
  swiped from Recents while playing and stops it when paused.
- The notification art URL (`get_art`, 512 px) is fixed when the MediaItem is
  built, token included; only the stream URL is resolved per request.
- `DefaultLoadControl` buffers 120–180 s with time prioritised over the byte cap.
- The notification permission is asked once ever (a flag in `Settings`).

**Rejected.** A controller kept bound for the whole process lifetime (keeps a
paused service alive in the background for no reason); `cacheDir` (Android
may delete files there behind `SimpleCache`'s index); a resolver for art too
(it would mean a custom Media3 `BitmapLoader` now, for a cost — a missing
notification picture after a token change — that task 13 removes by rebuilding
items on restore); asking for notifications on every launch.

**Why.** Smallest proof for step 04 that follows SPEC → Playback; each of these
is cheap to change if the phone says otherwise.

## D24 · 2026-10-21 · Start step 05 before step 04 is closed

**Decision.** Step 05 (network recovery and playback log) starts while step 04
is still `in progress`. Step 04 closes when a full album has played through
with the screen locked *and* `PlaybackLog` explains any hiccup heard.

**Rejected.** Finishing 04 first by ear alone — re-playing the album and
guessing at the cause of the hiccups.

**Why.** On 1.4 everything in 04 checked out on the phone except two audible
hiccups mid-song with the screen locked. With 2–3 minutes of buffer a short
network drop should be silent, so "it was the network" is a guess. Without a
log there is no way to tell a network stall from an audio underrun (CPU
starved while locked) or a focus/suppression event, and that log is step 05's
first deliverable. Exception to PLAN.md's "strictly in order".

## D25 · 2026-10-21 · Recovery numbers and the playback log's contents (step 05)

**Decision.**
- Two layers. The loader (`RetryingLoadErrorPolicy`) retries a failing load
  ~10 minutes (1, 2, 4, 8, 16, then 30 s; counter resets on progress) before
  the player reports an error; 4xx other than 408/429 are not retried there.
  Then `NetworkRecovery` retries `prepare()` for ~30 minutes (5, 10, 20, 40,
  then 60 s) and at once when the default network comes back.
- `prepare()` without `play()`: playWhenReady survives the error, so a pause
  during the outage is respected. (SPEC said "prepare() + play()".)
- 401/403 → one re-handshake (`Session.renewToken`) then retry; an HTML page or
  wrong content type → one re-handshake, then give up in place.
- Log lines carry position and buffered-ahead time; audio underruns and
  suppression are logged; tokens are scrubbed.

**Rejected.** Retrying forever (a dead server would cost battery and network
indefinitely); relying on `NetworkRecovery` alone (once the player is IDLE the
service leaves the foreground and Android may freeze or kill it, so its timers
cannot be trusted — a load retrying in BUFFERING keeps the service foreground);
`play()` on every recovery.

**Why.** The tunnel case is minutes, not hours; the first 10 minutes are the
robust layer. The log's job right now is to explain 1.4's hiccups (D24), which
needs buffering, underrun and focus events told apart.

## D26 · 2026-10-22 · The target phone is a Pixel 10 (correction to D6)

**Decision.** Where D6 and early docs say "Pixel 9", read Pixel 10 — adb
reports `model:Pixel_10`. D6's decision (`minSdk = 34`, phone only) stands
unchanged; only the device name was wrong. `SETUP.md` and task 01 were
corrected; older changelog entries are left as written.

## D27 · 2026-10-24 · Library data layer shape (step 06)

**Decision.**
- `playlist_songs` is one row per playlist: the ordered song ids (text,
  repeats allowed) and a `version`. Songs are rows in `songs`, shared with
  albums and genres.
- Repository lists are `Flow<Listing<T>>`: Room's Flow combined with the
  state of one background refresh, started when the screen collects.
- Artists, genres and playlists are cached as **full** lists (every page).
  ReDrift's Artists view showed a random page of 50; that is a browse
  question for step 08, and a full cached list serves either answer.
- The random Albums page takes its offset range from the handshake's
  `albums` count, stored in `StoredLogin.albumCount` and refreshed on every
  handshake.
- Cache-first detail for an artist's albums and an album's songs (both are
  indexed columns); Genre detail stays API-only.
- Art requests are keyed `album-art-<id>-<size>` in Coil's caches.
- No destructive migration fallback.
- Every refresh writes the server's whole answer for its list, so rows
  removed on the server leave the cache (a removed playlist takes its cached
  song order with it). A playlist refresh skipped by the version counter
  fetches once more. `Done` is reported only with a fresh read of the list
  after the write, never with Room's not-yet-updated rows.

**Rejected.**
- Upsert-only refreshes: rows deleted on the server would stay on screen
  forever.
- One `playlist_songs` row per (playlist, position): the version would need
  a home of its own, and every refresh of a 2000-song playlist rewrites 2000
  rows.
- ReDrift's album-count guess (start at 1000, grow when a full page comes
  back): on a library under 1000 albums it picks offsets past the end and
  shows an empty page.
- An `album_genres` join table so Genre detail could be cache-first: a
  ninth table for one screen ReDrift never cached.
- Coil's default URL cache key: the token in the URL changes with every
  re-handshake, so the cache would miss.
- `fallbackToDestructiveMigration`: it would silently drop the saved queue
  and the shuffle history.

**Why.** Each choice is the plainest one that keeps ReDrift's behaviour —
the version counter, random albums, cache-first lists — without a structure
that exists only for the database's sake.

## D28 · 2026-10-24 · Navigation shape and the dev screen's leftovers (step 07)

**Decision.**
- One back stack per tab in `Navigator` (a ViewModel, for rotation); the
  stack given to `NavDisplay` is Albums' stack plus the current tab's, so
  back and predictive back agree: pop within the tab, then to Albums, then out.
- Screen ViewModels are scoped to the Activity for now (one per screen type).
- The dev screen is deleted, but what it did for phone testing moves to the
  stand-ins: "Play a random album" on Albums (until step 08), Copy
  diagnostics and Log out on Now Playing (until step 11).
- The mini player and Now Playing key art by album id, carried in the
  `MediaItem`'s metadata extras.
- `PlayerConnection` reads the position twice a second while playing.

**Rejected.**
- A single flat back stack where a tab tap clears it: switching tabs would
  lose where you were in the other tab.
- `lifecycle-viewmodel-navigation3` for per-entry ViewModels: a new
  dependency before there are two entries of the same screen type (detail
  screens in step 08 may need it; decide there).
- Deleting the dev screen's functions with it: the phone could not start
  playback or copy diagnostics until steps 08 and 11.
- Art from the metadata's artwork URI: it carries the token of the moment it
  was built, so Coil's cache would miss after a re-handshake.

**Why.** Android's own bottom-navigation back rule, kept as plain lists; and
the phone must stay a working test rig between steps.

## D29 · 2026-10-24 · Browse screens (step 08)

**Decision.**
- A ViewModel per back-stack entry, from `lifecycle-viewmodel-navigation3`
  (decided here, as D28 left it). Every pushed entry gets a unique id, which
  NavDisplay uses as the entry's key.
- Tapping an album card opens Album detail (task 08); Play there starts the
  album.
- Artist detail lists albums newest first, then by name — the order the
  server sends — by sorting the cached rows. This replaces D27's "year, then
  name".
- Album detail's artist name opens Artist detail.
- The predictive-back swipe uses the same 700 ms fade as every other screen
  change, following the finger.

**Rejected.**
- Navigation 3's default swipe-back animation (shrinks the outgoing screen to
  70%): Erez found it jarring on the phone; the fade alone was fine.
- Activity-scoped ViewModels keyed by hand (`viewModel(key = "album-70")`):
  they would never be cleared, and the same key twice on the stack would
  share one.
- Keying entries by route: album → artist → the same album puts one route on
  the stack twice, which NavDisplay does not allow.
- ReDrift's play-on-tap for album cards: it leaves no way to see an album's
  tracks from the grid.
- A position column so Artist detail keeps the server's exact order: a schema
  change and migration for an order the sort already reproduces.

**Why.** Detail screens nest (album → artist → album), so each screen needs
its own state; and the task's promise is "tapping an album shows its tracks".

## D30 · 2026-10-24 · Start-of-song feedback, stream timing, no Genre "Play all"

**Decision.**
- While the player is asked to play but is buffering, the mini player's and
  Now Playing's play/pause shows a spinner; tapping it pauses. Play/pause
  toggles by `playWhenReady`, not `isPlaying`.
- `StreamTiming` logs one line per stream request: answered in, first bytes
  at, new or reused connection. Only the song id is logged.
- Genre detail has no "Play all".

**Rejected.**
- Lowering `bufferForPlaybackMs` below 2.5 s to start sooner: on the phone the
  audio arrived in one burst after a ~2 s wait (6.3 s buffered at READY), so
  the threshold is not what is slow. Revisit if `StreamTiming` says otherwise.
- Keeping "Play all": it carried over ReDrift's tap-a-genre-to-play from its
  TODO step 2b; with Genre detail's grid it is not wanted.

**Why.** A ~2 s start is mostly the server answering (step 08 phone test);
a spinner where the eye already is makes the wait legible, and the timing
line says which part to look at next.

## D31 · 2026-10-24 · Playlists step kept light

**Decision.** Step 09 is list → detail (full list) → play from any song, plus
remove song (server first, then the cache with the version bump). It is
verified with a ~2000-song smart playlist made for the test.

**Rejected.** ReDrift's full playlist screen: the collapsed "Now playing /
Next up" view with "Show full list", and optimistic removal with the row
restored on failure.

**Why.** Erez mostly listens through album shuffle now and has no large
playlist in use; build what is used, and grow it if the habit changes.
Narrows SPEC → Scope for playlists only.

## D32 · 2026-10-24 · Playlist removal control; ReDrift's app icon

**Decision.**
- Removing a song is a ⋮ menu on each playlist row with one item, "Remove
  from playlist". Smart playlists get no menu (the server computes them).
- The launcher icon is ReDrift's art (`icon-512.png`), as an adaptive icon:
  the opaque centre of the art scaled to 80 of the 108 dp layer, padded with
  its own navy, so the Pixel's circle shows nearly all of the wave. No
  monochrome layer.

**Rejected.**
- A delete icon on every row, or swipe-to-remove: one stray tap or swipe on a
  long list would delete from the server.
- The art filling the whole 108 dp layer: the launcher shows only the centre
  two thirds, which on this art is mostly navy.
- ReDrift's `icon-512.svg`: it is an "RD" placeholder, not the icon ReDrift
  shipped. The old waveform-bars icon: a placeholder of this repo's own.

**Why.** Removal writes to the server and cannot be undone from the app;
the icon is the one Erez already knows on his home screen.

## D33 · 2026-10-24 · Search (step 10)

**Decision.**
- Three parallel `advanced_search` requests: album/title, album/artist,
  song/title. The song answer is both the Songs section and the source of
  "albums containing a matching song".
- Search starts at 2 characters, 350 ms after typing stops; `collectLatest`
  cancels a search made stale by newer typing.
- The Search ViewModel is scoped to the Activity, so the query and results
  survive a trip to another tab.
- Albums made up from song results are shown but not written to the
  `albums` table (they lack counts); real album results and all songs are.
- A song from the results plays on its own (`setQueue([song])`, task 10).

**Rejected.**
- Sending the song/title query twice, as "four queries" reads literally.
- Searching from the first character: one letter matches most of the library.
- A per-entry Search ViewModel like the other screens: switching to another
  tab drops the Search entry from the back stack, and the query with it.

**Why.** Same results as ReDrift with one request fewer; and a search is the
one screen where coming back to an empty box loses real work.

## D34 · 2026-10-24 · Now Playing (step 11) and the media cache fix

**Decision.**
- `SongUriResolver` clears `DataSpec.FLAG_DONT_CACHE_IF_LENGTH_UNKNOWN` on
  every song request, so streams without `Content-Length` are cached too.
- Now Playing's ⋮ menu holds Copy diagnostics and Log out; log out asks
  first. Android's own clipboard confirmation stands in for a toast.
- The queue is a bottom sheet: jump and remove, no reordering.
- Links from Now Playing (artist, album, genre) close it and open the detail
  screen in its place (`Navigator.leave`), so back does not return to it.
- Tappable text is plain text with a pressed-state alpha, Album detail's
  artist included (it had used the link colour).

**Rejected.**
- Giving the DataSpec a length from the song's `size` field or a HEAD request:
  more moving parts for what the cache records anyway at the end of the file.
- A custom CacheDataSink that ignores the flag (the sink is where it is
  checked): a class of our own, where the resolver already shapes every
  DataSpec and one line there does it.
- Log out on a settings screen: there is no settings screen, and adding one for
  a button used once a year is the opposite of light.
- A toast of our own on copy: Android 13+ already shows one; two would stack.
- Drag-to-reorder in the queue: not cheap in Compose's LazyColumn without a
  library (task 11 said skip if not cheap).

**Why.** The cache bug was the step-05 open item: offline "previous" failed
because the previous song had never been saved. The rest follows task 11 and
keeps the screen the one place for player things.

## D35 · 2026-10-24 · Album shuffle shape (step 12)

**Decision.**
- `AlbumShuffle` is a `Player.Listener` in the service; it reaches the
  player only through `QueueController`, and its albums and history through
  `ShuffleLibrary` — both ours, both faked in `AlbumShuffleTest`.
- Four session commands: the three in task 12 plus `SHUFFLE_CONTINUE`, which
  turns shuffle on without replacing the queue (Now Playing's button).
- Next album replaces the queue; it does not trim the tail and seek.
- "From outside" means a controller's `setMediaItems`/`addMediaItems`, seen in
  the session's `onAddMediaItems`; that stops shuffle.
- State reaches the UI as session extras: OFF / STARTING / ON, plus the reason
  a start failed.
- Picks avoid the 50-album history and every album already in the queue;
  when nothing is left, history is ignored (but the queue still is not).

**Rejected.**
- Toggling shuffle on in Now Playing as `SHUFFLE_START(current album)`: it
  would restart the album from its first track.
- A "did we set this queue?" flag around our own calls: brittle against the
  order of player callbacks; the session boundary already separates the UI's
  queue changes from the service's.
- Removing an already-queued next album on stop: the album is fetched and
  buffered, and playing it out surprises less than a queue that shrinks.
- ReDrift's `queueend`-driven start: the append happens a song ahead, so the
  boundary is an ordinary transition; the end-of-queue case is only the
  fallback when a fetch failed.

**Why.** The promise is hours of albums with the phone locked and the app
closed; everything that decides lives where playback does, and the UI only
sends four commands and reads one extra.

## D36 · 2026-10-25 · Queue persistence and scrobbling (step 13)

**Decision.**
- `QueuePersistence` and `Scrobbler` are `Player.Listener`s in the service,
  beside `AlbumShuffle`. The saved row is the existing `queue_state` (ids,
  index, position, shuffle flag); no schema change.
- Saves on transition, queue change, seek, playback stopping, every 10 s
  while playing, and in `onDestroy`; written on the app scope behind a mutex.
- Restore: cached songs first, the `song` call for the rest, missing ones
  dropped (the next song that loaded takes the saved one's place, from its
  start). A queue a screen set during the restore wins.
- A song counts for `record_play` when it starts *playing*, not at its
  transition: a song only queued up paused (the restored one, or a list's
  Play landing while paused) is not a play until play follows.
- Not counted again: the restored song resumed the next day (it counted when
  it first started), and a new queue that starts on the song already playing.

**Rejected.**
- `record_play` on every `onMediaItemTransition`, as the task first said: it
  would count the restored song each launch and the doubled "new queue"
  transitions seen in the 1.14 field test.
- Restoring before the session is read: art URLs need the token, so the
  restore awaits `Session.awaitLogin()`.
- Saving on the service's scope: it is cancelled in `onDestroy`, so the last
  save would be lost.
- Media3's playback resumption (`onPlaybackResumption`, Bluetooth play with
  the app dead): not asked for; the restore covers the app's own launch.

**Why.** D8's promise is "open the app tomorrow, one tap resumes"; the
server's play counts are the other half, and both live where playback does.

## D37 · 2026-10-25 · Shuffle starts from the stored album pool (amends D35)

**Decision.** `AlbumShuffle` loads its pool once per service run as before,
but takes the album ids already in Room at once when there are at least as
many as the last handshake's album count, and refreshes them from the server
in the background (logged: `shuffle: album pool N albums (stored; refreshing)`,
then `… in X ms`). With fewer stored, it waits for the server, as in 1.0.

**Rejected.**
- Waiting for the full fetch every service run (D35 as built): on the 1.0
  field test the first shuffle took over a minute on a weak home network, and
  a service run ends every time the app is closed while paused.
- Using whatever ids are stored, however few: before the first full fetch
  Room holds only the albums browsed or searched, and shuffle would play from
  that corner of the library.
- A separate "pool fetched" flag or table: the handshake's album count already
  says how many to expect, with no schema change.

**Why.** Shuffle all should start in a second; a pool a day old picks just as
well, and the refresh catches albums added since.

## D38 · 2026-10-25 · 1.0 closes step 14; the week of use is step 15

**Decision.** Step 14 closes with the release build on the phone (1.0, then
1.0.1). Its two remaining criteria — a week of daily use without a failure
ReDrift would not have had, and removing ReDrift's icon — move unchanged to
a new step 15, "Testing and fixes", which is now the end of phase 1.

**Rejected.**
- Ticking them in step 14 unverified: PLAN.md's rule is that a step is done
  when every criterion is met on the phone.
- Keeping step 14 open for the week: the build work is finished, and the
  week produces fixes of its own (1.0.x) that deserve a step to be logged in.

**Why.** Erez: "We are done with 1.0, now it's testing and fixes."

## D39 · 2026-11-01 · Two bugs found in the week become steps 16 and 17

**Decision.** The doubled plays in Ampache's history (step 16) and the Now
Playing queue not opening at the current song (step 17) get steps of their
own. Step 15 keeps the week of use and the watch list.

**Rejected.**
- Logging them as watch-list items in 15: both are proven bugs with a
  known fix path, not peculiarities awaiting evidence.
- One "fixes" bucket in 15: it would close only when both are built and run
  on the phone, which delays the end of the week for reasons unrelated to it.

**Why.** Erez asked for the notes to become tasks; the project's rule is one
file per piece of work with its own acceptance criteria.

## D40 · 2026-11-07 · 1.0.2: the restore waits for a live token; connection resets are accepted; logs by callback

**Decision.**
- `PlaybackService.restoreQueue` awaits `Session.freshLogin()`, which
  re-handshakes when the stored `session_expire` has passed (or has a minute
  left), before the saved queue is set on the player. The stored expiry is a
  lower bound — streams extend the session server-side without the app
  knowing — so the cost is at most one handshake per launch after an idle
  hour, which the activity's ping would make anyway. Unreachable server: the
  stored login as it is (the cache may do; the 403 recovery stays the
  backstop). Rejected handshake: logged out, nothing restored.
- The stream connection the server drops during a pause of 8+ minutes
  (`Connection reset`, three times in the week) is accepted as is: the
  loader's retry reconnected in under a second with 95–136 s buffered, and
  nothing was heard. No keep-alive, no pause-time disconnect.
- `Session` and `LibraryRepository` take a `log: (String) -> Unit`, wired in
  `AppGraph` to `PlaybackLog`, and report handshakes (`session: handshake
  (why)`, `… failed`, `… rejected`) and failed fetches (`library: <what>
  failed (…)`). `PlaybackEvents` logs `load canceled`.
- `QueuePanel` scrolls to the current song in a `LaunchedEffect` keyed on the
  index and the queue size, once the list has a viewport, not through
  `initialFirstVisibleItemIndex`.

**Rejected.**
- Re-handshaking inside `SongUriResolver` when the token looks expired: it
  runs on ExoPlayer's loading thread, and a blocking network call there
  stalls every load behind it.
- Gating the restore on `MainActivity`'s ping: the service also starts
  without the activity (a Bluetooth play, the notification), and the race
  would only move.
- Checking the token with a `ping` before each restore: one more round trip
  on every launch, to learn what the stored expiry already says.
- Closing the stream connection on pause, or a keep-alive while paused, for
  the resets: machinery for an event the retry already handles unheard.
- `Session` and `LibraryRepository` depending on `PlaybackLog` directly:
  `ampache/` and `data/` would import `playback/`, the wrong direction.
- Keeping `initialFirstVisibleItemIndex` and hunting the first-measure
  reason on a device: the effect waits for a measured viewport, so it does
  the job whether or not the sheet is laid out before it is shown, and gives
  "follows while open" for free.

**Why.** The week's logs (`logs/2026-11-07-week-review.md`, F1–F3, F6): five
of 28 restores lost the race between the restore's first stream request and
the launch handshake, and the one that reached the player cost 1.3 s of
silence; the connection resets and the outage were absorbed by the layers
built in step 05; and three times the log could not say what had happened
because handshakes, canceled loads and library fetches were not in it.

## D41 · 2026-11-07 · The stream URL carries `cache=1`; `record_play` is the only play

**Decision.** `AmpacheUrls.stream` appends `&cache=1`. Ampache's `PlayAction`
then sets `record_stats = false` for the request: no "Registering stream",
no `set_played`, no `save_mediaplay`, and no `insert_now_playing` either.
Plays reach the server through `record_play` alone (D36). The cache key is
the song id, so songs cached under the old URL stay valid.

**Rejected.**
- Dropping `record_play` and letting the stream count: it registers at
  prefetch time (~3 min early), counts songs never reached, and misses songs
  replayed from the cache.
- Starting prefetches from byte 1 (the server skips stats when the Range does
  not start at 0): a hack on the data source for what a documented flag does.
- Keeping the "now playing" box: it would need `cache` off, which brings the
  double back. The box is not used; the history and the counts are.

**Why.** Task 16: every song appeared twice in the history and songs never
heard appeared once, because the server counted the prefetch stream. The
server tracks Ampache's develop branch (its AutoUpdate compares against
`commits/develop`), where `cache` is read in one place (read 2026-11-07).
The proof is the test in task 16, on the phone.

## D42 · 2026-11-07 · Step 18: lists highlight the playing song and centre it once

**Decision.** Album detail and playlist detail mark the row of the song the
player is on, with the queue panel's highlight, and scroll once on opening so
that row sits mid-screen. The highlight follows the player while the screen
is open; the scroll position does not. Matching is by song id, so the mark
appears wherever the song is listed, whatever queue it plays from. This is
step 18, after phase 1; D31 stands.

**Rejected.**
- ReDrift's collapsed "Now playing / Next up" playlist view (D31): Erez does
  not want it — "next up was never implemented, and if it was I never
  noticed it". The queue panel on Now Playing (step 17) is the queue view.
- Following the current song with the scroll while the screen is open, as
  the queue panel does: the panel is a short-lived sheet about the queue; a
  list screen is something the user scrolls, and a list that moves under
  the finger on every auto-advance is worse than a highlight that walks away.
- Scrolling the row to the top (the panel's two-rows-of-context rule): Erez
  asked for the song centred, which also shows what came before it.

**Why.** Erez's 2026-11-03 note and his 2026-11-07 answer to the week
review's question: a nice-to-have that makes the app feel like one piece.
No playback change; the player already publishes the current item.

## D43 · 2026-11-27 · The album pool replaces the stored albums; "Not Found" is not a network failure (amends D37, D35)

**Decision.**
- The album-pool refresh writes the server's whole album list over the
  stored one: albums missing from the answer are deleted, with their songs.
  D27's rule for lists ("every refresh writes the server's whole answer")
  now covers the pool, which had been upsert-only since step 12.
- D37 stands in what it decided (start from the stored ids, refresh behind
  them); its "the refresh catches albums added since" was half the job and
  is corrected here: the refresh also drops albums removed since.
- The server's 4704 for an album is an answer, not a failure: the album
  leaves the cache and is not played from it. Shuffle drops it from the pool
  and picks again at once, up to 5 empty picks. Every other failure keeps
  D35's offline behaviour (the cached songs).
- Step 20 is built ahead of step 19: a bug in a finished step, not a feature.

**Rejected.**
- Upsert-only, as built: an album deleted on the server stayed in the stored
  pool for good and was the first pick of a service run whenever the dice
  said so (Erez, 2026-11-27, two weeks after the deletion). Erez: "that
  decision was wrong".
- Dropping the stored pool and waiting for the server on every start (back
  to D35): D37's reason still holds, a first shuffle that takes over a
  minute on a weak network.
- Only skipping at pick time (the 4704 path) and leaving the stored rows:
  the dead album would cost a server round trip every time it was picked on
  a fresh run, and would stay in Room for nothing.
- `DELETE … WHERE id NOT IN (the kept ids)`: 2700 parameters, over SQLite's
  limit; the gone ids are computed in the transaction instead.
- Treating any failed `album` call as "gone": an airplane-mode blip would
  empty the cache. Only the server's own Not Found counts.
- Also treating HTTP 404 as Not Found (API8's form of it): a wrong path or a
  proxy answers 404 too, and deleting albums on that is the same mistake.
  Revisit when the app moves to API8.
- A separate "pool complete" flag so a shrunken pool still counts as whole
  before the next handshake: D37 already rejected the flag; the cost is one
  slow start after a deletion (task 20 → Known consequences).

**Why.** How the upsert-only pool came about is not recorded; D27 had
rejected exactly that for lists on the day step 12 was built, and the pool fetch
was not held to it. A stored pool that only grows is wrong the first time
anything is deleted, and deleting is what step 19's pruning signal is for.

## D44 · 2026-11-28 · compileSdk follows the minor SDK releases (37.2)

**Decision.**
- `compileSdk` is 37.2, written with AGP's block form
  (`compileSdk { version = release(37) { minorApiLevel = 2 } }`); the major
  and minor live in `libs.versions.toml` as `compileSdk` and `compileSdkMinor`.
- targetSdk stays 37. Minor releases add APIs; they do not change runtime
  behaviour, so there is nothing to opt into.
- SPEC's "compileSdk = current stable" now counts minor releases.

**Rejected.**
- Holding the Compose BOM at 2026.09 to stay on 37.0: Compose 1.13 and every
  later BOM require 37.1+, so this only defers the same change and freezes
  Compose meanwhile.

**Why.** The 2026-11-28 dependency bump failed `checkDebugAarMetadata`:
Compose foundation/ui/animation 1.13.0 require compiling against 37.1 or
later.
