# Food waves as a forward-only shadow (step 4, item 1): DRAFT for review, not registered

Drafted 5 December 2026 at the user's word ("start the Step 4 food design"). Nothing below has been built, run or scored. After review, the agreed text goes into docs/CALIBRATION.md as the registration, before any code.

## Why, and what it must fix

- **Objective.** Improve food price shocks' origin-level forecast (how many countries enter a shock in a wave year) while keeping the country ranking it has now.
- **The level problem.** In the step 2 audit, t192-rerank's origin mean p tracks the origin's onset rate at only r = +0.24. In wave origins, its alerts cost 1.055 against 0.543 for the better constant rule: it misses waves.
- **bnm-11y's mechanism.** At the food year node, the leading model (world gauges) has zero weight from 2010. A world gauge is the same for every country at an origin, so it can move the level but cannot rank. The other groups rank but carry no wave timing. Bayesian model averaging picks one model per node, so it cannot combine "level from one model, ranking from another". The standardizer cause is already fixed (`--lead-std history`, in the base); what remains is this pooling limit.
- **The design answer.** Separate level from ranking explicitly: a common logit shift per origin carries the level, and within-origin terms carry the ranking. Both are applied on top of the issued forecast, as market crashes' rerank is. The averaging is not touched.

## What stays fixed

- **Base:** t192-rerank only. It does not assume 93n, 34, suj, common support or t193-1hu-floor2. The 2027-Q1 issue, bnm.ledger and the base are untouched.
- **The shadow never feeds an issue,** and nothing under `registered/` is written.
- **No historical score.** No variant is scored on any origin before December 2026, including pre-2003 and including as a diagnostic. No specification is chosen on history.
- **History is used only for:** implementation, coverage counts, publication lags, identity checks, and fitting the registered coefficients on resolved learning rows (open question Q1 below). No check prints a score.

## Variants: one shadow, two theory-led variants

Both apply to food price shocks' year country rows at the December origin, with the issued t192-rerank p as the offset. Quarter rows, aggregates and the other 12 kinds are untouched.

**World gauges at origin t (F1 and F2),** read point in time at their availability dates:
- *oil12:* the 12-month change in log Brent (world `energy/oil_brent`), stale after 30 months as the political set reads it;
- *fert12:* the 12-month change in the log World Bank Pink Sheet fertiliser index (world `pinksheet/fertiliser`, bnm.named/load-food2; available a month after its month; stale after 4).
- Each is standardized by its mean and population sd over the December origins from 1980 to t at which it is observed (rolling, training-only). A gauge missing at t reads 0.
- *Theory:* cost-push pass-through. Energy and fertiliser are upstream of food production and transport, with lags of about 3-12 months into consumer food prices. Neither is a world food price, so this is not the closed world-food-price split (bnm-7yg.6), which used the FAO food index alone.

**F1, level only.** logit p′ = logit p_base + δ_t, with δ_t = b_oil · oil12_t + b_fert · fert12_t.
- The same δ_t is added to every country row at the origin, so the within-origin order is the base's, exactly (an identity test).
- *Fit:* augur.logit/fit on the learning rows, with the base's issued logit as the offset.
- *Priors:* mean +0.10 for oil and +0.15 for fertiliser, both with sd 0.25. These are bnm-5rn's pass-through priors, committed before its code (docs/LEADING.md, 50fff6c). Signs are expected positive; no constraint is imposed.

**F2, level plus exposure ranking.** F1's δ_t applied after a within-origin rerank (bnm.market-rerank/rerank, unchanged; features centred within the origin; one shift holds the origin's mean at the base's), with:
- *imports × fert12:* the country's food imports share (`food/imports_share`, stale 30) times fert12_t;
- *fuel × oil12:* the country's fuel imports share (`energy/fuel_imports_share`, stale 30) times oil12_t.
- Each share is standardized across food's catalogue countries observed at t; a missing share reads 0. The rerank's prior is 1.0, as in growth's shadow.
- *Theory:* a world cost shock passes through most where a country imports its food and its fuel.
- So F1 − base isolates the level, and F2 − F1 isolates the ranking.

**Not included, and why:**
- *Generic intercept recalibration:* excluded by the boundary.
- *The world food index or the FAO 6-month indices:* the closed split, and bnm-5rn's set was chosen after looking at 2020-21.
- *The country's own latest food inflation:* it ranked well in the Round 1 comparison (0.603 against 0.591), which is a historical score, so using it would be selection on history.

**Disclosed.** The exposure interactions follow the political quarter's `food12-x-imports` form and docs/LEADING.md's pass-through reasoning. Fertiliser was among bnm-5rn's gauges, judged on 2020-22 in-sample and found not to pay as a node model (CALIBRATION 15). It enters here as a level layer, a different use, and is judged only forward.

