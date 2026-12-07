(ns bnm.open-states
  "State entry years for the open baseline (docs/OPEN-BASELINE.md, state
  entry years): the year each unit became a recognised sovereign state, or
  legally continues one that did. The political catalogues read it as the
  unit's :from (bnm.political-gauges/catalogue).

  Evidence is Wikidata (CC0), held in resources/bnm/open/wikidata-evidence.edn
  with each item's revision. A unit's row is automatic (auto-entry) unless
  resources/bnm/open/states-reviewed.edn gives one; every row cites one
  statement, and the table refuses a citation the evidence doesn't hold."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(defn- resource [path] (edn/read-string (slurp (io/resource path))))

(defn evidence [] (resource "bnm/open/wikidata-evidence.edn"))
(defn reviewed [] (resource "bnm/open/states-reviewed.edn"))

(defn- year-of [v] (some-> v :time (subs 0 4) parse-long))

(defn- values-at [e path]
  (case path
    "P571" (:P571 e)
    "P31=Q3624078/P580" (keep :P580 (:sovereign e))
    "P463=Q1065/P580" (keep :P580 (:un e))))

(defn auto-entry
  "The citation for item evidence `e` with no reviewed row, or
  {:ambiguous reason} when its statements disagree with its UN date. A UN
  founding member entered by 1945, unless it is dated independent after
  admission up to 1950 (India: a member before independence). A later member
  entered at its earliest inception or sovereign-state start from 1946 up to
  admission, else at admission, unless it is dated before 1946 (sovereign
  earlier but admitted late, or a predecessor's date). Nil without a UN
  statement."
  [e]
  (when-let [un (some->> (values-at e "P463=Q1065/P580") (keep year-of) seq (apply min))]
    (let [dated (for [p ["P571" "P31=Q3624078/P580"] v (values-at e p) :let [y (year-of v)] :when y]
                  {:item (:item e) :path p :year y})]
      (if (<= un 1946)
        (if (some #(< un (:year %) 1951) dated)
          {:ambiguous "a UN founding member dated independent after admission"}
          {:item (:item e) :path "P463=Q1065/P580" :year un :why "UN founding member."})
        (cond
          (some #(< (:year %) 1946) dated)
          {:ambiguous "admitted to the UN after 1946 but dated before it"}
          :else
          (or (some-> (first (sort-by (juxt :year :path) (filter #(<= 1946 (:year %) un) dated)))
                      (assoc :why "The earliest inception or sovereign-state start from 1946 up to UN admission."))
              {:item (:item e) :path "P463=Q1065/P580" :year un :why "UN admission: no earlier dated statement from 1946."}))))))

(defn cite
  "`row` with its statement's exact time, precision and item revision, or
  nil when the evidence holds no such statement with that year."
  [ev {:keys [item path year] :as row}]
  (when-let [e (get ev item)]
    (when-let [v (first (filter #(= year (year-of %)) (values-at e path)))]
      (assoc row :time (:time v) :precision (:precision v) :revision (:revision e)))))

(defn- items-by-iso
  "{iso item evidence}. Where several items carry one ISO code, the reviewed
  row's or exclusion decides, so these must be reviewed (table checks)."
  [ev]
  (reduce (fn [m [_ e]] (reduce #(update %1 %2 (fnil conj []) e) m (:iso e))) {} ev))

(defn table
  "{:rows {iso cited-row} :excluded {iso why}} over `units`. A unit with a
  reviewed row takes it; an excluded one is left out; otherwise auto-entry.
  A unit with no UN statement and no review is excluded as not a state."
  [units ev {reviewed-rows :rows exclude :exclude}]
  (let [by-iso (items-by-iso ev)]
    (reduce
     (fn [acc u]
       (let [es (get by-iso u)
             row (or (get reviewed-rows u)
                     (when (and (not (contains? exclude u)) (= 1 (count es))) (auto-entry (first es))))]
         (cond
           (contains? exclude u) (assoc-in acc [:excluded u] (exclude u))
           (and (nil? (get reviewed-rows u)) (> (count es) 1))
           (throw (ex-info (str u ": several items carry this code; review it") {:unit u :items (map :item es)}))
           (:ambiguous row) (throw (ex-info (str u ": " (:ambiguous row) "; review it") {:unit u}))
           row (if-let [c (cite ev row)]
                 (assoc-in acc [:rows u] c)
                 (throw (ex-info (str u ": no such statement in the evidence") {:unit u :row row})))
           :else (assoc-in acc [:excluded u] "No UN membership statement and no reviewed row: not treated as a state."))))
     {:rows (sorted-map) :excluded (sorted-map)}
     units)))

(defn states-rows
  "political-states.csv lines (iso,from,to) for the catalogue, `to` the
  frontier year: the catalogue reads only from."
  [rows frontier]
  (into ["iso,from,to"] (for [[iso {:keys [year]}] (sort rows)] (str iso "," year "," frontier))))

(defn write-states!
  [path rows frontier]
  (io/make-parents path)
  (spit path (str (str/join "\n" (states-rows rows frontier)) "\n")))
