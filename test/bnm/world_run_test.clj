(ns bnm.world-run-test
  (:require [bnm.factors]
            [bnm.kinds]
            [bnm.lattice-political]
            [bnm.named]
            [bnm.regime-filter :as rf]
            [bnm.slow-train]
            [bnm.world-run :as wr]
            [clojure.test :refer [deftest is testing]]))

(deftest the-placebo-reads-another-country
  (let [src (wr/placebo-source ["CCC" "AAA" "BBB"])]
    (is (= ["BBB" "CCC" "AAA"] (map src ["AAA" "BBB" "CCC"])))
    (is (= "Western Africa" (src "Western Africa")) "a region reads itself")))

(deftest one-nested-input-per-parent
  (let [cat {:onsets {"AAA" (sorted-set 100)} :from {"AAA" 0} :known-lag 12}
        books (atom {"bank" {} "infl" {}})
        sp (wr/with-relations {:scales [{:name :year}]} ["bank" "infl"] books {"bank" cat "infl" cat}
                              {"bank" #{:year} "infl" #{:year}}
                              {"bank" {:form :post3 :sign 1} "infl" {:form :e1 :sign -1}}
                              identity)
        {:keys [x]} ((:relations sp) :year "AAA" 120)]
    (is (= 2 (count x)))
    (is (= 1.0 (first x)) "bank's onset known in the last three years")
    (is (:relation-nest sp))
    (is (= {:rel/bank [0] :rel/infl [1]} (get-in sp [:relation-groups :year])))
    (is (= {7 [0.2 0.1] 8 [-0.2 0.1]} ((:prior sp) :year :country {:parts {:rel/bank [7] :rel/infl [8]}})))))

(deftest a-region-reads-its-countries
  ;; above the countries, the mean of the members' inputs: the share of a
  ;; region's countries in the parent's post-crisis regime
  (let [cat {:onsets {"AAA" (sorted-set 100)} :from {"AAA" 0 "BBB" 0} :known-lag 12}
        sp (wr/with-relations {:scales [{:name :year}] :parent {"AAA" "Reg" "BBB" "Reg" "Reg" "world"}}
                              ["bank"] (atom {"bank" {}}) {"bank" cat} {"bank" #{:year}}
                              {"bank" {:form :post3 :sign 1}} identity)]
    (is (= [0.5] (:x ((:relations sp) :year "Reg" 120))))
    (is (= [0.5] (:x ((:relations sp) :year "world" 120))))
    (is (= [1.0] (:x ((:relations sp) :year "AAA" 120))))))

(deftest no-parent-no-relations
  (let [sp {:scales [{:name :year}] :prior nil}]
    (is (= sp (wr/with-relations sp [] (atom {}) {} {} {} identity))
        "a kind without a parent is the world without relations")))

(deftest an-own-part-along-an-edge
  ;; a form's own part (bnm.factors): the parent's input at each country
  ;; less what the world's and the region's countries share at t, its
  ;; factor model stepped once per origin
  (let [par {"AAA" "Reg" "BBB" "Reg" "CCC" "Reg2" "DDD" "Reg2" "Reg" "world" "Reg2" "world"}
        cat {:onsets {"AAA" (sorted-set 100)} :from {"AAA" 0 "BBB" 0 "CCC" 0 "DDD" 0} :known-lag 12}
        sp (wr/with-relations {:scales [{:name :year} {:name :half-decade}] :parent par}
                              ["bank"] (atom {"bank" {}}) {"bank" cat} {"bank" #{:year}}
                              {"bank" {:form :post3-own :sign 1}} identity)
        rel (:relations sp)
        raw (fn [t] (into {} (for [c ["AAA" "BBB" "CCC" "DDD"]] [c (if (and (= c "AAA") (< 112 t 148)) 1.0 0.0)])))
        want (loop [[t & ts] [107 119 131] st (bnm.factors/online par {:discount 0.99}) out nil]
               (if t (let [[parts st] (bnm.factors/observe st t (raw t))] (recur ts st parts)) out))]
    (doseq [t [107 119]] (rel :year "AAA" t))
    (is (= [(get-in want ["AAA" :own])] (:x (rel :year "AAA" 131))))
    (is (= (:x (rel :year "AAA" 131)) (:x (rel :half-decade "AAA" 131))) "a second read at the origin")
    (is (= [(get-in want ["BBB" :own])] (:x (rel :year "BBB" 131))))
    (is (not= [1.0] (:x (rel :year "AAA" 131))) "not the raw input")))

(deftest own-parts-by-scale-with-their-reads
  ;; each scale its own factor model (a :destab-own at the half-decade
  ;; reads the half-decade's book, whatever was read first); the reads
  ;; behind an own part recorded; a region reads its countries' mean of
  ;; the raw form (the common level), not their own parts
  (let [par {"AAA" "Reg" "BBB" "Reg" "CCC" "Reg2" "DDD" "Reg2" "Reg" "world" "Reg2" "world"}
        cs ["AAA" "BBB" "CCC" "DDD"]
        cat {:onsets {} :from (zipmap cs (repeat 0)) :known-lag 12}
        book (into {} (for [[i c] (map-indexed vector cs) [sc k] [[:year 1.0] [:half-decade -5.0]]]
                        [[sc c] (into (sorted-map) (for [n (range 8)] [(+ 11 (* 12 n)) {:f (* k (+ n (* 0.3 i) (if (odd? (+ n i)) 0.5 0.0)))}]))]))
        mk #(wr/with-relations {:scales [{:name :year} {:name :half-decade}] :parent par}
                               ["bank"] (atom {"bank" book}) {"bank" cat} {"bank" #{:year :half-decade}}
                               {"bank" {:form :destab-own :sign 1}} identity)
        a (:relations (mk)) b (:relations (mk))
        ts [59 71 83 95]]
    (doseq [t ts] (a :year "AAA" t) (a :half-decade "AAA" t))
    (doseq [t ts] (b :half-decade "AAA" t) (b :year "AAA" t))
    (is (= (:x (a :half-decade "AAA" 95)) (:x (b :half-decade "AAA" 95))) "the order of reads does not matter")
    (is (not= (:x (a :half-decade "AAA" 95)) (:x (a :year "AAA" 95))) "the scales differ")
    (testing "the reads: the place's own and one for the cross-section, at its latest origin"
      (let [rs (:reads (a :half-decade "AAA" 95))]
        (is (some #(and (= "AAA" (:place %)) (= :half-decade (:scale %))) rs))
        (is (some #(= :cross-section (:place %)) rs))
        (is (<= (count rs) 7) "its six states and the cross-section's one")
        (is (every? #(< (:origin %) 95) rs))))
    (testing "a region: its countries' mean common part (what they share), never a level"
      (let [st (loop [[t & ts] [59 71 83 95] st (bnm.factors/online par {:discount 0.99}) out nil]
                 (if t
                   (let [xs (into {} (for [c cs :let [v (:x (bnm.relations/raw-input :destab {:kind "bank" :book book :catalogue cat} :year c t))] :when v] [c v]))
                         [parts st] (bnm.factors/observe st t xs)] (recur ts st parts))
                   out))]
        (is (< (Math/abs (- (first (:x (a :year "Reg" 95))) (/ (+ (get-in st ["AAA" :common]) (get-in st ["BBB" :common])) 2.0))) 1e-12))))))

(deftest own-parts-placebo-at-regions
  ;; the placebo region reads its members' placebo sources, not itself
  (let [par {"AAA" "Reg" "BBB" "Reg" "CCC" "Reg2" "DDD" "Reg2" "Reg" "world" "Reg2" "world"}
        cs ["AAA" "BBB" "CCC" "DDD"]
        cat {:onsets {} :from (zipmap cs (repeat 0)) :known-lag 12}
        book (into {} (for [[i c] (map-indexed vector cs)]
                        [[:year c] (into (sorted-map) (for [n (range 8)] [(+ 11 (* 12 n)) {:f (* (inc i) (+ n (if (odd? (+ n i)) 0.5 0.0)))}]))]))
        mk (fn [src] (:relations (wr/with-relations {:scales [{:name :year}] :parent par}
                                                     ["bank"] (atom {"bank" book}) {"bank" cat} {"bank" #{:year}}
                                                     {"bank" {:form :destab-own :sign 1}} src)))
        real (mk identity) fake (mk (wr/placebo-source cs))]
    (doseq [t [59 71 83]] (real :year "AAA" t) (fake :year "AAA" t))
    (is (not= (:x (real :year "Reg" 95)) (:x (fake :year "Reg" 95))))))

(deftest a-warning-as-a-nested-group
  ;; a kind's early warning (bnm.ews-diag) enters beside its links as one
  ;; more nested group, its prior at the design years' sign; a region
  ;; reads its countries' mean; a kind with a warning and no parent still
  ;; gets it
  (let [par {"AAA" "Reg" "BBB" "Reg" "Reg" "world"}
        warn {:sign -1 :at (fn [c t] ({["AAA" 23] 2.0 ["BBB" 23] 4.0} [c t]))}
        sp (wr/with-relations {:scales [{:name :year}] :parent par} [] (atom {}) {} {} {} identity {:warning warn})]
    (is (= {:rel/warning [0]} (get-in sp [:relation-groups :year])))
    (is (= [2.0] (:x ((:relations sp) :year "AAA" 23))))
    (is (= [3.0] (:x ((:relations sp) :year "Reg" 23))))
    (is (= [nil] (:x ((:relations sp) :year "AAA" 35))) "unknown: nil, the lattice's mean")
    (is (= {5 [-0.2 0.1]} ((:prior sp) :year :country {:parts {:rel/warning [5]}})))))

(deftest the-placebo-reads-another-country-s-warning
  (let [par {"AAA" "Reg" "BBB" "Reg" "Reg" "world"}
        warn {:sign 1 :at (fn [c _] ({"AAA" 2.0 "BBB" 4.0} c))}
        sp (wr/with-relations {:scales [{:name :year}] :parent par} [] (atom {}) {} {} {}
                              (wr/placebo-source ["AAA" "BBB"]) {:warning warn})]
    (is (= [4.0] (:x ((:relations sp) :year "AAA" 23))))))

(deftest a-warning-as-known-at-the-origin
  ;; at a year-end origin the warning is the window ending that year, as
  ;; known then; at an origin within a year, the last year ended
  (let [w (wr/warnings {:window 3 :warnings {"k" ["s" :ac1 1]}}
                       (fn [[c v]] (when (= v "s") ::series)) ["AAA"])]
    (is (fn? (get-in w ["k" :at]))))
  (is (= 2000 (bnm.lattice-political/ended (+ 11 (* 12 2000)))))
  (is (= 1999 (bnm.lattice-political/ended (+ 5 (* 12 2000)))) "mid-year: the year before, ended")
  (is (thrown? clojure.lang.ExceptionInfo (wr/warnings {"k" ["s" :ac1 1]} {} [])) "the old format refused"))

(deftest parents-and-a-warning-together
  (let [cat {:onsets {"AAA" (sorted-set 100)} :from {"AAA" 0} :known-lag 12}
        sp (wr/with-relations {:scales [{:name :year}]} ["bank" "infl"] (atom {"bank" {} "infl" {}})
                              {"bank" cat "infl" cat} {"bank" #{:year} "infl" #{:year}}
                              {"bank" {:form :post3 :sign 1} "infl" {:form :post3 :sign -1}}
                              identity {:warning {:sign -1 :at (fn [_ _] 7.0)}})]
    (is (= {:rel/bank [0] :rel/infl [1] :rel/warning [2]} (get-in sp [:relation-groups :year])))
    (is (= 3 (get-in sp [:relation-width :year])))
    (is (= [1.0 1.0 7.0] (:x ((:relations sp) :year "AAA" 120))))
    (is (= {4 [0.2 0.1] 5 [-0.2 0.1] 6 [-0.2 0.1]}
           ((:prior sp) :year :country {:parts {:rel/bank [4] :rel/infl [5] :rel/warning [6]}})))))

(deftest stock-flow-states-as-nested-groups
  ;; a kind's chosen states (bnm.state-diag) beside its links and warning:
  ;; one nested group each, signed by the design years, as known at the
  ;; origin, a region their countries' mean, unknown nil
  (let [par {"AAA" "Reg" "BBB" "Reg" "Reg" "world"}
        st [{:name "food/import_dependence" :sign 1 :at (fn [c t] ({["AAA" 2000] 0.4 ["BBB" 2000] 0.2} [c (bnm.lattice-political/ended t)]))}
            {:name "keen/debt" :sign -1 :at (fn [_ _] nil)}]
        sp (wr/with-relations {:scales [{:name :year}] :parent par} [] (atom {}) {} {} {} identity {:states st})]
    (is (= {:rel/food-import_dependence [0] :rel/keen-debt [1]} (get-in sp [:relation-groups :year])))
    (is (= [0.4 nil] (:x ((:relations sp) :year "AAA" (+ 11 (* 12 2000))))))
    (is (< (Math/abs (- 0.3 (first (:x ((:relations sp) :year "Reg" (+ 11 (* 12 2000))))))) 1e-12))
    (is (= {3 [0.2 0.1] 4 [-0.2 0.1]}
           ((:prior sp) :year :country {:parts {:rel/food-import_dependence [3] :rel/keen-debt [4]}})))))

(deftest a-run-names-its-model
  ;; the base of record (t48-world-norel) is the world without relations;
  ;; a bare run used to turn on trial 43's links (graph-t43.edn) silently
  (testing "no choice: refused, naming both"
    (is (thrown-with-msg? Exception #"--without-relations true.*--graph" (wr/model-choice {})))
    (is (thrown-with-msg? Exception #"--without-relations true" (wr/model-choice {:out "x" :end "24000" :smoke "true"})))
    (is (thrown-with-msg? Exception #"--without-relations true" (wr/model-choice {:without-relations "false"}))))
  (testing "the base of record: no relations, no graph read"
    (is (= {:relations? false :graph nil} (wr/model-choice {:without-relations "true"})))
    (is (= {:relations? false :graph nil} (wr/model-choice {:without-relations "true" :smoke "true" :kinds "coup"}))))
  (testing "links: the graph named"
    (is (= {:relations? true :graph "data/runs/sequencing/graph-t43.edn"}
           (wr/model-choice {:graph "data/runs/sequencing/graph-t43.edn"})))
    (is (= {:relations? true :graph "g.edn"} (wr/model-choice {:graph "g.edn" :placebo "true" :ews "e.edn" :states "s.edn"})))
    (is (= {:relations? true :graph "g.edn"} (wr/model-choice {:graph "g.edn" :without-relations "false"}))))
  (testing "a link option without a graph is refused, not run on a default graph"
    (doseq [k [:placebo :ews :states]]
      (is (thrown-with-msg? Exception #"--graph" (wr/model-choice {k "x"})))))
  (testing "the base with a link option is refused: it would be dropped silently"
    (doseq [k [:graph :placebo :ews :states]]
      (is (thrown-with-msg? Exception #"without relations" (wr/model-choice {:without-relations "true" k "x"})))))
  (testing "the two recorded graphs and their commands"
    (is (= "data/runs/sequencing/graph-t43.edn" wr/graph-t43))))

(deftest the-onsets-run-the-quarters-read-is-named
  ;; the quarters' offset pools the year with bnm.onsets' named model from
  ;; this run; t48 and t49 read r6-at, t50 r6-at-8ul (bead bnm-8ul)
  (is (= "r6-at" (wr/known-run {})) "a run that names none reads r6-at, as t48 and the first issue did")
  (is (= "r6-at-8ul" (wr/known-run {:known "r6-at-8ul"})))
  (is (= {:relations? false :graph nil} (wr/model-choice {:without-relations "true" :known "r6-at-8ul"}))
      "the base takes it: it is not a link option"))

(deftest bnm-56c-23-the-harness-column-without-the-world-state
  ;; a base without the world group (t51b) takes the acceptance harness's
  ;; extra column as a group of its own at the year and half-decade
  (let [sp {:start 0 :parent {"AAA" "world"} :scales [{:name :year} {:name :quarter-lead}]}
        out (get (wr/with-step2 {"k" sp} {:world-extra "noise" :seed "1"} 240) "k")
        x (:x ((:world-gauges out) :year "AAA" 131))]
    (is (= {:year 1} (:world-width out)))
    (is (= 1 (count x)))
    (is (number? (first x)))
    (is (= x (:x ((:world-gauges out) :year "world" 131))) "the same at every place")
    (is (nil? (:world-gauges (get (wr/with-step2 {"k" sp} {} 240) "k"))) "no harness, no group")))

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

(deftest bnm-56c-28-the-world-term-is-gated-unless-told-not-to
  (let [extra (fn [_] 0.0)]
    (is (= {:extra extra} (wr/once-opts {} extra)) "the gate by default: bnm.world-gauges' own")
    (is (= {:extra extra :gate nil} (wr/once-opts {:world-gate "false"} extra)) "--world-gate false, 822fea8's ungated term")))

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

(deftest bnm-a1e-real-lags-option
  ;; --real-lags true reads every slow series at its true publication;
  ;; absent or false, the base's dating; anything else is refused
  (is (false? (wr/real-lags-choice {})))
  (is (false? (wr/real-lags-choice {:real-lags "false"})))
  (is (true? (wr/real-lags-choice {:real-lags "true"})))
  (is (thrown? Exception (wr/real-lags-choice {:real-lags "yes"}))))

(deftest fresh-inputs-option
  ;; --fresh-inputs true: the year row's Maddison growth carried on by WDI
  ;; as first published; absent or false, the base's reading
  (is (false? (wr/fresh-inputs-choice {})))
  (is (false? (wr/fresh-inputs-choice {:fresh-inputs "false"})))
  (is (true? (wr/fresh-inputs-choice {:fresh-inputs "true"})))
  (is (thrown? Exception (wr/fresh-inputs-choice {:fresh-inputs "yes"}))))

(deftest wdi-editions-option
  (is (false? (wr/wdi-editions-choice {})))
  (is (false? (wr/wdi-editions-choice {:wdi-editions "false"})))
  (is (true? (wr/wdi-editions-choice {:wdi-editions "true"})))
  (is (thrown? Exception (wr/wdi-editions-choice {:wdi-editions "1"}))))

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

(deftest bnm-56c-40-regime-option
  (is (false? (wr/regime-choice {})))
  (is (true? (wr/regime-choice {:regime "true"})))
  (is (thrown? Exception (wr/regime-choice {:regime "yes"})))
  (let [scales [{:name :quarter-lead :per 3 :offset 3 :horizon 9} {:name :year :per 12 :offset 0 :horizon 24}]
        sp {:frailty {} :scales scales :start (* 12 1980) :end (+ 11 (* 12 2000))}
        ;; the gauges unread before 1985, then calm but for a stress reading in 1998
        lead-f (fn [_ t] (let [y (quot t 12)]
                           (if (< y 1985) [nil nil nil nil] [(if (= y 1998) 3.0 0.1) 1.0 (if (= y 1998) 3.0 0.1) 0.2])))
        specs {"market_crash" sp "food_price_shock" sp "banking_crisis" sp "coup" sp}
        out (wr/with-regime specs true lead-f)]
    (testing "the kinds of regime-sets take the year node's regime, the others nothing"
      (is (= #{"market_crash" "food_price_shock" "banking_crisis"} (set (filter #(get-in out [% :regime]) (keys out)))))
      (is (= sp (out "coup")))
      (is (= [1.0 0.25] (get-in out ["market_crash" :regime :year :prior])))
      (is (= [0.5 0.25] (get-in out ["food_price_shock" :regime :year :prior]))))
    (testing "read at December origins; unread gauges leave the stationary law (x 0), a stress reading raises it"
      (let [at (get-in out ["market_crash" :regime :year :at])]
        (is (nil? (at (* 12 1990))))
        (is (< (Math/abs (double (first (at (+ 11 (* 12 1984)))))) 1e-12))
        (is (> (second (at (+ 11 (* 12 1998)))) 0.9))))
    (is (= specs (wr/with-regime specs false nil)))
    (is (thrown? Exception (wr/with-regime {"market_crash" (dissoc sp :frailty)} true lead-f)) "needs the frailty")))

(deftest bnm-56c-40-regime-clim-option
  (is (false? (wr/regime-clim-choice {})))
  (is (true? (wr/regime-clim-choice {:regime-clim "true"})))
  (is (thrown? Exception (wr/regime-clim-choice {:regime-clim "yes"})))
  (is (thrown? Exception (wr/regime-clim-choice {:regime-clim "true" :regime "true"})) "not with 5b's delta")
  (let [scales [{:name :quarter-lead :per 3 :offset 3 :horizon 9} {:name :year :per 12 :offset 0 :horizon 24}]
        sp {:frailty {} :scales scales :start (* 12 1980) :end (+ 11 (* 12 2000))}
        lead-f (fn [_ t] (let [y (quot t 12)]
                           (if (< y 1985) [nil nil nil nil] [(if (= y 1998) 3.0 0.1) 1.0 (if (= y 1998) 3.0 0.1) (if (= y 1998) 3.0 0.2)])))
        specs {"market_crash" (assoc-in sp [:frailty :gauges :year] [:baa12 :us-curve :vix12])
               "food_price_shock" (assoc-in sp [:frailty :gauges :year] [:world-food12])
               "banking_crisis" sp "coup" sp}
        out (wr/with-regime-clim specs true lead-f)]
    (testing "the kinds of regime-sets take the year node's regime climatology, the others nothing"
      (is (= #{"market_crash" "food_price_shock" "banking_crisis"} (set (filter #(get-in out [% :regime-clim]) (keys out)))))
      (is (= (specs "coup") (out "coup"))))
    (testing "pi from the first origin with a gauge read; nil before it"
      (let [at (get-in out ["market_crash" :regime-clim :year :at])
            drv (wr/regime-drivers lead-f [:baa12 :us-curve :vix12] (:start sp) (:end sp))
            os (range (+ 11 (* 12 1980)) (inc (:end sp)) 12)
            read? (reductions #(or %1 (boolean (some some? (drv %2)))) false os)]
        (is (nil? (at (+ 11 (* 12 1984)))))
        (is (some true? read?))
        (doseq [[t r] (map vector os (rest read?))]
          (is (= r (some? (at t))) t))
        (is (> (at (+ 11 (* 12 1998))) 0.9))))
    (testing "the gauge mean: each frailty gauge's regime mean, with its theory sign; none where no frailty gauge"
      (let [at (get-in out ["market_crash" :regime-clim :year :at])
            gm (get-in out ["market_crash" :regime-clim :year :gauge-mean])
            t (+ 11 (* 12 1998)) pi (at t)]
        (is (= (mapv #(rf/emission-mean rf/financial % pi) [1.0 -1.0 1.0]) (gm t)))
        (is (nil? (gm (+ 11 (* 12 1984)))) "no pi, no centring"))
      (let [gm (get-in out ["food_price_shock" :regime-clim :year :gauge-mean])
            at (get-in out ["food_price_shock" :regime-clim :year :at])
            t (+ 11 (* 12 1998))]
        (is (number? (at t)))
        (is (= [(rf/emission-mean rf/food 1.0 (at t))] (gm t))))
      (is (nil? (get-in out ["banking_crisis" :regime-clim :year :gauge-mean]))))
    (is (= specs (wr/with-regime-clim specs false nil)))
    (testing "--regime-clim uncentred (after the planted test, before any world run): the climatology, the gauge mean as read"
      (is (= :uncentred (wr/regime-clim-choice {:regime-clim "uncentred"})))
      (let [u (wr/with-regime-clim specs :uncentred lead-f)]
        (is (fn? (get-in u ["market_crash" :regime-clim :year :at])))
        (is (nil? (get-in u ["market_crash" :regime-clim :year :gauge-mean])))))))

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

(deftest the-theory-tables-take-the-wdi-editions
  ;; PIT 2 (bnm-7yg.8.3.2): --wdi-editions reaches the kind theories' tables,
  ;; not only the lattice's; real lags stay the slow table's alone
  (let [eds {2002 100}]
    (is (= {:vars #{"x"} :real-lags true :wdi-editions eds} (wr/theory-db-opts "data/slow/series.tsv" #{"x"} {:real-lags true :wdi-editions eds})))
    (is (= {:vars #{"x"} :wdi-editions eds} (wr/theory-db-opts "data/derived/rer-annual.tsv" #{"x"} {:real-lags true :wdi-editions eds})))
    (is (= {:vars #{"x"}} (wr/theory-db-opts "data/derived/rer-annual.tsv" #{"x"} {:real-lags true})))
    (is (= {:vars #{"x"} :real-lags false} (wr/theory-db-opts "data/slow/series.tsv" #{"x"} {:real-lags false})) "the base's options, unchanged")
    (is (= {:vars #{"x"} :real-lags true :pit-sources true} (wr/theory-db-opts "data/slow/series.tsv" #{"x"} {:real-lags true :pit-sources true})) "PIT 3")))

(deftest pit-sources-option
  (is (false? (wr/pit-sources-choice {})))
  (is (true? (wr/pit-sources-choice {:pit-sources "true"})))
  (is (thrown? Exception (wr/pit-sources-choice {:pit-sources "yes"})))
  (is (true? (:pit-sources (wr/spec-opts {:pit-sources "true"} {}))))
  (is (false? (:pit-sources (wr/spec-opts {} {})))))

(deftest pit-calendar-option
  ;; PIT 4 (bnm-7yg.8.3.4, audit 7): banking onsets known 18 months on, and
  ;; every catalogue flagged so the calendar reaches the labels, kernels and
  ;; benchmarks (bnm.lattice-banking/published-through, label-known-at)
  (let [cats {"banking_crisis" {:known-lag 12} "coup" {:known-lag 1}}
        p (wr/with-pit-calendar cats)]
    (is (= 18 (get-in p ["banking_crisis" :known-lag])))
    (is (= 1 (get-in p ["coup" :known-lag])))
    (is (every? :pit-calendar (vals p))))
  (is (false? (wr/pit-calendar-choice {})))
  (is (true? (wr/pit-calendar-choice {:pit-calendar "true"}))))

(deftest pit-releases-option
  (is (false? (wr/pit-releases-choice {})))
  (is (true? (wr/pit-releases-choice {:pit-releases "true"})))
  (is (true? (:pit-releases (wr/spec-opts {:pit-releases "true"} {})))))
