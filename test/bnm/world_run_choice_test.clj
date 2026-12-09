(ns bnm.world-run-choice-test
  "Pins the world run's true/false options (flag-choice) and the others'
  values, refusals and their messages."
  (:require [bnm.world-run :as wr]
            [clojure.test :refer [deftest is testing]]))

(defn- refusal [f opts] (try (f opts) nil (catch clojure.lang.ExceptionInfo e [(ex-message e) (ex-data e)])))

(deftest flags
  (doseq [[f k] [[wr/dated-credit-choice :dated-credit] [wr/at-risk-published-choice :at-risk-published]]]
    (is (false? (f {})))
    (is (false? (f {k "false"})))
    (is (false? (f {k false})) "a false value is absent")
    (is (true? (f {k "true"})))
    (is (= [(str "bnm.world-run: --" (name k) " takes true or false, not yes") {}] (refusal f {k "yes"})))
    (is (= [(str "bnm.world-run: --" (name k) " takes true or false, not ") {}] (refusal f {k ""})))))

(deftest flags-with-dependencies
  (is (true? (wr/leading-choice {:leading "true" :leading-priors "true"})))
  (is (= ["bnm.world-run: --leading-priors true sets the priors of --leading true's gauges" {}]
         (refusal wr/leading-choice {:leading "x" :leading-priors "true"})) "the dependency is checked first")
  (is (true? (wr/frailty-gauges-choice {:frailty-gauges "true" :leading "true" :leading-priors "true"}))))

(deftest the-fitted-aftermath-layers-are-withdrawn
  ;; t133: --aftermath and --aftermath-net read onsets before their
  ;; publication lag, dropped the fit's intercept and fit without the
  ;; node's base; --aftermath-gauges replaces them
  (is (nil? (wr/withdrawn-check {})))
  (doseq [flag [:aftermath :aftermath-net]]
    (is (= [(str "bnm.world-run: --" (name flag) " is withdrawn: its kernels read onsets before their publication lag (docs/CALIBRATION.md t133); use --aftermath-gauges") {}]
           (refusal wr/withdrawn-check {flag "coup"})))))

