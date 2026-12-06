(ns bnm.coverage-test
  "Live sources cover only some days of a week: a week's counts are read
  per covered day, and a week covered too thinly is a source absent."
  (:require [bnm.core :as bnm]
            [bnm.store :as store]
            [bnm.time :as t]
            [clojure.test :refer [deftest is testing]]))

(def ^:private start
  "The first day of a weekly bin."
  (first (filter #(not= (t/bin-of % 7) (t/bin-of (dec %) 7)) (iterate inc (t/day "20200101")))))

(defn- date [d] (t/date-str (+ start d)))

(defn- day-events
  "One day's events: fighting between RUS and UKR, protests in FRA."
  [d]
  [{:date (date d) :a1 "RUS" :a2 "UKR" :type :assault :mode :did :n 3}
   {:date (date d) :a1 "FRA" :type :protest :mode :did :n 4}])

(def ^:private cfg {:structure-opts {:min-dyad-volume 1.0 :min-country-volume 1.0}})

(defn- feed
  "The model after `weeks` weeks of `source`'s events on the days of each
  week `days-of` gives, with their coverage when `covered?`, and one day
  of the week after, so the last week closes."
  [weeks days-of covered? & {:keys [source] :or {source "newsroom"}}]
  (let [m (reduce (fn [m w]
                    (let [ds (map #(+ (* 7 w) %) (days-of w))
                          m (if covered? (bnm/add-coverage m source (map date ds)) m)]
                      (reduce #(bnm/add-events %1 source (day-events %2)) m ds)))
                  (bnm/create cfg) (range weeks))]
    (bnm/add-events m source (day-events (* 7 weeks)))))

(defn- every-day [_] (range 7))

(defn- node-bytes
  "The model's learned arrays, as stored."
  [m]
  (let [st (store/memory-store)]
    (store/save-model! st m)
    (mapv (juxt :id #(vec (:data %))) (sort-by :id (store/read-nodes st nil)))))

(deftest a-fully-covered-week-is-read-as-before
  (let [plain (feed 6 every-day false)
        covered (feed 6 every-day true)]
    (is (= (:exposure plain) (:exposure covered)))
    (is (= (node-bytes plain) (node-bytes covered)) "byte for byte")))

(deftest a-partly-covered-week-is-read-per-covered-day
  (let [full (feed 6 every-day true)
        four (feed 6 (fn [_] (range 4)) true)]
    (testing "four days of the same daily rate read as the full week"
      (is (< (Math/abs (- (get-in full [:exposure "newsroom"]) (get-in four [:exposure "newsroom"]))) 1e-9))
      (is (= (count (node-bytes full)) (count (node-bytes four)))))
    (testing "without coverage the same four days read as a quieter world"
      (let [blind (feed 6 (fn [_] (range 4)) false)]
        (is (< (get-in blind [:exposure "newsroom"]) (* 0.6 (get-in full [:exposure "newsroom"]))))))))

(deftest a-week-covered-under-the-minimum-is-a-source-absent
  (let [quiet-last (fn [k] (fn [w] (if (= w 5) (range k) (range 7))))
        absent (feed 6 (fn [w] (if (= w 5) [] (range 7))) true)]
    (doseq [k [0 1 2]]
      (let [m (feed 6 (quiet-last k) true)]
        (is (= (:exposure absent) (:exposure m)) (str k " covered days: as if absent"))
        (is (= (node-bytes absent) (node-bytes m)))))
    (testing "three days, the default minimum, count, and exposure does not fall"
      (let [three (feed 6 (quiet-last 3) true)
            full (feed 6 every-day true)]
        (is (< (Math/abs (- (get-in full [:exposure "newsroom"]) (get-in three [:exposure "newsroom"]))) 1e-9))))
    (testing "the minimum is the model's setting"
      (let [m (reduce (fn [m w]
                        (let [ds (map #(+ (* 7 w) %) (if (= w 5) (range 3) (range 7)))]
                          (reduce #(bnm/add-events %1 "newsroom" (day-events %2))
                                  (bnm/add-coverage m "newsroom" (map date ds)) ds)))
                      (bnm/create (assoc cfg :min-coverage-days 4)) (range 6))
            m (bnm/add-events m "newsroom" (day-events 42))]
        (is (= (:exposure absent) (:exposure m)) "3 days under a minimum of 4: absent")))))

(deftest coverage-is-idempotent-and-order-free
  ;; a week's coverage is given before its events, and may be given again
  (let [ds (range 4)
        once (feed 3 (constantly ds) true)
        twice (reduce (fn [m w]
                        (let [ds (map #(+ (* 7 w) %) ds)]
                          (as-> m m
                            (bnm/add-coverage m "newsroom" (map date ds))
                            (reduce #(bnm/add-events %1 "newsroom" (day-events %2)) m ds)
                            (bnm/add-coverage m "newsroom" (map date ds))
                            (bnm/add-coverage m "newsroom" (map date (reverse ds))))))
                      (bnm/create cfg) (range 3))
        twice (bnm/add-events twice "newsroom" (day-events 21))]
    (is (= (:exposure once) (:exposure twice)) "coverage given again, in any order, reads the same")
    (is (= (node-bytes once) (node-bytes twice)))
    (testing "a day of a week already learned is ignored, like a late event"
      (is (= (:pending once) (:pending (bnm/add-coverage once "newsroom" [(date 0)])))))))

(deftest one-thin-source-does-not-silence-another
  (let [m (reduce (fn [m w]
                    (let [ds (map #(+ (* 7 w) %) (range 7))
                          m (bnm/add-coverage m "newsroom" [(date (* 7 w))])]
                      (reduce (fn [m d] (-> m (bnm/add-events "gdelt" (day-events d))
                                            (cond-> (= d (* 7 w)) (bnm/add-events "newsroom" (day-events d)))))
                              m ds)))
                  (bnm/create cfg) (range 4))
        m (bnm/add-events m "gdelt" (day-events 28))]
    (is (pos? (get-in m [:exposure "gdelt"] 0.0)) "gdelt, with no coverage given, learned as before")
    (is (nil? (get-in m [:exposure "newsroom"])) "newsroom, one day a week, absent every week")))

(deftest coverage-is-kept-with-the-model
  (let [m (-> (bnm/create cfg)
              (bnm/add-coverage "newsroom" [(date 0) (date 1)])
              (bnm/add-events "newsroom" (day-events 0)))
        st (store/memory-store)
        back (store/load-model (do (store/save-model! st m) st))]
    (is (= (:pending m) (:pending back)) "pending coverage survives a save and load")
    (is (= #{(date 0) (date 1)} (set (get-in back [:pending (t/bin-of start 7) :coverage "newsroom"]))))))

(deftest covered-days-move-time-on-without-events
  ;; a covered day with nothing coded is evidence of time passing too
  (let [m (-> (bnm/create cfg)
              (bnm/add-coverage "newsroom" (map date (range 7)))
              (as-> m (reduce #(bnm/add-events %1 "newsroom" (day-events %2)) m (range 7))))
        quiet (bnm/add-coverage m "newsroom" (map date (range 7 28)))]
    (is (nil? (:bin m)) "one week buffered, nothing learned yet")
    (is (= (+ 2 (t/bin-of start 7)) (:bin quiet)) "three event-free covered weeks close the two before the newest")
    (is (= #{(+ 3 (t/bin-of start 7))} (set (keys (:pending quiet)))) "only the newest waits")))

(deftest old-pending-events-without-coverage-keep-the-legacy-path
  ;; a week buffered before coverage was recorded, then covered from midweek:
  ;; scaling the whole week by its covered days would overcount it
  (let [b (t/bin-of start 7)
        legacy (-> (bnm/create cfg)
                   (as-> m (reduce #(bnm/add-events %1 "newsroom" (day-events %2)) m (range 7))))
        upgraded (-> legacy
                     (bnm/add-coverage "newsroom" (map date [4 5 6])))]
    (is (nil? (get-in upgraded [:pending b :coverage "newsroom"])) "no coverage taken for a week with uncovered events")
    (let [close #(bnm/add-events % "newsroom" (day-events 7))]
      (is (= (:exposure (close legacy)) (:exposure (close upgraded))) "the week reads as it always did"))
    (testing "the next week is coverage-aware"
      (let [m (-> (bnm/add-coverage upgraded "newsroom" (map date [7 8 9 10]))
                  (bnm/add-events "newsroom" (day-events 7)))]
        (is (= 4 (count (get-in m [:pending (inc b) :coverage "newsroom"]))))))))

(deftest a-covered-day-is-a-date
  (is (thrown? Exception (bnm/add-coverage (bnm/create cfg) "newsroom" ["not-a-day"]))))

(deftest legacy-weeks-are-kept-week-by-week
  ;; one call covering two weeks: the first held events read before coverage
  ;; was kept, and stays legacy; the second is read per covered day
  (let [b (t/bin-of start 7)
        legacy (reduce #(bnm/add-events %1 "newsroom" (day-events %2)) (bnm/create cfg) (range 7))
        m (bnm/add-coverage legacy "newsroom" (map date (concat [4 5 6] [7 8 9 10])))]
    (is (nil? (get-in m [:pending b :coverage "newsroom"])) "the legacy week takes no coverage")
    (is (= 4 (count (get-in m [:pending (inc b) :coverage "newsroom"]))) "the next week does")))

(deftest an-event-of-an-uncovered-day-returns-its-week-to-the-legacy-reading
  ;; a host that learns events read before coverage into a covered week:
  ;; scaling them by the covered days would overcount, dropping them would lose them
  (let [b (t/bin-of start 7)
        covered (-> (bnm/create cfg)
                    (bnm/add-coverage "newsroom" (map date [0 1 2 3]))
                    (as-> m (reduce #(bnm/add-events %1 "newsroom" (day-events %2)) m [0 1 2 3])))
        mixed (bnm/add-events covered "newsroom" (day-events 5))
        plain (reduce #(bnm/add-events %1 "newsroom" (day-events %2)) (bnm/create cfg) [0 1 2 3 5])]
    (is (= 4 (count (get-in covered [:pending b :coverage "newsroom"]))))
    (is (nil? (get-in mixed [:pending b :coverage "newsroom"])))
    (let [close #(bnm/add-events % "newsroom" (day-events 7))]
      (is (= (:exposure (close plain)) (:exposure (close mixed))) "read exactly as without coverage"))))
