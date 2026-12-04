(ns bnm.usability-test
  (:require [bnm.usability :as us]
            [clojure.test :refer [deftest is testing]]))

(defn- close? [a b] (< (Math/abs (- (double a) (double b))) 1e-9))

(def cat0
  "Months: A's onsets at 100, 160 and 200, published 18 months on."
  {:onsets {"A" (sorted-set 100 160 200)} :known-lag 18})

(deftest history-counts-published-onsets-once-each
  (testing "only onsets published by the origin count"
    (is (= 0 (us/history cat0 "A" 117)) "100 is published at 118")
    (is (= 1 (us/history cat0 "A" 118)))
    (is (= 2 (us/history cat0 "A" 178)) "160 is published at 178")
    (is (= 2 (us/history cat0 "A" 217)) "200 is not yet published"))
  (testing "ten years to the origin, one count per onset"
    (is (= 3 (us/history cat0 "A" 218)) "200 published, 100 still in (98, 200]")
    (is (= 2 (us/history cat0 "A" 220)) "100 leaves the window at 220")
    (is (= 0 (us/history cat0 "Z" 300)) "a country without onsets")))

(deftest within-origin-auc-pools-by-onset-pairs
  (let [rows [{:year 1 :p 0.9 :y true} {:year 1 :p 0.1 :y false}               ; 1 pair, ranked right
              {:year 2 :p 0.1 :y true} {:year 2 :p 0.5 :y false} {:year 2 :p 0.6 :y false}]] ; 2 pairs, wrong
    (testing "per origin: the Mann-Whitney sum and the pairs"
      (is (= {1 [1.0 1] 2 [0.0 2]} (us/origin-pairs rows :p))))
    (testing "pooled by pairs, not averaged over origins"
      (is (close? (/ 1.0 3) (us/pooled-auc (us/origin-pairs rows :p) [1 2])))
      (is (close? 1.0 (us/pooled-auc (us/origin-pairs rows :p) [1 1])) "a draw repeats an origin"))
    (testing "ties count half"
      (is (= {1 [0.5 1]} (us/origin-pairs [{:year 1 :p 0.3 :y true} {:year 1 :p 0.3 :y false}] :p))))
    (testing "an origin without both outcomes adds nothing"
      (is (= {} (us/origin-pairs [{:year 3 :p 0.2 :y false}] :p))))))

(deftest log-skill-is-the-mean-gain-over-climatology
  (let [rows [{:year 1 :p 0.5 :rate 0.25 :y true} {:year 1 :p 0.5 :rate 0.25 :y false}]
        ll (fn [p y] (- (Math/log (if y p (- 1 p)))))
        want (/ (+ (- (ll 0.25 true) (ll 0.5 true)) (- (ll 0.25 false) (ll 0.5 false))) 2)]
    (is (close? want (us/log-skill (us/origin-loss rows) [1])))))

(deftest lift-is-the-top-tenth's-rate-over-the-rate
  (let [rows (concat [{:p 0.9 :y true}] (for [i (range 9)] {:p (* 0.01 i) :y (= i 0)}))]
    (is (close? (/ 1.0 0.2) (us/lift rows)) "top tenth: one row, an onset; rate 2 in 10")))

(deftest the-registered-grades
  (let [good {:auc-lo 0.6 :lift 3.0 :skill-lo 0.01 :ratio 1.0 :over-history-lo 0.05}]
    (is (= "probabilities" (us/grade good)))
    (is (= "ranking" (us/grade (assoc good :skill-lo -0.01))))
    (is (= "ranking" (us/grade (assoc good :ratio 1.6))))
    (is (= "ranking" (us/grade (assoc good :ratio 0.6))))
    (is (= "not usable" (us/grade (assoc good :auc-lo 0.5))) "the bound must be above 0.5")
    (is (= "not usable" (us/grade (assoc good :lift 1.9))))
    (is (= "probabilities; history does as well" (us/grade (assoc good :over-history-lo 0.0))))
    (is (= "not usable" (us/grade (assoc good :lift 1.0 :over-history-lo -0.1))) "no history note when not usable")))

(deftest interval-draws-are-seeded
  (is (= (us/draws [1 2 3] 5 1) (us/draws [1 2 3] 5 1)))
  (is (every? #(= 3 (count %)) (us/draws [1 2 3] 5 1))))
