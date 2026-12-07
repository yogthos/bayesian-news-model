<!-- A static trace of the code at 14351d6 (nothing run), against docs/INPUT-LICENCES.md. Spot-checked; r10-avail-clip was traced on this checkout, not fdee2f6. -->

# Per-kind input dependency closure of the world model (bnm.base/command)

Worktree: bnm-lib at 14351d6. Traced statically through the code; nothing was run. Licence statuses come only from docs/INPUT-LICENCES.md (abbreviated **IL**). "IL 1 #n" is row n of its per-file table. "IL A", "IL A1", "IL B" to "IL G" are its sub-tables. "unclear" is counted as not open.

Abbreviations for code references (all under src/bnm/):
wr = world_run.clj, base = base.clj, kinds = kinds.clj, lp = lattice_political.clj, lb = lattice_banking.clj, pg = political_gauges.clj, nm = named.clj, kt = kind_theory.clj, ee = economic_events.clj, mh = macrohistory.clj, kn = known.clj, af = aftermath.clj, yg = year_gauges.clj, mr = market_rerank.clj, ri = recalibrate_intercept.clj, on = onsets.clj.

## 0. Two senses of "reads"

1. **Value closure** (the tables below): inputs whose contents reach that kind's forecasts. This is the part that matters for an open baseline.
2. **Structural reads**: files the command opens for every kind, whatever `--kinds` says. They are listed in section 3. A small code change could drop any of them for a kind outside its value closure.

The base command also cannot be run for a single kind as it stands. `--direction-gauges market_crash` (wr:647-648), `--market-rerank true` (wr:337-338), `--aftermath-gauges growth_collapse` (wr:632-634) and `--recalibrate-intercept inflation_crisis` (wr:835-836) each throw unless their kind is among those run. A per-kind open baseline therefore needs a modified command line, not just `--kinds`.

## 1. Shared mechanics (cited once, used by every table)

- **series.tsv loader.** `nm/load-series` reads only the variables in `nm/vars` (nm:40-62) unless `:vars` is passed (nm:288). Every call reads data/slow/variables.tsv for transforms and dating (nm:290-291). It also reads data/raw/vintages/wdi/first-published.tsv through `read-wdi-archive` (nm:228, nm:115-128). So every kind that reads series.tsv also reads variables.tsv and first-published.tsv.
- **Spec builders.** `wr/build-specs` (wr:112-115) builds banking_crisis with `lb/build` and every other kind with `lp/build`. The `lp/build` path is the same for all 12 non-banking kinds; only the kind's catalogue, its quarter set (`lp/financial-kinds`, lp:64-68), its leading set (lp:269-276) and the later layers differ.
- **lp/build reads** (lp:489-502):
  - series.tsv with the default vars (lp:490);
  - political-annual.csv, lattice-annual.csv and fiscal.csv, merged into `annual` (lp:493; `pg/read-annual` pg:39-45, `lb/read-annual` lb:754-762);
  - the vintages: MANIFEST.tsv and the maddison, cow-nmc and vdem tidy.tsv files (`political-vintages`, lp:227-255; `kn/read-vintages`, kn:132-157);
  - the WDI edition dating (resource, lp:203);
  - data/runs/r10-avail-clip/preds.tsv (`lb/read-known`, lb:1068-1081). Only rows of the kind with model "named" are kept (lb:1078), so the kinds outside r10 get none.
- **lp year node** (lp:363-368), per country:
  - `pg/year-row` (pg:186-204);
  - the kind's own history (`lb/history`, lb:430-440);
  - `others-counts` over `(take 4 (remove #{kind} lp/kinds))` (lp:344, lp:41). For a non-political kind that is conflict_onset, war_onset, coup and protest_surge. For a political kind it is the other four political kinds.
  - `world3` from the own catalogue (lp:357).
- **lp exposure** (year and half-decade; the quarters drop it under `wr/quarter-design`, wr:92-93; lattice.clj:593): `lb/exposure-of` (lb:1059-1066).
  - trade/openness (series.tsv);
  - capital openness from `mh/read-regimes` (lp:451). That function reads kaopen.csv for capital openness (mh:119) and rr/onsets.csv for a gold flag (mh:121). Exposure uses only `:capital-openness` (lb:1066), so rr/onsets.csv is opened there but not used.
- **lp quarter nodes** (lp:374-377):
  - political kinds and growth, inflation and food: `nm/political` (nm:373-394) plus `nm/political-economy` (nm:498-518);
  - currency, sovereign, market crash and fiscal (`financial-kinds`): `nm/financial` (nm:345-371) with `nm/world-credit` (nm:338-343).
- **Leading gauges** (`--leading true`): `nm/leading` (nm:436-467) for the names in `lp/leading-sets` (lp:269-276), appended at lp:384-391. Gauge names are recorded at lp:462-463.
- **Catalogues** (wr:547-566, kinds:38-46):
  - banking: `lb/catalogue` reads rr/onsets.csv, events.tsv, coverage.tsv and jst.csv (lb:93-116, kinds:43);
  - market_crash: events.tsv, coverage.tsv and the series markets/share_prices (kinds:22-36);
  - political kinds: events.tsv, coverage.tsv, political-long.csv and political-states.csv (lp:470-479, pg:24-37, pg:56-75);
  - economic kinds: econ-events.csv and econ-coverage.csv (ee:156-173);
  - sovereign_default: replaced by sovereign-boc.csv and sovereign-boc-coverage.csv (`--sovereign-catalogue boc`, wr:132-136, wr:555-558);
  - every run then applies the banking editions: lv2026.csv, the 4 LV vintages, rr/onsets.csv, jst.csv and the events.tsv ESRB rows (wr:538-545, wr:565, lb:371-398);
  - the WDI edition floors come from a resource (wr:530-536).
  - `--at-risk catalogue` also reads series.tsv (wr:552-553). It uses it only for inflation_crisis's barred months, from economy/inflation (kinds:73-77, ee:184-188).
