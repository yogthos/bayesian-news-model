(ns bnm.releases-test
  "bnm-56c.23: each annual source read no later than its releases allow."
  (:require [bnm.releases :as rel]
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
    (is (= (+ 5 (* 12 2016)) (rel/introduced rs "pwt" "irr")))))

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

(deftest a-release-listed-but-not-held-is-not-read
  ;; bnm-7yg.8.3.6: NMC 7.0 (June 2026, through 2022) is not on disk; its
  ;; file ends in 2016, so reading 2022 read nothing at live origins
  (let [rs (rel/read-releases)
        t (+ (* 12 2027) 0)]
    (is (= 2016 (rel/published rs "nmc" t)))
    (is (= 2016 (rel/read-year rs "nmc" t 2025)))
    (is (nil? (rel/first-release rs "nmc" 2020)))))
