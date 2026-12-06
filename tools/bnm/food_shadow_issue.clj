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
            [bnm.growth-shadow-issue :as gi]
            [bnm.ledger :as lg]
            [bnm.named :as nm]
            [bnm.slow-train :as st]
            [bnm.world-run :as wr]
            [clojure.java.io :as io]
            [clojure.java.shell :as sh]
            [clojure.pprint :as pp]
            [clojure.string :as str]))

(def kind "food_price_shock")

(defn rows->tsv [rows]
  (apply str "place\tbase\tF1\tF2\n"
         (for [{:keys [place base F1 F2]} rows] (str place "\t" base "\t" F1 "\t" F2 "\n"))))

(defn write-origin!
  "Writes `rows` to `dir`/shadow.tsv and `manifest` (with the output's
  sha256 and the row count added) to `dir`/manifest.edn; returns the
  manifest's sha256. Refuses when `dir` exists: an issued origin is never
  rewritten."
  [dir rows manifest]
  (when (.exists (io/file dir)) (throw (ex-info (str dir " exists: an issued origin is never rewritten") {:dir dir})))
  (let [out (str dir "/shadow.tsv") mpath (str dir "/manifest.edn")]
    (io/make-parents out)
    (spit out (rows->tsv rows))
    (spit mpath (with-out-str (pp/pprint (assoc manifest :outputs (lg/hashes [out]) :rows (count rows)))))
    (lg/sha256-big mpath)))

(defn -main [run year end]
  (let [t (+ (* 12 (parse-long year)) 11)
        dir (format "shadow/food-level/%s-12" year)
        _ (when (.exists (io/file dir)) (throw (ex-info (str dir " exists: an issued origin is never rewritten") {})))
        cmd (lg/command run (parse-long end))
        [rows read] (lg/recording
                     (fn []
                       (let [opts (wr/options cmd)
                             cat ((wr/run-catalogues opts) kind)
                             db (merge (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") (wr/series-opts opts))
                                       (nm/load-food2))]
                         (fs/shadow-rows (gi/read-forecasts (str "data/runs/" run "/" kind "/forecasts.tsv"))
                                         (fs/options cat db) t))))
        sha (write-origin! dir rows
                           {:shadow "food waves, forward-only (docs/CALIBRATION.md, registered 5 December 2026; bnm-z62)"
                            :origin t :origin-month (str year "-12")
                            :created (str (java.time.Instant/now))
                            :code-commit (str/trim (:out (sh/sh "git" "rev-parse" "HEAD")))
                            :code-dirty (not (str/blank? (:out (sh/sh "git" "status" "--porcelain" "--" "src" "tools" "deps.edn"))))
                            :specification {:variants {:F1 '[oil12 fert12] :F2 '[imports-x-fert12 fuel-x-oil12 :then F1]}
                                            :priors fs/priors :intercept false :origin-weight "1/n per origin"
                                            :functions '[bnm.food-shadow/readers bnm.food-shadow/level-rows bnm.food-shadow/level-fit
                                                         bnm.food-shadow/exposure-fn bnm.food-shadow/f1 bnm.food-shadow/f2
                                                         bnm.market-rerank/rerank augur.logit/fit]
                                            :first-origin fs/first-origin :train-from fs/train-from :rerank-prior 1.0}
                            :base-run run :offset "the base run's food_price_shock year country p" :base-command cmd
                            :inputs (lg/hashes (sort (distinct read)))})]
    (println (format "%s: %d rows; manifest %s/manifest.edn sha256 %s" dir (count rows) dir sha))))
