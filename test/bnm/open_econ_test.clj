(ns bnm.open-econ-test
  (:require [bnm.economic-events :as ee]
            [bnm.open-econ :as oe]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]))

(def xru-head
  "STRUCTURE,STRUCTURE_ID,ACTION,FREQ:Frequency,REF_AREA:Reference area,CURRENCY:Currency,COLLECTION:Collection,TIME_PERIOD:Time period or range,OBS_VALUE:Observation Value")

(defn- xru [& rows]
  (str/join "\n" (cons xru-head (for [[f a c coll t v] rows]
                                  (str "dataflow,BIS:WS_XRU(1.0),I," f ": x," a ": x," c ": x," coll ": x," t "," v)))))

(deftest bis-fx-reads-annual-averages-of-the-longest-series
  (let [fx (oe/bis-fx (oe/csv-maps (xru ["A" "IE" "EUR" "A" "1998" "0.9"] ["A" "IE" "EUR" "A" "1999" "0.94"]
                                        ["A" "IE" "IEP" "A" "1998" "0.7"]
                                        ["A" "IE" "EUR" "E" "1999" "1.0"] ["Q" "IE" "EUR" "A" "1999-Q1" "0.5"]
                                        ["A" "IE" "EUR" "A" "2000" ""])))]
    (is (= {"IRL" {1998 0.9 1999 0.94}} fx))))

