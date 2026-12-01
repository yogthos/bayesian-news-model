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

(deftest the-reference-forecasts
  (let [r {:forecasts [{:scale :year :place "KEN" :origin 11 :p 0.2 :y true}
                       {:scale :quarter-lead :place "KEN" :origin 11 :p 0.1 :y nil}]
           :book {[:year "KEN"] (sorted-map 11 {:p 0.35 :s 0.0 :issued {:p 0.2}})
                  [:quarter-lead "KEN"] (sorted-map 11 {:p 0.1 :s 0.0})}}]
    (is (= [0.35 0.1] (map :p (:forecasts (wr/reference-forecasts r)))) "the state's p where it is kept apart")
    (is (= [true nil] (map :y (:forecasts (wr/reference-forecasts r)))))))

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

(deftest food-outcomes-option
  ;; --food-outcomes monthly swaps in the monthly food catalogue at its
  ;; publication lag (bnm-56c.30); without it the base's catalogue stands;
  ;; any other value is refused
  (let [db {["AAA" "food/food_inflation"] {:period (vec (range 24000 24100)) :value (vec (repeat 100 3.0))}}
        cats {"food_price_shock" {:known-lag 18} "coup" {:known-lag 12}}]
    (is (= cats (wr/food-outcomes cats db nil)))
    (is (= 9 (get-in (wr/food-outcomes cats db "monthly") ["food_price_shock" :known-lag])))
    (is (= {:known-lag 12} ((wr/food-outcomes cats db "monthly") "coup")))
    (is (thrown? Exception (wr/food-outcomes cats db "quarterly")))))

(deftest fresh-inputs-option
  ;; --fresh-inputs true: the year row's Maddison growth carried on by WDI
  ;; as first published; absent or false, the base's reading
  (is (false? (wr/fresh-inputs-choice {})))
  (is (false? (wr/fresh-inputs-choice {:fresh-inputs "false"})))
  (is (true? (wr/fresh-inputs-choice {:fresh-inputs "true"})))
  (is (thrown? Exception (wr/fresh-inputs-choice {:fresh-inputs "yes"}))))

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
        out (wr/at-risk cats db nil "catalogue")]
    (is (= cats (wr/at-risk cats db nil nil)))
    (is (= {:known-lag 18 :grid [12 0] :refractory 60} (out "growth_collapse")))
    (is (= #{(* 12 1992)} (set (get-in out ["inflation_crisis" :barred "AAA"]))))
    (is (= {:known-lag 12} (out "coup")) "no rule beyond the busy months")
    (is (= [3 2] (get-in out ["food_price_shock" :grid])) "the quarterly catalogue's onsets at quarter ends")
    (is (= [1 0] (get-in (wr/at-risk cats db "monthly" "catalogue") ["food_price_shock" :grid])) "--food-outcomes monthly")
    (is (thrown? Exception (wr/at-risk cats db nil "busy")))))

