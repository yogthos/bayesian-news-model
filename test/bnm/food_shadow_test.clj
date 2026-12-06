(ns bnm.food-shadow-test
  "Food waves as a forward-only shadow (docs/CALIBRATION.md, registered 5
  December 2026; bnm-z62): F1's level fit and shift, F2's exposure rerank,
  the issue's manifest and the gate's refusals. Identity and fit checks
  only; no score of history."
  (:require [augur.math :as m]
            [bnm.food-shadow :as fs]
            [bnm.food-shadow-issue :as fi]
            [bnm.ledger :as lg]
            [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.test :refer [deftest is testing]]))

(def dec-of (fn [y] (+ (* 12 y) 11)))
(def units ["AAA" "BBB" "CCC" "DDD"])

(defn- world
  "Year country rows for `units` at Decembers 1990-2026 (p 0.1), a few
  quarter rows, and a regional year row; learning labels with a strong
  level (every country an onset in even years) known 42 months on."
  []
  {:forecasts (vec (concat (for [y (range 1990 2027) u units] {:scale :year :place u :origin (dec-of y) :p 0.1})
                           (for [y (range 1990 2027) u units] {:scale :quarter-lead :place u :origin (dec-of y) :p 0.03})
                           (for [y (range 1990 2027)] {:scale :year :place "R1" :origin (dec-of y) :p 0.2})))
   :learning (fn [u t] (when (< t (dec-of 2023)) {:y (or (even? (quot t 12)) (= u "AAA")) :known-at (+ t 42)}))})

(def readers
  {:gauges (fn [t] [(double (mod (quot t 12) 5)) (when (>= t (dec-of 1995)) (double (mod (quot t 12) 3)))])
   :imports (fn [u _] ({"AAA" 30.0 "BBB" 10.0 "CCC" 5.0 "DDD" 20.0} u))
   :fuel (fn [u _] ({"AAA" 5.0 "BBB" 25.0 "CCC" 15.0} u))})

(defn- opts [rd]
  (let [{:keys [learning]} (world)]
    {:learning learning :readers rd :units units :from (dec-of 2026) :train-from (dec-of 1980)}))