- **Kind theory** (`--kind-theory sovereign_default,inflation_crisis@monthly,currency_crisis,coup,fiscal_consolidation`, base:170):
  - `wr/theory-db` (wr:438-444) loads, for the union of the five theories' variables, every path in `kt/series-paths` that holds one (kt:65-83);
  - each kind uses only its own declarations (kt:568-584, `by-kind` kt:373-378);
  - `--theory-decay` uses only the kind's own catalogue (wr:711-723, wr:777-778).
- **Global theory** (`--global-theory market_crash`): `kt/global` (kt:101-124), read from series.tsv and global-monthly.tsv (wr:782-783).
- **Frailty gauges.** They reuse the year gauges in `lp/world-leading` (wr:237-250, lp:286-291) and read no new data.
- **Aftermath** (`--aftermath-gauges growth_collapse`, wr:725-743, af:28-51): kernels over the onsets of every kind in `cats` (`kinds` = all 13, wr:737). These are read through `lb/onsets-at`, which serves banking's edition-dated onsets (lb:410-419).
- **Direction** (`--direction-gauges market_crash --direction-at quarter-lead,quarter-w2`): `nm/direction` (nm:469-486) on series.tsv (wr:788-793).
- **Post-steps** (wr:834-845):
  - `ri/recalibrate` reads no file; it works on the run's own forecasts (ri has no io);
  - `mr/options` reads the market_crash catalogue and series.tsv (wr:837-839, mr:70-107).

## 2. Per kind

Columns: input file | variables read | used for | source per IL | IL status.

Statuses: yes, yes-attr (SA = share-alike), no, unclear. Where IL marks a whole file but the kind uses only some of its sources, the status of the part used is given in brackets. That status comes from the IL sub-table, not from me.

### 2.0 Core shared by all 12 non-banking kinds (lp/build)

Every kind in 2.1 to 2.12 has all of these rows, plus its own rows.

