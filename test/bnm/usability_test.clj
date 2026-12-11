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

(deftest brier-skill-is-the-mean-gain-over-climatology
  (let [rows [{:year 1 :p 0.5 :rate 0.25 :y true} {:year 1 :p 0.5 :rate 0.25 :y false}]
        bs (fn [p y] (let [d (- p (if y 1.0 0.0))] (* d d)))
        want (/ (+ (- (bs 0.25 true) (bs 0.5 true)) (- (bs 0.25 false) (bs 0.5 false))) 2)]
    (is (close? want (us/brier-skill (us/origin-brier rows) [1])))
    (is (neg? (us/brier-skill (us/origin-brier [{:year 1 :p 0.9 :rate 0.1 :y false}]) [1])) "worse than climatology")))

(deftest a-bootstrap-p-counts-draws-at-or-below-the-null
  (is (close? (/ 1.0 5) (us/boot-p [0.1 0.2 0.3 0.4] 0.0)) "none at or below: (0 + 1) / (4 + 1)")
  (is (close? (/ 3.0 5) (us/boot-p [-0.1 0.0 0.3 0.4] 0.0)) "a draw at the null counts"))

(deftest holm-steps-down-and-stops-at-the-first-failure
  (testing "every p under its threshold"
    (is (= [true true true] (us/holm [0.001 0.02 0.03] 3 0.05))))
  (testing "0.03 fails at 0.05/2, so 0.04 fails too though it is under 0.05"
    (is (= [false false true] (us/holm [0.03 0.04 0.001] 3 0.05))))
  (testing "a family larger than the kinds tested: thresholds from 0.05/13"
    (is (= [true false] (us/holm [0.003 0.005] 13 0.05)) "0.005 > 0.05/12")
    (is (= [false] (us/holm [0.004] 13 0.05)) "0.004 > 0.05/13")))

(deftest the-eligibility-gate
  (let [good {:auc-ok true :lift 3.0 :skill-ok true :brier-ok true :ratio 1.0 :over-history-ok true}]
    (is (= {:grade "probabilities" :eligible true} (us/eligibility good)))
    (testing "probabilities but not eligible"
      (is (= {:grade "probabilities" :eligible false} (us/eligibility (assoc good :brier-ok false))) "Brier skill not shown")
      (is (= {:grade "probabilities; history does as well" :eligible false} (us/eligibility (assoc good :over-history-ok false)))))
    (testing "the registered grades, on Holm-adjusted bounds"
      (is (= {:grade "ranking" :eligible false} (us/eligibility (assoc good :skill-ok false))))
      (is (= {:grade "ranking" :eligible false} (us/eligibility (assoc good :ratio 1.6))))
      (is (= {:grade "not usable" :eligible false} (us/eligibility (assoc good :auc-ok false))))
      (is (= {:grade "not usable" :eligible false} (us/eligibility (assoc good :lift 1.9)))))))

