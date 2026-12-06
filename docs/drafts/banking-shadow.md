# Banking crises' commodity exposure as a forward-only shadow (step 4, item 3): DRAFT for review, not registered

Drafted 5 December 2026, after the fiscal shadow was registered and built ("Banking commodity exposure can follow after it is registered and built"). Nothing below has been built, run or scored. After review, the agreed text goes into docs/CALIBRATION.md as the registration, before any code. The machinery is bnm.forward-shadow's, as for food and fiscal.

## Target, stated first

- **The base's banking target, unchanged:** banking_crisis as t192-rerank issues and scores it, meaning Laeven-Valencia systemic onsets in the run's catalogue (known-lag 18, 130 units), at risk as published, on the year window (t, t + 24].
- **No spans.** The shadow does not assume bnm-suj (`--banking-spans`): rows, labels and learning rows are the base's. If suj is adopted later, this shadow is still judged on the target it was issued against, recorded in each manifest's base command.

## Why, and what it must fix

**bnm-g5t.29.** Banking crises change type with the global driver: credit booms around 2008, commodity busts in 2014-16. The 2015-22 onsets (Angola, Azerbaijan, Congo, Ghana, Equatorial Guinea, Kazakhstan, Chad, Tajikistan, Ukraine, Moldova, Lebanon) are mostly commodity exporters outside the credit-data panel. Combinations weighted on the 2003-14 record miss them.

**The step 2 audit of t192-rerank:**
- rate 0.0315 (82 onsets over 2600 rows);
- within-origin AUC 0.736 overall, but 0.578 at the post-wave origins (2008, 2014);
- p/rate 1.34;
- it never alerts at p ≥ 0.2 (hit 0, false alarms 0).

**The mechanism (Eberhardt & Presbitero 2021).** Where the primary sector is large, commodity price *volatility*, not credit growth, predicts banking crises. It works through borrowers' incomes, the public finances and the currency. The country's commodity terms of trade (IMF PCTOT, weighted by net commodity exports to GDP) carries that exposure by construction: a country with few commodity exports has an almost flat index, and a large exporter's index swings with its prices. So the volatility of that index is exposure times price volatility, country by country, without a separate dependence share.

**Distinct from what failed.** The shadow uses no bank-health encoding (NPLs, capital, liquidity; t126), no aftermath reading (t129), no boom/bust split of the terms-of-trade level (t128), no credit, and no spans.

## What stays fixed

As in the food and fiscal registrations:
- base t192-rerank only;
- the shadow never feeds an issue;
- no historical score or specification choice on any origin before December 2026, including pre-2003;
- history is used only for implementation, coverage, lags, identity checks and causal fitting.

## Variants: one shadow, two theory-led variants (both ranking, the origin's mean held)

Both re-rank banking's year country rows at the December origin with bnm.market-rerank/rerank, unchanged: the issued t192-rerank p as offset, features centred within the origin, prior 1.0, and one shift holding the origin's mean p. Learning rows are country rows with weight 1.

**Country feature at origin t:**
- *vol24:* the population sd of the monthly changes in log commodity terms of trade (`trade/commodity_tot`, stored in logs) over the 24 months to the latest month available at t. At least 18 of the 24 changes must be present, else missing. Stale 9, as the base reads the series.
- It is standardized across the banking catalogue's countries observed at t; a missing value reads 0.
- *Expected sign:* +. Not imposed.

**World gauge at origin t (B2 only):**
- *bust24:* minus the 24-month change in the log IMF all-commodities index (`commodities/all_index`, FRED PALLFNFINDEXM, stale 3), so a fall reads positive.
- It is standardized over the December origins from 1980 to t at which it is observed (rolling); missing reads 0.

**The variants:**
- **B1, exposure volatility:** [vol24].
- **B2, conditioned on the global driver:** [vol24, vol24 × bust24], with the product of the standardized values. A world bust is common to an origin, so its own effect is removed by the centring and the mean hold. The product lets exposure volatility matter more when world commodity prices are falling, which is g5t.29's "type changes with the global driver".

