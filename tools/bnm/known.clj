(ns bnm.known
  "What was known, where, when (bnm-7yg.8.3.6, docs/AVAILABILITY.md): the
  availability layer's primitives, each at the grain the world has.

  - Releases (resources/bnm/releases.tsv, bnm.releases) carry the units each
    covered (`units`: a file under resources/bnm/coverage/, one unit per
    line; blank, every unit) and whether the release is held on disk
    (`held` n: listed, not downloaded, so never read). A release counts for
    a unit only when it covers it.
  - Vintages: a source held in several editions is read as of month t from
    the newest edition published by t that holds the unit, one edition at a
    time, never mixed.
  - Ragged edges: a unit's publication lag bounded from the last period it
    had in a dated download.

  Time is in months (year x 12 + month - 1)."
  (:require [bnm.releases :as rel]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(defn- read-units [f]
  (when-not (str/blank? f)
    (let [r (or (io/resource (str "bnm/coverage/" f))
                (throw (ex-info (str "bnm.known: no coverage file " f) {:file f})))]
      (with-open [rd (io/reader r)]
        (into #{} (comp (map str/trim) (remove str/blank?) (remove #(str/starts-with? % "#"))) (line-seq rd))))))

(defn read-releases
  "bnm.releases/read-releases (with :held) and each release's :units, a
  set, nil for every unit."
  ([] (read-releases (io/resource "bnm/releases.tsv")))
  ([src]
   (let [units (with-open [r (io/reader src)]
                 (let [[header & rows] (line-seq r)
                       ks (map keyword (str/split header #"\t"))]
                   (into {} (for [row rows :let [mp (zipmap ks (str/split row #"\t" -1))]]
                              [[(:source mp) (:release mp)] (read-units (:units mp))]))))]
     (into {} (for [[s rs] (rel/read-releases src)]
                [s (mapv #(assoc % :units (units [s (:release %)])) rs)])))))

(defn- usable [rels source unit]
  (filter #(and (not (false? (:held %))) (or (nil? (:units %)) (contains? (:units %) unit)))
          (get rels source)))

(defn published
  "The latest data year of `source` published for `unit` by month `t`, nil
  before any held release covering the unit."
  [rels source unit t]
  (some->> (usable rels source unit) (filter #(<= (long (:published %)) (long t))) (keep :last-year) seq (reduce max)))

(defn read-year
  "The data year of `source` to read for `unit` at month `t`, where the
  model would read `y`: no later than published, nil before anything is."
  [rels source unit t y]
  (when-let [p (published rels source unit t)] (min (long y) (long p))))

(defn first-release
  "The month the first held release of `source` covering `unit` and data
  year `y` came out, not before the release introducing `column` when
  given; nil when none does."
  ([rels source unit y] (first-release rels source unit y nil))
  ([rels source unit y column]
   (let [rs (usable rels source unit)
         at (some #(when (and (:last-year %) (>= (long (:last-year %)) (long y))) (:published %)) rs)]
     (if column
       (when-let [intro (some #(when (contains? (:adds %) column) (:published %)) (get rels source))]
         (when at (max (long at) (long intro))))
       at))))

(defn vintages
  "A vintage store from [{:vintage :published (month) :rows {unit {period
  value}}}], newest last."
  [vs]
  (vec (sort-by :published vs)))

(defn as-of
  "{:vintage :published :series {period value}}: `unit`'s series in the
  newest vintage of `store` published by month `t` that holds the unit;
  nil when none (or without a store)."
  [store unit t]
  (some (fn [{:keys [published rows] :as v}]
          (when-let [s (and (<= (long published) (long t)) (get rows unit))]
            {:vintage (:vintage v) :published published :series s}))
        (rseq (vec store))))

(defn ragged-lags
  "{unit lag}: each unit's publication lag in months, from `last` ({unit
  last period's month}) in a download made in month `download`. The last
  period was out by then, so the lag is at most download less it; never
  less than the source's `lag`; a unit whose last period is more than
  `cap` months past the source's lag stopped reporting, its history at the
  source's lag."
  [last download lag cap]
  (into {} (for [[u p] last :let [d (- (long download) (long p))]]
             [u (if (> d (+ (long lag) (long cap))) lag (max (long lag) d))])))

(defn ragged-available
  "The month a value of period `p`, stored available at `a`, was out, for a
  unit whose last period in a download made in month `download` was `last`:
  no earlier than p plus download less last (that last period was out by
  then, so the unit's lag is at most that), never earlier than stored; a
  unit stopped more than `cap` months past its stored lag keeps it."
  [p a last download cap]
  (let [d (- (long download) (long last))]
    (if (> d (+ (- (long a) (long p)) (long cap))) a (max (long a) (+ (long p) d)))))

(defn read-first-public
  "{source month}: when each source in resources/bnm/releases.tsv first came
  out, its earliest release (for a source held only as one later file, its
  `first public` row); every value of such a source read before then is a
  backcast."
  ([] (read-first-public (read-releases)))
  ([rels]
   (into {} (for [[s rs] rels] [s (reduce min (map :published rs))]))))

(defn mask-backcast
  "`row` (values in `names` order) with every value whose source (`sources`,
  {name source}) was not yet public at month `t` (`first-public`, {source
  month}) read as nothing: --backcast exclude."
  [names sources first-public t row]
  (when-not (= (count names) (count row))
    (throw (ex-info "bnm.known: a row masked against names of another width" {:names (count names) :row (count row)})))
  (if (empty? first-public)
    row
    (mapv (fn [n x] (let [m (some-> (sources n) first-public)] (when-not (and m (< (long t) (long m))) x)))
          names row)))

(defn- tsv [f]
  (with-open [r (io/reader f)]
    (let [[h & rows] (line-seq r) ks (str/split h #"\t")]
      (mapv #(zipmap ks (str/split % #"\t" -1)) rows))))

(defn read-vintages
  "The vintage store of `source`'s `variable` from `dir`/MANIFEST.tsv (source,
  version, published YYYY-MM, ~ for approximate, path) and each version's
  tidy.tsv, wide (iso3,
  year, one column per variable) or long (iso3, year, variable, value);
  blank cells are not values. Versions without the variable are left out."
  [dir source variable]
  (vintages
   (for [{:strs [version published path] :as row} (tsv (io/file dir "MANIFEST.tsv"))
         :when (= source (get row "source"))
         ;; an approximate month (~) is taken as given; an unknown one is left out
         :let [published (some-> published (str/replace "~" ""))]
         :when (and published (re-matches #"\d{4}-\d{2}" published))
         :let [f (io/file dir path "tidy.tsv")]
         :when (.exists f)
         :let [rs (tsv f)
               long? (contains? (first rs) "variable")
               vals (for [r rs
                          :let [x (if long? (when (= variable (r "variable")) (r "value")) (r variable))]
                          :when (and x (not (str/blank? x)))]
                      [(r "iso3") (parse-long (r "year")) (parse-double x)])
               rows (reduce (fn [acc [u y x]] (assoc-in acc [u y] x)) {} vals)]
         :when (seq rows)]
     {:vintage version
      :published (+ (* 12 (parse-long (subs published 0 4))) (dec (parse-long (subs published 5 7))))
      :rows rows})))

(defn- as-of-tables
  "[known extras] for `catalogue-as-of` and `catalogue-known-months`:
  known {unit {onset month, month known}}, extras {unit [[month from
  until]]}. The rules: from the final catalogue `final` ({unit sorted-set of months}) and its
  editions `editions` ([{:published month :onsets {unit #{years}}}], oldest
  first): an onset of the final catalogue once the first edition listing
  its year (within one) is out and `lag` months have passed; one an edition
  listed but the final catalogue does not, from that edition until the next
  that drops it. An edition may name its :source (one chain of editions
  per source); with :first-listed-as-known (backcasts allowed), what a
  source's first edition lists counts as known at the lag, before the
  edition; an onset no edition lists is never known."
  [final editions lag {:keys [first-listed-as-known]}]
  (let [eds (vec (sort-by :published editions))
        near? (fn [ys y] (some #(<= (Math/abs (long (- (long %) (long y)))) 1) ys))
        listed (fn [u y] (keep-indexed (fn [i e] (when (near? (get-in e [:onsets u]) y) i)) eds))
        opening? (fn [i] (and first-listed-as-known
                              (not-any? #(= (:source %) (:source (eds i))) (subvec eds 0 i))))
        first-at (fn [u m]
                   (when-let [i (first (listed u (quot m 12)))]
                     (max (+ m lag) (if (opening? i) 0 (:published (eds i))))))
        known (into {} (for [[u ms] final] [u (into {} (for [m ms :let [k (first-at u m)] :when k] [m k]))]))
        ;; listed by an edition, not in the final catalogue: [m from until]
        extras (into {} (for [u (distinct (mapcat (comp keys :onsets) eds))]
                          [u (for [y (distinct (mapcat #(get-in % [:onsets u]) eds))
                                   :let [m (* 12 y)]
                                   :when (not (near? (map #(quot % 12) (get final u)) y))
                                   :let [is (listed u y) i (first is)
                                         same (filter #(= (:source (eds %)) (:source (eds i))) (range (count eds)))
                                         from (max (+ m lag) (if (opening? i) 0 (:published (eds i))))
                                         gone (some #(when (and (> % i) (not (some #{%} is))) (:published (eds %))) same)]]
                               [m from gone])]))]
    [known extras]))

(defn catalogue-as-of
  "(fn [unit t]) -> the onset months of `unit` known at month t, ascending,
  as `as-of-tables` dates them (its doc holds the rules)."
  [final editions lag opts]
  (let [[known extras] (as-of-tables final editions lag opts)]
    (fn [u t]
      (let [t (long t)]
        (vec (sort (concat (for [[m k] (known u) :when (<= (long k) t)] m)
                           (for [[m from gone] (extras u) :when (and (<= (long from) t) (or (nil? gone) (< t (long gone))))] m))))))))

(defn catalogue-known-months
  "{unit {onset month, the month it becomes known}} under the same rules as
  `catalogue-as-of`, for readers that act when an onset becomes known (the
  tension resets; code review, 2 December 2026). An onset an edition lists
  and a later one drops is counted from when it is first listed."
  [final editions lag opts]
  (let [[known extras] (as-of-tables final editions lag opts)]
    (merge-with merge known (into {} (for [[u xs] extras] [u (into {} (for [[m from _] xs] [m from]))])))))

(declare release-month)

(def vintage-dir "data/raw/vintages")

(defn with-current
  "`store` (a source's editions, `read-vintages`) with the edition on disk,
  `rows` ({unit {period value}}) published in month `published`, in place
  of any stored edition of the same month; editions published later are
  kept (NMC 7.0 after the 6.0 file). nil when there are no other editions."
  [store published rows]
  (when (seq store)
    (vintages (conj (vec (remove #(= (long (:published %)) (long published)) store))
                    {:vintage "on disk" :published published :rows rows}))))

(defn through-release
  "The release table `rels` as a file of `source`'s release `release`
  reads it: that source's later releases are not held in the file."
  [rels source release]
  (let [t (release-month rels source release)]
    (update rels source (partial mapv #(cond-> % (> (long (:published %)) (long t)) (assoc :held false))))))

(defn held-by?
  "Whether `store` holds an edition published by month t (for any unit)."
  [store t]
  (boolean (some #(<= (long (:published %)) (long t)) store)))

(defn release-month
  "The month `source`'s release `release` came out, from the release table
  `rels` (the one authority for release dates); refused when it has none."
  [rels source release]
  (or (some #(when (= release (:release %)) (:published %)) (get rels source))
      (throw (ex-info (str "bnm.known: no release " release " of " source " in releases.tsv") {:source source :release release}))))

(defn read-edition-table
  "A vintage store from a table of editions (edition YYYY-MM, iso3, year,
  value; scripts/wdi-edition-values.py), each edition published in its month."
  [path]
  (with-open [r (io/reader path)]
    (vintages
     (for [[e rs] (group-by first (keep (fn [l] (let [[e iso y x] (str/split l #"\t" -1)]
                                                  (when-not (str/blank? x) [e iso (parse-long y) (parse-double x)])))
                                        (rest (line-seq r))))]
       {:vintage e
        :published (+ (* 12 (parse-long (subs e 0 4))) (dec (parse-long (subs e 5 7))))
        :rows (reduce (fn [acc [_ iso y x]] (assoc-in acc [iso y] x)) {} rs)}))))
