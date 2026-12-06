# Calibration of the base (bnm-56c.15, recursive step 3 part a)

12 November 2026. Base of record t53-noclim. Rows are the issued forecasts (forecasts.tsv) whose outcome is known, by the year of the origin. "Const" is the Brier score of a constant at the period's observed rate (hindsight). "Causal" is the Brier score of the rate among the same node's rows resolved by the origin (24 months after their origin): the climatology a forecaster could have known. Scratch scripts: c15/cal.clj, c15/cap.clj and c15/w1n.clj in the session scratchpad.

## 1. The table (t53-noclim)

Country year, 2003–2022, all kinds:

| kind | n | mean p | rate | Brier | const | causal | within-origin AUC |
|---|---|---|---|---|---|---|---|
| banking crises | 2558 | 0.053 | 0.032 | 0.0317 | 0.0310 | 0.0314 | 0.63 |
| conflict onsets | 3308 | 0.082 | 0.082 | 0.0638 | 0.0752 | 0.0754 | 0.86 |
| coups | 3481 | 0.055 | 0.045 | 0.0427 | 0.0431 | 0.0437 | 0.77 |
| currency crises | 3262 | 0.038 | 0.036 | 0.0355 | 0.0346 | 0.0354 | 0.76 |
| fiscal consolidations | 2944 | 0.250 | 0.272 | 0.1971 | 0.1981 | 0.2028 | 0.55 |
| food price shocks | 2913 | 0.183 | 0.154 | 0.1560 | 0.1306 | 0.1395 | 0.54 |
| growth collapses | 3205 | 0.087 | 0.106 | 0.0990 | 0.0946 | 0.0973 | 0.53 |
| inflation crises | 3197 | 0.015 | 0.012 | 0.0120 | 0.0121 | 0.0123 | 0.80 |
| market crashes | 798 | 0.326 | 0.178 | 0.1996 | 0.1463 | 0.1605 | 0.38 |
| protest surges | 3411 | 0.040 | 0.030 | 0.0276 | 0.0296 | 0.0297 | 0.84 |
| sovereign defaults | 3217 | 0.035 | 0.031 | 0.0307 | 0.0304 | 0.0306 | 0.64 |
| violence surges | 3387 | 0.119 | 0.080 | 0.0709 | 0.0736 | 0.0792 | 0.75 |
| war onsets | 3402 | 0.034 | 0.025 | 0.0231 | 0.0244 | 0.0246 | 0.88 |

The worst kinds at every level:

| kind | node | period | n | mean p | rate | Brier | const | causal |
|---|---|---|---|---|---|---|---|---|
| market crashes | year country | 1980-2002 | 529 | 0.259 | 0.312 | 0.2395 | 0.2146 | 0.2209 |
| market crashes | year country | 2003-2022 | 798 | 0.326 | 0.178 | 0.1996 | 0.1463 | 0.1605 |
| market crashes | year subregion | 2003-2022 | 246 | 0.436 | 0.260 | 0.2272 | 0.1925 | 0.2098 |
| market crashes | year region | 2003-2022 | 96 | 0.534 | 0.406 | 0.2334 | 0.2412 | 0.2475 |
| market crashes | year world | 2003-2022 | 20 | 0.894 | 0.900 | 0.0926 | 0.0900 | 0.0916 |
| market crashes | quarter-lead country | 2003-2022 | 3077 | 0.118 | 0.072 | 0.0740 | 0.0672 | 0.0700 |
| food price shocks | year country | 2003-2022 | 2913 | 0.183 | 0.154 | 0.1560 | 0.1306 | 0.1395 |
| food price shocks | year subregion | 2003-2022 | 399 | 0.438 | 0.449 | 0.2413 | 0.2474 | 0.2598 |
| food price shocks | quarter-lead country | 2003-2022 | 11174 | 0.088 | 0.062 | 0.0803 | 0.0583 | 0.0600 |
| growth collapses | year country | 1980-2002 | 3569 | 0.103 | 0.063 | 0.0632 | 0.0593 | 0.0595 |
| growth collapses | year country | 2003-2022 | 3205 | 0.087 | 0.106 | 0.0990 | 0.0946 | 0.0973 |
| growth collapses | year subregion | 2003-2022 | 398 | 0.285 | 0.317 | 0.2216 | 0.2164 | 0.2295 |
| growth collapses | quarter-lead country | 2003-2022 | 12152 | 0.030 | 0.042 | 0.0423 | 0.0401 | 0.0405 |
| banking crises | year country | 1980-2002 | 2863 | 0.070 | 0.085 | 0.0820 | 0.0780 | 0.0797 |
| banking crises | year country | 2003-2022 | 2558 | 0.053 | 0.032 | 0.0317 | 0.0310 | 0.0314 |
| banking crises | year subregion | 2003-2022 | 380 | 0.143 | 0.108 | 0.0983 | 0.0963 | 0.0979 |
| banking crises | year region | 2003-2022 | 100 | 0.403 | 0.270 | 0.1833 | 0.1971 | 0.2021 |
| banking crises | quarter-lead country | 2003-2022 | 10128 | 0.022 | 0.012 | 0.0128 | 0.0120 | 0.0121 |
| sovereign defaults | year country | 2003-2022 | 3217 | 0.035 | 0.031 | 0.0307 | 0.0304 | 0.0306 |
| currency crises | year country | 2003-2022 | 3262 | 0.038 | 0.036 | 0.0355 | 0.0346 | 0.0354 |

Reliability by decile of p, country year 2003–2022 (mean p / rate):
- market crashes: 0.14/0.20, 0.18/0.19, 0.21/0.31, 0.26/0.23, 0.30/0.26, 0.34/0.20, 0.37/0.11, 0.42/0.09, 0.50/0.09, 0.55/0.10 (backwards);
- growth collapses: 0.04/0.16 ... 0.12/0.02, 0.17/0.05 (backwards);
- banking crises: 0.04/0.01, then 0.05/0.02-0.06 flat, 0.08/0.05 (no ranking);
- food price shocks: flat, the two top deciles are the 0.5 rows of 2003-06.

What the table says:
- Against the causal climatology the base loses only on market crashes (+0.039), food price shocks (+0.017; +0.005 on the rows after 2006), growth collapses (+0.0017) and banking crises (+0.0003); sovereign defaults and currency crises are level with it, every other kind beats it.
- The rest of "loses to a constant at the observed rate" is hindsight: the causal climatology loses to that constant too (banking 0.0314 against 0.0310). Banking, coups, wars, violence and inflation run above their 2003-22 rate because the climatology is the rate since 1870 and the year intercept barely moves (discount 0.998 a year): 2003-22 was calmer than the record before it (banking 1980-2002 rate 0.085).
- The loss is in the level over time, not in the ranking across countries. Each origin's rows set to that origin's mean p score as the base does (market crashes 0.1957, food 0.1458, growth 0.0985); each origin's rows shifted in log odds so their mean is the causal climatology score as the climatology or better (0.1641, 0.1389, 0.0974; currency crises 0.0342 against 0.0355). Growth collapses rank backwards pooled (AUC 0.34) but not within an origin (0.53): the high p came after the shocks of 2008 and 2020, the low p before them.

## 2. Where the excess comes from

Model by model, from captures of the single-kind runs that reproduce t53-noclim's forecasts.tsv and weights.tsv byte for byte (mc34-base for market crashes, c15-food-base, c15-bank-base). Country year, 2003–2022, mean p and Brier:

| | market crashes | food price shocks | banking crises |
|---|---|---|---|
| climatology offset alone | 0.281 / 0.1604 | 0.229 / 0.1524 | 0.051 / 0.0314 |
| base model (intercept + offset) | 0.310 / 0.1723 | 0.155 / 0.1549 | 0.053 / 0.0315 |
| best single model | fiscal 0.1669 | world 0.1567 .. up 0.1529 | booms 0.0309 |
| issued (the averaging) | 0.326 / 0.1996 | 0.183 / 0.1560 | 0.053 / 0.0317 |

### Market crashes: one episode counted 93 times

- The averaging issues the worst of 21 models (0.1996; every single model is between 0.1669 and 0.1977). The country node sits on the world model at 1.00 from 2009 to 2015 and on the all-inputs model at 1.00 from 2017 to 2022.
- The world model is the intercept and one gauge, world3 (the world's onsets over three years). world3 is the same at every country at an origin (sd 0.000 across places from 2002): a pure time series. Its coefficient went -0.21 (2008) to -0.44 (2009) to -0.58 (2010), when the December 2006 and 2007 rows resolved: 93 rows at rate 0.96 issued while world3 read -1.51 (calm). One calm-before-the-crash episode was learned as 93 observations. When world3 fell back to -0.5 to -1.3 (2013-15) the world model read 0.48, 0.53, 0.56 against rates 0.04, 0.09, 0.05.
- The same 93 rows gave the world model about 34 nats over the others (log(0.41/0.28) per row): the averaging's posterior took it to weight 1.00 and held it there for seven years. That is the weight lock of LOOP-AUDIT 6 and 7, and this is where it comes from.
- The intercept and the climatology both took the episode: the climatology rose from 0.251 (2008) to 0.315 (2010), and the base model's intercept from -0.02 to +0.34. The base model read 0.39 in 2010-11 (rates 0.23, 0.03).
- In isolation (market crashes alone, relations off), counting each origin once:
  - c15-mc-temper, averaging tempered to power 1/47 (`:weighting {:rule :temper :power 0.0213}`): country year Brier 0.1996 -> 0.1707 (2003-22), 0.2395 -> 0.2208 (1980-2002); weights no longer lock (at most 0.17).
  - c15-mc-w1n, each period's learning rows weighted 1/n (coefficients and evidence, a diagnostic only, it throws away the cross-section): 0.1645 and 0.2195, against the causal climatology's 0.1605 and 0.2209.
  So about three quarters of the loss to climatology is the weights and nearly all of it is the per-row counting of a shock common to the countries. What is left of the excess mean p (0.30 against 0.18) is the climatology, the rate since the 1960s, above the 2003-22 rate.

### Food price shocks: the uninformed start and the double count

- 612 of the 2913 rows (2003-06) are issued at 0.5: the node has nothing resolved until 2007 (bnm-56c.26). They cost 0.25 each against a rate of 0.10-0.42, and they are all of food's excess mean p. On the rows from 2007 the base runs below its outcomes (0.099 against 0.140; Brier 0.1311, climatology 0.1264).
- At 2007 the offset becomes the node's own rate (-1.78) and every model's intercept, learned at offset 0 from the first rows, is -1.76: p 0.028 against a rate of 0.31 (bnm-56c.27's double count). The base intercept is still -0.94 in 2022.
- The 2010-11 overshoot (all-inputs model at 0.97-1.00, p 0.23, 0.33 against 0.11, 0.05) and 2020-21 (rate 0.50, p 0.05) are the common shock again.

### Growth collapses and banking crises

- Growth collapses: the loss is the level over time. Low p before 2008 and 2020 (0.05-0.07 against rates 0.20-0.56), high after 2008 (0.13-0.15 against 0.04-0.05), while the node is locked on the all-inputs model (2007-10) and the exposure model (1.00 in 2011-14). Within an origin the ranking is near chance (0.53). Growth collapses alone with the averaging tempered to power 1/165 (c15-gc-temper): country year Brier 0.0990 -> 0.0962 (2003-22, now ahead of the causal climatology's 0.0973) and 0.0632 -> 0.0613 (1980-2002).
- Banking crises: every model is within 0.003 of the climatology (0.051); the intercept moves less than 0.1 in 25 years. The excess is the 1870-2002 rate against a calm 2003-22, with one global shock in 2006-07 (rates 0.17, 0.15). Nothing causal removes it: the causal climatology loses to the in-sample constant by the same amount.

### What did not move it

- `:clim-learn :current` alone (t53): market crashes 0.1894, food 0.1610 (2010-11 at 0.30 and 0.44), every other kind within 0.002.
- An online recalibration (tools/bnm/recalibrate_online.clj, T8b's settings, on t53-noclim, origins 2003-20): financial and social pooled Brier -0.00044 [-0.00071, -0.00013], all kinds +0.00035 [-0.00132, +0.00294]; banking crises +0.0005 [+0.0000, +0.0011] (worse), food +0.0153 [+0.0002, +0.0418] (worse), market crashes -0.022 [-0.061, +0.019], growth collapses -0.0027 [-0.0043, -0.0010]. A monotone map learned on resolved rows cannot follow an error that changes sign with each common shock.

## 3. Classification (PLAN principle 9)

| cause | kinds | size (country year Brier, 2003-22) | verdict |
|---|---|---|---|
| A period's rows counted as independent evidence in the averaging: one common shock at n places moves the weights n times (the weight lock of LOOP-AUDIT 6, 7) | market crashes, growth collapses, food | market crashes 0.1996 -> 0.1707 tempered to 1/n; growth 0.0990 -> 0.0962 | implementation bug (reclassed 12 November 2026, was sequencing: step 5): the averaging counted one origin's evidence once per place. Fix: `:weighting {:rule :temper :power :per-place}` (section 6); the frailty's per-origin shock (step 3b) replaces it later as the principled version |
| Time-common terms (intercept, world3, parent states) learned from n rows per origin: a slope from one episode | market crashes (world3 -0.21 -> -0.58 off 2006-07), growth collapses, food 2010-11 | market crashes 0.1707 -> 0.1645 with each period counted once | sequencing: step 3. This is what the frailty's per-origin common shock is for, so here the frailty is the fix, not something that would hide a calibration error |
| Year node issues 0.5 before its first resolved outcome | food 2003-06 (612 rows) | all of food's excess mean p | implementation bug bnm-56c.26, fixed behind `--clim-prior kinds` |
| Offset and intercept both take a change of climatology | food 2007 (p 0.03, rate 0.31), market crashes 2009-11 | | implementation bug bnm-56c.27, fixed behind `:clim-learn :current` |
| Climatology is the rate since the first outcome; 2003-22 was calmer | banking, coups, wars, violence, inflation, currency | causal climatology loses to the in-sample constant by as much as the base (banking 0.0314 vs 0.0310) | not a bug and not causal-fixable: hindsight. A faster level would chase the shocks (recalibration with discounts 0.9-1.0 loses on banking) |
| A monotone recalibration | all | pooled -0.0004 Brier, banking and food worse | not the fix: the error changes sign with each shock |

No new implementation bug was found at the time; the first row has since been reclassed as one (section 6). The two that bear on calibration have their fixes and tests already (lattice_test bnm-56c-27-a-change-of-climatology-decays, bnm-56c-26-a-node-with-nothing-resolved-reads-the-prior-rate; world_run_test bnm-56c-26-the-prior-rate-is-the-other-kinds'); they had not been scored together on the bnm-56c.33 base.

## 4. Candidate t55-cand: the two fixes together

t53-noclim's command plus `--clim-prior kinds` and `:clim-learn :current` (data/runs/t55-cand/README.txt; scores data/runs/logs/score-t55-cand-*.txt). Year Brier against t53-noclim (+ = better, 90% intervals):

| fold | all kinds | food | market crashes | growth | violence |
|---|---|---|---|---|---|
| 2003-06 | +0.0093 [+0.0060, +0.0128] | +0.087 | +0.036 | +0.003 | -0.002 |
| 2007-09 | +0.0055 [-0.0044, +0.0108] | -0.002 | +0.095 | -0.012 | -0.004 |
| 2010-12 | -0.0043 [-0.0059, -0.0026] LOSS | -0.048 | -0.000 | +0.004 | -0.004 |
| 2013-19 | -0.0024 [-0.0054, +0.0003] | -0.014 | -0.013 | +0.002 | -0.004 |
| 2020-22 | +0.0039 [+0.0002, +0.0075] | +0.062 | -0.010 | +0.000 | -0.000 |
| pooled | +0.0012 [-0.0013, +0.0038] | +0.013 | +0.009 | +0.000 | -0.003 |

Quarter-lead pooled +0.0006 [-0.0001, +0.0015].

Calibration after, country year 2003-22, mean p (rate) base -> candidate, Brier base -> candidate: food 0.183 -> 0.210 (0.154), 0.1560 -> 0.1431; market crashes 0.326 -> 0.345 (0.178), 0.1996 -> 0.1909; banking 0.053 -> 0.055 (0.032), 0.0317 -> 0.0320; growth 0.087 -> 0.081 (0.106), 0.0990 -> 0.0989; violence 0.119 -> 0.139 (0.080), 0.0709 -> 0.0739; currency 0.038 -> 0.065 (0.036); protest 0.040 -> 0.055 (0.030); inflation 0.015 -> 0.025 (0.012). Every other kind within 0.003 of mean p.

Where the 2010-12 loss comes from:
- Food, -0.048: 2010 and 2011 issue 0.29 and 0.44 against rates 0.11 and 0.05 (t53 with `:clim-learn` alone issues the same 0.30 and 0.44). The node moves to the all-inputs model (0.96 in 2011) after the 2007-08 rows resolve: the common shock of section 2. Without the double count the base no longer sits low enough to hide it.
- Violence -0.004, protest -0.003: the level is higher by 0.02-0.04 from the 1980s on (violence 2000-04 mean p 0.163 base, 0.181 with `:clim-learn`, 0.193 with both). All three runs sit on the all-inputs model at 1.00 from 1995 to 2015, so the gap is that model's intercept path set when the node started (1979-81 at the other kinds' rate instead of 0.5), carried forward at discount 0.998: LOOP-AUDIT 7's initial-condition sensitivity. Not decomposed term by term here. In declining-rate kinds the double count of bnm-56c.27 moved the level down with the climatology twice, which happened to track the decline; removing it raises those kinds' mean p.
- Market crashes swing +0.095 (2007-09) and -0.013, -0.010 later: the same weight-lock path variance LOOP-AUDIT 7 found, not evidence either way.

Verdict: the fixes do what they say (food 2003-06 +0.087, food 2003-22 Brier 0.1560 -> 0.1431), the candidate fails the fold rule in 2010-12, and the loss traces to the common-shock counting (sequencing) and the locked all-inputs intercept (sequencing), not to the fixes. Not adopted; rescore after step 3/5.

## 5. What this means for step 3

The frailty is the right place for most of the miscalibration rather than a risk of absorbing it: the excess on the worst kinds is a shared shock counted once per country. Two things should land with or before it:
- the averaging's evidence counted once per origin (per-node tempering 1/places, or the frailty's marginal likelihood), otherwise the frailty's own gains will be locked in or out by single episodes;
- the frailty's variance estimated with the climatology and intercept not double counting (`:clim-learn :current`), since its common shock and a drifting intercept are otherwise the same quantity.
The level left after that (a since-1870 climatology above the calm 2003-22) is not a calibration error a causal model can remove.

## 6. The averaging tempered per origin: t56-temper-only and t56-cand

The first row of section 3 is an implementation bug: the averaging counted one origin's evidence once per place. Its fix (a50a0b1) is `:weighting {:rule :temper :power :per-place}` (or under `:weighting-at`): each period the node's averaging is tempered to the number of origins among the rows it learns over their number, so one origin's rows at n places weigh as one row (power 1/n when one origin resolves, 2/n when two do; 1 at one place). Off by default; the ledger's issue is unchanged. Test: lattice_test averaging-tempered-per-place (the power is 1/n and 2/n exactly, one place is the posterior, at 40 places with a common input the top weight goes from 0.997 untempered to 0.50 against 0.52 at one place, bad powers refused). The frailty's per-origin shock (step 3b) replaces it later as the principled version.

Runs (data/runs/t56-*/README.txt): t56-temper-only is the ledger's t53-noclim command plus the temper; t56-cand adds `:clim-learn :current`. Scores: data/runs/logs/score-t56-*.txt.

Year Brier against t53-noclim (+ = better, 90% intervals):

| fold | t56-temper-only | t56-cand |
|---|---|---|
| 2003-06 | +0.00236 [+0.00105, +0.00373] | +0.00223 [+0.00091, +0.00356] |
| 2007-09 | -0.00052 [-0.00353, +0.00169] | +0.00006 [-0.00556, +0.00353] |
| 2010-12 | -0.00005 [-0.00186, +0.00217] | -0.00467 [-0.00657, -0.00216] LOSS |
| 2013-19 | +0.00428 [+0.00107, +0.00760] | +0.00319 [+0.00015, +0.00638] |
| 2020-22 | +0.00050 [-0.00184, +0.00344] | +0.00238 [-0.00089, +0.00556] |
| pooled 2003-22 | +0.00231 [+0.00069, +0.00404] GAIN | +0.00140 [-0.00053, +0.00325] |
| pooled log | +0.00380 [-0.00070, +0.00791] | +0.00088 [-0.00554, +0.00680] |

Pooled by kind (Brier; log where its interval excludes 0): market crashes +0.0261 [+0.0086, +0.0486] and +0.0248 [+0.0079, +0.0472]; growth collapses +0.0027 [+0.0016, +0.0040] and +0.0030 [+0.0018, +0.0043]; food +0.0040 [-0.0008, +0.0114] and -0.0032 [-0.0131, +0.0069]; conflict onsets -0.0015 [-0.0037, +0.0005] (log -0.0089 [-0.0154, -0.0018]) and -0.0026 [-0.0054, -0.0000]; inflation -0.0002 [-0.0003, +0.0000] (log -0.0060) and -0.0003 [-0.0005, -0.0001]; war onsets log -0.0051 and -0.0066; every other kind within its interval of 0.

Calibration, country year 2003-22, mean p (rate), Brier, t53-noclim -> temper-only -> cand:

| kind | rate | mean p | Brier |
|---|---|---|---|
| market crashes | 0.178 | 0.326 -> 0.313 -> 0.322 | 0.1996 -> 0.1736 -> 0.1748 |
| food price shocks | 0.154 | 0.183 -> 0.175 -> 0.252 | 0.1560 -> 0.1521 -> 0.1592 |
| growth collapses | 0.106 | 0.087 -> 0.075 -> 0.076 | 0.0990 -> 0.0963 -> 0.0960 |
| banking crises | 0.032 | 0.053 -> 0.058 -> 0.056 | 0.0317 -> 0.0316 -> 0.0316 |
| violence surges | 0.080 | 0.119 -> 0.104 -> 0.121 | 0.0709 -> 0.0713 -> 0.0724 |
| currency crises | 0.036 | 0.038 -> 0.062 -> 0.074 | 0.0355 -> 0.0353 -> 0.0360 |

1980-2002: market crashes 0.2395 -> 0.2203 -> 0.2199, growth 0.0632 -> 0.0610 -> 0.0608, banking 0.0820 -> 0.0800 -> 0.0799. The temper alone reproduces the single-kind probes of section 2 (market crashes 0.1707 at a fixed 1/47, growth 0.0962 at 1/165).

Where the losses come from (score-t56-by-year.txt, score-t56-within-auc.txt, the weights.tsv files):
- Market crashes 2010-12 (-0.028 in both runs, the kind's only losing fold): t53-noclim's lock on the world model (1.00 from 2009 to 2015) issued 0.14-0.19 in 2009-11 against rates 0.14, 0.23, 0.03, then 0.48-0.56 in 2013-15 against 0.04-0.09. Tempered, no weight passes 0.15 and the node issues 0.33-0.35 throughout. The lock's luck in 2009-11 is the price of removing its cost in 2013-15 (+0.055 in 2013-19); what is left of the 0.33 level is the world model's coefficients learned from the one 2006-07 episode at every place (section 3's second row, step 3), which the temper does not touch.
- Conflict onsets, war, inflation, coups (log score; Brier within its interval for temper-only): with the evidence counted once per origin and forgetting at 0.995 a period, the weights barely leave their prior in a century: at conflict onsets the all-inputs model is at 0.23-0.32 and 18 others share the rest, where t53-noclim sat on it or on history at 1.00. Ranking within an origin is not what is lost (conflict AUC 0.857 -> 0.872, war 0.879 -> 0.883, inflation 0.802 -> 0.806): the blend of nearly equal weights is less sharp and its level sits above the rate (inflation mean p 0.015 -> 0.023 against 0.012, coups 0.055 -> 0.073 against 0.045). That is the power, not the code: 1/places is right where what separates the models is the same at every place (world3 at market crashes, growth), and throws away real evidence where it differs by place (a country's own history and politics). The count that fits both is the effective number of independent rows per origin, n / (1 + (n - 1) rho), rho the correlation across places of the models' log-score differences at an origin; or the frailty, which takes the common part out of the rows before the averaging sees them.
- t56-cand's 2010-12 LOSS adds food -0.035 to the market crashes: under `:clim-learn :current` food issues 0.33 and 0.35 in 2010-11 (rates 0.11, 0.05) and 0.20-0.27 in 2012-13 (0.01, 0.05). Without the double count its level is the climatology since 2003, high after 2006-07, plus models blended near equally that learned 2007-08 as a common shock at every place (section 4's food diagnosis, step 3); the double count had pulled the level down and hid it. The level rises in the declining kinds too (currency 0.062 -> 0.074, inflation, coups), as in t55-cand. The 2003-06 food rows still issue 0.5 here (no `--clim-prior kinds`).

No bug was found in the option or its interaction with `:clim-learn`. Verdict: t56-temper-only passes the fold rule (no fold's interval below 0) with a pooled gain, and loses log score on four well-ranked kinds through the bluntness of 1/places; t56-cand fails the fold rule in 2010-12. Neither is adopted here; adoption is the user's decision. Next: the effective-sample power, or the frailty with the temper on, scored the same way.
## 7. The frailty: t57-frailty (bnm-56c.20, bnm-3be)

t53-noclim's ledger command plus `:clim-learn :current` and `:frailty {}` (the default grid: ρ in {0, 0.5, 0.8, 0.95}, σ in {0, 0.25, 0.5, 1}, a 2-nat price on σ > 0), at 4aca271 with augur v0.22.0 (data/runs/t57-frailty/README.txt; design in docs/RECURSIVE.md step 3). A first run, t57-frailty-v1, issued rare kinds too high. Integrating over a shock of sd 1 around 0 raised the expected rate by about e^{1/2} before anything was known: food 2013-18 issued 0.16-0.24 against rates of 0.05-0.09. That was an implementation bug, fixed in 4aca271 with a test: the shift applied is the state less half its stationary variance, as in augur.hier/states. Scores below are for the fixed run. Logs: data/runs/logs/score-t57-frailty-*.txt (and -v1-).

Year nodes, Brier against t53-noclim (+ = better, 90% intervals):

| fold | t57-frailty vs t53-noclim | vs t56-cand |
|---|---|---|
| 2003-06 | +0.0025 [-0.0001, +0.0049] | +0.0002 [-0.0026, +0.0028] |
| 2007-09 | -0.0032 [-0.0052, -0.0005] LOSS | -0.0033 [-0.0051, +0.0015] |
| 2010-12 | -0.0021 [-0.0044, +0.0003] | +0.0025 [-0.0002, +0.0054] |
| 2013-19 | +0.0044 [+0.0019, +0.0071] | +0.0012 [+0.0004, +0.0021] |
| 2020-22 | +0.0040 [+0.0007, +0.0074] | +0.0016 [+0.0003, +0.0028] |
| pooled | +0.0022 [+0.0006, +0.0040] GAIN | +0.0008 [-0.0003, +0.0018] |

- Log score pooled: +0.0072 [+0.0019, +0.0133] against t53-noclim and +0.0063 [+0.0029, +0.0097] against t56-cand.
- Quarter-lead pooled: -0.00003 [-0.0009, +0.0007] against t53-noclim and -0.0007 [-0.0014, -0.0001] against t56-cand. The quarter loss is banking -0.0032 and coups -0.0020 (not traced here).
- Per kind against t53-noclim, gains: market crashes +0.030 [+0.011, +0.052], growth collapses +0.0024 [+0.0004, +0.0043], conflict onsets +0.0010 and currency crises +0.0010 (log gains). Food is -0.0019 [-0.0098, +0.0069].
- Per kind against t53-noclim, losses: sovereign defaults -0.0017 [-0.0028, -0.0009] and inflation crises -0.0002 [-0.0005, -0.0000]. Banking -0.0006 is not significant.
- The 2007-09 loss: market crashes -0.038, fiscal -0.005, sovereign defaults -0.004, banking -0.003. In 2010-12, food is -0.031.

Calibration, country year 2003-22, mean p (rate) and Brier, t53-noclim → t56-cand → t57-frailty:

| kind | t53-noclim | t56-cand | t57-frailty |
|---|---|---|---|
| market crashes | 0.326 (0.178), 0.1996 | 0.322, 0.1748 | 0.286, 0.1701 |
| food price shocks | 0.183 (0.154), 0.1560 | 0.252, 0.1592 | 0.247, 0.1580 |
| growth collapses | 0.087 (0.106), 0.0990 | 0.076, 0.0960 | 0.083, 0.0966 |
| banking crises | 0.053 (0.032), 0.0317 | 0.056, 0.0316 | 0.045, 0.0322 |
| sovereign defaults | 0.035 (0.031), 0.0307 | 0.046, 0.0308 | 0.049, 0.0324 |

- Market crashes 1980-2002: 0.2395 → 0.2305.
- Food 2020-22 (rate 0.415): 0.3716 → 0.3359 (t56) → 0.3369, mean p 0.060 → 0.114. The frailty filtered z = +2.0 for 2020-21, but only once those rows resolved, in 2022-23: from year rows it cannot reach the year itself (RECURSIVE step 3's planted 2020 test needs the fresher quarter scale, step 4).

What it does:
- **Weights.** The weights no longer lock on market crashes: the world model's weight is at most 0.85 (2014), where t53-noclim held 1.00 from 2009 to 2015.
- **The common shock.** The filtered common shock is the episode: market crashes z = +3.3 for the 2006-07 windows, growth collapses +1.5 (2007-08) and +2.9 (2018-19), food +2.0 (2020-21).
- **Grid choices.** The grid chose σ = 1 at most year country nodes. It chose ρ = 0 at market crashes and food, so their forecasts carry no shock forward; ρ = 0.8 at banking crises and sovereign defaults; ρ = 0.5 at protest (σ 0.5).

Losses traced:
- **Market crashes, 2007-09 (-0.038).** t53-noclim issued 0.29 in 2007 (a year at rate 0.96) because its averaging sat on the all-inputs model at 1.00 in 2007-08: the lock of LOOP-AUDIT 6 and 7, here on the right side. t57-frailty blends (regime and violence groups, at most 0.65) and issues 0.25. This is the lock's path variance, not lost skill: across 2003-22 market crashes gain +0.030. Not a bug.
- **Banking crises, 2007-12 (2007-09 -0.003, 2010-12 -0.002).** The frailty's persistence (ρ = 0.8, chosen by the prequential grid on banking's 1870-2002 waves) carried the calm of 2003-04 (z = -1.6) into the 2006-07 issues (0.025 against rates of 0.17 and 0.15). It then carried the 2006-07 crisis (z = +1.6) into 2009-10 (0.10 against 0.02 and 0.016). The filter, the lag and the choice all behave as specified (the prior at origin t reads only the origins resolved 24 months before). The persistence learned before 2003 did not hold through 2007-10. Not a bug: this is what a carried state costs when the waves change length.
- **Sovereign defaults (-0.0017 pooled) and inflation crises (-0.0002).** These kinds run above their rate: sovereign defaults issue 0.06-0.08 in 2003-09 against 0.01-0.02. The filtered z stays negative for twelve years straight (-0.4 to -1.3, 2003-15); banking's does the same in 2016-22 and market crashes' in 2011-17. So the 2003-22 calm is a persistent level, and neither state now carries it:
  - z is AR(1) around 0, and at a two-period lag ρ = 0.5-0.8 carries a quarter to two thirds of it;
  - the intercept, with the shock counted once per origin, now learns the level from about one observation per origin, with the year discount (0.998) set when it learned from one observation per country.
  t56-cand counts the coefficients' evidence per country, and it has none of this excess on sovereign defaults (0.0308). This is a structural gap of the scalar transient frailty, not a code bug. The fix is a persistent level component: a second state near a random walk with a small σ, or the year intercept's discount set for per-origin counting. Both are open (bnm-56c.20 notes).
- **Food 2010-12 (-0.031).** The all-inputs model still locks: 0.96 in 2011, then the patronage model 0.90-0.98 in 2012-13. The 2007-08 shock hit places in proportion to their exposure to world prices. A scalar z takes the shock's level once, but its exposure-weighted pattern is a place-varying input, so it is still counted once per place, in both the coefficients and the evidence. The fix would be a loading of the frailty on exposure (a shared random slope). Traced, not fixed: the same mechanism as above, one level further in.

Verdict: the frailty does what bnm-3be asked, with three caveats:
- It fixes the pooled score (+0.0022, a significant gain against t53-noclim, +0.0008 against t56-cand) and market crash calibration (0.1701, below the temper's 0.1707 in isolation).
- It fails the fold rule against t53-noclim in 2007-09, on market crashes' weight-lock path variance and banking crises' carried persistence.
- It leaves a persistent-level gap on sovereign defaults, and an exposure-weighted common shock on food.
Not adopted (adoption is the user's decision). The two structural follow-ups are a persistent level component and the exposure loading.

## 8. The persistent level: t58-level (bnm-56c.20.1, bnm-3be)

t57-frailty's command plus `:frailty {:level-sds [0.0 0.1 0.2]}`: a random-walk level per node beside the AR(1) transient, filtered jointly once per origin, σ_L chosen by the same prequential grid at a price of 2 nats (design: docs/RECURSIVE.md step 3c, which also derives why option (b), the intercept's discount reset for per-origin counting, is a no-op: the discount's memory does not depend on the count). At 8143b5d with augur v0.22.0 (data/runs/t58-level/README.txt). With the option off, 2026-Q4-r1 reproduces byte for byte (data/runs/logs/repro-r1-level.log). Logs: data/runs/logs/score-t58-level-*.txt; the traces below are in score-t58-level-trace.txt.

Year nodes, Brier (+ = better, 90% intervals):

| fold | t58-level vs t53-noclim | vs t57-frailty |
|---|---|---|
| 2003-06 | +0.0022 [+0.0000, +0.0044] | -0.0002 [-0.0010, +0.0005] |
| 2007-09 | -0.0029 [-0.0050, -0.0003] LOSS | +0.0003 [-0.0001, +0.0006] |
| 2010-12 | -0.0021 [-0.0045, +0.0003] | +0.0000 [-0.0003, +0.0004] |
| 2013-19 | +0.0044 [+0.0017, +0.0071] | -0.0000 [-0.0002, +0.0003] |
| 2020-22 | +0.0040 [-0.0000, +0.0083] | +0.0001 [-0.0009, +0.0009] |
| pooled | +0.0022 [+0.0006, +0.0042] GAIN | +0.0000 [-0.0002, +0.0002] |

- Log score pooled: +0.0066 [+0.0012, +0.0129] against t53-noclim, -0.0006 [-0.0015, +0.0004] against t57-frailty.
- Quarter-lead pooled: -0.00005 [-0.0009, +0.0008] against t53-noclim, -0.00002 [-0.0004, +0.0005] against t57-frailty.
- Per kind against t57-frailty: sovereign defaults -0.0005 [-0.0010, -0.0002] (log -0.0029 [-0.0057, -0.0007]); banking crises -0.0008 [-0.0017, +0.0002] (log -0.0079 [-0.0153, -0.0001]); violence surges +0.0004 [+0.0000, +0.0008]; every other kind within its interval of 0. Against t53-noclim: sovereign defaults -0.0022 [-0.0035, -0.0012] and banking -0.0014 [-0.0025, -0.0003], both worse than t57-frailty's -0.0017 and -0.0006.

Calibration, country year, mean p (rate) and Brier, t53-noclim → t57-frailty → t58-level:

| kind | 2003-22 rate | mean p | Brier |
|---|---|---|---|
| market crashes | 0.178 | 0.326 → 0.286 → 0.286 | 0.1996 → 0.1701 → 0.1702 |
| food price shocks | 0.154 | 0.183 → 0.247 → 0.247 | 0.1560 → 0.1580 → 0.1580 |
| growth collapses | 0.106 | 0.087 → 0.083 → 0.083 | 0.0990 → 0.0966 → 0.0966 |
| banking crises | 0.032 | 0.053 → 0.045 → 0.058 | 0.0317 → 0.0322 → 0.0330 |
| sovereign defaults | 0.031 | 0.035 → 0.049 → 0.050 | 0.0307 → 0.0324 → 0.0329 |
| inflation crises | 0.012 | 0.015 → 0.021 → 0.019 | 0.0120 → 0.0122 → 0.0122 |

1980-2002: banking 0.0820 → 0.0800 → 0.0834 (mean p 0.070 → 0.075 → 0.112, rate 0.085), sovereign 0.0680 → 0.0646 → 0.0646, inflation 0.0384 → 0.0373 → 0.0378; the others unchanged.

Where the level was chosen: almost everywhere at the quarter scales (the quarter country nodes at nearly every origin since 2003 for most kinds). At the year country nodes, where the table is scored, it was chosen for banking crises (68 of 150 origins, 17 since 2003), coups (70, none since 2003) and a few others; for sovereign defaults never. The planted test's mechanism works (a level carried, σ_L = 0 when none), but the real calm is not that world.

Losses traced:
- **Banking crises.** From about 1960 the year country node chose σ_L = 0.2 with the transient at ρ = 0 (all persistence moved to the level). The level followed the Bretton Woods calm down to -2.5 (1968) and the 1980s-90s wave up to +1.4 (1993-96). At a three-period information lag (24-month windows, known 12 months after) and a gain of a fraction of each origin's departure, it was at its highest when the wave ended: the issues of 1997-2004 ran from 0.18 down to 0.08 (t57-frailty: 0.10 down to 0.04) against rates of 0.06 down to 0. That is the 1980-2002 Brier 0.0800 → 0.0834 and 2003-06 -0.0035 against t57-frailty. In 2011-18, with ρ = 0, the transient no longer carries the calm (t57-frailty's ρ = 0.8 did), and the level, at -0.2 to -0.45, carries less of it: 0.08 down to 0.05 issued against t57-frailty's 0.06 down to 0.03. The filter, the lag and the choice behave as specified. This is the risk RECURSIVE step 3c named: a random walk carries a wave into the calm after it for longer than ρ = 0.8 did. Not a bug.
- **Sovereign defaults.** The year country node's filter is identical to t57-frailty's at every origin (σ_L = 0 throughout: the level never earned its 2 nats in the cumulative score from 1870). The change comes from the region level, which chose σ_L = 0.1 and carried the 1980s debt-crisis wave at +1.2 to +1.4 from 1995 to 2003, still +0.5 in 2008. The countries' forecasts read the region's through the downscaled offset (`:learn-offsets :mixture`), and issue 0.002-0.006 higher in 2000-12. Same mechanism as banking, one level up. Not a bug.
- **Why the level does not take the 2003-15 calm.** The calm followed the 1980-2002 wave. A random walk has to unwind the wave's level before it can go negative, and with the lag and its gain it reaches the calm's level only after the calm has mostly passed. Its cumulative prequential score since 1870 pays for every such lag, so at the year country node σ_L = 0 wins. The persistent component that would help moves faster than the lag (the fresher quarter scale, step 4) or is a regime state that switches (step 5), not a slow level.

Verdict: the level does nothing for what it was built for. The year nodes score the same as t57-frailty pooled (+0.00001 [-0.0002, +0.0002]) and fail the fold rule against t53-noclim in 2007-09 as t57-frailty does. Sovereign defaults (-0.0005) and banking crises (log -0.008) lose against t57-frailty through a lagged level carrying the 1980s-90s waves into the calm. No bug was found. Option (b) was not run, since as derived it changes nothing (0.998 is already the per-origin equivalent) unless it forgets every coefficient. Not adopted (adoption is the user's decision). The option stays in the code, off by default; `:level-sds` with a price is the harness if a faster level source (step 4's quarters) is fed to it.

## 9. The loading on exposure: t59-exposure (bnm-56c.20.2, bnm-3be)

Design: docs/RECURSIVE.md step 3d. The option is `:frailty {:exposure-sds [0.0 0.25 0.5]}`: a loading u_j per exposure column (at the political year nodes, trade openness and capital openness), each column standardized across the node's places at the origin. The place's shock is then z + u.e, filtered jointly once per origin and learned with the rows as augur's vector `:shared`; σ_u is chosen by the same prequential grid at 2 nats.

Building it surfaced a second count per place. At an input's first reading, augur's evidence integrated a model's coefficient uncertainty separately in every row, so a model unsure of a place-varying input was paid or rewarded for it once per place. In the planted world that was 2 to 8 nats in one origin (26 under augur v0.23.0, whose marginal did not converge there). The fix is `:evidence-at :sequential`: each row is scored given the period's rows before it. Both options are off by default, and 2026-Q4-r1 reproduces byte for byte with them off (data/runs/logs/repro-r1-exposure.log).

Runs, at 9b81890 with augur v0.23.0 (data/runs/t59-*/README.txt):
- t59-exposure: t57-frailty's command plus both options (the candidate);
- t59-slope: the slope alone;
- t59-seq: the sequential evidence alone.

Logs: data/runs/logs/score-t59-*.txt; calibration in score-t59-calibration.txt.

These runs predate augur v0.23.1 (bnm-2sf). v0.23.0's vector Laplace marginal could stop short of the mode, overstating a wide slope prior's marginal by 10 to 25 nats an origin in the planted world, so the grid chose σ_u too large. t59-slope and t59-exposure, and any run with a vector shared state, need rerunning before their numbers are read; RECURSIVE.md step 3d has the planted world's corrected numbers.

Year nodes, Brier (+ = better, 90% intervals):

| fold | t59-exposure vs t53-noclim | vs t57-frailty | t59-slope vs t57-frailty | t59-seq vs t57-frailty |
|---|---|---|---|---|
| 2003-06 | -0.0027 [-0.0110, +0.0040] | -0.0051 [-0.0112, -0.0004] LOSS | -0.0007 [-0.0026, +0.0010] | -0.0054 [-0.0101, -0.0015] LOSS |
| 2007-09 | -0.0138 [-0.0185, -0.0011] LOSS | -0.0106 [-0.0149, +0.0011] | -0.0034 [-0.0049, +0.0005] | -0.0084 [-0.0116, +0.0005] |
| 2010-12 | -0.0010 [-0.0028, +0.0008] | +0.0011 [-0.0021, +0.0045] | +0.0006 [+0.0002, +0.0009] | -0.0000 [-0.0030, +0.0032] |
| 2013-19 | +0.0052 [+0.0024, +0.0080] | +0.0009 [-0.0007, +0.0021] | -0.0004 [-0.0008, -0.0001] LOSS | +0.0013 [-0.0001, +0.0025] |
| 2020-22 | +0.0058 [+0.0031, +0.0083] | +0.0018 [-0.0004, +0.0037] | -0.0007 [-0.0017, +0.0003] | +0.0016 [+0.0001, +0.0031] |
| pooled | +0.0010 [-0.0021, +0.0039] | -0.0012 [-0.0033, +0.0007] | -0.0006 [-0.0013, +0.0001] | -0.0011 [-0.0030, +0.0006] |

- Log pooled. t59-exposure: +0.0035 [-0.0058, +0.0125] against t53-noclim and -0.0037 [-0.0105, +0.0021] against t57-frailty. t59-slope: +0.0055 [+0.0002, +0.0111] against t53-noclim and -0.0017 [-0.0039, +0.0006] against t57-frailty. t59-seq: -0.0035 [-0.0093, +0.0016] against t57-frailty.
- Against t53-noclim, t59-slope pools +0.0016 [-0.0002, +0.0038] (t57-frailty: +0.0022) and loses 2007-09.
- Quarter-lead pooled: every run within ±0.0004 of both benches, no interval excluding 0.
- Per kind, t59-exposure against t57-frailty:
  - gains: sovereign defaults +0.0006 [+0.0002, +0.0011], banking +0.0011 [+0.0000, +0.0023], inflation log +0.0037;
  - losses: market crashes -0.016 [-0.047, +0.010] (2003-06 -0.064, 2007-09 -0.140), violence surges -0.0012 [-0.0022, -0.0002], protest -0.0014 [-0.0027, -0.0002];
  - food +0.0021 [-0.0064, +0.0123].
- Per kind, t59-slope against t57-frailty:
  - gains: growth +0.0010 [+0.0001, +0.0020], sovereign +0.0005 [+0.0001, +0.0009], inflation log +0.0035;
  - losses: market crashes -0.0066 [-0.0160, +0.0002] (2007-09 -0.046), violence log -0.0043;
  - food -0.0009 [-0.0028, +0.0007].

Calibration, country year, mean p (rate) and Brier, in the order t53-noclim → t57-frailty → t59-slope → t59-seq → t59-exposure:

| kind | span | rate | mean p | Brier |
|---|---|---|---|---|
| market crashes | 2003-22 | 0.178 | 0.326 → 0.286 → 0.276 → 0.247 → 0.241 | 0.1996 → 0.1701 → 0.1768 → 0.1827 → 0.1864 |
| market crashes | 1980-2002 | 0.312 | 0.259 → 0.234 → 0.233 → 0.237 → 0.236 | 0.2395 → 0.2305 → 0.2309 → 0.2238 → 0.2244 |
| food price shocks | 2003-22 | 0.154 | 0.183 → 0.247 → 0.239 → 0.247 → 0.245 | 0.1560 → 0.1580 → 0.1589 → 0.1572 → 0.1559 |
| food | 2010-12 | 0.060 | 0.206 → 0.296 → 0.291 → 0.241 → 0.236 | 0.0844 → 0.1158 → 0.1141 → 0.1005 → 0.0979 |
| food | 2020-22 | 0.415 | 0.060 → 0.114 → 0.095 → 0.144 → 0.151 | 0.3716 → 0.3369 → 0.3490 → 0.3190 → 0.3185 |
| growth collapses | 2003-22 | 0.106 | 0.087 → 0.083 → 0.080 → 0.085 → 0.086 | 0.0990 → 0.0966 → 0.0956 → 0.0966 → 0.0963 |
| growth collapses | 1980-2002 | 0.063 | 0.103 → 0.090 → 0.083 → 0.098 → 0.084 | 0.0632 → 0.0611 → 0.0604 → 0.0644 → 0.0606 |
| banking crises | 2003-22 | 0.032 | 0.053 → 0.045 → 0.058 → 0.045 → 0.050 | 0.0317 → 0.0322 → 0.0318 → 0.0322 → 0.0312 |
| banking crises | 1980-2002 | 0.085 | 0.070 → 0.075 → 0.058 → 0.075 → 0.060 | 0.0820 → 0.0800 → 0.0812 → 0.0801 → 0.0812 |
| sovereign defaults | 2003-22 | 0.031 | 0.035 → 0.049 → 0.046 → 0.051 → 0.048 | 0.0307 → 0.0324 → 0.0319 → 0.0322 → 0.0318 |
| inflation crises | 2003-22 | 0.012 | 0.015 → 0.021 → 0.017 → 0.023 → 0.013 | 0.0120 → 0.0122 → 0.0121 → 0.0124 → 0.0120 |

Food's averaging weights at the year country node, 2009-13 (top weights over 0.1):

| run | 2009 | 2010 | 2011 | 2012 | 2013 |
|---|---|---|---|---|---|
| t53-noclim | military 0.37 | all 0.97 | all 1.00 | world 0.97 | history 0.75 |
| t57-frailty | military 0.32 | economy 0.49, all 0.40 | all 0.96 | patronage 0.90 | patronage 0.98 |
| t59-slope | military 0.32 | economy 0.49, all 0.40 | all 0.96 | patronage 0.90 | patronage 0.98 |
| t59-seq | economy 0.31 | economy 1.00 | economy 0.94 | all 1.00 | all 1.00 |
| t59-exposure | economy 0.31 | economy 1.00 | economy 0.94 | all 1.00 | all 1.00 |

Where the slope was chosen (σ_u > 0 at the year country node, origins since 2003 out of 20):
- banking 20, conflict 19, coups 20, currency 19, growth 19, inflation 19, market crashes 20, sovereign 19, violence 20;
- food 13 of its 15 origins (its year history starts in 2007);
- fiscal 2;
- most quarter country nodes, never the world node.

The loadings are modest: |u| up to 0.9 log odds per sd of trade openness at food in 2016-19.

What it does and does not do:
- **The slope does not take food's 2007-08 shock.** Food's year country node has 15 filtered origins, the first of them the 2007-08 shock itself, filtered at σ_u = 0: the slope had earned nothing yet. Its 2008 loadings are 0.04 and 0.07. So the rows that taught the 2010-11 lock carried the scalar shock only, and t59-slope's food weights in 2009-13 are t57-frailty's to two decimals (all 0.96 in 2011). Food 2010-12 moves from 0.1158 to 0.1141. A loading that must earn its 2-nat price before the episode cannot remove that episode's count per place. That needs a longer food history (the 1870- annual catalogue at the year scale) or the price paid from a sibling kind's evidence. Not a bug.
- **The sequential evidence moves food 2010-12 (0.1158 → 0.1005) but does not stop the lock.** It moves it from all-inputs (0.96 in 2011) to the economy model (1.00 in 2010), then all-inputs again at 1.00 in 2012-13. Food 2020-22 improves (0.3369 → 0.3190; mean p 0.114 → 0.144).

Losses traced:
- **Market crashes under t59-seq and t59-exposure: 2003-06 -0.068 and -0.064, 2007-09 -0.105 and -0.140.** The year country node's weights lock on the `:down` model: 0.90-0.99 from 2003 to 2007, where t57-frailty spread them over regime and violence. It then issues 0.15 and 0.13 in 2006-07 (rate 0.96), against t57-frailty's 0.27 and 0.25. The only change is the evidence rule.
  - `:down` reads the region's and subregion's states, which are the same within a region at an origin and differ between regions.
  - Scored independently, a model's fixed coefficients cannot follow a shock that is regional rather than global.
  - Scored sequentially within the period, its uncertain coefficient on region-common inputs learns the period's regional pattern from the first rows of each region and predicts the rest. That is a regional random effect the frailty (one z per node) does not model, so it is rewarded once per country in the region: the same count per place, at the region level.
  - This is the mechanism; it was read from the weights and the inputs, not tested in a planted world.
  - The sequential rule is the correct marginal when the rows are exchangeable given the shared state. Here they are not, because a regional shock is left out. Not a code bug: the evidence is computed as specified. The fix that keeps the rule is a shared state per region inside the country node (z + z_region + u.e), or, in the slope's terms, a loading on region membership.
- **Market crashes under t59-slope: 2007-09 -0.046.** The slope candidates changed the grid's choice at the year country node. In 2001-05 it kept ρ = 0.5 with σ_u = 0.5 (filtered z -1.2 to -1.7, capital-openness loading -0.49), where t57-frailty moved to ρ = 0 from 2003. So the 2003-05 calm, tilted against open economies, was carried into the 2006-07 issues: 0.23 and 0.21 against t57-frailty's 0.27 and 0.25. This is the same mechanism as banking's carried persistence in section 7. Not a bug.
- **Food 2020-22 under t59-slope (-0.012).** In 2016-19 the node chose ρ = 0.8 and loadings of -0.7 to -0.9 on trade openness (open economies calmer). The calm and its tilt were carried, so 2019-21 issued 0.090-0.097 against t57-frailty's 0.109-0.112 at rates of 0.09-0.50. The 2020-21 shock hit regardless of openness (u near 0 once filtered). The same carried-calm mechanism; the filter and the lag behave as specified. Not a bug.
- **Violence surges and protest (-0.001).** t59-exposure loses violence -0.0012 and protest -0.0014; t59-slope loses violence log -0.0043 (Brier within its interval). Most of violence's 2003-06 -0.003 comes with the slope, chosen at all 20 year-country origins (σ_u 0.25, ρ 0.8 then 0.95). Not traced further. These kinds' shocks are not plausibly exposure-loaded, so 2 nats is too cheap a price where the slope fits noise in two correlated columns. The price is scored on the same cumulative criterion as the transient's. A higher price (or one column) is the obvious variant.

Verdict:
- The slope does what it was built for in the planted world: the exposure coefficient's information saturates with places, and the filtered loading tracks the planted one.
- On the world it does not fix food 2010-12. Food's year history starts with the very episode, so the slope never priced in before it.
- It scores slightly below t57-frailty pooled (-0.0006 [-0.0013, +0.0001]), with small calibration gains on growth, sovereign defaults and inflation.
- The sequential evidence fixes a real per-row count of coefficient uncertainty. It helps food (2010-12 0.1158 → 0.1005, 2020-22 0.3369 → 0.3190), but on the world it exposes a regional common shock, counted per country through `:down`, and locks market crashes in 2003-07.
- t59-exposure (both) fails the fold rule against t53-noclim (2007-09) and against t57-frailty (2003-06).
- No code bug was found in either option.
- Not adopted (adoption is the user's decision). Both options stay in the code, off by default.
- The structural next steps:
  - a regional shared state inside the country node, which the sequential evidence needs before it can be used;
  - a longer food history at the year scale, so the slope can price in before 2007.

## 10. The frailty from a fresh quarter scale: t60-fresh (bnm-56c.35)

The design is in docs/RECURSIVE.md step 4a. A frailty-only scale, `quarter-now`, has a window of (t, t+3] and is known 3 months plus the lag after it. Coarser nodes take their prior as κ times its state, κ chosen in the prequential grid from [0 0.5 1 1.5] (κ = 0 is the node's own prior). Runs at 63d9bda with augur v0.23.0; both ran in about 2 h 40 min:
- t60-fresh: t57-frailty's command plus `--food-outcomes monthly --fresh-frailty quarter-now` and `:frailty {:prior :finer :source :quarter-now}`;
- t60-monthly: t57-frailty's command plus `--food-outcomes monthly` alone, to isolate the scale.

The rule gave the scale to coups, food, market crashes, protest surges and violence surges. The other eight kinds keep their own prior and score exactly as t57-frailty. With the option off, 2026-Q4-r1 reproduces byte for byte (data/runs/logs/repro-r1-fresh.log). Logs:
- data/runs/logs/score-t60-*-vs-*.txt: the year folds over 13 kinds and over 12 without food, quarter-lead, and per kind with intervals;
- score-t60-*-world-vs-*.txt (bnm.world-score);
- score-t60-calibration.txt and score-t60-outliers.txt.

Food under monthly outcomes is a different target from the base's quarterly-rule catalogue. Paired against t53-noclim or t57-frailty, it scores their forecasts of the old target on the new outcomes. So the clean test of the scale is t60-fresh against t60-monthly, and the 12-kind pool leaves food out.

Year nodes, Brier (+ = better, 90% intervals):

| fold | t60-fresh vs t60-monthly | vs t57-frailty | vs t53-noclim | vs t53-noclim, no food |
|---|---|---|---|---|
| 2003-06 | +0.0000 [-0.0001, +0.0002] | -0.0007 [-0.0021, +0.0001] | +0.0017 [-0.0017, +0.0047] | +0.0027 [+0.0000, +0.0051] |
| 2007-09 | +0.0002 [+0.0000, +0.0003] | +0.0001 [-0.0006, +0.0008] | -0.0028 [-0.0049, -0.0001] LOSS | -0.0033 [-0.0055, -0.0004] LOSS |
| 2010-12 | +0.0007 [+0.0002, +0.0011] | +0.0030 [+0.0006, +0.0058] | +0.0010 [-0.0007, +0.0025] | +0.0003 [-0.0021, +0.0027] |
| 2013-19 | +0.0002 [-0.0001, +0.0005] | -0.0000 [-0.0003, +0.0002] | +0.0044 [+0.0019, +0.0070] | +0.0049 [+0.0022, +0.0077] |
| 2020-22 | -0.0014 [-0.0023, -0.0005] LOSS | -0.0016 [-0.0027, -0.0007] LOSS | +0.0024 [-0.0012, +0.0062] | +0.0014 [-0.0008, +0.0045] |
| pooled | +0.0000 [-0.0003, +0.0003] | +0.0001 [-0.0006, +0.0009] | +0.0024 [+0.0008, +0.0041] GAIN | +0.0025 [+0.0008, +0.0043] GAIN |

- Log score pooled: -0.0009 [-0.0029, +0.0009] against t60-monthly, and +0.0066 [+0.0019, +0.0116] against t53-noclim.
- Without food, against t60-monthly: -0.0001 [-0.0001, +0.0000], with 2013-19 -0.0002 [-0.0003, -0.0000].
- Quarter-lead, 2003-22: +0.0003 [+0.0001, +0.0006] against t60-monthly and +0.0006 [-0.0001, +0.0016] against t57-frailty.
- Per kind against t60-monthly, all within their intervals: food +0.0008 [-0.0038, +0.0044] (log -0.010), market crashes -0.0010 [-0.0021, +0.0000], coups +0.0002, violence +0.0002, protest -0.0000.
- t60-monthly against t57-frailty: +0.0001 [-0.0006, +0.0009]. Only food moves: 2010-12 +0.0024 GAIN, 2003-06 -0.0007.

Where κ was chosen (origins since 2000, country nodes):
- food: year κ = 1.5 at 12 of 17 origins (from 2012), quarter-lead never;
- market crashes: year never (once, in 1984), quarter-lead κ = 1.5 at 83 of 99;
- protest surges: year κ = 0.5 throughout;
- violence surges: year κ = 0.5 at 9 of 23;
- coups: never.

Calibration, country year, mean p (rate) and Brier, t53-noclim → t57-frailty → t60-monthly → t60-fresh. Food is under its own target: the base's catalogue for the first two runs, the monthly one for the last two.

| kind | span | mean p | rate | Brier |
|---|---|---|---|---|
| market crashes | 2003-22 | 0.326 → 0.286 → 0.286 → 0.288 | 0.178 | 0.1996 → 0.1701 → 0.1701 → 0.1711 |
| market crashes | 2007-09 | 0.253 → 0.257 → 0.257 → 0.258 | 0.750 | 0.4051 → 0.4428 → 0.4428 → 0.4409 |
| food | 2003-22 | 0.183 → 0.247 / 0.224 → 0.207 | 0.154 / 0.151 | 0.1560 → 0.1580 / 0.1521 → 0.1514 |
| food | 2010-12 | 0.206 → 0.296 / 0.218 → 0.191 | 0.060 / 0.058 | 0.0844 → 0.1158 / 0.0788 → 0.0701 |
| food | 2020-22 | 0.060 → 0.114 / 0.100 → 0.110 | 0.415 / 0.384 | 0.3716 → 0.3369 / 0.3160 → 0.3342 |
| coups | 2003-22 | 0.055 → 0.056 → 0.056 → 0.052 | 0.045 | 0.0427 → 0.0426 → 0.0426 → 0.0424 |
| protest | 2003-22 | 0.040 → 0.050 → 0.050 → 0.048 | 0.030 | 0.0276 → 0.0277 → 0.0277 → 0.0278 |
| violence | 2003-22 | 0.119 → 0.107 → 0.107 → 0.109 | 0.080 | 0.0709 → 0.0710 → 0.0710 → 0.0708 |

Growth collapses, banking crises, sovereign defaults and inflation crises are t57-frailty's to four decimals (score-t60-calibration.txt).

**The outlier episodes.** These are year country nodes. The year is the origin's (December), and its window is the next 24 months. Each cell is the mean p issued, with the realized rate in brackets. Food is under the base catalogue for t53-noclim and t57-frailty, and the monthly one for the t60 runs.

| episode | origin | t53-noclim | t57-frailty | t60-monthly | t60-fresh |
|---|---|---|---|---|---|
| food 2007-08 | 2006 | 0.500 (0.418) | 0.500 (0.418) | 0.233 (0.432) | 0.233 (0.432) |
| | 2007 | 0.102 (0.313) | 0.238 (0.313) | 0.242 (0.341) | 0.242 (0.341) |
| | 2008 | 0.109 (0.010) | 0.230 (0.010) | 0.200 (0.008) | 0.200 (0.008) |
| food 2020-22 | 2019 | 0.053 (0.087) | 0.112 (0.087) | 0.108 (0.107) | 0.070 (0.107) |
| | 2020 | 0.053 (0.493) | 0.109 (0.493) | 0.099 (0.458) | 0.092 (0.458) |
| | 2021 | 0.057 (0.500) | 0.109 (0.500) | 0.100 (0.475) | 0.066 (0.475) |
| | 2022 | 0.078 (0.131) | 0.132 (0.131) | 0.100 (0.118) | 0.210 (0.118) |
| market crashes 2008 | 2006 | 0.281 (0.957) | 0.269 (0.957) | 0.269 (0.957) | 0.271 (0.957) |
| | 2007 | 0.289 (0.957) | 0.252 (0.957) | 0.252 (0.957) | 0.253 (0.957) |
| | 2008 | 0.212 (0.333, n 3) | 0.254 (0.333) | 0.254 (0.333) | 0.255 (0.333) |
| | 2009 | 0.143 (0.143, n 14) | 0.277 (0.143) | 0.277 (0.143) | 0.276 (0.143) |
| growth collapses | 2007 | 0.051 (0.235) | 0.071 (0.235) | 0.071 (0.235) | 0.071 (0.235) |
| | 2008 | 0.061 (0.202) | 0.068 (0.202) | 0.068 (0.202) | 0.068 (0.202) |
| | 2009 | 0.127 (0.036) | 0.031 (0.036) | 0.031 (0.036) | 0.031 (0.036) |
| | 2019 | 0.068 (0.554) | 0.078 (0.554) | 0.078 (0.554) | 0.078 (0.554) |
| | 2020 | 0.071 (0.063) | 0.077 (0.063) | 0.077 (0.063) | 0.077 (0.063) |

No run forecasts an outlier episode. The fresh scale changes none of them for the better, and it moves food 2020-22 the wrong way.

Losses and non-gains traced:
- **Food 2020-22 (-0.0182 Brier against t60-monthly): the episode starts after the freshest information the year has.** Under the monthly rule the episode is 2022: onsets ran 3-9 a quarter through 2019-21, then 16, 31, 21 and 19 in 2022's four quarters. A food quarter is known 12 months after its origin (a 3-month window plus the 9-month publication lag), so the quarters each year origin had seen were these:

  | year origin | quarters seen through | source z | κ | issued vs t60-monthly | rate |
  |---|---|---|---|---|---|
  | Dec 2020 | Jan-Mar 2020 | +0.2 to +0.6 | 1.0 | 0.092 vs 0.099 | 0.458 |
  | Dec 2021 | Jan-Mar 2021 | -0.74 | 1.5 | 0.066 vs 0.100 | 0.475 |
  | Dec 2022 | Jan-Mar 2022 | +2.7 | 1.5 | 0.210 vs 0.100 | 0.118 |

  - At Dec 2021 the source still read the 2016-19 calm (z -0.5 to -1.1). Run forward and scaled by κ = 1.5, it moved the issue below the year's own prior.
  - At Dec 2022 the episode had been seen, but the next window (2023-24) is calmer, and many places are busy and out of risk.
  - κ = 1.5 was earned on 2012-19, when the source's calm and the year's calm went together (the 2010-12 gain, +0.0088 for food).
  - The source, the lag and the choice behave as specified, and no read is after t. A shock that begins and peaks within 12 months of publication lag cannot reach a year window that opens at the origin. Not a bug: an information limit.
- **Food 2007-08: no change.** Food's year node had no history in which κ could earn its price. Its first filtered origin is December 2006 (monthly outcomes, one more than the base catalogue's 2007; RECURSIVE step 4a traces why the history starts there). κ stays 0, tied with the node's own candidates, until 2012. The fresh scale cannot act on an episode at the start of the node's history.
- **Market crashes (-0.0010 [-0.0021, +0.0000]; 2013-19 -0.0031): through the quarters, not the year's prior.**
  - The year node never chose κ > 0 after 1984, so its prior is t57-frailty's own.
  - The year's forecasts still moved: +0.006 to +0.009 in mean p at 2013-17, where the rate was 0 to 0.04. It reads the quarter-lead's states (`:up`), and the quarter-lead took κ = 1.5 at 83 of 99 origins.
  - One origin in 1984 at κ = 1.5 also issued its rows a different `:shared` shock, which the base learned from; the year's own filtered z differs slightly from then on.
  - The averaging leaned on the world model a little more (0.88 against 0.85 in 2014).
  - The mechanism is the up read carrying a changed quarter state. It was read from the forecasts and weights, not tested in a planted world. Not a bug.
- **Market crashes 2008: the source sees the crash after most countries have crashed.** Quarter-lead country nodes:

  | quarter-lead origin | quarters seen through | source z | at risk | rate | issued (t60-monthly) |
  |---|---|---|---|---|---|
  | Dec 2007 | Jul-Sep 2007 | -0.92 | 41 | 0.93 | 0.171 |
  | Mar 2008 | Jul-Sep 2007 | -0.92 | 35 | 0.94 | 0.121 |
  | Jun 2008 | Jan-Mar 2008 | 1.28 | 20 | 0.90 | 0.168 (0.191) |
  | Sep 2008 | Jul-Sep 2008 | 4.25 | 3 | 0.33 | |

  - A quarter is known 6 months after its origin. The crash shows only in the source's Jan-Mar 2008 window (z 1.28; 2.98 by Jul-Sep).
  - At the source's ρ = 0.5, z = 1.28 run forward two periods and taken at κ = 1.5 is +0.48, less half the stationary variance 2.25 (1.125). That is below the node's calm prior, so the issue barely moves.
  - By September 2008 three countries were still at risk.
  - The year at Dec 2007 (rate 0.957) issues 0.253, as t57-frailty does.
  - The source does what it is built to do. The episode's at-risk mass is gone within the 6-month lag. Not a bug.
- **Growth collapses: unchanged by construction.** The catalogue is annual (every onset in January), so the rule gives it no fresh scale. A monthly growth-collapse catalogue (industrial production) is the prerequisite, a follow-up.
- **2007-09 against t53-noclim (-0.0028).** This is t57-frailty's fold loss, carried over unchanged (§7: the market crash lock path and banking's persistence). The fresh scale adds +0.0002 to it.

Bugs: none found in the runs. Building the option avoided the one the scoping named, the source run forward at the node's period rather than its own; a test pins that.

Verdict: the fresh scale works in the planted world. There the year's z at the first origin six months into an episode is 1.10, against -0.125 with its own prior. On the world it changes nothing pooled: +0.0000 [-0.0003, +0.0003] against t60-monthly and +0.0024 [+0.0008, +0.0041] against t53-noclim, the same as t57-frailty's +0.0022. It fails the fold rule against t60-monthly in 2020-22 (food) and, as t57-frailty does, against t53-noclim in 2007-09. It does not reach the outlier episodes:
- food's 2022 shock starts inside the CPI's publication lag;
- the 2008 crashes ran their course inside the market lag;
- growth collapses have no sub-annual catalogue.

Fresher frailty cannot reach them, because an episode's onset precedes every outcome that reveals it. What is left is information that leads onsets, not the outcomes themselves: prices, spreads and indices read at t, which the quarter gauges and the world gauges already carry, or a regime state that switches on them (step 5). Monthly food outcomes alone (t60-monthly) are neutral pooled (+0.0001 [-0.0006, +0.0009] against t57-frailty) and help food 2010-12 (Brier 0.0788 against t57-frailty's 0.1158 on the old target). Not adopted (adoption is the user's decision). The option stays in the code, off by default.

## 11. The three bugs of LEADING.md 4 fixed: t62-fixes (bnm-x6o, bnm-jnw, bnm-9fg)

docs/LEADING.md section 4 found three bugs that kept the `:up` model out of the year averaging (market crashes: weight under 0.005 since 1968; food: 0.00 in 2019-21 while it was the best-scoring model). Each is fixed behind an option, off by default, with its own test; 2026-Q4-r1 reproduces byte for byte with them off (data/runs/logs/repro-r1-fixes.log). Code at 39a8a6f, augur v0.23.0.

1. **Dead gauge (bnm-x6o), `--lag-stale true`.** The year row read WDI at `{:stale 18}`, and tertiary enrolment is published 21 months after its year, so `:tertiary5` (and protest's and violence's `[:tertiary5 :growth3]` tensions) were nil at every country and origin. With the option each slow series is read at its own lag (bnm.named/lag-stale): tertiary 33 months, the Penn World Table 60. Test: bnm-x6o-each-slow-series-is-read-at-its-own-publication-lag.
2. **Discounting before any data (bnm-jnw), `:discount-from :data`.** augur's step discounts the covariance on periods with no rows, and the lattice steps every node from 1870, so a late node met its first data at its prior times 1/δ^n (food quarter ~15x). With the option a node is not stepped until it has rows. Test: bnm-jnw-no-discount-before-a-node-s-first-data (variance 11.2 → the declared 1.0).
3. **The standardizers' cap on a constant input (bnm-9fg), `:flow-std :stable` and `--gauge-std stable`.** Two places, not one:
   - the flow standardizer's one-pass spread (rounding noise above the 1e-9 guard);
   - the gauges' standardizer (bnm.lattice-banking), where world3 is 0 at every origin before a kind's first known onset. Its spread is then the 1e-12 variance floor (sd 1e-6), so its first move lands on the cap. This, not the flow standardizer, is what put food's world3 at +5.00 at every country at Dec 2007 (LEADING.md 4.3 named the flow one).

   Both now keep Welford sums and read a spread under max(1e-9, 1e-8 |mean|) as none. Tests: bnm-9fg-a-constant-input-is-not-put-on-the-cap, bnm-9fg-a-gauge-flat-until-now-is-not-put-on-the-cap. In the replay, world3 at food Dec 2007 reads 0.00 (was +5.00).

### The stale audit

Every slow series the lattice reads, against its publication lag in data/slow/series.tsv. "Refused" is the share of country-origins in 2000-22 with a published value that the staleness refuses.

| read | stale | lag (median) | refused |
|---|---|---|---|
| year row WDI: tertiary enrolment | 18 | 21 | **100% (dead)** |
| year row WDI: urban share, infant mortality, working age, inflation, food inflation | 18 | 9 | 0-1.6% |
| quarter political economy: PWT profit rate / labour share (`--pwt-stale`) | 36 | editions 2-5 years apart | **19% / 29%** (dead 2018, 2023-24) |
| quarter political: food imports, fuel imports / exports shares | 30 | 9 | 12-14% (countries whose series stopped; age 11 months at the median read) |
| trade openness (quarter and exposure) | 30 | 9 | 3% (same) |
| every other quarter political, financial and world input | 6-30 | 0-12 | 0-1% |

- PWT is nil everywhere before mid-2016 in any case: the first vintage on disk is PWT 9.0, published 2016-06, and every earlier year is dated by it.
- Only tertiary enrolment and the PWT pair are refused by a staleness shorter than their lag, and `--lag-stale` covers both. The other refusals are series that stopped, which the staleness is there to refuse.

### Runs

Each run's command is in data/runs/t62-*/README.txt.
- **t62-fixes**: t57-frailty plus the three fixes.
- **t62-fixes-seq**: plus `:evidence-at :sequential` (LEADING.md 4.4).
- **t62-fixes-min**: t62-fixes plus `:flow-std-min-origins 10` (bnm-56c.34 at its tested value; step 7 below).

Logs: data/runs/logs/score-t62-*.txt, plus calibration, outliers, up-weights and kind-folds files.

Year nodes, Brier (+ = better, 90% intervals):

| fold | t62-fixes vs t57-frailty | vs t53-noclim | t62-fixes-seq vs t57-frailty | vs t53-noclim | t62-fixes-min vs t57-frailty | vs t53-noclim |
|---|---|---|---|---|---|---|
| 2003-06 | +0.0007 [-0.0002, +0.0015] | +0.0031 [+0.0000, +0.0061] | +0.0025 [+0.0006, +0.0045] | +0.0049 [+0.0024, +0.0080] | +0.0025 [+0.0006, +0.0048] | +0.0050 [+0.0015, +0.0084] |
| 2007-09 | +0.0022 [-0.0012, +0.0040] | -0.0010 [-0.0050, +0.0012] | +0.0009 [-0.0029, +0.0029] | -0.0023 [-0.0061, -0.0002] LOSS | +0.0001 [-0.0026, +0.0026] | -0.0031 [-0.0057, -0.0009] LOSS |
| 2010-12 | +0.0007 [-0.0018, +0.0028] | -0.0015 [-0.0043, +0.0014] | -0.0026 [-0.0059, +0.0008] | -0.0047 [-0.0070, -0.0025] LOSS | +0.0026 [-0.0008, +0.0061] | +0.0005 [-0.0024, +0.0029] |
| 2013-19 | +0.0016 [+0.0007, +0.0025] | +0.0060 [+0.0028, +0.0094] | +0.0025 [+0.0008, +0.0041] | +0.0068 [+0.0032, +0.0108] | +0.0006 [-0.0006, +0.0018] | +0.0050 [+0.0018, +0.0083] |
| 2020-22 | -0.0010 [-0.0032, +0.0007] | +0.0030 [+0.0012, +0.0046] | +0.0010 [-0.0011, +0.0026] | +0.0050 [+0.0027, +0.0072] | +0.0006 [-0.0014, +0.0020] | +0.0046 [+0.0019, +0.0070] |
| pooled | +0.0009 [-0.0001, +0.0016] | +0.0031 [+0.0013, +0.0051] GAIN | +0.0013 [-0.0001, +0.0025] | +0.0035 [+0.0013, +0.0060] GAIN | +0.0013 [+0.0003, +0.0023] GAIN | +0.0035 [+0.0016, +0.0053] GAIN |

- Log pooled, against t57-frailty: t62-fixes +0.0021 [-0.0004, +0.0041], t62-fixes-seq +0.0038 [+0.0002, +0.0072] GAIN, t62-fixes-min +0.0033 [+0.0003, +0.0062] GAIN.
- t62-fixes is the only one with no fold loss against either bench. t57-frailty itself loses 2007-09 against t53-noclim (§7).
- Per kind against t57-frailty (bnm.world-score):
  - market crashes gain in all three: +0.0140 [+0.0050, +0.0230], +0.0338 [+0.0184, +0.0498] and +0.0179 [+0.0063, +0.0291];
  - food: -0.0012 [-0.0047, +0.0010], -0.0145 [-0.0265, -0.0031] (seq, a loss) and -0.0004 [-0.0079, +0.0080];
  - small losses in protest (-0.0007 to -0.0014) and in sovereign defaults (t62-fixes -0.0001 [-0.0003, -0.0000]);
  - everything else within ±0.0004.

Calibration, country year, mean p (rate) and Brier, t53-noclim → t57-frailty → t62-fixes → t62-fixes-seq → t62-fixes-min:

| kind | span | rate | mean p | Brier |
|---|---|---|---|---|
| market crashes | 2003-22 | 0.178 | 0.326 → 0.286 → 0.259 → 0.198 → 0.235 | 0.1996 → 0.1701 → 0.1561 → **0.1363** → 0.1523 |
| market crashes | 1980-2002 | 0.312 | 0.259 → 0.234 → 0.226 → 0.215 → 0.205 | 0.2395 → 0.2305 → 0.2309 → 0.2313 → 0.2349 |
| market crashes | 2010-12 | 0.080 | 0.244 → 0.276 → 0.206 → 0.139 → 0.170 | 0.1234 → 0.1174 → 0.1001 → 0.0902 → 0.0954 |
| food | 2003-22 | 0.154 | 0.183 → 0.247 → 0.250 → 0.286 → 0.273 | 0.1560 → 0.1580 → 0.1592 → 0.1725 → 0.1584 |
| food | 2010-12 | 0.060 | 0.206 → 0.296 → 0.323 → 0.394 → 0.288 | 0.0844 → 0.1158 → 0.1238 → 0.1746 → 0.1056 |
| food | 2020-22 | 0.415 | 0.060 → 0.114 → 0.119 → 0.139 → 0.159 | 0.3716 → 0.3369 → 0.3365 → 0.3228 → 0.3176 |
| growth collapses | 2003-22 | 0.106 | 0.087 → 0.083 → 0.083 → 0.084 → 0.083 | 0.0990 → 0.0966 → 0.0966 → 0.0966 → 0.0966 |
| protest surges | 2003-22 | 0.030 | 0.040 → 0.050 → 0.047 → 0.054 → 0.050 | 0.0276 → 0.0277 → 0.0284 → 0.0292 → 0.0288 |
| violence surges | 2003-22 | 0.080 | 0.119 → 0.107 → 0.107 → 0.105 → 0.110 | 0.0709 → 0.0710 → 0.0717 → 0.0714 → 0.0706 |

Banking, sovereign, inflation, coups, conflict, war, currency and fiscal are within ±0.0005 of t57-frailty (score-t62-calibration.txt). Market crashes in 2003-22 are now below every ceiling of LEADING.md 2 under the sequential evidence (0.1363 against 0.1416-0.1546), and below t57-frailty in all three runs.

**The outlier episodes** (mean p issued at the December origin, rate in brackets):

| episode | origin | t57-frailty | t62-fixes | t62-fixes-seq | t62-fixes-min |
|---|---|---|---|---|---|
| food 2007-08 | 2006 | 0.500 (0.418) | 0.500 | 0.500 | 0.500 |
| | 2007 | 0.238 (0.313) | 0.213 | 0.213 | 0.213 |
| food 2020-22 | 2020 | 0.109 (0.493) | 0.109 | 0.140 | 0.169 |
| | 2021 | 0.109 (0.500) | 0.109 | 0.143 | 0.143 |
| market crashes 2008 | 2006 | 0.269 (0.957) | 0.269 | 0.304 | 0.273 |
| | 2007 | 0.252 (0.957) | 0.291 | 0.273 | 0.260 |
| growth collapses | 2007 | 0.071 (0.235) | 0.070 | 0.073 | 0.070 |
| | 2008 | 0.068 (0.202) | 0.067 | 0.069 | 0.067 |
| | 2019 | 0.078 (0.554) | 0.078 | 0.078 | 0.078 |

The fixes do not reach the episodes. The market-crash gain is in calm years (2010-19), where the forecasts come down toward the rate.

**The `:up` weight at the year country node** (Decembers; full table in score-t62-up-weights.txt):

| kind | years | t57-frailty | t62-fixes | t62-fixes-seq | t62-fixes-min |
|---|---|---|---|---|---|
| market crashes | 1965-67 | 0.06 | 0.05-0.07 | 0.05-0.07 | 0.00 (no flows yet) |
| market crashes | 1968-2022 | ≤ 0.004 | ≤ 0.003 | ≤ 0.005 | ≤ 0.003 |
| food | 2008-09 | 0.06, 0.04 | 0.06, 0.03 | 0.06, 0.04 | 0.06, 0.00 |
| food | 2010-22 | 0.000 | 0.000 | 0.000 | 0.000 |

The leaders: t62-fixes, market crashes all-inputs 0.33-0.99 from 2006, food patronage 0.58-0.99 from 2012; seq and min, all-inputs at 0.98-1.00 from 2005 (market crashes) and 2010-15 (food). **`:up` is still locked out.**

### Why: the losses traced (PLAN principle 9)

Traced on replays of food and market crashes with each run's exact options (the lead/replayfix.clj of LEADING.md, dumping every December's issued rows, each model's issued predictive and the year models; session scratchpad).

1. **One origin's cross-section as the flows' scale (bnm-56c.34, known).** Once bugs 2-3 are gone, `:up` still lands near the cap at the node's second informed origin:
   - food Dec 2008: mean -4.07, 32% of countries at -5;
   - market crashes Dec 1965: -3.91, 93% at the cap.

   The standardizer scales by the first informed origin's spread across countries, not a spread over time. On issued scores this costs food's `:up` 37 nats at 2008 against base. It then learns a qw2 slope from those capped rows and loses 33 more in 2012. By 2019 patronage is 59 nats ahead of `:up` on cumulative issued log score. In t57 `:up` had caught up by 2021; with the fixes its 2020-21 issues are worse (-168 and -143 against t57's -137 and -101), because its qlead slopes were learned differently. `:flow-std-min-origins 10` removes the cap: t62-fixes-min food 2010-12 gains +0.010 on t57. But it holds `:up` at 0 until the tenth informed origin (food 2017), so the group has no input and drops out (weight 0, by design).
2. **The averaging's evidence rewards hindsight, not forecasts.** This is why `:up` stays out once the caps are gone. In t57 and t62-fixes (evidence at learn time) and t62-fixes-seq (sequential at learn time), a row is scored about 27 months after issue (market crashes; 42 for food), by a state that has since learned its neighbours. On the *issued* predictive the ranking is the other way round:
   - market crashes (seq replay): `:up` leads the all-inputs model by 16-31 nats from 1980 to 2007, and by 2007 `:down` by 35 and regime and violence by 24. In 2006-07 it beats base by 8 and 10 nats per origin. Its weight is ≤ 0.005 throughout, while all-inputs holds 0.96-1.00 from 2000.
   - food (seq replay): the all-inputs model is the *worst* issued model from 2008 on, 25 nats behind base by 2008 and 207 by 2015. Its weight goes to 0.98-1.00 from 2010, and food 2010-12 issues 0.394 against a rate of 0.060: Brier 0.1746, the -0.0145 loss.

   Under the sequential rule the widest model learns each period's pattern from the period's first rows and is paid for "predicting" the rest. This is §9's mechanism, here with the 2006-08 global shock: the frailty filters no shock at food's first origins, because it has no history to choose σ from. Scoring by the issued predictive (`:evidence-at :issue`, replayed with all three fixes) gives the ranking back but not the lock. It counts each row's coefficient uncertainty separately (bug 4), so `:up`'s 2006-07 advantage shrinks to 2-4 nats, and `:up` reaches 0.12-0.28 only in 1980-95 (market crashes) and stays 0 at food. The rule that both scores at issue and counts an origin's rows jointly (the issued predictive's joint marginal per origin, with the shared shock) does not exist in augur.
3. **The forgetting is per period.** `:forget 0.995` applies at every period of every scale, so at the year node it is 0.5% a year: a half-life of 138 years. A group that falls 40 nats behind in its first informed decade cannot come back within the sample unless it out-scores the leader by more than that. This is a design reading, not a code bug, but it is what makes a lock permanent.
4. **The revived gauge costs protest surges (-0.0007 to -0.0014).** Replays of protest with and without `--lag-stale` on the same code: 0.0277 → 0.0291. The gauge reads correctly (WDI gross enrolment, 5-year change). Its tension moves the averaging to the all-inputs model five years earlier (2005-11, where history had held 0.6-0.96), which is the same evidence rule as 2. Violence: 0.0710 → 0.0713.
5. **Market crashes 2007-09 under min and seq (-0.031, -0.020 against t53-noclim).** Both lock on all-inputs from 2005 (0.99-1.00), which issues 0.26-0.30 at the 2006-07 origins (rate 0.96). Same mechanism as 2; under min, the 1964-73 decade without flows sets the path (LOOP-AUDIT 7).

Bugs found and fixed: the gauge-standardizer cap (part of bnm-9fg above). Items 1-3 are known defects with options, or design: the first is fixed by an existing option, and the second needs a new evidence rule in augur (issue time, joint per origin), too large to fold in here. It goes to the user as a decision.

### augur v0.23.1 (bnm-2sf, the Newton fix in hier/shared-marginal)

Rerun on the working tree's augur v0.23.1 (2de08aa; deps.edn not committed, the exposure-slope tests' fallout is on branch fix-2sf-fallout). Commands in data/runs/t57-v231/README.txt and data/runs/t62-fixes-v231/README.txt.

- **t57-v231 against t57-frailty:** pooled Brier +0.00000 [-0.00000, +0.00001]; every kind within ±0.00002.
  - Forecasts move materially only where Newton had not converged: food at the 2024-25 origins (|Δp| up to 0.35; unscored, but these are current forecasts), fiscal consolidation 2022-25 (quarter-lead up to 0.21), market crashes' quarter-w2 2008-09 (up to 0.09).
  - Elsewhere the moves are 1e-14 to 1e-4.
- **t62-fixes-v231:**
  - against t57-v231: pooled +0.0009 [-0.0001, +0.0016], folds +0.0007, +0.0022, +0.0006, +0.0016 [+0.0007, +0.0025], -0.0010 [-0.0032, +0.0007]; market crashes +0.0139 [+0.0049, +0.0230] GAIN, food -0.0012 [-0.0048, +0.0010], sovereign defaults -0.0001 [-0.0003, -0.0000];
  - against t53-noclim: +0.0031 [+0.0013, +0.0051] GAIN, no fold loss (2007-09 -0.0010 [-0.0050, +0.0012]);
  - against t62-fixes: -0.00001 [-0.00001, +0.00000].

The Newton fix changes none of §11's conclusions; every number above holds to the fourth decimal on either version.

Verdict:
- The three fixes are correct and tested. t62-fixes gains pooled against t53-noclim (+0.0031 [+0.0013, +0.0051]) and fails no fold against either bench, while t57-frailty fails 2007-09 against t53-noclim.
- It ties t57-frailty pooled (+0.0009 [-0.0001, +0.0016]) and gains market crashes (+0.014 [+0.005, +0.023]).
- t62-fixes-min is the strongest against t57-frailty (+0.0013 [+0.0003, +0.0023] GAIN, no fold loss), but it loses 2007-09 against t53-noclim.
- t62-fixes-seq has the best market crashes (0.1363), but its food loss (-0.0145) fails the rule.
- None reopens `:up`, and none reaches the outlier episodes.
- What locks `:up` now is the averaging's evidence: it is computed from rows learned in hindsight, while on the issued forecasts `:up` beats the models holding the weight. Next: an issue-time joint evidence rule in augur.
- Not adopted (adoption is the user's decision); every option stays off by default.

## 12. Evidence as the joint predictive issued per origin: t63-issue (bnm-e1y)

§11 loss 2 named the bug: the averaging's evidence is not the issued forecast's prequential score. Of the three rules, the default scores rows at learn time with the updated model, `:issue` integrates each row's coefficient uncertainty separately (one count per row), and `:sequential` scores at learn time. bnm-e1y (related bnm-3be, bnm-56c.2) builds the rule the evidence calls for.

### Design

- **augur v0.24.0** (cd956a1), `:evidence-at :issue-joint`. Each model is scored by the joint predictive it issued for an origin's rows. The coefficients are N(m, C) as they stood at issue, with C discounted as `step` does. Each shared effect is integrated as issued (the frailty's `[t mean var]`, with `:load` under a slope). All of it is integrated over the origin's rows together, so one origin is one draw of the coefficients and of the shock, and only information available at issue is used.
- **`d/joint-score`.** This is Laplace's approximation in the coefficients and the shared state together. With θ ~ N(μ, S), S = diag(C, V) = LL' and θ = μ + Lv, damped Newton maximizes Σ log p(y_i | η_i) - v'v/2. The log marginal is that maximum less ½ log|I + Z'WZ|, where Z = XL. Each step costs a p × p system (p = coefficients plus shared dimensions) whatever the number of rows. A singular S (a variance of 0) is factored, not inverted.
- **Mixture rows.** A row issued over a mixture of offsets carries `:q 0` and the mixture's log odds. Its mean is set so that, under x'Cx, it scores the issued probability (MacKay's probit factor). A row issued at x'm + o is scored at f exactly.
- **What is stored.** The lattice keeps the averaged models' state at issue on each pending row (`:ist`, one value per origin, so no copy is made) beside `:lp`. Rows are grouped per origin by that state.
- **Stack and synth.** These rules read rows one at a time, so they read `:issued` as under `:issue`.
- **Cost.** The runs took 45.6 min, against 2 h 40 min for t60 (the machine was shared with other jobs in both cases).

**Exactness.** Laplace was checked against brute-force quadrature: 41 points per dimension over the coefficients and the shock, three dimensions. With a prior variance about 1-2, Laplace is 0.017 (1 row), 0.025 (4 rows) and 0.020 (12 rows) nats below quadrature for the whole origin. A Poisson case agrees to 0.001, and a two-dimensional shared state with loads [1 e] to 0.024. At 15 times the variance, the error on 12 rows is 0.087. The error is per origin, not per row, and grows slowly with the prior's width. A hybrid (exact one-row marginals plus Laplace's dependence term) was tried and is worse (up to 0.9 nats).

### Tests

- **augur** (5 new; suite 196 tests green):
  - Laplace against quadrature (tolerance 0.03 nats, 0.1 at a 15 times wider prior), with the discount as `step`'s;
  - nothing uncertain gives the rows' likelihood exactly (1e-12);
  - a mixture row scores what was issued;
  - per row (`:issue`) the unsure model's gap grows with the rows, while jointly it stays bounded (|gap| < 5 at 1000 rows) and a shock is counted once;
  - two origins learned in one period are each scored under their own state and summed;
  - the hindsight stream of `evidence-at-issue-does-not-reward-hindsight`: base > 0.99 jointly, while `:sequential` gives B > 0.9.
- **lattice** (test/bnm/lattice_test.clj, bnm-e1y-*):
  - **The best issued forecaster gains the weight.** 150 places, a common shock z_y, a leading gauge z_y + noise with an unsure coefficient (variance 16), and a hindsight competitor. Under the default, `:issue` and `:sequential` the leading model's weight never exceeds 0.1, with `:sequential` handing the weight to the hindsight model. Under `:issue-joint` it averages over 0.6 in the second half and is 0.79 at the end.
  - **A model that fits only in hindsight gains no weight.** Its sign flips every era, and the node discounts at 0.95. Its weight is ≥ 0.96 under `:sequential` and < 0.05 under `:issue-joint` from the twelfth origin on.
  - **Evidence bounded per origin.** In the exposure world of §9 with the loading shared, the mean |per-origin gap| at 150 places is no more than 1.5 times that at 30, is under 0.2 of the scalar frailty's, and its maximum is under 5 nats. The weight stays below the frailty-alone lock (> 0.99).
  - Pending rows keep their state, and the option off gives the same forecasts until a row is learned.
  - A `:forget-half-life` test (below).
- **Option off.** Full bnm suite green on augur v0.24.0 (1360 tests, at 32acf39 with the fix-2sf-fallout merge). 2026-Q4-r1 reproduces byte for byte (data/runs/logs/repro-r1-issue-joint.log, forecasts sha bdb361c8…, as repro-r1-fixes).

`:forget-half-life h` (d38328b) sets each node's forgetting to 0.5^(per/12h). `:forget 0.995` is per period, so it is 138 years at the year node, 35 at the quarters and 690 at the half-decade.

### Runs

- t63-issue: t62-fixes plus `:evidence-at :issue-joint`.
- t63-issue-f: t63-issue plus `:forget-half-life 10`. h = 10 years was chosen and written into data/runs/t63-issue-f/README.txt before either run started. The record's crisis waves last about a decade, so the effective window is about 15 years at every scale, and a first-decade deficit halves each decade.

Both ran at d38328b with augur v0.24.0 (commands in data/runs/t63-*/README.txt). Logs: data/runs/logs/score-t63-*.txt (folds, world, calibration, outliers, up-weights, kind-folds). The traces below come from replays of food, market crashes and inflation crises with t63-issue's options, dumping each December's per-model evidence at the year country node (session scratchpad, replay63.clj). The replays' mean issued p matches the run's to 0.002; the run's means include rows that have no outcome.

Year nodes, Brier (+ = better, 90% intervals):

| fold | t63-issue vs t53-noclim | vs t57-frailty | vs t62-fixes | t63-issue-f vs t53-noclim | vs t62-fixes | vs t63-issue |
|---|---|---|---|---|---|---|
| 2003-06 | +0.0024 [-0.0018, +0.0060] | -0.0001 [-0.0021, +0.0020] | -0.0007 [-0.0021, +0.0007] | +0.0026 [-0.0003, +0.0054] | -0.0005 [-0.0014, +0.0003] | +0.0002 [-0.0010, +0.0014] |
| 2007-09 | -0.0065 [-0.0088, -0.0024] LOSS | -0.0034 [-0.0050, +0.0003] | -0.0055 [-0.0084, +0.0012] | -0.0030 [-0.0048, -0.0007] LOSS | -0.0020 [-0.0040, +0.0018] | +0.0036 [+0.0001, +0.0051] |
| 2010-12 | -0.0009 [-0.0030, +0.0013] | +0.0013 [-0.0025, +0.0051] | +0.0006 [-0.0035, +0.0051] | +0.0001 [-0.0024, +0.0022] | +0.0016 [-0.0027, +0.0060] | +0.0009 [-0.0004, +0.0020] |
| 2013-19 | +0.0054 [+0.0022, +0.0085] | +0.0010 [-0.0002, +0.0022] | -0.0007 [-0.0018, +0.0005] | +0.0033 [+0.0011, +0.0054] | -0.0028 [-0.0045, -0.0008] LOSS | -0.0021 [-0.0034, -0.0007] LOSS |
| 2020-22 | +0.0042 [+0.0010, +0.0076] | +0.0002 [-0.0008, +0.0011] | +0.0012 [-0.0004, +0.0032] | +0.0044 [+0.0012, +0.0078] | +0.0014 [-0.0002, +0.0036] | +0.0002 [-0.0002, +0.0008] |
| pooled | +0.0024 [+0.0005, +0.0048] GAIN | +0.0002 [-0.0008, +0.0012] | -0.0006 [-0.0018, +0.0006] | +0.0022 [+0.0007, +0.0038] GAIN | -0.0009 [-0.0021, +0.0005] | -0.0003 [-0.0012, +0.0007] |

- **Log pooled.** t63-issue: +0.0057 [-0.0003, +0.0121] against t53-noclim, -0.0014 against t57-frailty, and -0.0035 [-0.0062, -0.0003] against t62-fixes (a loss). t63-issue-f: +0.0059 [+0.0010, +0.0108] against t53-noclim and -0.0034 [-0.0064, -0.0002] against t62-fixes.
- **Per kind, t63-issue against t62-fixes (bnm.world-score).**
  - Gains: sovereign defaults +0.0014 [+0.0005, +0.0025] and protest surges +0.0023 [+0.0006, +0.0044].
  - Losses: inflation crises -0.0037 [-0.0083, -0.0009] and currency crises -0.0010 [-0.0019, -0.0003].
  - Within their intervals: market crashes -0.0077 [-0.0184, +0.0024] and food -0.0007 [-0.0102, +0.0099].
- **Per kind against t53-noclim.** Market crashes +0.036 [+0.009, +0.065] and growth +0.0024 [+0.0005, +0.0044]; inflation -0.0041 [-0.0087, -0.0013].
- **t63-issue-f against t62-fixes.** Market crashes -0.014 [-0.024, -0.005], a loss.

Calibration, country year, mean p (rate) and Brier, t57-frailty → t62-fixes → t62-fixes-seq → t63-issue → t63-issue-f:

| kind | span | rate | mean p | Brier |
|---|---|---|---|---|
| market crashes | 2003-22 | 0.178 | 0.286 → 0.259 → 0.198 → 0.266 → 0.282 | 0.1701 → 0.1561 → 0.1363 → 0.1638 → 0.1703 |
| market crashes | 1980-2002 | 0.312 | 0.234 → 0.226 → 0.215 → 0.217 → 0.220 | 0.2305 → 0.2309 → 0.2313 → 0.2358 → 0.2353 |
| market crashes | 2010-12 | 0.080 | 0.276 → 0.206 → 0.139 → 0.297 → 0.233 | 0.1174 → 0.1001 → 0.0902 → 0.1220 → 0.1079 |
| market crashes | 2006-07 | 0.957 | 0.260 → 0.280 → 0.288 → 0.233 → 0.259 | 0.5282 → 0.5063 → 0.4938 → 0.5655 → 0.5300 |
| food | 2003-22 | 0.154 | 0.247 → 0.250 → 0.286 → 0.256 → 0.257 | 0.1580 → 0.1592 → 0.1725 → 0.1599 → 0.1607 |
| food | 2010-12 | 0.060 | 0.296 → 0.323 → 0.394 → 0.238 → 0.241 | 0.1158 → 0.1238 → 0.1746 → 0.1001 → 0.1017 |
| food | 2020-22 | 0.415 | 0.114 → 0.119 → 0.139 → 0.128 → 0.127 | 0.3369 → 0.3365 → 0.3228 → 0.3302 → 0.3308 |
| inflation crises | 2003-22 | 0.012 | 0.021 → 0.019 → – → 0.030 → 0.021 | 0.0122 → 0.0123 → – → 0.0161 → 0.0124 |
| sovereign defaults | 2003-22 | 0.031 | 0.049 → 0.050 → – → 0.048 → 0.051 | 0.0324 → 0.0326 → – → 0.0311 → 0.0313 |
| protest surges | 2003-22 | 0.030 | 0.050 → 0.047 → – → 0.040 → 0.041 | 0.0277 → 0.0284 → – → 0.0262 → 0.0265 |
| violence surges | 2003-22 | 0.080 | 0.107 → 0.107 → – → 0.097 → 0.096 | 0.0710 → 0.0717 → – → 0.0701 → 0.0698 |

Growth, banking, coups, war, currency and fiscal are within 0.003 of t62-fixes in mean p (score-t63-calibration.txt).

**The `:up` weight at the year country node** (Decembers; score-t63-up-weights.txt):

| kind | years | t62-fixes | t63-issue | t63-issue-f |
|---|---|---|---|---|
| market crashes | 1968-89 | ≤ 0.003 | ≤ 0.009 | ≤ 0.028 |
| market crashes | 1990-95 | 0.000-0.002 | 0.21-0.32 | 0.09-0.26 |
| market crashes | 2000-22 | ≤ 0.001 | 0.009-0.071 | 0.001-0.040 |
| food | 2010-22 | 0.000 | 0.000 | 0.000 |

The leaders under t63-issue:
- market crashes: `:down` 0.49-0.99 (1980-2009, 2020-22) and fiscal 0.40-0.79 (2010-19);
- food: economy 0.98-0.99 (2010-11), then all-inputs 0.80-1.00 (2012-22);
- inflation crises: exposure 0.91-1.00 (2000-09).

**The outlier episodes** (mean p at the December origin, rate in brackets):

| episode | origin | t57-frailty | t62-fixes | t62-fixes-seq | t63-issue | t63-issue-f |
|---|---|---|---|---|---|---|
| food 2007-08 | 2006 | 0.500 (0.418) | 0.500 | 0.500 | 0.500 | 0.500 |
| | 2007 | 0.238 (0.313) | 0.213 | 0.213 | 0.213 | 0.213 |
| food 2020-22 | 2020 | 0.109 (0.493) | 0.109 | 0.140 | 0.122 | 0.122 |
| | 2021 | 0.109 (0.500) | 0.109 | 0.143 | 0.131 | 0.129 |
| market crashes 2008 | 2006 | 0.269 (0.957) | 0.269 | 0.304 | 0.240 | 0.261 |
| | 2007 | 0.252 (0.957) | 0.291 | 0.273 | 0.225 | 0.256 |
| growth collapses | 2007 | 0.071 (0.235) | 0.070 | 0.073 | 0.072 | 0.068 |
| | 2008 | 0.068 (0.202) | 0.067 | 0.069 | 0.069 | 0.067 |
| | 2019 | 0.078 (0.554) | 0.078 | 0.078 | 0.078 | 0.079 |

The new rule reaches none of the episodes, and it moves the 2008 crashes further down.

### Why: the losses traced (PLAN principle 9)

Cumulative evidence relative to the base model in nats, from the replays (`:issue-joint` against `:issue`, the same rows, as issued):

| kind | year | `:up` joint / per row | all-inputs joint / per row | best model, joint |
|---|---|---|---|---|
| market crashes | 1990 | +2.0 / -1.3 | -13.6 / -20.6 | history +3 |
| | 2006 | -1.0 / -5.1 | -26.4 / -35.3 | `:down` +3 |
| | 2022 | -1.2 / -3.4 | -27.7 / -41.5 | `:down` +4 |
| food | 2012 | +4.3 / -40.1 | +16.5 / -26.9 | all +17 |
| | 2016 | +11.3 / -48.4 | +35.3 / -93.5 | all +35 |
| | 2022 | +29.1 / -27.6 | +58.3 / -66.7 | all +58 |

1. **§11's issued ranking was the per-row count, not the issue time.**
   - Food: per row, all-inputs is the worst issued model (-67 to -94 nats by 2016-22, §11's 207 behind on its own accounting). Scored jointly it is the best (+58 by 2022), ahead of economy (+43) and `:up` (+29). Its many unsure coefficients on place-varying inputs were paid once per place; counted once per origin, its issued forecast is the best one. So its weight of 1.00 from 2015 is what the issued evidence says, and food 2010-12 improves (0.1238 → 0.1001), while 2020-22 is mixed (0.3365 → 0.3302).
   - Market crashes: jointly, `:up` stays within ±2.5 nats of the base from 1968 to 2022. Its largest single-origin moves are -2.4 (1968), -1.4 (1992) and +1.2 (1976). It leads all-inputs by 25-27 nats, as §11 found, but it does not lead `:down` (+3 to +4) or fiscal (+2 to +4). §11's 2006-07 lead of 8-10 nats per origin, and its 35 over `:down`, came from rows scored one by one. The crash was a common shift. Jointly, with the origin's shock integrated at its issued variance, predicting that shift is worth about one observation, not one per place: `:up` gains 0.0 nats over the base at 2006-07. So `:up` is not locked out by the rule. As issued and counted once per origin it is not the better forecaster, and the 1990-95 weights of 0.21-0.32 are where it was.
   - Per-origin evidence is now bounded. The largest single-origin gains over base are 10.8 nats (food all-inputs, 2014, about 150 places), 6.7 (market crashes `:down`, 1976) and 3.7 (inflation exposure, 2002).
2. **The remaining lock is a regional common shock (2007-09: market crashes -0.055 against t62-fixes, inflation crises -0.020; ×1000 Brier per kind in score-t63-kind-folds.txt).**
   - Market crashes: `:down` (the region's and subregion's states) holds 0.62-0.82 from 2000 to 2008 and issues 0.240 and 0.225 at Dec 2006-07 (rate 0.957), against t62-fixes' all-inputs at 0.269-0.291. `:down` earned its weight jointly at 1976 (+6.7) and 1980 (+3.3).
   - Inflation crises: exposure (`:down` times openness) took the weight in 1995-2002, gaining +2.5, +2.8 and +3.7 at 1997, 1998 and 2002, and holds 0.99-1.00 from 2003 to 2008. It issues 0.07-0.08 at 2006-08 against a rate of 0.006, with a largest single-country p of 0.78. That is the inflation loss (Brier 0.0123 → 0.0161 over 2003-22).
   - The joint marginal integrates a model's coefficient uncertainty over the origin's rows. A model whose unsure coefficients sit on region-common inputs therefore predicts within-region clustering, and is rightly rewarded for it when the scalar frailty (one z per node) leaves the regional shock out. This is §9's mechanism, now with no hindsight: it is a property of the issued joint predictive, not a code bug. Under `:forget 0.995` a few such origins in the 1970s-90s hold the weight for decades.
   - The fix §9 named stands: a regional shared state inside the country node (z + z_region; branch `regional`, t61). With it, these models would be set against the shock they proxy.
3. **Forgetting (t63-issue-f).** The half-life of 10 years undoes part of both locks:
   - 2007-09 improves +0.0036 [+0.0001, +0.0051] on t63-issue: inflation +19.8 and market crashes +29.9 (×1000). Exposure falls off by 2009 and issues 0.034-0.044.
   - 2013-19 loses -0.0021 [-0.0034, -0.0007], mostly market crashes (-27.7 ×1000). The year node's weight follows the last decade's evidence back to the world3 model (0.74-0.85 in 2010-15) and issues 0.28 in 2003-22 against t63-issue's 0.27 and t62-fixes' 0.26.
   - It does not reopen food's `:up` (0.000), because all-inputs is also ahead on the last decade's joint evidence.
   - A shorter memory trades the locks' path dependence for following the recent evidence; pooled it is no better (-0.0003 [-0.0012, +0.0007] on t63-issue).

Bugs: none found in the runs. The rule was built and tested; the replays reproduce the run.

Verdict:
- **The rule is correct and exact to Laplace's error.** That error is a few hundredths of a nat per origin, checked against quadrature. The tests show it does what the evidence called for: no hindsight, one count per origin, and the best issued forecaster gains the weight where the current rules keep it out.
- **On the world.** t63-issue gains pooled against t53-noclim (+0.0024 [+0.0005, +0.0048]) and ties t57-frailty (+0.0002) and t62-fixes (-0.0006 [-0.0018, +0.0006]; log -0.0035, a loss). It fails the fold rule in 2007-09 against t53-noclim (-0.0065). t63-issue-f fails 2007-09 against t53-noclim (-0.0030) and 2013-19 against t62-fixes (-0.0028).
- **`:up` does not reopen,** and the reason has changed. Under the issued joint score, `:up` is not the better forecaster of market crashes or food. §11's issued ranking came from the per-row count. The lock that remains (`:down` at market crashes, exposure at inflation) is the regional common shock the scalar frailty omits.
- **Next.** The regional shared state, with `:issue-joint` as its evidence.
- **Adoption.** Neither is adopted (the user's decision); both options stay off by default. augur v0.24.0 is pinned in deps.edn (32acf39).

## 13. Leading gauges with priors from theory: t65-gauges (bnm-56c.36)

LEADING.md 5 found the leading information in the data but unread (stress, the BAA spread) or unlearnable (§12: a common shock is about one observation per origin, so a slope for it cannot be learned from the few episodes on record). This step wires unrevised market gauges at the market-crash and growth-collapse year and quarter-lead nodes, and world food times food imports at the food year node. Their coefficient priors come from theory and were fixed before any run (docs/LEADING.md "Priors", committed in 0532af3 before the code). The stress indexes are left out: they are revised every week (STLFSI4 changed at 1689 of 1711 past weeks in four weeks; v1 against v4 correlates 0.70). The BAA spread, the curve and the VIX are unchanged at every day.

Code 7dc9281: `--leading true` (bnm.named/leading, bnm.lattice-political/leading-sets) and `--leading-priors true` (bnm.lattice `:named-prior` with `:gauge-names`, a coefficient prior by input name). Both are off by default.

Tests:
- bnm-56c-36-leading-gauges-are-read-at-their-availability-date: a December value published in January is not read at the December origin, and a stopped quote series goes stale.
- bnm-56c-36-leading-gauges-and-priors-by-kind.
- bnm-56c-36-a-named-prior-holds-at-the-first-data: under `:discount-from :data` the node meets its first rows at the declared mean 0.5 and variance 0.0625, in the group's and the all-inputs model. With the option off, the forecasts are identical. Unknown names, a width mismatch and a variance of 0 are refused.

The suite is green (1363 tests, data/runs/logs/suite-t65.log), and 2026-Q4-r1 reproduces byte for byte (data/runs/logs/repro-r1-leading.log, sha bdb361c8…).

### Runs

- **t65-gauges:** t63-issue (t62-fixes plus `:evidence-at :issue-joint`) plus `--leading true --leading-priors true`.
- **t65-gauges-flat:** the same gauges at the node's default priors.

Commands are in data/runs/t65-*/README.txt. Logs: data/runs/logs/score-t65-*.txt (folds, world, calibration, outliers, weights, kind-folds, flat-kind-folds). The other ten kinds are identical to t63-issue at every row, so the gauges reach no kind they were not wired to.

Year nodes, Brier (+ = better, 90% intervals):

| fold | t65-gauges vs t53-noclim | vs t62-fixes | vs t63-issue | vs t65-gauges-flat | flat vs t53-noclim | flat vs t63-issue |
|---|---|---|---|---|---|---|
| 2003-06 | +0.0039 [+0.0011, +0.0064] | +0.0008 [-0.0007, +0.0021] | +0.0015 [+0.0001, +0.0029] | +0.0020 [+0.0005, +0.0036] | +0.0019 [-0.0024, +0.0055] | -0.0005 [-0.0009, -0.0000] LOSS |
| 2007-09 | +0.0031 [-0.0040, +0.0073] | +0.0041 [-0.0015, +0.0073] | +0.0096 [-0.0017, +0.0133] | +0.0093 [-0.0013, +0.0129] | -0.0062 [-0.0085, -0.0025] LOSS | +0.0003 [-0.0003, +0.0007] |
| 2010-12 | +0.0009 [-0.0015, +0.0031] | +0.0024 [+0.0006, +0.0043] | +0.0017 [-0.0017, +0.0052] | +0.0003 [-0.0004, +0.0010] | +0.0006 [-0.0012, +0.0022] | +0.0015 [-0.0013, +0.0043] |
| 2013-19 | +0.0069 [+0.0020, +0.0114] | +0.0009 [-0.0016, +0.0028] | +0.0015 [-0.0012, +0.0037] | +0.0005 [+0.0003, +0.0007] | +0.0064 [+0.0014, +0.0109] | +0.0011 [-0.0018, +0.0032] |
| 2020-22 | +0.0016 [-0.0033, +0.0057] | -0.0014 [-0.0052, +0.0020] | -0.0026 [-0.0055, +0.0001] | +0.0002 [+0.0000, +0.0005] | +0.0013 [-0.0035, +0.0055] | -0.0028 [-0.0059, -0.0002] LOSS |
| pooled | +0.0040 [+0.0018, +0.0065] GAIN | +0.0009 [-0.0005, +0.0022] | +0.0015 [-0.0001, +0.0036] | +0.0015 [+0.0004, +0.0029] GAIN | +0.0025 [+0.0000, +0.0053] GAIN | +0.0001 [-0.0012, +0.0013] |

- **t65-gauges loses no fold against any bench.** It removes t63-issue's 2007-09 loss against t53-noclim (-0.0065 → +0.0031). Log pooled: +0.0096 [+0.0034, +0.0157] GAIN against t53-noclim and +0.0033 [+0.0007, +0.0070] GAIN against flat. The 2020-22 log score loses against t62-fixes (-0.0131 [-0.0207, -0.0040]) and t63-issue (-0.0097 [-0.0181, -0.0017]): see loss 1.
- **t65-gauges-flat** fails 2007-09 against t53-noclim, as t63-issue did, and fails 2003-06 and 2020-22 against t63-issue. The gauges without the priors do not pay.
- **Per kind (bnm.world-score).**
  - Against t63-issue: food +0.0078 [+0.0025, +0.0140] GAIN, market crashes +0.0118 [-0.0071, +0.0330], growth +0.00007 [+0.00001, +0.00018] GAIN.
  - Against flat: market crashes +0.0184 [+0.0045, +0.0359] GAIN, growth +0.00007 GAIN, food +0.0005 [-0.0014, +0.0024].
  - Against t53-noclim: market crashes +0.048 [+0.020, +0.083] GAIN, growth +0.0025 [+0.0006, +0.0045] GAIN.

Calibration, country year, mean p and Brier, t62-fixes → t63-issue → t65-gauges-flat → t65-gauges:

| kind | span | rate | mean p | Brier |
|---|---|---|---|---|
| market crashes | 2003-22 | 0.178 | 0.259 → 0.266 → 0.277 → 0.277 | 0.1561 → 0.1638 → 0.1703 → **0.1520** |
| market crashes | 1980-2002 | 0.312 | 0.226 → 0.217 → 0.224 → 0.256 | 0.2309 → 0.2358 → 0.2340 → 0.2335 |
| market crashes | 2006-07 | 0.957 | 0.280 → 0.233 → 0.231 → 0.318 | 0.5063 → 0.5655 → 0.5687 → 0.4505 |
| market crashes | 2010-12 | 0.080 | 0.206 → 0.297 → 0.247 → 0.245 | 0.1001 → 0.1220 → 0.1123 → 0.1128 |
| food | 2003-22 | 0.154 | 0.250 → 0.256 → 0.238 → 0.237 | 0.1592 → 0.1599 → 0.1526 → **0.1521** |
| food | 2010-12 | 0.060 | 0.323 → 0.238 → 0.222 → 0.214 | 0.1238 → 0.1001 → 0.0906 → 0.0868 |
| food | 2020-22 | 0.415 | 0.119 → 0.128 → 0.142 → 0.142 | 0.3365 → 0.3302 → 0.3249 → 0.3275 |
| growth collapses | 2003-22 | 0.106 | 0.083 → 0.084 → 0.084 → 0.084 | 0.0966 → 0.0966 → 0.0966 → 0.0965 |
| growth collapses | 2007-08 | 0.219 | 0.069 → 0.071 → 0.071 → 0.073 | 0.1934 → 0.1921 → 0.1921 → 0.1914 |

Market crashes in 2003-22 (0.1520) are still above LEADING.md 2's stress ceiling (0.1416-0.1456, from a revised series) and t62-fixes-seq (0.1363), and below every other run. Food 2003-22 (0.1521) is below t53-noclim (0.1560) for the first time since t53.

**The outlier episodes** (mean p at the December origin, rate in brackets):

| episode | origin | t62-fixes | t63-issue | t65-gauges-flat | t65-gauges |
|---|---|---|---|---|---|
| food 2007-08 | 2006 (0.418) | 0.500 | 0.500 | 0.500 | 0.550 |
| | 2007 (0.313) | 0.213 | 0.213 | 0.217 | 0.236 |
| food 2020-22 | 2020 (0.493) | 0.109 | 0.122 | 0.126 | 0.121 |
| | 2021 (0.500) | 0.109 | 0.131 | 0.154 | 0.154 |
| market crashes 2008 | 2006 (0.957) | 0.269 | 0.240 | 0.232 | 0.287 |
| | 2007 (0.957) | 0.291 | 0.225 | 0.229 | 0.348 |
| growth collapses | 2007 (0.235) | 0.070 | 0.072 | 0.072 | 0.073 |
| | 2008 (0.202) | 0.067 | 0.069 | 0.069 | 0.073 |
| | 2019 (0.554) | 0.078 | 0.078 | 0.078 | 0.078 |

The priors move market crashes 2006-07 for the first time: 0.348 at Dec 2007 (t63-issue 0.225). The gauges' z values at the US are BAA12 +2.1, VIX12 +2.5 and curve -0.4 at Dec 2007, and curve -1.8 at Dec 2006. Food 2006 moves the wrong way: the node had no resolved outcome, so it issued an even 0.5 lifted by the prior (food12 x imports +0.8 sd). Food 2007 moves the right way (0.213 → 0.236). Growth and food 2020-21 hardly move.

**The `:leading` group's weight at the country node** (Decembers; score-t65-weights.txt):

| kind, scale | years | t65-gauges-flat | t65-gauges |
|---|---|---|---|
| market crashes, year | 1990-95 | 0.08-0.21 | 0.37-0.70 |
| | 2000-05 | ≤ 0.008 (`:down` 0.83-0.92) | 0.06-0.10 (`:down` 0.54-0.88) |
| | 2006-08 | 0.02-0.04 | **0.40-0.57 (the leader)** |
| | 2010-22 | 0.80-0.95 | 0.99-1.00 |
| market crashes, quarter-lead | 1995-2022 | ≤ 0.01 (assets, then all-inputs) | ≤ 0.01 (0.21 in 2010) |
| growth, year | 2003-22 | 0.000 | ≤ 0.04 (economy 0.43-1.00) |
| growth, quarter-lead | 2010-22 | 0.06-0.78 | 0.54-0.97 |
| food, year | 2005-08 | 0.05-0.08 (even, uninformed) | 0.05-0.08 |
| | 2010-22 | 0.000 (the all-inputs model, which reads them, holds 1.00 from 2015) | 0.000 (the same) |

### Why: the losses traced (PLAN principle 9)

Each loss was traced to its origins and gauges from forecasts.tsv, weights.tsv and the gauges' z against their own quarterly history up to the origin (bnm.named/leading on data/slow). No replay with coefficient dumps was made, so the coefficient values below are the priors, not the learned ones.

1. **Market crashes 2020-22, -0.036 (×1000: -36.5) against t63-issue, in both runs (flat -42.0); the 2020-22 log loss.** The year node's weight sits at 0.99-1.00 on the `:leading` model from 2010.
   - Dec 2020 issues 0.34 against a rate of 0.08: VIX12 +1.3 sd after the COVID crash, curve -0.7.
   - Dec 2022 issues 0.36 against a rate of 0.05: curve -2.2 sd, the deepest inversion since 1982, then no US recession in 2023-24.
   - Dec 2018 (2013-19 fold) issues 0.49 against 0.21: VIX12 +2.7 after the Q4 2018 fall.

   The sign of every term is theory's. The flat run learns the same signs from 2007-09 and loses more. The verdict is **approach, partly**: the curve's 2022-24 miss is that gauge's known out-of-sample failure, not a bug. VIX12 is the term LEADING.md's prior already called partly concurrent. A VIX rise after a crash is the crash already counted (the onset falls before the window), so it reads as risk to come. Under the joint evidence one origin is about one observation, so three wrong origins in 2018-22 cannot undo the weight the 2006-08 origins earned. The fix theory suggests is to read VIX12 only at growth collapses, or with the crash's own state as a control. It is a change to the gauges, recorded here, not made: it would be chosen after seeing the scores.
2. **t65-gauges-flat 2007-09 against t53-noclim (-0.0062): the §12 lock, unchanged.** Without priors, the leading model's coefficients sit at mean 0 (variance 1, `:shrink` 0.1 in the all-inputs model) when the episode arrives. Its weight is 0.02-0.04, and `:down` keeps the node (0.71-0.43) as in t63-issue, issuing 0.23 at Dec 2006-07. This is LEADING.md 5's "cannot be learned from the few episodes", confirmed. With the priors the same gauges carry 0.40-0.57 and the fold turns to +0.0031.
3. **Food 2003-06 (-1.2 ×1000, t65-gauges against t63-issue and flat).** This is the Dec 2006 origin only. The node had no resolved outcome, so its models carried even weights and the leading model's prior lifted the even 0.5 to 0.55 (rate 0.418). The prior acted as designed. The 0.5 itself is the uninformed base (`--clim-prior` off, bnm-56c.26), a sequencing matter, not this step's.
4. **Inflation crises 2007-09 (-20.7 against t53-noclim):** inherited from t63-issue unchanged (§12 loss 2, the regional lock). The gauges do not touch the kind.

Bugs found: one, in this step's own test (two runs sharing one world's noise generator, fixed before the commit). None in the runs.

Verdict:
- **The gauges and their priors do what LEADING.md 5 asked.** The financial leading information now enters at the 2008 episode (market crashes Dec 2007 0.225 → 0.348) and holds the year node's weight from it.
- **On the world.** t65-gauges gains pooled against t53-noclim (+0.0040 [+0.0018, +0.0065]) and loses no fold against t53-noclim, t62-fixes or t63-issue. It mends t63-issue's 2007-09 fold failure. It gains market crashes against flat (+0.018) and food against t63-issue (+0.008).
- **The priors, not the gauges alone, make the gain.** t65-gauges against flat: +0.0015 [+0.0004, +0.0029] GAIN, 2007-09 +0.0093. Flat ties t63-issue pooled (+0.0001) and fails three folds.
- **Not reached:** growth 2007-08 (the year leading model never takes weight: economy holds 0.43-1.00) and food and growth 2019-21.
- **Cost:** false alarms at market crashes after 2018 (loss 1).
- **Adoption** is the user's decision. Both options stay off by default.

## 14. Alerts at the 4:1 cost ratio

The user's decision of 13 November 2026: a missed crisis costs 4 false alarms. Forecasts stay calibrated and acceptance stays on proper scores and the fold rule. The asymmetry goes into an alert layer on top: **alert when p >= C_false / (C_false + C_miss) = 1/5 = 0.2.** Every candidate's report adds the alert table (PLAN principle 10).

Tool: `jolt -A:tools -M -m bnm.alerts --run RUN [--bench BASE] [--threshold 0.2] [--miss-cost 4] [--from 2003 --to 2022] [--episodes ratio|decile] [--ratio 2] [--min-rows 10]`. It reads year country nodes, December origins and resolved rows only, as bnm.paired/read-lattice does. It reports:
- hit rate (onset rows alerted), false-alarm rate (quiet rows alerted), alert share;
- cost per row, (misses x 4 + false alarms) / rows. Beside it is the cost of the better constant rule, never or always alerting, given the span's rate (min(4r, 1 - r)): the no-skill reference;
- with `--bench`, the bench's cost minus the run's (+ = run cheaper), with a 90% interval that resamples countries and years (augur.score/paired-loss-2way with the cost as the loss, as bnm.world-score does), per kind and pooled with kinds weighed equally;
- episodes and the fixed outliers of 10-13, below, and the world node's counts.

**Episodes.** An episode is a December origin with at least 10 resolved rows whose realized country rate is at least 2x the kind's 2003-2022 pooled rate. It is caught when the mean issued p reaches 0.2. The ratio rule is the default because the top-decile rule (`--episodes decile`) always flags two of the twenty origins per kind, whether or not the kind had a crisis-shaped year. Twice the rate is a property of the year itself. For rare kinds the rule flags years such as inflation 2020 (rate 0.025) whose rate is below 0.2. A calibrated forecast at the origin would not alert on those, so the table also counts the episodes whose rate itself reaches 0.2 (`rate>=t`).

Tests: test/bnm/alerts_test.clj covers the threshold edge (p = 0.2 alerts), hit, miss and false-alarm counts, the constant rule, empty kinds and origins, the episode rules, the sign of the cost difference both ways, and the reader.

Logs: data/runs/logs/alerts-t65-gauges-vs-t53-noclim.txt, alerts-t65-gauges-vs-t62-fixes.txt, alerts-t63-issue.txt, alerts-t53-noclim.txt.

**t65-gauges against t53-noclim**, country year nodes, 2003-2022:

| kind | rows | onsets | hit | false alarm | alerts | constant | cost | t53 cost | Δcost (+ = t65 cheaper) |
|---|---|---|---|---|---|---|---|---|---|
| banking crises | 2558 | 82 | 0.0% | 0.2% | 0.2% | 0.128 | 0.131 | 0.129 | -0.0016 [-0.0054, +0.0000] |
| conflict onsets | 3308 | 271 | 41.0% | 6.5% | 9.3% | 0.328 | 0.253 | 0.256 | +0.0030 [-0.0127, +0.0213] |
| coups | 3481 | 157 | 7.6% | 3.6% | 3.8% | 0.180 | 0.201 | 0.198 | -0.0032 [-0.0133, +0.0055] |
| currency crises | 3262 | 117 | 0.0% | 0.0% | 0.0% | 0.143 | 0.143 | 0.147 | +0.0040 [-0.0037, +0.0103] |
| fiscal consolidations | 2944 | 801 | 89.8% | 84.6% | 86.0% | 0.728 | 0.728 | 0.716 | -0.0119 [-0.0464, +0.0258] |
| food price shocks | 2913 | 450 | 61.8% | 49.2% | 51.2% | 0.618 | 0.653 | 0.639 | -0.0137 [-0.1159, +0.0895] |
| growth collapses | 3205 | 339 | 0.0% | 0.1% | 0.1% | 0.423 | 0.424 | 0.432 | +0.0084 [+0.0003, +0.0190] GAIN |
| inflation crises | 3197 | 39 | 0.0% | 1.3% | 1.3% | 0.049 | 0.062 | 0.049 | -0.0125 [-0.0258, -0.0038] LOSS |
| market crashes | 798 | 142 | 91.5% | 80.8% | 82.7% | 0.712 | 0.724 | 0.831 | +0.1065 [-0.0533, +0.3051] |
| protest surges | 3411 | 104 | 41.3% | 2.6% | 3.8% | 0.122 | 0.097 | 0.114 | +0.0173 [+0.0029, +0.0327] GAIN |
| sovereign defaults | 3217 | 101 | 0.0% | 0.3% | 0.3% | 0.126 | 0.128 | 0.127 | -0.0016 [-0.0075, +0.0034] |
| violence surges | 3387 | 271 | 26.6% | 7.4% | 8.9% | 0.320 | 0.303 | 0.310 | +0.0068 [-0.0300, +0.0467] |
| war onsets | 3402 | 85 | 14.1% | 2.0% | 2.3% | 0.100 | 0.106 | 0.106 | +0.0000 [-0.0061, +0.0073] |
| pooled (kinds equally) | 39083 | 2959 | 28.7% | 18.4% | 19.2% | 0.306 | **0.304** | 0.312 | +0.0078 [-0.0073, +0.0256] |

Pooled cost per row (constant rule 0.306 in every run): t53-noclim 0.312, t63-issue 0.316, t65-gauges 0.304. Against t62-fixes, t65-gauges is +0.0135 [+0.0002, +0.0280] GAIN.

Episodes (the same 22 in every run, 11 with a rate of at least 0.2): t53-noclim catches 5, t62-fixes, t63-issue and t65-gauges 6 each. Fiscal consolidations 2019-20 and market crashes 2006-07 are caught by all four, and so is food 2006, where every run issues the uninformed 0.5. Food 2007 is caught from t62-fixes on. Missed by t65-gauges with a rate of at least 0.2: food 2020 and 2021 and growth collapses 2007, 2018 and 2019. Missed below 0.2: banking 2006-07 (rates 0.17, 0.15; p 0.025, 0.022), sovereign defaults 2018, 2019 and 2021, coups 2020, currency 2014, inflation 2020, protest 2004, and wars 2012 and 2021.

The fixed outliers (mean p at the December origin; caught at p >= 0.2):

| episode | origin (rate) | t53-noclim | t62-fixes | t63-issue | t65-gauges |
|---|---|---|---|---|---|
| food 2007-08 | 2006 (0.418) | 0.500 caught | 0.500 caught | 0.500 caught | 0.550 caught |
| | 2007 (0.313) | 0.102 missed | 0.213 caught | 0.213 caught | 0.236 caught |
| food 2020-22 | 2020 (0.493) | 0.053 missed | 0.109 missed | 0.122 missed | 0.121 missed |
| | 2021 (0.500) | 0.057 missed | 0.109 missed | 0.131 missed | 0.154 missed |
| market crashes 2008 | 2006 (0.957) | 0.281 caught | 0.269 caught | 0.240 caught | 0.287 caught |
| | 2007 (0.957) | 0.289 caught | 0.291 caught | 0.225 caught | 0.348 caught |
| growth collapses | 2007 (0.235) | 0.051 missed | 0.070 missed | 0.072 missed | 0.073 missed |
| | 2008 (0.202) | 0.061 missed | 0.067 missed | 0.069 missed | 0.073 missed |
| | 2019 (0.554) | 0.068 missed | 0.078 missed | 0.078 missed | 0.078 missed |

What the tables say:
- **At 4:1 the model barely beats the constant rule.** The pooled cost is 0.304 against 0.306. It beats the constant rule clearly only at conflict onsets, protest surges and violence surges, where it separates countries (hit rate 27-41% at false-alarm rates of 3-7%). At the common-shock kinds it is close to a constant rule. Market crashes and fiscal consolidations alert at 83-86% of rows, near "always". Growth collapses, banking, currency, sovereign and inflation crises almost never alert (hit rate 0%), so they cost what "never" costs.
- **Growth collapses are the costliest kind the model never alerts on** (0.424 per row, all of it misses). An onset rate of 0.106 is below 0.2 overall, but 2007, 2018 and 2019 run at 0.24-0.56 while the year node stays at 0.07-0.08. These are the outliers 10-13 already name.
- **Inflation crises lose against t53-noclim** (-0.0125 LOSS): 1.3% of rows alert against a rate of 1.2%. This is the regional lock of 12 (loss 2) seen through the alert layer.
- **Market crashes:** t65-gauges is cheaper than t53-noclim by 0.107 per row (not significant at 90%). The saving is in misses: it alerts at 91.5% of onsets against 74.6%, with false alarms about the same (80.8% against 79.1%). Both runs cost more than "always alert" (0.712).
- None of this changes acceptance, which stays on proper scores and the fold rule. The alert table is reported beside them.

## 15. The lookahead fix, the food node and the second food set: t66-fix, t66-food (bnm-a1e, bnm-11y, bnm-5rn)

Three changes, each behind an option that is off by default. The base of record (t65-gauges) and 2026-Q4-r1 are untouched: with every option off, food, market crashes and growth collapses come back byte for byte from t65-gauges' command at 7c3d4c1 and at 8513f61 (data/runs/logs/repro-t66-default.txt, repro-t66-default2.txt; the other kinds do not reach the changed code). The suite is green (1382 tests, data/runs/logs/suite-t66.log).

1. **The lookahead (bnm-a1e, `--real-lags true`).** slow-normalize dates every monthly FRED series at +1 month. ALFRED's vintages (data/raw/alfred) show that the IMF commodity prices, among them t65's food gauge, reach FRED at +2 in about one release in six, and four US series later still. The audit table is in docs/LEADING.md, "Lookahead audit". bnm.named/real-lags holds the real lags, and the GSCPI, OECD CLI, STLFSI and NFCI are refused without a named vintage. TDSP's dating was fixed in slow-normalize.
2. **The food year node (bnm-11y, `--lead-std history`).** Traced below. The node's standardizer counts rows, not origins, so a world gauge was standardized against two or three Decembers.
3. **The second food set (bnm-5rn, `--leading-food2 true`).** Fertilizer 12m, and FAO food, cereals and oils 6m. **They were chosen after inspecting 2020-21, so their 2020-22 scores are in-sample for that choice.** Their priors (+0.1 to +0.15, sd 0.25) come from the pass-through literature and were committed before the code (docs/LEADING.md, "The second food set", 50fff6c).

Runs (data/runs/t66-*/README.txt):
- **t66-fix** = t65-gauges + `--real-lags true`. It measures what the leak was worth.
- **t66-food** = t66-fix + `--lead-std history --leading-food2 true`, at 448322e.
- **t66-food-v1** is superseded: its first history standardizer began at 1990 and counted rows (loss 2 below).

### Tests

- bnm-a1e-imf-prices-are-not-read-before-their-publication: the leading food gauge does not read January's jump at February under real lags, and does at March. The base reads it at February.
- bnm-a1e-every-monthly-fred-series-has-an-audited-lag, bnm-a1e-the-world-food-gauge-at-its-true-publication, bnm-a1e-revised-series-are-not-read-without-a-vintage, bnm-a1e-real-lags-option.
- bnm-11y-leading-gauges-standardized-against-their-own-history, bnm-11y-the-history-counts-quarter-ends-not-rows-and-starts-with-the-data, bnm-11y-lead-std-option.
- bnm-5rn-food2-series-are-read-a-month-after-their-month, bnm-5rn-the-second-food-set-and-its-priors, bnm-5rn-leading-food2-option.

### Scores

Year nodes, Brier, 2003-22 (+ = better, 90% intervals; data/runs/logs/score-t66-*.txt):

| fold | t66-fix vs t65-gauges | t66-fix vs t53-noclim | t66-food vs t65-gauges | t66-food vs t66-fix | t66-food vs t53-noclim |
|---|---|---|---|---|---|
| 2003-06 | -0.0003 [-0.0011, +0.0003] | +0.0035 [+0.0012, +0.0061] | -0.0003 [-0.0024, +0.0026] | +0.0001 [-0.0024, +0.0026] | +0.0036 [-0.0012, +0.0083] |
| 2007-09 | +0.0001 [-0.0001, +0.0002] | +0.0032 [-0.0041, +0.0075] | -0.0070 [-0.0098, +0.0012] | -0.0071 [-0.0100, +0.0012] | -0.0040 [-0.0061, -0.0014] LOSS |
| 2010-12 | +0.0002 [-0.0000, +0.0003] | +0.0010 [-0.0015, +0.0033] | -0.0007 [-0.0015, +0.0000] | -0.0008 [-0.0016, -0.0001] LOSS | +0.0002 [-0.0028, +0.0028] |
| 2013-19 | -0.0002 [-0.0005, +0.0000] | +0.0067 [+0.0017, +0.0111] | -0.0006 [-0.0010, -0.0003] LOSS | -0.0004 [-0.0008, +0.0000] | +0.0063 [+0.0011, +0.0108] |
| 2020-22 | +0.0011 [+0.0005, +0.0016] GAIN | +0.0026 [-0.0026, +0.0070] | +0.0002 [-0.0011, +0.0013] | -0.0009 [-0.0026, +0.0004] | +0.0017 [-0.0030, +0.0056] |
| pooled | +0.00003 [-0.0002, +0.0003] | +0.0040 [+0.0019, +0.0063] GAIN | -0.0010 [-0.0021, +0.0001] | -0.0010 [-0.0021, +0.0001] | +0.0030 [+0.0004, +0.0059] GAIN |

By kind (bnm.world-score):
- t66-fix against t65-gauges: food +0.0002 [-0.0032, +0.0039], inflation crises +0.0002 GAIN. Every other kind is within ±0.00001, and banking, currency, fiscal and market crashes are identical.
- t66-food against t66-fix: food +0.0024 [-0.0036, +0.0088], market crashes -0.0152 [-0.0288, -0.0048], growth +0.00001.

**t66-fix loses no fold against either bench and gains 2020-22 against t65-gauges.** The leak was worth nothing to the score. Read on time, the food gauge does slightly better in 2020-22. **t66-food fails the fold rule:** it loses 2013-19 against t65-gauges, 2010-12 against t66-fix and 2007-09 against t53-noclim. All of it is market crashes (loss 2). Food gains, but not significantly.

Calibration, country year, mean p / Brier (t53-noclim → t65-gauges → t66-fix → t66-food):

| kind | span | rate | mean p | Brier |
|---|---|---|---|---|
| food | 2003-22 | 0.154 | 0.183 → 0.237 → 0.238 → 0.242 | 0.1560 → 0.1521 → 0.1519 → **0.1495** |
| food | 2010-12 | 0.060 | 0.206 → 0.214 → 0.209 → 0.217 | 0.0844 → 0.0868 → 0.0850 → 0.0881 |
| food | 2020-22 | 0.415 | 0.060 → 0.142 → 0.162 → 0.145 | 0.3716 → 0.3275 → **0.3135** → 0.3223 |
| market crashes | 2003-22 | 0.178 | 0.326 → 0.277 → 0.277 → 0.278 | 0.1996 → 0.1520 → 0.1520 → 0.1668 |
| market crashes | 2006-07 | 0.957 | 0.285 → 0.318 → 0.318 → 0.247 | 0.5060 → 0.4505 → 0.4505 → 0.5453 |
| growth collapses | 2003-22 | 0.106 | 0.087 → 0.084 → 0.084 → 0.084 | 0.0990 → 0.0965 → 0.0965 → 0.0965 |

The outliers (mean p at the December origin, rate in brackets; caught at p ≥ 0.2):

| episode | origin (rate) | t53-noclim | t65-gauges | t66-fix | t66-food |
|---|---|---|---|---|---|
| food 2006 | 2006 (0.418) | 0.500 | 0.550 | 0.530 | 0.524 |
| food 2007 | 2007 (0.313) | 0.102 | 0.236 | 0.243 | 0.268 |
| food 2010 | 2010 (0.114) | 0.229 | 0.210 | 0.210 | 0.210 |
| food 2020 | 2020 (0.493) | 0.053 | 0.121 | 0.143 | 0.161 |
| food 2021 | 2021 (0.500) | 0.057 | 0.154 | **0.189** | 0.126 |
| market crashes 2006 | 2006 (0.957) | 0.281 | 0.287 | 0.287 | 0.250 |
| market crashes 2007 | 2007 (0.957) | 0.289 | 0.348 | 0.348 | 0.251 |
| growth 2007 | 2007 (0.235) | 0.051 | 0.073 | 0.073 | 0.074 |
| growth 2008 | 2008 (0.202) | 0.061 | 0.073 | 0.073 | 0.073 |
| growth 2019 | 2019 (0.554) | 0.068 | 0.078 | 0.078 | 0.078 |

Alerts at 4:1 (`bnm.alerts`, data/runs/logs/alerts-t66-*.txt). Cost per row, Δ = bench − run:

| kind | t65-gauges | t66-fix | t66-food | t66-fix vs t65 | t66-food vs t65 |
|---|---|---|---|---|---|
| food | 0.653 | 0.632 | 0.647 | +0.021 [-0.004, +0.054] | +0.006 [-0.025, +0.039] |
| market crashes | 0.724 | 0.724 | 0.769 | 0 | -0.045 [-0.127, +0.000] |
| pooled | 0.304 | 0.302 | 0.307 | +0.0016 [-0.0003, +0.0043] | -0.0031 [-0.0100, +0.0019] |

Episodes caught: 6 of 22 in every run. Food 2020 and 2021 stay missed in all three: t66-fix issues 0.143 and 0.189 (0.011 short of the threshold at Dec 2021), t66-food 0.161 and 0.126. Growth 2007, 2018 and 2019 are missed in all runs.

Food weights at the year country node (Decembers, score-t66-weights.txt): the same in all three runs. The models are even to 2008, `economy` holds 0.54-1.00 in 2010-13, and the all-inputs model holds 0.99-1.00 from 2015. `:leading` is 0.000 from 2010 in every run. At the food quarter-lead of t66-food, the second set's `:leading` group is under 0.03 from 2007, while all-inputs (which reads it) holds 0.64-1.00 to 2016, then fragility takes over.

### Why: the losses traced (PLAN principle 9)

Traced by replaying the food year node with each model's evidence, weight, issued p and coefficient means at every December (scratchpad t66/foodtrace.clj). Logs: foodtrace-t65.log, foodtrace-t66food2.log, and the market-crash node under both standardizers (mctrace-node.log, mctrace-hist.log).

1. **Food year node: why the gauges' model had zero weight (bnm-11y). A bug, then a mechanism.**
   - *The bug.* bnm.lattice-banking's standardizer reads a column once more than 20 rows are in. A world gauge is one value per origin, repeated at about 165 countries, so it was read from the second origin on, against the spread of two or three Decembers. At Dec 2006, world food12 stood at z +4.91 and food12 × imports at +4.33 against 2003-05 alone. Against its own quarter ends since 1990 the same reading is +1.09. The leading model issued 0.857 against a rate of 0.418 (all-inputs 0.824, the rest 0.5). When that origin resolved (June 2010) the leading model scored -110.0 nats against economy's -97.5, a 12-nat loss in one origin, and its weight went from 0.09 to 0.000. Fixed behind `--lead-std history`, test first: every leading gauge is standardized against its own values at every quarter end from the node's start, read once 20 quarter ends are in.
   - *The mechanism, which the fix does not change.* With the fix the leading model issues 0.68 at Dec 2006 and still loses 9 nats to economy at that origin, and 3-9 nats at most later ones (2014: -70.6 against -58.1; 2021: -43.0 against -34.1). The gauges are world-level, so the model reading them can move the level of every country but cannot rank countries. The all-inputs model reads the same gauges plus domestic inflation, history and the rest, and wins nearly every ordinary origin by ranking. Under `:evidence-at :issue-joint` one origin is one observation, and there are three common-shock origins on record (2006-08). Averaging picks a model, it does not combine the level of one with the ranking of another, so the gauges reach the forecast only through the all-inputs model's coefficients. Those learn from one episode. World food12 falls from the prior's +0.30 to +0.13-0.23. Food12 × imports goes to about 0: 2008 is the counterexample, imports-weighted z -0.7 at a rate of 0.01 after +1.2 at 0.31. LEADING.md's refitted ceiling (0.26-0.28 at Dec 2021) is a static logistic with its own intercept fitted on every row. The node is anchored instead at the current climatology (`:clim-learn :current`, about 0.08 in 2015-19), from which a +1.6 sd gauge at +0.13 cannot reach 0.2. So the ceiling is not reachable by fixing a bug in this node. Verdict: **sequencing**. It needs a weighting that can pool a level model with a ranking model (a log pool or stacking, bnm-56c.2's `:evidence` rule) or a world-level node that learns the common shock's level. Recorded, not done.
2. **Market crashes in t66-food (-0.0152 [-0.0288, -0.0048]; 2007-09 -93 ×1000 per row against t66-fix). The fix exposed a fragility in t65.** `--lead-std` changes market crashes, not just food, because t65's market-crash gains rested on the same standardizer defect.
   - Under the node standardizer the US curve was read from 1983, against the spread of two to four Decembers, and BAA12 from 1989. With those z values the leading model scored 1.6 nats better than in the history run at the origin resolved in 1987, and 1.1 better at 1988's. By 1989 its weight was 0.45, against 0.03 with the history standardizer. Over 1990-2005 the two runs score the leading model within a nat of each other at every origin. But by 2005 the cumulative gap to `down` is 2.0 nats in t65 and 4.6 with the history standardizer. After the forgetting, that leaves the leading model at 0.096 against 0.011 entering 2006.
   - From that difference alone, t65 gives the leading model 0.40-0.57 at 2006-08 and issues 0.348 at Dec 2007; the history run gives it 0.06-0.10 and issues 0.251.
   - The gauges' z values at 2006-08 are the same under both standardizers to ±0.3 (BAA12 Dec 2007 +2.12 against +1.72, VIX12 +2.50 against +2.84).
   - So the 2007-08 forecast turns on about 2.6 nats of evidence earned in 1983-88 from z values standardized against 2-4 Decembers. This is the averaging's weight lock (LOOP-AUDIT 6-7, §12): a weight earned or lost by a few nats decades earlier decides an episode.
   - Verdict: the standardizer fix is right (an implementation bug, fixed test first). The market-crash loss is **sequencing**: the weight lock that makes the 2006-08 catch depend on 1980s noise. It belongs to the weighting step, not to this one.
   - t66-food-v1, whose standardizer began at 1990 and counted rows, lost more (2007-09 -101 ×1000). It also dropped the curve's 1982-89 history, the second bug, fixed in 448322e.
3. **Food Dec 2021 lower in t66-food (0.126 against t66-fix's 0.189). The second set's fertilizer gauge learned the wrong sign from one episode.**
   - Fertilizer prices peaked in 2008, after food: fertilizer z +1.7 at Dec 2008, where the food rate was 0.01. They fell with food in 2009-10.
   - The all-inputs model's fert12 coefficient moved from the prior's +0.10 to -0.12 by 2011 and -0.20 by 2021 (sd 0.16). At Dec 2021, fertilizer z +3.42 therefore lowers the forecast by about 0.7 in log odds.
   - Dec 2020 rises to 0.161 (t66-fix 0.143) through vegetable oils (z +2.64) and the FAO 6-month change (+1.54). That is the in-sample signal the set was chosen for, and it still does not reach 0.2.
   - Verdict: **approach wrong for fertilizer at the year node in this sample.** The one episode on record has fertilizer lagging food, so a 12-month fertilizer change is concurrent-to-lagging there, not leading, and its learned slope is negative. The momentum gauges move 2020 in the right direction but not to the threshold. 2010 is unchanged (0.210), so the feared Dec 2010 false alarm did not happen.
4. **t66-fix's small 2003-06 and 2013-19 differences against t65 (-0.0003, -0.0002, neither significant)** come from the IMF gauge read a month later at the political kinds' quarter and the food year. Nothing to fix: this is the cost of reading on time.

Bugs found and fixed:
- (a) the IMF and US series' availability (bnm-a1e);
- (b) USA finance/dsr_households held two sources, the Fed's dated 4-5 months early (slow-normalize, bnm-a1e);
- (c) the standardizer reading a world gauge from two origins (bnm-11y);
- (d) the first history standardizer's 1990 start and row count (448322e).

Not fixed:
- The IMF index's 30-month staleness. It never binds on disk; LEADING.md "Lookahead audit".
- The IMF index's revisions: first-release 12-month changes differ by up to 0.05.

Verdict:
- **The lookahead fix costs nothing and helps 2020-22.** t66-fix loses no fold, against t65-gauges or t53-noclim, and its alert cost is lower at food (0.632 against 0.653). It is ready for the user's adoption decision. As a correction of a leak it is the honest base; `--real-lags true` is off until adopted.
- **The food-node standardizer fix is correct, but it cannot be adopted alone.** It removes t65's market-crash catch at 2006-08, because that catch rests on 1980s noise through the weight lock. Adopting it needs the weighting step first.
- **The second food set does not pay.** Food +0.0024 is not significant. Fertilizer learned against its prior, and Dec 2020 rises to 0.161 without reaching 0.2. Its 2020-22 numbers are in-sample for the choice of gauges in any case.
- Food 2020-21 and growth 2007-08 and 2019 remain missed in every run.

## 16. At-risk sets and growth discrimination (bnm-96j)

### The bug

A row (kind, place, origin t, window (lo, hi]) is at risk when bnm.lattice-banking/onset-in? returns a value. It left out only rows with a busy month in [t-11, lo]. The catalogues have rules that make more rows impossible:

- once in n years: growth collapses and currency crises once in five, fiscal consolidations once in three (tools/bnm/economic_events.clj, bnm.lattice-banking/currency-crises). The year after an onset is busy, the next ones are not, so a year row whose whole 24-month window falls within five years of the last onset was forecast, trained on and scored though it cannot be positive.
- annual dating: the economic catalogues (growth, currency, inflation, fiscal, sovereign) date every onset in January. The quarter-lead window from a December origin is April to December of the next year, with no January in it, so every December quarter-lead row of these kinds is a certain 0.
- inflation's run rule: an onset is the first year of a run of 40% or more, so a run's later years, and the year after it, cannot start one. The catalogue marks only the onset year busy.

The quarterly food catalogue (once in four quarters, busy three months) and the mechanical catalogues (market crashes, protest and violence surges: 12 months' cool-off, busy the onset's quarter) have rules too, but no window at any scale fits inside them past the busy months. Banking, conflict, coups, wars and sovereign defaults have no rule beyond their busy months: two onsets may come a quarter apart (war onsets are per conflict).

Audit, country rows at December origins (year) and quarter ends (quarter scales), 2003-2022 (all origins 1870-2022 in brackets). No left-out row is positive at any kind or scale, which checks the rules against the catalogues:

| kind | catalogue rule | busy (at-risk exclusion) | year rows left out | quarter-lead | quarter-w2 | half-decade |
|---|---|---|---|---|---|---|
| growth collapses | annual, once in 5 years | 12 months | 341 of 3205 (1027) | 3801 of 12152 | 854 of 11633 | 0 |
| currency crises | annual, once in 5 years | 12 months | 113 of 3262 (499) | 3548 of 12850 | 281 of 12646 | 0 |
| fiscal consolidations | annual, once in 3 years | 12 months | 0 | 2538 of 10127 | 0 | 0 |
| inflation crises | annual, first year of a run of 40%+ | 12 months (not the run) | 15 of 3197 (226) | 3220 of 12710 | 36 of 12667 | 0 (102) |
| sovereign defaults | annual, none | 12 months | 0 | 3327 of 13314 | 0 | 0 |
| food price shocks | quarter ends, once in 4 quarters | 3 months | 0 | 0 | 0 | 0 |
| market crashes, protest and violence surges | quarter starts, 12 months' cool-off | the onset's quarter | 0 | 0 | 0 | 0 |
| banking, conflict, coups, wars | none | spans | 0 | 0 | 0 | 0 |

The quarter-lead counts are mostly the December rows (annual dating); the rest is the refractory.

### The fix

`--at-risk catalogue` (bnm.world-run/at-risk, off by default) gives each catalogue its rule (bnm.kinds/at-risk-rules): the :grid of months it dates onsets on, the :refractory months after an onset, and for inflation the :barred Januaries after every year of 40% or more (bnm.economic-events/inflation-barred, from the same series the catalogue was built from). onset-in? then also leaves out a row unless some month of its window is on the grid, at least the refractory after the last onset at or before lo, and not barred (bnm.lattice-banking/possible-onset?). The at-risk set then is the set of rows the catalogue could make positive. Fixing the catalogues instead (dropping once-in-n) would change what the kinds are: the rules are the sources' (Laeven and Valencia's five-year window) or declustering chosen in advance, and a second collapse within five years is the same episode.

Tests:
- bnm-96j-the-at-risk-set-follows-the-catalogue-s-rule (bnm.lattice-banking-test): without the keys the rows stay as before (the bug, kept); with them the five-year rule, the grid and a barred month each leave out the rows they should and keep the rest.
- bnm-96j-inflation-barred-months: the barred months, and no onset of the rule on one.
- bnm-96j-at-risk-option: nil leaves the catalogues as they were, catalogue adds the rules (the grid by month under --food-outcomes monthly), anything else is refused.
- bnm-96j-every-catalogue-keeps-its-declared-rule (on the data): no onset off its grid, inside its refractory or on a barred month.

### Why the growth-collapse year node does not discriminate (t65-gauges)

Country year rows, December origins 2003-2022 (session scratchpad gdiag.clj, lag.clj, replay.clj):

| p bin | rows | mean p | rate | of them refractory |
|---|---|---|---|---|
| < 0.05 | 180 | 0.034 | 0.050 | 9 |
| 0.05-0.10 | 2389 | 0.078 | 0.131 | 221 |
| 0.10-0.20 | 633 | 0.120 | 0.025 | 111 |
| 0.20-0.30 | 3 | 0.208 | 0.000 | 0 |

Without the 341 refractory rows the 0.10-0.20 bin still realizes 0.031 (522 rows) against 0.145 below it. The refractory rows are a small part of the inversion.

1. **The refractory rows.** By years since the last onset at the origin: 1 year, p 0.078, rate 0 (170 rows); 2 years, p 0.103, rate 0 (171); 10 or more, p 0.082, rate 0.122. The node raises p right after an episode, where the five-year rule forbids an onset. The `history` group (log years since the last onset, counts in 10 and 30 years), which could carry this, holds weight 0.000 from 2003.
2. **No discrimination within an origin.** The mean within-origin AUC is 0.524 over the 17 origins with both outcomes (0.542 without the refractory rows); pooled it is 0.464. The spread of p within an origin is 0.005-0.034 (sd). The 2007-08 and 2018-19 waves are global: 33 of the 2009 onsets and 90 of 2020's.
3. **The level lags the waves.** The mean p per origin correlates with the realized rate at the same origin at -0.19, one and two origins back at -0.35 and -0.38, and four origins back at +0.46. A year row resolves 42 months after its origin (a 24-month window, known 18 months after), so the node learns a wave's level about four years late and issues it in the calm years after: 0.10 at Dec 2003-05, 0.09-0.10 at Dec 2011-12 and 0.107 at Dec 2022, against 0.073-0.081 in the four wave years. Currency crises do the same (+0.85 at four origins back, -0.48 at one); food price shocks lag too (+0.64 at five back).
4. **Which model holds the weight.** `economy` holds 0.43-1.00 of the year country node from 2003 (1.00 from 2011); `leading` holds at most 0.04. A replay of the kind alone with t65-gauges' options (scratchpad replay.clj; its year forecasts equal the run's at all 3205 rows, max |dp| 0) dumps the models' posterior means at each December (standardized gauges, sd in brackets):
   - `economy`: log GDP per head +0.10 (0.04) in 2003, +0.14-0.18 from 2012; growth3 +0.14-0.18 (0.04) throughout; inflation +0.02-0.07 (0.06); food inflation -0.30 to +0.16 (0.11-1.1). Richer countries and faster past growth raise p a little, and the slopes hardly move over twenty years. growth3 and log GDP per head come from Maddison read at its release (--leak-fixes): at Dec 2003-09 the latest published year is 2001, at Dec 2010-12 it is 2008, at Dec 2013-17 2010, at Dec 2018-19 2016 and at Dec 2020-22 2018. The national accounts the node reads are two to eight years old, so they cannot date a collapse; with slopes near 0.15 on a standardized input they spread p within an origin by about ±0.01.
   - `leading`: BAA12 +0.09 to +0.22 (0.11-0.15), curve -0.12 to -0.20, VIX12 +0.02 to +0.16: theory's signs, but the model's weight stays at 0.00-0.04, so the 2007-08 gauges (BAA12 +2.1 and VIX12 +2.5 sd at Dec 2007, §13) do not reach the forecast. This is §12's lock: one origin is one draw, and the leading model has had only the 1990s episodes to earn weight with.
   - `history`: log years since the last onset -0.25 to -0.13 (0.07), onsets in ten years -0.11 to -0.08. The model reads a recent onset as more risk, the opposite of the five-year rule; it holds no weight.

**Verdict.** The growth year node is a lagged climatology. Its level follows the realized rate about four years back, and nothing within an origin separates countries. The refractory rows add to the inverted calibration but do not make it: the inversion is between origins. No bug was found in the node beyond the at-risk set. What would help is a current input, such as WDI's growth per head read at its own publication (the catalogue already chains it after Maddison) or the leading gauges taking weight. Either is a change to the model, recorded here and not made, since it would be chosen after seeing these scores. There is therefore no t68-growth.

### Run: t68-atrisk

t65-gauges' command plus `--at-risk catalogue`, at 2d05fe8 (data/runs/t68-atrisk/README.txt). The suite is green with the change (1387 tests, data/runs/logs/suite-t68-atrisk.log). With the option off, 2026-Q4-r1 reproduces byte for byte (data/runs/logs/repro-r1-atrisk.log, sha bdb361c8…), and so does t65-gauges' own command (t65-gauges-repro-atrisk, every run file identical; run-t65-gauges-repro-atrisk.log). In t68-atrisk, the eight kinds whose rules never bind past their busy months (banking, conflict, coups, food, market crashes, protest and violence surges, wars) are byte-identical to t65-gauges. Only the five annual economic kinds change.

**Comparability.** The fix changes the scored set: 341 growth, 113 currency and 15 inflation year rows leave it (none of them positive), and so do the December quarter-lead rows of the annual kinds. The paired scores below are on the rows both runs issued, which are t68-atrisk's. On its full set, t65-gauges' year Brier is lower than on the shared rows wherever rows were dropped (growth 0.0965 against 0.1069, currency 0.0352 against 0.0362), because it is credited for forecasting certain zeros. Full-set figures are therefore not comparable across the two runs. Logs: data/runs/logs/score-t68-*.txt and alerts-t68-atrisk-vs-t65-gauges.txt.

Year nodes, Brier (+ = t68-atrisk better, 90% intervals resampling countries and years):

| fold | vs t65-gauges | vs t53-noclim |
|---|---|---|
| 2003-06 | +0.0002 [-0.0001, +0.0005] | +0.0040 [+0.0013, +0.0065] |
| 2007-09 | +0.0009 [+0.0001, +0.0019] | +0.0040 [-0.0031, +0.0079] |
| 2010-12 | +0.0000 [-0.0001, +0.0001] | +0.0008 [-0.0015, +0.0030] |
| 2013-19 | +0.0002 [-0.0001, +0.0005] | +0.0071 [+0.0022, +0.0115] |
| 2020-22 | +0.0007 [+0.0002, +0.0013] | +0.0022 [-0.0028, +0.0064] |
| pooled | **+0.0003 [+0.0001, +0.0006] GAIN** | +0.0043 [+0.0022, +0.0067] GAIN |

Log pooled: +0.0012 [-0.0001, +0.0026] against t65-gauges and +0.0109 [+0.0049, +0.0166] against t53-noclim. **No fold loses against either bench.** Quarter nodes against t65-gauges: quarter-lead -0.00005 [-0.0003, +0.0002], quarter-w2 -0.00002 [-0.0001, +0.0000].

Per kind against t65-gauges (bnm.world-score):
- inflation crises +0.0034 [+0.0007, +0.0080] GAIN (log +0.015 GAIN);
- currency crises +0.0011 [-0.0002, +0.0028] (log +0.007 GAIN);
- fiscal consolidations +0.0003 [+0.0000, +0.0006] GAIN;
- growth collapses -0.0003 [-0.0024, +0.0015];
- sovereign defaults -0.0001 [-0.0002, +0.0000] (log -0.0008 [-0.0017, -0.0001], a loss).

By fold (×1000, score-t68-kind-folds.txt):

| kind | 2003-06 | 2007-09 | 2010-12 | 2013-19 | 2020-22 |
|---|---|---|---|---|---|
| currency crises | -1.36 | +0.01 | -0.08 | +0.62 | +8.02 |
| fiscal consolidations | +0.20 | +0.80 | +0.04 | +0.07 | +0.60 |
| growth collapses | +2.62 | **-8.32** | -0.45 | +1.32 | -0.62 |
| inflation crises | +1.00 | **+19.63** | +0.54 | +0.07 | +0.83 |
| sovereign defaults | -0.34 | -0.04 | -0.02 | +0.01 | -0.00 |

Inflation's 2007-09 gain undoes most of the -20.7 against t53-noclim that §12 and §13 carried (the regional lock). Its mean p over 2003-22 falls from 0.030 to 0.022, against a rate of 0.012.

Calibration, country year nodes (each run on its own rows), t65-gauges → t68-atrisk:

| kind | span | rate | mean p | Brier |
|---|---|---|---|---|
| growth collapses | 2003-22 | 0.106 → 0.118 | 0.084 → 0.079 | 0.0965 → 0.1073 |
| growth collapses | 2007-08 | 0.219 | 0.073 → 0.040 | 0.1914 → 0.2030 |
| growth collapses | 2018-19 | 0.557 → 0.580 | 0.080 → 0.087 | 0.4718 → 0.4838 |
| currency crises | 2003-22 | 0.036 → 0.037 | 0.049 → 0.051 | 0.0352 → 0.0351 |
| inflation crises | 2003-22 | 0.012 | 0.030 → 0.022 | 0.0161 → 0.0127 |
| fiscal consolidations | 2003-22 | 0.272 | 0.252 → 0.253 | 0.1974 → 0.1972 |

Market crashes and food are unchanged at every span.

Growth year node in t68-atrisk: pooled AUC 0.464 → 0.493, within-origin AUC 0.524 → 0.549 (17 origins). Mean p correlates with the rate at the same origin at -0.11 and four and five origins back at +0.52 and +0.53 (score-t68-growth-diag.txt). It still does not discriminate.

**Alerts** (p ≥ 0.2, a miss costing 4; against t65-gauges on the shared rows): pooled dcost +0.0008 [-0.0007, +0.0026].
- Inflation crises: +0.0101 [+0.0006, +0.0245] GAIN. Hits 2.6% of onsets against 0%, false alarms 0.4% against 1.3%.
- Currency crises: +0.0060 [-0.0061, +0.0205]. Hits 8.5% against 0%.
- Fiscal consolidations: -0.0048 [-0.0145, +0.0075].
- Growth collapses: -0.0003 [-0.0028, +0.0014], still with no hits.

Episodes: 6 of 21 caught, the same six as t65-gauges.

**The fixed outliers** (mean p at the December origin, rate in brackets), t65-gauges → t68-atrisk:
- Growth: 2007 (0.235) 0.073 → 0.041; 2008 (0.202) 0.073 → 0.038; 2019 (0.571) 0.078 → 0.085. All missed.
- Food, unchanged: 2020 (0.493) 0.121 and 2021 (0.500) 0.154, both missed.
- Market crashes, unchanged: 2006 (0.957) 0.287 and 2007 0.348, both caught.

### Losses traced (PLAN principle 9)

1. **Growth collapses 2007-09, -8.3 ×1000: the lagged frailty, made more persistent.** The issued p at Dec 2006-08 falls from 0.073-0.080 to 0.038-0.052. The year country node's frailty chooses ρ = 0.8 from Dec 2000 in t68-atrisk; t65-gauges kept 0.5 until 2005 (frailty.tsv). So the filtered shocks of the calm origins 2002-05 (-1.4 to -2.3) carry further into the 2007-08 forecasts. A shock is issued only once it is known, 42 months after its origin, so a more persistent ρ carries the calm of 2003-05 into the eve of the 2008 wave. With the refractory rows gone, the calm origins' evidence is no longer diluted by certain zeros, and the persistence that fits the rest of the record wins. This is the lag found in the diagnosis above, not a bug in the fix: every dropped row was a negative the rule forbids. The economy model's weight also falls (0.58 → 0.30 at Dec 2007), to base and world.
2. **Sovereign defaults, log -0.0008.** No year row of the kind leaves the set. The year country node's `down` group (the coarser scale and the region and world ancestors) held 0.08-0.13 of the weight at Dec 2003 and 2013 in t65-gauges and holds 0 in t68-atrisk. The kind's December quarter-lead rows (3327 from 2003) left training and scoring, and they feed the aggregates that group reads. This was not replayed. Its size is a tenth of the gains elsewhere.

Bugs found: the at-risk set (this section). None in the growth node beyond it, and none in the runs.

### Verdict

- **The at-risk set now matches the catalogues.** No row the catalogue could make positive is lost (no positive is left out at any kind or scale, 1870-2022), and the kinds whose rules never bind are byte-identical.
- **On the world, against the base of record:** +0.0003 [+0.0001, +0.0006] GAIN pooled on the shared rows, with no fold loss against t65-gauges or t53-noclim. Inflation and fiscal consolidations gain, and currency crises gain on log. Growth 2007-09 loses (loss 1), and sovereign defaults lose slightly on log.
- **Growth discrimination is not fixed by it,** and was not expected to be. The node's level lags the waves by about four years, and its inputs are years old. The refractory rows were a small part of the inverted calibration.
- **Adoption** is the user's decision. The option is off by default, and the base and the ledger are unchanged.

## 17. Level from world gauges, ranking from places: t69-pool, t69-pool-nolead (bnm-v1y)

§15 loss 1 found that a world gauge can move every country's level but cannot rank countries. The averaging picks a model; it does not combine one model's level with another's ranking. So the gauges reached the forecast only through the coefficients of whichever model held the weight, and that model was chosen for its ranking. §15 loss 2 found that t65's market-crash catch at 2006-08 rested on about 2.6 nats earned in 1983-88 under the defective node standardizer. The correct standardizer (`--lead-std history`) lost the catch to the weight lock.

### Design

docs/RECURSIVE.md step 5a has the design and the comparison, committed in 8737b0f before the code and before any world run. In short:
- **(A), chosen.** The world gauges set the mean of the common shock: the rows of origin t see z_t + β·g_t. β is a static state with the theory priors of LEADING.md "Priors". It is filtered jointly with z once per origin (3d's vector state, augur's `:shared` and `:load`, scored under `:issue-joint`). The gauges leave every model, so every model issues the same level and the averaging chooses among rankers.
- **(B), rejected:** a log pool of a level model and a ranking model.
  - Its pool weight is learned from the same few episodes, so the lock moves from the models to the pool.
  - It counts the level twice, once in each model's intercept.
  - It needs a new pooled predictive in augur.

Two guards came from the design:
- **No σ = 0 candidate where the gauges are.** Without a shock of its own, β·g would be all an origin's rows share, and β would learn once per place (§12's bug).
- **The state is filtered against the all-inputs model's predictive (`:gauges-from :all`), not the base's.** This was found in the planted test, before any real run.
  - The base omits what ranks the places. Against it, a common shift is attenuated on the average log odds (the logistic's omitted-heterogeneity bias).
  - In the planted world β then learned 0.56, against a truth of 0.8 and a prior of 0.6. Against the ranking model it learned 0.69-0.70, and the late log score improved by 0.002.
  - The all-inputs model reads no weight, so C7 holds.

Code: bnm.lattice `:frailty {:gauges {scale [names]} :gauges-from g}`. `bnm.world-run --frailty-gauges true` moves the year node's world gauges into the frailty:
- market crashes and growth collapses: `[:baa12 :us-curve :vix12]`;
- food: `[:world-food12]`.

`:food12-x-imports` varies by country, so it stays a model input. The quarter-lead keeps its gauges as model inputs. Commits 40e872a, 32a9867 and 819ef67.

### Tests (lattice_test bnm-v1y-*, world_run_test bnm-v1y-*)

The planted world:
- 150 places over 41 years;
- a quiet world gauge (sd 0.3) with four episodes (+2.5 three times, -2 once) that moves the level by 0.8 g;
- a transient the gauge does not see (sd 0.4);
- a place input that ranks the places (1.2 per sd), and 20 noise inputs;
- the theory prior on the gauge: 0.6, sd 0.25.

What the tests show:
- **The combination against the averaging.** With models base, world and place, the averaging must choose between level and ranking. Late log score per row:

  | forecast | log score |
  |---|---|
  | the combination | -0.479 |
  | the averaging (place model at 1.00, no level) | -0.506 |
  | the world model alone | -0.568 |
  | the place model alone | -0.508 |

  At the episodes of years 22 and 32, the combination issues 0.468 and 0.477 against rates of 0.52 and 0.61. The averaging stays at 0.25.
- **With an all-inputs model** (it reads both, and is the right model in this world): the combination does as well (-0.479 against -0.479) and beats the averaging (-0.488).
- **Once per origin.** β's variance at the end is 0.00986 at 30 places and 0.00979 at 150 (ratio 1.007).
- **The theory prior holds at the first data.** The shock issued at the first origin is 0.6 g less the transient's half variance, to 1e-9.
- **Off is unchanged.** `:gauges {}` issues the same forecasts as no option. With the option on, the gauges leave the models: the world group's weight is 0.
- **Bad values are refused:** an unknown name, a gauge without a theory prior, σ = 0 only, `:prior :parent`, an empty list, a non-keyword `:gauges-from`.
- **The world-run option** needs `--leading-priors true` and `:frailty`, and moves only the world gauges.

### Runs

Both were run for the three kinds the gauges reach. Under `--without-relations true` the kinds are independent and these options reach no other kind, so the other ten kinds are t66-fix's, copied (data/runs/t69-*/README.txt).
- **t69-pool** = t65-gauges + `--real-lags true --lead-std history --frailty-gauges true`, at 819ef67.
- **t69-pool-nolead** = the same without `--lead-std history`. It shows whether the old standardizer is still needed.

Logs: data/runs/logs/score-t69-*.txt and alerts-t69-*.txt. The scores cover folds, world, calibration and outliers. The paths file has the weights, z, β and the per-kind folds.

Year nodes, Brier (+ = better, 90% intervals):

| fold | t69-pool vs t65-gauges | vs t66-fix | vs t53-noclim | nolead vs t65-gauges | nolead vs t66-fix | nolead vs t53-noclim |
|---|---|---|---|---|---|---|
| 2003-06 | +0.0034 [+0.0002, +0.0069] | +0.0037 [+0.0011, +0.0067] | +0.0073 [+0.0046, +0.0097] | +0.0036 [-0.0003, +0.0074] | +0.0039 [+0.0006, +0.0071] | +0.0074 [+0.0032, +0.0111] |
| 2007-09 | +0.0119 [-0.0023, +0.0176] | +0.0118 [-0.0023, +0.0175] | +0.0150 [-0.0062, +0.0241] | +0.0076 [-0.0016, +0.0113] | +0.0075 [-0.0016, +0.0111] | +0.0107 [-0.0053, +0.0179] |
| 2010-12 | -0.0003 [-0.0017, +0.0010] | -0.0004 [-0.0017, +0.0007] | +0.0006 [-0.0030, +0.0039] | +0.0011 [-0.0004, +0.0026] | +0.0009 [-0.0006, +0.0025] | +0.0019 [-0.0007, +0.0044] |
| 2013-19 | +0.0002 [-0.0007, +0.0014] | +0.0004 [-0.0005, +0.0016] | +0.0071 [+0.0027, +0.0112] | +0.0010 [-0.0003, +0.0028] | +0.0012 [-0.0001, +0.0030] | +0.0079 [+0.0036, +0.0118] |
| 2020-22 | +0.0002 [-0.0021, +0.0024] | -0.0009 [-0.0027, +0.0008] | +0.0018 [-0.0043, +0.0070] | +0.0007 [-0.0022, +0.0033] | -0.0004 [-0.0028, +0.0019] | +0.0023 [-0.0050, +0.0082] |
| pooled | +0.0018 [-0.0000, +0.0039] | +0.0017 [+0.0001, +0.0038] GAIN | +0.0057 [+0.0028, +0.0090] GAIN | +0.0020 [+0.0005, +0.0036] GAIN | +0.0020 [+0.0005, +0.0034] GAIN | +0.0060 [+0.0033, +0.0086] GAIN |

- **Neither run loses a fold against any bench.**
- **Log pooled, all GAIN:**

  | run | vs t65-gauges | vs t66-fix | vs t53-noclim |
  |---|---|---|---|
  | t69-pool | +0.0058 [+0.0012, +0.0108] | +0.0050 [+0.0006, +0.0102] | +0.0154 [+0.0075, +0.0227] |
  | t69-pool-nolead | +0.0069 [+0.0024, +0.0114] | +0.0061 [+0.0018, +0.0101] | +0.0164 [+0.0089, +0.0234] |

- **Per kind against t66-fix (bnm.world-score).** The other ten kinds are identical.

  | kind | t69-pool | t69-pool-nolead |
  |---|---|---|
  | food | +0.0070 [+0.0020, +0.0132] GAIN (log +0.022 GAIN) | +0.0051 [-0.0002, +0.0103] (log GAIN) |
  | market crashes | +0.0105 [-0.0114, +0.0363] | +0.0188 [+0.0004, +0.0384] GAIN |
  | growth collapses | +0.0051 [-0.0031, +0.0173] | +0.0023 [-0.0055, +0.0124] |

Calibration, country year, mean p / Brier (t53-noclim → t65-gauges → t66-fix → t69-pool → t69-pool-nolead; score-t69-calibration.txt):

| kind | span | rate | mean p | Brier |
|---|---|---|---|---|
| market crashes | 2003-22 | 0.178 | 0.326 → 0.277 → 0.277 → 0.304 → 0.278 | 0.1996 → 0.1520 → 0.1520 → 0.1415 → **0.1332** |
| market crashes | 1980-2002 | 0.312 | 0.259 → 0.256 → 0.256 → 0.286 → 0.320 | 0.2395 → 0.2335 → 0.2335 → 0.2264 → 0.2265 |
| market crashes | 2006-07 | 0.957 | 0.285 → 0.318 → 0.318 → 0.463 → 0.431 | 0.5060 → 0.4505 → 0.4505 → 0.2917 → 0.3203 |
| market crashes | 2010-12 | 0.080 | 0.244 → 0.245 → 0.245 → 0.237 → 0.227 | 0.1234 → 0.1128 → 0.1128 → 0.1125 → 0.1054 |
| market crashes | 2018-22 | 0.123 | 0.252 → 0.325 → 0.325 → 0.346 → 0.330 | 0.1296 → 0.1552 → 0.1552 → 0.1741 → 0.1588 |
| food | 2003-22 | 0.154 | 0.183 → 0.237 → 0.238 → 0.229 → 0.224 | 0.1560 → 0.1521 → 0.1519 → **0.1449** → 0.1468 |
| food | 2010-12 | 0.060 | 0.206 → 0.214 → 0.209 → 0.224 → 0.194 | 0.0844 → 0.0868 → 0.0850 → 0.0903 → 0.0793 |
| food | 2020-22 | 0.415 | 0.060 → 0.142 → 0.162 → 0.174 → 0.183 | 0.3716 → 0.3275 → 0.3135 → 0.3040 → 0.3014 |
| growth collapses | 2003-22 | 0.106 | 0.087 → 0.084 → 0.084 → 0.091 → 0.094 | 0.0990 → 0.0965 → 0.0965 → **0.0914** → 0.0942 |
| growth collapses | 2007-08 | 0.219 | 0.056 → 0.073 → 0.073 → 0.118 → 0.070 | 0.1978 → 0.1914 → 0.1914 → 0.1790 → 0.1914 |

Market crashes over 2003-22 now reach LEADING.md 2's stress ceiling (0.1416-0.1456, from a revised series): t69-pool is at it (0.1415) and t69-pool-nolead below it (0.1332). Both are below t62-fixes-seq (0.1363), the best before.

**The outliers** (mean p at the December origin, rate in brackets; caught at p ≥ 0.2; score-t69-outliers.txt):

| episode | origin (rate) | t53-noclim | t65-gauges | t66-fix | t69-pool | t69-pool-nolead |
|---|---|---|---|---|---|---|
| food 2006 | 2006 (0.418) | 0.500 | 0.550 | 0.530 | 0.547 | 0.615 |
| food 2007 | 2007 (0.313) | 0.102 | 0.236 | 0.243 | **0.310** | 0.332 |
| food 2010 | 2010 (0.114) | 0.229 | 0.210 | 0.210 | 0.264 | 0.253 |
| food 2020 | 2020 (0.493) | 0.053 | 0.121 | 0.143 | 0.153 | 0.133 |
| food 2021 | 2021 (0.500) | 0.057 | 0.154 | 0.189 | **0.227 caught** | **0.258 caught** |
| market crashes 2006 | 2006 (0.957) | 0.281 | 0.287 | 0.287 | 0.382 | 0.395 |
| market crashes 2007 | 2007 (0.957) | 0.289 | 0.348 | 0.348 | **0.542** | 0.465 |
| growth 2007 | 2007 (0.235) | 0.051 | 0.073 | 0.073 | 0.108 | 0.079 |
| growth 2008 | 2008 (0.202) | 0.061 | 0.073 | 0.073 | 0.128 | 0.060 |
| growth 2019 | 2019 (0.554) | 0.068 | 0.078 | 0.078 | 0.055 | 0.064 |

**The weights at the year country node** (Decembers; score-t69-paths.txt). The `:leading` group is dormant (weight 0) wherever all its gauges moved to the frailty: market crashes and growth. The rankers hold the node, as before:
- market crashes: `:down` 0.57-0.84 (2000-06), then fiscal 0.64-0.86 (2007-22);
- food: even weights to 2008, economy 0.99 (2010), then all-inputs 0.64-1.00 (2015-22);
- growth: economy 0.83-1.00.

What has changed is that every one of them now issues the level.

**β and the level** at the year country node, filtered at each origin, t69-pool (score-t69-paths.txt):

- **Market crashes.** β learned:

  | gauge | prior | learned |
  |---|---|---|
  | `:baa12` | 0.5 | 0.06-0.17 |
  | `:us-curve` | -0.4 | -0.33 to -0.47 |
  | `:vix12` | 0.25 | 0.37-0.59 |

  β·g at the origin:

  | origin | β·g | reading |
  |---|---|---|
  | 2006 | +0.85 | curve -1.9 |
  | 2007 | +2.07 | BAA +2.1, VIX +2.5 |
  | 2008 | +1.76 | |
  | 2018 | +1.71 | VIX +2.7 |
  | 2020 | +0.81 | |
  | 2022 | +0.79 | curve -2.2 |

- **Food.** β started at its prior of 0.3. It was 0.18 after 2007, 0.50 after 2008 and 0.33 after 2010, and 0.58-0.71 by 2017-21. β·g: +0.34 (2007), +0.51 (2010) and +1.14 (2021, food12 +1.6 sd).
- **Growth.** β learned: `:baa12` 0.0-0.16, `:us-curve` -0.11 to -0.25, `:vix12` 0.23-0.52. β·g: +1.43 (2007), +1.71 (2008) and +1.60 (2018).
- **σ.** The chosen σ is 1.0 almost everywhere. That is the edge of the grid, as in t66-fix at the same nodes (loss 4).

### Alerts at 4:1 (`bnm.alerts`, alerts-t69-*.txt)

Cost per row; Δ = t66-fix's cost − the run's (+ = run cheaper):

| kind | t66-fix | t69-pool | Δ | t69-pool-nolead | Δ |
|---|---|---|---|---|---|
| food | 0.632 | 0.598 | +0.034 [+0.001, +0.067] GAIN | 0.579 | +0.052 [+0.013, +0.098] GAIN |
| growth collapses | 0.424 | 0.377 | +0.047 [-0.079, +0.214] | 0.407 | +0.017 [-0.089, +0.144] |
| market crashes | 0.724 | 0.752 | -0.028 [-0.120, +0.042] | 0.649 | +0.075 [-0.021, +0.169] |
| pooled | 0.302 | 0.298 | +0.004 [-0.009, +0.019] | 0.291 | +0.011 [-0.001, +0.024] |

- **Against t65-gauges, pooled:** t69-pool +0.0057 [-0.0071, +0.0201]; t69-pool-nolead +0.0127 [+0.0007, +0.0256] GAIN.
- **Episodes caught.** t69-pool catches 8 of 22 (11 of them with a rate of at least 0.2), against 6 for t65-gauges and t66-fix. The new catches are food 2021 and growth collapses 2018. t69-pool-nolead catches 7 (food 2021).
- **Still missed:** food 2020 (0.153), growth 2007 (0.108) and growth 2019 (0.055).
- **Growth collapses** now alert at 8.0% of rows, against 0.1% before: 23.9% of onsets, at a 6.1% false-alarm rate.
- **The world node's growth alert cost rises** from 0.150 to 0.350 (three false alarms). These come from the same post-crash and curve readings as loss 1.

### Why: the losses traced (PLAN principle 9)

Per kind and fold against t66-fix, ×1000 Brier per row (score-t69-paths.txt):

| run | market crashes 2013-19 | food 2003-06 | food 2010-12 | growth 2020-22 |
|---|---|---|---|---|
| t69-pool | -15.7 | | -5.3 | -16.8 |
| t69-pool-nolead | | -3.9 | | -20.0 |

None is significant at the fold level.

1. **Market crashes 2013-19 and growth 2020-22: the gauges' known post-crash and 2022 readings, now reaching every model.**

   | node, origin | reading | β·g | issued (t66-fix) | rate |
   |---|---|---|---|---|
   | market crashes, Dec 2018 | VIX12 +2.7 sd, after the Q4 2018 fall | +1.7 | 0.597 (0.490) | 0.213 |
   | growth, Dec 2022 | curve -2.2 sd, the deepest inversion since 1982, then no recession | | 0.226 (0.107) | 0.006 |
   | growth, Dec 2020 | VIX12 +1.3 sd, after the COVID crash | | 0.130 | 0.063 |

   This is §13 loss 1's mechanism. Before, it reached the forecast only through the model that held the weight; now it reaches every model. The sign of every term is theory's. VIX12's β rose from its prior on 2007-08: 0.25 → 0.4-0.6 at market crashes.

   Verdict: **approach, partly.**
   - VIX12 read after a crash is the crash already counted; LEADING.md's prior already called it partly concurrent.
   - The 2022 curve is that gauge's known out-of-sample failure.

   The fix theory suggests was named in §13: VIX12 controlled by the crash's own state, or read only before a crash. It would be chosen after seeing these scores, so it is recorded, not made.

   The same readings give growth collapses 2018 its catch (0.218 against a rate of 0.560). But that window covers 2019-20, the COVID collapses, which no Dec 2018 gauge foresaw. **The catch is a coincidence, not skill**, and it is not counted as evidence for the design.
2. **Food 2010-12 in t69-pool (-5.3).**
   - At Dec 2010, world food12 read +1.5 sd (the 2010-11 spike). β·g was +0.5, and the node issued 0.264 against a rate of 0.114 (t66-fix 0.210). The world spike passed through to few countries' food inflation, as 2008's did after 2007 (§15 loss 1's counterexample).
   - β had moved from 0.50 to 0.33 by the end of 2010 on that origin. It returned to 0.58-0.71 by 2017-21, as 2011 and 2020-21 resolved.
   - Verdict: **approach.** A world food gauge's pass-through differs by episode, and one β per node cannot know which episode will pass through. The country-varying part (food12 × imports) stays with the rankers.
   - Under the node standardizer (nolead) food 2010-12 gains instead (+5.7). Its Dec 2010 gauge reads +1.8 sd at a smaller β (0.38), and it issues lower at Dec 2011 (0.182 against 0.238).
3. **Food 2003-06 in t69-pool-nolead (-3.9).** This is Dec 2006 alone: 0.615 against a rate of 0.418. The node had no resolved outcome, so it issued the uninformed 0.5 lifted by the prior's β·g. The node standardizer reads food12 higher than the history standardizer does (+2.25 against +1.90 at Dec 2007; Dec 2006 is not filtered, so it is not in frailty.tsv). The prior acted as designed, as in §13 loss 3. The 0.5 is the uninformed start (bnm-56c.26).
4. **The frailty's σ at the edge of its grid (not a loss of this step).** The year nodes of all three kinds choose σ = 1.0, the largest value in `:sds`, in t66-fix as here. A wider grid might choose more, and it would move every frailty run since t57, the base of record included. It is recorded, not changed here (bead bnm-02u).

**Is the old standardizer still needed?** No. Under the history standardizer (t69-pool) the 2006-08 market-crash catch no longer depends on the weight lock:
- Dec 2007 issues 0.542, against 0.251 in t66-food and 0.348 in t65-gauges.
- The level comes from β·g whichever model holds the weight (fiscal, 0.73).

t69-pool-nolead scores slightly better pooled (+0.0003 Brier, not significant), with more weight on the curve and less on VIX12. But the node standardizer is the defect §15 fixed, and its scores are no reason to keep it. **t69-pool is the honest candidate.**

Bugs found and fixed in this step:
- (a) Jolt evaluates the argument of `(repeat 0 (f nil))`, so a vector candidate without a slope failed in `slope-diag`. The first test found it, and it is guarded.
- (b) β attenuated under the base reference: a design defect, fixed by `:gauges-from :all` before any real run.

The runs showed no bugs.

### Reproduction

With every option off, the code at 819ef67 reproduces both records:
- **2026-Q4-r1** byte for byte through `bnm.ledger/reproduce-issue!` (data/runs/logs/repro-r1-pool.log, forecasts sha bdb361c8…).
- **The base of record, t65-gauges.** Its command, run for food, market crashes and growth collapses (t65-repro-pool), gives forecasts, weights, preds and frailty identical to t65-gauges' (data/runs/logs/repro-t69-default.txt). The other kinds do not reach the changed code.

The ledger and golden tests pass, and the whole suite is green: 1388 tests, 0 failures (data/runs/logs/suite-t69.log).

### Verdict

- **The combination does what §15 asked.**
  - The level from the world gauges reaches every model, learned once per origin from the theory priors.
  - The averaging chooses among rankers.
  - In the planted world it beats the averaging and each single model by 0.027 nats a row or more.
- **On the world.**
  - t69-pool loses no fold against t65-gauges, t66-fix or t53-noclim.
  - It gains pooled against t66-fix (Brier +0.0017 [+0.0001, +0.0038]; log +0.0050 GAIN) and against t53-noclim (+0.0057).
  - Against t65-gauges it gains on the log score (+0.0058 GAIN), with Brier +0.0018 [-0.0000, +0.0039].
  - It gains food (+0.0070 GAIN).
- **The episodes.**
  - It reaches market crashes 2006-07 under the correct standardizer: 0.382 and 0.542, Brier 0.4505 → 0.2917.
  - It catches food 2021 (0.227), and issues 0.310 for food 2007 at a rate of 0.313.
  - It moves growth 2007-08 from 0.073 to 0.108 and 0.128, short of 0.2.
- **The cost.** False alarms from VIX12 after crashes and from the 2022 curve (loss 1). These are §13's known approach limits, now reaching every model.
- **`--lead-std history` can now be adopted with it:** the weight lock no longer decides the 2008 crash.
- **Adoption** is the user's decision. Every option stays off by default.

## 18. Frailty grid and climatology prior: t74-sigma, t75-clim (bnm-02u, bnm-56c.26)

Two tests on the base of record, t71-stack, both approved before any run. Neither passes, so the combined run (t76-both) was not made.

### A. The σ grid past 1 (bnm-02u)

Every year node's frailty chose σ = 1.0, the top of the default `:sds` (§16 loss 4, §17 loss 4). The design is docs/RECURSIVE.md step 3e, written and committed (941f650) before the run:
- `:frailty {:sds :wide}` = [0, 0.25, 0.5, 1, 1.5, 2, 3], every non-zero σ at the same 2 nats. The default is unchanged.
- Above σ = 1 the five-point Hermite rule errs by up to 10% in the forecast at σ = 3, and Laplace's marginal by up to 0.07 nats an origin, toward the larger σ on quiet origins. So a state above 1 is integrated by twenty points and its candidate scored by adaptive Gauss-Hermite. At σ ≤ 1 both are as before.
- Tests (lattice_test bnm-02u-*): the grid; the twenty-point rule's moments; the forecast at σ = 3 within 0.2% of a 4000-step trapezoid from base log odds −8 to 2; the score within 0.002 nats on one row, quiet and busy batches and q > 0; Laplace and five points unchanged at σ ≤ 1; a planted shock of sd 3 chooses 1.0 on the default grid and above 1 on the wide one; no shock still chooses 0. Suite: 1398 tests, 0 failures (data/runs/logs/suite-t74.log).

**t74-sigma** = t71-stack's command with `:frailty {:sds :wide}`, all 13 kinds (data/runs/logs/run-t74-sigma.log).

**σ chosen** at the year country node, 2003-22 (t71-stack: 1.0 at all of these; score-t74-sigma-by-node.txt has every node and scale):

| kind | t74-sigma (ρ) |
|---|---|
| growth collapses | 3.0 at every origin since 1874 (ρ 0.8) |
| food | 3.0 (2008-19, ρ 0 to 2017), 2.0 (2020-21) |
| market crashes | 2.0 (ρ 0) |
| banking crises | 1.5 (ρ 0.8; 2.0 in 1995-98) |
| coup | 1.0 since 1979; 3.0 in 1877-1939, 2.0 and 1.5 after |
| sovereign defaults, inflation | 1.0 |
| fiscal consolidation, conflict, war, protest, violence, currency | as t71-stack (0-1.0) |

The quarter country nodes moved to 1.5-2.0 almost everywhere. So the grid did truncate. But growth collapses and food now sit at the new top, 3.

**Scores against t71-stack**, year nodes (90% intervals; score-t74-folds/world-vs-t71-stack.txt):

| fold | Brier | log |
|---|---|---|
| 2003-06 | -0.0006 [-0.0058, +0.0033] | -0.0001 [-0.0119, +0.0102] |
| 2007-09 | -0.0073 [-0.0104, +0.0016] | -0.0148 [-0.0204, +0.0029] |
| 2010-12 | +0.0021 [-0.0002, +0.0041] | +0.0050 [-0.0025, +0.0117] |
| 2013-19 | +0.0029 [+0.0016, +0.0048] | +0.0085 [+0.0035, +0.0149] |
| 2020-22 | -0.0026 [-0.0064, +0.0010] | **-0.0222 [-0.0350, -0.0068]** |
| pooled | +0.0006 [-0.0015, +0.0023] | +0.0005 [-0.0054, +0.0063] |

No pooled gain, and the log score loses 2020-22. **Not accepted.** By kind (Brier): market crashes +0.0138 [-0.0114, +0.0363], food -0.0078 [-0.0201, +0.0013], sovereign +0.0005 GAIN, inflation +0.0003 GAIN, banking -0.0002 (log -0.0027, a loss), growth +0.0004 (score-t74-kind-folds.txt).

**Alerts at 4:1** (cost per row, + = t74 cheaper): market crashes +0.234 [+0.108, +0.379] GAIN, food -0.057 [-0.153, +0.018], growth -0.015, fiscal -0.018, pooled +0.0114 [-0.0028, +0.0255]. Episodes caught: 7 of 21, against 8. Lost: food 2021. Market crashes now alert on 50.8% of rows (82.3% before), at a 44.7% false-alarm rate.

### B. The climatology prior (bnm-56c.26)

`--clim-prior kinds` (7ad4263, opt-in): a node with nothing of its own resolved takes the resolved counts of the other kinds at its scale and level, instead of an even 0.5. It reads the other kinds' state, so all 13 kinds were run. **t75-clim** = t71-stack's command + `--clim-prior kinds`. The forecasts of banking, conflict, fiscal, growth, sovereign and war are byte-identical to t71-stack's. Their catalogues start in the 1870s with every other kind's, so their nodes never issue before a resolved outcome while another kind has one. Coup, currency, food, inflation, market crashes, protest and violence change.

t52a-climprior's runaway (food year p 0.98 at 2012) does not recur. It was the intercept learned against the low prior offset, and `:clim-learn :current` (bnm-56c.27, in the base since) re-anchors those rows.

| fold | Brier | log |
|---|---|---|
| 2003-06 | +0.0081 [+0.0041, +0.0120] | +0.0182 [+0.0085, +0.0283] |
| 2007-09 | -0.0007 [-0.0015, +0.0009] | -0.0017 [-0.0042, +0.0023] |
| 2010-12 | **-0.0005 [-0.0008, -0.0001] LOSS** | -0.0013 [-0.0022, -0.0002] |
| 2013-19 | -0.0003 [-0.0007, +0.0001] | -0.0012 [-0.0025, +0.0002] |
| 2020-22 | **-0.0031 [-0.0041, -0.0020] LOSS** | -0.0119 [-0.0169, -0.0060] |
| pooled | +0.0011 [-0.0005, +0.0030] | +0.0015 [-0.0024, +0.0065] |

**Fails the fold rule** (2010-12, 2020-22). By kind (Brier): food +0.0130 [-0.0029, +0.0303], market crashes +0.0023, violence -0.0009, inflation -0.0004 (log -0.0044), others within ±0.0002 (score-t75-kind-folds.txt). Alerts: pooled +0.0035 [-0.0055, +0.0140]; 7 episodes caught, against 8. Lost: food 2006, whose catch at 0.547 was the uninformed 0.5.

### Calibration and the outliers

Country year, December origins, mean p / Brier (score-t74-t75-outliers-calibration.txt):

| kind | span | rate | t71-stack | t74-sigma | t75-clim |
|---|---|---|---|---|---|
| market crashes | 2003-22 | 0.178 | 0.304 / 0.1415 | 0.216 / **0.1277** | 0.303 / 0.1392 |
| market crashes | 2006-07 | 0.957 | 0.463 / 0.2917 | 0.337 / 0.4287 | 0.472 / 0.2798 |
| market crashes | 2010-12 | 0.080 | 0.237 / 0.1125 | 0.167 / 0.0906 | 0.246 / 0.1167 |
| market crashes | 2018-22 | 0.123 | 0.346 / 0.1741 | 0.247 / 0.1262 | 0.361 / 0.1813 |
| food | 2003-22 | 0.154 | 0.229 / 0.1449 | 0.189 / 0.1527 | 0.152 / **0.1319** |
| food | 2003-06 | 0.209 | 0.493 / 0.2390 | 0.493 / 0.2390 | 0.186 / **0.1590** |
| food | 2010-12 | 0.060 | 0.224 / 0.0903 | 0.183 / 0.0798 | 0.224 / 0.0903 |
| food (carried calm) | 2020-22 | 0.415 | 0.174 / 0.3040 | 0.060 / 0.3697 | 0.114 / 0.3343 |
| growth | 2003-22 | 0.118 | 0.092 / 0.0999 | 0.119 / 0.0995 | = t71 |
| growth (carried calm) | 2007-08 | 0.219 | 0.119 / 0.1790 | 0.179 / 0.1707 | = t71 |
| banking | 2003-22 | 0.032 | 0.045 / 0.0322 | 0.046 / 0.0324 | = t71 |
| banking (carried calm) | 2006-07 | 0.158 | 0.024 / 0.1496 | 0.021 / 0.1506 | = t71 |

| episode (rate) | t71-stack | t74-sigma | t75-clim |
|---|---|---|---|
| food 2006 (0.418) | 0.547 | 0.547 | 0.238 |
| food 2007 (0.313) | 0.310 | 0.310 | 0.310 |
| food 2010 (0.114) | 0.264 | 0.264 | 0.264 |
| food 2020 (0.493) | 0.153 | 0.053 | 0.076 |
| food 2021 (0.500) | 0.227 | 0.060 | 0.167 |
| market crashes 2006 (0.957) | 0.382 | 0.276 | 0.416 |
| market crashes 2007 (0.957) | 0.542 | 0.398 | 0.528 |
| growth 2007 (0.235) | 0.111 | 0.165 | 0.111 |
| growth 2008 (0.202) | 0.129 | 0.193 | 0.129 |
| growth 2019 (0.571) | 0.055 | 0.108 | 0.055 |

The carried calms: t74 moves growth 2007-08 toward the rate (0.119 → 0.179), but it carries food's calm deeper into 2020-22 and leaves banking 2006-07 as it was. t75 leaves growth and banking alone (identical) and also carries food's calm further.

### Why: the losses traced (PLAN principle 9)

1. **t74: σ is a level knob through the half variance (food 2020-22 -0.066, market crashes 2007-09 -0.102, and the calm-year gains).** Step 3e's table predicted this. The shift applied is z − σ²/2, so the expected odds are the base's, but in probability a non-rare base is deflated: 0.20 → 0.169 at σ = 1, 0.102 at σ = 2 and 0.046 at σ = 3.
   - The year nodes issue 24 months plus the lag after their last filtered origin. Where the chosen ρ is 0 (market crashes at every origin since 2003, food in 2008-17), the issued prior is the stationary N(−σ²/2, σ²) whatever was filtered. The frailty then brings no information to the forecast, only the deflation and the spread. In t71-stack this is already true at σ = 1 (market crashes ρ 0 throughout), only milder.
   - The score prefers the larger σ because the deflation fits the calm years, which are most of the origins. Market crashes 2010-12 0.1125 → 0.0906 and 2013-19 +0.036, against the 2006-07 crash: 0.382/0.542 → 0.276/0.398, Brier 0.29 → 0.43.
   - Food: σ = 3 from 2008. The filtered state sits at m ≈ +3 for 2013-19 (applied m − 4.5 ≈ −1.5: a persistent calm level that a ρ = 0 transient cannot carry). By Dec 2020 the node issues from σ = 3, ρ = 0.8, the 2018 state run forward: shift about −2.7 with sd 2.3, so 0.053 against a rate of 0.493.
   - Growth's year country node at σ = 3 from the first origin is the opposite case. Growth is rare at the year (0.1), so the deflation is small, and the spread lifts 2007-08 and 2019 (0.111 → 0.165, 0.055 → 0.108). But it loses 2003-06, 2010-12 and 2020-22 (Brier LOSS in each, -0.003 to -0.008).
   - Banking (log -0.0027): σ 1.5 with ρ 0.8 carries the 2003-04 calm into 2006-07 harder (0.024 → 0.021), §7's persistence.

   Verdict: **not a code bug; a defect of the mean-one rule that the wide grid exposes** (bead bnm-0fe). With σ ≤ 1 the knob is small. Past 1 the grid chooses σ for its level, not for the shock, and a top at 3 is chosen again. The fix is a shift with mean one in probability (place-dependent, through the quadrature), or a level state for the calm, or both. It changes the default at every σ, so it needs a decision and is not made here.
2. **t75, food 2020-22 (-0.030) and 2013-19: the year-quarter loop.** The prior lowers the year node's 2003-06 forecasts from 0.5 to 0.17-0.24 (food 2003-06 +0.080 GAIN, the bug's fix). The quarter-lead node takes its offset from the year's downscaled forecast, so its intercept is now learned against a 0.15-0.2 offset instead of 0.4-0.5, and it is less negative.
   - With 2007's quarter shock (rate 0.26) in it, quarter-lead issues 0.11-0.13 through the 2008-13 calm (rates 0.01-0.06), against t71-stack's 0.03-0.06.
   - t71-stack's calm quarter was right for a wrong reason: an intercept pushed down by the uninformed year 0.5.
   - The year node's all-inputs model reads the quarter state (`:up`), so it issues higher in the calm. It loses weight to economy (2019: all-inputs 0.19, against 0.64 in t71-stack). Its year frailty chooses ρ 0.8 with a lower state in 2015-21, and Dec 2020 issues 0.076 against 0.153.

   Verdict: **approach.** The quarter node learns a level against a downscale it cannot separate from its own intercept (bnm-56c.26's note named this loop). No bug.
3. **t75, market crashes 2010-12 and 2020-22 (-0.004, -0.010), inflation 2007-09 (-0.004), currency 2003-06: the averaging's path.** These kinds' catalogues start in the 1960s-80s, so their nodes issued decades of rows before their first outcome. The other kinds' prior changes those rows' offsets, so it changes the models' evidence at those rows and hence the weights for decades.
   - Market crashes 2005: `:down` 0.51 and fiscal 0.43, against 0.75 and 0.21.
   - Inflation 2008: exposure 0.48 and all-inputs 0.40, against all-inputs 0.97; 2007-08 issues 0.066/0.052 against 0.038/0.024 at a rate of 0.01.
   - The same path also gives market crashes 2003-06 +0.025 GAIN.

   Verdict: **sequencing.** The weight-lock path (§7) amplifies any early change. No bug.

Bugs: none found in either option. The forecast's integral and the candidate's score were both checked against fine quadrature, and the vector candidate's one-dimensional marginal matches augur's vector Laplace to 1e-15 (and departs from quadrature by up to 0.07 nats at σ = 3, as the scalar does).

### Reproduction

- **t71-stack.** t75-clim was run on this code with the default grid. Its six unchanged kinds are byte-identical to t71-stack, banking (the scalar frailty) and growth collapses (the gauged vector frailty at the year node) among them. The new code is reached only through a state above σ = 1, which the default grid cannot hold.
- **2026-Q4-r1.** Its command has no `:frailty`, so `with-frailty` and `shared-ll` are unreachable.
- **The suite,** with the ledger and golden tests: 1398 tests, 0 failures.

### Verdict

- **A (t74-sigma).** The grid did truncate: the year nodes move to 1.5-3. But the larger σ is chosen as a calm-level knob through the half variance, not for the shocks. It gains the calm years and market crashes' alerts, and loses the 2006-07 crash, food 2020-22 and the log score in 2020-22, with no pooled gain. Not accepted. The finding for the base of record: at ρ = 0 the year frailty adds no information to the forecast, only a deflation (σ = 1: 0.20 → 0.17). The mean-one fix (bnm-0fe) comes before a wider grid can be judged.
- **B (t75-clim).** It removes the uninformed 0.5 (food 2003-06 Brier 0.239 → 0.159, food 2003-22 0.1449 → 0.1319). It fails the fold rule in 2010-12 and 2020-22, through the year-quarter loop at food and the averaging's path at the late-catalogue kinds. Not accepted.
- **t76-both** was not run: neither passes.
- Both options stay off by default. Adoption is the user's decision.

## 19. Frailty centred on the rate: t77-pmean, t78-pmean-wide (bnm-0fe, bnm-02u)

§18 found that the frailty's shift z − σ²/2 keeps the odds multiplier at one, so it deflates a common kind's probability, and that a large σ was being chosen as a calm-level knob. The frailty's design (docs/RECURSIVE.md 3b) says the shock leaves the expected rate as it is, so this was reclassed as a bug (bnm-0fe). The fix is docs/RECURSIVE.md step 3f, written and committed (ac6cba6) before any run.
- `:frailty {:centre :rate}`. Each place's shift is the state's mean plus c, where c solves E[F(r + c + √(r_v + v_z) Z)] = E[F(r + √r_v Z)] on the row's own probability curve F. v_z is the transient's stationary variance. N(r, r_v) is the part that is not centred: a level, or the gauges' β·g with its uncertainty. The same c is applied in the issued forecast (F the node's model average), in the learning rows' offsets (the shared effect is the state's own mean), and in the filter and candidate scores (F the `:from` model's predictive, with each candidate's own v_z). If only the forecast were centred, the filter would carry the old correction in its mean. The default `:odds` is unchanged.
- The rule changes the shift at σ = 1 too. Rows at p = 0.03, 0.10 and 0.26 (q = 0) take c = −0.45, −0.37 and −0.21, against −0.5 under the odds rule. With the model's own predictive variance q = 2 they take −0.35, −0.29 and −0.16, since MacKay's probit scales the shock by k < 1. At σ = 1.5 the same rows take −0.97, −0.76 and −0.41, against −1.125.
- Tests (lattice_test bnm-0fe-*):
  - The rate shift's predictive equals the base to 1e-6 for bases 0.01, 0.12, 0.5 and 0.9 at σ 0.25, 1 and 3, also with q > 0 and a part not centred, and is within 0.2% of a fine trapezoid.
  - With nothing filtered, the forecasts equal those without the frailty to 1e-6, for the scalar state and the slope at every base and σ, and for the gauges' state (unit level, g in {−1.5, 0, 2}). The odds rule fails this for a common base.
  - The prior's entries carry no half variance: a level is added as it stands, and a slope's place takes v_z = σ² + σ_u²|e|².
  - `:centre :odds` is byte-identical to the default; bad values are refused.
  - Every form (scalar, level, slope, parent, finer, gauges) runs and still finds its planted world.
  - A planted common kind (base 0.4, no shock, σ held at 2): under the odds rule the base's intercept learns +1.4 to undo the half variance (−2), against −0.4 under the rate rule. So the odds rule's deflation is not always visible as a level: it moves into the intercept, which then measures the chosen candidate's size and not the departure from the climatology.
  - Suite: 1404 tests, 0 failures (data/runs/logs/suite-t77.log).
- Reproduction with the option off: 2026-Q4-r1 byte for byte through `bnm.ledger/reproduce-issue!` (data/runs/logs/repro-r1-pmean.log, forecasts sha bdb361c8…). t71-stack's command rerun for market crashes, food and banking (t71-repro-pmean) gives forecasts.tsv, frailty.tsv and weights.tsv byte for byte.

**Runs.** The frailty is at every node of every kind, so all 13 kinds were run. Both runs use t71-stack's command plus the frailty option:
- **t77-pmean**: `:frailty {:centre :rate}` (22 min).
- **t78-pmean-wide**: `:frailty {:centre :rate :sds :wide}` (40 min).

**σ chosen at the year country node, 2003-22** (score-t77-t78-outliers-calibration.txt):

| kind | t71-stack | t74-sigma (odds, wide) | t77-pmean | t78-pmean-wide |
|---|---|---|---|---|
| growth collapses | 1.0 ρ 0.8 | 3.0 | 1.0 ρ 0.8 | 1.5 (1.0 in 2008, 2017-18) ρ 0.8 |
| food | 1.0, ρ 0-0.8 | 3.0 then 2.0 | 1.0, ρ 0.8 from 2012 | 3.0 (2008-13), 2.0 (2014-19), 1.5 (2020-21), ρ 0.8 from 2012 |
| market crashes | 1.0 ρ 0 | 2.0 ρ 0 | 1.0 ρ 0 | 1.5 ρ 0 |
| banking | 1.0 ρ 0.8 | 1.5 | 1.0 ρ 0.8 | 1.5 ρ 0.8 |
| inflation | 1.0 ρ 0.95 | 1.5 in 2006-09 | as t71 | 1.5 in 2008 |
| the other eight | | as t71 | as t71 | as t71 |

Under the rate rule the wide grid no longer runs to its top. Growth stops at 1.5 instead of 3 and market crashes at 1.5 instead of 2, and food leaves 3 after 2013. So t74's σ = 3 was the half-variance knob, as §18 traced. Some year nodes still choose above 1, so the default grid's top of 1 still truncates them.

**Scores against t71-stack**, year nodes (90% intervals; score-t77/t78-folds/world-vs-t71-stack.txt):

| fold | t77 Brier | t77 log | t78 Brier | t78 log |
|---|---|---|---|---|
| 2003-06 | +0.0010 [-0.0014, +0.0031] | +0.0018 [-0.0038, +0.0069] | +0.0002 [-0.0017, +0.0019] | -0.0014 [-0.0063, +0.0029] |
| 2007-09 | +0.0003 [-0.0003, +0.0007] | +0.0005 [-0.0012, +0.0025] | -0.0000 [-0.0011, +0.0006] | -0.0015 [-0.0052, +0.0015] |
| 2010-12 | **-0.0015 [-0.0023, -0.0006] LOSS** | -0.0041 [-0.0065, -0.0013] | **-0.0021 [-0.0033, -0.0006] LOSS** | -0.0062 [-0.0099, -0.0016] |
| 2013-19 | -0.0002 [-0.0006, +0.0003] | -0.0002 [-0.0016, +0.0017] | -0.0003 [-0.0012, +0.0010] | -0.0014 [-0.0042, +0.0023] |
| 2020-22 | -0.0009 [-0.0024, +0.0005] | -0.0025 [-0.0074, +0.0024] | +0.0000 [-0.0013, +0.0013] | +0.0043 [-0.0019, +0.0105] |
| pooled | -0.0002 [-0.0009, +0.0005] | -0.0006 [-0.0025, +0.0014] | -0.0005 [-0.0011, +0.0003] | -0.0016 [-0.0038, +0.0009] |

Both runs fail the fold rule in 2010-12 and have no pooled gain. **Neither is accepted.** By kind (Brier, score-t77/t78-kind-folds.txt):
- t77: market crashes -0.0021 (LOSS in 2010-12, 2013-19 and 2020-22; +0.016 in 2003-06 and +0.007 in 2007-09), food -0.0020 (LOSS in 2003-06 and 2010-12), growth +0.0009 (LOSS in 2003-12 and 2020-22, +0.0056 in 2013-19), sovereign -0.0002 (LOSS), banking -0.0001 (LOSS in 2010-22), fiscal +0.0008.
- t78: food -0.0025, growth -0.0022 (log -0.0135), market crashes -0.0019, banking -0.0005 (LOSS in every fold from 2007), sovereign -0.0003 (LOSS), fiscal +0.0011, coup +0.0003.

**Alerts at 4:1** (cost per row, + = cheaper than t71-stack; alerts-t77/t78-vs-t71-stack.txt):
- t77 pooled -0.0031 [-0.0067, +0.0006]: market crashes -0.021, growth -0.013, food -0.010, fiscal +0.008.
- t78 pooled **-0.0087 [-0.0147, -0.0022] LOSS**: growth -0.046 LOSS, market crashes -0.045 LOSS, food -0.024, coup +0.006.
- Both catch the same 8 of 21 episodes as t71-stack. Food 2020 and growth 2019 are still missed.

**Calibration and outliers**, country year, December origins, mean p / Brier:

| kind | span | rate | t71-stack | t77-pmean | t78-pmean-wide |
|---|---|---|---|---|---|
| market crashes | 2003-22 | 0.178 | 0.304 / 0.1415 | 0.320 / 0.1436 | 0.318 / 0.1434 |
| market crashes | 2006-07 | 0.957 | 0.463 / 0.2917 | 0.493 / **0.2605** | 0.476 / 0.2795 |
| market crashes | 2010-12 | 0.080 | 0.237 / 0.1125 | 0.259 / 0.1220 | 0.270 / 0.1228 |
| market crashes | 2018-22 | 0.123 | 0.346 / 0.1741 | 0.366 / 0.1863 | 0.358 / 0.1766 |
| food | 2003-06 | 0.209 | 0.493 / 0.2390 | 0.497 / 0.2416 | 0.497 / 0.2416 |
| food | 2010-12 | 0.060 | 0.224 / 0.0903 | 0.236 / 0.0965 | 0.236 / 0.0967 |
| food (carried calm) | 2020-22 | 0.415 | 0.174 / 0.3040 | 0.184 / 0.3068 | 0.156 / 0.3043 |
| growth | 2003-22 | 0.118 | 0.092 / 0.0999 | 0.102 / 0.0990 | 0.111 / 0.1021 |
| growth (carried calm) | 2007-08 | 0.219 | 0.119 / 0.1790 | 0.112 / 0.1816 | 0.088 / 0.1870 |
| growth | 2010-12 | 0.052 | 0.084 / 0.0518 | 0.098 / 0.0540 | 0.127 / 0.0587 |
| growth | 2020-22 | 0.047 | 0.141 / 0.0590 | 0.166 / 0.0659 | 0.148 / 0.0593 |
| banking | 2003-22 | 0.032 | 0.045 / 0.0322 | 0.046 / 0.0323 | 0.050 / 0.0327 |
| banking (carried calm) | 2006-07 | 0.158 | 0.024 / 0.1496 | 0.024 / 0.1492 | 0.023 / 0.1495 |
| banking | 2008-10 | 0.024 | 0.086 / 0.0283 | 0.088 / 0.0286 | 0.097 / 0.0298 |

| episode (rate) | t71-stack | t77-pmean | t78-pmean-wide |
|---|---|---|---|
| food 2006 (0.418) | 0.547 | 0.552 | 0.552 |
| food 2007 (0.313) | 0.310 | 0.308 | 0.308 |
| food 2010 (0.114) | 0.264 | 0.262 | 0.262 |
| food 2020 (0.493) | 0.153 | 0.117 | 0.131 |
| food 2021 (0.500) | 0.227 | 0.269 | 0.215 |
| market crashes 2006 (0.957) | 0.382 | 0.433 | 0.397 |
| market crashes 2007 (0.957) | 0.542 | 0.553 | 0.552 |
| growth 2007 (0.235) | 0.111 | 0.111 | 0.101 |
| growth 2008 (0.202) | 0.129 | 0.113 | 0.075 |
| growth 2019 (0.571) | 0.055 | 0.059 | 0.060 |

The carried calms do not lift. Growth 2007-08 falls further (0.119 → 0.112 → 0.088). Banking 2006-07 does not move. Food 2020-22 rises slightly in t77 (0.174 → 0.184) and falls in t78 (0.156).

### Why: the losses traced (PLAN principle 9)

1. **Calm years at market crashes, food and growth (2010-12 in both runs; market crashes 2013-22).** These are rows the models already over-forecast. Market crashes 2010-12 issue 0.237 against a rate of 0.080 in t71-stack, food 2010-12 0.224 against 0.060, growth 2020-22 0.141 against 0.047. The odds rule's −σ²/2 was a fixed downward correction applied at every origin, whatever the frailty had filtered. The rate rule removes it, so these forecasts rise by about 0.01-0.025.
   - The frailty itself sees the calm. Market crashes' filtered z is −1.4 to −1.7 at every origin from 2012 to 2018 in both rules (frailty.tsv). But the year node chooses ρ = 0, so the forecast discards it. It issues 24 months plus the lag after its last filtered origin, and at ρ = 0 the issued prior is the stationary N(0, σ²) whatever was filtered.
   - Food 2008-10 is the same case: ρ = 0, σ = 1.
   - Growth's carried shocks at ρ 0.8 (the 2009 and 2019 episodes, z +0.6 and +2.6) lift the following calm years. Under the rate rule a carried shock is not offset by a deflation.
   - Verdict: **not a bug.** The rate rule does what the design says, and the tests pin it. The odds rule's deflation was hiding a calm-level gap, as §18 found at large σ. The gap is a persistent level that an AR(1) shock, filtered 24-36 months behind the forecast, cannot carry. That is step 3c's level, which failed to carry calms for the same lag (§8), or a regime (step 5). The calm years were scored better under the odds rule for a wrong reason.
2. **Food 2003-06 (LOSS in both, -0.0026).** These are the uninformed year forecasts at 0.5 (§18 B). With nothing filtered, the odds rule issued 0.493 and the rate rule issues the 0.5 the models give, so this is the deflation's removal on an uninformed start. Verdict: **not a bug.** The fix is the climatology prior (bnm-56c.26), already a separate option.
3. **Banking (t78, every fold from 2007, log -0.004) and sovereign defaults (both, -0.0002).** These kinds are rare, so the rows sit where the two rules nearly agree. But the year models' predictive variance is large (q around 2), MacKay's probit scales the shock by k < 1, and the rate shift is about −k σ²/2: −0.35 against −0.5 at p = 0.03 and q = 2. Banking at σ 1.5 and ρ 0.8 also carries its shocks further (2008-10: 0.086 → 0.097 against a rate of 0.024). Verdict: **not a bug.** The rate rule centres the predictive the node actually issues. The odds rule's extra deflation at large q had been working as a calm correction there too.
4. **t78's alerts (growth -0.046, market crashes -0.045).** Higher calm forecasts cross 0.2 more often. Market crashes alert on 90% of rows (86% in t77, 82% in t71-stack) at a 90% false-alarm rate, and growth's false alarms rise from 6.4% to 10.6%. These are the same calm rows as loss 1. No bug.
5. **Gains.** Market crashes 2006-07 (t77: Brier 0.2917 → 0.2605; 2006 0.382 → 0.433) and the 2003-09 folds at market crashes, and food 2021 (0.227 → 0.269). An episode after a calm is no longer deflated.

### Verdict

- The bug is fixed behind `:centre :rate`, tested, and byte-identical when off. The design (docs/RECURSIVE.md step 3f) applies the centring to the forecast, the learning rows and the filter alike.
- Neither run is accepted: both fail the fold rule in 2010-12, with no pooled gain, and t78 loses the alert cost.
- The traced losses are calm years whose over-forecast the odds rule's deflation had masked. They are not a defect of the centring.
- For bnm-02u: centred on the rate, the wide grid no longer runs to its top (growth 1.5, market crashes 1.5, food leaving 3). The wide grid's σ = 3 was the half-variance knob. A wider grid is now a fair test, but it does not pay on its own.
- What the calm years need is a level that reaches the forecast within the information lag: step 3c's level with a fresher source, or step 5's regime. `:centre :rate` should come with it, so that the level is not counted against a hidden deflation. The option stays off by default; adoption is the user's decision.

## Dated credit for banking: t79-bis (bnm-9vm option A)

13 November 2026, branch bis-credit. The check on bnm-9vm found JST's credit-family inputs far from the agencies' own series (corr 0.69-0.91, 14-46% of country-origins more than 0.5 sd apart), because of JST's compilation, not revisions. House prices agree and stay on JST. Option A, the user's choice: take those inputs from the BIS from the December 2003 origin, behind `--dated-credit true` (off by default).

### Design

- **Series.** data/slow/series.tsv's `finance/credit_gdp` is the BIS's credit to the private non-financial sector from all lenders, % GDP (WS_CREDIT_GAP, the series its credit-to-GDP gap is built on). It is not bank credit, as JST's `tloans` is. `finance/household_credit_gdp` is the BIS's total credit to households (WS_TC, all lenders, % GDP), mostly mortgages. Credit replaces JST's credit (tloans/gdp). Household credit replaces JST's mortgages (tmort/gdp) and its household credit (thh/gdp, the extended dimension). Business credit (tbus) is not in the option and stays JST's.
- **Publication.** series.tsv dates BIS quarters four months after they end. ALFRED's vintages of the BIS credit series (data/raw/alfred-bis, 2016-26) show the quarterly releases in early March, June, September and December, each carrying the quarter that ended five to six months before: the fourth quarter in June, the second in December (December 2018 was skipped). `bis-lag` is 6 months. Each year's value is its December quarter (`q4-annual`), so December Y reads Q4 of Y-1, out since June. Q2 of Y is also out at most December origins but is not read: the transforms are annual, and the December release comes only days before the origin.
- **The JST rows (the timing fix).** A row is read at origin t only once every source in it is published (`read-year`, `row-year`). `jst-lag` is 12 months, the slowest of the national sources JST compiles: market prices and the CPI within a month; credit and house price indices within a quarter; annual national accounts by spring; bank balance sheets and fiscal accounts within ten months; compensation (for the wage share) by the autumn. So December Y reads row Y-1 as before. The rule is in the code and tested, and it moves no December value. It dates by the sources, not by JST's releases (from 2016): dating by JST's releases would leave the node without its gauges before 2016, which is bnm-9vm's original question and a model change.
- **The splice, in transformed space.** Every input is computed on the BIS series alone (`bnm.macrohistory/dated-inputs`). Its own history is the baseline, so a level difference from JST cancels:
  - stretches against 10 years (min 6), 5 (min 4) and 20 (min 12), and the one-year change against its own past changes: z-scores, free of scale and level;
  - the credit gap: scripts/jst-credit-gap.py's one-sided HP filter (lambda 1562.5, from the tenth value) on the BIS's annual credit to GDP, in units of the spread of its own past gaps (`gap-z`, at least ten), so the gap's scale cancels. The Clojure filter (`hp-trend`) reproduces the script's statsmodels output for the US to 1e-6;
  - three-year credit growth is not scale free: it is the BIS's change times the ratio of JST's mean level to the BIS's over 1993-2002 (both known by then), so it stays in JST's units. BIS total credit runs 1.3-1.7 times JST's bank loans.
  - From row 2002 on (the December 2003 origin) each input takes the BIS value. Everything the node reads that is built from these inputs is rebuilt from the substituted stretches: the displacement (norm, breadth, largest) at 5, 10 and 20 years, resonance, the flows and stock-times-flow, and the world's mean displacement.
- **No BIS value: JST kept.** All 18 JST countries have both BIS series. Household credit starts late for Switzerland (1999), Denmark (1994), the Netherlands (1990) and Ireland (2002). Where the BIS's own history is too short for a transform, JST's value is kept:
  - Switzerland's household stretch to 2004, Ireland's to 2007;
  - their long household stretches to 2010 and 2013, Denmark's to 2005.

  Dropping the dimension instead would set the gauge to the panel mean (0) and take a dimension out of the norm. JST's value correlates 0.7-0.8 with the BIS's. Ireland's mortgage boom (stretch +3.4 at 2005) is exactly the warning that a miss costing four false alarms can least afford to lose.
- **Past the panel.** JST ends in 2020, so from the December 2022 origin t71-stack's year node has no credit inputs for the JST countries. Under the option they get the BIS's credit, household credit, growth, long stretches and gap. The other JST dimensions and the displacement stay unknown.
- **Not real time.** The BIS first published its long credit series in 2013 (Dembiermont, Drehmann & Muksakunratana). Its values at the 2003-12 origins are a backcast. They are closer to the official statistics than JST's compilation, and revised little (bnm-9vm: real time against latest, credit stretch corr 0.97), but they are not what a forecaster had then.

### Tests (test/bnm/dated_credit_test.clj)

- The one-sided gap is the script's (USA, to 1e-6).
- A level difference cancels at the splice: a BIS series at 1.7 times JST's (households at 2.0) leaves every input, the invariants and the world's displacement unchanged at every year.
- From the splice on, each input is the BIS series' own transform (stretches, long stretch, growth in JST's units, gap z); before it, JST's.
- Too short a BIS history keeps JST's value.
- Off is the base: `build` gives the same result with and without `dated` nil.
- Each year's BIS value is its December quarter; a year without one has none.
- A value is read only once published: from the June release, not in May; a JST row not before the December a year on. This holds at the year node too.
- Past the panel, the node reads the BIS's inputs alone, and nothing with the option off.
- Household credit switches to the BIS from the splice.
- `--dated-credit` takes true or false.

### Runs

- **t79-off**: t71-stack's command for banking only. Its forecasts, preds, weights and frailty are identical byte for byte to t71-stack's (forecasts sha ec1ae917…, the base's).
- **t79-bis**: the same with `--dated-credit true`, at 92f2e4b. Under `--without-relations true` the kinds are independent and the option reaches no other kind, so t79-bis's other twelve kinds are t71-stack's, copied.

Year nodes, banking, against t71-stack (`bnm.links --folds --kinds banking_crisis`; + = t79-bis better, 90% intervals):

| fold | Brier | log |
|---|---|---|
| 2003-06 | -0.00005 [-0.00025, +0.00008] | -0.00052 [-0.00298, +0.00136] |
| 2007-09 | -0.00010 [-0.00035, +0.00011] | -0.00120 [-0.00415, +0.00045] |
| 2010-12 | -0.00031 [-0.00100, +0.00039] | -0.00133 [-0.00412, +0.00175] |
| 2013-19 | +0.00000 [-0.00009, +0.00010] | -0.00037 [-0.00111, +0.00037] |
| 2020-22 | +0.00055 [-0.00003, +0.00160] | +0.00206 [-0.00036, +0.00606] |
| pooled | +0.00001 [-0.00023, +0.00029] | -0.00029 [-0.00150, +0.00092] |

No fold gains or loses. Over all 13 kinds (`bnm.links --folds`, `bnm.world-score`): pooled Brier +0.00000 [-0.00002, +0.00002], log -0.00002 [-0.00010, +0.00007].

The half-decade country nodes are not in the fold rule. Resampling countries (400 reps):
- all countries: Brier +0.00070 [-0.00006, +0.00154], log +0.00314 [+0.00023, +0.00641];
- the JST countries alone: Brier +0.0042 [-0.0008, +0.0099], log +0.0199 [+0.0015, +0.0412].

Within-origin AUC rises from 0.64 to 0.82 at the JST countries, and from 0.45 to 0.51 over all countries. The gain comes from the December 2004 origin, where four countries that had a crisis by 2009 moved up: Belgium 0.121 → 0.212, Germany 0.143 → 0.201, Norway 0.154 → 0.190, Ireland 0.141 → 0.165.

Calibration, banking, country year node, December origins (mean p / Brier, t71-stack → t79-bis):

| span | rate | mean p | Brier |
|---|---|---|---|
| 2003-22 | 0.032 | 0.045 → 0.045 | 0.0322 → 0.0322 |
| 2006 | 0.169 | 0.025 → 0.025 | 0.1600 → 0.1602 |
| 2007 | 0.146 | 0.022 → 0.022 | 0.1385 → 0.1387 |
| 2008 | 0.035 | 0.047 → 0.047 | 0.0328 → 0.0329 |
| 2008-10 | 0.024 | 0.086 → 0.086 | 0.0283 → 0.0285 |
| 2020-22 | 0.000 | 0.030 → 0.028 | 0.0014 → 0.0008 |

### Alerts at 4:1 (`bnm.alerts`)

- **Cost.** Banking cost per row goes from 0.131 (t71-stack) to 0.132 (t79-bis), Δ -0.0012 [-0.0044, +0.0023]. Pooled over kinds, Δ -0.0001 [-0.0003, +0.0002].
- **Hits** stay at 0 of 82. The extra cost is false alarms at Ireland, Sweden and Belgium in 2009-11 (loss 1).
- **The 2006 and 2007 episodes** stay missed: mean p 0.025 at a rate of 0.169, and 0.022 at 0.146.
- **The world node's** cost is unchanged (0.350).

### Banking 2006-08: which inputs moved

At the December 2006-08 origins (rows 2005-07), the BIS moved some JST countries' inputs a long way (raw value, JST → BIS):
- credit stretch: Belgium 2005 -0.98 → +1.08, Switzerland 2007 -2.45 → +1.44, Germany 2007 -2.21 → -0.19, Sweden 2005 +4.52 → +1.63, France 2006 +3.19 → +1.97;
- household credit in place of mortgages: Japan 2005-07 about +2.1 → -2.0 to -3.4 (JST has mortgages rising while BIS household credit falls), Germany 2007 +0.27 → -3.49, Canada 2005 +0.50 → +2.93;
- the gap z: Spain 2006 +5.64 → +3.12, the Netherlands 2006 +0.31 → -1.52, the USA 2007 +1.04 → +2.46;
- three-year growth and the norm moved by under 0.15.

Yet the issued p moved by under 0.012 at every onset row: Ireland 2006 0.077 → 0.066, Belgium 2006 0.033 → 0.039, Denmark 2007 0.045 → 0.052, Spain 2008 0.109 → 0.104. **The 2006-07 miss does not come from JST's credit:**
- 10 of the 22 onsets at the 2006 origin, and 9 of 18 at 2007, are outside JST's panel. There the year node has no credit stretches and issues a flat 0.021-0.024.
- At the JST countries the credit groups hold the weight (booms 0.43, stretches 0.38) and rank the boom countries (Ireland, Spain, Denmark) at two to three times the rest. But the level they start from is 0.02. That level comes from the crisis process and the climatology, after two quiet decades since 1990-92.

### Why: the losses traced (PLAN principle 9)

1. **2010-12 (-0.00031, not significant): the BIS's ratio rose as GDP fell.** The largest losses are false alarms after the crisis:

   | country, origin | t71-stack → t79-bis |
   |---|---|
   | Ireland, Dec 2010 | 0.158 → 0.292 |
   | Ireland, Dec 2011 | 0.014 → 0.209 |
   | Sweden, Dec 2010 | 0.187 → 0.282 |
   | Belgium, Dec 2010 | 0.156 → 0.220 |
   | Switzerland, Dec 2010 | 0.102 → 0.156 |

   At Ireland's row 2010, JST shows deleveraging (growth -0.24, gap z -1.82) where the BIS shows growth +0.56 and gap z +2.49. At Switzerland's rows 2009-10 the BIS credit stretch is +4.2 and +2.4, against JST's +0.4 and -1.8. Two things drive this. Total credit from all lenders includes the corporate and cross-border debt that JST's bank loans leave out (Ireland's multinationals). And a ratio to GDP rises when GDP falls, a known weakness of the credit-to-GDP gap after a crisis.

   Verdict: **approach.** It comes from the series' concept, not a bug. The BIS's bank-credit series (closer to JST's concept, and what bnm-9vm checked against) would remove the non-bank part, though not the denominator effect. It is not in series.tsv, so it is recorded, not changed here.
2. **2003-09 (-0.00005, -0.00010): small moves at onset rows.** Spain 2007-08 and the Netherlands 2007 are lower by 0.003-0.005; Spain's gap z falls from JST's +4.9 to the BIS's +2.7. Verdict: the data, not the code.
3. **Japan.** JST's mortgages stretch is about +2 at 2005-10 while BIS household credit falls (-1 to -3.4). No Japanese crisis followed, so the move costs nothing here, but it shows how far JST's mortgage series is from the agencies'.

The runs showed no bugs.

### Reproduction

With the option off:
- t71-stack's command for banking (t79-off) gives its forecasts, preds, weights and frailty byte for byte.
- 2026-Q4-r1 reproduces byte for byte through `bnm.ledger/reproduce-issue!` (8556 lines, forecasts sha bdb361c8…).

The whole suite is green: 1403 tests, 0 failures.

### Verdict

- **Neutral on the fold rule.** No year-node fold gains or loses at banking (pooled Brier +0.00001 [-0.00023, +0.00029]), so it is not an improvement under the acceptance rule.
- **The half-decade node gains** on the log score (+0.0031 [+0.0002, +0.0064]), from the 2004 origin's ranking. That node is not in the fold rule.
- **The 2006-08 miss does not come from JST's credit.** The level is set by the crisis process, and half the onsets are outside the panel.
- **The cost** is post-crisis false alarms where the BIS's ratio rose as GDP fell (loss 1).
- The inputs it gives are the agencies' own series, dated by their releases. Adoption is the user's decision; the option stays off by default.

## Banking gauges: t85-bgauges, t85-bgauges-flat (bnm-cpv)

18 November 2026, branch banking-gauges. Banking's lattice had no `:gauge-names`, so `--leading` and `--frailty-gauges` never reached it. `--banking-gauges true|flat` adds four world gauges at its year node: `:baa12`, `:us-curve`, `:vix12` and `:world-credit3`. The priors were committed before any run (docs/LEADING.md "Banking gauges", deb3191). Under `--frailty-gauges` the gauges set the common shock's mean. Off by default: t85-off, t80-base's command for banking alone, reproduces t80-base's banking forecasts, preds, weights and frailty byte for byte.

Runs (banking only; the other twelve kinds copied from t80-base): **t85-bgauges** (theory priors) and **t85-bgauges-flat** (mean 0, variance 1). Logs: data/runs/logs/score-t85-*.txt, alerts-t85-vs-t80-base.txt.

Year nodes, banking, against t80-base (+ = candidate better, 90% intervals):

| fold | t85-bgauges Brier | log | t85-bgauges-flat Brier | log |
|---|---|---|---|---|
| 2003-06 | -0.00168 [-0.00330, -0.00023] | -0.0311 [-0.0689, -0.0022] | -0.00167 [-0.00349, -0.00006] | -0.0345 [-0.0795, +0.0004] |
| 2007-09 | +0.00094 [-0.00214, +0.00474] | -0.0003 [-0.0332, +0.0319] | +0.00085 [-0.00307, +0.00486] | -0.0067 [-0.0530, +0.0315] |
| 2010-12 | +0.00075 [-0.00278, +0.00503] | +0.0036 [-0.0194, +0.0309] | -0.00030 [-0.00628, +0.00606] | -0.0005 [-0.0358, +0.0376] |
| 2013-19 | -0.00564 [-0.01087, -0.00148] | -0.0353 [-0.0594, -0.0154] | -0.00236 [-0.00523, +0.00016] | -0.0169 [-0.0366, +0.0011] |
| 2020-22 | -0.00041 [-0.00112, +0.00027] | -0.0038 [-0.0136, +0.0058] | -0.00010 [-0.00067, +0.00046] | +0.0006 [-0.0082, +0.0095] |
| pooled | -0.00213 [-0.00443, +0.00001] | -0.0188 [-0.0348, -0.0048] | -0.00111 [-0.00266, +0.00057] | -0.0138 [-0.0299, -0.0008] |

Both lose by the fold rule. Not adopted.

Country year node, December origins (mean p; rate):

| origin | rate | t80-base | t85-bgauges | t85-bgauges-flat |
|---|---|---|---|---|
| 2006 | 0.169 | 0.025 | 0.014 | 0.012 |
| 2007 | 0.146 | 0.022 | 0.018 | 0.015 |
| 2009 | 0.024 | 0.101 | 0.054 | 0.052 |
| 2018 | 0.008 | 0.051 | 0.168 | 0.137 |

Alerts at 4:1: banking cost 0.132 → 0.138, Δ -0.0066 [-0.0203, +0.0059]. The 2006 and 2007 episodes are still missed. Pooled over kinds, Δ -0.0005 [-0.0019, +0.0004].

### Why: the losses traced (PLAN principle 9)

1. **The slopes leave theory before 2003.** The gauges' coefficients are learned in the frailty filter from 1986 (BAA's start) on. By Dec 1998, `:world-credit3` is at -0.09 (prior +0.4) and `:baa12` at -0.03 (prior +0.3). Only the VIX (+0.2) and the curve (-0.1 to -0.17) keep theory's sign. At Dec 2006-07, world credit reads +1.5 and +3.7 sd, and with its learned slope near zero or below it lowers the level instead of raising it.
2. **World credit to GDP reads a crisis's aftermath as a boom.** It is +3.6 sd at Dec 1998 and at its cap (+5.0) at Dec 2008-09, when GDP fell under the credit stock. That is the denominator effect noted under "Dated credit for banking", here at the world's scale. Before 2003 the gauge stood high after crises and before calm, which is what the filter learned. This was knowable before the run and should have kept the gauge out of the set. Recorded, not refit: a different gauge chosen now would be chosen on these scores.
3. **The changed level reshuffles the node's models.** With the gauges carrying part of the shock, the residual shock picks ρ 0.95 (t80-base 0.8) and runs at -1.2 to -3.4 throughout. Every model's issue-time evidence moves with it. At Dec 2006-07 the boom and stretch models, which rank Ireland, Spain and Denmark, fall from 0.81 of the weight to about 0.10, spread over process, household and nine others. At Dec 2017-18 the exposure model takes 0.67-0.89 (t80-base: booms 0.99), which is the 2018 false alarm (0.168 at a rate of 0.008).
4. **The flat run loses the same way.** The loss is not the priors: wiring world gauges into banking's frailty is what lowers the level and spreads the weights.

The miss at 2006-07 stays where "Dated credit for banking" left it: a level of 0.02 from two quiet decades. A world gauge in the frailty mean does not lift it, because the slopes must be learned from the 1990-92 and 1997-98 waves, where these gauges lag the crises.

Parked 18 November 2026 by the user's decision. `--banking-gauges` stays off by default and in the code; banking's 2006-07 miss is a recorded gap.
## Regime layer: t83-regime, t83-regime-rate (bnm-56c.40, recursive step 5b)

18 November 2026, branch regime (origin/structure 099345d with origin/prob-mean merged, 84dba9a). The design is docs/RECURSIVE.md step 5b, committed (df4e9f8) before any code or run.

### Design, in short

- A hidden calm/stress chain per world family: financial (market crashes, growth collapses, banking crises; gauges `:baa12` +, `:us-curve` −, `:vix12` +) and food (food price shocks; `:world-food12` +). Filtered once per December origin (Hamilton's forward step) from the gauges read at the origin, standardized against their own history as known then. No outcome enters the chain.
- Transitions from theory, fixed before any score: financial p_cc 0.85, p_ss 0.6 (stress about 2.5 years, calm 6-7: Claessens, Kose & Terrones; Reinhart & Rogoff; Kose, Sugawara & Terrones; Drehmann, Borio & Tsatsaronis), stationary stress share 0.27; food p_cc 0.9, p_ss 0.5 (Deaton & Laroque; Cashin, McDermott & Scott), 0.17. Emissions: the regimes two within-regime sds apart (Hamilton 1989's separation), placed so the mixture is a standardized gauge; the three financial gauges tempered to 1.5 gauges' worth (an assumed correlation of 0.5).
- The level: the rows of origin t see z_t + β·g_t + δ x_t, x_t = f(π_t − π̄), f the chain's mean decay over the 24-month window (0.50 financial, 0.46 food). δ is a static state appended to 5a's [z β] (banking: [z δ]), prior N(1.0, 0.5²) at market crashes and banking, N(0.5, 0.5²) at growth and food, filtered jointly once per origin (augur `:shared`/`:load`). Candidates carrying δ (σ > 0 only) pay 2 nats, after those without, so the layer is off unless it earns it.
- Built on prob-mean: the rate centring removes the odds deflation that was hiding the calm-year over-forecast (§19), the job the regime should do on purpose. So two runs: t83-regime (default centring) and t83-regime-rate (`:centre :rate`).

### Tests

- bnm.regime-filter (test/bnm/regime_filter_test.clj): the chains' stationary law and persistence, the window factor, the emissions make a standardized gauge, missing gauges leave the stationary law, the theory signs, accumulation in a calm and stickiness in a stress, saturation, tempering, and no lookahead in the reader.
- lattice_test bnm-56c-40-*, a planted world of 120 places over 60 years, a chain with the financial transitions moving the level by 2 log odds, a gauge that is a noisy emission of it:
  - (i) **where no gauge reads the level** (banking's case) the frailty alone does not move within the lag and the layer does: late log score −0.5186 → −0.4968; at stress origins mean p 0.197 → 0.248 (rate 0.524); δ chosen, learned 1.86. **On top of 5a's gauge mean the test as first written ("does better still") failed**: the regime candidates gained 1.24 nats over 40 origins, under the 2-nat price, and the forecasts were identical (−0.5002 both). Where the gauge is the regime's only emission, the linear gauge mean already carries the regime's level, and the chain's persistence (λ = 0.45) adds little. The assertion as first written is restored (19 November 2026) as a known gap, `bnm-56c-40-on-top-of-the-gauge-mean-known-gap-bnm-56c-40` (`bnm.known-gap/defgap`: run after the suite and printed as OPEN while it fails; if it ever passes it is printed CLOSED and fails the suite until made a deftest again). Rewriting it to "costs nothing" had loosened the acceptance rule; "costs nothing" stays as an additional check in the deftest.
  - (ii) a world without a regime: the layer stays off at every origin, forecasts equal to 1e-12;
  - (iii) gauge and outcomes redrawn after year 30: every forecast and book entry before it unchanged;
  - (iv) off unchanged, bad values refused (no frailty, `:prior :parent`, σ = 0 only, a level, a negative price, a bad prior).
- Candidates with δ held at 0 (prior variance 1e-12) score as the ones without to 2e-12 nats: the vector path is the scalar one, so the layer's verdict is not a bookkeeping bug.
- world_run_test bnm-56c-40-regime-option. Suite: 1423 tests, 0 failures (data/runs/logs/suite-t83.log).

### Reproduction

- **2026-Q4-r1** through `bnm.ledger/reproduce-issue!` on this code, byte for byte (forecasts sha bdb361c8…; data/runs/logs/repro-r1-regime.log).
- **t80-base**: its command with `--regime false` for banking, market crashes and food (t83-off) gives forecasts, preds, weights and frailty identical byte for byte.

### Runs

- **t83-regime** = t80-base's command + `--regime true`, for the four kinds the option reaches; the other nine are t80-base's, copied (kinds independent under `--without-relations true`).
- **t83-regime-rate** = t83-regime + `:frailty {:centre :rate}`, all 13 kinds.
- **t83-diag-free**: a diagnostic, **chosen after seeing t83-regime's result and so in-sample**: the regime's price set to 0, four kinds. Not a candidate.

**No node chose the layer, in either run.** frailty.tsv's rgain column (the best candidate with δ less the best without, before prices) at the year country node:

| kind | t83-regime rgain (nats) | t83-regime-rate |
|---|---|---|
| banking crises | −0.54 (2000) → +1.07 (2007) → +1.77 (2011-17) → +1.14 (2022) | max +1.78 (2012) |
| food price shocks | −0.19 to +0.43 | max +0.47 (2021) |
| growth collapses | −0.75 (2003) to −0.13, +0.07 in 2018 only | max +0.31 |
| market crashes | −0.92 (2003) to −0.05, +0.11 in 2017 only | max +0.08 |

The world nodes gain under 0.7. So t83-regime's four kinds are t80-base's forecasts byte for byte, and t83-regime-rate is the rate centring alone on the new base.

### Scores against t80-base (year nodes, 90% intervals)

t83-regime: every fold +0.00000 [+0.00000, +0.00000] (score-t83-regime-folds.txt); alerts identical.

t83-regime-rate (score-t83-rate-folds.txt, score-t83-rate-world.txt):

| fold | Brier | log |
|---|---|---|
| 2003-06 | +0.00095 [-0.00143, +0.00308] | +0.00182 [-0.00374, +0.00687] |
| 2007-09 | +0.00032 [-0.00034, +0.00070] | +0.00052 [-0.00123, +0.00242] |
| 2010-12 | **-0.00149 [-0.00232, -0.00057] LOSS** | -0.00411 [-0.00653, -0.00132] |
| 2013-19 | -0.00021 [-0.00058, +0.00032] | -0.00022 [-0.00164, +0.00169] |
| 2020-22 | -0.00091 [-0.00241, +0.00053] | -0.00241 [-0.00730, +0.00251] |
| pooled | -0.00020 [-0.00091, +0.00052] | -0.00060 [-0.00249, +0.00134] |

By kind (Brier): market crashes -0.0021 [-0.0106, +0.0067], food -0.0020 [-0.0044, +0.0003], sovereign defaults -0.00018 [-0.00028, -0.00008] (LOSS), banking -0.00008, growth +0.0009, fiscal +0.0008. These are §19's t77-pmean numbers again, on the new base.

### Alerts at 4:1 (`bnm.alerts`, alerts-t83-*.txt)

- t83-regime: identical to t80-base (pooled cost 0.298, Δ +0.0000).
- t83-regime-rate: pooled Δ -0.0030 [-0.0067, +0.0006]; market crashes -0.021, growth -0.013, food -0.010. 8 of 21 episodes caught, as t80-base. Banking 2006 (0.026 at a rate of 0.169) and 2007 (0.023 / 0.146), food 2020 (0.117 / 0.493), growth 2007, 2008 and 2019 still missed.

### Calibration and outliers

Country year, December origins, mean p / Brier (t83-regime = t80-base):

| kind | span | rate | t80-base | t83-regime-rate | t83-diag-free (in-sample) |
|---|---|---|---|---|---|
| market crashes | 2003-22 | 0.178 | 0.304 / 0.1415 | 0.320 / 0.1436 | = t80 |
| market crashes | 2006-07 | 0.957 | 0.463 / 0.2917 | 0.493 / 0.2605 | = t80 |
| market crashes (calm) | 2010-12 | 0.080 | 0.237 / 0.1125 | 0.259 / 0.1220 | = t80 |
| market crashes (calm) | 2013-19 | 0.088 | 0.292 / 0.1283 | 0.309 / 0.1371 | = t80 |
| food | 2010-12 | 0.060 | 0.224 / 0.0903 | 0.236 / 0.0965 | 0.223 / 0.0899 |
| food (carried calm) | 2020-22 | 0.415 | 0.174 / 0.3040 | 0.184 / 0.3068 | 0.167 / 0.3103 |
| growth (carried calm) | 2007-08 | 0.219 | 0.119 / 0.1790 | 0.112 / 0.1816 | = t80 |
| growth | 2020-22 | 0.047 | 0.141 / 0.0590 | 0.166 / 0.0659 | = t80 |
| banking | 2003-22 | 0.032 | 0.045 / 0.0322 | 0.046 / 0.0323 | 0.045 / 0.0319 |
| banking (carried calm) | 2006-07 | 0.158 | 0.024 / 0.1497 | 0.024 / 0.1494 | 0.027 / 0.1486 |
| banking | 2008-10 | 0.024 | 0.086 / 0.0285 | 0.089 / 0.0289 | 0.081 / 0.0269 |

| episode (rate) | t80-base | t83-regime-rate | t83-diag-free |
|---|---|---|---|
| food 2006 (0.418) | 0.547 | 0.552 | 0.547 |
| food 2007 (0.313) | 0.310 | 0.308 | 0.310 |
| food 2010 (0.114) | 0.264 | 0.262 | 0.264 |
| food 2020 (0.493) | 0.153 | 0.117 | 0.121 |
| food 2021 (0.500) | 0.227 | 0.269 | 0.239 |
| market crashes 2006 (0.957) | 0.382 | 0.433 | = t80 |
| market crashes 2007 (0.957) | 0.542 | 0.553 | = t80 |
| growth 2007 (0.235) | 0.111 | 0.111 | = t80 |
| growth 2008 (0.202) | 0.129 | 0.113 | = t80 |
| growth 2019 (0.571) | 0.055 | 0.059 | = t80 |
| banking 2006 (0.169) | 0.025 | 0.026 | 0.025 |
| banking 2007 (0.146) | 0.022 | 0.023 | 0.030 |

### The regime path (π, stress probability at the December origin; data/runs/t83-regime/*/regime.tsv)

| | 2005 | 2006 | 2007 | 2008 | 2009 | 2010 | 2011 | 2012 | 2013 | 2014 | 2015 | 2016 | 2017 | 2018 | 2019 | 2020 | 2021 | 2022 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| financial | 0.13 | 0.36 | 0.99 | 1.00 | 0.00 | 0.00 | 0.25 | 0.01 | 0.00 | 0.06 | 0.19 | 0.00 | 0.02 | 0.96 | 0.12 | 0.61 | 0.11 | 0.64 |
| food | 0.05 | 0.36 | 0.91 | 0.02 | 0.01 | 0.58 | 0.11 | 0.03 | 0.00 | 0.01 | 0.00 | 0.04 | 0.02 | 0.01 | 0.01 | 0.13 | 0.73 | 0.26 |

The chain reads the episodes the gauges read, and the same false ones: financial stress at 2018 (VIX12 +2.7 after the Q4 2018 fall) and 2022 (the curve), §17's loss 1 again. 2006 is read only as 0.36 (the curve at −1.9 alone). Food 2020 is 0.13 (food12 +0.65 sd at Dec 2020): the gauge had not yet moved. Earlier: financial stress 1988-90 (the curve), 1995-98, 2000; food 2002-03.

### Why: the losses traced (PLAN principle 9)

1. **Nothing was adopted because nothing earned its price.** Not a bug: candidates with δ ≡ 0 score as those without to 2e-12; the planted world finds the layer where it should.
   - **Market crashes and growth collapses (gain negative throughout).** The chain is a function of the same gauges that 5a's β·g already reads at the year node, and with λ = 0.45 its memory is about a year. At these nodes δ x_t adds a second, nonlinear copy of β·g with its own uncertainty (prior sd 0.5): it pays for that variance at every origin and gains little where β·g already sits. The planted test showed the same (1.2 nats in 40 origins). Approach.
   - **Banking (+1.77 at best, under 2).** No gauge reaches banking otherwise, so here the layer carries information: it gains about a nat when the 2007 origin resolves (π 0.99 before the 2008 wave) and climbs to +1.77 by 2011. It falls back after 2018 (π 0.96 and 2020-22's readings with no crises). Approach: the price is the design's, fixed in advance, and not changed after seeing this.
   - **Food (≤ 0.47).** As at market crashes: `:world-food12` is already in the frailty's mean.
2. **The registered loading is too small to move the gaps it was meant for.** This is the main finding, and it holds even in the diagnostic run where the price is 0 (in-sample):
   - x = f(π − π̄) lies in [−f π̄, f(1 − π̄)] = [−0.14, +0.36] (financial), [−0.08, +0.38] (food). With δ near its theory prior (banking learned 0.78-0.86 in the diagnostic, food 0.5-0.8) the level moves by at most about −0.13 in a calm and +0.3 in a stress.
   - The gaps are larger: market crashes 2010-12 issue 0.237 at a rate of 0.08 (about −1.3 log odds needed); banking 2006-07 0.024 at 0.158 (about +2); food 2020 0.153 at 0.493 (+1.7). In the diagnostic banking 2007 moves 0.022 → 0.030 and 2006 not at all (π 0.36, x +0.04).
   - Verdict: **design, not bug.** δ's prior (1.0 for a window wholly in stress against one wholly calm) is about the size theory gives, but the loading multiplies it by f ≈ 0.5 and by π − π̄, which never exceeds 0.73. The chain carries the timing; nothing in the design lets the data set a level of the size the gaps need, except δ moving far from its prior, which at once per origin takes decades.
3. **The carried calms.** Banking 2006: the chain itself reads 2006 as half calm (only the curve was in stress; spreads and the VIX were low), so no level can come from it then; 2007 is read as stress. Growth 2007-08: π 0.99 and 1.00, but growth's node gains nothing from δ beyond β·g (+1.43 and +1.71 already from 5a, §17). Food 2020: the chain reads calm (0.13) at Dec 2020; the gauge moved in 2021. These are limits of what the gauges read at the origin, not of the filter.
4. **t83-regime-rate's losses (2010-12, sovereign defaults, the calm years).** The rate centring alone: §19's losses 1-3, the calm-year over-forecast the odds deflation had been masking, unchanged because the layer that was to take that job stayed off. No bug.

Bugs found: none in the runs. Two test defects found while writing them, both in the planted harness (the last origin read one year past the drawn chain; the gauges' reference `:all` absent from the planted models), fixed before any result.

### Verdict

- The regime layer is built, tested and byte-identical when off (2026-Q4-r1 and t80-base reproduce). It does what the planted world asks where no gauge reads the level.
- On the world it switches itself off at every node, so t83-regime **is** t80-base, and t83-regime-rate is the rate centring alone, which fails 2010-12 as in §19. Neither is accepted.
- What it shows: a regime filtered from the gauges already in the frailty adds little beyond 5a's gauge mean, and a theory-sized loading on a regime probability cannot move a level by the 1.3-2 log odds the calm years and banking 2006-07 need. Banking, where nothing else reads the origin, is where it came nearest (+1.77 nats).
- Next, to be designed and registered before any run: the level per regime from the data rather than one coefficient on π, e.g. each regime's own climatology (the node's resolved rate within origins the chain classed calm, and within stress), weighted by π at issue; and for banking, gauges of its own at the origin (world credit, house prices) for the chain to read. The option stays off by default; adoption is the user's decision.

## Regime climatology: t84-rclim, t84-rclim-nc (bnm-56c.40, recursive step 5c)

19 November 2026, branch regime-clim (from origin/regime ca042ca). The design is docs/RECURSIVE.md step 5c, committed (6965fd4) before any code or run. All three runs are at a32931f.

### Design, in short

- At each year node of market crashes, growth collapses, banking crises (financial chain) and food price shocks (food chain), the climatology is split by regime.
- Each resolved row counts with weight π_o in the stress rate and 1 − π_o in the calm rate. π_o is the stress probability the 5b chain issued at the row's own origin: a forward filter, with no outcome and no hindsight.
- Only rows of origins the chain had read are classed: financial from 1987, food from 1998.
- Each regime's rate has a beta prior centred on the overall climatology, with the strength of one origin's rows. This is a unit-information prior: the origin is the unit of information about a common level.
- The offset at t is logit(π_t r_s + (1 − π_t) r_c), the mixture taken in probability. It replaces `:clim-learn :current`'s overall rate. Pending rows are re-anchored at their own π_o.
- It is in place from the first origin, with no price. With no classed rows it is the overall climatology exactly.
- The frailty z is filtered against the reference predictive, so z explains departures from the regime rate.
- To avoid counting the regime twice, 5a's gauge mean reads each family gauge net of its regime mean, g − sΔ(π − π̄).
- It cannot be combined with 5b's δ.

### Tests

The tests:
- regime_filter_test covers `pi-reader` (nil before the first gauge read, then 5b's π; no lookahead) and `emission-mean`.
- lattice_test bnm-56c-40-rclim-* covers:
  - the level: the mixture in probability, and the overall rate when no rows are classed;
  - off unchanged;
  - bad values refused: no `:clim-learn :current`, no `:offset`, together with `:regime`, a reader that is not a function;
  - no lookahead: gauge and outcomes redrawn after year 30.
- world_run_test bnm-56c-40-regime-clim-option covers the `--regime-clim` option.

**No regime in the world.** Within the registered tolerance of `:clim-learn :current` (mean |Δp| < 0.005, late log within 0.002). Passes.

**Two planted checks failed as written.** Both are kept, as known gaps the suite reports OPEN (`bnm.known-gap`).

1. **Sharp precursor, banking's node (no frailty gauge).**
   - Calm origins reach the calm rate: 0.195 at a rate of 0.169.
   - Stress origins issue 0.42 at a rate of 0.524. The registered check was within 0.05. The frailty alone gives 0.231.
   - The offset itself reaches 0.50, so the shortfall comes after it. The climatology is a marginal rate. The models add their ranking on the conditional scale, with one intercept (−0.19) learned mostly from calm rows.
   - The regimes are 1.39 apart in marginal log odds but 2.0 apart in conditional log odds. The frailty's odds deflation takes another 0.15.
2. **5b's noisy-gauge world, on 5a's stack.**
   - Late log score −0.4958, against the stack's −0.4939. The registered check was "not worse".
   - Without the gauge centring it scores −0.4919.
   - In that world the within-regime part of the gauge is noise. The uncentred β·g was supplying part of the stress level that (1) misses.
   - So the centring was also run without it (t84-rclim-nc). That choice was made on a planted result, not on a world score.

**A test bug, found and fixed.** 5b's no-lookahead test compared `(lt/book a)` on run results. `lt/book` reads a state, so it returned nil on both sides and the book check could never fail. It now compares `(:book a)`, guards that the book is non-empty, and passes.

**Known gaps.** Part 1 of this round restored 5b's first-written assertion ("on top of the gauge mean it does better still") as the known gap `bnm-56c-40-on-top-of-the-gauge-mean-known-gap-bnm-56c-40`. The rewritten "costs nothing" assertion stays as an additional check.
- clojure.test has no expected-failure marker. So `bnm.known-gap/defgap` defines a plain function with `:known-gap` metadata, which holds its reason.
- `run-tests` skips these functions. The runner runs them after the suite and prints each one OPEN, with its failing assertions.
- A gap that passes is printed CLOSED and fails the suite, until it is made a deftest again.

**Suite.** 1434 tests, 0 failures, 3 known gaps open (data/runs/logs/suite-t84.log).

### Reproduction

- **2026-Q4-r1** reproduces byte for byte through `reproduce-issue!` (8556 lines, sha bdb361c8…; data/runs/logs/repro-r1-rclim.log).
- **t84-off** (t80-base's command with `--regime-clim false`, four kinds): forecasts, preds, weights and frailty equal t80-base's byte for byte.

### Runs

- **t84-rclim** = t80-base + `--regime-clim true`, for the four kinds it reaches. The other nine kinds are t80-base's, copied.
- **t84-rclim-nc** = the same with `--regime-clim uncentred`: the gauge mean reads the gauges as read. Its banking is t84-rclim's, because banking reads no frailty gauge.

### Scores against t80-base (year nodes, 90% intervals)

| fold | t84-rclim Brier | t84-rclim log | t84-rclim-nc Brier | t84-rclim-nc log |
|---|---|---|---|---|
| 2003-06 | -0.00226 [-0.00653, +0.00199] | -0.00495 [-0.01483, +0.00464] | -0.00041 [-0.00165, +0.00099] | -0.00157 [-0.00430, +0.00259] |
| 2007-09 | **-0.00625 [-0.00864, -0.00016] LOSS** | -0.01628 [-0.02149, -0.00376] | +0.00256 [-0.00186, +0.00406] | +0.00403 [-0.00621, +0.00770] |
| 2010-12 | **-0.00148 [-0.00220, -0.00035] LOSS** | -0.00442 [-0.00617, -0.00103] | +0.00035 [-0.00042, +0.00105] | +0.00091 [-0.00186, +0.00337] |
| 2013-19 | -0.00005 [-0.00061, +0.00072] | -0.00081 [-0.00195, +0.00068] | -0.00005 [-0.00187, +0.00123] | +0.00013 [-0.00475, +0.00363] |
| 2020-22 | **-0.00129 [-0.00188, -0.00058] LOSS** | -0.00870 [-0.01216, -0.00413] | -0.00226 [-0.00505, +0.00044] | -0.00397 [-0.01194, +0.00428] |
| pooled | **-0.00145 [-0.00268, -0.00024] LOSS** | -0.00483 [-0.00776, -0.00198] | -0.00021 [-0.00118, +0.00070] | -0.00054 [-0.00291, +0.00193] |

By kind, Brier (`bnm.world-score`; score-t84-rclim-*.txt):

| kind | t84-rclim | t84-rclim-nc |
|---|---|---|
| market crashes | -0.01369 [-0.02905, +0.00033] | -0.00329 [-0.01656, +0.00950] |
| growth collapses | **-0.00277 [-0.00481, -0.00091]** | +0.00013 [-0.00263, +0.00377] |
| food price shocks | -0.00188 [-0.00605, +0.00264] | +0.00088 [-0.00054, +0.00275] |
| banking crises | **-0.00049 [-0.00084, -0.00013]** | **-0.00049 [-0.00084, -0.00013]** |

### Alerts at 4:1 (`bnm.alerts`, alerts-t84-rclim*.txt)

**t84-rclim**
- Pooled cost 0.300 against 0.298, Δ -0.0020 [-0.0079, +0.0058].
- Food is a significant loss, -0.0292 [-0.0646, -0.0007]: food 2021 falls to 0.179 and is missed.
- Growth -0.0140 and market crashes +0.0175, neither significant.
- 7 of 21 episodes caught, against 8.

**t84-rclim-nc**
- Pooled cost 0.288, Δ **+0.0099 [+0.0019, +0.0188] GAIN**.
- The gain is all market crashes, +0.1328 [+0.0397, +0.2506]. False alarms fall from 81% to 61% of quiet rows, and hits from 88% to 84%.
- The same 8 of 21 episodes are caught as by t80-base. Banking 2006-07, food 2020 and growth 2019 are still missed.

### Calibration and outliers

Country year node, December origins, mean p / Brier:

| kind | span | rate | t80-base | t84-rclim | t84-rclim-nc |
|---|---|---|---|---|---|
| market crashes | 2003-22 | 0.178 | 0.304 / 0.1415 | 0.314 / 0.1552 | 0.310 / 0.1448 |
| market crashes | 2006-07 | 0.957 | 0.463 / 0.2917 | 0.417 / 0.3333 | 0.512 / 0.2501 |
| market crashes (calm) | 2010-12 | 0.080 | 0.237 / 0.1125 | 0.277 / 0.1273 | 0.221 / 0.1098 |
| market crashes (calm) | 2013-19 | 0.088 | 0.292 / 0.1283 | 0.299 / 0.1274 | 0.277 / 0.1329 |
| food | 2003-22 | 0.154 | 0.229 / 0.1449 | 0.226 / 0.1468 | 0.225 / 0.1440 |
| food | 2010-12 | 0.060 | 0.224 / 0.0903 | 0.225 / 0.0906 | 0.218 / 0.0880 |
| food (carried calm) | 2020-22 | 0.415 | 0.174 / 0.3040 | 0.139 / 0.3239 | 0.185 / 0.3001 |
| growth | 2003-22 | 0.118 | 0.092 / 0.0999 | 0.089 / 0.1027 | 0.086 / 0.0998 |
| growth (carried calm) | 2007-08 | 0.219 | 0.119 / 0.1790 | 0.069 / 0.1927 | 0.086 / 0.1873 |
| growth | 2020-22 | 0.047 | 0.141 / 0.0590 | 0.144 / 0.0618 | 0.160 / 0.0671 |
| banking | 2003-22 | 0.032 | 0.045 / 0.0322 | 0.052 / 0.0327 | = t84-rclim |
| banking (carried calm) | 2006-07 | 0.158 | 0.024 / 0.1497 | 0.028 / 0.1487 | = t84-rclim |
| banking | 2008-10 | 0.024 | 0.086 / 0.0285 | 0.097 / 0.0299 | = t84-rclim |

| episode (rate) | t80-base | t84-rclim | t84-rclim-nc |
|---|---|---|---|
| food 2006 (0.418) | 0.547 | 0.535 | 0.547 |
| food 2007 (0.313) | 0.310 | 0.296 | 0.310 |
| food 2010 (0.114) | 0.264 | 0.252 | 0.269 |
| food 2020 (0.493) | 0.153 | 0.112 | 0.140 |
| food 2021 (0.500) | 0.227 | 0.179 | 0.266 |
| market crashes 2006 (0.957) | 0.382 | 0.392 | 0.405 |
| market crashes 2007 (0.957) | 0.542 | 0.442 | 0.618 |
| growth 2007 (0.235) | 0.111 | 0.071 | 0.084 |
| growth 2008 (0.202) | 0.129 | 0.067 | 0.087 |
| growth 2019 (0.571) | 0.055 | 0.053 | 0.051 |
| banking 2006 (0.169) | 0.025 | 0.028 | 0.028 |
| banking 2007 (0.146) | 0.022 | 0.027 | 0.027 |

### The regime rates the world gave

Country year node, rows known by the origin. They were recomputed offline from forecasts.tsv and regime.tsv, and match the issued level in rclim.tsv to within the rows' resolution timing.

| kind, origin (π) | overall | stress rate (weighted rows) | calm rate (weighted rows) | issued |
|---|---|---|---|---|
| market crashes, 2007 (0.99) | 0.252 | 0.344 (212) | 0.189 (317) | 0.344 |
| market crashes, 2010 (0.00) | 0.315 | 0.483 (279) | 0.255 (346) | 0.260 |
| market crashes, 2018 (0.96) | 0.258 | 0.452 (300) | 0.169 (630) | 0.429 |
| banking, 2006 (0.36) | 0.050 | 0.088 (959) | 0.076 (1279) | 0.083 |
| banking, 2007 (0.99) | 0.050 | 0.088 (976) | 0.074 (1392) | 0.085 |
| growth, 2007 (0.99) | 0.056 | 0.065 (1227) | 0.033 (1702) | 0.065 |
| food, 2020 (0.13) | 0.118 | 0.209 (444) | 0.096 (1942) | 0.113 |
| food, 2021 (0.73) | 0.116 | 0.209 (445) | 0.096 (2090) | 0.163 |

### Why: the losses traced (PLAN principle 9)

1. **t84-rclim's fold losses (2007-09, 2010-12, 2020-22): the centring took away a level that the climatology did not give back.**
   - At market crashes and growth, 5a's β·g was carrying the regime's level.
   - In stress, the centring removes sΔ(1 − π̄) = 1.09 sd from each gauge. At market crashes' learned β (0.17, −0.44, 0.59) that is about 1.3 log odds. In calm it adds back the 0.40 sd that had been lowering the level.
   - The climatology put back at most about +0.4 log odds (2007: 0.344 against an overall 0.252). At 2010 its calm rate (0.255) was above the realized 0.08.
   - Results: market crashes 2007 fell 0.542 → 0.442, growth 2007-08 fell 0.12 → 0.07, food 2021 fell 0.227 → 0.179 (missed), and the calm years 2010-12 rose 0.237 → 0.277.
   - Verdict: design. The centring is right only if the regime rates carry the level, and on this history they do not (see 2).
   - Not a bug. The node's gauges match the chain's to 1e-14 (t80-base's frailty.tsv). The rates recomputed offline match the issued level.
2. **The regime rates barely separate, because the classed history does not line up with the regimes.**
   - **Market crashes.** The 2000-02 crashes fall in the windows of origins the chain read as calm (Dec 1999 π 0.06, Dec 2001 0.04). So the calm rate is 0.19-0.26, two to three times the calm years' 0.08. The calm years are calmer than calm history.
   - **Banking.** The 1990s waves fall at origins classed calm (1991-94: the Nordic countries, Japan, Mexico) and at origins classed stress (1995-98: Asia). The two rates are 0.088 and 0.074-0.076.
   - **Growth** separates (0.065 against 0.033), but both stay far below the 0.22 of 2007-08.
   - **Food** separates most (0.209 against 0.096). But the chain reads Dec 2020 as calm (π 0.13), and at 2021 the mixture gives 0.163 at a rate of 0.50.
   - Why: a gauge-classed regime predicts the next 24 months' rate poorly on this history. A stress reading often coincides with a crisis already under way and is followed by recovery (Dec 2008: π 1.00, window 2009-10). The soft weights then pull the two rates together.
   - Verdict: approach. This is the data, not the code.
3. **Banking's Brier loss (-0.00049, in both runs): the classed era's rate replaced the long history's.**
   - Only rows from 1987 on are classed. Banking's rate since 1987 (0.075-0.088 in both regimes) is above its overall rate since 1870 (0.050).
   - So the level rose in both regimes. 2008-10 went 0.086 → 0.097, with more false alarms after the crisis.
   - The gain at 2006-07 is only +0.004 (0.024 → 0.028), at rates of 0.15-0.17.
   - Verdict: design. Classing only post-1987 rows turns the regime climatology into a recent-era climatology wherever the recent era differs from the long one.
4. **t84-rclim-nc: neutral on the fold rule; alerts gain at market crashes.**
   - Uncentred, the climatology adds its small gap on top of β·g. That is the double count the design meant to remove. β is learned once per origin, so it is partly trimmed.
   - Market crashes 2006-07 rise to 0.512 (2007: 0.618). The calm years 2013-19 fall 0.292 → 0.277, and false alarms fall at the 0.2 threshold.
   - Growth 2020-22 rises 0.141 → 0.160: π is 0.61 and 0.64 at 2020 and 2022, the curve's false readings (5b's loss 1).
   - Proper scores: no fold won or lost, and banking loses as in 3.
5. **The two planted gaps** (marginal against conditional scale; centring in a noisy world) are the mechanism of 1 on a small scale. They stay open in the suite.

Bugs found: the vacuous book check in 5b's no-lookahead test, fixed above. None in the runs.

### Verdict

- **t84-rclim, the registered design, is rejected.**
  - It loses three of five folds, and pooled: Brier -0.00145 [-0.00268, -0.00024].
  - Alerts at 4:1 do not improve (Δ -0.0020), and food 2021 is missed.
- **t84-rclim-nc is neutral on proper scores, and not accepted.**
  - Pooled Brier -0.00021 [-0.00118, +0.00070], no fold won or lost. Banking loses: -0.00049 [-0.00084, -0.00013].
  - Its alert gain (+0.0099 [+0.0019, +0.0188], all from market crashes) comes from a variant chosen after the planted test.
  - By the design's own argument, it counts the regime twice.
- **What it shows.** On 1987-2022, the regime read from the gauges does not separate the outcome rates enough to set the level.
  - The moves the gaps need (-1.3 log odds in the calm years, +2 at banking 2006-07) are not in the classed history.
  - The calm years are calmer than calm history, and banking's history is as crisis-prone in calm as in stress.
- **5b's finding stands, for a different reason.** There the loading capped the move. Here the data do not hold the move.
- **Next, not run:**
  - an anchor on the conditional scale (planted gap 1);
  - for banking, gauges of its own at the origin (world credit, house prices), since the financial chain does not class banking's history.
- The option stays off by default. Adoption is the user's decision.
## Banking credit beyond JST: t81-widebank, t82-widebank (bnm-56c.39)

14 November 2026, branch wide-banking (from bis-credit 834376f). t79-bis found that half the banking onsets at the 2006 and 2007 origins (10 of 22, 9 of 18) are outside JST's 18 countries. There the year node has no credit stretches, house prices or booms, and issues a flat 0.021-0.024. Here those countries get the same inputs from the BIS, behind `--wide-credit` (needs `--dated-credit true`; off by default).

### Coverage

The lattice has 130 countries, 18 in JST. Of the other 112, data/slow/series.tsv has BIS credit to GDP (all lenders) and household credit for 23, and real residential property prices for 36. WS_TC.zip adds no country (the same 44 economies) but holds bank credit to the private non-financial sector, which series.tsv lacks (43 economies; scripts/bis-bank-credit.py writes data/derived/bis-bank-credit.csv). WS_SPP.zip adds Malta and Serbia, neither in the lattice.

| country | credit (all lenders) | bank credit | household credit | real house prices | onset rows (origin) |
|---|---|---|---|---|---|
| ARG | 1984 | 1984 | 1994 | - | |
| AUT | 1960 | 1960 | 1995 | 1986 | 2005, 2006 |
| BGR | - | - | - | 1998 | |
| BRA | 1996 | 1996 | 1996 | 2001 | |
| CHL | 1983 | 1983 | 2002 | 2002 | |
| CHN | 1985 | 1985 | 2006 | 2005 | |
| COL | 1996 | 1994 | 1996 | 1988 | |
| CYP | - | - | - | 2002 | 2009, 2010 |
| CZE | 1993 | 1993 | 1995 | 2008 | |
| EST | - | - | - | 2005 | |
| GRC | 1970 | 1970 | 1994 | 1997 | 2008, 2009 |
| HRV | - | - | - | 1997 | 2005, 2006 |
| HUN | 1970 | 1970 | 1970 | 1992 | 2006, 2007 |
| IDN | 1976 | 1976 | 2001 | 2002 | |
| IND | 1951 | 1951 | 2007 | 2009 | |
| ISL | - | - | - | 1981 | 2006, 2007 |
| ISR | 1990 | 1990 | 1992 | 1994 | |
| KOR | 1962 | 1962 | 1962 | 1975 | |
| LTU | - | - | - | 1998 | 2006, 2007 |
| LUX | 1995 | 2003 | 1995 | 2007 | 2006, 2007 |
| LVA | - | - | - | 2006 | 2006, 2007 |
| MAR, MKD, PER, PHL, SVK | - | - | - | 2007, 2000, 1998, 2008, 2006 | |
| MEX | 1980 | 1980 | 1994 | 2005 | |
| MYS | 1964 | 1964 | 2006 | 1988 | |
| NZL | 1960 | 1960 | 1990 | 1962 | |
| POL | 1992 | 1992 | 1995 | 2010 | |
| ROU | - | - | - | 2009 | 2005, 2006 |
| RUS | 1995 | 1995 | 1998 | 2001 | |
| SGP | 1970 | 1970 | 1991 | 1998 | |
| SVN | - | - | - | 2007 | 2007, 2008 |
| THA | 1970 | 1970 | 1991 | 1991 | |
| TUR | 1986 | 1986 | 1986 | 2010 | |
| ZAF | 1965 | 1965 | 2008 | 1966 | |

First year of each annual (fourth-quarter) series. Onset rows are the year node's December origins 2003-22 with an onset in the window.

- **2003-22:** 82 onset rows, 28 at JST countries, 54 outside. With an input usable at the row the origin reads (enough history for the transform): credit stretch 6 (bank credit; 8 with all lenders), household credit 8, house prices 14, any input 16 of 54. The other 38 have no usable BIS input, mostly countries the BIS does not cover (Ukraine, Kazakhstan, Nigeria, Mongolia, Moldova, Azerbaijan, Angola, Ghana, Lebanon and others).
- **2006-08:** at 2006, 6 of the 10 outside the panel get an input (Austria, Hungary, Luxembourg from credit; Croatia, Iceland, Lithuania from house prices alone); at 2007, 4 of 9 (Hungary, Iceland, Lithuania, Luxembourg); at 2008, Greece. Latvia's house prices start in 2006, too late; Romania, Slovenia, Mongolia, Ukraine and Nigeria have nothing.

### Design

- **Same transforms, same lag, same splice.** Each input outside the panel is `bnm.macrohistory/dated-inputs` on the BIS series, exactly as for the JST countries after the splice: stretches against 10 (min 6), 5 (min 4) and 20 years (min 12), the flows, the one-sided HP gap in units of its own past gaps (at least ten, so nineteen years of credit). Each year's December quarter, read at `bis-lag` 6, from row 2002 (the December 2003 origin). Before the splice these countries keep what they had.
- **House prices.** finance/real_house_prices (BIS, real index, log) in place of JST's log of nominal house prices over the CPI. A log index's stretch is free of its base; three-year growth is its three-year log change, as JST's.
- **Growth needs a scale.** JST countries' three-year credit growth is in JST's units (loans over GDP), via each country's ratio of JST's mean level to the BIS's over 1993-2002. Outside the panel there is no JST level, so `bnm.macrohistory/panel-scale` takes the median of the JST countries' ratios, known in 2002:
  - against all-lender credit the ratios run 0.0038-0.0087, median 0.0059: total credit at 1.2-2.6 times bank loans, so the median assumes a typical bank share;
  - against BIS bank credit (`--wide-credit bank`) the median is 0.0105: JST's loans and the BIS's bank credit are the same thing at the same level, so growth is the BIS's own units, a percentage made a ratio.
  A scale-free growth (relative to the country's own level) was considered and rejected: it gives Luxembourg's 2006-09 jump (all-lender credit 209% to 346% of GDP) 66%, as alarming as in pp.
- **Too little history: unknown.** An input whose own history is too short for its transform is nil, and the gauge reads it as the panel mean (0), as before. The displacement invariants (norm, breadth, resonance, flows) need five dimensions and these rows have three, so they stay unknown: a three-dimension norm would be a different quantity under the JST norm's coefficient.
- **Household credit in the extended dimensions** (slot 39) also comes from the BIS for these countries, as `--dated-credit` does for the JST countries.
- **One model, one standardization.** The rows join the same year and half-decade models and the same standardizer. The inputs are z-scores against each country's own past (or growth in JST's units), so a coefficient has the same meaning in both, and the lattice has one model per scale and level. A side effect: the pooled standardizer now includes these countries' values from 2003, which moves the JST rows' gauges slightly (JST rows in t82: Brier +0.00026 [+0.00002, +0.00047] against t79-bis).
- **Two credit series.** `--wide-credit true` uses all-lender credit, the series the JST rows use under `--dated-credit`. `--wide-credit bank` uses BIS bank credit for the credit input, JST's own concept (household credit and house prices are the same in both). Bank credit was added after t81's losses traced to Luxembourg (loss 1 below).

### Tests (test/bnm/wide_credit_test.clj)

- The panel scale is the median of the JST countries' ratios.
- Outside the panel, a country with a JST country's BIS series gets the same stretches, short and long stretches, flows and gap z at every year from the splice. Its growth is the BIS change times the panel scale. House prices are the log index's own stretches and three-year log change. Inside the panel nothing gains house inputs.
- Too short a history stays unknown: no stretch before six past years, no long stretch before twelve, no gap before ten past gaps.
- A value is read only once published: at December 2008 the node reads row 2007 (the June release), in November row 2006. Nothing is read before the splice. The other stretches and the displacement stay unknown.
- Off is t79-bis: no row for a country outside the panel, and a JST country's row past the panel reads the same.
- The wide values cover only countries outside the panel, nothing before the splice.
- `--wide-credit bank` takes the credit input from bank credit, growth in its own units, household credit unchanged.
- `--wide-credit` takes true, bank or false, and refuses true or bank without `--dated-credit true`.

### Runs

t71-stack's command with `--dated-credit true`, banking only (the other twelve kinds copied from t71-stack: under `--without-relations true` the kinds are independent):
- **t81-off**: `--wide-credit false`. Its forecasts, preds, weights and frailty are byte for byte t79-bis's (forecasts sha c61913e6…).
- **t81-widebank**: `--wide-credit true` (171c37d).
- **t82-widebank**: `--wide-credit bank` (70bceeb).

Year nodes, banking (`bnm.links --folds --kinds banking_crisis`; + = the run better; 90% intervals):

| fold | t81 vs t79-bis, Brier | t81 vs t79-bis, log | t82 vs t79-bis, Brier | t82 vs t79-bis, log |
|---|---|---|---|---|
| 2003-06 | +0.00009 [-0.00003, +0.00029] | +0.00193 [-0.00027, +0.00570] | +0.00008 [-0.00002, +0.00024] | +0.00167 [-0.00015, +0.00473] |
| 2007-09 | -0.00005 [-0.00092, +0.00081] | +0.00223 [-0.00215, +0.00757] | +0.00026 [-0.00063, +0.00172] | +0.00258 [-0.00219, +0.00962] |
| 2010-12 | -0.00054 [-0.00162, +0.00009] | -0.00126 [-0.00498, +0.00156] | -0.00020 [-0.00076, +0.00024] | -0.00070 [-0.00323, +0.00166] |
| 2013-19 | **-0.00013 [-0.00028, -0.00002]** | -0.00084 [-0.00212, +0.00017] | **-0.00010 [-0.00021, -0.00002]** | -0.00068 [-0.00163, +0.00013] |
| 2020-22 | **-0.00015 [-0.00042, -0.00000]** | -0.00124 [-0.00300, +0.00006] | **-0.00006 [-0.00014, -0.00000]** | -0.00076 [-0.00174, +0.00016] |
| pooled | -0.00014 [-0.00042, +0.00008] | +0.00003 [-0.00132, +0.00180] | -0.00002 [-0.00022, +0.00022] | +0.00025 [-0.00104, +0.00214] |

Against t71-stack, t82 pooled Brier -0.00001 [-0.00031, +0.00034], log -0.00004 [-0.00176, +0.00206], no fold significant (2013-19 log -0.00105 [-0.00234, +0.00007]). t82 against t81: every fold's Brier point estimate better, pooled +0.00012 [-0.00003, +0.00037]. Over all 13 kinds (`bnm.world-score`), t82 against t79-bis: Brier -0.00000 [-0.00002, +0.00002], log +0.00002 [-0.00009, +0.00015].

Half-decade country nodes (not in the fold rule; countries resampled, 400 reps):
- t81 vs t79-bis: Brier +0.00030 [-0.00021, +0.00092], log +0.00249 [+0.00061, +0.00468];
- t82 vs t79-bis: Brier +0.00008 [-0.00035, +0.00056], log +0.00107 [-0.00065, +0.00305]; vs t71-stack log +0.00421 [+0.00094, +0.00787].

Within-origin AUC, year node, December origins 2003-22:

| rows | t71-stack | t79-bis | t81 | t82 |
|---|---|---|---|---|
| all countries | 0.654 | 0.645 | 0.696 | 0.682 |
| JST | 0.587 | 0.583 | 0.581 | 0.581 |
| outside JST | 0.578 | 0.572 | 0.661 | 0.640 |
| outside JST with a BIS input (673 rows, 16 onsets) | 0.576 | 0.576 | 0.752 | 0.695 |

Half-decade, all countries: 0.447, 0.503, 0.558, 0.527.

Calibration, banking, country year node (rate; mean p and Brier for t71-stack, t79-bis, t81, t82):

| span | rate | mean p | Brier |
|---|---|---|---|
| 2003-22 | 0.032 | 0.045, 0.045, 0.046, 0.046 | 0.0322, 0.0322, 0.0324, 0.0322 |
| 2006 | 0.169 | 0.025, 0.025, 0.025, 0.026 | 0.1600, 0.1602, 0.1598, 0.1599 |
| 2007 | 0.146 | 0.022, 0.022, 0.022, 0.023 | 0.1385, 0.1387, 0.1384, 0.1385 |
| 2008 | 0.035 | 0.047, 0.047, 0.048, 0.048 | 0.0328, 0.0329, 0.0327, 0.0326 |
| 2010-12 | 0.016 | 0.070, 0.072, 0.073, 0.073 | 0.0192, 0.0195, 0.0200, 0.0197 |
| 2013-19 | 0.025 | 0.042, 0.043, 0.043, 0.043 | 0.0246, 0.0246, 0.0247, 0.0247 |
| 2020-22 | 0.000 | 0.030, 0.028, 0.029, 0.029 | 0.0014, 0.0008, 0.0010, 0.0009 |

The rows outside JST with a BIS input: rate 0.024 over 2003-22, mean p 0.044 (t79-bis) and 0.048 (t82); 2013-22, rate 0, mean p 0.038 to 0.041.

### Alerts at 4:1 (`bnm.alerts`)

- **Cost per row, banking:** t79-bis 0.132; t81 0.132, Δ -0.0004 [-0.0023, +0.0012]; t82 0.131, Δ **+0.0008 [+0.0000, +0.0024]** (cheaper; against t71-stack -0.0004 [-0.0032, +0.0027]). Pooled over kinds, t82 against t79-bis +0.0001 [+0.0000, +0.0002].
- **Hits** stay 0 of 82. False alarms 0.4% of quiet rows in t81 (Luxembourg 2010 at 0.379, 2015-21 at 0.10-0.15), 0.3% in t82.
- **The 2006 and 2007 episodes** stay missed: mean p 0.026 at a rate of 0.169, 0.023 at 0.146 (t82).
- **The world node** is unchanged (0.350).

### The 2006-08 onsets

Issued p, t79-bis → t81 / t82:
- outside the panel: Hungary 2006 0.024 → 0.033 / 0.032, 2007 0.021 → 0.026 / 0.025; Lithuania 2006 0.024 → 0.030 / 0.030, 2007 0.021 → 0.026 / 0.026; Luxembourg 2006 0.024 → 0.031 / 0.025, 2007 0.021 → 0.028 / 0.022; Austria 2006 0.024 → 0.027 / 0.029; Iceland 2006 0.024 → 0.026; Croatia 2006 0.024 → 0.025; Greece 2008 0.046 → 0.061 / 0.073. Latvia, Romania, Slovenia, Mongolia, Ukraine and Nigeria unchanged (no input).
- inside: Ireland 2006 0.066 → 0.065, Spain 2007 0.056, 2008 0.104, the USA 2006 0.038, Britain 2006 0.028: unchanged within 0.001 (the standardizer's pooling).

The inputs rank the boom countries up (Hungary's credit stretch +2.8 and gap z +2.6 at 2005, Lithuania's house stretch +3.7, Greece's credit stretch +2.1 to +2.3 and gap z +2.4 to +2.7 at 2005-06) by 10-60%, but from the same level of 0.02. As at the JST countries in t79-bis, the miss is the level, not the ranking.

### Why: the losses traced (PLAN principle 9)

1. **Luxembourg (t81): all-lender credit at a financial centre.** Of t81's 2010-22 loss against t79-bis, Luxembourg is the largest part: its rows lose 0.22 of the summed Brier over 2010-22, and without it 2020-22 goes from -0.00015 to -0.00003 and 2010-12 from -0.00054 to -0.00020. Its all-lender credit is 450% of GDP, mostly the intra-group and cross-border debt of holding companies, and rose from 209% to 346% in 2006-09; its three-year growth (0.81 in JST units) sat at the standardizer's cap of 5, where Spain 2007 is 4.6. Its bank credit is 66-108% of GDP. Verdict: **approach** (the series' concept), fixed by `--wide-credit bank`. It is the same non-bank debt that drove t79-bis's Irish false alarms (Ireland's bank credit falls from 169% in 2009 to 51% in 2015 while all-lender credit stays above 300%). With bank credit, Luxembourg's growth is 0.24 at 2009 and its 2010 p 0.189 (from 0.379); t82 is better than t81 on every fold's point estimate.
2. **2013-22 (t82: -0.00010, -0.00006): booms in the covered emerging markets that did not end in crises.** The largest losses are China (-0.030 summed Brier), Singapore, Luxembourg, Turkey, Thailand, Chile and Malaysia: credit stretches of +2 and more and growth in the top fifth, with no crisis in the catalogue. The rows with a BIS input have no onset in 2013-22 (0 of 370) while the countries without one have all 22. The BIS covers the larger, financially deeper economies, and after 2012 their crisis rate fell to zero while frontier and post-Soviet economies, which the BIS does not cover, had the crises. The node shares one level across countries, so positive credit evidence at the covered rows raises p exactly where the rate is lowest. Verdict: **approach** (coverage selects on a lower rate, and the shared coefficients carry JST's boom-to-crisis link to booms that did not break). A coverage indicator in the gauge set, so the node could learn the covered countries' own rate, is the obvious next step; separate coefficients for these rows would remove the 2006-08 ranking gain, which needs the JST coefficients from the start.
3. **2010-12 (t82: -0.00020, not significant): the denominator after the crisis.** At the December 2010 origin every country outside the panel stood at 0.098 in t79-bis; covered ones rise to 0.13-0.20 (Brazil 0.197, Singapore 0.174, China 0.153, Poland 0.153), where credit to GDP rose as GDP fell in 2009. Verdict: **approach**, t79-bis's loss 1 again.

The runs showed no bugs.

### Reproduction

- `--wide-credit false` (t81-off) gives t79-bis's banking files byte for byte.
- 2026-Q4-r1 reproduces byte for byte through `bnm.ledger/reproduce-issue!` at 70bceeb (8556 lines, forecasts sha bdb361c8…).
- The suite is green at 70bceeb: 1411 tests, 0 failures.

### Verdict

- **Fails the fold rule** in both forms: 2013-19 and 2020-22 lose on Brier against t79-bis (t82: -0.00010 [-0.00021, -0.00002], -0.00006 [-0.00014, -0.00000]), and no fold gains. Not an improvement under the acceptance rule.
- **The ranking improves where the inputs reach:** within-origin AUC outside JST with a BIS input 0.58 → 0.70 (t82; 0.75 in t81), all countries 0.645 → 0.682; half-decade log +0.0011 (t82, n.s.) and +0.0025 [+0.0006, +0.0047] (t81).
- **Alerts:** t82 is cheaper than t79-bis at 4:1 (+0.0008 [+0.0000, +0.0024]) through fewer false alarms, but catches nothing: 0 of 82 hits; 2006 and 2007 still missed.
- **The 2006-08 miss is still the level.** The new inputs lift Hungary, Lithuania, Greece and Austria by 10-60%, from 0.02. Most onsets outside the panel are in countries without BIS data.
- If credit beyond JST is wanted, `bank` is the form: JST's concept, no share guess, and better than all-lender credit at every fold. The option stays off by default.
## 18. Fresh inputs: t72-fresh (bnm-1d8)

§16 found that the growth-collapse year node's main model, `economy`, reads GDP per head and its three-year growth from Maddison at Maddison's releases (`--leak-fixes`), two to eight years behind the origin. WDI's growth per head is on disk and comes out within a year or two. This section audits every input for staleness, adds the fresher source where it measures the same quantity, and scores it.

### Audit

Age is months from the end of the data period to the December origin that reads it, at origins 2003-22: the median over countries and origins, with the range. The year row is bnm.political-gauges/year-row (every kind but banking crises; the half-decade reads six of its columns), the quarter rows bnm.named (political for conflict, wars, coups, protest, violence, growth, inflation and food; financial for currency, sovereign, fiscal and market crashes), the leading gauges bnm.named/leading. Session scratchpad: the ages from `nm/load-series` with `:real-lags` and from bnm.releases.

| kind (scale) | group | input | source as read | age read | fresher on-disk source | its age | adopted |
|---|---|---|---|---|---|---|---|
| all but banking (year, half-decade) | economy | log GDP per head, growth3 | Maddison at its releases | 48 [24-96] | WDI NY.GDP.PCAP.KD (series.tsv economy/gdp_per_capita), dated by the WDI archives | 12 (24 at Dec 2003-04) | **yes**, growth spliced |
| all but banking (year) | demography | population growth3 | Maddison at its releases | 48 [24-96] | WDI SP.POP.TOTL (people/population), archive-dated | 12 (24 at Dec 2003-04) | **yes**, growth spliced |
| all but banking (year) | demography | urban growth5 | NMC urban/total population at releases to 2016, WDI urban share after | 72 [36-228] to 2018, then 12 | WDI SP.URB.TOTL.IN.ZS | 12 | no: national urban definitions, not NMC's cities of 100,000 |
| all but banking (year) | military | soldiers per head, spending per soldier3 | NMC at its releases | 72 [36-228] | WDI MS.MIL.XPND.CD (spending only, raw, not in series.tsv) | 12 | no: no fresher personnel source on disk |
| all but banking (year) | regime, violence, society, patronage | V-Dem | V-Dem, data year Y-1 | 12 | none | | |
| all but banking (year) | demography | infant mortality, working-age share | WDI | 12 | none | | |
| all but banking (year) | demography | tertiary enrolment5 | WDI (UIS) | 24 | none | | |
| all but banking (year) | economy | inflation | WDI FP.CPI.TOTL.ZG (annual average) | 12 | BIS monthly CPI (62 units), FAOSTAT CPI (207) | 1, 9 | no: a twelve-month change at a month is not the annual average |
| all but banking (year) | economy | food inflation | FAOSTAT | 9 | none | | |
| all but banking (year) | inequality | top 10%, bottom 50% | WID at Y-2 | 24 | none | | |
| all but banking (year) | fiscal | real spending growth, balance change | GMD 2026_09 at Y-2 | 24 | none (the WEO files in data/raw/slow/fiscal are 403 pages) | | no |
| all but banking (year) | history, others, world | onsets | the catalogues at their known lag | the outcome's lag | | | |
| growth, market crashes, food (year, quarter-lead) | leading | BAA12, US curve, VIX12, world food12 | FRED, IMF via FRED (`--real-lags`) | 0-2 | none | | |
| political quarters | food, energy | food inflation, world food12, oil12, import shares | FAOSTAT, IMF, WDI | 9, 2, 0, 12 | none | | |
| political quarters | economy | GDP growth | WDI NY.GDP.MKTP.KD.ZG | 12 [12-216] | quarterly GDP (OECD QNA, IMF QNEA; docs/GROWTH-QUARTERLY.md) | 2-4, 7-22 for about 20 countries | no: a four-quarter change is another quantity, and outside the OECD there is no record of when each quarter came out |
| political quarters | economy | inflation | WDI FP.CPI.TOTL.ZG | 12 | BIS monthly CPI, FAOSTAT CPI | 1, 9 | no (as at the year) |
| political quarters | fragility, demography | infant mortality, youth unemployment, population | WDI | 12 | none | | |
| political quarters | climate | temperature, precipitation anomalies | series.tsv | 12 | none | | |
| political quarters | events | protest, violence, coercion | GDELT | 0 | | | |
| political quarters | political economy | profit rate, labour share | PWT at its releases (`--pwt-stale --lag-stale`) | 36 [24-48] | none | | |
| political quarters | political economy | growth per head5 | WDI | 12 | none | | |
| financial quarters | credit, assets, curve, global | BIS credit, house prices, debt service; share prices, yields, VIX, curve; WDI openness | BIS, OECD, FRED, WDI | 6, 6, 6; 1, 1, 0, 0; 12 | none | | |
| banking (year, half-decade) | macrohistory, extended | JST row of Y-1; PWT at releases; WID, GDD, MV, EPWT at Y-1 | JST R6, PWT, ... | 12 (JST, see below), PWT 36 [24-48] | none | | |

Only the two Maddison rows have a fresher source on disk that measures the same quantity. NMC is staler still (19 years at Dec 2003-04, when NMC 1.0's 1985 was the newest published), but no open personnel series is on disk to replace it.

Two lookahead findings came out of the audit (the class of bnm-a1e and bnm-56c.23):

1. **WDI at Dec 2003-04.** series.tsv dates every WDI year nine months after it ends. The WDI Database Archives (data/raw/wdi-archives) show that before 2005 a year first came out in the April edition sixteen months later: 2002 in April 2004, 2003 in April 2005. From September 2005 the September edition holds the year before, and nine months holds (2008 waited for October 2009, 2009 for December 2010), and from 2011 the June or July edition holds it. So at the Dec 2003 and Dec 2004 origins the WDI inputs are a year ahead of publication: 4,249 of the 4,906 WDI annual values series.tsv makes readable at Dec 2003 (4,261 of 4,941 at Dec 2004) were not out; none from Dec 2005. `--fresh-inputs` dates its two WDI series by the archives. The other WDI reads are fixed behind `--wdi-editions` (below), not scored here.
2. **JST in the banking node.** bnm.lattice-banking reads the Macrohistory row of the year before the origin at every origin. JST's first release was 2016. Unlike PWT, Maddison and NMC, JST has no release dating. Dating it would leave the banking node without its main gauges before 2016, a model change rather than a hygiene fix: bead bnm-9vm, for the user's decision.

### The fix

`bnm.world-run --fresh-inputs true` (off by default). The year row's log GDP per head, growth3 and population growth3 are carried past Maddison's read year by WDI's growth per head (NY.GDP.PCAP.KD, series.tsv economy/gdp_per_capita) and population (SP.POP.TOTL, people/population), through the newest WDI year published by the origin (bnm.political-gauges/splice):

- **Growth rates are spliced, not levels.** Each year after Maddison's read year adds WDI's log change for that year to Maddison's log level. The level stays in Maddison's 2011 PPP dollars; WDI's constant-2015-dollar level is never read. growth3 is the change over the three years to the newest spliced year, so it may span Maddison's years and WDI's. This is how the growth-collapse catalogue itself chains WDI on after Maddison (bnm.economic-events). Where Maddison has no value at its read year, or WDI nothing newer, the row is the base's.
- **Each WDI year at its true publication.** scripts/wdi-first-published.py dates every country's year by the first edition of the WDI Database Archives that holds it (data/derived/wdi-first-published.tsv, 42,273 rows; 125 editions, April 2001 to July 2026). bnm.named/load-series `:first-published` makes a value unreadable before that month; bnm.lattice-political/year-row-opts reads the values known at the origin. An edition is dated by the later of its id's and its label's month, so the dating errs late. A year no fetched edition holds is dated after the first edition four years on, or after the last edition. The editions before 2001 hold no values under these series codes, so a year before the earliest edition that does (2002 for growth per head, 2001 for population) is dated to the April edition two years on: the sixteen months the 2002-2004 editions show. The training years matter here: read at series.tsv's nine months, the 1960-2000 rows would have used each year's figures a year before they came out (t72-fresh-v1 did, see below).
- **What is read.** At Dec 2003 the newest WDI year is 2001 (the 2002 figures came out in April 2004), at Dec 2004 2002, and from Dec 2005 the year before the origin for 147-162 of the 169 countries with a Maddison anchor (the rest a year or more further back, where WDI lags). Maddison's read year is 2-8 years back (median 4). The 13 lattice countries without Maddison (BHS, BLZ, BRN, BTN, ERI, FJI, GUY, MDV, PNG, SLB, SOM, SUR, TLS) keep the base's missing value.

`--wdi-editions true` (off by default; lookahead finding 1) reads every WDI annual series (variables.tsv's source "World Bank WDI ...") no earlier than the first archived edition holding its year for 100 countries or more (data/derived/wdi-editions.tsv: years to 2000 in the April edition two years on, 2002 in April 2004, 2003 in April 2005, 2004 in September 2005, then each September to 2008 in October 2009, 2009 in December 2010, then June or July). The archive's inflation series (FP.CPI.TOTL.ZG, eleven editions 2004-10 checked) comes out in the same editions. It is not part of t72-fresh.

Tests:
- bnm.political-gauges-test/fresh-inputs-carry-maddison-on-with-wdi-growth: WDI known through 2013 or 2012 against Maddison's 2010; the level stays Maddison's; nothing newer, or no Maddison anchor, gives the base's row; only the three columns change. It fails on the code before the change (5 assertions).
- bnm.named-test/fresh-inputs-wdi-is-not-read-before-its-first-edition: a year is not readable before its first edition; a year the table lacks keeps series.tsv's date; the values are unchanged.
- bnm.lattice-political-test/fresh-inputs-the-year-row-reads-wdi-as-published-at-the-origin: at Dec 2008 a year first published in April 2009 is not read; off, no :fresh.
- bnm.named-test/wdi-editions-no-wdi-year-before-its-edition: WDI series only, by edition; other sources unchanged.
- bnm.world-run-test/fresh-inputs-option, wdi-editions-option: true, false or absent; anything else refused.

### Run: t72-fresh

t71-stack's command plus `--fresh-inputs true`, at 1ebec06 (data/runs/t72-fresh/README.txt), for the twelve kinds that read the year row. Banking crises read no year row (bnm.lattice-banking builds its own), and without relations (and without `--clim-prior kinds`) the kinds of a world run do not read each other, so banking_crisis/ is copied from t71-stack. Logs: data/runs/logs/run-t72-fresh.log, score-t72-*.txt, alerts-t72-vs-t71.txt.

**t72-fresh-v1, superseded.** The first run (d87e466, data/runs/t72-fresh-v1, logs `*-v1*`) dated only the years the archive holds; years to 2000 kept series.tsv's nine months, a year ahead of their publication. It scored +0.00045 [+0.00001, +0.00101] pooled against t71-stack, most of it market crashes (+0.0059 GAIN, 2003-06 +19.3 ×1000), and its growth node's economy model held 0.79-0.97 of the weight in 1985-95 against t71-stack's 0.37-0.88. With the training years dated (1ebec06) all of that goes: the year row in 1985-95 is then exactly t71-stack's (WDI's newest year at a December origin was the year before last, the year Maddison's fixed offset already read), the economy weights are identical to t71-stack's to 1999, and the market-crash gain is +0.00002. The v1 gain was the lookahead.

**Reproduction with the option off.**
- t71-stack's command for the same twelve kinds at 06b5f27 (t71-repro-fresh): forecasts, weights, preds and frailty identical to t71-stack's for every kind, 48 files (data/runs/logs/repro-t71-fresh.txt).
- **2026-Q4-r1** byte for byte through `bnm.ledger/reproduce-issue!` at d87e466, the tools code of t72-fresh, `--wdi-editions` included (data/runs/logs/repro-r1-fresh.log, 8556 lines, forecasts sha bdb361c8…).
- The suite is green: 1398 tests, 0 failures (data/runs/logs/suite-fresh2.log).

**Year nodes, Brier** (+ = t72-fresh better, 90% intervals resampling countries and years):

| fold | vs t71-stack | vs t53-noclim |
|---|---|---|
| 2003-06 | +0.0004 [-0.0003, +0.0011] | +0.0076 [+0.0048, +0.0103] |
| 2007-09 | +0.0003 [-0.0003, +0.0008] | +0.0167 [-0.0042, +0.0257] |
| 2010-12 | -0.0001 [-0.0003, +0.0002] | +0.0006 [-0.0031, +0.0038] |
| 2013-19 | -0.0002 [-0.0004, +0.0001] | +0.0071 [+0.0027, +0.0112] |
| 2020-22 | -0.0004 [-0.0009, +0.0001] | +0.0024 [-0.0036, +0.0075] |
| pooled | -0.00001 [-0.00026, +0.00026] | +0.0062 [+0.0034, +0.0093] GAIN |

Log pooled: +0.0001 [-0.0009, +0.0010] against t71-stack (2003-06 +0.0018 GAIN, 2020-22 -0.0023 [-0.0053, +0.0004]); +0.0178 [+0.0103, +0.0254] against t53-noclim (t71-stack's: +0.0177). **No fold's interval is below 0 against either bench**: the fold rule passes. On proper scores t72-fresh ties t71-stack.

Per kind against t71-stack (bnm.world-score; Brier, log), every interval spanning 0:
- growth collapses -0.00026 [-0.00087, +0.00038], log -0.0004 [-0.0036, +0.0032];
- currency crises -0.00005, log -0.0008 [-0.0027, +0.0008];
- inflation crises +0.00009, log +0.0012 [-0.0000, +0.0025]; sovereign defaults +0.00008, log +0.0005; violence surges +0.00005;
- food price shocks +0.00005, market crashes +0.00002; the rest within ±0.00002.

By fold (×1000; intervals in data/runs/logs/score-t72-kind-folds.txt; bold where the interval is wholly below 0):

| kind | 2003-06 | 2007-09 | 2010-12 | 2013-19 | 2020-22 |
|---|---|---|---|---|---|
| growth collapses | +1.33 | **-1.87** | +0.52 | **-0.95** | +0.27 |
| market crashes | +2.50 | -0.02 | -1.09 | -0.37 | **-1.42** |
| currency crises | +0.46 | -0.01 | +0.20 | -0.31 | -0.45 |
| fiscal consolidations | +0.04 | -0.05 | -0.06 | +0.01 | -0.10 |
| coups | +0.06 | +0.08 | -0.11 | +0.11 | **-0.35** |
| food price shocks | -0.00 | +5.12 | -0.18 | -0.48 | -3.27 |
| inflation crises | +0.19 | +0.04 | +0.04 | +0.13 | -0.05 |
| sovereign defaults | +0.27 | +0.16 | -0.02 | -0.00 | -0.00 |
| violence surges | +0.00 | +0.00 | +0.00 | -0.00 | +0.32 |

**The growth node** (score-t72-growth-diag.txt), t71-stack → t72-fresh:
- within-origin AUC 0.544 → 0.512 (17 origins); pooled 0.634 → 0.632;
- the spread of p within an origin falls: sd 0.011-0.014 → 0.002-0.004 at Dec 2006-08;
- mean p against the realized rate: +0.34 → +0.35 at the same origin, +0.56 → +0.53 four origins back. The level still lags by about four years;
- calibration: 2003-22 rate 0.118, mean p 0.092 → 0.090, Brier 0.0999 → 0.1002; 2007-08 p 0.119 → 0.117 (rate 0.219), Brier 0.1790 → 0.1816; 2018-19 p 0.138 in both (rate 0.580), Brier 0.4386 → 0.4403.

The fresh growth3 is a different input. Across the 2654 scored rows it correlates with Maddison's growth3 at 0.43; Greece at Dec 2012 reads -1.86 sd against +0.38. As a raw ranker its within-origin AUC is 0.51 (lower growth, higher risk) against Maddison's 0.45: 0.63-0.76 at Dec 2006-09, 0.27-0.42 at Dec 2010-15, where the recoveries after 2009 rank the other way.

**Alerts** (p ≥ 0.2, a miss costing 4; against t71-stack): pooled dcost +0.0033 [-0.0005, +0.0074], no kind's interval below 0. Market crashes +0.0263 [-0.0104, +0.0812] (false alarms 81.1% → 77.3%, hits 88.0% → 87.3%), food +0.0165, growth +0.0035 (hits 25.7% → 26.5%, false alarms 3.4% → 3.5%), fiscal +0.0020; conflict onsets -0.0030 [-0.0079, +0.0000], coups -0.0020. Episodes: the same 8 of 21 caught.

**The outliers** (mean p at the December origin, rate in brackets), t71-stack → t72-fresh:
- Growth: 2007 (0.235) 0.111 → 0.107; 2008 (0.202) 0.129 → 0.129; 2019 (0.571) 0.055 → 0.056. All missed.
- Food: 2020 (0.493) 0.153 → 0.133, missed; 2021 (0.500) 0.227 → 0.224, caught.
- Market crashes: 2006 (0.957) 0.382 → 0.371; 2007 0.542 → 0.543. Both caught.

### Losses traced (PLAN principle 9)

A replay of the growth kind with each run's options (session scratchpad fresh/replay.clj; its year forecasts equal both runs' at all 2864 rows, max |dp| 0) dumps the year country node's models at each December.

1. **Growth collapses 2007-09 (-1.87 ×1000) and 2013-19 (-0.95): the economy model loses its weight because the fresh growth3 ranks the waves with the sign history taught.** The economy model reads log GDP per head, growth3, inflation and food inflation. In both runs it learns growth3 with a positive slope, a boom before a collapse: +0.15-0.16 with Maddison's growth3, +0.11-0.13 with the fresh one to 2010. That slope ranked the late-1990s collapses well with either input: the raw within-origin AUC of growth3 (higher, riskier) is 0.77-0.86 with Maddison's at Dec 1996-2000 and 0.49-0.76 with the fresh one. At Dec 2001-02 it is 0.45 and 0.63 with Maddison's and 0.22 and 0.09 with the fresh one: the countries that collapsed next had grown slowly. These rows resolve 42 months on, so from Dec 2003 the economy model holds 0.40-0.50 of the year country node's weight against 0.71-0.90, and 0.07-0.23 at Dec 2006-09 against 0.44-0.78. The rest goes to the base and world models. At Dec 2007-08 the node therefore reads less of log GDP per head, which ranked the 2009 wave (rich countries collapsed): within-origin AUC 0.72-0.75 → 0.65-0.67, sd(p) 0.011-0.013 → 0.002-0.003. The fresh growth3 ranks 2006-08 the wrong way for the learned slope too (0.24-0.37), while Maddison's 2001 figures were neutral (0.51-0.52). After the 2009 rows resolve the slope falls to +0.06-0.08 (Maddison's: +0.13-0.17), and at Dec 2017-21 the economy model holds 0.16-0.91 against 0.99-1.00, so the 2018-19 ranking reads less of the level too. Neither is a bug: the sign of recent growth before a collapse differs between the 1990s waves and 2009, and Maddison's stale growth3, nearly constant within an origin for years, carried no signal that could be wrong. The level the node issues is about the same (0.107 and 0.129 at Dec 2007-08, against 0.111 and 0.129).
2. **Market crashes 2020-22 (-1.42).** The year country node's `down` model (the coarser scales and the region and world year nodes one origin back, whose gauges are means of the same year rows) holds 0-0.09 at Dec 2017-22 against 0.06-0.20, and `fiscal` 0.77-0.93 against 0.68-0.90. `fiscal` carries the VIX12 false alarms after 2020 (§17 loss 1): mean p 0.411 → 0.416 at Dec 2020 and 0.216 → 0.220 at Dec 2021, at rates of 0.081 and 0.085. The averaging's choice moved with the inputs; no bug.
3. **Coups 2020-22 (-0.35).** The all-inputs model holds the node in both runs; its growth3 and population-growth3 coefficients (and the tensions on growth3) read the new columns. Mean p at Dec 2021 0.050 → 0.052 at a rate of 0.065, AUC 0.71 → 0.70. Small; no bug.

Bugs found in this work:
- **The fresh inputs' training years** (t72-fresh-v1, above): fixed in 1ebec06 before the scores reported here.
- **WDI at Dec 2003-04** (lookahead finding 1): every WDI annual value series.tsv makes readable at those origins came out a year later. Fixed behind `--wdi-editions true` (70e9011), not scored. The same nine months also date WDI's training years before 2001, where the archive shows sixteen; `--wdi-editions` dates them too.
- **JST in the banking node** (lookahead finding 2): bead bnm-9vm, for the user's decision.

### Verdict

- **The audit:** of every input of every kind, only the year row's GDP per head, growth3 and population growth have a fresher open source on disk that measures the same quantity. Maddison is read 24-96 months old (median 48); WDI's growth per head and population, dated by the WDI Database Archives, 12 months from Dec 2005 and 24 at Dec 2003-04.
- **The fix** (`--fresh-inputs true`, off by default) reads them, with growth rates spliced on Maddison's level and each WDI year at its first archived edition. The base and the ledger reproduce byte for byte with it off.
- **On the world it ties t71-stack:** pooled Brier -0.00001 [-0.00026, +0.00026], log +0.0001, no fold lost against t71-stack or t53-noclim, alerts +0.0033 [-0.0005, +0.0074], the same eight episodes caught.
- **It does not make the growth node discriminate.** Within-origin AUC 0.544 → 0.512; the level still lags the waves by about four years. A current growth input does not help a model whose slope was learned on one kind of wave and is applied to another. The growth collapses that matter (2009, 2020) were not visible in the previous year's annual accounts.
- **The lookaheads it uncovered matter more than the staleness.** WDI read at nine months before 2005 is a year early; in the fresh inputs' training years that lookahead alone made a pooled GAIN (t72-fresh-v1). `--wdi-editions` fixes it for every WDI series and should be scored before any base adopts a WDI input change.
- **Adoption** is the user's decision. Every option stays off by default.

## 18. Issuing next-quarter scale: t73-nq (bnm-56c.38)

No issuing scale covered (t, t+3]. The year is (t, t+24], quarter-lead (t+3, t+12], quarter-w2 (t+12, t+24], and quarter-now (step 4a) issues nothing. An onset in the next quarter could only be targeted from origins at least three months before it, before the gauges that lead it had moved.

### Design

docs/RECURSIVE.md step 4b, committed before the code and before any run. In short:
- **`:quarter-next`.** Window (t, t+3], issued at every quarter end. It has its own models and averaging over the quarter-lead's input groups, trial 41's quarter design, its own book rows, errors, weights and frailty. It is written as scale `quarter-next`.
- **A leaf (`:leaf true` in bnm.lattice).** No other node reads it. It is not in the sheaf's base, so the year's `:up` group does not grow and every other row is unchanged byte for byte. It replaces the frailty-only quarter-now (same window and known-at); `--next-quarter` and `--fresh-frailty` are refused together.
- **Its outcome.** The scale reads its own catalogue:
  - food price shocks by month (lag 9);
  - growth collapses by quarter (the GROWTH-QUARTERLY catalogue, merged from origin/growth-q; lag 5, 103 covered units);
  - the other kinds on the run's catalogue.

  Under `--at-risk catalogue` each carries its rule: monthly food grid [1 0], refractory 12; quarterly growth grid [3 2], refractory 60. The other scales keep the run's catalogues, so t71's targets are unchanged.
- **Kinds.** Those whose scale catalogue is sub-annual: coups, protest and violence surges, market crashes, food and growth. Not banking, conflict, war or the annual economic kinds.
- **Known-at.** Window end plus the catalogue's lag: t+6 at market crashes (and coups, protest, violence), t+8 at growth, t+12 at food. Nothing reads past t (planted test).
- **Offset.** The year's forecast carried down to the quarter, pooled 0.5 with named's w1 carried to the quarter. For food, market crashes and growth, r7-at-fx has no named w1 forecast (nor a lead one). The offset is therefore the year's alone, as at their quarter-lead.
- **Frailty.** With `--frailty-gauges true`, the world gauges the scale reads that carry a theory prior set its shock's mean, at the year's priors:
  - market crashes `[:us-curve :baa12 :vix12]`;
  - growth `[:baa12 :us-curve :vix12]`;
  - food `[:world-food12]`.

Code:
- bnm.lattice `:leaf`, and bnm.sheaf/base;
- bnm.lattice-political `quarter-next`, `scales-of`, `known-log-odds`, `target-fn`;
- bnm.world-run `--next-quarter`, `nq-catalogues`, `nq-kinds`, `design-for`;
- bnm.alerts `--scale quarter-next`;
- bnm.nq-score.

### Tests

- **lattice_test bnm-56c-38-*.** The planted world has 100 places. A world gauge read at each quarter end is noise (sd 0.4), or +2.5 at six March origins, and moves the next quarter's monthly log odds by 1.2 times its value. The realized rate is 0.21-0.35 at the episodes, against about 0.02 otherwise.
  - The next-quarter scale issues at least 0.2 at every episode origin. The quarter-lead and the year issued three months earlier, whose windows hold the same quarter, imply under 0.08 for it. Calm quarters average under 0.06.
  - The leaf leaves every other scale's forecasts, book, weights and frailty as they are without it. The same scale without the leaf mark moves the year.
  - No lookahead: events redrawn after a cut change nothing issued by it.
  - A scale cannot be both a leaf and frailty-only.
- **lattice_political_test.** The scale and its place in the order; the w1 offset carried to the quarter; the target read from the scale's own catalogue at its own lag.
- **world_run_test.**
  - The option, and its refusal beside `--fresh-frailty`.
  - The scale's catalogues, kinds and at-risk rules.
  - Its design.
  - Its frailty gauges: only those with a theory prior (world food12 has none at growth).
- **nq_score_test.** The causal climatology, the quarter-lead's implied hazard, the lags, and the alert layer reading the scale at every origin.
- **Bug fixed on the way.** Merging origin/growth-q dropped `--growth-outcomes` from `run-catalogues` (structure had moved catalogue building there), so the option was silently ignored. Separately, `--at-risk catalogue` gave the quarterly growth catalogue the annual rule (a January grid). Both are fixed, with tests (bnm-56c-38-run-catalogues-reads-growth-outcomes, -at-risk-knows-the-quarterly-growth-catalogue).
- **Suite.** Green: 1411 tests, 0 failures (data/runs/logs/suite-t73.log).
- **Reproduction.**
  - t73-nq against t71-stack, for food, growth and market crashes: forecasts.tsv, weights.tsv and frailty.tsv are byte-identical once the quarter-next lines are dropped, and preds.tsv is byte-identical (data/runs/logs/repro-t73-nq.txt).
  - 2026-Q4-r1 reproduces byte for byte through `bnm.ledger/reproduce-issue!` (data/runs/logs/repro-r1-nq.log; forecasts sha bdb361c8…). That run builds all 13 kinds through the refactored scale, target and offset code with the option off.
  - t71-stack was not rerun in full with the option off. Its three changed kinds are covered by t73-nq's identity above, and the other ten by the 2026-Q4-r1 reproduction's code path.

### Run

t73-nq = t71-stack's command + `--next-quarter true`, at b05d3e1, for food, growth collapses and market crashes (15 minutes). The other ten kinds are copied from t71-stack, since they are independent under `--without-relations true`. Coups, protest and violence would get the scale but were not run (data/runs/t73-nq/README.txt).

**Year nodes against t71-stack:**
- +0.00000 in every fold, Brier and log (score-t73-folds-vs-t71-stack.txt).
- Year alerts identical: cost 0.298, 8 of 21 episodes caught (alerts-t73-vs-t71-stack.txt).
- The fold rule holds trivially: the scale adds rows and changes none.

### The scale's own scores

Country nodes, quarter-end origins 2003-22, resolved rows (score-t73-nq.txt). Brier and log differences, + = the next quarter's loss is lower; 90% intervals resampling countries and years.

| kind | rows | onsets | mean p | Brier | clim | ql-imp | Brier vs clim | log vs clim | Brier vs ql-imp | log vs ql-imp |
|---|---|---|---|---|---|---|---|---|---|---|
| food | 11142 | 264 | 0.025 | 0.0250 | 0.0360 | 0.0243 | +0.0110 [+0.0002, +0.0300] | +0.0258 [+0.0005, +0.0675] | -0.0007 [-0.0029, +0.0007] | +0.0004 [-0.0085, +0.0081] |
| growth | 4659 | 136 | 0.017 | 0.0285 | 0.0286 | 0.0283 | +0.0002 [-0.0010, +0.0017] | +0.0009 [-0.0220, +0.0229] | -0.0002 [-0.0021, +0.0017] | -0.0047 [-0.0493, +0.0347] |
| market crashes | 3156 | 79 | 0.036 | 0.0223 | 0.0247 | 0.0238 | +0.0024 [-0.0011, +0.0077] | +0.0218 [-0.0013, +0.0553] | +0.0015 [-0.0009, +0.0053] | +0.0085 [-0.0043, +0.0272] |
| pooled (kinds equal) | | | | | | | +0.0045 [+0.0005, +0.0107] | +0.0162 [-0.0004, +0.0376] | +0.0002 [-0.0013, +0.0019] | +0.0014 [-0.0158, +0.0194] |

- **The references.**
  - clim: the kind's rate among the scale's country rows resolved by t.
  - ql-imp: the quarter-lead's forecast at t-3 for (t, t+9], carried to (t, t+3] as 1 - (1 - p)^(1/3) and scored on the scale's outcome. For food and growth the quarter-lead's own target is a different catalogue.
- **The food gain over climatology is 2004 alone.** From 2005 (score-t73-nq-from2005.txt):
  - food: +0.0002 [-0.0001, +0.0006] against climatology, +0.0005 [-0.0001, +0.0013] against ql-imp;
  - pooled: +0.0010 [-0.0005, +0.0035] and +0.0007 [-0.0008, +0.0025].

  In 2004 both the node and the climatology start uninformed (loss 1).
- **Market crashes** are the one kind with an edge, and it is not significant: +0.0024 Brier and +0.022 log against climatology.

Alerts at 4:1 (p ≥ 0.2), cost per row (alerts-t73-nq-quarter-next.txt, score-t73-nq.txt):

| kind | next quarter (hit / FA) | clim | ql-imp | dcost vs clim | dcost vs ql-imp |
|---|---|---|---|---|---|
| food | 0.118 (2.3% / 2.6%) | 0.144 | 0.095 | +0.026 [+0.000, +0.065] | -0.023 [-0.073, +0.001] |
| growth | 0.122 (2.2% / 0.8%) | 0.117 | 0.117 | -0.005 [-0.014, +0.000] | -0.005 [-0.014, +0.000] |
| market crashes | 0.092 (15.2% / 0.7%) | 0.100 | 0.102 | +0.009 [-0.006, +0.035] | +0.010 [-0.003, +0.036] |
| pooled | | | | +0.010 [-0.002, +0.023] | -0.006 [-0.025, +0.005] |

**Episodes.** There are 26 quarter-end origins with a rate at least twice the kind's; 5 of them have a rate of at least 0.2. None is caught.

**Where the alerts fire** (rows alerted, onsets among them):

| kind | origin | alerts | onsets | note |
|---|---|---|---|---|
| food | Jun and Sep 2004 | 293 | 6 | loss 1 |
| growth | Dec 2008 | 23 | 3 | |
| growth | Dec 2020 | 16 | 0 | loss 4 |
| market crashes | Mar and Jun 2008 | 23 | 11 | |
| market crashes | 2009 | 7 | 0 | |

**The outlier quarters** (rows, realized rate, mean p issued; caught at 0.2):

| kind | origin | rows | rate | next quarter | clim | ql-imp |
|---|---|---|---|---|---|---|
| food | Sep 2021 | 146 | 0.048 | 0.017 | 0.018 | 0.010 |
| | Dec 2021 | 142 | 0.099 | 0.014 | 0.018 | 0.013 |
| | Mar 2022 | 130 | 0.215 | 0.023 | 0.018 | 0.022 |
| | Jun 2022 | 102 | 0.137 | 0.028 | 0.018 | 0.026 |
| market crashes | Jun 2007 | 47 | 0.000 | 0.036 | 0.037 | 0.054 |
| | Sep 2007 | 47 | 0.000 | 0.054 | 0.036 | 0.047 |
| | Dec 2007 | 47 | 0.128 | 0.082 | 0.036 | 0.049 |
| | Mar 2008 | 41 | 0.146 | 0.190 | 0.036 | 0.048 |
| | Jun 2008 | 35 | 0.429 | 0.187 | 0.037 | 0.071 |
| | Sep 2008 | 20 | 0.850 | 0.150 | 0.038 | 0.076 |
| | Dec 2008 | 3 | 0.333 | 0.362 caught | 0.041 | 0.067 |
| growth | Sep 2008 | 66 | 0.136 | 0.018 | 0.011 | 0.005 |
| | Dec 2008 | 57 | 0.298 | 0.184 | 0.011 | 0.004 |
| | Mar 2009 | 40 | 0.125 | 0.124 | 0.011 | 0.004 |
| | Dec 2019 | 81 | 0.136 | 0.021 | 0.013 | 0.029 |
| | Mar 2020 | 71 | 0.831 | 0.007 | 0.013 | 0.031 |
| | Jun 2020 | 15 | 0.133 | 0.004 | 0.013 | 0.007 |

Where its gauges move, the scale moves the right way:
- market crashes in 2008: four to five times climatology, and 2.5 times the quarter-lead's implied hazard;
- growth at Dec 2008: 0.184, against 0.004 for the quarter-lead.

It reaches 0.2 nowhere that matters.

### Why: the losses traced (PLAN principle 9)

β at the country nodes (frailty.tsv; the gauges in the order listed above):

| kind | gauge | prior | learned 1999-2023 |
|---|---|---|---|
| market crashes | `:us-curve` | -0.4 | +0.03 to +0.11 |
| | `:baa12` | +0.5 | +0.05 (1999), +0.19 to +0.28 (2002-23) |
| | `:vix12` | +0.25 | -0.05 to -0.12 |
| growth | `:baa12` | +0.4 | +0.09 to +0.32 |
| | `:us-curve` | -0.3 | -0.14 (1999) to +0.10 (2023) |
| | `:vix12` | +0.3 | +0.07 (1999), -0.02 to -0.10 (2008-19), +0.29 (2020-23) |
| food | `:world-food12` | +0.3 | +0.21 to +0.42 |

1. **Food 2004: the uninformed start.**
   - Food's monthly catalogue covers places from January 2004. Until the node's first row resolves, twelve months later, it issues an even 0.5, and so does the causal climatology.
   - That gives 293 alerts at Jun and Sep 2004, for 6 onsets.
   - This is bnm-56c.26's uninformed start. `--clim-prior kinds` addresses it, but the base does not run that option.
   - It accounts for all of food's Brier gain over climatology and its alert loss against the quarter-lead.
   - Not a bug of the scale. Not changed, since the base's command is fixed.
2. **Growth Mar 2020 (rate 0.831, issued 0.007): a carried calm, and gauges that had learned nothing.**
   - Rows are known 8 months on, so at Mar 2020 the last filtered origin was Jun 2019. There z = -1.39 at ρ = 0.95 (σ = 1.0, the grid's edge, bnm-02u): the 2015-19 calm, carried. Run forward it is -1.19, less the half variance 0.5.
   - The gauges read VIX12 +4.0 sd, BAA12 +1.6 and the curve -1.1. But β had moved to [0.28, 0.03, -0.02], so β·g = +0.34.
   - The shock issued was about -1.35, which puts the forecast below climatology.
   - The VIX's β fell from its prior +0.3 to about 0 over 2008-19. There a high 12-month VIX change mostly followed collapses already counted, at units that were then busy or refractory.
   - Even at the theory priors with z = 0, the issue would have been about 0.065. One precedent (2008-09) in the gauges' span cannot support a +5 log-odds move.
   - **Approach and information, not a bug.** The carried calm is the year's mechanism (sections 7 and 8), now at three months.
3. **Market crashes 2008 (rate 0.43-0.85 at Jun-Sep 2008, issued 0.15-0.19): theory priors that the 1980s-90s quarters overturned.**
   - By 1999 the next quarter's VIX12 β was -0.07 and the curve's +0.05, against priors of +0.25 and -0.4. Only BAA12 kept its sign, at half its prior.
   - At Sep 2008 BAA12 read +3.1 sd (β·g +0.65), and the node issued about four times climatology.
   - The curve's sign is a horizon mismatch. Inversion leads recessions and bear markets by 2-6 quarters (LEADING.md "Priors"). At a three-month horizon the curve is already steep again, with the Fed cutting, when the crashes come. The year's prior does not fit this horizon.
   - **Approach.** Step 4b fixed the priors for the year and took them unchanged; a horizon-specific prior chosen after these scores would be post hoc. Recorded, not changed.
4. **Growth Dec 2020 (16 alerts, no onset): a carried shock.**
   - The Mar 2020 origin's rows, known in Nov 2020, filtered z to +3.4, and the grid moved to ρ = 0.8.
   - At Dec 2020 that state was run forward three quarters (+1.7, less 0.5), at the units still at risk, which did not collapse.
   - This mirrors loss 2: an AR(1) shock carries a one-quarter wave forward. Approach.
5. **Food 2022 (rate 0.10-0.22, issued 0.014-0.028): the information limit LEADING.md found.**
   - World food12 read +1.4 to +2.6 sd from Sep 2021 to Mar 2022. At β 0.30-0.35 that is +0.4 to +0.8, about doubling a 0.018 base.
   - Food's own z was 12 months stale (lag 9 + 3) and read -0.24 to +0.32 when issued from Sep 2021 to Mar 2022.
   - The 2022 surge followed the invasion of February 2022. No gauge read at Dec 2021 or Mar 2022 supports a tenfold move.
   - **Information limit.**

**Bugs found:** only the growth-q merge's, fixed above. None in the runs:
- the leaf reproduces t71-stack exactly;
- the β and z read from frailty.tsv account for each issue;
- the gauge columns are read at t.

### Verdict

- **The scale works as designed.**
  - In the planted world it issues the gauge-announced shock that the coarser scales cannot.
  - On the world it changes no row of any other scale, so the fold rule is met with zero change.
  - It issues for the quarter at hand.
- **On its own rows it is level** with a causal climatology and with the quarter-lead's implied hazard, once the 2004 uninformed start is set aside. From 2005, pooled Brier is +0.0010 [-0.0005, +0.0035] and +0.0007 [-0.0008, +0.0025]. Market crashes are the only kind with an edge, and it is not significant.
- **No outlier quarter is caught** except Dec 2008 at market crashes (3 rows). The 2008 crash, growth at Dec 2008 and growth at Mar 2020 move the right way, but far short of 0.2.
- **What limits it:**
  - z carried at ρ 0.95 (growth) through calms and waves (losses 2 and 4);
  - theory priors set for a 24-month window, overturned at three months for the curve and the VIX (loss 3);
  - the size of 2020 and 2022, beyond anything one or two precedents can teach (losses 2 and 5).
- **Where to act next.** This scale is where a horizon-specific prior, or a regime state that switches on the gauges (step 5), would act. By itself it does not reach the episodes.
- **Not merged into structure.** Adoption is the user's decision, and the option stays off by default.

### Horizon priors: t76-nq-hp (in-sample for the choice)

The user allowed priors specific to the next quarter, on condition that they are flagged as in-sample: they were chosen after seeing 2008, 2020 and 2022 at the three-month horizon in t73-nq. They are in docs/LEADING.md "Priors at the next quarter", committed (653221a) before the code and the run:
- the curve centred at 0 at both kinds (its 2-6 quarter lead);
- VIX12 +0.4 at market crashes (clustering) and +0.5 at growth (Bloom's 4-6 month trough);
- BAA12 kept;
- world food12 +0.2 and food12 × imports +0.35 (a quarter's share of a year's pass-through).

Every 2003-22 number below is in-sample for that choice.

- **Code.** `bnm.lattice-political/horizon-priors` and `named-prior-for`; `world-run --horizon-priors true`, which needs `--next-quarter true` and `--leading-priors true` (4e54ae1). Only the next-quarter scale reads them, in its models and its frailty's β. Off by default.
- **Tests.** The priors, the scales they reach, the option and its refusals (lattice_political_test, world_run_test bnm-56c-38-horizon-priors-*).
- **Run.** t76-nq-hp = t73-nq's command + `--horizon-priors true`, the same three kinds; the other ten copied from t71-stack.
- **Reproduction.**
  - Without its quarter-next lines, every file of the three kinds is byte-identical to t71-stack (repro-t76-nq-hp.txt).
  - Year folds against t71-stack are +0.00000 (score-t76-folds-vs-t71-stack.txt).
  - 2026-Q4-r1 reproduces byte for byte at 4e54ae1 (repro-r1-nq-hp.log, sha bdb361c8…).

**Against t73-nq**, on the scale's rows (score-t76-vs-t73-quarter-next.txt; + = t76's loss lower):

| kind | Brier | log |
|---|---|---|
| food | +0.00003 [-0.00003, +0.00010] | -0.00011 [-0.00080, +0.00061] |
| growth | +0.00003 [-0.00019, +0.00031] | +0.00231 [-0.00034, +0.00632] |
| market crashes | +0.00016 [-0.00008, +0.00050] | +0.00073 [-0.00037, +0.00214] |
| pooled | +0.00007 [-0.00005, +0.00021] | +0.00098 [-0.00019, +0.00226] |

**Against the references** (score-t76-nq-hp.txt and -from2005.txt):
- 2003-22, against climatology: Brier +0.0046 [+0.0005, +0.0108], log +0.0172 [+0.0006, +0.0397]. As in t73, both rest on the 2004 uninformed start.
- From 2005: +0.0011 [-0.0006, +0.0038] against climatology and +0.0007 [-0.0009, +0.0028] against ql-imp, pooled.
- Market crashes: +0.0029 [-0.0011, +0.0093] against climatology from 2005, the edge a little larger and still not significant.

**Alerts at 4:1** (alerts-t76-nq-hp-quarter-next.txt):

| | t76-nq-hp | t73-nq |
|---|---|---|
| cost, pooled | 0.109 | 0.111 |
| dcost against t73-nq | +0.0014 [-0.0005, +0.0052] | |
| market crashes: cost (hits) | 0.088 (22.8%) | 0.092 (15.2%) |
| growth: cost (hits) | 0.121 (4.4%) | 0.122 (2.2%) |
| food: cost | 0.119 | 0.118 |
| episodes caught, of 26 | 3 | 0 |

The three episodes caught are market crashes Mar 2008 and Jun 2008, and growth Dec 2008. Against climatology and ql-imp from 2005 the alert cost is level: +0.003 [-0.004, +0.016] and +0.003 [-0.003, +0.017].

**Outlier quarters**, mean p in t76-nq-hp (t73-nq) / rate:

| kind | origin | t76 (t73) | rate |
|---|---|---|---|
| market crashes | Dec 2007 | 0.094 (0.082) | 0.128 |
| | Mar 2008 | **0.214 caught** (0.190) | 0.146 |
| | Jun 2008 | **0.202 caught** (0.187) | 0.429 |
| | Sep 2008 | 0.162 (0.150) | 0.850 |
| | Dec 2008 | 0.386 caught (0.362) | 0.333 |
| growth | Dec 2008 | **0.222 caught** (0.184) | 0.298 |
| | Mar 2009 | 0.150 (0.124) | 0.125 |
| | Mar 2020 | 0.008 (0.007) | 0.831 |
| | Jun 2020 | 0.005 (0.004) | 0.133 |
| food | Sep 2021-Jun 2022 | 0.014-0.027 (0.014-0.028) | 0.05-0.22 |

**Why so little: the data overturned the new priors as they did the old** (frailty.tsv, β at the country nodes):

| kind | gauge | horizon prior | learned 1999 | learned 2005-19 |
|---|---|---|---|---|
| market crashes | `:us-curve` | 0.0 | +0.22 | +0.19 to +0.25 |
| | `:baa12` | +0.5 | +0.05 | +0.18 to +0.26 |
| | `:vix12` | +0.4 | +0.03 | +0.08 to -0.08 |
| growth | `:baa12` | +0.4 | +0.11 | +0.13 to +0.29 |
| | `:us-curve` | 0.0 | +0.03 | +0.06 to +0.15 |
| | `:vix12` | +0.5 | +0.19 | +0.13 to -0.04 (+0.33 after 2020) |
| food | `:world-food12` | +0.2 | +0.22 | +0.21 to +0.40 |

1. **The curve.** From 0 the market-crash β went straight to +0.2: a steep curve goes with a crash in the next quarter. This is the re-steepening before and in bear markets that motivated the 0 prior, and the data give it a sign. At growth the curve's β stays small. The 0 prior removed t73's pull in the wrong direction, so the curve now adds to the 2008 level: at Mar and Jun 2008 it read +0.5 sd.
2. **The VIX.** Theory's short-horizon prior (+0.4, +0.5) is overturned again: β was about 0 at both kinds by 2005-08. A high 12-month VIX change comes mostly after a crash or a collapse has happened, when the units that crashed or collapsed are busy or refractory and leave the at-risk set (as in t73, loss 2). Within the at-risk set the gauge then reads high in quiet quarters, such as 2002, 2009 Q2-Q4 and 2011. The 12-month change is the wrong transform at this horizon: it measures the crash already under way. The prior cannot fix that, and is overturned within a decade of quarters. A level or 3-month change read before the event (LEADING.md "Growth 2020") would be a different gauge. That is recorded, not built: choosing it now would be a second in-sample choice.
3. **Growth Mar 2020 still 0.008.**
   - At Jun 2019, the last origin known by Mar 2020: β = [0.26, 0.13, 0.03] and z = -1.31 at ρ 0.95.
   - The gauges then read BAA12 +1.58, the curve -1.07 and VIX12 +4.01, so β·g is about +0.41 - 0.14 + 0.14 = +0.41. The carried calm takes it back below climatology.
   - With β at the horizon priors and z = 0, the issue would have been about 0.1. The prior was gone before 2020.
4. **Food.** World food12's β stayed near its prior (+0.21 to +0.40), so lowering the prior changed little (Brier +0.00003). 2022 is the same information limit as in t73 (loss 5).

**Bugs:** none. The option touches only the next quarter, its β start where LEADING.md says (market crashes and growth: the first filtered rows of frailty.tsv hold exactly the priors, before the gauges have history), and the other scales reproduce.

**Verdict on the horizon priors.**
- In-sample, they move the scale the intended way at 2008: three episodes caught against none, market-crash hits 15% → 23%, Brier and log a hair better. None of these is significant.
- They do not reach Mar 2020 or 2022.
- Given that they were chosen after seeing these episodes, and that the gain is within noise even in-sample, they are no evidence for the scale.
- The limit is the gauge's transform and the carried calm, not the prior: sd 0.25 lets twenty years of quarters overturn any prior on VIX12.
- Not adopted. The option stays off by default.
## Delay test on the base of record: t86 (bnm-pjg.6)

Written 18 November 2026, before any run. The s2 test (docs/PHASE-CHANGES.md, "Round 4's delay test") delayed t50's year rows; the base has since adopted the leak fixes, the leading gauges at the quarter-lead and year nodes (`--leading`, `--leading-priors`, `--lead-std history`) and those gauges in the frailty mean (`--frailty-gauges`). This tests the base's adopted groups as they stand.

Runs, each t80-base's command (data/runs/t80-base/README.txt) with one change, thirteen kinds, one at a time:
- **t86-ldelay**: `--lead-delay 3`, every leading gauge read three months late at every node and in the frailty mean (bnm.lattice-political/delayed-lead).
- **t86-nolead**: without `--leading`, `--leading-priors`, `--lead-std` and `--frailty-gauges` (with no leading gauge the frailty mean has none to read), the reference for the leading gauges' gain.
- **t86-ydelay**: `--year-delay 1`, the political and economic kinds' year rows a year late (banking's own table not delayed, as in s2).

Scores (bnm.links): `--runs` against the bench for the pooled year and quarter-lead nodes, `--folds` for the year nodes by fold, and the alert table.

Rule, fixed now:
1. **Leading gauges.** G = t80-base against t86-nolead, G_d = t86-ldelay against t86-nolead, pooled log, year and quarter-lead nodes each. If G's interval does not lie above zero at a scale, the gauges have no gain there to test, and that is the result at that scale. Where it does, the gain survives the delay if G_d ≥ G/2 and t86-ldelay loses no fold against t80-base with a 90% interval below zero. Otherwise the gain rests on the latest quarter and is flagged for review; nothing is removed without the user's decision.
2. **Year rows.** No run without the year gauges exists for this base, so t86-ydelay is read against t80-base alone: a pooled log loss with its interval below zero, or a fold lost that way, means the year gauges' gain rests on the latest year's row, as s2 found for t50. The leak fixes date Maddison, NMC and PWT by release, so a loss here no longer points to those sources.

## Banking's frailty out of phase: t88 (bnm-g5t.29)

Written 18 November 2026, before any run.

**The finding.** t80-base's banking year country node has a pooled AUC of 0.371 over 2003-2022 (82 onsets in 2558 rows), below chance, while its AUC within each December origin is 0.641. The ranking within a year is moderate; the level across years runs against the rate. It dates from the frailty: t53-noclim, without it, has a pooled AUC of 0.553 (within-year 0.625); t57-frailty, the first run with it, 0.374 (0.593), and every base since keeps that (t65-gauges 0.379, t71-stack 0.379, t80-base 0.371). The year node's frailty takes ρ 0.8, sd 1.0 at every origin from 2000. Its filtered state by origin: -1.3 to -1.6 at 2003-04, +1.6 at 2006-07, -0.5 to -1.1 at 2010-11. Each is known about two years after its origin, so the state issued at Dec 2006 carries 2003-04's calm and the one issued at 2009-11 carries the wave: with a lag near the waves' spacing, the persistent shock is in anti-phase. Mean issued p is 0.025 at Dec 2006 (rate 0.169) and IRL, DNK, SWE and BEL issue 0.20-0.29 at Dec 2009-10, when few new crises began.

Checked and not the cause: crises under way. data/slow/events.tsv has no episode durations (its fifth column is the latest month an onset could be dated), so banking's at-risk set drops only a crisis's onset quarter. With the ESRB's end-of-crisis-management dates and Laeven-Valencia's end years, 162 of the 2558 rows are mid-crisis; without them t80-base's pooled AUC is 0.352 and within-year 0.628. A gap in the target, recorded (bnm bead to follow), not the inversion.

Runs, banking only (`--kinds banking_crisis`; the other twelve kinds copied from t80-base, independent under `--without-relations`), at the integrate branch, one at a time:
- **t88-off**: t80-base's command. Its banking forecasts must equal t80-base's byte for byte (the off path of every option merged into integrate).
- **t88-rho0**: the same with banking's frailty at ρ 0 only (`:frailty {:rhos [0.0]}`): a common shock with no persistence carried across origins.
- **t88-nofrail**: the same without a frailty at banking (`:frailty nil`).

Rule, fixed now: against t80-base, banking year nodes, `bnm.links --folds` (no fold lost with its 90% interval below zero, pooled Brier gain) and the alert table at 4:1. Pooled and within-year AUC reported beside them, not as the rule. A run that passes is a candidate; adoption is the user's decision.

### Results (18 November 2026)

t88-off's banking forecasts equal t80-base's byte for byte: the integrate branch reproduces banking with every option off.

Banking year nodes against t80-base (`bnm.links --folds`; logs data/runs/logs/score-t88-*.txt, alerts-t88-*-vs-t80-base.txt):

| fold | t88-rho0 Brier | t88-nofrail Brier |
|---|---|---|
| 2003-06 | +0.00137 [-0.00124, +0.00504] | +0.00083 [-0.00166, +0.00432] |
| 2007-09 | +0.00459 [+0.00082, +0.00912] GAIN | +0.00310 [-0.00024, +0.00623] |
| 2010-12 | +0.00254 [+0.00002, +0.00583] GAIN | +0.00191 [-0.00040, +0.00483] |
| 2013-19 | +0.00002 [-0.00042, +0.00054] | -0.00006 [-0.00053, +0.00049] |
| 2020-22 | -0.00164 [-0.00183, -0.00145] LOSS | -0.00172 [-0.00196, -0.00149] LOSS |
| pooled | +0.00107 [-0.00005, +0.00242] | +0.00062 [-0.00032, +0.00180] |

- Pooled AUC: t80-base 0.371, t88-rho0 0.578, t88-nofrail 0.495; within-year 0.641, 0.629, 0.602.
- Alert cost, banking: t80-base 0.132, t88-rho0 0.128 (+0.0035 [+0.0000, +0.0094]), t88-nofrail 0.129. Episodes caught: 0 of 2 in all three; mean p at Dec 2006-07 is 0.052 and 0.051 (rate 0.169, 0.146), against t80-base's 0.025 and 0.022.
- **Verdict: both fail the fold rule** (2020-22, the calm years after COVID's exogenous rows are left out: a level near 0.05 where t80-base's carried calm issued lower). Not adopted.
- **What it shows.** The persistence is what inverts the level: without it the pooled AUC goes from 0.37 to 0.58 and 2007-12 gain. But no variant lifts the level before the wave (0.05 at a rate of 0.17): with the frailty neutral, nothing in the node moves the level with the build-up. Removing the lagged carrier restores neutrality, not anticipation. The level needs a state built from the stocks and flows (the redesign proposed with this result: stretched stocks meeting turning flows, aggregated across countries, as the shock's mean, learned from 1870 with theory's signs).

### What sets the level: four checks (18 November 2026, after t88)

Scripts in docs/studies/ (exploratory, written after seeing 2008: in-sample for design, not a test).

1. **The pattern is general** (kinds_level.py). The yearly mean p's correlation with the yearly rate, year country nodes 2003-2022, t53-noclim → t80-base: sovereign defaults -0.51 → -0.64, inflation -0.41 → -0.57, currency -0.50 → -0.47, coups -0.35 → -0.41, banking -0.19 → -0.32, war -0.24 → -0.28; market crashes -0.21 → +0.48, growth -0.40 → +0.34, food +0.10 → +0.34. The level runs against the rate wherever it is learned from outcomes (climatology, history counts, the frailty); the three kinds that track it read a state at the origin (the leading gauges). Within-year AUC is 0.73-0.88 at the political kinds: ranking is not the failure, timing is.
2. **A world turn on JST 1880-2016** (turn_study.py, turn_dims.py). The share of countries with credit stretched and house-price growth slowing leads the share starting a crisis in the next two years (r +0.23; +0.29 since 1950; 0.35 → 0.65 before 1990-92, 0.39 → 0.67 before 2007-08), where the count of recent crises carries nothing (+0.04). The same turn with every dimension weighed equally carries nothing (+0.00): the dimensions that matter differ, and an equal weighting drowns them.
3. **Learned combinations, out of sample by era** (learn_combos*.clj; each era predicted from models fit on the years before it). 2000-2016: credit alone AUC 0.714, level r +0.76, log skill +0.045; credit plus every dimension's stretch and turn, slopes shared across eras with each era's deviation partially pooled (augur.hier/grouped-slopes), AUC 0.746, r +0.75, +0.040; the same with world aggregates of each dimension, AUC 0.620, r -0.10, -0.064. World-level weights learned from about ten waves invert the level out of sample (t85's failure again); country-level stocks aggregate to the level bottom-up; era pooling beats ridge and horseshoe; the learned combinations add ranking, not log score, over credit on JST's 18 countries.
4. **Coverage** (t80-base and t88-rho0, banking year rows 2003-2022). JST's 18 countries (28 onsets): AUC 0.394 → 0.664, level r -0.15 → +0.30. The others (54 onsets, two thirds of them): AUC 0.356 → 0.441, level r -0.33 → -0.18. Where the stocks exist the approach works; most crises are where the node has none (the commodity and emerging-market waves of 2013-16).

## Banking coverage from declared signals: t92 (bnm-7bh step 1)

Written 18 November 2026, before any run. Chosen after "What sets the level" (two thirds of banking onsets outside JST's 18 countries, where the year node reads almost nothing) and t88: an in-sample choice, scored on every fold all the same.

**Design.** `--banking-coverage true` appends to banking's year country row nine signals declared through bnm.signals (docs/SIGNALS.md), read point in time for every country, from series loaded only under the option (the off path reads the same database as before):

| name | series, read | prior mean (sd 0.25) | why |
|---|---|---|---|
| :tot12 | trade/commodity_tot, change over 12 months | -0.2 | a terms-of-trade fall precedes commodity-bust crises |
| :tot12-x-exporter | the same times fuel and metal export shares (two years back, /100) | -0.3 | the fall matters where commodities are the exports (Eberhardt & Presbitero 2021) |
| :tot-vol12 | trade/commodity_tot, volatility over 12 months | +0.1 | volatility, not credit, predicts crises where the primary sector is large |
| :reserves | debt/reserves_months, value | -0.2 | the buffer against a sudden stop |
| :reserves12 | debt/reserves_months, change over 12 months | -0.2 | a draining buffer |
| :ca-stretch | debt/current_account_gdp, stretch against its previous 10 published years (at least 6), capped at 5 | -0.2 | a widening deficit is the external side of a boom |
| :pcredit-stretch | finance/private_credit_gdp (WDI), stretch as above, spread floored at 2% of the level | +0.3 | the credit boom, for every country (Schularick & Taylor 2012) |
| :pcredit-turn | the same series, the turn (a stretch past 1 moving back) | +0.3 | the stretched stock meeting a turning flow (docs/INVARIANTS.md) |
| :pcredit3 | finance/private_credit_gdp, change over 36 months | +0.2 | credit growth |

They form one group, `:coverage`, at the year node, standardized by the node's own standardizer (pooled over countries and the origins before t), with the priors above by name. Nothing else changes.

**Runs**, banking only (the other twelve kinds copied from t80-base), one at a time:
- **t92-off**: t80-base's command on this branch: banking byte for byte t80-base's.
- **t92-cov**: `--banking-coverage true`.
- **t92-cov-rho0**: the same with banking's frailty at ρ 0 (`:frailty {:rhos [0.0]}`), t88-rho0 plus the coverage.

**Rule, fixed now.** Against t80-base, banking year nodes: the fold rule (no fold lost with its 90% interval below zero, pooled Brier gain), and the alert table at 4:1. Reported beside it, not as the rule: t92-cov-rho0 against t88-rho0 (what the coverage adds to the neutral frailty), pooled and within-year AUC split JST / outside JST, and the yearly level's correlation with the rate.

### Results (18 November 2026): the coverage never enters; late dimensions are locked out of the averaging

- t92-off's banking forecasts equal t80-base's byte for byte.
- t92-cov against t80-base and t92-cov-rho0 against t88-rho0: every fold's difference under 1e-5 (Brier and log). The coverage changed nothing, so the rule is moot: not adopted, not a test of the coverage.
- **Why.** The coverage group's weight at banking's year country node is 0 at every origin. Its signals are read (Dec 2013: Angola's reserves 6.6 months, Iceland's private-credit stretch -1.05), but the group enters the averaging in 1965 at 2.2e-7. Every group does the same: while its inputs are absent it is dormant, an intercept-only model under another name, and it carries that record; at its first live origin its weight equals the base model's then (t80-base, weights.tsv): 0.17 for groups live by 1880, 3.5e-5 for household (1888), 2.1e-7 to 4.7e-7 for profitability (1956), production, debt, exposure, sectoral, external, credit-wide (1965) and distress (1976). By then the leaders have a century of evidence over the intercept, and with forgetting at 0.995 a year a late group must beat them by about 15 nats before it carries weight. Every dimension whose data starts after about 1900 is locked out of the year node's averaging, whatever it says: most of the extended dimensions, and every coverage signal outside the JST panel.
- This is a design property of the averaging, not a code error: each model's record is right for what it predicted. It bears on the thesis directly (new dimensions must be able to earn weight). Bead to follow; the fix is a registered design choice, not part of t92.

## Late entry and the coverage, together: t93 (bnm-1hu, bnm-7bh)

Written 18 November 2026, before any run. `:late-entry :prior` (9d67c29): a group live for the first time at a node that has issued before enters at its prior share (equal shares here), the others renormalized; from then on its record is its own. Planted (test/bnm/late_entry_test.clj): a group reading the true signal from month 240 carries 3e-4 of the weight ten years on without it (the all-inputs model carries the signal meanwhile) and over 0.05 from its first year with it; a late noise group enters at 1/7, decays, and costs the log score nothing. The rule is uniform: the error-based groups, dormant at a node's first origin, enter at their prior shares a period later too, so the base moves from its first origins on.

Runs, banking only (other kinds from t80-base), one at a time, with `--set` adding `:late-entry :prior`:
- **t93-entry**: t80-base's command with `:late-entry :prior`. What unlocking the existing late groups (household, inequality, profitability, production, debt, exposure, sectoral, external, credit-wide, distress) does alone.
- **t93-entry-cov**: the same with `--banking-coverage true` (t92's signals, which can now enter).
- **t93-entry-cov-rho0**: the same with banking's frailty at ρ 0.

Rule, fixed now: each against t80-base, banking year nodes: the fold rule (no fold lost with its 90% interval below zero, pooled Brier gain) and the alert table at 4:1. Reported beside it: each against the one before it (what each step adds), the weights the late groups and the coverage reach, AUC pooled and within year split JST / outside JST, the level's correlation with the rate, calibration by decile, and the split by years since the country's last crisis (first-time crises: rate 0.084 at a mean p of 0.044 in t80-base).

## Long baselines at banking: t94 (bnm-3j8)

Written 18 November 2026, before any run. From docs/TESTBED.md "The baseline absorbs the boom": against 60 years (at least 10) in place of ten (at least six), the planted turn's recovered share of the oracle's skill went from 0.21, -0.41, -0.32 to 0.35, 0.01, 0.19 (credit waves, the lattice) and from 0.11, 0.07, 0.15 to 0.22, 0.23, 0.48 (synchronized). `--long-baseline N` (this commit) sets every level stretch banking's year node reads to N years (at least 10): bnm.macrohistory's specific dimensions, the BIS splice under --dated-credit, and the extended stretches; the flows keep ten years, so one thing changes. The displacement invariants (norm, breadth, resonance) are built from the specific stretches, so they move with it.

Runs, banking only (other kinds from t80-base), one at a time:
- **t94-off**: t80-base's command on this commit: banking byte for byte t80-base's.
- **t94-long60**: `--long-baseline 60`.
- **t94-long60-entry**: the same with `:late-entry :prior`.
- **t94-long60-entry-rho0**: the same with banking's frailty at ρ 0.

Rule, fixed now: each against t80-base, banking year nodes, the fold rule and the alert table at 4:1. Reported beside it: each against the one before it, pooled and within-year AUC (JST / outside), the level's correlation with the rate, calibration by decile.

### t93 results (18 November 2026)

Banking year nodes (`bnm.links --folds`; logs data/runs/logs/run-t93-*.txt):
- **t93-entry** against t80-base: no fold moves past 0.0003 Brier (2013-19 +0.00001 [+0.00000, +0.00002], the rest within noise), pooled -0.00004 [-0.00013, +0.00003]: neutral, not a pooled gain. The late groups do enter (year country weights at 1990: distress 0.89, debt 0.05, sectoral 0.03; at 2006: stretches 0.55, booms 0.16, distress 0.08, sectoral 0.07, funding 0.06, household 0.05), so the lock-out is gone, but what they carry is about what the early groups carried. Pooled AUC 0.360, within-year 0.598.
- **t93-entry-cov** against t93-entry: every fold within 0.00002: the coverage still adds nothing when it can enter (its group does not reach 0.03 of the weight at 1990, 2006 or 2015).
- **t93-entry-cov-rho0** against t80-base: t88-rho0's pattern (2007-09 +0.00369 [+0.00018, +0.00691], 2010-12 +0.00254 [+0.00001, +0.00583], 2020-22 -0.00164 [-0.00186, -0.00143] LOSS); against t88-rho0, pooled -0.00017 [-0.00047, +0.00001], log -0.00113. Fails the fold rule. Dec 2006-07 p 0.051 and 0.050 (rates 0.169, 0.146).
- **Verdict:** none adopted. Late entry is right in principle and removes the lock-out (bnm-1hu), but on banking it changes nothing worth a base change, and the coverage carries nothing through ten-year stretches. The testbed's finding (a ten-year baseline absorbs the boom) is the next test, t94.

## Against a reference that knows only that crises cluster (bnm-3j8)

From reports/Cross domain detection transfer.md (earthquake forecasting, Luen & Stark: a rule that alarms after every large event beats a shuffle at P < 0.001). docs/studies/clustering_reference.clj: at each December origin, a logit refit each year on the rows before it, reading the share of the country's region and of the world with an onset in the two years whose outcomes are known (origins t-24 and t-36). t80-base's year country rows, 2003-2022, log score per row (run less reference) and AUC (run / reference):

| kind | run - reference | AUC |
|---|---|---|
| banking crises | **-0.0065** | 0.371 / 0.426 |
| sovereign defaults | **-0.0064** | 0.517 / 0.570 |
| inflation crises | +0.0013 | 0.704 / 0.490 |
| currency crises | +0.0124 | 0.693 / 0.443 |
| coups | +0.0131 | 0.764 / 0.607 |
| war onsets | +0.0193 | 0.866 / 0.613 |
| protest surges | +0.0206 | 0.785 / 0.684 |
| violence surges | +0.0338 | 0.719 / 0.640 |
| fiscal consolidations | +0.0374 | 0.553 / 0.390 |
| conflict onsets | +0.0446 | 0.842 / 0.712 |
| growth collapses | +0.0616 | 0.634 / 0.442 |
| market crashes | +0.0670 | 0.755 / 0.391 |
| food price shocks | +0.0964 | 0.664 / 0.343 |

Banking and sovereign defaults lose to it: both financial, both with a level against the rate. Every other kind beats it.

**Banking: target or pipeline** (docs/studies/banking_credit_check.clj). On the lattice's own banking year rows and labels at JST's 18 countries, a logit on the published JST row's credit stretch and three-year credit growth, refit each year on rows whose outcomes are known (three years after the origin): 1990-2002 AUC 0.805 (lattice 0.501), 2003-2020 AUC 0.699 and log skill against climatology +0.0227 (lattice 0.367 and -0.0509); on JST's own crisis flags the same (0.701 / 0.316). The labels mostly agree (1990-2020: 38 lattice onsets, 30 JST, 26 both). The lattice reads these very inputs (its year gauge for credit is JST's stretch of the year before, Spearman 1.00 at every December checked, without --dated-credit), and the groups that read them hold most of the weight. So the target and the inputs are not the fault: the lattice loses the signal between its inputs and its forecast. Under --dated-credit the gauge follows the BIS from 2003 (Spearman 0.58-0.83 with JST's stretch, some countries opposite in sign: BIS credit from all lenders against JST's bank loans), but the inversion predates it (t71-stack's pooled AUC 0.379).

### t94 results (18 November 2026)

t94-off's banking forecasts equal t80-base's byte for byte. Banking year nodes against t80-base:
- **t94-long60**: pooled +0.00001 [-0.00011, +0.00015], 2010-12 -0.00033 [-0.00055, -0.00008] LOSS. Within-year AUC 0.641 -> 0.707 (the testbed's prediction: the ranking within a year recovers), pooled AUC 0.382 (the level still the frailty's).
- **t94-long60-entry**: pooled -0.00024 [-0.00052, -0.00004] LOSS, 2010-12 -0.00103 LOSS; within-year 0.713, pooled 0.352.
- **t94-long60-entry-rho0**: 2007-09 +0.00351 [+0.00017, +0.00665], 2020-22 -0.00163 [-0.00193, -0.00135] LOSS; pooled AUC 0.566, within-year 0.667; against t88-rho0 pooled -0.00066 [-0.00127, -0.00020] LOSS (2010-12 -0.00274). Calibration still inverted at the top (decile 10: p 0.088, rate 0.031). Dec 2006-07 p 0.051, 0.050.
- **Verdict:** none adopted. The long baseline restores the ranking within years, as planted, but no setting moves banking's proper scores: the lattice's combination loses what its groups read (bnm-ris; next, t95's trace of each group's issued forecast).

### Where the banking signal is lost: each group's own forecast (t95-trace, bnm-ris)

t95-trace is t80-base's command with `--trace-groups` (b56812b): its banking forecasts equal t80-base's byte for byte, and each group's issued predictive at the year country node is written out (docs/studies/banking_groups.py). Within-year AUC at JST's 18 countries (pooled AUC mixes the level, which every group shares through the frailty and the climatology: the base model's p is one value across countries at each origin):

| group | 1980-2002 | 2003-2022 | mean weight 1980-2002 |
|---|---|---|---|
| booms (three-year credit growth) | **0.727** | 0.609 | 0.151 |
| stretches (credit, mortgages, house prices) | **0.701** | 0.493 | 0.148 |
| funding | 0.672 | 0.498 | 0.055 |
| household | 0.648 | 0.544 | 0.015 |
| invariants | 0.624 | 0.679 | 0.014 |
| bank equity | 0.540 | 0.600 | **0.277** |
| fiscal | 0.514 | 0.395 | **0.132** |
| external | 0.471 | 0.514 | **0.099** |
| combined | 0.540 | 0.577 | |

The combined forecast's within-JST AUC is 0.540-0.609 in every run (t65-gauges, t71-stack, t79-bis, t80-base, t88-rho0, t94-long60), before and after the splice.

1. **The averaging does not weigh what the groups know.** In 1980-2002 the groups that read credit rank JST's countries at 0.70-0.73, the plain logit's level, and carry 0.15 each; bank equity (0.54), fiscal (0.51) and external (0.47) carry 0.51 between them. A group's weight is its evidence pooled over every country at the node, about 130, and the groups that read JST's dimensions differ from the intercept only at JST's 18: elsewhere their inputs are missing (the mean, 0), so their record there is the intercept's and the evidence that separates them is diluted by the rows they cannot see. The cross-sectional twin of the lock-out (bnm-1hu): a group should be judged where it has data.
2. **The splice degrades the credit stretch from 2003.** Under --dated-credit the stretches group's within-JST AUC falls from 0.701 to 0.493 (the gauge follows the BIS's credit from all lenders, Spearman 0.58-0.83 with JST's bank loans' stretch); booms holds better (0.609). The BIS's bank credit (`read-bank-credit`, JST's concept) is the matching series for the splice.

## The banking fixes together: t96 (bnm-ris)

Written 18 November 2026, before any run. From "Where the banking signal is lost" and docs/TESTBED.md: (1) the splice degrades the credit stretch from 2003, `--splice-credit bank` splices JST's loans with the BIS's bank credit instead of all lenders' (approved by the user); (2) the averaging does not weigh what its groups know: `:presence :per-place` (a group with no input at a place out of that place's mixture, its record there the base's) with evidence counted once per origin (`:weighting {:rule :temper :power :per-place}`), since each period's evidence summed over about 130 countries' rows decides on small edges; (3) the ten-year baseline absorbs booms (`--long-baseline 60`); (4) the frailty's persistence sets the level in anti-phase (`:rhos [0.0]`). On the testbed (2) adds little where the groups learn little, so banking, where JST's groups rank at 0.70-0.73 within years, is its real test.

Runs, banking only (other kinds from t80-base), one at a time:
- **t96-off**: t80-base's command on this commit: banking byte for byte t80-base's.
- **t96-bank**: `--splice-credit bank`.
- **t96-pp**: `:presence :per-place` and `:weighting {:rule :temper :power :per-place}`.
- **t96-all**: (1) to (4) together.

Rule, fixed now: each against t80-base, banking year nodes: the fold rule and the alert table at 4:1. Reported beside it: pooled and within-year AUC (JST / outside), the clustering reference comparison, calibration by decile, and t96-all's group trace (`--trace-groups`).

### t96 results (18 November 2026)

t96-off's banking forecasts equal t80-base's byte for byte. Banking year nodes against t80-base:
- **t96-bank** (`--splice-credit bank`): no fold lost, pooled +0.00010 [-0.00004, +0.00028], log +0.00049: neutral, not a pooled gain. Within-year AUC 0.655 (t80-base 0.641); within JST 2003-22 0.493 (0.577).
- **t96-pp** (`:presence :per-place`, evidence once per origin): LOSS at 2007-09 (-0.00198), 2010-12 (-0.00271), 2013-19 (-0.00029), 2020-22 (-0.00005) and pooled (-0.00090 [-0.00157, -0.00037]); within-year AUC 0.482. Worse on every count.
- **t96-all** (bank splice, per-place, long baseline 60, ρ 0): 2020-22 -0.00143 [-0.00154, -0.00133] LOSS, pooled +0.00053 [-0.00050, +0.00177]; pooled AUC 0.547, within-year 0.517.
- **Verdict:** none adopted. The per-place averaging was the trace's reading ("the averaging does not weigh what its groups know"), and it is wrong or incomplete: taking the unseeing groups out of each place's mixture and tempering the evidence moves the weight among groups that all forecast badly; it does not let the credit groups carry the forecast. The plain logit on two credit inputs (AUC 0.70 on these rows, CALIBRATION "Against a reference that knows only that crises cluster") is still far ahead of every lattice variant tried (best within-year 0.71, pooled at most 0.58).

## A theory forecast as banking's year offset: t97 (bnm-ris)

Written 18 November 2026, before any run. The user's thesis, known priors as the base and the model learning the combinations: on banking's own rows a logit on two credit inputs ranks JST's countries at 0.70 within years where no lattice variant passes 0.58 pooled, and the year node has no offset (each of its 28 groups learns from the intercept). `--theory-offset true` (this commit, bnm.theory): the year node's offset is that logit, on the node's own standardized credit stretch and three-year credit growth (a missing value the mean), refit at each December origin on the rows whose outcomes are known by then; a subregion, region or the world takes the chance any member has a crisis. The quarter offsets are unchanged. On the testbed (5 seeds) the theory offset moves the log skill by under 0.006 either way (credit waves +0.0092 -> +0.0097, commodity bust +0.0125 -> +0.0128, partial coverage -0.0038 -> -0.0006, synchronized +0.0412 -> +0.0400, mixed channels -0.0121 -> -0.0177): there the plain logit and the lattice already capture about the same share; banking is where they part.

Runs, banking only (other kinds from t80-base), one at a time:
- **t97-off**: t80-base's command on this commit: banking byte for byte t80-base's.
- **t97-theory**: `--theory-offset true`.
- **t97-theory-rho0**: the same with banking's frailty at ρ 0.
- **t97-theory-long-rho0**: the same with `--long-baseline 60` (the theory reads the long stretch too).

Rule, fixed now: each against t80-base, banking year nodes: the fold rule and the alert table at 4:1. Reported beside it: pooled and within-year AUC (JST / outside), the clustering reference comparison, calibration by decile, and the theory offset alone scored on the same rows.

### t97 results (18 November 2026)

t97-off's banking forecasts equal t80-base's byte for byte. Banking year nodes against t80-base:

| run | pooled Brier | fold lost | pooled AUC | within-year AUC | Dec 2006 p (rate 0.169) | alert cost (t80-base 0.132) |
|---|---|---|---|---|---|---|
| t97-theory | -0.00020 [-0.00085, +0.00030] | 2010-12 (-0.00183) | 0.385 | **0.704** | 0.026 | 0.131 |
| t97-theory-rho0 | +0.00080 [-0.00062, +0.00262] | 2020-22 (-0.00181) | **0.648** | 0.654 | **0.064** | **0.128** (+0.0035 [+0.0000, +0.0110]) |
| t97-theory-long-rho0 | +0.00077 [-0.00099, +0.00305] | 2020-22 (-0.00185) | **0.664** | 0.627 | **0.074** | 0.131 |

- t97-theory-rho0 gains 2007-09 (+0.00594 [+0.00107, +0.01422], log +0.05084 [+0.00462, +0.11790]); its alerts catch 2.4% of onset rows (t80-base none) at a false-alarm rate of 0.3%. The best banking forecast so far by every measure but one: the level rises before the 2008 wave (0.064 and 0.058 at Dec 2006-07, against 0.026 and 0.023).
- **The one loss is 2020-22, the same in every variant without the persistence** (t88-rho0 -0.00164, t93-entry-cov-rho0 -0.00164, t94 -0.00163, t96-all -0.00143, here -0.00181): a fold whose rate is about zero, where the persistent frailty's carried calm happened to issue lower.
- **Verdict:** none passes the fold rule (2020-22). Not adopted.

## Theory offset with a short persistence: t98 (bnm-ris)

Written 18 November 2026, before the run, and chosen after seeing t97: in-sample for 2020-22 and every fold, flagged as such. t97-theory-rho0 loses only 2020-22, a fold of almost no onsets (Lebanon 2019 is the only banking onset since 2019; Vietnam 2022 and Sri Lanka 2023 are borderline in Laeven-Valencia and left out, as always), where the persistent frailty's carried calm issued lower. Between ρ 0.8 (anti-phase, t80-base) and ρ 0 (no memory): the frailty's grid at banking's nodes restricted to ρ in {0, 0.5}, a year or two of memory.

Run, banking only: **t98-theory-rho05**: t97-theory-rho0's command with `:frailty {:rhos [0.0 0.5]}`. Rule: against t80-base, the fold rule and the alert table at 4:1; beside it pooled and within-year AUC, the 2006-07 level, the frailty's chosen ρ by origin.

### t98 result (18 November 2026, in-sample)

t98-theory-rho05 against t80-base: 2007-09 +0.00467 [+0.00101, +0.01108] (log +0.04192), 2020-22 -0.00123 [-0.00163, -0.00089] LOSS, pooled +0.00071 [-0.00026, +0.00207]; pooled AUC 0.501, within-year 0.669; Dec 2006-07 p 0.048 and 0.046; alert cost 0.129 (+0.0023 [+0.0000, +0.0067]). The grid took ρ 0.5 at every December origin from 1990. The short memory gives back a third of the 2020-22 loss and part of the gain (pooled AUC 0.648 -> 0.501, the 2006 level 0.064 -> 0.048). Fails the fold rule (2020-22). Not adopted.

**Where banking stands.** Every forecast that rises before the 2008 wave issues about the base rate (0.05) in 2020-22, when the catalogue has no onset, and loses that fold to t80-base, whose persistent frailty carried the 2010s' calm into it: the mechanism that inverts it before waves is the one that wins the calm fold. With the fold rule as it stands, no variant tried passes; t97-theory-rho0 is the best forecast by every other measure. Whether a fold with no onsets should be able to veto it is the rule's question, the user's to decide.

## Two speeds: a slow era level without the wave memory, t99 (bnm-5lr)

Written 18 November 2026, before any run. The user named the level's failure to fall in long calms a defect (PHASE-CHANGES, amendment of 18 November). The persistent frailty (ρ 0.8, sd 1) holds calm down only through the same carried memory that inverts it before waves; ρ 0 loses the memory and the calm with it. Two speeds: the transient shock at ρ 0 (no carried wave memory) plus the frailty's persistent level, a random walk with a small step (`:level-sds [0.0 0.05 0.1 0.2]`, chosen by the grid, filtered jointly with the transient; the existing t58 design). On the testbed's calm eras it removes ρ 0's excess (+0.0112 -> 0.0000) and keeps most of the skill (docs/TESTBED.md).

Runs, banking only (other kinds from t80-base), one at a time:
- **t99-twospeed**: t80-base's command with `:frailty {:rhos [0.0] :level-sds [0.0 0.05 0.1 0.2]}`.
- **t99-theory-twospeed**: the same with `--theory-offset true`.

Rule, fixed now: each against t80-base, banking year nodes, the fold rule as amended 18 November and the alert table at 4:1; beside it pooled and within-year AUC, the 2006-07 level, and the 2020-22 level (mean p against the rate, the calm defect itself), with the level the grid chose by origin.

### t99 results (18 November 2026)

Banking year nodes against t80-base, the fold rule as amended:
- **t99-twospeed**: 2007-09 +0.00283 [+0.00023, +0.00527]; 2020-22 (0 onsets, thin) -0.00068, a third of ρ 0's loss there (mean p 0.0378, t97-theory-rho0 about 0.054); pooled -0.00021 [-0.00136, +0.00120]: **fail** (no pooled gain). Pooled AUC 0.450, within-year 0.583; alert cost 0.130.
- **t99-theory-twospeed**: 2007-09 +0.00382 [+0.00116, +0.00855]; 2010-12 (6 onsets) -0.00272 [-0.00559, -0.00021] LOSS; 2020-22 thin -0.00065 (mean p 0.0369); pooled -0.00038: **fail**. Within-year AUC 0.723 (the best yet), pooled 0.471; alert cost 0.133.
- **Verdict:** none adopted. The slow level holds the calm down (2020-22 at 0.037 against ρ 0's 0.054, the testbed's result), but on banking it also carries the 1990s waves' level into 2003-06 and 2010-12: a random-walk level learned from lagged outcomes has the anti-phase's problem at a slower speed. The calm defect stays open (bnm-5lr); t97-theory-rho0 remains the best candidate and passes the amended rule.

## The calm from banks' funding: t100 (bnm-5lr)

Written 18 November 2026, before the run. What at the origin tracks banking's world level (docs/studies/calm_level.clj, calm_liquidity.py, on t80-base's rows; studied before this registration, so in-sample in that sense): the rate known by then correlates -0.40 with the world rate over 2003-22 (it chases the last era); the JST countries' mean credit stretch +0.40, but it is high in the 2003-04 calm and after 2008. Banks' funding separates the calms: the mean loans-to-deposits ratio against its own ten years was +8 to +10 points through 2001-08 and -6 to -11 through 2011-21. As a world level alone, refit as known, it has the best pooled Brier of the levels studied (0.03111, constant 0.03140, t80-base's banking 0.03221) and gains 2010-12 and 2013-19, but issues 0.043 in 2020-22 (t80-base about 0.03): it lowers the calm, it does not reach it. A study, not the lattice.

Run, banking only (other kinds from t80-base): **t100-world-rho0**: t97-theory-rho0's command with `--theory-world true`: the theory offset also reads the mean over countries of the loans-to-deposits stretch (bnm.lattice-banking/theory-world-inputs). Rule: against t80-base, the fold rule as amended 18 November and the alert table at 4:1; beside it pooled and within-year AUC, the 2006-07 level and the 2020-22 level against the rate.

### t100 result (18 November 2026)

t100-world-rho0 against t80-base: 2003-06 -0.00046 [-0.00576, +0.00672]; 2007-09 **+0.00598 [+0.00115, +0.01411]**; 2010-12 +0.00184 [-0.00042, +0.00498]; 2013-19 +0.00030 [-0.00001, +0.00059]; 2020-22 (0 onsets, thin) -0.00131 [-0.00219, -0.00060]; pooled +0.00094 [-0.00049, +0.00274], log +0.00995. **Passes the fold rule as amended.** Pooled AUC 0.635, within-year 0.653; Dec 2006-07 p 0.063 and 0.058; alerts catch 2.4% of onset rows at 0.3% false alarms, cost 0.128 (+0.0039 [+0.0000, +0.0114]). Against t97-theory-rho0 it is better in every fold but 2003-06 (2010-12 +0.00141 -> +0.00184, 2013-19 +0.00006 -> +0.00030, 2020-22 -0.00181 -> -0.00131, pooled +0.00080 -> +0.00094). The 2020-22 level falls from about 0.054 to 0.043; t80-base issued about 0.030 and the rate was 0. The calm defect is reduced by a fifth to a third, not closed: what remains, the stocks on disk do not show (studied: credit stretch, growth, funding, the levels carried).

Note, 18 November 2026: `--theory-world` now takes `funding` (the panel's bank funding alone, t100's run, so t100 is `--theory-world funding`) or `true` (that and the world signals outside the panel, below).

## The level outside the panel: reserves, t101 (bnm-5lr)

Written 18 November 2026, before the run. In t100 about a hundred of the 130 countries, those outside the Macrohistory panel, issue the same p (about 0.043) every year: the theory has no inputs for them, so they sit at the pooled rate, which carries the 1990s emerging-market wave; their rate was 0.029 in 2013-19 and 0 in 2020-22. The 2020-22 loss splits between them (-0.33 of summed Brier) and the panel (-0.19; there, credit over GDP jumped in 2020 as GDP fell and guaranteed loans rose: France 1.12 -> 1.28). A study on these countries' rows (docs/studies/calm_em.py; in-sample in that it preceded this registration): the world mean of their reserves in months of imports, as known by the origin, refit as known, has the best pooled Brier of the stocks studied (0.02377; constant 0.02409, the lattice 0.02478) and issues 0.021 in 2013-19 and 0.014 in 2020-22; external debt, the current account, private credit and pegs do worse.

Run, banking only: **t101-reserves-rho0**: t100's command with `--theory-world true`: the theory also reads the world mean of reserves over the countries outside the panel, standardized against its own earlier origins (bnm.lattice-banking/theory-world-signals, world-level). Rule: against t80-base, the fold rule as amended and the alert table at 4:1; beside it the 2020-22 level, panel and outside apart, and against t100. The panel's 2020 credit jump is a separate defect, left for its own run.

### t101 result (18 November 2026)

t101-reserves-rho0 against t80-base: 2003-06 +0.00071 [-0.00084, +0.00313]; 2007-09 **+0.00279 [+0.00046, +0.00558]**; 2010-12 **+0.00333 [+0.00039, +0.00705]**; 2013-19 **+0.00053 [+0.00012, +0.00097]**; 2020-22 -0.00075 [-0.00202, +0.00027] (its interval now reaches zero); pooled **+0.00112 [+0.00027, +0.00218]**, log +0.01209 [+0.00439, +0.02203]. **The first banking candidate that passes the fold rule as it stood before the amendment**, and the first with a significant pooled gain. The level outside the panel: 2013-19 0.043 -> 0.034 (rate 0.029), 2020-22 0.041 -> 0.028 (t80-base 0.028). The panel's 2020-22 level stays high (0.047), the 2020 credit jump. The cost: the level falls everywhere, 2006-07 p 0.039 and 0.025 (t100 0.063 and 0.058), pooled AUC 0.555 (t100 0.635), alerts catch no onset row (t100 2.4%), alert cost 0.130 (t100 0.128).

## The panel's 2020 credit jump: t102 (bnm-5lr)

Written 18 November 2026, before the run; in-sample (2020 prompted it). In t101 the panel's 2020-22 level stays high (0.047) because of the Dec 2022 origin: France 0.274, Japan 0.293, Sweden 0.178, Switzerland 0.168 (0.03-0.11 the year before). That origin first reads the 2020 row (JST's lag), and the BIS's credit over GDP jumped in 2020: France 212 -> 240, Japan 161 -> 179, nominal GDP down about 5% while guaranteed loans rose. Part of the rise is the denominator, as in 2009. The ESRB's and the ECB's adjusted credit gaps take it out.

`--credit-denominator smooth` (bnm.lattice-banking/gdp-fall-adjusted): under --dated-credit, the BIS's credit and household credit over GDP, in a year when nominal GDP fell (from WDI's real growth and inflation, as published), times 1 + that fall, the ratio over the year before's GDP. Credit's own growth stays: France's 2020 row becomes about 223 rather than 240, still above 212. So this tests the denominator's part only; the guaranteed loans' part has no series on disk.

Run: **t102-denominator-rho0**: t101's command with `--credit-denominator smooth`. Rule: against t80-base, the fold rule as amended and the alert table at 4:1; beside it the 2020-22 level, panel and outside apart, the Dec 2022 panel forecasts, and against t101.

### t102 result (18 November 2026)

t102-denominator-rho0 equals t101 within noise (against t101 pooled -0.00000 [-0.00005, +0.00005]); Dec 2022 France 0.290, Japan 0.307. The denominator is not the cause. **The cause is the theory offset itself**: t80-base and t88-rho0 (no theory) issue 0.03-0.10 to these countries at Dec 2022, and every run with it 0.15-0.31 (t97 on). The theory reads the 2020 credit surge, mostly real guaranteed lending, as a boom. Not adopted.

## Credit in a recession is not a boom: t103 (bnm-5lr)

Written 18 November 2026, before the run; prompted by 2020, so in-sample there, but the rule covers every recession year in the history the theory is refit on (2009 and the 1970-2019 country recessions). The booms that precede crises are credit growing faster than output in an expansion; credit that grows while output falls is distress or policy lending (2009; 2020's guaranteed loans). `--recession-hold true` (bnm.lattice-banking/held-origin): at an origin whose row year saw real GDP fall (WDI, as published), the theory reads the row of the origin before, at most two years back. The lattice's groups are unchanged.

Run: **t103-recession-rho0**: t101's command with `--recession-hold true`. Rule: against t80-base, the fold rule as amended and the alert table at 4:1; beside it the 2020-22 level, panel and outside apart, the Dec 2022 panel forecasts, the 2006-07 level, and against t101.

### t103 result (18 November 2026)

t103-recession-rho0 against t80-base: 2007-09 +0.00282 [+0.00048, +0.00557], 2010-12 +0.00339 [+0.00043, +0.00714], 2013-19 +0.00054 [+0.00010, +0.00100], 2020-22 -0.00065 [-0.00175, +0.00026], pooled **+0.00115 [+0.00027, +0.00223]**: passes, the original rule too. Against t101 within noise (pooled +0.00003 [-0.00003, +0.00010]); Dec 2022 France 0.251, Japan 0.268 (t101 0.274, 0.293). The hold barely moves the spike, and the theory's own forecast shows why (docs/studies/theory_diag.clj): France's offset at Dec 2022 is 0.043, Japan's 0.040 (0.02-0.05 for every panel country 2018-23). **The spike is the lattice's groups' departure from the offset, not the offset**; a group trace follows. Not adopted alone.

### The group behind the spike (18 November 2026)

A group trace of t103 (`--trace-groups`; t103-trace) at Dec 2021 -> Dec 2022: France's averaged log odds -3.59 -> -0.01, Japan's -3.97 -> +0.15, Germany's -4.23 -> -1.40, carried by the **debt** group (the IMF's household, corporate and public debt over GDP: France -2.70 -> +0.12, Japan -3.92 -> +0.32, Germany -4.48 -> -1.98), with smaller rises in turn, exposure, production and stretches. The Dec 2022 origin first reads the 2020 debt (the extended columns read the year before the row): France's household 75 -> 82, corporate 193 -> 217, government 98 -> 115, at the cap against a calm decade.

## Recession rows held for every group: t104 (bnm-5lr)

Written 18 November 2026, before the run; in-sample for 2020, the rule covering every recession year. t103 held only the theory's row. `--recession-hold rows`: the year row's stocks over GDP (the stretches, booms, household, debt and wide-credit columns; bnm.lattice-banking/recession-held-columns) at an origin whose rows read a recession year are taken from the origin a year before (at most two back), for every group, before the gauges are standardized; a recession year is falling real GDP (WDI, as published) in the row year or the year before, which the extended columns read (recession-at). `--recession-hold true` keeps t103's rule.

Run: **t104-rows-rho0**: t101's command with `--recession-hold rows` (and the group trace). Rule: against t80-base, the fold rule as amended and the alert table at 4:1; beside it the 2020-22 level, the Dec 2022 panel forecasts, the 2006-07 level and against t101.

### t104 result (18 November 2026)

t104-rows-rho0 against t80-base: 2003-06 +0.00073 [-0.00107, +0.00351]; 2007-09 **+0.00265 [+0.00044, +0.00544]**; 2010-12 **+0.00324 [+0.00013, +0.00736]**; 2013-19 **+0.00051 [+0.00001, +0.00101]**; 2020-22 **-0.00004 [-0.00031, +0.00028]**; pooled **+0.00119 [+0.00038, +0.00229]**, log +0.01209 [+0.00441, +0.02203]. No fold lost by any rule, four gains, three significant, the pooled gain significant. Against t101 +0.00007 [-0.00014, +0.00037]. The 2020-22 level is 0.028, t80-base's; Dec 2022 France 0.040, Japan 0.031 (t103 0.251, 0.268). Alert cost 0.129 (+0.0023 [-0.0004, +0.0070]). Costs: within-year AUC 0.575 (t101 0.657, t100 0.653), pooled AUC 0.550; 2006-07 p 0.042 and 0.027 (t100 0.063 and 0.058); alerts catch no onset row.

**The calm defect, to the bottom.** The level that did not fall in 2020-22 had three parts, each found and fixed in turn: (1) about a hundred countries outside the panel had no inputs and sat at the pooled rate, which carries the 1990s emerging-market wave: the world mean of their reserves brings them to the calm (t101; 0.041 -> 0.028); (2) the panel's recession-year ratios: 2020's debt and credit over GDP rose by shrinking GDP and by countercyclical borrowing, which the groups (the IMF debt group above all) read as a boom at Dec 2022: holding the ratio columns at the pre-recession row removes it (t104; France 0.25 -> 0.04); (3) the theory offset itself was never the cause (theory_diag). A level carried from lagged outcomes, the old mechanism, is not needed to reach the calm. What t104 gives up is ranking within years and the rise before 2008, which t100 had; open.

## Hold only the debt group: t105 (bnm-ris, on t104-base)

Written 18 November 2026, before the run. t104-base gave up ranking within years: within-year AUC 0.657 in t101 (no hold), 0.575 in t104 (every ratio held through recessions, the theory's row too). The Dec 2022 spike came from the IMF debt group above all (trace above). `--recession-hold debt`: only the debt group's columns held (bnm.lattice-banking/held-columns-for), the credit stretches, booms and the theory's row as read.

Run: **t105-debt-rho0**: t104-base's banking command with `--recession-hold debt`. Rule: against t104-base (the base of record), the fold rule as amended and the alert table at 4:1; beside it within-year and pooled AUC, the 2006-07 level, the 2020-22 level and the Dec 2022 panel forecasts.

### t105 result (18 November 2026)

t105-debt-rho0 against t104-base: every fold within noise but 2020-22 (0 onsets, thin) -0.00011 [-0.00023, -0.00002]; pooled +0.00001 [-0.00011, +0.00016], log -0.00000. Within-year AUC 0.619 (t104 0.575, t101 0.657), pooled 0.542; 2006-07 p 0.039, 0.025; Dec 2022 France 0.055, Japan 0.049, Switzerland 0.122; alert cost 0.129 (+0.0004). Holding only the debt group recovers about half the ranking t104 gave up, at no proper-score gain and a small cost in the calm. The pre-2008 rise does not come back: it went with the world reserves (t101's 2006 p 0.039), not the hold. Passes the amended rule on a point gain of +0.00001: no evidence for a base change; recorded, not proposed.

## Regional shared states: t61-regional (bnm-56c.20.3, bnm-3be)

Design: docs/RECURSIVE.md step 3e. The option is `:frailty {:regional-sds [0.0 0.25 0.5]}`, which adds one state per region inside each node (the groups of its places at `:regional-levels`, `[:region]` by default). Each place loads on them by its membership centred across the node's places. The states are AR(1) at z's persistence, and σ_r is chosen by the prequential grid at a price of 2 nats. With the option off, 2026-Q4-r1 reproduces byte for byte (data/runs/logs/repro-r1-regional.log).

Before anything was built, a planted test confirmed section 9's inference. Under a regional shock that the node does not model, a model reading three region-constant noise columns gains against the base under `:evidence-at :sequential`:
- -4.1 nats over 34 origins at one country per region;
- +0.1 at 16 countries per region;
- +10.1 at 40, where its mean weight rises from 0.10 to 0.54.

Scored independently, it loses more as countries are added (-2.9 → -83.8 nats). With regional states, from the second informed origin on, its evidence moves 0.55 nats an origin at 40 countries per region (0.22 at one country per region, 1.68 with the frailty alone), and it loses in every world.

Runs, at bb9417a with augur v0.23.0 (data/runs/t61-*/README.txt):
- t61-regional: t57-frailty's command plus the regional states and `:evidence-at :sequential`;
- t61-regional-indep: the regional states alone;
- two market-crash-only diagnostics, both with `:regional-levels [:region :subregion]`. t61-mc-sub chooses σ_r by the grid. t61-mc-p0 forces σ_r = 0.5 at every country node; it ran at ac2d212, which fixes a crash when the grid has no σ_r = 0.

Logs: data/runs/logs/score-t61-*.txt. Calibration and outliers are in score-t61-calibration.txt.

Year nodes, Brier (+ = better, 90% intervals):

| fold | t61-regional vs t53-noclim | vs t57-frailty | vs t59-seq | t61-regional-indep vs t53-noclim | vs t57-frailty |
|---|---|---|---|---|---|
| 2003-06 | -0.0029 [-0.0097, +0.0029] | -0.0053 [-0.0097, -0.0016] LOSS | +0.0000 [-0.0005, +0.0007] | +0.0023 [-0.0001, +0.0047] | -0.0002 [-0.0006, +0.0003] |
| 2007-09 | -0.0117 [-0.0155, -0.0018] LOSS | -0.0085 [-0.0118, +0.0006] | -0.0001 [-0.0006, +0.0005] | -0.0034 [-0.0055, -0.0006] LOSS | -0.0002 [-0.0008, +0.0004] |
| 2010-12 | -0.0025 [-0.0044, -0.0003] LOSS | -0.0003 [-0.0036, +0.0031] | -0.0003 [-0.0009, +0.0002] | -0.0026 [-0.0050, -0.0001] LOSS | -0.0004 [-0.0009, -0.0000] LOSS |
| 2013-19 | +0.0060 [+0.0028, +0.0092] | +0.0016 [-0.0001, +0.0030] | +0.0003 [-0.0003, +0.0008] | +0.0047 [+0.0017, +0.0080] | +0.0004 [-0.0002, +0.0010] |
| 2020-22 | +0.0038 [+0.0002, +0.0072] | -0.0001 [-0.0021, +0.0018] | -0.0018 [-0.0029, -0.0005] LOSS | +0.0021 [-0.0013, +0.0057] | -0.0019 [-0.0029, -0.0007] LOSS |
| pooled | +0.0010 [-0.0021, +0.0037] | -0.0013 [-0.0032, +0.0005] | -0.0002 [-0.0006, +0.0002] | +0.0020 [+0.0002, +0.0040] GAIN | -0.0002 [-0.0007, +0.0002] |

- Log score pooled:
  - t61-regional: -0.0058 [-0.0120, -0.0002] against t57-frailty and -0.0023 [-0.0044, -0.0003] against t59-seq;
  - t61-regional-indep: -0.0026 [-0.0049, -0.0004] against t57-frailty.
- Quarter-lead pooled: both runs are within ±0.0003 of every bench, and no interval excludes 0.
- Per kind against t57-frailty:
  - growth collapses lose in both runs: -0.0047 [-0.0084, -0.0019] in t61-regional and -0.0045 [-0.0076, -0.0017] in t61-regional-indep;
  - sovereign defaults gain +0.0007 [+0.0003, +0.0013] in t61-regional;
  - market crashes gain +0.0022 [+0.0012, +0.0035] in t61-regional-indep, and lose -0.0107 [-0.0377, +0.0127] in t61-regional;
  - food: -0.0011 [-0.0024, +0.0000] in t61-regional-indep, +0.0002 in t61-regional.

Market crashes in the two diagnostics (Brier):

| run | vs t57-frailty 2003-22 | 2003-06 | 2007-09 | vs t53-noclim 2003-22 |
|---|---|---|---|---|
| t61-mc-sub | -0.0127 [-0.0431, +0.0117] | -0.066 LOSS | -0.121 | +0.0169 [-0.0210, +0.0547] |
| t61-mc-p0 | +0.0190 [+0.0055, +0.0338] | +0.003 | +0.029 | +0.0485 [+0.0215, +0.0812] |

Calibration, country year: mean p (rate) and Brier, in the order t53-noclim → t57-frailty → t59-seq → t61-regional-indep → t61-regional:

| kind | span | rate | mean p | Brier |
|---|---|---|---|---|
| market crashes | 2003-22 | 0.178 | 0.326 → 0.286 → 0.247 → 0.281 → 0.243 | 0.1996 → 0.1701 → 0.1827 → 0.1679 → 0.1808 |
| market crashes | 1980-2002 | 0.312 | 0.259 → 0.234 → 0.237 → 0.234 → 0.236 | 0.2395 → 0.2305 → 0.2238 → 0.2305 → 0.2242 |
| food price shocks | 2003-22 | 0.154 | 0.183 → 0.247 → 0.247 → 0.244 → 0.246 | 0.1560 → 0.1580 → 0.1572 → 0.1590 → 0.1578 |
| food | 2010-12 | 0.060 | 0.206 → 0.296 → 0.241 → 0.296 → 0.241 | 0.0844 → 0.1158 → 0.1005 → 0.1158 → 0.1006 |
| food | 2020-22 | 0.415 | 0.060 → 0.114 → 0.144 → 0.104 → 0.138 | 0.3716 → 0.3369 → 0.3190 → 0.3454 → 0.3249 |
| growth collapses | 2003-22 | 0.106 | 0.087 → 0.083 → 0.085 → 0.087 → 0.088 | 0.0990 → 0.0966 → 0.0966 → 0.1011 → 0.1013 |
| growth collapses | 1980-2002 | 0.063 | 0.103 → 0.090 → 0.098 → 0.086 → 0.087 | 0.0632 → 0.0611 → 0.0644 → 0.0613 → 0.0616 |
| banking crises | 2003-22 | 0.032 | 0.053 → 0.045 → 0.045 → 0.046 → 0.045 | 0.0317 → 0.0322 → 0.0322 → 0.0318 → 0.0318 |
| sovereign defaults | 2003-22 | 0.031 | 0.035 → 0.049 → 0.051 → 0.047 → 0.045 | 0.0307 → 0.0324 → 0.0322 → 0.0323 → 0.0317 |
| inflation crises | 2003-22 | 0.012 | 0.015 → 0.021 → 0.023 → 0.020 → 0.021 | 0.0120 → 0.0122 → 0.0124 → 0.0122 → 0.0122 |

For market crashes in the diagnostics, 2003-22 mean p and Brier are 0.240 and 0.1828 (t61-mc-sub) and 0.240 and 0.1511 (t61-mc-p0). For 1980-2002 the Brier scores are 0.2255 and 0.2264.

Issued p against the realized rate, country year, by origin year (issued in the order t53-noclim, t57-frailty, t59-seq, t61-regional-indep, t61-regional):

| kind | year | rate | issued |
|---|---|---|---|
| food | 2007 | 0.313 | 0.102, 0.238, 0.238, 0.238, 0.238 |
| food | 2008 | 0.010 | 0.109, 0.230, 0.227, 0.230, 0.227 |
| food | 2020 | 0.493 | 0.053, 0.109, 0.140, 0.094, 0.126 |
| food | 2021 | 0.500 | 0.057, 0.109, 0.159, 0.102, 0.159 |
| food | 2022 | 0.131 | 0.078, 0.132, 0.124, 0.127, 0.125 |
| market crashes | 2007 | 0.957 | 0.289, 0.252, 0.159, 0.252, 0.158 |
| market crashes | 2008 | 0.333 | 0.212, 0.254, 0.201, 0.254, 0.198 |
| market crashes | 2009 | 0.143 | 0.143, 0.277, 0.331, 0.276, 0.328 |
| growth collapses | 2008 | 0.202 | 0.061, 0.068, 0.069, 0.036, 0.036 |
| growth collapses | 2009 | 0.036 | 0.127, 0.031, 0.032, 0.034, 0.034 |
| growth collapses | 2020 | 0.063 | 0.071, 0.077, 0.076, 0.066, 0.066 |

For market crashes in 2007 (rate 0.957), t61-mc-sub issued 0.159 and t61-mc-p0 issued 0.285.

Market crashes' averaging weights at the year country node (weights of at least 0.15):

| run | 2003 | 2004 | 2005 | 2006 | 2007 | 2008 |
|---|---|---|---|---|---|---|
| t57-frailty | regime 0.94 | regime 0.55, violence 0.18 | regime 0.43, violence 0.21 | regime 0.36, violence 0.23 | regime 0.16, violence 0.48 | violence 0.65 |
| t59-seq | down 0.90 | down 0.98 | down 0.99 | down 0.98 | all 0.15, down 0.84 | all 0.36, down 0.63 |
| t61-regional-indep | regime 0.94 | regime 0.55, violence 0.18 | regime 0.43, violence 0.21 | regime 0.35, violence 0.23 | regime 0.16, violence 0.47 | violence 0.65 |
| t61-regional | down 0.91 | down 0.98 | down 0.99 | down 0.98 | all 0.16, down 0.84 | all 0.37, down 0.62 |
| t61-mc-sub | down 0.89 | down 0.98 | down 0.99 | down 0.98 | down 0.85 | all 0.34, down 0.65 |
| t61-mc-p0 | all 0.20, regime 0.71 | all 0.31, regime 0.38 | all 0.32, regime 0.28 | all 0.74 | all 0.98 | all 0.99 |

What it does:
- **The mechanism holds on the world.** In t61-mc-p0, region and subregion states are forced on from the start, and the sequential evidence no longer locks on `:down`. Market crashes issue 0.26 and 0.29 in 2006-07 (t59-seq: 0.15 and 0.16). Their 2003-22 Brier is 0.1511, below every run so far (t57-frailty 0.1701, t53-noclim 0.1996). Against t57-frailty that is +0.019 [+0.005, +0.034], and no fold is lost.
- **The grid does not turn it on in time.** At market crashes' year country node, t61-regional chose region states at 16 of 59 origins: in 2000 and 2002, then from 2009. t61-mc-sub, with subregions, chose them from 1996. The lock had formed by then: `:down` held 0.69-0.97 from 1996 to 1999, on rows issued while σ_r was still 0. So t61-regional's weights are t59-seq's to two decimals, and t61-mc-sub's are nearly so.
- **Where it was chosen.**
  - growth collapses' year country node: 122 of 148 origins, from 1896;
  - food's year country node: from 2013, 9 of its 15 origins;
  - many quarter country and subregion nodes (market crashes: 108 of 248 quarter-lead country origins).

Losses traced:
- **Market crashes in t61-regional and t61-mc-sub (against t57-frailty: 2003-06 -0.066, 2007-09 -0.11 to -0.12).** This is t59-seq's lock, unchanged. The sequence:
  - The regional states must earn 2 nats in the cumulative prequential score from the node's first origin.
  - Until they do, rows are issued, learned and weighed with σ_r = 0. `:down` learns each period's regional pattern once per country, and the sequential evidence rewards it once per country.
  - That evidence was taken in 1994-99, before σ_r > 0 was chosen, and the averaging carried it into 2003-07 (forget 0.995).
  - Forced on from the start, the regional states remove it (t61-mc-p0).

  This is the same mechanism as the slope on food in section 9: a state that must earn its price before the episode cannot remove that episode's count per place. Seeing it needed subregion states: t61-mc-sub chose them four origins earlier than t61-regional's region states (1996 against 2000), but still after the lock. Not a code bug.
- **Growth collapses (-0.0047 against t57-frailty in both runs).** The regional states change the grid's choice of persistence. ρ is shared by z and the r's, and the regional tilts persist (Europe +1.0 in 2007-08 and +0.4 in 2020-21). From 1995 the node chose ρ = 0.8, where t57-frailty had 0.5, so z carries more of each episode:
  - The 2003-05 calm (z -1.8 to -2.2) was carried into the 2007-08 issues: 0.042 and 0.036 against t57-frailty's 0.071 and 0.068, at rates of 0.235 and 0.202.
  - The 2008-09 shock was carried into 2011-12: 0.133 and 0.148 against 0.090 and 0.102, at rates of 0.05 and 0.03.
  - The 2018-20 shocks were carried into 2022: 0.212 against 0.107, at a rate of 0.006.

  The filter, the lag and the choice behave as specified. This is the carried-persistence mechanism of banking in section 7, here caused by tying ρ_r to ρ. A separate persistence for the regional states is the obvious variant. Not a code bug.
- **Food 2020-22 (Brier 0.3369 → 0.3454 for independent scoring, 0.3190 → 0.3249 for sequential).** From 2013 the node chose σ_r = 0.5 at ρ = 0.8. It carried a calm Europe (-0.7 to -0.8 in 2017-19) and a high Asia (+0.6 to +0.7) into the 2020-21 issues. The 2020-21 shock hit regardless of region (the filtered r's are near 0 after it). The issues fell to 0.094-0.102, against t57-frailty's 0.109. This is the carried-tilt mechanism of the slope in section 9. Not a code bug.
- **2020-22 against t59-seq (-0.0018).** This is growth collapses 2022, above. No other kind moves by more than 0.002 in that fold.

Bugs found on the way:
- **augur v0.23.0's vector Laplace does not converge from a distant prior (bnm-2sf, open).**
  - What it does: `hier/shared-marginal-n` takes undamped Newton steps, clamped per component at 5. In the planted region world (one origin, a 6-d state) it cycled for 100 iterations. The returned point had a log posterior of -181, against -64.8 at the mode, and z = 5.09 against 2.30.
  - The effect: its log marginal then misprices grid candidates. A world with no regional shock chose σ_r = 1 for 12 origins. The averaging's evidence for rows with a vector shared state goes through the same function, so t59-slope, t59-exposure and t61 depend on it wherever an origin's miss is large. How often that happens on the world has not been measured.
  - The fix: backtracking on the log posterior converges in 4 steps, and with it that world keeps σ_r = 0. It belongs in augur (a release and a deps bump), which this branch cannot make.
- **The first informed origins are learned with no shared state (bnm-93n, open).** Rows issued before the node's frailty has filtered anything carry the tie-break's σ = 0. In the planted world that first origin moved the averaging by 9-15 nats, the same with and without the option. At food's year country node, that origin is the 2007-08 shock.
- **A grid without σ_r = 0 crashed (fixed in ac2d212).** At a node with no regional group, the regional candidates were dropped, the grid was left empty and the run threw. They now fall back to their σ_r = 0 twins. t61-regional and t61-regional-indep list 0.0, so their grids were unaffected.

Verdict:
- The inference of section 9 is confirmed, in a planted world and on the world (t61-mc-p0). Under sequential evidence, a regional shock that the node does not model is rewarded once per country through a region-constant input. Region and subregion states remove that reward, and market crashes then score 0.1511 for 2003-22, +0.019 [+0.005, +0.034] against t57-frailty.
- As built, with σ_r chosen by the prequential grid at 2 nats, the states arrive after the lock has formed. t61-regional scores as t59-seq (pooled -0.0002 [-0.0006, +0.0002]). It fails the fold rule against t57-frailty (2003-06) and against t53-noclim (2007-09, 2010-12).
- Without the sequential rule (t61-regional-indep), the regional states score -0.0002 [-0.0007, +0.0002] against t57-frailty. They lose 2010-12 and 2020-22, on growth collapses and food, through the persistence they share with z.
- Not adopted (adoption is the user's decision). The option stays in the code, off by default.
- Next steps, in order:
  - augur's line search (bnm-2sf);
  - a separate persistence for the regional states;
  - a way to have them in place before the lock forms: subregions at a smaller price, or σ_r chosen from evidence across kinds rather than from one node's history. Forcing σ_r is not a candidate rule, because it was chosen after seeing the result.

### Second round: own persistence, in place from the first issue (t64, bnm-56c.20.3.1)

Design and rule, written before the runs: docs/RECURSIVE.md step 3e, second round. In short:
- `:regional-rhos` gives the regional states their own persistence ρ_r, crossed with z's ρ in the grid. The default is the frailty's `:rhos`; `:tied` is t61's rule.
- The states are present from a node's first issue: where a node has regional groups, the grid has no σ_r = 0. σ_r ∈ {0.25, 0.5, 1.0} and ρ_r ∈ {0, 0.5, 0.8, 0.95}, z's own grids.
- `:start :prior-predictive` (bnm-93n): before the frailty has filtered an origin, the node issues at the grid's prior predictive, not at the σ = 0 tie-break.
- Levels: `[:region]` only. Subregions were dropped for cost before any score was seen: a 19-dimensional state cost 17 minutes for market crashes' 1970s alone.

Built at d2cae50 on augur v0.24.0, after merging structure (f4e163f; suite green, 1368 tests). The planted tests (lattice_regional_test):
- **Persistence.** With z transient and the tilts persistent (0.9), the grid takes ρ_r = 0.9 and leaves z at the frailty-alone ρ (0); tied, it moves z to 0.9. With z persistent and the tilts transient, it takes ρ_r = 0.
- **Lock.** With 5 regions of 40 under `:issue-joint`, t61's rule lets the region-noise model's lead over the base reach 11.7-20.2 nats in the first ten learned origins. Under this rule the lead never exceeds 1.6 nats, and the model ends behind in every world.

With the options off, 2026-Q4-r1 reproduces byte for byte (data/runs/logs/repro-r1-regional-t64.log, forecasts sha bdb361c8…).

Runs: both on t62-fixes' command with `:frailty {:regional-sds [0.25 0.5 1.0] :regional-rhos [0.0 0.5 0.8 0.95] :regional-levels [:region] :start :prior-predictive}` (data/runs/t64-*/README.txt):
- t64-regional adds `:evidence-at :issue-joint`;
- t64-regional-noij keeps t62-fixes' evidence.

Cost:
- Each run took 9 h 48 min, at a load average of 80-200 (t63: 46 min).
- The vector marginal is all of that cost. 5283037 moves it onto arrays: the same numbers to the last bit, about 2× faster (bnm-2oc). The runs started before it.

Logs: data/runs/logs/score-t64-*.txt (folds, world, kind-folds, calibration, alerts). The traces below come from replays at the year country node of market crashes, food, inflation, growth and currency (per-model issued p, the frailty's shift by region, evidence); the scripts are in the session scratchpad.

Year nodes, Brier (+ = better, 90% intervals). t64-regional (`:issue-joint`):

| fold | vs t53-noclim | vs t62-fixes | vs t63-issue | vs t65-gauges |
|---|---|---|---|---|
| 2003-06 | +0.0026 [-0.0013, +0.0059] | -0.0005 [-0.0017, +0.0008] | +0.0002 [-0.0009, +0.0012] | -0.0013 [-0.0027, +0.0003] |
| 2007-09 | -0.0042 [-0.0063, -0.0009] LOSS | -0.0032 [-0.0054, +0.0014] | +0.0024 [-0.0004, +0.0037] | -0.0073 [-0.0103, +0.0019] |
| 2010-12 | -0.0001 [-0.0015, +0.0013] | +0.0014 [-0.0018, +0.0048] | +0.0008 [-0.0005, +0.0023] | -0.0010 [-0.0034, +0.0017] |
| 2013-19 | +0.0053 [+0.0018, +0.0088] | -0.0007 [-0.0017, +0.0002] | -0.0001 [-0.0009, +0.0008] | -0.0016 [-0.0032, +0.0008] |
| 2020-22 | +0.0033 [+0.0009, +0.0060] | +0.0004 [-0.0008, +0.0021] | -0.0008 [-0.0022, +0.0004] | +0.0018 [-0.0011, +0.0051] |
| pooled | +0.0027 [+0.0009, +0.0049] GAIN | -0.0004 [-0.0013, +0.0005] | +0.0002 [-0.0004, +0.0009] | -0.0013 [-0.0030, +0.0001] |
| log pooled | +0.0047 [-0.0007, +0.0100] | -0.0046 [-0.0079, -0.0014] | -0.0010 [-0.0037, +0.0014] | -0.0048 [-0.0095, -0.0013] |

t64-regional-noij (t62-fixes' evidence):

| fold | vs t53-noclim | vs t62-fixes | vs t63-issue | vs t65-gauges |
|---|---|---|---|---|
| 2003-06 | +0.0030 [+0.0000, +0.0058] | -0.0001 [-0.0009, +0.0007] | +0.0007 [-0.0013, +0.0024] | -0.0009 [-0.0023, +0.0006] |
| 2007-09 | -0.0033 [-0.0067, -0.0010] LOSS | -0.0023 [-0.0033, -0.0007] LOSS | +0.0032 [-0.0022, +0.0056] | -0.0064 [-0.0094, +0.0003] |
| 2010-12 | -0.0035 [-0.0065, -0.0007] LOSS | -0.0021 [-0.0046, +0.0007] | -0.0027 [-0.0070, +0.0018] | -0.0044 [-0.0060, -0.0028] LOSS |
| 2013-19 | +0.0061 [+0.0030, +0.0093] | +0.0001 [-0.0011, +0.0016] | +0.0008 [-0.0003, +0.0017] | -0.0007 [-0.0028, +0.0017] |
| 2020-22 | +0.0015 [-0.0000, +0.0028] | -0.0015 [-0.0038, +0.0001] | -0.0027 [-0.0064, +0.0002] | -0.0001 [-0.0042, +0.0043] |
| pooled | +0.0023 [+0.0004, +0.0046] | -0.0007 [-0.0016, +0.0001] | -0.0001 [-0.0014, +0.0012] | -0.0016 [-0.0032, -0.0000] LOSS |
| log pooled | +0.0045 [-0.0013, +0.0102] | -0.0048 [-0.0082, -0.0014] | -0.0013 [-0.0052, +0.0026] | -0.0051 [-0.0094, -0.0009] |

- **Quarter-lead pooled.**
  - t64-regional: +0.0001 [-0.0001, +0.0003] against t63-issue and -0.0003 [-0.0006, -0.0000] against t65-gauges.
  - t64-regional-noij: -0.0000 [-0.0003, +0.0003] against t62-fixes.
- **Per kind, against the run with the same evidence rule (bnm.world-score).**
  - t64-regional against t63-issue: food +0.0080 [+0.0014, +0.0151] GAIN, inflation +0.0023 [+0.0003, +0.0058] GAIN, growth collapses -0.0017 [-0.0037, -0.0002] (a loss), market crashes -0.0040 [-0.0109, +0.0029]. No other kind's interval excludes 0.
  - t64-regional-noij against t62-fixes: losses on growth -0.0017 [-0.0036, -0.0003], currency -0.0015 [-0.0028, -0.0004] and inflation -0.0008 [-0.0016, -0.0001]; market crashes -0.0073 [-0.0143, +0.0016].
- **Against t65-gauges (the base of record).** t64-regional equals t63-issue on the 10 kinds without leading gauges. It loses market crashes -0.016 [-0.037, +0.003] and growth -0.0018 [-0.0037, -0.0003], and gains inflation +0.0023. The leading gauges reach the 2006-07 crashes (0.29 and 0.35); the regional states do not.

Calibration, country year: mean p and Brier in the order t62-fixes → t63-issue → t65-gauges → t64-regional-noij → t64-regional (score-t64-calibration.txt):

| kind | span | rate | mean p | Brier |
|---|---|---|---|---|
| market crashes | 2003-22 | 0.178 | 0.259 → 0.266 → 0.277 → 0.272 → 0.279 | 0.1561 → 0.1638 → 0.1520 → 0.1634 → 0.1678 |
| market crashes | 1980-2002 | 0.312 | 0.226 → 0.217 → 0.256 → 0.242 → 0.238 | 0.2309 → 0.2358 → 0.2335 → 0.2289 → 0.2256 |
| market crashes | 2006-07 | 0.957 | 0.280 → 0.233 → 0.318 → 0.272 → 0.250 | 0.5063 → 0.5655 → 0.4505 → 0.5133 → 0.5409 |
| food | 2003-22 | 0.154 | 0.250 → 0.256 → 0.237 → 0.236 → 0.228 | 0.1592 → 0.1599 → 0.1521 → 0.1579 → 0.1519 |
| food | 2010-12 | 0.060 | 0.323 → 0.238 → 0.214 → 0.302 → 0.218 | 0.1238 → 0.1001 → 0.0868 → 0.1247 → 0.0896 |
| food | 2020-22 | 0.415 | 0.119 → 0.128 → 0.142 → 0.100 → 0.116 | 0.3365 → 0.3302 → 0.3275 → 0.3468 → 0.3411 |
| inflation | 2003-22 | 0.012 | 0.019 → 0.030 → 0.030 → 0.031 → 0.030 | 0.0123 → 0.0161 → 0.0161 → 0.0132 → 0.0137 |
| inflation | 2006-08 | 0.004 | 0.023 → 0.078 → 0.078 → 0.051 → 0.065 | 0.0053 → 0.0236 → 0.0236 → 0.0074 → 0.0106 |
| growth | 2003-22 | 0.106 | 0.083 → 0.084 → 0.084 → 0.087 → 0.087 | 0.0966 → 0.0966 → 0.0965 → 0.0983 → 0.0983 |
| growth | 1980-2002 | 0.063 | 0.090 → 0.090 → 0.102 → 0.092 → 0.091 | 0.0611 → 0.0611 → 0.0617 → 0.0616 → 0.0615 |

The other kinds are within 0.006 of t63-issue in mean p (sovereign 0.048 → 0.054, protest 0.040 → 0.044).

Weights at the year country node, Decembers 2000-08 (≥ 0.15):

| kind | run | 2000-02 | 2003-05 | 2006-08 |
|---|---|---|---|---|
| market crashes | t63-issue | `:down` 0.73-0.82 | `:down` 0.77-0.82 | `:down` 0.62-0.75, fiscal 0.18-0.28 |
| market crashes | t64-regional | fiscal 0.19-0.36, `:down` 0.25-0.36, economy 0.16-0.23 | `:down` 0.56-0.73, fiscal 0.26-0.35 | fiscal 0.48-0.65, `:down` 0.24-0.41 |
| market crashes | t64-regional-noij | regime 0.94-0.98 | regime 0.59-0.97 | regime 0.47, then all-inputs 0.56-0.74 |
| inflation | t63-issue | exposure 0.98-1.00 | exposure 0.99-1.00 | exposure 0.99-1.00 |
| inflation | both t64 runs | exposure 1.00 | exposure 1.00 | exposure 1.00 |

The outlier episodes (mean p at the December origin; the realized rate is in brackets):

| episode | origin (rate) | t62-fixes | t63-issue | t65-gauges | t64-regional-noij | t64-regional |
|---|---|---|---|---|---|---|
| food 2007-08 | 2006 (0.418) | 0.500 | 0.500 | 0.550 | 0.470 | 0.470 |
| | 2007 (0.313) | 0.213 | 0.213 | 0.236 | 0.214 | 0.214 |
| food 2020-22 | 2020 (0.493) | 0.109 | 0.122 | 0.121 | 0.095 | 0.094 |
| | 2021 (0.500) | 0.109 | 0.131 | 0.154 | 0.094 | 0.122 |
| market crashes 2008 | 2006 (0.957) | 0.269 | 0.240 | 0.287 | 0.274 | 0.250 |
| | 2007 (0.957) | 0.291 | 0.225 | 0.348 | 0.271 | 0.251 |
| growth collapses | 2007 (0.235) | 0.070 | 0.072 | 0.073 | 0.047 | 0.047 |
| | 2008 (0.202) | 0.067 | 0.069 | 0.073 | 0.041 | 0.041 |
| | 2019 (0.554) | 0.078 | 0.078 | 0.078 | 0.085 | 0.085 |

What the grid chose at the year country nodes (frailty.tsv, the most frequent choices):
- ρ_r: 0.95 at almost every kind (banking, coups, conflict, fiscal, sovereign, war, protest, violence); 0.8 at growth and currency; 0-0.5 at market crashes.
- σ_r: 1.0 at banking, coups, currency, growth, protest, sovereign and war; 0.5 at conflict, fiscal, inflation and violence; 0.25-0.5 at market crashes.

Wherever there is a record the regional tilts are persistent, which is why ρ_r needed to be its own.

**Alerts at 4:1** (bnm.alerts from structure: alert at p ≥ 0.2, against t65-gauges; score-t64-*-alerts-vs-t65-gauges.txt). Pooled country cost, bench minus run:
- t64-regional: -0.0098 [-0.0224, +0.0030]. Inflation gains +0.0050 [+0.0009, +0.0105].
- t64-regional-noij: -0.0106 [-0.0249, +0.0030]. Inflation gains +0.0088 and war +0.0091; it loses food -0.068 [-0.123, -0.025] and sovereign defaults -0.024 [-0.040, -0.010].
- Both catch 6 of the 22 episodes, as t65-gauges does: fiscal 2019-20, food 2006-07 and crashes 2006-07.
- Neither catches growth 2007, 2018 or 2019, or food 2020-21.

What it does:
- **The `:down` lock at market crashes is gone, as built.**
  - Under t63-issue, `:down`'s cumulative evidence over the base was +3.8 nats in 1976 and +5.3 to +6.9 in 1980-87, at weights of 0.97-1.00.
  - Under t64-regional it is at -2.2 in 1980 and stays below the base until 1999; its weight is ≤ 0.36 until 2002.
  - With the regional states in from the first issue, 1976's wave is the frailty's.
- **But the 2008 crashes are not reached, because no model predicts them.**
  - The weight went to fiscal (0.48-0.65 in 2006-08, issuing 0.35), and the node issues 0.25 at 2006-07 (t63-issue: 0.24 and 0.23).
  - `:down` earned back +4.5 nats on the 2000-02 wave, inside the regional states' range (σ_r 0.5 from 1999).
  - Only the leading gauges (t65-gauges: 0.29 and 0.35) have moved 2006-07.
- **Inflation's exposure lock stays and grows.**
  - Exposure (`:down` times openness) holds 1.00 from 1995 in both runs. Its evidence over the base reaches +21 nats in 2002, 14 ahead of the next model (t63-issue: +12, level with contradiction and military).
  - Its pattern is a regional shock times each country's openness, which varies within a region, so region states cannot absorb it. That needs the slope on exposure inside the regional state.
  - The inflation gain (+0.0023 against t63-issue) is the frailty's, not the weights'. The calm regional tilts (Europe -0.8 to -1.3, Oceania -1.0 to -1.4 in 2003-08) lower the 2006-08 issues from 0.078 to 0.065: Brier 0.0236 → 0.0106.
- **Food 2010-12 gains** (+0.0104 against t63-issue in that fold; Brier 0.1001 → 0.0896). From 2012 economy, not all-inputs, took the weight (0.99), issuing 0.20 at 2012 against all-inputs' 0.275.

Losses traced (PLAN principle 9):
- **Growth collapses 2007-12 (-6.2 and -6.3 ×1000 against t63-issue; the same in both runs).**
  - From 1993 to 2011 the grid chose z at ρ = 0.8, with σ_r = 1 and ρ_r = 0.8. t63-issue chose ρ = 0.5, except in 2005-06 and 2009-10.
  - That carried the 2003-05 calm: z -1.8 to -2.2, and every region at -1.0 to -1.9 by 2006-08.
  - The 2007-08 issues had shifts of -1.60 and -1.71 (t63-issue: -0.62 and -0.63), at a predictive variance of 1.6 against 1.0. They issued 0.047 and 0.041 against 0.072 and 0.069, at rates of 0.235 and 0.202.
  - With ρ_r its own, the planted test keeps z's ρ where the frailty alone puts it. On the world, once σ_r = 1 was in, the joint grid still preferred ρ = 0.8 for z.
  - This is section 7's carried persistence, now from the joint choice rather than from tying ρ_r to ρ. The grid's scores at that node were not dumped, so which origins tipped the choice is not traced. Not a code bug.
- **Food 2020-22 (-11.0 ×1000 against t63-issue).**
  - In 2016-19 the node chose σ_r = 1.0 at ρ_r = 0.95. It carried calm tilts into the 2020-21 issues: Europe and Oceania -1.5 to -1.9, the Americas and Asia -0.9 to -1.2, Africa 0.
  - The 2020-21 shock hit regardless of region. The node issued 0.094 and 0.122 (t63-issue: 0.122 and 0.131).
  - The weight moved from all-inputs (t63-issue: 1.00, issuing 0.134) to economy (0.98, issuing 0.108).
  - This is t61's carried-tilt mechanism, now at a persistence the record chose. Not a code bug.
- **Market crashes 2003-06 (-14.7 ×1000) and 2013-19 (-12.6).** These are calm-year over-issues: the rate was 0.02-0.04 in 2003-05 and 0.04-0.09 in 2013-15.
  - In 2003-04 `:down` issued 0.47 and 0.42, at weights of 0.73 and 0.66 (t63-issue's `:down`: 0.36 and 0.32).
    - At Dec 2003, its coefficients on the region and subregion states are -0.43 and +0.52 (t63-issue: -0.36 and +0.35). Its mean log odds are -0.14 against -0.59.
    - The cause: the subregion nodes, whose states `:down` reads, carry region states themselves in t64. So `:down`'s inputs differ, and so does its learned response to them.
    - The base's intercept is +0.11 higher (0.341 against 0.231). That is its compensation for the larger half variance subtracted while learning (½σ_r²|c|² on top of ½σ²).
  - In 2013-15 the world model, issuing 0.50-0.57, holds 0.23-0.40 of the weight (t63-issue: 0.19-0.22), because `:down`'s weight went to it and to fiscal.
  - The averaging follows the issued evidence among models that all over-issue in the calm. The frailty at that node takes ρ = 0 and contributes only its mean-one shift. Not a code bug.
- **Currency 2003-06 (-4.2 ×1000 in t64-regional, -6.8 in t64-regional-noij).**
  - The node chose σ_r = 1.0 at ρ_r = 0.8, so the shift's predictive variance at the two-year horizon is 0.88 against 0.38.
  - The models' intercepts rose to compensate the larger half variance (base p 0.116 against 0.088), while the mean shift barely moved (-0.69 against -0.65).
  - In the 2003-05 calm (rate 0.000-0.012) the node issued 0.09-0.10 against 0.064.
  - This is the cost of a large regional variance at a long lag in a calm record. Not a code bug.
- **Inflation under t64-regional-noij (-0.0008 against t62-fixes).**
  - Under t62-fixes' evidence, exposure took the weight from history and regime in 1993-94 (0.96, then 1.00). t62-fixes went to all-inputs (0.77-1.00 from 1997).
  - Exposure then issued 0.089-0.104 before the frailty at 2007-08 (all-inputs: 0.027-0.029).
  - The traced learn-time evidence ranks exposure first in neither run. The switch therefore comes from the averaging's tempered per-origin weights, not from the raw trace. Which origins moved it is not traced further.

Bugs found on the way:
- **The vector marginal's cost (bnm-2oc).** Fixed for the lattice in 5283037: bnm.marginal, bit-identical to augur's on 81 random cases and a planted regional run (test/bnm/marginal_test.clj). augur's own copy is unchanged.
- **The first origins issued with no shared state (bnm-93n).** Fixed under `:start :prior-predictive`. It is not the default, because it changes every frailty run.
- No bug was found in the runs.

Verdict:
- **The design does what it was built for.** With the regional states present from the first issue, a model reading region-constant inputs no longer takes the regional shock's evidence. That holds in the planted world and at market crashes, where `:down`'s 1976-99 lock is gone.
- **On the world it is not better.**
  - t64-regional ties t63-issue pooled (+0.0002 [-0.0004, +0.0009]; log -0.0010). It gains food and inflation, loses growth, and fails the fold rule against t53-noclim in 2007-09.
  - Against t65-gauges, the base of record, it is -0.0013 [-0.0030, +0.0001] (log -0.0048 [-0.0095, -0.0013]).
  - t64-regional-noij fails the fold rule against t62-fixes (2007-09) and against t65-gauges (2010-12).
- **Why the gains are small.**
  - The 2006-07 crashes needed a model that predicted them, and only the leading gauges do.
  - Inflation's lock is a regional shock times openness, which region states cannot absorb.
  - The regional states' persistence (ρ_r 0.8-0.95, σ_r up to 1) carries calm tilts into growth 2007-08 and food 2020-21.
- Not adopted (adoption is the user's decision). The options stay in the code, off by default.
- **Next:**
  - the regional states stacked on t65-gauges, so the leading gauges meet a lock-free `:down`;
  - a slope on exposure inside the regional state, for inflation;
  - the grid's scores at growth's node, to see which origins carry z's ρ to 0.8.

## Regional states on the current base: t106 (bnm-qg5)

Written 19 November 2026, before any run. The regional shared states (docs/RECURSIVE.md step 3e; t61, t64) are ported onto the current frailty (b34318f; off by default, suite and golden snapshots unchanged). t64 lost under the odds centring, where the regional sd went to the grid's top and absorbed intercepts (bnm-56c.20.3.1 notes); `:centre :rate` (bnm-0fe) now counts the regional variance in each place's own shift. The grid, step 3e's second-round rule: regional sds {0.25, 0.5, 1} (no 0 at grouped nodes), their own persistence {0, 0.5, 0.8, 0.95}, at the region level; `:start :tie` (`:prior-predictive` goes with the odds centring).

Runs, all 13 kinds, t104-base's command with:
- **t106-rate**: `:centre :rate` in every kind's frailty (the control: rate centring is not in the base).
- **t106-regional**: that and `:regional-sds [0.25 0.5 1.0] :regional-rhos [0.0 0.5 0.8 0.95] :regional-levels [:region]`.
Banking's `--kind-set` frailty carries the same additions with its `:rhos [0.0]`.

Rule: t106-regional against t106-rate (what the regional states add) and against t104-base (adoption): the fold rule as amended, pooled over the 13 kinds and per kind, and the alert table at 4:1.

### Results (19 November 2026)

Suite green before the run (1575 tests). t106-regional took 118 minutes (t104-base: 17).

| fold | regional − rate | regional − base | rate − base |
|---|---|---|---|
| 2003-06 | −0.00096 LOSS | −0.00003 | +0.00093 |
| 2007-09 | +0.00011 | +0.00043 | +0.00032 |
| 2010-12 | −0.00117 LOSS | −0.00265 LOSS | −0.00148 LOSS |
| 2013-19 | −0.00016 | −0.00037 | −0.00021 |
| 2020-22 | −0.00177 LOSS | −0.00268 LOSS | −0.00091 |
| pooled | −0.00065 [−0.00105, −0.00023] LOSS | −0.00084 [−0.00160, +0.00000] | −0.00020 [−0.00092, +0.00052] |

Brier differences, + = the first run better. Verdict, every comparison: fail.

Per kind against t104-base (Brier): regional loses at 9 of 13, most at market crashes (−0.00329), food price shocks (−0.00260) and fiscal consolidations (−0.00166); its only gains are conflict onsets (+0.00080), inflation (+0.00021), violence (+0.00011) and war (+0.00007), each within noise. Rate centring alone is neutral at most kinds and loses at food prices (−0.00201) and market crashes (−0.00210).

Alerts at 4:1 against t104-base: pooled dcost −0.0073 [−0.0153, +0.0011]; growth collapses lose (−0.0349 [−0.0670, −0.0117]); banking catches 1.2% of onset rows, as the base does.

Reading (the picked regional sds were not inspected, so whether rate centring stopped them absorbing intercepts, t64's failure, is open): the regional states cost at every fold except 2007-09, and they cost most where the shared-shock story should help (food prices, market crashes are world shocks, which the world state already carries; a regional state adds variance without new information). Not adopted; neither is rate centring alone (it fails 2010-12). The port stays in the code, off by default.

## Bloc exposure offset on real data: t107 (bnm-58f)

Written 19 November 2026, before any run. When the west breaks with a power, the cost falls on countries tied to the west that traded with it (testbed `--bloc-theory`, docs/TESTBED.md; learned groups cannot carry it, two training ruptures). bnm.blocs dates the ruptures from the public record: the US and EU sanctions on Russia of March 2014 and February 2022, each for the 24 months after it. A country's exposure is its trade share with Russia known in the rupture's year (data/derived/alignment-annual.csv dep_russia, known two years on) times its western tie at the end of the year before (data/derived/alignment-tie.csv, docs/ALIGNMENT-DATA.md "Western tie"). Most exposed at Dec 2014, from the data alone: Lithuania 0.25, Afghanistan and Finland 0.14, Latvia 0.13, Bulgaria 0.13, Poland and Estonia 0.10; 49 countries above 0.

Kind and size, fixed now: growth collapses only, the year node (`:offset-add`, on top of its climatology), k = 8 log odds per unit of exposure. The derivation: Russia's imports from the sanctioning countries fell by roughly a third over 2014-15 (Crozet and Hinz 2020, "Friendly fire", Economic Policy, put the sanctions' part at about $4 billion a month; figures as recalled, not re-checked). A country exporting 40% of GDP, its Russian share of trade d, loses d x 0.4 x 0.35 of GDP in gross exports, about 0.65 of it domestic value added: 0.09 d. Per-head growth's sd over the collapse rule's 20-year window is about 2.5 points in these economies, so the mean shifts by 3.6 d sd; at a base rate near 0.07 under a normal tail the log odds move 2.1 per sd: k = 2.1 x 3.6 ≈ 8. Lithuania at Dec 2014 moves from about 0.07 to 0.36.

The development folds see only the 2014 rupture (outcomes 2015-16); 2022's lands in 2023 on, which is locked. So t107 is a harm test, not a test of the idea: pass = the fold rule as amended does not fail at growth collapses against t104-base, and the alert table's growth row does not lose. The real test is the locked window.

Run t107: t104-base's command with `--bloc-theory growth_collapse=8`.

### Results (19 November 2026)

Suite green (1584 tests); t107 took 15 minutes. Only growth collapses change, at 2013-19 and 2020-22.

| fold | growth collapses, Brier vs t104-base | onsets |
|---|---|---|
| 2003-12 | 0 (no rupture) | 106 |
| 2013-19 | −0.00274 [−0.00476, −0.00117] LOSS | 223 |
| 2020-22 | −0.00242 [−0.00658, +0.00035] | 10 |
| pooled | −0.00124 [−0.00228, −0.00039] LOSS | 339 |

Verdict at growth collapses and pooled over the 13 kinds (−0.00010 [−0.00016, −0.00003]): fail. Alerts at 4:1: growth collapses' cost 0.399 against the base's 0.382, dcost −0.0164 [−0.0420, −0.0017] LOSS (t107 hits 23.0% of onset rows, false alarms 3.9%); pooled −0.0013 [−0.0030, −0.0001] LOSS. Episodes unchanged (2018 caught, 2007, 2008, 2019 missed by both).

The harm test fails: the exposed countries did not have growth collapses in 2015-16, so k = 8 bought false alarms. The 2020-22 fold's 10 onsets are the Dec 2022 origin's rows, outcomes in 2023: the 2022 rupture is partly visible in development after all, and it costs there too (not significant). Not adopted. The code stays (`--bloc-theory`, off by default). Reading: k was set from a trade-loss size the outcomes do not show; whether a smaller k would be neutral is not tested (choosing it now would be fitting to 2015-16). The energy-input channel of 2022 is a different kind (inflation, input costs) and a different size; it cannot be tested before the locked window.

## Where the within-year ranking went: a diagnosis (bnm-ris, 19 November 2026)

No run; docs/studies/banking_rank_years.py over the runs on disk. Within-year AUC by December origin, onset-weighted: t101 0.657, t103 (theory row held) 0.651, t105 (debt group held) 0.618, t104-base (every ratio group held) 0.574. The loss sits at the 2005-07 origins (t101 0.633/0.593/0.704, t104 0.533/0.515/0.565) and 2013-15.

- **The theory row's hold costs nothing**; holding the groups' ratio columns costs it, the debt group about 40% of the loss and the stretches, booms, household and wide credit the rest.
- **It is not the tied outside-panel cluster**: without each origin's modal value the AUCs are 0.663, 0.660, 0.623, 0.576.
- **The gaps the AUC rides on are tiny.** The cross-country sd of the year node's log odds is 0.17-0.27 in every run (t99-theory-twospeed, the best ranking at 0.723, included). At Dec 2006 t103 and t104 differ by a median 0.04 in log odds (sd 0.03), and that reorders the 2006 rows from 0.591 to 0.515.
- **The theory is as flat**: its Dec 2006 offsets run 0.022 (Germany) to 0.068 (Spain, boom-credit3 3.5 sd); the pooled refit supports about 0.3 log odds per sd of boom. Credit booms rank crises at about 0.70 within JST (t95 trace), and that is the ceiling of what the stocks on disk say about which country.
- **2006-07 is a common wave**: of the 18 panel countries at Dec 2006, the US, the UK and most of western Europe had onsets; Canada, Australia, Japan, Switzerland, Norway and Finland did not. Credit booms do not separate them (Australia 1.38, Finland 0.50 against France 0.13, Germany -0.75).

Reading: the within-year AUC differences between runs are reorderings inside a band 0.2 wide in log odds, not a lost signal; no setting of the hold recovers a ranking the inputs do not carry. What separated 2007-08's crisis countries is how their banks were exposed to the US and UK markets, which no input reads. Candidate (not registered): the BIS locational banking statistics (data/raw/slow/bis-lbs) as an exposure to a crisis abroad, each country's banks' cross-border claims on the countries in crisis, as known then.

## Exposure to banking stress abroad: t108 (bnm-ris)

Written 19 November 2026, before any run, after the diagnosis above. The theory offset reads a third country input, `--theory-contagion true`: bnm.contagion's exposure, the sum over counterparties of a country's banks' cross-border claims on each (BIS locational banking statistics, total claims on all sectors, all currencies; scripts/lbs-claims.py, data/derived/lbs-claims.csv; a quarter known 5 months after it ends) times that counterparty's bank-equity fall over the origin's calendar year (BVX bank returns, data/derived/lattice-annual.csv; a rise counts 0; market prices, taken as known at the December origin, where the Macrohistory row is read a year back because it is published late), over the country's GDP in US dollars (WDI, as released). The theory reads log(1 + exposure), standardized against every country's values at earlier origins (at least 20), capped at 5; a country with no claims reported (31 reporters, 13 in 1990, 28 in 2020) reads 0, the mean.

Seen before registering, inputs only: Dec 2006 exposures are near 0 everywhere (bank equity rose in 2006), so t108 cannot change the Dec 2006 ranking; Dec 2007 Ireland 0.57, the UK 0.34, Belgium 0.33, Switzerland 0.28, the Netherlands 0.24 (Luxembourg 2.7); earlier non-zero years 1990 and 2001. The theory refits at each origin, so at Dec 2007 its slope comes from the 1978-2005 rows alone.

Run t108: t104-base's command with `--theory-contagion true`. Rule: against t104-base, the fold rule as amended at banking and pooled, and the alert table at 4:1; beside it within-year AUC by origin (docs/studies/banking_rank_years.py), the Dec 2007 theory slope on the exposure, and the 2020-22 level.

### Results (19 November 2026)

Suite green (1590 tests); t108 took 20 minutes. Banking against t104-base: 2003-06 +0.00018, 2007-09 -0.00022 [-0.00077, +0.00020], 2010-12 -0.00008, 2013-19 +0.00001, 2020-22 +0.00001; pooled -0.00001 [-0.00011, +0.00011]: **fail** (no pooled gain). Alerts unchanged (no banking onset row caught; 2006 and 2007 episodes missed). Within-year AUC 0.574 -> 0.590, from 2005-06 and 2013-18; Dec 2007 0.565 -> 0.558, Dec 2008 0.795 -> 0.705.

The theory's slope on the exposure (docs/studies/contagion_slope.clj; within an origin the offsets are linear in the inputs, so the per-country slopes are recovered exactly, the intercept and world terms not): -0.23 at Dec 2001, -0.31 at Dec 2006, -0.28 at Dec 2007, -0.47 at Dec 2008, +0.06 at Dec 2015. At Dec 2007 the theory marks the exposed countries down. Its only exposed history was 1990 and 2001, when the exposed reporters (Luxembourg, Switzerland, Belgium, the UK, the Netherlands) had no crisis in the next two years; refit on what was known, the input points the wrong way into 2008 and turns only after the 2008 rows resolve. Not adopted; `--theory-contagion` stays, off by default.

Reading: exposure to stress abroad is a plausible channel that the point-in-time record cannot teach before the one episode it matters for. A prior on its sign (from theory, as the bloc offset's k was) would carry it into 2008, but it would be set knowing 2008, and the 2015 slope shows how little the record supports any size afterwards.

## Sovereign defaults' level from stocks and flows: t109 (bnm-1dw)

Written 19 November 2026, before any run. Sovereign defaults' yearly mean p runs against the yearly rate (r -0.64 in t80-base and t104-base, docs/studies/kinds_level.py; pooled AUC 0.517, within-year 0.653): the level is learned from lagged outcomes and chases the last wave. Banking's fix carried over: bnm.kind-theory gives a kind built by bnm.lattice-political a theory offset at its year node, a pooled logit refit at each December origin on the rows known by then (bnm.theory), its inputs standardized against every country's values at earlier origins (bnm.theory/place-z, at least 20), an aggregate the chance any member has one; other scales unchanged.

Inputs, fixed now from the early-warning literature (Manasse and Roubini 2009; Reinhart and Rogoff 2009), each a declared signal (docs/SIGNALS.md) read point in time: external debt % GNI, reserves in months of imports, CPI inflation, GDP growth (each its latest value, stale after 30 months), and the global push, the US policy rate's change over 24 months (stale after 3). No default history: the lattice's groups already read it, and it is the lagged-outcome level this replaces.

Run t109: t104-base's command with `--kind-theory sovereign_default`. Rule: against t104-base, the fold rule as amended at sovereign defaults and pooled over the 13 kinds, and the alert table at 4:1; beside it the yearly level's r against the rate and pooled and within-year AUC (kinds_level.py).

### Results (19 November 2026)

Suite green (1593 tests); t109 took 25 minutes. Sovereign defaults against t104-base: 2003-06 (13 onsets) -0.00072 [-0.00102, -0.00031] LOSS; 2007-09 +0.00018; 2010-12 +0.00003; 2013-19 +0.00019; 2020-22 -0.00012; pooled -0.00006 [-0.00044, +0.00036]: **fail** (a fold lost, no pooled gain). Pooled over the 13 kinds -0.00000: fail. Alerts unchanged (dcost +0.0000; the 2018, 2019 and 2021 episodes missed).

Beside the rule: the yearly level's r against the rate -0.64 -> -0.47, pooled AUC 0.517 -> 0.574, within-year 0.653 -> 0.662. The stocks move the level the right way but not far enough, and they cost in 2003-06. Not adopted; `--kind-theory` stays, off by default. No input or setting changes after this result: a second try chosen from it would be fitted to these folds.

**Correction (19 November 2026).** t109 did not read three of its five registered inputs. world-run loaded the series through bnm.named/load-series, which reads only bnm.named/vars, and external debt, reserves and the US policy rate are not in it; a missing read is nil and the standardizer reads nil as the mean, so those three columns were 0 everywhere. t109 tested inflation and growth only, and the explanation first written above (the US rate rise of 2004-06 reading the wrong way) was about an input that was never read; it is withdrawn. Fixed: bnm.kind-theory/vars gives load-series every declared series, and with-kind-theory refuses a declared series missing from the table (test/bnm/kind_theory_test.clj). t109 as registered is run again inside t110.

## Currency and inflation crises' level from stocks and flows, and t109 as registered: t110 (bnm-1dw)

Written 19 November 2026, before any run. Currency crises' and inflation crises' yearly mean p run against the yearly rate (r -0.47 and -0.57 in t104-base, kinds_level.py), the level learned from lagged outcomes as sovereign defaults' was. Same mechanism as t109 (bnm.kind-theory), inputs fixed now from the literature, each a declared signal read point in time:

- Currency crises (Kaminsky, Lizondo and Reinhart 1998; Frankel and Rose 1996): reserves in months of imports; the real effective exchange rate's log change over 24 months (BIS, 63 countries; real appreciation as overvaluation); the current account % GDP; CPI inflation; external debt % GNI; the US policy rate's change over 24 months.
- Inflation crises, prices up 40% in a year (Fischer, Sahay and Vegh 2002; Catao and Terrones 2005): CPI inflation; the exchange rate's log change against the dollar over the year; government debt's change over 24 months (BIS, 43 countries, standing in for the deficit); reserves; GDP growth.

CPI inflation is read as log(1 + inflation/100), floored at -99%, in both, so the hyperinflations do not set the standardizer's spread; sovereign defaults keep t109's raw read, unchanged from its registration. Annual reads stale after 30 months, the monthly REER and US rate after 3, the quarterly government debt after 12.

Run t110: t104-base's command with `--kind-theory sovereign_default,currency_crisis,inflation_crisis` (the kinds are built separately, so each kind's result is what it would be alone). Rule, for each of the three kinds separately: against t104-base, the fold rule as amended at that kind, and the alert table at 4:1; pooled over the 13 kinds beside it; and the yearly level's r against the rate and pooled and within-year AUC (kinds_level.py). A kind is a candidate for adoption only on its own verdict. No input or setting changes after the result.

### Results (19 November 2026)

Suite green (1596 tests); t110 took 20 minutes. Against t104-base, Brier by fold:

- Sovereign defaults (t109 as registered, its five inputs read): 2003-06 (13 onsets) -0.00072 [-0.00160, +0.00002]; 2007-09 +0.00121 [+0.00056, +0.00199]; 2010-12 +0.00134 [+0.00071, +0.00212]; 2013-19 +0.00005; 2020-22 -0.00049; pooled +0.00022 [-0.00026, +0.00077]: **pass** (no fold lost, its interval touching 0 in 2003-06; pooled gain). Alerts dcost -0.0006 [-0.0069, +0.0065]; the 2018, 2019, 2021 episodes still missed. Level r -0.64 -> -0.43, pooled AUC 0.517 -> 0.589, within-year 0.653 -> 0.640.
- Currency crises: 2003-06 +0.00129; 2007-09 +0.00006; 2010-12 +0.00029; 2013-19 +0.00017; 2020-22 -0.00267 [-0.01006, +0.00278]; pooled -0.00002 [-0.00134, +0.00101]: **fail** (no pooled gain). Alerts dcost -0.0016. Level r -0.47 -> -0.36, pooled AUC 0.693 -> 0.653, within-year 0.751 -> 0.737.
- Inflation crises: 2003-06 +0.00072; 2007-09 +0.00039; 2010-12 -0.00016; 2013-19 +0.00007; 2020-22 -0.00017; pooled +0.00017 [-0.00028, +0.00078]: **pass** (no fold lost; pooled gain). Alerts dcost +0.0006. Level r -0.57 -> -0.40, pooled AUC 0.704 -> 0.732, within-year 0.819 -> 0.787.

Pooled over the 13 kinds +0.00003 [-0.00008, +0.00014]: pass. Sovereign and inflation crises pass the rule; neither pooled gain is significant, and both lose some within-year ranking while the level moves toward the rate. Adoption is the user's decision; currency crises' theory is not a candidate.

**Adopted (19 November 2026, the user):** sovereign defaults' and inflation crises' theories, as t111-base (seventh note to L1, docs/PHASE-CHANGES.md); the run reproduces t110's two kinds and t104-base's other eleven byte for byte.

**Why currency crises' theory failed** (docs/studies/currency_theory.clj, the theory refit on t110's rows). No bug was found. (1) The theory alone ranks at pooled AUC 0.650; t104-base's lagged-outcome offset ranks at 0.693. Currency crises recur in the same countries and the theory reads no crisis history, so replacing the offset loses most on repeat cases (Angola 2021-22 0.37 -> 0.08, Egypt 0.27 -> 0.06, Brazil 2018 0.23 -> 0.07, each followed by a crisis). (2) The REER's 24-month change fits -0.3 to -0.5 at every origin 2005-2021: a real fall before the origin raises the chance, the opposite of Kaminsky, Lizondo and Reinhart's overvaluation; Laeven and Valencia's rule dates the crisis at the year the fall reaches 30%, after the slide has begun. The US rate's change fits -0.07, also against the registered reading. Reserves (-), the current account (-), inflation (+) and external debt (+) fit as the literature expects. (3) The REER is missing on 62% of 2003-2022 rows (BIS covers 63 countries) and external debt on 38% (mostly advanced economies); a missing read is the mean. The rows counted twice (an onset seen from two origins) are the year node's 24-month horizon, as designed.

## Currency crises' theory on top of the offset: t112 (bnm-1dw)

Written 19 November 2026, before any code or run of it, on the base of record t111-base. The design comes from t110's diagnosis on the same folds (the theory alone ranks below the lagged offset it replaced, AUC 0.650 against 0.693), so a pass here is weaker evidence than a design fixed beforehand; it is recorded as such.

The design: the year node's offset is the known run's log odds (r7-at-fx, `known-log-odds`). In place of replacing it, the theory is refit at each December origin as a logit holding that offset fixed (augur.logit/fit's row offset), so it learns only the departures from it: offset' = offset + a + b.z, with a the intercept and z the inputs as declared for t110 (reserves, the REER's 24-month change, the current account, inflation as log(1 + x/100), external debt, the US rate's 24-month change), standardized as before; rows with no known offset neither train it nor take one. An aggregate takes the chance any member has one, as before. No input changes from t110's registration, though the REER's sign ran against it there.

Run t112: t111-base's command with `--kind-theory sovereign_default,inflation_crisis,currency_crisis:add`. The other twelve kinds must reproduce t111-base byte for byte. Rule: currency crises against t111-base, the fold rule as amended, and the alert table at 4:1; beside it the level's r and the pooled and within-year AUC. No changes after the result.

**Amendment (19 November 2026, before any result).** The first t112 run stopped while building: the political kinds' year node has no offset to hold fixed (the known run feeds only the quarters; the year node's level is the lattice's own climatology), and bnm.kind-theory refused rather than add to nothing. The design is amended to its nearest runnable form, with no result seen: the theory is refit at each December origin exactly as in t110, and only its slope part, b.z (the coefficients past the intercept times the standardized inputs), is added to the year node's log odds through the lattice's `:offset-add`. The level stays the lattice's (climatology or known, re-anchored as before); the theory moves countries up or down from it. Countries only; aggregates take nothing added. Same command, same rule.

### Results (19 November 2026)

Suite green (1600 tests); t112 took 23 minutes; the other twelve kinds reproduce t111-base byte for byte (so the refactor of bnm.theory/offsets onto bnm.theory/fits changes nothing). Currency crises against t111-base: 2003-06 (7 onsets) +0.00068; 2007-09 -0.00013; 2010-12 +0.00016; 2013-19 +0.00024; 2020-22 -0.00278 [-0.00992, +0.00237]; pooled -0.00018 [-0.00139, +0.00089]: **fail** (no pooled gain). Alerts dcost -0.0019 [-0.0152, +0.0117]. Level r -0.47 -> -0.45; pooled AUC 0.693 -> 0.630, within-year 0.751 -> 0.711.

The theory's slopes rank currency crises worse than the lattice already does: added on top they lower the AUC more than replacing the offset did (t110 0.653). Read with t110's diagnosis, the declared inputs carry little that the lattice's groups do not, and the REER's reversed slope and the inputs missing on 38-62% of rows add noise. Not adopted; `kind:add` stays, off by default. Currency crises stay on t111-base's lattice; a further try would need inputs chosen apart from these folds (crisis history, the exchange-rate regime), not a retune of these.

## The level bug across kinds: a diagnosis (bnm-1dw)

Written 19 November 2026, on t111-base, offline (no run; docs/studies/level_lag.py, docs/studies/level_fresh.clj).

1. The year node's yearly mean p over 2003-2022 follows the rate of the rows resolved by the origin: its r with the rate k origins earlier peaks at k = 3-4 (coups +0.76 at 3, currency crises +0.80 at 4, conflict onsets +0.76 at 4, fiscal consolidations +0.74 at 4), where k = 3 is the newest fully resolved origin (the 24-month window plus the catalogue's lag). The fast kinds (market crashes, violence surges) follow the year itself.
2. Over 1990-2022 (33 December origins) the same mean p tracks the year's rate for most kinds: currency crises +0.47, coups +0.40, war onsets +0.40, sovereign defaults +0.31, inflation crises +0.24, banking -0.00, conflict onsets -0.10, protest surges -0.13. The negative r of 2003-2022 (20 points) comes from that window's waves (2014-15, 2020-22), which outcomes resolved 2-3 years earlier cannot foresee.
3. Fresher outcomes do not help: the share of countries with an onset in the last 12 published months (each catalogue's known-lag) tracks the year's rate about as well as the newest resolved rate, or worse (coups +0.49 against +0.50, currency crises +0.15 against +0.34, inflation crises +0.17 against +0.57; war onsets +0.49 against +0.37 is the one clear gain).
4. A level held at the long-run known rate (each year's log odds shifted so its mean p is the rate of every row known by the origin) gains in some folds and loses in others for every kind; it is no fix.

So there is no single mechanism wrong in the lattice: its level is as current as outcomes allow, and outcomes have little to say about the next wave. What moves a level in time is read at the origin, as t110's theories did for sovereign defaults and inflation crises, kind by kind, or common drivers read at the origin for many kinds at once.

## The global layer: t113 (bnm-1ft)

Written 19 November 2026, before any run, on the base of record t111-base, from reports/Crisis mechanisms data and signals.md (the year level learned from outcomes 3-4 years old cannot see a common shock; the drivers were priced monthly 0-24 months ahead; the commodity channel's sign differs between 2014-15 and 2022, so the channels are kept separate).

Data: data/derived/global-monthly.tsv (scripts/global-monthly.py, from files already on disk): the BIS nominal narrow effective rate of the dollar (1964-), WTI (1946-), the Pink Sheet food index (1960-), Moody's Baa less the 10-year Treasury (1953-), the VIX (1990-), each available a month after its period; the US policy rate from data/slow/series.tsv.

Inputs (bnm.kind-theory/global): each driver's 6-month change at the origin (dollar, US policy rate, oil, food, Baa spread, VIX), and six channels times the country's exposure a year earlier: dollar x external debt % GNI, dollar x de facto peg, US rate x external debt, oil x net fuel exports (fuel exports less fuel imports, % of merchandise trade), food x food imports share, Baa spread x external debt. The layer is refit at each December origin as in t110 and only its slopes are added to the year node's log odds (`:offset-add`, as amended t112): the drivers move every country's level together, the channels move the exposed ones. Missing exposures read as the mean (step 2, bnm-s6m, takes that up).

Run t113: t111-base's command with `--global-theory banking_crisis,currency_crisis,sovereign_default,inflation_crisis,growth_collapse,fiscal_consolidation,market_crash,food_price_shock`. The political kinds must reproduce t111-base byte for byte. Rule, for each of the eight kinds separately: against t111-base, the fold rule as amended and the alert table at 4:1; beside it the level's r and AUC (kinds_level.py) and, the report's own test, Brier in the wave years (origins 2013-2015 and 2019-2022). A kind is a candidate only on its own verdict. No changes after the result.

### Results (19 November 2026)

Suite green (1603 tests); t113 took 41 minutes; the five political kinds reproduce t111-base byte for byte. Against t111-base, pooled Brier 2003-2022 and the verdict per kind:

- banking crises -0.00021 [-0.00069, +0.00022]: fail (no gain)
- currency crises -0.00197 [-0.00501, +0.00068]: fail (2020-22 -0.00628 LOSS; 2013-19 +0.00198 [+0.00035, +0.00394])
- sovereign defaults -0.00081 [-0.00206, +0.00005]: fail
- inflation crises -0.00062 [-0.00336, +0.00113]: fail
- growth collapses -0.00120: fail (2003-06 -0.00988 LOSS)
- fiscal consolidations -0.00192: fail
- **market crashes +0.00776 [-0.02190, +0.03387]: pass** (2013-19 +0.02959 [+0.01204, +0.05240]; 2003-06 -0.05801 [-0.14398, +0.02658] not a loss under the rule); alerts dcost +0.1942 [+0.0522, +0.3368] GAIN (cost 0.752 -> 0.558, false alarms 45%); pooled AUC 0.755 -> 0.715, within-year 0.488 -> 0.494
- food price shocks -0.01302 [-0.02636, -0.00320]: fail (2010-12 LOSS, pooled LOSS)

Wave-year Brier (the registered side test, + = t113 better): currency crises +0.00252 in 2013-15 and -0.00384 in 2019-22; growth collapses +0.00181 and -0.00579; market crashes +0.02546 and -0.00420; the others within +-0.002, food price shocks negative in both. The layer moves the level toward the rate (level r: currency -0.47 -> -0.17, sovereign -0.43 -> -0.29) but lowers the ranking almost everywhere (pooled AUC down for seven of eight kinds).

Read with the oracle study (docs/studies/oracle_arms.clj on currency crises: the logit on these inputs 0.634, boosted trees 0.687, depth-1 stumps 0.694, the lattice 0.693): the information is there, but a linear slope on each input, with missing exposures read as the mean, does not extract it; shapes per input, with missing its own category, do. Market crashes are the one candidate; adoption is the user's decision.

## Missing inputs filled: t114 (bnm-s6m)

Written 19 November 2026, before any run, on t111-base. The theory layers read a missing input as the cross-country mean (z = 0), which says a country that does not report is average and discards that it was missing (reports/Crisis mechanisms data and signals.md). bnm.impute fills a missing input with the country's last value read at an earlier December origin, decayed toward its region's mean at the origin by half every 36 months (GRU-D's decay); with no earlier value, the region's mean (else every country's); and adds the share of the inputs missing, read before filling, as one more input. Expectation from the oracle study (A5 on currency crises' inputs, before this run): a small gain, AUC 0.634 -> 0.641.

Run t114: t111-base's command with `--impute true` (sovereign defaults' and inflation crises' theories). The other eleven kinds must reproduce t111-base byte for byte. Rule: for each of the two kinds, against t111-base, the fold rule as amended and the alert table at 4:1; beside it level r and AUC. No changes after the result.

## Information or extraction: the oracle study (bnm-yc2)

19 November 2026, offline (docs/studies/oracle_arms.clj). Each economic kind's theory inputs (its own declared inputs, where it has them, and the global layer's twelve) refit at each December origin on t111-base's year country rows, pooled AUC 2003-2022:

| kind | lattice | A0 logit | A2 no publication lag | A4 trees | A4s stumps | A5 filled + share missing |
|---|---|---|---|---|---|---|
| currency crises (18 inputs) | 0.693 | 0.634 | 0.691 | 0.687 | 0.694 | 0.641 |
| inflation crises (17) | 0.732 | 0.626 | 0.715 | 0.726 | 0.730 | 0.667 |
| sovereign defaults (17) | 0.589 | 0.521 | 0.504 | 0.588 | 0.575 | 0.545 |
| banking crises (12, global only) | 0.550 | 0.480 | 0.502 | 0.488 | 0.445 | 0.509 |
| growth collapses (12) | 0.634 | 0.480 | 0.571 | 0.429 | 0.421 | 0.482 |
| fiscal consolidations (12) | 0.553 | 0.458 | 0.494 | 0.540 | 0.501 | 0.465 |
| market crashes (12) | 0.755 | 0.577 | 0.519 | 0.510 | 0.600 | 0.605 |
| food price shocks (12) | 0.664 | 0.582 | 0.542 | 0.569 | 0.553 | 0.531 |

Read: (1) Where a kind has country inputs from its literature (currency, inflation, sovereign), the logit leaves 0.05-0.10 of AUC unextracted that per-input shapes recover (stumps match or beat depth-2 trees, so interactions add nothing here), and publication lags cost as much again for currency and inflation crises (A2). (2) The global layer alone barely ranks countries (0.42-0.60): it carries the level, not the ranking, which is what t113 found. (3) Filling missing inputs adds 0.01-0.04. A1 (final vintage) is not run: series.tsv holds one vintage. The levers, in order: per-input shapes with missing as its own category, then timelier country data (monthly where the annual series lag a year), then filling.

### Results (19 November 2026)

Suite green (1608 tests); t114 took 30 minutes; the other eleven kinds reproduce t111-base byte for byte. Against t111-base:
- **Inflation crises: pass.** Pooled +0.00013 [-0.00022, +0.00045], no fold lost (2020-22 -0.00010 the only negative); pooled AUC 0.732 -> 0.774, within-year 0.787 -> 0.847, level r -0.40 -> -0.45; alerts dcost -0.0013 [-0.0075, +0.0029].
- Sovereign defaults: fail (2010-12 -0.00032 [-0.00058, -0.00009] LOSS; pooled +0.00002). AUC 0.589 -> 0.595, within-year 0.640 -> 0.677; alerts dcost +0.0019.

Inflation crises' filled inputs are a candidate; adoption is the user's decision.

## Currency crises re-specified, and shapes per input: t115 (bnm-mn8, bnm-asp)

Written 19 November 2026, before any run, on t111-base. Two changes from the diagnosis (reports/Crisis mechanisms data and signals.md; the oracle study; reports/Signal combinations before phase transitions.md):

1. Currency crises' theory re-specified (bnm.kind-theory, `currency`; t110's list kept as `currency-t110`): overvaluation as a level, the real rate against the dollar (data/derived/rer-annual.tsv, scripts/rer-annual.py: WDI's average rate less cumulated CPI plus the US's, 191 countries, 1960-) stretched against its own last ten years (window 10, at least 6), and that times the de facto peg; momentum, the currency's 12-month fall (data/fast/series.tsv fast/fx, monthly, BIS); exchange-market pressure as its 3-month fall and the reserves' 12-month change; reserves, the current account, inflation (log1p), external debt, the US rate's 24-month change as in t110.
2. Shapes per input (`--shapes true`): each standardized input enters as z, hinges max(0, z - k) at k = -1, 0, 1, and a flag that it was missing, so the fit can bend each response and read missing as its own category. In the oracle study on currency crises' t110 inputs and the global layer, this took the refit logit's pooled AUC from 0.634 to 0.742 (depth-1 stumps 0.694, the lattice 0.693); an offline result on the same folds, so the run is the test.

Offline, before the run, the same arm on inflation crises' inputs and the global layer gave 0.626 -> 0.724 (lattice 0.732) and on sovereign defaults' 0.521 -> 0.587 (lattice 0.589).

Run t115: t111-base's command with `--kind-theory sovereign_default,inflation_crisis,currency_crisis --shapes true` (the shapes apply to all three theories). The other ten kinds must reproduce t111-base byte for byte. Rule, for each of the three kinds separately: against t111-base, the fold rule as amended and the alert table at 4:1; beside it level r, AUC and wave-year Brier. No changes after the result.

### Results (19 November 2026)

Suite green (1611 tests); t115 took 33 minutes; the other ten kinds reproduce t111-base byte for byte. Against t111-base:
- **Currency crises (re-specified, shaped): pass.** 2003-06 +0.00351 [+0.00217, +0.00479]; 2007-09 -0.00226; 2010-12 -0.00314; 2013-19 +0.00220 [+0.00012, +0.00485]; 2020-22 +0.00224; pooled +0.00097 [-0.00104, +0.00292]. Pooled AUC 0.693 -> 0.774, within-year 0.751 -> 0.767, level r -0.47 -> +0.10. Wave years +0.00295 (2013-15) and +0.00182 (2019-22). Alerts dcost -0.0064 [-0.0232, +0.0099] (hits 9.4%, false alarms 1.5%).
- Inflation crises (shaped): pass, pooled +0.00035 [-0.00035, +0.00106], no fold lost; AUC 0.732 -> 0.725, within-year 0.787 -> 0.741, level r -0.40 -> -0.21; alerts -0.0003. t114's filled inputs (adopted) rank better (AUC 0.774, within-year 0.847) at a smaller Brier gain (+0.00013).
- Sovereign defaults (shaped): fail, pooled -0.00013 [-0.00107, +0.00077], no fold lost; AUC 0.589 -> 0.632, within-year 0.640 -> 0.695, level r -0.43 -> -0.26.

Currency crises' re-specified, shaped theory is a candidate; adoption is the user's decision. The level bug is gone for currency crises (r +0.10).

## Breadth on top of shapes: declined offline (bnm-asp)

19 November 2026 (docs/studies/oracle_arms.clj, arm A7): the shapes arm plus graded breadth (the share of a kind's standardized inputs past |z| 1 and past 2, and the largest |z|), refit at each origin on t111-base's rows. Currency crises (re-specified inputs and the global layer, 22 inputs): AUC 0.728 -> 0.721, Brier 0.03432 -> 0.03476. Inflation crises: 0.724 -> 0.718, 0.01250 -> 0.01284. Once each input can bend, a count of stretched inputs adds nothing: the logit already compounds several moderate deviations (reports/Signal combinations before phase transitions.md). Not run in the world.

## Timelier inflation, trade-weighted partner falls, a shaped global layer: t117 (bnm-asp, bnm-1ft)

Written 19 November 2026, before any run, on the base of record t116-base. Three changes, each to one kind, kept under variant names so the base's command still reads the lists it was adopted with (bnm.kind-theory/kind-of):

1. Inflation crises, `inflation_crisis@monthly`: inflation the freshest read at the origin, BIS's monthly year-on-year (62 countries, a month behind), else FAOSTAT's 12-month change in the log CPI (207 countries from 2000, about nine months behind), else WDI's annual (about 21 months stale by December), each as log(1 + inflation); the currency's 12-month fall from the monthly fast/fx in place of WDI's annual average rate. The oracle study's lag arm put the cost of publication lags at about 0.09 of AUC on these inputs. Filled inputs (`--impute inflation_crisis`) as in the base.
2. Currency crises, `currency_crisis@partners`: t115's list plus trade-weighted partner falls (Glick and Rose 1999), the sum over Russia, China and the euro area of the country's export share to each a year before (IMF DOTS via DBnomics, data/derived/trade-partners.tsv, scripts/trade-partners.py) times that partner currency's 12-month fall against the dollar (0 for a rise). The 2014-15 rouble fall reached Russia's neighbours through their exports to it. Shaped as in the base. Euro members read their own currency's fall through the EU share; left as it is.
3. Market crashes, the tuning the user asked for, chosen from the evidence before this run, not from t113's folds: the global layer's twelve inputs shaped (`--global-shapes market_crash`: z, three hinges, a missing flag each), since a linear slope per input left most of the information unextracted wherever it was tested (oracle study, t115).

Run t117: t116-base's command with `--kind-theory sovereign_default,inflation_crisis@monthly,currency_crisis@partners --global-shapes market_crash`. The other ten kinds must reproduce t116-base byte for byte. Rule, for each of the three kinds separately: against t116-base, the fold rule as amended and the alert table at 4:1; beside it level r, AUC and wave-year Brier. No changes after the result.

### Results (19 November 2026)

Suite green (1619 tests); t117 took 28 minutes; the other ten kinds reproduce t116-base byte for byte. Against t116-base:
- **Inflation crises, fresher reads: pass.** 2003-06 +0.00197; 2007-09 +0.00100 [+0.00026, +0.00185]; 2010-12 -0.00002; 2013-19 +0.00004; 2020-22 -0.00053; pooled +0.00047 [-0.00020, +0.00119]. Level r -0.45 -> +0.63; alerts dcost +0.0035 [+0.0000, +0.0081] (no false alarms); pooled AUC 0.774 -> 0.751, within-year 0.847 -> 0.756; wave years -0.00029 and -0.00059.
- Currency crises with partner falls: fail. 2003-06 -0.00186 LOSS, 2007-09 -0.00695 LOSS, pooled -0.00140 [-0.00293, -0.00002] LOSS; 2013-19 +0.00092 [+0.00020, +0.00190] (the rouble years) is the one gain. Not adopted.
- Market crashes, shaped global layer: fail. Pooled -0.01010 [-0.05053, +0.02277], 2007-09 -0.20541 [-0.28998, +0.03562]; AUC 0.715 -> 0.729, within-year 0.494 -> 0.538, wave years +0.01711 and +0.02743. Not adopted.

Inflation crises' fresher reads are a candidate (the level now tracks the rate, at some cost in ranking within years); adoption is the user's decision.

## Coups and war onsets from their literature, shaped: t119 (gap 1)

Written 19 November 2026, before any run, on the base of record t118-base. Coups (level r -0.41) and war onsets (-0.28) are the kinds whose level still runs against the rate and that have no theory (reports/Signal combinations before phase transitions.md; reports/Crisis mechanisms data and signals.md).

Onset history as a country input: data/derived/onset-history.tsv (scripts/onset-history.py, from data/slow/events.tsv): at each December, the years since the country's last known onset (60 when none) and the known onsets in three and ten years, an onset counted once its catalogue would publish it (the onset month plus the known-lag: coups 3 months, conflict and war onsets 18). This is the country's own history, which ranks countries, not the outcome-learned level the theory replaces.

- Coups (`coup`): years since the last coup, coups in ten years, the subregion's other countries' mean coups in three years (bnm.geo; Bell and Powell's eroding norm), growth, the freshest inflation (t117's read), the military's role in the executive (V-Dem), electoral democracy (shaped, so the middle can carry the risk), GDELT protest and its 6-month change, infant mortality.
- War onsets (`war_onset`): years since the last war and since the last armed-conflict onset, the subregion's mean conflict onsets in three years, military spending % GDP and its 24-month change, electoral democracy, GDELT hostile rhetoric (verbal conflict) and its 6-month change, violence's 6-month change, the world's geopolitical risk index's 6-month change, infant mortality.

Both as each kind's year offset (as currency crises', t115), every input shaped. Run t119: t118-base's command with `--kind-theory sovereign_default,inflation_crisis@monthly,currency_crisis,coup,war_onset --shapes currency_crisis,coup,war_onset`. The other eleven kinds must reproduce t118-base byte for byte. Rule, for each of the two kinds separately: against t118-base, the fold rule as amended and the alert table at 4:1; beside it level r, AUC and wave-year Brier. No changes after the result.

### Results (19 November 2026)

Suite green (1622 tests); t119 took 46 minutes; the other eleven kinds reproduce t118-base byte for byte. Against t118-base:
- **Coups: pass.** 2003-06 -0.00175; 2007-09 +0.00114; 2010-12 -0.00034; 2013-19 +0.00172 [+0.00048, +0.00291]; 2020-22 +0.00130; pooled +0.00057 [-0.00065, +0.00176]; no fold a loss. Alerts dcost +0.0144 [-0.0014, +0.0313] (hit 7.6%, false alarms 2.1%); level r -0.41 -> -0.38; pooled AUC 0.764 -> 0.759, within-year 0.780 -> 0.777; wave years +0.00167 and +0.00117.
- War onsets: fail. Pooled Brier -0.00039 [-0.00186, +0.00094] (log +0.00426); 2013-19 -0.00102, 2020-22 -0.00071; alerts dcost -0.0065 [-0.0221, +0.0088]; AUC 0.866 -> 0.872; level r -0.28 -> -0.42. Not adopted.

Coups are a candidate: the gain is in probabilities and alerts, not in ranking, and the level still runs against the rate. Adoption is the user's decision.

## Banking, fiscal consolidations and growth collapses from their literature, shaped: t120 (gap 2)

Written 20 November 2026, before any run, on the base of record t119-base. The three kinds that rank worst there: banking crises (pooled AUC 0.550, within-year 0.575, level r -0.03), fiscal consolidations (0.553, 0.524, +0.25), growth collapses (0.634, 0.609, +0.34). Fixed from reports/Crisis mechanisms data and signals.md and reports/Signal combinations before phase transitions.md, before any fit on these kinds.

- Fiscal consolidations (`fiscal_consolidation`): the general government balance and its 12-month change, spending's 12-month change (the GMD's, data/derived/fiscal-series.tsv from scripts/fiscal-series.py, a year known on 30 September of the next), government debt and its 24-month change (WDI, 40-58 countries), the 10-year spread over the US and its 6-month change (33 countries), a legislative and a presidential election in the last published year (V-Dem), growth, the freshest inflation, the US policy rate's 24-month change, external debt.
- Growth collapses (`growth_collapse`): the IMF's commodity terms of trade (weighted by net exports to GDP, so dependence is in the index) over 12 and 24 months, fuel plus ores and metals as a share of exports a year before, reserves, WDI's private credit's 3-year change, external debt, the current account, the currency's 12-month fall, years since the last conflict onset and the subregion's onsets in three years, growth, the freshest inflation, the US rate's 24-month change.
- Banking crises (`banking_crisis@literature`): --theory-offset's own inputs (credit stretch, 3-year credit boom, the world's loans to deposits and reserves) and after them the private debt service ratio against its own 40 quarters, real house prices' 3-year change and its product with credit's 3-year change (the R-zone), WDI's private credit's 3-year change, the 3-month rate's 12-month change, the spread's 6-month change, the current account, the currency's 12-month fall; refit together as the year node's offset (bnm.kind-theory/with-own-inputs). Bank equity drawdowns have no country series here and are left out.

Each as its kind's year offset, every input shaped. Run t120: t119-base's command with `--kind-theory sovereign_default,inflation_crisis@monthly,currency_crisis,coup,fiscal_consolidation,growth_collapse,banking_crisis@literature --shapes currency_crisis,coup,fiscal_consolidation,growth_collapse,banking_crisis`. The other ten kinds must reproduce t119-base byte for byte. Rule, for each of the three kinds separately: against t119-base, the fold rule as amended and the alert table at 4:1; beside it level r, AUC and wave-year Brier. Adoption kind by kind, as coups' was. No changes after the result.

Results, 20 November 2026 (suite 1627 tests, 0 failures; run 60 min). The other ten kinds reproduce t119-base byte for byte.

| kind | verdict | pooled Brier gain [95%] | alerts dcost at 4:1 | AUC pooled / within-year | level r | wave Brier 2013-15 / 2019-22 |
|---|---|---|---|---|---|---|
| fiscal_consolidation | pass | +0.00884 [+0.00258 +0.01456], 801 onsets; folds +, +, +, +, -0.00103 (2020-22) | +0.0414 [-0.0368 +0.1227] | 0.553 → 0.642 / 0.524 → 0.632 | +0.25 → +0.28 | +0.01775 / -0.00162 |
| growth_collapse | fail | -0.01200 [-0.02149 -0.00445], 339 onsets; losses 2003-06, 2010-12, 2020-22 | -0.1173 [-0.2024 -0.0464] LOSS | 0.634 → 0.552 / 0.609 → 0.481 | +0.34 → +0.12 | -0.00395 / -0.00385 |
| banking_crisis@literature | fail | -0.00880 [-0.02211 -0.00060], 82 onsets; losses 2010-12, 2013-19 | -0.0422 [-0.1170 +0.0055] | 0.550 → 0.326 / 0.575 → 0.374 | -0.03 → -0.13 | -0.00196 / -0.00076 |

Fiscal consolidations pass. Growth collapses and banking crises fail; banking's ranking falls below chance, which an unbiased refit should not do even when it adds nothing, so it is examined before any further banking candidate.

## Banking's literature theory without missing flags, on raw-scale priors: t121

Written 20 November 2026, before any run, on the base of record t120-base (banking unchanged from t119-base: pooled AUC 0.550, within-year 0.575, level r -0.03). This candidate is informed by t120's failure, so a pass carries that look. t120's banking theory ranked below chance (0.326) for two reasons seen year by year (bd bnm-1dw): the refit, about 60 shaped columns, blew up after the 2007-09 wave (2010 origin mean p 0.36 against 0.03); and the literature's inputs (debt service, house prices, the short rate) exist almost only for advanced economies, whose crises dominated 2007-09, so the missing flags learned that no data means safe and the 2012-18 crises in data-poor countries went to the bottom.

- The same inputs as t120's `banking_crisis@literature` (--theory-offset's four, then the eight from the literature), unshaped: one standardized column each, a missing input read as 0, the mean, so it moves no country and there are no missing flags (12 columns, not 60).
- Every slope's prior on its input's own scale (`--raw-prior banking_crisis`: bnm.theory/fits passes augur.logit/fit's :raw on every slope, precision 1.0). Standardized, a column present in a few countries has a small spread and so a weak prior; on its own scale it is held near zero until outcomes accumulate.

Run t121: t120-base's command with `--out t121 --kind-theory sovereign_default,inflation_crisis@monthly,currency_crisis,coup,fiscal_consolidation,banking_crisis@literature --raw-prior banking_crisis` (--shapes unchanged, so banking unshaped). The other twelve kinds must reproduce t120-base byte for byte. Rule, as t120's: against t120-base, the fold rule as amended and the alert table at 4:1; beside it level r, AUC and wave-year Brier. Adoption is the user's. No changes after the result.

Results, 20 November 2026 (suite 1631 tests, 0 failures; run 93 min). The other twelve kinds reproduce t120-base byte for byte. **Fail.**

| | t121 against t120-base |
|---|---|
| pooled Brier gain [95%] | -0.00056 [-0.00125 +0.00027], 82 onsets |
| folds | +0.00052 (2003-06), -0.00041 (2007-09), +0.00013 (2010-12), -0.00104 (2013-19, LOSS), -0.00171 (2020-22, thin) |
| alerts dcost at 4:1 | -0.0016 [-0.0071 +0.0077] |
| AUC pooled / within-year | 0.550 -> 0.540 / 0.575 -> 0.575 |
| level r | -0.03 -> -0.23 |
| wave Brier 2013-15 / 2019-22 | -0.00081 / -0.00143 |

The fix removes t120's breakdown (ranking back at chance-plus rather than below it, no 2010 blow-up) but adds nothing: the literature's inputs, where they exist, do not separate banking onsets better than the base theory, and the level runs further against the rate.

## Growth collapses' literature theory without missing flags, on raw-scale priors: t122

Written 20 November 2026, before any run, on the base of record t120-base (growth collapses unchanged from t119-base: pooled AUC 0.634, within-year 0.609, level r +0.34). Informed by t120 and t121, so a pass carries that look. t120's shaped growth theory (13 inputs, 65 columns) lost in three folds and fell to AUC 0.552; t121's treatment removed banking's breakdown. The same treatment here:

- t120's 13 `growth_collapse` inputs, unshaped: one standardized column each, a missing input read as 0, the mean, no missing flags (13 columns, not 65).
- Every slope's prior on its input's own scale (`--raw-prior growth_collapse`, precision 1.0).

Run t122: t120-base's command with `--out t122 --kind-theory sovereign_default,inflation_crisis@monthly,currency_crisis,coup,fiscal_consolidation,growth_collapse --raw-prior growth_collapse` (--shapes unchanged, so growth unshaped). The other twelve kinds must reproduce t120-base byte for byte. Rule, as t120's: against t120-base, the fold rule as amended and the alert table at 4:1; beside it level r, AUC and wave-year Brier. Adoption is the user's. No changes after the result.

Results, 20 November 2026 (run 46 min; code unchanged since t121's green suite). The other twelve kinds reproduce t120-base byte for byte. **Fail.**

| | t122 against t120-base |
|---|---|
| pooled Brier gain [95%] | -0.00102 [-0.00418 +0.00299], 339 onsets |
| folds | -0.00676 (2003-06, LOSS, 6 onsets), +0.00252 (2007-09), -0.00332 (2010-12, LOSS), +0.00316 (2013-19), -0.00802 (2020-22) |
| alerts dcost at 4:1 | -0.0318 [-0.0583 -0.0122] LOSS |
| AUC pooled / within-year | 0.634 -> 0.603 / 0.609 -> 0.646 |
| level r | +0.34 -> +0.23 |
| wave Brier 2013-15 / 2019-22 | -0.00007 / -0.00618 |

The treatment shrinks t120's loss twelvefold (-0.0120 to -0.0010) and lifts the within-year ranking (0.609 -> 0.646), but the level gets worse and the 2019-22 wave is still missed: as with banking, the inputs separate countries a little within a year and do not tell the years apart.

## The market-crash global layer on raw-scale priors: t123 (bnm-1ft)

Written 20 November 2026, before any run, on the base of record t120-base, informed by t113, t117, t121 and t122 (so a pass carries that look). The global layer was adopted for market crashes on t113's alert gain (dcost +0.194), with false alarms at 45% and pooled AUC 0.755 -> 0.715. Shaping it (t117) overfit (2007-09 -0.205). Raw-scale priors stopped the refit's breakdown in t121 and shrank t122's loss twelvefold, so the tuning tried is that alone: the layer's twelve linear slopes for market crashes fit with every prior on its input's own scale (`--global-raw-prior market_crash`, precision 1.0). Its six world drivers vary only across origins, so standardized across country rows their spread rests on a few dozen distinct values and the prior on them is weak; on their own scale they are held nearer zero, which should lower false alarms and keep the alert gain where the drivers carry signal.

Run t123: t120-base's command with `--out t123 --global-raw-prior market_crash`. The other twelve kinds must reproduce t120-base byte for byte. Rule, as t120's: against t120-base, the fold rule as amended and the alert table at 4:1 (false-alarm rate reported); beside it level r, AUC and wave-year Brier. Adoption is the user's. No changes after the result.

Results, 20 November 2026 (suite 1633 tests, 0 failures; run 39 min). The other twelve kinds reproduce t120-base byte for byte. **Fail.**

| | t123 against t120-base |
|---|---|
| pooled Brier gain [95%] | -0.01296 [-0.02807 +0.00820], 142 onsets |
| folds | -0.00320 (2003-06), +0.01410 [+0.00076 +0.02001] (2007-09), -0.01446 (2010-12, LOSS), -0.01692 (2013-19, LOSS), -0.02877 (2020-22, LOSS) |
| alerts at 4:1 | false alarms 69.4% (t113's layer: 45%), cost 0.660 against 0.558, dcost -0.1028 [-0.2348 +0.0274] |
| AUC pooled / within-year | 0.715 -> 0.721 / 0.494 -> 0.476 |
| level r | +0.50 -> +0.50 |
| wave Brier 2013-15 / 2019-22 | -0.01664 / -0.02047 |

The premise failed: the false alarms rose, not fell. The layer's inputs are already standardized (bnm.theory/place-z) before the fit, so their own scale is about the z scale, and where the training rows spread wider than 1 a prior on that scale is weaker than the default, not stronger. The layer as adopted (t113) stays.

## The market-crash global layer with its world drivers held tighter: t124 (bnm-1ft)

Written 20 November 2026, before any run, on the base of record t120-base, at the user's request after t123, and informed by t113, t117 and t123 (so a pass carries that look). t123's raw-scale priors weakened the layer's priors, since its inputs are already standardized, and false alarms rose from 45% to 69%. Here the prior on the six world drivers (the 6-month changes of the dollar, the US policy rate, oil, food, the Baa spread and the VIX), which vary only across origins and so rest on a few dozen distinct values, is made ten times as precise (prior sd about 0.32 in log odds per sd of the driver); the six channels (each driver times a country's exposure) keep the default precision 1.0. Linear, unshaped, as adopted in t113 (`--global-driver-precision 10`: bnm.kind-theory/driver-penalties, augur.logit/fit's :penalties). One value, fixed before the run; no second value is tried on this result.

Run t124: t120-base's command with `--out t124 --global-driver-precision 10`. The other twelve kinds must reproduce t120-base byte for byte. Rule, as t120's: against t120-base, the fold rule as amended and the alert table at 4:1 (false-alarm rate reported); beside it level r, AUC and wave-year Brier. Adoption is the user's. No changes after the result.

Results, 20 November 2026 (suite 1636 tests, 0 failures; run 46 min). The other twelve kinds reproduce t120-base byte for byte. **Fail** under the rule: two folds with 9 onsets each lost.

| | t124 against t120-base |
|---|---|
| pooled Brier gain [95%] | +0.00223 [-0.00764 +0.01400], 142 onsets |
| folds | +0.01933 (2003-06), +0.00334 (2007-09), -0.01697 [-0.02744 -0.00874] (2010-12, LOSS, 9 onsets), +0.00339 (2013-19), -0.00793 [-0.01555 -0.00108] (2020-22, LOSS, 9 onsets) |
| alerts at 4:1 | hit 73.9% -> 81.7%, false alarms 45.3% -> 42.5%, cost 0.558 -> 0.480, dcost +0.0777 [-0.0302 +0.1800] |
| AUC pooled / within-year | 0.715 -> 0.743 / 0.494 -> 0.543 |
| level r | +0.50 -> +0.53 |
| wave Brier 2013-15 / 2019-22 | +0.00771 / -0.00529 |

Held tighter, the drivers improve everything but two folds: more crashes caught with fewer false alarms, better ranking, a pooled gain. The losses are in 2010-12 and 2020-22, the years after a large driver move (2008-09, 2020), where the drivers' slopes, now smaller, under-react. Under the amended fold rule a fold with 5 or more onsets vetoes, so it fails; the layer as adopted (t113) stays.

Under the fold rule as amended 20 November 2026 (docs/PHASE-CHANGES.md, decided by the user after this result): pooled Brier +0.00223, alerts dcost +0.0777 and AUC +0.028 all gain, so t124 **passes by dominance**, its 2010-12 and 2020-22 losses named. Adoption is the user's.

## Sovereign defaults on filled inputs, rerun on the current base: t125 (bnm-s6m)

Written 20 November 2026, before any run, on t124-base, at the user's request. t114 ran sovereign defaults' theory on filled inputs (bnm.impute: the last value decayed toward the region's mean, and the share missing) against t111-base and failed the fold rule (2010-12 lost) while gaining on pooled Brier (+0.00002), alerts (dcost +0.0019) and AUC (0.589 -> 0.595), so it is the one earlier failure that passes under the dominance amendment of this day. The base has moved since (sovereign defaults keep t111's theory, but inflation crises, currency crises and others around them changed), so it is rerun rather than read from t114.

Run t125: t124-base's command with `--out t125 --impute inflation_crisis,sovereign_default`. The other twelve kinds must reproduce t124-base byte for byte. Rule: against t124-base, the fold rule as amended 18 November and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it level r and wave-year Brier. Adoption is the user's. No changes after the result.

### Results (20 November 2026)

Suite green (1638 tests). The other twelve kinds reproduce t124-base byte for byte. Sovereign defaults against t124-base:

| fold | Brier gain | onsets |
|---|---|---|
| 2003-06 | +0.00005 [-0.00044, +0.00061] | 13 |
| 2007-09 | -0.00018 [-0.00039, +0.00002] | 5 (no veto) |
| 2010-12 | -0.00032 [-0.00058, -0.00009] | 10, LOSS |
| 2013-19 | +0.00013 [-0.00021, +0.00047] | 53 |
| 2020-22 | +0.00044 [-0.00006, +0.00106] | 20 |
| pooled | +0.00002 [-0.00020, +0.00022] | 101 |

Fold rule: fail (2010-12). Alerts at 4:1: cost 0.127 vs 0.129, dcost +0.0019 [-0.0025, +0.0066]; no alerts fire either way (hit 0%, FA 0.2%), so the gain is in calibration of a below-threshold kind, and the three wave episodes (2018, 2019, 2021) stay missed. AUC 0.589 -> 0.595, within-year AUC 0.640 -> 0.677, level r -0.43 -> -0.50 (worse). Wave Brier: 2013-15 -0.00014, 2019-22 +0.00048. The numbers match t114's to the digit: the base's changes elsewhere do not reach sovereign defaults.

Under the fold rule as amended 20 November 2026: pooled Brier +0.00002, dcost +0.0019 and AUC +0.006 all gain on their point estimates, so t125 **passes by dominance**, its 2010-12 loss named. Every interval straddles zero; the gain is the smallest the rule admits. Adoption is the user's.

## Banking on its banks' health and the commodity bust: t126 (bnm-ris)

Written 21 November 2026, before any run, on the base of record t125-base (banking unchanged since t119-base: pooled AUC 0.550, within-year 0.575, level r -0.03), at the user's request. Informed by t120 and t121 (bd bnm-1dw, bnm-ris): banking's 2012-18 onsets were in countries the literature's inputs (debt service, house prices, the short rate) do not reach, and every one of them sat at p near 0.03 (Kazakhstan, Moldova, Ukraine 2012; Azerbaijan, Equatorial Guinea, Chad 2013; Angola, Tajikistan, São Tomé 2014; Congo, Ghana 2015; Lebanon 2017). Looked at before writing this, without fitting: of those thirteen, WDI's NPL ratio was published by the December before onset for seven, high (13-21%) for Kazakhstan, Moldova, Ukraine and Ghana, low for Tajikistan, Congo and Lebanon; for the other six it came out two to four years late (Angola's 2012 NPLs in February 2016). The 2014-16 onsets in exporters followed the oil and commodity fall (bnm-g5t.29), which the country's commodity terms of trade carry monthly.

- New table data/derived/banking-series.tsv (scripts/banking-series.py, its tests): WDI's bank NPLs to gross loans, capital to assets and liquid reserves to assets (World Bank API, data/raw/slow/worldbank-banks), each country's year available at the end of the month of the first WDI edition holding it (WDI Database Archives, data/raw/wdi-archives-banks; median 9 months after the year, 90th percentile 21; a year no edition held within four years dated four years on).
- `banking_crisis@banks` (bnm.kind-theory), added to --theory-offset's own four inputs: NPLs, their 12-month change, capital, liquidity, commodity terms of trade over 12 and 24 months, reserves' 12-month change, the currency's 12-month change, WDI private credit's 36-month change. 13 columns.
- t121's treatment: unshaped, a missing input read as the mean (no missing flags, so no data does not read as safe), every slope's prior on its input's own scale (`--raw-prior banking_crisis`).

Run t126: t125-base's command with `--out t126 --kind-theory sovereign_default,inflation_crisis@monthly,currency_crisis,coup,fiscal_consolidation,banking_crisis@banks --raw-prior banking_crisis`. The other twelve kinds must reproduce t125-base byte for byte. Rule: against t125-base, the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it level r, within-year AUC, wave-year Brier and the thirteen onsets above at their origins. Adoption is the user's. No changes after the result.

### Results (21 November 2026)

Suite green (1639 tests; scripts/banking-series-test.py OK). The other twelve kinds reproduce t125-base byte for byte. **Fail**, by the folds and by dominance.

| | t126 against t125-base |
|---|---|
| pooled Brier gain [95%] | -0.00131 [-0.00245, -0.00042], 82 onsets, LOSS |
| folds | -0.00072 (2003-06), -0.00171 (2007-09, LOSS), -0.00126 (2010-12), -0.00183 (2013-19, LOSS), -0.00056 (2020-22, no onsets) |
| alerts dcost at 4:1 | -0.0059 [-0.0121, -0.0016], LOSS |
| AUC pooled / within-year | 0.550 -> 0.378 / 0.575 -> 0.469 |
| level r | -0.03 -> -0.37 |
| wave Brier 2013-15 / 2019-22 | -0.00102 / -0.00067 |

The thirteen onsets at their origins (t125-base -> t126): Kazakhstan 2012 0.038 -> 0.087, Ukraine 2012 0.038 -> 0.051, Azerbaijan 2013 0.035 -> 0.049, Ghana 2015 0.035 -> 0.064, Lebanon 2017 0.033 -> 0.037 rise; Moldova 2012 -> 0.021, Equatorial Guinea 2013 -> 0.004, Chad 2013 -> 0.027, Angola 2014 -> 0.026, São Tomé 2014 -> 0.031, Tajikistan 2014 -> 0.016, Congo 2015 -> 0.005 fall (Guinea-Bissau 2012 not at risk in this read). The four with high NPLs in time rise, Moldova excepted; the oil exporters (Equatorial Guinea, Congo, Angola, Chad) fall, the commodity bust read the wrong way. The ranking goes below chance because the highest p fall on countries already in or just past a crisis: 2010 Denmark 0.42, Ireland 0.22, Sweden 0.19, Spain 0.15; 2016 Cyprus 0.48, Greece 0.41, Ukraine 0.41. High NPLs follow a crisis, and the banking catalogue has no durations (bd bnm-suj: at-risk drops only the onset quarter), so years inside a crisis are rows at risk without an onset, and the inputs that mark a crisis under way score as false alarms. Not looked at further; no changes after the result.

## Banking crises busy to their end: t127 (bnm-suj)

Written 21 November 2026, before any run, on t125-base, at the user's request after t126. events.tsv keeps only a banking crisis's onset, so the catalogue's :busy held the onset quarter and the years inside a crisis stayed rows at risk, learned and scored as non-onsets (162 of 2558 year rows 2003-22, bd bnm-suj). t126 showed the cost: its highest forecasts fell on countries inside or just past a crisis (Denmark 2010, Cyprus, Greece, Ukraine 2016). This changes the target, not the model.

- data/derived/banking-spans.tsv (scripts/banking-spans.py, its tests): the 174 crises the catalogue's onsets come from, by slow-normalize.py's rules, start to end: the ESRB's systemic, not exogenous crises to their end of crisis management (else back to normal, else the start month); Laeven-Valencia's, borderline out and out where the ESRB dates one within two years, January of the start year to December of the end year.
- `--banking-spans true` (bnm.lattice-banking/with-spans): every month of a span busy, so a year node whose origin falls in a crisis, or within a year of its last month, is not at risk.

Run t127: t125-base's command with `--out t127 --banking-spans true`. The other twelve kinds must reproduce t125-base byte for byte. Scored on t127's rows and outcomes, the bench read on the same rows (bnm.links and bnm.alerts pair so already; AUC and level r by `kinds_level.py --on t127`, added for this). Rule: against t125-base, the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r and wave-year Brier. Adoption is the user's: it changes what banking forecasts mean (a new crisis, not one under way). No changes after the result.

### The first run was void (21 November 2026)

It reproduced t125-base byte for byte, banking included (2558 rows both). The flag reached only world-run's run-catalogues, and banking's lattice never reads that: bnm.lattice-banking/build makes its own catalogue from the JST rows. Fixed with tests (lb/run-catalogue applies the spans inside build; world-run/spec-opts, the options map pulled out of -main, carries :banking-spans to build-specs). Banking's own catalogue now holds 195 busy country-years 2003-22, against 42. The design above is unchanged; t127 reruns under it.

### Results (21 November 2026)

Rerun with the fix, 41 min; the other twelve kinds reproduce t125-base byte for byte. Banking's rows fall from 2558 to 2405 and its onsets from 82 to 81 (one onset fell inside an earlier crisis's span).

| fold | Brier gain [95%] | log gain [95%] | onsets |
|---|---|---|---|
| 2003-2006 | +0.00017 [-0.00039 +0.00097] | +0.00126 [-0.00375 +0.00879] | 29 |
| 2007-2009 | -0.00004 [-0.00101 +0.00090] | +0.00057 [-0.00956 +0.01111] | 24 |
| 2010-2012 | -0.00066 [-0.00107 -0.00004] | -0.00841 [-0.01335 -0.00072] | 6, LOSS |
| 2013-2019 | -0.00006 [-0.00018 +0.00011] | -0.00053 [-0.00202 +0.00192] | 22 |
| 2020-2022 | -0.00015 [-0.00021 -0.00009] | -0.00192 [-0.00252 -0.00122] | 0, loss (thin, no veto) |
| pooled | -0.00011 [-0.00034 +0.00012] | -0.00132 [-0.00387 +0.00138] | 81 |

- Alerts at 4:1: no alerts in either run (cost 0.135 both, dcost +0.0000); the two missed episodes, 2006 and 2007, stay missed (mean p 0.049 and 0.032).
- On t127's rows: pooled AUC 0.535 against t125-base's 0.550, within-year 0.546 against 0.579, level r +0.01 against -0.02. Wave-year Brier: 2013-15 +0.00008 (18 onsets), 2019-22 -0.00014.

Verdict: fail. The 2010-12 fold (6 onsets) loses, and dominance does not hold: pooled Brier and AUC both lose on their points and the alert cost is unchanged. Taking the mid-crisis years out of the target does not lift banking's ranking on its own: the rows left out were not where t125-base's forecasts went wrong. t125-base stays the base; the flag stays, off by default, for a theory run on the spanned target.

## Banking's commodity boom and bust, on the spanned target: t128 (bnm-g5t.29, bnm-ris, bnm-suj)

Written 21 November 2026, before any run, on t125-base, at the user's request after t127 ("2 then 1": the commodity sign first, then t126's theory on the spanned target). Looked at before writing this, without fitting: the commodity terms of trade (IMF PCTOT, weighted by net exports to GDP) carry each country's own sign already (exporters fall 12-25 points Dec 2013 to Dec 2014, importers barely move), so no code read it backwards. t126's single 12- and 24-month change fitted a rise as the risk; most of the 2012-14 exporter onsets came before the oil fall (Angola 2014's origin, Dec 2013, at +3; Azerbaijan, Chad, Equatorial Guinea 2013 near -1), and Congo 2015, the one after it, fell to p 0.005. One symmetric slope cannot hold a boom that builds risk and a bust that sets it off.

- `[:drawdown n]` (bnm.stocks/drawdown, a read in bnm.signals): the highest value in the n months up to the latest known one minus the latest, 0 at or above it.
- `banking_crisis@boom-bust` (bnm.kind-theory): t126's thirteen columns with the two changes replaced by the boom, the 36-month change read a year before the origin, and the bust, the drawdown from the 24 months' peak. As read at December origins (log points): Congo boom 11, bust 11 at 2014, -7 and 36 at 2015; Angola 8, 8 and -5, 28; Ghana and the US near 0 throughout.

Run t128: t125-base's command with `--out t128 --kind-theory sovereign_default,inflation_crisis@monthly,currency_crisis,coup,fiscal_consolidation,banking_crisis@boom-bust --raw-prior banking_crisis --banking-spans true` (t121's treatment, as t126). The other twelve kinds must reproduce t125-base byte for byte. Scored on t128's rows (the spanned target). Rule: against t125-base, the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC by `kinds_level.py --on t128`); beside it t128 against t127 (the same rows, so the theory's own worth), within-year AUC, level r, wave-year Brier and t126's thirteen onsets at their origins. Adoption is the user's. No changes after the result.

### Results (21 November 2026)

Suite green (1645 tests). 46 min; the other twelve kinds reproduce t125-base byte for byte. Banking on t128's rows: 2405, 81 onsets. **Fail**, by the folds and by dominance, against t125-base and against t127.

| | against t125-base | against t127 (same rows) |
|---|---|---|
| pooled Brier gain [95%] | -0.00168 [-0.00346, -0.00026], LOSS | -0.00157 [-0.00341, -0.00011], LOSS |
| folds | -0.00102 (2003-06), -0.00202 (2007-09, LOSS), +0.00013 (2010-12), -0.00129 (2013-19), -0.00473 (2020-22, no onsets) | -0.00119, -0.00198, +0.00079, -0.00122, -0.00459 |
| alerts dcost at 4:1 | -0.0079 [-0.0144, -0.0030], LOSS (false alarms 0.8%, no hits) | same |
| AUC pooled / within-year, level r | 0.550 / 0.579, -0.02 -> 0.412 / 0.461, -0.53 | 0.535 / 0.546, +0.01 -> same |
| wave Brier 2013-15 / 2019-22 | -0.00033 / -0.00433 | |

t126's onsets at their origins (t125-base -> t128): Kazakhstan 2012 0.034 -> 0.077, Ukraine 2012 0.034 -> 0.075, Ghana 2015 0.032 -> 0.052, Azerbaijan 2013 0.038 -> 0.050, São Tomé 2014 0.035 -> 0.041, Angola 2014 0.035 -> 0.039, Moldova 2012 0.034 -> 0.038 rise; Lebanon 2017 0.033 -> 0.030, Chad 2013 0.038 -> 0.027, Congo 2015 0.032 -> 0.023, Equatorial Guinea 2013 0.038 -> 0.021, Tajikistan 2014 0.035 -> 0.014 fall. Against t126 the oil exporters fall less (Congo 0.005 -> 0.023, Equatorial Guinea 0.004 -> 0.021), but still below the base. The highest forecasts are no longer inside crises but just after them, or in the 2020-22 bust years with no onsets: Equatorial Guinea 2021-22 0.78 and 0.75, Ukraine 2020 0.43, Cyprus 2018 0.42, Greece 2020 0.37, Ireland 2015 0.22. The spans end with crisis management, but NPLs stay high for years after, and are published two to four years late, so the bank-health inputs mark a crisis's aftermath as risk. That, not the commodity sign, is what puts t126 and t128 below chance. Not looked at further; no changes after the result. t125-base stays the base.

## Banking's aftermath not read as risk: t129 (bnm-ris, bnm-g5t.29)

Written 21 November 2026, before any run, on t125-base, at the user's request after t128 ("account for the fact that there is aftermath which shouldn't be counted as risk"). t128's highest forecasts fell just after crises (Equatorial Guinea 2021-22, Ukraine 2020, Cyprus 2018, Greece 2020, Ireland 2015): NPLs stay high for years after one and are published two to four years late, so the bank-health inputs read the aftermath as risk.

- `banking_crisis@aftermath` (bnm.kind-theory/aftermath-decls): t128's `@boom-bust` columns with NPLs, their 12-month change, capital and liquidity read as 0 within eight years of the country's last onset in banking's catalogue, and a fourteenth column flagging those years, so the fit learns the aftermath's own level. Eight years is Reinhart and Rogoff's (2014) mean time to recover pre-crisis income across 100 systemic crises, chosen before any run; onsets only, which are known when they happen (the spans' ends are dated after the fact). Checked on the flag alone: on at Equatorial Guinea 2021, Ukraine 2020, Cyprus 2018, Ireland 2015, Sweden 2012; off at Greece 2020 (its catalogue onset is 2008), Kazakhstan 2012, Ghana 2015.

Run t129: t128's command with `--out t129` and `banking_crisis@aftermath` in place of `@boom-bust`. The other twelve kinds must reproduce t125-base byte for byte. Rule: against t125-base, the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC by `kinds_level.py --on t129`); beside it t129 against t128 (the same rows, the aftermath's own worth), within-year AUC, level r, wave-year Brier, t126's onsets at their origins and the highest forecasts. Adoption is the user's. No changes after the result.

### Results (21 November 2026)

Suite green (1646 tests). 45 min; the other twelve kinds reproduce t125-base byte for byte. **Fail** against t125-base, by the folds and by dominance; against t128 (the same rows) it passes the fold rule but not dominance.

| | against t125-base | against t128 (same rows) |
|---|---|---|
| pooled Brier gain [95%] | -0.00152 [-0.00260, -0.00055], LOSS | +0.00016 [-0.00095, +0.00217] |
| folds | -0.00094, -0.00211, +0.00006, -0.00266 (2013-19, LOSS), -0.00067 (2020-22, no onsets) | +0.00008, -0.00009, -0.00007, -0.00137, +0.00406 |
| alerts dcost at 4:1 | -0.0054 [-0.0116, -0.0008], LOSS | +0.0025 [-0.0017, +0.0083] |
| AUC pooled / within-year, level r | 0.550 / 0.579, -0.02 -> 0.394 / 0.504, -0.38 | 0.412 / 0.461, -0.53 -> same |
| wave Brier 2013-15 / 2019-22 | -0.00302 / -0.00075 | |

The aftermath gate takes back t128's 2020-22 false alarms (+0.00406 there) and lifts within-year AUC, but pooled AUC falls further and the 2013-19 fold loses to the base. The bank-health and commodity theory still ranks worse than t125-base's. t125-base stays the base. Not looked at further; no changes after the result.

## Rank 0 of the aftermath plan: risk by years since the last onset (21 November 2026)

No model change; reports/Crisis aftermath and trend reversal.md, at the user's request to implement its plan. docs/studies/aftermath_strata.py (its tests) buckets t125-base's year country rows, December origins 2003-2022, by whole years since the kind's last catalogue onset (world-run's run-catalogues under --at-risk catalogue; banking's lb/catalogue), with each bucket's mean p against its onset rate.

| kind | 0-1 yr p / rate | 2-4 | 5-8 | 9+ | never |
|---|---|---|---|---|---|
| banking | 0.043 / 0.023 | 0.047 / 0.022 | 0.038 / 0.021 | 0.036 / 0.029 | 0.037 / **0.095** |
| conflict onset | 0.253 / **0.352** | 0.240 / 0.267 | 0.165 / 0.225 | 0.059 / 0.049 | 0.036 / 0.007 |
| coup | 0.153 / **0.241** | 0.128 / 0.120 | 0.117 / 0.059 | 0.057 / 0.045 | 0.019 / 0.017 |
| currency | (none) | 0.094 / **0.188** | 0.077 / 0.086 | 0.060 / 0.037 | 0.037 / 0.008 |
| fiscal consolidation | **0.254** / 0.130 | 0.285 / 0.327 | 0.274 / 0.311 | 0.255 / 0.254 | 0.281 / 0.262 |
| food price shock | 0.284 / 0.256 | 0.258 / 0.209 | 0.131 / 0.115 | 0.143 / 0.236 | **0.250** / 0.130 |
| growth collapse | (none) | 0.100 / 0.068 | 0.095 / 0.057 | 0.092 / **0.140** | 0.090 / 0.085 |
| inflation crisis | 0.008 / **0.100** | 0.007 / **0.152** | 0.005 / 0.014 | 0.004 / 0.018 | 0.003 / 0.008 |
| market crash | 0.198 / 0.133 | 0.269 / 0.196 | 0.282 / 0.238 | **0.308** / 0.093 | (6 rows) |
| protest surge | 0.267 / 0.208 | 0.212 / 0.202 | 0.126 / 0.093 | 0.049 / 0.045 | 0.018 / 0.010 |
| sovereign default | **0.111** / 0.059 | 0.110 / 0.126 | 0.095 / 0.069 | 0.055 / 0.029 | 0.039 / 0.023 |
| violence surge | 0.207 / 0.208 | 0.177 / 0.160 | 0.132 / 0.131 | 0.075 / 0.062 | 0.052 / 0.018 |
| war onset | 0.210 / 0.222 | 0.180 / 0.130 | 0.127 / 0.121 | 0.031 / 0.023 | 0.019 / 0.005 |

Rows per bucket run from 10 (inflation 0-1) to 2417; read shapes, not points. Two directions, as the report expected: recurrence the base under-forecasts just after an onset (conflict, coups and currency crises at 2-4 years about double the forecast, inflation crises ten to twenty times), and a refractory year it over-forecasts (fiscal consolidation and sovereign default in the year after one, banking across 0-8 years). Every political kind and currency crises over-forecast countries that never had one; banking under-forecasts them by more than half (0.037 against 0.095): banking's first crises are its misses. One mechanism with a learned sign fits both directions, the report's rank 3, own-kind onset kernels; the bank-health gate (t129) addressed only banking's refractory side.

## What past onsets do to the next, learned for every kind: t130 (rank 3 of the aftermath plan)

Written 21 November 2026, before any run, on t125-base, at the user's request to implement reports/Crisis aftermath and trend reversal.md ("we use priors to start, but patterns are identified through learning"). Rank 0 above found both directions in the base: recurrence under-forecast just after an onset (conflict, coups, currency and inflation crises) and a refractory year over-forecast (fiscal consolidations, defaults, banking). The report's rank 3, signed onset kernels, is the one mechanism that holds both, and it applies to every kind alike; it goes first. Ranks 1-2 (level x decay on each kind's stock inputs) need each kind's theory columns and follow.

- bnm.aftermath: four columns per kind, each summed over the country's onsets at or before the origin, as a Hawkes process sums them: its own onsets halving each year (fast) and every four (slow), a flag for any own onset in the catalogue, and the other twelve kinds' onsets halving each year. Each slope's prior centred on zero on its column's own scale (bnm.theory/fits :raw), refit at every origin on the rows known by then, as departures from the log odds the year node already has (its offset plus any :offset-add, bnm.theory/fits :base), added through :offset-add; a node with no year offset fits them alone and adds the slopes. Onsets only, known when they happen. On synthetic data the fast slope comes out positive for an exciting process and negative for an inhibiting one (test/bnm/aftermath_test.clj).
- `--aftermath all` (world-run), the last step of the spec pipeline, over every catalogue kind's onsets (run-catalogues).

Run t130: t125-base's command with `--out t130 --aftermath all`. Every kind changes. Rule, kind by kind against t125-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r and rank 0's table for t130 (mean p against rate by years since the last onset: the gaps should close). Adoption is the user's, kind by kind. No changes after the result.

### Results (21 November 2026)

Suite green (1648 tests). 43 min. Kind by kind against t125-base (pooled Brier gain [95%]; fold rule; pooled AUC; alert dcost at 4:1):

| kind | Brier gain | folds | AUC pooled (within) | dcost | verdict |
|---|---|---|---|---|---|
| conflict onset | +0.00017 [-0.00231, +0.00289] | no loss | 0.842 -> 0.852 (0.851 -> 0.863) | +0.0103 | **pass** |
| coup | +0.00044 [+0.00014, +0.00082] | no loss | 0.759 -> 0.772 (0.777 -> 0.779) | -0.0020 | **pass** |
| fiscal consolidation | +0.00235 [-0.00019, +0.00497] | no loss | 0.642 -> 0.660 (0.632 -> 0.644) | +0.0139 | **pass** |
| inflation crisis | +0.00074 [-0.00036, +0.00228] | 2007-09 loss, 3 onsets (thin) | 0.751 -> 0.853 (0.756 -> 0.860) | +0.0035 | **pass** |
| sovereign default | +0.00033 [-0.00021, +0.00088] | no loss | 0.595 -> 0.626 (0.677 -> 0.639) | -0.0016 | **pass** |
| war onset | +0.00024 [-0.00040, +0.00107] | no loss | 0.866 -> 0.858 (0.878 -> 0.868) | +0.0050 | **pass** |
| growth collapse | +0.00126 [-0.00057, +0.00311] | 2020-22 loss (10 onsets) | 0.634 -> 0.686 (0.609 -> 0.510) | -0.0119 | fail |
| currency crisis | -0.00023 [-0.00121, +0.00070] | 2007-09 loss | 0.774 -> 0.759 | -0.0019 | fail |
| banking | -0.00020 [-0.00075, +0.00022] | pooled loss | 0.550 -> 0.483 | +0.0012 | fail |
| violence surge | -0.00086 [-0.00303, +0.00165] | pooled loss | 0.719 -> 0.730 | -0.0065 | fail |
| protest surge | -0.00526 [-0.00866, -0.00252] | 2013-19 loss | 0.785 -> 0.817 | -0.0314 | fail |
| market crash | -0.01444 [-0.02229, -0.00645] | 2010-12, 2013-19 losses | 0.743 -> 0.694 | -0.1654 | fail |
| food price shock | -0.02041 [-0.03750, -0.00658] | 2007-09, 2010-12 (-0.098), 2013-19 losses | 0.638 -> 0.589 | -0.0501 | fail |

Rank 0's table on t130 (mean p against rate by years since the last onset) shows where the kernels worked and where they over-reached. Recurrence gaps close: conflict 0-1 years 0.253 -> 0.328 against 0.352, inflation 0-1 0.008 -> 0.046 against 0.100, the refractory year 0.254 -> 0.201 against 0.130 at fiscal consolidations and 0.111 -> 0.097 against 0.059 at defaults. Protest surges over-shoot in every band (2-4 years 0.355 against 0.202; 9+ 0.101 against 0.045), food price shocks after one (2-4 years 0.429 against 0.209), and market crashes 9+ stay far above (0.319 against 0.093). The failures are the kinds that come in global waves (food, crashes, protest in 2011 and 2019): a country's own past onset there is mostly the world's last wave, and the kernel reads it as the country's own pressure. The report said world factors belong in the background; these kinds need the kernels net of the world's onsets. Banking's first crises (never: rate 0.095) fall further (0.037 -> 0.020): the ever flag reads no past crisis as safety.

Six kinds pass, by the fold rule and by AUC at all but war onset (pooled AUC -0.008 there, Brier and alerts gain). The layer acts per kind through its own :offset-add, and with --without-relations each kind's forecasts read no other kind's, so adopting a subset (`--aftermath conflict_onset,coup,fiscal_consolidation,inflation_crisis,sovereign_default,war_onset`) should reproduce those kinds' t130 forecasts and leave the rest as t125-base; the adoption's rebuild checks that byte for byte. Adoption is the user's, kind by kind. No changes after the result.

## The kernels net of the world's onsets: t132 (aftermath plan, after t130)

Written 22 November 2026, before any run, on t131-base (the fourteenth note to L1: t130's kernels at six kinds), at the user's go. t130 failed at the kinds that come in global waves (food price shocks, market crashes, protest surges): rank 0's table showed them over-forecast in the years after an onset, because a country's own past onset there is mostly the world's last wave and the kernel read it as the country's own pressure. Banking's first crises fell further (0.037 -> 0.020 against a rate of 0.095): the ever flag read no onset in the catalogue as safety.

- bnm.aftermath/net-row: the same four-column layer with the own fast and slow kernels taken net of the mean of the spec's countries' own-kind kernels, that mean (fast) a column of its own, the other kinds' fast kernel kept, and no ever flag. Priors, fitting and :offset-add as t130's. On a toy catalogue a country with no onset sits below a wave it missed (test/bnm/aftermath_test.clj).
- `--aftermath-net kinds` (world-run), after `--aftermath`; a kind both name is refused. The six kinds on `--aftermath` are untouched.

Run t132: t131-base's command with `--out t132 --aftermath-net banking_crisis,currency_crisis,food_price_shock,growth_collapse,market_crash,protest_surge,violence_surge`, the seven kinds t130 failed. The other six should match t131-base byte for byte. Rule, kind by kind against t131-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r and rank 0's table for t132. Adoption is the user's, kind by kind. No changes after the result.

### Results (22 November 2026)

Suite green (1651 tests). 41 min. The six kinds on `--aftermath` match t131-base byte for byte. Kind by kind against t131-base (pooled Brier gain [95%]; fold rule; pooled AUC; alert dcost at 4:1):

| kind | Brier gain | folds | AUC pooled | dcost | verdict |
|---|---|---|---|---|---|
| banking | -0.00032 [-0.00078, +0.00004] | 2013-19 loss | 0.550 -> 0.454 | -0.0016 | fail |
| currency crisis | -0.00096 [-0.00223, +0.00013] | 2003-06, 2007-09 losses | 0.774 -> 0.767 | -0.0067 | fail |
| food price shock | -0.00564 [-0.01081, -0.00143] | 2010-12, 2020-22 losses | 0.638 -> 0.625 | -0.0024 | fail |
| growth collapse | -0.00331 [-0.01012, +0.00089] | 2020-22 loss | 0.634 -> 0.625 | -0.0255 | fail |
| market crash | -0.00244 [-0.01176, +0.00856] | 2020-22 loss | 0.743 -> 0.746 | -0.0602 | fail |
| protest surge | -0.00492 [-0.00829, -0.00243] | 2013-19 loss | 0.785 -> 0.815 | -0.0252 | fail |
| violence surge | -0.00069 [-0.00239, +0.00107] | pooled loss | 0.719 -> 0.733 | -0.0050 | fail |

All seven fail; every pooled Brier and every alert cost is worse. Food price shocks and market crashes lose less than at t130 (-0.0204 and -0.0144 there); protest about the same.

Rank 0's table shows why: the forecasts rise in every band, those with no onset included (protest never 0.018 -> 0.026 against 0.010, 9+ 0.049 -> 0.079 against 0.045; currency never 0.037 -> 0.046 against 0.008; growth every band up by about 0.01-0.02; banking 0-1 and 2-4 up). The layer adds the fitted slopes and drops the fitted intercept (as bnm.theory's :add mode does for its theory columns). That is harmless only where every column is zero for a country with no history; the world's column here is never zero, so a positive slope on it, fit together with a negative intercept, lifts every row once the intercept is dropped. t130's kernels are zero without history, but its protest and food rows also rose in every band, so the same drop may have cost the global-wave kinds there. The next candidate keeps the intercept (or centres the columns) for this layer; it changes the six adopted kinds too, so it is a candidate of its own. No changes after the result.

### Diagnosis after the result (22 November 2026)

At the user's request, after t132's result; t132's verdict and t130's stand. bnm.world-run/pipeline-specs (the spec pipeline taken out of -main, unchanged) builds one kind's spec without a run; docs/studies/aftermath/issued.clj refits the layer for every kind, both rows, as departures from the year forecasts t125-base issued (no layer), and scores them 2003-2022 out of sample.

Three findings:

1. **The dropped intercept lifts every row, at every kind.** Fit on the issued forecast, every kind's intercept is negative (-0.3 to -2.8) and a near-constant column takes the opposite sign: the ever flag in the kernel row (1 for nearly every country, the catalogues going back decades; protest -1.74 against +1.70, food -1.13 against +1.29, inflation -2.81 against +2.51) and the world's column in the net row. The pair cancel; drop the intercept and what is left is a lift. Slopes alone raise the mean forecast over the issued one at all thirteen kinds (protest 0.040 -> 0.098 against a rate of 0.030, defaults 0.052 -> 0.115 against 0.031, conflict 0.085 -> 0.127 against 0.082). The earlier note (the world column never zero) was half of it; the ever flag does the same in t130's row.
2. **Seven kinds have no year offset** (conflict onset, food price shock, growth collapse, market crash, protest surge, violence surge, war onset: no year-offset rows in their specs), so the layer fits the kernels alone against an intercept, not against what the year node says, and adds slopes that repeat the persistence the node's frailty and climatology already carry.
3. **Fit properly, the kernels add little.** With the intercept kept and the issued forecast as the base, the Brier gain over the issued forecast (kernel row; net row) is: fiscal consolidation +0.0028; -0.0018, defaults +0.0005; +0.0006, war +0.0004; +0.0004, inflation +0.0004; +0.0003, currency +0.0004; +0.0001, coup +0.0002; +0.0001, violence +0.0001; -0.0005, and losses at banking, conflict, growth, market crash, food (-0.0089; -0.0047) and protest (-0.0001; -0.0006). Whatever a country's own past onsets say about the next, the year node's forecast mostly already says it; netting out the world's wave does not rescue the global-wave kinds.

So t132 cannot pass by fixing the layer: its lift was the defect, and without the lift the wave kinds lose. t130's six passes may owe part of their gain to the same lift (inflation crises, issued at 0.0036 against a rate of 0.012, gain from any lift). This diagnosis is a proxy: the in-run year node learns on top of its offset, which the refit on issued forecasts does not reproduce.

## The kernels in the year node, from known onsets: t133 (aftermath plan, option 2)

Written 22 November 2026, before any run, at the user's request to move the kernels into the year node in a way that meets every defect the t132 diagnosis found. A fourth turned up while building it: **bnm.aftermath's kernel-row and net-row count an onset dated m from month m, not from m plus its catalogue's publication lag** (18 months at conflict onsets, fiscal consolidations, inflation crises, sovereign defaults and war onsets, 3 at coups, 12 at banking; bnm.lattice-banking/history and the coup theory's onset history respect it). The fast kernel, halving each year, is driven by exactly the onsets inside that lag, so t130's training rows and forecast inputs read onsets not yet published, and t131-base's six kinds carry the look-ahead. The base stays as the user decides; this run is on t125-base, the last base without it. A read-only audit of the other layers (same day) found the market-crash global layer (bnm.kind-theory/with-theory :add, active in the base) fits with no base and adds slopes without the intercept, on top of a year node that already reads the US credit spread, curve and VIX; that is a candidate of its own.

- bnm.aftermath/known-row: net-row's four columns (own fast and slow kernels net of the countries' mean, the world's fast mean, the other kinds' fast kernel) over the onsets known at the origin, each kind at its own lag.
- bnm.aftermath/with-gauges: the columns join the year node's gauges as a group of their own (:aftermath), standardized as the node's gauges are (bnm.signals/running-z on earlier origins), an aggregate reading its countries' mean. The node then fits them as it fits every gauge group: each averaged model with its own intercept (the dropped-intercept defect), against the node's own outcomes beside its history, others, world, frailty and climatology (the no-base and double-count defects), the averaging weighting the group by what it adds (the redundancy defect), from known onsets only (the look-ahead).
- `--aftermath-gauges all|kinds` (world-run).

Amended the same day, before t133 had run (a first start was stopped during the test suite, at the user's question whether the problems found should be fixed first): `--aftermath` and `--aftermath-net` are withdrawn (refused, bnm.world-run/withdrawn-check) and the base of record is t125-base again (the fifteenth note to L1). Two latent defects from the audit are fixed; neither is in t125-base's command: bloc theory now sums with an :offset-add already there instead of replacing it, and bnm.kind-theory/with-theory refuses :add with :shapes (so `--global-shapes` is refused). The market-crash global layer, in the base, is left for its own candidate (t134), so that t133's market-crash verdict reads one change.

Run t133: t125-base's command with `--out t133 --aftermath-gauges all`. Every kind changes. Rule, kind by kind against t125-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r and rank 0's table. Reported beside: each kind against t131-base. Adoption is the user's, kind by kind. No changes after the result.

### Results (22 November 2026)

Suite green (1651 tests), committed e7fa84d before the run. 57 min. Kind by kind against t125-base (pooled Brier gain [95%]; fold rule; pooled AUC; alert dcost at 4:1):

| kind | Brier gain | folds | AUC pooled | dcost | verdict |
|---|---|---|---|---|---|
| banking | -0.00000 | pooled loss (2020-22 thin) | 0.550 -> 0.550 | +0.0000 | fail (no change) |
| conflict onset | -0.00001 [-0.00038, +0.00028] | pooled loss | 0.842 -> 0.843 | -0.0018 | fail |
| coup | +0.00000 | pass | 0.759 -> 0.759 | +0.0000 | pass (no change) |
| currency crisis | -0.00006 [-0.00013, +0.00002] | 2007-09, 2010-12 losses | 0.774 -> 0.773 | -0.0006 | fail |
| fiscal consolidation | -0.00272 [-0.01059, +0.00365] | pooled loss | 0.642 -> 0.630 | -0.0146 | fail |
| food price shock | -0.00458 [-0.01080, +0.00020] | 2020-22 loss | 0.638 -> 0.606 | -0.0433 | fail |
| growth collapse | +0.00096 [-0.00001, +0.00235] | 2020-22 loss | 0.634 -> 0.643 | +0.0017 | pass by dominance |
| inflation crisis | -0.00000 | pooled loss | 0.751 -> 0.754 | +0.0000 | fail (no change) |
| market crash | -0.00626 [-0.01610, +0.00346] | pooled loss | 0.743 -> 0.709 | -0.0952 | fail |
| protest surge | +0.00000 | pass | 0.785 -> 0.785 | +0.0000 | pass (no change) |
| sovereign default | +0.00042 [-0.00002, +0.00092] | pass | 0.595 -> 0.604 | -0.0009 | pass |
| violence surge | +0.00002 [-0.00024, +0.00030] | pass | 0.719 -> 0.718 | -0.0006 | pass |
| war onset | -0.00004 [-0.00027, +0.00018] | pooled loss | 0.866 -> 0.870 | +0.0003 | fail |

Pooled over kinds the alert cost is worse (-0.0119 [-0.0213, -0.0029]), nearly all of it market crashes, food price shocks and fiscal consolidations. Five kinds pass: growth collapses by dominance (pooled Brier, alert cost and AUC all gain, the 2020-22 fold lost), sovereign defaults and violence surges on the fold rule, coups and protest surges with forecasts unchanged to five places. At banking, coups, inflation and protest the averaging gives the group no weight; the look-ahead-free kernels say nothing the node does not. Sovereign defaults gain on Brier and pooled AUC but lose within-year AUC (0.677 -> 0.668) and alert cost (no episode caught either way); violence surges' gains are within noise.

Rank 0's table: the in-node kernels do not lift the no-history rows (the t132 defect is gone; currency never 0.037 -> 0.037, protest never 0.018 -> 0.018). The losses come from the wave kinds: food price shocks fall in the 9+ band (0.143 -> 0.083 against a rate of 0.236) and fiscal consolidations rise in every band (0-1: 0.254 -> 0.289 against 0.130), so the kernels read a recent wave as a reason to expect less (food) or more (fiscal) than followed. Against t131-base, whose six passes owed their gains in part to the look-ahead, t133 gives back the AUC at inflation (0.853 -> 0.754), fiscal (0.660 -> 0.630), coups (0.772 -> 0.759) and defaults (0.626 -> 0.604): that much of t130's evidence came from onsets not yet published.

## The global drivers in the year node: t134 (bnm-ozw)

Written 22 November 2026, before any run, at the user's word after t133 was adopted. The t133 audit found the market-crash global layer (bnm.kind-theory/with-global-theory, `--global-theory market_crash`, in the base since t116) built as t130's withdrawn layer was: bnm.kind-theory/with-theory :add fits the twelve global inputs (six world drivers' 6-month changes and six channels times a country's exposure) beside the node, against the target alone, not against the node's forecast, and adds the slopes to the year log odds through :offset-add without the fitted intercept. So the layer's level is not the node's, and its BAA, VIX and dollar drivers repeat the year node's own world gauges (baa12, us-curve, vix12), which the node also fits. In t133 market crashes' forecasts sat above the rate in every band of rank 0's table (9+ years: 0.308 against 0.093; pooled mean 0.275 against 0.178), and t133's alert cost was worst there.

- bnm.year-gauges/with-group: a row of inputs joins the year node's gauges as a group of its own, standardized as the node's gauges are, a missing value reading 0, an aggregate reading its countries' mean (t133's bnm.aftermath/with-gauges, generalized; aftermath now calls it, unchanged in effect).
- `--global-gauges kinds` (world-run): the global layer's twelve inputs, read as `--global-theory` reads them (bnm.kind-theory/global, at their real lags), as the year gauge group :global. Refused beside `--global-theory` for the same kind, and outside the economic kinds. `--global-driver-precision` has no counterpart: the node's gauges take the node's priors.

Run t134: t133-base's command with `--out t134`, `--global-theory market_crash --global-driver-precision 10` taken out and `--global-gauges market_crash` put in. Only market crashes change; the other twelve kinds must match t133-base byte for byte (checked). Rule, market crashes against t133-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r and rank 0's table. Adoption is the user's. No changes after the result.

### Results (22 November 2026)

Suite green (1654 tests), committed c1f6d0f before the run. 43 min. The other twelve kinds match t133-base byte for byte (growth collapses included, so bnm.year-gauges changes nothing at the aftermath gauges). Market crashes against t133-base:

| measure | t133-base | t134 |
|---|---|---|
| pooled Brier gain (2003-2022) | | -0.00995 [-0.02969, +0.01075] |
| folds | | 2013-19 loss (-0.03435 [-0.05711, -0.01675], 28 onsets); 2007-09 -0.07219 |
| pooled AUC | 0.743 | 0.746 |
| within-year AUC | 0.543 | 0.490 |
| level r | +0.53 | +0.48 |
| alert cost (4:1) | 0.480 | 0.721; dcost -0.2406 [-0.4063, -0.1006] |
| false alarms in calm years | 55.3% (t133) | 76.1% |

Fail: a fold loss, and pooled Brier and the alert cost both worse. Rank 0's table: without the layer the forecasts rise in every band but the six never rows (0-1: 0.198 -> 0.220 against a rate of 0.133; 9+: 0.308 -> 0.333 against 0.093). So the layer was not what lifted market crashes above their rate: it pulled them down, and the node over-forecasts on its own. The t133 audit's reading (that the dropped intercept lifts every row) holds for uncentred columns; the global layer's columns are standardized per place (bnm.theory/place-z), so the dropped intercept costs little there, and its tighter driver priors (t124) do work the node's gauges, at the node's priors, do not. The layer stays in the base. The over-forecast at market crashes is the node's and is open.

### Diagnosis after t134: where market crashes' over-forecast comes from (22 November 2026)

At the user's request; no run, t133-base's forecasts only (docs/studies/market_crash/mc_years.py, mc_scales.py, mc_compose.py, mc_recal.py, each `python3 -I <script> t133-base market_crash`). t134's verdict stands.

1. **It is an era, not a band.** Year rows, mean p against the rate: 1960s-2000s the node is about calibrated (1980s 0.301 / 0.301, 1990s 0.295 / 0.273, 2000s 0.360 / 0.419); 2010s 0.209 / 0.086 and 2020s 0.264 / 0.064. 2003-09 0.378 / 0.400; 2010-22 0.231 / 0.082. Rank 0's 9+ band is mostly post-2010 rows, so it shows the era.
2. **Every scale shares it.** The year node puts about 95% of its weight on what the quarter nodes pass up (`up`); quarter-w2 on its global gauges. Composed over the year, quarter-lead's forecasts give 0.156 against an any-quarter onset rate of 0.063 in 2010-22 (0.418 against 0.296 in 2003-09). The year and quarter outcomes agree (11 of 558 rows differ), so the target is not the cause.
3. **Where the 2010-22 excess sits** (sum of p minus onsets): calm years 54% (p 0.169 against 0.045), the year after a crash wave 33% (origins 2010, 2011, 2020: p 0.365 against 0.112; December 2020 alone 0.554 against 0.081), the near-wave of 2018-19 13%.
4. **A faster level helps little and costs the wave.** Shifting each origin's log odds by the gap between the rate and the mean forecast over the trailing 10 years' rows already resolved (a proxy, not a run): pooled Brier 0.1315 -> 0.1258 (half the shift: 0.1266), alert cost 0.480 -> 0.490 (half: 0.464); 2010-22 gains, 2003-09 loses (0.1809 -> 0.1957), the calm 2003-05 having pulled the level down before 2007-08. The node's high level in calm years is partly the chance of a global wave, which 2010-22 drew little of.

So two parts. The larger, calm years' level, is mostly the price of waves the node cannot time; a faster level trades it against the next wave and would likely lose the 2007-09 fold. The smaller and more specific part is aftermath: right after a wave (2010, 2011, 2020) the world gauges (12-month changes in BAA, VIX and the curve) still read stress, and the node reads it as risk while most countries have just crashed and the next crash is rare. That is the aftermath plan's direction-of-change question (rank 4) applied to the world gauges.

## The world's stress by its direction: t135 (bnm-zkb)

Written 22 November 2026, before any run, at the user's word after the diagnosis above. A third of market crashes' 2010-22 over-forecast sits in the year after a wave (origins 2010, 2011, 2020): the year node's world gauges are 12-month changes (baa12, vix12) and the curve, which still read stress after the crash they announced has happened. The node cannot tell stress building from stress passing.

- bnm.named/direction: four world gauges from the series the leading gauges read (the US Baa-Treasury spread, the log VIX, each at its publication): how far each sits below its 12-month peak (bnm.stocks/drawdown: 0 at the peak, large once a spike has passed) and its 3-month change. Quotes stale after a quarter.
- `--direction-gauges kinds` (world-run): the four as the year gauge group :direction (bnm.year-gauges/with-group), only at kinds whose year node reads BAA and the VIX. Being one value for the world, they are standardized on their monthly history from the start, read once 20 months have a value (with-group's {:every 1 :min-periods 20}), not on the rows at year origins counted by value: a world column counted by rows was standardized against two or three origins (the bnm-11y problem). The node's existing groups are unchanged.
- At December 2020 the smoke spec reads vix12 +1.27 sd beside the VIX 2.73 sd below its peak; at December 2008 the VIX's 3-month change +2.33 and BAA's +5.

Run t135: t133-base's command with `--out t135 --direction-gauges market_crash`. Only market crashes change; the other twelve must match t133-base byte for byte (checked). Rule, market crashes against t133-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r, rank 0's table and the post-wave origins' mean p against their rate (docs/studies/market_crash/mc_years.py). Adoption is the user's. No changes after the result.

### Results (22 November 2026)

Suite green (1656 tests), committed 702624e before the run. 61 min. The other twelve kinds match t133-base byte for byte. Market crashes against t133-base: pooled Brier -0.00234 [-0.00595, +0.00075] (folds: 2003-06 +0.00168 [+0.00046, +0.00287], 2007-09 +0.00335, 2010-12 -0.00400, 2013-19 -0.00419, 2020-22 -0.00467, none flagged); pooled AUC 0.743 -> 0.743, within-year 0.543 -> 0.546, level r +0.53 -> +0.52; alert cost 0.480 -> 0.472 (dcost +0.0075 [-0.0272, +0.0482]). Fail: pooled Brier worse, so no dominance.

It does not do what it was for: the post-wave origins rise, not fall (2011 0.377 -> 0.399, 2020 0.554 -> 0.573; 2010-22 mean 0.231 -> 0.233 against 0.082). The year node gives the group no weight that matters: at 2011 and 2020 it puts 0.99 on `up`, what the quarter nodes pass up, as it did in t133-base (the diagnosis's point 2). The gauges move the year node's own models, which the averaging barely uses; the small changes come through those. The post-wave stress is read where the weight is, in the quarter nodes (quarter-w2's global gauges, about 0.9 of its weight), and a year gauge cannot reach it.

## The world's stress by its direction, at the quarter nodes: t136 (bnm-zkb)

Written 22 November 2026, before any run, at the user's word after t135. t135 put the direction gauges in the year node, which gives 0.99 of its weight to what the quarter nodes pass up; quarter-w2 gives about 0.9 of its weight to its :global group (world credit and the VIX among them), which reads stress after a wave as risk. So t136 puts the same four gauges (bnm.named/direction, standardized on their monthly history as in t135) in market crashes' quarter-lead and quarter-w2 nodes, as each node's gauge group :direction, and not in the year node.

- bnm.year-gauges/with-scale-group: with-group at any scale (with-group is it at :year, unchanged in effect).
- `--direction-at scales` (world-run): the nodes that read `--direction-gauges`, the year by default (t135's).
- Smoke spec: quarter-lead's groups gain :direction [20-23], quarter-w2's [18-21]; at December 2020 quarter-w2 reads BAA 1.57 and the VIX 2.73 sd below their peaks.

Run t136: t133-base's command with `--out t136 --direction-gauges market_crash --direction-at quarter-lead,quarter-w2`. Only market crashes change; the other twelve must match t133-base byte for byte (checked). Rule, market crashes against t133-base at the year nodes: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r, rank 0's table, the post-wave origins' mean p against their rate, and the quarter nodes' calibration by era (docs/studies/market_crash/mc_scales.py). Adoption is the user's. No changes after the result.

### Results (22 November 2026)

Suite green (1657 tests), committed 04fb931 before the run. 64 min. The other twelve kinds match t133-base byte for byte. Market crashes against t133-base at the year nodes:

| measure | t133-base | t136 |
|---|---|---|
| pooled Brier gain (2003-2022) | | +0.00565 [-0.00109, +0.01450] |
| folds | | 2003-06 -0.00192, 2007-09 +0.00145, 2010-12 +0.00054, 2013-19 +0.00431, 2020-22 +0.02596; no loss |
| pooled AUC | 0.743 | 0.743 |
| within-year AUC | 0.543 | 0.536 |
| level r | +0.53 | +0.57 |
| alert cost (4:1) | 0.480 | 0.492; dcost -0.0125 [-0.0458, +0.0365] |
| post-wave origins (p; rate) | 2011 0.377, 2020 0.554 | 2011 0.384, 2020 0.443 (0.029; 0.081) |
| 2010-22 mean p (rate 0.082) | 0.231 | 0.220 |

Pass on the fold rule. Every interval crosses zero; the alert cost is worse (hits 80.3%, false alarms in calm years 42.8%) and within-year AUC falls slightly, so the gain is in calibration, not in ranking or decisions. The quarter nodes are better calibrated after 2010 (quarter-w2's mean p over its rate 1.92 -> 1.47, quarter-lead's 1.22 -> 1.07; 2003-09 unchanged), and December 2020's forecast falls by a fifth, but 2011's does not move and the year node still over-forecasts by 2.7 times. Quarter-w2 shifts weight from :global to the all-inputs model, which holds the direction gauges (2011 :global 0.66, all 0.34; 2020 0.45 and 0.48); the :direction group alone takes almost none. 2018's near-wave falls too (0.484 -> 0.407 against 0.213).

## Legacy stocks read against time since the onset: t137 (aftermath plan, ranks 1-2)

Written 23 November 2026, before any run, at the user's word to take up the aftermath plan's ranks 1 and 2 after t136 was adopted. Rank 0's table showed two directions: recurrence the base under-forecasts just after an onset (inflation crises 10-20 times at 0-4 years, currency crises and coups about double at 2-4 years) and a refractory year it over-forecasts (fiscal consolidations and sovereign defaults the year after one). One cause the plan names: a legacy stock (debt, reserves, inflation, a military executive) that an onset leaves changed for years means something different just after an onset than in calm years, and a fixed slope reads it the same.

- bnm.kind-theory/decay-stocks, fixed before any run: sovereign defaults' external debt, reserves and inflation; currency crises' reserves, external debt and inflation; inflation crises' inflation; fiscal consolidations' government debt, external debt, spread and balance; coups' military executive and electoral democracy.
- with-theory :decay (rank 2, a non-proportional hazard): after a theory's inputs, d = 2^(-(t - m)/48) for the country's latest own-kind onset m known at t (m plus the catalogue's :known-lag, the look-ahead rule t133 fixed), 0 with none known; then each stock's standardized value times d. The theory, refit at every origin on the known rows, learns the aftermath's own level (d's slope, rank 1's main effect) and how each stock's slope changes after an onset (the interactions' slopes, signs the data's). The half-life of four years is fixed before any run so that d reads a quarter at eight years, the old gate's length; one decay, not a bank, to keep the columns few on a few dozen onsets per kind. It nests the gate's idea without its cliff: no stock is zeroed.
- `--theory-decay kinds` (world-run): the kinds whose theory reads it; only kinds with a theory in --kind-theory and declared stocks.
- Smoke spec: sovereign defaults read d 0.72, 0.51 and 0.25 at Argentina in December 2002, 2004 and 2012 (its 2001 and 2005 defaults); coups 0.78 at Thailand 2007 (its 2006 coup), its military executive times d 0.74; inflation crises 0 at Argentina before 2019, its catalogue's only onset.
- Not covered: banking (its base theory, --theory-offset, is built elsewhere and reads no bank-health stocks since t129 failed) and the eight kinds without a theory, whose stocks are year-node gauges; a later run if this one shows the idea works.

Run t137: t136-base's command with `--out t137 --theory-decay sovereign_default,currency_crisis,inflation_crisis,fiscal_consolidation,coup`. Only those five kinds change; the other eight must match t136-base byte for byte (checked). Rule, kind by kind against t136-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r and rank 0's table, read for the plan's test: does the post-onset stratum improve without loss where there was no recent onset? Adoption is the user's, kind by kind. No changes after the result.

### Results (23 November 2026)

Suite green (1661 tests), committed 0e90f30 before the run. 45 min. The eight other kinds match t136-base byte for byte. Kind by kind against t136-base (pooled Brier gain [95%]; folds; pooled AUC; within-year AUC; alert dcost at 4:1):

| kind | Brier gain | folds | AUC pooled | within | dcost | verdict |
|---|---|---|---|---|---|---|
| coup | +0.00053 [-0.00012, +0.00128] (log +0.00371 [+0.00072, +0.00817]) | pass | 0.759 -> 0.781 | 0.777 -> 0.789 | +0.0032 | pass (and all three gain) |
| currency crisis | +0.00011 [-0.00079, +0.00095] | pass | 0.774 -> 0.761 | 0.767 -> 0.748 | +0.0025 | pass |
| fiscal consolidation | -0.00092 [-0.00182, +0.00001] | pooled loss | 0.642 -> 0.635 | 0.632 -> 0.626 | -0.0115 | fail |
| inflation crisis | +0.00000 [-0.00012, +0.00013] (log +0.00095) | 2003-06 loss, 4 onsets, cannot veto | 0.751 -> 0.792 | 0.756 -> 0.828 | +0.0000 | pass |
| sovereign default | -0.00024 [-0.00093, +0.00048] | 2020-22 loss (-0.00270 [-0.00593, -0.00027]) | 0.595 -> 0.563 | 0.677 -> 0.611 | -0.0078 [-0.0148, -0.0019] | fail |

The plan's test, rank 0's table (post-onset bands improve, no loss where there was no recent onset): coups' 0-1 year forecast rises 0.153 -> 0.224 against a rate of 0.241, the 5-8 band falls toward its rate, never unchanged (0.019 / 0.017). Inflation crises' 0-1 and 2-4 bands rise about threefold (0.008 -> 0.028 against 0.100; 0.007 -> 0.021 against 0.152), 9+ and never fall slightly toward their rates; still far under, and no alert fires either way. Currency crises' 9+ and never bands fall toward their rates (0.060 -> 0.049 against 0.037; 0.037 -> 0.034 against 0.008), 2-4 unchanged, but ranking falls. Sovereign defaults go the wrong way: the refractory year rank 0 found gets worse (0-1: 0.111 -> 0.217 against 0.059), so the decay reads a default's aftermath as more risk, and the 2020-22 fold and the alert cost lose. Fiscal consolidations' 0-1 band barely moves (0.254 -> 0.260 against 0.130).

So the recurrence side of rank 0 is learned where it was large (coups, inflation crises); the refractory side is not (sovereign defaults, fiscal consolidations): a single decay, fit with the theory's other slopes, takes the recurrence sign.

### Diagnosis after t137: why currency crises' AUC fell (23 November 2026, bead bnm-7ny)

At the user's request; no run. t137's verdicts stand. docs/studies/currency/auc_change.py (`python3 -I ... <repo> <onsets.tsv> currency_crisis t136-base t137`) and docs/studies/currency/slopes.clj.

1. **The loss is in long-quiet countries' crises.** Splitting the AUC change by years since the last currency crisis: the onset rows 9+ years after their last crisis account for -0.0178 of the -0.0133 change (each of the two decompositions sums to the whole change; the others are small or positive). Their forecasts fall more than the quiet rows' in that band (×0.76 against ×0.82: 0.119 -> 0.090 against 0.058 -> 0.047), so a new crisis in a country long without one ranks lower.
2. **The stocks' own slopes barely move.** Averaged over the December origins 2003-2022, the theory's slopes on each input's z: external debt 0.907 -> 0.879, inflation 0.040 -> 0.030, reserves -0.080 -> -0.193, the rest within 0.1. So the decay did not take over the stocks' main effects.
3. **The reserves interaction is large and has the opposite sign.** Past the inputs: d +0.604, reserves × d **+2.030**, external debt × d +0.187, inflation × d +0.026. Fit on the post-onset rows (22 onsets at 2-4 years, 20 at 5-8), it says high reserves soon after a crisis go with more risk, against reserves' own negative slope. The four-year half-life carries it far past the episode: at 9 years d is still 0.21, at 12 years 0.125, so a long-quiet country with low reserves, the usual crisis profile, is pulled down by up to 0.4 per sd.

The likely cause, then, is the decay's long tail carrying an interaction learned on a few dozen post-onset rows into the years where the main effect should rule. Not checked row by row (the reserves z of the 9+ onset rows). Candidates for a registered run: a tighter prior on the interaction columns (bnm.theory/fits :penalties), or a shorter half-life or a cutoff for currency crises.

## The decay's interactions held tighter: t138 (bnm-7ny, aftermath plan ranks 1-2)

Written 23 November 2026, before any run, at the user's word after the currency diagnosis above. There t137's reserves × decay slope came out +2.03 against reserves' own -0.19, fit on a few dozen post-onset rows, and the four-year half-life carried it into countries nine and more years past their last crisis, ranking their next crisis lower. The plan's rank 2 asks for the interaction to be centred and shrunk.

- with-theory :decay :precision p: the stock × decay columns at p times the theory's default prior precision; the decay itself (the aftermath's level) and every input at the default. Without it nothing changes (t137-base's coups and inflation crises have no penalties).
- `--theory-decay-precision p` (world-run). p = 10, fixed before any run as t124's precision for the global layer's world drivers was: the interactions' prior sd falls from 1 to about 0.32 per sd of the stock.

Run t138: t137-base's command with `--out t138`, `--theory-decay sovereign_default,currency_crisis,inflation_crisis,fiscal_consolidation,coup` and `--theory-decay-precision 10`. Those five kinds change; the other eight must match t137-base byte for byte (checked). Rule, kind by kind against t137-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r and rank 0's table; and, for currency crises, sovereign defaults and fiscal consolidations, against t137 too (the precision's own effect), with docs/studies/currency/auc_change.py for currency crises' 9+ band. Coups and inflation crises (already t137's) are scored for whether the tighter prior costs them. Adoption is the user's, kind by kind. No changes after the result.

### Results (23 November 2026)

Suite green (1664 tests), committed ad5aa34 before the run. 40 min. The eight other kinds match t137-base byte for byte. The tighter prior barely moves anything:

| kind | against t137-base: Brier gain; verdict | against t137 (the precision's own effect) | AUC pooled / within (t137 -> t138) |
|---|---|---|---|
| coup | -0.00000; 2020-22 -0.00001 flagged LOSS; fail | the same rows: -0.00000 | 0.781 / 0.789 -> 0.781 / 0.789 |
| currency crisis | +0.00002 [-0.00078, +0.00076]; pass | -0.00009; 2003-06 LOSS (7 onsets) | 0.761 / 0.748 -> 0.761 / 0.751 |
| fiscal consolidation | -0.00080 [-0.00180, +0.00025]; fail | +0.00011; pass | 0.635 / 0.626 -> 0.636 / 0.626 |
| inflation crisis | -0.00000; fail (no gain) | -0.00000 | 0.792 / 0.828 -> 0.792 / 0.827 |
| sovereign default | -0.00024; 2020-22 LOSS; fail | +0.00000 | 0.563 / 0.611 -> 0.563 / 0.610 |

Currency crises' 9+ band still carries the AUC loss (onset rows -0.0175, as in t137). Refitting the currency theory with the precision (docs/studies/currency/slopes.clj t138): reserves × decay +2.03 -> +1.97, the other columns within 0.01. So the diagnosis's reading that the slope came from a few dozen post-onset rows was wrong: the theory is fit at each origin on every row known by then, back to the catalogue's start, with many post-onset rows, and a prior sd of 0.32 does not move a slope the data hold at 2. The reserves interaction is in the data (pre-2003), and whether it is what ranks the 9+ onsets lower is not shown; the four-year tail remains the candidate. Nothing to adopt: t138 changes the adopted kinds by nothing that matters and fixes none of the others.

### Diagnosis after t138: where currency crises' AUC goes (23 November 2026, bead bnm-7ny)

No run; t137's inputs refit. docs/studies/currency/decay_contrib.clj and offset_change.clj.

1. **The decay columns do not single out the long-quiet crises.** Over rows 9+ years past the last crisis, 2003-2022, the four decay columns add +0.038 to an onset row's log odds and +0.045 to a quiet row's: a gap of 0.007, a tenth of what the forecasts show (onset rows ×0.76 against quiet ×0.82, about 0.07 in log odds). The reserves interaction is not the cause; the earlier diagnosis's lead was wrong.
2. **The theory's own ranking barely changes.** Its offset's AUC over the same rows: 0.7643 without the decay columns, 0.7616 with (-0.003). The offset moves the 9+ band down as a whole (onset rows -0.170, quiet -0.150) and the other rows less (onset +0.098, quiet -0.038): the decay's main effect gives the years after a crisis their own level, so long-quiet countries fall against recently hit ones. Two thirds of the 2003-22 crises (67 of 117) are in long-quiet countries, so the shift ranks them below quiet rows elsewhere: right for calibration (9+ over-forecast 0.060 against 0.037 falls to 0.049), costly for ranking.
3. **The year node quadruples it.** The offset loses 0.003 of AUC, the issued forecast 0.013. The currency year node already reads time since the last onset (its history gauges: since-last, own10, own30), so the decay's level, put into the offset, is counted twice: the double-counting t132's diagnosis found for its fitted layer, here inside the theory.

Candidate for a registered run: the decay's interactions without its main effect (the node's history gauges keep the level), at currency crises and the kinds that failed; or the decay as year-node gauges beside the history group (t133's design), not in the theory.

## The decay's interactions without its level: t139 (bnm-7ny, aftermath plan ranks 1-2)

Written 23 November 2026, before any run, at the user's word after the second currency diagnosis. There the decay's main effect, put into the theory's offset, moved currency crises' long-quiet band down as a whole while the year node already reads time since the last onset through its history gauges (since-last, own10, own30): the level counted twice, the node turning the offset's -0.003 of AUC into -0.013.

- with-theory :decay :level false: no d column, only each stock times d, so the aftermath's level is left to the node's history gauges and the theory says only how a stock's slope changes after an onset (rank 2 proper).
- `--theory-decay-level true|false` (world-run), true by default (t137's), so t137-base is unchanged.

Run t139: t137-base's command with `--out t139`, `--theory-decay sovereign_default,currency_crisis,inflation_crisis,fiscal_consolidation,coup` and `--theory-decay-level false` (no `--theory-decay-precision`). Those five kinds change; the other eight must match t137-base byte for byte (checked). Rule, kind by kind against t137-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r and rank 0's table; for currency crises, sovereign defaults and fiscal consolidations also against t137 (the level's own effect), with docs/studies/currency/auc_change.py for currency crises' bands. Coups and inflation crises are scored for whether they keep t137's gains without the level. Adoption is the user's, kind by kind. No changes after the result.

### Results (23 November 2026)

Suite green (1666 tests), committed 49659e0 before the run. 42 min. The eight other kinds match t137-base byte for byte. Against t137-base (pooled Brier gain; verdict; pooled / within-year AUC, t137-base -> t139; alert dcost):

| kind | Brier gain | verdict | AUC | dcost |
|---|---|---|---|---|
| coup | -0.00056 [-0.00129, +0.00005] (log -0.00382 [-0.00778, -0.00091]) | fail | 0.781 / 0.789 -> 0.759 / 0.779 | -0.0049 |
| currency crisis | -0.00010 [-0.00076, +0.00054] | fail | 0.774 / 0.767 -> 0.758 / 0.747 | +0.0022 |
| fiscal consolidation | -0.00067; 2010-12 LOSS | fail | 0.642 / 0.632 -> 0.638 / 0.627 | -0.0031 |
| inflation crisis | +0.00001 [-0.00010, +0.00014] | pass | 0.792 / 0.828 -> 0.763 / 0.770 | +0.0000 |
| sovereign default | -0.00012 [-0.00051, +0.00011] | fail | 0.595 / 0.677 -> 0.569 / 0.658 | +0.0009 |

Against t137 (the level's own effect): currency crises -0.00021, 2003-06 LOSS (7 onsets); fiscal consolidations +0.00024, pass; sovereign defaults +0.00012, pass, alert cost +0.0087 [+0.0031, +0.0155].

Without the level, the gains t137 brought go: coups' 0-1 year forecast falls back 0.224 -> 0.156 against a rate of 0.241, inflation crises' 0-1 0.028 -> 0.006 against 0.100, and both lose most of t137's AUC. So at coups and inflation crises the decay's level was the useful part, not double counting. And currency crises still lose AUC without it (0.774 -> 0.758; the 9+ band's onset rows -0.0145): the second diagnosis's reading, that the level counted twice was the cause, is refuted too. What ranks currency crises in long-quiet countries lower under the decay is not found; the theory's offset barely changes its ranking (0.764 -> 0.762 in t137), so it lies in how the year node learns on the changed offset. t137-base stays the base. Nothing to adopt (inflation crises pass on Brier but lose AUC, 0.828 -> 0.770 within years).

### Diagnosis after t139: currency crises' year node (23 November 2026, bead bnm-7ny)

No run. The currency year node's averaging puts 0.92-1.00 of its weight on its contradiction group in both t137-base and t137 (weights.tsv, 2003-2018; regime takes 0.43-0.98 in 2018-22 in t137-base, 0.43 in 2022 in t137), so the choice of model does not change. The node adds +0.010 of AUC on top of the theory's offset in t137-base (offset 0.764, issued 0.774) and none in t137 (0.762, 0.761): the loss is in what the contradiction model makes of the changed offset. That group is built on the place's own state, which carries the offset, against its region's (bnm.lattice: the gap, its positive and negative parts accumulated at 0.7 and reset when an onset becomes known). One reading, that the decay raises a region through its recently hit members so that its long-quiet countries look below it before a regional wave, is not borne out at the offsets (docs/studies/currency/offset_change.clj, the country's offset minus any-of its region's): the 9+ band's onset rows' gap barely moves (-2.552 -> -2.567) while its quiet rows' falls (-2.936 -> -3.057), which should help their ranking, not hurt it. Three readings refuted (the reserves interaction, the level counted twice, the regional gap). The node's own states and its models' slopes are not written by a run, so going further needs the lattice to export them. Parked.

### Diagnosis, the year node row by row: the averaging, not a model (23 November 2026, bead bnm-7ny)

No run of the world. bnm.lattice now takes `:tap` (fn [row]), called with each issued row (inputs, mean offset, each model's log odds, the weights) and changing nothing (bnm.lattice-test/a-tap-sees-each-issued-row-and-changes-nothing). docs/studies/currency/node_tap.clj runs the currency kind alone on the base command, with and without the decay; its issued year forecasts match the world runs' forecasts.tsv exactly (3,400 rows, largest difference 0.0). docs/studies/currency/node_tap.py reads the rows.

Over the 3,149 country rows at December origins 2003-2022 (AUC; t137-base's currency, then t137's):

| | offset | contradiction model | regime model | mean weight on contradiction |
|---|---|---|---|---|
| t137-base | 0.764 | 0.760 | 0.793 | 0.77 |
| t137 | 0.762 | 0.766 | 0.791 | 0.94 |

**No model ranks worse; the averaging weights move.** The contradiction model ranks slightly better with the decay, the regime model the same, and the regime model ranks best throughout (2013-2022: 0.857 against 0.828 either way). In t137-base the averaging hands the year node to the regime model from 2018 (its weight 0.46 in 2018, 0.82 in 2019, 0.95-0.98 in 2020-22); in t137 it stays with the contradiction model (0.01, 0.04, 0.13, 0.29, 0.43). The weights follow each model's predictive log score, and the contradiction model, whose inputs are built on the place's own state and so carry the offset, scores better once the offset holds the decay, keeping its weight. Most of 2013-2022's onsets then go through the weaker ranker. The earlier readings (the reserves interaction, the level counted twice, the regional gap) were each about the offset or the contradiction inputs; the cause is a level above, in the evidence the averaging weighs.

So the decay is not wrong for currency crises; it delays the year node's move to the model that ranks their recent crises best. What would address it is the averaging's own behaviour (how fast weights move between models, or scoring on ranking as well), not the theory: a lattice question for every kind, not a fix to fold into currency crises' theory.

A proxy for the averaging's forgetting (docs/studies/currency/forget_sim.py on node_tap.clj's rows; two models, contradiction and regime; each December's weights the last ones to the power `forget` times each model's Bernoulli likelihood of the rows known since, from each run's own December 2003 weights). AUC of the weight-mixed forecast, 2003-2022, at forget 0.995 (the node's), 0.97, 0.9, 0.8, 0.6: t137-base's currency 0.789, 0.790, 0.790, 0.790, 0.787; t137's 0.767, 0.772, 0.779, 0.784, 0.787 (Brier 0.03488 -> 0.03460). With the decay the contradiction model enters 2003 at weight 1.00, and a 138-year memory (0.995 per year) takes decades to move off it. Read with care: the proxy tracks t137's weights but moves t137-base's to the regime model about five years before the node does (its evidence is not the node's joint predictive), and it is scored on the years a rate would be chosen on, so no rate is chosen from it. t63-issue-f tested a ten-year half-life lattice-wide and lost the 2013-19 fold.

## Currency crises' decay with a shorter memory in the averaging: t140 (bnm-7ny)

Written 23 November 2026, before any run, at the user's word after the year-node diagnosis above. With t137's decay the currency year node's averaging stays with its contradiction model (weight 1.00 entering 2003) while the regime model ranks recent crises best; at `:forget 0.995` per period the year node's memory is 138 years. A ten-year half-life (`:forget-half-life 10`, bnm-e1y: each node's forgetting 0.5^(per/120), 0.933 per year at the year node) is the value t63-issue-f fixed before its run from the length of crisis waves; it is not chosen from the proxy above, which was scored on the same years.

No new code: `--kind-set` merges a kind's map into its spec after `--set` (bnm.kind-set-test), and the lattice reads `:forget-half-life` from the spec (bnm-e1y's tests).

Run t140: t137-base's command with `--out t140`, `--theory-decay coup,inflation_crisis,currency_crisis` and `--kind-set '{"banking_crisis" {:frailty {:rhos [0.0]}} "currency_crisis" {:forget-half-life 10}}'`. Only currency crises change; the other twelve must match t137-base byte for byte (checked). Rule, currency crises against t137-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r, rank 0's table, the year node's weights by year, and against t137 (the memory's own effect on top of the decay). Adoption is the user's. No changes after the result.

### Results (23 November 2026)

40 min. The other twelve kinds match t137-base byte for byte. Currency crises against t137-base: pooled Brier +0.00010 [-0.00054, +0.00083] (log +0.00194 [-0.00134, +0.00511]); folds 2003-06 +0.00048, 2007-09 +0.00078, 2010-12 +0.00128, 2013-19 -0.00032, 2020-22 -0.00136, none flagged; **pass** on the fold rule. Pooled AUC 0.774 -> 0.771, within-year 0.767 -> 0.756, level r +0.10 -> +0.12; alert cost 0.149 -> 0.145, dcost +0.0038 [-0.0073, +0.0150]. Against t137 (the memory's own effect on the decay): pooled Brier -0.00001, 2007-09 LOSS (-0.00030 [-0.00058, -0.00005], 16 onsets); pooled AUC 0.761 -> 0.771, within 0.748 -> 0.756.

The mechanism holds: with the shorter memory the averaging moves to the regime model again (its weight 0.04 in 2013, 0.12 in 2016, 0.73 in 2018, 0.63-0.89 in 2019-22, against t137's 0.00-0.43 and t137-base's 0.46-0.98 from 2018), and most of the AUC t137 lost comes back (pooled -0.013 -> -0.003, within-year -0.019 -> -0.011 against t137-base). Rank 0's table: the 2-4 year band rises toward its rate (0.094 -> 0.105 against 0.188), 9+ and never fall toward theirs (0.060 -> 0.051 against 0.037; 0.037 -> 0.033 against 0.008). Within-year ranking stays below t137-base.

## What an onset leaves behind, at the kinds without a theory: t141 (aftermath plan ranks 1-2)

Written 23 November 2026, before any run, at the user's request to set out a theory first and then extend the decay. The theory is docs/AFTERMATH-STOCKS.md, written and fixed before this registration: per kind the stocks an onset leaves changed, the mechanism (recurrence or refractory), the expected sign, rank 0's evidence; market crashes left out.

- bnm.world-run/year-decay-stocks and year-decay-layout: the document's table, by year gauge name (political kinds) or stretch and stabilizer (banking).
- with-year-decay: the year gauge group :decay (bnm.year-gauges/with-group), d = 2^(-(t - m)/48) from the latest own-kind onset known at t (onset-decay, the catalogue's lag) and each stock's gauge, as the node reads it, times d; d itself first except at growth collapses and banking, whose nodes read their own onsets decaying already.
- `--year-decay kinds` (world-run).
- Smoke spec: Syria's conflict-onset decay columns at 2014 read d 3.6 sd (standardized) with physical integrity -5, repression +5, soldiers 3.4; Spain's banking columns at 2012 its credit, mortgage, house-price and debt overhang (2.7, 1.9, 1.1, 1.6) and loans to deposits 5; Iceland's near 0 (no Macrohistory stretches).

Run t141: t140-base's command with `--out t141 --year-decay banking_crisis,conflict_onset,war_onset,violence_surge,protest_surge,food_price_shock,growth_collapse`. Those seven change; the other six must match t140-base byte for byte (checked). Rule, kind by kind against t140-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r, rank 0's table against the document's expectation, and the year node's weight on :decay. Where a kind passes, its decay slopes' signs are read from the node (bnm.lattice :tap) against the document before adoption. Adoption is the user's, kind by kind. No changes after the result.

### Results (23 November 2026)

Suite green (1670 tests), committed 12aba12 before the run. 40 min. The six other kinds match t140-base byte for byte. Kind by kind against t140-base (pooled Brier gain; verdict; pooled / within-year AUC; alert dcost; the year node's weight on :decay at 2005, 2010, 2015, 2020):

| kind | Brier gain | verdict | AUC | dcost | weight on :decay |
|---|---|---|---|---|---|
| banking | -0.00001 [-0.00003, -0.00000] LOSS | fail | 0.550 / 0.575 -> 0.548 / 0.577 | +0.0000 | 0.01, 0.00, 0.00, 0.00 |
| conflict onset | -0.00004 [-0.00050, +0.00032] | fail | 0.842 / 0.851 -> 0.841 / 0.853 | -0.0006 | 0 throughout |
| food price shock | -0.00152 [-0.00454, +0.00075] | fail | 0.638 / 0.589 -> 0.634 / 0.597 | -0.0148 | 0 throughout |
| growth collapse | +0.00008; 2003-06, 2020-22 LOSS | fail | 0.643 / 0.609 -> 0.642 / 0.609 | +0.0021 | 0 throughout |
| protest surge | +0.00000 (unchanged) | pass, nothing moved | 0.785 / 0.828 -> 0.785 / 0.826 | +0.0000 | 0 throughout |
| violence surge | -0.00039 [-0.00180, +0.00086] | fail | 0.719 / 0.734 -> 0.723 / 0.720 | -0.0074 | 0.99, 0.00, 0.00, 0.00 |
| war onset | -0.00001 | fail | 0.866 / 0.878 -> 0.865 / 0.877 | -0.0024 | 0 throughout |

**The theory was not tested: the averaging gave the :decay group no weight** at any kind after 2005. What moved came through the all-inputs model, which reads every gauge and is shrunk where they are not core. The year nodes are carried by models built on flows (up, contradiction) and gauge groups that do not see the new columns: the lesson of t135 (a year gauge cannot reach a node that weights other models), now at seven kinds. t137's decay worked because it went into the theory's offset, which every model reads. Rank 0 moves little; food price shocks' 9+ band moves away from its rate (0.143 -> 0.117 against 0.236), its 2-4 and 5-8 bands toward theirs. Nothing to adopt. A test of the theory needs the columns where every model reads them: the lattice's `:core` (gauges read by every model, unshrunk in the all-inputs model).

## The decay read by every model: t142 (aftermath plan ranks 1-2, docs/AFTERMATH-STOCKS.md)

Written 24 November 2026, before any run, at the user's word after t141, whose :decay group the year nodes' averaging gave no weight. The theory and its stocks are unchanged (docs/AFTERMATH-STOCKS.md); only where the columns sit changes.

- with-year-decay `core`: the :decay columns also in the year node's `:core` (bnm.lattice: gauges every model reads beside its intercept, unshrunk in the all-inputs model), so the flow models that carry the year nodes (up, contradiction) read them, as every model reads a theory's offset in t137.
- `--year-decay-core true` (world-run), false by default (t141's).

Run t142: t140-base's command with `--out t142 --year-decay banking_crisis,conflict_onset,war_onset,violence_surge,protest_surge,food_price_shock,growth_collapse --year-decay-core true`. Those seven change; the other six must match t140-base byte for byte (checked). Rule, kind by kind against t140-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r, rank 0's table against the document's expectation, and the year node's weights. Where a kind passes, its decay slopes' signs are read from the node (bnm.lattice :tap) against the document before adoption. Adoption is the user's, kind by kind. No changes after the result.

### Results (24 November 2026)

Suite green (1671 tests), committed cb766ec before the run. 40 min. The six other kinds match t140-base byte for byte. In the core the columns reach every model and the forecasts move, mostly for the worse. Kind by kind against t140-base (pooled Brier gain; verdict; pooled / within-year AUC; alert dcost):

| kind | Brier gain | verdict | AUC | dcost |
|---|---|---|---|---|
| banking | -0.00003 [-0.00027, +0.00018] | fail | 0.550 / 0.575 -> 0.551 / 0.547 | +0.0008 |
| conflict onset | -0.00064 [-0.00255, +0.00106] | fail | 0.842 / 0.851 -> 0.848 / 0.865 | -0.0139 |
| food price shock | -0.01566 [-0.03271, -0.00323] LOSS; 2010-12 LOSS | fail | 0.638 / 0.589 -> 0.624 / 0.578 | -0.0278 |
| growth collapse | -0.00031; 2007-09, 2020-22 LOSS | fail | 0.643 / 0.609 -> 0.633 / 0.569 | -0.0003 |
| protest surge | -0.00177 [-0.00342, -0.00010] LOSS; 2013-19 LOSS | fail | 0.785 / 0.828 -> 0.756 / 0.834 | -0.0240 LOSS |
| violence surge | -0.00070 [-0.00231, +0.00087] | fail | 0.719 / 0.734 -> 0.706 / 0.725 | -0.0035 |
| war onset | +0.00064 [-0.00014, +0.00156] | pass | 0.866 / 0.878 -> 0.849 / 0.860 | +0.0106 [+0.0000, +0.0259] |

Pooled over kinds the alert cost loses (-0.0045 [-0.0087, -0.0007]).

**Against docs/AFTERMATH-STOCKS.md, rank 0's bands move against the theory where it made a claim:** conflict onsets, expected to recur, fall further under their rate just after an onset (0-1 year 0.253 -> 0.207 against 0.352; 2-4 0.240 -> 0.202 against 0.267), though their within-year ranking improves (0.851 -> 0.865); protest surges, expected refractory, rise further over theirs (0-1 0.267 -> 0.289 against 0.208; 2-4 0.212 -> 0.242 against 0.202); food price shocks, expected refractory, rise most (2-4 0.258 -> 0.428 against 0.209). War onsets' 0-1 band rises toward its rate (0.210 -> 0.251 against 0.222) and 5-8 falls below (0.127 -> 0.083 against 0.121); banking, growth and violence barely move. The theory is not supported as encoded: in t141 the columns reached no model, in t142 every model reads them unshrunk and the fitted effects go the opposite way to the mechanism at the three kinds where it was clearest. Whether that refutes the mechanism or the encoding (seven to ten interactions in every averaged model, each refit from its own prior; the stocks as the node standardizes them) is not settled by these runs. War onsets pass the fold rule but lose both AUCs; their signs were not read (the registration reads them only before an adoption). Nothing is adopted unless the user decides otherwise.

### Diagnosis after t142: sovereign defaults' and fiscal consolidations' decay (25 November 2026)

No run of the world. docs/studies/aftermath/node_tap.clj (node_tap.clj generalized to any kind) runs each kind alone with and without t137's decay; the issued year forecasts match the world runs' exactly (t140-base and t137, every row). docs/studies/aftermath/node_tap.py. Country rows, December origins 2003-2022.

- **Sovereign defaults: currency crises' mechanism.** Without the decay the year node moves to its history model from 2010 (weight 1.00 in 2010-22; its AUC 0.629, the best of the node's); with it the averaging stays on the contradiction model (0.99, 0.96, 0.76 in 2003-09, 2010-16, 2017-22; its AUC 0.565). The theory's offset ranks better with the decay (AUC 0.588 -> 0.594); the issued forecast worse (0.596 -> 0.563). So sovereign defaults' t137 loss is the averaging's weights, as at currency crises, where t140's ten-year memory fixed it.
- **Fiscal consolidations: the decay itself.** Their year node gives all its weight to what the quarter nodes pass up (`up`, 1.00) with or without the decay; the theory's offset ranks worse with it (0.633 -> 0.626) and the issued forecast with it (0.642 -> 0.635). No averaging story: the decay does not help fiscal consolidations' theory.

A candidate, not run: sovereign defaults' decay with t140's ten-year memory.

## The aftermath's own level, read by every model: t143 (aftermath plan rank 1)

Written 25 November 2026, before any run, at the user's word after t142 (option 2 of the report after it). t142's per-stock interactions in every model moved conflict onsets, protest surges and food price shocks against docs/AFTERMATH-STOCKS.md; t137 and t139 had shown that at the kinds with a theory the decay's level was the useful part. This run keeps the level alone: one column, d = 2^(-(t - m)/48) from the latest own-kind onset known at t, in the year node's :core, so every model reads it beside its intercept and the sign (recurrence or refractory) is the data's, kind by kind. No stock interactions. The rank 1 candidate of the plan, a learned fade on the post-onset level, in its simplest form.

- year-decay-layout form :level: {:ix [] :level true}; refused at growth collapses and banking, whose year nodes read their own onsets decaying already.
- `--year-decay-form stocks|level` (world-run), stocks by default (t141-t142's).

Run t143: t140-base's command with `--out t143 --year-decay conflict_onset,war_onset,violence_surge,protest_surge,food_price_shock --year-decay-core true --year-decay-form level`. Those five change; the other eight must match t140-base byte for byte (checked). Rule, kind by kind against t140-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r, rank 0's table against the document's expected direction, and the year node's weights. Adoption is the user's, kind by kind. No changes after the result.

### Results (25 November 2026)

Suite green (1672 tests), committed 05c1973 before the run. 40 min. The eight other kinds match t140-base byte for byte. Kind by kind against t140-base (pooled Brier gain; verdict; pooled / within-year AUC; alert dcost):

| kind | Brier gain | verdict | AUC | dcost |
|---|---|---|---|---|
| conflict onset | -0.00028 [-0.00173, +0.00105] | fail | 0.842 / 0.851 -> 0.847 / 0.861 | -0.0166 |
| food price shock | -0.00854 [-0.01795, -0.00096] LOSS; 2010-12, 2013-19 LOSS | fail | 0.638 / 0.589 -> 0.630 / 0.581 | -0.0141 |
| protest surge | -0.00183 [-0.00360, -0.00037] LOSS; 2013-19 LOSS | fail | 0.785 / 0.828 -> 0.754 / 0.851 | -0.0217 LOSS |
| violence surge | -0.00018 [-0.00176, +0.00143] | fail | 0.719 / 0.734 -> 0.715 / 0.712 | -0.0035 |
| war onset | +0.00067 [-0.00010, +0.00156] | pass | 0.866 / 0.878 -> 0.847 / 0.859 | +0.0076 |

The level alone does what t142's interactions did, a little less: conflict onsets' post-onset bands fall further under their rates (0-1 0.253 -> 0.227 against 0.352), food price shocks' rise further over theirs (2-4 0.258 -> 0.383 against 0.209), protest surges' 2-4 band rises over its rate (0.212 -> 0.239 against 0.202); war onsets' 0-1 band rises toward its rate (0.210 -> 0.230 against 0.222) and 5-8 falls below it (0.127 -> 0.075 against 0.121). So the stocks were not what turned t142 against the theory: a post-onset level, learned by the year nodes on their whole history from 1870, takes the sign opposite to what 2003-2022 shows at three of five kinds. One reading, not tested here: the clock runs from the onset, while long episodes (wars, food price waves) keep a country out of the at-risk rows for years, so in the history a high d marks rows inside or just out of an episode, unlike 2003-2022's; the plan's rank 5 (the clock from the episode's point-in-time end) is that question. War onsets pass the fold rule twice (t142, t143) and lose both AUCs both times. Nothing is adopted unless the user decides otherwise.

## Sovereign defaults' decay with a shorter memory in the averaging: t144 (bnm-7ny)

Written 25 November 2026, before any run, at the user's word after t143 (option 1 of the report after it). The diagnosis after t142 found sovereign defaults' t137 loss to be currency crises' mechanism: with the decay the year node's averaging stays on its contradiction model (AUC 0.565) instead of moving to its history model (0.629) from 2010, while the theory's offset ranks better with the decay (0.588 -> 0.594). This run gives sovereign defaults t140's fix unchanged: t137's decay in the theory and the ten-year half-life in the averaging (`:forget-half-life 10`), the value t63-issue-f fixed from crisis waves and t140 used at currency crises. Nothing is chosen from sovereign defaults' scores.

No new code: `--theory-decay` and `--kind-set` as in t140.

Run t144: t140-base's command with `--out t144`, `--theory-decay coup,inflation_crisis,currency_crisis,sovereign_default` and `--kind-set '{"banking_crisis" {:frailty {:rhos [0.0]}} "currency_crisis" {:forget-half-life 10} "sovereign_default" {:forget-half-life 10}}'`. Only sovereign defaults change; the other twelve must match t140-base byte for byte (checked). Rule, sovereign defaults against t140-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r, rank 0's table, the year node's weights by year, and against t137 (the memory's own effect on top of the decay). Adoption is the user's. No changes after the result.

### Results (25 November 2026)

41 min. The other twelve kinds match t140-base byte for byte. Sovereign defaults against t140-base: pooled Brier -0.00026 [-0.00095, +0.00056] (log -0.00049); folds 2003-06 -0.00031, 2007-09 -0.00014, 2010-12 +0.00130 [+0.00037, +0.00257], 2013-19 -0.00023, 2020-22 -0.00284 [-0.00633, -0.00015] LOSS; **fail**. Pooled AUC 0.595 -> 0.559, within-year 0.677 -> 0.639, level r -0.50 -> -0.22; alert cost 0.127 -> 0.134, dcost -0.0065 [-0.0145, +0.0015]; the three 2018-21 episodes stay missed. Against t137 (the memory's own effect on the decay): pooled Brier -0.00002, 2007-09 +0.00024 [+0.00001, +0.00054]; pooled AUC 0.563 -> 0.559, within 0.611 -> 0.639.

The mechanism does not carry over from currency crises. With the ten-year memory the year node's averaging leaves the contradiction model, but spreads over several (entropy 0.03 at t140-base, 0.09 at t137, 0.37 here; top model inequality, not history, whose weight t140-base gives 1.00 from 2010), so most of the ranking t137 lost stays lost. Rank 0's table: the bands just after a default rise away from their rates (0-1 0.111 -> 0.223 against 0.059; 2-4 0.110 -> 0.159 against 0.126), 9+ falls toward its rate (0.055 -> 0.045 against 0.029). Nothing is adopted unless the user decides otherwise.

### Before rank 5: the catalogues hold no episode ends (25 November 2026)

No run. At the user's word after t144 (rank 5 of the aftermath plan: the decay's clock from the episode's point-in-time end), checked before any build. The reading after t143 assumed long episodes keep a country out of the at-risk rows for years. They do not. Each catalogue's `:busy` months (bnm.kinds/catalogues, the months onset-in? leaves out) are the onset's own date uncertainty (data/slow/events.tsv's date to latest), not the episode's length: median 3 months at conflict onsets, coups, food price shocks, protest and violence surges, 12 at the annual kinds; over 12 months in 2% of conflict onsets, 3% of war onsets, 1% of sovereign defaults, none elsewhere. With the refractory rules (bnm.kinds/at-risk-rules: 12 months at food, protest, violence) no political kind is out of the at-risk rows for more than about a year after an onset. A clock from the end of `:busy` would be the onset clock shifted by a near-constant 3 or 12 months. The episode library (resources/bnm/episodes/episodes.csv) has end dates only for Laeven-Valencia 2026's banking crises (151 of 151); none for the other kinds. So t143's sign reversal is not explained by at-risk exclusion, and rank 5 needs end dates defined from source data (e.g. UCDP active years for conflicts and wars, food inflation back under its threshold) before it can be built.

## The aftermath's level learned on recent decades: t145 (aftermath plan rank 1)

Written 25 November 2026, before any run, at the user's word after the rank 5 check above. t143's post-onset level, learned by the year nodes on their history from 1870 with a 138-year memory, took the sign opposite to 2003-2022's at conflict onsets, protest surges and food price shocks. This run gives those five kinds' year nodes t140's ten-year half-life (`:forget-half-life 10`, fixed by t63-issue-f from crisis waves, not chosen here), so the level's slope, and every other, follows the recent decades. The question: is the reversal the old history's?

No new code. Run t145: t143's command with `--out t145` and `--kind-set '{"banking_crisis" {:frailty {:rhos [0.0]}} "currency_crisis" {:forget-half-life 10} "conflict_onset" {:forget-half-life 10} "war_onset" {:forget-half-life 10} "violence_surge" {:forget-half-life 10} "protest_surge" {:forget-half-life 10} "food_price_shock" {:forget-half-life 10}}'`. Those five change; the other eight must match t140-base byte for byte (checked). Rule, kind by kind against t140-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r, rank 0's table against t143's and the expected direction, the year node's weights, and against t143 (the memory's own effect). The memory alone, without the level, is not run here; where a kind passes, that control is run before any adoption. Adoption is the user's, kind by kind. No changes after the result.

### Results (25 November 2026)

45 min. The eight other kinds match t140-base byte for byte. Kind by kind against t140-base (pooled Brier gain; verdict; pooled / within-year AUC; alert dcost):

| kind | Brier gain | verdict | AUC | dcost |
|---|---|---|---|---|
| conflict onset | -0.00034 [-0.00190, +0.00117] | fail | 0.842 / 0.851 -> 0.845 / 0.865 | -0.0109 |
| food price shock | -0.00922 [-0.01864, -0.00153] LOSS; 2010-12, 2013-19 LOSS | fail | 0.638 / 0.589 -> 0.626 / 0.579 | -0.0172 |
| protest surge | -0.00170 [-0.00345, -0.00018] LOSS; 2013-19 LOSS | fail | 0.785 / 0.828 -> 0.795 / 0.863 | -0.0205 LOSS |
| violence surge | +0.00023 [-0.00137, +0.00182] | pass | 0.719 / 0.734 -> 0.730 / 0.721 | -0.0050 |
| war onset | +0.00070 [-0.00004, +0.00160] | pass | 0.866 / 0.878 -> 0.852 / 0.863 | +0.0073 |

Pooled over the five the alert cost loses (-0.0036 [-0.0081, -0.0001]). Against t143 (the memory's own effect) pooled Brier -0.00003, 2010-12 LOSS. **The memory does not turn the level's sign:** rank 0's bands sit where t143 put them (conflict 0-1 0.227 -> 0.224 against 0.352; food 2-4 0.383 -> 0.385 against 0.209; protest 2-4 0.239 -> 0.252 against 0.202). So the reversal is not the old history's: food and protest surges have no history before 1980 and 2000, and learning on recent decades leaves it as it was. Violence surges pass with mixed ranking (pooled AUC up, within-year down) and a losing alert cost; war onsets pass a third time and lose both AUCs a third time. The registration's control (the memory alone, without the level) is owed before any adoption of violence surges. Nothing is adopted unless the user decides otherwise.

## The aftermath's level from the episode's end: t146 (aftermath plan rank 5)

Written 25 November 2026, before any run, at the user's word ("do 1 and 2": t145, and building episode ends). The theory's addendum, docs/AFTERMATH-STOCKS.md "The clock from the episode's end", is written and fixed before this registration: each kind's episode state from its own source, d from the latest month known to be inside an episode.

- scripts/episode-states.py: data/derived/episode-states.csv, the years each country has a conflict (any intensity) or a war active, COW intra-state wars before 1946 and UCDP/PRIO after (3457 rows).
- bnm.episode-states: surge-months and food-shock-months (the onset rules without the cool-off), annual-marks and monthly-marks ([month known]), end-decay, marks per kind (the catalogue's onsets among them).
- bnm.world-run/year-decay-clock-choice (`--year-decay-clock onset|end`, onset by default: t141-t143's) and year-decay-fn.
- Smoke (no run): Colombia's conflict d at 2010 reads 0.84 (under way) where the onset clock reads 0.00 (onset 1964); Syria's war at 2014 0.84 against 0.72; Egypt's food at 2017 0.88 against 0.18.

Run t146: t143's command with `--out t146 --year-decay-clock end`. Those five kinds change; the other eight must match t140-base byte for byte (checked). Rule, kind by kind against t140-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r, rank 0's table against t143's and the addendum's expected direction, the year node's weights, and against t143 (the clock's own effect). Adoption is the user's, kind by kind. No changes after the result.

### Results (25 November 2026)

Suite green (1690 tests: the runner now runs every test file, 17 tests it had left out among them), committed 9dad961 before the run. 43 min. The eight other kinds match t140-base byte for byte. Kind by kind against t140-base (pooled Brier gain; verdict; pooled / within-year AUC; alert dcost):

| kind | Brier gain | verdict | AUC | dcost |
|---|---|---|---|---|
| conflict onset | -0.00088 [-0.00270, +0.00067] | fail | 0.842 / 0.851 -> 0.852 / 0.871 | -0.0242 LOSS |
| food price shock | -0.02225 [-0.03683, -0.00957] LOSS; 2010-12, 2013-19 LOSS | fail | 0.638 / 0.589 -> 0.573 / 0.564 | -0.0810 LOSS |
| protest surge | -0.00187 [-0.00363, -0.00040] LOSS; 2013-19, 2020-22 LOSS | fail | 0.785 / 0.828 -> 0.755 / 0.851 | -0.0220 LOSS |
| violence surge | -0.00019 [-0.00176, +0.00141] | fail | 0.719 / 0.734 -> 0.716 / 0.711 | -0.0047 |
| war onset | +0.00055 [-0.00028, +0.00145] | pass | 0.866 / 0.878 -> 0.837 / 0.851 | +0.0056 |

Pooled over the five the alert cost loses (-0.0097 [-0.0146, -0.0054]). Against t143 (the clock's own effect): food price shocks lose in three folds and pooled (-0.01371 [-0.02121, -0.00621]); conflict onsets -0.00060; the others within ±0.00012.

**The addendum's expectation is refuted where the clock changes d.** From the episode's end the post-onset level moves further the wrong way, not back: conflict onsets' 0-1 band 0.227 (t143) -> 0.209 against its rate 0.352, 2-4 0.222 -> 0.203 against 0.267; food price shocks' 2-4 band 0.383 -> 0.444 against 0.209, 9+ 0.159 -> 0.105 against 0.236. War onsets' 0-1 band falls below its rate (0.230 -> 0.175 against 0.222). Conflict onsets rank better within years again (0.871) while their level goes wrong (level r -0.57). Protest and violence surges barely move, as the smoke said. So neither the old history (t145) nor the onset clock (t146) explains the reversal: what the year nodes learn about a country's own recent episode, fitted on the rows they see, is the opposite of what 2003-2022 shows at conflict onsets and food price shocks, in every encoding tried (t141-t146). The aftermath decay at the kinds without a theory is not supported. War onsets pass a fourth time with both AUCs lower each time. Nothing is adopted unless the user decides otherwise; `--year-decay-clock` stays, onset by default.

### Diagnosis after t146: the recent rows by year (25 November 2026)

No run. docs/studies/aftermath/recent_by_year.py: a kind's year country rows at December origins, by year, split into rows with an own-kind onset in the last 0-4 years ("recent") and the rest, each group's onset rate and each run's mean forecast (t140-base, t143, t146).

- **Food price shocks: the world's wave, not the country's aftermath.** The recent rows' rate is very high while the 2006-07 wave builds (2005 0.375, 2006 0.778, 2007 0.667, on 8-18 rows); then after the wave some 60-70 countries are recent at once (2009-12) and their rate falls to 0.03-0.20. The post-onset level learns recurrence from 2006-07 and carries it into the years after the wave, when d is high nearly everywhere: 2010's recent rows rate 0.203, issued 0.296 (t140-base), 0.513 (t143), 0.622 (t146, whose d stays high while food inflation does). A country's d after a global wave is mostly a world variable, and the year after a wave is calm everywhere. Over 2003-2022 recent rows' rate is 0.222 against the rest's 0.142, so a modest recurrence is there, but the level the node learns is dominated by one wave.
- **Conflict onsets: recurrence is real, steady and under-forecast, and the level makes it worse.** Recent rows' rate is 0.295 against the rest's 0.049 (about six times), and above 0.2 in 19 of 20 years. t140-base already under-forecasts the recent rows (0.244); t143 lowers them to 0.223 and t146 to 0.205, most from 2016 (2018: rate 0.400, t140-base 0.339, t146 0.203). So the slope the year node puts on d is negative while the raw relation is strongly positive: d's partial effect given the node's other inputs, as the node learns it on its history from 1816, not what 2003-2022 shows. Which inputs it trades against is not read here (the slope itself needs the node's coefficients, which bnm.lattice's :tap does not pass).

## Food price shocks' aftermath net of the world's: t147 (bnm-7ny, after t146's diagnosis)

Written 25 November 2026, before any run, at the user's word after the diagnosis above (option 2). Food price shocks' post-onset level learned recurrence from the 2006-07 wave and carried it into 2009-12, when some 60-70 countries had a recent shock at once. A country's aftermath beyond the world's is d less the mean of every catalogue country's d at the same month, as t132 took the kernels net of the world's onsets; after a global wave every country's d falls by the same amount, and only the countries whose shock was their own read above the world.

- bnm.world-run/net-of-world (the mean once per month, over the catalogue's countries) and year-decay-net-choice (`--year-decay-net none|world`, none by default).
- Smoke (no run): the mean of food price shocks' d at December origins is 0.03 in 2005, 0.10 in 2007, 0.29 in 2009-10, 0.15 in 2016-20; Egypt's d at 2010 0.62, net 0.33; Germany's 0, net -0.29.

Run t147: t140-base's command with `--out t147 --year-decay food_price_shock --year-decay-core true --year-decay-form level --year-decay-net world` (t143's encoding at food price shocks alone, the onset clock). Only food price shocks change; the other twelve must match t140-base byte for byte (checked). Rule, food price shocks against t140-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r, rank 0's table, recent_by_year.py's table, and against t143 (the netting's own effect). Adoption is the user's. No changes after the result.

Result (25 November 2026). The twelve other kinds match t140-base byte for byte. **Fail at food price shocks.**

- Against t140-base: pooled Brier -0.00773 [-0.01477, -0.00215], log -0.02090, a LOSS; 2007-2009 Brier -0.04380 [-0.06486, -0.01793], a LOSS; no fold gains. Alert dcost at 4:1 -0.0268 [-0.0521, +0.0007]; pooled AUC 0.624 (t140-base 0.638, t143 0.630), within-year AUC 0.598 (0.589, 0.581), level r +0.27 (+0.34, +0.30). Dominance fails on all three. Rank 0: 20 of 20 caught, as t140-base. Episodes: 2020 is still missed (p 0.127 against rate 0.493).
- Against t143 (the netting's own effect): pooled Brier +0.00080 [-0.00923, +0.01254], level with t143; 2007-2009 and 2020-2022 are losses.
- The netting does the job it was built for on the recent rows of 2010-12: 0.351, 0.328 and 0.286 against t143's 0.513, 0.527 and 0.356 (rates 0.203, 0.082, 0.034). It costs the rest: net d is negative for every country without a recent shock, so the positive slope lifts all of them when the world's mean d is low and lowers them when it is high. The rest's forecasts in 2007-09 rise to 0.409, 0.332 and 0.370 (t140-base 0.307, 0.221, 0.213; rates 0.267, 0.000, 0.034), and in 2015-16 they fall to 0.006 and 0.030 (rates 0.066, 0.050). The world's mean d enters every row through the back door, and food price shocks are a world-wave kind, so it carries the wave's timing badly.
- Recommendation: park the post-onset level at food price shocks. All three encodings (t143 level, t146 end clock, t147 net of the world) lose to t140-base, and the node already reads its own onsets through the history group (the erratum below).

### Diagnosis: conflict onsets' slope on d (25 November 2026)

No run of the world. bnm.lattice's :tap now passes the node's models as issued (diagnosis only; the tap test checks each model's predictive at the row is the :f tapped, and the run is the same with or without it). docs/studies/aftermath/decay_slope.clj runs conflict onsets alone in t143's encoding (its issued year forecasts match t143's on all 3500 rows, max difference 0), and for each country row at December origins reads every model again with d's column at the month's no-onset value.

- **The slope on d is positive, the recurrence sign, from 1964 on:** the issued mix's change in log odds from d on rows with any known onset is +0.07 to +0.72 every year 1964-2022 (+0.27 in 2013-17, +0.06 to +0.08 in 2018-22 when the all-inputs model takes the weight); slightly negative only in 1951-62.
- **d duplicates what the node already reads.** Over the rows with a known onset in 1990-2022, d's column correlates -0.93 with the history group's since-last, +0.81 with own10 and +0.61 with own30: the political year nodes read their own onsets decaying already (bnm.lattice-political/year-names :history [since-last own10 own30]). docs/AFTERMATH-STOCKS.md left d out at growth collapses and banking for this reason and missed that the political nodes do the same. With d in the core every model refits its history inputs beside a near-copy, and the forecasts on recent rows fall (t143's recent rows 0.223 against t140-base's 0.244, d's own part positive): the reversal at conflict onsets is collinearity, not the sign of the aftermath.
- So the under-forecast of conflict onsets' recent rows (rate 0.295, t140-base 0.244) lives in how the node reads its existing history inputs and weighs the models that read them, not in a missing aftermath term.

### Diagnosis: conflict onsets' recent rows on the base command (25 November 2026)

No run of the world. docs/studies/aftermath/history_tap.clj runs conflict onsets alone on t140-base's command (its issued year forecasts match t140-base's on all 3500 rows, max difference 0), taps the year node's country rows at December origins and, for the recent rows (an own onset in the last 0-4 years, as recent_by_year.py), reads every model again with the history group (since-last, own10, own30) at the month's no-history row.

- **The node already leans on history.** On recent rows 2003-2022 the weight sits on the two models that read history (history 0.67, all 0.33, every other model 0.00), and the history columns add +2.07 to the log odds (+1.7 to +2.4 every year from 1990). The recurrence is in the node.
- **The shortfall is the publication lag.** Conflict onsets' known-lag is 18 months, so at a December origin an onset in the last year and a half is not yet in the history inputs. 253 of the 618 recent rows (41%) have their last onset unpublished at the origin: rate 0.347, p 0.239, a gap of 0.108. The 365 whose last onset is published: rate 0.285, p 0.262, a gap of 0.023. The unpublished rows still get +1.94 from history, from the countries' earlier onsets.
- So the remaining under-forecast is information the node does not have at the origin, not a weight or a slope. Two ways to give it legitimately: (a) a fast signal of an onset inside the unpublished window (a monthly battle-deaths or event series with a short lag), read by the history model; (b) the lag itself: 18 months flat is the worst case of an annual release (an onset in January of year y, released mid y+1), and a release calendar would see the previous year's onsets at every December origin. Both need checking against the source's actual release dates before any registration.

### Diagnosis: conflict onsets' publication lag and a fast signal (25 November 2026)

No run of the world. Following the diagnosis above, at the user's word (options 1 and 2).

- **Release calendar.** UCDP/PRIO's Armed Conflict Dataset is an annual release covering the year before: v.20.1 on 16 June 2020 (UCDP's release notice), version 4-2008 dated 27 August 2008, 3-2005b 6 September 2005 (the version histories), each with its Journal of Peace Research update in issue 4 or 5. An onset in year y is public by September of y+1 in every release found; the catalogue's flat 18 months from the onset month hides an onset of July-December of y until June-December of y+2, a year past its release.
- **What it hides from the scored rows.** Of the 253 recent rows whose last onset is unpublished at the origin, 72 are scored (the rest are inside the at-risk rules); all 72 have their last onset in the year before the origin, so a release calendar (an onset of year y known at October of y+1) would show every one of them. Their rate 0.347, t140-base's p 0.220. docs/studies/aftermath/conflict_release_calendar.clj.
- **A fast signal.** UCDP's monthly Candidate Events Dataset (a month's lag) starts in 2018-20 and does not cover the backtest. GDELT violence (politics/violence, already in the db, not read by the year node) does not find the unpublished onsets: among the 72 rows its log level ranks next-year onsets at AUC 0.45, and its change against the 36 months before at 0.46. It does carry what the node lacks among rows with no recent onset (2871 scored rows): inside each tercile of t140-base's p, the rows above the tercile's median GDELT violence have 2-3 times the onset rate of those below (0.017 against 0.056 in the middle tercile, 0.061 against 0.159 in the top) at nearly the same p. docs/studies/aftermath/conflict_fast_signal.clj.
- So the lag is the remedy for the recent rows, and GDELT violence is a separate candidate input for conflict onsets' year node; neither registered.

Erratum to docs/AFTERMATH-STOCKS.md (25 November 2026, after t141-t146): the political year nodes (conflict and war onsets, protest and violence surges, food price shocks, growth collapses) read their own onsets decaying through the history group (since-last, own10, own30); the document's rule (no d where the node reads its own onsets decaying already) applies to all of them, not only to growth collapses and banking.

## GDELT violence in conflict onsets' year node: t148 (bnm-7ny, after the fast-signal diagnosis)

Written 25 November 2026, before any run, at the user's word (option 2 after the diagnosis above). Conflict onsets' year node reads no news-based input; GDELT violence's level, published at a 3-month lag, ranks next-year onsets beyond t140-base's p among the rows with no recent onset (2-3 times the onset rate above the median inside each tercile of p, docs/studies/aftermath/conflict_fast_signal.clj).

- bnm.episode-states/violence-level: at origin t, log(0.1 + the mean of politics/violence, events per 1000 untransformed, over the 15 months t-17..t-3), none under 12 of them; violence-row reads it from the db (stored log1p).
- bnm.world-run/year-events-choice (`--year-events kind,...`, off by default) and with-year-events: the column as the year gauge group :events, standardized as the node's gauges (`--gauge-std stable`, missing reads 0; GDELT starts in 1979), and in the year node's :core so every model reads it (t142: a group alone takes no weight). Conflict onsets' node had no :core, so the column is its whole core.
- Smoke (no run): standardized at December 2012, Syria 2.76, Nigeria 1.67, Ukraine -0.08, Norway 0.41; 0 in 1975.

Run t148: t140-base's command with `--out t148 --year-events conflict_onset`. Only conflict onsets change; the other twelve must match t140-base byte for byte (checked). Rule, conflict onsets against t140-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r, rank 0's table and recent_by_year.py's table. Adoption is the user's. No changes after the result.

Result (25 November 2026). The twelve other kinds match t140-base byte for byte. **Fail at conflict onsets.**

- Against t140-base: pooled Brier -0.00044 [-0.00143, +0.00060], log -0.00004; 2007-2009 Brier -0.00251 [-0.00455, -0.00039], a LOSS; 2020-2022 +0.00112 [-0.00019, +0.00287], no fold gains. Alert dcost at 4:1 -0.0039 [-0.0227, +0.0138] (hit 42.4%, false alarms 7.4%). Pooled AUC 0.848 (t140-base 0.842), within-year 0.857 (0.851), level r -0.20 (-0.08). Dominance fails: AUC gains, Brier and the alert cost do not. Rank 0: 20 of 20 caught, as t140-base.
- Recent rows (rate 0.295): 0.256 against 0.244, a third of the way to the rate, as the recent-row gap is mostly the unpublished onsets the input cannot see (the diagnosis above). The rest (rate 0.049): 0.062 against 0.060, already above the rate and lifted further, which costs the Brier the ranking gains.
- The input ranks (both AUCs up 0.006) but raises the level where the node already sits too high; the probe's gain inside terciles of p did not survive the node's refit. Not recommended as it stands.

## Violence surges' memory alone: t149 (t145's owed control)

Written 25 November 2026, before any run, at the user's word ("3 then 1"). t145 passed at violence surges with the post-onset level and a 10-year forgetting half-life together; its registration owes the memory alone before any adoption.

No new code. Run t149: t140-base's command with `--out t149` and `--kind-set '{"banking_crisis" {:frailty {:rhos [0.0]}} "currency_crisis" {:forget-half-life 10} "violence_surge" {:forget-half-life 10}}'` (no --year-decay). Only violence surges change; the other twelve must match t140-base byte for byte (checked). Rule, violence surges against t140-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r and rank 0's table; and t145 against t149 (the level's own effect with the memory held) on the same rule. If t149 passes and t145 does not beat it, the memory carries t145's pass and the level is not adopted. Adoption is the user's. No changes after the result.

Result (25 November 2026). The twelve other kinds match t140-base byte for byte. **Pass at violence surges; the memory carries t145's pass.**

- t149 against t140-base: pass on the fold rule, no fold a loss. Pooled Brier +0.00034 [-0.00004, +0.00084], log +0.00190 [-0.00073, +0.00478]; 2020-2022 Brier +0.00109, 2013-2019 +0.00037. Alert dcost at 4:1 +0.0056 [-0.0047, +0.0163] (hit 27.3%, false alarms 7.1%). Pooled AUC 0.733 (t140-base 0.719, t145 0.730), within-year 0.740 (0.734, t145 0.721), level r +0.73 (+0.73, t145 +0.63). All three dominance measures gain as well. Rank 0: 20 of 20 caught, as t140-base. Rank strata: the forecasts sit as t140-base's (0-1 years 0.206 against rate 0.208, never 0.051 against 0.018).
- t145 against t149 (the level's own effect): fail. Pooled Brier -0.00011 [-0.00148, +0.00118], log +0.00008; alert dcost -0.0106 [-0.0366, +0.0167]; pooled AUC 0.730 against 0.733, within-year 0.721 against 0.740. The level adds nothing beside the memory and costs the within-year ranking.
- By the registered rule the post-onset level is not adopted at violence surges. Recommendation: adopt the 10-year forgetting half-life at violence surges (t149) into the base of record; the user's decision.

## Conflict and war onsets known at UCDP's release: t150 (after the release-calendar diagnosis)

Written 25 November 2026, before any run, at the user's word ("3 then 1"). UCDP/PRIO's Armed Conflict Dataset is released once a year with the year before (by September in every release found); the catalogues' flat 18 months from the onset's quarter hides an onset of the second half of year y at the December origin of y+1, after its release. 72 of conflict onsets' scored recent rows are hidden that way (rate 0.347, t140-base's p 0.220).

- bnm.lattice-banking/known-month: an onset's month known, its :known-lag after it, or for a catalogue with :release {:month r} month r of the year after the onset's; known-onsets, the onsets known by t (a prefix, since known-month rises with the onset). The own history (since-last, own10, own30), the others' counts and the world's share (bnm.lattice-political/count-known) read it. Without :release they read as before (the same months: m + lag <= t).
- bnm.world-run/release-calendars {"conflict_onset" {:month 9} "war_onset" {:month 9}} (October, a month past the latest release found), release-calendar-choice (`--release-calendar kind,...`, off by default), with-release-calendar applied in run-catalogues. The targets stay known at the window's end plus 18 months (later than the calendar, so the learner waits longer than it must, never less); relations are off in the base and unchanged; aftermath and onset-decay paths are not in the base for these kinds.
- Smoke (no run): of conflict onsets' 3487 December country rows 2003-2022, 90 change their history inputs (Angola 2003: since-last log years 1.90 -> 0.77, own10 2 -> 3).

Run t150: t140-base's command with `--out t150 --release-calendar conflict_onset,war_onset`. Only conflict and war onsets may change (other kinds read their own catalogues; the others' counts read the four political kinds after the kind, and these two are among them for coups, protest and violence surges, which may change too: every kind whose forecasts differ from t140-base is listed and scored). Rule, kind by kind against t140-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r, rank 0's table and, at conflict onsets, recent_by_year.py's table. Adoption is the user's, kind by kind. No changes after the result.

Result (25 November 2026). Banking crises match t140-base byte for byte; the other twelve kinds change. The registration's guess at the channel was too narrow: every kind built by bnm.lattice-political (all but banking) reads the others' counts over the political kinds (lattice-political/year-raw, count-known), so conflict and war onsets' calendar reaches the economic kinds too, from the first origins (currency crises differ on 106,937 rows from 1964). Every changed kind is scored, as registered.

- **Conflict onsets: pass.** Pooled Brier +0.00032 [-0.00030, +0.00097], log +0.00165; no fold lost (2020-2022 -0.00033 [-0.00114, +0.00039]). Alert dcost at 4:1 -0.0018 [-0.0150, +0.0112] (hit 41.3%, false alarms 6.8%; t148's 42.4%, 7.4%). Pooled AUC 0.846 (t140-base 0.842), within-year 0.855 (0.851), level r -0.03 (-0.08). Rank 0: 20 of 20. The recent rows rise as the diagnosis said they would: 0-1 years since the last onset 0.295 against t140-base's 0.253 (rate 0.352); recent rows (0-4 years) 0.256 against 0.244 (rate 0.295), every year 2003-2022 up; the rest 0.059 against 0.060 (rate 0.049), down slightly.
- **War onsets: pass.** Pooled Brier +0.00005 [-0.00004, +0.00014], log +0.00018; dcost +0.0012 [-0.0006, +0.0047]; AUC 0.867 (0.866), within-year 0.879 (0.878), level r -0.27 (-0.28).
- **Pass, change within noise:** coups, fiscal consolidations, inflation crises, sovereign defaults, violence surges (pooled Brier between -0.00000 and +0.00001 except violence surges +0.00000 [-0.00012, +0.00011], whose dcost is +0.0027 and AUC 0.720 against 0.719).
- **Fail, change within noise:** currency crises (pooled Brier -0.00001 [-0.00005, +0.00001], no fold gain; dcost +0.0003, AUC 0.770 against 0.771), food price shocks (2010-2012 -0.00000 [-0.00001, -0.00000], a LOSS; pooled +0.00021; dcost -0.0021), growth collapses (2020-2022 -0.00006 [-0.00012, -0.00001], a LOSS; pooled +0.00001), market crashes (2013-2019 -0.00013 [-0.00032, -0.00001], a LOSS; pooled -0.00004; within-year AUC 0.538 against 0.536), protest surges (pooled -0.00000, no fold gain). None passes dominance.
- The calendar is one fact about two catalogues and moves every kind that counts them; it cannot be adopted for conflict and war onsets alone without a second switch (the own history on the calendar, the others' counts on the flat lag), which would be a new candidate. Recommendation: adopt as run. The two kinds it was built for pass with the mechanism visible in recent_by_year, and the four failures are knock-on losses of 0.00001-0.00013 in Brier on kinds that read conflict and war counts as one input of many. The user's decision.

## t150 adopted on t149-base: the t150-base build (25 November 2026)

Decided by the user after seeing t150 ("1": adopt as run). t150 ran on t140-base; the base of record is now t149-base (violence surges' ten-year memory), so the adopted command is t149-base's with `--release-calendar conflict_onset,war_onset`, run to data/runs/t150-base. No candidate is scored on it; it is the base's build. Checks, fixed before the run: banking crises match t149-base byte for byte; every kind but violence surges matches t150 byte for byte (violence surges' memory reaches no other kind: the others' counts read catalogues, not forecasts); violence surges is the combination, reported against t149-base on the fold rule for the record, not as a gate. If a check fails, the build is not adopted and the user is told.

## The calendar on the own history alone: t151 (after t150)

Written 25 November 2026, before any run, at the user's word ("then try 2 to see if it adds improvement"). t150's calendar reaches every kind built by bnm.lattice-political through the others' counts, and five of them lose within noise. t151 keeps the calendar where it was meant to work, conflict and war onsets' own history and world share, and returns the others' counts to the flat 18-month lag.

- bnm.lattice-banking/as-other (a catalogue whose :release carries :scope :own reads as another kind's count without it), bnm.lattice-political/others-counts (the others' counts through as-other), bnm.world-run/release-scope-choice (`--release-calendar-scope own|all`, all by default, refused without --release-calendar) and with-release-calendar's scope. Without the option every run reads as before.
- Smoke (no run), December origins 2003-2022 over conflict onsets' countries: the others' counts differ from no calendar on 0 rows under scope own (89 under t150's), and conflict onsets' own history matches t150's on every row (90 differ from no calendar).

Run t151: t150-base's command with `--out t151 --release-calendar-scope own`. Checks fixed before the run: banking and every kind but conflict and war onsets match t149-base byte for byte (their own catalogues and the others' counts read as there); conflict and war onsets differ from both (each reads the other's count on the flat lag). Rule, conflict and war onsets each against t150-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r, rank 0's table and, at conflict onsets, recent_by_year.py's table; and against t149-base on the same rule. The other eleven kinds are then t149-base's, so t151 against t150-base at them is t150's result reversed. Adoption is the user's: whether t151's conflict and war onsets with the other eleven back at t149-base are preferred to t150-base. No changes after the result.

Result of the t150-base build (25 November 2026). Every registered check holds: banking crises match t149-base byte for byte, and every kind but violence surges matches t150 byte for byte. Violence surges (t149's memory with the calendar) against t149-base, for the record: pooled Brier +0.00011 [-0.00067, +0.00109], log +0.00082, no fold lost (2020-2022 -0.00043 [-0.00126, +0.00017]); a pass. Adopted as the twenty-first note to L1 (docs/PHASE-CHANGES.md).

Result of t151 (25 November 2026). **The own-history scope adds nothing at conflict onsets and gives back war onsets' gain.**

- The checks held in part, and where they did not the deviation is informative. Banking and ten other kinds match t149-base byte for byte, as registered. War onsets match t149-base byte for byte too (registered: differ from both): war onsets' own calendar changes none of its forecasts, so all of t150's gain at war onsets came from reading conflict onsets' count on the calendar. Conflict onsets' forecasts are byte for byte t150-base's (registered: differ from both): reading war onsets' count on the flat lag changes nothing there.
- Conflict onsets against t150-base: identical (every fold 0.00000; alerts and AUC the same); a fail on the fold rule for want of a gain. Against t149-base: t150's result (pooled Brier +0.00032, a pass).
- War onsets against t150-base: pooled Brier -0.00005 [-0.00014, +0.00004], 2020-2022 -0.00028 [-0.00069, +0.00004], no fold gain, a fail; dcost -0.0012 [-0.0047, +0.0006]; AUC 0.866 against 0.867. Against t149-base: identical.
- The other eleven kinds are t149-base's, so against t150-base they are t150's results reversed: the five within-noise failures of t150 (currency crises, food price shocks, growth collapses, market crashes, protest surges) are undone, and the five within-noise passes (coups, fiscal consolidations, inflation crises, sovereign defaults, violence surges) are given up.
- So the choice between t150-base and t151 comes down to war onsets' +0.00005 against a wash of changes at most 0.00013 in either direction at the other kinds. Recommendation: keep t150-base; t151 buys nothing at the two kinds the calendar is for. The user's decision.

Decision (26 November 2026, the user): keep t150-base; remove the scope since it adds nothing. `--release-calendar-scope`, bnm.lattice-banking/as-other and the :scope key are gone from the code after commit bfc25cb; t151 reproduces from that commit.

## Food's prior before its first outcome: t152 (bnm-56c.26)

Written 26 November 2026, before any run, at the user's word (triage option A). On t150-base the food year node has nothing resolved at the December 1999-2003 origins and issues the even climatology, p 0.495 at all 165 countries, against a 2003-06 rate of 0.209; its 2004-06 origins stay at 0.42-0.55. No other kind issues more than a handful of such rows in the window. `--clim-prior kinds` (7ad4263) gives such a node the rate the other kinds' nodes at its scale and level have resolved; on t71-stack (t75-clim) it took food's 2003-06 Brier from 0.239 to 0.159 with no runaway (the runaway of t52a, bnm-56c.27, was the intercept learned against the old offset, fixed by `:clim-learn :current`, which the base has carried since t80), but it also moved kinds that did not need it (market crashes, inflation crises) and was not accepted. The option now takes a list of kinds (bnm.world-run/clim-prior-kinds).

Run t152: t150-base's command with `--out t152 --clim-prior food_price_shock`. Checks fixed before the run: every kind but food price shocks matches t150-base byte for byte (relations are off and no kind reads food's count); food's year node at the December 2003 origin issues well below 0.495. If another kind differs it is scored as well. Rule, food price shocks against t150-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it within-year AUC, level r, rank 0's table and food's year-node mean p by origin 2003-2010. recent_by_year.py's table is conflict onsets' and is not run. Adoption is the user's. No changes after the result.

Result of t152 (26 November 2026). **Fail: the prior fixes 2003-06 and loses 2020-22.**

- Checks held: every kind but food price shocks matches t150-base byte for byte; food's year node at the December 2003 origin issues 0.169, not 0.495 (2003-06 mean p 0.169/0.133/0.204/0.237 against rates 0.142/0.100/0.177/0.418; 2007 on as before to 2010).
- Food year nodes against t150-base, Brier by fold: 2003-06 +0.08004 [+0.02604, +0.12803], 2007-09 +0.00280 [+0.00102, +0.00459], 2010-12 -0.00001 [-0.00002, -0.00001] LOSS, 2013-19 -0.00104 [-0.00323, +0.00092], 2020-22 -0.03230 [-0.05314, -0.01055] LOSS; pooled +0.01261 [-0.00340, +0.03007]. Alert cost +0.0244 [-0.0462, +0.1065]; pooled AUC 0.639 -> 0.601, within-year 0.591 -> 0.587, level r +0.34 -> +0.18. AUC falls, so no dominance: a fail on the fold rule as amended 18 and 20 November.
- Episodes: food 2021 is lost (mean p 0.229 caught -> 0.168 missed, rate 0.500); 2020 lower still (0.149 -> 0.070, rate 0.493); 7 of 21 caught against 8. Rank 0's table: food's never-onset band 0.250 -> 0.146 against a rate of 0.130 (better), its 9+ band 0.140 -> 0.096 against 0.236 (worse).
- The channel (read from weights.tsv, not registered): the year node's model averaging. t150-base holds 'all' at 0.80 (2015), 0.53 (2019), 0.72 (2020); t152 holds 'economy' at 0.57, 0.82, 0.81. The evidence the models earned at the uninformed 2003-06 origins still sets the weights 15 years later (food's averaging has no forgetting), and t150-base's better 2020-22 rests on that. The same pattern as t75-clim (food 2020 0.153 -> 0.076). So the early 0.5 is a bug whose effects the later folds have come to depend on, through the weight memory of bnm-3j8.4 and bnm-v1y.
- Not adopted unless the user decides otherwise. A follow-up would give food's averaging a finite memory (the ten-year half-life currency crises and violence surges carry) with and without the prior; that is a new registration.

## Food's averaging with a finite memory: t153, and with the prior: t154 (after t152)

Written 26 November 2026, before any run, at the user's word ("run it"). t152 found that food's year-node averaging, which never forgets, still sets its weights in 2015-21 from the evidence the models earned at the uninformed 2003-06 origins, and that t150-base's better 2020-22 rests on it. Currency crises (t140) and violence surges (t149) passed with their averaging's memory at a ten-year half-life.

Run t153: t150-base's command with food price shocks added to `--kind-set` as `"food_price_shock" {:forget-half-life 10}`. Run t154: t153's command with `--clim-prior food_price_shock`. Checks fixed before the runs: in each, every kind but food price shocks matches t150-base byte for byte; in t154 food's year node at the December 2003 origin issues t152's 0.169 or near it. If another kind differs it is scored as well. Rule, food price shocks: t153 against t150-base, and t154 against t150-base, each on the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); t154 against t153 reported beside it (what the prior adds once the memory is finite). Beside each: within-year AUC, level r, rank 0's table, food's year-node mean p by December origin 2003-2010 and 2018-2022, and the year node's top weights in 2015, 2019, 2020 and 2021. Adoption is the user's: neither, t153 or t154. No changes after the result.

Result of t153 and t154 (26 November 2026). **Both fail; the memory changes nothing and the prior's 2020-22 loss survives it.**

- Checks held: in both runs only food price shocks differ from t150-base; t154's year node issues 0.169 at the December 2003 origin.
- t153 against t150-base (food): Brier by fold +0.00000, +0.00001, -0.00003 [-0.00008, -0.00000] LOSS, -0.00012, +0.00106 [-0.00036, +0.00329]; pooled +0.00009 [-0.00022, +0.00043]; alert cost +0.0024 [-0.0065, +0.0159]; AUC 0.639 -> 0.639, within-year 0.591 -> 0.590, level r +0.34. A fail; in effect neutral. The ten-year memory strengthens 'all' (0.96 in 2015, 0.75 in 2020) rather than releasing it.
- t154 against t150-base: 2003-06 +0.08004 [+0.02604, +0.12803], 2007-09 +0.00281, 2010-12 -0.00002, 2013-19 -0.00077, 2020-22 -0.02660 [-0.04126, -0.00996] LOSS; pooled +0.01345 [-0.00208, +0.03038]; alert cost +0.0295 [-0.0336, +0.1036]; AUC 0.639 -> 0.607, level r +0.34 -> +0.20. A fail. Against t153 the same picture: 2020-22 -0.02766 [-0.04398, -0.01046] LOSS, pooled +0.01336.
- Food 2020 and 2021 (rates 0.493, 0.500): t150-base 0.164/0.257, t153 0.171/0.256, t154 0.096/0.197. t154's weights in 2020 are 'all' 0.38, 'economy' 0.36 against t153's 0.75 and 0.12: with a fourteen-year gap a ten-year half-life still keeps about 40% of the early evidence, so the memory does not cut the channel t152 found. Whether a shorter memory would is not tested here; choosing it on 2020-22 would be fitting those three years.
- So bnm-56c.26 stays a known bug: food's year node issues 0.495 before any outcome resolves, and every fix tried (t52a, t75-clim, t152, t154) loses 2020-22 by more than it can afford on the rule. Recommendation: neither run adopted; leave food as in t150-base and record the dependence. The user's decision.

Decision (26 November 2026, the user): leave food as in t150-base. t152, t153 and t154 are not adopted; bnm-56c.26 stays open as a known bug with the dependence recorded above.

## Diagnosis: banking's year node layer by layer on t150-base (26 November 2026, bnm-ris)

No model change. docs/studies/banking/node_tap.clj runs banking alone on the base command with bnm.lattice's :tap; its issued year forecasts match t150-base's exactly (2,600 rows, largest difference 0.0). docs/studies/banking/node_tap.py scores each layer. On the JST countries 2003-2020 (310 rows, 28 onsets), where a plain refit logit on credit stretch and three-year credit growth ranks at AUC 0.699 (banking_credit_check.clj on t150-base):

- Issued p: AUC 0.608, log score -0.0183 per row against a constant at the subset's rate.
- The theory offset alone (--theory-offset, t104): AUC 0.492, at chance; its cross-country spread is 0.18 log odds in 2004, 0.30-0.35 in 2006-08 and 0.44-0.51 from 2012.
- Each group's departure from the offset (its log odds less the offset) ranks well: funding 0.712, bank-equity 0.678, booms 0.671, household 0.596, stretches 0.579. Added to the offset, the same groups score 0.645, 0.567, 0.546, 0.555 and 0.558.
- The averaging puts its weight on booms (0.31), process (0.31), fiscal (0.17) and funding (0.14); process's departure ranks at 0.467 and fiscal's at 0.511.
- Outside JST (2,212 rows, 54 onsets) nothing ranks: issued 0.481, offset 0.462, every group 0.34-0.54.

Reading: at the JST countries the groups learn the signal the reference logit finds, and the theory offset, which ranks at chance and spreads as much across countries as they do, buries it; the averaging then gives half its weight to groups without signal. Outside JST the inputs carry nothing the lattice can use.

## Banking without the theory offset: t155 (bnm-ris)

Written 26 November 2026, before any run, at the user's word ("go"). The diagnosis above found that on t150-base banking's theory offset (--theory-offset, t104) ranks at chance at the JST countries (AUC 0.492) and spreads across countries by as much as the groups' signal, while each group's departure from it ranks at up to 0.712. The offset was adopted when banking's AUC was 0.37 (t97 took it to 0.65), so without it the groups learn against the base rate instead and may not keep their departures' ranking; only a run tells.

Run t155: t150-base's command with `--theory-offset true` and `--theory-world true` removed (the second extends the first's theory). `--recession-hold rows` stays: its row columns apply to every group without the offset. Checks fixed before the run: every kind but banking crises matches t150-base byte for byte (no other kind reads banking's forecasts); banking differs. If another kind differs it is scored as well. Rule, banking crises against t150-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC). Beside it: within-year AUC, level r, rank 0's table, the alert table and episodes, and node_tap.clj/node_tap.py on t155's command (third argument `--theory-offset,--theory-world`) for the issued AUC and log score at the JST countries 2003-2020 and outside them, each group's AUC and the averaging's weights. Adoption is the user's. No changes after the result.

Result of t155 (26 November 2026). **Fail: the ranking improves at the JST countries, but forecasts rise everywhere and the pooled Brier score falls.**

- Checks held: only banking crises differ from t150-base; the tap's issued forecasts match t155's world run (2,600 rows, largest difference 0.0).
- Banking year nodes against t150-base, Brier by fold: 2003-06 +0.00034 [-0.00058, +0.00171], 2007-09 +0.00150 [-0.00083, +0.00524], 2010-12 -0.00092 [-0.00162, +0.00002], 2013-19 -0.00051 [-0.00104, +0.00021], 2020-22 -0.00147 [-0.00179, -0.00114] LOSS (thin, 0 onsets, cannot veto); pooled -0.00026 [-0.00075, +0.00050]. No fold gains significantly, and pooled Brier falls, so dominance cannot apply: a fail on the fold rule as amended 18 and 20 November.
- Pooled AUC 0.550 -> 0.607, within-year AUC 0.575 -> 0.559, level r -0.03 -> -0.05. Alert cost +0.0000 [-0.0012, +0.0008]: banking alerts on almost no rows in either run (largest p under 0.2), and both banking episodes (2006, 2007) are still missed; 8 of 21 caught, as before.
- Rank 0's table: mean p rises in every band (9+: 0.036 -> 0.051 against a rate of 0.029; never: 0.037 -> 0.052 against 0.095). Mean issued p is 0.052 against a 2003-2022 rate of 0.032 (t150-base 0.037).
- Tap, JST 2003-2020: issued AUC 0.608 -> 0.645, log vs constant -0.0183 -> -0.0012. The averaging puts 0.80 on booms (AUC 0.692); funding 0.701, bank-equity 0.689 and contradiction 0.673 now rank on their own. Outside JST: issued AUC 0.481 -> 0.479, log -0.0034 -> -0.0093, mean p 0.051 against a rate of 0.024.
- Reading: without the offset the JST ranking comes close to the reference logit (0.645 against 0.699), so the offset was hiding it, as the diagnosis said. But the offset also set banking's level, and outside JST, where nothing ranks, forecasts now run at twice the rate; that over-forecast costs more Brier than JST gains. Removing the offset alone is not the fix. A follow-up would keep the groups' ranking and restore the level outside JST (an intercept or level-only offset, or the offset only where the panel's data are missing); that is a new registration.
- Not adopted unless the user decides otherwise.

## Banking's theory offset outside the panel only: t156 (bnm-ris, after t155)

Written 26 November 2026, before any run, at the user's word ("1"). t155 found that without the theory offset banking's groups rank at the JST countries (issued AUC 0.645, log vs constant -0.0183 -> -0.0012), but forecasts outside the panel, where nothing ranks, rose to twice the rate (mean p 0.051 against 0.024), and pooled Brier fell. The offset hides the ranking at the panel and holds the level outside it.

- `--theory-outside-panel true` (needs --theory-offset true): bnm.lattice-banking/year-offset gives the year node no offset at a Macrohistory panel country; every other country and every aggregate reads the offset as before. The theory itself is fitted as before.

Run t156: t150-base's command with `--out t156 --theory-outside-panel true`. Checks fixed before the run: every kind but banking crises matches t150-base byte for byte; banking differs, and the tap's issued forecasts match the world run. If another kind differs it is scored as well. Rule, banking crises against t150-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC). Beside it: within-year AUC, level r, rank 0's table, the alert table and episodes, and node_tap.clj/node_tap.py on t156's command for the issued AUC, log score and mean p at the JST countries 2003-2020 and outside them, each group's AUC and the weights; t155's tap beside it. Against t155 on the same rule, reported beside. Adoption is the user's. No changes after the result.

## The 26 November review: scorecard, reference models, recalibration (bnm-7yg)

Written 26 November 2026, before any result below, at the user's word ("go"; "complete all 5 improvements, and test in between steps"). An external review of t150-base (bnm-7yg) found the year-node averaging forgets at 0.995 per year origin (a 138-year half-life) and so selects rather than averages; the year reads its own downscaled forecast back through the quarters (:up-net-of-downscale, bnm-56c.2, is off in the base); the headline AUC mixes country ranking with timing; and the lattice loses signal a small model keeps (banking, above). Five steps, each scored before the next: (1) a scorecard, (2) reference models, (3) level separated from ranking, (4) selective recalibration, (5) the echo removed. The fold rule as amended 18 and 20 November stays the acceptance rule; the scorecard is reported beside it unless the user decides otherwise.

Step 1, docs/studies/scorecard.py (5690ed8): per kind, on bnm.alerts' rows, pooled and within-origin AUC, average precision, mean p over the rate, level r, the top decile, Brier and log skill against two causal baselines (clim, the rate over rows resolved 48 months before the origin; own, the country's own resolved rate shrunk to clim by 5 rows), recall when each origin alerts its top 10%, and the alert cost at 0.2 against the cheaper constant. A tool, not a model change.

Step 2, reference models (no model change): docs/studies/reference_tap.clj runs every kind's year node on t150-base's command with bnm.lattice's :tap (its issued forecasts checked against t150-base's) and writes each country row's outcome, when it became known and the inputs x the node's models read. docs/studies/reference.py refits at each December origin 2003-2022, on rows known by then, a ridge logit on x (standardized, prior N(0, 1)) and the same with the country's own resolved rate added; each is scored as a run with the scorecard beside t150-base, banking also at the JST countries and outside them. Reading fixed before the result: where a reference beats the lattice on the scorecard's log skill against clim, the lattice is losing signal its own inputs carry.

Step 4, docs/studies/recalibrate_intercept.py: at each December origin the year country log odds move by one intercept, fitted (prior N(0, 1)) on the rows resolved 48 months before within the trailing 10 years; ranking within an origin is unchanged. Run t157-recal: t150-base with inflation crises recalibrated (the review's case: within-origin AUC 0.828, mean p a quarter of the rate). Rule, inflation crises against t150-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC), with the scorecard beside. Every other kind recalibrated the same way is reported for information only (t157-recal-all), not as a candidate: the review expects banking and sovereign defaults to need timing, not level, and T8's online map lost on them. Adoption is the user's. No changes after the result.

Result of step 4, t157-recal (26 November 2026). **Inflation crises pass; recalibrating every kind would lose.**

- Inflation against t150-base, Brier by fold: +0.00003, +0.00000, -0.00000, +0.00075 [-0.00037, +0.00270], +0.00089 [-0.00085, +0.00294]; pooled +0.00040 [-0.00011, +0.00106], log +0.00357. No fold lost: a pass on the fold rule as amended 18 and 20 November. Alert cost +0.0009 [-0.0031, +0.0072] (5.1% of onsets alerted against none). Pooled AUC 0.792 -> 0.738 with within-origin AUC 0.828 unchanged: the shift moves whole origins, from +0.0 to +0.5 before 2015 to +1.5 to +1.7 from 2016 as the 2010s' under-forecast enters the window. Scorecard: mean p over the rate 0.24 -> 0.76, top decile p 0.014 -> 0.051 against a rate of 0.053; log skill against clim +0.0083 -> +0.0119.
- For information, every kind recalibrated the same way (t157-recal-all), pooled Brier against t150-base: banking -0.00075 [-0.00137, -0.00008] (a loss), food -0.00213, growth -0.00376, fiscal -0.00223, conflict -0.00079, currency -0.00015, protest -0.00010, war -0.00005; coup +0.00029, violence +0.00025, sovereign +0.00039, market +0.00364. Pooled AUC falls at nine kinds. An intercept shift helps only where the level is wrong and steady; where the error follows the waves (banking, food, growth) it lags them, as T8 found.
- Recommendation: adopt the recalibration at inflation crises only, as a post-processing layer. The user's decision.

Decision (26 November 2026, the user): adopt the intercept recalibration at inflation crises. It enters the base as `bnm.world-run --recalibrate-intercept inflation_crisis` (bnm.recalibrate-intercept, the study's method ported; on t150-base it matches t157-recal on every inflation year row 2003-2022 to 1e-9), applied after the run at every December origin from 2003, so issues from the ledger carry it. The base of record becomes t157-base, t150-base's command with the option, once its build checks: every kind but inflation crises byte for byte t150-base's, inflation crises t157-recal's on 2003-2022.

Result of t156 (26 November 2026). **Pass by dominance: banking ranks at the JST countries as the reference logit does, and its level holds outside.**

- Checks held: only banking crises differ from t150-base; the tap's issued forecasts match t156's world run.
- Banking year nodes against t150-base, Brier by fold: 2003-06 +0.00069 [-0.00013, +0.00195], 2007-09 +0.00105 [-0.00021, +0.00305], 2010-12 +0.00032 [-0.00009, +0.00098], 2013-19 -0.00017 [-0.00025, -0.00008] LOSS, 2020-22 -0.00019 (0 onsets, cannot veto); pooled +0.00025 [-0.00003, +0.00074], log +0.00220. Alert cost +0.0012 [+0.0000, +0.0035]; pooled AUC 0.550 -> 0.592. All three gain on their points, so under the fold rule as amended 20 November t156 **passes by dominance**, its 2013-19 loss named. Within-year AUC 0.575 -> 0.657; level r -0.03 -> -0.19. Both banking episodes are still missed (2006 0.038, 2007 0.026); 8 of 21 caught.
- Scorecard, JST countries: AUC 0.641 -> 0.697 (the reference logit 0.699), log skill against clim -0.0013 -> +0.0146, mean p over the rate 0.54 -> 0.75. Outside JST: mean p over the rate 1.47 -> 1.36, log skill +0.0057 either way, AUC 0.481 -> 0.456 (nothing ranks there in either run).
- Tap, JST 2003-2020: issued AUC 0.672, log vs constant +0.0023 (t150-base 0.608 and -0.0183, t155 0.645 and -0.0012). Booms carries 0.67 of the weight, process 0.16.
- Against t155: pooled +0.00051 [-0.00002, +0.00095], a pass; keeping the offset outside the panel recovers t155's loss there.
- Recommendation: adopt. The user's decision.

Decision (26 November 2026, the user): adopt t156. The base of record becomes t157-base: t150-base's command with `--theory-outside-panel true --recalibrate-intercept inflation_crisis`, once its build checks: banking crises byte for byte t156's, inflation crises t157-recal's on 2003-2022 (and differing from t150-base only in year country rows at December origins from 2003), every other kind byte for byte t150-base's.

Result of step 2, reference models on t150-base (26 November 2026). **The reference beats the lattice only at conflict and war onsets, and only slightly; elsewhere the lattice carries more than its inputs give a plain logit.**

- Checks held: the tap's issued forecasts match t150-base's on every kind, 2003-2022 (max difference 0.0).
- Log skill per row against clim, lattice / ref / ref+own: conflict +0.0609 / +0.0649 / +0.0658; war +0.0218 / +0.0265 / +0.0274; banking at the JST countries -0.0013 / -0.0011 / -0.0129 (a tie). The lattice wins everywhere else: banking +0.0047 / -0.0131 / -0.0130 (outside JST +0.0057 / -0.0150 / -0.0130), coup +0.0263 / +0.0233 / +0.0223, currency +0.0261 / +0.0236 / +0.0187, fiscal +0.0358 / +0.0079 / +0.0130, food +0.0254 / -0.1035 / -0.0951, growth +0.0422 / -0.0152 / -0.0126, inflation +0.0083 / +0.0006 / +0.0007, market +0.0849 / -0.0662 / -0.0556, protest +0.0254 / +0.0102 / +0.0152, sovereign -0.0007 / -0.0083 / -0.0075, violence +0.0514 / +0.0460 / +0.0473. Pooled, kinds equal: +0.0317 / -0.0003 / +0.0020.
- Ranking: the reference's within-origin AUC is higher at currency crises (0.785 against 0.756) and banking's pooled AUC at the JST countries (0.689 against 0.641; t156 since reaches 0.697). Own history alone still matches the lattice's log skill at protest surges (+0.0256) and beats its AUC there (0.821 against 0.785).
- Reading, as fixed: the lattice loses signal its inputs carry at conflict and war onsets (0.004 to 0.006 per row), and did at banking's JST countries before t156. It is not losing it broadly: the hierarchy, offsets and averaging add 0.03 per row pooled over a plain logit on the same inputs. So step 3 should not remove the averaging; what the review's diagnosis leaves to test is its memory.

The t157-base build (26 November 2026, 45 minutes): checks held. Banking crises match t156 byte for byte; inflation crises match t157-recal on every year country row 2003-2022 (max difference 1.7e-16) and differ from t150-base only in year country rows at December origins from 2003; the other eleven kinds match t150-base. bnm.ledger's base is t157-base (twenty-second note to L1).

## Step 3, the year averaging's memory: t158 (bnm-7yg.3)

Written 26 November 2026, after step 2's result and before any run. The year node's averaging forgets at 0.995 per year origin, a half-life of about 138 years, so its weights select one group model early and hold it (the review's section 3); currency crises (t140) and violence surges (t149) already passed at a ten-year half-life, and food (t153) was neutral at ten years because fourteen years later it still kept about 40% of the early evidence. The level is already partly separated from the ranking: --frailty-gauges (t69) moves the world gauges into a common shock learned once per origin, and t156 removes banking's theory offset at the JST countries. Step 2 found the averaging adds signal, so it stays; only its memory is tested.

Run t158: t157-base's command with `:forget-half-life 5` added to its `--set` map. Currency crises and violence surges keep their own ten years (--kind-set merges after --set), so they should match t157-base byte for byte; if they do not, that is reported. Checks fixed before the run: those two kinds match t157-base; every other kind differs. Rule, each kind against t157-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it the scorecard, the alert table, rank 0's table and the year node's top weights in 2008, 2015 and 2020 at conflict onsets, war onsets and banking crises. Adoption is the user's, kind by kind or as a whole. No changes after the result. t159 runs after t158.

Result of t158 (26 November 2026). **Conflict onsets pass; ten kinds fail. A five-year memory switches the year's weights sooner; it does not make them average.**

- Checks held: currency crises and violence surges match t157-base byte for byte; the other eleven differ.
- Against t157-base, pooled Brier (fold rule as amended 18 and 20 November): conflict onsets +0.00025 [-0.00054, +0.00091], no fold lost, **pass**; log +0.00240, AUC 0.846 -> 0.845, within-origin 0.855 -> 0.859, alert cost +0.0009; log skill against clim +0.0609 -> +0.0633 (step 2's reference +0.0649). Fails: coup -0.00033 [-0.00059, -0.00007] (2020-22 lost; a pooled loss clearing zero), market -0.00459 (2013-19 lost), fiscal -0.00086, protest -0.00062 (2013-19 lost; AUC 0.785 -> 0.803), war -0.00010, banking -0.00007 (AUC 0.592 -> 0.578), sovereign -0.00005 (two folds lost), inflation -0.00005 (log +0.00316 [+0.00044, +0.00703]; AUC 0.738 -> 0.798), food +0.00002 (2010-12 lost), growth +0.00045 with 2003-06 and 2007-09 lost (within-origin AUC 0.609 -> 0.515). Pooled alert cost +0.0000 [-0.0060, +0.0066]; scorecard pooled log skill against clim +0.0321 -> +0.0310.
- Weights (mean over country rows): conflict onsets 'history' 1.00 in 2008 in both; in 2015 t157-base 'history' 0.92, t158 'all' 0.99; 'all' 1.00 in 2020 in both. War onsets 2015: t157-base 'history' 0.70 / 'all' 0.27, t158 violence 0.35 / all 0.32 / down 0.32. Banking spreads: top weight 0.91 ('booms', 2015) -> 0.29. Only banking's weights spread; elsewhere the shorter memory hands the whole weight to another model sooner.
- Reading: the year averaging's long memory is not, in general, costing the lattice; shortening it loses at most kinds. Conflict onsets gain because the switch from own history to 'all' comes five years earlier, which is the reference's gap (step 2).
- Recommendation: adopt the five-year memory at conflict onsets only (`--kind-set "conflict_onset" {:forget-half-life 5}`), as a base build checked against t158's conflict onsets byte for byte and every other kind t157-base's; nothing else from t158. The user's decision.

Decision (26 November 2026, the user): adopt the five-year memory at conflict onsets only. The base of record becomes t158-base: t157-base's command with `"conflict_onset" {:forget-half-life 5}` added to its `--kind-set` map, once its build checks: conflict onsets byte for byte t158's, every other kind byte for byte t157-base's. It is built after t159, one run at a time.

## Step 5, the year's echo through the quarters removed: t159 (bnm-7yg.5)

Written 26 November 2026, before any run. Every kind's quarter nodes take an offset from the year's latest forecast (:downscale, pool 0.5) and pass their states back up to the year, so the year reads its own forecast back (docs/LOOP-AUDIT.md L2, critical issue 1; the review's section 4). `:up-net-of-downscale` (bnm-56c.2) has a node with :downscale pass up its log odds less the part of its offset that came down; it exists and is tested but is off in the base. It cuts route L2 only, not the four others the audit lists.

Run t159: t157-base's command with `:up-net-of-downscale true` added to its `--set` map. Checks fixed before the run: every kind's forecasts differ from t157-base (each has quarters with :downscale); if one does not, that is reported. Rule, each kind against t157-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it the scorecard (within-origin AUC, level r, log skill against clim and own), the alert table and rank 0's table. Adoption is the user's, kind by kind or as a whole. No changes after the result.

Result of t159 (26 November 2026). **Five kinds gain clearly with the echo cut: banking crises, conflict onsets, coups, violence surges and war onsets; seven fail.**

- Checks held: every kind's forecasts differ from t157-base.
- Passes against t157-base, pooled Brier (log; pooled AUC; alert cost): banking +0.00204 [+0.00078, +0.00358] (+0.01572; 0.592 -> 0.764; +0.0094), conflict +0.00741 [+0.00466, +0.01118] (+0.02770; 0.846 -> 0.891; +0.0466 GAIN), coup +0.00461 [+0.00300, +0.00654] (+0.02307; 0.781 -> 0.858; +0.0373 GAIN), violence +0.00521 [+0.00261, +0.00811] (+0.02810; 0.735 -> 0.833; +0.0407 GAIN), war +0.00302 [+0.00131, +0.00508] (+0.01356; 0.867 -> 0.911; +0.0235 GAIN). No fold lost at any of them; the gains grow in the later folds (conflict 2013-19 +0.01422, coup 2020-22 +0.01097). Inflation passes with no change worth the name (+0.00000; its rows are recalibrated after the run).
- Fails: currency -0.00075 [-0.00131, -0.00018] (2003-06 and 2010-12 lost), protest -0.00158 [-0.00359, -0.00005] (2013-19 lost; AUC 0.785 -> 0.824), food -0.00110 (2020-22 lost; alert cost -0.0137 LOSS), market -0.00753 (2003-06 lost), fiscal -0.00375, growth +0.00090 with three folds lost, sovereign -0.00005.
- Scorecard pooled: AUC 0.721 -> 0.754, within-origin 0.722 -> 0.753, log skill against clim +0.0321 -> +0.0371, recall at the top 10% 0.324 -> 0.387.
- Causality: the net state subtracts `down`, the offset the quarter took from the year's forecast as issued at the same origin (bnm.lattice, the book's :s), known at issue; the errors fed back still use the issued p. No new input enters.
- Recommendation: adopt the cut at banking crises, conflict onsets, coups, violence surges and war onsets (`:up-net-of-downscale true` in each one's `--kind-set` entry). Conflict onsets then carry t158's memory too, a combination neither run scored, so the build is a candidate (t160) scored at conflict onsets against t158-base on the same rule, the other four checked byte for byte against t159. The user's decision.

Decision (26 November 2026, the user): adopt the cut at banking crises, conflict onsets, coups, violence surges and war onsets.

## The echo cut at five kinds on t158-base: t160 (bnm-7yg.5)

Written 26 November 2026, before the run. Run t160: t158-base's command with `:up-net-of-downscale true` added to the `--kind-set` entries of banking crises, conflict onsets, coups, violence surges and war onsets (each kind's existing entry kept). Checks fixed before the run: banking crises, coups, violence surges and war onsets match t159 byte for byte; the other seven but conflict onsets match t158-base. Rule, conflict onsets (t158's memory with the cut, a combination not yet scored) against t158-base: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC), with the scorecard beside. If the checks hold and conflict onsets pass, t160 is the base of record (the user's decision above, given before the result); if conflict onsets fail, that is reported and the user decides. No changes after the result.

The t158-base build (26 November 2026, 42 minutes): checks held. Conflict onsets match t158 byte for byte; the other twelve kinds match t157-base. The ledger stays at t157-base until t160 reports, since t160 would replace it at once.

Result of t160 (26 November 2026, 43 minutes). **Checks held and conflict onsets pass; t160 is the base of record.**

- Checks: banking crises, coups, violence surges and war onsets match t159 byte for byte; the other seven but conflict onsets match t158-base.
- Conflict onsets against t158-base: every fold gains, each interval clearing zero (2003-06 +0.00005, 2007-09 +0.00470, 2010-12 +0.00716, 2013-19 +0.01254, 2020-22 +0.01192); pooled Brier +0.00793 [+0.00535, +0.01105], log +0.02983; AUC 0.845 -> 0.902, within-origin 0.859 -> 0.910; alert cost +0.0602 [+0.0295, +0.1008] GAIN. A pass. Against t159 (the cut without the memory): pooled +0.00077 [-0.00038, +0.00200], 2013-19 -0.00096 within noise; the memory adds a little on top of the cut.
- Pooled alert cost against t158-base +0.0132 [+0.0086, +0.0184] GAIN. Scorecard pooled, kinds equal (t158-base -> t160): AUC 0.721 -> 0.756, within-origin 0.722 -> 0.749, log skill against clim +0.0323 -> +0.0408, against own history +0.0297 -> +0.0381, recall at the top 10% 0.323 -> 0.388. Conflict onsets' log skill against clim +0.0931, above step 2's reference (+0.0649).
- By the user's decision given before the result, bnm.ledger's base is t160 (twenty-third note to L1). The 26 November review's five steps are done (bnm-7yg).

## The 26 November adoptions on a held-back block, 1990-2002 (bnm-7yg.7)

Written 26 November 2026, before any score below, at the user's word ("let's try see if the still open items help tighten things up more"). Every adoption of 26 November (t157-base: banking's offset outside the JST panel and inflation's recalibration; t158-base: conflict's five-year memory; t160: the echo cut at five kinds) was chosen on December origins 2003-2022, and none of them has been scored on earlier origins. Origins 1990-2002 are not clean: onsets before 2003 set priors and the anatomy's tensions (PHASE-CHANGES, the anatomy), and the runs learn online from the start. But those priors are the same in every run compared here, so the block tests whether the *changes* hold on years no decision read.

Scores, all from the existing runs (no new run), year nodes, December origins 1990-2002, bnm.links --runs with --from 1990 --to 2002 (pooled Brier and log with their intervals, AUC) and bnm.alerts with the same years: t160 against t150-base (the five adoptions together), and step by step t157-base against t150-base, t158-base against t157-base, t160 against t158-base, each at the kinds it changed. Inflation's recalibration starts at 2003, so it is not tested here. Reading fixed before the result: an adoption whose 1990-2002 pooled Brier difference has the other sign from its 2003-2022 one, with its interval clearing zero, does not generalize and is reported for the user's decision; one with the same sign, or within noise, is consistent. Nothing is reverted without the user.

Result (26 November 2026). **Consistent, but the block tests little: most of the changes barely act before 2003.**

- t160 against t150-base, year nodes 1990-2002: pooled Brier +0.00013 [-0.00008, +0.00031], log +0.00049; coups +0.00151, banking +0.00001, conflict, war and violence about 0.00000. Alert cost +0.0018 [-0.0015, +0.0051] (coups +0.0180 [-0.0023, +0.0389]); episodes caught 2 of 8, as t150-base.
- Step by step: banking's offset outside the panel (t157-base) -0.00011 [-0.00047, +0.00017], the other sign from 2003-2022 but within noise; conflict's memory (t158-base) -0.00000; the echo cut (t160 against t158-base) +0.00033 [-0.00018, +0.00077], coups +0.00151, banking +0.00013, violence -0.00001, conflict and war +0.00000.
- On the rule fixed above, no adoption fails to generalize. But at conflict onsets, war onsets and violence surges the runs barely differ before 2003, so the block is not evidence for them either way; only coups and banking were tested, and both hold. A real test of the five adoptions needs origins no decision has read: the 2027-Q1 issue on t160 (bnm.ledger), scored as its outcomes resolve.

## Diagnosis: food price shocks' global wave and domestic part on t160 (bnm-7yg.6)

Written 26 November 2026, before any result, at the user's word ("let's do food split first"). Food price shocks are a country's twelve-month food inflation at 15% or more and 10 points above its own previous five years' mean; in 2020-22 half of all countries had one at once and the year node issued 0.16-0.26 (t153). The review's item: split the global wave from the domestic part. Before any model change, docs/studies/food_split.py measures on t160's food year country rows at December origins 2003-2022:

1. how much of the outcomes' variance is the origin's level (the share of countries in a shock, beyond binomial noise);
2. whether the world FAO food index's twelve-month change, as published by the origin, tracks that level, and how well t160's mean p does (level r);
3. the Brier gain if each origin's level were known (an oracle bound, ranking kept), and the gain from a causal level model: at each origin, the gap between the logit of the rate and of t160's mean p regressed on the world index's change over origins resolved 48 months before, and applied as a shift;
4. the domestic part: t160's within-origin AUC, against a country's own food inflation known at the origin net of the world index's change.

Reading fixed before the result: if (3)'s causal gain is a sizable part of the oracle bound, a global food node (the wave forecast once per origin from world prices and read by every country as an offset) is worth building as a candidate; if not, the wave is not predictable from world prices at the year's horizon, and the split is not pursued for level. Likewise for (4) and the domestic part. No model change and no adoption follow from the diagnosis alone.

Result (26 November 2026, docs/studies/food_split.py on t160). **The global wave is real but not forecastable from world prices at the year's horizon, and the domestic ranking is about the country's own food inflation. The split is not pursued.**

- (1) The origin's level carries 0.16 of the outcomes' variance beyond binomial noise; the waves are 2006-07 (rates 0.42, 0.31) and 2020-21 (0.49, 0.50), elsewhere 0.01-0.18.
- (2) r(rate, world food index's twelve-month change published by the origin) +0.60 over the 20 origins; r(t160's mean p, the same) +0.39; t160's level r +0.34. The index read at December 2019 was +0.045 before the 2020 wave; the correlation rests on 2006-07 and 2021.
- (3) Brier on these rows: t160 0.14467; with each origin's level known 0.11067 (an oracle bound of +0.034, ranking kept); with the causal level model on the world change 0.14654 (-0.00188, a loss). The model's intercept learns -0.9 to -1.4 from 2003-06, when t160's year node issues 0.42-0.55 against rates of 0.10-0.18 (bnm-56c.26, the prior before any outcome), and carries that into 2020-21; with ten to fifteen resolved origins the slope on world prices cannot be learned apart from it.
- (4) Within-origin AUC: t160 0.591; the country's own food inflation known at the origin alone 0.603 (all 2913 rows); net of the world change 0.603. The lattice's ranking adds nothing over the latest food inflation reading.
- Reading, as fixed: the causal gain is negative, not a sizable part of the oracle bound, so a global food node is not built; nor is a domestic split (own inflation net of world prices ranks as the raw reading). The world index already enters the year node with a theory prior (--leading); what is missing is the wave's timing, which the published world index does not give twelve months ahead. Recommendation: close the food split; leave food as in t160. The user's decision.

Decision (26 November 2026, the user): close the food split; food stays as in t160.

## Diagnosis: sovereign defaults, liquidity against solvency, on t160 (bnm-7yg.6)

Written 26 November 2026, before any result, at the user's word ("sovereign"). Sovereign defaults are t160's weakest kind (pooled AUC 0.596, log skill against clim about 0). Its theory offset (t109) is one pooled logit on external debt, reserves, inflation, growth and the US policy rate's two-year change, so a solvency default (debt too high) and a liquidity default (debt moderate, reserves or the current account run out) share every slope. docs/studies/sovereign_split.py, on t160's sovereign year country rows at December origins 2003-2022, with each country's inputs as published by the origin (data/slow/series.tsv):

1. splits the rows at Manasse and Roubini's (2009) first branch, external debt at 50% of GNI as read at the origin (rows without it a third group), and reports onsets, rate, t160's mean p and t160's AUC in each;
2. refits at each December origin, on rows resolved 48 months before, a ridge logit (prior N(0, 1), standardized inputs, docs/studies/reference.py's fit) on external debt, government debt, reserves, the current account, inflation and growth, (a) pooled and (b) split, one logit per debt group, and scores both beside t160 (Brier, log, AUC, within-origin AUC) on the rows all three have.

Reading fixed before the result: if (b) beats (a) on log score and Brier, and either reaches t160 at its AUC or log score, a split theory offset (one logit per debt group) is worth a candidate run; if (b) does not beat (a), the two kinds of default do not need different drivers in these data and the split is not pursued. No model change and no adoption follow from the diagnosis alone.

Result (26 November 2026, docs/studies/sovereign_split.py on t160). **The split does not beat the pooled logit; the larger finding is that the country inputs rank defaults backwards in 2003-2022.**

- (1) External debt at or above 50% of GNI: 809 rows, 55 onsets, rate 0.068, t160 mean p 0.069, AUC 0.481. Below: 1197 rows, 29 onsets, rate 0.024, mean p 0.051, AUC 0.434. Not published by the origin: 1211 rows, 17 onsets, rate 0.014, mean p 0.042, AUC 0.797 (the rich countries without World Bank debt statistics, which rarely default). t160's pooled AUC of 0.596 comes from between the groups; within each debt group it ranks worse than chance.
- (2) Causal refits on external and government debt, reserves, the current account, inflation and growth (3217 rows, 101 onsets): t160 Brier 0.03097, log -0.14301, AUC 0.596, within-origin 0.676; pooled logit 0.03109, -0.14690, 0.442, 0.516; split logit 0.03186, -0.14759, 0.582, 0.628. Within the groups the logits' AUCs are 0.36-0.43.
- Reading, as fixed: the split does not beat the pooled logit on log score or Brier, so the split is not pursued. Beyond the reading: refit on rows from 1975 to 48 months before each origin, the literature's inputs rank 2003-2022's defaults below chance (AUC 0.442): the countries that defaulted looked less indebted and better reserved, at the origin, than those that did not. Candidates, not tested here: debt and reserves left high by an earlier default (the aftermath stocks, t137, which t160 decays for this kind), the 2020 wave (14 onsets, from the Global Macro Database's crisis years) being a different event from the 1980s-90s defaults the refit learns from, and the publication lag of the World Bank's debt statistics. Recommendation: close the split; if the user wants, a diagnosis of why the inputs rank backwards (by origin year, without 2020, and by time since the last default). The user's decision.

## Diagnosis: why the sovereign inputs rank 2003-2022's defaults backwards (bnm-7yg.6)

Written 26 November 2026, before any result, at the user's word ("diagnose"), after the split diagnosis above. docs/studies/sovereign_backwards.py, on the same rows and inputs (t160's sovereign year country rows at December origins 2003-2022, inputs as published by the origin), reports rows, onsets, rate, t160's AUC, each input's AUC alone with the theory's sign (external and government debt and inflation up, reserves, the current account and growth down) and the pooled logit's AUC (the split study's causal refit), in groups:

1. by development fold (2003-06, 2007-09, 2010-12, 2013-19, 2020-22), and 2003-2022 without 2020-22;
2. by time since the country's last default known at the origin (onset month plus 18 months at or before it; econ-events.csv): none since 1970, 0-8 years, 9 years or more;
3. by the external debt reading's age at the origin (months from its period's end), at or under 24 months against older;

and lists 2020-22's onsets with their inputs. Reading fixed before the result: an input whose AUC is at or above 0.6 in some group and under 0.5 overall points to that group as where the ranking breaks; if the backward ranking is confined to 2020-22, the 2020 wave is the cause; if to the 0-8 year group, the aftermath stocks are; if to stale readings, the publication lag. No model change follows from the diagnosis alone.

Result (26 November 2026, docs/studies/sovereign_backwards.py on t160). **The inputs do not rank backwards; the refit logits do. A correction to the split diagnosis's reading above.**

- Each input alone, with the theory's sign, 2003-2022 (3217 rows, 101 onsets): external debt AUC 0.655, growth 0.613, the current account 0.561, government debt 0.540, reserves 0.484, inflation 0.475. Without 2020-22: external debt 0.658. By fold external debt is 0.61-0.84 in every one (2013-19, 53 onsets, 0.614); by time since the last known default 0.672 (none), 0.615 (0-8 years), 0.631 (9+). The external debt readings are all at most 24 months old at the origin (8 rows older).
- The pooled refit logit: 0.442 overall, 0.429 in 2013-19, 0.393 at 9+ years. t160: 0.596 overall but 0.497 among countries with no default since 1970 and 0.459 at 9+ years; its theory offset alone (step 2's tap) 0.588, within-origin 0.617, and the issued p less the offset (the year models' own part) 0.552.
- Against the reading fixed above: no input breaks in one group only; the backward ranking is not confined to 2020-22 (0.441 without it), to the aftermath (0-8 years is the best band for the logit, 0.484) or to stale readings. What breaks is the combination: refit on earlier decades, the logit gives weight to inputs that ranked defaults then but not since (inflation, reserves), and the 2003-2022 ranking falls below what external debt alone gives. The split study's sentence that "the literature's inputs rank 2003-2022's defaults below chance" should read: the logit refit on them does; external debt alone ranks them at 0.655.
- Next, registered here before it is read: the theory offset's coefficients by origin (docs/studies/sovereign_theory_fits.clj, refit as bnm.kind-theory/with-theory fits them), to see which slopes take the sign against the theory and when.

Result of the coefficients (27 November 2026, docs/studies/sovereign_theory_fits.clj, refit as bnm.kind-theory/with-theory fits them on every December origin's known rows). **No slope takes the sign against the theory; the fit is set by the decades before 2003.** On the inputs' standardized scale, at 2003, 2008, 2013, 2018 and 2022: external debt +0.249, +0.254, +0.266, +0.282, +0.272; reserves -0.124 to -0.146; inflation +0.204 to +0.221; growth -0.030 to -0.101; the US rate's change +0.005 to +0.014; the share imputed about -0.12. Of 615 training onsets at 2022, 528 were known by 2003. So the theory's weight on inflation, nearly external debt's, and on reserves comes from the 1970s-1990s, when they ranked defaults; in 2003-2022 they do not (AUC alone 0.475 and 0.484), and the offset (0.588) ranks below external debt alone (0.655). A first refit had trained on the five printed origins only (a bug in the script, fixed before this result).

--theory-signs (6d3c3cd: a slope fit against its declared sign held at zero, the signs Manasse and Roubini's) is built and tested but changes nothing for sovereign defaults, since every slope already has its sign. It stays, off by default, as a guard.

## The sovereign theory's fit with a ten-year memory: t161 (bnm-7yg.6)

Written 27 November 2026, before the run, after the coefficients above, at the user's word ("we need to fix the inputs rank defaults backwards"). bnm.theory/fits :half-life h weights each training row 0.5^(age / h years) at each origin's fit (--theory-half-life kind:years), so the theory tracks drivers that change. h = 10 years, the memory already used by the year averaging at currency crises and violence surges (t140, t149), fixed before any score of it.

Run t161: t160's command with `--theory-half-life sovereign_default:10`. Checks fixed before the run: every kind but sovereign defaults matches t160 byte for byte. Rule, sovereign defaults against t160: the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it the scorecard (pooled and within-origin AUC, level r, log skill against clim and own), the alert table and rank 0's table. Adoption is the user's. No changes after the result.

Result of t161 (27 November 2026, 40 minutes). **A pass on the rule, by the level; the ranking is not fixed.**

- Checks held: only sovereign defaults differ from t160.
- Against t160, Brier by fold: 2003-06 +0.00071 [+0.00037, +0.00101], 2007-09 +0.00075 [+0.00053, +0.00099], 2010-12 +0.00074 [+0.00012, +0.00129], 2013-19 -0.00022 [-0.00109, +0.00054], 2020-22 -0.00028 [-0.00135, +0.00069]; pooled +0.00028 [-0.00016, +0.00070], log +0.00161. No fold lost: a pass. Alert cost +0.0006 [-0.0006, +0.0028]; pooled AUC 0.596 -> 0.569, within-origin 0.676 -> 0.681, level r -0.50 -> -0.46.
- Scorecard: mean p over the rate 1.65 -> 1.28; log skill against clim -0.0007 -> +0.0009, against own +0.0084 -> +0.0100. Rank 0's table: every band's p falls by about a fifth (9+ years 0.055 -> 0.043 against a rate of 0.029, never 0.039 -> 0.029 against 0.023).
- The backward ranking stays: t161's AUC with no default since 1970 0.476 (t160 0.497), at 9+ years 0.431 (0.459), with external debt alone 0.672 and 0.631 there. The gain is the level: the ten-year memory lowers an offset that the decades before 2003 had set too high; the 2003-2012 folds gain, the later ones lose within noise.
- Recommendation: t161 passes the rule, so it is a candidate for its calibration (a fifth off an over-forecast, log skill against clim to positive), at a pooled AUC cost of 0.027; it does not do what it was built for. The user's decision. The ranking needs a different change: which part of the issued p carries inflation's and reserves' weight is the next question (the theory's coefficients under the memory, and the year models' weights).
- Decision (27 November 2026, the user): adopt t161; the base of record is t161 (twenty-fourth note to L1). The ranking diagnosis follows.

## Which part of sovereign defaults' issued forecast ranks backwards (bnm-7yg.6)

Registered 27 November 2026, before any run. A diagnosis, no model change; nothing is adopted from it.

Seen already (weights.tsv of t160 and t161): the year country node's averaging puts about all its weight on the `history` group from 2008 (`contradiction` in 2003). That group reads `:since-last :own10 :own30` on top of the mean offset (the theory's offset, plus what the node takes from above).

Run: docs/studies/sovereign_parts.clj taps the year country rows at each December origin 2003-2022 on the ledger command (t161), and again without `--theory-half-life` (t160). Each row gets o, each group's log odds and weight, the three history inputs and the outcome. docs/studies/sovereign_parts.py then reports, for t160 and t161, pooled and within the bands of time since the last known default (none since 1970, 0-8, 9+ years; sovereign_backwards.py's bands):
- AUC of the issued (weighted) log odds;
- AUC of o alone;
- AUC of the history group's departure from o (f_history - o);
- AUC of each history input alone.

Also the mean of each part by band and outcome. The question is which part reverses the order within the bands, and which part carries t161's AUC cost of 0.027 against t160 (o, or the departure). Any fix it suggests is registered as its own run.

Result of the parts tap (27 November 2026; t161 34 minutes, t160 31). Pooled AUC over the 3217 December rows (101 onsets), t160 -> t161: issued 0.605 -> 0.566; o 0.588 -> 0.505; the history group's departure from o 0.584 -> 0.589. **t161's cost is all in the theory offset**; the history group's part is unchanged. By band (none / 0-8 / 9+), o 0.608/0.663/0.494 -> 0.494/0.592/0.413; the departure 0.373/0.509/0.459 -> 0.384/0.513/0.471. That the departure is backwards with no default since 1970 is a separate issue: bnm.lattice-banking/history reads a place with no known default as calm since its first catalogue month (log years since `from`). (The history inputs' columns were not found by the tap; fixed in the script for any rerun.)

Refit check (docs/studies/sovereign_theory_fits.clj, the offset refit at every December 2003-2022 outside the lattice): no half-life 0.588, half-life 10 0.505, so the loss is the fit itself, not its wiring into the lattice. Slopes keep their signs; the missing-share slope moves -0.12 -> -0.33 to -0.48 (on place-z, capped at 5).

Registered before running (27 November 2026): docs/studies/sovereign_theory_rows.py, a replica of augur.logit/fit on the dumped design rows, checked against the two AUCs above (0.588, 0.505). The offset's AUC and each term's AUC and spread for: no half-life; half-life 10; half-life 10 with the prior scaled by the weights' sum over the rows (so the reweighting does not tighten it); each without the missing-share column; and each input alone. The question is which column carries the 0.083 loss in o. Any fix found is a model change, registered as its own run against t161.

Result of the ablations (27 November 2026; the replica gives 0.588 and 0.505, as the lattice's fits). Missing share is not the cause: without it, half-life 10 gives 0.488. Nor is the prior's strength (scaled by the weights: 0.505). No slope ranks worse: external debt's term 0.628 -> 0.624, growth's 0.617 -> 0.619. **The cost is the intercept.** Without it, the offset's slopes rank at 0.627 (no half-life) and **0.673** (half-life 10). Within each origin (onset-weighted) the offset ranks at 0.612 and 0.625. Under the half-life the intercept follows the quiet 2003-15 years down, -3.86 (2003) to -4.67 (2019), just as the wave arrives (67 of the 101 onsets in 2016-21). t160's intercept stays flat (-3.38 to -3.49). The half-life ranks countries better; its level lags the cycle, and pooled AUC counts that.

Level choices with the half-life slopes, offset alone over the December rows 2003-2022 (AUC, mean p over the rate, Brier): the weighted intercept 0.505, 0.90, 0.03054; t160's whole fit 0.588, 1.19, 0.03043; t160's intercept 0.650, 1.95, 0.03127; centred on t160's level 0.590, 1.31, 0.03051; the 2003 intercept held 0.673, 1.31, 0.03033. **Centred on the training rows' weighted mean, at the logit of the full history's unweighted rate: 0.647, 1.10, 0.03028.** Centred on the unweighted mean instead: 0.593, 1.41, 0.03059.

The held 2003 intercept scores best but would be chosen on these results (an arbitrary year), so it is not taken. The full-history level is a rule that can be stated without them: the half-life re-learns which inputs matter, not the base rate; at the recent mix of inputs the offset is the long-run rate. It was still found on these 2003-2022 offset-only results, which is disclosed here; the run below tests it in the lattice, where the year node's own groups and level learning sit on top.

## Sovereign defaults' half-life slopes at the full history's level: t162 (bnm-7yg.6)

Registered 27 November 2026, before the run. Code: bnm.theory/fits `:level :history` (with `:half-life`, no `:base`): the weighted fit's slopes, and the intercept set so that at the weighted mean of the training rows' slope terms the log odds are the logit of the unweighted rate of the rows known by the origin. bnm.kind-theory passes it, and bnm.world-run takes `--theory-half-life-level kind,...` (each kind needs `--theory-half-life`). Tests: theory 8, kind-theory 44, world-run choices 26.

Run t162: t161's command (the ledger's) with `--theory-half-life-level sovereign_default`. Checks fixed before the run: every kind but sovereign defaults matches t161 byte for byte. Rule, sovereign defaults against t161 (the base): the fold rule as amended 18 and 20 November (dominance on pooled Brier, the alert cost at 4:1 and pooled AUC); beside it the scorecard (pooled and within-origin AUC, level r, log skill against clim and own), the alert table, rank 0's table, and sovereign_backwards' AUC by time since the last default; against t160 too, for the 0.027. Adoption is the user's. No changes after the result.

Result of t162 (27 November 2026, 41 minutes). Checks held: only sovereign defaults differ from t161. **Against t161 (the base), a fail on the rule; against t160, a pass; the 0.027 is recovered and more.**
- Against t161: pooled Brier +0.00002 [-0.00032, +0.00043], log +0.00209; folds +0.00015, **-0.00021 [-0.00038, -0.00005] (2007-09, 5 onsets, a loss clear of zero)**, -0.00029, +0.00021, -0.00010. Alert cost -0.0028 [-0.0071, +0.0015]. Pooled AUC 0.569 -> 0.641. The fold loss is not overridden: dominance needs all three to gain, and the alert cost falls. Fail.
- Against t160: pooled Brier +0.00030 [+0.00002, +0.00056], log +0.00370 [+0.00188, +0.00557]; the three folds to 2012 gain clear of zero, 2013-19 and 2020-22 flat or within noise. Pass.
- Scorecard (t160 / t161 / t162): pooled AUC 0.596 / 0.569 / **0.641**; within-origin 0.676 / 0.681 / 0.680; level r -0.50 / -0.46 / **-0.05**; mean p over the rate 1.65 / 1.28 / 1.54; log skill against clim -0.0007 / +0.0009 / **+0.0030**; against own +0.0084 / +0.0100 / +0.0121; recall in the top 10% 0.248 / 0.238 / 0.257.
- By time since the last default (sovereign_backwards), t161 -> t162: none since 1970 0.470 -> **0.617**; 0-8 years 0.563 -> 0.581; 9+ 0.427 -> 0.489. The backward ranking is gone with no default since 1970 and at chance at 9+.
- What it costs: the level is back up (p/rate 1.28 -> 1.54), and the alert cost is a little worse, within noise; the 2007-09 loss is that level in the calm years.
- Recommendation: t162 fails the registered rule against the base, on one small fold and a within-noise alert cost; it passes against t160 and is best of the three on ranking, the level's correlation with the rate and log skill. Adoption is the user's.
- Decision (27 November 2026, the user): adopt t162 over the rule's fail against t161; the base of record is t162 (twenty-fifth note to L1).

### Sovereign defaults' own-history coding (bnm-7yg.6, 27 November 2026; a check before registering, no run)

- Question: does lb/history's since-last, which counts a country with no known default from its catalogue's start (66 countries from 1800, 106 from 1970), cause the backward or chance ranking left after t162 (9+ years since the last default: AUC 0.489)?
- Method: docs/studies/sovereign_history.clj taps the inputs on the ledger command at the December origins 2003-2022 (3217 rows, 101 onsets; its since-last equals lb/history's exactly); sovereign_history.py compares three codings: current; horizon (from the later of the last onset and January 1970); unknown (blank with no known onset). AUC of since-last alone (shorter riskier) and of a causal pooled logit on since-last, own10 and own30.
- since-last alone, all / none / 0-8 / 9+: current 0.604 / 0.408 / 0.527 / 0.481; horizon 0.563 / 0.216 / 0.527 / 0.481; unknown 0.641 / 0.399 / 0.527 / 0.481.
- Pooled logit: current 0.666 / 0.727 / 0.407 / 0.522; horizon 0.653 / 0.673 / 0.402 / 0.524; unknown 0.671 / 0.729 / 0.401 / 0.517.
- No known onset, by catalogue start: from 1800, 0 defaults in 171 rows; from 1970, 33 in 1257 (rate 0.026, near the overall 0.031). Counting from the catalogue's start carries real information: the countries covered from 1800 with no default never default. The horizon coding throws it away.
- The 9+ band ranks at chance under every coding: there the input is the onset gap itself, and a longer gap since an old default is not safer in 2003-22. No coding of the history input repairs it.
- Conclusion: not a bug; nothing registered. Unknown's logit gain (+0.005 pooled) is within noise and not worth a run.

### Growth-at-risk: do financial conditions move the lower tail out of sample? (bnm-7yg.6, registered 27 November 2026, before any result)

- Why: the 26 November review's step 6 asks for a quarterly growth-at-risk target in place of the annual collapse binary (Adrian, Boyarchenko & Giannone 2019). Against it: t67-growthq (a quarterly-dated collapse target) lost at the year scale (Brier -0.0275) and was flat at quarter-lead (docs/GROWTH-QUARTERLY.md); out of sample, quantile regression on financial conditions does no better than a GARCH benchmark (Brownlees & Souza 2021), and financial variables add little beyond the mean (Plagborg-Møller et al. 2020). A target is built only if the tail signal survives out of sample on our data.
- Data: data/derived/gdp-quarterly.csv per-head year-on-year growth (yoy_pc), 104 units; finance/conditions (Chicago Fed NFCI, monthly, from 1971) and finance/credit_gap (BIS, 43 units, quarterly) from data/slow/series.tsv.
- Known at origin quarter t: growth to t-1 (one quarter's publication lag); the NFCI at t's last month; the credit gap whose quarter ended at least two quarters before t (missing: 0 with a missing flag).
- Target: per-head growth h = 4 and h = 8 quarters after t; quantiles q = 0.05 and 0.10.
- Models, pooled linear quantile regressions refit at each origin on pairs whose outcome is known by t (outcome quarter <= t-1), expanding from 1980:
  - B (benchmark, Brownlees-Souza's spirit): last known growth, own volatility (sd of the last 12 known quarters' growth).
  - F: B plus the NFCI, the credit gap and its missing flag.
- Scored at origins 2003Q1-2022Q4: mean pinball loss, paired B - F (positive: F better), 90% intervals resampling years (block bootstrap, 2000 draws, seed 1); coverage (share of outcomes below each forecast quantile).
- Rule, fixed now: build a growth-at-risk target (registered separately) only if F beats B at h = 4 with the interval clear of zero at both q = 0.05 and q = 0.10. Otherwise growth-at-risk is closed, citing this check. h = 8 is reported (the term structure, Adrian et al. 2022) but does not decide.
- Code: docs/studies/growth_at_risk.py and its test.
- Result (27 November 2026; 111 units with quarterly growth, 43 with the credit gap; origins 2003Q1-2022Q4). Pinball loss B / F, B - F [90%], coverage B / F:
  - h 4, q 0.05: 0.008410 / 0.008261, +0.000148 [-0.000790, +0.001074]; 0.095 / 0.104.
  - h 4, q 0.10: 0.011272 / 0.010877, +0.000396 [-0.000314, +0.001313]; 0.144 / 0.161.
  - h 8, q 0.05: 0.008458 / 0.008675, -0.000217 [-0.000626, +0.000099]; 0.095 / 0.106.
  - h 8, q 0.10: 0.011326 / 0.011445, -0.000119 [-0.000436, +0.000142]; 0.143 / 0.156.
- At h 4 the NFCI takes the expected sign (tighter conditions, a lower tail: -0.018 per unit at q 0.05) and F's point gain is small and within noise at both quantiles; at h 8 F is worse at the point. The credit gap's coefficient is near zero. Both models' quantiles sit too high (coverage 0.10-0.16 for nominal 0.05-0.10), F's more so.
- Verdict under the rule: F does not beat B clear of zero at h 4; growth-at-risk is closed, as Brownlees & Souza (2021) found on 24 OECD countries. The annual growth-collapse target stays.

### Discretionary fiscal consolidation: is the label cyclical, and is a cyclically adjusted one forecastable? (bnm-7yg.6, registered 27 November 2026, before any result)

- Why: the 26 November review says the fiscal_consolidation label (balance up 1.5 points of GDP and expenditure down 1 point in the year, once in three years; GMD) mixes deliberate austerity with recovery-year accounting and post-recession spending normalization, and the theory reads the same series. The catalogue's onsets spike in 2010 (41) and 2021 (86), the years after the two global recessions.
- Data: GMD's balance and expenditure (% of GDP) and real expenditure as in data/derived/fiscal.csv (gov_bal_gdp, gov_exp_gdp, gov_exp_real); real GDP growth (economy/gdp_growth, WDI) and the reference model's inputs from data/slow/series.tsv. Annual, 1975-2025.
- Output gap: 100 x (log real GDP - its Hodrick-Prescott trend, lambda 100), on the full revised series (a target definition, read with revised data as the other catalogues are; HP's end-point bias in 2021-25 is reported, not corrected).
- Cyclically adjusted balance: CAB = balance - 0.5 x gap (the budget semi-elasticity, Price, Dang & Botev 2014; no interest data, so overall rather than primary).
- Candidate labels, once in three years like the current one:
  - D1: CAB up 1.5 points or more (Alesina & Ardagna 2010's size threshold on the adjusted balance);
  - D2: D1 and real expenditure growth of 0 or less (spending-led, the current label's intent).
- Part A, anatomy 1990-2025: onsets by year for current, D1 and D2; the share of current onsets in recovery years (gap up 1 point or more); the share of current onsets D2 keeps, in recovery years and in others.
- Part B, forecastability at 2003-2022: a causal pooled logit (ridge 1, refit each year on years up to Y-2) on inputs known at the end of Y-1 (balance, government debt and its 2-year change, growth, an election in Y-1, inflation): AUC and log skill against causal climatology for each label; and the same logit without the balance (the accounting-persistence channel).
- Rule, fixed now: D2 becomes a registered build candidate (a replacement target scored on skill against its own climatology, like t67-growthq) only if all three hold: (1) D2 cuts the current label's recovery-year onsets by half or more; (2) D2 keeps 60% or more of the current label's non-recovery onsets; (3) the reference logit ranks D2 at AUC 0.60 or more at 2003-2022. Otherwise discretionary fiscal is closed with this check. D1 is reported, not decided on.
- Code: docs/studies/fiscal_discretionary.py and its test.
- Result (27 November 2026; 200 units with a GMD balance, 196 with an output gap). The current rule rebuilt on all GMD units gives slightly more onsets than the catalogue, which covers fewer units (2021: 96 against 86; 2010: 47 against 41).
- Part A, onsets current / D1 / D2: 2009 7 / 29 / 22; 2010 47 / 46 / 37; 2020 6 / 42 / 25; 2021 96 / 55 / 46; elsewhere similar in size. Of the current label's 785 onsets 1990-2025 with a gap, 390 (0.50) fall in recovery years (gap up 1 point or more). D2 has 193 onsets in recovery years, a cut of 0.51, and keeps 323 of 395 (0.82) of the current label's non-recovery onsets and 155 of 390 recovery ones.
- Part B, causal pooled logit 2003-2022 (rows limited by government debt's coverage), AUC and log skill against climatology:
  - current: 0.763, +0.0764 with the balance; 0.668, +0.0346 without;
  - D1: 0.680, +0.0420; 0.589, +0.0126;
  - D2: 0.727, +0.0538; 0.671, +0.0289.
- Reading: half the current label is recovery-year accounting, as the review said. The balance input is worth 0.095 AUC on the current label against 0.056 on D2: part of the current label's forecastability is the accounting persistence. Without the balance, D2 is as forecastable as the current label (0.671 against 0.668).
- Verdict under the rule: (1) 0.51 >= 0.50, by one point; (2) 0.82 >= 0.60; (3) 0.727 >= 0.60. D2 is a build candidate. Caveats for its registration: condition (1) passes narrowly; HP's end-point bias touches 2020-25, and D2 still dates 25 onsets in 2020 and 46 in 2021; the fixed 0.5 semi-elasticity is a cross-country average.

### t163: fiscal consolidations on the discretionary label D2 (bnm-7yg.6, registered 27 November 2026, before any run)

- Decision to build (the user, 27 November 2026), after the discretionary check passed its rule.
- t163 = t162's command plus `--fiscal-outcomes discretionary`: fiscal_consolidation's catalogue becomes D2 at the units the current catalogue covers that have an output gap: the year's cyclically adjusted balance (GMD balance - 0.5 x the HP(100) gap of WDI real GDP, each run of 10 or more consecutive growth years) up 1.5 points or more and GMD real expenditure not above the year before, once in three years; onsets in January of the year, busy 12 months, known 18 months on, covered over the years D2 can judge (all years with data, not the check's 1975 start). The current label's rule and file, data/derived/econ-events.csv, are untouched; D2 is built at run time from data/derived/fiscal.csv and data/slow/series.tsv.
- What else moves: growth collapses' aftermath gauges read every kind's known onsets (--aftermath-gauges growth_collapse), so growth_collapse moves; the other eleven kinds should be byte-identical with t162 (checked).
- Scoring (the targets differ, so as t67-growthq: each run on its own outcome, docs/studies/scorecard.py run alone): t162's fiscal row is log skill against its causal climatology +0.0358, within-origin AUC 0.632, alert cost 0.691 against 0.728 for never/always.
- Rule, fixed now: t163's fiscal forecasts are a candidate for adoption if all three hold on their own outcome: (1) log skill against climatology >= +0.0358; (2) within-origin AUC >= 0.60; (3) alert cost below the cheaper of never and always alerting. And growth_collapse (same target) must show no pooled Brier loss clear of zero against t162 (bnm.links --folds). Reported, not decided on: alerts, AUC, the scorecard, log skill relative to climatology's loss (the targets' rates differ), onsets by year. Adoption is the user's.
- Result (27 November 2026). The eleven other kinds are byte-identical with t162; fiscal_consolidation and growth_collapse differ, as registered.
- Fiscal on its own outcome (D2: 2928 rows, 725 onsets; t162 on the current label: 2944, 801): AUC 0.614 (t162 0.642); within-origin 0.606 (0.632); average precision 0.339 (0.409); mean p over the rate **0.56** (0.99); level r +0.25 (+0.28); log skill against climatology **-0.0355** (+0.0358); Brier skill -0.037 (+0.070); recall in the top 10% 0.179 (0.167); alert cost **0.850** against 0.752 for never/always (t162 0.691 against 0.728).
- growth_collapse against t162: pooled Brier +0.00003 [-0.00010, +0.00020], log -0.00018 [-0.00093, +0.00054]; small fold losses at 2003-06 (-0.00003) and 2010-12 (-0.00005); AUC 0.643 -> 0.641; alert dcost +0.0010 [-0.0013, +0.0047]. No pooled loss clear of zero.
- Verdict under the rule: (1) fails, -0.0355 < +0.0358; (2) passes, 0.606 >= 0.60; (3) fails, 0.850 is above 0.752. t163 is not a candidate.
- Reading: the ranking mostly carries over (within-origin 0.606 against 0.632 on a different target); the loss is level. The lattice issues about half D2's rate (p/rate 0.56), so it loses to climatology and its alerts at p >= 0.2 cost more than never alerting. A level repair (a rolling intercept on D2, as --recalibrate-intercept does for inflation) would need its own registration. --fiscal-outcomes stays in the code, off by default.

### t163-recal: D2 fiscal consolidations with a rolling intercept (bnm-7yg.6, registered 27 November 2026, before any result)

- Decision to register (the user, 27 November 2026), after t163 failed on level (mean p over the rate 0.56) with the ranking mostly kept.
- t163-recal = t163 with fiscal_consolidation's year country rows at December origins 2003-2022 moved by one intercept per origin: docs/studies/recalibrate_intercept.py (LAG 48 months, WINDOW 10 years, prior N(0, 1)), the method adopted at inflation crises. The option runs after the run on a kind's own forecasts, and other kinds read onsets, not forecasts, so this is what t162's command plus `--fiscal-outcomes discretionary --recalibrate-intercept inflation_crisis,fiscal_consolidation` would write; no new world run. Every other kind and row is t163's.
- Rule, fixed now (t163's, unchanged): t163-recal's fiscal forecasts are a candidate for adoption if all three hold on their own outcome (D2), docs/studies/scorecard.py run alone: (1) log skill against climatology >= +0.0358; (2) within-origin AUC >= 0.60; (3) alert cost below the cheaper of never and always alerting. growth_collapse is t163's (no pooled loss clear of zero against t162).
- Reported, not decided on: the shifts by year, AUC, mean p over the rate, alerts (bnm.alerts against t162), and for information t162 recalibrated the same way at fiscal on the current label (t162-recal-fiscal), so the level repair's gain is seen on both targets. Adoption is the user's. No changes after the result.
- Result (27 November 2026). Every kind but fiscal_consolidation is byte-identical with t163. Shifts for D2: +1.52 at 2003, falling to +0.68 at 2017, +0.83 at 2022 (the lattice under-issues D2 throughout); for the current label at t162: +0.50 at 2003 to -0.21 at 2022.
- Fiscal on D2 (2928 rows, 725 onsets), t163-recal against t163: AUC 0.590 (0.614); within-origin 0.606 (0.606); average precision 0.316 (0.339); mean p over the rate 1.14 (0.56); level r +0.01 (+0.25); log skill against climatology **-0.0035** (-0.0355); Brier skill -0.009 (-0.037); log skill against own history +0.0169 (-0.0151); recall in the top 10% 0.179 (0.179); alert cost **0.713** against 0.752 for never/always (0.850). Alerts: hit 82.1%, false alarms 71.2%, alerts 73.9%. bnm.alerts' dcost against t162 (+0.0011 [-0.0510, +0.0541]) compares different targets and is not read.
- For information, t162-recal-fiscal on the current label: log skill against climatology +0.0297 (t162 +0.0358), within-origin 0.632, mean p over the rate 1.02 (0.99), alert cost 0.694 (0.691) against 0.728. The current label was already level-calibrated; the intercept costs it a little.
- Verdict under the rule: (1) fails, -0.0035 < +0.0358; (2) passes, 0.606 >= 0.60; (3) passes, 0.713 < 0.752. t163-recal is not a candidate.
- Reading: the intercept repairs the level (p/rate 0.56 -> 1.14, slightly over) and the alert cost, but the forecasts only tie D2's causal climatology; the pooled ranking falls (0.614 -> 0.590) because a per-origin shift reorders rows across years. On the current label the lattice beats its climatology by +0.036; on D2 it does not. The discretionary label is closed for now: the current label stays.

### The liquidity/solvency split under the ten-year half-life (bnm-7yg.6.2, registered 27 November 2026, before any result)

- Why: the 26 November split diagnosis (on t160) refit both logits on equally weighted rows from 1975, and those inputs ranked 2003-2022's defaults below chance (pooled 0.442, split 0.582); t161/t162 then traced that to drift and fixed it with ten-year half-life slopes at the full history's level. The split was judged on a refit the later work showed was broken, so it is re-asked once with the fix.
- docs/studies/sovereign_split.py with `--half-life 10`: the same rows (t162's sovereign year country rows at December origins 2003-2022), inputs, groups (external debt 50% of GNI at the origin; unknown a third group) and causal refits (rows resolved 48 months before), with each training row weighted 0.5^(age in years / 10) and the intercept set as bnm.theory's `:level :history`: at the weighted mean of the training rows' slope terms the log odds are the logit of the training rows' unweighted rate (per group for the split). Pooled and split, scored beside t162.
- Rule, fixed now (the 26 November reading): if the split beats the pooled logit on both log score and Brier, and reaches t162 at its pooled AUC or log score, a split theory offset is worth a registered candidate run; otherwise the split is closed and bnm-7yg.6.2 with it. Reported: each group's onsets, rate and AUC for t162, pooled and split; within-origin AUC.
- Result (27 November 2026). Without `--half-life`, on t160, the study reproduces 26 November's numbers exactly. On t162 with half-life 10 (3217 rows, 101 onsets), Brier / log / AUC / within-origin: t162 0.03067 / -0.13931 / 0.641 / 0.680; pooled logit 0.03125 / -0.14739 / 0.479 / 0.524; split logit 0.03286 / -0.14969 / 0.623 / 0.642. By group, AUC t162 / pooled / split: low external debt (29 onsets) 0.479 / 0.415 / 0.472; high (55) 0.525 / 0.395 / 0.465; unknown (17) 0.785 / 0.644 / 0.614.
- Verdict under the rule: the split loses to the pooled logit on both log score (-0.14969 against -0.14739) and Brier (0.03286 against 0.03125). The split is closed, and bnm-7yg.6.2 with it.
- Reading: the split's higher pooled AUC (0.623 against 0.479) is between groups (each group's own rate), which t162 already has; within each debt group no logit ranks above chance. The half-life lifts the refits within groups (pooled 0.371 -> 0.415 low, 0.360 -> 0.395 high) but not to 0.5. Liquidity and solvency defaults do not need separate drivers in these data; t162 beats both refits on every score.

## Combining evidence instead of selecting a channel (bnm-7yg.8, registered 27 November 2026, before any result)

Decided by the user, 27 November 2026, after the review of the 26-27 November fixes. **The root cause addressed:** each node averages about 20 one-group dynamic logistics plus `base` and `all` by posterior model weights (bnm.lattice/node-model, augur.dynamic/averaged; the base sets no `:weighting`). A model's weight grows with the exponent of its cumulative log-score lead, so with thousands of correlated rows it goes to 1: at the year country nodes in 2025 banking and coups sit on `up`, conflict, violence and war on `all`, currency 0.95 on `regime`. One-group models cannot add independent evidence, and `up` competes with the node instead of being its baseline. The fixes since t140 (half-lives, echo cuts, recalibrations, theory variants) acted downstream of this rule, kind by kind.

**Throughout.** t162 stays the base and 2026-Q4-r3 the primary issue; everything below is a shadow until forward scores exist (the ledger claims from three issues). Every diagnostic and candidate gets a docs/TRIALS.md row when registered, checked by a test.

**Round 0, fixes as shadows.** (1) D2's output gap from a one-sided HP filter (each year's gap from data to that year only), test-first; D2 stays off by default. (2) Food's year node issuing 0.5 before any resolved row (bnm-56c.26): fixed behind an option, shadow run t164-food against t162 with the later weight paths and the 2020-22 folds reported; no adoption. (3) A point-in-time audit of every target and input for revised or two-sided series. (4) Records: t162 labelled a judgment override with the earlier ones; TRIALS.md through t163-recal; the closed verdicts narrowed to "this encoding failed on these origins". (5) banking-redesign reconciled with main through a PR and the gates, merged on the user's word.

**Round 1, diagnosis.** At every kind's year country nodes, December origins 2003-2022, from each group model's causal log odds (bnm.lattice's :tap on t162): comparators the selected average (t162), a median pool and an equal-weight log pool of the group models, a causal log-linear stack (fit on rows resolved by the origin, weights >= 0, not summing to 1), a small per-kind reference logit (docs/studies/reference.py) and latest-value baselines (domestic food inflation at food). Measures: the effective number of models (exp of the weights' entropy) through time; each group's incremental causal log score over the selected model; level (mean p over the rate) against ranking (within-origin AUC); the stack's weight stability under origin resampling; wave-block intervals. Repeated without missingness and imputation inputs, and within source-covered panels. **Decision table, per kind, fixed now:**
- combination: a pool or the causal stack beats the selected average on log score and Brier with stable weights -> Round 2 challenger;
- estimation: the median pool beats selection but the learned stack does not, or its weights are unstable -> a fixed pooling rule;
- inputs: nothing beats selection and the group increments are about zero -> an inputs track;
- target/coverage: the reference logit or a latest-value baseline beats the lattice, or results flip by source presence -> a target track.

**Round 2, hierarchical challenger, at kinds in the combination row only.** logit p_it = a + l_t + b'x_it + g o_it: l_t the common part fitted once per origin, world gauges entering only there (through the frailty); x_it the country inputs net of the origin's mean, with group shrinkage; o_it the coarser scale's net-of-downscale state with g's prior tight about 0, reported. Shared defaults (one discount, one shrinkage) with exceptions only for a named mechanism (reporting delay, prevalence, coverage). Banking's JST offset rule, inflation's recalibration and the echo cut stay until the challenger beats them.

**Round 3, judged once.** Against t162, the stack, the reference logits, the median pool and the latest-value baselines; subgroups (JST panel, debt group, source presence, income group, era) with wave-block intervals. The challenger joins the 2027-Q1 issue as a reported shadow; replacing t162 needs wins on proper scores with no material loss in alert cost, on forward issues.

**Round 4, decision layer.** Cost ratio 4:1 and alert budgets of 5% and 10%, fixed now. Thresholds fitted on resolved forecasts 2003-2012, evaluated once on 2013-2022, then frozen. Three alert types: country rows (p at the threshold), origin-level waves, watch-list recall at the budgets.

Deferred: target tracks for food, growth, fiscal and market, opened where Round 1 puts a kind in the target/coverage row.
- R0.1 done (27 November 2026, bnm-7yg.8.1): bnm.economic-events/output-gap is one-sided (each year's gap the last point of the HP(100) trend fitted to its run up to that year; ten years needed), tested so a later year's growth never moves an earlier gap. t163 and t163-recal used the two-sided gap and reproduce from 8faaa2c; docs/studies/fiscal_discretionary.py keeps the two-sided gap of its recorded result and is not reused. D2 stays off by default and closed; reopening it needs a new registration on the one-sided gap.
- R0.2 (27 November 2026, bnm-7yg.8.2), changed before any run: t162's food forecasts.tsv is byte for byte t150-base's, and `--clim-prior` reads only resolved catalogue counts, which are unchanged, so the registered shadow t164-food would reproduce t152 exactly. t152 stands as the shadow (2003-06 +0.08004 [+0.02604, +0.12803], 2020-22 -0.03230 [-0.05314, -0.01055]); t154 shows a ten-year averaging memory does not cut the channel. No run is made. The later-weight effect is the root cause of this plan (2003-06's uninformed evidence still sets food's weights in 2020), so the fix moves into Round 2: the challenger issues the cross-kind prior where a node has nothing resolved, and Round 1 reports, at food, how far each comparator's 2020-22 score depends on the 2003-06 origins (rerun with those origins left out of the stack's and the averaging's evidence). bnm-56c.26 stays open until then.

### How each base change since t104 passed (R0.4, bnm-7yg.8.4, 27 November 2026)

The record above reports each verdict; this lists, in one place, which adoptions the registered rule carried and which rested on the user's judgment or on a rule changed after seeing the candidate. 2003-2022 is development data for all of them.

- **Adopted against a failed rule (judgment override):** t162 (twenty-fifth note): failed the fold rule against t161, its base (2007-09 -0.00021 [-0.00038, -0.00005], alert cost -0.0028); adopted for passing against t160 and its ranking. It is the base of record as a judgment override, not as a pass of the registered protocol.
- **Rules changed after seeing the candidate that prompted them:** the 18 November amendment (a fold with under 5 onsets cannot veto alone), decided after t97; the 20 November amendment (dominance overrides a fold loss), decided after t124. Every adoption from then on was judged under rules shaped by those candidates.
- **Passed by dominance with every interval crossing zero:** t124-base (market crashes; pooled +0.00223 [-0.00764, +0.01400]), t125-base (sovereign defaults; +0.00002 [-0.00020, +0.00022]), t133-base (growth collapses; +0.00096 [-0.00001, +0.00235], 2020-22 lost), t156 (banking, in t157-base).
- **Adopted "with the user's reading" on gains not clear of zero or with a ranking loss:** t104-base (banking; within-year AUC 0.575 below t100's 0.653), t111-base (pooled gains not significant; within-year AUC falls at sovereign defaults and inflation).
- **Withdrawn:** t131-base (fourteenth note), its onset kernels read onsets before their catalogues' publication lag; withdrawn by the fifteenth.
- **Passed the rule as registered:** t116-base, t118-base, t119-base, t120-base, t136-base, t137-base, t140-base, t149-base, t150-base, t157-recal (inflation), t158 (conflict), t160 (the echo cut at five kinds), t161.
- Numbering: docs/PHASE-CHANGES.md has two notes headed "Sixth note to amendment L1, 18 November 2026" (2026-Q4-r2 on t80-base, and t104-base); both stand, read in date order.

### What the closed checks rejected, and what they did not (R0.4, bnm-7yg.8.4, 27 November 2026)

The results stand as recorded; this narrows how far each reaches. Each rejected one encoding on these origins (2003-2022, December, year country nodes), not the mechanism.

- Food global/domestic split (26 November): a causal pooled level model of the wave from the published world food index, twelve months ahead, lost to climatology. Not shown: that food waves are unforecastable from other inputs (energy, fertiliser, export restrictions, harvest data, shorter horizons), or that the domestic part has nothing beyond the latest reading. One finding is positive and unused: the latest domestic food inflation alone ranks at 0.603 against the lattice's 0.591; it is a Round 1 comparator.
- Sovereign liquidity/solvency (26 and 27 November): one split, at Manasse and Roubini's first branch (external debt 50% of GNI), with one ridge logit on six inputs per group, lost to the pooled logit. Not shown: that defaults never need separate drivers (other splits, such as short-term debt to reserves, market access, or the 2020 wave's distinct mechanism, are untested), nor that the within-group ranking is unreachable.
- Growth-at-risk (27 November): one linear quantile specification, the NFCI (a US index) and the BIS credit gap over growth and its volatility, at 4 and 8 quarters, gained within noise. Not shown: that financial conditions do not move the lower tail with country-level conditions, other horizons or nonlinear forms; coverage was also poorly calibrated in both models, which the check did not address.
- Discretionary fiscal D2 (27 November): one label (a two-sided-HP adjusted balance, a 1.5-point threshold, real spending not rising) at the lattice's level and with a rolling intercept tied causal climatology. Not shown: that a point-in-time discretionary label (now possible with the one-sided gap), a narrative label or a different threshold is unforecastable.

### R0.3: point-in-time audit of t162 (bnm-7yg.8.3, 27 November 2026)

docs/audits/point-in-time-2026-11-27.md (read-only audit; finding 1 checked again by hand: data/slow/events.tsv gives exact-dated UCDP conflict onsets their own date as the known date, and tools/bnm/onsets.clj/read-event-sets feeds that column to the named model's own-history features). No two-sided filter, centred window, full-sample standardization, full-sample threshold or backfill is on t162's path; the leaks are availability dates. High: (1) the `--known r7-at-fx` named model reads 647 of 759 conflict onsets and all 50 ESRB banking onsets as known the day they start; (2) WDI annual values dated 9 months on, where data years to 2003 came out about 16 months on (`--wdi-editions` exists, not in t162); (3) IRR's peg coding read 12 months on; (4) EPWT's profit rate ungated, partly undoing `--leak-fixes` at banking. Medium: derived tables outside `--real-lags`/`--wdi-editions`, BIS stored at 4 months against the code's own 6, banking's known-lag 12 against the catalogue's 18, the release calendar not reaching the aftermath kernels, labels and benchmarks, single revised vintages (GMD, V-Dem, WID, JST).

Consequence for the record: t162's backtest scores, and every adoption judged on them, carry these leaks; conflict onsets' quarter nodes most (the named model is half their offset). The forward issue (2026-Q4-r3) is less exposed (onsets after the data's end are not in it), but its fitted coefficients learned on leaked features. Treatment, under the plan: r7-at-fx and t162 are hash-locked and stay; the fixes are built together as one shadow (a rebuilt named run r8 and t164-pit, every other option as t162), scored once in Round 3 beside t162 and joining the 2027-Q1 issue as a reported shadow; Round 1's comparators are read on both. No adoption follows from the audit.

### R1 registration in detail (bnm-7yg.8.6, 27 November 2026, before any tap)

Data: docs/studies/combination_tap.clj runs every kind's lattice on t162's command (bnm.ledger/command, relations off as in the world run) with bnm.lattice's :tap and writes, for each year country row at a December origin with a resolved outcome: place, origin, outcome, the month it became known, the offset, t162's issued p, each group model's predictive log odds f_g, the averaging's weights w_g, and the node's inputs x. It first checks its issued p against data/runs/t162 (2003-2022). Live models at a row are those with w_g > 0 (a group with no input at the origin is set to 0 by the lattice).

Scored rows: December origins 2003-2022, year country nodes, every kind. Comparators (docs/studies/combination.py, tested first):
- selected: t162's issued p;
- median pool: the median of the live models' expit(f_g);
- log pool: expit of the mean of the live models' f_g;
- stack: logit p = a + sum b_g f_g, b_g >= 0, ridge (prior N(0, 1) on each b, a free), refit at each December origin on rows known by that origin (known-at <= origin) from 1975 on; absent groups enter at 0;
- reference logit: docs/studies/reference.py's ridge logit on x, refit the same way;
- latest value (food only): the country's own food inflation known at the origin (food_split.py's reading), mapped to p by a causal one-input logit;
- clim and own: scorecard.py's causal baselines.

Measures per kind: log score, Brier, AUC, within-origin AUC, mean p over the rate; each comparator minus selected, paired, with a 90% interval from 2000 draws resampling origin years (wave blocks); the effective number of models exp(entropy of w) averaged by origin; each group's increment: the causal log-score gain of logit p = a + c f_sel + b f_g over logit p = a + c f_sel (f_sel the selected log odds), with its year-block interval; the stack's stability: at each of 2012 and 2022, the coefficient of variation of its three largest weights over 200 refits on origin-resampled training rows; the 2003-06 dependence: the stack and the log pool refit with the 2003-06 rows left out of training, their 2020-22 log score reported beside (food first, every kind shown). Missingness: each comparator scored separately on the data-rich and data-poor halves of rows (split at the kind's median share of the node's inputs that are non-zero; the lattice sets a missing input to 0), and the reference logit refit without its 0/1 columns.

Flags per kind, fixed now (a kind can carry more than one):
- **combination**: the stack, the log pool or the median pool beats selected (log-score difference's 90% interval above 0 and the Brier difference's point estimate above 0), and if the stack is the only one that does, its weights are stable (every CV <= 0.5 at 2012 and 2022);
- **estimation**: a fixed pool (log or median) beats selected while the stack does not, or the stack beats it with unstable weights;
- **inputs**: no comparator beats selected and every group increment's interval contains 0;
- **target/coverage**: the reference logit, the latest value or own beats selected by the same test, or a comparator's verdict against selected differs between the data-rich and data-poor halves;
- none of these: **selection holds** (reported; no action in Round 2).

Round 2's challenger is built at kinds flagged combination only; estimation leads to a fixed pooling rule; inputs and target/coverage open the deferred tracks. Every comparator, row count and interval is reported, whatever the flags. No changes after the result.
- R1 amendment (27 November 2026, after market crashes' first tap and before any other kind's): the registered comparators were built from each group model's log odds at the node's mean offset, but t162's issued p is integrated over the frailty's offsets (the common per-origin shock; bnm.lattice, `osz`). At market crashes the models' weighted mixture without it gives a mean p of 0.184 at December 2008 against the issued 0.631 (correlation 0.54), so the registered comparison set pools without the per-origin level against a forecast with it, and selected won by +0.106 log (pools) for that reason, not shown to be the averaging's. Amendment: the tap records `osz` (tested: the models, weights and `osz` rebuild the issued p to 1e-9), and every comparator built from the node (log pool, median pool, stack, the group increments, and the reference logit) carries the node's offsets: fitted with the offset logit(sum w_j expit(o_j)) and issued integrated over `osz`. clim, own and the latest value are external baselines and stay as registered. The registered versions (no offsets) are reported beside, with no flag drawn from them. Market crashes' first numbers (selected log -0.41751; log pool -0.52348; stack -0.51204) are recorded here as seen before the amendment.
- R1 second amendment (28 November 2026, after every kind's tap and its check against t162, before any kind's analysis but market crashes'): at inflation crises the tap's lattice p differs from t162's issued p by up to 0.40, an exact per-year logit shift from 2003 (sd 0 within each year: +0.45 in 2003, +1.69 in 2018), because t162 recalibrates inflation crises' year rows after the lattice (`--recalibrate-intercept inflation_crisis`, t157-recal). The registration's "selected" is t162's issued p, so it is read from data/runs/t162/<kind>/forecasts.tsv (`read_issued`, `with_issued`, tested); the rebuild check stays against the lattice's p. Every other kind's tap matched t162 exactly (max |diff| 0.0), so it changes inflation crises alone. The comparators built from the node are not recalibrated (their causal fits carry their own intercepts).

### R1 result (bnm-7yg.8.6, 28 November 2026)

Tap: scratchpad table of every kind on t162's command (docs/studies/combination_tap.clj, f99c21b); twelve kinds' issued p equal t162's exactly over 2003-2022, inflation crises' differ by t162's post-lattice recalibration (second amendment above). Analysis: `python3 -I docs/studies/combination.py . <tap>` at 999c5e7 (expit's overflow at extreme log odds fixed and tested first; it had stopped the first run at banking crises before any output).

Rebuild check (models, weights and offsets against the lattice's p, 2003-22): correlation 0.9992-1.0000 at eleven kinds; food price shocks 0.9872 (mean |diff| 0.020) and growth collapses 0.9842 (0.004). The comparators built from f_g are therefore an approximation of the node's models at those two kinds (f_g is a model's point log odds; the lattice's predictive also carries the model's own uncertainty). Selected is unaffected.

Flags, with the comparators that beat selected (log gain [90%], Brier gain):

| kind | onsets | eff. n | flags | what beats selected |
|---|---|---|---|---|
| conflict onset | 271 | 1.04 | combination, target/coverage | stack +0.0219 [+0.0151, +0.0294], +0.0084 (CV ≤ 0.41); reference +0.0313 [+0.0231, +0.0389], +0.0110 |
| war onset | 85 | 1.06 | combination, target/coverage | stack +0.0146 [+0.0062, +0.0233], +0.0042 (CV ≤ 0.31); reference +0.0110 [+0.0042, +0.0175], +0.0023 |
| growth collapse | 339 | 1.68 | combination, estimation | log pool +0.0048 [+0.0002, +0.0098], +0.0005; the stack loses (-0.0281) |
| currency crisis | 117 | 1.87 | target/coverage | none overall; the stack and the reference beat in the data-rich half only |
| sovereign default | 101 | 1.14 | target/coverage | none overall; the stack beats in the data-poor half only |
| banking, coup, fiscal, food, inflation, market crash, protest, violence | | 1.00-4.78 | selection holds | none |

What it says about the root cause:
- At conflict and war onsets the averaging puts all its weight on one model (effective n 1.0 from 2010), and a stable non-negative stack of three (up, history, violence) beats it in both data halves. These are the kinds where choosing one channel costs skill.
- At eight kinds no combination of the node's models beats the averaging's choice, including banking crises, where the averaging collapses to one model (effective n 7.5 in 2007, 1.0 from 2016): the stack's weights there are unstable (CV up to 1.19), and history and up carry the increments.
- No kind is flagged inputs: at every kind some group increment's interval is above 0.

Disclosed, not acted on (no changes after the result):
- Growth collapses' flag rests on a log-pool interval whose lower end is +0.0002, at the kind whose rebuild is weakest (0.984).
- Currency crises' and sovereign defaults' flags come only from the halves rule; nothing beats selected overall.
- Thirteen kinds by seven comparators were tested with no multiplicity adjustment; none was registered for R1.

Per the registration: Round 2's challenger is built at conflict onsets, war onsets and growth collapses; growth collapses' estimation flag adds a fixed log pool as a comparator there; target/coverage opens the deferred track at conflict, war, currency and sovereign. Full output: docs/studies/results/r1-combination-2026-11-28.txt.

### R2 and R3 registration (bnm-7yg.8.7 and bnm-7yg.8.8, 28 November 2026, before any challenger forecast)

Requested by the user ("go R2") after the R1 result. Built at conflict onsets, war onsets and growth collapses only (R1's combination row). Both written now, so the challenger is made once and judged once with nothing seen between.

**How R2 is built (changed from the plan's wording, decided now).** The challenger is a causal study on R1's tap (docs/studies/hierarchical.py, tested first), not a lattice option: the plan names R3 as the judgment and the 2027-Q1 issue as the first live use, and a study gives forecasts at every December origin 2003-2022 on the same rows as R1's comparators. If it joins the issue, it is ported to the lattice behind an option and checked against the study's forecasts before that issue. The tap adds each group model's input positions (<kind>.groups.tsv, from the lattice's models).

**The model, fixed now:** logit p_it = a + l_it + b'w_it + c'm_t + g o~_it.
- l_it, the common part, is the lattice's frailty, the per-origin shock it filters from past origins (world gauges enter only there): the issued p is integrated over the shifts osz_j - o, and the fit takes their mean as an offset.
- w_it are the country inputs net of the origin's mean across countries; m_t, that mean, enters with its own slopes c (the between part, which centring would otherwise drop).
- o~_it is the node's offset (the coarser scale's downscaled state) net of the origin's mean, with g ~ N(0, 0.1), reported.
- Group shrinkage: each named group's inputs share a unit prior variance (N(0, 1/n_g) each); an input in several groups takes the smallest share; an input read by every group, or by none, takes N(0, 1). The same applies to c. a is free. Inputs are standardized on the training rows.
- Shared defaults, the same at the three kinds: training rows weighted 0.5^(age / 10 years) (t161's half-life); refit at each December origin 2003-2022 on the rows known by it, from 1975 on, and only with at least 5 onsets. No named exceptions: the reporting delay at conflict and war is already in the rows' known-at dates.
- Banking's JST rule, inflation's recalibration and the echo cut are untouched: the challenger is not built at those kinds.

**R3, judged once** (docs/studies/judge.py, tested first), on year country rows at December origins 2003-2022:
- Comparators: t162's issued p, and R1's stack, reference logit, median pool and log pool (with the frailty's offsets), plus clim and own.
- Measures: log, Brier, AUC, within-origin AUC, p over the rate, and the alert cost (p >= 0.2, a miss costing 4); the challenger against each comparator with wave-block intervals (2000 draws over origin years).
- Subgroups: 2003-12 and 2013-22, and the data-rich and data-poor halves (R1's split). Reported only. JST, debt-group and income-group subgroups do not apply to these kinds, or are not in the tap.
- **Verdict per kind:** a forecast passes against t162 when all three hold:
  - its log-score gain's interval at 1 - 0.10/3 (Bonferroni over the three kinds; R1 had no adjustment) is above 0;
  - its Brier gain's point estimate is above 0;
  - its alert cost is not significantly worse (the cost difference's 90% interval reaches 0 or below).

  If the challenger passes, it joins the 2027-Q1 issue as a reported shadow. If R1's winner at the kind also passes the same test (the stack at conflict and war onsets, the log pool at growth collapses), the one with the higher pooled log score joins instead. If only R1's winner passes, it joins. If nothing passes, nothing joins and t162 stands.
- t162 stays the base and 2026-Q4-r3 the primary issue whatever the verdict. Replacing t162 needs wins on forward issues, as the plan says.

Disclosed: the tap's rows are only those with a resolved outcome, so an origin's mean m_t is taken over those rows. At 2003-2022 origins this is nearly every country.

### R2 and R3 result (bnm-7yg.8.7 and bnm-7yg.8.8, 28 November 2026)

The challenger was made once (docs/studies/hierarchical.py at 353cdca, plus a fix to its output format at the next commit: the forecasts had been written as numpy reprs and the judge stopped reading them before scoring anything) and judged once (docs/studies/judge.py). Full output: docs/studies/results/r3-judge-2026-11-28.txt.

Against t162 (log gain at the 1 - 0.10/3 level; alert cost difference at 90%, below 0 is better):

| kind | challenger | R1's winner | verdict |
|---|---|---|---|
| conflict onset | +0.0149 [+0.0011, +0.0291], Brier +0.0071, cost -0.028 [-0.048, -0.005]: passes | stack +0.0219 [+0.0132, +0.0321], Brier +0.0084, cost -0.015 [-0.031, +0.001]: passes | **stack joins** (higher pooled log, -0.1696 against -0.1766) |
| war onset | +0.0038 [-0.0085, +0.0168]: fails | stack +0.0146 [+0.0043, +0.0256], Brier +0.0042, cost -0.014 [-0.025, -0.003]: passes | **stack joins** |
| growth collapse | -0.5407 [-1.4829, -0.0608], cost +0.158: fails badly | log pool +0.0048 [-0.0011, +0.0110]: fails at the corrected level | **nothing joins** |

Reading:
- The hierarchical structure did not add what R1's simpler combinations did. At conflict onsets the challenger loses to the plain reference logit on the same inputs (-0.0164 [-0.0253, -0.0080]) and does not beat the stack. At war onsets it is not distinguishable from t162.
- At growth collapses it is badly miscalibrated (mean p twice the rate; p up to 0.99999) across eras and both data halves. The likely cause is the between part: about 28 origins' mean inputs carrying 70 slopes. This is unconfirmed, and no change is made after the result.
- Growth collapses' R1 flag does not survive the Bonferroni level: the log pool's gain was marginal, as R1 disclosed.
- The reference logit passes at conflict and war, with the largest gain at conflict (+0.0313), but under the rule only the challenger or R1's winner can join. It is recorded here, not carried.

Joining the 2027-Q1 issue as reported shadows: R1's causal non-negative stack of the group models (with the frailty's offsets) at conflict onsets and at war onsets. t162 stays the base and 2026-Q4-r3 the primary issue. Before the issue, the stack is ported to the lattice behind an option and checked against the study's forecasts.

### The stack in the lattice: check against the study (bnm-7yg.8.8, 28 November 2026, before the check)

Port: bnm.stack (R1's fit, tested against a fixture from combination.py's fit_stack to 1e-8) and bnm.lattice's `:stack {:scale :level :month :from}`. At that node the forecast issued is the stack, refit at each origin on the node's December rows known by then; the averaging's p where it cannot be fit yet. Only the forecast issued changes, not the node's state, book, errors or weights (tested on the toy world, where each stack forecast equals one rebuilt from the tap to 1e-12). bnm.ledger/shadow-command is t162's command with `:stack` at conflict onsets and war onsets (tested).

Check (docs/studies/stack_check.clj, both kinds on the shadow command):
- December year country rows 2003-2022 must equal docs/studies/stack_forecasts.py's study stack within 1e-6.
- Every other row is compared with t162's and its differences are counted by type. Month-scale and region rows must not differ. Year country rows at other months may differ, because the stack issues at every origin of the node.

If the check fails, the port is fixed, not the study.

### Food's uninformed rows out of the weights' evidence: t165-informed and t166-food-prior (bnm-56c.26, registered 28 November 2026, before either run)

Requested by the user ("port stack then fix food bug").

**The bug.** A node with no resolved outcome issues at climatology's 0.5. At food's year country node that is 2001-2006, about 300 rows against a rate near 0.2. Every earlier fix (t52a, t75, t152, t154) set a better level for those rows and lost 2020-22. The traced channel: those rows are scored as evidence for the averaging's weights when they resolve, and food's averaging keeps that evidence through 2021. So any change to their level moves the weights fifteen years later, and the base's 2020-22 score depends on the bug.

**The fix, at the root.** A row issued before its node had a resolved outcome is learned by the models, but not scored for the weights. In augur v0.25.0 a row with `:evidence false` is learned and not scored (tested in augur). In bnm.lattice, `:evidence-from :informed` marks such rows (tested: they are uninformed exactly until the node's first resolved outcome; the weights stay even after learning only uninformed rows; on augur v0.24 the test fails). With the fix on, the level issued before a node's first outcome can no longer set its weights, so a prior for that level (`--clim-prior`) can be judged on the level alone.

**Runs**, each a full world run, one at a time:
- **t165-informed**: t162's command with `:evidence-from :informed` added to `--set`, at every kind, since the principle is general. Kinds with no uninformed rows should match t162 byte for byte, and the differing kinds are listed.
- **t166-food-prior**: t165-informed plus `--clim-prior food_price_shock`.

**Reported** for each against t162, and t166 also against t165:
- the fold rule as amended 18 and 20 November, at every kind that differs;
- alerts, AUC, the scorecard and rank-0 tables;
- at food: mean p over the rate at 2003-06, the year averaging's weights at 2010, 2015 and 2020, and the 2003-06 and 2020-22 folds.

The question each answers:
- t165: does removing the uninformed evidence alone change food's later weights?
- t166: with that channel cut, does the prior still lose 2020-22?

Both are shadows. Adoption is the user's decision, and t162 stays the base. t164-food's number is not reused.
- Check result (28 November 2026). The lattice's stack equals the study's at every December year country row 2003-2022: conflict onsets 3308 rows, max |diff| 1.7e-15; war onsets 3402 rows, 7.8e-16. 192 and 58 December country rows in 2003-2022 have no study p because their outcomes are unresolved (the tap writes only resolved rows); the lattice stacks them too. Against t162, only December year country rows differ (conflict 4917, war 4556: those in 2003-2022 and the stacked origins before and after). No month-scale, region or other-month row differs. The port passes. The 2027-Q1 shadow is `bnm.ledger/shadow-command`.

Result of t165-informed (28 November 2026). **Every kind changed, not most: the registration's byte-for-byte expectation was wrong.** Every node at every scale and level has an uninformed stretch at the start of the run (from 1870 or 1960) before its first resolved outcome, not only food in 2001-06. Mean |change| at the scored rows: food 0.022, violence 0.006, the rest 0.003 or less.
- Against t162, pooled Brier -0.00030 [-0.00056, -0.00009], log -0.00113 [-0.00191, -0.00037]: a loss. Kind by kind (bnm.world-score), losses clear of zero at banking (-0.00046), violence (-0.00101) and war (-0.00017); a gain at conflict (+0.00011); food -0.00238 [-0.00760, +0.00035].
- Folds, pooled: 2003-06 +0.00000; 2007-09 -0.00008; **2010-12 -0.00112 [-0.00251, -0.00003]**; **2013-19 -0.00021 [-0.00038, -0.00003]**; 2020-22 -0.00018. Food by fold: +0.00000 (its 2003-06 rows are issued as before, by construction), +0.00077, -0.01378 [-0.03279, +0.00177], -0.00060, -0.00049 [-0.00646, +0.00564]. Losses clear of zero in at least one fold at banking, violence and war; gains at conflict, currency and growth. **Fails the fold rule.**
- Food's year country weights, t162 -> t165. Both are even to 2008. At 2010, economy 0.99 -> even. At 2015, all 0.80 / economy 0.20 -> all 0.99. At 2020, all 0.72 / economy 0.26 -> all 0.75 / exposure 0.24. The uninformed evidence was what put food on `economy` from 2010. Without it the weights take a different path, but they end in a similar place by 2020.
- Scorecard, pooled AUC 0.759 -> 0.758, log skill against clim +0.0411 -> +0.0399. Food: AUC 0.639 -> 0.623, within-origin 0.591 -> 0.596, p/rate 1.47 -> 1.55, alert cost 0.600 -> 0.623.
- Alerts, pooled cost difference -0.0015 [-0.0049, +0.0015]; food -0.0237 [-0.0669, +0.0121].
- Rank 0: no bucket moves by more than 0.01 except food's. There the 2-4 and never buckets rise (0.256 -> 0.290 and 0.250 -> 0.261 against rates 0.209 and 0.130): more over-forecast after an onset and with none.
- Reading: the channel is real. Removing the uninformed evidence changes food's later weights. But applied everywhere, the principle costs banking, violence and war through their own early uninformed stretches, and food is not better for it. t166 (the prior on top) runs as registered. A food-only version (`--kind-set` with `:evidence-from :informed` at food alone) is not registered.

### A second shadow: the reference logit at conflict onsets (bnm-7yg.8.8, 28 November 2026)

Decided by the user ("go with the recommendation") after R3's result, so it is an addition to R3's rule, disclosed here. R3's verdict let only the challenger or R1's winner join. The reference logit passed the same test at conflict onsets with the largest gain (+0.0313 [+0.0205, +0.0413] at the corrected level, Brier +0.0110, alert cost -0.032 [-0.052, -0.013]). It joins the 2027-Q1 issue as a second reported shadow at conflict onsets only (`bnm.ledger/reference-shadow-command`). At war its gain was smaller than the stack's, which stays.

Port: bnm.stack's reference logit, tested against a fixture from combination.py to 1e-8; bnm.lattice's `:stack` with `:method :reference`, tested on the toy world (equal to a rebuild from the tap to 1e-12, nothing else changed). Check, registered now and run after t166 (one run at a time): docs/studies/stack_check.clj with `reference` at conflict onsets. December year country rows 2003-2022 must equal docs/studies/stack_forecasts.py's reference forecasts within 1e-6, and nothing but December year country rows may differ from t162.

Also decided: after t166, food's weights are not tuned further (bnm-56c.26). Its problem reads as level and target, not combination: R1 put food in "selection holds", and t165 moved its weights without improving it.

### Target audit at currency crises and sovereign defaults (bnm-7yg.8.11 step 1, registered 28 November 2026, before any number)

Requested by the user ("go audit"). Read-only, no run and no model change. On R1's tap (December year country rows 2003-2022, t162's command) and the catalogues' sources:
1. **Definitions and timing**, from the code (bnm.economic-events, bnm.kinds): rule, source, known-lag, dating grid, refractory months, coverage span.
2. **Sovereign sources through the window.** Each 2003-2022 onset's dating sources: Laeven & Valencia 2018 (to 2017), Reinhart & Rogoff (to 2016), the Global Macro Database (to 2023). Onsets and rate by era, 2003-16 against 2017-22, the latter dated by GMD alone.
3. **Currency rule against its inputs.** Which of the node's input groups carry the exchange rate the rule is computed from, and when that reading is known at a December origin.
4. **Input coverage at onset rows**, both kinds: each row's share of non-zero inputs; the onsets at rows with almost none (under 10%); each group's presence at onset rows against all rows.

Reported as found, with no flag. It decides which of the plan's later steps (scoring by source presence; latest-value baselines) are registered, and at which kind.

Result of the target audit (28 November 2026; docs/studies/target_audit.py, full output in docs/studies/results/target-audit-2026-11-28.txt).
1. **Definitions and timing.**
   - Currency crises: Laeven & Valencia's rule on WDI's annual rate against the dollar.
   - Sovereign defaults: Laeven & Valencia 2018 (1970-2017) joined with Reinhart & Rogoff (to 2016) and the Global Macro Database's crisis-run starts (to 2023), a later source's year dropped within a year of an earlier one.
   - Both: dated in January, known 18 months after the window, scored at the year node, whose window is **24 months** (bnm.lattice-banking :year, offset 0, horizon 24). Each onset is therefore a positive row at two December origins: 117 currency and 101 sovereign positive rows for 59 and 56 onsets. The audit first assumed 12 months and was corrected before reading its sovereign split.
2. **Sovereign defaults change source inside the window.** Catalogue onsets dated by Laeven & Valencia or Reinhart & Rogoff: 21 in 2004-2017, **none from 2018**. Dated by GMD alone: 4 in 2004-2017, **34 in 2018-2023**, 14 of them in 2020. The year node's rate is 0.0152 at origins 2003-14 and **0.0666 at origins 2016-22**, 4.4 times as high. Scoring a forecast across 2003-2022 mixes two targets: a narrow catalogue to 2017, and from 2018 a broader one whose definition is the GMD's.
3. **Currency crises' inputs carry the rule's own series.** The node's theory reads the monthly rate's 12-month and 3-month fall (fast/fx). 58 of the 59 onsets in 2004-2023 have it in the two years before (Syria 2022 does not). The rule's input is not missing.
4. **Input coverage is not the split R1 used.** The share of non-zero inputs has median 0.983 (currency) and 0.984 (sovereign); no row is under 0.3. R1's "data-rich / data-poor" halves split rows at 0.98, so they do not separate covered from uncovered rows. The target/coverage flags at currency and sovereign rest on that halves rule, and say nothing about source presence.

Reading: the sovereign problem is the target, not the inputs. Its last six years are a different catalogue at four times the rate, which bears on t160-t162's sovereign work (the level and the 2020-22 fold) and on the halves flag. At currency crises neither the target nor the inputs show a gap. R1's halves-based flag there is weak evidence, since the halves do not measure coverage. Step 2 as planned (scoring by source presence) has nothing to split on at either kind and is not registered. Next, if the user agrees: a sovereign target decision (how 2018-2023 is dated), registered before any run.

Result of t166-food-prior (28 November 2026). Only food differs from t165-informed, as it should.
- Against t165 (the uninformed evidence cut in both, only the prior differs), food by fold:
  - **2003-06 +0.08004 [+0.02604, +0.12803]**, mean p 0.493 -> 0.186;
  - **2007-09 +0.00236 [+0.00094, +0.00403]**;
  - 2010-12 +0.00082;
  - 2013-19 -0.00105;
  - **2020-22 -0.02358 [-0.03461, -0.01117]**.
  - Pooled food Brier +0.01381 [-0.00121, +0.03076]. All kinds pooled: +0.00106 [-0.00005, +0.00259], with 2020-22 lost (-0.00181).
- Against t162: pooled Brier +0.00077 [-0.00043, +0.00230]; folds +0.00616 (gain), +0.00010, -0.00106, **-0.00029 (2013-19, loss)**, **-0.00199 (2020-22, loss)**. Food 2020-22 -0.02407 [-0.03494, -0.01203]. **Fails the fold rule.**
- **The question t166 was registered to answer: with the weights channel cut, the prior still loses 2020-22.** Food's weights are the same as t165's through 2010 and close after (2020: all 0.65 / exposure 0.32 against 0.75 / 0.24). The loss runs through the level: food's mean p at 2020-22 falls from 0.184 (t162 and t165) to 0.137, against a high rate in those years. The early prior's effect reaches 2020 through what the models learned, not through the weights. The 26 November reading ("channel: averaging weights") was partly wrong.
- As decided before this result, food's weights are not tuned further. bnm-56c.26 stays open as a known bug. t162 stays the base. Adoption is the user's.

### Sovereign defaults on a consistent target: GMD throughout (A) and the BoC-BoE database (C) (bnm-7yg.8.11 step 2, registered 28 November 2026, before any onset was counted)

Chosen by the user ("A and C") after the target audit, which found the catalogue dated by GMD alone from 2018 at 4.4 times the earlier rate. data/derived/econ-events.csv is hash-locked by the ledger and is not changed. The new catalogues are written beside it.

**Catalogues, fixed now:**
- **A, GMD throughout:** onsets are the first years of the Global Macro Database's sovereign crisis runs (data/derived/fiscal.csv, `gmd_sovereign`), for every country it covers, 1970-2023; known-lag 18 as now.
- **C, BoC-BoE:** the BoC-BoE Sovereign Default Database, 2026 edition (1960-2025; data/raw/slow/boc-boe-2026/, downloaded 28 November 2026 with its SOURCE.txt; Bank of Canada Valet DEBT_2026). An onset is the first year of a run of years with foreign-currency bank loans or bonds in default (FC_BANK_LOANS + FC_BONDS > 0): external commercial default, the definition closest to Laeven & Valencia's and Reinhart & Rogoff's. Coverage 1960-2025. Country names are mapped to ISO codes by a table written and tested before counting; unmatched names are listed.

**Step 2a, no run.** Per catalogue (current, A, C):
- onsets per year 1975-2025;
- the rate at 2004-2017 against 2018-2025;
- agreement within a year: A and C each against the established pair (Laeven & Valencia or Reinhart & Rogoff) over 1975-2016, where all are present, and A against C over 2018-2023.

The catalogue to carry forward is the one that agrees with the established pair before 2017 and has no break in its rate at 2018. If both pass, C is preferred, as an independent source with a definition fixed by its authors.

**Step 2b, runs (registered now, made after 2a).**
- `--sovereign-catalogue gmd|boc` in bnm.world-run, tested; it swaps only the sovereign catalogue.
- Runs t167-sov-gmd and t168-sov-boc: t162's command plus the option, `--kinds sovereign_default` (sovereign's inputs read the other catalogues, which do not change).
- Scored on each run's own target (the targets differ, so as t163): docs/studies/scorecard.py alone, with log skill against its causal climatology, pooled and within-origin AUC, level r and p/rate; and the same against t162's forecasts rescored on the new target.

Adoption of a new sovereign target is the user's decision.

Result of step 2a (28 November 2026; docs/studies/sovereign_catalogues.py, full output in docs/studies/results/sovereign-catalogues-2026-11-28.txt).
- Name matching: two fixes were made while running, before any table was read: the database's spellings (Côte d'Ivoire's curly apostrophe, both Congos, the Gambia, USSR/Russia, eSwatini, North Korea, each tested), and countries outside A's coverage list (e.g. ANT) skipped when writing. Unmatched: Czechoslovakia and Yugoslavia (pre-1992).
- Onsets per year, 2004-2017 against 2018-2025: current 1.57 -> 4.25 (2.70 times); **A (GMD) 1.93 -> 4.75 (2.46 times)**; **C (BoC-BoE) 2.64 -> 2.75 (1.04 times)**. In 2020: current 14, A 16, C 3. In 2022: 8, 8, 10. C has no onset in 2024 or 2025.
- Agreement within a year with Laeven & Valencia or Reinhart & Rogoff, 1975-2016. **A: 0.72 of its onsets are in LV/RR, and 0.78 of LV/RR's are in A.** C: 0.53 and 0.57. C's definition (foreign-currency bank loans and bonds only) leaves out the official-debt defaults and restructurings LV/RR count.
- 2018-2023, A against C: 9 of A's 38 onsets are in C; 9 of C's 22 are in A.
- **The registered rule does not choose.** A agrees with the established pair but breaks at 2018 (its own rate rises 2.46 times, most of it 2020). C has no break but agrees less with the pair. Neither passes both, so the choice is the user's. Step 2b's runs (both catalogues, scored on their own targets) go ahead as registered: they show how each target scores, not which is right.
- Amendment to step 2b (28 November 2026, before either run): t167 and t168 are full 13-kind runs, not `--kinds sovereign_default`. The base command's `--release-calendar` and `--recalibrate-intercept` refuse a kind not run. Removing them would change sovereign's inputs, because its other-kinds onset counts read conflict and war onsets at their release. Only sovereign defaults are judged. The other kinds change too, since their other-kinds counts read the sovereign catalogue; that is reported, not judged.
- Reference check result (28 November 2026). The lattice's reference logit equals the study's at all 3308 December year country rows of conflict onsets 2003-2022 (max |diff| 1.6e-15). Only December year country rows differ from t162. The port passes. The 2027-Q1 issue carries two shadows: `shadow-command` (the stack at conflict and war) and `reference-shadow-command` (the reference logit at conflict).
- Step 2b, t167-sov-gmd result (28 November 2026; full output in docs/studies/results/sovereign-step2b-2026-11-28.txt). t162 is rescored on target A by docs/studies/rescore.py (t162's p with t167's outcome on the rows both have; tested), which was written for this before reading any number. Sovereign on A: 3226 rows and 95 onsets, against 3217 rows and 101 onsets on the current target.
  - t167 (t162 rescored on A): AUC 0.585 (0.625); within-origin 0.613 (0.671); average precision 0.044 (0.049); mean p over the rate 0.97 (1.64); level r +0.22 (-0.06); log skill against climatology +0.0034 (+0.0014); Brier skill +0.007 (-0.010); log skill against own history +0.0191 (+0.0170); recall in the top 10% 0.242 (0.242); alert cost 0.119 (0.121) against 0.118 for never alerting.
  - t162 on the current target, for reference: AUC 0.641, within-origin 0.680, p/rate 1.54, log skill against climatology +0.0030, cost 0.129 against 0.126.
  - Read: on A, t167 fixes the level (p/rate 0.97, level r +0.22) and slightly beats t162's log skill. It ranks worse than t162 rescored on A (within-origin 0.613 against 0.671).
  - Other kinds (reported, not judged): only growth_collapse changes, log skill against climatology +0.0422 to +0.0414, AUC 0.643 to 0.642. The other eleven kinds are byte-identical with t162.
- Step 2b, t168-sov-boc result (28 November 2026; same file). Sovereign on C: 2708 rows and 99 onsets (C covers fewer countries).
  - t168 (t162 rescored on C): AUC 0.653 (0.595); within-origin 0.674 (0.597); average precision 0.066 (0.057); mean p over the rate 0.86 (1.45); level r +0.08 (+0.38); log skill against climatology +0.0043 (-0.0012); Brier skill +0.007 (-0.011); log skill against own history +0.0198 (+0.0143); recall in the top 10% 0.242 (0.242); alert cost 0.147 (0.152) against 0.146 for never alerting.
  - Other kinds (reported, not judged): only growth_collapse changes, log skill against climatology +0.0422 to +0.0418. The other eleven are byte-identical with t162.
- Step 2b summary, no verdict (the registration has no adoption rule; the choice is the user's). On its own target, each new run beats t162's forecasts rescored on that target in log skill (A +0.0034 vs +0.0014; C +0.0043 vs -0.0012) and in level (p/rate 0.97 and 0.86, against 1.64 and 1.45). Ranking within each origin: on A, t167 is worse than t162 rescored (0.613 vs 0.671); on C, t168 is better (0.674 vs 0.597). No run's alerts beat never alerting on any target. Targets differ, so these numbers do not compare across A, C and the current target.
- Decision (28 November 2026, the user): adopt C; the base of record is t168-sov-boc (twenty-seventh note to L1, docs/PHASE-CHANGES.md). Asked which target gave the most predictive power, the answer was that none is clearly ahead (sovereign skill near zero on all three, the other kinds unchanged); the user chose C as the cleanest and most consistent target. Step 2b had no adoption rule, so this is the user's choice, not a pass. bnm.ledger's base, command (`--sovereign-catalogue boc`), base files (sovereign defaults and growth collapses t168's) and inputs (data/derived/sovereign-boc.csv and sovereign-boc-coverage.csv) are updated, test-first; the ledger's command reproduces t168's exactly.

### Latest-value baselines at currency crises and sovereign defaults (bnm-7yg.8.11 step 3, registered 28 November 2026, before any number)

Requested by the user ("step 3"). No world run and no model change. The question, as R1's latest value at food: does the base's lattice add anything over the single reading most tied to the kind's own definition?

- **Base:** t168-sov-boc (the base of record), its year country rows at December origins 2003-2022 with resolved outcomes (docs/studies/scorecard.py's rows), sovereign defaults on target C.
- **Baselines**, each a causal one-input logit (docs/studies/latest_value.py, tested first): at each December origin, fit on the rows whose outcomes were resolved by it (origin at least 48 months earlier, scorecard.py's LAG, the rule its clim and own baselines use) from 1975 on, with at least five onsets; the input standardized on those training rows, ridge 1 on the slope, the intercept free. A row with no reading is not issued.
  - **Currency crises:** the latest 12-month fall of the monthly exchange rate published by the origin (data/fast/series.tsv `fast/fx`, US dollars per unit, each period with its release month): x = -log(fx_t / fx_{t-12}) at the latest period t published, both periods published.
  - **Sovereign defaults:** the latest external debt % GNI published by the origin (data/slow/series.tsv `debt/external_gni`, WDI DT.DOD.DECT.GN.ZS, with its release month), x = log(1 + debt). Arrears would be closer to C's definition, but no arrears series is on disk; adding one is a download and needs its own registration.
- **Measures**, against the base on the rows the baseline issues: log score, Brier, pooled and within-origin AUC, mean p over the rate; the log-score difference with a 90% interval from 2000 draws resampling origin years (combination.py's block_ci); the share of the base's rows issued.
- **Rule, fixed now (R1's target/coverage test):** a baseline beats the base if the log-score difference's 90% interval lies above 0 and the Brier gain's point estimate is above 0. Reported whatever the result; no change follows from it. Any action (a shadow, an input change) is the user's decision.

Result of step 3 (28 November 2026; docs/studies/latest_value.py, tested; full output in docs/studies/results/latest-value-2026-11-28.txt). **Neither baseline beats the base.**
- **Currency crises** (2419 of 3149 rows have a reading, 97 onsets there): base log -0.14837, AUC 0.788, within-origin 0.782, p/rate 1.29; the latest 12-month fall alone log -0.17346, AUC 0.469, within-origin 0.684, p/rate 1.50. Difference **-0.02509 [-0.03471, -0.01608]**, Brier gain -0.00281: the base is clearly better. The fall ranks countries within a year (0.684) but its level across years is wrong (pooled AUC under 0.5).
- **Sovereign defaults** on C (2303 of 3222 rows, 88 onsets): base log -0.15919, AUC 0.628, within-origin 0.658, p/rate 0.85; external debt alone log -0.16342, AUC 0.605, within-origin 0.622, p/rate 1.51. Difference -0.00424 [-0.00955, +0.00132], Brier gain -0.00038: not better, and the interval just reaches zero.
- Reading: at both kinds the lattice adds to its key input. Unlike food (where the latest reading ranked better than the lattice), neither kind has a target or coverage gap that a single reading exposes. R1's target/coverage flags at currency and sovereign rested on the halves split, which the audit showed does not measure coverage. With this result, nothing remains of them except sovereign's 2018 break, which the C target has fixed.

### R4: the decision layer (bnm-7yg.8.9, registered 28 November 2026, before any number)

Requested by the user ("close it, then R4"). Round 4's outline was fixed on 27 November (above): a 4:1 cost, budgets of 5% and 10%, thresholds fitted on 2003-2012 and evaluated once on 2013-2022, then frozen; three alert types. The details are fixed here. No world run and no model change: docs/studies/decision_layer.py, tested first, on the base t168-sov-boc's year country rows at December origins with resolved outcomes (scorecard.py's rows), every kind. Fit = origins 2003-2012, test = origins 2013-2022.

1. **Country alerts.** The current rule alerts at p >= 0.2, the cost-optimal threshold for calibrated forecasts at 4:1 (bnm.alerts/threshold-of). Two fitted rules:
   - *per kind:* the threshold minimizing the mean cost (4 per missed onset row, 1 per false alarm) on the kind's fit rows, searched over 0.01, 0.02, ..., 0.99, the lowest on a tie;
   - *pooled:* one threshold for every kind, minimizing the mean of the kinds' mean costs on the fit rows, the same grid.
   Measure on the test rows: each kind's cost per row, and the kinds' equal-weight mean, for 0.2, per kind, pooled, and the cheaper of never and always alerting. Difference against 0.2 with a 90% interval from 2000 draws resampling test origin years (the same years for every kind).
   **Rule:** a fitted rule replaces p >= 0.2 in the issues' alert tables if its pooled test cost is lower than 0.2's with the interval of the difference above 0. If both pass, the lower cost wins. Otherwise p >= 0.2 stays. Adoption is the user's.
2. **Origin waves.** A kind's wave origin is one whose rate of onset rows is at least 1.5 times the kind's mean rate over the fit origins. A wave alert fires when the origin's mean p is at least c times the kind's mean p over the fit origins. c is fitted once for all kinds, on the 130 fit origins (13 kinds x 10), by the 4:1 cost over the grid 1.00, 1.05, ..., 3.00, the lowest on a tie; the fixed comparator is c = 1.5. Reported on the test origins: waves, waves caught, false wave alerts and cost for the fitted c and for 1.5. Reported, no verdict: 130 origins are too few for a rule.
3. **Watch lists.** At each origin, each kind's top 5% and top 10% of countries by p (at least one). Recall (onset rows caught over onset rows) and precision on the fit and on the test rows, for the base and for scorecard.py's own and clim baselines (clim ranks no country, so its list is drawn by place order and reported as chance). Nothing is fitted; reported.

Disclosed now: the fit rows at origins 2009-2012 resolve after December 2012, so the fitted thresholds are not what a forecaster had in January 2013. The split is out-of-sample, not real time. What is frozen after the evaluation (the thresholds and c) is written to docs/studies/results/r4-thresholds.edn and used unchanged by every later issue.

Result of R4 (28 November 2026; docs/studies/decision_layer.py, tested; output in docs/studies/results/r4-decision-2026-11-28.txt, frozen values in r4-thresholds.edn). **p >= 0.2 stays.**
1. **Country alerts.** Mean test cost per row, kinds equal: p >= 0.2 **0.253**; per-kind fitted thresholds 0.260; one pooled threshold (0.24) 0.257; never or always 0.302. 0.2 minus per kind -0.0070 [-0.0214, +0.0056]; minus pooled -0.0039 [-0.0194, +0.0115]. Neither fitted rule is cheaper, so neither replaces 0.2. The fitted thresholds range from 0.06 (banking) to 0.53 (food). They do worse out of sample than the threshold the 4:1 cost implies for calibrated forecasts. At food (0.652 against 0.501) and war (0.083 against 0.062), fitting cost the most.
   - Kinds where alerts at 0.2 cost more than the cheaper constant rule on 2013-22: **market crashes** (0.478 against 0.332) and **sovereign defaults** (0.161 against 0.159). Fiscal consolidations (0.690 against 0.697) and inflation crises (0.063 against 0.065) are barely below it.
2. **Origin waves.** The fitted c is 1.50, the comparator's value. On the 130 test origins, 33 are waves: 11 caught, 22 missed, 5 false wave alerts (cost 93). Eight of the 11 caught are inflation crises' 2014-2022. Missed: every currency wave (2013-15, 2020-22), conflict 2013-14, war 2013 and 2021, sovereign 2014 and 2020-21, food 2020-21. The lattice's mean p does not rise with most kinds' waves. Its level follows them late, as the level-r and fold results have shown.
3. **Watch lists.** Test recall / precision, kinds equal: at 5%, the base 0.320 / 0.324, own history 0.153 / 0.197, chance 0.060 / 0.106; at 10%, 0.439 / 0.248, 0.265 / 0.176, 0.112 / 0.100. The base's list catches about twice what each country's own history does at both budgets, in both periods.
- Reading: the decision layer to keep is the one already used, p >= 0.2 for country alerts. The ranking (watch lists) is where the forecasts are most useful. Wave timing is where they are weakest. Two kinds' alerts at 0.2 are worse than never alerting on 2013-22 (market crashes, sovereign defaults on C); this is reported, and whether those kinds' alerts are shown is the user's decision.
- Decision (28 November 2026, the user): keep both kinds' alerts, with a note. bnm.alerts/r4-caution holds the two kinds and their 2013-22 costs; every alert report prints a note under the country table (tested).

### Point-in-time fixes as one shadow (bnm-7yg.8.3.1-.5, registered 28 November 2026, before any run)

Requested by the user ("continue with the fixes") after R4. R0.3's treatment, amended: the base is now t168-sov-boc, not t162, and the shadow is named t169-pit, since t164 is taken by the dropped t164-food. Every fix is built test-first behind an option that is off by default, so the base reproduces. The shadow is t168-sov-boc's command with the options and `--known r8-pit`. It is scored once against t168-sov-boc: the fold rule as amended 18 and 20 November, alerts, AUC, the scorecard and rank-0 tables. It joins the 2027-Q1 issue as a reported shadow. No adoption follows from it alone; adoption is the user's. t169-pit's full option list is registered before it runs, once fixes 2-5 are built.

**r8-pit, the rebuilt named run (PIT 1, audit findings 1 and 10).** r7-at-fx's command (data/runs/r7-at-fx/command.txt: r6-at-fx's on the current data/slow/series.tsv) with two new bnm.onsets options, each tested:
- `--release-known true`: an event's known month no earlier than its source's release (bnm.onsets/release-known). Conflict and war onsets: October of the year after the onset, the lattice's release calendar. Banking onsets: 18 months on, the convention data/slow/events.tsv gives Laeven & Valencia's onsets, now also the ESRB's 50, which it writes known the day they start. Other kinds unchanged. The longest lag per kind, which sets when a row's outcome is resolved for training, follows.
- `--real-lags true`: the named model's series database read at bnm.named/real-lags' publication lags (world food prices at 2 months, not 1).
Run kind by kind as r7 (`--kinds <kind> --name r8-pit/kinds/<kind> --threads 3`), one process at a time, in r7's order (conflict, war, protest, violence, coup, banking); preds.tsv and onsets.txt concatenated in that order. Expected: protest, violence and coup rows equal r7's in the history and base models, and differ in the named family only through real-lags.

**t169-pit, the shadow (registered 28 November 2026, after fixes 2-5 were built and before any run).** t168-sov-boc's command (bnm.ledger/command) with `--known r8-pit` in place of r7-at-fx, and:
- `--wdi-editions true` (PIT 2): every WDI annual series at its first archived edition, now in the kind theories' tables and the derived real rate too (bnm.world-run/theory-db-opts, bnm.named/wdi-derived);
- `--pit-sources true` (PIT 3): the BIS's quarterly series at 6 months; the Extended PWT no later than PWT's read year; the OECD's house valuation two quarters back; IRR's coding at its releases (resources/bnm/releases.tsv, six releases dated from the papers and Wayback snapshots, the later end of each window taken);
- `--pit-calendar true` (PIT 4): banking onsets known 18 months on; the release calendar of conflict and war onsets carried to the labels (bnm.lattice-banking/label-known-at), the aftermath kernels, the benchmarks and the hard rows (published-through);
- `--pit-releases true` (PIT 5): Maddison, NMC and PWT read as nothing before their first release.
Each option is tested. Without them the base's code paths are unchanged: every option is off by default, and the ledger tests pin t168-sov-boc's command. Run after r8-pit, one run at a time. Scored as registered above. Every kind is expected to differ from t168-sov-boc, since WDI and the BIS reach most kinds.

Not fixed, and why (each stays on the record):
- Audit 15, the recession flag from first-print GDP: data/slow/series.tsv holds one revised vintage of WDI's growth, so no first print is on disk. Fixing it needs WDI's archived editions' values (a download, its own registration).
- Audits 11 and 12, single revised vintages (GMD, V-Dem, WID, Maddison 2023, JST, BVX, MV): no earlier vintages on disk. Documented as not real time.
- Audit 17, the ex-post risk set: a label definition, not a feature. No fix needed.
- Audit 18, a partial final month dated as a whole one (live issues only): fixed in scripts/global-monthly.py (tested). data/derived/global-monthly.tsv is pinned by the ledger and is not regenerated now; the next data refresh writes it.
- Audits 19 and 20: not on t168's path, or row existence only. Low, left.
- Audit 21, options chosen on the evaluation period: not a data leak. Backtest skill is read as in-sample; forward issues judge.

**r8-pit and t169-pit results (28 November 2026; logs data/runs/logs/t169-pit-{score,folds,alerts,scorecard,rank0}.txt).**
- r8-pit as expected: protest, violence and coup rows in the history and base models are identical to r7-at-fx's. Conflict and war combiner rows are fewer (65864 against 66807, 65859 against 67761), because release-known holds back the latest UCDP year from training.
- t169-pit ran in 43 minutes. The rank-0 onsets file was rebuilt with run-catalogues `{:at-risk "catalogue" :sovereign-catalogue "boc"}` plus banking's lb/catalogue.
- Pooled against t168-sov-boc: Brier -0.00121 [-0.00214, -0.00026], log -0.00600 [-0.00937, -0.00311]. Log skill against climatology falls from +0.0412 to +0.0351 (about 15%). Pooled AUC 0.760 to 0.746, within-origin 0.749 to 0.739. Alert cost 0.260 to 0.269, dcost -0.0088 [-0.0190, +0.0012]. Episodes caught 8 of 20, the same as the base.
- Fold rule as amended 18 and 20 November: fail. The 2007-09 fold and the pooled total lose. Dominance cannot override, since pooled Brier, alert cost and AUC all fall.
- By kind (log, 90%):
  - growth_collapse carries the loss: -0.04946 [-0.07411, -0.02764]. AUC 0.643 to 0.520, log skill against climatology +0.0418 to -0.0076, alert cost 0.382 to 0.427. Rank 0: its 2-4 band rises to p 0.175 against a rate of 0.068.
  - market_crash -0.02536 [-0.05568, +0.00240] (log skill against climatology +0.0849 to +0.0595).
  - war_onset -0.00215 [-0.00451, -0.00048]; banking Brier -0.00025 [-0.00050, -0.00000].
  - coup gains: +0.00403 [+0.00200, +0.00658] (within-origin AUC 0.866 to 0.875).
  - Every other kind is within its interval. Protest surges are unchanged to five decimals, against the registered expectation that every kind would differ.
- Read: the point-in-time fixes cost about 15% of the base's measured skill, nearly all of it at growth collapses and market crashes. The single run does not say which option causes the growth collapse loss. Leading candidates: WDI's first editions (--wdi-editions), against a target dated on revised growth, and the BIS's six-month lag (--pit-sources). No adoption follows (registered). The user decides.

**Root cause of t169-pit's growth collapse loss (registered 28 November 2026, before any run).** Requested by the user ("let's figure out the root cause, this does look like a bug"). A diagnosis, not a candidate: nothing here can be adopted. Year by year, t169-pit's growth collapse forecasts correlate with t168-sov-boc's at only 0.02-0.8 by origin (2008: 0.39, 2020-21: 0.02-0.04). Every year moves, not only the 2008-09 crisis.
- Runs t170-wdi, t171-src, t172-rel, t173-cal, t174-known: t168-sov-boc's command (bnm.ledger/command) plus one change each: `--wdi-editions true`, `--pit-sources true`, `--pit-releases true`, `--pit-calendar true`, and `--known r8-pit` in place of r7-at-fx. Run in that order, one at a time, every arm run whatever the earlier ones show. They are full 13-kind runs, as the 28 November amendment to step 2b requires.
- Read: each arm against t168-sov-boc with bnm.world-score (growth_collapse log with its 90% interval, and the pooled total), and growth_collapse's pooled AUC from scorecard.py. An arm whose growth_collapse log loss is clear of zero is implicated. Its code path is then traced to the inputs growth collapses read, and a bug found there is fixed test-first. If no arm alone is implicated, the loss is an interaction, and pairs are registered next.
- Logs: data/runs/logs/t17x-*-score.txt.

**t170-t174 results and root cause (28-29 November 2026; logs data/runs/logs/t17{0..4}-*-score.txt).** Growth collapse log against t168-sov-boc, 90%:
- t170-wdi -0.03149 [-0.05227, -0.01337], implicated (folds 2010-12 and 2013-19 lose; forecasts identical through 2005, then correlation 0.62 in 2006 falling to about 0 by 2019-21).
- t172-rel -0.02101 [-0.03856, -0.00388], implicated (the 2007-09 fold loses; correlation back to 0.8-0.99 from 2011).
- t171-src +0.00000, t173-cal -0.00009 [-0.00016, -0.00004], t174-known +0.00000: not implicated (pooled: t171 -0.00191 log at other kinds; t173 and t174 near zero).
- Root cause at t170, a bug: under --wdi-editions a WDI year before 2004 reaches its first edition 16 months on (data/derived/wdi-editions.tsv), so at a December origin the newest year held is 24 months old. bnm.lattice-political/wdi-reader's cap of 18 months then reads nothing. Every WDI gauge in the political year rows (infant mortality, working-age share, inflation, food inflation, tertiary, urban share) was nil at every origin from 1975 to 2004, then reappeared, and the year node's averaging met them with no history. The option was meant to delay those values a year, not delete them. Checked directly: the year rows for BRA, FRA and NGA at Dec 1990, 2000, 2003 and 2004 lose indices 20, 21 and 23 under the option, and are identical at Dec 2005, 2006, 2010, 2015 and 2019. Fixed test-first (999d67e): under --wdi-editions a WDI series' cap grows by bnm.named/wdi-edition-delay, 12 months for each year back from the year before the origin whose first edition is still to come. That is 12 before 2004 and 0 after, so post-2004 reads are unchanged. Other readers of the editions-dated database cap at 30 months, past the 27 months the editions reach, and keep their values. The BIS credit cap of 12 months reads a quarterly series the option does not touch.
- t172 is not a bug: under --pit-releases Maddison and NMC read as nothing before their first tabulated releases (December 1995 and April 1993), so training rows up to 1995 lose growth3, log GDP per head and the soldier gauges. That is what the option was registered to do. resources/bnm/releases.tsv starts Maddison at 1995 and errs stale; earlier Maddison books (1982, 1989) are not tabulated, since their dates and coverage have not been checked.

**Runs t175-wdi and t176-pit (registered 29 November 2026, before either run, on 999d67e).** t175-wdi: t170-wdi's command (t168-sov-boc plus `--wdi-editions true`) on the fixed code. t176-pit: t169-pit's command on the fixed code. Run in that order, one at a time. Read: t175-wdi as t170 (growth collapse log against t168-sov-boc and the pooled total). t176-pit as t169-pit was registered (the fold rule as amended 18 and 20 November, alerts, AUC, the scorecard and rank-0 tables against t168-sov-boc). It replaces t169-pit as the point-in-time shadow. No adoption follows; the user decides.

**t175-wdi and t176-pit results (29 November 2026; logs data/runs/logs/t175-wdi-score.txt, t176-pit-{score,folds,alerts,scorecard,rank0}.txt).**
- t175-wdi: growth collapse log +0.00153 [-0.00236, +0.00618] against t168-sov-boc, against t170-wdi's -0.03149. The fix removes --wdi-editions' loss. Pooled log -0.00163 [-0.00552, +0.00135].
- t176-pit against t168-sov-boc: pooled Brier -0.00046 [-0.00132, +0.00033], log -0.00326 [-0.00619, -0.00088] (t169-pit: -0.00121 and -0.00600). Log skill against climatology +0.0412 to +0.0378 (about 8%; t169-pit about 15%). Pooled AUC 0.760 to 0.748, within-origin 0.749 to 0.741. Alert cost 0.260 to 0.264, dcost -0.0033 [-0.0116, +0.0054].
- Fold rule as amended 18 and 20 November: fail. The 2003-06 fold loses (log -0.00547 [-0.00958, -0.00207]). Dominance cannot override, since pooled Brier, alert cost and AUC all fall.
- By kind:
  - growth_collapse log -0.01915 [-0.03534, -0.00360]. About t172-rel's -0.021: what remains is --pit-releases' honest cost. AUC 0.643 to 0.545, log skill against climatology +0.0418 to +0.0227, alert cost 0.382 to 0.385.
  - market_crash -0.01993 [-0.04816, +0.00564].
  - coup +0.00403 [+0.00202, +0.00658].
  - Banking Brier -0.00025 [-0.00050, -0.00000].
  - The rest are within their intervals.
- Read: with the bug fixed, the point-in-time fixes cost about 8% of the base's measured skill. Growth collapses (Maddison before its first release) and market crashes carry most of it. t176-pit is the reported shadow in the 2027-Q1 issue. No adoption follows; the user decides.

### The availability layer (bnm-7yg.8.3.6, registered 29 November 2026, before any code)

Design and audit in docs/AVAILABILITY.md; the user chose to fetch old vintages (option B). Registered now:
- A0, golden check: a tool builds the t168-sov-boc command's specs (pipeline-specs, no learning) and hashes every lattice-boundary input, each kind's `:gauges`, `:target`, `:offset`, `:exposure` and `:resolutions`, per kind, scale and origin, in run order. Two builds on the same commit must hash identically, or the golden is not usable and that is reported. The hashes are kept under data/runs/golden/.
- A1, refactor gate: each reader ported to the `known-at` view must leave the golden unchanged under the `:legacy` setting. A change in any hash fails the port; no exception is made for a "harmless" difference.
- Bug fixes found by the audit go behind the new setting, test-first, and do not change `:legacy`.
- A4, the run on the new layer, is registered separately with its name and reading before it runs. Nothing is adopted; the user decides.

**Amendment (29 November 2026, decided by the user before any run on the layer).** The user chose to make reading every input as published the only behaviour, not an option beside the old one: git history keeps the old code. So A0 and A1 are dropped. There is no `:legacy` reading to hold fixed, and the golden check was never completed (its spec build was stopped). The point-in-time switches (`--leak-fixes`, `--real-lags`, `--pwt-stale`, `--lag-stale`, `--wdi-editions`, `--pit-sources`, `--pit-calendar`, `--pit-releases`, `--release-calendar`, and bnm.onsets' `--release-known` and `--real-lags`) are withdrawn and refused. t168-sov-boc and every run before it reproduce at commit 15daf44 (bnm.world-run/last-switched). The ledger's base command no longer passes the withdrawn switches, so on the current code it is not t168-sov-boc's reading. Which code the next forward issue runs is the user's decision. A4 is registered separately before it runs.

**Review fixes (29 November 2026, before any run on the layer).**
- PWT `irr` was dated to PWT 9.0 (June 2016) in resources/bnm/releases.tsv; 9.0 has no `irr` column and 9.1 (April 2019) was the first with it, so the profit rate could be read almost three years early. Fixed. test/bnm/releases_test.clj now checks every held edition against the release table (the same month, and each column a release introduced first appears in its edition), and would have caught it.
- releases.tsv is the one authority for release dates: the first-public dates, Laeven-Valencia's, Reinhart-Rogoff's and the ESRB's moved into it, the on-disk editions take their months from it, and an `approx` column marks every unverified month (LV 2026's among them). Maddison's 2010-2023 releases now carry the months the held editions show (February 2010, January 2013, January 2018, November 2020, April 2024) in place of each year's December.
- The backcast policy is stated in docs/AVAILABILITY.md ("Backcasts"), with a table of which sources are read as published and which are still read from a later revision (WDI values, BIS, FAOSTAT, FRED, IRR, UCDP membership, V-Dem, the single-file compilations). Its earlier text described a per-datum flag the code does not have; `--backcast exclude` is a source-level mask before first publication.
- The forward ledger refuses an issue unless the code matches t168-sov-boc's commit (bnm.ledger/base-code, 15daf44): issues run from a worktree there until the user chooses a new base.

**A4: the base's command on the availability layer (registered 29 November 2026, before any run; bnm-7yg.8.3.6.5).** The user asked for R and V-Dem's editions first, then A4. All three runs are made on one commit, the one that commits this registration, recorded in each run's directory. They run one at a time, in this order:
1. **r10-avail**, the named run behind `--known`: r7-at-fx's command (data/runs/r7-at-fx/command.txt), kind by kind (`--kinds <kind> --name r10-avail/kinds/<kind> --threads 3`) in r7's order (conflict, war, protest, violence, coup, banking). preds.tsv and onsets.txt are concatenated in that order. Every onset is known at its source's release and every series is read as published, with no option (r8-pit needed `--release-known` and `--real-lags`).
2. **Run t177-avail:** bnm.ledger/command on this commit with `--known r10-avail`, `--backcast allow`, the default.
3. **Run t178-avail-x:** t177-avail's command with `--backcast exclude`. The named run is r10-avail's own, which reads revised values.

Read, each against t168-sov-boc and against t176-pit: the fold rule as amended 18 and 20 November, pooled and by kind; alerts at p >= 0.2; AUC; the scorecard; and the rank-0 tables, with the same scripts as t176-pit. t178-avail-x against t177-avail gives the cost of excluding backcasts. Expected: lower measured skill than t168-sov-boc, as t176-pit found. A loss is not a reason to bring back a reading the user has withdrawn. Nothing is adopted; the user decides the base. The forward ledger stays on t168-sov-boc's code (bnm.ledger/base-code) until then.

**A4 results (29 November 2026, commit ff3eaea; logs data/runs/logs/t177-avail-vs-{t168,t176}-*.txt, t178-avail-x-vs-{t168,t176,t177}-*.txt).** r10-avail ran 12:26-14:40, t177-avail 14:40-15:23, t178-avail-x 15:23-16:03.
- t177-avail against t168-sov-boc: pooled Brier -0.00077 [-0.00274, +0.00085], log -0.00480 [-0.01065, +0.00014]. Log skill against climatology +0.0412 to +0.0363. Pooled AUC 0.760 to 0.724, within-origin 0.749 to 0.729. Alert cost 0.260 to 0.278, dcost -0.0178 [-0.0480, +0.0060]. Fold rule: fail. 2003-06 log -0.0120 [-0.0289, +0.0054] and 2020-22 log -0.0051 [-0.0096, -0.0011]; dominance cannot override, since Brier, alert cost and AUC all fall.
- By kind (t177-avail against t168-sov-boc):
  - banking_crisis log -0.0168 [-0.0252, -0.0087] (Brier -0.0022 [-0.0037, -0.0010]); log skill against climatology +0.023 to +0.006. Banking's own lattice now reads onsets at 18 months and as the catalogue's editions listed them. It read 12 months even under the old --pit-calendar.
  - conflict_onset log +0.0083 [+0.0030, +0.0153] GAIN; coup log +0.0038 [+0.0019, +0.0062] GAIN.
  - growth_collapse log -0.0081 [-0.0218, +0.0058]; within-origin AUC 0.609 to 0.455.
  - market_crash log -0.031 [-0.110, +0.022].
  - The rest are within their intervals.
- t177-avail against t176-pit, the earlier point-in-time shadow: pooled log -0.0015 [-0.0072, +0.0032]. Banking -0.0150 [-0.0237, -0.0077], conflict +0.0063 [+0.0008, +0.0124] GAIN, growth +0.011 [-0.001, +0.030].
- t178-avail-x (backcasts excluded) against t168-sov-boc: pooled Brier -0.00271 [-0.00466, -0.00085], log -0.01122 [-0.01735, -0.00555]. Log skill against climatology +0.0296. Pooled AUC 0.705, alert cost 0.290, dcost -0.0297 [-0.0576, -0.0025] LOSS. Fold rule: fail (2010-12, 2013-19 and 2020-22 lose).
- t178-avail-x against t177-avail, the cost of excluding backcasts: pooled log -0.0064 [-0.0100, -0.0025]. Coup -0.025 [-0.050, -0.010] (V-Dem before its first public release), banking -0.009, growth -0.018 [-0.045, +0.013].
- Read: with every input read as published, the model keeps about 88% of t168-sov-boc's measured skill against climatology (+0.0363 against +0.0412), or 72% when backcasts are excluded (+0.0296). The losses sit in banking (the corrected 18-month lag and its editions), growth and market crashes. Conflict onsets and coups gain. As registered, a loss is no reason to bring back a withdrawn reading. Nothing is adopted; the user chooses the base. The forward ledger stays on t168-sov-boc's code.

### Leak-free skill, step 1: attribution (bnm-7yg.8.3.7, registered 29 November 2026, before any number)

The user asked how to keep predictive quality without leakage. Step 1 asks where t168-sov-boc's lost skill came from. No world run; tools/bnm/leak_attribution.clj on commit HEAD.

Rows: the year country rows at December origins with resolved outcomes in t177-avail's forecasts.tsv, for growth_collapse and banking_crisis. Each input's direction is fixed on origins 1975-2002, and each input is scored once on 2003-2022 by within-origin AUC (Mann-Whitney within each origin, pooled over origins by onset pairs). There is a 90% interval over origin years (2000 draws, seed 1).

- **H1, revision coupling (growth_collapse).** The year row's inputs are read twice: on the file's revised values (no editions; release timing as now), and as published (Maddison, NMC and V-Dem editions). For each input: AUC revised, AUC as published, and their difference. Also scored: the revision itself (revised less as published) for log GDP per head and growth3. H1 holds if growth3 or log GDP per head lose at least 0.03 AUC as published and the revision alone has an AUC above 0.55 on the side that predicts a collapse. That is, the revised values carry the outcome.
- **H2, real-time knowledge of banking crises (banking_crisis).** The own-history inputs (log years since the last known onset, counts in 10 and 30 years) are read three ways: known 12 months after onset (t168-sov-boc's reading); as the catalogue's editions listed them, 18 months on (now); and known in the onset month (a ceiling, not a feasible reading). H2 holds if the editions reading loses at least 0.03 AUC against the 12-month one. Then most of banking's loss is when crises become known, and a real-time distress signal is worth building (step 2).

Reported as computed, whichever way they fall. Nothing changes in the model from this step.

**Step 1 results (29 November 2026; data/runs/logs/leak-attribution-step1.txt).**
- **H1 holds.** growth3's within-origin AUC is 0.570 [0.546, 0.602] on revised values and 0.502 [0.447, 0.550] as published (-0.068). Log GDP per head -0.025, population growth -0.062. The revision alone (revised less as published) scores 0.558 [0.514, 0.623] for growth3 and 0.561 for log GDP per head. The revised values carry the outcome: the old growth skill read revisions made after the fact, and these inputs cannot recover it. V-Dem's inputs do not move, since its oldest held edition is 2020's and earlier origins read the file either way.
- **H2 fails.** Banking's own-history inputs differ by at most 0.02 between onsets known at 12 months and as the editions listed them; the onset-month ceiling equals the 12-month reading. From 2003 all three predict below chance in their 1975-2002 direction. Banking's loss in A4 does not come from when crises become known. The A4 note above, which put it on the 18-month lag and the editions, was a guess and is withdrawn.

### Step 1b: banking's inputs (registered 29 November 2026, before any number)

Requested by the user after step 1. Same measure and rows as step 1 (banking_crisis, t177-avail's outcomes, within-origin AUC with the direction set on 1975-2002 and scored once on 2003-2022, 90% interval over origin years). The inputs are bnm.lattice-banking/extended-table's columns, read two ways:
- **legacy:** series.tsv's stored availability dates (t168-sov-boc's dating: the BIS at 4 months, WDI at 9, no editions and no per-country dates); credit's BIS-or-WDI choice and its years from the whole file; PWT without its editions.
- **now:** load-series' dating, credit and exchange rates as published by each row's origin, PWT's editions.

credit-wide is also read with one change at a time: the dating alone, and the choice from the whole file alone. Reported per column: AUC under each reading and the difference. Banking's loss is placed in a column if that column loses at least 0.03. This step cannot see what the year node gets from the quarters, nor the effect on training of outcomes resolving 18 months on rather than 12. Those would need runs.

**Step 1b results (29 November 2026; data/runs/logs/leak-attribution-step1b.txt).** No extended input loses 0.03; the largest drop is labour share's -0.025. Credit to the private sector (credit-wide, the strongest input at 0.708) keeps its AUC (0.718 now; 0.708 with the as-of choice on the stored dates). But it reaches 17% fewer rows (1791 against 2156), because WDI's credit years now wait for each country's first archived edition. tfp3 moves +0.265 on 963 rows with a wide interval. Banking's loss is not in what the extended inputs rank. What remains is what this measure cannot see: the rows credit no longer reaches, the quarter nodes, and training on outcomes 6 months later.

### Step 1c: three diagnostic runs for banking (registered 29 November 2026, before any run)

Requested by the user. Each is t177-avail's command (`--known r10-avail`) on t177-avail's commit ff3eaea with one patch in a temporary worktree. The patches are never committed, and nothing is adopted. Run one at a time, in this order:
- **Run t179-d1-credit:** WDI's private credit dated by the editions table only, not each country's first archived edition (bnm.named/availability-rules skips the archive for FS.AST.PRVT.GD.ZS).
- **Run t180-d2-bisq:** the BIS's quarterly series at series.tsv's 4 months (bnm.named/bis-quarterly-lag 4, "BIS" out of resources/bnm/ragged.edn).
- **Run t181-d3-lag12:** banking onsets and outcomes known 12 months on (bnm.lattice-banking/banking-known-lag 12), the editions kept.

Read: banking_crisis's Brier and log against t177-avail with 90% intervals (bnm.world-score), and the share of t177-avail's banking log loss against t168-sov-boc (-0.0168) that each patch takes back. Pooled scores are reported too. A diagnostic that takes back most of the loss marks where an honest rebuild should aim. It does not license bringing back the reading it patches.

**Step 1c results (29 November 2026; data/runs/logs/t179-d1-credit-*, t180-d2-bisq-*, t181-d3-lag12-*; each patch in its -patch.diff; worktrees removed).** Banking against t177-avail:
- t179-d1-credit: log +0.00003 [-0.00102, +0.00123]. Credit's dating is not the cause.
- t180-d2-bisq: banking +0.00014 [-0.00091, +0.00113]. The BIS's quarterly lag is not the cause. Pooled log -0.0039 [-0.0070, -0.0017]: reading the BIS at 4 months costs the other kinds.
- t181-d3-lag12: banking log +0.0147 [+0.0077, +0.0234] GAIN, Brier +0.0019 [+0.0008, +0.0033] GAIN. That takes back 87% of t177-avail's banking loss against t168-sov-boc (-0.0168). Step 1 found the own-history inputs barely move, so the effect comes mostly from training: outcomes that resolve 6 months sooner.
- Is 12 months honest? The catalogue's own record says no. Crises that started within three years of an edition were first listed 10 months after their year ended (the 2008 edition, 2 crises), 18 months after (2010, 11 crises) and 30 months after (2012, 1 crisis). Crises from 2013 to 2016 first appeared in the 2018 edition. Of the banking skill t168-sov-boc had, about 87% rested on learning crisis outcomes sooner than the catalogue published them. Recovering it honestly needs evidence that a crisis was recognised in real time, not a shorter lag.

### Leak-free skill, step 2a: honest inputs for growth collapses (registered 29 November 2026, before any number)

The user chose growth first. Step 1 found growth's old skill rested on revised values. Step 2a screens inputs a forecaster had at each origin, with step 1's measure and rows (growth_collapse, t177-avail's outcomes, within-origin AUC; direction set before 2003, or from 1990 where a source starts later; scored once on 2003-2022, 90% interval over origin years). Tool: bnm.leak-attribution growth-honest.
- **First prints, from the WDI Database Archives' values** (data/raw/vintages/wdi, 144 editions 1989-2026; scripts/wdi-edition-values.py gathers them). Each read from the newest edition out by the origin: GDP per head growth, its latest year (fp-growth) and its three latest summed (fp-growth3); population growth, its latest year (fp-pop-growth).
- **Monthly series, as published** (bnm.named/load-series), each a change to the origin: the IMF's commodity terms of trade over 12 and 36 months (tot12, tot36); the real effective exchange rate over 12 months (reer12); consumer price inflation (infl, the latest year-on-year rate); the policy rate over 12 months (policy12); share prices over 12 months (share12). Also BIS credit to GDP over three years (credit3), and the WDI exchange rate's latest annual depreciation as published (fx-dep).

An input carries honest signal if the lower end of its 90% interval is above 0.5. Coverage (rows) is reported with each, since the monthly series cover few of the countries where growth collapses happen. Nothing changes in the model from this step. The inputs that pass go to a registered build and run (step 2b).

**Step 2a results (29 November 2026; data/runs/logs/leak-attribution-step2a.txt).** Only the policy rate's 12-month change carries signal: 0.608 [0.541, 0.680], on 614 rows. Share prices (0.576 [0.468, 0.686], 750 rows) and BIS credit's 3-year change (0.567 [0.494, 0.658], 666 rows) do not pass. Neither do first-print growth per head (0.522), its three-year sum (0.514), the terms of trade over 12 months (0.525) or depreciation (0.517). Population growth (0.413), the terms of trade over 36 months (0.399) and inflation (0.343) score below chance in their pre-2003 direction: their relationship reversed after 2003.

### Step 2b: why growth forecasts rank below chance (registered 29 November 2026, before any number)

The user asked to find what went wrong with growth before choosing a fix. t177-avail's growth_collapse within-origin AUC is 0.455. Below chance means something misleads the forecast, not merely a lack of information. Two checks on existing runs, no new run:
1. Within-origin AUC of growth_collapse's year country forecasts for each origin year 2003-2022, for t168-sov-boc, t176-pit and t177-avail. Also by income group (high, upper-middle, lower-middle, low, World Bank 2023 classes where data/ref holds them, else by region).
2. The year country node's averaging weights by group (weights.tsv), as means over origins 1990-2002 and 2003-2022, for t168-sov-boc and t177-avail. This shows which input groups the forecast leaned on, and whether t177-avail moved its weight to a group that ranks wrongly.

What these show decides the next registered step: a diagnostic run, or a change.

**Step 2b results (29 November 2026; data/runs/logs/growth-diag-step2b.txt, docs/studies/growth_diag.py).**
- Growth onsets bunch at the December 2007/2008 origins (73, the 2009 recession) and 2018/2019 (185, 2020). At 2007/2008 t168-sov-boc ranks 0.725/0.744, t176-pit 0.509/0.559, t177-avail 0.370/0.408. By region, t177-avail is below or at chance everywhere but Oceania (Europe 0.470 against t168-sov-boc's 0.610).
- The year country node's weight on the economy group, 2003-2022: t168-sov-boc 0.863, t176-pit 0.501, t177-avail 0.083. The weight moved to climatology (0.473), world (0.247) and fiscal (0.130).
- Cause found, an error in the availability layer. Maddison's editions change base year: the 2004-2013 editions are in 1990 dollars, MPD 2018 on and the file on disk in 2011 dollars. USA's 2000 is 45,886 in the file and 28,129 in the 2004 edition; Nigeria / USA goes 0.047 to 0.041 to 0.036 to 0.060. Training rows before 2004 read the file, so every country's log GDP per head fell by about 0.5 when the editions began, and by different amounts per country. It rose again in 2018. The year node learned on one scale and met another, so the economy group stopped working. A forecaster always read one edition, so levels from different editions should never be compared.

### Step 2c: GDP per head relative to its edition (registered 29 November 2026, before any run)

The year row's log GDP per head becomes the country's log GDP per head less the median over countries of the same edition and year: the file's for a row read through the release table, else the edition's. A change of base year cancels out. The growth rates, NMC's ratios, V-Dem's indices and PWT's stretches are already free of units. Built test-first and committed. **Run t182-rel** is t177-avail's command (`--known r10-avail`) on that commit, scored against t177-avail and t168-sov-boc as in A4, with step 2b's two checks. The break is confirmed as the cause if growth_collapse's within-origin AUC rises above 0.5 and the economy group regains weight. A recovery to t168-sov-boc's level is not expected, since step 1 put part of that skill on revisions. Every kind is reported. Adoption is the user's.

**Run t182-rel results (29 November 2026; data/runs/logs/t182-rel-*, growth-diag-t182.txt).** Against t177-avail: pooled log +0.0002 [-0.0003, +0.0007]; growth_collapse +0.0017 [-0.0009, +0.0044]; conflict Brier +0.0002 GAIN; the rest within their intervals. growth_collapse's within-origin AUC 0.455 to 0.462, and the economy group's weight is unchanged (0.083). The base-year break is a real error, now fixed, but it is not why growth fails. The weights show why: the economy group already had almost no weight in 1990-2002, before any edition is read (t168-sov-boc 0.389, t177-avail 0.014). By origin year (data/runs/logs/growth-rel-by-year.txt), GDP per head relative to its edition, as published, ranks the global shocks' collapses well: 2007 0.832, 2008 0.818, 2018 0.703, 2019 0.686 (richer economies collapse). It ranks quiet years' collapses the other way: 2013 0.273, 2016 0.225, 2017 0.268 (poorer economies collapse). Revised and as-published values are almost equal, so this is honest signal. One coefficient averages it to about 0.64, which is the wrong sign in half the years.

### Step 2d: signals that change with the world's state (registered 29 November 2026, before any number or run)

Requested by the user ("build step 2d"; "also let's take a look if the same logic applies to other signals").
- **A, the screen (no run):** every year-row input (bnm.political-gauges/year-names, as published) for every kind the political lattice builds (conflict, war, protest, violence, coup, growth, inflation, currency, food, fiscal, sovereign, market crash), against t182-rel's outcomes, December origins 2003-2022. Within-origin AUC is computed separately over **wave origins** (the kind's onset rate among rows at least 1.5 times its mean rate over those origins, as R4 defines waves) and over quiet origins. The direction is set on 1975-2002 over all origins. An input is **regime-dependent** for a kind if its AUC is at least 0.6 in one regime and at most 0.4 in the other. Tool: bnm.leak-attribution regimes.
- **B, the build:** the lattice already multiplies what comes down to a place (the region's and world's states) by the place's exposure, now trade and capital-account openness. GDP per head relative to its edition becomes a third exposure dimension, as published at the origin. For an aggregate place it is the members' mean, as for openness. Its effect then rises and falls with the world's state rather than holding one sign. Every input A flags as regime-dependent in at least one kind becomes an exposure dimension too. The list is fixed from A before the build, and recorded here before the run. Built test-first. **Run t183-exposure** is t182-rel's command on that commit, scored against t182-rel and t168-sov-boc as in A4, with step 2b's growth checks. It succeeds for growth if growth_collapse's within-origin AUC rises above 0.5 without a pooled loss. Every kind is reported. Adoption is the user's.

**Step 2d A results (29 November 2026; data/runs/logs/regimes-step2dA.txt).** Regime-dependent inputs, by the registered rule:
- growth_collapse (waves at the December 2007, 2008, 2018 and 2019 origins): polyarchy (wave 0.763, quiet 0.389), physical integrity (0.736, 0.374), military executive (0.717, 0.381), inflation (0.615, 0.364), social exclusion (0.278, 0.607), assembly (0.237, 0.603). GDP per head, at 0.748 and 0.432, falls just short of the rule but was registered for the build regardless.
- market_crash (waves at 2006-2008): economic exclusion (0.100, 0.630), bottom 50% income share (0.200, 0.648), top 10% income share (0.211, 0.657), physical integrity (0.269, 0.635), GDP per head (0.326, 0.691), rule of law (0.383, 0.647).
- No other kind has a regime-dependent input. Their waves fall on one or two origins, and their inputs keep one sign.
In both kinds the democratic, rule-of-law, high-income economies are hit in global waves and the others in quiet years. **The list fixed for B, recorded before the run:** rel-gdppc, polyarchy, physical-integrity, military-executive, social-exclusion, assembly, inflation, economic-exclusion, rule-of-law, top10, bottom50 (bnm.lattice-political/exposure-inputs). The exposure's width goes from 2 to 13 for every kind the political lattice builds.

**Run t183-exposure results (30 November 2026; data/runs/logs/t183-exposure-*, growth-diag-t183.txt).** Against t182-rel: pooled log -0.0010 [-0.0052, +0.0047]; alert cost dcost -0.0092 [-0.0171, -0.0001] LOSS; coup log -0.0010 [-0.0014, -0.0006]; food Brier -0.0028. growth_collapse: pooled AUC 0.591 to 0.651, but within-origin AUC 0.462 to 0.425, and the December 2007/2008 origins fall from 0.370/0.408 to 0.239/0.318. The exposure group takes 0.466 of growth's year-node weight. The registered success condition fails. Why: the exposure multiplies the inputs by the region's and world's forecast states, which did not anticipate the 2009 or 2020 waves. So the product acts as one more income term, fitted to quiet years. Not adopted. The change is reverted (git revert of 08d35d6), so the code stays as t182-rel's.

### Step 2e: do world gauges mark the waves at the time? (registered 30 November 2026, before any number)

Requested by the user. No run; tool bnm.leak-attribution world. Each world gauge is read as published at each December origin 1980-2022: the VIX level, the Baa spread, the 10-year less 3-month US curve, the IMF all-commodity index's 12-month log change, world credit's 3-year change (bnm.named/world-credit), and the share of countries whose newest first-print GDP per head growth (WDI archives) is negative. Wave origins are those of growth_collapse and market_crash under step 2d A's rule, applied over 1980-2022 to t182-rel's outcomes. For each gauge and kind: the origin-level AUC of the gauge for wave against quiet origins, in the direction set on 1980-2002 and scored on 2003-2022 (too few waves for an interval, so origin counts are reported). The gauge's value at each wave origin is reported too. A gauge marks the waves if its 2003-2022 AUC is at least 0.75. Only such a gauge is worth an interaction with income and integration (a later registered build). If none marks them, those waves were not foreseeable at the time from these gauges.

**Step 2e results (30 November 2026; data/runs/logs/world-step2e.txt).**
- growth_collapse's wave origins over 1980-2022: 1980, 1981, 1989, 2007, 2008, 2018, 2019; four of them in 2003-2022.
  - The VIX marks them by the rule: AUC 0.766, 4 wave against 16 quiet origins. Its log level at the waves: 2007 3.08 (about 22), 2008 3.96 (about 52), 2018 3.22 (about 25), 2019 2.62 (about 14).
  - The US curve scores 0.688, world credit's 3-year change 0.578, commodities' 12-month change 0.484, the Baa spread 0.375, and the share of countries with negative first-print growth 0.234.
- market_crash's waves in 2003-2022 are 2006 and 2007; the US curve marks them (0.833, 2 wave against 18 quiet).
- Read with care. The four growth waves are two events: 2007/2008 (the 2009 recession) and 2018/2019 (2020). The VIX was high in December 2018 for a market sell-off, not for a pandemic, and low in December 2019. Market crashes' two waves are one event. The rule is met on what amounts to one or two events per kind, too few to tell signal from coincidence.

### Step 2f: what ranks growth collapses in quiet years? (registered 30 November 2026, before any number)

The user chose the quiet-year focus. Steps 2b-2e found that the global waves (the December 2007/2008 and 2018/2019 origins) were not foreseeable from data at the time, so honest growth skill has to come from quiet years. No run; tool bnm.leak-attribution quiet, on t182-rel's growth_collapse outcomes. Wave origins are found separately in 1975-2002 and in 2003-2022: an origin whose onset rate is at least 1.5 times the period's mean rate (step 2d A's rule). Every other December origin is quiet. Within-origin AUC, direction set on quiet origins 1975-2002, scored once on quiet origins 2003-2022, with a 90% interval over origin years (2000 draws).
1. **The model's quiet-year skill:** the within-origin AUC of t182-rel's and t168-sov-boc's year country forecasts on quiet origins 2003-2022, and on wave origins for reference.
2. **Inputs:** every year-row input as published (bnm.political-gauges/year-names) and step 2a's honest inputs (first prints, monthly series as published). An input carries quiet-year signal if the lower end of its interval is above 0.5.
3. **A composite chosen without the test years:** the equal-weight sum of within-origin z-scores, each signed by its 1975-2002 direction, over the inputs whose 1975-2002 quiet AUC is at least 0.55 in that direction. A missing value counts as 0 (the origin's mean). Scored as above, and against t182-rel's forecasts on the same rows: the paired difference in quiet AUC with a 90% interval over origin years.

A build is worth registering (step 2g: growth's year node fitted on quiet origins, with these inputs) if the composite's paired difference against t182-rel has its lower end above 0. If not, t182-rel already uses what these inputs know about quiet years, and growth's honest skill is about what it is now.

**Step 2f results (30 November 2026; data/runs/logs/quiet-step2f.txt).** Wave origins: 1978-1981 and 1989 in 1975-2002; 2007, 2008, 2018 and 2019 in 2003-2022.
- The model in quiet origins 2003-2022 ranks collapses below chance: t182-rel 0.393 [0.329, 0.466], t168-sov-boc 0.462 [0.407, 0.532] (2212 rows). In wave origins t182-rel 0.496, t168-sov-boc 0.681. So the growth node is not merely uninformative in quiet years: it ranks the wrong countries first.
- Inputs with quiet-year signal (lower end above 0.5): BIS credit's 3-year change 0.764 [0.645, 0.815] (503 rows), physical integrity (lower is worse) 0.626, military executive 0.619, top 10% income share 0.616, polyarchy (lower) 0.611, the terms of trade over 36 months (falling) 0.609, social exclusion 0.607, assembly (lower) 0.603, neopatrimonialism 0.598, rule of law (lower) 0.593, first-print population growth 0.574. GDP per head relative to its edition scores 0.432 in its 1975-2002 direction: in quiet years poorer countries collapse, against the direction the model learned from the waves.
- The composite of 15 inputs chosen on 1975-2002 scores 0.572 [0.499, 0.659]. Against t182-rel on the same rows: +0.179 [+0.093, +0.270]. By the registered rule, a build is worth registering.
- Disclosed, the rule unchanged: the WDI archive editions begin in April 2002, so first-print growth has one fit origin (December 2002) with one onset (Zimbabwe). Its fit AUC of 0.032 is that one event, not a leak. The composite chose first-print growth over 1 and 3 years on it. Inputs that start late (policy12, credit3, share12) also have thin fit periods. Most of the composite's edge over t182-rel comes from t182-rel being below chance, not from the composite being strong.

### Step 2g: growth's year node learns its cross-country ranking from quiet origins (registered 30 November 2026, before any run)

The user chose to build ("build 2g"). Step 2f found t182-rel ranks quiet-year collapses below chance because its year country node learns one set of coefficients from all origins, and the global waves (rich, democratic economies hit) dominate them.
- **The change (bnm.lattice :quiet-learn):** at a node named in the option, the rows of an origin whose onset share is at least `factor` times the mean share over the origins that node learned from before (at least `min` of them) are learned with weight 0 (augur's row :w, a power on the likelihood): neither the coefficients nor the averaging weights learn from them. Every origin's share joins the running mean, waves included. The rule reads only outcomes already resolved when the node learns, so it is causal. Climatology still counts every row.
- **Where:** growth_collapse's year node at the country level only, factor 1.5 (step 2d A's rule), min 5. Passed as `--kind-set` `"growth_collapse" {:quiet-learn {[:year :country] {:factor 1.5 :min 5}}}`. Nothing else changes.
- **Inputs:** the year row already holds the V-Dem inputs, top 10% income share and GDP per head relative to its edition. Step 2f's credit3, tot36 and first-print population growth are not in the year row and stay out of this run, since adding them changes every kind's year row. Disclosed here as a narrowing of step 2f's "with these inputs".
- **Run t184-quiet:** t182-rel's command on the new commit, with the `--kind-set` entry added. Scored against t182-rel and t168-sov-boc as in A4 (Brier and log with 90% intervals, fold rule, alerts, AUC, scorecard, rank 0), with step 2f's quiet and wave within-origin AUC for growth_collapse.
- **Success for growth:** growth_collapse's quiet-origin within-origin AUC 2003-2022 above 0.5, and no pooled log loss against t182-rel (lower end of the 90% interval above 0 is not required; a pooled interval wholly below 0 is a failure). Only growth_collapse's forecasts should change; any other kind that moves is reported as a defect. Adoption is the user's.

**Run t184-quiet results (30 November 2026; data/runs/logs/t184-quiet-*, quiet-t184.txt, growth-diag-t184.txt; commit 0225305).** Only growth_collapse changed: every other kind is identical to t182-rel to five decimals in every table.
- **The registered condition is met, narrowly.** growth_collapse's quiet-origin within-origin AUC 2003-2022: 0.393 to 0.530 [0.442, 0.613]. Pooled log against t182-rel -0.00201 [-0.00540, +0.00105], not wholly below 0. The quiet AUC's interval still includes 0.5.
- **What it cost.** Wave-origin AUC 0.496 to 0.400; within-origin AUC over all origins 0.462 to 0.443; pooled AUC 0.591 to 0.550. growth_collapse log -0.02615 [-0.06325, +0.01017], Brier -0.00445 [-0.01199, +0.00181]. Log skill against climatology +0.0355 to +0.0093. Alert cost 0.387 to 0.461 (dcost -0.0740 [-0.2661, +0.0472]); the 2018 and 2019 episodes are missed (mean p 0.195 and 0.031).
- **Fold rule (as amended 18 and 20 November): fail.** 2007-2009 log -0.00912 [-0.01561, -0.00244] LOSS; 2003-2006 and 2020-2022 gain. Dominance cannot override: pooled Brier, alert cost and AUC all fall. Against t168-sov-boc: pooled log -0.00662 [-0.01308, -0.00094].
- **Rank 0.** t184-quiet issues about 0.054 in every band of years since the last onset, against realized rates of 0.057-0.140 (t182-rel 0.092-0.098); p/rate 0.45 (t182-rel 0.81). With wave origins at weight 0 the node no longer learns how often collapses happen, so it runs low everywhere. Climatology counted every row (as registered), but the intercept learns the departure from it only from quiet origins, which pulls the level down.
- **Weights.** The year country node's weight moved to the up group (states from the finer scales): 0.597 over 2003-2022 (t182-rel 0.008); economy 0.027.
- Read: learning the cross-country ranking from quiet origins turns the quiet-year ranking from the wrong way round to about chance-plus (0.53), not a strong signal. It also costs the level, since quiet years understate the long-run rate. The ranking and the level are learned together here, so excluding waves from one excludes them from both. Not adopted; the user decides.

### Step 2h: quiet-year ranking with the level from every origin; the last growth tuning run (registered 30 November 2026, before any run)

Requested by the user after a review of t184-quiet: t184 fitted the whole node on quiet origins, so it showed that quiet-only fitting of the whole node is harmful, not that a quiet-only ranking is. This run asks whether the quiet-year ordering can be kept while the probability level comes from all of history.
- **Slopes** (and the node's own intercept) learn from quiet origins, exactly as t184-quiet (`:quiet-learn {[:year :country] {:factor 1.5 :min 5}}`).
- **The level** is anchored on all resolved origins, waves included, with the existing bnm.recalibrate-intercept (adopted for inflation crises, t157-recal): at each December origin from 2003, growth's year country log odds move by one intercept, the MAP fit over the resolved rows of origins 48 to 156 months before (a 10-year window). The ranking within an origin is unchanged, so the quiet and wave within-origin AUCs equal t184-quiet's by construction. Disclosed: the level is that window's, not the whole history's, since this is the mechanism already in the code.
- **The averaging evidence stays quiet-only**, as in t184-quiet: a wave row's weight 0 applies to the averaging too. Separating them needs an augur change (a new release), which this run does not make. So the move of weight to the up group (0.008 to 0.597) remains in this run.
- **Run t185-quiet-level:** t184-quiet's command with `--recalibrate-intercept inflation_crisis,growth_collapse`. Same commit as t184-quiet's code.
- **Judged against t182-rel:** it passes only if all hold: the fold rule as amended 18 and 20 November; growth_collapse's log interval not wholly below 0; growth's alert dcost interval not wholly below 0; growth's p/rate on the scorecard between 0.8 and 1.25. The other 12 kinds must be identical to t182-rel; any change is a defect. Reported with alerts, AUC, scorecard and rank 0, against t168-sov-boc too.
- **Stopping rule.** This is the last growth tuning run on 2003-2022. No later change to the wave threshold, the intercept formula or the weighting rule is scored on these years. If it fails, growth stops and work turns to banking's real-time recognition sources. If it passes, it earns at most a forward shadow (the user's decision), not proof that it generalises.

**Step 2h amended (30 November 2026, before any result).** The user asked for the augur release ("yes make a new augur release"). t185-quiet-level was stopped at "building 13 kinds", before it wrote anything. augur v0.26.0 (325503f) adds a row's `:learn false`: the averaging scores the row for the weights, but no model learns it. `:quiet-learn` now marks a wave origin's rows `:learn false` instead of weight 0 (one behaviour; t184-quiet ran on 0225305 with weight 0). So in t185-quiet-level **the averaging evidence uses all origins, waves included**, while the coefficients (slopes and the node's own intercept) learn from quiet origins only, and the level comes from bnm.recalibrate-intercept as registered. Everything else in step 2h stands: the pass conditions, the identity of the other 12 kinds and the stopping rule. Since the averaging changes too, the quiet and wave within-origin AUCs are no longer equal to t184-quiet's by construction, and they are reported.

**Run t185-quiet-level results (30 November 2026; data/runs/logs/t185-quiet-level-*, quiet-t185.txt, growth-diag-t185.txt; commit b95f419, augur v0.26.0).** The other 12 kinds are identical to t182-rel. **Fail**, by two of the four registered conditions:
- Fold rule (as amended 18 and 20 November): **fail.** 2007-2009 log -0.02683 [-0.04117, -0.01203] and 2020-2022 log -0.00560 [-0.00914, -0.00217] are losses. Dominance cannot override: pooled Brier and alert cost fall.
- growth_collapse's p/rate 0.63, outside 0.8-1.25: **fail.** The recalibration lifted it from t184-quiet's 0.45 but not to t182-rel's 0.81. Rank 0: 0.067-0.097 issued against 0.057-0.140 realized; the band with the most rows (1927) issues 0.072 against 0.140.
- growth_collapse log -0.03273 [-0.10616, +0.03035]: not wholly below 0 (meets). Alert dcost -0.0150 [-0.0459, +0.0000]: the upper end rounds to 0 (at the limit).
- Ranking: quiet-origin within-origin AUC 0.544 [0.448, 0.645] (t184-quiet 0.530, t182-rel 0.393); wave origins 0.299 [0.266, 0.325] (t182-rel 0.496). Pooled AUC 0.641 (t182-rel 0.591), within-origin 0.380. Log skill against climatology +0.0028 (t182-rel +0.0355). The 2007, 2008 and 2019 episodes are missed.
- Weights over 2003-2022: scoring every origin undid t184-quiet's move to the up group; world 0.357, base 0.250, down 0.246, economy 0.045.
- Read: with the averaging scored on every origin and the level recalibrated, the quiet-year ordering holds (0.544), but its interval still includes 0.5, the waves are ranked further the wrong way (0.299), and the level stays low. The quiet-only slopes push the wave years' forecasts toward the poorer countries, so the waves' collapses in richer economies get even less. Under the registered stopping rule, growth tuning on 2003-2022 stops here. t182-rel stays as it is; nothing is adopted. Work turns to banking's real-time recognition sources.

## Banking recognition pilot: Metrick-Schmelzing coverage and timing (registered 30 November 2026, before any number)

The user moved to banking after growth's stopping rule, on a review's advice: a no-model feasibility study first. Step 1c found about 87% of t168-sov-boc's banking skill came from learning crisis outcomes sooner than the catalogue published them. That does not show real-time recognition data would recover it. Trap to avoid: moving a Laeven-Valencia onset's known-at to its first intervention uses final catalogue membership with an earlier date, the same hindsight in another form. Two clean uses only: (1) a separate, contemporaneously observable banking-distress outcome with its own rules and announcement dates, as a shadow target, leaving banking_crisis unchanged; (2) interventions as point-in-time predictors of the existing target (nowcasting, which does not fix the delayed labels).

Data: the Metrick-Schmelzing Banking-Crisis Intervention Database (Yale Program on Financial Stability, "MS database Feb 2024 v2.xlsx", last updated 20 February 2024, Creative Commons, citation required), under data/raw/vintages/metrick-schmelzing/ with a SOURCE.txt. No model and no run. A descriptive report (docs/studies/ms_pilot.py, data/runs/logs/ms-pilot.txt):
1. **Coverage of the current catalogue:** for each banking onset of the catalogue the model learns from (bnm.lattice-banking's, 1970-2019), whether any intervention is recorded in that country within 36 months either side; the first one's announcement date and its precision (day, month, year), its lead or lag on the onset in months, broad-based or ad hoc, and its category. Shares by era (1970-89, 1990-2007, 2008-19), region and income group, and by category.
2. **Interventions outside the catalogue:** M-S's interventions and candidate crises 1970-2019 with no catalogue onset within 36 months: count, by era, region and category.
3. **Negatives:** whether the database can support country-month negatives: the countries and years it covers at all, and whether its absence of an intervention can be read as calm (per its sample-selection rules, Appendix A).
4. **Provenance:** whether each intervention carries a source reference; a stratified sample of 20 (by era and region) listed for a hand check of the announcement date against a contemporary source.
5. **Prospective maintenance:** the database ends in 2019; what a forward extension would need.

**Decision gate, recorded now.** A banking-only shadow run for a real-time distress target is registered only if the pilot shows all of: coverage across eras and income groups, not only 2008 in advanced economies (at least half of the catalogue's onsets matched in each era from 1990 and in each income group with ten or more onsets); announcement dates precise to the month for at least 80% of matched first interventions; a written rule separating distress interventions from routine policy; a stated treatment of candidate crises and non-events; and a feasible forward-maintenance route. Otherwise banking keeps its 18-month catalogue lag and its weak honest skill is reported. The 12-month reading is not restored either way.

**Banking recognition pilot results (30 November 2026; data/runs/logs/ms-pilot.txt, docs/studies/ms_pilot.py).** Data: data/raw/vintages/metrick-schmelzing (workbook and Appendices A-B, SOURCE.txt with sha256). 1,933 of 1,946 interventions parsed; 955 in 1970-2019. The catalogue: 175 banking onsets 1970-2019, dated to the year (data/derived/banking-pilot, dumped from bnm.lattice-banking/catalogue with its editions). Income thirds use Maddison GDP per head at the onset year, since no income-group table is on disk (disclosed).
- **Coverage.** 158 of 175 onsets (90%) have an intervention within 36 months of the onset year: 1970-89 94%, 1990-2007 97%, 2008-19 68%; regions 85-100%; income thirds 88-93%. Two diagnostics added after the first output, disclosed: (a) a placebo, onsets moved 10 years where no onset is near, matches 22% (64 of 289), so the matches are not chance; (b) 30 first matches are coded NO/I, whose literature is the chronologies alone, which reads as a crisis with no intervention identified (the code is not defined in Appendices A-B). Without NO/I rows, 131 of 175 (75%) match: 70%, 80% and 68% by era.
- **Timing.** Month precision of the first matched intervention 53% (66% without NO/I); the rest are year-only or year ranges. Month-dated first interventions fall 0/7/10 months (quartiles) after January of the onset year: mostly within the onset year itself. 51 of 158 first interventions are broad-based (BBEL, BBAM, BBCI, BG); 95 onsets have a broad-based intervention somewhere in the window.
- **Outside the catalogue.** 377 interventions (175 crisis codes) in catalogue countries fall outside every onset's window, 210 of them marked candidate by M-S; 74 are broad-based (59 crisis codes). Spread over eras (110, 123, 144) and regions.
- **Negatives.** Appendix A makes no claim of completeness even within its thresholds, and names gaps (non-English sources, archives, East Asia). Absence of an intervention cannot be read as calm: no country-month negatives.
- **Provenance.** 642 of 644 narrative rows 1970-2019 carry a literature entry. In the 20-row stratified sample, 6 cite contemporary sources (Financial Times of the day, a BaFin annual report, an EC decision, a central-bank statement); most cite later studies (Laeven-Valencia, Reinhart-Rogoff, IMF reports, histories). The date is the intervention's, not necessarily its public announcement (ad hoc support is often secret at first).
- **Maintenance.** The database ends in 2019; no update procedure is published. A forward stream would have to be built from official announcements.

**Gate (as registered): not met.** Coverage meets it in every era from 1990 and every income third. Month precision (53%, 66% without NO/I) fails the 80% condition. Non-events also fail: absence is not calm, and there is no stated way to build negatives. Forward maintenance has no feasible route without building a new announcement stream. No banking shadow run is registered. Banking keeps its 18-month catalogue lag and its weak honest skill; the 12-month reading is not restored. The data stay on disk. A later point-in-time use as predictors (clean use 2, nowcasting) would need the month-dated, contemporaneously sourced subset only, and its own registration.

**Decision (30 November 2026, the user): adopt t182-rel** ("adopt t182-rel"; twenty-eighth note to L1, docs/PHASE-CHANGES.md). The base of record is t182-rel: t177-avail's command (`--known r10-avail`) with GDP per head relative to its edition's median, every input read as published (docs/AVAILABILITY.md). t177-avail, of which t182-rel is a neutral fix, kept about 88% of t168-sov-boc's pooled log skill against climatology; the rest was the leaks the availability layer removed. Growth's quiet-year options (t184-quiet, t185-quiet-level) and the banking recognition pilot are not part of it.

**Shadows dropped (30 November 2026, the user: "let's drop all shadows").** None of the reported shadows registered for 2027-Q1 joins it: not R1's stack at conflict and war onsets, not the reference logit at conflict onsets (bnm-7yg.8.8), not t176-pit (made redundant by t182-rel, which reads every input as published). The 2027-Q1 issue is the base alone. bnm.ledger's shadow commands are removed; the stack and reference logit stay on record here with their scores on t162.

## Streamlining the model (registered 30 November 2026, before any change)

The user: "streamline the model"; "go all rounds". Code that serves only options the base of record never uses is removed in four rounds (world-model experiments and the links model; outcome and scale variants; banking and theory variants; lattice settings no flag reaches and the base never sets). Kept: the base's path, the operational flags (--kinds, --smoke, --end, --trace-groups) and the audit switches (--year-delay, --lead-delay, --backcast exclude). Every removed flag joins bnm.world-run's refusal list, so an old command fails rather than running differently; no registered issue's command uses one (checked). Rule: after the last round, t182-rel's command on the new code reproduces data/runs/t182-rel byte for byte on all 13 kinds, and the full suite passes; bnm.ledger/base-code then moves to that commit. Nothing about the model's forecasts may change; a difference is a bug to fix, not to accept.

**Streamlining result (30 November 2026; rounds 8c41c70, 6c97076, ea8b5df, bd8674e).** 66 files, 7921 lines removed and 455 added; tools/bnm/world_run.clj 1894 to 769 lines, src/bnm/lattice.clj 2472 to 2028. The full suite passed after every round (last: 1607 tests, 0 failures). Every removed flag is refused as withdrawn (bnm.world-run/streamlined), `--without-relations` must be true, and a spec naming a removed lattice key is refused at start (bnm.lattice/withdrawn-keys). **The rule is met:** t182-rel's command on bd8674e reproduces data/runs/t182-rel byte for byte on all 13 kinds and reads the same 67 inputs with the same SHA-256s (data/runs/logs/t182-repro-streamlined.txt). bnm.ledger/base-code moves from 2fffe8b to bd8674e.

**augur v0.27.0 (2 December 2026).** The user asked to review and merge augur PR #2 (numerical fixes, EDN vector state, `:max-keys` for calibration tables). An independent review found seven issues in the PR (a `prob-greater` regression at small shapes among them); all were fixed on the PR test-first before the merge. bnm adapted: `bnm.calibrate/probability` names `:max-keys 12` (4 escalation channels by 3 strata, tested), and three places that read model state as arrays read vectors. t182-rel's command against the merged code reproduces data/runs/t182-rel byte for byte on all 13 kinds, reading the same 67 inputs (no retraining); full suite 1608 tests, 0 failures. bnm.ledger/base-code moves from bd8674e to 4e3f0be.

## NMC 7.0 read at live origins (registered 2 December 2026, before any change)

A review found NMC 7.0 (June 2026, through 2022; data/raw/vintages/cow-nmc/7.0) on disk but never read. `bnm.known/with-current` drops every stored edition published at or after the on-disk file's month, so with NMC 6.0 on disk (July 2021) the newer 7.0 edition is removed; releases.tsv still marks 7.0 not held, and two tests pin the stale 2016 reading. A January 2027 year row reads NMC through 2016.

Fix, test-first: `with-current` drops only a stored edition of the on-disk file's own month (the same edition twice) and keeps newer ones; releases.tsv marks 7.0 held; the edition-consistency test refuses a release whose vintage folder is on disk while `held` says n; an integration test reads a post-June-2026 origin's year row through 2022 from 7.0.

Rule: no origin before June 2026 can change, so t182-rel's command on the fixed code must reproduce data/runs/t182-rel byte for byte on all 13 kinds (a difference is a bug). Impact on the forward issue: 2026-Q4-r4 is not edited. Its December 2026 year-row inputs are recomputed on the fixed code and compared row by row with the issued forecasts; if any issued row changes, a corrected issue goes through the ledger's normal process with the user's word, and r4 stays on record as issued.

**Amendment (2 December 2026, before any run).** Two more year limits were found while planning the 2027-Q1 refresh and fixed test-first in 272dcdb: bnm.onsets recorded rows from slow observations through 2026 only (`--to`, default 2026, so every command on record reproduces), and the growth catalogue's per-head levels chained WDI growth only to 2025. The t182-rel reproduction above runs once, on 272dcdb, covering all three fixes; a run started on ea49215 was stopped unread.

## Data refresh for the 2027-Q1 issue (registered 2 December 2026, before any download)

The user asked for the January refresh now, approved the downloads (FORCE refetch of the moving sources in scripts/fetch-slow.sh: fred, worldbank, bis, oecd, imf, owid, jodi, faostat, nyfed, epu, shocks, climate, openalex, market; about 410 MB), chose to rerun r10-avail, and asked for newer editions of pinned sources to be listed for a separate yes. Pinned editions (PWT 11.0, JST R6, Reinhart-Rogoff 2016, Chinn-Ito 2023, UCDP 25.1, ESRB 2022, V-Dem v16, EM-DAT October 2026, GMD 2026-09) stay unless the user approves a newer one. Sources outside that list (the fast layer's Pink Sheet, BIS exchange rates, OECD yields and PortWatch; the buffers episodes.py reads) need their own approval.

Order, one world run at a time:
1. The t182-rel reproduction on 272dcdb; bnm.ledger/base-code moves only if all 13 kinds are byte-identical. Then the 2026-Q4-r4 impact check (above).
2. Backup of data/raw/slow, data/slow, data/derived, data/fast and data/runs/r10-avail to data/backup/pre-refresh-2026-12-02 (2026-Q4-r4's inputs are also archived in data/ledger-inputs).
3. Fetch, then rebuild in order: scripts/slow-normalize.py, the fast layer's build (if approved), global-monthly, rer-annual, onset-history, episodes, lattice-data, banking-series. Report which of bnm.ledger/inputs changed by hash, and add releases.tsv rows for any new edition.
4. Onset rows: bnm.onsets `--to 2027` with no `--rows`, named onsets-4, on the refreshed series.
5. r10-avail rerun: r7-at-fx's command kind by kind in r7's order with `--rows onsets-4 --threads 3`, into data/runs/r10-avail after the November run moves to data/runs/r10-avail-2026-11. Its README records the command and commit.
6. Checks: the full suite; one check run (refresh-check), the ledger's command to month 24326 (March 2027) on the refreshed inputs, confirming it completes and that every known-run kind has rows at q 8108. Nothing is scored or adopted; no issue is made before 1 February 2027.

Data fetched on 2 December miss December and January releases (FRED's December months, WDI's December update, the BIS's December release), so steps 2-6 are repeated in late January before the issue.

**Refresh amendment (2 December 2026, before any download).** Edition check: UCDP/PRIO ACD 26.1 (1946-2025, June 2026) is the only newer edition of a pinned source; Cline coups 2.2.2, Chinn-Ito 2023 (AREAER 2024), V-Dem v16, PWT 11.0 and JST R6 are the latest, and GMD's planned 2026_12 is checked again in January. The user adopted 26.1: data/raw/vintages/ucdp-acd/261's zip becomes data/raw/slow/ucdp/acd.zip (no download) and scripts/fetch-slow.sh's UCDP URL moves to 261. The user also approved the fast layer's sources (Pink Sheet monthly, BIS WS_XRU, FRED IRLTLT01 yields, IMF PortWatch; about 13 MB), each fetched into a new dated directory with a SOURCE.txt, checked, then put in place of data/raw/fast-* (the old ones to the backup); data/fast/series.tsv is rebuilt with scripts/fast-data.py build before global-monthly.

**NMC 7.0 result (2 December 2026).** t182-rel's command on 272dcdb (the NMC 7.0 fix and the two year limits) reproduces data/runs/t182-rel byte for byte on all 13 kinds, reading the same 67 inputs with the same SHA-256s as bnm.ledger/base-inputs (data/runs/logs/t182-repro-272dcdb.txt, t182-repro-272dcdb-inputs.edn). **The rule is met;** bnm.ledger/base-code moves from 4e3f0be to 272dcdb. The 2026-Q4-r4 impact check runs next.

**2026-Q4-r4 impact (2 December 2026; data/runs/logs/nmc-impact-forecasts.tsv).** 2026-Q4-r4's rows rebuilt on 272dcdb from r4's own inputs (hashes equal to its manifest): the same 8,330 keys; every quarter-lead, quarter-w2 and half-decade row is unchanged, and 2,202 of the year rows differ (12 kinds; banking none), 209 by more than 0.01. The year row read NMC through 2016 at r4's December origin; with 7.0 it reads through 2022. Largest moves: war onset ETH 0.318 to 0.447, violence surge IRQ 0.460 to 0.335, conflict onset ETH 0.493 to 0.372, fiscal consolidation s/eastern-asia 0.329 to 0.445, food price shock LBN 0.418 to 0.310. r4's issued year rows carry the bug. r4 is not edited; a corrected 2026-Q4 issue is the user's decision, and would have to be made before the refresh changes the inputs.

**2026-Q4-r5 made (2 December 2026; thirty-second note to L1).** The user chose to issue r5. It reran r4 at 5dfb69c byte for byte, read 0 changed inputs, and its 8,330 rows equal the impact rebuild exactly. r5 is primary for 2026-Q4, r4 reported. The data refresh (below) may now proceed.

**Refresh amendment 2 (2 December 2026, after the fetches, before any rebuild or hash report).** The user made continuous feeding a design principle (docs/PRINCIPLES.md 14) and asked for the feeds to be tracked: docs/FEEDS.md lists every source, its cadence and the ledger inputs it reaches, and scripts/check-feeds.py fails when a ledger input or fetch group has no feed. Writing it found that the refresh script (now scripts/refresh-data.sh) left out three rebuilds step 3 registers (episodes, lattice-data, banking-series); they are added. episodes.py writes into resources/bnm/episodes by default, a path bnm.ledger/base-code-check pins, so it writes to data/derived/episodes-refresh-2026-12 instead and resources/ is not touched. Added beyond the registration: scripts/political-long.py, since it reads data/slow/events.tsv, which UCDP 26.1 changes, and its outputs (political-long.csv, political-states.csv) are ledger inputs. The hash report compares against 2026-Q4-r5 (inputs equal to r4's). Not done, listed as gaps in docs/FEEDS.md: GDELT (its six series stop at the 16 October fetch; a download needs the user's yes), the banking-series raw files, WDI first publications, CRU TS past 2022.

**Refresh: fetch and rebuild result (2 December 2026; data/runs/logs/refresh-2026-12-{fetch-slow,normalize,derive,hashes}.txt).** Every fetch succeeded but multpl.com's CAPE page (refused; October copy kept, read by no pipeline script). The fast build needed openpyxl (now run through uv); every fast series ends at 2026-10 (PortWatch's November is short of days, the BIS has no November monthly FX yet). 9 of the 67 ledger inputs changed against 2026-Q4-r5: data/slow/{series,events,coverage,variables}.tsv, data/fast/series.tsv, global-monthly, onset-history, econ-events, econ-coverage. The lattice, political, fiscal, JST, sovereign and vintage inputs are byte-identical. variables.tsv gains finance/dsr_households_fed (FRED TDSP, split out at 7c3d4c1 on 13 November and first written now); no model names it, and USA's finance/dsr_private is unchanged. No new edition of a releases.tsv source, so no row is added. Onset rows (step 4): one bnm.onsets run with `--name onsets-4 --to 2027`, the six known kinds and `--models history` only, since the rows are shared by every kind and model and only rows.tsv is used.

**Refresh amendment 3 (2 December 2026, the user's yes, before the download).** GDELT is added to the refresh (docs/FEEDS.md gap 1): new daily files from data.gdeltproject.org (about 49, 300 MB) into data/raw/gdelt, then bnm.ingest (new files only), bnm.bins (the whole weekly file), scripts/politics-monthly.py, and normalize, derive and the hash report again (scripts/refresh-data.sh gdelt; data/bins/gdelt.tsv is backed up first). onsets-4, started before the yes, was stopped before it wrote rows and is rerun on the new series; nothing from it was read. December's two days enter as a share of the month's total, as October's two weeks did in the October fetch.

**Refresh with GDELT: result (2 December 2026; data/runs/logs/refresh-2026-12-{gdelt,normalize-2,derive-2,hashes-2}.txt).** 48 new GDELT days (15 October to 1 December), all present and valid; the first pass stopped when an index entry failed to download (the fetch now checks for missing days instead), and normalize's first rerun lost derive and hashes because the script was edited while running (derive and hashes then ran from a frozen copy; normalize's output was complete). The politics table now ends at 2026-11 (weekly bins are dated by their midpoint, so no partial December). Same 9 inputs changed as before GDELT. One more event: a mechanical protest surge, France, October 2026 (politics/protest at 1.21 per 1000, over three times its 36-month mean), which October's two weeks in the October fetch did not reach. onsets-4 now runs on these series.

## Three literature trials: L1 volatility paradox, L2 boom zones, L3 near misses (registered 2 December 2026, before any number)

The user asked for all three after the review in docs/LIT-NEXT-STEPS.md ("Review, 2 December 2026"). They are development results (principle 13). No claim is made from them, and adopting any is the user's decision. They run after the refresh's runs, one at a time.

**Shared frame.**
- Rows: the year-scale country rows of t182-rel, the base of record (data/runs/t182-rel/<kind>/forecasts.tsv), with December origins.
- Label: the base's year-scale window, as `bnm.ledger score --scale year` scores it.
- Offset: the base's issued log odds.
- Model: each candidate is a logit with that offset, plus an intercept, plus its input, against the offset plus an intercept alone. Inputs are standardized on training rows only; a missing input reads 0, with a missing indicator.
- Scoring: bnm.dev-folds. Rolling origin over test years 1990-2022, a gap of at least the label window, episode-grouped. The gain is the mean log score per row, candidate against intercept, with a 90% interval from a year-block bootstrap (2,000 draws, seed 1).
- Placebo: the input taken from the next country in ISO order in the same year. A pass needs the gain's lower end above 0, the coefficient in its stated sign, and the placebo's gain below the candidate's.
- Also reported: the alert table at p ≥ 0.2 (catches, misses and the calm-year false-alarm rate), the naive-fold drop, and the last-20% holdout.
- Inputs are read as published: monthly series at their slow-table known dates; the catalogues as the base reads them.

**L1. The volatility paradox in equity returns** (Danielsson, Valenzuela & Zer 2018, as built there).
- σ_y: the standard deviation of monthly real log returns from July y-1 to June y, times √12, with at least 10 months.
  - Nominal: OECD markets/share_prices (data/slow).
  - Deflator: monthly CPI, BIS WS_LONG_CPI as in the slow table, with FRED CPIAUCSL for the US.
  - Returns winsorized at the 0.5% and 99.5% points of each country's returns to date (theirs used the full sample).
- τ_y: an HP filter (λ 5,000) on σ through year y only, refit at every y, after at least 10 years of σ.
- Inputs: x_low is the mean of min(σ - τ, 0) over the 5 years to y, the June before the origin. x_high is the mean of max(σ - τ, 0) over the 2 years to y.
- Primary: banking crises, x_low, sign negative (calmer than trend, more risk).
- Secondary, each reported:
  - market crashes, x_low (-) and x_high (+), Holm over the two;
  - currency crises, x_low, as a negative control (the paper finds nothing; a "pass" there argues for chance);
  - banking with x_low entered beside the credit gap.
- Coverage: countries with OECD share prices (47); every other row reads missing.

**L2. Credit-and-price boom zones** (Greenwood, Hanson, Shleifer & Sørensen 2020/2022).
- Business zone: the 3-year change in finance/corporate_credit_gdp (BIS, points) above the 80th percentile, and the 3-year real log change in share prices above the 66.7th.
- Household zone: finance/household_credit_gdp and finance/real_house_prices (BIS) at the same cutoffs.
- Cutoffs: pooled over every country-year known at the origin, from at least 20 years of data. No full-sample quantiles.
- Inputs:
  - Z_bus and Z_hh, 0/1;
  - G, the share of countries with data that are in either zone, known at the origin. It is global and every country reads it.
- Primary: banking crises, Z_bus, sign +.
- Secondary, Holm over three: Z_hh (+), G (+), Z_bus × Z_hh (+).
- G's placebo shifts it 10 years in time instead of across countries.
- For comparison with the paper: crisis rates within 1, 2 and 3 years in each zone cell. These are descriptive only.
- T3 (October 2026) tested a continuous credit gap × house-growth product and failed. L2 is a different construction, registered as new, and the overlap is disclosed.

**L3. Near misses as training signal** (Romer & Romer 2017; BPEA 2019).
- Rows: banking crises, restricted to the 30 countries of the BPEA 2019 measure, with origins whose label window ends by 2017:2.
- Romer's peak distress inside a row's window:
  - ≥ 7: crisis;
  - 4-6: a near miss;
  - 0-3: calm. 1-3 is the measure's "risk flagged" band, too weak to count; this is fixed now.
- Inputs: a fixed set, the same for both models: finance/credit_gap, finance/dsr_private, the 3-year real house-price change, and L1's x_low.
- Model A is the binary logit on the base's banking label with the offset. Model B is the same logit fitted on y* = max(label, 0.5 × near-miss), a fractional-label quasi-likelihood logit with the weight fixed at 0.5. Both are scored on the binary label only.
- Primary: B against A, gain per row in the shared frame. Holm is not needed (one test).
- Secondary: the same with the near miss defined live, a 20% real drawdown in share prices inside the window with no banking onset. Unlike Romer, which ends in 2017 with no forward feed, that definition is computable going forward (principle 14). A pass on Romer alone cannot enter production without a live proxy.
- Disclosed: Romer's series was first public in 2017-10 and 2019. A development result reads it as a backcast, as the base does under `--backcast allow`.

Each trial writes data/runs/lit-<L1|L2|L3>/ with its command, commit and result, and gets a TRIALS.md row. Results are recorded here as they fall, losses included.

**Amendment to L1 (2 December 2026, building the tool, before any number).**
- Deflator: the slow table holds BIS consumer prices only as year-on-year inflation, not as a monthly index. A month's real return is therefore the change in log share price less log(1 + π_yoy/100)/12. That spreads the year's inflation evenly over its months, so it barely moves a monthly standard deviation. The registration said a monthly CPI.
- Warm-up: rows at exactly 0.5 are left out as the base's warm-up prior.
- Missing data: a 5-year mean of the low part needs at least 3 of its 5 years, and the 2-year high part at least 1.

Tool: docs/studies/lit_trials.py, with tests in docs/studies/lit_trials_test.py. It sits under docs/studies so that no code path the ledger pins changes.

**Amendment 2 to L1-L3 (2 December 2026, after a code review, before any run of record).**
- The logit was unstable: unclipped exp, a 1e-6 ridge and undamped Newton steps.
- A reviewer ran the drivers on t182-rel. They saw an L2 interaction coefficient of -1.9e7 and an L3 live-drawdown gain of -14.19, both numerical artefacts. Those are the only trial numbers seen, and neither is a result.
- The fit is now a penalized logit: a N(0, 1) prior on each standardized slope, the intercept free, Newton steps halved until the penalized likelihood rises, and a clipped expit. The same fit serves every arm and its placebo.

**r10-avail rerun result (2 December 2026).**
- Commit 86f9d01, on onsets-4, kind by kind. preds.tsv has 5,509,571 rows, sha256 30bce8c7…3fd3 (data/runs/r10-avail/README.txt). Every kind has rows to q 8111, so 2027-Q1 (q 8108) is covered.
- Against the November run (r10-avail-2026-11, commit ff3eaea):
  - 5,287,439 of its 5,291,711 rows are still there. The other 4,272 are conflict rows: 2025 quarters of 11 countries whose conflicts UCDP 26.1 adds, plus ALA 2000 and YEM 2008-2026 as 26.1 revises them. A country in conflict is not at risk of an onset.
  - On the shared rows, p differs on most of them, but by little: per model, the median |Δp| is at most 3e-5 and the 99th percentile at most 0.0075. 68,568 outcomes change. The causes are the refreshed data and the code changes since ff3eaea.
  - The largest change is war_onset w2 for Venezuela, 2019-2020: the `named` model goes from about 1e-32 to 1.0. The named models saturate on about 110 rows in both runs (p below 1e-6 or above 1 - 1e-6). This is noted as a separate issue; it is not new.

## Review fixes: banking onsets as their editions listed them, the exclude masks, and V-Dem before v10 (registered 2 December 2026, before any code or number)

A code review of PR #4 (bead bnm-c8i) found three faults in the base's code paths.

1. **Banking onsets leak past their editions (base).** `known-onsets` reads the onsets the catalogue's editions had listed by the origin (`with-editions`). Four other readers take the final catalogue at a fixed lag instead: the tension resets, the aftermath kernels, the benchmarks' `last-12?` and `ten-years?`, and `long-run-share`. Example: Azerbaijan's 2015 onset is first listed in the 2026 Laeven-Valencia edition, but at a 2017 origin these readers already count it. This applies under the default `--backcast allow`, so t182-rel and every issue made on it read it.
2. **Half-decade banking skips the exclude mask.** Its JST-derived gauges are read before JST's first public release (October 2016) under `--backcast exclude`. The base, which allows backcasts, is not affected.
3. **V-Dem before v10 under exclude.** The code reads nothing before v10 (March 2020). docs/AVAILABILITY.md says the current file is read from its first public release (January 2016). The base is not affected: it reads the file throughout.

**Fixes (test-first).**
- 1: the four readers go through the edition-aware onsets. Tension resets happen when an onset becomes known by its editions. A test with a late-listed onset covers all four.
- 2: the half-decade vector gets its own names and source map, and is masked like the year vector.
- 3: a world-run option `--vdem-before-v10 nothing|file`. The default `nothing` keeps the present code. `file` reads the current file from its first public month, as the document says.

**Runs, one at a time, after r10-avail finishes. Every run is on the refreshed inputs to 24311 with the base's flags.**
- **refresh-check:** already registered above. It runs on the code before these fixes (commit 9471246), from a separate worktree.
- **t186-leakfix:** the base's command on the fixed code. Scored against refresh-check with bnm.world-score: same inputs, so the difference is fix 1 alone. Reported: pooled and per-kind Brier and log with 90% intervals, and the alert table at p ≥ 0.2. A loss is expected and is no reason to keep the leak. Adoption as base of record is the user's. If it is adopted, base-code moves and the 2027-Q1 issue goes out on t186. r5 stays as issued, with a dated correction note.
- **t187-x-vnone and t188-x-vfile:** t186-leakfix's command with `--backcast exclude`, and `--vdem-before-v10` set to `nothing` or `file` respectively. Score t188 against t187 with bnm.world-score, origins 2003-2022. Only origins from January 2016 to February 2020 can differ.
  - **Decision rule (V-Dem):** `file` wins if the pooled log gain's 90% interval is above 0. `nothing` wins if it is below 0. Otherwise neither is shown better. In that case, or if `nothing` wins, the code keeps `nothing` and AVAILABILITY.md is corrected. If `file` wins, the default becomes `file` and the document stands.
  - Also reported: the five political kinds that read V-Dem (conflict, war, protest, violence, coup), and the 2016-2020 origins on their own.
  - Caveat, fixed now: under `file`, origins from 2016 read the v16 file's values, which include revisions made after 2016. A gain may partly reflect those revisions rather than the earlier release's information, and the result is read with that in mind.

**Results (2 December 2026).** The four runs finished between 18:15 and 21:19. refresh-check ran on 2d5ea9d, which has the same code paths as 9471246. The other three ran on leak-fixes at 2eca97d. One deviation from the registration: refresh-check ran to month 24326, as its own registration says, not 24311. The scores cover origins 2003-2022, which both end months include.

- **refresh-check.** It completed, and every known-run kind has rows at q 8108 (r10-avail: 8,856 to 8,928 rows per kind).
- **t186-leakfix against refresh-check (fix 1).** Pooled Brier -0.00000 [-0.00000 +0.00000], log +0.00000 [-0.00000 +0.00000]. Only banking and growth collapse forecasts move. At 2003-2022 origins the largest change is 5.2e-4 at banking's year node (mean 8.8e-6) and 8.7e-3 at its half-decade node. Every kind's score is unchanged to five decimals, except growth collapse: log +0.00001 [-0.00002 +0.00004], alert cost -0.0003 [-0.0015 +0.0000]. The alert table is otherwise identical: 20 episodes, 7 caught, the same 7. The leak was real but did not change the scores. Adopting t186 as base of record is the user's decision.
- **t188-x-vfile against t187-x-vnone (V-Dem before v10).**
  - Pooled over 2003-2022: Brier +0.00020 [-0.00013 +0.00063], log +0.00113 [-0.00031 +0.00312]. The interval crosses 0, so neither option is shown better. By the rule, the code keeps `nothing` and docs/AVAILABILITY.md is corrected.
  - The five political kinds, log: conflict +0.00029 [-0.00314 +0.00375]; war -0.00076 [-0.00465 +0.00270]; protest, violence and coup within ±0.0017, every interval crossing 0. The largest moves are in economic kinds, which read the political gauges: growth collapse log +0.01568 [-0.00139 +0.03806] and food -0.00330 [-0.01312 +0.00524].
  - Origins 2016-2020 only: pooled Brier +0.00119 [+0.00007 +0.00240] (a gain), log +0.00494 [-0.00011 +0.01050]. Growth collapse log +0.0621 [-0.0070 +0.1297]. This subset is reported only and does not decide.
  - Second deviation: the registration said only origins from January 2016 to February 2020 could differ. Forecasts in fact differ from 2017 through 2025, in every kind except banking. The likely cause is the online learning carrying the changed reads into later origins (not checked). They also do not differ in 2016.
  - Caveat, as registered: under `file` the 2016-2019 reads are v16 values, revised after the fact. Any gain is partly those revisions.

**Decision (2 December 2026, the user): adopt t186-leakfix** ("I think we should adopt t186"; thirty-third note to L1, docs/PHASE-CHANGES.md). It becomes the base of record after the watch-list fix merges and t186 reproduces byte for byte on the merged code. The 2027-Q1 issue goes out on it. 2026-Q4-r5 gets a dated correction note.

**Second review (2 December 2026, after the results).** A review of fdee2f6 confirmed the saturation fix, the t186 and V-Dem figures, and both deviations. It found three more faults, each fixed test-first:
- **The watch list, the ledger's benchmarks and the shock trial still read final banking onsets.** Their persistence, climatology and hard rows took the final catalogue. Example: Azerbaijan at a 2017 origin got persistence -2.0 where the editions give -22.0. t186 fixed the forecast's readers, not these three, so "every reader" was too broad (TRIALS.md corrected). Fix ea89bbd (branch wl-editions, from leak-fixes): one `wl/origin-history` that reads `lb/onsets-at`, used by all three, and the late-listed-onset test extended to them. Forecasts do not change, since none of the three feeds a world run. The ledger's pers/wclim columns and the watch list's rankings and hard rows do. The reviewer's advice is to fix this before adopting t186. The branch merges into leak-fixes once r10-avail-clip, which reads that worktree, finishes.
- **The slow refresh passed when a fetch group exited non-zero for a reason other than a failed download.** Example: a conversion failure, with every group exiting 1, gave exit 0. The phase now records each group's exit status and fails, naming the group (scripts/refresh-test.sh: 15 checks).
- **lit_trials' objective clipped the log odds at ±35, but its gradient did not.** `penalized_ll` now uses the unclipped log odds (np.logaddexp is stable), and a test checks the objective against a numerical gradient at extreme offsets. L1-L3 have not been run, so no result changes.

## The named onset models saturate (bnm-uoc; registered 2 December 2026, before diagnosis or code)

The r10-avail rerun shows about 110 rows per `named` model with p below 1e-6 or above 1 - 1e-6, in both the November and December runs. One example is war_onset w2 for Venezuela, 2019-2020: about 1e-32 in November, 1.0 in December, with no onset. bnm.onsets fits on raw inputs and predicts each test row with beta · x on that row's raw inputs, so an input far outside the training rows' range drives the log odds without bound. The user chose to fix this after the four review runs.

1. **Diagnose first (no run).** For the saturated rows, list the inputs that lie outside the fold's training range and how far outside. If the cause is not out-of-range inputs, stop and report before any fix.
2. **Fix (test-first), if the cause is confirmed.** Each test row's inputs are clipped to the range of that fold's training rows before predicting. Every model that predicts with a fitted logit (named, named+mix, the at- variants and their placebo) uses the same rule. Tests: a training range, then a test row far outside it, gives p within the range the training rows reach, and a test row inside the range is unchanged.
3. **Rerun r10-avail** on the fix, kind by kind, then the four review runs again on that known run. Results replace those of the runs made on the unclipped known run, which are reported as well.
4. **Read.** Saturated rows before and after, and each kind's pooled log score of the named models against the unclipped run over the same rows (90% year-block interval). A loss is reported, but it is no reason to keep forecasts of 1e-32. Adoption is the user's.

**Adoption rule for t186-clip (the user, 2 December 2026: "if the result improve let's adopt, if not let's figure out why"; written before any result).** t186-clip is t186-leakfix's command with `--known r10-avail-clip`. It is scored against t186-leakfix with bnm.world-score, origins 2003-2022. "Improves" means both of these:
1. the pooled log difference is above 0;
2. no kind's log interval lies wholly below 0.

Then it is adopted: base-code stays, `bnm.ledger/known` becomes r10-avail-clip, and the base becomes t186-clip after a byte-for-byte check. Otherwise it is not adopted, and the cause is diagnosed before anything else changes: which kinds and rows lose, against which known-run model's changed forecasts. Reported either way: the step 4 reading (saturated rows; each kind's named-model log score, clipped against unclipped) and the alert table at p >= 0.2.

**Diagnosis (2 December 2026).** war_onset and conflict_onset were recomputed in the REPL with the named model only (data/runs/uoc-diag, not a registered run), recording every forecast below 1e-6 or above 1 - 1e-6 with its inputs and its fold's training range.
- All 155 such forecasts have the same cause: war 64, conflict 91, from Venezuela (150) and Zimbabwe (5), 2018-2021. In each one the first named input, food inflation, is outside the training range, by 2 to 606 times the range's width. For example, Venezuela's 2019 value is 144,000 against a training maximum of 551. That input's term is more than half of the log odds in every case. The cause is confirmed.

**Fix and amendment.** The fix is fdee2f6 on leak-fixes. `train-range` and `clip-to` clip each input on its own to the training rows' range, in run-model and run-mt; the prior selection scores those same forecasts. Amendment to step 2's test: with one input, a clipped row's p lies within the training rows' p, and the test checks this. With several inputs, a corner of the box can lie beyond every training row, so the test checks only that each input is clipped on its own.

**Preview, not the registered reading.** war_onset's named model, recomputed with the fix over the same rows, has 0 saturated rows, against 22 among resolved rows unclipped. Mean log: w1 -0.04452 to -0.04448, lead -0.03474 to -0.03453, w2 -0.16228 to -0.03974. Steps 3 and 4 (r10-avail, then the four review runs) are still to run.

**r10-avail-clip made (3 December 2026; data/runs/logs/r10-avail-clip.txt).** r10-avail's command on fdee2f6, kind by kind; 5,509,571 rows, as many as r10-avail; preds.tsv sha256 ccee2d5c...6e28. Forecasts at p >= 0.999, unclipped to clipped: war_onset named 7 to 0, named+mix 7 to 0; violence_surge named 25 to 7, named+mix 21 to 4; coup named 21 to 8, named+mix 18 to 6, mlpool 13 to 6, stack 11 to 5. Every one left is Venezuela in the w1 rows of one year, none an onset: clipping each input to its range bounds no corner of the box, as the amendment above says. Reported, not changed.

**Reproduction check for t186-leakfix (registered 3 December 2026, before running).** leak-fixes now has the watch-list fix merged (fast-forward to ea89bbd). t186-leakfix's command (the base's command, `--known r10-avail`) runs at ea89bbd into data/runs/t186-repro. It passes if every kind's forecasts.tsv equals t186-leakfix's byte for byte. ea89bbd changes only the watch list, ledger benchmarks and shock trial, and fdee2f6 only the known-run builder, so no forecast should move. If it passes, bnm.ledger/base becomes t186-leakfix and base-code ea89bbd. If it fails, nothing moves and the differing kinds and rows are diagnosed. Then the four clip runs (data/runs/review-fixes-clip/run.sh) run, one at a time after it.

**Results (3 December 2026; data/runs/logs/repro-and-clip.txt, clip-scores.txt, clip-step4.txt).**
- t186-repro, t186-leakfix's command at ea89bbd, equals t186-leakfix byte for byte on all 13 kinds. The check passes.
- t186-clip against t186-leakfix, origins 2003-2022: pooled log +0.00013 [-0.00008 +0.00049], Brier +0.00004 [-0.00002 +0.00016]. Only the six known-run kinds move. Coup gains: log +0.00028 [+0.00002 +0.00077]. Violence +0.00122 [-0.00062 +0.00522], war +0.00046 [-0.00022 +0.00162], banking +0.00028 [-0.00001 +0.00061]. Conflict onsets lose -0.00050 [-0.00115 +0.00003]: the interval reaches just above 0, so it is not wholly below. Alerts: the same 20 episodes, 7 caught; pooled cost -0.0001 [-0.0011 +0.0007].
- **The adoption rule for t186-clip is met** (pooled above 0; no kind's interval wholly below 0, conflict's only narrowly so).
- Step 4, the named model in the known run, clipped minus unclipped log score over all resolved rows (90% year-block interval): banking +0.00004 [-0.00019 +0.00031], conflict +0.00022 [+0.00006 +0.00042], coup +0.00467 [+0.00003 +0.01338], protest +0.00012 [+0.00004 +0.00019], violence +0.00780 [+0.00038 +0.01968], war +0.00295 [+0.00004 +0.00802]. Clipping helps the named model in five kinds, banking neutral; conflict's small loss in the world comes after pooling, not from the named model.
- t188-clip against t187-clip: pooled log +0.00113 [-0.00032 +0.00314], as on the unclipped run; `nothing` stays.
- refresh-check-clip completes to month 24326.

**Byte-for-byte check for the new base (registered 3 December 2026, before running).** At ea89bbd, t186-clip's command (bnm.ledger/command with `--known r10-avail-clip`) runs into data/runs/t186-clip-repro through bnm.ledger/recording, with kinds/catalogues, as an issue runs it. It passes if every kind's forecasts.tsv equals t186-clip's byte for byte and every file read is in bnm.ledger/inputs with r10-avail swapped for r10-avail-clip (the files read and their SHA-256s go to data/runs/logs/t186-clip-repro-inputs.edn). If it passes: base t186-clip, known r10-avail-clip, base-files t186-clip's, base-inputs the recorded hashes, base-code ea89bbd. t186-leakfix, which passed its own check, is never the base on its own. If it fails, nothing moves.

**r5 leak impact (registered 3 December 2026, before running; the user: "measure r5").** 2026-Q4-r5's rows are rebuilt on the leak-fixed code (aff4815, model code ea89bbd) from r5's own archive (data/ledger-inputs/2026-Q4-r5, every read served from it as bnm.ledger/reproduce does) with r5's command, `--known r10-avail` as r5 read, `--end 24323`, then bnm.ledger/build-rows at r5's issue month. Compared row by row with registered/ledger/2026-Q4-r5/forecasts.tsv: per kind and scale, the rows whose p differs and the largest |dp|; the same for the benchmark columns (clim, last12, share, pers, wclim, rate, persist). Only the banking-onset leak fixes differ from r5's code, so this measures them alone. It is a reading for the correction note in docs/HANDOVER.md; r5 is not changed, whatever it shows. Output data/runs/logs/r5-leak-impact.{txt,tsv}.

**r5 leak impact: result (3 December 2026; data/runs/logs/r5-leak-impact.{txt,tsv}).** The rebuild read nothing outside r5's archive (r10-avail included; the appended `--known r10-avail` wins over the ledger's r10-avail-clip) and gives the same 8,330 keys and header. 6,922 rows are identical. Only banking crises and growth collapses change, every row of both:
- banking: half-decade max |dp| 0.011 (s/eastern-africa 0.3255 to 0.3365; 13 of 155 rows above 0.001; 82 up, 73 down); year 1.55e-4; quarter-lead 4.79e-5; quarter-w2 7.76e-5.
- growth collapses: max |dp| 2.4e-4 half-decade, 1.9e-4 year, 2.8e-4 quarter-lead, 5.0e-4 quarter-w2.
- benchmarks: only `share` (long-run-share) differs, 125 banking and 160 growth rows per scale.

Deviation: the registered script's per-scale summary failed on rows whose trailing columns are empty (index out of bounds) after the rows were written; the summary was computed from the saved rows in Python with the same definitions. The backtest's year-node bound (5.2e-4) held for r5's year rows; banking's half-decade rows, which the backtest did not score, moved up to 0.011. r5 is unchanged; the correction note in docs/HANDOVER.md gives these figures.

**2027-Q1 readiness check (registered 3 December 2026, before running; refresh step 5).** The issue itself can go out only from 1 February 2027 (bnm.ledger/check-issue-date), after the late-January refresh. Now: the base's command (t186-clip's, `--known r10-avail-clip`) on banking-redesign at its current commit, to month 24326 (March 2027), into data/runs/q1-ready. It passes if the run completes, reads only bnm.ledger/inputs, and every kind has rows at the issue's quarter (q 8108). Not an issue; nothing is registered under registered/.

**2027-Q1 readiness check: result (3 December 2026; data/runs/logs/q1-ready-run.txt).** Passes. The run completes at b763c23 and reads nothing outside bnm.ledger/inputs. Every kind has quarter-lead and quarter-w2 rows at March 2027 (month 24326), 66 (market crashes) to 205 (coups) places each, and r10-avail-clip has rows at q 8108 for all six known kinds. The issue waits for the late-January refresh and 1 February 2027.

## Data refresh of 3 December 2026 (registered before any download)

The user asked for the Q1 refresh now ("refresh for Q1", after being told it would mostly refetch the 2 December files and that late January still needs one) and approved the downloads ("yes, download"): the moving sources in scripts/fetch-slow.sh (fred, worldbank, bis, oecd, imf, owid, jodi, faostat, nyfed, epu, shocks, climate, openalex, market), GDELT's new days, the market layer's 173 daily series, and the fast layer (Pink Sheet, BIS WS_XRU, 36 FRED yield series, IMF PortWatch); about 490 MB. No pinned edition changes; none is newer than on 2 December.

Script changes first, test-first (scripts/refresh-test.sh, 19 checks): the backup keeps r10-avail-clip, the known run the base now reads, beside r10-avail; a `fast` phase fetches the fast layer into data/raw/fetch-<date>/ with a SOURCE.txt and puts it in place only when every file came (on 2 December it was done by hand). The yield ids are in scripts/fast-spreads-series.txt.

Order, REFRESH_ID=2026-12-03, one run at a time:
1. backup, slow, gdelt, market, fast, normalize, derive, hashes (against 2026-Q4-r5).
2. Onset rows onsets-5: bnm.onsets `--name onsets-5 --to 2027`, the six known kinds, `--models history`, as onsets-4.
3. The known run: data/runs/r10-avail-clip moves to data/runs/r10-avail-clip-2026-12-02 (t186-clip's input, kept), and r10-avail-clip/run.sh's command reruns kind by kind on `--rows onsets-5` from bnm-leakfix (model code ea89bbd).
4. Readiness: the base's command to month 24326 into data/runs/q1-ready-2, recorded; passes if it completes, reads only bnm.ledger/inputs and every kind has rows at 2027-Q1. Nothing is scored, adopted or issued. The issue waits for 1 February 2027; a late-January refresh is still planned.

**Refresh amendment (3 December 2026, after the fast phase failed, before any rebuild).** backup, slow, gdelt and market passed (175 daily series, none missing). The fast phase stopped with nothing replaced: scripts/fast-spreads-series.txt, written from a directory listing, held a `SOURCE.txt` line, which is no FRED id. The line is dropped (35 ids) and refresh-test.sh checks the list holds ids only (20 checks). The partial fetch is kept as data/raw/fetch-2026-12-03/fast-*-failed-1. The refresh resumes at the fast phase; the order is otherwise unchanged.

**Refresh amendment 2 (3 December 2026, after derive's feed check failed).** fast and normalize passed (fast series to 2026-10). derive wrote every table, then scripts/check-feeds.py failed: docs/FEEDS.md listed the known run as r10-avail, and the ledger reads r10-avail-clip since the base moved. FEEDS.md is corrected; derive reruns whole, then hashes and the rest in order.

**Data refresh of 3 December 2026: result (data/runs/logs/refresh-2026-12-03-*.txt, q1-ready-2-run.txt).** Passes. Every phase completed; no download or ingest worker failed after the two amendments above.
- Hashes against 2026-Q4-r5: 10 of 67 inputs changed: econ-coverage, econ-events, global-monthly, onset-history, data/fast/series.tsv, data/slow/coverage.tsv, events.tsv, series.tsv, variables.tsv, and the known run (r10-avail-clip, which r5's manifest does not hold).
- onsets-5 built (18:10-18:42). The known run reran kind by kind on it (18:42-21:46): data/runs/r10-avail-clip/preds.tsv sha256 3b235ebc02159322dae1426b1fa00053cfd2fd976292f3a15e3d0d0abc149bd6 (the 2 December copy, ccee2d5c…3e28, is kept as r10-avail-clip-2026-12-02). Same 5,509,571 keys, quarters to 8111, 0 rows at p<1e-10 or >1-1e-10 in either copy. Rows that change: conflict 23,194 (largest change 0.098), protest 23,319 (0.056), violence 21,688 (0.062), war 22,203 (0.023), coup 23,165 (0.011); banking none. Each known kind has rows at q 8108 (8,856 to 8,928).
- Readiness (q1-ready-2): completes, stray reads none, and every kind has quarter-lead and quarter-w2 rows at month 24326, the same counts as q1-ready (66 market crashes to 205 coups).
- The ledger's base-inputs still record the 2 December known run and inputs, so an issue now runs "not-checked" against t186-clip, as expected after a refresh. The issue waits for the late-January refresh and 1 February 2027.

## Bug triage (3 December 2026)

Requested by the user ("let's do all the steps in order": triage the open bugs, then banking, then usability). Each open bug in bd was checked against the code at ea89bbd (base t186-clip).
1. **PIT 1-4 (bnm-7yg.8.3.1-.4): fixed.** Each switch they were built behind (`:real-lags :wdi-editions :pit-sources :pit-calendar :pit-releases :release-calendar`) is in `bnm.world-run/always-on` since 29 November, so the base reads every input and onset as published (docs/AVAILABILITY.md, "Where it is fixed"): banking known at 18 months, UCDP release calendars on every reader, EPWT/IRR/Maddison by releases.tsv, BIS and FAOSTAT ragged by country, WDI editions; the benchmark and label reads were fixed in ea89bbd.
2. **PIT 5 (bnm-7yg.8.3.5): half fixed.** Releases are nil before the first release (`:pit-releases`, always on). Open: banking's recession flag (`--recession-hold rows`, lattice_banking `:recession-growth`) reads economy/gdp_growth from data/slow/series.tsv, one revised WDI vintage, dated by its lag but with the values of today. Audit 15 left it for want of first prints; they are now on disk (data/raw/vintages/wdi, NY.GDP.PCAP.KD.ZG and SP.POP.GROW, 144 editions, read by `bnm.known/read-edition-table` and `as-of`).
3. **bnm-0fe (frailty half variance in odds): no bug in the base.** The probability-mean option (`:frailty {:centre :rate}`) was built and scored (t77-pmean, t78-pmean-wide) and lost; the odds rule is a design choice that stays. The regional states path it also names is not in the base.
4. **bnm-1dw (outcome-learned level runs against the rate): a modelling limit, not a code bug.** Theory offsets fixed it at sovereign defaults, inflation crises, coups and fiscal consolidations; war onsets and banking remain. It goes with banking (step 2) and the structure epic bnm-7yg.
5. **bnm-ris (banking loses its credit signal): open, step 2.**

**Check: how often the recession flag differs on first prints (registered before computing).** For every unit and row year 1979-2022 that banking's year rows read, and each December origin 1980-2022: the flag as now (revised growth below 0) against the flag on the first print out at that origin, total growth = (1 + GDP per head growth)(1 + population growth) - 1, each from the newest WDI archive edition out by the origin that holds the year. Reported: rows where both exist, disagreements by decade, and the share of banking's year rows whose held origin would change. Nothing changes in the model. If they differ on more than 1% of rows, the fix goes to a registered run (below, registered separately before it starts); otherwise the item is closed as measured and negligible.

**Check result (3 December 2026; script in the session scratchpad, numbers here).** The flags differ on 356 of 7,139 unit-origin rows where both are held (4.99%): 2000s 5.28%, 2010s 5.16%, 2020s 3.89%. Examples: Sierra Leone 2001, revised -6.35%, first print +5.33%; Japan 2001, revised +0.28%, first print -0.62%. Over 2003-2022 origins 1,311 of 8,279 rows with revised growth have no first print out at the origin (311 of them revised negative); under the rule "unknown is not a recession" those lose their flag. Above 1%, so the fix goes to a run.

**Runs t189-base and t189-fp (registered 3 December 2026, before any code change).**
- Fix, test-first on leak-fixes: `--recession-hold` reads, at each origin, real GDP growth from the newest WDI archive edition out by then that holds the year, total growth = (1 + GDP per head growth)(1 + population growth) - 1 (`bnm.known/read-edition-table`, `as-of`); unknown is not a recession, as now. Nothing else changes; only banking reads the flag.
- The refresh of 3 December changed the inputs and the known run since t186-clip, so the comparison is a pair on today's data: t189-base, the base's command (bnm.ledger/command, end 24311) at ea89bbd's code (aff4815, the ledger move only); then t189-fp, the same command at the fix's commit. One at a time.
- Read: t189-fp against t189-base with bnm.world-score and bnm.alerts. Expected: the 12 other kinds identical byte for byte, else stop and report. The fix is a point-in-time correction, so it is kept on the branch whatever banking's score does; moving the base onto it is the user's decision, with the banking scores (pooled and by fold, log and Brier, alert table) shown.

## Banking, step 2: where bnm-ris stands (registered 3 December 2026, before computing)

bnm-ris says banking's lattice loses the credit signal its inputs carry. Its notes end at t156 (26 November), where the JST countries' AUC reached 0.697 against the reference logit's 0.699 (credit stretch and three-year credit growth, refit each year) and outside JST nothing ranked, the reference included (log skill -0.0150 against the lattice's +0.0057). Check, no run: from t186-clip's banking year forecasts at December origins 2003-2022 with a resolved outcome, AUC and log skill per row against the climatology of the same rows (the rate over all of them), at the 18 JST countries and outside them, each with a 90% interval over origin years (resampled by origin). Then the same on t189-base and t189-fp once they are run.
- If the JST AUC is within 0.02 of the reference's 0.699, the bug as written (the lattice losing what its inputs carry) is closed as fixed by t156, and the rest is filed as what it is: outside JST no input known in time ranks banking crises (t126, t128 failed on bank-health series, which lag).
- Otherwise bnm-ris stays open with the measured gap, and the next candidate is registered before anything is built.

**Step 2 check: result (3 December 2026; script bankjst.py in the session scratchpad, country rows only as bnm.paired/read-lattice reads them).** A first pass counted regional rows as countries (3,058 rows, 163 onsets); it is discarded, and the numbers here are the 2,558 rows and 82 onsets bnm.world-score scores.
- t186-clip, 2003-2022: JST AUC 0.677 [0.600, 0.778], log skill +0.0331 [-0.0149, +0.0897], mean p/rate 0.77; outside JST AUC 0.540 [0.438, 0.665], log skill -0.0034 [-0.0088, +0.0010], mean p/rate 1.63; all 0.630, +0.0015.
- Over 2003-2020, t156's years: JST AUC 0.666 against 0.697 at t156 and the reference's 0.699. The gap is more than 0.02, so bnm-ris stays open.
- Before any candidate: the reference's 0.699 was computed on t150-base's rows, and it reads JST's single revised file, so it may not be a point-in-time bar. docs/studies/banking_credit_check.clj is rerun unchanged on t186-clip's rows (registered here, before running) to put the reference and the base on the same rows. The candidate is named after that.

**Reference rerun: result (3 December 2026; banking_credit_check.clj on t186-clip, unchanged).** JST countries 2003-2020, 308 rows, 28 onsets: logit AUC 0.699, log against clim +0.0227; lattice 0.664, +0.0024. On JST's own flags 0.701 against 0.662.

**Reading.** The gap is real on these rows, but it is not the lattice losing what its inputs carry:
1. The reference reads the credit stretch and three-year growth from JST's one revised file, first public October 2016 (resources/bnm/releases.tsv). From 2003 the base reads credit from the BIS, dated by its releases (`--dated-credit`), and on those rows the BIS-spliced stretch ranks 0.49 against JST's 0.70 (t95 trace, CALIBRATION "Where the banking signal is lost"; not recomputed here).
2. A logit on the lattice's own inputs ties the lattice at JST (log skill -0.0011 against -0.0013; "reference models on t150-base", 26 November).
So bnm-ris as written (the lattice loses the signal its inputs carry) is closed: the lattice keeps what its point-in-time inputs carry, and the reference's lead comes from revised credit a forecaster did not have before October 2016. What is left is a limit of the data, and one level error:
- At JST countries, point-in-time credit ranks worse than revised credit; a better point-in-time credit series is a data task.
- Outside JST no input known in time ranks banking crises (AUC 0.540), and the forecasts run at 1.63 times the rate (log skill -0.0034 [-0.0088, +0.0010]). An intercept fix for banking alone lost in t157-recal-all (-0.00075), because the error follows the waves; an outside-JST level fix is a tuning candidate for the user to decide, not a bug fix.
No code change follows from step 2.

**t189-base: result (4 December 2026, 23:48-01:05; data/runs/logs/t189-base-run.txt).** Completes at aff4815. Its 13 forecasts.tsv equal t186-clip's byte for byte: the 3 December refresh and the rebuilt known run change nothing through month 24311, so whatever the refresh changed does not reach those rows (not traced value by value). So t189-fp is in effect read against t186-clip itself.

**t189-fp: result (4 December 2026, 01:05-02:11; data/runs/logs/t189-fp-run.txt, t189-scores.txt).** Completes at 2a95be9 (branch recession-fp). Only banking crises differ; the other 12 kinds equal t189-base byte for byte, as expected.
- Banking against t189-base, 2003-2022: Brier +0.00008 [-0.00009, +0.00022], log +0.00012 [-0.00139, +0.00143]; pooled over kinds +0.00001. Alerts unchanged (none at p >= 0.2; 2006 and 2007 missed, mean p 0.043 and 0.033 against rates 0.169 and 0.146).
- By place (bankjst.py): JST AUC 0.677 to 0.653, log skill +0.0331 either way; outside JST AUC 0.540 to 0.527, log skill -0.0034 to -0.0033, mean p/rate 1.63 to 1.60.
- Reading: neutral. Reading the flag as first printed costs nothing in score. As registered, the fix stays on the branch as a point-in-time correction. Moving the base onto it (t189-fp as base, base-code 2a95be9, the two WDI edition tables added to bnm.ledger/inputs, a byte-for-byte check) is the user's decision.

**Base move to t189-fp (registered 4 December 2026, before the check).** The user: "move the base". Steps:
1. Byte-for-byte check, recorded as an issue runs it: the base's command (bnm.ledger/command, end 24311, `--known r10-avail-clip`) at 2a95be9 (worktree bnm-recfix) into data/runs/t189-fp-repro, under `bnm.ledger/recording`; its 13 forecasts.tsv must equal t189-fp's. The files it opens are written to data/runs/logs/t189-fp-repro-inputs.edn.
2. If they are equal, on branch recession-fp: `bnm.ledger/base` "t189-fp", `base-code` "2a95be9", `base-files` t189-fp's 13 sha256s, `base-inputs` the recorded map, and `inputs` the recorded list (expected: the 67 now, plus data/raw/vintages/wdi/NY.GDP.PCAP.KD.ZG/editions.tsv and SP.POP.GROW/editions.tsv). Any other difference stops the move and is reported. Ledger tests first; docs/FEEDS.md lists the two tables; check-feeds passes; full suite; recession-fp is merged into banking-redesign.
3. If any kind differs, the base stays t186-clip and the difference is diagnosed.

**Base move to t189-fp: result (4 December 2026).** t189-fp-repro (05:03-05:52 at 2a95be9, recorded) equals t189-fp byte for byte on all 13 kinds, and the files it opened are t186-clip's 67 plus exactly the two WDI edition tables. The ledger moved as registered (aa3098f on recession-fp): `base` t189-fp, `base-code` 2a95be9, 69 inputs, `base-inputs` as recorded. recession-fp is merged into banking-redesign (198d001); check-feeds passes; full suite 1,626 tests, 0 failures.
- Disclosed: the first full suite after the ledger commit had one failure, and recession-fp was pushed before it was read. The failure was bnm.stat-test/pearson-test: the installed jolt became v0.8.33 at 05:04 on 4 December, outside this session, and it divides 0 by 0.0 to NaN, as Clojure does, where v0.8.32 threw. The test now expects NaN (084c104); bnm.stat is unchanged. Four study tools (control_run, food_run, credit_run, technology_run) call the unguarded pearson; a flat series there now gives NaN instead of stopping. None of them is on the base's path.
- t189-base and t189-fp ran on v0.8.32, the ledger's base-jolt. The repro started 39 seconds before the binary changed, and it matched. Before the 2027-Q1 issue the thirtieth note's ports (`port --base true`, `port --issue 2026-Q4-r5`) run on whatever jolt is installed then (bnm-ewf).

## Usability review of t189-fp (step 3; registered 4 December 2026, before any number)

The user asked where the model stands for use. No run; data/runs/t189-fp as it is. Two checks, reported as computed:
1. **Skill per kind** (script usability.py in the session scratchpad, `python3 -I`). Rows as bnm.paired/read-lattice reads them: the year node, 3-letter units, December origins 2003-2022, resolved outcomes. Per kind: rows, onsets, rate; AUC pooled and within origin (Mann-Whitney per origin, pooled by onset pairs); log skill against an expanding climatology (the kind's onset rate over year rows from 1960 to origin year minus 2, so only resolved outcomes); mean p over rate; the onset rate in the top tenth of rows by p over the overall rate (lift). 90% intervals over origin years, 2000 draws, seed 1.
2. **Alerts per kind** at p >= 0.2 (miss cost 4): `bnm.alerts --run t189-fp`, no bench.
Grading, fixed now: a kind is **usable as a ranking** if its within-origin AUC's lower bound is above 0.5 and lift is at least 2; **usable as probabilities** if also its log skill's lower bound is above 0 and mean p/rate is within 0.67-1.5; otherwise **not usable**. Nothing in the model changes from this review.

**Addendum (registered 4 December 2026, after check 1's table and before computing this).** Check 1 shows within-origin AUCs near 0.9 at conflict onsets, war onsets and coups, which own history alone may give. So, on the same rows: a persistence ranking, each country's count of onset rows of the kind at origin years y-11 to y-2 (outcomes resolved by the origin, from the same forecasts.tsv), scored by within-origin AUC; and the model's AUC less persistence's, with a 90% interval from the same origin-year draws. A kind graded above whose difference has its lower bound at or below 0 is reported as **"history does as well"**: usable, but the model adds nothing a country's own record does not give. The grades are not otherwise changed.

**Usability review: result (4 December 2026; data/runs/logs/usability-t189-fp.txt, -pers.txt, -alerts.txt).** Year node, countries, December origins 2003-2022. AUC is within origin; "history" is the persistence ranking of the addendum; alerts at p >= 0.2 against the better constant rule.

| kind | AUC [90%] | over history [90%] | log skill [90%] | p/rate | alert cost / constant | grade |
|---|---|---|---|---|---|---|
| conflict onset | 0.919 [0.899, 0.935] | +0.134 [+0.114, +0.152] | +0.100 [+0.083, +0.117] | 0.97 | 0.186 / 0.324 | probabilities |
| war onset | 0.918 [0.892, 0.940] | +0.178 [+0.151, +0.205] | +0.034 [+0.024, +0.044] | 1.45 | 0.083 / 0.101 | probabilities |
| coup | 0.875 [0.858, 0.892] | +0.244 [+0.213, +0.276] | +0.062 [+0.056, +0.067] | 0.91 | 0.138 / 0.180 | probabilities |
| violence surge | 0.828 [0.801, 0.855] | +0.161 [+0.137, +0.189] | +0.074 [+0.067, +0.082] | 1.18 | 0.251 / 0.320 | probabilities |
| protest surge | 0.828 [0.783, 0.873] | +0.105 [+0.077, +0.130] | +0.025 [+0.018, +0.032] | 1.30 | 0.097 / 0.122 | probabilities |
| currency crisis | 0.742 [0.697, 0.784] | +0.081 [+0.036, +0.120] | +0.020 [+0.011, +0.029] | 1.32 | 0.139 / 0.149 | probabilities |
| banking crisis | 0.743 [0.637, 0.806] | +0.264 [+0.148, +0.339] | +0.008 [+0.005, +0.011] | 1.32 | no alerts / 0.128 | probabilities |
| sovereign default | 0.655 [0.613, 0.705] | +0.029 [-0.039, +0.108] | +0.005 [+0.003, +0.007] | 1.02 | 0.138 / 0.137 | probabilities; history does as well |
| food price shock | 0.589 [0.555, 0.633] | -0.003 [-0.032, +0.033] | +0.022 [-0.011, +0.055] | 1.50 | 0.605 / 0.617 | ranking; history does as well |
| fiscal consolidation | 0.627 [0.599, 0.655] | +0.084 [+0.057, +0.113] | +0.025 [+0.019, +0.032] | 0.98 | 0.681 / 0.728 | not usable (lift 1.7) |
| inflation crisis | 0.751 [0.669, 0.821] | +0.180 [+0.108, +0.245] | -0.048 [-0.081, -0.021] | 2.44 | 0.087 / 0.049 | not usable |
| market crash | 0.543 [0.480, 0.630] | -0.041 [-0.123, +0.073] | +0.060 [-0.047, +0.184] | 1.38 | 0.774 / 0.712 | not usable |
| growth collapse | 0.459 [0.379, 0.516] | -0.020 [-0.097, +0.044] | +0.024 [-0.031, +0.093] | 0.82 | 0.386 / 0.473 | not usable |

Reading:
1. Seven kinds rank countries well and carry calibrated-enough probabilities, each beyond the country's own record: the four political-violence kinds, protest, coups, and (weaker) currency and banking crises.
2. Banking ranks within a year (0.743) but not across years (pooled 0.621): it does not see the waves; 2006 and 2007 were missed and nothing reaches p 0.2. Step 2 found its ranking is at the JST countries.
3. Inflation crises rank within a year (0.751, beyond history) but run at 2.44 times the rate, so the probabilities lose to climatology and the alerts cost more than never alerting. This is a level error.
4. Growth collapses do not rank countries (0.459). Their alerts beat the constant rule (0.386 against 0.473) because they catch world waves (2008 caught, 2019 missed), not which countries.
5. Market crashes do no better than never alerting; sovereign defaults and food price shocks add nothing to the country's own record.
Nothing in the model changes from this review.

**Correction (bnm-15w; registered 4 December 2026, before any code or number).** A review of the usability result found two evaluation defects and one misreading. All three are confirmed:
1. *Climatology read unresolved rows.* The year node's window is 24 months (bnm.lattice-banking/scales), and economic catalogues publish 18 months later. A December y-2 row resolves around June y+2, so it was not known at origin y.
2. *History counted forecast rows, not onsets.* An annual onset is the outcome of two overlapping 24-month rows, so it was counted twice, and outcomes were read before they were published.
3. *Growth did not catch 2008.* Origins 2007 (p 0.177 against a rate of 0.235) and 2008 (0.095 against 0.202) were missed. The caught growth episode is origin 2018 (0.276 against 0.589, the 2019-20 window): one wave call, made before COVID-19 was known.

The result above and its table are withdrawn. They are recomputed by a versioned tool, tools/bnm/usability.clj (tests in test/bnm/usability_test.clj), on the catalogues the base is scored on (bnm.world-run/run-catalogues of bnm.ledger/command):
- *Climatology:* bnm.benchmarks' `:rate`, the kind's past rate over rows whose outcome is known by the origin (window end plus the catalogue's known-lag).
- *History:* the number of distinct onsets in the country's catalogue in the ten years to the origin that are published at it: `lb/onsets-at`, cut at `lb/published-through`.

Rows, AUC (within origin, pooled by onset pairs), lift, p/rate, the 90% intervals (2000 origin-year draws, seed 1) and the grading rule are unchanged. The alert table (bnm.alerts) is not affected.

**Correction: result (4 December 2026; bnm.usability at this commit, data/runs/logs/usability-t189-fp-v2.txt).** Same rows as before except where climatology is not yet known: food price shocks start at 2007 (2,300 rows, against 2,912).

| kind | AUC [90%] | history | over history [90%] | log skill [90%] | p/rate | lift | grade |
|---|---|---|---|---|---|---|---|
| conflict onset | 0.919 [0.901, 0.935] | 0.782 | +0.137 [+0.117, +0.155] | +0.101 [+0.084, +0.119] | 0.97 | 5.9 | probabilities |
| war onset | 0.918 [0.894, 0.941] | 0.727 | +0.192 [+0.160, +0.222] | +0.035 [+0.025, +0.045] | 1.45 | 6.5 | probabilities |
| coup | 0.875 [0.859, 0.891] | 0.627 | +0.248 [+0.220, +0.277] | +0.053 [+0.048, +0.059] | 0.91 | 5.6 | probabilities |
| violence surge | 0.828 [0.802, 0.855] | 0.664 | +0.164 [+0.139, +0.192] | +0.076 [+0.068, +0.083] | 1.18 | 4.0 | probabilities |
| protest surge | 0.828 [0.785, 0.872] | 0.718 | +0.111 [+0.081, +0.139] | +0.025 [+0.018, +0.032] | 1.30 | 5.0 | probabilities |
| currency crisis | 0.742 [0.697, 0.783] | 0.650 | +0.092 [+0.052, +0.127] | +0.021 [+0.012, +0.030] | 1.32 | 3.6 | probabilities |
| banking crisis | 0.743 [0.644, 0.805] | 0.465 | +0.278 [+0.155, +0.354] | +0.006 [+0.003, +0.009] | 1.32 | 2.3 | probabilities |
| sovereign default | 0.655 [0.613, 0.703] | 0.623 | +0.032 [-0.031, +0.109] | +0.005 [+0.003, +0.007] | 1.02 | 2.4 | probabilities; history does as well |
| food price shock | 0.626 [0.589, 0.679] | 0.614 | +0.012 [-0.017, +0.050] | +0.019 [-0.003, +0.040] | 1.16 | 1.99 | not usable |
| fiscal consolidation | 0.627 [0.599, 0.656] | 0.539 | +0.088 [+0.060, +0.118] | +0.035 [+0.020, +0.050] | 0.98 | 1.7 | not usable |
| inflation crisis | 0.751 [0.669, 0.821] | 0.574 | +0.177 [+0.103, +0.242] | -0.047 [-0.080, -0.020] | 2.44 | 0.8 | not usable |
| market crash | 0.543 [0.480, 0.627] | 0.612 | -0.069 [-0.171, +0.067] | +0.059 [-0.050, +0.177] | 1.38 | 3.5 | not usable |
| growth collapse | 0.459 [0.381, 0.517] | 0.470 | -0.010 [-0.100, +0.068] | +0.034 [-0.024, +0.116] | 0.82 | 2.9 | not usable |

Reading, replacing the withdrawn one:
1. Seven kinds are usable as probabilities and rank beyond the country's own record: conflict, war, coups, violence, protest, currency and banking crises. The grades are unchanged.
2. Food price shocks move from "ranking; history does as well" to "not usable": on the rows with climatology known, lift is 1.99, against a bar of 2.
3. Banking ranks within a year (0.743) but not across years (pooled 0.621). 2006 and 2007 were missed, and nothing reaches p 0.2.
4. Inflation ranks within a year but runs at 2.44 times the rate.
5. Growth collapses do not rank countries (0.459). Their one caught episode is origin 2018 (the 2019-20 window); 2007 and 2008 were missed (bnm.alerts).
6. Market crashes rank below history and cost more than never alerting.
Nothing in the model changes from this review.

## Audit: at-risk rows read from data published after the origin (bnm-09t; registered 4 December 2026, before any number)

From the review of t189-fp. A year row is scored only if an onset was possible in its window (bnm.lattice-banking/onset-in?). That rule reads three things from the final data:
- the busy months in the year to the origin;
- under `--at-risk catalogue`, the refractory gap since the last onset;
- inflation's barred months, from final inflation.
Some of these come after what was published at the origin.

Code reading first: does any of it reach the forecasts themselves? A training row at origin t is read only once its outcome is known (window end plus lag, at or before t), and by then its at-risk inputs are published. If that holds, the issue is only which rows are scored. That applies equally to the backtest and the forward ledger (bnm.ledger/score-rows).

Counted on t189-fp, December origins 2003-2022, country year rows, every kind with a rule or busy months:
1. Rows not scored as at risk, and of those, how many would be scored if each input were cut at `lb/published-through` at the origin. These are the rows a forecaster could not have known to drop.
2. For those rows: the onsets (expected 0, since the final rule makes an onset impossible) and the model's mean p.
3. Each affected kind rescored with those rows added as non-onsets, through bnm.usability's figures: AUC, log skill, p/rate, grade.

Decision rule:
- If no kind's grade changes and every AUC and log skill moves by less than 0.01, bnm-09t closes as a scoring convention, noted in docs/AVAILABILITY.md.
- Otherwise the fix (at-risk read as published at the origin, in onset-in? and bnm.ledger/score-rows) is registered as a target change, for the user to decide.

**Audit: result (4 December 2026; docs/studies/at_risk_audit.clj, data/runs/logs/at-risk-audit-t189-fp.txt).**

*Code reading.* No leak into the forecasts. A training row's label is read at bnm.lattice-banking/label-known-at: the window's end plus its lag, or its release. Everything the row's at-risk test reads (busy months and onsets up to the origin, barred months inside the window) is published by then. So the at-risk test decides only which rows are scored. The forward ledger scores at resolution, when the same inputs are published, so the backtest matches what the ledger will do.

*Counts*, December origins 2003-2022. Affected rows are those the final test drops and the published reading keeps:

| kind | affected rows | onsets among them | mean p | AUC / log skill as scored now | with them as non-onsets (registered) | labelled with their onsets (amendment) |
|---|---|---|---|---|---|---|
| fiscal consolidation | 424 | 0 | 0.420 | 0.627 / +0.0345 | 0.586 / -0.0190 | same |
| food price shock | 307 | 104 | 0.225 | 0.626 / +0.0190 | 0.589 / +0.0018 | 0.650 / +0.0281 |
| conflict onset | 180 | 62 | 0.268 | 0.919 / +0.1011 | 0.900 / +0.0815 | 0.912 / +0.1111 |
| growth collapse | 174 | 0 | 0.105 | 0.459 / +0.0344 | 0.460 / +0.0294 | same |
| currency crisis | 66 | 0 | 0.137 | 0.742 / +0.0207 | 0.736 / +0.0184 | same |
| sovereign default | 58 | 2 | 0.043 | 0.655 / +0.0049 | 0.652 / +0.0047 | 0.649 / +0.0046 |
| war onset | 48 | 6 | 0.127 | 0.918 / +0.0346 | 0.914 / +0.0327, p/rate 1.53: ranking | 0.914 / +0.0345, p/rate 1.43 |
| banking, violence, inflation, market, coup, protest | 42, 42, 34, 33, 19, 8 | 0, 8, 0, 12, 5, 0 | | | every move under 0.01 but market's log skill (-0.015) | |

*Disclosed amendment.* The registration expected no onsets among the affected rows. There are 199. These are rows dropped by the busy-month test where a new onset came while another crisis was under way. Labelling them as non-onsets, as registered, counts those onsets against the model. So a second rescore was added after the counts, labelling each row with the onsets in its window. Both are reported.

*Reading.*
1. Fiscal consolidations are the real case. Their 36-month refractory gap reads onsets published 18 months later, so 424 rows a forecaster would have been issued (mean p 0.42) are never scored. On them the model's log skill against climatology turns from +0.035 to -0.019. Its grade does not change, since it was already not usable on lift.
2. Under the registered labelling, war onsets fall from probabilities to ranking (p/rate 1.53). Under the amendment's labelling no grade changes. Food prices rise to AUC 0.650 but still fail on lift.
3. The rule's second branch applies either way, because fiscal's log skill moves by 0.054. So a fix is not adopted here. It is a target change for the user: score every row issued as at risk on what was published at the origin, labelled with the onsets in its window, in onset-in? and bnm.ledger/score-rows. That changes training rows too (the target), so it would be a registered run against the base.

## t190-pub: at risk as published at the origin (bnm-09t, option A; registered 4 December 2026, before any code or run)

The user chose option A. The target changes. A row is at risk when the data published at its origin leave an onset possible in the window, and its label is whether the catalogue has an onset in the window.

**The change.** In bnm.lattice-banking/onset-in?, behind `--at-risk-published true` (a catalogue key set by bnm.world-run/run-catalogues), the at-risk test reads:
- busy months up to `lb/published-through` at the origin (the year to the origin, and for the quarter nodes no months after it);
- the refractory gap from `lb/known-onsets` at the origin;
- inflation's barred months only for years ending by `published-through`.
Coverage and the label are unchanged.

bnm.ledger/score-rows gets it through run-catalogues, so issues on such a command are scored the same way. The named models' known run (r10-avail-clip, bnm.onsets' own rows) is out of scope and unchanged. Test-first; with the flag off, every path stays byte for byte the same (the full suite, and a base-code diff limited to the flag).

**The run.** t190-pub: the base's command (bnm.ledger/command, end 24311) plus `--at-risk-published true`, at the commit that adds it.

**Scoring** on t190-pub's rows: country year rows, December origins 2003-2022, its own labels. t189-fp's forecasts are rescored on the same rows, since its p is issued for every row, scored or not:
1. Paired log and Brier per kind and pooled with the kinds equally weighted: t190-pub against t189-fp rescored (90% intervals, origin years with countries, as bnm.paired).
2. bnm.usability's table and grades for t190-pub on its own rows, beside t189-fp's on the same rows.
3. bnm.alerts on t190-pub.

**Decision.** A target change has no automatic adoption; it is the user's call, as with the sovereign target (28 November). Reported against the guide used for t186-clip: pooled log above 0, and no kind's interval wholly below 0.

**Usability correction: independent check (4 December 2026).** A second review rebuilt 4bb49c6 in an isolated copy. Its results:
- The corrected table reproduces byte for byte, and the suite passes (1,632 tests).
- Food's lift is 1.99377, below the bar.
- bnm-15w is closed correctly.

It found two things the correction did not say:
1. *The climatology changed form as well as cutoff.* bnm.benchmarks' `:rate` is the past rate with no smoothing, where the withdrawn scratchpad used (c + 0.5) / (n + 1). It is the project's existing benchmark, and no grade depends on it.
2. *Conflict and war climatology is slightly conservative.* `:rate` waits the window plus the 24-month known-lag (48 months), while their release-calendar labels resolve at about 34 months (lb/label-known-at). Recomputed with each row's exact label-known-at, the rows are identical and log skill moves by 0.000018 (conflict) and 0.000066 (war). There is no look-ahead, and no grade changes.

**t190-pub: result (4 December 2026, 11:16-12:01 at 5d4d140; data/runs/logs/t190-pub-run.txt, t190-scores.txt, t190-alerts.txt).**

*Disclosed implementation error.* Banking's forecasts are byte for byte t189-fp's, so the flag did not reach banking. Banking builds its own catalogue in bnm.lattice-banking/build, outside run-catalogues. The registration covers every catalogue. The fix passes the flag through bnm.world-run/spec-opts to the build, with a test. The run is repeated at the fix as t190-pub2. Its 12 other kinds must equal t190-pub's byte for byte, and only banking is new. The figures below are for the 12 kinds the flag did reach.

*Against t189-fp rescored on t190-pub's rows* (log; positive means t190-pub is better):
- **Pooled:** +0.0041 [+0.0015, +0.0073]. Brier +0.0011 [+0.0001, +0.0023].
- **Gains:** inflation crises +0.0586 [+0.0267, +0.0990] and fiscal consolidations +0.0192 [+0.0036, +0.0404].
- **Losses:** conflict onsets -0.0115 [-0.0176, -0.0060], food price shocks -0.0078 [-0.0173, -0.0000] and war onsets -0.0017 [-0.0032, -0.0003].
- The rest are within noise.

*Grades on t190-pub's rows.* Inflation crises move from not usable to probabilities: AUC 0.816, log skill +0.0112, p/rate 0.74, lift 4.9 (t189-fp on the same rows: 0.744, -0.0474, 2.47, 0.8). Every other grade is unchanged.

*Guide.* Pooled log is above 0, but three kinds' intervals are wholly below 0, so the guide is not met.

*Reading.* At-risk-as-published changes two things at once:
1. **Scoring.** Every issued row is scored.
2. **Training.** Rows in a crisis not yet published enter training as at risk.
On the scored rows t189-fp's forecasts, trained on the final at-risk set, do better at conflict, war and food. For those kinds the training change costs skill.

The inflation gain is in the training. Rows during runs not yet published now teach the exposure model that high inflation is not always a new onset. This bears on bnm-3qh, whose false 2006-08 wave came from the exposure residual.

Training on the final at-risk set is not a leak: a training row is read only once its outcome and its at-risk inputs are published. So the two choices can be made separately. Every kind can be scored on rows at risk as published, and each kind can be trained on whichever set it does better on. That is the user's decision, after t190-pub2.

**t190-pub2: result (4 December 2026, 12:23-13:12 at 984d447; data/runs/logs/t190-pub2-scores.txt, t190-pub2-alerts.txt).** As required, 12 kinds are byte for byte t190-pub's, and only banking differs.
- **Banking against t189-fp rescored on its rows** (2,600 rows, 42 more than before, no new onsets): log -0.0001 [-0.0011, +0.0010], Brier -0.00003, within noise.
- **Banking's grade:** AUC 0.707 against the base's 0.736 on the same rows, log skill +0.0055, p/rate 1.35, lift 2.6. Still probabilities.
- **Alerts:** still none at p 0.2; 2006 and 2007 missed.
- **Pooled over all kinds:** log +0.0041 [+0.0015, +0.0074], as for t190-pub. The guide is still not met (conflict, food and war lose).
The decision on training and scoring is the user's (see the t190-pub reading).

## t191-split: score at risk as published, train each kind on its own set (bnm-09t; registered 4 December 2026, before any code or run)

The user chose the split after t190-pub2. Scoring and training become separate choices:
- **Scoring:** every kind is scored on rows at risk as published at the origin, labelled as in t190-pub.
- **Training:** inflation crises and fiscal consolidations train on that same set (as in t190-pub2). Every other kind trains on the final at-risk set, as the base does.

**The change.** Add `--at-risk-train-published <kinds>`, a comma list used with `--at-risk-published true`. A kind not on the list gets the catalogue key :at-risk-train-final, and its lattice target reads the final at-risk test for learning: the pending rows, the frailty gauges' mean, and theory offsets. Its forecasts row still carries the label as published. A row at risk only as published is issued and scored but not learned. The lattice takes two new optional target keys: `:learn false` and `:score <label>`. Without them every path is byte for byte as now. Banking gets the key through spec-opts and lb/build, as with --at-risk-published. Test-first. Without the new flag, t190-pub2's command must behave as before, and the full suite must pass.

**The run.** t191-split: the base's command (bnm.ledger/command, end 24311) plus `--at-risk-published true --at-risk-train-published inflation_crisis,fiscal_consolidation`, run from the worktree at the commit that adds it.

**Expected, as a check of the mechanism** (kinds are trained independently):
1. The 11 kinds trained on the final set have p byte for byte t189-fp's, and scored labels byte for byte t190-pub2's.
2. Inflation and fiscal consolidation are byte for byte t190-pub2's.
Any difference is reported and explained before any score is read as a result.

**Scoring.** As t190-pub: docs/studies/t190_score.clj t191-split against t189-fp, with bnm.usability grades and bnm.alerts.

**Disclosed before any number: the choice of kinds is in sample.** Inflation and fiscal consolidation were picked because they gained in t190-pub2, on the same 2003-2022 rows this run is scored on. If expectation 1 holds, the score follows from t190-pub2's figures: those two kinds' gains and zero elsewhere. That means the guide (pooled log above 0, no kind's interval wholly below 0) is met by construction, so this is not an out-of-sample test of the split. What the run settles is the mechanism and a run of record. The first out-of-sample evidence is the next issue's scoring. Adoption is the user's call.

**t191-split: result (4 December 2026, 15:05-16:28 at e4fb047; data/runs/logs/t191-split-run.txt, t191-split-scores.txt, t191-split-alerts.txt).**

*Mechanism check: both expectations hold on all 13 kinds.*
- The 11 kinds learning the final set have p byte for byte t189-fp's, and scored labels byte for byte t190-pub2's.
- Inflation crises and fiscal consolidations are byte for byte t190-pub2's.

*Against t189-fp rescored on the run's rows* (log; positive means t191-split is better):
- **Pooled:** +0.0060 [+0.0033, +0.0092]. Brier +0.0017 [+0.0007, +0.0029].
- **Inflation crises:** +0.0586 [+0.0267, +0.0990].
- **Fiscal consolidations:** +0.0192 [+0.0036, +0.0404].
- **Every other kind:** exactly 0.
No kind's interval lies wholly below 0, so the guide is met. As disclosed at registration, this follows by construction from the in-sample choice of kinds, and it is not an out-of-sample test.

*Grades.* Inflation crises move from not usable to probabilities: AUC 0.816, log skill +0.0112, p/rate 0.74, lift 4.9 (t189-fp on the same rows: 0.744, -0.0474, 2.47, 0.8). Fiscal consolidations stay not usable: AUC 0.572 against 0.586, log skill +0.0055 against -0.0137, lift 1.2. Every other grade is identical to t189-fp's on the same rows.

*Alerts at p 0.2.*
- Inflation crises: cost -0.038 [-0.080, -0.006] against t189-fp, a gain. The run issues no alerts, where the base's false alarms cost more than never alerting.
- Fiscal consolidations: cost +0.013 [-0.029, +0.063], within noise.
- Pooled: cost -0.002 [-0.006, +0.002].

*Decision.* The user's. If adopted, t191-split's command becomes the base of record, and the next issue's scoring is the first out-of-sample evidence for the split.

**Base move to t191-split (registered 4 December 2026, before the check).** The user: "adopt". Steps, as for t189-fp:
1. **Byte-for-byte check**, recorded as an issue runs it. Run the base's command (bnm.ledger/command, end 24311) plus `--at-risk-published true --at-risk-train-published inflation_crisis,fiscal_consolidation` at e4fb047 (worktree bnm-pub) into data/runs/t191-split-repro, under `bnm.ledger/recording`. Its 13 forecasts.tsv must equal t191-split's, and the files it opens go to data/runs/logs/t191-split-repro-inputs.edn. Expected: the same 69 inputs with the same hashes as t189-fp's `base-inputs`, since the flags read no new file.
2. **If they are equal,** update bnm.ledger, ledger tests first:
   - `base` "t191-split" and `base-code` "e4fb047";
   - `base-files` t191-split's 13 sha256s;
   - `command` with the two flags;
   - `base-inputs` and `inputs` as recorded.
   Then the full suite, and the docs: HANDOVER, PHASE-CHANGES with the thirty-fifth note to L1, and the bd memory. Any other difference stops the move and is reported.
3. **If any kind differs,** the base stays t189-fp and the difference is diagnosed.

**Base move to t191-split: result (4 December 2026).** t191-split-repro (16:42-17:29 at e4fb047, recorded) equals t191-split byte for byte on all 13 kinds. The files it opened are the same 69 with the same hashes as t189-fp's `base-inputs`. The ledger moved as registered: `base` t191-split, `base-code` e4fb047, `base-files` t191-split's, and `command` with the two flags. Full suite: 1,640 tests, one failure. An older ledger test still pinned t186-clip's coup file as the base's; it is updated, and bnm.ledger-test passes (60 tests).

## bnm-3qh reassessed on t191-split (registered 4 December 2026, before any number)

bnm-3qh: on t189-fp, inflation's exposure residual drove false waves in 2005-08 (raw lattice mean p 0.25-0.32 against theory 0.015-0.021). The rows were p/rate 2.44 and top-decile lift 0.8. t191-split changed inflation's training (rows during runs not yet published now count as at risk). This check is scoring only, with no run, on t191-split's inflation year-country rows at December origins 2003-2022, beside t189-fp's p on the same rows:
1. **Per origin year:** rows, onsets, realized rate, and the mean p of each run.
2. **Top decile of p, pooled:** rows by origin year, and the hit rate against the overall rate (lift).
3. **The exposure group's weight** at the year country node by origin (weights.tsv), for each run.

**Rule.** A *false wave* is an origin year whose mean p is at least 3 times its realized rate and at least 0.05 above it. bnm-3qh closes as resolved by t191-split if two things hold: t191-split has no false wave in 2003-2022, and its top-decile lift is at least 2. Otherwise it stays open, and the registered comparison (theory-offset only, without exposure, residual shrunk) is the next trial.

**bnm-3qh reassessed: result (4 December 2026; docs/studies/inflation_3qh.clj, data/runs/logs/inflation-3qh-t191.txt).** Both conditions of the rule hold, so bnm-3qh closes as resolved by t191-split.
- **False waves.** t191-split has none in 2003-2022. Its mean p in 2005-08 is 0.006-0.009, against t189-fp's 0.046, 0.080, 0.167 and 0.211 on the same rows (2006-08 are false waves under the rule).
- **Top decile.** Hit rate 0.059, lift 4.88, 19 of 39 onsets (t189-fp: lift 0.77, 3 onsets; 249 of its 321 rows were 2005-08). t191-split's top decile is spread across the years, heaviest in 2003 and 2018-22.
- **Exposure weight** at the year country node is 0.0000 in every year, against 0.99 or more in 2003-08 for t189-fp. The averaging no longer gives the exposure group any weight, so the residual that drove the false waves is out of the forecast.

*Observation, outside the rule.* From 2009 to 2021 t191-split forecasts below the realized rate: mean p 0.003-0.015 against rates of 0.006-0.025, and p/rate 0.74 over all years. That is inside bnm.usability's 0.67-1.5 band, so no grade depends on it. Watch it at the 2027-Q1 scoring.

## Shared leading financial state, stage 0 pilot (review item 3; registered 4 December 2026, before any code or number)

**Question.** Does one global financial state, loaded through country exposure, add to the base (t191-split) at the year country node of growth collapses, market crashes and banking crises? And is any gain from the global level, from exposure, or from their interaction? The design was reviewed before registration, and the review's adjustments are all included.

**What exists.** Growth and market crashes read world gauges at the year node (Baa spread change, US curve, VIX change). These are one value per origin, so they move the level, not the ranking. Banking already reads world credit × openness, VIX × own credit and US curve × openness. No kind shares anything with another. Not done here, per the review: realized growth onsets as inputs (published about 18 months late), and the withdrawn relations.

**State S at each December origin t.** S is the equal-weight mean of four world gauges, each read as published at t (bnm.named):
1. the 12-month change in the US Baa-Treasury spread, sign +;
2. the 12-month change in log VIX, sign +;
3. the US curve 10y-3m, sign - (an inverted curve precedes recessions and crises);
4. world credit growth, the mean three-year change in credit to GDP over the countries with data (bnm.named/world-credit), sign +.

The sign of world credit is fixed from theory: rapid credit growth precedes financial crises and deep recessions (Schularick & Taylor 2012; Jordà, Schularick & Taylor 2013; Bluwstein et al. 2020 on global credit), and the three kinds are all financial-cycle outcomes.

How S is built:
- Each component is standardized on its own history to t with bnm.signals/history-standardizer: quarter ends from 1960, at least 20 quarter ends, capped at ±5.
- S is the mean of the four signed values, not standardized again.
- S is defined only when all four components are read at t. Where it is not defined, no residual model is fitted or applied, so the row keeps the base's p. It still counts in scoring, and coverage is reported.

**Exposure, two measures, each standardized across the countries observed at t** (the union of the three kinds' countries with a value):
- trade openness (trade/openness, as published, stale after 30 months), as banking reads it;
- log GDP per head (economy/gdp_per_capita at t-12, stale after 30 months), as bnm.named/nonlinear reads it.

A row missing either exposure keeps the base's p, and coverage is reported. Stage 1 must use exactly these transformations.

**Models**, each a rolling logistic with the base's issued p as offset (logit, clipped to [1e-6, 1 - 1e-6]). With all coefficients zero, every model is the base exactly. The terms are:
- **M0:** base only.
- **M1:** S, the level-only control, which cannot change ranking within an origin.
- **M2:** openness and income, the exposure-only control.
- **M3:** S, openness and income, the additive control.
- **M4:** M3 plus S × openness and S × income, the full ranking hypothesis.

Each of M1-M4 is fitted two ways:
- **Per kind:** separately for each kind, with an intercept.
- **Pooled:**
  - one set of slopes across the three kinds;
  - kind-specific intercepts;
  - rows weighted so each kind's training rows sum to the same total, matching the pooled score's equal kind weights;
  - row identity is (kind, country).

**Fitting.** At each December origin t, 2003-2022, a model is fitted on the rows from December origins 1990 onward whose label is known by t, each under its own kind's lb/label-known-at, and it is applied to t's rows. The fit is augur.logit/fit with ridge prior 1.0 on standardized slopes, intercepts free.

**Scoring** is on the base's rows: year, countries, December origins 2003-2022, as bnm.usability/year-rows reads them under the base's command. Each variant is paired with M0 on the same rows:
1. Log and Brier per kind and pooled, kinds equal (augur.score/paired-loss-2way, 400 reps, seed 1, 90%). Units are (kind, country), and origin years are drawn in common across kinds.
2. Within-origin AUC change, paired: model minus base, pooled by pairs, with 90% intervals from 2000 draws of origin years (seed 1), the same draws for every kind and variant.
3. p/rate and the usability grade.
4. Alerts at p ≥ 0.2, with a miss costing 4 false alarms: cost, hit rate and false-alarm rate per kind, and the paired cost change with an interval over the same draws.
Also reported: M4 against M2 and M4 against M3, as paired pooled log.

**Gate** (applied to M4 only; M1-M3 are controls). A fit (pooled or per kind) passes when all of these hold:
1. The pooled log gain's lower bound is above 0.
2. No kind's log interval lies wholly below 0.
3. The paired AUC change is above 0 in at least two kinds, and no kind's AUC interval lies wholly below 0.
4. No kind's alert-cost interval lies wholly above 0 (worse).
5. Market crashes' false-alarm rate does not rise, unless market crashes' cost interval lies wholly below 0.
6. Against M2, M4's pooled log gain has a lower bound above 0, so the shared state adds beyond exposure alone. Against M3, its point estimate is above 0, so the interaction adds beyond the additive model.
If both fits pass, the one with the higher pooled log is selected. Stage 1 enables all three kinds or none, with no subset chosen from the results.

**Routing.**
- *Per kind passes (and is selected):* stage 1 is a separate registration. The default design ports the pilot exactly, as a rolling residual model with the issued base forecast as offset; the fallback is a nested challenger (all existing inputs plus the S terms, against all inputs without them). No existing gauge group is removed or demoted, and group weights and per-kind forecasts are recorded, so any displacement of existing signals shows.
- *Pooled passes (and is selected):* a joint or partially pooled implementation is a new design, with its own time estimate. The separate-kind stage 1 is not run.
- *Only M1, M2 or M3 would pass, or nothing passes:* there is no evidence for exposure-loaded shared stress, and the shared-state layer is not built.

**Disclosure.** S, the exposures, the variants and the gate were chosen with 2003-2022 in view, the same years that are scored. A pass is a reason to build stage 1, and stage 1 (t192) would be another development-sample evaluation, not independent confirmation. Adoption evidence needs a forward issue or a locked block.

**Shared-state stage 0: result (4 December 2026; docs/studies/shared_state_pilot.clj, data/runs/logs/shared-state-pilot.txt).** The gate fails for both fits of M4, so under the routing the shared-state layer is not built.
- *M4 per kind:* pooled log -0.0960 [-0.1633, -0.0368]. Every kind's log interval lies wholly below 0. AUC falls for banking (-0.123) and market crashes (-0.119), wholly below 0. Market crashes' false alarms rise from 0.510 to 0.677.
- *M4 pooled:* pooled log -0.0739 [-0.1292, -0.0263]. Growth and market crashes lie wholly below 0. AUC rises only for growth (+0.017, within noise), and market crashes' false alarms rise to 0.631.
- *Against the controls:* M4 is worse than M2 (per kind -0.054, pooled -0.037, both wholly below 0) and no better than M3.
- *Controls:* every variant M1-M3 loses on pooled log as well.

*Disclosed reading, outside the gate.* The losses are as large for M1 (S only) as for M4, so most of the damage is not from the state. Each model has a free intercept, refitted at each origin. The state is defined only from December 1996, so the 2003-05 fits rest on 1996-2000 labels, and the intercept moves with whatever calibration error the base had on those few years. Growth's p/rate falls to 0.30-0.37 in every variant (base: inside the band). In effect this is the rolling intercept recalibration that bnm-3qh warned against, and the registered design included it.

Banking's AUC moves even under M1 because 8% of its rows lack an exposure and keep the base's p, while the rest shift together. So M1 is level-only only where coverage is complete.

A variant with the intercept fixed at 0 was not registered, and running it after these numbers would be a new, disclosed trial.

*Signal noted for item 4 (growth regimes).* Openness and income alone (M2) raise growth's within-origin AUC by +0.112 [+0.047, +0.170] per kind and +0.140 [+0.057, +0.220] pooled, while its log score falls through the intercept. This fits the review's finding that growth collapses hit different countries in quiet years and in global waves. It is evidence for item 4's design, not a result for this pilot.

## Market crash selectivity, stage 0 pilot (review item 5; registered 4 December 2026, before any code or number)

The user: "go", on the design posted for review. Market crashes' within-origin AUC on the base is 0.53, below the country's own crash history (0.61), and false alarms run at 51%. The question is whether a ranking-only correction improves selectivity without changing any origin's level. Calm-year level and wave timing are deliberately left alone, since earlier trials found that moving the level trades against the next wave (diagnosis of 22 November; t135, t136).

**Mechanism: a level-preserving re-ranking.** At each December origin t, 2003-2022:
1. A logistic is fitted (augur.logit/fit, ridge prior 1.0 on standardized slopes, intercept free) on market_crash's year country rows from December origins 1980 whose label is known by t (lb/label-known-at), with the base's issued p (t191-split) as offset, logit clipped to [1e-6, 1 - 1e-6].
2. It is applied to t's rows. Each origin's log odds then move by one constant c_t, found by bisection, so that the origin's mean p equals the base's mean p exactly. Only the order of countries within an origin can change.

**Inputs, nested:**
- **R1:** the country's market crash onsets in the ten years to t, as published at t (bnm.usability/history). It is never missing.
- **R2:** R1 plus four inputs the lattice already reads for the financial kinds' quarters (bnm.named/financial, as published): the 24-month share-price change, 12-month share-price volatility, their product, and the 3-year change in credit to GDP. Each is standardized across the countries observed at t. A missing value reads 0 (the origin's cross-country mean), and coverage is reported.

**Scoring** on the base's rows (bnm.usability/year-rows, December origins 2003-2022), each variant paired with the base:
- Within-origin AUC change (model minus base, pooled by pairs), with a 90% interval over 2000 draws of origin years (seed 1).
- Log and Brier (augur.score/paired-loss-2way, 400 reps, seed 1, 90%, units countries, one-year blocks).
- Alerts at p ≥ 0.2, with a miss costing 4 false alarms: cost, hit rate and false-alarm rate, and the paired cost change over the same draws.
- p/rate, which by construction equals the base's.
- R2 against R1: the AUC change and paired log.

**Gate.** R1 and R2 are judged separately. A variant passes when all four hold:
1. The AUC change's lower bound is above 0.
2. The log interval is not wholly below 0.
3. The alert-cost interval is not wholly above 0 (worse).
4. The false-alarm rate does not rise.
R2 is preferred only if it passes and its AUC change over R1 has a point estimate above 0. Otherwise R1 is preferred if it passes.

**Routing.** If one passes, stage 1 is a separate registration: an exact port as a residual re-ranking after the run, a trial of its own. No existing gauge group changes. If neither passes, item 5 closes as tested.

**Disclosure.** Market crashes have been tuned on 2003-2022 many times (t113-t136), and the inputs were chosen with that history known. This is a development-sample result, and adoption evidence needs the 2027-Q1 and later issues.

**Market crash selectivity stage 0: result (4 December 2026; docs/studies/market_selectivity_pilot.clj, data/runs/logs/market-selectivity-pilot.txt).** R2 passes all four conditions and is preferred. R1 fails.
- **R1 (history only):** AUC change -0.052 [-0.081, -0.015], with within-origin AUC 0.479 against the base's 0.531. Log -0.0054 [-0.0118, +0.0003]. Alert cost unchanged. Fails condition 1.
- **R2 (history and the four financial inputs):**
  - AUC change **+0.193 [+0.114, +0.277]**, with within-origin AUC 0.723 against 0.531;
  - log -0.0004 [-0.0355, +0.0398] and Brier -0.0032 [-0.0148, +0.0112], within noise;
  - alert cost **-0.200 [-0.321, -0.090]**, a gain;
  - hit rate 0.513 to 0.636, false alarms 0.510 to 0.377;
  - p/rate 1.36, as the base, by construction;
  - grade "ranking; history does as well" (not "not usable"; the over-history interval still reaches 0).
- **R2 against R1:** AUC +0.245 [+0.166, +0.325], so the gain is the financial inputs', not history's. Coverage: 3.80 of the 4 inputs on average on scored rows.

*Point-in-time reading, before stage 1.* Every input is read at t at its publication: share prices are market quotes, not revised and known at once, and credit carries the BIS quarterly lag (bnm.named). The labels count onsets after t only. A crash in progress at t shows in the run-up and volatility, as it would to a forecaster at t, and the market catalogue's 3-month known-lag concerns compiling the catalogue, not seeing prices. So no leak is known.

The size of the gain warrants a robustness check in stage 1's registration: the same re-ranking with every input read 3 months late (as --lead-delay tested --leading). If the gain is largely gone at 3 months, the signal is a crash already under way at the origin, which is real-time knowable but a different claim from selectivity.

*Routing.* Stage 1 is a separate registration: an exact port as a residual re-ranking after the run, as its own trial, with the 3-month-late check. Development sample only, as disclosed at registration.

**Market selectivity: design review received after the stage 0 result, and a corrected pilot (v2; registered 4 December 2026, before any v2 number).** A review of the design arrived after v1 had run. Its points are applied here as a correction, in the way bnm-15w corrected the usability scoring. v1's figures stay on record above. v2 decides the routing, and the stopping rule below applies to v2.

*Disclosed corrections to v1:*
1. **The weights claim was wrong.** The design said the year node puts about 95% of its weight on `up`. That came from the 22 November diagnosis of t133-base and does not hold for t191-split. At market crashes' year country node, 2003-2022, `up` averages 0.0001, while fiscal (0.518), base (0.263) and down (0.165) carry the weight. The problem is not that the year node follows the quarter nodes.
2. **v1's shift used the wrong rows.** v1 computed each origin's shift c_t over labelled rows only. In real time it has to be over every year country row issued at the origin, resolved or not.
3. **v1 trained on the wrong labels.** It used the scored labels, which are at risk as published. Under t191-split, market crashes learn on the final at-risk set.
4. **v1 could learn from wave timing.** Its slopes could pick up between-origin wave timing, because features were not centred within each origin.

*v2, otherwise as registered for v1:*
- **Training rows:** market crashes' learning rows. At each origin t' from 1980, lb/onset-target on the base's catalogue (which carries :at-risk-train-final) gives the label learned, and rows marked :learn false are dropped. Each row is used once its lb/label-known-at is by t.
- **Within-origin fitting:** features (history, and for R2 the four financial inputs as standardized for v1) are centred within each training origin over that origin's training rows. The offset is the base's logit and the intercept is free. Slopes therefore come from differences within each origin.
- **Prediction:** at t, features are centred over every issued year country row at t (from forecasts.tsv, labelled or not). The slopes are applied, then c_t is set by bisection so the mean p over those same issued rows equals the base's.
- **Missing values** read 0 after standardization (the cross-country mean). Coverage of each R2 input on scored rows is reported per input.
- **Scoring rows:** the base's scored rows (bnm.usability/year-rows), as for v1.

*Added evaluations, all fixed before scoring:*
- **Waves.** A wave origin is one whose onset rate on the scored rows is at least 1.5 times the mean rate over 2003-2022 (R4's rule). A post-wave origin is the year after a wave origin that is not itself a wave. Every other origin is calm.
- **AUC by regime:** within-origin AUC change on non-wave origins (calm and post-wave together), with an interval over draws of those years.
- **Alerts by regime:** false-alarm rates on calm and on post-wave origins.
- **History benchmark:** within-origin AUC against raw history (bnm.usability/history) on the same rows, for the base and the variant.
- **Better constant rule:** alert cost against the cost of never or always alerting, whichever is lower.

*Gate for v2.* A variant passes when all of these hold:
1. The AUC change's lower bound is above 0.
2. The non-wave AUC change's interval is not wholly below 0.
3. The log interval is not wholly below 0.
4. The alert-cost interval is not wholly above 0.
5. The false-alarm rate does not rise.
R2 beats R1 if its paired AUC change over R1 is positive and its log interval over R1 is not wholly below 0, on identical rows. A passing variant is a **selectivity fix** if its within-origin AUC is at least history's (point estimate), and a **partial result** otherwise.

*Stopping rule.* If neither R1 nor R2 passes, market-crash tuning on 2003-2022 stops entirely. No further transforms, interactions, feature substitutions or weighting variants are tested on these years until forward evidence, a new target or new information is available. If one passes, stage 1 is the exact registered port, with no tuning between pilot and port.

*Stage 1 coherence boundary, recorded now.* An exact post-run port changes only year country probabilities. It does not update quarter forecasts, aggregates (subregion, region, world) or internal states read by other nodes. Holding each origin's mean country p does not hold its probability of any crash. Stage 1 would be registered as a year country output correction, with aggregate coherence out of scope unless decided separately.

**Market selectivity v2: result (4 December 2026; docs/studies/market_selectivity_v2.clj, data/runs/logs/market-selectivity-v2.txt).** R2 passes all five conditions, beats R1, and is a **selectivity fix**: its within-origin AUC is above history's. R1 fails.

The rows: 2,162 issued year country rows from 1980, of which 1,372 are learning rows, and 831 scored rows. Coverage of R2's inputs: run-up, volatility and their product 100%, credit 79.7%. The waves are 2006, 2007 and 2008, the post-wave year 2009, and the other 16 origins are calm.

- **R1 (history only):** AUC change +0.015 [-0.015, +0.038], failing condition 1, and below history's 0.623.
- **R2 (history and the four financial inputs):**
  - AUC change **+0.208 [+0.131, +0.290]**, within-origin AUC 0.739 against the base's 0.531 and history's 0.623;
  - non-wave AUC change **+0.197 [+0.112, +0.285]**;
  - log +0.0134 [-0.0184, +0.0463] and Brier +0.0037 [-0.0061, +0.0154], within noise;
  - alert cost **-0.206 [-0.313, -0.106]**: the variant's 0.570 is below the better constant rule's 0.741, which the base's 0.776 is not;
  - hit rate 0.513 to 0.617, false alarms 0.510 to 0.352, calm-year false alarms 0.515 to 0.349, no post-wave alerts either way;
  - grade "ranking";
  - p/rate 1.29 (base 1.36): the mean is held over every issued row, labelled or not, so the scored rows' mean differs a little, as the correction intended.
- **R2 against R1:** AUC +0.193 [+0.118, +0.277], log +0.0122 [-0.0196, +0.0448].

*Reading.* The selectivity gain holds after the review's corrections (learning rows, within-origin fitting, shift over all issued rows), and it holds in calm years, not only in the 2006-08 wave. It is the financial inputs', not history's. It is still a development-sample result (market crashes tuned on 2003-2022 since t113).

*Routing.* Stage 1 is a separate registration: the exact port of v2's R2 as a year country output correction, with aggregates out of scope as recorded, and with the 3-month-late check. Under the stopping rule, there is no tuning between pilot and port.

## t192-rerank: market crash re-ranking as a year country output correction (stage 1; registered 4 December 2026, before any code or run)

The user: "go", on the stage 1 design posted for review. This is the exact port of v2's R2, with no tuning between pilot and port (the stopping rule).

**The change.** A new namespace, bnm.market-rerank, behind `--market-rerank true`, applied after the run where --recalibrate-intercept already runs (bnm.world-run). At each December origin t from 2003, market crashes' year country forecasts are re-ranked:
1. The fit uses learning rows (December origins from 1980; the label from lb/onset-target, :learn false dropped) whose lb/label-known-at is by t.
2. Features are R2's: the published history, and the 24-month run-up, 12-month volatility, their product and the 3-year credit change, each standardized across the catalogue's countries observed at t, a missing value reading 0. They are centred within each origin.
3. The fit is augur.logit/fit with ridge prior 1.0, intercept free, and the base's logit as offset.
4. The slopes are applied to every year country row issued at t, centred over those rows. One shift then holds their mean p at the run's own.

**Scope (the coherence boundary).** Only market crashes' year country probabilities at December origins from 2003 change. Quarter forecasts, aggregates, internal states and every other kind are untouched, and an origin's probability of any crash is not held.

**Tests first.**
1. With all slopes at zero, the output equals the input.
2. Each origin's mean p over issued rows is held to 1e-12.
3. Only market year country rows at December origins from 2003 change.
4. Changing a label known only after t leaves origin t unchanged.
5. A constant added to every country's feature at an origin changes nothing.
6. The flag is refused unless market crashes are run.
The full suite must pass.

**Run t192-rerank:** the base's command (bnm.ledger/command, end 24311) plus `--market-rerank true`, from the bnm-pub worktree at the commit that adds it.

**Identity checks, before any score.** Any difference stops the trial and is diagnosed.
- The other 12 kinds are byte for byte t191-split's.
- Market crashes' rows other than year country rows at December origins from 2003 are byte for byte t191-split's.
- Market crashes' year country p equal v2's R2 to 1e-12 on 2003-2022.

**Scoring.** v2's evaluations on t192-rerank's own output (expected to equal v2's), plus bnm.alerts and bnm.usability.

**3-month-late check** (an interpretation label, not a gate). The same re-rank with every input read 3 months late, scored as v2.
- If it keeps at least half of R2's AUC gain over the base, the claim is "selects countries at risk".
- If not, the claim is "spots crashes under way": knowable in real time, but a smaller claim.
The label goes in the result.

**Decision.** The user's. The guide is v2's gate (met) and the identity checks. If adopted, the base command gains the flag by the t191-split procedure (a recorded repro, then the ledger move). This is a development-sample result, and the first forward evidence is the 2027-Q1 scoring.

**t192-rerank: result (4 December 2026, 19:53-20:46 at c7cfe46; data/runs/logs/t192-rerank-run.txt, t192-rerank-scores.txt, t192-rerank-alerts.txt, t192-rerank-late.txt).**

*Identity checks: all hold.*
- The other 12 kinds are byte for byte t191-split's.
- Market crashes' rows other than year country rows at December origins from 2003 are byte for byte.
- Market crashes' year country p equal v2's R2 exactly: maximum difference 0.0 over the 940 rows of 2003-2022. The December 2023-2025 origins are re-ranked too, as registered.

Disclosed from the build: test 5 (a common shift changes nothing) holds to 1e-6, not 1e-9. The 2e-9 differences are augur.logit/fit's Newton stopping tolerance, and the comment in the test says so.

*Scores against t191-split, market crashes, 2003-2022:*
- Within-origin AUC 0.739, against 0.531.
- Log +0.0134 [-0.0181, +0.0428] and Brier +0.0037 [-0.0076, +0.0140], within noise. Pooled over all kinds: log +0.0010 [-0.0014, +0.0033].
- Alert cost 0.570 against 0.776, dcost **+0.206 [+0.102, +0.337], a gain**, and below the better constant rule (0.741). Hit rate 61.7%, false alarms 35.2%.
- Pooled alert cost over all kinds: +0.016 [+0.007, +0.027], a gain.
- Grade "ranking", with log skill +0.073 and p/rate 1.29.
- Episodes unchanged: 2007 and 2008 caught, 2006 missed (mean p 0.147 against 0.156).
- *Correction, written after this result.* As first written, this line quoted bnm.alerts' R4 note (0.478 against 0.332) as if it were this run's figure. That note was a fixed table from 28 November, so it did not describe this run. Computed from the rows: on origins 2013-22, market crashes' alerts cost 0.669 in t191-split and 0.478 in t192-rerank, against 0.347 for never alerting. The re-rank cuts that decade's cost by 0.191, but alerts there still cost more than never alerting. Matching the old table's 0.478 is a coincidence.
- *Bug fixed:* bnm.alerts' R4 note now computes the cost and the never-alerting cost from the run's own 2013-22 rows (test first, in alerts_test), and the alerts log is regenerated.

*3-month-late check:* with every input read 3 months early, the AUC change is +0.168 [+0.100, +0.240], 80% of the on-time +0.208. By the registered label, the claim is **"selects countries at risk"**.

*Decision.* The user's. The guide (v2's gate and the identity checks) is met. Development sample only, and the first forward evidence is the 2027-Q1 scoring.

**Base move to t192-rerank (registered 4 December 2026, before the check).** The user: "adopt". The steps are as for t191-split.
1. **Byte-for-byte check, recorded as an issue runs it.** Run the base's command (bnm.ledger/command, end 24311) plus `--market-rerank true` into data/runs/t192-rerank-repro, under `bnm.ledger/recording`, from the worktree bnm-pub at the commit that adds the bnm.alerts R4 fix on top of c7cfe46. That fix changes no forecast, but it is under the ledger's code paths, so base-code has to include it. All 13 forecasts.tsv must equal t192-rerank's. The files it opens go to data/runs/logs/t192-rerank-repro-inputs.edn. Expected: the same 69 inputs with the same hashes, since the re-rank reads data/slow/series.tsv and variables.tsv, which are already inputs.
2. **If they are equal,** bnm.ledger moves (ledger test first): `base` "t192-rerank", `base-code` that commit, `base-files` t192-rerank's 13 sha256s, and `command` with the flag. `inputs` and `base-inputs` stay as recorded. Then the full suite and the docs: HANDOVER, PHASE-CHANGES (the thirty-sixth note to L1), TRIALS and the bd memory. Any other difference stops the move.
3. **If any kind differs,** the base stays t191-split and the difference is diagnosed.

**Result, 4 December 2026.** t192-rerank-repro, recorded at a1bfd89 from bnm-pub, equals t192-rerank byte for byte on all 13 kinds and read the same 69 inputs with the same hashes as `bnm.ledger/base-inputs`. bnm.ledger moved: `base` t192-rerank, `base-code` a1bfd89, `base-files` with market crashes' new sha256 (77efeb66…), `command` ending `--market-rerank true`. The base of record is t192-rerank (the thirty-sixth note to L1).

## Growth regimes as a forward-only shadow (review item 4; registered 4 December 2026, before any code or number)

The user: "forward". t192-rerank stays as it is for 2027-Q1, so the first out-of-sample evaluation is clean. Growth regimes are registered as a forward-only shadow. Nothing is retuned on 2003-2022 (step 2h's stopping rule stands), and nothing is adopted unless the prospective gate below passes. The draft was reviewed (pasted review, 4 December). It corrected the resolution dates, which I had put six months early because I used the lattice's default 12-month lag instead of growth's 18 (bnm.economic-events/catalogue). It also tightened the inference, applied the gate to G2 on its own, pinned G2's terms and added the manifest. All of that is folded in below.

**What stays fixed.** The 2027-Q1 issue, bnm.ledger and the base are untouched. The shadow never feeds an issue. **No historical score:** neither variant is scored on any origin before December 2026, not even as a diagnostic. Fitting on resolved history is allowed; choosing between specifications on it is not. Code checks on history are identity checks only (origin mean held, other rows unchanged), and they print no score.

**Variants (two only).** Both are applied with bnm.market-rerank's `rerank`, unchanged: growth collapses' year country rows at the December origin, with the issued t192-rerank p as the offset. Features are centred within each origin, augur.logit/fit has prior 1.0, and one shift holds the origin's mean p over every issued row. The learning rows are growth's under lb/onset-target (`:learn false` dropped), from December origins 1980 on, with known-at ≤ t. Quarter rows, aggregates and the other 12 kinds are untouched.
- **Country features at origin t,** each standardized across growth's catalogue countries observed at t (mean 0, population sd 1), with a missing value reading 0:
  - *income:* log of `economy/gdp_per_capita` read at t − 12 (stale 30);
  - *openness:* `trade/openness` read at t (stale 30).
  - Both are read as the shared-state pilot read them, except that income is logged; the pilot standardized the level. Logged is fixed here, without a score.
- **World gauges at origin t,** read point in time by bnm.named/leading:
  - *baa12:* the 12-month change in the US Baa-Treasury spread (FRED BAA10Y, `finance/spread_baa`);
  - *vix12:* the 12-month change in the log VIX (`finance/vix`);
  - each stale after 3 months.
  - Each is standardized by its mean and population sd over the December origins from 1980 to t at which it is observed (training-only, rolling). A gauge missing at t (the VIX before 1990, or a stale value) reads 0, so its interactions are 0 at that origin.
- **G1 (regime-blind):** [income, openness].
- **G2 (regime-dependent):** [income, openness, income × baa12, income × vix12, openness × baa12, openness × vix12], where each product uses the standardized values. A gauge is common to an origin, so its own effect is a common shift that the centring and the mean hold remove. The products give each country feature a slope that moves with world stress.
- **Disclosed:** both forms were motivated by development-sample results. G1's two features come from the shared-state pilot's M2 (growth within-origin AUC +0.112 on 2003-2022). G2's interaction form comes from the review's reading that quiet years and global waves hit different countries (step 2d A's regime-dependent inputs, t184-quiet and t185-quiet-level). This is why both are judged only forward.

**Issuance.** At each December origin from December 2026 through December 2028, the shadow is run on the issued base run after that January's refresh (the first is bnm-ewf's run for 2027-Q1). Its files go to `shadow/growth-regimes/<YYYY>-12/` in the repository, never under `registered/`. Each origin gets a manifest, `manifest.edn`, holding:
- the code commit and the feature specification (this section, the variant's term list and the functions that compute it);
- the base command, and the base run name that supplied the offset (t192-rerank's command at that end);
- the input filenames and sha256s;
- the shadow output filenames and sha256s;
- the origin and the creation timestamp.

The manifest's sha256 is recorded in this file and committed before any of the origin's outcomes are published. A later implementation that does not reproduce a recorded output byte for byte is not the shadow.

**When outcomes resolve.** Under lb/label-known-at with growth's 18-month known lag, the year windows (24 months from the origin) resolve as follows:

| Origin | Window closes | Resolves |
|---|---|---|
| December 2026 | December 2028 | June 2030 |
| December 2027 | December 2029 | June 2031 |
| December 2028 | December 2030 | June 2032 |

A determination is made only when lb/label-known-at, on the catalogue edition then, says an origin's labels are known. A WDI edition floor can delay a year further. The calendar date alone never advances the gate.

**Signs.** For every difference, positive is better:
- AUC: candidate − base.
- Log score and alert cost: base − candidate.
- False-alarm rate: base − candidate.

Alert cost is (4 × misses + false alarms) / rows at p ≥ 0.2. The false-alarm rate is the share of non-onset rows at p ≥ 0.2.

**Inference.**
- A country-block bootstrap: 2000 draws, seed 1, with the same country draw used across all three origins.
- The 90% intervals are **conditional on these three origins**. The windows overlap and share any global wave, so the intervals are not a generalization over time.
- Within-origin AUC is pooled by pairs (bnm.usability/origin-pairs, pooled-auc).
- The gate script is written and committed with the shadow code, before any shadow output.

**Gate, at the full determination (expected June 2032).** It is judged against t192-rerank on the same rows: growth's year country rows at the three origins, scored as the base scores them (at risk as published).
- **G1 passes only if all of these hold:**
  - (a) pooled within-origin AUC change: the interval's lower end is above 0;
  - (a′) the AUC change's point estimate is above 0 in at least two of the three origins;
  - (b) the log-score change's interval is not wholly below 0;
  - (c) the alert-cost change's interval is not wholly below 0;
  - (d) the false-alarm rate does not rise (point estimate ≥ 0).
- **G2 passes only if all of these hold:**
  - G1 passes;
  - G2 itself meets (a)-(d) against t192-rerank;
  - G2 − G1's pooled AUC change has an interval whose lower end is above 0.
- **Reported in every case:**
  - each origin's AUC change separately, plus hit and false-alarm rates for base, G1 and G2;
  - a descriptive comparison of December 2026 with December 2028, whose windows do not overlap. That comparison is a check only: it is neither a variant nor a way to rescue a failure.
- **If G1 fails:** the result is **"no prospective evidence established"**. With three origins and perhaps 40-60 collapses the power is low, so a failure does not show that regimes do not exist. The experiment still closes exactly as registered: no rescue variants, and no further growth-regime work scored on these origins.
- **If a variant passes:** it becomes a candidate, and adoption is the user's call.

**Interim (expected June 2030).** When the December 2026 origin's labels are known, its numbers are reported descriptively only. There is no adoption, and no change to G1, G2, the gate or the code.

**Build (no scoring of history).** Test first:
1. `bnm.growth-shadow`: the features above, G1 and G2 options for `bnm.market-rerank/rerank`, and identity tests (the origin mean is held, only growth's December year country rows change, and G2 reduces to G1 when the gauges read 0).
2. A shadow issue tool that writes the outputs and the manifest.
3. The gate script, docs/studies/growth_shadow_gate.clj, which refuses to run until lb/label-known-at says the origins are known.

**Built (4 December 2026; bnm-dmp).** Tests were written first (bnm.growth-shadow-test, 9 tests, in both runner lists).
- `bnm.growth-shadow`: the registered features, G1 and G2's options for `bnm.market-rerank/rerank`, `shadow-rows`, and `gate` (checks (a)-(d), G2 judged alone and against G1, a country-block bootstrap with the same draw across origins).
- `bnm.growth-shadow-issue`: writes `shadow/growth-regimes/<YYYY>-12/shadow.tsv` and `manifest.edn`. It records every file read under bnm.ledger/recording, refuses an origin before December 2026 and refuses to overwrite an issued origin.
- docs/studies/growth_shadow_gate.clj refuses until lb/label-known-at says the labels are known, and until each shadow.tsv matches its manifest. Run today, it refuses: December 2026's labels are known from month 24365 (June 2030).
- *Identity and coverage check on real data, no score* (docs/studies/growth_shadow_identity.clj, at December 2025, which is never issued): 171 year country rows. Income is observed for 168 of them and openness for 154. Baa is observed at 39 of the 46 Decembers 1980-2025 and the VIX at 35. Both variants hold the origin's mean p and give finite p on every row.
- *Noted while testing, consequence of check (d) as registered:* a base that issues almost no p ≥ 0.2 has a false-alarm rate near 0, so any re-rank that lifts some countries above 0.2 fails (d). That is what (d) asks for. It is recorded here so a failure on (d) at the gate is not read as a surprise.

## Open problems: reconciliation and the t192-rerank status audit (plan approved 5 December 2026)

The user approved a four-step plan after a pasted review: (1) reconcile the record, (2) measure t192-rerank, (3) fix the live correctness bugs, (4) keep modelling changes forward-only. The review made five changes:
- every open or in-progress P1 correctness bead is reconciled, not only the three I had listed;
- the audit measures usefulness as well as calibration;
- step 3 runs one combined candidate plus pre-registered single-fix arms, kept for attribution;
- the step 3 gate is "adopt unless clearly worse";
- bnm-1hu uses rule (b).

No pre-2003 skill check is used anywhere: 1975-2002 has already shaped directions (step 2d) and level analyses. Earlier data serves only implementation and point-in-time sanity checks.

**Step 1, reconciliation (5 December 2026).** Every open and in-progress P1 correctness bead was checked against t192-rerank's command and code.
- *Closed as fixed in the base:*
  - bnm-7yg.8.3.5: releases fixed 3 December; the recession flag on first prints came with t189-fp.
  - bnm-56c.26: no p = 0.5 country year row at any December origin from 1982. Food has none at all; protest and violence have them only in 1980-81, before their data.
  - bnm-09t: scoring as published came with t191-split; the training split was the user's decision.
  - bnm-96j: `--at-risk catalogue`.
  - bnm-9fg: `:flow-std :stable` and `--gauge-std stable`.
  - bnm-jnw: `:discount-from :data`.
  - bnm-x6o: wdi-reader reads each series at its own publication lag, with no switch.
- *Merged:* bnm-zkb into bnm-56c.15 (market crashes' level).
- *Carried forward:*
  - step 3 (live code bugs): bnm-93n, bnm-56c.34 and bnm-1hu;
  - step 2 then step 4 (modelling): bnm-1dw, bnm-56c.15, bnm-g5t.29, and bnm-11y (its standardizer cause is fixed by `--lead-std history`; the zero weight that remains is the averaging's pooling of level and ranking).
- *Raised for the user:* bnm-suj (P2). Banking's catalogue has no crisis ends, so mid-crisis rows are scored as non-onsets. It is a live correctness bug and its flag is off (t127 failed, before many later fixes). Whether it joins step 3 as a fourth arm is the user's call.

### Step 2: status audit of t192-rerank (registered 5 December 2026, before any number)

This is a read-only audit. It has no variants and adds no breakdowns after the numbers are seen. Tool: docs/studies/status_audit.clj; output: data/runs/logs/status-t192-rerank.txt.
- **Rows.** Every kind's year country rows at December origins 2003-2022, scored as the base scores them (at risk as published: the y column of forecasts.tsv), with bnm.benchmarks' benchmarks (bnm.usability/year-rows).
- **Calibration:**
  - p/rate;
  - the correlation over the 20 origins between the origin's mean p and its rate (bnm-1dw's measure);
  - quintiles of p pooled over all rows, each with its mean p and rate, and whether the rate rises across the quintiles.
- **Scores against benchmarks** (positive means better): log and Brier gain over causal climatology (`:rate`, the level's past rate known at the origin) and over the place's own history (`:clim`, its own past rate smoothed toward the level's).
- **Ranking:** within-origin AUC (pooled by pairs) and pooled AUC, reported separately; history's within-origin AUC beside them.
- **Alerts at p ≥ 0.2,** cost (4 × misses + false alarms) / rows:
  - the model's cost against never alerting and always alerting;
  - the change against the better of those two constant rules;
  - hit rate and false-alarm rate.
- **By origin regime,** fixed by the R4 and market v2 rule. A wave origin's rate on the scored rows is at least 1.5 times the kind's 2003-2022 mean. A post-wave origin is the year after a wave that is not itself one. Calm origins are the rest. For each set: within-origin AUC, log gain over climatology and alert cost.
- **Intervals:** an origin-block bootstrap (bnm.usability/draws over origin years, 2000 draws, seed 1), 90%. Country rows are not counted as independent.
- **Use.** This tells which of bnm-1dw and bnm-56c.15 are still live, and where, and routes the step 4 slate. It is not an adoption test and produces no candidate.

**Step 2 result (5 December 2026; docs/studies/status_audit.clj at 3442375's successor, data/runs/logs/status-t192-rerank.txt).** As registered. 90% intervals over origin blocks. Gains are positive when better.

| kind | p/rate | mean p vs rate r | within-origin AUC | log gain vs climatology | vs own history | alerts vs better constant | hit / false alarms |
|---|---|---|---|---|---|---|---|
| conflict | 0.94 | +0.17 | 0.912 [0.895, 0.927] | +0.109 [+0.090, +0.128] | +0.041 [+0.025, +0.057] | +0.159 [+0.119, +0.201] | 0.60 / 0.075 |
| war | 1.43 | -0.09 | 0.914 [0.888, 0.937] | +0.036 [+0.026, +0.046] | +0.020 [+0.010, +0.030] | +0.016 [+0.001, +0.033] | 0.37 / 0.024 |
| coup | 0.90 | +0.17 | 0.877 [0.861, 0.893] | +0.056 [+0.050, +0.061] | +0.066 [+0.059, +0.072] | +0.045 [+0.031, +0.062] | 0.32 / 0.015 |
| violence | 1.19 | +0.67 | 0.826 [0.801, 0.853] | +0.076 [+0.069, +0.084] | +0.064 [+0.050, +0.078] | +0.071 [+0.051, +0.091] | 0.46 / 0.086 |
| protest | 1.32 | +0.10 | 0.828 [0.784, 0.871] | +0.025 [+0.018, +0.032] | +0.007 [+0.001, +0.014] | +0.024 [+0.012, +0.037] | 0.41 / 0.027 |
| inflation | 0.74 | +0.24 | 0.816 [0.788, 0.847] | +0.011 [+0.009, +0.013] | +0.016 [+0.011, +0.022] | 0 (never alerts) | 0 / 0 |
| banking | 1.34 | -0.15 | 0.736 [0.638, 0.798] | +0.006 [+0.002, +0.009] | +0.030 [+0.019, +0.042] | 0 (never alerts) | 0 / 0 |
| currency | 1.39 | +0.20 | 0.736 [0.693, 0.776] | +0.016 [+0.007, +0.025] | +0.001 [-0.011, +0.014] | +0.006 [-0.006, +0.018] | 0.15 / 0.017 |
| market | 1.29 | +0.50 | 0.739 [0.659, 0.834] | +0.073 [-0.044, +0.191] | +0.136 [+0.014, +0.263] | +0.171 [-0.176, +0.338] | 0.62 / 0.352 |
| sovereign | 1.02 | +0.19 | 0.649 [0.608, 0.696] | +0.005 [+0.003, +0.007] | +0.031 [+0.023, +0.040] | -0.001 [-0.002, -0.000] | 0 / 0.001 |
| food | 1.04 | +0.24 | 0.650 [0.607, 0.703] | +0.026 [+0.001, +0.048] | +0.091 [+0.038, +0.147] | +0.056 [-0.118, +0.166] | 0.52 / 0.339 |
| fiscal | 1.07 | +0.08 | 0.572 [0.545, 0.601] | +0.006 [-0.016, +0.027] | +0.024 [-0.001, +0.047] | +0.050 [-0.038, +0.110] | 0.80 / 0.687 |
| growth | 0.87 | +0.39 | 0.460 [0.383, 0.516] | +0.032 [-0.026, +0.112] | +0.084 [+0.014, +0.185] | +0.081 [-0.041, +0.277] | 0.28 / 0.048 |

*Regimes* (within-origin AUC; alert cost against the better constant rule):
- Growth ranks backwards outside waves: calm 0.386 and post-wave 0.386, waves 0.498.
- Market crashes' alerts cost more than the better constant in waves (1.319 against 0.133: crashes missed) and in calm years (0.443 against 0.298: false alarms).
- Food's alerts in waves cost 1.055 against 0.543.
- Fiscal ranks at chance in waves (0.490).
- Conflict, war, coup, violence and protest beat the constant rule in every regime set, except protest's post-wave (0.074 against 0.072) and war's calm (0.088, equal).

*Reading, for routing only:*
- **bnm-1dw is no longer live as filed.** No kind's origin mean p now runs against its rate. The filed figures were -0.28 to -0.64. Now banking is -0.15 and war -0.09, which is noise over 20 origins (the r sd is about 0.22). Sovereign, inflation, currency and coup are now positive.
- **bnm-56c.15 has narrowed.** Every p/rate is inside 0.67-1.5. Five kinds over-forecast by 1.3-1.4 (war, currency, banking, protest, market). Market crashes' top quintile issues 0.60 against a rate of 0.41. Growth's quintiles are not monotone.
- **Currency crises add nothing over the country's own history on probability** (log gain +0.001 [-0.011, +0.014]), though they rank above it (0.736 against 0.648). The usability grade said "probabilities", which held against climatology.
- **Sovereign defaults' rare alerts cost slightly more than never alerting** (-0.001, wholly below 0): 0.1% false alarms and no hits.

### Step 3: the live correctness bugs, five runs (registered 5 December 2026, before any code or run)

The user approved the step 3 design after a second pasted review ("approved for registration"). It closed bnm-1dw, kept bnm-56c.15 open in its narrowed form, approved the step 4 slate and added bnm-suj as a fourth fix. The review's amendments A-C are folded in. The user approved an augur release for rule (b) ("push a new augur release as needed").

**The fixes,** each test first:
1. **bnm-56c.34, standardizer start by origins.** `:flow-std-min-origins 10` comes back from bnm.lattice/withdrawn-keys at the already registered value, 10, which is not tuned. A flow input reads 0 at a node until the node has seen 10 origins, counted as origins and not rows. The current refusal test (lattice_test, t-withdrawn) is replaced by tests of the gate.
2. **bnm-93n, frailty's first origins.** Until a node's frailty has filtered its first origin, the shared state is issued and learned at an uninformed prior (mean 0, the frailty's prior variance) instead of the grid's tie-break choice with sd 0. After that, frailty is unchanged.
3. **bnm-1hu, rule (b): common-support comparison, in augur.dynamic's averaging (a new augur release).**
   - **Liveness.** A model is live at a period when it had input at issue time: its group's inputs were present for the rows issued then. Liveness is never inferred from a model's weight.
   - **Pairwise records.** For models j and k, D_jk is the forgetting-discounted sum of (log score of j - log score of k), and n_jk the discounted count of scored rows, over periods when both were live. A pair with no shared live period contributes no observation.
   - **Scores.** s minimizes the sum over pairs with n_jk > 0 of n_jk (s_j - s_k - D_jk)^2, with the base model's (always live) s fixed at 0. When every model is live at every period, D is consistent and s is each model's discounted log score relative to the base, which is what the weights are now.
   - **Weights.** In log space, log w_k = log prior_k + s_k, normalized by log-sum-exp. The existing recovery floor is kept: w ← (1 - 1e-6) w + 1e-6 / n, so a weight never underflows to a share it cannot recover from.
   - **Byte identity.** While every model has been live at every period so far, the existing update runs unchanged, so all-live nodes give byte-identical weights.
   - **No live period yet.** A group with no live period has no pairwise observation and stays at its prior share. The always-live base keeps the comparison graph connected.
   - **Tests (augur):**
     - all-live invariance (byte-identical);
     - a late informative group gains weight within its first years live;
     - a late noise group gains none;
     - recovery after a severe early loss through the floor;
     - a pair with zero shared origins contributes nothing;
     - a group with no live periods stays at its prior while the base keeps the graph connected.
   - In bnm the rule is the spec key `:common-support true`.
4. **bnm-suj, banking crisis spans.** `--banking-spans true` comes back, as it stood before the streamlining (ea8b5df). Each banking crisis is busy from onset to end, read from data/derived/banking-spans.tsv, in the lattice's own catalogue and the scoring catalogue. That file's sha256 goes into the recorded inputs.

**Runs,** one at a time from the bnm-pub worktree at the commit that holds all four fixes. Each run is t192-rerank's command plus:

| run | adds | kinds allowed to change, and how |
|---|---|---|
| t193-34 | `:flow-std-min-origins 10` in `--set` | any of the 13: flow inputs read 0 at a node's first 9 origins |
| t193-93n | the frailty first-origin prior (spec key, named at build) | any kind whose nodes carry frailty (the base's `:frailty {}` and the `--kind-set` frailty entries); others byte-identical |
| t193-1hu | `:common-support true` | any kind whose averaged nodes have a group that goes live after the node's first origin; nodes with every group live throughout give byte-identical weights |
| t193-suj | `--banking-spans true` | banking_crisis only; the other 12 byte-identical to t192-rerank |
| t193-fixes | all four | the union; the other 12 kinds byte-identical to the same command without `--banking-spans` |

**Scoring.** Every run is scored against t192-rerank: `bnm.links --folds` (folds 2003-06, 2007-09, 2010-12, 2013-19, 2020-22), pooled Brier and log, alerts at p ≥ 0.2 (bnm.alerts) and within-origin AUC, for year country rows at December origins 2003-2022.
- **Banking under spans (amendment A):** t192-rerank's forecasts are rescored on the arm's spanned at-risk rows only. These are the rows the arm issues and scores, with its labels; spans only remove mid-crisis rows, so no kept row's label changes. Folds, proper scores, AUC and alert cost are all computed on those identical rows.

**Gate: adopt unless clearly worse,** fixed now. A run is clearly worse if any of these hold:
- (i) it fails the fold rule as amended 18 and 20 November and dominance does not override (bnm.links/fold-verdict, dominance-verdict);
- (ii) its pooled alert-cost change interval lies wholly below 0;
- (iii) a kind or mechanism outside its row of the scope table changes.

A pooled gain is not required: neutral is acceptable for a correctness fix.
- **t193-fixes is the candidate.** The four single-fix arms are for attribution only, and no arm is chosen by its score.
- **If t193-fixes is clearly worse,** the arms say which fix did it. Any recombination is a new registered run.
- **Adoption** is the user's call and takes effect only after the 2027-Q1 issue, which stays on t192-rerank.

**Step 3 amended (5 December 2026, before any t193 run; the user: adopt the leader form, after a pasted review).** The registered rule (b) failed its own planted test and is replaced.
- *The failed form, disclosed:* least squares on the pairwise sums with the base's score fixed at 0. In the planted test (a strong early model leads the base for 40 periods, then a slightly better model goes live), five periods after entry the late model's weight was 2.5e-7 under it, against 0.025 under the posterior and 0.9998 under the leader form. Its comparisons chained through the always-live base, so the leader's 45-period record against the base still counted against a newcomer measured over 5. The error was mine, in the registered formula; the test caught it before any run.
- **The leader form (replaces the registered weights; everything else in the rule (b) entry stands):**
  - The leader is the model with the largest discounted record against the base.
  - A model's log weight is its log prior plus its discounted log-score difference against the leader over the rows both were live.
  - If the two share no row, it goes through the base: (its record against the base) + (the base's against the leader). A model never live therefore keeps its prior's ratio to the base.
  - Weights are normalized in log space, with the 1e-6 floor.
  - Unchanged: issue-time liveness, byte identity while every model is live on every row, and a pair with no shared rows contributing nothing.
  - augur refuses any `:form` but `:leader`, and the least-squares code is removed.
- *Tests (augur v0.28.0, 0dcc256; 254 tests, 0 failures):* the six registered, plus a leader changing hands (finite normalized weights, then direct comparison with the new leader, exact to 1e-12) and the exact no-overlap fallback.
- *Variance, disclosed (the reviewer's check, 20 fixed seeds of the planted test):* the late model's weight five periods after entry ranged from 0.0016 to nearly 1.0. At twenty periods, 3 of 20 were below 0.25. Five periods is little evidence. No stabilizing parameter is added: that would be unregistered tuning. The t193 harm gate is the check on the practical effect.
- *Scope, found while wiring:* in the lattice a node's parent, contradiction and feedback groups read nothing until the node is informed. They are dormant at its first origins, so almost every node takes the common-support path, not only those with late data groups. t193-1hu's scope row stands (any kind may change), and its parenthetical about all-live nodes is in practice empty. bnm's test checks the wiring instead: a group live with no scored row yet carries the base's weight exactly.
- *bnm-93n, named at build:* the existing `:frailty {:start :prior-predictive}`, the grid's prior predictive (mean 0, its variance the grid's weighted prior variance). It goes in `--set`'s `:frailty` and in banking's `--kind-set` `:frailty` entry, since a kind's entry replaces the map. It is tested with the base's frailty gauges.
- *No further weighting changes will be introduced from the t193 scores.*

**Step 3 build note (5 December 2026, before any t193 result).**
- *Scoring:* `docs/studies/t193_score.clj <run>`. It prints `bnm.links`' fold report, the pooled alert cost at 4:1 (`bnm.alerts/cost-diff`), within-origin AUC pooled by pairs over kind × origin year, and gate (i)-(ii). All of it is on the rows both runs issued and resolved, with the run's labels. For banking under spans that is the arm's spanned rows, which is amendment A. Gate (i) is the fold rule as amended 18 November, with the 20 November dominance override as registered. Gate (iii) is read from the run script's per-kind byte comparison with t192-rerank (`data/runs/t193/runs.sh`).
- *A scope check added, t193-fixes-nosuj:* t193-fixes's command without `--banking-spans`. The scope table compares t193-fixes's other 12 kinds against "the same command without `--banking-spans`", and no registered run produced that. It runs after the five, it is a check (not scored, not a candidate), and its only output is the 12-kind byte comparison.
- *bnm-93n arm:* `--set`'s `:frailty` becomes `{:start :prior-predictive}`, and banking's `--kind-set` entry gets `:start :prior-predictive` beside `:rhos [0.0]`.

**Step 3, group-class diagnostics for bnm-1hu (registered 5 December 2026, before any t193 result; the user, after a pasted review: broad common support stays, plus diagnostics).** These are for attribution only. They add no candidate and no scored run, and change neither the leader form nor any scope row.
- *Classes.* At each year country node, every averaged group is classed:
  - **structural:** the flow groups `:up :down :contradiction :turn :exposure :feedback` (bnm.lattice/flow-groups without `:base` and `:all`), whose input means something only once the node has resolved outcomes, errors or parent state;
  - **source-late:** a gauge group first live after the node's first origin, because its series starts or is published later;
  - **live throughout:** a gauge group live from the node's first origin;
  - **mixed:** `:all`, which reads both kinds of input;
  - `:base`, the reference.
- *What is read, and from where.* All of it comes from the existing `weights.tsv` traces of t193-1hu and t192-rerank. A group's recorded weight is 0 exactly when it had no input at the origin (bnm.lattice `live-weights`), and positive otherwise (the 1e-6 floor).
  - each group's first-live origin;
  - its overlap count with every other group: the origins, labels known by the origin read, at which both were live;
  - old and new weights at selected origins: Decembers 2003, 2008, 2013, 2018 and 2022;
  - per kind, the largest changes in log weight (t193-1hu minus t192-rerank) over December origins 2003-2022, reported separately for structural and source-late groups.
- *The leader is not in the traces.* The traces hold weights only, not the pairwise records. A weight-based proxy is the group with the largest weight over prior, but it is not the leader, since a group can beat the leader on their shared rows. To show the leader of a node, a kind of t193-1hu is replayed unscored with the averaging state kept. The replay is accepted only if its forecasts are byte-identical to t193-1hu's. It runs only if t193-1hu is clearly worse or the decomposition below needs it.
- *If t193-1hu causes harm,* its losses are decomposed by kind and by the class of the groups whose weights moved most, before any exemption is considered. A structural exemption, or prior-predictive structural inputs before first information, would be a modelling change: a separately reviewed and registered shadow, not part of this series.
- Script: `docs/studies/t193_groups.clj`, written before any t193 result is read.

### Step 3 result (5 December 2026): t193-fixes is clearly worse; the base stays t192-rerank

All five runs were made from bnm-pub at d39f188 and scored by `docs/studies/t193_score.clj` against t192-rerank: year country nodes, December origins 2003-2022, on the rows both runs issued, with the run's labels. Per-kind Brier figures come from `bnm.links --runs`. Logs are in `data/runs/logs/t193-*`.

| run | pooled Brier | fold losses, 90% interval below 0 | alert cost, bench − run | AUC gain | gate |
|---|---|---|---|---|---|
| t193-fixes | −0.00103 [−0.00230 +0.00013] | 2013-19 −0.00146, 2020-22 −0.00385 | −0.0081 [−0.0187 +0.0055] | −0.0103 | clearly worse (i) |
| t193-suj | −0.00001 | 2020-22 −0.00002 | −0.00003 | −0.0008 | fails (i) on a negligible fold loss |
| t193-34 | −0.00016 | none | −0.0028 [−0.0190 +0.0120] | +0.0001 | see below |
| t193-93n | −0.00083 [−0.00154 −0.00003] | 2013-19, 2020-22, pooled | −0.0077 [−0.0149 +0.0001] | −0.0048 | clearly worse (i) |
| t193-1hu | −0.00033 | 2013-19 −0.00070 | −0.0033 | −0.0008 | clearly worse (i) |

- *Scope (iii).* It held for every run:
  - t193-suj changed banking only;
  - the other arms may change any kind, and every arm changed all 13.
  - The t193-fixes-nosuj check is running; its result will be added when it finishes.
- *Gate (ii).* No alert-cost interval lies wholly below 0.
- *A contradiction in the registration, disclosed.* Gate (i) is the fold rule, which requires a pooled Brier gain. The same entry also says a pooled gain is not required. Both were written before any result, and the error is mine. It does not decide t193-fixes, which loses non-thin folds under either reading. It decides only the attribution arm t193-34, which has no fold loss and a pooled −0.00016. That reading is left to the user and is not chosen here.
- *Attribution (Brier by kind; t193-fixes: market −0.0115, food −0.0053, growth −0.0013; violence +0.0022, fiscal +0.0014, coup +0.0013).*
  - **Market:** 93n −0.0079, 34 −0.0021, 1hu −0.0007.
  - **Food:** 34 −0.0044, 93n −0.0034.
  - **Growth:** 34 −0.0017, 1hu −0.0015, 93n −0.0013.
  - **Banking:** 34 +0.0018, but in t193-fixes it is −0.0001.
  - The largest single cost is the frailty prior-predictive start (93n), in market crashes. The 10-origin standardizer (34) costs food and growth but gains banking, coups and fiscal. Common support (1hu) is small and spread, worst in war (−0.0016) and growth.
- *bnm-1hu group diagnostics* (`data/runs/logs/t193-1hu-groups.txt`). The largest log-weight changes are large in both structural and source-late groups, ±8 to ±17 in log weight, mostly moves to or from the 1e-6 floor. They do not separate the two classes. t193-1hu's 2013-19 loss falls mostly in war and growth. The registered replay that keeps the averaging state is the next step if that is pursued.
- *Decision.* Per the registration, t193-fixes is not adopted and no recombination is made here. Any recombination, for example 34 with suj, or 34 alone, is a new registered run on the user's call. The 2027-Q1 issue stays on t192-rerank.

**Step 3 follow-up (5 December 2026; the user, after a pasted review).**
- *Scope check t193-fixes-nosuj: passed.* t193-fixes's 12 non-banking kinds are byte-identical to the same command without `--banking-spans`.
- *Gate reading, the user's decision.* The approved harm screen stands: no pooled gain is required. The sentence making gate (i) require one was the inconsistent one. Gate (i) is therefore a fold loss (non-thin, interval below 0) that dominance does not override.
  - t193-34 is **not clearly worse:** it has no fold loss, its alert-cost interval crosses 0, and its scope held. This is for attribution only and does not make it a candidate.
  - t193-fixes, t193-93n and t193-1hu stay clearly worse. t193-suj fails on its 2020-22 loss of −0.00002.
- *No recombination is registered.* 34 alone already exists, and choosing 34+suj now would be selection on the same scores. The base is frozen through 2027-Q1, and no recombination or adoption is decided before the diagnosis below and the 2027-Q1 issue.
- *Diagnosis, registered before it is read; read-only, no new candidate runs.* Each failure is to be classed as implementation, sequencing or approach.
  1. **93n:** market and food. Compare t193-93n's `frailty.tsv` with t192-rerank's (state m, v, the chosen rho and sd) from each node's first origin, to see where the paths separate and whether they rejoin. Then compare its per-origin Brier with t192-rerank's in the losing folds.
  2. **1hu:** war and growth. Run the registered averaging-state replay, one kind at a time, unscored and accepted only if byte-identical to t193-1hu's forecasts. Read the leader transitions and floor crossings at the origins where t193-1hu loses.
  3. **Banking interaction.** 34 gains +0.0018 alone, but banking is −0.0001 in t193-fixes. Decompose with the runs that exist:
     - t193-fixes against t193-fixes-nosuj: suj inside the combination;
     - t193-fixes-nosuj against t193-34: 93n and 1hu on top of 34;
     - with t193-93n and t193-1hu alone as references.

**Step 3 diagnosis (5 December 2026; read-only, as registered).**
- **bnm-1hu: implementation, my error.**
  - *The fault.* The registered rule keeps the floor "so a weight never underflows to a share it cannot recover from". In the posterior the floor is applied every period, and the floored weight is the next period's prior, so a losing model's deficit is capped near log(n/1e-6). In augur v0.28.0's common-support path, the floor is applied only to the output weights. The pairwise records are never floored, so a deficit grows without bound and must be won back in full.
  - *Planted check* (augur's test world, forget 0.99; one model never live, which forces the path). After the leader's signal dies at period 60, the posterior hands the lead to the better model in 3 periods; common support takes 28.
  - *The same signature in the traces.* War: in t192-rerank `all` takes the lead from history around 2012, but in t193-1hu history holds it until about 2018. War's fold losses (2010-12 −0.0015, 2013-19 −0.0037) fall in that window. Growth's loss is in 2007-09 (−0.0082), where the base's weight runs 0.62 against 0.54.
  - The registered replay with the averaging state was not needed to classify this: the weights traces and the planted check show the mechanism. If the user wants the replay, it remains available.
  - *No fix is made here.* Changing how the floor bounds the records changes the registered rule and needs the user's decision and a new registration. v0.28.0 is used by no base or issue.
- **bnm-93n: approach (propagation), not shown to be implementation.**
  - The change acts only at each node's first frailty origin, as designed: market in 1964, food in 2007.
  - Market's frailty state then differs by 0.1-0.3 at every origin through 2022 and never rejoins. The online lattice carries the perturbation forward through the base model's learned coefficients and the grid's candidate records.
  - Market's losses are 2013-19 (−0.0103) and 2020-22 (−0.0142), 50 years after the change. In food, the grid then chooses rho 0.8 over 0.5 in 2015-21 and issues a smaller shock in 2020 (+1.61 against +2.14), which is food's 2020-22 loss.
  - The traces cannot separate a systematic effect of the first-origin prior from path dependence: any perturbation at 1964 could move 2013-22 this much. A placebo perturbation would separate them, but it is not registered and is not run.
- **The banking interaction: a consequence of 1hu.**
  - Alone, 34 moves banking's lead to `up` in 2013, against 2018 in t192-rerank, and gains +0.0018.
  - Under common support, credit-wide (source-late, from 1967) leads banking from 2010, at weights of 0.97-1.00. This holds in t193-1hu and in t193-fixes-nosuj until 2020, so `up` cannot take over early and 34's gain is gone. Decomposed: fixes-nosuj against 34 is −0.0018; suj within the combination is −0.00016.
  - The floor fault above likely prolongs credit-wide's lead; not separated here.
- **Classes:** 1hu implementation; 93n approach (propagation); 34 not clearly worse; suj negligible (its 2020-22 loss is −0.00002).

**bnm-57e fix, registered (5 December 2026, before any code or run; the user: "fix the bug in augur and tag a new release ... then see if it addresses the issue").**
- *The fix.* After each period's update, every pairwise record D_jk is clamped to [−B, B], with B = log(n / 1e-6) for n models. In log terms this is the bound the posterior's per-period floor puts on any model's deficit to the top under equal priors (bnm's case), so a model behind by the floor recovers once it has won back B discounted nats, as under the posterior.
  - The output floor, the leader form, issue-time liveness and the all-live byte identity are unchanged.
  - Through the base, a deficit can reach 2B; that is kept.
- *Tests (augur, test first):*
  - in the planted takeover world (the leader's signal dies at period 60, one model never live), the new leader passes 0.5 within 5 periods of the posterior's switch (now 28 against 3);
  - every existing test still passes.
- *Release:* augur v0.29.0, pinned in bnm.
- *Check run t193-1hu-floor:* t193-1hu's command at the new pin, scored by `docs/studies/t193_score.clj` against t192-rerank under the harm screen as the user read it (gate (i) a non-thin fold loss not overridden by dominance; (ii); (iii) any kind). It is also compared with t193-1hu for war, growth and banking.
  - It answers one question: does the fix remove 1hu's harm?
  - It is not a candidate. No recombination or adoption follows from it before the 2027-Q1 issue, and t193-fixes is not rerun unless the user asks.

**t193-1hu-floor result (5 December 2026): the fix does not remove 1hu's harm, and the fix itself is faulty.**
- *Against t192-rerank:* Brier −0.00056 [−0.00123 +0.00021]; fold losses 2013-19 (−0.00132) and 2020-22 (−0.00226); alert cost −0.0037 [−0.0102 +0.0030]; AUC gain −0.0004. Clearly worse on (i).
- *Against t193-1hu:* pooled −0.00023 [−0.00099 +0.00047]. War −0.00143 against −0.00157 (about unchanged), growth −0.00119 against −0.00148. Market gains +0.0029 on t193-1hu, but conflict loses −0.0046, a new loss.
- *War's hand-off moved earlier* (violence holds the top weight from 2013, against history until about 2018 in t193-1hu), but war's loss stayed.
- *The fault, mine, in v0.29.0.* The leader is the model with the largest record against the base. Where the base sits at the floor, every good model's record against it saturates at +B, so the leader is an arbitrary one of them (Clojure's `max-key` takes the last tie). Every model more than B ahead of that leader is then clamped to +B against it and ties with the others.
  - Conflict 2003 shows it: `down` 0.46 and history 0.49, where the posterior (t192-rerank) and t193-1hu both give 0.01 and 0.99.
  - The composition through the base, D(k, base) + D(base, leader), saturates the same way: two clamped records sum to 0.
- So the check cannot answer whether bounding the records removes 1hu's harm.

**bnm-57e corrected fix, registered (5 December 2026, before any code or run; the same request).**
- *The leader* is the unbeaten model: the one whose smallest clamped record against any other model is largest (maximin). A pair with no shared row is compared through the base.
- *Through the base,* the records are kept raw as well as clamped. A path through the base sums the raw records, then clamps the sum to [−B, B].
- *Unchanged:* the per-pair clamp, the output floor, issue-time liveness and the all-live byte identity.
- *Tests (augur, test first):*
  - a world where the base sits far below three good models, with the arbitrary tie-break picking the weakest: the best model's weight is above 0.9, as under the posterior (fails under v0.29.0);
  - a model sharing no row with the leader, with both far above the base: its weight follows the raw records' sum;
  - every existing test still passes.
- *Release:* augur v0.29.1, pinned in bnm.
- *Check run t193-1hu-floor2:* t193-1hu's command at the new pin, scored and compared as t193-1hu-floor was (against t192-rerank under the harm screen, and against t193-1hu for war, growth, banking and conflict).
  - It is not a candidate. No recombination or adoption follows from it before the 2027-Q1 issue.

**t193-1hu-floor2 result (5 December 2026): the corrected fix removes 1hu's harm. It is a check, not a candidate.**
- *Against t192-rerank:* Brier +0.00007 [−0.00033 +0.00055]; no fold loss (the fold rule passes); alert cost +0.0007 [−0.0044 +0.0054]; within-origin AUC 0.7063 against 0.7047 (+0.0016). Not clearly worse on (i) or (ii); every kind moved, as common support is meant to.
- *Against t193-1hu:* +0.00040 [−0.00021 +0.00094]. War −0.00014 against −0.00157; growth −0.00083 against −0.00148; banking −0.00012 against −0.00007; conflict +0.00020, where v0.29.0 had −0.0046.
- *Hand-offs as in the base:* war's top weight moves from history to `all` by 2013 (t192-rerank about 2012; t193-1hu about 2018). Conflict is `all` from 2008, as in t192-rerank. In banking, credit-wide no longer holds the lead: process, then booms, then `up` from 2018.
- *What remains:* growth −0.00083 and food −0.00069, within noise at this size.
- bnm-57e is closed. No recombination, rerun of t193-fixes or adoption follows before the 2027-Q1 issue; whether 1hu (v0.29.1) re-enters a combination is the user's call.

## Food waves as a forward-only shadow (step 4, item 1; registered 5 December 2026, before any code or number)

The user approved the draft for registration ("the food draft is approved for registration") after a pasted review that answered its three questions. The answers are folded in below: causal learning (Q1) with F1's intercept fixed at zero and each origin weighted equally, oil kept (Q2), the strict gate kept (Q3), and empty regime cells defined. The draft was docs/drafts/food-shadow.md at 4588e55.

### Why, and what it must fix

- **Objective.** Improve food price shocks' origin-level forecast (how many countries enter a shock in a wave year) while keeping the country ranking it has now.
- **The level problem.** In the step 2 audit, t192-rerank's origin mean p tracks the origin's onset rate at only r = +0.24. In wave origins, its alerts cost 1.055 against 0.543 for the better constant rule: it misses waves.
- **bnm-11y's mechanism.** At the food year node, the leading model (world gauges) has zero weight from 2010. A world gauge is the same for every country at an origin, so it can move the level but cannot rank. The other groups rank but carry no wave timing. Bayesian model averaging picks one model per node, so it cannot combine "level from one model, ranking from another". The standardizer cause is already fixed (`--lead-std history`, in the base); what remains is this pooling limit.
- **The design answer.** Separate level from ranking explicitly: a common logit shift per origin carries the level, and within-origin terms carry the ranking. Both are applied on top of the issued forecast, as market crashes' rerank is. The averaging is not touched.

### What stays fixed

- **Base:** t192-rerank only. It does not assume 93n, 34, suj, common support or t193-1hu-floor2. The 2027-Q1 issue, bnm.ledger and the base are untouched.
- **The shadow never feeds an issue,** and nothing under `registered/` is written.
- **No historical score.** No variant is scored on any origin before December 2026, including pre-2003 and including as a diagnostic. No specification is chosen on history.
- **History is used only for:** implementation, coverage counts, publication lags, identity checks, and causal fitting of the registered coefficients on resolved learning rows (the user, Q1: "causal learning is allowed and preferable"). No check prints a score.

### Variants: one shadow, two theory-led variants (oil and fertiliser both kept: distinct cost-push channels, the user, Q2)

Both apply to food price shocks' year country rows at the December origin, with the issued t192-rerank p as the offset. Quarter rows, aggregates and the other 12 kinds are untouched.

**World gauges at origin t (F1 and F2),** read point in time at their availability dates:
- *oil12:* the 12-month change in log Brent (world `energy/oil_brent`), stale after 30 months as the political set reads it;
- *fert12:* the 12-month change in the log World Bank Pink Sheet fertiliser index (world `pinksheet/fertiliser`, bnm.named/load-food2; available a month after its month; stale after 4).
- Each is standardized by its mean and population sd over the December origins from 1980 to t at which it is observed (rolling, training-only). A gauge missing at t reads 0.
- *Theory:* cost-push pass-through. Energy and fertiliser are upstream of food production and transport, with lags of about 3-12 months into consumer food prices. Neither is a world food price, so this is not the closed world-food-price split (bnm-7yg.6), which used the FAO food index alone.

**F1, level only.** logit p′ = logit p_base + δ_t, with δ_t = b_oil · oil12_t + b_fert · fert12_t.
- The same δ_t is added to every country row at the origin, so the within-origin order is the base's, exactly (an identity test).
- *Fit, causal, at each origin t:* the posterior mode of (b_oil, b_fert) given the learning rows known at t. The likelihood is logistic, with the base's issued logit as the offset and the two standardized gauges as the only inputs.
  - **No intercept.** No constant term enters the fit or the shift. augur.logit/fit always frees x[0], so it is not used for F1 as it stands. The fit is either an augur option without an intercept (released test first) or a two-coefficient Newton fit in bnm.food-shadow. A free intercept would be generic rolling recalibration, which the boundary excludes.
  - **Each origin has equal total weight.** Each learning row's weight is 1/n_s, with n_s the number of learning rows at its origin s, so each origin's rows sum to one. A common wave then counts once, not once per country.
- *Priors:* independent Gaussians, mean +0.10 for oil and +0.15 for fertiliser, sd 0.25, on the gauges' standardized scale. These are bnm-5rn's pass-through priors, committed before its code (docs/LEADING.md, 50fff6c). Signs are expected positive; no constraint is imposed. The priors are the ridge for oil and fertiliser's collinearity; neither gauge is dropped later because of correlation or any historical score.
- *Fallback:* with no learning origin at which a gauge is observed, the posterior mode is the prior mean, so the coefficients are the prior means. This is deterministic and is not a third variant.

**F2, level plus exposure ranking.** F1's δ_t applied after a within-origin rerank (bnm.market-rerank/rerank, unchanged; features centred within the origin; one shift holds the origin's mean at the base's), with:
- *imports × fert12:* the country's food imports share (`food/imports_share`, stale 30) times fert12_t;
- *fuel × oil12:* the country's fuel imports share (`energy/fuel_imports_share`, stale 30) times oil12_t.
- Each share is standardized across food's catalogue countries observed at t; a missing share reads 0. The rerank's prior is 1.0, as in growth's shadow. Its fit uses country rows with weight 1, as the rerank does; its intercept is free but cannot move the level, because the features are centred and the shift holds the origin's mean.
- *Theory:* a world cost shock passes through most where a country imports its food and its fuel.
- So F1 − base isolates the level, and F2 − F1 isolates the ranking.

**Not included, and why:**
- *Generic intercept recalibration:* excluded by the boundary.
- *The world food index or the FAO 6-month indices:* the closed split, and bnm-5rn's set was chosen after looking at 2020-21.
- *The country's own latest food inflation:* it ranked well in the Round 1 comparison (0.603 against 0.591), which is a historical score, so using it would be selection on history.

**Disclosed.** The exposure interactions follow the political quarter's `food12-x-imports` form and docs/LEADING.md's pass-through reasoning. Fertiliser was among bnm-5rn's gauges, judged on 2020-22 in-sample and found not to pay as a node model (CALIBRATION 15). It enters here as a level layer, a different use, and is judged only forward.

**Learning rows.** Food's year country rows under lb/onset-target, from the first December origin at which the base issued food year rows, with label-known-at ≤ t.

### Issue calendar and integrity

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

### Evaluation and gate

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
  - **An empty cell** (for example, no wave origin among the three) is reported as "not applicable", with no claim of evidence. It counts as neither a pass nor a failure. The pooled gate below still applies in full.

**Inference.**
- A country-block bootstrap: 2000 draws, seed 1, with the same draw across origins.
- Intervals are conditional on these three origins.
- The level is common within an origin, so three origins carry little evidence about the level. The country bootstrap does not cover origin-to-origin variation, and the report says so beside every level number.

**F1 passes only if all of these hold:**
- (a) the pooled log-score change's interval has its lower end above 0;
- (a′) the log-score change is above 0 in at least two of the three origins;
- (b) within-origin AUC equals the base's at every origin (an identity check);
- (c) the alert-cost change's interval is not wholly below 0;
- (d) the false-alarm rate on calm origins does not rise (point estimate ≥ 0); with no calm origin, (d) is not applicable and the others decide.

**F2 passes only if all of these hold:**
- F1 passes;
- F2 meets (a), (a′), (c) and (d) against t192-rerank;
- F2 − F1 within-origin AUC has its interval's lower end above 0;
- F2 − F1's log-score change is not wholly below 0.

The gate is kept strict on purpose (the user, Q3): a positive point estimate with two improving origins is too weak with this little prospective evidence. **If F1 fails:** the result is "no prospective evidence established", and the gate is not relaxed. The power is low, so a failure does not show that waves are unforecastable. There are no rescue variants, and no further food-level work is scored on these origins. **If a variant passes,** it becomes a candidate; adoption is the user's call.

### Build, after registration (test first; no scoring of history)

1. `bnm.food-shadow`, tested in both runner lists:
   - the two gauges and the exposure terms;
   - F1's shift and F2's rerank-then-shift;
   - identity tests: F1 keeps every within-origin order; F2 holds the origin mean before the shift; only food's December year country rows change; with both gauges at 0, F1 equals the base;
   - fit tests: F1's fit has no intercept (a planted world with a pure level offset and gauges at 0 leaves the shift at 0); doubling one origin's country rows leaves F1's coefficients unchanged (equal origin weight); with no learning rows the coefficients are the prior means.
2. `bnm.food-shadow-issue`: outputs and the manifest, under bnm.ledger/recording; it refuses an origin before December 2026 and refuses to overwrite.
3. `docs/studies/food_shadow_gate.clj`: committed before any shadow output; it refuses to run until the labels are known.
4. Coverage and lag checks only: gauge availability at each December origin, exposure-share coverage across food's countries, and the learning-row count. Counts only, no scores.

**Food shadow built (5 December 2026; bnm-z62, 8a8c286).** Tests first.
- *augur v0.30.0:* `augur.logit/fit` gains `:intercept false` (no constant; inputs scaled, not centred) and `:prior-mean`. 6 tests; augur suite 264, 0 failures. With the defaults the fit is unchanged; the bnm suite holds at the new pin.
- `bnm.food-shadow`, `bnm.food-shadow-issue` and bnm.food-shadow-test (12 tests, in both runner lists). bnm suite: 1674 tests, 0 failures.
- *The checks the user asked for before fiscal:*
  - F1 has exactly two coefficients and no intercept. With the gauges reading nothing, the fit is the prior means and F1 equals the base byte for byte, even though the planted outcomes carry a strong level.
  - Duplicating an origin's rows leaves F1's coefficients unchanged (to 1e-9), both in the fit and from the forecasts.
  - F1 keeps every country's order with one common log-odds shift. F2 holds the origin's mean before the shift and then adds F1's own shift.
  - Only food's December year country rows from the first shadow origin change. Quarter rows, regional rows and earlier origins are equal.
  - The issue writes the output's sha256 into the manifest, returns the manifest's sha256, and refuses an existing origin.
  - The gate refuses unresolved labels: on the real catalogue at December 2025, "labels for December 2026 are known only from month 24365" (June 2030). Empty regime cells and a missing calm cell report "not applicable".
- *Coverage, availability and lags (docs/studies/food_shadow_coverage.clj; counts only, no fit or score printed; data/runs/logs/food-shadow-coverage.txt):*
  - oil12 is observed at 38 of 46 Decembers, from 1988; fert12 at all 46.
  - At December 2025, Brent reads December 2025 (lag 0) and the fertiliser index November 2025 (lag 1).
  - Food imports and fuel imports shares cover 145 of 165 catalogue countries at 2025 (124 at 2000, 153 at 2020).
  - F1 has 2829 learning rows over 19 origins (2003-2021) known by December 2025.
- *Lint:* no errors in the new files. The 10 errors elsewhere in the project are false positives (format strings filled by `some->>`, and a test that checks a wrong-arity call throws).
- *Next:* issue December 2026 after the January refresh, with bnm-ewf and growth's shadow; record the manifest's sha256 here.

## Fiscal consolidations as a forward-only shadow (step 4, item 2; registered 5 December 2026, before any code or number)

The user approved the draft for registration ("the fiscal draft is approved for registration") after a pasted review that answered its three questions:
- S2's prior is N(+0.10, 0.25²), disclosed as a weak design prior, not a literature estimate (Q1);
- the level input is the median (Q2);
- both exp24 and bal24 are kept (Q3);
- D2 is not fixed here (bnm-7yg.12 stays open at P3; if D2 is reopened, the one-sided gap is a separate registered target change and a prerequisite for using it).

The draft was docs/drafts/fiscal-shadow.md at 244c265.

### Why, and what it must fix

**The target.** A fiscal consolidation is the general government balance up 1.5 points of GDP or more and expenditure down a point or more in the year, once in three years (Global Macro Database; bnm.economic-events/consolidations).

**The step 2 audit of t192-rerank** (year country rows, December origins 2003-2022):
- *Rate:* 0.2378, so a constant alert at p ≥ 0.2 is almost the right rule. The base alerts on most rows (hit 0.80, false alarms 0.69). Alerts can only become informative through better ranking.
- *Ranking is weak and fails in waves:* within-origin AUC 0.572 overall, 0.490 at the three wave origins (2009, 2019, 2020) and 0.519 post-wave.
- *The level chases waves:* origin mean p against rate, r = +0.08. At the post-wave origins (2010, 2021) the log gain over climatology is −0.111: the base keeps forecasting the wave after it has passed.

**The mechanism.** Consolidation waves follow global downturns, as temporary stimulus is withdrawn (2010-11, 2021-22). Under the catalogue's rule, the country most likely to show "balance up 1.5, spending down 1" is one that has just expanded: spending's share of GDP rose and the balance fell over the previous two years, so withdrawal and the GDP rebound reverse both. A country that expanded long ago has already reversed. The base reads 12-month changes (the fiscal theory group in bnm.kind-theory). Given GMD's lag (a year's figure is out about nine months later), a 12-month change at a December origin compares the last two published years. Once the reversal has begun, it shows the reversal and no longer shows what is left of the expansion. The 24-month change measures the net expansion still in place against the year before the downturn, which is the part that has yet to reverse. Under an earlier decay variant, a trace also found the fiscal node's weight on `up` rather than on the theory group.

**The design answer.** A two-year reversal signal for ranking (S1) and, separately, a common level that tracks how much unwinding is still pending across countries (S2). Both apply on top of the issued forecast, as food's F1 and F2 do.

### What stays fixed

These are as in the food registration:
- **Base:** t192-rerank only, assuming none of 93n, 34, suj, common support or t193-1hu-floor2.
- **The shadow never feeds an issue.**
- **No historical score or specification choice** on any origin before December 2026, including pre-2003.
- **History is used only for:** implementation, coverage, publication lags, identity checks, and causal fitting of the registered coefficients on resolved learning rows. A fixed-prior fallback applies only when no fit is possible.

### Variants: one shadow, two theory-led variants

Both apply to fiscal consolidations' year country rows at the December origin, with the issued t192-rerank p as the offset. Quarter rows, aggregates and the other 12 kinds are untouched.

**Country features at origin t,** read point in time at their availability dates (GMD's annual balance and spending from data/derived/fiscal-series.tsv, as the fiscal theory group reads them; stale 30):
- *exp24:* the 24-month change in general government expenditure, % of GDP (`fiscal/expenditure_gdp`);
- *bal24:* the 24-month change in the general government balance, % of GDP (`fiscal/balance_gdp`).
- Each is standardized across the fiscal catalogue's countries observed at t (population sd); a missing value reads 0.
- *Expected signs:* + for exp24 and − for bal24. Neither sign is imposed.
- Both are kept (the user, Q3): exp24 is the spending expansion available to withdraw, and bal24 is the deterioration available to recover, including on the revenue side. The ridge handles their overlap.

**S1, ranking only.** bnm.market-rerank/rerank, unchanged, on [exp24, bal24]:
- features centred within the origin;
- augur.logit/fit with prior 1.0;
- one shift holds the origin's mean p at the base's;
- learning rows are country rows with weight 1, as in growth's G1 and food's F2.

**S2, ranking plus level.** S1, then a common log-odds shift δ_t = b · u_t:
- *u_t:* the median (robust to a few extreme or denominator-driven moves, a typical country's pending reversal, and less sensitive to coverage; the user, Q2) of the raw exp24 across the fiscal catalogue's countries observed at t, standardized over the December origins from 1980 to t at which it is observed (rolling, training-only); missing reads 0.
- *The fit, as food's F1:* causal, at each origin t, on the learning rows known at t, with the base's issued log odds as the offset. No intercept (augur.logit/fit `:intercept false`). Each origin's rows weighted to sum to one. Prior N(+0.10, 0.25²) on the standardized scale: a weak design prior that carries the mechanism's direction (a larger two-year expansion leaves more to reverse), not a literature estimate. The sign is not constrained, so evidence can reverse it. With no learning origin the coefficient is +0.10.
- *Theory:* the median two-year rise in spending is the pending stimulus withdrawal. It is high just after a global downturn and falls once countries have reversed, which is where the base over-forecasts.
- So S1 − base isolates ranking, and S2 − S1 isolates the level.

**Learning rows.** Fiscal's year country rows under lb/onset-target, from the first December origin at which the base issued them, with label-known-at ≤ t.

**Not included, and why:**
- *Generic intercept recalibration:* excluded.
- *The discretionary D2 target:* its two-sided HP output gap is not point in time (bnm-7yg.12).
- *The fiscal theory group's other inputs* (debt, spread, elections, growth, external debt): already in the base, and its offset AUC (0.633) is a historical score, so reusing the set would be selection on history.
- *The 10-year spread:* covers 33 countries only.

**Disclosed.** The design is motivated by the audit's regime numbers (wave AUC 0.490, post-wave log −0.111), which are development-sample diagnostics. The 24-month window is set by the mechanism (the downturn year plus the year after), not by any score. Both variants are therefore judged only forward.

### Issue calendar and integrity

- **Issuance:** at each December origin from December 2026 through December 2028, after that January's refresh, on the issued base run.
- **Files:** `shadow/fiscal-reversal/<YYYY>-12/shadow.tsv` with base, S1 and S2 p, and `manifest.edn`, hashed and recorded in CALIBRATION before outcomes exist. The writer refuses an existing origin.
- **Resolution,** under lb/label-known-at with fiscal's catalogue (known-lag 18; window to t + 24): December 2026 resolves June 2030, December 2027 June 2031, December 2028 June 2032. The gate refuses until the labels are known; interim results are descriptive only.

### Evaluation and gate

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

### Build, after registration (test first)

1. `bnm.fiscal-shadow`, reusing bnm.food-shadow's level fit, gate machinery and issue writer (generalized rather than copied where possible), with tests in both runner lists:
   - the 24-month reads at availability, the cross-country standardization and the median u_t;
   - S1 holds the origin's mean; S2 keeps S1's order with one common shift; S2's fit has one coefficient and no intercept, and is unchanged by duplicating an origin's rows; only fiscal's December year country rows change.
2. `bnm.fiscal-shadow-issue` and `docs/studies/fiscal_shadow_gate.clj`: committed before any output; manifest hashing, overwrite refusal and the label refusal tested.
3. A coverage script that prints counts only: exp24 and bal24 coverage across the fiscal countries at each December, u_t's availability, the fiscal series' publication lag at the last origin, and the learning-row count.

**Fiscal shadow built (5 December 2026; bnm-rjz, 7f45beb).** Tests first; bnm.fiscal-shadow-test, 13 tests, in both runner lists. bnm suite: 1687 tests, 0 failures.
- *Shared machinery.* Food's level fit, regime split, label refusal, country-block comparison and issue writer moved to `bnm.forward-shadow`, and food now calls it. Food's 12 tests are unchanged and pass, and nothing of food has been issued. The name `bnm.shadow` was already taken by an older, unrelated tool.
- *Identity-only checks, as for food:*
  - The reads are 24-month changes at availability: at December 2025, 2024 against 2022.
  - S1 reads both features, standardized across countries, with a missing value reading 0. It holds the origin's mean and changes only fiscal's December year country rows from December 2026.
  - S2 has one coefficient and no intercept. With no rows it is +0.10. With the level input reading nothing, S2 equals S1 exactly. Duplicating an origin's rows leaves it unchanged. It keeps S1's order with one common shift.
  - The level input is the median, then standardized over origins.
  - The issue's manifest hashing and overwrite refusal are tested.
  - The gate refuses unresolved labels: on the real catalogue at December 2025, December 2026 is known only from month 24365 (June 2030). Empty regime cells report "not applicable".
- *Bug found by the coverage script and fixed:* `load-fiscal` passed the registered variables as a vector, which bnm.named/load-series calls as a set. It threw on the first real read. It now passes a set, and a test reads a small fiscal table through it, keeping only the two registered series.
- *Coverage, availability and lags (docs/studies/fiscal_shadow_coverage.clj; counts only; data/runs/logs/fiscal-shadow-coverage.txt):*
  - Of 171 catalogue countries, exp24 is observed for 169 and bal24 for 169 at December 2025 (96 and 89 at 1980, 153 and 152 at 2000).
  - u_t is observed at all 46 Decembers, standardized at 45.
  - The expenditure lag at December 2025 is 12 months for 169 countries (one at 84, one at 180).
  - S2 has 6334 learning rows over 42 origins (1980-2021). The causal fit uses them; nothing is scored on them.
- *Next:* issue December 2026 after the January refresh, with food and growth; record each manifest's sha256 here.

## Banking crises' commodity exposure as a forward-only shadow (step 4, item 3; registered 6 December 2026, before any code or number)

The user approved the draft for registration with three amendments ("With these amendments, the banking draft is approved for registration"):
- Q1: exposure is commodity volatility times the primary share of *production*, by the existing point-in-time definition, with no export-share variant;
- Q2: false alarms are judged on calm origins only, and the overall alert-cost check stays;
- Q3: five origins, December 2026 to December 2030, with the AUC majority rule at three of five.

The draft was docs/drafts/banking-shadow.md at 651411f.

**Disclosed, a mistake in the draft (mine).** The draft said E&P's interaction uses a primary-*export* share. It does not. Their heterogeneity result is for countries with a high share of primary goods in production (and with fixed exchange rates). bnm.named already reads it that way: agriculture plus resource rents, `tools/bnm/named.clj` terms-of-trade and fx. The ToT index's net-export weighting stays useful, but volatility drops its sign and does not stand in for the production condition.

### Target, stated first

- **The base's banking target, unchanged:** banking_crisis as t192-rerank issues and scores it, meaning Laeven-Valencia systemic onsets in the run's catalogue (known-lag 18, 130 units), at risk as published, on the year window (t, t + 24].
- **No spans.** The shadow does not assume bnm-suj (`--banking-spans`): rows, labels and learning rows are the base's. If suj is adopted later, this shadow is still judged on the target it was issued against, recorded in each manifest's base command.

### Why

- **bnm-g5t.29.** Banking crises change type with the global driver: credit booms around 2008, commodity busts in 2014-16. The 2015-22 onsets are mostly commodity exporters outside the credit-data panel, which combinations weighted on 2003-14 miss.
- **The step 2 audit of t192-rerank:** rate 0.0315 (82 onsets over 2600 rows); within-origin AUC 0.736 overall, 0.578 at the post-wave origins (2008, 2014); p/rate 1.34; no alert at p ≥ 0.2 (hit 0, false alarms 0).
- **The mechanism (Eberhardt & Presbitero 2021).** Where the primary sector is large, commodity price volatility, not credit growth, predicts banking crises.

Kept out: bank-health encodings (NPLs, capital, liquidity; t126), the aftermath reading (t129), the boom/bust split of the ToT level (t128), credit, spans, and any export-share variant.

### What stays fixed

As in the food and fiscal registrations: base t192-rerank only; the shadow never feeds an issue; no historical score or specification choice on any origin before December 2026, pre-2003 included; history only for implementation, coverage, lags, identity checks and causal fitting.

### Variants: one shadow, two theory-led variants (both ranking, the origin's mean held)

Both re-rank banking's year country rows at the December origin with bnm.market-rerank/rerank, unchanged: the issued t192-rerank p as offset, features centred within the origin, prior 1.0, one shift holding the origin's mean p. Learning rows are country rows, weight 1.

**Country inputs at origin t:**
- *vol24:* the population sd of the monthly changes in log commodity terms of trade (`trade/commodity_tot`, stored in logs) over the 24 months to the latest month available at t, stale 9. At least 18 of the 24 changes must be present, else missing.
- *primary:* bnm.named's existing point-in-time definition, unchanged: (agriculture share of output + resource rents / GDP) / 100, each read `:value`, stale 30, lag 24, summed with a missing component reading 0 (`:sum-or-zero`); missing only when both are.
- *exposure* = vol24 × primary. Missing when either is missing. Standardized across the banking catalogue's countries observed at t; a missing value reads 0. Expected sign +, not imposed.

**World gauge at origin t (B2 only):** *bust24*, minus the 24-month change in the log IMF all-commodities index (`commodities/all_index`, FRED PALLFNFINDEXM, stale 3), so a fall reads positive. Standardized over the December origins from 1980 to t at which it is observed (rolling); missing reads 0.

**The variants:**
- **B1, exposure:** [exposure].
- **B2, conditioned on the global driver:** [exposure, exposure × bust24], the product of the standardized values. A world bust is common to an origin, so its own effect is removed by the centring and the mean hold.

**Disclosed, earlier uses of related signals:**
- `:tot-vol-x-primary` (12-month volatility, stale 6, times the same primary share) is in bnm.named's terms-of-trade group, scored in the October 2026 entry trials (TRIALS #10, "tot"). `:tot-vol-x-peg-x-primary` is in the fx group (TRIALS #9).
- `:tot-vol12` and `:tot12-x-exporter` sat in t92's nine-signal coverage group, neutral with late entry (t93-entry-cov, within 0.00002).
- These are historical scores of related signals in other uses: groups inside the averaging, a 12-month window, mixed with other signals. The 24-month window matches the year node's window and is not chosen on any score. B2's form follows growth's G2. Both variants are judged only forward.

**Learning rows.** Banking's year country rows under lb/onset-target, from the first December origin at which the base issued them, with label-known-at ≤ t.

### Issue calendar and integrity

- Issued at each December origin from December 2026 through December 2030 (five origins), after that January's refresh, on the issued base run.
- Files go to `shadow/banking-commodity/<YYYY>-12/` (shadow.tsv with base, B1 and B2; manifest.edn), hashed and recorded here before outcomes exist. The writer refuses an existing origin.
- **Resolution** under lb/label-known-at with banking's catalogue (known-lag 18): December 2026 resolves June 2030, and so on to December 2030 in June 2034. A determination also needs the catalogue to hold an edition covering the window's years; if none does, the gate waits.
- Every interim result is descriptive only.
- **Stopping rule:** no extension past five origins, and no rescue variants after a failure.

### Evaluation and gate

**Measures**, as for food and fiscal: log score and Brier; within-origin and pooled AUC; origin mean p against the rate; the 4:1 alert table; all split into wave, post-wave and calm. A wave origin's rate is at least 1.5 × 0.0315 = 0.0473. Empty cells are "not applicable"; the pooled gate still applies.

**Inference:** country-block bootstrap, 2000 draws, seed 1, the same draw across all five origins; 90% intervals conditional on the five origins.

**B1 passes only if all hold:**
- (a) the pooled within-origin AUC change has its lower end above 0;
- (a′) the AUC change is above 0 in at least three of the five origins;
- (b) the log-score change is not wholly below 0;
- (c) the alert-cost change, over all rows, is not wholly below 0;
- (d) the false-alarm rate on calm origins does not rise (point estimate ≥ 0); "not applicable" if no origin is calm.

**B2 passes only if all hold:** B1 passes; B2 meets (a)-(d) against the base; B2 − B1's pooled within-origin AUC change has its lower end above 0.

Calm-only (d) is banking's own rule, because its base never alerts: an overall (d) would fail any shadow that starts warning, including in crisis years. Growth's registered gate is unchanged.

**If B1 fails:** "no prospective evidence established". **If a variant passes,** it becomes a candidate; adoption is the user's call.

**Power, stated now.** At the audit's rate, five origins of about 130 countries give roughly 20 onsets. An interval excluding 0 on within-origin AUC still needs a large effect, and a failure shows little.

### Build, after registration (test first)

1. `bnm.banking-shadow` on bnm.forward-shadow, tests in both runner lists:
   - vol24's window, its 18-of-24 rule; primary as bnm.named reads it; exposure missing when either part is, and its standardization;
   - bust24's sign and rolling standardization;
   - B2 equals B1 when the gauge reads nothing;
   - both hold the origin's mean; only banking's December year country rows change; the rows are the base's, no span applied;
   - the gate: (a′) at three of five, (d) on calm origins.
2. The issue tool and `docs/studies/banking_shadow_gate.clj` (manifest hashing, overwrite refusal and the label refusal tested), committed before any output.
3. A coverage script, counts only: vol24, primary and exposure coverage across the 130 units by December; bust24's availability; the series' lags at the last origin; the learning rows.

**Banking commodity shadow built (6 December 2026; bnm-dpw, 81f484b).** Tests first; bnm.banking-shadow-test, 16 tests, in both runner lists. bnm suite: 1703 tests, 0 failures.
- *Identity-only checks:*
  - vol24 is the population sd of the monthly changes over the 24 months to the latest published month (stale 9), at least 18 of 24.
  - primary equals bnm.named's, now one shared def (`bnm.named/primary-share`, used by the terms-of-trade and fx builders unchanged); exposure is missing when either part is, standardized across countries, missing reading 0.
  - bust24 reads a fall as positive, stale 3, standardized on Decembers up to the origin only.
  - B2 equals B1 (within 1e-9) when the bust reads nothing. Both hold the origin's mean and change only banking's December year country rows from December 2026; the shadow refuses origins after December 2030. Learning labels are lb/onset-target's on the run's catalogue, no span.
  - The gate: (a′) at three of five; (d) on calm origins, so crisis-year alerts with quiet calm years pass (d) while the overall false-alarm rate rises. Manifest hashing, overwrite refusal and the label refusal (December 2030 known June 2034) are tested.
- *Bug found by the coverage script and fixed:* `commodities/all_index` is not among bnm.named's default variables, so bust24 read nothing at every December and B2 would have equalled B1. The issue tool's loader now names the four registered series, with a test.
- *Coverage, availability and lags (docs/studies/banking_shadow_coverage.clj; counts only; data/runs/logs/banking-shadow-coverage.txt):*
  - Of 130 catalogue units at December 2025: vol24 128, primary 126, exposure 125 (91 at 1985, 125 at 2000).
  - bust24 is observed at 32 of 46 Decembers, from December 1994.
  - Lags at December 2025: commodity_tot 9 months for all 128 countries, at the registered stale-9 limit; agriculture 12 months (123); resource rents 48 months (125), within lag 24 plus stale 30; all_index 2.
  - 5291 learning rows over 42 origins (1980-2021). The rerank uses them; nothing is scored on them.
- *Open for the user:* commodity_tot sits at the stale limit. A one-month slip at an origin would leave vol24 missing almost everywhere, and B1 and B2 would then issue nearly the base. Not changed; any change is a registered amendment before December 2026's issue.
- *Next:* issue December 2026 after the January refresh, with food, fiscal and growth; record each manifest's sha256 here.

**Banking stale limit: kept as registered (user decision, 6 December 2026, before any issue).** "Keep stale-9 and proceed with the registered issue plan."
- No extended limit, no backfill, no substitute series, and no waiting for a later IMF release to be treated as known at the December origin.
- *At each January refresh, before issuing:* run scripts/check-feeds.py and docs/studies/banking_shadow_coverage.clj at the origin. Then issue food, fiscal, growth and banking as scheduled. Record each input's latest published month and coverage beside its manifest. Record and commit each manifest's sha256 here before any outcome exists.
- *If commodity_tot is more than nine months old at an origin:* banking is issued exactly as registered. Missing exposure reads 0, so B1 and B2 may be nearly the base. The origin is marked here as **data-limited / effectively base** and still counts among the five. It is not skipped or replaced, because choosing origins by data availability could bias the evaluation.
- *Reading a failure:* if banking fails with several data-limited origins, the result is "no prospective evidence established under available publication coverage". It is not read as a failure of the commodity mechanism.
