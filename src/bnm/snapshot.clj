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

(defn- write-all! [^java.io.Writer sb xs]
  (loop [xs (seq xs) first? true]
    (when xs
      (when-not first? (.write sb " "))
      (write! sb (first xs))
      (recur (next xs) false))))

(defn- write! [^java.io.Writer sb x]
  (cond
    (or (nil? x) (boolean? x) (string? x) (keyword? x) (symbol? x) (int? x) (double? x))
    (.write sb (pr-str x))

    (and (map? x) (sorted? x))
    (do (.write sb "#bnm/sorted-map [") (write-all! sb (mapcat identity x)) (.write sb "]"))

    (map? x)
    (do (.write sb "{") (write-all! sb (mapcat identity x)) (.write sb "}"))

    (and (set? x) (sorted? x))
    (do (.write sb "#bnm/sorted-set [") (write-all! sb x) (.write sb "]"))

    (set? x) (do (.write sb "#{") (write-all! sb x) (.write sb "}"))
    (vector? x) (do (.write sb "[") (write-all! sb x) (.write sb "]"))
    (seq? x) (do (.write sb "(") (write-all! sb x) (.write sb ")"))

    :else (throw (ex-info (str "bnm.snapshot: not data, not written: " (type x)) {:type (str (type x))})))
  sb)

(def ^:private readers
  {'bnm/sorted-map (fn [kvs] (apply sorted-map kvs))
   'bnm/sorted-set (fn [xs] (apply sorted-set xs))})

(defn write-to!
  "Writes `x` to `w` as text that read-from reads back as `x`, streamed: a
  whole world's state is too large to hold as one string."
  [^java.io.Writer w x]
  (write! w x)
  nil)

(defn write-str
  "`x` as text that read-str reads back as `x`."
  [x]
  (let [w (java.io.StringWriter.)] (write! w x) (str w)))

(defn write-file!
  "Writes `x` to the file at `path`, whole or not at all: to a temporary
  file beside it, renamed into place once written."
  [path x]
  (let [tmp (java.io.File. (str path ".tmp"))]
    (with-open [w (java.io.BufferedWriter. (java.io.FileWriter. tmp) 1048576)]
      (write! w x))
    (when-not (.renameTo tmp (java.io.File. (str path)))
      (throw (ex-info (str "bnm.snapshot: could not move " tmp " to " path) {:path (str path)})))
    nil))

(defn read-file
  "The value write-file! wrote to `path`."
  [path]
  (with-open [r (java.io.PushbackReader. (java.io.BufferedReader. (java.io.FileReader. (str path)) 1048576))]
    (edn/read {:readers readers} r)))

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
