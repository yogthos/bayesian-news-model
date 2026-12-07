# Licence audit: the 69 inputs of bnm's world model

Scope: the 69 paths in `bnm.base/inputs` (bnm-lib worktree, src/bnm/base.clj). Data under /Users/yogthos/src/bayesian-news-model/data. Checked 7 December 2026.

Method: traced each file to its builder (scripts/*.py, tools/bnm/*.clj, docs/studies/sovereign_catalogues.py, scripts/fetch-slow.sh, docs/FEEDS.md, the SOURCE.txt/SOURCE.md next to each raw download), then fetched each publisher's terms page. Per-indicator WDI licences come from the World Bank API metadata (`/v2/sources/2/series/<code>/metadata`, field License_Type). FRED terms come from each series page's copyright tag and https://fred.stlouisfed.org/legal/. "unclear" means the terms could not be confirmed. The note says what was checked.

Categories:
- **yes**: no third-party terms attach (bnm's own metadata), or CC0.
- **yes-attr**: redistributable under an open licence or terms with attribution. Share-alike (SA) is noted where it applies.
- **no**: the terms forbid redistribution, or allow only non-commercial use or no derivatives, or require permission.
- **unclear**: no licence stated, or the terms page could not be read.

Fetch: whether a host can rebuild the file from the source. **edition** means a stable per-version URL or DOI. **latest** means the URL serves whatever is current, so a refetch gives different bytes. **manual** means the publisher refuses scripts, or the file was hand-transcribed.

## Counts

| category | files |
|---|---|
| yes | 3 |
| yes-attr | 22 |
| no | 14 |
| unclear | 30 |

## 1. Per file

| # | path | upstream source(s) | licence / terms (URL) | redistributable | fetch | notes |
|---|---|---|---|---|---|---|
| 1 | data/derived/econ-coverage.csv | Global Macro Database 2026_09 (via fiscal.csv), WDI (gdp per capita, CPI inflation, LCU/USD), FAOSTAT food CPI, Laeven-Valencia 2018 (IMF WP), Reinhart-Rogoff (HBS) | GMD Research Use Terms https://www.globalmacrodata.com/license.html | no | GMD edition; others latest | Coverage spans (months) per kind and country; tools/bnm/economic_events.clj. GMD terms: data derived from the GMD may not be distributed without contacting the maintainers, and may not go into a "product, model, index" without written permission. |
| 2 | data/derived/econ-events.csv | same as 1 | GMD terms (as 1); WDI CC BY 4.0; FAO CC BY 4.0; IMF terms; HBS none stated | no | as 1 | sovereign_default uses GMD gmd_sovereign, LV2018 and RR; fiscal_consolidation uses GMD. |
| 3 | data/derived/fiscal-series.tsv | GMD 2026_09 | GMD terms | no | edition: https://gmd-releases.s3.ap-southeast-2.amazonaws.com/data/distribute/GMD_2026_09.dta (HTTP 200 today) | scripts/fiscal-series.py from fiscal.csv. |
| 4 | data/derived/fiscal.csv | GMD 2026_09 | GMD terms | no | edition (as 3) | scripts/fiscal-data.py. GMD terms: free use only for academics, teachers and non-profits; "do not republish the GMD"; companies need written permission. bnm's own downloads log already says "research-use terms, not to be re-hosted". |
| 5 | data/derived/global-monthly.tsv | BIS WS_EER; FRED WTISPLC; World Bank Pink Sheet food (via fast/series); FRED BAA (Moody's) less GS10; FRED VIXCLS (CBOE) | FRED https://fred.stlouisfed.org/legal/; Moody's notice on the BAA page; BIS https://data.bis.org/help/legal | no | latest | baa_spread is Moody's data: the series notes forbid copying, redistributing or storing it without Moody's consent. vix is CBOE's copyright on FRED. The other three series are redistributable. |
| 6 | data/derived/jst-credit-gap.csv | JST Macrohistory R6 | CC BY-NC-SA 4.0 https://www.macrohistory.net/database/ | no | edition (JSTdatasetR6.dta; the URL carries a `?t=` token) | Non-commercial and share-alike. The page says commercial data providers may not integrate any part of it. A strictly non-commercial bundle under CC BY-NC-SA could carry it. |
| 7 | data/derived/lattice-annual.csv | BVX (Baron-Verner-Xiong); Müller-Verner; EPWT 7.0; WID.world; IMF Global Debt Database; Romer-Romer distress | BVX CC0 (Harvard Dataverse API); M-V Zenodo "other-open", no licence text (Zenodo API); EPWT: the Dataverse copy is CC0 (API); WID none found; IMF data terms https://www.imf.org/en/About/copyright-and-terms; Romer none stated | unclear | BVX, M-V, EPWT editions (DOIs); WID latest; GDD latest (DataMapper API) | Blocked by WID (no terms page found: wid.world/terms-of-use 404; the bulk README has no licence), Romer (no licence) and M-V (no licence text). |
| 8 | data/derived/lattice-quarterly.csv | OECD analytical house prices (DF_HOUSE_PRICES) | OECD terms https://www.oecd.org/en/about/terms-conditions.html | unclear | latest | The OECD terms page and the open-by-default page return 403 to fetches. bnm's SOURCE.md says CC BY 4.0, but that is unverified. |
| 9 | data/derived/onset-history.tsv | data/slow/events.tsv | as 67 | unclear | as 67 | Counts and time-since per kind, from events.tsv. |
| 10 | data/derived/political-annual.csv | V-Dem v16; COW NMC 6.0; Maddison MPD 2023 | V-Dem CC BY-SA 4.0; COW terms https://correlatesofwar.org/data-sets/; MPD 2023 CC BY 4.0 (Dataverse API doi:10.34894/INZBF2) | no | V-Dem and MPD editions; COW edition (NMC-60 file) | COW terms: "not to distribute the dataset to any third party without written permission", and no commercial use. |
| 11 | data/derived/political-long.csv | COW Intra-State Wars v5.1; Archigos 4.1; Gleditsch-Ward iisystem.dat; Cline cowcodes | COW terms (as 10); Archigos none stated https://www.rochester.edu/college/faculty/hgoemans/data.htm | no | COW edition; Archigos 4.1 still linked as the "previous" version | Conflict and war onsets come from COW. |
| 12 | data/derived/political-states.csv | Gleditsch-Ward independent states (iisystem.dat), Cline cowcodes | not confirmed: ksgleditsch.com has an expired TLS certificate, so the fetch failed | unclear | latest (http://ksgleditsch.com/data/iisystem.dat) | Years each state is in the system. |
| 13 | data/derived/rer-annual.tsv | WDI PA.NUS.FCRF, FP.CPI.TOTL.ZG (IMF IFS-sourced) | CC BY 4.0 (WB API metadata for both codes) https://datacatalog.worldbank.org/public-licenses | yes-attr | latest | |
| 14 | data/derived/sovereign-boc-coverage.csv | BoC-BoE Sovereign Default Database 2026 | Bank of Canada terms https://www.bankofcanada.ca/terms/ | yes-attr | edition: valet group DEBT_2026 (DEBT_2025 also still answers 200) | The BoC terms allow free use, copying and distribution with attribution. Third-party content in BoC material is excluded, and the database "draws on published datasets compiled by various public and private sector sources". The file holds only coverage years. |
| 15 | data/derived/sovereign-boc.csv | BoC-BoE 2026 | as 14 | yes-attr | as 14 | Onset years only (no amounts); docs/studies/sovereign_catalogues.py. FEEDS.md notes the pipeline does not build it. |
| 16 | data/fast/series.tsv | BIS WS_XRU; WB Pink Sheet (energy, fertiliser, food); FRED IRLTLT01* (OECD) and GS10; IMF PortWatch | BIS terms; WB CC BY 4.0; FRED (IRLTLT01 tagged "Copyrighted: Citation Required", source OECD); PortWatch none found | no | latest (PortWatch ArcGIS service, latest) | fast/spread uses OECD yields obtained through FRED, which is third-party content on FRED. PortWatch terms: no terms page found (FAQ and data pages are empty to fetch); bnm's SOURCE.txt says "free use with attribution", unverified. fast/fx, energy, fertiliser and food are redistributable on their own. |
| 17 | data/raw/slow/jst/jst.csv | JST Macrohistory R6 | CC BY-NC-SA 4.0 (as 6) | no | edition | |
| 18 | data/raw/slow/kaopen/kaopen.csv | Chinn-Ito KAOPEN 2023 | none named; the page says "All rights reserved" https://web.pdx.edu/~ito/Chinn-Ito_website.htm | unclear | latest-ish: kaopen_2023.dta is edition-named, but the page hosts only the current edition | Citation requested. |
| 19 | data/raw/slow/lv/lv2026.csv | Laeven & Valencia, IMF WP/26/94, Table A1 | IMF terms (as 7). A working paper is IMF "Content", not "Data": no redistribution or derivative works without permission. | unclear | manual: hand-transcribed from page images (scripts/curated/laeven-valencia-2026-table-a1.csv); imf.org returns 403 to scripts | The terms cover the paper. Whether a table of crisis years is "Data" under the IMF terms is not stated. |
| 20 | data/raw/slow/pwt/pwt110-full.csv | PWT 11.0 | CC BY 4.0 (https://www.rug.nl/ggdc/productivity/pwt/; Dataverse doi:10.34894/FABVLR) | yes-attr | edition | Cite Feenstra, Inklaar & Timmer (2015). |
| 21 | data/raw/slow/rr/onsets.csv | Reinhart-Rogoff global crises data (HBS BFFS), file dated 2016-09-23 | none stated; site footer "Copyright President & Fellows of Harvard College" https://www.hbs.edu/behavioral-finance-and-financial-stability/data/Pages/global.aspx | unclear | edition-named file (20160923_global_crisis_data.xlsx); no longer updated | |
| 22 | data/raw/vintages/MANIFEST.tsv | bnm metadata | bnm's own | yes | n/a | |
| 23-25 | data/raw/vintages/cow-nmc/{4.0,5.0,7.0}/tidy.tsv | COW NMC 4.0, 5.0, 7.0 | COW terms (as 10) | no (3 files) | edition (versioned file names on correlatesofwar.org) | A host may fetch these itself, but only for non-commercial use. |
| 26-29 | data/raw/vintages/laeven-valencia/{2008-wp08224,2010-wp10146,2012-wp12163,2018-wp18206}/onsets.tsv | Laeven-Valencia IMF WPs 08/224, 10/146, 12/163, 18/206 and their data files | IMF terms (as 19) | unclear (4) | edition, but imf.org refuses scripts (403); bnm used Wayback captures with recorded digests | |
| 30-40 | data/raw/vintages/maddison/{hs2004-04,hs2005,hs2006-09,hs2006-10,hs2007-03,hs2008-09,hs2009-03,hs2010-02,md2010,mpd2013-first,mpd2013}/tidy.tsv | Angus Maddison historical statistics files; Maddison Project 2013 | HS files and md2010: no licence (the files say "Copyright Angus Maddison"; the md2010 release page has no licence). MPD 2013 page: attribution requirement only, no licence https://www.rug.nl/ggdc/historicaldevelopment/maddison/releases/maddison-project-database-2013 | unclear (11) | edition. 8 HS files and mpd2013-first are Wayback captures (ids and digests in SOURCE.txt); md2010 and mpd2013 are still on rug.nl | The GGDC "Disclaimer & Copyright" page linked from these pages was not read. |
| 41-42 | data/raw/vintages/maddison/{mpd2018,mpd2020}/tidy.tsv | Maddison Project 2018, 2020 | CC BY 4.0 (release pages, fetched) | yes-attr (2) | edition (rug.nl) | Cite the original country papers where fewer than 12 countries are used or when shown graphically. |
| 43-48 | data/raw/vintages/pwt/{5.6,6.1,6.2,6.3,7.0,7.1}/tidy.tsv | PWT 5.6-7.1 (Penn CIC, hosted by GGDC) | no licence on the release pages (7.1 checked: citation request only) | unclear (6) | edition (rug.nl/ggdc/docs/...) | |
| 49-54 | data/raw/vintages/pwt/{8.0,8.1,9.0,9.1,10.0,10.01}/tidy.tsv | PWT 8.0-10.01 | CC BY 4.0 (release pages for 8.0, 8.1, 9.0, 9.1 and 10.0 fetched; 10.01 from Dataverse API) | yes-attr (6) | edition | |
| 55-61 | data/raw/vintages/vdem/{v10,v11,v11.1,v12,v13,v14,v15}/tidy.tsv | V-Dem country-year v10-v15 (vdemdata GitHub tags) | CC BY-SA 4.0 https://www.v-dem.net/data/the-v-dem-dataset/ | yes-attr, SA (7) | edition (GitHub tags and commits) | The page fetched states the licence for v16. Earlier versions were not re-checked. Share-alike: derived tables must carry CC BY-SA. |
| 62 | data/raw/vintages/wdi/first-published.tsv | WDI Database Archives (source 57), 6 series | CC BY 4.0 (per-indicator WB metadata for these codes) | yes-attr | edition (per-edition API calls) | Includes SP.POP.TOTL and growth series (UN WPP-sourced, CC BY per WB metadata). |
| 63 | data/raw/vintages/wdi/NY.GDP.PCAP.KD.ZG/editions.tsv | WDI archives | CC BY 4.0 | yes-attr | edition | |
| 64 | data/raw/vintages/wdi/SP.POP.GROW/editions.tsv | WDI archives | CC BY 4.0 | yes-attr | edition | |
| 65 | data/runs/r10-avail-clip/preds.tsv | bnm model output (onsets run), trained on series.tsv, events.tsv and the derived tables | bnm's own, but see the notes | unclear | rebuildable from inputs with run.sh | Upstream terms that reach model outputs: GMD forbids putting GMD data "in whole, partial, or derived form" into a "product, model, index" without permission. EM-DAT's licence forbids merging it with other databases and making it available to for-profit entities. EM-DAT's HDX copy is CC BY-NC-ND. JST is non-commercial. Whether predictions count as derived data is a legal question this audit does not settle. |
| 66 | data/slow/coverage.tsv | bnm metadata (last month covered per event kind) | bnm's own | yes | n/a | |
| 67 | data/slow/events.tsv | Laeven-Valencia 2026 (banking); ESRB crises database 2022 (banking); UCDP/PRIO ACD 26.1 (conflict, war); Cline Center coups 2.2.2; OECD share prices (market_crash); GDELT bins (protest, violence) | see sub-table B | unclear | mixed; see B | Blocked by LV2026 (IMF content), Cline (licence on the 2.2.2 page not readable) and OECD (terms 403). |
| 68 | data/slow/series.tsv | 193 variables, about 25 sources | see sub-table A | no | mostly latest | Blocked by EM-DAT (NC-ND), FRED third-party series (S&P, Nasdaq, Moody's, CBOE, Michigan, Freddie Mac, IMF and Chicago Fed via FRED) and SIPRI (via WDI). |
| 69 | data/slow/variables.tsv | bnm metadata | bnm's own | yes | n/a | |

## 2. Sub-tables for multi-source files

### A. data/slow/series.tsv (by variables.tsv source column)

| source (n vars) | terms (URL) | redistributable | fetch | notes |
|---|---|---|---|---|
| World Bank WDI, 49 codes except the 2 SIPRI codes (47) | CC BY 4.0, per-indicator License_Type from the WB API; https://datacatalog.worldbank.org/public-licenses | yes-attr | latest (api.worldbank.org/v2/country/all/indicator/...); past editions through source 57 | Includes WGI GOV_WGI_GE.EST (source 3, CC BY 4.0). Indicators sourced from IEA, ITU, WIPO, UNESCO, Comtrade, ILO and UN WPP are all labelled CC BY 4.0 in WB metadata. |
| WDI MS.MIL.XPND.GD.ZS, MS.MIL.XPND.CD (2) | "SIPRI terms and conditions" (WB metadata) https://www.sipri.org/about/terms-and-conditions | no | latest | SIPRI: reproducing more than 10% of a dataset needs authorization; unlicensed commercial use is a breach. |
| FRED (50 series) | see sub-table A1 | mixed | latest (fredgraph.csv) | |
| Our World in Data CO2 and energy (12) | OWID: CC BY for OWID-produced data. Third-party data "is subject to the license terms from the original third-party authors" (https://github.com/owid/co2-data, https://github.com/owid/energy-data) | unclear | latest (master branch CSV; git history holds past states) | The energy variables come mostly from the Energy Institute Statistical Review, whose terms page returned 403. The CO2 constituents' licences were not checked. |
| OpenAlex (8) | CC0 https://openalex.org/about | yes | latest | |
| FAOSTAT crops (8), FAOSTAT consumer prices (3) | CC BY 4.0, FAO database terms https://www.fao.org/contact-us/terms/db-terms-of-use/en/ | yes-attr | latest (bulk zip) | FAO adds: no use "in conjunction with the promotion of a commercial enterprise"; third-party data inside may be restricted (check the metadata). |
| JODI oil and gas (7) | no data licence found; site terms say "All rights reserved" https://www.jodidata.org/terms-of-use.aspx | unclear | latest | |
| GDELT via bnm bins (6) | GDELT: unrestricted use; redistribution allowed with citation and a link https://www.gdeltproject.org/about.html | yes-attr | raw daily files are stable per day; the bins are bnm code | |
| Ilzetzki-Reinhart-Rogoff anchor and classification (8) | none stated; citation requested https://www.ilzetzki.com/irr-data | unclear | edition-named files (…_1946-2025.xlsx), latest only | |
| OECD CLI (1), OECD financial indicators (3) | OECD terms page 403 | unclear | latest (SDMX) | |
| BIS total credit, DSR, credit gaps, property, policy rates, CPI, EER (12) | BIS statistics terms https://data.bis.org/help/legal: use is "unrestricted" if the BIS is cited; commercial products may include them at no extra charge | yes-attr | latest (bulk zip) | finance/policy_rate uses FRED FEDFUNDS for the US (public domain). |
| EM-DAT via HDX (3) | CC BY-NC-ND 4.0 (HDX API license field); EM-DAT Database License Agreement (16 Nov 2026) https://doc.emdat.be/docs/legal/database-license-agreement/ | no | latest only: the dated HDX URL in fetch-slow.sh now redirects (302); the current file is EMDAT-country-profiles_2026_12_02.xlsx | NC and ND. The licence bars redistribution, merging with other databases, and for-profit users (EUR 10,000/yr licence). No registration on HDX. |
| CRU TS 4.07 via World Bank CCKP (2) | CRU: Open Database License, with contents under the Database Contents License https://crudata.uea.ac.uk/cru/data/hrg/; the CCKP terms page returned 403 | yes-attr, SA | edition (4.07 fixed in the URL) | ODbL share-alike applies to derived databases used publicly. |
| PWT 11.0 (4) | CC BY 4.0 | yes-attr | edition | |
| V-Dem v16 (9) | CC BY-SA 4.0 | yes-attr, SA | edition (V-Dem-CY-Core-v16_csv.zip) | |
| NY Fed GSCPI (1) | NY Fed terms https://www.newyorkfed.org/privacy/termsofuse: use, copy, distribute for personal or business purposes; keep the copyright notice; pass on the same terms; no implied endorsement | yes-attr | latest | |
| NOAA CPC ONI (1) | NWS disclaimer: public domain unless noted https://www.weather.gov/disclaimer | yes | latest | CPC is an NWS centre. The disclaimer fetched is weather.gov's, not cpc.ncep.noaa.gov's (which returned 404). |
| NASA GISTEMP v4 (1) | no licence on the page; citation requested https://data.giss.nasa.gov/gistemp/ | unclear (citation only) | latest | |
| IMF PCTOT via DBnomics (1) | IMF data terms: download, copy, publish, distribute with attribution; commercial reuse needs permission | yes-attr | latest | |
| Caldara-Iacoviello GPR (1) | CC BY https://www.matteoiacoviello.com/gpr.htm | yes-attr | latest | |
| Baker-Bloom-Davis EPU (1) | CC BY 4.0 https://www.policyuncertainty.com/ | yes-attr | latest | |

#### A1. FRED series in series.tsv, by owner

FRED terms (https://fred.stlouisfed.org/legal/):
- Prohibited uses include "Redistribute any third party's proprietary content, including any graphs, maps, images, logos, data, or datasets".
- Full terms item (p): without the Bank's consent, you may not "Store, cache, or archive any portion of the FRED® Services or FRED® Content" or incorporate it "in any database, compilation, archive".
- "Copyrighted: Pre-Approval Required": any use beyond personal use needs the copyright holder's permission.
- "Copyrighted: Citation Required": use with attribution, provided no prohibited use.
- "Public Domain: Citation Requested": usable without permission.

Item (p) applies to FRED content generally. For public-domain series, the safe route is to fetch them from the originating agency rather than ship FRED's copy.

| owner (FRED tag) | series | redistributable | notes |
|---|---|---|---|
| S&P Dow Jones Indices (Pre-Approval Required) | SP500, CSUSHPINSA | no | SP500 notes: "Reproduction of S&P 500 in any form is prohibited except with the prior written permission". |
| Nasdaq (Pre-Approval Required) | NASDAQCOM | no | |
| Moody's (Citation Required, but Moody's notice forbids redistribution) | AAA10Y, BAA10Y | no | "MAY NOT BE COPIED OR OTHERWISE REPRODUCED, REPACKAGED, FURTHER TRANSMITTED... WITHOUT MOODY'S PRIOR WRITTEN CONSENT". |
| CBOE (Citation Required) | VIXCLS | no | Third-party proprietary content. |
| University of Michigan (Citation Required) | UMCSENT | no | Third-party; "Reprinted with permission". |
| Freddie Mac (Citation Required) | MORTGAGE30US | no | Third-party. |
| IMF Primary Commodity Prices (Citation Required) | PALLFNFINDEXM, PALUMUSDM, PCOPPUSDM, PIORECRUSDM, PNICKUSDM, PCOALAUUSDM, PNGASJPUSDM, PNGASEUUSDM, PNRGINDEXM, PMAIZMTUSDM, PFOODINDEXM, PRICENPQUSDM, PSOYBUSDM, PSUGAISAUSDM, PWHEAMTUSDM | no via FRED; yes-attr if fetched from the IMF | Only PALLFNFINDEXM's tag was fetched; the rest share its source. IMF data terms allow redistribution with attribution. |
| Federal Reserve Bank of Chicago (Citation Required) | NFCI | no via FRED; Chicago Fed's own terms not checked | Third-party on FRED. |
| FRB St. Louis own (Citation Required) | T10Y2Y, T10Y3M, STLFSI4, USREC | yes-attr (subject to item (p)) | USREC encodes NBER dates. |
| Public domain (tag verified) | CPIAUCSL, PAYEMS, IR (BLS); HOUST, BOPGSTB (Census/BEA); DGS10, TDSP, DTWEXBGS, FEDFUNDS (Fed Board); DHHNGSP, DCOILBRENTEU (EIA); TSIFRGHT, RAILFRTCARLOADSD11 (BTS) | yes (cite source) | Best fetched from the agency. RAILFRTCARLOADSD11 notes say BTS calculated it from Association of American Railroads data, but it is tagged public domain. |
| Public domain presumed (tag not fetched; same agency as verified series) | IQ (BLS); INDPRO, IPG3344S, M2SL, TOTALSL, BUSLOANS, DRTSCILM, DGS2, DGS3MO (Fed Board); DCOILWTICO (EIA) | yes (unverified) | |

### B. data/slow/events.tsv

| kind | source | terms | redistributable | fetch |
|---|---|---|---|---|
| banking_crisis (124) | Laeven-Valencia 2026, IMF WP/26/94 Table A1, hand-transcribed | IMF terms (Content) | unclear | manual |
| banking_crisis (50) | ESRB European financial crises database (esrb.fcdb20220120) | ESRB copyright notice: free use with citation; modifications must be stated https://www.esrb.europa.eu/services/disclaimer/html/index.en.html | yes-attr | edition (dated file) |
| conflict_onset, war_onset | UCDP/PRIO ACD 26.1 | CC BY 4.0 https://ucdp.uu.se/downloads/ | yes-attr | edition (ucdp-prio-acd-261-csv.zip; old versions listed at /downloads/olddw.html) |
| coup | Cline Center Coup d'État Project 2.2.2 (Illinois Data Bank IDB-7095878) | not confirmed: the databank returns 403. A search snippet shows CC BY on the v2.0.0 and v2.2.0 pages, not on 2.2.2 | unclear | manual (the site refuses scripts, per fetch-slow.sh) |
| market_crash | OECD financial indicators share prices | OECD terms page 403 | unclear | latest |
| protest_surge, violence_surge | GDELT, bnm bins | GDELT open, with citation | yes-attr | daily raw files |

### C. data/fast/series.tsv

| variable | source | terms | redistributable |
|---|---|---|---|
| fast/fx | BIS WS_XRU | BIS statistics terms | yes-attr |
| fast/energy, fertiliser, food | WB Pink Sheet (CMO-Historical-Data-Monthly.xlsx) | the WB commodities page links to CC BY 4.0 ("Data Access and Licensing"); the catalogue entry could not be read (HTTP 429) | yes-attr (licence link only) |
| fast/spread | FRED IRLTLT01<ISO2>M156N (OECD, Citation Required) less GS10 | FRED third-party | no via FRED; OECD direct is unclear |
| fast/portcalls, chokepoints | IMF PortWatch (ArcGIS service, AIS from UN Global Platform) | no terms page found | unclear |

### D. data/derived/global-monthly.tsv

| variable | source | redistributable |
|---|---|---|
| global/usd_eer | BIS WS_EER | yes-attr |
| global/oil | FRED WTISPLC (FRB St. Louis, Citation Required) | yes-attr (subject to item (p)) |
| global/food | WB Pink Sheet | yes-attr |
| global/baa_spread | Moody's BAA (FRED), GS10 | no |
| global/vix | CBOE VIXCLS (FRED) | no |

### E. data/derived/lattice-annual.csv

| variable | source | terms | redistributable | fetch |
|---|---|---|---|---|
| bvx_* | Baron-Verner-Xiong replication kit, doi:10.7910/DVN/ECC9GE | CC0 1.0 (Dataverse API) | yes | edition |
| mv_unproductive | Müller-Verner, Zenodo 8347045 | "other-open", no licence text | unclear | edition |
| epwt_* | EPWT 7.0, Dataverse copy doi:10.7910/DVN/2OL4IW | CC0 1.0 on the copy; the EPWT asks for citation | yes (attribution requested) | edition |
| wid_* | WID.world bulk | none found | unclear | latest |
| gdd_* | IMF Global Debt Database (DataMapper API) | IMF data terms | yes-attr | latest |
| romer_distress | Romer & Romer AER 2017 / BPEA 2019 replication files | none stated (per bnm SOURCE.md; eml.berkeley.edu not fetched) | unclear | edition-named zips |

### F. political-annual.csv, political-long.csv, political-states.csv

| source | used for | terms | redistributable |
|---|---|---|---|
| V-Dem v16 | vdem_* (political-annual) | CC BY-SA 4.0 | yes-attr, SA |
| COW NMC 6.0 | nmc_* (political-annual) | COW: no distribution, no commercial use | no |
| Maddison MPD 2023 | mad_* (political-annual) | CC BY 4.0 (Dataverse API) | yes-attr |
| COW Intra-State Wars v5.1 | conflict/war onsets (political-long) | COW | no |
| Archigos 4.1 | coups (political-long) | none stated | unclear |
| Gleditsch-Ward iisystem.dat | states, code map | not read (TLS error) | unclear |

### G. econ-events.csv / econ-coverage.csv

| kind | sources | blocking terms |
|---|---|---|
| currency_crisis | WDI fx_per_usd, RR | (RR unclear) |
| inflation_crisis | WDI inflation | none |
| growth_collapse | WDI GDP per capita | none |
| sovereign_default | LV2018 (IMF), RR, GMD gmd_sovereign | GMD: no |
| fiscal_consolidation | GMD gov_bal/gov_exp | GMD: no |
| food_price_shock | FAOSTAT food CPI | none |

## 3. Blockers

| source | terms | reaches | can a host fetch it itself? |
|---|---|---|---|
| EM-DAT (via HDX) | CC BY-NC-ND 4.0 on HDX. EM-DAT licence (16 Nov 2026): no redistribution, no merging with other databases, nothing to for-profit entities; commercial use EUR 10,000/yr | series.tsv (3 climate/disaster vars); possibly preds.tsv | Yes, without registration, but **latest only**: the dated URL now redirects to the current file, so the 2026-10-14 edition cannot be refetched. The host's use must be non-commercial. |
| Global Macro Database | Research use only (academics, teachers, non-profits); no republishing; derived data and models need permission; companies need written permission | fiscal.csv, fiscal-series.tsv, econ-events.csv, econ-coverage.csv; possibly preds.tsv | Yes: GMD_2026_09.dta is an edition URL (HTTP 200). Only eligible users may use it. |
| JST Macrohistory R6 | CC BY-NC-SA 4.0; commercial providers may not integrate it | jst.csv, jst-credit-gap.csv | Yes, edition (JSTdatasetR6.dta). Non-commercial only. |
| Correlates of War (NMC 4.0/5.0/6.0/7.0, Intra-State Wars 5.1) | No distribution to third parties without written permission; no commercial use | cow-nmc vintages (3), political-annual, political-long | Yes, versioned files on correlatesofwar.org. Non-commercial only. |
| FRED third-party series (S&P 500, Case-Shiller, Nasdaq, Moody's AAA/BAA, CBOE VIX, Michigan sentiment, Freddie Mac mortgage rate, IMF commodity prices, Chicago Fed NFCI, OECD long rates) | FRED forbids redistributing third-party proprietary content. S&P and Nasdaq need pre-approval even for non-personal use. Moody's forbids storage and redistribution. FRED's item (p) also bars storing or caching any FRED content without consent. | series.tsv (24 series), global-monthly.tsv, fast/series.tsv | Yes, latest only (fredgraph.csv; no vintage). Use beyond personal use of S&P and Nasdaq series needs the owner's permission even for the host. The IMF prices and OECD yields can be fetched from the IMF and OECD directly. |
| SIPRI military expenditure (via WDI MS.MIL.*) | Reproducing more than 10% needs authorization; commercial use needs a licence | series.tsv (2 vars) | Yes, through the WDI API, latest only. |
| Laeven-Valencia (IMF WPs 2008-2018, WP/26/94) | IMF "Content" terms: no redistribution or derivatives without permission. Whether crisis tables count as "Data" is not stated. | lv2026.csv, events.tsv (banking), 4 LV vintages | Hard. imf.org returns 403 to scripts. Vintages exist as Wayback captures with recorded digests. LV2026 was transcribed by hand from page images, so it is not reproducible automatically. |
| OECD (CLI, financial indicators and share prices, house prices, MEI yields) | Not confirmed: the OECD terms pages return 403. bnm's notes say CC BY 4.0. | series.tsv (4), events.tsv (market_crash), lattice-quarterly.csv, fast/series.tsv | Yes, SDMX API, latest only. |
| Cline Center coups 2.2.2 | Not confirmed (databank 403) | events.tsv (coup) | Manual download only (the site refuses scripts). |
| Unlicensed academic files: Chinn-Ito (all rights reserved), Reinhart-Rogoff HBS, IRR, Archigos, Romer-Romer, WID, Müller-Verner, early Maddison and PWT 5.6-7.1, Gleditsch-Ward | No licence stated: citation requests only, or copyright notices | kaopen.csv, rr/onsets.csv, series.tsv (IRR, 8 vars), political-long/states, lattice-annual, 17 vintage tables | Yes for most: Wayback captures for old Maddison; edition-named files for RR, PWT and Romer; latest only for Chinn-Ito, IRR and WID. |
| JODI, OWID energy constituents (Energy Institute), PortWatch, GISTEMP | No data licence found, or the third-party terms could not be read | series.tsv, fast/series.tsv | Yes, latest only. |

Checked and **not** blockers:
- V-Dem: CC BY-SA, so derived tables must be share-alike.
- UCDP: CC BY 4.0.
- PWT 8.0+: CC BY 4.0.
- WDI: CC BY 4.0, except SIPRI.
- IMF data: redistribution with attribution; commercial reuse needs permission.
- BIS: free with citation.
- FAOSTAT: CC BY 4.0, with a no-commercial-promotion clause.
- OWID's own data: CC BY.
- NY Fed: free use; keep the notice and pass on the same terms.
- EPU: CC BY 4.0.
- GPR: CC BY.
- GDELT: open with citation.
- OpenAlex: CC0.
- BoC-BoE: free with attribution; third-party content excluded.
- ESRB: free with citation.
- CRU TS: ODbL, share-alike.
- ACLED: not used by any of the 69 inputs.

## 4. Things that disagree with bnm's own notes

- docs/MARKET-LAYER.md gives FRED daily feeds as "open". FRED tags SP500 and NASDAQCOM "Copyrighted: Pre-Approval Required". Its tags for BAA10Y, AAA10Y and VIXCLS say citation only, but the copyright notice in the BAA10Y and BAA notes forbids redistribution. FRED's full terms also bar storing or caching FRED content without consent.
- data/raw/slow/oecd-housing/SOURCE.md says OECD data are CC BY 4.0. The OECD page could not be read to confirm this.
- data/raw/fast-portwatch/SOURCE.txt says "free use with attribution". No PortWatch terms page was found.
- fetch-slow.sh's EM-DAT URL (emdat-country-profiles_2026_10_14.xlsx) now redirects to the 2026-12-02 file, so `fetch-slow.sh events` silently fetches a different edition.

## Checked again (7 December 2026)

Two findings were re-read on the publishers' own pages:
- **FRED** (https://fred.stlouisfed.org/legal/), prohibition (p): "Store, cache, or archive any portion of the FRED® Services or FRED® Content ... or incorporate any FRED® Content in any database, compilation, archive, cache, or other medium." It also prohibits use "in connection with the development or training of any software program or system or machine learning". Public-domain series are not exempt. Third-party series need the copyright holder's written permission for anything beyond non-commercial educational or personal use.
- **Global Macro Database** (https://www.globalmacrodata.com/license.html, Research Use Terms v1.1): free only for academic, teaching and non-profit non-commercial use. Without written permission, it may not go "whole, partial, or in derived form" into a monetized "product, platform, service, database, dashboard, API, model, index, benchmark, signal". A for-profit company may not use it, "even purely internally".

This is a record of what the terms say, not legal advice.

## Extension (8 December 2026): files outside the 69 inputs

Static trace of both closures (runtime: loading and stepping a world; retraining: the known run and refits), publisher terms quoted where fetched. Unfetched terms are unclear.


Scope: the files that docs/DEPENDENCY-CLOSURE.md found are read but are not among the 69 in `bnm.base/inputs`: data/slow/event-mix.tsv, data/runs/onsets-5/rows.tsv, and every file under resources/bnm/. Worktree bnm-lib at 8c2be8c. Data under /Users/yogthos/src/bayesian-news-model/data, which is not under git (`data/` is in .gitignore), so data provenance comes from file times, the builders, and docs/CALIBRATION.md. Statuses follow section 1's rules: unclear counts as not open.

Role:
- **runtime**: read when `bnm.world/build` builds the specs, so a host needs it to load or step a trained world. A load rebuilds the spec from its inputs (docs/LIBRARY.md:44-46).
- **retrain**: read only to rebuild an input. That means reproducing the known run r10-avail-clip (data/runs/r10-avail-clip/run.sh), or rebuilding one of the 69 tables.
- **neither**: no read by the base command or by the known run. Files under resources/ still ship in the library and any `jolt build` binary, so their licence matters anyway.

Runtime reach was traced statically. The ns-require closure of bnm.world (43 namespaces) was taken, then the call sites were checked. Nothing was run. resources/bnm/* at fdee2f6, the commit the known run was made at, is byte-identical to 8c2be8c for all 14 files (checked with `git show fdee2f6:... | cmp`).

| # | path | what it is | upstream source(s) and evidence | role | licence / terms (URL, quoted) | status | fetch | notes |
|---|---|---|---|---|---|---|---|---|
| X1 | data/slow/event-mix.tsv | Count of GDELT events per country, quarter and type-mode, e.g. `ABW 7919 support-did 2` | scripts/event-mix.sh reads data/norm/gdelt/*.tsv. Those files come from tools/bnm/ingest.clj (`bnm.ingest gdelt`), which reads data/raw/gdelt/*.zip, the GDELT 1.0 event files from https://data.gdeltproject.org/events/ (scripts/fetch-data.sh:38-41). Places are resolved through resources/bnm/countries.edn and provinces.edn (ingest.clj:35-41, 62; geo.clj:29-32). Event types come from bnm.ontology/cameo-root->type, a 20-entry map in code. | retrain. The known run passes `--groups mix` (on:162, on:913), and `load-groups` defaults to "mix" even without `--groups`, so every bnm.onsets run opens the file. It feeds only the +mix models, which the world drops (lb:1078). Not read by the world path: kinds, lb and lp call only `on/read-event-sets` and `on/read-coverage`. | GDELT https://www.gdeltproject.org/about.html: "all datasets released by the GDELT Project are available for unlimited and unrestricted use for any academic, commercial, or governmental use of any kind without fee"; "You may redistribute, rehost, republish, and mirror any of the GDELT datasets in any form. However, any use or redistribution of the data must include a citation to the GDELT Project and a link to this website (https://www.gdeltproject.org/)". Place codes go through countries.edn and provinces.edn (X5, X8). | yes-attr | GDELT daily files are stable per day. This table is a snapshot: written 18 Oct 2026 from norm files ingested by 15 Oct; last quarter 8107. No hash or manifest recorded. The 3 Dec 2026 refresh added GDELT days to data/norm/gdelt but did not rebuild this file. | Needs a citation of the GDELT Project and a link. To reproduce the known run byte for byte, this October file has to be archived or its exact raw-file set recorded. A fresh build gives different bytes. |
| X2 | data/runs/onsets-5/rows.tsv | The feature rows of bnm.onsets: a header with labels for 15 domains × 4 features, then 42,224 rows of (unit, quarter, x…). These are the slow layer's per-country inputs at each quarter end from 1985. | Written by `write-rows` (on:285-289) from `record-rows` (on:300-316). That steps `bnm.slow` over data/slow/series.tsv (years 1950-2027, `--to 2027`) and data/slow/variables.tsv with `st/default-globals` (slow_train:17-23), when bnm.onsets runs without `--rows` (on:888-894). Run: docs/CALIBRATION.md "Data refresh of 3 December 2026" step 2, "bnm.onsets `--name onsets-5 --to 2027`, the six known kinds, `--models history`". Built 18:10-18:42 that day; series.tsv's mtime is 18:06 the same day. The require closures of bnm.slow and bnm.slow-train hold no resource reads. | retrain only. The known run reads it through `--rows onsets-5` (on:889). It is the row universe and the onset labels' quarter grid. The world reads preds.tsv, not this file. | Derived from series.tsv (IL 1 #68, "no"). FRED https://fred.stlouisfed.org/legal/: "Redistribute any third party's proprietary content, including any graphs, maps, images, logos, data, or datasets"; item (p): "Store, cache, or archive any portion of the FRED® Services or FRED® Content ... incorporate any FRED® Content in any database, compilation, archive, cache, or other medium". The other blockers in series.tsv carry over: EM-DAT NC-ND and SIPRI (IL A, IL 3). | no | rebuildable from series.tsv and variables.tsv with the onsets-5 command. Since series.tsv is mostly latest-only, a refetch gives different rows. | Every variable in series.tsv reaches the rows through the slow layer's domain features, not only the named inputs, so every "no" source in series.tsv reaches this file. |
| X3 | resources/bnm/backcast-sources.edn | A map from variables.tsv source prefix to the releases.tsv source id (V-Dem, GDELT, WGI, GPR, EPU, OpenAlex) | bnm's own. Commits af89f8e and ff3eaea, 29 Nov 2026 (bnm-7yg.8.3.6). | neither. Read only by `nm/backcast-before` (named.clj:250-261) under `--backcast exclude`. The base command (base.clj:165-181) does not pass `--backcast`, so the default `:allow` holds (wr:478-486). | bnm's own, no third-party content | yes | n/a | |
| X4 | resources/bnm/lags.edn | Three publication-lag constants (faostat-cp 9, wdi 9, wdi-tertiary 21) | bnm's own. Commit abadcf1, 29 Nov 2026. | neither. Read only by test/bnm/lags_test.clj:10. scripts/slow-normalize.py keeps its own copies of the values, which are what shaped series.tsv. | bnm's own | yes | n/a | |
| X5 | resources/bnm/countries.edn | The country registry: ISO2/ISO3/FIPS codes, names, M49 region and subregion per country, plus bnm's code-aliases, CAMEO region codes and name aliases | Header: ";; Generated by bnm.gen-countries from GeoNames and UN M49." tools/bnm/gen_countries.clj:84-116 reads data/ref/countryInfo.txt (GeoNames) and data/ref/m49.csv. m49.csv is byte-identical to lukes/ISO-3166-Countries-with-Regional-Codes `all/all.csv` on master (both sha256 347bba35…0d6d, fetched today). That repo merges Wikipedia's ISO 3166-1 article with UN M49 (its README). code-aliases, cameo-regions, name-aliases and m49-patches are hand-written in gen_countries.clj:32-82. First commit 58beb02, 15 Oct 2026. | runtime: `geo/parents` builds the unit→subregion→region maps and filters catalogue units (lp:349-350, lp:494; lb:1102-1103, lb:1275; kt:189; nm:856-992). Also retrain: on:143-152 and 401-402, and bnm.ingest for X1. | GeoNames https://www.geonames.org/about.html: "The GeoNames geographical database is available for download free of charge under a creative commons attribution license." https://download.geonames.org/export/dump/readme.txt: "This work is licensed under a Creative Commons Attribution 4.0 License". lukes repo LICENSE.md (https://github.com/lukes/ISO-3166-Countries-with-Regional-Codes): "This work is licensed under a Creative Commons Attribution-ShareAlike 4.0 International License." The UN M49 page (https://unstats.un.org/unsd/methodology/m49/) states no terms. The UN terms page (https://www.un.org/en/about-us/terms-of-use) returned 403. | yes-attr, SA | GeoNames dumps and the lukes master branch are both latest. No SOURCE file records the fetch (data/ref has none). The generated .edn is committed, so git pins this edition. | Attribute GeoNames (CC BY 4.0) and the lukes compilation. The region columns come from a CC BY-SA 4.0 file, so share-alike applies to them. The UN's own terms for M49 could not be read. The SA status rests on the compiler's licence, as IL does for WDI's third-party indicators. |
| X6 | resources/bnm/episodes/episodes.csv | The episode library: 4,704 catalogue rows marking buffer breaks | scripts/episodes.py (header lines 1-60). Inputs and hashes are in manifest.csv. By catalogue: rr 1,631 rows (Reinhart-Rogoff global_crisis_data.xlsx, HBS); rule:econ-events 1,080 (econ-events.csv, including 378 sovereign_default rows); lv2018 539 (IMF WP/18/206); rule:imf-gra 525 (IMF Fund accounts FA.csv.gz); rule:slow-normalize 374 (events.tsv market_crash, OECD share prices); rule:investment-bust 248 (IMF ICSD 231, BEA NIPA 17); lv2026 164; rule:pinksheet-spike 92 (WB Pink Sheet); esrb 50. Coverage also uses iisystem.dat (Gleditsch-Ward) and jst.csv. Commits 353faba and 9de7195, 11 Nov 2026. | neither. Read only by bnm.episodes (src/bnm/episodes.clj:26, 59), which tools/bnm/hazard_data.clj:150 uses. It is outside the bnm.world closure and outside bnm.onsets. | GMD https://www.globalmacrodata.com/license.html: "Do not re-host or redistribute it."; "Do not build any part of it, even in derived form, into a product, service, model, index, or paid report."; "In case you want to distribute data (in whole or in part or derived form) building on the GMD, contact us first." The 378 econ-events sovereign_default rows use GMD gmd_sovereign (IL 1 #2, IL G). Also: RR none stated, LV IMF Content terms, OECD share prices unconfirmed (IL 1 #21, #19, #26-29, IL B). | no | manual rebuild (`python -I scripts/episodes.py`) from inputs pinned by hash in manifest.csv. Several inputs are latest-only. | It ships in resources/, so the library redistributes GMD-derived rows. That is the plainest breach of GMD's terms among these files. Removing the econ-events sovereign rows would leave RR and LV as "unclear". |
| X7a | resources/bnm/episodes/families.csv | Episode and row counts by family and catalogue (41 lines) | scripts/episodes.py, aggregated from X6 | neither | bnm's own counts over X6 | unclear | as X6 | Counts only. Whether counts are GMD data "in derived form" is a legal question this audit does not settle. |
| X7b | resources/bnm/episodes/hindcasts.csv | 8 named hindcast windows and the episode ids that match them | scripts/episodes.py. The windows come from docs/PLAN.md, the ids from X6 (rr, lv2018, lv2026, econ-events, imf-gra, pinksheet). | neither | ids taken from RR (none stated) and LV (IMF Content) | unclear | as X6 | |
| X7c | resources/bnm/episodes/manifest.csv | sha256 of each episodes.py input | bnm metadata | neither | bnm's own | yes | n/a | Lists inputs outside the 69; see the list below. |
| X7d | resources/bnm/episodes/mechanisms.csv | 8 free-text notes on the mechanisms of particular crises | Written for bnm. Sources: docs/PLAN.md literature notes; rows 1-2 marked "(searched 10 November 2026; from search summaries)"; Radelet and Sachs (1998); the Nukul Commission report; docs/INVARIANTS.md | neither | The wording is bnm's, or of unknown origin for the rows taken "from search summaries". No third-party licence applies to facts. | unclear | n/a | Rows 1-2 may be close copies of search-engine snippets, and that cannot be checked. Rewriting them in bnm's own words would make the file "yes". |
| X7e | resources/bnm/episodes/rules.csv | bnm's (catalogue, kind) → family, buffers, flows, loss-holder rules, with notes describing each catalogue's definition | bnm's own (scripts/episodes.py header: "written before anything was fitted") | neither | bnm's own; the notes paraphrase the catalogues' published definitions | yes | n/a | |
| X8 | resources/bnm/provinces.edn | First-level subdivisions: names per ISO3 and admin1 code (`:names`), and ASCII spellings → code (`:keys`), 104,080 lines | Header: ";; Generated by bnm.gen-countries from GeoNames admin1 codes." Built from data/ref/admin1CodesASCII.txt and admin1-names.tsv, a cut of the ADM1 rows of allCountries.zip (gen_countries.clj:118-152). Commit 56fdf4b, 15 Oct 2026. | retrain only. `province-registry` is read by geo/province-name, resolve-province and resolve-adm1 (geo.clj:130-205). Their callers are bnm.ingest (GDELT normalisation upstream of X1 and of the GDELT bins in series.tsv and events.tsv), bnm.core, bnm.structure and tools/bnm/cell_assets.clj, none of them in the bnm.world closure. | GeoNames CC BY 4.0, as quoted at X5. The GeoNames about page also notes: "Contains public sector information licensed under the Open Government Licence v1.0" (for the Ordnance Survey gazetteer). | yes-attr | GeoNames dumps are latest. The committed .edn pins this edition. | Attribute GeoNames. Some GB names may carry OGL v1.0 attribution as well. |
| X9 | resources/bnm/ragged.edn | The download month and cap for BIS and FAOSTAT, so each unit is dated at its own ragged-edge lag | bnm's own metadata (cites data/raw/slow/bis/SOURCE.txt and data/raw/slow/faostat). Commit af31ed8, 29 Nov 2026. | runtime: every `nm/load-series` call (named.clj:303-307; read-ragged at :197). Also retrain, since bnm.onsets calls nm/load-series (on:896). | bnm's own | yes | n/a | |
| X10 | resources/bnm/recipe-priors.edn | Priors (mean, range, floor) on 42 recipe coefficients, with a `:literature` table of 17 citations (IEA, World Bank, Watari, Worrell, Fruehan, Pavel, ITRPV, IPCC 2006, Cassman, Lassaletta, Heffer, Cordell, Smil, Xu, USGS, ...) | bnm's own priors. Single published numbers are taken from the cited works. Commits 9040fd1, 8df4633 and 8cca887, 22 Oct 2026. | neither. Read by bnm.recipes (recipes.clj:73) and bnm.rare-earths (:283), which are outside the bnm.world closure and bnm.onsets. | bnm's own. It cites individual values and copies no dataset or table wholesale. | yes | n/a | The publishers' terms were not fetched, because no table is reproduced. If a whole table from one source was transcribed, that source's terms would apply. Spot checks found only single values with citations. |
| X11 | resources/bnm/releases.tsv | Release calendar: 66 rows of (source, release, published month, last data year, ...) for Maddison, NMC, PWT, FAOSTAT CP, IRR, V-Dem, JST, WID, BVX, MV, GDD, Romer, GMD, EPWT, GDELT, WGI, GPR, EPU, OpenAlex, LV, RR, ESRB | bnm's own compilation of release dates. Each row's note cites the evidence: publisher pages, ALFRED source 94, Wayback captures, title pages, news releases. Commits 63ff588 and 93ef2f0 (12 Nov), 6c4d441 (28 Nov). | runtime: `kn/read-first-public` and `rel/first-release` in nm/availability-rules (named.clj:227-248); lb:374, lb:798, lb:840; pg:93, pg:128; ee:123. Also retrain through nm/load-series in bnm.onsets. The `units` column is empty in every row, so resources/bnm/coverage/ (known.clj:23) is never read; that directory does not exist. | bnm's own. Release dates are facts, and no third-party data is copied. | yes | n/a | |
| X12 | resources/bnm/wdi-editions.tsv | For each WDI data year 1950-2025, the month of the first archived edition holding that year for at least 100 countries | scripts/wdi-first-published.py:1-22, from the WDI Database Archives (DataBank source 57; data/raw/wdi-archives/versions.json and the archived NY.GDP.PCAP.KD.ZG and SP.POP.GROW values). Commit ea3c3b1, 29 Nov 2026. | runtime: lp:203, wr:535, nm:227 (WDI availability dating). Also retrain through nm/load-series. | World Bank https://datacatalog.worldbank.org/public-licenses: CC BY 4.0 "allows users to copy, modify and distribute data in any format for any purpose, including commercial use. Users are only obligated to give appropriate credit (attribution) and indicate if they have made any changes". IL 1 #62-64 found CC BY 4.0 for these codes. | yes-attr | edition (per-edition archive API) | Holds edition dates only, derived from CC BY data. Attribution is the conservative reading. |

Counts: 16 files (8 top-level resources/bnm files, 6 under episodes/, plus X1 and X2).

| category | files |
|---|---|
| yes | 7 (X3, X4, X7c, X7e, X9, X10, X11) |
| yes-attr | 4 (X1, X5 SA, X8, X12) |
| no | 2 (X2, X6) |
| unclear | 3 (X7a, X7b, X7d) |

By role:
- **runtime** (a host needs these to load or step a world): countries.edn (yes-attr, SA), ragged.edn (yes), releases.tsv (yes), wdi-editions.tsv (yes-attr). None of the runtime resources is "no" or "unclear".
- **retrain only**: event-mix.tsv (yes-attr), onsets-5/rows.tsv (no), provinces.edn (yes-attr). Through bnm.onsets, the four runtime resources above are also read at retraining.
- **neither, but shipped in resources/**: backcast-sources.edn, lags.edn, recipe-priors.edn, and the 6 episodes/ files. episodes.csv is "no" (GMD-derived rows), and three other episodes/ files are "unclear".

### Further transitive inputs found outside the 69 (not audited above, unless noted)

- GDELT raw and normalised files, upstream of X1:
  - data/raw/gdelt/*.zip (5,084 files);
  - data/norm/gdelt/*.tsv (5,091, of which 7 are `unknown-*.tsv` code tallies that event-mix.sh's `find -name '*.tsv'` also picks up; their dates fail the 8-character check, so they add no rows).
  - The same raw files feed the GDELT bins inside series.tsv and events.tsv. Status: GDELT yes-attr.
- data/ref/ (GeoNames and M49), upstream of X5 and X8:
  - countryInfo.txt, admin1CodesASCII.txt, allCountries.zip and admin1-names.tsv (GeoNames, CC BY 4.0);
  - m49.csv (lukes CC BY-SA 4.0).
  - No SOURCE.txt records when these were fetched or from which URL; the file times are 15 Oct 2026.
  - countryInfo.txt is also read by scripts/onset-history.py, which builds data/derived/onset-history.tsv (one of the 69, IL 1 #9). IL did not list GeoNames among that table's sources.
- Inputs of episodes.csv (X6), per manifest.csv, that are not among the 69:
  - data/derived/lv2018.csv (IMF WP/18/206; IL treats the LV vintages as unclear);
  - data/raw/slow/rr/global_crisis_data.xlsx (RR, unclear);
  - data/raw/slow/esrb/crises.xlsx (ESRB, yes-attr per IL B);
  - data/raw/slow/ucdp/iisystem.dat (Gleditsch-Ward, unclear);
  - data/raw/buffers/imf-fa/FA.csv.gz and data/raw/econ/imf-sdmx-holdings-reserves/ICSD.csv.gz (IMF data terms; IL lists these as yes-attr);
  - data/raw/buffers/bea-nipa/NipaDataA.txt (BEA; terms not fetched);
  - data/raw/buffers/eia-bulk/NG.zip, data/raw/buffers/eurostat-energy-stocks/nrg_stk_gasm.tsv.gz, data/raw/material/usda-psd/psd_grains_pulses_csv.zip, data/raw/buffers/wdi-external/*.zip, data/raw/slow/worldbank/FS.AST.PRVT.GD.ZS.json, data/raw/slow/bis/WS_DSR.zip and WS_TC.zip, data/raw/slow/jodi/oil_primary.zip, data/raw/market/pinksheet/pinksheet-monthly.csv. These are panel coverage only (data/derived/episodes/panel.csv, not shipped), except the Pink Sheet, which dates the 92 spike episodes. EIA, Eurostat and USDA terms were not fetched.
- Code tables that act as data:
  - bnm.ontology/cameo-root->type (src/bnm/ontology.clj:45-49) maps CAMEO root codes to bnm types. CAMEO is the event coding scheme GDELT publishes in. This is a 20-entry mapping written in bnm's code, with no dataset copied.
  - gen_countries.clj's hand-written alias tables are bnm's own.
- Read only on paths the base and the known run do not take: data/slow/event-dyads.tsv, data/raw/slow/unga/AgreementScores.csv and COW-country-codes.csv (on:115, on:163-165; the ties groups), and data/raw/fao-fpi/food_price_indices_data.csv (named.clj:403; the streamlined `--leading-food2`). Not audited.
- Not verifiable: the known run was made in /Users/yogthos/src/bnm-leakfix at fdee2f6, and that worktree no longer exists. resources/bnm at fdee2f6 is byte-identical to 8c2be8c. Its tools/bnm/onsets.clj and named.clj read the same data paths as above (checked with `git show fdee2f6:...`).

This is a record of what the terms say, not legal advice.

## Known exposure (recorded 8 December 2026)

The repository is public and holds restricted-derived files. The user chose to leave them as they are for now. Remediation is the owner's decision; none was taken. Making the repository private would not cure this: it doesn't resolve prior terms or grant future rights, and a history rewrite can't recall forks or caches.

- `resources/bnm/episodes/episodes.csv`: 378 sovereign_default rows derived from GMD via econ-events (GMD forbids redistribution "even in derived form"), plus Reinhart-Rogoff and Laeven-Valencia rows (unclear). It is read by nothing on the world path, but `:jolt/build {:embed ["resources"]}` embeds it in built binaries. `episodes/families.csv` and `hindcasts.csv` carry ids from the same rows (unclear).
- `registered/ledger/*/forecasts.tsv` (and `registered/ledger-ports`): published forecasts of models trained on restricted inputs (GMD and others).
- **Where they are:** in history from the commits listed below; in tags v0.1.0 and v0.1.1 (episodes.csv, and 6 ledger forecast files). No release has assets.

From now on: no new restricted-derived artifact is committed or published.
- Commits touching episodes.csv: 353faba, 9de7195 (11 Nov 2026). Commits touching registered/ledger: ff63b45, 2c0d2af, da495a6 (11 Nov), cd15396 (18 Nov), 9514c72 (27 Nov), 6f97f85 (30 Nov), 8daf6d7 (2 Dec).

## Correction, 8 December 2026: IMF data needs permission for commercial use

The IMF's copyright page (https://www.imf.org/en/About/copyright-and-terms, read 8 December 2026) says, under "Special Terms for Statistical Data": "For any potential commercial reuse of IMF Data, email copyright@imf.org to request permission." The 2019 and May 2024 wording, which allowed users to "sell" Data "including for commercial purposes", was gone by November 2024 (Wayback captures, docs/open/fiscal-candidates.md section 1). The page also prohibits "bulk download of information by automated technology without explicit permission".

Under this audit's standard (commercial use verifiably permitted), IMF Data is **no** without permission, not yes-attr. Row 90 already quoted the permission requirement and still marked it yes-attr; that was an error. The rows that change:

- IMF PCTOT via DBnomics (row 90): yes-attr → **no**.
- IMF Primary Commodity Prices (row 113): yes-attr → **no**.
- IMF Global Debt Database, gdd_* (row 157): yes-attr → **no**.
- IMF FA and ICSD holdings and reserves (line 295): yes-attr → **no**.
- World Bank indicators whose metadata names IMF as the source (row 13, PA.NUS.FCRF and FP.CPI.TOTL.ZG from IFS; and every other WDI code sourced from IMF IFS, BOP or GFS) are **unclear (upstream conflict)**. The World Bank labels them CC BY 4.0, but this audit's rule is that an upstream's terms carry through a compilation. A sweep of every WDI code the closures read, by its stated source, is the next audit step.

## WDI codes by upstream source, 8 December 2026

The 51 WDI codes in series.tsv, by stated source organisation, are listed in docs/open/wdi-sources.md. World Bank metadata labels 49 of them CC BY 4.0. The World Bank's dataset terms add that third-party indicators "may not be redistributed or reused without the consent of the original data provider". Under this audit's carry-through rule, row A's "World Bank WDI (47) yes-attr" splits as follows:

- **yes-attr (18):**
  - 13 World Bank's own estimates and compilations (IDS, Changing Wealth of Nations, PIP, ESMAP, national accounts);
  - 3 FAO;
  - 2 UIS, which are CC BY-SA 4.0, so share-alike applies to adapted material.
- **unclear, upstream conflict (16):**
  - 10 IMF: FP.CPI.TOTL.ZG, PA.NUS.FCRF, FI.RES.TOTL.MO, FM.LBL.BMNY.GD.ZS, FS.AST.PRVT.GD.ZS, BN.CAB.XOKA.GD.ZS, BX.KLT.DINV.WD.GD.ZS, BX.TRF.PWKR.DT.GD.ZS, GC.DOD.TOTL.GD.ZS, GC.TAX.TOTL.GD.ZS;
  - 6 UN Comtrade: the TX/TM trade shares. Its licence agreement prohibits redistribution, publication or commercial exploitation without prior written UN permission.
- **pending, upstream terms unread (13):** IEA 3, UN DESA 4, ITU 2, ILO 2, WIPO 2, UN IGME 1 and NCSES/Scopus 1. These are counted as not open until read. The sites refuse automated fetches.
- **no (2):** SIPRI, unchanged.
