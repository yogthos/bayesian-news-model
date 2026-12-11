(ns bnm.base
  "The base of record's world: the bnm.world-run command and the inputs it
  reads (docs/LIBRARY.md). bnm.ledger issues from them, and bnm.world
  builds and steps live worlds on them, so there is one of each. The open
  base (open-command, open-inputs, open-kinds) is a second, selected only
  explicitly."
  (:require [clojure.string :as str]))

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

;; --- the open base (docs/OPEN-BASELINE.md, "The open base's command";
;; agreed in review 7 December 2026) ---------------------------------------
;; Selected explicitly (bnm.world/*base* :open, world-step --base open),
;; never by default; t192-rerank's command and inputs above are untouched.

(def open-kinds
  "The eight kinds of the open base: those whose catalogues and inputs are
  open (OPEN-BASELINE, reduced scope)."
  #{"conflict_onset" "war_onset" "coup" "protest_surge" "violence_surge"
    "currency_crisis" "inflation_crisis" "growth_collapse"})

(def open-held
  "Open kinds catalogued (their catalogues feed the others' gauges) but held
  from the stepped world, each with why (review, 9 December 2026)."
  {"growth_collapse" "46.7k deferred rows over permanent interior gaps (9.66 GB step, 10.86 GB forecast) do not fit the worker profile; held until a publisher-backed permanent-gap rule is validated, never by expiry"})

(def open-known
  "The open base's known run: r10-avail-clip's command refitted on the
  overlay (review: option (i)); its manifest and hash are pinned when built."
  "r10-open")

(defn open-command
  "The open base's bnm.world-run arguments: t192-rerank's with deferred
  labels on, the eight open kinds, the open known run, and every option of
  a held kind, of the kind theories (each reads a series not open) and of
  the leading gauges (BAA, the VIX and the US curve not open) dropped."
  [out end]
  ["--out" out "--kinds" (str/join "," (sort open-kinds)) "--without-relations" "true" "--end" (str end)
   "--known" open-known "--gauge-std" "stable" "--at-risk" "catalogue"
   "--political-through" "last-covered"
   "--aftermath-gauges" "growth_collapse"
   "--set" "{:learn-offsets :mixture :flow-std-from :resolved :clim-learn :current :frailty {} :discount-from :data :flow-std :stable :evidence-at :issue-joint :deferred-labels true :learn-at-resolution true :label-when-known true}"
   "--kind-set" "{\"currency_crisis\" {:forget-half-life 10} \"violence_surge\" {:forget-half-life 10 :up-net-of-downscale true} \"conflict_onset\" {:forget-half-life 5 :up-net-of-downscale true} \"coup\" {:up-net-of-downscale true} \"war_onset\" {:up-net-of-downscale true}}"
   "--recalibrate-intercept" "inflation_crisis"
   "--at-risk-published" "true" "--at-risk-train-published" "inflation_crisis"])

(defn open-inputs-of
  "The inputs an overlay's OVERLAY.tsv text holds, every path not absent,
  and the open known run's predictions, built in the overlay rather than
  linked into it: every open world reads them, so a refit known run is a
  world built otherwise."
  [text]
  (conj (vec (for [l (rest (str/split-lines text)) :let [[p how] (str/split l #"\t")] :when (not= "absent" how)] p))
        (str "data/runs/" open-known "/preds.tsv")))

(def ^:dynamic *dir*
  "The directory a world's inputs are read under, for its fingerprint: the
  one the world is stepped in. Bound otherwise only by tests."
  ".")

(defn open-inputs
  "The open base's inputs: those of the overlay the run is in (OVERLAY.tsv
  under *dir*); refuses outside one."
  []
  (let [f (java.io.File. (str *dir*) "OVERLAY.tsv")]
    (when-not (.exists f) (throw (ex-info "bnm.base: the open base runs only in an overlay (no OVERLAY.tsv here)" {})))
    (open-inputs-of (slurp f))))
