;; Market crash selectivity, stage 0 pilot v2 (docs/CALIBRATION.md, the
;; corrected pilot registered 4 December 2026 after the design review): a
;; level-preserving re-ranking of the base's year country forecasts, fitted
;; on market crashes' learning rows (lb/onset-target, :learn false dropped)
;; with features centred within each training origin, applied to every
;; issued row at the origin and shifted so their mean p is the base's.
;; R1: the country's published crash history; R2: R1 and four financial
;; inputs. Scored against the base on its rows, by regime, against history.
;; jolt -A:tools -M docs/studies/market_selectivity_v2.clj [run]
(require '[augur.logit :as lgt] '[augur.math :as m] '[augur.score :as sc]
         '[bnm.lattice-banking :as lb] '[bnm.ledger :as lg] '[bnm.named :as nm]
         '[bnm.paired :as pd] '[bnm.slow-train :as st] '[bnm.usability :as us]
         '[bnm.world-run :as wr] '[clojure.java.io :as io] '[clojure.string :as str])

(def kind "market_crash")

(defn- clip [p] (min (max (double p) 1e-6) (- 1.0 1e-6)))

(defn- issued-rows
  "Every year country row issued at December origins from `y0`, labelled or not."
  [dir y0]
  (with-open [r (io/reader (str dir "/forecasts.tsv"))]
    (vec (for [line (line-seq r)
               :let [[s place o p] (str/split line #"\t") o (parse-long o)]
               :when (and (= s "year") (= 3 (count place)) (= 11 (mod o 12)) (>= (quot o 12) y0))]
           {:place place :t o :p (parse-double p)}))))

(defn- centred
  "`rows` with :x less its mean over the rows sharing a :t."
  [rows]
  (vec (mapcat (fn [[_ g]] (let [n (count g) mu (apply mapv (fn [& xs] (/ (reduce + xs) n)) (map :x g))]
                             (map #(assoc % :x (mapv - (:x %) mu)) g)))
               (group-by :t rows))))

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
      issued (mapv (fn [{:keys [place t] :as r}]
                     (let [f (get (fin t) place)
                           tg (lb/onset-target cat [place] t t (+ t 24))]
                       (assoc r :hist (double (us/history cat place t))
                              :fin (mapv #(or % 0.0) f) :fin-seen (mapv some? f)
                              :learn? (boolean (and tg (not (false? (:learn tg)))))
                              :y (:y tg) :known-at (:known-at tg))))
                   (issued-rows dir 1980))
      learning (filterv :learn? issued)
      by-t (group-by :t issued)
      xs {:R1 (fn [r] [(:hist r)]) :R2 (fn [r] (into [(:hist r)] (:fin r)))}
      origins (range 2003 2023)
      predict (fn [xf]
                (into {} (for [yr origins :let [t (+ (* 12 yr) 11)
                                                train (centred (map #(assoc % :x (xf %)) (filter #(<= (:known-at %) t) learning)))
                                                k (inc (count (xf (first issued))))
                                                b (lgt/fit (for [r train] {:x (double-array (cons 1.0 (:x r))) :y (:y r) :w 1.0 :o (m/logit (clip (:p r)))}) k {:prior 1.0})
                                                at (centred (map #(assoc % :x (xf %)) (by-t t)))
                                                zs (mapv (fn [r] (+ (m/logit (clip (:p r))) (reduce + (map * (rest (seq b)) (:x r))))) at)
                                                c (shift-to zs (/ (reduce + (map :p at)) (count at)))]
                               [r z] (map vector at zs)]
                           [[(:place r) t] (m/expit (+ z c))])))
      variants (into (sorted-map) (for [[nm xf] xs] [nm (predict xf)]))
      scored (us/year-rows dir cat 2003 2022)
      ds (us/draws (vec origins) 2000 1)
      ;; waves fixed before scoring: an origin's rate on the scored rows at
      ;; least 1.5x the 2003-2022 mean; post-wave the year after one, not a wave
      yrate (into {} (for [[y g] (group-by #(quot (:t %) 12) scored)] [y (/ (count (filter :y g)) (double (count g)))]))
      mrate (/ (reduce + (vals yrate)) (count yrate))
      waves (sort (filter #(>= (yrate %) (* 1.5 mrate)) (keys yrate)))
      post (sort (filter #(and ((set waves) (dec %)) (not ((set waves) %))) (keys yrate)))
      calm (sort (remove (set (concat waves post)) (keys yrate)))
      nonwave (sort (concat calm post))
      dsn (us/draws (vec nonwave) 2000 1)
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
      dauc (fn dauc ([rs a b] (dauc rs a b origins ds))
             ([rs a b yrs draws]
              (let [pa (us/origin-pairs rs a) pb (us/origin-pairs rs b)]
                [(- (us/pooled-auc pa yrs) (us/pooled-auc pb yrs))
                 (keep (fn [ys] (let [x (us/pooled-auc pa ys) y (us/pooled-auc pb ys)] (when (and x y) (- x y)))) draws)])))
      fa-in (fn [rs score yrs] (rate-of (filter #((set yrs) (:year %)) rs) score false))
      const (fn [rs] (let [n (count rs) pos (count (filter :y rs))] (min (/ (* 4.0 pos) n) (/ (double (- n pos)) n))))]
  (println (format "%s market crashes: issued year country rows from 1980 %d, learning rows %d; scored 2003-2022 %d"
                   run (count issued) (count learning) (count scored)))
  (let [ix (into {} (map (juxt (juxt :place :t) :fin-seen) issued))]
    (println (str "   R2 input coverage on scored rows: "
                  (str/join ", " (for [[j nm] (map-indexed vector picks)]
                                   (format "%s %.1f%%" (name nm) (* 100.0 (/ (count (filter #(get (ix [(:place %) (:t %)]) j) scored)) (double (count scored)))))))))
    (println (str "   waves (rate >= 1.5x the 2003-2022 mean): " (str/join " " waves) "; post-wave: " (str/join " " post))))
  (println "Against the base on its rows; above 0 is better; each origin's mean p held at the base's")
  (doseq [[nm pm] variants :let [rs (with pm) [d da] (dauc rs :q :p)
                                 dc (keep (fn [ys] (let [a (cost rs :q ys) b (cost rs :p ys)] (when (and a b) (- a b)))) ds)
                                 rep (us/kind-report (mapv #(assoc % :p (:q %)) rs) cat 2000)
                                 base-rep (us/kind-report rs cat 2000)
                                 [dn dna] (dauc rs :q :p nonwave dsn)]]
    (println (format "\n%s" (name nm)))
    (println (format "   AUC change %+.4f [%+.4f %+.4f]   within-origin AUC %.3f (base %.3f)   p/rate %.2f (base %.2f)   %s"
                     d (q da 0.05) (q da 0.95) (:auc rep) (:auc base-rep) (:ratio rep) (:ratio base-rep) (:grade rep)))
    (println (format "   log %s   Brier %s" (fmt (sc/paired-loss-2way (prs pm {}) pd/log-loss popts)) (fmt (sc/paired-loss-2way (prs pm {}) pd/brier popts))))
    (println (format "   alert cost change %+.4f [%+.4f %+.4f]   hit %.3f (base %.3f)   false alarms %.4f (base %.4f)"
                     (- (cost rs :q origins) (cost rs :p origins)) (q dc 0.05) (q dc 0.95)
                     (rate-of rs :q true) (rate-of rs :p true) (rate-of rs :q false) (rate-of rs :p false)))
    (println (format "   non-wave AUC change %+.4f [%+.4f %+.4f]   false alarms calm %.4f (base %.4f), post-wave %.4f (base %.4f)"
                     dn (q dna 0.05) (q dna 0.95) (fa-in rs :q calm) (fa-in rs :p calm) (fa-in rs :q post) (fa-in rs :p post)))
    (println (format "   history's within-origin AUC %.3f: variant %s it   alert cost %.4f (base %.4f) against the better constant rule %.4f"
                     (:history rep) (if (>= (:auc rep) (:history rep)) "at or above" "below")
                     (cost rs :q origins) (cost rs :p origins) (const rs))))
  (let [r1 (with (variants :R1)) rs (mapv #(assoc % :r2 (get (variants :R2) [(:place %) (:t %)] (:p %))) r1)
        [d da] (dauc rs :r2 :q)]
    (println (format "\nR2 against R1: AUC change %+.4f [%+.4f %+.4f]   log %s" d (q da 0.05) (q da 0.95)
                     (fmt (sc/paired-loss-2way (prs (variants :R2) (variants :R1)) pd/log-loss popts))))))
