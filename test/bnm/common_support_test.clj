(ns bnm.common-support-test
  "bnm-1hu, :common-support true (t193, docs/CALIBRATION.md step 3): the
  averaging compares two groups only on the origins both had input at
  issue (augur's :common-support, the leader form). The planted world of
  the withdrawn :late-entry test: a group reading the true stress from
  month 240, another reading it through heavy noise from the start."
  (:require [augur.math :as m]
            [bnm.lattice :as lt]
            [clojure.test :refer [deftest is testing]]))

(def ^:private countries (mapv #(str "c" %) (range 12)))
(def ^:private parent (merge (zipmap countries (repeat "R")) {"R" "W"}))
(def ^:private months 600)
(def ^:private from 240)

(defn- world [seed]
  (let [g (m/rng seed)
        stress (into {} (for [c countries]
                          [c (vec (reductions (fn [s _] (+ (* 0.97 s) (* 0.35 (m/normal! g)))) 0.0 (range (dec months))))]))
        built (fn [c t] (/ (reduce + (subvec (stress c) (max 0 (- t 35)) (inc t))) (double (min 36 (inc t)))))
        crisis (into {} (for [c countries]
                          [c (into {} (for [y (range 1 (quot months 12))]
                                        [y (< (m/next-double! g) (m/expit (- (* 3.0 (built c (dec (* 12 y)))) 2.5)))]))]))]
    {:built built :crisis crisis
     ;; noise as a function of where and when, the same in every run
     :noise (fn [k place origin] (m/normal! (m/rng (hash [seed k place origin]))))}))

(defn- spec [w]
  {:scales [{:name :year :per 12 :horizon 12 :discount 0.995}]
   :levels [[:country countries] [:region ["R"]]]
   :parent parent
   :start 0 :end (dec months)
   :forget 0.99
   :target (fn [_ place origin]
             (let [cs (if (= "R" place) countries [place])
                   y (quot (inc origin) 12)]
               (when-let [ys (seq (keep #(get-in w [:crisis % y]) cs))]
                 {:y (boolean (some true? ys)) :known-at (+ origin 12)})))
   ;; the late group's input is unknown until month 240: 0.0, the unknown's mean, as
   ;; the banking spec's standardizer gives for a missing value
   :gauges (fn [_ place origin]
             (let [cs (if (= "R" place) countries [place])
                   built (/ (reduce + (map #((:built w) % origin) cs)) (count cs))
                   late (when (>= origin from) built)]
               [(+ built (* 1.5 ((:noise w) :early place origin))) (or late 0.0)]))
   :gauge-width {:year 2}
   :gauge-groups {:year {:early [0] :late [1]}}})

(defn- late-weight
  "The late group's weight at the year country node at origin t (ten years
  after its entry by default): locked out it stays near the intercept's
  record for decades (here 3e-4 at ten years, 0.94 only at thirty)."
  ([r] (late-weight r 359))
  ([r t] (get (some (fn [[o ws]] (when (= o t) ws)) (get-in r [:weights [:year :country]])) :late 0.0)))


(defn- log-score-after [r t0]
  (let [fs (filter #(and (= :year (:scale %)) (not= "R" (:place %)) (some? (:y %)) (>= (:origin %) t0)) (:forecasts r))]
    (/ (reduce + (map (fn [{:keys [p y]}] (Math/log (if y p (- 1.0 p)))) fs)) (count fs))))


(deftest a-late-group-is-not-locked-out-under-common-support
  (let [w (world 1)
        old (lt/run (spec w))
        cs (lt/run (assoc (spec w) :common-support true))]
    (testing "without it the late group stays near the intercept's record ten years on"
      (is (< (late-weight old) 0.01) (late-weight old)))
    (testing "with it the group is judged on its own record from its entry"
      (is (> (late-weight cs) 0.05) (late-weight cs)))
    (testing "its log score after entry is no worse"
      (is (>= (log-score-after cs from) (- (log-score-after old from) 1e-3))))))

(deftest a-group-not-yet-live-carries-the-base-s-weight
  ;; the wiring: rows carry the groups with input at issue. Live from month
  ;; 240, the late group has no scored row yet at 251 (labels known a year
  ;; on), so under the leader form it goes through the base: its weight is
  ;; the base's (equal priors). Before 240 the recorded weight is 0, as any
  ;; group without input at the origin. With every group live on
  ;; every row the weights are the posterior's byte for byte (augur's
  ;; common-support-changes-nothing-when-every-model-is-live); no lattice
  ;; node has every group live from its first origin, since its parent and
  ;; contradiction groups read nothing until the node is informed
  (let [r (lt/run (assoc (spec (world 1)) :common-support true))
        ws (some (fn [[o ws]] (when (= o (+ from 11)) ws)) (get-in r [:weights [:year :country]]))]
    (is (< (Math/abs (- (double (:late ws)) (double (:base ws)))) 1e-12) ws)))
