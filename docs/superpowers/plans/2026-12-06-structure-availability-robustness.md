# Structure, Availability, and Robustness Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Close the remaining availability and structural work without disturbing `t192-rerank` or the 2027-Q1 issue, then evaluate the robustness ideas through hygiene checks, synthetic tests, and evidence-gated candidates rather than ten uncoordinated model changes.

**Architecture:** Reconcile stale beads first, preserve the Q1 freeze, complete availability metadata and vintages after the issue, and use one prospective evaluation path for the base and all shadows. Robustness proceeds in small families: evaluation hygiene, simple benchmarks, signal combinations, dynamic detectors, and finally decision-layer work. Every family has a stop condition; an encoding that fails is not rescued by repeated variants.

**Tech Stack:** Jolt/Clojure (`src/`, `tools/`, `test/`), Python data/vintage scripts (`scripts/`, `scripts/vintages/`, `docs/studies/`), augur, bd, `bnm.testbed`, and the existing forward-shadow machinery.

**Spec:** `docs/AVAILABILITY.md`, `docs/TESTBED.md`, `docs/CALIBRATION.md`, `docs/FEEDS.md`, `reports/Signal detection for crisis forecasting.md`, and the bd epics `bnm-7yg`, `bnm-7yg.8.3.6`, and `bnm-3j8`.

## Global Constraints

- The base of record remains `t192-rerank` through the 2027-Q1 issue. No availability, robustness, or refactor result changes it without a separate user adoption decision after that issue.
- `bnm-ewf` remains deferred until 2027-01-25. Downloads and the 2027-Q1 issue each require the user's go.
- All issued shadow outputs are immutable and carry hashed manifests. A gate runs only when `lb/label-known-at` says the labels are known.
- Growth, food, fiscal, and banking shadows score no origin before December 2026. Historical data may be used for fitting, coverage, lag, and identity checks only, never specification selection.
- Robustness work uses `bnm.testbed` first. Each family gets at most one registered development candidate after a testbed pass; adoption requires prospective evidence. No rescue variants after failure.
- The dropped R3 conflict/war shadows are not restored: commit `b70e44e` explicitly made an issue the base alone.
- `bnm-suj` changes banking's target. Any use of crisis spans requires identical-row scoring and a separate user decision; it must not be smuggled into evaluation hygiene.
- New sources and vintages require `SOURCE.txt`, hashes, a `docs/FEEDS.md` row where applicable, and `python3 scripts/check-feeds.py` passing. No unverified publication month is presented as exact.
- Test first: `jolt -A:test -M -m bnm.test-runner`, relevant Python tests, and feed checks must pass before a result is recorded. Commits and pushes happen only with user approval.

## Review Focus

- A source slipping past its staleness limit must produce missing data, not silent backfill or an opportunistically relaxed limit. Banking's stale-9 rule is covered by the issuance checks in Task 1.
- New metadata or vintage values can change input hashes without changing the registered base. Task 4 therefore requires a separate recorded run and forbids overwriting base files.
- Target changes, especially banking spans, must be scored on identical rows with identical labels, as checked in Task 6.
- Country rows and overlapping outcome windows are not independent evidence. Tasks 6-10 require origin/episode-aware intervals and alert-cost comparisons against never/always alerting.
- Early perturbations can propagate for decades, as `t193-93n` showed. Dynamic detectors in Task 10 are forward-only and must report path dependence rather than claim a universal fix.
- The current code dropped the old R3 shadow machinery. Task 0 closes that bead instead of reintroducing it.

---

### Task 0: Reconcile the three epics before any implementation

**Files:**
- Modify: `docs/CALIBRATION.md` (status notes only, when implementation begins)
- Modify: `docs/TRIALS.md` (links to existing evidence only)

**Interfaces:**
- Consumes: `bd show bnm-cnf`, `bd show bnm-7yg.8.8`, `bd show bnm-7yg.8.3.6.3`, `bd show bnm-7yg.8.3.6.4`, and `bd show bnm-3j8`.
- Produces: an exact residual list; completed work is not reimplemented.

