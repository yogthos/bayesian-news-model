(ns bnm.open-states-test
  (:require [bnm.geo :as geo]
            [bnm.open-states :as os]
            [clojure.test :refer [deftest is testing]]))

(defn- t [s] {:time s :precision 11})

(deftest auto-entry-reads-un-and-dated-statements
  (testing "a UN founding member entered by 1945"
    (is (= 1945 (:year (os/auto-entry {:item "Q1" :un [{:P580 (t "1945-10-24")}] :P571 [(t "1867-07-01")]})))))
  (testing "after 1946, the earliest inception or sovereign-state start up to UN admission"
    (let [e (os/auto-entry {:item "Q2" :un [{:P580 (t "1962-10-08")}] :P571 [(t "1962-07-03")]
                            :sovereign [{:P580 (t "1963-01-01")}]})]
      (is (= [1962 "P571"] [(:year e) (:path e)]))))
  (testing "no dated statement from 1946: UN admission"
    (is (= [1960 "P463=Q1065/P580"]
           ((juxt :year :path) (os/auto-entry {:item "Q3" :un [{:P580 (t "1960-09-20")}] :P571 [(t "1990-01-01")]})))))
  (testing "a statement after UN admission is not entry"
    (is (= 1955 (:year (os/auto-entry {:item "Q4" :un [{:P580 (t "1955-12-14")}] :P571 [(t "1978-12-29")]})))))
  (testing "admitted after 1946 but dated before it: ambiguous, must be reviewed"
    (is (:ambiguous (os/auto-entry {:item "Q6" :un [{:P580 (t "1955-12-14")}] :P571 [(t "1918-11-12")]}))))
  (testing "a founding member dated independent after 1945: ambiguous"
    (is (:ambiguous (os/auto-entry {:item "Q7" :un [{:P580 (t "1945-10-30")}] :sovereign [{:P580 (t "1947-08-15")}]}))))
  (testing "no UN statement: no automatic entry"
    (is (nil? (os/auto-entry {:item "Q5" :P571 [(t "1900-01-01")]})))))

(deftest a-citation-must-exist
  (let [ev {"Q9" {:item "Q9" :revision 7 :P571 [(t "1912-11-28")]}}]
    (is (= {:item "Q9" :path "P571" :year 1912 :time "1912-11-28" :precision 11 :revision 7}
           (select-keys (os/cite ev {:item "Q9" :path "P571" :year 1912}) [:item :path :year :time :precision :revision])))
    (is (nil? (os/cite ev {:item "Q9" :path "P571" :year 1913})))
    (is (nil? (os/cite ev {:item "Q8" :path "P571" :year 1912})))))

(def table (delay (os/table (geo/countries) (os/evidence) (os/reviewed))))

(deftest every-country-is-a-row-or-an-exclusion
  (let [{:keys [rows excluded]} @table]
    (is (= (set (geo/countries)) (into (set (keys rows)) (keys excluded))))
    (is (empty? (filter (set (keys rows)) (keys excluded))))
    (testing "every row carries its statement's exact value and revision"
      (is (every? #(and (:item %) (:path %) (:time %) (:precision %) (:revision %) (:why %)) (vals rows))))))

(deftest named-cases
  (let [entry #(get-in @table [:rows % :year])]
    (doseq [[iso y] {"EST" 1991 "LVA" 1991 "LTU" 1991 "DZA" 1962 "MAR" 1956 "TUN" 1956 "MDG" 1960
                     "LBY" 1951 "MMR" 1948 "KOR" 1948 "MNE" 2006 "CIV" 1960 "STP" 1975 "SYC" 1976
                     "VUT" 1980 "YEM" 1990 "DMA" 1978 "GRD" 1974 "CMR" 1960 "PNG" 1975 "SLB" 1978
                     "CZE" 1993 "SVK" 1993 "SDN" 1956 "SSD" 2011 "DEU" 1949 "SRB" 1992 "VNM" 1954
                     "ZWE" 1980 "TLS" 2002 "IND" 1947 "BLR" 1991 "UKR" 1991 "KAZ" 1991 "IDN" 1949 "SYR" 1946}]
      (is (= y (entry iso)) iso))
    (testing "continuing states are in by 1946"
      (doseq [iso ["RUS" "CHN" "JPN" "ITA" "ESP" "PRT" "ALB" "IRL" "NPL" "MNG" "TWN" "DNK" "OMN" "USA" "GBR" "FRA"]]
        (is (<= (entry iso) 1946) iso)))
    (testing "non-states and defunct states are excluded, not mapped"
      (doseq [iso ["NCL" "PSE" "SCG"]]
        (is (contains? (:excluded @table) iso) iso)))))

(deftest states-csv-has-the-catalogue-format
  (let [rows (os/states-rows {"AAA" {:year 1960} "BBB" {:year 1816}} 2026)]
    (is (= ["iso,from,to" "AAA,1960,2026" "BBB,1816,2026"] rows))))