**Learning rows.** Food's year country rows under lb/onset-target, from the first December origin at which the base issued food year rows, with label-known-at ≤ t.

## Issue calendar and integrity

- **Issuance:** at each December origin from December 2026 through December 2028, on the issued base run after that January's refresh (the first is bnm-ewf's run for 2027-Q1).
- **Files:** `shadow/food-level/<YYYY>-12/shadow.tsv` with base, F1 and F2 p per row, plus `manifest.edn` holding:
  - the code commit and the feature specification;
  - the base command and run name;
  - the input files and their sha256s, the outputs and their sha256s;
  - the origin and a timestamp.
- The manifest's sha256 is recorded in CALIBRATION and committed before any of the origin's outcomes exist. A later build that does not reproduce a recorded output byte for byte is not the shadow.

**Resolution,** under lb/label-known-at with food's catalogue (known-lag 18; window to t + 24):

| Origin | Window closes | Resolves |
|---|---|---|
| December 2026 | December 2028 | June 2030 |
| December 2027 | December 2029 | June 2031 |
| December 2028 | December 2030 | June 2032 |

The gate script refuses to run until label-known-at says an origin is known; the calendar date alone never advances it. Interim results (June 2030, June 2031) are descriptive only.

## Evaluation and gate

**Signs:** positive is better for every difference. AUC: candidate − base; log score, Brier and alert cost: base − candidate; false-alarm rate: base − candidate.

**Reported every time:**
- log score and Brier;
- within-origin AUC (pooled by pairs) and pooled AUC;
- each origin's mean p against its onset rate;
- the 4:1 alert table at p ≥ 0.2: cost against never and always alerting, hit rate and false alarms.
- Everything is split into wave, post-wave and calm origins:
  - a wave origin's rate on the scored rows is at least 1.5 × 0.1630 = 0.2445 (food's 2003-2022 rate on the audit's rows, an outcome rate fixed here and not a score);
  - a post-wave origin is the year after a wave that is not itself one;
  - calm is the rest.

**Inference.**
- A country-block bootstrap: 2000 draws, seed 1, with the same draw across origins.
- Intervals are conditional on these three origins.
- The level is common within an origin, so three origins carry little evidence about the level. The country bootstrap does not cover origin-to-origin variation, and the report says so beside every level number.

**F1 passes only if all of these hold:**
- (a) the pooled log-score change's interval has its lower end above 0;
- (a′) the log-score change is above 0 in at least two of the three origins;
- (b) within-origin AUC equals the base's at every origin (an identity check);
- (c) the alert-cost change's interval is not wholly below 0;
- (d) the false-alarm rate on calm origins does not rise (point estimate ≥ 0).

**F2 passes only if all of these hold:**
- F1 passes;
- F2 meets (a), (a′), (c) and (d) against t192-rerank;
- F2 − F1 within-origin AUC has its interval's lower end above 0;
- F2 − F1's log-score change is not wholly below 0.

**If F1 fails:** the result is "no prospective evidence established". The power is low, so a failure does not show that waves are unforecastable. There are no rescue variants, and no further food-level work is scored on these origins. **If a variant passes,** it becomes a candidate; adoption is the user's call.

## Build, after registration (test first; no scoring of history)

1. `bnm.food-shadow`, tested in both runner lists:
   - the two gauges and the exposure terms;
   - F1's shift and F2's rerank-then-shift;
   - identity tests: F1 keeps every within-origin order; F2 holds the origin mean before the shift; only food's December year country rows change; with both gauges at 0, F1 equals the base.
2. `bnm.food-shadow-issue`: outputs and the manifest, under bnm.ledger/recording; it refuses an origin before December 2026 and refuses to overwrite.
3. `docs/studies/food_shadow_gate.clj`: committed before any shadow output; it refuses to run until the labels are known.
4. Coverage and lag checks only: gauge availability at each December origin, exposure-share coverage across food's countries, and the learning-row count. Counts only, no scores.

## Open questions for the review

- **Q1. Learning.** Your boundary lists implementation, coverage, lag and identity checks as the only uses of history. F1 and F2 fit their coefficients on resolved rows (the priors are fixed first), as growth's shadow does. If fitting counts as a forbidden use, the alternative is to issue with the prior means as fixed coefficients, with no learning.
- **Q2. Oil.** Oil is theory-led, but it was never part of a food set. Keep it in F1, or make F1 fertiliser alone?
- **Q3. Gate (a).** Requiring the log-score lower end above 0 over three origins is strict for a level effect. The alternative is requiring (a′) plus a positive point estimate. I lean strict, matching growth's G1.
