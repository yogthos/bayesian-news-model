(ns bnm.open-overlay
  "The open refit's overlay data directory (OPEN-BASELINE, refit plumbing):
  every input of bnm.base/inputs, and the files read beside them, as one
  decision each:

    :link    the original, open as held
    :build   an open build under data/derived/open/
    :filter  the original with its restricted rows taken out
    :absent  blocked, unclear, pending or held: missing, so a read fails

  `build!` makes <dir>/data and writes <dir>/OVERLAY.tsv: path, decision,
  sha256 (none when absent) and why. The code is unchanged; the refit runs
  from <dir>."
  (:require [bnm.base :as base]
            [bnm.world-store :as ws]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(def ^:private open-dir "data/derived/open/")

(def ^:private builds
  {"data/slow/series.tsv" "series.tsv" "data/slow/variables.tsv" "variables.tsv"
   "data/slow/events.tsv" "events.tsv" "data/slow/coverage.tsv" "coverage.tsv"
   "data/derived/onset-history.tsv" "onset-history.tsv" "data/derived/political-long.csv" "political-long.csv"
   "data/derived/political-annual.csv" "political-annual.csv" "data/derived/political-states.csv" "political-states.csv"
   "data/derived/econ-events.csv" "econ-events.csv" "data/derived/econ-coverage.csv" "econ-coverage.csv"
   "data/derived/econ-gaps.csv" "econ-gaps.csv" "data/derived/global-monthly.tsv" "global-monthly.tsv"
   "data/fast/series.tsv" "fast-series.tsv" "data/derived/rer-annual.tsv" "rer-annual.tsv"})

(def extras
  "Files the code reads that bnm.base/inputs does not list."
  [{:path "data/derived/econ-gaps.csv"}
   {:path "data/ref/countryInfo.txt" :how :link :why "GeoNames country table, CC BY 4.0"}
   {:path "data/slow/event-mix.tsv" :how :link :why "GDELT 1.0 event counts (yes-attr); read by the known-run refit (bnm.onsets)"}])

(def ^:private linked-editions
  "Vintage editions whose licence is verified per edition (INPUT-LICENCES
  rows 41-42, 49-54; V-Dem v10, v11 and v11.1: CC BY-SA on their release
  pages as archived; v12-v15 state none, so they are absent)."
  #{"maddison/mpd2018" "maddison/mpd2020" "vdem/v10" "vdem/v11" "vdem/v11.1" "pwt/8.0" "pwt/8.1" "pwt/9.0" "pwt/9.1" "pwt/10.0" "pwt/10.01"})

(def emptied
  "Restricted tables the code reads unconditionally: held as their header
  only, so their gauges read nothing (no row of them reaches the overlay)."
  {"data/derived/fiscal.csv" "GMD fiscal (no redistribution)"
   "data/raw/slow/kaopen/kaopen.csv" "Chinn-Ito (all rights reserved)"
   "data/raw/slow/rr/onsets.csv" "Reinhart-Rogoff (no licence)"})

(def open-wdi-vintages
  "WDI codes of the first-published table that are open: World Bank
  national accounts. FP.CPI and FS.AST are IMF's; the SP.POP and SP.URB
  codes wait on UN DESA."
  #{"NY.GDP.PCAP.KD.ZG"})

(defn- edition-of [p] (second (re-find #"^data/raw/vintages/([^/]+/[^/]+)/tidy\.tsv$" p)))

(defn- decide [p]
  (let [ed (edition-of p)]
    (cond
      (builds p) {:how :build :from (str open-dir (builds p)) :why "open build"}
      (emptied p) {:how :filter :why (str (emptied p) ": header only")}
      (= p "data/derived/lattice-annual.csv")
      {:how :filter :why "BVX and EPWT unclear (upstreams), MV, WID, Romer unlicensed, GDD IMF: header only"}
      (= p "data/raw/vintages/MANIFEST.tsv") {:how :filter :why "bnm's own; rows of the linked editions only"}
      (= p "data/raw/vintages/wdi/first-published.tsv") {:how :filter :why "rows of open WDI codes only (NY.GDP.PCAP.KD.ZG)"}
      (= p "data/raw/vintages/wdi/NY.GDP.PCAP.KD.ZG/editions.tsv") {:how :link :why "World Bank national accounts, CC BY 4.0"}
      (= p "data/raw/slow/pwt/pwt110-full.csv") {:how :link :why "PWT 11.0, CC BY 4.0"}
      (and ed (linked-editions ed)) {:how :link :why (str ed ": CC BY 4.0, verified per edition")}
      (and ed (str/starts-with? ed "vdem/")) {:how :absent :why (str ed ": no licence on its release page or codebook (archived captures)")}
      ed {:how :absent :why (str ed ": no open licence (COW, IMF, unlicensed early Maddison or PWT)")}
      (str/includes? p "SP.POP.GROW") {:how :absent :why "UN DESA terms pending"}
      (str/includes? p "/runs/") {:how :absent :why "the known run: refitted from the open closure or dropped"}
      :else {:how :absent :why "held, blocked, unclear or pending (OPEN-BASELINE, refit plumbing)"})))

(defn plan
  "[{:path :how :from :why}] for every input and extra."
  []
  (vec (concat (for [p (sort base/inputs)] (assoc (decide p) :path p))
               (for [e extras :when (not (some #{(:path e)} base/inputs))]
                 (merge (decide (:path e)) (select-keys e [:how :why]) {:path (:path e)})))))

(defn filter-manifest
  "MANIFEST.tsv lines: the header and the rows of `editions` (path column)."
  [lines editions]
  (into [(first lines)] (filter #(editions (nth (str/split % #"\t" -1) 3 nil)) (rest lines))))

(defn filter-first-published
  "first-published.tsv lines: the header and the rows of `codes`."
  [lines codes]
  (into [(first lines)] (filter #(codes (second (str/split % #"\t" -1))) (rest lines))))

(defn- lines [p] (str/split-lines (slurp p)))

(defn- filtered [p]
  (cond (= p "data/raw/vintages/MANIFEST.tsv") (filter-manifest (lines p) linked-editions)
          (= p "data/raw/vintages/wdi/first-published.tsv") (filter-first-published (lines p) open-wdi-vintages)
          :else (if (or (emptied p) (= p "data/derived/lattice-annual.csv")) [(first (lines p))] (throw (ex-info (str "no filter for " p) {:path p})))))

(defn build!
  "The overlay at `dir`: links, open builds and filtered files under
  <dir>/data, and <dir>/OVERLAY.tsv. Refuses a `dir` that exists."
  [dir]
  (when (.exists (io/file dir)) (throw (ex-info (str "overlay exists: " dir) {:dir dir})))
  (let [rows (for [{:keys [path how from why]} (plan)
                   :let [target (io/file dir path)]]
               (do (when-not (= :absent how)
                     (io/make-parents target)
                     (case how
                       :link (java.nio.file.Files/createSymbolicLink (.toPath target) (.toPath (.getCanonicalFile (io/file path))) (make-array java.nio.file.attribute.FileAttribute 0))
                       :build (java.nio.file.Files/createSymbolicLink (.toPath target) (.toPath (.getCanonicalFile (io/file from))) (make-array java.nio.file.attribute.FileAttribute 0))
                       :filter (spit target (str (str/join "\n" (filtered path)) "\n"))))
                   [path (name how) (if (= :absent how) "-" (ws/sha256 (str target))) why]))]
    (spit (io/file dir "OVERLAY.tsv")
          (apply str "path\thow\tsha256\twhy\n" (map #(str (str/join "\t" %) "\n") rows)))
    (frequencies (map second rows))))

(defn -main [& [dir]]
  (println (build! (or dir "../bnm-open-overlay"))))
