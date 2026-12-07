# The world model as a library (Round 2 design)

The aim is for a host such as newsroom to keep the 13 kind models running month by month. Today every run replays history from 1870 (`tools/bnm/world_run.clj`, about 65-75 minutes for t192-rerank).

The host should be able to:
- load the latest saved state;
- step it through the months that have closed;
- read the forecasts;
- save again;

and get, on the same inputs, exactly what an uninterrupted run would give.

Out of scope for Round 2:
- new data feeds (Round 3, FRED first);
- the live forecast record (Round 4);
- Python normalization;
- the market layer.

The ledger is untouched. Issues are made from a worktree at `base-code` (`a1bfd89`), and `bnm.ledger/issue!` refuses any `src/` that differs from it.

## What has to persist, and what is rebuilt

A running kind is two things.

**The lattice state** (`bnm.lattice/start`, `src/bnm/lattice.clj:1646`, advanced by `step`) is plain data:

| key | what | shape |
|---|---|---|
| `:t` | the next month to step | long |
| `:st :book` | every forecast issued, per [scale place] | sorted-map origin→entry, grows |
| `:st :errors` | forecast errors, per [scale place] | sorted-map known-at→err |
| `:st :tension`, `:st :resets` | tension state, model resets | maps |
| `:st :models` | the learned models (augur `averaged`) | maps of vectors |
| `:st :pending` | rows issued, awaiting their outcome: x, o, p, y, known-at, the models at issue (`:ist`) | vectors |
| `:st :clim` | onsets and count per node | [onsets n] |
| `:st :flow-std` | running standardizers (Welford) | maps |
| `:st :frailty` | candidates, and the filtered history | maps, sorted-map |
| `:forecasts`, `:weights` | the run's output so far | vectors, grow |

The one value that isn't data is `:st :resolutions`, a memoized function over the spec. It isn't saved: on load it is rebuilt from the spec, exactly as `start` builds it. `:st :evidence` exists only under `:trace` and isn't saved.

`finish` (`lattice.clj:1660`) can't be resumed from: it drops `:pending`, `:errors`, `:tension`, `:clim` and the frailty candidates. A snapshot is therefore the state `step` returns, not what `finish` returns.

**The spec** is the set of functions `step` calls: `:target :gauges :offset :offset-add :exposure :prior :state`. It's built by `lb/build` (`src/bnm/lattice_banking.clj`) and `lp/build` (`tools/bnm/lattice_political.clj:479`), then layered by kind theory, sets, frailty gauges, aftermath gauges and direction gauges (`world_run.clj:765-793`).

The spec closes over the tables read from the 69 inputs, through memoized closures and gauge tables built eagerly over start..end. It isn't serialized. It's rebuilt on load from the inputs, which are named by hash (see below). A snapshot records the hashes it was built on, and a load against different inputs is refused unless the host says it is moving to new inputs (see revisions).

**The post-steps** run once, after the loop, on each kind's finished `:forecasts` (`world_run.clj:823-828`):
- `bnm.market-rerank/rerank` on market_crash: per December origin from 2003, it refits on every earlier December year-country row from 1980, using the p before reranking.
- `bnm.recalibrate-intercept/recalibrate` on inflation_crisis: per December origin, it reads that kind's December rows for origins in [o−156, o−48].

Neither writes back into the lattice. The book, the models and the raw `:forecasts` are never post-transformed, and nothing later in a run learns from a reranked or recalibrated p. That has to stay true.
- The snapshot keeps the raw `:forecasts`.
- The post-step output is derived from them, per origin, and kept only as a cache under `:post`, so a December's result needn't be refitted when it's read again.
- The cache never feeds `step`, and can be thrown away and rebuilt from the raw forecasts at any time.
- Computing a December's post-steps as it closes, rather than over the whole run at the end, is allowed only once the full-split test (below) proves the result identical to the end-of-run transform.

## Snapshot

One snapshot per step, holding all 13 kinds, so they can't drift apart:

```
{:format 1
 :code "<git sha of bnm>"  :toolchain "<bnm.ledger/toolchain-key>"
 :command [...]             ; world_run's options, as the ledger's `command`
 :inputs {"data/slow/series.tsv" "<sha256>" ...}   ; all 69, the known run among them
 :t 24312                   ; every kind's next month
 :kinds {"market_crash" {:st {...} :forecasts [...] :weights {...}} ...}
 :post {:market_crash {origin rows} :inflation_crisis {origin rows}}}   ; cache only: derived from :forecasts
```

