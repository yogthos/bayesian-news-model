(ns bnm.gdelt-politics
  "The slow layer's politics domain from GDELT's weekly bins, byte for byte
  what scripts/politics-monthly.py and the politics and surge parts of
  scripts/slow-normalize.py write:

    bins -> monthly    unit month channel count total (raw/slow/politics/gdelt.tsv)
    monthly -> series  six channels per 1000 reported events, per country-month
    series -> surges   protest_surge and violence_surge events and their coverage

  Numbers are printed as Python's %g would print them (fmt-g)."
  (:require [bnm.time :as t]
            [clojure.string :as str]))

;; --- Python's %.Pg ----------------------------------------------------------------

(defn- ipow
  "b^n for n >= 0, exact."
  [b n]
  (loop [r 1 b b n n]
    (cond (zero? n) r
          (odd? n) (recur (*' r b) (*' b b) (quot n 2))
          :else (recur r (*' b b) (quot n 2)))))

(defn- pow10 [n] (ipow 10 n))

(defn- exact
  "[m e] with |x| = m * 2^e exactly, m a non-negative integer."
  [x]
  (let [bits (Double/doubleToRawLongBits x)
        be (bit-and (unsigned-bit-shift-right bits 52) 0x7FF)
        frac (bit-and bits 0xFFFFFFFFFFFFF)]
    (if (zero? be)
      [frac -1074]
      [(bit-or frac 0x10000000000000) (- be 1075)])))

(defn- round-half-even [num den]
  (let [q (quot num den) r2 (*' 2 (rem num den))]
    (cond (< r2 den) q
          (> r2 den) (inc' q)
          (even? q) q
          :else (inc' q))))

(defn- digits
  "[N X]: |x| rounded half-even (on its exact value) to p significant digits,
  N an integer of p digits and X the decimal exponent of the first."
  [m e p]
  (let [lo (pow10 (dec p)) hi (pow10 p)
        scaled (fn [x]
                 ;; m * 2^e * 10^(p-1-x), as num/den, truncated and rounded
                 (let [s (- (dec p) x)
                       num (*' m (pow10 (max s 0)) (if (pos? e) (ipow 2 e) 1))
                       den (*' (pow10 (max (- s) 0)) (if (neg? e) (ipow 2 (- e)) 1))]
                   [(quot num den) (round-half-even num den)]))]
    (loop [x (long (Math/floor (Math/log10 (* (double m) (Math/pow 2.0 (double e))))))]
      (let [[tr n] (scaled x)]
        (cond (< tr lo) (recur (dec x))
              (>= tr hi) (recur (inc x))
              (= n hi) [lo (inc x)]
              :else [n x])))))

(defn- strip-zeros [^String s]
  (if (str/includes? s ".")
    (let [s (str/replace s #"0+$" "")]
      (if (str/ends-with? s ".") (subs s 0 (dec (count s))) s))
    s))

(defn fmt-g
  "x as Python's \"%.<p>g\" % x prints it."
  ^String [x p]
  (let [x (double x)
        minus? (neg? (Double/doubleToRawLongBits x))
        sign (if minus? "-" "")]
    (if (zero? x)
      (str sign "0")
      (let [[m e] (exact x)
            [n xp] (digits m e p)
            d (str n)]
        (if (and (<= -4 xp) (< xp p))
          (str sign (strip-zeros (if (neg? xp)
                                   (str "0." (apply str (repeat (dec (- xp)) "0")) d)
                                   (str (subs d 0 (inc xp)) "." (subs d (inc xp))))))
          (str sign (strip-zeros (str (subs d 0 1) "." (subs d 1)))
               "e" (if (neg? xp) "-" "+") (when (< (abs xp) 10) "0") (abs xp)))))))

(defn- fast-g
  "fmt-g, short-cut for whole numbers of fewer than p digits."
  ^String [x p]
  (let [x (double x)]
    (if (and (== x (Math/rint x)) (< (Math/abs x) 1e6) (>= p 6)
             (not (and (zero? x) (neg? (Double/doubleToRawLongBits x)))))
      (str (long x))
      (fmt-g x p))))

;; --- dates ---------------------------------------------------------------------------

(def ^:private bin-days 7)

(defn month-of-bin
  "YYYY-MM of a weekly bin, by its middle day."
  ^String [b]
  (let [[y m] (t/civil-from-days (+ (* (long b) bin-days) (quot bin-days 2)))]
    (format "%04d-%02d" y m)))

(defn complete-bins
  "The bin lines whose bin ends on or before THROUGH (yyyymmdd), the last day
  held complete: a later bin holds only part of its week, and would be read
  as a whole one, or as a month of its own."
  [through lines]
  (let [last-bin (dec (quot (inc (t/day through)) bin-days))]
    (filter (fn [^String l] (<= (parse-long (subs l 0 (.indexOf l "\t"))) last-bin)) lines)))

(defn- leap? [y] (and (zero? (mod y 4)) (or (pos? (mod y 100)) (zero? (mod y 400)))))

(defn month-end
  "YYYY-MM-DD of the month's last day."
  ^String [y m]
  (let [d (case (long m) 2 (if (leap? y) 29 28) (4 6 9 11) 30 31)]
    (format "%04d-%02d-%02d" y m d)))

(defn available
  "When MONTH's (yyyy-mm) value is known: the day after the last bin it
  counts ends. Its bins are those whose midpoint falls in it, so the last can
  end up to three days into the next month."
  ^String [month]
  (let [last-day (t/day (str/replace (month-end (parse-long (subs month 0 4)) (parse-long (subs month 5 7))) "-" ""))
        b (first (filter #(= month (month-of-bin %)) (range (inc (quot last-day bin-days)) -1 -1)))
        [y m d] (t/civil-from-days (* (inc (long b)) bin-days))]
    (format "%04d-%02d-%02d" y m d)))

;; --- bins -> monthly -------------------------------------------------------------------

(defn- fields
  "line split on tabs, empty fields kept."
  [^String line]
  (loop [i 0 acc (transient [])]
    (let [j (.indexOf line "\t" (int i))]
      (if (neg? j)
        (persistent! (conj! acc (subs line i)))
        (recur (inc j) (conj! acc (subs line i j)))))))

(defn- country-code? [^String u]
  (and (= 3 (count u)) (every? #(Character/isLetter ^char %) u)))

(defn monthly
  "Rows [unit month channel count total] from bin lines (b a1 s1 a2 s2 adm c n):
  a record counts for each country it involves, total is every record of the
  month. Sorted; units that aren't three letters are left out (but counted in
  the totals). Sums run in line order, as the Python's do."
  [lines]
  (let [counts (java.util.HashMap.)
        totals (java.util.HashMap.)
        months (java.util.HashMap.)
        add! (fn [^java.util.HashMap h k n]
               (let [o (.get h k)] (.put h k (if (nil? o) n (+ (double o) (double n))))))]
    (doseq [line lines]
      (let [[b a1 _ a2 _ _ c n] (fields line)
            m (or (.get months b)
                  (let [m (month-of-bin (parse-long b))] (.put months b m) m))
            n (parse-double n)]
        (add! totals m n)
        (add! counts (str a1 "\t" m "\t" c) n)
        (when (and (seq a2) (not= a2 a1))
          (add! counts (str a2 "\t" m "\t" c) n))))
    (into []
          (comp (map (fn [k] (conj (str/split k #"\t") (.get counts k))))
                (filter #(country-code? (first %)))
                (map (fn [[u m c n]] [u m c n (.get totals m)])))
          (sort (keys counts)))))

(defn monthly-line ^String [[u m c n total]]
  (str u "\t" m "\t" c "\t" (fast-g n 6) "\t" (fast-g total 6)))

;; --- monthly -> series ---------------------------------------------------------------------

(def channels ["verbal_coop" "material_coop" "verbal_conflict" "protest" "coercion" "violence"])

(defn iso3-codes
  "The ISO3 codes of GeoNames' countryInfo.txt lines."
  [lines]
  (into #{} (comp (remove #(str/starts-with? % "#")) (map #(nth (fields %) 1))) lines))

(defn series
  "Series rows [unit name freq period-end available value] from monthly lines
  (as written, so counts carry %g's rounding): each channel per 1000 events the
  source reported that month, zero for a channel absent in a covered month.
  Units not in `iso3` are dropped. Sorted."
  [iso3 lines]
  (let [{:keys [seen totals]}
        (reduce (fn [acc line]
                  (let [[u m c n total] (fields line)]
                    (if (contains? iso3 u)
                      (-> acc
                          (assoc-in [:seen [u m] (parse-long c)] (parse-double n))
                          (assoc-in [:totals m] (parse-double total)))
                      acc)))
                {:seen {} :totals {}} lines)]
    (sort (for [[[u m] chans] seen
                :let [pend (month-end (parse-long (subs m 0 4)) (parse-long (subs m 5 7)))]
                [i name] (map-indexed vector channels)]
            [u (str "politics/" name) "m" pend (available m)
             (/ (* 1000.0 (double (get chans i 0.0))) (double (get totals m)))]))))

(defn series-line ^String [[u name freq pend avail v]]
  (str u "\t" name "\t" freq "\t" pend "\t" avail "\t" (fmt-g v 10)))

(defn variables
  "variables.tsv rows [name domain transform freq source description] of the
  channels that have rows, by name."
  [rows]
  (let [used (set (map second rows))]
    (sort (for [c channels
                :let [name (str "politics/" c)]
                :when (used name)]
            [name "politics" "log1p" "m" "GDELT via bnm bins"
             (str (str/replace c "_" " ") " events per 1000 reported")]))))

(defn variable-line ^String [row] (str/join "\t" row))

;; --- series -> surges -------------------------------------------------------------------------

(def ^:private surge-kinds {"politics/protest" "protest_surge" "politics/violence" "violence_surge"})

(defn- month-index ^long [^String pend]
  (+ (* 12 (parse-long (subs pend 0 4))) (parse-long (subs pend 5 7))))

(defn- series-surges
  "Events [kind unit date description] of one unit's series of [pend v], in
  date order: the value is at least 1 and three times the mean of the months
  (not observations) within 36 before, of which there are at least 24; a
  surge holds the next 11 months."
  [unit name xs]
  (let [xs (vec (sort xs))
        kind (surge-kinds name)]
    (loop [i 0 last-hit nil acc []]
      (if (= i (count xs))
        acc
        (let [[pend v] (xs i)
              m (month-index pend)]
          (if (and last-hit (< (- m last-hit) 12))
            (recur (inc i) last-hit acc)
            (let [prior (into [] (comp (filter (fn [[p _]] (<= (- m (month-index p)) 36)))
                                       (map second))
                              (subvec xs (max 0 (- i 36)) i))
                  base (if (seq prior) (/ (reduce + 0.0 prior) (count prior)) 0)
                  hit (and (>= (count prior) 24) (>= v 1.0) (>= v (* 3.0 base)))]
              (if hit
                (recur (inc i) m (conj acc [kind unit (str (subs pend 0 8) "01")
                                            (str name " at " (fmt-g v 3))]))
                (recur (inc i) last-hit acc)))))))))

(defn surges
  "{:events [kind unit date description latest known] sorted, :coverage
  {kind last-month}} from series rows; only politics/protest and
  politics/violence are read."
  [rows]
  (let [by (reduce (fn [acc [u name _ pend _ v]]
                     (if (surge-kinds name) (update acc [u name] (fnil conj []) [pend v]) acc))
                   {} rows)]
    {:events (->> by
                  (mapcat (fn [[[u name] xs]] (series-surges u name xs)))
                  distinct
                  sort
                  (mapv (fn [[_ _ d _ :as e]] (conj e d (available (subs d 0 7))))))
     :coverage (reduce (fn [cov [[_ name] xs]]
                         (let [k (surge-kinds name)
                               last-m (subs (reduce #(if (pos? (compare %2 %1)) %2 %1) (map first xs)) 0 7)]
                           (assoc cov k (if (pos? (compare last-m (get cov k ""))) last-m (get cov k)))))
                       {} by)}))

(defn event-line ^String [e] (str/join "\t" e))

(defn coverage-lines [coverage]
  (for [k (sort (keys coverage))] (str k "\t" (coverage k))))
