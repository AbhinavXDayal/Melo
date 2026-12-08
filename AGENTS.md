# Working in this repository

- Work on the current branch. Do not create branches or worktrees unless asked.
- Melo carries no Spotify native runtime and runs on every Android ABI. Spotify is the metadata source (catalogue, library, playlists); every Spotify track plays through its YouTube Music match. Do not reintroduce the Orbit engine, the Spotify HLS path or Widevine.
- The client uses the native Android protocols. Do not substitute Spotify for Developers OAuth, the Web API, App Remote, a playback WebView or a dependency on the installed Spotify app.
- The Android client constants in network messages are those of the analysed package. They are not a developer app registration.
- A moving position, the PLAYING state or a full buffer does not prove there is sound. New tests must check the decoded signal after seeks and across track transitions.
- Keep three things apart: contracts checked statically, tests with doubles, and successes against the real services. Playlist writes use Playlist4 over HTTP (`playlist/v2/.../changes`); call them working only after a run against a real account (`SpotifyPlaylistWriteTest`).
- Shuffle reorders the queue inside `SpotifyPlayer`. Media3's own shuffle mode stays off.
- YouTube Music tracks use `ytm://track/` addresses and Spotify tracks use `ytm://match/` addresses (resolved by `TrackMatcher`), both read by `YouTubeDataSource` (progressive, byte ranges). `MeloMediaSourceFactory` knows only this path, local files and, as the one addition, add-on streams (`addon://` rows, and YouTube-queued tracks when Direct Source Stream is on; plain files, DASH or HLS, read through `AddonMediaSource`). Add-on streams never get a DRM session: encrypted answers are refused, and a failing add-on stream falls back to the YouTube path at the same position.
- Everything in the repository is written in English. The app ships English (default) and French strings.

<!-- graft:start -->
## Graft — repo context graph

This repo is indexed in `graft/`: small linked markdown nodes that explain each
system and carry exact file:line spans, kept in sync with the code through git.

For ANY task here — understanding how something works, finding where code lives,
or scoping a change — get context from the graph before grepping or opening
source files. Re-ask freely (it's cheap) and reuse literal identifiers you
already have (symbol, error string, file name) as the query. New to this repo?
Run `graft map` first — a token-budgeted orientation (dir clusters, hubs,
hotspots), no LLM, no key.

- Run `graft ask "<your question>" --source` → ranked nodes with the relevant
  code spans inlined (each hit's ≤8-line crux by default; `--full` for whole
  definitions when the crux isn't enough). Match the tool to the task shape:
  for understanding or editing, the top node IS the answer — cite its
  `covers:` file:line spans and edit straight from `--source`. For
  exhaustive tasks ("every occurrence / every caller of this pattern"), ranked
  results are top-N, not complete — run `graft grep "<literal>"` instead
  (exhaustive over indexed files, grouped by enclosing symbol), falling back
  to raw `grep -rn` only for unindexed files.
- `graft skeleton <file>` → every definition's signature + span, ~10× cheaper
  than reading the file; use it to skim an API surface.
- `graft callers <symbol>` gives precomputed, exact edges — who calls this.
  Add `--direction out` for what it calls, or `--depth N` to walk
  transitively for the full blast radius. For structural questions, skip
  ranking and use this directly.
- Or browse: `graft/INDEX.md` lists every node; follow the links.
- Monorepos and folders of multiple repos rank fairly across sub-projects —
  hits carry `[scope/]` labels naming which one they're from. Narrow with
  `graft ask "<task>" --in <scope>/` once you know where you're working.

If a returned span is truncated ("+N more lines"), open the file at that exact
range before finalizing. Only open source files when a node genuinely lacks a
needed detail, and then at the exact file:line the node points to — never
re-read whole files.

After big code changes, refresh the graph with `graft build` (deterministic,
no API key, $0).
<!-- graft:end -->
