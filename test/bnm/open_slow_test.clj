(ns bnm.open-slow-test
  (:require [bnm.open-slow :as os]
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
