(ns bnm.leak-attribution
  "Leak-free skill, step 1 (bnm-7yg.8.3.7, registered in docs/CALIBRATION.md):
  where t168-sov-boc's lost skill came from. Each input's within-origin AUC
  on the year country rows at December origins, its direction fixed on
  1975-2002 and scored once on 2003-2022, read two or three ways.

    jolt -A:tools -M -m bnm.leak-attribution [run]          (step 1)
    jolt -A:tools -M -m bnm.leak-attribution banking [run]  (step 1b)
    jolt -A:tools -M -m bnm.leak-attribution growth-honest [run]  (step 2a)
    jolt -A:tools -M -m bnm.leak-attribution regimes [run]  (step 2d A)
    jolt -A:tools -M -m bnm.leak-attribution world [run]  (step 2e)
    jolt -A:tools -M -m bnm.leak-attribution quiet [run]  (step 2f)
  (t177-avail's outcomes by default)"
  (:require [bnm.lattice-banking :as lb]
            [bnm.known :as kn]
            [bnm.lattice-political :as lp]
            [bnm.macrohistory :as mh]
            [bnm.named :as nm]
            [bnm.political-gauges :as pg]
            [bnm.slow-train :as st]
            [bnm.stocks :as sk]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(defn- year-rows
  "{[place origin] (f fields)} of `kind`'s December year country rows in run
  `run` (fields: scale place origin p outcome) where (f fields) is not nil."
  [run kind f]
  (into {} (for [l (str/split-lines (slurp (str "data/runs/" run "/" kind "/forecasts.tsv")))
                 :let [[s place o :as fields] (str/split l #"\t" -1)
                       o (parse-long o)]
                 :when (and (= "year" s) (= 3 (count place)) (= 11 (mod o 12)))
                 :let [v (f fields)]
                 :when (some? v)]
             [[place o] v])))

(defn outcomes
  "{[place origin] y} of `kind`'s resolved December year country rows in run `run`."
  [run kind]
  (year-rows run kind (fn [[_ _ _ _ y]] (when (#{"true" "false"} y) (= "true" y)))))

(defn- pairs
  "[wins pairs] within one origin's rows [[x y] ...]: each onset row against
  each quiet row, a tie half."
  [rows]
  (let [pos (keep (fn [[x y]] (when y x)) rows)
        neg (keep (fn [[x y]] (when-not y x)) rows)]
    [(reduce + 0.0 (for [a pos b neg] (cond (> a b) 1.0 (= a b) 0.5 :else 0.0)))
     (* (count pos) (count neg))]))

(defn within-auc
  "Within-origin AUC of `by-origin` ({origin [[x y] ...]}), pooled by pairs;
  nil without a pair."
  [by-origin]
  (let [[w n] (reduce (fn [[w n] rows] (let [[a b] (pairs rows)] [(+ w a) (+ n b)])) [0.0 0] (vals by-origin))]
    (when (pos? n) (/ w n))))

(defn- boot-auc
  "Sorted within-origin AUCs of `f` over 2000 draws of the origins `os` with
  replacement (seed 1); `f` takes a vector of drawn origins."
  [os f]
  (let [r (java.util.Random. 1)
        os (vec os)]
    (when (seq os)
      (vec (sort (keep (fn [_] (f (mapv (fn [_] (os (.nextInt r (count os)))) os))) (range 2000)))))))

(defn- ends [boot]
  (when (seq boot)
    [(nth boot (int (* 0.05 (count boot)))) (nth boot (int (* 0.95 (count boot))))]))

(defn score-on
  "{:dir :auc :lo :hi :n} of feature values `xs` ({[place origin] x}) against
  `ys`: the direction (+1/-1) from origins where `fit?` holds, the AUC on
  origins where `test?` holds in that direction, with a 90% interval over
  origin years (2000 draws)."
  [xs ys fit? test?]
  (let [rows (for [[k y] ys :let [x (get xs k)] :when (some? x)] [(second k) (double x) y])
        split (fn [pred] (reduce (fn [m [o x y]] (if (pred o) (update m o (fnil conj []) [x y]) m)) {} rows))
        dir (if (some-> (within-auc (split fit?)) (< 0.5)) -1.0 1.0)
        t (update-vals (split test?) (fn [rs] (mapv (fn [[x y]] [(* dir x) y]) rs)))
        [lo hi] (ends (boot-auc (keys t) (fn [os] (within-auc (into {} (map-indexed (fn [j o] [j (t o)]) os))))))]
    {:dir dir :auc (within-auc t) :n (reduce + 0 (map count (vals t))) :lo lo :hi hi}))

(defn score
  "score-on with the direction from origins before 2003, scored on 2003-2022."
  [xs ys]
  (score-on xs ys #(< (quot % 12) 2003) #(<= 2003 (quot % 12) 2022)))

(defn- fmt [{:keys [dir auc lo hi n]}]
  (if auc (format "%+.0f %.3f [%.3f %.3f] n=%d" dir auc lo hi n) "      -"))

(defn growth-features
  "{:revised {name {[place origin] x}} :published ... :revision ...}: the year
  row's inputs on the file's revised values and as published (Maddison, NMC
  and V-Dem editions), and the revision of log GDP per head and growth3."
  [ks]
  (let [variables (st/read-variables "data/slow/variables.tsv")
        db (nm/load-series "data/slow/series.tsv" variables)
        wdi (lp/wdi-reader db (nm/wdi-series variables))
        annual (merge (pg/read-annual) (lb/read-annual) (pg/read-annual "data/derived/fiscal.csv"))
        pv (lp/political-vintages annual)
        ix (zipmap pg/year-names (range))
        row (fn [[u t] vintages] (pg/year-row annual wdi u (lp/year-row-year t nil) (lp/year-row-opts t vintages)))
        rev (into {} (for [k ks] [k (row k nil)]))
        pub (into {} (for [k ks] [k (row k pv)]))
        col (fn [rows n] (into {} (for [[k r] rows :let [x (nth r (ix n))] :when x] [k x])))
        diff (fn [n] (into {} (for [k ks :let [a (nth (rev k) (ix n)) b (nth (pub k) (ix n))] :when (and a b)] [k (- a b)])))]
    {:revised (into {} (for [n pg/year-names] [n (col rev n)]))
     :published (into {} (for [n pg/year-names] [n (col pub n)]))
     :revision {:rel-gdppc (diff :rel-gdppc) :growth3 (diff :growth3)}}))

(defn banking-history
  "{reading {name {[place origin] x}}}: banking's own-history inputs (log
  years since the last known onset, counts in 10 and 30 years) with onsets
  known 12 months on, as the editions listed them, and in the onset month."
  [ks]
  (let [jst (mh/read-jst "data/raw/slow/jst/jst.csv")
        cat (lb/catalogue jst)
        readings {:known-12 (assoc cat :known-lag 12)
                  :editions (lb/with-editions cat (lb/banking-editions jst) true)
                  :ceiling-0 (assoc cat :known-lag 0)}
        feats (fn [c [u t]]
                (when-let [from (get-in c [:from u])]
                  (when (<= from t)
                    (let [known (lb/known-onsets c u t)
                          last-m (last known)]
                      {:since (Math/log (+ 1.0 (/ (- t (or last-m from)) 12.0)))
                       :count10 (double (count (filter #(> % (- t 120)) known)))
                       :count30 (double (count (filter #(> % (- t 360)) known)))}))))]
    (into {} (for [[r c] readings]
               [r (let [fs (into {} (for [k ks :let [f (feats c k)] :when f] [k f]))]
                    (into {} (for [n [:since :count10 :count30]] [n (update-vals fs n)])))]))))

(defn stored-db
  "{[unit var] series} of `vs` from series.tsv dated as the file stores them
  (t168-sov-boc's dating: no editions, no per-country dates)."
  [vs]
  (let [variables (st/read-variables "data/slow/variables.tsv")
        tr (into {} (for [v variables] [(:name v) (:transform v)]))
        acc (java.util.HashMap.)]
    (with-open [r (io/reader "data/slow/series.tsv")]
      (doseq [l (line-seq r)
              :let [[u v _ pend avail value] (str/split l #"\t" -1)]
              :when (vs v)]
        (let [x (parse-double value)
              z (case (tr v) "log" (Math/log (Math/max x 1e-12)) "log1p" (Math/log1p (Math/max x 0.0)) x)]
          (.put acc [u v] (conj (or (.get acc [u v]) []) [(st/month-of pend) (st/month-of avail) z])))))
    (into {} (for [[k es] acc] [k (sk/series es)]))))

(defn banking-inputs
  "{reading {column {[place origin] x}}} of bnm.lattice-banking/extended-table's
  columns at banking's rows `ks`, read legacy (series.tsv's stored dates,
  credit and fx from the whole file, PWT without editions) and now; credit-wide
  also with the as-of choice on the stored dates."
  [ks]
  (let [jst (mh/read-jst "data/raw/slow/jst/jst.csv")
        pwt (#'lb/read-pwt)
        annual (lb/read-annual)
        units (set (map first ks))
        vs #{"finance/credit_gdp" "finance/private_credit_gdp" "finance/fx_per_usd" "finance/household_credit_gdp"}
        variables (st/read-variables "data/slow/variables.tsv")
        old (stored-db vs)
        new (nm/load-series "data/slow/series.tsv" variables {:vars vs})
        ext-now (lb/extended-table jst pwt new units annual {:pwt-vintages (lb/pwt-vintages pwt)})
        ext-old (lb/extended-table jst pwt old units annual {})
        ix (zipmap lb/extended-names (range))
        row-year (fn [t] (#'lb/row-year t true))
        col (fn [ext n] (into {} (for [[u t :as k] ks :let [x (some-> (get ext [u (row-year t)]) (nth (ix n)))] :when x] [k x])))
        sa (fn [ys y] (#'lb/stretch-at ys y))
        whole (fn [db] (into {} (for [[u t :as k] ks :let [y (row-year t) x (sa (lb/credit-by-year db u nil) y)] :when x] [k x])))
        crises (fn [db n] (into {} (for [[u t :as k] ks
                                         :let [y (row-year t)
                                               x (when-let [{:keys [crises covered]} (:v (#'lb/fx-of-unit db u nil))]
                                                   (#'lb/crises-in crises covered y n))]
                                         :when x] [k x])))
        now (into {} (for [n lb/extended-names] [n (col ext-now n)]))
        legacy (merge (into {} (for [n lb/extended-names] [n (col ext-old n)]))
                      {:credit-wide (whole old) :currency-crises3 (crises old 3) :currency-crises10 (crises old 10)})]
    {:legacy legacy :now now :as-of-stored {:credit-wide (col ext-old :credit-wide)}}))

(defn banking-main [run]
  (let [by (outcomes run "banking_crisis")
        {:keys [legacy now as-of-stored]} (banking-inputs (keys by))]
    (println "Leak-free skill, step 1b (bnm-7yg.8.3.7): banking_crisis's extended inputs; within-origin AUC, direction from 1975-2002, scored 2003-2022; outcomes from" run)
    (println (format "  %-22s %-36s %-36s %s" "input" "legacy" "now" "diff"))
    (doseq [n lb/extended-names
            :let [a (score (legacy n) by) b (score (now n) by)]]
      (println (format "  %-22s %-36s %-36s %s" (name n) (fmt a) (fmt b)
                       (if (and (:auc a) (:auc b)) (format "%+.3f" (- (:auc b) (:auc a))) "-"))))
    (println "  credit-wide, the as-of choice on series.tsv's stored dates (the as-of change without the new dating):")
    (println (format "  %-22s %s" "credit-wide" (fmt (score (:credit-wide as-of-stored) by))))
    (shutdown-agents)))

(defn step1-main [run]
  (let [run run
        gy (outcomes run "growth_collapse")
        by (outcomes run "banking_crisis")]
    (println "Leak-free skill, step 1 (bnm-7yg.8.3.7): within-origin AUC, direction from 1975-2002, scored 2003-2022; outcomes from" run)
    (println "\nH1 growth_collapse: the year row on revised values and as published")
    (let [{:keys [revised published revision]} (growth-features (keys gy))]
      (println (format "  %-22s %-36s %-36s %s" "input" "revised" "as published" "diff"))
      (doseq [n pg/year-names
              :let [a (score (revised n) gy) b (score (published n) gy)]]
        (println (format "  %-22s %-36s %-36s %s" (name n) (fmt a) (fmt b)
                         (if (and (:auc a) (:auc b)) (format "%+.3f" (- (:auc b) (:auc a))) "-"))))
      (println "  the revision alone (revised less as published):")
      (doseq [[n xs] revision] (println (format "  %-22s %s" (name n) (fmt (score xs gy))))))
    (println "\nH2 banking_crisis: own history by when onsets are known")
    (let [h (banking-history (keys by))]
      (println (format "  %-10s %-36s %-36s %-36s" "input" "known 12 months on" "editions, 18 months" "onset month (ceiling)"))
      (doseq [n [:since :count10 :count30]]
        (println (format "  %-10s %-36s %-36s %-36s" (name n)
                         (fmt (score (get-in h [:known-12 n]) by))
                         (fmt (score (get-in h [:editions n]) by))
                         (fmt (score (get-in h [:ceiling-0 n]) by))))))
    (shutdown-agents)))

(defn honest-growth-inputs
  "{name {[place origin] x}}: step 2a's inputs at growth's rows `ks`, each as
  a forecaster had it at the origin: first prints from the WDI Database
  Archives' newest edition out, and monthly series as published."
  [ks]
  (let [ed (fn [code] (kn/read-edition-table (str "data/raw/vintages/wdi/" code "/editions.tsv")))
        gdp (ed "NY.GDP.PCAP.KD.ZG")
        pop (ed "SP.POP.GROW")
        latest (fn [st [u t]]
                 (when-let [s (:series (kn/as-of st u t))]
                   (let [ys (filter #(<= % (quot t 12)) (keys s))]
                     (when (seq ys) [s (apply max ys)]))))
        fp (fn [st f] (into {} (for [k ks :let [x (some-> (latest st k) f)] :when x] [k x])))
        vs #{"trade/commodity_tot" "finance/reer" "markets/share_prices" "economy/inflation_monthly"
             "finance/policy_rate" "finance/credit_gdp" "finance/fx_per_usd"}
        db (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") {:vars vs})
        at (fn [v f] (into {} (for [[u t :as k] ks :let [s (db [u v]) x (when s (f s t))] :when x] [k x])))
        chg (fn [months stale] (fn [s t] (sk/change s t months {:stale stale})))]
    {:fp-growth (fp gdp (fn [[s y]] (get s y)))
     :fp-growth3 (fp gdp (fn [[s y]] (let [xs (keep #(get s %) [y (dec y) (- y 2)])] (when (= 3 (count xs)) (reduce + xs)))))
     :fp-pop-growth (fp pop (fn [[s y]] (get s y)))
     :tot12 (at "trade/commodity_tot" (chg 12 6))
     :tot36 (at "trade/commodity_tot" (chg 36 6))
     :reer12 (at "finance/reer" (chg 12 6))
     :infl (at "economy/inflation_monthly" (fn [s t] (sk/value s t {:stale 6})))
     :policy12 (at "finance/policy_rate" (chg 12 6))
     :share12 (at "markets/share_prices" (chg 12 6))
     :credit3 (at "finance/credit_gdp" (chg 36 12))
     :fx-dep (at "finance/fx_per_usd" (chg 12 24))}))

(defn growth-honest-main [run]
  (let [gy (outcomes run "growth_collapse")
        xs (honest-growth-inputs (keys gy))]
    (println "Leak-free skill, step 2a (bnm-7yg.8.3.7): honest inputs for growth_collapse; within-origin AUC, direction before 2003, scored 2003-2022; outcomes from" run)
    (doseq [n [:fp-growth :fp-growth3 :fp-pop-growth :tot12 :tot36 :reer12 :infl :policy12 :share12 :credit3 :fx-dep]
            :let [r (score (xs n) gy)]]
      (println (format "  %-14s %s%s" (name n) (fmt r) (if (some-> (:lo r) (> 0.5)) "  signal" ""))))
    (shutdown-agents)))

(def regime-kinds
  "The kinds the political lattice builds, whose year node reads the year row."
  ["conflict_onset" "war_onset" "protest_surge" "violence_surge" "coup" "growth_collapse" "inflation_crisis"
   "currency_crisis" "food_price_shock" "fiscal_consolidation" "sovereign_default" "market_crash"])

(defn waves-in
  "The set of `ys`'s December origins in years `from`-`to` whose onset rate is
  at least 1.5 times the mean rate over those origins."
  [ys from to]
  (let [by (group-by (comp second key) (filter #(<= from (quot (second (key %)) 12) to) ys))
        rate (into {} (for [[o rs] by] [o (/ (double (count (filter val rs))) (count rs))]))
        mean (/ (reduce + (vals rate)) (max 1 (count rate)))]
    (set (for [[o r] rate :when (>= r (* 1.5 mean))] o))))

(defn waves
  "The set of wave origins of `ys` ({[place origin] y}), December 2003-2022."
  [ys]
  (waves-in ys 2003 2022))

(defn regime-score
  "[wave-auc quiet-auc dir] of `xs` against `ys`, the direction set on
  1975-2002 over all origins."
  [xs ys wave?]
  (let [rows (for [[k y] ys :let [x (get xs k)] :when (some? x)] [(second k) (double x) y])
        split (fn [pred] (reduce (fn [m [o x y]] (if (pred o) (update m o (fnil conj []) [x y]) m)) {} rows))
        dir (if (some-> (within-auc (split #(< (quot % 12) 2003))) (< 0.5)) -1.0 1.0)
        flip (fn [m] (update-vals m (fn [rs] (mapv (fn [[x y]] [(* dir x) y]) rs))))
        test? #(<= 2003 (quot % 12) 2022)]
    [(within-auc (flip (split #(and (test? %) (wave? %)))))
     (within-auc (flip (split #(and (test? %) (not (wave? %))))))
     dir]))

(defn regimes-main [run]
  (let [ys (into {} (for [k regime-kinds] [k (outcomes run k)]))
        ks (distinct (mapcat keys (vals ys)))
        {:keys [published]} (growth-features ks)]
    (println "Leak-free skill, step 2d A (bnm-7yg.8.3.7): year-row inputs as published, within-origin AUC in wave and quiet origins (2003-2022), direction from 1975-2002; outcomes from" run)
    (println "regime-dependent: at least 0.6 in one regime and at most 0.4 in the other")
    (doseq [k regime-kinds
            :let [y (ys k) w (waves y)]]
      (println (format "\n%s: %d wave origins %s" k (count w) (vec (sort (map #(quot % 12) w)))))
      (doseq [n pg/year-names
              :let [[a b d] (regime-score (published n) y w)]
              :when (and a b)]
        (println (format "  %-22s %+.0f  wave %.3f  quiet %.3f%s" (name n) d a b
                         (if (or (and (>= a 0.6) (<= b 0.4)) (and (<= a 0.4) (>= b 0.6))) "  REGIME-DEPENDENT" "")))))
    (shutdown-agents)))

(defn origin-auc
  "AUC of `vals` ({origin x}) for the origins in `waves` against the rest,
  ties half; nil without both."
  [vals waves]
  (let [pos (keep (fn [[o x]] (when (waves o) x)) vals)
        neg (keep (fn [[o x]] (when-not (waves o) x)) vals)
        n (* (count pos) (count neg))]
    (when (pos? n)
      (/ (reduce + 0.0 (for [a pos b neg] (cond (> a b) 1.0 (= a b) 0.5 :else 0.0))) n))))

(defn world-main [run]
  (let [decembers (for [y (range 1980 2023)] (+ 11 (* 12 y)))
        vs #{"finance/vix" "finance/spread_baa" "finance/curve_10y3m" "commodities/all_index" "finance/credit_gdp"}
        db (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") {:vars vs})
        at (fn [k f] (into {} (for [o decembers :let [s (db k) x (when s (f s o))] :when x] [o x])))
        units (set (for [[[u v] _] db :when (= v "finance/credit_gdp")] u))
        wc (nm/world-credit db units decembers)
        gdp (kn/read-edition-table "data/raw/vintages/wdi/NY.GDP.PCAP.KD.ZG/editions.tsv")
        neg-share (fn [o]
                    (let [e (last (filter #(<= (long (:published %)) (long o)) gdp))]
                      (when e
                        (let [xs (keep (fn [[_ s]] (let [ys (filter #(<= % (quot o 12)) (keys s))]
                                                     (when (seq ys) (get s (apply max ys)))))
                                       (:rows e))]
                          (when (seq xs) (/ (double (count (filter neg? xs))) (count xs)))))))
        gauges {:vix (at ["world" "finance/vix"] #(sk/value %1 %2 {:stale 3}))
                :baa (at ["USA" "finance/spread_baa"] #(sk/value %1 %2 {:stale 3}))
                :curve (at ["USA" "finance/curve_10y3m"] #(sk/value %1 %2 {:stale 3}))
                :commodities12 (at ["world" "commodities/all_index"] #(sk/change %1 %2 12 {:stale 6}))
                :world-credit3 (into {} (for [o decembers :let [x (get wc o)] :when x] [o x]))
                :neg-growth-share (into {} (for [o decembers :let [x (neg-share o)] :when x] [o x]))}]
    (println "Leak-free skill, step 2e (bnm-7yg.8.3.7): world gauges at December origins, wave against quiet origins; outcomes from" run)
    (doseq [k ["growth_collapse" "market_crash"]
            :let [w (waves-in (outcomes run k) 1980 2022)]]
      (println (format "\n%s: wave origins %s" k (vec (sort (map #(quot % 12) w)))))
      (doseq [[g xs] gauges
              :let [fit (into {} (filter #(< (quot (key %) 12) 2003) xs))
                    test (into {} (filter #(<= 2003 (quot (key %) 12)) xs))
                    dir (if (some-> (origin-auc fit w) (< 0.5)) -1.0 1.0)
                    a (origin-auc (update-vals test #(* dir %)) w)
                    nw (count (filter w (keys test)))]]
        (println (format "  %-17s %+.0f  AUC 2003-2022 %s (%d wave, %d quiet)%s  at waves: %s" (name g) dir
                         (if a (format "%.3f" a) "-") nw (- (count test) nw)
                         (if (some-> a (>= 0.75)) "  MARKS" "")
                         (str/join " " (for [o (sort w) :let [x (get xs o)] :when x] (format "%d:%.2f" (quot o 12) (double x))))))))
    (shutdown-agents)))

(defn zscores
  "{[place origin] z} over rows `ks`: `xs` standardised within each origin over
  its present values; a missing value, or an origin without spread, is 0."
  [xs ks]
  (let [stats (into {} (for [[o grp] (group-by second ks)
                             :let [vs (keep xs grp) n (count vs)]
                             :when (> n 1)]
                         (let [m (/ (reduce + vs) n)
                               sd (Math/sqrt (/ (reduce + (map #(let [d (- % m)] (* d d)) vs)) (dec n)))]
                           [o [m sd]])))]
    (into {} (for [[_ o :as k] ks]
               [k (let [x (get xs k) [m sd] (stats o)]
                    (if (and x sd (pos? sd)) (/ (- x m) sd) 0.0))]))))

(defn composite
  "{[place origin] c}: the sum over `dirs` ({name sign}) of each input's
  within-origin z-score in `inputs` ({name xs}) times its sign."
  [inputs dirs ks]
  (let [zs (for [[n d] dirs] [d (zscores (inputs n) ks)])]
    (into {} (for [k ks] [k (reduce + 0.0 (for [[d z] zs] (* d (z k))))]))))

(defn paired-diff
  "{:d :lo :hi}: within-origin AUC of `a` less that of `b` on the rows of
  `ys` both cover at `origins`, with a 90% interval over origin years."
  [a b ys origins]
  (let [rows (fn [xs] (reduce (fn [m [[_ o :as k] y]]
                                (if (and (origins o) (some? (a k)) (some? (b k)))
                                  (update m o (fnil conj []) [(double (xs k)) y]) m))
                              {} ys))
        ra (rows a) rb (rows b)
        d (fn [os] (let [pick (fn [r] (into {} (map-indexed (fn [j o] [j (r o)]) os)))
                         x (within-auc (pick ra)) y (within-auc (pick rb))]
                     (when (and x y) (- x y))))
        [lo hi] (ends (boot-auc (keys ra) d))]
    {:d (d (vec (keys ra))) :lo lo :hi hi}))

(defn forecasts
  "{[place origin] p} of `kind`'s December year country forecasts in run `run`."
  [run kind]
  (year-rows run kind (fn [[_ _ _ p]] (parse-double p))))

(defn quiet-main [run]
  (let [ys (outcomes run "growth_collapse")
        w (into (waves-in ys 1975 2002) (waves-in ys 2003 2022))
        fit? #(and (<= 1975 (quot % 12) 2002) (not (w %)))
        test? #(and (<= 2003 (quot % 12) 2022) (not (w %)))
        wave? #(and (<= 2003 (quot % 12) 2022) (w %))
        ks (vec (keys ys))
        inputs (merge (:published (growth-features ks)) (honest-growth-inputs ks))
        names (concat pg/year-names [:fp-growth :fp-growth3 :fp-pop-growth :tot12 :tot36 :reer12 :infl :policy12 :share12 :credit3 :fx-dep])
        model (into {} (for [r [run "t168-sov-boc"]] [r (forecasts r "growth_collapse")]))
        quiet-os (set (filter test? (map second ks)))]
    (println "Leak-free skill, step 2f (bnm-7yg.8.3.7): growth_collapse in quiet origins; outcomes from" run)
    (println "wave origins:" (vec (sort (map #(quot % 12) w))))
    (println "\n1. the model's within-origin AUC")
    (doseq [[r p] model]
      (println (format "  %-14s quiet 2003-2022 %s   waves 2003-2022 %s" r
                       (fmt (score-on p ys (constantly false) test?)) (fmt (score-on p ys (constantly false) wave?)))))
    (println "\n2. inputs: direction from quiet 1975-2002, scored on quiet 2003-2022")
    (let [rs (into {} (for [n names :let [xs (get inputs n)] :when (seq xs)]
                        [n {:test (score-on xs ys fit? test?) :fit (score-on xs ys (constantly false) fit?)}]))]
      (doseq [n names :let [{:keys [test fit]} (rs n)] :when test]
        (println (format "  %-22s fit %s   test %s%s" (name n)
                         (if (:auc fit) (format "%.3f" (:auc fit)) "-") (fmt test)
                         (if (some-> (:lo test) (> 0.5)) "  SIGNAL" ""))))
      (let [chosen (into {} (for [n names :let [a (get-in rs [n :fit :auc])] :when a
                                  :let [d (if (< a 0.5) -1.0 1.0)] :when (>= (max a (- 1.0 a)) 0.55)]
                              [n d]))
            c (composite inputs chosen ks)
            pd (paired-diff c (model run) ys quiet-os)]
        (println "\n3. composite of" (count chosen) "inputs chosen on 1975-2002:"
                 (str/join " " (for [[n d] (sort-by (comp name key) chosen)] (str (if (pos? d) "+" "-") (name n)))))
        (println (format "  quiet 2003-2022 %s" (fmt (score-on c ys (constantly false) test?))))
        (println (format "  less %s on the same rows: %+.3f [%+.3f %+.3f]%s" run (:d pd) (:lo pd) (:hi pd)
                         (if (some-> (:lo pd) (> 0.0)) "  BUILD" "")))))
    (shutdown-agents)))

(defn -main [& [mode run]]
  (case mode
    "banking" (banking-main (or run "t177-avail"))
    "growth-honest" (growth-honest-main (or run "t177-avail"))
    "regimes" (regimes-main (or run "t182-rel"))
    "world" (world-main (or run "t182-rel"))
    "quiet" (quiet-main (or run "t182-rel"))
    (step1-main (or mode "t177-avail"))))

