(ns bnm.market-rerank-test
  "t192-rerank (docs/CALIBRATION.md): market crashes' year country
  forecasts re-ranked within each December origin, the origin's mean held."
  (:require [augur.math :as m]
            [bnm.market-rerank :as mr]
            [clojure.test :refer [deftest is testing]]))

(def places (mapv #(str "A" (char (+ 65 (quot % 10))) (char (+ 65 (mod % 10)))) (range 12)))
(def decembers (mapv #(+ (* 12 %) 11) (range 1985 2011)))

(defn- world [seed]
  (let [g (m/rng seed)
        x (into {} (for [u places t decembers] [[u t] (m/normal! g)]))
        y (into {} (for [[k v] x] [k (< (m/next-double! g) (m/expit (+ -1.5 (* 1.2 v))))]))]
    {:x x :y y}))

(defn- forecasts [w]
  (vec (concat
        (for [t decembers u places] {:scale :year :place u :origin t :p 0.2 :y (get-in w [:y [u t]])})
        ;; rows that must not change: a region's year row, quarter rows
        (for [t decembers] {:scale :year :place "R1" :origin t :p 0.4 :y true})
        (for [t decembers u places] {:scale :quarter-lead :place u :origin t :p 0.05 :y false}))))

(defn- opts [w]
  {:learning (fn [u t] (when-some [y (get-in w [:y [u t]])] {:y y :known-at (+ t 24)}))
   :features (fn [u t] [(get-in w [:x [u t]])])
   :from (+ (* 12 2000) 11) :train-from (+ (* 12 1985) 11)})

(defn- year-p [fs] (into {} (for [{:keys [scale place origin p]} fs :when (and (= :year scale) (= 3 (count place)))] [[place origin] p])))

(deftest the-rerank-ranks-and-holds-the-mean
  (let [w (world 1) in (forecasts w) out (mr/rerank in (opts w))
        before (year-p in) after (year-p out)]
    (testing "the input's informative feature moves the ranking"
      (let [t (+ (* 12 2008) 11)]
        (is (< (after [(apply min-key #(get-in w [:x [% t]]) places) t])
               (after [(apply max-key #(get-in w [:x [% t]]) places) t])))))
    (testing "each origin's mean over its issued country rows is held"
      (doseq [t decembers]
        (let [mean (fn [ps] (/ (reduce + (for [u places] (ps [u t]))) (count places)))]
          (is (< (Math/abs (- (mean before) (mean after))) 1e-12) t))))
    (testing "only year country rows at December origins from :from change"
      (doseq [[a b] (map vector in out)]
        (if (and (= :year (:scale a)) (= 3 (count (:place a))) (>= (:origin a) (+ (* 12 2000) 11)))
          (is (= (dissoc a :p) (dissoc b :p)))
          (is (= a b)))))))

(deftest with-nothing-to-rank-the-forecasts-stand
  (let [w (world 2) in (forecasts w)
        out (mr/rerank in (assoc (opts w) :features (fn [_ _] [0.0])))]
    (doseq [[k p] (year-p out)]
      (is (< (Math/abs (- p ((year-p in) k))) 1e-12) k))))

(deftest an-origin-reads-only-labels-known-by-it
  (let [w (world 3) t (+ (* 12 2004) 11)
        later (fn [_ t'] (> (+ t' 24) t))
        flipped (update w :y #(into {} (for [[[u t'] y] %] [[u t'] (if (later u t') (not y) y)])))
        a (year-p (mr/rerank (forecasts w) (opts w)))
        b (year-p (mr/rerank (forecasts w) (assoc (opts w) :learning (:learning (opts flipped)))))]
    (doseq [u places] (is (= (a [u t]) (b [u t])) u))))

(deftest a-shift-common-to-an-origin-changes-nothing
  (let [w (world 4)
        shifted (fn [u t] [(+ (get-in w [:x [u t]]) (* 0.37 (mod t 7)))])
        a (year-p (mr/rerank (forecasts w) (opts w)))
        b (year-p (mr/rerank (forecasts w) (assoc (opts w) :features shifted)))]
    ;; equal up to augur.logit/fit's Newton stopping tolerance (about 2e-9 seen)
    (doseq [[k p] a] (is (< (Math/abs (- p (b k))) 1e-6) k))))
