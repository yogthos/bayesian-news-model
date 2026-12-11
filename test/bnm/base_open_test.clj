(ns bnm.base-open-test
  (:require [bnm.base :as base]
            [bnm.world :as w]
            [bnm.world-run :as wr]
            [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]))

(def eight #{"conflict_onset" "war_onset" "coup" "protest_surge" "violence_surge"
             "currency_crisis" "inflation_crisis" "growth_collapse"})

(deftest the-open-command-is-the-agreed-diff
  (let [o (wr/options (base/open-command "world" 24311))
        t (wr/options (base/command "world" 24311))]
    (is (= eight (set (str/split (:kinds o) #","))) "the eight open kinds")
    (is (= base/open-kinds eight))
    (is (= "r10-open" (:known o)))
    (testing "deferred labels on, learned at resolution and labelled when known (Gate 1), the rest of --set as t192's"
      (is (= (assoc (edn/read-string (:set t)) :deferred-labels true :learn-at-resolution true :label-when-known true)
             (edn/read-string (:set o)))))
    (testing "dropped: held kinds', theory and leading options"
      (doseq [k [:leading :leading-priors :lead-std :frailty-gauges :dated-credit :theory-offset :theory-world
                 :theory-outside-panel :recession-hold :kind-theory :shapes :impute :theory-decay :global-theory
                 :global-driver-precision :direction-gauges :direction-at :market-rerank :theory-half-life
                 :theory-half-life-level :sovereign-catalogue]]
        (is (not (contains? o k)) (name k))))
    (testing "kept as t192's"
      (doseq [k [:without-relations :end :gauge-std :at-risk :aftermath-gauges :recalibrate-intercept :at-risk-published]]
        (is (= (get t k) (get o k)) (name k))))
    (is (= "inflation_crisis" (:at-risk-train-published o)))
    (is (= (dissoc (edn/read-string (:kind-set t)) "banking_crisis") (edn/read-string (:kind-set o))))
    (testing "every kind an option names is an open kind"
      (doseq [k [:aftermath-gauges :recalibrate-intercept :at-risk-train-published]]
        (is (every? eight (str/split (get o k) #",")) (name k))))))

(deftest t192-is-unchanged-and-the-default
  (is (= :t192 w/*base*))
  (is (= (base/command "world" 24311) (#'w/command-of :t192)))
  (is (= (sort (keys bnm.kinds/tiers)) (w/all-kinds)))
  (binding [w/*base* :open]
    (is (= (sort (disj eight "growth_collapse")) (w/all-kinds)) "growth_collapse held from the stepped slice")
    (is (= "r10-open" (:known (w/base-opts))))))

(deftest the-open-inputs-are-the-overlay's
  (let [manifest "path\thow\tsha256\twhy\na.tsv\tlink\tab\tx\nb.tsv\tabsent\t-\ty\nc.tsv\tfilter\tcd\tz\n"]
    (is (= ["a.tsv" "c.tsv" "data/runs/r10-open/preds.tsv"] (base/open-inputs-of manifest))
        "and the known run's predictions, which every open world reads: a refit known run is another world")))

(deftest the-open-base-steps-only-its-kinds
  (binding [w/*base* :open]
    (is (thrown-with-msg? clojure.lang.ExceptionInfo #"not a kind of the open base"
                          (w/step-kind! "/nonexistent-root" 24047 "banking_crisis")))))

(deftest the-smoke-flags-unapproved-reads
  (is (= ["data/derived/fiscal-series.tsv"]
         ((requiring-resolve 'bnm.open-smoke/unapproved)
          ["data/slow/series.tsv" "./data/derived/fiscal-series.tsv" "data/runs/r10-open/preds.tsv" "resources/x.edn"]
          #{"data/slow/series.tsv"}))))

(deftest growth-collapse-is-catalogued-but-held
  ;; review, 9 December 2026: its 46.7k unresolved gap rows (9.66 GB step,
  ;; 10.86 GB forecast) do not fit the worker profile; held until a
  ;; publisher-backed permanent-gap rule is validated, never by expiry. Its
  ;; catalogue still feeds the other kinds' aftermath gauges, so the
  ;; command's catalogued kinds are unchanged
  (is (= #{"growth_collapse"} (set (keys base/open-held))))
  (is (re-find #"gap" (base/open-held "growth_collapse")))
  (is (contains? base/open-kinds "growth_collapse") "still catalogued")
  (binding [w/*base* :open]
    (is (not (some #{"growth_collapse"} (w/all-kinds))))
    (is (thrown-with-msg? clojure.lang.ExceptionInfo #"held"
                          (w/step-kind! "/nonexistent-root" 24047 "growth_collapse")))))

(deftest the-open-base-ends-political-coverage-at-its-last-month
  (is (= "last-covered" (:political-through (wr/options (base/open-command "world" 24311)))))
  (is (nil? (:political-through (wr/options (base/command "world" 24311)))) "t192's command is unchanged"))

(deftest the-open-base-learns-at-resolution-and-labels-when-known
  ;; review, 9 December 2026 (Gate 1): in the open command, so its fingerprint; t192's unchanged
  (let [set-of (fn [cmd] (read-string (:set (wr/options cmd))))]
    (is (true? (:learn-at-resolution (set-of (base/open-command "world" 24311)))))
    (is (true? (:label-when-known (set-of (base/open-command "world" 24311)))))
    (is (not (contains? (set-of (base/command "world" 24311)) :learn-at-resolution)))
    (is (not (contains? (set-of (base/command "world" 24311)) :label-when-known)))))

(deftest a-refit-known-run-is-another-world
  (let [dir (let [f (java.io.File/createTempFile "overlay" "")] (.delete f) (.mkdirs f) f)
        put! (fn [p text] (let [f (io/file dir p)] (io/make-parents f) (spit f text)))]
    (put! "OVERLAY.tsv" "path\thow\tsha256\twhy\ndata/slow/coverage.tsv\tbuild\tx\ty\n")
    (put! "data/slow/coverage.tsv" "coup\t2026-01\n")
    (put! "data/runs/r10-open/preds.tsv" "coup\tw\tm\t24000\tKEN\t0.1\tfalse\n")
    (binding [w/*base* :open base/*dir* (str dir)]
      (let [before (w/fingerprint)
            m {:t 24320 :fingerprint before}]
        (is (contains? (:inputs before) "data/runs/r10-open/preds.tsv"))
        (is (nil? (w/check-base! m (w/fingerprint))) "the same overlay and known run: a step goes ahead")
        (put! "data/runs/r10-open/preds.tsv" "coup\tw\tm\t24000\tKEN\t0.2\tfalse\n")
        (let [after (w/fingerprint)]
          (is (= ["data/runs/r10-open/preds.tsv"]
                 (vec (for [[p h] (:inputs after) :when (not= h (get-in before [:inputs p]))] p)))
              "only the known run's predictions changed")
          (is (thrown-with-msg? Exception #"migrate it, don't step it" (w/check-base! m after))
              "a step from the world built on the old known run is refused"))))))
