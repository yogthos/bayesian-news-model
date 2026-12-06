(ns bnm.fiscal-shadow-test
  "Fiscal consolidations as a forward-only shadow (docs/CALIBRATION.md,
  registered 5 December 2026; bnm-rjz): S1's reversal rerank, S2's level,
  the issue and the gate's refusals. Identity and fit checks only; no score
  of history."
  (:require [augur.math :as m]
            [bnm.fiscal-shadow :as fs]
            [bnm.fiscal-shadow-issue :as fi]
            [bnm.ledger :as lg]
            [bnm.stocks :as sk]
            [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.test :refer [deftest is testing]]))

(def dec-of (fn [y] (+ (* 12 y) 11)))
(def units ["AAA" "BBB" "CCC" "DDD"])

(defn- world []
  {:forecasts (vec (concat (for [y (range 1990 2027) u units] {:scale :year :place u :origin (dec-of y) :p 0.25})
                           (for [y (range 1990 2027) u units] {:scale :quarter-lead :place u :origin (dec-of y) :p 0.05})
                           (for [y (range 1990 2027)] {:scale :year :place "R1" :origin (dec-of y) :p 0.3})))
   :learning (fn [u t] (when (< t (dec-of 2023)) {:y (or (even? (quot t 12)) (= u "BBB")) :known-at (+ t 42)}))})

(def readers
  ;; exp24 and bal24 by country, moving with the year so the median moves
  {:exp (fn [u t] (let [k (mod (quot t 12) 4)] ({"AAA" (+ 1.0 k) "BBB" 3.0 "CCC" (- k) "DDD" 0.5} u)))
   :bal (fn [u _] ({"AAA" -2.0 "BBB" -0.5 "CCC" 1.0} u))})

(defn- opts [rd]
  {:learning (:learning (world)) :readers rd :units units :from (dec-of 2026) :train-from (dec-of 1980)})

