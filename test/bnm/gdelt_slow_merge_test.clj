(ns bnm.gdelt-slow-merge-test
  "GDELT's rows of the slow layer are replaced by a new build's, and every
  other row is kept; each file stays in byte order."
  (:require [bnm.gdelt-slow-merge :as sm]
            [clojure.test :refer [deftest is]]))

(def ^:private old
  {"series.tsv" ["ABW\tclimate/co2\ta\t1927-12-31\t1928-09-30\t0"
                 "AFG\tpolitics/coercion\tm\t2026-09-30\t2026-10-01\t1.5"
                 "AFG\tpolitics/geopolitical_risk\tm\t2026-09-30\t2026-10-01\t3"
                 "AFG\tpolitics/protest\tm\t2026-09-30\t2026-10-01\t2"]
   "variables.tsv" ["politics/coercion\tpolitics\tlog1p\tm\tGDELT via bnm bins\tcoercion"
                    "politics/geopolitical_risk\tpolitics\tlog\tm\tCaldara\tGPR"
                    "politics/protest\tpolitics\tlog1p\tm\tGDELT via bnm bins\tprotest"]
   "events.tsv" ["coup\tAFG\t2021-08-15\tx\t2021-08-31\t2021-09-30"
                 "protest_surge\tAFG\t2026-01-01\tGDELT surge\t2026-01-31\t2026-02-01"]
   "coverage.tsv" ["coup\t2026-01" "protest_surge\t2026-10" "violence_surge\t2026-10"]})

(def ^:private new
  {"series.tsv" ["AFG\tpolitics/coercion\tm\t2026-09-30\t2026-10-01\t1.5"
                 "AFG\tpolitics/coercion\tm\t2026-10-31\t2026-11-01\t1"
                 "AFG\tpolitics/protest\tm\t2026-09-30\t2026-10-01\t2"]
   "variables.tsv" ["politics/coercion\tpolitics\tlog1p\tm\tGDELT via bnm bins\tcoercion"
                    "politics/protest\tpolitics\tlog1p\tm\tGDELT via bnm bins\tprotest"]
   "events.tsv" ["violence_surge\tAFG\t2026-10-01\tGDELT surge\t2026-10-31\t2026-11-01"]
   "coverage.tsv" ["protest_surge\t2026-11" "violence_surge\t2026-11"]})

(deftest gdelt-rows-are-replaced-and-the-rest-kept
  (let [m (sm/merge-slow old new)]
    (is (= ["ABW\tclimate/co2\ta\t1927-12-31\t1928-09-30\t0"
            "AFG\tpolitics/coercion\tm\t2026-09-30\t2026-10-01\t1.5"
            "AFG\tpolitics/coercion\tm\t2026-10-31\t2026-11-01\t1"
            "AFG\tpolitics/geopolitical_risk\tm\t2026-09-30\t2026-10-01\t3"
            "AFG\tpolitics/protest\tm\t2026-09-30\t2026-10-01\t2"]
           (m "series.tsv")) "a politics variable GDELT does not build is kept")
    (is (= (old "variables.tsv") (m "variables.tsv")))
    (is (= ["coup\tAFG\t2021-08-15\tx\t2021-08-31\t2021-09-30"
            "violence_surge\tAFG\t2026-10-01\tGDELT surge\t2026-10-31\t2026-11-01"]
           (m "events.tsv")) "a surge kind's old events go even when it has none now")
    (is (= ["coup\t2026-01" "protest_surge\t2026-11" "violence_surge\t2026-11"] (m "coverage.tsv")))))

(deftest a-new-build-must-cover-what-it-replaces
  (is (thrown-with-msg? Exception #"politics/protest"
        (sm/merge-slow old (update new "variables.tsv" #(vec (take 1 %)))))
      "a GDELT variable the old layer has and the new build lacks is refused"))
