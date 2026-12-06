# Fiscal consolidations as a forward-only shadow (step 4, item 2): DRAFT for review, not registered

Drafted 5 December 2026, after the food shadow was registered and built ("Then start the fiscal design"). Nothing below has been built, run or scored. After review, the agreed text goes into docs/CALIBRATION.md as the registration, before any code. The food shadow's machinery (bnm.food-shadow, its issue tool and gate) is reused wherever it fits.

## Why, and what it must fix

**The target.** A fiscal consolidation is the general government balance up 1.5 points of GDP or more and expenditure down a point or more in the year, once in three years (Global Macro Database; bnm.economic-events/consolidations).

**The step 2 audit of t192-rerank** (year country rows, December origins 2003-2022):
- *Rate:* 0.2378, so a constant alert at p ≥ 0.2 is almost the right rule. The base alerts on most rows (hit 0.80, false alarms 0.69). Alerts can only become informative through better ranking.
- *Ranking is weak and fails in waves:* within-origin AUC 0.572 overall, 0.490 at the three wave origins (2009, 2019, 2020) and 0.519 post-wave.
- *The level chases waves:* origin mean p against rate, r = +0.08. At the post-wave origins (2010, 2021) the log gain over climatology is −0.111: the base keeps forecasting the wave after it has passed.

**The mechanism.** Consolidation waves follow global downturns, as temporary stimulus is withdrawn (2010-11, 2021-22). Under the catalogue's rule, the country most likely to show "balance up 1.5, spending down 1" is one that has just expanded: spending's share of GDP rose and the balance fell over the previous two years, so withdrawal and the GDP rebound reverse both. A country that expanded long ago has already reversed. The base reads 12-month changes (the fiscal theory group in bnm.kind-theory). Given GMD's lag (a year's figure is out about nine months later), a 12-month change at a December origin compares the last two published years. Once the reversal has begun, it shows the reversal and no longer shows what is left of the expansion. The 24-month change measures the net expansion still in place against the year before the downturn, which is the part that has yet to reverse. Under an earlier decay variant, a trace also found the fiscal node's weight on `up` rather than on the theory group.

**The design answer.** A two-year reversal signal for ranking (S1) and, separately, a common level that tracks how much unwinding is still pending across countries (S2). Both apply on top of the issued forecast, as food's F1 and F2 do.

## What stays fixed

These are as in the food registration:
- **Base:** t192-rerank only, assuming none of 93n, 34, suj, common support or t193-1hu-floor2.
- **The shadow never feeds an issue.**
- **No historical score or specification choice** on any origin before December 2026, including pre-2003.
- **History is used only for:** implementation, coverage, publication lags, identity checks, and causal fitting of the registered coefficients on resolved learning rows. A fixed-prior fallback applies only when no fit is possible.

## Variants: one shadow, two theory-led variants

Both apply to fiscal consolidations' year country rows at the December origin, with the issued t192-rerank p as the offset. Quarter rows, aggregates and the other 12 kinds are untouched.

