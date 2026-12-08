(ns bnm.open-overlay-test
  (:require [bnm.base :as base]
            [bnm.open-overlay :as ov]
            [clojure.test :refer [deftest is testing]]))

(deftest every-input-has-one-decision
  (let [p (ov/plan)]
    (is (= (into (set base/inputs) (map :path ov/extras)) (set (map :path p))) "the 69 inputs and the files read beside them")
    (is (= (count p) (count (set (map :path p)))))
    (is (every? #(#{:link :build :filter :absent} (:how %)) p))
    (is (every? #(seq (:why %)) p) "every decision says why")))

(deftest nothing-restricted-is-linked
  (let [by (into {} (map (juxt :path identity) (ov/plan)))
        how #(:how (by %))]
    (testing "held, blocked, unclear and pending inputs are absent"
      (doseq [p ["data/derived/fiscal.csv" "data/raw/slow/kaopen/kaopen.csv" "data/raw/slow/rr/onsets.csv"]]
        (is (= :filter (how p)) (str p ": emptied, header only")))
      (doseq [p ["data/raw/slow/jst/jst.csv"
                 "data/raw/slow/lv/lv2026.csv" "data/derived/lattice-quarterly.csv"
                 "data/raw/vintages/cow-nmc/5.0/tidy.tsv" "data/raw/vintages/maddison/hs2005/tidy.tsv"
                 "data/raw/vintages/maddison/mpd2013/tidy.tsv" "data/raw/vintages/pwt/7.1/tidy.tsv"
                 "data/raw/vintages/wdi/SP.POP.GROW/editions.tsv" "data/runs/r10-avail-clip/preds.tsv"
                 "data/derived/sovereign-boc.csv"]]
        (is (= :absent (how p)) p)))
    (testing "verified editions and open builds are present"
      (is (= :link (how "data/raw/vintages/maddison/mpd2020/tidy.tsv")))
      (is (= :link (how "data/raw/vintages/pwt/10.01/tidy.tsv")))
      (is (= :link (how "data/slow/event-mix.tsv")) "the known-run refit reads it")
      (is (= :build (how "data/slow/series.tsv")))
      (is (= "data/derived/open/series.tsv" (:from (by "data/slow/series.tsv"))))
      (is (= :filter (how "data/raw/vintages/MANIFEST.tsv")))
      (is (= :filter (how "data/raw/vintages/wdi/first-published.tsv"))))
    (testing "V-Dem: v10-v11.1 linked (CC BY-SA at release), v12-v15 absent (no licence stated)"
      (is (= :link (how "data/raw/vintages/vdem/v11.1/tidy.tsv")))
      (is (clojure.string/includes? (:why (by "data/raw/vintages/vdem/v11.1/tidy.tsv")) "CC BY-SA 4.0"))
      (is (= :absent (how "data/raw/vintages/vdem/v12/tidy.tsv"))))))

(deftest filters-keep-only-what-is-linked
  (let [manifest ["source\tversion\tpublished\tpath" "maddison\tmpd2020\t2020-11\tmaddison/mpd2020"
                  "maddison\ths2005\t2005\tmaddison/hs2005" "cow-nmc\t5.0\t2017-02\tcow-nmc/5.0"]]
    (is (= ["source\tversion\tpublished\tpath" "maddison\tmpd2020\t2020-11\tmaddison/mpd2020"]
           (ov/filter-manifest manifest #{"maddison/mpd2020"}))))
  (is (= ["iso3\tindicator\tyear" "ABW\tNY.GDP.PCAP.KD.ZG\t1990"]
         (ov/filter-first-published ["iso3\tindicator\tyear" "ABW\tFP.CPI.TOTL.ZG\t1990" "ABW\tNY.GDP.PCAP.KD.ZG\t1990"]
                                    #{"NY.GDP.PCAP.KD.ZG"}))))

(deftest every-entry-is-required-or-declared
  (let [by (into {} (map (juxt :path identity) (ov/plan)))]
    (is (every? #(#{:required :declared-empty :declared-absent} (:class %)) (vals by)))
    (is (= :required (:class (by "data/slow/series.tsv"))))
    (is (= :required (:class (by "data/raw/vintages/wdi/first-published.tsv"))) "the WDI archive's silent reader needs it")
    (is (= :declared-empty (:class (by "data/derived/fiscal.csv"))))
    (is (= :declared-empty (:class (by "data/derived/lattice-annual.csv"))))
    (is (= :declared-empty (:class (by "data/derived/political-long.csv"))) "the pre-1946 catalogues are dropped")
    (is (= :declared-absent (:class (by "data/derived/jst-credit-gap.csv"))))))

(deftest the-overlay-check-fails-closed
  (let [dir (str (System/getProperty "java.io.tmpdir") "/bnm-ovcheck-" (System/currentTimeMillis))
        w (fn [p s] (let [f (clojure.java.io/file dir p)] (clojure.java.io/make-parents f) (spit f s)))
        manifest (fn [rows] (w "OVERLAY.tsv" (apply str "path\thow\tclass\trows\tsha256\twhy\n" (map #(str (clojure.string/join "\t" %) "\n") rows))))]
    (w "data/a.tsv" "h\n1\n") (w "data/e.csv" "h\n")
    (w "data/raw/vintages/MANIFEST.tsv" "source\tversion\tpublished\tpath\nx\t1\t2000-01\tx/1\n")
    (w "data/raw/vintages/x/1/tidy.tsv" "h\n1\n")
    (manifest [["data/a.tsv" "link" "required" "1" "s" "w"] ["data/e.csv" "filter" "declared-empty" "0" "s" "w"]
               ["data/raw/vintages/MANIFEST.tsv" "filter" "required" "1" "s" "w"]
               ["data/raw/vintages/x/1/tidy.tsv" "link" "required" "1" "s" "w"]
               ["data/gap.csv" "absent" "declared-absent" "-" "-" "w"]])
    (is (empty? (ov/check-overlay dir {"data/gap.csv" :declared-absent})) "a sound overlay passes")
    (is (seq (ov/check-overlay dir {"data/other.csv" :declared-absent})) "a silent reader with no declared absence fails")
    (w "data/a.tsv" "h\n")
    (is (some #(clojure.string/includes? % "data/a.tsv") (ov/check-overlay dir {})) "an empty required input fails")
    (w "data/a.tsv" "h\n1\n") (w "data/e.csv" "h\n2\n")
    (is (some #(clojure.string/includes? % "data/e.csv") (ov/check-overlay dir {})) "a declared-empty file with rows fails")
    (w "data/e.csv" "h\n") (w "data/gap.csv" "x\n")
    (is (some #(clojure.string/includes? % "data/gap.csv") (ov/check-overlay dir {})) "a declared absence that exists fails")
    (clojure.java.io/delete-file (clojure.java.io/file dir "data/gap.csv"))
    (w "data/raw/vintages/MANIFEST.tsv" "source\tversion\tpublished\tpath\nx\t1\t2000-01\tx/1\ny\t2\t2001-01\ty/2\n")
    (is (some #(clojure.string/includes? % "y/2") (ov/check-overlay dir {})) "a manifest edition without its tidy file fails")))

(deftest a-non-finite-value-in-a-required-input-fails
  (let [dir (str (System/getProperty "java.io.tmpdir") "/bnm-ovnan-" (System/currentTimeMillis))
        w (fn [p s] (let [f (clojure.java.io/file dir p)] (clojure.java.io/make-parents f) (spit f s)))]
    (w "OVERLAY.tsv" "path\thow\tclass\trows\tsha256\twhy\ndata/s.tsv\tbuild\trequired\t2\ts\tw\n")
    (w "data/s.tsv" "BEL\teconomy/inflation\ta\t1914-12-31\t1915-01-31\t0.0\nBEL\teconomy/inflation\ta\t1915-12-31\t1916-01-31\tNaN\n")
    (is (some #(clojure.string/includes? % "non-finite") (ov/check-overlay dir {})))
    (w "data/s.tsv" "BEL\teconomy/inflation\ta\t1914-12-31\t1915-01-31\t0.0\nBEL\teconomy/inflation\ta\t1921-12-31\t1922-01-31\t-12.3\n")
    (is (empty? (ov/check-overlay dir {})) "economy/inflation, a name holding inf, is not a value")))
