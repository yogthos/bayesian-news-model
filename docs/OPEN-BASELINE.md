# The open baseline: study registration

Registered 8 December 2026, before any replacement input is chosen or any
refit scored. Changes to this plan are appended with a date, never edited
in place.

## Question

Which kinds can be issued from a world trained only on inputs cleared for
publication and commercial use (docs/INPUT-LICENCES.md's standard: verified
redistribution and intended use, attribution and share-alike handled,
reproducible editions; "unclear" is not open), and how much skill do they
keep?

The user chose this route on 7 December 2026 (ROUND3.md, Licensing).
t192-rerank's state and forecasts stay unpublished; they are the reference
the open world is compared with, never a baseline relabelled.

## What is fixed before any refit is scored

1. **Scope.** docs/DEPENDENCY-CLOSURE.md: no kind is open as built. Every
   kind of the political builder shares a core (COW material capabilities
   and intra-state wars, GMD fiscal, FRED's VIXCLS or PFOODINDEXM, and
   unclear inputs WID, Chinn-Ito, early Maddison, Gleditsch-Ward, Cline,
   Archigos); banking adds JST. The study covers the shared core first,
   then each kind's own inputs. No kind is selected from usability grades
   or from which files a run opens.
2. **Two closures, kept apart.** The *runtime closure*: what loading and
   stepping a trained world reads. The *retraining closure*: what
   reproducing the known run (r10-avail-clip) and fitting the open world
   reads, including derived files (data/runs/onsets-5/rows.tsv,
   data/slow/event-mix.tsv, resources/bnm). A kind is open only when both
   closures are. A hash of a derived file clears neither its upstream
   licences nor its reproducibility.
3. **How a replacement is chosen.** On licence, coverage and agreement
   alone, before any refit with it is scored:
   - its licence verified from the publisher's own terms, quoted;
   - its units, dates and coverage (countries, years) against the input it
     replaces;
   - on the overlap, its agreement with the replaced variable (level and
     change correlation, and the share of country-years where both exist),
     reported, not thresholded after the fact.
   Candidates and their checks are recorded here before the refit runs. A
   component with no open candidate is dropped, and the drop is recorded
   the same way.
4. **The refit.** The t192-rerank command with the inputs swapped and
   `:deferred-labels true`, replayed from 1870 (a live-capable world must be
   replayed under the deferred-label code; migration cannot repair the
   rows the issue-time code dropped). The known run is refitted from the
   open retraining closure, or its offsets are dropped; never reused.
5. **The decision rule, per kind.** On publication-correct labels (the
   outcomes resolved under the edition held at each row's known-at), at
   the country year node, origins 2003-2022 (the window CALIBRATION.md
   scores), Brier and log score against the kind's climatology:
   - **issued** when its Brier skill against climatology is positive with
     the 95% interval (block bootstrap by origin year, 2000 draws) above 0;
   - **held** otherwise, with its numbers published in the study, not
     issued.
   The skill lost against t192-rerank on the same rows is reported for
   every kind, never used to choose between candidates after the fact.
6. **Gates the open world must also pass.** The flag-off t192 parity on
   the code it runs (53/53), the add-only transition gate under deferred
   labels, and the runtime envelope (per-kind RSS, pending backlog and
   its oldest age, w/pending).

## Order of work

1. Extend the licence audit to every file of both closures.
2. For the shared core, in this order (every kind reads the first):
   conflict and war onsets and their counts, fiscal, the quarter nodes'
   third-party FRED series, then the unclear inputs.
3. Each kind's own inputs.
4. Refit and score under the rule above; the world's issued kinds are the
   ones it calls issued.

## Changes

**8 December 2026, before any candidate or refit score is seen (review).** Point 5's rule is replaced by:

1. **The usability gate, not Brier alone.** Per kind, bnm.usability's corrected, publication-correct criteria (CALIBRATION.md, usability review of t189-fp and its addendum), unchanged: usable as a ranking when the within-origin AUC's lower bound is above 0.5 and top-decile lift is at least 2; usable as probabilities when also the log skill's lower bound is above 0 and mean p over the rate is within 0.67-1.5; the model's AUC less the persistence ranking's reported, and "history does as well" when its lower bound is at or below 0. Added: Brier skill against climatology, a proper-score gate. A kind is **eligible** when it is usable as probabilities, and neither its Brier nor its log skill is harmful (lower bound of each above 0), and the persistence difference is reported beside it. Alert utility (top-decile alerts' precision and recall) is reported beside the grades, not gated.
2. **Intervals and multiplicity.** Block bootstrap over origin years, 2000 draws. These are claims of skill over 13 kinds, so the lower bounds are Holm-adjusted across the kinds at family-wise 0.05 (one-sided), per criterion.
3. **Scope.** The gate is applied at the country year node, so only country-year probabilities are eligible. Quarter, half-decade, regional and aggregate rows are labelled research wherever they are shown, until gates applied to their own scale and level pass.
4. **What passing means.** Origins 2003-2022 are development data the modelling programme has already used. Passing makes a kind *development-eligible* for a registered forward issue, not forward-validated. Its prospective scoring starts at its first issue, and the briefing and UI show that status ("development-eligible, scored forward since <date>"); nothing says out-of-sample proof.

