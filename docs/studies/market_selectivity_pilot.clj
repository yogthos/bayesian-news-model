;; Market crash selectivity, stage 0 pilot (docs/CALIBRATION.md, registered
;; 4 December 2026): a level-preserving re-ranking of the base's year
;; country forecasts. A rolling logistic on the base's p (offset), fitted at
;; each December origin 2003-2022 on rows from 1980 whose label is known by
;; then; each origin's log odds then shifted so its mean p is the base's.
;; R1: the country's published crash history; R2: R1 and four financial
;; inputs. Scored against the base on its rows.
;; jolt -A:tools -M docs/studies/market_selectivity_pilot.clj [run]
(require '[augur.logit :as lgt] '[augur.math :as m] '[augur.score :as sc]
         '[bnm.lattice-banking :as lb] '[bnm.ledger :as lg] '[bnm.named :as nm]
         '[bnm.paired :as pd] '[bnm.slow-train :as st] '[bnm.usability :as us]
         '[bnm.world-run :as wr] '[clojure.java.io :as io] '[clojure.string :as str])

(def kind "market_crash")

(defn- clip [p] (min (max (double p) 1e-6) (- 1.0 1e-6)))

(defn- year-forecasts [dir y0]
  (with-open [r (io/reader (str dir "/forecasts.tsv"))]
    (vec (for [line (line-seq r)
               :let [[s place o p y] (str/split line #"\t") o (parse-long o)]
               :when (and (= s "year") (= 3 (count place)) (= 11 (mod o 12)) (>= (quot o 12) y0) (#{"true" "false"} y))]
           {:place place :t o :p (parse-double p) :y (= y "true")}))))

(defn- shift-to
  "c such that the mean of expit(z + c) over `zs` is `target`."
  [zs target]
  (let [mean-at (fn [c] (/ (reduce + (map #(m/expit (+ % c)) zs)) (count zs)))]
    (loop [lo -30.0 hi 30.0 i 0]
      (let [mid (/ (+ lo hi) 2.0)]
        (if (= i 100) mid
            (if (< (mean-at mid) target) (recur mid hi (inc i)) (recur lo mid (inc i))))))))

(let [run (or (first *command-line-args*) lg/base)
      dir (str "data/runs/" run "/" kind)
      opts (wr/options (lg/command "x" 24311))
      cat ((wr/run-catalogues opts) kind)
      db (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") (wr/series-opts opts))
      units (sort (keys (:onsets cat)))
      [fnames frow] (nm/financial db (nm/world-credit db units (range (* 12 1960) 24312)))
      fix (zipmap fnames (range))
      picks [:runup2 :equity-vol :runup-x-vol :credit3]
      ;; the four financial inputs standardized across the countries observed at t
      fin (memoize (fn [t] (let [raw (into {} (for [u units] [u (let [r (frow u t)] (mapv #(nth r (fix %)) picks))]))]
                             (let [cols (for [j (range (count picks))]
                                          (let [vs (into {} (keep (fn [[u r]] (when-let [v (nth r j)] [u (double v)])) raw))
                                                xs (vals vs) n (count xs)]
                                            (if (> n 1)
                                              (let [mu (/ (reduce + xs) n) sd (Math/sqrt (/ (reduce + (map #(let [d (- % mu)] (* d d)) xs)) n))]
                                                (if (pos? sd) (update-vals vs #(/ (- % mu) sd)) {}))
                                              {})))]
                               (into {} (for [u units] [u (mapv #(get % u) cols)]))))))
      rows (mapv (fn [{:keys [place t] :as r}]
                   (let [f (get (fin t) place)]
                     (assoc r :hist (double (us/history cat place t))
                            :fin (mapv #(or % 0.0) f) :fin-n (count (filter some? f))
                            :known-at (lb/label-known-at cat (+ t 24)))))
                 (year-forecasts dir 1980))
      xs {:R1 (fn [r] [(:hist r)]) :R2 (fn [r] (into [(:hist r)] (:fin r)))}
      origins (range 2003 2023)
      predict (fn [xf]
                (into {} (for [yr origins :let [t (+ (* 12 yr) 11)
                                                train (filter #(<= (:known-at %) t) rows)
                                                k (inc (count (xf (first rows))))
                                                b (lgt/fit (for [r train] {:x (double-array (cons 1.0 (xf r))) :y (:y r) :w 1.0 :o (m/logit (clip (:p r)))}) k {:prior 1.0})
                                                at (filter #(= t (:t %)) rows)
                                                zs (mapv (fn [r] (+ (m/logit (clip (:p r))) (reduce + (map * (rest (seq b)) (xf r))))) at)
                                                c (shift-to zs (/ (reduce + (map :p at)) (count at)))]
                               [r z] (map vector at zs)]
                           [[(:place r) t] (m/expit (+ z c))])))
      variants (into (sorted-map) (for [[nm xf] xs] [nm (predict xf)]))
      scored (us/year-rows dir cat 2003 2022)
      ds (us/draws (vec origins) 2000 1)
      q (fn [xs f] (let [v (vec (sort xs))] (v (int (* f (dec (count v)))))))
      popts {:reps 400 :seed 1 :alpha 0.1 :per-block 1}
      fmt (fn [{:keys [diff lo hi]}] (format "%+.5f [%+.5f %+.5f]" diff lo hi))
      with (fn [pm] (mapv #(assoc % :q (get pm [(:place %) (:t %)] (:p %)) :year (quot (:t %) 12)) scored))
      cost (fn [rs score yrs] (let [byy (group-by :year rs) rs (mapcat byy yrs) n (count rs)
                                    miss (count (filter #(and (:y %) (< (score %) 0.2)) rs))
                                    fa (count (filter #(and (not (:y %)) (>= (score %) 0.2)) rs))]
                                (when (pos? n) (/ (+ (* 4.0 miss) fa) n))))
      rate-of (fn [rs score pos?] (let [g (filter #(= pos? (:y %)) rs)] (/ (count (filter #(>= (score %) 0.2) g)) (double (max 1 (count g))))))
      prs (fn [pa pb] (vec (for [r scored] [(quot (:t r) 12) (get pa [(:place r) (:t r)] (:p r)) (get pb [(:place r) (:t r)] (:p r)) (:y r) (:place r)])))
      dauc (fn [rs a b] (let [pa (us/origin-pairs rs a) pb (us/origin-pairs rs b)]
                          [(- (us/pooled-auc pa origins) (us/pooled-auc pb origins))
                           (keep (fn [ys] (let [x (us/pooled-auc pa ys) y (us/pooled-auc pb ys)] (when (and x y) (- x y)))) ds)]))]
  (println (format "%s market crashes: year country rows from 1980 %d; scored 2003-2022 %d; R2 inputs observed (of 4, mean) %.2f on scored rows"
                   run (count rows) (count scored)
                   (let [ix (into {} (map (juxt (juxt :place :t) :fin-n) rows))]
                     (/ (reduce + (map #(ix [(:place %) (:t %)] 0) scored)) (double (count scored))))))
  (println "Against the base on its rows; above 0 is better; each origin's mean p held at the base's")
  (doseq [[nm pm] variants :let [rs (with pm) [d da] (dauc rs :q :p)
                                 dc (keep (fn [ys] (let [a (cost rs :q ys) b (cost rs :p ys)] (when (and a b) (- a b)))) ds)
                                 rep (us/kind-report (mapv #(assoc % :p (:q %)) rs) cat 2000)
                                 base-rep (us/kind-report rs cat 2000)]]
    (println (format "\n%s" (name nm)))
    (println (format "   AUC change %+.4f [%+.4f %+.4f]   within-origin AUC %.3f (base %.3f)   p/rate %.2f (base %.2f)   %s"
                     d (q da 0.05) (q da 0.95) (:auc rep) (:auc base-rep) (:ratio rep) (:ratio base-rep) (:grade rep)))
    (println (format "   log %s   Brier %s" (fmt (sc/paired-loss-2way (prs pm {}) pd/log-loss popts)) (fmt (sc/paired-loss-2way (prs pm {}) pd/brier popts))))
    (println (format "   alert cost change %+.4f [%+.4f %+.4f]   hit %.3f (base %.3f)   false alarms %.4f (base %.4f)"
                     (- (cost rs :q origins) (cost rs :p origins)) (q dc 0.05) (q dc 0.95)
                     (rate-of rs :q true) (rate-of rs :p true) (rate-of rs :q false) (rate-of rs :p false))))
  (let [r1 (with (variants :R1)) rs (mapv #(assoc % :r2 (get (variants :R2) [(:place %) (:t %)] (:p %))) r1)
        [d da] (dauc rs :r2 :q)]
    (println (format "\nR2 against R1: AUC change %+.4f [%+.4f %+.4f]   log %s" d (q da 0.05) (q da 0.95)
                     (fmt (sc/paired-loss-2way (prs (variants :R2) (variants :R1)) pd/log-loss popts))))))