- [x] **Step 1: Record the already settled dispositions**

- `bnm-cnf` is 4/4 complete and was closed on 6 December 2026; no signal-layer refactor is queued here.
- `bnm-7yg.8.8` is closed as dropped by `b70e44e`; it is not part of the January issue.
- `bnm-7yg.9` is routed to the built food shadow `bnm-z62`, not opened as another food project.
- `bnm-7yg.8.3.7` is closed with its recorded outcomes: growth tuning stopped, the banking recognition pilot failed its gate, and `t182-rel` was superseded by the current base.
- `bnm-7yg.10`, `.11`, and `.12` remain deferred at P3. Sovereign splits and growth-at-risk need new information; D2 requires a separate one-sided-gap target registration if ever reopened.
- `bnm-7yg.8.10` is a separate no-forecast-change refactor, not a predictive candidate.

- [x] **Step 2: Narrow the two availability beads to actual residuals**

Compare `docs/AVAILABILITY.md`, `data/raw/vintages/MANIFEST.tsv`, `scripts/vintages/manifest.py`, and the open notes. Mark as residual only:
- documented per-release country lists not yet represented;
- missing V-Dem/WDI/UCDP vintage or coverage metadata;
- sources without an honest backcast disposition.

Do not redownload Maddison, NMC, PWT, Laeven-Valencia, or any vintage already present and hashed.

- [x] **Step 3: Verify the reconciliation**

Run:
```bash
bd show bnm-cnf
bd show bnm-7yg.8.8
bd show bnm-7yg.8.3.6.3
bd show bnm-7yg.8.3.6.4
shasum -a 256 data/raw/vintages/MANIFEST.tsv
grep -n 'vintages/MANIFEST.tsv" "' tools/bnm/ledger.clj
```
Expected: the residual list contains only unfinished work; the four shadow beads (`bnm-dmp`, `bnm-z62`, `bnm-rjz`, `bnm-dpw`) remain open for issuance; the manifest's hash equals the ledger's.

Do not run `scripts/vintages/manifest.py` to check: it rewrites `data/raw/vintages/MANIFEST.tsv`, a ledger-hashed input. (It was run once on 6 December 2026; the rewritten file hashed to the registered `66ee2db…`, so no input changed.)

- [ ] **Step 4: Record and, after approval, commit the status-only change**

```bash
git add docs/CALIBRATION.md docs/TRIALS.md docs/superpowers/plans/2026-12-06-structure-availability-robustness.md
git commit -m "Reconcile structure, availability, and robustness work"
```

---

### Task 1: Execute the January refresh and issue the base and four registered shadows

**Files:**
- Modify: `docs/CALIBRATION.md`
- Modify: `docs/FEEDS.md`
- Create: `shadow/growth-regimes/2026-12/{shadow.tsv,manifest.edn}`
- Create: `shadow/food-level/2026-12/{shadow.tsv,manifest.edn}`
- Create: `shadow/fiscal-reversal/2026-12/{shadow.tsv,manifest.edn}`
- Create: `shadow/banking-commodity/2026-12/{shadow.tsv,manifest.edn}`
- Create: `registered/ledger/2027-Q1/*`

**Interfaces:**
- Consumes: `bnm-ewf`, the `t192-rerank` base command (`bnm.ledger/base`, base-code `a1bfd89`), and the four existing `*-shadow-issue` entry points.
- Produces: one primary issue and four immutable shadow origins; no R3 output.

- [ ] **Step 1: Update the refresh checklist before any download**

Update every stale base reference in `bnm-ewf`: the description names `t186-clip` (model code `ea89bbd`, worktree `bnm-leakfix`) and its 4 December note `t189-fp` (base-code `2a95be9`, worktree `bnm-recfix`). The base is `t192-rerank` on base-code `a1bfd89`; run `onsets-6`, the known run and readiness from a worktree whose model code matches `a1bfd89` (`bnm.ledger/base-code-check` enforces this). Around 2027-01-25, obtain approval for the refresh and for the issue. Run the registered backup and refresh phases, `onsets-6`, the known run, readiness checks, and the Jolt port required by the installed runtime (`port --base true` is valid here: it ports unmodified base code).

