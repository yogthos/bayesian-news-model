(ns bnm.world-status-test
  "A world's status sidecar (bnm.world-status): which kinds the usability
  gate clears, at which scale and level only; how fresh its inputs are, from
  the editions its fingerprint names; and forward scoring, empty until it
  is computed from outcomes. Written before CURRENT moves, kept by prune!."
  (:require [bnm.world-status :as wst]
            [bnm.world-store :as ws]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]))

(defn- fresh-root []
  (let [f (java.io.File/createTempFile "status" "")]
    (.delete f) (.mkdirs f) (str f)))

(def ^:private vintages
  (str "source\tversion\tpublished\tpath\tcountries\tyears\tfiles\tnotes\n"
       "pwt\t10.0\t2021-01\tpwt/10.0\t183\t1950-2019\tx\tn\n"
       "pwt\t10.01\t2023-01\tpwt/10.01\t183\t1950-2019\tx\tn\n"
       "vdem\tv11\t2021-03\tvdem/v11\t202\t1789-2020\tx\tn\n"
       "vdem\tv11.1\t2021-04\tvdem/v11.1\t202\t1789-2020\tx\tn\n"
       "vdem\tv9 (inferred)\t~2019\tvdem/v9\t202\t1789-2018\tx\tn\n"))

(def ^:private coverage "conflict_onset\t2025-12\ncoup\t2026-01\n")

(defn- month [y m] (+ (* 12 y) (dec m)))

(deftest freshness-is-the-latest-edition-published-by-the-worlds-month
  (testing "the edition each source had out by the month, and its last data year"
    (is (= [{:source "pwt" :edition "10.0" :published "2021-01" :through "2019"}
            {:source "vdem" :edition "v11" :published "2021-03" :through "2020"}]
           (wst/freshness (month 2021 3) vintages ""))
        "v11.1 (April) and pwt 10.01 (2023) were not out in March 2021; an undated row is skipped"))
  (testing "a catalogue's coverage, per kind"
    (is (= [{:source "pwt" :edition "10.01" :published "2023-01" :through "2019"}
            {:source "vdem" :edition "v11.1" :published "2021-04" :through "2020"}
            {:source "catalogue" :kind "conflict_onset" :through "2025-12"}
            {:source "catalogue" :kind "coup" :through "2026-01"}]
           (wst/freshness (month 2026 11) vintages coverage)))))

(def ^:private fp
  {:base :open :code "adf23fa" :jolt "jolt v0.8.34" :command ["--out" "world"]
   :inputs {"data/raw/vintages/MANIFEST.tsv" "aa" "data/slow/coverage.tsv" "bb"
            "data/runs/r10-open/preds.tsv" "ee" "data/derived/econ-events.csv" "ff"}})

(def ^:private gate
  {:base :open :run "open-u24323" :from 2003 :to 2022 :family 13
   :world {:manifest "manifests/24323-u.edn" :sha256 "dd" :fingerprint fp}
   :kinds {"coup" {:grade "probabilities" :status :development-eligible}
           "currency_crisis" {:grade "ranking" :status :research}
           "war_onset" {:grade "probabilities" :status :development-eligible}}})

