(ns bnm.open-slow-test
  (:require [bnm.open-slow :as os]
            [bnm.world-store]
            [clojure.test :refer [deftest is testing]]))

(deftest status-by-source
  (let [wdi {"NY.GDP.MKTP.CD" "yes-attr" "SE.TER.ENRR" "yes-attr-sa" "SP.POP.TOTL" "pending"
             "GC.TAX.TOTL.GD.ZS" "unclear" "FP.CPI.TOTL.ZG" "unclear"}]
    (is (= :open (first (os/status wdi "World Bank WDI NY.GDP.MKTP.CD"))))
    (is (= :open (first (os/status wdi "World Bank WDI SE.TER.ENRR"))))
    (is (= :pending (first (os/status wdi "World Bank WDI SP.POP.TOTL"))))
    (is (= :blocked (first (os/status wdi "World Bank WDI GC.TAX.TOTL.GD.ZS"))))
    (is (= [:replace "BIS long CPI"] (os/status wdi "World Bank WDI FP.CPI.TOTL.ZG")))
    (is (= :pending (first (os/status wdi "FRED PFOODINDEXM"))) "Pink Sheet pending until its third-party sources are reconciled")
    (is (= :agency (first (os/status wdi "FRED CPIAUCSL"))))
    (is (= :blocked (first (os/status wdi "FRED VIXCLS"))))
    (is (= :blocked (first (os/status wdi "FRED STLFSI4"))))
    (is (= :open (first (os/status wdi "BIS policy rates; FRED for the US"))))
    (is (= :blocked (first (os/status wdi "EM-DAT via HDX"))))
    (is (thrown? clojure.lang.ExceptionInfo (os/status wdi "Somebody's data")))))

(deftest replacement-rows-keep-the-replaced-lags
  (is (= [["world" "food/price_index" "m" "2020-01-31" "2020-02-29" "99.5"]
          ["world" "food/price_index" "m" "2020-12-31" "2021-01-31" "101.0"]]
         (os/pinksheet-rows "food/price_index" {[2020 12] 101.0 [2020 1] 99.5})))
  (is (= [["AAA" "economy/inflation" "a" "2001-12-31" "2002-02-28" "4.5"]]
         (os/annual-rows "economy/inflation" {"AAA" {2001 4.5}} {"AAA" 2})))
  (is (thrown? clojure.lang.ExceptionInfo (os/annual-rows "economy/inflation" {"AAA" {2001 4.5}} {})) "no lag, no row"))

(deftest the-held-slow-layer-opens
  (when (.exists (java.io.File. "data/slow/series.tsv"))
    (let [{:keys [series variables report]} (os/build)
          out (set (map first variables))
          st (into {} (map (juxt first second) report))]
      (is (= 194 (count report)))
      (is (every? #(#{:open :replace} (st %)) out))
      (is (= out (set (map second series))) "every variable has rows and every row a variable")
      (is (= (count (filter #{:open :replace} (vals st))) (count out)))
      (testing "replacements are present"
        (is (not-any? #(= "food/price_index" (second %)) series))
        (is (some #(and (= "ARG" (first %)) (= "finance/fx_per_usd" (second %))) series)))
      (testing "nothing blocked or pending gets through"
        (is (not-any? #(#{"finance/vix" "markets/sp500" "people/population" "economy/cpi_general"} (second %)) series))))))

(deftest the-bis-download-month-is-the-open-record's-and-bound-to-its-files
  (let [rec (os/bis-record)]
    (testing "the open base's own record, not t192's ragged.edn entry"
      (is (= "2026-12" (:download rec)))
      (is (= 12 (:cap rec)))
      (is (= #{"WS_XRU.zip" "WS_LONG_CPI.zip"} (set (keys (:files rec))))))
    (testing "files that are not the record's are refused, naming the file"
      (let [d (doto (java.io.File/createTempFile "bis" "") .delete .mkdirs)]
        (spit (java.io.File. d "WS_XRU.zip") "not the download")
        (spit (java.io.File. d "WS_LONG_CPI.zip") "nor this")
        (is (thrown-with-msg? Exception #"WS_XRU.zip" (os/check-bis-files! (str d) rec)))))
    (testing "the record's files pass"
      (let [d (doto (java.io.File/createTempFile "bis" "") .delete .mkdirs)
            rec {:download "2026-12" :cap 12 :files {"a.zip" (bnm.world-store/sha256-text "x")}}]
        (spit (java.io.File. d "a.zip") "x")
        (is (nil? (os/check-bis-files! (str d) rec)))))))
