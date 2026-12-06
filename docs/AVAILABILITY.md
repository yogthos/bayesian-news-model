# Availability: what was known, where, when

bnm-7yg.8.3.6, 29 November 2026. The design the user asked for on 29 November:
the lattice is nested (place inside place, scale inside scale), so what is
known must be tracked at the same grain. A source that covers 16 countries
should sharpen those 16 and leave every other country's inputs exactly as
they were.

## Why this exists

The 29 November audit (two read-only passes over the annual and the monthly
inputs, the onset catalogues and the aggregates) found:

- `data/slow/series.tsv` already stores an `available` month per (unit,
  series, period), the right grain. scripts/slow-normalize.py fills it with
  period end plus one lag per source, the same for every country.
- Nineteen mechanisms then correct that, each in its own reader: fixed lags
  (`emit`), PWT's `release_available`, `real-lags`, the BIS quarterly lag, IRR
  releases, `wdi-editions`, `first-published`, `wdi-edition-delay`, staleness
  caps (`quote-stale`, `publication-stale`, `lag-stale`) used as lags, `:lag`
  read-backs, `jst-lag`/`bis-lag`/`releases/read-year`, `valuation-quarter`,
  catalogue `:known-lag`, `:release` calendars, `:pit-calendar`, events.tsv
  `known`, `onsets/release-known`, onset-history.py's lags, and `:through`.
  None of them has a country dimension except `first-published` (behind
  `--fresh-inputs`) and the econ catalogues' `:through`.
- Most annual sources are single files of the latest vintage (Maddison, PWT,
  NMC, V-Dem, JST, WID, GMD, the Laeven-Valencia banking catalogue, the econ
  catalogues built on them), dated as if each value and each country's
  coverage had been published then.

## The rule

A value is read at month t only if it had been published by t, at the
grain the world has: per source, series, country, period and edition.

Where the timing lives (no reader takes a timing option):

- resources/bnm/releases.tsv is the one authority for when a release or
  edition came out (its `units` column for the countries it covered, `held`
  for whether its file is on disk, `vintage` for the edition held under
  data/raw/vintages, `approx` for a month not verified). test/bnm/
  releases_test.clj fails when a held edition's month or schema disagrees
  with it.
- `bnm.named/load-series` dates every series in series.tsv and the derived
  tables: true publication lags, WDI editions, releases per country, each
  country's own lag at a download's ragged edge (resources/bnm/ragged.edn),
  daily quotes at their month's end.
- `bnm.known` holds the primitives the readers call: releases per country
  (`read-year`, `first-release`), editions (`as-of`), catalogue editions
  (`catalogue-as-of`), ragged edges.
