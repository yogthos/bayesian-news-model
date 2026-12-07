# Round 3: the trained world in newsroom, and FRED as its first live input

Draft for review (7 December 2026). It builds on docs/LIBRARY.md (Round 2: `bnm.world`, the per-kind world store and the final gate). This is the one plan for both repos: what bnm provides and what newsroom, the host, does.

## The user's directions

- The world model must work from its trained base, a century of data, without waiting for any new feed.
- It reacts to the data newsroom pulls in: the news, and daily market numbers (Round 4).
- FRED releases are the first real-world test of the base. When they land, we measure how far the model drifted from the actual numbers, and use that to guide tuning.
- There is a base model, changed rarely and deliberately, and a live model that evolves with the data. Daily doesn't mean rebuilding daily.

## What Round 3 delivers

1. **A baseline bundle.** The trained 2025 world, plus everything needed to step it, published as checksummed release assets.
2. **newsroom running the world.** It loads the bundle, advances it to the latest closed month, steps it monthly, and shows the usable kinds in briefings and on `/world`. It records every forecast it shows and scores them as outcomes resolve.
3. **Staleness rules.** Model origin and per-input freshness are always shown. Past a declared limit, forecasts are labelled historical.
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
- **Freshness.** For each kind, the date of the last observation of each input it reads, from the catalogues and series with their publication lags. newsroom shows the model origin and, per kind, "data through <month>".
- **Staleness limit (proposed).** A kind's forecasts count as current while each of its inputs is within its usual publication lag plus 12 months. Beyond that they're labelled "historical: based on data through <month>" and kept out of briefings' headline risks, though still listed on `/world`. The 12 months is a proposal, for review.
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

- `world_forecasts(manifest, kind, scale, place, origin, p, issued_at)` is append-only, written in the transaction that mirrors a commit. A forecast is never updated or deleted.
- Outcomes resolve as the outcome catalogues are refreshed. Until Round 5 refreshes them, most can't resolve, and newsroom says "awaiting outcome data" rather than scoring.
- Scores are Brier and log score, against climatology and the frozen ledger track, on identical rows with publication-correct labels: the ledger's scoring, called as a library.

## 6. Monitoring (Round 3 minimum)

- Per input: last observation, last successful fetch, last failure.
- Per step: start, end, peak RSS, exit status; and a failed step with its error.
- Disk used by the world store, and a warning before a step when free space is below two generations.
- `/world` shows the current world, its origin, its fingerprint, the last failure if any, and whether the forecasts are current, stale or historical.

## 7. FRED, the first live input

- **Fetch and normalize in Jolt.** FRED supplies 51 of the 193 variables in `series.tsv`, today through `scripts/fetch-slow.sh` and `scripts/slow-normalize.py` (`fred()`, including the ALFRED-dated lags and `FRED_QUARTERLY`). These move to Jolt, in a `bnm.feeds.fred` namespace. Gate: from the same raw files, the Jolt normalizer writes the FRED rows of `series.tsv` byte-identically to the Python one; then the Python path is retired for FRED.
- **API key.** FRED needs an API key, the user's own, kept in newsroom's config like other secrets and never logged.
- **Vintaged and append-only.** Every raw response is kept with its retrieval time and ALFRED vintage dates, and never overwritten. A new `series.tsv` edition is built from them, and its hash becomes a new input hash.
- **The input transition, a new named operation: `transition!`.** A new edition changes the fingerprint, so `step-kind!` refuses, and replay `migrate` is the wrong tool for live updates. `transition!` keeps the live state:
  - it rebuilds each kind's spec on the new inputs and continues stepping from the current origin;
  - every kind goes behind the barrier;
  - the manifest records `:transitioned-from`, the input changes (path, old and new hash, which series changed and from which month) and the reason.
  - **Gate:** on a past release replayed from the vintage archive, compare transition against full replay on the same final inputs, per kind and place. The divergence is recorded; a threshold is set *before* the run, and if it's exceeded we have a problem to study, not a number to tune.
- **The three measures, named as agreed:**
  1. **Input surprise / data error.** For each released series and month, the value the model ran on (carried, imputed or an older vintage) against the release. It measures freshness and preprocessing, not forecast skill.
  2. **Forecast sensitivity.** From the same base, a shadow fork stepped on the old edition against the live world stepped on the new. Only the live world is committed; the shadow is thrown away. It runs asynchronously, because it doubles the step's cost. It measures how much the release moved each kind's probabilities, not whether the model improved.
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
| 8 | FRED vintaged store, `transition!`, the three measures | transition against replay, with the threshold set first; measures on one past release | 3 days |

That's about 2.5 weeks of work, plus runs. Items 1, 2 and 7 don't depend on each other and can go in parallel.

## Open questions

1. Where the world runs (above): the user decides.
2. The staleness limit (12 months past usual lag): Kimi and the user.
3. Any input that's neither redistributable nor fetchable: decided per input once the audit is done.
