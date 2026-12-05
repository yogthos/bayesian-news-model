(ns bnm.growth-shadow-test
  "Growth regimes as a forward-only shadow (docs/CALIBRATION.md, registered
  4 December 2026): G1 and G2's features. Identity checks only; no score."
  (:require [augur.math :as m]
            [bnm.growth-shadow :as gs]
            [bnm.market-rerank :as mr]
            [clojure.test :refer [deftest is testing]]))

(def units ["AAA" "BBB" "CCC" "DDD"])
(def dec-of (fn [y] (+ (* 12 y) 11)))

(def readers
  {:income (fn [u _] ({"AAA" 1000.0 "BBB" 10000.0 "CCC" 100000.0} u))
   :openness (fn [u _] ({"AAA" 20.0 "BBB" 60.0 "CCC" 40.0 "DDD" 80.0} u))
   :gauges (fn [t] [(double (mod (quot t 12) 5)) (when (>= t (dec-of 1990)) (double (mod (quot t 12) 3)))])})

(defn- z [xs] (let [n (count xs) mu (/ (reduce + xs) n)
                    sd (Math/sqrt (/ (reduce + (map #(* (- % mu) (- % mu)) xs)) n))]
                (mapv #(/ (- % mu) sd) xs)))

(deftest g1-reads-logged-income-and-openness-standardized-across-countries
  (let [f (gs/feature-fn readers units :G1 (dec-of 1980)) t (dec-of 2026)
        zi (z (mapv #(Math/log %) [1000.0 10000.0 100000.0])) zo (z [20.0 60.0 40.0 80.0])]
    (is (= 2 (count (f "AAA" t))))
    (is (< (Math/abs (- (first (f "AAA" t)) (zi 0))) 1e-12))
    (is (< (Math/abs (- (second (f "BBB" t)) (zo 1))) 1e-12))
    (testing "a missing value reads 0"
      (is (= 0.0 (first (f "DDD" t)))))))

(deftest g2-adds-the-four-products-with-the-standardized-gauges
  (let [g1 (gs/feature-fn readers units :G1 (dec-of 1980))
        g2 (gs/feature-fn readers units :G2 (dec-of 1980))
        t (dec-of 2026) gz (gs/gauge-z (:gauges readers) (dec-of 1980) t)
        [i o] (g1 "CCC" t) [b v] gz]
    (is (= 6 (count (g2 "CCC" t))))
    (is (= [i o] (subvec (g2 "CCC" t) 0 2)))
    (is (every? #(< (Math/abs %) 1e-12) (map - (subvec (g2 "CCC" t) 2) [(* i b) (* i v) (* o b) (* o v)])))))

(deftest a-gauge-is-standardized-on-decembers-up-to-the-origin-only
  (let [t (dec-of 2000)
        later (assoc readers :gauges (fn [t'] (if (> t' t) [99.0 99.0] ((:gauges readers) t'))))]
    (is (= (gs/gauge-z (:gauges readers) (dec-of 1980) t) (gs/gauge-z (:gauges later) (dec-of 1980) t)))
    (let [[b] (gs/gauge-z (:gauges readers) (dec-of 1980) t)
          xs (mapv #(first ((:gauges readers) (dec-of %))) (range 1980 2001))]
      (is (< (Math/abs (- b (peek (z xs)))) 1e-12)))))

(deftest a-missing-gauge-zeroes-its-products
  (let [g2 (gs/feature-fn readers units :G2 (dec-of 1980)) t (dec-of 1985)]
    (testing "the VIX before 1990"
      (is (= [0.0 0.0] [(nth (g2 "AAA" t) 3) (nth (g2 "AAA" t) 5)]))
      (is (not= 0.0 (nth (g2 "AAA" t) 2))))))

(deftest g2-is-g1-when-the-gauges-read-nothing
  (let [quiet (assoc readers :gauges (fn [_] [nil nil]))
        fs (vec (concat (for [y (range 1985 2027) u (take 3 units)] {:scale :year :place u :origin (dec-of y) :p 0.1})
                        (for [y (range 1985 2027) u (take 3 units)] {:scale :quarter-lead :place u :origin (dec-of y) :p 0.03})))
        learning (fn [u t] (when (< t (dec-of 2024)) {:y (= u "AAA") :known-at (+ t 42)}))
        opts (fn [v] {:learning learning :features (gs/feature-fn quiet units v (dec-of 1980))
                      :from (dec-of 2026) :train-from (dec-of 1985) :prior 1.0})
        a (mr/rerank fs (opts :G1)) b (mr/rerank fs (opts :G2))]
    (doseq [[x y] (map vector a b)] (is (< (Math/abs (- (:p x) (:p y))) 1e-9)))
    (testing "only year country rows at the shadow origin change, their mean held"
      (doseq [[x y] (map vector fs a)]
        (when-not (and (= :year (:scale x)) (= (dec-of 2026) (:origin x)))
          (is (= x y))))
      (let [m (fn [rs] (/ (reduce + (map :p (filter #(and (= :year (:scale %)) (= (dec-of 2026) (:origin %))) rs))) 3))]
        (is (< (Math/abs (- (m fs) (m a))) 1e-9))
        (is (> (some #(when (and (= "AAA" (:place %)) (= :year (:scale %)) (= (dec-of 2026) (:origin %))) (:p %)) a) 0.1))))))

(deftest the-shadow-issue-holds-only-the-origin-s-year-country-rows
  (let [fs (vec (concat (for [y (range 1985 2027) u (take 3 units)] {:scale :year :place u :origin (dec-of y) :p 0.1})
                        (for [u (take 3 units)] {:scale :year :place u :origin (dec-of 2026) :p 0.1 :extra 1})
                        [{:scale :year :place "R1" :origin (dec-of 2026) :p 0.3}]))
        fs (vec (distinct (map #(dissoc % :extra) fs)))
        learning (fn [u t] (when (< t (dec-of 2024)) {:y (= u "AAA") :known-at (+ t 42)}))
        opt (fn [v] {:learning learning :features (gs/feature-fn readers units v (dec-of 1980))
                     :from (dec-of 2026) :train-from (dec-of 1985) :prior 1.0})
        rows (gs/shadow-rows fs {:G1 (opt :G1) :G2 (opt :G2)} (dec-of 2026))]
    (is (= ["AAA" "BBB" "CCC"] (mapv :place rows)))
    (is (every? #(= 0.1 (:base %)) rows))
    (is (< (Math/abs (- 0.1 (/ (reduce + (map :G1 rows)) 3))) 1e-9))
    (is (< (Math/abs (- 0.1 (/ (reduce + (map :G2 rows)) 3))) 1e-9))
    (is (thrown? Exception (gs/shadow-rows fs {:G1 (opt :G1)} (dec-of 2025))))))

(defn- gate-rows
  "Three origins x 60 countries; y from a hidden score h; base flat-ish,
  `g1` and `g2` (fn [h noise]) the variants' p."
  [g1 g2]
  (let [g (m/rng 7)]
    (vec (for [y [2026 2027 2028] i (range 60)
               :let [h (m/normal! g) yv (< (m/next-double! g) (m/expit (+ -2.0 (* 1.5 h)))) e (m/normal! g)]]
           {:origin (dec-of y) :place (str "C" i) :y yv
            :base (m/expit (+ -1.6 (* 0.8 e))) :G1 (g1 h e) :G2 (g2 h e)}))))

(deftest the-gate-passes-a-variant-that-ranks-and-fails-one-that-does-not
  (let [good (fn [h e] (m/expit (+ -2.0 (* 1.5 h) (* 0.1 e))))
        r (gs/gate (gate-rows good good) {:draws 400 :seed 1})]
    (is (:pass (:G1 r)))
    (testing "G2 equal to G1 cannot beat it"
      (is (not (:pass (:G2 r))))
      (is (true? (get-in r [:G2 :alone :pass]))))
    (testing "signs: positive is better"
      (is (pos? (get-in r [:G1 :auc :diff]))) (is (pos? (get-in r [:G1 :log :diff]))))))

(deftest the-gate-fails-a-variant-equal-to-the-base
  (let [same (fn [_ e] (m/expit (+ -1.6 (* 0.8 e))))
        r (gs/gate (gate-rows same same) {:draws 400 :seed 1})]
    (is (not (:pass (:G1 r))))
    (is (not (:pass (:G2 r))) "G2 cannot pass when G1 fails")))

(deftest one-origin-cannot-carry-the-gate
  (let [rows (gate-rows (fn [h e] (m/expit (+ -2.0 (* 1.5 h) (* 0.1 e)))) (fn [_ e] (m/expit (+ -1.6 (* 0.8 e)))))
        ;; G1 ranks only at 2026, the reverse of the truth elsewhere
        rows (mapv #(if (= (:origin %) (dec-of 2026)) % (assoc % :G1 (- 1.0 (:G1 %)))) rows)
        r (gs/gate rows {:draws 400 :seed 1})]
    (is (= 1 (count (filter pos? (vals (get-in r [:G1 :per-origin]))))))
    (is (not (:pass (:G1 r))))))
