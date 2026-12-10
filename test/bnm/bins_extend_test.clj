(ns bnm.bins-extend-test
  "A bins generation extended by new days equals the full rebuild over every
  day, byte for byte: the bins the new days can reach are rebuilt from every
  file that can reach them, the rest copied from the old generation."
  (:require [bnm.bins :as bins]
            [bnm.bins-extend :as bx]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]))

(defn- tmp-dir [tag]
  (let [d (io/file (System/getProperty "java.io.tmpdir")
                   (str "bins-extend-" tag "-" (System/nanoTime)))]
    (.mkdirs d)
    (.getPath d)))

(defn- row [date a1 a2 type n] (str/join "\t" [date a1 "" a2 "" "" type "did" n]))

(def ^:private files
  ;; a non-daily history file, then daily files across a month boundary, with
  ;; rows dated back up to seven days, keys repeated across files and bins,
  ;; and a count large enough that its printed form matters
  {"2013.tsv" [(row "20130105" "USA" "RUS" "coerce" 3) (row "20130106" "USA" "RUS" "coerce" 1)]
   "20261027.export.CSV.tsv" [(row "20261027" "AFG" "PAK" "coerce" 2) (row "20261020" "AFG" "PAK" "coerce" 1)]
   "20261030.export.CSV.tsv" [(row "20261030" "AFG" "PAK" "coerce" 5) (row "20261029" "USA" "" "assault" 12345678)]
   "20261031.export.CSV.tsv" [(row "20261031" "AFG" "PAK" "coerce" 1) (row "20261028" "IRN" "USA" "protest" 4)]
   "20261101.export.CSV.tsv" [(row "20261101" "AFG" "PAK" "coerce" 2) (row "20261025" "AFG" "PAK" "coerce" 7)
                              (row "20261029" "USA" "" "assault" 1)]
   "20261103.export.CSV.tsv" [(row "20261103" "IRN" "USA" "protest" 1) (row "20261102" "ZWE" "" "coerce" 2)]
   "20261110.export.CSV.tsv" [(row "20261110" "AFG" "PAK" "coerce" 1)]})

(defn- norm-dir [keep?]
  (let [d (tmp-dir "norm")]
    (doseq [[f rows] files :when (keep? f)]
      (spit (io/file d f) (str/join (map #(str % "\n") rows))))
    (spit (io/file d "unknown-1.tsv") "code\tXXX\t1\n")
    d))

(defn- daily-before? [day f] (or (not (re-find #"^\d{8}\." f)) (neg? (compare (subs f 0 8) day))))

(deftest an-extended-generation-equals-the-full-rebuild
  (let [full (str (tmp-dir "full") "/gdelt.tsv")
        base (str (tmp-dir "base") "/gdelt.tsv")
        root (tmp-dir "gens")
        all (norm-dir (constantly true))]
    (bins/build! all full 7)
    (bins/build! (norm-dir #(daily-before? "20261101" %)) base 7)
    (let [before (slurp base)
          g (bx/extend! {:old base :norm all :from "20261101" :root root :bin-days 7})]
      (is (= (slurp full) (slurp (:path g))))
      (is (not= (slurp base) (slurp (:path g))) "the new days are in it")
      (testing "the generation is named by its content and records what it was made from"
        (is (= (str root "/" (:sha256 g) ".tsv") (:path g)))
        (let [m (read-string (slurp (str root "/" (:sha256 g) ".edn")))]
          (is (= (bx/sha256 base) (:old m)))
          (is (= "20261101" (:from m)))
          (is (= ["20261027.export.CSV.tsv" "20261030.export.CSV.tsv" "20261031.export.CSV.tsv"
                  "20261101.export.CSV.tsv" "20261103.export.CSV.tsv" "20261110.export.CSV.tsv"]
                 (mapv first (:files m))) "every file that can reach the rebuilt bins")))
      (is (= before (slurp base)) "the old generation is not touched"))))

(deftest a-history-file-reaching-the-rebuilt-bins-is-refused
  (let [base (str (tmp-dir "base") "/gdelt.tsv")
        all (norm-dir (constantly true))]
    (bins/build! all base 7)
    (spit (io/file all "202610.tsv") (str (row "20261030" "AFG" "PAK" "coerce" 1) "\n"))
    (is (thrown-with-msg? Exception #"202610.tsv"
          (bx/extend! {:old base :norm all :from "20261101" :root (tmp-dir "gens") :bin-days 7})))))
