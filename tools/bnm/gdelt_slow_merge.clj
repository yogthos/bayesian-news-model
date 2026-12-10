(ns bnm.gdelt-slow-merge
  "Puts a GDELT politics build (bnm.gdelt-politics-tool slow) into a slow
  layer: GDELT's rows are replaced and every other row is kept, each file in
  byte order as the slow layer is.

  GDELT's variables are those variables.tsv credits to \"GDELT via bnm
  bins\"; the new build must have exactly those. Its kinds are those of its
  coverage.tsv, whose old events and coverage all go.

    jolt -A:tools -M -m bnm.gdelt-slow-merge OLD-SLOW-DIR NEW-BUILD-DIR OUT-DIR"
  (:require [clojure.java.io :as io]
            [clojure.string :as str]))

(def files ["series.tsv" "variables.tsv" "events.tsv" "coverage.tsv"])

(def ^:private gdelt-source "GDELT via bnm bins")

(defn- col [line i] (nth (str/split line #"\t" -1) i nil))

(defn- byte-order
  "Lines in the order LC_ALL=C sort gives: by their UTF-8 bytes."
  [lines]
  (sort-by #(.getBytes ^String % "UTF-8")
           (fn [^bytes a ^bytes b]
             (let [n (min (alength a) (alength b))]
               (loop [i 0]
                 (if (= i n)
                   (compare (alength a) (alength b))
                   (let [c (compare (bit-and (aget a i) 0xff) (bit-and (aget b i) 0xff))]
                     (if (zero? c) (recur (inc i)) c))))))
           lines))

(defn merge-slow
  "OLD and NEW are {file [line]}; the merged layer, {file [line]}."
  [old new]
  (let [vars-old (set (for [l (old "variables.tsv") :when (= gdelt-source (col l 4))] (col l 0)))
        vars-new (set (map #(col % 0) (new "variables.tsv")))
        kinds (set (map #(col % 0) (new "coverage.tsv")))]
    (when (not= vars-old vars-new)
      (throw (ex-info (str "GDELT variables differ: old has " (sort vars-old) ", new has " (sort vars-new))
                      {:old vars-old :new vars-new})))
    (let [owned {"series.tsv" #(vars-new (col % 1)) "variables.tsv" #(vars-new (col % 0))
                 "events.tsv" #(kinds (col % 0)) "coverage.tsv" #(kinds (col % 0))}]
      (into {} (for [f files]
                 [f (vec (byte-order (concat (remove (owned f) (old f)) (new f))))])))))

(defn- read-lines [path] (with-open [r (io/reader path)] (vec (line-seq r))))

(defn -main [old-dir new-dir out-dir]
  (let [rd (fn [d] (into {} (for [f files] [f (read-lines (io/file d f))])))
        m (merge-slow (rd old-dir) (rd new-dir))]
    (doseq [f files :let [out (io/file out-dir f)]]
      (io/make-parents out)
      (with-open [w (io/writer out)]
        (doseq [^String l (m f)] (.write w l) (.write w "\n")))
      (println (count (m f)) "lines ->" (str out)))))