**Country features at origin t,** read point in time at their availability dates (GMD's annual balance and spending from data/derived/fiscal-series.tsv, as the fiscal theory group reads them; stale 30):
- *exp24:* the 24-month change in general government expenditure, % of GDP (`fiscal/expenditure_gdp`);
- *bal24:* the 24-month change in the general government balance, % of GDP (`fiscal/balance_gdp`).
- Each is standardized across the fiscal catalogue's countries observed at t (population sd); a missing value reads 0.
- *Expected signs:* + for exp24 and − for bal24. Neither sign is imposed.

**S1, ranking only.** bnm.market-rerank/rerank, unchanged, on [exp24, bal24]:
- features centred within the origin;
- augur.logit/fit with prior 1.0;
- one shift holds the origin's mean p at the base's;
- learning rows are country rows with weight 1, as in growth's G1 and food's F2.

**S2, ranking plus level.** S1, then a common log-odds shift δ_t = b · u_t:
- *u_t:* the median of the raw exp24 across the fiscal catalogue's countries observed at t, standardized over the December origins from 1980 to t at which it is observed (rolling, training-only); missing reads 0.
- *The fit, as food's F1:* causal, at each origin t, on the learning rows known at t, with the base's issued log odds as the offset. No intercept (augur.logit/fit `:intercept false`). Each origin's rows weighted to sum to one. Prior N(m, 0.25²) on the standardized scale, with m set by Q1. With no learning origin the coefficient is m.
- *Theory:* the median two-year rise in spending is the pending stimulus withdrawal. It is high just after a global downturn and falls once countries have reversed, which is where the base over-forecasts.
- So S1 − base isolates ranking, and S2 − S1 isolates the level.

**Learning rows.** Fiscal's year country rows under lb/onset-target, from the first December origin at which the base issued them, with label-known-at ≤ t.

**Not included, and why:**
- *Generic intercept recalibration:* excluded.
- *The discretionary D2 target:* its two-sided HP output gap is not point in time (bnm-7yg.12).
- *The fiscal theory group's other inputs* (debt, spread, elections, growth, external debt): already in the base, and its offset AUC (0.633) is a historical score, so reusing the set would be selection on history.
- *The 10-year spread:* covers 33 countries only.

**Disclosed.** The design is motivated by the audit's regime numbers (wave AUC 0.490, post-wave log −0.111), which are development-sample diagnostics. The 24-month window is set by the mechanism (the downturn year plus the year after), not by any score. Both variants are therefore judged only forward.

## Issue calendar and integrity

- **Issuance:** at each December origin from December 2026 through December 2028, after that January's refresh, on the issued base run.
- **Files:** `shadow/fiscal-reversal/<YYYY>-12/shadow.tsv` with base, S1 and S2 p, and `manifest.edn`, hashed and recorded in CALIBRATION before outcomes exist. The writer refuses an existing origin.
- **Resolution,** under lb/label-known-at with fiscal's catalogue (known-lag 18; window to t + 24): December 2026 resolves June 2030, December 2027 June 2031, December 2028 June 2032. The gate refuses until the labels are known; interim results are descriptive only.

## Evaluation and gate

**Signs and measures** are as in the food registration:
- log score and Brier;
- within-origin AUC (pooled by pairs) and pooled AUC;
- each origin's mean p against its rate;
- the 4:1 alert table at p ≥ 0.2;
- all split into wave, post-wave and calm origins: a wave origin's rate is at least 1.5 × 0.2378 = 0.3567, fiscal's 2003-2022 rate on the audit's rows.
- An empty cell is reported as "not applicable", with no claim of evidence, and counts as neither a pass nor a failure. The pooled gate still applies.
- Inference: a country-block bootstrap, 2000 draws, seed 1, the same draw across origins; 90% intervals conditional on the three origins.

**S1 passes only if all of these hold** (the ranking gate, as growth's G1):
- (a) the pooled within-origin AUC change has its lower end above 0;
- (a′) the AUC change is above 0 in at least two of the three origins;
- (b) the log-score change is not wholly below 0;
- (c) the alert-cost change is not wholly below 0;
- (d) the false-alarm rate does not rise (point estimate ≥ 0).

**S2 passes only if all of these hold** (the level gate, as food's F1, on S2 − S1):
- S1 passes;
- S2 − S1's pooled log-score change has its lower end above 0, and is above 0 in at least two of the three origins;
- S2's within-origin AUC equals S1's at every origin (an identity check);
- S2 against the base meets (c), and (d) on calm origins (not applicable without one).

**If S1 fails:** "no prospective evidence established". The gate is not relaxed and there are no rescue variants. **If a variant passes,** it becomes a candidate; adoption is the user's call.

## Build, after registration (test first)

1. `bnm.fiscal-shadow`, reusing bnm.food-shadow's level fit, gate machinery and issue writer (generalized rather than copied where possible), with tests in both runner lists:
   - the 24-month reads at availability, the cross-country standardization and the median u_t;
   - S1 holds the origin's mean; S2 keeps S1's order with one common shift; S2's fit has one coefficient and no intercept, and is unchanged by duplicating an origin's rows; only fiscal's December year country rows change.
2. `bnm.fiscal-shadow-issue` and `docs/studies/fiscal_shadow_gate.clj`: committed before any output; manifest hashing, overwrite refusal and the label refusal tested.
3. A coverage script that prints counts only: exp24 and bal24 coverage across the fiscal countries at each December, u_t's availability, the fiscal series' publication lag at the last origin, and the learning-row count.

## Open questions for the review

- **Q1. S2's prior mean.** The theory sign is positive, but unlike food's pass-through there is no literature value to borrow. Options: m = 0, letting the causal fit find the sign (my lean), or a positive m such as +0.10 with the sign stated.
- **Q2. The level input.** The median of exp24 (robust to a few extreme countries; my lean), or the mean?
- **Q3. One reversal feature or two?** bal24 and exp24 overlap, since the balance moves with spending. Keeping both lets revenue-side movements count; dropping bal24 makes S1 a single-input rerank. My lean: keep both, as the target uses both.