(defn- at [rows t] (filter #(and (= :year (:scale %)) (= 3 (count (:place %))) (= t (:origin %))) rows))

(deftest the-reads-are-24-month-changes-at-availability
  ;; annual values dated at the year's end, out nine months later
  (let [s (sk/series (for [y (range 2015 2026)] [(dec-of y) (+ (dec-of y) 9) (double (* y 0.1))]))
        db {["AAA" "fiscal/expenditure_gdp"] s ["AAA" "fiscal/balance_gdp"] s}
        rd (fs/readers db)]
    (testing "at December 2025 the latest published year is 2024, compared with 2022"
      (is (< (Math/abs (- 0.2 ((:exp rd) "AAA" (dec-of 2025)))) 1e-9))
      (is (< (Math/abs (- 0.2 ((:bal rd) "AAA" (dec-of 2025)))) 1e-9)))
    (is (nil? ((:exp rd) "BBB" (dec-of 2025))))))

(deftest the-fiscal-series-load-as-the-theory-layers-read-them
  (let [f (java.io.File/createTempFile "fiscal-series" ".tsv")]
    (spit f (str "AAA\tfiscal/expenditure_gdp\ta\t2022-12-31\t2023-09-30\t40.0\n"
                 "AAA\tfiscal/expenditure_gdp\ta\t2024-12-31\t2025-09-30\t43.0\n"
                 "AAA\tfiscal/balance_gdp\ta\t2024-12-31\t2025-09-30\t-3.0\n"
                 "AAA\tfiscal/revenue_gdp\ta\t2024-12-31\t2025-09-30\t40.0\n"))
    ;; the fiscal series are not in data/slow/variables.tsv, and data/ is not in git
    (let [db (fi/load-fiscal (.getPath f) [] {})]
      (is (= #{["AAA" "fiscal/expenditure_gdp"] ["AAA" "fiscal/balance_gdp"]} (set (keys db))) "only the two registered series")
      (is (< (Math/abs (- 3.0 ((:exp (fs/readers db)) "AAA" (dec-of 2025)))) 1e-9)))
    (.delete f)))

(deftest s1-reads-both-reversal-features-standardized-across-countries
  (let [f (fs/feature-fn readers units)
        t (dec-of 2026)
        z (fn [xs] (let [n (count xs) mu (/ (reduce + xs) n) sd (Math/sqrt (/ (reduce + (map #(* (- % mu) (- % mu)) xs)) n))]
                     (mapv #(/ (- % mu) sd) xs)))
        k (mod 2026 4)
        e (z [(+ 1.0 k) 3.0 (double (- k)) 0.5]) b (z [-2.0 -0.5 1.0])]
    (is (< (Math/abs (- (e 0) (first (f "AAA" t)))) 1e-12))
    (is (< (Math/abs (- (b 1) (second (f "BBB" t)))) 1e-12))
    (is (= 0.0 (second (f "DDD" t))) "a missing value reads 0")))

(deftest the-level-input-is-the-median-then-standardized-over-origins
  (let [u (fs/level-input readers units)
        t (dec-of 2026) k (mod 2026 4)
        med (let [v (vec (sort [(+ 1.0 k) 3.0 (double (- k)) 0.5]))] (/ (+ (v 1) (v 2)) 2.0))]
    (is (< (Math/abs (- med (first (u t)))) 1e-12))
    (let [zs (fs/level-x readers units (dec-of 1980))]
      (is (= 1 (count (zs t))))
      (is (number? (first (zs t)))))))

(deftest s1-holds-the-origin-mean-and-moves-only-fiscal-december-year-country-rows
  (let [{:keys [forecasts]} (world)
        out (fs/s1 forecasts (opts readers))
        mean (fn [rs] (/ (reduce + (map :p (at rs (dec-of 2026)))) 4.0))]
    (is (< (Math/abs (- (mean forecasts) (mean out))) 1e-9))
    (is (not= (map :p (at forecasts (dec-of 2026))) (map :p (at out (dec-of 2026)))))
    (doseq [[x y] (map vector forecasts out)]
      (when-not (and (= :year (:scale x)) (= 3 (count (:place x))) (>= (:origin x) (dec-of 2026)))
        (is (= x y))))))

(deftest s2-has-one-coefficient-and-no-intercept
  (let [rows (fs/level-rows (:forecasts (world)) (opts readers) (dec-of 2026))
        b (fs/level-fit rows)]
    (is (seq rows))
    (is (= 1 (alength ^doubles b))))
  (testing "with no learning rows the coefficient is the prior mean, +0.10"
    (is (< (Math/abs (- 0.10 (aget ^doubles (fs/level-fit []) 0))) 1e-12)))
  (testing "a level input that reads nothing leaves S2 exactly S1, whatever the outcomes' level"
    (let [quiet (assoc readers :exp (fn [_ _] nil))
          o (opts quiet)]
      (is (= (fs/s1 (:forecasts (world)) o) (fs/s2 (:forecasts (world)) o))))))

(deftest each-origin-has-equal-weight-in-s2
  (let [{:keys [forecasts learning]} (world)
        s (dec-of 2000)
        extra (for [r forecasts :when (and (= s (:origin r)) (= :year (:scale r)) (= 3 (count (:place r))))]
                (assoc r :place (str (subs (:place r) 0 2) "X")))
        lrn (fn [u t] (learning (if (= \X (last u)) (str (subs u 0 2) (subs u 0 1)) u) t))
        o (assoc (opts readers) :learning lrn)
        rows (fs/level-rows forecasts o (dec-of 2026))
        a (fs/level-fit rows)
        b (fs/level-fit (fs/level-rows (into forecasts extra) o (dec-of 2026)))]
    (is (every? #(< (Math/abs (- 1.0 %)) 1e-12) (vals (reduce (fn [acc r] (update acc (:origin r) (fnil + 0.0) (:w r))) {} rows))))
    (is (< (Math/abs (- (aget ^doubles a 0) (aget ^doubles b 0))) 1e-9) [(vec a) (vec b)])))

(deftest s2-keeps-s1-s-order-with-one-common-shift
  (let [{:keys [forecasts]} (world)
        o (opts readers)
        a (at (fs/s1 forecasts o) (dec-of 2026))
        b (at (fs/s2 forecasts o) (dec-of 2026))
        d (map #(- (m/logit (:p %2)) (m/logit (:p %1))) a b)]
    (is (= (mapv :place (sort-by :p a)) (mapv :place (sort-by :p b))))
    (is (not (zero? (first d))))
    (is (every? #(< (Math/abs (- % (first d))) 1e-9) d))
    (doseq [[x y] (map vector forecasts (fs/s2 forecasts o))]
      (when-not (and (= :year (:scale x)) (= 3 (count (:place x))) (>= (:origin x) (dec-of 2026)))
        (is (= x y))))))

(deftest the-shadow-rows-are-the-origin-s-year-country-rows
  (let [rows (fs/shadow-rows (:forecasts (world)) (opts readers) (dec-of 2026))]
    (is (= units (mapv :place rows)))
    (is (every? #(and (= 0.25 (:base %)) (:S1 %) (:S2 %)) rows))
    (is (thrown? Exception (fs/shadow-rows (:forecasts (world)) (opts readers) (dec-of 2025))))))

(deftest the-issue-hashes-its-output-and-never-rewrites-an-origin
  (let [dir (str (System/getProperty "java.io.tmpdir") "/fiscal-shadow-test-" (System/nanoTime))
        rows [{:place "AAA" :base 0.2 :S1 0.22 :S2 0.25}]
        sha (fi/write-origin! dir rows {:origin (dec-of 2026)})
        out (str dir "/shadow.tsv") mpath (str dir "/manifest.edn")
        mf (edn/read-string (slurp mpath))]
    (is (= "place\tbase\tS1\tS2\nAAA\t0.2\t0.22\t0.25\n" (slurp out)))
    (is (= (lg/sha256-big out) (get-in mf [:outputs out])))
    (is (= sha (lg/sha256-big mpath)))
    (is (thrown? Exception (fi/write-origin! dir rows {:origin (dec-of 2026)})))
    (doseq [f [out mpath]] (io/delete-file f))
    (io/delete-file dir)))

(deftest the-gate-refuses-unresolved-labels
  (is (thrown? Exception (fs/require-known! {:known-lag 18} [2026] (dec-of 2029))))
  (is (nil? (fs/require-known! {:known-lag 18} [2026] (+ (* 12 2030) 5)))))

(defn- gate-rows
  "Three origins x 200 countries; y from a hidden score h and an origin
  level; the base ranks on a noisy copy of h; `s1` and `s2` (fn [base h
  level]) the variants' p."
  ([s1 s2] (gate-rows s1 s2 [[2026 -1.6] [2027 -0.2] [2028 -1.4]]))
  ([s1 s2 levels]
   (let [g (m/rng 9)]
     (vec (for [[y lvl] levels i (range 200)
                :let [h (m/normal! g) e (m/normal! g)
                      yv (< (m/next-double! g) (m/expit (+ lvl (* 1.2 h))))
                      base (m/expit (+ -1.2 (* 0.4 h) (* 0.8 e)))]]
            {:origin (dec-of y) :place (str "C" i) :y yv :base base :S1 (s1 base h lvl) :S2 (s2 base h lvl)})))))

(deftest the-gate-passes-ranking-then-level-and-fails-the-base
  (let [s1 (fn [_ h _] (m/expit (+ -1.0 (* 1.2 h))))
        s2 (fn [_ h lvl] (m/expit (+ lvl (* 1.2 h))))
        r (fs/gate (gate-rows s1 s2) {:draws 400 :seed 1 :prior-rate (fn [_] 0.2)})]
    (is (:pass (:S1 r)) (:checks (:S1 r)))
    (is (:pass (:S2 r)) (:checks (:S2 r)))
    (is (true? (get-in r [:S2 :checks :same-order])) "a common shift keeps S1's within-origin AUC"))
  (testing "a variant equal to the base passes nothing"
    (let [same (fn [b _ _] b)
          r (fs/gate (gate-rows same same) {:draws 400 :seed 1 :prior-rate (fn [_] 0.2)})]
      (is (not (:pass (:S1 r))))
      (is (not (:pass (:S2 r))))))
  (testing "S2 cannot pass when it reorders S1"
    (let [s1 (fn [_ h _] (m/expit (+ -1.0 (* 1.2 h))))
          s2 (fn [_ h lvl] (m/expit (+ lvl (* 0.6 h) (* 0.3 h h))))
          r (fs/gate (gate-rows s1 s2) {:draws 400 :seed 1 :prior-rate (fn [_] 0.2)})]
      (is (false? (get-in r [:S2 :checks :same-order])))
      (is (not (:pass (:S2 r)))))))

(deftest empty-regime-cells-are-not-applicable
  (let [s1 (fn [_ h _] (m/expit (+ -1.0 (* 1.2 h))))
        r (fs/gate (gate-rows s1 s1 [[2026 -2.0] [2027 -2.1] [2028 -2.0]]) {:draws 200 :seed 1 :prior-rate (fn [_] 0.1)})]
    (is (= :not-applicable (get-in r [:S1 :regimes :wave])))
    (is (= :not-applicable (get-in r [:S1 :regimes :post-wave])))
    (is (map? (get-in r [:S1 :regimes :calm]))))
  (is (= {2026 :calm 2027 :wave 2028 :post-wave}
         (fs/regimes {(dec-of 2026) 0.2 (dec-of 2027) 0.4 (dec-of 2028) 0.2} (fn [_] 0.2)))))