(deftest eligibility-is-scoped-to-the-country-year
  (is (= [{:kind "coup" :scale :year :level :country :status :development-eligible :grade "probabilities"}
          {:kind "currency_crisis" :scale :year :level :country :status :research :grade "ranking"}]
         (wst/eligibility gate #{"coup" "currency_crisis" "violence_surge"}))
      "only kinds the world holds, each at the year scale for countries; a kind the gate didn't review gets nothing"))

(deftest a-status-reads-only-the-inputs-its-world-was-built-from
  (let [args {:t (month 2026 11) :manifest "manifests/x.edn" :fingerprint fp :kinds #{"coup"}
              :gate gate :gate-ref {:file "g.edn" :sha256 "cc"}
              :files {"data/raw/vintages/MANIFEST.tsv" {:text vintages :sha256 "aa"}
                      "data/slow/coverage.tsv" {:text coverage :sha256 "bb"}}}
        s (wst/status args)]
    (is (= {:t (month 2026 11) :manifest "manifests/x.edn" :format 1
            :eligible [{:kind "coup" :scale :year :level :country :status :development-eligible :grade "probabilities"}]
            :gate {:file "g.edn" :sha256 "cc" :run "open-u24323" :from 2003 :to 2022 :family 13
                   :world {:manifest "manifests/24323-u.edn" :sha256 "dd"}}
            :forward {}}
           (dissoc s :freshness))
        "the gate's evaluated world is recorded; clearance rests on its fingerprint being this world's")
    (is (= 4 (count (:freshness s))))
    (testing "an input whose hash isn't the fingerprint's is refused"
      (is (thrown-with-msg? Exception #"MANIFEST.tsv"
                            (wst/status (assoc-in args [:files "data/raw/vintages/MANIFEST.tsv" :sha256] "zz")))))
    (testing "a gate decided on a world built otherwise clears nothing"
      (doseq [[what f] {"other code" #(assoc % :code "d866d79")
                        "another command" #(assoc % :command ["--out" "world" "--kinds" "coup"])
                        "a refit known run" #(assoc-in % [:inputs "data/runs/r10-open/preds.tsv"] "e2")
                        "another input edition" #(assoc-in % [:inputs "data/derived/econ-events.csv"] "f2")
                        "the t192 base" #(dissoc % :base)}]
        (is (thrown-with-msg? Exception #"fingerprint"
                              (wst/status (assoc args :fingerprint (f fp))))
            what)))
    (testing "a gate that names no evaluated world clears nothing"
      (is (thrown-with-msg? Exception #"fingerprint"
                            (wst/status (update args :gate dissoc :world)))))
    (testing "forward scoring can't be asserted"
      (is (= {} (:forward (wst/status (assoc args :forward {:scored-origins 9}))))))))

;; --- written beside the commit, kept by prune! ------------------------------

(defn- commit-world! [root t & [opts]]
  (ws/commit! root {:t t :code "abc"}
              {"coup" (assoc (ws/put-kind! root "coup" {:t t :st {:kind "coup"}})
                             :forecast (ws/put-forecast! root "coup" [{:scale :year :place "KEN" :origin t :p 0.1}]))}
              opts))

(defn- status-files [root]
  (sort (map #(.getName %) (or (.listFiles (io/file root "status")) []))))

(deftest a-commit-writes-its-status-before-current-moves
  (let [root (fresh-root)
        _ (commit-world! root 100)
        before (ws/current-path root)
        seen (atom nil)
        m (commit-world! root 101 {:status (fn [path m]
                                            (reset! seen [(ws/current-path root) (:t m)])
                                            {:t (:t m) :manifest path :forward {}})})
        [f] (status-files root)]
    (is (= [before 101] @seen) "CURRENT still names the last world while the status is written")
    (is (re-matches #"101-[0-9a-f]{64}\.edn" f))
    (is (= (subs f 4 68) (ws/sha256 (io/file root "status" f))) "named by its content")
    (is (= {:t 101 :manifest (ws/current-path root) :forward {}} (read-string (slurp (io/file root "status" f)))))
    (is (= (ws/status-path root (ws/current-path root)) (str "status/" f)))
    (is (= 101 (:t m)))))

(deftest a-status-that-fails-leaves-the-last-world-and-its-status
  (let [root (fresh-root)
        _ (commit-world! root 100 {:status (fn [path _] {:t 100 :manifest path})})
        before (ws/current-path root)]
    (is (thrown? Exception (commit-world! root 101 {:status (fn [_ _] (throw (ex-info "gate unreadable" {})))})))
    (is (= before (ws/current-path root)))
    (is (= 1 (count (status-files root))))
    (is (some? (ws/status-path root before)))))

(deftest prune-keeps-the-status-of-every-world-it-keeps-or-remembers
  (let [root (fresh-root)
        st {:status (fn [path m] {:t (:t m) :manifest path})}]
    (doseq [t [100 101 102]] (commit-world! root t st))
    ;; a commit that died after writing its status: no world names it
    (spit (io/file root "status" (str "103-" (apply str (repeat 64 "0")) ".edn")) (pr-str {:t 103 :manifest "manifests/103-gone.edn"}))
    (ws/prune! root)
    (is (= 3 (count (status-files root)))
        "CURRENT's, its parent's, and the pruned world's (forecast-history remembers it); the orphan goes")
    (is (not-any? #(str/starts-with? % "103-") (status-files root)))))