**Disclosed.**
- E&P's two signals entered the lattice before, inside t92's nine-signal coverage group: `:tot-vol12`, 12-month volatility, and `:tot12-x-exporter`. That group carried no weight until late entry, and with late entry it was neutral (t93-entry-cov, within 0.00002). That is a historical score of a related signal in a different use: one group inside the averaging, a 12-month window, mixed with eight other signals.
- The 24-month window matches the year node's window and is not chosen on any score. B2's form follows growth's G2.
- Both variants are judged only forward.

**Learning rows.** Banking's year country rows under lb/onset-target, from the first December origin at which the base issued them, with label-known-at ≤ t.

## Issue calendar and integrity

- Issued at each December origin from December 2026 through December 2028, after that January's refresh, on the issued base run.
- Files go to `shadow/banking-commodity/<YYYY>-12/` (shadow.tsv with base, B1 and B2; manifest.edn), hashed and recorded before outcomes exist. The writer refuses an existing origin.
- **Resolution:** under lb/label-known-at with banking's catalogue (known-lag 18), December 2026 resolves June 2030, December 2027 June 2031, December 2028 June 2032.
  - A determination also needs the catalogue to hold an edition covering the window's years. If none does, the gate waits; the calendar alone never advances it.
- Interim results are descriptive only.

## Evaluation and gate

**Measures** are as in the food and fiscal registrations:
- log score and Brier;
- within-origin and pooled AUC;
- origin mean p against the rate;
- the 4:1 alert table;
- all split into wave, post-wave and calm. A wave origin's rate is at least 1.5 × 0.0315 = 0.0473. Empty cells are "not applicable", and the pooled gate still applies.

**Inference:** a country-block bootstrap, 2000 draws, seed 1, the same draw across origins; 90% intervals conditional on the three origins.

**B1 passes only if all of these hold** (as growth's G1):
- (a) the pooled within-origin AUC change has its lower end above 0;
- (a′) the AUC change is above 0 in at least two of the three origins;
- (b) the log-score change is not wholly below 0;
- (c) the alert-cost change is not wholly below 0;
- (d) the false-alarm rate does not rise (point estimate ≥ 0).

**B2 passes only if all of these hold:** B1 passes; B2 meets (a)-(d) against the base; and B2 − B1's pooled within-origin AUC change has its lower end above 0.

**If B1 fails:** "no prospective evidence established". There are no rescue variants. **If a variant passes,** it becomes a candidate; adoption is the user's call.

**Power, stated now.** At the audit's rate, three origins of about 130 countries give roughly a dozen onsets. An interval excluding 0 on within-origin AUC needs a large effect. A failure is expected to be the common outcome and shows little.

**(d) and a base that never alerts.** The base issues almost no p ≥ 0.2, so its false-alarm rate is near 0. A re-rank that lifts a few exporters above 0.2 fails (d) even if it catches crises. As growth's registration noted, this is what (d) asks for. It is recorded here so that a failure on (d) is not read as a surprise (see Q2).

## Build, after registration (test first)

1. `bnm.banking-shadow` on bnm.forward-shadow, with tests in both runner lists:
   - vol24's window, its 18-of-24 rule and its standardization;
   - bust24's sign and rolling standardization;
   - B2 equals B1 when the gauge reads nothing;
   - both hold the origin's mean;
   - only banking's December year country rows change;
   - the rows are the base's, with no span applied.
2. The issue tool and `docs/studies/banking_shadow_gate.clj` (manifest hashing, overwrite refusal and the label refusal tested), committed before any output.
3. A coverage script that prints counts only: vol24's coverage across the 130 units by December, bust24's availability, both series' lags at the last origin, and the learning rows.

## Open questions for the review

- **Q1. Exposure.** Rely on the index's own net-export weighting (my lean, since it is exposure by construction), or multiply vol24 by an explicit primary-export share (fuel plus ores and metals, WDI), as E&P's interaction does?
- **Q2. Check (d).** Keep it as written, knowing a base that never alerts makes it strict, or judge (d) on calm origins only, as food's level gate does? My lean: keep it, as for growth. The alternative changes a rule shared with growth's registered gate.
- **Q3. Power.** With roughly a dozen onsets, is a three-origin shadow worth issuing? Or should banking's shadow run to December 2030 (five origins, resolving June 2034), at the cost of a later determination? My lean: three origins, matching food, fiscal and growth, with the power statement above.
