(ns bnm.xlsx
  "A minimal reader for the cell values of an .xlsx workbook's sheets (Office
  Open XML): shared, inline and plain strings and numbers, as strings; no
  formulas, styles or dates. Enough for the published tables bnm reads
  (the World Bank Pink Sheet)."
  (:require [clojure.java.io :as io]
            [clojure.string :as str]))

(defn- unescape [s]
  (-> s (str/replace "&lt;" "<") (str/replace "&gt;" ">") (str/replace "&quot;" "\"")
      (str/replace "&apos;" "'") (str/replace "&amp;" "&")))

(defn- texts [s] (apply str (map (comp unescape second) (re-seq #"<t(?:\s[^>]*)?>([^<]*)</t>" s))))

(defn shared-strings
  "The shared string table of xl/sharedStrings.xml, in order."
  [xml]
  (mapv (comp texts second) (re-seq #"(?s)<si>(.*?)</si>" xml)))

(defn column-index
  "0-based index of a column's letters: A 0, Z 25, AA 26."
  [letters]
  (dec (reduce (fn [n c] (+ (* 26 n) (inc (- (int c) (int \A))))) 0 letters)))

(defn sheet-rows
  "The rows a worksheet's XML holds, in order, each a vector of cell values
  (strings, nil where empty) by column."
  [xml shared]
  (vec (for [[_ row] (re-seq #"(?s)<row\b[^>]*>(.*?)</row>" xml)]
         (let [cells (for [[_ col attrs body] (re-seq #"(?s)<c r=\"([A-Z]+)\d+\"([^>]*?)(?:/>|>(.*?)</c>)" row)
                           :let [t (second (re-find #"t=\"([^\"]+)\"" attrs))
                                 v (some->> body (re-find #"(?s)<v>(.*?)</v>") second unescape)
                                 value (case t
                                         "s" (some-> v parse-long shared)
                                         "inlineStr" (some-> body texts)
                                         v)]
                           :when value]
                       [(column-index col) value])
               width (if (seq cells) (inc (apply max (map first cells))) 0)]
           (reduce (fn [r [i v]] (assoc r i v)) (vec (repeat width nil)) cells)))))

(defn- entry
  "The text of the entry `name` of the zip at `path`, or nil. One stream per
  entry: reading an entry to its end closes the stream."
  [path name]
  (with-open [z (java.util.zip.ZipInputStream. (io/input-stream path))]
    (loop [e (.getNextEntry z)]
      (cond (nil? e) nil
            (= name (.getName e)) (slurp (io/reader z :encoding "UTF-8"))
            :else (recur (.getNextEntry z))))))

(defn read-sheet
  "sheet-rows of the sheet named `sheet` in the workbook at `path`."
  [path sheet]
  (let [es (memoize #(entry path %))
        rid (second (re-find (re-pattern (str "<sheet name=\"" (java.util.regex.Pattern/quote sheet) "\"[^>]*r:id=\"([^\"]+)\""))
                             (es "xl/workbook.xml")))
        target (some->> (re-seq #"<Relationship\b[^>]*>" (es "xl/_rels/workbook.xml.rels"))
                           (filter #(str/includes? % (str "Id=\"" rid "\"")))
                           first (re-find #"Target=\"([^\"]+)\"") second)]
    (when-not target (throw (ex-info (str "no sheet " sheet " in " path) {:path path :sheet sheet})))
    (sheet-rows (es (str "xl/" target)) (shared-strings (or (es "xl/sharedStrings.xml") "")))))
