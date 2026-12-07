# WDI codes in the closures, by stated source

The 51 World Bank WDI codes in data/slow/variables.tsv (series.tsv, read by both closures), checked on 8 December 2026 against the World Bank API:

- source organisation: `api.worldbank.org/v2/indicator/<code>` (`sourceOrganization`);
- licence label: `api.worldbank.org/v2/sources/2/series/<code>/metadata` (`License_Type`).

The World Bank labels 49 codes CC BY 4.0 and 2 "SIPRI terms and conditions".

Its dataset terms (https://www.worldbank.org/ext/en/legal/terms-conditions/datasets) say: "Some datasets and indicators are provided by third parties, and may not be redistributed or reused without the consent of the original data provider". This audit's rule is that an upstream's terms carry through a compilation. So a code is open only if its upstream is open as well.

Status values:
- **unclear**: the upstream's fetched terms conflict with the CC BY label.
- **pending**: the upstream's terms could not be fetched (HTTP 403 or a client-rendered page). Unread terms count as not open until they are read.

| code | status | upstream |
|---|---|---|
| MS.MIL.XPND.CD | no | SIPRI (WB label: SIPRI terms) |
| MS.MIL.XPND.GD.ZS | no | SIPRI (WB label: SIPRI terms) |
| EG.FEC.RNEW.ZS | pending | IEA |
| EG.IMP.CONS.ZS | pending | IEA |
| EG.USE.PCAP.KG.OE | pending | IEA |
| SL.UEM.1524.ZS | pending | ILO |
| SL.UEM.TOTL.ZS | pending | ILO |
| IT.CEL.SETS.P2 | pending | ITU |
| IT.NET.USER.ZS | pending | ITU |
| IP.JRN.ARTC.SC | pending | NCSES (Scopus counts) |
| SP.POP.1564.TO.ZS | pending | UN DESA Population Division |
| SP.POP.GROW | pending | UN DESA Population Division |
| SP.POP.TOTL | pending | UN DESA Population Division |
| SP.URB.TOTL.IN.ZS | pending | UN DESA Population Division |
| SP.DYN.IMRT.IN | pending | UN IGME |
| IP.PAT.NRES | pending | WIPO |
| IP.PAT.RESD | pending | WIPO |
| BN.CAB.XOKA.GD.ZS | unclear | IMF upstream |
| BX.KLT.DINV.WD.GD.ZS | unclear | IMF upstream |
| BX.TRF.PWKR.DT.GD.ZS | unclear | IMF upstream |
| FI.RES.TOTL.MO | unclear | IMF upstream |
| FM.LBL.BMNY.GD.ZS | unclear | IMF upstream |
| FP.CPI.TOTL.ZG | unclear | IMF upstream |
| FS.AST.PRVT.GD.ZS | unclear | IMF upstream |
| GC.DOD.TOTL.GD.ZS | unclear | IMF upstream |
| GC.TAX.TOTL.GD.ZS | unclear | IMF upstream |
| PA.NUS.FCRF | unclear | IMF upstream |
| TM.VAL.FOOD.ZS.UN | unclear | UN Comtrade upstream |
| TM.VAL.FUEL.ZS.UN | unclear | UN Comtrade upstream |
| TX.VAL.FOOD.ZS.UN | unclear | UN Comtrade upstream |
| TX.VAL.FUEL.ZS.UN | unclear | UN Comtrade upstream |
| TX.VAL.MMTL.ZS.UN | unclear | UN Comtrade upstream |
| TX.VAL.TECH.MF.ZS | unclear | UN Comtrade upstream |
| AG.PRD.FOOD.XD | yes-attr | FAO, CC BY 4.0 |
| AG.YLD.CREL.KG | yes-attr | FAO, CC BY 4.0 |
| SN.ITK.DEFC.ZS | yes-attr | FAO, CC BY 4.0 |
| DT.DOD.DECT.GN.ZS | yes-attr | World Bank (own estimates, IDS, CWON, PIP, ESMAP, national accounts) |
| EG.ELC.ACCS.ZS | yes-attr | World Bank (own estimates, IDS, CWON, PIP, ESMAP, national accounts) |
| NE.TRD.GNFS.ZS | yes-attr | World Bank (own estimates, IDS, CWON, PIP, ESMAP, national accounts) |
| NV.AGR.TOTL.ZS | yes-attr | World Bank (own estimates, IDS, CWON, PIP, ESMAP, national accounts) |
| NV.IND.MANF.ZS | yes-attr | World Bank (own estimates, IDS, CWON, PIP, ESMAP, national accounts) |
| NV.SRV.TOTL.ZS | yes-attr | World Bank (own estimates, IDS, CWON, PIP, ESMAP, national accounts) |
| NY.GDP.MINR.RT.ZS | yes-attr | World Bank (own estimates, IDS, CWON, PIP, ESMAP, national accounts) |
| NY.GDP.MKTP.CD | yes-attr | World Bank (own estimates, IDS, CWON, PIP, ESMAP, national accounts) |
| NY.GDP.MKTP.KD.ZG | yes-attr | World Bank (own estimates, IDS, CWON, PIP, ESMAP, national accounts) |
| NY.GDP.PCAP.KD | yes-attr | World Bank (own estimates, IDS, CWON, PIP, ESMAP, national accounts) |
| NY.GDP.PETR.RT.ZS | yes-attr | World Bank (own estimates, IDS, CWON, PIP, ESMAP, national accounts) |
| NY.GDP.TOTL.RT.ZS | yes-attr | World Bank (own estimates, IDS, CWON, PIP, ESMAP, national accounts) |
| SI.POV.GINI | yes-attr | World Bank (own estimates, IDS, CWON, PIP, ESMAP, national accounts) |
| GB.XPD.RSDV.GD.ZS | yes-attr-sa | UIS, CC BY-SA 4.0 |
| SE.TER.ENRR | yes-attr-sa | UIS, CC BY-SA 4.0 |

Upstream terms read:
- **IMF**: "For any potential commercial reuse of IMF Data, email copyright@imf.org to request permission" (see INPUT-LICENCES, correction of 8 December 2026).
- **UN Comtrade** (https://comtrade.un.org/en/license-agreement, section 5): "any copying, automated browsing or downloading, redistribution, publication, or commercial exploitation of any material contained on or otherwise made available to you on United Nations COMTRADE is strictly prohibited without the prior written permission of the United Nations."
- **UIS** (https://databrowser.uis.unesco.org/terms-and-conditions): "licensed under the Creative Commons Attribution-ShareAlike 4.0 International license". Attribution format: "Source: (If appropriate "Adapted from") UNESCO Institute for Statistics (UIS), complete URL, date of extraction."
- **FAO**: CC BY 4.0 (INPUT-LICENCES row A, FAOSTAT).

Not read:
- IEA, ITU, ILO, UN DESA (population.un.org; the un.org terms page returns 403), UN IGME and WIPO.
- Elsevier's terms for the Scopus counts behind NCSES. NCSES's own permissions page frees only its own material: "use externally-produced material ... only with permission of the copyright holder".

Consequence: UN DESA population (SP.POP.TOTL, SP.POP.GROW, SP.POP.1564.TO.ZS, SP.URB.TOTL.IN.ZS) is also the population and urbanisation replacement chosen for NMC (OPEN-BASELINE, conflict candidates). That choice stands on reading UN DESA's terms.
