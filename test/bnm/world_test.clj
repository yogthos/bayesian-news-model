(ns bnm.world-test
  "A world is committed only when every kind stepped from the same world,
  to the same month, built from the same code, toolchain, inputs and
  command; a migration replaces it only whole, saying what it replaced and
  why; and its forecasts are read from the committed state alone."
  (:require [bnm.world :as w]
            [bnm.world-store :as ws]
            [clojure.java.io :as io]
            [clojure.test :refer [deftest is]]))

(def ^:private kinds ["coup" "war_onset"])

(def ^:private fp {:code "abc" :deps {'a/b "1"} :jolt "jolt v0.8.34" :dirty false
                   :inputs {"data/slow/series.tsv" "11"} :command ["--out" "x"]})

(defn- fresh-root []
  (let [f (java.io.File/createTempFile "world" "")] (.delete f) (.mkdirs f) (str f)))

(defn- state [kind t] {:t t :st {:kind kind} :forecasts [{:scale :year :place "FRA" :origin (dec t) :p 0.1 :y nil}]})

(defn- stage! [root t kind fingerprint]
  (let [e (ws/put-kind! root kind (state kind t))]
    (w/write-note! root {:t t :kind kind :base (ws/current-path root) :entry e :fingerprint fingerprint})))

(defn- world! [root t]
  (doseq [k kinds] (stage! root t k fp))
  (w/commit! root t kinds))

(deftest a-world-of-one-build-is-committed-with-its-fingerprint
  (let [root (fresh-root)]
    (world! root 5)
    (is (= 5 (:t (ws/current root))))
    (is (= fp (:fingerprint (ws/current root))) "the manifest records what the world was built from")))

(deftest kinds-built-from-different-builds-are-not-committed
  (doseq [[what other] {"code" (assoc fp :code "def")
                        "an input" (assoc-in fp [:inputs "data/slow/series.tsv"] "22")
                        "the toolchain" (assoc fp :jolt "jolt v0.8.35")
                        "the command" (assoc fp :command ["--out" "y"])}]
    (let [root (fresh-root)]
      (world! root 4)
      (stage! root 5 "coup" fp)
      (stage! root 5 "war_onset" other)
      (is (thrown? Exception (w/commit! root 5 kinds)) (str "a kind built from other " what))
      (is (= 4 (:t (ws/current root))) "and the last world stays current"))))

(deftest a-note-must-be-the-kind-its-file-names
  (let [root (fresh-root)]
    (doseq [k kinds] (stage! root 5 k fp))
    (spit (io/file root "staging" "5" "coup.edn")
          (pr-str (assoc (read-string (slurp (io/file root "staging" "5" "coup.edn"))) :kind "war_onset")))
    (is (thrown? Exception (w/commit! root 5 kinds)))
    (is (nil? (ws/current root)))))

(deftest every-kind-must-have-stepped
  (let [root (fresh-root)]
    (stage! root 5 "coup" fp)
    (is (thrown? Exception (w/commit! root 5 kinds)))))

(deftest a-step-from-a-world-built-otherwise-is-refused
  (let [root (fresh-root)]
    (world! root 4)
    (is (nil? (w/check-base! (ws/current root) fp)) "the same build steps on")
    (is (thrown? Exception (w/check-base! (ws/current root) (assoc fp :code "def"))))
    (is (thrown? Exception (w/check-base! (ws/current root) (assoc-in fp [:inputs "data/slow/series.tsv"] "22"))))
    (is (nil? (w/check-base! nil fp)) "a first world has no base")
    (is (= 4 (:t (ws/current root))) "nothing changed")))

(defn- stage-migration! [root kind fingerprint migrates]
  (let [m (ws/current root)
        e (ws/put-kind! root kind (assoc (state kind (:t m)) :replayed true))]
    (w/write-note! root (str "migrate-" (:t m)) {:t (:t m) :kind kind :migrates migrates :entry e :fingerprint fingerprint})))

(deftest a-migration-replaces-the-world-whole-and-says-what-it-replaced
  (let [root (fresh-root)
        new (assoc fp :code "def")]
    (world! root 5)
    (let [old (ws/current-path root)]
      (doseq [k kinds] (stage-migration! root k new old))
      (w/commit-migration! root "deps bumped to augur v0.31" kinds)
      (let [m (ws/current root)]
        (is (= 5 (:t m)) "at the month it replaced")
        (is (= new (:fingerprint m)))
        (is (= old (:migrated-from m)))
        (is (= "deps bumped to augur v0.31" (:reason m)))
        (is (:replayed (ws/read-kind root m "coup")))
        (is (nil? (w/check-base! m new)) "and the new build steps on from it")))))

(deftest a-migration-that-does-not-check-out-leaves-the-world-as-it-was
  (doseq [[what setup reason]
          [["no reason" (fn [root old] (doseq [k kinds] (stage-migration! root k (assoc fp :code "def") old))) " "]
           ["a kind missing" (fn [root old] (stage-migration! root "coup" (assoc fp :code "def") old)) "r"]
           ["two builds" (fn [root old] (stage-migration! root "coup" (assoc fp :code "def") old)
                           (stage-migration! root "war_onset" (assoc fp :code "fed") old)) "r"]
           ["replayed for another world" (fn [root _] (doseq [k kinds] (stage-migration! root k (assoc fp :code "def") "manifests/other.edn"))) "r"]]]
    (let [root (fresh-root)]
      (world! root 5)
      (let [old (ws/current-path root)]
        (setup root old)
        (is (thrown? Exception (w/commit-migration! root reason kinds)) what)
        (is (= old (ws/current-path root)) (str what ": the world stays"))))))

(deftest forecasts-are-each-scale's-latest-origin
  (let [rows [{:scale :year :place "FRA" :origin 11 :p 0.1}
              {:scale :half-decade :place "FRA" :origin 59 :p 0.2}
              {:scale :year :place "FRA" :origin 23 :p 0.3}
              {:scale :year :place "DEU" :origin 23 :p 0.4}
              {:scale :half-decade :place "DEU" :origin 59 :p 0.5}]]
    (is (= [(rows 1) (rows 2) (rows 3) (rows 4)] (w/latest rows)))))

(deftest forecasts-derive-from-the-committed-state-alone
  (let [root (fresh-root)]
    (world! root 5)
    (is (= [{:scale :year :place "FRA" :origin 4 :p 0.1 :y nil}] (w/forecast-from-state root "coup")))
    (is (= "year\tFRA\t4\t0.1\t\n" (w/forecast-line (first (w/forecast-from-state root "coup")))))))

(defn- stage-with-sidecar! [root t kind rows]
  (let [e (assoc (ws/put-kind! root kind (assoc (state kind t) :forecasts rows))
                 :forecast (ws/put-forecast! root kind rows))]
    (w/write-note! root {:t t :kind kind :base (ws/current-path root) :entry e :fingerprint fp})))

(def ^:private rows-at #(vector {:scale :year :place "FRA" :origin (dec %) :p 0.1 :y nil}
                                {:scale :year :place "DEU" :origin (dec %) :p 0.2 :y nil}))

