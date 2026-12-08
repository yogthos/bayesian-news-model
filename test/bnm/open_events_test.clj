(ns bnm.open-events-test
  (:require [bnm.open-events :as oe]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]))

(def entries {"AAA" 1946 "BBB" 1960 "RUS" 1945 "YEM" 1990 "EST" 1991})

(def table
  {:ucdp-codes {"1" {:unit "AAA"} "2" {:unit "BBB"} "365" {:unit "RUS"}
                "678" {:unit "YEM" :from 1990 :before "North Yemen"} "817" {:exclude "South Vietnam"}}
   :cline-codes {"1" {:unit "AAA"} "315" {:exclude "Czechoslovakia"}}
   :ucdp-conflicts {"210/365" {:exclude "Estonia under the USSR"}}})

(defn- acd [m]
  (merge {"conflict_id" "9" "gwno_loc" "1" "year" "1970" "intensity_level" "1" "type_of_conflict" "3"
          "start_date2" "1970-03-04" "start_prec2" "1"} m))

(deftest csv-rows-reads-quoted-fields
  (is (= [["a" "b,c" "d\"e"] ["x" "line\nbreak" ""]]
         (oe/csv-rows "a,\"b,c\",\"d\"\"e\"\r\nx,\"line\nbreak\",\n"))))

(deftest assign-follows-the-table
  (is (= {:unit "AAA"} (oe/assign table :ucdp "1" "9" 1970 entries)))
  (testing "a code before its unit's polity is excluded with the table's reason"
    (is (= {:exclude "North Yemen"} (oe/assign table :ucdp "678" "9" 1985 entries)))
    (is (= {:unit "YEM"} (oe/assign table :ucdp "678" "9" 1994 entries))))
  (testing "a conflict override wins over the code"
    (is (= {:exclude "Estonia under the USSR"} (oe/assign table :ucdp "365" "210" 1946 entries)))
    (is (= {:unit "RUS"} (oe/assign table :ucdp "365" "401" 1994 entries))))
  (testing "events before the unit's entry year are excluded"
    (is (:exclude (oe/assign table :ucdp "2" "9" 1955 entries)))
    (is (= {:unit "BBB"} (oe/assign table :ucdp "2" "9" 1960 entries))))
  (testing "a unit with no entry row is not a state"
    (is (:exclude (oe/assign table :ucdp "1" "9" 1970 (dissoc entries "AAA")))))
  (testing "an unknown code is an error, never a guess"
    (is (thrown? clojure.lang.ExceptionInfo (oe/assign table :ucdp "999" "9" 1970 entries)))))

(deftest ucdp-onsets
  (let [{:keys [events excluded]}
        (oe/ucdp-events [(acd {})
                         (acd {"conflict_id" "8" "start_date2" "1971-01-01" "start_prec2" "6" "year" "1971"})
                         (acd {"conflict_id" "7" "gwno_loc" "1, 2" "year" "1972" "start_date2" "1972-05-01"
                               "intensity_level" "2"})
                         (acd {"conflict_id" "7" "gwno_loc" "1, 2" "year" "1973" "start_date2" "1972-05-01"
                               "intensity_level" "2"})
                         (acd {"conflict_id" "6" "gwno_loc" "817" "year" "1965" "start_date2" "1965-01-01"})]
                        table entries)]
    (testing "an exact start is dated; a start known only to the year is its year"
      (is (some #{["conflict_onset" "AAA" "1970-03-04" "conflict 9 type 3" "1970-03-04" "1970-03-04"]} events))
      (is (some #{["conflict_onset" "AAA" "1971-01-01" "conflict 8 type 3" "1971-12-31" "1972-06-30"]} events)))
    (testing "every location is a unit; a war onset is the first war year of a run"
      (is (some #{["conflict_onset" "BBB" "1972-05-01" "conflict 7 type 3" "1972-05-01" "1972-05-01"]} events))
      (is (= [["war_onset" "AAA" "1972-01-01" "conflict 7 reaches 1000 deaths" "1972-12-31" "1973-06-30"]]
             (filter (comp #{["war_onset" "AAA"]} #(subvec % 0 2)) events))))
    (testing "exclusions are logged with their reason"
      (is (= [["ucdp" "6" "817" 1965 "South Vietnam"]] (mapv (juxt :source :id :code :year :why) excluded))))))

(deftest a-war-run-that-straddles-entry-has-no-onset-at-entry
  (let [{:keys [events excluded]}
        (oe/ucdp-events [(acd {"conflict_id" "5" "gwno_loc" "2" "year" "1958" "start_date2" "1958-01-01" "intensity_level" "2"})
                         (acd {"conflict_id" "5" "gwno_loc" "2" "year" "1959" "start_date2" "1958-01-01" "intensity_level" "2"})
                         (acd {"conflict_id" "5" "gwno_loc" "2" "year" "1960" "start_date2" "1958-01-01" "intensity_level" "2"})]
                        table entries)]
    (is (empty? (filter #(= "war_onset" (first %)) events)))
    (is (some #(= "BBB enters 1960" (:why %)) excluded))))

(deftest cline-onsets
  (let [{:keys [events excluded]}
        (oe/cline-events [{"cowcode" "1" "coup_id" "11" "year" "1975" "month" "4" "event_type" "coup"}
                          {"cowcode" "1" "coup_id" "12" "year" "1976" "month" "-99" "event_type" "attempted coup"}
                          {"cowcode" "1" "coup_id" "13" "year" "1977" "month" "2" "event_type" "conspiracy"}
                          {"cowcode" "315" "coup_id" "14" "year" "1968" "month" "8" "event_type" "coup"}]
                         table entries)]
    (is (= [["coup" "AAA" "1975-04-01" "coup 11" "1975-04-01" "1975-04-01"]
            ["coup" "AAA" "1976-07-01" "attempted coup 12" "1976-07-01" "1976-07-01"]]
           events))
    (is (= [["cline" "14" "315" 1968 "Czechoslovakia"]] (mapv (juxt :source :id :code :year :why) excluded)))))

(deftest the-held-files-are-fully-assigned
  ;; reads the held UCDP and Cline files, which CI does not have
  (when (.exists (java.io.File. "data/raw/slow/ucdp/acd.zip"))
  (testing "every code in the held UCDP and Cline files has a row, and every event is assigned or excluded"
    (let [{:keys [events excluded]} (oe/build)]
      (is (pos? (count events)))
      (is (every? :why excluded))
      (testing "no assigned event precedes its unit's entry"
        (let [entry (oe/entries)]
          (is (empty? (remove (fn [[_ u d]] (<= (entry u) (parse-long (subs d 0 4)))) events)))))
      (testing "the named cases"
        (let [units-of (fn [pred] (set (map second (filter pred events))))]
          (is (empty? (units-of #(and (= "VNM" (second %)) (= "coup" (first %)) (< (parse-long (subs (nth % 2) 0 4)) 1976)))))
          (is (contains? (units-of #(= "CIV" (second %))) "CIV"))
          (testing "the 1991 Yugoslav wars are the new states'"
            (is (some (fn [[k u d desc]] (and (= [k u] ["conflict_onset" "HRV"]) (str/starts-with? d "1991") (str/includes? desc "conflict 385 "))) events))
            (is (some (fn [[k u d]] (and (= [k u] ["conflict_onset" "SVN"]) (str/starts-with? d "1991"))) events)))
          (is (not-any? (fn [[_ u d]] (and (#{"EST" "LVA" "LTU" "UKR" "RUS"} u) (str/starts-with? d "1946"))) events))))))))
