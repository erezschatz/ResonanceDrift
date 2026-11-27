# Ampache API — as ResonanceDrift uses it

The server is Ampache 6 (API version string `6.0.0`), JSON flavour. This file
records **exactly** what ReDrift did against the real server, because that is
known to work. Where the official docs and this file differ, this file wins
until a fixture from the real server proves otherwise. Official reference:
https://ampache.org/api/api-json-methods/ (Ampache 6).

## Base URLs

| What | URL |
|---|---|
| API | `<server>/server/json.server.php?action=<action>&auth=<token>&<params>` |
| Stream | `<server>/play/index.php?ssid=<token>&type=song&oid=<songId>&format=raw&cache=1` — `cache=1` stops the server counting the request as a play (it also keeps it out of its "now playing" box); plays come from `record_play` only (D41) |
| Art | API action `get_art` with `id=<albumId>&type=album&size=<px>` (so it carries `auth` like any other call) |

`<server>` is the user-entered URL with any trailing `/` removed. Everything is
GET. `<token>` is the session token from the handshake.

## Authentication

### Handshake (no timestamp variant)
```
action=handshake
auth=sha256( username + sha256(password) )      -- lowercase hex, no salt, no timestamp
version=6.0.0
```
No `user` and no `timestamp` parameter — ReDrift used the username-in-hash
form and it works on this server. Response (fields we read):
```json
{ "auth": "<token>", "session_expire": "2026-10-12T15:04:05+00:00", "api": "6.x.x",
  "songs": 1234, "albums": 234, "artists": 56, "playlists": 7, ... }
```
`auth` and `session_expire` are required; the counts are useful (library size
for the album pool) but optional.

### Keep-alive
```
action=ping&auth=<token>
```
Returns a fresh `session_expire`. Every API call and every stream request also
extends the session server-side, so active playback keeps itself alive. Policy
(from ReDrift): ping when the app returns to the foreground with < 20 minutes
left, throttled to once per minute. Timers are not needed natively but the
foreground-ping policy is cheap and stays.

### Expiry
A call with a dead token returns the error envelope with
`errorMessage` containing `Session Expired`. A stream URL with a dead token
returns a non-2xx (treat 401/403, or an HTML body, as expiry). Either →
re-handshake with stored credentials → retry the call once.

### Error envelope
Any action may return, with HTTP 200:
```json
{ "error": { "errorCode": 4701, "errorMessage": "Session Expired", "errorAction": "albums", "errorType": "account" } }
```
ReDrift also rejected any response whose `Content-Type` is not
`application/json` (misconfigured proxies return HTML login pages).

`errorCode` **4704** is "Not Found": the server answered and has no object
with that id (ampache.org → API → Errors, read 2026-11-27). The app treats it
as news about the library, not about the connection: an album answered with
4704 leaves the cache and is not played from it (D43). Not yet seen from the
real server — no fixture; task 20 asks for one. The same page says API8
answers errors with real HTTP statuses (404 here) where API 3–6 always send
200; the client turns any non-2xx into `HttpStatus` before reading the
envelope, so on API8 a missing album would look like a broken server and fall
back to the cache again.

## Actions

Common params: `filter` (an id), `offset`, `limit` (server max **5000**; a
larger value is silently capped, so page until a short page comes back).