(deftest forecasts-come-from-the-sidecar-committed-with-the-state
  (let [root (fresh-root)]
    (doseq [k kinds] (stage-with-sidecar! root 5 k (rows-at 5)))
    (w/commit! root 5 kinds)
    (is (= (rows-at 5) (w/forecast root "coup")))
    (is (= (w/forecast root "coup") (w/forecast-from-state root "coup"))
        "the sidecar holds what the state's own rows give")))

(deftest a-world-without-its-sidecar-gives-no-forecast
  (let [root (fresh-root)]
    (world! root 5)
    (is (thrown? Exception (w/forecast root "coup")) "never recomputed in its place")))

(deftest a-corrupt-sidecar-is-refused
  (let [root (fresh-root)]
    (doseq [k kinds] (stage-with-sidecar! root 5 k (rows-at 5)))
    (w/commit! root 5 kinds)
    (let [f (io/file root (get-in (ws/current root) [:kinds "coup" :forecast :file]))]
      (spit f (str (slurp f) " "))
      (is (thrown? Exception (w/forecast root "coup"))))))

(deftest forecasts-change-only-at-the-barrier
  (let [root (fresh-root)]
    (doseq [k kinds] (stage-with-sidecar! root 5 k (rows-at 5)))
    (w/commit! root 5 kinds)
    (stage-with-sidecar! root 6 "coup" (rows-at 6))   ; the next step, one kind in, not committed
    (is (= (rows-at 5) (w/forecast root "coup")) "until every kind steps and the world commits")
    (stage-with-sidecar! root 6 "war_onset" (rows-at 6))
    (w/commit! root 6 kinds)
    (is (= (rows-at 6) (w/forecast root "coup")))))

