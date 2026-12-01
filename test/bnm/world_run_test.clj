(ns bnm.world-run-test
  (:require [bnm.factors]
            [bnm.kinds]
            [bnm.lattice-political]
            [bnm.named]
            [bnm.slow-train]
            [bnm.world-run :as wr]
            [clojure.test :refer [deftest is testing]]))

(deftest a-run-names-its-model
  ;; the base of record (t48-world-norel) is the world without relations,
  ;; the only model since the links were withdrawn
  (testing "no choice, or another value: refused"
    (is (thrown-with-msg? Exception #"--without-relations true" (wr/model-choice {})))
    (is (thrown-with-msg? Exception #"--without-relations true" (wr/model-choice {:out "x" :end "24000" :smoke "true"})))
    (is (thrown-with-msg? Exception #"--without-relations true" (wr/model-choice {:without-relations "false"}))))
  (testing "the base of record"
    (is (= {:relations? false} (wr/model-choice {:without-relations "true"})))
    (is (= {:relations? false} (wr/model-choice {:without-relations "true" :smoke "true" :kinds "coup"})))))

(deftest the-onsets-run-the-quarters-read-is-named
  ;; the quarters' offset pools the year with bnm.onsets' named model from
  ;; this run; t48 and t49 read r6-at, t50 r6-at-8ul (bead bnm-8ul)
  (is (= "r6-at" (wr/known-run {})) "a run that names none reads r6-at, as t48 and the first issue did")
  (is (= "r6-at-8ul" (wr/known-run {:known "r6-at-8ul"})))
  (is (= {:relations? false} (wr/model-choice {:without-relations "true" :known "r6-at-8ul"}))))

(deftest bnm-56c-26-the-prior-rate-is-the-other-kinds'
  ;; a node with nothing resolved reads the onsets and rows the other kinds'
  ;; nodes at its scale and level have resolved by then
  (let [clims (atom {"food" {[:year :country] [0 0]}
                     "coup" {[:year :country] [3 100] [:year :region] [5 10]}
                     "war" {[:year :country] [7 200]}})
        prior (wr/cross-kind-prior clims "food")]
    (is (= [10 300] (prior :year :country)))
    (is (= [5 10] (prior :year :region)))
    (is (= [0 0] (prior :half-decade :country)) "nothing anywhere: no prior")
    (is (= [7 200] ((wr/cross-kind-prior clims "coup") :year :country)) "never its own")
    (swap! clims assoc-in ["war" [:year :country]] [8 300])
    (is (= [11 400] (prior :year :country)) "as of the month it is read")))

(deftest bnm-5rn-leading-food2-option
  (is (false? (wr/leading-food2-choice {:leading "true"})))
  (is (true? (wr/leading-food2-choice {:leading "true" :leading-food2 "true"})))
  (is (thrown? Exception (wr/leading-food2-choice {:leading-food2 "true"})) "needs --leading true")
  (is (thrown? Exception (wr/leading-food2-choice {:leading "true" :leading-food2 "1"}))))

(deftest bnm-96j-at-risk-option
  ;; --at-risk catalogue: each catalogue carries its rule's grid, refractory
  ;; and barred months (bnm.kinds/at-risk-rules); without it, the base's
  (let [db {["AAA" "economy/inflation"] {:period [(+ (* 12 1990) 11) (+ (* 12 1991) 11) (+ (* 12 1992) 11)]
                                         :value [10.0 50.0 20.0]}}
        cats {"growth_collapse" {:known-lag 18} "inflation_crisis" {:onsets {"AAA" (sorted-set (* 12 1991))} :known-lag 18}
              "coup" {:known-lag 12} "food_price_shock" {:known-lag 18}}
        out (wr/at-risk cats db "catalogue")]
    (is (= cats (wr/at-risk cats db nil)))
    (is (= {:known-lag 18 :grid [12 0] :refractory 60} (out "growth_collapse")))
    (is (= #{(* 12 1992)} (set (get-in out ["inflation_crisis" :barred "AAA"]))))
    (is (= {:known-lag 12} (out "coup")) "no rule beyond the busy months")
    (is (= [3 2] (get-in out ["food_price_shock" :grid])) "the quarterly catalogue's onsets at quarter ends")
    (is (thrown? Exception (wr/at-risk cats db "busy")))))

(deftest bnm-96j-every-catalogue-keeps-its-declared-rule
  ;; on the data: no onset off its grid, within its refractory of the one
  ;; before, or on a barred month (the rules describe the catalogues)
  (when (.exists (java.io.File. "data/derived/econ-events.csv"))
    (let [db (bnm.named/load-series "data/slow/series.tsv" (bnm.slow-train/read-variables "data/slow/variables.tsv"))
          cats (wr/at-risk (bnm.kinds/catalogues) db "catalogue")]
      (doseq [[k {:keys [onsets grid refractory barred]}] cats :when grid
              [u os] onsets]
        (let [[g ph] grid]
          (is (every? #(= ph (mod % g)) os) (str k " " u " off its grid"))
          (when refractory
            (is (every? (fn [[a b]] (>= (- b a) refractory)) (partition 2 1 os)) (str k " " u " within its refractory")))
          (is (not-any? (get barred u #{}) os) (str k " " u " on a barred month")))))))

(deftest bnm-11y-lead-std-option
  (is (nil? (wr/lead-std-choice {:leading "true"})))
  (is (= :history (wr/lead-std-choice {:leading "true" :lead-std "history"})))
  (is (thrown? Exception (wr/lead-std-choice {:lead-std "history"})))
  (is (thrown? Exception (wr/lead-std-choice {:leading "true" :lead-std "node"}))))

(deftest bnm-v1y-frailty-gauges-option
  (is (false? (wr/frailty-gauges-choice {:leading "true" :leading-priors "true"})))
  (is (true? (wr/frailty-gauges-choice {:leading "true" :leading-priors "true" :frailty-gauges "true"})))
  (is (thrown? Exception (wr/frailty-gauges-choice {:leading "true" :frailty-gauges "true"})) "needs the theory priors")
  (is (thrown? Exception (wr/frailty-gauges-choice {:leading "true" :leading-priors "true" :frailty-gauges "yes"})))
  (testing "the world gauges of the year node go to its frailty; a country-varying gauge stays a model input"
    (let [specs {"market_crash" {:frailty {} :gauge-names {:year [:a :baa12 :us-curve :vix12] :quarter-lead [:baa12 :vix12]}}
                 "food_price_shock" {:frailty {:rhos [0.0]} :gauge-names {:year [:a :world-food12 :food12-x-imports]}}
                 "coup" {:frailty {}}}
          out (wr/with-frailty-gauges specs true)]
      (is (= {:gauges {:year [:baa12 :us-curve :vix12]}} (get-in out ["market_crash" :frailty])))
      (is (= {:rhos [0.0] :gauges {:year [:world-food12]}} (get-in out ["food_price_shock" :frailty])))
      (is (= {:frailty {}} (out "coup")))
      (is (= specs (wr/with-frailty-gauges specs false)))
      (is (thrown? Exception (wr/with-frailty-gauges {"market_crash" {:gauge-names {:year [:baa12]}}} true)) "needs the frailty"))))

(deftest sovereign-catalogue-option
  ;; bnm-7yg.8.11 step 2b: --sovereign-catalogue gmd|boc swaps in that
  ;; sovereign catalogue (data/derived/sovereign-<name>.csv) and only it;
  ;; without it nothing is read; any other value is refused
  (let [cats {"sovereign_default" {:from {"AAA" 0} :known-lag 18} "coup" {:known-lag 12}}
        d {:onsets {"AAA" (sorted-set 24000)} :from {"AAA" 0} :through {"AAA" 24200} :known-lag 18}]
    (is (= cats (wr/sovereign-outcomes cats nil (fn [_] (throw (ex-info "read" {}))))))
    (is (= {"sovereign_default" d "coup" {:known-lag 12}}
           (wr/sovereign-outcomes cats "boc" (fn [nm] (is (= "boc" nm)) d))))
    (is (= d (get (wr/sovereign-outcomes cats "gmd" (fn [nm] (is (= "gmd" nm)) d)) "sovereign_default")))
    (is (thrown? Exception (wr/sovereign-outcomes cats "imf" (fn [_] d))))))

(deftest the-theory-tables-take-the-backcast-mask
  ;; every dating rule is load-series' own; the theory tables take only
  ;; --backcast exclude's mask
  (is (= {:vars #{"x"}} (wr/theory-db-opts "data/slow/series.tsv" #{"x"} {})))
  (is (= {:vars #{"x"} :backcast-before {"x" 1}} (wr/theory-db-opts "data/derived/rer-annual.tsv" #{"x"} {:backcast-before {"x" 1}}))))

