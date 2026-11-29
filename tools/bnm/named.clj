(ns bnm.named
  "Named inputs for the onset hazards: the specific stocks the literature
  finds before each kind of event (docs/RESEARCH.md, \"Onset hazards\"), read
  point in time from data/slow/series.tsv, in place of per-domain averages.

  financial (banking crises, market crashes)
    credit to GDP, household credit to GDP and real house prices over three
    years, and the R-zones they form together (Greenwood, Hanson, Shleifer &
    Sørensen 2022); the credit gap; the change in debt service; share prices
    over three and two years, their volatility and the run-up times its
    volatility (Greenwood, Shleifer & You 2019); the country's yield curve
    (Bluwstein et al. 2023); credit growth in the rest of the world, the VIX
    and the US curve (Cesa-Bianchi et al. 2017).

  political (conflict and war onsets, protest and violence surges)
    food inflation, world food prices over a year, alone and through food
    imports and fragility (infant mortality); oil prices through fuel imports
    and exports; growth, inflation, youth unemployment, population; the
    climate anomalies; and how fast the protest, violence and coercion
    channels have been rising.

  Missing values are 0, with an indicator per source so the hazard can tell
  absent from neutral, and a source that has lapsed keeps its last values
  with a flag of its own (`vectorizer`)."
  (:require [bnm.calm :as calm]
            [augur.changepoint :as cp]
            [bnm.geo :as geo]
            [bnm.mix :as mix]
            [bnm.known :as kn]
            [bnm.releases :as rel]
            [bnm.ties :as ties]
            [bnm.signals :as sg]
            [bnm.stocks :as sk]
            [bnm.sync :as sync]
            [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [bnm.slow-train :as st]))

(def vars
  #{"finance/credit_gdp" "finance/household_credit_gdp" "finance/credit_gap" "finance/dsr_private"
    "finance/real_house_prices" "markets/share_prices" "finance/yield_long" "finance/rate_3m"
    "finance/vix" "finance/curve_10y3m" "finance/spread_baa" "trade/openness" "finance/private_credit_gdp"
    "food/food_inflation" "food/price_index" "food/imports_share" "people/infant_mortality"
    "energy/oil_brent" "energy/fuel_imports_share" "energy/fuel_exports_share"
    "economy/gdp_growth" "economy/inflation" "people/youth_unemployment" "people/population"
    "climate/temperature_anomaly" "climate/precipitation_anomaly"
    "politics/protest" "politics/violence" "politics/coercion"
    "economy/profit_rate" "economy/labor_share" "economy/gdp_per_capita" "energy/resource_rents_gdp"
    ;; structure, institutions, youth, nonlinear (docs/STRUCTURE.md)
    "economy/agriculture_share" "economy/manufacturing_share" "economy/services_share"
    "trade/metal_exports_share" "food/exports_share" "technology/hightech_exports_share"
    "food/cereal_yield" "commodities/copper" "commodities/aluminium" "commodities/nickel"
    "state/government_effectiveness" "energy/oil_rents_gdp" "energy/mineral_rents_gdp"
    "people/tertiary_enrolment" "people/urban_share" "people/gini"
    "regime/electoral_democracy" "regime/liberal_democracy" "regime/civil_society"
    "regime/physical_integrity" "regime/corruption" "trade/commodity_tot"
    "regime/military_executive" "regime/election_legislative" "regime/election_presidential"
    "regime/regime_type"
    "finance/fx_peg" "finance/fx_falling" "finance/anchor_usd" "finance/anchor_euro"
    "finance/anchor_gbp" "finance/anchor_cny" "finance/anchor_rub"
    "people/working_age_share" "finance/fx_per_usd"})

(def real-lags
  "bnm-a1e: the month after its period by whose end each monthly FRED
  series was in fact first published, where that is later than
  scripts/slow-normalize.py's +1 (every monthly FRED series). From ALFRED's
  vintages (data/raw/alfred, docs/LEADING.md \"Lookahead audit\"): the
  IMF primary commodity prices reach FRED in the month after their month
  for 88-90 of 107 regular releases since November 2015 and within two
  months for 99-104 (FRED's outages, July 2017 to June 2019 and July 2025
  to January 2026, aside); the US series as their releases date them
  (consumer credit, trade, Case-Shiller in the second month after; the
  freight index and rail carloads in the second or third).
  Applied by `load-series`."
  {["world" "food/price_index"] 2 ["world" "commodities/copper"] 2 ["world" "commodities/aluminium"] 2
   ["world" "commodities/nickel"] 2 ["world" "commodities/iron_ore"] 2 ["world" "commodities/all_index"] 2
   ["world" "energy/price_index"] 2 ["world" "energy/gas_europe"] 2 ["world" "energy/gas_asia"] 2
   ["world" "energy/coal"] 2 ["world" "food/wheat"] 2 ["world" "food/maize"] 2 ["world" "food/rice"] 2
   ["world" "food/soybeans"] 2 ["world" "food/sugar"] 2
   ;; US monthly releases in the second month after their month, or later
   ;; (none of them read by the lattice)
   ["USA" "finance/consumer_credit"] 2 ["USA" "trade/goods_services_balance"] 2
   ["USA" "finance/house_prices"] 2 ["USA" "trade/freight_index"] 3 ["USA" "trade/rail_carloads"] 3})

(defn real-lag
  "Months after its period at which series `k` ([unit var]) was first
  published, when later than the +1 series.tsv gives it; nil otherwise."
  [k]
  (get real-lags k))

(def not-real-time
  "bnm-a1e: series on disk whose history is not what was known at the
  time, so no gauge may read them without naming a vintage
  (`load-series`'s :vintage)."
  {"trade/supply_pressure" "NY Fed GSCPI: first published January 2022, a principal component re-estimated over the whole history at each release"
   "economy/leading_indicator" "OECD CLI: amplitude-adjusted and revised ex post"
   "finance/stress" "St. Louis Fed STLFSI4: factor weights re-estimated each week (1689 of 1711 weeks changed in four weeks)"
   "finance/conditions" "Chicago Fed NFCI: factor weights re-estimated each week (2619 of 2910 weeks changed in four weeks)"})

(defn check-real-time
  "Throws when a series in `vs` is not real time (`not-real-time`) and
  `vintage` ({var description}) does not name the vintage read."
  [vs vintage]
  (doseq [v vs :when (and (contains? not-real-time v) (not (get vintage v)))]
    (throw (ex-info (str "bnm.named: " v " is not real time (" (not-real-time v) "); name its vintage to read it")
                    {:var v}))))

(def wdi-archive-path
  "When each country-year of six WDI series first appeared in the WDI
  Database Archives (data/raw/vintages/wdi, every edition 1989-2026):
  iso3, indicator, year, first_edition, edition_month, left_censored."
  "data/raw/vintages/wdi/first-published.tsv")

(defn read-wdi-archive
  "{[iso3 indicator] {year month}}: each country-year's first archived WDI
  edition, where the archives show it (left-censored rows, already in a
  series' first archived edition, only bound it and are left out); {}
  without the archive table."
  ([] (read-wdi-archive wdi-archive-path))
  ([path]
   (if-not (.exists (io/file path))
     (do (binding [*out* *err*] (println "bnm.named: no" path "; WDI dated by its editions table only")) {})
     (with-open [r (io/reader path)]
       (reduce (fn [acc l]
                 (let [[iso code y _ m cens] (str/split l #"\t")]
                   (if (= "1" cens) acc (assoc-in acc [[iso code] (parse-long y)] (st/month-of (str m "-01"))))))
               {} (rest (line-seq r)))))))

(def first-published-path
  "--fresh-inputs: when each country's year of WDI's growth per head and
  population was first published, from the WDI Database Archives
  (scripts/wdi-first-published.py)."
  "data/derived/wdi-first-published.tsv")

(defn read-first-published
  "{[iso var] {period month}} from `first-published-path`'s table (iso,
  var, year, YYYY-MM): an annual value's period is its year's December.
  The table filled each edition's older years by rule; where the archives
  show a country-year's first edition (`read-wdi-archive`: growth per head
  and population growth) that month replaces it."
  ([] (let [t (read-first-published first-published-path)
            arch (read-wdi-archive)]
        (reduce (fn [acc [[iso code] ys]]
                  (if-let [v ({"NY.GDP.PCAP.KD.ZG" "economy/gdp_per_capita" "SP.POP.GROW" "people/population"} code)]
                    (reduce (fn [a [y m]] (assoc-in a [[iso v] (+ 11 (* 12 y))] m)) acc ys)
                    acc))
                t arch)))
  ([path]
   (with-open [r (io/reader path)]
     (reduce (fn [acc l]
               (let [[iso v y m] (str/split l #"\t")]
                 (assoc-in acc [[iso v] (+ 11 (* 12 (parse-long y)))] (st/month-of (str m "-01")))))
             {} (rest (line-seq r))))))

(defn read-wdi-editions
  "{year month}: the month of the first archived WDI edition holding each
  data year (resources/bnm/wdi-editions.tsv, scripts/wdi-first-published.py)."
  ([] (read-wdi-editions (io/resource "bnm/wdi-editions.tsv")))
  ([path]
   (with-open [r (io/reader path)]
     (into {} (for [l (rest (line-seq r)) :let [[y m] (str/split l #"\t")]]
                [(parse-long y) (st/month-of (str m "-01"))])))))

(def wdi-derived
  "Derived series built from WDI annual series, dated with them by the
  editions (PIT 2, bnm-7yg.8.3.2): scripts/rer-annual.py's real rate
  from WDI's exchange rate and inflation."
  #{"derived/rer_usd"})

(def bis-quarterly-lag
  "Months after its quarter at which a BIS quarterly series is read (PIT 3,
  bnm-7yg.8.3.3, audit 5): bnm.lattice-banking/bis-lag's
  6, where series.tsv stores them at 4."
  6)

(defn- bis-quarterly?
  "A BIS quarterly series, by data/slow/variables.tsv's source and frequency."
  [{:keys [source freq]}]
  (and (= "q" freq) (some? source) (str/starts-with? source "BIS")))

(defn- irr?
  "An Ilzetzki, Reinhart & Rogoff series, by data/slow/variables.tsv's source."
  [{:keys [source]}]
  (and (some? source) (str/starts-with? source "Ilzetzki")))

(defn- wdi-annual?
  "A WDI annual series, by data/slow/variables.tsv's source and frequency."
  [{:keys [source freq]}]
  (and (= "a" freq) (some? source) (str/starts-with? source "World Bank WDI")))

(defn wdi-series
  "The WDI annual series among `variables`, with `wdi-derived`: those the
  editions date."
  [variables]
  (into wdi-derived (map :name (filter wdi-annual? variables))))

(defn wdi-edition-delay
  "Months the WDI editions (`eds`, read-wdi-editions) hold back the year
  before month `t`'s: 12 for each year, counting back from it, whose first
  edition is still to come at t; 0 when that year is not in the table. A
  reader capping staleness for series.tsv's nine-month dating allows this
  much more, so the editions delay a year's value and
  do not drop it (before 2004 the newest year held was 24 months old at a
  December origin)."
  [eds t]
  (let [t (long t)
        y1 (dec (quot t 12))]
    (loop [k 0]
      (let [m (get eds (- y1 k))]
        (if (and m (> (long m) t)) (recur (inc k)) (* 12 k))))))

(defn- wdi-code
  "The WDI indicator of a variable, from data/slow/variables.tsv's source."
  [{:keys [source]}]
  (when (and source (str/starts-with? source "World Bank WDI "))
    (subs source (count "World Bank WDI "))))

(defn read-ragged
  "resources/bnm/ragged.edn: the sources dated by their download's ragged
  edge."
  []
  (edn/read-string (slurp (io/resource "bnm/ragged.edn"))))

(def quote-series
  "Monthly means of daily market closes stored a month late in data/derived/
  global-monthly.tsv (scripts/global-monthly.py); series.tsv dates the same
  FRED series (finance/vix, finance/spread_baa) at the month's end."
  #{"global/vix" "global/baa_spread"})

(def released-series
  "series.tsv's series dated by a release table:
  {var [source column-or-nil]} (resources/bnm/releases.tsv; the columns as
  scripts/slow-normalize.py's pwt() reads them)."
  {"economy/labor_share" ["pwt" "labsh"] "economy/profit_rate" ["pwt" "irr"]
   "economy/investment_share" ["pwt" nil] "economy/capital_output" ["pwt" "rnna"]})

(defn- availability-rules
  "load-series' dating rules, each (fn [[unit var] period month]) -> the
  month the value is available, or nil when it never is (bnm-7yg.8.3.6,
  docs/AVAILABILITY.md): daily quotes at their month's end, the FRED
  series at their true publication (`real-lags`), PWT's series by the
  release table strictly and per unit (`released-series`), WDI's annual
  series no earlier than the first edition holding their year
  (`read-wdi-editions`; the country's own first edition where the
  archives show it, `read-wdi-archive`), the BIS's quarterly series `bis-quarterly-lag`
  months on, IRR's years at the first release holding them; with
  :first-published, those values no earlier than listed; with
  :backcast-before, those variables no earlier than their source was
  public."
  [variables {:keys [first-published backcast-before]}]
  (let [names (fn [pred] (set (map :name (filter pred variables))))
        wdi (wdi-series variables)
        eds (read-wdi-editions)
        arch (read-wdi-archive)
        code (into {} (for [v variables :let [c (wdi-code v)] :when c] [(:name v) c]))
        bis (names bis-quarterly?)
        irr (names irr?)
        rels (rel/read-releases)
        krels (kn/read-releases)
        at-least (fn [a m] (if m (max a (long m)) a))]
    (cond-> [(fn [[_ v] p a] (if (contains? quote-series v) p a))
             (fn [k p a] (at-least a (some->> (real-lag k) (+ p))))
             (fn [[u v] p a] (if-let [[src col] (released-series v)]
                               (some->> (kn/first-release krels src u (quot p 12) col) (at-least a))
                               a))
             ;; a WDI year no earlier than the first edition holding it: the
             ;; country's own, where the archives show it, else the year's
             (fn [[u v] p a] (if (wdi v)
                               (at-least a (or (get-in arch [[u (code v)] (quot p 12)]) (get eds (quot p 12))))
                               a))
             (fn [[_ v] p a] (at-least a (when (bis v) (+ p bis-quarterly-lag))))
             ;; IRR's year at the first release holding it; in none, never
             (fn [[_ v] p a] (if (irr v) (some->> (rel/first-release rels "irr" (quot p 12)) (at-least a)) a))]
      (seq backcast-before) (conj (fn [[_ v] _ a] (at-least a (get backcast-before v))))
      first-published (conj (fn [k p a] (at-least a (get-in first-published [k p])))))))

(defn backcast-before
  "{var month}: each variable of `variables` whose source is held only as
  one later file (resources/bnm/backcast-sources.edn), at the month its
  source became public (bnm.known/read-first-public); load-series'
  :backcast-before under --backcast exclude."
  [variables]
  (let [srcs (edn/read-string (slurp (io/resource "bnm/backcast-sources.edn")))
        fp (kn/read-first-public)]
    (into {} (for [{:keys [name source]} variables
                   :let [s (some (fn [[pre s]] (when (and source (str/starts-with? source pre)) s)) srcs)]
                   :when s]
               [name (or (fp s) (throw (ex-info (str "bnm.named: no first-public date for " s) {:source s})))]))))

(defn- ragged-config
  "{var {:download month :cap months}} from `cfg` ({source-prefix {:download
  \"YYYY-MM\" :cap n}}, resources/bnm/ragged.edn):
  every variable whose data/slow/variables.tsv source starts with a prefix."
  [variables cfg]
  (into {} (for [{:keys [name source]} variables
                 :let [[_ c] (first (filter (fn [[pre _]] (and source (str/starts-with? source pre))) cfg))]
                 :when c]
             [name {:download (st/month-of (str (:download c) "-01")) :cap (:cap c)}])))

(defn- available
  "The month value `k`'s period `p`, stored available at `a`, is read under
  `rules`; nil when never."
  [rules k p a]
  (reduce (fn [a rule] (or (rule k p a) (reduced nil))) a rules))

(defn load-series
  "{[unit var] series} for `vars`, values transformed as data/slow/variables.tsv says.
  Each value is dated by `availability-rules` and, for the sources in
  resources/bnm/ragged.edn, at its unit's own lag (bnm.known/ragged-available).
  opts: :first-published {[unit var] {period month}}, each value listed
  there available no earlier than that month (`read-first-published`, the
  WDI Database Archives; --fresh-inputs); :backcast-before {var month}
  (--backcast exclude); :vars, the variables to read in place of `vars`,
  none of them `not-real-time` unless :vintage names its vintage."
  ([series-path variables] (load-series series-path variables {}))
  ([series-path variables {:keys [vintage] :as opts}]
  (let [want (or (:vars opts) vars)
        _ (check-real-time want vintage)
        tr (into {} (for [v variables] [(:name v) (:transform v)]))
        rules (availability-rules variables opts)
        acc (java.util.HashMap.)]
    (with-open [r (io/reader series-path)]
      (doseq [line (line-seq r)
              :let [[unit v _ pend avail value] (str/split line #"\t" -1)]
              :when (want v)]
        (let [x (parse-double value)
              z (case (tr v) "log" (Math/log (Math/max x 1e-12)) "log1p" (Math/log1p (Math/max x 0.0)) x)
              k [unit v]
              p (st/month-of pend)]
          (when-let [a (available rules k p (st/month-of avail))]
            (.put acc k (conj (or (.get acc k) []) [p a z]))))))
    (let [rag (ragged-config variables (read-ragged))]
      (into {} (for [[[_ v :as k] es] acc]
                 [k (sk/series (if-let [{:keys [download cap]} (rag v)]
                                 (let [last (reduce max (map first es))]
                                   (mapv (fn [[p a z]] [p (kn/ragged-available p a last download cap) z]) es))
                                 es))]))))))

(defn- getter
  ([db unit] (getter db unit {}))
  ([db unit stale]
   (fn
     ([v t] (some-> (db [unit v]) (sk/value t {:stale (get stale v 30)})))
     ([v t months] (some-> (db [unit v]) (sk/change t months {:stale (get stale v 30)}))))))

(def publication-stale
  "Staleness (months) for sources published too late for the default 30:
  the Penn World Table's year comes out two years after it ends, so with 30
  its latest year went stale every September for every country, three
  months before the next one was out."
  {"economy/profit_rate" 36 "economy/labor_share" 36})

(def lag-stale
  "Staleness (months) at each slow series' own publication lag (bnm-x6o,
  bnm-x6o): the newest value is never refused while the next is not
  out. WDI's tertiary enrolment is published 21 months after its year (24
  months old at a December origin, refused by the year row's 18 at every
  country and origin); the Penn World Table's editions came years apart
  (its newest year four and five years old in 2023-24, past 36). Every
  other slow series the lattice reads is published within nine months and
  read well inside its staleness (docs/CALIBRATION.md 11)."
  {"people/tertiary_enrolment" 33 "economy/profit_rate" 60 "economy/labor_share" 60})

(defn- x* [a b] (when (and a b) (* (double a) (double b))))
(defn- minus [a b] (when (and a b) (- (double a) (double b))))

(defn world-credit
  "Mean three-year change in credit to GDP over the countries with data, per month."
  [db units months]
  (into {} (for [t months]
             (let [cs (keep #(some-> (db [% "finance/credit_gdp"]) (sk/change t 36 {:stale 12})) units)]
               [t (when (seq cs) (/ (reduce + cs) (count cs)))]))))

(defn financial
  "[names f]: f gives the financial inputs for a unit at month t, nils for missing."
  [db wc]
  (let [own (fn [v rd] {:var v :read rd :stale 30})
        credit3 (own "finance/credit_gdp" [:change 36])
        hh3 (own "finance/household_credit_gdp" [:change 36])
        house3 (own "finance/real_house_prices" [:change 36])
        equity3 (own "markets/share_prices" [:change 36])
        runup2 (own "markets/share_prices" [:change 24])
        vol {:var "markets/share_prices" :read [:volatility 12] :stale 6}
        open [:div (own "trade/openness" [:value]) 100.0]
        vix {:var "finance/vix" :unit "world" :read [:value] :stale 30}
        us-curve {:var "finance/curve_10y3m" :unit "USA" :read [:value] :stale 30}
        wc3 [:fn (fn [_ _ t] (wc t))]
        decls [{:name :credit3 :expr credit3} {:name :hh-credit3 :expr hh3}
               {:name :credit-gap :expr (own "finance/credit_gap" [:value])}
               {:name :dsr3 :expr (own "finance/dsr_private" [:change 36])} {:name :house3 :expr house3}
               {:name :rzone-hh :expr [:mul hh3 house3]} {:name :rzone-biz :expr [:mul credit3 equity3]}
               {:name :equity3 :expr equity3} {:name :runup2 :expr runup2} {:name :equity-vol :expr vol}
               {:name :runup-x-vol :expr [:mul runup2 vol]}
               {:name :curve :expr [:minus (own "finance/yield_long" [:value]) (own "finance/rate_3m" [:value])]}
               {:name :world-credit3 :expr wc3} {:name :vix :expr vix} {:name :us-curve :expr us-curve}
               ;; global conditions through exposure (Cesa-Bianchi et al. 2017)
               {:name :world-credit-x-open :expr [:mul wc3 open]} {:name :vix-x-credit3 :expr [:mul [:neg vix] credit3]}
               {:name :us-curve-x-open :expr [:mul us-curve open]}]
        {:keys [names row]} (sg/assemble db decls)]
    [names row]))

(defn political
  "[names f] for the political kinds."
  [db]
  (let [own (fn [v rd] {:var v :read rd :stale 30})
        val (fn [v] (own v [:value]))
        world12 (fn [v] {:var v :unit "world" :read [:change 12] :stale 30})
        food12 (world12 "food/price_index")
        oil12 (world12 "energy/oil_brent")
        fragility (val "people/infant_mortality")
        decls [{:name :food-inflation :expr (val "food/food_inflation")} {:name :world-food12 :expr food12}
               {:name :food12-x-imports :expr [:mul food12 (val "food/imports_share")]}
               {:name :food12-x-fragility :expr [:mul food12 fragility]} {:name :fragility :expr fragility}
               {:name :oil12-x-imports :expr [:mul oil12 (val "energy/fuel_imports_share")]}
               {:name :oil12-x-exports :expr [:mul oil12 (val "energy/fuel_exports_share")]}
               {:name :gdp-growth :expr (val "economy/gdp_growth")} {:name :inflation :expr (val "economy/inflation")}
               {:name :youth-unemployment :expr (val "people/youth_unemployment")} {:name :population :expr (val "people/population")}
               {:name :temperature :expr (val "climate/temperature_anomaly")} {:name :precipitation :expr (val "climate/precipitation_anomaly")}
               {:name :protest3 :expr (own "politics/protest" [:change 3])} {:name :protest12 :expr (own "politics/protest" [:change 12])}
               {:name :violence3 :expr (own "politics/violence" [:change 3])} {:name :violence12 :expr (own "politics/violence" [:change 12])}
               {:name :coercion12 :expr (own "politics/coercion" [:change 12])}]
        {:keys [names row]} (sg/assemble db decls)]
    [names row]))

(def leading-names
  "t65's leading gauges, then the second food set (bnm-5rn, read only
  where bnm.lattice-political/leading-sets-for selects it)."
  [:baa12 :us-curve :vix12 :world-food12 :food12-x-imports :fert12 :fpi6 :cereals6 :oils6])

(def food2-paths
  "The second food set's sources (docs/LEADING.md \"The second food set\")."
  {:fao "data/raw/fao-fpi/food_price_indices_data.csv" :fast "data/fast/series.tsv"})

(defn load-food2
  "{[unit var] series} of the second food set (bnm-5rn): the FAO food,
  cereals and vegetable oils price indices (world fao/food, fao/cereals,
  fao/oils) and the Pink Sheet fertilizer index (world
  pinksheet/fertiliser), logs, each available a month after its month
  (FAO's first Friday, the Pink Sheet's second business day)."
  ([] (load-food2 (:fao food2-paths) (:fast food2-paths)))
  ([fao-path fast-path]
   (let [fao (with-open [r (io/reader fao-path)]
               (vec (for [line (line-seq r)
                          :let [[d food _ _ cereals oils] (str/split line #"," -1)]
                          :when (and d (re-matches #"\d{4}-\d{2}" d) (seq food))]
                      [(st/month-of (str d "-01")) (parse-double food) (parse-double cereals) (parse-double oils)])))
         col (fn [i] (sk/series (for [r fao :let [x (nth r i)] :when x] [(first r) (inc (long (first r))) (Math/log x)])))
         fert (with-open [r (io/reader fast-path)]
                (vec (for [line (line-seq r)
                           :when (str/starts-with? line "world\tfast/fertiliser\t")
                           :let [[_ _ _ pend avail value] (str/split line #"\t" -1)]]
                       [(st/month-of pend) (st/month-of avail) (parse-double value)])))]
     {["world" "fao/food"] (col 1) ["world" "fao/cereals"] (col 2) ["world" "fao/oils"] (col 3)
      ["world" "pinksheet/fertiliser"] (sk/series fert)})))

(def ^:private quote-stale
  "Market quotes (spreads, the curve, the VIX) are published the day they
  are made: a monthly value more than a quarter old is a series that
  stopped, not a late one."
  {"finance/spread_baa" 3 "finance/curve_10y3m" 3 "finance/vix" 3
   ;; the second food set: monthly indices out a month later; four months
   ;; old is a series that stopped
   "fao/food" 4 "fao/cereals" 4 "fao/oils" 4 "pinksheet/fertiliser" 4})

(def leading-decls
  "The leading gauges as declarations (docs/SIGNALS.md): series, whose,
  read and staleness. Market quotes go stale after a quarter, the second
  food set after four months, the rest after 30 (`getter`'s default)."
  (let [us (fn [n v rd] {:name n :var v :unit "USA" :read rd :stale (get quote-stale v 30)})
        wq (fn [n v rd] {:name n :var v :unit "world" :read rd :stale (get quote-stale v 30)})]
    [(us :baa12 "finance/spread_baa" [:change 12])
     (us :us-curve "finance/curve_10y3m" [:value])
     (wq :vix12 "finance/vix" [:change 12])
     {:name :world-food12 :var "food/price_index" :unit "world" :read [:change 12] :stale 30}
     {:name :food12-x-imports :var "food/price_index" :unit "world" :read [:change 12] :stale 30
      :times {:var "food/imports_share" :unit :own :read [:value] :stale 30}}
     ;; the second food set (bnm-5rn), nil unless load-food2's series are in db
     (wq :fert12 "pinksheet/fertiliser" [:change 12])
     (wq :fpi6 "fao/food" [:change 6])
     (wq :cereals6 "fao/cereals" [:change 6])
     (wq :oils6 "fao/oils" [:change 6])]))

(defn leading
  "[names f]: the leading gauges of docs/LEADING.md \"Priors\" (bnm-56c.36),
  each read point in time at its availability date: the 12-month change in
  the US Baa-Treasury spread (FRED BAA10Y), the US curve 10y-3m, the
  12-month change in the log VIX, world food prices over 12 months, alone
  and times the country's food imports share (as the political quarter
  reads them). Only market series that are not revised; the stress indexes
  are left out (estimated, revised every week). Then the second food set
  (bnm-5rn): the Pink Sheet fertilizer index over 12 months, the FAO food,
  cereals and vegetable oils indices over 6 (`load-food2`). Read from
  `leading-decls` (bnm.signals/assemble)."
  [db]
  (let [{:keys [names row]} (sg/assemble db leading-decls)]
    [names row]))

(def direction-decls
  "t135 (docs/CALIBRATION.md): the world's stress read by its direction,
  from the series the leading gauges read (the US Baa-Treasury spread, the
  log VIX): how far each sits below its 12-month peak (bnm.stocks/drawdown;
  0 at the peak, large once a spike has passed) and its 3-month change.
  After a crash wave the 12-month changes still read stress; these say
  whether it is building or receding. Quotes stale after a quarter."
  (let [d (fn [n u v rd] {:name n :var v :unit u :read rd :stale (get quote-stale v 30)})]
    [(d :baa-off-peak12 "USA" "finance/spread_baa" [:drawdown 12])
     (d :vix-off-peak12 "world" "finance/vix" [:drawdown 12])
     (d :baa3 "USA" "finance/spread_baa" [:change 3])
     (d :vix3 "world" "finance/vix" [:change 3])]))

(defn direction
  "[names f]: `direction-decls` read point in time (bnm.signals/assemble)."
  [db]
  (let [{:keys [names row]} (sg/assemble db direction-decls)]
    [names row]))

(def core
  "The old industrial centres, whose capital's profitability the theory of
  imperialism ties to pressure on resource-rich peripheries."
  ["USA" "GBR" "FRA" "DEU" "JPN" "ITA" "CAN"])

(defn- mean-of [xs] (when (seq xs) (/ (reduce + xs) (count xs))))

(def political-economy-names
  [:profit-rate :profit-rate3 :labor-share3 :uneven-growth :core-profit3 :rents-x-core-profit])

(defn political-economy
  "[names f] for the political economy inputs (docs/REGIMES.md), from the
  Penn World Table: the country's profit rate (real return on capital) and
  its change over three years, the change in labour's share (a squeeze on
  profits, or on wages); growth over five years relative to the world's
  (uneven development, Lenin); and the core's profit rate falling times the
  country's resource rents (capital looking outward for raw materials).
  :stale overrides the staleness by variable (`publication-stale`; the
  lattice reads the default, bnm.onsets the override)."
  ([db units months] (political-economy db units months {}))
  ([db units months {:keys [stale]}]
  (let [world-growth (into {} (for [t months]
                                [t (mean-of (keep #(some-> (db [% "economy/gdp_per_capita"]) (sk/change t 60 {:stale 30})) units))]))
        core-profit (into {} (for [t months]
                               [t (mean-of (keep #(some-> (db [% "economy/profit_rate"]) (sk/change t 36 {:stale (get stale "economy/profit_rate" 30)})) core))]))
        own (fn [v rd] {:var v :read rd :stale (get stale v 30)})
        cp [:fn (fn [_ _ t] (core-profit t))]
        exprs [(own "economy/profit_rate" [:value]) (own "economy/profit_rate" [:change 36]) (own "economy/labor_share" [:change 36])
               [:minus (own "economy/gdp_per_capita" [:change 60]) [:fn (fn [_ _ t] (world-growth t))]]
               cp [:mul [:div (own "energy/resource_rents_gdp" [:value]) 100.0] [:neg cp]]]]
    [political-economy-names (:row (sg/assemble db (mapv (fn [n e] {:name n :expr e}) political-economy-names exprs)))])))

(def structure-names
  [:agriculture :manufacturing :services :fuel-exports :food-exports :metal-exports :hightech-exports
   :food12-x-agriculture :food12-x-food-exports :metals12-x-metal-exports :oil12-x-rents
   :oil12-x-manufacturing :food12-x-imports-x-low-yield])

(defn structure
  "[names f] for economic structure and the shocks that reach a country
  through it (docs/STRUCTURE.md, plan step 2): the shares of agriculture,
  manufacturing and services in output and of fuel, food, metals and high
  tech in exports, and world price changes over 12 months times the
  exposure each passes through, split by commodity type because their signs
  differ (Blair, Christensen & Rudkin 2021). Exposures are read two years
  back, fixed before the shock and past WDI's revisions (Ciccone 2018)."
  [db units months]
  (let [lag 24
        median-yield (into {} (for [t months]
                                [t (let [ys (sort (keep #(some-> (db [% "food/cereal_yield"]) (sk/value (- t lag) {:stale 30})) units))]
                                     (when (seq ys) (nth ys (quot (count ys) 2))))]))
        share (fn [var] [:div {:var var :read [:value] :stale 30 :lag lag} 100.0])
        world12 (fn [var] {:var var :unit "world" :read [:change 12] :stale 30})
        food12 (world12 "food/price_index")
        oil12 (world12 "energy/oil_brent")
        metals12 (into [:mean-of] (map world12 ["commodities/copper" "commodities/aluminium" "commodities/nickel"]))
        agri (share "economy/agriculture_share") manuf (share "economy/manufacturing_share")
        metal-x (share "trade/metal_exports_share") food-x (share "food/exports_share")
        rents (share "energy/resource_rents_gdp")
        ;; yields are stored as logs: how far below the world's median
        low-yield [:minus [:fn (fn [_ _ t] (median-yield t))] {:var "food/cereal_yield" :read [:value] :stale 30 :lag lag}]
        exprs [agri manuf (share "economy/services_share") (share "energy/fuel_exports_share") food-x metal-x
               (share "technology/hightech_exports_share")
               [:mul food12 agri] [:mul food12 food-x] [:mul metals12 metal-x] [:mul oil12 rents] [:mul oil12 manuf]
               [:mul [:mul food12 (share "food/imports_share")] low-yield]]]
    [structure-names (:row (sg/assemble db (mapv (fn [n e] {:name n :expr e}) structure-names exprs)))]))

(defn- quantiles-by-month
  "{month [q...]} of `f` (unit, month -> value or nil) over `units` at the
  probabilities `ps`: knots that move with the data, never fixed by hand."
  [units months f ps]
  (into {} (for [t months
                 :let [xs (vec (sort (keep #(f % t) units)))]]
             [t (when (>= (count xs) 10) (mapv #(xs (min (dec (count xs)) (long (* % (count xs))))) ps))])))

(defn- hinge [x k] (when (and x k) (Math/max 0.0 (- (double x) (double k)))))

(def institutions-names
  [:effectiveness :oil-rents-x-weak :mineral-rents-x-weak :oil12-x-oil-rents-x-weak :metals12-x-mineral-rents-x-weak])

(defn institutions
  "[names f]: government effectiveness (WGI, from 1996) and resource rents
  where the state is weak, alone and times the world price change of the
  resource: easily seized oil and minerals raise risk only where
  institutions are weak (Polterovich, Popov & Tonis 2007; Korotayev et al.)."
  [db _units _months]
  (let [share (fn [v lag] [:div {:var v :read [:value] :stale 30 :lag lag} 100.0])
        ge {:var "state/government_effectiveness" :read [:value] :stale 30 :lag 12}
        weak [:max [:neg ge] 0.0]
        oil (share "energy/oil_rents_gdp" 24)
        mineral (share "energy/mineral_rents_gdp" 24)
        world12 (fn [v] {:var v :unit "world" :read [:change 12] :stale 30})
        metals12 (into [:mean-of] (map world12 ["commodities/copper" "commodities/aluminium" "commodities/nickel"]))
        exprs [ge [:mul oil weak] [:mul mineral weak] [:mul (world12 "energy/oil_brent") [:mul oil weak]] [:mul metals12 [:mul mineral weak]]]]
    [institutions-names (:row (sg/assemble db (mapv (fn [n e] {:name n :expr e}) institutions-names exprs)))]))

(def youth-names [:tertiary :tertiary5 :youth-unemployment-x-urban :educated-idle])

(defn youth
  "[names f]: the educated-youth mechanism (Korotayev & Zinkina 2022): fast
  growth in tertiary enrolment with young people out of work in the cities;
  tertiary enrolment, its five-year change, youth unemployment times the
  urban share, and all three together."
  [db _units _months]
  (let [share (fn [v rd lag] [:div {:var v :read rd :stale 30 :lag lag} 100.0])
        tert5 (share "people/tertiary_enrolment" [:change 60] 24)
        yu-urban [:mul (share "people/youth_unemployment" [:value] 12) (share "people/urban_share" [:value] 12)]
        exprs [(share "people/tertiary_enrolment" [:value] 24) tert5 yu-urban [:mul [:max tert5 0.0] yu-urban]]]
    [youth-names (:row (sg/assemble db (mapv (fn [n e] {:name n :expr e}) youth-names exprs)))]))

(def nonlinear-names [:log-income :income-above-low :income-above-high :gini :gini-above-median])

(defn nonlinear
  "[names f]: income and inequality as piecewise-linear curves, so a risk
  can rise and then fall (unarmed revolution peaks at middle incomes,
  Ustyuzhanin, Fain & Korotayev): log income per head with hinges at the
  month's tertiles across countries, and the Gini index with a hinge at its
  median."
  [db units months]
  ;; income per head is stored as its log (variables.tsv)
  (let [income (fn [u t] (some-> (db [u "economy/gdp_per_capita"]) (sk/value (- t 12) {:stale 30})))
        gini (fn [u t] (some-> (db [u "people/gini"]) (sk/value (- t 12) {:stale 60})))
        ik (quantiles-by-month units months income [(/ 1.0 3.0) (/ 2.0 3.0)])
        gk (quantiles-by-month units months gini [0.5])]
    [nonlinear-names
     (fn [unit t]
       (let [y (income unit t) gi (gini unit t)]
         [y (hinge y (first (ik t))) (hinge y (second (ik t))) (some-> gi (/ 100.0)) (some-> (hinge gi (first (gk t))) (/ 100.0))]))]))

(def regime-names
  [:democracy :democracy-above-median :middling :liberal-gap :civil-society :physical-integrity :corruption])

(defn regime
  "[names f] from V-Dem: electoral democracy, as a curve (a hinge at the
  month's median across countries, and democracy times its distance from
  full democracy, which peaks in the middle: non-violent destabilization
  goes with middling democracy, Korotayev 2024), the gap between liberal and
  electoral democracy (elections without constraints), civil society,
  freedom from political violence and corruption."
  [db units months]
  (let [dem (fn [u t] (some-> (db [u "regime/electoral_democracy"]) (sk/value t {:stale 30})))
        mk (quantiles-by-month units months dem [0.5])]
    [regime-names
     (fn [unit t]
       (let [g (getter db unit)
             d (dem unit t)]
         [d (hinge d (first (mk t))) (when d (* d (- 1.0 d)))
          (minus (g "regime/electoral_democracy" t) (g "regime/liberal_democracy" t))
          (g "regime/civil_society" t) (g "regime/physical_integrity" t) (g "regime/corruption" t)]))]))

(def leaders-names [:military-executive :since-election :election-due :since-regime-change])

(defn leaders
  "[names f] from V-Dem, as published by each month: the military's part in
  the executive (coup-prone, Powell 2012), years since the last national
  election over ten and the share of the country's own usual gap between
  elections that has passed (contests near and past due), and how recently
  the regime type changed, exp(-years/5) (0 if never): new regimes are the
  unstable ones (Goldstone et al. 2010). The election cycle is each
  country's own, from its past elections."
  [db _units _months]
  [leaders-names
   (fn [unit t]
     (let [g (getter db unit)
           elections (sort (distinct (mapcat #(some-> (db [unit %]) (sk/periods-where t (fn [v] (> v 0.5))))
                                             ["regime/election_legislative" "regime/election_presidential"])))
           since (when (seq elections) (/ (- t (last elections)) 12.0))
           gap (sk/median-gap elections)
           change (some-> (db [unit "regime/regime_type"]) (sk/last-change t))
           typed (some-> (db [unit "regime/regime_type"]) (sk/value t))]
       [(g "regime/military_executive" t)
        (some-> since (min 10.0) (/ 10.0))
        (when (and since gap (pos? gap)) (min 2.0 (/ (* 12.0 since) gap)))
        (when typed (if change (Math/exp (- (/ (- t change) 60.0))) 0.0))]))])

(def tot-names [:tot12 :tot3 :tot12-fall :tot-vol :tot-vol-x-primary])

(defn terms-of-trade
  "[names f] from the IMF's commodity terms of trade by country (fixed
  weights, net exports to GDP): its change over 12 and 3 months, the fall
  alone (downturns raise civil-war risk, Brückner & Ciccone 2010), and its
  volatility over 12 months, alone and times the primary share of output
  (agriculture and rents): commodity volatility, not credit, predicts
  banking crises where the primary sector is large (Eberhardt & Presbitero
  2021)."
  [db _units _months]
  (let [tot12 {:var "trade/commodity_tot" :read [:change 12] :stale 30}
        vol {:var "trade/commodity_tot" :read [:volatility 12] :stale 6}
        primary [:div [:sum-or-zero {:var "economy/agriculture_share" :read [:value] :stale 30 :lag 24}
                             {:var "energy/resource_rents_gdp" :read [:value] :stale 30 :lag 24}] 100.0]]
    [tot-names
     (:row (sg/assemble db [{:name :tot12 :expr tot12}
                            {:name :tot3 :expr {:var "trade/commodity_tot" :read [:change 3] :stale 30}}
                            {:name :tot12-fall :expr [:min tot12 0.0]}
                            {:name :tot-vol :expr vol}
                            {:name :tot-vol-x-primary :expr [:mul vol primary]}]))]))

(def fx-names [:peg :falling :anchor-usd :anchor-euro :anchor-gbp :anchor-cny :anchor-rub :tot-vol-x-peg-x-primary])

(defn fx
  "[names f] from the de facto exchange-rate regimes (Ilzetzki, Reinhart &
  Rogoff): pegged, freely falling, the currency anchored to, and commodity
  terms-of-trade volatility where the currency is pegged and the primary
  sector large, where commodity volatility rather than credit predicts
  banking crises (Eberhardt & Presbitero 2021)."
  [db _units _months]
  (let [v (fn [var] {:var var :read [:value] :stale 30})
        vol {:var "trade/commodity_tot" :read [:volatility 12] :stale 6}
        primary [:div [:sum-or-zero {:var "economy/agriculture_share" :read [:value] :stale 30 :lag 24}
                             {:var "energy/resource_rents_gdp" :read [:value] :stale 30 :lag 24}] 100.0]]
    [fx-names
     (:row (sg/assemble db (conj (mapv (fn [n var] {:name n :expr (v var)}) (pop fx-names)
                                       ["finance/fx_peg" "finance/fx_falling" "finance/anchor_usd" "finance/anchor_euro"
                                        "finance/anchor_gbp" "finance/anchor_cny" "finance/anchor_rub"])
                                 {:name :tot-vol-x-peg-x-primary :expr [:mul vol [:mul (v "finance/fx_peg") primary]]})))]))

(def market-calm-names [:vol-gap :vol-gap5])

(defn market-calm
  "[names f]: share-price volatility over the last year against its mean
  over the five years before (log), and that gap averaged over the last five
  years: calm, and calm that has lasted, which predicted banking crises
  where the level of volatility did not (Danielsson, Valenzuela & Zer 2018)."
  [db _units _months]
  [market-calm-names
   (fn [unit t]
     (when-let [s (db [unit "markets/share_prices"])]
       (let [vols (mapv #(sk/volatility s (- t (* 3 %)) 12 {:stale 6}) (range 40))
             gap (fn [k] (let [v (vols k) before (keep vols (range (inc k) (+ k 21)))]
                           (when (and v (pos? v) (>= (count before) 12))
                             (let [m (/ (reduce + before) (count before))]
                               (when (pos? m) (Math/log (/ v m)))))))
             g0 (gap 0)
             gs (keep gap (range 20))]
         [g0 (when (and g0 (>= (count gs) 12)) (/ (reduce + gs) (count gs)))])))])

(def presence
  "Groups of inputs that share a source: one indicator each. A source that
  starts or stops at a date (world prices, the VIX, the Penn World Table's
  core) has its own, or its zeros would stand in for the period."
  {:financial [[:credit3 :hh-credit3 :credit-gap :dsr3] [:house3] [:equity3 :runup2 :equity-vol] [:curve]
               [:vix :vix-x-credit3]]
   :political [[:food-inflation] [:fragility] [:gdp-growth :inflation] [:youth-unemployment]
               [:temperature :precipitation] [:protest3 :violence3]
               [:world-food12 :food12-x-imports :food12-x-fragility] [:oil12-x-imports :oil12-x-exports]]
   :political-economy [[:profit-rate :profit-rate3 :labor-share3] [:uneven-growth] [:rents-x-core-profit] [:core-profit3]]
   :structure [[:agriculture :manufacturing :services] [:fuel-exports :food-exports :metal-exports] [:hightech-exports]
               [:food12-x-agriculture :food12-x-food-exports :food12-x-imports-x-low-yield]
               [:metals12-x-metal-exports] [:oil12-x-rents :oil12-x-manufacturing]]
   :institutions [[:effectiveness] [:oil-rents-x-weak :mineral-rents-x-weak]
                  [:oil12-x-oil-rents-x-weak] [:metals12-x-mineral-rents-x-weak]]
   :youth [[:tertiary :tertiary5] [:youth-unemployment-x-urban]]
   :nonlinear [[:log-income] [:gini]]
   :regime [[:democracy :liberal-gap :civil-society :physical-integrity :corruption]]
   :terms-of-trade [[:tot12 :tot3 :tot-vol]]
   :fx [[:peg :falling] [:anchor-usd :anchor-euro :anchor-gbp :anchor-cny :anchor-rub]]
   :market-calm [[:vol-gap :vol-gap5]]
   :leaders [[:military-executive :since-regime-change] [:since-election] [:election-due]]})

(defn lapsed-labels
  "The lapse flags of a family's presence groups, one per group."
  [family]
  (vec (for [g (presence family)] (keyword (str (name (first g)) "-lapsed")))))

(defn vectorizer
  "[labels f] for the inputs of `build` (a thunk giving [names g], g of
  unit and month the raw values, nil for missing) and its presence `groups`
  (a family's in `presence`); f of unit and month gives the doubles: the
  inputs, missing as 0, then per group whether its source is known for the
  unit, then whether it has lapsed.

  A source a unit has never had reads zeros and absent, as before. One
  that has published for the unit but has nothing fresh at t (past its
  staleness, or stopped) is not absent: it keeps its last values, read with
  the staleness ignored and still only what was published by t, and is
  flagged lapsed. So a source that stops for every country at once leaves
  the forecasts where they were; the lapse flag is a pattern of its own,
  its coefficient given a prior on its own scale (augur.logit :raw, from
  bnm.onsets), so it stays at zero until lapses appear with outcomes and
  then learns from them; when the source resumes its values come in fresh
  through their own coefficients. An input in no group keeps its last
  value the same way."
  [build groups]
  (let [[names f] (build)
        [_ g] (binding [sk/*keep-stale* true] (build))
        carried (fn [u t] (binding [sk/*keep-stale* true] (vec (g u t))))
        pos (zipmap names (range))
        grouped (set (mapcat identity groups))
        loose (vec (remove grouped names))
        labels (-> (vec names)
                   (into (for [gr groups] (keyword (str (name (first gr)) "-present"))))
                   (into (for [gr groups] (keyword (str (name (first gr)) "-lapsed")))))]
    [labels
     (fn [u t]
       (let [fresh (vec (f u t))
             old (delay (carried u t))
             has? (fn [vs gr] (some #(nth vs (pos %)) gr))
             state (mapv #(cond (has? fresh %) :fresh (has? @old %) :lapsed :else :absent) groups)
             take-old (fn [vs ks] (reduce #(assoc %1 (pos %2) (nth @old (pos %2))) vs ks))
             vs (reduce (fn [vs [gr st]] (if (= :lapsed st) (take-old vs gr) vs)) fresh (map vector groups state))
             vs (take-old vs (filter #(nil? (nth vs (pos %))) loose))]
         (double-array (concat (map #(if % (double %) 0.0) vs)
                               (map #(if (= :absent %) 0.0 1.0) state)
                               (map #(if (= :lapsed %) 1.0 0.0) state)))))]))

(def family
  {"banking_crisis" :financial "market_crash" :financial})

(defn family-of [kind] (get family kind :political))

;; --- the event model's state -------------------------------------------------------------------

(def event-channels ["protest" "violence" "coercion" "verbal-conflict"])

(def event-labels
  (conj (vec (for [c event-channels f [:growth :excess]] (keyword (str c "-" (name f)))))
        :event-present))

(defn load-event-state
  "The event model's view of each country at each forecast origin of a
  training run (data/runs/<run>/rows): per channel the growth it forecasts
  for the next quarter, log((1+mean)/(1+last)), and its probability of
  escalation above the historical rate. Known at the origin, so a quarter's
  row uses the origin inside it. {[unit quarter] double[]}."
  [run]
  (let [dir (io/file "data/runs" run "rows")
        ci (zipmap event-channels (range))
        n (count event-labels)]
    (into {}
          (for [f (sort-by #(.getName ^java.io.File %) (.listFiles dir))
                :let [nm (.getName f)
                      q (quot (+ (* 12 (parse-long (subs nm 0 4))) (dec (parse-long (subs nm 4 6)))) 3)]
                [unit xs] (with-open [r (io/reader f)]
                            (reduce (fn [acc line]
                                      (let [[id level ch _ last _ mean _ _ _ p-esc p-hist] (str/split line #"\t" -1)]
                                        (if-let [i (and (= level ":country") (ci ch))]
                                          (let [^doubles a (or (acc id) (doto (double-array n) (aset (dec n) 1.0)))]
                                            (aset a (* 2 i) (Math/log (/ (+ 1.0 (parse-double mean)) (+ 1.0 (parse-double last)))))
                                            (aset a (inc (* 2 i)) (- (parse-double p-esc) (parse-double p-hist)))
                                            (assoc acc id a))
                                          acc)))
                                    {} (line-seq r)))]
            [[unit q] xs]))))

;; --- the event-code mix ------------------------------------------------------------------------

(defn load-event-counts
  "scripts/event-mix.sh's table as {[unit quarter] {type count}}."
  [path]
  (with-open [r (io/reader path)]
    (reduce (fn [acc line]
              (let [[unit q t n] (str/split line #"\t")]
                (assoc-in acc [[unit (parse-long q)] t] (parse-double n))))
            {} (line-seq r))))

(defn load-event-dyads
  "scripts/event-dyads.sh's table as {quarter {[a b] {:coop :conflict}}},
  countries only."
  [path]
  (with-open [r (io/reader path)]
    (reduce (fn [acc line]
              (let [[a b q k n] (str/split line #"\t")]
                (if (and (geo/country? a) (geo/country? b))
                  (assoc-in acc [(parse-long q) [a b] (keyword k)] (parse-double n))
                  acc)))
            {} (line-seq r))))

(defn load-ties
  "Tie features per country and quarter (bnm.ties), partners near when they
  share a subregion: {[unit quarter] double[]}, a quarter's known at its end."
  [dyads-path mix-path]
  (ties/features (load-event-dyads dyads-path) (load-event-counts mix-path)
                 (fn [a b] (= (geo/parents a) (geo/parents b)))))

(def cow-overrides
  "Correlates of War codes whose names bnm.geo does not resolve, for states
  that exist now."
  {"56" "LCA" "57" "VCT" "58" "ATG" "60" "KNA" "210" "NLD" "260" "DEU" "678" "YEM" "987" "FSM"})

(defn load-cow-codes
  "{cow-code iso3} from the Correlates of War state list."
  [path]
  (into {} (for [line (rest (str/split (slurp path) #"\r\n?|\n"))
                 :let [[_ c n] (str/split line #",")
                       iso (or (cow-overrides c) (geo/resolve-name n))]
                 :when iso]
             [c iso])))

(defn load-un-agreement
  "{year {[a b] agreement}} (pairs sorted, ISO3) from Voeten's UN General
  Assembly agreement scores (Harvard Dataverse doi:10.7910/DVN/LEJUQZ, CC0):
  the share of identical votes only. The file's ideal points are
  re-estimated over all years in every release, not point in time, and are
  not read (bnm-e69)."
  [path codes-path]
  (let [iso (load-cow-codes codes-path)]
    (with-open [r (io/reader path)]
      (reduce (fn [acc line]
                (let [f (mapv #(str/replace % "\"" "") (str/split line #","))
                      a (iso (f 2)) b (iso (f 3)) agree (parse-double (f 4)) year (parse-long (f 5))]
                  (if (and a b agree year (not= a b))
                    (assoc-in acc [year (if (neg? (compare a b)) [a b] [b a])] agree)
                    acc)))
              {} (rest (line-seq r))))))

(def un-release-quarter
  "The quarter of the following year from which a General Assembly
  session's agreement scores are known: Voeten's annual release comes
  months after the September-December session (bnm-e69; the third quarter
  a conservative reading of its usual mid-year release)."
  2)

(def un-max-stale
  "Years past the newest released session the scores are carried before a
  country has no UN partners (bnm-e69)."
  2)

(defn un-weights
  "A function of the quarter giving {country {partner weight}}: each
  country's `k` partners that voted most like it in the newest General
  Assembly session released by then (`un-release-quarter`), weighted by
  agreement; none before the first release or more than `un-max-stale`
  years past the newest."
  [agreement k]
  (memoize
   (fn [q]
     (let [wanted (- (quot q 4) (if (>= (mod q 4) un-release-quarter) 1 2))
           year (some #(when (contains? agreement %) %) (range wanted (- wanted un-max-stale 1) -1))
           by (reduce-kv (fn [acc [a b] v] (-> acc (assoc-in [a b] v) (assoc-in [b a] v))) {} (get agreement year {}))]
       (into {} (for [[c ps] by
                      :let [top (take k (sort-by (comp - val) ps))
                            total (reduce + (map val top))]
                      :when (pos? total)]
                  [c (into {} (for [[p v] top] [p (/ v total)]))]))))))

(defn load-ties-un
  "Tie features (bnm.ties) with partners weighted by UN voting agreement."
  [dyads-path mix-path un-path codes-path]
  (ties/features (load-event-dyads dyads-path) (load-event-counts mix-path)
                 (fn [a b] (= (geo/parents a) (geo/parents b)))
                 {:weights-of (un-weights (load-un-agreement un-path codes-path) ties/top-k)}))

(defn load-event-calm
  "Long calm and breaks in each country's event stream (bnm.calm) from
  scripts/event-mix.sh's table: {[unit quarter] double[]}."
  [path]
  (let [by-unit (with-open [r (io/reader path)]
                  (reduce (fn [acc line]
                            (let [[unit q t n] (str/split line #"\t")]
                              (update-in acc [unit (parse-long q)] (fnil assoc {}) t (parse-double n))))
                          {} (line-seq r)))]
    (into {} (for [[unit qs] by-unit
                   [q x] (calm/features (into (sorted-map) qs))]
               [[unit q] x]))))

(def sync-window "Quarters each correlation is taken over." 12)

(defn- channel-series
  "{unit {quarter [log share per calm channel]}}, every quarter from the
  unit's first to its last, a quarter without events carrying the last."
  [path]
  (let [by-unit (with-open [r (io/reader path)]
                  (reduce (fn [acc line]
                            (let [[unit q t n] (str/split line #"\t")]
                              (update-in acc [unit (parse-long q)] (fnil assoc {}) t (parse-double n))))
                          {} (line-seq r)))]
    (into {} (for [[unit qs] by-unit
                   :let [q0 (apply min (keys qs)) q1 (apply max (keys qs))]]
               [unit (loop [q q0 last nil out (transient {})]
                       (if (> q q1)
                         (persistent! out)
                         (let [cs (get qs q)
                               n (reduce + (vals cs))
                               x (if (pos? (or n 0))
                                   (mapv (fn [[_ t]] (Math/log (/ (+ 0.5 (get cs t 0.0)) (+ 1.0 n)))) calm/channels)
                                   last)]
                           (recur (inc q) x (if x (assoc! out q x) out)))))]))))

(defn- window-of [series unit q j]
  (let [s (series unit)]
    (when s
      (let [xs (keep #(some-> (s %) (nth j)) (range (- q (dec sync-window)) (inc q)))]
        (when (= sync-window (count xs)) (vec xs))))))

(def sync-names
  (vec (concat (for [[c _] calm/channels] (keyword (str c "-biomarker")))
               (for [[c _] calm/channels] (keyword (str c "-world-sync")))
               ;; a subregion or world without two full windows is missing, not calm
               [:biomarker-present :world-sync-present])))

(defn load-event-sync
  "Per country and quarter, per calm channel: the subregion's dynamical
  network biomarker (bnm.sync/biomarker against forty fixed outsiders), log1p,
  and the world's one-factor share (bnm.sync/first-share), over the last
  `sync-window` quarters: {[unit quarter] double[]}."
  [path]
  (let [series (channel-series path)
        units (sort (keys series))
        sub (into {} (for [u units :let [s (first (geo/parents u))] :when s] [u s]))
        members (group-by sub units)
        qs (sort (distinct (mapcat keys (vals series))))
        nch (count calm/channels)
        world (into {} (for [q qs]
                         [q (mapv (fn [j] (sync/first-share (keep #(window-of series % q j) units))) (range nch))]))
        region (memoize
                (fn [s q]
                  (let [outsiders (take 40 (sort-by hash (remove #(= s (sub %)) units)))]
                    (mapv (fn [j]
                            (sync/biomarker (keep #(window-of series % q j) (members s))
                                            (keep #(window-of series % q j) outsiders)))
                          (range nch)))))]
    (into {} (for [u units :when (sub u)
                   q (keys (series u))
                   :let [b (region (sub u) q) w (world q)]
                   :when (some some? (concat b w))]
               [[u q] (double-array (concat (map #(if % (Math/log1p %) 0.0) b) (map #(or % 0.0) w)
                                            [(if (some some? b) 1.0 0.0) (if (some some? w) 1.0 0.0)]))]))))

(def break-names
  (vec (for [[c _] calm/channels f ["break-recent" "run-length"]] (keyword (str c "-" f)))))

(defn load-event-breaks
  "Per country and quarter, per calm channel's log share: the chance its
  level broke in the last two quarters and log1p of the expected run since
  the last break (bnm.changepoint, a break expected every twenty quarters,
  run spreads learned from a prior of 0.25): {[unit quarter] double[]}."
  [path]
  (let [series (channel-series path)]
    (into {} (for [[u s] series
                   :let [qs (sort (keys s))
                         per (mapv (fn [j] (cp/run (mapv #(nth (s %) j) qs) {:hazard (/ 1.0 20) :recent 2 :prior-var 0.25 :max-run 400}))
                                   (range (count calm/channels)))]
                   [i q] (map-indexed vector qs)]
               [[u q] (double-array (mapcat (fn [out] (let [{:keys [recent run]} (out i)] [recent (Math/log1p run)])) per))]))))

(def departure-names [:channel-corr-shift :channel-spread-shift])

(defn load-event-departure
  "Per country and quarter, how far its calm channels' correlations and
  spreads over the last `sync-window` quarters sit from all its quarters
  before (bnm.sync/departure): {[unit quarter] double[]}."
  [path]
  (let [series (channel-series path)]
    (into {} (for [[u s] series
                   :let [qs (sort (keys s))]
                   [i q] (map-indexed vector qs)
                   :let [d (sync/departure (mapv s (take (inc i) qs)) sync-window)]
                   :when d]
               [[u q] (double-array d)]))))

(defn load-event-mix
  "The event-code mix of each country at each quarter (bnm.mix) from
  scripts/event-mix.sh's table (country, quarter, type, count): {[unit
  quarter] double[]}, a quarter's row known at its end."
  [path]
  (let [by-unit (with-open [r (io/reader path)]
                  (reduce (fn [acc line]
                            (let [[unit q t n] (str/split line #"\t")]
                              (update-in acc [unit (parse-long q)] (fnil assoc {}) t (parse-double n))))
                          {} (line-seq r)))]
    (into {} (for [[unit qs] by-unit
                   [q x] (mix/features (into (sorted-map) qs))]
               [[unit q] x]))))
