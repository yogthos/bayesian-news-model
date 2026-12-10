(ns bnm.input-diff-test
  "Two editions of a series.tsv-form input, compared from the data alone:
  rows added and removed, values revised, availability moved, per variable
  and per unit."
  (:require [bnm.input-diff :as d]
            [clojure.test :refer [deftest is testing]]))

(def old-lines ["AAA\tv/x\tm\t2026-09-30\t2026-10-31\t1.0"
                "AAA\tv/x\tm\t2026-10-31\t2026-11-30\t2.0"
                "BBB\tv/x\tm\t2026-10-31\t2026-11-30\t5.0"
                "BBB\tv/y\ta\t2025-12-31\t2026-03-31\t7.0"
                "junk line"])

(def new-lines ["AAA\tv/x\tm\t2026-09-30\t2026-10-31\t1.5"
                "AAA\tv/x\tm\t2026-10-31\t2026-11-30\t2.0"
                "AAA\tv/x\tm\t2026-11-30\t2026-12-31\t4.0"
                "BBB\tv/y\ta\t2025-12-31\t2026-05-31\t7.0"])

(deftest editions-compare-by-variable
  (let [r (d/diff (d/rows old-lines) (d/rows new-lines))]
    (testing "v/x: one added (AAA's November), one removed (BBB's October), one revised"
      (is (= {:added 1 :removed 1 :revised 1 :avail-moved 0 :units-added #{"AAA"}}
             (select-keys (get-in r [:vars "v/x"]) [:added :removed :revised :avail-moved :units-added])))
      (is (= 0.5 (get-in r [:vars "v/x" :revised-max])) "relative change 1.0 -> 1.5")
      (is (= 1.0 (get-in r [:vars "v/x" :new-median])) "AAA's new value against its last old one: 2.0 -> 4.0"))
    (testing "v/y: availability moved two months later, value unchanged"
      (is (= {:added 0 :removed 0 :revised 0 :avail-moved 1}
             (select-keys (get-in r [:vars "v/y"]) [:added :removed :revised :avail-moved])))
      (is (= {["BBB" "v/y"] {2 1}} (:shifts r))))))

(deftest identical-editions-differ-in-nothing
  (let [r (d/diff (d/rows old-lines) (d/rows old-lines))]
    (is (empty? (:vars r)))
    (is (empty? (:shifts r)))))

(deftest month-shifts-span-years
  (is (= 14 (d/month-shift "2025-12-31" "2027-02-28"))))
