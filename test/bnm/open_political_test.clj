(ns bnm.open-political-test
  (:require [bnm.open-political :as op]
            [clojure.test :refer [deftest is]]))

(deftest the-open-annual-gauges
  ;; V-Dem (CC BY-SA 4.0) and Maddison 2023 (CC BY 4.0) only: NMC is COW's
  ;; and its population replacement waits on UN DESA's terms
  (is (= ["DEU,2000,vdem_polyarchy,0.9" "DEU,2000,mad_gdppc,40000"]
         (filterv op/open-annual-row? ["DEU,2000,vdem_polyarchy,0.9" "DEU,2000,nmc_tpop,82000"
                                       "DEU,2000,mad_gdppc,40000" "DEU,2000,nmc_milex,30000"])))
  (is (not (op/open-annual-row? "iso,year,var,value")) "the header is written apart"))