(deftest the-node's-aftermath-gauges
  ;; --aftermath-gauges (t133): the kernels as the year node's gauges
  (is (nil? (wr/aftermath-gauges-choice {} ["coup"])))
  (is (= ["coup" "war_onset"] (wr/aftermath-gauges-choice {:aftermath-gauges "all"} ["coup" "war_onset"])))
  (is (= ["bnm.world-run: --aftermath-gauges names a kind not run: nope" {}]
         (refusal #(wr/aftermath-gauges-choice % ["coup"]) {:aftermath-gauges "nope"})))
  (is (= ["coup"] (wr/aftermath-gauges-choice {:aftermath-gauges "coup"} ["coup" "war_onset"]))))

(deftest the-world's-stress-by-its-direction
  ;; --direction-gauges (t135): kinds whose year node reads BAA and the VIX
  (is (nil? (wr/direction-gauges-choice {} ["market_crash"])))
  (is (= ["market_crash"] (wr/direction-gauges-choice {:direction-gauges "market_crash"} ["market_crash" "coup"])))
  (is (= ["bnm.world-run: --direction-gauges: only kinds whose year node reads BAA and the VIX, not coup" {:kind "coup"}]
         (refusal #(wr/direction-gauges-choice % ["coup"]) {:direction-gauges "coup"})))
  (is (= ["bnm.world-run: --direction-gauges names a kind not run: growth_collapse" {}]
         (refusal #(wr/direction-gauges-choice % ["market_crash"]) {:direction-gauges "growth_collapse"}))))

(deftest the-direction-gauges'-scales
  ;; --direction-at (t136): the scales that read them, the year by default
  (is (= [:year] (wr/direction-at-choice {})))
  (is (= [:quarter-lead :quarter-w2] (wr/direction-at-choice {:direction-at "quarter-lead,quarter-w2" :direction-gauges "market_crash"})))
  (is (= ["bnm.world-run: --direction-at needs --direction-gauges" {}]
         (refusal wr/direction-at-choice {:direction-at "quarter-lead"}))))

(deftest the-theories'-stocks-decay-from-known-onsets
  ;; --theory-decay (t137)
  (is (nil? (wr/theory-decay-choice {})))
  (is (= ["coup"] (wr/theory-decay-choice {:theory-decay "coup" :kind-theory "coup,fiscal_consolidation"})))
  (is (= ["bnm.world-run: --theory-decay names a kind without a theory in --kind-theory: war_onset" {}]
         (refusal wr/theory-decay-choice {:theory-decay "war_onset" :kind-theory "coup"})))
  (is (= ["bnm.world-run: --theory-decay: no stocks declared for war_onset" {:kind "war_onset"}]
         (refusal wr/theory-decay-choice {:theory-decay "war_onset" :kind-theory "war_onset"})))
  (let [d (wr/onset-decay {:onsets {"A" (sorted-set 100)} :release {:month 9} :known-lag 18})]
    ;; bnm-7yg.8.3.6: a catalogue published once a year is known at its release
    (is (= 0.0 (d "A" 116)) "the onset at 100 (year 8) released in October of year 9, month 117")
    (is (< (Math/abs (- (Math/pow 0.5 (/ 17 48.0)) (d "A" 117))) 1e-12) "known at the release, not at 118"))
  (let [d (wr/onset-decay {:onsets {"A" (sorted-set 100 200)} :known-lag 18})]
    (is (= 0.0 (d "A" 117)) "the onset at 100 known at 118")
    (is (< (Math/abs (- (Math/pow 0.5 (/ 18 48.0)) (d "A" 118))) 1e-12) "time since the onset, once known")
    (is (< (Math/abs (- 0.5 (d "A" 148))) 1e-12) "halved 48 months after the onset")
    (is (< (Math/abs (- (Math/pow 0.5 (/ 117 48.0)) (d "A" 217))) 1e-12) "the onset at 200 not known until 218")
    (is (< (Math/abs (- (Math/pow 0.5 (/ 18 48.0)) (d "A" 218))) 1e-12) "then the latest known")
    (is (= 0.0 (d "B" 300)) "never")))

(deftest the-node's-gauges-take-each-catalogue's-lag
  (let [cats {"coup" {:onsets {"A" (sorted-set 100)} :known-lag 3} "food" {:onsets {"A" (sorted-set 100)} :known-lag 18}}
        sp {:scales [{:name :year :per 12 :horizon 12}] :levels [[:country ["A" "B"]] [:world ["world"]]]
            :parent {"A" "world" "B" "world"} :start 0 :end 23
            :gauges (fn [_ _ _] [0.0]) :gauge-width {:year 1}}
        out (wr/with-aftermath-gauges {"coup" sp "food" sp} ["food"] cats)]
    (is (= 5 (get-in out ["food" :gauge-width :year])))
    (is (= sp (out "coup")))
    (is (= {"coup" 1} (wr/with-aftermath-gauges {"coup" 1} nil cats)))))

(deftest theory-half-life-choice
  ;; --theory-half-life kind:years,... (bnm-7yg.6)
  (is (= {} (wr/theory-half-life-choice {})))
  (is (= {"sovereign_default" 10.0} (wr/theory-half-life-choice {:theory-half-life "sovereign_default:10" :kind-theory "sovereign_default,coup"})))
  (is (= ["bnm.world-run: --theory-half-life names a kind without a theory in --kind-theory: coup" {}]
         (refusal wr/theory-half-life-choice {:theory-half-life "coup:10" :kind-theory "sovereign_default"})))
  (is (= ["bnm.world-run: --theory-half-life takes kind:years with years positive, not coup:x" {}]
         (refusal wr/theory-half-life-choice {:theory-half-life "coup:x" :kind-theory "coup"}))))

(deftest theory-half-life-level-choice
  ;; --theory-half-life-level kind,... (bnm-7yg.6): the kinds whose
  ;; half-life fit takes its level from the full history
  (is (= #{} (wr/theory-half-life-level-choice {})))
  (is (= #{"sovereign_default"} (wr/theory-half-life-level-choice {:theory-half-life-level "sovereign_default" :theory-half-life "sovereign_default:10" :kind-theory "sovereign_default"})))
  (is (= ["bnm.world-run: --theory-half-life-level names a kind without --theory-half-life: coup" {}]
         (refusal wr/theory-half-life-level-choice {:theory-half-life-level "coup" :theory-half-life "sovereign_default:10" :kind-theory "sovereign_default,coup"}))))

(deftest the-point-in-time-switches-are-withdrawn
  ;; bnm-7yg.8.3.6: every input is read as published; the switches that
  ;; chose otherwise are refused, naming the commit that last had them
  (doseq [k wr/always-on]
    (is (thrown-with-msg? Exception #"is withdrawn: every input is read as published"
                          (wr/withdrawn-check {k "true"}))
        (name k)))
  (is (nil? (wr/withdrawn-check {:backcast "exclude"}))))

(def ^:private removed
  "The options each streamlining round removed (docs/CALIBRATION.md,
  \"Streamlining the model\")."
  [;; round 1
   :world-gauges :world-once :world-extra :world-gate :seed :strength
   :graph :placebo :ews :states
   :regime :regime-clim
   :year-decay :year-decay-clock :year-decay-core :year-decay-form :year-decay-net :year-events
   ;; round 2
   :food-outcomes :growth-outcomes :fiscal-outcomes :next-quarter :horizon-priors :fresh-frailty
   :fresh-inputs :catalogue-through :write-reference
   ;; round 3
   :banking-coverage :banking-gauges :wide-credit :long-baseline :splice-credit
   :credit-denominator :theory-contagion :bloc-theory :clim-prior :leading-food2 :global-gauges
   :raw-prior :global-raw-prior :global-shapes :theory-signs :theory-decay-precision :theory-decay-level])

(deftest the-streamlined-options-are-withdrawn
  (is (= (set removed) (set wr/streamlined)))
  (doseq [k removed
          v ["true" "false" "x"]]
    (let [opts (wr/options ["--out" "x" "--without-relations" "true" (str "--" (name k)) v])]
      (is (thrown-with-msg? Exception (re-pattern (str "--" (name k) " is withdrawn")) (wr/withdrawn-check opts))
          (name k))))
  (testing "the base's own command passes"
    (is (nil? (wr/withdrawn-check (wr/options ["--out" "x" "--without-relations" "true" "--kinds" "coup" "--smoke" "true"
                                                "--end" "24300" "--trace-groups" "f" "--year-delay" "1" "--lead-delay" "2"
                                                "--leading" "true" "--backcast" "exclude"]))))))

(deftest backcast-choice
  (is (= :allow (wr/backcast-choice (wr/options []))))
  (is (= :exclude (wr/backcast-choice (wr/options ["--backcast" "exclude"]))))
  (is (thrown-with-msg? Exception #"allow or exclude" (wr/backcast-choice (wr/options ["--backcast" "x"])))))

(deftest backcast-exclude-reaches-the-series-readers
  (if-let [missing (seq (remove #(.exists (java.io.File. ^String %)) ["data/slow/variables.tsv"]))]
    (println "skipped: no" (first missing))
    (do
      (is (= {} (wr/series-opts (wr/options []))))
      (is (= (* 12 2016) (get (:backcast-before (wr/series-opts (wr/options ["--backcast" "exclude"])))
                              "regime/electoral_democracy"))))))

(deftest edition-floors-on-the-wdi-catalogues
  (let [cs (wr/with-edition-floors {"growth_collapse" {:known-lag 18} "coup" {:known-lag 3}})]
    (is (map? (get-in cs ["growth_collapse" :known-floor])))
    (is (nil? (get-in cs ["coup" :known-floor])))
    (is (not (contains? cs "currency_crisis")) "absent kinds stay absent")))

(deftest at-risk-published-marks-every-catalogue
  (let [cats {"a" {:onsets {}} "b" {:onsets {} :grid [12 0]}}]
    (is (= cats (wr/with-at-risk-published cats false)) "off: the catalogues as they were")
    (is (every? :at-risk-published (vals (wr/with-at-risk-published cats true))))))

(deftest at-risk-published-reaches-the-banking-build
  ;; banking builds its own catalogue (bnm.lattice-banking/build), outside
  ;; run-catalogues: t190-pub's banking ignored the flag
  (is (true? (:at-risk-published (wr/spec-opts {:at-risk-published "true"}))))
  (is (false? (:at-risk-published (wr/spec-opts {})))))

(deftest t191-at-risk-train-published
  (is (nil? (wr/at-risk-train-published-choice {})) "absent: every kind trains as it is scored")
  (is (= #{"inflation_crisis" "fiscal_consolidation"}
         (wr/at-risk-train-published-choice {:at-risk-published "true" :at-risk-train-published "inflation_crisis,fiscal_consolidation"})))
  (is (= ["bnm.world-run: --at-risk-train-published needs --at-risk-published true" {}]
         (refusal wr/at-risk-train-published-choice {:at-risk-train-published "inflation_crisis"})))
  (is (= ["bnm.world-run: --at-risk-train-published: no kind inflation" {}]
         (refusal wr/at-risk-train-published-choice {:at-risk-published "true" :at-risk-train-published "inflation"})))
  (testing "kinds off the list learn the final at-risk set"
    (let [cats {"a" {:onsets {}} "b" {:onsets {}}}
          marked (wr/with-at-risk-published cats true #{"a"})]
      (is (every? :at-risk-published (vals marked)))
      (is (nil? (:at-risk-train-final (marked "a"))))
      (is (true? (:at-risk-train-final (marked "b"))))
      (is (= (wr/with-at-risk-published cats true) (wr/with-at-risk-published cats true nil)))))
  (testing "banking, built apart, gets it too"
    (is (true? (:at-risk-train-final (wr/spec-opts {:at-risk-published "true" :at-risk-train-published "inflation_crisis"}))))
    (is (false? (:at-risk-train-final (wr/spec-opts {:at-risk-published "true" :at-risk-train-published "banking_crisis"}))))
    (is (false? (:at-risk-train-final (wr/spec-opts {:at-risk-published "true"}))))))

(deftest t192-market-rerank
  (is (false? (wr/market-rerank-choice {} ["market_crash"])))
  (is (true? (wr/market-rerank-choice {:market-rerank "true"} ["coup" "market_crash"])))
  (is (= ["bnm.world-run: --market-rerank true re-ranks market_crash, which is not run" {}]
         (refusal #(wr/market-rerank-choice % ["coup"]) {:market-rerank "true"}))))

;; bnm-suj restored for t193 (docs/CALIBRATION.md, step 3)
(deftest banking-spans-reach-the-run's-catalogue
  ;; with the flag, Ireland's 2012 (ESRB: 2008-09 to 2013-12) is busy
  (when (.exists (java.io.File. "data/derived/banking-spans.tsv"))
    (let [irl12 (+ (* 12 2012) 5)
          busy (fn [opts] (contains? (get-in (wr/run-catalogues opts) ["banking_crisis" :busy "IRL"]) irl12))]
      (is (false? (busy {})))
      (is (true? (busy {:banking-spans "true"}))))))

(deftest banking-spans-reach-the-spec-options
  ;; t127: banking's lattice builds its own catalogue, so the flag must reach build-specs
  (is (true? (:banking-spans (wr/spec-opts {:banking-spans "true"}))))
  (is (not (:banking-spans (wr/spec-opts {})))))

(deftest the-political-through-rule
  (is (nil? (wr/political-through-choice {})) "t192's, by default")
  (is (= :last-covered (wr/political-through-choice {:political-through "last-covered"})))
  (is (thrown? Exception (wr/political-through-choice {:political-through "after"}))))