**8 December 2026, review, still before any score.** A kind graded "history does as well" (the persistence difference's lower bound at or below 0) stays research: it is not headline-eligible, whatever its other grades.

## Candidates: conflict data (recorded 8 December 2026, before any refit)

The search is in docs/open/conflict-candidates.md. It quotes publisher terms; anything unfetchable is unclear. Spot-checked against DataCite: Cline v10 is CC BY 4.0, and Clio Infra's internal armed conflicts are CC0. Proposed, for review, with no refit run:

| COW / restricted input | Role | Proposal | Status of the replacement |
|---|---|---|---|
| COW Intra-State Wars, conflict onsets 1816-1945 | long catalogue before UCDP | Clio Infra "Armed conflicts (Internal)" (doi:10.34894/ZWKAH6): 32+ deaths, country-year yes/no, onset = a 0 to 1 change. Close to UCDP's 25-death threshold. | CC0 |
| COW Intra-State Wars, war onsets 1816-1945 | long catalogue before UCDP | **Dropped.** No open war-level (1,000+ deaths) source; Brecke states no licence, and the others derive from COW. war_onset's catalogue starts 1946. | none open |
| Archigos 4.1, coups 1875-1944 | long catalogue before Cline | **Dropped.** No licence stated, no open event-level replacement. coup starts 1945. | none open |
| Cline coups 1945- | modern catalogue | Kept; the audit row moves from unclear to yes-attr once the held file is confirmed to be the CC BY edition (fetch-slow.sh cites IDB-7095878, not 9651987_V10). | CC BY 4.0 |
| NMC tpop | denominator of urban share and soldiers per head | WDI SP.POP.TOTL (1960-), Maddison 2023 population before (already an input) | CC BY 4.0 |
| NMC upop | 5-year urbanisation change | WDI SP.URB.TOTL.IN.ZS (1960-), already the gauge's fallback; before 1960 missing. HYDE 3.3 is CC BY 4.0 but gridded, deferred. | CC BY 4.0 |
| NMC milex, milper | soldiers per head; change in spending per soldier | **Both gauges dropped.** SIPRI and its WDI codes are "no"; WDI's milper is 1985- only; WMEAT's terms unverified. | none open |
| the 3 COW NMC vintages | as-of editions of tpop/upop/milex/milper | Dropped with the variables; WDI's editions (wdi-editions.tsv) date the replacements. | - |

What follows from this (to be measured, not assumed): conflict_onset keeps a long history through Clio Infra; war_onset and coup learn from 1946 and 1945. The others-counts every kind reads take their pre-1946 war and coup counts from the same catalogues, so they lose that history.

**8 December 2026, review, still before any refit: the pre-1946 conflict target.** Clio Infra's internal conflicts are a new target, not a replacement for COW's: 32+ deaths, occurrence only, against COW's 1,000-death wars. Their zero semantics were checked in the copy we hold, V-Dem v16 Full+Others `e_miinterc` (CC BY-SA 4.0). The codebook says the source has only 1s and missing values. Following Brecke's instructions, V-Dem recodes missing as 0 for countries with at least one 1 anywhere in the 1500-present series, and leaves all-missing countries missing. The evidence script is docs/open/clio_check.clj; its input was extracted from vdem.RData with Rscript (country_text_id, year, e_miinterc). With an onset counted only at a 1 after an observed 0:

- 171 countries have a series, ending in 2000 for all of them. Six states have none (BHS BLZ BRN SSD TWN XKX): their long catalogue would be absent, not peaceful. There are 740 interior unobserved years. 13 runs start with no observed zero before them and are not onsets (4 of them in 1816-1945).
- There are 218 onsets in 1816-1945; 43 countries have more than one.
- Agreement within a year:
  - COW's 1816-1945 onsets are matched by Clio in 64 of 182 cases.
  - Clio's are matched by COW in 57 of 218.
  - On the overlap with UCDP, 1946-2000, UCDP's onsets are matched by Clio in 91 of 412 cases, and Clio's by UCDP in 79 of 150.

**Decision, on licence, coverage and agreement alone, with no refit run:** conflict_onset's long catalogue is dropped too, so it starts in 1946 like war_onset and coup. Clio agrees with UCDP on under a quarter of UCDP's onsets, so a Clio-UCDP splice would change what the label means in 1946. One operational target (UCDP from 1946) is kept for the whole history instead. Clio stays a candidate for a separately registered study, not this one.

**Bug found while checking coverage.** data/derived/political-states.csv (scripts/political-long.py, from Gleditsch-Ward names through `iso3_of_name`) is missing CIV, STP, SYC, VUT and YEM; their names didn't match. Their political units default to the modern start year. The file is a Gleditsch-Ward derivative (unclear) and is rebuilt from open inputs in this study, with an explicit code table and a test that every UCDP and Cline unit is in it. t192-rerank's reference keeps the file as it was, and that is recorded with the comparison.

**8 December 2026: Cline's held file.** data/raw/slow/coups/Coup-data-2.2.2.csv (sha256 a97286fc7a821e4d39f635ba79212204b9e141000e9638b83e759bed795c370d, 153,830 bytes, 1,161 events, downloaded by hand 17 October 2026) is checked against the published release:

- DataCite 10.13012/B2IDB-9651987_V10 (version 10, created 17 February 2026) is "Coup Data 2.2.2". Its landing page is databank.illinois.edu/datasets/IDB-7095878, the record fetch-slow.sh cites, so the citation was right. Its licence is CC BY 4.0, and v9 (2.2.1) is CC BY 4.0 too.
- The one change 2.2.2 documents against 2.2.1 is that the "conspiracy" designation was removed from coup_id 40411262025. In the held file that row (Guinea-Bissau, 26 November 2025) has conspiracy = 0.

The databank refuses scripted downloads, so the bytes can't be compared with the publisher's automatically. The hash above pins the held edition. Cline 2.2.2 moves from unclear to yes-attr (CC BY 4.0, cite the Cline Center Coup d'État Project, v2.2.2, doi:10.13012/B2IDB-9651987_V10).

**8 December 2026: state entry years, evidence before the rebuild.** The catalogue reads one thing from political-states.csv: each unit's entry year, through `:from` (pg/catalogue). The end year is never read, and a unit missing from the file defaults to the modern start year. docs/open/states_check.clj compares the current file with V-Dem v16 `v2svindep` (extracted from vdem.RData with Rscript), taking a unit's entry as the start of the independent run that reaches 2024-2025.

- **The current file is wrong in more cases than the five missing names.** scripts/political-long.py merges a state's interrupted spells with `min(lo, a)`. So EST, LVA, LTU (1991), DZA (1962), MAR and TUN (1956), MDG (1960), LBY (1951), MMR (1948), KOR (1948) and MNE (2006) are all at risk from 1946. Each is pre-modern independence followed by colonial or annexed years. CIV, STP, SYC, VUT and YEM are missing, so they also start in 1946. DMA and GRD have coup events, are in neither list (too small for the Gleditsch-Ward list), and also start in 1946. CMR, PNG and SLB differ by one year; CZE is 1993 in the file but continues Czechoslovakia in V-Dem.
- **`v2svindep` is Gleditsch and Ward's coding**, republished by V-Dem under CC BY-SA (codebook: "We use Gleditsch and Ward's (1999) coding of independent states"). V-Dem's licence doesn't clear an upstream whose own terms are unclear, so this is not automatically an open replacement. The decision on the source is open; see collab.
- V-Dem polities not independent at the frontier (DDR, YMD, the German and Italian states, PSE, HKG and others) are historical or dependent. They aren't units in the lattice, whose units are geo's modern countries.

**8 December 2026: the open state table and event assignment are built** (885ce96, f49070c; `jolt -A:tools -M -m bnm.open-political` writes data/derived/open/).

- **States** (bnm.open-states, resources/bnm/open/states-reviewed.edn). There are 195 rows over geo's 250 countries, and 56 exclusions: territories, plus PSE, NCL and SCG with reasons. Every row cites one Wikidata (CC0) statement by item, path and year, and the build records its exact time, precision and the item's revision; evidence is in resources/bnm/open/wikidata-evidence.edn. A row is automatic (UN admission and dated statements) only when its statements agree. Otherwise it is reviewed: 68 reviewed rows, each with a rationale. Gleditsch-Ward and v2svindep flagged rows for review and were not copied. Entry is recognised sovereign independence or legal continuity, for example:
  - RUS continues the USSR; SRB continues the FRY from 1992, not the SFRY;
  - VNM continues the DRV from 1954; DEU is the FRG from 1949;
  - YEM 1990; CZE and SVK 1993; SDN 1956 and SSD 2011;
  - IND 1947 (its founding UN membership was not sovereignty); UKR and BLR 1991; TLS 2002; ZWE 1980 (not the 1965 UDI).
- **Events** (bnm.open-events, resources/bnm/open/event-assignment.edn). All 123 UCDP location codes and 143 Cline country codes have explicit rows; an unknown code is an error, never a name match. An event is excluded when it falls before its unit's entry, or when its code is a defunct polity with no continuator (RVN, YAR before 1990, PDRY, GDR, Czechoslovakia, Hyderabad). Six USSR-coded conflicts on other republics' territory before 1991 are excluded conflict by conflict. War onsets are found over a conflict's whole run before assignment.
- **Against the old events.tsv** (conflict, war and coup rows): 1,911 old, 1,849 new; 71 dropped, 9 added; 80 exclusions logged in political-excluded.tsv. The old catalogue had mis-assigned or missing events, recorded here as corrections; t192-rerank's reference is untouched:
  - 9 South Vietnamese coups (Diem 1963 among them) were Vietnam's; now excluded.
  - 7 North Yemeni coups and 8 YAR conflict or war onsets before 1990 were Yemen's; now excluded.
  - 4 GDR coups (1953, 1971, 1989) were Germany's; now excluded.
  - Pre-independence colonial conflicts (KEN 1952, MOZ 1964, AGO 1961, MDG 1947, MYS 1948 and others) were onsets of states that didn't yet exist; now before entry.
  - **7 South Korean coups** (1960-1980, 2024) and **the 1964 and 1991 Soviet coups** were missing, because the name match failed; now Korea's and Russia's.
- A UCDP field holds a line break, so the files are read with an RFC 4180 reader (bnm.open-events/csv-rows), not bnm.episodes/parse-csv, which is line-based.

**8 December 2026: exclusion review before refit** (docs/open/exclusion-review.md, written by docs/open/exclusion_review.clj). It counts old against open events by unit and kind, overall and since 1990, and lists every exclusion. Reviewed by hand:

- **Since 1990** only KOR (+1 coup, 2024), RUS and SRB change.
  - RUS loses only the two 1990 Soviet-republic conflicts (376 Nagorno-Karabakh, 377 APF): Azerbaijani SSR territory, before Armenia and Azerbaijan entered (1991). All of Russia's post-1991 history, Chechnya and Dagestan included, is kept.
  - SRB lost 384 and 385 (Slovenia and Croatia, 1991) to "SRB enters 1992". UCDP's territory for them is Slovenia and Croatia, which entered in 1991, so they are now assigned to SVN and HRV by conflict row; this is tested. The rule had removed a major history silently, and the review caught it.
- **YEM** after 1990 is unchanged. **VNM** and **DEU** lose only RVN coups to 1975 and GDR coups to 1989. **PSE** and **SCG** have no conflict, war or coup events under either the old or the open catalogue: UCDP codes Israel-Palestine conflicts to Israel. So their exclusion from the state table removes no conflict history. They stay units of the GDELT surge kinds through those kinds' own events.
- The six USSR territorial exclusions are the 1946 Baltic and Ukrainian insurgencies and the two 1990 conflicts above; none falls after 1990.

**8 December 2026: fiscal (GMD) candidates, before any refit** (docs/open/fiscal-candidates.md).

- **GMD is confirmed no.** Its Research Use Terms v1.1 say "Do not re-host or redistribute it" and bar for-profit use "even purely internally".
- **IMF data is no without permission** (INPUT-LICENCES correction of this date). WEO, GFS, Public Finances in Modern History and the Historical Public Debt Database have no terms of their own, so the IMF's apply.
- **No open source matches GMD's global, long-run fiscal coverage.** Partial candidates:
  - AMECO, CC BY 4.0: about 42 EU and OECD countries, mostly from 1995, with dated vintages.
  - Eurostat gov_10a_main, yes-attr: EU and EFTA only.
  - The World Bank Fiscal Space Database (CC BY 4.0 on the catalogue, 204 countries, 1990-2025) and WDI's central-government series (from 1972) both carry IMF upstream, so they are unclear by the same rule.
  - The BoC-BoE Sovereign Default Database (yes-attr, 1960-2025, about 164 sovereigns) is a candidate for gmd_sovereign.
- No decision yet: it depends on the IMF question raised with the user, since permission would clear WEO and GFS directly.

## CPI and FX candidates, 8 December 2026

The IMF request is optional upside (user, 8 December). Every IMF-sourced input is replaced from open candidates or dropped, and any grant may only support a later registered change.

WDI's FP.CPI.TOTL.ZG and PA.NUS.FCRF are IMF IFS (docs/open/wdi-sources.md). They feed the slow layer's economy/inflation and finance/fx_per_usd. They also feed two kinds' onset labels in bnm.economic-events:
- inflation_crisis: 40% or more, the first year of a run;
- currency_crisis: Laeven-Valencia's depreciation rule.

docs/open/cpi_fx_check.clj compares open candidates with the WDI values on four measures:
- coverage of WDI's country-years;
- agreement: within 1 point or 5% for inflation, within 2 points or 5% for depreciation;
- onsets, recomputed by the same rules over the country-years both cover;
- WDI onsets in years no candidate covers.

| candidate | country-years | overlap with WDI (share of WDI) | not in WDI | agree | onsets both | WDI only | candidate only |
|---|---|---|---|---|---|---|---|
| FAOSTAT general CPI (annual mean) | 5100 | 4497 (49.1%) | 603 | 98.6% | 23 | 1 | 6 |
| BIS long CPI | 4708 | 3187 (34.8%) | 1521 | 96.7% | 20 | 3 | 3 |
| BIS, FAOSTAT where BIS lacks | 8272 | 6174 (67.5%) | 2098 | 97.3% | 41 | 4 | 7 |
| BIS WS_XRU (annual average), depreciation | 12004 | 10766 (87.4%) | 1238 | 98.3% | 237 | 26 | 27 |

**FX: BIS WS_XRU qualifies.**
- BIS terms are yes-attr (INPUT-LICENCES row B).
- It covers 87% of WDI's FX country-years.
- Only 8 of WDI's 273 currency-crisis onsets fall in years BIS lacks: COD 1964 and 1976, ECU 1983, 1988 and 1998, SOM 1982 and 1988, SYR 2022.
- The 27 areas BIS lacks are mostly territories and dollar or euro users: AND, ECU, LIE, MCO, PRI, TLS and others.
- Where both cover, 26 WDI-only and 27 BIS-only onsets differ. Most likely causes are official versus market rates and redenominations; the next step checks them case by case.

**CPI: the open candidates lose most of the inflation-crisis history.**
- FAOSTAT starts in 2001. BIS long CPI covers about 60 economies, some from the 17th century.
- Together they cover 67.5% of WDI's inflation country-years.
- 71 of WDI's 116 inflation-crisis onsets fall in years neither covers: 3 in the 1960s, 5 in the 1970s, 26 in the 1980s, 36 in the 1990s and 1 in the 2000s. These are mostly the hyperinflations outside the BIS set.
- Within the overlap the labels agree well: 41 both, 4 WDI only, 7 candidate only.
- Only NRU, TUV and XKX have no open CPI at all.

**FAOSTAT's general CPI may not be open itself.**
- 57,692 of its 65,108 general-index values carry flag X, "Value from external organization".
- The FAO database terms say third-party data "may not be redistributed or reused without the consent of the original data provider", with conditions "included in the dataset metadata".
- The CP metadata (fenixservices.fao.org) returned HTTP 521 throughout today.
- So the FAOSTAT rows are pending until that metadata names the external organisation. If it is the IMF, the open CPI is BIS alone: 34.8% of WDI.
- The food CPI used for food_price_shock needs the same check.

Not yet decided: whether inflation_crisis keeps a reduced label history (BIS economies throughout, the rest from 2001), or is held. That is part of the reduced-scope report, after the fiscal record.

## Fiscal record, 8 December 2026

This is recorded without the IMF (user, 8 December: the request is optional upside).

**Dropped gauges, no open replacement:**
- the GMD fiscal series (fiscal.csv, fiscal-series.tsv);
- WDI GC.DOD.TOTL.GD.ZS and GC.TAX.TOTL.GD.ZS (IMF GFS upstream).

AMECO (CC BY 4.0, about 42 countries from 1995) is too narrow to stand in for a global gauge. It stays a candidate for a later registered study. External debt (WDI DT.DOD.DECT.GN.ZS, World Bank IDS) is unaffected.

**fiscal_consolidation is held.** Its target rule reads GMD's general-government balance and expenditure. No open source has them outside AMECO's countries. The kind returns only by a registered change: either an AMECO-scope variant or a later open source.

**sovereign_default becomes a redefined kind on BoC-BoE, or is held.** Every current label source is no or unclear:
- LV2018 is an IMF working paper;
- Reinhart-Rogoff is unclear;
- GMD's crisis years are no.

The BoC-BoE Sovereign Default Database is yes-attr. docs/open/sovereign_check.clj compares its onsets with the current catalogue, counting a match as the same country within a year:
- The current catalogue has 381 onsets (1802-2023). 144 fall before 1960, BoC-BoE's first year, and would be lost.
- From 1960 there are 237 current onsets. BoC-BoE matches 106 of them, misses 131 and adds 109 of its own.
- The difference is semantic. BoC-BoE dates the start of any run of positive default stock, including arrears to official creditors (Paris Club, IMF, other governments) and domestic debt. LV/RR date defaults and restructurings of mostly private external debt. The current catalogue also takes GMD's crisis years, which account for many of the 2018-2023 current-only rows.
- **Bug found:** docs/studies/sovereign_catalogues.py emits a run already under way in BoC-BoE's first year (1960) as an onset. Examples: BGR, CHN, CUB, GRC, HUN, POL, ROU, RUS 1960. These are left-censored, not onsets. The open builder must drop a run whose first year is the coverage start.

So BoC-BoE is not a drop-in for the old labels. Using it makes sovereign_default a different target: the onset of arrears on any sovereign debt, from 1961. Its skill cannot be compared with the old kind's, so it needs its own registered refit and evaluation. The reduced-scope report states this as a choice.

## Reduced scope, 8 December 2026 (before any refit)

What the open world can be trained on, now that the IMF is no longer a dependency, measured before any refit is scored.

**The slow layer** (data/slow/variables.tsv, 194 variables, every kind reads it). docs/open/scope_check.clj sorts each variable into one of four statuses:
- **open:** as held.
- **replace:** a named open candidate. That is BIS for CPI and FX, the agency original for a public-domain FRED series, and the World Bank Pink Sheet (CC BY 4.0) for the IMF commodity prices on FRED.
- **pending:** upstream terms unread.
- **blocked:** no or unclear, with no candidate.

| domain | open | replace | pending | blocked |
|---|---|---|---|---|
| climate | 3 | 0 | 0 | 7 |
| commodities | 0 | 5 | 0 | 0 |
| debt | 2 | 0 | 0 | 5 |
| economy | 11 | 5 | 4 | 1 |
| energy | 4 | 7 | 3 | 18 |
| finance | 10 | 12 | 2 | 17 |
| food | 11 | 6 | 2 | 2 |
| markets | 0 | 0 | 1 | 2 |
| people | 2 | 0 | 6 | 0 |
| politics | 7 | 0 | 0 | 0 |
| regime | 9 | 0 | 0 | 0 |
| state | 1 | 0 | 0 | 3 |
| technology | 9 | 1 | 5 | 1 |
| trade | 2 | 4 | 0 | 3 |
| uncertainty | 1 | 0 | 0 | 0 |
| all 194 | 72 | 40 | 23 | 59 |

The blocked 59, by source:
- **OWID third-party energy and emissions (12):** coal, gas, oil production and consumption, CO2. The Energy Institute's Statistical Review behind it has not been read.
- **FRED (11):** 10 third-party series (VIX, S&P 500, Nasdaq, Moody's spreads, Case-Shiller, the mortgage rate, NFCI, Michigan sentiment and rail carloads), plus STLFSI4, since FRED's own series fall under item (p).
- **IMF via WDI (8):** reserves, current account, FDI, remittances, broad money, private credit, government debt and tax. CPI and FX are not in this count, because they are replaced.
- **IRR exchange-rate regimes (8)**, **JODI (7)**, **UN Comtrade shares via WDI (6)**, **EM-DAT (3)**, **SIPRI (2)**, IMF PCTOT (1) and GISTEMP (1).

The pending 23 are UN DESA population (4), ILO unemployment (2), IEA energy (3), ITU, WIPO and NCSES technology (5), UN IGME infant mortality, FAOSTAT CP (3), OECD (4) and NBER recession dates. Reading their terms is the cheapest gain: it decides 23 variables, and population also decides the NMC replacement.

**Labels, by kind:**

| kind | label source after replacement | status |
|---|---|---|
| conflict_onset, war_onset | UCDP ACD | open (replaced) |
| coup | Cline 2.2.2 | open (cleared) |
| protest_surge, violence_surge | GDELT bins | open |
| growth_collapse | Maddison, then WDI GDP per head (World Bank national accounts) | open |
| currency_crisis | BIS WS_XRU by Laeven-Valencia's rule; the RR part drops | open; 8 of 273 onsets lost |
| inflation_crisis | BIS long CPI, FAOSTAT from 2001 if cleared | reduced: 71 of 116 onsets uncovered (45 with FAOSTAT pending) |
| food_price_shock | FAOSTAT food CPI | pending (FAOSTAT CP upstream) |
| market_crash | OECD share prices | pending (OECD terms) |
| banking_crisis | ESRB only (50 EU rows); LV2026 is an IMF WP | reduced to Europe, or held |
| sovereign_default | BoC-BoE, redefined as arrears onsets from 1961 | redefined, or held |
| fiscal_consolidation | none (GMD) | held |

Six kinds keep their labels whole or nearly so: the two conflict kinds, coup, the two surge kinds and growth_collapse. currency_crisis keeps its labels with a small loss. The rest are pending, reduced, redefined or held. Their feature set loses most of the blocked finance and energy gauges, so the economic kinds will lose more skill than the political ones. The refit's usability gate decides which are eligible. Nothing is chosen here from expected skill.

Next, in order:
1. Read the pending upstream terms (a browser read; the sites refuse scripted fetches).
2. Build the open inputs: BIS FX and CPI, Pink Sheet commodities, agency originals for the public FRED series, and BoC-BoE with left-censored runs dropped.
3. Plumb them into the refit, then run the gates.

## FX reconciliation and scope choices, 8 December 2026 (before any refit)

**FX** (docs/open/fx_reconcile.clj). The 26/27 onset differences, case by case.

**Mappings applied to BIS WS_XRU** (annual averages, the longest series per area):
- A rate below 0.0001 is unknown. The BIS publishes six decimals, so a pre-redenomination rate like Brazil's in 1963-64 steps by 100% per unit of rounding. Those years gave spurious 100% depreciations.
- Syria from 2011 is unknown. The BIS holds the 1988 peg (11.225) through 2016, while the official rate went to 460. This is the only flat BIS run of four or more years in which WDI moved 30% or more.

**The rule's qualifying years, before the five-year window** (depreciation ≥ 30% and ≥ 10 points above the year before). Over the 10,349 country-years both cover, each source has 364 and they disagree on 24:
- **WDI's euro changeover (4): CYP 2008, IRL 1999, LVA 2014, MLT 2008.** WDI switches from the national currency to the euro without converting, giving a spurious 34-118% "depreciation". BIS converts. BIS is right, and these four WDI onsets are artefacts.
- **Thresholds within rounding of the annual averages (4): PHL 1983 (30.1 vs 29.8), PRT 1983, THA 1998, UKR 1998.** These are noise at the threshold. Neither source is wrong.
- **Multiple official rates, a different one chosen, or a different year (10):**
  - CHL 1983 and MEX 1983 and 1987 (dual rates of the debt crisis);
  - HUN 1976 (commercial vs non-commercial rate);
  - PHL 1962 (decontrol);
  - VEN 2010 and 2011 (the 2010 devaluation dated a year apart);
  - YEM 2018 and 2019 (rates after the central bank split);
  - SRB 2001 (the dinar unification, which WDI dates to 2000).
  The crisis is in both sources; its year or size differs.
- **Guinea-Bissau 1984-1995 (6).** The two peso series disagree outright: WDI shows appreciation in 1987 and 1991, BIS strong depreciation. The source documents were not checked to say which is right. BIS is taken and GNB 1984-1995 is flagged.

After windowing, 19 and 21 onsets differ (with the mappings). Most come from the window chaining, not from the rates: COD 1999/2001, MNG, VNM, SDN, ZMB and AGO have identical depreciations, but one shifted earlier onset moves every later one.

**Choice:** currency_crisis is labelled from BIS WS_XRU with these mappings. Recorded losses:
- 8 onsets fall where BIS has no data (above);
- Syria's 2011 and 2016 onsets become unknown, not calm;
- the 4 euro-changeover artefacts drop, which corrects WDI rather than losing anything.

**Scope choices for this baseline:**
- **sovereign_default: held.** BoC-BoE arrears runs are a different target. A redefined kind needs its own study, and any candidate must drop left-censored first-year runs.
- **fiscal_consolidation: held.** GMD and GFS gauges drop.
- **inflation_crisis: BIS long CPI only.** FAOSTAT stays pending; restoring it later is a new input change. Labels exist only for country-years BIS covers. The 71 of 116 WDI onsets in years no open CPI covers (more under BIS alone) are reported as lost. Uncovered country-years are missing, never calm.
- **banking_crisis: held.** ESRB alone covers European countries only. Issuing it would need a covered-region candidate with matching UI and eligibility scope, and that is not predeclared here.
- **food_price_shock and market_crash:** pending on FAOSTAT and OECD terms. They are excluded until those are read.

## Refit plumbing: an overlay data directory, 8 December 2026

The refit reads its inputs from about 15 hard-wired paths (`bnm.base/inputs`, the 69 files). Rather than thread a path map through them, the open refit runs in an **overlay**: a directory whose `data/` holds only the open closure.

- An open file is linked to the original.
- A replaced file is linked to its open build under data/derived/open/.
- A blocked or pending file is **absent**, so any read of it fails loudly instead of leaking in.

The code is unchanged, so t192's flag-off parity is untouched. The overlay builder will record each file's hash in the refit manifest.

The 69 inputs, by what the overlay holds:

| input | overlay | state |
|---|---|---|
| slow/series.tsv, slow/variables.tsv | open build (bnm.open-slow): 89 of 194 variables | built (62ed0b6) |
| derived/political-states.csv | open build (bnm.open-states) | built |
| derived/econ-events.csv, econ-coverage.csv (+ econ-gaps.csv) | open build: currency and inflation (bnm.open-econ), plus growth_collapse (Maddison and WDI GDP per head, both open) | currency and inflation built; growth to add |
| slow/events.tsv, derived/onset-history.tsv, slow/coverage.tsv | open build: UCDP/Cline onsets (bnm.open-events), GDELT surges; no banking (held), no market_crash (pending OECD) | to build (merge) |
| derived/political-long.csv | open build from the open events | to build |
| derived/political-annual.csv | open build: V-Dem, Maddison, and the NMC replacements (WDI/Maddison population, which waits on UN DESA terms; urbanisation from 1960); military gauges dropped | to build |
| derived/global-monthly.tsv | open build: BIS EER, Pink Sheet food and oil; VIX and BAA dropped | to build |
| fast/series.tsv | open build: BIS XRU and Pink Sheet; the OECD-via-FRED spread and PortWatch dropped | to build |
| derived/lattice-annual.csv | open build: BVX (CC0) and EPWT; MV, WID, GDD and Romer dropped | to build |
| derived/rer-annual.tsv | open build from BIS FX and CPI (port of scripts/rer-annual.py) | to build |
| raw/slow/pwt/pwt110-full.csv, raw/vintages/MANIFEST.tsv | linked | open |
| raw/vintages: Maddison, PWT, V-Dem editions | linked where the edition's licence is verified; otherwise absent | to check per edition |
| raw/vintages/wdi (first-published, 2 editions) | linked for World Bank-own codes; SP.POP.GROW waits on UN DESA | partly pending |
| fiscal.csv, fiscal-series.tsv (GMD), jst-credit-gap.csv and jst.csv (JST), kaopen.csv (Chinn-Ito), lv2026.csv and the LV vintages (IMF), rr/onsets.csv (RR), cow-nmc vintages (COW), sovereign-boc*.csv (held kind), lattice-quarterly.csv (OECD, pending) | absent | blocked, held or pending |
| runs/r10-avail-clip/preds.tsv (the known run) | absent: refitted from the open closure or its offsets dropped (point 4) | to decide at refit |

## Availability and the Pink Sheet, 9 December 2026 (review)

**Each replacement uses its own source's availability**, never the replaced variable's lag.
- BIS annual CPI and exchange rates (bnm.open-slow/bis-annual): year Y is out at its December plus the unit's own ragged edge in the BIS download (16 October 2026, resources/bnm/ragged.edn). The edge is download month less the unit's last monthly observation, at least 1. A unit more than 13 months behind has stopped and keeps 1 for the years it reported. A unit with only annual BIS data is dated by its last annual value's December: conservative where the true lag is unknown.
- In the built series this gives:
  - inflation: lag 1 for 4,471 country-years, 2-3 for 192, 10 for 45;
  - FX: lag 1 for 10,458, 2-7 for 1,241, 9-13 for 227.
  WDI's flat 9 months is gone. The variables' source column now starts "Open baseline:", so the BIS ragged rule is not applied a second time on top.
- Agency series, when fetched, will be dated from each agency's release calendar or edition dates. Where those are unknown, the series stays out.

**The Pink Sheet is pending.** Its Description sheet names third-party price sources (Bloomberg, Energy Intelligence Group, OPEC and others). A World Bank CC BY label on the catalogue entry does not clear them under the carry-through rule. Its 15 replacements are left out of the open slow layer, now 74 variables (72 open, 2 replaced). They are also left out of the open global-monthly (food, oil) and fast series (energy, fertiliser, food) until the price sources are reconciled. What is lost: every commodity price and index in the slow layer, and the fast layer's commodity block.

**Deferred labels over gaps (b13a274).** A row over an interior gap stays pending until an edition fills it, then resolves once. Later editions give the same label. A gap still unfilled when the frontier is more than five years past the window leaves that unit out, as an ended unit is, so the backlog cannot grow without bound. The latest-open-HEAD flag-off gate must cover 203a14f and b13a274.

## Interior gaps stay pending; builders so far, 9 December 2026 (review)

**The five-year gap expiry is withdrawn.** A window over an interior gap stays pending until an edition fills it, however far behind the frontier it falls. No unit is dropped for a gap. An exception needs either a publisher or edition marking the country-year as permanently unavailable, or a real-edition validation of a source-specific terminal-gap rule. Any such exception is appended here before scores, with counts per unit and kind. If the pending growth backlog proves a problem, the kind is held. Its labels are not expired. The lattice's pending counts (unresolved, oldest unresolved, oldest age) report the backlog.

**Gap counts.** From 1946, docs/open/coverage-manifest.tsv:
- currency: 1 unit, 12 years (Zimbabwe);
- inflation: none;
- growth_collapse: 49 units, 767 years. Mostly Maddison's benchmark-only years before 1950, where fifteen growth years have not built up, and the post-Soviet restarts 1989-95.

**Held builder bug, fixed (growth gaps).** bnm.economic-events wrote gaps for currency and inflation only, so years the growth rule cannot read counted as calm. Its -main now writes growth gaps too. t192's shared data is not rebuilt, so the fix reaches t192 only through a registered change.

**Coverage manifest.** docs/open/coverage-manifest.tsv lists units, onsets and gaps per kind. growth_collapse adds 22 units over the held catalogue (the open state table): AND ATG CIV DMA FSM GRD KIR KNA LCA MCO MHL NRU PLW SMR STP SYC TON TUV VCT VUT WSM YEM.

**Builders written** (data/derived/open/):
- events.tsv, coverage.tsv and onset-history.tsv (bnm.onset-history, a byte-identical port of scripts/onset-history.py). Conflict and war from UCDP, coups from Cline, surges from GDELT. Banking (held) and market crashes (OECD, pending) are left out.
- political-long.csv: header only.
- political-annual.csv: V-Dem and Maddison only. NMC's gauges read nothing, and the WDI urban fallback is pending with UN DESA.
- global-monthly.tsv: the BIS dollar index only. Byte-identical to the held rows.
- fast-series.tsv: BIS exchange rates only. Byte-identical to the held fast/fx rows.

A political kind whose long catalogue is empty starts at its modern first year (cec769c). t192's catalogues are unchanged.

**Still to build:** lattice-annual (BVX, EPWT, after per-source terms checks), rer-annual (from the open FX and CPI), agency fetches, and the overlay with its hash manifest and filtered vintage MANIFEST.

## lattice-annual upstreams, 9 December 2026

The carry-through rule leaves none of lattice-annual open. Sources were read 9 December 2026.

- **BVX (bvx_bank_ret, bvx_bank_crash, bvx_nonfin_ret): unclear.** The Dataverse kit is CC0, with its terms, access and restriction fields empty. But the paper (NBER w26908, section III) builds the bank equity indexes from "premade bank equity indexes from Global Financial Data ... Datastream", plus newspapers and the Yale ICF. From 1980 the monthly series are "mainly" Datastream. No vendor permission is cited. Left out, like the Pink Sheet.
- **EPWT 7.0 (epwt_labour_share, epwt_profit_rate): unclear.** The documentation (ufrgs.br/ppge, Documentation-EPWT-7.0.pdf) names PWT 10.0 as the main source for LabShare, delta and the capital stock. LabShare gaps are filled from ILO, the Conference Board (proprietary terms) and older EPWT versions. rnat2017 is the net rate, (1 - LabShare) x rhonat2017 - delta, so it inherits LabShare's sources. The EPWT states no licence. Left out.
  - Candidate: the same formula from PWT 10.0 alone (labsh, delta, capital stock; PWT is already an open input), without the gap-fills. Coverage loss to measure before adoption. The held extract (pwt110-full.csv) has rkna, an index, but not rnna, the capital level the formula needs, so the candidate waits on a fuller PWT 11 download (CC BY 4.0). PWT 11 has labsh, rgdpna and delta for 139 countries and 7,747 country-years, against EPWT's 170 and 8,116.
- MV, WID, Romer (no licence) and GDD (IMF) were already dropped.

So data/derived/open/lattice-annual.csv is a header only, and the banking gauges and the WID inequality columns of the year row read nothing. Banking is held anyway.

## The open base's command: diff against t192-rerank, 9 December 2026 (draft for review)

**Scope.** The open base runs eight kinds: conflict_onset, war_onset, coup, protest_surge, violence_surge, currency_crisis, inflation_crisis and growth_collapse. Deferred labels are on, through `--set ... :deferred-labels true`. It is selected explicitly, with its own command, inputs (the overlay's OVERLAY.tsv), fingerprint and store root. Kimi agreed this on 7 December.

| t192 option | open base | why |
|---|---|---|
| --known r10-avail-clip | --known r10-open | r10's command refitted on the overlay; manifest and hash pinned (review: option (i)) |
| (none) | --kinds the eight | new: catalogues and steps of these kinds only; no held kind's file is read |
| --without-relations, --end, --gauge-std stable, --at-risk catalogue, --at-risk-published true | kept | read no held file |
| --set {...} | kept, plus :deferred-labels true | |
| --kind-set | banking's entry dropped | the other kinds' entries kept |
| --at-risk-train-published inflation_crisis,fiscal_consolidation | inflation_crisis | fiscal is held |
| --aftermath-gauges growth_collapse | kept | its kernels read the run's kinds' known onsets, now the eight open kinds; banking, sovereign and market onsets are no longer among them |
| --recalibrate-intercept inflation_crisis | kept | reads the kind's own forecasts and outcomes |
| --leading, --leading-priors, --lead-std history, --frailty-gauges | dropped | growth's leading gauges are BAA, the VIX (FRED third party) and the US curve (Treasury yields, an agency fetch not made); no other open kind has a leading set |
| --dated-credit, --theory-offset, --theory-world, --theory-outside-panel, --recession-hold rows | dropped | banking's alone (bnm.lattice-banking) |
| --kind-theory, --shapes, --impute, --theory-decay | dropped (see below) | every open kind's declared theory reads a series that is not open |
| --global-theory, --global-driver-precision, --direction-gauges, --direction-at, --market-rerank | dropped | market crashes' |
| --theory-half-life, --theory-half-life-level, --sovereign-catalogue | dropped | sovereign defaults' |

**The kind theories.** bnm.kind-theory/check-loaded refuses a theory whose series are not loaded, so the overlay fails closed here. What each open kind's theory reads that is not open:
- currency_crisis: debt/current_account_gdp and debt/reserves_months (IMF), finance/fx_peg (Ilzetzki-Reinhart-Rogoff);
- inflation_crisis@monthly: debt/reserves_months (IMF), economy/cpi_general (FAOSTAT CP, pending);
- coup: economy/cpi_general (pending), people/infant_mortality (UN IGME, pending).
Proposal: drop the four theory options in the open base rather than edit theories after seeing which inputs survive. A reduced theory would be a new theory, registered on its own before any score. If FAOSTAT CP and UN IGME are cleared later, coup's and inflation's theories return as a registered change.

## V-Dem editions, per edition, 9 December 2026

These were read from archived release pages, the codebooks and the vdemdata repository at each tag.
- **v10, v11, v11.1: CC BY-SA 4.0.** The archived release pages (web.archive.org 2020-04-08, 2021-03-12, 2021-04-13) say "The V-Dem datasets are available under the Creative Commons Attribution-ShareAlike License" and link the 4.0 text. Linked in the overlay.
- **v12, v13, v14, v15: no licence found.** The dataset pages captured 2022-2025 carry no licence wording. Every codebook front matter says "Copyright ... V-Dem Institute / All rights reserved". The vdemdata repository says GPL-3 for the package and nothing about data/vdem.RData. Absent from the overlay. An archive outage cut short the search of other site pages for 2022-2025, so a later find may clear them, as a registered change.
- v16 (the current file, political-annual.csv) is CC BY-SA 4.0 on today's page.
- Effect: origins from 2022 to v16's release read V-Dem as of v11.1 or the release table rather than v12-v15. That is older information, never later, so availability is not breached; only the vintage detail is lost.

## The open base, registered (d89d756); fail-closed smoke, 9 December 2026

- **bnm.base/open-command**: the agreed diff, with deferred labels in --set and `--kinds` (the eight). `open-inputs` reads the overlay's OVERLAY.tsv and refuses outside an overlay. `open-kinds` and `open-known` (r10-open) are also defined there.
- **bnm.world/\*base\***: :t192 by default; :open only through `world-step --base open`. The open fingerprint adds `:base :open`, carries its own command and inputs, and its own store root follows from that: check-base! refuses to step a world under another base's fingerprint. An open world refuses to step a held kind. t192's command, inputs and fingerprint are unchanged.
- **bnm.open-smoke** (tools): in an overlay under --base open, it builds every open kind's catalogue and spec, then steps each through its whole first leg (to END, 24047), recording every file opened. It exits 1 on a build or step failure or on any read under data/ that OVERLAY.tsv does not hold (the open known run excepted). The pre-run with an empty known run passes: all eight specs carry deferred labels, 22 files are read, and none is unapproved. The run of record waits on r10-open.
- **Readers that skip a missing file silently and read nothing:** the JST credit gap, bnm.waves' intensity, vintage editions whose tidy file is absent (MANIFEST is filtered to match), and the WDI archive table. None can let a restricted row in. They are recorded here because they do not fail loudly.
- **r10-open** is running on the overlay: rows first (onsets-5's command, the five political kinds), then r10-avail-clip's command kind by kind, on code d89d756 and jolt v0.8.34. Hashes of the rows, the preds and OVERLAY.tsv are pinned at the end.

## Required inputs and declared absences, asserted; V-Dem freshness, 9 December 2026 (review)

**OVERLAY.tsv now classes every entry**, with each file's data-row count. 30 required, 5 declared empty (GMD fiscal, Chinn-Ito, Reinhart-Rogoff, lattice-annual, political-long; political-long is the open build's own header), 37 declared absent. bnm.open-overlay/check-overlay fails the smoke when:
- a required file is missing or has no rows;
- a declared-empty file has rows, or a declared absence exists;
- a silent reader's file is not declared as that reader needs. The WDI archive must be required; the JST credit gap, banking's alone, must be declared absent;
- a MANIFEST edition lacks a nonempty tidy file, the case bnm.known's vintage reader would skip silently.
The pre-run passes. Its first run caught political-long classed as required, now declared empty.

**V-Dem freshness at the affected origins.** With v12-v15 absent, the newest edition held between March 2022 and v16 (March 2026) is v11.1, whose last year is 2020:

| origins | edition t192 reads | its last year | open reads | its last year | years staler |
|---|---|---|---|---|---|
| 2022-03 to 2023-02 | v12 | 2021 | v11.1 | 2020 | 1 |
| 2023-03 to 2024-02 | v13 | 2022 | v11.1 | 2020 | 2 |
| 2024-03 to 2025-02 | v14 | 2023 | v11.1 | 2020 | 3 |
| 2025-03 to 2026-02 | v15 | 2024 | v11.1 | 2020 | 4 |

Country coverage is the same (179 countries in each edition's last year). The year row's V-Dem gauges at these origins read values one to four years older than t192's. That is a freshness loss, not an equivalence, and it is reported with the scores.

## BIS missing values read as numbers: found by the open world run, fixed (10 December 2026)

The first open world run on 37c0690 failed at `step 24047 growth_collapse`: a divide by zero in augur's SPD solve, at the step from 1918-09. Traced back:
- the first NaN in the kind's state was at t=22995, in the quarter-w2 book of s/western-europe, r/europe and world;
- the quarter-w2 input behind it was :inflation, NaN for BEL from 22994 (1916-03);
- the open series held literal `NaN` values: 38 rows (economy/inflation BEL 1915-20, 1941-44 and DEU 1925; finance/fx_per_usd BGR and KHM). BIS writes NaN where an observation is missing, and the BIS readers parsed it as a number.

The fix (TDD):
- `oe/obs` reads an observation as a finite double or nil, and every BIS reader uses it (bis-fx, bis-cpi, last-months, open-global, open-fast).
- Rebuilt, the open series loses exactly those 38 rows and nothing else; variables and lags are unchanged.
- The econ catalogue now marks those years unknown: four new gap runs (BEL inflation 1915-20 and 1941-44, BGR and KHM currency) and DEU's inflation coverage starting a year later. Before the fix, those years were read as known calm years, which is false calm.
- The held t192 series has no NaN; the t192 path is unaffected.

Fail-closed additions:
- check-overlay fails on any non-finite field in a required table;
- bnm.open-smoke steps every open kind through its whole first leg (24 months did not reach 1918), and fails a kind whose stepping throws.

r10-open is refit on the fixed series (onsets reads data/slow/series.tsv), and the resource run starts over on the new HEAD.

## Open resource evidence, growth held, and `transition!` (11 December 2026)

**Resource run on dc09a34** (release binary, overlay of record; openworld-dc09a34.txt):
- The 8 kinds stepped to 24047, then 24312, then 24323. Every step exits 0, and sidecar = state for every kind.
- Peak RSS for the seven kinds: 0.9–2.2 GB to 24047, 4.5–6.1 GB after. The live 11-month step takes 1–2.7 min per kind, mostly the 23–30 s spec build.
- growth_collapse is reported apart from them: 46,668 of 48,141 deferred rows unresolved, the oldest 1,881 months, windows over permanent interior gaps (82 units, mostly Maddison benchmark years). Its state is 233 MB, its step peaked at 9.66 GB and forecast-from-state at 10.86 GB.

**growth_collapse is held** (review, 9 December). `base/open-held` removes it from the stepped open world (`w/all-kinds`), and a step of it is refused, giving the reason. Its catalogue is still built, since it feeds the other kinds' aftermath gauges, so the command and its fingerprint are unchanged. It returns only with a publisher- or edition-backed permanent-gap rule, validated and registered for its source. Never through an age cutoff or for memory. This is not a licence failure.

**`transition!`** (ROUND3 item 8):
- `w/transition-kind! root t kind` and `w/commit-transition! root t reason` move a live world onto a new edition of its inputs without a replay. Each kind's saved state is stepped on, on its spec rebuilt from the new inputs, to a month past the world's.
- The world changes only at the barrier, whole. The manifest records `:transitioned-from`, `:input-changes` (path, from, to) and the reason.
- It refuses when:
  - anything but the inputs differs (code, toolchain, command or base: a migration);
  - no input differs (a step);
  - no month has closed;
  - a kind is missing, or stepped from another world or on another edition.
- CLI: `world-step transition ROOT T KIND`, `world-step commit-transition ROOT T REASON`.

Its acceptance test is Gate 1, the add-only fork against uninterrupted continuation. It runs with the agreed proofs once the cut month T is chosen and its rows are checked to resolve on time.

## Political coverage overclaimed by one month: fixed for the open base (11 December 2026)

Gate 1's add-only check (E0 cut at T = 24318) failed in 784 places. The cause is a real defect in the political catalogues:
- political onsets are stored at their quarter's first month;
- `pg/catalogue` set `:through` to `3*(inc coverage-q)`, the first month after the last complete quarter;
- every reader takes `:through` inclusively (`hi <= through` in outcome, onset-in? and decided).

So a frontier on a quarter end decided the next quarter's first month as calm: conflict and war, frontier 2025-12, read January 2026 as covered. An onset there would have been missed. Coup, protest and violence did not overclaim, because their frontiers lay past their last complete quarter.

The fix:
- `--political-through last-covered`, in the open command, so the open fingerprint records it, sets `:through-rule :last-covered`: coverage ends at the last complete quarter's last month;
- t192's command does not carry it, and its rule is unchanged (tests);
- the open catalogues now end at 24311 for conflict, war and coup (frontiers 2025-12 and 2026-01) and at 24320 for protest and violence (2026-11).

r10-open is unaffected: bnm.onsets labels at quarter level (`q + window <= last-q`) and never reads this `:through`. Its manifest stands.

**t192 keeps the defect, as the frozen reference.** Its count, the labels and at-risk rows touching an overclaimed month, is measured separately. Correcting t192, or minting a new reference, is the user's decision.

## Learning sets read at resolution; no label before it is known (11 December 2026)

Gate 1 on 5f0b32b failed as preregistered. Model state, forecasts and outcomes (bar `:edition`) were identical; pending rows were not:
- **Learning sets frozen at issue.** Under `:at-risk-train-final`, a deferred row froze its `:learn-units` (at risk on the final data) from the edition held at issue. A run that took an edition later froze different sets, for example conflict CMR, at risk under E0 and not under E1. Those rows would have been learned differently.
- **Labels stored before they were known.** A row decided before its known-at was stored with its label while it waited, so pending depended on how early an edition was held.

The open command now sets both of these, and t192's is unchanged:
- `:learn-at-resolution true`: a row freezes only its scored units, window, origin and place. `:resolve` reads the learning set (and `:learn false` when it is empty) from the resolving edition, at the row's origin.
- `:label-when-known true`: a row decided before it is known waits undecided and is decided again at each step until known.

Tests cover each: a learning set read at resolution, `:learn false` at resolution, no label before known, each label once, an add-only fork equal every month, and a cold resume. Gate 1 is rerun with the same comparison.

## The usability gate on the open world (9 December 2026)

Scored on Gate 1's U (24323, code 0085520) with bnm.usability `--base open` at 5cbd60b: the year node, countries, December origins 2003-2022, the open base's catalogues. finish now writes a deferred run's outcome log as outcomes.tsv, which benchmarks' read-rows labels rows from; before aaf60c2 a deferred run had no labels on disk and could not be scored.

**Post-score clarification (review, 9 December 2026).** Two readings were open when the first numbers came in and were settled without choosing by result:
- The family is 13 kinds, as registered, though the open world grades 7.
- A bootstrap draw with no onset year has no AUC or history difference. It counts as not showing the claim, since it cannot establish the lower bound; it is not imputed. Intervals remain over defined draws, and the count of defined draws is reported. No minimum-episodes rule is added.

| kind | onsets | AUC draws defined | Brier skill [90%] | p AUC / log / Brier / history (Holm, * shown) | p/rate | lift | status |
|---|---|---|---|---|---|---|---|
| conflict onset | 330 | 2000 | +0.0199 [+0.0162, +0.0241] | 0.0005* / 0.0005* / 0.0005* / 0.0005* | 0.90 | 5.5 | development-eligible |
| coup | 163 | 2000 | +0.0091 [+0.0079, +0.0102] | 0.0005* / 0.0005* / 0.0005* / 0.0005* | 1.03 | 5.5 | development-eligible |
| violence surge | 279 | 2000 | +0.0157 [+0.0139, +0.0175] | 0.0005* / 0.0005* / 0.0005* / 0.0005* | 1.28 | 4.5 | development-eligible |
| war onset | 92 | 2000 | +0.0030 [+0.0015, +0.0047] | 0.0005* / 0.0005* / 0.0010* / 0.0005* | 1.27 | 7.0 | development-eligible |
| protest surge | 104 | 2000 | +0.0021 [+0.0006, +0.0038] | 0.0005* / 0.0005* / 0.0115 / 0.0005* | 1.39 | 5.3 | research (Brier skill not shown) |
| inflation crisis | 4 (2 episodes: ARG 2017-18, TUR 2020-21) | 1982 | +0.0001 [+0.0001, +0.0002] | 0.0095 / 0.0005* / 0.0005* / 0.0095 | 0.87 | 7.5 | research (AUC not shown) |
| currency crisis | 105 | 2000 | -0.0012 [-0.0026, -0.0000] | 0.0005* / 0.5492 / 0.9500 / 0.0025* | 1.85 | 1.3 | not usable |

Development-eligible means eligible for a registered forward issue at the country-year node only. It is not forward-validated.

## BIS dating corrected: E1′ (10 December 2026, review)

Found while preparing the first live release test. The open slow layer dates each BIS unit's annual rows by the BIS download month less the unit's last monthly observation (the ragged edge, above). It took that month from ragged.edn, `"BIS" {:download "2026-10"}`, per raw/slow/bis/SOURCE.txt (16 October). The zips it read, though, were a later download, of 3 December: WS_XRU e9da4ee0…, WS_LONG_CPI 45fb4770… SOURCE.txt still lists the October hashes. So every lag came out short by up to two months.

- **Effect on E1**, the overlay of record: against the same files dated at December, availability moves for 11,215 of 16,596 FX and CPI rows and for all 3,383 rer_usd rows. No value changes.
  - +1 month: 108 unit-variables, 7,589 rows, back to 1662;
  - +2 months: 58 unit-variables, 3,558 rows, back to 1901;
  - rer_usd: +1 for 42 units, +2 for 19;
  - ETH's FX: −12 months, 68 rows (see the rule-review item below).

  E1 read those rows one or two months before the registered rule allows: a point-in-time leak against the rule.
- **Fix** (6a92b49): the open base keeps its own record of the download it reads, resources/bnm/open/bis-download.edn: month 2026-12 and the zips' SHA-256. bnm.open-slow checks the zips against the record before reading, so a later download can't be dated by an earlier month. t192's ragged.edn entry stays as it was; t192 is frozen.
- **E1′**: every open builder rerun on the same raw files with the fix, in a workspace whose derived/open is a real directory. Only slow/series.tsv and derived/rer-annual.tsv change; the other twelve built files are byte-identical to E1's. The overlay's BIS-SOURCE.txt records the files actually read. The user's raw/slow/bis/SOURCE.txt is left as it is and flagged.
- **Suspended until rerun on E1′**: Gate 1 (the unchanged E0/E1 comparison; E0′ is E0's 24317 catalogues over E1′), the usability gate (same rule, m = 13, undefined draws failing) and the growth/resource evidence. r10-open (onsets reads data/slow/series.tsv) and its manifest are rebuilt first; any byte-identical output is recorded as such.
- **Rule-review item, separate: the cap discontinuity.** A unit more than 13 months behind is taken to have stopped reporting, and keeps lag 1 for the years it reported. Dated at December, ETH's FX crosses that line: its rows become available 12 months *earlier* than under October's dating. Its slower reporting earns it the shortest lag. The registered behaviour is kept for this correction; whether the cap should hold the last lag instead is a separate rule change, not made here.
- **The BIS publication of 7 December** (retrieved 10 December, Last-Modified 7 December) adds no value to the open base: on the corrected dating its rebuild is byte-identical to E1′. It is not a live release test, and no forecast surprise is reported for it.

## E1′ accepted as the open base edition (10 December 2026)

The reruns on E1′ are done, and the reviewer has accepted E1′ in place of E1. The suspension is lifted.

- **r10-open on E1′** (bnm 6a92b49): onsets-open/rows.tsv a56915d3…, r10-open/preds.tsv d9a91884…, OVERLAY.tsv 6b3042da…. Rows and preds both differ from E1's, as the correction reaches training. Every key and label is unchanged. The probabilities move only slightly:

  | kind | rows | mean abs Δp | max abs Δp |
  |---|---|---|---|
  | conflict onset | 885,284 | 8.6e-06 | 0.040 |
  | war onset | 899,342 | 1.4e-06 | 0.010 |
  | protest surge | 933,018 | 7.8e-06 | 0.032 |
  | violence surge | 908,178 | 4.6e-05 | 0.043 |
  | coup | 922,835 | 4.2e-06 | 0.063 |

- **Gate 1, rerun unchanged** with E0′ b0d5c7ea… and E1′ a2e510d8…: pass. Base and fork are the same for all seven kinds, and late in F is 0. 1,413 outcomes resolved in [T, end), as before.
- **Usability, open-u24323, m = 13, Holm:** grades and statuses as in the table above. Conflict onset, coup, violence surge and war onset are development-eligible; protest surge and inflation crisis are research; currency crisis is not usable. Every Holm p is unchanged. Only fourth decimals move: coup p/rate 1.03 → 1.02, violence surge Brier skill +0.0157 → +0.0156, war onset log skill +0.0357 → +0.0358.
- **Resources:** the monthly growth profile was not rerun on E1′, so its figures carry over provisionally. The reason they can is that Gate 1's state sizes and RSS are materially unchanged: 5.3–6.2 GB per transition kind and a 709 MB committed world. They are re-measured in the next live months.
- **Evaluation memory:** finish-u peaked at 9.25 GB RSS. Evaluation is a separate sequential workload with a 12 GB per-process cap, never run alongside live stepping on the same host. Its RSS is recorded like any other job. The 8 GB cap for live steps stands.

## E1″: GDELT availability corrected (10 December 2026)

**The leak.** bnm.slow-train/read-observations feeds each row in by the month of its `available`. The GDELT port dated a month's series rows, and its surges' `known`, at the month itself. But a month's 7-day bins only close when the last bin whose midpoint falls in the month ends, which can be days into the next month. In 145 of 338 months that put GDELT rows in a month early: a point-in-time leak against the registered rule.

**The correction** (gdelt-avail c23a3e1, bnm.gdelt-politics/available): every series row's `available` and every surge's `known` is the day after the month's last bin ends. Values are unchanged. 437,124 of 764,112 rows (57%) move to the next month and 655,710 rows change. All 787 surges change `known`, and 462 move a month. E1″ is E1′ with this port; E0″ is E0's five catalogues with only the GDELT surge rows' `known` re-dated (783 rows, 461 to another month, no other field changed), so Gate 1 compares like with like.

**Acceptance, all at candidate HEAD d866d79** (gdelt-avail with open-baseline and gdelt-ingest merged; binary world-d866d79):

- **E1″ build:** the port regenerated at HEAD equals c23a3e1's output in all four files. derived/open differs from E1′ only in events.tsv and series.tsv.
- **r10-open on E1″:** onsets-open/rows.tsv eb939505…, r10-open/preds.tsv 7e4a304a…, OVERLAY.tsv 2eb9085f…. The moves are far larger than E1′'s, as expected when 57% of GDELT rows enter a month later:

  | kind | rows | mean abs Δp | max abs Δp |
  |---|---|---|---|
  | conflict onset | 885,263 | 2.1e-03 | 0.298 |
  | war onset | 899,321 | 1.2e-03 | 0.318 |
  | protest surge | 932,987 | 1.8e-03 | 0.345 |
  | violence surge | 903,597 | 5.7e-03 | 0.342 |
  | coup | 922,804 | 1.4e-03 | 0.309 |

  Rows fall by 21–31 per kind at the last origin, and by a further 4,555 for violence surge w1: its pool, mlpool, stack, hedge and median start in 2002, not 2001. The cause is the surge reporting lag (bnm.onset :lags). Under E1′ no surge's `known` crossed a quarter; under E1″, 133 violence and 37 protest surges do, so the lag rises from 0 to 1 quarter and every "resolved by the year's start" check for the surge kinds (`lagged`) moves one quarter later. E0″ shows the same, so it is the correction working, not a regression.
- **Gate 1** with E0″ 10ac5073… and E1″ 4d9a1ea1…: pass. Base and fork are the same for all seven kinds, late in F is 0, and 1,422 outcomes resolved in [T, end).
- **Usability, open-u24323, m = 13, Holm:** every grade and status is as on E1′. Positives rise slightly (violence surge 279 → 282, protest surge 104 → 105). The largest score moves: violence surge AUC 0.852 → 0.840 and log skill +0.0799 → +0.0781; coup AUC 0.869 → 0.866 and log skill +0.0608 → +0.0579.
- **Memory:** world steps and transitions peaked at 6.20 GB, under the 8 GB cap; finish-u at 9.40 GB, under the 12 GB evaluation cap.

**Monthly GDELT runner** (tools/gdelt-month.sh): builds the next edition from a complete month of verified snapshot copies in a fresh workspace. It only reads the previous edition, extends the bins from the last week before the month (byte-identical to a full rebuild, 4.7 min against 39), cuts partial weeks at the last complete day, then runs the port, the slow merge, every open builder and the overlay. Two November controls reproduce their editions byte for byte, every derived/open and slow file and OVERLAY.tsv included: the old rule against E1′, and the corrected rule at d866d79 against E1″.

**Build envelope.** The monthly open builders are a third workload with their own cap: 16 GB per process, one builder at a time, never alongside world stepping or evaluation. On the corrected control the builders peaked at:

| builder | RSS |
|---|---|
| open-slow | 11.68 GB |
| open-fast | 9.53 GB |
| open-econ | 8.83 GB |
| open-global | 8.37 GB |

The chain took 20.7 minutes, 10.5 of them in the monthly bins step. Its wall time is reported separately from the 12-minute monthly step budget. Cutting builder memory can follow, but it is not a January prerequisite while this envelope holds.

**Full data-dependent suite at d866d79:** 1,889 tests, 513,122 assertions, 0 failures, run on a copy-on-write clone of data so nothing is written to the main data (17 minutes, 18.3 GB RSS; a test run, not a production workload).

**Status.** E1″ replaces E1′ as the open base edition and the eligibility suspension is lifted. Conflict onset, coup, violence surge and war onset are development-eligible again; the other statuses stand. Production is pinned to the world-d866d79 binary. A later HEAD, including this documentation, is not stepped under the accepted world: any further merge or release candidate needs its own acceptance.

## The open fingerprint missed the known run; status sidecar (10 December 2026, review)

**Defect.** Every open world reads the known run's predictions, data/runs/r10-open/preds.tsv, which the overlay builds in place rather than links, so OVERLAY.tsv doesn't list it. base/open-inputs read OVERLAY.tsv alone, so the open fingerprint never covered the file. A refit r10-open would have passed as the same world: a step on it was not refused, and a migration wasn't required. This holds for every open world built before the fix, world-U-24323 and the v0.2.0 binary included. t192's input list names its known run's predictions and is unaffected.

**Fix.** open-inputs-of appends data/runs/<open-known>/preds.tsv. The integration test changes only that file in an overlay and shows two things: the built fingerprint differs in that input alone, and a step from the world built on the old file is refused.

**Consequences.**
- v0.2.1 (adf23fa) is diagnostic and compatibility evidence only. Its chain found every compared file the same as d866d79's and Gate 1 passed, but it carries the incomplete fingerprint and is not tagged for production.
- v0.2.0 stays the historical artifact. A live step or transition under it needs an external check of the pinned r10-open hash first, because its fingerprint can't detect a refit.
- Earlier scores are not falsified: E0″/E1″'s known-run equality was checked separately. They can't supply status clearance under the old fingerprint, though.
- The next candidate rebuilds U under the corrected fingerprint and repeats full acceptance: Gate 1, usability, the data-dependent suite and newsroom's suite.

**Status sidecar** (bnm.world-status). A committed world can carry root/status/<t>-<sha256>.edn, written after its manifest and before CURRENT moves. A status that can't be made commits nothing. It holds four things:
- **Eligibility:** the usability gate's decisions, for the year scale and countries only.
- **Gate:** the gate's file, run and evaluated world.
- **Freshness:** each source's latest edition by the world's month, from the vintage manifest, and each kind's catalogue coverage. Both files must hash to the fingerprint's inputs.
- **Forward scoring:** an empty :forward, which nothing can set until it is computed from outcomes after the forecast.

world-step finish records the world a run comes from (world.edn), and usability --base open copies it into usability-open.edn. A status clears a world only when the gate's evaluated fingerprint equals that world's: the same code, toolchain, command and inputs, the known run included. Monthly steps on one edition reuse a gate; a transition needs a new one. prune! keeps the status of every world it keeps or forecast-history remembers.