Verify:
```bash
python3 scripts/check-feeds.py
jolt -A:test -M -m bnm.test-runner
```
Expected: feeds and the full suite pass; every kind has quarter-lead and quarter-w2 rows at month 24326.

- [ ] **Step 2: Issue the primary base alone**

Only after the user's go:
```bash
jolt -A:tools -M -m bnm.ledger issue --issue 2027-Q1 --date <approved-date>
```
Expected: the issue is written once under `registered/ledger/2027-Q1/`; the previous issue and base reproduce as the ledger requires. No R3 stack or reference shadow is issued.

- [ ] **Step 3: Run the banking data-availability check before any banking issue**

```bash
jolt -A:tools -M docs/studies/banking_shadow_coverage.clj <base-run> <end>
```
Pass the new run and end explicitly: without arguments the study reads `t192-rerank` at December 2025 (24311). Record each input's latest month and coverage beside the manifest. If commodity ToT is older than nine months, keep `stale-9`: B1/B2 issue as registered with missing exposure reading zero, and the origin is marked `data-limited / effectively base`. It still counts among the five origins. The model is not changed.

- [ ] **Step 4: Issue all four registered shadows**

```bash
jolt -A:tools -M -m bnm.growth-shadow-issue <base-run> 2026 <end>
jolt -A:tools -M -m bnm.food-shadow-issue <base-run> 2026 <end>
jolt -A:tools -M -m bnm.fiscal-shadow-issue <base-run> 2026 <end>
jolt -A:tools -M -m bnm.banking-shadow-issue <base-run> 2026 <end>
```
Expected: each writer refuses overwrite, emits finite probabilities, changes only its registered December year-country rows, and records its code, inputs, outputs, and SHA-256. Banking runs only after Step 3's record exists.

- [ ] **Step 5: Record the manifests and commit after approval**

Record every manifest SHA-256 in `docs/CALIBRATION.md` before outcomes exist. Commit the refresh, primary issue, shadows, and coverage notes only after review. Do not score the new origins and do not adopt anything.

---

### Task 2: Complete A2 metadata at real granularity

**Files:**
- Modify: `resources/bnm/releases.tsv`
- Modify: `resources/bnm/ragged.edn`
- Modify: `scripts/vintages/manifest.py`
- Modify: `scripts/vintages/vdem_coverage.py`
- Modify: `scripts/vintages/ucdp_tidy.py`
- Modify: `tools/bnm/known.clj`
- Test: `test/bnm/known_test.clj`
- Test: `test/bnm/releases_test.clj`
- Modify: `docs/FEEDS.md`

**Interfaces:**
- Consumes: the residual metadata list from Task 0 and the existing `bnm.known` edition/as-of primitives.
- Produces: per-source, series, unit, period, and vintage availability with no country silently inheriting another country's publication date.

- [ ] **Step 1: Write failing tests for what is not yet covered**

Already covered and passing, not to be rewritten: per-unit release coverage and unheld releases (`known_test` `a-release-counts-only-for-the-units-it-covers`, `a-release-not-held-on-disk-is-not-read`, `read-year-is-strict-and-per-unit`), catalogue editions (`a-catalogue-as-of-its-editions`), and release/held agreement (`releases_test` `the-release-table-and-the-held-editions-agree`). Add only:
- the shipped `releases.tsv` rows that gain a `units` list read those units and no others, through `load-series`;
- a `units` list naming an ISO code absent from the source's own coverage fails validation.

Run `jolt -A:test -M -m bnm.test-runner`; expect the new cases to fail before implementation.

- [ ] **Step 2: Add the residual coverage metadata**

Fill only documented country lists from Task 0 (Maddison 1995/2001/2003 books, NMC 1.0/3.0, PWT 5, IRR releases). Keep approximate dates marked approximate and leave unknown coverage unknown. Regenerating `data/raw/vintages/MANIFEST.tsv` changes a ledger-hashed input: do it only if its content must change, and record the new hash as an input change, after the Q1 issue.