- **Encoding.** EDN through a small reader and writer in `bnm.snapshot`.
  - Sorted maps and sets are written with tags, `#bnm/sorted-map` and `#bnm/sorted-set`, because plain EDN reads them back as hash maps, and `subseq` and `sheaf/latest-before` rely on order.
  - Doubles are written shortest round-trip. `##NaN`, `##Inf` and `-0.0` have to survive, and a test checks every double in a real state.
  - Hash-map iteration order after a read can differ from the original's, which would reorder float sums. The split-run test below is what catches that. Any sum over a map that it exposes is changed to a sorted reduction, under the arithmetic-order rule.
- **Refusal.** A load refuses, by default, a snapshot whose `:format`, `:code`, `:toolchain` or `:inputs` differ from the running build's. Moving across any of them is an explicit migration (`world/migrate`), which records what changed and from which month. It never happens silently on load.
- **Storage.**
  - Write to `snap-<t>.edn.tmp`, fsync, rename to `snap-<t>.edn`, then write `snap-<t>.sha256`. A load checks the checksum.
  - Keep the last N snapshots; the host chooses N, default 3. Recovering from a bad step means loading the one before.
  - Hosts implement a small `bnm.world/SnapshotStore` protocol. It isn't the event model's node-oriented `bnm.store/ModelStore`: a world snapshot is one value per step, not a set of nodes.
    ```clojure
    (defprotocol SnapshotStore
      (put! [store t bytes sha256])   ; atomic: the snapshot is whole and checked, or absent
      (latest [store])                ; [t bytes sha256] of the newest, or nil
      (at [store t])                  ; the snapshot of step t, or nil
      (prune! [store keep]))          ; keep the newest `keep`
    ```
    `bnm.world/file-store` (tmp, fsync, rename, checksum) is the reference implementation. newsroom's is a table, written in one transaction.
- **Size.** `:book`, frailty `:filtered`, `:pending :ist` and `:forecasts` grow without bound. Round 2 measures them on t192-rerank's final state first. Only what `step`, `sh/reader`, `:downscale` and the post-steps read may be pruned, and pruning comes after parity holds, never in the same change.

## Inputs

- `bnm.world/inputs` names the 69 inputs with their roles. It reuses the ledger's list (`tools/bnm/ledger.clj:70-120`), so there is one list, not two.
- Every input is read once, when the spec is built. Behaviour that depends on the month comes from availability dating and vintages inside the closures, not from re-reading files.
- **The known run.** `data/runs/r10-avail-clip/preds.tsv` (330 MB) is a versioned runtime artifact, named by hash like any input.
  - It covers six kinds and stops at quarter 8111. After that the quarter offset falls back to climatology.
  - That is a real change of behaviour on the live track. Round 2 records it but doesn't fix it: refitting the known run (bnm.onsets, 988 lines in `tools/`) is a separate item, with its own decision rule.
- **Revisions.** Today series.tsv and the catalogues are overwritten when they change; only `data/raw/vintages/` keeps editions.
  - A state built on old files and stepped on new ones isn't equal to a replay on the new files, so parity is defined only on identical inputs.
  - Moving to new inputs is an explicit host action. It records the new hashes and the month from which they apply. Round 3 gives each feed its own vintages, so that the move can be replayed.

## The library API (`bnm.world`, in `src/`)

```clojure
(world/build inputs-root opts)      ; specs for the 13 kinds and their post-steps
(world/start specs)                 ; a fresh state at 1870
(world/advance-to specs state t)    ; step every kind through month t-1, apply post-steps per December
(world/forecast state)              ; the latest forecast per kind, scale and place, as rows
(world/save! store state) (world/load store specs)
```

`advance-to` steps the kinds in parallel, as `world_run` does; kinds never read each other's state. `world_run -main` becomes `build`, `start`, `advance-to end`, then writing the outputs. That is what makes "the same code path" true rather than asserted.

## Moving code

About 5,400 lines in `tools/` are on the model path:
- lattice_banking (1258), lattice_political (534), kind_theory (613), named (1056, to be split into IO and gauges), macrohistory (679), economic_events (263), political_gauges (204), market_rerank (107), recalibrate_intercept (65), aftermath (60), year_gauges (62), kinds (83);
- also known (257), the readers in onsets, releases (66), paths, impute and slow_train's `read-variables`.

They move to `src/bnm/world/...` **verbatim**: same forms, same order. Each old `tools/` namespace stays as a thin alias, so `world_run`, the ledger and the studies don't change. Each move is its own commit and must keep t192-rerank byte-identical (see below) before the next move starts. No refactoring rides along with a move.

## Parity

The target is byte parity. The ledger's 1e-9 port tolerance is allowed only for a later, separately named arithmetic-order change. That change must have identical rows, origins and metadata, and its reason recorded in the commit and here.