(deftest holm-grades-a-family-of-kinds
  (testing "each criterion adjusted across the kinds; the bounds at each kind's Holm level"
    (let [strong (vec (repeat 100 0.3)) weak (vec (concat (repeat 6 -0.1) (repeat 94 0.3)))
          reps {"a" {:aucs (mapv #(+ 0.5 %) strong) :skills strong :briers strong :diffs strong}
                "b" {:aucs (mapv #(+ 0.5 %) weak) :skills weak :briers strong :diffs strong}}
          g (us/holm-family reps 2 0.05)]
      (is (true? (get-in g ["a" :skill-ok])))
      (is (false? (get-in g ["b" :skill-ok])) "p = 7/101 > 0.05, its threshold after a passes")
      (is (true? (get-in g ["b" :brier-ok])))
      (is (false? (get-in g ["b" :auc-ok])) "AUC draws at or below 0.5"))))

(deftest a-kind-report-carries-brier-skill-and-its-draws
  (let [rows (vec (for [yr (range 2000 2006) i (range 4)]
                    {:place (str "C" i) :t (+ 11 (* 12 yr)) :p (if (zero? i) 0.6 0.1) :y (and (zero? i) (even? yr)) :rate 0.15}))
        r (us/kind-report rows {:onsets {} :known-lag 18} 50)]
    (is (pos? (:brier r)))
    (is (<= (:brier-lo r) (:brier r) (:brier-hi r)))
    (is (= 50 (count (get-in r [:draws :briers]))))
    (is (= #{:aucs :skills :briers :diffs} (set (keys (:draws r)))))))

(deftest the-gate-lines-say-who-is-eligible
  (let [rep (fn [x] {:pos 30 :auc-defined 100 :brier 0.01 :brier-lo 0.005 :brier-hi 0.02 :ratio 1.0 :lift 3.0
                     :draws {:aucs (vec (repeat 100 (+ 0.5 x))) :skills (vec (repeat 100 x)) :briers (vec (repeat 100 x)) :diffs (vec (repeat 100 x))}})
        ls (vec (us/gate-lines {"a" (rep 0.1) "b" (rep -0.1)} 2))]
    (is (re-find #"^a .*probabilities +development-eligible$" (ls 0)))
    (is (re-find #"^b .*not usable +research$" (ls 1)))))

(deftest an-undefined-draw-does-not-show-the-claim
  (is (close? (/ 2.0 5) (us/boot-p [nil 0.1 0.2 0.3] 0.0)) "the nil draw counts as at or below the null"))

(deftest a-draw-without-an-onset-is-kept-and-fails
  (let [rows (vec (for [yr (range 2000 2010) i (range 4)]
                    {:place (str "C" i) :t (+ 11 (* 12 yr)) :p (if (zero? i) 0.6 0.1) :y (and (zero? i) (= yr 2003)) :rate 0.05}))
        r (us/kind-report rows {:onsets {} :known-lag 18} 200)]
    (testing "every draw is kept for the gate"
      (is (= 200 (count (get-in r [:draws :aucs]))))
      (is (= 200 (count (get-in r [:draws :diffs])))))
    (testing "draws missing the onset year have no AUC and are counted"
      (is (< 0 (:auc-defined r) 200))
      (is (= (:auc-defined r) (count (remove nil? (get-in r [:draws :aucs]))))))
    (testing "they fail the claim: p above the share of undefined draws"
      (is (>= (us/boot-p (get-in r [:draws :aucs]) 0.5) (/ (- 200 (:auc-defined r)) 201.0))))))

(deftest the-gate-decisions-are-written-for-the-world-status
  (let [rep (fn [x] {:pos 30 :auc-defined 100 :brier 0.01 :brier-lo 0.005 :brier-hi 0.02 :ratio 1.0 :lift 3.0
                     :draws {:aucs (vec (repeat 100 (+ 0.5 x))) :skills (vec (repeat 100 x)) :briers (vec (repeat 100 x)) :diffs (vec (repeat 100 x))}})
        reports {"a" (rep 0.1) "b" (rep -0.1)}]
    (is (= {"a" {:grade "probabilities" :status :development-eligible}
            "b" {:grade "not usable" :status :research}}
           (us/gate-decisions reports 2)))
    (is (= {:base :open :run "r" :from 2003 :to 2022 :family 2 :world {:manifest "m" :sha256 "s" :fingerprint {:code "c"}}
            :kinds (us/gate-decisions reports 2)}
           (us/gate-edn {:run "r" :from 2003 :to 2022 :family 2 :world {:manifest "m" :sha256 "s" :fingerprint {:code "c"}}} reports))
        "the world the run was finished from, so a status can require its fingerprint")
    (is (thrown-with-msg? Exception #"world\.edn" (us/gate-edn {:run "r" :from 2003 :to 2022 :family 2} reports))
        "a run that doesn't say which world it came from decides nothing")))
