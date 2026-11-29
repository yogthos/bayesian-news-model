(ns bnm.lags-test
  "bnm-7yg.8.3.6: every copy of a publication lag agrees with resources/bnm/
  lags.edn, the one declaration."
  (:require [bnm.economic-events :as ee]
            [bnm.named :as nm]
            [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.test :refer [deftest is]]))

(def lags (edn/read-string (slurp (io/resource "bnm/lags.edn"))))

(defn- py-int [re]
  (some-> (re-find re (slurp "scripts/slow-normalize.py")) second parse-long))

(deftest the-copies-of-each-lag-agree
  (is (= (:faostat-cp lags) ee/food-publication-lag (py-int #"(?m)^FAOSTAT_CP_LAG = (\d+)")))
  (is (= (:wdi-tertiary lags) (py-int #"WB_LAG = \{\"SE.TER.ENRR\": (\d+)\}")))
  (is (= (:wdi lags) (py-int #"WB_LAG.get\(code, (\d+)\)")))
  (is (= (+ (:wdi-tertiary lags) 12) (nm/lag-stale "people/tertiary_enrolment"))
      "the staleness cap: the lag and a year"))