1. **Code move.** After each move, `bnm.ledger/reproduce` regenerates t192-rerank from its archived inputs and must match byte for byte. It takes about 70 minutes, so moves are batched into a few commits, each checked.
2. **Spec end-independence.** A spec built to end E and one built to E+k must give identical `:gauges`, `:offset`, `:target` and `:exposure` for every t ≤ E and every place, on every kind.
   - This is the premise of rebuilding the spec each month. The causal standardizers should make it hold, but nobody has checked.
   - If it fails, the fault is recorded and the builder is fixed to be causal, with a byte parity check after.
3. **Split run.** On a reduced spec carrying the base's options: frailty, `:evidence-at :issue-joint`, `:clim-learn`, `:learn-offsets :mixture`, `:flow-std-from`. (The golden test misses all of these.)
   - Run uninterrupted to month T.
   - Separately, run to month k, save, load cold in a new process, and continue to T.
   - Forecasts, book, models and post-step output must be byte-identical. k is taken at representative origins: before the first December post-step, on a December, mid-year, and just before and after a quarter boundary.
4. **Full split.** t192-rerank itself, saved at 2003-12 (the first rerank origin) and continued to its end. The result must be byte-identical to the archived run.
5. **Built binary.** The split run repeated in a `jolt build` binary, since embedded resources and the absence of a source tree are where a library behaves differently.

## Work, in order

1. `bnm.snapshot`: the codec and its fidelity tests (sorted collections, doubles, round trip of a real state). About a day.
2. The spec end-independence test, on every kind. About a day, plus fixes if it fails.
3. Move the code verbatim, in batches, with byte parity after each. Two to three days, mostly reproduce time.
4. `bnm.world`: build, start, advance-to, forecast, save!, load. `world_run` rewritten on them, and still byte-identical. Two days.
5. Split-run tests (3, 4, 5 above) and the size measurement. Two days.

Total: about 1.5-2 weeks.

## Open questions

- **Spec build time.** How much of the 70 minutes is building the spec (theory refits at every origin in `bnm.theory/offsets`) rather than stepping? If building dominates, a monthly step costs nearly a full run, and the memoized refits would have to be built incrementally, which is a bigger change. Measured first, in step 2.
- **Learning labels.** Pending `:y` comes from the full catalogue when the row is issued. Live, a label has to be resolved when it is learned. This is equal on identical inputs, but it has to be checked when catalogues are revised (Round 3).

## Results so far (6 December 2026)

- **Baseline.** Current main, on augur v0.30 and dodeca v0.1.4, reproduces t192-rerank byte for byte: all 53 files.
- **Spec build.** 23 minutes. Stepping takes about 1 second a month at modern dates. A monthly live step costs one rebuild plus seconds, so spec construction isn't optimised in Round 2.
- **End-independence.** Specs built to 24287 and to 24311 are identical at every 37th origin from 1870 and the last 30 to 24287, for every scale and place, on all 13 kinds: 2,684,032 readings. The scope is those sampled origins and +24 months; it isn't a universal proof.
- **Real-state cold split.** Saved before 2003-12 (24047), resumed in a new process, run to 24311: **all 53 files byte-identical to t192-rerank.**

  | | |
  |---|---|
  | snapshot | 833,074,316 bytes (2.23 GB written flat) |
  | save | 56 s to write; the save process peaked at 15.6 GB RSS |
  | cold read | 374 s |
  | cold resume total | 2,006 s wall, 26.6 GB peak RSS |

  The resource figures are measurements, not a production pass. The next levers, each its own parity-checked change:
  - gzip on the stream;
  - per-kind sequential load and step behind a world-level barrier (same code, toolchain, input hashes and origin for every kind; nothing issued until all 13 reach the origin);
  - pruning.

### Identity is part of the state

`augur.dynamic/by-origin` groups `:evidence-at :issue-joint` rows into origins by the **identity** of their `:issue-state`, unless every row carries an `:issue-id`. bnm stores one models object per origin in every pending row. A codec that writes the state as plain values splits each origin on read, and the resumed run drifts from its first month: about 2e-5 at first, growing from there.

So `bnm.snapshot` keeps identity:
- A first pass counts every collection's occurrences by identity.
- A collection that occurs more than once is written `#bnm/def [n v]` where it first occurs, and `#bnm/ref n` wherever it occurs again. It reads back as one object.
- Ids are explicit, never implied by order.
- Equal but distinct values stay distinct, so two origins with equal states remain two origins.
- Records and sorted collections with their own comparator are refused, since both would read back as something else.

Tagging pending rows with augur's `:issue-id [k t]` would remove the dependence on identity. It changes the stored state, though, so if it's ever adopted it's a separate change with its own byte parity check.

### Per-kind worlds behind a barrier (7 December 2026)

`bnm.world-store` keeps worlds on disk:
- Kind states are content-addressed and never rewritten.
- Manifests are immutable.
- `CURRENT` is replaced last, each file written via a synced temporary file and an atomic rename.

