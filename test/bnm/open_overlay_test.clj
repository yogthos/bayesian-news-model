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
      (is (= :absent (how "data/raw/vintages/vdem/v12/tidy.tsv"))))))

(deftest filters-keep-only-what-is-linked
  (let [manifest ["source\tversion\tpublished\tpath" "maddison\tmpd2020\t2020-11\tmaddison/mpd2020"
                  "maddison\ths2005\t2005\tmaddison/hs2005" "cow-nmc\t5.0\t2017-02\tcow-nmc/5.0"]]
    (is (= ["source\tversion\tpublished\tpath" "maddison\tmpd2020\t2020-11\tmaddison/mpd2020"]
           (ov/filter-manifest manifest #{"maddison/mpd2020"}))))
  (is (= ["iso3\tindicator\tyear" "ABW\tNY.GDP.PCAP.KD.ZG\t1990"]
         (ov/filter-first-published ["iso3\tindicator\tyear" "ABW\tFP.CPI.TOTL.ZG\t1990" "ABW\tNY.GDP.PCAP.KD.ZG\t1990"]
                                    #{"NY.GDP.PCAP.KD.ZG"}))))
