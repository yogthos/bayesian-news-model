(ns bnm.political-gauges
  "The political kinds' catalogues and slow gauges for the lattice and the
  anatomy (docs/ANATOMY-POLITICAL.md).

  The catalogue joins the long catalogues (data/derived/political-long.csv,
  scripts/political-long.py: Correlates of War intra-state wars from 1816,
  Archigos irregular removals from 1875) before the modern one
  (data/slow/events.tsv) begins, each state covered from its entry into the
  state system.

  The year gauges, per country and data year, from
  data/derived/political-annual.csv (V-Dem, Maddison, Correlates of War
  material capabilities) and WDI, follow the structural accounts of
  instability: regime type and its middle (Goldstone et al. 2010),
  repression and exclusion, the military's place (Powell 2012: spending per
  soldier), growth and its reversal (Davies 1962), demographic pressure
  (urban growth, the working-age share, infant mortality), elite
  overproduction (tertiary enrolment against growth, Turchin 2003) and
  polarization (the top's income share against the bottom half's)."
  (:require [bnm.known :as kn]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(defn read-long
  "{kind {iso #{years}}} from data/derived/political-long.csv."
  ([] (read-long "data/derived/political-long.csv"))
  ([path]
   (with-open [r (io/reader path)]
     (reduce (fn [acc l] (let [[k iso y] (str/split l #",")] (update-in acc [k iso] (fnil conj #{}) (parse-long y))))
             {} (rest (line-seq r))))))

(defn read-states
  "{iso [from to]}: the years each state is in the system."
  ([] (read-states "data/derived/political-states.csv"))
  ([path]
   (with-open [r (io/reader path)]
     (into {} (for [l (rest (line-seq r)) :let [[iso a b] (str/split l #",")]] [iso [(parse-long a) (parse-long b)]])))))

(defn read-annual
  "{var {iso {year value}}} from data/derived/political-annual.csv."
  ([] (read-annual "data/derived/political-annual.csv"))
  ([path]
   (with-open [r (io/reader path)]
     (reduce (fn [acc l] (let [[iso y v x] (str/split l #",")] (assoc-in acc [v iso (parse-long y)] (parse-double x))))
             {} (rest (line-seq r))))))

(def long-from
  "The first year of each kind's long catalogue."
  {"conflict_onset" 1816 "war_onset" 1816 "coup" 1875 "protest_surge" 1980 "violence_surge" 1980})

(def modern
  "The first year of each kind's modern catalogue, from which its onsets
  alone are the labels."
  {"conflict_onset" 1946 "war_onset" 1946 "coup" 1945 "protest_surge" 1980 "violence_surge" 1980})

(defn catalogue
  "{:onsets :busy :from :through :known-lag} for `kind`, in months, as
  bnm.lattice-banking/catalogue: the long catalogue's years before the
  modern one's first (an annual onset at the year's first month), the
  modern one's onsets and spans after; each state from its entry into the
  system or the long catalogue's start, whichever is later. :known-lag is
  the months after an onset's quarter before it is known."
  [{:keys [kind sets coverage-q long states long-from modern]}]
  (let [ev (get-in sets [:onsets kind])
        spans (get-in sets [:spans kind])
        cut (* 12 modern)
        early (into {} (for [[u ys] long] [u (set (keep #(when (< (* 12 %) cut) (* 12 %)) ys))]))
        months (merge-with into early (update-vals ev #(set (map (fn [q] (* 3 q)) %))))
        busy (merge-with into early (update-vals spans #(set (mapcat (fn [q] (range (* 3 q) (+ 3 (* 3 q)))) %))))
        units (into (set (keys states)) (keys ev))]
    {:onsets (into {} (for [u units] [u (into (sorted-set) (get months u))]))
     :busy (into {} (for [u units] [u (into (sorted-set) (get busy u))]))
     :from (into {} (for [u units] [u (* 12 (max long-from (first (get states u [modern]))))]))
     :through (into {} (for [u units] [u (* 3 (inc coverage-q))]))
     :known-lag (* 3 (inc (get-in sets [:lags kind] 0)))}))

(defn anocracy
  "How far a regime stands in the middle, between autocracy and democracy
  (1 at an electoral democracy index of 0.5, 0 at either end)."
  [polyarchy]
  (when polyarchy (- 1.0 (Math/abs (- (* 2.0 (double polyarchy)) 1.0)))))

(def year-names
  [:polyarchy :anocracy :polyarchy3 :physical-integrity :physical-integrity3 :repression :repression3
   :participation :military-executive :neopatrimonial :social-exclusion :economic-exclusion :rule-of-law :assembly
   :rel-gdppc :growth3 :population-growth3 :urban-growth5 :soldiers-per-capita :spending-per-soldier3
   :infant-mortality :working-age :tertiary5 :inflation :food-inflation :top10 :bottom50
   ;; austerity as Ponticelli & Voth measure it (data/derived/fiscal.csv)
   :spending-growth :balance-change])

(def year-sources
  "The backcast source of each `year-names` dimension held only as one later
  file (resources/bnm/releases.tsv (first public); --backcast exclude): V-Dem's, WID's
  and the Global Macro Database's fiscal series. Maddison, NMC and WDI are
  dated by their releases and editions."
  (merge (zipmap (take 14 year-names) (repeat "vdem"))
         {:top10 "wid" :bottom50 "wid" :spending-growth "gmd" :balance-change "gmd"}))

(defn- change [ys y k] (when-let [a (get ys y)] (when-let [b (get ys (- y k))] (- a b))))
(defn- lg [x] (when (and x (pos? x)) (Math/log x)))
(defn- slog [x] (when x (* (Math/signum (double x)) (Math/log1p (Math/abs (double x))))))
(defn- by-year [annual v iso] (get-in annual [v iso] {}))

(defn splice
  "--fresh-inputs: the log series `mad` ({year log-level}) as read through
  year `pm`, carried on past pm by the year-on-year log changes of
  `fresh` ({year log-level}, the years known at the origin): growth rates
  spliced, the level always Maddison's. Returns [read-year {year
  log-level}]: [pm mad] itself when mad has no value at pm or fresh has
  nothing after it."
  [mad pm fresh]
  (if-not (and (get mad pm) (seq fresh))
    [pm mad]
    (loop [k (inc pm) acc (into {} (filter #(<= (key %) pm)) mad)]
      (let [a (get fresh k) b (get fresh (dec k))]
        (if (and a b)
          (recur (inc k) (assoc acc k (+ (get acc (dec k)) (- a b))))
          (if (= k (inc pm)) [pm mad] [(dec k) acc]))))))

(def ^:private median-log
  "The median of the logs of `rows`' ({unit {year level}}) positive values
  for year `y`, nil without any."
  (memoize (fn [rows y]
             (let [xs (sort (keep #(when-let [x (get % y)] (when (pos? x) (Math/log x))) (vals rows)))
                   n (count xs)]
               (when (pos? n)
                 (if (odd? n) (nth xs (quot n 2)) (/ (+ (nth xs (dec (quot n 2))) (nth xs (quot n 2))) 2.0)))))))

(def ^:private release-table
  "bnm.known/read-releases, read once."
  (delay (kn/read-releases)))

(defn year-row
  "The year gauges for a country in data year `y`, in year-names' order (nil
  where unknown): V-Dem's year (published by the next origin), the
  national accounts and material capabilities a year further back
  (published late), WDI's through `wdi` ((wdi iso var year), the value
  known at that year's end, each value's publication applied) as known at
  the origin, data year + 1.

  Maddison and NMC are read no later than the latest year published by
  the origin (December of :origin-year, by default y + 1) for the country
  (bnm.known/read-year over :releases, by default resources/bnm/
  releases.tsv: a release covering other countries publishes nothing
  here), or, with :vintages {var store}, from the newest edition published
  by the origin holding the country (bnm.known/as-of); before the oldest
  held edition through the release table, the file's values a backcast
  (nothing with :backcast :exclude). Urban growth is
  NMC's five-year log change as published, else WDI's share's. GDP per
  head is read against the median over countries of the same edition and
  year (:rel-gdppc), since editions change base year. :fresh
  ((fresh iso var) -> {year log-level} known at the origin; --fresh-inputs):
  log GDP per head, growth3 and population growth carried past Maddison's
  read year by WDI's growth per head and population growth (`splice`)."
  ([annual wdi iso y] (year-row annual wdi iso y {}))
  ([annual wdi iso y {:keys [releases origin-year fresh vintages backcast]}]
  (let [releases (or releases @release-table)
        p (dec y)
        origin (+ 11 (* 12 (or origin-year (inc y))))
        ;; a variable with editions held by the origin is read from the newest
        ;; holding the country (nothing when it does not); before the oldest
        ;; held edition, through the release table: the file's values at the
        ;; published years, a backcast (none under :backcast :exclude)
        edition? (fn [k] (when-let [st (get vintages k)] (kn/held-by? st origin)))
        vy (fn [k] (if (edition? k)
                     (or (:series (kn/as-of (get vintages k) iso origin)) {})
                     (if (and (get vintages k) (= :exclude backcast)) {} (by-year annual k iso))))
        v (fn [k] (get (vy k) y))
        newest (fn [k] (when-let [ys (seq (keys (vy k)))] (min (long p) (long (apply max ys)))))
        pm (if (edition? "mad_gdppc") (newest "mad_gdppc") (kn/read-year releases "maddison" iso origin p))
        pn (if (edition? "nmc_tpop") (newest "nmc_tpop") (kn/read-year releases "nmc" iso origin p))
        gdppc (update-vals (vy "mad_gdppc") lg)
        ;; the cross-section GDP per head is read in: the edition the country's
        ;; values come from, or the file through the release table
        cross (if (edition? "mad_gdppc")
                (let [v (:vintage (kn/as-of (get vintages "mad_gdppc") iso origin))]
                  (some #(when (= v (:vintage %)) (:rows %)) (get vintages "mad_gdppc")))
                (get annual "mad_gdppc"))
        pop (update-vals (vy "mad_pop") lg)
        ;; --fresh-inputs: each carried on by WDI past Maddison's read year
        [pg gdppc] (if fresh (splice gdppc pm (fresh iso "economy/gdp_per_capita")) [pm gdppc])
        [pp pop] (if fresh (splice pop pm (fresh iso "people/population")) [pm pop])
        ;; log GDP per head less the median over countries of the same source
        ;; and year (bnm-7yg.8.3.7): editions change base year, the median's
        ;; ratio does not (with --fresh-inputs, the median of Maddison's read year)
        rel (fn [y y0] (when-let [x (get gdppc y)]
                         (when-let [m (median-log cross y0)] (- x m))))
        tpop (vy "nmc_tpop") upop (vy "nmc_upop")
        urban (into {} (for [[yr t] tpop :let [u (get upop yr)] :when (and u (pos? t) (pos? u))] [yr (Math/log (/ u t))]))
        per-soldier (into {} (for [[yr m] (vy "nmc_milex") :let [s (get (vy "nmc_milper") yr)] :when (and s (pos? s) (pos? m))]
                               [yr (Math/log (/ m s))]))
        soldiers (let [s (get (vy "nmc_milper") pn) t (get tpop pn)] (when (and s t (pos? t)) (/ s t)))
        neg (fn [x] (when x (- x)))
        ;; WDI as known at the origin, the data year's end + 1: wdi applies
        ;; each value's publication, so the year before's figures are there
        q (inc y)
        w (fn [k yr] (wdi iso k yr))
        wchange (fn [k yr n] (when-let [a (w k yr)] (when-let [b (w k (- yr n))] (- a b))))]
    [(v "vdem_polyarchy") (anocracy (v "vdem_polyarchy")) (change (vy "vdem_polyarchy") y 3)
     (v "vdem_clphy") (change (vy "vdem_clphy") y 3)
     ;; V-Dem's CSO repression is higher where there is less of it
     (neg (v "vdem_csreprss")) (neg (change (vy "vdem_csreprss") y 3))
     (v "vdem_cspart") (v "vdem_ex_military") (v "vdem_neopat") (v "vdem_xpe_exlsocgr") (v "vdem_xpe_exlecon")
     (v "vdem_rule") (v "vdem_caassemb")
     (when (and pg pm) (rel pg (min (long pg) (long pm)))) (change gdppc pg 3) (change pop pp 3)
     ;; urbanization: NMC's as published by the origin, else WDI's share,
     ;; both as five-year log changes
     (or (when pn (change urban pn 5))
         (when-let [a (w "people/urban_share" q)]
           (when-let [b (w "people/urban_share" (- q 5))]
             (when (and (pos? a) (pos? b)) (Math/log (/ a b))))))
     soldiers (change per-soldier pn 3)
     (w "people/infant_mortality" q) (w "people/working_age_share" q) (wchange "people/tertiary_enrolment" q 5)
     (slog (w "economy/inflation" q)) (slog (w "food/food_inflation" q))
     (get-in annual ["wid_top10" iso p]) (get-in annual ["wid_bottom50" iso p])
     (some-> (change (update-vals (vy "gov_exp_real") lg) p 1))
     (change (vy "gov_bal_gdp") p 1)])))