`tools/bnm/world_step.clj` steps each kind in its own process:
- Each step leaves a note carrying a fingerprint: the commit, whether the checkout is clean (src, tools, resources, deps.edn), the toolchain, every input's SHA-256 and the command. The fingerprint is taken when the step starts and checked again when it ends.
- A world is committed only when all 13 notes share the base world, the month and the fingerprint.
- A step from a world built from another fingerprint is refused (moving a world is an explicit `migrate`, to come in `bnm.world`), and so is a dirty checkout unless `BNM_WORLD_ALLOW_DIRTY=true`.

Run from scratch to 2003-12, on to 2025, then finished: **all 53 files byte-identical to t192-rerank.** So each kind's spec built alone equals its spec built among all 13.

**Accepted operating envelope (monthly batch worker):**
- About 54 minutes per world step, mostly spec builds.
- Worst kind peak RSS 4.9 GB, at the 2025 state.
- 0.92 GB per world generation, plus however many generations are retained.

The host provisions headroom above that peak and sets an explicit `JOLT_MAX_HEAP`. This is not a claim for low-memory machines, or for rebuilding per release or daily (Round 3 budgets those separately, and reuses specs while input hashes are unchanged). `finish`, which writes every historical output (6.5 GB peak), is a diagnostic, not the forecast path; `bnm.world/forecast` reads each kind's latest rows.

**Deferred:** gzip and pruning. Neither is needed for correctness or for this envelope, so both are optional later improvements, each with its own parity check.

### Step 3 done: model code in src (7 December 2026)

The 18 `tools/` namespaces the world run needs moved to `src/` unchanged, keeping their namespace names, in three batches. After each batch, a full t192-rerank reproduce matched all 53 files byte for byte (036f7f2, 0de17ad, fe3ba0b). `world_run`, `world_step` and reporting stay in `tools/` as entry points. Old audits and plans keep the paths of their time.

### Step 4 done: `bnm.world`, and the final gate (7 December 2026)

`bnm.world` (src) steps, commits, forecasts and migrates the per-kind world; `tools/bnm/world_step.clj` is its command line.
- **Identity.** `bnm.build-info` gives the code and toolchain identity. A built binary answers only from the `bnm/build-info.edn` that `bnm.build-binary` embeds, and refuses without it. A checkout answers from git and deps.edn. An identity without a commit is refused, and so is a dirty one unless allowed. Two builds of one commit are byte-identical binaries, and both report the checkout's identity.
- **Forecast.** `forecast` reads each kind's committed state and applies only the post-steps; it builds no spec and steps nothing.
- **Migration.** `migrate-kind!` and `commit-migration!` replay every kind from 1870 under the new build, and commit only whole, recording the world replaced and the reason. Carrying a live state onto new vintages is a separate operation, for Round 3.
- **The single-value `SnapshotStore` protocol is dropped.** The immutable-generation file store is authoritative; a host may mirror manifests and forecasts but never make an uncommitted world visible.

**Final gate.** The binary was built by `bnm.build-binary` from 7d30037 and run from a directory holding only `data`:
- all 13 kinds from scratch to 2003-12, committed, then cold to 2025, committed;
- **`finish`: 53/53 files byte-identical to t192-rerank;**
- **`forecast`: every kind's rows at each scale's own latest origin byte-identical to t192-rerank's.**

Measured:

| | |
|---|---|
| worst kind's step RSS | 4.4 GB |
| steps, 26 processes, total | 6,866 s |
| commits | ~3 s each |
| `forecast` | 30–42 s per kind, mostly reading the 60–85 MB state; 6.7 GB peak for all 13 in one process |
| `finish` | 411 s, 7.5 GB (no spec builds now) |

Full suite: 1735 tests, 0 failures. CI is green.

**For Round 3:**
- A host's own `jolt build` must generate bnm's build-info as `bnm.build-binary` does, or its binary refuses to run.
- `forecast` could read a small per-kind file of latest rows written at commit, instead of the whole state.

## Known determinism hazard (recorded 8 December 2026)

Some of the lattice's arithmetic iterates over small maps (eight keys or fewer) and sums their values in iteration order. In Jolt a small map iterates in insertion order, so a result can depend on how the map was built, not only on what it holds. Floating-point sums aren't associative.

- **Today this is reproducible.** Snapshots write small maps in their order and read them back in it, so a resumed world steps exactly as an uninterrupted one. The gates check that: cold resume, 53/53, sidecar.
- **Snapshots canonicalise only maps past eight keys** (`45a34b6`). Those read back as hash maps, in hash order whatever was written. Sorting small maps too changed computed values, which is how the dependency was found (snapshot_test, the golden resume).
- **Making the numeric reductions order-independent** (canonical summation order) is separate work. It needs its own parity check and isn't folded into other changes.