| input file | variables read | used for | source (IL) | IL status |
|---|---|---|---|---|
| data/slow/series.tsv | WDI: people/urban_share, people/infant_mortality, people/working_age_share, people/tertiary_enrolment, economy/inflation; FAOSTAT: food/food_inflation | year gauges :urban-growth5 (WDI fallback), :infant-mortality, :working-age, :tertiary5, :inflation, :food-inflation (pg:195-201, wdi reader lp:196-208) | IL A: WDI, FAOSTAT | file no (IL 1 #68); [these vars yes-attr, IL A] |
| data/slow/series.tsv | WDI trade/openness | exposure (lb:1064) | IL A WDI | [yes-attr] |
| data/slow/variables.tsv | - | transforms and dating of every series read (nm:290-291) | bnm metadata | yes (IL 1 #69) |
| data/raw/vintages/wdi/first-published.tsv | - | dating of WDI annual values (nm:228, nm:242-244) | WDI archives | yes-attr (IL 1 #62) |
| data/derived/political-annual.csv | vdem_polyarchy, vdem_clphy, vdem_csreprss, vdem_cspart, vdem_ex_military, vdem_neopat, vdem_xpe_exlsocgr, vdem_xpe_exlecon, vdem_rule, vdem_caassemb; mad_gdppc, mad_pop; nmc_tpop, nmc_upop, nmc_milex, nmc_milper | year gauges :polyarchy .. :assembly (V-Dem), :rel-gdppc :growth3 :population-growth3 (Maddison), :urban-growth5 :soldiers-per-capita :spending-per-soldier3 (NMC) (pg:186-199); also the "on disk" edition in the vintage stores (lp:243) | V-Dem v16, MPD 2023, COW NMC 6.0 (IL F) | no (IL 1 #10); [V-Dem yes-attr SA, MPD yes-attr, NMC no] |
| data/derived/lattice-annual.csv | wid_top10, wid_bottom50 | year gauges :top10 :bottom50 (pg:202) | WID (IL E) | unclear (IL 1 #7); [WID unclear] |
| data/derived/fiscal.csv | gov_exp_real, gov_bal_gdp | year gauges :spending-growth :balance-change (pg:203-204) | GMD 2026_09 | no (IL 1 #4) |
| data/raw/vintages/MANIFEST.tsv | - | edition dates for the vintage stores (lp:242, kn:139) | bnm metadata | yes (IL 1 #22) |
| data/raw/vintages/maddison/{hs2004-04,hs2005,hs2006-09,hs2006-10,hs2007-03,hs2008-09,hs2009-03,hs2010-02,md2010,mpd2013-first,mpd2013}/tidy.tsv (11) | gdppc, pop | mad_gdppc / mad_pop editions (lp:246-247) | Maddison HS, md2010, MPD 2013 | unclear x11 (IL 1 #30-40) |
| data/raw/vintages/maddison/{mpd2018,mpd2020}/tidy.tsv (2) | gdppc, pop | same | MPD 2018, 2020 | yes-attr x2 (IL 1 #41-42) |
| data/raw/vintages/cow-nmc/{4.0,5.0,7.0}/tidy.tsv (3) | tpop, upop, milex, milper | NMC editions (lp:248-251) | COW NMC | no x3 (IL 1 #23-25) |
| data/raw/vintages/vdem/{v10,v11,v11.1,v12,v13,v14,v15}/tidy.tsv (7) | the 10 vdem_* above | V-Dem editions (lp:252-255) | V-Dem v10-v15 | yes-attr SA x7 (IL 1 #55-61) |
| data/raw/slow/kaopen/kaopen.csv | ka_open | exposure: capital openness (mh:119, lb:1066, lp:451-455) | Chinn-Ito | unclear (IL 1 #18) |
| data/slow/events.tsv | conflict_onset, war_onset (UCDP), coup (Cline), protest_surge (GDELT) rows | year gauges :others-1..4 (lp:172-176, lp:344, lp:367) | IL B | unclear (IL 1 #67); [UCDP yes-attr, Cline unclear, GDELT yes-attr] |
| data/slow/coverage.tsv | - | those catalogues' :through and :known-lag (pg:74-75) | bnm metadata | yes (IL 1 #66) |
| data/derived/political-long.csv | conflict_onset, war_onset (COW Intra-State), coup (Archigos) rows | the same catalogues before 1946/1945 (pg:63-68) | COW Intra-State v5.1, Archigos 4.1 (IL F) | no (IL 1 #11); [COW no, Archigos unclear] |
| data/derived/political-states.csv | - | those catalogues' units and :from (pg:70-73) | Gleditsch-Ward | unclear (IL 1 #12) |

Core counts (35 files): yes 3, yes-attr 10, no 7, unclear 15.

Core year gauge names (lp:73-74, pg:83-89):
- polyarchy anocracy polyarchy3 physical-integrity physical-integrity3 repression repression3 participation military-executive neopatrimonial social-exclusion economic-exclusion rule-of-law assembly
- rel-gdppc growth3 population-growth3 urban-growth5 soldiers-per-capita spending-per-soldier3
- infant-mortality working-age tertiary5 inflation food-inflation
- top10 bottom50 spending-growth balance-change
- since-last own10 own30 others-1..4 world3

Half-decade (lp:81-82; only for kinds whose catalogue starts before 1930, lp:43-52): polyarchy anocracy rel-gdppc physical-integrity social-exclusion military-executive since-last own10 own30 world3.

Political quarter set. It is used by conflict, war, coup, protest, violence, growth_collapse, inflation_crisis and food_price_shock (nm:373-394, nm:495-518; names lp:394).

| gauge(s) | series.tsv variable | source (variables.tsv) | IL status |
|---|---|---|---|
| food-inflation | food/food_inflation | FAOSTAT consumer prices | yes-attr (IL A) |
| world-food12, food12-x-imports, food12-x-fragility | food/price_index [world]; × food/imports_share, people/infant_mortality | FRED PFOODINDEXM; WDI | **no** (IL A1: IMF prices "no via FRED"); WDI yes-attr |
| fragility | people/infant_mortality | WDI | yes-attr |
| oil12-x-imports, oil12-x-exports | energy/oil_brent [world]; energy/fuel_imports_share, energy/fuel_exports_share | FRED DCOILBRENTEU (EIA); WDI | yes (IL A1 public domain, FRED item (p) noted); yes-attr |
| gdp-growth, inflation, youth-unemployment, population | economy/gdp_growth, economy/inflation, people/youth_unemployment, people/population | WDI | yes-attr |
| temperature, precipitation | climate/temperature_anomaly, climate/precipitation_anomaly | CRU TS 4.07 via CCKP | yes-attr SA |
| protest3, protest12, violence3, violence12, coercion12 | politics/protest, politics/violence, politics/coercion | GDELT via bnm bins | yes-attr |
| profit-rate, profit-rate3, labor-share3 | economy/profit_rate, economy/labor_share | PWT 11.0 | yes-attr |
| uneven-growth | economy/gdp_per_capita | WDI | yes-attr |
| core-profit3, rents-x-core-profit | economy/profit_rate (core 7); energy/resource_rents_gdp | PWT 11.0; WDI | yes-attr |

Financial quarter set. It is used by currency, sovereign, market_crash and fiscal (nm:345-371).

| gauge(s) | series.tsv variable | source | IL status |
|---|---|---|---|
| credit3, hh-credit3, credit-gap, dsr3, house3, rzone-hh, world-credit3 | finance/credit_gdp, finance/household_credit_gdp, finance/credit_gap, finance/dsr_private, finance/real_house_prices | BIS | yes-attr |
| rzone-biz, equity3, runup2, equity-vol, runup-x-vol | markets/share_prices (× credit) | OECD financial indicators | **unclear** (IL A) |
| curve | finance/yield_long − finance/rate_3m | OECD financial indicators | **unclear** |
| vix, vix-x-credit3 | finance/vix [world] | FRED VIXCLS | **no** (IL A1) |
| us-curve, us-curve-x-open | finance/curve_10y3m [USA] (× trade/openness) | FRED T10Y3M (FRB St. Louis); WDI | yes-attr (subject to FRED item (p)) |
| world-credit-x-open | finance/credit_gdp × trade/openness | BIS; WDI | yes-attr |

### 2.1 conflict_onset

Rows in addition to the core:

| input file | variables | used for | source (IL) | IL status |
|---|---|---|---|---|
| data/slow/events.tsv | conflict_onset rows | own catalogue: target, history, world3 (lp:478, lp:431, lp:357-358) | UCDP/PRIO ACD 26.1 (IL B) | file unclear; [UCDP yes-attr] |
| data/derived/political-long.csv | conflict_onset rows | own catalogue before 1946 | COW Intra-State (IL F) | no |
| data/runs/r10-avail-clip/preds.tsv | conflict_onset, model named, windows lead/w2 | quarter offset `known-log-odds` (lp:308-318, lp:427, lp:502) | bnm model output | unclear (IL 1 #65) |

- Quarter set: political. No leading gauges.
- Gauge names (lp:462-463): quarter-lead and quarter-w2 have the 24 political-set names; year has the core names.
- Other layers: `--kind-set :forget-half-life 5 :up-net-of-downscale` reads no data. The release calendar is code (wr:510-523).
- Counts (36 files): yes 3, yes-attr 10, no 7, unclear 16.

### 2.2 war_onset

Same as conflict_onset, with war_onset rows of events.tsv (UCDP, yes-attr) and political-long.csv (COW, no), and war_onset rows of preds.tsv. war_onset has no theory in the base `--kind-theory`, so the war declarations (kt:217-235: SIPRI state/military_gdp, GPR) are **not read**.

Counts (36 files): yes 3, yes-attr 10, no 7, unclear 16.

### 2.3 coup

| input file | variables | used for | source (IL) | IL status |
|---|---|---|---|---|
| data/slow/events.tsv | coup rows | own catalogue | Cline Center 2.2.2 (IL B) | unclear |
| data/derived/political-long.csv | coup rows | own catalogue before 1945 | Archigos 4.1 (IL F) | file no; [Archigos unclear] |
| data/runs/r10-avail-clip/preds.tsv | coup / named | quarter offset | bnm output | unclear |
| data/derived/onset-history.tsv | history/coup_since, history/coup_count10, history/coup_count3 | kind theory :coup-since, :coup-count10, :regional-coups3 (kt:206-208, kt:195) | derived from events.tsv | unclear (IL 1 #9) |
| data/slow/series.tsv | economy/gdp_growth, people/infant_mortality, economy/inflation (WDI); economy/inflation_monthly (BIS); economy/cpi_general (FAOSTAT); regime/military_executive, regime/electoral_democracy (V-Dem v16); politics/protest (GDELT) | kind theory :growth, :inflation (`fresh-inflation`, kt:137-148), :military-executive, :electoral-democracy, :protest, :protest-change6, :infant-mortality (kt:209-215) | IL A | [all yes-attr; V-Dem SA] |

- Theory layers: `--theory-decay coup` uses the own catalogue (wr:777-778). `--shapes coup`. `--kind-set :up-net-of-downscale`.
- Counts (37 files): yes 3, yes-attr 10, no 7, unclear 17.

### 2.4 protest_surge

| input file | variables | used for | source (IL) | IL status |
|---|---|---|---|---|
| data/slow/events.tsv | protest_surge rows | own catalogue | GDELT bins (IL B) | file unclear; [GDELT yes-attr] |
| data/runs/r10-avail-clip/preds.tsv | protest_surge / named | quarter offset | bnm output | unclear |

political-long.csv has no protest rows. Its own catalogue still reads political-states.csv for units and :from (core). Counts (36 files): yes 3, yes-attr 10, no 7, unclear 16.

### 2.5 violence_surge

As protest_surge, with violence_surge rows (GDELT). Its "others" are conflict, war, coup and protest. `--kind-set :forget-half-life 10` reads no data. Counts (36 files): yes 3, yes-attr 10, no 7, unclear 16.

### 2.6 growth_collapse

| input file | variables | used for | source (IL) | IL status |
|---|---|---|---|---|
| data/derived/econ-events.csv, econ-coverage.csv | growth_collapse rows (and, through aftermath, every econ kind's rows) | own catalogue (ee:156-173) | IL G: WDI GDP per capita (and Maddison per ee:190-201) | **no** x2 (IL 1 #1-2: file-level GMD terms) |
| data/slow/series.tsv | finance/spread_baa [USA], finance/curve_10y3m [USA], finance/vix [world] | leading gauges baa12, us-curve, vix12 at quarter-lead and year (lp:275, nm:442-444); also year frailty mean (wr:245-248) | FRED BAA10Y, T10Y3M, VIXCLS | **no** (BAA10Y, VIXCLS); T10Y3M yes-attr |
| data/raw/slow/jst/jst.csv | crisisJST | aftermath others-fast: banking catalogue and its JST edition (kinds:43, lb:104, lb:385, af:51) | JST R6 | **no** (IL 1 #17) |
| data/raw/slow/rr/onsets.csv | banking crises | aftermath: banking catalogue and its RR edition (lb:73-77, lb:384) | Reinhart-Rogoff | unclear (IL 1 #21) |
| data/raw/slow/lv/lv2026.csv | - | aftermath: banking edition LV2026 (lb:380-383) | LV IMF WP/26/94 | unclear (IL 1 #19) |
| data/raw/vintages/laeven-valencia/{2008,2010,2012,2018}/onsets.tsv (4) | - | aftermath: banking editions (lb:393-394) | LV IMF WPs | unclear x4 (IL 1 #26-29) |
| data/slow/events.tsv | every kind's rows: banking LV2026 and ESRB, market_crash, and the political kinds incl. violence_surge | aftermath kernels over all 13 catalogues (wr:733-742) | IL B | unclear; [LV unclear, ESRB yes-attr, OECD unclear, UCDP/GDELT yes-attr, Cline unclear] |
| data/slow/series.tsv | markets/share_prices | market_crash catalogue's units and :from, read by aftermath (kinds:31-35) | OECD financial indicators | [unclear] |
| data/derived/sovereign-boc.csv, sovereign-boc-coverage.csv | - | aftermath: sovereign_default catalogue (wr:555-558) | BoC-BoE 2026 | yes-attr x2 (IL 1 #14-15) |

- Quarter set: political (with world-food12, FRED PFOODINDEXM = no), plus the leading gauges.
- Gauge names:
  - quarter-lead: political 24 + baa12 us-curve vix12;
  - quarter-w2: political 24;
  - year: core + baa12 us-curve vix12 + aftermath own-fast-net own-slow-net world-fast others-fast (af:53, yg:47).
- preds.tsv is opened, but r10-avail-clip has no growth_collapse rows.
- Counts (46 files): yes 3, yes-attr 12, no 10, unclear 21.
- This is the widest closure, because the aftermath layer reads every kind's catalogue.

### 2.7 inflation_crisis

| input file | variables | used for | source (IL) | IL status |
|---|---|---|---|---|
| data/derived/econ-events.csv, econ-coverage.csv | inflation_crisis rows | own catalogue | IL G: WDI inflation | **no** x2 (file level) |
| data/slow/series.tsv | economy/inflation | at-risk barred months (kinds:73-77) | WDI | [yes-attr] |
| data/slow/series.tsv | economy/inflation_monthly (BIS), economy/cpi_general (FAOSTAT), economy/inflation, economy/gdp_growth, debt/reserves_months (WDI), debt/government_credit_gdp (BIS) | kind theory @monthly: :inflation, :government-debt-change24, :reserves, :growth (kt:167-176), with `--impute` | IL A | [yes-attr] |
| data/fast/series.tsv | fast/fx (BIS WS_XRU) | kind theory :depreciation12 (kt:173) | IL C | file **no** (IL 1 #16); [fast/fx yes-attr] |

- Quarter set: political. No leading gauges.
- Other layers: `--theory-decay` (own catalogue). `--recalibrate-intercept` (post-step, no file; ri). `--at-risk-train-published` reads no data.
- Counts (38 files): yes 3, yes-attr 10, no 10, unclear 15.

### 2.8 food_price_shock

| input file | variables | used for | source (IL) | IL status |
|---|---|---|---|---|
| data/derived/econ-events.csv, econ-coverage.csv | food_price_shock rows | own catalogue | IL G: FAOSTAT food CPI | **no** x2 (file level) |
| data/slow/series.tsv | food/price_index [world], food/imports_share | leading year gauges world-food12, food12-x-imports (lp:276, nm:445-447); world-food12 also sets year frailty | FRED PFOODINDEXM; WDI | **no**; yes-attr |

- Quarter set: political.
- Gauge names: year = core + world-food12 + food12-x-imports.
- Counts (37 files): yes 3, yes-attr 10, no 9, unclear 15.

### 2.9 currency_crisis

| input file | variables | used for | source (IL) | IL status |
|---|---|---|---|---|
| data/derived/econ-events.csv, econ-coverage.csv | currency_crisis rows | own catalogue | IL G: WDI fx_per_usd (IL also lists RR, but ee:240 builds it from fx only) | **no** x2 (file level) |
| data/slow/series.tsv | debt/reserves_months, debt/current_account_gdp, economy/inflation, debt/external_gni (WDI); finance/fx_peg (IRR); finance/policy_rate [USA] (BIS / FRED FEDFUNDS) | kind theory (kt:53-63): :reserves, :reserves12, :misalignment-x-peg, :current-account, :inflation, :external-debt, :us-rate-change24; `--shapes` | IL A | WDI yes-attr; **IRR unclear**; policy rate yes-attr |
| data/derived/rer-annual.tsv | derived/rer_usd | kind theory :misalignment, :misalignment-x-peg (kt:54-56) | WDI | yes-attr (IL 1 #13) |
| data/fast/series.tsv | fast/fx | kind theory :momentum12, :depreciation3 (kt:57-58) | BIS | file **no**; [fast/fx yes-attr] |

- Quarter set: financial (finance/vix = no; OECD share prices and rates = unclear).
- Theory decay uses the own catalogue. `--kind-set :forget-half-life 10` reads no data.
- Counts (39 files): yes 3, yes-attr 11, no 10, unclear 15.

### 2.10 sovereign_default

| input file | variables | used for | source (IL) | IL status |
|---|---|---|---|---|
| data/derived/sovereign-boc.csv, sovereign-boc-coverage.csv | - | own catalogue (replaces econ-events' sovereign rows, wr:135) | BoC-BoE 2026 | yes-attr x2 |
| data/slow/series.tsv | debt/external_gni, debt/reserves_months, economy/inflation, economy/gdp_growth (WDI); finance/policy_rate [USA] | kind theory (kt:24-28) with `--impute`, `--theory-half-life 10`, `--theory-half-life-level`, decay | IL A | yes-attr |

- Quarter set: financial (VIX = no; OECD = unclear).
- econ-events.csv and econ-coverage.csv are opened (section 3) but not used by this kind's value path.
- Counts (37 files): yes 3, yes-attr 12, no 7, unclear 15.

### 2.11 fiscal_consolidation

| input file | variables | used for | source (IL) | IL status |
|---|---|---|---|---|
| data/derived/econ-events.csv, econ-coverage.csv | fiscal_consolidation rows | own catalogue | IL G: GMD gov_bal/gov_exp | **no** x2 |
| data/derived/fiscal-series.tsv | fiscal/balance_gdp, fiscal/expenditure_gdp | kind theory :balance, :balance-change12, :expenditure-change12 (kt:251-253) | GMD | **no** (IL 1 #3) |
| data/fast/series.tsv | fast/spread | kind theory :spread, :spread-change6 (kt:256-257) | FRED IRLTLT01 (OECD) less GS10 | file **no**; [fast/spread no] |
| data/slow/series.tsv | debt/government_gdp, economy/gdp_growth, economy/inflation, debt/external_gni (WDI); regime/election_legislative, regime/election_presidential (V-Dem); economy/inflation_monthly (BIS); economy/cpi_general (FAOSTAT); finance/policy_rate [USA] | kind theory (kt:254-263), `--shapes`, decay | IL A | yes-attr (V-Dem SA) |

- Quarter set: financial.
- Counts (39 files): yes 3, yes-attr 10, no 11, unclear 15.

### 2.12 market_crash

| input file | variables | used for | source (IL) | IL status |
|---|---|---|---|---|
| data/slow/events.tsv, coverage.tsv | market_crash rows | own catalogue (kinds:22-36) | OECD share prices (IL B) | unclear / yes |
| data/slow/series.tsv | markets/share_prices | catalogue :from (kinds:31); rerank runup2, equity-vol, runup-x-vol (mr:66-90) | OECD financial indicators | [unclear] |
| data/slow/series.tsv | finance/credit_gdp | rerank credit3 | BIS | [yes-attr] |
| data/slow/series.tsv | finance/spread_baa [USA], finance/vix [world], finance/curve_10y3m [USA] | leading: quarter-lead baa12 vix12; year baa12 us-curve vix12 (lp:274) | FRED BAA10Y, VIXCLS, T10Y3M | **no**, **no**, yes-attr |
| data/slow/series.tsv | finance/spread_baa, finance/vix | direction gauges baa-off-peak12, vix-off-peak12, baa3, vix3 at quarter-lead and quarter-w2 (nm:476-480, wr:788-793) | FRED BAA10Y, VIXCLS | **no** |
| data/derived/global-monthly.tsv | global/usd_eer, global/oil, global/food, global/baa_spread, global/vix | global theory usd6, oil6, food6, baa6, vix6 and their channels (kt:112-124) | IL D | file **no**; [baa_spread, vix no; others yes-attr] |
| data/slow/series.tsv | finance/policy_rate [USA], debt/external_gni, finance/fx_peg, energy/fuel_exports_share, energy/fuel_imports_share, food/imports_share | global theory exposures (kt:118-124) | BIS/FRED FEDFUNDS; WDI; IRR | yes-attr; **IRR unclear** |

- Quarter set: financial (VIX = no; OECD = unclear).
- Gauge names:
  - quarter-lead: credit3 hh-credit3 credit-gap dsr3 house3 rzone-hh rzone-biz equity3 runup2 equity-vol runup-x-vol curve world-credit3 vix us-curve world-credit-x-open vix-x-credit3 us-curve-x-open, then baa12 vix12, then baa-off-peak12 vix-off-peak12 baa3 vix3;
  - quarter-w2: the 18, then the 4 direction gauges;
  - year: core + baa12 us-curve vix12.
- The global theory and frailty gauges also apply.
- The tensions and turns for financial kinds index financial columns (lp:125, lp:139). The quarter `:without-at` design drops them anyway (wr:92-93).
- preds.tsv is opened but has no market_crash rows.
- Counts (36 files): yes 3, yes-attr 10, no 8, unclear 15.

### 2.13 banking_crisis (lb/build, lb:1246-1306; not the lp core)

| input file | variables | used for | source (IL) | IL status |
|---|---|---|---|---|
| data/raw/slow/jst/jst.csv | tloans, tmort, hpnom, cpi, eq_capgain, iy, ca, debtgdp, stir, ltrate, wage, pop, unemp, lev, xrusd, gdp, peg, ltd, noncore, thh, tbus, housing_rent_yd, eq_dp, revenue, expenditure, crisisJST | year stretches, invariants, process, stabilizers (mh:53-68, mh build); extended :household-credit .. :fiscal-balance (lb:858-861); half-decade; theory-world loans-to-deposits (lb:521); catalogue and JST edition (lb:104, lb:385) | JST R6 | **no** |
| data/derived/jst-credit-gap.csv | gap | half-decade :credit-gap-z (mh:101-109, lb:990) | JST R6 | **no** (IL 1 #6) |
| data/slow/series.tsv | finance/credit_gdp, finance/household_credit_gdp, finance/credit_gap, finance/dsr_private, finance/real_house_prices (BIS); markets/share_prices, finance/yield_long, finance/rate_3m (OECD); finance/vix (FRED VIXCLS); finance/curve_10y3m (FRED T10Y3M); trade/openness (WDI) | quarter financial set (lb:1101); exposure (lb:1064) | IL A | BIS yes-attr; **OECD unclear**; **VIXCLS no**; T10Y3M yes-attr; WDI yes-attr |
| data/slow/series.tsv | finance/credit_gdp, finance/household_credit_gdp | `--dated-credit` BIS rows from 2002 (lb:1213-1227, lb:1287-1289) | BIS | yes-attr |
| data/slow/series.tsv | finance/private_credit_gdp, finance/fx_per_usd | extended :credit-wide (lb:820-826), :currency-crises3/10 (lb:828-833) | WDI | yes-attr |
| data/slow/series.tsv | debt/reserves_months | `--theory-world true`: world reserves (lb:531, lb:1297-1299) | WDI | yes-attr |
| data/derived/lattice-quarterly.csv | oecd_price_income, oecd_price_rent | quarter :house-valuation (lb:1109-1113) | OECD house prices | unclear (IL 1 #8) |
| data/derived/lattice-annual.csv | bvx_bank_ret, bvx_nonfin_ret, bvx_bank_crash, mv_unproductive, epwt_profit_rate, wid_top10, wid_bottom50, wid_top1_wealth, gdd_household, gdd_corporate, gdd_government, romer_distress | extended columns (lb:907-915) | IL E | unclear; [BVX yes, EPWT yes, GDD yes-attr, MV/WID/Romer unclear] |
| data/raw/slow/pwt/pwt110-full.csv | rgdpna, rkna, rtfpna, labsh, csh_i | extended :tfp3 :capital-output3 :labour-share :investment-share (lb:742-752, lb:902-905) | PWT 11.0 | yes-attr |
| data/raw/vintages/MANIFEST.tsv + pwt/{5.6..7.1}/tidy.tsv (6) | ki (as csh_i) | PWT editions (lb:1229-1244) | PWT 5.6-7.1 | unclear x6 |
| data/raw/vintages/pwt/{8.0..10.01}/tidy.tsv (6) | csh_i, labsh, rtfpna, rkna, rgdpna | PWT editions | PWT 8.0+ | yes-attr x6 |
| data/raw/slow/kaopen/kaopen.csv | ka_open | exposure (lb:1066, lb:1290) | Chinn-Ito | unclear |
| data/raw/slow/rr/onsets.csv | crises, default_known | catalogue (lb:70-77, lb:99-115), RR edition (lb:384); gold flag read but not in year-stabilizers (lb:479) | RR | unclear |
| data/slow/events.tsv, coverage.tsv | banking_crisis rows | catalogue from 1974 (lb:100-103); ESRB edition (lb:386-389) | LV2026 (unclear), ESRB (yes-attr) | unclear / yes |
| data/raw/slow/lv/lv2026.csv | - | LV2026 edition (lb:380-383, lb:1273) | IMF WP/26/94 | unclear |
| data/raw/vintages/laeven-valencia/* (4) | - | LV editions (lb:393-394) | IMF WPs | unclear x4 |
| data/raw/vintages/wdi/NY.GDP.PCAP.KD.ZG/editions.tsv, SP.POP.GROW/editions.tsv | - | `--recession-hold rows` first-print recession flag (lb:1304-1306, lb:568-576) | WDI archives | yes-attr x2 |
| data/runs/r10-avail-clip/preds.tsv | banking_crisis / named | quarter offset (lb:1155-1159, lb:1291) | bnm output | unclear |
| data/slow/variables.tsv, first-published.tsv | - | series dating | - | yes / yes-attr |

Notes:
- Not read by banking's value path: political-annual, fiscal.csv, maddison/nmc/vdem vintages, political-long/states, econ-*, sovereign-*, global-monthly, fast/series, rer-annual, onset-history, fiscal-series.
- `gdb` (lb:1263-1266) loads economy/gdp_growth and economy/inflation but is never used (dead code).
- Counts (33 files): yes 3, yes-attr 10, no 3, unclear 17.

## 3. Structural reads (opened regardless of kind; not in the value closures above)

For any run of the base command, files are opened as follows:

1. **`run-catalogues`** (wr:547-566, kinds:38-46) opens:
   - series.tsv (twice), variables.tsv, first-published.tsv;
   - jst.csv, rr/onsets.csv, events.tsv, coverage.tsv;
   - political-long.csv, political-states.csv;
   - econ-events.csv, econ-coverage.csv;
   - sovereign-boc.csv, sovereign-boc-coverage.csv;
   - lv2026.csv and the 4 LV vintages (banking editions, wr:544).
   - So jst.csv (no) and econ-events/econ-coverage (no) are opened even by a protest_surge-only run.
2. **`theory-db`** (wr:775, kt:78-83, union of the 5 theories' vars) opens series.tsv, rer-annual.tsv, fast/series.tsv, onset-history.tsv and fiscal-series.tsv for every run. It does not open trade-partners.tsv or banking-series.tsv, which the base theories don't need.
3. **Global theory db** (wr:783) opens global-monthly.tsv for every run.
4. **Every lp kind** opens preds.tsv (lb:1075) and rr/onsets.csv through `mh/read-regimes` (mh:121). Only the 5 political kinds use preds.tsv, and only for its own rows; none of the lp kinds use the rr file there.

Net effect:
- a run with only non-banking kinds opens 52 of the 69 inputs;
- the 17 not opened are banking-only: jst-credit-gap.csv, lattice-quarterly.csv, pwt110-full.csv, the 12 PWT vintages and the 2 WDI edition tables.
- with banking included, all 69 are opened.

## 4. The known run r10-avail-clip (upstream of preds.tsv)

data/runs/r10-avail-clip/run.sh runs `bnm.onsets --rows onsets-5 --kinds <k> --models history,named,at-named,named+mix,at-named+mix,at-named+mix-placebo --groups mix` for conflict_onset, war_onset, protest_surge, violence_surge, coup and banking_crisis.

Caveat: the run was made in /Users/yogthos/src/bnm-leakfix at fdee2f6. What follows traces this worktree's src/bnm/onsets.clj, which may differ from fdee2f6.

The world run keeps only model "named" (lb:1078). The named model's features are `[0 1 2] + named` (on:342): the intercept, the kind's history and the named inputs. They are built as follows:

| input | variables | used for | in the 69? | IL status |
|---|---|---|---|---|
| data/slow/events.tsv | the kind's rows (UCDP; Cline; GDELT; banking LV2026 and ESRB) | labels and the history features (on:881-882, on:574-588 `o/history-features`) | yes | unclear (sub-sources as in IL B) |
| data/slow/coverage.tsv | - | last scored quarter (on:883) | yes | yes |
| data/slow/series.tsv (+ variables.tsv, first-published.tsv) | political kinds: the `nm/political` 18 + `nm/political-economy` 6 (the political quarter set above, incl. food/price_index = FRED PFOODINDEXM, **no**); banking: the `nm/financial` 18 (incl. finance/vix, **no**; OECD share prices and rates, **unclear**) + political-economy 6 | named inputs (on:896-907; family on banking/market = :financial, nm:799-802), clipped to the fold's training range (on:650-659, on:691-694) | yes | file no; vars as above |
| data/runs/onsets-5/rows.tsv | the row universe (unit, quarter); its slow-layer `x` columns are not in the named features | which country-quarters are predicted (on:889, on:575-588) | **no, not among the 69** | not audited in IL |
| data/slow/event-mix.tsv | - | `--groups mix` loader (on:162, on:913). It feeds the +mix models only, not "named". | **no, not among the 69** | not audited in IL |

So r10-avail-clip's named predictions inherit at least one "no" series for every one of its six kinds: FRED PFOODINDEXM for the political kinds and FRED VIXCLS for banking. preds.tsv itself is "unclear" in IL 1 #65.

## 5. Summary

Counts are files in each kind's value closure, by IL per-file status. Shared core: 35 files, the same for all 12 non-banking kinds.

| kind | files | yes | yes-attr | no | unclear |
|---|---|---|---|---|---|
| growth_collapse | 46 | 3 | 12 | 10 | 21 |
| inflation_crisis | 38 | 3 | 10 | 10 | 15 |
| food_price_shock | 37 | 3 | 10 | 9 | 15 |
| banking_crisis | 33 | 3 | 10 | 3 | 17 |
| currency_crisis | 39 | 3 | 11 | 10 | 15 |
| sovereign_default | 37 | 3 | 12 | 7 | 15 |
| fiscal_consolidation | 39 | 3 | 10 | 11 | 15 |
| market_crash | 36 | 3 | 10 | 8 | 15 |
| protest_surge | 36 | 3 | 10 | 7 | 16 |
| violence_surge | 36 | 3 | 10 | 7 | 16 |
| coup | 37 | 3 | 10 | 7 | 17 |
| conflict_onset | 36 | 3 | 10 | 7 | 16 |
| war_onset | 36 | 3 | 10 | 7 | 16 |

### "no" and "unclear" inputs each kind cannot run without, as the code stands

Every non-banking kind (the core). Each of these is value-dependent through the lp year, exposure and quarter nodes.

no:
- series.tsv vars food/price_index (FRED PFOODINDEXM, political quarter set) or finance/vix (FRED VIXCLS, financial quarter set);
- political-annual.csv (COW NMC 6.0 nmc_*);
- 3 cow-nmc vintages;
- fiscal.csv (GMD gov_exp_real, gov_bal_gdp);
- political-long.csv (COW Intra-State, through others-counts of conflict and war).

unclear:
- lattice-annual.csv (WID top10, bottom50);
- 11 early Maddison vintages;
- kaopen.csv (Chinn-Ito);
- events.tsv (Cline coups through others-counts);
- political-states.csv (Gleditsch-Ward);
- political-long.csv coup rows (Archigos).

Kind-specific additions:

| kind | no | unclear |
|---|---|---|
| conflict_onset, war_onset | - (own COW long rows are already in the core) | preds.tsv |
| protest_surge, violence_surge | - | preds.tsv |
| coup | - | preds.tsv; onset-history.tsv; own catalogue Cline (events.tsv) |
| growth_collapse | econ-events.csv, econ-coverage.csv (GMD file terms); jst.csv (aftermath, banking catalogue); FRED BAA10Y, VIXCLS (leading) | rr/onsets.csv, lv2026.csv, 4 LV vintages (banking editions, aftermath); OECD share prices (market_crash catalogue units, aftermath); events.tsv LV2026 rows |
| inflation_crisis | econ-events.csv, econ-coverage.csv; fast/series.tsv at file level (only fast/fx is used, which IL C marks yes-attr) | - |
| food_price_shock | econ-events.csv, econ-coverage.csv; FRED PFOODINDEXM (leading, also in its quarter set) | - |
| currency_crisis | econ-events.csv, econ-coverage.csv; fast/series.tsv at file level (fast/fx used, yes-attr); FRED VIXCLS (quarter) | IRR finance/fx_peg (theory); OECD share prices and rates (quarter) |
| sovereign_default | FRED VIXCLS (quarter) | OECD share prices and rates (quarter) |
| fiscal_consolidation | econ-events.csv, econ-coverage.csv, fiscal-series.tsv (GMD); fast/spread (FRED OECD yields) | OECD (quarter) |
| market_crash | FRED BAA10Y, VIXCLS (leading, direction, quarter); global-monthly.tsv baa_spread, vix (global theory) | OECD share prices (catalogue, rerank, quarter); IRR fx_peg (global theory) |
| banking_crisis | jst.csv, jst-credit-gap.csv (JST NC-SA); FRED VIXCLS | rr/onsets.csv; lv2026.csv; 4 LV vintages; events.tsv LV2026 rows; kaopen.csv; lattice-annual.csv (MV, WID, Romer); lattice-quarterly.csv (OECD); 6 PWT 5.6-7.1 vintages (ki); OECD share prices and rates; preds.tsv |

Headline:
- **No kind is open as the code stands.** Every kind's value closure contains at least 3 "no" inputs and at least 15 "unclear" ones.
- The 12 non-banking kinds all inherit the lp year row from political-annual (NMC), the NMC vintages, fiscal.csv (GMD) and political-long (COW). They also inherit a FRED third-party series in their quarter set: PFOODINDEXM or VIXCLS.
- banking_crisis rests on JST (NC-SA) and VIXCLS.
- sovereign_default, protest_surge, violence_surge, conflict_onset and war_onset come closest: they add no "no" input beyond the core.
- Opening any kind would need, at minimum:
  - the lp year row without NMC, GMD and WID;
  - early Maddison only through the CC BY editions;
  - others-counts without the COW long catalogue;
  - a quarter set without FRED PFOODINDEXM or VIXCLS (the IMF fetched directly is yes-attr per IL A1);
  - exposure without Chinn-Ito;
  - catalogues and states free of Gleditsch-Ward and Cline where those are reached.

Untraced:
- the exact code of fdee2f6 for r10-avail-clip (traced against this worktree's onsets.clj);
- resources/bnm/* (releases.tsv, wdi-editions.tsv, countries.edn, ragged.edn, backcast-sources.edn): read by the code but outside the 69 and outside IL;
- whether a value-dependent read affects forecasts at every origin, or only at origins where the series has data.
