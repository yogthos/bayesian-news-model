(ns bnm.ledger
  "The forward ledger (docs/PLAN.md 0.1; the registration in
  docs/PHASE-CHANGES.md, 11 November 2026, and its amendment L1). Each
  quarter the frozen base (the world without relations; the base of record
  is t80-base, the fifth note to L1 of 14 November 2026) issues every kind, place and window at the quarter's
  last month, from the data on disk at the issue date, to
  registered/ledger/<issue>/, with its hashes; nothing is refit between
  issue and outcome, and an issue is never edited. Later, when a window's
  outcomes are published, the issue is scored once.

    jolt -A:tools -M -m bnm.ledger issue --issue 2027-Q1 [--date 2027-02-15]
    jolt -A:tools -M -m bnm.ledger score --issue 2026-Q4-r1 --scale year [--kinds a,b]
    jolt -A:tools -M -m bnm.ledger claim [--scale year]
    jolt -A:tools -M -m bnm.ledger size-check [--run t49-world-norel]
    jolt -A:tools -M -m bnm.ledger port --issue 2026-Q4-r4   (after a jolt or dependency upgrade)
    jolt -A:tools -M -m bnm.ledger port --base true

  An issue is a quarter, YYYY-Qn, or a corrected issue of one, YYYY-Qn-rN.

  issue refuses a date outside the quarter's last two months, and unless
  the code (`code-paths`) is committed and clean. It then reruns the
  previous issue (`previous-issue`) on that issue's own archived inputs
  (data/ledger-inputs/<previous>/, each with the SHA-256 in its manifest)
  and refuses unless the run gives that issue's forecasts.tsv byte for
  byte: a code change that moves the previous issue cannot issue. Then it
  runs the base's command (`command`) on the data on disk, recording every
  file read; refuses if the run reads one not in `inputs` or one changes
  during the run; when the inputs are byte for byte the base of record's
  (`base-inputs`), refuses unless the run reproduces the base on every row
  it has (origins to `base-end`). It archives the inputs read-only to
  data/ledger-inputs/<issue>/ and writes forecasts.tsv (every row at each
  scale's latest origin, the benchmarks frozen beside it), manifest.edn
  (with the inputs that changed since the previous issue) and README.md,
  and prints the hashes to register in `issued`.

  score refuses an issue not in `issued` or whose files' SHA-256s are not
  the registered ones; refuses a kind the issue does not hold; refuses a
  kind and scale already scored (registered in `scored`, on disk, or ever
  committed); refuses a window whose outcomes are not published
  (`published?`); scores the issue's country rows that are at risk and
  covered (bnm.lattice-banking/onset-in?, as the base is scored, on the
  catalogues of the issue's own command, `issue-catalogues`): Brier
  and log loss and skill against the frozen benchmarks, and the watch-list
  measure (top-10 recall on hard onsets, bnm.watchlist) for the base,
  persistence, climatology and the last 12 months. Writes
  scores/<scale>/<kind>.edn with the scored rows and, when every kind of
  the scale is scored, scores/<scale>/pooled.txt.

  claim pools the registered year-node scores of the primary issues
  (`claim`, amendment L1): Brier and log skill against rate, persistence
  and last12 with a country-cluster bootstrap interval, claimed only from
  three issues on; reported issues are printed beside, with no verdict.
  size-check runs the interval's size check on development data."
  (:require [bnm.benchmarks :as bm]
            [bnm.kinds :as kinds]
            [bnm.lattice-banking :as lb]
            [bnm.sfc-rates-confirm :as sfc]
            [bnm.watchlist :as wl]
            [bnm.world-run :as wr]
            [clojure.java.io :as io]
            [clojure.java.shell :as sh]
            [clojure.pprint]
            [clojure.string :as str]))

(def base "t192-rerank")
(def base-end "The base of record's last origin, December 2025." (+ (* 12 2025) 11))
(def ledger-dir "registered/ledger/")
(def inputs-root "Where each issue's inputs are archived, read-only." "data/ledger-inputs/")

(def inputs
  "Every file the base reads: t192-rerank's, the same 69 with the same
  hashes, recorded at a1bfd89 (4 December 2026, the thirty-sixth note to
  L1). t191-split's, the same 69 with the same
  hashes as t189-fp's, recorded at e4fb047 (4 December 2026, the
  thirty-fifth note to L1). t189-fp's, recorded by reproducing it byte
  for byte at 2a95be9 (4 December 2026, the thirty-fourth note to L1): t186-clip's
  67 and the two WDI archive tables banking's recession flag reads first
  prints from. t186-clip's were recorded at ea89bbd (3 December 2026, the
  thirty-third note), the list below with r10-avail-clip for r10-avail. First recorded by running t182-rel's command on
  this code through bnm.ledger/recording (30 November 2026, the
  twenty-eighth note to L1): the tables of earlier bases, the editions
  every input is read through (data/raw/vintages: Maddison, NMC, V-Dem,
  PWT, Laeven-Valencia, the WDI's first publications), LV2026 and the
  onsets run r10-avail. Publication lags, release dates and ragged edges
  are code (resources/bnm)."
  ["data/derived/econ-coverage.csv" "data/derived/econ-events.csv"
   "data/derived/fiscal-series.tsv" "data/derived/fiscal.csv"
   "data/derived/global-monthly.tsv" "data/derived/jst-credit-gap.csv"
   "data/derived/lattice-annual.csv" "data/derived/lattice-quarterly.csv"
   "data/derived/onset-history.tsv" "data/derived/political-annual.csv"
   "data/derived/political-long.csv" "data/derived/political-states.csv"
   "data/derived/rer-annual.tsv" "data/derived/sovereign-boc-coverage.csv"
   "data/derived/sovereign-boc.csv" "data/fast/series.tsv"
   "data/raw/slow/jst/jst.csv" "data/raw/slow/kaopen/kaopen.csv"
   "data/raw/slow/lv/lv2026.csv" "data/raw/slow/pwt/pwt110-full.csv"
   "data/raw/slow/rr/onsets.csv" "data/raw/vintages/MANIFEST.tsv"
   "data/raw/vintages/cow-nmc/4.0/tidy.tsv" "data/raw/vintages/cow-nmc/5.0/tidy.tsv"
   "data/raw/vintages/cow-nmc/7.0/tidy.tsv" "data/raw/vintages/laeven-valencia/2008-wp08224/onsets.tsv"
   "data/raw/vintages/laeven-valencia/2010-wp10146/onsets.tsv" "data/raw/vintages/laeven-valencia/2012-wp12163/onsets.tsv"
   "data/raw/vintages/laeven-valencia/2018-wp18206/onsets.tsv" "data/raw/vintages/maddison/hs2004-04/tidy.tsv"
   "data/raw/vintages/maddison/hs2005/tidy.tsv" "data/raw/vintages/maddison/hs2006-09/tidy.tsv"
   "data/raw/vintages/maddison/hs2006-10/tidy.tsv" "data/raw/vintages/maddison/hs2007-03/tidy.tsv"
   "data/raw/vintages/maddison/hs2008-09/tidy.tsv" "data/raw/vintages/maddison/hs2009-03/tidy.tsv"
   "data/raw/vintages/maddison/hs2010-02/tidy.tsv" "data/raw/vintages/maddison/md2010/tidy.tsv"
   "data/raw/vintages/maddison/mpd2013-first/tidy.tsv" "data/raw/vintages/maddison/mpd2013/tidy.tsv"
   "data/raw/vintages/maddison/mpd2018/tidy.tsv" "data/raw/vintages/maddison/mpd2020/tidy.tsv"
   "data/raw/vintages/pwt/10.0/tidy.tsv" "data/raw/vintages/pwt/10.01/tidy.tsv"
   "data/raw/vintages/pwt/5.6/tidy.tsv" "data/raw/vintages/pwt/6.1/tidy.tsv"
   "data/raw/vintages/pwt/6.2/tidy.tsv" "data/raw/vintages/pwt/6.3/tidy.tsv"
   "data/raw/vintages/pwt/7.0/tidy.tsv" "data/raw/vintages/pwt/7.1/tidy.tsv"
   "data/raw/vintages/pwt/8.0/tidy.tsv" "data/raw/vintages/pwt/8.1/tidy.tsv"
   "data/raw/vintages/pwt/9.0/tidy.tsv" "data/raw/vintages/pwt/9.1/tidy.tsv"
   "data/raw/vintages/vdem/v10/tidy.tsv" "data/raw/vintages/vdem/v11.1/tidy.tsv"
   "data/raw/vintages/vdem/v11/tidy.tsv" "data/raw/vintages/vdem/v12/tidy.tsv"
   "data/raw/vintages/vdem/v13/tidy.tsv" "data/raw/vintages/vdem/v14/tidy.tsv"
   "data/raw/vintages/vdem/v15/tidy.tsv" "data/raw/vintages/wdi/first-published.tsv"
   "data/raw/vintages/wdi/NY.GDP.PCAP.KD.ZG/editions.tsv" "data/raw/vintages/wdi/SP.POP.GROW/editions.tsv"
   "data/runs/r10-avail-clip/preds.tsv" "data/slow/coverage.tsv"
   "data/slow/events.tsv" "data/slow/series.tsv"
   "data/slow/variables.tsv"])