- [ ] **Step 3: Verify source-level and full-suite checks**

```bash
python3 scripts/check-feeds.py
jolt -A:test -M -m bnm.test-runner
```
Expected: all pass; no base forecast file is modified.

- [ ] **Step 4: Record the A2 result and commit after approval**

Close `bnm-7yg.8.3.6.3` only when the residual list is empty and the tests demonstrate per-country behavior.

---

### Task 3: Read the vintages already on disk and record reconstruction limits

No downloads. Every edition is already held and hashed (`data/raw/vintages/MANIFEST.tsv`). Existing uses stay as they are: WDI edition values already feed banking's first-print recession flag (`tools/bnm/lattice_banking.clj` `:recession-growth`, `kn/read-edition-table`), and ALFRED's findings already set FRED publication lags (`tools/bnm/named.clj` `real-lags`).

**Files:**
- Modify: `tools/bnm/named.clj` (`load-series`: substitute first-archived WDI values where an edition is held)
- Modify: `tools/bnm/known.clj` (edition store reads for WDI; UCDP ACD editions as a catalogue)
- Modify: `tools/bnm/world_run.clj` (the UCDP catalogue consumer: `release-calendars`, `with-release-calendar`)
- Modify: `resources/bnm/backcast-sources.edn`
- Test: `test/bnm/named_test.clj`, `test/bnm/known_test.clj`, `test/bnm/world_run_test.clj`
- Create: `docs/AVAILABILITY.md` section "Unavailable vintages" (the register)

**Interfaces:**
- Consumes: the held WDI editions (`data/raw/vintages/wdi/<code>/editions.tsv`), the UCDP ACD editions (`data/raw/vintages/ucdp-acd/<version>/onsets.tsv`), and `data/raw/alfred`.
- Produces: `load-series` values as first archived for the six WDI codes; UCDP onsets as each edition listed them (`kn/catalogue-as-of`); an explicit register of what cannot be reconstructed.

- [ ] **Step 1: Write failing reader tests**

Already covered and passing, not to be rewritten: `as-of-reads-the-newest-vintage-published-holding-the-unit`, `a-backcast-column-reads-nothing-before-its-source-was-public`, `an-edition-table-reads-as-a-vintage-store`. Add only:
- `load-series` returns a WDI country-year's first-archived value at an origin before its revision, and the revised value after;
- the recession flag's existing reads are unchanged (same values as `recession-of-prints` today);
- a UCDP conflict listed first in a later edition is not an onset at origins before that edition's month; approximate months stay flagged approximate;
- UCDP 4-2015 (month unknown) is dated no earlier than the next edition with a known month.

Run the targeted tests and confirm they fail first.

- [ ] **Step 2: Implement the readers**

