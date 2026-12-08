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
      (and ed (linked-editions ed)) {:how :link :why (str ed (if (str/starts-with? ed "vdem/") ": CC BY-SA 4.0" ": CC BY 4.0") ", verified per edition")}
      (and ed (str/starts-with? ed "vdem/")) {:how :absent :why (str ed ": no licence on its release page or codebook (archived captures)")}
      ed {:how :absent :why (str ed ": no open licence (COW, IMF, unlicensed early Maddison or PWT)")}
      (str/includes? p "SP.POP.GROW") {:how :absent :why "UN DESA terms pending"}
      (str/includes? p "/runs/") {:how :absent :why "the known run: refitted from the open closure or dropped"}
      :else {:how :absent :why "held, blocked, unclear or pending (OPEN-BASELINE, refit plumbing)"})))

(defn- class-of
  "An entry's class: :required (open, must exist with rows), :declared-empty
  (held as its header only) or :declared-absent (missing by declaration)."
  [{:keys [path how]}]
  (cond (= :absent how) :declared-absent
        (or (emptied path) (#{"data/derived/lattice-annual.csv" "data/derived/political-long.csv"} path)) :declared-empty
        :else :required))

(defn plan
  "[{:path :how :class :from :why}] for every input and extra."
  []
  (mapv #(assoc % :class (class-of %))
   (concat (for [p (sort base/inputs)] (assoc (decide p) :path p))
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

(defn data-rows
  "Lines past the first of the file at `path` (a header, or a first row of a
  headerless table: either way a file of one line holds no more than that)."
  [path]
  (with-open [r (io/reader path)] (max 0 (dec (count (line-seq r))))))

(def silent-readers
  "Readers that read nothing when their file is missing, each with the
  class its file must have in the overlay: bnm.named/read-wdi-archive, and
  bnm.macrohistory's credit gap (banking's only). bnm.known/read-vintages
  skips an edition without its tidy file: every MANIFEST row must have one."
  {"data/raw/vintages/wdi/first-published.tsv" :required
   "data/derived/jst-credit-gap.csv" :declared-absent})

(def ^:private non-finite #"(?:^|[\t,])(?:-?NaN|nan|-?Infinity|-?inf|##NaN|##-?Inf)(?=[\t,]|$)")

(defn- non-finite-line
  "The first line number (from 1) of the table at `path` with a non-finite
  field, or nil."
  [path]
  (with-open [r (io/reader path)]
    (some (fn [[i l]] (when (re-find non-finite l) (inc i))) (map-indexed vector (line-seq r)))))

(defn- class-failure
  "The failure of entry `p` of class `c` in the overlay (`f` its file of a
  path, `n` a file's data rows), or nil."
  [f n p c]
  (let [e (.exists (f p))]
    (case c
      "required" (cond (not e) (str p ": required, missing") (zero? (n p)) (str p ": required, no rows"))
      "declared-empty" (cond (not e) (str p ": declared empty, missing") (pos? (n p)) (str p ": declared empty, has rows"))
      "declared-absent" (when e (str p ": declared absent, present"))
      (str p ": no class " c))))

(defn- non-finite-failures [f rows]
  (for [[p _ c] rows
        :when (and (= "required" c) (re-find #"\.(tsv|csv)$" p) (.exists (f p)))
        :let [l (non-finite-line (str (f p)))] :when l]
    (str p ": non-finite value, line " l)))

(defn- edition-failures
  "MANIFEST editions without a nonempty tidy file."
  [f n]
  (let [m "data/raw/vintages/MANIFEST.tsv"]
    (when (.exists (f m))
      (for [l (rest (str/split-lines (slurp (f m))))
            :let [path (nth (str/split l #"\t" -1) 3 nil) t (str "data/raw/vintages/" path "/tidy.tsv")]
            :when (or (not (.exists (f t))) (zero? (n t)))]
        (str "MANIFEST edition " path ": no nonempty tidy file")))))

(defn check-overlay
  "Failures of the overlay at `dir` (empty when sound), from its OVERLAY.tsv:
  a required file missing or without rows, a declared-empty one with rows,
  a declared absence present, a non-finite field (NaN, Infinity) in a
  required table, a `silent` reader ({path class}) whose file is not so
  declared, and a MANIFEST edition without a nonempty tidy file."
  [dir silent]
  (let [f #(io/file dir %)
        rows (for [l (rest (str/split-lines (slurp (f "OVERLAY.tsv"))))] (str/split l #"\t" -1))
        cls (into {} (for [[p _ c] rows] [p (keyword c)]))
        n #(data-rows (str (f %)))]
    (vec (concat
          (keep (fn [[p _ c]] (class-failure f n p c)) rows)
          (non-finite-failures f rows)
          (for [[p c] silent :when (not= c (cls p))]
            (str p ": silent reader expects " (name c) ", overlay has " (some-> (cls p) name)))
          (edition-failures f n)))))

(defn build!
  "The overlay at `dir`: links, open builds and filtered files under
  <dir>/data, and <dir>/OVERLAY.tsv. Refuses a `dir` that exists."
  [dir]
  (when (.exists (io/file dir)) (throw (ex-info (str "overlay exists: " dir) {:dir dir})))
  (let [rows (for [{:keys [path how from why] cls :class} (plan)
                   :let [target (io/file dir path)]]
               (do (when-not (= :absent how)
                     (io/make-parents target)
                     (case how
                       :link (java.nio.file.Files/createSymbolicLink (.toPath target) (.toPath (.getCanonicalFile (io/file path))) (make-array java.nio.file.attribute.FileAttribute 0))
                       :build (java.nio.file.Files/createSymbolicLink (.toPath target) (.toPath (.getCanonicalFile (io/file from))) (make-array java.nio.file.attribute.FileAttribute 0))
                       :filter (spit target (str (str/join "\n" (filtered path)) "\n"))))
                   [path (name how) (name cls) (if (= :absent how) "-" (str (data-rows (str target))))
                    (if (= :absent how) "-" (ws/sha256 (str target))) why]))]
    (spit (io/file dir "OVERLAY.tsv")
          (apply str "path\thow\tclass\trows\tsha256\twhy\n" (map #(str (str/join "\t" %) "\n") rows)))
    (frequencies (map second rows))))

(defn -main [& [dir]]
  (println (build! (or dir "../bnm-open-overlay"))))
