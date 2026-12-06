(ns bnm.growth-shadow-issue
  "Issues the growth regimes shadow at one December origin (docs/CALIBRATION.md,
  registered 4 December 2026; bnm-dmp): G1 and G2 on the issued base run's
  growth collapses, written to shadow/growth-regimes/<YYYY>-12/ with a
  manifest (code commit, specification, base run and command, every input
  read and its sha256, every output and its sha256, origin, time). Refuses
  to write over an existing origin. Record the manifest's sha256 in
  docs/CALIBRATION.md and commit before the origin's outcomes are out.
  jolt -A:tools -M -m bnm.growth-shadow-issue <base-run> <year> <end>"
  (:require [bnm.forward-shadow :as fw]
            [bnm.growth-shadow :as gs]
            [bnm.named :as nm]
            [bnm.slow-train :as st]
            [bnm.world-run :as wr]))

(def kind "growth_collapse")

(def read-forecasts "A run's forecasts.tsv (bnm.forward-shadow/read-forecasts)." fw/read-forecasts)

(defn -main [run year end]
  (fw/issue! {:run run :year year :end end :kind kind :dir "growth-regimes" :cols [:base :G1 :G2]
              :shadow "growth regimes, forward-only (docs/CALIBRATION.md, registered 4 December 2026; bnm-dmp)"
              :specification {:variants gs/variants :functions '[bnm.growth-shadow/feature-fn bnm.growth-shadow/readers
                                                                 bnm.growth-shadow/options bnm.market-rerank/rerank]
                              :first-origin gs/first-origin :train-from gs/train-from :prior 1.0}
              :rows-fn (fn [opts forecasts t]
                         (let [cat ((wr/run-catalogues opts) kind)
                               db (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") (wr/series-opts opts))]
                           (gs/shadow-rows forecasts {:G1 (gs/options cat db :G1) :G2 (gs/options cat db :G2)} t)))}))
