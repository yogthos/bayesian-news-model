(ns bnm.onset-history
  "Each country's onset history per kind at each December (gap 1: coups
  and war onsets; the conflict literature's strongest predictor is
  history), from an events.tsv: the onsets known by the December. An onset
  is known once its catalogue publishes it: the onset month plus the
  kind's known-lag, or the row's own known date if later.

    unit  history/<kind>_since    years from the last known onset (60 when none)
    unit  history/<kind>_count3   known onsets in the last 3 years
    unit  history/<kind>_count10  known onsets in the last 10 years

  for every ISO3 country in data/ref/countryInfo.txt, Decembers 1946-2026.
  A port of scripts/onset-history.py; its output is the same bytes.

    jolt -A:tools -M -m bnm.onset-history [events.tsv] [out.tsv]"
  (:require [clojure.java.io :as io]
            [clojure.string :as str]))

(def lags
  "kind -> its catalogue's known-lag in months, in output order."
  (array-map "coup" 3 "conflict_onset" 18 "war_onset" 18))

(def none 60)

(defn- month [d] (+ (* 12 (parse-long (subs d 0 4))) (dec (parse-long (subs d 5 7)))))

(defn known-onsets
  "{[kind unit] [[onset-month known-month]]} from events.tsv lines."
  [lines]
  (reduce (fn [acc line]
            (let [p (str/split line #"\t" -1)]
              (if (and (>= (count p) 6) (lags (p 0)))
                (let [o (month (p 2))]
                  (update acc [(p 0) (p 1)] (fnil conj []) [o (max (+ o (lags (p 0))) (month (p 5)))]))
                acc)))
          {} lines))

(defn- num [x] (str (double x)))

(defn history
  "onset-history.tsv rows for `units`, Decembers y0..y1."
  [known units y0 y1]
  (for [k (keys lags) u units y (range y0 (inc y1))
        :let [t (+ (* 12 y) 11)
              ons (sort (keep (fn [[o a]] (when (<= a t) o)) (get known [k u])))
              since (if (seq ons) (quot (- t (last ons)) 12) none)
              d (str y "-12-31")]
        [n v] [["since" since] ["count3" (count (filter #(> % (- t 36)) ons))] ["count10" (count (filter #(> % (- t 120)) ons))]]]
    [u (str "history/" k "_" n) "a" d d (num v)]))

(defn units
  "The ISO3 codes of data/ref/countryInfo.txt, in its order."
  ([] (units "data/ref/countryInfo.txt"))
  ([path]
   (with-open [r (io/reader path)]
     (vec (for [l (line-seq r) :let [p (str/split l #"\t" -1)]
                :when (and (not (str/starts-with? l "#")) (> (count p) 1) (= 3 (count (p 1))))]
            (p 1))))))

(defn -main [& [events out]]
  (let [events (or events "data/slow/events.tsv")
        out (or out "data/derived/onset-history.tsv")
        known (with-open [r (io/reader events)] (known-onsets (doall (line-seq r))))]
    (io/make-parents out)
    (with-open [w (io/writer out)]
      (doseq [row (history known (units) 1946 2026)] (.write w (str (str/join "\t" row) "\n"))))))
