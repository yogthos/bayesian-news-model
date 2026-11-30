(ns bnm.lattice-test
  (:require [augur.dynamic]
            [augur.hier]
            [augur.math :as m]
            [bnm.known-gap :as kg]
            [bnm.lattice :as lt]
            [bnm.regime-filter :as rf]
            [bnm.world-term :as wt]
            [clojure.test :refer [deftest is testing]]))

;; A synthetic world: six countries in two regions over 40 years of months.
;; Each country carries a slowly drifting stress. Every month it shows as
;; small events (more stress, more events) and as a noisy gauge the month
;; node can read. A year's crisis depends on how much stress built up over
;; the three years before: quantity turning into quality. The year node's
;; own gauges are noise; only what the months learned can tell it.

(def countries ["a1" "a2" "a3" "b1" "b2" "b3"])
(def parent (merge (zipmap ["a1" "a2" "a3"] (repeat "A")) (zipmap ["b1" "b2" "b3"] (repeat "B"))
                   {"A" "W" "B" "W"}))
(def months 480)

(defn- world [seed]
  (let [g (m/rng seed)
        stress (into {} (for [c countries]
                          [c (vec (reductions (fn [s _] (+ (* 0.97 s) (* 0.35 (m/normal! g)))) 0.0 (range (dec months))))]))
        events (into {} (for [c countries]
                          [c (mapv (fn [s] (< (m/next-double! g) (m/expit (- (* 1.5 s) 2.0)))) (stress c))]))
        gauge (into {} (for [c countries] [c (mapv #(+ % (* 0.5 (m/normal! g))) (stress c))]))
        ;; a crisis in year y: the mean stress of the 36 months before it
        crisis (into {} (for [c countries]
                          [c (into {} (for [y (range 3 (quot months 12))
                                            :let [built (/ (reduce + (subvec (stress c) (- (* 12 y) 36) (* 12 y))) 36.0)]]
                                        [y (< (m/next-double! g) (m/expit (- (* 3.0 built) 2.5)))]))]))]
    {:events events :gauge gauge :crisis crisis :noise (fn [] (m/normal! g))}))

(defn- spec [w]
  {:scales [{:name :month :per 1 :horizon 1 :discount 0.99}
            {:name :year :per 12 :horizon 12 :discount 0.995}]
   :levels [[:country countries] [:region ["A" "B"]]]
   :parent parent
   :start 0 :end (dec months)
   :forget 0.99
   ;; the outcome over (origin, origin + horizon]: for a region, any of its countries
   :target (fn [scale place origin]
             (let [cs (if (= 2 (count place)) [place] (filter #(= place (parent %)) countries))]
               (case scale
                 :month (when (< (inc origin) months)
                          {:y (boolean (some #(get-in w [:events % (inc origin)]) cs)) :known-at (inc origin)})
                 :year (let [y (quot (inc origin) 12)]
                         (when-let [ys (seq (keep #(get-in w [:crisis % y]) cs))]
                           {:y (boolean (some true? ys)) :known-at (+ origin 12)})))))
   :gauges (fn [scale place origin]
             (if (and (= scale :month) (= 2 (count place)))
               [(get-in w [:gauge place origin])]
               [((:noise w))]))
   :gauge-width {:month 1 :year 1}})

(defn- log-score [fs]
  (let [fs (filter #(some? (:y %)) fs)]
    (/ (reduce + (map (fn [{:keys [p y]}] (Math/log (if y p (- 1.0 p)))) fs)) (count fs))))

(deftest the-year-learns-what-the-months-built
  (let [w (world 1)
        full (lt/run (spec w))
        cut (lt/run (assoc (spec w) :only #{:base :gauges}))
        late (fn [r] (filter #(and (= :year (:scale %)) (= 2 (count (:place %))) (> (:origin %) 240)) (:forecasts r)))]
    (is (> (log-score (late full)) (+ 0.01 (log-score (late cut))))
        [(log-score (late full)) (log-score (late cut))])
    (testing "the year node's weights move to what the months pass up"
      (let [ws (lt/weights full :year :country)]
        (is (> (+ (get ws :up 0.0) (get ws :all 0.0)) 0.6) ws)))))

(deftest nothing-from-the-future
  ;; a node at origin t reads finer forecasts issued by t, coarser and
  ;; parent forecasts issued before t, and learns from outcomes known by t
  (let [w (world 2)
        r (lt/run (assoc (spec w) :end 200 :trace true))]
    (doseq [{:keys [scale place origin reads learned]} (:trace r)]
      (doseq [{s :scale o :origin dir :dir k :known-at} reads]
        (case dir
          ;; errors fed back: only those known by the origin
          :feedback (is (<= k origin) [scale place origin s k])
          ;; finer scales and children: issued by the origin
          :up (is (and (<= o origin) (or (lt/finer? (spec w) s scale) (= s scale))) [scale place origin s o])
          ;; coarser scales and parents: issued before it
          :down (is (and (< o origin) (not (lt/finer? (spec w) s scale))) [scale place origin s o])
          ;; its own state: before it, at its own scale
          :self (is (and (< o origin) (= s scale)) [scale place origin s o])))
      (doseq [{k :known-at} learned]
        (is (<= k origin))))))

(deftest regions-read-their-children
  (let [w (world 3)
        r (lt/run (assoc (spec w) :end 120 :trace true))
        region-reads (for [{:keys [place reads]} (:trace r) :when (= "A" place) {p :place} reads] p)]
    (is (some #{"a1"} region-reads) "a region hears its countries")
    (is (not-any? #{"b1"} region-reads) "and not another region's")))

(deftest gauge-groups-and-priors
  ;; a node's gauges in named groups, each its own model in the average,
  ;; and priors that start the weights from what is known
  (let [w (world 4)
        s (assoc (spec w)
                 :end 240
                 ;; no discount at the month, so the prior is not forgotten
                 :scales [{:name :month :per 1 :horizon 1 :discount 1.0}
                          {:name :year :per 12 :horizon 12 :discount 0.995}]
                 :gauge-width {:month 2 :year 1}
                 :gauges (fn [scale place origin]
                           (if (= scale :month)
                             (if (= 2 (count place)) [(get-in w [:gauge place origin]) ((:noise w))] [0.0 0.0])
                             [((:noise w))]))
                 :gauge-groups {:month {:signal [0] :noise [1]}}
                 :prior (fn [scale level layout]
                          (when (and (= scale :month) (= level :country))
                            {(first (get-in layout [:groups :signal])) [1.5 0.01]})))
        r (lt/run s)
        ws (lt/weights r :month :country)]
    (is (contains? ws :signal))
    (is (contains? ws :noise))
    (is (> (:signal ws) (:noise ws)) ws)
    (testing "undiscounted, a tight prior holds the signal's coefficient near its mean"
      (let [m (lt/model r :month :country :signal)]
        (is (< (Math/abs (- 1.5 (second (augur.dynamic/means m)))) 0.3) (augur.dynamic/means m))))))

;; --- the dialectic: contradictions, their accumulation and resolution ---

(defn- contradiction-world
  "Countries whose monthly gauge says calm or stress, inside regions whose
  own gauge drifts on its own: a country's yearly crisis comes when the
  gap between it and its region has accumulated, and resets the tension."
  [seed]
  (let [g (m/rng seed)
        walk (fn [] (vec (reductions (fn [s _] (+ (* 0.97 s) (* 0.4 (m/normal! g)))) 0.0 (range (dec months)))))
        region (into {} (for [r ["A" "B"]] [r (walk)]))
        local (into {} (for [c countries] [c (walk)]))
        gap (into {} (for [c countries] [c (mapv - (region (parent c)) (local c))]))
        crisis (into {} (for [c countries]
                          [c (loop [y 3 acc 0.0 out {}]
                               (if (>= y (quot months 12))
                                 out
                                 (let [acc (+ (* 0.7 acc) (/ (reduce + (map #(Math/abs (double %)) (subvec (gap c) (- (* 12 y) 12) (* 12 y)))) 12.0))
                                       hit (< (m/next-double! g) (m/expit (- (* 1.5 acc) 4.0)))]
                                   (recur (inc y) (if hit 0.0 acc) (assoc out y hit)))))]))]
    {:region region :local local :crisis crisis :noise #(m/normal! g)}))

(defn- contradiction-spec [w]
  {:scales [{:name :month :per 1 :horizon 1 :discount 0.99}
            {:name :year :per 12 :horizon 12 :discount 0.995}]
   :levels [[:country countries] [:region ["A" "B"]]]
   :parent parent :start 0 :end (dec months) :forget 0.99
   :target (fn [scale place origin]
             (when (= scale :year)
               (let [y (quot (inc origin) 12)
                     cs (if (= 2 (count place)) [place] (filter #(= place (parent %)) countries))
                     ys (keep #(get-in w [:crisis % y]) cs)]
                 (when (seq ys) {:y (boolean (some true? ys)) :known-at (+ origin 12)}))))
   ;; each place's month gauge is its own state: a country's local, a region's own
   :gauges (fn [scale place origin]
             (if (= scale :month)
               [(if (= 2 (count place)) (get-in w [:local place origin]) (get-in w [:region place origin]))]
               [((:noise w))]))
   :gauge-width {:month 1 :year 1}
   ;; the month node has no outcome: its state is its gauge
   :state (fn [scale _ _ gs] (when (= scale :month) (first gs)))
   ;; a country's crisis in year y is known at the year's end
   :resolutions (fn [place]
                  (into (sorted-set) (for [[y hit] (get-in w [:crisis place]) :when hit] (+ (* 12 y) 11))))})

(deftest accumulated-contradiction-between-levels
  ;; ablations: what each group adds, not which model the averaging favours
  (let [w (contradiction-world 7)
        late (fn [r] (filter #(and (= :year (:scale %)) (= 2 (count (:place %))) (> (:origin %) 240)) (:forecasts r)))
        score (fn [without] (log-score (late (lt/run (assoc (contradiction-spec w) :without without)))))
        full (score #{})]
    (is (> full (+ 0.1 (score #{:contradiction}))) "the contradiction carries the signal")
    ;; the errors fed across levels carry nothing the contradiction does not
    ;; (an earlier assertion that they added 0.02 read the inputs one place
    ;; off: the parent map ran to a world the spec has no level for)
    (testing "errors fed across levels are no substitute for it"
      (is (< (Math/abs (- full (score #{:feedback}))) 0.03))
      (is (> full (+ 0.1 (score #{:contradiction :feedback})))))))

(deftest tension-resets-only-when-the-crisis-is-known
  (let [acc (lt/accumulate {:decay 0.7} [[0 1.0 nil] [1 1.0 nil] [2 1.0 {:resolved-at 5}] [3 1.0 nil] [5 1.0 nil] [6 1.0 nil]])]
    (is (< (Math/abs (- (acc 3) (+ 1.0 (* 0.7 (+ 1.0 (* 0.7 (+ 1.0 (* 0.7 1.0)))))))) 1e-9)
        "before the crisis is known, the tension keeps building")
    (is (= 1.0 (acc 5)) "known at 5: the tension resets, then this period's gap")
    (is (< (Math/abs (- (acc 6) (+ 1.0 0.7))) 1e-9))))

(deftest a-world-shock-lands-through-exposure
  ;; a world shock hits only the countries exposed to it (fuel importers)
  (let [g (m/rng 11)
        ;; a slow shock, as an energy shock is: months, not weeks
        shock (vec (reductions (fn [s _] (+ (* 0.98 s) (* 0.2 (m/normal! g)))) 0.0 (range (dec months))))
        exposed #{"a1" "b2"}
        crisis (into {} (for [c countries]
                          [c (into {} (for [y (range 3 (quot months 12))
                                            :let [s (/ (reduce + (subvec shock (- (* 12 y) 12) (* 12 y))) 12.0)]]
                                        [y (< (m/next-double! g) (m/expit (- (if (exposed c) (* 3.0 s) 0.0) 2.5)))]))]))
        sp {:scales [{:name :month :per 1 :horizon 1 :discount 0.99}
                     {:name :year :per 12 :horizon 12 :discount 0.995}]
            :levels [[:country countries] [:region ["A" "B"]] [:world ["W"]]]
            :parent parent :start 0 :end (dec months) :forget 0.99
            :target (fn [scale place origin]
                      (when (and (= scale :year) (= 2 (count place)))
                        (when-some [y (get-in crisis [place (quot (inc origin) 12)])]
                          {:y y :known-at (+ origin 12)})))
            ;; only the world sees the shock
            :gauges (fn [scale place origin] [(if (= place "W") (shock origin) 0.0)])
            :gauge-width {:month 1 :year 1}
            ;; every node's state is its gauge: the world's is the shock
            :state (fn [_ _ _ gs] (first gs))
            :exposure (fn [_ place _] [(if (exposed place) 1.0 0.0)])
            :exposure-width 1}
        r (lt/run sp)
        cut (lt/run (assoc sp :without #{:exposure}))
        late (fn [r] (filter #(and (= :year (:scale %)) (= 2 (count (:place %))) (> (:origin %) 240)) (:forecasts r)))]
    ;; two countries of six are exposed: the gain is theirs
    (is (> (log-score (late r)) (+ 0.005 (log-score (late cut)))) [(log-score (late r)) (log-score (late cut))])
    (is (> (get (lt/weights r :year :country) :exposure 0.0) 0.5) (lt/weights r :year :country))))

(deftest levels-learn-from-each-other
  ;; countries see their gauge only in a short spell of outcomes; the
  ;; regions see theirs throughout: coupled, the countries' credit
  ;; coefficient learns from the regions' experience
  (let [g (m/rng 13)
        x (into {} (for [p (concat countries ["A" "B"]) t (range months)] [[p t] (m/normal! g)]))
        y (into {} (for [[k v] x] [k (< (m/next-double! g) (m/expit (- (* 1.5 v) 1.0)))]))
        sp {:scales [{:name :month :per 1 :horizon 1 :discount 1.0}]
            :levels [[:country countries] [:region ["A" "B"]]]
            :parent parent :start 0 :end 300 :forget 0.99
            :target (fn [_ place origin]
                      (when (or (= 1 (count place)) (< origin 30))
                        {:y (y [place (inc origin)]) :known-at (inc origin)}))
            :gauges (fn [_ place origin] [(x [place (inc origin)])])
            :gauge-width {:month 1}
            :gauge-groups {:month {:credit [0]}}}
        coupled (lt/run (assoc sp :coupling 0.2))
        alone (lt/run sp)
        coef (fn [r] (second (augur.dynamic/means (lt/model r :month :country :credit))))]
    (is (< (Math/abs (- 1.5 (coef coupled))) (Math/abs (- 1.5 (coef alone))))
        [(coef coupled) (coef alone)])))

(deftest internal-tensions-are-gaps-between-paired-gauges
  (is (= [2.0 -1.0] (lt/tension-gaps [[0 1] [2 0]] [3.0 1.0 2.0]))))

(deftest resolutions-come-once-per-onset
  (let [w (contradiction-world 7)
        r (lt/run (assoc (contradiction-spec w) :end 200 :trace true))
        resets (:resets r)]
    (testing "a country resets once per crisis, when it is known"
      (let [c "a1"
            known (set (filter #(<= % 200) ((:resolutions (contradiction-spec w)) c)))]
        (is (= known (set (keep (fn [[[s p] ts]] (when (and (= p c) (= s :month)) ts)) (for [[k ts] resets t ts] [k t]))))
            [known (get resets [:month c])])))
    (testing "an aggregate resets only when the spec says"
      (is (empty? (get resets [:year "A"]))))))

(deftest without-drops-what-it-names
  (let [w (world 5)]
    (is (thrown? Exception (lt/run (assoc (spec w) :end 30 :without #{:nonsense}))))
    (let [r (lt/run (assoc (spec w) :end 30 :without #{:gauges}))]
      (is (not (contains? (lt/weights r :year :country) :gauges))))))

(deftest core-inputs-in-every-model-and-shrinkage
  (let [w (world 5)
        s (assoc (spec w) :end 0
                 :gauge-width {:month 2 :year 1}
                 :gauges (fn [scale _ _] (if (= scale :month) [0.3 -0.2] [0.1]))
                 :gauge-groups {:month {:known [0] :other [1]}}
                 :core {:month [0]}
                 :shrink 0.05)
        r (lt/run s)
        k (fn [g] (:inputs (lt/model r :month :country g)))]
    (testing "the known input sits beside the intercept in every model"
      (is (= [0 1] (k :base)))
      (is (= [0 1 2] (k :other)))
      (is (some #{1} (k :down))))
    (testing "the all-inputs model shrinks what is not core"
      (let [m (lt/model r :month :country :all)
            ix (:inputs m)
            v (fn [i] (let [j (.indexOf ix i) kk (:k m)] (aget ^doubles (:c m) (+ (* j kk) j))))]
        (is (< (v 2) 0.06) "a non-core input starts tight (one discounted period)")
        (is (> (v 1) 0.5) "the core input does not")))))

(deftest offsets-are-what-is-known
  ;; with an offset, a model with nothing else to say forecasts the offset;
  ;; without one, climatology: the rate among outcomes already resolved
  (let [g (m/rng 21)
        truth (fn [place t] (- (* 0.5 (Math/sin (/ t 10.0))) 2.0 (if (= place "a1") 1.0 0.0)))
        ys (into {} (for [c countries t (range months)] [[c t] (< (m/next-double! g) (m/expit (truth c t)))]))
        base {:scales [{:name :month :per 1 :horizon 1 :discount 0.99}]
              :levels [[:country countries]]
              :parent {} :start 0 :end 300 :forget 0.99
              :target (fn [_ place t] {:y (ys [place (inc t)]) :known-at (inc t)})
              :gauges (fn [_ _ _] [])
              :gauge-width {:month 0}}
        known (lt/run (assoc base :offset (fn [_ place t] (truth place (inc t)))))
        clim (lt/run (assoc base :offset (fn [_ _ _] nil)))
        late (fn [r] (filter #(> (:origin %) 200) (:forecasts r)))
        err (fn [r] (/ (reduce + (map (fn [{:keys [place origin p]}] (Math/abs (- p (m/expit (truth place (inc origin)))))) (late r)))
                       (count (late r))))]
    (is (< (err known) 0.01) (err known))
    (testing "climatology: the pooled resolved rate, from the start"
      (let [first-p (:p (first (:forecasts clim)))
            rate (/ (count (filter true? (vals ys))) (double (count ys)))]
        (is (< (Math/abs (- first-p 0.5)) 0.01) "nothing resolved yet: an even prior")
        (is (< (Math/abs (- (:p (last (:forecasts clim))) rate)) 0.05))))))

(deftest bnm-56c-26-a-node-with-nothing-resolved-reads-the-prior-rate
  ;; with :clim-prior, a node with no resolved outcome takes its climatology
  ;; from the prior's counts ([n1 n], the other kinds' at the node's scale
  ;; and level in bnm.world-run), not an even 0.5; once its own outcomes
  ;; resolve, its own rate as before
  (let [g (m/rng 21)
        ys (into {} (for [c countries t (range 400)] [[c t] (< (m/next-double! g) 0.3)]))
        base {:scales [{:name :year :per 12 :horizon 24 :discount 0.99}]
              :levels [[:country countries]]
              :parent {} :start 0 :end 240 :forget 0.99
              :offset (fn [_ _ _] nil)
              :target (fn [_ place t] {:y (ys [place (+ t 24)]) :known-at (+ t 24)})
              :gauges (fn [_ _ _] [])
              :gauge-width {:year 0}}
        early (fn [r] (filter #(< (:origin %) 24) (:forecasts r)))
        late (fn [r] (filter #(> (:origin %) 200) (:forecasts r)))
        mean-p (fn [fs] (/ (reduce + (map :p fs)) (count fs)))
        seen (atom #{})
        prior (lt/run (assoc base :clim-prior (fn [scale level] (swap! seen conj [scale level]) [10 100])))
        high (lt/run (assoc base :clim-prior (fn [_ _] [90 100])))
        none (lt/run base)
        empty-prior (lt/run (assoc base :clim-prior (fn [_ _] [0 0])))
        rate (/ (count (filter true? (vals ys))) (double (count ys)))]
    (is (< (Math/abs (- (mean-p (early none)) 0.5)) 0.01) "without the option, the even rate as before")
    ;; the issued p is the models' prior predictive about the offset (their
    ;; intercepts uncertain), so it sits between the prior rate and 0.5
    (is (< 0.104 (mean-p (early prior)) 0.25) (mean-p (early prior)))
    (is (< 0.75 (mean-p (early high)) 0.9) (mean-p (early high)))
    (is (= #{[:year :country]} @seen) "read at the node's scale and level")
    (is (< (Math/abs (- (mean-p (early empty-prior)) 0.5)) 0.01) "an empty prior is no prior")
    (doseq [r [prior high none]]
      (is (< (Math/abs (- (mean-p (late r)) rate)) 0.1) "its own outcomes once they resolve"))))

(deftest strain-is-directional
  ;; credit running ahead of wages strains the system; wages ahead of credit does not
  (is (= [0.0 2.0] (lt/strain [[0 1] [1 0]] [1.0 3.0])))
  (let [acc (lt/accumulate {:decay 0.7} [[0 2.0 nil] [1 -5.0 nil] [2 1.0 nil]])]
    (is (< (Math/abs (- (acc 1) 1.4)) 1e-12) "a gap the other way adds nothing; the strain only decays")
    (is (< (Math/abs (- (acc 2) (+ 1.0 (* 0.7 1.4)))) 1e-12))))

(deftest the-turn-is-a-boom-receding-from-its-peak
  ;; flow rises to a peak, then falls: the drawdown, alone and times the stretched stock
  (let [hist [0.0 1.0 2.0 3.0 2.5 1.5]
        turns (map #(lt/turn-of (subvec hist 0 (inc %)) 2.0 4) (range (count hist)))]
    (is (= [0.0 0.0 0.0 0.0] (map first (take 4 turns))) "rising: no turn")
    (is (= [0.5 1.5] (map first (drop 4 turns))) "falling from its peak of 3")
    (is (= [1.0 3.0] (map second (drop 4 turns))) "times the stock's stretch, 2")
    (is (= [0.0 0.0] (lt/turn-of [3.0 2.0] -1.0 4)) "an unstretched stock: no turn")))

(deftest coarser-strain-comes-down
  (let [w (contradiction-world 9)
        sp (assoc (contradiction-spec w) :end 120 :trace true
                  :tensions {:year [[0 0]]})
        r (lt/run sp)
        month-reads (for [{:keys [scale reads]} (:trace r) :when (= scale :month) rd reads
                          :when (and (= :down (:dir rd)) (= :year (:scale rd)))] rd)]
    (is (seq month-reads) "the month reads the year's last state and strain")))

(deftest flows-are-standardized-by-their-past
  ;; strain and gaps come in whatever units the states have: a node must
  ;; see them standardized, or a model reading them is wrecked by scale
  (let [w (contradiction-world 7)
        late (fn [r] (filter #(and (= :year (:scale %)) (= 2 (count (:place %))) (> (:origin %) 240)) (:forecasts r)))
        base (contradiction-spec w)
        scaled (assoc base :state (fn [scale p t gs] (some-> ((:state base) scale p t gs) (* 100.0))))]
    (is (< (Math/abs (- (log-score (late (lt/run base))) (log-score (late (lt/run scaled))))) 0.02)))
  (testing "the running standardizer reads only the past"
    (let [s (lt/standardizer)
          s (reduce (fn [s x] (lt/observe s [x])) s (concat [1.0 2.0 3.0 4.0] [1.0 2.0 3.0 4.0] [1.0 2.0 3.0 4.0]))]
      (is (< (Math/abs (- (first (lt/standardize s [4.0])) (/ (- 4.0 2.5) (Math/sqrt 1.25)))) 1e-9)
          "against the mean and spread of what came before")
      (is (= [5.0] (lt/standardize s [1e6])) "capped")))
  (testing "an unknown input (nil) is the mean, z = 0, and does not count"
    (let [s (reduce (fn [s x] (lt/observe s x)) (lt/standardizer)
                    (concat (repeat 12 [1.0 nil]) (repeat 12 [3.0 10.0]) [[nil 20.0]]))]
      (is (= 0.0 (first (lt/standardize s [nil 0.0]))))
      (is (< (Math/abs (- (first (lt/standardize s [3.0 0.0])) 1.0)) 1e-9) "the first input's 24 values only")
      (is (< (Math/abs (- (second (lt/standardize s [0.0 15.0])) (/ (- 15.0 (/ 140.0 13)) (Math/sqrt (- (/ (+ 1200.0 400.0) 13) (* (/ 140.0 13) (/ 140.0 13)))))))) 1e-9)
          "the second input's 13 values, its 12 unknowns left out")))

(deftest contradictions-are-summarized
  ;; a place's strain as a few summaries, not one input per tension: its
  ;; mean over the tensions it can measure, its change, its largest
  (is (= {:mean 1.5 :max 2.0} (lt/strain-summary [1.0 2.0 0.0] [true true false])))
  (is (= {:mean 0.0 :max 0.0} (lt/strain-summary [] [])))
  (testing "the summaries start from theory: more strain, more risk"
    (let [w (contradiction-world 7)
          r (lt/run (assoc (contradiction-spec w) :end 30 :tensions {:year [[0 0]]} :contradiction-prior [0.3 0.1]))
          m (lt/model r :year :country :contradiction)]
      (is (some #(< (Math/abs (- % 0.3)) 0.2) (augur.dynamic/means m))))))

(deftest groups-can-differ-by-scale
  (let [w (world 5)
        r (lt/run (assoc (spec w) :end 30 :without-at {:year #{:feedback :up}}))]
    (is (not (contains? (lt/weights r :year :country) :feedback)))
    (is (not (contains? (lt/weights r :year :country) :up)))
    (is (contains? (lt/weights r :month :country) :down) "the month keeps its own")
    (is (thrown? Exception (lt/run (assoc (spec w) :end 3 :without-at {:year #{:bogus}}))))))

(deftest each-group-s-evidence-is-kept-when-traced
  ;; for the smoke checks: a group losing its weight on evidence is told
  ;; from a broken one by its own record against the base model
  (let [r (lt/run (assoc (spec (world 1)) :trace true))
        ev (get-in r [:evidence [:year :country]])]
    (is (contains? ev :base))
    (is (= (set (keys (lt/weights r :year :country))) (set (keys ev))) "every model in the average")
    (is (every? (fn [[ll n]] (and (pos? n) (neg? ll))) (vals ev)) "log scores of outcomes, counted")
    (is (apply = (map second (vals ev))) "every model scored on the same rows")
    (is (nil? (:evidence (lt/run (spec (world 1))))) "only when traced")))

(deftest a-coarser-forecast-scaled-to-a-window
  ;; constant hazard: a window of a fraction r of the coarser one carries r
  ;; of its cumulative hazard, 1 - (1 - p)^r
  (is (< (Math/abs (- (lt/window-log-odds 0.19 0.5) (Math/log (/ 0.1 0.9)))) 1e-12) "0.19 over two years is 0.1 a year")
  (is (< (Math/abs (- (lt/window-log-odds 0.3 1.0) (Math/log (/ 0.3 0.7)))) 1e-12) "the whole window, itself")
  (is (< -100.0 (lt/window-log-odds 1e-12 0.375) 0.0) "tiny probabilities stay finite")
  (testing "the coarser uncertainty carried down: quadrature over its linear predictor"
    (let [os (lt/offsets-under 0.0 0.0 0.5)]
      (is (< (Math/abs (- 1.0 (reduce + (map first os)))) 1e-9) "weights sum to one")
      (is (every? #(< (Math/abs (- (second %) (lt/window-log-odds 0.5 0.5))) 1e-12) os) "no uncertainty, one offset"))
    (let [os (lt/offsets-under -2.0 1.0 0.5)
          os0 (lt/offsets-under -2.0 0.0 0.5)]
      (is (> (apply max (map second os)) (second (first os0))) "uncertainty spreads the offsets")
      (is (= 5 (count os))))))

(deftest windows-reconciled-with-their-year
  ;; the windows' chance of any onset pooled with the year's (log odds,
  ;; equal weights) and their hazards scaled in proportion to meet it.
  ;; Conditioning (bottom-up importance sampling) would multiply the two
  ;; forecasts' odds, counting twice what both know
  (let [[a b] (lt/reconcile 0.1 0.1 0.0 0.19)]
    (is (< (Math/abs (- a 0.1)) 1e-12) "already coherent: unchanged")
    (is (< (Math/abs (- b 0.1)) 1e-12)))
  (let [[a b] (lt/reconcile 0.1 0.1 0.0 0.5)]
    (is (> a 0.1) "the year sees more risk: the windows rise")
    (is (< a 0.5)))
  (let [[a] (lt/reconcile 0.1 0.1 0.05 0.05)]
    (is (< a 0.1) "the year sees less: they fall")))

(deftest the-year-sets-the-months-offset
  ;; :downscale: a finer node's offset is the coarser node's latest forecast
  ;; for the same place, issued before the origin, scaled to its window
  (let [w (world 1)
        latest (fn [r place t] (some-> (get-in r [:book [:year place]]) (rsubseq < t) first val))
        check (fn [r f]
                (let [rows (filter #(and (= :month (:scale %)) (> (:origin %) 24)) (:trace r))]
                  (is (seq rows))
                  (is (every? (fn [{:keys [place origin o]}]
                                (let [y (latest r place origin)]
                                  (< (Math/abs (- o (f y))) 1e-9)))
                              rows))))
        r (lt/run (assoc (spec w) :trace :inputs :downscale {:month {:from :year}}))]
    (check r #(lt/window-log-odds (:p %) (/ 1.0 12.0)))
    (testing "its read is from before the origin"
      (is (every? (fn [{:keys [origin reads]}] (every? #(< (:origin %) origin) (filter #(= :downscale (:dir %)) reads)))
                  (filter #(= :month (:scale %)) (:trace r))))
      (is (some (fn [{:keys [reads]}] (some #(= :downscale (:dir %)) reads)) (:trace r))))
    (testing "pooled with what is known, in log odds"
      (let [r (lt/run (assoc (spec w) :trace :inputs :downscale {:month {:from :year}} :downscale-pool 0.5
                             :offset (fn [scale _ _] (when (= scale :month) -3.0))))]
        (check r #(+ (* 0.5 -3.0) (* 0.5 (lt/window-log-odds (:p %) (/ 1.0 12.0)))))))
    (testing "the year's uncertainty carried down: the forecast averages over it"
      (let [r (lt/run (assoc (spec w) :trace :inputs :downscale {:month {:from :year}} :downscale-uncertainty true))
            rows (filter #(and (= :month (:scale %)) (> (:origin %) 24)) (:trace r))]
        (check r (fn [{:keys [f q]}]
                   (lt/logit-of (reduce + (for [[wt o] (lt/offsets-under f q (/ 1.0 12.0))] (* wt (m/expit o)))))))
        (is (every? #(< 0.0 (:p %) 1.0) rows))))))

(deftest relations-are-their-own-groups
  ;; :relations (fn [scale place t]) -> {:x [...] :reads [...]}: inputs from
  ;; other kinds, a group per parent (:relation-groups), standardized as the
  ;; node's other flows; a node whose outcome another kind's state drives
  ;; learns it there
  (let [g (m/rng 5)
        drive (into {} (for [c countries t (range months)] [[c t] (m/normal! g)]))
        ys (into {} (for [c countries t (range months)] [[c t] (< (m/next-double! g) (m/expit (- (* 1.5 (drive [c t])) 2.0)))]))
        base {:scales [{:name :month :per 1 :horizon 1 :discount 0.99}]
              :levels [[:country countries]]
              :parent {} :start 0 :end 400 :forget 0.99
              :target (fn [_ place t] {:y (ys [place (inc t)]) :known-at (inc t)})
              :gauges (fn [_ _ _] [(m/normal! g)])
              :gauge-width {:month 1}
              :trace :inputs}
        rel (fn [_ place t] {:x [(drive [place (inc t)]) (m/normal! g)]
                             :reads [{:dir :relation :kind "other" :place place :origin (dec t)}]})
        r (lt/run (assoc base :relations rel :relation-width {:month 2}
                         :relation-groups {:month {:rel/driver [0] :rel/noise [1]}}))
        ws (lt/weights r :month :country)]
    (is (contains? ws :rel/driver))
    (is (> (+ (get ws :rel/driver 0.0) (get ws :all 0.0)) 0.8) ws)
    (is (< (get ws :rel/noise 0.0) 0.1))
    (is (some #(= :relation (:dir %)) (mapcat :reads (:trace r))) "its reads recorded")
    (testing "dropped with :without"
      (let [r2 (lt/run (assoc base :relations rel :relation-width {:month 2} :without #{:relations}))]
        (is (not (contains? (lt/weights r2 :month :country) :rel/driver)))))))

(deftest the-principal-contradiction-is-recorded
  (let [g (m/rng 5)
        drive (into {} (for [c countries t (range months)] [[c t] (m/normal! g)]))
        ys (into {} (for [c countries t (range months)] [[c t] (< (m/next-double! g) (m/expit (- (* 1.5 (drive [c t])) 2.0)))]))
        r (lt/run {:scales [{:name :month :per 1 :horizon 1 :discount 0.99}]
                   :levels [[:country countries]] :parent {} :start 0 :end 300 :forget 0.99
                   :target (fn [_ place t] {:y (ys [place (inc t)]) :known-at (inc t)})
                   :gauges (fn [_ _ _] [(m/normal! g)]) :gauge-width {:month 1}
                   :relations (fn [_ place t] {:x [(drive [place (inc t)]) (m/normal! g)] :reads []})
                   :relation-width {:month 2} :relation-groups {:month {:rel/driver [0] :rel/noise [1]}}
                   :principal :auto})
        late (for [c countries [o e] (get-in r [:book [:month c]]) :when (> o 200)] (first (:principal e)))]
    (is (every? some? late))
    (is (> (/ (count (filter #{:rel/driver} late)) (double (count late))) 0.8) "the driver leads")))

(deftest relation-effects-in-raw-units
  ;; each relation input's effect on the log odds per raw unit: the models'
  ;; coefficients weighted by the model averaging, over the input's spread
  (let [g (m/rng 5)
        drive (into {} (for [c countries t (range months)] [[c t] (* 4.0 (m/normal! g))]))
        ys (into {} (for [c countries t (range months)] [[c t] (< (m/next-double! g) (m/expit (- (* 0.5 (drive [c t])) 2.0)))]))
        spec {:scales [{:name :month :per 1 :horizon 1 :discount 0.99}]
              :levels [[:country countries]] :parent {} :start 0 :end 300 :forget 0.99
              :target (fn [_ place t] {:y (ys [place (inc t)]) :known-at (inc t)})
              :gauges (fn [_ _ _] [(m/normal! g)]) :gauge-width {:month 1}
              :relations (fn [_ place t] {:x [(drive [place (inc t)]) (m/normal! g)] :reads []})
              :relation-width {:month 2} :relation-groups {:month {:rel/driver [0] :rel/noise [1]}}}
        state (loop [s (lt/start spec)] (if (> (:t s) (:end spec)) s (recur (lt/step spec s))))
        [eff noise] (lt/relation-effects spec state :month 0)]
    (is (< 0.3 eff 0.7) "about the true 0.5 per raw unit (the driver's spread is 4)")
    (is (< (Math/abs noise) 0.1))))

(deftest relations-nested-in-the-node-s-own-model
  ;; :relation-nest: each relation group's model reads everything the
  ;; all-inputs model reads and its own inputs, and the all-inputs model
  ;; reads no relation: the averaging sets the node with a link against
  ;; the node without it, and a link adopted is one that forecasts better
  ;; given all else (the nested comparison; a link alone, without the
  ;; node's gauges, would never win)
  (let [g (m/rng 7)
        drive (into {} (for [c countries t (range months)] [[c t] (m/normal! g)]))
        gauge (into {} (for [c countries t (range months)] [[c t] (m/normal! g)]))
        ys (into {} (for [c countries t (range (dec months))]
                      [[c t] (< (m/next-double! g) (m/expit (- (+ (* 1.5 (gauge [c t])) (* 1.0 (drive [c (inc t)]))) 2.0)))]))
        spec {:scales [{:name :month :per 1 :horizon 1 :discount 0.99}]
              :levels [[:country countries]] :parent {} :start 0 :end 400 :forget 0.99
              :target (fn [_ place t] {:y (ys [place t]) :known-at (inc t)})
              :gauges (fn [_ place t] [(gauge [place t])]) :gauge-width {:month 1}
              :relations (fn [_ place t] {:x [(drive [place (inc t)]) (m/normal! g)] :reads []})
              :relation-width {:month 2} :relation-groups {:month {:rel/driver [0] :rel/noise [1]}}
              :relation-nest true :shrink 0.5 :principal :auto}
        r (lt/run spec)
        ins (fn [grp] (set (:inputs (lt/model r :month :country grp))))
        rel-ix (set (mapcat #(get-in (lt/layout-of spec :month 0) [:parts %]) [:rel/driver :rel/noise]))
        ws (lt/weights r :month :country)]
    (testing "the models' inputs"
      (is (= 2 (count rel-ix)))
      (is (empty? (filter rel-ix (ins :all))) "the all-inputs model reads no relation")
      (is (contains? (ins :rel/driver) 1) "a link's model reads the gauges")
      (is (= (disj (ins :rel/driver) (first (get-in (lt/layout-of spec :month 0) [:parts :rel/driver])))
             (ins :all)) "and otherwise what the all-inputs model reads"))
    (is (> (get ws :rel/driver 0.0) 0.8) (str "the link that forecasts better is adopted " ws))
    (testing "the principal contradiction and the effects read a link's own inputs"
      (let [late (for [c countries [o e] (get-in r [:book [:month c]]) :when (> o 300)] (first (:principal e)))]
        (is (every? #{:rel/driver :rel/noise :contradiction} late)))
      (let [state (loop [s (lt/start spec)] (if (> (:t s) (:end spec)) s (recur (lt/step spec s))))
            [eff noise] (lt/relation-effects spec state :month 0)]
        (is (< 0.6 eff 1.4) "about the true 1.0 per raw unit")
        (is (< (Math/abs noise) 0.15))))))

(deftest unknown-relation-inputs-are-the-mean
  ;; a relation input the source does not know (nil) reaches the models as
  ;; 0 after standardizing and does not move the input's running mean
  (let [g (m/rng 9)
        drive (into {} (for [c countries t (range months)] [[c t] (m/normal! g)]))
        ys (into {} (for [c countries t (range (dec months))] [[c t] (< (m/next-double! g) (m/expit (- (* 1.5 (drive [c (inc t)])) 2.0)))]))
        spec {:scales [{:name :month :per 1 :horizon 1 :discount 0.99}]
              :levels [[:country countries]] :parent {} :start 0 :end 300 :forget 0.99
              :target (fn [_ place t] {:y (ys [place t]) :known-at (inc t)})
              :gauges (fn [_ _ _] [0.0]) :gauge-width {:month 1}
              :relations (fn [_ place t] {:x [(when (odd? t) (+ 100.0 (drive [place (inc t)])))] :reads []})
              :relation-width {:month 1} :relation-groups {:month {:rel/d [0]}} :relation-nest true
              :trace :inputs}
        r (lt/run spec)
        rel-ix (first (get-in (lt/layout-of spec :month 0) [:parts :rel/d]))
        even (filter #(and (even? (:origin %)) (> (:origin %) 20)) (:trace r))
        odd (filter #(and (odd? (:origin %)) (> (:origin %) 20)) (:trace r))]
    (is (every? #(= 0.0 (nth (:x %) rel-ix)) even) "unknown: z = 0")
    (is (< (Math/abs (/ (reduce + (map #(nth (:x %) rel-ix) odd)) (count odd))) 0.3)
        "the known ones centred on their own mean, near 100, not dragged toward 0")))

(deftest a-run-keeps-each-node-s-standardizer
  ;; the counts of known values per input, so a check can tell an input
  ;; still waiting for ten known values from a dead one
  (let [r (lt/run (assoc (spec (world 1)) :end 60))]
    (is (map? (:flow-std r)))
    (is (vector? (get-in r [:flow-std [:month :country] :ns])))))

(deftest a-nested-group-is-not-coupled-across-levels
  ;; a nested relation group's model reads the node's own inputs (its
  ;; flows among them) and the link; the coupling shares gauge groups'
  ;; coefficients between levels, never the all-inputs model's, so it must
  ;; not share the nested model's either, or the averaging would set the
  ;; node with a link and the levels' coupling against the node without
  ;; both. A link that is never known (nil, z = 0) leaves the nested model
  ;; the all-inputs model exactly.
  (let [g (m/rng 21)
        x (into {} (for [p (concat countries ["A" "B"]) t (range months)] [[p t] (m/normal! g)]))
        y (into {} (for [[k v] x] [k (< (m/next-double! g) (m/expit (- (* 1.5 v) 1.0)))]))
        sp {:scales [{:name :month :per 1 :horizon 1 :discount 0.99}]
            :levels [[:country countries] [:region ["A" "B"]]]
            :parent parent :start 0 :end 200 :forget 0.99 :coupling 0.2
            :without-at {:month #{:up :down :contradiction :turn :exposure :feedback}}
            :target (fn [_ place origin] {:y (y [place (inc origin)]) :known-at (inc origin)})
            :gauges (fn [_ place origin] [(x [place (inc origin)]) (m/normal! g)])
            :gauge-width {:month 2}
            :gauge-groups {:month {:credit [0] :noise [1]}}
            :relations (fn [_ _ _] {:x [nil nil] :reads []})
            :relation-width {:month 2} :relation-groups {:month {:rel/never [0 1]}} :relation-nest true}
        r (lt/run sp)]
    (doseq [level [:country :region]
            :let [all (augur.dynamic/means (lt/model r :month level :all))
                  nested (augur.dynamic/means (lt/model r :month level :rel/never))
                  ws (lt/weights r :month level)]]
      (is (= all (subvec nested 0 (count all))) (str level ": the nested model is the all-inputs model"))
      ;; and, never known anywhere, it carries no weight (a group without inputs drops out)
      (is (= 0.0 (ws :rel/never)) (str level " weights " ws)))))

(deftest an-error-not-yet-known-is-unknown-not-zero
  ;; before a node's outcomes begin (a catalogue that starts late) there is
  ;; no error to feed back: the input is unknown, standardized to the mean
  ;; and left out of the running spread, not a perfect forecast of 0 that
  ;; shrinks the spread until the first real error lands at the cap
  (let [w (world 5)
        sp (assoc (spec w) :end 359 :trace true
                  :target (let [t0 (:target (spec w))]
                            (fn [scale place origin] (when (>= origin 240) (t0 scale place origin)))))
        r (lt/run sp)
        lay (lt/layout-of sp :year 0)
        j (- (first (get-in lay [:groups :feedback])) 2)
        {:keys [n ns]} (get-in r [:flow-std [:year :country]])
        fed (count (filter (fn [{:keys [scale level reads]}]
                             (and (= :year scale) (= :country level) (some #(= :feedback (:dir %)) reads)))
                           (:trace r)))]
    (is (pos? fed) "the countries read their regions' errors once known")
    (is (< fed n))
    (is (= fed (nth ns j)) "only the known errors count toward the spread")))

(deftest a-group-without-inputs-carries-no-weight
  ;; a source that ends (a dataset that stops, a signal gone stale) leaves
  ;; its group reading zeros, the unknown's mean, at every place: an
  ;; intercept-only model under another name. While it has no input it
  ;; drops out of the averaging, weight 0, and comes back when its source
  ;; resumes
  (let [w (world 6)
        gone? (fn [t] (<= 200 t 299))
        sp (assoc (spec w) :end 400
                  :gauge-width {:month 2 :year 1}
                  :gauges (fn [scale place origin]
                            (if (= scale :month)
                              [(if (= 2 (count place)) (get-in w [:gauge place origin]) 0.3)
                               (if (gone? origin) 0.0 ((:noise w)))]
                              [((:noise w))]))
                  :gauge-groups {:month {:signal [0] :faded [1]}})
        r (lt/run sp)
        hist (into (sorted-map) (get-in r [:weights [:month :country]]))]
    (is (every? #(pos? (get-in hist [% :faded])) (range 20 200)) "weighted while it reads something")
    (is (every? #(= 0.0 (get-in hist [% :faded])) (range 200 300)) "no weight while it reads nothing")
    (is (every? #(< (Math/abs (- 1.0 (reduce + (vals (hist %))))) 1e-9) (range 200 300)) "the others' weights renormalized")
    (is (pos? (get-in hist [320 :faded])) "back when its source resumes")
    (testing "a group known at some places is not dropped"
      (is (every? #(pos? (get-in hist [% :signal])) (range 20 400))))))

(deftest the-averaging-s-weighting-is-opt-in-and-by-scale
  ;; bnm-56c.2: posterior weights by default; :weighting for every node,
  ;; :weighting-at for one scale
  (let [run #(lt/run (merge (spec (world 7)) %))
        plain (run {})
        one (run {:weighting {:rule :temper :power 1.0}})
        stacked (run {:weighting-at {:year {:rule :stack :rate 0.02 :floor 0.1}}})
        n (count (lt/weights stacked :year :country))]
    (is (= (:forecasts plain) (:forecasts one)) "a power of one is the default")
    (is (= :stack (get-in stacked [:models [:year :country] :weighting :rule])))
    (is (nil? (get-in stacked [:models [:month :country] :weighting])) "only at the scale named")
    (is (every? #(>= % (- (/ 0.1 n) 1e-12)) (vals (lt/weights stacked :year :country))))
    (is (not= (:forecasts plain) (:forecasts stacked)))))

(deftest a-link-s-coefficients-can-be-held
  ;; :hold-links: a nested link's own coefficients are not discounted, the
  ;; rest of its model is; without it every coefficient is
  (let [spec {:scales [{:name :month :per 1 :horizon 1 :discount 0.9}]
              :levels [[:country countries]] :parent {} :start 0 :end 30 :forget 0.99
              :target (fn [_ place t] {:y (odd? (+ t (count place))) :known-at (inc t)})
              :gauges (fn [_ _ _] [0.0]) :gauge-width {:month 1}
              :relations (fn [_ _ _] {:x [0.0] :reads []})
              :relation-width {:month 1} :relation-groups {:month {:rel/x [0]}}
              :relation-nest true :shrink 0.5}
        lay (lt/layout-of spec :month 0)
        link (first (get-in lay [:parts :rel/x]))
        held (lt/run (assoc spec :hold-links true))
        plain (lt/run spec)
        var-of (fn [r grp i] (let [mdl (lt/model r :month :country grp)
                                   pos (.indexOf ^java.util.List (vec (:inputs mdl)) i)
                                   k (:k mdl)]
                               (aget ^doubles (:c mdl) (+ (* pos k) pos))))]
    ;; the link reads 0 everywhere: no row informs it, only the discount moves it
    (is (< (Math/abs (- (var-of held :rel/x link) 0.5)) 1e-9) "held: its prior variance")
    (is (> (var-of plain :rel/x link) 5.0) "discounted: grown")
    (is (< (Math/abs (- (var-of held :rel/x 0) (var-of plain :rel/x 0))) 1e-12) "the rest as before")
    (is (every? true? (map #(< (Math/abs (- (:p %1) (:p %2))) 1e-12) (:forecasts held) (:forecasts plain)))
        "an input that is 0 everywhere moves nothing")))

(deftest a-finer-state-can-leave-out-what-came-down
  ;; :up-net-of-downscale (bnm-56c.2): a node whose offset comes from a
  ;; coarser forecast passes up its log odds less the coarser part of that
  ;; offset (pooled with what is known, that part's share), so the coarser
  ;; node does not read its own forecast back through it; its forecast is
  ;; unchanged
  (let [w (world 1)
        base (assoc (spec w) :trace :inputs :downscale {:month {:from :year}} :downscale-pool 0.5
                    :offset (fn [scale _ _] (when (= scale :month) -3.0)))
        plain (lt/run base)
        net (lt/run (assoc base :up-net-of-downscale true))
        latest (fn [r place t] (some-> (get-in r [:book [:year place]]) (rsubseq < t) first val))
        months (fn [r] (for [[[s place] byo] (:book r) :when (= :month s) [t e] byo :when (> t 24)] [place t e]))]
    (testing "the month's own forecast at the first origin is the same"
      (is (= (first (:forecasts plain)) (first (:forecasts net)))))
    (testing "its state is its log odds less half the year's scaled forecast"
      (is (seq (months net)))
      (is (every? (fn [[place t {:keys [p s]}]]
                    (let [y (latest net place t)
                          down (* 0.5 (lt/window-log-odds (:p y) (/ 1.0 12.0)))]
                      (< (Math/abs (- s (- (lt/logit-of p) down))) 1e-9)))
                  (months net))))
    (testing "where nothing comes down, the state is the log odds"
      (is (every? (fn [[_ t {:keys [p s]}]] (or (> t 24) (< (Math/abs (- s (lt/logit-of p))) 1e-9)))
                  (for [[[sc place] byo] (:book net) :when (= :month sc) [t e] byo :when (<= t 11)] [place t e]))))
    (is (not= (:forecasts plain) (:forecasts net)) "the year reads other states, so the forecasts move")))

(deftest what-came-down-is-measured-at-the-offset-the-state-is-read-at
  ;; review of step 1, finding 6: under :downscale-uncertainty the node's
  ;; mean offset is logit(Σ w expit(o_i)), not Σ w o_i; the part that came
  ;; down is that mean offset less the known part's share, so the state
  ;; passed up (the combined forecast's, or the reference's) is net of
  ;; exactly what came down, with no Jensen gap
  (doseq [extra [{} {:state-from :reference}]]
    (let [w (world 1)
          r (lt/run (merge (spec w) {:trace :inputs :downscale {:month {:from :year}} :downscale-pool 0.5
                                     :downscale-uncertainty true :up-net-of-downscale true
                                     :offset (fn [scale _ _] (when (= scale :month) -3.0))}
                           extra))
          rows (filter #(and (= :month (:scale %)) (> (:origin %) 24)) (:trace r))]
      (is (seq rows))
      (is (every? (fn [{:keys [place origin o]}]
                    (let [{:keys [s p]} (get-in r [:book [:month place] origin])]
                      (< (Math/abs (- s (- (lt/logit-of p) (- o (* 0.5 -3.0))))) 1e-9)))
                  rows)
          extra))))

(deftest the-finer-states-can-be-read-a-period-late
  ;; :up-lag (bnm-56c.2's loop): a node reads its finer scales' states over
  ;; the period before its last, not its last, so the quarters a year's own
  ;; forecast came down to are not read back the next period; its children
  ;; at its own scale are read as before
  (let [w (world 5)
        reads-of (fn [r] (for [{:keys [scale origin reads]} (:trace r) :when (= :year scale)
                               {s :scale o :origin dir :dir} reads :when (and (= :up dir) (= :month s))]
                           [origin o]))
        plain (lt/run (assoc (spec w) :end 200 :trace true))
        lagged (lt/run (assoc (spec (world 5)) :end 200 :trace true :up-lag {:year 1}))]
    (is (some (fn [[t o]] (> o (- t 12))) (reads-of plain)) "without it, this period's months")
    (is (seq (reads-of lagged)))
    (is (every? (fn [[t o]] (<= (- t 23) o (- t 12))) (reads-of lagged)) "with it, the period before")
    (is (not= (:forecasts plain) (:forecasts lagged)))))

(deftest the-weights-can-have-a-prior
  ;; :weight-prior (bnm-56c.2): the averaging starts from the shares named
  ;; and fades toward them; without it, equal weights
  (let [run #(lt/run (merge (spec (world 6)) %))
        plain (run {})
        favoured (run {:weight-prior {:base 0.9}})
        first-ws (fn [r] (second (first (get-in r [:weights [:year :country]]))))]
    (is (= (:forecasts plain) (:forecasts (run {:weight-prior {}}))) "an empty prior is none")
    (is (> (:base (first-ws favoured)) 0.85) (first-ws favoured))
    (is (not= (:forecasts plain) (:forecasts favoured)))))

(deftest evidence-weighting-sets-links-against-the-node-without-them
  ;; bnm-56c.2's ranked increments (augur's :evidence): the base model is the
  ;; reference, a nested link's model is set against the all-inputs model
  (let [spec {:scales [{:name :month :per 1 :horizon 1 :discount 0.9}]
              :levels [[:country countries]] :parent {} :start 0 :end 40 :forget 0.99
              :target (fn [_ place t] {:y (odd? (+ t (count place))) :known-at (inc t)})
              :gauges (fn [_ _ _] [0.0]) :gauge-width {:month 1}
              :relations (fn [_ place t] {:x [(if (odd? (+ t (count place))) 1.0 -1.0)] :reads []})
              :relation-width {:month 1} :relation-groups {:month {:rel/x [0]}}
              :relation-nest true}
        r (lt/run (assoc spec :weighting {:rule :evidence :scale 0.005}))
        wt (get-in r [:models [:month :country] :weighting])
        ws (lt/weights r :month :country)]
    (is (= :base (:base wt)))
    (is (= {:rel/x :all} (:parents wt)))
    (is (< (Math/abs (- 1.0 (reduce + (vals ws)))) 1e-9))
    (is (> (:rel/x ws) 0.5) "a link that reads the outcome earns most of the weight")))

(deftest group-shrinkage-on-one-model
  ;; bnm-56c.2 (B): one all-inputs model, each group of its inputs shrunk by
  ;; its own scale (augur's :group-shrink), the scales recorded beside the
  ;; weights; opt-in
  (let [run #(lt/run (merge (spec (world 8)) {:only #{:all}} %))
        plain (run {})
        shrunk (run {:group-shrink {:tau 0.5}})
        lay (lt/layout-of (spec (world 8)) :year 0)
        mdl (lt/model shrunk :year :country :all)
        pos (zipmap (:inputs mdl) (range))
        ws (lt/weights shrunk :year :country)]
    (is (nil? (:gshrink (lt/model plain :year :country :all))))
    (is (= (set (for [[g ix] (:groups lay) :when (and (not (#{:base :all} g)) (seq ix))] (set (map pos ix))))
           (set (map set (get-in mdl [:gshrink :groups])))))
    (is (= 1.0 (:all ws)))
    (is (seq (filter #(= "scale" (namespace %)) (keys ws))) ws)
    (is (not= (:forecasts plain) (:forecasts shrunk)))))

;; Loop audit, Round 1 (bnm-56c): the node's combined forecast must not
;; feed its own models. Every route a node's state comes back by is on:
;; its own state, :up through the months' offset from the year (pooled
;; with what is known), :down from its ancestors and coarser scales,
;; exposure, and the feedback errors.
(defn- loop-spec [w]
  (assoc (spec w) :trace :inputs
         :downscale {:month {:from :year}} :downscale-pool 0.5 :downscale-uncertainty true
         :offset (fn [scale _ _] (when (= scale :month) -2.0))
         :exposure (fn [_ place t] [(Math/sin (/ (+ t (count place)) 7.0))]) :exposure-width 1
         :coupling 0.3))

(defn- by-row [r] (into {} (for [{:keys [scale place origin x o]} (:trace r)] [[scale place origin] (cons o x)])))

(defn- book-states [r]
  (into {} (for [[cell byo] (:book r) [t e] byo] [[cell t] [(:s e) (:p e) (:f e) (:q e)]])))

(defn- max-gap
  "The largest difference between two runs' traced inputs (or another
  {key [numbers]} view of them)."
  ([a b] (max-gap by-row a b))
  ([view a b]
   (let [a (view a) b (view b)]
     (assert (= (set (keys a)) (set (keys b))))
     (reduce max 0.0 (for [[k va] a d (map - va (b k))] (Math/abs (double d)))))))

(def ^:private tempered {:weighting {:rule :temper :power 0.01}})

(defn- loop-run [extra] (lt/run (merge (loop-spec (world 7)) {:end 300} extra)))

(deftest c7-states-and-inputs-are-the-same-under-any-weighting
  (testing "today the weighting changes the inputs its models read"
    (is (> (max-gap (loop-run {}) (loop-run tempered)) 1e-3)))
  (testing "with states from the reference model, every model reads the same inputs"
    (let [a (loop-run {:state-from :reference})
          b (loop-run (merge tempered {:state-from :reference}))]
      (is (< (max-gap a b) 1e-12) (max-gap a b))
      (is (< (max-gap book-states a b) 1e-12) (max-gap book-states a b))
      (is (not= (map :p (:forecasts a)) (map :p (:forecasts b))) "the combination is still what is issued")
      (testing "the book keeps the state apart from the issued forecast"
        (let [rows (filter #(and (= :year (:scale %)) (= :country (:level %))) (:trace a))
              {:keys [place origin x o]} (last rows)
              e (get-in a [:book [:year place] origin])
              issued (some #(when (and (= :year (:scale %)) (= place (:place %)) (= origin (:origin %))) (:p %)) (:forecasts a))]
          (is (= issued (get-in e [:issued :p])))
          (is (< (Math/abs (- (:s e) (lt/logit-of (:p e)))) 1e-12))
          (is (< (Math/abs (- (:p e) (augur.dynamic/predict (lt/model a :year :country :all) x o))) 1e-12))))))
  (testing "another reference gives other states"
    (is (> (max-gap (loop-run {:state-from :reference :end 200}) (loop-run {:state-from :base :end 200})) 1e-3)))
  (testing ":state-from is pluggable: a function of the node and its models gives its state, an open map"
    (let [by-fn (loop-run {:state-from (fn [{:keys [models x o os]}]
                                         (let [st (lt/model-state (:all models) x o os)]
                                           (assoc st :s (lt/logit-of (:p st)) :z 1.0)))})
          by-key (loop-run {:state-from :reference})]
      (is (< (max-gap by-fn by-key) 1e-12))
      (is (= (map :p (:forecasts by-fn)) (map :p (:forecasts by-key))))
      (is (every? #(= 1.0 (:z %)) (mapcat vals (vals (:book by-fn)))) "what else it returns is kept")))
  (is (thrown? clojure.lang.ExceptionInfo (loop-run {:state-from :nope :end 20})) "a reference the node does not average"))

(deftest c6-no-node-reads-its-own-issued-forecast
  ;; with the issued forecasts made as different as the weighting can make
  ;; them (nearly even weights against the posterior's selection), every
  ;; state, every error fed back and so every read is the same: nothing a
  ;; node reads is its issued forecast
  (let [a (loop-run {:state-from :reference})
        b (loop-run {:state-from :reference :weighting {:rule :temper :power 1e-6}})
        errs (fn [r] (into {} (for [{:keys [scale place origin y]} (:forecasts r) :when (some? y)]
                                [[scale place origin] [(- (if y 1.0 0.0) (get-in r [:book [scale place] origin :p]))]])))]
    (is (> (reduce max (map #(Math/abs (- (:p %1) (:p %2))) (:forecasts a) (:forecasts b))) 0.01) "the issued forecasts differ")
    (is (< (max-gap book-states a b) 1e-12))
    (is (< (max-gap errs a b) 1e-12))
    (is (< (max-gap a b) 1e-12))))

(deftest the-own-state-read-is-recorded
  ;; issue 19: the node's read of its own last state goes through the sheaf
  ;; (latest-before, :self), so the read audit sees the loop
  (let [r (lt/run (assoc (spec (world 2)) :end 60 :trace true))]
    (is (every? (fn [{:keys [scale place origin reads]}]
                  (let [own (filter #(= :self (:dir %)) reads)
                        before (some-> (get-in r [:book [scale place]]) (rsubseq < origin) first key)]
                    (if before
                      (= [{:dir :self :scale scale :place place :origin before}] (vec own))
                      (empty? own))))
                (:trace r)))
    (is (some (fn [{:keys [reads]}] (some #(= :self (:dir %)) reads)) (:trace r)))))

(defn- late-run
  "The synthetic run with the year's outcomes learned two years after its
  next period, as the real year rows are (learned at once, the state that
  scores a row is the one that issued it)."
  [extra]
  (let [sp (spec (world 3))
        late (fn [s p o] (when-let [tg ((:target sp) s p o)] (cond-> tg (= s :year) (update :known-at + 24))))]
    (lt/run (merge sp {:end 300 :target late} extra))))

(deftest c9-evidence-can-be-scored-as-issued
  ;; issue 2: each pending row carries every model's predictive at its
  ;; origin (:lp); with :evidence-at :issue the averaging scores it with that
  (let [learn (late-run {})
        issue (late-run {:evidence-at :issue :trace :inputs})]
    (is (= :issue (get-in issue [:models [:year :country] :evidence-at])))
    (is (nil? (get-in learn [:models [:year :country] :evidence-at])))
    (is (not= (lt/weights learn :year :country) (lt/weights issue :year :country)))
    (is (= (take 6 (:forecasts learn)) (take 6 (:forecasts issue))) "the same until a row is learned")
    (testing "each model's evidence is the log score of the forecast it issued"
      (let [ys (into {} (for [{:keys [scale place origin y]} (:forecasts issue)] [[scale place origin] y]))
            last-t (apply max (map :origin (filter #(= :year (:scale %)) (:forecasts issue))))
            learned (for [{:keys [scale level place origin lp]} (:trace issue)
                          :when (and (= :year scale) (= :country level) (some? (ys [:year place origin]))
                                     (<= (+ origin 36) last-t))]
                      [(ys [:year place origin]) lp])
            score (fn [g] (reduce + (for [[y lp] learned
                                          :let [{:keys [f q]} (lp g)
                                                p (m/expit (/ f (Math/sqrt (+ 1.0 (/ (* Math/PI q) 8.0)))))]]
                                      (Math/log (if y p (- 1.0 p))))))
            [ll n] (get-in issue [:evidence [:year :country] :all])]
        (is (= n (count learned)))
        (is (< (Math/abs (- ll (score :all))) 1e-9) [ll (score :all)])
        (is (< (Math/abs (- (first (get-in issue [:evidence [:year :country] :base])) (score :base))) 1e-9))))))

(defn- lp-p
  "The probability an issued predictive {:f :q} scores an onset at."
  [{:keys [f q]}]
  (m/expit (/ f (Math/sqrt (+ 1.0 (/ (* Math/PI q) 8.0))))))

(deftest c9-the-issued-predictive-is-the-forecast-issued
  ;; Round 1 review: under :downscale-uncertainty a month node issues the
  ;; mixture over the year's offsets, so each model's :lp must score that
  ;; mixture, not the one mean offset; weighted by the node's weights, the
  ;; models' lp give back the p it issued
  (let [r (loop-run {:state-from :reference :evidence-at :issue :end 120})
        ws (into {} (for [[k hist] (:weights r) [t w] hist] [[k t] w]))
        rows (filter #(and (:lp %) (#{:month :year} (:scale %))) (:trace r))
        gap (fn [{:keys [scale level origin p lp]}]
              (let [w (ws [[scale level] origin])]
                (Math/abs (- p (reduce + (for [[g pr] lp] (* (get w g 0.0) (lp-p pr))))))))]
    (is (some #(= :month (:scale %)) rows))
    (is (< (reduce max (map gap (filter #(= :month (:scale %)) rows))) 1e-9) "month nodes, offsets mixed")
    (is (< (reduce max (map gap (filter #(= :year (:scale %)) rows))) 1e-9) "year nodes, one offset")))

(deftest the-state-from-options-compose
  (testing ":up-net-of-downscale applies to a reference state: its log odds less what came down"
    (let [a (loop-run {:state-from :reference :end 60})
          b (loop-run {:state-from :reference :up-net-of-downscale true :end 60})
          month (fn [r] (for [[[s _] byo] (:book r) :when (= :month s) [t e] byo] [t e]))]
      (is (every? (fn [[_ e]] (< (Math/abs (- (:s e) (lt/logit-of (:p e)))) 1e-12)) (month a)) "without it, the state's log odds")
      (is (some (fn [[_ e]] (> (Math/abs (- (:s e) (lt/logit-of (:p e)))) 1e-6)) (month b))
          "with it, the log odds less the offset that came down")))
  (testing ":state-from :reference needs the all-inputs model"
    (let [e (try (loop-run {:state-from :reference :only #{:base :gauges} :end 20}) nil
                 (catch clojure.lang.ExceptionInfo e e))]
      (is (some? e))
      (is (re-find #":all" (str (ex-message e)))))))

;; -- recursive step 2: the world state at the year node (loop audit Round 2) --------

(def ^:private wcountries (mapv #(str (if (< % 6) "a" "b") %) (range 12)))
(def ^:private wparent (merge (into {} (for [c wcountries] [c (str (first c))])) {"a" "W" "b" "W"}))

(defn- momentum-world
  "World price momentum in blocks of 24 months at a random level; every
  country's chance of an onset in the year after t rises with the
  momentum known at t, plus a little country noise."
  [seed]
  (let [g (m/rng seed)
        blocks (vec (repeatedly (inc (quot months 24)) #(- (* 3.0 (m/next-double! g)) 1.5)))
        mom (mapv (fn [t] (+ (blocks (quot t 24)) (* 0.2 (m/normal! g)))) (range months))
        crisis (into {} (for [c wcountries]
                          [c (into {} (for [t (range 11 months 12)]
                                        [t (< (m/next-double! g) (m/expit (+ -2.0 (* 1.8 (mom t)) (* 0.2 (m/normal! g)))))]))]))]
    {:mom mom :crisis crisis :noise (fn [] (m/normal! g))}))

(defn- world-gauge-spec [w]
  {:scales [{:name :year :per 12 :horizon 12 :discount 0.995}]
   :levels [[:country wcountries] [:region ["a" "b"]]]
   :parent wparent :start 0 :end (dec months) :forget 0.99
   :target (fn [_ place t]
             (let [cs (if (> (count place) 1) [place] (filter #(= place (wparent %)) wcountries))
                   ys (keep #(get-in w [:crisis % t]) cs)]
               (when (and (seq ys) (< (+ t 12) months)) {:y (boolean (some true? ys)) :known-at (+ t 12)})))
   :gauges (fn [_ _ _] [((:noise w))])
   :gauge-width {:year 1}})

(defn- with-world-group [sp w]
  (assoc sp :world-gauges (fn [_ place t] {:x [((:mom w) t) (* (if (= \a (first place)) 1.0 0.5) ((:mom w) t))]
                                           :reads [{:dir :world :series :mom :period t :known-at t}]})
         :world-width {:year 2}))

(defn- brier [fs] (let [fs (filter #(some? (:y %)) fs)] (/ (reduce + (map (fn [{:keys [p y]}] (let [d (- (if y 1.0 0.0) p)] (* d d))) fs)) (count fs))))

(deftest test-3a-the-year-node-tracks-a-planted-world-state
  ;; Without the world group the year node cannot track the world's level
  ;; (its own gauges are noise); with it, entered in the all-inputs model
  ;; (which the reference reads), it must, by a fixed margin
  (let [w (momentum-world 21)
        late (fn [r] (filter #(and (> (count (:place %)) 1) (> (:origin %) 240)) (:forecasts r)))]
    (doseq [extra [{} {:state-from :reference :evidence-at :issue}]]
      (let [sp (merge (world-gauge-spec w) extra)
            without (lt/run sp)
            with (lt/run (with-world-group sp w))]
        (is (< (+ (brier (late with)) 0.01) (brier (late without))) [extra (brier (late with)) (brier (late without))])
        (is (> (+ (get (lt/weights with :year :country) :world-gauges 0.0) (get (lt/weights with :year :country) :all 0.0)) 0.5)
            (lt/weights with :year :country))))
    (testing "the group is read by the all-inputs model, so a reference state carries it"
      (let [lay (lt/layout-of (with-world-group (world-gauge-spec w) w) :year 0)]
        (is (= 2 (count (get-in lay [:groups :world-gauges]))))
        (is (every? (set (get-in lay [:groups :all])) (get-in lay [:groups :world-gauges])))))
    (testing "its reads are the node's reads, none after the origin"
      (let [r (lt/run (assoc (with-world-group (world-gauge-spec w) w) :trace true :end 120))
            wr (for [{:keys [origin reads]} (:trace r) rd reads :when (= :world (:dir rd))] [origin rd])]
        (is (seq wr))
        (is (every? (fn [[o rd]] (<= (:known-at rd) o)) wr))))
    (testing "off, the layout is the one without it"
      (is (= (lt/layout-of (world-gauge-spec w) :year 0)
             (lt/layout-of (assoc (world-gauge-spec w) :world-width {:year 0}) :year 0))))))

;; -- Test 4: a quarter can depart from a stale year offset --------------------------

(defn- stale-offset-world
  "A world price that jumps to a new level every 60 months; each month's
  onsets, in twelve countries, follow the price now. The year node sees
  the price a year late, so after each jump its forecast, the months'
  offset, is stale for a year."
  [seed]
  (let [g (m/rng seed)
        blocks (vec (repeatedly (inc (quot months 60)) #(- (* 3.0 (m/next-double! g)) 1.5)))
        price (mapv #(blocks (quot % 60)) (range months))
        events (into {} (for [c wcountries]
                          [c (mapv (fn [t] (< (m/next-double! g) (m/expit (+ -3.0 (* 1.5 (price t)))))) (range months))]))]
    {:price price :events events}))

(defn- stale-spec [w]
  {:scales [{:name :month :per 1 :horizon 1 :discount 0.99}
            {:name :year :per 12 :horizon 12 :discount 0.995}]
   :levels [[:country wcountries]]
   :parent {} :start 0 :end (dec months) :forget 0.99
   :target (fn [scale place t]
             (case scale
               :month (when (< (inc t) months) {:y (get-in w [:events place (inc t)]) :known-at (inc t)})
               :year (when (< (+ t 12) months)
                       {:y (boolean (some #(get-in w [:events place %]) (range (inc t) (+ t 13)))) :known-at (+ t 12)})))
   :gauges (fn [scale _ t] [(if (= scale :month) ((:price w) t) ((:price w) (max 0 (- t 12))))])
   :gauge-width {:month 1 :year 1}
   :offset (fn [scale _ _] (when (= scale :month) -3.0))
   :downscale {:month {:from :year}} :downscale-pool 0.5 :downscale-uncertainty true})

(deftest test-4-a-quarter-departs-from-a-stale-offset
  ;; :downscale-learn: the pool weight on the year's offset is learned (a
  ;; core input, read by every model) instead of fixed at 0.5, so after a
  ;; jump that only the finer node's gauge sees it can leave the stale
  ;; year. Measured, not large: over three worlds the months in the 15
  ;; after each jump gain +0.0018 nats a row on average (one world -0.0002)
  (let [after-shift (fn [r] (filter #(and (= :month (:scale %)) (> (:origin %) 240) (< (mod (:origin %) 60) 15)) (:forecasts r)))
        runs (vec (for [seed [5 6 7]
                        :let [w (stale-offset-world seed)]]
                    [(lt/run (stale-spec w)) (lt/run (assoc (stale-spec w) :downscale-learn {:var 1.0}))]))
        gains (for [[fixed learned] runs] (- (log-score (after-shift learned)) (log-score (after-shift fixed))))
        [_ learned] (first runs)]
    (is (> (/ (reduce + gains) 3.0) 0.001) (vec gains))
    (testing "the pool input is core: every model reads it"
      (let [pool (:pool (lt/layout-of (assoc (stale-spec (stale-offset-world 5)) :downscale-learn {:var 1.0}) :month 0))]
        (is (= 1 (count pool)))
        (is (every? (fn [g] (some #{(first pool)} (:inputs (lt/model learned :month :country g))))
                    (keys (get-in learned [:models [:month :country] :models]))))))
    (testing "only where a coarser node comes down"
      (is (empty? (:pool (lt/layout-of (assoc (stale-spec (stale-offset-world 5)) :downscale-learn {:var 1.0}) :year 0)))))))

;; -- bnm-56c.22: learning at the offsets issued, not their mean ----------------------

(deftest learning-rows-over-the-offset-mixture
  (testing "a row issued over several offsets is learned at each, weighted"
    (is (= [{:x [1.0] :y true :o -1.0 :w 0.25 :issued {:a 1}} {:x [1.0] :y true :o 1.0 :w 0.75 :issued {:a 1}}]
           (lt/learning-rows [{:x [1.0] :y true :o 0.3 :os [[0.25 -1.0] [0.75 1.0]] :issued {:a 1}}] true)))
    (is (= [{:x [1.0] :y false :o 0.3}] (lt/learning-rows [{:x [1.0] :y false :o 0.3}] true)) "one offset: as it is")
    (is (= [{:x [1.0] :y true :o 0.3 :issued {:a 1}}]
           (lt/learning-rows [{:x [1.0] :y true :o 0.3 :os [[0.25 -1.0] [0.75 1.0]] :issued {:a 1}}] false))
        "off: the mean offset, as the base learns"))
  (let [w (world 1)
        sp (assoc (spec w) :downscale {:month {:from :year}} :downscale-pool 0.5 :downscale-uncertainty true
                  :offset (fn [scale _ _] (when (= scale :month) -3.0)) :end 200)
        a (lt/run sp)
        b (lt/run (assoc sp :learn-offsets :mixture))]
    (is (not= (:forecasts a) (:forecasts b)) "the months learn other coefficients")
    (is (= (filter #(= :year (:scale %)) (take 30 (:forecasts a))) (filter #(= :year (:scale %)) (take 30 (:forecasts b)))))))

;; -- fix 2: states that hold when the loop is cut ------------------------------------
;; Under :state-from :reference a node passes on the all-inputs model's
;; predictive. With many inputs learned from few origins that model's
;; linear predictor is so uncertain that its predictive sits near 0.5 and
;; swings as the uncertainty falls (the food year node in 2005-2010: a
;; variance of 20-58 in log odds). The synthetic world: a planted world
;; momentum the year node reads, twenty gauges that are the same at every
;; place and carry nothing, rows learned three years late.

(defn- swing-world [seed]
  (let [g (m/rng seed)
        blocks (vec (repeatedly (inc (quot months 24)) #(- (* 3.0 (m/next-double! g)) 1.5)))
        mom (mapv (fn [t] (+ (blocks (quot t 24)) (* 0.2 (m/normal! g)))) (range months))
        tnoise (vec (for [_ (range months)] (vec (repeatedly 21 #(m/normal! g)))))
        crisis (into {} (for [c wcountries]
                          [c (into {} (for [t (range 11 months 12)]
                                        [t (< (m/next-double! g) (m/expit (+ -2.5 (* 1.2 (mom t)) (* 0.2 (m/normal! g)))))]))]))]
    {:mom mom :crisis crisis :tnoise tnoise}))

(defn- swing-spec [w extra?]
  {:scales [{:name :year :per 12 :horizon 12 :discount 0.998}]
   :levels [[:country wcountries] [:region ["a" "b"]] [:world ["W"]]]
   :parent wparent :start 0 :end (dec months) :forget 0.995 :shrink 0.1
   :target (fn [_ place t]
             (let [cs (cond (= place "W") wcountries (> (count place) 1) [place] :else (filter #(= place (wparent %)) wcountries))
                   ys (keep #(get-in w [:crisis % t]) cs)]
               (when (and (seq ys) (< (+ t 12) months)) {:y (boolean (some true? ys)) :known-at (+ t 36)})))
   :gauges (fn [_ _ t] (subvec ((:tnoise w) t) 0 20))
   :gauge-width {:year 20}
   ;; the planted momentum, and with extra? one more column that carries nothing
   :world-gauges (fn [_ _ t] {:x (cond-> [((:mom w) t)] extra? (conj (get-in w [:tnoise t 20]))) :reads []})
   :world-width {:year (if extra? 2 1)}
   :state-from :reference :evidence-at :issue})

(defn- swing-term
  "The planted momentum entered once per origin (bnm.world-term, fix 3),
  with the extra column in the term when extra?: the countries' offset."
  [w extra?]
  (let [term (wt/term-fn {:gauges (fn [t] (cond-> [((:mom w) t)] extra? (conj (get-in w [:tnoise t 20]))))
                          :origins (vec (range 11 months 12))
                          :outcome (fn [t] (when (< (+ t 12) months)
                                             {:share (/ (count (filter #(get-in w [:crisis % t]) wcountries)) (double (count wcountries)))
                                              :n (count wcountries) :known-at (+ t 36)}))})]
    {:world-offset (fn [_ place t] (when (= 2 (count place)) {:x (:x (term t)) :reads []}))}))

(defn- swing-measures
  "Over origins from year 10, the countries' states: their mean distance
  from the planted log odds, the correlation of their mean with it, and the
  mean change one extra column that carries nothing makes, in the
  all-inputs model's world group (:noise) and, with `term?`, in the world
  term (:noise-term)."
  [extra seeds & [term?]]
  (let [ms (for [seed seeds
                 :let [w (swing-world seed)
                       with-term (fn [sp extra?] (cond-> sp term? (merge (swing-term w extra?))))
                       a (lt/run (merge (with-term (swing-spec w false) false) extra))
                       b (lt/run (merge (with-term (swing-spec w true) false) extra))
                       c (when term? (lt/run (merge (with-term (swing-spec w false) true) extra)))
                       ts (range (+ 11 120) months 12)
                       st (fn [r t c] (get-in r [:book [:year c] t :s]))
                       truth (fn [t] (+ -2.5 (* 1.2 ((:mom w) t))))
                       mean-s (map (fn [t] (/ (reduce + (map #(st a t %) wcountries)) (count wcountries))) ts)
                       tr (map truth ts)
                       n (count ts) ma (/ (reduce + mean-s) n) mt (/ (reduce + tr) n)
                       cov (reduce + (map #(* (- %1 ma) (- %2 mt)) mean-s tr))
                       sd (fn [xs mu] (Math/sqrt (reduce + (map #(let [d (- % mu)] (* d d)) xs))))
                       gap (fn [b] (let [ds (for [t ts c wcountries] (Math/abs (- (st a t c) (st b t c))))] (/ (reduce + ds) (count ds))))]]
             (cond-> {:dist (/ (reduce + (for [t ts c wcountries] (Math/abs (- (st a t c) (truth t))))) (* n (count wcountries)))
                      :corr (/ cov (* (sd mean-s ma) (sd tr mt)))
                      :noise (gap b)}
               c (assoc :noise-term (gap c))))]
    (into {} (for [k (keys (first ms))] [k (/ (reduce + (map k ms)) (count ms))]))))

(deftest fix-2-states-hold-under-many-inputs
  ;; Chosen on this world and on the real food year node's states (no
  ;; outcome read) before any rescoring run: the base model as the
  ;; reference, with the world's term (fix 3) in its offset. Measured here
  ;; over ten worlds: the all-inputs reference correlates 0.32 with the
  ;; planted log odds, sits 1.08 from it and moves 0.15 for a column that
  ;; carries nothing; its prior scaled per input (:shrink-per-input 0.5,
  ;; the knee of 0.1 to 2) 0.35, 0.97, 0.06; the base with the term 0.94,
  ;; 0.56 and exactly 0 (0.16 when the column enters the term itself). An
  ;; equal pool of the models (0.17) and the all-inputs model shrunk toward
  ;; the base by its own variance (0.24) track less; damping toward the
  ;; parent was not tried: a parent's state is the chance of any onset
  ;; among its children (0.94-0.999 at the world node for food), not a
  ;; child's level.
  (let [seeds (range 11 21)
        wide (swing-measures {} seeds)
        scaled (swing-measures {:shrink-per-input 0.5} seeds)
        held (swing-measures {:state-from :base} seeds true)]
    (testing "the all-inputs model at :shrink 0.1 swings (the failure)"
      (is (> (:noise wide) 0.08) wide)
      (is (< (:corr wide) 0.5) wide))
    (testing "the base with the world's term holds: a column outside the term moves no state"
      (is (= 0.0 (:noise held)) held)
      (is (< (:dist held) (* 0.7 (:dist wide))) [held wide])
      (is (< (:noise-term held) 0.25) held))
    (testing "and tracks the planted signal"
      (is (> (:corr held) 0.85) held))
    (testing "the per-input prior alone halves the swing but tracks no better"
      (is (< (:noise scaled) (* 0.5 (:noise wide))) [scaled wide])
      (is (< (:corr scaled) 0.5) scaled))
    (testing "C7: the states do not read the weights"
      (doseq [extra [{:state-from :base :world-offset (fn [_ place t] (when (= 2 (count place)) {:x (Math/sin t) :reads []}))}
                     {:state-from :reference :shrink-per-input 0.5}]]
        (let [a (loop-run extra)
              b (loop-run (merge tempered extra))]
          (is (< (max-gap book-states a b) 1e-12))
          (is (< (max-gap a b) 1e-12)))))))

(deftest fix-2-the-shrinkage-is-by-the-node-s-width
  (let [w (swing-world 11)
        r (lt/run (merge (swing-spec w false) {:shrink-per-input 1.0 :end 11}))
        all (get-in r [:models [:year :country] :models :all])
        k (:k all)
        n (dec k)
        diag (fn [i] (nth (:c all) (+ (* i k) i)))]
    (is (= 31 k) "20 gauges, 10 flows and the world column")
    (testing "each non-core input's prior variance is 1/n (one period's discount on it)"
      (is (every? #(< (Math/abs (- (* n (diag %) 0.998) 1.0)) 1e-9) (range 1 k)) (mapv diag (range 1 k))))))

(defn- level-world
  "Six countries at a constant onset rate of 0.15 over 50 years, a year node
  whose offset is climatology and whose rows resolve 42 months after the
  origin (as food's year node does), the prior's counts `prior` before any
  is resolved."
  [prior extra]
  (let [g (m/rng 21)
        ys (into {} (for [c countries t (range 700)] [[c t] (< (m/next-double! g) 0.15)]))]
    (lt/run (merge {:scales [{:name :year :per 12 :horizon 24 :discount 0.998}]
                    :levels [[:country countries]]
                    :parent {} :start 0 :end 599 :forget 0.995
                    :offset (fn [_ _ _] nil)
                    :clim-prior (fn [_ _] prior)
                    :target (fn [_ place t] {:y (ys [place (+ t 24)]) :known-at (+ t 42)})
                    :gauges (fn [_ _ _] [])
                    :gauge-width {:year 0}}
                   extra))))

(deftest bnm-56c-27-a-change-of-climatology-decays
  ;; two runs that differ only in the climatology the node issues at before
  ;; its own outcomes resolve (the prior's 0.025 against 0.6, 4.1 in log
  ;; odds): once its own rate takes over, the gap between them is what the
  ;; initial condition still carries. Learned at the offset it was issued
  ;; at, the intercept keeps the old level and adds it to the new one; the
  ;; gain is the gap 10-30 years on over the initial one
  (let [late (fn [r] (let [fs (filter #(< 120 (:origin %) 360) (:forecasts r))]
                       (/ (reduce + (map #(lt/logit-of (:p %)) fs)) (count fs))))
        lo [2 100] hi [60 100]
        start-gap (- (lt/logit-of (/ 60.5 101)) (lt/logit-of (/ 2.5 101)))
        gain (fn [extra] (/ (- (late (level-world hi extra)) (late (level-world lo extra))) start-gap))]
    (testing "issue-time offsets (the base): the old level persists, and overshoots"
      (is (< (gain {}) -0.2) (gain {})))
    (testing ":clim-learn :current: the change decays, gain near 0"
      (is (< (Math/abs (gain {:clim-learn :current})) 0.02) (gain {:clim-learn :current})))
    (testing "and the level is the rate's"
      (is (< (Math/abs (- (late (level-world hi {:clim-learn :current})) (lt/logit-of 0.15))) 0.6)))
    (testing "an unknown value is refused"
      (is (thrown? clojure.lang.ExceptionInfo (level-world lo {:clim-learn :issue}))))))

(deftest bnm-56c-27-reanchor-moves-every-offset
  (is (= {:o 1.5 :os [[0.5 1.0] [0.5 2.0]] :clim -2.0}
         (lt/reanchor {:o 1.0 :os [[0.5 0.5] [0.5 1.5]] :clim -2.0} 0.5)))
  (is (= {:o -1.0} (lt/reanchor {:o -1.5} 0.5))))

(defn- pre-information-world
  "Six countries whose one flow input (a relation) reads `pre` before month
  120, when their outcomes start, and a signal after; the first rows
  resolve at 155; `extra` merged into the spec."
  [pre extra]
  (let [g (m/rng 5)
        sig (into {} (for [c countries t (range 400)] [[c t] (m/normal! g)]))
        ys (into {} (for [c countries t (range 400)] [[c t] (< (m/next-double! g) (m/expit (- (sig [c t]) 1.5)))]))]
    (lt/run (merge
             {:scales [{:name :year :per 12 :horizon 12 :discount 0.998}]
              :levels [[:country countries]]
              :parent {} :start 0 :end 359 :forget 0.995
              :target (fn [_ place t] (when (>= t 120) {:y (ys [place (+ t 12)]) :known-at (+ t 24)}))
              :gauges (fn [_ _ _] [])
              :gauge-width {:year 0}
              :relations (fn [_ place t] {:x [(if (< t 120) (pre place t) (sig [place t]))] :reads []})
              :relation-width {:year 1}
              :trace :inputs}
             extra))))

(deftest bnm-56c-33-flows-standardized-since-the-first-outcome
  ;; with :flow-std-from :resolved, two runs that differ only in what the
  ;; node's flows read before it has any outcome (a flat 0 against an
  ;; uninformed level near 50): from its first resolved outcome on, the
  ;; standardized inputs are the same, the uninformed era not counted in
  ;; their mean and spread
  (let [after (fn [r] (vec (for [{:keys [origin x]} (:trace r) :when (>= origin 155)] x)))
        fix {:flow-std-from :resolved}
        a (pre-information-world (fn [_ _] 0.0) fix)
        b (pre-information-world (fn [_ t] (+ 50.0 (* 0.01 (mod t 7)))) fix)]
    (is (= 108 (count (after a))))
    (is (= (after a) (after b)))
    (is (= (mapv :p (filter #(>= (:origin %) 155) (:forecasts a)))
           (mapv :p (filter #(>= (:origin %) 155) (:forecasts b)))))))

(deftest bnm-56c-33-without-the-option-the-uninformed-era-is-counted
  ;; the default, :flow-std-from :all, is the standardizer before the fix
  ;; (registered issues ran on it and must reproduce): the era before the
  ;; first outcome is counted, so the two runs read differently after it
  (let [after (fn [r] (vec (for [{:keys [origin x]} (:trace r) :when (>= origin 155)] x)))
        a0 (pre-information-world (fn [_ _] 0.0) {})
        b0 (pre-information-world (fn [_ t] (+ 50.0 (* 0.01 (mod t 7)))) {})]
    (is (not= (after a0) (after b0)))
    (is (= (after a0) (after (pre-information-world (fn [_ _] 0.0) {:flow-std-from :all}))) ":all is the default")
    (is (thrown? clojure.lang.ExceptionInfo (pre-information-world (fn [_ _] 0.0) {:flow-std-from :first})) "an unknown value is refused")))

(def ^:private many-places (mapv #(str "C" %) (range 20)))

(defn- many-place-world
  "Twenty places, one flow input (a relation) with a signal throughout;
  outcomes from month 120, the first resolved at 155; `extra` merged in."
  [extra]
  (let [g (m/rng 7)
        sig (into {} (for [c many-places t (range 400)] [[c t] (m/normal! g)]))
        ys (into {} (for [c many-places t (range 400)] [[c t] (< (m/next-double! g) (m/expit (- (sig [c t]) 1.5)))]))]
    (lt/run (merge
             {:scales [{:name :year :per 12 :horizon 12 :discount 0.998}]
              :levels [[:country many-places]]
              :parent {} :start 0 :end 359 :forget 0.995
              :target (fn [_ place t] (when (>= t 120) {:y (ys [place (+ t 12)]) :known-at (+ t 24)}))
              :gauges (fn [_ _ _] [])
              :gauge-width {:year 0}
              :relations (fn [_ place t] {:x [(sig [place t])] :reads []})
              :relation-width {:year 1}
              :trace :inputs
              :flow-std-from :resolved}
             extra))))

(defn- live-origins
  "The origins at which any place's flow reads other than 0."
  [r]
  (->> (:trace r)
       (filter #(not= 0.0 (double (peek (:x %)))))
       (map :origin) distinct sort vec))

(deftest bnm-56c-34-flow-scale-from-origins-not-rows
  ;; the standardizer's gate counted rows: a node of twenty places passed
  ;; ten on its first informed origin, so its flows were scaled by one
  ;; moment's spread across places (with 165 countries, a quarter of food's
  ;; flows at the cap of 5 there). With :flow-std-min-origins 10 the flows
  ;; read 0 until ten origins have been observed
  (testing "the row gate (the default): live from the second informed origin"
    (is (= 167 (first (live-origins (many-place-world {}))))))
  (testing ":flow-std-min-origins 10: live from the eleventh"
    (let [live (live-origins (many-place-world {:flow-std-min-origins 10}))]
      (is (= (+ 155 (* 12 10)) (first live)) live)
      (is (= (vec (range 275 360 12)) live) "and every origin after")))
  (testing "it changes nothing before the gate opens in the forecasts' inputs, and the default is the row gate"
    (is (= (:forecasts (many-place-world {})) (:forecasts (many-place-world {:flow-std-min-origins nil})))))
  (testing "a value that is not a positive integer is refused"
    (is (thrown? clojure.lang.ExceptionInfo (many-place-world {:flow-std-min-origins 0})))
    (is (thrown? clojure.lang.ExceptionInfo (many-place-world {:flow-std-min-origins :ten})))))

(defn- common-shock-world
  "`places` sharing one signal (the same at every place at an origin, as a
  world input is) and its outcomes' rate; each place's outcome drawn on
  its own. Outcomes from month 120, each known at `known-at` (place t) or
  24 months after the origin; `extra` merged in."
  ([places extra] (common-shock-world places extra (fn [_ t] (+ t 24))))
  ([places extra known-at]
   (let [g (m/rng 11)
         sig (into {} (for [t (range 400)] [t (m/normal! g)]))
         ys (into {} (for [c places t (range 400)] [[c t] (< (m/next-double! g) (m/expit (- (* 0.3 (sig t)) 1.5)))]))]
     (lt/run (merge
              {:scales [{:name :year :per 12 :horizon 12 :discount 0.998}]
               :levels [[:country places]]
               :parent {} :start 0 :end 359 :forget 0.995
               :target (fn [_ place t] (when (>= t 120) {:y (ys [place (+ t 12)]) :known-at (known-at place t)}))
               :gauges (fn [_ _ _] [])
               :gauge-width {:year 0}
               :relations (fn [_ _ t] {:x [(sig t)] :reads []})
               :relation-width {:year 1}}
              extra)))))

(defn- top-weight-path
  "The year node's largest weight at each origin."
  [r]
  (mapv (fn [[_ w]] (apply max (vals w))) (get-in r [:weights [:year :country]])))

(deftest averaging-tempered-per-place
  ;; an input the same at every place (world3) and outcomes at n places: one
  ;; origin's evidence moved the averaging's weights once per place, so a
  ;; single episode locked them (docs/CALIBRATION.md 2). :power :per-place
  ;; counts each origin's rows as one row's evidence
  (let [per-place {:weighting {:rule :temper :power :per-place}}]
    (testing "an origin's n rows resolved together: the power is 1/n"
      (is (= (:forecasts (many-place-world per-place))
             (:forecasts (many-place-world {:weighting {:rule :temper :power (/ 1.0 20)}})))))
    (testing "one place: the posterior"
      (is (= (:forecasts (common-shock-world ["C0"] per-place))
             (:forecasts (common-shock-world ["C0"] {})))))
    (testing "rows of several origins resolved together: each origin counts once"
      ;; half the places' outcomes known a year later: a period learns two
      ;; origins' rows, 20 of them, at power 2/20
      (let [late (fn [place t] (+ t (if (even? (count place)) 24 36)))
            places (mapv #(str "C" %) (range 20))]
        (is (= (:forecasts (common-shock-world places per-place late))
               (:forecasts (common-shock-world places {:weighting {:rule :temper :power 0.1}} late))))))
    (testing "the weights move about as much at 40 places as at one"
      (let [places (mapv #(str "C" %) (range 40))
            one (top-weight-path (common-shock-world ["C0"] {}))
            many (top-weight-path (common-shock-world places {}))
            tempered (top-weight-path (common-shock-world places per-place))
            top (fn [p] (apply max p))]
        (is (< 0.99 (top many)) "untempered, the weights lock")
        (is (< (top tempered) (+ 0.1 (top one))) [(top one) (top tempered)])))
    (testing "the default is the posterior"
      (is (= (:forecasts (many-place-world {})) (:forecasts (many-place-world {:weighting nil})))))
    (testing "a power other than a number in (0, 1] or :per-place is refused"
      (is (thrown? clojure.lang.ExceptionInfo (many-place-world {:weighting {:rule :temper :power :per-origin}})))
      (is (thrown? clojure.lang.ExceptionInfo (many-place-world {:weighting {:rule :temper :power 0.0}}))))))
;; --- the frailty: a common shock learned once (recursive step 3b, bnm-56c.20, bnm-3be) ---

(defn- shock-world
  "`n` places with no signal of their own and a common shock: each year's
  outcomes at every place moved by z (AR(1), persistence 0.6, stationary
  sd `s`). The one flow input (a relation) is a world gauge, the same at
  every place, that carries nothing. Year origins from month 11, outcomes
  known 24 months after; `extra` merged in."
  [n s extra]
  (let [g (m/rng 21)
        z (vec (take 40 (iterate #(+ (* 0.6 %) (* s 0.8 (m/normal! g))) 0.0)))
        gauge (vec (repeatedly 40 #(m/normal! g)))
        places (mapv #(str "P" %) (range n))
        yr (fn [t] (quot (inc t) 12))
        ys (into {} (for [c places y (range 40)] [[c y] (< (m/next-double! g) (m/expit (+ -1.5 (z y))))]))]
    (assoc (lt/run (merge {:scales [{:name :year :per 12 :horizon 12 :discount 0.998}]
                           :levels [[:country places]]
                           :parent {} :start 0 :end 359 :forget 0.995
                           :target (fn [_ place t] {:y (if (= "W" place) (boolean (some #(ys [% (yr t)]) places)) (ys [place (yr t)]))
                                                    :known-at (+ t 24)})
                           :gauges (fn [_ _ _] [])
                           :gauge-width {:year 0}
                           :relations (fn [_ _ t] {:x [(gauge (yr t))] :reads []})
                           :relation-width {:year 1}
                           :flow-std-from :resolved}
                          extra))
           :z z :yr yr)))

(defn- slope-var
  "The posterior variance of the time-common gauge's coefficient in the
  relations model."
  [r]
  (let [mdl (lt/model r :year :country :relations)
        k (:k mdl)
        i (dec k)]
    (aget ^doubles (:c mdl) (+ (* i k) i))))

(defn- weight-path
  "The mean absolute change, origin to origin, of the relations model's
  weight: how hard the evidence moves the averaging."
  [r]
  (let [ws (map (comp :relations second) (get-in r [:weights [:year :country]]))]
    (/ (reduce + (map #(Math/abs (- (double %1) (double %2))) (rest ws) ws)) (dec (count ws)))))

(def ^:private frail {:frailty {:rhos [0.0 0.6] :sds [0.0 0.5 1.0]}})

(deftest bnm-56c-20-a-common-shock-is-learned-as-one-state
  (let [one (shock-world 1 1.0 {})
        off20 (shock-world 20 1.0 {}) off100 (shock-world 100 1.0 {})
        on20 (shock-world 20 1.0 frail) on (shock-world 100 1.0 frail)]
    (testing "without the frailty, the world gauge's coefficient is taught once per place: five times the places, a fifth of the variance"
      (is (> (/ (slope-var off20) (slope-var off100)) 3.5) [(slope-var off20) (slope-var off100)]))
    (testing "with it, once per origin: the variance saturates at what the shock's size allows, whatever the places"
      (is (< (/ (slope-var on20) (slope-var on)) 1.5) [(slope-var on20) (slope-var on)])
      (is (> (slope-var on) (* 10.0 (slope-var off100)))))
    (testing "the averaging's weights: 100 places without it lock and move hard; with it about as one place does"
      (is (> (:base (lt/weights off100 :year :country)) 0.999))
      (is (> (weight-path off100) (* 2.0 (weight-path on))) [(weight-path one) (weight-path off100) (weight-path on)])
      (is (< (weight-path on) (* 2.0 (weight-path one))) [(weight-path one) (weight-path on)]))
    (testing "the shock is filtered once per origin and tracks the planted one, its sd chosen above 0"
      (let [fl (get-in on [:frailty [:year :country]])
            pairs (for [[s {:keys [m]}] fl] [m ((:z on) ((:yr on) s))])
            xs (map first pairs) ys (map second pairs)
            n (count pairs) mx (/ (reduce + xs) n) my (/ (reduce + ys) n)
            c (/ (reduce + (map #(* (- %1 mx) (- %2 my)) xs ys))
                 (Math/sqrt (* (reduce + (map #(let [d (- % mx)] (* d d)) xs)) (reduce + (map #(let [d (- % my)] (* d d)) ys)))))]
        (is (= 26 n) "every origin issued once the node had an outcome")
        (is (> c 0.8) c)
        (is (pos? (:sd (val (last fl)))))))
    (testing "the book carries the shock each forecast was issued with"
      (let [e (val (last (get-in on [:book [:year "P0"]])))]
        (is (number? (:z e)))
        (is (pos? (:z-var e)))))))

(deftest bnm-56c-20-no-common-shock-no-state
  (testing "a world without a shock chooses sd 0"
    (let [on (shock-world 20 0.0 frail)]
      (is (zero? (:sd (val (last (get-in on [:frailty [:year :country]])))))))))

(deftest bnm-56c-20-a-grid-of-sd-0-changes-nothing
  ;; the shock at sd 0 everywhere: the rows share a shock of variance 0 and
  ;; the forecasts are those without the option
  (let [off (shock-world 20 1.0 {})
        zero (shock-world 20 1.0 {:frailty {:sds [0.0]}})]
    (is (= (mapv :p (:forecasts off)) (mapv :p (:forecasts zero))))))

(deftest bnm-56c-20-the-shock-is-filtered-without-lookahead
  ;; the state issued at t reads only origins whose rows are known by t:
  ;; with outcomes known 24 months on, the last origin filtered by t is t - 24
  ;; or earlier, so changing outcomes after a cut changes nothing before it
  (let [cut 200
        a (shock-world 20 1.0 (merge frail {:end cut}))
        b (shock-world 20 1.0 frail)]
    (is (= (mapv :p (:forecasts a)) (mapv :p (filter #(<= (:origin %) cut) (:forecasts b)))))
    (is (every? #(<= % (- cut 24)) (keys (get-in a [:frailty [:year :country]]))))))

(deftest bnm-56c-20-the-parent-prior
  ;; :prior :parent: the country level issues with rho times the world
  ;; level's state, filtered at an earlier period
  (let [places (mapv #(str "P" %) (range 20))
        tree {:levels [[:country places] [:world ["W"]]] :parent (zipmap places (repeat "W"))}
        persistent {:frailty {:rhos [0.6] :sds [0.0 0.5 1.0]}}
        own (shock-world 20 1.0 (merge persistent tree))
        par (shock-world 20 1.0 (merge (assoc-in persistent [:frailty :prior] :parent) tree))
        z (fn [r place] (mapv (comp :z val) (get-in r [:book [:year place]])))]
    (is (= (z own "W") (z par "W")) "the top level issues with its own")
    (is (not= (z own "P0") (z par "P0")) "the countries with the world's")
    (is (every? number? (z par "P0")))))

(deftest bnm-56c-20-c4-signs-under-the-shared-shock
  ;; docs/RECURSIVE.md C4, on the offsets the frailty issues over: at a
  ;; fixed mean log odds a rare place's p rises with the shock's variance;
  ;; P(any onset) among places sharing it falls with the variance at a
  ;; fixed expected count (mean -v/2) and rises at a fixed mean log rate
  ;; when events are rare
  (let [os [[1.0 -4.0]]
        p (fn [m v] (reduce + (for [[w o] (lt/with-frailty os {:m m :v v})] (* w (m/expit o)))))
        any (fn [m v n] (let [pts (lt/with-frailty [[1.0 -4.0]] {:m m :v v})]
                          (- 1.0 (reduce + (for [[w o] pts] (* w (Math/pow (- 1.0 (m/expit o)) n)))))))]
    (is (= os (lt/with-frailty os {:m 0.0 :v 0.0})) "no shock: the offsets as they are")
    (is (< (Math/abs (- 1.0 (reduce + (map first (lt/with-frailty os {:m 0.3 :v 0.8}))))) 1e-12))
    (is (> (p 0.0 1.0) (p 0.0 0.5) (p 0.0 0.0)))
    (is (< (any -0.5 1.0 30) (any -0.25 0.5 30) (any 0.0 0.0 30)) "fixed expected count")
    (is (> (any 0.0 1.0 3) (any 0.0 0.0 3)) "fixed mean log rate, rare")))

(deftest bnm-56c-20-bad-frailty-options-are-refused
  (doseq [bad [true {:rhos [1.0]} {:rhos [-0.1]} {:rhos []} {:sds [-1.0]} {:sds :all} {:from "base"}
               {:prior :up} {:bogus 1} {:from :no-such-model}]]
    (is (thrown? clojure.lang.ExceptionInfo (shock-world 3 1.0 {:frailty bad})) (pr-str bad))))

(deftest bnm-56c-20-the-shock-has-mean-one-in-the-rate
  ;; as augur.hier/states, the shift applied is the state less half its
  ;; stationary variance, so with nothing known (the state at 0) the
  ;; expected rate is the base's: a node does not run high just because
  ;; its shocks have a size (t57-frailty: rare kinds issued above the base)
  (let [fr {:cands [{:rho 0.0 :sd 1.0 :m 0.0 :v 1.0 :t 11 :score 0.0 :price 0.0}]}
        {:keys [m v zc]} (lt/frailty-prior {:prior :own} fr nil 35 12)
        o -4.0
        rate (reduce + (for [[w o'] (lt/with-frailty [[1.0 o]] {:m m :v v})] (* w (Math/exp o'))))]
    (is (< (Math/abs (- m -0.5)) 1e-12))
    (is (= [[m v]] zc))
    (is (< (Math/abs (- 1.0 (/ rate (Math/exp o)))) 0.01) rate)))

;; --- the frailty's wide grid (bnm-02u): sds past 1, integrated finely ---

(defn- fine-normal
  "E f(m + sd Z), Z standard normal, by a 4000-step trapezoid over +-10 sd."
  [f m sd]
  (let [n 4000 h (/ 20.0 n)]
    (* h (reduce + (for [i (range (inc n)) :let [z (+ -10.0 (* i h)) w (if (or (= i 0) (= i n)) 0.5 1.0)]]
                     (* w (/ (Math/exp (* -0.5 z z)) (Math/sqrt (* 2 Math/PI))) (f (+ m (* sd z)))))))))

(deftest bnm-02u-the-wide-grid
  (testing ":sds :wide is the default grid carried past 1 (docs/RECURSIVE.md step 3b)"
    (is (= [0.0 0.25 0.5 1.0 1.5 2.0 3.0] (vec (distinct (map :sd (:grid (lt/frailty-config {:frailty {:sds :wide}}))))))))
  (testing "the default grid as before"
    (is (= [0.0 0.25 0.5 1.0] (:sds lt/frailty-defaults)))
    (is (= [0.0 0.25 0.5 1.0] (vec (distinct (map :sd (:grid (lt/frailty-config {:frailty {}})))))))
    (is (= (:grid (lt/frailty-config {:frailty {}})) (:grid (lt/frailty-config {:frailty {:sds [0.0 0.25 0.5 1.0]}})))))
  (testing "every non-zero sd pays the same price"
    (is (= #{2.0} (set (map :price (remove #(zero? (:sd %)) (:grid (lt/frailty-config {:frailty {:sds :wide}}))))))))
  (testing "a grid named otherwise is refused"
    (is (thrown? clojure.lang.ExceptionInfo (lt/frailty-config {:frailty {:sds :wider}})))))

(deftest bnm-02u-the-twenty-point-rule
  (let [r (lt/hermite-rule 20)]
    (is (= 20 (count r)))
    (is (< (Math/abs (- 1.0 (reduce + (map second r)))) 1e-12))
    (is (< (Math/abs (- 1.0 (reduce + (map (fn [[z w]] (* w z z)) r)))) 1e-10))
    (is (< (Math/abs (- 3.0 (reduce + (map (fn [[z w]] (* w z z z z)) r)))) 1e-9)))
  (testing "five points: the hermite rule"
    (is (every? true? (map (fn [[a b] [c d]] (and (< (Math/abs (- a c)) 1e-12) (< (Math/abs (- b d)) 1e-12)))
                           (sort lt/hermite) (sort (lt/hermite-rule 5)))))))

(deftest bnm-02u-the-predictive-at-sd-3-against-fine-quadrature
  ;; the forecast integrated over the shock's prior at the wide grid's top,
  ;; sd 3 with its half variance: the five-point rule errs by 10% there
  ;; (base log odds -2: 0.0287 against 0.0320), so a state of sd above 1
  ;; is integrated by twenty points, within 0.2% of a fine trapezoid
  (doseq [o [-8.0 -6.0 -4.0 -3.0 -2.0 -1.0 0.0 1.0 2.0]]
    (let [zp {:m -4.5 :v 9.0 :sd 3.0}
          q (reduce + (for [[w x] (lt/with-frailty [[1.0 o]] zp)] (* w (m/expit x))))
          ex (fine-normal #(m/expit (+ o %)) -4.5 3.0)]
      (is (< (Math/abs (/ (- q ex) ex)) 0.002) [o q ex])))
  (testing "a state of sd 1 or less: the five-point rule, as before"
    (doseq [sd [0.25 0.5 1.0]]
      (is (= (lt/with-frailty [[0.5 -2.0] [0.5 -1.0]] {:m -0.3 :v (* sd sd)})
             (lt/with-frailty [[0.5 -2.0] [0.5 -1.0]] {:m -0.3 :v (* sd sd) :sd sd}))))
    (is (= 10 (count (lt/with-frailty [[0.5 -2.0] [0.5 -1.0]] {:m -0.3 :v 1.0 :sd 1.0}))))))

(deftest bnm-02u-the-candidate-score-at-sd-3-against-fine-quadrature
  ;; a candidate is scored by its rows' log marginal with the shock
  ;; integrated; Laplace errs by up to 0.07 nats an origin at sd 3 (one
  ;; row, or a quiet batch), in the direction of the larger sd on quiet
  ;; origins, so above sd 1 the marginal is taken by quadrature about the
  ;; mode: within 0.002 nats of a fine trapezoid
  (doseq [[n1 n f q] [[1 1 -3.0 0.0] [0 1 -3.0 0.0] [3 20 -3.0 0.0] [0 20 -3.0 0.4] [15 20 -1.0 0.0] [10 150 -3.0 0.2] [80 150 -2.0 0.0]]]
    (let [m -4.5 v 9.0
          rows (vec (concat (repeat n1 {:f f :q q :y true}) (repeat (- n n1) {:f f :q q :y false})))
          k (/ 1.0 (Math/sqrt (+ 1.0 (/ (* Math/PI q) 8.0))))
          lik (fn [z] (let [p (m/expit (* k (+ f z)))] (* (Math/pow p n1) (Math/pow (- 1 p) (- n n1)))))
          ex (Math/log (fine-normal lik m 3.0))
          ll (lt/shared-ll rows m v 3.0)]
      (is (< (Math/abs (- ll ex)) 0.002) [n1 n ll ex])))
  (testing "sd 1 or less: Laplace (augur.hier/shared-marginal), as before"
    (let [rows [{:f -2.0 :q 0.1 :y true} {:f -2.0 :q 0.1 :y false}]]
      (is (= (:ll (augur.hier/shared-marginal :logistic rows -0.5 1.0)) (lt/shared-ll rows -0.5 1.0 1.0))))))

(deftest bnm-02u-a-large-shock-takes-the-wide-grid
  ;; a common shock of stationary sd 3: the default grid stops at 1, the wide
  ;; one chooses above it; a world with no shock still chooses 0
  (let [last-sd (fn [r] (:sd (val (last (get-in r [:frailty [:year :country]])))))
        wide {:frailty {:rhos [0.0 0.6] :sds :wide}}]
    (is (= 1.0 (last-sd (shock-world 20 3.0 {:frailty {:rhos [0.0 0.6]}}))))
    (is (< 1.0 (last-sd (shock-world 20 3.0 wide))))
    (is (zero? (last-sd (shock-world 20 0.0 wide))))))

;; --- the frailty's persistent level (bnm-56c.20.1): a local level beside the transient ---

(defn- persistent-world
  "shock-world's 20 places with a persistent level: from year 20 every
  place's log odds is moved by `shift` for good, on top of a transient
  common shock (AR(1), persistence 0.6, stationary sd about 0.5) around a
  base of -1. 60 years; `extra` merged in."
  [shift extra]
  (let [g (m/rng 23)
        n 20 years 60
        z (vec (take years (iterate #(+ (* 0.6 %) (* 0.4 (m/normal! g))) 0.0)))
        lvl (fn [y] (if (>= y 20) shift 0.0))
        gauge (vec (repeatedly years #(m/normal! g)))
        places (mapv #(str "P" %) (range n))
        yr (fn [t] (quot (inc t) 12))
        ys (into {} (for [c places y (range years)] [[c y] (< (m/next-double! g) (m/expit (+ -1.0 (z y) (lvl y))))]))]
    (assoc (lt/run (merge {:scales [{:name :year :per 12 :horizon 12 :discount 0.998}]
                           :levels [[:country places]]
                           :parent {} :start 0 :end (dec (* 12 (dec years))) :forget 0.995
                           :target (fn [_ place t] {:y (ys [place (yr t)]) :known-at (+ t 24)})
                           :gauges (fn [_ _ _] [])
                           :gauge-width {:year 0}
                           :relations (fn [_ _ t] {:x [(gauge (yr t))] :reads []})
                           :relation-width {:year 1}
                           :flow-std-from :resolved}
                          extra))
           :ys ys :yr yr :places places)))

(def ^:private with-level (assoc-in frail [:frailty :level-sds] [0.0 0.1 0.2]))

(defn- late-gap
  "Over the origins issued 12 years or more after the shift, the mean p
  less the rate the places had in the windows issued: how far the
  forecasts stand from the new level."
  [r]
  (let [fs (filter #(>= ((:yr r) (:origin %)) 32) (:forecasts r))
        mp (/ (reduce + (map :p fs)) (count fs))
        rate (/ (count (filter #((:ys r) [(:place %) ((:yr r) (:origin %))]) fs)) (double (count fs)))]
    (- mp rate)))

(deftest bnm-56c-20-1-a-persistent-level-is-carried
  (let [off (persistent-world -1.2 frail)
        on (persistent-world -1.2 with-level)
        fl (get-in on [:frailty [:year :country]])]
    (testing "the level's sd is chosen above 0 and its state carries the shift"
      (is (pos? (:lsd (val (last fl)))))
      (is (< (:level (val (last fl))) -0.5) (:level (val (last fl)))))
    (testing "with the level the forecasts recover the new rate; without it the transient mean-reverts and they stay above it"
      (is (> (late-gap off) 0.03) (late-gap off))
      (is (< (Math/abs (late-gap on)) (* 0.5 (late-gap off))) [(late-gap on) (late-gap off)]))))

(deftest bnm-56c-20-1-no-level-shift-no-level
  ;; a world with no persistent shift keeps the level at sd 0 at every
  ;; origin, and issues exactly what the transient alone does
  (let [off (persistent-world 0.0 frail)
        on (persistent-world 0.0 with-level)]
    (is (every? zero? (map (comp :lsd val) (get-in on [:frailty [:year :country]]))))
    (is (= (:forecasts off) (:forecasts on)))
    (is (= (:book off) (:book on)))))

(deftest bnm-56c-20-1-a-level-grid-of-0-changes-nothing
  (let [a (shock-world 20 1.0 frail)
        b (shock-world 20 1.0 (assoc-in frail [:frailty :level-sds] [0.0]))]
    (is (= (:forecasts a) (:forecasts b)))
    (is (= (:frailty a) (:frailty b)))))

(deftest bnm-56c-20-1-the-level-in-the-prior
  ;; the level is a random walk: its variance grows by lsd^2 a period and
  ;; it is added as it is (no stationary variance to take half of); the
  ;; transient part keeps its mean-one shift
  (let [fr {:cands [{:rho 0.0 :sd 1.0 :lsd 0.1 :m 0.0 :v 1.0 :lm -0.8 :lv 0.04 :c 0.0 :t 11 :score 0.0 :price 0.0}]}
        {:keys [m v]} (lt/frailty-prior {:prior :own} fr nil 35 12)]
    (is (< (Math/abs (- m (+ -0.8 -0.5))) 1e-12) m)
    (is (< (Math/abs (- v (+ 0.04 0.02 1.0))) 1e-12) v)))

(deftest bnm-56c-20-1-bad-level-options-are-refused
  (doseq [bad [{:level-sds [-0.1]} {:level-sds []} {:level-sds :x} {:level-sds ["0.1"]}
               {:level-penalty -1.0} {:level-penalty :big}]]
    (is (thrown? clojure.lang.ExceptionInfo (shock-world 3 1.0 {:frailty bad})) (pr-str bad))))

;; --- the frailty's loading on exposure (bnm-56c.20.2): a shared random slope ---

(defn- exposure-spec
  "`n` places under a world node, each with a fixed exposure e_i spread
  over [0, 2]; each year every place's log odds is moved by a common shock
  z_t (AR(1), persistence 0.6, stationary sd about `s`) plus u_t e_i, a
  shock loading on the exposure (persistence 0.6, sd about `su`), around
  a base of -1.5. The exposure group reads what comes down from the world
  node times e_i. 40 years from month 11, outcomes known 24 months on;
  `extra` merged in. [spec planted]"
  [n s su extra]
  (let [g (m/rng 31)
        ar (fn [sd] (vec (take 40 (iterate #(+ (* 0.6 %) (* sd 0.8 (m/normal! g))) 0.0))))
        z (ar s) u (ar su)
        places (mapv #(str "P" %) (range n))
        ex (into {} (map-indexed (fn [i p] [p (if (= 1 n) 1.0 (* 2.0 (/ (double i) (dec n))))]) places))
        yr (fn [t] (quot (inc t) 12))
        ys (into {} (for [c places y (range 40)]
                      [[c y] (< (m/next-double! g) (m/expit (+ -1.5 (z y) (* (u y) (ex c)))))]))]
    [(merge {:scales [{:name :year :per 12 :horizon 12 :discount 0.998}]
                           :levels [[:country places] [:world ["W"]]]
                           :parent (zipmap places (repeat "W"))
                           :start 0 :end 359 :forget 0.995
                           :target (fn [_ place t] {:y (if (= "W" place) (boolean (some #(ys [% (yr t)]) places)) (ys [place (yr t)]))
                                                    :known-at (+ t 24)})
                           :gauges (fn [_ _ _] [])
                           :gauge-width {:year 0}
                           :exposure (fn [_ place _] [(ex place 1.0)])
                           :exposure-width 1
                           :flow-std-from :resolved}
                          extra)
     {:z z :u u :yr yr :ex ex}]))

(defn- exposure-world
  "exposure-spec's world, run."
  [n s su extra]
  (let [[spec planted] (exposure-spec n s su extra)]
    (merge (lt/run spec) planted)))

(defn- evidence-gaps
  "exposure-spec's world stepped period by period, the exposure model's
  evidence less the base's in each period that learns rows: how far one
  origin moves the averaging."
  [n s su extra]
  (let [[spec] (exposure-spec n s su (assoc extra :trace true))
        k [:year :country]]
    (loop [state (lt/start spec) prev 0.0 out []]
      (if (> (:t state) (:end spec))
        out
        (let [state (lt/step spec state)
              ev (get-in state [:st :evidence k])
              g (if ev (- (double (first (:exposure ev))) (double (first (:base ev)))) 0.0)]
          (recur state g (if (not= g prev) (conj out (- g prev)) out)))))))

(defn- mean-abs [xs] (/ (reduce + (map #(Math/abs (double %)) xs)) (max 1 (count xs))))

(defn- exposure-var
  "The posterior variance of the exposure input's coefficient in the
  exposure model at the country level."
  [r]
  (let [mdl (lt/model r :year :country :exposure)
        k (:k mdl)
        i (dec k)]
    (aget ^doubles (:c mdl) (+ (* i k) i))))

(defn- corr [xs ys]
  (let [n (count xs) mx (/ (reduce + xs) n) my (/ (reduce + ys) n)]
    (/ (reduce + (map #(* (- %1 mx) (- %2 my)) xs ys))
       (Math/sqrt (* (reduce + (map #(let [d (- % mx)] (* d d)) xs)) (reduce + (map #(let [d (- % my)] (* d d)) ys)))))))

(def ^:private with-exposure (assoc-in frail [:frailty :exposure-sds] [0.0 0.5 1.0]))

(defn- e-var
  "The variance of exposure-spec's exposures across `n` places."
  ^double [n]
  (let [es (map #(* 2.0 (/ (double %) (dec n))) (range n))
        mu (/ (reduce + es) n)]
    (/ (reduce + (map #(* (- % mu) (- % mu)) es)) n)))

(defn- slope-info
  "One origin's information on the exposure coefficient (per unit of the
  input's scale) from `n` places in exposure-spec's world, Gaussian
  reference: the rows' log odds seen with noise 1/(p(1-p)) at the base
  rate, the slope state's sd `usd` (0: none) per standardized exposure
  and z taking the mean, so only the exposures' spread informs it:
  n var(e) / (noise + n usd^2)."
  ^double [n usd]
  (let [p (m/expit -1.5)
        noise (/ 1.0 (* p (- 1.0 p)))]
    (/ (* n (e-var n)) (+ noise (* n usd usd)))))

(deftest bnm-56c-20-2-a-shock-loading-on-exposure-is-learned-once
  ;; the exposure coefficient's variance, 30 places against 150, against
  ;; slope-info's reference ratio: per place without the loading (4.7),
  ;; once per origin with it (1.5 at the planted slope's sd). Measured
  ;; at a fixed slope sd: with the grid the first origins choose no slope
  ;; (nothing yet pays its price) and teach the coefficient per place.
  (let [off30 (exposure-world 30 0.5 1.0 frail) off150 (exposure-world 150 0.5 1.0 frail)
        fixed (assoc-in frail [:frailty :exposure-sds] [0.5])
        fix30 (exposure-world 30 0.5 1.0 fixed) fix150 (exposure-world 150 0.5 1.0 fixed)
        on150 (exposure-world 150 0.5 1.0 with-exposure)
        near (fn [x ref] (< (Math/abs (- (/ x ref) 1.0)) 0.1))]
    (testing "the scalar frailty alone: the exposure coefficient taught once per place"
      (is (> (/ (exposure-var off30) (exposure-var off150)) 3.0) [(exposure-var off30) (exposure-var off150)])
      (is (near (/ (exposure-var off30) (exposure-var off150)) (/ (slope-info 150 0.0) (slope-info 30 0.0)))))
    (testing "with the loading, once per origin: the variance follows the reference, far from per place"
      (is (near (/ (exposure-var fix30) (exposure-var fix150)) (/ (slope-info 150 0.5) (slope-info 30 0.5)))
          [(exposure-var fix30) (exposure-var fix150) (/ (slope-info 150 0.5) (slope-info 30 0.5))])
      (is (> (exposure-var fix150) (* 5.0 (exposure-var off150)))))
    (testing "the slope's sd chosen is the grid's nearest to the planted one (u's sd 1 per unit exposure, 0.58 per sd of it)"
      (let [planted (Math/sqrt (e-var 150))
            nearest (apply min-key #(Math/abs (- % planted)) [0.5 1.0])
            usds (keep (comp :usd val) (get-in on150 [:frailty [:year :country]]))]
        (is (> (count (filter pos? usds)) 20) (vec usds))
        (is (every? #(= nearest %) (filter pos? usds)) (vec usds))))
    (testing "the filtered slope tracks the planted one, its sd chosen above 0"
      (let [fl (get-in on150 [:frailty [:year :country]])
            pairs (for [[s {:keys [u]}] fl :when u] [(first u) ((:u on150) ((:yr on150) s))])]
        (is (pos? (:usd (val (last fl)))))
        (is (> (count pairs) 20) (count pairs))
        (is (> (corr (map first pairs) (map second pairs)) 0.8))))
    (testing "the book carries each place's shock as issued: higher exposure, its own mean and a larger variance"
      (let [lo (val (last (get-in on150 [:book [:year "P0"]])))
            hi (val (last (get-in on150 [:book [:year "P149"]])))]
        (is (not= (:z lo) (:z hi)))
        (is (> (:z-var hi) (:z-var (val (last (get-in on150 [:book [:year "P75"]]))))))))))

(deftest bnm-56c-20-2-the-averaging-counts-the-loaded-shock-once
  ;; the base and the exposure model alone, so all that tells them apart
  ;; within an origin is the exposure input, d_t e_i: affine in e_i, the
  ;; span of the shared state's loads [1 e_i]. One origin's evidence for
  ;; the exposure model over the base, per origin:
  (let [only {:only #{:base :exposure}}
        sq {:evidence-at :sequential}
        gaps (fn [n cfg] (evidence-gaps n 0.5 1.0 (merge cfg only)))
        weights (fn [n cfg] (map (comp :exposure second) (get-in (exposure-world n 0.5 1.0 (merge cfg only)) [:weights [:year :country]])))
        weight (fn [n cfg] (apply max (weights n cfg)))
        ;; the largest move of the weight's log odds from one period to the next
        jump (fn [n cfg] (let [ls (map #(let [p (min (max % 1e-12) (- 1.0 1e-12))] (Math/log (/ p (- 1.0 p))))
                                       (drop-while #(< % 1e-9) (weights n cfg)))]
                           (apply max (map #(Math/abs (- %2 %1)) ls (rest ls)))))
        first-read (fn [gs] (apply max (map #(Math/abs (double %)) (take 3 gs))))
        off30 (gaps 30 frail) off150 (gaps 150 frail)
        slope30 (gaps 30 with-exposure) slope150 (gaps 150 with-exposure)
        on30 (gaps 30 (merge with-exposure sq)) on150 (gaps 150 (merge with-exposure sq))]
    (testing "the scalar frailty alone: the loaded shock's pattern is evidence once per place, growing with the places, and the weights lock"
      (is (> (mean-abs off150) (* 2.0 (mean-abs off30))) [(mean-abs off30) (mean-abs off150)])
      (is (> (weight 150 frail) 0.99)))
    (testing "the loading, rows scored independently: the coefficient's uncertainty at its first reading is paid once per row (each row integrates it on its own), at least in proportion to the rows"
      (is (> (first-read slope150) (* 5.0 (first-read slope30))) [(first-read slope30) (first-read slope150)]))
    (testing "the loading with each row given the ones before it (:evidence-at :sequential): bounded per origin, not growing with the places, and no origin locks the weights"
      (is (< (mean-abs on150) (* 0.2 (mean-abs off150))) [(mean-abs on150) (mean-abs off150)])
      (is (<= (mean-abs on150) (mean-abs on30)) [(mean-abs on30) (mean-abs on150)])
      (is (< (apply max (map #(Math/abs (double %)) on150)) 5.0))
      ;; the weight moves by what each origin's bounded evidence says; per
      ;; place it jumps by ten nats an origin
      (is (< (jump 150 (merge with-exposure sq)) 5.0))
      (is (> (jump 150 frail) 5.0)))))

(deftest bnm-56c-20-2-no-loading-no-slope
  ;; a world whose shock does not load on exposure keeps the slope's sd at
  ;; 0 at every origin, and issues exactly what the frailty without it does
  (let [off (exposure-world 30 1.0 0.0 {:frailty {}})
        on (exposure-world 30 1.0 0.0 {:frailty {:exposure-sds [0.0 0.5 1.0]}})]
    (is (every? zero? (map (comp :usd val) (get-in on [:frailty [:year :country]]))))
    (is (= (:forecasts off) (:forecasts on)))
    (is (= (:book off) (:book on)))))

(deftest bnm-56c-20-2-an-exposure-grid-of-0-changes-nothing
  (let [a (exposure-world 20 1.0 1.0 frail)
        b (exposure-world 20 1.0 1.0 (assoc-in frail [:frailty :exposure-sds] [0.0]))]
    (is (= (:forecasts a) (:forecasts b)))
    (is (= (:frailty a) (:frailty b)))))

(deftest bnm-56c-20-2-the-place-s-shock-in-the-prior
  ;; a candidate with a slope: the place's shift is z + u.e less half its
  ;; stationary variance (sd^2 + usd^2 |e|^2), so the expected rate is the
  ;; base's at every place; its variance is a P a' with a = [1 e]
  (let [c {:rho 0.0 :sd 1.0 :usd 0.5 :mu [0.2 0.4] :P [[0.3 0.1] [0.1 0.2]] :t 23 :score 0.0 :price 0.0}
        fr {:cands [c]}
        zp (lt/frailty-prior {:prior :own} fr nil 35 12)
        at (fn [e] (lt/frailty-at zp [e]))]
    (testing "one period on at rho 0 the state is its stationary prior"
      (is (= [0.0 0.0] (:mu zp)))
      (is (= [[1.0 0.0] [0.0 0.25]] (:P zp))))
    (let [{:keys [m v]} (at 2.0)]
      (is (< (Math/abs (- m (- (* 0.5 (+ 1.0 (* 0.25 4.0)))))) 1e-12) m)
      (is (< (Math/abs (- v (+ 1.0 (* 4.0 0.25)))) 1e-12) v))
    (testing "the rate's mean is one at any exposure"
      (doseq [e [-1.5 0.0 2.0]]
        (let [{:keys [m v]} (at e)
              rate (reduce + (for [[w o'] (lt/with-frailty [[1.0 -4.0]] {:m m :v v})] (* w (Math/exp o'))))]
          (is (< (Math/abs (- 1.0 (/ rate (Math/exp -4.0)))) 0.02) [e rate]))))))

(deftest bnm-56c-20-2-bad-exposure-options-are-refused
  (doseq [bad [{:exposure-sds [-0.1]} {:exposure-sds []} {:exposure-sds :x} {:exposure-sds ["0.5"]}
               {:exposure-penalty -1.0} {:exposure-penalty :big}]]
    (is (thrown? clojure.lang.ExceptionInfo (exposure-world 3 1.0 1.0 {:frailty bad})) (pr-str bad)))
  (testing "a slope on exposure needs the spec's :exposure"
    (is (thrown? clojure.lang.ExceptionInfo (shock-world 3 1.0 {:frailty {:exposure-sds [0.0 0.5]}})))))

(deftest bnm-56c-20-2-the-parent-prior-with-a-slope
  ;; :prior :parent with a slope: z from the world's state, the slope the
  ;; node's own; the countries still issue per place
  (let [cfg (assoc-in with-exposure [:frailty :prior] :parent)
        own (exposure-world 30 0.5 1.0 with-exposure)
        par (exposure-world 30 0.5 1.0 cfg)
        z (fn [r place] (mapv (comp :z val) (get-in r [:book [:year place]])))]
    (is (= (z own "W") (z par "W")) "the top level issues with its own")
    (is (not= (z own "P0") (z par "P0")))
    (is (every? number? (z par "P29")))))

;; --- recursive step 4 (bnm-56c.35): the frailty from a fresh quarter scale ---

(def ^:private fresh-onsets
  "The planted episodes' first months: four of eight quarters each."
  [99 219 339 459])

(defn- fresh-world
  "`n` places with events by month and no signal of their own: each
  month's chance moved by +2 log odds through eight quarters from each of
  `fresh-onsets`, around expit(-5) a month. A year node (window t..t+12,
  rows known at t+24, after the window has closed and a year more) and,
  under `quarter-now?`, a frailty-only quarter scale (window t..t+3, rows
  known at t+6) before it. The year reads one relation, noise the same at
  every place. 50 years; `perturb` (a month) redraws every event after it
  from another seed; `extra` merged in."
  [n quarter-now? extra & [{:keys [perturb]}]]
  (let [months 600
        shock (fn [m] (if (some #(and (<= % m) (< m (+ % 24))) fresh-onsets) 2.0 0.0))
        draw (fn [seed] (let [g (m/rng seed)]
                          (into {} (for [c (range n) mo (range (+ months 24))]
                                     [[c mo] (< (m/next-double! g) (m/expit (+ -5.0 (shock mo))))]))))
        a (draw 41)
        ev (if perturb (let [b (draw 43)] (fn [k] (if (> (second k) perturb) (b k) (a k)))) a)
        places (mapv #(str "P" %) (range n))
        ix (zipmap places (range))
        gauge (let [g (m/rng 47)] (vec (repeatedly 60 #(m/normal! g))))
        any? (fn [place lo hi] (boolean (some #(ev [(ix place) %]) (range (inc lo) (inc hi)))))]
    (lt/run (merge {:scales (vec (concat (when quarter-now? [{:name :quarter-now :per 3 :horizon 3 :discount 0.995 :frailty-only true}])
                                         [{:name :year :per 12 :horizon 12 :discount 0.998}]))
                    :levels [[:country places]]
                    :parent {} :start 0 :end (dec months) :forget 0.995
                    :target (fn [scale place t]
                              (if (= :year scale)
                                {:y (any? place t (+ t 12)) :known-at (+ t 24)}
                                {:y (any? place t (+ t 3)) :known-at (+ t 6)}))
                    :gauges (fn [_ _ _] [])
                    :gauge-width {:year 0}
                    :relations (fn [_ _ t] {:x [(gauge (quot (inc t) 12))] :reads []})
                    :relation-width {:year 1}
                    :flow-std-from :resolved}
                   extra))))

(def ^:private fresh-grid {:rhos [0.0 0.6 0.9] :sds [0.0 0.5 1.0]})
(def ^:private finer (merge fresh-grid {:prior :finer :source :quarter-now}))

(defn- year-z
  "The shock the year node issued at origin t with, at P0."
  [r t]
  (:z (get-in r [:book [:year "P0"] t])))

(deftest bnm-56c-35-the-year-takes-the-fresh-quarter-s-shock
  ;; the last episode starts at 459; the first year origin six months on
  ;; is 467. The year's own rows from it are known at 491, the quarter's
  ;; at 464 and 467
  (let [own (fresh-world 120 true {:frailty fresh-grid})
        fresh (fresh-world 120 true {:frailty finer})
        fl (get-in fresh [:frailty [:year :country]])]
    (testing "with the quarter's prior the year issues the shock six months in; with its own it cannot"
      (is (> (year-z fresh 467) 1.0) (year-z fresh 467))
      (is (< (year-z own 467) 0.3) (year-z own 467)))
    (testing "the cross coefficient chosen at 467 (after origin 443 resolved) is above 0, and recorded"
      (is (pos? (:cross (get fl 443))) (get fl 443)))
    (testing "the frailty-only scale issues nothing: no forecast, book or weights, only its filtered state"
      (is (not-any? #(= :quarter-now (:scale %)) (:forecasts fresh)))
      (is (not-any? #(= :quarter-now (first %)) (keys (:book fresh))))
      (is (not (contains? (:weights fresh) [:quarter-now :country])))
      (is (seq (get-in fresh [:frailty [:quarter-now :country]]))))))

(deftest bnm-56c-35-a-frailty-only-scale-changes-nothing-else
  ;; the scale and a cross grid of 0 leave every year forecast and entry
  ;; as they were
  (let [without (fresh-world 20 false {:frailty fresh-grid})
        with (fresh-world 20 true {:frailty fresh-grid})
        zero (fresh-world 20 true {:frailty (assoc finer :cross [0.0])})]
    (is (= (:forecasts without) (:forecasts with)))
    (is (= (:book without) (:book with)))
    (is (= (:forecasts without) (:forecasts zero)))
    (is (= (:book without) (:book zero)))))

(deftest bnm-56c-35-a-grid-of-sd-0-changes-nothing
  (let [off (fresh-world 20 false {})
        zero (fresh-world 20 true {:frailty (assoc finer :sds [0.0])})]
    (is (= (mapv :p (:forecasts off)) (mapv :p (:forecasts zero))))))

(deftest bnm-56c-35-no-lookahead
  ;; every event after month 470 redrawn: nothing issued at or before 470
  ;; changes, at either scale's filter
  (let [cut 470
        a (fresh-world 20 true {:frailty finer})
        b (fresh-world 20 true {:frailty finer} {:perturb cut})
        ;; the forecasts issued, not the outcomes (those after the cut are redrawn)
        upto (fn [r] (map (juxt :scale :place :origin :p) (filter #(<= (:origin %) cut) (:forecasts r))))]
    (is (= (upto a) (upto b)))
    (is (not= (map :p (:forecasts a)) (map :p (:forecasts b))) "the redraw is seen after the cut")
    (is (= (into {} (for [[k byo] (:book a)] [k (subseq byo <= cut)]))
           (into {} (for [[k byo] (:book b)] [k (subseq byo <= cut)]))))))

(deftest bnm-56c-35-the-source-runs-forward-at-its-own-pace
  ;; the source's state, filtered at 29, runs to 35 at its own three
  ;; months a period (two periods at rho 0.5), not the year's twelve; the
  ;; year's shift is kappa times it less half its stationary variance
  ;; max(sd^2, kappa^2 sd_src^2), its variance kappa^2 v_src plus the rest
  (let [fr {:cands [{:rho 0.0 :sd 1.5 :cross 1.0 :m 0.0 :v 2.25 :t nil :score 0.0 :price 2.0}]}
        src {:cands [{:rho 0.5 :sd 1.0 :m 2.0 :v 0.1 :t 29 :score 0.0 :price 2.0}]}
        {:keys [m v cross]} (lt/frailty-prior {:prior :finer} fr nil 35 12 {:src src :src-per 3})
        vs (+ (* 0.0625 0.1) (* 1.0 (- 1.0 0.0625)))]
    (is (< (Math/abs (- m (- 0.5 1.125))) 1e-12) m)
    (is (< (Math/abs (- v (+ vs 1.25))) 1e-12) v)
    (is (= 1.0 cross))))

(deftest bnm-56c-35-bad-options-are-refused
  (doseq [bad [{:prior :finer} {:prior :finer :source :nope} {:prior :finer :source :year}
               {:source :quarter-now} {:prior :finer :source :quarter-now :cross [-0.5]}
               {:prior :finer :source :quarter-now :cross []} {:prior :finer :source :quarter-now :cross :x}
               {:prior :finer :source :quarter-now :level-sds [0.0 0.1]}]]
    (is (thrown? clojure.lang.ExceptionInfo (fresh-world 3 true {:end 30 :frailty bad})) (pr-str bad)))
  (testing "a frailty-only scale needs the frailty"
    (is (thrown? clojure.lang.ExceptionInfo (fresh-world 3 true {:end 30})))))

(deftest bnm-9fg-a-constant-input-is-not-put-on-the-cap
  ;; one-pass sqrt(ss/n - m^2) leaves a constant input's spread at rounding
  ;; noise (1.5e-8 for 0.2 over 153 rows), above the 1e-9 guard, so the next
  ;; value lands at the cap (docs/LEADING.md 4.3). :stable keeps Welford's
  ;; mean and sum of squared deviations and guards the spread relative to
  ;; the level; off, the registered issues' standardizer
  (let [seen (fn [sd xs] (reduce lt/observe sd xs))
        const (repeat 153 [0.2])]
    (is (= [5.0] (lt/standardize (seen (lt/standardizer) const) [0.3])) "the bug, kept off")
    (is (= [0.0] (lt/standardize (seen (lt/standardizer :stable) const) [0.3])))
    (testing "a spread of one ulp at the level is no spread"
      (is (= [0.0] (lt/standardize (seen (lt/standardizer :stable) (concat (repeat 80 [0.2]) (repeat 80 [(Math/nextUp 0.2)]))) [0.3]))))
    (testing "otherwise the same z as before, unknowns left out"
      (let [xs (concat (repeat 12 [1.0 nil]) (repeat 12 [3.0 10.0]) [[nil 20.0]] (map (fn [x] [x 4.0]) [1.0 2.0 3.0 4.0]))]
        (doseq [x [[3.0 0.0] [0.0 15.0] [nil 7.0] [1e6 -1e6]]]
          (is (every? #(< (Math/abs (double %)) 1e-9)
                      (map - (lt/standardize (seen (lt/standardizer) xs) x) (lt/standardize (seen (lt/standardizer :stable) xs) x)))
              (pr-str x)))))
    (testing "the lattice takes it as :flow-std :stable, nothing else"
      (let [r (lt/run (assoc (spec (world 1)) :end 60 :flow-std :stable))]
        (is (:stable (get-in r [:flow-std [:year :country]]))))
      (is (thrown? clojure.lang.ExceptionInfo (lt/run (assoc (spec (world 1)) :end 30 :flow-std :fast)))))))

(deftest bnm-jnw-no-discount-before-a-node-s-first-data
  ;; augur's step discounts the coefficients' covariance every period, rows
  ;; or none, and the lattice steps every node from its start, so a node
  ;; whose outcomes begin late met its first data with its prior variance
  ;; times 1/discount^n (docs/LEADING.md 4.2). :discount-from :data steps a
  ;; node only once it has rows to learn; off, the registered issues'
  (let [w (world 5)
        late (fn [sp] (assoc sp :target (let [t0 (:target sp)] (fn [scale place origin] (when (>= origin 240) (t0 scale place origin))))))
        sp (late (assoc (spec w) :end 239))
        diag (fn [r] (let [^doubles c (:c (lt/model r :month :country :all)) k (long (Math/round (Math/sqrt (alength c))))]
                       (mapv #(aget c (+ (* % k) %)) (range k))))
        before (diag (lt/run sp))
        fixed (diag (lt/run (assoc sp :discount-from :data)))]
    (is (> (second before) 10.0) (str "0.99^-240: " before))
    (is (= (into [4.0] (repeat (dec (count fixed)) 1.0)) fixed) "the declared prior, untouched")
    (testing "from its first data it learns as before"
      (let [b (lt/run (late (assoc (spec w) :end 300 :discount-from :data)))]
        (is (< (second (diag b)) 1.0))
        (is (not= 0.0 (second (augur.dynamic/means (lt/model b :month :country :all)))))))
    (is (thrown? clojure.lang.ExceptionInfo (lt/run (assoc (spec w) :end 30 :discount-from :rows))))))

;; --- bnm-e1y: the averaging's evidence as the joint predictive each model issued ---

(defn- lead-world
  "`n` places, year origins from month 11, outcomes known `lag` months
  after. Each year a common shock z_y (sd 1, iid) moves every place's log
  odds about -1.5, and, with `hind` > 0, a time-common h_y = ±1 times hind
  times a sign that flips every `era` years. Two relation inputs: a
  leading gauge z_y + noise (sd 0.3), known at the origin (the :lead
  model), and h_y (the :hind model, whose sign it can only have learned
  from the era before the one it forecasts, unless it is scored once later
  rows have taught it the current era's). With `lead?` false the shock is
  left out. The :lead coefficient starts unsure (variance 16, as a late
  node's after bnm-jnw's discount). Models base, lead and hind; the
  frailty on. `extra` merged in."
  [{:keys [n lead? hind era lag disc] :or {lag 36 era 3 disc 0.998}} extra]
  (let [g (m/rng 41)
        yrs 41
        z (vec (repeatedly yrs #(m/normal! g)))
        gauge (mapv #(+ % (* 0.3 (m/normal! g))) z)
        h (vec (repeatedly yrs #(if (< (m/next-double! g) 0.5) -1.0 1.0)))
        sign (fn [y] (if (even? (quot y era)) 1.0 -1.0))
        places (mapv #(str "P" %) (range n))
        yr (fn [t] (quot (inc t) 12))
        ys (into {} (for [c places y (range yrs)]
                      [[c y] (< (m/next-double! g) (m/expit (+ -1.5 (if lead? (z y) 0.0) (* hind (sign y) (h y)))))]))]
    (lt/run (merge {:scales [{:name :year :per 12 :horizon 12 :discount disc}]
                    :levels [[:country places]]
                    :parent {} :start 0 :end 479 :forget 0.995
                    :target (fn [_ place t] {:y (ys [place (yr t)]) :known-at (+ t lag)})
                    :gauges (fn [_ _ _] [])
                    :gauge-width {:year 0}
                    :relations (fn [_ _ t] {:x [(gauge (yr t)) (h (yr t))] :reads []})
                    :relation-width {:year 2}
                    :relation-groups {:year {:lead [0] :hind [1]}}
                    :only #{:base :lead :hind}
                    ;; the lead input is the node's fifth (after the intercept and three contradiction summaries)
                    :prior (fn [_ _ _] {4 [0.0 16.0]})
                    :flow-std-from :resolved
                    :frailty {:rhos [0.0 0.6] :sds [0.0 0.5 1.0]}}
                   extra))))

(defn- weight-of
  "Model g's weight at each origin from the first whose weights were moved
  by learned rows (outcomes known 36 months on; before, the weights are
  even)."
  [r g]
  (vec (drop 7 (map #(double (get (second %) g 0.0)) (get-in r [:weights [:year :country]])))))

(deftest bnm-e1y-the-best-issued-forecaster-gains-the-weight
  ;; the §11 pattern (docs/CALIBRATION.md 11, loss 2): a model with a real
  ;; leading input but an unsure coefficient is the best forecaster as
  ;; issued, and the current rules keep it out. Scored at learn time
  ;; (default) or per row as issued (:issue) its unsure coefficient is paid
  ;; once per place at its first origins; at learn time each period's rows
  ;; given the ones before (:sequential), the hindsight model, which has
  ;; meanwhile learned the current era's sign, takes the weight. Scored by
  ;; the joint predictive each model issued for an origin, the leading
  ;; model gains it
  (let [w {:n 150 :lead? true :hind 1.2}
        lead (fn [ev] (weight-of (lead-world w {:evidence-at ev}) :lead))
        late (fn [ws] (let [h (drop (quot (count ws) 2) ws)] (/ (reduce + h) (count h))))]
    (doseq [ev [nil :issue :sequential]]
      (is (< (apply max (lead ev)) 0.1) [ev (apply max (lead ev))]))
    (let [j (lead :issue-joint)]
      (is (> (late j) 0.6) (late j))
      (is (> (last j) 0.5) (last j)))
    (testing "the hindsight model holds it under :sequential"
      (is (> (late (weight-of (lead-world w {:evidence-at :sequential}) :hind)) 0.5)))))

(deftest bnm-e1y-a-model-that-fits-only-in-hindsight-gains-no-weight
  ;; no shock and no leading input; the node discounts fast (0.95), so the
  ;; hind model's coefficient follows the era: as issued it reads the
  ;; previous era's sign and has no skill, while at learn time, once it has
  ;; learned two thirds of the current era, it looks skilful. (Its first
  ;; informed origins, while its coefficient is still unsure, it is a
  ;; common shock's extra variance and scores as one: the first few origins
  ;; are left out.)
  (let [w {:n 60 :lead? false :hind 1.2 :disc 0.95}
        hind (fn [ev] (weight-of (lead-world w {:evidence-at ev}) :hind))
        after (fn [ws] (drop 5 ws))]
    (is (> (apply min (after (hind :sequential))) 0.9) (hind :sequential))
    (is (< (apply max (after (hind :issue-joint))) 0.05) (hind :issue-joint))))

(deftest bnm-e1y-joint-evidence-is-bounded-per-origin
  ;; exposure-spec's world with the base and the exposure model alone (see
  ;; bnm-56c-20-2-the-averaging-counts-the-loaded-shock-once): scored per row
  ;; the loaded shock's pattern is evidence once per place; scored jointly as
  ;; issued, with the loading shared, an origin moves the averaging about
  ;; as much at 150 places as at 30
  (let [only {:only #{:base :exposure}}
        jt {:evidence-at :issue-joint}
        gaps (fn [n cfg] (evidence-gaps n 0.5 1.0 (merge cfg only)))
        weight (fn [n cfg] (apply max (map (comp :exposure second) (get-in (exposure-world n 0.5 1.0 (merge cfg only)) [:weights [:year :country]]))))
        on30 (gaps 30 (merge with-exposure jt)) on150 (gaps 150 (merge with-exposure jt))
        off150 (gaps 150 frail)]
    (is (< (mean-abs on150) (* 0.2 (mean-abs off150))) [(mean-abs on150) (mean-abs off150)])
    (is (<= (mean-abs on150) (* 1.5 (mean-abs on30))) [(mean-abs on30) (mean-abs on150)])
    (is (< (apply max (map #(Math/abs (double %)) on150)) 5.0))
    (testing "and no lock: the frailty alone locks above 0.99"
      (is (> (weight 150 frail) 0.99))
      (is (< (weight 150 (merge with-exposure jt)) 0.99)))))

(deftest bnm-e1y-pending-rows-keep-the-state-they-were-issued-from
  (let [r (late-run {:evidence-at :issue-joint})
        off (late-run {})]
    (is (= :issue-joint (get-in r [:models [:year :country] :evidence-at])))
    (is (= (take 6 (:forecasts off)) (take 6 (:forecasts r))) "the same until a row is learned")
    (is (not= (lt/weights off :year :country) (lt/weights r :year :country)))))

(deftest bnm-e1y-forgetting-by-a-half-life-in-years
  ;; :forget is per period, so 0.995 is a half-life of 138 years at a year
  ;; node and 35 at a quarter node; :forget-half-life h sets each node's
  ;; forgetting to 0.5^(per / 12h), the same memory in calendar time
  (let [r (late-run {:forget-half-life 10.0})
        off (late-run {})]
    (is (< (Math/abs (- (get-in r [:models [:year :country] :forget]) (Math/pow 0.5 (/ 1.0 10.0)))) 1e-12))
    (is (< (Math/abs (- (get-in r [:models [:month :country] :forget]) (Math/pow 0.5 (/ 1.0 120.0)))) 1e-12))
    (is (= (:forget (spec (world 3))) (get-in off [:models [:year :country] :forget])) "without it, the spec's :forget")
    (is (not= (lt/weights off :year :country) (lt/weights r :year :country)))
    (is (thrown? clojure.lang.ExceptionInfo (late-run {:forget-half-life 0.0})))))

;; --- bnm-56c.36: a coefficient's prior set by the input's name ---

(deftest bnm-56c-36-a-named-prior-holds-at-the-first-data
  ;; :named-prior {scale {name [mean var]}} sets the prior of the gauge
  ;; named in :gauge-names (docs/LEADING.md "Priors"), in every model that
  ;; reads it. Under :discount-from :data it is what the node meets its
  ;; first rows with; off (no :named-prior) the node is as before
  (let [w (world 5)
        late (fn [sp] (assoc sp :target (let [t0 (:target sp)] (fn [scale place origin] (when (>= origin 240) (t0 scale place origin))))))
        sp (late (assoc (spec w) :end 239 :discount-from :data :gauge-names {:month [:g] :year [:g]}))
        diag (fn [mdl] (let [^doubles c (:c mdl) k (long (Math/round (Math/sqrt (alength c))))]
                         (mapv #(aget c (+ (* % k) %)) (range k))))
        r (lt/run (assoc sp :named-prior {:month {:g [0.5 0.0625]}}))]
    (doseq [g [:all :gauges]]
      (let [mdl (lt/model r :month :country g)]
        (is (= 0.5 (second (augur.dynamic/means mdl))) g)
        (is (= 0.0625 (second (diag mdl))) g)))
    (testing "only the scale named"
      (is (= 0.0 (second (augur.dynamic/means (lt/model r :year :country :all))))))
    (testing "off: the same forecasts as without the names"
;; each world draws its noise gauges as it runs: one world per run
      (let [base (lt/run (assoc (spec (world 7)) :end 300))
            named (lt/run (assoc (spec (world 7)) :end 300 :gauge-names {:month [:g] :year [:g]}))]
        (is (= (:forecasts base) (:forecasts named)))))
    (testing "an unknown name, or names that do not match the gauges, are refused"
      (is (thrown? clojure.lang.ExceptionInfo (lt/run (assoc sp :named-prior {:month {:h [0.5 0.0625]}}))))
      (is (thrown? clojure.lang.ExceptionInfo (lt/run (assoc sp :gauge-names {:month [:g :h]} :named-prior {:month {:g [0.5 0.0625]}}))))
      (is (thrown? clojure.lang.ExceptionInfo (lt/run (assoc sp :named-prior {:month {:g [0.5 0.0]}})))))))

;; --- bnm-v1y: the level from world gauges, the ranking from places ---

(defn- pool-world
  "`n` places, year origins from month 11, outcomes known 24 months after.
  Each year a world gauge g_y (known at the origin, the same at every
  place) moves every place's log odds by b g_y, and a common shock e_y
  (sd 0.4) the gauge does not see moves them too: the level. Each place
  has a fixed input r_i (sd 1) that ranks the places, coefficient 1.2, and
  k noise inputs (20: the all-inputs model is as wide as a real node's,
  so a narrower ranker can hold the weight, as `:down` does at market
  crashes). The gauge is quiet (sd 0.3) but for a few episodes
  (+2.5 in years 12, 22 and 32, -2 in 17). Groups :world (g), :place (r)
  and :noise; with `models` (default every one and the all-inputs model).
  The theory prior on g is 0.6, sd 0.25 (the planted b 0.8). The frailty
  on, evidence the joint issued predictive. `extra` merged in."
  [{:keys [n seed b models k] :or {seed 11 b 0.8 k 20 models #{:base :world :place :noise :all}}} extra]
  (let [rg (m/rng seed)
        yrs 41
        gw (vec (for [y (range yrs)] (case y (12 22 32) 2.5 17 -2.0 (* 0.3 (m/normal! rg)))))
        e (vec (repeatedly yrs #(* 0.4 (m/normal! rg))))
        places (mapv #(str "P" %) (range n))
        r (zipmap places (repeatedly n #(m/normal! rg)))
        noise (into {} (for [c places y (range yrs)] [[c y] (vec (repeatedly k #(m/normal! rg)))]))
        yr (fn [t] (quot (inc t) 12))
        ys (into {} (for [c places y (range yrs)]
                      [[c y] (< (m/next-double! rg) (m/expit (+ -1.5 (* b (gw y)) (e y) (* 1.2 (r c)))))]))]
    (lt/run (merge {:scales [{:name :year :per 12 :horizon 12 :discount 0.998}]
                    :levels [[:country places]]
                    :parent {} :start 0 :end 479 :forget 0.995
                    :target (fn [_ place t] {:y (ys [place (yr t)]) :known-at (+ t 24)})
                    :gauges (fn [_ place t] (into [(gw (yr t)) (r place)] (noise [place (yr t)])))
                    :gauge-width {:year (+ 2 k)}
                    :gauge-groups {:year {:world [0] :place [1] :noise (vec (range 2 (+ 2 k)))}}
                    :gauge-names {:year (into [:g :r] (map #(keyword (str "n" %)) (range k)))}
                    :named-prior {:year {:g [0.6 0.0625]}}
                    :only models
                    :shrink 0.1
                    :flow-std-from :resolved :discount-from :data :clim-learn :current
                    :evidence-at :issue-joint
                    :frailty {:rhos [0.0 0.5] :sds [0.0 0.25 0.5 1.0]}}
                   extra))))

(def ^:private pooled {:frailty {:rhos [0.0 0.5] :sds [0.0 0.25 0.5 1.0] :gauges {:year [:g]}}})

(defn- late-log
  "Mean log score per row of the year forecasts issued from year 8 on."
  [r]
  (log-score (filter #(>= (:origin %) 95) (:forecasts r))))

(defn- episode-p
  "Mean issued p and realized rate at the origin of year y."
  [r y]
  (let [fs (filter #(= (:origin %) (dec (* 12 y))) (:forecasts r))]
    [(/ (reduce + (map :p fs)) (count fs)) (/ (count (filter :y fs)) (double (count fs)))]))

(deftest bnm-v1y-level-from-the-gauge-ranking-from-the-places
  ;; docs/CALIBRATION.md 15: the averaging picks one model. The place model
  ;; ranks but cannot see the gauge, the world model sees the gauge but
  ;; cannot rank, so the averaging holds the place model and issues no
  ;; level. With the gauges in the shock's mean every model issues the
  ;; level, and the averaging picks among the rankers
  (let [w {:n 150 :models #{:base :world :place}}
        on-cfg (assoc-in pooled [:frailty :gauges-from] :place)
        off-r (pool-world w {})
        on-r (pool-world w on-cfg)
        [off on] (map late-log [off-r on-r])
        single (into {} (for [g [:world :place]]
                          [g (late-log (pool-world (assoc w :models #{g}) {:frailty {:rhos [0.0 0.5] :sds [0.0 0.25 0.5 1.0] :from g}}))]))]
    (is (> on (+ off 0.01)) [on off])
    (doseq [[g s] single]
      (is (> on (+ s 0.01)) [g on s]))
    (testing "the episodes after the first are reached: within 0.1 of their rate, where the averaging stays at the calm"
      (doseq [y [22 32]]
        (let [[p rate] (episode-p on-r y) [p0 _] (episode-p off-r y)]
          (is (< (Math/abs (- p rate)) 0.1) [y p rate])
          (is (< p0 (- rate 0.2)) [y p0 rate])))))
  (testing "with an all-inputs model, which reads both and is the right model here, the combination does as well"
    (let [w {:n 150}
          on (late-log (pool-world w pooled))
          off (late-log (pool-world w {}))
          all (late-log (pool-world (assoc w :models #{:all}) {:frailty {:rhos [0.0 0.5] :sds [0.0 0.25 0.5 1.0] :from :all}}))]
      (is (> on off) [on off])
      (is (> on (- all 0.002)) [on all]))))

(defn- beta-v
  "The chosen candidate's beta variance at the last filtered origin."
  [r]
  (first (:beta-v (val (last (get-in r [:frailty [:year :country]]))))))

(deftest bnm-v1y-the-gauge-is-learned-once-per-origin
  ;; beta is a common state: an origin's rows inform it about as much at
  ;; 150 places as at 30, not five times as much
  (let [v30 (beta-v (pool-world {:n 30} pooled))
        v150 (beta-v (pool-world {:n 150} pooled))]
    (is (< v30 0.0625) "it learns")
    (is (< (/ v30 v150) 1.5) [v30 v150])))

(deftest bnm-v1y-the-theory-prior-holds-at-the-first-data
  ;; before any origin is learned, the shock issued is the prior's beta
  ;; times the gauge, less the transient's half variance
  (let [r (pool-world {:n 30} pooled)
        e (get-in r [:book [:year "P0"] 11])
        g (:zg e)]
    (is (some? g))
    (is (< (Math/abs (- (+ (:z e) (* 0.5 0.25 0.25)) (* 0.6 (first g)))) 1e-9) [e g])))

(deftest bnm-v1y-off-is-unchanged-and-bad-values-refused
  (let [w {:n 30}]
    (is (= (:forecasts (pool-world w {})) (:forecasts (pool-world w {:frailty {:rhos [0.0 0.5] :sds [0.0 0.25 0.5 1.0] :gauges {}}}))))
    (testing "the gauges leave the models: the world model drops out"
      (is (= 0.0 (get (lt/weights (pool-world w pooled) :year :country) :world))))
    (doseq [f [{:gauges {:year [:nope]}} {:gauges {:year []}} {:gauges [:g]} {:gauges {:year [:g]} :sds [0.0]}
               {:gauges {:year [:g]} :prior :parent} {:gauges {:year [:r]}} {:gauges {:year [:g]} :gauges-from "all"}]]
      (is (thrown? clojure.lang.ExceptionInfo (pool-world w {:frailty (merge {:rhos [0.0 0.5] :sds [0.0 0.5]} f)})) f))))

;; --- bnm-0fe: the frailty centred on the rate (:frailty {:centre :rate}) ---

(def ^:private base-ps [0.01 0.12 0.5 0.9])
(def ^:private sizes [0.25 1.0 3.0])

(defn- frailty-mean
  "The mean of expit over offsets [[w o] ...] with `zp` added (the
  forecast's own rule)."
  [os zp]
  (reduce + (for [[w o] (lt/with-frailty os zp)] (* w (m/expit o)))))

(deftest bnm-0fe-the-rate-shift
  ;; the shift c with E[expit(eta + c + sd Z)] = expit(eta), by the rule the
  ;; forecast integrates with (five points to sd 1, twenty above)
  (doseq [p base-ps sd sizes]
    (let [eta (m/logit p)
          c (lt/rate-shift (lt/logistic-curve eta 0.0) 0.0 0.0 (* sd sd) sd)
          q (frailty-mean [[1.0 eta]] {:m c :v (* sd sd) :sd sd})]
      (is (< (Math/abs (- q p)) 1e-6) [p sd c q])
      (testing "against a fine trapezoid"
        (is (< (Math/abs (- (fine-normal #(m/expit (+ eta %)) c sd) p)) (* 2e-3 p)) [p sd]))))
  (testing "rare: the odds' half variance; even: none; common: above 0"
    (is (< (Math/abs (- (lt/rate-shift (lt/logistic-curve -14.0 0.0) 0.0 0.0 1.0 1.0) -0.5)) 1e-3))
    (is (< (Math/abs (lt/rate-shift (lt/logistic-curve 0.0 0.0) 0.0 0.0 1.0 1.0)) 1e-9))
    (is (pos? (lt/rate-shift (lt/logistic-curve (m/logit 0.9) 0.0) 0.0 0.0 1.0 1.0))))
  (testing "with the predictive's own variance q (MacKay's probit), and a part not centred (mean rm, variance rv)"
    (doseq [p base-ps sd sizes]
      (let [f (m/logit p) q 0.7 k (/ 1.0 (Math/sqrt (+ 1.0 (/ (* Math/PI q) 8.0))))
            pr (fn [os zp] (reduce + (for [[w o] (lt/with-frailty os zp)] (* w (m/expit (* k o))))))
            c (lt/rate-shift (lt/logistic-curve f q) 0.4 0.09 (* sd sd) sd)]
        (is (< (Math/abs (- (pr [[1.0 f]] {:m (+ 0.4 c) :v (+ 0.09 (* sd sd)) :sd sd})
                            (pr [[1.0 f]] {:m 0.4 :v 0.09 :sd sd})))
               1e-6) [p sd]))))
  (testing "no size, no shift"
    (is (= 0.0 (lt/rate-shift (lt/logistic-curve -1.0 0.0) 0.0 0.0 0.0 0.0)))))

(defn- early
  "The forecasts issued before any row is learned (origins before 35)."
  [r]
  (mapv :p (filter #(< (:origin %) 35) (:forecasts r))))

(defn- close? [a b] (and (= (count a) (count b)) (pos? (count a)) (every? #(< (Math/abs (double %)) 1e-6) (map - a b))))

(deftest bnm-0fe-the-prior-predictive-is-the-base
  ;; with nothing filtered the forecast with the frailty centred on the
  ;; rate is the forecast without it, at any base and size: scalar state,
  ;; the slope on exposure, and the gauges' loadings (their mean and its
  ;; uncertainty kept, the transient centred)
  (doseq [p base-ps sd sizes]
    (let [o {:offset (fn [_ _ _] (m/logit p)) :end 40}
          one {:centre :rate :rhos [0.0] :sds [sd] :penalty 0.0}
          off (shock-world 20 1.0 o)
          on (shock-world 20 1.0 (assoc o :frailty one))
          odds (shock-world 20 1.0 (assoc o :frailty (dissoc one :centre)))
          xoff (exposure-world 30 0.5 1.0 o)
          xon (exposure-world 30 0.5 1.0 (assoc o :frailty (assoc one :exposure-sds [0.5] :exposure-penalty 0.0)))]
      (is (close? (early off) (early on)) [p sd :scalar])
      (is (close? (early xoff) (early xon)) [p sd :slope])
      (when (and (>= sd 1.0) (< 0.05 p))
        (is (not (close? (early off) (early odds))) "the odds' half variance deflates a common base"))))
  (testing "the gauges: the transient centred about the gauges' shift and its uncertainty"
    (doseq [p base-ps sd sizes g [-1.5 0.0 2.0]]
      (let [c {:rho 0.0 :sd sd :b0 [0.6] :bv [0.0625] :mu [0.0 0.6] :P [[(* sd sd) 0.0] [0.0 0.0625]] :t nil :score 0.0 :price 0.0}
            zp (lt/frailty-prior {:prior :own :centre :rate} {:cands [c]} nil 11 12)
            {:keys [m v rm rv vz]} (lt/frailty-at (assoc zp :g [g]) nil)
            eta (m/logit p)
            s (lt/rate-shift (lt/logistic-curve eta 0.0) rm rv vz sd)]
        (is (< (Math/abs (- (frailty-mean [[1.0 eta]] {:m (+ m s) :v v :sd sd})
                            (frailty-mean [[1.0 eta]] {:m rm :v rv :sd sd})))
               1e-6) [p sd g])
        (is (< (Math/abs (- rm (* 0.6 g))) 1e-12))
        (is (< (Math/abs (- vz (* sd sd))) 1e-12))))))

(deftest bnm-0fe-the-prior-under-rate
  ;; the state as it is, the half variance gone from every candidate's
  ;; mean; each candidate's centred variance beside it
  (let [fr {:cands [{:rho 0.0 :sd 1.0 :m 0.0 :v 1.0 :t 11 :score 0.0 :price 0.0}]}
        {:keys [m zc vz]} (lt/frailty-prior {:prior :own :centre :rate} fr nil 35 12)]
    (is (= 0.0 m))
    (is (= 1.0 vz))
    (is (= [[0.0 1.0 1.0 0.0 0.0]] zc)))
  (testing "a level: added as it is and not centred, the transient centred"
    (let [fr {:cands [{:rho 0.0 :sd 1.0 :lsd 0.1 :m 0.0 :v 1.0 :lm -0.8 :lv 0.04 :c 0.0 :t 11 :score 0.0 :price 0.0}]}
          {:keys [m rm rv vz]} (lt/frailty-prior {:prior :own :centre :rate} fr nil 35 12)]
      (is (< (Math/abs (- m -0.8)) 1e-12) m)
      (is (< (Math/abs (- rm -0.8)) 1e-12))
      (is (< (Math/abs (- rv 0.06)) 1e-12) rv)
      (is (= 1.0 vz))))
  (testing "a slope: the place's centred variance sd^2 + usd^2 |e|^2, nothing taken from its mean"
    (let [c {:rho 0.0 :sd 1.0 :usd 0.5 :mu [0.2 0.4] :P [[0.3 0.1] [0.1 0.2]] :t 23 :score 0.0 :price 0.0}
          zp (lt/frailty-prior {:prior :own :centre :rate} {:cands [c]} nil 35 12)
          {:keys [m v rm rv vz]} (lt/frailty-at zp [2.0])]
      (is (= 0.0 m))
      (is (< (Math/abs (- v 2.0)) 1e-12))
      (is (= [0.0 0.0 2.0] [rm rv vz])))))

(deftest bnm-0fe-off-is-unchanged-and-bad-values-refused
  (let [a (shock-world 20 1.0 frail)
        b (shock-world 20 1.0 (assoc-in frail [:frailty :centre] :odds))]
    (is (= (:forecasts a) (:forecasts b)))
    (is (= (:book a) (:book b))))
  (doseq [bad [:prob "rate" true]]
    (is (thrown? clojure.lang.ExceptionInfo (shock-world 3 1.0 {:frailty {:centre bad}})) (pr-str bad))))

(deftest bnm-0fe-a-common-kind-with-no-shock
  ;; a base of 0.4 and no common shock, the frailty held at sd 2: centred on
  ;; the rate the forecasts stay at the rate and the base's intercept, read
  ;; against the current climatology, stays near 0; under the odds' half
  ;; variance (-2 in log odds) the intercept learns to undo it (+1.4), so
  ;; it carries a candidate's size rather than a departure from the climatology
  (let [g (m/rng 5)
        places (mapv #(str "P" %) (range 30))
        yr (fn [t] (quot (inc t) 12))
        ys (into {} (for [c places y (range 40)] [[c y] (< (m/next-double! g) 0.4)]))
        run (fn [centre]
              (lt/run {:scales [{:name :year :per 12 :horizon 12 :discount 0.998}]
                       :levels [[:country places]] :parent {} :start 0 :end 359 :forget 0.995
                       :target (fn [_ place t] {:y (ys [place (yr t)]) :known-at (+ t 24)})
                       :gauges (fn [_ _ _] []) :gauge-width {:year 0}
                       :flow-std-from :resolved :clim-learn :current :discount-from :data
                       :frailty (cond-> {:rhos [0.0] :sds [2.0] :penalty 0.0} centre (assoc :centre centre))}))
        mean-p (fn [r] (let [fs (filter #(>= (:origin %) 95) (:forecasts r))] (/ (reduce + (map :p fs)) (count fs))))
        late (filter #(>= (second (key %)) 8) ys)
        rate (/ (count (filter val late)) (double (count late)))
        icpt (fn [r] (first (augur.dynamic/means (lt/model r :year :country :base))))
        rr (run :rate) ro (run nil)]
    (is (< (Math/abs (- (mean-p rr) rate)) 0.03) [(mean-p rr) rate])
    (is (< (Math/abs (icpt rr)) 0.6) (icpt rr))
    (is (> (icpt ro) 1.0) (icpt ro))))

(deftest bnm-0fe-every-form-of-the-frailty-under-rate
  ;; the scalar state, the level, the slope, the parent and finer priors and
  ;; the gauges' loadings all issue and filter centred on the rate, and each
  ;; still finds what its planted world holds
  (let [rate (fn [cfg] (assoc-in cfg [:frailty :centre] :rate))
        finite? (fn [r] (and (seq (:forecasts r)) (every? #(< 0.0 (:p %) 1.0) (:forecasts r))))
        last-f (fn [r] (val (last (get-in r [:frailty [:year :country]]))))]
    (testing "scalar: the shock is tracked"
      (let [on (shock-world 20 1.0 (rate frail))
            fl (get-in on [:frailty [:year :country]])
            pairs (for [[s {:keys [m]}] fl] [m ((:z on) ((:yr on) s))])]
        (is (finite? on))
        (is (> (corr (map first pairs) (map second pairs)) 0.8))
        (is (pos? (:sd (last-f on))))))
    (testing "level: carried"
      (let [on (persistent-world -1.2 (rate with-level))]
        (is (finite? on))
        (is (pos? (:lsd (last-f on))))
        (is (< (:level (last-f on)) -0.5))))
    (testing "slope: chosen, the place's shocks differ"
      (let [on (exposure-world 150 0.5 1.0 (rate with-exposure))]
        (is (finite? on))
        (is (pos? (:usd (last-f on))))
        (is (not= (:z (val (last (get-in on [:book [:year "P0"]])))) (:z (val (last (get-in on [:book [:year "P149"]]))))))))
    (testing "parent"
      (is (finite? (exposure-world 30 0.5 1.0 (rate (assoc-in with-exposure [:frailty :prior] :parent))))))
    (testing "finer: the year takes the quarter's shock"
      (let [r (fresh-world 30 true {:frailty (assoc finer :centre :rate)})]
        (is (finite? r))
        (is (some #(pos? (:cross (val %) 0.0)) (get-in r [:frailty [:year :country]])))))
    (testing "gauges: beta learned, the issued shock the gauge's shift plus the place's centring"
      (let [r (pool-world {:n 30} (rate pooled))]
        (is (finite? r))
        (is (< (beta-v r) 0.0625))))))

;; --- bnm-56c.40, recursive step 5b: the regime state sets the level ---

(def ^:private chain1
  "A one-gauge chain with the financial family's transitions."
  {:p-cc 0.85 :p-ss 0.6 :signs [1.0] :r 0.5})

(defn- regime-world
  "`n` places, year origins from month 11, each year window known 24 months
  after its origin. A calm/stress chain S_y (chain1's transitions; with
  `regime?` false, calm always) moves every place's log odds by d S_y, and a
  transient (sd 0.3) moves them too. A world gauge read at the origin is a
  noisy emission of S_y (chain1's: the regimes two within-regime sds apart;
  without a regime, pure noise of sd 1). A place input ranks the places
  (1.2 per sd). With `cut` (a year) the gauge and the outcomes from it on
  are redrawn from `seed2`. `extra` merged into the spec; under `:regime-on`
  the regime layer reads the gauge through bnm.regime-filter."
  [{:keys [n seed seed2 d regime? cut yrs regime-on gauges? models sharp? rclim clim?]
    :or {n 120 seed 5 d 2.0 regime? true yrs 60 gauges? true models #{:base :world :place}}} extra]
  (let [draw (fn [sd]
               (let [rg (m/rng sd)
                     {:keys [pbar sw delta]} (rf/emission chain1)
                     s (vec (reductions (fn [s _] (if-not regime? 0
                                                    (let [u (m/next-double! rg)]
                                                      (if (= 1 s) (if (< u 0.6) 1 0) (if (< u 0.15) 1 0)))))
                                        0 (range (dec yrs))))
                     g (mapv (fn [s] (cond
                                       ;; step 5c: a sharp precursor, read as a sure regime
                                       sharp? (+ (if (= 1 s) 3.0 -1.0) (* 0.1 (m/normal! rg)))
                                       regime? (+ (if (= 1 s) (* (- 1.0 pbar) delta) (- (* pbar delta))) (* sw (m/normal! rg)))
                                       :else (m/normal! rg)))
                             s)
                     e (vec (repeatedly yrs #(* 0.3 (m/normal! rg))))
                     u (vec (repeatedly (* n yrs) #(m/next-double! rg)))]
                 {:s s :g g :e e :u u}))
        a (draw seed)
        b (when cut (draw seed2))
        pick (fn [k y] (if (and cut (>= y cut)) ((b k) y) ((a k) y)))
        places (mapv #(str "P" %) (range n))
        r (zipmap places (repeatedly n (let [rg (m/rng (+ 1000 seed))] #(m/normal! rg))))
        ix (zipmap places (range))
        yr (fn [t] (quot (inc t) 12))
        y-of (fn [c y] (< (if (and cut (>= y cut)) ((:u b) (+ (* n y) (ix c))) ((:u a) (+ (* n y) (ix c))))
                          (m/expit (+ -1.8 (* d (pick :s y)) (pick :e y) (* 1.2 (r c))))))
        origins (range 11 (- (* 12 yrs) 12) 12)
        reader (rf/reader chain1 origins (fn [t] [(pick :g (yr t))]) 1.0)
        pi-at (rf/pi-reader chain1 origins (fn [t] [(pick :g (yr t))]))]
    (assoc (lt/run (merge {:scales [{:name :year :per 12 :horizon 12 :discount 0.998}]
                    :levels [[:country places]]
                    :parent {} :start 0 :end (- (* 12 yrs) 13) :forget 0.995
                    :target (fn [_ place t] {:y (y-of place (yr t)) :known-at (+ t 24)})
                    :gauges (fn [_ place t] [(pick :g (yr t)) (r place)])
                    :gauge-width {:year 2}
                    :gauge-groups {:year {:world [0] :place [1]}}
                    :gauge-names {:year [:g :r]}
                    :named-prior {:year {:g [0.5 0.0625]}}
                    :only models
                    :shrink 0.1
                    :flow-std-from :resolved :discount-from :data :clim-learn :current
                    :evidence-at :issue-joint
                    :frailty (cond-> {:rhos [0.0 0.5] :sds [0.0 0.25 0.5 1.0]}
                               gauges? (assoc :gauges {:year [:g]} :gauges-from :place))}
                   (when regime-on {:regime {:year {:at reader :prior [1.0 0.25]}}})
                   ;; step 5c: the node's climatology (an :offset with nothing to say)
                   (when (or clim? rclim) {:offset (fn [_ _ _] nil)})
                   (when rclim {:regime-clim {:year (cond-> {:at pi-at}
                                                      gauges? (assoc :gauge-mean (fn [t] (when-let [p (pi-at t)] [(rf/emission-mean chain1 1.0 p)]))))}})
                   extra))
           :pi-at pi-at)))

(defn- regime-late-log [r] (log-score (filter #(>= (:origin %) 239) (:forecasts r))))

(defn- by-regime
  "Mean issued p and realized rate at the origins from year 20 whose window
  is (1) or is not (0) in stress, in the world of `w`."
  [r w stress?]
  (let [rg (m/rng (:seed w 5))
        ;; the chain as regime-world draws it, first
        s (vec (reductions (fn [s _] (let [u (m/next-double! rg)] (if (= 1 s) (if (< u 0.6) 1 0) (if (< u 0.15) 1 0))))
                           0 (range (dec (:yrs w 60)))))
        fs (filter #(and (>= (:origin %) 239) (= (if stress? 1 0) (s (quot (inc (:origin %)) 12))) (some? (:y %))) (:forecasts r))]
    [(/ (reduce + (map :p fs)) (count fs)) (/ (count (filter :y fs)) (double (count fs)))]))

(def ^:private regime-stack
  "5a's stack (frailty with the gauge mean) without and with the regime
  layer, in the default regime world; shared by the deftest and the gap."
  (delay [(regime-world {} {}) (regime-world {:regime-on true} {})]))

(deftest bnm-56c-40-the-regime-raises-the-level-within-the-lag
  (let [w {}
        frail (regime-world (assoc w :gauges? false :models #{:base :place}) {})
        frail-r (regime-world (assoc w :gauges? false :models #{:base :place} :regime-on true) {})
        [stack stack-r] @regime-stack
        [lf lfr ls lsr] (map regime-late-log [frail frail-r stack stack-r])]
    (testing "with no gauge anywhere (banking's node): the frailty alone cannot move within the lag, the regime layer does"
      (is (> lfr (+ lf 0.01)) [lfr lf])
      (let [[p0 rate] (by-regime frail w true) [p1 _] (by-regime frail-r w true)
            [c0 crate] (by-regime frail w false) [c1 _] (by-regime frail-r w false)]
        (is (> p1 (+ p0 0.05)) [:stress p1 p0 rate])
        (is (< c1 c0) [:calm c1 c0 crate])))
    ;; an additional check, not the acceptance rule: the assertion as first
    ;; written ("does better still") is the known gap below
    (testing "on top of the gauge mean (5a's stack) it costs nothing"
      (is (>= lsr (- ls 0.002)) [lsr ls]))
    (testing "delta is chosen and learned where no gauge reads the level"
      (let [fr (val (last (get-in frail-r [:frailty [:year :country]])))]
        (is (:regime fr) fr)
        (is (> (last (:beta fr)) 0.5) fr)))))

(kg/defgap bnm-56c-40-on-top-of-the-gauge-mean-known-gap-bnm-56c-40
  "bnm-56c.40: on top of 5a's gauge mean the regime layer was to do better
  still. It does not: where the gauge is the regime's only emission, the
  linear gauge mean already carries the level; the regime candidates earned
  1.24 nats over 40 origins, under the 2-nat price, and the layer stayed off
  (late log -0.5002 both). docs/CALIBRATION.md 'Regime layer'. Open."
  (let [[stack stack-r] @regime-stack
        [ls lsr] (map regime-late-log [stack stack-r])]
    (testing "on top of the gauge mean (5a's stack) it does better still"
      (is (> lsr (+ ls 0.01)) [lsr ls]))))

(deftest bnm-56c-40-no-regime-the-layer-stays-off
  (let [w {:regime? false :n 60}
        off (regime-world w {})
        on (regime-world (assoc w :regime-on true) {})]
    (is (every? #(false? (:regime (val %))) (get-in on [:frailty [:year :country]])))
    (is (= (count (:forecasts off)) (count (:forecasts on))))
    (is (every? true? (map (fn [a b] (< (Math/abs (- (:p a) (:p b))) 1e-12)) (:forecasts off) (:forecasts on))))))

(deftest bnm-56c-40-no-lookahead
  ;; the gauge and the outcomes from year 30 redrawn: every forecast and
  ;; book entry issued before then is unchanged
  (let [w {:n 40 :regime-on true}
        a (regime-world (assoc w :cut 30 :seed2 91) {})
        b (regime-world (assoc w :cut 30 :seed2 92) {})
        before (fn [r] (filter #(< (:origin %) 359) (:forecasts r)))]
    (is (seq (:book a)) "a run's book is its result's :book (lt/book reads a state)")
    (is (= (before a) (before b)))
    (is (= (into {} (for [[k byo] (:book a)] [k (into {} (filter #(< (key %) 359) byo))]))
           (into {} (for [[k byo] (:book b)] [k (into {} (filter #(< (key %) 359) byo))]))))
    (is (not= (:forecasts a) (:forecasts b)))))

(deftest bnm-56c-40-off-is-unchanged-and-bad-values-refused
  (let [w {:n 30 :yrs 20}]
    (testing "no :regime: the spec as before (the golden test pins the rest)"
      (is (= (:forecasts (regime-world w {})) (:forecasts (regime-world w {:regime nil})))))
    (doseq [[extra why] [[{:frailty nil} "needs the frailty"]
                         [{:frailty {:rhos [0.0] :sds [0.0 0.5] :prior :parent}} "prior :own only"]
                         [{:frailty {:rhos [0.0] :sds [0.0]}} "an sd above 0"]
                         [{:frailty {:rhos [0.0] :sds [0.0 0.5] :level-sds [0.0 0.1]}} "no level"]
                         [{:frailty {:rhos [0.0] :sds [0.0 0.5] :regime-penalty -1}} "a price of at least 0"]]]
      (is (thrown? clojure.lang.ExceptionInfo (regime-world (assoc w :regime-on true :gauges? false) extra)) why))
    (is (thrown? clojure.lang.ExceptionInfo
                 (regime-world (assoc w :gauges? false) {:regime {:year {:at (fn [_] nil) :prior [1.0]}}})))))
;; --- bnm-56c.40, recursive step 5c: the regime climatology ---

(deftest bnm-56c-40-rclim-the-level
  ;; logit(pi r_s + (1 - pi) r_c), each regime's rate under a beta prior of
  ;; strength a centred on the overall rate rbar
  (let [rbar 0.2 a 10.0]
    (testing "no regime-classed rows: the overall climatology, whatever pi"
      (doseq [pi [0.0 0.3 1.0]]
        (is (< (Math/abs (- (lt/regime-level {} rbar a pi) (m/logit rbar))) 1e-12))))
    (let [cnt {:s1 30.0 :s 60.0 :c1 9.0 :c 90.0}
          rs (/ (+ 30.0 (* a rbar)) (+ 60.0 a))
          rc (/ (+ 9.0 (* a rbar)) (+ 90.0 a))]
      (testing "the mixture is taken in probability"
        (is (< (Math/abs (- (lt/regime-level cnt rbar a 1.0) (m/logit rs))) 1e-12))
        (is (< (Math/abs (- (lt/regime-level cnt rbar a 0.0) (m/logit rc))) 1e-12))
        (is (< (Math/abs (- (lt/regime-level cnt rbar a 0.4) (m/logit (+ (* 0.4 rs) (* 0.6 rc))))) 1e-12))))))

(defn- late-by-regime
  "Mean issued p and realized rate at late origins in stress (or calm), in
  the world `w` (the chain as regime-world draws it)."
  [r w stress?]
  (by-regime r w stress?))

(def ^:private rclim-sharp
  "Step 5c's sharp-precursor world at banking's node (no frailty gauge):
  [world, the climatology alone, the regime climatology]."
  (delay (let [w {:sharp? true :gauges? false :models #{:base :place}}]
           [w (regime-world (assoc w :clim? true) {}) (regime-world (assoc w :rclim true) {})])))

(deftest bnm-56c-40-rclim-reaches-the-regime-rate-within-the-lag
  ;; the level reaches each regime's rate at the origin; the frailty alone
  ;; does not. The stress half is the known gap below
  (let [[w off on] @rclim-sharp]
    (let [[p1 rate] (late-by-regime on w false)]
      (is (< (Math/abs (- p1 rate)) 0.05) [:on :calm p1 rate]))
    (let [[p0 rate] (late-by-regime off w true)]
      (is (> (Math/abs (- p0 rate)) 0.05) [:off :stress p0 rate]))))

(kg/defgap bnm-56c-40-rclim-reaches-the-stress-rate-known-gap-bnm-56c-40
  "bnm-56c.40 step 5c: in the sharp-precursor world the regime climatology
  was to take stress origins to the stress rate (within 0.05 of 0.524). It
  issues 0.42: the offset reaches 0.50, but the climatology is a marginal
  rate and the models add their ranking on the conditional scale with one
  intercept (-0.19), learned mostly from calm rows; the stress gap on the
  conditional scale is 2.0 against 1.39 on the marginal. The frailty's odds
  deflation takes another 0.15 log odds. docs/CALIBRATION.md 'Regime
  climatology'. Open."
  (let [[w _ on] @rclim-sharp
        [p1 rate] (late-by-regime on w true)]
    (is (< (Math/abs (- p1 rate)) 0.05) [:on :stress p1 rate])))

(def ^:private rclim-noisy
  "5b's noisy-gauge world on 5a's stack: [the stack, the regime climatology]."
  (delay [(regime-world {:clim? true} {}) (regime-world {:rclim true} {})]))

(deftest bnm-56c-40-rclim-on-the-gauge-mean
  ;; the gauge mean reads the gauge's departure from its regime mean; the
  ;; late log score against the stack is the known gap below
  (let [[stack on] @rclim-noisy]
    (testing "the gauge mean read at each origin is the gauge less E[g | pi]"
      (let [bs (:book stack) bo (:book on)]
        (doseq [t [119 239 359 479] :let [g (first (get-in bs [[:year "P0"] t :zg]))
                                          gc (first (get-in bo [[:year "P0"] t :zg]))
                                          pi ((:pi-at on) t)]]
          (is (and g gc pi) t)
          (is (< (Math/abs (- gc (- g (rf/emission-mean chain1 1.0 pi)))) 1e-12) [t g gc pi]))))))

(kg/defgap bnm-56c-40-rclim-on-the-gauge-mean-known-gap-bnm-56c-40
  "bnm-56c.40 step 5c: on 5a's stack in the noisy-gauge world the regime
  climatology was to score no worse than the stack. Late log -0.4958
  against -0.4939: the centred gauge mean carries only within-regime noise
  here, and the uncentred one (-0.4919) was making up part of the stress
  level the marginal climatology misses (the known gap above).
  docs/CALIBRATION.md 'Regime climatology'. Open."
  (let [[stack on] @rclim-noisy
        [ls lr] (map regime-late-log [stack on])]
    (is (>= lr ls) [lr ls])))

(deftest bnm-56c-40-rclim-no-regime-is-the-climatology
  ;; tolerance fixed in the design: mean |dp| under 0.005, late log within 0.002
  (let [w {:regime? false :n 60}
        off (regime-world (assoc w :clim? true) {})
        on (regime-world (assoc w :rclim true) {})
        late (fn [r] (filter #(>= (:origin %) 239) (:forecasts r)))
        dps (map (fn [a b] (Math/abs (- (:p a) (:p b)))) (late off) (late on))]
    (is (= (count (:forecasts off)) (count (:forecasts on))))
    (is (< (/ (reduce + dps) (count dps)) 0.005) (/ (reduce + dps) (count dps)))
    (is (< (Math/abs (- (regime-late-log on) (regime-late-log off))) 0.002) [(regime-late-log on) (regime-late-log off)])))

(deftest bnm-56c-40-rclim-no-lookahead
  (let [w {:n 40 :rclim true}
        a (regime-world (assoc w :cut 30 :seed2 91) {})
        b (regime-world (assoc w :cut 30 :seed2 92) {})
        before (fn [r] (filter #(< (:origin %) 359) (:forecasts r)))]
    (is (seq (:book a)) "a run's book is its result's :book (lt/book reads a state)")
    (is (= (before a) (before b)))
    (is (= (into {} (for [[k byo] (:book a)] [k (into {} (filter #(< (key %) 359) byo))]))
           (into {} (for [[k byo] (:book b)] [k (into {} (filter #(< (key %) 359) byo))]))))
    (is (not= (:forecasts a) (:forecasts b)))))

(deftest bnm-56c-40-rclim-off-is-unchanged-and-bad-values-refused
  (let [w {:n 30 :yrs 20 :clim? true}
        at (fn [_] 0.5)]
    (is (= (:forecasts (regime-world w {})) (:forecasts (regime-world w {:regime-clim nil}))))
    (doseq [[extra why] [[{:clim-learn nil :regime-clim {:year {:at at}}} "needs :clim-learn :current"]
                         [{:offset nil :regime-clim {:year {:at at}}} "needs a climatology to replace (an :offset)"]
                         [{:regime-clim {:year {:at 3}}} "a reader"]
                         [{:regime-clim {:year {:at at :gauge-mean 3}}} "a gauge-mean reader"]]]
      (is (thrown? clojure.lang.ExceptionInfo (regime-world w extra)) why))
    (is (thrown? clojure.lang.ExceptionInfo (regime-world (assoc w :regime-on true :rclim true) {})) "not with 5b's delta")))

;; --- recursive step 4b (bnm-56c.38): an issuing next-quarter scale ---

(def ^:private nq-episodes
  "Origins (March ends, never a year origin) whose next quarter holds a
  planted common shock, announced by the world gauge read at the origin."
  [242 302 362 422 482 542])

(defn- nq-world
  "`n` places with events by month and no signal of their own. The world
  gauge read at quarter end t is noise (sd 0.4), or +2.5 at each of
  `nq-episodes`; the months of the quarter after t move by 1.2 times it.
  Scales: :quarter-next (window t..t+3, known at t+6; a leaf, `nq?`),
  :quarter-lead (t+3..t+12, known at t+15) and :year (t..t+12, known at
  t+24), every one reading the gauge. 50 years; `perturb` redraws every
  event after it; `extra` merged in."
  [n nq? extra & [{:keys [perturb leaf] :or {leaf true}}]]
  (let [months 600
        noise (let [g (m/rng 53)] (vec (repeatedly (+ months 24) #(* 0.4 (m/normal! g)))))
        ep (set nq-episodes)
        ;; the gauge read at quarter end t (and carried to the next)
        gauge (fn [t] (let [q (- t (mod (- t 2) 3))] (cond (ep q) 2.5 (neg? q) 0.0 :else (noise q))))
        ;; month mo lies in the quarter after origin q = the last quarter end before mo
        shock (fn [mo] (let [q (- (dec mo) (mod (- (dec mo) 2) 3))] (* 1.2 (gauge q))))
        draw (fn [seed] (let [g (m/rng seed)]
                          (into {} (for [c (range n) mo (range (+ months 24))]
                                     [[c mo] (< (m/next-double! g) (m/expit (+ -5.0 (shock mo))))]))))
        a (draw 61)
        ev (if perturb (let [b (draw 67)] (fn [k] (if (> (second k) perturb) (b k) (a k)))) a)
        places (mapv #(str "P" %) (range n))
        ix (zipmap places (range))
        any? (fn [place lo hi] (boolean (some #(ev [(ix place) %]) (range (inc lo) (inc hi)))))]
    (lt/run (merge {:scales (vec (concat (when nq? [(cond-> {:name :quarter-next :per 3 :offset 0 :horizon 3 :discount 0.995} leaf (assoc :leaf true))])
                                         [{:name :quarter-lead :per 3 :offset 3 :horizon 9 :discount 0.995}
                                          {:name :year :per 12 :horizon 12 :discount 0.998}]))
                    :levels [[:country places]]
                    :parent {} :start 0 :end (dec months) :forget 0.995
                    :target (fn [scale place t]
                              (case scale
                                :quarter-next {:y (any? place t (+ t 3)) :known-at (+ t 6)}
                                :quarter-lead {:y (any? place (+ t 3) (+ t 12)) :known-at (+ t 15)}
                                :year {:y (any? place t (+ t 12)) :known-at (+ t 24)}))
                    :gauges (fn [_ _ t] [(gauge t)])
                    :gauge-width {:quarter-next 1 :quarter-lead 1 :year 1}
                    :gauge-names {:quarter-next [:g] :quarter-lead [:g] :year [:g]}
                    :named-prior {:quarter-next {:g [1.0 0.0625]}}
                    :flow-std-from :resolved}
                   extra))))

(def ^:private nq-frailty {:rhos [0.0 0.5] :sds [0.25 0.5] :gauges {:quarter-next [:g]}})

(defn- mean-p [r scale t]
  (let [ps (keep #(when (and (= scale (:scale %)) (= t (:origin %))) (:p %)) (:forecasts r))]
    (/ (reduce + ps) (count ps))))

(defn- realized [r scale t]
  (let [ys (keep #(when (and (= scale (:scale %)) (= t (:origin %))) (:y %)) (:forecasts r))]
    (/ (count (filter true? ys)) (double (count ys)))))

(deftest bnm-56c-38-the-next-quarter-issues-the-announced-shock
  ;; at each episode origin the next quarter's rate is 1 - (1 - expit(-2))^3,
  ;; about 0.32 (0.21-0.35 realized), against about 0.02 otherwise. The next-quarter scale reads the gauge at t and
  ;; issues for (t, t+3]; the quarter-lead and the year issued at t-3 (the
  ;; year at the December before) hold that quarter in their windows but read
  ;; the gauge before it moved
  (let [r (nq-world 100 true {:frailty nq-frailty})]
    (doseq [t nq-episodes
            :let [nq (mean-p r :quarter-next t)
                  ;; their implied hazard for the quarter (t, t+3] under a constant hazard
                  ql (- 1.0 (Math/pow (- 1.0 (mean-p r :quarter-lead (- t 3))) (/ 1.0 3.0)))
                  yr (- 1.0 (Math/pow (- 1.0 (mean-p r :year (- t 3))) (/ 1.0 4.0)))]]
      (is (> (realized r :quarter-next t) 0.15) [t (realized r :quarter-next t)])
      ;; at least the alert threshold at 4:1
      (is (>= nq 0.2) [t nq])
      (is (< ql 0.08) [t ql])
      (is (< yr 0.08) [t yr]))
    (testing "calm quarters stay low"
      (let [calm (remove (set nq-episodes) (filter #(<= 242 % 590) (range 2 600 3)))]
        (is (< (/ (reduce + (map #(mean-p r :quarter-next %) calm)) (count calm)) 0.06))))
    (testing "the leaf issues: forecasts, book, weights and its filtered shock with beta"
      (is (some #(= :quarter-next (:scale %)) (:forecasts r)))
      (is (seq (get-in r [:book [:quarter-next "P0"]])))
      (is (contains? (:weights r) [:quarter-next :country]))
      (is (some :beta (vals (get-in r [:frailty [:quarter-next :country]])))))))

(deftest bnm-56c-38-the-leaf-changes-nothing-else
  ;; nothing reads the leaf: every other scale's forecasts, book, weights
  ;; and frailty are as without it
  (let [without (nq-world 20 false {:frailty nq-frailty})
        with (nq-world 20 true {:frailty nq-frailty})
        other (fn [r] (remove #(= :quarter-next (:scale %)) (:forecasts r)))
        drop-nq (fn [m] (into {} (remove #(= :quarter-next (first (key %))) m)))]
    (is (= (:forecasts without) (other with)))
    (is (= (:book without) (drop-nq (:book with))))
    (is (= (:weights without) (drop-nq (:weights with))))
    (is (= (:frailty without) (drop-nq (:frailty with))))
    (testing "without the frailty too"
      (is (= (:forecasts (nq-world 20 false {})) (other (nq-world 20 true {})))))))

(deftest bnm-56c-38-a-scale-read-by-others-moves-them
  ;; the same scale not marked a leaf is read through the year's :up group,
  ;; so the leaf mark is what keeps the others as they were
  (let [without (nq-world 20 false {})
        read (nq-world 20 true {} {:leaf false})]
    (is (not= (filter #(= :year (:scale %)) (:forecasts without))
              (filter #(= :year (:scale %)) (:forecasts read))))))

(deftest bnm-56c-38-no-lookahead
  ;; every event after month 400 redrawn: nothing issued at or before 400 changes
  (let [cut 400
        a (nq-world 20 true {:frailty nq-frailty})
        b (nq-world 20 true {:frailty nq-frailty} {:perturb cut})
        upto (fn [r] (map (juxt :scale :place :origin :p) (filter #(<= (:origin %) cut) (:forecasts r))))]
    (is (= (upto a) (upto b)))
    (is (not= (map :p (:forecasts a)) (map :p (:forecasts b))) "the redraw is seen after the cut")
    (is (= (into {} (for [[k byo] (:book a)] [k (subseq byo <= cut)]))
           (into {} (for [[k byo] (:book b)] [k (subseq byo <= cut)]))))))

(deftest bnm-56c-38-a-leaf-is-not-frailty-only
  (is (thrown? clojure.lang.ExceptionInfo
               (lt/run {:scales [{:name :q :per 3 :horizon 3 :leaf true :frailty-only true} {:name :year :per 12 :horizon 12}]
                        :levels [[:country ["P0"]]] :parent {} :start 0 :end 30 :frailty {}
                        :target (fn [_ _ _] nil) :gauges (fn [_ _ _] []) :gauge-width {}}))))

(deftest a-tap-sees-each-issued-row-and-changes-nothing
  ;; bnm-7ny: :tap (fn [row]) is called once per issued row with its inputs,
  ;; mean offset, each model's log odds and the weights, for diagnosis; the
  ;; run is the same with or without it
  (let [taps (atom [])
        a (lt/run (spec (world 5)))
        b (lt/run (assoc (spec (world 5)) :tap #(swap! taps conj %)))
        e (first (filter #(= :year (:scale %)) @taps))]
    (is (= (:forecasts a) (:forecasts b)))
    (is (= (count (filter #(= :year (:scale %)) (:forecasts b))) (count (filter #(= :year (:scale %)) @taps))))
    (is (every? #(contains? e %) [:scale :level :place :t :x :o :f :w :models]))
    (is (contains? (:f e) :all))
    ;; the node's models as issued: each one's predictive at the row is the :f tapped
    (is (= (set (keys (:f e))) (set (keys (:models e)))))
    (is (every? (fn [[g m]] (== (get (:f e) g) (:f (augur.dynamic/predictive m (:x e) (:o e))))) (:models e)))
    (is (< (Math/abs (- 1.0 (reduce + (vals (:w e))))) 1e-9))
    (testing "bnm-7yg.8.6: :osz, the offsets after the frailty, rebuild the issued p from the models and weights"
      (doseq [r (filter #(= :year (:scale %)) @taps)
              :let [p (some #(when (and (= (:scale %) :year) (= (:place %) (:place r)) (= (:origin %) (:t r))) (:p %))
                            (:forecasts b))
                    mix (reduce + (for [[wj oj] (:osz r) [g m] (:models r)]
                                    (* wj (get (:w r) g 0.0) (augur.dynamic/predict m (:x r) oj))))]]
        (is (< (Math/abs (- p mix)) 1e-9) (str (:place r) " " (:t r)))))))

(deftest a-tap-carries-the-frailty-offsets
  ;; with a frailty, the issued p is integrated over the common shock: :osz
  ;; holds those offsets, and they are not the mean offset :o alone
  (let [taps (atom [])
        b (lt/run (assoc (spec (world 5)) :frailty {} :tap #(swap! taps conj %)))
        rs (filter #(= :year (:scale %)) @taps)]
    (is (seq rs))
    (doseq [r rs
            :let [p (some #(when (and (= (:scale %) :year) (= (:place %) (:place r)) (= (:origin %) (:t r))) (:p %))
                          (:forecasts b))
                  mix (reduce + (for [[wj oj] (:osz r) [g m] (:models r)]
                                  (* wj (get (:w r) g 0.0) (augur.dynamic/predict m (:x r) oj))))]]
      (is (< (Math/abs (- p mix)) 1e-9) (str (:place r) " " (:t r))))
    (is (some #(> (count (:osz %)) 1) rs) "the frailty integrates over several offsets")))

(deftest the-stack-option-changes-only-the-forecast-issued
  ;; bnm-7yg.8.8: under :stack the year country forecasts are R1's stack of
  ;; the node's group models, refit at each origin on the rows known by it;
  ;; every other forecast, the book and the weights are the averaging's
  (let [sp (spec (world 5))
        taps (atom [])
        a (lt/run (spec (world 5)))
        ;; each run its own world: the gauges draw from the world's generator
        b (lt/run (assoc sp :stack {:scale :year :level :country :month 11 :from 0} :tap #(swap! taps conj %)))
        yc? #(and (= :year (:scale %)) (= 2 (count (:place %))))
        rows (filterv #(and (= :year (:scale %)) (= :country (:level %))) @taps)
        dev (fn [r] (bnm.stack/deviations (vec (sort-by str (keys (:models r)))) (:f r) (:w r) (:o r)))
        train (vec (for [r rows :let [tg ((:target sp) :year (:place r) (:t r))] :when (some? (:y tg))]
                     {:e (dev r) :off (bnm.stack/mean-offset (:osz r)) :y (if (:y tg) 1.0 0.0)
                      :origin (:t r) :known-at (:known-at tg)}))
        issued (into {} (for [f (:forecasts b) :when (yc? f)] [[(:place f) (:origin f)] (:p f)]))
        plain (into {} (for [f (:forecasts a) :when (yc? f)] [[(:place f) (:origin f)] (:p f)]))
        stacked (atom 0)]
    (is (= (remove yc? (:forecasts a)) (remove yc? (:forecasts b))))
    (is (= (:book a) (:book b)))
    (is (= (:weights a) (:weights b)))
    (doseq [r rows
            :let [fit (bnm.stack/fit-at train (:t r) 0)
                  want (if fit (bnm.stack/forecast fit (dev r) (:osz r)) (plain [(:place r) (:t r)]))]]
      (when fit (swap! stacked inc))
      (is (< (Math/abs (- want (issued [(:place r) (:t r)]))) 1e-12) (str (:place r) " " (:t r))))
    (is (pos? @stacked) "the stack is fitted at some origins")))

(deftest rows-issued-uninformed-teach-the-models-but-not-the-weights
  ;; bnm-56c.26: under :evidence-from :informed a row issued before its node
  ;; had a resolved outcome (its forecast climatology's 0.5 or a prior) is
  ;; learned with augur's :evidence false: the averaging does not score it.
  ;; In the toy world the year outcomes start at origin 35, known at 47. A
  ;; strong prior on the year gauge makes the models issue different p
  ;; before anything resolves, as the theory priors do in the real nodes.
  (let [pri (fn [sp] (assoc sp :prior (fn [scale _ _] (when (= :year scale) {1 [3.0 0.01]}))))
        sp (assoc (pri (spec (world 5))) :evidence-from :informed)
        k [:year :country]
        upto (fn [sp t] (loop [s (lt/start sp)] (if (> (:t s) t) s (recur (lt/step sp s)))))
        pend (fn [s] (get-in s [:st :pending k]))]
    (is (every? #(and (= 35 (:origin %)) (:uninformed %)) (pend (upto sp 35))) "the first rows are issued uninformed")
    (is (every? #(and (= 47 (:origin %)) (not (:uninformed %))) (pend (upto sp 47))) "once an outcome resolved, informed")
    (testing "the weights after learning only uninformed rows stay even among the live models"
      (let [w-at (fn [sp] (second (first (filter #(= 47 (first %)) (get (:weights (lt/finish (upto sp 47))) k)))))
            even? (fn [w] (let [v (filter pos? (vals w))] (every? #(< (Math/abs (- % (first v))) 1e-9) v)))]
        (is (even? (w-at sp)) (str (w-at sp)))
        (is (not (even? (w-at (pri (spec (world 5)))))) "without the option they move")))))

(deftest the-reference-method-issues-the-reference-logit
  ;; bnm-7yg.8.8: :stack's :method :reference issues R1's reference logit on
  ;; the node's inputs, refit at each origin; nothing else changes
  (let [sp (spec (world 5))
        taps (atom [])
        a (lt/run (spec (world 5)))
        b (lt/run (assoc sp :stack {:scale :year :level :country :month 11 :from 0 :method :reference} :tap #(swap! taps conj %)))
        yc? #(and (= :year (:scale %)) (= 2 (count (:place %))))
        rows (filterv #(and (= :year (:scale %)) (= :country (:level %))) @taps)
        train (vec (for [r rows :let [tg ((:target sp) :year (:place r) (:t r))] :when (some? (:y tg))]
                     {:x (:x r) :off (bnm.stack/mean-offset (:osz r)) :y (if (:y tg) 1.0 0.0) :origin (:t r) :known-at (:known-at tg)}))
        issued (into {} (for [f (:forecasts b) :when (yc? f)] [[(:place f) (:origin f)] (:p f)]))
        fitted (atom 0)]
    (is (= (remove yc? (:forecasts a)) (remove yc? (:forecasts b))))
    (is (= (:book a) (:book b)))
    (doseq [r rows :let [fit (bnm.stack/reference-at train (:t r) 0)] :when fit]
      (swap! fitted inc)
      (is (< (Math/abs (- (bnm.stack/forecast-reference fit (:x r) (:osz r)) (issued [(:place r) (:t r)]))) 1e-12)))
    (is (pos? @fitted))))

(deftest quiet-weights-zero-the-wave-origins
  (let [cfg {:factor 1.5 :min 2}
        rows (fn [o n1 n] (for [i (range n)] {:origin o :place (str "c" i) :y (< i n1)}))]
    (testing "before `min` origins are counted nothing is a wave"
      (let [[rs h] (lt/quiet-weights cfg nil (concat (rows 11 4 4) (rows 23 0 4)))]
        (is (every? #(nil? (:learn %)) rs))
        (is (= {:sum 1.0 :n 2} h))))
    (testing "an origin at 1.5 times the mean of those before is not learned; its share still counts"
      (let [[rs h] (lt/quiet-weights cfg {:sum 0.5 :n 2} (concat (rows 35 2 4) (rows 47 1 4)))]
        ;; 35: share 0.5 against a mean of 0.25, a wave; 47: 0.25 against (0.5+0.5)/3 = 0.333, quiet
        (is (= [false false false false] (map :learn (filter #(= 35 (:origin %)) rs))))
        (is (every? #(nil? (:learn %)) (filter #(= 47 (:origin %)) rs)))
        (is (= {:sum 1.25 :n 4} h))))
    (testing "a wave's rows keep their other keys"
      (let [[rs _] (lt/quiet-weights cfg {:sum 0.0 :n 2} [{:origin 11 :y true :w 0.5} {:origin 11 :y false :w 0.5}])]
        (is (= [0.5 0.5] (map :w rs)))
        (is (= [false false] (map :learn rs)))))))

(deftest quiet-learn-changes-only-the-named-node
  ;; a fresh world per run: its year gauges draw from a stateful generator
  (let [base (lt/run (assoc (spec (world 3)) :end 300))
        ;; countries are named with two characters, regions with one
        by (fn [r scale level] (into {} (for [f (:forecasts r) :when (and (= scale (:scale f)) (= level (if (= 2 (count (:place f))) :country :region)))]
                                          [[(:place f) (:origin f)] (:p f)])))
        never (lt/run (assoc (spec (world 3)) :end 300 :quiet-learn {[:year :country] {:factor 1.5 :min 1000000}}))
        always (lt/run (assoc (spec (world 3)) :end 300 :quiet-learn {[:year :country] {:factor 0.0 :min 0}}))]
    (testing "no wave: the same forecasts"
      (is (= (map :p (:forecasts base)) (map :p (:forecasts never)))))
    ;; the month node reads the year's states and errors, so it moves with it
    (testing "every origin a wave: the year country node's coefficients learn nothing from its outcomes"
      (is (not= (by base :year :country) (by always :year :country))))
    (testing "but the averaging still scores them: its weights move"
      (let [ws (map second (get-in always [:weights [:year :country]]))]
        (is (< 1 (count (distinct ws))))))))
