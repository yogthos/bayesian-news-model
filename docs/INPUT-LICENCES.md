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
