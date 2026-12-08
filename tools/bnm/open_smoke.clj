(ns bnm.open-smoke
  "The open base's fail-closed smoke (review, 7 December 2026): in an
  overlay, under --base open, every open kind's catalogue and spec is built
  to month END with every file opened recorded. Exits 1 on any failure,
  and on any file read under data/ that the overlay's OVERLAY.tsv does not
  hold, besides the open known run. First, bnm.open-overlay/check-overlay:
  required inputs present with rows, declarations exact, silent readers
  matched to declared absences.

    jolt -A:tools -M -m bnm.open-smoke [END]"
  (:require [bnm.base :as base]
            [bnm.lattice :as lt]
            [bnm.ledger :as ledger]
            [bnm.open-overlay :as ov]
            [bnm.world :as w]
            [bnm.world-run :as wr]
            [clojure.string :as str]))

(defn unapproved
  "The files of `opened` under data/ that are neither `approved` nor the
  open known run's."
  [opened approved]
  (sort (for [f opened
              :let [p (str/replace f #"^\./" "")]
              :when (and (str/starts-with? p "data/")
                         (not (contains? approved p))
                         (not (str/starts-with? p (str "data/runs/" base/open-known "/"))))]
          p)))

(defn -main [& [end]]
  (let [end (parse-long (or end "24047"))
        failures (ov/check-overlay "." ov/silent-readers)
        _ (doseq [f failures] (println "OVERLAY FAIL" f))
        _ (when (seq failures) (shutdown-agents) (System/exit 1))
        _ (println "overlay: every required input present with rows, every declared absence absent")
        approved (set (base/open-inputs))
        [result opened]
        (ledger/recording
         (fn []
           (binding [w/*base* :open]
             (let [opts (w/base-opts)
                   cats (wr/run-catalogues opts)]
               (println "catalogues:" (sort (keys cats)))
               (into {} (for [k (w/all-kinds)]
                          (let [t0 (System/nanoTime)
                                sp (try (w/kind-spec opts k end cats)
                                        (catch Throwable e (println "FAIL" k (.getMessage e)) nil))]
                            (when sp (println k "spec built" (format "%.0f s" (/ (- (System/nanoTime) t0) 1e9))
                                              "scales" (mapv :name (:scales sp)) "deferred" (boolean (:deferred-labels sp))))
                            ;; every month to END, the whole first leg: a failure deep in the
                            ;; history (a degenerate open input, 1918) must fail the smoke
                            [k (boolean (and sp (try (let [s (loop [s (lt/start sp)] (if (< (:t s) end) (recur (lt/step sp s)) s))]
                                                      (println k "stepped to" (:t s) "forecasts" (count (:forecasts s)))
                                                      true)
                                                    (catch Throwable e (println "FAIL" k "stepping:" (.getMessage e)) false))))])))))))
        bad (unapproved opened approved)]
    (println "files read:" (count opened))
    (doseq [f bad] (println "UNAPPROVED READ" f))
    (shutdown-agents)
    (when (or (seq bad) (not-every? true? (vals result)))
      (System/exit 1))
    (println "smoke: pass")))
