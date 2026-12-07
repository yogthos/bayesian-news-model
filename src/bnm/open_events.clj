(ns bnm.open-events
  "Conflict, war and coup onsets for the open baseline, in data/slow/
  events.tsv's form (kind unit date description latest known), from UCDP's
  Armed Conflict Dataset (CC BY 4.0) and the Cline Center coup data 2.2.2
  (CC BY 4.0). Units come from an explicit code table, never from names
  (resources/bnm/open/event-assignment.edn), and an event before its unit's
  entry year (bnm.open-states) is excluded. Every exclusion is returned with
  its reason (docs/OPEN-BASELINE.md, state entry years).

  The onset rules are scripts/slow-normalize.py's: a conflict's onset at its
  episode start (start_date2), dated when start_prec2 is below 5, otherwise
  to the year (latest 31 December, known the next 30 June); a war onset the
  first year of a run of intensity-2 years; a coup or attempted coup (not a
  conspiracy) on the first of its month, July when the month is unknown."
  (:require [bnm.geo :as geo]
            [bnm.open-states :as os]
            [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(defn table [] (edn/read-string (slurp (io/resource "bnm/open/event-assignment.edn"))))

(defn entries
  "{unit entry-year} from the open state table."
  []
  (update-vals (:rows (os/table (geo/countries) (os/evidence) (os/reviewed))) :year))

(defn assign
  "{:unit u} or {:exclude why} for `code` of `source` (:ucdp or :cline) in
  conflict `cid` in `year`. Throws on a code the table lacks."
  [table source code cid year entries]
  (let [codes (get table (if (= :ucdp source) :ucdp-codes :cline-codes))
        row (or (when (= :ucdp source) (get-in table [:ucdp-conflicts (str cid "/" code)]))
                (get codes code)
                (throw (ex-info (str (name source) " code " code " has no row in event-assignment.edn")
                                {:source source :code code})))
        {:keys [unit from before exclude]} row
        entry (get entries unit)]
    (cond
      exclude {:exclude exclude}
      (and from (< year from)) {:exclude before}
      (nil? entry) {:exclude (str unit ": not a state in the open state table")}
      (< year entry) {:exclude (str unit " enters " entry)}
      :else {:unit unit})))

(defn- year-only [kind unit y desc]
  [kind unit (format "%04d-01-01" y) desc (format "%04d-12-31" y) (format "%04d-06-30" (inc y))])

(defn- dated [kind unit d desc] [kind unit d desc d d])

(defn- codes [r] (map str/trim (str/split (get r "gwno_loc") #",")))

(defn ucdp-events
  "{:events :excluded} from UCDP ACD rows (maps by column)."
  [rows table entries]
  (let [placed (for [r rows code (codes r)
                     :let [start (get r "start_date2")
                           a (assign table :ucdp code (get r "conflict_id") (parse-long (subs start 0 4)) entries)]]
                 [r code a])
        ok (for [[r _ a] placed :when (:unit a)] [r (:unit a)])
        episodes (distinct (for [[r u] ok :let [start (get r "start_date2")]]
                             (let [desc (str "conflict " (get r "conflict_id") " type " (get r "type_of_conflict"))]
                               (if (< (parse-long (get r "start_prec2")) 5)
                                 (dated "conflict_onset" u start desc)
                                 (year-only "conflict_onset" u (parse-long (subs start 0 4)) desc)))))
        ;; a war onset is the first year of a run of war years, found over
        ;; the conflict's years at the location before any is assigned, so a
        ;; run that straddles a unit's entry has no onset at entry
        runs (reduce (fn [acc [r code]]
                       (if (= "2" (get r "intensity_level"))
                         (update acc [code (get r "conflict_id")] (fnil conj (sorted-set)) (parse-long (get r "year")))
                         acc))
                     {} (for [r rows code (codes r)] [r code]))
        war-onsets (for [[[code cid] ys] runs y ys :when (not (contains? ys (dec y)))]
                     [code cid y (assign table :ucdp code cid y entries)])
        wars (for [[_ cid y a] war-onsets :when (:unit a)]
               (year-only "war_onset" (:unit a) y (str "conflict " cid " reaches 1000 deaths")))
        war-excluded (for [[code cid y a] war-onsets :when (:exclude a)]
                       {:source "ucdp" :id cid :code code :year y :why (:exclude a)})]
    {:events (vec (sort (distinct (concat episodes wars))))
     :excluded (vec (sort-by (juxt :id :code :year)
                             (distinct (concat
                                        (for [[r code a] placed :when (:exclude a)]
                                          {:source "ucdp" :id (get r "conflict_id") :code code
                                           :year (parse-long (subs (get r "start_date2") 0 4)) :why (:exclude a)})
                                        war-excluded))))}))

(defn cline-events
  "{:events :excluded} from Cline coup rows (maps by column)."
  [rows table entries]
  (let [coups (filter #(#{"coup" "attempted coup"} (get % "event_type")) rows)
        placed (for [r coups :let [y (parse-long (get r "year"))]]
                 [r y (assign table :cline (get r "cowcode") nil y entries)])]
    {:events (vec (sort (for [[r y a] placed :when (:unit a)
                              :let [m (some-> (get r "month") parse-long) m (if (and m (<= 1 m 12)) m 7)]]
                          (dated "coup" (:unit a) (format "%04d-%02d-01" y m)
                                 (str (get r "event_type") " " (get r "coup_id"))))))
     :excluded (vec (for [[r y a] placed :when (:exclude a)]
                      {:source "cline" :id (get r "coup_id") :code (get r "cowcode") :year y :why (:exclude a)}))}))

(defn csv-rows
  "Rows (vectors of strings) of CSV text, RFC 4180: quoted fields may hold
  commas, doubled quotes and line breaks."
  [^String s]
  (let [n (count s)]
    (loop [i 0 field (StringBuilder.) row [] rows [] quoted false]
      (if (>= i n)
        (let [row (conj row (str field))]
          (if (and (= 1 (count row)) (= "" (first row))) rows (conj rows row)))
        (let [c (.charAt s i)]
          (cond
            quoted (cond
                     (and (= c \") (< (inc i) n) (= \" (.charAt s (inc i)))) (recur (+ i 2) (.append field \") row rows true)
                     (= c \") (recur (inc i) field row rows false)
                     :else (recur (inc i) (.append field c) row rows true))
            (= c \") (recur (inc i) field row rows true)
            (= c \,) (recur (inc i) (StringBuilder.) (conj row (str field)) rows false)
            (= c \return) (recur (inc i) field row rows false)
            (= c \newline) (recur (inc i) (StringBuilder.) [] (conj rows (conj row (str field))) false)
            :else (recur (inc i) (.append field c) row rows false)))))))

(defn- read-zip-csv [path]
  (with-open [z (java.util.zip.ZipInputStream. (io/input-stream path))]
    (.getNextEntry z)
    (let [[h & rs] (csv-rows (slurp (io/reader z)))] (mapv #(zipmap h %) rs))))

(defn- read-csv [path]
  (let [[h & rs] (csv-rows (slurp path))] (mapv #(zipmap h %) rs)))

(defn build
  "{:events :excluded :coverage} from the held files."
  ([] (build "data/raw/slow/ucdp/acd.zip" "data/raw/slow/coups/Coup-data-2.2.2.csv"))
  ([acd-path cline-path]
   (let [t (table) e (entries)
         acd (read-zip-csv acd-path)
         cl (read-csv cline-path)
         u (ucdp-events acd t e)
         c (cline-events cl t e)
         ucdp-last (str (apply max (map #(parse-long (get % "year")) acd)) "-12")
         cline-last (let [ym (for [r cl :when (#{"coup" "attempted coup"} (get r "event_type"))
                                   :let [m (some-> (get r "month") parse-long)]]
                               (format "%04d-%02d" (parse-long (get r "year")) (if (and m (<= 1 m 12)) m 7)))]
                      (last (sort ym)))]
     {:events (vec (sort (concat (:events u) (:events c))))
      :excluded (vec (concat (:excluded u) (:excluded c)))
      :coverage {"conflict_onset" ucdp-last "war_onset" ucdp-last "coup" cline-last}})))
