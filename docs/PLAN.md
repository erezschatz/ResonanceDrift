# Plan

Phase 1, in order. One file per step in `tasks/`; each states the promise from
the user's point of view and the acceptance criteria that make it done. Steps
are done strictly in order unless a decision in `DECISIONS.md` says otherwise.

Status is kept **here only**: `todo` · `in progress` · `blocked (why)` · `done (date)`.
A step is `done` when every acceptance criterion in its file is ticked and the
result has been run on the phone (not just compiled).

| # | Step | Status |
|---|------|--------|
| 00 | [Skeleton and documentation](tasks/00-skeleton.md) | done 2026-10-17 (skeleton pushed 2026-10-12; docs restructured 2026-10-17) |
| 01 | [Toolchain green](tasks/01-toolchain-green.md) | done 2026-10-19 (Mac; Windows optional per D19) |
| 02 | [Login and session](tasks/02-login-and-session.md) | done 2026-10-19 |
| 03 | [Ampache client](tasks/03-ampache-client.md) | done 2026-10-21 (no UI; verified by fixtures from the real server) |
| 04 | [Playback service — one album through a locked screen](tasks/04-playback-service.md) | done 2026-10-23 (1.6 on phone: album through a locked screen, Bluetooth) |
| 05 | [Network recovery and playback log](tasks/05-network-recovery-and-log.md) | done 2026-10-23 (1.6 on phone: airplane mode, handovers; two open notes in the task) |
| 06 | [Library data layer](tasks/06-library-data.md) | done 2026-10-24 (no UI; JVM tests + Room tests on the emulator) |
| 07 | [Navigation, bottom bar, mini player](tasks/07-navigation-and-chrome.md) | done 2026-10-24 (1.7 on phone) |
| 08 | [Browse: Albums, Artists, Genres and their detail screens](tasks/08-browse.md) | done 2026-10-24 (1.8 on phone) |
| 09 | [Playlists (light)](tasks/09-playlists.md) | done 2026-10-24 (1.10 on phone) |
| 10 | [Search](tasks/10-search.md) | done 2026-10-24 (1.11 on phone) |
| 11 | [Now Playing](tasks/11-now-playing.md) | done 2026-10-24 (1.12 on phone; 1.13 spacing) |
| 12 | [Album shuffle](tasks/12-album-shuffle.md) | done 2026-10-25 (1.14 field test on phone; 1.15 log tweaks) |
| 13 | [Queue persistence and scrobbling](tasks/13-queue-persistence.md) | done 2026-10-25 (1.16 on phone) |
| 14 | [Release build and phase-1 sign-off](tasks/14-release.md) | done 2026-10-25 (1.0 release on phone; the week moved to 15, D38) |
| 15 | [Testing and fixes](tasks/15-testing-and-fixes.md) | done 2026-11-07 (the week on 1.0.1, 2026-10-26 to 11-06, no playback failure; 1.0.2 (20) with the week's fixes on the phone, the W7 test passed the same day — `logs/2026-11-07-week-review.md`) |
| 16 | [Scrobbling: one play per song](tasks/16-scrobble-doubles.md) | done 2026-11-07 (1.0.2 on phone: one album, each song once, the unreached song absent; D41) |
| 17 | [Now Playing: queue opens at the current song](tasks/17-now-playing-current-song.md) | done 2026-11-07 (1.0.2 on phone: opens at the current song and follows; D40) |
| 18 | [Lists mark the song that is playing](tasks/18-lists-mark-playing-song.md) | done 2026-11-07 (1.0.3 (21) on the phone: album and playlist highlight and centre the playing song, the list stays put after; D42) |
| 19 | [Skips: counted by outcome, not by button](tasks/19-skips-by-outcome.md) | todo (2026-11-09, out of the history reset; starts with reading the server's skip rule) |
| 20 | [Shuffle forgets albums deleted on the server](tasks/20-shuffle-deleted-albums.md) | in progress (2026-11-27: built as 1.0.4 (22), ahead of 19 as a bug fix, D43; not compiled or run — awaiting Erez's build, tests and the phone) |

## Milestones

- **After 04:** the reason for the rewrite is proven or disproven — an album
  plays through a locked screen, track to track, with no UI beyond a play
  button. Nothing after 04 is worth building if 04 fails.
- **After 11:** daily use is possible (browse, play, Now Playing). ReDrift can
  be left behind at this point if shuffle is not missed.
- **After 14:** 1.0 — the release build is the one on the phone.
- **After 15, 16 and 17:** phase 1 complete; the project goes quiet. 16 and
  17 come out of 15's week (D39) and may be built while it runs. **Reached
  2026-11-07.**
- **After 18:** the one nice-to-have Erez asked for during the week; phase 1
  stays complete without it. **Reached 2026-11-07.**
- **After 20:** a bug fix, not a feature: an album deleted on the server
  stops coming up in shuffle. Phase 1 stays complete.
- **After 19:** skips in Ampache mean "left before the end", so play and
  skip counts per track are a usable pruning signal. Post-phase-1 like 18;
  phase 1 stays complete without it.

## Not in phase 1

Lyrics, ratings, dark theme, tablet, Auto, Play Store, offline. See
`DECISIONS.md` D4–D7. Phase 2 (portfolio polish) is not planned here.
