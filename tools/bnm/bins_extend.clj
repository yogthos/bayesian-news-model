(ns bnm.bins-extend
  "A new bins generation from an old one and the normalized files, without
  rereading every file: the result equals bnm.bins over all of them, byte
  for byte.

  New days, from FROM on, can reach bins back to FROM less
  bnm.ingest/retrospective-days. Every bin from there on is rebuilt from each
  daily file that can reach it; the bins before are copied from the old
  generation. A history file (named for a year or month, not a day) that
  could reach the rebuilt bins is refused. The old generation is only read.
  The result goes to ROOT/<sha256>.tsv with ROOT/<sha256>.edn recording what
  it was made from.

    jolt -A:tools -M -m bnm.bins-extend OLD NORM-DIR FROM ROOT [bin-days]"
  (:require [bnm.bins :as bins]
            [bnm.time :as t]
            [babashka.process :as p]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(def retrospective-days
  "bnm.ingest/retrospective-days: a daily file keeps rows dated at most this
  many days before it. (bnm.ingest is not required here: it loads the
  registries.)"
  7)

(defn sha256 [path]
  (first (str/split (:out (p/shell {:out :string} "shasum" "-a" "256" path)) #"\s")))

(defn- file-name [path] (.getName (io/file path)))

(defn- last-day
  "The last day a history file named yyyy… or yyyymm… can hold, or nil."
  [name]
  (when-let [[_ y m] (re-find #"^(\d{4})(\d{2})?\D" name)]
    (if m
      (let [d (t/day (str y m "01"))
            next (if (= m "12") (str (inc (parse-long y)) "0101") (format "%s%02d01" y (inc (parse-long m))))]
        (when d (dec (t/day next))))
      (t/day (str y "1231")))))

(defn- reach
  "The norm files that can reach bins from day START on, refusing a history
  file that might."
  [norm-dir start]
  (vec (for [f (bins/norm-files norm-dir)
             :let [n (file-name f)
                   daily (second (re-find #"^(\d{8})\." n))]
             :when (if daily
                     (<= start (t/day daily))
                     (let [l (last-day n)]
                       (when (or (nil? l) (<= start l))
                         (throw (ex-info (str "history file " n " can reach the rebuilt bins") {:file f})))
                       false))]
         f)))

(defn- copy-head!
  "Copies OLD's lines with a bin below B-MIN to W, checking they are in bin order."
  [old ^java.io.Writer w b-min]
  (with-open [r (io/reader old)]
    (loop [lines (line-seq r) prev Long/MIN_VALUE]
      (when-let [line (first lines)]
        (let [b (parse-long (subs line 0 (str/index-of line "\t")))]
          (when (< b prev) (throw (ex-info (str old " is not in bin order") {:bin b})))
          (when (< b b-min)
            (.write w (str line "\n"))
            (recur (rest lines) b)))))))

(defn extend!
  [{:keys [old norm from root bin-days]}]
  (let [b-min (t/bin-of (- (t/day from) retrospective-days) bin-days)
        files (reach norm (t/bin-start b-min bin-days))
        part (str root "/next.part")
        tail (str root "/tail.part")
        acc (java.util.TreeMap.)]
    (io/make-parents part)
    (doseq [f files] (bins/add-file! acc f bin-days #(<= b-min %)))
    (with-open [w (io/writer (str tail ".unsorted"))]
      (bins/flush-bins! w acc Long/MAX_VALUE))
    (bins/sort-sum! (str tail ".unsorted") tail)
    (with-open [w (io/writer part)]
      (copy-head! old w b-min)
      (with-open [r (io/reader tail)]
        (io/copy r w)))
    (io/delete-file tail)
    (let [h (sha256 part)
          path (str root "/" h ".tsv")]
      (spit (str root "/" h ".edn")
            (pr-str {:sha256 h :old (sha256 old) :from from :bin-days bin-days :from-bin b-min
                     :files (mapv (juxt file-name sha256) files)}))
      (.renameTo (io/file part) (io/file path))
      {:path path :sha256 h :from-bin b-min :files (count files)})))

(defn -main [old norm from root & [bin-days]]
  (let [g (extend! {:old old :norm norm :from from :root root :bin-days (parse-long (or bin-days "7"))})]
    (println "wrote" (:path g) "rebuilding from bin" (:from-bin g) "with" (:files g) "files")))
