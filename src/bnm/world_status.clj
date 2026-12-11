(ns bnm.world-status
  "A world's status sidecar, root/status/<t>-<sha256>.edn, which
  bnm.world-store/commit! writes after the manifest and before CURRENT
  moves, for readers that may show a world's forecasts (newsroom):

    {:t :manifest :format 1
     :eligible  [{:kind :scale :year :level :country :status :grade}]
     :gate      {:file :sha256 :run :from :to :family :world {:manifest :sha256}}
     :freshness [{:source :edition :published :through} ...
                 {:source \"catalogue\" :kind :through} ...]
     :forward   {}}

  :eligible is the usability gate's decision (bnm.usability, usability-open.edn)
  for the kinds the world holds, and covers the year scale for countries
  only: no other scale or place is cleared by it. The gate names the world
  its run was finished from (bnm.world-step finish's world.edn), and clears
  only a world of the same fingerprint: the same code, toolchain, command
  and inputs, the known run's predictions among them. Monthly steps on one
  edition reuse a gate; a transition needs a new one. :freshness is read from
  the vintage manifest and catalogue coverage the world was built from, each
  checked against its fingerprint's hash. :forward is empty until scoring on
  outcomes after a forecast was made exists; it is never set by hand."
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [bnm.world-store :as ws]))

(def vintages-file "data/raw/vintages/MANIFEST.tsv")
(def coverage-file "data/slow/coverage.tsv")

(defn- month-str [t] (format "%04d-%02d" (quot t 12) (inc (mod t 12))))

(defn freshness
  "Each source's latest edition published by month `t`, as the vintage
  manifest text `vintages` lists them (an undated row skipped), with its
  last data year; then each kind's catalogue coverage from `coverage`."
  [t vintages coverage]
  (let [by (month-str t)
        rows (for [l (rest (str/split-lines vintages))
                   :let [[source edition published _ _ years] (str/split l #"\t")]
                   :when (and published (re-matches #"\d{4}-\d{2}" published) (<= (compare published by) 0))]
               {:source source :edition edition :published published
                :through (some->> years (re-find #"-(\d{4})$") second)})]
    (vec (concat (for [[_ rs] (sort-by key (group-by :source rows))]
                   (last (sort-by :published rs)))
                 (for [l (str/split-lines coverage) :when (not (str/blank? l))
                       :let [[k through] (str/split l #"\t")]]
                   {:source "catalogue" :kind k :through through})))))

(defn eligibility
  "The `gate`'s decision for each of `kinds` it reviewed, at the year scale
  for countries."
  [gate kinds]
  (vec (for [[k {:keys [grade status]}] (sort-by key (:kinds gate)) :when (contains? (set kinds) k)]
         {:kind k :scale :year :level :country :status status :grade grade})))

(defn status
  "The status of the world at manifest path `manifest`, month `t`, built
  from `fingerprint`, holding `kinds`, from the usability `gate` (read from
  `gate-ref` {:file :sha256}) and `files` {path {:text :sha256}}, the vintage
  manifest and coverage as read. Refuses a gate decided on a world of another
  fingerprint, or none named, and a file whose hash isn't the fingerprint's."
  [{:keys [t manifest fingerprint kinds gate gate-ref files]}]
  (let [evaluated (:world gate)]
    (when-not (and evaluated (= (:fingerprint evaluated) fingerprint))
      (throw (ex-info (str "bnm.world-status: the gate was decided on "
                           (if evaluated (str "the world " (:manifest evaluated)) "no named world")
                           ", whose fingerprint isn't this world's: its code, toolchain, command or inputs differ")
                      {:evaluated (:manifest evaluated)})))
    (doseq [p [vintages-file coverage-file]
            :let [want (get-in fingerprint [:inputs p]) have (get-in files [p :sha256])]]
      (when-not (and want (= want have))
        (throw (ex-info (str "bnm.world-status: " p " isn't the one the world was built from")
                        {:file p :fingerprint want :read have}))))
    {:t t :manifest manifest :format 1
     :eligible (eligibility gate kinds)
     :gate (merge (select-keys gate-ref [:file :sha256]) (select-keys gate [:run :from :to :family])
                  {:world (select-keys (:world gate) [:manifest :sha256])})
     :freshness (freshness t (get-in files [vintages-file :text]) (get-in files [coverage-file :text]))
     :forward {}}))

(defn- read-file [dir p]
  (let [f (io/file dir p)]
    {:text (slurp f) :sha256 (ws/sha256 f)}))

(defn writer
  "A :status function for bnm.world-store/commit!: the status of the world
  being committed, from the gate at `gate-path` and the inputs under `dir`
  (the directory the world is stepped in)."
  [gate-path dir]
  (let [gate (read-string (slurp gate-path))
        ref {:file (str gate-path) :sha256 (ws/sha256 (io/file gate-path))}]
    (fn [path m]
      (status {:t (:t m) :manifest path :fingerprint (:fingerprint m) :kinds (set (keys (:kinds m)))
               :gate gate :gate-ref ref
               :files {vintages-file (read-file dir vintages-file) coverage-file (read-file dir coverage-file)}}))))
