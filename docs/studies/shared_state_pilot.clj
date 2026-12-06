;; Shared leading financial state, stage 0 pilot (docs/CALIBRATION.md,
;; registered 4 December 2026): residual logistics on the base's issued p
;; (offset) at growth, market and banking's year country rows. M1 the
;; state S, M2 openness and income, M3 both, M4 with S x exposure; per kind
;; and pooled (shared slopes, kind intercepts, kinds weighted equally).
;; Fitted at each December origin 2003-2022 on rows from 1990 whose label
;; is known by then; scored against the base on its rows.
;; jolt -A:tools -M docs/studies/shared_state_pilot.clj [run] [coverage]
(require '[augur.logit :as lgt] '[augur.math :as m] '[augur.score :as sc]
         '[bnm.lattice-banking :as lb] '[bnm.ledger :as lg] '[bnm.named :as nm]
         '[bnm.paired :as pd] '[bnm.signals :as sg] '[bnm.stocks :as sk]
         '[bnm.slow-train :as st] '[bnm.usability :as us] '[bnm.world-run :as wr]
         '[clojure.java.io :as io] '[clojure.string :as str])

(def kinds ["banking_crisis" "growth_collapse" "market_crash"])
(def from-year 1990)

(defn- clip [p] (min (max (double p) 1e-6) (- 1.0 1e-6)))

