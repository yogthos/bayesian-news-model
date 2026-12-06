(ns bnm.releases-test
  "bnm-56c.23: each annual source read no later than its releases allow."
  (:require [bnm.releases :as rel]
            [clojure.string :as str]
            [clojure.test :refer [deftest is]]))

(def dec2014 (+ 11 (* 12 2014)))

(deftest the-latest-year-each-source-had-published
  (let [rs (rel/read-releases)]
    (is (= 2010 (rel/published rs "maddison" dec2014)) "MPD 2013 to 2010; MPD 2018 not out")
    (is (= 2007 (rel/published rs "nmc" dec2014)) "NMC 4.0 to 2007; 5.0 came in 2017")
    (is (= 2011 (rel/published rs "pwt" dec2014)) "PWT 8.0 to 2011; 9.0 came in June 2016")
    (is (= 2014 (rel/published rs "pwt" (+ 5 (* 12 2016)))) "9.0 in June 2016")
    (is (= 2011 (rel/published rs "pwt" (+ 4 (* 12 2016)))) "not in May")
    (is (nil? (rel/published rs "nmc" (* 12 1990))) "before the first tabulated release: nil")
    (is (= (+ 6 (* 12 2013)) (rel/introduced rs "pwt" "labsh")) "labour's share from PWT 8.0, July 2013")
    (is (= (+ 3 (* 12 2019)) (rel/introduced rs "pwt" "irr")) "irr from PWT 9.1, April 2019: 9.0 has no irr column")))

(deftest a-year-is-read-no-later-than-published
  (let [rs (rel/read-releases)]
    (is (= 2010 (rel/read-year rs "maddison" dec2014 2012)) "the fixed offset's 2012 was not out")
    (is (= 2018 (rel/read-year rs "maddison" (+ 11 (* 12 2020)) 2018)) "already published: the offset stands")
    (is (= 1988 (rel/read-year rs "nmc" (+ 11 (* 12 1990)) 1988)) "before the table: the offset")))

(deftest first-release-is-the-month-a-year-was-first-published
  (let [rs (rel/read-releases)
        m (fn [y mo] (+ (* 12 y) (dec mo)))]
    ;; IRR (PIT 3, bnm-7yg.8.3.3, audit 6): QJE Feb 2004 to 2001, Sep 2008 to
    ;; 2007, Nov 2011 to 2010, Oct 2017 to 2016, Mar 2022 to 2019, Oct 2026 to 2025
    (is (= (m 2004 2) (rel/first-release rs "irr" 1990)))
    (is (= (m 2008 9) (rel/first-release rs "irr" 2002)))
    (is (= (m 2017 10) (rel/first-release rs "irr" 2011)))
    (is (= (m 2026 10) (rel/first-release rs "irr" 2025)))
    (is (nil? (rel/first-release rs "irr" 2026)) "not yet published")
    (is (nil? (rel/first-release rs "nobody" 2000)))))

(deftest strict-releases-read-nothing-before-a-sources-first-release
  ;; PIT 5 (bnm-7yg.8.3.5, audit 13): before NMC 1.0 (April 1993) nothing of
  ;; NMC was published, so under `strict` no year is read
  (let [rs (rel/strict (rel/read-releases))]
    (is (nil? (rel/read-year rs "nmc" (+ 11 (* 12 1990)) 1988)))
    (is (= 1985 (rel/read-year rs "nmc" (+ 11 (* 12 1993)) 1992)) "after 1.0: its last year")
    (is (= 2010 (rel/read-year rs "maddison" dec2014 2012)) "otherwise as before")
    (is (= (rel/published (rel/read-releases) "pwt" dec2014) (rel/published rs "pwt" dec2014)))))

(deftest nmc-7-is-held-and-read
  ;; review 2 December 2026: NMC 7.0 (June 2026, through 2022) is held as an
  ;; edition (data/raw/vintages/cow-nmc/7.0)
  (let [rs (rel/read-releases)
        t (+ (* 12 2027) 0)]
    (is (= 2022 (rel/published rs "nmc" t)))
    (is (= 2016 (rel/published rs "nmc" (+ 4 (* 12 2026)))) "May 2026: 6.0")
    (is (= (+ 5 (* 12 2026)) (rel/first-release rs "nmc" 2020)))))

(defn- tsv-rows [f]
  (let [[h & ls] (str/split-lines (slurp f)) ks (str/split h #"\t")]
    (map #(zipmap ks (str/split % #"\t" -1)) ls)))

(deftest the-release-table-and-the-held-editions-agree
  ;; bnm-7yg.8.3.6: releases.tsv is the one authority for when an edition
  ;; came out; a release naming its held edition (the vintage column) must
  ;; carry the edition's month, and a column it says it introduced must first
  ;; appear in that edition's data (PWT 9.0 was said to add irr; 9.1 did)
  (let [dir "data/raw/vintages"]
    (if-not (.exists (java.io.File. (str dir "/MANIFEST.tsv")))
      (println "skipped: no" dir)
      (let [man (into {} (for [r (tsv-rows (str dir "/MANIFEST.tsv"))] [(str (r "source") "/" (r "version")) r]))
            cols (fn [path] (let [f (java.io.File. (str dir "/" path "/tidy.tsv"))]
                              (when (.exists f)
                                (let [[h & ls] (str/split-lines (slurp f)) hs (set (str/split h #"\t"))]
                                  (if (hs "variable") (set (map #(nth (str/split % #"\t") 2) ls)) hs)))))]
        (doseq [r (tsv-rows "resources/bnm/releases.tsv")
                :let [v (r "vintage")] :when (seq v)
                :let [m (man v)]]
          (is (some? m) (str v " is in the manifest"))
          (when (.exists (java.io.File. (str dir "/" v)))
            (is (not= "n" (str/trim (r "held"))) (str v " is on disk, so held")))
          (when m
            (is (= (r "published") (str/replace (m "published") "~" "")) (str v ": one month for one edition"))
            ;; only the columns the extracts carry can be checked
            (doseq [c (remove str/blank? (str/split (r "adds") #","))
                    :when (some #(contains? (or (cols (get % "path")) #{}) c) (vals man))]
              (is (contains? (or (cols (m "path")) #{c}) c) (str v " holds the " c " it introduced"))
              (let [earlier (for [r2 (tsv-rows "resources/bnm/releases.tsv")
                                  :when (and (= (r2 "source") (r "source")) (seq (r2 "vintage"))
                                             (neg? (compare (r2 "published") (r "published"))))
                                  :let [cs (some-> (man (r2 "vintage")) (get "path") cols)] :when cs]
                              [(r2 "release") (contains? cs c)])]
                (is (not-any? second earlier) (str c " in no edition before " v))))))))))
