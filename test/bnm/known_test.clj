(ns bnm.known-test
  (:require [bnm.known :as kn]
            [clojure.test :refer [deftest is testing]]))

(defn- m [y mo] (+ (* 12 y) (dec mo)))

(def rels
  {"mad" [{:release "1982" :published (m 1982 12) :last-year 1979 :adds #{} :units #{"USA" "FRA"}}
          {:release "1995" :published (m 1995 12) :last-year 1992 :adds #{}}
          {:release "2026" :published (m 2026 6) :last-year 2024 :adds #{} :held false}]
   "pwt" [{:release "8.0" :published (m 2013 7) :last-year 2011 :adds #{"labsh"}}]})

(deftest a-release-counts-only-for-the-units-it-covers
  (is (= 1979 (kn/published rels "mad" "USA" (m 1990 1))))
  (is (nil? (kn/published rels "mad" "NGA" (m 1990 1))) "NGA is not in the 1982 book")
  (is (= 1992 (kn/published rels "mad" "NGA" (m 1996 1))))
  (is (nil? (kn/published rels "nope" "USA" (m 1996 1)))))

(deftest a-release-not-held-on-disk-is-not-read
  (is (= 1992 (kn/published rels "mad" "USA" (m 2027 1))) "2026 is listed but not held"))

(deftest read-year-is-strict-and-per-unit
  (is (= 1979 (kn/read-year rels "mad" "USA" (m 1990 1) 1988)))
  (is (nil? (kn/read-year rels "mad" "NGA" (m 1990 1) 1988)) "nothing published for NGA yet")
  (is (= 1990 (kn/read-year rels "mad" "NGA" (m 1996 1) 1990)) "no later than wanted"))

(deftest first-release-of-a-unit's-year
  (is (= (m 1982 12) (kn/first-release rels "mad" "FRA" 1970)))
  (is (= (m 1995 12) (kn/first-release rels "mad" "NGA" 1970)) "NGA's 1970 first in 1995")
  (is (nil? (kn/first-release rels "mad" "NGA" 2000)) "2026 not held")
  (testing "a column waits for the release introducing it"
    (is (= (m 2013 7) (kn/first-release rels "pwt" "USA" 1990 "labsh")))
    (is (nil? (kn/first-release rels "pwt" "USA" 1990 "irr")))))

(deftest as-of-reads-the-newest-vintage-published-holding-the-unit
  (let [store (kn/vintages
               [{:vintage "1982" :published (m 1982 12) :rows {"USA" {1978 10.0 1979 11.0}}}
                {:vintage "1995" :published (m 1995 12) :rows {"USA" {1978 10.5 1979 11.5} "NGA" {1979 2.0}}}])]
    (is (nil? (kn/as-of store "USA" (m 1982 11))))
    (is (= {1978 10.0 1979 11.0} (:series (kn/as-of store "USA" (m 1990 1)))))
    (is (= "1982" (:vintage (kn/as-of store "USA" (m 1990 1)))))
    (is (nil? (kn/as-of store "NGA" (m 1990 1))) "NGA first appears in 1995")
    (is (= {1978 10.5 1979 11.5} (:series (kn/as-of store "USA" (m 1996 1)))) "one vintage, never mixed")))

(deftest a-unit's-own-publication-lag-from-a-download's-ragged-edge
  ;; downloaded in October 2026; each unit's last period was out by then, so
  ;; its lag is no more than the download less that period's month, and no
  ;; less than the source's; a unit stopped for more than a year past the
  ;; source's lag is discontinued, its history at the source's lag
  (let [lags (kn/ragged-lags {"A" (m 2026 6) "B" (m 2026 3) "C" (m 2025 12) "D" (m 2017 12)} (m 2026 10) 4 12)]
    (is (= 4 (lags "A")) "the source's lag")
    (is (= 7 (lags "B")) "Q1 out by October, Q2 not: at most 7 months")
    (is (= 10 (lags "C")))
    (is (= 4 (lags "D")) "discontinued")
    (is (nil? (lags "E")))))

(deftest the-release-table-reads-coverage-and-holding
  (let [rs (kn/read-releases)]
    (is (every? :held (rs "nmc")) "NMC 7.0 is held (data/raw/vintages/cow-nmc/7.0)")
    (is (every? (comp nil? :units) (rs "maddison")) "a blank units column: every unit")
    (is (= 2022 (kn/published rs "nmc" "USA" (m 2027 1))))))

(deftest an-edition-newer-than-the-file-on-disk-is-kept
  ;; review 2 December 2026: NMC 7.0 (2026) was dropped as newer than 6.0
  (let [st (kn/with-current [{:vintage "4.0" :published (m 2010 6) :rows {"A" {2007 1.0}}}
                             {:vintage "6.0 copy" :published (m 2021 7) :rows {"A" {2016 9.0}}}
                             {:vintage "7.0" :published (m 2026 6) :rows {"A" {2022 3.0}}}]
                            (m 2021 7) {"A" {2016 2.0}})]
    (is (= ["4.0" "on disk" "7.0"] (map :vintage st)) "the same month's edition is the file")
    (is (= "on disk" (:vintage (kn/as-of st "A" (m 2025 1)))))
    (is (= "7.0" (:vintage (kn/as-of st "A" (m 2026 6)))))))

(deftest a-file-reads-no-release-after-its-own
  (let [rs (kn/through-release rels "mad" "1995")]
    (is (= 1992 (kn/published rs "mad" "USA" (m 2027 1))))
    (is (= [true true false] (map #(not (false? (:held %))) (rs "mad"))))
    (is (= (rels "pwt") (rs "pwt")))))

(deftest a-backcast-column-reads-nothing-before-its-source-was-public
  (let [fp {"vdem" (m 2016 1) "wid" (m 2017 1)}
        names [:polyarchy :growth :top10]
        sources {:polyarchy "vdem" :top10 "wid"}]
    (is (= [nil 2.0 nil] (kn/mask-backcast names sources fp (m 2010 12) [1.0 2.0 3.0])))
    (is (= [1.0 2.0 nil] (kn/mask-backcast names sources fp (m 2016 6) [1.0 2.0 3.0])))
    (is (= [1.0 2.0 3.0] (kn/mask-backcast names sources fp (m 2017 1) [1.0 2.0 3.0])))
    (is (= [1.0 2.0 3.0] (kn/mask-backcast names sources nil (m 2010 1) [1.0 2.0 3.0])) "no table: nothing masked")))

(deftest the-first-public-table-reads
  (let [fp (kn/read-first-public)]
    (is (= (m 2016 1) (fp "vdem")))
    (is (= (m 2016 10) (fp "jst")))))

(deftest a-mask-refuses-a-row-of-another-width
  (is (thrown? Exception (kn/mask-backcast [:a :b] {} {"x" 1} 0 [1.0]))))

(deftest vintages-read-from-a-manifest-and-tidy-files
  (let [dir (doto (java.io.File/createTempFile "vint" "") (.delete) (.mkdirs))
        f (fn [p s] (let [x (java.io.File. dir p)] (.mkdirs (.getParentFile x)) (spit x s)))]
    (f "MANIFEST.tsv" "source\tversion\tpublished\tpath\tcountries\tyears\tfiles\tnotes\nmad\t1995\t1995-12\tmad/1995\t\t\t\t\nmad\t2001\t2001-12\tmad/2001\t\t\t\t\npwt\t5.6\t1995-01\tpwt/5.6\t\t\t\t\n")
    (f "mad/1995/tidy.tsv" "iso3\tyear\tgdppc\tpop\nUSA\t1990\t20000\t250\nUSA\t1991\t\t251\n")
    (f "mad/2001/tidy.tsv" "iso3\tyear\tgdppc\tpop\nUSA\t1990\t21000\t250\nNGA\t1990\t1000\t90\n")
    (f "pwt/5.6/tidy.tsv" "iso3\tyear\tvariable\tvalue\nUSA\t1990\tcsh_i\t0.2\n")
    (let [g (kn/read-vintages (.getPath dir) "mad" "gdppc")
          p (kn/read-vintages (.getPath dir) "pwt" "csh_i")]
      (is (= ["1995" "2001"] (mapv :vintage g)))
      (is (= {1990 20000.0} (:series (kn/as-of g "USA" (m 1996 1)))) "blank cells are not values")
      (is (nil? (kn/as-of g "NGA" (m 1996 1))))
      (is (= {1990 1000.0} (:series (kn/as-of g "NGA" (m 2002 1)))))
      (is (= {1990 0.2} (:series (kn/as-of p "USA" (m 1995 1))))))))

(deftest a-catalogue-as-of-its-editions
  ;; bnm-7yg.8.3.6: an onset of the final catalogue is known once the first
  ;; edition listing it (within a year) is out, and its lag has passed; one an
  ;; old edition listed and a later one dropped is known between the two
  (let [eds [{:published (m 2008 10) :onsets {"A" #{1990} "B" #{1995}}}
             {:published (m 2012 6) :onsets {"A" #{1990 2008}}}]
        final {"A" (sorted-set (* 12 1991) (* 12 2008) (* 12 2015))}
        f (kn/catalogue-as-of final eds 18 {:first-listed-as-known true})]
    (is (= [(* 12 1991)] (f "A" (m 2009 1))) "1991 matches the 2008 edition's 1990")
    (is (= [(* 12 1991) (* 12 2008)] (f "A" (m 2012 6))) "2008 listed from June 2012")
    (is (= [(* 12 1991) (* 12 2008)] (f "A" (m 2016 1))) "2015 in no edition")
    (is (= [(* 12 1995)] (f "B" (m 2009 1))) "B 1995: listed in 2008")
    (is (= [] (f "B" (m 2012 6))) "dropped by the 2012 edition")
    (testing "editions before the first: as if known at the lag (backcast allowed)"
      (is (= [(* 12 1991)] (f "A" (+ 18 (* 12 1991))))))
    (testing "excluding backcasts: nothing before the first edition"
      (let [g (kn/catalogue-as-of final eds 18 {})]
        (is (= [] (g "A" (m 2000 1))))
        (is (= [(* 12 1991)] (g "A" (m 2008 10))))))))

(deftest each-source's-first-edition-is-its-own
  (let [eds [{:source "lv" :published (m 2008 10) :onsets {"A" #{1990}}}
             {:source "rr" :published (m 2009 9) :onsets {"A" #{1931}}}
             {:source "lv" :published (m 2026 5) :onsets {"A" #{1990 2015}}}]
        final {"A" (sorted-set (* 12 1931) (* 12 1990) (* 12 2015))}
        f (kn/catalogue-as-of final eds 18 {:first-listed-as-known true})]
    (is (= [(* 12 1931) (* 12 1990)] (f "A" (m 2000 1))) "RR's first edition, as if known; LV's too")
    (is (= [(* 12 1931) (* 12 1990)] (f "A" (m 2025 12))) "2015 first in LV 2026")
    (is (= [(* 12 1931) (* 12 1990) (* 12 2015)] (f "A" (m 2026 5))))
    (testing "an LV onset an RR edition does not list is not dropped by it"
      (let [g (kn/catalogue-as-of {} eds 18 {:first-listed-as-known true})]
        (is (= [(* 12 1990)] (filter #(= % (* 12 1990)) (g "A" (m 2010 1)))))))))

(deftest an-edition-table-reads-as-a-vintage-store
  (let [f (java.io.File/createTempFile "eds" ".tsv")]
    (spit f "edition\tiso3\tyear\tvalue\n2002-04\tAAA\t2000\t1.5\n2002-04\tAAA\t2001\t\n2003-04\tAAA\t2001\t2.5\n")
    (let [st (kn/read-edition-table (.getPath f))]
      (is (= ["2002-04" "2003-04"] (mapv :vintage st)))
      (is (= {2000 1.5} (:series (kn/as-of st "AAA" (m 2002 12)))) "a blank is not a value")
      (is (= {2001 2.5} (:series (kn/as-of st "AAA" (m 2003 4))))))))
