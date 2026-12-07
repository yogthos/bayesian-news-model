(ns bnm.market-rerank
  "t192-rerank (docs/CALIBRATION.md, market crash selectivity, v2's R2
  ported exactly): market crashes' year country forecasts re-ranked within
  each December origin from 2003, after the run. At origin t a logistic,
  with the issued p as offset, is fitted on the learning rows (December
  origins from 1980, the label as the kind learns it) known by t, with the
  features centred within each training origin, so its slopes come from
  differences between countries at the same origin. They are applied to
  every year country row issued at t, centred over those rows, and one
  shift then holds the rows' mean p at the run's. Quarter forecasts,
  aggregates and internal states are untouched (the registered coherence
  boundary)."
  (:require [augur.logit :as lgt]
            [augur.math :as m]
            [bnm.lattice-banking :as lb]
            [bnm.named :as nm]))

(defn- clip [p] (min (max (double p) 1e-6) (- 1.0 1e-6)))

(defn- country-year? [{:keys [scale place origin]}]
  (and (= :year scale) (= 3 (count place)) (= 11 (mod (long origin) 12))))

(defn- centred
  "`rows` with :x less its mean over the rows sharing an :origin."
  [rows]
  (vec (mapcat (fn [[_ g]] (let [n (count g) mu (apply mapv (fn [& xs] (/ (reduce + xs) n)) (map :x g))]
                             (map #(assoc % :x (mapv - (:x %) mu)) g)))
               (group-by :origin rows))))

(defn shift-to
  "c such that the mean of expit(z + c) over `zs` is `target` (bisection)."
  [zs target]
  (let [mean-at (fn [c] (/ (reduce + (map #(m/expit (+ % c)) zs)) (count zs)))]
    (loop [lo -30.0 hi 30.0 i 0]
      (let [mid (/ (+ lo hi) 2.0)]
        (if (= i 100) mid
            (if (< (mean-at mid) target) (recur mid hi (inc i)) (recur lo mid (inc i))))))))

(defn rerank
  "`forecasts` ({:scale :place :origin :p ...}) with the year country rows
  at December origins from `from` re-ranked. `learning` (fn [place t]) gives
  a learning row's {:y :known-at} or nil; `features` (fn [place t]) its
  feature vector; `train-from` the first December origin learned from;
  `prior` the ridge (1.0). The order of `forecasts` is kept."
  [forecasts {:keys [learning features from train-from prior] :or {prior 1.0}}]
  (let [fs (vec forecasts)
        cy (filterv country-year? fs)
        rows (mapv (fn [{:keys [place origin] :as r}]
                     (let [l (when (>= origin train-from) (learning place origin))]
                       (assoc r :x (vec (features place origin)) :y (:y l) :known-at (:known-at l) :learn? (some? l))))
                   cy)
        learn (filterv :learn? rows)
        by-t (group-by :origin rows)
        width (count (:x (first rows)))
        p-of (into {} (for [t (sort (keys by-t)) :when (>= t from)
                            :let [train (centred (filter #(<= (:known-at %) t) learn))
                                  b (lgt/fit (for [r train] {:x (double-array (cons 1.0 (:x r))) :y (:y r) :w 1.0 :o (m/logit (clip (:p r)))})
                                             (inc width) {:prior prior})
                                  at (centred (by-t t))
                                  zs (mapv (fn [r] (+ (m/logit (clip (:p r))) (reduce + (map * (rest (seq b)) (:x r))))) at)
                                  c (shift-to zs (/ (reduce + (map :p at)) (count at)))]
                            [r z] (map vector at zs)]
                        [[(:place r) t] (m/expit (+ z c))]))]
    (mapv (fn [r] (if-let [p (and (country-year? r) (p-of [(:place r) (:origin r)]))] (assoc r :p p) r)) fs)))

(def financial-picks
  "R2's financial inputs (bnm.named/financial)."
  [:runup2 :equity-vol :runup-x-vol :credit3])

(defn features
  "(fn [place t]) R2's features for market crashes' catalogue `cat` read
  from the slow series `db`: the country's onsets in the ten years to t
  published at t, then the four financial inputs, each standardized across
  the catalogue's countries observed at t, a missing value reading 0."
  [cat db]
  (let [units (sort (keys (:onsets cat)))
        [fnames frow] (nm/financial db (constantly nil))
        fix (zipmap fnames (range))
        fin (memoize (fn [t] (let [raw (into {} (for [u units] [u (let [r (frow u t)] (mapv #(nth r (fix %)) financial-picks))]))
                                   cols (for [j (range (count financial-picks))]
                                          (let [vs (into {} (keep (fn [[u r]] (when-let [v (nth r j)] [u (double v)])) raw))
                                                xs (vals vs) n (count xs)]
                                            (if (> n 1)
                                              (let [mu (/ (reduce + xs) n) sd (Math/sqrt (/ (reduce + (map #(let [d (- % mu)] (* d d)) xs)) n))]
                                                (if (pos? sd) (update-vals vs #(/ (- % mu) sd)) {}))
                                              {})))]
                               (into {} (for [u units] [u (mapv #(get % u) cols)])))))]
    (fn [place t]
      (into [(double (count (subseq (lb/onsets-at cat place t) > (- (long t) 120) <= (lb/published-through cat t))))]
            (map #(or % 0.0) (get (fin t) place (repeat (count financial-picks) nil)))))))

(defn learning
  "(fn [place t]) market crashes' learning label for the year window from
  December origin t: {:y :known-at} from lb/onset-target, nil when the row
  is not learned."
  [cat]
  (fn [place t]
    (let [tg (lb/onset-target cat [place] t t (+ t 24))]
      (when (and tg (not (false? (:learn tg))))
        {:y (:y tg) :known-at (:known-at tg)}))))

(defn options
  "rerank's options for market crashes' catalogue `cat` and slow series `db`,
  as registered: from December 2003, learning from December 1980."
  [cat db]
  {:learning (learning cat) :features (features cat db)
   :from (+ (* 12 2003) 11) :train-from (+ (* 12 1980) 11) :prior 1.0})