- Catalogues resolve by their release calendars, :known-lag, :known-floor
  (the WDI edition of the onset's year) and, for banking, its editions.

Staleness (how old a value may be and still be used) is a modelling choice
on top of this, not a stand-in for publication lags.

## Backcasts

A backcast is a value read at the right time but from a later revision
than the one then published. Two readings, both run and reported:

- `--backcast allow` (the default): every value at its publication date;
  where no edition is held, the file on disk supplies it (a revised value),
  and a source held only as one later file is read across its whole history.
- `--backcast exclude`: a source held only as one later file reads nothing
  before it first came out (its first release in releases.tsv), and an
  edition-dated variable reads nothing before its oldest held edition. After
  first publication such a source still reads its later revision: nothing
  held reconstructs the values first printed.

Neither is strict as-published reconstruction for every source; the table
says which sources are reconstructed.

| Source | Timing | Values |
|---|---|---|
| Maddison GDP per head, population | editions; release table before 2004 | as published from the 2004 edition; revised before |
| NMC | editions (4.0, 5.0, the 6.0 file, 7.0 from June 2026); release table before 2010 | as published from 4.0 (2010); revised before |
| PWT | editions; release table before 5.6 | as published from 5.6 (1995); revised before |
| Banking catalogue | Laeven-Valencia editions 2008-2026, Reinhart-Rogoff, JST, ESRB | listed as each edition listed it |
| WDI annual series | each country-year's first archived edition for inflation, private credit, population, population growth, urban share and growth per head (data/raw/vintages/wdi); the year's first edition otherwise | revised (archive values not yet read; about 45 more codes can be fetched with scripts/vintages/wdi_fetch.py) |
| BIS, FAOSTAT | lag per country (ragged edge) | revised |
| FRED series | true publication lags | revised (ALFRED vintages audited, not read) |
| IRR | release table | revised |
| UCDP catalogue | October release calendar | membership revised (editions downloaded, not matched: they list a conflict's first year, the catalogue its episodes) |
| V-Dem | editions v10-v15 and the v16 file (`political-vintages`); before v10 (March 2020) nothing under exclude (`--vdem-before-v10 nothing`; reading the file from its first public month, January 2016, was not shown better: docs/CALIBRATION.md, review fixes, 2 December 2026) | as published from v10 (2020); revised before |
| JST, WID, BVX, MV, GDD, Romer, GMD, EPWT, GDELT, WGI, GPR, EPU, OpenAlex | first public under exclude | revised |
| Econ catalogues (growth, inflation, currency) | edition floor of the onset's year | dated on revised data |

## Plan

| Step | What | Gate |
|---|---|---|
| A0 | Golden snapshot of t168's inputs | Dropped (the user's decision, 29 November: no legacy reading to hold) |
| A1 | The availability layer; readers ported | Done: one reading, no switches |
| A2 | Metadata at real grain (release coverage, ragged edges, onset known months, catalogue vintages); the bugs below fixed | Done: tests per source, except per-release country lists (releases.tsv `units` is empty; residual in bnm-7yg.8.3.6.3, 6 December 2026) |
| A3 | Old vintages (user's choice B): past PWT versions, Maddison editions, Laeven-Valencia 2008/2013/2018, V-Dem versions, WDI archives | Done, each download in its own directory with SOURCE.txt; WDI archives read for six codes only (Backcasts table). Residual (bnm-7yg.8.3.6.4, 6 December 2026): WDI edition values feed banking's first-print recession flag but are not yet substituted by `load-series`; UCDP editions not matched to the catalogue; UCDP 4-2015 month unknown; ALFRED sets FRED lags (`named/real-lags`) but its edition values are not read directly; no further downloads |
| A4 | One registered run on the new layer | Done: t177-avail and t178-avail-x (CALIBRATION.md, A4); t182-rel adopted 30 November 2026 |

## Issues found (29 November audit)

High, in the base of record:
1. Banking onsets known at 12 months (`lb/known-lag`); events.tsv and
   `release-known` say 18.
2. `published-through` ignores UCDP's October release without
   `--pit-calendar`: conflict and war onsets reach growth's aftermath kernels
   three months before release.
3. `by-data-year` (lattice_banking.clj) reads private credit and exchange
   rates at every period regardless of t; the BIS-or-WDI choice counts future
   quarters.
4. One lag per source where publication is staggered by country: BIS credit
   and house prices, BIS monthly CPI, FAOSTAT.
5. Single-vintage files dated as first published (above). By country and start year LV2026 holds every
   LV2018 onset and adds 13, nine of them starting in 2017 or earlier
   (data/raw/vintages/laeven-valencia/compare.tsv).

Medium:
6. Release coverage has no country dimension (Maddison 1982, 1989).
7. NMC 7.0 is in releases.tsv but not on disk: NMC gauges go nil at live
   origins from June 2026.
8. slow-normalize.py and releases.clj apply the release table with different
   strict semantics.
9. Urban growth picks NMC or WDI on what the file holds in the future and
   does not fall back.
10. The same datum has two dates (VIX and Baa at lag 0 in series.tsv, lag 1 in
    global-monthly); the per-onset known column is ignored by the lattice.

Low: `onset-decay` ignores `:release` (dormant in the base); duplicated
constants (food lag 9 twice, tertiary three times, onset-history lags);
staleness caps doubling as lags; WGI 1996-98 read as real time (unverified).

## Status (29 November 2026)

Reading every input as published is the only behaviour (the user's
decision, 29 November): the earlier point-in-time switches are withdrawn
(bnm.world-run/always-on), and the code before is in git at 15daf44, where
t168-sov-boc reproduces. `--backcast exclude` remains as a reporting
variant: it masks every source held only as one later file before it was
public.

| Audit item | Where it is fixed |
|---|---|
| Banking known at 12 months | `lb/banking-known-lag` 18, in the catalogue itself (the banking lattice's own catalogue kept 12 even under the old `--pit-calendar`) |
| UCDP read before release | release calendars always attached; `published-through` and `label-known-at` read them |
| `by-data-year` credit and fx read every period | `lb/credit-by-year`, `extended-table` |
| One lag per source (BIS, FAOSTAT) | `bnm.known/ragged-available`, resources/bnm/ragged.edn, applied by `load-series` |
| Release coverage per unit; releases not held | `bnm.known`, releases.tsv `units`/`held` |
| NMC 7.0 listed, not held | held (data/raw/vintages/cow-nmc/7.0) and read as an edition from June 2026; until 2 December 2026 `with-current` dropped it as newer than the 6.0 file, so live origins still read 2016 (CALIBRATION.md, NMC 7.0) |
| Python and Clojure release semantics | `load-series` dates PWT in series.tsv by the release table, strictly, per unit |
| Urban growth chosen on future file content | NMC as published, else WDI |
| VIX and Baa dated twice | `load-series` dates daily quotes at their month's end |
| Readers on different dating options | one `load-series` dating; `world-gauges/read-raw` likewise |
| `onset-decay` ignored `:release` | `wr/onset-decay` |
| WDI-dated catalogues known before their year's edition | `:known-floor` (`with-edition-floors`) |
| Duplicated lag constants | resources/bnm/lags.edn and test/bnm/lags_test.clj |
| Single-vintage sources | resources/bnm/releases.tsv (first public), backcast-sources.edn (`--backcast exclude`) |
| Old vintages | Maddison, NMC and V-Dem editions in the year row, PWT's in banking's table, Laeven-Valencia's in banking's known onsets (data/raw/vintages, scripts/nmc-editions.py) |

Decided, not changed: events.tsv's per-onset `known` column dates UCDP
onsets on their own day, before the dataset's release, so the release
calendars stay the rule; onset-history.tsv's 18-month conflict lag is more
conservative than UCDP's October release at the December reads it is used
at, so it does not leak.