(deftest bnm-96j-every-catalogue-keeps-its-declared-rule
  ;; on the data: no onset off its grid, within its refractory of the one
  ;; before, or on a barred month (the rules describe the catalogues)
  (when (.exists (java.io.File. "data/derived/econ-events.csv"))
    (let [db (bnm.named/load-series "data/slow/series.tsv" (bnm.slow-train/read-variables "data/slow/variables.tsv"))
          cats (wr/at-risk (bnm.kinds/catalogues) db nil "catalogue")]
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

(deftest growth-outcomes-option
  ;; --growth-outcomes quarterly swaps in the quarterly growth-collapse
  ;; catalogue (bnm-56c.37), its covered units only, known five months after
  ;; the quarter; without it the base's catalogue stands and nothing is
  ;; read; any other value is refused
  (let [cats {"growth_collapse" {:from {"AAA" 0 "BBB" 0} :known-lag 18} "coup" {:known-lag 12}}
        q {:onsets {"AAA" #{24005}} :busy {"AAA" #{24005}} :from {"AAA" 23000} :through {"AAA" 24100} :known-lag 5}
        read (fn [c] (is (= cats c)) q)]
    (is (= cats (wr/growth-outcomes cats nil (fn [_] (throw (ex-info "read" {}))))))
    (is (= q (get (wr/growth-outcomes cats "quarterly" read) "growth_collapse")))
    (is (= ["AAA"] (keys (get-in (wr/growth-outcomes cats "quarterly" read) ["growth_collapse" :from]))) "the covered units only")
    (is (= {:known-lag 12} ((wr/growth-outcomes cats "quarterly" read) "coup")))
    (is (thrown? Exception (wr/growth-outcomes cats "monthly" read)))
    (testing "annual-covered: the annual catalogue at the quarterly catalogue's units, the comparison's base"
      (let [cats (assoc cats "growth_collapse" {:onsets {"AAA" #{24000} "BBB" #{24012}} :busy {"AAA" #{24000} "BBB" #{24012}}
                                                :from {"AAA" 0 "BBB" 0} :through {"AAA" 24200 "BBB" 24200} :known-lag 18})
            out (wr/growth-outcomes cats "annual-covered" (fn [_] q))]
        (is (= {:onsets {"AAA" #{24000}} :busy {"AAA" #{24000}} :from {"AAA" 0} :through {"AAA" 24200} :known-lag 18}
               (out "growth_collapse")))
        (is (= {:known-lag 12} (out "coup")))))))

(deftest bnm-56c-38-at-risk-knows-the-quarterly-growth-catalogue
  ;; the quarterly growth catalogue dates onsets at quarter ends, once in
  ;; twenty quarters; the annual one in Januaries, once in five years
  (let [cats {"growth_collapse" {:known-lag 5} "food_price_shock" {:known-lag 9}}]
    (is (= {:known-lag 5 :grid [3 2] :refractory 60} ((wr/at-risk cats {} "monthly" "catalogue" "quarterly") "growth_collapse")))
    (is (= {:known-lag 9 :grid [1 0] :refractory 12} ((wr/at-risk cats {} "monthly" "catalogue" "quarterly") "food_price_shock")))
    (is (= [12 0] (get-in (wr/at-risk cats {} nil "catalogue" nil) ["growth_collapse" :grid])))
    (is (= [12 0] (get-in (wr/at-risk cats {} nil "catalogue") ["growth_collapse" :grid])) "the four-argument form as before")))

(deftest bnm-56c-38-run-catalogues-reads-growth-outcomes
  ;; the merge of growth-q left --growth-outcomes out of run-catalogues: the
  ;; option must swap the catalogue (and the at-risk rule must follow it)
  (when (.exists (java.io.File. "data/derived/gdp-quarterly.csv"))
    (let [cats (wr/run-catalogues {:growth-outcomes "quarterly" :at-risk "catalogue"})]
      (is (= 5 (get-in cats ["growth_collapse" :known-lag])))
      (is (= [3 2] (get-in cats ["growth_collapse" :grid]))))))

(deftest bnm-56c-38-next-quarter-option
  (is (false? (wr/next-quarter-choice {})))
  (is (false? (wr/next-quarter-choice {:next-quarter "false"})))
  (is (true? (wr/next-quarter-choice {:next-quarter "true"})))
  (is (thrown? Exception (wr/next-quarter-choice {:next-quarter "yes"})))
  (is (thrown? Exception (wr/next-quarter-choice {:next-quarter "true" :fresh-frailty "quarter-now"}))
      "the next-quarter scale replaces the frailty-only one"))

(deftest bnm-56c-38-the-scale-s-own-catalogues
  ;; food by month, growth by quarter, the rest as the run's; each with its
  ;; at-risk rule under --at-risk catalogue; the kinds whose catalogue for the
  ;; scale is sub-annual get it, never banking
  (let [annual {:onsets {"AAA" (sorted-set 1200 1212)} :known-lag 18}
        sub {:onsets {"AAA" (sorted-set 1203 1209 1214 1220)} :known-lag 3}
        cats {"growth_collapse" annual "food_price_shock" (assoc sub :known-lag 18) "market_crash" sub
              "sovereign_default" annual "banking_crisis" sub}
        food (fn [_] (assoc sub :known-lag 9 :monthly true))
        growth (fn [_] (assoc sub :known-lag 5 :quarterly true))
        nq (wr/nq-catalogues cats {:food food :growth growth :at-risk nil})]
    (is (:monthly (nq "food_price_shock")))
    (is (:quarterly (nq "growth_collapse")))
    (is (= sub (nq "market_crash")))
    (is (= annual (nq "sovereign_default")))
    (is (= #{"food_price_shock" "growth_collapse" "market_crash"} (wr/nq-kinds nq (keys cats))))
    (let [nq (wr/nq-catalogues cats {:food food :growth growth :at-risk "catalogue"})]
      (is (= [1 0] (get-in nq ["food_price_shock" :grid])))
      (is (= [3 2] (get-in nq ["growth_collapse" :grid])))
      (is (= [3 0] (get-in nq ["market_crash" :grid]))))
    (testing "a run already on the monthly food catalogue keeps it"
      (is (= :kept (get-in (wr/nq-catalogues (assoc cats "food_price_shock" {:known-lag 9 :x :kept}) {:food food :growth growth :food-outcomes "monthly"})
                           ["food_price_shock" :x]))))))

(deftest bnm-56c-38-the-scale-s-design-and-frailty-gauges
  ;; the quarter design for the next quarter only where the spec has it;
  ;; its frailty takes the world gauges it reads that carry a theory prior
  (is (= wr/quarter-design (wr/design-for {:scales [{:name :quarter-lead} {:name :year}]})))
  (let [d (wr/design-for {:scales [{:name :quarter-next :leaf true} {:name :quarter-lead} {:name :year}]})]
    (is (= (get-in d [:without-at :quarter-lead]) (get-in d [:without-at :quarter-next])))
    (is (= {:from :year} (get-in d [:downscale :quarter-next]))))
  (let [specs {"market_crash" {:frailty {} :gauge-names {:year [:a :baa12 :us-curve :vix12] :quarter-next [:credit :us-curve :baa12 :vix12]}
                               :named-prior {:year {:baa12 [0.5 0.1]} :quarter-next {:us-curve [-0.4 0.1] :baa12 [0.5 0.1] :vix12 [0.25 0.1]}}}
               "growth_collapse" {:frailty {} :gauge-names {:year [:baa12] :quarter-next [:world-food12 :baa12 :us-curve :vix12]}
                                  :named-prior {:quarter-next {:baa12 [0.4 0.1] :us-curve [-0.3 0.1] :vix12 [0.3 0.1]}}}}
        out (wr/with-frailty-gauges specs true)]
    (is (= {:year [:baa12 :us-curve :vix12] :quarter-next [:us-curve :baa12 :vix12]} (get-in out ["market_crash" :frailty :gauges])))
    (is (= {:year [:baa12] :quarter-next [:baa12 :us-curve :vix12]} (get-in out ["growth_collapse" :frailty :gauges]))
        "world food12 has no prior at growth collapses")))

(deftest bnm-56c-38-horizon-priors-option
  ;; --horizon-priors true: the next quarter's priors (docs/LEADING.md),
  ;; needing the scale and the theory priors; off by default
  (is (false? (wr/horizon-priors-choice {})))
  (is (true? (wr/horizon-priors-choice {:horizon-priors "true" :next-quarter "true" :leading "true" :leading-priors "true"})))
  (is (thrown? Exception (wr/horizon-priors-choice {:horizon-priors "true" :leading "true" :leading-priors "true"})) "needs --next-quarter")
  (is (thrown? Exception (wr/horizon-priors-choice {:horizon-priors "true" :next-quarter "true" :leading "true"})) "needs --leading-priors")
  (is (thrown? Exception (wr/horizon-priors-choice {:horizon-priors "yes" :next-quarter "true" :leading "true" :leading-priors "true"}))))

(deftest fiscal-outcomes-option
  ;; t163: --fiscal-outcomes discretionary swaps in the D2 catalogue;
  ;; without it nothing is read; any other value is refused
  (let [cats {"fiscal_consolidation" {:from {"AAA" 0} :known-lag 18} "coup" {:known-lag 12}}
        d {:onsets {"AAA" (sorted-set 24000)} :busy {"AAA" (sorted-set 24000)} :from {"AAA" 0} :through {"AAA" 24200} :known-lag 18}]
    (is (= cats (wr/fiscal-outcomes cats nil (fn [_] (throw (ex-info "read" {}))))))
    (is (= d (get (wr/fiscal-outcomes cats "discretionary" (fn [c] (is (= cats c)) d)) "fiscal_consolidation")))
    (is (thrown? Exception (wr/fiscal-outcomes cats "cyclical" (fn [_] d))))))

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

