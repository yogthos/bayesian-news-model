(ns bnm.gdelt-snapshot-test
  "A month of GDELT daily exports is complete only when every UTC day's file
  is held, fetched after the day closed, and matches the MD5 GDELT
  publishes; a missing day is never a zero-event day."
  (:require [bnm.gdelt-snapshot :as gs]
            [clojure.test :refer [deftest is testing]]))

(deftest md5sums-are-read-for-daily-exports-only
  (is (= {"20261130.export.CSV.zip" "e9a2c302799612498cb811927bcefdab"
          "20261201.export.CSV.zip" "cebf51b921102ecce7f6e8556472140d"}
         (gs/parse-md5sums (str "f6fcb7e955e35f93c9dae427c07b545d  GDELT.MASTERREDUCEDV2.1979-2013.zip\n"
                                "7fb1b6ff781aea3d441abf512dc5e0f9  1979.zip\n"
                                "e9a2c302799612498cb811927bcefdab  20261130.export.CSV.zip\n"
                                "cebf51b921102ecce7f6e8556472140d  20261201.export.CSV.zip\n")))))

(deftest a-month-is-its-utc-days
  (is (= 31 (count (gs/month-days "2026-12"))))
  (is (= ["20240201" "20240229"] ((juxt first last) (gs/month-days "2024-02"))))
  (is (= 28 (count (gs/month-days "2026-02")))))

(def ^:private md5 "e9a2c302799612498cb811927bcefdab")

(defn- rec [day & {:as kv}]
  (merge {:file (str day ".export.CSV.zip") :day day :retrieved "2026-12-10T03:00:00Z"
          :md5 md5 :index-md5 md5 :bytes 100 :sha256 "s"} kv))

(deftest a-month-is-complete-only-with-every-day-verified-and-fetched-after-its-close
  (let [days (gs/month-days "2026-11")
        all (mapv rec days)]
    (is (= {:month "2026-11" :complete true :days 30 :held 30 :problems []}
           (gs/month-status "2026-11" all)))
    (testing "a missing day"
      (let [s (gs/month-status "2026-11" (vec (remove #(= "20261115" (:day %)) all)))]
        (is (false? (:complete s)))
        (is (= [["20261115" :missing]] (:problems s)))))
    (testing "an MD5 not GDELT's"
      (let [s (gs/month-status "2026-11" (assoc all 3 (rec "20261104" :md5 "0000")))]
        (is (= [["20261104" :md5-mismatch]] (:problems s)))))
    (testing "fetched before the day closed"
      (let [s (gs/month-status "2026-11" (assoc all 29 (rec "20261130" :retrieved "2026-11-30T23:59:59Z")))]
        (is (= [["20261130" :fetched-before-close]] (:problems s)))))
    (testing "the same day held twice with different contents"
      (let [s (gs/month-status "2026-11" (conj all (rec "20261110" :md5 "1111" :index-md5 "1111" :sha256 "t")))]
        (is (= [["20261110" :conflicting-copies]] (:problems s)))))
    (testing "the same day held twice with the same contents is fine"
      (is (:complete (gs/month-status "2026-11" (conj all (rec "20261110" :retrieved "2026-12-11T00:00:00Z"))))))))

(deftest days-to-fetch-are-the-month-s-closed-days-not-held-verified
  (let [held [(rec "20261201") (rec "20261202" :md5 "bad")]]
    (is (= ["20261202" "20261203"]
           (gs/to-fetch "2026-12" held "2026-12-04T01:00:00Z")) "only days closed by now, the bad copy again")
    (is (= [] (gs/to-fetch "2026-12" held "2026-12-01T12:00:00Z")))))

(deftest records-round-trip-as-tsv
  (let [r (rec "20261130" :last-modified "Tue, 01 Dec 2026 07:00:08 GMT" :url "https://data.gdeltproject.org/events/20261130.export.CSV.zip")]
    (is (= r (gs/read-record (gs/record-line r))))))

(deftest a-copy-fetched-before-close-is-fetched-again-after-close
  (let [early (rec "20261201" :retrieved "2026-12-01T20:00:00Z")
        late (rec "20261201" :retrieved "2026-12-02T06:00:00Z")]
    (is (= ["20261201"] (gs/to-fetch "2026-12" [early] "2026-12-02T05:00:00Z"))
        "verified but fetched before close: retried")
    (is (= [] (gs/to-fetch "2026-12" [early late] "2026-12-02T07:00:00Z")))
    (testing "the retry completes the day"
      (is (nil? (some #(= "20261201" (first %))
                      (:problems (gs/month-status "2026-12" [early late]))))))
    (testing "a retry that differs from the early copy still refuses completion"
      (is (some #{["20261201" :conflicting-copies]}
                (:problems (gs/month-status "2026-12" [early (assoc late :sha256 "other")])))))))

(deftest a-complete-month-s-files-are-its-good-copies
  (let [root (doto (java.io.File/createTempFile "snap" "") .delete .mkdirs)
        snap (fn [ts recs] (let [d (doto (java.io.File. root ts) .mkdirs)]
                             (spit (java.io.File. d "RECORD.tsv") (apply str (map gs/record-line recs)))
                             (str d)))
        early (snap "2026-12-01T200000Z" [(rec "20261201" :retrieved "2026-12-01T20:00:00Z")])
        late (snap "2026-12-03T060000Z" (map #(rec % :retrieved "2026-12-03T06:00:00Z") ["20261201" "20261202"]))]
    (is (= {"20261201" (str late "/20261201.export.CSV.zip")
            "20261202" (str late "/20261202.export.CSV.zip")}
           (select-keys (gs/good-copies (str root) "2026-12") ["20261201" "20261202"]))
        "the after-close copy, not the early one")
    (is (not (contains? (gs/good-copies (str root) "2026-12") "20261203")))
    (is (string? early))))
