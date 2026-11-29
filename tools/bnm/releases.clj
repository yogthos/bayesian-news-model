(ns bnm.releases
  "When each annual source was published (bnm-56c.23): the release table in
  resources/bnm/releases.tsv (source, release, published YYYY-MM, last data
  year, columns first published in it), which scripts/slow-normalize.py
  reads for PWT too. A source read at a fixed offset (Maddison and NMC at
  the data year less one) ran up to five years ahead of its releases; read
  through `read-year` it is read no later than published. Before a
  source's first tabulated release the fixed offset stands."
  (:require [bnm.time :as tm]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(defn- month-of [s] (tm/month-index s))

(defn read-releases
  "{source [{:release :published (month) :last-year :last-month (month,
  for a monthly source; nil otherwise) :adds #{columns} :held}]}, oldest
  first. :held false (the table's held column n): listed but not on disk,
  so `published` and `first-release` pass it by (bnm-7yg.8.3.6: NMC 7.0's
  2022 was read from a file ending in 2016)."
  ([] (read-releases (io/resource "bnm/releases.tsv")))
  ([src]
   (with-open [r (io/reader src)]
     (let [[header & rows] (line-seq r)
           ks (map keyword (str/split header #"\t"))]
       (->> rows
            (map #(zipmap ks (str/split % #"\t" -1)))
            (map (fn [{:keys [source release published last_year adds last_month held]}]
                   {:source source :release release :published (month-of published)
                    :held (not= "n" (str/trim (or held "")))
                    :last-year (when-not (str/blank? last_year) (parse-long last_year))
                    :last-month (when-not (str/blank? last_month) (month-of last_month))
                    :adds (set (remove str/blank? (str/split (or adds "") #",")))}))
            (group-by :source)
            (into {} (map (fn [[s rs]] [s (vec (sort-by :published rs))]))))))))

(defn published
  "The latest data year `source` had published by month `t`, nil before
  its first tabulated release."
  [rels source t]
  (some->> (get rels source) (remove #(false? (:held %))) (filter #(<= (:published %) t)) (keep :last-year) seq (reduce max)))

(defn first-release
  "The month the first tabulated release of `source` holding data year `y`
  came out, nil when none does."
  [rels source y]
  (some #(when (and (:last-year %) (>= (long (:last-year %)) (long y)) (not (false? (:held %)))) (:published %)) (get rels source)))

(defn introduced
  "The month the release that first published `column` of `source` came
  out, nil when the table names none."
  [rels source column]
  (some #(when (contains? (:adds %) column) (:published %)) (get rels source)))

(defn read-year
  "The data year to read `source` at, at month `t`, where the fixed offset
  would read `y`: no later than the latest published."
  [rels source t y]
  (if-let [p (published rels source t)] (min y p) (when-not (::strict rels) y)))

(defn strict
  "`rels` read strictly (PIT 5, bnm-7yg.8.3.5, audit 13): before a source's
  first tabulated release `read-year` gives nil, nothing published, not the
  fixed offset's year."
  [rels]
  (assoc rels ::strict true))
