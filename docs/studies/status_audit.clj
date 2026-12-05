;; Status audit of the base (docs/CALIBRATION.md, "Step 2: status audit of
;; t192-rerank", registered 5 December 2026, before any number). Read-only:
;; year country rows, December origins 2003-2022, as scored; calibration,
;; benchmark gains, within-origin and pooled AUC, alerts at p >= 0.2, by
;; origin regime; origin-block bootstrap, 2000 draws, seed 1, 90%.
;; jolt -A:tools -M docs/studies/status_audit.clj [run]
(require '[augur.score :as sc] '[bnm.ledger :as lg] '[bnm.usability :as us]
         '[bnm.world-run :as wr] '[clojure.string :as str])

(defn- ll [p y] (let [p (min (max (double p) 1e-9) (- 1.0 1e-9))] (- (Math/log (if y p (- 1.0 p))))))
(defn- br [p y] (let [d (- (double p) (if y 1.0 0.0))] (* d d)))
(defn- mean [xs] (when (seq xs) (/ (reduce + xs) (double (count xs)))))
(defn- q [xs f] (let [v (vec (sort xs))] (when (seq v) (v (int (* f (dec (count v))))))))
(defn- corr [xs ys] (let [mx (mean xs) my (mean ys)
                          sxy (reduce + (map #(* (- %1 mx) (- %2 my)) xs ys))
                          sx (Math/sqrt (reduce + (map #(let [d (- % mx)] (* d d)) xs)))
                          sy (Math/sqrt (reduce + (map #(let [d (- % my)] (* d d)) ys)))]
                      (when (and (pos? sx) (pos? sy)) (/ sxy (* sx sy)))))

(let [run (or (first *command-line-args*) lg/base)
      cats (wr/run-catalogues (wr/options (lg/command "x" 24311)))
      kinds (sort (keys cats))
      years (vec (range 2003 2023))
      ds (us/draws years 2000 1)
      iv (fn [f] (let [xs (keep f ds)] [(f years) (q xs 0.05) (q xs 0.95)]))
      fmt (fn [[d lo hi]] (if d (format "%+.4f [%+.4f %+.4f]" d (or lo ##NaN) (or hi ##NaN)) "n/a"))
      fa (fn [[d]] (if d (format "%.3f" d) "n/a"))
      out (StringBuilder.)
      say (fn [& xs] (let [s (apply str xs)] (println s) (.append out (str s "\n"))))]
  (say (format "Status audit of %s: year country rows, December origins 2003-2022, as scored. 90%% intervals: origin blocks, 2000 draws, seed 1. Gains: positive better." run))
  (doseq [k kinds
          :let [dir (str "data/runs/" run "/" k)
                rows (mapv #(assoc % :year (quot (:t %) 12)) (us/year-rows dir (cats k) 2003 2022))]
          :when (seq rows)]
    (let [cat (cats k)
          rows (mapv #(assoc % :hist (us/history cat (:place %) (:t %))) rows)
          by (group-by :year rows)
          pick (fn [ys] (mapcat by ys))
          n (count rows) pos (count (filter :y rows))
          yrate (into (sorted-map) (for [[y g] by] [y (/ (count (filter :y g)) (double (count g)))]))
          ymean (into (sorted-map) (for [[y g] by] [y (mean (map :p g))]))
          mrate (mean (vals yrate))
          waves (set (filter #(>= (yrate %) (* 1.5 mrate)) (keys yrate)))
          post (set (filter #(and (waves (dec %)) (not (waves %))) (keys yrate)))
          calm (set (remove #(or (waves %) (post %)) (keys yrate)))
          pm (us/origin-pairs rows :p) ph (us/origin-pairs rows :hist)
          gain (fn [loss bench] (fn [ys] (let [rs (filter bench (pick ys))] (when (seq rs) (mean (map #(- (loss (bench %) (:y %)) (loss (:p %) (:y %))) rs))))))
          cost (fn [rs] (let [m (count rs)] (when (pos? m) (/ (+ (* 4.0 (count (filter #(and (:y %) (< (:p %) 0.2)) rs)))
                                                                (count (filter #(and (not (:y %)) (>= (:p %) 0.2)) rs))) m))))
          const (fn [rs] (let [m (count rs) ps (count (filter :y rs))] (when (pos? m) (min (/ (* 4.0 ps) m) (/ (double (- m ps)) m)))))
          rate-of (fn [rs y?] (let [g (filter #(= y? (boolean (:y %))) rs)] (when (seq g) (/ (count (filter #(>= (:p %) 0.2) g)) (double (count g))))))
          sorted (vec (sort-by :p rows))
          quint (for [i (range 5) :let [g (subvec sorted (quot (* i n) 5) (quot (* (inc i) n) 5))]]
                  [(mean (map :p g)) (mean (map #(if (:y %) 1.0 0.0) g))])
          qrates (map second quint)
          sub (fn [yset] (let [ys (filterv yset years)]
                           (when (seq ys)
                             (format "%d origins: AUC %s, log gain vs climatology %s, alert cost %s (better constant %s)"
                                     (count ys) (if-let [a (us/pooled-auc pm ys)] (format "%.3f" a) "n/a")
                                     (if-let [g ((gain ll :rate) ys)] (format "%+.4f" g) "n/a")
                                     (if-let [c (cost (pick ys))] (format "%.3f" c) "n/a")
                                     (if-let [c (const (pick ys))] (format "%.3f" c) "n/a")))))]
      (say (format "\n%s  rows %d, onsets %d, rate %.4f" k n pos (/ pos (double n))))
      (say (format "  calibration: p/rate %.2f   origin mean p vs rate r %s   quintiles (mean p / rate) %s   rate rises across quintiles: %s"
                   (/ (mean (map :p rows)) (/ pos (double n)))
                   (if-let [r (corr (vals ymean) (vals yrate))] (format "%+.2f" r) "n/a")
                   (str/join " " (for [[a b] quint] (format "%.3f/%.3f" a b)))
                   (if (apply <= qrates) "yes" "no")))
      (say (format "  log gain vs climatology %s   vs own history %s" (fmt (iv (gain ll :rate))) (fmt (iv (gain ll :clim)))))
      (say (format "  Brier gain vs climatology %s   vs own history %s" (fmt (iv (gain br :rate))) (fmt (iv (gain br :clim)))))
      (say (format "  within-origin AUC %s   pooled AUC %.3f   history within-origin %s"
                   (fmt (iv #(us/pooled-auc pm %))) (sc/auc (map :p rows) (map :y rows))
                   (if-let [h (us/pooled-auc ph years)] (format "%.3f" h) "n/a")))
      (say (format "  alerts: cost %.3f   never %.3f   always %.3f   change vs better constant %s   hit %s   false alarms %s"
                   (cost rows) (/ (* 4.0 pos) n) (/ (double (- n pos)) n)
                   (fmt (iv #(let [rs (pick %)] (when (seq rs) (- (const rs) (cost rs))))))
                   (fa [(rate-of rows true)]) (fa [(rate-of rows false)])))
      (say (str "  waves " (str/join " " (sort waves)) "; post-wave " (str/join " " (sort post))))
      (doseq [[nm s] [["wave" waves] ["post-wave" post] ["calm" calm]]]
        (when-let [line (sub s)] (say (format "    %-9s %s" nm line))))))
  (spit (str "data/runs/logs/status-" run ".txt") (str out)))