(deftest the-recorded-fx-mappings
  (testing "a rate below 0.0001 is unknown: six decimals step it by whole percents"
    (is (= {"BRA" {1965 0.0022}} (oe/clean-fx {"BRA" {1963 0.000001 1964 0.000002 1965 0.0022}}))))
  (testing "Syria from 2011 is unknown: the BIS holds the 1988 peg"
    (is (= {"SYR" {2009 11.225 2010 11.225}} (oe/clean-fx {"SYR" {2009 11.225 2010 11.225 2011 11.225 2016 11.225}}))))
  (testing "a euro changeover in converted units is no crisis"
    (is (empty? (oe/currency-onsets {1997 0.84 1998 0.90 1999 0.94 2000 1.08 2001 1.12}))))
  (testing "Guinea-Bissau 1984-1995 is flagged"
    (is (= #{1984 1990 1995} (set (keep (fn [y] (when (oe/flagged? "GNB" y) y)) [1983 1984 1990 1995 1996]))))
    (is (not (oe/flagged? "SEN" 1990)))))

(deftest open-catalogue-rows
  (let [{:keys [events coverage gaps]}
        (oe/catalogue-rows {"currency_crisis" {"AAA" {2000 1.0 2001 1.05 2002 1.6 2003 1.7 2005 1.8 2006 1.9 2007 2.0}}
                            "inflation_crisis" {"AAA" {2000 5.0 2001 45.0 2002 60.0 2003 4.0}}})]
    (is (= [["currency_crisis" "AAA" (* 12 2002) 12] ["inflation_crisis" "AAA" (* 12 2001) 12]] events))
    (testing "coverage starts once the rule can read; gaps hold the years it cannot"
      (is (= [["currency_crisis" "AAA" (* 12 2002) (+ 11 (* 12 2007))] ["inflation_crisis" "AAA" (* 12 2001) (+ 11 (* 12 2003))]]
             coverage))
      (is (= [["currency_crisis" "AAA" (* 12 2004) (+ 11 (* 12 2006))]] gaps)))))

(deftest the-held-files-build-readable-catalogues
  (when (.exists (java.io.File. "data/raw/slow/bis/WS_XRU.zip"))
    (let [{:keys [events coverage gaps]} (oe/build)
          dir (str (System/getProperty "java.io.tmpdir") "/bnm-open-econ-" (System/currentTimeMillis))
          w (fn [suffix header rows] (let [p (str dir suffix)] (spit p (apply str header "\n" (map #(str (str/join "," %) "\n") rows))) p))
          cats ((requiring-resolve 'bnm.economic-events/read-catalogues)
                (w "-ev.csv" "kind,iso,month,busy" events) (w "-cov.csv" "kind,iso,from,through" coverage)
                (w "-gaps.csv" "kind,iso,from,through" gaps))]
      (is (seq (get-in cats ["currency_crisis" :onsets "ARG"])))
      (is (nil? (get-in cats ["currency_crisis" :from "ECU"])) "no BIS rate for Ecuador")
      (is (< (get-in cats ["currency_crisis" :through "SYR"]) (* 12 2011)) "Syria ends before 2011")
      (is (seq (get-in cats ["currency_crisis" :gaps "ZWE"])) "Zimbabwe's missing years are gaps")
      (is (not-any? (fn [[k u m]] (and (= k "currency_crisis") (#{"CYP" "IRL" "LVA" "MLT"} u) (#{1999 2008 2014} (quot m 12)))) events)
          "no euro-changeover onsets"))))

(deftest growth-collapse-rows
  ;; Maddison/WDI levels: covered from 16 years after the first, a year the
  ;; rule cannot read (its level or the year before's missing, or fewer than
  ;; fifteen growth years in the twenty before) a gap
  (let [steady (into {} (for [y (range 1950 1980)] [y (Math/pow 1.02 (- y 1950))]))
        levels (-> steady (assoc 1975 (* 0.8 (steady 1974))) (dissoc 1978))
        {:keys [events coverage gaps]} (oe/catalogue-rows {"growth_collapse" {"AAA" levels}})]
    (is (= [["growth_collapse" "AAA" (* 12 1975) 12]] events))
    (is (= [["growth_collapse" "AAA" (* 12 1966) (+ 11 (* 12 1979))]] coverage))
    (is (= [["growth_collapse" "AAA" (* 12 1978) (+ 11 (* 12 1979))]] gaps))
    (is (= #{1978 1979} (ee/growth-unknown (set (keys levels)) 1966)))))

(deftest bis-availability-is-the-unit's-own
  ;; an annual value from monthly BIS data is out at its December plus the
  ;; unit's ragged edge in the download (download month less its last
  ;; month), at least one; a unit past the cap has stopped and keeps one
  (let [m (fn [y mo] (+ (* 12 y) (dec mo)))
        download (m 2026 10)]
    (is (= {"AAA" 1 "BBB" 3 "CCC" 1} (oe/unit-lags {"AAA" (m 2026 9) "BBB" (m 2026 7) "CCC" (m 2019 5)} download 12)))
    (is (= "2002-03-31" (oe/annual-known 2001 3)))
    (is (= "2002-01-31" (oe/annual-known 2001 1)))
    (testing "an annual-only unit is dated by its last annual value's December"
      (is (= {"DDD" 10} (oe/unit-lags {"DDD" (m 2025 12)} download 12))))))

(deftest write-tsv-writes-rows-and-counts
  (let [f (str (System/getProperty "java.io.tmpdir") "/bnm-wtsv-" (System/currentTimeMillis) "/x.tsv")]
    (is (= 2 (oe/write-tsv! f [["a" "1"] ["b" "2"]])))
    (is (= "a\t1\nb\t2\n" (slurp f)))))

(deftest bis-missing-markers-read-as-missing
  ;; BIS writes NaN where a wartime observation is missing (WS_LONG_CPI
  ;; Belgium 1915-1920); a NaN read as a number reached the open series and
  ;; the growth_collapse posterior (open world, 1916)
  (is (nil? (oe/obs {"OBS_VALUE:Observation Value" "NaN"})))
  (is (nil? (oe/obs {"OBS_VALUE:Observation Value" "Infinity"})))
  (is (nil? (oe/obs {"OBS_VALUE:Observation Value" ""})))
  (is (= 1.5 (oe/obs {"OBS_VALUE:Observation Value" "1.5"})))
  (is (= {"IRL" {1998 0.9}}
         (oe/bis-fx (oe/csv-maps (xru ["A" "IE" "EUR" "A" "1998" "0.9"] ["A" "IE" "EUR" "A" "1999" "NaN"])))))
  (let [cpi-head "STRUCTURE,STRUCTURE_ID,ACTION,FREQ:Frequency,REF_AREA:Reference area,UNIT_MEASURE:Unit,TIME_PERIOD:Time period or range,OBS_VALUE:Observation Value"
        cpi (str/join "\n" (cons cpi-head (for [[y v] [["1914" "0.0"] ["1915" "NaN"] ["1921" "-12.3"]]]
                                            (str "dataflow,BIS:WS_LONG_CPI(1.0),I,A: x,BE: x,771: x," y "," v))))]
    (is (= {"BEL" {1914 0.0 1921 -12.3}} (oe/bis-cpi (oe/csv-maps cpi))))))