(defn- year-forecasts
  "[{:place :t :p :y}] of a run's year country rows at December origins
  from `y0` with a label."
  [dir y0]
  (with-open [r (io/reader (str dir "/forecasts.tsv"))]
    (vec (for [line (line-seq r)
               :let [[s place o p y] (str/split line #"\t") o (parse-long o)]
               :when (and (= s "year") (= 3 (count place)) (= 11 (mod o 12)) (>= (quot o 12) y0) (#{"true" "false"} y))]
           {:place place :t o :p (parse-double p) :y (= y "true")}))))

(let [[run mode] *command-line-args*
      run (or run lg/base)
      opts (wr/options (lg/command "x" 24311))
      cats (wr/run-catalogues opts)
      db (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") (wr/series-opts opts))
      units (sort (set (mapcat #(keys (:onsets (cats %))) kinds)))
      months (range (* 12 1960) 24312)
      wc (nm/world-credit db units months)
      [lnames lrow] (nm/leading db)
      lix (zipmap lnames (range))
      ;; the four components as read at t (world values: any unit reads them)
      comps (fn [_ t] (let [l (lrow "USA" t)] [(nth l (lix :baa12)) (nth l (lix :us-curve)) (nth l (lix :vix12)) (wc t)]))
      zs (sg/history-standardizer comps ["USA"] [0 1 2 3] (* 12 1960) 24311 nil)
      signs [1.0 -1.0 1.0 1.0]
      state (memoize (fn [t] (let [z (zs t (comps "USA" t))]
                               (when (every? some? z) (/ (reduce + (map * signs z)) 4.0)))))
      open-of (fn [u t] (some-> (db [u "trade/openness"]) (sk/value t {:stale 30})))
      income-of (fn [u t] (some-> (db [u "economy/gdp_per_capita"]) (sk/value (- t 12) {:stale 30})))
      ;; exposures standardized across the countries observed at t
      exposure (memoize (fn [t] (let [z (fn [f] (let [vs (into {} (keep #(when-let [v (f % t)] [% (double v)]) units))
                                                       xs (vals vs) n (count xs)]
                                                   (when (> n 1)
                                                     (let [mu (/ (reduce + xs) n) sd (Math/sqrt (/ (reduce + (map #(let [d (- % mu)] (* d d)) xs)) n))]
                                                       (update-vals vs #(/ (- % mu) sd))))))]
                                  [(z open-of) (z income-of)])))
      feats (fn [{:keys [place t]}]
              (let [s (state t) [eo ei] (exposure t) o (some-> eo (get place)) i (some-> ei (get place))]
                (when (and s o i) {:s s :open o :income i})))
      rows (vec (for [k kinds r (year-forecasts (str "data/runs/" run "/" k) from-year)]
                  (assoc r :kind k :feats (feats r) :known-at (lb/label-known-at (cats k) (+ (:t r) 24)))))
      scored (into {} (for [k kinds] [k (us/year-rows (str "data/runs/" run "/" k) (cats k) 2003 2022)]))]
  (println (format "%s: year country rows from %d, %d; S defined at December origins %s" run from-year (count rows)
                   (let [ys (filter #(state (+ (* 12 %) 11)) (range 1985 2023))] (str (first ys) "-" (last ys) " (" (count ys) " years)"))))
  (doseq [k kinds :let [sr (scored k) have (count (filter #(feats %) sr))]]
    (println (format "   %-16s scored rows 2003-2022 %5d, with S and both exposures %5d (%.1f%%)" k (count sr) have (* 100.0 (/ have (double (max 1 (count sr))))))))
  (when (not= mode "coverage")
    (let [terms {:M1 [:s] :M2 [:open :income] :M3 [:s :open :income] :M4 [:s :open :income :s-open :s-income]}
          x-of (fn [f ts] (let [v {:s (:s f) :open (:open f) :income (:income f)
                                   :s-open (* (:s f) (:open f)) :s-income (* (:s f) (:income f))}]
                            (mapv v ts)))
          ;; one fit at origin t: rows known by t, from 1990, with features
          fit-at (fn [train ts pooled?]
                   (let [n-by (frequencies (map :kind train))
                         dums (if pooled? (rest kinds) [])
                         xs (fn [r] (double-array (concat [1.0] (map #(if (= % (:kind r)) 1.0 0.0) dums) (x-of (:feats r) ts))))
                         k (+ 1 (count dums) (count ts))
                         fr (for [r train] {:x (xs r) :y (:y r) :o (m/logit (clip (:p r)))
                                            :w (if pooled? (/ (count train) (* (count kinds) (double (n-by (:kind r))))) 1.0)})
                         ;; kind dummies are intercepts: left on their own scale
                         b (lgt/fit fr k (cond-> {:prior 1.0} pooled? (assoc :raw (set (range 1 (inc (count dums)))))))]
                     (fn [r] (let [^doubles x (xs r)]
                               (m/expit (+ (m/logit (clip (:p r))) (reduce + (map * (seq b) (seq x)))))))))
          origins (range 2003 2023)
          has (filterv :feats rows)
          predict (fn [ts pooled?]
                    (into {} (for [yr origins :let [t (+ (* 12 yr) 11)
                                                     train (filter #(<= (:known-at %) t) has)]
                                   grp (if pooled? [kinds] (map vector kinds))
                                   :let [tr (filter #((set grp) (:kind %)) train)
                                         f (when (seq tr) (fit-at tr ts pooled?))]
                                   r has :when (and f (= t (:t r)) ((set grp) (:kind r)))]
                               [[(:kind r) (:place r) t] (f r)])))
          variants (into {} (for [[mn ts] terms pooled? [false true]]
                              [[mn (if pooled? :pooled :per-kind)] (predict ts pooled?)]))
          ds (us/draws (vec origins) 2000 1)
          q (fn [xs f] (let [v (vec (sort xs))] (v (int (* f (dec (count v)))))))
          opts {:reps 400 :seed 1 :alpha 0.1 :per-block 1}
          fmt (fn [{:keys [diff lo hi]}] (format "%+.5f [%+.5f %+.5f]" diff lo hi))
          with-p (fn [pm k] (mapv #(assoc % :q (get pm [k (:place %) (:t %)] (:p %)) :year (quot (:t %) 12)) (scored k)))
          cost (fn [rs score yrs] (let [byy (group-by :year rs) rs (mapcat byy yrs)
                                        n (count rs) miss (count (filter #(and (:y %) (< (score %) 0.2)) rs))
                                        fa (count (filter #(and (not (:y %)) (>= (score %) 0.2)) rs))]
                                    (when (pos? n) (/ (+ (* 4.0 miss) fa) n))))
          fa-rate (fn [rs score] (let [neg (remove :y rs)] (/ (count (filter #(>= (score %) 0.2) neg)) (double (max 1 (count neg))))))
          hit-rate (fn [rs score] (let [pos (filter :y rs)] (/ (count (filter #(>= (score %) 0.2) pos)) (double (max 1 (count pos))))))
          pair-rows (fn [pa pb] (vec (for [k kinds r (scored k)]
                                       [(quot (:t r) 12) (get pa [k (:place r) (:t r)] (:p r)) (get pb [k (:place r) (:t r)] (:p r)) (:y r) (str k "|" (:place r)) k])))]
      (println (format "\nAgainst the base (M0) on its rows, 2003-2022; above 0 is better. AUC: within origin, paired, 90%% over 2000 draws of origin years; alerts at p >= 0.2, a miss 4 false alarms"))
      (doseq [[[mn fit] pm] (sort-by key variants)]
        (println (format "\n%s %s" (name mn) (name fit)))
        (let [all (pair-rows pm {})]
          (println (format "   pooled            log %s  Brier %s" (fmt (sc/paired-loss-2way all pd/log-loss opts)) (fmt (sc/paired-loss-2way all pd/brier opts)))))
        (doseq [k kinds :let [rs (with-p pm k) pr (filterv #(= k (nth % 5)) (pair-rows pm {}))
                              pa (us/origin-pairs rs :q) pb (us/origin-pairs rs :p)
                              dauc (fn [ys] (let [a (us/pooled-auc pa ys) b (us/pooled-auc pb ys)] (when (and a b) (- a b))))
                              da (keep dauc ds)
                              dc (keep (fn [ys] (let [a (cost rs :q ys) b (cost rs :p ys)] (when (and a b) (- a b)))) ds)
                              rep (us/kind-report (mapv #(assoc % :p (:q %)) rs) (cats k) 2000)]]
          (println (format "   %-16s log %s  Brier %s" k (fmt (sc/paired-loss-2way pr pd/log-loss opts)) (fmt (sc/paired-loss-2way pr pd/brier opts))))
          (println (format "   %-16s AUC change %+.4f [%+.4f %+.4f]  p/rate %.2f  %s" "" (dauc origins) (q da 0.05) (q da 0.95) (:ratio rep) (:grade rep)))
          (println (format "   %-16s alert cost change %+.4f [%+.4f %+.4f]  hit %.3f (base %.3f)  false alarms %.4f (base %.4f)" ""
                           (- (cost rs :q origins) (cost rs :p origins)) (q dc 0.05) (q dc 0.95)
                           (hit-rate rs :q) (hit-rate rs :p) (fa-rate rs :q) (fa-rate rs :p)))))
      (println "\nM4 against the controls, pooled log (paired, kinds equal)")
      (doseq [fit [:per-kind :pooled] c [:M2 :M3]]
        (println (format "   M4 %-8s against %s: %s" (name fit) (name c)
                         (fmt (sc/paired-loss-2way (pair-rows (variants [:M4 fit]) (variants [c fit])) pd/log-loss opts))))))))
