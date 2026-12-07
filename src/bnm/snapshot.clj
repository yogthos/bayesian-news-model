(ns bnm.snapshot
  "Lattice states as text and back (docs/LIBRARY.md). EDN, with three
  additions:
  - Sorted maps and sets, which plain EDN reads back as hash maps although
    the lattice reads them in order (subseq, bnm.sheaf/latest-before), are
    written #bnm/sorted-map [k v ...] and #bnm/sorted-set [x ...].
  - A state shares structure, and reads identity: every row of an origin
    holds the same models at issue, and augur groups :issue-joint rows into
    origins by that object's identity (augur.dynamic/by-origin). Written
    flat, a 2003 world is 2 GB, reads back into more memory than it took,
    and splits its origins. A collection that occurs more than once as the
    same object is written once, as #bnm/def, and after as #bnm/ref n,
    which reads back as that one object; equal but distinct values stay
    distinct.
  - Doubles print shortest round-trip, ##NaN, ##Inf and -0.0 included.
  A value that isn't data (a function, a reader, an array) is refused,
  never written."
  (:require [bnm.lattice :as lt]
            [clojure.edn :as edn]))

(declare write! refuse-lossy!)

(defn- write-all! [ctx xs]
  (let [^java.io.Writer w (:w ctx)]
    (loop [xs (seq xs) first? true]
      (when xs
        (when-not first? (.write w " "))
        (write! ctx (first xs))
        (recur (next xs) false)))))

(defn- key-order
  "A total order on map keys, so that equal maps write alike whatever
  their kind (Jolt keeps a map assoc'd past eight keys an array map, in
  insertion order): by type, then naturally, else by printed form.
  Applied only past eight keys: such a map reads back a hash map, in hash
  order whatever order it was written in, so sorting it changes no
  computation; a smaller one reads back in written order, which some
  arithmetic over its values depends on, so it keeps its own."
  [a b]
  (let [ta (.getName (class a)) tb (.getName (class b))]
    (if (= ta tb)
      (try (compare a b) (catch Exception _ (compare (pr-str a) (pr-str b))))
      (compare ta tb))))

(defn- write-coll! [ctx x]
  (let [^java.io.Writer w (:w ctx)]
    (cond
      (and (map? x) (sorted? x))
      (do (.write w "#bnm/sorted-map [") (write-all! ctx (mapcat identity x)) (.write w "]"))
      (map? x) (do (.write w "{") (write-all! ctx (mapcat identity (if (> (count x) 8) (sort-by key key-order x) x))) (.write w "}"))
      (and (set? x) (sorted? x))
      (do (.write w "#bnm/sorted-set [") (write-all! ctx x) (.write w "]"))
      (set? x) (do (.write w "#{") (write-all! ctx x) (.write w "}"))
      (vector? x) (do (.write w "[") (write-all! ctx x) (.write w "]"))
      :else (do (.write w "(") (write-all! ctx x) (.write w ")")))))

(defn- write! [ctx x]
  (let [^java.io.Writer w (:w ctx)
        ^java.util.IdentityHashMap seen (:seen ctx)]
    (cond
      (or (nil? x) (boolean? x) (string? x) (keyword? x) (symbol? x) (int? x) (double? x))
      (.write w (pr-str x))

      (or (map? x) (set? x) (vector? x) (seq? x))
      (if (do (refuse-lossy! x) (< (long (or (.get ^java.util.IdentityHashMap (:uses ctx) x) 1)) 2))
        (write-coll! ctx x)
        (if-let [n (.get seen x)]
          (.write w (str "#bnm/ref " n))
          ;; numbered explicitly: a ref always follows its def's end
          (let [n (.size seen)]
            (.put seen x n)
            (.write w (str "#bnm/def [" n " "))
            (write-coll! ctx x)
            (.write w "]"))))

      :else (throw (ex-info (str "bnm.snapshot: not data, not written: " (type x)) {:type (str (type x))})))))

(def ^:private default-comparator (.comparator (sorted-map)))

(defn- refuse-lossy!
  "Throws for a value that would read back as something else: a record (read
  back as a plain map) or a sorted collection with its own comparator (read
  back in the default order)."
  [x]
  (when (record? x)
    (throw (ex-info (str "bnm.snapshot: a record would read back as a map: " (type x)) {:type (str (type x))})))
  (when (and (sorted? x) (not= default-comparator (.comparator x)))
    (throw (ex-info "bnm.snapshot: a sorted collection with its own comparator would read back in the default order"
                    {:comparator (str (.comparator x))}))))

(defn- uses
  "How often each collection in `x` occurs, by identity, where more than
  once: a collection met again is counted, not walked again."
  [x]
  (let [n (java.util.IdentityHashMap.)]
    (letfn [(walk [x]
              (when (or (map? x) (set? x) (vector? x) (seq? x))
                (if-let [c (.get n x)]
                  (.put n x (inc (long c)))
                  (do (.put n x 1)
                      (if (map? x)
                        (doseq [[k v] x] (walk k) (walk v))
                        (doseq [y x] (walk y)))))))]
      (walk x))
    n))

(defn- writing [w x] {:w w :seen (java.util.IdentityHashMap.) :uses (uses x)})

(defn- readers
  "The tag readers for one read: #bnm/def [n v] is v, kept as n, and
  #bnm/ref n is the value kept as n."
  []
  (let [defs (java.util.HashMap.)]
    {'bnm/sorted-map (fn [kvs] (apply sorted-map kvs))
     'bnm/sorted-set (fn [xs] (apply sorted-set xs))
     'bnm/def (fn [[n v]] (.put defs (long n) v) v)
     'bnm/ref (fn [n] (or (.get defs (long n))
                          (throw (ex-info (str "bnm.snapshot: a ref to no def: " n) {:ref n}))))}))

(defn write-to!
  "Writes `x` to `w` as text that read-file reads back as `x`, streamed: a
  whole world's state is too large to hold as one string."
  [^java.io.Writer w x]
  (write! (writing w x) x)
  nil)

(defn write-str
  "`x` as text that read-str reads back as `x`."
  [x]
  (let [w (java.io.StringWriter.)] (write! (writing w x) x) (str w)))

(defn read-str
  "The value write-str wrote."
  [s]
  (edn/read-string {:readers (readers)} s))

(defn write-file!
  "Writes `x` to the file at `path`, whole or not at all: to a temporary
  file beside it, renamed into place once written."
  [path x]
  (let [tmp (java.io.File. (str path ".tmp"))]
    (with-open [w (java.io.BufferedWriter. (java.io.FileWriter. tmp) 1048576)]
      (write! (writing w x) x))
    (when-not (.renameTo tmp (java.io.File. (str path)))
      (throw (ex-info (str "bnm.snapshot: could not move " tmp " to " path) {:path (str path)})))
    nil))

(defn read-file
  "The value write-file! wrote to `path`."
  [path]
  (with-open [r (java.io.PushbackReader. (java.io.BufferedReader. (java.io.FileReader. (str path)) 1048576))]
    (edn/read {:readers (readers)} r)))

(defn state->data
  "A lattice state (bnm.lattice/step's) as data: all of it but its memoized
  resolutions, which belong to the spec and are rebuilt by data->state."
  [state]
  (update state :st dissoc :resolutions))

(defn data->state
  "The lattice state of `spec` that state->data gave `data`."
  [spec data]
  (assoc-in data [:st :resolutions] (lt/resolutions spec)))
