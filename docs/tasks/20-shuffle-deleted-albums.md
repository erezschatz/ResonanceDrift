# 20 · Shuffle forgets albums deleted on the server

## Promise
An album I deleted from the library does not come up in shuffle. Not a week
later, not as the first pick of the day, not when the network is bad.

## Acceptance
- [ ] The album-pool refresh replaces the stored albums with the server's
      list: albums missing from the answer are deleted from `albums`, their
      songs from `songs`, in one transaction — built 2026-11-27
      (`LibraryDao.replaceAllAlbums`); not yet compiled or run
- [ ] An album the server answers "Not Found" (4704) for is not played from
      the cache: it leaves the cache, shuffle drops it from the pool and
      picks another at once, with no 30 s retry — built 2026-11-27
      (`LibraryRepository.albumSongsForPlayback`, `AlbumShuffle.pickPlayable`);
      not yet compiled or run
- [ ] An unreachable server still plays the cached album (D35's offline
      behaviour is unchanged) — `LibraryRepositoryTest`, not yet run
- [ ] JVM tests pass: three new cases in `AlbumShuffleTest` — Erez, `./gradlew test`
- [ ] Device tests pass: two new cases in `LibraryDaoTest`, four in
      `LibraryRepositoryTest` — Erez, emulator
- [ ] What the real server answers to `album` and `album_songs` for a deleted
      id is captured as a fixture (`app/src/test/fixtures/capture.sh`) and
      matches the 4704 the code expects; `AMPACHE.md` updated if it does not
- [ ] On the phone: after the first shuffle start on 1.0.4 the log shows
      `library: N stored albums are gone from the server; removed` (N ≥ 1,
      the album from the report among them), and the next service run's
      `shuffle: album pool N albums (stored; refreshing)` shows the smaller N

## Observed (2026-11-27, Erez)
Shuffle picked an album deleted from the server about two weeks earlier.

## Cause
Two gaps, one behind the other.

1. `LibraryRepository.albumPool()` fetched every album and called
   `upsertAlbums`: rows were added and updated, never removed. D27 already
   rejected upsert-only refreshes for lists ("rows deleted on the server
   would stay on screen forever"); the pool fetch, written for step 12, did
   not follow it. D37 then made the stored ids the pool shuffle *starts*
   from, so every service run's first pick (and every pick while the
   3–12 s refresh was in flight, or after it failed) could be a deleted
   album. The in-memory pool after a successful refresh was always right,
   which is why this stayed rare.
2. `albumSongsForPlayback` fell back to the cached songs on any
   `AmpacheException`, "no such album" included. A deleted album that had
   once been opened was queued from the cache.

The field logs do not contradict this but do not show it either: stored and
refreshed counts are equal in every run logged up to 11-07 (2758/2758,
2765/2765), i.e. nothing had been deleted yet.

## Fix (built 2026-11-27, 1.0.4 (22), D43)
- `LibraryDao.replaceAllAlbums(albums)`: one transaction — the stored ids not
  in the answer are deleted with their songs (chunked, SQLite's parameter
  limit), then the answer is upserted. Returns how many went; the repository
  logs it. `albumPool()` calls it in place of `upsertAlbums`.
- `AmpacheException.ServerError.isNotFound` (code 4704).
  `albumSongsForPlayback` on Not Found removes the album from the cache and
  returns no songs; every other failure keeps the cache fallback.
- `AlbumShuffle.pickPlayable`: an album that comes back empty leaves the
  in-memory pool and another is picked at once, at most `MAX_EMPTY_PICKS`
  (5) times; after that the existing 30 s retry (or a failed start). "Shuffle
  from this album" on a deleted album fails with "The album has no songs."
- No schema change, no new dependency, nothing in the UI.

## Not verified (no Android SDK in the cloud workspace)
- Nothing here was compiled. The tests were written, not run.
- That this server answers 4704 for a deleted album. The code follows
  Ampache's documented error codes; if the server sends something else
  (an empty `album` list, or an HTTP 404 on API8 — see `AMPACHE.md`), gap 2
  stays open while gap 1 is still closed.
- Whether the album from the report was gone from Ampache's database or only
  from disk. Ampache keeps a deleted file's rows until a catalog clean; if
  the album is still in the web UI, the server still lists it and this fix
  correctly changes nothing.

## Known consequences
- Between a refresh that removed albums and the next handshake, the stored
  count is below the handshake's (older, larger) album count, so
  `cachedAlbumPool()` is empty and a shuffle start waits for the server, as
  before D37. It lasts until the next handshake.
- Album detail opened for a deleted album still shows its cached rows with a
  failed refresh; only the playback path and the pool were changed.

## Log
- 2026-11-27: opened from Erez's report; cause read from the code, fix and
  tests written the same day as 1.0.4 (22). Awaiting the build, the test
  runs and the phone.