(deftest a-migration-commits-its-sidecars
  (let [root (fresh-root)]
    (doseq [k kinds] (stage-with-sidecar! root 5 k (rows-at 5)))
    (w/commit! root 5 kinds)
    (let [old (ws/current-path root)
          replayed [{:scale :year :place "FRA" :origin 4 :p 0.3 :y nil}]]
      (doseq [k kinds]
        (let [e (assoc (ws/put-kind! root k (assoc (state k 5) :forecasts replayed))
                       :forecast (ws/put-forecast! root k replayed))]
          (w/write-note! root "migrate-5" {:t 5 :kind k :migrates old :entry e :fingerprint (assoc fp :code "def")})))
      (w/commit-migration! root "replayed" kinds)
      (is (= replayed (w/forecast root "coup"))))))

(deftest the-pending-report-is-per-kind-from-the-committed-world
  (let [root (fresh-root) t 24300
        pend {[:year :country] [{:origin 24200 :desc {:units ["FRA"]}}
                                {:origin 24250 :desc {:units ["FRA"]}}
                                {:origin 24100 :known-at 24310 :y false}]}]
    (doseq [k kinds]
      (let [e (ws/put-kind! root k (cond-> (state k t) (= k "coup") (assoc-in [:st :pending] pend)))]
        (w/write-note! root {:t t :kind k :base nil :entry e :fingerprint fp})))
    (w/commit! root t kinds)
    (let [r (w/pending root)]
      (is (= {:rows 3 :unresolved 2 :oldest-age 100} (select-keys (r "coup") [:rows :unresolved :oldest-age])))
      (is (pos? (:bytes (r "coup"))) "the kind's state size, to watch the worker envelope")
      (is (= {:rows 0 :unresolved 0 :oldest-age nil} (select-keys (r "war_onset") [:rows :unresolved :oldest-age]))))))

