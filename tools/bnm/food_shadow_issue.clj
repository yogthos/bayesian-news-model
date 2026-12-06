(ns bnm.food-shadow-issue
  "Issues the food waves shadow at one December origin (docs/CALIBRATION.md,
  registered 5 December 2026; bnm-z62): F1 and F2 on the issued base run's
  food price shocks, written to shadow/food-level/<YYYY>-12/ with a manifest
  (code commit, specification, base run and command, every input read and
  its sha256, every output and its sha256, origin, time). Refuses to write
  over an existing origin. Record the manifest's sha256 in
  docs/CALIBRATION.md and commit before the origin's outcomes are out.
  jolt -A:tools -M -m bnm.food-shadow-issue <base-run> <year> <end>"
  (:require [bnm.food-shadow :as fs]
            [bnm.forward-shadow :as fw]
            [bnm.named :as nm]
            [bnm.slow-train :as st]
            [bnm.world-run :as wr]))

(def kind "food_price_shock")

(defn write-origin!
  "Writes `rows` (place, base, F1, F2) and `manifest` to `dir`; returns the
  manifest's sha256; refuses an existing origin (bnm.forward-shadow)."
  [dir rows manifest]
  (fw/write-origin! dir [:base :F1 :F2] rows manifest))

(defn -main [run year end]
  (fw/issue! {:run run :year year :end end :kind kind :dir "food-level" :cols [:base :F1 :F2]
              :shadow "food waves, forward-only (docs/CALIBRATION.md, registered 5 December 2026; bnm-z62)"
              :specification {:variants {:F1 '[oil12 fert12] :F2 '[imports-x-fert12 fuel-x-oil12 :then F1]}
                              :priors fs/priors :intercept false :origin-weight "1/n per origin"
                              :functions '[bnm.food-shadow/readers bnm.food-shadow/level-rows bnm.food-shadow/level-fit
                                           bnm.food-shadow/exposure-fn bnm.food-shadow/f1 bnm.food-shadow/f2
                                           bnm.market-rerank/rerank bnm.forward-shadow/level-fit augur.logit/fit]
                              :first-origin fs/first-origin :train-from fs/train-from :rerank-prior 1.0}
              :rows-fn (fn [opts forecasts t]
                         (let [db (merge (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") (wr/series-opts opts))
                                         (nm/load-food2))]
                           (fs/shadow-rows forecasts (fs/options ((wr/run-catalogues opts) kind) db) t)))}))
