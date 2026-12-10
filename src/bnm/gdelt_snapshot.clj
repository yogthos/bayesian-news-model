(ns bnm.gdelt-snapshot
  "Dated, append-only snapshots of GDELT 1.0's daily event exports, and
  whether a month of them is complete (review, 10 December 2026).

    ROOT/<retrieved-at>/md5sums      GDELT's published MD5s, as fetched
    ROOT/<retrieved-at>/<day>.export.CSV.zip
    ROOT/<retrieved-at>/RECORD.tsv   one line per file: file day retrieved url
                                     last-modified bytes sha256 md5 index-md5

  A month is complete when every UTC day of it has a copy whose MD5 is the
  one GDELT publishes, fetched after the day closed, and no day has two
  copies that differ. A missing day is never read as a day without events.

    jolt -A:tools -M -m bnm.gdelt-snapshot fetch ROOT MONTH
    jolt -A:tools -M -m bnm.gdelt-snapshot status ROOT MONTH"
  (:require [bnm.world-store :as ws]
            [clojure.java.io :as io]
            [clojure.java.shell :as sh]
            [clojure.string :as str]))

(def base-url "https://data.gdeltproject.org/events/")
(def user-agent "bnm-data-audit/0.1")

(defn parse-md5sums
  "{file md5} of the daily exports (yyyymmdd.export.CSV.zip) in GDELT's
  md5sums text."
  [text]
  (into {} (for [l (str/split-lines text)
                 :let [[md5 f] (str/split (str/trim l) #"\s+")]
                 :when (and f (re-matches #"\d{8}\.export\.CSV\.zip" f))]
             [f md5])))

(defn- leap? [y] (and (zero? (mod y 4)) (or (pos? (mod y 100)) (zero? (mod y 400)))))

(defn month-days
  "The month's UTC days, yyyymmdd, for MONTH as yyyy-mm."
  [month]
  (let [y (parse-long (subs month 0 4)) m (parse-long (subs month 5 7))
        n (case m 2 (if (leap? y) 29 28) (4 6 9 11) 30 31)]
    (mapv #(format "%04d%02d%02d" y m %) (range 1 (inc n)))))

(defn- next-day [day]
  (let [y (parse-long (subs day 0 4)) m (parse-long (subs day 4 6)) d (parse-long (subs day 6 8))
        n (count (month-days (format "%04d-%02d" y m)))]
    (cond (< d n) [y m (inc d)] (< m 12) [y (inc m) 1] :else [(inc y) 1 1])))

(defn closes-at
  "When DAY (yyyymmdd) closes: the next day's 00:00 UTC, ISO 8601."
  [day]
  (let [[y m d] (next-day day)] (format "%04d-%02d-%02dT00:00:00Z" y m d)))

(defn- verified? [r] (and (:md5 r) (= (:md5 r) (:index-md5 r))))

(defn- good? [day r] (and (verified? r) (not (neg? (compare (:retrieved r) (closes-at day))))))

(defn- day-problem [day copies]
  (cond (empty? copies) :missing
        (< 1 (count (set (map :sha256 copies)))) :conflicting-copies
        (not-any? verified? copies) :md5-mismatch
        (not-any? #(good? day %) copies) :fetched-before-close))

(defn month-status
  "{:month :complete :days :held :problems [[day problem]]} for MONTH over the
  records `held` (every snapshot's)."
  [month held]
  (let [days (month-days month)
        by-day (group-by :day held)
        problems (vec (for [d days :let [p (day-problem d (by-day d))] :when p] [d p]))]
    {:month month :complete (empty? problems) :days (count days)
     :held (count (filter by-day days)) :problems problems}))

(defn to-fetch
  "The days of MONTH closed by `now` (ISO 8601 UTC) with no copy among
  `held` that is MD5-verified and was fetched after the day closed."
  [month held now]
  (let [ok (set (map :day (filter #(good? (:day %) %) held)))]
    (vec (for [d (month-days month)
               :when (and (not (neg? (compare now (closes-at d)))) (not (ok d)))]
           d))))

(def ^:private fields [:file :day :retrieved :url :last-modified :bytes :sha256 :md5 :index-md5])

(defn record-line [r] (str (str/join "\t" (map #(str (get r % "")) fields)) "\n"))

(defn read-record [line]
  (let [r (zipmap fields (str/split (str/trim-newline line) #"\t" -1))]
    (update r :bytes parse-long)))

(defn records
  "Every record under ROOT's snapshots."
  [root]
  (vec (for [d (sort (or (seq (.listFiles (io/file root))) []))
             :let [f (io/file d "RECORD.tsv")] :when (.exists f)
             l (str/split-lines (slurp f)) :when (seq l)]
         (assoc (read-record l) :dir (str d)))))

(defn good-copies
  "{day path} of MONTH's days that have a copy MD5-verified and fetched
  after the day closed: the latest such copy."
  [root month]
  (into {} (for [r (sort-by :retrieved (records root))
                 :when (and (= (subs (:day r) 0 6) (str/replace month "-" "")) (good? (:day r) r))]
             [(:day r) (str (:dir r) "/" (:file r))])))

(defn- now-iso []
  (str/trim (:out (sh/sh "date" "-u" "+%Y-%m-%dT%H:%M:%SZ"))))

(defn- curl! [url out headers]
  (let [r (sh/sh "curl" "-sS" "-f" "-L" "--retry" "3" "-A" user-agent "-D" (str headers) "-o" (str out) url)]
    (when-not (zero? (:exit r))
      (throw (ex-info (str "bnm.gdelt-snapshot: fetch failed: " url " " (:err r)) {:url url})))))

(defn- md5-of [f]
  (let [r (sh/sh "md5" "-q" (str f)) r (if (zero? (:exit r)) r (sh/sh "md5sum" (str f)))]
    (first (str/split (str/trim (:out r)) #"\s+"))))

(defn- header [headers k]
  (some #(let [[a b] (str/split % #":\s*" 2)] (when (= k (str/lower-case (str/trim a))) (str/trim b)))
        (str/split-lines (slurp headers))))

(defn fetch!
  "Fetches MONTH's closed days not yet held verified into a new snapshot
  under ROOT, appending a record per file. Returns the month's status."
  [root month]
  (let [ts (now-iso)
        dir (io/file root (str/replace ts ":" ""))
        _ (.mkdirs dir)
        idx (io/file dir "md5sums")
        _ (curl! (str base-url "md5sums") idx (io/file dir "md5sums.headers"))
        md5s (parse-md5sums (slurp idx))
        days (to-fetch month (records root) ts)]
    (doseq [d days
            :let [f (str d ".export.CSV.zip") url (str base-url f)
                  out (io/file dir f) hd (io/file dir (str f ".headers"))]
            :when (md5s f)]
      (curl! url out hd)
      (spit (io/file dir "RECORD.tsv")
            (record-line {:file f :day d :retrieved (now-iso) :url url :last-modified (header hd "last-modified")
                          :bytes (.length out) :sha256 (ws/sha256 out) :md5 (md5-of out) :index-md5 (md5s f)})
            :append true))
    (month-status month (records root))))

(defn -main [& [cmd root month]]
  (let [s (case cmd
            "fetch" (fetch! root month)
            "status" (month-status month (records root))
            "files" (let [s (month-status month (records root))]
                      (when (:complete s)
                        (doseq [[d p] (sort (good-copies root month))] (println (str d "\t" p))))
                      (binding [*out* *err*] (prn s))
                      (shutdown-agents)
                      (System/exit (if (:complete s) 0 2))))]
    (prn s)
    (shutdown-agents)
    (System/exit (if (:complete s) 0 2))))
