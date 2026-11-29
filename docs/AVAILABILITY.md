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

A datum is a record (source, series, unit, period, vintage, value,
available). The value is visible at month t when `available <= t` and no
later vintage of it is available at t. Readers ask one view, `known-at`, and
hold no timing logic. Availability is set once, at ingest, from metadata at
the grain the world has:

- releases with the units each covered (a blank list: every unit in the file);
- per-unit first-publication months where a source gives them (WDI archives,
  the ragged edge of each download);
- per-onset known months and the catalogue vintage that first listed it;
- a value held only in a later vintage than the one that would have been
  read is a backcast: it carries `:backcast true`, and scoring reports with
  and without such rows.

Staleness (how old a value may be and still be used) is a modelling choice
on top of the view, not a stand-in for publication lags. Aggregates read
their members through the same view, so a region never sees a member's
datum before the member does.

## Plan

| Step | What | Gate |
|---|---|---|
| A0 | Golden: every lattice-boundary input of the t168 command (each kind's `:gauges`, `:target`, `:offset`, `:exposure`, `:resolutions`) hashed per kind, scale and origin | Two builds hash identically |
| A1 | The `known-at` layer; readers ported one at a time | Under `:legacy` the golden is unchanged after every port |
| A2 | Metadata at real grain (release coverage, ragged edges, onset known months, catalogue vintages); the bugs below fixed behind the new setting | Tests per source |
| A3 | Old vintages (user's choice B): past PWT versions, Maddison editions, Laeven-Valencia 2008/2013/2018, V-Dem versions, WDI archives | Each download in its own directory with SOURCE.txt |
| A4 | One registered run on the new layer | Registered in CALIBRATION.md before it runs |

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
5. Single-vintage files dated as first published (above). LV2026 adds seven
   onsets LV2018 did not list and drops ten it did.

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
| NMC 7.0 listed, not held | the 7.0 file is now held (data/raw/vintages/cow-nmc/7.0) and read as an edition |
| Python and Clojure release semantics | `load-series` dates PWT in series.tsv by the release table, strictly, per unit |
| Urban growth chosen on future file content | NMC as published, else WDI |
| VIX and Baa dated twice | `load-series` dates daily quotes at their month's end |
| Readers on different dating options | one `load-series` dating; `world-gauges/read-raw` likewise |
| `onset-decay` ignored `:release` | `wr/onset-decay` |
| WDI-dated catalogues known before their year's edition | `:known-floor` (`with-edition-floors`) |
| Duplicated lag constants | resources/bnm/lags.edn and test/bnm/lags_test.clj |
| Single-vintage sources | resources/bnm/first-public.tsv, backcast-sources.edn (`--backcast exclude`) |
| Old vintages | Maddison and NMC editions in the year row, PWT's in banking's table, Laeven-Valencia's in banking's known onsets (data/raw/vintages, scripts/nmc-editions.py) |

Decided, not changed: events.tsv's per-onset `known` column dates UCDP
onsets on their own day, before the dataset's release, so the release
calendars stay the rule; onset-history.tsv's 18-month conflict lag is more
conservative than UCDP's October release at the December reads it is used
at, so it does not leak.
