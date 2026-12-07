# Round 3: the trained world in newsroom, and FRED as its first live input

Draft for review (7 December 2026). It builds on docs/LIBRARY.md (Round 2: `bnm.world`, the per-kind world store and the final gate). This is the one plan for both repos: what bnm provides and what newsroom, the host, does.

## Licensing (7 December 2026): what holds whatever the user decides

The licence audit (docs/INPUT-LICENCES.md) changed this plan:
- **There is no public 69-input bundle.** It isn't replaced by having each install download restricted sources itself, which would solve availability but not the permission to use them.
- **There is no FRED archive, and no FRED feed.** FRED's terms forbid storing or archiving its content, so the first live test uses the same releases taken directly from their publishers: BLS, BEA, the Fed Board, Census and EIA.
- **t192-rerank's state and forecasts stay unpublished.** A publishable baseline has to be *trained* on inputs cleared for the intended use, not relabelled.
- An input counts as **open** only when its redistribution *and* the intended use (commercial use included) are verified, its attribution and share-alike terms are handled, and its editions can be reproduced. "Unclear" is not open.
- Host engineering (build, store, sidecars, recovery) goes on, against synthetic or verified-open fixtures.
- **The user's route, confirmed 7 December 2026: an open vertical slice.** Publisher-direct and verified-open inputs only; no permissions are sought.
  - The kinds that depend on anything else are held until their inputs are replaced and the kinds refitted.
  - A publishable baseline is trained from the cleared inputs, under a registered study.
  - Sections 1 and 7 below are superseded where they assume a bundle or FRED, and will be rewritten from the dependency closure and the agency replacement map.

## The user's directions

- The world model must work from its trained base, a century of data, without waiting for any new feed.
- It reacts to the data newsroom pulls in: the news, and daily market numbers (Round 4).
- FRED releases are the first real-world test of the base. When they land, we measure how far the model drifted from the actual numbers, and use that to guide tuning.
- There is a base model, changed rarely and deliberately, and a live model that evolves with the data. Daily doesn't mean rebuilding daily.

## What Round 3 delivers

1. **A baseline bundle.** The trained 2025 world, plus everything needed to step it, published as checksummed release assets.
2. **newsroom running the world.** It loads the bundle, advances it to the latest closed month, steps it monthly, and shows the usable kinds in briefings and on `/world`. It records every forecast it shows and scores them as outcomes resolve.
3. **Staleness rules.** Two separate kinds of staleness:
   - the model's own: it missed its monthly step;
   - a source's: judged per source by its own cadence and by whether the kind needs it.

   Both are always shown.
4. **Basic monitoring.** Input freshness, failed steps, disk use, and fallback to the last good world.
5. **The FRED feed, in Jolt.** Vintaged and append-only, with a named input-transition operation and three drift measures.

Out of scope: news and daily market inputs to the kind models (Round 4), other release feeds (Round 5), and refitting anything.

## Decision for the user: where the world runs

newsroom is a self-hosted binary that people run on their own machines. Running the world model there costs:
- a one-time download of about 1.6 GB (the 918 MB world plus 711 MB of inputs), before compression;
- each month, a step of about 54 minutes, 13 processes run one at a time, with peaks up to 4.4 GB.

**Spec caching can't remove that monthly hour.** A kind's spec is closures built from its inputs, so it can't be saved between processes, and per-kind processes are what keep memory at 4.4 GB. The hour is spec building; stepping a month takes seconds. Holding all 13 specs in one long-lived process would cost about 26 GB.

Options:
1. **Every install runs it (recommended).** It's opt-in (`:world-model true`), with a check for memory and disk at startup. This matches "evolves live with data": in Round 4 each install's own news feeds its world. Machines that can't run it show nothing from the world model, and say why.
2. **bnm publishes monthly world forecasts as signed release assets; newsroom only displays them.** This is cheap on every machine, but the world can't react to an install's own news, so Round 4 would have to work centrally.
3. **Both.** Installs that can, run it; others show the published forecasts, labelled as such.

Option 1 fits the direction given. Option 3 can be added later without redesign, because a published forecast is just a sidecar with a manifest.

## 1. The baseline bundle

- **Contents.** The world store's committed 2025 generation (13 kind files and their manifest), the 69 inputs (the known run among them), and a bundle manifest. The bundle manifest gives each asset's SHA-256 and size, the world's fingerprint, the bnm version, and `bnm.base/command`.
- **Assets.** Published as separate release assets on bnm, each checksummed, like the event seed. The kind files compress well (EDN), so each is gzipped *for transport only*: the store holds the uncompressed file, whose hash is the one the manifest names.
- **Licences, before anything is published.** Each of the 69 inputs gets a recorded source and licence. An input that can't be redistributed isn't bundled. Instead, the host fetches it from its source and checks it against the pinned hash; if the source has changed, that input is stale, and the forecasts that depend on it are labelled. If a core input can't be redistributed *or* fetched reproducibly, that blocks Option 1 for the kinds that read it, and goes back to the user.
- **Gate.** In a clean directory, download, verify, load, `forecast` every kind; byte-identical to t192-rerank's latest rows.

