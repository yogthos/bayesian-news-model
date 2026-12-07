# Feeds: every source the production model is fed

Principle 14 (docs/PRINCIPLES.md): once training is done the model runs in
production and is fed new data as it is published, and learns from it. This
file lists every source behind the forecasts: where it comes from, how often
it is published, how it is fetched, and which of the ledger's inputs
(bnm.ledger/inputs) it reaches. A source no feed lists does not enter
production. `python3 -I scripts/check-feeds.py` checks that every ledger
input and every fetch group is listed here.

**Licences (7 December 2026).** Being listed here doesn't make a feed usable in production. docs/INPUT-LICENCES.md audits each source's terms:
- FRED's terms forbid storing, caching or archiving FRED content, so the FRED rows below are blocked as production feeds until their series come from their publishers (BLS, BEA, the Fed Board, Census, EIA, IMF, OECD).
- EM-DAT's dated HDX link now serves the newest edition, so `fetch-slow.sh events` pins the held edition's SHA-256 and fails rather than take another.

Three kinds of feed:

- **Moving.** The publisher revises the same file in place. Each refresh
  refetches it (`FORCE=1`), and the read is dated by its known lag
  (resources/bnm) so no origin reads what was not yet out.
- **Editioned.** The publisher issues numbered editions. A new edition is
  stored as a vintage (data/raw/vintages/<source>/<edition>, MANIFEST.tsv,
  a resources/bnm/releases.tsv row) so earlier origins keep reading the
  edition they had. Moving the current edition is the user's decision.
- **Internal.** Built here from the others (onset rows, the known run).
  Each refresh rebuilds it.

Cadences are the publishers' usual schedules. Check each one at refresh
time; publishers change them.

## Moving feeds