| Action | Params | Response key | Notes |
|---|---|---|---|
| `albums` | `offset`, `limit` | `album[]` | Albums screen uses a random `offset` for variety, up to the handshake's `albums` count |
| `album` | `filter=id` | `album` or `album[]` | Server sometimes wraps a single object in an array — unwrap both. The client also accepts the object at the top level (Ampache 6's documented form) |
| `album_songs` | `filter=albumId` | `song[]` | Track order as given |
| `artists` | `offset`, `limit` | `artist[]` | |
| `artist` | `filter=id` | `artist` / `artist[]` | |
| `artist_albums` | `filter=artistId` | `album[]` | Keep server order |
| `artist_songs` | `filter=artistId` | `song[]` | Unused in phase 1 UI; kept in the client |
| `genres` | `offset`, `limit` | `genre[]` | |
| `genre` | `filter=id` | `genre` / `genre[]` | |
| `genre_songs` | `filter=genreId` | `song[]` | Unused since D30 removed Genre detail's "Play all"; kept in the client |
| `genre_albums` | `filter=genreId` | `album[]` | **New in ResonanceDrift** (ReDrift TODO step 2b); sort by year asc, then name |
| `playlists` | `offset`, `limit` | `playlist[]` | |
| `playlist` | `filter=id` | `playlist` / `playlist[]` | |
| `playlist_songs` | `filter=playlistId` | `song[]` | 2000+ rows is normal |
| `playlist_remove_song` | `filter=playlistId`, `song=songId` | success envelope | Only write call in the app |
| `song` | `filter=id` | `song` / `song[]` | Also where `lyrics` would be (phase 2 check) |
| `record_play` | `id=songId`, `client=ResonanceDrift` | success envelope | Fire and forget, once per song start. The **only** source of plays: the stream URL carries `cache=1` so `PlayAction` records nothing (D41) |
| `advanced_search` | see below | `album[]` or `song[]` | |

### advanced_search
Four purposes, three requests in parallel (the two song rows are one request,
read twice) for one search string `q`:

| Purpose | Params |
|---|---|
| Albums by title | `type=album&operator=and&rule_1=title&rule_1_operator=0&rule_1_input=q&offset=0&limit=50` |
| Albums by artist | `type=album&operator=and&rule_1=artist&rule_1_operator=0&rule_1_input=q&offset=0&limit=50` |
| Albums containing a matching song | `type=song&operator=and&rule_1=title&rule_1_operator=0&rule_1_input=q&offset=0&limit=50` → take each song's `album` |
| Songs by title (new) | same as above, but the songs themselves are the result |

`rule_1_operator=0` means *contains*. Albums are merged by id (title results
first, then artist, then from songs), capped at 50. An album synthesised from a
song result has only `{ id, name, artist, year }` — enough for a card.

## Object shapes (fields we read)

Only fields ReDrift actually read plus the ones phase 1 adds. Everything else
is ignored (`ignoreUnknownKeys`). Ids and counts arrive as strings or numbers
depending on server version — parse leniently and store ids as `Long`; a count
that is `""`, `null` or unreadable becomes 0 (`model/Lenient.kt`). **Exception:
playlist ids are strings**, because smart playlists are listed as `smart_<n>`
and that string is what `filter` takes back (D22).

```jsonc
// album
{ "id": 123, "name": "Blue", "artist": { "id": 45, "name": "Joni Mitchell" },
  "year": 1971, "songcount": 10, "time": 2156, "art": "https://…/get_art…",
  "genre": [ { "id": 7, "name": "Folk" } ] }
// NOTE: "name" may arrive as "Artist - Album" when the server disambiguates
//       duplicate titles → AlbumNames.display() strips it.

// song
{ "id": 9876, "title": "River", "track": 9, "time": 240, "year": 1971,
  "artist": { "id": 45, "name": "Joni Mitchell" },
  "albumartist": { "id": 45, "name": "Joni Mitchell" },
  "album": { "id": 123, "name": "Blue" },
  "genre": [ { "id": 7, "name": "Folk" } ],
  "url": "https://…/play/index.php?ssid=…", "art": "https://…" }
// We never use "url" — it carries the token. Stream URLs are built by us.

// artist
{ "id": 45, "name": "Joni Mitchell", "albumcount": 19, "songcount": 210 }

// genre
{ "id": 7, "name": "Folk", "albums": 31, "artists": 12, "songs": 410 }

// playlist
{ "id": "3", "name": "Driving", "items": 2148, "owner": "erez", "type": "private" }
// or "id": "smart_12" for a smart playlist
```

## What the fixtures showed (2026-10-21)

Captured from the real server; these override anything above that disagrees.

- The handshake reports `"api": "8.1.0"` — the server runs a newer Ampache than
  6 — while we still ask for `version=6.0.0`. All responses parse as 6-style.
- **Single-object actions** (`album`, `artist`, `genre`, `playlist`, `song`)
  answer with the object **at the top level**, not under a key or in an array.
  The client still accepts the two forms ReDrift saw.
- **Ids are strings** everywhere, nested refs included (`"id": "9129"`);
  counts, years, track numbers and durations are numbers. Playlist ids are
  plain numeric strings here (no smart playlists listed).
- List actions add `total_count` (the full count, ignoring `limit`) and `md5`.
- `limit` is honoured on `genre_songs` and `playlist_songs`.
- A bad token gives `errorCode "4701"`, `errorType "account"`,
  `errorMessage "Session Expired"`.
- The server's own song `url` carries extra params (`uid`, `player`, `name`);
  we still build ReDrift's shorter stream URL ourselves, plus `cache=1`.
- `PlayAction` registers a play on any stream request whose Range starts at
  byte 0 unless `cache=1` is set (develop branch, read 2026-11-07). The app
  prefetches the next song ~3 min before it is heard, so without the flag
  every song was counted twice and never-reached songs once (task 16).
- The server tracks Ampache's develop branch (its AutoUpdate compares
  against `commits/develop`); the API still answers as `6.x`.

## Fixtures

`app/src/test/fixtures/` holds verbatim responses from the **real** server (task
03), written by `app/src/test/fixtures/capture.sh`. Every DTO has a test that parses its fixture. When the server is upgraded
and something breaks, the first move is to re-capture the fixture and diff it.
