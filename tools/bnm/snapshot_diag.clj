(ns bnm.snapshot-diag
  "Which part of a kind's lattice state a snapshot round trip changes in
  behaviour: runs the kind to a month, round-trips its state through
  bnm.snapshot, reports where the two differ in type (record, sortedness,
  comparator, number type) though equal, then steps on from the original
  with one :st key at a time taken from the round trip, and reports which
  keys change the next month's forecasts.

    jolt -A:tools -M -m bnm.snapshot-diag kind month"
  (:require [bnm.lattice :as lt]
            [bnm.ledger :as ledger]
            [bnm.snapshot :as snap]
            [bnm.world-run :as wr]))

(defn- kind-of [x]
  (cond (record? x) [:record (str (type x))]
        (and (map? x) (sorted? x)) [:sorted-map (str (type x))]
        (map? x) [:map]
        (and (set? x) (sorted? x)) [:sorted-set]
        (set? x) [:set]
        (vector? x) [:vector]
        (seq? x) [:seq]
        (double? x) [:double]
        (int? x) [:int (str (type x))]
        :else [(str (type x))]))

(defn type-diffs
  "Paths where `a` and `b` differ in kind, up to `limit`."
  [a b limit]
  (let [out (volatile! [])]
    (letfn [(walk [path a b]
              (when (< (count @out) limit)
                (if (not= (kind-of a) (kind-of b))
                  (vswap! out conj [path (kind-of a) (kind-of b)])
                  (cond (map? a) (doseq [[k v] a] (walk (conj path k) v (get b k)))
                        (or (vector? a) (seq? a)) (doseq [[i x y] (map vector (range) a b)] (walk (conj path i) x y))
                        (set? a) (when (not= a b) (vswap! out conj [path :set-differs]))
                        (double? a) (when-not (or (= (Double/doubleToRawLongBits a) (Double/doubleToRawLongBits b)))
                                      (vswap! out conj [path a b]))
                        :else (when (not= a b) (vswap! out conj [path a b]))))))]
      (walk [] a b))
    @out))

(defn -main [kind month]
  (let [month (parse-long month)
        opts (wr/options (conj (ledger/command "snapshot-diag" 24311) "--market-rerank" "true"))
        cats (wr/run-catalogues opts)
        spec ((wr/pipeline-specs opts (vec (distinct [kind "growth_collapse" "market_crash"])) 24311 cats) kind)
        s (loop [s (lt/start spec)] (if (>= (:t s) month) s (recur (lt/step spec s))))
        back (snap/data->state spec (snap/read-str (snap/write-str (snap/state->data s))))
        strip #(update % :st dissoc :resolutions)]
    (println "equal:" (= (strip s) (strip back)))
    (doseq [d (type-diffs (strip s) (strip back) 20)] (println "  differs:" (pr-str d)))
    (let [next-fs (fn [st] (let [n (count (:forecasts st))]
                             (pr-str (subvec (:forecasts (lt/step spec st)) n))))
          base (next-fs s)]
      (println "whole round trip changes the next month:" (not= base (next-fs back)))
      (doseq [k (sort (keys (:st back))) :when (not= k :resolutions)]
        (println "  :st" k "changes it:" (not= base (next-fs (assoc-in s [:st k] (get-in back [:st k]))))))
      (doseq [k [:forecasts :weights :trace :t]]
        (println "  " k "changes it:" (not= base (next-fs (assoc s k (get back k)))))))
    (shutdown-agents)))
