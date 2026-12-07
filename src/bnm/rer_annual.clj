(ns bnm.rer-annual
  "Each country's real exchange rate against the dollar, annual (bnm-mn8):
  log of the year's average local currency per dollar (finance/fx_per_usd)
  less the log of the country's consumer price level plus the US one, each
  level cumulated from CPI inflation (economy/inflation). Higher is weaker.
  Only the latest unbroken run of years is kept, since a gap in inflation
  breaks the cumulated level. Available when its last input is. A port of
  scripts/rer-annual.py; its output is the same bytes.

    jolt -A:tools -M -m bnm.rer-annual series.tsv out.tsv"
  (:require [bnm.open-global :as og]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(defn- latest-run [years]
  (reduce (fn [run y] (if (and (seq run) (= y (inc (peek run)))) (conj run y) [y])) [] years))

(defn rer
  "derived/rer_usd rows from series.tsv lines."
  [lines]
  (let [{:keys [fx infl av]}
        (reduce (fn [acc line]
                  (let [p (str/split line #"\t" -1)]
                    (if-let [x (and (= 6 (count p)) (= "a" (p 2)) (#{"finance/fx_per_usd" "economy/inflation"} (p 1))
                                    (parse-double (p 5)))]
                      (let [[u v _ pend avail] p y (parse-long (subs pend 0 4))]
                        (-> acc
                            (assoc-in [(if (= v "finance/fx_per_usd") :fx :infl) u y] x)
                            (assoc-in [:av [u v y]] avail)))
                      acc)))
                {} lines)
        us (get infl "USA" {})]
    (for [u (sort (keys fx)) :when (and (not= u "USA") (infl u))
          :let [run (latest-run (sort (filter #(and (pos? (get-in fx [u %])) (contains? (infl u) %) (contains? us %)) (keys (fx u)))))]
          [y lp lus] (rest (reductions (fn [[_ lp lus first?] y]
                                         (if first?
                                           [y lp lus false]
                                           [y (+ lp (Math/log1p (/ (max (get-in infl [u y]) -99.0) 100.0))) (+ lus (Math/log1p (/ (us y) 100.0))) false]))
                                       [nil 0.0 0.0 true] run))
          :let [a (last (sort [(av [u "finance/fx_per_usd" y]) (av [u "economy/inflation" y]) (av ["USA" "economy/inflation" y])]))]]
      [u "derived/rer_usd" "a" (str y "-12-31") a (og/num-str (+ (- (Math/log (get-in fx [u y])) lp) lus))])))

(defn -main [series out]
  (let [rows (with-open [r (io/reader series)] (doall (rer (line-seq r))))]
    (io/make-parents out)
    (spit out (apply str (map #(str (str/join "\t" %) "\n") rows)))
    (println (count rows) "rows of derived/rer_usd")))