## 2. The host, newsroom

- **Build.** newsroom's release build writes bnm's `bnm/build-info.edn` as `bnm.build-binary` does: a small function in bnm that newsroom's build task calls, embedded through newsroom's `:jolt/build`. Without it newsroom's binary refuses to step a world (Round 2's rule). Gate: the release binary, run bare, reports bnm's identity with `:source :build`.
- **Processes.** newsroom runs each kind's step as a subprocess of its own binary (`newsroom world step ROOT T KIND`), one at a time, then `commit`. The server never holds a spec. Each subprocess gets an explicit `JOLT_MAX_HEAP`.
- **Store.**
  - The world store lives under `$NEWSROOM_HOME/world/` and is authoritative.
  - The DB mirrors only committed manifests and forecasts. It never makes an uncommitted world visible.
  - At startup newsroom reconciles: it reads `CURRENT`, adds what the DB lacks, removes staging left by a dead step, and keeps the last good world.
  - Backup: the store directory plus the DB. A restore is valid when every manifest still checks.
- **Schedule.** A month is stepped once it has closed, after the release calendar's lag for the inputs that month needs, or on demand. A failed step leaves the last world current and is retried at the next tick, with a backoff.
- **Retention.** Keep the current generation and the one before (about 1.8 GB). `clean!` runs after each commit.

## 3. Advancing to the latest closed month, and staleness

- The bundle's world is at 2026-01 (24312). Before anything is shown, newsroom steps it to the latest closed month on the bundled inputs.
- **Untested: stepping past the inputs' last month.** Spec end-independence was shown inside the data, 24287 against 24311. Gate: step all 13 kinds from 24312 to 24323 on unchanged inputs, then check that:
  1. nothing throws;
  2. every row through 24311 is unchanged;
  3. the forecasts' carried-forward inputs are the last observed values, as the availability dating says.
- **Two kinds of staleness, kept apart.**
  1. **The model's origin.** The world should be at the latest closed month. A missed monthly step, past its retry window, is a hard state: the forecasts are labelled stale, and after a second missed month, historical. They're kept out of briefings' headline risks, though still listed on `/world` with their origin.
  2. **Each source's freshness.** It's judged by the source's own expected cadence and edition rules: monthly FRED series, annual WDI editions, catalogue releases. It's never a fixed allowance. Irregular or discontinued sources carry their own rule ("discontinued <year>; carried by design"), and aren't counted stale.
- **Core and optional inputs per kind.** Each kind lists the inputs that gate it (core) and the ones it only uses (optional), in a table in bnm, reviewed with the licence audit.
  - A stale optional input gives a warning and shows reduced coverage on `/world`, and the forecasts stay current.
  - Only a stale core input marks that kind's forecasts as limited, and the page says which input and since when.
- **Shown.** The model origin; per kind, "data through <month>" for its core inputs; and per input on `/world`, its last observation, its expected next one, and its state.
- **Usable kinds.** Briefings show the 7 kinds the ledger rates usable. The other 6 appear only on `/world`, labelled as research.

## 4. Forecast sidecars (Kimi, 04:52)

- At `step-kind!`, the kind's latest post-step rows go into a content-addressed file next to its state, named in the same note. `commit!` puts both in the **same manifest**, so they become visible together at the barrier. Nothing is written after `CURRENT` is replaced.
- `forecast` reads the sidecar: milliseconds, not 35 s.
- Tests:
  - the sidecar's bytes equal the rows derived from the state;
  - a missing or corrupt sidecar is refused, never quietly recomputed;
  - migration writes sidecars;
  - a failure before commit leaves the previous forecasts visible.
- The permanent forecast history lives in newsroom's DB. The sidecar is only a cache of the committed latest view.

## 5. Forecast history and scoring (newsroom)

- **Issue-time information only.** `world_forecasts(manifest, kind, scale, place, origin, target window, horizon, p, issued_at)` is append-only, written in the transaction that mirrors a commit. A forecast is never updated or deleted. It never stores an outcome: the state's `:y`, filled in for past rows, is dropped from the history and from the sidecar's history use. The benchmarks a forecast is scored against (climatology, history) are named by its manifest.
- **Outcomes are separate records,** `world_outcomes(kind, scale, place, target window, y, known_at, source edition)`, written only when an outcome catalogue edition says so, as of its publication.
- Until Round 5 refreshes the catalogues, most outcomes can't resolve, and newsroom says "awaiting outcome data" rather than scoring.
- **Scores** are Brier and log score against climatology and history, on publication-correct labels, using the ledger's scoring as a library. A comparison with the frozen ledger track is made only on rows identical in kind, scale, place and origin. New live origins have no ledger counterpart, and are compared only with the benchmarks.

## 6. Monitoring (Round 3 minimum)

- Per input: last observation, last successful fetch, last failure.
- Per step: start, end, peak RSS, exit status; and a failed step with its error.
- Disk used by the world store, and a warning before a step when free space is below two generations.
- `/world` shows the current world, its origin, its fingerprint, the last failure if any, and whether the forecasts are current, stale or historical.