(deftest a-deferred-world-recalibrates-from-its-outcome-log
  ;; deferred labels: issued rows carry no label, so the inflation
  ;; intercept is fitted on the state's outcome log; the rows given out stay
  ;; as issued (no label, no known-at), and from-state equals the sidecar
  (let [root (fresh-root) t (+ (* 12 2023) 11) k "inflation_crisis"
        places (for [i (range 40)] (str "P" (char (+ 65 (quot i 26))) (char (+ 65 (mod i 26)))))
        fs (vec (for [yr (range 1990 2023) pl places] {:scale :year :place pl :origin (+ (* 12 yr) 11) :p 0.02 :y nil}))
        log (vec (for [{:keys [place origin]} fs :when (< origin (- t 48))]
                   {:scale :year :place place :origin origin :y (= "PAA" place) :y-learn (= "PAA" place)
                    :known-at (+ origin 30) :resolved-at (+ origin 30)}))
        st {:t t :st {:outcomes {[:year :country] log}} :forecasts fs}
        e (ws/put-kind! root k st)]
    (w/write-note! root {:t t :kind k :base nil :entry (assoc e :forecast (ws/put-forecast! root k (w/latest (#'w/post-steps (w/base-opts) k fs log)))) :fingerprint fp})
    (w/commit! root t [k])
    (let [rows (w/forecast-from-state root k)]
      (is (= rows (w/forecast root k)) "the sidecar is what the state gives")
      (is (every? #(and (nil? (:y %)) (not (contains? % :known-at))) rows) "as issued")
      (is (every? #(< 0.02 (:p %)) rows) "moved by what the log resolved (1 in 40 against 2%)"))))

(deftest a-world's-edition-names-its-inputs
  (let [a (w/edition {"data/a.csv" "11" "data/b.csv" "22"})]
    (is (re-matches #"[0-9a-f]{64}" a))
    (is (= a (w/edition (into (sorted-map) {"data/b.csv" "22" "data/a.csv" "11"}))) "order doesn't matter")
    (is (not= a (w/edition {"data/a.csv" "11" "data/b.csv" "23"})) "a new edition of any input is a new edition")))

;; transition! (docs/ROUND3.md item 8): a new edition of the inputs moves
;; the live world on without a replay, keeping its state

(def ^:private fp-e1 (assoc-in fp [:inputs "data/slow/series.tsv"] "22"))

(defn- stage-transition! [root t kind fingerprint transitions]
  (let [e (ws/put-kind! root kind (assoc (state kind t) :edition 2))]
    (w/write-note! root (str "transition-" t) {:t t :kind kind :transitions transitions :entry e :fingerprint fingerprint})))

(deftest a-transition-may-change-the-inputs-alone
  (let [root (fresh-root)]
    (world! root 5)
    (let [m (ws/current root)]
      (is (= [{:path "data/slow/series.tsv" :from "11" :to "22"}] (w/check-transition! m fp-e1)))
      (is (= [{:path "data/new.tsv" :from nil :to "33"}] (w/check-transition! m (assoc-in fp [:inputs "data/new.tsv"] "33")))
          "an added input")
      (doseq [[what other] {"code" (assoc fp-e1 :code "def") "the toolchain" (assoc fp-e1 :jolt "jolt v0.8.35")
                            "the command" (assoc fp-e1 :command ["--out" "y"]) "the base" (assoc fp-e1 :base :open)}]
        (is (thrown? Exception (w/check-transition! m other)) (str "other " what " is a migration")))
      (is (thrown? Exception (w/check-transition! m fp)) "no new input: step, don't transition")
      (is (thrown? Exception (w/check-transition! nil fp-e1)) "a transition needs a live world"))))

(deftest a-transition-commits-whole-and-says-what-changed
  (let [root (fresh-root)]
    (world! root 5)
    (let [old (ws/current-path root)]
      (doseq [k kinds] (stage-transition! root 6 k fp-e1 old))
      (w/commit-transition! root 6 "series.tsv: FRED release 2026-11" kinds)
      (let [m (ws/current root)]
        (is (= 6 (:t m)) "one month on: probabilities change only at a new origin")
        (is (= fp-e1 (:fingerprint m)))
        (is (= old (:transitioned-from m)))
        (is (= [{:path "data/slow/series.tsv" :from "11" :to "22"}] (:input-changes m)))
        (is (= "series.tsv: FRED release 2026-11" (:reason m)))
        (is (= 2 (:edition (ws/read-kind root m "coup"))))
        (is (nil? (w/check-base! m fp-e1)) "and the new edition steps on from it")))))

(deftest a-transition-that-does-not-check-out-leaves-the-world-as-it-was
  (doseq [[what setup t reason]
          [["no reason" (fn [root old] (doseq [k kinds] (stage-transition! root 6 k fp-e1 old))) 6 " "]
           ["a kind missing" (fn [root old] (stage-transition! root 6 "coup" fp-e1 old)) 6 "r"]
           ["two editions" (fn [root old] (stage-transition! root 6 "coup" fp-e1 old)
                             (stage-transition! root 6 "war_onset" (assoc-in fp [:inputs "data/slow/series.tsv"] "33") old)) 6 "r"]
           ["other code" (fn [root old] (doseq [k kinds] (stage-transition! root 6 k (assoc fp-e1 :code "def") old))) 6 "r"]
           ["from another world" (fn [root _] (doseq [k kinds] (stage-transition! root 6 k fp-e1 "manifests/other.edn"))) 6 "r"]
           ["no month closed" (fn [root old] (doseq [k kinds] (stage-transition! root 5 k fp-e1 old))) 5 "r"]]]
    (let [root (fresh-root)]
      (world! root 5)
      (let [old (ws/current-path root)]
        (setup root old)
        (is (thrown? Exception (w/commit-transition! root t reason kinds)) what)
        (is (= old (ws/current-path root)) (str what ": the world stays as it was"))))))

(deftest a-commit-passes-its-status-to-the-store
  (let [root (fresh-root)]
    (doseq [k kinds] (stage! root 5 k fp))
    (w/commit! root 5 kinds {:status (fn [path m] {:t (:t m) :manifest path :fingerprint (:fingerprint m)})})
    (let [s (read-string (slurp (io/file root (ws/status-path root (ws/current-path root)))))]
      (is (= {:t 5 :manifest (ws/current-path root) :fingerprint fp} s)))))
