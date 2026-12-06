(ns bnm.calibration-replay-test
  (:require [bnm.calibration-replay :as cr]
            [clojure.test :refer [deftest is testing]]))

(defn- origin
  "An origin's escalation rows: quiet violence forecasts at raw `p`, which
  come true at `rate`, `n` of them."
  [p rate n]
  (vec (for [i (range n)]
         {:id (str "N" i) :level :country :channel :violence :stratum :quiet :p p
          :outcome (< (mod i 100) (* 100 rate))})))

(deftest the-replay-is-causal
  (let [r (cr/replay [(origin 0.35 0.1 200) (origin 0.35 0.1 200)] [:raw :neighbour])]
    (testing "the first origin is calibrated by an empty table: its raw probability"
      (is (every? #(= 0.35 (get-in % [:cal :raw]) (get-in % [:cal :neighbour])) (take 200 (:rows r)))))
    (testing "the second by what the first taught"
      (is (every? #(< (get-in % [:cal :raw]) 0.2) (drop 200 (:rows r)))))))

(deftest both-priors-are-scored-on-the-same-rows
  ;; well-seen forecasts at 0.35 come true 10%; a few at 0.45 never do
  (let [origins (for [_ (range 6)] (into (origin 0.35 0.1 300) (origin 0.45 0.0 2)))
        {:keys [rows]} (cr/replay origins [:raw :neighbour])
        m (cr/metrics rows [:raw :neighbour])]
    (is (= (get-in m [:overall :raw :n]) (get-in m [:overall :neighbour :n]) (count rows)))
    (testing "the thin bin: rows whose bin had seen fewer than :shrink when calibrated"
      (is (pos? (get-in m [:thin :raw :n])))
      (is (< (get-in m [:thin :neighbour :brier]) (get-in m [:thin :raw :brier]))))
    (is (contains? (:by-key m) [:violence :quiet]))
    (is (every? #(contains? (get-in m [:overall %]) :log) [:raw :neighbour :uncalibrated]))))

(deftest a-rows-file-line-is-read-as-the-training-run-wrote-it
  (let [r (cr/parse-line "UKR\t:country\tviolence\tactive\t10.0\t20.0\t12\t8\t11\t15\t0.4\t0.2\t0.1")]
    (is (= {:id "UKR" :level :country :channel :violence :stratum :active :p 0.4 :outcome true} r))
    (is (nil? (cr/parse-line "UKR\t:country\tverbal-coop\tactive\t10.0\t20.0\t12\t8\t11\t15\t0.4\t0.2\t0.1"))
        "not an escalation channel")
    (is (nil? (cr/parse-line "r/africa\t:region\tviolence\tactive\t10.0\t20.0\t12\t8\t11\t15\t0.4\t0.2\t0.1"))
        "regions are not learned from")))

(deftest the-lender-is-the-nearest-bin-seen-enough-the-lower-on-a-tie
  (let [n [0 0 0 50 0 0 0 50 0 0 0 0 0 0]]
    (is (= 5 (cr/lender (assoc n 5 12) 5 10)) "a bin seen enough lends to itself")
    (is (= 3 (cr/lender n 5 10)) "two below and two above: the lower")
    (is (= 7 (cr/lender n 6 10)))
    (is (= 7 (cr/lender n 12 10)))
    (is (nil? (cr/lender (vec (repeat 14 0)) 6 10)) "none seen enough")))