| feed | publisher cadence | fetch | lands in | reaches (ledger inputs) | last fetched |
|---|---|---|---|---|---|
| FRED series (prices, rates, activity, logistics) | monthly, some daily | `fetch-slow.sh fred` | data/raw/slow/fred | data/slow/*, global-monthly | 2026-12-03 |
| World Bank WDI (annual panels) | several updates a year (largest July and December) | `fetch-slow.sh worldbank` | data/raw/slow/worldbank | data/slow/*, rer-annual, econ-events, econ-coverage | 2026-12-03 |
| BIS bulk (credit gap, total credit, DSR, property, policy rates, CPI, EER, XRU) | quarterly (Mar, Jun, Sep, Dec); rates and FX more often | `fetch-slow.sh bis` | data/raw/slow/bis | data/slow/*, global-monthly | 2026-12-03 |
| OECD CLI and financial indicators | monthly | `fetch-slow.sh oecd` | data/raw/slow/oecd | data/slow/* | 2026-12-03 |
| IMF commodity terms of trade (DBnomics) | monthly | `fetch-slow.sh imf` | data/raw/slow/imf | data/slow/* | 2026-12-03 |
| Our World in Data energy and CO2 | a few times a year | `fetch-slow.sh owid` | data/raw/slow/owid | data/slow/* | 2026-12-03 |
| JODI oil and gas | monthly | `fetch-slow.sh jodi` | data/raw/slow/jodi | data/slow/* | 2026-12-03 |
| FAOSTAT consumer prices; crops and livestock | prices monthly; crops yearly | `fetch-slow.sh faostat` | data/raw/slow/faostat | data/slow/* | 2026-12-03 |
| NY Fed GSCPI | monthly | `fetch-slow.sh nyfed`, `shocks` | data/raw/slow/nyfed, gscpi | data/slow/* | 2026-12-03 |
| Caldara-Iacoviello GPR; WTI spot | monthly | `fetch-slow.sh shocks` | data/raw/slow/gpr, market | data/slow/*, global-monthly | 2026-12-03 |
| Baker-Bloom-Davis EPU | monthly | `fetch-slow.sh epu` | data/raw/slow/epu | data/slow/* | 2026-12-03 |
| GISTEMP, ONI | monthly | `fetch-slow.sh climate` | data/raw/slow/climate | data/slow/* | 2026-12-03 |
| OpenAlex works by field | continuous | `fetch-slow.sh openalex` | data/raw/slow/openalex | data/slow/* | 2026-12-03 |
| Markets (Ken French, CAPE, EBP, long FRED series) | monthly | `fetch-slow.sh market` | data/raw/slow/market | global-monthly | 2026-12-03 |
| EM-DAT country profiles (HDX) | about monthly | `fetch-slow.sh events` | data/raw/slow/disasters | data/slow/events.tsv | 2026-10 |
| GDELT events, binned | every 15 minutes | `refresh-data.sh gdelt` (fetch-data.sh, ingest.sh, bnm.bins, politics-monthly.py) | data/raw/slow/politics/gdelt.tsv | data/slow/* (6 politics series) | 2026-12-03 |
| FRED daily equity indices (market layer, bnm-cfx): DJIA, NIKKEI225, Nasdaq China, China A shares, Hong Kong (93 series), Nasdaq country indices for 40 more countries (80 series) | each trading day | `refresh-data.sh market` (ids in scripts/market-daily-series.txt) | data/raw/fetch-<date>/market-daily | none yet (layer not built) | 2026-12-03 |
| World Bank Pink Sheet | monthly (first days of the month) | dated directory, see below | data/raw/fast-pinksheet | data/fast/series.tsv, global-monthly | 2026-12-02 (3 Nov edition) |
| BIS US dollar exchange rates (WS_XRU) | weekly | dated directory | data/raw/fast-fx | data/fast/series.tsv | 2026-12-03 |
| OECD 10-year yields via FRED (IRLTLT01, GS10) | monthly | dated directory | data/raw/fast-spreads | data/fast/series.tsv | 2026-12-03 |
| IMF PortWatch | weekly | `fast-data.py portwatch` | data/raw/fast-portwatch | data/fast/series.tsv | 2026-12-03 |

The fast layer's files are fetched into data/raw/fetch-<date>/<feed>/ with
a SOURCE.txt, checked, then copied into data/raw/<feed>; the copy they
replace is in that refresh's backup.

## Editioned feeds

| feed | publisher cadence | current edition | lands in | reaches |
|---|---|---|---|---|
| V-Dem | yearly, March | v16 (v10-v15 as vintages) | data/raw/slow/vdem, vintages/vdem | data/slow/*, political-annual, vintages |
| Penn World Table | irregular, about every 2-3 years | 11.0 (5.6-10.01 as vintages) | data/raw/slow/pwt, vintages/pwt | pwt110-full.csv, data/slow/*, vintages |
| Maddison Project | irregular | mpd2020 and earlier as vintages | vintages/maddison | vintages |
| COW National Material Capabilities | irregular | 7.0 (June 2026; 4.0, 5.0 as vintages; 6.0 file) | vintages/cow-nmc | vintages |
| WDI first publications (DataBank source 57) | each WDI edition | 2026 Nov (6 series) | vintages/wdi | first-published.tsv; NY.GDP.PCAP.KD.ZG and SP.POP.GROW editions.tsv (banking's recession flag on first prints, since t189-fp) |
| UCDP/PRIO armed conflict | yearly, about June | 26.1 | data/raw/slow/ucdp | data/slow/events.tsv, onset-history, political-long, political-states |
| Cline Center coups | irregular; manual download (the site refuses scripts) | 2.2.2 | data/raw/slow/coups | data/slow/events.tsv, political-long |
| COW intra-state wars, Archigos | rare | as on disk; Archigos 4.1 | data/raw/slow/cow-intra, archigos | political-long, political-states |
| Laeven-Valencia banking crises | irregular (IMF working papers) | 2026 (WP/26/94, transcribed); 2008-2018 as vintages | data/raw/slow/lv, vintages/laeven-valencia | lv2026.csv, vintages |
| Reinhart-Rogoff crisis chronology | no longer updated; `fetch-slow.sh crises` | 2016 | data/raw/slow/rr | rr/onsets.csv |
| Ilzetzki-Reinhart-Rogoff regimes and anchors | yearly | to 2025 | data/raw/slow/irr | data/slow/* |
| Chinn-Ito openness | yearly; `fetch-slow.sh crises` | 2023 | data/raw/slow/kaopen | kaopen.csv |
| Jordà-Schularick-Taylor Macrohistory | irregular | R6 | data/raw/slow/jst | jst.csv, jst-credit-gap |
| Global Macro Database | quarterly (Mar, Jun, Sep, Dec) | 2026_09 | data/raw/slow/fiscal | fiscal.csv, fiscal-series, econ-events, econ-coverage |
| BoC-BoE sovereign defaults | yearly | 2026 (1960-2025) | data/raw/slow/boc-boe-2026 | sovereign-boc, sovereign-boc-coverage |
| ESRB financial crises | irregular | 2022 | data/raw/slow/esrb | data/slow/events.tsv |
| CRU TS via the World Bank CCKP | yearly | 4.07 (to 2022, fixed in the URL) | data/raw/slow/climate/cru_* | data/slow/* |
| BVX bank equity, Müller-Verner credit, EPWT, WID, IMF GDD | irregular | as in scripts/lattice-data.py | data/raw/slow/bvx, mullerverner, epwt, imf-gdd | lattice-annual, lattice-quarterly |

## Internal feeds

| feed | rebuilt by | reaches |
|---|---|---|
| derived tables | scripts/global-monthly.py, rer-annual.py, onset-history.py, political-long.py, lattice-data.py, fiscal-data.py, fiscal-series.py, jst-credit-gap.py, docs/studies/sovereign_catalogues.py, `bnm.economic-events` | data/derived/* |
| onset rows | `bnm.onsets --to <year>` | the known run's rows |
| the known run | r7-at-fx's command kind by kind on the newest rows, with each test row clipped to its fold's training range (data/runs/r10-avail-clip/run.sh) | data/runs/r10-avail-clip/preds.tsv (r10-avail until 3 December 2026) |

## The refresh cycle

1. Back up what the refresh replaces, the known run included: `REFRESH_ID=<first day> scripts/refresh-data.sh backup` writes data/backup/pre-refresh-<REFRESH_ID>. Every phase of one refresh takes the same REFRESH_ID.
2. Refetch every moving feed. Check each editioned feed for a new edition and list it for the user.
3. Rebuild the internal feeds in order: normalize, the fast build, the derived tables, the onset rows, the known run.
4. A phase fails when any download or GDELT ingest worker fails, and names what failed, so a refresh never mixes new and old files silently (`bash scripts/refresh-test.sh` checks this). Report which ledger inputs changed by hash, and add releases.tsv rows for new editions. `derive` and `hashes` fail if any code path the ledger pins (src, resources, tools, test, deps.edn) changed; every phase runs from a frozen copy of the script.
5. Before each quarterly issue: run the ledger's command to the issue's last month and confirm every kind has rows at the issue's quarter.

Refreshes so far: 2026-12-03 (repeat for the new base's known run; the fast layer now has a phase), 2026-12-02 (for 2027-Q1, repeated in late January; multpl.com refused the CAPE page, October copy kept, read by no pipeline script; the fetch was dropped on 2 December).

## Gaps (found 2 December 2026)

1. GDELT was not in the refresh; its six politics series stopped at the 16 October 2026 fetch (fixed 2 December: `refresh-data.sh gdelt`).
2. political-long.py reads data/slow/events.tsv, which UCDP 26.1 changes, but the registered refresh does not rebuild it.
3. The refresh script's derive step left out episodes, lattice-data and banking-series, which the registration lists (fixed 2 December).
4. The raw files for banking-series (data/raw/slow/worldbank-banks, wdi-archives-banks) have no fetch group.
5. WDI first publications are not extended when a new WDI edition comes out (scripts/vintages/wdi_fetch.py does it by hand).
6. CRU TS is pinned to 4.07 in the URL, so refetching never passes 2022.
7. sovereign-boc.csv is built by a study script, not by the pipeline.
