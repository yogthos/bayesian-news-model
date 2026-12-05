(ns bnm.leak-attribution-test
  (:require [bnm.leak-attribution :as la]
            [clojure.test :refer [deftest is testing]]))

(defn- dec-of [y] (+ 11 (* 12 y)))

(deftest waves-in-uses-the-period-mean
  (let [ys (merge
            ;; 2003: 1 of 4, 2004: 3 of 4, 2005: 0 of 4; mean 1/3, so 2004 (0.75) is a wave
            (into {} (for [[y n] [[2003 1] [2004 3] [2005 0]] i (range 4)]
                       [[(str "P" i) (dec-of y)] (< i n)]))
            ;; outside the period: 1990 all onsets, 1991 none
            (into {} (for [i (range 4)] [[(str "P" i) (dec-of 1990)] true]))
            (into {} (for [i (range 4)] [[(str "P" i) (dec-of 1991)] false])))]
    (is (= #{(dec-of 2004)} (la/waves-in ys 2003 2005)))
    (is (= #{(dec-of 1990)} (la/waves-in ys 1985 1995)))))

(deftest zscores-within-origin-missing-is-zero
  (let [o1 (dec-of 2003) o2 (dec-of 2004)
        ks [["A" o1] ["B" o1] ["C" o1] ["A" o2] ["B" o2]]
        z (la/zscores {["A" o1] 1.0 ["B" o1] 3.0 ["A" o2] 5.0 ["B" o2] 5.0} ks)]
    (testing "standardised over the origin's present values (sample sd)"
      (is (< (Math/abs (+ (/ 1.0 (Math/sqrt 2.0)) (z ["A" o1]))) 1e-9))
      (is (< (Math/abs (- (/ 1.0 (Math/sqrt 2.0)) (z ["B" o1]))) 1e-9)))
    (testing "missing counts as the origin's mean"
      (is (= 0.0 (z ["C" o1]))))
    (testing "no spread gives 0"
      (is (= 0.0 (z ["A" o2]))))))

(deftest composite-signs-and-sums
  (let [o (dec-of 2003)
        ks [["A" o] ["B" o]]
        c (la/composite {:x {["A" o] 1.0 ["B" o] 2.0} :y {["A" o] 1.0 ["B" o] 2.0}} {:x 1.0 :y -1.0} ks)]
    (is (< (Math/abs (c ["A" o])) 1e-9))
    (let [c2 (la/composite {:x {["A" o] 1.0 ["B" o] 2.0}} {:x -1.0} ks)]
      (is (> (c2 ["A" o]) (c2 ["B" o]))))))

(deftest score-on-restricts-origins
  (let [o1 (dec-of 1990) o2 (dec-of 2005) o3 (dec-of 2006)
        ys {["A" o1] true ["B" o1] false ["A" o2] true ["B" o2] false ["A" o3] false ["B" o3] true}
        xs {["A" o1] 1.0 ["B" o1] 0.0 ["A" o2] 1.0 ["B" o2] 0.0 ["A" o3] 1.0 ["B" o3] 0.0}
        r (la/score-on xs ys #(< (quot % 12) 2003) #(= % o2))]
    (is (= 1.0 (:dir r)))
    (is (= 1.0 (:auc r)))
    (is (= 2 (:n r)))))

(deftest paired-diff-on-common-rows
  (let [o1 (dec-of 2005) o2 (dec-of 2006)
        ys {["A" o1] true ["B" o1] false ["A" o2] true ["B" o2] false}
        good {["A" o1] 1.0 ["B" o1] 0.0 ["A" o2] 1.0 ["B" o2] 0.0}
        bad {["A" o1] 0.0 ["B" o1] 1.0 ["A" o2] 0.0 ["B" o2] 1.0}
        r (la/paired-diff good bad ys #{o1 o2})]
    (is (= 1.0 (:d r)))
    (is (= 1.0 (:lo r)))))
