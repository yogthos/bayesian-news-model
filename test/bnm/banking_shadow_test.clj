(ns bnm.banking-shadow-test
  "Banking crises' commodity exposure as a forward-only shadow
  (docs/CALIBRATION.md, registered 6 December 2026; bnm-dpw): the reads,
  B1 and B2's reranks, the issue and the gate's rules. Identity checks
  only; no score of history."
  (:require [augur.math :as m]
            [bnm.banking-shadow :as bs]
            [bnm.banking-shadow-issue :as bi]
            [bnm.forward-shadow :as fw]
            [bnm.lattice-banking :as lb]
            [bnm.ledger :as lg]
            [bnm.named :as nm]
            [bnm.signals :as sg]
            [bnm.stocks :as sk]
            [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.test :refer [deftest is testing]]))

(def dec-of (fn [y] (+ (* 12 y) 11)))
(def units ["AAA" "BBB" "CCC" "DDD"])

(defn- monthly
  "A monthly series published as it is dated, values (f month) over
  `months`."
  [months f]
  (sk/series (for [p months] [p p (double (f p))])))

(defn- pop-sd [xs]
  (let [n (count xs) mu (/ (reduce + xs) n)]
    (Math/sqrt (/ (reduce + (map #(* (- % mu) (- % mu)) xs)) n))))

(deftest vol24-is-the-population-sd-of-24-monthly-changes
  (let [t (dec-of 2025)
        f (fn [p] (* 0.01 (mod (* p p) 7)))
        s (monthly (range (- t 60) (inc t)) f)
        ds (map #(- (f %) (f (dec %))) (range (- t 23) (inc t)))]
    (is (< (Math/abs (- (pop-sd ds) (bs/vol24 s t))) 1e-12))
    (testing "the window ends at the latest month published, within stale 9"
      (let [s9 (monthly (range (- t 60) (- t 8)) f)
            ds9 (map #(- (f %) (f (dec %))) (range (- t 32) (- t 8)))]
        (is (< (Math/abs (- (pop-sd ds9) (bs/vol24 s9 t))) 1e-12)))
      (is (nil? (bs/vol24 (monthly (range (- t 60) (- t 9)) f) t)) "ten months stale"))
    (testing "at least 18 of the 24 changes"
      ;; months missing from the window remove the changes into and out of them
      (let [gap3 (remove #{(- t 5) (- t 10) (- t 15)} (range (- t 60) (inc t)))
            gap4 (remove #{(- t 3) (- t 8) (- t 13) (- t 18)} (range (- t 60) (inc t)))
            ok (monthly gap3 f) short (monthly gap4 f)
            present (set gap3)
            ds3 (keep #(when (and (present %) (present (dec %))) (- (f %) (f (dec %)))) (range (- t 23) (inc t)))]
        (is (= 18 (count ds3)))
        (is (< (Math/abs (- (pop-sd ds3) (bs/vol24 ok t))) 1e-12))
        (is (nil? (bs/vol24 short t)) "16 changes")))))

(deftest primary-is-bnm-named-s-point-in-time-share
  (let [annual (fn [y0 y1 v] (sk/series (for [y (range y0 y1)] [(dec-of y) (+ (dec-of y) 6) (double v)])))
        tot (monthly (range (dec-of 2015) (inc (dec-of 2025))) #(* 0.02 (mod % 5)))
        db {["AAA" "economy/agriculture_share"] (annual 2010 2025 12.0)
            ["AAA" "energy/resource_rents_gdp"] (annual 2010 2025 8.0)
            ["BBB" "economy/agriculture_share"] (annual 2010 2025 30.0)
            ["AAA" "trade/commodity_tot"] tot}
        rd (bs/readers db)
        t (dec-of 2025)]
    (is (= (sg/eval-signal db nm/primary-share "AAA" t) ((:primary rd) "AAA" t)))
    (is (< (Math/abs (- 0.20 ((:primary rd) "AAA" t))) 1e-12))
    (is (< (Math/abs (- 0.30 ((:primary rd) "BBB" t))) 1e-12) "a missing component counts 0")
    (is (nil? ((:primary rd) "CCC" t)) "missing when both are")
    (testing "it is the share bnm.named's :tot-vol-x-primary multiplies"
      (let [[names f] (nm/terms-of-trade db nil nil)
            row (f "AAA" t)
            ix #(.indexOf ^java.util.List names %)]
        (is (< (Math/abs (- (* (nth row (ix :tot-vol)) ((:primary rd) "AAA" t)) (nth row (ix :tot-vol-x-primary)))) 1e-12))))))

(deftest the-banking-series-load-with-the-world-index
  ;; commodities/all_index is not among bnm.named's default variables
  (let [f (java.io.File/createTempFile "banking-series" ".tsv")]
    (spit f (str (apply str (for [m (range 1 13)]
                              (format "world\tcommodities/all_index\tm\t2023-%02d-28\t2023-%02d-28\t%s\n" m m (if (< m 7) "100.0" "80.0"))))
                 (apply str (for [m (range 1 13)]
                              (format "world\tcommodities/all_index\tm\t2025-%02d-28\t2025-%02d-28\t50.0\n" m m)))
                 "AAA\teconomy/agriculture_share\ta\t2022-12-31\t2023-06-30\t10.0\n"
                 "AAA\tenergy/resource_rents_gdp\ta\t2022-12-31\t2023-06-30\t5.0\n"
                 "AAA\ttrade/commodity_tot\tm\t2025-11-30\t2025-12-15\t101.0\n"
                 "AAA\teconomy/gdp_per_capita\ta\t2022-12-31\t2023-06-30\t900.0\n"))
    (let [db (bi/load-banking (.getPath f)
                             ;; data/slow/variables.tsv's rows for the four series (data/ is not in git)
                             [{:name "commodities/all_index" :domain "commodities" :transform "log" :freq "m" :source "FRED PALLFNFINDEXM"}
                              {:name "economy/agriculture_share" :domain "economy" :transform "id" :freq "a" :source "World Bank WDI NV.AGR.TOTL.ZS"}
                              {:name "energy/resource_rents_gdp" :domain "energy" :transform "id" :freq "a" :source "World Bank WDI NY.GDP.TOTL.RT.ZS"}
                              {:name "trade/commodity_tot" :domain "trade" :transform "log" :freq "m" :source "IMF PCTOT xm_gdp R_FW_IX (DBnomics)"}
                              {:name "economy/gdp_per_capita" :domain "economy" :transform "log" :freq "a" :source "World Bank WDI NY.GDP.PCAP.KD"}]
                             {})
          rd (bs/readers db)]
      (is (= #{["world" "commodities/all_index"] ["AAA" "economy/agriculture_share"] ["AAA" "energy/resource_rents_gdp"] ["AAA" "trade/commodity_tot"]}
             (set (keys db))) "only the four registered series")
      (is (< (Math/abs (- (- (Math/log 80.0) (Math/log 50.0)) (first ((:bust rd) (dec-of 2025))))) 1e-9) "logs, a fall positive"))
    (.delete f)))

(def readers
  ;; vol and primary by country; the bust moves with the year and is missing before 1995
  {:vol (fn [u t] ({"AAA" (+ 0.02 (* 0.01 (mod (quot t 12) 3))) "BBB" 0.05 "CCC" 0.01 "DDD" 0.03} u))
   :primary (fn [u _] ({"AAA" 0.4 "BBB" 0.1 "CCC" 0.3} u))
   :bust (fn [t] [(when (>= t (dec-of 1995)) (double (- (mod (quot t 12) 5) 2)))])})

(deftest exposure-is-vol24-times-primary-standardized-across-countries
  (let [t (dec-of 2026)
        f (bs/feature-fn readers units :B1 (dec-of 1980))
        raw [(* (+ 0.02 (* 0.01 (mod 2026 3))) 0.4) (* 0.05 0.1) (* 0.01 0.3)]
        n 3 mu (/ (reduce + raw) n) sd (pop-sd raw)]
    (is (= 1 (count (f "AAA" t))))
    (is (< (Math/abs (- (/ (- (raw 0) mu) sd) (first (f "AAA" t)))) 1e-12))
    (is (< (Math/abs (- (/ (- (raw 2) mu) sd) (first (f "CCC" t)))) 1e-12))
    (is (= [0.0] (f "DDD" t)) "no primary share: exposure missing, reading 0")
    (is (nil? (bs/exposure (assoc readers :vol (fn [_ _] nil)) "AAA" t)) "no vol24: missing")))

(deftest bust24-is-the-fall-in-the-all-commodities-index
  (let [t (dec-of 2025)
        idx (monthly (range (dec-of 2020) (inc t)) #(if (<= % (- t 24)) (Math/log 120.0) (Math/log 90.0)))
        rd (bs/readers {["world" "commodities/all_index"] idx})]
    (is (< (Math/abs (- (- (Math/log 120.0) (Math/log 90.0)) (first ((:bust rd) t)))) 1e-12) "a fall reads positive")
    (is (nil? (first ((:bust rd) (+ t 4)))) "stale 3"))
  (testing "standardized over Decembers up to the origin only"
    (let [t (dec-of 2000)
          later (assoc readers :bust (fn [t'] (if (> t' t) [99.0] ((:bust readers) t'))))]
      (is (= (fw/gauge-z (:bust readers) (dec-of 1980) t) (fw/gauge-z (:bust later) (dec-of 1980) t)))
      (let [xs (mapv #(first ((:bust readers) (dec-of %))) (range 1995 2001))
            mu (/ (reduce + xs) (count xs))]
        (is (< (Math/abs (- (/ (- (peek xs) mu) (pop-sd xs)) (first (fw/gauge-z (:bust readers) (dec-of 1980) t)))) 1e-12))))))

(deftest b2-adds-exposure-times-the-standardized-bust
  (let [t (dec-of 2026)
        f1 (bs/feature-fn readers units :B1 (dec-of 1980))
        f2 (bs/feature-fn readers units :B2 (dec-of 1980))
        [b] (fw/gauge-z (:bust readers) (dec-of 1980) t)]
    (doseq [u units]
      (is (= (first (f1 u t)) (first (f2 u t))))
      (is (< (Math/abs (- (* (first (f1 u t)) b) (second (f2 u t)))) 1e-12)))
    (is (= 0.0 (second (f2 "AAA" (dec-of 1990)))) "a missing bust zeroes the product")))

(defn- world []
  {:forecasts (vec (concat (for [y (range 1985 2031) u units] {:scale :year :place u :origin (dec-of y) :p 0.04})
                           (for [y (range 1985 2031) u units] {:scale :quarter-lead :place u :origin (dec-of y) :p 0.01})
                           (for [y (range 1985 2031)] {:scale :year :place "R1" :origin (dec-of y) :p 0.05})))
   :learning (fn [u t] (when (< t (dec-of 2023)) {:y (or (= u "AAA") (and (= u "BBB") (even? (quot t 12)))) :known-at (+ t 42)}))})

(defn- opts [rd] {:learning (:learning (world)) :readers rd :units units :from (dec-of 2026) :train-from (dec-of 1980)})

(defn- at [rows t] (filter #(and (= :year (:scale %)) (= 3 (count (:place %))) (= t (:origin %))) rows))

(deftest b1-and-b2-hold-the-origin-mean-and-move-only-december-year-country-rows
  (let [{:keys [forecasts]} (world)]
    (doseq [v [bs/b1 bs/b2]
            :let [out (v forecasts (opts readers))]]
      (doseq [y (range 2026 2031)
              :let [mean (fn [rs] (/ (reduce + (map :p (at rs (dec-of y)))) 4.0))]]
        (is (< (Math/abs (- (mean forecasts) (mean out))) 1e-9)))
      (is (not= (map :p (at forecasts (dec-of 2026))) (map :p (at out (dec-of 2026)))))
      (doseq [[x y] (map vector forecasts out)]
        (when-not (and (= :year (:scale x)) (= 3 (count (:place x))) (>= (:origin x) (dec-of 2026)))
          (is (= x y)))))))

(deftest b2-is-b1-when-the-bust-reads-nothing
  (let [quiet (assoc readers :bust (fn [_] [nil]))
        {:keys [forecasts]} (world)
        a (bs/b1 forecasts (opts quiet)) b (bs/b2 forecasts (opts quiet))]
    (doseq [[x y] (map vector a b)] (is (< (Math/abs (- (:p x) (:p y))) 1e-9)))))

(deftest the-shadow-rows-are-the-base-s-rows-with-no-span
  (let [{:keys [forecasts]} (world)
        rows (bs/shadow-rows forecasts (opts readers) (dec-of 2026))]
    (is (= units (mapv :place rows)))
    (is (every? #(and (= 0.04 (:base %)) (:B1 %) (:B2 %)) rows))
    (is (thrown? Exception (bs/shadow-rows forecasts (opts readers) (dec-of 2025))))))

(deftest the-learning-rows-are-the-base-s-onset-target
  ;; options read banking's catalogue through lb/onset-target, no span added
  (let [cat {:onsets {"AAA" (sorted-set (+ (* 12 2001) 3))}
             :busy {"AAA" (sorted-set (+ (* 12 2001) 3))}
             :from {"AAA" 0} :through {"AAA" 30000} :known-lag 18 :grid [12 0] :refractory 60}
        o (bs/options cat {})]
    (is (= ["AAA"] (:units o)))
    (is (= (dec-of 2026) (:from o)))
    (doseq [y [1995 2000 2010]
            :let [t (dec-of y) tg (lb/onset-target cat ["AAA"] t t (+ t 24))]]
      (is (= {:y (:y tg) :known-at (:known-at tg)} ((:learning o) "AAA" t))))
    (is (true? (:y ((:learning o) "AAA" (dec-of 2000)))))))

(deftest the-issue-hashes-its-output-and-never-rewrites-an-origin
  (let [dir (str (System/getProperty "java.io.tmpdir") "/banking-shadow-test-" (System/nanoTime))
        rows [{:place "AAA" :base 0.02 :B1 0.03 :B2 0.035}]
        sha (bi/write-origin! dir rows {:origin (dec-of 2026)})
        out (str dir "/shadow.tsv") mpath (str dir "/manifest.edn")
        mf (edn/read-string (slurp mpath))]
    (is (= "place\tbase\tB1\tB2\nAAA\t0.02\t0.03\t0.035\n" (slurp out)))
    (is (= (lg/sha256-big out) (get-in mf [:outputs out])))
    (is (= sha (lg/sha256-big mpath)))
    (is (thrown? Exception (bi/write-origin! dir rows {:origin (dec-of 2026)})))
    (doseq [f [out mpath]] (io/delete-file f))
    (io/delete-file dir)))

(deftest the-gate-refuses-unresolved-labels
  (is (thrown? Exception (bs/require-known! {:known-lag 18} (range 2026 2031) (+ (* 12 2034) 4))))
  (is (nil? (bs/require-known! {:known-lag 18} (range 2026 2031) (+ (* 12 2034) 5)))))

(defn- gate-rows
  "Five origins x 300 countries; y from a hidden score h and an origin
  level; the base ranks on a noisy copy of h; `b1` and `b2` (fn [base h
  level y]) the variants' p."
  ([b1 b2] (gate-rows b1 b2 [[2026 -3.4] [2027 -3.5] [2028 -2.2] [2029 -3.3] [2030 -3.4]]))
  ([b1 b2 levels]
   (let [g (m/rng 9)]
     (vec (for [[y lvl] levels i (range 300)
                :let [h (m/normal! g) e (m/normal! g)
                      yv (< (m/next-double! g) (m/expit (+ lvl (* 1.5 h))))
                      base (m/expit (+ -3.4 (* 0.3 h) (* 0.8 e)))]]
            {:origin (dec-of y) :place (str "C" i) :y yv :base base :B1 (b1 base h lvl) :B2 (b2 base h lvl)})))))

(def rates-before (fn [_] 0.03))

(deftest the-gate-takes-three-of-five-and-judges-false-alarms-on-calm-origins
  (let [b1 (fn [_ h _] (m/expit (+ -3.6 (* 1.5 h))))
        b2 (fn [_ h _] (m/expit (+ -3.6 (* 2.2 h))))
        r (bs/gate (gate-rows b1 b2) {:draws 300 :seed 1 :prior-rate rates-before})]
    (is (= 5 (count (get-in r [:B1 :per-origin]))))
    (is (:pass (:B1 r)) (:checks (:B1 r)))
    (is (contains? #{true false} (get-in r [:B2 :checks :vs-B1])))
    (testing "(d) reads only the calm origins"
      (is (= (fw/calm-fa-check (:B1 r)) (get-in r [:B1 :checks :d]))))
    (testing "(a') counts gains at three of five"
      (let [two {:per-origin {2026 {:auc 0.1} 2027 {:auc 0.1} 2028 {:auc -0.1} 2029 {:auc -0.1} 2030 {:auc 0.0}}}
            three (assoc-in two [:per-origin 2030 :auc] 0.01)]
        (is (false? (fw/gains-at? two :auc 3)))
        (is (true? (fw/gains-at? three :auc 3)))))))

(deftest crisis-year-alerts-do-not-fail-d-when-calm-years-stay-quiet
  ;; B1 alerts only at the wave origin (2028); the overall false-alarm rate
  ;; rises, the calm origins' does not
  (let [b1 (fn [_ h lvl] (if (> lvl -3.0) (m/expit (+ -1.5 (* 1.5 h))) (m/expit (+ -4.5 (* 0.8 h)))))
        r (bs/gate (gate-rows b1 b1 [[2026 -4.8] [2027 -4.8] [2028 -2.2] [2029 -4.8] [2030 -4.8]])
                   {:draws 200 :seed 1 :prior-rate rates-before})
        reg (:regimes r)]
    (is (= {2026 :calm 2027 :calm 2028 :wave 2029 :post-wave 2030 :calm} reg))
    (is (neg? (get-in r [:B1 :fa :diff])) "the overall false-alarm rate rises")
    (is (true? (get-in r [:B1 :checks :d])) "calm origins' does not")))

(deftest a-variant-equal-to-the-base-passes-nothing
  (let [same (fn [b _ _] b)
        r (bs/gate (gate-rows same same) {:draws 200 :seed 1 :prior-rate rates-before})]
    (is (not (:pass (:B1 r))))
    (is (not (:pass (:B2 r))))))

(deftest regimes-at-banking-s-wave-rate
  (is (< (Math/abs (- 0.04725 bs/wave-rate)) 1e-12))
  (is (= {2026 :calm 2027 :wave 2028 :post-wave 2029 :calm 2030 :calm}
         (bs/regimes {(dec-of 2026) 0.02 (dec-of 2027) 0.06 (dec-of 2028) 0.03 (dec-of 2029) 0.02 (dec-of 2030) 0.01}
                     rates-before))))
