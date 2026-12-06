(ns bnm.snapshot
  "Lattice states as text and back (docs/LIBRARY.md). EDN, but for sorted
  maps and sets, which plain EDN reads back as hash maps although the
  lattice reads them in order (subseq, bnm.sheaf/latest-before): those are
  written #bnm/sorted-map [k v ...] and #bnm/sorted-set [x ...]. Doubles
  print shortest round-trip, ##NaN, ##Inf and -0.0 included. A value that
  isn't data (a function, a reader, an array) is refused, never written."
  (:require [bnm.lattice :as lt]
            [clojure.edn :as edn]))

(declare write!)

(defn- write-all! [^StringBuilder sb xs]
  (loop [xs (seq xs) first? true]
    (when xs
      (when-not first? (.append sb " "))
      (write! sb (first xs))
      (recur (next xs) false))))

(defn- write! [^StringBuilder sb x]
  (cond
    (or (nil? x) (boolean? x) (string? x) (keyword? x) (symbol? x) (int? x) (double? x))
    (.append sb (pr-str x))

    (and (map? x) (sorted? x))
    (do (.append sb "#bnm/sorted-map [") (write-all! sb (mapcat identity x)) (.append sb "]"))

    (map? x)
    (do (.append sb "{") (write-all! sb (mapcat identity x)) (.append sb "}"))

    (and (set? x) (sorted? x))
    (do (.append sb "#bnm/sorted-set [") (write-all! sb x) (.append sb "]"))

    (set? x) (do (.append sb "#{") (write-all! sb x) (.append sb "}"))
    (vector? x) (do (.append sb "[") (write-all! sb x) (.append sb "]"))
    (seq? x) (do (.append sb "(") (write-all! sb x) (.append sb ")"))

    :else (throw (ex-info (str "bnm.snapshot: not data, not written: " (type x)) {:type (str (type x))})))
  sb)

(defn write-str
  "`x` as text that read-str reads back as `x`."
  [x]
  (str (write! (StringBuilder.) x)))

(def ^:private readers
  {'bnm/sorted-map (fn [kvs] (apply sorted-map kvs))
   'bnm/sorted-set (fn [xs] (apply sorted-set xs))})

(defn read-str
  "The value write-str wrote."
  [s]
  (edn/read-string {:readers readers} s))

(defn state->data
  "A lattice state (bnm.lattice/step's) as data: all of it but its memoized
  resolutions, which belong to the spec and are rebuilt by data->state."
  [state]
  (update state :st dissoc :resolutions))

(defn data->state
  "The lattice state of `spec` that state->data gave `data`."
  [spec data]
  (assoc-in data [:st :resolutions] (lt/resolutions spec)))