## 7. FRED, the first live input

- **Fetch and normalize in Jolt.** FRED supplies 51 of the 193 variables in `series.tsv`, today through `scripts/fetch-slow.sh` and `scripts/slow-normalize.py` (`fred()`, including the ALFRED-dated lags and `FRED_QUARTERLY`). These move to Jolt, in a `bnm.feeds.fred` namespace. Gate: from the same raw files, the Jolt normalizer writes the FRED rows of `series.tsv` byte-identically to the Python one; then the Python path is retired for FRED.
- **Credentials.** The current path, `fredgraph.csv`, needs no key, and the monthly fetch stays keyless where it can. Only the ALFRED vintage API needs a key. If we use it, the key is the user's own, kept in newsroom's config like other secrets, and never logged or put in a URL that gets logged. Without a key, vintages are recorded as retrieval-dated snapshots of the keyless CSV, which is weaker point-in-time evidence and is labelled as such.
- **Vintaged and append-only.** Every raw response is kept with its retrieval time and ALFRED vintage dates, and never overwritten. A new `series.tsv` edition is built from them, and its hash becomes a new input hash.
- **The monthly update contract.**
  - FRED is fetched and vintaged as soon as it's released. That only **stages** a new input edition: it records the edition and its hash, and the committed world and its forecasts stay as they are.
  - Kind probabilities change only at the **next monthly origin**. The world at T is stepped to T+1 on the editions staged by then, through `transition!`. That's never a zero-step update; if no month has closed, nothing but the staging changes.
  - A monthly step reads what's available at its origin, as the availability dating already does. It doesn't wait for every slow source's publication lag.
- **The input transition, a new named operation: `transition!`.** A step from T to T+1 whose fingerprint differs from the current world's only in its input hashes (code, toolchain and command unchanged). `step-kind!` still refuses it, and replay `migrate` is the wrong tool for live updates.
  - It builds each kind's spec on the new editions and continues stepping the live state from T, behind the barrier.
  - The manifest records `:transitioned-from` and the input changes: path, old and new hash, which series changed, and whether each change *adds* observations or *revises* old ones.
- **Gate 1, byte-identical (pass/fail).** For an edition that only adds newly available observations and revises nothing: a world transitioned at T and stepped to T+1 must equal, byte for byte, an uninterrupted run on the new edition to T+1. That's the same premise as spec end-independence, now across editions.
- **Gate 2, a diagnostic, not a threshold.** For an edition that revises history: a full replay on the revised history is meant to follow a different path from the live transition. We measure the difference and record the largest divergence per kind, place and origin, using point-in-time vintages from the archive. It becomes pass/fail only with a tolerance registered and justified before the run. No numeric threshold is chosen after seeing the results.
- **The three measures, named as agreed:**
  1. **Input surprise / data error.** For each released series and month, the value the model ran on (carried, imputed or an older vintage) against the release. It measures freshness and preprocessing, not forecast skill.
  2. **Forecast sensitivity.** From the same base T, both are stepped to T+1: a shadow fork on the old edition and the live world on the new. Only the live world is committed; the shadow is thrown away. It runs asynchronously, because it doubles the step's cost. It measures how much the release moved each kind's probabilities, not whether the model improved.
  3. **Outcome skill.** Section 5; the only measure of forecast quality.
- **Tuning stays governed.** Input surprise leads first to work on lags, coverage, carry-forward and imputation. Recalibration needs resolved outcomes and a rule written beforehand. Online Bayesian learning continues as it does now; structure and hyperparameters never change automatically.

## Order of work and estimates

| # | Work | Gate | Estimate |
|---|---|---|---|
| 1 | Licence audit of the 69 inputs | each input: source, licence, redistributable or fetchable | 1 day |
| 2 | Forecast sidecars in `bnm.world` | the section 4 tests; the final gate's 13 kinds equal again | 1 day |
| 3 | Stepping past the inputs' last month | section 3 checks, all 13 kinds | half a day plus a ~1 h run |
| 4 | Bundle and its release | clean-directory download, verify, forecast = t192-rerank | 1 day |
| 5 | newsroom host: build-info, subprocess steps, store, reconciliation, schedule | bare release binary; kill a step at each phase and recover; a month stepped end to end | 3 days |
| 6 | newsroom UI, forecast history, staleness, monitoring | briefings and `/world` show the 7 kinds with origin and freshness; history append-only | 2 days |
| 7 | FRED in Jolt, byte parity with the Python rows | 51 variables' rows identical | 2 days |
| 8 | FRED vintaged store, staging, `transition!`, the three measures | gate 1 byte-identical; gate 2 recorded; measures on one past release | 3 days |

That's about 2.5 weeks of work, plus runs. Items 1, 2 and 7 don't depend on each other and can go in parallel.

## Open questions

1. Where the world runs (above): the user decides.
2. The core and optional inputs of each kind: decided with the licence audit, then reviewed.
3. Any input that's neither redistributable nor fetchable: decided per input once the audit is done.