(defn- at [rows t] (filter #(and (= :year (:scale %)) (= 3 (count (:place %))) (= t (:origin %))) rows))

(deftest f1-has-exactly-two-coefficients-and-no-intercept
  (let [b (fs/level-fit (fs/level-rows (:forecasts (world)) (opts readers) (dec-of 2026)))]
    (is (= 2 (alength ^doubles b))))
  (testing "a strong level in the outcomes is not absorbed: gauges at 0, the fit is the prior means and F1 is the base"
    (let [quiet (assoc readers :gauges (fn [_] [nil nil]))
          rows (fs/level-rows (:forecasts (world)) (opts quiet) (dec-of 2026))
          b (fs/level-fit rows)]
      (is (seq rows))
      (is (< (Math/abs (- 0.10 (aget ^doubles b 0))) 1e-12) (vec b))
      (is (< (Math/abs (- 0.15 (aget ^doubles b 1))) 1e-12) (vec b))
      (is (= (map :p (at (:forecasts (world)) (dec-of 2026)))
             (map :p (at (fs/f1 (:forecasts (world)) (opts quiet)) (dec-of 2026))))))))

(deftest with-no-learning-rows-f1-uses-the-prior-means
  (let [b (fs/level-fit [])]
    (is (< (Math/abs (- 0.10 (aget ^doubles b 0))) 1e-12))
    (is (< (Math/abs (- 0.15 (aget ^doubles b 1))) 1e-12))))

(deftest each-origin-has-equal-weight-in-f1
  (let [rows (fs/level-rows (:forecasts (world)) (opts readers) (dec-of 2026))
        s (dec-of 2000)
        dup (into rows (for [r rows :when (= s (:origin r))] (assoc r :place (str (:place r) "2"))))
        ;; level-rows' weights: 1/n per origin; rebuilt on the duplicated set
        reweigh (fn [rs] (let [n (frequencies (map :origin rs))] (mapv #(assoc % :w (/ 1.0 (n (:origin %)))) rs)))
        a (fs/level-fit rows) b (fs/level-fit (reweigh dup))]
    (is (every? #(< (Math/abs (- 1.0 %)) 1e-12) (vals (reduce (fn [acc r] (update acc (:origin r) (fnil + 0.0) (:w r))) {} rows))))
    (dotimes [j 2] (is (< (Math/abs (- (aget ^doubles a j) (aget ^doubles b j))) 1e-9) [(vec a) (vec b)])))
  (testing "duplicating an origin's forecast rows leaves F1 unchanged"
    (let [{:keys [forecasts learning]} (world)
          s (dec-of 2000)
          extra (for [r forecasts :when (and (= s (:origin r)) (= :year (:scale r)) (= 3 (count (:place r))))]
                  (assoc r :place (str (subs (:place r) 0 2) "X")))
          lrn (fn [u t] (learning (if (= \X (last u)) (str (subs u 0 2) (subs u 0 1)) u) t))
          o (assoc (opts readers) :learning lrn)
          a (fs/level-fit (fs/level-rows forecasts o (dec-of 2026)))
          b (fs/level-fit (fs/level-rows (into forecasts extra) o (dec-of 2026)))]
      (dotimes [j 2] (is (< (Math/abs (- (aget ^doubles a j) (aget ^doubles b j))) 1e-9) [(vec a) (vec b)])))))

(deftest f1-keeps-every-country-s-order-and-moves-only-food-december-year-country-rows
  (let [{:keys [forecasts]} (world)
        fs0 (mapv #(if (and (= :year (:scale %)) (= 3 (count (:place %))))
                     (assoc % :p ({"AAA" 0.3 "BBB" 0.05 "CCC" 0.12 "DDD" 0.2} (:place %))) %) forecasts)
        out (fs/f1 fs0 (opts readers))]
    (is (= (count fs0) (count out)))
    (doseq [[x y] (map vector fs0 out)]
      (when-not (and (= :year (:scale x)) (= 3 (count (:place x))) (>= (:origin x) (dec-of 2026)))
        (is (= x y))))
    (let [order (fn [rs] (mapv :place (sort-by :p (at rs (dec-of 2026)))))]
      (is (= (order fs0) (order out))))
    (testing "the shift is common in log odds"
      (let [d (map #(- (m/logit (:p %2)) (m/logit (:p %1))) (at fs0 (dec-of 2026)) (at out (dec-of 2026)))]
        (is (not (zero? (first d))))
        (is (every? #(< (Math/abs (- % (first d))) 1e-9) d))))))

(deftest f2-holds-the-origin-mean-before-the-shift
  (let [{:keys [forecasts]} (world)
        o (opts readers)
        pre (fs/f2-pre forecasts o)
        mean (fn [rs] (/ (reduce + (map :p (at rs (dec-of 2026)))) 4.0))]
    (is (< (Math/abs (- (mean forecasts) (mean pre))) 1e-9))
    (is (not= (map :p (at forecasts (dec-of 2026))) (map :p (at pre (dec-of 2026)))) "the exposure terms move the ranking")
    (testing "F2 is the rerank shifted by F1's own shift"
      (let [d1 (- (m/logit (:p (first (at (fs/f1 forecasts o) (dec-of 2026))))) (m/logit 0.1))
            f2 (fs/f2 forecasts o)]
        (doseq [[a b] (map vector (at pre (dec-of 2026)) (at f2 (dec-of 2026)))]
          (is (< (Math/abs (- (+ (m/logit (:p a)) d1) (m/logit (:p b)))) 1e-9)))))
    (testing "rows other than the shadow origins' year country rows are untouched"
      (doseq [[x y] (map vector forecasts (fs/f2 forecasts o))]
        (when-not (and (= :year (:scale x)) (= 3 (count (:place x))) (>= (:origin x) (dec-of 2026)))
          (is (= x y)))))))

(deftest the-exposure-terms-are-standardized-shares-times-standardized-gauges
  (let [f (fs/exposure-fn readers units (dec-of 1980))
        t (dec-of 2026)
        [oz fz] (map #(double (or % 0.0)) (fs/gauge-z (:gauges readers) (dec-of 1980) t))
        z (fn [xs] (let [n (count xs) mu (/ (reduce + xs) n) sd (Math/sqrt (/ (reduce + (map #(* (- % mu) (- % mu)) xs)) n))]
                     (mapv #(/ (- % mu) sd) xs)))
        imp (z [30.0 10.0 5.0 20.0]) fuel (z [5.0 25.0 15.0])]
    (is (< (Math/abs (- (* (imp 0) fz) (first (f "AAA" t)))) 1e-12))
    (is (< (Math/abs (- (* (fuel 1) oz) (second (f "BBB" t)))) 1e-12))
    (is (= 0.0 (second (f "DDD" t))) "a missing share reads 0")))

(deftest the-shadow-rows-are-the-origin-s-year-country-rows
  (let [{:keys [forecasts]} (world)
        rows (fs/shadow-rows forecasts (opts readers) (dec-of 2026))]
    (is (= units (mapv :place rows)))
    (is (every? #(= 0.1 (:base %)) rows))
    (is (every? #(and (:F1 %) (:F2 %)) rows))
    (is (thrown? Exception (fs/shadow-rows forecasts (opts readers) (dec-of 2025))))))

(defn- tmp-dir [] (str (System/getProperty "java.io.tmpdir") "/food-shadow-test-" (System/nanoTime)))

(deftest the-issue-hashes-its-output-and-never-rewrites-an-origin
  (let [dir (tmp-dir)
        rows [{:place "AAA" :base 0.1 :F1 0.12 :F2 0.13} {:place "BBB" :base 0.2 :F1 0.23 :F2 0.21}]
        sha (fi/write-origin! dir rows {:origin (dec-of 2026)})
        mf (edn/read-string (slurp (str dir "/manifest.edn")))
        out (str dir "/shadow.tsv")]
    (is (= (lg/sha256-big out) (get-in mf [:outputs out])))
    (is (= sha (lg/sha256-big (str dir "/manifest.edn"))))
    (is (= 2 (:rows mf)))
    (is (thrown? Exception (fi/write-origin! dir rows {:origin (dec-of 2026)})))
    (doseq [f [out (str dir "/manifest.edn")]] (io/delete-file f))
    (io/delete-file dir)))

(deftest the-gate-refuses-unresolved-labels
  (let [cat {:known-lag 18}]
    (is (thrown? Exception (fs/require-known! cat [2026] (dec-of 2029))))
    (is (thrown? Exception (fs/require-known! cat [2026 2027 2028] (+ (* 12 2030) 5))))
    (is (nil? (fs/require-known! cat [2026] (+ (* 12 2030) 5))) "June 2030 resolves December 2026")))

(defn- gate-rows
  "Three origins x 200 countries; y from a hidden score h and an origin
  level (`levels`, [[year level]]: by default calm, a wave, then calm
  again); `f1` and `f2` (fn [base h level]) the variants' p."
  ([f1 f2] (gate-rows f1 f2 [[2026 -3.0] [2027 -0.5] [2028 -2.6]]))
  ([f1 f2 levels]
  (let [g (m/rng 7)]
    (vec (for [[y lvl] levels i (range 200)
               :let [h (m/normal! g) yv (< (m/next-double! g) (m/expit (+ lvl (* 1.2 h))))
                     base (m/expit (+ -1.8 (* 1.2 h)))]]
           {:origin (dec-of y) :place (str "C" i) :y yv :base base :F1 (f1 base h lvl) :F2 (f2 base h lvl)})))))

(defn- shift [p d] (m/expit (+ (m/logit p) d)))

(deftest the-gate-passes-a-level-that-tracks-waves-and-keeps-ranking
  (let [f1 (fn [b _ lvl] (shift b (+ 1.8 lvl)))
        r (fs/gate (gate-rows f1 f1) {:draws 400 :seed 1 :prior-rate (fn [_] 0.1)})]
    (is (:pass (:F1 r)) (:checks (:F1 r)))
    (is (true? (get-in r [:F1 :checks :b])) "a common shift keeps within-origin AUC")
    (testing "F2 equal to F1 cannot beat it on ranking"
      (is (not (:pass (:F2 r)))))))

(deftest the-gate-fails-a-level-that-reorders-or-equals-the-base
  (let [same (fn [b _ _] b)
        r (fs/gate (gate-rows same same) {:draws 400 :seed 1 :prior-rate (fn [_] 0.1)})]
    (is (not (:pass (:F1 r))))
    (is (not (:pass (:F2 r)))))
  (let [reorder (fn [_ h lvl] (m/expit (- lvl (* 1.2 h))))
        r (fs/gate (gate-rows reorder reorder) {:draws 400 :seed 1 :prior-rate (fn [_] 0.1)})]
    (is (false? (get-in r [:F1 :checks :b])) "F1 must keep the base's ranking exactly")
    (is (not (:pass (:F1 r))))))

(deftest empty-regime-cells-are-not-applicable
  (let [f1 (fn [b _ lvl] (shift b (+ 1.8 lvl)))
        calm (gate-rows f1 f1 [[2026 -3.0] [2027 -2.9] [2028 -3.0]])
        r (fs/gate calm {:draws 200 :seed 1 :prior-rate (fn [_] 0.1)})
        regimes (get-in r [:F1 :regimes])]
    (is (= #{:wave :post-wave :calm} (set (keys regimes))))
    (is (= :not-applicable (:wave regimes)))
    (is (= :not-applicable (:post-wave regimes)))
    (is (map? (:calm regimes)))
    (is (contains? (:checks (:F1 r)) :a) "the pooled gate still applies"))
  (testing "with no calm origin, (d) is not applicable and the other checks decide"
    (let [f1 (fn [b _ lvl] (shift b (+ 1.8 lvl)))
          r (fs/gate (gate-rows f1 f1 [[2026 -0.5] [2027 -0.6] [2028 -0.5]]) {:draws 200 :seed 1 :prior-rate (fn [_] 0.1)})]
      (is (= :not-applicable (get-in r [:F1 :checks :d])))
      (is (= :not-applicable (get-in r [:F1 :regimes :calm])))))
  (testing "classification: a wave origin's rate is at least 1.5 x 0.1630; post-wave follows a wave"
    (is (= {2026 :calm 2027 :wave 2028 :post-wave}
           (fs/regimes {(dec-of 2026) 0.05 (dec-of 2027) 0.30 (dec-of 2028) 0.10} (fn [_] 0.1))))
    (is (= {2026 :post-wave 2027 :calm 2028 :calm}
           (fs/regimes {(dec-of 2026) 0.05 (dec-of 2027) 0.10 (dec-of 2028) 0.10} (fn [_] 0.30))))))