(def base-files
  "The base of record's forecasts, data/runs/t192-rerank/<kind>/forecasts.tsv
  (4 December 2026, the thirty-sixth note to L1: t191-split's command with
  market crashes' year country rows re-ranked within each December origin
  from 2003, the origin's mean held (--market-rerank true); only market
  crashes differ from t191-split). t191-split's
  (4 December 2026, the thirty-fifth note to L1: t189-fp's command with
  every kind scored at risk as published at the origin, inflation crises
  and fiscal consolidations also learning on it; the other 11 kinds' p are
  t189-fp's, their scored labels changed). t189-fp's,
  (4 December 2026, the thirty-fourth note to L1: t186-clip's command on the
  code where banking's recession flag reads growth as first printed by the
  origin (audit 15); only banking crises differ from t186-clip). t186-clip
  (3 December 2026, the thirty-third note to L1: t182-rel's command with
  banking onsets read as their editions listed them (t186-leakfix) and
  --known r10-avail-clip, the known run with each test row clipped to its
  fold's training range (bnm-uoc); adopted by its registered rule; only
  the six known-run kinds differ from t186-leakfix). t182-rel
  (30 November 2026, the twenty-eighth note to L1: t168-sov-boc's command
  with --known r10-avail on the code where every input is read as
  published, GDP per head relative to its edition; every kind differs).
  t168-sov-boc (28 November 2026, the twenty-seventh note to L1: t162's
  command with sovereign defaults' catalogue from the BoC-BoE database,
  external commercial default (--sovereign-catalogue boc, t168), chosen by
  the user after step 2b, which had no adoption rule; growth collapses,
  which read the catalogue, t168's; the other eleven t162's).
  t162 (27 November 2026, the twenty-fifth note to L1: t161's
  command with sovereign defaults' theory intercept from the full
  history's rate, t162's, adopted by the user over a fail on the fold
  rule against t161; the other twelve t161's).
  t161 (27 November 2026, the twenty-fourth note to L1: t160's
  command with sovereign defaults' theory rows weighted at a ten-year
  half-life, t161's; the other twelve t160's).
  t160 (26 November 2026, the twenty-third note to L1: t157-base's
  command with conflict onsets' year averaging at a five-year half-life,
  t158's, and the year's echo through the quarters cut at banking crises,
  conflict onsets, coups, violence surges and war onsets, t159's and
  t160's; the other eight t157-base's).
  t157-base (26 November 2026, the twenty-second note to L1: t150-base's
  command with banking's theory offset outside the JST panel only, t156's,
  and inflation crises' year country rows recalibrated by a rolling
  intercept, t157-recal's; the other eleven t150-base's).
  t150-base (25 November 2026, the twenty-first note to L1: t149-base's
  command with conflict and war onsets known at UCDP's annual release,
  t150's calendar; every kind but banking moves, through the others'
  counts).
  t149-base (25 November 2026, the twentieth note to L1: t140-base's
  command with violence surges' averaging memory at a ten-year half-life,
  t149's; the other twelve t140-base's).
  t140-base (23 November 2026, the nineteenth note to L1: t137-base's
  command with currency crises' theory stocks decaying from known onsets
  and their averaging's memory at a ten-year half-life, t140's; the other
  twelve t137-base's).
  t137-base (23 November 2026, the eighteenth note to L1: t136-base's
  command with coups' and inflation crises' theory stocks read against
  time since the last known onset, t137's; the other eleven t136-base's).
  t136-base (22 November 2026, the seventeenth note to L1: t133-base's
  command with the world's stress by its direction in market crashes'
  quarter nodes, t136's; the other twelve t133-base's).
  t133-base (22 November 2026, the sixteenth note to L1: t125-base's
  command with the onset kernels from known onsets as year-node gauges at
  growth collapses, t133's; the other twelve t125-base's).
  t125-base (20 November 2026, the thirteenth note to L1: t124-base's
  command with sovereign defaults' theory on filled inputs, t125's).
  t124-base (20 November 2026, the twelfth note to L1: t120-base's
  command with the market-crash global layer's world drivers at ten times
  the prior precision, t124's). t120-base (20 November 2026, the eleventh
  note to L1: t119-base's
  command with fiscal consolidations' shaped theory, t120's; growth
  collapses' and banking's left out). t119-base (20 November 2026, the
  tenth note to L1: t118-base's
  command with coups' shaped theory, t119's; war onsets' left out).
  t118-base (19 November 2026, the ninth note to L1: t116-base's
  command with inflation crises' theory on the freshest inflation read,
  t117's). t116-base (19 November 2026: t111-base's command with the global
  layer for market crashes, t113's, inflation crises' theory on filled
  inputs, t114's, and currency crises' re-specified, shaped theory, t115's;
  the eighth note to L1), by SHA-256. t111-base (the
  seventh note): t104-base's command with the theory offsets of sovereign
  defaults and inflation crises, t110's. t104-base (the sixth note): t80-base's command
  with banking's theory offset, its world funding and reserves, the year
  row's ratios held through recessions and banking's frailty at rho 0;
  banking is t104-rows-rho0's, the other ten t80-base's, t71-stack's."
  {"banking_crisis" "42c3adf4b29d6150ba7cceae73b7a41cf0a52098f3c688391dc515b76a3d1b78"
   "conflict_onset" "59e5945e95f3433817a22bd45bcf7be512e92a9168625da81c8c0da7c3de79cb"
   "coup" "b9ea9c32e848d821be4463e3a582c7cea6e01266d8a9674a9e06355cb536f1cf"
   "currency_crisis" "e58b7c7f531630b26650a2c53296779880003cb06bb0c8f9da315d0562502358"
   "fiscal_consolidation" "bc632a939ba3fecffea90a3d69314374ea417050a5893cfee33bee3678f95ce3"
   "food_price_shock" "15ede16b910348317e33247e1a4f7a0340c253989fd43dcc3f434ca165e6cf77"
   "growth_collapse" "c71c9398ed37d16d3cefa6cd832a10b199133bbc4ca0a40ed542fd3fa0aa38ce"
   "inflation_crisis" "0bb529c5ad717d06327e575001f4019054f008e4a16a66dc0cb0b37b88ff3860"
   "market_crash" "77efeb667ca946125bbdcef447677b36435027b702a0f441482f6b310dfaa616"
   "protest_surge" "812937e08554a46fd486260a3d177796a83c474f4cf211b386da020396acdb62"
   "sovereign_default" "2696199250cf0f71066c4912429f05c43db462c2f54a92e0ad35bd876cc59d9d"
   "violence_surge" "fbbd5f6e0ccd4bb372701e4082e61ea10966f75957266a099cf3e9c46b9a6e50"
   "war_onset" "194ff8a7d17483e0f1b1b67fd8ea8aa40357399c69129debb088ef051078fece"})

(def base-inputs
  "The SHA-256 of every input t192-rerank was built on, t191-split's unchanged
  (recorded at a1bfd89, data/runs/logs/t192-rerank-repro-inputs.edn).
  t191-split's, t189-fp's unchanged
  (recorded at e4fb047, data/runs/logs/t191-split-repro-inputs.edn). The SHA-256 of every input t189-fp was built on (the 3 December
  refresh and r10-avail-clip as rebuilt on onsets-5), recorded by reproducing
  it byte for byte at 2a95be9 (4 December 2026;
  data/runs/logs/t189-fp-repro-inputs.edn): a run on these must reproduce it.
  t186-clip's (the 2 December refresh) were recorded at ea89bbd."
  {"data/derived/econ-coverage.csv" "5cf98fcd97604ceff8b31e1790d4368ae436369340e9c6352a254e1049731b62"
   "data/derived/econ-events.csv" "6648993a9e645d40a71b9f17a8ab0aa0a7fe3c281c866d51551e841e8a2d68fd"
   "data/derived/fiscal-series.tsv" "a9f63ae68d5a32dc6da723da1de8f1591576a620ba5750379c12f546444f960b"
   "data/derived/fiscal.csv" "cf8a1f4e5769901d3f09e85f4925f1b0e89dddf4f2f1b7aae1aebab8e67d98bc"
   "data/derived/global-monthly.tsv" "8df185aa6d19e5172594248b0f45b692507b5517d0005209c0841b00220063ba"
   "data/derived/jst-credit-gap.csv" "334bac25217589ad7d1f1d9e03e41e4770655bed0bea24e4d58b54da2906e9c4"
   "data/derived/lattice-annual.csv" "6bf028adc82c45e33d7d7d4d7bcd4581092ef8853b1dbbb3ebfd2dfebab6cf03"
   "data/derived/lattice-quarterly.csv" "6d90af49651238dd955526ea825a65796bcc30cf8f4aaaa8ec1d8630173a4923"
   "data/derived/onset-history.tsv" "18f040de9669bc3bcba05c9d0cbf3bf2bca7f879af9c2ca9bf584ab9406064e6"
   "data/derived/political-annual.csv" "8bc657fcc49bd69d52382a8237ad1f98f2ccb7237aa992a2551b243fd4108591"
   "data/derived/political-long.csv" "06a537c9f442aea6e1010a9ec7614ab44483b4917c5b283474704cad4f877563"
   "data/derived/political-states.csv" "2685bc4ff0ab40c2f88d38b9cd15f8acf809e589521896f972485fd74d13885f"
   "data/derived/rer-annual.tsv" "55897b6656b92272fdcc1e943782fe9c4a2a468643fb8ec8829aec270b9d8ed0"
   "data/derived/sovereign-boc-coverage.csv" "8cc15c5ae0b80e50dfda944156da87d63f49c8b09a7078a12b41045cbea1a080"
   "data/derived/sovereign-boc.csv" "fcc32d803e8379ee79e67654dcf800271af373b31d3a103096fdb74d57092c3a"
   "data/fast/series.tsv" "b031673bc59dfd5d43f6e299bedb5bcee4106615e2a3307f10e202641f71ab44"
   "data/raw/slow/jst/jst.csv" "c4e930b520a9b4488620c766292f1e2b55f3bbd67742097a634e5aa54a9c2020"
   "data/raw/slow/kaopen/kaopen.csv" "5b2d58021c0f3874f51730f0fbadba9eeb62d21beff6985abf809f1aeb5dd4dd"
   "data/raw/slow/lv/lv2026.csv" "e6725c183fa289724747e5876558014a73597099ac052d295a969acb86d11faf"
   "data/raw/slow/pwt/pwt110-full.csv" "310920974fb86512c2176110a8b790712d108584ed1ac7035aa94fe2b3040302"
   "data/raw/slow/rr/onsets.csv" "5ed893bdfe01e294aa9d8834b6906ced3b603cb7db9daa51888eb03df10a0a0d"
   "data/raw/vintages/MANIFEST.tsv" "66ee2db33ecceecfe57db8e679e8a72336a5f23ebb50b30163c218abc2afe452"
   "data/raw/vintages/cow-nmc/4.0/tidy.tsv" "e6ed7ab4c2b5cb9c059a4338bdd42250e95f5f8b4b1e2f1ac1d4f35b4571daff"
   "data/raw/vintages/cow-nmc/5.0/tidy.tsv" "f8954c77cbd0ff32fee534ec14fe2d18f9db5ecdea2478e4d1ce1a6ba90f0150"
   "data/raw/vintages/cow-nmc/7.0/tidy.tsv" "c13ecd66e2153de57c34e301fb641be24a311f7dcd4630701ab62377a83f004b"
   "data/raw/vintages/laeven-valencia/2008-wp08224/onsets.tsv" "a48ad623c7f59526be10109b335e2a297f1c75a8f104d1c4c6d296091e9271a6"
   "data/raw/vintages/laeven-valencia/2010-wp10146/onsets.tsv" "9158e5c9aee528df789c9f2c3f98dd29fe3d5dba980f2e0b995d2789950df294"
   "data/raw/vintages/laeven-valencia/2012-wp12163/onsets.tsv" "4e440f68d44dc4d4f9f8358ccf28b2a81e8d4fbd48758b11a0247bef557e2d9b"
   "data/raw/vintages/laeven-valencia/2018-wp18206/onsets.tsv" "2275c30fe1bf39a29e2a16735a0c21bee3215bc1f9d5ab7fb326c4a0d310e4eb"
   "data/raw/vintages/maddison/hs2004-04/tidy.tsv" "80783ac2ba570750ba6fc072aaab5ab8c63c3aed21959efb502e61ba48b4a5de"
   "data/raw/vintages/maddison/hs2005/tidy.tsv" "ac769a8290314596eeacc4754055d473ea005c3168c4625468d249b4ffe041e0"
   "data/raw/vintages/maddison/hs2006-09/tidy.tsv" "299d6ce76a5ba302ebec52775cac64b3aa23cf167a0caaa45025c51e71736422"
   "data/raw/vintages/maddison/hs2006-10/tidy.tsv" "18565194fda2a7b9152a89c839cd56efb05e096e22e62941aff4e4fad3293d28"
   "data/raw/vintages/maddison/hs2007-03/tidy.tsv" "c52bd861f5b40f3ef74b4a16e70b0b4d2ed05d6ce95bcafb3290dde989d919be"
   "data/raw/vintages/maddison/hs2008-09/tidy.tsv" "160961b44eb420b215036805ae17a32443636f1e73078cbd7513b19e9c86fc43"
   "data/raw/vintages/maddison/hs2009-03/tidy.tsv" "d40a2b5795b70bb9a9d6bfefd1677b5377cbe2bc50eaf095fe054dae4feecdfb"
   "data/raw/vintages/maddison/hs2010-02/tidy.tsv" "a4c9dcaf6b26e99e0ac54174aba240f3276c05eb83b5476f3bc1480326f4a96b"
   "data/raw/vintages/maddison/md2010/tidy.tsv" "a4c9dcaf6b26e99e0ac54174aba240f3276c05eb83b5476f3bc1480326f4a96b"
   "data/raw/vintages/maddison/mpd2013-first/tidy.tsv" "3a836e8294d5fb099fa3971b8dbf5b36c07a3d4da66ad56d64dbed6dcd128bf7"
   "data/raw/vintages/maddison/mpd2013/tidy.tsv" "0cf5f277eec2050184dcbb4e998feb69ed9a73605c2946b3162d62bbbd629dfe"
   "data/raw/vintages/maddison/mpd2018/tidy.tsv" "371b7a1cbcd6b77d6681ab70501b074e62e575661c33c071cfa2a9b1b5b3d59d"
   "data/raw/vintages/maddison/mpd2020/tidy.tsv" "822fdc200835f0112368fc09a5176cb69da9aeb21cd0a00d9307626e451572ad"
   "data/raw/vintages/pwt/10.0/tidy.tsv" "91327745d71136a8b0ee04e9e4aaea5d8c8246727bebb5298642700a13585514"
   "data/raw/vintages/pwt/10.01/tidy.tsv" "a0ba75ab97070b45ee4af0d387bc8f66b4a399c0e4f4e069cbad9c718d159875"
   "data/raw/vintages/pwt/5.6/tidy.tsv" "72ba57dfc3cd45fc278b072a6228d32355d693c12fd45aa398d573bed1daef3e"
   "data/raw/vintages/pwt/6.1/tidy.tsv" "9e13e4944d527dd132ef0b45273cb45e528fbb2c4704e3d16e34f25db0b1516f"
   "data/raw/vintages/pwt/6.2/tidy.tsv" "0d9dcb2af27acba5e483ad75460a04af98ce785264dbc23a673b26c393e2c60d"
   "data/raw/vintages/pwt/6.3/tidy.tsv" "c8e1a45cb6993ae3119b7ccfcaee195bf9fe9f60a2040a563d35d7080c03068e"
   "data/raw/vintages/pwt/7.0/tidy.tsv" "0516efeb4058bf3355a451b8bb7657652cb81836311c6ad7ba38ae162fedcc30"
   "data/raw/vintages/pwt/7.1/tidy.tsv" "3041a330e67ed7bc3bf5c1fdd9f8918a5eeeeef5b57b9b68be4178a72803e34c"
   "data/raw/vintages/pwt/8.0/tidy.tsv" "d0214e5637be2128d6dc64cab10546c556ca87e43018ef40ae1a3ea1defe0648"
   "data/raw/vintages/pwt/8.1/tidy.tsv" "4ac31dbb1d9021e9e0551d42015a6a34bc6249ce2bc188b4061e1a85999204b6"
   "data/raw/vintages/pwt/9.0/tidy.tsv" "dfbf6ad97fb95b1be86855745852634236b5155e14ed62b1ab1aa71cdafb6acb"
   "data/raw/vintages/pwt/9.1/tidy.tsv" "881217655761118285f2eee6c6b916ef755de81f95528b26136a9fd9f8c85430"
   "data/raw/vintages/vdem/v10/tidy.tsv" "4d80cd5ac927e427a999eee4a1d3bb10db7aaebd817cd53478f43ac565683b4c"
   "data/raw/vintages/vdem/v11.1/tidy.tsv" "3e7df796d62d495196919465f16f81b3416cfd074160a58768bc1ce4d913209e"
   "data/raw/vintages/vdem/v11/tidy.tsv" "d80535e7a0b4ef8154f8c13e3b2756c32d8852d35731316ae1f77934b5cac8d5"
   "data/raw/vintages/vdem/v12/tidy.tsv" "c0294c8036d8856b798a3a6ec2d7b4c8917c6ae6a425c6173ea3376e48f144a0"
   "data/raw/vintages/vdem/v13/tidy.tsv" "574e7d0511785fb6a16aecd3fb3337dd6e60857f6dcf95944c9eb5b6a40ca511"
   "data/raw/vintages/vdem/v14/tidy.tsv" "a96200f3d9d4c9658c9b518a21877b3d950ecc12d8c3cbae6f5d1e4f920bff59"
   "data/raw/vintages/vdem/v15/tidy.tsv" "af738edff84afccf7d5411f0fe57395802a4d8dc8a30a6307670db66107d1ae0"
   "data/raw/vintages/wdi/NY.GDP.PCAP.KD.ZG/editions.tsv" "c099a1df163fb222872189363fd8361ce66e1d88a60a984f833ea9d9c06ac958"
   "data/raw/vintages/wdi/SP.POP.GROW/editions.tsv" "545b6601911ded1fca915d445df33dd8e3f8bbcddc652aefe9b5b8de48b19382"
   "data/raw/vintages/wdi/first-published.tsv" "c5d8b842fdf0b0d9f4119e6b5188f3f90493fa55d878f56f2214e3aaa6734cdd"
   "data/runs/r10-avail-clip/preds.tsv" "3b235ebc02159322dae1426b1fa00053cfd2fd976292f3a15e3d0d0abc149bd6"
   "data/slow/coverage.tsv" "aeb8f748ff864a947d2ef4a6cee2d0381938ed813f5b05145707df0b3cdafaeb"
   "data/slow/events.tsv" "6e3ba8f0b00d2b6f68b3e6f8f96093018880e4b2319b534f6ecac2049f9109b1"
   "data/slow/series.tsv" "332dd49a6985c5cf0193b961c59cb67ea157aac66a1864a49792f28970071026"
   "data/slow/variables.tsv" "94875e52a240012793bd3a8b7387d74d1f773ca060c351c26d8b6ad23483c99e"})

(def code-paths
  "What must be committed and clean before an issue: everything on the
  run's classpath (deps.edn :paths and the tools alias) and deps.edn."
  ["src" "resources" "tools" "test" "deps.edn"])

(def issued
  "Registered issues: {issue {:files {name SHA-256} :role}}. An issue
  enters here in the commit that adds it, and is never edited. :role
  :primary carries the verdicts; :reported is scored by the same rule and
  reported beside, with no verdict (amendment L1). :supplement names a
  file, under registered/ledger/, of baselines computed later from the
  issue's own archived inputs."
  {"2026-Q4" {:files {"forecasts.tsv" "70e31c27c8bf7afe9d20fe4c6befcb3def80e32c19c99fd3b08c0ab0f5d4968d"
                      "manifest.edn" "2eb4b6a5fe1e1fe4227983e8307e028243d24831f2abd9b0e439dc9a3e676d8a"}
              :role :reported}
   "2026-Q4-r1" {:files {"forecasts.tsv" "bdb361c83ff63d11a7451e0c4cc6339fa0f82b1e671c3523722dae6524f0a576"
                         "2026-Q4-baselines.tsv" "432ea3cf6457771a075f56641f9fe1531930408b99d9b6ce7b4ffbfb03d234b8"
                         "manifest.edn" "cf557fedb45171b1b40cdca1b28f15f4651520a9720ff6d39af974342acedaf3"}
                 ;; primary until 2026-Q4-r2 (sixth note to L1)
                 :role :reported}
   "2026-Q4-r2" {:files {"forecasts.tsv" "528b3ea81969b6aebf72fa9a33ac3179fef422642a9fed8e552a0ca14eff4452"
                         "manifest.edn" "2517fcd95dcb660c29bdab9845bb6c6001c0d566f9e7f7fda8343ee521816fb3"}
                 ;; primary until 2026-Q4-r3 (twenty-sixth note to L1)
                 :role :reported}
   "2026-Q4-r3" {:files {"forecasts.tsv" "feb5263c8bea131f0d0ba1ff235599ebc6901e81b76b9308c142da38dd71f502"
                         "manifest.edn" "977f00661cd8251147390d2db4c97f0b6f8efaf31a759a7648a180ba160b229c"}
                 ;; primary until 2026-Q4-r4 (twenty-ninth note to L1)
                 :role :reported}
   "2026-Q4-r4" {:files {"forecasts.tsv" "249cee2f718d28578a33d3f133570d84ac1cc60ef4653cce2e736d37f559ae8a"
                         "manifest.edn" "ee78c231715380f9b51159edd62e0de2ab79c8a7cf188670c14babe444a1a500"}
                 ;; primary until 2026-Q4-r5 (thirty-second note to L1)
                 :role :reported}
   "2026-Q4-r5" {:files {"forecasts.tsv" "cbf360f90138f9b647e53e344325c976427414f0ba623122c563b1595d213eac"
                         "manifest.edn" "9956bc97efca5c4b7f9fb6479fa3c2acb80853027031ff76dd85f5cf57191007"}
                 :role :primary}})

(def scanners
  "The scanner's forward rankings written beside an issue (bnm.hazard-run;
  docs/PHASE-CHANGES.md, 11 November 2026, bead bnm-56c.6): {quarter
  {name SHA-256}}. New files in the issue's directory, never edited; the
  issue's own files and hashes (`issued`) are untouched by them."
  {"2026-Q4" {"scanner.tsv" "e7f3bed96c4dd269568d23a1b6f5c5b3dd8eb8f64cf30a1c26d1c416138874cb"
              "scanner.edn" "dd6a4073587fd9d502e7242eb6b1bd8f79411ba7b6c3bf15dcc7f2390314d74b"}})

(def scored
  "Registered scores: {[issue scale kind] SHA-256 of registered/ledger/
  <issue>/scores/<scale>/<kind>.edn}, entered in the commit that adds the
  file. A kind and scale here is never scored again."
  {})

;; --- months and issues ------------------------------------------------------------

(defn quarter-end
  "The last month of quarter \"YYYY-Qn\"."
  [q]
  (let [[_ y n] (re-matches #"(\d{4})-Q([1-4])" (str q))]
    (when-not y (throw (ex-info (str "bnm.ledger: a quarter is YYYY-Qn, not " q) {:quarter q})))
    (+ (* 12 (parse-long y)) (* 3 (parse-long n)) -1)))

(defn issue-quarter
  "The quarter of issue `id`: YYYY-Qn, or YYYY-Qn-rN for a corrected issue."
  [id]
  (let [[_ q] (re-matches #"(\d{4}-Q[1-4])(?:-r[1-9]\d*)?" (str id))]
    (or q (throw (ex-info (str "bnm.ledger: an issue is YYYY-Qn or YYYY-Qn-rN, not " id) {:issue id})))))

(defn- revision [id] (or (some-> (re-find #"-r(\d+)$" (str id)) second parse-long) 0))

(defn previous-issue
  "The issue `id` reproduces: among the registered issues before it (an
  earlier quarter, or an earlier revision of its own), the latest
  quarter's primary issue, else its latest revision; nil for the first."
  [issued id]
  (let [end (quarter-end (issue-quarter id))
        cands (for [[i m] issued :when (not= i id)
                    :let [e (quarter-end (issue-quarter i))]
                    :when (or (< e end) (and (= e end) (< (revision i) (revision id))))]
                [e (if (= :primary (:role m)) 1 0) (revision i) i])]
    (when (seq cands) (peek (last (sort cands))))))

(defn date-month
  "The month of date \"YYYY-MM-DD\"."
  [d]
  (let [[_ y mo dd] (re-matches #"(\d{4})-(\d{2})-(\d{2})" (str d))
        mo (some-> mo parse-long)]
    (when-not (and y (<= 1 mo 12) (<= 1 (parse-long dd) 31))
      (throw (ex-info (str "bnm.ledger: a date is YYYY-MM-DD, not " d) {:date d})))
    (+ (* 12 (parse-long y)) (dec mo))))

(defn check-issue-date
  "The month of `date` when it is in the last two months of `quarter`
  (the registration); refuses otherwise."
  [quarter date]
  (let [end (quarter-end quarter) m (date-month date)]
    (when-not (<= (dec end) m end)
      (throw (ex-info (str "bnm.ledger: " date " is not in the last two months of " quarter "; refusing")
                      {:date date :quarter quarter})))
    m))

(def ^:private scale-of (into {} (map (juxt :name identity) lb/scales)))

(defn latest-origin
  "The scale's last origin at or before month `end` (origins as the
  lattice steps them, from January 1870)."
  [scale end]
  (let [per (:per (scale-of scale)) start wr/start]
    (- end (mod (inc (- end start)) per))))

;; --- the issue's rows ---------------------------------------------------------------

(defn parse-line [line]
  (let [[s place o p y] (str/split line #"\t")]
    {:scale (keyword s) :place place :origin (parse-long o) :p (parse-double p)}))

(defn issue-rows
  "One kind's rows at each scale's latest origin at or before `end`:
  {:kind :scale :place :origin :lo :hi :opened :p}, the window (lo, hi],
  :opened when it opened before the issue month."
  [kind parsed {:keys [end issue-month]}]
  (let [last-at (into {} (for [[s rs] (group-by :scale parsed)]
                           [s (reduce max (keep #(when (<= (:origin %) end) (:origin %)) rs))]))]
    (vec (for [{:keys [scale origin] :as r} parsed
               :when (= origin (last-at scale))
               :let [{:keys [offset horizon]} (scale-of scale)
                     lo (+ origin offset)]]
           (assoc r :kind kind :lo lo :hi (+ lo horizon) :opened (< lo issue-month))))))

(def columns
  "forecasts.tsv's columns. rate and persist from the corrected 2026-Q4
  issue on (amendment L1)."
  ["kind" "scale" "place" "origin" "lo" "hi" "opened" "p" "clim" "last12" "share" "pers" "wclim" "rate" "persist"])

(def ^:private numeric #{:clim :last12 :share :pers :wclim :rate :persist})

(defn- cell [v] (cond (nil? v) "" (keyword? v) (name v) :else (str v)))

(defn rows->tsv
  ([rows] (rows->tsv rows columns))
  ([rows cols]
   (str (str/join "\t" cols) "\n"
        (apply str (for [r rows]
                     (str (str/join "\t" (map #(cell (get r (keyword %))) cols)) "\n"))))))

(defn tsv->rows [text]
  (let [[head & ls] (str/split-lines text)
        ks (map keyword (str/split head #"\t"))
        num (fn [s] (when (seq s) (parse-double s)))]
    (vec (for [l ls :let [m (zipmap ks (concat (str/split l #"\t" -1) (repeat "")))]]
           (reduce (fn [m k] (if (contains? m k) (update m k num) m))
                   (cond-> m
                     (:scale m) (update :scale keyword)
                     (:origin m) (update :origin parse-long)
                     (:lo m) (update :lo parse-long)
                     (:hi m) (update :hi parse-long)
                     (:opened m) (update :opened #(= "true" %))
                     (:p m) (update :p parse-double))
                   numeric)))))

(defn reproduction
  "{:rows :differing}: the base's lines with origins to `through`, and
  how many the run's lines do not hold byte for byte."
  [base-lines run-lines through]
  (let [run (set run-lines)
        bs (filter #(<= (:origin (parse-line %)) through) base-lines)]
    {:rows (count bs) :differing (count (remove run bs))}))

;; --- hashes ----------------------------------------------------------------------

(defn sha256-big
  "SHA-256 of a large file, by the system's shasum (or sha256sum)."
  [path]
  (let [r (sh/sh "shasum" "-a" "256" (str path))
        r (if (zero? (:exit r)) r (sh/sh "sha256sum" (str path)))]
    (when-not (zero? (:exit r)) (throw (ex-info (str "bnm.ledger: cannot hash " path) r)))
    (first (str/split (:out r) #"\s+"))))

(defn check-file
  "`path`'s SHA-256 when it is `expected`; refuses otherwise."
  ([path expected] (check-file path expected sfc/sha256-file))
  ([path expected hash]
   (when-not (.exists (io/file path))
     (throw (ex-info (str path " is missing; refusing") {:path path})))
   (let [got (hash path)]
     (when-not (= got expected)
       (throw (ex-info (str path "'s SHA-256 is " got ", not the registered " expected "; refusing") {:path path :got got})))
     got)))

(defn check-base
  "{kind SHA-256} of the base's forecasts under `dir` when each is the
  pinned one in `pinned`; refuses otherwise."
  [dir pinned]
  (into (sorted-map)
        (for [[k sha] pinned :let [f (str dir "/" k "/forecasts.tsv")]]
          (do (when-not (.exists (io/file f))
                (throw (ex-info (str f " is missing; refusing") {:path f})))
              (let [got (sha256-big f)]
                (when-not (= got sha)
                  (throw (ex-info (str f "'s SHA-256 is " got ", not the base of record's " sha "; refusing") {:path f :got got})))
                [k got])))))

(defn hashes
  "{path SHA-256} of `paths`."
  [paths]
  (into (sorted-map) (for [f paths] [f (sha256-big f)])))

;; --- the archive of an issue's inputs ---------------------------------------------------

(defn check-archive
  "`shas` ({path SHA-256}) when each archived copy, <root>/<path>, has its
  hash; refuses a missing or changed copy."
  [root shas]
  (doseq [[p sha] shas] (check-file (str root "/" p) sha sha256-big))
  shas)

(defn archive!
  "Copies each of `paths` to <root>/<path>, read-only, and returns their
  {path SHA-256}. A copy already there must be the same file: an archive
  is never overwritten."
  [root paths]
  (let [shas (hashes paths)]
    (doseq [[p sha] shas :let [dest (io/file (str root "/" p))]]
      (if (.exists dest)
        (check-file (str dest) sha sha256-big)
        (do (io/make-parents dest)
            (let [r (sh/sh "cp" (str p) (str dest))]
              (when-not (zero? (:exit r)) (throw (ex-info (str "bnm.ledger: cannot archive " p) r))))
            (check-file (str dest) sha sha256-big)
            (.setWritable dest false false))))
    (doseq [f (file-seq (io/file root)) :when (.isDirectory f)]
      (.setWritable f false false))
    shas))

(defn data-changes
  "{path {:old :new}} for each input whose SHA-256 differs between `old`
  and `new` ({path SHA-256}), nil where one lacks it."
  [old new]
  (into (sorted-map)
        (for [p (sort (distinct (concat (keys old) (keys new))))
              :when (not= (get old p) (get new p))]
          [p {:old (get old p) :new (get new p)}])))

;; --- running, recorded --------------------------------------------------------------

(defn- git [& args] (str/trim (:out (apply sh/sh "git" args))))

(defn redirect-to
  "Reads of `paths` go to <root>/<path> instead."
  [root paths]
  (let [ps (set paths)] (fn [p] (when (ps p) (str root "/" p)))))

(defn recording
  "[(f) files-read]: calls `f`, recording every file opened by name
  through io/reader, io/input-stream or slurp (resources, read by URL,
  are code). With `redirect` ((fn [path]) -> another path or nil), a read
  of a path it maps is served from the other path, and recorded under its
  own name."
  ([f] (recording f (constantly nil)))
  ([f redirect]
   (let [opened (atom #{})
         rec (fn [g] (fn [x & more]
                       (let [p (cond (string? x) x (instance? java.io.File x) (str x))
                             to (when p (redirect p))]
                         (when p (swap! opened conj p))
                         (apply g (cond (nil? to) x (string? x) to :else (io/file to)) more))))
         r0 io/reader i0 io/input-stream s0 slurp]
     (alter-var-root #'io/reader rec)
     (alter-var-root #'io/input-stream rec)
     (alter-var-root #'clojure.core/slurp rec)
     (let [v (try (f)
                  (finally (alter-var-root #'io/reader (constantly r0))
                           (alter-var-root #'io/input-stream (constantly i0))
                           (alter-var-root #'clojure.core/slurp (constantly s0))))]
       [v @opened]))))

(defn- line-differences [a b]
  (let [as (str/split-lines a) bs (str/split-lines b)]
    (+ (count (remove (set bs) as)) (Math/abs (- (count as) (count bs))))))

(defn reproduce
  "Reruns an issue on its own archived inputs: checks the archive at
  `root` against `inputs` ({path SHA-256}), calls `run!` with every read
  of an input served from the archive, and refuses unless the text it
  returns is `expected` byte for byte, it read nothing outside the inputs
  (and `allowed`, the run's own output), and the archive is unchanged
  after."
  [{:keys [issue root inputs expected run! allowed]}]
  (check-archive root inputs)
  (let [[text opened] (recording run! (redirect-to root (keys inputs)))
        stray (remove (fn [f] (or (contains? inputs f) (str/starts-with? f root) (and allowed (allowed f))
                                  (not (.exists (io/file f)))))
                      opened)]
    (when (seq stray)
      (throw (ex-info (str "bnm.ledger: reproducing " issue " read files not in its inputs: " (vec stray) "; refusing") {:files stray})))
    (check-archive root inputs)
    (when-not (= text expected)
      (throw (ex-info (str "bnm.ledger: the code does not reproduce " issue " on its archived inputs ("
                           (line-differences expected (str text)) " lines differ); refusing")
                      {:issue issue})))
    {:issue issue :reproduced true :inputs-dir root :lines (count (str/split-lines expected))}))

(def known
  "The bnm.onsets run the base's quarters pool with (bnm.world-run --known):
  r10-avail-clip, r10-avail's command on fdee2f6, which clips each test
  row's inputs to its fold's training range (bnm-uoc, 3 December 2026).
  t182-rel and t186-leakfix read r10-avail, the onsets run on the reading where every input is read as
  published (docs/CALIBRATION.md A4, 29 November 2026). t104 to t168 read
  r7-at-fx; the first issue, t48 and t49 r6-at; 2026-Q4-r1 and t50
  r6-at-8ul; t52 r6-at-fx."
  "r10-avail-clip")

(defn command
  "The base's bnm.world-run arguments, t192-rerank's (thirty-sixth note to
  L1): t191-split's with --market-rerank true. t191-split's (thirty-fifth note to
  L1): t189-fp's with --at-risk-published true and
  --at-risk-train-published inflation_crisis,fiscal_consolidation (bnm-09t).
  t189-fp's (thirty-fourth note to
  L1): t186-clip's; the recession flag on first prints is code. t186-clip's
  (thirty-third note to L1): t182-rel's with --known r10-avail-clip; the
  leak fixes are code.
  t182-rel's (twenty-eighth note to
  L1): t168-sov-boc's with --known r10-avail, on the code where every input
  is read as published. t168's (twenty-seventh note to L1):
  t162's with sovereign defaults' catalogue from the BoC-BoE database
  (--sovereign-catalogue boc, t168). t162's (twenty-fifth note to L1):
  t161's with sovereign defaults' theory intercept set from the full
  history's rate under the half-life's slopes
  (--theory-half-life-level sovereign_default, t162). t161's
  (twenty-fourth note to L1): t160's with sovereign defaults' theory rows weighted at a ten-year
  half-life (--theory-half-life sovereign_default:10, t161). t160's
  (twenty-third note to L1): t157-base's with conflict onsets' year averaging at a five-year
  half-life (--kind-set conflict_onset :forget-half-life 5, t158) and
  :up-net-of-downscale in the --kind-set entries of banking crises,
  conflict onsets, coups, violence surges and war onsets (t159, t160).
  t157-base's (twenty-second note to L1): t150-base's with banking's theory offset outside the JST panel only
  (--theory-outside-panel, t156) and inflation crises' year country rows
  recalibrated by a rolling intercept after the run
  (--recalibrate-intercept inflation_crisis, t157-recal). t150-base's
  (twenty-first note to L1): t149-base's with conflict and war onsets known at UCDP's annual
  release (--release-calendar conflict_onset,war_onset, t150). t149-base's
  (twentieth note to L1):
  t140-base's with violence surges' averaging at a ten-year half-life
  (--kind-set violence_surge :forget-half-life 10, t149). t140-base's
  (nineteenth note to L1):
  t137-base's with currency crises' theory stocks decaying from known
  onsets and their nodes' averaging at a ten-year half-life (--theory-decay
  ...,currency_crisis, --kind-set currency_crisis :forget-half-life 10,
  t140). t137-base's (eighteenth note to L1):
  t136-base's with coups' and inflation crises' theories reading their
  legacy stocks against time since the kind's last known onset
  (--theory-decay coup,inflation_crisis, t137). t136-base's (seventeenth note to L1):
  t133-base's with market crashes' quarter nodes reading the world's
  stress by its direction, the Baa spread and the VIX below their 12-month
  peaks and their 3-month changes (--direction-gauges market_crash
  --direction-at quarter-lead,quarter-w2, t136). t133-base's (sixteenth note to L1):
  t125-base's with growth collapses' year node reading the onset kernels,
  its own and the other kinds', from onsets known by each origin
  (--aftermath-gauges growth_collapse, t133). t125-base's (thirteenth note to L1):
  t124-base's with sovereign defaults' theory on filled inputs (--impute
  inflation_crisis,sovereign_default, t125). t124-base's (twelfth note to L1):
  t120-base's with the global layer's six world drivers for market
  crashes at ten times the default prior precision
  (--global-driver-precision 10, t124). t120-base's (eleventh note to L1):
  t119-base's with fiscal consolidations' theory on the government's
  balance, debt, spread, elections and their literature's other inputs,
  shaped (--kind-theory fiscal_consolidation --shapes fiscal_consolidation,
  t120). t119-base's (tenth note to L1):
  t118-base's with coups' theory on onset history, regional coups and
  their literature's inputs, shaped (--kind-theory coup --shapes coup,
  t119). t118-base's (ninth note to L1):
  t116-base's with inflation crises' theory on the freshest inflation
  read (--kind-theory inflation_crisis@monthly, t117). t116-base's (eighth
  note):
  t111-base's with the global layer for market crashes (--global-theory,
  bnm-1ft), inflation crises' theory on filled inputs (--impute,
  bnm-s6m) and currency crises' re-specified theory with shaped inputs
  (--kind-theory currency_crisis --shapes currency_crisis, bnm-mn8). t111-base's (seventh note):
  t104-base's with the theory offsets of sovereign defaults and inflation
  crises (--kind-theory, bnm-1dw). t104-base's (sixth note): t80-base's with banking's theory offset (--theory-offset, bnm-ris), its
  world funding and reserves (--theory-world true), the year row's ratios
  held through recessions (--recession-hold rows) and banking's frailty
  at rho 0 (--kind-set; bnm-5lr). t80-base's: t51b's command (the
  leak fixes, bnm-56c.23; PWT at 36 months, bnm-h8d; learning at the
  offset mixture, bnm-56c.22) with the flows standardized from a node's
  first resolved outcome (:flow-std-from :resolved, bnm-56c.33), t57's
  climatology learned once (:clim-learn :current, bnm-56c.27) and frailty
  at its default grid (:frailty {}), the three fixes of docs/LEADING.md 4
  (--lag-stale, bnm-x6o; :discount-from :data, bnm-jnw; --gauge-std stable
  and :flow-std :stable, bnm-9fg), the evidence as the joint predictive
  issued per origin (:evidence-at :issue-joint, bnm-e1y), and the leading
  gauges with their priors from theory (--leading, --leading-priors,
  bnm-56c.36), every slow series at its true publication (--real-lags,
  bnm-a1e), rows at risk only where the kind's catalogue rule could date
  an onset (--at-risk catalogue, bnm-96j), the leading gauges standardized
  on their own history (--lead-std history, bnm-11y) and the year node's
  world gauges moving frailty (--frailty-gauges, bnm-v1y), and the
  banking node's credit inputs from the BIS from the December 2003
  origin, each source read once published (--dated-credit, bnm-9vm option
  A); its quarters pooled with `known`.

  Since bnm-7yg.8.3.6 (29 November 2026) every input is read as published
  without a switch (docs/AVAILABILITY.md): the command no longer passes
  --leak-fixes, --pwt-stale, --lag-stale, --real-lags or --release-calendar,
  which are withdrawn; t168-sov-boc and the runs before it reproduce at
  bnm.world-run/last-switched."
  [out end]
  ["--out" out "--without-relations" "true" "--end" (str end) "--known" known
   "--gauge-std" "stable"
   "--leading" "true" "--leading-priors" "true" "--at-risk" "catalogue"
   "--lead-std" "history" "--frailty-gauges" "true" "--dated-credit" "true"
   "--theory-offset" "true" "--theory-world" "true" "--theory-outside-panel" "true" "--recession-hold" "rows"
   "--kind-theory" "sovereign_default,inflation_crisis@monthly,currency_crisis,coup,fiscal_consolidation" "--shapes" "currency_crisis,coup,fiscal_consolidation"
   "--global-theory" "market_crash" "--global-driver-precision" "10" "--impute" "inflation_crisis,sovereign_default"
   "--aftermath-gauges" "growth_collapse"
   "--direction-gauges" "market_crash" "--direction-at" "quarter-lead,quarter-w2"
   "--theory-decay" "coup,inflation_crisis,currency_crisis"
   "--set" "{:learn-offsets :mixture :flow-std-from :resolved :clim-learn :current :frailty {} :discount-from :data :flow-std :stable :evidence-at :issue-joint}"
   "--kind-set" "{\"banking_crisis\" {:frailty {:rhos [0.0]} :up-net-of-downscale true} \"currency_crisis\" {:forget-half-life 10} \"violence_surge\" {:forget-half-life 10 :up-net-of-downscale true} \"conflict_onset\" {:forget-half-life 5 :up-net-of-downscale true} \"coup\" {:up-net-of-downscale true} \"war_onset\" {:up-net-of-downscale true}}"
   "--recalibrate-intercept" "inflation_crisis"
   "--theory-half-life" "sovereign_default:10" "--theory-half-life-level" "sovereign_default"
   "--sovereign-catalogue" "boc"
   "--at-risk-published" "true" "--at-risk-train-published" "inflation_crisis,fiscal_consolidation"
   "--market-rerank" "true"])

(defn command-line
  "The shell command a manifest records for bnm.world-run `args`; an
  argument with a space or quote is single-quoted, so `manifest-args`
  reads it back as one."
  [args]
  (str "jolt -A:tools -M -m bnm.world-run "
       (str/join " " (for [a args]
                       (if (re-find #"[\s'\"]" a)
                         (str "'" (str/replace a "'" "'\\''") "'")
                         a)))))

(defn- shell-words
  "The words of `s`, split at spaces, a single-quoted span one word (and
  '\\'' a quote inside it, as `command-line` writes); nil on an unclosed
  quote."
  [s]
  (loop [cs (seq s) word nil words [] quoted false]
    (let [c (first cs)]
      (cond
        (nil? cs) (when-not quoted (cond-> words word (conj word)))
        quoted (if (= c \') (recur (next cs) word words false) (recur (next cs) (str word c) words true))
        (= c \') (recur (next cs) (or word "") words true)
        (= c \\) (recur (nnext cs) (str word (second cs)) words false)
        (= c \space) (recur (next cs) nil (cond-> words word (conj word)) false)
        :else (recur (next cs) (str word c) words false)))))

(defn manifest-args
  "The bnm.world-run arguments of a manifest's :command, its --out
  replaced by `out`: an issue is rerun with its own command, whatever the
  base's command is now."
  [command out]
  (let [[_ rest] (re-matches #"jolt -A:tools -M -m bnm\.world-run (.*)" (str command))
        args (some-> rest shell-words)
        i (.indexOf (vec args) "--out")]
    (when (or (nil? args) (neg? i) (odd? i) (>= (inc i) (count args)))
      (throw (ex-info (str "bnm.ledger: cannot rerun the command " (pr-str command) "; refusing") {:command command})))
    (assoc (vec args) (inc i) out)))

(defn- benchmarks-at
  "{[kind scale place origin] {:clim :last12 :share :rate :persist :pers
  :wclim}} for the issue's country rows, from what was known at the
  origin."
  [dir kind cat at]
  (into {} (for [[scale rs] (bm/kind-benchmarks dir cat)
                 r rs :when (= (:t r) (at scale))
                 :let [h (wl/origin-history cat (:place r) (:t r))]]
             [[kind scale (:place r) (:t r)]
              {:clim (:clim r) :last12 (:last12 r) :share (:share r) :rate (:rate r) :persist (:persist r)
               :pers (:pers h) :wclim (:clim h)}])))

(defn run-kinds [run-dir]
  (sort (filter #(.exists (io/file (str run-dir "/" % "/forecasts.tsv"))) (keys kinds/tiers))))

(defn build-rows
  "Every kind's issue rows from the run in `run-dir`, with the benchmarks."
  [run-dir cats ks {:keys [end issue-month]}]
  (vec (mapcat (fn [k]
                 (let [parsed (map parse-line (str/split-lines (slurp (str run-dir "/" k "/forecasts.tsv"))))
                       rs (issue-rows k parsed {:end end :issue-month issue-month})
                       at (into {} (for [r rs] [(:scale r) (:origin r)]))
                       bms (benchmarks-at (str run-dir "/" k) k (cats k) at)]
                   (sort-by (juxt #(.indexOf [:quarter-lead :quarter-w2 :year :half-decade] (:scale %)) :place)
                            (map #(merge % (bms [k (:scale %) (:place %) (:origin %)])) rs))))
               ks)))

(defn read-manifest [id] (read-string (slurp (str ledger-dir id "/manifest.edn"))))

(defn check-issue
  "Refuses an issue not registered, or with a file not as registered."
  [id]
  (let [{:keys [files]} (or (issued id)
                            (throw (ex-info (str "bnm.ledger: " id " is not a registered issue; refusing") {:issue id})))]
    (doseq [[n sha] files] (check-file (str ledger-dir id "/" n) sha))
    (let [m (read-manifest id)]
      (doseq [[n sha] (:files m)]
        (when-not (= sha (get files n))
          (throw (ex-info (str "bnm.ledger: the manifest's hash of " n " is not the registered one; refusing") {:file n})))))
    true))

(defn installed-jolt
  "The installed jolt's version, as `jolt --version` prints it."
  ([] (installed-jolt sh/sh))
  ([sh] (str/trim (str (:out (sh "jolt" "--version"))))))

(def port-tolerance
  "A port's bound: every number within this of the registered one,
  relative to max(1, |x|) (thirtieth note to L1)."
  1e-9)

(defn close-text
  "{:rows :max-diff} when `got` is `expected` up to arithmetic: the same
  lines, every text cell identical and every number within
  `port-tolerance` relative to max(1, |x|); refuses otherwise, naming the
  first difference."
  [expected got]
  (let [as (str/split-lines expected) bs (str/split-lines got)
        refuse (fn [why] (throw (ex-info (str "bnm.ledger: not a port: " why "; refusing") {})))]
    (when-not (= (count as) (count bs)) (refuse (str (count bs) " lines, not " (count as))))
    (reduce (fn [acc [i a b]]
              (let [xs (str/split a #"\t" -1) ys (str/split b #"\t" -1)]
                (when-not (= (count xs) (count ys)) (refuse (str "line " (inc i) " has " (count ys) " cells, not " (count xs))))
                (reduce (fn [acc [x y]]
                          (if (= x y)
                            acc
                            (let [dx (parse-double x) dy (parse-double y)]
                              (when-not (and dx dy) (refuse (str "line " (inc i) ": " (pr-str x) " became " (pr-str y))))
                              (let [d (/ (Math/abs (- (double dx) (double dy))) (max 1.0 (Math/abs (double dx))))]
                                (when (> d port-tolerance) (refuse (str "line " (inc i) ": " x " became " y)))
                                (update acc :max-diff max d)))))
                        acc (map vector xs ys))))
            {:rows (dec (count as)) :max-diff 0.0}
            (map vector (range) as bs))))

(defn tag-of "The version tag of a jolt version string: \"jolt v0.8.32\" -> \"v0.8.32\"." [version]
  (last (str/split (str version) #" ")))

;; A toolchain is what runs the code besides the code: the installed jolt and
;; every dependency's pin. A port is to a toolchain, so a dependency bumped is
;; ported like a jolt upgrade (thirtieth note to L1).

(defn deps-pins
  "{lib pin} of a deps map: a git dependency's sha, a maven one's version, a
  local one's root."
  [deps]
  (into (sorted-map)
        (for [[lib coord] deps]
          [lib (or (:git/sha coord) (:mvn/version coord) (:local/root coord))])))

(defn- deps-pins-of
  "Pins of `deps`, whether already pins or deps coordinates."
  [deps]
  (when deps
    (into (sorted-map) (for [[lib v] deps] [lib (if (map? v) (get (deps-pins {lib v}) lib) v)]))))

(defn installed-toolchain
  "{:jolt :deps} of this checkout: the installed jolt and deps.edn's pins."
  []
  {:jolt (str/trim (str (:out (sh/sh "jolt" "--version"))))
   :deps (deps-pins (:deps (read-string (slurp "deps.edn"))))})

(defn- as-toolchain
  "`tc` as {:jolt :deps}: a bare jolt version runs on `own-deps`."
  [tc own-deps]
  (if (map? tc) tc {:jolt tc :deps own-deps}))

(defn toolchain-key
  "The key a port to `tc` is registered under, beside a reference made on
  `own-deps`: the jolt version alone when the pins are the same (as ports
  were keyed before), else the jolt and a hash of the pins."
  [tc own-deps]
  (let [{:keys [jolt deps]} (as-toolchain tc own-deps)]
    (if (or (nil? own-deps) (= (deps-pins-of deps) (deps-pins-of own-deps)))
      jolt
      (str jolt " +deps " (subs (sfc/sha256-hex (.getBytes (pr-str (deps-pins-of deps)) "UTF-8")) 0 10)))))

(defn key-tag
  "The directory name of a port's key: \"jolt v0.8.33\" -> \"v0.8.33\",
  \"jolt v0.8.33 +deps 0123456789\" -> \"v0.8.33+deps-0123456789\"."
  [k]
  (let [[_ v h] (re-matches #"\S+ (\S+)(?: \+deps (\S+))?" (str k))]
    (if h (str v "+deps-" h) (or v (tag-of k)))))

(def ports-dir "registered/ledger-ports/")

(defn port-path [issue k] (str ports-dir issue "/" (key-tag k) "/forecasts.tsv"))

(def ports
  "Registered ports of issues to later toolchains (thirtieth note to L1):
  {issue {toolchain-key {:forecasts SHA-256 :max-diff d}}}, written by
  `bnm.ledger port --issue X` beside the issue, never in place of it."
  {"2026-Q4-r3" {"jolt v0.8.32" {:forecasts "6b65438e31a6e0a65a46d7e8bac27e702e8fddaa181077336b1bfde27f0655fd"
                                 :max-diff 4.36652380919611E-11}}})

(defn reference-for
  "{:path :sha} of what issue `prev` must reproduce on `tc`, the installed
  toolchain ({:jolt :deps}, or a bare jolt version on the manifest's
  pins): its registered forecasts.tsv on the toolchain its manifest records,
  else its registered port to `tc`; refuses with neither."
  ([prev manifest tc] (reference-for prev manifest tc {:issued issued :ports ports}))
  ([prev manifest tc {:keys [issued ports]}]
   (let [own (deps-pins-of (:deps manifest))
         tc (as-toolchain tc own)
         k (toolchain-key tc own)]
     (cond (= k (:jolt manifest))
           {:path (str ledger-dir prev "/forecasts.tsv") :sha (get-in issued [prev :files "forecasts.tsv"])}
           (get-in ports [prev k])
           {:path (port-path prev k) :sha (get-in ports [prev k :forecasts])}
           :else
           (throw (ex-info (str "bnm.ledger: " prev " was issued on " (:jolt manifest) " and this is " k
                                ": port it first (jolt -A:tools -M -m bnm.ledger port --issue " prev "); refusing")
                           {:issue prev :toolchain tc}))))))

(defn repro-script
  "The script issue `prev`'s own commit runs (twenty-ninth and thirtieth
  notes to L1): that commit's bnm.ledger/reproduce on the archived inputs,
  with the manifest's command, against `expected` (a path in the issuing
  checkout at `repo`). :reproduce prints REPRODUCED and the summary; :port
  also writes the text to `out` and prints PORTED, a mismatch included
  (the stray-read and archive checks come before it)."
  [prev repo expected mode out]
  (let [dir (str repo "/" ledger-dir prev)
        run (str "ledger-" prev "-repro")
        call (str "(lg/reproduce {:issue " (pr-str prev) " :root " (pr-str (str inputs-root prev)) " :inputs (:inputs m) :expected expected\n"
                  "                 :allowed #(str/starts-with? % run-dir)\n"
                  "                 :run! (fn []\n"
                  "                         (apply wr/-main (lg/manifest-args (:command m) " (pr-str run) "))\n"
                  "                         (let [t (lg/rows->tsv (lg/build-rows run-dir (kinds/catalogues) (lg/run-kinds run-dir)\n"
                  "                                                              {:end (:end m) :issue-month (:issue-month m)})\n"
                  "                                               cols)]\n"
                  (if (= mode :port) (str "                           (spit " (pr-str out) " t)\n") "")
                  "                           t))})")]
    (str "(require '[bnm.ledger :as lg] '[bnm.world-run :as wr] '[bnm.kinds :as kinds] '[clojure.string :as str])\n"
         "(let [m (read-string (slurp " (pr-str (str dir "/manifest.edn")) "))\n"
         "      expected (slurp " (pr-str (str repo "/" expected)) ")\n"
         "      cols (str/split (first (str/split-lines expected)) #\"\\t\")\n"
         "      run-dir " (pr-str (str "data/runs/" run)) "\n"
         (if (= mode :port)
           (str "      r (try " call "\n"
                "             (catch Exception e (if (re-find #\"does not reproduce\" (str (ex-message e))) {:issue " (pr-str prev) " :reproduced false} (throw e))))]\n"
                "  (println \"PORTED\" (pr-str (assoc r :out " (pr-str out) "))))\n")
           (str "      r " call "]\n"
                "  (println \"REPRODUCED\" (pr-str r)))\n"))
         "(shutdown-agents)\n")))

(defn parse-summary
  "The summary a run at an issue's commit printed after `tag`
  (REPRODUCED or PORTED), or nil."
  [tag out]
  (some->> (str/split-lines (str out))
           (keep #(second (re-matches (re-pattern (str tag " (\\{.*\\})")) %)))
           last
           read-string))

(defn overlay-deps!
  "The worktree `wt`'s deps.edn with `deps` as its :deps, the rest its own."
  [wt deps]
  (let [f (str wt "/deps.edn")]
    (spit f (pr-str (assoc (read-string (slurp f)) :deps deps)))))

(defn run-at-commit!
  "Runs `repro-script` for issue `prev` in a temporary worktree at its
  manifest's :code-commit with this checkout's data, on the installed
  jolt and, given `deps`, those dependencies in place of the commit's (a
  port to a toolchain); the worktree is removed after, pass or fail.
  Returns the summary printed after `tag`; refuses without one."
  [prev {:keys [sh repo manifest tmp deps write-deps!] :or {write-deps! overlay-deps!}} script-text tag]
  (let [commit (:code-commit manifest)
        wt (str (str/replace (str tmp) #"/+$" "") "/bnm-ledger-" prev)
        script (str wt "-run.clj")
        ok (fn [{:keys [exit err]} what]
             (when-not (zero? (long exit))
               (throw (ex-info (str "bnm.ledger: " what " failed: " err) {:issue prev}))))]
    (when-not commit (throw (ex-info (str "bnm.ledger: " prev "'s manifest names no :code-commit; refusing") {:issue prev})))
    (sh "git" "worktree" "remove" "--force" wt)
    (sh "rm" "-rf" (str repo "/data/runs/ledger-" prev "-repro"))
    (ok (sh "git" "worktree" "add" "--detach" wt commit) (str "a worktree at " commit))
    (try
      (ok (sh "ln" "-s" (str repo "/data") (str wt "/data")) "linking the data")
      (when deps (write-deps! wt deps))
      (spit script script-text)
      (println "rerunning" prev "at its own commit" commit "on" (str inputs-root prev))
      (let [{:keys [out err]} (sh "jolt" "-A:tools" "-M" script :dir wt)
            r (parse-summary tag out)
            log (str repo "/data/runs/ledger-" prev "-repro.log")]
        (when-not r
          (try (spit log (str out "\n" err)) (catch Exception _ nil))
          (throw (ex-info (str "bnm.ledger: rerunning " prev " at its own commit " commit " failed; refusing: "
                               (or (first (filter #(str/includes? % "bnm.ledger:") (str/split-lines (str err "\n" out))))
                                   (str/join " " (take-last 3 (str/split-lines (str err out)))))
                               " (output in " log ")")
                          {:issue prev :commit commit})))
        (assoc r :at-commit commit))
      (finally (sh "git" "worktree" "remove" "--force" wt)))))

(defn- defaults [prev]
  (let [manifest (read-manifest prev)
        tc (installed-toolchain)
        deps (:deps (read-string (slurp "deps.edn")))]
    (cond-> {:sh sh/sh :repo (.getCanonicalPath (io/file ".")) :manifest manifest :check check-issue
             :tmp (System/getProperty "java.io.tmpdir") :jolt (:jolt tc) :toolchain tc}
      ;; the commit runs on this checkout's pins when they differ from its own
      (and (:deps manifest) (not= (deps-pins-of (:deps manifest)) (:deps tc))) (assoc :deps deps))))

(defn reproduce-at-commit!
  "Reruns registered issue `prev` at its own commit on the installed jolt
  (twenty-ninth and thirtieth notes to L1) and refuses unless it gives its
  reference (`reference-for`) byte for byte. Returns the summary with the
  reference's hash, the columns and the commit."
  ([prev] (reproduce-at-commit! prev (defaults prev)))
  ([prev {:keys [check manifest jolt toolchain reference] :as opts}]
   (check prev)
   (let [{:keys [path sha]} (or reference (reference-for prev manifest (or toolchain jolt)))
         _ (when-not reference (check-file path sha))
         r (run-at-commit! prev opts (repro-script prev (:repo opts) path :reproduce nil) "REPRODUCED")]
     (when-not (:reproduced r)
       (throw (ex-info (str "bnm.ledger: does not reproduce " prev " at its own commit " (:at-commit r) "; refusing") {:issue prev})))
     (assoc r :forecasts sha :reference path :jolt jolt
            :columns (or (:columns opts) (str/split (first (str/split-lines (slurp path))) #"\t"))))))

(defn port-issue!
  "Ports issue `prev` to the installed toolchain (thirtieth note to L1):
  reruns it at its own commit on its archive, on this checkout's pins,
  checks the text against its registered forecasts with `close-text`,
  writes it beside the issue (`port-path`) and prints what to register in
  `ports`."
  [prev]
  (let [{:keys [manifest toolchain check repo] :as opts} (defaults prev)
        k (toolchain-key toolchain (deps-pins-of (:deps manifest)))
        path (port-path prev k)
        out (str repo "/data/runs/ledger-" prev "-port.tsv")]
    (check prev)
    (when (= k (:jolt manifest)) (throw (ex-info (str "bnm.ledger: " prev " was issued on " k "; nothing to port") {})))
    (when (or (get-in ports [prev k]) (.exists (io/file path)))
      (throw (ex-info (str "bnm.ledger: " prev " is already ported to " k " (" path "); a port is never redone") {})))
    (io/delete-file out true)
    (run-at-commit! prev opts (repro-script prev repo (str ledger-dir prev "/forecasts.tsv") :port out) "PORTED")
    (let [text (slurp out)
          {:keys [rows max-diff]} (close-text (slurp (str ledger-dir prev "/forecasts.tsv")) text)]
      (io/make-parents path)
      (spit path text)
      (let [sha (sfc/sha256-file path)]
        (println "ported" prev "to" k ":" rows "rows, largest difference" max-diff)
        (println "register in bnm.ledger/ports:")
        (prn {prev {k {:forecasts sha :max-diff max-diff}}})
        {:path path :forecasts sha :max-diff max-diff}))))

;; --- issuing ---------------------------------------------------------------------

(def readme
  "# Forward ledger issue %s

Forecasts issued on %s by the frozen base (the world without relations;
base of record %s) for every kind, place and window at each scale's
latest origin at or before %s, from the data on disk at the issue date.
The registration is in docs/PHASE-CHANGES.md (\"Registered, 11 November
2026: the forward ledger\", and its amendment L1). manifest.edn pins the
code commit, the command, every input's SHA-256 (the inputs are archived
read-only in data/ledger-inputs/%s/), the inputs that changed since the
previous issue, and the check that this code reproduces the previous
issue on its own archived inputs.%s

**These files must never be edited, reformatted or regenerated.** Nothing
is refit between issue and outcome. The scorer (tools/bnm/ledger.clj,
`score`) reads them from here and refuses any whose SHA-256 is not the
one registered in bnm.ledger/issued; the test suite hashes them too
(test/bnm/ledger_test.clj). Scores are written once, under scores/.

| file | bytes | SHA-256 |
|---|---|---|
%s
forecasts.tsv: one row per kind, scale and place. origin is a month
(year x 12 + month - 1), the window is (lo, hi] in months, opened is true
when the window opened before the issue date (those rows are for the
record and are not counted). p is the base's probability of an onset in
the window; clim, last12, share, rate and persist are the benchmarks'
probabilities and pers and wclim the watch list's persistence and
climatology scores, all from what was known at the origin (country rows
only).

To check by hand:

    shasum -a 256 registered/ledger/%s/*
")

(def base-code
  "The commit whose code the base of record runs on: t192-rerank reproduces
  byte for byte on every kind at a1bfd89, market crashes' year country rows
  re-ranked (4 December 2026, the same 69 inputs). Before it t191-split reproduced
  byte for byte on every kind at e4fb047, scored at risk as published and
  learning per kind (4 December 2026, the same 69 inputs). Before it t189-fp reproduced
  byte for byte on every kind at 2a95be9, banking's recession flag on first
  prints (4 December 2026, reading 69 inputs). Before it t186-clip reproduced
  byte for byte on every kind at ea89bbd, the leak fixes and the watch
  list's edition-aware history (3 December 2026). Before it t182-rel reproduced
  byte for byte on every kind, reading the same 67 inputs, at 272dcdb,
  with NMC 7.0 read after June 2026 and the 2026 year limits lifted
  (2 December 2026; at 4e3f0be on augur v0.27.0, at bd8674e after the
  streamlining, first at 2fffe8b). Issues run from a commit whose code,
  bnm.ledger itself aside, is that commit's."
  "a1bfd89")

(def ledger-path "The issuing tool: not the base's model code." "tools/bnm/ledger.clj")

(def base-jolt
  "The jolt the base files were made on: 2026-Q4-r4 reproduced t182-rel on
  v0.8.32 with no row differing (thirtieth note to L1)."
  "jolt v0.8.32")

(def base-toolchain
  "The toolchain the base files were made on: `base-jolt` and the pins of
  `base-code`'s deps.edn."
  {:jolt base-jolt
   :deps {'io.github.jlt-commons/augur "f1b03680dbc1530a9fa5a47914a0816a48d3f13f"
          'io.github.jlt-commons/dodeca "20b01f749d8789ae5d6a6756649a2278d240199d"}})

(def base-ports
  "The base's forecasts ported to later toolchains (thirtieth note to L1):
  {toolchain-key {kind SHA-256}}, under data/runs/<base>@<key-tag>/,
  written by `bnm.ledger port --base true`."
  {})

(defn base-reference
  "{:dir :files} the issue's base check compares with on `tc`, the
  installed toolchain ({:jolt :deps}, or a bare jolt version on the base's
  pins): the base's own files on `made-on`, else its registered port;
  refuses with neither."
  ([tc] (base-reference tc base-toolchain base-ports))
  ([tc made-on ported]
   (let [made-on (as-toolchain made-on (:deps base-toolchain))
         tc (as-toolchain tc (:deps made-on))
         k (toolchain-key tc (:deps made-on))]
     (cond (= k (:jolt made-on)) {:dir (str "data/runs/" base) :files base-files}
           (ported k) {:dir (str "data/runs/" base "@" (key-tag k)) :files (ported k)}
           :else (throw (ex-info (str "bnm.ledger: the base files were made on " (:jolt made-on) " and its pins, and this is "
                                      k ": port them first (jolt -A:tools -M -m bnm.ledger port --base true); refusing")
                                 {:toolchain tc}))))))

(defn base-code-check
  "Refuses an issue whose code (`code-diff`, git's names of the files under
  `code-paths` that differ from `base-code`) is not the base's, bnm.ledger
  aside: the forward ledger issues the base of record, never a reading it
  was not built on. deps.edn may differ in its pins alone, to a toolchain
  the base is ported to (or being ported to, `porting?`): `base-edn` and
  `head-edn` are deps.edn at `base-code` and here."
  ([code-diff] (base-code-check code-diff nil))
  ([code-diff {:keys [base-edn head-edn toolchain base-ports porting?] :or {base-ports base-ports}}]
   (let [differing (remove #{ledger-path} (filter seq (str/split-lines (or code-diff ""))))
         deps? (some #{"deps.edn"} differing)
         others (remove #{"deps.edn"} differing)]
     (when (or (seq others) (and deps? (nil? head-edn)))
       (throw (ex-info (str "bnm.ledger: the code is not the base's (" base "): issue from a worktree at " base-code
                            " until a new base is chosen; differing: " (str/join " " (take 5 differing)))
                       {:base-code base-code})))
     (when deps?
       (when (not= (dissoc base-edn :deps) (dissoc head-edn :deps))
         (throw (ex-info "bnm.ledger: deps.edn differs from the base's beyond its pins; refusing" {})))
       (when-not porting?
         (base-reference toolchain base-toolchain base-ports)))
     nil)))

(defn- deps-edn-at
  "deps.edn at `commit` as data."
  [commit]
  (read-string (git "show" (str commit ":deps.edn"))))

(defn- code-check!
  "base-code-check on this checkout, `porting?` when porting the base."
  [porting?]
  (base-code-check (apply git "diff" "--name-only" base-code "HEAD" "--" (remove #{"test"} code-paths))
                   {:base-edn (deps-edn-at base-code) :head-edn (read-string (slurp "deps.edn"))
                    :toolchain (installed-toolchain) :porting? porting?}))

(defn issue!
  [{:keys [issue quarter date run]}]
  (let [id (or issue quarter)
        quarter (issue-quarter id)
        dir (str ledger-dir id)
        end (quarter-end quarter)
        issue-month (check-issue-date quarter date)
        run (or run (str "ledger-" id))
        run-dir (str "data/runs/" run)
        archive (str inputs-root id)]
    (when (.exists (io/file dir)) (throw (ex-info (str dir " exists; an issue is never redone") {:dir dir})))
    (let [dirty (apply git "status" "--porcelain" "--" code-paths)]
      (when (seq dirty) (throw (ex-info (str "bnm.ledger: commit the code first:\n" dirty) {}))))
    (code-check! false)
    (let [commit (git "rev-parse" "HEAD")
          prev (previous-issue issued id)
          repro (when prev (reproduce-at-commit! prev))
          ;; twenty-ninth note: baselines are never filled from code other than the issue's own
          _ (when-let [missing (when repro (seq (remove (set (:columns repro)) columns)))]
              (throw (ex-info (str "bnm.ledger: " prev " lacks columns this code writes " (vec missing) "; refusing") {:missing missing})))
          _ (when repro (println "reproduced" prev "byte for byte:" (:lines repro) "lines"))
          before (hashes inputs)
          args (command run end)
          _ (println "running the base:" (command-line args))
          ;; the run and the catalogues the benchmarks read, both recorded
          [cats opened] (recording (fn [] (apply wr/-main args) (kinds/catalogues)))
          stray (remove (fn [f] (or (some #{f} inputs) (str/starts-with? f run-dir)
                                    (not (.exists (io/file f)))))
                        opened)
          after (hashes inputs)]
      (when (seq stray) (throw (ex-info (str "bnm.ledger: the run read files not in bnm.ledger/inputs: " (vec stray)) {:files stray})))
      (when (not= before after) (throw (ex-info "bnm.ledger: an input changed during the run" {:before before :after after})))
      (let [ks (run-kinds run-dir)
            _ (when (not= (set ks) (set (keys kinds/tiers)))
                (throw (ex-info (str "bnm.ledger: the run's kinds " (vec ks) " are not the base's") {:kinds ks})))
            base-check (if (= before base-inputs)
                         (let [{bdir :dir bfiles :files} (base-reference (installed-toolchain))
                               shas (check-base bdir bfiles)
                               rp (into (sorted-map)
                                        (for [k ks]
                                          [k (reproduction (str/split-lines (slurp (str bdir "/" k "/forecasts.tsv")))
                                                           (str/split-lines (slurp (str run-dir "/" k "/forecasts.tsv"))) base-end)]))]
                           (when (some (comp pos? :differing) (vals rp))
                             (throw (ex-info (str "bnm.ledger: the run does not reproduce " base " on its own inputs: " rp) {:reproduction rp})))
                           {:base base :through base-end :kinds rp :base-files shas :base-dir bdir})
                         {:base base :not-checked "the inputs are not the ones the base was built on"})
            rows (build-rows run-dir cats ks {:end end :issue-month issue-month})
            archived (archive! archive inputs)
            _ (when (not= archived before) (throw (ex-info "bnm.ledger: an input changed while it was archived" {})))
            _ (io/make-parents (str dir "/x"))
            _ (spit (str dir "/forecasts.tsv") (rows->tsv rows))
            fsha (sfc/sha256-file (str dir "/forecasts.tsv"))
            files {"forecasts.tsv" fsha}
            prev-inputs (when prev (:inputs (read-manifest prev)))
            manifest {:issue id :quarter quarter :issued date :base base :model "the world without relations"
                      :code-commit commit
                      :command (command-line args)
                      :jolt (str/trim (:out (sh/sh "jolt" "--version")))
                      :deps (:deps (read-string (slurp "deps.edn")))
                      :end end :issue-month issue-month
                      :origins (into (sorted-map) (for [s [:quarter-lead :quarter-w2 :year :half-decade]] [s (latest-origin s end)]))
                      :inputs before
                      :inputs-dir archive
                      :previous (when repro (select-keys repro [:issue :reproduced :inputs-dir :lines :forecasts :reference :jolt :at-commit]))
                      :data-changes (when prev (data-changes prev-inputs before))
                      :reproduces base-check
                      :rows (count rows) :kinds (vec ks)
                      :files files
                      :rule "never edited; nothing refit between issue and outcome; scored once"}
            _ (spit (str dir "/manifest.edn") (with-out-str (clojure.pprint/pprint manifest)))
            msha (sfc/sha256-file (str dir "/manifest.edn"))
            size (fn [f] (.length (io/file (str dir "/" f))))
            table (apply str (for [[f sha] (sort (assoc files "manifest.edn" msha))]
                               (format "| %s | %d | %s |\n" f (size f) sha)))
            note ""]
        (spit (str dir "/README.md") (format readme id date base quarter id note table id))
        (println "wrote" dir (count rows) "rows;" (size "forecasts.tsv") "bytes")
        (when prev (println "data changed since" prev ":" (count (:data-changes manifest)) "inputs"))
        (println "register in bnm.ledger/issued:")
        (prn {id {:files (assoc files "manifest.edn" msha) :role :primary}})
        {:dir dir :rows (count rows) :forecasts fsha :manifest msha :files files}))))

;; --- scoring ---------------------------------------------------------------------

(defn published?
  "Whether the windows of `rows` ({:place :origin :hi}, one kind and
  scale) are published by month `now`: they have closed, and the
  catalogue covers the window's end at every place it follows past the
  origin (covered through a month at or after it). Places it stopped
  following before the origin are left out (amendment L1)."
  [cat rows now]
  (let [through (:through cat)
        followed (filter #(when-let [t (get through (:place %))] (>= t (:origin %))) rows)]
    (boolean (and (seq rows) (every? #(< (:hi %) now) rows) (seq followed)
                  (every? #(>= (get through (:place %)) (:hi %)) followed)))))

(defn check-kinds
  "The kinds to score: `requested`, or `all` the issue holds; refuses a
  kind the issue does not hold."
  [requested all]
  (let [ks (or (seq requested) all)
        missing (remove (set all) ks)]
    (when (seq missing)
      (throw (ex-info (str "bnm.ledger: " (vec missing) " not in the issue, which holds " (vec all) "; refusing") {:kinds missing})))
    (vec ks)))

(defn ever-committed?
  "Whether `path` was ever committed in the git repository at `repo`."
  [repo path]
  (boolean (seq (str/trim (:out (sh/sh "git" "-C" (str repo) "log" "--all" "--format=%H" "--" path))))))

(defn check-unscored
  "`kinds` when none is scored yet at `scale` of `issue`; refuses one
  registered in `scored`, with its score file on disk, or with the file
  ever committed (so deleting it does not allow a rescore)."
  [{:keys [scored issue scale kinds path-of repo]}]
  (let [done (filter (fn [k] (or (contains? scored [issue scale k])
                                 (.exists (io/file (str repo "/" (path-of k))))
                                 (ever-committed? repo (path-of k))))
                     kinds)]
    (when (seq done)
      (throw (ex-info (str "bnm.ledger: already scored " (vec done) " (registered, on disk or committed once); an issue is scored once")
                      {:kinds done})))
    (vec kinds)))

(def sources [:p :pers :wclim :last12])
(def benches [:clim :last12 :share :rate :persist])

(defn score-cell
  "One kind and scale's scored rows ({:place :y :hard :p ...}): n,
  onsets, mean losses, skill against each benchmark on the rows it has,
  and top-`k` recall for each ranking source, hard and all rows."
  [rows {:keys [k]}]
  (let [mean (fn [xs] (when (seq xs) (/ (reduce + xs) (double (count xs)))))
        loss-of (fn [loss key] (mean (for [r rows :when (some? (key r))] (loss (double (key r)) (:y r)))))
        recall (fn [rs s] (let [{:keys [hits pos]} (wl/cell-hits (map s rs) (map :y rs) k)]
                            (when (pos? pos) (/ hits pos))))]
    {:n (count rows)
     :onsets (count (filter :y rows))
     :n-of (into {} (for [b benches] [b (count (filter #(some? (b %)) rows))]))
     :brier (into {} (for [s (cons :p benches)] [s (loss-of bm/brier s)]))
     :log (into {} (for [s (cons :p benches)] [s (loss-of bm/log-loss s)]))
     :skill (into {} (for [[nm loss] [[:brier bm/brier] [:log bm/log-loss]]]
                       [nm (into {} (for [b benches] [b (bm/skill rows :p b loss)]))]))
     :recall (let [hard (filterv :hard rows)]
               {:hard (into {} (for [s sources] [s (recall hard s)]))
                :all (into {} (for [s sources] [s (recall rows s)]))})}))

(defn issue-options
  "The bnm.world-run options of an issue's manifest :command."
  [command]
  (wr/options (manifest-args command "x")))

(defn issue-catalogues
  "The catalogues issue `command` was run on (bnm.world-run/
  run-catalogues): under --at-risk catalogue (t71-stack, bnm-96j) each
  kind's rule for when it can date an onset, so the issue is scored on the
  rows its base is scored on."
  [command]
  (wr/run-catalogues (issue-options command)))

(defn score-rows
  "The rows of one kind (`rows`, {:place :origin :lo :hi}) its catalogue
  `cat` scores: at risk and covered (bnm.lattice-banking/onset-in?, as the
  base is scored), with :y and :hard (no onset in the ten years to the
  origin)."
  [cat rows]
  (vec (keep (fn [{:keys [place origin lo hi] :as r}]
               (let [y (#'lb/onset-in? cat place origin lo hi)]
                 (when (some? y)
                   ;; PIT 4: no onset published in the ten years
                   (assoc r :y y :hard (not (bm/ten-years? cat place origin))))))
             rows)))

(defn- today-month []
  (date-month (str/trim (:out (sh/sh "date" "+%Y-%m-%d")))))

(defn issue-forecasts
  "Issue `id`'s rows, with the baselines of its :supplement merged in."
  [id]
  (let [rows (tsv->rows (slurp (str ledger-dir id "/forecasts.tsv")))
        sup (some-> (:supplement (issued id)) (#(tsv->rows (slurp (str ledger-dir %)))))
        by (into {} (for [r sup] [[(:kind r) (:scale r) (:place r) (:origin r)] (dissoc r :kind :scale :place :origin)]))]
    (mapv #(merge % (by [(:kind %) (:scale %) (:place %) (:origin %)])) rows)))

(def row-keys [:place :origin :lo :hi :p :y :hard :clim :last12 :share :rate :persist :pers :wclim])

(defn score!
  [{:keys [issue quarter scale kinds k]}]
  (let [id (or issue quarter)
        _ (check-issue id)
        scale (keyword scale)
        k (or k 10)
        dir (str ledger-dir id)
        rows (filterv #(and (= scale (:scale %)) (= 3 (count (:place %))) (not (:opened %))) (issue-forecasts id))
        _ (when (empty? rows) (throw (ex-info (str "bnm.ledger: " id " has no counted " (name scale) " rows") {})))
        all-ks (sort (distinct (map :kind rows)))
        ks (check-kinds (some-> kinds (str/split #",")) all-ks)
        rel (fn [kd] (str dir "/scores/" (name scale) "/" kd ".edn"))
        _ (check-unscored {:scored scored :issue id :scale scale :kinds ks :path-of rel :repo "."})
        cats (issue-catalogues (:command (read-manifest id)))
        now (today-month)
        by-kind (group-by :kind rows)
        unpublished (remove #(published? (cats %) (by-kind %) now) ks)]
    (when (seq unpublished)
      (throw (ex-info (str "bnm.ledger: outcomes not yet published for " (vec unpublished) "; refusing") {:kinds unpublished})))
    (doseq [kd ks
            :let [cat (cats kd)
                  scored-rows (score-rows cat (by-kind kd))
                  res (assoc (score-cell scored-rows {:k k}) :kind kd :scale scale :issue id :scored-month now :k k
                             :unscored (- (count (by-kind kd)) (count scored-rows))
                             :rows (mapv #(select-keys % row-keys) scored-rows))]]
      (io/make-parents (rel kd))
      (spit (rel kd) (with-out-str (clojure.pprint/pprint res)))
      (println kd (select-keys res [:n :onsets :unscored :skill :recall]))
      (println "register in bnm.ledger/scored:" (pr-str {[id scale kd] (sfc/sha256-file (rel kd))})))
    (when (every? #(.exists (io/file (rel %))) all-ks)
      (let [rs (map #(read-string (slurp (rel %))) all-ks)
            mean (fn [xs] (let [xs (remove nil? xs)] (when (seq xs) (/ (reduce + xs) (double (count xs))))))
            f (fn [x] (if x (format "%+.4f" (double x)) "  -  "))
            sk (fn [loss] (str/join " / " (for [b benches] (f (mean (map #(get-in % [:skill loss b]) rs))))))
            lines (concat [(format "Issue %s, %s nodes, %d kinds weighed equally, scored at month %d." id (name scale) (count rs) now)
                           (str "Brier skill against " (str/join " / " (map name benches)) ": " (sk :brier))
                           (str "Log skill against " (str/join " / " (map name benches)) ": " (sk :log))]
                          (when (= :year scale)
                            (for [sample [:hard :all]]
                              (format "Top-%d recall, %s rows: base %s  pers %s  clim %s  last12 %s" k (name sample)
                                      (f (mean (map #(get-in % [:recall sample :p]) rs))) (f (mean (map #(get-in % [:recall sample :pers]) rs)))
                                      (f (mean (map #(get-in % [:recall sample :wclim]) rs))) (f (mean (map #(get-in % [:recall sample :last12]) rs)))))))]
        (spit (str dir "/scores/" (name scale) "/pooled.txt") (str (str/join "\n" lines) "\n"))
        (doseq [l lines] (println l))))))

;; --- the claim (amendment L1) ---------------------------------------------------------

(def baselines "The claim's baselines." [:rate :persist :last12])
(def minimum-issues "Year-node issues scored before any claim." 3)

(defn pooled-skill
  "1 - loss(:p) / loss(`bench`) per kind of `cells` ({kind [rows]}), on
  the rows with both, the kinds weighed equally."
  [cells bench loss]
  (let [ss (keep (fn [[_ rows]] (bm/skill rows :p bench loss)) cells)]
    (when (seq ss) (/ (reduce + ss) (double (count ss))))))

(defn- loss-sums
  "[countries {kind [base bench]}]: per kind, each country's summed losses
  over every issue in `issues` ([{kind [rows]}])."
  [issues bench loss]
  (let [by-kind (apply merge-with into issues)
        cs (vec (sort (distinct (for [[_ rs] by-kind r rs] (:place r)))))
        idx (zipmap cs (range))
        n (count cs)]
    [cs (into {} (for [[kd rs] by-kind]
                   (let [a (double-array n) b (double-array n)]
                     (doseq [r rs :when (and (some? (:p r)) (some? (bench r)) (boolean? (:y r)))
                             :let [i (idx (:place r))]]
                       (aset a i (+ (aget a i) (double (loss (double (:p r)) (:y r)))))
                       (aset b i (+ (aget b i) (double (loss (double (bench r)) (:y r))))))
                     [kd [a b]])))]))

(defn- skill-of
  "The kinds' mean skill with country weights `w`; nil with no kind."
  [sums w]
  (let [n (alength w)
        ss (keep (fn [[_ [a b]]]
                   (loop [i 0 la 0.0 lb 0.0]
                     (if (< i n)
                       (let [wi (aget w i)] (recur (inc i) (+ la (* wi (aget a i))) (+ lb (* wi (aget b i)))))
                       (when (pos? lb) (- 1.0 (/ la lb))))))
                 sums)]
    (when (seq ss) (/ (reduce + ss) (double (count ss))))))

(defn interval
  "{:skill :lo :hi}: the pooled skill of :p against `bench` over `issues`
  ([{kind [rows]}]), and its 90% country-cluster bootstrap interval: each
  draw resamples countries with replacement and weighs every row of a
  drawn country, in every issue and kind, by how often it was drawn."
  [issues bench loss {:keys [draws seed]}]
  (let [[cs sums] (loss-sums issues bench loss)
        n (count cs)
        point (skill-of sums (double-array n 1.0))
        rng (java.util.Random. (long seed))
        ds (vec (sort (keep (fn [_]
                              (let [w (double-array n)]
                                (dotimes [_ n] (let [j (.nextInt rng n)] (aset w j (+ 1.0 (aget w j)))))
                                (skill-of sums w)))
                            (range draws))))
        m (count ds)
        q (fn [p] (when (pos? m) (nth ds (min (dec m) (max 0 (long (Math/floor (* p m))))))))]
    {:skill point :lo (q 0.05) :hi (q 0.95)}))

(defn verdict [{:keys [lo hi]}]
  (cond (and lo (pos? lo)) :better (and hi (neg? hi)) :worse :else :undecided))

(defn claim
  "The claim over `issues` ([{kind [scored rows]}], year nodes): Brier and
  log skill against each baseline with its interval and verdict;
  :claimed when there are at least `minimum-issues` and the Brier lower
  end is above 0 against every baseline."
  [issues {:keys [draws seed] :or {draws 2000 seed 1}}]
  (let [res (into {} (for [[nm loss] [[:brier bm/brier] [:log bm/log-loss]]]
                       [nm (into {} (for [b baselines]
                                      (let [iv (interval issues b loss {:draws draws :seed seed})]
                                        [b (assoc iv :verdict (verdict iv))])))]))]
    (assoc res
           :issues (count issues)
           :claimed (boolean (and (>= (count issues) minimum-issues)
                                  (every? #(= :better (get-in res [:brier % :verdict])) baselines))))))

(defn null-claim-rate
  "The interval's size: the share of `sims` outcome sets, each row's y
  drawn from the mean of :p and `bench` (equal expected Brier), on which
  it claims a gain against `bench` (lower end above 0)."
  [issues bench {:keys [sims draws seed]}]
  (let [rng (java.util.Random. (long seed))
        draw (fn [r] (assoc r :y (when (and (some? (:p r)) (some? (bench r)))
                                   (< (.nextDouble rng) (/ (+ (double (:p r)) (double (bench r))) 2.0)))))
        hits (count (filter true?
                            (for [s (range sims)]
                              (let [drawn (mapv (fn [cells] (update-vals cells #(mapv draw %))) issues)
                                    {:keys [lo]} (interval drawn bench bm/brier {:draws draws :seed (+ seed s 1)})]
                                (boolean (and lo (pos? lo)))))))]
    (/ hits (double sims))))

(defn scored-issues
  "{issue [{kind rows}]} of the registered scores at `scale`."
  [scale]
  (let [by (group-by first (for [[[id s kd] _] scored :when (= s scale)] [id kd]))]
    (into (sorted-map)
          (for [[id pairs] by]
            [id (into {} (for [[_ kd] pairs]
                           [kd (:rows (read-string (slurp (str ledger-dir id "/scores/" (name scale) "/" kd ".edn"))))]))]))))

(defn claim!
  [{:keys [scale draws]}]
  (let [scale (keyword (or scale "year"))
        draws (or (some-> draws parse-long) 2000)
        by (scored-issues scale)
        role #(:role (issued %))
        f (fn [x] (if x (format "%+.4f" (double x)) "  -  "))
        show (fn [title ids]
               (let [c (claim (mapv by ids) {:draws draws :seed 1})]
                 (println title (vec ids))
                 (doseq [nm [:brier :log] b baselines :let [{:keys [skill lo hi verdict]} (get-in c [nm b])]]
                   (println (format "  %-5s skill against %-7s %s [%s %s] %s" (name nm) (name b) (f skill) (f lo) (f hi) (name verdict))))
                 c))]
    (let [primary (filter #(= :primary (role %)) (keys by))
          c (show (str "Primary issues scored at the " (name scale) " node (" (count primary) "; a claim needs " minimum-issues "):") primary)]
      (println (if (:claimed c) "Claimed: the base beats rate, persistence and last12 on Brier."
                   "No claim: reported as it falls."))
      (doseq [id (filter #(= :reported (role %)) (keys by))]
        (show (str "Reported, no verdict:") [id])))))

(defn size-check!
  "The interval's size on development data (amendment L1): the base's
  year nodes at year-end origins 2016, 2018 and 2020 as three issues."
  [{:keys [run sims draws]}]
  (let [run (or run base)
        sims (or (some-> sims parse-long) 1000)
        draws (or (some-> draws parse-long) 500)
        cats (kinds/catalogues)
        origins [(+ (* 12 2016) 11) (+ (* 12 2018) 11) (+ (* 12 2020) 11)]
        ks (run-kinds (str "data/runs/" run))
        rows (into {} (pmap (fn [kd] [kd (filterv #(boolean? (:y %))
                                                  (get (bm/kind-benchmarks (str "data/runs/" run "/" kd) (cats kd)) :year))])
                            ks))
        issues (mapv (fn [o] (into {} (for [kd ks] [kd (filterv #(= o (:t %)) (rows kd))]))) origins)
        out (StringBuilder.)
        say (fn [s] (println s) (.append out (str s "\n")))]
    (say (format "Size check of the ledger's claim interval (amendment L1) on %s, year nodes, origins 2016, 2018, 2020 as three issues;" run))
    (say (format "%d kinds, %d country rows; y drawn from the mean of the base's and the baseline's p; %d sets, %d draws each, 90%% interval."
                 (count ks) (reduce + (for [i issues [_ rs] i] (count rs))) sims draws))
    (doseq [b baselines]
      (let [r (null-claim-rate issues b {:sims sims :draws draws :seed 1})]
        (say (format "  against %-7s claims a gain in %.3f of sets (nominal 0.05, limit 0.075): %s" (name b) r
                     (if (<= r 0.075) "passes" "FAILS")))))
    (spit (str "data/runs/" run "/ledger-size-check.txt") (str out))))

(defn port-base!
  "Ports the base's forecasts to the installed toolchain (thirtieth note to
  L1): runs its command through base-end on this code (which must be the
  base's, deps.edn's pins aside), checks each kind with `close-text`
  against the base's files, and prints what to register in `base-ports`."
  []
  (let [tc (installed-toolchain)
        k (toolchain-key tc (:deps base-toolchain))
        out (str base "@" (key-tag k))
        dir (str "data/runs/" out)]
    (code-check! true)
    (when (= k base-jolt) (throw (ex-info (str "bnm.ledger: the base files were made on " k "; nothing to port") {})))
    (when (or (base-ports k) (.exists (io/file dir)))
      (throw (ex-info (str "bnm.ledger: the base is already ported to " k " (" dir "); a port is never redone") {})))
    (check-base (str "data/runs/" base) base-files)
    (apply wr/-main (command out base-end))
    (let [r (into (sorted-map)
                  (for [kind (keys base-files)]
                    [kind (assoc (close-text (slurp (str "data/runs/" base "/" kind "/forecasts.tsv"))
                                             (slurp (str dir "/" kind "/forecasts.tsv")))
                                 :sha (sha256-big (str dir "/" kind "/forecasts.tsv")))]))]
      (println "ported" base "to" k "; largest difference" (apply max (map :max-diff (vals r))))
      (println "register in bnm.ledger/base-ports:")
      (prn {k (update-vals r :sha)})
      r)))

(defn -main [& args]
  (let [[cmd & more] args
        opts (into {} (for [[k v] (partition 2 more)] [(keyword (subs k 2)) v]))]
    (case cmd
      "issue" (issue! (update opts :date #(or % (str/trim (:out (sh/sh "date" "+%Y-%m-%d"))))))
      "score" (score! (update opts :k #(some-> % parse-long)))
      "claim" (claim! opts)
      "size-check" (size-check! opts)
      "port" (if (:base opts) (port-base!) (port-issue! (:issue opts)))
      (throw (ex-info "bnm.ledger: issue, score, claim, size-check or port" {:args args})))
    (shutdown-agents)))