WDI: substitute first-archived values in `load-series` for the six held codes only; the other codes stay revised. UCDP: match ACD editions (a conflict's first year) to the episode catalogue through `kn/catalogue-as-of`, keeping the October release calendar. ALFRED: edition values are not read directly; lags stay as `real-lags` sets them, and that limit is written in the register.

- [ ] **Step 3: Write the unavailable-vintage register**

In `docs/AVAILABILITY.md`: V-Dem v6-v8 (archive behind an email form; pre-v10 reads nothing under exclude), UCDP 4-2015's month, WDI values before the 2002 editions (left-censored), WDI codes beyond the six held, ALFRED edition values, and every source in the Backcasts table still read as revised.

- [ ] **Step 4: Verify**

```bash
python3 -I scripts/vintages/hashes.py data/raw/vintages
python3 scripts/check-feeds.py
jolt -A:test -M -m bnm.test-runner
```
Expected: all pass, vintage hashes unchanged (nothing downloaded), no base forecast file modified.

- [ ] **Step 5: Record the A3 result and commit after approval**

Close `bnm-7yg.8.3.6.4` with the register as its stated reconstruction limits.

---

### Task 4: Close the availability layer with one recorded comparison, not a base move

**Files:**
- Modify: `docs/AVAILABILITY.md`
- Modify: `docs/CALIBRATION.md`
- Modify: `docs/TRIALS.md`
- Create: `data/runs/logs/availability-close-*`

**Interfaces:**
- Consumes: completed A2/A3 metadata and the unchanged `t192-rerank` base.
- Produces: a recorded comparison and an explicit remaining-reconstruction register; no automatic adoption.

- [ ] **Step 1: Register the comparison before running it**

Compare the current availability data with `t192-rerank` on identical rows under backcast allow and exclude. Record input hashes and the comparison rule before any score. This is an availability check, not a candidate and not a recombination of `t193`.

- [ ] **Step 2: Run the comparison and diagnose unexpected differences**

Require the run to complete and all scopes to match the registered availability change. Any forecast difference is attributed to its metadata or vintage source before discussion of skill. No old base file is edited.

- [ ] **Step 3: Verify and close the parent epics**

```bash
python3 scripts/check-feeds.py
jolt -A:test -M -m bnm.test-runner
```
Expected: all pass and `docs/AVAILABILITY.md` states remaining revised/backcast sources honestly. Close `bnm-7yg.8.3.6` and `bnm-7yg.8.3` only when that documentation and the recorded comparison exist.

- [ ] **Step 4: Commit after user review**

Any base change is a separate post-Q1 user decision. This task closes infrastructure, not a modelling candidate.

---

### Task 5: Finish structural validation and isolate the metrics refactor

**Files:**
- Modify: `docs/CALIBRATION.md`
- Modify: `docs/TRIALS.md`
- Modify: `metrics-baseline.edn`
- Modify: only the files selected by the refreshed metrics baseline for `bnm-7yg.8.10`

**Interfaces:**
- Consumes: the primary issue from Task 1 and the closed availability layer from Task 4.
- Produces: a prospective validation record and a separate byte-identical refactor check.

- [ ] **Step 1: Score the primary issue only when its labels resolve**

Use `lb/label-known-at` for every kind. Compare the primary with causal climatology, own history, and never/always alerting, using origin-aware intervals. Record the result in `docs/CALIBRATION.md` and close `bnm-7yg.7` when the first valid prospective score exists. Do not accelerate the shadow gates or treat interim results as adoption evidence.

- [ ] **Step 2: Refresh the metrics baseline without choosing predictive changes**

Re-run the metrics tool and select only duplication/abstraction items still present. `bnm-7yg.8.10` is not implemented against the stale 27 November list. Keep it independent of availability and robustness.

- [ ] **Step 3: Require forecast identity for every refactor**

Write/refresh structural tests first, then run the base's command (`bnm.ledger/command`, end `bnm.ledger/base-end`) on the refactored worktree into a new output directory and byte-compare every kind's forecasts with the base's:
```bash
jolt -A:test -M -m bnm.test-runner
jolt -A:tools -M -e "(require '[bnm.ledger :as lg] '[bnm.world-run :as wr]) (apply wr/-main (lg/command \"refactor-check\" lg/base-end))"
for k in data/runs/t192-rerank/*/forecasts.tsv; do cmp "$k" "data/runs/refactor-check/${k#data/runs/t192-rerank/}"; done
```
Expected: the full suite passes and all 13 kinds' `forecasts.tsv` are byte-identical. `bnm.ledger port --base true` is not this check: it refuses code that differs from base-code (`tools/bnm/ledger.clj` `port-base!`) and same-runtime or already-ported runs; it is only for porting unmodified base code to a new jolt. No historical score is consulted when selecting the refactor.

- [ ] **Step 4: Close the structural epic by disposition, not by implementing P3 ideas**

Close `bnm-7yg.8.10` only after byte identity. Close `bnm-7yg` when its P0/P1 children are complete and the P3 children are explicitly deferred with their reopening conditions.

---

### Task 6: Establish the robustness evaluation pack (bnm-3j8.1)

**Files:**
- Modify: `tools/bnm/alerts.clj`
- Modify: `tools/bnm/usability.clj`
- Create: `docs/studies/robustness_evaluation.clj`
- Test: `test/bnm/alerts_test.clj`
- Test: `test/bnm/usability_test.clj`
- Create: `docs/studies/robustness_evaluation_test.clj`

**Interfaces:**
- Consumes: the current availability layer and the existing alert, calibration, and origin-block machinery.
- Produces: `(evaluation-report run-a run-b opts)` returning paired proper scores, alert costs, calibration, and episode-block intervals on identical rows.

- [ ] **Step 1: Write failing evaluation-hygiene tests**

Pin these properties:
- tranquil rows are used only after the forecast horizon and publication lag;
- comparisons use identical rows and labels;
- episode blocks, not country rows, drive intervals;
- alert cost is reported over a pre-registered cost-ratio sweep, with never/always baselines;
- a post-crisis exclusion requires the explicit `suj` target decision and otherwise reports `not-applicable`, never silently dropping rows.

Run the new tests and watch them fail first.

- [ ] **Step 2: Implement the report by composition**

Reuse existing alert and usability functions; do not add another calibration or target model. If `suj` is still unadopted, leave the post-crisis target change blocked and complete the other four hygiene components.

- [ ] **Step 3: Verify against an existing run pair**

```bash
jolt -A:test -M -m bnm.test-runner
jolt -A:tools -M docs/studies/robustness_evaluation.clj t192-rerank t191-split
```
Expected: the report reproduces the known comparison's direction and passes all tests. No candidate is selected by adding a new breakdown afterward.

- [ ] **Step 4: Record and commit after approval**

Close the completed parts of `bnm-3j8.1`; keep the `suj` part explicitly blocked rather than declaring the whole hygiene task done.

---

### Task 7: Robustness pilot A — credit and standardizer benchmarks (bnm-3j8.3, .9)

**Files:**
- Modify: `tools/bnm/testbed.clj`
- Create: `docs/studies/credit_benchmarks.clj`
- Create: `docs/studies/standardizer_benchmarks.clj`
- Test: `test/bnm/testbed_test.clj`
- Create: `docs/studies/credit_benchmarks_test.clj`
- Create: `docs/studies/standardizer_benchmarks_test.clj`

**Interfaces:**
- Consumes: `bnm.testbed` scenarios and the evaluation report from Task 6.
- Produces: two benchmark reports, not base changes: credit changes at 1/3/5 years with numerator and denominator separated, and current stable standardizers against trailing realized volatility.

- [ ] **Step 1: Register expected effects and failing tests before implementation**

For credit, pin 1/3/5-year changes and separate credit/GDP numerator and denominator reads so a GDP-driven gap cannot be mistaken for credit expansion. For standardizers, pin trailing-only realized volatility, no future values, and a constant-series no-spread case. Null scenarios must stay near the base rate with forecast spread reported.

Run the new tests and confirm failure first.

- [ ] **Step 2: Run baseline and candidate on the same scenarios and seeds**

`bnm.testbed` has no option for these forms today (its CLI takes `--scenario --seeds --signals --guard --theory --blocs --set`). Add one `--variant` option to `bnm.testbed/-main` (`credit-135`, `credit-split`, `std-realized-vol`), then each study runs the current signals and the variant on identical seeds and prints paired differences in the testbed's metrics (`:auc :log-skill :ece :alert-cost :constant-cost`):
```bash
jolt -A:tools -M docs/studies/credit_benchmarks.clj --scenarios credit-waves,commodity-bust,null --seeds 1,2,3,4,5
jolt -A:tools -M docs/studies/standardizer_benchmarks.clj --scenarios credit-waves,commodity-bust,null --seeds 1,2,3,4,5
```
A development diagnostic on real data, if Step 3 permits one, goes through `docs/studies/robustness_evaluation.clj <baseline-run> <candidate-run>` (Task 6).

Expected: pre-registered signal recovery in credit waves, no gain over the constant rule in the null, and no standardizer cap driven by a single origin's cross-section.

- [ ] **Step 3: Gate any data candidate once**

A testbed pass permits one registered development diagnostic per family. A testbed failure closes that encoding without another variant. A development pass is still not adoption; it leads to a separately reviewed forward shadow.

- [ ] **Step 4: Record evidence and commit after approval**

Update both beads with scenario-level results and stop/continue dispositions.

---

### Task 8: Robustness pilot B — synchronization, sparse combinations, and BSADF (bnm-3j8.5, .6, .8)

**Files:**
- Modify: `tools/bnm/testbed.clj`
- Modify: `src/bnm/invariants.clj`
- Create: `docs/studies/synchrony_sparse.clj`
- Create: `docs/studies/house_bsadf.clj`
- Test: `test/bnm/invariants_test.clj`
- Create: `docs/studies/synchrony_sparse_test.clj`
- Create: `docs/studies/house_bsadf_test.clj`

**Interfaces:**
- Consumes: the Task 6 evaluation pack and existing displacement/norm/breadth transforms.
- Produces: absorption-ratio change plus breadth, max/higher-criticism complements to the norm, and a one-sided house-price/income BSADF benchmark with simulated critical values.

- [ ] **Step 1: Register the forms and failing tests before looking at results**

Pin within-origin and origin-level measures separately, k-of-n/correlated-null behavior for higher criticism, max as a complement rather than replacement for the norm, and BSADF critical values simulated under the null. Disclose the earlier synchrony and GSADF failures in the registration.

Run the new tests and confirm failure first.

- [ ] **Step 2: Run baseline and candidate on synchronized, mixed-channel, and null scenarios**

Extend Task 7's `--variant` with `absorption`, `hc-max` and `bsadf`; each study prints paired baseline/variant differences on identical seeds:
```bash
jolt -A:tools -M docs/studies/synchrony_sparse.clj --variants absorption,hc-max --scenarios synchronized,mixed-channels,null --seeds 1,2,3,4,5
jolt -A:tools -M docs/studies/house_bsadf.clj --scenarios credit-waves,null --seeds 1,2,3,4,5 --null-sims 2000
```
Development diagnostics on real data go through `docs/studies/robustness_evaluation.clj <baseline-run> <candidate-run>`.

Expected: any gain is above the existing norm/breadth reference, not merely above chance; the correlated null does not inflate alerts; BSADF does not claim timing merely because it fires inside a boom.

- [ ] **Step 3: Permit at most one candidate per family**

Each of `.5`, `.6`, and `.8` gets one registered development test only if its registered testbed gate passes. Otherwise close that encoding. Do not choose windows, thresholds, or combinations from the development results.

- [ ] **Step 4: Record evidence and commit after approval**

Close or advance each bead independently; failure of one does not block the others.

---

### Task 9: Robustness pilot C — frailty and turn detection (bnm-3j8.2, .7)

**Files:**
- Modify: `src/bnm/lattice.clj`
- Create: `tools/bnm/turn_detector.clj`
- Test: `test/bnm/lattice_test.clj`
- Create: `test/bnm/turn_detector_test.clj`
- Create: `docs/studies/turn_detector_gate.clj`

**Interfaces:**
- Consumes: the current frailty implementation and the Task 6 evaluation pack.
- Produces: one theory-led frailty shadow and one AR/GARCH-null CUSUM/GLR detector with simulated thresholds and measured detection delay.

- [ ] **Step 1: Register two separate designs and failing tests**

For frailty, choose either a post-crisis/recovery regime or a state built from leading inputs; do not fit that choice on 2003-2022. Disclose `t193-93n`'s propagated path dependence. For the detector, pin the AR/GARCH null, simulated threshold, and comparison against the existing reaction layer.

Run the new tests and confirm failure first.

- [ ] **Step 2: Test the mechanisms without historical model selection**

```bash
jolt -A:tools -M docs/studies/turn_detector_gate.clj --scenarios credit-waves,eras,commodity-bust,null --seeds 1,2,3,4,5 --null-sims 2000
jolt -A:tools -M -m bnm.testbed --variant frailty-<registered-form> --scenario eras --seeds 1,2,3,4,5
```
The gate script prints, per scenario, the detector's detection delay and false-alarm rate beside the reaction layer's on identical seeds, and the frailty variant's paired metrics beside the base signals. Use credit waves, eras, commodity bust, and null scenarios. Require the frailty candidate not to reproduce the anti-phase signature and the detector to improve pre-registered delay/false-alarm tradeoffs over the reaction layer. Null alerts must not exceed the constant rule.

- [ ] **Step 3: Issue forward-only shadows only after separate design reviews**

No early base adoption and no rescue reparameterization. Each shadow gets its own manifest and `label-known-at` gate, reusing `bnm.forward-shadow` where appropriate.

- [ ] **Step 4: Record evidence and commit after approval**

If a mechanism fails its testbed gate, close that encoding and leave the base unchanged.

---

### Task 10: Decision layer only after forecast evidence exists (bnm-3j8.4, .10)

**Files:**
- Modify: `src/augur/dynamic.clj` in the augur repository, only if `.4` is activated
- Modify: `tools/bnm/alerts.clj`
- Create: `tools/bnm/alert_fdr.clj`
- Test: `test/bnm/alerts_test.clj`
- Create: `test/bnm/alert_fdr_test.clj`

**Interfaces:**
- Consumes: prospective evidence from the current base and the robustness pilots.
- Produces: an online FDR cap on concurrent alerts; optionally, a hierarchical shrinkage rule only if common support still demonstrates lockout.

- [ ] **Step 1: Check activation conditions before writing code**

Do not implement `.4` merely because it is open. augur v0.29.1 already corrects the common-support floor fault. Activate shrinkage only if prospective evidence still shows harmful lockout; any design must preserve all-live invariance and late-noise recovery. Activate `.10` only after a meaningful number of concurrent alerts exists.

- [ ] **Step 2: Write failing decision-layer tests**

For FDR, pin overlapping-window accounting, dependence across kinds, and the property that no-alert and single-alert cases cannot be rejected. For any shrinkage, pin all-live byte identity, late informative entry, late noise rejection, and recovery after a severe loss.

Run the tests and confirm failure first.

- [ ] **Step 3: Evaluate once under the Task 6 report**

Report alert cost over the registered cost-ratio sweep, false alarms, and coverage against never/always alerting. Do not choose the FDR level or shrinkage strength from these results.

- [ ] **Step 4: Record or defer, then commit after approval**

If activation conditions are absent, defer both beads without code. Do not leave speculative decision-layer machinery in the base.

---

### Task 11: Close the epics with an auditable evidence trail

**Files:**
- Modify: `docs/CALIBRATION.md`
- Modify: `docs/TRIALS.md`
- Modify: `docs/AVAILABILITY.md`
- Modify: `docs/TESTBED.md`

**Interfaces:**
- Consumes: every result above.
- Produces: closed infrastructure epics and explicit modelling dispositions.

- [ ] **Step 1: Verify the complete gates**

```bash
python3 scripts/check-feeds.py
jolt -A:test -M -m bnm.test-runner
```
Expected: all pass on the final deliverables, not only intermediate commits.

- [ ] **Step 2: Update every bead with its actual verdict**

Close completed work, defer work whose activation conditions are absent, and reject failed encodings without claiming the underlying mechanism is impossible. `bnm-3j8` closes only when every child has a recorded disposition, not when all ten ideas have been adopted.

- [ ] **Step 3: Review repository state and hand off**

```bash
git status --short --branch
```
Report changed files, test results, open/deferred beads, and any blocked prospective gate. Commits, pushes, and `bd dolt push` require separate approval.

## Sequence and stopping rules

1. **Now to 2027-01-24:** Task 0 only. Do not destabilize the Q1 code or input path.
2. **2027-01-25 through the Q1 issue:** Task 1. Base and four registered shadows issue; nothing else is adopted.
3. **After Q1:** Tasks 2-5. Availability closes first; structural validation and byte-identical refactoring remain separate.
4. **After availability:** Task 6, then Tasks 7-9 in order. Each robustness family may stop at its testbed gate; later families do not require all earlier ideas to pass.
5. **When prospective alerts exist:** Task 10. Otherwise defer shrinkage and FDR without speculative code.
6. **At every registered resolution date:** score only through `lb/label-known-at`, record interim results descriptively, and never change a gate or variant to rescue a failure.
